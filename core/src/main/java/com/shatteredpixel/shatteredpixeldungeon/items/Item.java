/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormHooks;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.Affix;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.TippedDart;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;

public class Item implements Bundlable {

	protected static final String TXT_TO_STRING_LVL		= "%s %+d";
	protected static final String TXT_TO_STRING_X		= "%s x%d";
	
	protected static final float TIME_TO_THROW		= 1.0f;
	protected static final float TIME_TO_PICK_UP	= 1.0f;
	protected static final float TIME_TO_DROP		= 1.0f;
	
	public static final String AC_DROP		= "DROP";
	public static final String AC_THROW		= "THROW";
	/** 骑士·维修匠：背包中的近战武器/防具可直接回收为维修套件。 */
	public static final String AC_RECYCLE	= "RECYCLE";
	/** 剑仙·变化之术：把已鉴定的剑嬗变为同阶的另一把随机剑 */
	public static final String AC_TRANSMUTE	= "TRANSMUTE";
	/** 剑仙·盘古重剑「回收」：消耗近战武器让本命主剑 +1 级 */
	public static final String AC_PANGU_RECYCLE	= "PANGU_RECYCLE";
	
	protected String defaultAction;
	public boolean usesTargeting;

	//TODO should these be private and accessed through methods?
	public int image = 0;
	public int icon = -1; //used as an identifier for items with randomized images
	
	public boolean stackable = false;
	protected int quantity = 1;
	public boolean dropsDownHeap = false;
	
	private int level = 0;

	public boolean levelKnown = false;
	
	public boolean cursed;
	public boolean cursedKnown;

	// 是否已被传奇天赋"白银锻炉"加成过等级（防止掉落重拾重复 +1）
	public boolean silverForgeBonus = false;

	// 传奇天赋「词缀添加」：该物品的词缀数上限的永久减少量（默认 0；随物品入档）。
	private int affixCapPenalty = 0;

	// 传奇天赋「修改现实」：临时等级加成（仅战斗中由 RealityAlterTracker 设置，不入档）。
	public int tempLevelBonus = 0;

	// 附魔「登神长阶」：临时等级加成（由 AscensionTracker 按层数同步，不入档）。
	public int ascensionLevelBonus = 0;

	// 传奇天赋·根系感知：这颗是不是玩家自己扔/放下的（草坪自动拾取要跳过它）。
	// 临时标记，不入存档——读档后当作"不是自己扔的"，只是多捡一次而已，不值得为它占存档字段。
	public boolean thrownByHero = false;
	
	// Unique items persist through revival
	public boolean unique = false;

	// These items are preserved even if the hero's inventory is lost via unblessed ankh
	// this is largely set by the resurrection window, items can override this to always be kept
	public boolean keptThoughLostInvent = false;

	// 该物品不可被怪物词条「物品击落」从背包击落，也不可被怪物偷取（如变怪物挑战的技能书装置）
	public boolean protectedFromLooting = false;

	// 变怪物挑战·雪原哥布林：形态发放的绑定武器（木棒/普通长矛）——可卸下/可消除，
	// 但一旦落到地上（丢弃或投掷落地）即直接销毁、不生成地面物品。随物品入档。
	public boolean mobFormBound = false;

	// 变怪物挑战·雪原哥布林·有备无患：扔矛时复制并装备的那支"复制体"标记
	// （计时到期或拾回任意矛即移除；随物品入档，保证读档后仍能正确移除）。
	public boolean talentSpearCopy = false;

	// 变怪物挑战·形态强制换装：原武器被卸下后暂存于背包（背包满则落地）的标记。
	// 离开形态时按此标记找回并重新装备；随物品入档，避免与 MobFormState 双份序列化。
	public boolean mobFormStashed = false;
	// 暂存时是否来自副手武器槽（恢复时回到副手，避免主/副槽互换）。
	public boolean mobFormStashedSecond = false;

	// whether an item can be included in heroes remains
	public boolean bones = false;

	public int customNoteID = -1;
	
	public static final Comparator<Item> itemComparator = new Comparator<Item>() {
		@Override
		public int compare( Item lhs, Item rhs ) {
			return Generator.Category.order( lhs ) - Generator.Category.order( rhs );
		}
	};
	
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = new ArrayList<>();
		actions.add( AC_DROP );
		actions.add( AC_THROW );
		//骑士·维修匠：背包中的每件近战武器/防具各自追加「回收」按钮（无需先拿维护套装）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
				.canRecycle(this, hero)){
			actions.add( AC_RECYCLE );
		}
		//强化石·战士方向A【不灭之盾】：盾牌追加主动激活按钮（冷却就绪时显示）
		StoneDirectionFuncs.appendShieldActions( this, hero, actions );
		//剑仙·变化之术：已鉴定且冷却就绪的剑追加「嬗变」按钮
		if (com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
				.canTransmute( this, hero )){
			actions.add( AC_TRANSMUTE );
		}
		//剑仙·盘古重剑：背包中的近战武器追加「回收」按钮（主剑除外）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
				.canRecycleToMainSword( this, hero )){
			actions.add( AC_PANGU_RECYCLE );
		}
		return actions;
	}

	public String actionName(String action, Hero hero){
		//强化石·战士方向A【不灭之盾】：接管按钮名（避免 NO TEXT FOUND）
		String shieldActionName = StoneDirectionFuncs.shieldActionName( action );
		if (shieldActionName != null) return shieldActionName;
		return Messages.get(this, "ac_" + action);
	}

	public final boolean doPickUp( Hero hero ) {
		return doPickUp( hero, hero.pos );
	}

	public boolean doPickUp(Hero hero, int pos) {
		//带锁房间门未打开时，禁止拾取房内物品
		if (Dungeon.level.isInUnopenedLockedRoom(pos)) {
			GLog.w(Messages.get(Level.class, "locked_room_pickup"));
			return false;
		}
		if (collect( hero.belongings.backpack )) {
			//回到背包里就不再是"地上的东西"了，标记清掉
			thrownByHero = false;
			//变怪物挑战·雪原哥布林·有备无患：拾回任意矛 → 装备中的复制体消失
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.onPickUpSpear( hero, this );

			//传奇天赋：白银锻炉（下 3 次获得的任意装备等级 +1）
			LegendTalentFuncs.trySilverForgeUpgrade( hero, this );
			//强化石·战士方向B【掷盾】：拾取掷出的盾牌时若手上没有武器，直接装备（不消耗回合）
			StoneDirectionFuncs.tryAutoEquipThrownShield( hero, this );

			//成就「鉴查百剑」：跨局累积拾取的剑类武器
			Badges.countSwordPickup( this );

			GameScene.pickUp( this, pos );
			Sample.INSTANCE.play( Assets.Sounds.ITEM );
			hero.spendAndNext( pickupDelay() );
			return true;
			
		} else {
			return false;
		}
	}
	
	public void doDrop( Hero hero ) {
		hero.spendAndNext(TIME_TO_DROP);
		int pos = hero.pos;
		Item dropped = detachAll(hero.belongings.backpack);
		//变怪物挑战·雪原哥布林：形态绑定武器丢到地上即直接销毁（不生成地面物品）
		if (dropped.mobFormBound){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormGear.discardBound( hero, dropped );
			return;
		}
		//传奇天赋·根系感知：自己放下的东西也别自动捡回来（和扔出去一个待遇）
		dropped.thrownByHero = true;
		Dungeon.level.drop(dropped, pos).sprite.drop(pos);
	}

	//resets an item's properties, to ensure consistency between runs
	public void reset(){
		keptThoughLostInvent = false;
		//形态绑定/暂存标记只属于本局：进骸骨堆等跨局场景必须清空，避免下一局拿到“绑定武器”
		mobFormBound = false;
		mobFormStashed = false;
		mobFormStashedSecond = false;
	}

	public boolean keptThroughLostInventory(){
		return keptThoughLostInvent;
	}

	public void doThrow( Hero hero ) {
		GameScene.selectCell(thrower);
	}
	
	public void execute( Hero hero, String action ) {

		GameScene.cancel();
		curUser = hero;
		curItem = this;

		//观察者防守·生能陷阱（2026-11-01）：卷轴(READ)/食物(EAT)/种子(PLANT)的使用收口。
		//药水不走这里（Potion.drink 自己记），投掷物走 Item.aiThrow。没挂状态时内部直接返回。
		if ("READ".equals( action ) || "EAT".equals( action ) || "PLANT".equals( action )) {
			com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.onItemUsed( name() );
		}

		//强化石·战士方向A【不灭之盾】：盾牌主动激活（2/3 回合内完全格挡 1/2 次，随后进入 50 回合冷却）
		if (StoneDirectionFuncs.handleShieldAction( hero, this, action )) {
			return;
		}

		//骑士·维修匠：直接把这件近战武器/防具转化为维修套件。
		//必须限定 canRecycle，其他自带「回收」动作的物品（如回收锻炉神器）交由其子类自行处理。
		if (action.equals( AC_RECYCLE )
				&& com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
						.canRecycle(this, hero)) {
			com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
					.recycleItem(hero, this);
			return;

		} else if (action.equals( AC_TRANSMUTE )
				&& com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
						.canTransmute(this, hero)) {
			//剑仙·变化之术：嬗变为同阶的另一把随机剑
			com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
					.transmute(hero, this);
			return;

		} else if (action.equals( AC_PANGU_RECYCLE )
				&& com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
						.canRecycleToMainSword(this, hero)) {
			//剑仙·盘古重剑：回收该近战武器，主剑 +1 级
			com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
					.recycleToMainSword(hero, this);
			return;

		} else if (action.equals( AC_DROP )) {

			if (hero.belongings.backpack.contains(this) || isEquipped(hero)) {
				if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm
						.isLockedWeaponSlot( hero, this )){
					GLog.w( name() + "无法丢弃" );
					return;
				}
				//机甲变身的临时武器（DM300 发射器 / 终结者钻头）不可丢弃
				if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm
						.isTemporaryMorphWeapon( this )){
					GLog.w( name() + "无法丢弃" );
					return;
				}
				doDrop(hero);
			}

		} else if (action.equals( AC_THROW )) {

			//机甲变身的临时武器（DM300 发射器 / 终结者钻头）不可投掷
			if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm
					.isTemporaryMorphWeapon( this )){
				GLog.w( name() + "无法投掷" );
				return;
			}

			//变怪物挑战：形态强制主武器不可投掷（否则落地后形态兜底又补发一把 → 无限刷）
			if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm
					.isForcedMainWeapon( hero, this )){
				GLog.w( name() + "无法投掷" );
				return;
			}
			//变怪物挑战：超巨型史莱姆形态禁用投掷武器（拒绝+提示；药水/卷轴等非武器投掷照常）
			if (this instanceof Weapon && MobFormHooks.blockThrowing( hero )){
				GLog.w( "超巨型史莱姆的体型无法使用投掷武器" );
				return;
			}
			//变怪物挑战·寄居蟹·缩壳：无法进行任何攻击（含投掷武器）
			if (this instanceof Weapon
					&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.blocksWeaponThrowing( hero )){
				GLog.w( "缩壳状态：无法进行任何攻击" );
				return;
			}
			
			//强化石·战士方向B【掷盾】：装备中的盾牌先自动收回背包再投掷（投掷流程从背包取出，否则物品会复制）
			if (StoneDirectionFuncs.prepareShieldThrow( hero, this )) {
				return;
			}
			
			if (hero.belongings.backpack.contains(this) || isEquipped(hero)) {
				doThrow(hero);
			}
			
		}
	}

	//can be overridden if default action is variable
	public String defaultAction(){
		return defaultAction;
	}

	/**
	 * 可切换形态的武器返回其“切换”动作常量（如宗门神器的切换弹种、DM300 发射器的切换弹药）；
	 * 默认 null = 不可切换。快捷栏对同一槽位的第二次点击会执行该动作（见 QuickSlotButton）。
	 */
	public String switchAction(){
		return null;
	}

	/**
	 * 快捷栏同一槽位连点切换所需的点击次数（默认 2 = 双击切换）。
	 * 覆写为 3 可让"连点两下"保留原版使用逻辑（如宗门神器：连点两下=自动投掷，连点三下=切换弹种）。
	 */
	public int switchTapCount(){
		return 2;
	}

	/**
	 * 快捷栏长按/右键是否由物品自行处理（如宗门神器打开弹种选择窗）。
	 * 返回 true 时不再打开"选择背包物品替换快捷栏"。
	 */
	public boolean openQuickSlotSwitchWindow(){
		return false;
	}
	
	public void execute( Hero hero ) {
		String action = defaultAction();
		if (action != null) {
			execute(hero, defaultAction());
		}
	}
	
	protected void onThrow( int cell ) {
		//变怪物挑战·雪原哥布林（长矛）：**近战矛**投出的结算入口（长矛投掷伤害 / +2 残废 / 穿透 / 有备无患）
		//（只对非投掷武器生效：ThrowingSpear 等 MissileWeapon 走 MissileWeapon.onThrow 自己的钩子，避免双触发）
		//必须先于「绑定武器落地销毁」判定：投出的绑成长矛由「1 回合后返回」接管时不应被销毁。
		if (!(this instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon)){
			//有备无患（2026-10-19 改造）：投出的矛由「1 回合后返回」接管 → **不落地**（返回时装备/入包/落地，绝不复制）
			if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
					.onHeroMeleeSpearThrow( curUser, this, cell )){
				return;
			}
		}
		//变怪物挑战·雪原哥布林：形态绑定武器投掷落地即销毁（不生成地面物品，防止变形补发刷武器）
		if (mobFormBound) {
			if (curUser instanceof Hero) {
				com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormGear
						.discardBound( (Hero) curUser, this );
			} else {
				quantity( 0 );
			}
			return;
		}
		//传奇天赋·根系感知：记下"这颗是我自己扔出去的"，落地后自动拾取要跳过它
		thrownByHero = curUser != null && curUser == Dungeon.hero;
		Heap heap = Dungeon.level.drop( this, cell );
		if (!heap.isEmpty()) {
			heap.sprite.drop( cell );
		}
	}
	
	//takes two items and merges them (if possible)
	public Item merge( Item other ){
		if (isSimilar( other )){
			quantity += other.quantity;
			other.quantity = 0;
		}
		return this;
	}
	
	/**
	 * 变怪物挑战·形态强制换装：强制从装备位卸下本物品（无视诅咒/失物限制），
	 * 并放入背包（背包满则落地，仍可拾取）。仅用于形态锁定时替换武器，
	 * 不改变正常玩家的卸装规则。
	 */
	public boolean forceUnequipFromHero( Hero hero ){
		if (hero == null || hero.belongings == null){
			return false;
		}
		boolean second = hero.belongings.secondWep == this;
		if (second){
			hero.belongings.secondWep = null;
		} else if (hero.belongings.weapon == this){
			hero.belongings.weapon = null;
		}
		onDetach();
		Dungeon.quickslot.clearItem( this );
		updateQuickslot();
		boolean wasKept = keptThoughLostInvent;
		keptThoughLostInvent = true;
		boolean collected = collect( hero.belongings.backpack );
		keptThoughLostInvent = wasKept;
		if (!collected && Dungeon.level != null && hero.pos >= 0){
			Dungeon.level.drop( this, hero.pos ).sprite.drop();
		}
		return collected;
	}

	public boolean collect( Bag container ) {

		if (quantity <= 0){
			return true;
		}

		ArrayList<Item> items = container.items;

		if (items.contains( this )) {
			return true;
		}

		for (Item item:items) {
			if (item instanceof Bag && ((Bag)item).canHold( this )) {
				if (collect( (Bag)item )){
					return true;
				}
			}
		}

		if (!container.canHold(this)){
			return false;
		}
		
		if (stackable) {
			for (Item item:items) {
				if (isSimilar( item )) {
					item.merge( this );
					Item.updateQuickslot();
					if (Dungeon.hero != null && Dungeon.hero.isAlive()) {
						Badges.validateItemLevelAquired( this );
						Talent.onItemCollected(Dungeon.hero, item);
						if (isIdentified()) {
							Catalog.setSeen(getClass());
							Statistics.itemTypesDiscovered.add(getClass());
						}
					}
					if (TippedDart.lostDarts > 0){
						Dart d = new Dart();
						d.quantity(TippedDart.lostDarts);
						TippedDart.lostDarts = 0;
						if (!d.collect()){
							//have to handle this in an actor as we can't manipulate the heap during pickup
							Actor.add(new Actor() {
								{ actPriority = VFX_PRIO; }
								@Override
								protected boolean act() {
									Dungeon.level.drop(d, Dungeon.hero.pos).sprite.drop();
									Actor.remove(this);
									return true;
								}
							});
						}
					}
					return true;
				}
			}
		}

		if (Dungeon.hero != null && Dungeon.hero.isAlive()) {
			Badges.validateItemLevelAquired( this );
			Talent.onItemCollected( Dungeon.hero, this );
			if (isIdentified()){
				Catalog.setSeen(getClass());
				Statistics.itemTypesDiscovered.add(getClass());
			}
		}

		items.add( this );
		Dungeon.quickslot.replacePlaceholder(this);
		Collections.sort( items, itemComparator );
		updateQuickslot();
		//传奇天赋·荆棘护甲（2026-11-04）：护甲入包后检查「待附魔」——下 2 件自动附魔荆棘刻印
		com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onArmorCollected( this );
		//传说天赋·我独自升级（2026-11-19）：第 3 次选择后，新获得的近战武器直接销毁
		com.shatteredpixel.shatteredpixeldungeon.actors.legend.SoloLevelingTracker.onItemCollected( this );
		//成就「惊人词缀」：拾取/入包后检查是否已持有一件 6 词缀全红的装备
		com.shatteredpixel.shatteredpixeldungeon.Badges.validateAmazingAffix();
		return true;

	}
	
	public final boolean collect() {
		return collect( Dungeon.hero.belongings.backpack );
	}
	
	//returns a new item if the split was sucessful and there are now 2 items, otherwise null
	public Item split( int amount ){
		if (amount <= 0 || amount >= quantity()) {
			return null;
		} else {
			//pssh, who needs copy constructors?
			Item split = Reflection.newInstance(getClass());
			
			if (split == null){
				return null;
			}
			
			Bundle copy = new Bundle();
			this.storeInBundle(copy);
			split.restoreFromBundle(copy);
			split.quantity(amount);
			quantity -= amount;
			
			return split;
		}
	}

	public Item duplicate(){
		Item dupe = Reflection.newInstance(getClass());
		if (dupe == null){
			return null;
		}
		Bundle copy = new Bundle();
		this.storeInBundle(copy);
		dupe.restoreFromBundle(copy);
		return dupe;
	}
	
	public final Item detach( Bag container ) {
		
		if (quantity <= 0) {
			
			return null;
			
		} else
		if (quantity == 1) {

			if (stackable){
				Dungeon.quickslot.convertToPlaceholder(this);
			}

			return detachAll( container );
			
		} else {
			
			
			Item detached = split(1);
			updateQuickslot();
			if (detached != null) detached.onDetach( );
			return detached;
			
		}
	}
	
	public final Item detachAll( Bag container ) {
		Dungeon.quickslot.clearItem( this );

		for (Item item : container.items) {
			if (item == this) {
				container.items.remove(this);
				item.onDetach();
				container.grabItems(); //try to put more items into the bag as it now has free space
				updateQuickslot();
				return this;
			} else if (item instanceof Bag) {
				Bag bag = (Bag)item;
				if (bag.contains( this )) {
					return detachAll( bag );
				}
			}
		}

		updateQuickslot();
		return this;
	}
	
	public boolean isSimilar( Item item ) {
		return getClass() == item.getClass();
	}

	protected void onDetach(){}

	//returns the true level of the item, ignoring all modifiers aside from upgrades
	public final int trueLevel(){
		return level;
	}

	//returns the persistant level of the item, only affected by modifiers which are persistent (e.g. curse infusion)
	public int level(){
		return level;
	}
	
	//returns the level of the item, after it may have been modified by temporary boosts/reductions
	//note that not all item properties should care about buffs/debuffs! (e.g. str requirement)
	public int buffedLvl(){
		int lvl;
		//only the hero can be affected by Degradation
		if (Dungeon.hero != null && Dungeon.hero.buff( Degrade.class ) != null
			&& (isEquipped( Dungeon.hero ) || Dungeon.hero.belongings.contains( this ))) {
			lvl = Degrade.reduceLevel(level());
		} else {
			lvl = level();
		}
		//传奇天赋「修改现实」：临时等级加成（仅战斗中，由 RealityAlterTracker 设置/清除）
		if (tempLevelBonus != 0) lvl += tempLevelBonus;
		//附魔「登神长阶」：击杀叠加的临时等级（由 AscensionTracker 设置/清除）
		if (ascensionLevelBonus != 0) lvl += ascensionLevelBonus;
		return lvl;
	}

	public Item level( int value ){
		level = value;

		updateQuickslot();

		return this;
	}
	
	public Item upgrade() {
		
		this.level++;

		updateQuickslot();
		
		return this;
	}
	
	final public Item upgrade( int n ) {
		for (int i=0; i < n; i++) {
			upgrade();
		}
		
		return this;
	}
	
	public Item degrade() {
		
		this.level--;
		
		return this;
	}
	
	final public Item degrade( int n ) {
		for (int i=0; i < n; i++) {
			degrade();
		}
		
		return this;
	}
	
	public int visiblyUpgraded() {
		return levelKnown ? level() : 0;
	}

	public int buffedVisiblyUpgraded() {
		return levelKnown ? buffedLvl() : 0;
	}
	
	public boolean visiblyCursed() {
		return cursed && cursedKnown;
	}
	
	public boolean isUpgradable() {
		return true;
	}
	
	public boolean isIdentified() {
		return levelKnown && cursedKnown;
	}
	
	public boolean isEquipped( Hero hero ) {
		return false;
	}

	public final Item identify(){
		return identify(true);
	}

	public Item identify( boolean byHero ) {

		if (byHero && Dungeon.hero != null && Dungeon.hero.isAlive()){
			Catalog.setSeen(getClass());
			Statistics.itemTypesDiscovered.add(getClass());
		}

		levelKnown = true;
		cursedKnown = true;
		Item.updateQuickslot();
		
		return this;
	}
	
	public void onHeroGainExp( float levelPercent, Hero hero ){
		//do nothing by default
	}
	
	public static void evoke( Hero hero ) {
		hero.sprite.emitter().burst( Speck.factory( Speck.EVOKE ), 5 );
	}

	public String title() {

		String name = name();

		if (visiblyUpgraded() != 0)
			name = Messages.format( TXT_TO_STRING_LVL, name, visiblyUpgraded()  );

		if (quantity > 1)
			name = Messages.format( TXT_TO_STRING_X, name, quantity );

		return name;

	}
	
	public String name() {
		return trueName();
	}
	
	public final String trueName() {
		return Messages.get(this, "name");
	}
	
	public int image() {
		return image;
	}
	
	/**
	 * 物品信息窗口标题的可选颜色覆写（新增四件武器：铁飞刀变体着色）。
	 * 返回 -1 表示不覆写，沿用默认的等级取色逻辑（见 WndInfoItem.fillFields）。
	 */
	public int infoTitleColor() {
		return -1;
	}
	
	public ItemSprite.Glowing glowing() {
		return null;
	}

	public Emitter emitter() { return null; }
	
	public String info() {

		if (Dungeon.hero != null) {
			Notes.CustomRecord note = Notes.findCustomRecord(customNoteID);
			if (note != null) {
				//we swap underscore(0x5F) with low macron(0x2CD) here to avoid highlighting in the item window
				return Messages.get(this, "custom_note", note.title().replace('_', 'ˍ')) + "\n\n" + desc();
			} else {
				note = Notes.findCustomRecord(getClass());
				if (note != null) {
					//we swap underscore(0x5F) with low macron(0x2CD) here to avoid highlighting in the item window
					return Messages.get(this, "custom_note_type", note.title().replace('_', 'ˍ')) + "\n\n" + desc();
				}
			}
		}

		return desc();
	}
	
	public String desc() {
		return Messages.get(this, "desc");
	}
	
	public int quantity() {
		return quantity;
	}
	
	public Item quantity( int value ) {
		quantity = value;
		return this;
	}

	//item's value in gold coins
	public int value() {
		return 0;
	}

	//item's value in energy crystals
	public int energyVal() {
		return 0;
	}
	
	public Item virtual(){
		Item item = Reflection.newInstance(getClass());
		if (item == null) return null;
		
		item.quantity = 0;
		item.level = level;
		return item;
	}
	
	public Item random() {
		return this;
	}
	
	public String status() {
		return quantity != 1 ? Integer.toString( quantity ) : null;
	}

	public static void updateQuickslot() {
		GameScene.updateItemDisplays = true;
	}
	
	private static final String QUANTITY		= "quantity";
	private static final String LEVEL			= "level";
	private static final String LEVEL_KNOWN		= "levelKnown";
	private static final String CURSED			= "cursed";
	private static final String CURSED_KNOWN	= "cursedKnown";
	private static final String QUICKSLOT		= "quickslotpos";
	private static final String KEPT_LOST       = "kept_lost";
	private static final String CUSTOM_NOTE_ID = "custom_note_id";
	private static final String SILVER_FORGE_BONUS = "silver_forge_bonus";
	private static final String AFFIX_IDS       = "affix_ids";
	private static final String AFFIX_VALS      = "affix_vals";
	private static final String AFFIX_COOLDOWNS = "affix_cooldowns";
	private static final String AFFIX_CAP_PENALTY = "affix_cap_penalty";
	/** 变怪物挑战·雪原哥布林：形态绑定武器标记（丢地销毁用；随物品入档）。 */
	private static final String MOB_FORM_BOUND = "mob_form_bound";
	/** 变怪物挑战·雪原哥布林·有备无患：复制体标记（随物品入档）。 */
	private static final String TALENT_SPEAR_COPY = "talent_spear_copy";
	private static final String MOB_FORM_STASHED = "mob_form_stashed";
	private static final String MOB_FORM_STASHED_SECOND = "mob_form_stashed_second";

	//================ 词条（词条挑战；生成时掷点，随物品入档） ================

	/** 词条列表（[编号, 数值]；null/空 = 无词条）。 */
	private ArrayList<int[]> affixes = null;

	public boolean hasAffixes(){
		return affixes != null && !affixes.isEmpty();
	}

	public void addAffix(int id, int value){
		if (affixes == null) affixes = new ArrayList<>();
		affixes.add(new int[]{id, value});
		//成就「惊人词缀」：新增词缀后检查该物品是否已满足 6 词缀全红
		com.shatteredpixel.shatteredpixeldungeon.Badges.validateAmazingAffix();
		//成就「过激忘词」：给「当前已装备」的物品加词条 ⇒ 本局判定作废
		//（覆盖 新华字典 / 传奇天赋·词缀添加 / 巨魔锻造师 / 开局奖励 等所有经 addAffix 的路径）
		if (Dungeon.hero != null && isEquipped( Dungeon.hero )){
			Badges.markForgetWordDirty();
		}
	}

	/** 某编号词条的数值（无则 0）。 */
	public int affixValue(int id){
		if (affixes != null){
			for (int[] a : affixes){
				if (a[0] == id) return a[1];
			}
		}
		return 0;
	}

	public ArrayList<int[]> affixes(){
		return affixes;
	}

	/** 传奇天赋「词缀添加」：该物品的词缀数上限的永久减少量。 */
	public int affixCapPenalty(){
		return affixCapPenalty;
	}

	/** 传奇天赋「词缀添加」：把该物品的词缀数上限永久再减少 1。 */
	public void increaseAffixCapPenalty(){
		affixCapPenalty++;
	}

	/** 词条描述行（鉴定后显示；无词条/未鉴定返回空串）。 */
	public String affixInfo(){
		if (!isIdentified() || !hasAffixes()) return "";
		StringBuilder info = new StringBuilder();
		for (int[] a : affixes){
			Affix affix = Affix.byId(a[0]);
			if (affix == null) continue;
			if (info.length() > 0) info.append("\n");
			info.append(Messages.get(Affix.class, "line", affix.displayName(),
					"{" + affix.colorTag(a[1]) + ":" + affix.valueText(a[1]) + "}"));
		}
		return info.toString();
	}

	//================ 词条内置冷却（第三期战斗词条 49~53；随物品入档） ================

	/** 词条冷却表：词条编号 → 剩余回合（null/空 = 无冷却中）。 */
	private HashMap<Integer,Integer> affixCooldowns = null;

	/** 该编号词条是否冷却中。 */
	public boolean affixOnCooldown(int id){
		return affixCooldowns != null && affixCooldowns.getOrDefault(id, 0) > 0;
	}

	/** 该编号词条的冷却剩余回合（无冷却返回 0）。用于"装备形态转换"时搬运冷却状态。 */
	public int affixCooldownRemaining(int id){
		return affixCooldowns == null ? 0 : affixCooldowns.getOrDefault(id, 0);
	}

	/** 设置词条冷却（剩余回合；由 AffixCooldownTicker 每回合统一递减）。 */
	public void setAffixCooldown(int id, int turns){
		if (turns <= 0) return;
		if (affixCooldowns == null) affixCooldowns = new HashMap<>();
		affixCooldowns.put(id, turns);
	}

	/**
	 * 词条冷却递减一回合（英雄回合，由 AffixCooldownTicker 统一驱动）。
	 * 返回是否仍有未结束的冷却（供 ticker 决定去留）。
	 */
	public boolean tickAffixCooldowns(){
		if (affixCooldowns == null || affixCooldowns.isEmpty()) return false;
		affixCooldowns.replaceAll((k, v) -> Math.max(0, v - 1));
		affixCooldowns.values().removeIf(v -> v <= 0);
		return !affixCooldowns.isEmpty();
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		bundle.put( QUANTITY, quantity );
		bundle.put( LEVEL, level );
		bundle.put( LEVEL_KNOWN, levelKnown );
		bundle.put( CURSED, cursed );
		bundle.put( CURSED_KNOWN, cursedKnown );
		if (Dungeon.quickslot.contains(this)) {
			bundle.put( QUICKSLOT, Dungeon.quickslot.getSlot(this) );
		}
		bundle.put( KEPT_LOST, keptThoughLostInvent );
		if (customNoteID != -1)     bundle.put(CUSTOM_NOTE_ID, customNoteID);
		bundle.put( SILVER_FORGE_BONUS, silverForgeBonus );
		if (mobFormBound)           bundle.put( MOB_FORM_BOUND, mobFormBound );
		if (talentSpearCopy)        bundle.put( TALENT_SPEAR_COPY, talentSpearCopy );
		if (mobFormStashed)         bundle.put( MOB_FORM_STASHED, mobFormStashed );
		if (mobFormStashedSecond)   bundle.put( MOB_FORM_STASHED_SECOND, mobFormStashedSecond );
		if (affixCapPenalty != 0)   bundle.put( AFFIX_CAP_PENALTY, affixCapPenalty );
		if (hasAffixes()){
			int[] ids = new int[affixes.size()];
			int[] vals = new int[affixes.size()];
			for (int i = 0; i < affixes.size(); i++){
				ids[i] = affixes.get(i)[0];
				vals[i] = affixes.get(i)[1];
			}
			bundle.put( AFFIX_IDS, ids );
			bundle.put( AFFIX_VALS, vals );
		}
		if (affixCooldowns != null && !affixCooldowns.isEmpty()){
			int[] cds = new int[affixCooldowns.size() * 2];
			int i = 0;
			for (HashMap.Entry<Integer,Integer> e : affixCooldowns.entrySet()){
				cds[i++] = e.getKey();
				cds[i++] = e.getValue();
			}
			bundle.put( AFFIX_COOLDOWNS, cds );
		}
	}
	
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		quantity	= bundle.getInt( QUANTITY );
		levelKnown	= bundle.getBoolean( LEVEL_KNOWN );
		cursedKnown	= bundle.getBoolean( CURSED_KNOWN );
		
		int level = bundle.getInt( LEVEL );
		if (level > 0) {
			upgrade( level );
		} else if (level < 0) {
			degrade( -level );
		}
		
		cursed	= bundle.getBoolean( CURSED );

		//only want to populate slots when restoring belongings
		if (Belongings.bundleRestoring) {
			if (bundle.contains(QUICKSLOT)) {
				Dungeon.quickslot.setSlot(bundle.getInt(QUICKSLOT), this);
			}
		}

		keptThoughLostInvent = bundle.getBoolean( KEPT_LOST );
		if (bundle.contains(CUSTOM_NOTE_ID))    customNoteID = bundle.getInt(CUSTOM_NOTE_ID);
		if (bundle.contains( MOB_FORM_BOUND ))   mobFormBound = bundle.getBoolean( MOB_FORM_BOUND );
		if (bundle.contains( TALENT_SPEAR_COPY )) talentSpearCopy = bundle.getBoolean( TALENT_SPEAR_COPY );
		if (bundle.contains( MOB_FORM_STASHED )) mobFormStashed = bundle.getBoolean( MOB_FORM_STASHED );
		if (bundle.contains( MOB_FORM_STASHED_SECOND )) mobFormStashedSecond = bundle.getBoolean( MOB_FORM_STASHED_SECOND );
		silverForgeBonus = bundle.getBoolean( SILVER_FORGE_BONUS );
		affixCapPenalty = bundle.contains( AFFIX_CAP_PENALTY ) ? bundle.getInt( AFFIX_CAP_PENALTY ) : 0;

		if (bundle.contains( AFFIX_IDS )){
			int[] ids = bundle.getIntArray( AFFIX_IDS );
			int[] vals = bundle.getIntArray( AFFIX_VALS );
			int n = Math.min(ids.length, vals.length);
			if (n > 0){
				affixes = new ArrayList<>();
				for (int i = 0; i < n; i++){
					affixes.add(new int[]{ids[i], vals[i]});
				}
			}
		}
		if (bundle.contains( AFFIX_COOLDOWNS )){
			int[] cds = bundle.getIntArray( AFFIX_COOLDOWNS );
			for (int i = 0; i + 1 < cds.length; i += 2){
				setAffixCooldown( cds[i], cds[i+1] );
			}
		}
	}

	public int targetingPos( Hero user, int dst ){
		return throwPos( user, dst );
	}

	public int throwPos( Hero user, int dst){
		//机关师·沙袋建筑（F2）：玩家投掷物可穿透自己的沙袋，落点计算时忽略沙袋所在格
		return new Ballistica( user.pos, dst, Ballistica.PROJECTILE,
				com.shatteredpixel.shatteredpixeldungeon.actors.engineer.Sandbag.ignoredByPlayer() ).collisionPos;
	}

	public void throwSound(){
		Sample.INSTANCE.play(Assets.Sounds.MISS, 0.6f, 0.6f, 1.5f);
	}
	
	/**
	 * 连发抑制回合结算：为 true 时，本次 cast 的动画回调不结算回合（不调用 spendAndNext/next），
	 * 由发起方（如诸葛连弩的后续发）统一结算 1 回合。cast 入口即时快照，后续改动不影响本次投掷。
	 * 默认 false，对既有投掷行为零影响；不进存档（Item.storeInBundle 为显式写字段）。
	 */
	public boolean castNoTurnSpend = false;

	public void cast( final Hero user, final int dst ) {
		
		//变怪物挑战：超巨型史莱姆禁投掷的兜底拦截（防瞄准/自动投掷等路径绕过 execute 入口）
		if (this instanceof Weapon && MobFormHooks.blockThrowing( user )){
			GLog.w( "超巨型史莱姆的体型无法使用投掷武器" );
			return;
		}
		//变怪物挑战·寄居蟹·缩壳：投掷兜底拦截（同 execute 入口口径）
		if (this instanceof Weapon
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.blocksWeaponThrowing( user )){
			GLog.w( "缩壳状态：无法进行任何攻击" );
			return;
		}
		
		final int cell = throwPos( user, dst );
		user.sprite.zap( cell );
		user.busy();

		throwSound();

		Char enemy = Actor.findChar( cell );
		QuickSlotButton.target(enemy);
		
		final float delay = castDelay(user, cell);
		//本次投掷是否结算回合：入口即时快照，避免异步回调读取到后续改动
		final boolean noTurnSpend = this.castNoTurnSpend;

		if (enemy != null) {
			((MissileSprite) user.sprite.parent.recycle(MissileSprite.class)).
					reset(user.sprite,
							enemy.sprite,
							this,
							new Callback() {
						@Override
						public void call() {
							curUser = user;
							Item i = Item.this.detach(user.belongings.backpack);
							if (i != null){
								//强化石·战士方向B【掷盾】：先结算投掷伤害（走标准投掷管线），再判回收/落地
								StoneDirectionFuncs.onShieldThrownHit(user, i, cell);
								//强化石·战士方向B【掷盾】：命中后按概率直接收回背包（+1:50% / +2:80%），否则落地成掉落物
								if (!StoneDirectionFuncs.tryReturnThrownShield(user, i)) i.onThrow(cell);
							}
							//强化石·战士方向B：即兴投掷的致盲效果被掷盾替换，该方向下不再触发致盲
							if (curUser.hasTalent(Talent.IMPROVISED_PROJECTILES)
									&& !StoneDirectionFuncs.improvisedProjectilesReplaced(curUser)
									&& !(Item.this instanceof MissileWeapon)
									&& curUser.buff(Talent.ImprovisedProjectileCooldown.class) == null){
								if (enemy != null && enemy.alignment != curUser.alignment){
									Sample.INSTANCE.play(Assets.Sounds.HIT);
									Buff.affect(enemy, Blindness.class, 1f + curUser.pointsInTalent(Talent.IMPROVISED_PROJECTILES));
									Buff.affect(curUser, Talent.ImprovisedProjectileCooldown.class, 50f);
								}
							}
							if (noTurnSpend){
								//连发：本次投掷不结算回合（由连发器统一结算 1 回合）
							} else if (user.buff(Talent.LethalMomentumTracker.class) != null){
								user.buff(Talent.LethalMomentumTracker.class).detach();
								user.next();
							} else {
								user.spendAndNext(delay);
							}
						}
					});
		} else {
			((MissileSprite) user.sprite.parent.recycle(MissileSprite.class)).
					reset(user.sprite,
							cell,
							this,
							new Callback() {
						@Override
						public void call() {
							curUser = user;
							Item i = Item.this.detach(user.belongings.backpack);
							if (!noTurnSpend) user.spend(delay);
							if (i != null){
								//强化石·战士方向B【掷盾】：掷向空地同样先结算（空地无敌人时为空操作），再判回收/落地
								StoneDirectionFuncs.onShieldThrownHit(user, i, cell);
								//强化石·战士方向B【掷盾】：掷向空地同样按概率直接收回背包
								if (!StoneDirectionFuncs.tryReturnThrownShield(user, i)) i.onThrow(cell);
							}
							if (!noTurnSpend) user.next();
						}
					});
		}
	}
	
	public float castDelay( Char user, int cell ){
		return TIME_TO_THROW;
	}

	/**
	 * 观察者模式AI专用投掷：**同步**结算一次投掷（等价于 {@link #cast} 动画回调里的那一段），
	 * 不放 MissileSprite 动画、也**不结算回合**（回合由调用方 Hero.actThrow 自己过）。
	 *
	 * 为什么不复用 cast：cast 把 detach → onThrow → spendAndNext 整段放进动画回调里，
	 * 而观察者模式的 AI 每一帧都会被重新 act 一次 —— 动画还没跑完（药水还在背包里），
	 * 同一个 Throw 动作就会被再发一次，一帧扔一瓶。同步结算从根上没这个问题。
	 */
	public void aiThrow( Hero user, int dst ){
		//形态强制主武器不可投掷：AI 路径同样拦死，防止绕过 execute 入口复制
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm
				.isForcedMainWeapon( user, this )) {
			return;
		}
		int cell = throwPos( user, dst );
		curUser = user;                                   //onThrow 里的天赋钩子要用
		Item i = detach( user.belongings.backpack );
		if (i != null) {
			//观察者防守·生能陷阱（2026-11-01）：AI 投出的道具（炸弹/药水/卷轴/食物/种子）也算「用了一次道具」。
			if (i instanceof com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb
					|| i instanceof com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion
					|| i instanceof com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll
					|| i instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.Food
					|| i instanceof com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed) {
				com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.onItemUsed( i.name() );
			}
			//炸弹要「点燃后投掷」：Bomb.onThrow 依赖静态开关 lightingFuse，而 aiThrow 不走
			//execute(AC_LIGHTTHROW)，不设置它的话炸弹落地不点引信、永不爆炸（详见 Bomb.prepareAiThrow）
			com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.prepareAiThrow( i );
			i.onThrow( cell );
			//观察者模式：扔的是投掷武器就记下落点，规则 3.45 会保证 AI 回头把它捡回来
			//（玩家口径 2026-10-08「AI 有时候会忘记捡起自己扔出的投掷类武器」）。
			if (i instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon) {
				com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAI.rememberThrownMissile( cell );
			}
			//观察者模式规则 4.9：东西正好砸在 AI 授权激发的那格陷阱上，就等于激发了它
			//（原版只有角色踩上去才触发，Level.pressCell）。没授权时这行是个空判断，原版零变化。
			com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.onAiThrowLanded( cell );
		}
	}

	public float pickupDelay(){
		return TIME_TO_PICK_UP;
	}
	
	protected static Hero curUser = null;
	protected static Item curItem = null;

	/** 伤害源是否归属于英雄（近战、法杖弹、投掷物等），供击杀计数使用。 */
	public static boolean isHeroSource( Object src ){
		if (src == Dungeon.hero) return true;
		return src instanceof Item && ((Item)src).curUser == Dungeon.hero;
	}

	public void setCurrent( Hero hero ){
		curUser = hero;
		curItem = this;
	}

	protected static CellSelector.Listener thrower = new CellSelector.Listener() {
		@Override
		public void onSelect( Integer target ) {
			if (target != null) {
				curItem.cast( curUser, target );
			}
		}
		@Override
		public String prompt() {
			return Messages.get(Item.class, "prompt");
		}
	};
}
