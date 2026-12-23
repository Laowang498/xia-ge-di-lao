/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 防具技能词条统一结算中枢（2026-10-16，词条 63~70）：
 * - 63 地刺（`effects/AffixSpikeField`，贴图 2026-10-16 过审后落地）/ 64 无敌 / 65 愤怒 /
 *   66 电爆 / 67 烈狱海 / 68 毒甲 / 69 落石甲 / 70 负面效果免疫；
 * - 统一受击入口：`Char.damage` 在伤害落账后调用 {@link #onDamaged(Char, Object, int)}；
 * - 伤害源标记（机制 M5/M8）：电爆走「电流元素 + 魔法通道」，烈狱海走「火焰元素 + 魔法通道」，
 *   落石甲为**纯物理**（不进任何元素/魔法集合），毒甲用既有 Poison 源（毒元素，且天然不吃任何增幅）；
 * - 内置回合冷却：挂在"带该词条的那件装备"上（Item.affixCooldowns，随物品入档），
 *   由英雄身上的 AffixCooldownTicker 每回合统一递减（与 AffixCombatFuncs 同口径）。
 *
 * 用户 2026-10-16 裁决：
 *  · 毒甲：不叠中毒、不受任何增幅、**无视护甲**，但**仍走元素抗性通道**；
 *  · 落石甲：眩晕**必定** 1 回合；
 *  · 愤怒：就是「伤害增幅」属性（并入 DamageAmpStats，见 LegendTalentFuncs.onRageDamage）。
 *
 * 用户 2026-10-18 修订（"攻击伤害 / 攻击行为"定义 + 无敌冷却）：
 *  · 触发闸门统一为 {@link #isAttackDamageSource(Object)}：**只有"攻击伤害"才触发**，
 *    且**攻击伤害的来源必须是敌人单位** —— 环境地形(毒气/火焰/电场等 Blob)、持续伤害(DOT)、
 *    饥饿(Hunger)、陷阱/坠落(Trap) 以及英雄自身/友军一律不触发（修复"饥饿触发无敌"、并排除环境地形）；
 *  · 64 无敌：新增**内置冷却 5 回合**（触发后 5 回合内不再触发；冷却记在携带该词条的装备上，不显示在描述里）。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.affix;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AffixCooldownTicker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public final class AffixArmorSkillFuncs {

	private AffixArmorSkillFuncs(){
		//工具类：禁止实例化
	}

	//==================== 伤害源标记 ====================

	/**
	 * 电爆(66) 的伤害源：**电流元素** + 走魔法通道。
	 * 继承 {@link Electricity}（Blob，元素集合 `RingOfElements.RESISTS` 里登记的电流类）⇒ 吃目标元素抗性/电流免疫；
	 * 同时登记进 `AntiMagic.RESISTS` ⇒ 天然被识别为"魔法伤害"（法术增幅/珠光护手/魔抗走既有通道）。
	 * 仅作来源标识，**从不 add / attach**（与 AffixFireStrikeSource 同一安全用法）。
	 */
	public static class AffixShockSource extends Electricity {
	}

	/**
	 * 烈狱海(67) 的伤害源：**火焰元素** + 走魔法通道。
	 * 继承既有 {@link AffixCombatFuncs.AffixFireStrikeSource} ⇒ 直接复用它在
	 * MagicBoostFuncs.isHeroMagicDamage 与 LegendTalentFuncs.isMagicDamage 里的白名单（instanceof 判定）。
	 */
	public static class AffixInfernoSource extends AffixCombatFuncs.AffixFireStrikeSource {
	}

	/** 落石甲(69) 的伤害源：**纯物理**标识（不进任何元素/魔法集合，故不吃元素抗性与法术增幅）。 */
	public static class AffixRockfallSource {
	}

	/** 地刺(63) 的伤害源：**纯物理**标识（同上）。 */
	public static class AffixSpikeSource {
	}

	//==================== 冷却 ====================

	/** 防具技能词条的内置冷却回合（不显示在描述里，用户口径同 电爆/烈狱海）。 */
	public static int cooldownTurns( Affix affix ){
		switch (affix){
			case ELECTRO_BURST:  return 1;
			case INFERNO_SEA:    return 5;
			case ROCKFALL_ARMOR: return 10;
			case INVINCIBLE:     return 5;	//2026-10-18：无敌新增内置 5 回合冷却
			default:             return 0;
		}
	}

	//==================== 攻击伤害判定 ====================

	/**
	 * 「攻击伤害」判定 —— 明确定义 **攻击伤害 / 攻击行为**，作为 63~69 护甲技能词条的统一触发闸门。
	 *
	 * <p><b>攻击行为</b>：某个**敌对单位**（与英雄敌对的 Char）主动发起的一次攻击 ——
	 * 近战、远程（投掷/弹道）、魔法（法术/法杖），以及由此施展的技能。</p>
	 * <p><b>攻击伤害</b>：由「攻击行为」造成的伤害（`dmg &gt; 0`）。</p>
	 *
	 * <p><b>不属于攻击伤害</b>（**一律不触发**护甲技能词条）：
	 * <ul>
	 *   <li><b>环境 / 地形伤害</b>：毒气 / 火焰 / 电场 / 腐蚀瓦斯 / 臭气 等（{@link Blob} 类）——**不是敌人单位的攻击**；</li>
	 *   <li>持续伤害：{@link Buff.DOTbuff} —— 燃烧/中毒/流血/腐蚀/软泥等状态跳伤；</li>
	 *   <li>饥饿：{@link Hunger} —— 饿伤/饿死；</li>
	 *   <li>陷阱与坠落：{@link com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap} —— 机关、地表陷阱、坠落地穴等；</li>
	 *   <li>非敌对单位来源：英雄自身 / 友军（{@code Char} 来源但非 {@link Char.Alignment#ENEMY}）。</li>
	 * </ul>
	 * 判定采用**排除法**（与项目既有 {@code BreakableMail.isPhysicalDamageSource} 同口径）。
	 * </p>
	 */
	public static boolean isAttackDamageSource( Object src ){
		if (src == null) return false;
		//① 环境 / 地形伤害（毒气/火焰/电场等 Blob）：不是"敌人单位"发起的攻击 —— 不算攻击伤害
		if (src instanceof Blob) return false;
		//② 持续伤害（燃烧/中毒/流血/腐蚀/软泥等状态跳伤）
		if (src instanceof Buff.DOTbuff) return false;
		//③ 饥饿（饿伤/饿死）
		if (src instanceof Hunger) return false;
		//④ 陷阱与坠落
		if (src instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap) return false;
		//⑤ 来源本身是"单位(Char)"时：必须是**与英雄敌对**的单位（排除英雄自身与友军）
		if (src instanceof Char){
			Char c = (Char) src;
			return c != Dungeon.hero && c.alignment == Char.Alignment.ENEMY;
		}
		//⑥ 其余：敌人施展的技能/法术/弹道"攻击载体"（如 Warlock.DarkBolt、AcidSpit、CrystalLaser、
		//   ThrowingSpear 等），非环境地形 → 视为攻击伤害
		return true;
	}

	//==================== 统一受击入口 ====================

	/**
	 * 统一受击入口（由 `Char.damage` 在伤害落账后调用）。
	 * 仅对**英雄**生效（这 8 条是护甲词条，只出现在英雄的护甲/神器位）；无词条/无英雄时零开销直通。
	 * 触发闸门：只有**攻击伤害**才触发（见 {@link #isAttackDamageSource}）。
	 */
	public static void onDamaged( Char victim, Object src, int dmg ){
		if (dmg <= 0 || victim == null || !(victim instanceof Hero)) return;
		if (!isAttackDamageSource( src )) return;

		// BUG 修复（2026-10-17，android 实机崩溃日志）：**当前场景不是 GameScene 时不做任何护甲技能词条效果**。
		// 这 8 条词条的效果全部要经 CellEmitter / 场景发射器（地刺、电爆、烈狱海、落石甲…），
		// 而结算/结局/换场景过场期间 GameScene 已销毁（GameScene.emitter() 返回 null），一旦此时受击
		// 就会在 CellEmitter.get() 里 NPE 崩溃。过场里不存在可玩场景，直接跳过整段。
		if (!(com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.scene()
				instanceof com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene)) return;

		Hero hero = (Hero) victim;
		Char attacker = (src instanceof Char) ? (Char) src : null;
		Level level = Dungeon.level;
		if (level == null) return;

		//64 无敌（内置冷却 5 回合：触发后 5 回合内不再触发）
		int invincible = AffixStats.armorSkillValue( Affix.INVINCIBLE );
		if (invincible > 0 && !hasCooldown( hero, Affix.INVINCIBLE )
				&& Random.Float() < effectiveInvincibleChance( invincible )){
			Buff.affect( hero, Invulnerability.class, 2f );
			if (hero.sprite != null) hero.sprite.showStatus( CharSprite.POSITIVE, "无敌" );
			GLog.p( "无敌：" + "获得 2 回合无敌！" );
			markCooldown( hero, Affix.INVINCIBLE );
		}

		//66 电爆（内置冷却 1 回合）
		if (tryRoll( hero, Affix.ELECTRO_BURST )) electroBurst( hero, level );

		//63 地刺（无冷却；**词条值 = 触发概率**）：**受到物理攻击**时以受击点为固定中心生成地刺场
		//（生成即结算，2 回合后消失）。物理闸门放在掷点之前，避免非物理受击白白消耗随机流。
		if (com.shatteredpixel.shatteredpixeldungeon.items.armor.BreakableMail.isPhysicalDamageSource( src )
				&& tryRoll( hero, Affix.ARMOR_SPIKE )){
			com.shatteredpixel.shatteredpixeldungeon.effects.AffixSpikeField.spawn( hero, level );
		}

		//67 烈狱海（内置冷却 5 回合）
		if (tryRoll( hero, Affix.INFERNO_SEA )){
			Buff.affect( hero, InfernoSeaBuff.class );
			GLog.p( "烈狱海：脚下燃起烈焰！" );
			markCooldown( hero, Affix.INFERNO_SEA );
		}

		//68 毒甲（无冷却；回敬攻击者毒伤）
		int poison = AffixStats.armorSkillValue( Affix.POISON_ARMOR );
		if (poison > 0 && attacker != null && attacker != hero && attacker.isAlive()
				&& attacker.alignment != hero.alignment){
			//无视护甲（直接走 Char.damage，不经攻击侧 DR）、不叠中毒、不受任何增幅；但仍走毒元素通道（吃目标元素抗性）
			attacker.damage( poison, AffixStats.poisonDamageSource() );
			if (attacker.sprite != null && attacker.isAlive()){
				attacker.sprite.showStatus( CharSprite.NEGATIVE, Integer.toString( poison ) );
			}
			GLog.p( "毒甲：回敬 " + poison + " 点毒伤！" );
		}

		//69 落石甲（内置冷却 10 回合；攻击者 3×3 落石标记 → 下回合落石 + 必定眩晕 1 回合）
		if (tryRoll( hero, Affix.ROCKFALL_ARMOR )
				&& attacker != null && attacker != hero && attacker.isAlive()){
			rockfall( hero, attacker, level );
			markCooldown( hero, Affix.ROCKFALL_ARMOR );
		}
	}

	/** 70 负面效果免疫：受原版负面 BUFF 时按值% 概率免疫（拦截点：`Buff.attachTo`，与 BOSS 词条·水银同口径）。 */
	public static boolean tryImmuneNegative( Char target ){
		int value = AffixStats.armorSkillValue( Affix.NEGATIVE_IMMUNE );
		if (value <= 0) return false;
		if (Random.Float() >= Math.min( 1f, value / 100f )) return false;
		if (target != null && target.sprite != null){
			target.sprite.showStatus( CharSprite.POSITIVE, "免疫" );
			GLog.p( "负面效果免疫：免疫了本次负面状态！" );
		}
		return true;
	}

	//==================== 66 电爆 ====================

	/**
	 * 电爆：以英雄为中心对**十字 5 格**（含自身格）内的敌人造成 `5~13` 电流伤害。
	 * 自身免伤（只对 ENEMY 结算）；走电流元素 + 魔法通道（受法术增幅/珠光护手/伤害增幅 + 目标元素抗性）。
	 */
	private static void electroBurst( Hero hero, Level level ){
		java.util.ArrayList<Integer> cells = new java.util.ArrayList<>();
		cells.add( hero.pos );
		int w = level.width();
		int hx = hero.pos % w;
		for (int off : PathFinder.NEIGHBOURS4){
			int cell = hero.pos + off;
			if (cell < 0 || cell >= level.length()) continue;
			//只取正交相邻（排除行首/行尾绕行到相邻行的格）
			if (Math.abs( (cell % w) - hx ) > 1) continue;
			cells.add( cell );
		}
		int hits = 0;
		for (int cell : cells){
			CellEmitter.get( cell ).burst( Speck.factory( Speck.LIGHT ), 4 );
			Char ch = Actor.findChar( cell );
			//自身格不外溢伤害（用户口径："包含自身格但不会对自身造成伤害"）
			if (ch == null || ch == hero || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY) continue;
			int dmg = Random.IntRange( 5, 13 );
			ch.damage( dmg, new AffixShockSource() );
			hits++;
		}
		Sample.INSTANCE.play( Assets.Sounds.LIGHTNING );
		GLog.p( "电爆：" + (hits > 0 ? "闪电电场命中 " + hits + " 个敌人！" : "电弧撕裂了空气。") );
	}

	//==================== 67 烈狱海 ====================

	/**
	 * 烈狱海：以英雄为中心 `3×3` 起火，**每回合半径 +1（上限半径 2，即至多 5×5）**；
	 * 每回合对范围内 ENEMY 造成 `10~20` 火焰伤害 + 3 回合灼烧；**自身免伤**。
	 * 以 Buff 形式常驻（随存档保存），持续 `3` 回合。
	 */
	public static class InfernoSeaBuff extends Buff {

		{
			type = buffType.POSITIVE;	//翻倍：英雄自己获益的正面状态
		}

		private int radius = 1;
		private float turnsLeft = 3f;

		@Override
		public boolean act(){
			Hero hero = (Dungeon.hero != null) ? Dungeon.hero : (target instanceof Hero ? (Hero) target : null);
			Level level = Dungeon.level;
			if (hero != null && level != null){
				burnArea( hero, level, radius );
			}
			radius = Math.min( 2, radius + 1 );
			turnsLeft -= 1f;
			if (turnsLeft <= 0f){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		private static void burnArea( Hero hero, Level level, int radius ){
			int w = level.width();
			for (int dy = -radius; dy <= radius; dy++){
				for (int dx = -radius; dx <= radius; dx++){
					int cell = hero.pos + dy * w + dx;
					if (cell < 0 || cell >= level.length()) continue;
					//越界行剔除（避免绕行到相邻行）
					if (Math.abs( (cell % w) - (hero.pos % w) ) > radius) continue;
					CellEmitter.get( cell ).burst( Speck.factory( Speck.INFERNO ), 3 );
					Char ch = Actor.findChar( cell );
					if (ch == null || ch == hero || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY) continue;
					ch.damage( Random.IntRange( 10, 20 ), new AffixInfernoSource() );
					if (ch.isAlive() && !ch.isImmune( Burning.class )){
						Burning burn = Buff.affect( ch, Burning.class );
						if (burn != null && burn.target != null) burn.reignite( ch, 3f );
					}
				}
			}
			Sample.INSTANCE.play( Assets.Sounds.BURNING );
		}

		private static final String RADIUS = "radius";
		private static final String TURNS  = "turns_left";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( RADIUS, radius );
			bundle.put( TURNS, turnsLeft );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			radius = bundle.getInt( RADIUS );
			turnsLeft = bundle.getFloat( TURNS );
		}
	}

	//==================== 69 落石甲 ====================

	/**
	 * 落石甲：给**攻击者 3×3** 打上落石标记（地面裂痕粒子），**下回合**落石：
	 * 对范围内 ENEMY 造成 `8~12 + 受害者最大生命×0.1` 物理伤害 + **必定**眩晕 1 回合；**自身免伤**。
	 */
	private static void rockfall( final Hero hero, final Char attacker, final Level level ){
		final int[] cells = ring9( attacker.pos, level );
		for (int cell : cells){
			CellEmitter.get( cell ).burst( Speck.factory( Speck.ROCK ), 2 );
		}
		GLog.p( "落石甲：头顶的岩层开始崩裂……" );
		Actor.addDelayed( new Actor(){
			@Override
			protected boolean act(){
				Actor.remove( this );
				//跨层安全：延迟期间若换了层（下楼/读档/回撤），本次结算作废
				if (Dungeon.level == null || Dungeon.level != level) return true;
				Sample.INSTANCE.play( Assets.Sounds.ROCKS );
				int hits = 0;
				for (int cell : cells){
					if (cell < 0 || cell >= level.length()) continue;
					CellEmitter.get( cell ).burst( Speck.factory( Speck.ROCK ), 5 );
					Char ch = Actor.findChar( cell );
					if (ch == null || ch == hero || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY) continue;
					int dmg = Random.IntRange( 8, 12 ) + Math.round( ch.HT * 0.1f );
					ch.damage( dmg, new AffixRockfallSource() );
					//必定眩晕 1 回合（BOSS/小BOSS 同口径不免疫：文档未要求限定）
					if (ch.isAlive() && !ch.isImmune( Paralysis.class )){
						Buff.affect( ch, Paralysis.class, 1f );
					}
					hits++;
				}
				if (hits > 0) GLog.p( "落石甲：落石砸中 " + hits + " 个敌人并使其眩晕！" );
				return true;
			}
		}, 1f );
	}

	//==================== 工具 ====================

	/** 64 无敌的有效概率：值/100，且**上限 25%**（2026-10-17 优化；词条值区间亦已收窄至 1~25，见 Affix.INVINCIBLE）。 */
	private static float effectiveInvincibleChance( int value ){
		return Math.min( 0.25f, value / 100f );
	}

	/** 掷该词条的触发概率（值/100）；无词条返回 false。 */
	private static boolean tryRoll( Hero hero, Affix affix ){
		int value = AffixStats.armorSkillValue( affix );
		if (value <= 0) return false;
		if (hasCooldown( hero, affix )) return false;
		return Random.Float() < Math.min( 1f, value / 100f );
	}

	/** 携带该词条的装备（护甲优先，其次神器位）；都没有返回 null。 */
	private static Item carrier( Hero hero, Affix affix ){
		if (hero == null || hero.belongings == null) return null;
		Item armor = hero.belongings.armor;
		if (armor != null && armor.affixValue( affix.id() ) != 0) return armor;
		Item artifact = hero.belongings.artifact;
		if (artifact != null && artifact.affixValue( affix.id() ) != 0) return artifact;
		Item misc = hero.belongings.misc;
		if (misc != null && misc != artifact && misc.affixValue( affix.id() ) != 0) return misc;
		return null;
	}

	/** 该词条当前是否在冷却中（冷却记在携带它的装备上）。 */
	private static boolean hasCooldown( Hero hero, Affix affix ){
		Item c = carrier( hero, affix );
		return c != null && c.affixOnCooldown( affix.id() );
	}

	/** 记冷却并挂上递减计时器（与 AffixCombatFuncs 同口径）。 */
	private static void markCooldown( Hero hero, Affix affix ){
		int cd = cooldownTurns( affix );
		if (cd <= 0) return;
		Item c = carrier( hero, affix );
		if (c == null) return;
		c.setAffixCooldown( affix.id(), cd );
		Buff.affect( hero, AffixCooldownTicker.class );
	}

	/** 以 center 为中心的 3×3 可站立格（含自身格，越界剔除）。 */
	private static int[] ring9( int center, Level level ){
		java.util.ArrayList<Integer> cells = new java.util.ArrayList<>();
		int w = level.width();
		int cx = center % w;
		for (int off : PathFinder.NEIGHBOURS9){
			int cell = center + off;
			if (cell < 0 || cell >= level.length()) continue;
			if (Math.abs( (cell % w) - cx ) > 1) continue;	//剔除绕行到相邻行
			cells.add( cell );
		}
		int[] arr = new int[cells.size()];
		for (int i = 0; i < arr.length; i++) arr[i] = cells.get( i );
		return arr;
	}
}
