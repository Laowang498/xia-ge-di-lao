package com.shatteredpixel.shatteredpixeldungeon.sprites;

//白幽魂：沿用怨灵帧，整体更白、更透明
public class WhiteWraithSprite extends WraithSprite {

	public WhiteWraithSprite(){
		super();
		//构造完立刻刷色：resetColor 只在受击闪白结束时才被引擎调用，不写这里就一直是原色
		resetColor();
	}

	@Override
	public void resetColor(){
		super.resetColor();
		//0.9：怨灵原图偏暗红，混合强度低了会发粉，压到 0.9 才是纯白
		tint(0xFFFFFF, 0.9f);
		alpha(0.82f);
	}
}
