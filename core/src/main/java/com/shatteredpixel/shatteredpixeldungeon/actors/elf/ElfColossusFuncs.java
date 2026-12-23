/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 元素精灵·装甲主动技【石巨像】效果中枢：
 * - 主动技坠落结算（30~50 物理 + 击退1格 + 3×3 5~20 物理）与召唤；
 * - 跨层跟随的唯一性追踪（ColossusTracker，挂英雄、revivePersists）；
 * - T4 天赋「猛击」：石像每 3 次攻击 → 下次行动标记前方 3 格空格（+档位附加范围）→ 落石伤害+麻痹；
 * - T4 天赋「保护我！」：双击石像 → 停止索敌 + 3 回合瞬移靠近 + 英雄获护盾（15/20/25/30% 石像当前生命，4 回合），
 *   被阻挡时把阻挡单位举起后抛（5% 当前生命物理伤害，视作一次攻击，消耗 1 回合；免疫控制/不可击退者无效）；
 * - T4 天赋「冲锋！」：双击被束缚单位 → 石像瞬移至其旁 + 英雄获得速度 BUFF（3~6 回合），
 *   +3/+4 该单位束缚期间受到英雄与石像伤害 +10%/+20%。
 * 说明：石像技能一律为**物理伤害**（不注册 AntiMagic.RESISTS），但通过
 *       LegendTalentFuncs.applyColossusSkillCrit 允许被「珠光护手」暴击。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.elf;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ColossusShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.AbyssElfArmorFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.ElfSuccubusFx;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DelayedRockFall;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.StoneColossus;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.EarthParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class ElfColossusFuncs {

	private ElfColossusFuncs(){
		//工具类：禁止实例化
	}

	// ==================================================================
	// 通用工具
	// ==================================================================

	public static boolean isElf( Hero hero ){
		return hero != null && hero.heroClass == HeroClass.ELEMENTAL_ELF;
	}

	/** 当前层是否存在存活的石巨像。 */
	public static StoneColossus findColossus(){
		if (Dungeon.level == null) return null;
		for (Char c : Actor.chars()){
			if (c instanceof StoneColossus && c.isAlive()){
				return (StoneColossus) c;
			}
		}
		return null;
	}

	/** 是否已存在石巨像（含"1 回合后坠落"的待落地状态）。 */
	public static boolean colossusExists(){
		if (findColossus() != null) return true;
		ColossusTracker t = Dungeon.hero != null ? Dungeon.hero.buff( ColossusTracker.class ) : null;
		return t != null && t.active;
	}

	// ==================================================================
	// 跨层跟随追踪（英雄侧，revivePersists）
	// ==================================================================

	/** 石巨像存续追踪：唯一性 + 剩余回合跨层携带。 */
	public static class ColossusTracker extends Buff {
		{
			revivePersists = true;
			type = buffType.NEUTRAL;
		}

		public boolean active = false;	//是否已有一只在役
		public float life = 0f;			//剩余回合（石像每回合同步）

		@Override
		public boolean act(){
			//自卸载：不在役 + 无存续计时 + 本层无石巨像 → 卸载（避免像 BUG127 那样永久空转残留）
			if (!active && life <= 0f && findColossus() == null){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		private static final String ACTIVE = "active";
		private static final String LIFE = "life";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( ACTIVE, active );
			bundle.put( LIFE, life );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			active = bundle.getBoolean( ACTIVE );
			life = bundle.getFloat( LIFE );
		}
	}

	public static void setTracker( float life ){
		if (Dungeon.hero == null) return;
		ColossusTracker t = Buff.affect( Dungeon.hero, ColossusTracker.class );
		t.active = true;
		t.life = life;
	}

	public static void clearTracker(){
		Hero hero = Dungeon.hero;
		if (hero == null) return;
		ColossusTracker t = hero.buff( ColossusTracker.class );
		if (t != null){
			t.active = false;
			t.life = 0f;
			//无石巨像且已不在役 → 直接卸载追踪，避免残留（若石像本体此刻尚未移除，则由其 act() 下一回合自卸载）
			if (findColossus() == null) t.detach();
		}
	}

	// ==================================================================
	// 主动技：坠落标记与结算
	// ==================================================================

	/** 排定 1 回合后的坠落（标记格 + 地面预警）。 */
	public static void scheduleLanding( Hero hero, int cell ){
		LandingMarker marker = Buff.affect( hero, LandingMarker.class, 1f );
		marker.cell = cell;
		marker.depth = Dungeon.depth;
		ElfSuccubusFx.warning(hero, cell);
		AbyssElfArmorFx.warning(hero, cell);
		setTracker( StoneColossus.LIFE_TURNS );

		//地面落石预警（1 回合）
		GameScene.targetedCell( cell, Actor.TICK );
		for (int c : ElementalStoneFuncs.cellsAround( cell, 1 )){
			GameScene.targetedCell( c, Actor.TICK );
		}
	}

	/** 1 回合后坠落的承载 Buff（挂英雄）。 */
	public static class LandingMarker extends FlavourBuff {

		public int cell = -1;
		public int depth = -1;

		{
			type = buffType.NEUTRAL;
		}

		@Override
		public boolean act(){
			resolveLanding( this );
			detach();
			return true;
		}

		private static final String CELL = "cell";
		private static final String DEPTH = "depth";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( CELL, cell );
			bundle.put( DEPTH, depth );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			cell = bundle.getInt( CELL );
			depth = bundle.getInt( DEPTH );
		}
	}

	/** 坠落结算：伤害（30~50 + 击退1格 + 3×3 5~20）+ 召唤石巨像。 */
	public static void resolveLanding( LandingMarker marker ){

		Hero hero = Dungeon.hero;
		if (hero == null || Dungeon.level == null){
			return;
		}

		//跨层/异常兜底：不在排定层则取消（避免在错误楼层结算）
		if (Dungeon.depth != marker.depth || marker.cell < 0 || !Dungeon.level.insideMap( marker.cell )){
			clearTracker();
			return;
		}

		int center = marker.cell;

		//石像落点：优先标记格（若空），否则就近空格
		int spot = ( Dungeon.level.passable[center] && Actor.findChar( center ) == null )
				? center : freeCellNear( center );
		if (spot < 0){
			GLog.w( Messages.get( ElfColossusFuncs.class, "no_space" ) );
			clearTracker();
			return;
		}

		//先落地（作为伤害源，保持"物理、非英雄"口径）
		StoneColossus colossus = StoneColossus.spawnAt( hero, spot, StoneColossus.LIFE_TURNS );
		if (colossus == null){
			clearTracker();
			return;
		}
		ElfSuccubusFx.landing(hero, center);
		AbyssElfArmorFx.landing(hero, center);

		//1) 标记格上的单位：30~50 物理 + 击退 1 格
		Char target = Actor.findChar( center );
		if (target != null && target.isAlive() && target != colossus && target.alignment == Char.Alignment.ENEMY){
			int dmg = Random.IntRange( 30, 50 );
			dmg = LegendTalentFuncs.applyColossusSkillCrit( target, dmg );
			target.damageFromPhysicalAttack( dmg, colossus );
			knockbackAway( colossus, target, center );
		}

		//2) 3×3 范围：5~20 物理
		for (int c : ElementalStoneFuncs.cellsAround( center, 1 )){
			if (c == center) continue;
			Char ch = Actor.findChar( c );
			if (ch == null || !ch.isAlive() || ch == colossus || ch.alignment != Char.Alignment.ENEMY) continue;
			int dmg = Random.IntRange( 5, 20 );
			dmg = LegendTalentFuncs.applyColossusSkillCrit( ch, dmg );
			ch.damageFromPhysicalAttack( dmg, colossus );
		}

		//表现
		if (Dungeon.level.heroFOV[center]){
			CellEmitter.get( center ).burst( MagicMissile.EarthParticle.BURST, 14 );
			PixelScene.shake( 3, 0.7f );
			Sample.INSTANCE.play( Assets.Sounds.ROCKS );
		}
		GLog.p( Messages.get( ElfColossusFuncs.class, "landed" ) );
	}

	/** 从 origin 朝 target 的方向把 target 击退 1 格（撞墙则原地）。 */
	private static void knockbackAway( Char origin, Char target, int fromCell ){
		if (target == null || !target.isAlive()) return;
		Ballistica dir = new Ballistica( origin.pos, fromCell, Ballistica.MAGIC_BOLT );
		int dest = fromCell;
		if (dir.path.size() > dir.dist + 1){
			dest = dir.path.get( dir.dist + 1 );
		}
		if (dest == fromCell) return;
		Ballistica trajectory = new Ballistica( fromCell, dest, Ballistica.MAGIC_BOLT );
		WandOfBlastWave.throwChar( target, trajectory, 1, false, false, origin );
	}

	/** 目标格附近的空格（用于石像落点）。 */
	public static int freeCellNear( int cell ){
		if (Dungeon.level == null) return -1;
		int best = -1;
		for (int i = 0; i < Dungeon.level.length(); i++){
			int d = Dungeon.level.distance( cell, i );
			if (d > 3) continue;
			if (!Dungeon.level.passable[i] && !Dungeon.level.avoid[i]) continue;
			if (Actor.findChar( i ) != null) continue;
			if (best < 0 || d < Dungeon.level.distance( cell, best )) best = i;
		}
		return best;
	}

	// ==================================================================
	// 天赋「猛击」：每 3 次攻击 → 标记前方 3 格 → 下一回合落石
	// ==================================================================

	public static int smashPoints(){
		Hero hero = Dungeon.hero;
		return hero == null ? 0 : hero.pointsInTalent( Talent.EF_COLOSSUS_SMASH );
	}

	private static int smashMin( int pts ){
		switch (pts){ case 4: return 17; case 3: return 15; case 2: return 12; default: return 10; }
	}

	private static int smashMax( int pts ){
		switch (pts){ case 4: return 35; case 3: return 30; case 2: return 25; default: return 20; }
	}

	/**
	 * 石像的下次行动：标记落石区（前方 3 格空格；+3 追加十字 4 邻格，+4 追加周围 1 的 3×3 环绕格）。
	 * 标记即落石那种预警；下一回合 DelayedRockFall 自动结算。
	 */
	public static void markSmash( StoneColossus colossus ){

		int pts = smashPoints();
		if (pts <= 0 || Dungeon.level == null) return;

		Hero hero = Dungeon.hero;
		Char aimTarget = colossus.enemyTarget();
		int aim = (aimTarget != null && aimTarget.isAlive()) ? aimTarget.pos
				: (hero != null && hero.isAlive() ? hero.pos : colossus.pos);

		Ballistica path = new Ballistica( colossus.pos, aim, Ballistica.STOP_SOLID | Ballistica.STOP_TARGET );

		ArrayList<Integer> front = new ArrayList<>();
		for (int i = 1; i < path.path.size() && front.size() < 3; i++){
			int cell = path.path.get( i );
			if (cell == colossus.pos) continue;
			front.add( cell );
		}
		if (front.isEmpty()) return;

		ArrayList<Integer> area = new ArrayList<>( front );
		if (pts >= 3){
			for (int cell : front){
				for (int n : PathFinder.NEIGHBOURS4){
					int c = cell + n;
					if (Dungeon.level.insideMap( c )) area.add( c );
				}
			}
		}
		if (pts >= 4){
			for (int cell : front){
				for (int n : PathFinder.NEIGHBOURS9){
					int c = cell + n;
					if (Dungeon.level.insideMap( c )) area.add( c );
				}
			}
		}

		ArrayList<Integer> rocks = new ArrayList<>();
		for (int cell : area){
			if (rocks.contains( cell )) continue;
			if (!Dungeon.level.insideMap( cell )) continue;
			if (!Dungeon.level.passable[cell]) continue;		//仅空格
			if (Actor.findChar( cell ) != null) continue;		//仅空格
			rocks.add( cell );
		}
		if (rocks.isEmpty()) return;

		float delay = Actor.TICK;
		for (int cell : rocks){
			GameScene.targetedCell( cell, delay );
		}
		Buff.append( colossus, ColossusRockfall.class, delay ).setRockPositions( rocks );
	}

	/** 落石结算（DelayedRockFall 子类）：范围物理伤害 + 麻痹。 */
	public static class ColossusRockfall extends DelayedRockFall {

		@Override
		public void affectChar( Char ch ){
			int pts = smashPoints();
			int dmg = Random.IntRange( smashMin( pts ), smashMax( pts ) );
			if (ch.alignment == Char.Alignment.ENEMY){
				dmg = LegendTalentFuncs.applyColossusSkillCrit( ch, dmg );
			}
			//源为石像本体（Char）→ 物理口径、不吃英雄增幅
			if (target != null){
				ch.damageFromPhysicalAttack( dmg, target );
			}
			if (ch.isAlive() && ch.alignment == Char.Alignment.ENEMY){
				Buff.prolong( ch, Paralysis.class, pts >= 2 ? 2f : 1f );
			}
		}

		@Override
		public void affectCell( int cell ){
			//不改变地形
		}
	}

	// ==================================================================
	// 天赋「保护我！」：双击石像 → 3 回合瞬移靠近 + 英雄护盾
	// ==================================================================

	/** 石像侧：瞬移靠近状态（3 回合）。 */
	public static class ColossusProtectTeleport extends FlavourBuff {
		{
			type = buffType.POSITIVE;
		}
	}

	/** 石像侧：保护我冷却（冷却挂载在石像身上，石像消失则冷却一并消失）。 */
	public static class ColossusProtectCooldown extends FlavourBuff {
		{
			type = buffType.NEUTRAL;
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.TIME;
		}

		@Override
		public float iconFadePercent(){
			return Math.max( 0f, cooldown() / 50f );
		}
	}

	public static boolean tryProtect( Hero hero, StoneColossus colossus ){

		int pts = hero.pointsInTalent( Talent.EF_COLOSSUS_PROTECT );
		if (pts <= 0 || colossus == null || !colossus.isAlive()) return false;

		//可双击 2/3/4/5 格内的石巨像
		if (Dungeon.level.distance( hero.pos, colossus.pos ) > 1 + pts){
			return false;
		}

		ColossusProtectCooldown cd = colossus.buff( ColossusProtectCooldown.class );
		if (cd != null){
			GLog.w( Messages.get( ElfColossusFuncs.class, "protect_cd", (int)Math.ceil( cd.cooldown() ) ) );
			return true;
		}

		Buff.affect( colossus, ColossusProtectTeleport.class, 3f );
		Buff.affect( colossus, ColossusProtectCooldown.class, 50f );

		//护盾：石像当前生命值 15/20/25/30%，持续 4 回合（按裁决：双击后立即给予）
		int pct = 10 + 5 * pts;	//15/20/25/30
		int shield = Math.max( 1, Math.round( colossus.HP * pct / 100f ) );
		ColossusShieldBuff sh = Buff.affect( hero, ColossusShieldBuff.class );
		if (sh != null) sh.setShieldFor( shield, 4f );

		colossus.sprite.operate( hero.pos );
		Sample.INSTANCE.play( Assets.Sounds.EVOKE );
		GLog.p( Messages.get( ElfColossusFuncs.class, "protect_on", shield ) );
		return true;
	}

	/**
	 * 石像每回合的"瞬移靠近"：沿路径朝英雄瞬移；若被单位阻挡 → 举起后抛（5% 当前生命物理伤害，消耗 1 回合）。
	 */
	public static void protectStep( StoneColossus colossus ){

		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || Dungeon.level == null){
			ColossusProtectTeleport b = colossus.buff( ColossusProtectTeleport.class );
			if (b != null) b.detach();
			return;
		}

		//已被阻挡：处理阻挡单位
		Ballistica path = new Ballistica( colossus.pos, hero.pos, Ballistica.STOP_SOLID | Ballistica.STOP_TARGET );
		Char blocker = null;
		for (int i = 1; i < path.path.size() - 1; i++){
			int cell = path.path.get( i );
			Char ch = Actor.findChar( cell );
			if (ch != null && ch != hero && ch != colossus && ch.alignment != Char.Alignment.ALLY){
				blocker = ch;
				break;
			}
		}
		if (blocker != null){
			//免疫控制/不可击退 → 无效
			if (Char.hasProp( blocker, Char.Property.IMMOVABLE ) || Char.hasProp( blocker, Char.Property.BOSS )){
				GLog.i( Messages.get( ElfColossusFuncs.class, "protect_blocked" ) );
			} else {
				int dmg = Math.max( 1, Math.round( blocker.HP * 0.05f ) );
				blocker.damageFromPhysicalAttack( dmg, colossus );
				//朝"远离英雄"的方向丢出 1 格
				Ballistica away = new Ballistica( hero.pos, blocker.pos, Ballistica.MAGIC_BOLT );
				int dest = blocker.pos;
				if (away.path.size() > away.dist + 1) dest = away.path.get( away.dist + 1 );
				if (dest != blocker.pos && blocker.isAlive()){
					WandOfBlastWave.throwChar( blocker, new Ballistica( blocker.pos, dest, Ballistica.MAGIC_BOLT ),
							1, false, false, colossus );
				}
				GLog.i( Messages.get( ElfColossusFuncs.class, "protect_lift" ) );
			}
			return;	//视作一次攻击，消耗 1 回合
		}

		//未被阻挡：瞬移靠近（每回合最多 3 格）
		int steps = Math.min( 3, path.dist - 1 );
		int dest = -1;
		for (int s = steps; s >= 1; s--){
			int cell = path.path.get( s );
			if (Dungeon.level.passable[cell] && Actor.findChar( cell ) == null){
				dest = cell;
				break;
			}
		}
		if (dest >= 0 && dest != colossus.pos){
			ScrollOfTeleportation.appear( colossus, dest );
			CellEmitter.get( dest ).burst( EarthParticle.FALLING, 6 );
		}
	}

	// ==================================================================
	// 天赋「冲锋！」：双击被束缚单位 → 石像瞬移 + 英雄速度 BUFF
	// ==================================================================

	/** 敌方：冲锋易伤标记（仅束缚期间存在）。 */
	public static class ColossusMark extends Buff {

		public float bonus = 0.1f;

		{
			type = buffType.NEGATIVE;
			announced = true;
		}

		@Override
		public boolean act(){
			if (target == null || !target.isAlive() || target.buff( Roots.class ) == null){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		private static final String BONUS = "bonus";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( BONUS, bonus );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			bonus = bundle.getFloat( BONUS );
		}
	}

	/** 石像侧：冲锋冷却。 */
	public static class ColossusChargeCooldown extends FlavourBuff {
		{
			type = buffType.NEUTRAL;
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.TIME;
		}

		@Override
		public float iconFadePercent(){
			return Math.max( 0f, cooldown() / 50f );
		}
	}

	public static boolean tryCharge( Hero hero, Char rootedEnemy ){

		int pts = hero.pointsInTalent( Talent.EF_COLOSSUS_CHARGE );
		if (pts <= 0 || rootedEnemy == null || !rootedEnemy.isAlive()) return false;
		if (rootedEnemy.buff( Roots.class ) == null) return false;

		StoneColossus colossus = findColossus();
		if (colossus == null) return false;

		ColossusChargeCooldown cd = colossus.buff( ColossusChargeCooldown.class );
		if (cd != null){
			GLog.w( Messages.get( ElfColossusFuncs.class, "charge_cd", (int)Math.ceil( cd.cooldown() ) ) );
			return true;
		}

		//石像瞬移到该单位附近空格
		int dest = -1;
		for (int n : PathFinder.NEIGHBOURS8){
			int c = rootedEnemy.pos + n;
			if (!Dungeon.level.insideMap( c )) continue;
			if (!Dungeon.level.passable[c]) continue;
			if (Actor.findChar( c ) != null) continue;
			dest = c;
			break;
		}
		if (dest < 0) return false;

		ScrollOfTeleportation.appear( colossus, dest );
		CellEmitter.get( dest ).burst( EarthParticle.FALLING, 6 );

		//英雄速度 BUFF：3/4/5/6 回合
		Buff.prolong( hero, Haste.class, 2f + pts );

		//+3/+4：束缚期间受到英雄与石像伤害 +10%/+20%
		if (pts >= 3){
			ColossusMark mark = Buff.affect( rootedEnemy, ColossusMark.class );
			if (mark != null) mark.bonus = pts >= 4 ? 0.20f : 0.10f;
		}

		float cdTurns = pts >= 4 ? 35f : pts == 3 ? 40f : 50f;
		Buff.affect( colossus, ColossusChargeCooldown.class, cdTurns );

		Sample.INSTANCE.play( Assets.Sounds.EVOKE );
		GLog.p( Messages.get( ElfColossusFuncs.class, "charge_on" ) );
		return true;
	}

	/** Char.damage 钩子：冲锋标记 → 束缚期间受到的英雄与石像伤害提升。 */
	public static int onChargeVulnerability( Char victim, int dmg, Object src ){
		if (dmg <= 0 || victim == null) return dmg;
		ColossusMark mark = victim.buff( ColossusMark.class );
		if (mark == null) return dmg;
		if (victim.buff( Roots.class ) == null) return dmg;
		boolean fromHeroOrColossus = (src == Dungeon.hero) || (src instanceof StoneColossus);
		if (!fromHeroOrColossus) return dmg;
		return Math.max( 1, Math.round( dmg * (1f + mark.bonus) ) );
	}

	// ==================================================================
	// 双击入口（由 GameScene 默认选格监听调用）
	// ==================================================================

	//双击判定（与精灵飞行同口径：同格 0.4s 内两次点击）
	private static int lastTapCell = -1;
	private static float lastTapTime = -1f;
	private static final float DOUBLE_TAP_INTERVAL = 0.4f;

	/**
	 * 双击任意格（由 GameScene 默认选格监听调用）：仅对"石巨像格 / 被束缚敌格"生效。
	 * 返回 true 表示本次点击已被接管。
	 */
	public static boolean onGridDoubleTap( Hero hero, int cell ){

		float now = com.watabou.noosa.Game.timeTotal;
		boolean doubleTap = (cell == lastTapCell) && (now - lastTapTime) <= DOUBLE_TAP_INTERVAL;
		lastTapCell = cell;
		lastTapTime = now;

		if (!doubleTap) return false;
		lastTapCell = -1;
		lastTapTime = -1f;

		return onCellDoubleTap( hero, cell );
	}

	/**
	 * 双击某格：优先判定「保护我！」（石巨像所在格），其次「冲锋！」（被束缚的敌人）。
	 * 返回 true 表示本次点击已被接管（不要走原有点按逻辑）。
	 */
	public static boolean onCellDoubleTap( Hero hero, int cell ){

		if (!isElf( hero ) || Dungeon.level == null) return false;

		Char ch = Actor.findChar( cell );

		//「保护我！」：双击石巨像所在格
		if (ch instanceof StoneColossus && ch.isAlive()){
			if (hero.pointsInTalent( Talent.EF_COLOSSUS_PROTECT ) > 0){
				return tryProtect( hero, (StoneColossus) ch );
			}
			return false;
		}

		//「冲锋！」：双击被束缚（Roots）的敌人
		if (ch != null && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY
				&& ch.buff( Roots.class ) != null){
			if (hero.pointsInTalent( Talent.EF_COLOSSUS_CHARGE ) > 0){
				return tryCharge( hero, ch );
			}
		}

		return false;
	}

	// ==================================================================
	// 跨层跟随（由 GameScene 新楼层入口调用）
	// ==================================================================

	/**
	 * 进入某楼层（任意场景载入）：保证石巨像跟随。
	 * - 追踪在役且本层无石像 → 按剩余回合在英雄身旁补建（下到新楼层时即此路径）；
	 * - 追踪在役且本层已有石像（回到旧楼层时被还原的那只）→ 沿用，不重复生成；
	 * - 追踪不在役 → 清理本层残留（异常存档兜底）。
	 */
	public static void onFloorEnter( Hero hero ){

		if (hero == null || Dungeon.level == null) return;

		ColossusTracker t = hero.buff( ColossusTracker.class );

		if (t == null || !t.active || t.life <= 0f){
			//不在役：清理本层残留（异常存档兜底）
			for (Char c : new ArrayList<>( Actor.chars() )){
				if (c instanceof StoneColossus){
					((StoneColossus) c).vanishForTransfer();
				}
			}
			return;
		}

		//本层已有石像：沿用（避免重复）
		if (findColossus() != null) return;

		int spot = freeCellNear( hero.pos );
		if (spot < 0) return;

		StoneColossus.spawnAt( hero, spot, t.life );
	}
}
