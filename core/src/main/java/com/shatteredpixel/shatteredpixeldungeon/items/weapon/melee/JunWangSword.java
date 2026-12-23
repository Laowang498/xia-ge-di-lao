/*
 * 虾哥地牢 —— 剑仙初始武器「君王之剑」
 *
 * 设定：据说是虾哥亲自锻造的武器，融合了七色石与护符的力量，
 * 但因其经历了千万年的时光如今已失去光环。
 *
 * 数值：1 阶近战武器，2~8 点伤害，需求 10 点力量。
 * 特性：
 *  - 攻击距离固定为 3（复用 KindOfWeapon.canReach 的 reachFactor 钩子，需视线，墙体阻挡）
 *  - 超过 1 格视作投掷口径结算，每多 1 格伤害 -30%（地板 10%）
 *  - 每进阶一档（每 5 级）攻速 -15%，攻速地板 0.2；总攻击间隔封顶 2 回合（越强化越慢）
 *  - 不可丢弃、不可投掷、不可出售、死亡不进骸骨堆
 *  - 始终是悬浮的主剑（视觉由 JianXianSwordVisual 渲染）
 *
 * 注意：本类只负责数值与拦截；远程攻击的结算入口在 Hero.actAttack 的剑仙分支。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class JunWangSword extends MeleeWeapon {

	/** 图标槽位：10 阶段进阶外观（第 35 行 xy(3,35)~xy(12,35)），阶段1 为基准/兜底 */
	public static final int IMAGE = ItemSpriteSheet.JUNWANG_SWORD_S1;

	/** 10 个阶段的贴图槽位：+0~+4=阶段1，之后每满 5 级进一阶，+45 级及以上固定阶段10 */
	public static final int[] STAGE_IMAGES = {
			ItemSpriteSheet.JUNWANG_SWORD_S1,  ItemSpriteSheet.JUNWANG_SWORD_S2,
			ItemSpriteSheet.JUNWANG_SWORD_S3,  ItemSpriteSheet.JUNWANG_SWORD_S4,
			ItemSpriteSheet.JUNWANG_SWORD_S5,  ItemSpriteSheet.JUNWANG_SWORD_S6,
			ItemSpriteSheet.JUNWANG_SWORD_S7,  ItemSpriteSheet.JUNWANG_SWORD_S8,
			ItemSpriteSheet.JUNWANG_SWORD_S9,  ItemSpriteSheet.JUNWANG_SWORD_S10,
	};

	/** 固定攻击距离（格） */
	public static final int REACH = 3;

	/** 每多 1 格的伤害衰减率 */
	public static final float FALLOFF_PER_CELL = 0.30f;
	/** 伤害衰减地板 */
	public static final float FALLOFF_FLOOR = 0.10f;

	public JunWangSword() {
		image = IMAGE;
		tier = 1;               // 1 阶
		unique = true;          // 唯一：不进随机掉落池、不能重复持有
		bones = false;          // 死亡后不进骸骨堆
		hitSound = com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1.1f;
	}

	//==================== 阶段进阶外观（Q8） ====================

	/** 每一阶需要的强化等级（每满 5 级换一次贴图，与临时等级无关） */
	public static final int LEVELS_PER_STAGE = 5;

	/** 阶段下标（0~9）：+0~+4=0、+5~+9=1 …… +45 级及以上=9（临时等级不改变外观） */
	public static int stageIndex( int lvl ) {
		if (lvl <= 0) return 0;
		return Math.min( STAGE_IMAGES.length - 1, lvl / LEVELS_PER_STAGE );
	}

	/** 指定等级对应的贴图槽位 */
	public static int imageForLevel( int lvl ) {
		return STAGE_IMAGES[stageIndex( lvl )];
	}

	/** 本剑当前阶段（0~9）；用真实 level()，不含筑墙临时等级 */
	public int stage() {
		return stageIndex( level() );
	}

	/** 背包 / 快捷栏 / 地面 / 飞剑统一走这里：图标随真实等级进阶 */
	@Override
	public int image() {
		return imageForLevel( level() );
	}

	//==================== 数值 ====================

	/**
	 * 最小伤害：1 阶基准 2，每级 +1（2026-10-26 用户口径：成长 1-1）。
	 * 10 级后（第 11 级起）成长变为 1-2，此时最小伤害仍每级 +1（见 {@link #max(int)}）。
	 */
	@Override
	public int min( int lvl ) {
		return 2 + lvl;
	}

	/**
	 * 最大伤害：1 阶基准 8，每级 +1；
	 * 10 级后（第 11 级起）每级再额外 +1，即成长 1-1 → 1-2（与 GrowthSpear 同口径）。
	 * 盘古重剑「额外强化」1/2/3 级 → 每级成长再 +1/+2/+3（在 1-1/1-2 基础上叠加）。
	 * 悟性属性 2「剑类武器伤害 +0~1」在此叠加。
	 */
	@Override
	public int max( int lvl ) {
		int base = 8 + lvl;
		//10 级后成长 1-2：第 11 级起每多 1 级额外 +1 最大伤害
		if (lvl > 10) base += lvl - 10;
		Hero hero = Dungeon.hero;
		//2026-10-26 修正：原来用 heroClass == JIANXIAN 判定，导致经「蜕变秘卷」获得剑仙天赋的
		//其它职业拿不到「额外强化」；与项目统一口径 isClassOrMeta 对齐。
		if (hero != null && hero.isClassOrMeta(
				com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.JIANXIAN)) {
			//额外强化：天赋等级即「每级额外最大伤害」
			int enhance = hero.pointsInTalent(
					com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.JX_ENHANCE );
			if (enhance > 0) base += lvl * enhance;

			base += com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
					.JianXianTalentFuncs.insightSwordMaxBonus( hero );
		}
		return base;
	}

	//武技：原版剑类「顺劈」
	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		int dmgBoost = augment.damageFactor(5 + buffedLvl());
		Sword.cleaveAbility(hero, target, 1, dmgBoost, this);
	}

	@Override
	public String abilityInfo() {
		int dmgBoost = levelKnown ? 5 + buffedLvl() : 5;
		if (levelKnown){
			return Messages.get(this, "ability_desc",
					augment.damageFactor(min() + dmgBoost), augment.damageFactor(max() + dmgBoost));
		} else {
			return Messages.get(this, "typical_ability_desc", min(0) + dmgBoost, max(0) + dmgBoost);
		}
	}

	public String upgradeAbilityStat(int level) {
		int dmgBoost = 5 + level;
		return augment.damageFactor(min(level) + dmgBoost) + "-" + augment.damageFactor(max(level) + dmgBoost);
	}

	//==================== 攻击距离 ====================

	/**
	 * 攻击距离固定为 3。
	 * canReach 会用 PathFinder 按 reach 计算路线（墙体阻挡、其他角色阻挡），
	 * 因此 2/3 格攻击天然「需要视线」，无需额外判定。
	 */
	@Override
	public int reachFactor( Char owner ) {
		//2026-10-25：怪物挑战中剑仙「御剑」被动失效，按普通近战距离
		if (owner == Dungeon.hero
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.isActive()){
			return super.reachFactor( owner );
		}
		return REACH;
	}

	/**
	 * 飞剑 +3：无视墙体攻击（只看直线距离，不做 PathFinder 连通性检查）。
	 * 仍然受 3 格距离上限约束。
	 */
	@Override
	public boolean canReach( Char owner, int target, int extraReach ) {
		//2026-10-25：怪物挑战中剑仙「御剑」被动失效，不再获得无视墙体的 3 格攻击
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.isActive()){
			return super.canReach( owner, target, extraReach );
		}
		if (owner != null && owner == Dungeon.hero
				&& ((Hero)owner).heroClass
						== com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.JIANXIAN
				&& com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
						.flyingSwordIgnoresWalls( (Hero)owner )) {
			return Dungeon.level.distance( owner.pos, target ) <= REACH + Math.max( 0, extraReach );
		}
		return super.canReach( owner, target, extraReach );
	}

	//==================== 阶段减速（越强化越慢） ====================

	/**
	 * 2026-11-01 玩家口径：每进阶一档（每 5 级）攻速 -15%，攻速地板 0.2（即间隔最多 ×5）。
	 * 原来「盘古重剑专精每阶 +5% 间隔」的设定**取消**，改为不分专精、只看等级的通则。
	 * 同时总减速封顶：不管多少阶，最终攻击间隔不超过 {@link #MAX_DELAY}（2 回合攻击一次）。
	 */
	public static final float SPEED_LOSS_PER_STAGE = 0.15f;
	/** 攻速地板（1 / 间隔倍率上限 5 倍） */
	public static final float MIN_SPEED_FACTOR = 0.2f;
	/** 攻击间隔上限：最多 2 回合攻击一次 */
	public static final float MAX_DELAY = 2f;

	@Override
	public float delayFactor( Char owner ) {
		float delay = super.delayFactor( owner );
		if (owner instanceof Hero) {
			float speed = Math.max( MIN_SPEED_FACTOR, 1f - SPEED_LOSS_PER_STAGE * stage() );
			delay /= speed;
			//总减速封顶：2 回合一次
			delay = Math.min( delay, MAX_DELAY );
		}
		return delay;
	}

	//==================== 伤害衰减 ====================

	/**
	 * 距离衰减系数：1 格 1.0；每多 1 格 -30%，最低 10%。
	 * 2 格 0.70 / 3 格 0.40 / 4 格 0.10 / 更远 0.10
	 */
	public static float distanceFalloff( int distance ) {
		if (distance <= 1) return 1f;
		return Math.max( FALLOFF_FLOOR, 1f - FALLOFF_PER_CELL * (distance - 1) );
	}

	/**
	 * 远程（>1 格）命中时的伤害：按距离乘衰减。
	 *
	 * 注意：远程攻击统一由 Hero.actAttack 的剑仙分支调用 Hero.shoot(..., dmgMulti) 结算，
	 * 衰减系数已在 dmgMulti 里传过一次。这里**不能再乘一次**，否则 2 格会变成 0.7*0.7=0.49
	 * （双重衰减）。因此本方法保持原样，只保留 distanceFalloff 供调用方取系数。
	 */

	//==================== 天赋挂点 ====================

	/**
	 * 命中后回调：盘古重剑「巨剑格挡」与「真伤打击」挂在这里。
	 *
	 * 注意：剑仙「剑力掌控」的次数**不在这里累计**。proc 可能被同一次攻击触发多次
	 * （羊刀双触发、齐射/千万剑决里飞出的剑、词条附伤），异步结算时 attackingWeapon()
	 * 还会回落到主剑，导致附带特效额外减少所需次数并让齐射自我连锁。
	 * 计数统一在 Hero.attack() 入口按「一次攻击」结算（见 Hero.attack 开头）。
	 */
	@Override
	public int proc( Char attacker, Char defender, int damage ) {
		int dmg = super.proc( attacker, defender, damage );
		if (attacker instanceof Hero) {
			Hero hero = (Hero) attacker;
			//盘古重剑「巨剑格挡」：只要挥出主剑就获得护盾（击杀同样生效）
			com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
					.onPanguAttack( hero );
			//德玛西亚「真伤打击」：主剑命中时按天赋把部分伤害转为真实伤害
			if (defender != null && defender.isAlive()) {
				dmg = com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
						.convertMainSwordTrueDamage( hero, defender, dmg );
			}
			//近距离攻击演出（纯视觉，不影响结算）：悬浮的剑本体飘到相邻敌人面前斜劈一下再飞回。
			//远程攻击的飞行已由 Hero.actAttack 的剑仙分支负责，这里只补相邻的情况。
			//startFlight 正在演出中会返回 false，同一次攻击里 proc 多次触发也不会叠演出。
			if (defender != null && Dungeon.level != null
					&& Dungeon.level.adjacent( attacker.pos, defender.pos )) {
				com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
						.playSwordFxFlight( hero, this, defender, null );
			}
		}
		return dmg;
	}

	/** 筑墙：临时提升的等级计入有效等级（仅盘古重剑专精） */
	@Override
	public int buffedLvl() {
		int lvl = super.buffedLvl();
		if (Dungeon.hero != null
				&& Dungeon.hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.JIANXIAN) {
			lvl += com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
					.JianXianTalentFuncs.tempSwordLevel( Dungeon.hero );
		}
		return lvl;
	}

	//==================== 不可丢弃 / 不可投掷 / 不可出售 ====================

	@Override
	public void doDrop( Hero hero ) {
		GLog.w( Messages.get( this, "no_drop" ) );
	}

	@Override
	public void doThrow( Hero hero ) {
		GLog.w( Messages.get( this, "no_drop" ) );
	}

	/** 不可出售：价值恒为 0（商店不会列出 0 价物品） */
	@Override
	public int value() {
		return 0;
	}

}
