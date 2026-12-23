/*
 * 宝可梦模式·技能定义表
 *
 * 统一维护技能名、属性、耗蓝、冷却、描述与释放方式，
 * 供 TamedMob 结算、WndTamedInfo 图标、WndTamedSkill 说明共用。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed;

import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EvilDwarfWarrior;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FullArmorShieldBrute;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GoblinElite;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RatGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldedGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldPool;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowShieldGoblin;
import com.watabou.utils.Random;

public final class PetSkillDef {

	public final int id;
	public final String cn;
	public final PetElement element;
	public final int manaCost;
	public final int cooldown;
	/** 描述里的数字/关键词用 _..._ 包裹，UI 会显示为金色。 */
	public final String description;
	/** true = 点击立刻生效；false = 进入“下一次攻击附带”状态。 */
	public final boolean instant;
	/** true = 强化类（自身 Buff / 下一次攻击强化）：施法图标回自身并缩小消失。 */
	public final boolean enhancement;
	/** 目标距离限制：0 = 自身/无目标，>0 = 需要该距离内的敌人。 */
	public final int range;
	/** true = 被动技能，不占主动技能槽。 */
	public final boolean passive;
	/** true = 冷却从效果结束时才开始计算。 */
	public final boolean cooldownAfter;

	private PetSkillDef( int id, String cn, PetElement element, int manaCost, int cooldown,
			String description, boolean instant, boolean enhancement ){
		this( id, cn, element, manaCost, cooldown, description, instant, enhancement, 0, false, false );
	}

	private PetSkillDef( int id, String cn, PetElement element, int manaCost, int cooldown,
			String description, boolean instant, boolean enhancement,
			int range, boolean passive, boolean cooldownAfter ){
		this.id = id;
		this.cn = cn;
		this.element = element;
		this.manaCost = manaCost;
		this.cooldown = cooldown;
		this.description = description;
		this.instant = instant;
		this.enhancement = enhancement;
		this.range = range;
		this.passive = passive;
		this.cooldownAfter = cooldownAfter;
	}

	private static final PetSkillDef NONE =
			new PetSkillDef( PokemonMode.SKILL_NONE, "无", PetElement.NORMAL, 0, 0, "无", false, false );

	private static final PetSkillDef[] ALL = new PetSkillDef[]{
			NONE,
			new PetSkillDef( PokemonMode.SKILL_CHARGE, "蓄力冲撞", PetElement.NORMAL, 5, 4,
					"蓄力冲撞，下一次攻击造成 _1.5 倍伤害_。", false, true ),
			new PetSkillDef( PokemonMode.SKILL_VENOM, "毒液", PetElement.POISON, 5, 4,
					"下一次攻击额外造成 _4_ 点伤害。", false, true ),
			new PetSkillDef( PokemonMode.SKILL_HARDEN, "硬化", PetElement.EARTH, 5, 4,
					"_2_ 回合内防御力 _+5_。", false, true ),
			new PetSkillDef( PokemonMode.SKILL_BITE, "啃咬", PetElement.NORMAL, 5, 3,
					"下一次攻击 _必定命中_，额外造成 _1+等级×0.45_ 物理伤害；_10%_ 概率流血 _3_ 回合。", false, true ),
			new PetSkillDef( PokemonMode.SKILL_POISON_INJECT, "毒液注射", PetElement.POISON, 8, 7,
					"下一次攻击附带 _1~3_ 点毒素伤害，_50%_ 概率中毒 _2_ 回合。", false, true ),
			new PetSkillDef( PokemonMode.SKILL_DOUBLE_CLAW, "双钳打击", PetElement.NORMAL, 10, 4,
					"下一次攻击连打 _2_ 次，第二击造成 _50%_ 伤害并附带 _50%_ 攻击特效。", false, true ),
			new PetSkillDef( PokemonMode.SKILL_SHELL_DEFENSE, "蟹壳防御", PetElement.EARTH, 12, 8,
					"立即获得树肤，护甲 _1~2+等级_，持续 _3_ 回合。", true, true ),
			new PetSkillDef( PokemonMode.SKILL_SNOW_HARDEN, "硬化", PetElement.WATER, 10, 8,
					"获得 _2+等级_ 点防御上限提升，持续 _3_ 回合；若站在水上，额外获得 _2+等级×0.7_ 点护盾，持续 _2_ 回合。", true, true ),
			new PetSkillDef( PokemonMode.SKILL_SPEAR_PIERCE, "投矛/穿刺", PetElement.NORMAL, 8, 3,
					"敌人距离 _2 格以上_ 时补充 _1_ 根矛；_2 格内_ 时下一次攻击对目标及其身后敌人造成伤害。", false, true ),
			new PetSkillDef( PokemonMode.SKILL_DISTURB, "扰乱", PetElement.DARK, 16, 5,
					"发出嗡嗡声，使 _1 格内_ 所有敌人 _命中率 -10%_，持续 _3 回合_，可叠加至 _100%_；"
							+ "自身 1 格内的其它苍蝇会免费跟唱一次。", true, true, 1, false, false ),
			new PetSkillDef( PokemonMode.SKILL_FLY_SPEED, "加速飞行", PetElement.WIND, 8, 5,
					"获得 _200% 移速_，下回合结束时降回 _100%_，效果共持续 _4 回合_；冷却从效果结束时开始。",
					true, true, 0, false, true ),
			new PetSkillDef( PokemonMode.SKILL_SLAM, "跳砸", PetElement.NORMAL, 8, 6,
					"标记 _2 格内_ 敌人并跳到其上方，造成 _4+等级×0.28 ~ 12+等级×0.5_ 物理伤害并击退 _1 格_。",
					true, false, 2, false, false ),
			new PetSkillDef( PokemonMode.SKILL_SLIME_CHARGE, "冲撞", PetElement.NORMAL, 8, 3,
					"标记 _6 格内_ 敌人路径并冲撞，对路径上所有敌人造成 _2+等级×0.2 ~ 6+等级×0.4_ 物理伤害并击退 _1 格_。",
					true, false, 6, false, false ),
			new PetSkillDef( PokemonMode.SKILL_FROST_FIELD, "冰霜场", PetElement.WATER, 11, 10,
					"在自身周围 _1 格_ 生成冰霜场持续 _3 回合_；每回合对其中敌人造成 _1+等级×0.2_ 水系魔法伤害并施加 _3 回合冻伤_；"
							+ "若敌人已有 _2 回合冻伤_ 且站在水上，则改为冰冻 _1 回合_。冷却从效果结束时开始。",
					true, true, 1, false, true ),
			new PetSkillDef( PokemonMode.PASSIVE_HONEY_SHARE, "饮蜜分享", PetElement.NORMAL, 0, 0,
					"玩家饮用露水时，自身恢复相同生命。", false, false, 0, true, false ),
			new PetSkillDef( PokemonMode.PASSIVE_FROST_ARMOR, "冰场强化", PetElement.WATER, 0, 0,
					"释放冰霜场时，自身最大防御 _+3_，持续 _3 回合_。", false, false, 0, true, false ),
			new PetSkillDef( PokemonMode.PASSIVE_PERMAFROST, "永冻深冰", PetElement.WATER, 0, 0,
					"生命低于 _50%_ 时冰冻自身 _3 回合_（被控制/召回打断）；期间防御 _+50%_、每回合结束恢复 _5+等级×0.1_ 生命、"
							+ "跳过行动；冷却 _450 回合_。", false, false, 0, true, false ),
			new PetSkillDef( PokemonMode.SKILL_SWIFT_STEP, "迅捷步伐", PetElement.METAL, 11, 10,
					"获得 _100% 移速_ 持续 _3 回合_；期间下一次攻击命中时恢复自身 _3_ 点生命。",
					true, true ),
			new PetSkillDef( PokemonMode.SKILL_METAL_STRIKE, "重金打击", PetElement.METAL, 7, 8,
					"_3 回合内_ 下一次攻击命中额外造成 _1+等级×0.12 ~ 4+等级×0.22_ 点金属性物理伤害。",
					true, true ),
			new PetSkillDef( PokemonMode.SKILL_SHIELD_REBUILD, "护盾重构", PetElement.EARTH, 20, 25,
					"没有护盾时，刷新被动护盾（_12_ 点）。", true, false ),
			new PetSkillDef( PokemonMode.SKILL_SHIELD_BURN, "燃盾打击", PetElement.EARTH, 3, 5,
					"消耗 _5+等级×0.5_ 点护盾；_3 回合内_ 下一次攻击命中额外造成等量土属性物理伤害。",
					true, true ),
			new PetSkillDef( PokemonMode.SKILL_FLURRY, "乱棍击打", PetElement.NORMAL, 7, 4,
					"对攻击距离内一个单位快速攻击 _3_ 次，每次造成 _30%_ 伤害与 _30%_ 攻击特效。",
					true, false, 1, false, false ),
			new PetSkillDef( PokemonMode.SKILL_SHIELD_BASH, "盾击", PetElement.EARTH, 8, 7,
					"持盾时可用：防御 _3 回合_；回合外被攻击时结束防御并立刻反击一次土属性伤害，"
							+ "击退 _1 格_，撞墙则麻痹 _1 回合_。", true, false ),
			new PetSkillDef( PokemonMode.PASSIVE_SHIELD_TRANSFER, "护盾转移", PetElement.EARTH, 0, 0,
					"3 级解锁：自动将自身护盾转移给 _4 格内_ 没有护盾的友军（含玩家），冷却 _10 回合_。",
					false, false, 0, true, false ),
			new PetSkillDef( PokemonMode.SKILL_VIGOR, "强化体魄", PetElement.NORMAL, 8, 10,
					"获得 _30_ 点临时生命，每回合衰竭 _4_ 点；冷却从效果结束时开始。",
					true, true, 0, false, true ),
			new PetSkillDef( PokemonMode.SKILL_STRONG_BITE, "啃咬", PetElement.NORMAL, 5, 3,
					"下一次攻击 _必定命中_，额外造成 _1+等级×0.7_ 物理伤害；_50%_ 概率流血 _3 回合_。",
					false, true ),
			new PetSkillDef( PokemonMode.SKILL_MIND_DISRUPT, "心智扰乱", PetElement.POISON, 10, 12,
					"对 _3 格内_ 最近单位施加 _3 回合虚弱_ 与 _3 回合易伤_。",
					true, false, 3, false, false ),
			new PetSkillDef( PokemonMode.SKILL_WEAR_ARMOR, "穿戴护甲", PetElement.METAL, 15, 15,
					"临时穿上玩家装备的护甲 _5 回合_，享受其刻印、词条与装备效果；时间到或死亡后归还。",
					true, false ),
			new PetSkillDef( PokemonMode.SKILL_MUD_SPIT, "吐泥", PetElement.EARTH, 5, 15,
					"向 _2 格内_ 最近敌人吐泥，降低 _50% 移速_ 持续 _3 回合_；每 _10 级_ 额外 +10%，至多 80%。",
					true, false, 2, false, false ),
			new PetSkillDef( PokemonMode.SKILL_EARTH_STRIKE, "土元素之击", PetElement.EARTH, 7, 10,
					"_2 回合内_ 下一次攻击命中额外造成 _1+等级×0.12+最大防御×0.17 ~ 3+等级×0.2+最大防御×0.4_ 点土属性物理伤害。",
					true, true ),
			new PetSkillDef( PokemonMode.SKILL_GIANT_SLAM, "砸击", PetElement.EARTH, 8, 12,
					"标记自身周围 _2 格_ 内的 _1 格范围_，下回合跳至范围中心，对范围内敌人造成 _3+等级×0.2+攻击力×0.5 ~ 8+等级×0.45+攻击力_ 物理伤害。",
					true, false, 2, false, false ),
			new PetSkillDef( PokemonMode.SKILL_RAT_KING_RALLY, "为了鼠王！", PetElement.METAL, 5, 8,
					"获得 _50% 移速_，持续 _4 回合_。", true, true ),
			new PetSkillDef( PokemonMode.SKILL_RAT_REINFORCE, "支援我！", PetElement.METAL, 20, 40,
					"触发警报，持续 _45 回合_；每 _5 回合_ 从自身 _5 格外_ 召唤 1 个皇家老鼠守卫，最多 _3 波_。冷却从效果结束后开始。",
					true, true, 0, false, true ),
			new PetSkillDef( PokemonMode.SKILL_BONE_DUST, "骨粉", PetElement.NORMAL, 10, 7,
					"最大防御 _+3+等级×0.3_，持续 _3 回合_。", true, true ),
			new PetSkillDef( PokemonMode.SKILL_SEDUCTIVE, "性感露骨", PetElement.NORMAL, 12, 10,
					"魅惑最近的敌人 _3 回合_，使其改变索敌目标。", true, false, 3, false, false ),
			new PetSkillDef( PokemonMode.SKILL_CHAIN_PULL, "锁链", PetElement.METAL, 10, 15,
					"选择 _6 格_ 内的墙壁或敌人：选择墙壁则将自身拉过去，选择敌人则将其拉到面前并施加 _残废 4 回合_。",
					true, false, 6, false, false ),
			new PetSkillDef( PokemonMode.SKILL_CHAIN_LINK, "铁索连环", PetElement.METAL, 20, 50,
					"选择范围内最多 _3 个敌人_ 链接，持续 _4 回合_；其中一个敌人受到元素伤害时，伤害的 _30%+等级×0.4%_ 传导至其他敌人。",
					true, true, 4, false, true ),
			new PetSkillDef( PokemonMode.SKILL_GOLD_STRIKE, "附金打击", PetElement.METAL, 6, 10,
					"下次伤害额外造成 _1+攻击力×0.1 ~ 3+等级×0.1+攻击力×0.25_ 金属性物理伤害。",
					true, true )
	};

	public static PetSkillDef of( int id ){
		for (PetSkillDef def : ALL){
			if (def.id == id) return def;
		}
		return NONE;
	}

	/** 需要玩家在地图上指定目标格的技能。 */
	public static boolean needsManualTarget( int id ){
		return id == PokemonMode.SKILL_GIANT_SLAM
				|| id == PokemonMode.SKILL_CHAIN_PULL
				|| id == PokemonMode.SKILL_CHAIN_LINK;
	}

	public static int maxId(){
		int max = 0;
		for (PetSkillDef def : ALL) max = Math.max( max, def.id );
		return max;
	}

	public static String nameOf( int id ){
		return of( id ).cn;
	}

	/** 该类是否需要 3 级二选一分支。 */
	public static boolean needsVariant( String className ){
		String cn = className == null ? "" : className.toLowerCase();
		if (cn.equals( "giantslime" ) || cn.contains( "giantslimesprite" )) return false;
		if (isScoutGnoll( cn )) return true;
		if (cn.contains( "swarm" ) || cn.contains( "fly" )) return true;
		if (cn.contains( "frostslime" )) return true;
		if (cn.contains( "slime" ) && !cn.contains( "snow" )) return true;
		return false;
	}

	// ==================== 新怪物识别（类名/贴图类名均适用） ====================

	/** 豺狼巡查（原版 Gnoll，使用 GnollSprite）。 */
	public static boolean isScoutGnoll( String className ){
		if (className == null) return false;
		String s = className.toLowerCase();
		return s.equals( "gnoll" ) || s.contains( "gnollsprite" );
	}

	/** 豺狼重盾手（GnollShieldBearer）。 */
	public static boolean isShieldBearer( String className ){
		return className != null && className.toLowerCase().contains( "gnollshieldbearer" );
	}

	/** 雪原持盾哥布林（SnowShieldGoblin）。 */
	public static boolean isSnowShieldGoblin( String className ){
		return className != null && className.toLowerCase().contains( "snowshieldgoblin" );
	}

	/** 蝇群/苍蝇类（Swarm 本体及其分裂体、蝇群复制体）。 */
	public static boolean isSwarmSpecies( String className ){
		if (className == null) return false;
		String cn = className.toLowerCase();
		return cn.contains( "swarm" ) || cn.contains( "fly" );
	}

	/**
	 * 宠物实体盾牌配置：
	 * 原版使用 ShieldPool 的怪物变成宠物后仍保留「实体盾牌」——
	 * 近战命中先扣盾血且 HP 不掉，而不是像护盾 Buff 那样被任意伤害均匀吸收。
	 * @return 盾牌上限；0 = 该物种没有实体盾牌。
	 */
	public static int shieldMaxFor( String className ){
		String cn = className == null ? "" : className.toLowerCase();
		if (isSnowShieldGoblin( cn )) return SnowShieldGoblin.SHIELD_HP;
		if (cn.contains( "ratguard" )) return RatGuard.SHIELD_HP;
		if (cn.contains( "shieldskeleton" )) return ShieldSkeleton.SHIELD_HP;
		if (cn.contains( "shieldedguard" )) return ShieldedGuard.SHIELD_HP;
		if (cn.contains( "goblinelite" )) return GoblinElite.SHIELD_HP;
		if (cn.contains( "fullarmorshieldbrute" )) return FullArmorShieldBrute.SHIELD_HP;
		if (cn.contains( "evildwarfwarrior" )) return EvilDwarfWarrior.SHIELD_HP;
		return 0;
	}

	/** 近战被盾牌完全格挡的概率（与原版各持盾怪一致）。 */
	public static float shieldBlockChanceFor( String className ){
		String cn = className == null ? "" : className.toLowerCase();
		if (cn.contains( "ratguard" ) || cn.contains( "shieldskeleton" )
				|| cn.contains( "fullarmorshieldbrute" )){
			return 0.8f;
		}
		return 1f;
	}

	/** 远程弹道伤害由盾牌吸收的比例（与原版各持盾怪一致）。 */
	public static float shieldRangedReductionFor( String className ){
		String cn = className == null ? "" : className.toLowerCase();
		if (isSnowShieldGoblin( cn )) return 0.30f;
		if (cn.contains( "goblinelite" )) return 0.50f;
		return ShieldPool.RANGED_RATIO;
	}

	/** 白老鼠（Albino）。 */
	public static boolean isAlbino( String className ){
		return className != null && className.toLowerCase().contains( "albino" );
	}

	/** 寄居蟹（HermitCrab）。 */
	public static boolean isHermitCrab( String className ){
		return className != null && className.toLowerCase().contains( "hermitcrab" );
	}

	/** 本轮新增技能物种：捕获/读档时总是按物种表刷新技能。 */
	public static boolean hasSpeciesSkills( String className ){
		return isScoutGnoll( className ) || isShieldBearer( className )
				|| isSnowShieldGoblin( className ) || isAlbino( className )
				|| isHermitCrab( className ) || isPokemonRequestedSpecies( className );
	}

	private static boolean isPokemonRequestedSpecies( String className ){
		if (className == null) return false;
		String cn = className.toLowerCase();
		return cn.equals( "giantslime" ) || cn.contains( "giantslimesprite" )
				|| cn.contains( "royalratguard" ) || cn.equals( "royalratguardsprite" )
				|| cn.equals( "skeleton" ) || cn.equals( "skeletonsprite" )
				|| cn.equals( "guard" ) || cn.equals( "guardsprite" )
				|| cn.equals( "muscleguard" ) || cn.equals( "muscleguardsprite" );
	}

	public static int rollVariant(){
		return Random.Int( 2 );
	}

	/**
	 * 按怪物类名分配技能槽。宠物捕获与野怪携带共用，保证“捕获前后技能一致”。
	 * variant = 0/1（3 级分支），level 用于判断是否已解锁。
	 */
	public static int[] skillsFor( String className, int variant, int level ){
		String cn = className == null ? "" : className.toLowerCase();

		//本轮新增物种：技能不按等级解锁（除 3 级被动外），捕获前后一致
		if (isAlbino( cn )){
			return new int[]{ PokemonMode.SKILL_VIGOR, PokemonMode.SKILL_STRONG_BITE,
					PokemonMode.SKILL_MIND_DISRUPT };
		}
		if (isHermitCrab( cn )){
			return new int[]{ PokemonMode.SKILL_WEAR_ARMOR, PokemonMode.SKILL_MUD_SPIT,
					PokemonMode.SKILL_EARTH_STRIKE };
		}
		if (cn.contains( "royalratguard" )){
			return new int[]{ PokemonMode.SKILL_RAT_KING_RALLY, PokemonMode.SKILL_BITE,
					level >= 10 ? PokemonMode.SKILL_RAT_REINFORCE : PokemonMode.SKILL_NONE };
		}
		if (cn.equals( "giantslime" ) || cn.contains( "giantslimesprite" )){
			return new int[]{ PokemonMode.SKILL_HARDEN,
					level >= 5 ? PokemonMode.SKILL_GIANT_SLAM : PokemonMode.SKILL_NONE,
					PokemonMode.SKILL_NONE };
		}
		if (cn.equals( "skeleton" ) || cn.equals( "skeletonsprite" )){
			return new int[]{ PokemonMode.SKILL_BONE_DUST,
					level >= 5 ? PokemonMode.SKILL_SEDUCTIVE : PokemonMode.SKILL_NONE,
					PokemonMode.SKILL_NONE };
		}
		if (cn.equals( "guard" ) || cn.equals( "guardsprite" )
				|| cn.equals( "muscleguard" ) || cn.equals( "muscleguardsprite" )){
			return new int[]{ PokemonMode.SKILL_CHAIN_PULL, PokemonMode.SKILL_CHAIN_LINK,
					level >= 5 ? PokemonMode.SKILL_GOLD_STRIKE : PokemonMode.SKILL_NONE };
		}
		if (isShieldBearer( cn )){
			return new int[]{ PokemonMode.SKILL_SHIELD_REBUILD, PokemonMode.SKILL_SHIELD_BURN,
					PokemonMode.SKILL_NONE };
		}
		if (isSnowShieldGoblin( cn )){
			return new int[]{ PokemonMode.SKILL_FLURRY, PokemonMode.SKILL_SHIELD_BASH,
					PokemonMode.SKILL_NONE };
		}
		if (isScoutGnoll( cn )){
			//豺狼巡查：生成时随机获得其一
			return new int[]{ variant == 1 ? PokemonMode.SKILL_METAL_STRIKE : PokemonMode.SKILL_SWIFT_STEP,
					PokemonMode.SKILL_NONE, PokemonMode.SKILL_NONE };
		}

		if (cn.contains( "swarm" ) || cn.contains( "fly" )){
			if (level < 3) return new int[]{ PokemonMode.SKILL_NONE, PokemonMode.SKILL_NONE,
					PokemonMode.SKILL_NONE };
			return new int[]{ variant == 1 ? PokemonMode.SKILL_FLY_SPEED : PokemonMode.SKILL_DISTURB,
					PokemonMode.SKILL_NONE, PokemonMode.SKILL_NONE };
		}
		if (cn.contains( "frostslime" ) || (cn.contains( "frost" ) && cn.contains( "slime" ))){
			return new int[]{ PokemonMode.SKILL_FROST_FIELD, PokemonMode.SKILL_NONE,
					PokemonMode.SKILL_NONE };
		}
		if (cn.contains( "snowslime" ) || (cn.contains( "slime" ) && cn.contains( "snow" ))){
			return new int[]{ PokemonMode.SKILL_SNOW_HARDEN, PokemonMode.SKILL_NONE,
					PokemonMode.SKILL_NONE };
		}
		if (cn.contains( "slime" )){
			return new int[]{ PokemonMode.SKILL_SNOW_HARDEN,
					level >= 3 ? (variant == 1 ? PokemonMode.SKILL_SLIME_CHARGE : PokemonMode.SKILL_SLAM)
							: PokemonMode.SKILL_NONE,
					PokemonMode.SKILL_NONE };
		}
		if (cn.contains( "spear" )){
			return new int[]{ PokemonMode.SKILL_SPEAR_PIERCE, PokemonMode.SKILL_NONE,
					PokemonMode.SKILL_NONE };
		}
		if (cn.contains( "rat" ) || cn.contains( "mouse" )){
			return new int[]{ PokemonMode.SKILL_BITE, PokemonMode.SKILL_NONE,
					PokemonMode.SKILL_NONE };
		}
		if (cn.contains( "snake" )){
			return new int[]{ PokemonMode.SKILL_POISON_INJECT, PokemonMode.SKILL_NONE,
					PokemonMode.SKILL_NONE };
		}
		if (cn.contains( "crab" )){
			return new int[]{ PokemonMode.SKILL_DOUBLE_CLAW, PokemonMode.SKILL_SHELL_DEFENSE,
					PokemonMode.SKILL_NONE };
		}
		if (cn.contains( "cockroach" ) || cn.contains( "bat" )){
			return new int[]{ PokemonMode.SKILL_CHARGE, PokemonMode.SKILL_NONE,
					PokemonMode.SKILL_NONE };
		}
		if (cn.contains( "scorpion" ) || cn.contains( "spider" )){
			return new int[]{ PokemonMode.SKILL_VENOM, PokemonMode.SKILL_NONE,
					PokemonMode.SKILL_NONE };
		}
		if (cn.contains( "skeleton" )){
			return new int[]{ PokemonMode.SKILL_CHARGE, PokemonMode.SKILL_NONE,
					PokemonMode.SKILL_NONE };
		}
		return new int[]{ PokemonMode.SKILL_HARDEN, PokemonMode.SKILL_NONE,
				PokemonMode.SKILL_NONE };
	}

	/** 被动技能：苍蝇固定饮蜜分享；冰霜史莱姆 3 级按 variant 二选一。 */
	public static int passiveFor( String className, int variant, int level ){
		String cn = className == null ? "" : className.toLowerCase();
		if (isShieldBearer( cn )){
			return level >= 3 ? PokemonMode.PASSIVE_SHIELD_TRANSFER : PokemonMode.PASSIVE_NONE;
		}
		if (cn.contains( "swarm" ) || cn.contains( "fly" )) return PokemonMode.PASSIVE_HONEY_SHARE;
		if (cn.contains( "frostslime" ) || (cn.contains( "frost" ) && cn.contains( "slime" ))){
			if (level < 3) return PokemonMode.PASSIVE_NONE;
			return variant == 1 ? PokemonMode.PASSIVE_PERMAFROST : PokemonMode.PASSIVE_FROST_ARMOR;
		}
		return PokemonMode.PASSIVE_NONE;
	}
}
