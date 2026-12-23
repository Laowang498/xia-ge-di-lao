/*
 * 宝可梦模式（原型 P2）
 *
 * 玩家口径（2026-11-09 确认）：
 *  1. 原版地牢逻辑不动，只把战斗主体从英雄换成宠物；
 *  2. 英雄不能对怪物造成伤害；
 *  3. 只要还有存活宠物，怪物只索敌宠物；全部宠物死亡后才攻击玩家，此时玩家可以攻击；
 *  4. 玩家装备的武器/护甲属性投影到宠物身上。
 *
 * 本类负责：模式开关、队伍容器、捕获、放宠/换宠、宠物查询、伤害来源判定。
 */

package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TamedPartyMemory;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowGoblin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetElement;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetRace;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetTrait;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonNature;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Pokeball;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashSet;

public class PokemonMode {

	public static boolean active = false;

	/** 当前被点选的宠物（决定主动技能键是否显示）。 */
	public static TamedMob selectedPet = null;

	/** 独立存档槽（与主档 1~N、模式 96/97/98/99 均不冲突）。 */
	/** 旧档槽：保持 95 不变，旧存档继续可读。 */
	public static final int SAVE_SLOT = 95;
	/** 宝可梦模式 4 个存档槽（92–95，95 = 旧档兼容槽；96–99 已被其它模式占用）。 */
	public static final int[] SAVE_SLOTS = {92, 93, 94, 95};
	public static final int SAVE_SLOT_COUNT = SAVE_SLOTS.length;

	/** 是否为宝可梦模式的存档槽。 */
	public static boolean isSaveSlot( int slot ){
		for (int s : SAVE_SLOTS){
			if (s == slot) return true;
		}
		return false;
	}

	/** 本局宠物单次最高伤害（随存档持久化在 TamedPartyMemory 里）。 */
	public static void recordPetDamage( int damage ){
		if (damage <= 0) return;
		TamedPartyMemory mem = memory();
		if (mem != null && damage > mem.runPetMaxDamage){
			mem.runPetMaxDamage = damage;
		}
	}

	/** 本局宠物单次最高伤害。 */
	public static int runPetMaxDamage(){
		TamedPartyMemory mem = memory();
		return mem != null ? mem.runPetMaxDamage : 0;
	}

	/** 队伍上限（原型）。 */
	public static final int MAX_PARTY = 3;

	// ==================== 特征 ====================
	public static final int TRAIT_NONE    = 0;
	public static final int TRAIT_SWIFT   = 1;  //迅捷：速度 +25%
	public static final int TRAIT_TOUGH   = 2;  //厚皮：DR +2
	public static final int TRAIT_FRENZY  = 3;  //残暴：血量 <30% 伤害 +50%
	public static final int TRAIT_VAMPIRIC= 4;  //吸血：造成伤害的 20% 回血
	public static final int TRAIT_VENOM   = 5;  //毒牙：每次攻击额外 +2 伤害

	// ==================== 主动技能 ====================
	public static final int SKILL_NONE   = 0;
	public static final int SKILL_CHARGE = 1;  //冲撞：下一次攻击 +50% 伤害
	public static final int SKILL_VENOM  = 2;  //毒液：下一次攻击额外 +4 伤害
	public static final int SKILL_HARDEN = 3;  //硬化：2 回合内 DR +5
	public static final int SKILL_BITE          = 4;  //啃咬：必中 + 额外物理伤害 + 流血
	public static final int SKILL_POISON_INJECT = 5;  //毒液注射：附加毒素技能伤害 + 概率中毒
	public static final int SKILL_DOUBLE_CLAW   = 6;  //双钳打击：下一次攻击连打两次
	public static final int SKILL_SHELL_DEFENSE = 7;  //蟹壳防御：树肤
	public static final int SKILL_SNOW_HARDEN    = 8;  //雪原硬化：防御上限 + 水上护盾
	public static final int SKILL_SPEAR_PIERCE   = 9;  //投矛/穿刺：补矛或下一击穿透
	public static final int SKILL_DISTURB        = 10; //扰乱：1 格内敌人命中 -10%（可叠加）
	public static final int SKILL_FLY_SPEED      = 11; //加速飞行：短暂 200% 移速
	public static final int SKILL_SLAM           = 12; //跳砸：2 格内跳砸 + 击退
	public static final int SKILL_SLIME_CHARGE   = 13; //冲撞：6 格内路径冲撞
	public static final int SKILL_FROST_FIELD    = 14; //冰霜场：1 格领域 + 冻伤/冰冻
	public static final int SKILL_SWIFT_STEP     = 18; //迅捷步伐：3 回合 +100% 移速，下次命中回血
	public static final int SKILL_METAL_STRIKE   = 19; //重金打击：3 回合内下次命中附加金属性物理伤害
	public static final int SKILL_SHIELD_REBUILD = 20; //护盾重构：无护盾时刷新被动护盾
	public static final int SKILL_SHIELD_BURN    = 21; //燃盾打击：消耗护盾，3 回合内下次命中附加土属性伤害
	public static final int SKILL_FLURRY         = 22; //乱棍击打：攻击距离内快速攻击 3 次
	public static final int SKILL_SHIELD_BASH    = 23; //盾击：防御 3 回合，受击时反击并击退
	public static final int SKILL_VIGOR          = 25; //强化体魄：30 点临时生命，每回合衰竭 4 点
	public static final int SKILL_STRONG_BITE    = 26; //白鼠啃咬：必中 + 1+0.7L 伤害，50% 流血
	public static final int SKILL_MIND_DISRUPT   = 27; //心智扰乱：3 格内最近单位虚弱 + 易伤
	public static final int SKILL_WEAR_ARMOR     = 28; //穿戴护甲：借用玩家护甲 5 回合
	public static final int SKILL_MUD_SPIT       = 29; //吐泥：2 格内最近敌人减速
	public static final int SKILL_EARTH_STRIKE   = 30; //土元素之击：2 回合内下次命中附加土伤
	public static final int SKILL_GIANT_SLAM     = 31; //巨型史莱姆·砸击：标记 1 格范围，下回合跳砸
	public static final int SKILL_RAT_KING_RALLY = 32; //为了鼠王：移速 +50%，4 回合
	public static final int SKILL_RAT_REINFORCE  = 33; //支援我：45 回合内每 5 回合召唤皇家老鼠守卫
	public static final int SKILL_BONE_DUST      = 34; //骨粉：最大防御 +3+等级×0.3，3 回合
	public static final int SKILL_SEDUCTIVE      = 35; //性感露骨：魅惑最近敌人 3 回合
	public static final int SKILL_CHAIN_PULL     = 36; //锁链：拉墙/拉敌并施加残废
	public static final int SKILL_CHAIN_LINK     = 37; //铁索连环：链接 3 名敌人并传导伤害
	public static final int SKILL_GOLD_STRIKE    = 38; //附金打击：下一次攻击附加金属性伤害

	// ==================== 被动技能 ====================
	public static final int PASSIVE_NONE         = -1;
	public static final int PASSIVE_HONEY_SHARE  = 15; //饮蜜分享：玩家喝露水，宠物回同量血
	public static final int PASSIVE_FROST_ARMOR  = 16; //冰场强化：释放冰霜场时最大防御 +3
	public static final int PASSIVE_PERMAFROST   = 17; //永冻深冰：低血自冻 + 治疗
	public static final int PASSIVE_SHIELD_TRANSFER = 24; //护盾转移：3 级解锁，自动把护盾转给 4 格内友军

	// ==================== 宝可梦模式职业 ====================
	/** 宝可梦模式只允许战士 / 牧师 / 法师。 */
	public static final com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass[] CLASS_CHOICES = {
			com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.WARRIOR,
			com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.CLERIC,
			com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.MAGE };

	public static com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass[] classChoices(){
		return active
				? CLASS_CHOICES
				: com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.values();
	}

	public static void enter(){
		active = true;
		//进入模式默认按“续档/旧档”处理；真正的新局由选空存档槽或「新的冒险」显式置标记。
		com.shatteredpixel.shatteredpixeldungeon.levels.pokemon.PokemonLegacyFlag.prepareResume();
		com.shatteredpixel.shatteredpixeldungeon.items.PokemonWeaponPolicy.reset();
		selectedPet = null;
		//宝可梦模式在手机端强制横屏；桌面/iOS 平台实现为空操作。
		if (!landscapeForced && com.watabou.noosa.Game.platform != null){
			com.watabou.noosa.Game.platform.forceLandscape( true );
			landscapeForced = true;
		}
	}

	public static void exit(){
		active = false;
		selectedPet = null;
		//离开模式时恢复玩家原来的屏幕方向设置。
		if (landscapeForced && com.watabou.noosa.Game.platform != null){
			com.watabou.noosa.Game.platform.forceLandscape( false );
		}
		landscapeForced = false;
	}

	/** 本模式是否调用过平台强制横屏（避免重复设置系统方向）。 */
	private static boolean landscapeForced = false;

	// ==================== 队伍数据 ====================

	/** 一只宠物的持久化数据（队伍容器的元素）。 */
	public static class PetData {
		/** 宠物唯一 ID：队伍数据与场上 TamedMob 的绑定依据（同名宠物不再串数据）。 */
		public int uid = 0;
		public String name = "驯服的怪物";
		public String spriteClass = "";
		public int hpMax = 10;
		public int hp = 10;
		/**
		 * 是否阵亡 / 球内恢复中。
		 * hp 只存「不含玩家生命加成」的基础值，低等级宠物当前 HP 可能全部由加成构成、
		 * 基础值被写成 0；必须用本标记区分「真的阵亡」与「存活但基础血为 0」。
		 */
		public boolean down = false;
		public int dmgMin = 1;
		public int dmgMax = 4;
		public int acc = 8;
		public int eva = 2;
		public int drMin = 0;
		public int drMax = 0;
		public float delay = 1f;
		public int trait = TRAIT_NONE;
		/** 技能槽 1（旧字段名 skill，保持旧存档兼容）。 */
		public int skill = SKILL_NONE;
		/** 技能槽 2（本轮新增；无第二技能时为 SKILL_NONE）。 */
		public int skill2 = SKILL_NONE;
		/** 收进球里时的技能剩余冷却（回合）。 */
		public int skillCd = 0;
		public int skillCd2 = 0;

		/** 技能槽 2（本轮新增；无第三技能时为 SKILL_NONE）。 */
		public int skill3 = SKILL_NONE;
		public int skillCd3 = 0;

		// ==================== 族群 / 属性 / 特性 / 等级 / 蓝量 ====================
		public int race = PetRace.NONE.ordinal();
		public int element = PetElement.NORMAL.ordinal();
		/** 特性 1/2（PetTrait ordinal），-1 = 无。 */
		public int trait1 = -1;
		public int trait2 = -1;
		public int level = 1;
		public int exp = 0;
		public int mana = 10;
		/** 放出该宠物的精灵球 UID（0=无，死亡时优先回这颗球）。 */
		public int sourceBallUid = 0;
		/** 大力士最大生命加成是否已生效（保证恒定加成只结算一次，不随每次放宠重复叠加）。 */
		public boolean hpTraitApplied = false;
		/** 性格 ordinal（PokemonNature），-1 = 旧档未生成。 */
		public int nature = -1;
		/** 3 级二选一分支（0/1），-1 = 该物种无分支。 */
		public int variant = -1;
		/** 被动技能 ID（PASSIVE_*），-1 = 无。 */
		public int passive = PASSIVE_NONE;
		/** 永冻深冰剩余冷却（回合）。 */
		public int permafrostCd = 0;
		/** 护盾转移剩余冷却（3 级被动，回合）。 */
		public int shieldTransferCd = 0;
		/** 钢铁意志·宠物版触发冷却（回合）。 */
		public int ironWillCd = 0;
		/** 雪原持盾哥布林的本体盾是否已发放过（碎盾后不再补发）。 */
		public boolean speciesShieldGiven = false;
		/** 豺狼重盾手：本次交战是否已发放过被动护盾（换宠/读档不重复发盾，脱战后清零）。 */
		public boolean shieldPassiveDone = false;
		/** 实体盾牌当前耐久；-1 = 尚未初始化（首次出战按物种满盾）。 */
		public int shieldHp = -1;
		/** 实体盾牌是否已碎裂（碎裂后格挡永久失效，死亡回球才恢复）。 */
		public boolean shieldBroken = false;
		/** 线性成长的基础生命（不含等级/大力士加成）。 */
		public int baseHp = 0;
		/** 球内恢复计时（每只宠物独立；暴躁 +20 回合）。 */
		public int ballHealDepth = 0;
		/** 球内蓝量恢复计时（每只宠物独立）。 */
		public int ballManaTick = 0;
		/** Paused buff snapshots and action resources, shared by party and home ball. */
		public Bundle combatState = new Bundle();
		public Bundle equipmentState = new Bundle();
		public int readySkill = SKILL_NONE;
		public int manaTick = 0;
		public int intimidateCd = 0;
		public boolean holdFire = false;
		public boolean leaveOneHp = false;

		public boolean hasTrait( PetTrait t ){
			return trait1 == t.ordinal() || trait2 == t.ordinal();
		}

		public int effectiveHpMax(){
			return Math.max( 1, hpMax + PokemonMode.petHpBonus() );
		}

		public int effectiveHp(){
			//旧档缺 down 字段时可能把「基础 hp=0 的存活队员」推断成阵亡：队伍成员先纠正。
			if (down && PokemonMode.isPartyMember( this )) down = false;
			//阵亡/球内恢复中才显示 0；存活但基础 hp 为 0 时，玩家加成生命仍然有效。
			if (down) return 0;
			return Math.min( effectiveHpMax(), hp + PokemonMode.petHpBonus() );
		}

		/** 保证有唯一 ID（旧档/新建宠物首次需要时补一个）。 */
		public int ensureUid(){
			if (uid == 0){
				uid = Random.Int( 1, Integer.MAX_VALUE );
			}
			return uid;
		}

		/** 技能槽：0/1/2。 */
		public int skillAt( int slot ){
			if (slot == 0) return skill;
			if (slot == 1) return skill2;
			if (slot == 2) return skill3;
			return SKILL_NONE;
		}

		public int skillCdAt( int slot ){
			if (slot == 0) return skillCd;
			if (slot == 1) return skillCd2;
			if (slot == 2) return skillCd3;
			return 0;
		}

		public void setSkillCd( int slot, int cd ){
			if (slot == 0) skillCd = Math.max( 0, cd );
			else if (slot == 1) skillCd2 = Math.max( 0, cd );
			else if (slot == 2) skillCd3 = Math.max( 0, cd );
		}

		public boolean hasSkill( int slot ){
			return skillAt( slot ) != SKILL_NONE;
		}

		/**
		 * 大力士：最大生命恒定 +15%（至少 +8）。
		 * 捕获时结算一次；老存档宠物首次出战时补一次，hpTraitApplied 防止重复叠加。
		 */
		public void applyTraitHpBonus(){
			if (hpTraitApplied) return;
			hpTraitApplied = true;
			if (!hasTrait( PetTrait.STRONG )) return;
			int bonus = Math.max( 8, Math.round( hpMax * 0.15f ) );
			hpMax += bonus;
			hp = Math.min( hpMax, hp + bonus );
		}

		public int manaMax(){
			return 20 + (hasTrait( PetTrait.MAGE ) ? 10 : 0);
		}

		/** 升到下一级所需经验；满级返回 0。 */
		public int expToNext(){
			return com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonLevel
					.expToNext( level );
		}

		public static PetData fromMob( Mob origin ){
			PetData d = new PetData();
			if (origin == null) return d;

			//野怪若尚未生成宝可梦档案，这里补一次（属性/特性在生成时确定，捕获沿用）
			origin.ensurePokeProfile();

			d.name = origin.name();
			d.hpMax = Math.max( 1, origin.HT );
			d.hp = Math.max( 1, origin.HP );
			//临时生命（强化体魄）不计入捕获后的基础生命
			int tempHp = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TempHpBuff
					.bonus( origin );
			if (tempHp > 0){
				d.hpMax = Math.max( 1, d.hpMax - tempHp );
				d.hp = Math.max( 0, Math.min( d.hp, d.hpMax ) );
			}
			if (origin.spriteClass != null){
				d.spriteClass = origin.spriteClass.getName();
			}

			assignTraitAndSkill( d, origin );

			//族群 / 属性 / 特性 / 等级 / 蓝量：直接沿用野怪身上的档案
			PetRace race = PetRace.of( origin );
			d.race = race.ordinal();
			d.element = origin.pokeElement >= 0
					? origin.pokeElement : PetElement.NORMAL.ordinal();
			//豺狼巡查：必定金属性（捕获后同样保持）
			if (origin.getClass().getSimpleName().equalsIgnoreCase( "Gnoll" )){
				d.element = PetElement.METAL.ordinal();
			}
			d.trait1 = origin.pokeTrait1;
			d.trait2 = origin.pokeTrait2;
			d.nature = origin.pokeNature;
			d.variant = origin.pokeVariant;
			d.passive = origin.pokePassive;
			d.level = Math.max( 1, origin.pokeLevel );
			d.baseHp = origin.pokeBaseHt > 0 ? origin.pokeBaseHt : Math.max( 1, origin.HT );
			d.exp = 0;
			d.mana = 10;
			d.ensureUid();
			//野怪的 HT 已经包含大力士 +15%，捕获时不再叠加一次
			d.hpTraitApplied = d.hasTrait( PetTrait.STRONG );
			d.applyTraitHpBonus();

			//实体盾牌：捕获时沿用野怪当前盾血与碎裂状态（削盾后捕获不会凭空满盾）
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetGrowth.initialize(d, origin);
			if (origin.shieldPool() != null){
				d.shieldHp = origin.shieldPool().hp();
				d.shieldBroken = origin.shieldPool().broken();
			}

			return d;
		}

		private static void assignTraitAndSkill( PetData d, Mob origin ){
			String cn = origin.getClass().getSimpleName().toLowerCase();

			//旧“特征”：仅用于详情页文字描述，保留原映射
			if (cn.contains( "rat" ) || cn.contains( "cockroach" ) || cn.contains( "bat" )){
				d.trait = TRAIT_SWIFT;
			} else if (cn.contains( "snake" ) || cn.contains( "scorpion" ) || cn.contains( "spider" )){
				d.trait = TRAIT_VENOM;
			} else if (cn.contains( "zombie" ) || cn.contains( "golem" ) || cn.contains( "guard" ) || cn.contains( "crab" )){
				d.trait = TRAIT_TOUGH;
			} else if (cn.contains( "skeleton" )){
				d.trait = TRAIT_FRENZY;
			} else if (cn.contains( "slime" ) || cn.contains( "goo" )){
				d.trait = TRAIT_TOUGH;
			} else {
				d.trait = TRAIT_NONE;
			}

			//技能槽：优先沿用野怪身上的技能，保证捕获前后完全一致
			int variant = origin != null ? origin.pokeVariant : -1;
			int level = origin != null ? Math.max( 1, origin.pokeLevel ) : 1;
			int[] skills = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef
					.skillsFor( cn, variant, level );
			d.skill = (origin != null && origin.pokeSkill1 != SKILL_NONE) ? origin.pokeSkill1 : skills[0];
			d.skill2 = (origin != null && origin.pokeSkill2 != SKILL_NONE) ? origin.pokeSkill2 : skills[1];
			d.skill3 = (origin != null && origin.pokeSkill3 != SKILL_NONE) ? origin.pokeSkill3 : skills[2];
		}

		public void store( Bundle bundle, int index ){
			String p = "p" + index + "_";
			bundle.put(p + "combat_state", combatState);
			bundle.put(p + "equipment_state", equipmentState);
			bundle.put(p + "ready_skill", readySkill);
			bundle.put(p + "mana_tick", manaTick);
			bundle.put(p + "intimidate_cd", intimidateCd);
			bundle.put(p + "hold_fire", holdFire);
			bundle.put(p + "leave_one_hp", leaveOneHp);
			bundle.put( p + "uid", ensureUid() );
			bundle.put( p + "name", name );
			bundle.put( p + "sprite", spriteClass );
			bundle.put( p + "hp_max", hpMax );
			bundle.put( p + "hp", hp );
			bundle.put( p + "down", down );
			bundle.put( p + "dmg_min", dmgMin );
			bundle.put( p + "dmg_max", dmgMax );
			bundle.put( p + "acc", acc );
			bundle.put( p + "eva", eva );
			bundle.put( p + "dr_min", drMin );
			bundle.put( p + "dr_max", drMax );
			bundle.put( p + "delay", delay );
			bundle.put( p + "trait", trait );
			bundle.put( p + "skill", skill );
			bundle.put( p + "skill_cd", skillCd );
			bundle.put( p + "skill2", skill2 );
			bundle.put( p + "skill_cd2", skillCd2 );
			bundle.put( p + "skill3", skill3 );
			bundle.put( p + "skill_cd3", skillCd3 );
			bundle.put( p + "race", race );
			bundle.put( p + "element", element );
			bundle.put( p + "trait1", trait1 );
			bundle.put( p + "trait2", trait2 );
			bundle.put( p + "nature", nature );
			bundle.put( p + "variant", variant );
			bundle.put( p + "passive", passive );
			bundle.put( p + "permafrost_cd", permafrostCd );
			bundle.put( p + "shield_transfer_cd", shieldTransferCd );
			bundle.put( p + "iron_will_cd", ironWillCd );
			bundle.put( p + "species_shield_given", speciesShieldGiven );
			bundle.put( p + "shield_passive_done", shieldPassiveDone );
			bundle.put( p + "shield_hp", shieldHp );
			bundle.put( p + "shield_broken", shieldBroken );
			bundle.put( p + "base_hp", baseHp );
			bundle.put( p + "ball_heal_depth", ballHealDepth );
			bundle.put( p + "ball_mana_tick", ballManaTick );
			bundle.put( p + "level", level );
			bundle.put( p + "exp", exp );
			bundle.put( p + "mana", mana );
			bundle.put( p + "source_ball_uid", sourceBallUid );
			bundle.put( p + "hp_trait_applied", hpTraitApplied );
		}

		public void restore( Bundle bundle, int index ){
			String p = "p" + index + "_";
			combatState = bundle.getBundle(p + "combat_state");
			equipmentState = bundle.getBundle(p + "equipment_state");
			readySkill = bundle.getInt(p + "ready_skill");
			manaTick = bundle.getInt(p + "mana_tick");
			intimidateCd = bundle.getInt(p + "intimidate_cd");
			holdFire = bundle.getBoolean(p + "hold_fire");
			leaveOneHp = bundle.getBoolean(p + "leave_one_hp");
			uid = bundle.contains( p + "uid" ) ? bundle.getInt( p + "uid" ) : 0;
			name = bundle.getString( p + "name" );
			spriteClass = bundle.getString( p + "sprite" );
			hpMax = bundle.getInt( p + "hp_max" );
			hp = bundle.getInt( p + "hp" );
			//旧档没有 down 字段：沿用旧语义（hp<=0 = 阵亡/恢复中）；队伍成员由 isAliveData 纠正。
			down = bundle.contains( p + "down" ) ? bundle.getBoolean( p + "down" ) : hp <= 0;
			dmgMin = bundle.getInt( p + "dmg_min" );
			dmgMax = bundle.getInt( p + "dmg_max" );
			acc = bundle.getInt( p + "acc" );
			eva = bundle.getInt( p + "eva" );
			drMin = bundle.getInt( p + "dr_min" );
			drMax = bundle.getInt( p + "dr_max" );
			delay = bundle.getFloat( p + "delay" );
			trait = bundle.getInt( p + "trait" );
			skill = bundle.getInt( p + "skill" );
			skillCd = bundle.contains( p + "skill_cd" ) ? bundle.getInt( p + "skill_cd" ) : 0;
			skill2 = bundle.contains( p + "skill2" ) ? bundle.getInt( p + "skill2" ) : SKILL_NONE;
			skillCd2 = bundle.contains( p + "skill_cd2" ) ? bundle.getInt( p + "skill_cd2" ) : 0;
			skill3 = bundle.contains( p + "skill3" ) ? bundle.getInt( p + "skill3" ) : SKILL_NONE;
			skillCd3 = bundle.contains( p + "skill_cd3" ) ? bundle.getInt( p + "skill_cd3" ) : 0;
			race = bundle.contains( p + "race" ) ? bundle.getInt( p + "race" ) : PetRace.NONE.ordinal();
			element = bundle.contains( p + "element" ) ? bundle.getInt( p + "element" ) : PetElement.NORMAL.ordinal();
			trait1 = bundle.contains( p + "trait1" ) ? bundle.getInt( p + "trait1" ) : -1;
			trait2 = bundle.contains( p + "trait2" ) ? bundle.getInt( p + "trait2" ) : -1;
			level = bundle.contains( p + "level" ) ? bundle.getInt( p + "level" ) : 1;
			exp = bundle.contains( p + "exp" ) ? bundle.getInt( p + "exp" ) : 0;
			mana = bundle.contains( p + "mana" ) ? bundle.getInt( p + "mana" ) : 10;
			sourceBallUid = bundle.contains( p + "source_ball_uid" ) ? bundle.getInt( p + "source_ball_uid" ) : 0;
			hpTraitApplied = bundle.contains( p + "hp_trait_applied" ) && bundle.getBoolean( p + "hp_trait_applied" );
			nature = bundle.contains( p + "nature" ) ? bundle.getInt( p + "nature" ) : -1;
			variant = bundle.contains( p + "variant" ) ? bundle.getInt( p + "variant" ) : -1;
			passive = bundle.contains( p + "passive" ) ? bundle.getInt( p + "passive" ) : PASSIVE_NONE;
			permafrostCd = bundle.contains( p + "permafrost_cd" ) ? bundle.getInt( p + "permafrost_cd" ) : 0;
			shieldTransferCd = bundle.contains( p + "shield_transfer_cd" ) ? bundle.getInt( p + "shield_transfer_cd" ) : 0;
			ironWillCd = bundle.contains( p + "iron_will_cd" ) ? bundle.getInt( p + "iron_will_cd" ) : 0;
			speciesShieldGiven = bundle.contains( p + "species_shield_given" )
					&& bundle.getBoolean( p + "species_shield_given" );
			shieldPassiveDone = bundle.contains( p + "shield_passive_done" )
					&& bundle.getBoolean( p + "shield_passive_done" );
			shieldHp = bundle.contains( p + "shield_hp" ) ? bundle.getInt( p + "shield_hp" ) : -1;
			shieldBroken = bundle.contains( p + "shield_broken" )
					&& bundle.getBoolean( p + "shield_broken" );
			baseHp = bundle.contains( p + "base_hp" ) ? bundle.getInt( p + "base_hp" ) : 0;
			ballHealDepth = bundle.contains( p + "ball_heal_depth" ) ? bundle.getInt( p + "ball_heal_depth" ) : 0;
			ballManaTick = bundle.contains( p + "ball_mana_tick" ) ? bundle.getInt( p + "ball_mana_tick" ) : 0;
		}
	}

	/** 取得（必要时创建）队伍容器。 */
	public static TamedPartyMemory memory(){
		if (Dungeon.hero == null) return null;
		TamedPartyMemory mem = Dungeon.hero.buff( TamedPartyMemory.class );
		if (mem == null){
			mem = Buff.affect( Dungeon.hero, TamedPartyMemory.class );
			//新建队伍容器：把本局新局标记写入容器并标记已记录（旧档 restore 路径不会走到这里）。
			mem.openMapRun = com.shatteredpixel.shatteredpixeldungeon.levels.pokemon.PokemonLegacyFlag.pendingNewRun();
			mem.openMapRecorded = true;
		}
		return mem;
	}

	public static ArrayList<PetData> party(){
		TamedPartyMemory mem = memory();
		return mem == null ? new ArrayList<PetData>() : mem.party;
	}

	/** 是否在队伍里（按对象或 uid）。队伍成员按不变量恒为存活，死亡时会立即移除。 */
	public static boolean isPartyMember( PetData d ){
		if (d == null || Dungeon.hero == null) return false;
		TamedPartyMemory mem = Dungeon.hero.buff( TamedPartyMemory.class );
		if (mem == null) return false;
		for (PetData p : mem.party){
			if (p == d || (d.uid != 0 && p.uid == d.uid)) return true;
		}
		return false;
	}

	/**
	 * 存活判定：以显式 down 标记为准。
	 * 队伍成员按不变量恒为存活（旧档缺字段时 down 可能被推断为 true，这里直接纠正）。
	 */
	public static boolean isAliveData( PetData d ){
		if (d == null) return false;
		if (isPartyMember( d )){
			d.down = false;
			return true;
		}
		return !d.down;
	}

	/**
	 * 把场上宠物与队伍数据绑定。
	 * 读档时 TamedMob 可能先于英雄 Buff 恢复，构造期拿不到队伍数据；
	 * 这里按 uid → active 槽位 → 名字 的顺序懒绑定，避免同名宠物串数据。
	 */
	public static PetData bindData( TamedMob pet ){
		if (pet == null) return null;
		TamedPartyMemory mem = memory();
		if (mem == null) return pet.data;

		//已经绑在队伍里且 uid 一致：直接复用
		if (pet.data != null){
			if (pet.petUid != 0 && pet.data.uid == pet.petUid) return pet.data;
			if (mem.party.contains( pet.data )) return pet.data;
		}

		if (pet.petUid != 0){
			for (PetData d : mem.party){
				if (d.uid == pet.petUid){
					pet.data = d;
					return d;
				}
			}
		}

		//旧档没有 uid：优先认 active 槽位，再退回同名匹配
		if (mem.active >= 0 && mem.active < mem.party.size()){
			PetData d = mem.party.get( mem.active );
			if (d != null && d.name != null && d.name.equals( pet.petName )){
				pet.petUid = d.ensureUid();
				pet.data = d;
				return d;
			}
		}
		for (PetData d : mem.party){
			if (d.name != null && d.name.equals( pet.petName )){
				pet.petUid = d.ensureUid();
				pet.data = d;
				return d;
			}
		}

		//队伍里确实没有：保留原引用（调用方据此把数据收进球）
		return pet.data;
	}

	/** 从队伍移除一只宠物（按对象或 uid），并修正 active 下标。 */
	private static void removeFromParty( TamedPartyMemory mem, PetData d ){
		if (mem == null || d == null) return;

		//同一 uid 的重复数据一并移除，防止旧档复制宠残留后再次被放出/回球
		boolean removed = false;
		for (int i = mem.party.size() - 1; i >= 0; i--){
			PetData p = mem.party.get(i);
			if (p == d || (d.uid != 0 && p.uid == d.uid)){
				mem.party.remove( i );
				if (mem.active == i) mem.active = -1;
				else if (mem.active > i) mem.active--;
				removed = true;
			}
		}
		if (!removed) return;

		if (mem.active >= mem.party.size()) mem.active = -1;
	}

	/** 当前出战数据：优先 active 索引，失效则取第一只存活的。 */
	public static PetData activeData(){
		TamedPartyMemory mem = memory();
		if (mem == null || mem.party.isEmpty()) return null;

		if (mem.active >= 0 && mem.active < mem.party.size()){
			PetData d = mem.party.get( mem.active );
			if (isAliveData( d )) return d;
		}
		for (PetData d : mem.party){
			if (isAliveData( d )) return d;
		}
		return null;
	}

	/** 玩家是否已主动收回宠物（为 true 时进层/读档不会自动放出）。 */
	public static boolean isStowed(){
		TamedPartyMemory mem = memory();
		return mem != null && mem.stowed;
	}

	// ==================== 宠物查询 ====================

	public static TamedMob activePet(){
		if (Dungeon.level == null) return null;
		TamedPartyMemory mem = memory();
		PetData activeD = (mem != null && mem.active >= 0 && mem.active < mem.party.size())
				? mem.party.get( mem.active ) : null;

		TamedMob fallback = null;
		for (Mob m : Dungeon.level.mobs){
			if (!(m instanceof TamedMob) || !m.isAlive()) continue;
			TamedMob pet = (TamedMob)m;
			if (pet.data == null) bindData( pet );

			//优先返回与 active 槽位数据一致的实体，避免“旧的待退场宠物”抢先被当成出战宠物
			if (activeD != null && pet.data != null
					&& (pet.data == activeD
						|| (activeD.uid != 0 && pet.data.uid == activeD.uid))){
				return pet;
			}
			if (fallback == null) fallback = pet;
		}
		return fallback;
	}

	/** 技能键绑定的宠物：始终取场上出战宠物（无需先点选；点选只用于移动/指定目标）。 */
	public static TamedMob skillPet(){
		return activePet();
	}

	public static boolean hasLivingPet(){
		return activePet() != null;
	}

	/** 自己的宠物额外生命：玩家最大生命值的 50%。 */
	public static int petHpBonus(){
		return active && Dungeon.hero != null ? Math.max( 0, Math.round( Dungeon.hero.HT * 0.5f ) ) : 0;
	}

	public static boolean blocksHeroAttack(){
		return active && hasLivingPet();
	}

	public static boolean isPetSource( Object src ){
		return src instanceof Char && ((Char)src).alignment == Char.Alignment.ALLY;
	}

	/**
	 * 宝可梦模式·药水庇护：玩家投出的负面药水（毒雾/腐蚀/麻痹/冰雾/火焰/闪电等）
	 * 不对自己的出战宠物生效。只在「药水来源」的 Blob / 直接结算处调用，
	 * 环境伤害与野怪技能仍然照常结算，避免宠物变成完全无敌。
	 */
	public static boolean potionWard( Char ch ){
		return active && ch instanceof TamedMob;
	}

	/** 玩家饮用露水：带「饮蜜分享」被动的宠物恢复相同生命。 */
	public static void onHeroDewHeal( int heal ){
		if (!active || heal <= 0 || Dungeon.level == null) return;
		for (Mob m : Dungeon.level.mobs){
			if (!(m instanceof TamedMob) || !m.isAlive()) continue;
			TamedMob pet = (TamedMob)m;
			if (pet.pokePassive != PASSIVE_HONEY_SHARE) continue;
			int before = pet.HP;
			pet.HP = Math.min( pet.HT, pet.HP + heal );
			if (pet.HP > before){
				pet.showPetTag( "+" + (pet.HP - before) );
				pet.syncSkillCooldowns();
			}
		}
	}

	// ==================== 捕获 / 放宠 / 换宠 ====================

	/** 宠物驱散黑雾的半径：与英雄视野一致（至少 2 格）。 */
	public static int petRevealRadius(){
		return Dungeon.hero != null ? Math.max( 2, Dungeon.hero.viewDistance ) : 8;
	}

	/** 宠物驱散周围黑雾：与玩家一致的 FOV → visited → updateFog 链路。 */
	public static void revealAround( TamedMob pet, int radius ){
		if (Dungeon.level == null || pet == null || pet.pos < 0) return;

		int old = pet.viewDistance;
		pet.viewDistance = radius;
		boolean[] fov = new boolean[Dungeon.level.length()];
		Dungeon.level.updateFieldOfView( pet, fov );
		pet.viewDistance = old;

		for (int i = 0; i < fov.length; i++){
			if (fov[i]) Dungeon.level.visited[i] = true;
		}
		GameScene.updateFog( pet.pos, radius );
	}

	/**
	 * 图鉴用：该类怪物在宝可梦模式下是否可捕获。
	 * 判定条件与 tryCapture 保持一致（ENEMY / 非场景物 / 非 BOSS / 有族群）。
	 */
	public static boolean isCapturableClass( Class<?> cls ){
		if (cls == null || !Mob.class.isAssignableFrom( cls )) return false;

		Mob m;
		try {
			m = (Mob) com.watabou.utils.Reflection.newInstance( cls );
		} catch (Exception e){
			return false;
		}
		if (m == null || m.alignment != Char.Alignment.ENEMY) return false;

		if (m.properties().contains( Char.Property.OBJECT )
				|| m.properties().contains( Char.Property.STATIC )
				|| m.properties().contains( Char.Property.IMMOVABLE )
				|| m.properties().contains( Char.Property.UNSELECTABLE )){
			return false;
		}

		String cn = cls.getSimpleName().toLowerCase( java.util.Locale.ROOT );
		if (cn.contains( "muscleguard" ) || cn.contains( "woodenplank" )
				|| cn.contains( "iceblock" ) || cn.contains( "giantice" )
				|| cn.contains( "dirtmound" )){
			return false;
		}

		if (m.properties().contains( Char.Property.BOSS )) return false;

		PetRace race = PetRace.of( m );
		return race != PetRace.NONE && race != PetRace.BOSS;
	}

	/** 捕获判定：p = 0.10 + 0.55 × (1 - HP/HT) + 球加成，上限 0.95、下限 0.05。 */
	public static PetData tryCapture( Mob target, float captureBonus ){
		String blocked = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetCapture.blockReason(target);
		if (blocked != null){ GLog.w(blocked); return null; }
		if (Dungeon.level == null || target == null || !target.isAlive()) return null;
		if (target.alignment != Char.Alignment.ENEMY) return null;

		//场景物/装饰/不可影响对象不进入宠物体系
		if (target.properties().contains( Char.Property.OBJECT )
				|| target.properties().contains( Char.Property.STATIC )
				|| target.properties().contains( Char.Property.IMMOVABLE )
				|| target.properties().contains( Char.Property.UNSELECTABLE )){
			GLog.w( "这不是可以收服的生物。" );
			return null;
		}

		//按类名兜底：堵门肌肉男、木桩、冰墙/冰块、土堆属于场景
		String cn = target.getClass().getSimpleName().toLowerCase( java.util.Locale.ROOT );
		if (cn.contains( "muscleguard" ) || cn.contains( "woodenplank" )
				|| cn.contains( "iceblock" ) || cn.contains( "giantice" )
				|| cn.contains( "dirtmound" )){
			GLog.w( "这不是可以收服的生物。" );
			return null;
		}

		if (target.properties().contains( Char.Property.BOSS )){
			GLog.w( "这股气息太强了，驯兽球无法收服它。" );
			return null;
		}

		TamedPartyMemory mem = memory();
		if (mem == null) return null;

		int maxHp = Math.max( 1, target.HT );
		float p = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetCapture.chance(target, captureBonus);
		p = Math.max( 0.05f, Math.min( 0.95f, p ) );
		DebugLog.anchor( "pokemon_capture", "target=" + target.getClass().getSimpleName()
				+ " hp=" + target.HP + "/" + maxHp + " rate=" + Math.round( p * 100 ) + "%" );

		if (Random.Float() > p){
			DebugLog.anchor( "pokemon_capture_escape", "target=" + target.getClass().getSimpleName() );
			GLog.w( "驯兽球晃动了几下……怪物挣脱了！（捕获率 " + Math.round( p * 100 ) + "%）" );
			return null;
		}

		//捕获前归还借来的玩家护甲 / 移除临时生命，避免把临时数值带进宠物面板
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BorrowedArmorBuff borrowed =
				target.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BorrowedArmorBuff.class );
		if (borrowed != null) borrowed.detach();
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TempHpBuff tempHp =
				target.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TempHpBuff.class );
		if (tempHp != null) tempHp.detach();

		PetData data = PetData.fromMob( target );
		int cell = target.pos;
		DebugLog.anchor( "pokemon_capture_success", "pet=" + data.name + " uid=" + data.ensureUid() );

		//静默移除野怪：不走 Mob.die()，避免主线掉落/经验/任务/成就结算
		Dungeon.level.mobs.remove( target );
		Actor.remove( target );
		if (target.sprite != null){
			target.sprite.killAndErase();
		}

		if (mem.party.size() < MAX_PARTY){
			boolean deployed = activePet() != null;
			mem.party.add( data );
			if (!deployed){
				if (deploy( data, cell )){
					GLog.p( "收服并放出：" + data.name + "（队伍 " + mem.party.size() + "/" + MAX_PARTY + "）" );
				} else {
					GLog.p( "收服 " + data.name + "，已加入队伍（" + mem.party.size() + "/" + MAX_PARTY + "）；附近没有空地，暂未出战。" );
				}
			} else {
				GLog.p( "收服 " + data.name + "，已加入队伍（" + mem.party.size() + "/" + MAX_PARTY + "）。在队伍面板点「出战」可换宠。" );
			}
		} else {
			//队伍已满：不再挤掉任何队伍宠物，新宠物留在精灵球里（球内列表可见）
			GLog.p( "收服 " + data.name + "。队伍已满，它暂时留在精灵球里。" );
		}
		return data;
	}

	/** 在指定格放出宠物（先撤下当前宠物）。找不到合法落点时返回 false，不撤下旧宠物。 */
	public static boolean deploy( PetData d, int cell ){
		//只有还存活的宠物才能出战（队伍成员即使基础 hp=0 也视为存活，见 isAliveData）
		if (d == null || !isAliveData( d )) return false;
		d.ensureUid();
		DebugLog.anchor( "pokemon_deploy", "pet=" + d.name + " uid=" + d.uid + " hp=" + d.hp + " cell=" + cell );

		//先找落点再撤下旧宠物：找不到空地时旧宠物不能白白消失
		int place = freeCellNear( cell );
		if (place < 0){
			DebugLog.anchor( "pokemon_deploy_fail", "no_free_cell pet=" + d.name + " cell=" + cell );
			GLog.w( "附近没有可以落脚的空地，宠物暂时留在队伍里。" );
			return false;
		}

		TamedMob old = activePet();
		Bundle transfer = com.shatteredpixel.shatteredpixeldungeon.items.pokemon.PokemonEquipment.beforeSwitch(old);
		if (old != null){
			old.dismiss();
		}
		if (selectedPet != null && !selectedPet.isAlive()){
			selectedPet = null;
		}

		TamedMob pet = new TamedMob( d );
		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetState.restore(pet, d);
		pet.pos = place;
		GameScene.add( pet );
		com.shatteredpixel.shatteredpixeldungeon.items.pokemon.PokemonEquipment.afterSwitch(pet, transfer);
		revealAround( pet, petRevealRadius() );

		//把正在追英雄 / 附近的野怪统一拉回宠物身上（否则它们会继续打训练家）
		if (Dungeon.level != null){
			for (Mob m : Dungeon.level.mobs){
				if (m != pet && m.alignment == Char.Alignment.ENEMY && m.isAlive()
						&& (m.enemyTarget() == Dungeon.hero
							|| Dungeon.level.distance( m.pos, pet.pos ) <= 4)){
					m.aggro( pet );
				}
			}
		}

		TamedPartyMemory mem = memory();
		if (mem != null){
			mem.active = mem.party.indexOf( d );
			mem.stowed = false;
		}
		return true;
	}

	/** 换到指定队伍槽位（面板点击）。 */
	public static boolean switchTo( int index ){
		if (!canIssuePartyAction()) return false;
		TamedPartyMemory mem = memory();
		if (mem == null || index < 0 || index >= mem.party.size()) return false;

		PetData d = mem.party.get( index );
		if (!isAliveData( d )) return false;
		DebugLog.anchor( "pokemon_switch_to", "index=" + index + " pet=" + d.name );

		if (mem.active == index && isActivePet( d )) return true;

		syncActiveHp();
		if (!deploy( d, Dungeon.hero == null ? 0 : Dungeon.hero.pos )){
			GLog.w( d.name + " 暂时无法出战：附近没有可落脚的空地。" );
			return false;
		}
		Dungeon.hero.spendAndNext(Actor.TICK);
		GLog.p( "换宠：" + d.name + "（HP " + d.hp + "/" + d.hpMax + "）" );
		return true;
	}

	public static boolean canIssuePartyAction(){
		return active && Dungeon.hero != null && Dungeon.hero.ready
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.Actor.isExecutingAction();
	}

	/**
	 * 放生：移除宠物及其专属精灵球，返还 1 个普通精灵球。
	 * 放生不消耗回合；出战中的宠物会先静默退场，随后自动放出下一只存活宠物。
	 */
	public static boolean releasePet( PetData d ){
		if (!active || d == null || Dungeon.hero == null) return false;
		TamedPartyMemory mem = memory();
		if (mem == null) return false;

		d.ensureUid();
		int uid = d.uid;

		boolean inParty = false;
		int index = -1;
		for (int i = 0; i < mem.party.size(); i++){
			PetData p = mem.party.get( i );
			if (p == d || (p != null && uid != 0 && p.uid == uid)){
				inParty = true;
				index = i;
				break;
			}
		}

		boolean wasActive = inParty && isActivePet( d );

		//场上实体：静默退场，不触发死亡结算/掉落
		if (wasActive){
			TamedMob live = activePet();
			if (live != null){
				live.dismiss();
			}
			if (selectedPet != null && selectedPet.data == d){
				selectedPet = null;
			}
		}

		//删除专属精灵球：背包（含嵌套背包）/地面/快捷栏；其它楼层由 retiredBallUids 兜底
		boolean foundBall = false;
		for (Pokeball ball : allVisibleBalls()){
			boolean match = ball.storedPet != null && ball.storedPet.uid == uid;
			if (!match && ball.storedPet == null && ball.lastPet != null
					&& ball.lastPet.uid == uid){
				match = true;
			}
			if (match){
				foundBall = true;
				if (ball.ballUid != 0) retireBallUid( ball.ballUid );
				removeBallFromWorld( ball );
			}
		}
		//既不在队伍、也没有对应精灵球：不是可放生的宠物，避免凭空返还精灵球
		if (!inParty && !foundBall){
			return false;
		}
		retirePetUid( uid );
		if (d.sourceBallUid != 0){
			retireBallUid( d.sourceBallUid );
			d.sourceBallUid = 0;
		}

		//移出队伍并修正出战下标
		if (inParty){
			mem.party.remove( index );
			if (mem.active == index){
				mem.active = -1;
			} else if (mem.active > index){
				mem.active--;
			}
			if (mem.active >= mem.party.size()){
				mem.active = mem.party.size() - 1;
			}
		}

		//初始伙伴记账清理
		if (mem.starterPetUid == uid){
			mem.starterPetUid = 0;
			mem.starterHpBonus = 0;
			//宠物已放生/移出队伍：第一层防御加成无需再撤销
			mem.starterDefApplied = false;
			mem.starterDefDepth = -1;
		}

		//放生的是当前出战：优先自动放出下一只存活宠物
		if (wasActive && !mem.party.isEmpty()){
			if (mem.active < 0 || mem.active >= mem.party.size()) mem.active = 0;
			boolean deployed = false;
			for (int i = 0; i < mem.party.size(); i++){
				int idx = (mem.active + i) % mem.party.size();
				PetData next = mem.party.get( idx );
				if (next == null || !isAliveData( next )) continue;
				mem.active = idx;
				if (deploy( next, Dungeon.hero.pos )){
					deployed = true;
					GLog.p( next.name + " 自动出战。" );
				}
				break;
			}
			if (!deployed){
				mem.stowed = false;
				GLog.w( "没有可自动出战的宠物，请打开队伍面板选择。" );
			}
		}

		//返还 1 个普通精灵球（已鉴定、无宠物）
		Pokeball refund = new Pokeball();
		refund.identify();
		boolean collected = Dungeon.hero.belongings != null && refund.collect();
		if (!collected && Dungeon.level != null){
			Dungeon.level.drop( refund, Dungeon.hero.pos ).sprite.drop();
			GLog.p( "背包已满，返还的精灵球掉在脚下。" );
		}

		GLog.p( "已放生 " + d.name + "。" );
		return true;
	}

	/** 当前出战槽位（-1 = 无）。 */
	public static int activeIndex(){
		TamedPartyMemory mem = memory();
		return mem == null ? -1 : mem.active;
	}

	/** 把场上宠物的当前状态写回队伍数据。 */
	public static void syncActiveHp(){
		TamedMob pet = activePet();
		if (pet == null) return;
		PetData d = bindData( pet );
		if (d != null){
			d.hp = Math.max( 0, pet.HP - pet.playerHpBonus() );
			d.mana = Math.max( 0, Math.min( pet.manaMax(), pet.mana ) );
		}
	}

	/** 宠物死亡：从队伍移除，装入一颗驯兽球还给玩家。 */
	public static void onPetDeath( TamedMob pet ){
		if (pet == null) return;
		DebugLog.anchor( "pokemon_pet_death", "pet=" + pet.name() );

		//读档后 data 可能尚未接上：这里必须按 uid/队伍槽位补绑，否则死亡会漏删队伍数据，
		//之后投空球/进层又会把这只「已死」的宠物重新放出来。
		PetData d = bindData( pet );
		if (d != null){
			d.hp = 0;
			d.down = true;
			d.mana = Math.max( 0, Math.min( pet.manaMax(), pet.mana ) );
			d.skillCd = Math.max( 0, pet.skillCd );
			d.skillCd2 = Math.max( 0, pet.skillCd2 );
			d.skillCd3 = Math.max( 0, pet.skillCd3 );
			//复活/重新放出时重置本体盾与转移冷却
			d.speciesShieldGiven = false;
			//死亡回球：下一次出战恢复满盾；召回/换宠不会重置盾牌
			d.shieldHp = -1;
			d.shieldBroken = false;
			d.shieldTransferCd = 0;
			d.combatState = new Bundle();
			d.readySkill = SKILL_NONE;
			d.ensureUid();

			removeFromParty( memory(), d );

			//先清理旧档/旧层残留的复制球，再决定回哪颗球
			reconcileBalls();

			//优先回到刚刚放出它的那颗球；找不到再用背包空球；最后才新建
			int oldUid = d.sourceBallUid;
			Pokeball ball = findBallForDeath( oldUid );
			boolean existing = ball != null;
			if (!existing && oldUid != 0 && !hasBallUid( oldUid )){
				//原球不在当前可见范围：标记为废弃，等它随旧层加载时清理
				retireBallUid( oldUid );
			}
			if (ball == null) ball = new Pokeball();
			if (ball.ballUid == 0){
				ball.ballUid = newBallUid();
			}
			d.sourceBallUid = ball.ballUid;
			ball.storedPet = d;
			ball.lastPet = d;

			boolean returned = existing;
			DebugLog.anchor( "pokemon_pet_death_ball", "existing=" + existing
					+ " ballUid=" + ball.ballUid + " sourceUid=" + d.sourceBallUid );
			if (!existing && Dungeon.hero != null && Dungeon.hero.belongings != null){
				returned = ball.collect();
				if (!returned && Dungeon.level != null){
					Dungeon.level.drop( ball, Dungeon.hero.pos ).sprite.drop();
					returned = true;
				}
			}
			if (returned){
				GLog.w( d.name + " 倒下了，已经回到精灵球（球内会随时间恢复生命）。" );
			} else {
				GLog.w( d.name + " 倒下了。" );
			}
			reconcileBalls();
		} else {
			GLog.w( "你的宠物倒下了。" );
		}

		if (selectedPet == pet){
			selectedPet = null;
		}
	}

	// ==================== 精灵球内宠物恢复 ====================

	/**
	 * 球内宠物「每 X 回合恢复最大生命 2%（最少 1）」的间隔：
	 * 阶段 1 = 20 回合，随阶段线性增加到阶段 20 = 50 回合。
	 */
	public static int ballHealInterval(){
		int stage = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonLevel
				.stage( Math.max( 1, Dungeon.depth ) );
		return Math.round( 20f + 30f * (stage - 1) / 19f );
	}

	/** 由队伍 Buff 每回合驱动：每只「球内（未出战）」宠物独立计时；暴躁性格恢复间隔 +20 回合。 */
	public static void tickBallRecovery( TamedPartyMemory mem ){
		if (mem == null || Dungeon.hero == null || Dungeon.hero.belongings == null) return;

		//出战宠物只结算一次；待命队员和球内宠物共用标准时间，按 UID 去重。
		TamedMob live = activePet();
		if (live != null) live.tickStandardTime();
		com.shatteredpixel.shatteredpixeldungeon.items.pokemon.PokemonEquipment.tick();
		ArrayList<Pokeball> balls = storedBalls();
		ArrayList<PetData> resting = new ArrayList<>();
		HashSet<Integer> seen = new HashSet<>();
		for (PetData d : mem.party){
			if (d != null && (live == null || d.uid != live.petUid) && seen.add(d.ensureUid())) resting.add(d);
		}
		for (Pokeball ball : balls){
			if (ball.storedPet != null && seen.add(ball.storedPet.ensureUid())) resting.add(ball.storedPet);
		}

		int interval = ballHealInterval();
		for (PetData d : resting){
			if (d == null) continue;
			d.skillCd = Math.max(0, d.skillCd - 1);
			d.skillCd2 = Math.max(0, d.skillCd2 - 1);
			d.skillCd3 = Math.max(0, d.skillCd3 - 1);
			d.permafrostCd = Math.max(0, d.permafrostCd - 1);
			d.shieldTransferCd = Math.max(0, d.shieldTransferCd - 1);
			d.ironWillCd = Math.max(0, d.ironWillCd - 1);
			d.intimidateCd = Math.max(0, d.intimidateCd - 1);

			int extra = 0;
			PokemonNature nature = PokemonNature.of( d.nature );
			if (nature != null) extra = Math.max( 0, nature.outOfCombatRecoveryTurns );

			//蓝量恢复：与出战宠物同口径（5 回合 +1，法师 4；暴躁 -50% → 间隔翻倍）
			int manaMax = d.manaMax();
			if (d.mana < manaMax){
				int regen = PokemonCombat.manaRegenInterval( nature,
						d.hasTrait( PetTrait.MAGE ) ? 4 : 5 );
				d.manaTick++;
				if (d.manaTick >= regen){
					d.manaTick = 0;
					d.mana = Math.min( manaMax, d.mana + 1 );
				}
			} else {
				d.manaTick = 0;
				if (d.mana > manaMax) d.mana = manaMax;
			}

			if (d.hp >= d.hpMax) continue;

			//生命恢复：每 (阶段间隔 + 性格额外回合) 回合恢复最大生命的 2%（最少 1）
			d.ballHealDepth++;
			if (d.ballHealDepth >= interval + extra){
				d.ballHealDepth = 0;
				int heal = Math.max( 1, Math.round( d.effectiveHpMax() * 0.02f ) );
				d.hp = Math.min( d.hpMax, d.hp + heal );
				//恢复到 1 点基础生命即解除「阵亡/恢复中」，可以重新出战
				if (d.hp > 0) d.down = false;
			}
		}
	}

	//背包 items 是 ArrayList、地面 Heap.items 是 LinkedList，统一按 List 接收
	private static void collectBalls( java.util.List<Item> items, ArrayList<Pokeball> out ){
		for (Item item : items){
			if (item instanceof Pokeball){
				out.add( (Pokeball)item );
			} else if (item instanceof Bag){
				collectBalls( ((Bag)item).items, out );
			}
		}
	}

	/** 当前可见范围（背包 + 本层地面）内的全部精灵球。 */
	private static ArrayList<Pokeball> allVisibleBalls(){
		ArrayList<Pokeball> all = new ArrayList<>();
		if (Dungeon.hero != null && Dungeon.hero.belongings != null){
			collectBalls( Dungeon.hero.belongings.backpack.items, all );
		}
		if (Dungeon.level != null){
			for (Heap h : Dungeon.level.heaps.valueList()){
				if (h.type == Heap.Type.FOR_SALE) continue;
				collectBalls( h.items, all );
			}
		}
		return all;
	}

	private static boolean hasBallUid( int uid ){
		if (uid == 0) return false;
		for (Pokeball b : allVisibleBalls()){
			if (b.ballUid == uid) return true;
		}
		return false;
	}

	private static void retireBallUid( int uid ){
		if (uid == 0) return;
		TamedPartyMemory mem = memory();
		if (mem == null) return;
		String token = "," + uid + ",";
		if (!mem.retiredBallUids.contains( token )){
			mem.retiredBallUids += uid + ",";
		}
	}

	/** 记录已放生的宠物 UID；其它楼层/旧档里的残留家球会在对账时被清掉。 */
	private static void retirePetUid( int uid ){
		if (uid == 0) return;
		TamedPartyMemory mem = memory();
		if (mem == null) return;
		String token = "," + uid + ",";
		if (!mem.releasedPetUids.contains( token )){
			mem.releasedPetUids += uid + ",";
		}
	}

	private static int newBallUid(){
		int uid;
		do {
			uid = Random.Int( 1, Integer.MAX_VALUE );
		} while (hasBallUid( uid ) || (memory() != null
				&& memory().retiredBallUids.contains( "," + uid + "," )));
		return uid;
	}

	/**
	 * 精灵球去重/旧球回收：
	 *  - 已废弃 UID 的旧球（死亡回球时原球不在当前层，已被新球替代）直接移除；
	 *  - 同一只宠物同时存在于队伍和球里、或同时存在于多个球里，只保留第一份；
	 *  - 两个已使用空球共用同一 UID 时移除重复的那颗。
	 * 在每层进入与宠物死亡后调用，旧档复制的球也会被清理。
	 */
	public static void reconcileBalls(){
		if (!active || Dungeon.hero == null || Dungeon.hero.belongings == null) return;
		TamedPartyMemory mem = memory();
		if (mem == null) return;
		DebugLog.anchor( "pokemon_reconcile", "party=" + mem.party.size() + " active=" + mem.active );

		java.util.HashMap<Integer, PetData> partyByUid = new java.util.HashMap<>();
		for (PetData p : mem.party){
			if (p != null) partyByUid.put( p.ensureUid(), p );
		}

		HashSet<Integer> storedUids = new HashSet<>();
		HashSet<Integer> ballUids = new HashSet<>();
		for (Pokeball ball : allVisibleBalls()){
			if (ball == null) continue;

			//旧档/控制台异常：带宠球被堆叠多颗时只保留 1 颗，
			//否则同一份宠物数据会跟着整堆球被反复放出
			if (ball.storedPet != null && ball.quantity() > 1){
				ball.quantity( 1 );
			}

			if (ball.ballUid != 0
					&& mem.retiredBallUids.contains( "," + ball.ballUid + "," )){
				removeBallFromWorld( ball );
				continue;
			}

			if (ball.storedPet != null){
				int uid = ball.storedPet.ensureUid();
				//已放生宠物：其它楼层/旧档残留的家球一并清掉
				if (mem.releasedPetUids.contains( "," + uid + "," )){
					removeBallFromWorld( ball );
					continue;
				}
				PetData partyPet = partyByUid.get( uid );
				if (partyPet != null){
					//队伍宠物的家球：重新指向队伍里的同一份数据，保证双向同步
					ball.storedPet = partyPet;
				}
				if (!storedUids.add( uid )){
					//同一只宠物只能有一颗家球
					removeBallFromWorld( ball );
					continue;
				}
			}

			if (ball.ballUid != 0 && ball.storedPet == null && !ballUids.add( ball.ballUid )){
				removeBallFromWorld( ball );
			}
		}

		//旧档：队伍宠物没有家球 → 补一颗（每只宠物 1:1）
		for (PetData p : mem.party){
			if (p == null) continue;
			if (storedUids.add( p.ensureUid() )){
				ensureHomeBall( p );
			}
		}

		//旧档残留的「已使用空球」：上一位宠物已经有家球 → 这颗空球是多余的
		for (Pokeball ball : allVisibleBalls()){
			if (ball.storedPet != null || ball.lastPet == null) continue;
			int uid = ball.lastPet.uid;
			if (uid != 0 && storedUids.contains( uid )){
				removeBallFromWorld( ball );
			}
		}
	}

	private static boolean removeBallFromWorld( Pokeball ball ){
		if (ball == null) return false;
		if (Dungeon.quickslot != null) Dungeon.quickslot.clearItem( ball );

		if (Dungeon.hero != null && Dungeon.hero.belongings != null
				&& removeBallFromBag( Dungeon.hero.belongings.backpack, ball )){
			Item.updateQuickslot();
			return true;
		}
		if (Dungeon.level != null){
			for (Heap h : new ArrayList<>(Dungeon.level.heaps.valueList())){
				if (h.type == Heap.Type.FOR_SALE) continue;
				for (Item it : new ArrayList<>(h.items)){
					if (it == ball){
						h.remove( it );
						Item.updateQuickslot();
						return true;
					}
				}
			}
		}
		return false;
	}

	private static boolean removeBallFromBag( Bag bag, Item target ){
		if (bag == null || target == null) return false;
		for (int i = 0; i < bag.items.size(); i++){
			if (bag.items.get(i) == target){
				bag.items.remove( i );
				return true;
			}
		}
		for (Item it : new ArrayList<>(bag.items)){
			if (it instanceof Bag && removeBallFromBag( (Bag)it, target )) return true;
		}
		return false;
	}

	/**
	 * 死亡回球：优先按 sourceBallUid 找原球；
	 * 原球不在/已装宠则找背包空球；都没有返回 null（由调用方新建）。
	 */
	private static Pokeball findBallForDeath( int uid ){
		if (Dungeon.level == null) return null;

		ArrayList<Pokeball> all = new ArrayList<>();
		if (Dungeon.hero != null && Dungeon.hero.belongings != null){
			collectBalls( Dungeon.hero.belongings.backpack.items, all );
		}
		for (Heap h : Dungeon.level.heaps.valueList()){
			//与 allVisibleBalls 同口径：商店货架上的球不参与死亡回球
			if (h.type == Heap.Type.FOR_SALE) continue;
			collectBalls( h.items, all );
		}

		if (uid != 0){
			for (Pokeball b : all){
				if (b.ballUid == uid && b.quantity() == 1
						&& (b.storedPet == null || b.storedPet.uid == uid)) return b;
			}
		}
		//退而求其次：优先找没有任何宠物记录的空球，避免覆盖上一只的记录
		for (Pokeball b : all){
			if (b.quantity() == 1 && b.storedPet == null && b.lastPet == null) return b;
		}
		for (Pokeball b : all){
			if (b.quantity() == 1 && b.storedPet == null) return b;
		}
		return null;
	}

	/** 背包（含嵌套背包）里所有装着宠物、且该宠物不在队伍中的驯兽球；供 HUD / 队伍面板展示。 */
	public static ArrayList<Pokeball> storedBalls(){
		ArrayList<Pokeball> out = new ArrayList<>();
		if (Dungeon.hero == null || Dungeon.hero.belongings == null) return out;

		HashSet<Integer> partyUids = new HashSet<>();
		TamedPartyMemory mem = memory();
		if (mem != null){
			for (PetData p : mem.party){
				if (p != null && p.uid != 0) partyUids.add( p.uid );
			}
		}

		ArrayList<Pokeball> all = new ArrayList<>();
		collectBalls( Dungeon.hero.belongings.backpack.items, all );
		for (Pokeball ball : all){
			if (ball.storedPet == null) continue;
			//已放生宠物的残留家球不展示
			if (mem != null && ball.storedPet.uid != 0
					&& mem.releasedPetUids.contains( "," + ball.storedPet.uid + "," )) continue;
			//队伍宠物的家球仍然存在，但不在「球内宠物」列表里重复显示
			if (ball.storedPet.uid != 0 && partyUids.contains( ball.storedPet.uid )) continue;
			out.add( ball );
		}
		return out;
	}

	/** 查找某只宠物的家球（背包 + 本层地面，含嵌套背包）。 */
	public static Pokeball findHomeBall( int uid ){
		if (uid == 0) return null;
		for (Pokeball ball : allVisibleBalls()){
			if (ball.storedPet != null && ball.storedPet.uid == uid) return ball;
		}
		return null;
	}

	/** 从背包/地面移除指定精灵球（家球迁移时清理旧球）。 */
	public static void discardBall( Pokeball ball ){
		removeBallFromWorld( ball );
	}

	/** 当前出战的是否为这份宠物数据（按对象或 uid 判定）。 */
	public static boolean isActivePet( PetData d ){
		if (d == null) return false;
		PetData activeD = activeData();
		return activePet() != null && activeD != null
				&& (activeD == d || (d.uid != 0 && activeD.uid == d.uid));
	}

	/**
	 * 确保宠物有一颗家球（每只宠物有且只有一颗）：
	 *  - 已有家球：把球内数据重新指向宠物对象，保证队伍/球双向同步；
	 *  - 没有家球：新建一颗并收进背包（背包满则落在脚下）。
	 * 旧档（捕获消耗球/队伍宠物无球）在进层对账时由这里补球。
	 */
	public static Pokeball ensureHomeBall( PetData d ){
		if (d == null) return null;
		int uid = d.ensureUid();

		Pokeball home = findHomeBall( uid );
		if (home != null){
			home.storedPet = d;
			home.lastPet = d;
			d.sourceBallUid = home.ensureUid();
			return home;
		}

		Pokeball ball = new Pokeball();
		ball.ballUid = newBallUid();
		ball.storedPet = d;
		ball.lastPet = d;
		d.sourceBallUid = ball.ballUid;
		DebugLog.anchor( "pokemon_ensure_home_ball_new", "pet=" + d.name + " uid=" + uid
				+ " ballUid=" + ball.ballUid );
		boolean collected = Dungeon.hero != null && Dungeon.hero.belongings != null && ball.collect();
		if (!collected && Dungeon.hero != null && Dungeon.level != null){
			Dungeon.level.drop( ball, Dungeon.hero.pos ).sprite.drop();
		}
		return ball;
	}

	/** 背包里第一颗装着宠物的驯兽球（没有则 null）。 */
	public static Pokeball firstBallWithPet(){
		ArrayList<Pokeball> balls = storedBalls();
		return balls.isEmpty() ? null : balls.get( 0 );
	}

	/**
	 * 收回场上宠物：从队伍中取出，交给投出的驯兽球单独存放。
	 * @return 被收进球里的宠物数据；失败返回 null。
	 */
	public static PetData recallPet( TamedMob pet ){
		if (pet == null || !pet.isAlive()) return null;
		TamedPartyMemory mem = memory();
		if (mem == null) return null;

		//按 uid/槽位补绑，避免同名宠物把别的队伍数据收进球
		PetData d = bindData( pet );
		if (d == null) return null;
		DebugLog.anchor( "pokemon_recall", "pet=" + d.name + " uid=" + d.ensureUid() + " hp=" + d.hp );

		//队伍数据统一存「不含玩家生命加成」的基础 HP；出战实体的 HP 含加成。
		d.hp = Math.max( 0, pet.HP - pet.playerHpBonus() );
		//收回的是活着的宠物：即使基础 HP 被加成抵消为 0，也不能标记为阵亡。
		d.down = false;
		//蓝量也要写回，否则收球后球内恢复会从旧值开始（左上角信息栏也会显示旧蓝量）
		d.mana = Math.max( 0, Math.min( pet.manaMax(), pet.mana ) );
		d.skill = pet.skill;
		d.skill2 = pet.skill2;
		d.skill3 = pet.skill3;
		d.skillCd = Math.max( 0, pet.skillCd );
		d.skillCd2 = Math.max( 0, pet.skillCd2 );
		d.skillCd3 = Math.max( 0, pet.skillCd3 );
		d.ensureUid();
		removeFromParty( mem, d );

		//收起后不再自动放出队伍里的其它宠物
		mem.stowed = true;
		if (selectedPet == pet){
			selectedPet = null;
		}
		String n = pet.name();
		pet.dismiss();
		GLog.p( "收回了 " + n + "，已存入驯兽球。" );
		return d;
	}

	/**
	 * 把精灵球里的宠物放回场上（放出 / 换宠统一入口）。
	 * 家球模型：每只宠物始终绑定自己的球，放出不会把别的宠物塞进这颗球。
	 *  - 宠物已在队伍：只切换出战；
	 *  - 队伍未满：加入队伍并出战；
	 *  - 队伍已满：替换指定槽位，被换下的宠物回到自己的家球。
	 * @return 被替换下场的宠物；仅切换/加入时返回 null。
	 */
	public static PetData releaseStored( PetData d, int cell ){
		return releaseStored( d, cell, -1, false );
	}

	/** @param replaceIndex 队伍已满时优先替换的队伍下标，-1 = 当前出战位。 */
	public static PetData releaseStored( PetData d, int cell, int replaceIndex ){
		return releaseStored( d, cell, replaceIndex, false );
	}

	/**
	 * @param fromThrownBall 投掷释放路径（Pokeball.onThrow）：球此刻在飞行中——已 detach 出背包、
	 * 还未落入 Heap，findHomeBall 扫描（背包+本层地面）看不到它。此时不能补建家球，
	 * 否则会 new 一颗未鉴定的重复家球（BUG：放出后多出一颗未鉴定的已装宠精灵球）。
	 * 投出的球本身就是家球（onThrow 已绑定 sourceBallUid，结束后带回背包）。
	 */
	public static PetData releaseStored( PetData d, int cell, int replaceIndex, boolean fromThrownBall ){
		//球内宠物仍要求 hp>0；已在队伍里的宠物即使基础 hp=0 也视为存活（玩家加成生命还在）
		if (d == null || !isAliveData( d )) return null;
		d.ensureUid();
		TamedPartyMemory mem = memory();
		if (mem == null) return null;
		DebugLog.anchor( "pokemon_release", "pet=" + d.name + " uid=" + d.uid
				+ " cell=" + cell + " replace=" + replaceIndex + " party=" + mem.party.size()
				+ " thrown=" + fromThrownBall );

		//每只宠物必须有且只有一颗家球；旧档在这里补（投掷路径除外：球在飞行中不可见，见上）
		if (!fromThrownBall){
			ensureHomeBall( d );
		}

		boolean already = false;
		for (PetData p : mem.party){
			if (p == d || (d.uid != 0 && p.uid == d.uid)){
				already = true;
				break;
			}
		}

		if (already){
			//已在队伍：只做出战/换宠。当前出战宠物留在自己的家球里，不占用本球
			PetData activeD = activeData();
			if (activeD != null && activePet() != null
					&& (activeD == d || (d.uid != 0 && activeD.uid == d.uid))) return null;
			deploy( d, cell );
			return null;
		}

		if (mem.party.size() < MAX_PARTY){
			mem.party.add( d );
			if (!deploy( d, cell )) mem.party.remove(d);
			return null;
		}

		//队伍已满：替换指定槽位；被换下的宠物有自己的家球，不会丢失
		int idx = (replaceIndex >= 0 && replaceIndex < mem.party.size())
				? replaceIndex
				: (mem.active >= 0 && mem.active < mem.party.size() ? mem.active : 0);
		PetData replaced = mem.party.set( idx, d );
		if (replaced != null && replaced != d){
			ensureHomeBall( replaced );
		}
		//先改队伍再出战：出战失败（全图无落点）时必须回滚队伍，
		//否则会出现「数据已换、场上还是旧宠」的错位状态
		if (!deploy( d, cell )){
			if (replaced != null && replaced != d){
				mem.party.set( idx, replaced );
			}
			DebugLog.anchor( "pokemon_release_rollback", "pet=" + d.name + " idx=" + idx );
			return null;
		}
		return replaced;
	}

	/** 点选/取消点选宠物。 */
	public static void selectPet( TamedMob pet ){
		if (pet == null || !pet.isAlive()){
			selectedPet = null;
			return;
		}
		if (selectedPet == pet){
			selectedPet = null;
			return;
		}
		selectedPet = pet;
		pet.showPetTag( "选中" );
	}

	public static void clearSelection(){
		selectedPet = null;
	}

	/** 宠物是否被控制（魅惑/狂暴/恐惧/睡眠/麻痹）——被控时不能释放技能。 */
	public static boolean isPetControlled( TamedMob pet ){
		if (pet == null) return true;
		return pet.paralysed > 0
				|| pet.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class ) != null
				|| pet.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep.class ) != null
				|| pet.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm.class ) != null
				|| pet.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok.class ) != null
				|| pet.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror.class ) != null
				|| pet.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep.class ) != null
				|| pet.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class ) != null;
	}

	/** 技能键是否可点：回合就绪 / 未被控 / 技能就绪 / 蓝量足够。 */
	public static boolean canUseSkill( TamedMob pet, int slot ){
		if (!active || pet == null || !pet.isAlive()) return false;
		if (Dungeon.hero == null || !Dungeon.hero.ready) return false;
		if (!(com.watabou.noosa.Game.scene() instanceof GameScene)) return false;
		if (isPetControlled( pet )) return false;
		if (pet.holdFire || pet.leaveOneHp) return false;

		int id = pet.skillAt( slot );
		if (id == SKILL_NONE) return false;
		if (pet.skillCdAt( slot ) > 0) return false;
		if (pet.skillReady) return false;
		if (id == SKILL_FLY_SPEED
				&& pet.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlySpeedBuff.class ) != null) return false;
		if (id == SKILL_FROST_FIELD
				&& pet.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FrostFieldBuff.class ) != null) return false;

		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef def =
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef.of( id );
		if (def.range > 0
				&& !( !SPDSettings.petAutoSkill() && com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef.needsManualTarget( id ) )
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
						.nearestEnemy( pet, def.range ) == null){
			return false;
		}
		if (!com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
				.canCast( pet, id, pet.level )) return false;
		return pet.mana >= PokemonCombat.manaCost(pet, def.manaCost);
	}

	/** 技能不可用的具体原因；null = 可用。仅供点击/悬停时调用，避免每帧创建字符串。 */
	public static String skillBlockReason( TamedMob pet, int slot ){
		if (!active) return "当前不在宝可梦模式。";
		if (pet == null || !pet.isAlive()) return "场上没有可以释放技能的宠物。";
		if (Dungeon.hero == null || !Dungeon.hero.ready) return "回合进行中，暂时不能使用技能。";
		if (!(com.watabou.noosa.Game.scene() instanceof GameScene)) return "当前场景无法使用技能。";
		if (isPetControlled( pet )) return "宠物被控制，无法释放技能。";
		if (pet.holdFire || pet.leaveOneHp) return "捕获指令生效中，请先恢复正常战斗。";

		int id = pet.skillAt( slot );
		if (id == SKILL_NONE) return "这个技能槽没有技能。";
		int cd = pet.skillCdAt( slot );
		if (cd > 0) return "技能冷却中（剩余 " + cd + " 回合）。";
		if (pet.skillReady) return "已经蓄好一个技能，先攻击一次。";
		if (id == SKILL_FLY_SPEED
				&& pet.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlySpeedBuff.class ) != null){
			return "加速飞行仍在持续。";
		}
		if (id == SKILL_FROST_FIELD
				&& pet.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FrostFieldBuff.class ) != null){
			return "冰霜场仍在持续。";
		}

		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef def =
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef.of( id );
		if (def.range > 0
				&& !( !SPDSettings.petAutoSkill() && com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef.needsManualTarget( id ) )
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
						.nearestEnemy( pet, def.range ) == null){
			return def.cn + " 范围内没有敌人。";
		}
		String reason = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
				.castBlockReason( pet, id, pet.level );
		if (reason != null) return reason;
		if (pet.mana < PokemonCombat.manaCost(pet, def.manaCost)){
			return "蓝量不足（需要 " + PokemonCombat.manaCost(pet, def.manaCost) + "，当前 " + pet.mana + "）。";
		}
		return null;
	}

	/** 技能键点击：按槽位让场上的出战宠物释放对应技能（无需先点选）。 */
	public static boolean castSelectedSkill( int slot ){
		TamedMob pet = skillPet();
		String reason = skillBlockReason( pet, slot );
		if (reason != null){
			GLog.w( reason );
			return false;
		}
		int id = pet.skillAt( slot );
		if (!SPDSettings.petAutoSkill()
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef.needsManualTarget( id )){
			com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.selectCell(
					new com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector.Listener(){
						@Override public void onSelect( Integer cell ){
							if (cell == null || !pet.isAlive()) return;
							if (!com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillEffects
									.isManualTargetValid( pet, id, cell )){
								GLog.w( "目标不在技能范围内或不符合技能要求。" );
								return;
							}
							if (!pet.activateSkill( slot, cell )) GLog.w( "技能暂时无法使用。" );
						}
						@Override public String prompt(){ return "选择 " + com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef.of( id ).cn + " 的目标"; }
					} );
			return true;
		}
		if (!pet.activateSkill( slot )){
			GLog.w( "技能暂时无法使用。" );
			return false;
		}
		return true;
	}

	// ==================== 技能键位置记忆 ====================

	public static boolean hasSkillPos( int slot ){
		TamedPartyMemory mem = memory();
		if (mem == null) return false;
		if (slot == 2) return mem.skillPos3Set;
		return slot == 1 ? mem.skillPos2Set : mem.skillPosSet;
	}

	public static float skillPosNx( int slot ){
		TamedPartyMemory mem = memory();
		if (mem == null) return 0f;
		if (slot == 2) return mem.skillPos3Nx;
		return slot == 1 ? mem.skillPos2Nx : mem.skillPosNx;
	}

	public static float skillPosNy( int slot ){
		TamedPartyMemory mem = memory();
		if (mem == null) return 0f;
		if (slot == 2) return mem.skillPos3Ny;
		return slot == 1 ? mem.skillPos2Ny : mem.skillPosNy;
	}

	public static void saveSkillPos( int slot, float nx, float ny ){
		TamedPartyMemory mem = memory();
		if (mem == null) return;
		nx = Math.max( 0f, Math.min( 1f, nx ) );
		ny = Math.max( 0f, Math.min( 1f, ny ) );
		if (slot == 2){
			mem.skillPos3Set = true;
			mem.skillPos3Nx = nx;
			mem.skillPos3Ny = ny;
		} else if (slot == 1){
			mem.skillPos2Set = true;
			mem.skillPos2Nx = nx;
			mem.skillPos2Ny = ny;
		} else {
			mem.skillPosSet = true;
			mem.skillPosNx = nx;
			mem.skillPosNy = ny;
		}
	}

	/**
	 * 每层保底精灵球：至少 2 个普通驯兽球。
	 * 若本层存在宝箱，优先把 1 个放进宝箱；其余补在地面空格。
	 * 用楼层键记账，重复进层/读档不重复刷新。
	 */
	public static void ensureFloorBalls(){
		if (!active || Dungeon.level == null) return;
		com.shatteredpixel.shatteredpixeldungeon.items.pokemon.PokemonLoot.onEnterFloor();
		TamedPartyMemory mem = memory();
		if (mem == null) return;

		//进层先清理复制球/已废弃旧球，再决定本层是否补球
		reconcileBalls();

		int key = Dungeon.depth + Dungeon.branch * 1000;
		String token = "," + key + ",";
		if (mem.ballFloorKeys.contains( token )) return;
		mem.ballFloorKeys += key + ",";

		int placed = 0;

		//宝箱 / 上锁金箱 / 水晶箱：把球放进箱子内容里
		for (Heap h : Dungeon.level.heaps.valueList()){
			if (h.type == Heap.Type.CHEST || h.type == Heap.Type.LOCKED_CHEST
					|| h.type == Heap.Type.CRYSTAL_CHEST){
				h.items.add( new Pokeball() );
				placed++;
				break;
			}
		}

		//其余补在地面空格（避开英雄脚下、已有堆、怪物格）
		int attempts = 0;
		while (placed < 2 && attempts < 300){
			attempts++;
			int cell = Random.Int( Dungeon.level.length() );
			if (!Dungeon.level.passable[cell] || Dungeon.level.solid[cell] || Dungeon.level.pit[cell]) continue;
			if (Dungeon.level.heaps.get( cell ) != null) continue;
			if (Actor.findChar( cell ) != null) continue;

			Dungeon.level.drop( new Pokeball(), cell ).sprite.drop( cell );
			placed++;
		}
	}

	/**
	 * 开局初始宠物（每局一次，随存档持久化）：
	 *  - 普通出生层：老鼠 / 蛇 随机一只；
	 *  - 雪原层（类名含 snowfield）：雪哥布林 / 冰史莱姆 随机一只。
	 * 由 GameScene 的宠物调度点在 ensureDeployed 之前调用，旧档/已捕获则只记账不发放。
	 */
	public static void grantStarterIfNeeded(){
		if (!active || Dungeon.hero == null || Dungeon.level == null) return;
		com.shatteredpixel.shatteredpixeldungeon.items.PokemonWeaponPolicy.sanitizeLoadout();

		TamedPartyMemory mem = memory();
		if (mem == null) return;
		if (mem.starterGranted) return;

		//先记账：本局无论何种原因走到这里都不再重复判定
		mem.starterGranted = true;

		//旧档/已捕获过宠物：不再补发初始伙伴
		if (!mem.party.isEmpty()) return;

		boolean snowfield = Dungeon.level.getClass().getSimpleName()
				.toLowerCase( java.util.Locale.ROOT ).contains( "snowfield" );

		Mob starter = snowfield
				? (Random.Int( 2 ) == 0 ? new SnowGoblin() : new SnowSlime())
				: (Random.Int( 2 ) == 0 ? new Rat() : new Snake());

		//初始伙伴固定 1 级（野怪等级只影响野生捕获）
		starter.ensurePokeProfile();
		starter.HT = Math.max( 1, starter.pokeBaseHt );
		starter.HP = starter.HT;
		starter.pokeLevel = 1;

		PetData d = PetData.fromMob( starter );
		d.ensureUid();
		//初始伙伴：额外 +15 最大生命，离开出生层后衰减为 +5（只作用于这一只）
		d.hpMax += 15;
		d.hp = d.hpMax;
		mem.starterHpBonus = 15;
		mem.starterPetUid = d.uid;
		mem.starterBonusDepth = Dungeon.depth;
		//初始伙伴：第一层额外 +2~4 防御（叠加在物种基础防御上，离层撤销，见 tickStarterDefense）
		d.drMin += STARTER_DR_MIN;
		d.drMax += STARTER_DR_MAX;
		mem.starterDefApplied = true;
		mem.starterDefDepth = Dungeon.depth;
		mem.party.add( d );
		//初始伙伴也必须有专属精灵球（队伍与球 1:1）
		ensureHomeBall( d );
		mem.active = 0;
		deploy( d, Dungeon.hero.pos );
		GLog.p( "初始伙伴：" + d.name + " 加入了队伍！" );
	}

	/**
	 * 初始伙伴：第一层额外增加的防御（叠加在物种基础防御上）。
	 * 最小防御 +2、最大防御 +4，与游戏内「防御 2~4」的显示口径一致。
	 */
	public static final int STARTER_DR_MIN = 2;
	public static final int STARTER_DR_MAX = 4;

	/**
	 * 初始伙伴第一层防御加成，离开出生层后撤销（只结算一次）。
	 * 由 TamedPartyMemory.act 每回合调用。
	 */
	public static void tickStarterDefense( TamedPartyMemory mem ){
		if (!active || mem == null || Dungeon.hero == null) return;
		if (!mem.starterDefApplied) return;
		if (mem.starterDefDepth < 0 || Dungeon.depth == mem.starterDefDepth) return;

		//队伍与家球可能共用同一个 PetData，用身份集合去重，避免重复扣减
		java.util.HashSet<PetData> reverted = new java.util.HashSet<>();
		for (PetData p : mem.party){
			if (p != null && p.uid == mem.starterPetUid){
				revertStarterDefense( p );
				reverted.add( p );
			}
		}
		for (Pokeball ball : storedBalls()){
			if (ball.storedPet != null && ball.storedPet.uid == mem.starterPetUid
					&& reverted.add( ball.storedPet )){
				revertStarterDefense( ball.storedPet );
			}
		}

		TamedMob live = activePet();
		if (live != null && live.petUid == mem.starterPetUid){
			live.drMin = Math.max( 0, live.drMin - STARTER_DR_MIN );
			live.drMax = Math.max( live.drMin, live.drMax - STARTER_DR_MAX );
		}

		mem.starterDefApplied = false;
		mem.starterDefDepth = -1;
		if (!reverted.isEmpty() || live != null){
			GLog.i( "初始伙伴离开了第一层，额外防御加成已撤销。" );
		}
	}

	private static void revertStarterDefense( PetData d ){
		d.drMin = Math.max( 0, d.drMin - STARTER_DR_MIN );
		d.drMax = Math.max( d.drMin, d.drMax - STARTER_DR_MAX );
	}

	/**
	 * 初始伙伴：第一层、精灵球外、脱战（当前没有攻击目标）时，每回合恢复 1 点生命。
	 * 由 TamedMob.tickStandardTime 调用。
	 */
	public static boolean starterRegenAllowed( TamedMob pet ){
		if (!active || pet == null || Dungeon.hero == null || Dungeon.level == null) return false;
		TamedPartyMemory mem = memory();
		if (mem == null || mem.starterPetUid == 0) return false;
		if (pet.petUid != mem.starterPetUid) return false;
		//限一层：只在发放初始伙伴的楼层生效
		if (mem.starterBonusDepth < 0 || Dungeon.depth != mem.starterBonusDepth) return false;
		return pet.enemyTarget() == null;
	}

	/**
	 * 初始宠物 +15 最大生命，离开出生层后衰减为 +5（只结算一次）。
	 * 由 TamedPartyMemory.act 每回合调用；比较楼层号，读档回到原层不会误触发。
	 */
	public static void tickStarterBonus( TamedPartyMemory mem ){
		if (!active || mem == null || Dungeon.hero == null) return;
		if (mem.starterHpBonus != 15) return;
		if (mem.starterBonusDepth < 0 || Dungeon.depth == mem.starterBonusDepth) return;

		PetData d = null;
		for (PetData p : mem.party){
			if (p != null && p.uid == mem.starterPetUid){
				d = p;
				break;
			}
		}
		if (d == null){
			for (Pokeball ball : storedBalls()){
				if (ball.storedPet != null && ball.storedPet.uid == mem.starterPetUid){
					d = ball.storedPet;
					break;
				}
			}
		}

		if (d != null){
			int newMax = Math.max( 1, d.hpMax - 10 );
			d.hpMax = newMax;
			if (d.hp > 0){
				d.hp = Math.max( 1, Math.min( newMax, d.hp - 10 ) );
			}

			TamedMob live = activePet();
			if (live != null && live.petUid == d.uid){
				live.HT = Math.max( 1, live.HT - 10 );
				live.HP = Math.max( 1, Math.min( live.HT, live.HP - 10 ) );
			}
		}

		mem.starterHpBonus = 5;
		GLog.i( "初始伙伴的额外生命从 +15 衰减为 +5。" );
	}

	/**
	 * 进层 / 读档保底：队伍里有宠物但场上没有 → 在英雄旁重新放出。
	 * 由 GameScene 的宠物保底调度点调用。
	 */
	public static void ensureDeployed(){
		if (!active || Dungeon.hero == null || Dungeon.level == null) return;

		TamedPartyMemory mem = memory();
		if (mem == null || mem.party.isEmpty()) return;

		//先做队伍/场上实体对账：修正 active 下标、清掉异常残留的第二只宠物实体
		validateParty( mem );

		//玩家主动收回：不自动放出
		if (mem.stowed) return;

		if (activePet() != null) return;

		PetData d = activeData();
		if (d != null){
			deploy( d, Dungeon.hero.pos );
		}
	}

	/**
	 * 队伍数据与场上实体对账（进层/读档/复活时调用）：
	 *  - active 越界或指向已阵亡数据 → 修正到第一只存活宠物；
	 *  - 场上出现多只 TamedMob（旧档复制/异常搬运）→ 只保留与 active 数据一致的一只，其余静默退场；
	 *  - 避免 activePet() 永远只返回第一只、其余实体继续占场并参与仇恨。
	 */
	private static void validateParty( TamedPartyMemory mem ){
		if (mem == null) return;
		DebugLog.anchor( "pokemon_validate", "active=" + mem.active + " party=" + mem.party.size() );

		if (mem.active < -1 || mem.active >= mem.party.size()){
			mem.active = -1;
		}
		if (mem.active >= 0){
			PetData cur = mem.party.get( mem.active );
			if (cur == null || !isAliveData( cur )) mem.active = -1;
		}
		if (mem.active < 0){
			for (int i = 0; i < mem.party.size(); i++){
				PetData p = mem.party.get( i );
				if (p != null && isAliveData( p )){
					mem.active = i;
					break;
				}
			}
		}

		if (Dungeon.level == null) return;

		PetData activeD = (mem.active >= 0 && mem.active < mem.party.size())
				? mem.party.get( mem.active ) : null;

		TamedMob kept = null;
		for (Mob m : new ArrayList<>( Dungeon.level.mobs )){
			if (!(m instanceof TamedMob) || !m.isAlive()) continue;
			TamedMob pet = (TamedMob)m;
			PetData d = pet.data != null ? pet.data : bindData( pet );

			boolean match;
			if (activeD != null){
				match = d == activeD || (d != null && d.uid != 0 && d.uid == activeD.uid);
			} else {
				match = kept == null;
			}
			if (!match || kept != null){
				pet.dismiss();
			} else {
				kept = pet;
			}
		}
	}

	/**
	 * 选择一个合法落点：全图取距离目标最近的可站立空格，
	 * 排除墙/深坑/AI 回避格与已有单位，最远 8 格。
	 * 找不到返回 -1 —— 调用方据此拒绝放出，绝不与墙或其它单位重叠。
	 */
	private static int freeCellNear( int cell ){
		if (Dungeon.level == null) return -1;
		int origin = cell;
		if (origin < 0 || origin >= Dungeon.level.length()){
			origin = Dungeon.hero != null ? Dungeon.hero.pos : -1;
		}
		if (origin < 0 || origin >= Dungeon.level.length()) return -1;

		int best = -1;
		int bestDist = Integer.MAX_VALUE;
		for (int c = 0; c < Dungeon.level.length(); c++){
			if (!Dungeon.level.passable[c] || Dungeon.level.solid[c] || Dungeon.level.pit[c]) continue;
			if (Dungeon.level.avoid[c]) continue;
			if (Actor.findChar( c ) != null) continue;
			int dist = Dungeon.level.distance( origin, c );
			if (dist < bestDist){
				bestDist = dist;
				best = c;
			}
		}
		return bestDist <= 8 ? best : -1;
	}
}
