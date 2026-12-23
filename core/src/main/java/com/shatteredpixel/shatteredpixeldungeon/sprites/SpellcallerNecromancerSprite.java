package com.shatteredpixel.shatteredpixeldungeon.sprites;

//唤魔法师：沿用幽魂法师帧，整体更白、更透明
public class SpellcallerNecromancerSprite extends SpectralNecromancerSprite {

	public SpellcallerNecromancerSprite(){
		super();
		//构造完立刻刷色：resetColor 只在受击闪白结束时才被引擎调用，不写这里就一直是原色
		resetColor();
	}

	@Override
	public void resetColor(){
		super.resetColor();
		//tint(白, 0.8) = 原图×0.2 + 白×0.8，才是「变白」；brightness 只是等比提亮，颜色不变
		tint(0xFFFFFF, 0.8f);
		if (invisible == null) alpha(0.85f);
	}
}
