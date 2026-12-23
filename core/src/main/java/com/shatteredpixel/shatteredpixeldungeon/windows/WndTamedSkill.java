/*
 * 宝可梦模式·技能详情窗（点击详情页技能图标弹出）。
 *
 * 格式（玩家口径）：
 *   技能名
 *   描述：XXXXXXXX
 *   属性：火/水/普通……
 *   耗蓝：XX   冷却：XX
 * 数字与关键词用 RenderedTextBlock 的 _高亮_ 标记（金色）显示。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;

public class WndTamedSkill extends Window {

	private static final int WIDTH_P = 140;
	private static final int WIDTH_L = 180;

	public WndTamedSkill( int skill ){
		this( skill, null );
	}

	public WndTamedSkill( int skill, String status ){
		super();

		int width = PixelScene.landscape() ? WIDTH_L : WIDTH_P;
		PetSkillDef def = PetSkillDef.of( skill );

		RenderedTextBlock title = PixelScene.renderTextBlock( def.cn, 7 );
		title.maxWidth( width );
		title.setPos( 0, 0 );
		add( title );

		float y = title.bottom() + 4;
		y = line( width, y, "描述：" + def.description );
		y = line( width, y, "属性：_" + def.element.cn + "_" );
		y = line( width, y, "耗蓝：_" + def.manaCost + "_　　冷却：_" + def.cooldown + "_" );
		if (status != null && !status.isEmpty()){
			y = line( width, y, "状态：" + status );
		}
		y += 3;

		RedButton close = new RedButton( "关闭", 6 ){
			@Override
			protected void onClick(){
				hide();
			}
		};
		close.setRect( 0, y, width, 20 );
		add( close );

		resize( width, (int)(y + 23) );
	}

	private float line( int width, float y, String text ){
		RenderedTextBlock t = PixelScene.renderTextBlock( text, 6 );
		t.maxWidth( width );
		t.setPos( 0, y );
		add( t );
		return t.bottom() + 2;
	}
}
