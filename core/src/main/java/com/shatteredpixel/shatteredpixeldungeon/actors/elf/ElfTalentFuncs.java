/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 元素精灵天赋效果统一调度（仅作用于 Dungeon.hero，heroClass == ELEMENTAL_ELF）：
 * - 精灵飞行 EF_FLIGHT：双击英雄所在格进入漂浮 10/15 回合，冷却 450/420；
 * - 液蕴五行 EF_FIVE_ELEMENTS：饮用/投掷药水后，下次攻击/法杖远程命中附带随机元素负面效果
 *   2 回合（+2 强化池：额外可随机到眩晕/魅惑/恍惚，持续 4 回合）；
 * - 复苏 EF_REGROWTH：搜索时范围内被踩踏的草丛复苏，冷却 60/50；3格内植物被触发时冷却 -10；
 *   +2 复苏时束缚草丛中的敌人 2 回合；
 * - 素食之胃 EF_VEGGIE：可食用种子（恢复饥饿度并获得种子附加效果，只花 1 回合）；+2 时食用种子不花费回合、
 *   食用食物只花 1 回合，且草丛种子掉率 +5%。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.elf;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArmorShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Daze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ElementalGuardAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Levitation;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EarthGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnakeKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tendril;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ElementalStone;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.plants.TendrilPlant;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class ElfTalentFuncs {

	public static boolean isElf( Hero hero ){
		//本职业，或经"蜕变秘卷"获得元素精灵天赋的其他职业（各效果内部再按 hasTalent 判定）
		return hero != null && hero.isClassOrMeta( HeroClass.ELEMENTAL_ELF );
	}

	// ==================================================================
	// 精灵飞行（由背包上方的「飞行」独立按键触发）
	// ==================================================================

	/**
	 * 起飞：获得滑翔并进入冷却。
	 * 返回 true 表示本次点击已处理（成功起飞或已给出冷却提示）。
	 */
	public static boolean tryFly( Hero hero ){

		if (!isElf( hero ) || !hero.hasTalent( Talent.EF_FLIGHT )) return false;
		if (!hero.isAlive()) return false;

		//冷却中：提示并吃掉本次点击
		if (hero.buff( ElfFlightCooldown.class ) != null){
			GLog.w( Messages.get( ElfTalentFuncs.class, "flight_cd",
					(int)Math.ceil( hero.buff( ElfFlightCooldown.class ).cooldown() ) ) );
			return true;
		}

		int pts = hero.pointsInTalent( Talent.EF_FLIGHT );
		float turns = pts >= 2 ? 15f : 10f;
		float cooldown = pts >= 2 ? 420f : 450f;
		//冰霜法典：本局内永久削减冷却（下限1，reduce==0 时与原版一致）
		cooldown = Math.max( 1f, cooldown - hero.talentCooldownReduce() );

		Buff.prolong( hero, Levitation.class, turns );
		Buff.affect( hero, ElfFlightCooldown.class, cooldown );

		hero.sprite.operate( hero.pos );
		Sample.INSTANCE.play( Assets.Sounds.EVOKE );
		GLog.p( Messages.get( ElfTalentFuncs.class, "flight_on", (int)turns ) );

		return true;
	}

	// ==================================================================
	// 液蕴五行（药水 → 下次攻击/法杖命中附带随机元素负面效果）
	// ==================================================================

	/** 饮用/投掷药水后触发（Potion.drink / Potion.onThrow 调用）。 */
	public static void onPotion( Hero hero ){
		if (!isElf( hero ) || !hero.hasTalent( Talent.EF_FIVE_ELEMENTS )) return;
		Buff.affect( hero, FiveElementsBuff.class );
	}

	/** 攻击命中后触发（近战/投掷的 Char.attack 与法杖的 Wand.wandProc 调用）。 */
	public static void onAttackDealt( Hero hero, Char enemy ){
		if (!isElf( hero ) || enemy == null || !enemy.isAlive()) return;
		//只对敌方生效（友军/中立不吃元素附着）
		if (enemy.alignment == Char.Alignment.ALLY) return;

		FiveElementsBuff buff = hero.buff( FiveElementsBuff.class );
		if (buff == null) return;

		buff.consume( hero, enemy );
	}

	// ==================================================================
	// 复苏（搜索复苏草丛；植物触发减少冷却）
	// ==================================================================

	/** 搜索时触发（Hero.search intentional 分支调用）。distance = 本次搜索半径。 */
	public static void onSearch( Hero hero, int distance ){

		if (!isElf( hero ) || !hero.hasTalent( Talent.EF_REGROWTH )) return;
		if (Dungeon.level == null) return;
		if (hero.buff( RegrowthCooldown.class ) != null) return;

		int pts = hero.pointsInTalent( Talent.EF_REGROWTH );
		int range = Math.min( Math.max( distance, 1 ), 3 );

		int w = Dungeon.level.width();
		int cx = hero.pos % w;
		int cy = hero.pos / w;

		boolean found = false;
		for (int y = Math.max( 0, cy - range ); y <= Math.min( Dungeon.level.height() - 1, cy + range ); y++ ){
			for (int x = Math.max( 0, cx - range ); x <= Math.min( w - 1, cx + range ); x++ ){

				int c = x + y * w;
				int terrain = Dungeon.level.map[c];
				if (terrain != Terrain.GRASS && terrain != Terrain.FURROWED_GRASS) continue;

				Level.set( c, Terrain.HIGH_GRASS );
				GameScene.updateMap( c );
				if (Dungeon.level.heroFOV[c]){
					CellEmitter.get( c ).burst( LeafParticle.LEVEL_SPECIFIC, 4 );
				}
				found = true;

				//+2：复苏时束缚在草丛中的敌人 2 回合（蜘蛛网同款定身 Roots）
				if (pts >= 2){
					Char ch = Actor.findChar( c );
					if (ch != null && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY){
						Buff.prolong( ch, Roots.class, 2f );
					}
				}
			}
		}

		if (found){
			Buff.affect( hero, RegrowthCooldown.class, pts >= 2 ? 50f : 60f );
			GLog.p( Messages.get( ElfTalentFuncs.class, "regrowth_on" ) );
		}
	}

	/** 植物被触发时（Plant.trigger 调用）：3格内植物的触发使复苏冷却 -10。 */
	public static void onPlantTriggered( int pos ){

		Hero hero = Dungeon.hero;
		if (!isElf( hero ) || !hero.hasTalent( Talent.EF_REGROWTH )) return;
		if (Dungeon.level == null || pos < 0 || pos >= Dungeon.level.length()) return;
		if (Dungeon.level.distance( hero.pos, pos ) > 3) return;
		RegrowthCooldown cd = hero.buff( RegrowthCooldown.class );
		if (cd == null) return;

		//「-10 回合冷却」：postpone 只能延长不能缩短，故直接削减剩余冷却
		cd.reduceBy( 10f );
	}

	// ==================================================================
	// 素食之胃（可食用种子；+2 种子不花回合、食物只花1回合、草丛种子掉率+5%）
	// ==================================================================

	public static boolean canEatSeed( Hero hero ){
		return isElf( hero ) && hero.hasTalent( Talent.EF_VEGGIE );
	}

	/** 食用种子结算：恢复 100 点饥饿度（注释级数值，不显示）。 */
	public static void onSeedEaten( Hero hero ){
		if (!isElf( hero )) return;

		Buff.affect( hero, Hunger.class ).satisfy( 100f );
		GLog.i( Messages.get( ElfTalentFuncs.class, "seed_eaten" ) );
	}

	/** 食物耗时挂钩（Food.eatingTime 调用）：+2 时食物只花1回合。 */
	public static boolean veggieQuickEat( Hero hero ){
		return isElf( hero ) && hero.hasTalent( Talent.EF_VEGGIE )
				&& hero.pointsInTalent( Talent.EF_VEGGIE ) >= 2;
	}

	/** 食用种子是否不花费回合（+2 生效）。 */
	public static boolean veggieFreeSeed( Hero hero ){
		return isElf( hero ) && hero.hasTalent( Talent.EF_VEGGIE )
				&& hero.pointsInTalent( Talent.EF_VEGGIE ) >= 2;
	}

	/** 草丛种子掉落概率倍率（+2 时 +5%）。 */
	public static float seedDropMultiplier( Hero hero ){
		if (hero == null || !isElf( hero ) || !hero.hasTalent( Talent.EF_VEGGIE )) return 1f;
		return hero.pointsInTalent( Talent.EF_VEGGIE ) >= 2 ? 1.05f : 1f;
	}

	// ==================================================================
	// 状态 Buff
	// ==================================================================

	/** 精灵飞行冷却（隐藏数值显示在图标上，随存档保留）。 */
	public static class ElfFlightCooldown extends FlavourBuff {
		{
			revivePersists = true;
		}
		@Override
		public int icon(){ return BuffIndicator.TIME; }
		@Override
		public void tintIcon( Image icon ){ icon.hardlight( 0.4f, 0.9f, 1f ); }
		@Override
		public float iconFadePercent(){
			float full = target instanceof Hero && ((Hero)target).pointsInTalent( Talent.EF_FLIGHT ) >= 2 ? 420f : 450f;
			return Math.max( 0f, visualcooldown() / full );
		}
	}

	/** 复苏冷却（3格内植物被触发时 -10）。 */
	public static class RegrowthCooldown extends FlavourBuff {
		{
			revivePersists = true;
		}
		@Override
		public int icon(){ return BuffIndicator.TIME; }
		@Override
		public void tintIcon( Image icon ){ icon.hardlight( 0.45f, 1f, 0.45f ); }
		@Override
		public float iconFadePercent(){
			float full = target instanceof Hero && ((Hero)target).pointsInTalent( Talent.EF_REGROWTH ) >= 2 ? 50f : 60f;
			return Math.max( 0f, visualcooldown() / full );
		}

		/** 直接削减剩余冷却（postpone 只能延长、无法缩短）；减到 0 立即结束。 */
		public void reduceBy( float turns ){
			spendConstant( -turns );
			if (cooldown() <= 0f) detach();
		}
	}

	/** 液蕴五行待发状态：命中时消耗并施加随机元素负面效果。 */
	public static class FiveElementsBuff extends Buff {

		{
			type = buffType.POSITIVE;
			announced = true;
			revivePersists = true;
		}

		@Override
		public boolean act(){
			//不随回合衰减，直到命中用掉
			spend( TICK );
			return true;
		}

		/** 消耗本次待发：随机施加元素负面效果（+2 强化池含眩晕/魅惑/恍惚）。 */
		public void consume( Hero hero, Char enemy ){

			int pts = hero.pointsInTalent( Talent.EF_FIVE_ELEMENTS );
			float turns = pts >= 2 ? 4f : 2f;

			//基础池：流血/麻痹/中毒/灼烧/虚弱；强化池（+2）：眩晕/魅惑/恍惚
			int poolSize = pts >= 2 ? 8 : 5;
			int pick = Random.Int( poolSize );

			boolean applied = false;
			switch (pick){
				case 0: {
					Bleeding bleed = Buff.affect( enemy, Bleeding.class );
					if (bleed != null && bleed.target == enemy){
						bleed.set( turns );
						applied = true;
					}
					break;
				}
				case 1: {
					applied = applyTimed( enemy, Paralysis.class, turns );
					break;
				}
				case 2: {
					Poison poison = Buff.affect( enemy, Poison.class );
					if (poison != null && poison.target == enemy){
						poison.set( turns );
						applied = true;
					}
					break;
				}
				case 3: {
					Burning burning = Buff.affect( enemy, Burning.class );
					if (burning != null && burning.target == enemy){
						burning.reignite( enemy, turns );
						applied = true;
					}
					break;
				}
				case 4: {
					applied = applyTimed( enemy, Weakness.class, turns );
					break;
				}
				case 5: {
					applied = applyTimed( enemy, Vertigo.class, turns );
					break;
				}
				case 6: {
					Charm charm = Buff.affect( enemy, Charm.class, turns );
					if (charm != null && charm.target == enemy){
						charm.object = hero.id();
						applied = true;
					}
					break;
				}
				case 7: {
					applied = applyTimed( enemy, Daze.class, turns );
					break;
				}
			}

			if (applied){
				if (enemy.sprite != null){
					enemy.sprite.showStatus( CharSprite.NEGATIVE,
							Messages.get( ElfTalentFuncs.class, "five_elements_hit" ) );
				}
				Sample.INSTANCE.play( Assets.Sounds.DEBUFF );
			}

			detach();
		}

		/** 免疫/阶段转换的 BOSS 会拒绝附加 buff（返回实例 target 为 null），统一判空。 */
		private static boolean applyTimed( Char target, Class<? extends FlavourBuff> cls, float turns ){
			FlavourBuff b = Buff.affect( target, cls, turns );
			return b != null && b.target == target;
		}

		@Override
		public int icon(){ return BuffIndicator.UPGRADE; }
		@Override
		public void tintIcon( Image icon ){ icon.hardlight( 0.5f, 1f, 0.85f ); }
		@Override
		public String desc(){ return Messages.get( this, "desc" ); }
	}

	// ==================================================================
	// T2：生机绽放（每击杀 5 个敌人触发一次：生成植物 / +2 四周生成草丛）
	// ==================================================================

	/** 生机绽放触发所需的击杀数。 */
	public static final int BLOOM_KILLS_PER_TRIGGER = 5;

	/**
	 * 每个敌人被击杀时累计计数，满 5 次时在本次击杀位置生成 1 个随机植物（+2 同时四周长草），随后清零。
	 * 计数为英雄身上的隐藏 Buff，跨层/读档保留。
	 */
	public static void onHeroKill( Hero hero, Char killed ){

		if (!isElf( hero ) || !hero.hasTalent( Talent.EF_BLOOM )) return;
		if (Dungeon.level == null || killed == null) return;

		int pos = killed.pos;
		if (pos < 0 || pos >= Dungeon.level.length()) return;

		//击杀计数（满 5 次触发；未满直接返回）
		BloomChargeBuff charge = Buff.affect( hero, BloomChargeBuff.class );
		if (charge == null || charge.target != hero) return;
		if (charge.addKill() < BLOOM_KILLS_PER_TRIGGER) return;
		charge.reset();

		//触发位置生成 1 个随机植物（与草丛掉落同池）
		Item seedItem = Generator.random( Generator.Category.SEED );
		if (seedItem instanceof Plant.Seed){
			Dungeon.level.plant( (Plant.Seed) seedItem, pos );
		}

		//+2：仅在触发植物生成的这一次，四周空位生成草丛
		if (hero.pointsInTalent( Talent.EF_BLOOM ) >= 2){
			for (int i : PathFinder.NEIGHBOURS8){
				int c = pos + i;
				if (c < 0 || c >= Dungeon.level.length()) continue;
				int t = Dungeon.level.map[c];
				if (t == Terrain.EMPTY || t == Terrain.EMPTY_DECO || t == Terrain.EMBERS || t == Terrain.GRASS){
					Level.set( c, Terrain.HIGH_GRASS );
					GameScene.updateMap( c );
				}
			}
		}
	}

	/** 生机绽放击杀计数（隐藏，跨层/读档保留；满 5 次触发后清零）。 */
	public static class BloomChargeBuff extends Buff {

		{
			revivePersists = true;
		}

		private int kills = 0;

		@Override
		public int icon(){ return BuffIndicator.NONE; }

		@Override
		public boolean act(){
			spend( TICK );
			return true;
		}

		/** 记一次击杀并返回当前计数。 */
		public int addKill(){
			return ++kills;
		}

		/** 触发后清零。 */
		public void reset(){
			kills = 0;
		}

		private static final String KILLS = "kills";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( KILLS, kills );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			kills = bundle.getInt( KILLS );
		}
	}

	// ==================================================================
	// T2：丛林之隐（经过草丛不践踏；草丛中隐身 / +2 离草后隐身3回合）
	// ==================================================================

	/** 由 HighGrass.trample 在"不践踏"分支挂载/刷新（含天赋门槛判定）。 */
	public static void ensureJungleStealth( Hero hero ){
		if (!isElf( hero ) || !hero.hasTalent( Talent.EF_JUNGLE )) return;
		Buff.affect( hero, JungleStealthBuff.class );
	}

	/** 丛林之隐隐形维护（隐藏状态，不显示图标）。 */
	public static class JungleStealthBuff extends Buff {

		{
			revivePersists = true;
		}

		//先于 Invisibility（BUFF_PRIO）行动，本回合才能在其过期/被打断前读到真实状态
		{
			actPriority = BUFF_PRIO + 1;
		}

		//上回合是否由本天赋授予了隐身（用于识别"隐身被打断"）
		private boolean hadInvis = false;
		//剩余封锁回合：草丛中隐身被打断后，2 回合内不再授予隐身
		private int lockout = 0;

		@Override
		public int icon(){ return BuffIndicator.NONE; }

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !isElf( hero ) || !hero.hasTalent( Talent.EF_JUNGLE )){
				detach();
				return true;
			}

			//草丛中隐身（高草与犁痕草都算草丛；丛林之隐下走过的正是犁痕草）
			int terrain = Dungeon.level != null ? Dungeon.level.map[hero.pos] : -1;
			boolean inGrass = terrain == Terrain.HIGH_GRASS || terrain == Terrain.FURROWED_GRASS;

			//草丛中打破隐身：此前授予的隐身本回合消失（被攻击/施法等主动行为打断）→ 封锁 2 回合
			if (inGrass && hadInvis && hero.buff( Invisibility.class ) == null){
				lockout = 2;
				hadInvis = false;
			}

			if (lockout > 0){
				lockout--;
				spend( TICK );
				return true;
			}

			if (inGrass){
				int pts = hero.pointsInTalent( Talent.EF_JUNGLE );
				//+1：在草丛中隐身（每回合刷新 1 回合）；+2：离开草丛后隐身仍持续3回合
				Buff.prolong( hero, Invisibility.class, pts >= 2 ? 3f : 1f );
				hadInvis = true;
			} else {
				hadInvis = false;
			}

			spend( TICK );
			return true;
		}

		private static final String HAD_INVIS = "had_invis";
		private static final String LOCKOUT   = "lockout";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( HAD_INVIS, hadInvis );
			bundle.put( LOCKOUT, lockout );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			hadInvis = bundle.getBoolean( HAD_INVIS );
			lockout = bundle.getInt( LOCKOUT );
		}
	}

	// ==================================================================
	// T2：元素之杖（基于元素之石当前元素的法杖命中效果）
	// ==================================================================

	/** 命中前的额外伤害：金元素为额外魔法伤害（1~3 / 2~4）。 */
	public static int onElementalWandDamageBonus( Hero hero ){
		if (!isElf( hero ) || !hero.hasTalent( Talent.EF_STAFF )) return 0;
		if (stoneElement( hero ) != ElementalStone.Element.METAL) return 0;
		return hero.pointsInTalent( Talent.EF_STAFF ) >= 2 ? Random.IntRange( 2, 4 ) : Random.IntRange( 1, 3 );
	}

	/** 命中后的五行效果：水=冻结 / 火=灼烧 / 木=束缚 / 土=额外物理（低于50%血再按实际伤害追伤）。 */
	public static void onElementalWandHit( Hero hero, Char enemy, int hpLost ){

		if (!isElf( hero ) || !hero.hasTalent( Talent.EF_STAFF )) return;
		if (enemy == null || !enemy.isAlive()) return;

		ElementalStone.Element element = stoneElement( hero );
		if (element == null) return;

		int pts = hero.pointsInTalent( Talent.EF_STAFF );

		switch (element){
			case WATER: {
				//冻结 1/2 回合（原版硬控冻结 Frost；免疫单位 Buff.affect 会返回 null，无需处理）
				Buff.affect( enemy, Frost.class, pts >= 2 ? 2f : 1f );
				break;
			}
			case FIRE: {
				Burning burning = Buff.affect( enemy, Burning.class );
				if (burning != null && burning.target == enemy){
					burning.reignite( enemy, pts >= 2 ? 3f : 2f );
				}
				break;
			}
			case WOOD: {
				//束缚（蜘蛛网同款定身 Roots）1/2 回合
				Buff.prolong( enemy, Roots.class, pts >= 2 ? 2f : 1f );
				break;
			}
			case EARTH: {
				//额外物理伤害 2/3 点；敌人生命低于50%时再按该次实际伤害的 35%/50% 追伤
				int flat = pts >= 2 ? 3 : 2;
				enemy.damageFromPhysicalAttack( flat, hero );

				if (enemy.isAlive() && hpLost > 0 && enemy.HP / (float)enemy.HT < 0.5f){
					enemy.damageFromPhysicalAttack( Math.round( hpLost * (pts >= 2 ? 0.5f : 0.35f) ), hero );
				}
				break;
			}
			case METAL: {
				//金元素加值已在命中前伤害中处理
				break;
			}
			case ELECTRIC:
			case DARK: {
				//电/暗不参与元素之杖的命中附加效果（与「元素增幅」对电/暗的排除口径一致）
				break;
			}
		}
	}

	/** 读取当前元素之石（神器位优先，其次背包）的当前元素；没有则返回 null。 */
	private static ElementalStone.Element stoneElement( Hero hero ){
		ElementalStone stone = null;
		if (hero.belongings.artifact instanceof ElementalStone){
			stone = (ElementalStone) hero.belongings.artifact;
		} else {
			stone = hero.belongings.getItem( ElementalStone.class );
		}
		return stone != null ? stone.element : null;
	}

	// ==================================================================
	// T2：珍馐蜜露（露水治疗/饱食度/掉落率）
	// ==================================================================

	public static float dewHealMultiplier( Hero hero ){
		if (hero == null || !isElf( hero ) || !hero.hasTalent( Talent.EF_NECTAR )) return 1f;
		return hero.pointsInTalent( Talent.EF_NECTAR ) >= 2 ? 1.4f : 1.25f;
	}

	/** 每滴露水恢复的饱食度（0=无天赋）。 */
	public static float dewSatiety( Hero hero ){
		if (hero == null || !isElf( hero ) || !hero.hasTalent( Talent.EF_NECTAR )) return 0f;
		return hero.pointsInTalent( Talent.EF_NECTAR ) >= 2 ? 20f : 15f;
	}

	/** 露水掉落概率倍率。 */
	public static float dewDropMultiplier( Hero hero ){
		if (hero == null || !isElf( hero ) || !hero.hasTalent( Talent.EF_NECTAR )) return 1f;
		return hero.pointsInTalent( Talent.EF_NECTAR ) >= 2 ? 1.3f : 1.15f;
	}

	// ==================================================================
	// T2：来自森林的伙伴（元素魔杖充能耗尽 → 召唤蛇群 + 护盾）
	// ==================================================================

	/** 元素魔杖把充能耗尽时触发（ElementalWand.wandUsed 调用）。 */
	public static void onWandDepleted( Hero hero ){

		if (!isElf( hero ) || !hero.hasTalent( Talent.EF_COMPANION )) return;
		if (hero.buff( ForestCompanionCooldown.class ) != null) return;
		if (Dungeon.level == null) return;

		int pts = hero.pointsInTalent( Talent.EF_COMPANION );

		//2格内空格召唤：+1 两条蛇 / +2 一条蛇王
		ArrayList<Integer> cells = summonCells( hero, 2, pts >= 2 ? 1 : 2 );
		if (pts >= 2){
			if (!cells.isEmpty()){
				spawnAlly( new SnakeKing(), cells.get( 0 ) );
			}
		} else {
			for (int c : cells){
				spawnAlly( new Snake(), c );
			}
		}

		//护盾：4/6 点，持续 6 回合（期满整体消失）
		ArmorShieldBuff shield = Buff.affect( hero, ArmorShieldBuff.class );
		if (shield != null){
			shield.setBlock( pts >= 2 ? 6 : 4, false, 6f );
		}

		//冷却：80/100 回合
		Buff.affect( hero, ForestCompanionCooldown.class, pts >= 2 ? 100f : 80f );

		GLog.p( Messages.get( ElfTalentFuncs.class, "companion_on" ) );
	}

	/** 以英雄为中心 range 格内、最多 max 个可站立空格（随机取）。 */
	private static ArrayList<Integer> summonCells( Hero hero, int range, int max ){
		ArrayList<Integer> cells = new ArrayList<>();
		if (Dungeon.level == null) return cells;

		for (int c = 0; c < Dungeon.level.length(); c++){
			if (Dungeon.level.distance( c, hero.pos ) > range) continue;
			if (!Dungeon.level.passable[c]) continue;
			if (Actor.findChar( c ) != null) continue;
			cells.add( c );
		}

		ArrayList<Integer> result = new ArrayList<>();
		while (result.size() < max && !cells.isEmpty()){
			result.add( cells.remove( Random.Int( cells.size() ) ) );
		}
		return result;
	}

	private static void spawnAlly( Mob mob, int pos ){
		mob.alignment = Char.Alignment.ALLY;
		mob.state = mob.HUNTING;
		Buff.affect( mob, ElementalGuardAlly.class );
		//召唤物 15 回合后消散（+1 双蛇、+2 蛇王一致）
		Buff.affect( mob, ForestCompanionAlly.class );
		GameScene.add( mob );
		ScrollOfTeleportation.appear( mob, pos );
	}

	/** 来自森林的伙伴召唤物：存在 15 回合后自动消散（不产生掉落/经验）。 */
	public static class ForestCompanionAlly extends AllyBuff {

		{
			type = buffType.POSITIVE;
		}

		public static final float DURATION = 15f;
		private float turns = DURATION;

		@Override
		public int icon(){ return BuffIndicator.NONE; }

		@Override
		public boolean act(){
			if (target == null || !target.isAlive()){
				detach();
				return true;
			}
			spend( TICK );
			turns -= TICK;
			if (turns <= 0f){
				//到期消散：die 会经由 Char.onRemove 自动摘除本 buff，重复 detach 亦安全
				target.die( null );
				detach();
				return true;
			}
			return true;
		}

		private static final String TURNS = "turns";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( TURNS, turns );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			turns = bundle.getFloat( TURNS );
		}
	}

	/** 来自森林的伙伴冷却（随存档保留）。 */
	public static class ForestCompanionCooldown extends FlavourBuff {
		{
			revivePersists = true;
		}
		@Override
		public int icon(){ return BuffIndicator.TIME; }
		@Override
		public void tintIcon( Image icon ){ icon.hardlight( 0.5f, 1f, 0.6f ); }
		@Override
		public float iconFadePercent(){
			float full = target instanceof Hero && ((Hero)target).pointsInTalent( Talent.EF_COMPANION ) >= 2 ? 100f : 80f;
			return Math.max( 0f, visualcooldown() / full );
		}
	}

	// ==================================================================
	// T3 通用：自适应魔法石（耗尽元素之石最后一点充能 → 法杖等级临时强化）
	// ==================================================================

	/** 自适应魔法石：元素之石无需装备也可使用/充能。 */
	public static boolean adaptiveStoneUnlocked( Hero hero ){
		return isElf( hero ) && hero.pointsInTalent( Talent.EF_ADAPTIVE_STONE ) > 0;
	}

	/** 元素之石最后一次充能被消耗时触发（ElementalStone.afterRelease 调用）。 */
	public static void onStoneChargeDepleted( Hero hero ){

		int pts = hero.pointsInTalent( Talent.EF_ADAPTIVE_STONE );
		if (pts <= 0) return;

		//+1：1级1次 / +2：2级1次 / +3：2级2次
		int bonus = pts >= 2 ? 2 : 1;
		int uses = pts >= 3 ? 2 : 1;

		AdaptiveStonePower power = Buff.affect( hero, AdaptiveStonePower.class );
		if (power != null && power.target == hero){
			power.apply( bonus, uses );
			GLog.p( Messages.get( ElfTalentFuncs.class, "adaptive_stone_on", bonus, uses ) );
		}
	}

	/** 任意法杖施放一次后消耗一次（Wand.wandUsed 调用；共享次数池，用完消失）。 */
	public static void onAdaptiveStoneWandUsed( Hero hero ){
		AdaptiveStonePower power = hero.buff( AdaptiveStonePower.class );
		if (power != null) power.consume();
	}

	/** 当前的法杖等级临时加成（Wand.buffedLvl 调用；无 → 0）。 */
	public static int adaptiveStoneBonus( Char ch ){
		if (!(ch instanceof Hero)) return 0;
		AdaptiveStonePower power = ch.buff( AdaptiveStonePower.class );
		return power != null ? power.bonus : 0;
	}

	/**
	 * 自适应魔法石·法杖等级临时强化（跨法杖共享次数池）：
	 * - 触发：使用元素之石最后一点充能（触发当次为石头使用，不计入次数池）；
	 * - 消耗：任意法杖施放一次（wandUsed）消耗一次，用完消失；
	 * - 再次触发（未用完时）：取最强刷新——等级取大、剩余次数取大（不叠加）；
	 * - 读档保留（revivePersists + bundle）。
	 */
	public static class AdaptiveStonePower extends Buff {

		{
			type = buffType.POSITIVE;
			revivePersists = true;
		}

		public int bonus = 0;	//法杖等级加成（+1/+2）
		public int uses = 0;	//剩余施法次数

		public void apply( int bonus, int uses ){
			this.bonus = Math.max( this.bonus, bonus );
			this.uses = Math.max( this.uses, uses );
		}

		public void consume(){
			uses--;
			if (uses <= 0) detach();
		}

		@Override
		public int icon(){ return BuffIndicator.WAND; }

		@Override
		public void tintIcon( Image icon ){ icon.hardlight( 0.35f, 0.6f, 1f ); }

		@Override
		public String iconTextDisplay(){ return "+" + bonus; }

		@Override
		public float iconFadePercent(){ return uses >= 2 ? 1f : 0f; }

		@Override
		public String desc(){ return Messages.get( this, "desc", bonus, uses ); }

		private static final String BONUS = "bonus";
		private static final String USES = "uses";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( BONUS, bonus );
			bundle.put( USES, uses );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			bonus = bundle.getInt( BONUS );
			uses = bundle.getInt( USES );
		}
	}

	// ==================================================================
	// T3 木灵专精本体（木元素防御 / 法杖命中触发周围植物）
	// ==================================================================

	/** 木灵专精：木元素时被动的防御加成（返回护甲值，drRoll 以 0~X 掷骰；非木灵/非木元素 → 0）。 */
	public static int woodSpiritArmor( Char ch ){

		if (!(ch instanceof Hero)) return 0;
		Hero hero = (Hero) ch;
		if (hero.subClass != HeroSubClass.WOOD_SPIRIT) return 0;

		ElementalStone stone = hero.belongings != null ? hero.belongings.getItem( ElementalStone.class ) : null;
		if (stone == null || stone.element != ElementalStone.Element.WOOD) return 0;

		return Math.round( 2 + 0.25f * hero.lvl );
	}

	/** 木灵专精：任意法杖命中敌人时，其周围1格的植物直接对其触发（Wand.wandProc 调用）。 */
	public static void onWandHitTriggerPlants( Char target ){

		if (target == null || !target.isAlive()) return;
		if (target.alignment != Char.Alignment.ENEMY) return;

		Hero hero = Dungeon.hero;
		if (hero == null || hero.subClass != HeroSubClass.WOOD_SPIRIT) return;
		if (Dungeon.level == null) return;

		//先收集再触发：植物触发会拔除自身，避免遍历中修改集合
		ArrayList<Plant> around = new ArrayList<>();
		for (Plant p : Dungeon.level.plants.valueList()){
			if (p != null && Dungeon.level.distance( target.pos, p.pos ) <= 1){
				around.add( p );
			}
		}

		for (Plant p : around){
			//触发过程可能连锁移除其他植物，逐一校验仍在原位
			if (Dungeon.level.plants.get( p.pos ) != p) continue;
			p.triggerFor( target );
		}
	}

	// ==================================================================
	// T3 木灵专精：腐莓触手（元素魔杖充能计数 / 种子成熟跟踪 / 光环狂暴）
	// ==================================================================

	/** 元素魔杖每次"释放"计数（ElementalWand.wandUsed 调用）。 */
	public static void onElementalWandWoodCharge( Hero hero ){

		if (hero == null || hero.subClass != HeroSubClass.WOOD_SPIRIT) return;

		TendrilChargeBuff charge = Buff.affect( hero, TendrilChargeBuff.class );
		charge.count = Math.min( 3, charge.count + 1 );
	}

	/** 元素魔杖命中敌人：每 3 次释放后的首次命中，在敌人身边生成腐莓触手（ElementalWand.onZap 调用）。 */
	public static void onElementalWandWoodHit( Hero hero, Char enemy ){

		if (hero == null || enemy == null || !enemy.isAlive()) return;
		if (enemy.alignment != Char.Alignment.ENEMY) return;
		if (hero.subClass != HeroSubClass.WOOD_SPIRIT) return;
		if (Dungeon.level == null) return;

		TendrilChargeBuff charge = hero.buff( TendrilChargeBuff.class );
		if (charge == null || charge.count < 3) return;

		int spot = ElementalStoneFuncs.findEmptyCellNear( enemy.pos );
		if (spot == -1) return;

		charge.count = 0;
		Tendril.spawn( hero, spot, 5f );
		GLog.p( Messages.get( ElfTalentFuncs.class, "tendril_grown" ) );
	}

	/** 腐莓触手之种种下（Level.plant 统一钩子）：2 回合后原地变为触手（木灵专精专属）。 */
	public static void onTendrilSeedPlanted( int cell, Plant plant ){
		if (!(plant instanceof TendrilPlant)) return;

		Hero hero = Dungeon.hero;
		if (hero == null) return;
		if (hero.subClass != HeroSubClass.WOOD_SPIRIT) return;
		if (Dungeon.level == null) return;
		if (cell < 0 || cell >= Dungeon.level.length()) return;

		TendrilSprouts sprouts = Buff.affect( hero, TendrilSprouts.class );
		sprouts.add( cell, Dungeon.depth, 2 );
	}

	/**
	 * 木灵专精：草丛掉落种子时的专属替换——10% 概率改为腐莓触手之种（仅木灵专精可获得）。
	 * 返回 null 表示使用常规种子掉落（HighGrass.trample 调用）。
	 */
	public static Item woodSpiritGrassSeed( Hero hero ){
		if (hero == null || hero.subClass != HeroSubClass.WOOD_SPIRIT) return null;
		if (Random.Float() >= 0.10f) return null;
		return new TendrilPlant.Seed();
	}

	/** 召唤物造成实际伤害后的回调（Char.damage 实际扣血处调用）：腐莓触手吸血 / 灵壤守卫金附着金币。 */
	public static void onSummonDealtDamage( Char victim, int actual, Object src ){

		if (victim == null) return;

		if (src instanceof Tendril){
			((Tendril) src).onDealtActualDamage( actual );
		} else if (src instanceof EarthGuard){
			EarthGuard guard = (EarthGuard) src;
			if (guard.blessedHit){
				guard.blessedHit = false;
				if (actual > 0 && Dungeon.level != null){
					Dungeon.level.drop( new Gold( actual ), victim.pos ).sprite.drop( victim.pos );
				}
			}
		}
	}

	/** 元素魔杖"每3次释放"计数（隐藏；随存档保留）。 */
	public static class TendrilChargeBuff extends Buff {

		{
			revivePersists = true;
		}

		public int count = 0;

		@Override
		public int icon(){ return BuffIndicator.NONE; }

		private static final String COUNT = "count";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( COUNT, count );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			count = bundle.getInt( COUNT );
		}
	}

	/** 腐莓触手幼苗成熟跟踪（隐藏；随存档保留；离开该层暂停计时）。 */
	public static class TendrilSprouts extends Buff {

		{
			revivePersists = true;
		}

		private static final int MAX_TRACKED = 50;

		private int[] cells = new int[0];
		private int[] depths = new int[0];
		private int[] turns = new int[0];

		@Override
		public int icon(){ return BuffIndicator.NONE; }

		public void add( int cell, int depth, int turnsLeft ){

			//原地补种：同格同层只保留一个计时
			for (int i = 0; i < cells.length; i++){
				if (cells[i] == cell && depths[i] == depth){
					turns[i] = Math.max( turns[i], turnsLeft );
					return;
				}
			}

			if (cells.length >= MAX_TRACKED) return;

			int n = cells.length;
			int[] c2 = new int[n+1];
			int[] d2 = new int[n+1];
			int[] t2 = new int[n+1];
			System.arraycopy( cells, 0, c2, 0, n );
			System.arraycopy( depths, 0, d2, 0, n );
			System.arraycopy( turns, 0, t2, 0, n );
			c2[n] = cell;
			d2[n] = depth;
			t2[n] = turnsLeft;
			cells = c2; depths = d2; turns = t2;
		}

		@Override
		public boolean act(){

			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || Dungeon.level == null){
				detach();
				return true;
			}

			ArrayList<Integer> keep = new ArrayList<>();
			for (int i = 0; i < cells.length; i++){

				//仅在本层计时；离开该层时暂停
				if (depths[i] != Dungeon.depth){
					keep.add( i );
					continue;
				}

				turns[i] -= 1;
				if (turns[i] > 0){
					keep.add( i );
					continue;
				}

				//成熟：幼苗仍在原位 → 拔除并原地（或最近空格）长出腐莓触手（20回合）
				if (Dungeon.level.plants.get( cells[i] ) instanceof TendrilPlant){
					int spot = ElementalStoneFuncs.findEmptyCellNear( cells[i] );
					if (spot == -1){
						turns[i] = 1; //无空位：下回合再试
						keep.add( i );
						continue;
					}
					Dungeon.level.uproot( cells[i] );
					if (Dungeon.level.heroFOV[cells[i]]){
						CellEmitter.get( cells[i] ).burst( LeafParticle.GENERAL, 6 );
					}
					Tendril.spawn( hero, spot, 20f );
					GLog.p( Messages.get( ElfTalentFuncs.class, "tendril_matured" ) );
				}
			}

			int n = keep.size();
			int[] c2 = new int[n];
			int[] d2 = new int[n];
			int[] t2 = new int[n];
			for (int i = 0; i < n; i++){
				int j = keep.get( i );
				c2[i] = cells[j]; d2[i] = depths[j]; t2[i] = turns[j];
			}
			cells = c2; depths = d2; turns = t2;

			if (cells.length == 0){
				detach();
				return true;
			}

			spend( TICK );
			return true;
		}

		private static final String CELLS = "cells";
		private static final String DEPTHS = "depths";
		private static final String TURNS = "turns";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( CELLS, cells );
			bundle.put( DEPTHS, depths );
			bundle.put( TURNS, turns );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			cells = bundle.getIntArray( CELLS );
			depths = bundle.getIntArray( DEPTHS );
			turns = bundle.getIntArray( TURNS );
		}
	}

	/** 绽放 T4「连体」：每死亡一个腐莓触手（含到期消散），其他存活触手获得临时最大生命与攻击（+3/+4 另加 0~1 防御）。可叠加。 */
	public static void onTendrilDied( Tendril dead ){

		Hero hero = Dungeon.hero;
		if (!isElf( hero )) return;
		if (Dungeon.level == null) return;

		int pts = hero.pointsInTalent( Talent.EF_BLOOM_BOND );
		if (pts <= 0) return;

		int hpBonus = 1 + pts;			//2/3/4/5
		int atkMax = pts;				//0~1/0~2/0~3/0~4
		int defMax = pts >= 3 ? 1 : 0;	//+3/+4：0~1

		for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )){
			if (m == dead || !(m instanceof Tendril)) continue;
			if (!m.isAlive()) continue;

			Tendril t = (Tendril) m;
			t.addBondBonus( hpBonus,
					Random.IntRange( 0, atkMax ),
					defMax > 0 ? Random.IntRange( 0, defMax ) : 0 );
		}
	}

	/** 木元素部署范围内触手狂暴：光环每回合刷新；离圈后自然结束（+50%攻速）。 */
	public static class TendrilFrenzy extends FlavourBuff {

		{
			revivePersists = true;
		}

		@Override
		public int icon(){ return BuffIndicator.HASTE; }

		@Override
		public void tintIcon( Image icon ){ icon.hardlight( 1f, 0.6f, 0.2f ); }

		@Override
		public float iconFadePercent(){ return 0f; }

		@Override
		public String desc(){ return Messages.get( this, "desc" ); }
	}
}