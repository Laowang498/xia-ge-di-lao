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
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GiantIce;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;

public class CharHealthIndicator extends HealthBar {
	
	private static final int HEIGHT = 1;
	private static final int MANA_HEIGHT = 1;

	/**
	 * 血条最大宽度（世界像素，约一格）。
	 * 玩家口径 2026-10-18：「怪物的血量条太过长了，缩小为正常大小」。
	 * 原口径直接取 sprite.width()*(4/6)，宽帧精灵（多格/大帧美术）会把血条拉成长条；
	 * 这里统一封顶为 16px，并把起点改为按精灵宽度居中。
	 */
	private static final float MAX_WIDTH = 16f;
	
	private Char target;

	//宝可梦模式：血条下方追加蓝条（深色底 + 蓝色填充 + 顶部高光）
	private com.watabou.noosa.ColorBlock manaBg;
	private com.watabou.noosa.ColorBlock manaFill;
	private com.watabou.noosa.ColorBlock manaHi;
	
	public CharHealthIndicator( Char c ){
		target = c;
		GameScene.add(this);
	}
	
	@Override
	protected void createChildren() {
		super.createChildren();
		height = HEIGHT;

		manaBg = new com.watabou.noosa.ColorBlock( 1, MANA_HEIGHT, 0xFF07131F );
		manaBg.visible = false;
		add( manaBg );

		manaFill = new com.watabou.noosa.ColorBlock( 1, MANA_HEIGHT, 0xFF3D7BD6 );
		manaFill.visible = false;
		add( manaFill );

		manaHi = new com.watabou.noosa.ColorBlock( 1, 1, 0xFF8FC2FF );
		manaHi.visible = false;
		add( manaHi );
	}
	
	@Override
	public void update() {
		super.update();
		
		if (target != null && target.isAlive() && target.isActive() && target.sprite.visible) {
			//巨冰（4×4 共用一个血池，由 16 个 1×1 单元拼成）：只让首格画血条，
			//避免 16 格各画一条并在视觉上并成一整条长血条
			if (target instanceof GiantIce && ((GiantIce) target).cellIndex() != 0) {
				visible = false;
				return;
			}
			CharSprite sprite = target.sprite;
			width = Math.min( sprite.width()*(4/6f), MAX_WIDTH );
			x = sprite.x + (sprite.width() - width)/2f;
			y = sprite.y - 2 + sprite.healthBarOffset;

			//宝可梦模式：血条加粗到 2px，并在下方追加 2px 蓝条（含 1px 高光）
			boolean pokemon = com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active;
			int barH = pokemon ? 2 : HEIGHT;
			height = barH;
			level( target );

			int mana = 0;
			int manaMax = 0;
			boolean hasMana = false;
			if (pokemon){
				if (target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob){
					//自己的宠物：血条下方同样显示蓝条（此前只给野怪画，宠物漏了）
					com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob pet =
							(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob) target;
					if (pet.skillAt( 0 ) != com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_NONE
							|| pet.skillAt( 1 ) != com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_NONE){
						hasMana = true;
						mana = pet.mana;
						manaMax = pet.manaMax();
					}
				} else if (target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob){
					com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob =
							(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) target;
					if (mob.pokeSkill1 != com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_NONE){
						hasMana = true;
						mana = mob.pokeMana;
						manaMax = mob.pokeManaMax;
					}
				}
			}

			boolean manaNotFull = hasMana && mana < manaMax;
			visible = target.HP < target.HT || target.shielding() > 0
					|| target.incomingDOT() > 0 || target.buff(Curse.class) != null
					|| manaNotFull;

			//蓝条：野怪只在蓝量不满时显示；自己的宠物只要血条可见就显示
			boolean showManaBar = hasMana && visible
					&& (mana < manaMax
						|| target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob);

			if (showManaBar){
				float manaRatio = manaMax > 0
						? Math.max( 0f, Math.min( 1f, mana / (float)manaMax ) )
						: 0f;

				manaBg.visible = true;
				manaBg.x = x;
				manaBg.y = y + barH + 1;
				manaBg.size( width, 2 );

				manaFill.visible = true;
				manaFill.x = x;
				manaFill.y = y + barH + 1;
				manaFill.size( width * manaRatio, 2 );

				manaHi.visible = manaRatio > 0f;
				manaHi.x = x;
				manaHi.y = y + barH + 1;
				manaHi.size( Math.max( 1f, width * manaRatio ), 1 );
			} else {
				manaBg.visible = false;
				manaFill.visible = false;
				manaHi.visible = false;
			}
		} else {
			visible = false;
			manaBg.visible = false;
			manaFill.visible = false;
			manaHi.visible = false;
		}
	}
	
	public void target( Char ch ) {
		if (ch != null && ch.isAlive() && ch.isActive()) {
			target = ch;
		} else {
			target = null;
		}
	}
	
	public Char target() {
		return target;
	}
}
