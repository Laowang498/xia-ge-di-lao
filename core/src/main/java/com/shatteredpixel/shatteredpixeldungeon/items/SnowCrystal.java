/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 冰雪结晶：雪原 BOSS「雪山大脚怪」必掉道具。
 * - 贴敷（AC_APPLY）：从背包里选一把武器，附上寒霜附魔的强化形态 SnowCrystalChilling（覆盖旧附魔）；
 *   **贴敷成功后消耗该道具**（2026-10-18 修复：此前不消耗，贴完仍留在背包）；
 * - 拆下（AC_REMOVE）：优先从已装备武器上摘除该附魔，其次背包/副手；摘除后附魔消失、道具保留；
 * - 转化为能量（AC_TO_ENERGY）：消耗该道具，获得 10 点炼金能量（Dungeon.energy）。
 * 贴敷/拆下不消耗回合；转化为能量消耗 1 回合。
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.Enchanting;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfEnchantment;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.SnowCrystalChilling;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;

import java.util.ArrayList;

public class SnowCrystal extends Item {

	{
		image = ItemSpriteSheet.SNOW_CRYSTAL;

		stackable = false;

		defaultAction = AC_APPLY;

		bones = false;
	}

	public static final String AC_APPLY		= "APPLY";	//贴敷
	public static final String AC_REMOVE	= "REMOVE";	//拆下
	public static final String AC_TO_ENERGY	= "TO_ENERGY";	//转化为炼金能量

	/** 转化为炼金能量的数值（用户口径 2026-10-18：10 点）。 */
	public static final int ENERGY_VALUE = 10;

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_APPLY );
		actions.add( AC_REMOVE );
		actions.add( AC_TO_ENERGY );
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {

		super.execute( hero, action );

		if (action.equals( AC_APPLY )) {

			curUser = hero;
			//现成范式：WndBag.ItemSelector 选物（同 ArcaneResin/ScrollOfEnchantment）；
			//主背包窗口会把「已装备的武器」摆在前 5 格，选中即贴敷。
			GameScene.selectItem( itemSelector );

		} else if (action.equals( AC_REMOVE )) {

			curUser = hero;
			removeFromWeapon( hero );

		} else if (action.equals( AC_TO_ENERGY )) {

			//转化为 10 点炼金能量（同 EnergyCrystal 的入账口径：Dungeon.energy += n）
			Dungeon.energy += ENERGY_VALUE;
			if (hero.sprite != null){
				hero.sprite.showStatusWithIcon( 0x44CCFF, Integer.toString( ENERGY_VALUE ), FloatingText.ENERGY );
			}
			GLog.p( Messages.get( this, "energy_gained", ENERGY_VALUE ) );
			//消耗该道具（同 ArcaneResin 口径：detachAll 才真正从背包移除）
			detachAll( hero.belongings.backpack );
			Item.updateQuickslot();
			hero.spendAndNext( com.shatteredpixel.shatteredpixeldungeon.actors.Actor.TICK );

		}
	}

	/** 拆附魔：优先已装备武器 → 副手 → 背包里第一把带该附魔的武器；摘除后附魔消失、道具回包。 */
	private void removeFromWeapon( Hero hero ) {

		Weapon target = null;

		if (hero.belongings.weapon instanceof Weapon
				&& ((Weapon) hero.belongings.weapon).enchantment instanceof SnowCrystalChilling) {
			target = (Weapon) hero.belongings.weapon;
		}

		if (target == null && hero.belongings.secondWep instanceof Weapon
				&& ((Weapon) hero.belongings.secondWep).enchantment instanceof SnowCrystalChilling) {
			target = (Weapon) hero.belongings.secondWep;
		}

		if (target == null) {
			for (Item item : hero.belongings.backpack.items) {
				if (item instanceof Weapon
						&& ((Weapon) item).enchantment instanceof SnowCrystalChilling) {
					target = (Weapon) item;
					break;
				}
			}
		}

		if (target == null) {
			GLog.w( Messages.get( this, "no_weapon" ) );
			return;
		}

		target.enchantment = null;
		Item.updateQuickslot();
		GLog.i( Messages.get( this, "removed" ) );
	}

	private final WndBag.ItemSelector itemSelector = new WndBag.ItemSelector() {

		@Override
		public String textPrompt() {
			return Messages.get( SnowCrystal.class, "prompt" );
		}

		@Override
		public Class<? extends Bag> preferredBag() {
			//主背包：窗口会把已装备武器排在前排，天然满足"优先已装备"
			return Belongings.Backpack.class;
		}

		@Override
		public boolean itemSelectable( Item item ) {
			return item instanceof Weapon && ScrollOfEnchantment.enchantable( item );
		}

		@Override
		public void onSelect( Item item ) {
			if (!(item instanceof Weapon)) {
				//取消/非法选择：无操作（道具不消耗）
				return;
			}

			Weapon weapon = (Weapon) item;
			//覆盖旧附魔：走武器自身的 enchant()（同时刷新快捷栏并登记附魔图鉴）
			weapon.enchant( new SnowCrystalChilling() );

			if (curUser != null) {
				curUser.sprite.operate( curUser.pos );
			}
			Enchanting.show( curUser, weapon );

			GLog.p( Messages.get( SnowCrystal.class, "applied" ) );

			//贴敷成功后**消耗该道具**（2026-10-18 修复：此前不消耗，贴完仍留在背包里）
			//注意：必须用 detachAll 才会真正从背包移除（detach 对 quantity==1 不做移除）
			SnowCrystal.this.detachAll( curUser.belongings.backpack );
			Item.updateQuickslot();
			curUser.spendAndNext( com.shatteredpixel.shatteredpixeldungeon.actors.Actor.TICK );
		}
	};

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public int value() {
		return 100 * quantity;
	}
}
