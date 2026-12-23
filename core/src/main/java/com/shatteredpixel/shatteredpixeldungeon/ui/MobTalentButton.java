/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMobTalentInfo;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.audio.Sample;

/**
 * 变怪物挑战·怪物天赋按钮（外观与原版 {@link TalentButton} 完全一致）：
 * 底板 + 图标 + 底部进度条（当前档位/2）；点击弹出说明窗（窗内提供升级按钮）。
 * 满档2，故底板固定取原版第 2 格（20×(2-1)）。
 */
public class MobTalentButton extends Button {

	public static final int WIDTH = 20;
	public static final int HEIGHT = 26;

	private final MobTalent talent;
	/** 加点成功后回调（刷新整页：页头点数 + 各按钮进度）。 */
	private final Runnable onChanged;
	private int points;

	private TalentIcon icon;
	private Image bg;
	private ColorBlock fill;

	public MobTalentButton( MobTalent talent, Runnable onChanged ){
		super();
		hotArea.blockLevel = PointerArea.NEVER_BLOCK;

		this.talent = talent;
		this.onChanged = onChanged;
		this.points = MobTalentFuncs.levelOf( Dungeon.hero, talent );

		bg.frame( 20 * (2 - 1), 0, WIDTH, HEIGHT );

		icon = new TalentIcon( talent.icon() );
		add( icon );
	}

	@Override
	protected void createChildren() {
		super.createChildren();

		fill = new ColorBlock(0, 4, 0xFFFFFF44);
		add(fill);

		bg = new Image(Assets.Interfaces.TALENT_BUTTON);
		add(bg);
	}

	@Override
	protected void layout() {
		width = WIDTH;
		height = HEIGHT;

		super.layout();

		fill.x = x + 2;
		fill.y = y + WIDTH - 1;
		//德莱文为"自动获得"的单档天赋：进度条按满档显示（避免看起来像只投了 1 点）
		float shownPoints = (talent == MobTalent.DRAVEN) ? 2f : points;
		fill.size( shownPoints / 2f * (WIDTH - 4), 5);

		bg.x = x;
		bg.y = y;

		icon.x = x + 2;
		icon.y = y + 2;
		PixelScene.align(icon);
	}

	@Override
	protected void onClick() {
		super.onClick();
		//与原版一致：点击打开说明窗（窗内提供升级按钮；满档/点数不足只读）
		GameScene.show( new WndMobTalentInfo( talent, onChanged ) );
	}

	@Override
	protected void onPointerDown() {
		icon.brightness( 1.5f );
		bg.brightness( 1.5f );
		Sample.INSTANCE.play( Assets.Sounds.CLICK );
	}

	@Override
	protected void onPointerUp() {
		icon.resetColor();
		bg.resetColor();
	}

	@Override
	protected String hoverText() {
		return talent.cnName;
	}

	public void enable( boolean value ) {
		active = value;
		icon.alpha( value ? 1.0f : 0.3f );
		bg.alpha( value ? 1.0f : 0.3f );
	}

	/** 档位变化后刷新（进度条/位置）。 */
	public void refreshPoints(){
		points = MobTalentFuncs.levelOf( Dungeon.hero, talent );
		layout();
	}
}