/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StormCloud;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sickle;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GeyserTrap;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.FistSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

@SuppressWarnings({"rawtypes"})
public abstract class YogFist extends Mob {

	{
		//词条挑战：巨手视为BOSS，血量 ×2（按初始血量算）；词条模式下最大生命再翻倍（300 → 600 → 1200）
		HP = HT = BossAffixFuncs.bossHp( 300, 0 );
		if (Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE) && Dungeon.bossLevel()){
			HP = HT = HT * 2;
		}
		defenseSkill = 20;

		viewDistance = Light.DISTANCE;

		//for doomed resistance
		EXP = 25;
		maxLvl = -2;

		state = HUNTING;

		properties.add(Property.BOSS);
		properties.add(Property.DEMONIC);
	}

	private float rangedCooldown;
	protected boolean canRangedInMelee = true;

	/** 落石砸击（玩家口径 2026-10-29）：冷却 11 回合，困难词条 9 回合。 */
	private static final int SLAM_CD = 11;
	private static final int SLAM_CD_HARD = 9;
	/** 落石砸击基础伤害区间（物理），受绝命头目/困难词条加成。 */
	private static final int SLAM_DMG_MIN = 20;
	private static final int SLAM_DMG_MAX = 50;

	private int slamCd = SLAM_CD;   //距下次可用的回合数
	protected int slamPhase = 0;    //0=冷却中；1=已标记英雄所在格；2=已扩大为 3×3
	protected int slamCenter = -1;  //本次砸击的中心格
	private final ArrayList<Integer> slamCells = new ArrayList<>();

	protected void incrementRangedCooldown(){
		rangedCooldown += Random.NormalFloat(8, 12);
	}

	@Override
	protected boolean act() {
		if (paralysed <= 0 && rangedCooldown > 0) rangedCooldown--;

		//落石砸击：蓄力/砸击回合完全占用本次行动（不移动、不攻击）
		if (slamTick()) return true;

		if (Dungeon.hero.invisible <= 0 && state == WANDERING){
			beckon(Dungeon.hero.pos);
			state = HUNTING;
			enemy = Dungeon.hero;
		}

		return super.act();
	}

	// ==================== 落石砸击 ====================

	/** 困难词条挑战：词条挑战 + 更难的词条挑战。 */
	private static boolean affixHarder(){
		return Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE) && SPDSettings.harderAffixChallenge();
	}

	/** 技能冷却：困难词条 9 回合，其余 11 回合。 */
	private static int slamCooldown(){
		return affixHarder() ? SLAM_CD_HARD : SLAM_CD;
	}

	/** 砸击伤害倍率：绝命头目 +20%、困难词条 +40%（叠加）。 */
	private static float slamDamageMult(){
		float mult = 1f;
		if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES)) mult += 0.2f;
		if (affixHarder()) mult += 0.4f;
		return mult;
	}

	/** 对玩家阵营召唤物伤害 +50%（玩家口径 2026-10-29）。 */
	protected static int summonBonus(Char ch, int dmg){
		if (dmg > 0 && ch != null && ch.alignment == Char.Alignment.ALLY) return Math.round(dmg * 1.5f);
		return dmg;
	}

	/**
	 * 落石砸击状态机（每回合由 act() 最先调用）：
	 * 第1回合标记英雄所在格 → 第2回合扩大为 3×3 → 第3回合跳到中心对 3×3 砸击。
	 * 蓄力两回合不移动、不攻击；蓄力期间只有硬控能打断，受伤/玩家走位都不会取消（玩家口径 2026-11-01）。
	 * @return 本回合是否已被技能占用
	 */
	private boolean slamTick(){
		//只有硬控（麻痹/冰冻/睡眠，统一计在 paralysed 上）能打断砸击（玩家口径 2026-11-01）
		if (paralysed > 0){
			if (slamPhase > 0) interruptSlam();
			return false;
		}

		if (slamPhase == 0){
			if (slamCd > 0){
				slamCd--;
				return false;
			}
			if (!startSlam()) return false;
			spend(TICK);
			return true;
		}

		if (slamPhase == 1){
			slamPhase = 2;
			markSlam(true);
			spend(TICK);
			return true;
		}

		doSlam();
		spend(TICK);
		return true;
	}

	private boolean startSlam(){
		if (Dungeon.level == null || Dungeon.hero == null || !Dungeon.hero.isAlive()) return false;
		slamCenter = Dungeon.hero.pos;
		slamPhase = 1;
		markSlam(false);
		return true;
	}

	private void markSlam(boolean expand){
		slamCells.clear();
		if (slamCenter < 0) return;
		if (expand){
			slamCells.addAll(slamArea(slamCenter));
		} else {
			slamCells.add(slamCenter);
		}
		for (int cell : slamCells){
			GameScene.targetedCell(cell, expand ? 2f : 3f); //落石式感叹号预警
		}
	}

	/** 以 center 为中心的 3×3 九格（跨行绕回已剔除）。 */
	private static ArrayList<Integer> slamArea(int center){
		ArrayList<Integer> cells = new ArrayList<>();
		if (center < 0 || Dungeon.level == null) return cells;
		int w = Dungeon.level.width();
		for (int i : PathFinder.NEIGHBOURS9){
			int cell = center + i;
			if (cell < 0 || cell >= Dungeon.level.length()) continue;
			if (Math.abs((cell % w) - (center % w)) > 1) continue;
			cells.add(cell);
		}
		return cells;
	}

	/** 落石砸击结算：跳到标记点中心，对 3×3 内玩家阵营单位造成物理伤害（漂浮/飞行整段免疫）。 */
	private void doSlam(){
		int center = slamCenter;
		slamPhase = 0;
		slamCenter = -1;
		slamCells.clear();
		slamCd = slamCooldown();
		if (center < 0 || Dungeon.level == null) return;

		//跳到标记点中心（中心已被占用时原地砸击）
		//用 appear() 而不是裸 move()：appear() 内部会 move() 之后 sprite.place()，
		//逻辑坐标和贴图一起搬，不会出现「坐标过去了、贴图留在原地」（玩家口径 2026-11-01）
		if (center != pos && sprite != null && Actor.findChar(center) == null){
			ScrollOfTeleportation.appear(this, center);
		}

		PixelScene.shake(3, 0.7f);
		Sample.INSTANCE.play(Assets.Sounds.ROCKS);

		ArrayList<Char> hit = new ArrayList<>();
		float mult = slamDamageMult();
		for (int cell : slamArea(center)){
			Char ch = Actor.findChar(cell);
			if (ch == null || !ch.isAlive() || ch.alignment == alignment) continue;
			if (ch.flying) continue; //漂浮/飞行可躲整段技能
			int dmg = Math.max(0, Math.round(Random.NormalIntRange(SLAM_DMG_MIN, SLAM_DMG_MAX) * mult));
			dmg = summonBonus(ch, Math.max(0, dmg - ch.drRoll()));
			if (dmg > 0) ch.damage(dmg, slamSource());
			if (!ch.isAlive() && ch == Dungeon.hero) Dungeon.fail(this);
			hit.add(ch);
		}

		slamEffect(center, hit);
	}

	/** 各拳种的砸击附加效果（子类覆写）。 */
	protected void slamEffect(int center, ArrayList<Char> hit){
	}

	/** 砸击伤害来源（燃烧之拳覆写为火焰伤害）。 */
	protected Object slamSource(){
		return this;
	}

	/** 砸击火焰伤害标记（与物理伤害区分）。 */
	public static class SlamFire{}

	/** 大地之拳砸击护盾：到期后连同护盾一起清除。 */
	public static class SlamShield extends FlavourBuff {
		private Barrier barrier;

		@Override
		public void detach() {
			if (barrier != null && barrier.target != null) barrier.detach();
			super.detach();
		}
	}

	/** 大地之拳后续落石：下回合对标记格上的玩家阵营单位造成 40 点物理伤害。 */
	public static class SlamRockfall extends DelayedRockFall {

		@Override
		public void affectChar(Char ch){
			if (ch == null || !ch.isAlive() || target == null) return;
			if (ch.alignment == Char.Alignment.ENEMY) return;
			if (ch.flying) return; //漂浮/飞行可躲
			int dmg = summonBonus(ch, Math.max(0, 40 - ch.drRoll()));
			if (dmg > 0) ch.damage(dmg, target);
			if (!ch.isAlive() && ch == Dungeon.hero) Dungeon.fail(target);
		}
	}

	/** 蓄力期间被硬控：打断本次砸击（预警消失、技能重新计时）。受伤不打断（玩家口径 2026-11-01）。 */
	protected void interruptSlam(){
		if (slamPhase == 0) return;
		clearSlamMarks();
		slamPhase = 0;
		slamCenter = -1;
		slamCells.clear();
		slamCd = slamCooldown();
	}

	private void clearSlamMarks(){
		synchronized (TargetedCell.cells){
			for (int cell : slamCells){
				TargetedCell tc = TargetedCell.cells.get(cell);
				if (tc != null) tc.time = 0;
			}
		}
	}

	@Override
	protected boolean canAttack(Char enemy) {
		if (rangedCooldown <= 0){
			return new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT).collisionPos == enemy.pos;
		} else {
			return super.canAttack(enemy);
		}
	}

	private boolean invulnWarned = false;

	protected boolean isNearYog(){
		int yogPos = Dungeon.level.exit() + 3*Dungeon.level.width();
		return Dungeon.level.distance(pos, yogPos) <= 4;
	}

	@Override
	public boolean isInvulnerable(Class effect) {
		if (isNearYog() && !invulnWarned){
			invulnWarned = true;
			GLog.w(Messages.get(this, "invuln_warn"));
		}
		return isNearYog() || super.isInvulnerable(effect);
	}

	@Override
	protected boolean doAttack( Char enemy ) {

		if (Dungeon.level.adjacent( pos, enemy.pos ) && (!canRangedInMelee || rangedCooldown > 0)) {

			return super.doAttack( enemy );

		} else {

			incrementRangedCooldown();
			if (sprite != null && (sprite.visible || enemy.sprite.visible)) {
				sprite.zap( enemy.pos );
				return false;
			} else {
				zap();
				return true;
			}
		}
	}

	@Override
	public void damage(int dmg, Object src) {
		//物理伤害减免 30%（玩家口径 2026-10-29）
		if (dmg > 0 && MobAffixFuncs.isPhysicalSource(src)) dmg = Math.round(dmg * 0.7f);

		int preHP = HP;
		super.damage(dmg, src);
		int dmgTaken = preHP - HP;

		LockedFloor lock = Dungeon.hero.buff(LockedFloor.class);
		if (dmgTaken > 0 && lock != null && !isImmune(src.getClass()) && !isInvulnerable(src.getClass())){
			if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES))   lock.addTime(dmgTaken/4f);
			else                                                    lock.addTime(dmgTaken/2f);
		}
	}

	@Override
	public void die(Object cause) {
		super.die(cause);
		//词条挑战·镜像分裂：镜像巨手死亡不推进 Yog 阶段
		if (BossAffixFuncs.isMirror(this)) return;
		for ( Char c : Actor.chars() ){
			if (c instanceof YogDzewa){
				((YogDzewa) c).processFistDeath();
			}
		}
	}

	protected abstract void zap();

	public void onZapComplete(){
		zap();
		next();
	}

	@Override
	public int attackSkill( Char target ) {
		return 36;
	}

	@Override
	public int damageRoll() {
		//玩家口径 2026-10-29：所有巨手攻击力 +20%（18~36 → 22~43）
		return Random.NormalIntRange( 22, 43 );
	}

	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );
		//对玩家阵营召唤物伤害 +50%
		return summonBonus( enemy, damage );
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 15);
	}

	{
		immunities.add( Sleep.class );
	}

	@Override
	public String description() {
		return Messages.get(YogFist.class, "desc") + "\n\n" + Messages.get(this, "desc");
	}

	public static final String RANGED_COOLDOWN = "ranged_cooldown";
	public static final String SLAM_COOLDOWN = "slam_cooldown";
	public static final String SLAM_PHASE = "slam_phase";
	public static final String SLAM_CENTER = "slam_center";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(RANGED_COOLDOWN, rangedCooldown);
		bundle.put(SLAM_COOLDOWN, slamCd);
		bundle.put(SLAM_PHASE, slamPhase);
		bundle.put(SLAM_CENTER, slamCenter);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		rangedCooldown = bundle.getFloat(RANGED_COOLDOWN);
		//旧档无这些字段时按「冷却已满、未蓄力」处理
		slamCd = bundle.contains(SLAM_COOLDOWN) ? bundle.getInt(SLAM_COOLDOWN) : SLAM_CD;
		slamPhase = bundle.contains(SLAM_PHASE) ? bundle.getInt(SLAM_PHASE) : 0;
		slamCenter = bundle.contains(SLAM_CENTER) ? bundle.getInt(SLAM_CENTER) : -1;
	}

	public static class BurningFist extends YogFist {

		{
			spriteClass = FistSprite.Burning.class;

			properties.add(Property.FIERY);
		}

		@Override
		public boolean act() {

			boolean result = super.act();

			if (Dungeon.level.map[pos] == Terrain.WATER){
				Level.set( pos, Terrain.EMPTY);
				GameScene.updateMap( pos );
				CellEmitter.get( pos ).burst( Speck.factory( Speck.STEAM ), 10 );
			}

			//1.67 evaporated tiles on average
			int evaporatedTiles = Random.chances(new float[]{0, 1, 2});

			for (int i = 0; i < evaporatedTiles; i++) {
				int cell = pos + PathFinder.NEIGHBOURS8[Random.Int(8)];
				if (Dungeon.level.map[cell] == Terrain.WATER){
					Level.set( cell, Terrain.EMPTY);
					GameScene.updateMap( cell );
					CellEmitter.get( cell ).burst( Speck.factory( Speck.STEAM ), 10 );
				}
			}

			for (int i : PathFinder.NEIGHBOURS9) {
				int vol = Fire.volumeAt(pos+i, Fire.class);
				if (vol < 4 && !Dungeon.level.water[pos + i] && !Dungeon.level.solid[pos + i]){
					GameScene.add( Blob.seed( pos + i, 4 - vol, Fire.class ) );
				}
			}

			return result;
		}

		@Override
		protected void zap() {
			spend( 1f );

			if (Dungeon.level.map[enemy.pos] == Terrain.WATER){
				Level.set( enemy.pos, Terrain.EMPTY);
				GameScene.updateMap( enemy.pos );
				CellEmitter.get( enemy.pos ).burst( Speck.factory( Speck.STEAM ), 10 );
			} else {
				Buff.affect( enemy, Burning.class ).reignite( enemy );
			}

			for (int i : PathFinder.NEIGHBOURS9){
				if (!Dungeon.level.water[enemy.pos+i] && !Dungeon.level.solid[enemy.pos+i]){
					int vol = Fire.volumeAt(enemy.pos+i, Fire.class);
					if (vol < 4){
						GameScene.add( Blob.seed( enemy.pos + i, 4 - vol, Fire.class ) );
					}
				}
			}

		}

		@Override
		protected Object slamSource(){
			return new SlamFire();
		}

		@Override
		protected void slamEffect(int center, ArrayList<Char> hit){
			//砸击范围内的地块被点燃，火焰持续 10 回合
			for (int cell : slamArea(center)){
				if (Dungeon.level.water[cell] || Dungeon.level.solid[cell]) continue;
				GameScene.add( Blob.seed( cell, 10, Fire.class ) );
			}
		}

		{
			immunities.add(Frost.class);

			resistances.add(StormCloud.class);
			resistances.add(GeyserTrap.class);
		}

	}

	public static class SoiledFist extends YogFist {

		{
			spriteClass = FistSprite.Soiled.class;
		}

		@Override
		public boolean act() {

			boolean result = super.act();

			//1.33 grass tiles on average
			int furrowedTiles = Random.chances(new float[]{0, 2, 1});

			for (int i = 0; i < furrowedTiles; i++) {
				int cell = pos + PathFinder.NEIGHBOURS9[Random.Int(9)];
				if (Dungeon.level.map[cell] == Terrain.GRASS) {
					Level.set(cell, Terrain.FURROWED_GRASS);
					GameScene.updateMap(cell);
					CellEmitter.get(cell).burst(LeafParticle.GENERAL, 10);
				}
			}

			Dungeon.observe();

			for (int i : PathFinder.NEIGHBOURS9) {
				int cell = pos + i;
				if (canSpreadGrass(cell)){
					Level.set(pos+i, Terrain.GRASS);
					GameScene.updateMap( pos + i );
				}
			}

			return result;
		}

		@Override
		public void damage(int dmg, Object src) {
			int grassCells = 0;
			for (int i : PathFinder.NEIGHBOURS9) {
				if (Dungeon.level.map[pos+i] == Terrain.FURROWED_GRASS
				|| Dungeon.level.map[pos+i] == Terrain.HIGH_GRASS){
					grassCells++;
				}
			}
			if (grassCells > 0) dmg = Math.round(dmg * (6-grassCells)/6f);

			//can be ignited, but takes no damage from burning
			if (src.getClass() == Burning.class){
				return;
			}

			super.damage(dmg, src);
		}

		@Override
		public int incomingDOT() {
			if (!needsIncomingDOTUpdate){
				return cachedIncomingDOT;
			}
			int total = super.incomingDOT();
			//we have special immunity rules to burning, so account for that here
			Burning b = buff(Burning.class);
			if (b != null){
				total -= b.totalIncomingDMG();
			}
			cachedIncomingDOT = total;
			return total;
		}

		@Override
		protected void zap() {
			spend( 1f );

			Invisibility.dispel(this);
			Char enemy = this.enemy;
			if (hit( this, enemy, true )) {

				Buff.affect( enemy, Roots.class, 3f );

			} else {

				enemy.sprite.showStatus( CharSprite.NEUTRAL,  enemy.defenseVerb() );
			}

			for (int i : PathFinder.NEIGHBOURS9){
				int cell = enemy.pos + i;
				if (canSpreadGrass(cell)){
					if (Random.Int(5) == 0){
						Level.set(cell, Terrain.FURROWED_GRASS);
						GameScene.updateMap( cell );
					} else {
						Level.set(cell, Terrain.GRASS);
						GameScene.updateMap( cell );
					}
					CellEmitter.get( cell ).burst( LeafParticle.GENERAL, 10 );
				}
			}
			Dungeon.observe();

		}

		private boolean canSpreadGrass(int cell){
			int yogPos = Dungeon.level.exit() + Dungeon.level.width()*3;
			return Dungeon.level.distance(cell, yogPos) > 4 && !Dungeon.level.solid[cell]
					&& !(Dungeon.level.map[cell] == Terrain.FURROWED_GRASS || Dungeon.level.map[cell] == Terrain.HIGH_GRASS);
		}

		@Override
		protected void slamEffect(int center, ArrayList<Char> hit){
			//自身获得 25% 最大生命值的护盾，持续 4 回合
			Barrier barrier = Buff.affect(this, Barrier.class);
			barrier.setShield(HT / 4);
			Buff.affect(this, SlamShield.class, 4f).barrier = barrier;

			//5 格范围内 50% 地块标记落石，下回合各造成 40 点物理伤害
			ArrayList<Integer> cells = new ArrayList<>();
			for (int i = 0; i < Dungeon.level.length(); i++){
				if (!Dungeon.level.passable[i] || Dungeon.level.solid[i]) continue;
				if (Dungeon.level.distance(center, i) > 5) continue;
				if (Random.Float() >= 0.5f) continue;
				cells.add(i);
			}
			if (cells.isEmpty()) return;
			for (int cell : cells){
				GameScene.targetedCell(cell, 2f); //落石式感叹号预警
			}
			Buff.append(this, SlamRockfall.class, 1f).setRockPositions(cells);
		}

	}

	public static class RottingFist extends YogFist {

		{
			spriteClass = FistSprite.Rotting.class;

			properties.add(Property.ACIDIC);
		}

		@Override
		protected boolean act() {
			//ensures toxic gas acts at the appropriate time when added
			GameScene.add(Blob.seed(pos, 0, ToxicGas.class));

			if (Dungeon.level.water[pos] && HP < HT) {
				sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(HT/50), FloatingText.HEALING);
				HP = Math.min(HT, HP + HT/50);
			}

			return super.act();
		}

		@Override
		public void damage(int dmg, Object src) {
			if (!isInvulnerable(src.getClass())
					&& !(src instanceof Bleeding)
					&& buff(Sickle.HarvestBleedTracker.class) == null){
				dmg = Math.round( dmg * resist( src.getClass() ));
				if (dmg < 0){
					return;
				}
				Bleeding b = buff(Bleeding.class);
				if (b == null){
					b = new Bleeding();
				}
				b.announced = false;
				b.attachTo(this);
				b.set(dmg*.6f);
				sprite.showStatus(CharSprite.WARNING, Messages.titleCase(b.name()) + " " + (int)b.level());
			} else{
				super.damage(dmg, src);
			}
		}

		@Override
		protected void zap() {
			spend( 1f );
			GameScene.add(Blob.seed(enemy.pos, 100, ToxicGas.class));
		}

		@Override
		public int attackProc( Char enemy, int damage ) {
			damage = super.attackProc( enemy, damage );

			if (Random.Int( 2 ) == 0) {
				Buff.affect( enemy, Ooze.class ).set( Ooze.DURATION );
				enemy.sprite.burst( 0xFF000000, 5 );
			}

			return damage;
		}

		@Override
		protected void slamEffect(int center, ArrayList<Char> hit){
			//砸击范围内的敌人额外获得 99 回合腐蚀淤泥
			for (Char ch : hit){
				if (ch.isAlive()) Buff.affect(ch, Ooze.class).set(99f);
			}
		}

		{
			immunities.add(ToxicGas.class);
		}

	}

	public static class RustedFist extends YogFist {

		{
			spriteClass = FistSprite.Rusted.class;

			properties.add(Property.LARGE);
			properties.add(Property.INORGANIC);

			//玩家口径 2026-10-29：锈蚀之拳血量 +300（在基础血量与词条倍率之上）
			HP = HT = HT + 300;
		}

		//砸击附加效果「防御翻倍」剩余回合
		private int defBoostTurns = 0;

		@Override
		public int damageRoll() {
			//玩家口径 2026-10-29：攻击力 +20%（22~44 → 26~53）
			return Random.NormalIntRange( 26, 53 );
		}

		@Override
		public int defenseSkill(Char enemy) {
			int skill = super.defenseSkill(enemy);
			return defBoostTurns > 0 ? skill * 2 : skill;
		}

		@Override
		protected boolean act() {
			if (defBoostTurns > 0) defBoostTurns--;
			return super.act();
		}

		@Override
		protected void slamEffect(int center, ArrayList<Char> hit){
			//防御翻倍，持续 4 回合
			defBoostTurns = 4;
		}

		@Override
		public void damage(int dmg, Object src) {
			if (!isInvulnerable(src.getClass()) && !(src instanceof Viscosity.DeferedDamage)){
				//物理伤害减免 30%（本类走延迟伤害分支，不经基类结算，这里单独结算）
				if (dmg > 0 && MobAffixFuncs.isPhysicalSource(src)) dmg = Math.round( dmg * 0.7f );
				dmg = Math.round( dmg * resist( src.getClass() ));
				if (dmg >= 0) {
					Buff.affect(this, Viscosity.DeferedDamage.class).extend(dmg);
					sprite.showStatus(CharSprite.WARNING, Messages.get(Viscosity.class, "deferred", dmg));
				}
			} else{
				super.damage(dmg, src);
			}
		}

		@Override
		protected void zap() {
			spend( 1f );
			Buff.affect(enemy, Cripple.class, 4f);
		}

	}

	public static class BrightFist extends YogFist {

		{
			spriteClass = FistSprite.Bright.class;

			properties.add(Property.ELECTRIC);

			canRangedInMelee = false;
		}

		@Override
		protected void incrementRangedCooldown() {
			//ranged attack has no cooldown
		}

		//used so resistances can differentiate between melee and magical attacks
		public static class LightBeam{}

		@Override
		protected void zap() {
			spend( 1f );

			Invisibility.dispel(this);
			Char enemy = this.enemy;
			if (hit( this, enemy, true )) {

				enemy.damage( summonBonus(enemy, Random.NormalIntRange(10, 20)), new LightBeam() );
				Buff.prolong( enemy, Blindness.class, Blindness.DURATION/2f );

				if (!enemy.isAlive() && enemy == Dungeon.hero) {
					Badges.validateDeathFromEnemyMagic();
					Dungeon.fail( this );
					GLog.n( Messages.get(Char.class, "kill", name()) );
				}

			} else {

				enemy.sprite.showStatus( CharSprite.NEUTRAL,  enemy.defenseVerb() );
			}

		}

		@Override
		public void damage(int dmg, Object src) {
			int beforeHP = HP;
			super.damage(dmg, src);
			if (isAlive() && beforeHP > HT/2 && HP <= HT/2){
				HP = HT/2;
				Buff.prolong( Dungeon.hero, Blindness.class, Blindness.DURATION*1.5f );
				int i;
				do {
					i = Random.Int(Dungeon.level.length());
				} while (Dungeon.level.heroFOV[i]
						|| Dungeon.level.solid[i]
						|| Actor.findChar(i) != null
						|| PathFinder.getStep(i, Dungeon.level.exit(), Dungeon.level.passable) == -1);
				ScrollOfTeleportation.appear(this, i);
				state = WANDERING;
				GameScene.flash(0x80FFFFFF);
				GLog.w( Messages.get( this, "teleport" ));
			} else if (!isAlive()){
				Buff.prolong( Dungeon.hero, Blindness.class, Blindness.DURATION*3f );
				GameScene.flash(0x80FFFFFF);
			}
		}

	}

	public static class DarkFist extends YogFist {

		{
			spriteClass = FistSprite.Dark.class;

			canRangedInMelee = false;
		}

		@Override
		protected void incrementRangedCooldown() {
			//ranged attack has no cooldown
		}

		//used so resistances can differentiate between melee and magical attacks
		public static class DarkBolt{}

		@Override
		protected void zap() {
			spend( 1f );

			Invisibility.dispel(this);
			Char enemy = this.enemy;
			if (hit( this, enemy, true )) {

				enemy.damage( summonBonus(enemy, Random.NormalIntRange(10, 20)), new DarkBolt() );

				Light l = enemy.buff(Light.class);
				if (l != null){
					l.weaken(50);
				}

				if (!enemy.isAlive() && enemy == Dungeon.hero) {
					Badges.validateDeathFromEnemyMagic();
					Dungeon.fail( this );
					GLog.n( Messages.get(Char.class, "kill", name()) );
				}

			} else {

				enemy.sprite.showStatus( CharSprite.NEUTRAL,  enemy.defenseVerb() );
			}

		}

		@Override
		public void damage(int dmg, Object src) {
			int beforeHP = HP;
			super.damage(dmg, src);
			if (isAlive() && beforeHP > HT/2 && HP <= HT/2){
				HP = HT/2;
				Light l = Dungeon.hero.buff(Light.class);
				if (l != null){
					l.detach();
				}
				int i;
				do {
					i = Random.Int(Dungeon.level.length());
				} while (Dungeon.level.heroFOV[i]
						|| Dungeon.level.solid[i]
						|| Actor.findChar(i) != null
						|| PathFinder.getStep(i, Dungeon.level.exit(), Dungeon.level.passable) == -1);
				ScrollOfTeleportation.appear(this, i);
				state = WANDERING;
				GameScene.flash(0, false);
				GLog.w( Messages.get( this, "teleport" ));
			} else if (!isAlive()){
				Light l = Dungeon.hero.buff(Light.class);
				if (l != null){
					l.detach();
				}
				GameScene.flash(0, false);
			}
		}

	}

}
