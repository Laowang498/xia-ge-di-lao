/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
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

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Curse;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;

public class HealthBar extends Component {

	private static final int COLOR_BG	= 0xFFAA0000;
	private static final int COLOR_HP	= 0xFF00EE00;
	private static final int COLOR_SHLD = 0xFFFFFFFF;
	private static final int COLOR_DOT	= 0x66000000;
	private static final int COLOR_CURSE= 0xFF9B30FF; //诅咒紫色覆盖

	private static final int HEIGHT	= 2;
	
	private ColorBlock Bg;
	private ColorBlock Shld;
	private ColorBlock Hp;
	private ColorBlock Dot;
	private ColorBlock Curse;
	
	private float health;
	private float shield;
	private float incomingDOT;
	private float curse;
	
	@Override
	protected void createChildren() {
		Bg = new ColorBlock( 1, 1, COLOR_BG );
		add( Bg );

		Shld = new ColorBlock( 1, 1, COLOR_SHLD );
		add( Shld );
		
		Hp = new ColorBlock( 1, 1, COLOR_HP );
		add( Hp );

		Dot = new ColorBlock( 1, 1, COLOR_DOT );
		add( Dot );
		
		Curse = new ColorBlock( 1, 1, COLOR_CURSE );
		add( Curse );
		
		height = HEIGHT;
	}
	
	@Override
	protected void layout() {
		
		Bg.x = Shld.x = Hp.x = Dot.x = Curse.x = x;
		Bg.y = Shld.y = Hp.y = Dot.y = Curse.y = y;
		
		Bg.size( width, height );
		
		//logic here rounds up to the nearest pixel
		float pixelWidth = width;
		if (camera() != null) pixelWidth *= camera().zoom;
		Shld.size( width * (float)Math.ceil(shield * pixelWidth)/pixelWidth, height );
		Hp.size( width * (float)Math.ceil(health * pixelWidth)/pixelWidth, height );

		Dot.size( width * (float)Math.ceil(incomingDOT * pixelWidth)/pixelWidth, height );
		Dot.scale.x = Math.min(Dot.scale.x, Shld.scale.x); //DOT darken can't go outside of HP bar
		Dot.x += Shld.width() - Dot.width();

		//诅咒紫色覆盖：从血条右侧向左覆盖，层数越多覆盖越长，直至全紫
		Curse.size( width * (float)Math.ceil(curse * pixelWidth)/pixelWidth, height );
		Curse.x += width - Curse.width();
	}
	
	public void level( float value ) {
		level( value, 0f, 0f, 0f );
	}

	public void level( float health, float shield, float DOT ){
		level( health, shield, DOT, 0f );
	}

	public void level( float health, float shield, float DOT, float curse ){
		this.health = health;
		this.shield = shield;
		this.incomingDOT = DOT;
		this.curse = curse;
		layout();
	}

	public void level(Char c){
		float health = c.HP;
		float shield = c.shielding();
		float incomingDot = c.incomingDOT();
		float max = Math.max(health+shield, c.HT);

		float curse = 0f;
		Curse cc = c.buff(Curse.class);
		if (cc != null){
			//诅咒覆盖=致死进度条语义：分母用当前HP（与致死判定 HP<层数 对齐，不看护盾），
			//全紫=下次诅咒结算必死；层数越多紫色越长，可越过红色区域伸入绿色血条
			curse = Math.min( 1f, cc.layers() / (float)Math.max(1, c.HP) );
		}

		level(health/max, (health+shield)/max, incomingDot/max, curse);
	}
}
