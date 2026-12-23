/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 冰块（IceBlock）——雪原章节的静态装饰物，继承"只有血量的静态建筑"基类 {@link BuildingUnit}。
 *
 * 设计口径（玩家需求 2026-10-17）：
 *  - 占格、阻挡通行；20 点血量；必中（防御/闪避 0）；不反击（无攻击属性）；不受任何状态
 *  - 玩家攻击它时按"本次攻击所用武器/伤害来源"固定扣血（忽略武器实际伤害值）：
 *      爪 1 / 拳套·空手 3 / 剑 5 / 斧 10 / 投掷 5 / 法杖 15 / 火焰伤害 20 / 其他 4
 *  - 打破后掉落，每个冰块只 roll 一种：10% 冰冻的肉 / 草丛露水概率→露水×3~10 / 草丛种子概率→种子×1 / 空
 *  - 支持"强制内容"（事件房用：必定携带某种物品，如冰冻的肉）
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SandalsOfNature;
import com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.PetrifiedSeed;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AssassinsBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BattleAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BrokenSwordHilt;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DeathBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Gauntlet;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GiantBroadsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GiantDoubleAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GodKingSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greataxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HandAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HeroHolySword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HuashanAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Katana;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Longsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PirateScimitar;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Rapier;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RunicBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scimitar;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SwordOfChange;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TransmutationSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.SnowfieldLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.sprites.IceBlockSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashSet;

public class IceBlock extends BuildingUnit {

	/** 冰冻的肉掉落概率（2026-10-17 由 10% 下调为 8%）。 */
	public static final float FROZEN_MEAT_CHANCE = 0.08f;

	{
		spriteClass = IceBlockSprite.class;
		HP = HT = 20;
	}

	/**
	 * 强制内容：非空时打破必掉该物品（事件房用："必定携带冰冻的肉"的冰块）。
	 * 旧档缺该键时保持 null（兼容）。
	 */
	protected Item forcedItem = null;

	//===== 内部内容（需求 N3：内容确定提前到生成时，使半透明冰壳能"看见里面的物品"） =====

	/**
	 * 生成期即确定的内部内容（null = 空冰块）。
	 * 用于：① 掉落（die() 不再现场 roll）；② 外观（{@link com.shatteredpixel.shatteredpixeldungeon.sprites.IceBlockSprite}
	 * 以此绘制"内容物图标"，透过半透明冰壳可见）。
	 */
	protected Item content = null;

	/** 内容为露水时的滴数（>1 时按原"草丛露水"口径分散落在多格；仅 content 为 Dewdrop 时有意义）。 */
	protected int dewCount = 1;

	/**
	 * 是否已在生成期确定内容。
	 * false = 旧存档（当年在 die() 里现场 roll、未存内容）→ die() 时兜底 roll 一次。
	 */
	protected boolean contentDetermined = false;

	private static final String FORCED_ITEM = "forced_item";
	private static final String CONTENT      = "content";
	private static final String DEW_COUNT    = "dew_count";
	private static final String DETERMINED   = "content_determined";

	/** 供精灵读取"内部内容"（内容为空返回 null → 精灵不画内容物）。 */
	public Item content() {
		return content;
	}

	/**
	 * 运行期建"空冰块"（不携带任何物品）：由变怪物挑战·决斗场（雪山大脚怪二阶）调用。
	 * 生成期由关卡放置的冰块走 determineContent()；本入口直接置位"内容已确定=空"，破碎时不掉落。
	 */
	public void setEmptyContent(){
		this.content = null;
		this.contentDetermined = true;
	}

	//===== 受击：按来源固定扣血 =====

	/**
	 * 受击固定扣血：**忽略传入 dmg**，改按"本次伤害来源"算出固定值再交给 super。
	 *
	 * 火焰判据出处（参考 actors/Char.java:2321-2343 的伤害来源图标判定）：
	 *  - Burning（actors/buffs/Burning.java：灼烧持续伤害/点燃；另：武器"火焰附伤"的全局伤害源
	 *    AffixStats.fireDamageSource() 返回的就是一个 Burning 匿名实例，见 AffixStats.java:470-474）；
	 *  - ElementalStoneFuncs.FireDamage（元素之石火元素统一结算入口，ElementalStoneFuncs.java:92/673-678，
	 *    该处以 FIRE_DAMAGE 实例为伤害源调用 victim.damage）；
	 *  - WandOfFireblast（items/wands/WandOfFireblast.java:139 `ch.damage(damageRoll(), this)`，
	 *    该法杖以"法杖自身"为伤害源）。
	 *
	 * 其余按"本次攻击所用武器"归类：
	 *  - src == 英雄（近战/投掷一般经 Char.attack → enemy.damage(dmg, this)，src=攻击者 Char，
	 *    见 actors/Char.java:934）：读 hero.belongings.attackingWeapon()（投掷时即投掷物本身，
	 *    Belongings.java:102-106），拿不到则退回 weapon()；
	 *  - src instanceof Wand（法杖施法：src=法杖物品）；
	 *  - src instanceof MissileWeapon（投掷物自身作为伤害源，如 ElectricHorn.java:169 / HolyDart.java:67）；
	 *  - 其余无法归类 → 4。
	 */
	@Override
	public void damage( int dmg, Object src ) {
		applyFixedDamage( dmg, src );
	}

	/**
	 * 把"传入伤害"经 {@link #mapDamage} 映射后交给父类结算。
	 *
	 * 单独抽这一层的理由：子类（{@link GiantIce}）需要覆写映射规则（火/爆 −50%、冻住免疫），
	 * 但又不能再调用 {@code super.damage()} —— 那样会落回本类 damage() 被重复映射一次，语义混乱。
	 * 这里的 {@code super.damage()} 位于本类体内，向上直接落到 {@link com.shatteredpixel.shatteredpixeldungeon.actors.Char#damage}。
	 */
	protected void applyFixedDamage( int dmg, Object src ) {
		super.damage( mapDamage( dmg, src ), src );
	}

	/**
	 * 传入伤害 → 本冰块的固定扣血值。默认忽略传入 dmg，只按"本次伤害来源"取值（原口径）。
	 * 子类可覆写以加入减伤/免疫（巨冰：火焰与爆炸 −50%，彻底冻住后非火焰/爆炸 = 0）。
	 */
	protected int mapDamage( int dmg, Object src ) {
		return fixedDamage( src );
	}

	/** 本类固定扣血的武器分类名单（与 items/weapon/melee/TenguMagicSword.java:185-190 的 SWORD_POOL 同名单）。 */
	private static final HashSet<Class<?>> SWORD_CLASSES = new HashSet<>();
	private static final HashSet<Class<?>> AXE_CLASSES = new HashSet<>();
	static {
		//剑类 18 把（TenguMagicSword.SWORD_POOL）
		SWORD_CLASSES.add( WornShortsword.class );  SWORD_CLASSES.add( Shortsword.class );
		SWORD_CLASSES.add( Sword.class );           SWORD_CLASSES.add( Longsword.class );
		SWORD_CLASSES.add( Greatsword.class );      SWORD_CLASSES.add( Scimitar.class );
		SWORD_CLASSES.add( Katana.class );          SWORD_CLASSES.add( RunicBlade.class );
		SWORD_CLASSES.add( AssassinsBlade.class );  SWORD_CLASSES.add( Rapier.class );
		SWORD_CLASSES.add( SwordOfChange.class );   SWORD_CLASSES.add( TransmutationSword.class );
		SWORD_CLASSES.add( GiantBroadsword.class ); SWORD_CLASSES.add( DeathBlade.class );
		SWORD_CLASSES.add( BrokenSwordHilt.class ); SWORD_CLASSES.add( HeroHolySword.class );
		SWORD_CLASSES.add( GodKingSword.class );    SWORD_CLASSES.add( PirateScimitar.class );
		//斧类 5 把
		AXE_CLASSES.add( HandAxe.class );           AXE_CLASSES.add( BattleAxe.class );
		AXE_CLASSES.add( Greataxe.class );          AXE_CLASSES.add( GiantDoubleAxe.class );
		AXE_CLASSES.add( HuashanAxe.class );
	}

	/** 按"本次攻击所用武器/伤害来源"给出固定扣血值（便于将来调整）。 */
	protected static int fixedDamage( Object src ) {
		//炸弹爆炸 → 150（玩家口径 2026-10-18：炸弹爆炸对冰块固定造成 150；普通冰块一炸即碎）
		if (src instanceof Bomb) return 150;
		//火焰伤害 → 20
		if (src instanceof Burning) return 20;
		if (src instanceof ElementalStoneFuncs.FireDamage) return 20;
		if (src instanceof WandOfFireblast) return 20;

		if (src == Dungeon.hero) {
			KindOfWeapon wep = Dungeon.hero.belongings.attackingWeapon();
			if (wep == null) wep = Dungeon.hero.belongings.weapon();
			if (wep == null) return 3;                     //空手 → 3
			if (wep instanceof ClawWeapon) return 1;       //爪 → 1
			if (wep instanceof Gauntlet) return 3;         //拳套 → 3
			//法杖（Wand extends Item，不是 KindOfWeapon）永远不会是 attackingWeapon，
			//法杖伤害的 src 是法杖本身 → 由下方 `src instanceof Wand` 分支处理，故此处不做 Wand 判定
			if (wep instanceof MissileWeapon) return 5;    //投掷 → 5
			if (SWORD_CLASSES.contains( wep.getClass() )) return 5;  //剑 → 5
			if (AXE_CLASSES.contains( wep.getClass() )) return 10;   //斧 → 10
			return 4;                                      //其余（锤/长矛/鞭/匕首等）→ 4
		}
		if (src instanceof Wand) return 15;
		if (src instanceof MissileWeapon) return 5;
		return 4;
	}

	//===== 死亡掉落 =====

	@Override
	public void die( Object cause ) {
		//破裂音效：冰块被打破。改用玩家提供的破冰音效（Assets.Sounds.ICE_BREAK，源素材
		//音效/冰_-_中文_Minecraft_Wiki/冰音效1.ogg），取代原先沿用的 sounds/shatter.mp3
		Sample.INSTANCE.play( Assets.Sounds.ICE_BREAK );

		//内容量已在生成期确定（见 determineContent）；旧档（无 content_determined 键）在此兜底 roll 一次
		determineContent( Dungeon.level, cause );

		if (Dungeon.level != null && pos >= 0) {
			dropContent();
		}
		super.die( cause );
	}

	/** 掉落已确定的内部内容（空冰块不出货）。 */
	private void dropContent() {
		if (content == null) {
			return;                    //空冰块
		}
		if (content instanceof Dewdrop && dewCount > 1) {
			//露水仍是"多滴分散落格"的老口径（Dewdrop 每堆只 1 滴，见 dropDew 注释）
			dropDew( dewCount );
			return;
		}
		Dungeon.level.drop( content, pos ).sprite.drop();
		content = null;                //避免重复掉落
	}

	/**
	 * 确定内部内容（需求 N3：把"打破时才 roll"提前到**生成期**）。
	 *
	 * 每个冰块只 roll 一种：
	 *  1) 10% → 冰冻的肉
	 *  2) 否则按草丛露水概率 → 露水 ×3~10（此处先只决定"是露水 + 滴数"，多格分散掉落留到 die()）
	 *  3) 否则按草丛种子概率 → 种子 ×1
	 *  4) 其余为空
	 *
	 * 概率公式与全部修正**照抄** levels/features/HighGrass.java:170-235（自然主义/露水/种子相关天赋与物品修正），
	 * 只是把"踩草的角色 ch"换成"打破冰块的攻击者（无则为当时的英雄）"。
	 * 注意：因为要"生成期定内容"，这些修正按**生成时**的英雄状态取值（用户需求明确要求提前确定）。
	 */
	protected void determineContent( Level lvl, Object cause ) {
		if (contentDetermined) {
			return;
		}
		contentDetermined = true;

		//事件房：强制内容
		if (forcedItem != null) {
			content = forcedItem;
			dewCount = 1;
			return;
		}

		//冰霜沙漠之鹰（2026-11-02）：1% 概率，需营地/花园已解锁；
		//生成期确定内容 → 半透明冰壳可见（IceBlockSprite 读取 content()）
		if (com.shatteredpixel.shatteredpixeldungeon.camp.CampMerchant.isUnlocked(
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FrostDesertEagle.class)
				&& Random.Float() < 0.01f) {
			content = com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FrostDesertEagle.createForDrop();
			dewCount = 1;
			return;
		}

		//1) 冰冻的肉：8% 概率（2026-10-17 由 10% 下调），且**每层至多 2 个**（SnowfieldLevel 计数）
		if (Random.Float() < FROZEN_MEAT_CHANCE
				&& SnowfieldLevel.claimFrozenMeatBlock( lvl )) {
			content = new FrozenCarpaccio();
			dewCount = 1;
			return;
		}

		Hero hero = (cause instanceof Hero) ? (Hero) cause : Dungeon.hero;

		//自然主义等级（照抄 HighGrass.java:109-120）
		int naturalismLevel = 0;
		if (hero != null) {
			SandalsOfNature.Naturalism naturalism = hero.buff( SandalsOfNature.Naturalism.class );
			if (naturalism != null) {
				if (!naturalism.isCursed()) {
					naturalismLevel = naturalism.itemLevel() + 1;
					naturalism.charge();
				} else {
					naturalismLevel = -1;
				}
			}
		}

		if (naturalismLevel < 0) {
			content = null;            //诅咒的自然主义：无内容
			return;
		}

		//2) 露水：照抄 HighGrass.java:217-235（1/(6-自然主义/2)，含 GRASS 层减半与天赋/物品修正）
		float dewChance = 1 / (6f - naturalismLevel / 2f);
		if (Dungeon.level != null && Dungeon.level.feeling == Level.Feeling.GRASS) {
			dewChance /= 2;
		}
		dewChance *= ElfTalentFuncs.dewDropMultiplier( hero );
		if (hero == Dungeon.hero) {
			dewChance *= AffixStats.dewDropMultiplier();
		}
		//宝可梦模式：露珠掉落率 +15%；冰原冰块再额外提高概率（只作用于冰块，不影响草丛）
		boolean pokeMode = PokemonMode.active;
		if (pokeMode) {
			dewChance *= 1.15f;
			if (lvl instanceof SnowfieldLevel) {
				dewChance *= 1.5f;
			}
		}
		if (Random.Float() < dewChance) {
			content = new Dewdrop();   //滴数在此一并确定（掉落留到 die()）
			dewCount = (pokeMode && lvl instanceof SnowfieldLevel)
					? Random.IntRange( 5, 12 )
					: Random.IntRange( 3, 10 );
			return;
		}

		//3) 种子：照抄 HighGrass.java:170-215（1/(25-自然主义×4)，含天赋/物品修正与特殊种子分支）
		int seedNaturalism = naturalismLevel
				+ NecromancerTalentFuncs.grassSeedBonus( hero != null ? hero : null );
		float seedChance = 1 / (25f - seedNaturalism * 4f);
		seedChance *= ElfTalentFuncs.seedDropMultiplier( hero != null ? hero : null );
		if (hero == Dungeon.hero) {
			seedChance *= LegendTalentFuncs.seedDropMultiplier();
		}
		seedChance *= PetrifiedSeed.grassLootMultiplier();
		if (Dungeon.level instanceof VaultLevel) {
			seedChance /= 3;
		}
		if (Random.Float() < seedChance) {
			Item seed;
			if (Random.Float() < PetrifiedSeed.stoneInsteadOfSeedChance()) {
				seed = Generator.randomUsingDefaults( Generator.Category.STONE );
			} else {
				seed = ElfTalentFuncs.woodSpiritGrassSeed( hero != null ? hero : null );
				if (seed == null) {
					seed = Generator.random( Generator.Category.SEED );
				}
			}
			content = seed;            //可能为 null → 视为空
			dewCount = 1;
			return;
		}

		//4) 其余为空
		content = null;
		dewCount = 1;
	}

	/**
	 * 掉落 count 滴露水。
	 *
	 * 关键点：Dewdrop 是 stackable 但 items/Dewdrop.java:159-168 显式把每堆上限压成 1 滴
	 * （merge()/quantity() 都钳到 1），因此同一格多次 drop 会被合并成 1 滴。
	 * 参照原版"一次多滴露水"的既有写法（items/wands/WandOfRegrowth.java:363-382 的露水陷阱、
	 * actors/mobs/Eye.java:236-244），把每滴落在**不同**的合法格上：
	 * 以冰块格为中心、切比雪夫距离 ≤2 的范围内取合法空格，随机打乱后逐格落 1 滴。
	 */
	private void dropDew( int count ) {
		Level level = Dungeon.level;
		if (level == null) return;

		int w = level.width();
		ArrayList<Integer> cells = new ArrayList<>();
		for (int dy = -2; dy <= 2; dy++) {
			for (int dx = -2; dx <= 2; dx++) {
				int cell = pos + dx + dy * w;
				if (cell < 0 || cell >= level.length()) continue;
				if (!level.passable[cell] || level.solid[cell]) continue;
				if (cell == level.entrance() || cell == level.exit()) continue;
				cells.add( cell );
			}
		}
		if (cells.isEmpty()) return;

		Random.shuffle( cells );
		for (int i = 0; i < count && i < cells.size(); i++) {
			level.drop( new Dewdrop(), cells.get( i ) ).sprite.drop( pos );
		}
	}

	//===== 存档 =====

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		//Bundle.put(String, Bundlable) 遇 null 会直接跳过（SPD-classes Bundle.java:368-379），故可无条件调用
		bundle.put( FORCED_ITEM, forcedItem );
		bundle.put( CONTENT, content );
		bundle.put( DEW_COUNT, dewCount );
		bundle.put( DETERMINED, contentDetermined );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		//旧档缺该键：保持 null（兼容）
		if (bundle.contains( FORCED_ITEM )) {
			forcedItem = (Item) bundle.get( FORCED_ITEM );
		}
		//新档：内容已在生成期确定并入库（空冰块只存 DETERMINED=true，content 键缺失属正常）
		if (bundle.contains( CONTENT )) {
			content = (Item) bundle.get( CONTENT );
		}
		if (bundle.contains( DEW_COUNT )) {
			dewCount = bundle.getInt( DEW_COUNT );
		}
		if (bundle.contains( DETERMINED )) {
			contentDetermined = bundle.getBoolean( DETERMINED );
		}
		//旧档（无 DETERMINED 键）→ contentDetermined 保持 false → die() 时兜底 roll 一次
	}

	//===== 生成入口 =====

	/**
	 * 强制内容入口：打破必掉 item（事件房"必定携带冰冻的肉"的冰块）。
	 * 同时把内容标为"生成期已确定"，使冰块外观也能显示该物品（需求 N3）。
	 */
	public static IceBlock withContents( Item item ) {
		IceBlock block = new IceBlock();
		block.forcedItem = item;
		block.content = item;
		block.contentDetermined = true;
		block.dewCount = 1;
		return block;
	}

	/**
	 * 关卡生成期把冰块放到指定格：设置坐标、保持 PASSIVE、**确定内部内容**、加入该层 mobs。
	 *
	 * 放置姿势参照 actors/mobs/npcs/Ghost.java:304-311 的 Ghost.Quest.spawn
	 * （生成期直接把 mob 加入 level.mobs；此时 GameScene 尚未建立，不做 GameScene.add）。
	 */
	public static void spawnOn( Level level, int[] cells ) {
		if (level == null || cells == null) return;
		ArrayList<IceBlock> spawned = new ArrayList<>();
		for (int cell : cells) {
			if (cell < 0 || cell >= level.length()) continue;
			IceBlock block = new IceBlock();
			block.pos = cell;
			//PASSIVE 是 Mob 的实例字段（Mob.java:125 `public AiState PASSIVE`），静态上下文须经实例访问
			block.state = block.PASSIVE;
			block.determineContent( level, null );   //生成期即确定内部内容（供半透明外观显示 + 打破时掉落）
			level.mobs.add( block );
			spawned.add( block );
		}

		//露珠保底（2026-10-24 需求）：
		//- 雪原除第 1 层外（下水道章节 depth 2~4）：至少 1 个冰块含露珠；
		//- 词条挑战模式（Challenges.AFFIX_CHALLENGE）：除第 1 层外**至少 2 个**冰块含露珠。
		//本层已自然掷出的露珠冰块计入保底数；不足时从未含露珠的冰块里随机挑差额补足
		//（滴数与自然 roll 同口径 3~10）。content/dewCount 随冰块 Bundle 入库（storeInBundle），读档不会重掷；
		//本层一格冰块都没有时无从保证，自然跳过。
		if (level instanceof SnowfieldLevel && Dungeon.depth > 1 && !spawned.isEmpty()) {
			boolean affixMode = Dungeon.isChallenged( com.shatteredpixel.shatteredpixeldungeon.Challenges.AFFIX_CHALLENGE );
			int guarantee = affixMode ? 2 : 1;
			//宝可梦模式：冰原冰块携带露珠的概率更高 → 保底数量 +1
			if (PokemonMode.active) guarantee += 1;

			ArrayList<IceBlock> noDew = new ArrayList<>();
			int dewBlocks = 0;
			for (IceBlock b : spawned) {
				if (b.content instanceof Dewdrop) {
					dewBlocks++;
				} else {
					noDew.add( b );
				}
			}
			int need = Math.min( guarantee - dewBlocks, noDew.size() );
			for (int i = 0; i < need; i++) {
				IceBlock target = noDew.remove( Random.Int( noDew.size() ) );
				target.content = new Dewdrop();
				target.dewCount = PokemonMode.active ? Random.IntRange( 5, 12 ) : Random.IntRange( 3, 10 );
			}
		}
	}

	//===== 连通性校验工具 =====

	/**
	 * 连通性校验：把 alreadyBlocked + candidate 视为阻挡后，验证"原本从 entrance 可达的格
	 * 是否仍可达"（candidate 自身除外）。会断路则返回 true（不合格）。
	 *
	 * 用 {@link PathFinder#buildDistanceMap(int, boolean[])} 的用法参照 levels/RegularLevel.java:309
	 * （生成期从 entrance 出发做距离图）。
	 *
	 * 说明：调用方应在 `buildFlagMaps()` 之后（如 createMobs 阶段）调用——此时 passable/solid 已重建。
	 */
	public static boolean wouldDisconnect( Level level, int candidate, ArrayList<Integer> alreadyBlocked ) {
		if (level == null) return false;
		int n = level.length();

		boolean[] base = new boolean[n];
		System.arraycopy( level.passable, 0, base, 0, n );
		boolean[] after = new boolean[n];
		System.arraycopy( level.passable, 0, after, 0, n );

		if (alreadyBlocked != null) {
			for (int b : alreadyBlocked) {
				if (b >= 0 && b < n) {
					base[b] = false;
					after[b] = false;
				}
			}
		}
		if (candidate >= 0 && candidate < n) {
			after[candidate] = false;
		}

		PathFinder.buildDistanceMap( level.entrance(), base );
		int[] before = new int[n];
		System.arraycopy( PathFinder.distance, 0, before, 0, n );

		PathFinder.buildDistanceMap( level.entrance(), after );

		for (int i = 0; i < n; i++) {
			if (i == candidate) continue;
			if (before[i] != Integer.MAX_VALUE && PathFinder.distance[i] == Integer.MAX_VALUE) {
				return true; //原本可达，现在不可达 → 会断路
			}
		}
		return false;
	}
}
