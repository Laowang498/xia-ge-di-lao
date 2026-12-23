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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.TrialMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.UndoManager;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.ShadowBox;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SkeletonKey;
import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.SecretRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SpecialRoom;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.GameLog;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndError;
import com.watabou.gltextures.TextureCache;
import com.watabou.input.KeyEvent;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.tweeners.Tweener;
import com.watabou.utils.BArray;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.FileUtils;
import com.watabou.utils.GameMath;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.Random;
import com.watabou.utils.RectF;
import com.watabou.utils.Signal;
import com.watabou.utils.SparseArray;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;

public class InterlevelScene extends PixelScene {
	
	//slow fade on entering a new region
	private static final float SLOW_FADE = 1f; //.33 in, 1.33 steady, .33 out, 2 seconds total
	//norm fade when loading, falling, returning, or descending to a new floor
	private static final float NORM_FADE = 0.67f; //.33 in, .67 steady, .33 out, 1.33 seconds total
	//fast fade when ascending, or descending to a floor you've been on
	private static final float FAST_FADE = 0.50f; //.33 in, .33 steady, .33 out, 1 second total
	
	private static float fadeTime;
	
	public enum Mode {
		DESCEND, ASCEND, CONTINUE, RESURRECT, RETURN, FALL, RESET, ENDLESS_LOOP, NONE
	}
	public static Mode mode;

	public static LevelTransition curTransition = null;
	public static int returnDepth;
	public static int returnBranch;
	public static int returnPos;

	public static boolean fallIntoPit;

	/**
	 * 拟态怪假楼梯（2026-11-21）：为 true 时坠落落点为下层初始口（REGULAR_ENTRANCE），
	 * 而不是原版的随机重生格。由触发方在调用 Chasm.heroFall 前置位，fall() 读取后清零。
	 */
	public static boolean fallToEntrance = false;

	/** 最终之地（2026-10-22）：本层指定的跳崖目标深度；0 = 原版 depth+1。 */
	public static int fallDestDepth = 0;
	
	private enum Phase {
		FADE_IN, STATIC, FADE_OUT
	}
	private Phase phase;
	private float timeLeft;

	public Image background;

	private RenderedTextBlock loadingText;

	private RenderedTextBlock storyMessage;
	private ShadowBox storyBG;
	private StyledButton btnContinue;
	private IconButton btnHideStory;
	
	private static Thread thread;
	//2026-10-25：改存 Throwable —— 加载线程里的 Error（StackOverflow 等）也必须能上报，
	//否则线程直接死亡而 error 仍为 null，界面会永久停在 loading 转圈。
	private static Throwable error = null;
	//线程是否正常跑到了最后一行。加载比淡入快是正常情况（线程本来就结束了），
	//只有「没跑完就死了」才算异常，否则每次开局都会被误判成崩溃。
	private static volatile boolean threadFinished = false;
	private float waitingTime;

	public static int lastRegion = -1;

	private RectF insets;

	{
		inGameScene = true;
	}
	
	@Override
	public void create() {
		super.create();
		
		String loadingAsset;
		int loadingDepth;
		fadeTime = NORM_FADE;
		boolean trial = TrialMode.active;
		int deepestFloor = trial ? Dungeon.deepestFloorReached : Statistics.deepestFloor;
		int chapterLength = trial ? 3 : 5;

		long seed = Dungeon.seed;
		switch (mode){
			default:
				loadingDepth = Dungeon.depth;
				break;
			case CONTINUE:
				loadingDepth = GamesInProgress.check(GamesInProgress.curSlot).depth;
				seed = GamesInProgress.check(GamesInProgress.curSlot).seed;
				break;
			case DESCEND:
				if (Dungeon.hero == null){
					loadingDepth = 1;
					fadeTime = SLOW_FADE;
				} else {
					if (curTransition != null)  loadingDepth = stairDestinationDepth();
					else                        loadingDepth = Dungeon.depth;
					if (deepestFloor >= loadingDepth) {
						fadeTime = FAST_FADE;
					} else if (trial ? loadingDepth % chapterLength == 1 : loadingDepth == 6 || loadingDepth == 11
							|| loadingDepth == 16 || loadingDepth == 21 || loadingDepth == 26) {
						fadeTime = SLOW_FADE;
					}
				}
				break;
			case FALL:
				//最终之地：指定落层优先；否则沿用原版"当前层"提示
				loadingDepth = trial ? TrialMode.fallDestination(Dungeon.depth)
						: (fallDestDepth > 0 ? fallDestDepth : Dungeon.depth);
				break;
			case ASCEND:
				fadeTime = FAST_FADE;
				if (curTransition != null)  loadingDepth = stairDestinationDepth();
				else                        loadingDepth = Dungeon.depth;
				break;
			case RETURN:
				loadingDepth = trial ? TrialMode.prevFloor(returnDepth) : returnDepth;
				break;
			case ENDLESS_LOOP:
				//无尽循环：过场按第 1 层（下水道区域）显示
				loadingDepth = 1;
				fadeTime = SLOW_FADE;
				break;
		}

		//flush the texture cache whenever moving between regions, helps reduce memory load
		int region = (int)Math.ceil(loadingDepth / (float)chapterLength);
		if (region != lastRegion){
			TextureCache.clear();
			TitleBackground.reset();
			lastRegion = region;
		}

		int loadingCenter = 400;

		//新局首次过场时 Dungeon.init() 尚未执行，snowfieldThisRun 还是上一局的值；
		//此处先按同种子预演本局主题，否则会出现「实际雪原、海报/介绍却显示下水道」的错位。
		boolean snowfieldTheme = (Dungeon.hero == null)
				? Dungeon.previewSnowfieldForNewRun()
				: Dungeon.snowfieldSewers();

		//for portrait users, each run the splashes change what details they focus on
		Random.pushGenerator(seed+lastRegion);
			switch (lastRegion){
				case 1:
					//雪原章节（下水道 1~4 层）：本局判定为雪原时，第 1 层过场改用雪原背景图（Assets.Splashes.SNOWFIELD），
					//否则沿用原版下水道背景（Assets.Splashes.SEWERS）。判据见上方 snowfieldTheme。
					loadingAsset = snowfieldTheme ? Assets.Splashes.SNOWFIELD : Assets.Splashes.SEWERS;
					switch (Random.Int(2)){
						case 0: loadingCenter = 180; break; //focus on rats and left side
						case 1: loadingCenter = 485; break; //focus on center pipe and door
					}
					break;
				case 2:
					loadingAsset = Assets.Splashes.PRISON;
					switch (Random.Int(3)){
						case 0: loadingCenter = 190; break; //focus on left skeleton
						case 1: loadingCenter = 402; break; //focus on center arch
					}
					break;
				case 3:
					loadingAsset = Assets.Splashes.CAVES;
					switch (Random.Int(3)){
						case 0: loadingCenter = 340; break; //focus on center gnoll groups
						case 1: loadingCenter = 625; break; //focus on right gnoll
					}
					break;
				case 4:
					loadingAsset = Assets.Splashes.CITY;
					switch (Random.Int(3)){
						case 0: loadingCenter = 275; break; //focus on left bookcases
						case 1: loadingCenter = 485; break; //focus on center pathway
					}
					break;
				case 5: default:
					loadingAsset = Assets.Splashes.HALLS;
					switch (Random.Int(3)){
						case 0: loadingCenter = 145; break; //focus on left arches
						case 1: loadingCenter = 400; break; //focus on ripper demon
					}
					break;
			}
		Random.popGenerator();
		
		if (DeviceCompat.isDebug()){
			fadeTime = 0f;
		}

		insets = Game.platform.getSafeInsets(PlatformSupport.INSET_BLK).scale(1f/defaultZoom);

		int w = (int)(Camera.main.width - insets.left - insets.right);
		int h = (int)(Camera.main.height - insets.top - insets.bottom);

		background = new Image(loadingAsset);
		background.scale.set(Camera.main.height/background.height);

		if (Camera.main.width >= background.width()){
			background.x = (Camera.main.width - background.width())/2f;
		} else {
			background.x = Camera.main.width/2f - loadingCenter*background.scale.x;
			background.x = GameMath.gate(Camera.main.width - background.width(), background.x, 0);
		}
		background.y = (Camera.main.height - background.height())/2f;
		PixelScene.align(background);
		add(background);

		Image fadeLeft, fadeRight;
		fadeLeft = new Image(TextureCache.createGradient(0xFF000000, 0xFF000000, 0x00000000));
		fadeLeft.x = background.x-2;
		fadeLeft.scale.set(3, background.height());
		fadeLeft.visible = background.x > 0;
		add(fadeLeft);

		fadeRight = new Image(fadeLeft);
		fadeRight.x = background.x + background.width() + 2;
		fadeRight.y = background.y + background.height();
		fadeRight.angle = 180;
		fadeRight.visible = fadeLeft.visible;
		add(fadeRight);

		Image im = new Image(TextureCache.createGradient(0x00000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000, 0xFF000000)){
			@Override
			public void update() {
				super.update();
				if (lastRegion == 6)                aa = 1;
				else if (phase == Phase.FADE_IN)    aa = Math.max( 0, 2*(timeLeft - (fadeTime - 0.333f)));
				else if (phase == Phase.FADE_OUT)   aa = Math.max( 0, 2*(0.333f - timeLeft));
				//else                                aa = 0;
			}
		};
		im.angle = 90;
		im.x = insets.left + w;
		im.scale.x = h/5f;
		im.scale.y = w;
		add(im);

		String text = Messages.get(Mode.class, mode.name());
		
		loadingText = PixelScene.renderTextBlock( text, 9 );
		loadingText.setPos(
				insets.left + w - loadingText.width() - 12,
				insets.top + h - loadingText.height() - 6
		);
		align(loadingText);
		add(loadingText);

		if (mode == Mode.DESCEND && lastRegion <= 5 && !DeviceCompat.isDebug()){
				if (Dungeon.hero == null || (loadingDepth > deepestFloor && loadingDepth % chapterLength == 1)){
						//雪原章节：region==1 且本局为雪原主题时，介绍文案改用新增的"雪原"页，否则照旧按区域取。
						//注意：这里用 Document.INTROS.pageBody("snowfield") 而不是 Messages.get(Document.INTROS,"snowfield.body")——
						//后者按 Messages.java:127-136 的拼键规则会得到 journal.document.snowfield.body（缺 "intros" 段 → NO TEXT FOUND）；
						//pageBody("snowfield") 内部拼键（Document.java:279-285）为 journal.document.intros.snowfield.body，正是登记的键。
						//不改 Document.java 的 INTROS.pagesStates（新增键会移动 pageBody(int) 索引，波及第 2~5 区）。
						String introBody = (lastRegion == 1 && snowfieldTheme)
								? Document.INTROS.pageBody("snowfield")
								: Document.INTROS.pageBody(region);
						storyMessage = PixelScene.renderTextBlock(introBody, 6);
					storyMessage.maxWidth( PixelScene.landscape() ? 180 : 125);
					storyMessage.setPos(insets.left+(w-storyMessage.width())/2f, insets.top+(h-storyMessage.height())/2f);

					storyBG = new ShadowBox();
					storyBG.boxRect(storyMessage.left()-10, storyMessage.top()-10, storyMessage.width()+20, storyMessage.height()+20);
					storyBG.alpha(0.8f);
					add(storyBG);
					add(storyMessage);

					btnContinue = new StyledButton(Chrome.Type.TOAST_TR, Messages.get(InterlevelScene.class, "continue"), 9){
						@Override
						protected void onClick() {
							phase = Phase.FADE_OUT;
							timeLeft = fadeTime;

							btnContinue.enable(false);
							Document.INTROS.readPage(region);
						}
					};
					btnContinue.icon(Icons.STAIRS.get());
					btnContinue.setSize(btnContinue.reqWidth()+10, 22);
					btnContinue.visible = false;
					btnContinue.enable(false);

					KeyEvent.addKeyListener(new Signal.Listener<KeyEvent>() {
						@Override
						public boolean onSignal(KeyEvent keyEvent) {
							if (!keyEvent.pressed && btnContinue.active){
								if (btnHideStory.active && !btnHideStory.icon().visible){
									btnHideStory.setRect(btnContinue.right()+2, btnContinue.top(), 20, 21);
									align(btnHideStory);
									btnHideStory.icon().visible = true;
									btnHideStory.parent.add(new Tweener(parent, 0.5f) {
										@Override
										protected void updateValues(float progress) {
											float uiAlpha = progress;
											btnContinue.alpha(uiAlpha);
											storyBG.alpha(uiAlpha*0.8f);
											storyMessage.alpha(uiAlpha);
											btnHideStory.icon().alpha(uiAlpha);
											loadingText.alpha(uiAlpha);
											im.am = uiAlpha;
										}
									});
								} else {
									phase = Phase.FADE_OUT;
									timeLeft = fadeTime;
									btnContinue.enable(false);
									Document.INTROS.readPage(region);
								}
								return true;
							}
							return false;
						}
					});

					btnContinue.setPos(insets.left + (w - btnContinue.width())/2f, storyMessage.bottom()+10);
					add(btnContinue);

					btnHideStory = new IconButton(Icons.CHEVRON.get()){
						@Override
						protected void onClick() {
							if (btnContinue.alpha() != 0 && btnContinue.alpha() != 1){
								return;
							}
							if (icon.visible) {
								enable(false);
								//button is effectively screen-sized, but invisible
								parent.add(new Tweener(parent, 0.5f) {
									@Override
									protected void updateValues(float progress) {
										float uiAlpha = 1 - progress;
										btnContinue.alpha(uiAlpha);
										storyBG.alpha(uiAlpha * 0.8f);
										storyMessage.alpha(uiAlpha);
										icon.alpha(uiAlpha);
										loadingText.alpha(uiAlpha);
										im.am = uiAlpha;
									}

									@Override
									protected void onComplete() {
										super.onComplete();
										setRect(0, 0, Camera.main.width, Camera.main.height);
										enable(true);
										icon.visible = false;
									}
								});
							} else {
								setRect(btnContinue.right()+2, btnContinue.top(), 20, 21);
								align(this);
								icon.visible = true;
								parent.add(new Tweener(parent, 0.5f) {
									@Override
									protected void updateValues(float progress) {
										float uiAlpha = progress;
										btnContinue.alpha(uiAlpha);
										storyBG.alpha(uiAlpha*0.8f);
										storyMessage.alpha(uiAlpha);
										icon.alpha(uiAlpha);
										loadingText.alpha(uiAlpha);
										im.am = uiAlpha;
									}
								});
							}
						}

						@Override
						protected void onPointerDown() {
							if (icon.visible) {
								super.onPointerDown();
							}
						}
					};
					btnHideStory.icon().originToCenter();
					btnHideStory.icon().angle = 180f;
					btnHideStory.setRect(btnContinue.right()+2, btnContinue.top(), 20, 21);
					align(btnHideStory);
					btnHideStory.enable(false);
					add(btnHideStory);

					btnContinue.alpha(0);
					storyBG.alpha(0);
					storyMessage.alpha(0);
					btnHideStory.icon().alpha(0);
			}
		}

		phase = Phase.FADE_IN;
		timeLeft = fadeTime;
		
		if (thread == null) {
			threadFinished = false;
			thread = new Thread() {
				@Override
				public void run() {
					
					try {

						Actor.fixTime();

						switch (mode) {
							case DESCEND:
								descend();
								break;
							case ASCEND:
								ascend();
								break;
							case CONTINUE:
								restore();
								break;
							case RESURRECT:
								resurrect();
								break;
							case RETURN:
								returnTo();
								break;
							case FALL:
								fall();
								break;
							case RESET:
								reset();
								break;
							case ENDLESS_LOOP:
								endlessLoop();
								break;
							case NONE:
								//未指定模式：无需加载处理
								break;
						}
						
					} catch (Throwable e) {
						
						error = e;
						
					}

					synchronized (thread) {
						if (phase == Phase.STATIC && error == null) {
							afterLoading();
						}
						//正常跑完（哪怕比淡入早结束）。放在 afterLoading 之后：
						//它若抛异常，就仍然是「异常死亡」，要报错。
						threadFinished = true;
					}
				}
			};
			thread.start();
		}
		waitingTime = 0f;
	}

	private int dots = 0;
	private boolean textFadingIn = true;

	@Override
	public void update() {
		super.update();

		if (btnContinue == null || !btnContinue.isActive()) {
			waitingTime += Game.elapsed;
		}

		if (mode != Mode.FALL && dots != Math.ceil(waitingTime / ((2*fadeTime)/3f))) {
			String text = Messages.get(Mode.class, mode.name());
			dots = (int)Math.ceil(waitingTime / ((2*fadeTime)/3f))%3;
			switch (dots){
				case 1: default:
					loadingText.text(text + ".");
					break;
				case 2:
					loadingText.text(text + "..");
					break;
				case 0:
					loadingText.text(text + "...");
					break;
			}
		}

		int w = (int)(Camera.main.width - insets.left - insets.right);
		int h = (int)(Camera.main.height - insets.top - insets.bottom);
		
		switch (phase) {
		
		case FADE_IN:
			loadingText.alpha( Math.max(0, fadeTime - (timeLeft-0.333f)));
			if ((timeLeft -= Game.elapsed) <= 0) {
				synchronized (thread) {
					//没跑完就死了（Error 等）才补错误；正常结束的线程本来就该往下走
					if (!thread.isAlive() && error == null && !threadFinished) {
						error = new RuntimeException("loading thread terminated abnormally");
					}
					// Loading can finish while the thread is still returning from run().
					if ((threadFinished || !thread.isAlive()) && error == null) {
						afterLoading();
					} else {
						phase = Phase.STATIC;
					}
				}
			}
			break;
			
		case FADE_OUT:
			background.acc.set(0);
			background.speed.set(0);

			loadingText.alpha( Math.min(1, timeLeft+0.333f) );

			if (btnContinue != null){
				btnContinue.alpha((timeLeft/fadeTime));
				storyMessage.alpha(btnContinue.alpha());
				storyBG.alpha(btnContinue.alpha()*0.8f);
				btnHideStory.icon().alpha(btnContinue.alpha());
			}
			
			if ((timeLeft -= Game.elapsed) <= 0) {
				Game.switchScene( GameScene.class );
				KeyEvent.clearListeners(); //removes potential listener for continue
				thread = null;
				error = null;
			}
			break;
			
		case STATIC:

			// A completed load without a chapter prompt can advance to the game.
			if (threadFinished && error == null && btnContinue == null) {
				afterLoading();
				break;
			}
			if (btnContinue != null && textFadingIn) {
				btnContinue.alpha(Math.min(1, btnContinue.alpha() + Game.elapsed));
				storyMessage.alpha(btnContinue.alpha());
				storyBG.alpha(btnContinue.alpha()*0.8f);
				btnHideStory.icon().alpha(btnContinue.alpha());

				if (btnContinue.alpha() == 1){
					textFadingIn = false;
					btnHideStory.enable(true);
				}
			}

			//slowly pan the background side to side in portait mode, if story text is displayed
			if (btnContinue != null && !textFadingIn && Game.width < Game.height){
				if (background.speed.isZero() && background.acc.isZero()){
					background.acc.x = background.center().x >= (w+ insets.left) ? -1f : 1f;
				} else {
					float margin = 25 - insets.left;
					background.speed.x = GameMath.gate(-10, background.speed.x, 10);
					if (background.acc.x > 0 && background.x >= -margin){
						background.acc.x = -2.5f;
					} else if (background.acc.x < 0 && background.x + background.width() <= w+margin){
						background.acc.x = 2.5f;
					}
				}

			}

			//防永久转圈（2026-10-25）：加载线程抛 Error 死亡后不会再回来，
			//这里补检测并转成普通错误，走下面的错误提示 → 退回主界面。
			//threadFinished = 正常跑完（此时它自己已经处理完，不该报错）。
			if (error == null && thread != null && !thread.isAlive() && !threadFinished){
				error = new RuntimeException("loading thread terminated abnormally");
			}

			if (error != null) {
				String errorMsg;
				if (error instanceof FileNotFoundException)     errorMsg = Messages.get(this, "file_not_found");
				else if (error instanceof IOException)          errorMsg = Messages.get(this, "io_error");
				else if (error.getMessage() != null &&
						error.getMessage().equals("old save")) errorMsg = Messages.get(this, "io_error");

				else throw new RuntimeException("fatal error occurred while moving between floors. " +
							"Seed:" + Dungeon.seed + " depth:" + Dungeon.depth, error);

				add( new WndError( errorMsg ) {
					public void onBackPressed() {
						super.onBackPressed();
						Game.switchScene( StartScene.class );
					}
				} );
				thread = null;
				error = null;
			} else if (thread != null && !threadFinished && (int)waitingTime == 10){
				waitingTime = 11f;
				String s = "";
				for (StackTraceElement t : thread.getStackTrace()){
					s += "\n";
					s += t.toString();
				}
				//we care about reporting game logic exceptions, not slow IO
				if (!s.contains("FileUtils.bundleToFile")){
					ShatteredPixelDungeon.reportException(
							new RuntimeException("waited more than 10 seconds on levelgen. " +
									"Seed:" + Dungeon.seed + " depth:" + Dungeon.depth + " trace:" +
									s));
				}
			}
			break;
		}

		if (mode == Mode.FALL) {
			loadingText.setPos(
					//the randomization is effectively -2 to +2
					// we don't use the generator stack as levelgen may be occurring
					// and we don't want to accidentally use a seeded generator
					(w + insets.left - loadingText.width() - 4) + 4*(Random.Float(false)-0.5f),
					(h + insets.top - loadingText.height() - 6) + 4*(Random.Float(false)-0.5f));
			align(loadingText);
		}
	}

	private void afterLoading(){
		if (btnContinue != null){
			//观察者·自动跑局（玩家口径 2026-10-11）：这是「阶段更换」那张地图介绍页（Document.INTROS），
			//不放行就永远停在 STATIC 等玩家点「继续」——无人值守连跑会白等到单局 30 分钟超时。
			//这里直接做按钮点下去该做的事（等价于玩家点了「继续」）。
			if (SpectatorMode.autoRunActive()){
				phase = Phase.FADE_OUT;
				timeLeft = fadeTime;
				return;
			}
			btnContinue.visible = true;
			float alpha = btnContinue.alpha();
			btnContinue.enable(true);
			btnContinue.alpha(alpha);
			phase = Phase.STATIC;
		} else {
			phase = Phase.FADE_OUT;
			timeLeft = fadeTime;
		}

	}

	private static int stairDestinationDepth() {
		return TrialMode.active ? TrialMode.stairDestination(Dungeon.depth, curTransition) : curTransition.destDepth;
	}

	private void descend() throws IOException {

		if (Dungeon.hero == null) {
			Mob.clearHeldAllies();
			Dungeon.init();
			GameLog.wipe();

			//When debugging, we may start a game at a later depth to quickly test something
			// if this happens, the games quickly generates all prior levels on branch 0 first,
			// which ensures levelgen consistency with a regular game that was played to that depth.
			//试炼之地（2026-10-31）：跳过这段调试预生成 —— 否则会在试炼存档槽里额外生成一份 branch 0 的主线关卡。
			if (DeviceCompat.isDebug()
					&& !com.shatteredpixel.shatteredpixeldungeon.TrialMode.active){
				int trueDepth = Dungeon.depth;
				int trueBranch = Dungeon.branch;
				for (int i = 1; i < trueDepth + (trueBranch == 0 ? 0 : 1); i++){
					if (!Dungeon.levelHasBeenGenerated(i, 0)){
						Dungeon.depth = i;
						Dungeon.branch = 0;
						Dungeon.level = Dungeon.newLevel();
						Dungeon.saveLevel(GamesInProgress.curSlot);
					}
				}
				Dungeon.depth = trueDepth;
				Dungeon.branch = trueBranch;
			}

			//临时验收：事件模式直接落到第 14 层对弈支线
			if (com.shatteredpixel.shatteredpixeldungeon.debug.ChessDebugDriver.ON
					&& !"1".equals(System.getProperty("xiangge.chessdebug.standalone", ""))) {
				Dungeon.depth = 14;
				Dungeon.branch = com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.BRANCH;
			}

			Level level = Dungeon.newLevel();
			Dungeon.switchLevel( level, -1 );
			//回撤（只在真·新楼层授予）：开局进入第 1 层 = 本局第一个新楼层（1 > 历史最深 0），
			//采集回撤点 = "最开始"，在第 1 层使用回撤即回到开局
			UndoManager.onFloorTransition( true, Dungeon.depth, Dungeon.branch );
			//试炼之地（2026-10-31）：新局第 1 层挂虾哥祝福的脱战追踪器（含 3 回合后的祝福获取）。
			com.shatteredpixel.shatteredpixeldungeon.TrialMode.onFloorEntered( Dungeon.hero );
		} else {
			//试炼之地（2026-10-31）：连续 18 层 —— 下楼层号钳制在 1~18，并锁回试炼分支。
			if (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active) {
				//2026-12-02 修试炼第 3 层下去直达第 6 层：雪原 BOSS 关的出口把 destDepth 硬编码成主线
				//(6, branch 0)，直接沿用会跳过第 4/5 层。试炼的普通出口一律按“当前层 + 1”连续推进。
				curTransition.destDepth = stairDestinationDepth();
				curTransition.destBranch = com.shatteredpixel.shatteredpixeldungeon.TrialMode.TRIAL_BRANCH;
				if (curTransition.type == LevelTransition.Type.BRANCH_EXIT) {
					curTransition.destType = LevelTransition.Type.REGULAR_ENTRANCE;
				}
				//兜底：越过克苏鲁层（正常由 TrialFinaleBossLevel 出口拦截）直接结算。
				if (curTransition.destDepth > com.shatteredpixel.shatteredpixeldungeon.TrialMode.FINAL_FLOOR) {
					com.shatteredpixel.shatteredpixeldungeon.TrialMode.completeTrial();
					return;
				}
			}

			//回撤（只在真·新楼层授予）：仅当本次下到比本局历史最深楼层更深时才采集回撤点
			//（此时 depth/branch 仍是"上一层"，快照即"上一层的存档"）；
			//再次下到去过的楼层（含上下楼往返）不算新楼层，不授予机会。
			//⚠ 必须早于 Mob.holdAllies：跨层盟友（宠物史莱姆/宠物熊等 DirectableAlly）此刻
			//仍在 level.mobs 里，快照才包含它们；若先 holdAllies，这些单位会被移出 level 且
			//不写进快照 —— 回撤恢复后宠物实例连同被放弃层一起消失（永久消失、新楼层也不再刷新）。
			UndoManager.onFloorTransition(
					curTransition.destDepth > Dungeon.deepestFloorReached,
					curTransition.destDepth, curTransition.destBranch );

			//【2026-10-16 修复】支线层照常携带跨层盟友；**仅原版 Imp 金库任务区（branch 1）例外**。
			//原版 FIXME 按「depth 16~20 + 换 branch」一律不收盟友，会把本工程的战火支线
			//（branch 3~7，depth 归一为 19/20）一并误伤 —— 走这些支线时宠物/随从/自身携带的
			//悲伤幽灵被留在原层而"消失"。现按 branch 区分：金库（branch 1，depth 16~19）保持原版
			//"不带盟友"，其余支线照常携带（DirectableAlly 且 crossesFloors、或英雄身旁≤5格的智能盟友）。
			if (curTransition.destBranch != Dungeon.branch && Dungeon.depth >= 16 && Dungeon.depth <= 20
					&& (curTransition.destBranch == 1 || Dungeon.branch == 1)) {
				//进/出 Imp 金库（branch 1）：不收盟友；标记"留在原层"，
				//避免进层保底把"宠物在原层"误判为丢失而重复生成
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSlime.noteLeftBehindOnTransition();
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetBear.noteLeftBehindOnTransition();
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSnowEgg.noteLeftBehindOnTransition();
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetPiranhaPlant.noteLeftBehindOnTransition();
			} else {
				Mob.holdAllies(Dungeon.level);
			}
			//换层返还：黑暗行走机器人吸取的最大生命值（HT 恢复，当前 HP 不增加）
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.VitalDrain.refundAll( Dungeon.hero );
			Dungeon.saveAll();

			Level level;
			Dungeon.depth = curTransition.destDepth;
			Dungeon.branch = curTransition.destBranch;

			if (Dungeon.levelHasBeenGenerated(Dungeon.depth, Dungeon.branch)) {
				level = Dungeon.loadLevel( GamesInProgress.curSlot );
				if (Dungeon.branch == com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.BRANCH
						&& level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel
						&& ((com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel)level).eventFinished()
						&& !Dungeon.deathCaveGululuEventDone){
					com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.settleFailedAttempt();
					Dungeon.hero.HP = Math.max( Dungeon.hero.HP, (Dungeon.hero.HT + 1) / 2 );
					level = Dungeon.newLevel();
				}
			} else {
				level = Dungeon.newLevel();
			}

			LevelTransition destTransition = level.getTransition(curTransition.destType);
			if (destTransition == null) destTransition = level.getTransition(null);
			curTransition = null;
			Dungeon.switchLevel( level, destTransition != null ? destTransition.cell() : -1 );
			//观察者模式·超级AI·战士（2026-10-31）：进入下一层恢复 6 + 25% 已损生命
			com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.onFloorEntered( Dungeon.hero );
			//试炼之地（2026-10-31）：换层重置虾哥祝福计时（BOSS 层则移除）。
			com.shatteredpixel.shatteredpixeldungeon.TrialMode.onFloorEntered( Dungeon.hero );
		}

	}

	//TODO atm falling always just increments depth by 1, do we eventually want to roll it into the transition system?
	private void fall() throws IOException {

		//最终之地：坍塌坑洞指定落层（31）；普通跳崖仍为 depth+1
		int destDepth = fallDestDepth > 0 ? fallDestDepth : Dungeon.depth + 1;
		fallDestDepth = 0;
		//试炼之地（2026-10-31）：跳崖落层钳制在 1~18，且不越过克苏鲁层。
		//2026-12-02：忽略关卡指定的 fallDestDepth —— 第 15 层古神层坍塌坑会返回主线 27，
		//沿用会让试炼从 15 层直接跳到第 18 层（跳过 16/17）。试炼一律按当前层 +1 连续落层。
		int destBranch = Dungeon.branch;
		if (TrialMode.active) {
			destDepth = TrialMode.fallDestination(Dungeon.depth);
			destBranch = TrialMode.TRIAL_BRANCH;
		}

		//回撤（只在真·新楼层授予）：坠落只有在"首次摔到比本局历史更深"时才算新楼层。
		//⚠ 与下楼同理，必须早于 Mob.holdAllies —— 快照才包含跨层盟友（宠物等）。
		UndoManager.onFloorTransition(
				destDepth > Dungeon.deepestFloorReached,
				destDepth, destBranch );

		Mob.holdAllies( Dungeon.level );

		Buff.affect( Dungeon.hero, Chasm.Falling.class );
		//换层返还：黑暗行走机器人吸取的最大生命值（HT 恢复，当前 HP 不增加）
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.VitalDrain.refundAll( Dungeon.hero );
		Dungeon.saveAll();

		Level level;
		Dungeon.depth = destDepth;
		Dungeon.branch = destBranch;
		if (Dungeon.levelHasBeenGenerated(Dungeon.depth, Dungeon.branch)) {
			level = Dungeon.loadLevel( GamesInProgress.curSlot );
		} else {
			level = Dungeon.newLevel();
		}

		//拟态怪假楼梯：落到下层初始口；其余坠落仍走原版随机重生格
		boolean toEntrance = fallToEntrance;
		fallToEntrance = false;
		int landingCell;
		if (toEntrance) {
			landingCell = level.entrance();
			if (landingCell <= 0) {
				LevelTransition entrance = level.getTransition(null);
				landingCell = entrance != null ? entrance.cell() : -1;
			}
		} else {
			landingCell = level.fallCell( fallIntoPit );
		}
		Dungeon.switchLevel( level, landingCell );
		//观察者模式·超级AI·战士（2026-10-31）：坠崖进入下一层同样恢复 6 + 25% 已损生命
		com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.onFloorEntered( Dungeon.hero );
		//试炼之地（2026-10-31）：坠崖换层同样重置虾哥祝福计时。
		com.shatteredpixel.shatteredpixeldungeon.TrialMode.onFloorEntered( Dungeon.hero );
	}

	private void ascend() throws IOException {
		//试炼之地（2026-10-31）：上楼层号钳制在 1~18，并锁回试炼分支。
		if (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active) {
			//与下楼同理：入口层号一律按“当前层 - 1”，不依赖关卡硬编码的 destDepth。
			curTransition.destDepth = stairDestinationDepth();
			curTransition.destBranch = com.shatteredpixel.shatteredpixeldungeon.TrialMode.TRIAL_BRANCH;
			if (curTransition.type == LevelTransition.Type.BRANCH_ENTRANCE) {
				curTransition.destType = LevelTransition.Type.REGULAR_EXIT;
			}
		}

		//【2026-10-16 修复】与下楼同理：支线往返照常携带跨层盟友，仅 Imp 金库（branch 1）例外（见 descend 处说明）。
		if (curTransition.destBranch != Dungeon.branch && Dungeon.depth >= 16 && Dungeon.depth <= 20
				&& (curTransition.destBranch == 1 || Dungeon.branch == 1)) {
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSlime.noteLeftBehindOnTransition();
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetBear.noteLeftBehindOnTransition();
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSnowEgg.noteLeftBehindOnTransition();
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetPiranhaPlant.noteLeftBehindOnTransition();
		} else {
			Mob.holdAllies(Dungeon.level);
		}
		//换层返还：黑暗行走机器人吸取的最大生命值（HT 恢复，当前 HP 不增加）
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.VitalDrain.refundAll( Dungeon.hero );
		Dungeon.saveAll();
		//回撤（只在真·新楼层授予）：上返不属于"首次下到更深楼层"，不授予机会（并作废旧回撤点）
		UndoManager.onFloorTransition( false, curTransition.destDepth, curTransition.destBranch );

		Level level;
		Dungeon.depth = curTransition.destDepth;
		Dungeon.branch = curTransition.destBranch;

		if (Dungeon.levelHasBeenGenerated(Dungeon.depth, Dungeon.branch)) {
			level = Dungeon.loadLevel( GamesInProgress.curSlot );
		} else {
			level = Dungeon.newLevel();
		}

		LevelTransition destTransition = level.getTransition(curTransition.destType);
		if (destTransition == null) destTransition = level.getTransition(null);
		curTransition = null;
		Dungeon.switchLevel( level, destTransition != null ? destTransition.cell() : -1 );
		//试炼之地（2026-10-31）：上楼换层重置虾哥祝福计时（回到普通层时重新挂上）。
		com.shatteredpixel.shatteredpixeldungeon.TrialMode.onFloorEntered( Dungeon.hero );
	}
	
	private void returnTo() throws IOException {


		Mob.holdAllies( Dungeon.level );
		//换层返还：黑暗行走机器人吸取的最大生命值（HT 恢复，当前 HP 不增加）
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.VitalDrain.refundAll( Dungeon.hero );
		Dungeon.saveAll();
		//试炼之地（2026-10-31）：所有 RETURN 类传送（消逝草/传送卷轴/诅咒法杖/罗伊德信标/
		//超能传送石/控制台等）一律锁回试炼分支，并吸附到 18 层路线上。
		//原版这些调用点大多把 returnBranch 写死 0；若在试炼局照搬，会落回 branch 0 的主线层，
		//触发主线事件并写入 Statistics.deepestFloor，破坏模式隔离。
		int destDepth = returnDepth;
		int destBranch = returnBranch;
		if (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active){
			destDepth = TrialMode.prevFloor(destDepth);
			destBranch = com.shatteredpixel.shatteredpixeldungeon.TrialMode.TRIAL_BRANCH;
		}
		//回撤（只在真·新楼层授予）：回返（传送回旧层）不属于"首次下到更深楼层"，不授予机会
		UndoManager.onFloorTransition( false, destDepth, destBranch );

		Level level;
		Dungeon.depth = destDepth;
		Dungeon.branch = destBranch;
		if (Dungeon.levelHasBeenGenerated(Dungeon.depth, Dungeon.branch)) {
			level = Dungeon.loadLevel( GamesInProgress.curSlot );
		} else {
			level = Dungeon.newLevel();
		}

		Dungeon.switchLevel( level, returnPos );
		//试炼之地（2026-10-31）：传送回到旧层同样重置虾哥祝福计时。
		com.shatteredpixel.shatteredpixeldungeon.TrialMode.onFloorEntered( Dungeon.hero );
	}
	
	private void restore() throws IOException {
		
		Mob.clearHeldAllies();

		GameLog.wipe();

		Dungeon.loadGame( GamesInProgress.curSlot );
		if (Dungeon.depth == -1) {
			Dungeon.depth = Statistics.deepestFloor;
			Dungeon.switchLevel( Dungeon.loadLevel( GamesInProgress.curSlot ), -1 );
		} else {
			Level level = Dungeon.loadLevel( GamesInProgress.curSlot );
			Dungeon.switchLevel( level, Dungeon.hero.pos );
		}
		//2026-11-10 旧档自愈：清理读档后残留的死亡敌人（旧档可能在死亡结算中途被保存），
		//并复位 Actor.suspended/current 与英雄的半截动作，避免一读档或一杀怪就定格。
		com.shatteredpixel.shatteredpixeldungeon.utils.SelfHeal.onLoadedFromSave( Dungeon.level );
	}
	
	private void resurrect() {
		
		Mob.holdAllies( Dungeon.level );

		//回撤（每层一次）：复活（安卡）作废回撤点 —— 否则可以"用安卡续命后回撤"，
		//把复活前那份带着未使用安卡的存档拿回来
		UndoManager.discardRestorePoint();

		Level level;
		if (Dungeon.level.locked) {
			ArrayList<Item> preservedItems = Dungeon.level.getItemsToPreserveFromSealedResurrect();

			Dungeon.hero.resurrect();
			level = Dungeon.newLevel();
			Dungeon.hero.pos = level.randomRespawnCell(Dungeon.hero);
			if (Dungeon.hero.pos == -1) Dungeon.hero.pos = level.entrance();

			for (Item i : preservedItems){
				int pos = level.randomRespawnCell(null);
				if (pos == -1) pos = level.entrance();
				level.drop(i, pos);
			}
			int pos = level.randomRespawnCell(null);
			if (pos == -1) pos = level.entrance();
			level.drop(new LostBackpack(), pos);

			//need to reset key replacement tracking as well
			if (Dungeon.hero.buff(SkeletonKey.KeyReplacementTracker.class) != null){
				Dungeon.hero.buff(SkeletonKey.KeyReplacementTracker.class).clearDepth();
			}

		} else {
			level = Dungeon.level;
			BArray.setFalse(level.heroFOV);
			BArray.setFalse(level.visited);
			BArray.setFalse(level.mapped);
			int invPos = Dungeon.hero.pos;
			int tries = 0;
			do {
				Dungeon.hero.pos = level.randomRespawnCell(Dungeon.hero);
				tries++;

			//prevents spawning on traps or plants, prefers farther locations first
			} while (level.traps.get(Dungeon.hero.pos) != null
					|| (level.plants.get(Dungeon.hero.pos) != null && tries < 500)
					|| level.trueDistance(invPos, Dungeon.hero.pos) <= 30 - (tries/10));

			//2026-11-18 崩溃修复：randomRespawnCell 在极端地图（可用空格极少/全被占）会返回 -1，
			//原实现直接 level.map[-1] → ArrayIndexOutOfBoundsException，复活流程整局崩溃。
			if (Dungeon.hero.pos == -1 || !level.insideMap(Dungeon.hero.pos)) {
				int fallback = level.insideMap(invPos) ? invPos : level.entrance();
				if (fallback == -1 || fallback >= level.length()) {
					for (int i = 0; i < level.length(); i++) {
						if (level.passable[i] && !level.solid[i]) {
							fallback = i;
							break;
						}
					}
				}
				if (fallback < 0 || fallback >= level.length()) fallback = 0;
				Dungeon.hero.pos = fallback;
			}

			//directly trample grass
			if (level.map[Dungeon.hero.pos] == Terrain.HIGH_GRASS || level.map[Dungeon.hero.pos] == Terrain.FURROWED_GRASS){
				level.map[Dungeon.hero.pos] = Terrain.GRASS;
			}
			Dungeon.hero.resurrect();
			level.drop(new LostBackpack(), invPos);
		}

		Notes.add(Notes.Landmark.LOST_PACK);

		Dungeon.switchLevel( level, Dungeon.hero.pos );
	}

	private void reset() throws IOException {
		
		Mob.holdAllies( Dungeon.level );

		SpecialRoom.resetPitRoom(Dungeon.depth+1);

		Level level = Dungeon.newLevel();
		Dungeon.switchLevel( level, level.entrance() );
	}

	/**
	 * 无尽循环（2026-10-25）：地图重置回第 1 层并重新生成全部楼层。
	 * 保留英雄/背包/天赋/统计/已领取奖励；清掉旧层存档与地图内状态。
	 * 由 WndEndlessChoice 的「继续」触发（Mode.ENDLESS_LOOP）。
	 */
	private void endlessLoop() throws IOException {

		//跨层宠物/随从先暂存，switchLevel 末尾会统一 restoreAllies
		Mob.holdAllies( Dungeon.level );

		//先记下旧层文件名，等新第 1 层生成并写盘成功后再删：
		//生成/保存中途异常时旧层档仍在，不会出现「game.dat 指向的层档已被删」而丢档。
		String folder = GamesInProgress.gameFolder( GamesInProgress.curSlot );
		ArrayList<String> oldDepthFiles = new ArrayList<>();
		for (String file : FileUtils.filesInDir(folder)){
			if (file.contains("depth")){
				oldDepthFiles.add(file);
			}
		}

		//清场：只清 Actor 与关卡对象，英雄实例本身保留（switchLevel 会重新放入新层）
		Dungeon.level = null;
		Actor.clear();

		Dungeon.depth = 1;
		Dungeon.branch = 0;
		Dungeon.generatedLevels.clear();

		//地图生成状态重置：掉落卡池/特殊房/秘密房/楼层掉落记录/拟态怪配额/回撤栈
		SpecialRoom.initForEndlessLoop();
		SecretRoom.initForRun();
		Generator.fullReset();
		Dungeon.LimitedDrops.reset();
		Dungeon.droppedItems = new SparseArray<>();
		Dungeon.mimicDoppelQuota = Random.Int(3);
		Dungeon.mimicDoppelPlaced = 0;
		Dungeon.deepestFloorReached = 0;
		//进层一次性效果（亡灵术士药水刷新等）按「上次生效层号」判定；循环后必须归零，
		//否则第二次循环回到第 1 层时层号与上次相同，效果不会触发。
		Dungeon.lastFloorGrantsDepth = 0;
		//回撤后 skipNextSaveAll 可能为 true；循环必须强制落盘，否则新第 1 层还没写盘就退出会丢档
		Dungeon.skipNextSaveAll = false;
		//旧层的恶魔生成器随地图一起丢弃，不会走 die() 递减计数；不归零会逐循环泄漏，
		//影响古神召唤类型、BOSS 挑战徽章与 BOSS 分数。
		Statistics.spawnersAlive = 0;
		//循环后地图全新生成，旧层的地标/钥匙/自定义标记全部失效
		Notes.reset();
		UndoManager.clear();

		//先 +1，保证第 1 层新生成的怪物立即按新循环的倍率成长
		Dungeon.endlessLoops++;

		//2026-11-16：清空“按楼层号记账”的局内状态（回收锻炉充能基准、福星/黑暗收割每层额度、
		//挺住每层上限、终极刷新/宠物饲料每层一次、超级饰品每层效果、骷髅钥匙按层统计等）。
		//必须在 depth 已回到 1、英雄仍在时执行；跨层累计值（总层数/永久生命等）由各类自行保留。
		com.shatteredpixel.shatteredpixeldungeon.EndlessLoopReset.onLoopStart( Dungeon.hero );

		//生成第 1 层并放回英雄（switchLevel 内部会 restoreAllies / observe / saveAll）
		Level level = Dungeon.newLevel();
		Dungeon.switchLevel( level, level.entrance() );

		//新第 1 层已写盘，再删旧层档；刚写入的 depth1.dat 保留
		String keep = GamesInProgress.depthFile( GamesInProgress.curSlot, 1, 0 );
		for (String file : oldDepthFiles){
			String path = folder + "/" + file;
			if (!path.equals(keep)){
				FileUtils.deleteFile(path);
			}
		}

		//发放护符放在成功切层之后：生成/保存失败时不会白给
		Dungeon.grantEndlessCharm();
	}
	
	@Override
	protected void onBackPressed() {
		//Do nothing
	}
}
