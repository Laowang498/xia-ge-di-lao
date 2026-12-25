package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.NatureBarkBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Random;

/**
 * 龙泉驿巨龙掉落的龙鳞。图标暂时复用任务碎片，正式素材接入后替换 image。
 */
public class LongquanyiDragonScale extends Item {
	{
		image = ItemSpriteSheet.SHARD;
		stackable = true;
		dropsDownHeap = true;
	}

	@Override
	public boolean doPickUp(Hero hero, int pos) {
		if (hero == null || hero != Dungeon.hero) return false;
		Barrier barrier = Buff.affect(hero, Barrier.class);
		barrier.incShield(18);
		NatureBarkBuff bark = Buff.affect(hero, NatureBarkBuff.class);
		if (bark != null) bark.setBark(Random.IntRange(2, 3), 3f);
		GameScene.pickUp(this, pos);
		hero.sprite.showStatus(CharSprite.POSITIVE, Messages.get(this, "pickup"));
		hero.spendAndNext(pickupDelay());
		return true;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}
}
