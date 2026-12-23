/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传奇剑袋（LegendarySwordBag，成就「鉴查百剑」解锁奖励的神器）：
 * - 百分比充能制：0~100%，物品下方显示百分比
 * - 每 4 回合 +1% 充能（0.25%/回合，受充能增幅词条影响）
 * - 主动技「千万剑决」：满 100% 释放并清零。选择目标后，把背包中所有名称含"剑"的武器
 *   按 0.2 秒间隔逐把从背包扣除并扔出（发射时才扣除）；每把属于投掷物（走 Hero.shoot 完整
 *   投掷命中链路），造成武器自身 40%（每级 +5%，至多 100%）伤害并附带自身附魔/词条效果；
 *   <10 级命中后作为真实掉落物落在目标地（可拾回），10 级命中后直接飞回身上。
 *   命中后投掷物返回词条照常生效（按概率直接回包）。
 * - 目标死亡后，剩余未飞与已飞行的剑自动转向目标地 4 格内、视野可见的其他敌人。
 * - 释放后全部飞完才结束回合。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.artifacts;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.KindofMisc;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.SwordBag;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BrokenSwordHilt;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Visual;
import com.watabou.noosa.tweeners.Tweener;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class LegendarySwordBag extends Artifact {

	public static final String AC_CAST = "CAST";

	//==================== 漂浮剑·可配置参数 ====================
	/** 剑袋容量（格）。 */
	public static final int SWORD_BAG_CAPACITY = 6;
	/** 创建剑袋的子背包数量阈值：现存子背包数 < 该值时创建。 */
	public static final int BAG_CREATE_THRESHOLD = 6;
	/** 触发间隔：每 N 个玩家回合尝试一次漂浮剑攻击。 */
	public static final int ATTACK_INTERVAL = 8;
	/** 单次攻击伤害系数下限/上限（相对该剑基础攻击力）。 */
	public static final float DMG_MULT_MIN = 0.40f;
	public static final float DMG_MULT_MAX = 0.60f;
	/** 每 N 级额外 +1 把漂浮剑。 */
	public static final int LEVELS_PER_SWORD = 5;
	/** 漂浮剑数量上限。 */
	public static final int MAX_FLOATING = 4;
	/** 主动技释放后的冷却（玩家回合）。 */
	public static final int CAST_COOLDOWN = 100;
	/** 漂浮剑精灵缩放（相对原尺寸，仅缩小渲染、不影响定位）。 */
	public static final float FLOAT_SPRITE_SCALE = 0.6f;
	/** 「千万剑决」命中后飞回身上的等级门槛（固定 10，不随 levelCap 变化）。 */
	public static final int RETURN_LEVEL = 10;

	//漂浮剑系统运行时状态（不存档，关卡切换后自动重建）
	private FloatingSwordsVisual floating;   //环绕视觉
	private int floatingTurn = 0;            //战斗计数（每玩家回合 +1）
	private int castCooldown = 0;            //主动技冷却（玩家回合，需存档）
	private float lastTurnTime = Float.NaN;  //上个已结算回合的时间戳（用于回合去重）

	{
		image = ItemSpriteSheet.ARTIFACT_SWORD_BAG;

		charge = 0;
		chargeCap = 100; //百分比充能

		//满级 15：使「每 5 神器等级 +1 把漂浮剑、至多 4 把」可达（0~4→1、5~9→2、10~14→3、15→4）
		levelCap = 15;

		unique = true;
		bones = false;

		defaultAction = AC_CAST;
		usesTargeting = true;
	}

	@Override
	protected ArtifactBuff passiveBuff() {
		return new Charger();
	}

	/**
	 * 剑仙自带「悬浮剑」体系（剑力掌控 / 千万剑决），与剑袋的漂浮剑会重复绘制同一把剑，
	 * 且剑袋收纳后剑会从悬浮列表里消失。口径：剑仙无法装备剑袋。
	 */
	@Override
	public boolean doEquip( Hero hero ) {
		if (hero != null && hero.isClassOrMeta( com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.JIANXIAN )) {
			GLog.w( Messages.get( this, "jx_forbidden" ) );
			return false;
		}
		return super.doEquip( hero );
	}

	//不进掉落池，也不带诅咒
	@Override
	public Item random() {
		gemSlots.initRandom();
		return this;
	}

	@Override
	public String info() {
		//物品信息窗口：描述 + 简短技能摘要 + 词条行（完整长文仍只显示在图鉴中）
		String info = Messages.get( this, "desc" );
		info += "\n\n" + Messages.get( this, "skill" );
		//词条挑战：鉴定后追加词条行（与武器/护甲/其它神器口径一致）
		String affixLines = affixInfo();
		if (!affixLines.equals("")) info += "\n\n" + affixLines;
		return info;
	}

	/** 图鉴完整说明：一句话描述 + 词条行 + 数值与来源（仅在物品图鉴中显示，不重复简短技能段）。 */
	public String codexInfo() {
		String info = Messages.get( this, "desc" );
		String affixLines = affixInfo();
		if (!affixLines.equals("")) info += "\n\n" + affixLines;
		return info + "\n\n" + Messages.get( this, "codex" )
				+ "\n\n" + Messages.get( this, "codex_passive" );
	}

	//==================== 数值 ====================

	/** 每把剑的伤害倍率：基础 40%，每级 +5%，至多 100%。 */
	public float damageMult() {
		return Math.min( 1.0f, 0.40f + 0.05f * level() );
	}

	/** 每把剑是否触发返回（达到 RETURN_LEVEL 级命中后直接飞回身上）。 */
	public boolean returnsOnHit() {
		return level() >= RETURN_LEVEL;
	}

	/**
	 * 剑类判定：近战武器、名称含"剑"、且不是剑柄。
	 * 由此自动排除 手里剑（飞镖）与 破损剑柄。
	 */
	public static boolean isSwordWeapon( Item item ) {
		if (!(item instanceof MeleeWeapon)) return false;
		if (item instanceof BrokenSwordHilt) return false;
		return Messages.titleCase( item.name() ).contains( "剑" );
	}

	/**
	 * 背包（含各类子背包，不含已装备武器/副手）中所有符合判定的剑。
	 * 注意：必须只扫背包树——Belongings 迭代器含已装备武器，而 detach 无法从装备槽移除，
	 * 若把已装备的剑算进去会导致"扔出数量 ≠ 背包数量"和物品复制。
	 */
	public static ArrayList<Weapon> gatherSwords( Hero hero ) {
		ArrayList<Weapon> result = new ArrayList<>();
		if (hero == null || hero.belongings == null || hero.belongings.backpack == null) return result;
		boolean lostInvent = hero.belongings.lostInventory();
		gatherFromBag( hero.belongings.backpack, result, lostInvent );
		return result;
	}

	/** 递归收集一个背包（含其内嵌套的子背包）里的剑。 */
	private static void gatherFromBag( Bag bag, ArrayList<Weapon> out, boolean lostInvent ) {
		if (bag == null) return;
		for (Item it : bag.items) {
			if (lostInvent && !it.keptThroughLostInventory()) continue;
			if (it instanceof Weapon && isSwordWeapon( it )) {
				out.add( (Weapon) it );
			} else if (it instanceof Bag) {
				gatherFromBag( (Bag) it, out, lostInvent );
			}
		}
	}

	//==================== 漂浮剑：装备 / 卸下 ====================

	@Override
	public void activate( Char ch ) {
		super.activate( ch );
		if (ch instanceof Hero) {
			Hero hero = (Hero) ch;
			ensureSwordBag( hero );
			sweepSwordsIntoBag( hero );
		}
	}

	@Override
	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {
		if (super.doUnequip( hero, collect, single )) {
			removeSwordBag( hero );
			return true;
		}
		return false;
	}

	/** 找到英雄身上的剑袋（含各子背包树）。 */
	public static SwordBag findSwordBag( Hero hero ) {
		if (hero == null || hero.belongings == null) return null;
		for (Bag b : hero.belongings.getBags()) {
			if (b instanceof SwordBag) return (SwordBag) b;
		}
		return null;
	}

	/** 取当前装备的传奇剑袋神器（artifact / misc 槽）。 */
	private static LegendarySwordBag bagOf( Hero hero ) {
		if (hero == null || hero.belongings == null) return null;
		Artifact a = hero.belongings.artifact();
		if (a instanceof LegendarySwordBag) return (LegendarySwordBag) a;
		KindofMisc m = hero.belongings.misc();
		if (m instanceof LegendarySwordBag) return (LegendarySwordBag) m;
		return null;
	}

	/** 装备时确保剑袋存在：子背包数 < 6 且尚无剑袋时创建并放入主背包。 */
	private void ensureSwordBag( Hero hero ) {
		if (findSwordBag( hero ) != null) return;
		if (hero.belongings.getBags().size() - 1 >= BAG_CREATE_THRESHOLD) return;
		SwordBag bag = new SwordBag();
		if (!bag.collect( hero.belongings.backpack )) {
			//兜底：容量不足时直接放入主背包列表（Bag 自身占位由 Backpack.capacity 补偿）
			hero.belongings.backpack.items.add( bag );
			bag.owner = hero;
		}
	}

	/**
	 * 初始收纳：把主背包与各子背包里的剑移入剑袋。
	 * 直接操作 items 列表（不走 detach）：避免 detach 触发的 grabItems 反向搬运导致漏搬。
	 */
	private void sweepSwordsIntoBag( Hero hero ) {
		SwordBag bag = findSwordBag( hero );
		if (bag == null) return;
		if (hero.belongings.lostInventory()) return;

		for (Bag b : hero.belongings.getBags()) {
			if (b == bag) continue;
			for (Item it : b.items.toArray( new Item[0] )) {
				if (bag.items.size() >= bag.capacity()) return;
				if (!(it instanceof Weapon) || !isSwordWeapon( it )) continue;
				if (bag.items.contains( it )) continue;
				int slot = Dungeon.quickslot.getSlot( it );
				b.items.remove( it );
				bag.items.add( it );
				if (slot != -1) Dungeon.quickslot.setSlot( slot, it );
			}
		}
	}

	/** 卸下时移除剑袋：剑归还主背包（放不下则掉在脚下），删除空剑袋。 */
	private void removeSwordBag( Hero hero ) {
		if (floating != null) {
			floating.killAndErase();
			floating = null;
		}
		SwordBag bag = findSwordBag( hero );
		if (bag == null) return;

		Bag backpack = hero.belongings.backpack;
		ArrayList<Item> swords = new ArrayList<>( bag.items );
		bag.items.clear();
		//先把空剑袋从背包摘除（释放其占位），再归还剑，避免容量不足
		bag.detach( backpack );
		for (Item it : swords) {
			if (!it.collect( backpack )) {
				Dungeon.level.drop( it, hero.pos ).sprite.drop();
			}
		}
	}

	//==================== 漂浮剑：每玩家回合入口 ====================

	/**
	 * 玩家回合开始入口（由 Hero.act 调用）：处理冷却递减、剑袋兜底、漂浮视觉刷新与战斗计数触发。
	 * 冷却期间不出漂浮剑、不计数。
	 */
	public static void onHeroTurn( Hero hero ) {
		if (hero == null || hero.belongings == null || !hero.isAlive()) return;
		//剑仙无法使用剑袋（见 doEquip）：旧档若已装备，自动卸下并把收纳的剑归还背包，
		//否则两套悬浮剑重复绘制、剑还藏在剑袋里点不出悬浮
		if (hero.isClassOrMeta( com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.JIANXIAN )) {
			LegendarySwordBag worn = bagOf( hero );
			if (worn != null) worn.doUnequip( hero, true, false );
			return;
		}
		LegendarySwordBag bag = bagOf( hero );
		if (bag == null) return;

		//回合去重：Hero.act 会在「执行本回合行动」与「就绪、等待下一次输入」两次调用中
		//重复进入本方法，而同一回合内 Actor.now()（= 英雄当前时间）不变。
		//仅在时间轴真正推进过（即确实消耗了一个玩家回合）时结算一次，避免冷却/计数翻倍。
		float turnTime = Actor.now();
		if (Float.isNaN( bag.lastTurnTime )) {
			bag.lastTurnTime = turnTime;
			return;
		}
		if (turnTime == bag.lastTurnTime) return;
		bag.lastTurnTime = turnTime;

		//冷却递减（玩家回合）
		if (bag.castCooldown > 0) {
			bag.castCooldown--;
			bag.cooldown = bag.castCooldown;
			if (bag.castCooldown == 0) {
				bag.cooldown = 0;
				Item.updateQuickslot();
			}
		}

		//兜底：装备中却缺剑袋（如复活掉背包后拾回）时重建
		bag.ensureSwordBag( hero );

		boolean active = !bag.cursed
				&& bag.castCooldown <= 0
				&& !hero.belongings.lostInventory();

		if (!active) {
			bag.floatingTurn = 0;
			if (bag.floating != null && bag.floating.exists) bag.floating.hideAll();
			return;
		}

		//漂浮视觉刷新
		bag.ensureFloating( hero );

		//战斗计数：每玩家回合 +1；达阈值时——战斗中则触发，否则清零顺延
		bag.floatingTurn++;
		if (bag.floatingTurn >= ATTACK_INTERVAL) {
			bag.floatingTurn = 0;
			Char target = nearestEnemy( hero );
			ArrayList<Weapon> swords = floatingSwordList( hero );
			if (target != null && !swords.isEmpty()
					&& bag.floating != null && bag.floating.exists) {
				bag.floating.startAttack( hero, target );
			}
		}
	}

	/** 确保漂浮视觉挂载到当前场景（关卡切换后自动重建）。 */
	private void ensureFloating( Hero hero ) {
		if (hero.sprite == null || hero.sprite.parent == null) return;
		if (floating != null && floating.exists && floating.parent == hero.sprite.parent) {
			floating.refresh( hero );
			return;
		}
		if (floating != null) floating.killAndErase();
		floating = new FloatingSwordsVisual( hero );
		hero.sprite.parent.add( floating );
		floating.refresh( hero );
	}

	/** 最近的存活敌对单位（仅统计英雄视野内）。 */
	private static Char nearestEnemy( Hero hero ) {
		if (Dungeon.level == null || hero == null) return null;
		Char nearest = null;
		int best = Integer.MAX_VALUE;
		boolean[] fov = Dungeon.level.heroFOV;
		for (int i = 0; i < fov.length; i++) {
			if (!fov[i]) continue;
			Char c = Actor.findChar( i );
			if (c == null || c == hero || !c.isAlive()) continue;
			if (c.alignment != Char.Alignment.ENEMY) continue;
			int d = Dungeon.level.distance( hero.pos, c.pos );
			if (d < best) { best = d; nearest = c; }
		}
		return nearest;
	}

	/**
	 * 当前应漂浮的剑列表：剑袋内按「平均攻击力」降序，取前 N 把
	 * （N = min(1 + 等级/5, 4, 剑袋内剑数)）。
	 */
	public static ArrayList<Weapon> floatingSwordList( Hero hero ) {
		ArrayList<Weapon> result = new ArrayList<>();
		if (hero == null) return result;
		SwordBag bag = findSwordBag( hero );
		if (bag == null) return result;

		ArrayList<Weapon> swords = new ArrayList<>();
		for (Item it : bag.items) {
			if (it instanceof Weapon && isSwordWeapon( it )) swords.add( (Weapon) it );
		}
		if (swords.isEmpty()) return result;

		java.util.Collections.sort( swords, new java.util.Comparator<Weapon>() {
			@Override
			public int compare( Weapon a, Weapon b ) {
				return Float.compare( avgAttack( b ), avgAttack( a ) );   //降序
			}
		} );

		//数量以「传奇剑袋神器自身等级」为准（不是玩家等级）
		LegendarySwordBag art = bagOf( hero );
		int artLevel = (art != null) ? art.level() : 0;
		int count = Math.min( Math.min( 1 + artLevel / LEVELS_PER_SWORD, MAX_FLOATING ), swords.size() );
		for (int i = 0; i < count; i++) result.add( swords.get( i ) );
		return result;
	}

	/** 剑的平均攻击力，用于漂浮剑排名取图。 */
	private static float avgAttack( Weapon w ) {
		return (w.min() + w.max()) / 2f;
	}

	//==================== 主动技 ====================

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		if (isEquipped( hero )
				&& charge >= chargeCap
				&& !cursed
				&& hero.buff( MagicImmune.class ) == null ) {
			actions.add( AC_CAST );
		}
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {

		super.execute( hero, action );

		//变怪物挑战·寄居蟹·缩壳：无法使用神器主动效果（装备/丢弃/投掷等基础动作不拦）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.blocksArtifactAction( hero, action )){
			com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w( "缩壳状态：无法使用神器主动效果" );
			return;
		}
		if (hero.buff( MagicImmune.class ) != null) return;

		if (action.equals( AC_CAST )) {

			curUser = hero;

			if (!isEquipped( hero )) {
				GLog.i( Messages.get( Artifact.class, "need_to_equip" ) );
				usesTargeting = false;

			} else if (cursed) {
				GLog.w( Messages.get( this, "cursed" ) );
				usesTargeting = false;

			} else if (charge < chargeCap) {
				GLog.i( Messages.get( this, "no_charge" ) );
				usesTargeting = false;

			} else {
				usesTargeting = true;
				GameScene.selectCell( caster );
			}

		}
	}

	public CellSelector.Listener caster = new CellSelector.Listener() {

		@Override
		public void onSelect( Integer target ) {
			if (target == null) {
				usesTargeting = false;
				return;
			}
			if (curUser == null || !(curUser instanceof Hero)) return;
			Hero hero = (Hero) curUser;

			if (!isEquipped( hero ) || charge < chargeCap || cursed) return;

			ArrayList<Weapon> swords = gatherSwords( hero );
			if (swords.isEmpty()) {
				GLog.w( Messages.get( LegendarySwordBag.this, "no_swords" ) );
				usesTargeting = false;
				return;
			}

			//确认有剑后才消耗充能 + 经验
			charge = 0;
			exp++;
			tryLevelUp();
			updateQuickslot();

			//剑的扣除放在发射时刻（SwordVolley.launchNext 逐把 detach），这里只传引用
			Invisibility.dispel( hero );
			Talent.onArtifactUsed( hero );
			throwSound();

			hero.sprite.zap( target );
			hero.busy();
			hero.sprite.parent.add( new SwordVolley( hero, target, swords, damageMult(), returnsOnHit() ) );

			//主动技释放成功 → 进入冷却（冷却期间不出漂浮剑）
			setCastCooldown( hero );
		}

		@Override
		public String prompt() {
			return Messages.get( LegendarySwordBag.this, "prompt" );
		}
	};

	/** 主动技释放成功：进入冷却并隐藏漂浮剑（冷却期间不出漂浮剑、不计数）。 */
	private void setCastCooldown( Hero hero ) {
		castCooldown = CAST_COOLDOWN;
		cooldown = castCooldown;
		floatingTurn = 0;
		if (floating != null) {
			floating.killAndErase();
			floating = null;
		}
		updateQuickslot();
	}

	/** 升级：每次释放积累 1 点经验；升级所需释放次数 = 3 + 当前等级/3（每 3 级需求 +1）。 */
	private void tryLevelUp() {
		if (level() >= levelCap) return;
		int need = 3 + level() / 3;
		if (exp >= need) {
			exp -= need;
			upgrade();
			GLog.p( Messages.get( this, "levelup", level() ) );
			updateQuickslot();
		}
	}

	//==================== 被动充能 ====================

	/** 被动充能：每回合 +0.25%（受充能速度词条加成），每 4 回合 +1%。 */
	public class Charger extends ArtifactBuff {

		@Override
		public boolean act() {
			spend( TICK );

			if (charge < chargeCap
					&& !cursed
					&& target.buff( MagicImmune.class ) == null
					&& Regeneration.regenOn()) {

				partialCharge += 0.25f * AffixStats.chargeMultiplier();

				while (partialCharge >= 1f && charge < chargeCap) {
					partialCharge--;
					charge++;
					if (charge >= chargeCap) {
						charge = chargeCap;
						partialCharge = 0;
						GLog.p( Messages.get( LegendarySwordBag.this, "charged" ) );
						break;
					}
				}
				updateQuickslot();
			}

			return true;
		}
	}

	//==================== 投掷序列器 ====================

	/**
	 * 「千万剑决」投掷序列器：按 0.2 秒间隔逐把从背包扣除并飞出（发射时才扣除），
	 * 每把命中走 Hero.shoot 完整投掷链路（自身 40%×倍率 + 附魔/词条 + 投掷命中触发）后
	 * 作为真实掉落物落在目标地（10 级飞回身上）；目标死亡后剩余（含已飞行）剑转向
	 * 目标地 4 格内可见敌人；全部结束才消耗回合。
	 */
	public static class SwordVolley extends Visual {

		private static final float INTERVAL = 0.2f;

		private final Hero hero;
		private final ArrayList<Weapon> queue;
		private final ArrayList<Shot> shots = new ArrayList<>();
		private final float mult;
		private final boolean returns;

		private int targetCell;
		private Char target;

		private float timer = 0f;
		private int returning = 0;   //10 级命中后正在飞回身上的剑数
		private boolean finished = false;

		/** 一次已发射的投掷（可因目标死亡而被重定向）。 */
		private static class Shot {
			Weapon sword;
			Char target;
			int cell;
			SwordMissile sprite;
			boolean landed = false;   //命中结算完成（在飞中不参与重定向）
		}

		public SwordVolley( Hero hero, int targetCell, ArrayList<Weapon> swords, float mult, boolean returns ) {
			super( 0, 0, 0, 0 );
			this.hero = hero;
			this.targetCell = targetCell;
			this.target = Actor.findChar( targetCell );
			this.queue = new ArrayList<>( swords );
			this.mult = mult;
			this.returns = returns;
		}

		@Override
		public void update() {
			super.update();

			if (finished) return;

			//英雄已不可用 → 归还剩余并收尾
			if (hero == null || hero.sprite == null || hero.sprite.parent == null || !hero.isAlive()) {
				abort();
				return;
			}

			timer -= Game.elapsed;
			if (timer <= 0f && !queue.isEmpty()) {
				//目标失效（死亡/移位）→ 重新选取
				if (target != null && (!target.isAlive() || target.pos != targetCell)) {
					targetCell = target.pos;
					target = null;
				}
				if (target == null) {
					target = pickRetarget( targetCell );
				}
				launchNext();
				timer = INTERVAL;
			}

			//已飞行的剑：目标死亡则调转方向
			retargetInFlight();

			if (queue.isEmpty() && activeShots() == 0 && returning == 0) {
				finish();
			}
		}

		/** 仍在飞行中的投掷数（未命中结算）。 */
		private int activeShots() {
			int n = 0;
			for (Shot s : shots) if (!s.landed) n++;
			return n;
		}

		/** 发射下一把剑（从英雄位置）。发射时才从背包扣除这把剑（挨个扣除再扔出）。 */
		private void launchNext() {
			Weapon w = queue.remove( 0 );
			Item d = w.detach( hero.belongings.backpack );
			Shot s = new Shot();
			s.sword = (d instanceof Weapon) ? (Weapon) d : w;
			s.target = target;
			s.cell = (target != null ? target.pos : targetCell);
			shots.add( s );
			fire( s, hero.sprite.center() );
		}

		/** 从 from 处向 Shot 当前目标发射/重定向一次投掷。 */
		private void fire( final Shot s, PointF from ) {
			SwordMissile m = (SwordMissile) hero.sprite.parent.recycle( SwordMissile.class );
			s.sprite = m;
			m.reset( from, com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap.raisedTileCenterToWorld( s.cell ),
					s.sword, new Callback() {
				@Override
				public void call() {
					onHit( s );
				}
			} );
			//剑锋朝向飞行方向（不旋转）+ 粒子拖尾
			m.angularSpeed = 0f;
			m.trail = true;
			m.blazeTrail = false;
		}

		/** 已飞行中的剑：若目标已死亡，则调转方向重新飞向 4 格内可见敌人。 */
		private void retargetInFlight() {
			if (shots.isEmpty()) return;
			Shot nearest = null;
			for (Shot s : shots) {
				if (s.landed) continue;
				if (s.target != null && !s.target.isAlive()) {
					if (nearest == null) nearest = s;
				}
			}
			if (nearest == null) return;

			Char nt = pickRetarget( nearest.cell );
			if (nt == null) return;

			for (Shot s : shots) {
				if (s.landed) continue;
				if (s.target != null && !s.target.isAlive()) {
					//取消当前在飞精灵（不再触发其回调），从当前位置飞向新目标
					PointF from = (s.sprite != null)
							? new PointF( s.sprite.x + s.sprite.width() / 2f, s.sprite.y + s.sprite.height() / 2f )
							: hero.sprite.center();
					if (s.sprite != null) s.sprite.cancel();
					s.target = nt;
					s.cell = nt.pos;
					fire( s, from );
				}
			}
		}

		/** 命中结算。 */
		private void onHit( Shot s ) {
			s.landed = true;

			if (finished) {
				dropSword( s.sword, s.cell, false );
				return;
			}

			Char dst = s.target;
			boolean hit = false;
			if (dst != null && dst.isAlive() && dst != hero) {
				//剑仙·虾哥之英灵：金光期间飞剑沿途伤害（主目标由下面 shoot 结算）
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SpiritBlade spirit =
						hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SpiritBlade.class );
				if (spirit != null) spirit.swordPath( s.sword, dst, mult );
				if (dst.isAlive()) {
					//走完整投掷物链路：Hero.shoot（命中判定 + damageRoll()*mult + 附魔/词条 proc
					//+ 暴击/穿甲 + 突刺/艾黎彗星/橡胶手臂开火等投掷命中触发）
					try {
						hit = hero.shoot( dst, s.sword, mult, 0f, 1f );
					} catch (Throwable t) {
						t.printStackTrace();
					}
					if (hit && spirit != null) spirit.onHit( hero );
				}
			}

			if (returns) {
				//10 级：命中后直接飞回英雄身上（稳定方案）
				flyBack( s.sword, s.cell );
			} else {
				//<10 级：作为真实掉落物落在目标地（可拾回）
				dropSword( s.sword, s.cell, hit );
			}
		}

		/**
		 * 剑飞回英雄身上并收回背包（10 级专属）。
		 */
		private void flyBack( final Weapon sword, int fromCell ) {
			returning++;
			MissileSprite m = (MissileSprite) hero.sprite.parent.recycle( MissileSprite.class );
			m.reset( fromCell, hero.sprite, sword, new Callback() {
				@Override
				public void call() {
					if (!sword.collect()) {
						Dungeon.level.drop( sword, hero.pos ).sprite.drop();
					}
					returning--;
				}
			} );
			m.angularSpeed = 720f;
			m.trail = true;
		}

		/**
		 * 剑作为真实掉落物落在指定格（可拾回）。不再静默收回背包。
		 * 命中时投掷物返回词条照常生效（按概率直接回包，与真实投掷一致）。
		 */
		private void dropSword( Weapon sword, int cell, boolean hit ) {
			if (hit) {
				//词条挑战-投掷物返回：命中后按（护甲+投掷物本体）合计概率直接返回背包
				float affixReturn = AffixStats.throwReturnChance( sword );
				if (affixReturn > 0 && Random.Float() < affixReturn && sword.collect()) {
					GLog.i( Messages.get( MissileWeapon.class, "returned_affix" ) );
					return;
				}
			}
			int c = cell;
			if (c < 0 || c >= Dungeon.level.length()) c = hero.pos;
			//与手动投掷一致：根系感知不自动回收玩家扔出的东西
			sword.thrownByHero = true;
			Dungeon.level.drop( sword, c ).sprite.drop();
		}

		/** 在中心 4 格内、视野可见的敌对单位中随机选一个。 */
		private Char pickRetarget( int center ) {
			if (center < 0 || center >= Dungeon.level.length()) return null;
			PathFinder.buildDistanceMap( center, BArray.not( Dungeon.level.solid, null ), 4 );
			ArrayList<Char> cand = new ArrayList<>();
			for (int i = 0; i < PathFinder.distance.length; i++) {
				if (PathFinder.distance[i] == Integer.MAX_VALUE) continue;
				if (!Dungeon.level.heroFOV[i]) continue;
				Char c = Actor.findChar( i );
				if (c == null || c == hero || !c.isAlive()) continue;
				if (c.alignment != Char.Alignment.ENEMY) continue;
				cand.add( c );
			}
			return cand.isEmpty() ? null : Random.element( cand );
		}

		/** 正常收尾：结束回合（能走到这里说明队列已空，无需归还）。 */
		private void finish() {
			finished = true;
			//队列里即使有残留引用也仍在背包中（未扣除），不能 collect（会复制）
			queue.clear();
			if (hero != null && hero.isAlive()) {
				hero.spendAndNext( 1f );
			}
			kill();
		}

		/** 异常收尾（英雄死亡/离场）：未扣除的剑留在背包里，不消耗回合。 */
		private void abort() {
			finished = true;
			queue.clear();
			kill();
		}
	}

	/**
	 * 「千万剑决」专用投掷精灵：支持取消命中回调。
	 * 用于目标死亡后重定向「已飞行中的剑」——被取消的精灵飞完当前轨迹但不再结算。
	 */
	public static class SwordMissile extends MissileSprite {

		private boolean cancelled = false;

		@Override
		public void reset( PointF from, PointF to, Item item, Callback listener ) {
			cancelled = false;
			super.reset( from, to, item, listener );
		}

		/** 取消命中回调（重定向用）。 */
		public void cancel() {
			cancelled = true;
		}

		@Override
		public void onComplete( Tweener tweener ) {
			if (cancelled) {
				kill();
				return;
			}
			super.onComplete( tweener );
		}
	}

	//==================== 漂浮剑·环绕视觉 ====================

	/**
	 * 漂浮剑环绕视觉：在英雄周围上/下/左/右四个方位显示剑
	 * （取自剑袋内平均攻击力最高的前 N 把，N 随剑袋自身等级提升）。每帧跟随英雄；
	 * 攻击序列进行时交由 SwordAttackSequence 接管精灵位置（漂浮剑本体位移到敌人身上）。
	 */
	public static class FloatingSwordsVisual extends Group {

		private static final float OFFSET = 15f;    //四方位偏移（像素）

		private final Hero hero;
		private final ArrayList<ItemSprite> sprites = new ArrayList<>();
		private final ArrayList<Weapon> current = new ArrayList<>();
		private float phase = 0f;
		private boolean attacking = false;          //攻击序列进行中
		private boolean hidden = false;             //冷却/失活时隐藏

		public FloatingSwordsVisual( Hero hero ) {
			super();
			this.hero = hero;
		}

		/** 依据剑袋内容重建漂浮剑精灵（内容与顺序不变时仅恢复显示）。 */
		public void refresh( Hero hero ) {
			//攻击序列进行中：精灵归序列器控制，不重建（否则会杀掉正在飞行的精灵）
			if (attacking) return;
			ArrayList<Weapon> wanted = floatingSwordList( hero );
			if (sameList( wanted, current )) {
				showAll();
				return;
			}
			for (ItemSprite s : sprites) s.kill();
			sprites.clear();
			clear();
			current.clear();
			for (Weapon w : wanted) {
				ItemSprite s = new ItemSprite( w );
				s.scale.set( FLOAT_SPRITE_SCALE );   //缩小漂浮剑模型
				add( s );
				sprites.add( s );
			}
			current.addAll( wanted );
			showAll();
		}

		private boolean sameList( ArrayList<Weapon> a, ArrayList<Weapon> b ) {
			if (a.size() != b.size()) return false;
			for (int i = 0; i < a.size(); i++) if (a.get( i ) != b.get( i )) return false;
			return true;
		}

		private void showAll() {
			hidden = false;
			for (ItemSprite s : sprites) s.visible = !attacking;
		}

		/** 冷却/失活：隐藏漂浮剑（不改变 attacking 状态）。 */
		public void hideAll() {
			hidden = true;
			for (ItemSprite s : sprites) s.visible = false;
		}

		private void beginAttack() {
			attacking = true;   //不再隐藏漂浮剑：改由序列器驱动精灵本体位移
		}

		private void endAttack() {
			attacking = false;
			showAll();
		}

		/** 触发一次漂浮剑攻击序列（漂浮剑本体依次位移到目标身上攻击）。 */
		public void startAttack( Hero hero, Char target ) {
			if (attacking) return;   //已有一次攻击序列在进行
			if (hero == null || hero.sprite == null || hero.sprite.parent == null) return;
			if (current.isEmpty()) return;
			beginAttack();
			hero.sprite.parent.add( new SwordAttackSequence( this, hero, target ) );
		}

		/** 第 i 把剑的漂浮中心点（不含上下浮动），供攻击序列定位出发/返回位置。 */
		private PointF slotCenter( int i, PointF heroCenter ) {
			float dx = 0f, dy = 0f;
			switch (i % 4) {
				case 0: dy = -OFFSET; break;   //上
				case 1: dy =  OFFSET; break;   //下
				case 2: dx = -OFFSET; break;   //左
				default: dx = OFFSET; break;   //右
			}
			return new PointF( heroCenter.x + dx, heroCenter.y + dy );
		}

		@Override
		public void update() {
			super.update();
			if (hero == null || hero.sprite == null || !hero.isAlive()) {
				kill();
				return;
			}
			if (attacking || hidden || sprites.isEmpty()) return;

			phase += Game.elapsed;
			PointF c = hero.sprite.center();
			for (int i = 0; i < sprites.size(); i++) {
				ItemSprite s = sprites.get( i );
				PointF sc = slotCenter( i, c );
				float bob = (float)Math.sin( phase * 2f + i ) * 2f;   //轻微上下漂浮
				s.x = sc.x - s.width() / 2f;
				s.y = sc.y - s.height() / 2f + bob;
				s.visible = true;
			}
		}
	}

	//==================== 漂浮剑·攻击序列 ====================

	/**
	 * 漂浮剑攻击序列：不使用新的投掷精灵，而是直接驱动**漂浮剑精灵本体**：
	 * 从各自漂浮位置位移到敌人身上 → 命中结算近战攻击 → 位移飞回原位。
	 * 伤害走 hero.attack（临时替换 belongings.weapon 让附魔/词条的 isEquipped 校验通过），
	 * 不消耗玩家回合。目标中途死亡则重选最近的敌人；无目标时该剑留在原地。
	 */
	public static class SwordAttackSequence extends Visual {

		private static final float LAUNCH_INTERVAL = 0.18f;   //相邻两把剑的发射间隔（秒）
		private static final float FLY_DURATION = 0.22f;      //单程飞行时长（秒）

		private final FloatingSwordsVisual visual;
		private final Hero hero;
		private Char target;

		private final ArrayList<Flight> flights = new ArrayList<>();
		private int nextIndex = 0;
		private float launchTimer = 0f;
		private boolean finished = false;

		/** 一把漂浮剑的一次出击（飞出→结算→飞回）。 */
		private static class Flight {
			int slot;              //在漂浮列表中的序号（决定漂浮方位）
			ItemSprite sprite;     //漂浮剑精灵（本体位移）
			Weapon sword;
			Char target;
			PointF home;           //出发时的漂浮中心点
			PointF dest;           //敌人站位中心点
			float t;               //当前段进度 0~1
			int phase;             //0=飞出 1=飞回 2=完成/未发射
		}

		public SwordAttackSequence( FloatingSwordsVisual visual, Hero hero, Char target ) {
			super( 0, 0, 0, 0 );
			this.visual = visual;
			this.hero = hero;
			this.target = target;

			for (int i = 0; i < visual.current.size(); i++) {
				Flight f = new Flight();
				f.slot = i;
				f.sprite = visual.sprites.get( i );
				f.sword = visual.current.get( i );
				f.phase = 2;   //未发射前视为"待在原地"
				flights.add( f );
			}
		}

		@Override
		public void update() {
			super.update();
			if (finished) return;

			if (hero == null || hero.sprite == null || hero.sprite.parent == null || !hero.isAlive()) {
				finish();
				return;
			}

			//依次发射
			launchTimer -= Game.elapsed;
			if (nextIndex < flights.size() && launchTimer <= 0f) {
				launch( flights.get( nextIndex++ ) );
				launchTimer = LAUNCH_INTERVAL;
			}

			int active = 0;
			for (Flight f : flights) {
				if (f.phase < 2) {
					advance( f );
					if (f.phase < 2) active++;
				}
			}

			if (nextIndex >= flights.size() && active == 0) finish();
		}

		/** 发射一把漂浮剑：记录出发点（当前漂浮位）与目标点（敌人身上），进入飞出阶段。 */
		private void launch( Flight f ) {
			Char t = currentTarget();
			if (t == null) return;   //无目标：该剑留在原地（phase 保持 2，不飞出不结算）

			f.target = t;
			f.home = visual.slotCenter( f.slot, hero.sprite.center() );
			f.dest = tileCenter( t.pos );
			f.t = 0f;
			f.phase = 0;
		}

		/** 推进一把剑的飞出/飞回动画；位移到敌人身上时结算伤害。 */
		private void advance( Flight f ) {
			f.t += Game.elapsed / FLY_DURATION;
			if (f.t > 1f) f.t = 1f;

			if (f.phase == 0) {
				place( f.sprite, lerp( f.home.x, f.dest.x, f.t ), lerp( f.home.y, f.dest.y, f.t ) );
				if (f.t >= 1f) {
					resolve( f );          //已位移到敌人身上 → 结算
					f.phase = 1;
					f.t = 0f;
				}
			} else if (f.phase == 1) {
				//飞回：以「当前」漂浮位为终点（英雄可能已移动）
				PointF home = visual.slotCenter( f.slot, hero.sprite.center() );
				place( f.sprite, lerp( f.dest.x, home.x, f.t ), lerp( f.dest.y, home.y, f.t ) );
				if (f.t >= 1f) f.phase = 2;
			}
		}

		/** 命中结算：走完整近战链路（玩家命中率 + 附魔/词条 + 近战天赋/被动/套装）。 */
		private void resolve( Flight f ) {
			Char t = f.target;
			if (t == null || !t.isAlive() || t == hero) t = currentTarget();
			if (t == null) return;

			KindOfWeapon prev = hero.belongings.weapon;
			hero.belongings.weapon = f.sword;
			try {
				hero.attack( t, Random.Float( DMG_MULT_MIN, DMG_MULT_MAX ), 0f, 1f );
			} catch (Throwable ex) {
				ex.printStackTrace();
			} finally {
				hero.belongings.weapon = prev;
			}
		}

		/** 当前有效目标：原目标存活则沿用，否则重选最近的敌人。 */
		private Char currentTarget() {
			if (target != null && target.isAlive() && target != hero) return target;
			target = nearestEnemy( hero );
			return target;
		}

		private static PointF tileCenter( int cell ) {
			return com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap
					.raisedTileCenterToWorld( cell );
		}

		private static float lerp( float a, float b, float t ) {
			return a + (b - a) * t;
		}

		/** 把漂浮剑精灵的中心放到 (cx, cy)。 */
		private static void place( ItemSprite s, float cx, float cy ) {
			s.x = cx - s.width() / 2f;
			s.y = cy - s.height() / 2f;
		}

		private void finish() {
			finished = true;
			if (visual != null) visual.endAttack();
			//一次性序列器：结束后从场景中摘除，避免死亡对象在父节点里不断累积
			killAndErase();
		}
	}

	//==================== 存档 ====================

	private static final String CAST_COOLDOWN_KEY = "cast_cooldown";

	//exp/charge/partialCharge 由 Artifact 基类统一存档，这里仅补充主动技冷却。
	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( CAST_COOLDOWN_KEY, castCooldown );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		castCooldown = bundle.getInt( CAST_COOLDOWN_KEY );
		cooldown = castCooldown;   //同步给基类以在快捷栏显示冷却数字
	}
}
