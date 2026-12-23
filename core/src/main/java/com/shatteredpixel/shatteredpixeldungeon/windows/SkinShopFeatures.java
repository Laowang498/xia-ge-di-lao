package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin;
import com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.LittleSkullSkin;

/**
 * Cosmetic features supported by registered assets and real runtime hooks.
 * Quality alone does not imply special effects, sounds or a different ending.
 */
final class SkinShopFeatures {
	private SkinShopFeatures(){}

	enum Feature {
		MODEL("model",0x263338,0x697C7D,0xE6EBDC),
		BASIC("basic",0x263338,0x697C7D,0xE6EBDC),
		LIGHT("light",0x17373A,0x5E988D,0xC6EBE1),
		MEDIUM("medium",0x17373A,0x5E988D,0xC6EBE1),
		FX("effects",0x17373A,0x5E988D,0xC6EBE1),
		ACTION("action",0x273133,0x5E6F6C,0xE4E9D9),
		FRAMES("frames",0x273133,0x5E6F6C,0xE4E9D9),
		PORTRAIT("portrait",0x273133,0x5E6F6C,0xE4E9D9),
		ENDING("ending",0x382843,0x9A72AA,0xF7DDFF),
		SPECIAL_ENDING("special_ending",0x382843,0x9A72AA,0xF7DDFF),
		SOUND("sound",0x253650,0x749BD0,0xCADDFF);

		final String key;
		final int background, edge, ink;
		Feature(String key,int background,int edge,int ink){
			this.key="feature_"+key;
			this.background=background;
			this.edge=edge;
			this.ink=ink;
		}
	}

	static Feature[] forSkin(HeroSkin skin){
		if(skin==null) return new Feature[0];
		return forId(skin.id);
	}

	static Feature[] forId(String id){
		if(id==null) return new Feature[0];
		switch(id){
			case HeroSkin.CLERIC_RIBBON:
				return new Feature[]{Feature.LIGHT,Feature.ACTION,Feature.PORTRAIT,Feature.ENDING};
			case HeroSkin.ELF_ABYSS:
				return new Feature[]{Feature.MEDIUM,Feature.FRAMES,Feature.PORTRAIT,Feature.SPECIAL_ENDING};
			case HeroSkin.WARRIOR_ABYSS:
				return new Feature[]{Feature.MEDIUM,Feature.ACTION,Feature.PORTRAIT};
			case HeroSkin.ELF_SUCCUBUS:
				return new Feature[]{Feature.MEDIUM,Feature.ACTION,Feature.PORTRAIT,Feature.ENDING};
			case LittleSkullSkin.ID:
				return new Feature[]{Feature.FX,Feature.ACTION,Feature.PORTRAIT,Feature.ENDING};
			case HeroSkin.KNIGHT_ORIEL:
				return new Feature[]{Feature.FX,Feature.ACTION};
			case HeroSkin.STRONGMAN_SUNRISE:
				return new Feature[]{Feature.FX,Feature.ACTION,Feature.ENDING};
			case "phoebe":
				return new Feature[]{Feature.ACTION,Feature.PORTRAIT,Feature.ENDING};
			case "deepseek_maid":
				return new Feature[]{Feature.ACTION,Feature.PORTRAIT};
			case HeroSkin.MAGE_VESPER:
			case HeroSkin.JIANXIAN_LEGEND:
				return new Feature[]{Feature.FX,Feature.ACTION,Feature.PORTRAIT,Feature.ENDING,Feature.SOUND};
			case "huntress_legend":
				// The current conclusion uses the HD base avatar path, not a dedicated ending row.
				return new Feature[]{Feature.FX,Feature.ACTION,Feature.PORTRAIT,Feature.SOUND};
			case "ironmask_warden":
			case "bloodsworn":
			case "knight_child":
			case "knight_youth":
			case "warrior_liongate":
			case "warrior_snowwatch":
			case "duelist_rosefinch":
			case "elf_forest":
			case "elf_moon":
			case "zealot_fox":
			case "zealot_oracle":
				return new Feature[]{Feature.MODEL,Feature.BASIC};
			default:
				// New registrations require explicit evidence before any marketing claim.
				return new Feature[0];
		}
	}

	static boolean customSound(HeroSkin skin){
		if(skin==null) return false;
		String id=skin.id;
		// Mirrors verified runtime association in LegendArmorSound.group(), not skin quality.
		return HeroSkin.JIANXIAN_LEGEND.equals(id) || HeroSkin.MAGE_VESPER.equals(id) || "huntress_legend".equals(id);
	}
}
