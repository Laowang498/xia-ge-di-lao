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

package com.shatteredpixel.shatteredpixeldungeon.items.scrolls;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DamoclesCurse;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.TormentedSpirit;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.DamoclesSword;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;

public class ScrollOfRemoveCurse extends InventoryScroll {

	{
		icon = ItemSpriteSheet.Icons.SCROLL_REMCURSE;
		preferredBag = Belongings.Backpack.class;
	}

	@Override
	public void doRead() {

		TormentedSpirit spirit = null;
		for (int i : PathFinder.NEIGHBOURS8){
			if (Actor.findChar(curUser.pos+i) instanceof TormentedSpirit){
				spirit = (TormentedSpirit) Actor.findChar(curUser.pos+i);
			}
		}
		if (spirit != null){
			identify();
			Sample.INSTANCE.play( Assets.Sounds.READ );
			readAnimation();

			new Flare( 6, 32 ).show( curUser.sprite, 2f );

			if (curUser.buff(Degrade.class) != null) {
				Degrade.detach(curUser, Degrade.class);
			}

			detach(curUser.belongings.backpack);
			GLog.p(Messages.get(this, "spirit"));
			spirit.cleanse();
		} else {
			super.doRead();
		}
	}

	@Override
	protected boolean usableOnItem(Item item) {
		//达克摩斯之剑（2026-10-29）：可用祛邪卷轴逐点消除邪力
		//超级饰品·贪婪刀叉：可用祛邪卷轴净化（永久改变效果）
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperGreedyFork){
			return !((com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperGreedyFork) item).purified();
		}
		return item instanceof DamoclesSword || uncursable(item);
	}

	public static boolean uncursable( Item item ){
		if (item.isEquipped(Dungeon.hero) && Dungeon.hero.buff(Degrade.class) != null) {
			return true;
		} if ((item instanceof EquipableItem || item instanceof Wand || item instanceof Gem) && ((!item.isIdentified() && !item.cursedKnown) || item.cursed)){
			return true;
		} else if (item instanceof Weapon){
			return ((Weapon)item).hasCurseEnchant();
		} else if (item instanceof Armor){
			return ((Armor)item).hasCurseGlyph();
		} else {
			return false;
		}
	}

	/**
	 * 观察者模式：AI 用净化卷轴的入口（玩家口径 2026-10-07「有净化卷轴先解咒再穿」）。
	 *
	 * 不能走 doRead() / onItemSelected()：InventoryScroll 收尾会调 GameScene.selectItem() 弹窗选目标，
	 * AI 会卡在窗上。这里照抄 ScrollOfIdentify.aiIdentify 的结构 ——「消耗卷轴 + 特效 + 花一回合」，
	 * 目标由 AI 自己挑好直接传进来。TIME_TO_READ 是 Scroll 的 protected static，本类继承链能直接读到。
	 */
	public void aiUncurse( Hero hero, Item target ) {
		detach( hero.belongings.backpack );
		new Flare( 6, 32 ).show( hero.sprite, 2f );
		uncurse( hero, target );
		hero.spendAndNext( TIME_TO_READ );
	}

	@Override
	protected void onItemSelected(Item item) {
		new Flare( 6, 32 ).show( curUser.sprite, 2f );

		//超级饰品·贪婪刀叉：净化（永久改变描述与效果）
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperGreedyFork){
			com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperGreedyFork fork =
					(com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperGreedyFork) item;
			if (!fork.purified()){
				fork.purify();
				GLog.p(Messages.get(com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperGreedyFork.class, "purified"));
			}
			return;
		}

		//达克摩斯之剑（2026-10-29）：选中该剑 → 邪力 -1；归零时物品与头顶悬剑同时消失
		if (item instanceof DamoclesSword) {
			DamoclesSword sword = (DamoclesSword) item;
			curUser.sprite.emitter().start( ShadowParticle.UP, 0.05f, 10 );

			if (sword.reduceEvilPower()) {
				sword.detach( curUser.belongings.backpack );
				Buff.detach( curUser, DamoclesCurse.class );
				GLog.p( Messages.get( this, "damocles_cleansed" ) );
			} else {
				GLog.p( Messages.get( this, "damocles_weakened", sword.evilPower, DamoclesSword.MAX_EVIL_POWER ) );
			}
			return;
		}

		boolean procced = uncurse( curUser, item );

		if (curUser.buff(Degrade.class) != null) {
			Degrade.detach(curUser, Degrade.class);
			procced = true;
		}

		if (procced) {
			GLog.p( Messages.get(this, "cleansed") );
		} else {
			GLog.i( Messages.get(this, "not_cleansed") );
		}

		//传奇天赋：全能卷轴——使用祛邪卷轴净化物品时，附带鉴定效果（已鉴定则不再重复报）
		if (item != null && !item.isIdentified() && curUser != null
				&& com.shatteredpixel.shatteredpixeldungeon.Dungeon.hasLegendTalent(
					com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.ALL_PURPOSE_SCROLL)){
			ScrollOfIdentify.IDItem( item );
		}
	}

	public static boolean uncurse( Hero hero, Item... items ) {
		
		boolean procced = false;
		for (Item item : items) {
			if (item != null) {
				item.cursedKnown = true;
				if (item.cursed) {
					procced = true;
					item.cursed = false;
				}
			}
			if (item instanceof Weapon){
				Weapon w = (Weapon) item;
				if (w.hasCurseEnchant()){
					w.enchant(null);
					procced = true;
				}
			}
			if (item instanceof Armor){
				Armor a = (Armor) item;
				if (a.hasCurseGlyph()){
					a.inscribe(null);
					procced = true;
				}
			}
			if (item instanceof Wand){
				((Wand) item).updateLevel();
			}
		}
		
		if (procced) {
			if (hero != null) {
				hero.sprite.emitter().start(ShadowParticle.UP, 0.05f, 10);
				hero.updateHT(false); //for ring of might
				updateQuickslot();
			}

			Badges.validateClericUnlock();
		}
		
		return procced;
	}
	
	@Override
	protected boolean canCleanseRecyclingStation() {
		return true;
	}

	@Override
	public int value() {
		return isKnown() ? 30 * quantity : super.value();
	}
}
