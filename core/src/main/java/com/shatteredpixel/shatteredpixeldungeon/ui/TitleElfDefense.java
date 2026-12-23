/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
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
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 主界面互动皮肤「精灵之森」的小游戏层：隐藏 UI 时生成，显示 UI / 切场景时立即销毁。
 *
 * 规则：
 *  - 点击地块 → 朝该地块发射魔弹（无限射程，1 发/秒）；
 *  - 按住精灵术士左右拖动；
 *  - 怪物贴脸（1 格内）自动近战杖击（combat 表 2~12 帧，对应素材 04~013）；
 *  - 怪物越过底线：精灵 -2 血（总 20）；血尽失败；
 *  - 1~4 波普通怪，第 5 波 BOSS 巨型史莱姆王；BOSS 死亡即胜利；
 *  - 每波清除弹三选一，无其它菜单、无奖励。
 */
public class TitleElfDefense extends Group {

	public interface Listener {
		/** 小游戏结束（胜利 / 失败 / 被动中止），由主界面负责恢复 UI */
		void onElfGameEnd( boolean victory );
	}

	//精灵术士图集（复用精灵保卫战素材：128×128 帧，6 列 × 5 行 = 30 帧，行优先 1~30）
	private static final String ELF_MOVE   = "sprites/elfdefense/hero/warlock_move.png";
	private static final String ELF_COMBAT = "sprites/elfdefense/hero/warlock_combat.png";
	private static final String BOLT_IMG   = "sprites/elfdefense/proj_magic.png";
	private static final String HEART_IMG  = "sprites/elfdefense/hero/fx_heart.png";
	private static final String BOSS_IMG   = "sprites/super_slime.png";
	//普通怪图集：各怪帧尺寸不同，必须逐怪取帧，否则会跳帧/错位
	private static final String[] MOB_IMGS = {
			"sprites/rat.png", "sprites/slime.png", "sprites/snake.png", "sprites/gnoll.png", "sprites/bat.png"
	};
	//帧尺寸取自各怪 Sprite 类的 TextureFilm（如 RatSprite 为 16×15）
	private static final int[] MOB_FRAME_W = { 16, 14, 12, 12, 15 };
	private static final int[] MOB_FRAME_H = { 15, 12, 11, 15, 15 };
	//行走帧序列取自各怪 Sprite 类的 run 动画
	private static final int[][] MOB_RUN_FRAMES = {
			{ 6, 7, 8, 9, 10 },   //老鼠
			{ 0, 2, 3, 3, 2, 0 }, //史莱姆
			{ 4, 5, 6, 7 },       //蛇
			{ 4, 5, 6, 7 },       //豺狼人
			{ 0, 1 }              //蝙蝠
	};
	//BOSS 皇冠史莱姆（第 5 波）：14×18 帧，行走 0/2/3
	private static final int[] BOSS_RUN_FRAMES = { 0, 2, 3, 3, 2, 0 };
	//BOSS 雪山大脚怪（第 10 波）：67×29 帧，行走 4~11
	private static final String BOSS2_IMG = "sprites/snow_mountain_bigfoot.png";
	private static final int BOSS2_FRAME_W = 67;
	private static final int BOSS2_FRAME_H = 29;
	private static final int[] BOSS2_RUN_FRAMES = { 4, 5, 6, 7, 8, 9, 10, 11 };

	//精灵帧段（0 基；注释内为素材 1 基序号）
	private static final int ELF_MOVE_START    = 0;  //01~010 移动循环
	private static final int ELF_MOVE_FRAMES   = 10;
	private static final int ELF_LAND_START    = 10; //011~013 落地
	private static final int ELF_LAND_FRAMES   = 3;
	private static final int ELF_IDLE_START    = 13; //014~021 待机
	private static final int ELF_IDLE_FRAMES   = 8;
	private static final int ELF_RANGED_START  = 21; //022~030 远程开火
	private static final int ELF_RANGED_FRAMES = 9;
	private static final int ELF_MELEE_START   = 3;  //combat 04~013 近战
	private static final int ELF_MELEE_FRAMES  = 10;

	private static final int ELF_ST_IDLE   = 0;
	private static final int ELF_ST_MOVE   = 1;
	private static final int ELF_ST_LAND   = 2;
	private static final int ELF_ST_RANGED = 3;
	private static final int ELF_ST_MELEE  = 4;

	//远程开火：击发帧（029~030）延迟出弹
	private static final float RANGED_RELEASE_DELAY = 0.50f;
	private static final float HINT_TIME = 6f;

	private static final int MAX_WAVE = 10;
	private static final int BOSS_WAVE_1 = 5;
	private static final int BOSS_WAVE_2 = 10;
	//0 表示该波为 BOSS 波（第 5 波史莱姆王，第 10 波雪山大脚怪）
	private static final int[] WAVE_MOBS = { 8, 10, 12, 14, 0, 16, 18, 20, 22, 0 };
	private static final float[] WAVE_INTERVAL = { 1.15f, 1.00f, 0.85f, 0.72f, 0f, 0.66f, 0.60f, 0.55f, 0.50f, 0f };
	private static final float[] WAVE_SPEED    = { 26f, 32f, 38f, 46f, 20f, 52f, 58f, 64f, 70f, 24f };
	private static final int BOSS_HP = 260;      //史莱姆王
	private static final int BOSS2_HP = 420;     //雪山大脚怪（血量更多，且只有一个）

	private static final int HP_MAX = 20;
	private static final int HP_LEAK = 2;
	private static final float MELEE_RANGE_RATIO = 0.30f;
	private static final float MELEE_CD = 0.8f;
	private static final float BOLT_SPEED = 520f;
	private static final float BOLT_HIT_RADIUS = 26f;
	private static final float SHOT_INTERVAL = 1.0f;
	private static final float CRIT_MULT = 2f;
	private static final float WAVE_ATK_GROWTH_MIN = 2;
	private static final float WAVE_ATK_GROWTH_MAX = 4;
	private static final float END_DELAY = 2.6f;

	private static final int COL_TEXT  = 0xB6F0D8;
	private static final int COL_GOLD  = 0xF0D08C;
	private static final int COL_WARN  = 0xFF8A7A;

	private final Listener listener;

	private final int screenW;
	private final int screenH;

	private MovieClip elfMove;
	private MovieClip elfLand;
	private MovieClip elfIdle;
	private MovieClip elfRanged;
	private MovieClip elfMelee;
	private int elfState = -1;
	private float elfStateTimer;
	private float elfX;
	private float elfFeetY;
	private float elfHeight;
	private float elfScale;
	private float baseLine;
	private float meleeRange;
	private float hintTimer = HINT_TIME;

	private final ArrayList<Mob> mobs = new ArrayList<>();
	private final ArrayList<Bolt> bolts = new ArrayList<>();

	private float shotCd;
	private float meleeCd;
	private float spawnCd;
	private float endTimer;
	private int pendingSpawns;
	private int bossKind;
	private boolean spawningBoss;
	private boolean waveCleared;

	private int wave = 1;
	private int hp = HP_MAX;
	private int atkMin = 4;
	private int atkMax = 7;
	private float critChance = 0.05f;
	private int speedStacks = 0;
	private int slowStacks = 0;      //怪物减速：每层 -10% 移速，最低 20%
	private boolean doubleShot = false; //双重发射：额外一发 50% 伤害的魔弹

	private boolean choosing;
	private boolean ended;
	private boolean victory;
	private boolean dragUi;
	private boolean dragMoved;
	private float dragOffX;
	private float dragOffY;
	private boolean tapPending;
	private final PointF tapPos = new PointF();
	//远程开火：动画播放到击发帧时再真正出弹
	private boolean shotPending;
	private float shotDelay;
	private final PointF shotTarget = new PointF();

	private ColorBlock hudBar;
	private ColorBlock hudLine;
	private ColorBlock bossBarBg;
	private ColorBlock bossBarFill;
	private RenderedTextBlock waveText;
	private RenderedTextBlock atkText;
	private RenderedTextBlock critText;
	private RenderedTextBlock speedText;
	private RenderedTextBlock hintText;
	private RenderedTextBlock endText;
	private RenderedTextBlock endSub;
	private final ArrayList<Image> hearts = new ArrayList<>();

	private ColorBlock cardDim;
	private final ArrayList<Card> cards = new ArrayList<>();
	private PointerArea pointer;
	/** 主界面「显示 UI」按钮区域（相机坐标），点击此区域不发射，避免误触 */
	private float showUiX = -1, showUiY = -1, showUiW = -1, showUiH = -1;

	//复用帧表（只创建一次，避免每次攻击/近战重复解析图集）
	private TextureFilmPtr filmMove;
	private TextureFilmPtr filmCombat;
	private TextureFilmPtr filmBoss;
	private TextureFilmPtr filmBoss2;
	private final ArrayList<TextureFilmPtr> filmMobs = new ArrayList<>();

	public TitleElfDefense( Listener listener ){
		this.listener = listener;
		screenW = Camera.main.width;
		screenH = Camera.main.height;

		elfHeight = Math.min( screenH * 0.16f, 230f );
		elfScale = elfHeight / 128f;
		elfFeetY = screenH - 18;
		elfX = screenW / 2f;
		//底线固定为精灵初始脚底：精灵可自由拖动，但怪物越线扣血判定不随之移动
		baseLine = elfFeetY;
		meleeRange = elfHeight * MELEE_RANGE_RATIO;

		filmMove = new TextureFilmPtr( ELF_MOVE, 128, 128 );
		filmCombat = new TextureFilmPtr( ELF_COMBAT, 128, 128 );
		filmBoss = new TextureFilmPtr( BOSS_IMG, 14, 18 );
		filmBoss2 = new TextureFilmPtr( BOSS2_IMG, BOSS2_FRAME_W, BOSS2_FRAME_H );
		for (int i = 0; i < MOB_IMGS.length; i++){
			filmMobs.add( new TextureFilmPtr( MOB_IMGS[i], MOB_FRAME_W[i], MOB_FRAME_H[i] ) );
		}

		buildElf();
		buildHud();
		buildPointer();

		startWave( Math.max( 1, Integer.getInteger( "dilao.test.wave", 1 ) ) ); // TEMP-TEST-ONLY
		layoutHud();
	}

	/** 主界面告知「显示 UI」按钮的位置（避免点击它时误发射） */
	public void setShowUiArea( float x, float y, float w, float h ){
		showUiX = x;
		showUiY = y;
		showUiW = w;
		showUiH = h;
	}

	// ================= 构建 =================

	private void buildElf(){
		elfMove = new MovieClip( ELF_MOVE );
		elfMove.scale.set( elfScale );
		elfMove.visible = false;
		add( elfMove );

		elfLand = new MovieClip( ELF_MOVE );
		elfLand.scale.set( elfScale );
		elfLand.visible = false;
		add( elfLand );

		elfIdle = new MovieClip( ELF_MOVE );
		elfIdle.scale.set( elfScale );
		add( elfIdle );

		elfRanged = new MovieClip( ELF_MOVE );
		elfRanged.scale.set( elfScale );
		elfRanged.visible = false;
		add( elfRanged );

		elfMelee = new MovieClip( ELF_COMBAT );
		elfMelee.scale.set( elfScale );
		elfMelee.visible = false;
		add( elfMelee );

		playState( ELF_ST_IDLE );
	}

	/** 精灵动画状态机：待机 / 移动 / 落地 / 远程 / 近战，同一时刻只显示一套 */
	private void playState( int st ){
		//移动/待机为循环态，重复进入不必重播；落地/远程/近战为单次态，
		//即使同态也要重播并重置计时器——否则计时器已归零时再次触发会卡在该态（输入全被状态守卫吃掉）
		if (elfMove == null || (elfState == st && (st == ELF_ST_IDLE || st == ELF_ST_MOVE))) return;
		elfState = st;
		elfMove.visible   = st == ELF_ST_MOVE;
		elfLand.visible   = st == ELF_ST_LAND;
		elfIdle.visible   = st == ELF_ST_IDLE;
		elfRanged.visible = st == ELF_ST_RANGED;
		elfMelee.visible  = st == ELF_ST_MELEE;

		switch (st){
			case ELF_ST_MOVE:
				elfMove.play( anim( 12, true, filmMove, ELF_MOVE_START, ELF_MOVE_FRAMES ) );
				elfStateTimer = 0f;
				break;
			case ELF_ST_LAND:
				elfLand.play( anim( 12, false, filmMove, ELF_LAND_START, ELF_LAND_FRAMES ) );
				elfStateTimer = ELF_LAND_FRAMES / 12f;
				break;
			case ELF_ST_RANGED:
				elfRanged.play( anim( 14, false, filmMove, ELF_RANGED_START, ELF_RANGED_FRAMES ) );
				elfStateTimer = ELF_RANGED_FRAMES / 14f;
				break;
			case ELF_ST_MELEE:
				elfMelee.play( anim( 16, false, filmCombat, ELF_MELEE_START, ELF_MELEE_FRAMES ) );
				elfStateTimer = ELF_MELEE_FRAMES / 16f;
				break;
			default:
				elfIdle.play( anim( 10, true, filmMove, ELF_IDLE_START, ELF_IDLE_FRAMES ) );
				elfStateTimer = 0f;
				break;
		}
		layoutElf();
	}

	private void hideElf(){
		if (elfMove != null)   elfMove.visible = false;
		if (elfLand != null)   elfLand.visible = false;
		if (elfIdle != null)   elfIdle.visible = false;
		if (elfRanged != null) elfRanged.visible = false;
		if (elfMelee != null)  elfMelee.visible = false;
	}

	private void layoutElf(){
		if (elfIdle == null) return;
		float left = elfX - elfIdle.width() / 2f;
		float top = elfFeetY - elfIdle.height();
		elfIdle.x = left;   elfIdle.y = top;
		elfMove.x = left;   elfMove.y = top;
		elfLand.x = left;   elfLand.y = top;
		elfRanged.x = left; elfRanged.y = top;
		elfMelee.x = left;  elfMelee.y = top;
	}

	private void buildHud(){
		hudBar = new ColorBlock( screenW, 1, 0xD9000C0B );
		hudBar.y = 0;
		add( hudBar );

		//顶栏底部分隔线：一像素翠绿亮线，避免顶栏与场景糊在一起
		hudLine = new ColorBlock( screenW, 1, 0x8062E0B0 );
		hudLine.y = 0;
		add( hudLine );

		Image heartSample = new Image( HEART_IMG );
		float heartSize = 18f;
		for (int i = 0; i < HP_MAX / HP_LEAK; i++){
			Image h = new Image( HEART_IMG );
			float s = heartSize / Math.max( heartSample.width(), heartSample.height() );
			h.scale.set( s );
			add( h );
			hearts.add( h );
		}

		waveText  = PixelScene.renderTextBlock( 12 );
		atkText   = PixelScene.renderTextBlock( 9 );
		critText  = PixelScene.renderTextBlock( 9 );
		speedText = PixelScene.renderTextBlock( 9 );
		hintText  = PixelScene.renderTextBlock( 8 );
		add( waveText ); add( atkText ); add( critText ); add( speedText ); add( hintText );

		endText = PixelScene.renderTextBlock( 30 );
		endSub  = PixelScene.renderTextBlock( 9 );
		endText.visible = false;
		endSub.visible = false;
		add( endText ); add( endSub );

		bossBarBg = new ColorBlock( 1, 1, 0xCC200A0A );
		bossBarFill = new ColorBlock( 1, 1, 0xEEDC4646 );
		bossBarBg.visible = false;
		bossBarFill.visible = false;
		add( bossBarBg ); add( bossBarFill );

		hintText.text( "点击地块发射魔弹 · 拖动精灵自由移动" );
		refreshStats();
	}

	private void buildPointer(){
		pointer = new PointerArea( 0, 0, screenW, screenH ){
			@Override
			protected void onPointerDown( PointerEvent e ){
				if (ended || choosing || e == null) return;
				PointF p = Camera.main.screenToCamera( (int)e.current.x, (int)e.current.y );
				if (inShowUiArea( p.x, p.y )){
					return;
				}
				dragUi = false;
				dragMoved = false;
				if (inElf( p.x, p.y )){
					dragUi = true;
					dragOffX = p.x - elfX;
					dragOffY = p.y - elfFeetY;
					tapPending = false;
				} else {
					tapPending = true;
					tapPos.set( p.x, p.y );
				}
			}

			@Override
			protected void onDrag( PointerEvent e ){
				if (!dragUi || ended || e == null) return;
				PointF p = Camera.main.screenToCamera( (int)e.current.x, (int)e.current.y );
				//全屏自由拖动：横向留出半个身位，纵向不越过顶栏 HUD、不沉出屏幕
				float halfW = elfIdle.width() * 0.34f;
				float minY = 78f + elfHeight * 0.45f;
				float maxY = screenH - 8f;
				elfX = clamp( p.x - dragOffX, halfW, screenW - halfW );
				elfFeetY = clamp( p.y - dragOffY, minY, maxY );
				if (!dragMoved){
					dragMoved = true;
				}
				if (dragMoved && elfState != ELF_ST_MOVE){
					playState( ELF_ST_MOVE );
				}
				layoutElf();
			}

			@Override
			protected void onPointerUp( PointerEvent e ){
				if (dragUi){
					dragUi = false;
					if (dragMoved){
						//松手 → 落地动画（011~013），播完自动回待机
						playState( ELF_ST_LAND );
					} else if (elfState == ELF_ST_MOVE){
						playState( ELF_ST_IDLE );
					}
					dragMoved = false;
					return;
				}
				if (tapPending && !ended && !choosing){
					tapPending = false;
					fireAt( tapPos.x, tapPos.y );
				}
				tapPending = false;
			}
		};
		pointer.blockLevel = PointerArea.NEVER_BLOCK;
		add( pointer );
	}

	private boolean inShowUiArea( float x, float y ){
		if (showUiW <= 0 || showUiH <= 0) return false;
		return x >= showUiX - 6 && x <= showUiX + showUiW + 6
				&& y >= showUiY - 6 && y <= showUiY + showUiH + 6;
	}

	private boolean inElf( float x, float y ){
		float halfW = elfHeight * 0.34f;
		return x >= elfX - halfW && x <= elfX + halfW
				&& y >= elfFeetY - elfHeight && y <= elfFeetY + 6;
	}

	// ================= 波次 / 刷怪 =================

	private void startWave( int w ){
		wave = Math.max( 1, Math.min( w, MAX_WAVE ) );
		waveCleared = false;
		bossKind = (wave == BOSS_WAVE_1) ? 1 : (wave == BOSS_WAVE_2 ? 2 : 0);
		spawningBoss = bossKind > 0;
		pendingSpawns = spawningBoss ? 1 : WAVE_MOBS[wave - 1];
		spawnCd = 0.4f;
		refreshStats();
	}

	private void spawnNext(){
		spawnMob( bossKind );
		if (bossKind > 0){
			bossBarBg.visible = true;
			bossBarFill.visible = true;
			layoutBossBar();
		}
	}

	private void spawnMob( int kind ){
		MovieClip clip;
		float scale;
		if (kind > 0){
			if (kind == 2){
				clip = new MovieClip( BOSS2_IMG );
				clip.play( animSeq( 9, true, filmBoss2, BOSS2_RUN_FRAMES ) );
				scale = Math.min( screenW, screenH ) * 0.26f / BOSS2_FRAME_H;
			} else {
				clip = new MovieClip( BOSS_IMG );
				clip.play( animSeq( 8, true, filmBoss, BOSS_RUN_FRAMES ) );
				scale = Math.min( screenW, screenH ) * 0.30f / 18f;
			}
		} else {
			int idx = Random.Int( MOB_IMGS.length );
			clip = new MovieClip( MOB_IMGS[idx] );
			clip.play( animSeq( 8, true, filmMobs.get( idx ), MOB_RUN_FRAMES[idx] ) );
			scale = Math.min( screenW, screenH ) * 0.075f
					/ Math.max( MOB_FRAME_W[idx], MOB_FRAME_H[idx] );
		}
		clip.scale.set( scale );
		float margin = clip.width() / 2f + 8;
		clip.x = Random.Float( margin, screenW - margin );
		clip.y = -clip.height() - Random.Float( 0, 40 );
		add( clip );

		Mob m = new Mob();
		m.clip = clip;
		m.kind = kind;
		m.boss = kind > 0;
		m.maxHp = kind == 2 ? BOSS2_HP : (kind == 1 ? BOSS_HP : 6 + wave * 3);
		m.hp = m.maxHp;
		float baseSpeed = WAVE_SPEED[wave - 1];
		m.speed = baseSpeed * (0.85f + Random.Float() * 0.3f);

		//头顶血条：底槽 + 血量填充，随怪物位置逐帧跟随
		m.barBg = new ColorBlock( 1, 1, 0xCC0A0F0C );
		m.barFill = new ColorBlock( 1, 1, m.boss ? 0xFFE0645A : 0xFF7CE08C );
		add( m.barBg );
		add( m.barFill );
		layoutMobBar( m );

		mobs.add( m );
	}

	/** 怪物血条跟随：底槽 3px，内填充 1px，按剩余血量比例缩放 */
	private void layoutMobBar( Mob m ){
		if (m.barBg == null) return;
		if (m.dead){
			m.barBg.visible = false;
			m.barFill.visible = false;
			return;
		}
		float w = clamp( m.clip.width() * 0.82f, 14f, 64f );
		float x = m.clip.x + (m.clip.width() - w) / 2f;
		float y = m.clip.y - 7;
		m.barBg.x = x;
		m.barBg.y = y;
		m.barBg.size( w, 3 );
		m.barFill.x = x + 1;
		m.barFill.y = y + 1;
		m.barFill.size( Math.max( 1f, (w - 2f) * Math.max( 0, m.hp ) / (float)m.maxHp ), 1 );
	}

	// ================= 攻击 =================

	private void fireAt( float tx, float ty ){
		if (shotCd > 0 || ended || choosing) return;
		float interval = SHOT_INTERVAL / (1f + 0.15f * speedStacks);
		shotCd = interval;

		//先播远程开火动画（022~030），到击发帧再出弹
		shotPending = true;
		shotDelay = RANGED_RELEASE_DELAY;
		shotTarget.set( tx, ty );
		playState( ELF_ST_RANGED );
		Sample.INSTANCE.play( Assets.Sounds.ZAP, 0.7f );
	}

	/** 击发帧实际生成魔弹，从法杖杖头朝目标点飞行；双重发射时补一发 50% 伤害的偏置副弹 */
	private void spawnBolt(){
		spawnSingleBolt( shotTarget.x, shotTarget.y, 1f );
		if (doubleShot){
			float ox = (shotTarget.x > elfX ? 1f : -1f) * 26f;
			spawnSingleBolt( shotTarget.x + ox, shotTarget.y + 18f, 0.5f );
		}
	}

	private void spawnSingleBolt( float tx, float ty, float dmgScale ){
		Bolt b = new Bolt();
		b.dmgScale = dmgScale;
		b.img = new Image( BOLT_IMG );
		float s = 18f / Math.max( b.img.width(), b.img.height() ) * (dmgScale < 1f ? 0.8f : 1f);
		b.img.scale.set( s );
		b.x = elfX;
		b.y = elfFeetY - elfHeight * 0.62f;
		b.tx = tx;
		b.ty = ty;
		float dx = b.tx - b.x, dy = b.ty - b.y;
		float len = (float)Math.sqrt( dx * dx + dy * dy );
		if (len < 1f) len = 1f;
		b.vx = dx / len * BOLT_SPEED;
		b.vy = dy / len * BOLT_SPEED;
		b.img.x = b.x - b.img.width() / 2f;
		b.img.y = b.y - b.img.height() / 2f;
		add( b.img );
		bolts.add( b );
	}

	/** 按魔弹伤害倍率结算（副弹 50%） */
	private int boltDamage( Bolt b ){
		int dmg = rollDamage();
		if (b.dmgScale < 1f){
			dmg = Math.max( 1, Math.round( dmg * b.dmgScale ) );
		}
		return dmg;
	}

	private int rollDamage(){
		int dmg = Random.Int( atkMin, atkMax );
		if (Random.Float() < critChance){
			dmg = Math.round( dmg * CRIT_MULT );
		}
		return dmg;
	}

	private void damageMob( Mob m, int dmg ){
		if (m.dead) return;
		m.hp -= dmg;
		if (m.hp <= 0){
			m.hp = 0;
			m.dead = true;
			m.clip.visible = false;
			m.clip.kill();
			if (m.barBg != null){
				m.barBg.visible = false;
				m.barBg.kill();
			}
			if (m.barFill != null){
				m.barFill.visible = false;
				m.barFill.kill();
			}
		} else {
			//受击显红：短促闪红后恢复原色
			m.flash = 0.12f;
			m.clip.hardlight( 0xFF5858 );
		}
	}

	private void triggerMelee( Mob m ){
		meleeCd = MELEE_CD;
		playState( ELF_ST_MELEE );
		Sample.INSTANCE.play( Assets.Sounds.HIT_CRUSH, 0.8f );
		damageMob( m, rollDamage() );
	}

	// ================= 每帧 =================

	@Override
	public void update(){
		super.update();

		float dt = Game.elapsed;
		if (ended){
			endTimer -= dt;
			if (endTimer <= 0){
				finish();
			}
			return;
		}
		if (choosing){
			//防卡死：卡片若因异常未生成，立即解除选择态，避免整局输入被锁死
			if (cards.isEmpty()){
				choosing = false;
			} else {
				return;
			}
		}

		shotCd -= dt;
		meleeCd -= dt;

		//单次动画（落地 / 远程 / 近战）播完回待机（拖动中回移动）
		if (elfStateTimer > 0){
			elfStateTimer -= dt;
			if (elfStateTimer <= 0){
				elfStateTimer = 0;
				if (elfState == ELF_ST_LAND || elfState == ELF_ST_RANGED || elfState == ELF_ST_MELEE){
					playState( dragUi ? ELF_ST_MOVE : ELF_ST_IDLE );
				}
			}
		}

		//远程开火：动画走到击发帧才生成魔弹
		if (shotPending){
			shotDelay -= dt;
			if (shotDelay <= 0){
				shotPending = false;
				spawnBolt();
			}
		}

		if (hintTimer > 0){
			hintTimer -= dt;
			if (hintTimer <= 0 && hintText != null){
				hintText.visible = false;
			}
		}

		updateBolts( dt );
		updateMobs( dt );
		updateSpawning( dt );
		checkWaveClear();
		layoutHud();
	}

	private void updateBolts( float dt ){
		for (int i = bolts.size() - 1; i >= 0; i--){
			Bolt b = bolts.get( i );
			b.x += b.vx * dt;
			b.y += b.vy * dt;
			b.img.x = b.x - b.img.width() / 2f;
			b.img.y = b.y - b.img.height() / 2f;

			Mob hit = null;
			for (Mob m : mobs){
				if (m.dead) continue;
				float mx = m.clip.x + m.clip.width() / 2f;
				float my = m.clip.y + m.clip.height() / 2f;
				float r = Math.max( m.clip.width(), m.clip.height() ) / 2f + 8;
				float dx = mx - b.x, dy = my - b.y;
				if (dx * dx + dy * dy <= (r + 8) * (r + 8)){
					hit = m;
					break;
				}
			}

			boolean arrived = Math.abs( b.x - b.tx ) < 14 && Math.abs( b.y - b.ty ) < 14;
			if (hit != null || arrived || b.x < -40 || b.x > screenW + 40 || b.y < -40){
				if (hit != null){
					damageMob( hit, boltDamage( b ) );
					Sample.INSTANCE.play( Assets.Sounds.HIT_MAGIC, 0.55f );
				}
				b.img.kill();
				bolts.remove( i );
			}
		}
	}

	private void updateMobs( float dt ){
		float nearestDist = Float.MAX_VALUE;
		Mob nearest = null;

		for (int i = mobs.size() - 1; i >= 0; i--){
			Mob m = mobs.get( i );
			if (m.dead){
				mobs.remove( i );
				continue;
			}
			//怪物减速词条：每层 -10%，最低保留 20% 移速
			float slowMul = Math.max( 0.2f, 1f - 0.10f * slowStacks );
			m.clip.y += m.speed * slowMul * dt;

			//受击闪红结束，恢复原色
			if (m.flash > 0){
				m.flash -= dt;
				if (m.flash <= 0){
					m.clip.resetColor();
				}
			}

			float bottom = m.clip.y + m.clip.height();
			if (bottom >= baseLine){
				if (m.boss){
					//BOSS 不消失：扣血后回到顶部，避免被"漏掉"直接算清场
					hp -= HP_LEAK;
					m.clip.y = -m.clip.height();
					layoutMobBar( m );
				} else {
					hp -= HP_LEAK;
					m.clip.kill();
					m.dead = true;
					if (m.barBg != null){
						m.barBg.visible = false;
						m.barBg.kill();
					}
					if (m.barFill != null){
						m.barFill.visible = false;
						m.barFill.kill();
					}
					mobs.remove( i );
				}
				refreshHearts();
				if (hp <= 0){
					endGame( false );
					return;
				}
				continue;
			}

			layoutMobBar( m );

			//近战判定：以精灵胸口为圆心，随精灵当前位置移动
			float mx = m.clip.x + m.clip.width() / 2f;
			float my = m.clip.y + m.clip.height() / 2f;
			float dx = mx - elfX, dy = my - (elfFeetY - elfHeight * 0.5f);
			float dist = (float)Math.sqrt( dx * dx + dy * dy );
			if (dist < nearestDist){
				nearestDist = dist;
				nearest = m;
			}
		}

		//近战可随时插入（动画期间仍允许拖动/远程），但远程开火动画期间让位，避免打断出手
		if (nearest != null && nearestDist <= meleeRange && meleeCd <= 0
				&& elfState != ELF_ST_RANGED && elfState != ELF_ST_MELEE){
			triggerMelee( nearest );
		}
	}

	private void updateSpawning( float dt ){
		if (pendingSpawns <= 0) return;
		spawnCd -= dt;
		if (spawnCd <= 0){
			spawnNext();
			pendingSpawns--;
			spawnCd = spawningBoss ? 0f : WAVE_INTERVAL[wave - 1] * Random.Float( 0.8f, 1.2f );
		}
	}

	private void checkWaveClear(){
		if (waveCleared || pendingSpawns > 0) return;
		for (Mob m : mobs){
			if (!m.dead) return;
		}
		waveCleared = true;

		//第 5 波史莱姆王只是中段 BOSS，击败后继续；第 10 波雪山大脚怪才是终局
		if (spawningBoss && wave >= MAX_WAVE){
			endGame( true );
			return;
		}
		if (spawningBoss){
			bossBarBg.visible = false;
			bossBarFill.visible = false;
		}

		//每波固定成长：攻击 +2~4
		int grow = Random.Int( (int)WAVE_ATK_GROWTH_MIN, (int)WAVE_ATK_GROWTH_MAX );
		atkMin += grow;
		atkMax += grow;
		refreshStats();

		showCards();
	}

	// ================= 三选一 =================

	private void showCards(){
		choosing = true;
		cardDim = new ColorBlock( screenW, screenH, 0xCC000606 );
		add( cardDim );

		//五选一：每波从五种可叠加词条中挑一个
		final int COLS = 5;
		float gap = 8f;
		float cardW = Math.min( (screenW - (COLS - 1) * gap - 2 * 12f) / COLS, screenW * 0.19f );
		float cardH = Math.min( screenH * 0.34f, cardW * 1.75f );
		float y = (screenH - cardH) / 2f + 10;
		float startX = (screenW - (COLS * cardW + (COLS - 1) * gap)) / 2f;

		String[][] data = {
				{ "攻速", "+15%", "攻击间隔缩短\n（叠加）" },
				{ "攻击力", "+2~5", "立即提升\n（本波随机）" },
				{ "暴击率", "+10%", "暴击造成\n双倍伤害" },
				{ "双重发射", "+1 弹", "额外发射一弹\n伤害 -50%" },
				{ "怪物减速", "-10%", "全体移速下降\n最低 20%" }
		};
		int[] colors = { 0x96E8E8, 0xF0D08C, 0xFF9680, 0xC8A0FF, 0xA8E0F8 };

		for (int i = 0; i < COLS; i++){
			final int idx = i;
			Card c = new Card( data[i], colors[i], new Runnable(){
				@Override
				public void run(){
					applyUpgrade( idx );
				}
			});
			c.setRect( startX + i * (cardW + gap), y, cardW, cardH );
			add( c );
			cards.add( c );
		}
		refreshStats();
	}

	private void applyUpgrade( int idx ){
		//只有卡片展示期间的一次点击有效：防止重复触发把波次冲出上限
		if (!choosing || ended) return;

		switch (idx){
			case 0:
				speedStacks++;
				break;
			case 1:
				int add = Random.Int( 2, 5 );
				atkMin += add;
				atkMax += add;
				break;
			case 2:
				critChance += 0.10f;
				break;
			case 3:
				doubleShot = true;
				break;
			default:
				slowStacks++;
				break;
		}
		for (Card c : cards){
			c.kill();
		}
		cards.clear();
		if (cardDim != null){
			cardDim.kill();
			cardDim = null;
		}
		choosing = false;
		refreshStats();
		startWave( wave + 1 );
	}

	// ================= 结算 =================

	private void endGame( boolean win ){
		if (ended) return;
		ended = true;
		victory = win;
		endTimer = END_DELAY;
		choosing = false;

		for (Bolt b : bolts){
			b.img.kill();
		}
		bolts.clear();
		for (Mob m : mobs){
			if (!m.dead){
				m.clip.kill();
				if (m.barBg != null) m.barBg.kill();
				if (m.barFill != null) m.barFill.kill();
			}
		}
		mobs.clear();
		if (bossBarBg != null){
			bossBarBg.visible = false;
			bossBarFill.visible = false;
		}
		hideElf();
		if (hintText != null) hintText.visible = false;
		for (Card c : cards){
			c.kill();
		}
		cards.clear();
		if (cardDim != null){
			cardDim.kill();
			cardDim = null;
		}

		endText.text( win ? "胜  利" : "失  败" );
		endText.hardlight( win ? 0xFFF6D8 : 0xFF8A7A );
		endSub.text( win ? "雪山大脚怪 已击败" : "精灵倒下了" );
		endSub.hardlight( COL_TEXT );
		endText.visible = true;
		endSub.visible = true;
		layoutHud();
	}

	private void finish(){
		if (listener != null){
			listener.onElfGameEnd( victory );
		}
		kill();
	}

	// ================= HUD =================

	private void refreshStats(){
		if (waveText == null) return;
		waveText.text( spawningBoss ? "第 " + wave + " / " + MAX_WAVE + " 波 · BOSS" : "第 " + wave + " / " + MAX_WAVE + " 波" );
		waveText.hardlight( spawningBoss ? COL_WARN : COL_TEXT );
		atkText.text( "攻击 " + atkMin + "-" + atkMax );
		atkText.hardlight( COL_GOLD );
		critText.text( "暴击 " + Math.round( critChance * 100 ) + "%" );
		critText.hardlight( COL_TEXT );
		speedText.text( String.format( "攻速 %.2f/s", 1f / (SHOT_INTERVAL / (1f + 0.15f * speedStacks)) )
				+ (doubleShot ? " · 双发" : "")
				+ (slowStacks > 0 ? " · 减速" + Math.round( Math.min( 0.8f, 0.10f * slowStacks ) * 100 ) + "%" : "") );
		speedText.hardlight( COL_TEXT );
		hintText.hardlight( COL_TEXT );
		refreshHearts();
		layoutHud();
	}

	private void refreshHearts(){
		int full = Math.max( 0, hp ) / HP_LEAK;
		for (int i = 0; i < hearts.size(); i++){
			hearts.get( i ).alpha( i < full ? 1f : 0.22f );
		}
	}

	private void layoutHud(){
		if (hudBar == null) return;
		float pad = 12;
		hudBar.size( screenW, 70 );
		hudLine.y = 70;

		waveText.setPos( pad, 10 );
		atkText.setPos( screenW - pad - atkText.width(), 12 );
		critText.setPos( screenW - pad - critText.width(), 28 );
		speedText.setPos( screenW - pad - speedText.width(), 44 );

		float hx = pad;
		for (Image h : hearts){
			h.x = hx;
			h.y = 42;
			hx += h.width() + 3;
		}

		//提示文字放在精灵上方，避免被人物挡住；6 秒后自动淡出
		hintText.setPos( (screenW - hintText.width()) / 2f, screenH - elfHeight * 0.9f - 26f );

		if (endText.visible){
			endText.setPos( (screenW - endText.width()) / 2f, screenH * 0.40f - endText.height() / 2f );
			endSub.setPos( (screenW - endSub.width()) / 2f, endText.bottom() + 14 );
		}

		layoutBossBar();
	}

	private void layoutBossBar(){
		if (bossBarBg == null || !bossBarBg.visible) return;
		bossBarBg.x = 12;
		bossBarBg.y = 74;
		bossBarBg.size( screenW - 24, 10 );

		float pct = 0f;
		for (Mob m : mobs){
			if (m.boss && !m.dead){
				pct = Math.max( 0f, (float)m.hp / m.maxHp );
			}
		}
		bossBarFill.x = 13;
		bossBarFill.y = 75;
		bossBarFill.size( Math.max( 1, (screenW - 26) * pct ), 8 );
	}

	// ================= 辅助 =================

	private static float clamp( float v, float min, float max ){
		return v < min ? min : (v > max ? max : v);
	}

	private static MovieClip.Animation anim( int fps, boolean loop, TextureFilmPtr film, int start, int count ){
		MovieClip.Animation a = new MovieClip.Animation( fps, loop );
		Object[] ids = new Object[count];
		for (int i = 0; i < count; i++){
			ids[i] = start + i;
		}
		a.frames( film.film, ids );
		return a;
	}

	/** 按指定帧序列播放（怪物图集的 run 序列帧不一定是连续区间） */
	private static MovieClip.Animation animSeq( int fps, boolean loop, TextureFilmPtr film, int[] ids ){
		MovieClip.Animation a = new MovieClip.Animation( fps, loop );
		Object[] o = new Object[ids.length];
		for (int i = 0; i < ids.length; i++){
			o[i] = ids[i];
		}
		a.frames( film.film, o );
		return a;
	}

	/** 帧表包装：只创建一次 TextureFilm，供 Animation.frames 取帧 */
	private static class TextureFilmPtr {
		private final com.watabou.noosa.TextureFilm film;
		TextureFilmPtr( String asset, int fw, int fh ){
			film = new com.watabou.noosa.TextureFilm( asset, fw, fh );
		}
	}

	private static class Mob {
		MovieClip clip;
		ColorBlock barBg;
		ColorBlock barFill;
		int kind;            //0=普通怪，1=史莱姆王，2=雪山大脚怪
		boolean boss;
		boolean dead;
		int hp;
		int maxHp;
		float speed;
		float flash;
	}

	private static class Bolt {
		Image img;
		float x, y;
		float tx, ty;
		float vx, vy;
		float dmgScale;      //伤害倍率（双重发射的副弹为 0.5）
	}

	/** 三选一卡片：边框 + 标题 + 数值 + 说明 */
	private class Card extends Button {

		private final ColorBlock border;
		private final ColorBlock bg;
		private final RenderedTextBlock t1, t2, t3;
		private final int accent;
		private final Runnable action;

		Card( String[] data, int accent, Runnable action ){
			this.accent = accent;
			this.action = action;

			border = new ColorBlock( 1, 1, 0xFF000000 | accent );
			add( border );
			bg = new ColorBlock( 1, 1, 0xF2101A19 );
			add( bg );

			t1 = PixelScene.renderTextBlock( 9 );
			t1.text( data[0] );
			t1.hardlight( accent );
			add( t1 );

			t2 = PixelScene.renderTextBlock( 14 );
			t2.text( data[1] );
			t2.hardlight( 0xFFFFFF );
			add( t2 );

			t3 = PixelScene.renderTextBlock( 7 );
			t3.text( data[2] );
			t3.hardlight( 0xC8E0DA );
			add( t3 );
		}

		@Override
		protected void onClick(){
			if (action != null) action.run();
		}

		@Override
		protected void layout(){
			super.layout();
			border.x = x;
			border.y = y;
			border.size( width, height );
			bg.x = x + 2;
			bg.y = y + 2;
			bg.size( width - 4, height - 4 );

			float cx = x + width / 2f;
			t1.setPos( cx - t1.width() / 2f, y + height * 0.16f );
			t2.setPos( cx - t2.width() / 2f, y + height * 0.30f );
			t3.setPos( cx - t3.width() / 2f, y + height * 0.60f );
		}
	}
}
