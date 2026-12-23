package com.shatteredpixel.shatteredpixeldungeon.items.recycling;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Reflection;

public abstract class RecyclingMaterial extends Item {

	{
		stackable = true;
	}

	protected RecyclingMaterial(int image) {
		this.image = image;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public String name() {
		return Messages.get(RecyclingMaterial.class, key() + "_name");
	}

	@Override
	public String desc() {
		return Messages.get(RecyclingMaterial.class, key() + "_desc");
	}

	protected abstract String key();

	public static class LowMaterial extends RecyclingMaterial {
		public LowMaterial() { super(ItemSpriteSheet.RECYCLING_LOW_MATERIAL); }
		@Override protected String key() { return "low_material"; }
	}

	public static class MidMaterial extends RecyclingMaterial {
		public MidMaterial() { super(ItemSpriteSheet.RECYCLING_MID_MATERIAL); }
		@Override protected String key() { return "mid_material"; }
	}

	public static class HighMaterial extends RecyclingMaterial {
		public HighMaterial() { super(ItemSpriteSheet.RECYCLING_HIGH_MATERIAL); }
		@Override protected String key() { return "high_material"; }
	}

	public static class LowEssence extends RecyclingMaterial {
		public LowEssence() { super(ItemSpriteSheet.RECYCLING_LOW_ESSENCE); }
		@Override protected String key() { return "low_essence"; }
	}

	public static class MidEssence extends RecyclingMaterial {
		public MidEssence() { super(ItemSpriteSheet.RECYCLING_MID_ESSENCE); }
		@Override protected String key() { return "mid_essence"; }
	}

	public static class HighEssence extends RecyclingMaterial {
		public HighEssence() { super(ItemSpriteSheet.RECYCLING_HIGH_ESSENCE); }
		@Override protected String key() { return "high_essence"; }
	}

	public static class EnchantEssence extends RecyclingMaterial {
		public EnchantEssence() { super(ItemSpriteSheet.RECYCLING_ENCHANT_ESSENCE); }
		@Override protected String key() { return "enchant_essence"; }
	}

	public static RecyclingMaterial forTier(int tier, boolean upgrade) {
		Class<? extends RecyclingMaterial> type;
		if (tier <= 2) type = upgrade ? LowEssence.class : LowMaterial.class;
		else if (tier <= 4) type = upgrade ? MidEssence.class : MidMaterial.class;
		else type = upgrade ? HighEssence.class : HighMaterial.class;
		return Reflection.newInstance(type);
	}
}
