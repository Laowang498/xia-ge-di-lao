/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 第三期战斗词条（49~53）统一结算中枢：
 * - 49 毁灭陨石 / 50 火焰打击 / 51 冰冻斩击 / 52 藤蔓打击 / 53 嘲讽；
 * - 双触发入口：近战 = Weapon.proc（英雄命中块），法杖 = Wand.zapper（fx 命中回调）；
 * - 概率 = 词条数值（value/100），词条数值即触发概率（percent 型）；
 * - 内置回合冷却（机制 M2）：冷却剩余挂在物品实例上（Item.affixCooldowns，随物品入档），
 *   由英雄身上的 AffixCooldownTicker 每回合统一递减；嘲讽(53) 无冷却；
 * - "受法术增幅"（机制 M5）：火焰/冰冻/陨石伤害用 AffixMagicStrike 标记类作伤害源，
 *   已并入 MagicBoostFuncs.isHeroMagicDamage 白名单，法术增幅/魔法戒指按既有通道自动生效；
 * - 藤蔓打击召唤的腐莓触手（机制 M7）：Tendril 已加入 SummonRingFuncs.isSummon 白名单，
 *   召唤物增幅按既有通道自动生效。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.affix;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AffixCooldownTicker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.InsectSpecimenMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tendril;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.effects.BloodSlashFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.FireStrikeFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.HolySwordFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.IceSlashFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GrowthSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ZeldaSword;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;

public final class AffixCombatFuncs {

	private AffixCombatFuncs(){
		//工具类：禁止实例化
	}

	/**
	 * 伤害源标记类（机制 M5）：第三期词条造成的"受法术增幅"伤害。
	 * 该类已并入 MagicBoostFuncs.isHeroMagicDamage 白名单——伤害经 Char.damage 走
	 * onHeroMagicDamage 钩子，法术增幅（词条3）与魔法戒指按既有通道自动乘算。
	 * 注意：每次触发 new 一个实例即可（白名单按 getClass() 判定）。
	 */
	public static class AffixMagicStrike {
	}

	/**
	 * 火焰打击(50) 的伤害源：**火焰元素** + 可受法术增幅/珠光护手。
	 * 继承 {@link Burning} 使其天然被引擎识别为火焰源——
	 *  · PrismaticArmor.isFireSource(src)（全能护甲火焰抵挡）；
	 *  · RingOfElements.RESISTS（词条"元素伤害减免"50 号通道）；
	 *  · Char.isImmune（火元素类怪物的火焰免疫）。
	 * 由于 Burning 属 DOTbuff 会被"魔法伤害"判定默认排除，
	 * 已在 MagicBoostFuncs.isHeroMagicDamage 与 LegendTalentFuncs（isMagicDamage / onLegendDamageHook 的 fromHero 判定）
	 * 中为其显式开白名单，从而同时满足"火焰伤害 + 受法术增幅 + 珠光护手"。
	 * 仅作伤害来源标识，**从不 attach**（与会话既有 FIRE_DAMAGE_SOURCE 同一安全用法）。
	 */
	public static class AffixFireStrikeSource extends Burning {
	}

	/** 词条内置冷却回合数：49=50 / 50=4 / 51=8 / 52=40；53 嘲讽无冷却（0）。
	 *  60/61/62（激光/圣剑/血色斩击）用户 2026-10-14 裁决：均 5 回合。 */
	public static int cooldownTurns( Affix affix ){
		switch (affix){
			case METEOR:      return 50;
			case FIRE_STRIKE: return 4;
			case ICE_SLASH:   return 8;
			case VINE_STRIKE: return 40;
			case LASER_STRIKE:
			case HOLY_SWORD_STRIKE:
			case BLOOD_SLASH: return 5;
			default:          return 0;
		}
	}

	//================ 触发入口 ================

	/**
	 * 近战触发入口：Weapon.proc 的英雄命中块末尾调用。
	 * 词条记在法杖本体上（法师之杖/黑暗权杖的近战 = 手持武器本体），wandCarrier 已兼容。
	 */
	public static void onMeleeProc( Item weapon, Hero attacker, Char defender ){
		if (attacker == null || defender == null || !defender.isAlive()) return;
		trigger( com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.wandCarrier( weapon ),
				attacker, defender );
	}

	/** 法杖触发入口：Wand.zapper 的 fx 命中回调（zapHit 为命中的单位）调用。 */
	public static void onWandZap( Wand wand, Hero caster, Char hit ){
		if (caster == null || hit == null || !hit.isAlive()) return;
		trigger( com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.wandCarrier( wand ),
				caster, hit );
	}

	/** 统一触发流程：逐词条检查冷却 → 掷概率 → 结算；目标死亡即停止后续词条。 */
	private static void trigger( Item carrier, Hero hero, Char target ){
		if (carrier == null || !carrier.hasAffixes() || target == null) return;
		for (int[] a : carrier.affixes()){
			Affix affix = Affix.byId( a[0] );
			if (affix == null || a[1] <= 0) continue;
			if (!isEGroup( affix )) continue;

			int cd = cooldownTurns( affix );
			if (cd > 0 && carrier.affixOnCooldown( affix.id() )) continue;
			//剑仙副剑（齐射 / 千万剑决里的非主剑）命中：词条技能概率只有原来的 20%（2026-10-26 用户口径）
			float chance = a[1] / 100f;
			if (com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs.inSubSwordHit()){
				chance *= 0.2f;
			}
			//多段攻击的额外段（蟹钳攻击第二击）：词条技能触发概率按攻击特效系数缩放（0.3/0.5）
			chance *= hero.procScale();
			if (Random.Float() >= chance) continue;

			boolean fired;
			switch (affix){
				case METEOR:      fired = meteorStrike( hero, target ); break;
				case FIRE_STRIKE: fired = fireStrike( carrier, target ); break;
				case ICE_SLASH:   fired = iceSlash( carrier, target ); break;
				case VINE_STRIKE: fired = vineStrike( hero, target ); break;
				case TAUNT:       fired = taunt( target ); break;
				case LASER_STRIKE: fired = laserStrike( carrier, hero, target ); break;
				case HOLY_SWORD_STRIKE:
					if (carrier instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword){
						//神圣之剑：内建圣剑打击先落剑，词条 61 再落剑，错峰 0.2s（用户口径）
						final Item c = carrier; final Hero h = hero; final Char t = target;
						Actor.addDelayed( new Actor(){
							@Override
							protected boolean act(){
								Actor.remove( this );
								holySwordStrike( c, h, t );
								return true;
							}
						}, 0.2f );
						fired = true;
					} else {
						fired = holySwordStrike( carrier, hero, target );
					}
					break;
				case BLOOD_SLASH: fired = bloodSlash( carrier, hero, target ); break;
				default:          continue;
			}
			if (fired && cd > 0){
				carrier.setAffixCooldown( affix.id(), cd );
				Buff.affect( hero, AffixCooldownTicker.class );
			}
			if (!target.isAlive()) return;	//目标已死：剩余词条不再结算
		}
	}

	/** 是否为第三期/新增战斗词条（49~53 + 60~62）。 */
	private static boolean isEGroup( Affix affix ){
		return affix == Affix.METEOR || affix == Affix.FIRE_STRIKE || affix == Affix.ICE_SLASH
				|| affix == Affix.VINE_STRIKE || affix == Affix.TAUNT
				|| affix == Affix.LASER_STRIKE || affix == Affix.HOLY_SWORD_STRIKE
				|| affix == Affix.BLOOD_SLASH;
	}

	//================ 冷却递减（AffixCooldownTicker 驱动） ================

	/**
	 * 英雄回合驱动（AffixCooldownTicker 调用）：把英雄持有的全部物品
	 * （背包 + 装备位，Belongings 迭代器已覆盖）的词条冷却各递减 1 回合，
	 * 归零的词条 GLog 提示「冷却完毕」。返回是否仍有冷却未结束。
	 */
	public static boolean tickAllCooldowns(){
		Hero hero = Dungeon.hero;
		if (hero == null || hero.belongings == null) return false;
		boolean any = false;
		for (Item it : hero.belongings){
			if (it == null || !it.hasAffixes()) continue;
			if (tickWithNotify( it )) any = true;
		}
		return any;
	}

	/** 单件物品冷却递减：递减前快照冷却中词条，递减后消失者即为「刚完毕」。 */
	private static boolean tickWithNotify( Item it ){
		ArrayList<Integer> cooling = new ArrayList<>();
		for (int[] a : it.affixes()){
			if (it.affixOnCooldown( a[0] )) cooling.add( a[0] );
		}
		boolean stillCooling = it.tickAffixCooldowns();
		for (int id : cooling){
			if (!it.affixOnCooldown( id )){
				Affix affix = Affix.byId( id );
				if (affix != null) GLog.p( affix.displayName() + "：冷却完毕！" );
			}
		}
		return stillCooling;
	}

	/** 血色斩击(62) 的伤害源：纯物理标识（**不**进 AntiMagic/元素集合，故不会误走魔法或元素通道）。 */
	public static class AffixBloodStrike {
	}

	/**
	 * 全局伤害增幅（DamageAmpStats）·坚毅不倒 +15% 的补算入口。
	 * 说明：回归基本功 +35% / 地形杀 / 愤怒 已由 Char.damage 的传奇钩子（onLegendDamageHook / onRageDamage）自动结算，
	 * 唯独「坚毅不倒」只在普通攻击（Char.attack）侧生效；施法型词条走的是直接 damage()，故在此统一补上，
	 * 使「伤害增幅」三源对每个施法型词条各生效一次（不重复追加）。
	 */
	private static int withDamageAmp( int dmg ){
		Hero hero = Dungeon.hero;
		if (hero == null || dmg <= 0) return dmg;
		float u = com.shatteredpixel.shatteredpixeldungeon.actors.legend.DamageAmpStats.unyieldingBonus( hero );
		return u > 0f ? Math.round( dmg * (1f + u) ) : dmg;
	}

	/**
	 * 造成一次伤害并返回**实际掉血值**（信息栏提示用；目标被击杀时按存活前的 HP 计）。
	 * 不打印任何日志——由各词条自行组织文案。
	 * 施法型词条统一在此补算「伤害增幅·坚毅不倒」（三源各生效一次）。
	 */
	private static int deal( Char target, int dmg, Object src ){
		if (target == null || !target.isAlive()) return 0;
		dmg = withDamageAmp( dmg );
		int before = Math.max( 0, target.HP );
		if (src instanceof AffixBloodStrike) {
			target.damageFromPhysicalAttack( dmg, src );
		} else {
			target.damage( dmg, src );
		}
		return Math.max( 0, before - Math.max( 0, target.HP ) );
	}

	/** 真实伤害版：绕过护甲口径的显示（trueDamageFloat），与马来剑「弯刃折磨」同法。 */
	private static int dealTrue( Char target, int dmg, Object src ){
		if (target == null || !target.isAlive()) return 0;
		target.trueDamageFloat = true;
		try {
			return deal( target, dmg, src );
		} finally {
			target.trueDamageFloat = false;
		}
	}

	/**
	 * 命中粒子飞溅：伤害越高 → 粒子越多、飞溅越远、越浓。
	 * - 以受击者精灵为中心爆出彩色粒子（数量随伤害递增）；
	 * - 高伤害（≥10）额外叠加一圈 Speck.LIGHT 光点，飞散更远。
	 */
	private static void impactSplash( Char ch, int actual, int color ){
		if (ch == null || ch.sprite == null || actual <= 0) return;
		ch.sprite.burst( color, Math.min( 40, 4 + actual ) );
		if (actual >= 10 && Dungeon.level != null){
			CellEmitter.center( ch.pos ).burst( Speck.factory( Speck.LIGHT ), Math.min( 24, actual ) );
		}
	}

	/** 命中格 + 上下左右（十字 5 格）；越界/换行自动剔除。 */
	private static ArrayList<Integer> crossCells( int pos ){
		ArrayList<Integer> cells = new ArrayList<>();
		Level lvl = Dungeon.level;
		if (lvl == null || pos < 0 || pos >= lvl.length()) return cells;
		int w = lvl.width();
		int h = lvl.height();
		int x = pos % w, y = pos / w;
		cells.add( pos );
		if (y > 0) cells.add( pos - w );
		if (y < h - 1) cells.add( pos + w );
		if (x > 0) cells.add( pos - 1 );
		if (x < w - 1) cells.add( pos + 1 );
		return cells;
	}

	//================ 火焰打击（50） ================

	/**
	 * 词条伤害使用的武器等级：成长武器（成长之矛/塞尔达之剑）等级随玩家自动增长，
	 * 其词条伤害不随武器等级提高，统一按 0 级结算；普通武器仍按实际等级。
	 */
	private static int affixLevel( Item carrier ){
		if (carrier instanceof GrowthSpear || carrier instanceof ZeldaSword) return 0;
		return Math.max( 0, carrier.level() );
	}

	/** 火焰元素伤害（受法术增幅/珠光护手）+ 2 回合灼烧；每级 +2~4（既有口径，2026-10-14 未改）。 */
	private static boolean fireStrike( Item carrier, Char target ){
		int lvl = affixLevel( carrier );
		int dmg = Random.IntRange( 3, 12 ) + Random.IntRange( 2, 4 ) * lvl;
		FireStrikeFx.show( target );
		Sample.INSTANCE.play( Assets.Sounds.BURNING );
		int actual = deal( target, dmg, new AffixFireStrikeSource() );
		boolean burned = false;
		if (target.isAlive() && !target.isImmune( Burning.class )){
			//灼烧 2 回合（Burning.left 初值为 0，reignite 会精确置为 2 回合）
			Burning burn = Buff.affect( target, Burning.class );
			if (burn != null && burn.target != null){
				burn.reignite( target, 2f );
				burned = true;
			}
		}
		GLog.p( "火焰打击：造成 " + actual + " 点火焰伤害" + (burned ? "，并灼烧 2 回合！" : "！") );
		return true;
	}

	//================ 冰冻斩击（51） ================

	/** 魔法伤害（受法术增幅/珠光护手）；施加冻伤 5 回合（已冻伤则升级为冰冻 2 回合）。 */
	private static boolean iceSlash( Item carrier, Char target ){
		int lvl = affixLevel( carrier );
		int dmg = Random.IntRange( 3, 12 ) + Random.IntRange( 1, 3 ) * lvl;
		IceSlashFx.show( target );
		Sample.INSTANCE.play( Assets.Sounds.HIT_MAGIC, 1, 1.1f * Random.Float( 0.87f, 1.15f ) );
		boolean upgraded = false;
		if (target.buff( Chill.class ) != null){
			//已冻伤 → 升级为冰冻 2 回合
			Chill old = target.buff( Chill.class );
			if (old != null) old.detach();
			Buff.affect( target, Frost.class, 2f );
			upgraded = true;
		} else {
			Buff.affect( target, Chill.class, 5f );
		}
		int actual = deal( target, dmg, new AffixMagicStrike() );
		if (upgraded){
			GLog.p( "冰冻斩击：目标已被冻伤，升级为冰冻！造成 " + actual + " 点魔法伤害" );
		} else {
			GLog.p( "冰冻斩击：造成 " + actual + " 点魔法伤害，冻伤 5 回合！" );
		}
		return true;
	}

	//================ 激光打击（60） ================

	/**
	 * 穿透激光：自施术者朝目标发射激光，沿直线贯穿至墙体（Ballistica.STOP_SOLID），
	 * 命中路径上**所有敌人**，每个敌人造成 5~12 魔法伤害（+每级 +1 最低 / +3 最高，受法术增幅/珠光护手）。
	 * 视觉复用游戏自带激光（Beam.DeathRay）；命中附带随伤害增强的粒子飞溅。内置 5 回合冷却。
	 */
	private static boolean laserStrike( Item carrier, Hero hero, Char target ){
		Level level = Dungeon.level;
		if (level == null || hero == null || hero.sprite == null || target == null) return false;
		int lvl = affixLevel( carrier );
		int dmgMin = 5 + lvl, dmgMax = 12 + 3 * lvl;

		Ballistica bolt = new Ballistica( hero.pos, target.pos, Ballistica.STOP_SOLID );
		int end = (bolt.collisionPos == null) ? target.pos : bolt.collisionPos;

		int total = 0, hits = 0;
		for (int cell : bolt.path){
			if (cell < 0 || cell >= level.length()) break;
			Char ch = Actor.findChar( cell );
			if (ch != null && ch != hero && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY){
				int dmg = Random.IntRange( dmgMin, dmgMax );
				int actual = deal( ch, dmg, new AffixMagicStrike() );
				total += actual;
				hits++;
				impactSplash( ch, actual, 0xBBEEFF );
			}
			if (cell == end) break;
		}

		if (hero.sprite.parent != null){
			hero.sprite.parent.add( new Beam.DeathRay( hero.sprite.center(),
					DungeonTilemap.raisedTileCenterToWorld( end ) ) );
		}
		Sample.INSTANCE.play( Assets.Sounds.RAY );
		GLog.p( "激光打击：造成总计 " + total + " 点魔法伤害" + (hits > 1 ? "（贯穿 " + hits + " 个敌人）" : "") );
		return true;
	}

	//================ 圣剑打击（61） ================

	/**
	 * 炽天使之剑：命中时自目标头顶落下光剑（剑锋朝下），落地爆十字圣光并飘散粒子，
	 * 造成 5~12 真实伤害（+每级 +1 最低 / +3 最高，受法术增幅/珠光护手）；
	 * 延迟 1 秒（Actor 真实时间延迟）后在十字范围（命中格 + 上下左右）重复一次。内置 5 回合冷却。
	 */
	private static boolean holySwordStrike( Item carrier, Hero hero, Char target ){
		int lvl = affixLevel( carrier );
		return holyStrike( hero, target, 5 + lvl, 12 + 3 * lvl, true );
	}

	/**
	 * 通用圣剑打击结算（供神圣之剑内建效果与词条 61 共用）：
	 * 造成 [dmgMin, dmgMax] 真实伤害（受法术增幅/珠光护手）；crossRepeat=true 时延迟 1 秒在十字范围再结算一次。
	 */
	public static boolean holyStrike( Hero hero, Char target, int dmgMin, int dmgMax, boolean crossRepeat ){
		Level level = Dungeon.level;
		if (level == null || target == null || !target.isAlive()) return false;
		dmgMax = Math.max( dmgMin, dmgMax );

		//第一段：命中目标（真实伤害，吃法术增幅/珠光护手）
		int dmg = Random.IntRange( dmgMin, dmgMax );
		int actual = dealTrue( target, dmg, new AffixMagicStrike() );
		HolySwordFx.show( target );
		Sample.INSTANCE.play( Assets.Sounds.HIT_MAGIC, 1, 1.05f );
		impactSplash( target, actual, 0xFFE9A0 );
		GLog.p( "圣剑打击：造成 " + actual + " 点真实伤害" );

		if (crossRepeat){
			//第二段：延迟 1 秒后在十字范围重复一次（伤害 + 特效）
			final int center = target.pos;
			final int mn = dmgMin, mx = dmgMax;
			final Level strikeLevel = level;
			Actor.addDelayed( new Actor(){
				@Override
				protected boolean act(){
					Actor.remove( this );
					//跨层安全：若这 1 秒内换了层（下楼/读档/回撤），本次延迟结算作废，避免命中错误层
					if (Dungeon.level == null || Dungeon.level != strikeLevel) return true;
					int total = 0, hits = 0;
					for (int cell : crossCells( center )){
						Char ch = Actor.findChar( cell );
						if (ch != null && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY){
							int d = Random.IntRange( mn, mx );
							int a = dealTrue( ch, d, new AffixMagicStrike() );
							total += a;
							hits++;
							impactSplash( ch, a, 0xFFE9A0 );
						}
						if (Dungeon.level != null && Dungeon.level.heroFOV != null
								&& cell >= 0 && cell < Dungeon.level.heroFOV.length
								&& Dungeon.level.heroFOV[cell]){
							HolySwordFx.showAt( cell );
						}
					}
					Sample.INSTANCE.play( Assets.Sounds.HIT_MAGIC, 1, 0.92f );
					if (hits > 0){
						GLog.p( "圣剑打击（十字）：造成总计 " + total + " 点真实伤害" );
					}
					return true;
				}
			}, 1f );
		}
		return true;
	}

	//================ 血色斩击（62） ================

	/**
	 * 穿透的血色刀光：自施术者朝目标斩出刀光，沿直线贯穿至墙体，命中路径上**所有敌人**，
	 * 每个敌人造成 5~15 物理伤害（+每级 +1 最低 / +3 最高；受攻击力增幅 / 暴击率 / 暴击倍数，
	 * **不受**法术增幅与珠光护手）；造成实际伤害合计的 50% 回复自身血量；
	 * 每个命中目标 50% 概率流血 5 回合。内置 5 回合冷却。
	 */
	private static boolean bloodSlash( Item carrier, Hero hero, Char target ){
		Level level = Dungeon.level;
		if (level == null || hero == null || hero.sprite == null || target == null) return false;
		int lvl = affixLevel( carrier );
		int dmgMin = 5 + lvl, dmgMax = 15 + 3 * lvl;
		int atkBonus = AffixStats.attackBonus( carrier );
		//玩家「属性里的暴击」（武器词条暴击率 + 传奇天赋·种子暴击 +35%）
		float critChance = com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
				.playerCritChance( carrier );
		float critMult = AffixStats.critMultiplier( carrier );

		Ballistica bolt = new Ballistica( hero.pos, target.pos, Ballistica.STOP_SOLID );
		int end = (bolt.collisionPos == null) ? target.pos : bolt.collisionPos;

		int total = 0, hits = 0;
		boolean anyCrit = false;
		for (int cell : bolt.path){
			if (cell < 0 || cell >= level.length()) break;
			Char ch = Actor.findChar( cell );
			if (ch != null && ch != hero && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY){
				int dmg = Random.IntRange( dmgMin, dmgMax ) + atkBonus;
				boolean crit = critChance > 0f && Random.Float() < critChance;
				if (crit){
					dmg = Math.round( dmg * critMult );
					anyCrit = true;
					if (ch.sprite != null) ch.sprite.showStatus(
							com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE, "暴击!" );
				}
				int actual = deal( ch, dmg, new AffixBloodStrike() );
				total += actual;
				hits++;
				BloodSlashFx.show( ch );
				impactSplash( ch, actual, 0xCC2222 );
				//每个命中目标各自 50% 概率施加**原版流血**（Bleeding；时长/强度由原版机制自然衰减，不新增任何自定义 buff）
				if (ch.isAlive() && Random.Float() < 0.5f && !ch.isImmune( Bleeding.class )){
					Bleeding bleed = Buff.affect( ch, Bleeding.class );
					if (bleed != null && bleed.target != null){
						bleed.set( 5f );
					}
				}
			}
			if (cell == end) break;
		}
		Sample.INSTANCE.play( Assets.Sounds.HIT_SLASH, 1, Random.Float( 0.9f, 1.1f ) );

		//回血：实际伤害合计的 50%（按"真正回复到的血量"提示，满血时不虚报）
		int heal = Math.round( total * 0.5f );
		int healed = 0;
		if (heal > 0 && hero.isAlive()){
			int hpBefore = hero.HP;
			hero.HP = Math.min( hero.HT, hero.HP + heal );
			healed = hero.HP - hpBefore;
			if (healed > 0 && hero.sprite != null) hero.sprite.showStatus(
					com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE, "+" + healed );
		}
		GLog.p( "血色斩击：造成总计 " + total + " 点物理伤害"
				+ (hits > 1 ? "（贯穿 " + hits + " 个敌人）" : "")
				+ (anyCrit ? "，暴击！" : "")
				+ (healed > 0 ? "，回复 " + healed + " 点生命" : "") );
		return true;
	}

	//================ ㊿ 藤蔓打击（52） ================

	private static boolean vineStrike( Hero hero, Char target ){
		if (Dungeon.level == null) return false;
		//束缚 3 回合（不做 BOSS 限定：文档未要求）
		Buff.affect( target, Roots.class, 3f );
		CellEmitter.bottom( target.pos ).start( LeafParticle.GENERAL, 0.1f, 8 );
		//目标周围召唤 2 个腐莓触手（受召唤物增幅：Tendril 已入 isSummon 白名单）
		int spawned = 0;
		ArrayList<Integer> offsets = new ArrayList<>();
		for (int i : PathFinder.NEIGHBOURS8) offsets.add( i );
		Collections.shuffle( offsets );
		for (int off : offsets){
			if (spawned >= 2) break;
			int cell = target.pos + off;
			if (cell < 0 || cell >= Dungeon.level.length()) continue;
			if (cell == hero.pos) continue;
			if (!Dungeon.level.passable[cell] || Dungeon.level.pit[cell]) continue;
			if (Actor.findChar( cell ) != null) continue;
			if (Tendril.spawn( hero, cell, 10f ) != null) spawned++; //life = baseLife+10 = 20 回合
		}
		Sample.INSTANCE.play( Assets.Sounds.PLANT );
		GLog.p( "藤蔓打击：束缚目标，" + (spawned > 0 ? "并召唤了 " + spawned + " 只腐莓触手！" : "但周围没有可以扎根的位置。") );
		return true;
	}

	//================ ㊿ 嘲讽（53） ================

	private static boolean taunt( Char target ){
		if (Char.hasProp( target, Char.Property.BOSS ) || Char.hasProp( target, Char.Property.MINIBOSS )){
			return false;	//BOSS/小BOSS 免疫，不触发
		}
		//原版敌意符石效果：目标强制索敌英雄（20 回合）
		Buff.prolong( target, StoneOfAggression.Aggression.class, StoneOfAggression.Aggression.DURATION );
		CellEmitter.center( target.pos ).start( Speck.factory( Speck.SCREAM ), 0.3f, 3 );
		Sample.INSTANCE.play( Assets.Sounds.READ );
		GLog.p( "嘲讽：目标被激怒了！" );
		return true;
	}

	//================ ㊾ 毁灭陨石（49） ================

	private static boolean meteorStrike( Hero hero, Char target ){
		Level level = Dungeon.level;
		if (level == null) return false;

		ArrayList<Integer> marked = new ArrayList<>();
		//1) 命中单位 1 格内必标（至多 9 格，3x3 含其所在格）
		markRing( marked, target.pos, PathFinder.NEIGHBOURS9, 9 );
		//2) 自身 2 格内必标（至多 18 格，5x5；PathFinder 无 NEIGHBOURS25，按地图宽度现算）
		int w = Dungeon.level.width();
		int[] ring25 = new int[25];
		int idx25 = 0;
		for (int dy = -2; dy <= 2; dy++){
			for (int dx = -2; dx <= 2; dx++){
				ring25[idx25++] = dy * w + dx;
			}
		}
		markRing( marked, hero.pos, ring25, 18 );
		//3) 全图随机补足到 50 格
		ArrayList<Integer> all = new ArrayList<>();
		for (int i = 0; i < level.length(); i++){
			if (level.passable[i] && !marked.contains( i )) all.add( i );
		}
		Collections.shuffle( all );
		for (int cell : all){
			if (marked.size() >= 50) break;
			marked.add( cell );
		}
		//4) 每格 40% 概率改标怪物所在格
		ArrayList<Integer> enemyCells = new ArrayList<>();
		for (Mob m : level.mobs.toArray( new Mob[0] )){
			if (m.isAlive() && m.alignment == Char.Alignment.ENEMY) enemyCells.add( m.pos );
		}
		for (int i = 0; i < marked.size(); i++){
			if (Random.Float() < 0.4f && !enemyCells.isEmpty()){
				marked.set( i, enemyCells.get( Random.Int( enemyCells.size() ) ) );
			}
		}
		//5) 去重后预警标记（感叹号）
		LinkedHashSet<Integer> unique = new LinkedHashSet<>( marked );
		final int[] cells = new int[unique.size()];
		int idx = 0;
		for (int cell : unique) cells[idx++] = cell;
		for (int cell : cells){
			GameScene.targetedCell( cell, 0f );
		}
		GLog.p( "毁灭陨石：天空暗了下来……" );
		//6) 下回合落石（Actor 延迟一回合，机制 M3）
		Actor.addDelayed( new Actor() {
			@Override
			protected boolean act() {
				meteorImpact( cells );
				Actor.remove( this );
				return true;
			}
		}, 1f );
		return true;
	}

	/** 在 center 周围（按给定偏移环，如 3x3/5x5）标记至多 want 个可站立格（总数同时受 50 格上限约束）。 */
	private static void markRing( ArrayList<Integer> marked, int center, int[] neighbours, int want ){
		ArrayList<Integer> offsets = new ArrayList<>();
		for (int i : neighbours) offsets.add( i );
		Collections.shuffle( offsets );
		Level level = Dungeon.level;
		int count = 0;
		for (int off : offsets){
			if (count >= want || marked.size() >= 50) return;
			int cell = center + off;
			if (cell < 0 || cell >= level.length()) continue;
			if (!level.passable[cell]) continue;
			if (marked.contains( cell )) continue;
			marked.add( cell );
			count++;
		}
	}

	/** 落石结算：对每个标记格内的敌人造成 40~100 物理伤害（受法术增幅，AffixMagicStrike 白名单通道）。 */
	private static void meteorImpact( int[] cells ){
		Level level = Dungeon.level;
		if (level == null) return;
		Sample.INSTANCE.play( Assets.Sounds.ROCKS );
		for (int cell : cells){
			if (cell < 0 || cell >= level.length()) continue;
			CellEmitter.get( cell ).start( Speck.factory( Speck.ROCK ), 0.1f, 6 );
			Char ch = Actor.findChar( cell );
			if (ch != null && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY){
				//毁灭陨石同属"施法型词条"：补算伤害增幅·坚毅不倒（回归基本功/愤怒由传奇钩子自动结算）
				ch.damage( withDamageAmp( Random.IntRange( 40, 100 ) ), new AffixMagicStrike() );
			}
		}
	}

	//================ 59 反伤（护甲专属词条，2026-10-13） ================

	//=============== 神器稀有词条：昆虫标本（75，2026-10-25） ===============

	/** 75 昆虫标本的伤害源：纯物理标识（不走法术增幅/元素抗性通道）。 */
	public static class AffixPhysicalStrike {
	}

	/**
	 * 75 昆虫标本：进入 BOSS 战（BOSS 首次上血条）时，BOSS 立刻受到
	 * 「最大生命 × 词条值%」的物理伤害，每场 BOSS 战只触发一次。
	 * - 触发入口：BossHealthBar.assignBoss()；
	 * - 持久化：InsectSpecimenMark 挂在 BOSS 身上，读档/重复上血条不会再次扣血；
	 * - 物理口径：先扣 BOSS 防御（drRoll），再进入护盾/无敌/适应等既有伤害管线。
	 */
	public static void onBossBattleStart( Mob boss ){
		if (boss == null || !boss.isAlive()) return;
		//读档重建关卡时 Dungeon.level 尚未赋值：此时 BOSS.damage() 会访问 Dungeon.level.mobs 而崩溃。
		//直接跳过结算，等真正进入 BOSS 战、再次 assignBoss 时再触发（2026-10-28 崩溃修复）。
		if (Dungeon.level == null) return;
		if (boss.buff( InsectSpecimenMark.class ) != null) return;

		int pct = AffixStats.insectSpecimenPercent();
		if (pct <= 0) return;

		//先打标记再结算：伤害触发的任何回调都不会让本效果重入
		Buff.affect( boss, InsectSpecimenMark.class );

		int raw = Math.max( 1, Math.round( boss.HT * pct / 100f ) );
		int dmg = Math.max( 0, raw - boss.drRoll() );
		if (dmg <= 0) return;

		boss.damage( dmg, new AffixPhysicalStrike() );
	}

	/** 反伤重入保护：防止"英雄反伤 → 攻击者尖刺/反伤 → 再反伤"的来回递归（与 SpikeTurtle.reflecting 同口径）。 */
	private static boolean reflectingThorns = false;

	/**
	 * 反伤结算入口（Char.damage 中调用）：英雄受到物理攻击伤害后，向攻击者反弹**固定**物理伤害。
	 * - 触发：攻击者为 Char（近战/远程物理攻击皆算，用户 2026-10-13 裁决），且伤害 >0；
	 *   陷阱/坠落/魔法/元素/持续伤害不触发（物理判定复用锁链甲耐久口径 BreakableMail.isPhysicalDamageSource）；
	 * - 反弹量 = 词条数值（护甲+神器位合计）− 攻击者护甲 DR（与硬甲尖刺僵尸的物理反弹口径一致）；
	 * - 目标死亡仍结算（同"被反伤致死的当次仍会反弹"口径），头顶弹白色数值。
	 */
	public static void onHeroPhysicalHit( Hero hero, Object src ){
		if (hero == null || reflectingThorns) return;
		int thorns = AffixStats.thornsValue();
		if (thorns <= 0) return;
		if (!(src instanceof Char)) return;
		Char attacker = (Char) src;
		if (attacker == hero || !attacker.isAlive()) return;
		//仅非同阵营（敌方/中立）的攻击者吃反伤，友军误伤不反弹
		if (attacker.alignment == hero.alignment) return;
		//物理口径：非魔法/非元素/非持续伤害/非饥饿（与锁链甲耐久计数同一判定）
		if (!com.shatteredpixel.shatteredpixeldungeon.items.armor.BreakableMail.isPhysicalDamageSource( src )) return;

		int reflected = Math.max( 0, thorns - attacker.drRoll() );
		if (reflected <= 0) return;

		reflectingThorns = true;
		try {
			attacker.damage( reflected, hero );
			if (attacker.sprite != null){
				attacker.sprite.showStatus( com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.NEUTRAL,
						Integer.toString( reflected ) );
			}
		} finally {
			reflectingThorns = false;
		}
	}
}
