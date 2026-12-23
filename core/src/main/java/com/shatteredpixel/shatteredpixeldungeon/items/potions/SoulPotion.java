package com.shatteredpixel.shatteredpixeldungeon.items.potions;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulEthereal;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

/**
 * 灵魂药水（仅死神 30% 掉落，不进入常规药水池与商店）：
 * 饮用后进入 1 回合无实体状态（单次伤害上限 1 且可穿墙）；
 * 若本回合未受到攻击则自动再延长 1 回合；
 * 结束时若卡在墙体则回到饮用前位置。
 */
public class SoulPotion extends Potion {

	{
		image = ItemSpriteSheet.POTION_SILVER; // 占位图标
		bones = true;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return new ItemSprite.Glowing(0x88DDFF, 0.8f);
	}

	@Override
	public void apply(Hero hero) {
		identify();
		SoulEthereal buff = Buff.affect(hero, SoulEthereal.class);
		buff.init(hero.pos);
		GLog.p(Messages.get(this, "drink"));
		Sample.INSTANCE.play(Assets.Sounds.GHOST);
		SpellSprite.show(hero, SpellSprite.PURITY);
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public boolean isKnown() {
		return true;
	}

	@Override
	public int value() {
		return 80 * quantity;
	}
}
