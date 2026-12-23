package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.noosa.ui.Component;

/**
 * 惊天大变（观察者防守）—— 右上角控制条。
 * 只在 SpectatorMode.active 时由 GameScene 挂上；正常游玩根本不会 new 这个类。
 *
 * 暂停/继续游戏：暂停把整个游戏停住（GameScene 把 Actor.suspended 打开），两个按钮只切显隐，不改文案。
 * 下一回合：放行一次，AI 替英雄走一回合；不按的话世界就一直停在你的回合上。
 */
public class SpectatorControls extends Component {

	private static final int BTN_HEIGHT = 16;
	private static final int BTN_WIDTH  = 52;
	private static final int GAP        = 1;

	private StyledButton btnPause;
	private StyledButton btnResume;
	private StyledButton btnStep;
	private StyledButton btnCenter;
	private StyledButton btnLog;

	@Override
	protected void createChildren() {
		btnPause = new StyledButton(Chrome.Type.GREY_BUTTON, Messages.get(this, "pause")){
			@Override
			protected void onClick() {
				SpectatorMode.togglePause();
			}
		};
		add(btnPause);

		btnResume = new StyledButton(Chrome.Type.GREY_BUTTON, Messages.get(this, "resume")){
			@Override
			protected void onClick() {
				SpectatorMode.togglePause();
			}
		};
		add(btnResume);

		btnStep = new StyledButton(Chrome.Type.RED_BUTTON, Messages.get(this, "step")){
			@Override
			protected void onClick() {
				SpectatorMode.givePermit();
			}
		};
		add(btnStep);

		//拖开镜头看别处之后，点这个把镜头拉回英雄
		btnCenter = new StyledButton(Chrome.Type.GREY_BUTTON, Messages.get(this, "center")){
			@Override
			protected void onClick() {
				SpectatorMode.recenter();
			}
		};
		add(btnCenter);

		//日志开关（玩家 2026-10-07 排查「间歇性卡顿」）：这个模式下 AI 每回合十几行 AIDIAG
		//全走同步落盘（DeviceCompat.log = logcat + 外置存储 write+flush），默认关。
		//按钮文字标的是「点它会干什么」，跟上面几个按钮一个写法；开了能当场对照卡不卡。
		btnLog = new StyledButton(Chrome.Type.GREY_BUTTON, logLabel()){
			@Override
			protected void onClick() {
				//开日志会在手机上新建一份「本存档专属」日志文档并实时写（见 SpectatorMode.toggleDebugLog）
				SpectatorMode.toggleDebugLog();
				text( logLabel() );
			}
		};
		add(btnLog);

		setSize(BTN_WIDTH, BTN_HEIGHT * 4 + GAP * 3);
	}

	/** 「点它会发生什么」：关着 → 开日志；开着 → 关日志。 */
	private static String logLabel(){
		return Messages.get( SpectatorControls.class, SpectatorMode.debugLog ? "log_off" : "log_on" );
	}

	@Override
	protected void layout() {
		btnPause.setRect(x, y, BTN_WIDTH, BTN_HEIGHT);
		btnResume.setRect(x, y, BTN_WIDTH, BTN_HEIGHT);
		btnStep.setRect(x, btnPause.bottom() + GAP, BTN_WIDTH, BTN_HEIGHT);
		btnCenter.setRect(x, btnStep.bottom() + GAP, BTN_WIDTH, BTN_HEIGHT);
		btnLog.setRect(x, btnCenter.bottom() + GAP, BTN_WIDTH, BTN_HEIGHT);
		height = btnLog.bottom() - y;
	}

	@Override
	public void update() {
		super.update();
		boolean paused = SpectatorMode.paused();
		btnPause.visible = !paused;
		btnResume.visible = paused;
	}
}
