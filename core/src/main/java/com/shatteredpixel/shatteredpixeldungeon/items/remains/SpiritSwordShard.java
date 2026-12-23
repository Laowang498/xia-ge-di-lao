/* Shattered Pixel Dungeon — GPL-3.0-or-later */
package com.shatteredpixel.shatteredpixeldungeon.items.remains;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LegendarySwordBag;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.*;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;

/** 剑仙遗骸：把灵气注入一把剑，不影响最低伤害、鉴定或等级。 */
public class SpiritSwordShard extends RemainsItem {

	{
		image = ItemSpriteSheet.BROKEN_HILT_WEP;
		chooseTarget = true;
	}

	// 原剑匣依赖简体「剑」字。列出同一批实际剑类，避免繁体/英文切换后无法选中。
	static boolean isSword(Item item) {
		if (!(item instanceof MeleeWeapon) || item instanceof BrokenSwordHilt) return false;
		if (item instanceof DarkKnightSword) return ((DarkKnightSword) item).form < DarkKnightSword.MAX_FORM;
		return item instanceof Sword || item instanceof Shortsword || item instanceof WornShortsword
				|| item instanceof Rapier || item instanceof Longsword || item instanceof Greatsword
				|| item instanceof GiantBroadsword || item instanceof MalaySword || item instanceof PlainSword
				|| item instanceof FineSteelSword || item instanceof SawtoothBloodSword || item instanceof TenguMagicSword
				|| item instanceof WordSword || item instanceof ZeldaSword || item instanceof SwordOfChange
				|| item instanceof TransmutationSword || item instanceof HeroHolySword || item instanceof GodKingSword
				|| item instanceof AatroxSword || item instanceof BloodthirstSword || item instanceof DorjiaSword
				|| item instanceof HolySword || item instanceof HomesteadGuardSword || item instanceof JunWangSword
				|| item instanceof LuckyStarSword || item instanceof QinggangSword || item instanceof RubyRadiantSword
				|| LegendarySwordBag.isSwordWeapon(item);
	}

	@Override
	protected void doEffect(Hero hero) {
		GameScene.selectItem(selector(hero));
	}

	WndBag.ItemSelector selector(final Hero hero) {
		final Level level = Dungeon.level;
		return new WndBag.ItemSelector() {
			private boolean resolved;

			@Override
			public String textPrompt() {
				return Messages.get(SpiritSwordShard.class, "prompt");
			}

			@Override
			public boolean itemSelectable(Item item) {
				return isSword(item) && hero.belongings.contains(item);
			}

			@Override
			public void onSelect(Item item) {
				if (resolved) return;
				resolved = true;
				if (item == null || level != Dungeon.level || hero != Dungeon.hero) return;
				if (!itemSelectable(item)) {
					GLog.w(Messages.get(SpiritSwordShard.class, "invalid"));
					return;
				}
				applyChoice(hero, hero.pos, () -> {
					((MeleeWeapon) item).infuseSwordSpirit();
					Item.updateQuickslot();
					GLog.p(Messages.get(SpiritSwordShard.class, "applied", item.name()));
				});
			}
		};
	}
}
