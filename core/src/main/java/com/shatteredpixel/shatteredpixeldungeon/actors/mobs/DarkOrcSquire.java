/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 黑暗兽人小骑士：22~24 层稀有怪（每批刷怪池 12% 概率补位一只，同层至多 1 只）。
 * 属性：HP100（词条模式 200 / 困难词条模式 250）/ 攻 20~40 / 防 8~40 / 命中 40 / 闪避 12 / 经验 18 / 掉落一件 4 阶护甲。
 * 词条：必带「物理伤害减免」，生效值至少 20%（见 MobAffixFuncs）。
 *
 * 特性①：脱战每回合恢复 1 点血量。
 * 特性②：每场战斗一次 —— 受到物理攻击伤害导致自身血量低于 50% 时，
 *          该次伤害减免至多 150 点（D3=a：一次性减伤；法术/毒/陷阱/坠落不触发；脱战后重置可用）。
 * 特性③：每场战斗各免疫首次「物理伤害」与首次「魔法伤害」（各 1 次；脱战后重置）。
 * 特性④（2026-11-04，仅困难词条挑战/精英强敌）：血量从 >=15% 跌破 15% 时怒吼——
 *          移除过量伤害（血量钳制 15%）、移除自身全部负面BUFF、获得延迟伤害buff（矮人王三阶段同款：
 *          一切伤害进池每回合结算 10%，期间封禁回血）；脱战 2 回合后再次怒吼，移除该BUFF并净化剩余池值，
 *          血量恢复至 20%；恢复后可再次触发（循环）。
 *
 * 技能·吸取（初始冷却 3 回合 / 冷却 11 回合，射程 3 格）：
 *   非玩家且非 BOSS 目标：扣除其"50% 最大生命值"的血量，自身 HT/HP 同时增加扣除值
 *                          （持续到战斗结束：玩家脱战 1 回合后回落）
 *   玩家目标：武器每升级等级独立随机 +1~4 攻击力、防具每升级等级独立随机 +1~3 防御力，持续 8 回合
 *             （玩家处于魔法屏障/净化屏障/霸体时会免疫，吸取不产生该加成）
 *   吸取成功：自身冒"攻击力↑"，延迟约 0.5 秒冒"防御力↑"
 *   BOSS 目标无法吸取（需求明确排除 BOSS），此时按普通近战 AI 行动
 *
 * 攻击节奏：每 2 次普通攻击后的第 3 次攻击改用第 5 排动画，并造成 2 次伤害，每次 60%。
 * 均伤 > 35（含吸取攻击加成）时头顶常驻红色战镰标记（参考亡灵女王）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArmorShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.PurifyBarrierBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.BreakableMail;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.DarkKnightArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DarkOrcSquireSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class DarkOrcSquire extends Mob {

	@Override
	public void advanceChessOpening(int turns) {
		drainCooldown = Math.max(0, drainCooldown - turns);
	}

	//吸取冷却：初始 3 回合；发动后置 11 回合
	private static final int INITIAL_DRAIN_COOLDOWN = 3;
	private static final int DRAIN_COOLDOWN = 11;

	public static int chessDrainCooldown(int star) {
		return star >= 3 ? 11 : star == 2 ? 13 : 18;
	}
	//吸取射程（格）：需求明确"不局限 1 格，而是 3 格"
	private static final int DRAIN_RANGE = 3;
	//玩家目标加成持续回合
	private static final float DRAIN_BONUS_TURNS = 8f;
	//特性②格挡额度（D3=a：一次性最多减免 150 点）
	private static final int BLOCK_AMOUNT = 150;
	//亮出红色战镰的均伤阈值
	private static final float SCYTHE_AVG_THRESHOLD = 35f;
	//吸取加成上限收敛（避免玩家等级异常时出现极端数值）
	private static final int MAX_DRAIN_BONUS = 50;
	//必带「物理伤害减免」词条的生效值下限（%）
	public static final int MIN_PHYS_REDUCE = 20;

	{
		spriteClass = DarkOrcSquireSprite.class;

		HP = HT = baseHT();
		defenseSkill = 12;

		EXP = 18;
		maxLvl = 26;

		lootChance = 1f; //固定尝试掉落：首杀必掉黑暗骑士之甲，之后严格 30%（在 createLoot 内判定）
	}

	//吸取剩余冷却
	private int drainCooldown = INITIAL_DRAIN_COOLDOWN;
	//已完成的普通攻击次数（0~2）：达到 2 后下一次攻击为双段
	private int normalAttackCount = 0;
	//本次攻击是否为双段（即时状态，不入档）
	private boolean specialAttack = false;
	//本场战斗是否已用掉格挡（脱战即重置）
	private boolean blockUsed = false;
	//脱战持续回合数
	private int outOfCombatTurns = 0;
	//吸取获得的攻击力/防御力加成与其剩余回合
	private int drainAtkBonus = 0;
	private int drainDrBonus = 0;
	private float drainBonusLeft = 0f;
	//吸取非玩家目标获得的临时最大生命（含等量当前生命），战斗结束时扣回
	private int drainHtBoost = 0;
	//特性③：本场战斗是否已用掉「首次物理/魔法伤害免疫」（脱战重置）
	private boolean physImmuneUsed = false;
	private boolean magicImmuneUsed = false;
	//怒吼·延迟伤害生效中（困难词条/精英强敌专属；脱战 2 回合后净化并恢复，可重复触发）
	private boolean rageActive = false;

	/** 基础血量：常规 100；词条模式 200；困难词条模式（词条挑战 + 更难的词条挑战，含无尽局自动开启）250。 */
	private static int baseHT() {
		if (!Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE )) return 100;
		return BossAffixFuncs.harderAffixChallenge() ? 250 : 200;
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 20, 40 ) + drainAtkBonus;
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange( 8, 40 ) + drainDrBonus;
	}

	@Override
	public int attackSkill( Char target ) {
		return 40;
	}

	//灵视属性面板：damageRoll()/drRoll() 含吸取加成，用纯函数区间给出（不消耗随机数）
	@Override
	public int[] displayDamageRange() {
		return new int[]{ 20 + drainAtkBonus, 40 + drainAtkBonus };
	}

	@Override
	public int[] displayDefenseRange() {
		return new int[]{ 8 + drainDrBonus, 40 + drainDrBonus };
	}

	//掉落：黑暗骑士之甲（全局首杀 100%，之后严格 30%；不受财富/幸运加成影响）
	//lootChance 固定为 1，真正的概率在 createLoot 内独立掷出，30% 未命中返回 null = 什么都不掉。
	//亚托克斯之剑（2026-11-11）：解锁后 1% 概率优先掉落（独立判定，未命中走护甲逻辑）。
	@Override
	public Item createLoot() {
		if (com.shatteredpixel.shatteredpixeldungeon.MetaProgress.isWeaponUnlocked(
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AatroxSword.class.getSimpleName())
				&& Random.Float() < 0.01f) {
			return com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AatroxSword.createForDrop();
		}
		if (MetaProgress.darkKnightArmorDropped() && Random.Float() >= 0.3f) {
			return null;
		}
		MetaProgress.markDarkKnightArmorDropped();
		DarkKnightArmor armor = new DarkKnightArmor();
		armor.random();
		return armor;
	}

	/** 是否处于交战状态（与索敌目标互相交战）——特性①与吸取加成回落共用同一判定。 */
	public boolean inCombat() {
		return state == HUNTING && enemy != null && enemy.isAlive();
	}

	@Override
	protected boolean act() {

		//吸取冷却递减（麻痹/眩晕期间不推进，与刑天处决冷却口径一致；沉默期间停表）
		if (paralysed == 0 && drainCooldown > 0
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) {
			drainCooldown--;
		}

		//脱战判定：玩家脱战 1 回合后吸取加成回落；格挡恢复可用（"每场战斗一次"）
		if (inCombat()) {
			outOfCombatTurns = 0;
		} else {
			outOfCombatTurns++;
			if (blockUsed) {
				blockUsed = false;
			}
			//特性③「首次物理/魔法免疫」同为每场战斗一次，脱战一并恢复
			physImmuneUsed = false;
			magicImmuneUsed = false;
			if (outOfCombatTurns >= 1) {
				clearDrainBonus();
			}
		}

		//吸取加成剩余回合（8 回合）递减
		if (drainBonusLeft > 0f && paralysed == 0) {
			drainBonusLeft -= 1f;
			if (drainBonusLeft <= 0f) {
				drainAtkBonus = 0;
				drainDrBonus = 0;
			}
		}

		//特性①：脱战每回合恢复 1 点血量（怒吼延迟伤害期间封禁回血，口径同矮人王/克苏鲁）
		if (!inCombat() && paralysed == 0 && HP < HT && !rageActive) {
			HP++;
			com.shatteredpixel.shatteredpixeldungeon.ChessStats.healed(this, this, 1);
			if (sprite != null && Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
				sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "regen" ) );
			}
		}

		//怒吼·第二次：延迟伤害生效期间脱战 2 回合后 → 净化并恢复血量至 20%
		if (rageActive && !inCombat() && outOfCombatTurns >= 2) {
			endRage();
		}

		//技能·吸取
		if (canDrain()) {
			performDrain();
			refreshScytheMark();
			return true;
		}

		refreshScytheMark();
		return super.act();
	}

	//=========================== 技能·吸取 ===========================

	/** 吸取是否可用：冷却结束、有索敌目标、在射程 3 格内、且目标不是 BOSS（沉默期间不可吸取）。 */
	private boolean canDrain() {
		return drainCooldown <= 0
				&& paralysed == 0
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)
				&& state == HUNTING
				&& enemy != null
				&& enemy != this
				&& enemy.isAlive()
				&& Dungeon.level != null
				&& Dungeon.level.distance( pos, enemy.pos ) <= DRAIN_RANGE
				&& !isBossTarget( enemy );
	}

	private void performDrain() {

		Char target = enemy;

		drainCooldown = chessUnit != null
				&& com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.standalone()
				? chessCastCooldown(chessDrainCooldown(chessUnit.star)) : DRAIN_COOLDOWN;
		spend( 1f ); //吸取固定消耗 1 回合（与攻速无关）
		Invisibility.dispel( this );

		//表现：第 5 排动画（只做表现，不触发攻击结算）
		if (sprite instanceof DarkOrcSquireSprite && sprite.visible) {
			((DarkOrcSquireSprite)sprite).playDrain( target.pos );
		}

		if (target instanceof Hero) {
			drainFromHero( (Hero)target );
		} else {
			drainFromMob( target );
		}
	}

	/** 吸取非玩家、非 BOSS 目标：扣除其 50% 最大生命值的血量，自身 HT/HP 同增扣除值。 */
	private void drainFromMob( Char target ) {

		int drain = Math.max( 1, target.HT / 2 );

		//走引擎伤害流程：目标自身的护盾/减免照常生效；不越过 Char 契约
		target.damage( drain, this );

		//吸取生命：最大生命与当前生命同时增加（照本项目「躯壳转移」先例），战斗结束时扣回
		HT += drain;
		HP += drain;
		drainHtBoost += drain;

		if (sprite != null) {
			sprite.showStatus( CharSprite.POSITIVE, Integer.toString( drain ) );
		}
	}

	/** 吸取玩家：按其装备等级换攻击力/防御力加成（8 回合）。 */
	private void drainFromHero( Hero hero ) {

		//魔法屏障 / 净化屏障 / 霸体：该效果无效（仍消耗回合与冷却）
		if ( isDrainImmune( hero ) ) {
			if (sprite != null) {
				sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "immune" ) );
			}
			return;
		}

		//武器每升级等级独立随机 1~4；防具每升级等级独立随机 1~3（D4：每级各随机一次再求和）
		int weaponLv = 0;
		int armorLv = 0;
		if (hero.belongings.weapon() != null) {
			weaponLv = Math.max( 0, hero.belongings.weapon().level() );
		}
		if (hero.belongings.armor() != null) {
			armorLv = Math.max( 0, hero.belongings.armor().level() );
		}

		int atk = 0;
		for (int i = 0; i < weaponLv; i++) {
			atk += Random.NormalIntRange( 1, 4 );
		}
		int def = 0;
		for (int i = 0; i < armorLv; i++) {
			def += Random.NormalIntRange( 1, 3 );
		}
		atk = Math.min( atk, MAX_DRAIN_BONUS );
		def = Math.min( def, MAX_DRAIN_BONUS );

		drainAtkBonus += atk;
		drainDrBonus += def;
		drainBonusLeft = DRAIN_BONUS_TURNS;

		//吸取成功：冒"攻击力↑"，延迟约 0.5 秒冒"防御力↑"
		if (sprite != null) {
			sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "drain_atk" ) );
			if (sprite instanceof DarkOrcSquireSprite) {
				((DarkOrcSquireSprite)sprite).showDelayedStatus( Messages.get( this, "drain_def" ), 0.5f );
			}
		}
	}

	/** 玩家是否处于可抵消吸取的状态：魔法屏障（可叠加护盾）/ 净化屏障 / 霸体（免疫控制）。 */
	private static boolean isDrainImmune( Hero hero ) {
		return hero.buff( ArmorShieldBuff.class ) != null
				|| hero.buff( PurifyBarrierBuff.class ) != null
				|| hero.buff( ZealotTalentFuncs.SuperArmorBuff.class ) != null;
	}

	/** 目标是否为 BOSS（吸取对 BOSS 无效）：用项目图鉴 BOSS 区清单判定。 */
	private static boolean isBossTarget( Char c ) {
		return c != null && Bestiary.BOSSES.entities().contains( c.getClass() );
	}

	/** 吸取加成回落：攻/防加成清零；非玩家吸取获得的临时最大生命（含等量当前生命）扣回。 */
	private void clearDrainBonus() {
		drainAtkBonus = 0;
		drainDrBonus = 0;
		drainBonusLeft = 0f;
		if (drainHtBoost > 0) {
			HT = Math.max( 1, HT - drainHtBoost );
			if (HP > HT) {
				HP = HT;
			}
			drainHtBoost = 0;
		}
		if (sprite instanceof DarkOrcSquireSprite) {
			((DarkOrcSquireSprite)sprite).showScytheMark( averageDamage() > SCYTHE_AVG_THRESHOLD );
		}
	}

	/** 当前均伤（含吸取攻击加成），用于"均伤 > 35 亮出红色战镰"。 */
	private float averageDamage() {
		return ( 20 + 40 ) / 2f + drainAtkBonus;
	}

	private void refreshScytheMark() {
		if (sprite instanceof DarkOrcSquireSprite) {
			DarkOrcSquireSprite s = (DarkOrcSquireSprite)sprite;
			//仅在精灵可见时创建/保留标记（否则标记会浮在玩家的迷雾里）
			s.showScytheMark( s.visible && averageDamage() > SCYTHE_AVG_THRESHOLD );
		}
	}

	//=========================== 特性②：格挡过量伤害 ===========================

	/**
	 * 每场战斗一次：受到物理攻击伤害导致自身血量低于 50% 时，该次伤害减免至多 150 点（D3=a）。
	 * 物理口径复用项目统一的 BreakableMail.isPhysicalDamageSource（法术/毒/陷阱/坠落不触发）。
	 */
	@Override
	public int defenseProc( Char enemy, int damage ) {

		if (!blockUsed && damage > 0
				&& BreakableMail.isPhysicalDamageSource( enemy )
				&& HP > HT / 2 && HP - damage < HT / 2) {

			blockUsed = true;
			damage = Math.max( 0, damage - BLOCK_AMOUNT );

			if (sprite != null) {
				sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "block" ) );
			}
		}

		return super.defenseProc( enemy, damage );
	}

	//=========================== 特性③：首次物理 / 魔法伤害免疫 ===========================

	/**
	 * 每场战斗各免疫首次「物理伤害」与首次「魔法伤害」（各 1 次，脱战重置）。
	 * 物理口径复用项目统一分桶 {@link com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs#isPhysicalSource}
	 * （与必带词条「物理伤害减免」、BOSS「适应」一致；陷阱/坠落等归其它桶，不算物理、不消耗免疫）；
	 * 魔法复用 AntiMagic.RESISTS。
	 * 免疫时把本次伤害置 0 后仍走 super.damage，保留受击唤醒/仇恨/其它既有受击流程。
	 */
	@Override
	public void damage( int dmg, Object src ) {

		if (dmg > 0 && isAlive()) {
			boolean physical = com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.isPhysicalSource( src );
			boolean magic = src != null && AntiMagic.RESISTS.contains( src.getClass() );

			if (physical && !physImmuneUsed) {
				physImmuneUsed = true;
				if (sprite != null) sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "immune_hit" ) );
				dmg = 0;
			} else if (magic && !magicImmuneUsed) {
				magicImmuneUsed = true;
				if (sprite != null) sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "immune_hit" ) );
				dmg = 0;
			}
		}

		//怒吼·延迟伤害（困难词条/精英强敌专属；口径同矮人王三阶段）：
		//延迟结算自身（DeferedDamage 的回合 tick）不再入池，否则池值被静默吞掉
		if (isAlive() && dmg > 0 && rageEligible()) {
			boolean deferredTick = src instanceof Viscosity.DeferedDamage;
			if (rageActive && !deferredTick) {
				//延迟伤害生效期间：一切伤害进入延迟池（每回合结算池值 10%），血量冻结
				Viscosity.DeferedDamage deferred = Buff.affect( this, Viscosity.DeferedDamage.class );
				deferred.extend( dmg );
				if (sprite != null) {
					sprite.showStatus( CharSprite.WARNING, Messages.get( Viscosity.class, "deferred", dmg ) );
				}
				return;
			} else if (!rageActive && HP > 0
					&& HP * 100 >= HT * 15 && (HP - dmg) * 100 < HT * 15) {
				//血量从 >=15% 跌破 15%：移除过量伤害（钳制在 15%）→ 怒吼 → 清负面 → 进入延迟伤害状态
				int floorHP = Math.max( 1, Math.round( HT * 0.15f ) );
				dmg = Math.max( 0, HP - floorHP );
				beginRage();
			}
		}

		super.damage( dmg, src );
	}

	//=========================== 怒吼·延迟伤害（困难词条/精英强敌专属） ===========================

	/** 怒吼机制是否启用：困难词条挑战（词条挑战+更难开关）或精英强敌挑战。 */
	private static boolean rageEligible() {
		return (Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE ) && SPDSettings.harderAffixChallenge())
				|| Dungeon.isChallenged( Challenges.CHAMPION_ENEMIES );
	}

	/** 第一次怒吼：移除自身全部负面BUFF，进入延迟伤害状态。 */
	private void beginRage() {
		rageActive = true;
		purgeNegatives();
		if (sprite != null) {
			sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "roar" ) );
			if (Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
				sprite.centerEmitter().start( Speck.factory( Speck.SCREAM ), 0.4f, 2 );
			}
		}
		Sample.INSTANCE.play( Assets.Sounds.CHALLENGE );
	}

	/** 第二次怒吼：移除延迟伤害buff并净化剩余池值，血量恢复至 20%（可重复触发）。 */
	private void endRage() {
		rageActive = false;
		Buff.detach( this, Viscosity.DeferedDamage.class );
		HP = Math.max( HP, Math.max( 1, Math.round( HT * 0.20f ) ) );
		if (sprite != null) {
			sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "roar_purify" ) );
			if (Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
				sprite.centerEmitter().start( Speck.factory( Speck.SCREAM ), 0.4f, 2 );
			}
		}
		Sample.INSTANCE.play( Assets.Sounds.CHALLENGE );
	}

	/** 移除自身全部负面BUFF（怒吼瞬间；延迟伤害buff此时尚未挂载，不受影响）。 */
	private void purgeNegatives() {
		for (Buff b : buffs()) {
			if (b.type == Buff.buffType.NEGATIVE) {
				b.detach();
			}
		}
	}

	//=========================== 攻击节奏：每 2 次普通攻击后第 3 次为双段 ===========================

	@Override
	protected boolean doAttack( Char enemy ) {

		//每次攻击前重算本次是否为双段（避免上一次的残留状态误用）
		specialAttack = ( normalAttackCount >= 2 );
		if (sprite instanceof DarkOrcSquireSprite) {
			((DarkOrcSquireSprite)sprite).useSecondAnim = specialAttack;
		}

		return super.doAttack( enemy );
	}

	/**
	 * 双段攻击：第 3 次攻击造成 2 次伤害，每次 60%。
	 * 注意 Char.attack(Char) 是 final，只能重写带倍率的三参版本（所有攻击路径都汇入此方法）。
	 * 走引擎 attack 流程 → 命中判定/防御减免/命中特效等全部沿用，不手算伤害。
	 */
	@Override
	public boolean attack( Char enemy, float dmgMulti, float dmgBonus, float accMulti ) {

		if (specialAttack) {
			specialAttack = false;
			normalAttackCount = 0;

			boolean result = super.attack( enemy, 0.6f, 0f, 1f );       //第 1 段
			if (enemy != null && enemy.isAlive()) {
				result |= super.attack( enemy, 0.6f, 0f, 1f );          //第 2 段（目标已阵亡则不补刀）
			}
			return result;
		}

		normalAttackCount++;
		return super.attack( enemy, dmgMulti, dmgBonus, accMulti );
	}

	//=========================== 存档 ===========================

	private static final String DRAIN_COOLDOWN_TAG = "drain_cooldown";
	private static final String NORMAL_ATTACKS = "normal_attack_count";
	private static final String BLOCK_USED = "block_used";
	private static final String OUT_OF_COMBAT = "out_of_combat_turns";
	private static final String ATK_BONUS = "drain_atk_bonus";
	private static final String DR_BONUS = "drain_dr_bonus";
	private static final String BONUS_LEFT = "drain_bonus_left";
	private static final String HT_BOOST = "drain_ht_boost";
	private static final String PHYS_IMMUNE_USED = "phys_immune_used";
	private static final String MAGIC_IMMUNE_USED = "magic_immune_used";
	private static final String RAGE_ACTIVE = "rage_active";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( DRAIN_COOLDOWN_TAG, drainCooldown );
		bundle.put( NORMAL_ATTACKS, normalAttackCount );
		bundle.put( BLOCK_USED, blockUsed );
		bundle.put( OUT_OF_COMBAT, outOfCombatTurns );
		bundle.put( ATK_BONUS, drainAtkBonus );
		bundle.put( DR_BONUS, drainDrBonus );
		bundle.put( BONUS_LEFT, drainBonusLeft );
		bundle.put( HT_BOOST, drainHtBoost );
		bundle.put( PHYS_IMMUNE_USED, physImmuneUsed );
		bundle.put( MAGIC_IMMUNE_USED, magicImmuneUsed );
		bundle.put( RAGE_ACTIVE, rageActive );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		drainCooldown = bundle.getInt( DRAIN_COOLDOWN_TAG );
		normalAttackCount = bundle.getInt( NORMAL_ATTACKS );
		blockUsed = bundle.getBoolean( BLOCK_USED );
		outOfCombatTurns = bundle.getInt( OUT_OF_COMBAT );
		drainAtkBonus = bundle.getInt( ATK_BONUS );
		drainDrBonus = bundle.getInt( DR_BONUS );
		drainBonusLeft = bundle.getFloat( BONUS_LEFT );
		drainHtBoost = bundle.getInt( HT_BOOST );
		physImmuneUsed = bundle.getBoolean( PHYS_IMMUNE_USED );
		magicImmuneUsed = bundle.getBoolean( MAGIC_IMMUNE_USED );
		rageActive = bundle.getBoolean( RAGE_ACTIVE );
		specialAttack = false;
	}
}
