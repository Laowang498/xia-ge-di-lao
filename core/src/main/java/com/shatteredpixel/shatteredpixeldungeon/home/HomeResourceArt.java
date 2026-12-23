package com.shatteredpixel.shatteredpixeldungeon.home;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.HomeSnapshot;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.glwrap.Texture;
import com.watabou.noosa.Image;

/** 家园资源图标。炼金能量复用地牢物品图集，其余使用家园资源贴图。 */
public final class HomeResourceArt {

	private HomeResourceArt() {}

	private static final String[] TEXTURES = {
			"environment/home_material_wood.png",
			"environment/home_material_stone.png",
			"environment/home_material_food.png",
			"environment/home_material_diamond.png",
			"environment/home_material_iron.png",
			"environment/home_material_gold.png"
	};

	/** 图标画布宽度（像素）：资源栏按 0.5 倍缩放后为 16px。 */
	public static final int CROP_W = 32;
	/** 图标画布高度（像素）。 */
	public static final int CROP_H = 32;

	public static Image star( float size ){
		Image image = new Image( "interfaces/home_battle_star.png" );
		image.texture.filter( Texture.LINEAR, Texture.LINEAR );
		image.scale.set( size / image.width );
		return image;
	}

	/** 按界面所需宽度缩放，保留贴图的原始比例。 */
	public static Image icon( int index, float size ){
		Image img;
		if (index == HomeSnapshot.RES_ENERGY){
			img = new Image( Assets.Sprites.ITEMS );
			img.frame( ItemSpriteSheet.film.get( ItemSpriteSheet.ENERGY ) );
		} else {
			int i = index >= 0 && index < TEXTURES.length ? index : 0;
			img = new Image( TEXTURES[i], 0, 0, CROP_W, CROP_H );
		}
		img.scale.set( size / img.width );
		return img;
	}
}
