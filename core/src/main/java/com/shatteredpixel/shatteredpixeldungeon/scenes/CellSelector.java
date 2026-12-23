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

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTrapActions;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EventMuscleGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Hilo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetBear;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetBlackEgg;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSnowEgg;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RatKingAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Succubus;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WoodenPuppet;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.CharmInteractions;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndPetCommand;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSnowEggCommand;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSuccubusTalk;
import com.watabou.input.ControllerHandler;
import com.watabou.input.GameAction;
import com.watabou.input.KeyBindings;
import com.watabou.input.KeyEvent;
import com.watabou.input.PointerEvent;
import com.watabou.input.ScrollEvent;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.ScrollArea;
import com.watabou.utils.GameMath;
import com.watabou.utils.Point;
import com.watabou.utils.PointF;
import com.watabou.utils.Signal;

public class CellSelector extends ScrollArea {

	public Listener listener = null;

	public boolean enabled;

	/** 2026-12-06 地牢对弈：最近一次短点按的世界坐标（Camera 坐标系），供棋盘热区判定。 */
	public static final com.watabou.utils.PointF lastTapWorld = new com.watabou.utils.PointF();

	private float dragThreshold;
	
	public CellSelector( DungeonTilemap map ) {
		super( map );
		camera = map.camera();
		
		dragThreshold = PixelScene.defaultZoom * DungeonTilemap.SIZE / 2;
		
		mouseZoom = camera.zoom;
		KeyEvent.addKeyListener( keyListener );
	}
	
	private float mouseZoom;
	
	@Override
	protected void onScroll( ScrollEvent event ) {
		float diff = event.amount/10f;
		
		//scale zoom difference so zooming is consistent
		diff /= ((camera.zoom+1)/camera.zoom)-1;
		diff = Math.min(1, diff);
		mouseZoom = GameMath.gate( PixelScene.minZoom, mouseZoom - diff, PixelScene.maxZoom );
		
		zoom( Math.round(mouseZoom) );
	}
	
	@Override
	protected void onClick( PointerEvent event ) {
		//木偶长按（玩家 2026-10-09）：长按弹窗后抬起的那一下不再当作点击，避免误触发移动/交互
		if (longPressFired) {
			longPressFired = false;
			longPressCell = -1;
			return;
		}
		longPressCell = -1; //未满时长的短点：取消长按，按正常点击处理

		if (dragging) {

			dragging = false;

		} else {

			PointF p = Camera.main.screenToCamera( (int) event.current.x, (int) event.current.y );
			//2026-12-06 地牢对弈：记录本次点击的世界坐标（同格内区分「刷新」与下方「锁定」热区）
			lastTapWorld.set( p.x, p.y );

			//自由选格模式（如火焰导弹选点）：不吸附英雄/怪物/物品，直接按点击位置取格
			boolean freeTiles = listener != null && listener.freeTileMode();

			//Prioritizes a sprite if it and a tile overlap, so long as that sprite isn't more than 4 pixels into another tile.
			//The extra check prevents large sprites from blocking the player from clicking adjacent tiles

			//hero first
				if (!freeTiles && Dungeon.hero.sprite != null && Dungeon.hero.sprite.overlapsPoint( p.x, p.y )){
					PointF c = DungeonTilemap.tileCenterToWorld(Dungeon.hero.pos);
					if (Math.abs(p.x - c.x) <= 12 && Math.abs(p.y - c.y) <= 12) {
						select(Dungeon.hero.pos, event.button);
						return;
					}
				}

			//then mobs
			if (!freeTiles)
			for (Char mob : Dungeon.level.mobs.toArray(new Mob[0])){
				if (mob.sprite != null && mob.sprite.overlapsPoint( p.x, p.y )){
					PointF c = DungeonTilemap.tileCenterToWorld(mob.pos);
					if (Math.abs(p.x - c.x) <= 12 && Math.abs(p.y - c.y) <= 12) {
						//木偶（BUG 213 勘误）：短点恢复走正常 select → Hero.handle → Attack（训练假人就该被打），
						//属性窗改由长按 1 秒弹出（updateLongPress）。原"吞掉短点"的版本导致无法点击攻击。
						select(mob.pos, event.button);
						return;
					}
				}
			}

			//then heaps
			if (!freeTiles)
			for (Heap heap : Dungeon.level.heaps.valueList()){
				if (heap.sprite != null && heap.sprite.overlapsPoint( p.x, p.y)){
					PointF c = DungeonTilemap.tileCenterToWorld(heap.pos);
					if (Math.abs(p.x - c.x) <= 12 && Math.abs(p.y - c.y) <= 12) {
						select(heap.pos, event.button);
						return;
					}
				}
			}
			
			select( ((DungeonTilemap)target).screenToTile(
				(int) event.current.x,
				(int) event.current.y,
					true ), event.button );
		}
	}

	private float zoom( float value ) {

		value = GameMath.gate( PixelScene.minZoom, value, PixelScene.maxZoom );
		SPDSettings.zoom((int) (value - PixelScene.defaultZoom));
		camera.zoom( value );

		//Resets char and item sprite positions with the new camera zoom
		//This is important as sprites are centered on a 16x16 tile, but may have any sprite size
		//This can lead to none-whole coordinate, which need to be aligned with the zoom
		for (Char c : Actor.chars()){
			if (c.sprite != null && !c.sprite.isMoving){
				c.sprite.point(c.sprite.worldToCamera(c.pos));
			}
		}
		for (Heap heap : Dungeon.level.heaps.valueList()){
			if (heap.sprite != null){
				heap.sprite.point(heap.sprite.worldToCamera(heap.pos));
			}
		}

		return value;
	}
	
	public void select( int cell, int button ) {
		//惊天大变（观察者防守）：点地图不驱动英雄。除了挡掉玩家操作，也避免走到下面的
		//GameScene.cancel()（那会把 AI 正在执行的 curAction / resting 清掉）。
		//唯一的口子是放怪选格：那时 SpectatorSpawn.targeting() 为 true，监听器在等这一下点击。
		//非该模式下 blocksPlayerInput() 恒 false，正常游玩零变化。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.blocksPlayerInput()
				&& !com.shatteredpixel.shatteredpixeldungeon.SpectatorSpawn.targeting()) {
			//玩家口径 2026-10-07：「查看」（放大镜）是只读的，也允许点地图弹详情。
			//走这条分支就绕开了下面的 Dungeon.hero.ready / GameScene.ready() / cancel()，
			//AI 正在跑的 curAction 与 resting 一个都不动。
			if (com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar.playerExamining()
					&& listener != null && cell != -1) {
				listener.onSelect( cell );
			} else {
				//观察者防守·驻守指令：点到"玩家自己放的怪"= 选中；选中后点地面 = 下令驻守。
				//「查看」优先（上面那一支），查看模式下不参与驻守指令。
				com.shatteredpixel.shatteredpixeldungeon.SpectatorGarrison.handleTap( cell );
			}
			return;
		}

		//宝可梦模式（2026-11-10）：点宠物=选中；选中后点地面=派遣，点野怪=指定目标，点英雄=跟随。
		//必须先于默认监听器，避免宠物被当成普通交互/攻击目标。
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active
				&& GameScene.isDefaultCellListener( listener )
				&& button != PointerEvent.RIGHT
				&& Dungeon.level != null && cell >= 0 && cell < Dungeon.level.length()){
			Char clicked = Actor.findChar( cell );

			if (clicked instanceof TamedMob && clicked.isAlive()){
				com.shatteredpixel.shatteredpixeldungeon.PokemonMode.selectPet( (TamedMob)clicked );
				GameScene.ready();
				return;
			}

			TamedMob selected = com.shatteredpixel.shatteredpixeldungeon.PokemonMode.selectedPet;
			if (selected != null && selected.isAlive()){
				if (clicked == Dungeon.hero){
					selected.followHero();
					com.shatteredpixel.shatteredpixeldungeon.PokemonMode.clearSelection();
					GameScene.ready();
					return;
				}
				if (clicked != null && clicked.alignment == Char.Alignment.ENEMY){
					selected.targetChar( clicked );
					com.shatteredpixel.shatteredpixeldungeon.PokemonMode.clearSelection();
					GameScene.ready();
					return;
				}
				if (Dungeon.level.passable[cell] && !Dungeon.level.solid[cell] && !Dungeon.level.avoid[cell]){
					selected.moveToCell( cell );
					com.shatteredpixel.shatteredpixeldungeon.PokemonMode.clearSelection();
					GameScene.ready();
					return;
				}
			}
		}

		//死亡洞窟·地牢对弈（2026-11-23 T19）：点己方棋子选中，再点红方空格移动；
		//水线/蓝方/占位会提示并消费点击，不落到英雄移动与背包交互。
		if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.restrictsHeroActions()
				&& com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar.chessExamining()) {
			if (!GameScene.interfaceBlockingHero() && cell >= 0 && cell < Dungeon.level.length()) {
				Char target = Actor.findChar(cell);
				if (target instanceof Mob && ((Mob) target).chessUnit != null) {
					GameScene.showChessOrMobInfo((Mob) target);
				} else {
					GameScene.examineCell(cell);
				}
				com.shatteredpixel.shatteredpixeldungeon.ui.Toolbar.cancelChessExamine();
			}
			return;
		}
		if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active()
				&& GameScene.isDefaultCellListener( listener )
				&& button != PointerEvent.RIGHT
				&& com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.onCellTap( cell )) {
			GameScene.ready();
			return;
		}

		if (enabled && Dungeon.hero.ready && !GameScene.interfaceBlockingHero()
				&& listener != null && cell != -1) {

			switch (button){
				default:
					listener.onSelect( cell );
					break;
				case PointerEvent.RIGHT:
					listener.onRightClick( cell );
					break;
			}
			GameScene.ready();
			
		} else {
			
			GameScene.cancel();
			
		}
	}
	
	private boolean pinching = false;
	private PointerEvent another;
	private float startZoom;
	private float startSpan;

	//==================== 木偶/鼠王/宠物长按弹窗（玩家 2026-10-09 / 2026-10-10 / 2026-10-16）====================
	//按下在木偶、鼠王随从或宠物（宠物史莱姆/宠物熊）sprite 上时启动 1 秒计时；按满弹窗并吞掉抬起那次点击。
	//短点 = 正常选格（木偶 heroShouldInteract=false → Hero.handle 走攻击，BUG 213 勘误）。
	//拖动镜头 / 双指缩放 / 提前抬起都会取消；右键查看不受影响。
	private static final float PUPPET_LONG_PRESS_TIME = 1.0f;
	private float longPressTimer = 0f;
	private int longPressCell = -1;        //长按目标格（目标所在格），-1=未启动
	private boolean longPressFired = false; //本次按压已弹过窗（吞抬起点击）

	/** 与 onClick 的怪物吸附同口径：判断屏幕点落在木偶/鼠王/宠物 sprite 上则返回其所在格，否则 -1。 */
	private int puppetCellAt( PointF p ){
		if (Dungeon.level == null) return -1;
		for (Char mob : Dungeon.level.mobs.toArray(new Mob[0])){
			boolean targetable = mob instanceof WoodenPuppet || mob instanceof RatKingAlly
					|| mob instanceof PetSlime || mob instanceof PetBear
					|| mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetGululu
					|| mob instanceof PetSnowEgg || mob instanceof PetBlackEgg
					|| mob instanceof TamedMob
					|| mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetPiranhaPlant
					|| mob instanceof Hilo
					|| mob instanceof com.shatteredpixel.shatteredpixeldungeon.ChessUnitMob
					|| charmableSuccubus( mob )
					|| (mob instanceof EventMuscleGuard && ((EventMuscleGuard) mob).canTalk());
			if (targetable && mob.sprite != null && mob.sprite.overlapsPoint( p.x, p.y )){
				PointF c = DungeonTilemap.tileCenterToWorld(mob.pos);
				if (Math.abs(p.x - c.x) <= 12 && Math.abs(p.y - c.y) <= 12) {
					return mob.pos;
				}
			}
		}
		return -1;
	}

	/** 2026-10-25 魅力：可长按谈判的魅魔/前女友（男角色 + 有魅力 + 非友方）。 */
	private static boolean charmableSuccubus( Char c ){
		return c instanceof Succubus && c.isAlive()
				&& c.alignment != Char.Alignment.ALLY
				&& CharmInteractions.canCharmMaleInteraction();
	}

	/** 机关师 T2：长按陷阱/门（1 格内、可见）时的目标格；无天赋或不在范围内返回 -1。 */
	private int engineerTrapCellAt( float x, float y ){
		if (Dungeon.level == null || Dungeon.hero == null) return -1;
		if (Dungeon.hero.heroClass != com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.ENGINEER) return -1;
		if (!(target instanceof DungeonTilemap)) return -1;

		int cell = ((DungeonTilemap)target).screenToTile( (int)x, (int)y, true );
		if (cell < 0 || cell >= Dungeon.level.length()) return -1;
		if (!Dungeon.level.heroFOV[cell]) return -1;
		if (Dungeon.level.distance( Dungeon.hero.pos, cell ) > 1) return -1;
		return EngineerTrapActions.isTrapTarget( Dungeon.hero, cell ) ? cell : -1;
	}

	/** 每帧推进长按计时；按满 1 秒弹窗（只触发一次）。 */
	private void updateLongPress(){
		if (longPressFired || longPressCell == -1) return;
		if (curEvent == null || pinching || dragging){
			longPressCell = -1;
			return;
		}
		longPressTimer += Game.elapsed;
		if (longPressTimer >= PUPPET_LONG_PRESS_TIME){
			longPressFired = true;
			//界面被窗口挡住或观察者防守接管输入时不弹（与 select() 的拦截口径一致）
			if (!GameScene.interfaceBlockingHero()
					&& !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.blocksPlayerInput()){
				//机关师 T2：长按陷阱拆除 / 长按门部署手雷
				if (EngineerTrapActions.onLongPress( Dungeon.hero, longPressCell )) {
					return;
				}
				Char c = Actor.findChar( longPressCell );
				if (c instanceof WoodenPuppet && c.isAlive()){
					((WoodenPuppet) c).interact( Dungeon.hero );
				} else if (c instanceof RatKingAlly && c.isAlive()){
					//鼠王随从：长按弹出行为面板（拾取物品/召唤援军开关、跟随/驻守）
					((RatKingAlly) c).openPanel();
				} else if ((c instanceof PetSlime || c instanceof PetBear || c instanceof PetBlackEgg
						|| c instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetGululu) && c.isAlive()){
					//宠物（宠物史莱姆/宠物熊/黑蛋）：长按弹出指挥窗（前往一个地点/原地驻守/跟随）
					GameScene.show( WndPetCommand.create( (DirectableAlly) c ) );
				} else if (c instanceof TamedMob && c.isAlive()){
					//宝可梦模式宠物：长按同样弹出指挥窗
					GameScene.show( WndPetCommand.create( (DirectableAlly) c ) );
				} else if (c instanceof com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechPet && c.isAlive()){
					//机甲驾驶员召唤的机器人宠物（2026-11-27）：长按弹出指挥窗
					//（前往一个地点/原地驻守/跟随），复用 DirectableAlly 指令底座
					GameScene.show( WndPetCommand.create( (DirectableAlly) c ) );
				} else if (c instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetPiranhaPlant && c.isAlive()){
					//宠物食人花/大嘴食人花：长按弹出指挥窗（前往一个地点/原地驻守/跟随）（2026-11-04）
					GameScene.show( WndPetCommand.create( (DirectableAlly) c ) );
				} else if (c instanceof PetSnowEgg && c.isAlive()){
					//宠物雪蛋：长按弹出「跟随/探图/驻守」
					GameScene.show( WndSnowEggCommand.create( (PetSnowEgg) c ) );
				} else if (c instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BraveKnight
						&& c.isAlive()
						&& ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BraveKnight) c).isMinion()){
					//随从骑士：长按弹出「跟随/驻守/潜行搜寻资源」（2026-11-04 恶魔与人类事件房）
					com.shatteredpixel.shatteredpixeldungeon.windows.WndKnightCommand.show(
							(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BraveKnight) c );
				} else if (c instanceof Hilo && c.isAlive()){
					//2026-10-25 魅力：长按希洛尔进入对话
					((Hilo) c).openTalk();
				} else if (c instanceof com.shatteredpixel.shatteredpixeldungeon.ChessUnitMob && c.isAlive()){
					//死亡洞窟·地牢对弈：长按己方棋子弹出出售/属性窗
					com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.onUnitLongPress(
							(com.shatteredpixel.shatteredpixeldungeon.ChessUnitMob) c);
				} else if (charmableSuccubus( c )){
					//2026-10-25 魅力：长按魅魔/前女友弹出「谈判」窗
					WndSuccubusTalk.show( (Succubus) c );
				} else if (c instanceof EventMuscleGuard && ((EventMuscleGuard) c).canTalk()){
					//2026-10-28 魅力：长按堵门的肌肉监狱守卫弹出「谈判」窗
					((EventMuscleGuard) c).openTalk();
				}
			}
		}
	}
	//====================================================================

	@Override
	protected void onPointerDown( PointerEvent event ) {
		//木偶长按：新按压（含多指时各自触发）重置并尝试启动计时；
		//若进入双指缩放，updateLongPress 会按 pinching 取消，这里无需特判
		longPressCell = puppetCellAt( camera.screenToCamera( (int) event.current.x, (int) event.current.y ) );
		if (longPressCell == -1) {
			longPressCell = engineerTrapCellAt( event.current.x, event.current.y );
		}
		longPressTimer = 0f;
		longPressFired = false;

		camera.edgeScroll.set(-1);
		if (event != curEvent && another == null) {
					
			if (curEvent.type == PointerEvent.Type.UP) {
				curEvent = event;
				onPointerDown( event );
				return;
			}
			
			pinching = true;
			
			another = event;
			startSpan = PointF.distance( curEvent.current, another.current );
			startZoom = camera.zoom;

			dragging = false;
		} else if (event != curEvent) {
			reset();
		}
	}
	
	@Override
	protected void onPointerUp( PointerEvent event ) {
		camera.edgeScroll.set(1);
		//木偶长按：本根手指已抬起，未弹窗的计时直接作废（弹过窗的由 onClick 吞点击并重置）
		if (!longPressFired) {
			longPressCell = -1;
		}
		if (pinching && (event == curEvent || event == another)) {
			
			pinching = false;
			
			zoom(Math.round( camera.zoom ));
			
			dragging = true;
			if (event == curEvent) {
				curEvent = another;
			}
			another = null;
			lastPos.set( curEvent.current );
		}
	}
	
	private boolean dragging = false;
	private PointF lastPos = new PointF();
	
	@Override
	protected void onDrag( PointerEvent event ) {

		if (pinching) {

			float curSpan = PointF.distance( curEvent.current, another.current );
			float zoom = (startZoom * curSpan / startSpan);
			camera.zoom( GameMath.gate(
				PixelScene.minZoom,
					zoom - (zoom % 0.1f),
				PixelScene.maxZoom ) );

		} else {
		
			if (!dragging && PointF.distance( event.current, event.start ) > dragThreshold) {

				dragging = true;
				longPressCell = -1; //木偶长按：拖动镜头即取消
				lastPos.set( event.current );
				
			} else if (dragging) {
				camera.shift( PointF.diff( lastPos, event.current ).invScale( camera.zoom ) );
				lastPos.set( event.current );
				//惊天大变（观察者防守）：玩家拖过地图就算接管镜头，别让英雄移动再拽回来。
				//非该模式下这行不执行，正常拖动照原样（camera.shift 自带 panIntensity=0）。
				if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) {
					com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.freeCamera( true );
				}
			}
		}
		
	}

	//used for movement
	private GameAction heldAction1 = SPDAction.NONE;
	private GameAction heldAction2 = SPDAction.NONE;
	//not used for movement, but helpful if the player holds 3 keys briefly
	private GameAction heldAction3 = SPDAction.NONE;

	private float heldDelay = 0f;
	private boolean delayingForRelease = false;

	private static float initialDelay(){
		switch (SPDSettings.movementHoldSensitivity()){
			case 0:
				return Float.POSITIVE_INFINITY;
			case 1:
				return 0.13f;
			case 2:
				return 0.09f;
			//note that delay starts ticking down on the frame it is processed
			// so in most cases the actual default wait is 50-58ms
			case 3: default:
				return 0.06f;
			case 4:
				return 0.03f;
		}
	}
	
	private Signal.Listener<KeyEvent> keyListener = new Signal.Listener<KeyEvent>() {
		@Override
		public boolean onSignal(KeyEvent event) {
			GameAction action = KeyBindings.getActionForKey( event );
			if (!event.pressed){

				if (action == SPDAction.ZOOM_IN){
					zoom( camera.zoom+1 );
					mouseZoom = camera.zoom;
					return true;

				} else if (action == SPDAction.ZOOM_OUT){
					zoom( camera.zoom-1 );
					mouseZoom = camera.zoom;
					return true;
				}
				
				if (heldAction1 != SPDAction.NONE && heldAction1 == action) {
					heldAction1 = SPDAction.NONE;
					if (heldAction2 != SPDAction.NONE){
						heldAction1 = heldAction2;
						heldAction2 = SPDAction.NONE;
						if (heldAction3 != SPDAction.NONE){
							heldAction2 = heldAction3;
							heldAction3 = SPDAction.NONE;
						}
					}
				} else if (heldAction2 != SPDAction.NONE && heldAction2 == action){
					heldAction2 = SPDAction.NONE;
					if (heldAction3 != SPDAction.NONE){
						heldAction2 = heldAction3;
						heldAction3 = SPDAction.NONE;
					}
				} else if (heldAction3 != SPDAction.NONE && heldAction3 == action){
					heldAction3 = SPDAction.NONE;
				}

				//move from the action immediately if it was being delayed
				// and another key wasn't recently released
				if (heldDelay > 0f && !delayingForRelease){
					heldDelay = 0f;
					moveFromActions(action, heldAction1, heldAction2);
				}

				if (heldAction1 == GameAction.NONE && heldAction2 == GameAction.NONE) {
					resetKeyHold();
					return true;
				} else {
					delayingForRelease = true;
					//in case more keys are being released
					//note that this delay can tick down while the hero is moving
					heldDelay = initialDelay();
				}

			} else if (!directionFromAction(action).isZero()) {

				Dungeon.hero.resting = false;
				lastCellMoved = -1;
				if (heldAction1 == SPDAction.NONE){
					heldAction1 = action;
					heldDelay = initialDelay();
					delayingForRelease = false;
				} else if (heldAction2 == SPDAction.NONE){
					heldAction2 = action;
				} else {
					heldAction3 = action;
				}

				return true;
			} else if (Dungeon.hero != null && Dungeon.hero.resting){
				Dungeon.hero.resting = false;
				return true;
			}
			
			return false;
		}
	};

	private GameAction leftStickAction = SPDAction.NONE;

	@Override
	public void update() {
		super.update();

		//木偶长按计时必须放在下面 leftStick 的提前 return 之前：
		//无键盘输入时那行会直接 return，计时将永远不推进
		updateLongPress();

		GameAction newLeftStick = actionFromStick(ControllerHandler.leftStickPosition.x,
				ControllerHandler.leftStickPosition.y);

		//skip logic here if there's no input, or if input is blocked
		if ((newLeftStick == leftStickAction
				&& leftStickAction == GameAction.NONE
					&& heldAction1 == SPDAction.NONE)
					|| GameScene.interfaceBlockingHero()
					//惊天大变（观察者防守）：键盘/手柄方向键也不许驱动英雄。
					//这一段会直接把 Dungeon.hero.ready 写掉，对 AI 是干扰，整段跳过。
					|| com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.blocksPlayerInput()){
			return;
		}

		if (newLeftStick != leftStickAction){
			if (leftStickAction == SPDAction.NONE){
				heldDelay = initialDelay();
				Dungeon.hero.resting = false;
			} else if (newLeftStick == SPDAction.NONE && heldDelay > 0f){
				heldDelay = 0f;
				moveFromActions(leftStickAction);
			}
			leftStickAction = newLeftStick;
		}

		if (heldDelay > 0){
			heldDelay -= Game.elapsed;
		}

		if ((heldAction1 != SPDAction.NONE || leftStickAction != SPDAction.NONE) && Dungeon.hero.ready){
			processKeyHold();
		} else if (Dungeon.hero.ready) {
			lastCellMoved = -1;
		}
	}

	//prevents repeated inputs when the hero isn't moving
	private int lastCellMoved = 0;

	private boolean moveFromActions(GameAction... actions){
		if (Dungeon.hero == null || !Dungeon.hero.ready){
			return false;
		}

		if (GameScene.cancelCellSelector()){
			return false;
		}

		Point direction = new Point();
		for (GameAction action : actions) {
			direction.offset(directionFromAction(action));
		}
		int cell = Dungeon.hero.pos;
		//clamp to adjacent values (-1 to +1)
		cell += GameMath.gate(-1, direction.x, +1);
		cell += GameMath.gate(-1, direction.y, +1) * Dungeon.level.width();

		if (cell != Dungeon.hero.pos && cell != lastCellMoved){
			lastCellMoved = cell;
			if (Dungeon.hero.handle( cell )) {
				Dungeon.hero.next();
				return true;
			}
			//handle 返回 false = 没有派发任何动作（点到不可选取单位/输入被模式挡住等）。
			//此时不能返回 true：processKeyHold 会据此把 hero.ready 置 false，
			//而 curAction 仍为 null、也没有 next()，引擎会永久停在英雄身上（ready=false/cur=null）。
			return false;

		} else {
			return false;
		}

	}

	private Point directionFromAction(GameAction action){
		if (action == SPDAction.N)  return new Point( 0, -1);
		if (action == SPDAction.NE) return new Point(+1, -1);
		if (action == SPDAction.E)  return new Point(+1,  0);
		if (action == SPDAction.SE) return new Point(+1, +1);
		if (action == SPDAction.S)  return new Point( 0, +1);
		if (action == SPDAction.SW) return new Point(-1, +1);;
		if (action == SPDAction.W)  return new Point(-1,  0);
		if (action == SPDAction.NW) return new Point(-1, -1);
		else                        return new Point();
	}

	//~80% deadzone
	private GameAction actionFromStick(float x, float y){
		if (x > 0.5f){
			if (y < -0.5f){
				return SPDAction.NE;
			} else if (y > 0.5f){
				return SPDAction.SE;
			} else if (x > 0.8f){
				return SPDAction.E;
			}
		} else if (x < -0.5f){
			if (y < -0.5f){
				return SPDAction.NW;
			} else if (y > 0.5f){
				return SPDAction.SW;
			} else if (x < -0.8f){
				return SPDAction.W;
			}
		} else if (y > 0.8f){
			return SPDAction.S;
		} else if (y < -0.8f){
			return SPDAction.N;
		}
		return SPDAction.NONE;
	}

	public void processKeyHold() {
		//prioritize moving by controller stick over moving via keys
		if (!directionFromAction(leftStickAction).isZero() && heldDelay < 0) {
			enabled = Dungeon.hero.ready = true;
			Dungeon.observe();
			if (moveFromActions(leftStickAction)) {
				Dungeon.hero.ready = false;
			}
		} else if (!(directionFromAction(heldAction1).offset(directionFromAction(heldAction2)).isZero())
				&& heldDelay <= 0){
			enabled = Dungeon.hero.ready = true;
			Dungeon.observe();
			if (moveFromActions(heldAction1, heldAction2)) {
				Dungeon.hero.ready = false;
			}
		}
	}
	
	public void resetKeyHold(){
		heldAction1 = heldAction2 = heldAction3 = SPDAction.NONE;
	}
	
	public void cancel() {
		
		if (listener != null) {
			listener.onSelect( null );
		}
		
		GameScene.ready();
	}

	@Override
	public void reset() {
		super.reset();
		another = null;
		//木偶长按状态一并作废（多指事件打断 / 场景切换）
		longPressCell = -1;
		longPressFired = false;
		if (pinching){
			pinching = false;

			zoom( Math.round( camera.zoom ) );
		}
	}

	public void enable(boolean value){
		if (enabled != value){
			enabled = value;
		}
	}
	
	@Override
	public void destroy() {
		super.destroy();
		KeyEvent.removeKeyListener( keyListener );
	}
	
	public static abstract class Listener {
		public abstract void onSelect( Integer cell );

		public void onRightClick( Integer cell ){} //do nothing by default

		public abstract String prompt();

		//自由选格模式：开启后点击不再吸附英雄/怪物/物品，直接选择点击的地图格（火焰导弹选点等）
		public boolean freeTileMode() { return false; }
	}
}
