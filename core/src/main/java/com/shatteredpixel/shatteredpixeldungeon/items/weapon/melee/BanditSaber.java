/*
 * 强盗掠刀（2026-11-03）：3 阶近战武器。
 * 4~17 伤害、力量 14、+15% 攻击速度；[劫掠] 击杀可掉落单位时 +3% 概率额外掉落。
 * 武技 = 弯刀「剑舞」。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class BanditSaber extends BanditBlade {

	{
		image = ItemSpriteSheet.BANDIT_SABER;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1.1f;

		tier = 3;
		DLY = 0.87f; //+15% 攻击速度
	}

	@Override
	public int min( int lvl ){
		return 4 + lvl;
	}

	@Override
	public int max( int lvl ){
		return 17 + 3 * lvl;
	}

	@Override
	public int STRReq( int lvl ){
		return banditSTR( 14, lvl );
	}

	@Override
	public float plunderChance(){
		return 0.03f;
	}
}
