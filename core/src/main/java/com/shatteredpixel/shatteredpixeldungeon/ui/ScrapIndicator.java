/*
 * 虾哥地牢 · 机关师：建造材料 HUD（M5 替换原零件显示）。
 *
 * 挂在 StatusPane，仅在机关师职业时显示「木 x 石 y 能 z」，数值变化时即时刷新。
 * 材料统计要遍历背包（含子背包），按时间限频刷新，避免每帧全背包扫描。
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerMaterials;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.StoneMaterial;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.WoodMaterial;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;

public class ScrapIndicator extends Component {

	private BitmapText text;
	private String lastText = "";
	private float refreshTimer = 0f;

	@Override
	protected void createChildren(){
		super.createChildren();
		text = new BitmapText( PixelScene.pixelFont );
		text.hardlight( 0xFFD700 );
		add( text );
	}

	@Override
	protected void layout(){
		super.layout();
		text.x = x;
		text.y = y;
		PixelScene.align( text );
	}

	@Override
	public void update(){
		super.update();

		Hero hero = Dungeon.hero;
		boolean show = hero != null && hero.heroClass == HeroClass.ENGINEER;
		text.visible = show;
		if (!show) return;

		refreshTimer += Game.elapsed;
		if (refreshTimer < 0.25f) return;
		refreshTimer = 0f;

		String now = "木 " + EngineerMaterials.count( hero, WoodMaterial.class )
				+ " 石 " + EngineerMaterials.count( hero, StoneMaterial.class )
				+ " 能 " + EngineerMaterials.energy();
		if (!now.equals( lastText )){
			lastText = now;
			text.text( now );
			text.measure();
			layout();
		}
	}
}
