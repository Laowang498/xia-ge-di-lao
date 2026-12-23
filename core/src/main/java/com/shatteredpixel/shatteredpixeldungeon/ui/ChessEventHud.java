package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.ChessClassBonus;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTitledMessage;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.ui.Component;

/**
 * 死亡洞窟·地牢对弈 & 地牢之弈独立模式专用左下 HUD（2026-12-10 界面优化）。
 *
 * 为金币、波次/阶段、连胜/连败、幽魂法师血量与操作提示增加半透明面板底框，
 * 避免裸字叠在棋盘地板或特效上难以辨认。
 */
public class ChessEventHud extends Component {

	private static final int PAD_X = 5;
	private static final int PAD_Y = 4;

	private NinePatch bg;
	private ColorBlock divider;
	private RenderedTextBlock gold;
	private RenderedTextBlock waveLabel;
	private RenderedTextBlock streakLabel;
	private RenderedTextBlock wizard;
	private RenderedTextBlock classBonusLabel;
	private Button classBonusBtn;
	private RenderedTextBlock hint;

	private String lastGold = "";
	private String lastWave = "";
	private String lastStreak = "";
	private String lastWizard = "";
	private String lastClassBonus = "";
	private String lastHint = "";
	private boolean needsRelayout = true;

	/** 金币滚动显示值：获得时逐渐追到真实金币，支出时立即同步。 */
	private int shownGold = -1;
	private float goldCarry = 0f;

	@Override
	protected void createChildren(){
		bg = Chrome.get( Chrome.Type.TOAST_TR );
		bg.alpha( 0.86f );
		add( bg );

		gold = PixelScene.renderTextBlock( 8 );
		gold.hardlight( 0xFFD700 );
		add( gold );

		waveLabel = PixelScene.renderTextBlock( 7 );
		waveLabel.hardlight( 0xCFE3F4 );
		add( waveLabel );

		streakLabel = PixelScene.renderTextBlock( 6 );
		add( streakLabel );

		wizard = PixelScene.renderTextBlock( 7 );
		wizard.hardlight( 0xC8A2FF );
		add( wizard );

		classBonusLabel = PixelScene.renderTextBlock( 6 );
		classBonusLabel.hardlight( 0x8CE6FF );
		classBonusLabel.maxWidth( 148 );
		classBonusLabel.visible = false;
		add( classBonusLabel );

		classBonusBtn = new Button(){
			@Override
			protected void onClick(){
				if (ChessClassBonus.active()){
					GameScene.show( new WndTitledMessage(
							Icons.get( Icons.INFO ),
							ChessClassBonus.detailTitle(),
							ChessClassBonus.detailBody() ) );
				}
			}
		};
		classBonusBtn.visible = classBonusBtn.active = false;
		add( classBonusBtn );

		divider = new ColorBlock( 1, 1, 0x6688A0B8 );
		add( divider );

		hint = PixelScene.renderTextBlock( 6 );
		hint.hardlight( 0xB4C8DC );
		hint.maxWidth( 146 );
		add( hint );
	}

	@Override
	protected void layout(){
		relayoutPanel();
		super.layout();
	}

	private void relayoutPanel(){
		float innerLeft = x + PAD_X;
		float cy = y + PAD_Y;

		gold.setPos( innerLeft, cy );
		PixelScene.align( gold );

		float topRowW = gold.width();
		if (streakLabel.visible){
			streakLabel.setPos( gold.right() + 6, cy + Math.max( 0f, (gold.height() - streakLabel.height()) / 2f ) );
			PixelScene.align( streakLabel );
			topRowW = streakLabel.right() - innerLeft;
		}
		cy = gold.bottom() + 3;

		waveLabel.setPos( innerLeft, cy );
		PixelScene.align( waveLabel );
		float maxW = Math.max( topRowW, waveLabel.width() );
		cy = waveLabel.bottom() + 2;

		if (wizard.visible){
			wizard.setPos( innerLeft, cy );
			PixelScene.align( wizard );
			maxW = Math.max( maxW, wizard.width() );
			cy = wizard.bottom() + 3;
		} else if (classBonusLabel.visible){
			classBonusLabel.setPos( innerLeft, cy );
			PixelScene.align( classBonusLabel );
			maxW = Math.max( maxW, classBonusLabel.width() );
			classBonusBtn.setRect( innerLeft - 2, cy - 1, Math.max( classBonusLabel.width() + 4, 86f ), classBonusLabel.height() + 2 );
			cy = classBonusLabel.bottom() + 3;
		} else {
			cy += 1;
		}

		divider.visible = hint.visible;
		if (hint.visible){
			divider.x = innerLeft;
			divider.y = cy;
			cy += 3;
			hint.setPos( innerLeft, cy );
			PixelScene.align( hint );
			maxW = Math.max( maxW, hint.width() );
			cy = hint.bottom();
		}

		float panelW = Math.min( Math.max( 96f, maxW + PAD_X * 2 ), width > 0 ? width : 160f );
		float panelH = Math.max( 24f, (cy - y) + PAD_Y );
		if (classBonusLabel.visible){
			classBonusBtn.setRect( innerLeft - 2, classBonusLabel.top() - 1,
					Math.min( panelW - PAD_X, Math.max( classBonusLabel.width() + 4, 86f ) ),
					classBonusLabel.height() + 2 );
		}
		if (divider.visible){
			divider.size( panelW - PAD_X * 2, 1 );
		}
		bg.x = x;
		bg.y = y;
		bg.size( panelW, panelH );
		PixelScene.align( bg );
		needsRelayout = false;
	}

	@Override
	public void update(){
		super.update();

		//开场剧情兜底：关卡创建期的定时投递会被 Actor.init 清空，投递丢失时在这里重新拉起
		DungeonChessEventController.ensureStoryFlow();
		DungeonChessEventController.tickRunClock( Game.elapsed );
		com.shatteredpixel.shatteredpixeldungeon.debug.ChessDebugDriver.update();

		DungeonChessEventController.Phase phase = DungeonChessEventController.phase();
		boolean on = ChessEventLevel.active()
				&& phase != DungeonChessEventController.Phase.STORY
				&& phase != DungeonChessEventController.Phase.FINISHED;
		visible = on;
		if (!on){
			classBonusBtn.visible = classBonusBtn.active = false;
			return;
		}

		//2026-12-07：获得金币时数字逐渐上涨；购买/刷新等支出立即下降。
		int targetGold = Dungeon.gold;
		if (shownGold < 0){
			shownGold = targetGold;
		} else if (targetGold < shownGold){
			shownGold = targetGold;
			goldCarry = 0f;
		} else if (targetGold > shownGold){
			goldCarry += Game.elapsed * Math.max( 12f, (targetGold - shownGold) * 1.5f );
			int step = (int)goldCarry;
			if (step > 0){
				shownGold = Math.min( targetGold, shownGold + step );
				goldCarry -= step;
			}
		}

		String g = "金币 " + shownGold;
		if (!g.equals( lastGold )){
			lastGold = g;
			gold.text( g );
			needsRelayout = true;
		}

		int curWave = DungeonChessEventController.wave();
		int maxWaves = DungeonChessEventController.maxWaves();
		String w;
		if (DungeonChessEventController.standalone()){
			int stage = Math.min( 5, Math.max( 1, (Math.max( 1, curWave ) - 1) / 10 + 1 ) );
			w = "波次 " + curWave + "/" + maxWaves + " · 第" + stage + "阶段";
		} else {
			w = "波次 " + curWave + "/" + maxWaves;
		}
		if (!w.equals( lastWave )){
			lastWave = w;
			waveLabel.text( w );
			needsRelayout = true;
		}

		int ws = DungeonChessEventController.winStreak();
		int ls = DungeonChessEventController.loseStreak();
		String st = "";
		if (ws >= 2){
			st = "连胜 " + ws;
		} else if (ls >= 2){
			st = "连败 " + ls;
		}
		if (!st.equals( lastStreak )){
			lastStreak = st;
			streakLabel.visible = !st.isEmpty();
			if (streakLabel.visible){
				streakLabel.text( st );
				streakLabel.hardlight( ws >= 2 ? 0x7CFF96 : 0xFF9A66 );
			}
			needsRelayout = true;
		}

		String gh = DungeonChessEventController.standalone()
				? ""
				: ("幽魂法师 " + DungeonChessEventController.ghostHp());
		if (!gh.equals( lastWizard )){
			lastWizard = gh;
			wizard.text( gh );
			wizard.visible = !gh.isEmpty();
			needsRelayout = true;
		}

		String cb = ChessClassBonus.active() ? ChessClassBonus.hudLine() : "";
		boolean cbHighlight = ChessClassBonus.hasFreeRefreshAll() || ChessClassBonus.freeRefreshSlot() >= 0;
		if (!cb.equals( lastClassBonus )){
			lastClassBonus = cb;
			classBonusLabel.visible = !cb.isEmpty();
			classBonusBtn.visible = classBonusBtn.active = classBonusLabel.visible;
			if (classBonusLabel.visible){
				classBonusLabel.text( cb );
				classBonusLabel.hardlight( cbHighlight ? 0x7CFF96 : 0x8CE6FF );
			}
			needsRelayout = true;
		} else if (classBonusLabel.visible){
			classBonusLabel.hardlight( cbHighlight ? 0x7CFF96 : 0x8CE6FF );
		}

		boolean shopPhase = phase == DungeonChessEventController.Phase.SHOP;
		boolean battlePhase = phase == DungeonChessEventController.Phase.BATTLE;
		boolean showHint = shopPhase || battlePhase;
		if (hint.visible != showHint){
			hint.visible = showHint;
			needsRelayout = true;
		}
		if (shopPhase){
			com.shatteredpixel.shatteredpixeldungeon.ChessUnitMob sel =
					DungeonChessEventController.selectedUnit();
			String h;
			if (DungeonChessEventController.gearTargeting()){
				h = "点击己方棋子装入 " + DungeonChessEventController.pendingGearName();
			} else if (sel == null || sel.unit == null){
				h = "点商店购怪 · 点水线开战 · 右上查图鉴";
			} else {
				h = "已选 " + sel.unit.name() + " · 点红方空格布阵";
			}
			if (!h.equals( lastHint )){
				lastHint = h;
				hint.text( h );
				needsRelayout = true;
			}
		} else if (battlePhase){
			String h = "自动战斗进行中…";
			if (!h.equals( lastHint )){
				lastHint = h;
				hint.text( h );
				needsRelayout = true;
			}
		}

		if (needsRelayout){
			relayoutPanel();
		}
	}
}
