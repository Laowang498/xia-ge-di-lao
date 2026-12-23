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

package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.effects.MapAmbience;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.EngineerVerifyScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.HomeItemVerifyScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.HomeScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.TitleScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.WarSideVerifyScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.WelcomeScene;
import com.watabou.noosa.Game;
import com.watabou.noosa.Scene;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.PlatformSupport;

public class ShatteredPixelDungeon extends Game {

	@Override
	public void pause() {
		MapAmbience.suspend();
		super.pause();
	}

	//rankings from v1.2.3 and older use a different score formula, so this reference is kept
	public static final int v1_2_3 = 628;

	//savegames from versions older than v3.1.1 are no longer supported, and data from them is ignored
	public static final int v3_1_1 = 850;
	public static final int v3_2_1 = 861; //last version for Android 4.4- and Java 8
	public static final int v3_2_5 = 877;
	public static final int v3_3_0 = 883;

	//starting here we are doing 2 version codes per public update, so use code-1 to get both
	public static final int v4_0_0 = 909;

	/** 后台自动验证入口（玩家要求 2026-10-10）：-Dverify.warside=1 时启动无 UI 验证场景，
	 *  自动生成战火支线各层并输出 PASS/FAIL 到 stdout 后退出，不进入正常游戏流程。 */
	private static Class<? extends Scene> defaultSceneClass() {
		if (System.getProperty("verify.warside") != null) {
			return WarSideVerifyScene.class;
		}
		//后台道具验证入口：家园新增药水/卷轴逐项实例化 + 使用逻辑校验（2026-11-20）。
		if (System.getProperty("verify.homeitems") != null) {
			return HomeItemVerifyScene.class;
		}
		//后台职业验证入口：机关师开局、天赋/塔/主动技/存档/换层全链路（2026-11-23）。
		if (System.getProperty("verify.engineer") != null) {
			return EngineerVerifyScene.class;
		}
		//后台 UI 检查入口：由 tools/run_latest_home.ps1 传入，直接打开家园场景。
		if (System.getProperty("jump.home") != null) {
			return HomeScene.class;
		}
		//真机验收入口（仅调试包设置）：直接打开家园矿洞首层。
		if (System.getProperty("jump.mine") != null) {
			return com.shatteredpixel.shatteredpixeldungeon.scenes.MineScene.class;
		}
		return WelcomeScene.class;
	}

	public ShatteredPixelDungeon( PlatformSupport platform ) {
		super( sceneClass == null ? defaultSceneClass() : sceneClass, platform );

		//pre-v3.3.0
		com.watabou.utils.Bundle.addAlias(
				com.shatteredpixel.shatteredpixeldungeon.items.keys.WornKey.class,
				"com.shatteredpixel.shatteredpixeldungeon.items.keys.SkeletonKey" );

		//血流成河→豪火球之术：旧存档装甲主动技类名迁移
		com.watabou.utils.Bundle.addAlias(
				com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.zealot.Fireball.class,
				"com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.zealot.BloodRiver" );

	}
	
	@Override
	public void create() {
		super.create();

		//覆盖安装自动迁移：旧版本音乐或资源包仍在设备上时，直接视为已安装资源包
		com.watabou.utils.MusicPack.tryAutoInstall();
		//高清角色海报包：放在游戏目录或应用可见文件区时自动沿用
		com.watabou.utils.PosterPack.tryAutoInstall();
		if (!com.watabou.utils.AdvancedArtPack.start(SPDSettings.advancedArt())
				&& SPDSettings.advancedArt() && !com.watabou.utils.AdvancedArtPack.installed()) {
			SPDSettings.advancedArt(false);
		}

		updateSystemUI();
		SPDAction.loadBindings();
		
		Music.INSTANCE.enable( SPDSettings.music() );
		Music.INSTANCE.volume( SPDSettings.musicVol()*SPDSettings.musicVol()/100f );
		Sample.INSTANCE.enable( SPDSettings.soundFx() );
		Sample.INSTANCE.volume( SPDSettings.SFXVol()*SPDSettings.SFXVol()/100f );

		Sample.INSTANCE.load( Assets.Sounds.all );
		
	}

	@Override
	public void finish() {
		if (!DeviceCompat.isiOS()) {
			super.finish();
		} else {
			//can't exit on iOS (Apple guidelines), so just go to title screen
			switchScene(TitleScene.class);
		}
	}

	public static void switchNoFade(Class<? extends PixelScene> c){
		switchNoFade(c, null);
	}

	public static void switchNoFade(Class<? extends PixelScene> c, SceneChangeCallback callback) {
		PixelScene.noFade = true;
		switchScene( c, callback );
	}
	
	@SuppressWarnings({"unchecked"})
	public static void seamlessResetScene(SceneChangeCallback callback) {
		if (scene() instanceof PixelScene){
			if (!(scene() instanceof RaidScene)) ((PixelScene) scene()).saveWindows();
			switchNoFade((Class<? extends PixelScene>) sceneClass, callback );
		} else {
			resetScene();
		}
	}
	
	public static void seamlessResetScene(){
		seamlessResetScene(null);
	}
	
	@Override
	protected void switchScene() {
		super.switchScene();
		if (scene instanceof PixelScene){
			((PixelScene) scene).restoreWindows();
		}
	}
	
	@Override
	public void resize( int width, int height ) {
		if (width == 0 || height == 0){
			return;
		}

		if (scene instanceof PixelScene && !(scene instanceof RaidScene) &&
				(height != Game.height || width != Game.width)) {
			PixelScene.noFade = true;
			((PixelScene) scene).saveWindows();
		}

		super.resize( width, height );

		updateDisplaySize();

	}
	
	@Override
	public void destroy(){
		super.destroy();
		GameScene.endActorThread();
	}
	
	public void updateDisplaySize(){
		platform.updateDisplaySize();
	}

	public static void updateSystemUI() {
		platform.updateSystemUI();
	}
}
