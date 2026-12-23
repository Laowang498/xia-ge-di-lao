/*
 * 宝可梦模式·出战宠物（原型 P2/P3）
 *
 * 设计：统一外壳承载捕获来的怪物：
 *  - 外观复用原怪物 spriteClass；
 *  - 基础数值来自队伍数据（PokemonMode.PetData）；
 *  - 战斗全部走原版 Actor 回合制 / Char.attack 链路；
 *  - 武器伤害/命中/攻速、护甲 DR 直接投影到宠物属性；
 *  - 被动特征 + 自动释放的主动技能（无需额外 UI）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barkskin;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldPool;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public class TamedMob extends DirectableAlly {

	{
		alignment = Char.Alignment.ALLY;
		intelligentAlly = true;
		EXP = 0;
		maxLvl = PokemonLevel.MAX_LEVEL;
	}

	public PokemonMode.PetData data;
	/** 与 PetData.uid 对应的唯一 ID：读档/同名宠物靠它绑定，不再按名字猜。 */
	public int petUid = 0;

	public String petName = "驯服的怪物";
	public String spriteClassName = "";

	public int baseAcc = 8;
	public int baseEva = 2;
	public int drMin = 0;
	public int drMax = 0;
	public int dmgMin = 1;
	public int dmgMax = 4;
	public float baseDelay = 1f;
	/** 线性成长用的基础生命（不含等级/大力士加成）。 */
	public int baseHp = 10;
	/** 宝可梦模式：每只自己的宠物额外获得玩家最大生命值的 50%。 */
	private int playerHpBonus = 0;

	public int trait = PokemonMode.TRAIT_NONE;
	public int skill = PokemonMode.SKILL_NONE;
	public int skill2 = PokemonMode.SKILL_NONE;
	public int skill3 = PokemonMode.SKILL_NONE;
	public int skillCd = 0;
	public int skillCd2 = 0;
	public int skillCd3 = 0;
	/** 当前正在播放施法动画的技能槽（Buff 类技能结束时用来设冷却）。 */
	private int castingSlot = 0;
	private int pendingSkillTarget = -1;
	/** 已蓄好的“下一次攻击”技能；SKILL_NONE 表示没有。 */
	public int readySkill = PokemonMode.SKILL_NONE;
	public boolean skillReady = false;
	/** 啃咬：下一次攻击必定命中（瞬态，使用后清除）。 */
	public boolean guaranteedNextHit = false;
	public int hardenTurns = 0;
	/** 钢铁意志·宠物版冷却（回合）。 */
	public int ironWillCd = 0;
	/** 手起刀落：宠物击杀后本次行动不消耗回合。 */
	public boolean freeAct = false;

	// ==================== 新特性 / 等级 / 蓝量 ====================
	public int trait1 = -1;
	public int trait2 = -1;
	/** 3 级二选一分支（0/1），-1 = 该物种无分支。 */
	public int pokeVariant = -1;
	/** 被动技能 ID（PASSIVE_*），-1 = 无。 */
	public int pokePassive = PokemonMode.PASSIVE_NONE;
	/** 永冻深冰剩余冷却（回合）。 */
	public int pokePermafrostCd = 0;
	/** 护盾转移剩余冷却（3 级被动，回合）。 */
	public int shieldTransferCd = 0;
	/** 雪原持盾哥布林的本体盾是否已发放过（碎盾后不再补发）。 */
	public boolean speciesShieldGiven = false;
	/** 豺狼重盾手：本次交战是否已发放被动护盾。 */
	private boolean shieldPassiveGranted = false;
	/**
	 * 实体盾牌（原版 ShieldPool 口径）：null = 该宠物没有实体盾牌。
	 * 近战命中先扣盾血并完全格挡（HP 不掉），远程按物种比例吸收，碎盾后格挡失效。
	 * 与 GnollEnergyShieldBuff 这类「护盾」严格区分。
	 */
	private ShieldPool shield = null;
	private float shieldBlockChance = 1f;
	private float shieldRangedReduction = ShieldPool.RANGED_RATIO;
	/** 本次出战期间碎盾特效是否已播（读档不重复播）。 */
	private boolean shieldShatterFx = false;
	/** 已碎的盾牌是否已切到无盾外观。 */
	private boolean shieldVisualSynced = false;
	/** 旧档遗留的「护盾冒充盾牌」Buff 是否已清理。 */
	private boolean legacyShieldCleared = false;
	public int level = 1;
	public int exp = 0;
	public int mana = 10;
	private int manaTick = 0;
	private int chargedTurns = 0;
	private int fireEmpowerTurns = 0;
	private int waterShield = 0;
	private int sporeCooldown = 0;
	private boolean intimidateDone = false;
	private int intimidateCd = 0;
	public boolean holdFire = false;
	public boolean leaveOneHp = false;
	public boolean gentleAttack = false;
	public boolean rescuePending = false;
	private boolean withdrawn = false;
	@Override public boolean isAlive(){ return !withdrawn && super.isAlive(); }

	/** 反序列化用。 */
	public TamedMob(){
		HP = HT = 10;
		spriteClass = com.shatteredpixel.shatteredpixeldungeon.sprites.RatSprite.class;
	}

	/** 从队伍数据生成出战实体。 */
	public TamedMob( PokemonMode.PetData d ){
		this();
		if (d == null) return;

		//大力士：最大生命恒定 +15%（至少 +8）。老存档宠物在此补一次，之后由标记防止重复叠加
		d.applyTraitHpBonus();

		data = d;
		manaTick = d.manaTick;
		intimidateCd = d.intimidateCd;
		holdFire = d.holdFire;
		leaveOneHp = d.leaveOneHp;
		attacksAutomatically = !holdFire;
		readySkill = d.readySkill;
		skillReady = readySkill != PokemonMode.SKILL_NONE;
		guaranteedNextHit = readySkill == PokemonMode.SKILL_BITE || readySkill == PokemonMode.SKILL_STRONG_BITE;
		petUid = d.ensureUid();
		petName = d.name;
		spriteClassName = d.spriteClass;
		resolveSpriteClass( d.spriteClass );

		playerHpBonus = PokemonMode.petHpBonus();
		HT = Math.max( 1, d.hpMax + playerHpBonus );
		HP = Math.max( 0, Math.min( d.hp + playerHpBonus, HT ) );

		dmgMin = Math.max( 1, d.dmgMin );
		dmgMax = Math.max( dmgMin + 1, d.dmgMax );
		baseAcc = Math.max( 1, d.acc );
		baseEva = Math.max( 0, d.eva );
		drMin = Math.max( 0, d.drMin );
		drMax = Math.max( drMin, d.drMax );
		baseDelay = Math.max( 0.5f, d.delay );
		trait = d.trait;
		skill = d.skill;
		skill2 = d.skill2;
		skill3 = d.skill3;
		skillCd = Math.max( 0, d.skillCd );
		skillCd2 = Math.max( 0, d.skillCd2 );
		skillCd3 = Math.max( 0, d.skillCd3 );
		ironWillCd = Math.max( 0, d.ironWillCd );
		trait1 = d.trait1;
		trait2 = d.trait2;
		pokeVariant = d.variant;
		pokePassive = d.passive;
		pokePermafrostCd = Math.max( 0, d.permafrostCd );
		//旧档/新物种：补 3 级分支与被动
		String species = d.spriteClass == null ? "" : d.spriteClass;
		if (pokeVariant < 0 && PetSkillDef.needsVariant( species )){
			pokeVariant = PetSkillDef.rollVariant();
		}
		if (pokePassive == PokemonMode.PASSIVE_NONE){
			pokePassive = PetSkillDef.passiveFor( species, pokeVariant, Math.max( 1, d.level ) );
		}
		level = Math.max( 1, d.level );
		shieldTransferCd = Math.max( 0, d.shieldTransferCd );
		speciesShieldGiven = d.speciesShieldGiven;
		//本场战斗是否已发过入场护盾：换宠/读档沿用，避免反复换宠刷盾
		shieldPassiveGranted = d.shieldPassiveDone;
		//本轮新增物种：捕获/读档时按物种表刷新技能（不依赖等级）
		if (PetSkillDef.hasSpeciesSkills( species )){
			int[] skills = PetSkillDef.skillsFor( species, pokeVariant, level );
			skill = skills[0];
			skill2 = skills[1];
			skill3 = skills.length > 2 ? skills[2] : PokemonMode.SKILL_NONE;
		}
		if (level >= 3) refreshSpeciesSkills();
		exp = Math.max( 0, d.exp );
		baseHp = d.baseHp > 0 ? d.baseHp : PokemonLevel.baseHpFromCurrent( d.hpMax, level );
		pokeElement = d.element;
		pokeNature = d.nature;
		if (pokeNature < 0){
			//旧档宠物补一条性格
			pokeNature = PokemonNature.roll().ordinal();
			d.nature = pokeNature;
		}
		mana = Math.max( 0, Math.min( d.mana, manaMax() ) );

		//实体盾牌：按物种建立盾池，并沿用队伍数据里的盾血/碎裂状态（召回不重置）
		initShield( d );
	}

	/** 初始化实体盾牌；该物种没有盾牌（或已被移除）时保持 null。 */
	private void initShield( PokemonMode.PetData d ){
		int max = PetSkillDef.shieldMaxFor( spriteClassName );
		if (max <= 0) return;
		shieldBlockChance = PetSkillDef.shieldBlockChanceFor( spriteClassName );
		shieldRangedReduction = PetSkillDef.shieldRangedReductionFor( spriteClassName );
		shield = new ShieldPool( max );
		if (d != null && d.shieldHp >= 0){
			shield.restoreState( d.shieldHp, d.shieldBroken );
		}
		shieldShatterFx = shield.broken();
	}

	@Override
	public ShieldPool shieldPool(){
		return shield;
	}

	/** 是否有未碎的实体盾牌。 */
	public boolean hasUsableShieldPool(){
		return shield != null && !shield.broken();
	}

	public boolean hasTrait( PetTrait t ){
		return trait1 == t.ordinal() || trait2 == t.ordinal();
	}

	public int manaMax(){
		return 20 + (hasTrait( PetTrait.MAGE ) ? 10 : 0);
	}

	// ==================== 玩家指令：移动落点标记 ====================

	@Override
	public void moveToCell( int cell ){
		super.moveToCell( cell );
		com.shatteredpixel.shatteredpixeldungeon.effects.PetMoveMarker.show( this, cell );
	}

	@Override
	public void followHero(){
		com.shatteredpixel.shatteredpixeldungeon.effects.PetMoveMarker.clear( this );
		super.followHero();
	}

	@Override
	public void targetChar( Char ch ){
		com.shatteredpixel.shatteredpixeldungeon.items.pokemon.PokemonEquipment.commandTarget(this, ch);
		com.shatteredpixel.shatteredpixeldungeon.effects.PetMoveMarker.clear( this );
		super.targetChar( ch );
	}

	/** 是否正在执行「前往指定地点」（抵达/受阻后会自动变成 false）。 */
	public boolean isMovingToDestination(){
		return movingToDefendPos && tempMove;
	}

	public int destinationCell(){
		return defendingPos;
	}

	public int expToNext(){
		return PokemonLevel.expToNext( level );
	}
	private void resolveSpriteClass( String className ){
		if (className == null || className.isEmpty()) return;
		try {
			Class<?> c = Class.forName( className );
			if (CharSprite.class.isAssignableFrom( c )){
				spriteClass = c.asSubclass( CharSprite.class );
			}
		} catch (Exception ignored){
			//贴图类缺失时保留默认外观，读档不失败
		}
	}

	@Override
	public String name(){
		return petName;
	}

	// ==================== 原版战斗链路 + 装备投影 + 特征 ====================

	@Override
	public float speed(){
		float s = super.speed();
		s *= com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RoyalRatRallyBuff.speedMultiplier( this );
		if (trait == PokemonMode.TRAIT_SWIFT) s *= 1.25f;
		if (hasTrait( PetTrait.SLOW )) s *= 0.7f;
		if (com.shatteredpixel.shatteredpixeldungeon.items.pokemon.PokemonEquipment.armor(
				com.shatteredpixel.shatteredpixeldungeon.items.pokemon.ThornshellVest.class)) s *= 0.9f;
		return s;
	}

	@Override
	public int attackSkill( Char target ){
		float acc = baseAcc;
		acc *= com.shatteredpixel.shatteredpixeldungeon.items.pokemon.PokemonEquipment.accuracy(this, target);
		Weapon w = weapon();
		if (w != null){
			acc *= w.ACC;
		}
		acc *= com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BorrowedArmorBuff
				.accuracyMultiplier( this );
		return Math.max( 1, Math.round( acc ) );
	}

	@Override
	public int defenseSkill( Char enemy ){
		return Math.max( 0, Math.round(
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BorrowedArmorBuff
						.evasionFactor( this, baseEva ) ) );
	}

	@Override
	public int damageRoll(){
		int dmg = Random.NormalIntRange( dmgMin, dmgMax );

		//武器投影：伤害区间全额相加
		Weapon w = weapon();
		if (w != null){
			dmg += Math.max( 0, w.damageRoll( this ) );
		}
		//临时穿戴护甲·攻击词条
		dmg += com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BorrowedArmorBuff
				.attackBonus( this );

		//特征·残暴：血量低于 30% 时伤害 +50%
		if (trait == PokemonMode.TRAIT_FRENZY && HP < HT * 0.3f){
			dmg = Math.round( dmg * 1.5f );
		}

		//新特性·大力士：普通攻击与物理技能 +15%
		if (hasTrait( PetTrait.STRONG )){
			dmg = Math.round( dmg * 1.15f );
		}
		//蓄能：充能期间攻击 +10%
		if (chargedTurns > 0){
			dmg = Math.round( dmg * 1.10f );
		}
		return Math.max( 1, Math.round(dmg * com.shatteredpixel.shatteredpixeldungeon.items.pokemon.PokemonEquipment.damage(this)) );
	}

	/** 双钳打击：把一次攻击拆成两段，第二段 50% 伤害 + 50% 攻击特效。 */
	@Override
	public boolean attack( Char enemy, float dmgMulti, float dmgBonus, float accMulti ){
		//排行榜统计：宠物单次最高伤害 = 实际打掉的生命+护盾（含技能附伤/多段攻击合计）
		int before = enemy != null && enemy.isAlive() ? enemy.HP + enemy.shielding() : 0;
		if (holdFire) return false;
		gentleAttack = data != null && data.equipmentState.getBoolean("gentle_powder");
		boolean result;
		try { result = attackInner( enemy, dmgMulti, dmgBonus, accMulti ); }
		finally { gentleAttack = false; }
		com.shatteredpixel.shatteredpixeldungeon.items.pokemon.PokemonEquipment.onAttack(this, enemy, result);
		if (enemy != null && before > 0){
			int after = enemy.isAlive() ? enemy.HP + enemy.shielding() : 0;
			PokemonMode.recordPetDamage( Math.max( 0, before - after ) );
		}
		//手起刀落：宠物击杀时按概率不消耗本次行动
		if (result && enemy != null && !enemy.isAlive()){
			PetTalentSupport.onPetKill( this );
		}
		return result;
	}

	private boolean attackInner( Char enemy, float dmgMulti, float dmgBonus, float accMulti ){
		if (skillReady && readySkill == PokemonMode.SKILL_SPEAR_PIERCE && enemy != null){
			skillReady = false;
			readySkill = PokemonMode.SKILL_NONE;

			//先取身后目标：首击可能击杀并移出关卡
			Char behind = pokeBehind( enemy );
			boolean anyHit = super.attack( enemy, dmgMulti, dmgBonus, accMulti );
			if (behind != null && behind.isAlive()){
				if (super.attack( behind, dmgMulti, dmgBonus, accMulti )) anyHit = true;
			}
			return anyHit;
		}
		if (skillReady && readySkill == PokemonMode.SKILL_DOUBLE_CLAW && enemy != null){
			skillReady = false;
			readySkill = PokemonMode.SKILL_NONE;

			boolean anyHit = super.attack( enemy, dmgMulti, dmgBonus, accMulti );
			if (enemy.isAlive()){
				float prev = attackProcScale;
				attackProcScale = 0.5f;
				try {
					if (super.attack( enemy, dmgMulti * 0.5f, dmgBonus, accMulti )){
						anyHit = true;
					}
				} finally {
					attackProcScale = prev;
				}
			}
			return anyHit;
		}
		return super.attack( enemy, dmgMulti, dmgBonus, accMulti );
	}

	@Override
	public int attackProc( Char enemy, int damage ){
		//特征·毒牙：每次攻击额外 +2 伤害
		if (trait == PokemonMode.TRAIT_VENOM){
			damage += 2;
		}

		//白老鼠被动（与原版 Albino 一致）：命中时 50% 施加 2~3 回合流血
		if (PetSkillDef.isAlbino( spriteClassName ) && damage > 0 && Random.Int( 2 ) == 0){
			Buff.affect( enemy, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding.class )
					.set( Random.NormalFloat( 2, 3 ) );
		}

		//主动技能结算（下一次攻击生效）
		if (skillReady){
			int id = readySkill;
			skillReady = false;
			readySkill = PokemonMode.SKILL_NONE;

			if (id == PokemonMode.SKILL_CHARGE){
				//冲撞：基础攻击照常，额外 50% 段吃技能增幅/技能抗性
				int extra = Math.round( damage * 0.5f );
				damage += PokemonCombat.skillDamage( this, enemy, extra );
			} else if (id == PokemonMode.SKILL_VENOM){
				damage += PokemonCombat.skillDamage( this, enemy, 4 );
			} else if (id == PokemonMode.SKILL_HARDEN){
				hardenTurns = 2;
			} else if (id == PokemonMode.SKILL_BITE){
				//啃咬：普通系技能，不参与属性克制
				int bonus = 1 + Math.round( level * 0.45f );
				damage += PokemonCombat.skillDamage( this, enemy, bonus );
				if (Random.Float() < 0.10f){
					PetBleed bleed = Buff.affect( enemy, PetBleed.class );
					bleed.scaleDuration( PokemonCombat.debuffDurationFactor( enemy, PetBleed.class ) );
				}
			} else if (id == PokemonMode.SKILL_STRONG_BITE){
				//白鼠啃咬：普通系，50% 流血
				int bonus = 1 + Math.round( level * 0.7f );
				damage += PokemonCombat.skillDamage( this, enemy, bonus );
				if (Random.Float() < 0.50f){
					PetBleed bleed = Buff.affect( enemy, PetBleed.class );
					bleed.scaleDuration( PokemonCombat.debuffDurationFactor( enemy, PetBleed.class ) );
				}
			} else if (id == PokemonMode.SKILL_POISON_INJECT){
				//毒液注射：只有这段毒素技能伤害吃属性克制倍率
				int base = Random.NormalIntRange( 1, 3 );
				float mul = PetElement.skillDamageMultiplier( PetElement.POISON, PetElement.ofChar( enemy ) );
				int bonus = Math.max( 1, Math.round( base * mul ) );
				damage += PokemonCombat.skillDamage( this, enemy, bonus );
				if (Random.Float() < 0.5f){
					Buff.affect( enemy, Poison.class ).set( 2f
							* PokemonCombat.debuffDurationFactor( enemy, Poison.class ) );
				}
				if (mul > 1f) showPetTag( "克制!" );
				else if (mul < 1f) showPetTag( "抵抗…" );
			}
		}

		//重金打击 / 燃盾打击：命中时结算 3 回合内的一次性附伤
		damage = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PokeStrikeBuff
				.proc( this, enemy, damage );
		//迅捷步伐：命中回血
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SwiftStepBuff.onHit( this );

		return damage;
	}

	@Override
	public int drRoll(){
		int bonus = stoneGargoyleBonus();
		int dr = Random.NormalIntRange( drMin + bonus, drMax + bonus );

		//护甲投影
		Armor a = armor();
		if (a != null){
			dr += Random.NormalIntRange( a.DRMin(), a.DRMax() );
			dr += com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BorrowedArmorBuff
					.affix( this, com.shatteredpixel.shatteredpixeldungeon.items.affix.Affix.DEFENSE );
		}

		//特征·厚皮
		if (trait == PokemonMode.TRAIT_TOUGH){
			dr += 2;
		}

		//技能·硬化
		if (hardenTurns > 0){
			dr += 5;
		}
		return Math.max( 0, dr );
	}

	/** 面板/技能使用的最大防御（不含随机掷点）。 */
	public int maxDefense(){
		int dr = drMax + stoneGargoyleBonus();
		Armor a = armor();
		if (a != null){
			dr += Math.max( 0, a.DRMax() );
			dr += com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BorrowedArmorBuff
					.affix( this, com.shatteredpixel.shatteredpixeldungeon.items.affix.Affix.DEFENSE );
		}
		if (trait == PokemonMode.TRAIT_TOUGH) dr += 2;
		if (hardenTurns > 0) dr += 5;
		return Math.max( 0, dr );
	}

	@Override
	public float attackDelay(){
		float delay = baseDelay;
		Weapon w = weapon();
		if (w != null){
			delay *= w.DLY;
		}
		if (hasTrait( PetTrait.SLOW )){
			delay *= 1.25f;   //攻速 -20% = 间隔 ×1.25
		}
		if (chargedTurns > 0){
			delay /= 1.3f;    //充能：攻速 +30%
		}
		//宝可梦模式·性格攻速
		delay *= PokemonCombat.attackDelayMultiplier( this );
		return Math.max( 0.5f, Math.min( 2f, delay ) );
	}

	/** Buff 免疫：免毒 / 不眠 / 迟钝（魅惑、嘲讽、恐惧）/ 闪火（灼烧）。 */
	public boolean blocksBuff( Class<? extends Buff> buff ){
		if (hasTrait( PetTrait.POISON_IMMUNE ) && buff == Poison.class) return true;
		if (hasTrait( PetTrait.SLEEP_IMMUNE ) && buff == Sleep.class) return true;
		if (hasTrait( PetTrait.SLOW )
				&& (buff == Charm.class || buff == Amok.class || buff == Terror.class)) return true;
		if (hasTrait( PetTrait.FIRE_GUARD ) && buff == Burning.class) return true;
		return false;
	}

	/** 孢子特性：不受毒雾（含自身散发的）影响。 */
	@Override
	public boolean isImmune( Class effect ){
		if (effect != null && hasTrait( PetTrait.SPORE )
				&& ToxicGas.class.isAssignableFrom( effect )){
			return true;
		}
		return super.isImmune( effect );
	}

	private int waterShieldMax(){
		return 8 + Math.round( HT * 0.15f );
	}

	public void tickStandardTime(){
		refreshPlayerHpBonus();
		com.shatteredpixel.shatteredpixeldungeon.items.pokemon.PokemonEquipment.tickPet(this);
		if (pokePermafrostCd > 0) pokePermafrostCd--;
		if (intimidateCd > 0) intimidateCd--;
		//蓝量恢复：5 回合 +1；法师 4 回合 +1（近似 +10% 回复）
		manaTick++;
		int regen = PokemonCombat.manaRegenInterval( this, hasTrait( PetTrait.MAGE ) ? 4 : 5 );
		if (manaTick >= regen){
			manaTick = 0;
			if (mana < manaMax()) mana++;
		}

		if (chargedTurns > 0) chargedTurns--;
		if (fireEmpowerTurns > 0) fireEmpowerTurns--;
		if (sporeCooldown > 0) sporeCooldown--;
		if (skillCd > 0) skillCd--;
		if (skillCd2 > 0) skillCd2--;
		if (skillCd3 > 0) skillCd3--;
		if (hardenTurns > 0) hardenTurns--;
		if (shieldTransferCd > 0) shieldTransferCd--;

		//随遇而安：场上也能自然恢复，但效率为精灵球内的 50%。
		if (hasTrait( PetTrait.ADAPTABLE ) && HP > 0 && HP < HT && data != null){
			int interval = Math.max( 1, PokemonMode.ballHealInterval() * 2 );
			data.ballHealDepth++;
			if (data.ballHealDepth >= interval){
				data.ballHealDepth = 0;
				HP = Math.min( HT, HP + 1 );
			}
		}

		//初始伙伴：第一层、精灵球外脱战时每回合恢复 1 点生命（限一层）
		if (HP > 0 && HP < HT && PokemonMode.starterRegenAllowed( this )){
			HP = Math.min( HT, HP + 1 );
		}

		//铁血意志/钢铁意志：宠物血量低于 50% 时获得宠物版护盾
		PetTalentSupport.tickPet( this );

		syncData();
	}

	private void refreshPlayerHpBonus(){
		int current = PokemonMode.petHpBonus();
		if (current == playerHpBonus) return;
		int delta = current - playerHpBonus;
		playerHpBonus = current;
		HT = Math.max( 1, HT + delta );
		HP = Math.max( 0, Math.min( HT, HP + delta ) );
	}

	public void setCaptureOrders(boolean stop, boolean leaveOne){
		holdFire = stop;
		leaveOneHp = leaveOne;
		attacksAutomatically = !stop;
		followHero();
		syncData();
	}

	public void storeBenchState(Bundle state){
		state.put("charged", chargedTurns);
		state.put("fire", fireEmpowerTurns);
		state.put("water", waterShield);
		state.put("spore", sporeCooldown);
		state.put("harden", hardenTurns);
		state.put("intimidate", intimidateDone);
	}

	public void addTerrainShield(int amount){
		waterShield = Math.max(0, Math.min(waterShieldMax(), waterShield + amount));
	}

	public void restoreBenchState(Bundle state){
		chargedTurns = state.getInt("charged");
		fireEmpowerTurns = state.getInt("fire");
		waterShield = state.getInt("water");
		sporeCooldown = state.getInt("spore");
		hardenTurns = state.getInt("harden");
		intimidateDone = state.getBoolean("intimidate");
	}

	@Override
	protected Char chooseEnemy(){
		return holdFire ? null : super.chooseEnemy();
	}

	@Override
	protected boolean canAttack(Char enemy){
		return !holdFire && super.canAttack(enemy);
	}

	/** 自动技能：每 4 回合一次，敌人在身边时触发，下一次攻击生效。 */
	@Override
	protected boolean act(){
		//读档后 data 可能还没接上：先按 uid/槽位补绑，后续回写才不会丢
		if (data == null) PokemonMode.bindData( this );
		//移动指令标记：读档/场景重建后补回
		if (isMovingToDestination()){
			com.shatteredpixel.shatteredpixeldungeon.effects.PetMoveMarker.ensure( this, destinationCell() );
		}
		//永冻深冰：冰冻期间跳过行动
		if (buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PermafrostBuff.class ) != null){
			spend( TICK );
			return true;
		}
				//永冻深冰：血量低于 50% 且冷却好 → 自我冰冻
		if (pokePassive == PokemonMode.PASSIVE_PERMAFROST && HT > 0 && HP < HT * 0.5f
				&& pokePermafrostCd <= 0
				&& buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PermafrostBuff.class ) == null){
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PermafrostBuff.apply( this, level );
			showPetTag( "永冻!" );
			spend( TICK );
			return true;
		}
		//宠物与玩家同口径驱散黑雾（半径 = 英雄视野，不再固定 2 格）
		PokemonMode.revealAround( this, PokemonMode.petRevealRadius() );
		if (enemyTarget() == null) pokeFocusStacks = 0;


		//蓄水：水面 +1 盾，离水 -2 盾
		if (hasTrait( PetTrait.WATER_GUARD ) && Dungeon.level != null){
			if (Dungeon.level.water[pos]){
				waterShield = Math.min( waterShieldMax(), waterShield + 1 );
			} else {
				waterShield = Math.max( 0, waterShield - 2 );
			}
		}

		//恐吓：进入战斗时 3 格内敌人虚弱 2 回合
		if (hasTrait( PetTrait.INTIMIDATE )){
			if (enemy == null || !enemy.isAlive()){
				intimidateDone = false;
			} else if (!intimidateDone && intimidateCd <= 0){
				intimidateCd = 10;
				intimidateDone = true;
				if (Dungeon.level != null){
					for (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m : Dungeon.level.mobs){
						if (m.alignment == Char.Alignment.ENEMY && m.isAlive()
								&& Dungeon.level.distance( pos, m.pos ) <= 3){
							Buff.affect( m, Weakness.class, 2f );
						}
					}
				}
				showPetTag( "恐吓!" );
			}
		}


		//实体盾牌：读档/生成后补切无盾外观；旧档遗留的 GnollEnergyShieldBuff 护盾一并清掉，
		//统一走 ShieldPool 盾牌血池，不再用护盾 Buff 冒充盾牌
		if (shield != null){
			syncShieldVisual();
			if (!legacyShieldCleared){
				legacyShieldCleared = true;
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GnollEnergyShieldBuff legacyShield =
						buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GnollEnergyShieldBuff.class );
				if (legacyShield != null) legacyShield.detach();
			}
		}

		//豺狼重盾手：基础被动与野怪一致——发现敌人后发放 12 点护盾，脱战重置
		if (PetSkillDef.isShieldBearer( spriteClassName )){
			if (enemyTarget() == null || !enemyTarget().isAlive()){
				//脱战才允许下次重新发盾；战斗中换宠不会重置
				if (shieldPassiveGranted){
					shieldPassiveGranted = false;
					syncData();
				}
			} else if (!shieldPassiveGranted
					&& com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff
							.totalShielding( this ) <= 0){
				shieldPassiveGranted = true;
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff
						.affect( this, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GnollEnergyShieldBuff.class )
						.setValue( 12 );
				showPetTag( "护盾!" );
				syncData();
			}
		}

		//自动释放技能：仅当设置「宠物自动释放技能」开启时生效（默认关闭 = 只由玩家点击技能键）
		if (com.shatteredpixel.shatteredpixeldungeon.SPDSettings.petAutoSkill()
				&& !holdFire && !skillReady && Dungeon.level != null
				&& enemyTarget() != null && enemyTarget().isAlive()){
			for (int slot = 0; slot < 3; slot++){
				int id = skillAt( slot );
				PetSkillDef auto = PetSkillDef.of( id );
				if (auto.id == PokemonMode.SKILL_NONE || auto.passive) continue;
				//旧的瞬发强化（树肤/硬化）仍交给玩家判断时机；新技能 10~14 允许自动释放
				if (auto.instant && auto.id < PokemonMode.SKILL_DISTURB) continue;

				boolean readyToCast;
				if (auto.instant){
					//瞬发技能：有范围要求的必须等敌人进入范围
					readyToCast = auto.range <= 0
							|| PetSkillEffects.nearestEnemy( this, auto.range ) != null;
				} else {
					//“下一次攻击”类仍然只在贴身时自动开
					readyToCast = enemy != null && enemy.isAlive()
							&& Dungeon.level.adjacent( pos, enemy.pos );
				}
				if (!readyToCast) continue;
				if (mana < PokemonCombat.manaCost(this, auto.manaCost) || skillCdAt( slot ) > 0) continue;

				//施法动画期间不进行普通攻击：本回合只用于施法
				if (activateSkill( slot )){
					spend( attackDelay() );
					return true;
				}
			}
		}

		//3 级被动·护盾转移：把护盾转给 4 格内没有护盾的友军（含玩家）
		if (pokePassive == PokemonMode.PASSIVE_SHIELD_TRANSFER
				&& shieldTransferCd <= 0
				&& PetSkillEffects.autoTransferShield( this, 4 )){
			shieldTransferCd = 10;
			syncData();
		}

		boolean acted = super.act();
		//手起刀落：本次击杀触发 → 退回本次行动消耗的回合，实现“不消耗回合”
		if (freeAct){
			freeAct = false;
			spend( -attackDelay() );
			showPetTag( "再动!" );
		}
		return acted;
	}

	/** 技能槽：0/1/2。 */
	public int skillAt( int slot ){
		if (slot == 0) return skill;
		if (slot == 1) return skill2;
		if (slot == 2) return skill3;
		return PokemonMode.SKILL_NONE;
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

	/** 供 Buff 结束时同步冷却到队伍数据。 */
	public void syncSkillCooldowns(){
		syncData();
	}

	public String skillName(){
		return PetSkillDef.nameOf( skill );
	}

	/** 啃咬的“下一击必中”标记：由 Char.attack 消费一次。 */
	public boolean consumeGuaranteedHit(){
		boolean b = guaranteedNextHit;
		guaranteedNextHit = false;
		return b;
	}

	/** 技能键点击：按槽位读取耗蓝/冷却。 */
	public boolean activateSkill(){
		return activateSkill( 0 );
	}

	public boolean activateSkill( int slot ){
		return activateSkill( slot, -1 );
	}

	public boolean activateSkill( int slot, int targetCell ){
		int id = skillAt( slot );
		if (holdFire || leaveOneHp) return false;
		if (id == PokemonMode.SKILL_NONE) return false;
		PetSkillDef def = PetSkillDef.of( id );
		if (id == PokemonMode.SKILL_FLY_SPEED
				&& buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlySpeedBuff.class ) != null) return false;
		if (id == PokemonMode.SKILL_FROST_FIELD
				&& buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FrostFieldBuff.class ) != null) return false;
		if (skillCdAt( slot ) > 0) return false;
		if (skillReady) return false;
		if (!PetSkillEffects.canCast( this, id, level )) return false;
		int cost = PokemonCombat.manaCost( this, def.manaCost );
		if (mana < cost) return false;

		mana -= cost;
		if (!def.cooldownAfter){
			setSkillCd( slot, PokemonCombat.skillCooldown( this, def.cooldown ) );
		}
		castingSlot = slot;
		pendingSkillTarget = targetCell;
		if (def.instant){
			final int skillId = id;
			com.shatteredpixel.shatteredpixeldungeon.effects.PetSkillCastFx.play( this, id,
					new com.watabou.utils.Callback(){
						@Override
						public void call(){
							castInstant( skillId );
						}
					} );
		} else {
			readySkill = id;
			skillReady = true;
			if (id == PokemonMode.SKILL_BITE || id == PokemonMode.SKILL_STRONG_BITE){
				guaranteedNextHit = true;
			}
			showPetTag( def.cn + "!" );
			com.shatteredpixel.shatteredpixeldungeon.effects.PetSkillCastFx.play( this, id, null );
		}
		syncData();
		return true;
	}

	private void castInstant( int id ){
		if (!isAlive()) return;
		if (id == PokemonMode.SKILL_SHELL_DEFENSE){
			int armor = Random.NormalIntRange( 1, 2 ) + level;
			Buff.affect( this, Barkskin.class ).set( armor, 3 );
			showPetTag( "树肤!" );
		} else if (id == PokemonMode.SKILL_SNOW_HARDEN){
			HardenArmor.apply( this, 2 + level, 3 );
			if (Dungeon.level != null && pos >= 0 && pos < Dungeon.level.length()
					&& Dungeon.level.water[pos]){
				int shield = 2 + Math.round( level * 0.7f );
				TimedBarrier.apply( this, shield, 2 );
			}
			showPetTag( "硬化!" );
		} else if (id == PokemonMode.SKILL_DISTURB){
			PetSkillEffects.disturb( this );
			showPetTag( "扰乱!" );
		} else if (id == PokemonMode.SKILL_FLY_SPEED){
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlySpeedBuff.apply( this, castingSlot );
			showPetTag( "加速!" );
		} else if (id == PokemonMode.SKILL_SLAM){
			PetSkillEffects.slam( this, level );
		} else if (id == PokemonMode.SKILL_SLIME_CHARGE){
			PetSkillEffects.charge( this, level );
		} else if (id == PokemonMode.SKILL_FROST_FIELD){
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FrostFieldBuff
					.apply( this, level, castingSlot );
			if (pokePassive == PokemonMode.PASSIVE_FROST_ARMOR){
				HardenArmor.apply( this, 3, 3 );
			}
			showPetTag( "冰霜场!" );
		} else if (id == PokemonMode.SKILL_SWIFT_STEP){
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SwiftStepBuff.apply( this );
			showPetTag( "迅捷!" );
		} else if (id == PokemonMode.SKILL_METAL_STRIKE){
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PokeStrikeBuff
					.metalStrike( this, level );
			showPetTag( "重金!" );
		} else if (id == PokemonMode.SKILL_SHIELD_REBUILD){
			if (!PetSkillEffects.hasUsableShield( this )){
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff
						.affect( this, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GnollEnergyShieldBuff.class )
						.setValue( 12 );
				showPetTag( "护盾!" );
			}
		} else if (id == PokemonMode.SKILL_SHIELD_BURN){
			int cost = PetSkillEffects.shieldBurnCost( level );
			if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff
					.totalShielding( this ) >= cost){
				int consumed = PetSkillEffects.consumeShield( this, cost );
				if (consumed > 0){
					com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PokeStrikeBuff
							.shieldBurn( this, consumed );
					showPetTag( "燃盾!" );
				}
			}
		} else if (id == PokemonMode.SKILL_FLURRY){
			Char target = PetSkillEffects.nearestEnemy( this, 1 );
			if (target != null) PetSkillEffects.flurry( this, target );
		} else if (id == PokemonMode.SKILL_SHIELD_BASH){
			if (PetSkillEffects.hasUsableShield( this )){
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBashStanceBuff
						.apply( this );
				showPetTag( "盾击!" );
			}
		} else if (id == PokemonMode.SKILL_VIGOR){
			PetSkillEffects.vigor( this, castingSlot );
		} else if (id == PokemonMode.SKILL_MIND_DISRUPT){
			PetSkillEffects.mindDisrupt( this );
		} else if (id == PokemonMode.SKILL_WEAR_ARMOR){
			PetSkillEffects.wearArmor( this );
		} else if (id == PokemonMode.SKILL_MUD_SPIT){
			PetSkillEffects.mudSpit( this, level );
		} else if (id == PokemonMode.SKILL_EARTH_STRIKE){
			PetSkillEffects.earthStrike( this, level );
		} else if (id == PokemonMode.SKILL_GIANT_SLAM){
			PetSkillEffects.giantSlam( this, level, pendingSkillTarget, castingSlot );
		} else if (id == PokemonMode.SKILL_RAT_KING_RALLY){
			PetSkillEffects.ratKingRally( this );
		} else if (id == PokemonMode.SKILL_RAT_REINFORCE){
			PetSkillEffects.ratReinforce( this, castingSlot );
		} else if (id == PokemonMode.SKILL_BONE_DUST){
			PetSkillEffects.boneDust( this, level );
		} else if (id == PokemonMode.SKILL_SEDUCTIVE){
			PetSkillEffects.seductive( this );
		} else if (id == PokemonMode.SKILL_CHAIN_PULL){
			PetSkillEffects.chainPull( this, pendingSkillTarget );
		} else if (id == PokemonMode.SKILL_CHAIN_LINK){
			PetSkillEffects.chainLink( this, pendingSkillTarget, level, castingSlot );
		} else if (id == PokemonMode.SKILL_GOLD_STRIKE){
			PetSkillEffects.goldStrike( this, level );
		}
		pendingSkillTarget = -1;
	}

	public String skillDisplayName(){
		return PetSkillDef.nameOf( skillReady ? readySkill : skill );
	}

	@Override
	public void damage( int dmg, Object src ){
		if (dmg <= 0){
			super.damage( dmg, src );
			syncData();
			return;
		}

		//实体盾牌：远程弹道先按物种比例扣盾（在特性减伤之前结算，与原版持盾怪一致）
		dmg = reduceRangedByShield( dmg, src );

		PetElement elem = PetDamageTags.elementOf( src );
		int raw = dmg;

		//元素防御：减伤 40%
		if (hasTrait( PetTrait.WATER_GUARD ) && elem == PetElement.WATER){
			dmg = Math.max( 1, Math.round( dmg * 0.6f ) );
		}
		if (hasTrait( PetTrait.CHARGE_GUARD ) && elem == PetElement.ELECTRIC){
			dmg = Math.max( 1, Math.round( dmg * 0.6f ) );
			chargedTurns = 6;
			mana = Math.min( manaMax(), mana + Math.max( 1, Math.round( dmg * 1.2f ) ) );
			showPetTag( "充能!" );
		}
		if (hasTrait( PetTrait.FIRE_GUARD ) && elem == PetElement.FIRE){
			dmg = Math.max( 1, Math.round( dmg * 0.6f ) );
			fireEmpowerTurns = 6;
			showPetTag( "闪火!" );
		}

		//柔软：单次物理伤害 >10 时减免 6
		if (hasTrait( PetTrait.SOFT ) && elem == PetElement.NORMAL && raw > 10){
			dmg = Math.max( 1, dmg - 6 );
		}

		//蓄水护盾吸收
		if (waterShield > 0 && dmg > 0){
			int absorb = Math.min( waterShield, dmg );
			waterShield -= absorb;
			dmg -= absorb;
			if (absorb > 0) showPetTag( "盾-" + absorb );
		}

		//孢子：受伤后 1 格毒雾
		if (!holdFire && hasTrait( PetTrait.SPORE ) && sporeCooldown <= 0){
			sporeCooldown = 2;
			seedSpore();
		}

		//静电：25% 概率十字闪电链
		if (!holdFire && hasTrait( PetTrait.STATIC ) && Random.Float() < 0.25f){
			staticChain();
		}

		//钢铁之胃：进食后的免疫期内，宠物受伤与英雄同口径减免（+1 减 75%，+2 免伤）
		if (buff( com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.WarriorFoodImmunity.class ) != null
				&& Dungeon.hero != null){
			int stomachPts = Dungeon.hero.pointsInTalent(
					com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.IRON_STOMACH );
			if (stomachPts >= 2) dmg = 0;
			else if (stomachPts == 1) dmg = Math.max( 0, Math.round( dmg / 4f ) );
		}

		com.shatteredpixel.shatteredpixeldungeon.items.pokemon.PokemonEquipment.onDamage(this, dmg, src);
		super.damage( dmg, src );
		syncData();
		if (rescuePending && isAlive()){
			rescuePending = false;
			PokemonMode.recallPet(this);
		}
	}

	private void seedSpore(){
		if (Dungeon.level == null) return;
		Blob.seed( pos, 3, ToxicGas.class );
		for (int i : PathFinder.NEIGHBOURS8){
			int c = pos + i;
			if (c >= 0 && c < Dungeon.level.length() && Dungeon.level.passable[c]){
				Blob.seed( c, 2, ToxicGas.class );
			}
		}
	}

	private void staticChain(){
		if (Dungeon.level == null) return;
		int w = Dungeon.level.width();
		int[] cells = new int[]{ pos, pos - 1, pos + 1, pos - w, pos + w };
		for (int c : cells){
			if (c < 0 || c >= Dungeon.level.length()) continue;
			Char ch = Actor.findChar( c );
			if (ch != null && ch.alignment == Char.Alignment.ENEMY && ch.isAlive()){
				if (sprite != null && sprite.parent != null){
					sprite.parent.add( new Lightning( pos, c, null ) );
				}
				int before = ch.HP + ch.shielding();
				ch.damage( Random.NormalIntRange( 3, 7 ) + level, this );
				PokemonMode.recordPetDamage( Math.max( 0, before - (ch.HP + ch.shielding()) ) );
			}
		}
	}

	/** 击杀获得经验：普通 1 条特性的宠物也能升级；静电伤害使用等级。 */
	public void gainExp( int amount ){
		if (amount <= 0) return;
		exp += amount;
		int levelsGained = 0;
		while (level < PokemonLevel.MAX_LEVEL && exp >= expToNext()){
			exp -= expToNext();
			PetGrowth.levelUp(this);
			levelsGained++;
			//等级解锁不止 3 级：巨型史莱姆/骷髅/监狱守卫在 5 级，皇家老鼠守卫在 10 级继续补技能。
			refreshSpeciesSkills();
			showPetTag( "Lv." + level );
		}
		if (levelsGained > 0){
			com.shatteredpixel.shatteredpixeldungeon.effects.PetLevelUpFx.play( this, levelsGained );
		}
		syncData();
	}

	/** 3 级解锁：按物种/分支补上技能槽与被动。 */
	private void refreshSpeciesSkills(){
		String species = spriteClassName == null ? "" : spriteClassName;
		if (pokeVariant < 0 && PetSkillDef.needsVariant( species )){
			pokeVariant = PetSkillDef.rollVariant();
		}
		if (PetSkillDef.needsVariant( species )
				|| species.toLowerCase().contains( "frostslime" )
				|| PetSkillDef.hasSpeciesSkills( species )){
			int[] skills = PetSkillDef.skillsFor( species, pokeVariant, level );
			skill = skills[0];
			skill2 = skills[1];
			skill3 = skills.length > 2 ? skills[2] : PokemonMode.SKILL_NONE;
		}
		int passive = PetSkillDef.passiveFor( species, pokeVariant, level );
		if (passive != PokemonMode.PASSIVE_NONE){
			pokePassive = passive;
		}
	}

	private void syncData(){
		if (data == null) data = PokemonMode.bindData( this );
		if (data == null) return;
		if (petUid == 0) petUid = data.ensureUid();
		data.uid = petUid;
		data.variant = pokeVariant;
		data.passive = pokePassive;
		data.permafrostCd = Math.max( 0, pokePermafrostCd );
		data.shieldTransferCd = Math.max( 0, shieldTransferCd );
		data.speciesShieldGiven = speciesShieldGiven;
		data.shieldPassiveDone = shieldPassiveGranted;
		if (shield != null){
			data.shieldHp = shield.hp();
			data.shieldBroken = shield.broken();
		}
		//临时生命不计入队伍基础生命上限（收球/存档后按真实上限恢复）
		int baseMax = Math.max( 1, HT - playerHpBonus - com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TempHpBuff
				.bonus( this ) );
		data.hpMax = baseMax;
		data.hp = Math.max( 0, Math.min( HP - playerHpBonus, baseMax ) );
		//仍能执行 act()/受伤结算 = 存活；基础 HP 为 0 只是被玩家加成抵消，不是阵亡。
		data.down = false;
		data.dmgMin = dmgMin;
		data.dmgMax = dmgMax;
		data.acc = baseAcc;
		data.eva = baseEva;
		data.drMin = drMin;
		data.drMax = drMax;
		data.level = level;
		data.exp = exp;
		data.baseHp = baseHp;
		data.nature = pokeNature;
		data.mana = mana;
		data.skill = skill;
		data.skill2 = skill2;
		data.skill3 = skill3;
		data.skillCd = Math.max( 0, skillCd );
		data.skillCd2 = Math.max( 0, skillCd2 );
		data.skillCd3 = Math.max( 0, skillCd3 );
		data.ironWillCd = Math.max( 0, ironWillCd );
		data.readySkill = skillReady ? readySkill : PokemonMode.SKILL_NONE;
		data.manaTick = manaTick;
		data.intimidateCd = intimidateCd;
		data.holdFire = holdFire;
		data.leaveOneHp = leaveOneHp;
	}

	private Weapon weapon(){
		if (Dungeon.hero == null || Dungeon.hero.belongings == null) return null;
		Object w = Dungeon.hero.belongings.weapon;
		if (w != null && com.shatteredpixel.shatteredpixeldungeon.items.PokemonWeaponPolicy.blocked(w.getClass())) return null;
		return w instanceof Weapon ? (Weapon)w : null;
	}

	private Armor armor(){
		Armor borrowed = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BorrowedArmorBuff
				.armorOf( this );
		if (borrowed != null) return borrowed;
		return Dungeon.hero != null && Dungeon.hero.belongings != null
				? Dungeon.hero.belongings.armor() : null;
	}

	/** 当前有多少敌人正在索敌该宠物。 */
	private int stoneGargoyleBonus(){
		if (!hasTrait( PetTrait.STONE_GARGOYLE ) || Dungeon.level == null) return 0;
		int count = 0;
		for (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob : Dungeon.level.mobs){
			if (mob != this && mob.isAlive() && mob.alignment == Char.Alignment.ENEMY
					&& mob.enemyTarget() == this) count++;
		}
		return count;
	}

	/** 写回队伍数据时扣除的玩家生命加成。 */
	public int playerHpBonus(){
		return playerHpBonus;
	}

	/** 临时穿戴护甲：刻印在受击时生效（与 ArmoredStatue 同口径）。 */
	@Override
	public int defenseProc( Char enemy, int damage ){
		//实体盾牌：近战命中先扣盾血并完全格挡，HP 不掉（原版 ShieldPool 口径）
		if (tryShieldBlockMelee( enemy, damage )) return 0;
		damage = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BorrowedArmorBuff
				.proc( this, enemy, damage );
		return super.defenseProc( enemy, damage );
	}

	/** 近战盾牌格挡；返回 true 表示本次伤害已被盾牌完全挡下。 */
	private boolean tryShieldBlockMelee( Char attacker, int damage ){
		if (shield == null || shield.broken() || damage <= 0 || !enemySeen) return false;
		if (ShieldPool.isRangedPhysicalHit( attacker )) return false;
		if (Random.Float() >= shieldBlockChance) return false;

		shield.absorbMelee( damage, attacker );
		if (sprite != null) sprite.showStatus( CharSprite.NEUTRAL, "格挡" );
		checkShieldShatter();
		//盾击防反：完全格挡时 damage() 不会执行，必须在这里结算
		PetSkillEffects.shieldBashCounter( this, attacker );
		syncData();
		return true;
	}

	private int reduceRangedByShield( int dmg, Object src ){
		if (shield == null || shield.broken() || !enemySeen || dmg <= 0) return dmg;
		if (!ShieldPool.isRangedPhysicalHit( src )) return dmg;

		com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon missile =
				ShieldPool.rangedMissile( src );
		if (ShieldPool.missilePierceCapable( missile )) return dmg;

		//开天双刃巨斧：先对盾固定伤害；盾存活则本次伤害全额扣盾
		if (missile instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SkySplitterAxe){
			boolean alive = shield.applyFlatShieldDamage(
					com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SkySplitterAxe.FLAT_SHIELD_DAMAGE );
			if (sprite != null) sprite.showStatus( CharSprite.NEUTRAL, "格挡" );
			checkShieldShatter();
			if (alive){
				shield.absorbMelee( dmg, src );
				checkShieldShatter();
				syncData();
				return 0;
			}
			syncData();
			return dmg;
		}

		float ratio = ShieldPool.adjustRatio( shieldRangedReduction, missile );
		int absorbed = Math.max( 1, Math.round( dmg * ratio ) );
		shield.absorbRangedRatio( dmg, ratio );
		if (sprite != null) sprite.showStatus( CharSprite.NEUTRAL, "格挡" );
		checkShieldShatter();
		syncData();
		return Math.max( 0, dmg - absorbed );
	}

	/** 碎盾：切换外观、播碎裂反馈、写回队伍数据（只触发一次）。 */
	private void checkShieldShatter(){
		if (shield == null || !shield.broken() || shieldShatterFx) return;
		shieldShatterFx = true;
		if (sprite != null){
			sprite.showStatus( CharSprite.WARNING, "盾碎!" );
			breakShieldVisual();
		}
		if (Dungeon.level != null && Dungeon.level.heroFOV[pos]){
			com.watabou.noosa.audio.Sample.INSTANCE.play(
					com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.SHATTER );
			com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w( name() + " 的盾牌碎了！" );
		}
		syncData();
	}

	/** 盾怪精灵统一提供 breakShield()，反射调用切到无盾外观。 */
	private void breakShieldVisual(){
		if (sprite == null) return;
		try {
			sprite.getClass().getMethod( "breakShield" ).invoke( sprite );
		} catch (Exception ignored){
		}
	}

	/** 读档/生成后：已碎的盾牌补切无盾外观（不重复播碎裂演出）。 */
	private void syncShieldVisual(){
		if (shieldVisualSynced || shield == null || sprite == null) return;
		shieldVisualSynced = true;
		if (shield.broken()) breakShieldVisual();
	}

	/**
	 * 临时穿戴护甲：刻印等级只认「借来的护甲」。
	 * 旧实现还叠加 super.glyphLevel()——英雄开保护光环（AuraOfProtection）时，
	 * 光环会把英雄护甲刻印共享给附近友军，宠物会因此吃到「涌流 Flow（水上加速）」
	 * 与「沉重 Bulk（门格减速）」。宠物装备投影按设计只取 DR/词条，不共享刻印。
	 */
	@Override
	public int glyphLevel( Class<? extends Armor.Glyph> cls ){
		return com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BorrowedArmorBuff
				.glyphLevel( this, cls );
	}

	/**
	 * 宠物不继承「大型」属性：ChampionEnemy.Giant 等来源会经 Char.properties() 动态加入
	 * Property.LARGE，导致宠物过门/走窄道被当成大体型单位。宠物始终保持普通体型。
	 */
	@Override
	public java.util.HashSet<Property> properties(){
		java.util.HashSet<Property> props = super.properties();
		props.remove( Property.LARGE );
		return props;
	}

	// ==================== 死亡 / 退场 ====================

	/** 已处理过死亡：Char.damage() 会先把 HP 归零再调 die()，这里兜住重复调用。 */
	private boolean deathHandled = false;

	/** 宠物死亡：不进入 Mob.die() 的主线结算。 */
	@Override
	public void die( Object cause ){
		//2026-11-10 修复：不能再用 isAlive() 做守卫 —— Char.damage() 先把 HP 置 0 才调用 die()，
		//isAlive() 此时恒为 false，原守卫会让整个死亡分支直接 return：
		//宠物尸体留在场上、队伍槽位不释放、背包里也不会出现装着它的驯兽球。
		if (deathHandled) return;
		deathHandled = true;

		//死亡是「临时借出物」的出口：护甲/永冻/临时生命必须立即释放，
		//否则玩家装备会锁在已销毁宠物的 Buff 里，直到自然计时结束
		releaseTempBorrowed();

		HP = 0;
		if (sprite != null){
			sprite.die();
		}
		destroy();
		if (Dungeon.level != null){
			Dungeon.level.mobs.remove( this );
		}
		if (PokemonMode.selectedPet == this){
			PokemonMode.clearSelection();
		}
		com.shatteredpixel.shatteredpixeldungeon.effects.PetMoveMarker.clear( this );
		PokemonMode.onPetDeath( this );
	}

	/** 被换下时静默退场（血量/蓝量已写回队伍数据）。 */
	public void dismiss(){
		//收回/换下：借来的护甲立即归还，永冻打断，临时生命不带进球里；
		//实体盾牌保留当前盾血/碎裂状态（召回不重置，下次出战继续）
		releaseTempBorrowed();
		syncData();
		if (data != null) PetState.capture(this, data);
		if (data == null) data = PokemonMode.bindData( this );
		if (data != null){
			data.hp = Math.max( 0, HP - playerHpBonus );
			data.down = false;
			data.mana = Math.max( 0, Math.min( manaMax(), mana ) );
			data.skillCd = Math.max( 0, skillCd );
			data.skillCd2 = Math.max( 0, skillCd2 );
			data.skillCd3 = Math.max( 0, skillCd3 );
			data.shieldTransferCd = Math.max( 0, shieldTransferCd );
			data.speciesShieldGiven = speciesShieldGiven;
			data.shieldPassiveDone = shieldPassiveGranted;
			if (shield != null){
				data.shieldHp = shield.hp();
				data.shieldBroken = shield.broken();
			}
		}
		if (PokemonMode.selectedPet == this){
			PokemonMode.clearSelection();
		}
		com.shatteredpixel.shatteredpixeldungeon.effects.PetMoveMarker.clear( this );
		withdrawn = true;
		if (sprite != null){
			sprite.killAndErase();
		}
		destroy();
		if (Dungeon.level != null){
			Dungeon.level.mobs.remove( this );
		}
	}

	/**
	 * 收回 / 换下 / 死亡的统一出口：释放一切「临时借出」的状态。
	 * 特别是寄居蟹借走的玩家护甲，必须立刻归还；只靠 Buff 自然到期会让玩家装备被锁 5 回合。
	 */
	private void releaseTempBorrowed(){
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BorrowedArmorBuff borrowed =
				buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BorrowedArmorBuff.class );
		if (borrowed != null) borrowed.detach();

		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PermafrostBuff permafrost =
				buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PermafrostBuff.class );
		if (permafrost != null) permafrost.finish();

		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TempHpBuff tempHp =
				buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TempHpBuff.class );
		if (tempHp != null) tempHp.detach();
	}

	// ==================== 存档 ====================

	private static final String PET_NAME = "pet_name";
	private static final String PET_UID = "pet_uid";
	private static final String SPRITE_CLASS = "pet_sprite_class";
	private static final String BASE_ACC = "pet_acc";
	private static final String BASE_EVA = "pet_eva";
	private static final String BASE_DR_MIN = "pet_dr_min";
	private static final String BASE_DR_MAX = "pet_dr_max";
	private static final String DMG_MIN = "pet_dmg_min";
	private static final String DMG_MAX = "pet_dmg_max";
	private static final String BASE_DELAY = "pet_delay";
	private static final String TRAIT = "pet_trait";
	private static final String SKILL = "pet_skill";
	private static final String SKILL2 = "pet_skill2";
	private static final String SKILL3 = "pet_skill3";
	private static final String SKILL_CD = "pet_skill_cd";
	private static final String SKILL_CD2 = "pet_skill_cd2";
	private static final String SKILL_CD3 = "pet_skill_cd3";
	private static final String HARDEN = "pet_harden";
	private static final String TRAIT1 = "pet_trait1";
	private static final String TRAIT2 = "pet_trait2";
	private static final String LEVEL = "pet_level";
	private static final String PET_EXP = "pet_exp";
	private static final String BASE_HP = "pet_base_hp";
	private static final String NATURE = "pet_nature";
	private static final String VARIANT = "pet_variant";
	private static final String PASSIVE = "pet_passive";
	private static final String PERMAFROST_CD = "pet_permafrost_cd";
	private static final String SHIELD_TRANSFER_CD = "pet_shield_transfer_cd";
	private static final String SPECIES_SHIELD_GIVEN = "pet_species_shield_given";
	private static final String SHIELD_PASSIVE_DONE = "pet_shield_passive_done";
	private static final String SHIELD_HP_CUR = "pet_shield_hp_cur";
	private static final String SHIELD_BROKEN_CUR = "pet_shield_broken_cur";
	private static final String MANA = "pet_mana";
	private static final String MANA_TICK = "pet_mana_tick";
	private static final String CHARGED = "pet_charged";
	private static final String FIRE_EMPOWER = "pet_fire_empower";
	private static final String WATER_SHIELD = "pet_water_shield";
	private static final String SPORE_CD = "pet_spore_cd";
	private static final String INTIMIDATE_DONE = "pet_intimidate_done";
	private static final String PLAYER_HP_BONUS = "pet_player_hp_bonus";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( PET_NAME, petName );
		bundle.put( PET_UID, petUid );
		bundle.put( SPRITE_CLASS, spriteClassName );
		bundle.put( BASE_ACC, baseAcc );
		bundle.put( BASE_EVA, baseEva );
		bundle.put( BASE_DR_MIN, drMin );
		bundle.put( BASE_DR_MAX, drMax );
		bundle.put( DMG_MIN, dmgMin );
		bundle.put( DMG_MAX, dmgMax );
		bundle.put( BASE_DELAY, baseDelay );
		bundle.put( TRAIT, trait );
		bundle.put( SKILL, skill );
		bundle.put( SKILL2, skill2 );
		bundle.put( SKILL3, skill3 );
		bundle.put( SKILL_CD, skillCd );
		bundle.put( SKILL_CD2, skillCd2 );
		bundle.put( SKILL_CD3, skillCd3 );
		bundle.put( HARDEN, hardenTurns );
		bundle.put( TRAIT1, trait1 );
		bundle.put( TRAIT2, trait2 );
		bundle.put( LEVEL, level );
		bundle.put( PET_EXP, exp );
		bundle.put( BASE_HP, baseHp );
		bundle.put( NATURE, pokeNature );
		bundle.put( VARIANT, pokeVariant );
		bundle.put( PASSIVE, pokePassive );
		bundle.put( PERMAFROST_CD, pokePermafrostCd );
		bundle.put( SHIELD_TRANSFER_CD, shieldTransferCd );
		bundle.put( SPECIES_SHIELD_GIVEN, speciesShieldGiven );
		bundle.put( SHIELD_PASSIVE_DONE, shieldPassiveGranted );
		if (shield != null){
			bundle.put( SHIELD_HP_CUR, shield.hp() );
			bundle.put( SHIELD_BROKEN_CUR, shield.broken() );
		}
		bundle.put( MANA, mana );
		bundle.put( MANA_TICK, manaTick );
		bundle.put( CHARGED, chargedTurns );
		bundle.put( FIRE_EMPOWER, fireEmpowerTurns );
		bundle.put( WATER_SHIELD, waterShield );
		bundle.put( SPORE_CD, sporeCooldown );
		bundle.put( INTIMIDATE_DONE, intimidateDone );
		bundle.put( PLAYER_HP_BONUS, playerHpBonus );
		bundle.put("pet_intimidate_cd", intimidateCd);
		bundle.put("pet_hold_fire", holdFire);
		bundle.put("pet_leave_one", leaveOneHp);
		bundle.put("pet_ready_skill", skillReady ? readySkill : PokemonMode.SKILL_NONE);
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		petName = bundle.getString( PET_NAME );
		petUid = bundle.contains( PET_UID ) ? bundle.getInt( PET_UID ) : 0;
		spriteClassName = bundle.getString( SPRITE_CLASS );
		baseAcc = bundle.getInt( BASE_ACC );
		baseEva = bundle.getInt( BASE_EVA );
		drMin = bundle.getInt( BASE_DR_MIN );
		drMax = bundle.getInt( BASE_DR_MAX );
		dmgMin = bundle.getInt( DMG_MIN );
		dmgMax = bundle.getInt( DMG_MAX );
		baseDelay = bundle.getFloat( BASE_DELAY );
		trait = bundle.getInt( TRAIT );
		skill = bundle.getInt( SKILL );
		skill2 = bundle.contains( SKILL2 ) ? bundle.getInt( SKILL2 ) : PokemonMode.SKILL_NONE;
		skill3 = bundle.contains( SKILL3 ) ? bundle.getInt( SKILL3 ) : PokemonMode.SKILL_NONE;
		skillCd = bundle.getInt( SKILL_CD );
		skillCd2 = bundle.contains( SKILL_CD2 ) ? bundle.getInt( SKILL_CD2 ) : 0;
		skillCd3 = bundle.contains( SKILL_CD3 ) ? bundle.getInt( SKILL_CD3 ) : 0;
		hardenTurns = bundle.getInt( HARDEN );
		trait1 = bundle.contains( TRAIT1 ) ? bundle.getInt( TRAIT1 ) : -1;
		trait2 = bundle.contains( TRAIT2 ) ? bundle.getInt( TRAIT2 ) : -1;
		level = bundle.contains( LEVEL ) ? Math.max( 1, bundle.getInt( LEVEL ) ) : 1;
		exp = bundle.contains( PET_EXP ) ? Math.max( 0, bundle.getInt( PET_EXP ) ) : 0;
		baseHp = bundle.contains( BASE_HP ) ? bundle.getInt( BASE_HP )
				: PokemonLevel.baseHpFromCurrent( HT, level );
		pokeNature = bundle.contains( NATURE ) ? bundle.getInt( NATURE ) : -1;
		pokeVariant = bundle.contains( VARIANT ) ? bundle.getInt( VARIANT ) : -1;
		pokePassive = bundle.contains( PASSIVE ) ? bundle.getInt( PASSIVE ) : PokemonMode.PASSIVE_NONE;
		pokePermafrostCd = bundle.contains( PERMAFROST_CD ) ? bundle.getInt( PERMAFROST_CD ) : 0;
		shieldTransferCd = bundle.contains( SHIELD_TRANSFER_CD ) ? bundle.getInt( SHIELD_TRANSFER_CD ) : 0;
		speciesShieldGiven = bundle.contains( SPECIES_SHIELD_GIVEN )
				&& bundle.getBoolean( SPECIES_SHIELD_GIVEN );
		shieldPassiveGranted = bundle.contains( SHIELD_PASSIVE_DONE )
				&& bundle.getBoolean( SHIELD_PASSIVE_DONE );
		//实体盾牌：按物种重建盾池，再恢复场上实体自己的盾血/碎裂状态
		initShield( null );
		if (shield != null){
			int shieldHp = bundle.contains( SHIELD_HP_CUR ) ? bundle.getInt( SHIELD_HP_CUR ) : shield.hp();
			boolean shieldBroken = bundle.contains( SHIELD_BROKEN_CUR )
					&& bundle.getBoolean( SHIELD_BROKEN_CUR );
			shield.restoreState( shieldHp, shieldBroken );
			shieldShatterFx = shield.broken();
			shieldVisualSynced = false;
		}
		if (pokeNature < 0) pokeNature = PokemonNature.roll().ordinal();
		mana = bundle.contains( MANA ) ? Math.max( 0, bundle.getInt( MANA ) ) : 10;
		manaTick = bundle.getInt( MANA_TICK );
		chargedTurns = bundle.getInt( CHARGED );
		fireEmpowerTurns = bundle.getInt( FIRE_EMPOWER );
		waterShield = bundle.getInt( WATER_SHIELD );
		sporeCooldown = bundle.getInt( SPORE_CD );
		intimidateDone = bundle.getBoolean( INTIMIDATE_DONE );
		if (bundle.contains( PLAYER_HP_BONUS )){
			playerHpBonus = Math.max( 0, bundle.getInt( PLAYER_HP_BONUS ) );
		} else {
			//旧档的场上宠物没有这项加成，读取时补上一次。
			playerHpBonus = PokemonMode.petHpBonus();
			HT += playerHpBonus;
			HP = Math.min( HT, HP + playerHpBonus );
		}
		intimidateCd = bundle.getInt("pet_intimidate_cd");
		holdFire = bundle.getBoolean("pet_hold_fire");
		leaveOneHp = bundle.getBoolean("pet_leave_one");
		attacksAutomatically = !holdFire;
		readySkill = bundle.getInt("pet_ready_skill");
		skillReady = readySkill != PokemonMode.SKILL_NONE;
		guaranteedNextHit = readySkill == PokemonMode.SKILL_BITE || readySkill == PokemonMode.SKILL_STRONG_BITE;

		resolveSpriteClass( spriteClassName );
		//读档时队伍 Buff 可能尚未恢复，不在构造期按名字乱绑；由 PokemonMode.bindData 懒绑定
		data = null;
	}
}
