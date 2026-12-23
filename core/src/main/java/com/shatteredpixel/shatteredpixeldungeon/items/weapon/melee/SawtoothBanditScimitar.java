/*
 * 锯齿强盗弯刀（2026-11-03）：4 阶近战武器。
 * 5~25 伤害、力量 15、+15% 攻击速度；
 * [劫掠] 击杀可掉落单位时 +5% 概率额外掉落；
 * [撕肉] 命中后追加 6 回合流血，总量 = 本次实际伤害的 30%，可叠加（见 SickleWeaponFuncs）。
 * 武技 = 弯刀「剑舞」。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class SawtoothBanditScimitar extends BanditBlade {

	{
		image = ItemSpriteSheet.SAWTOOTH_BANDIT_SCIMITAR;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1.15f;

		tier = 4;
		DLY = 0.87f; //+15% 攻击速度
	}

	@Override
	public int min( int lvl ){
		return 5 + lvl;
	}

	@Override
	public int max( int lvl ){
		return 25 + 3 * lvl;
	}

	@Override
	public int STRReq( int lvl ){
		return banditSTR( 15, lvl );
	}

	@Override
	public float plunderChance(){
		return 0.05f;
	}
}
