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

package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Bones;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Regrowth;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StormCloud;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.JusticeDuelist;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.JusticeMage;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.JusticeNecromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.JusticePriest;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.JusticeSquadMob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.JusticeWarrior;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.StorySkeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.story.CutsceneDirector;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.TengusMask;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.HeavyBoomerang;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TenguDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.StoryChoiceWindow;
import com.shatteredpixel.shatteredpixeldungeon.ui.TargetHealthIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.BArray;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Tilemap;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.tweeners.AlphaTweener;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;
import com.watabou.utils.Random;
import com.watabou.utils.Rect;

import java.util.ArrayList;

public class PrisonBossLevel extends Level {
	
	{
		color1 = 0x6a723d;
		color2 = 0x88924c;
		
		//the player should be able to see all of Tengu's arena
		viewDistance = 12;
	}
	
	public enum State {
		START,
		FIGHT_START,
		FIGHT_PAUSE,
		FIGHT_ARENA,
		WON,
		//天狗剧情（A路线）：剧情演出中——开门后启动，演出完毕直接进入FIGHT_ARENA（剧情战复用竞技场阶段）
		STORY_CUTSCENE
	}
	
	private State state;
	private Tengu tengu;

	//天狗剧情（狂热信徒A路线）：剧情模式标记（选A时置位，随关卡持久化）
	public boolean zealotStory;
	//天狗剧情：正义小队BOSS战进行中（开战置位、胜利结算后复位语义，随关卡持久化）
	public boolean storyFight;
	//天狗剧情：选择窗本关已弹过（不持久化：读档/往返楼层后关卡重建会重置，实现"读档重弹"）
	private boolean storyChoiceShown;
	//天狗剧情：进入竞技场（二阶段）前的相机缩放（结束后恢复；旧档缺省=0 用默认缩放恢复）
	private float storyArenaEnterZoom = 0f;
	//天狗剧情：读档时检测到上次存档点落在演出中途（见 restoreFromBundle）→ 落地后补齐到"已开战"
	private boolean storyCutsceneInterrupted = false;

	@Override
	public void playLevelMusic() {
		if (state == State.START || state == State.STORY_CUTSCENE){
			//天狗剧情：剧情演出期间保持静音（不播BOSS战音乐）
			Music.INSTANCE.end();
		} else if (state == State.WON) {
			Music.INSTANCE.playTracks(PrisonLevel.PRISON_TRACK_LIST, PrisonLevel.PRISON_TRACK_CHANCES, false);
		} else {
			Music.INSTANCE.play(Assets.Music.PRISON_BOSS, true);
		}
	}

	public State state(){
		return state;
	}
	
	@Override
	public String tilesTex() {
		return Assets.Environment.TILES_PRISON;
	}
	
	@Override
	public String waterTex() {
		return Assets.Environment.WATER_PRISON;
	}
	
	private static final String STATE	        = "state";
	private static final String TENGU	        = "tengu";
	private static final String STORED_ITEMS    = "storeditems";
	private static final String TRIGGERED       = "triggered";
	private static final String ZEALOT_STORY    = "zealot_story";
	private static final String STORY_FIGHT     = "story_fight";
	private static final String ARENA_ENTER_ZOOM = "arena_enter_zoom";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle(bundle);
		bundle.put( STATE, state );
		bundle.put( TENGU, tengu );
		bundle.put( STORED_ITEMS, storedItems);
		bundle.put(TRIGGERED, triggered );
		bundle.put( ZEALOT_STORY, zealotStory );
		bundle.put( STORY_FIGHT, storyFight );
		bundle.put( ARENA_ENTER_ZOOM, storyArenaEnterZoom );
	}
	
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle(bundle);
		state = bundle.getEnum( STATE, State.class );
		
		//in some states tengu won't be in the world, in others he will be.
		if (state == State.START || state == State.FIGHT_PAUSE) {
			tengu = (Tengu)bundle.get( TENGU );
		} else {
			for (Mob mob : mobs){
				if (mob instanceof Tengu) {
					tengu = (Tengu) mob;
					break;
				}
			}
		}
		
		for (Bundlable item : bundle.getCollection(STORED_ITEMS)){
			storedItems.add( (Item)item );
		}
		
		triggered = bundle.getBooleanArray(TRIGGERED);

		//天狗剧情标记（旧档缺省 false，天然兼容）
		zealotStory = bundle.getBoolean(ZEALOT_STORY);
		storyFight = bundle.getBoolean(STORY_FIGHT);
		if (bundle.contains(ARENA_ENTER_ZOOM)) {
			storyArenaEnterZoom = bundle.getFloat(ARENA_ENTER_ZOOM);
		}

		//天狗剧情：演出期间的 onPause → Dungeon.saveAll() 会把 STORY_CUTSCENE 写进存档，
		//而该状态全项目没有任何推进/恢复分支（beginStoryCutscene 要求 START、progress/occupyCell
		//都没有它的 case、rescueIfStuckInTenguRoom 还主动 return 掉）→ 读档后玩家被封在密室
		//或竞技场里，无演出、无BOSS、无出路，存档直接报废。
		//这里先回退成 START 并打标，落地后由 onHeroLand 补齐到"已开战"（演出可重播，存档不能复活）。
		//注意：必须在上面按原状态完成 TENGU 查找之后再回退，否则会走到 get(TENGU) 分支。
		if (state == State.STORY_CUTSCENE){
			state = State.START;
			storyCutsceneInterrupted = true;
		}

	}

	/**
	 * 天狗剧情：场景就绪后由 GameScene 调用。
	 * 狂热信徒落地第10层且尚未开战/尚未选择时弹出剧情选择窗（模态二选一）。
	 * storyChoiceShown 不持久化：读档/往返楼层后重弹；选A后 zealotStory 持久化不再弹。
	 */
	public void onHeroLand() {
		if (state != State.START) return;
		if (Dungeon.hero == null || !Dungeon.hero.isAlive()) return;

		//【2026-10-26 修复（无尽模式天狗层钥匙丢失 → 大门打不开 / 存档死锁）】
		//骷髅钥匙的"多余钥匙弃置"曾在无尽循环重建楼层后把新生成的铁钥匙误删（详见 SkeletonKey）。
		//兜底：仍停在 START、大门仍未打开，但本层铁钥匙既不在钥匙栏、也不在地上 ⇒ 补发一把。
		//正常流程不会触发（地上有钥匙或钥匙栏有钥匙时不补），落地/读档各执行一次，幂等。
		if (map[pointToCell(tenguCellDoor)] == Terrain.LOCKED_DOOR
				&& com.shatteredpixel.shatteredpixeldungeon.journal.Notes.keyCount(new IronKey(Dungeon.depth)) <= 0){
			boolean keyOnMap = false;
			for (Heap h : heaps.valueList()){
				for (Item i : h.items){
					if (i instanceof IronKey && ((IronKey)i).depth == Dungeon.depth){
						keyOnMap = true;
						break;
					}
				}
				if (keyOnMap) break;
			}
			if (!keyOnMap){
				int p;
				do {
					p = randomPrisonCellPos();
				} while (solid[p]);
				drop(new IronKey(Dungeon.depth), p);
			}
		}

		if (Dungeon.hero.heroClass != HeroClass.ZEALOT) return;

		//剧情演出被中途存档打断（打标见 restoreFromBundle）：直接补齐到"已开战"
		if (storyCutsceneInterrupted){
			storyCutsceneInterrupted = false;
			Game.runOnRenderThread( () -> resumeStoryFight() );
			return;
		}

		if (zealotStory || storyChoiceShown) return;
		storyChoiceShown = true;
		GameScene.show(new StoryChoiceWindow(this));
	}

	/**
	 * 天狗剧情：演出被存档打断后的恢复（打标见 restoreFromBundle）。
	 * 跳过剩余演出，直接把场地与双方补齐到"已开战"——演出可以重播，存档不能复活。
	 * 必须在渲染线程执行（要碰 sprite/相机/音乐），由 onHeroLand 转交。
	 * 复用 buildStoryArena（幂等：存档点无论在密室还是在竞技场，都会重建一次场地并把双方归位）+
	 * 重新生成整队正义小队（buildStoryArena 内的 clearEntities 已把旧的小队成员一并清掉）。
	 */
	private void resumeStoryFight(){
		if (tengu == null){
			//理论不可达（TENGU 随关卡保存）；真出现就退回原版 START，至少不锁死
			state = State.START;
			return;
		}

		buildStoryArena();

		ArrayList<Integer> used = new ArrayList<>();
		int midY = (arena.top + arena.bottom) / 2;
		int[] spawnCells = new int[4];
		spawnCells[0] = nearestStandableInArena( new Point(arena.left, midY + 3), used );
		spawnCells[1] = nearestStandableInArena( new Point(arena.left, midY + 4), used );
		spawnCells[2] = nearestStandableInArena( new Point(arena.right - 1, midY + 4), used );
		spawnCells[3] = nearestStandableInArena( new Point(arena.right - 1, midY + 3), used );
		spawnStoryMob( new JusticeWarrior(), spawnCells[0] );
		spawnStoryMob( new JusticeNecromancer(), spawnCells[1] );
		spawnStoryMob( new JusticePriest(), spawnCells[2] );
		spawnStoryMob( Random.Int(2) == 0 ? new JusticeDuelist() : new JusticeMage(), spawnCells[3] );

		//开战：解冻双方 + 剧情战旗标 + 状态切换（对齐 directStoryCutscene 第9步）
		tengu.state = tengu.HUNTING;
		for (Mob m : mobs.toArray(new Mob[0])){
			if (m instanceof JusticeSquadMob && m.isAlive()){
				m.state = m.HUNTING;
			}
		}
		storyFight = true;
		state = State.FIGHT_ARENA;
		Music.INSTANCE.play( Assets.Music.PRISON_BOSS, true );
	}

	/**
	 * 天狗剧情：正义小队成员死亡通知（JusticeSquadMob.die 调用）。
	 * 小队全灭时执行双结局结算（storyVictory）：
	 * - 天狗存活：对白"谢谢你，后会有期" + 烟雾退场，结算时亲手交付天狗面具（背包满落地）
	 * - 天狗已死：结算时地面保底掉落1个天狗面具（防专精流程卡死）
	 * 随后复用原版 WON 结算：开门、玩家传送密室、返还封存物品（排除炸弹/发生器）、音乐淡出。
	 * 面具在玩家传送至密室后发放，落地于 tenguCell 安全区内，不会被 clearEntities 封存。
	 */
	public void onSquadMemberDied(Mob m) {
		if (state != State.FIGHT_ARENA || !storyFight) return;

		//小队全灭检查（调用方已被 super.die 从 mobs 移除，仅查残余存活成员）
		for (Mob mob : mobs){
			if (mob instanceof JusticeSquadMob && mob.isAlive()) return;
		}

		storyFight = false;

		//残余骷髅直接清除（原版移除模式；clearEntities 稍后兜底）
		for (Mob mob : mobs.toArray(new Mob[0])){
			if (mob instanceof StorySkeleton){
				Actor.remove(mob);
				mobs.remove(mob);
				mob.clearTime();
				if (mob.sprite != null) mob.sprite.killAndErase();
			}
		}

		//天狗存活结局：对白 + 烟雾退场（先存标记——die 后 isAlive() 翻转）
		//注意：读档时若天狗已不在 mobs 中（既非 START/FIGHT_PAUSE 的存档），tengu 可能为 null，
		//此处必须判空，否则 WON 结算必崩
		final boolean tenguAlive = tengu != null && tengu.isAlive();
		if (tenguAlive){
			CutsceneDirector.floatText( tengu.pos, "谢谢你，后会有期", CutsceneDirector.COLOR_TENGU );
			CellEmitter.get( tengu.pos ).burst( Speck.factory( Speck.WOOL ), 6 );
			Sample.INSTANCE.play( Assets.Sounds.PUFF );
			tengu.die( Dungeon.hero ); //storyAlly 分支：仅退场，面具由下方结算发放
		}

		//==== WON 结算（复用原版 FIGHT_ARENA 结算模式）====
		unseal();

		Dungeon.hero.interrupt();
		Dungeon.hero.pos = tenguCell.left+4 + (tenguCell.top+2)*width();
		Dungeon.hero.sprite.interruptMotion();
		Dungeon.hero.sprite.place(Dungeon.hero.pos);
		Camera.main.snapTo(Dungeon.hero.sprite.center());

		//剧情战斗结束：恢复进入竞技场前的相机缩放（旧档无记录时回到玩家默认缩放）
		float restoreZoom = storyArenaEnterZoom > 0
				? storyArenaEnterZoom
				: com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene.defaultZoom
					+ com.shatteredpixel.shatteredpixeldungeon.SPDSettings.zoom();
		applyZoomWithRelayout( restoreZoom );

		//天狗面具（两种结局都保证获得）：存活=亲手交付（背包满落地）；已死=保底地面掉落
		TengusMask mask = new TengusMask();
		if (tenguAlive){
			if (!mask.collect()){
				drop(mask, Dungeon.hero.pos).sprite.drop();
				GLog.w("背包已满，天狗面具掉在了地上。");
			} else {
				GLog.p("天狗将他的面具交给了你。");
			}
		} else {
			drop(mask, Dungeon.hero.pos).sprite.drop();
			GLog.w("天狗的面具掉在了地上。");
		}

		//remove all mobs, but preserve allies
		ArrayList<Mob> allies = new ArrayList<>();
		for(Mob ally : mobs.toArray(new Mob[0])){
			if (ally.alignment == Char.Alignment.ALLY && !ally.properties().contains(Char.Property.IMMOVABLE)){
				allies.add(ally);
				mobs.remove(ally);
			}
		}

		setMapEnd();

		for (Mob ally : allies){
			do{
				ally.pos = randomTenguCellPos();
			} while (findMob(ally.pos) != null || ally.pos == Dungeon.hero.pos);
			if (ally.sprite != null) ally.sprite.place(ally.pos);
			mobs.add(ally);
		}

		clearEntities(tenguCell);
		cleanMapState();

		for (Item item : storedItems) {
			if (!(item instanceof Tengu.BombAbility.BombItem)
				&& !(item instanceof Tengu.ShockerAbility.ShockerItem)) {
				drop(item, randomTenguCellPos());
			}
		}

		GameScene.flash(0x80FFFFFF);
		Sample.INSTANCE.play(Assets.Sounds.BLAST);

		state = State.WON;
		Game.runOnRenderThread(new Callback() {
			@Override
			public void call() {
				Music.INSTANCE.fadeOut(5f, new Callback() {
					@Override
					public void call() {
						Music.INSTANCE.end();
					}
				});
			}
		});
	}

	//******************************** 天狗剧情（A路线） ********************************

	/**
	 * 天狗剧情：开门进入密室后启动剧情演出（替代原版FIGHT_START敌对化）。
	 * 密室布置复用原版 progress() START 阶段（锁门/移走门口堆/盟友跟随），随后天狗友军化加入密室，
	 * 全程由 CutsceneDirector 时间轴驱动：治疗药水 → 对白 → 天狗走位 → 警报陷阱 → 传送竞技场建场
	 * → 小队依次出场 → 对白 → 开战。演出为纯实时（锁输入、无回合流逝、无存档点），退出即回下楼存档重放。
	 */
	public void beginStoryCutscene(){
		if (state != State.START || !zealotStory) return;

		//==== 密室准备（复用原版 progress() START 的布置逻辑）====
		int tenguPos = pointToCell(tenguCellCenter);

		//if something is occupying Tengu's space, try to put him in an adjacent cell
		if (Actor.findChar(tenguPos) != null){
			ArrayList<Integer> candidates = new ArrayList<>();
			for (int i : PathFinder.NEIGHBOURS8){
				if (Actor.findChar(tenguPos + i) == null){
					candidates.add(tenguPos + i);
				}
			}
			if (!candidates.isEmpty()){
				tenguPos = Random.element(candidates);
			}
		}

		seal();
		Statistics.qualifiedForBossChallengeBadge = true;
		set(pointToCell(tenguCellDoor), Terrain.LOCKED_DOOR);
		GameScene.updateMap(pointToCell(tenguCellDoor));

		//移走密室门口堆放的物品（防堵门）
		int tenguDoorPos = pointToCell(tenguCellDoor);
		Heap h = heaps.get(tenguDoorPos);
		if (h != null){
			for (Item i : h.items){
				drop(i, tenguDoorPos + width()).sprite.drop(tenguDoorPos);
			}
			h.destroy();
		}

		//随行盟友跟随玩家（原版逻辑；此时天狗尚未友军化，不会被收起）
		Mob.holdAllies(this, tenguDoorPos);
		Mob.restoreAllies(this, Dungeon.hero.pos, tenguDoorPos);

		//==== 天狗友军化并加入密室（不播音乐、不敌对、不上BOSS血条）====
		tengu.storyAlly = true;
		tengu.alignment = Char.Alignment.ALLY;
		//演出期间冻结（PASSIVE 只消耗回合不行动），防止对白阶段攻击出场的小队；开战时统一转 HUNTING
		tengu.state = tengu.PASSIVE;
		tengu.pos = tenguPos;
		GameScene.add( tengu, 1 );

		CellEmitter.get( tengu.pos ).burst( Speck.factory( Speck.WOOL ), 6 );
		Sample.INSTANCE.play( Assets.Sounds.PUFF );

		state = State.STORY_CUTSCENE;

		//==== 演出时间轴（必须在渲染线程构造/显示 Window ====
		//本方法由 occupyCell 在"SHPD Actor Thread"调用，而 Window 构造会修改
		//noosa 全局静态结构（Camera.allCameras/KeyEvent.listeners），渲染线程正同时遍历它们，
		//跨线程操作会导致渲染线程异常冻结（游戏画面卡死）。故整体转交渲染线程执行。
		final int cutsceneTenguPos = tenguPos;
		Game.runOnRenderThread( () -> directStoryCutscene( cutsceneTenguPos ) );
	}

	/** 按给定方向取下一格；越界或跨行（左右贴边环绕到邻行）时返回 -1。 */
	private int stepCell( int from, int dx, int dy ){
		Point p = cellToPoint( from );
		int nx = p.x + dx;
		int ny = p.y + dy;
		if (nx < 0 || ny < 0 || nx >= width() || ny >= height()) return -1;
		return ny * width() + nx;
	}

	/**
	 * 天狗剧情：编排并启动剧情演出时间轴（时序详见 ALIGNMENT 3.3）。
	 * 演出期间锁输入（透明模态窗），所有游戏状态变更在步骤回调中实时执行。
	 */
	private void directStoryCutscene( final int tenguStartPos ){
		final CutsceneDirector director = new CutsceneDirector();
		final Tengu storyTengu = tengu;

		//1. 天狗向玩家投掷治疗药水（弹道0.5s，落地回满血+清狂暴爆发）
		director.addStep( 1.2f, () -> CutsceneDirector.throwHealPotion( storyTengu, Dungeon.hero,
				CutsceneDirector::storyHeal ), null );

		//2. 密室对白
		director.addStep( 2.2f, () -> CutsceneDirector.floatText( storyTengu.pos, "谢谢你救了我", CutsceneDirector.COLOR_TENGU ), null );
		director.addStep( 2.2f, () -> CutsceneDirector.floatText( Dungeon.hero.pos, "我知道。。你是被冤枉的", CutsceneDirector.COLOR_HERO ), null );
		director.addStep( 2.2f, () -> CutsceneDirector.floatText( storyTengu.pos, "这里不适合叙旧，我们得赶紧出去", CutsceneDirector.COLOR_TENGU ), null );

		//3. 天狗朝玩家方向走3格（每格0.3s，遇阻挡提前停；演出中无回合流逝，预检即有效）
		int stepX, stepY;
		{
			int heroX = Dungeon.hero.pos % width();
			int heroY = Dungeon.hero.pos / width();
			int tenguX = tenguStartPos % width();
			int tenguY = tenguStartPos / width();
			if (Math.abs(heroY - tenguY) >= Math.abs(heroX - tenguX)){
				stepX = 0;
				stepY = (int) Math.signum(heroY - tenguY);
			} else {
				stepX = (int) Math.signum(heroX - tenguX);
				stepY = 0;
			}
		}
		final int fStepX = stepX, fStepY = stepY;
		int walkable = 0;
		int cur = tenguStartPos;
		for (int i = 0; i < 3; i++){
			int next = stepCell(cur, stepX, stepY);
			if (next < 0 || solid[next] || Actor.findChar(next) != null) break;
			walkable++;
			cur = next;
		}
		for (int i = 0; i < walkable; i++){
			director.addStep( 0.3f, () -> {
				int next = stepCell(storyTengu.pos, fStepX, fStepY);
				if (next >= 0 && !solid[next] && Actor.findChar(next) == null){
					CutsceneDirector.walkStep( storyTengu, next );
				}
			}, null );
		}

		//4. 脚下警报陷阱触发（纯演出视觉+音效，屏蔽真实警觉效果）
		director.addStep( 0.8f, () -> CutsceneDirector.alarmFx( storyTengu.pos ), null );

		//5. 天狗：完了
		director.addStep( 1.8f, () -> CutsceneDirector.floatText( storyTengu.pos, "完了", CutsceneDirector.COLOR_TENGU ), null );

		//6. 双方传送竞技场中心并建场（此时定位4个出生格）
		final int[] spawnCells = new int[4];
		director.addStep( 0.8f, () -> {
			buildStoryArena();
			ArrayList<Integer> used = new ArrayList<>();
			int midY = (arena.top + arena.bottom) / 2;
			//左墙中点向下第3格→战士；左墙中点向下第4格→亡灵术士
			spawnCells[0] = nearestStandableInArena( new Point(arena.left, midY + 3), used );
			spawnCells[1] = nearestStandableInArena( new Point(arena.left, midY + 4), used );
			//右墙中点向下第4格→牧师；右墙中点向下第3格→决斗家或法师（左右镜像）
			spawnCells[2] = nearestStandableInArena( new Point(arena.right - 1, midY + 4), used );
			spawnCells[3] = nearestStandableInArena( new Point(arena.right - 1, midY + 3), used );
		}, null );

		//7. 小队依次出场（每处：先烟雾，0.5s后单位出现）
		for (int i = 0; i < 4; i++){
			final int idx = i;
			director.addStep( 0.5f,
					() -> CutsceneDirector.smokeAt( spawnCells[idx] ),
					() -> {
						JusticeSquadMob m;
						switch (idx){
							case 0: default: m = new JusticeWarrior(); break;
							case 1: m = new JusticeNecromancer(); break;
							case 2: m = new JusticePriest(); break;
							case 3: m = Random.Int(2) == 0 ? new JusticeDuelist() : new JusticeMage(); break;
						}
						spawnStoryMob( m, spawnCells[idx] );
					} );
		}

		//8. 小队对白（头顶浮动文字）
		director.addStep( 2.0f, () -> CutsceneDirector.floatText( spawnCells[0], "终于抓到你们了", CutsceneDirector.COLOR_SQUAD ), null );
		director.addStep( 2.0f, () -> CutsceneDirector.floatText( spawnCells[1], "我将要把你们碾碎", CutsceneDirector.COLOR_SQUAD ), null );
		director.addStep( 2.0f, () -> {
			//众人（除战士）：。。。
			CutsceneDirector.floatText( spawnCells[1], "。。。", CutsceneDirector.COLOR_SQUAD );
			CutsceneDirector.floatText( spawnCells[2], "。。。", CutsceneDirector.COLOR_SQUAD );
			CutsceneDirector.floatText( spawnCells[3], "。。。", CutsceneDirector.COLOR_SQUAD );
		}, null );
		director.addStep( 2.0f, () -> CutsceneDirector.floatText( spawnCells[0], "区。。", CutsceneDirector.COLOR_SQUAD ), null );

		//9. 开战：解冻双方（PASSIVE→HUNTING）+ 音乐起 + 剧情战旗标 + 状态切换
		//（小队合计血条由 SquadHealthBar 存在性驱动自动显示）
		director.addStep( 0.4f, () -> {
			if (storyTengu.isAlive() && storyTengu.state == storyTengu.PASSIVE){
				storyTengu.state = storyTengu.HUNTING;
			}
			for (Mob mob : mobs.toArray(new Mob[0])){
				if (mob instanceof JusticeSquadMob && mob.isAlive() && mob.state == mob.PASSIVE){
					mob.state = mob.HUNTING;
					com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.squad(mob);
				}
			}
			storyFight = true;
			state = State.FIGHT_ARENA;
			Music.INSTANCE.play( Assets.Music.PRISON_BOSS, true );
		}, null );

		director.start();
		GameScene.show( director );
		//兜底驱动：时间轴挂到场景特效层，不依赖 Window.update 被调用
		GameScene.effect( new CutsceneDirector.TimelineDriver( director ) );
	}

	/**
	 * 天狗剧情：传送双方至竞技场中心并重建战斗场地（演出中段调用）。
	 * 复用原版 FIGHT_PAUSE→FIGHT_ARENA 的建场模式：随行盟友暂存 → 全图清场存物
	 * → 竞技场重建 → 玩家居中/天狗右邻 → 盟友放回 → 白闪+爆炸音效+相机跟随。
	 */
	private void buildStoryArena(){
		//暂存玩家的随行盟友（天狗除外，稍后放回竞技场）
		ArrayList<Mob> allies = new ArrayList<>();
		for (Mob m : mobs.toArray(new Mob[0])){
			if (m != tengu && m.alignment == Char.Alignment.ALLY
					&& !m.properties().contains(Char.Property.IMMOVABLE)){
				allies.add(m);
				mobs.remove(m);
			}
		}

		//全图清场存物（天狗由 clearEntities 内部保留；物品在 storyVictory 时返还）
		clearEntities( null );

		setMapArena();
		cleanMapState();

		//双方传送竞技场中心（玩家居中，天狗右侧相邻）
		int center = (arena.left + arena.width()/2) + width() * ((arena.top + arena.height())/2);
		Dungeon.hero.pos = center;
		Dungeon.hero.sprite.interruptMotion();
		Dungeon.hero.sprite.place( center );

		tengu.pos = center + 1;
		tengu.sprite.place( tengu.pos );

		//随行盟友放回竞技场随机空位
		ArrayList<Integer> used = new ArrayList<>();
		used.add( center );
		used.add( center + 1 );
		for (Mob m : allies){
			int cell = nearestStandableInArena(
					new Point( Random.IntRange(arena.left + 1, arena.right - 2),
							Random.IntRange(arena.top + 1, arena.bottom - 2) ), used );
			//绝不能 break：盟友此时已从 mobs 摘除，break 会让剩下的盟友再不放回，
			//变成"在 Actor 里但不在 level.mobs"的孤儿（存档即丢、回合不推进）。
			//竞技场无空格属极端情况，退回玩家脚下也比丢宠物强。
			if (cell == -1) cell = Dungeon.hero.pos;
			m.pos = cell;
			if (m.sprite != null) m.sprite.place( cell );
			mobs.add( m );
		}

		//传送后必须重新计算视野：cleanMapState() 里的 Dungeon.observe() 是以传送前
		//（天狗密室）的 hero.pos 跑的，传送后不刷新则竞技场一带 heroFOV/visited 均为
		//false，FogOfWar 会以纯黑(INVISIBLE)覆盖全屏（迷雾层绘制在精灵层之上），
		//表现为"镜头没挪到传送后位置"的全黑画面。与 onSquadMemberDied 收尾路径
		//（先传送后 cleanMapState）保持同一顺序语义。
		Dungeon.observe();

		//剧情战斗视角：记忆进入前的缩放，并把相机缩小到能容纳整个竞技场（左右各留2格边距），
		//确保玩家能看见两侧陆续出场的4名正义小队成员（默认缩放下竖屏/窄屏看不到擂台全貌）
		if (storyArenaEnterZoom <= 0) {
			storyArenaEnterZoom = Camera.main.zoom;
		}
		float fitZoom = Math.min( arenaFitZoom(), storyArenaEnterZoom );
		applyZoomWithRelayout( fitZoom );

		TargetHealthIndicator.instance.target( null );
		Camera.main.snapTo( Dungeon.hero.sprite.center() );
		GameScene.flash( 0x80FFFFFF );
		Sample.INSTANCE.play( Assets.Sounds.BLAST );
	}

	/** 竞技场整体（含左右各2格边距）可见所需的最大整数缩放（至少1，不超过当前缩放）。 */
	private float arenaFitZoom(){
		float needW = (arena.width() + 4) * com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap.SIZE;
		float needH = (arena.height() + 4) * com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap.SIZE;
		float fit = Math.min( Game.width / needW, Game.height / needH );
		return (float) Math.max( 1, Math.floor( fit ) );
	}

	/**
	 * 统一设置世界相机缩放，并按新缩放重排全部单位/堆叠精灵（与 CellSelector.zoom 同款重排，
	 * 否则缩放下精灵坐标不齐，表现为单位凭空消失或错位）。
	 */
	private void applyZoomWithRelayout( float zoom ){
		float target = Math.max( 1, zoom );
		if (Camera.main.zoom == target) return;
		Camera.main.zoom( target );
		for (Char c : Actor.chars()){
			if (c.sprite != null && !c.sprite.isMoving){
				c.sprite.point( c.sprite.worldToCamera( c.pos ) );
			}
		}
		for (Heap heap : Dungeon.level.heaps.valueList()){
			if (heap.sprite != null){
				heap.sprite.point( heap.sprite.worldToCamera( heap.pos ) );
			}
		}
	}

	/** 天狗剧情：小队单位出场（烟雾散开后）：定位、冻结待命并加入场景（开战时统一转 HUNTING）。 */
	private void spawnStoryMob( JusticeSquadMob m, int cell ){
		if (cell == -1) return;
		m.pos = cell;
		m.state = m.PASSIVE;
		GameScene.add( m, 1 );
	}

	/**
	 * 天狗剧情：在竞技场区域内找距目标点最近的可站立空格（出生点目标多落在椭圆边缘墙内，
	 * 需要向内解析；used 为已占用格，避免多点解析到同一格）。
	 * 词条挑战·天狗分身：也用此方法解析四角落点（public 供 Tengu 调用）。
	 */
	public int nearestStandableInArena( Point target, ArrayList<Integer> used ){
		int best = -1;
		int bestD = Integer.MAX_VALUE;
		for (int i = 0; i < length(); i++){
			if (passable[i] && Actor.findChar(i) == null && arena.inside( cellToPoint(i) )
					&& !used.contains(i)){
				Point p = cellToPoint(i);
				int d = (p.x - target.x) * (p.x - target.x) + (p.y - target.y) * (p.y - target.y);
				if (d < bestD){
					bestD = d;
					best = i;
				}
			}
		}
		if (best != -1){
			used.add( best );
		}
		return best;
	}

	/**
	 * 词条挑战·天狗分身：竞技场四角内缩 1 格的目标点（顺时针：左上→右上→右下→左下）。
	 * 椭圆开凿后角点可能落在墙上，需经 nearestStandableInArena 解析到最近可站立空格。
	 */
	public Point[] affixCornerTargets(){
		return new Point[]{
				new Point( arena.left + 1,  arena.top + 1 ),
				new Point( arena.right - 2, arena.top + 1 ),
				new Point( arena.right - 2, arena.bottom - 2 ),
				new Point( arena.left + 1,  arena.bottom - 2 )
		};
	}
	
	@Override
	protected boolean build() {
		setSize(32, 32);
		
		state = State.START;
		setMapStart();
		
		return true;
	}
	
	private static final int ENTRANCE_POS = 10 + 4*32;
	private static final Rect entranceRoom = new Rect(8, 2, 13, 8);
	private static final Rect startHallway = new Rect(9, 7, 12, 24);
	private static final Rect[] startCells = new Rect[]{ new Rect(5, 9, 10, 16), new Rect(11, 9, 16, 16),
	                                         new Rect(5, 15, 10, 22), new Rect(11, 15, 16, 22)};
	private static final Rect tenguCell = new Rect(6, 23, 15, 32);
	private static final Point tenguCellCenter = new Point(10, 27);
	private static final Point tenguCellDoor = new Point(10, 23);
	private static final Point[] startTorches = new Point[]{ new Point(10, 2),
	                                       new Point(7, 9), new Point(13, 9),
	                                       new Point(7, 15), new Point(13, 15),
	                                       new Point(8, 23), new Point(12, 23)};
	
	private void setMapStart(){
		transitions.add(new LevelTransition(this, ENTRANCE_POS, LevelTransition.Type.REGULAR_ENTRANCE));
		
		Painter.fill(this, 0, 0, 32, 32, Terrain.WALL);
		
		//Start
		Painter.fill(this, entranceRoom, Terrain.WALL);
		Painter.fill(this, entranceRoom, 1, Terrain.EMPTY);
		Painter.set(this, ENTRANCE_POS, Terrain.ENTRANCE);
		
		Painter.fill(this, startHallway, Terrain.WALL);
		Painter.fill(this, startHallway, 1, Terrain.EMPTY);
		
		Painter.set(this, startHallway.left+1, startHallway.top, Terrain.DOOR);
		
		for (Rect r : startCells){
			Painter.fill(this, r, Terrain.WALL);
			Painter.fill(this, r, 1, Terrain.EMPTY);
		}
		
		Painter.set(this, startHallway.left, startHallway.top+5, Terrain.DOOR);
		Painter.set(this, startHallway.right-1, startHallway.top+5, Terrain.DOOR);
		Painter.set(this, startHallway.left, startHallway.top+11, Terrain.DOOR);
		Painter.set(this, startHallway.right-1, startHallway.top+11, Terrain.DOOR);
		
		Painter.fill(this, tenguCell, Terrain.WALL);
		Painter.fill(this, tenguCell, 1, Terrain.EMPTY);
		
		Painter.set(this, tenguCell.left+4, tenguCell.top, Terrain.LOCKED_DOOR);
		
		for (Point p : startTorches){
			Painter.set(this, p, Terrain.WALL_DECO);
		}

		addCagesToCells();

		//we set up the exit for consistently with other levels, even though it's in the walls
		LevelTransition exit = new LevelTransition(this, pointToCell(levelExit), LevelTransition.Type.REGULAR_EXIT);
		exit.right+=2;
		exit.bottom+=3;
		transitions.add(exit);
	}

	//area where items/chars are preserved when moving to the arena
	private static final Rect pauseSafeArea = new Rect(9, 2, 12, 12);

	private void setMapPause(){
		setMapStart();
		transitions.clear();

		Painter.set(this, tenguCell.left+4, tenguCell.top, Terrain.DOOR);

		Painter.fill(this, startCells[1].left, startCells[1].top+3, 1, 7, Terrain.EMPTY);
		Painter.fill(this, startCells[1].left+2, startCells[1].top+2, 3, 10, Terrain.EMPTY);

		Painter.fill(this, entranceRoom, Terrain.WALL);
		Painter.set(this, startHallway.left+1, startHallway.top, Terrain.EMPTY);
		Painter.set(this, startHallway.left+1, startHallway.top+1, Terrain.DOOR);

		addCagesToCells();

	}
	
	private static final Rect arena = new Rect(3, 1, 18, 16);
	
	private void setMapArena(){
		transitions.clear();

		Painter.fill(this, 0, 0, 32, 32, Terrain.WALL);
		
		Painter.fill(this, arena, Terrain.WALL);
		Painter.fillEllipse(this, arena, 1, Terrain.EMPTY);
	
	}
	
	private static int W = Terrain.WALL;
	private static int D = Terrain.WALL_DECO;
	private static int e = Terrain.EMPTY;
	private static int E = Terrain.EXIT;
	private static int C = Terrain.CHASM;
	
	private static final Point endStart = new Point( startHallway.left+2, startHallway.top+2);
	private static final Point levelExit = new Point( endStart.x+11, endStart.y+6);
	private static final int[] endMap = new int[]{
			W, W, D, W, W, W, W, W, W, W, W, W, W, W,
			W, e, e, e, W, W, W, W, W, W, W, W, W, W,
			W, e, e, e, e, e, e, e, e, W, W, W, W, W,
			e, e, e, e, e, e, e, e, e, e, e, e, W, W,
			e, e, e, e, e, e, e, e, e, e, e, e, e, W,
			e, e, e, C, C, C, C, C, C, C, C, e, e, W,
			e, W, C, C, C, C, C, C, C, C, C, E, E, W,
			e, e, e, C, C, C, C, C, C, C, C, E, E, W,
			e, e, e, e, e, C, C, C, C, C, C, E, E, W,
			e, e, e, e, e, e, e, W, W, W, C, C, C, W,
			W, e, e, e, e, e, W, W, W, W, C, C, C, W,
			W, e, e, e, e, W, W, W, W, W, W, C, C, W,
			W, W, W, W, W, W, W, W, W, W, W, C, C, W,
			W, W, W, W, W, W, W, W, W, W, W, C, C, W,
			W, D, W, W, W, W, W, W, W, W, W, C, C, W,
			e, e, e, W, W, W, W, W, W, W, W, C, C, W,
			e, e, e, W, W, W, W, W, W, W, W, C, C, W,
			e, e, e, W, W, W, W, W, W, W, W, C, C, W,
			e, e, e, W, W, W, W, W, W, W, W, C, C, W,
			e, e, e, W, W, W, W, W, W, W, W, C, C, W,
			e, e, e, W, W, W, W, W, W, W, W, C, C, W,
			e, e, e, W, W, W, W, W, W, W, W, C, C, W,
			W, W, W, W, W, W, W, W, W, W, W, C, C, W
	};
	
	private void setMapEnd(){
		
		Painter.fill(this, 0, 0, 32, 32, Terrain.WALL);
		
		setMapStart();
		
		for (Heap h : heaps.valueList()){
			if (h.peek() instanceof IronKey){
				h.destroy();
			}
		}
		
		CustomTilemap vis = new ExitVisual();
		vis.pos(11, 10);
		customTiles.add(vis);
		GameScene.add(vis, false);
		
		vis = new ExitVisualWalls();
		vis.pos(11, 10);
		customWalls.add(vis);
		GameScene.add(vis, true);
		
		Painter.set(this, tenguCell.left+4, tenguCell.top, Terrain.DOOR);
		
		int cell = pointToCell(endStart);
		int i = 0;
		while (cell < length()){
			System.arraycopy(endMap, i, map, cell, 14);
			i += 14;
			cell += width();
		}

		addCagesToCells();
	}
	
	//keep track of removed items as the level is changed. Dump them back into the level at the end.
	private ArrayList<Item> storedItems = new ArrayList<>();
	
	private void clearEntities(Rect safeArea){
		for (Heap heap : heaps.valueList()){
			if (safeArea == null || !safeArea.inside(cellToPoint(heap.pos))){
				for (Item item : heap.items){
					if (!(item instanceof Bomb) || ((Bomb)item).fuse == null){
						storedItems.add(item);
					}
				}
				heap.destroy();
			}
		}
		
		for (HeavyBoomerang.CircleBack b : Dungeon.hero.buffs(HeavyBoomerang.CircleBack.class)){
			if (b.activeDepth() == Dungeon.depth
					&& (safeArea == null || !safeArea.inside(cellToPoint(b.returnPos())))){
				storedItems.add(b.cancel());
			}
		}
		
		for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])){
			//盟友一律不清除：destroy() 只做 HP=0 + Actor.remove，不走 die()，
			//宠物（PetSlime 靠 die() 里写 PetSlimeMemory.dead 才在下一层复活）会被静默抹除、
			//连死亡提示都没有，且召唤戒指的重组保护也被绕过 → 永久丢失。
			if (mob != tengu && mob.alignment != Char.Alignment.ALLY
					&& (safeArea == null || !safeArea.inside(cellToPoint(mob.pos)))){
				mob.destroy();
				if (mob.sprite != null)
					mob.sprite.killAndErase();
			}
		}
		for (Plant plant : plants.valueList()){
			if (safeArea == null || !safeArea.inside(cellToPoint(plant.pos))){
				plants.remove(plant.pos);
			}
		}
	}
	
	private void cleanMapState(){
		buildFlagMaps();
		cleanWalls();
		
		BArray.setFalse(visited);
		BArray.setFalse(mapped);
		
		for (Blob blob: blobs.values()){
			blob.fullyClear();
		}
		addVisuals(); //this also resets existing visuals
		traps.clear();

		for (CustomTilemap t : customTiles.toArray(new CustomTilemap[0])){
			if (t instanceof FadingTraps){
				((FadingTraps) t).remove();
			}
		}
		
		GameScene.resetMap();
		Dungeon.observe();
	}

	//randomly places up to 5 cages on tiles that are aside walls (but not torches or doors!)
	public void addCagesToCells(){
		Random.pushGenerator(Dungeon.seedCurDepth());
			for (int i = 0; i < 5; i++){
				int cell = randomPrisonCellPos();
				boolean valid = false;
				for (int j : PathFinder.NEIGHBOURS4){
					if (map[cell+j] == Terrain.WALL){
						valid = true;
					}
				}
				if (valid){
					Painter.set(this, cell, Terrain.REGION_DECO);
				}
			}

		Random.popGenerator();
	}
	
	@Override
	public Group addVisuals() {
		super.addVisuals();
		PrisonLevel.addPrisonVisuals(this, visuals);
		return visuals;
	}
	
	public void progress(){
		switch (state){
			case START:
				
				int tenguPos = pointToCell(tenguCellCenter);
				
				//if something is occupying Tengu's space, try to put him in an adjacent cell
				if (Actor.findChar(tenguPos) != null){
					ArrayList<Integer> candidates = new ArrayList<>();
					for (int i : PathFinder.NEIGHBOURS8){
						if (Actor.findChar(tenguPos + i) == null){
							candidates.add(tenguPos + i);
						}
					}
					
					if (!candidates.isEmpty()){
						tenguPos = Random.element(candidates);
					//if there are no adjacent cells, wait and do nothing
					} else {
						return;
					}
				}
				
				seal();
				Statistics.qualifiedForBossChallengeBadge = true;
				set(pointToCell(tenguCellDoor), Terrain.LOCKED_DOOR);
				GameScene.updateMap(pointToCell(tenguCellDoor));

				int tenguDoorPos = pointToCell(tenguCellDoor);
				Heap h = heaps.get(tenguDoorPos);
				if (h != null){
					for (Item i : h.items){
						drop(i, tenguDoorPos + width()).sprite.drop(tenguDoorPos);
					}
					h.destroy();
				}

				//moves intelligent allies with the hero, preferring closer pos to cell door
				int doorPos = pointToCell(tenguCellDoor);
				Mob.holdAllies(this, doorPos);
				Mob.restoreAllies(this, Dungeon.hero.pos, doorPos);
				
				tengu.state = tengu.HUNTING;
				tengu.pos = tenguPos;
				GameScene.add( tengu, 1 );
				tengu.notice();

				CellEmitter.get( tengu.pos ).burst( Speck.factory( Speck.WOOL ), 6 );
				Sample.INSTANCE.play( Assets.Sounds.PUFF );
				
				state = State.FIGHT_START;

				Game.runOnRenderThread(new Callback() {
					@Override
					public void call() {
						Music.INSTANCE.play(Assets.Music.PRISON_BOSS, true);
					}
				});
				break;
				
			case FIGHT_START:

				//随行盟友跟随玩家离开密室。原版只在 START 阶段做了 holdAllies/restoreAllies，
				//两次阶段推进漏做 → 宠物留在密室外围就会被下面的 clearEntities 抹除（详见该方法注释）。
				//holdAllies 无条件收走 crossesFloors 的 DirectableAlly（宠物），与距离无关。
				Mob.holdAllies(this, Dungeon.hero.pos);

				clearEntities( tenguCell ); //clear anything not in tengu's cell
				
				setMapPause();
				cleanMapState();

				Doom d = tengu.buff(Doom.class);
				Actor.remove(tengu);
				mobs.remove(tengu);
				tengu.clearTime();
				TargetHealthIndicator.instance.target(null);
				tengu.sprite.kill();
				if (d != null) tengu.add(d);
				
				GameScene.flash(0x80FFFFFF);
				Sample.INSTANCE.play(Assets.Sounds.BLAST);
				
				state = State.FIGHT_PAUSE;

				//保险：天狗已离开密室，若密室门异常未打开导致玩家被困，立即开门并传送玩家出房间
				rescueIfStuckInTenguRoom();

				//必须放在 rescueIfStuckInTenguRoom 之后：玩家可能刚被它传送到门外走廊，
				//此时按新的 hero.pos 放回盟友才不会把宠物丢在已变成墙的密室里
				Mob.restoreAllies(this, Dungeon.hero.pos, Dungeon.hero.pos);
				break;

			case FIGHT_PAUSE:

				Dungeon.hero.interrupt();

				//同上：阶段推进同样要带走盟友
				Mob.holdAllies(this, Dungeon.hero.pos);

				clearEntities( pauseSafeArea );
				
				setMapArena();
				cleanMapState();
				
				tengu.state = tengu.HUNTING;
				tengu.pos = (arena.left + arena.width()/2) + width()*(arena.top+2);
				GameScene.add( tengu, 1 );
				tengu.notice();

				CellEmitter.get( tengu.pos ).burst( Speck.factory( Speck.WOOL ), 6 );
				
				GameScene.flash(0x80FFFFFF);
				Sample.INSTANCE.play(Assets.Sounds.BLAST);
				
				state = State.FIGHT_ARENA;

				Mob.restoreAllies(this, Dungeon.hero.pos, Dungeon.hero.pos);
				break;

			case FIGHT_ARENA:

				//天狗剧情：剧情战中此入口不再触发原版WON结算（胜利由小队全灭驱动，见onSquadMemberDied）
				if (storyFight) return;

				unseal();
				
				Dungeon.hero.interrupt();
				Dungeon.hero.pos = tenguCell.left+4 + (tenguCell.top+2)*width();
				Dungeon.hero.sprite.interruptMotion();
				Dungeon.hero.sprite.place(Dungeon.hero.pos);
				Camera.main.snapTo(Dungeon.hero.sprite.center());
				
				tengu.pos = pointToCell(tenguCellCenter);
				tengu.sprite.place(tengu.pos);
				
				//remove all mobs, but preserve allies
				ArrayList<Mob> allies = new ArrayList<>();
				for(Mob m : mobs.toArray(new Mob[0])){
					if (m.alignment == Char.Alignment.ALLY && !m.properties().contains(Char.Property.IMMOVABLE)){
						allies.add(m);
						mobs.remove(m);
					}
				}
				
				setMapEnd();
				
				for (Mob m : allies){
					do{
						m.pos = randomTenguCellPos();
					} while (findMob(m.pos) != null || m.pos == Dungeon.hero.pos);
					if (m.sprite != null) m.sprite.place(m.pos);
					mobs.add(m);
				}
				
				tengu.die(Dungeon.hero);
				
				clearEntities(tenguCell);
				cleanMapState();
				
				for (Item item : storedItems) {
					if (!(item instanceof Tengu.BombAbility.BombItem)
						&& !(item instanceof Tengu.ShockerAbility.ShockerItem)) {
						drop(item, randomTenguCellPos());
					}
				}
				
				GameScene.flash(0x80FFFFFF);
				Sample.INSTANCE.play(Assets.Sounds.BLAST);
				
				state = State.WON;
				Game.runOnRenderThread(new Callback() {
					@Override
					public void call() {
						Music.INSTANCE.fadeOut(5f, new Callback() {
							@Override
							public void call() {
								Music.INSTANCE.end();
							}
						});
					}
				});
				break;
			case STORY_CUTSCENE:
			case WON:
				//剧情演出/胜利结算后不再有阶段推进
				break;
		}
	}
	
	private boolean[] triggered = new boolean[]{false, false, false, false};
	
	@Override
	public void occupyCell(Char ch) {
		if (ch == Dungeon.hero){
			switch (state){
				case START:
					if (cellToPoint(ch.pos).y > tenguCell.top){
						//天狗剧情：A路线开门进入密室 → 启动剧情演出（替代原版FIGHT_START敌对化）
						if (zealotStory){
							beginStoryCutscene();
						} else {
							progress();
						}
					}
					break;
				case FIGHT_PAUSE:
					
					if (cellToPoint(ch.pos).y <= startHallway.top+1){
						progress();
					}
					break;
				case FIGHT_START:
				case FIGHT_ARENA:
				case STORY_CUTSCENE:
				case WON:
					//战斗流程自行推进的阶段：进入格子不触发切换
					break;
			}

			//保险：检测到密室房间内已无天狗而玩家仍被困（门锁着）时，开门并传送玩家出房间
			rescueIfStuckInTenguRoom();
		}

		super.occupyCell(ch);
	}

	//天狗密室防困保险：
	//仅当 ①密室门仍为锁定状态（潜在被困）②玩家位于密室房间内 ③天狗已不在此房间（阶段已推进）
	//三条件同时满足时，打开密室门并把玩家传送至门外走廊，杜绝"打完/消失天狗后被困密室内"的软锁。
	private void rescueIfStuckInTenguRoom(){
		if (Dungeon.hero == null || !Dungeon.hero.isAlive()) return;
		//天狗仍在密室战斗时不算被困
		if (state == State.FIGHT_START) return;
		//天狗剧情：剧情演出中天狗在密室（玩家锁输入无操作），不视为被困（双保险）
		if (state == State.STORY_CUTSCENE) return;

		int doorCell = pointToCell(tenguCellDoor);
		//密室门已打开则玩家可自由进出，无需干预
		if (map[doorCell] != Terrain.LOCKED_DOOR && map[doorCell] != Terrain.LOCKED_EXIT) return;
		//玩家必须确实困在密室房间内
		if (!tenguCell.inside(cellToPoint(Dungeon.hero.pos))) return;

		//开门
		set(doorCell, Terrain.DOOR);
		GameScene.updateMap(doorCell);

		//传送玩家至门外走廊的第一个空闲格（优先门正上方）
		int escape = -1;
		for (int i : PathFinder.NEIGHBOURS8){
			int c = doorCell + i;
			if (cellToPoint(c).y < tenguCell.top && !solid[c] && Actor.findChar(c) == null){
				escape = c;
				break;
			}
		}
		if (escape == -1) escape = doorCell;

		Dungeon.hero.pos = escape;
		Dungeon.hero.sprite.interruptMotion();
		Dungeon.hero.sprite.place(escape);
		Dungeon.observe();
		GameScene.updateFog();
		GLog.w("神秘力量将你传出了天狗的房间。");
	}
	
	@Override
	protected void createMobs() {
		tengu = new Tengu(); //We want to keep track of tengu independently of other mobs, he's not always in the level.
	}
	
	public Actor addRespawner() {
		return null;
	}
	
	@Override
	protected void createItems() {
		Random.pushGenerator(Random.Long());
			ArrayList<Item> bonesItems = Bones.get();
			if (bonesItems != null) {
				int pos;
				do {
					pos = randomRespawnCell(null);
				} while (pos == entrance());
				for (Item i : bonesItems) {
					drop(i, pos).setHauntedIfCursed().type = Heap.Type.REMAINS;
				}
			}
		Random.popGenerator();

		int pos;
		do {
			pos = randomPrisonCellPos();
		} while (solid[pos]);
		drop(new IronKey(10), pos);
	}

	@Override
	public ArrayList<Item> getItemsToPreserveFromSealedResurrect() {
		ArrayList<Item> items = super.getItemsToPreserveFromSealedResurrect();

		items.addAll(storedItems);

		for (Item i : items.toArray(new Item[0])){
			if (i instanceof Tengu.BombAbility.BombItem || i instanceof Tengu.ShockerAbility.ShockerItem){
				items.remove(i);
			}
		}

		return items;
	}

	private int randomPrisonCellPos(){
		Rect room = startCells[Random.Int(startCells.length)];
		
		return Random.IntRange(room.left+1, room.right-2)
				+ width()*Random.IntRange(room.top+1, room.bottom-2);
	}
	
	public int randomTenguCellPos(){
		return Random.IntRange(tenguCell.left+1, tenguCell.right-2)
				+ width()*Random.IntRange(tenguCell.top+1, tenguCell.bottom-2);
	}
	
	public void cleanTenguCell(){
		
		traps.clear();
		Painter.fill(this, tenguCell, 1, Terrain.EMPTY);
		buildFlagMaps();

		for (CustomTilemap vis : customTiles.toArray(new CustomTilemap[0])){
			if (vis instanceof FadingTraps){
				((FadingTraps) vis).remove();
			}
		}
		
	}
	
	public void placeTrapsInTenguCell(float fill){
		
		Point tenguPoint = cellToPoint(tengu.pos);
		Point heroPoint = cellToPoint(Dungeon.hero.pos);
		
		PathFinder.setMapSize(7, 7);
		
		int tenguPos = tenguPoint.x-(tenguCell.left+1) + (tenguPoint.y-(tenguCell.top+1))*7;
		int heroPos = heroPoint.x-(tenguCell.left+1) + (heroPoint.y-(tenguCell.top+1))*7;
		
		boolean[] trapsPatch;

		//fill ramps up much faster during challenge, effectively 78%-90%
		if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES)){
			fill = 0.675f + fill/4f;
		}

		int tries = 0;
		do {
			tries++;

			if (tries >= 100){
				tries = 0;
				fill -= 0.01f;
			}

			trapsPatch = Patch.generate(7, 7, fill, 0, false);

			PathFinder.buildDistanceMap(tenguPos, BArray.not(trapsPatch, null));
			//note that the effective range of fill is 40%-90%
			//so distance to tengu starts at 3-6 tiles and scales up to 7-8 as fill increases
		} while (((PathFinder.distance[heroPos] < Math.ceil(7*fill))
				|| (PathFinder.distance[heroPos] > Math.ceil(4 + 4*fill))));
		System.out.println(tries);

		PathFinder.setMapSize(width(), height());
		
		for (int i = 0; i < trapsPatch.length; i++){
			if (trapsPatch[i]) {
				int x = i % 7;
				int y = i / 7;
				int cell = x+tenguCell.left+1 + (y+tenguCell.top+1)*width();
				if (Blob.volumeAt(cell, StormCloud.class) == 0
						&& Blob.volumeAt(cell, Regrowth.class) <= 9
						&& Dungeon.level.plants.get(cell) == null
						&& Actor.findChar(cell) == null) {
					Level.set(cell, Terrain.SECRET_TRAP);
					setTrap(new TenguDartTrap().hide(), cell);
					CellEmitter.get(cell).burst(Speck.factory(Speck.LIGHT), 2);
				}
			}
		}
		
		GameScene.updateMap();
		
		FadingTraps t = new FadingTraps();
		t.fadeDelay = 2f;
		t.setCoveringArea(tenguCell);
		GameScene.add(t, false);
		customTiles.add(t);
	}
	
	@Override
	public int randomRespawnCell( Char ch ) {
		ArrayList<Integer> candidates = new ArrayList<>();
		for (int i : PathFinder.NEIGHBOURS8){
			int cell = ENTRANCE_POS + i;
			if (passable[cell]
					&& Actor.findChar(cell) == null
					&& (!Char.hasProp(ch, Char.Property.LARGE) || openSpace[cell])){
				candidates.add(cell);
			}
		}

		if (candidates.isEmpty()){
			return -1;
		} else {
			return Random.element(candidates);
		}
	}
	
	@Override
	public String tileName( int tile ) {
		switch (tile) {
			case Terrain.WATER:
				return Messages.get(PrisonLevel.class, "water_name");
			case Terrain.REGION_DECO:
			case Terrain.REGION_DECO_ALT:
				return Messages.get(PrisonLevel.class, "region_deco_name");
			default:
				return super.tileName( tile );
		}
	}
	
	@Override
	public String tileDesc(int tile) {
		switch (tile) {
			case Terrain.EMPTY_DECO:
				return Messages.get(PrisonLevel.class, "empty_deco_desc");
			case Terrain.BOOKSHELF:
				return Messages.get(PrisonLevel.class, "bookshelf_desc");
			case Terrain.REGION_DECO:
			case Terrain.REGION_DECO_ALT:
				return Messages.get(PrisonLevel.class, "region_deco_desc");
			default:
				return super.tileDesc( tile );
		}
	}
	
	//TODO consider making this external to the prison boss level
	public static class FadingTraps extends CustomTilemap {
		
		{
			texture = Assets.Environment.TERRAIN_FEATURES;
		}
		
		Rect area;
		
		private float fadeDuration = 1f;
		private float initialAlpha = .4f;
		private float fadeDelay = 1f;
		
		public void setCoveringArea(Rect area){
			tileX = area.left;
			tileY = area.top;
			tileH = area.bottom - area.top;
			tileW = area.right - area.left;
			
			this.area = area;
		}
		
		@Override
		public Tilemap create() {
			Tilemap v = super.create();
			int[] data = new int[tileW*tileH];
			int cell;
			Trap t;
			int i = 0;
			for (int y = tileY; y < tileY + tileH; y++){
				cell = tileX + y*Dungeon.level.width();
				for (int x = tileX; x < tileX + tileW; x++){
					t = Dungeon.level.traps.get(cell);
					if (t != null){
						data[i] = t.color + t.shape*16;
					} else {
						data[i] = -1;
					}
					cell++;
					i++;
				}
			}
			
			v.map( data, tileW );
			setFade();
			return v;
		}
		
		@Override
		public String name(int tileX, int tileY) {
			int cell = (this.tileX+tileX) + Dungeon.level.width()*(this.tileY+tileY);
			if (Dungeon.level.traps.get(cell) != null){
				return Messages.titleCase(Dungeon.level.traps.get(cell).name());
			}
			return super.name(tileX, tileY);
		}
		
		@Override
		public String desc(int tileX, int tileY) {
			int cell = (this.tileX+tileX) + Dungeon.level.width()*(this.tileY+tileY);
			if (Dungeon.level.traps.get(cell) != null){
				return Dungeon.level.traps.get(cell).desc();
			}
			return super.desc(tileX, tileY);
		}
		
		private void setFade( ){
			if (vis == null){
				return;
			}
			
			vis.alpha( initialAlpha );
			Actor.addDelayed(new Actor() {
				
				{
					actPriority = HERO_PRIO+1;
				}
				
				@Override
				protected boolean act() {
					Actor.remove(this);
					
					if (vis != null && vis.parent != null) {
						Dungeon.level.customTiles.remove(FadingTraps.this);
						vis.parent.add(new AlphaTweener(vis, 0f, fadeDuration) {
							@Override
							protected void onComplete() {
								super.onComplete();
								vis.killAndErase();
								killAndErase();
							}
						});
					}
					
					return true;
				}
			}, fadeDelay);
		}

		private void remove(){
			if (vis != null){
				vis.killAndErase();
			}
			Dungeon.level.customTiles.remove(this);
		}
		
	}
	
	public static class ExitVisual extends CustomTilemap {
		
		{
			texture = Assets.Environment.PRISON_EXIT;
			
			tileW = 14;
			tileH = 11;
		}
		
		final int TEX_WIDTH = 256;
		
		private static byte[] render = new byte[]{
				0, 0, 0, 0, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0,
				1, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 0, 0,
				1, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 0,
				1, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 0,
				1, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 0,
				1, 1, 1, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 0,
				1, 0, 1, 1, 0, 0, 0, 0, 0, 0, 0, 1, 1, 0,
				1, 0, 0, 1, 1, 1, 0, 0, 0, 0, 0, 1, 1, 0,
				0, 0, 0, 0, 1, 1, 1, 0, 0, 0, 0, 1, 1, 0,
				0, 0, 0, 1, 1, 1, 0, 0, 0, 0, 0, 0, 0, 0,
				0, 0, 0, 1, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0
		};
		
		@Override
		public Tilemap create() {
			Tilemap v = super.create();
			int[] data = mapSimpleImage(0, 0, TEX_WIDTH);
			for (int i = 0; i < data.length; i++){
				if (render[i] == 0) data[i] = -1;
			}
			v.map(data, tileW);
			return v;
		}
		
		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			tileX = 11;
			tileY = 10;
			tileW = 14;
			tileH = 11;
		}
	}
	
	public static class ExitVisualWalls extends CustomTilemap {
		
		{
			texture = Assets.Environment.PRISON_EXIT;
			
			tileW = 14;
			tileH = 22;
		}
		
		final int TEX_WIDTH = 256;
		
		private static byte[] render = new byte[]{
				0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0,
				0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0,
				0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1,
				0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1,
				0, 1, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1,
				0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1,
				0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1,
				0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1,
				1, 0, 0, 0, 0, 0, 1, 1, 0, 1, 1, 1, 1, 1,
				0, 0, 0, 0, 0, 1, 1, 0, 0, 1, 1, 1, 1, 1,
				0, 0, 0, 1, 1, 1, 0, 0, 0, 0, 1, 0, 0, 1,
				0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 1,
				0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 1,
				0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 1,
				0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 1,
				0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 1,
				0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 1,
				0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 1,
				0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 1,
				0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 1,
				0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 1,
				0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 1
		};
		
		@Override
		public Tilemap create() {
			Tilemap v = super.create();
			int[] data = mapSimpleImage(0, 10, TEX_WIDTH);
			for (int i = 0; i < data.length; i++){
				if (render[i] == 0) data[i] = -1;
			}
			v.map(data, tileW);
			return v;
		}
		
		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			tileX = 11;
			tileY = 10;
			tileW = 14;
			tileH = 22;
		}
		
	}
	
}
