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

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.LittleSkullSkin;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Camera;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.PointF;

public class MirrorSprite extends MobSprite {
	
	private static final int FRAME_WIDTH	= 12;
	private static final int FRAME_HEIGHT	= 15;

	/** 元素精灵的翅膀图层（子挂载，见 ElfWings）：镜像怪只播侧身动画，用侧身那一套；非精灵为 null */
	private ElfWings wings;

	/** 大帧图集按本体的帧宽和脚底行对齐，普通图集交给父类定位。 */
	private float bigScale;
	private int bigCell = HeroSprite.HD_FRAME;
	private int footRow = HeroSprite.HD_FRAME;

	@Override
	public PointF worldToCamera( int cell ) {
		PointF p = super.worldToCamera( cell );
		if (bigScale > 0f){
			final int csize = DungeonTilemap.SIZE;
			float w = bigCell * bigScale;
			float h = footRow * bigScale;
			p.x = PixelScene.align( Camera.main,
					((cell % Dungeon.level.width()) + 0.5f) * csize - w * 0.5f );
			p.y = PixelScene.align( Camera.main,
					((cell / Dungeon.level.width()) + 1.0f) * csize - h - csize * perspectiveRaise );
		}
		return p;
	}

	public MirrorSprite() { this(true); }

	protected MirrorSprite(boolean startAsHero) {
		if (!startAsHero) return;
		
		texture( Dungeon.hero != null ? Dungeon.hero.heroClass.spritesheet() : HeroClass.WARRIOR.spritesheet() );
		updateArmor( 0 );
		idle();
	}
	
	@Override
	public void link( Char ch ) {
		super.link( ch );
		updateArmor();
	}

	@Override
	public void bloodBurstA(PointF from, int damage) {
		//do nothing
	}

	@Override
	public void draw() {
		//元素精灵：镜像怪也长翅膀，图层画在本体之前 = 在本体背后（同 HeroSprite）
		if (wings != null && wings.follow( this )) {
			wings.draw();
		}
		super.draw();
	}

	public void updateArmor(){
		//双重困难（2026-10-28）：新镜像单位 SpectatorMirror 也复用这套贴图。
		//它没有 armTier 字段，直接用主 AI 当前的护甲阶层 —— 视觉上"和主 AI 穿同一件"。
		if (ch instanceof MirrorImage){
			updateArmor( ((MirrorImage)ch).armTier );
		} else if (Dungeon.hero != null){
			updateArmor( Dungeon.hero.tier() );
		} else {
			updateArmor( 0 );
		}
	}
	
	protected HeroClass mirrorClass() {
		return Dungeon.hero != null ? Dungeon.hero.heroClass : HeroClass.WARRIOR;
	}

	public void updateArmor( int tier ) {
		HeroClass cls = mirrorClass();
		bigScale = 0f;
		bigCell = footRow = HeroSprite.HD_FRAME;
		scale.set( 1f );

		//骑士图集 544x288、逐帧显式矩形：不能套用普通英雄的 12x15 切片，否则镜像怪全空白。
		if (cls == HeroClass.KNIGHT){
			String sheet = HeroSprite.knightSheetFor(Dungeon.hero);
			texture(sheet);
			TextureFilm film = HeroSprite.knightFrames(sheet);
			shadowWidth = 0.6f;
			wings = null;

			idle = new Animation( 1, true );
			idle.frames( film, 0, 1, 2, 3 );

			run = new Animation( 20, true );
			run.frames( film, 4, 5, 6, 7, 8, 9, 10, 11 );

			die = new Animation( 20, false );
			die.frames( film, 25, 26, 27, 28 );

			attack = new Animation( 15, false );
			attack.frames( film, 15, 16, 17, 18, 19, 20 );

			idle();
			return;
		}

		//剑仙：60x60 专属图集（帧序同 HeroSprite），按 12x15 切会花屏——这就是旧镜像怪乱图的原因。
		if (cls == HeroClass.JIANXIAN){
			if (HeroSkin.isJianXianLegend( Dungeon.hero )){
				HeroSkin legend = HeroSkin.get( HeroSkin.JIANXIAN_LEGEND );
				texture( legend.sheet );
				shadowWidth = 0.9f;
				wings = null;
				bigScale = legend.scale;
				scale.set( bigScale );
				idle = HeroSprite.jianXianAction( legend, 0, 8, 6, true );
				run = HeroSprite.jianXianAction( legend, 1, 8, 20, true );
				attack = HeroSprite.jianXianAction( legend, 2, 8, 24, false );
				die = HeroSprite.jianXianAction( legend, 8, 5, 20, false );
				idle();
				return;
			}
			texture( Assets.Sprites.JIANXIAN );
			TextureFilm film = HeroSprite.jianxianFrames();
			shadowWidth = 0.9f;
			wings = null;
			bigScale = HeroSprite.JIANXIAN_SCALE;
			scale.set( bigScale );

			idle = new Animation( 1, true );
			idle.frames( film, 0, 1, 2, 3, 4, 3, 2, 1 );

			run = new Animation( 20, true );
			run.frames( film, 5, 6, 7, 8, 9, 10, 11 );

			die = new Animation( 20, false );
			die.frames( film, 27, 28, 29, 30, 31 );

			attack = new Animation( 18, false );
			attack.frames( film, 12, 13, 14, 15, 16, 17 );

			idle();
			return;
		}

		//装备皮肤：镜像也穿同一套皮肤（本体怎么显示，复制品就怎么显示）
		HeroSkin skin = HeroSkin.equippedFor( cls );

		// 小骷髅的选择界面图仅有一帧，战斗使用独立的矩形图集。
		if (LittleSkullSkin.is(skin)){
			texture(LittleSkullSkin.COMBAT);
			bigCell = LittleSkullSkin.COMBAT_W;
			footRow = LittleSkullSkin.FOOT_ROW;
			bigScale = LittleSkullSkin.SCALE;
			scale.set(bigScale);
			wings = null;
			shadowWidth = .28f;
			TextureFilm film = new TextureFilm(texture, bigCell, LittleSkullSkin.COMBAT_H);
			idle = new Animation(1, true);
			idle.frames(film, 0,0,0,1,0,0,1,1);
			run = new Animation(LittleSkullSkin.RUN_FPS, true);
			run.frames(film, 2,3,4,5,6,7);
			attack = new Animation(15, false);
			attack.frames(film, (Object[]) LittleSkullSkin.frames(21,13));
			die = new Animation(20, false);
			die.frames(film, 8,9,10,11,12,11);
			idle();
			return;
		}

		//行序随皮肤而异（牧师 7 行 / 深海女仆 11 行），按职业分流；帧号一律传 skin.cols。
		if (skin != null && skin.isHd()){
			texture( skin.sheet );
			bigCell = footRow = skin.frameSize;
			bigScale = skin.scale;
			scale.set(bigScale);
			wings = null;
			shadowWidth = .9f;
			if (HeroSkin.usesElfEpicLayout(skin)){
				idle = HeroSprite.rowAction(skin,0,12,6,true);
				run = HeroSprite.rowAction(skin,1,6,20,true);
				attack = HeroSprite.rowAction(skin,2,4,15,false);
				die = HeroSprite.rowAction(skin,8,6,20,false);
				idle();
				return;
			}
			TextureFilm film = HeroSprite.hdFilm( skin.sheet, skin.frameSize );
			int cols = skin.cols > 0 ? skin.cols : HeroSprite.HD_COLS;

			if (HeroSkin.STRONGMAN_SUNRISE.equals(skin.id)){
				idle = HeroSprite.rowAction(skin, 0, 12, 8, true);
				run = HeroSprite.rowAction(skin, 1, 6, 20, true);
				attack = HeroSprite.rowAction(skin, 2, 8, 30, false);
				die = HeroSprite.rowAction(skin, 9, 6, 20, false);
				idle();
				return;
			}

			if (skin.heroClass == HeroClass.HUNTRESS){
				idle = new Animation(6, true);
				idle.frames(film, HeroSprite.hdPingPong(0, 8, cols));
				run = HeroSprite.rowAction(skin, 1, 14, 20, true);
				attack = HeroSprite.rowAction(skin, 2, 6, 36, false);
				die = HeroSprite.rowAction(skin, 9, 4, 18, false);
				idle();
				return;
			}

			if (HeroSkin.MAGE_VESPER.equals( skin.id )){
				idle = HeroSprite.rowAction( skin, 0, 16, 8, true );
				run = HeroSprite.rowAction( skin, 1, 6, 20, true );
				attack = HeroSprite.rowAction( skin, 2, 8, 30, false );
				die = HeroSprite.rowAction( skin, 8, 6, 20, false );
				idle();
				return;
			}

			if (skin.heroClass == HeroClass.CLERIC){
				//牧师「菲比丘比」：0 待机10 / 1 攻击10（0-3 起手）/ 5 行走24 / 6 死亡4
				idle = new Animation( 6, true );
				idle.frames( film, HeroSprite.hdPingPong( 0, 10, cols ) );

				run = new Animation( 20, true );
				run.frames( film, HeroSprite.hdRange( 5, 0, 23, cols ) );

				die = new Animation( 18, false );
				die.frames( film, HeroSprite.hdRange( 6, 0, 3, cols ) );

				attack = new Animation( 36, false );
				attack.frames( film, HeroSprite.hdRange( 1, 0, 3, cols ) );

				idle();
				return;
			}

			//大力士「深海女仆」：0 饥饿 / 1 待机 / 4 攻击 / 5 行走 / 10 死亡
			idle = new Animation( 6, true );
			idle.frames( film, HeroSprite.hdPingPong( HeroSprite.ROW_IDLE, 10, cols ) );

			run = new Animation( 20, true );
			run.frames( film, HeroSprite.hdRange( HeroSprite.ROW_WALK, 0, 11, cols ) );

			die = new Animation( 18, false );
			die.frames( film, HeroSprite.hdRange( HeroSprite.ROW_DIE, 0, 3, cols ) );

			attack = new Animation( 36, false );
			attack.frames( film, HeroSprite.hdRange( HeroSprite.ROW_ATTACK, 0, 8, cols ) );

			idle();
			return;
		}

		//元素精灵图集帧宽 16px（本体 12px 居中 + 翅膀），需按专属宽度取帧，否则切片错位
		boolean elf = cls == HeroClass.ELEMENTAL_ELF;
		String skinSheet = skin != null ? skin.sheet : null;
		String sheet = skinSheet != null ? skinSheet : cls.spritesheet();
		texture( sheet );
		//tierFilm 按整数像素建帧表：旧浮点截断路径在皮肤 252x105 第 3/4/6 行产出空帧表 → play 即 NPE
		boolean basic = skin != null && skin.basicCell > 0;
		TextureFilm film = basic ? HeroSprite.tierFilm( sheet, tier, skin.basicCell, skin.basicCell )
				: HeroSprite.tierFilm( sheet, tier, elf ? HeroSprite.ELF_FRAME_WIDTH : FRAME_WIDTH, FRAME_HEIGHT );
		if (basic) scale.set( skin.scale );
		//阴影宽度按帧宽百分比：16px 帧按本体折算 0.9（=12px 帧的 1.2x）
		shadowWidth = (elf || basic) ? 0.9f : 1.2f;
		//元素精灵：翼已从图集全部拆出，改成子挂载图层（见 ElfWings / draw()）
		wings = elf ? (basic ? ElfWings.basicSide() : ElfWings.side()) : null;

		idle = new Animation( 1, true );
		idle.frames( film, 0, 0, 0, 1, 0, 0, 1, 1 );

		run = new Animation( 20, true );
		run.frames( film, 2, 3, 4, 5, 6, 7 );

		die = new Animation( 20, false );
		die.frames( film, 0 );

		attack = new Animation( 15, false );
		attack.frames( film, 13, 14, 15, 0 );

		idle();
	}
}
