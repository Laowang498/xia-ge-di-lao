/*
 * 虾哥地牢 · 强化石·战士（斩将先锋/持盾勇士）×狂战士专精「愤怒」系统。
 *
 * 强化石任一方向下，狂战士原版专精（受伤积怒→狂暴激活）整体停用，替换为击杀驱动的愤怒系统：
 *   每击杀一个敌人 → 叠 1 层愤怒：伤害增幅 +10%（召唤物 +3%）、移速 +15%（两者均封顶 50%），
 *   持续 5 回合（再次击杀刷新时长，层数保留）；并按「该敌人对自身造成的总实际伤害」的 20% 恢复生命。
 * 天赋（方向版，复用原点数）：
 *   洪荒之怒   ：愤怒效果结束后可存续 10/15/20 回合，期间全部效果减半；存续期间击杀回到满效果并叠层。
 *   不朽骤雨   ：吸血恢复值 30%/40%/50%；愤怒期间额外获得 10%/15%/20% 防御（护甲DR面板×N%）；
 *                +3 与某敌人战斗中自身血量低于 15% → 立刻恢复该敌人累计伤害值 50% 的血量（每个敌人一次）。
 *   怒气狂魔   ：（原怒气导魔改名）狂暴药水的狂暴 buff 属性（攻击 +25%/吸血 15%）对自身提升 15%/25%/40%。
 * 序列化：WarriorRage（层数/时长/存续）与 EnemyDamageTracker（敌 id→累计伤害、已触发低血恢复标记）全部入档。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.warrior;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Berserk;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

public final class BerserkerRageFuncs {

	private BerserkerRageFuncs(){
		//工具类：禁止实例化
	}

	/** 愤怒单层伤害增幅（召唤物为 3%）。 */
	private static final float DMG_PER_STACK  = 0.10f;
	private static final float SUMMON_PER_STACK = 0.03f;
	/** 愤怒单层移速增幅。 */
	private static final float SPEED_PER_STACK = 0.15f;
	/** 伤害/移速统一封顶。 */
	private static final float AMP_CAP = 0.50f;
	/** 最大叠层数（= 伤害封顶 50% 对应层数；移速 3 层即到顶）。 */
	public static final int MAX_STACKS = 5;
	/** 愤怒基础持续回合。 */
	private static final int RAGE_TURNS = 5;

	//======================================================================
	// 判定
	//======================================================================

	/** 强化石任一方向 × 狂战士专精：愤怒系统生效条件。 */
	public static boolean isBerserkerDirected( Hero hero ){
		return hero != null
				&& hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.WARRIOR
				&& StoneDirectionFuncs.direction() != StoneDirectionFuncs.NONE
				&& hero.subClass == HeroSubClass.BERSERKER;
	}

	/** 怒气狂魔系数：狂暴药水/愤怒属性放大倍率（1 + 15%/25%/40%；无天赋或非方向战士 = 1）。 */
	public static float catalystAmpMult( Hero hero ){
		if (!isBerserkerDirected( hero )) return 1f;
		int pts = hero.pointsInTalent( Talent.ENRAGED_CATALYST );
		switch (pts){
			case 1:  return 1.15f;
			case 2:  return 1.25f;
			case 3:  return 1.40f;
			default: return 1f;
		}
	}

	//======================================================================
	// 原版狂暴停用
	//======================================================================

	/** 方向选定/确认时：清除残留的原版 Berserk buff（防旧档/换向残留影响数值）。 */
	public static void disableVanillaBerserk( Hero hero ){
		if (hero == null || !isBerserkerDirected( hero )) return;
		Berserk old = hero.buff( Berserk.class );
		if (old != null){
			old.detach();
			GLog.p( Messages.get( BerserkerRageFuncs.class, "berserk_replaced" ) );
		}
	}

	//======================================================================
	// 击杀 / 掉血记账
	//======================================================================

	/**
	 * 击杀敌人（由 Mob.die 英雄阵营击杀记账处调用）：
	 * 叠 1 层愤怒（存续期回到满效果）+ 按「该敌人累计对自身实际伤害」的 20%/30%/40%/50% 恢复。
	 */
	public static void onHeroKill( Hero hero, Char killed ){
		if (!isBerserkerDirected( hero ) || killed == null) return;

		EnemyDamageTracker tracker = Buff.affect( hero, EnemyDamageTracker.class );
		int total = tracker.totalOf( killed.id() );

		WarriorRage rage = Buff.affect( hero, WarriorRage.class );
		rage.onKill();

		//吸血：不朽骤雨改恢复值（默认 20%）
		int pts = hero.pointsInTalent( Talent.DEATHLESS_FURY );
		float healPct = pts >= 3 ? 0.50f : pts == 2 ? 0.40f : pts == 1 ? 0.30f : 0.20f;
		int heal = Math.round( total * healPct );
		if (heal > 0 && hero.HP < hero.HT){
			int actual = Math.min( heal, hero.HT - hero.HP );
			hero.HP += actual;
			if (hero.sprite != null){
				hero.sprite.showStatus( CharSprite.POSITIVE, "+" + actual );
			}
			GLog.p( Messages.get( BerserkerRageFuncs.class, "heal", actual ) );
		}
	}

	/** 敌人对英雄造成实际掉血（由 Char.damage 扣 HP 后调用，跨战斗按敌 id 累计）。 */
	public static void onEnemyHpLost( Hero hero, Object src, int hpLost ){
		if (!isBerserkerDirected( hero ) || hpLost <= 0 || !(src instanceof Char)) return;
		Char attacker = (Char) src;
		if (attacker == hero || attacker.alignment != Char.Alignment.ENEMY) return;
		EnemyDamageTracker tracker = Buff.affect( hero, EnemyDamageTracker.class );
		tracker.add( attacker.id(), hpLost );
	}

	//======================================================================
	// 属性挂钩（Char.attack / Char.speed / Hero.drRoll / SummonRingFuncs）
	//======================================================================

	/** 愤怒伤害增幅乘算（1 + 封顶50%按层10% × 怒气狂魔系数 × 存续减半）。 */
	public static float damageAmp( Hero hero ){
		WarriorRage rage = hero != null ? hero.buff( WarriorRage.class ) : null;
		if (rage == null || !isBerserkerDirected( hero )) return 1f;
		float amp = Math.min( AMP_CAP, rage.stacks * DMG_PER_STACK );
		return 1f + amp * rage.effectMult() * catalystAmpMult( hero );
	}

	/** 愤怒移速乘算（1 + 封顶50%按层15% × 怒气狂魔系数 × 存续减半）。 */
	public static float speedAmp( Hero hero ){
		WarriorRage rage = hero != null ? hero.buff( WarriorRage.class ) : null;
		if (rage == null || !isBerserkerDirected( hero )) return 1f;
		float amp = Math.min( AMP_CAP, rage.stacks * SPEED_PER_STACK );
		return 1f + amp * rage.effectMult() * catalystAmpMult( hero );
	}

	/** 愤怒召唤物伤害乘算（1 + 按层3% × 怒气狂魔系数 × 存续减半；SummonRingFuncs 统一入口用）。 */
	public static float summonAmp( Hero hero ){
		WarriorRage rage = hero != null ? hero.buff( WarriorRage.class ) : null;
		if (rage == null || !isBerserkerDirected( hero )) return 1f;
		float amp = Math.min( 0.15f, rage.stacks * SUMMON_PER_STACK );
		return 1f + amp * rage.effectMult() * catalystAmpMult( hero );
	}

	/** 不朽骤雨：愤怒期间防御加成（护甲DR面板 × 10%/15%/20% × 怒气狂魔系数 × 存续减半）。 */
	public static int rageDefenseBonus( Hero hero ){
		WarriorRage rage = hero != null ? hero.buff( WarriorRage.class ) : null;
		if (rage == null || !isBerserkerDirected( hero )) return 0;
		int pts = hero.pointsInTalent( Talent.DEATHLESS_FURY );
		if (pts <= 0) return 0;
		float pct = pts >= 3 ? 0.20f : pts == 2 ? 0.15f : 0.10f;
		if (hero.belongings == null || hero.belongings.armor() == null) return 0;
		return Math.round( hero.belongings.armor().DRMax() * pct * rage.effectMult() * catalystAmpMult( hero ) );
	}

	//======================================================================
	// 不朽骤雨 +3：低血斩杀回血（每敌一次，WarriorRage.act 每回合检查）
	//======================================================================

	private static void checkLowHpHeal( Hero hero, WarriorRage rage ){
		if (hero.pointsInTalent( Talent.DEATHLESS_FURY ) < 3) return;
		if (hero.HP * 100 >= hero.HT * 15) return;   //血量 ≥15% 不触发
		if (Dungeon.level == null) return;

		EnemyDamageTracker tracker = hero.buff( EnemyDamageTracker.class );
		if (tracker == null) return;

		for (Char ch : Actor.chars()){
			if (ch == hero || !ch.isAlive()) continue;
			if (ch.alignment != Char.Alignment.ENEMY) continue;
			int total = tracker.totalOf( ch.id() );
			if (total <= 0 || tracker.hasHealedOnce( ch.id() )) continue;
			//与该怪物战斗中：视野内（正在交战的敌人）
			if (!Dungeon.level.heroFOV[ ch.pos ]) continue;

			tracker.markHealedOnce( ch.id() );
			int heal = Math.max( 1, Math.round( total * 0.50f ) );
			int actual = Math.min( heal, hero.HT - hero.HP );
			if (actual > 0){
				hero.HP += actual;
				if (hero.sprite != null){
					hero.sprite.showStatus( CharSprite.POSITIVE, "+" + actual );
				}
				GLog.p( Messages.get( BerserkerRageFuncs.class, "lowhp_heal", actual ) );
			}
			break;   //单次触发一个敌人
		}
	}

	//======================================================================
	// 愤怒状态 Buff
	//======================================================================

	public static class WarriorRage extends Buff {

		{
			type = buffType.POSITIVE;
		}

		/** 当前愤怒层数（0~5）。 */
		public int stacks = 0;
		/** 剩余时长（回合）。 */
		public int turnsLeft = 0;
		/** 存续剩余回合（0 = 未进入存续）。 */
		public int persistTurns = 0;

		@Override
		public boolean act() {
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !isBerserkerDirected( hero )){
				detach();
				return true;
			}

			checkLowHpHeal( hero, this );

			if (persistTurns > 0){
				persistTurns--;
				BuffIndicator.refreshHero();
				if (persistTurns <= 0){
					GLog.p( Messages.get( WarriorRage.class, "persist_end" ) );
					detach();
					return true;
				}
			} else if (turnsLeft > 0){
				turnsLeft--;
				BuffIndicator.refreshHero();
				if (turnsLeft <= 0){
					//洪荒之怒：效果结束后存续 10/15/20 回合，效果减半
					int pts = hero.pointsInTalent( Talent.ENDLESS_RAGE );
					if (pts > 0){
						persistTurns = pts == 1 ? 10 : pts == 2 ? 15 : 20;
						GLog.p( Messages.get( WarriorRage.class, "persist_start", persistTurns ) );
					} else {
						detach();
						return true;
					}
				}
			}

			spend( TICK );
			return true;
		}

		/** 击杀叠层：存续期回到满效果；时长刷新 5 回合。 */
		public void onKill(){
			if (persistTurns > 0){
				persistTurns = 0;
				GLog.p( Messages.get( WarriorRage.class, "persist_refresh" ) );
			}
			stacks = Math.min( MAX_STACKS, stacks + 1 );
			turnsLeft = RAGE_TURNS;
			BuffIndicator.refreshHero();
		}

		/** 效果系数：正常 1，存续期 0.5。 */
		public float effectMult(){
			return persistTurns > 0 ? 0.5f : 1f;
		}

		@Override
		public int icon() {
			return BuffIndicator.RAGE_STACKS;
		}

		@Override
		public void tintIcon( com.watabou.noosa.Image icon ) {
			//正常期亮红；存续期偏暗紫（区分减半状态）
			if (persistTurns > 0){
				icon.hardlight( 0.9f, 0.55f, 1.0f );
			}
		}

		@Override
		public String iconTextDisplay() {
			//大图标文本：存续期显示剩余存续回合，正常期显示层数
			return persistTurns > 0 ? Integer.toString( persistTurns ) : Integer.toString( stacks );
		}

		@Override
		public String toString() {
			return Messages.get( WarriorRage.class, "name" );
		}

		@Override
		public String desc() {
			Hero hero = target instanceof Hero ? (Hero) target : null;
			float mult = effectMult() * catalystAmpMult( hero );
			float dmg = Math.min( 0.5f, stacks * 0.10f ) * mult;
			float spd = Math.min( 0.5f, stacks * 0.15f ) * mult;
			float sum = Math.min( 0.15f, stacks * 0.03f ) * mult;
			String base = Messages.get( WarriorRage.class, "desc",
					stacks, Math.round( dmg * 100 ), Math.round( sum * 100 ), Math.round( spd * 100 ) );
			if (persistTurns > 0){
				base += "\n\n" + Messages.get( WarriorRage.class, "persist_desc", persistTurns );
			}
			return base;
		}

		private static final String STACKS   = "stacks";
		private static final String TURNS    = "turns_left";
		private static final String PERSIST  = "persist_turns";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( STACKS, stacks );
			bundle.put( TURNS, turnsLeft );
			bundle.put( PERSIST, persistTurns );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			stacks = bundle.getInt( STACKS );
			turnsLeft = bundle.getInt( TURNS );
			persistTurns = bundle.getInt( PERSIST );
		}
	}

	//======================================================================
	// 敌人伤害累计 Tracker（跨战斗、revivePersists）
	//======================================================================

	public static class EnemyDamageTracker extends Buff {

		/** 敌 id → 该敌人对英雄造成的累计实际伤害。 */
		public final HashMap<Integer, Integer> totalDamage = new HashMap<>();
		/** 已触发过低血恢复（不朽骤雨+3）的敌 id。 */
		public final HashSet<Integer> healedOnce = new HashSet<>();

		{
			revivePersists = true;
		}

		@Override
		public boolean act() {
			if (!(target instanceof Hero) || !isBerserkerDirected( (Hero) target )){
				detach();
				return true;
			}
			//记账上限保护：异常膨胀时裁剪
			if (totalDamage.size() > 512){
				ArrayList<Integer> keys = new ArrayList<>( totalDamage.keySet() );
				for (int i = 0; i < 256; i++){
					totalDamage.remove( keys.get( i ) );
				}
			}
			spend( TICK );
			return true;
		}

		public int totalOf( int enemyId ){
			Integer v = totalDamage.get( enemyId );
			return v == null ? 0 : v;
		}

		public void add( int enemyId, int hpLost ){
			totalDamage.put( enemyId, totalOf( enemyId ) + hpLost );
		}

		public boolean hasHealedOnce( int enemyId ){
			return healedOnce.contains( enemyId );
		}

		public void markHealedOnce( int enemyId ){
			healedOnce.add( enemyId );
		}

		private static final String DMG_IDS    = "dmg_ids";
		private static final String DMG_VALS   = "dmg_vals";
		private static final String HEALED_IDS = "healed_ids";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			int n = totalDamage.size();
			int[] ids = new int[n];
			int[] vals = new int[n];
			int i = 0;
			for (Map.Entry<Integer, Integer> e : totalDamage.entrySet()){
				ids[i] = e.getKey();
				vals[i] = e.getValue();
				i++;
			}
			bundle.put( DMG_IDS, ids );
			bundle.put( DMG_VALS, vals );

			int[] healed = new int[healedOnce.size()];
			int j = 0;
			for (int id : healedOnce){
				healed[j++] = id;
			}
			bundle.put( HEALED_IDS, healed );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			totalDamage.clear();
			int[] ids = bundle.getIntArray( DMG_IDS );
			int[] vals = bundle.getIntArray( DMG_VALS );
			if (ids != null && vals != null && ids.length == vals.length){
				for (int k = 0; k < ids.length; k++){
					totalDamage.put( ids[k], vals[k] );
				}
			}
			healedOnce.clear();
			int[] healed = bundle.getIntArray( HEALED_IDS );
			if (healed != null){
				for (int id : healed){
					healedOnce.add( id );
				}
			}
		}
	}
}
