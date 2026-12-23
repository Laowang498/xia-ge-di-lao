package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorLoadout;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorUnlock;
import com.shatteredpixel.shatteredpixeldungeon.items.SpectatorMonsterItem;
import com.shatteredpixel.shatteredpixeldungeon.items.SpectatorTrapItem;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.SpectatorIcons;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.utils.RectF;

import java.util.List;

/**
 * 惊天大变（观察者防守）—— 配装界面（Loadout）。
 *
 * 玩家口径 2026-10-09：进地牢前，先按"解锁档"分别挑本局要带的怪物 / 陷阱。
 *   · 顶部四个档位选项卡：第 1 / 3 / 6 / 8 层（沿用现有解锁层）。
 *   · 上半＝背包（本档携带）；下半＝仓库（本档新解锁池）。
 *   · 点仓库格 → 放入背包；点背包格 → 收回仓库；长按看描述。
 *   · 右下角「开始」：四档全部达标才可用 → 存镜像 + 重建玩家背包 → 进**选职业**（HeroSelectScene）。
 *
 * 流程（玩家口径 2026-10-10 改）：主菜单「惊天大变」→ 存档界面 → 点「新游戏」→ **本界面** → 选职业 → 开局。
 * 续档**不经过本界面**（用存档里那套配装），所以不存在"新配的套装把旧存档背包改掉"的路径。
 * 仅观察者模式走这个场景，正常游玩零影响。
 * 自绘槽位而不用 InventorySlot —— 后者依赖 Dungeon.hero.belongings，此刻还没进游戏（hero 为 null）。
 */
public class SpectatorLoadoutScene extends PixelScene {

	/** 当前选中的档位下标。静态：seamlessResetScene 重建后保持。 */
	private static int currentTier = 0;

	private static final int COLS            = 6;
	private static final int SLOT            = 26;
	private static final int GAP             = 2;
	private static final int TAB_H           = 15;
	private static final int HEADER_H        = 12;
	private static final int BACKPACK_ROWS   = 2;   // 4 怪 + 最多 3 陷（陷阱大师加一格）= 7，一排装不下
	/**
	 * 仓库行数（2026-11-02 从 3 抬到 4）：通用陷阱现在每档都列，第 3 层档全解锁后是
	 * 15 怪 + 7 陷 = 22 格，3 行 18 格会画到面板外；4 行 24 格刚好装下。
	 */
	private static final int WAREHOUSE_ROWS  = 4;

	// ── 手机适配（2026-10-10）────────────────────────────────
	//面板基准宽 174、基准高约 233，是按桌面宽屏定的；手机竖屏的可用虚拟宽度最低可能只有 ~150，
	//照原尺寸画会横向溢出（左右被切，参见玩家截图）。所以 create() 里按「可用宽高」算一个
	//整体缩放 s，格子 / 行距 / 页签 / 字号一起等比缩小到放得下；宽屏上 s=1，画面与原来一致。
	private static float s = 1f;
	/** 缩放后的格子边长 / 行距 / 页签高 / 栏头高（create 里算；Slot 这类静态内部类也读它） */
	private static int slotPx = SLOT, gapPx = GAP, tabHPx = TAB_H, headerHPx = HEADER_H;

	/** 字号缩放：中文最小 6px（再小就看不清了） */
	private static int font( int base ){
		return Math.max( 6, Math.round( base * s ) );
	}

	/** 「开始」按钮与内容高度里那 20px 行高 */
	private static int startH(){
		return Math.max( 14, Math.round( 20 * s ) );
	}

	private static final int BG_SLOT      = 0xFF3A3A3E;
	private static final int BG_SELECTED  = 0xFF3E5A78;
	private static final int LINE         = 0xFF565258;

	@Override
	public void create() {
		super.create();

		int w = Camera.main.width;
		int h = Camera.main.height;
		RectF insets = getCommonInsets();

		add( new TitleBackground( w, h ) );

		w -= insets.left + insets.right;
		h -= insets.top + insets.bottom;

		//返回键 / 右上角 X：回**存档界面**（玩家口径 2026-10-10 —— 配装现在是「新建档」的子步骤，
		//上一屏是 StartScene，不再是主菜单）。ExitButton 默认跳 TitleScene，这里覆盖掉。
		ExitButton btnExit = new ExitButton(){
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade( StartScene.class );
			}
		};
		btnExit.setPos( insets.left + w - btnExit.width(), insets.top );
		add( btnExit );

		// ---- 整体缩放：先量「原尺寸下要多大」，再等比缩到可用宽高里 ----
		int baseGridW  = COLS * SLOT + (COLS - 1) * GAP;
		int basePanelW = baseGridW + 8;
		int baseContentH = 12 + 10 + 4 + TAB_H + 4
				+ (HEADER_H + BACKPACK_ROWS * SLOT + (BACKPACK_ROWS - 1) * GAP + 6)
				+ 6 + 10 + 4
				+ (HEADER_H + WAREHOUSE_ROWS * SLOT + (WAREHOUSE_ROWS - 1) * GAP + 6)
				+ 8 + 10 + 6 + 20;
		s = Math.min( 1f, Math.min( (w - 4) / (float)basePanelW, (h - 2) / (float)baseContentH ) );
		s = Math.max( s, 0.4f );   // 兜底：极端窄屏也别算出 0 尺寸
		//格子边长用 floor：宁可少 1px，也别因为四舍五入把面板撑出屏幕
		slotPx    = Math.max( 12, (int)Math.floor( SLOT * s ) );
		gapPx     = Math.max( 1,  Math.round( GAP * s ) );
		tabHPx    = Math.max( 10, Math.round( TAB_H * s ) );
		headerHPx = Math.max( 8,  Math.round( HEADER_H * s ) );

		int gridW  = COLS * slotPx + (COLS - 1) * gapPx;
		int panelW = gridW + 8;

		int contentH = 12 + 10 + 4 + tabHPx + 4
				+ (headerHPx + BACKPACK_ROWS * slotPx + (BACKPACK_ROWS - 1) * gapPx + 6)
				+ 6 + 10 + 4
				+ (headerHPx + WAREHOUSE_ROWS * slotPx + (WAREHOUSE_ROWS - 1) * gapPx + 6)
				+ 8 + 10 + 6 + startH();

		float left = insets.left + (w - panelW) / 2f;
		float y = insets.top + Math.max( 4, (h - contentH) / 2f );

		// ---- 标题 ----
		RenderedTextBlock title = PixelScene.renderTextBlock( "惊天大变 · 配装", font(9) );
		title.hardlight( Window.TITLE_COLOR );
		title.setPos( left + (panelW - title.width()) / 2f, y );
		align( title );
		add( title );
		y = title.bottom() + 2;

		RenderedTextBlock sub = PixelScene.renderTextBlock(
				"每档：怪 " + SpectatorLoadout.MIN_MOBS + "~" + SpectatorLoadout.MAX_MOBS
						+ " 个、陷 " + SpectatorLoadout.MIN_TRAPS + "~" + SpectatorLoadout.maxTraps() + " 个", font(7) );
		sub.maxWidth( panelW );
		sub.setPos( left + (panelW - sub.width()) / 2f, y );
		align( sub );
		add( sub );
		y = sub.bottom() + 4;

		// ---- 档位选项卡 ----
		float tabW = panelW / (float)SpectatorLoadout.TIERS.length;
		for (int i = 0; i < SpectatorLoadout.TIERS.length; i++) {
			final int ti = i;
			boolean ok = SpectatorLoadout.tierOk( ti );
			StyledButton tab = new StyledButton(
					i == currentTier ? Chrome.Type.RED_BUTTON : Chrome.Type.GREY_BUTTON,
					"第" + SpectatorLoadout.TIERS[i] + "层" + (ok ? "" : "!"), font(7) ) {
				@Override
				protected void onClick() {
					currentTier = ti;
					ShatteredPixelDungeon.seamlessResetScene();
				}
			};
			if (!ok) tab.textColor( 0xFF8A6A6A );
			tab.setRect( left + i * tabW + (i > 0 ? 1 : 0), y, tabW - 1, tabHPx );
			add( tab );
		}
		y += tabHPx + 4;

		// ---- 上半：背包（本档携带）----
		int backpackH = headerHPx + BACKPACK_ROWS * slotPx + (BACKPACK_ROWS - 1) * gapPx + 6;
		panel( left, y, panelW, backpackH );

		// 背包格与仓库格共用这两份目录（顺序 = 目录顺序，便于对照）
		List<SpectatorMonsterItem> tierMobs = SpectatorLoadout.mobsForTier( currentTier );
		List<SpectatorTrapItem> tierTraps = SpectatorLoadout.trapsForTier( currentTier );

		int mc = SpectatorLoadout.mobCount( currentTier );
		int tc = SpectatorLoadout.trapCount( currentTier );
		//第 6 层档没有新解锁陷阱：上限显示 0（不是 2），免得"陷 0/2"看着像还能再加。
		int tMax = tierTraps.isEmpty() ? 0 : SpectatorLoadout.maxTraps();
		header( left, y, panelW, "背包（本档携带）", "怪 " + mc + "/" + SpectatorLoadout.MAX_MOBS
				+ " · 陷 " + tc + "/" + tMax,
				SpectatorLoadout.tierOk( currentTier ) ? 0xFF78E678 : 0xFFE6A068 );

		float gx = left + 4;
		float gy = y + headerHPx;

		int slotIdx = 0;
		for (final SpectatorMonsterItem it : tierMobs) {
			if (!SpectatorLoadout.isSelMob( currentTier, it )) continue;
			int col = slotIdx % COLS, row = slotIdx / COLS;
			add( new Slot( SpectatorIcons.monsterIcon( it ), Integer.toString( it.cost ), true,
					new Runnable() { public void run() {
						SpectatorLoadout.removeMob( currentTier, it );
						SpectatorLoadout.mirror();
						ShatteredPixelDungeon.seamlessResetScene();
					} },
					infoRunner( it ), gx + col * (slotPx + gapPx), gy + row * (slotPx + gapPx) ) );
			slotIdx++;
		}
		for (final SpectatorTrapItem it : tierTraps) {
			if (!SpectatorLoadout.isSelTrap( currentTier, it )) continue;
			int col = slotIdx % COLS, row = slotIdx / COLS;
			add( new Slot( SpectatorIcons.trapIcon( it ), Integer.toString( it.cost ), true,
					new Runnable() { public void run() {
						SpectatorLoadout.removeTrap( currentTier, it );
						SpectatorLoadout.mirror();
						ShatteredPixelDungeon.seamlessResetScene();
					} },
					infoRunner( it ), gx + col * (slotPx + gapPx), gy + row * (slotPx + gapPx) ) );
			slotIdx++;
		}
		// 空格（补满一排，视觉稳定）
		for (int i = slotIdx; i < COLS * BACKPACK_ROWS; i++) {
			int col = i % COLS, row = i / COLS;
			empty( gx + col * (slotPx + gapPx), gy + row * (slotPx + gapPx) );
		}
		y += backpackH + 6;

		// ---- 提示 ----
		RenderedTextBlock tip = PixelScene.renderTextBlock(
				"点仓库格放入背包 · 点背包格收回 · 长按看描述", font(6) );
		tip.maxWidth( panelW );
		tip.hardlight( 0x9AB0C8 );
		tip.setPos( left + (panelW - tip.width()) / 2f, y );
		align( tip );
		add( tip );
		y = tip.bottom() + 4;

		// ---- 下半：仓库（本档可选池）----
		//玩家口径 2026-10-10：未解锁的**完全不显示**（原先压暗+锁角标）。
		//2026-11-02：通用陷阱在每一档都列出，标题从「新解锁」改成「可选」。
		int warehouseH = headerHPx + WAREHOUSE_ROWS * slotPx + (WAREHOUSE_ROWS - 1) * gapPx + 6;
		panel( left, y, panelW, warehouseH );

		int wMobs = 0, wTraps = 0;
		for (SpectatorMonsterItem m : tierMobs) if (SpectatorUnlock.isUnlocked( m.mob )) wMobs++;
		for (SpectatorTrapItem t : tierTraps) if (SpectatorUnlock.isUnlocked( t.trap )) wTraps++;
		header( left, y, panelW, "仓库（第" + SpectatorLoadout.TIERS[currentTier] + "层可选）",
				"怪 " + wMobs + " 种 · 陷 " + wTraps + " 种", 0xFF9AB0C8 );

		gy = y + HEADER_H;
		int wi = 0;
		for (final SpectatorMonsterItem it : tierMobs) {
			if (!SpectatorUnlock.isUnlocked( it.mob )) continue;   //未解锁：整格不画
			boolean sel = SpectatorLoadout.isSelMob( currentTier, it );
			int col = wi % COLS, row = wi / COLS;
			Image mIcon = SpectatorIcons.monsterIcon( it );
			add( new Slot( mIcon, Integer.toString( it.cost ), sel,
					new Runnable() { public void run() {
						if (!SpectatorLoadout.addMob( currentTier, it )) {
							GLog.i( "本档怪物已满（最多 " + SpectatorLoadout.MAX_MOBS + " 个）" );
							return;
						}
						SpectatorLoadout.mirror();
						ShatteredPixelDungeon.seamlessResetScene();
					} },
					infoRunner( it ), gx + col * (slotPx + gapPx), gy + row * (slotPx + gapPx) ) );
			wi++;
		}
		for (final SpectatorTrapItem it : tierTraps) {
			if (!SpectatorUnlock.isUnlocked( it.trap )) continue;  //未解锁：整格不画
			boolean sel = SpectatorLoadout.isSelTrap( currentTier, it );
			int col = wi % COLS, row = wi / COLS;
			Image tIcon = SpectatorIcons.trapIcon( it );
			add( new Slot( tIcon, Integer.toString( it.cost ), sel,
					new Runnable() { public void run() {
						if (!SpectatorLoadout.addTrap( currentTier, it )) {
							GLog.i( "本档陷阱已满（最多 " + SpectatorLoadout.maxTraps() + " 个）" );
							return;
						}
						SpectatorLoadout.mirror();
						ShatteredPixelDungeon.seamlessResetScene();
					} },
					infoRunner( it ), gx + col * (slotPx + gapPx), gy + row * (slotPx + gapPx) ) );
			wi++;
		}
		for (int i = wi; i < COLS * WAREHOUSE_ROWS; i++) {
			int col = i % COLS, row = i / COLS;
			empty( gx + col * (slotPx + gapPx), gy + row * (slotPx + gapPx) );
		}
		y += warehouseH + 8;

		// ---- 门槛提示 + 开始 ----
		boolean allOk = SpectatorLoadout.allOk();
		RenderedTextBlock gate;
		if (allOk) {
			gate = PixelScene.renderTextBlock( "四档全部达标，可以开始", font(7) );
			gate.hardlight( 0x78E678 );
		} else {
			gate = PixelScene.renderTextBlock( "未达标：" + firstShortfall(), font(7) );
			gate.hardlight( 0xE6886A );
		}
		gate.maxWidth( panelW );
		gate.setPos( left + (panelW - gate.width()) / 2f, y );
		align( gate );
		add( gate );
		y = gate.bottom() + 6;

		int startW = Math.min( 96, panelW );
		StyledButton start = new StyledButton( Chrome.Type.RED_BUTTON, "开始", font(9) ) {
			@Override
			protected void onClick() {
				if (!SpectatorLoadout.allOk()) {
					GLog.i( "还没达标：" + firstShortfall() );
					return;
				}
				SpectatorLoadout.mirror();
				com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.rebuildPlayerBag();
				//配完装 → **选职业**（玩家口径 2026-10-10：配装是新建档流程里，选职业之前的一步）
				ShatteredPixelDungeon.switchNoFade( HeroSelectScene.class );
			}
		};
		if (!allOk) {
			start.textColor( 0x8A8A8A );
			start.active = false;     // 未达标：禁用（+ 上方提示说明还差多少）
		}
		start.setRect( left + panelW - startW, y, startW, startH() );
		add( start );

		fadeIn();

		//自动跑局：达标就直接进选职业（等价于点「开始」）；没达标就停在配装界面等你手动配。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.autoRunActive()) {
			if (allOk) {
				SpectatorLoadout.mirror();
				com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.rebuildPlayerBag();
				ShatteredPixelDungeon.switchNoFade( HeroSelectScene.class );
			} else {
				GLog.i( "自动跑局：配装未达标，停在配装界面，请手动配好再开始" );
			}
		}
	}

	@Override
	protected void onBackPressed() {
		// 返回**存档界面**（玩家口径 2026-10-10：配装是新建档的子步骤，上一屏是 StartScene）。
		// 模式不会因此退出：active 仍为 true，StartScene 照样只列第 99 槽；回主菜单才复位。
		ShatteredPixelDungeon.switchNoFade( StartScene.class );
	}

	// ── 内部绘制工具 ────────────────────────────────────────────

	private static Runnable infoRunner( final com.shatteredpixel.shatteredpixeldungeon.items.Item it ) {
		return new Runnable() {
			public void run() {
				ShatteredPixelDungeon.scene().addToFront( new WndInfoItem( it ) );
			}
		};
	}

	private static String firstShortfall() {
		for (int i = 0; i < SpectatorLoadout.TIERS.length; i++) {
			if (!SpectatorLoadout.tierOk( i )) {
				return "第 " + SpectatorLoadout.TIERS[i] + " 层还差 " + SpectatorLoadout.shortfall( i );
			}
		}
		return "";
	}

	private void panel( float x, float y, int w, int h ) {
		ColorBlock p = new ColorBlock( w, h, 0xFF222024 );
		p.x = x; p.y = y;
		add( p );
		ColorBlock edge = new ColorBlock( w, 1, LINE );
		edge.x = x; edge.y = y + h - 1;
		add( edge );
	}

	private void header( float x, float y, float w, String leftText, String rightText, int rightColor ) {
		RenderedTextBlock l = PixelScene.renderTextBlock( leftText, font(7) );
		l.hardlight( Window.TITLE_COLOR );
		l.setPos( x + 3, y + 2 );
		align( l );
		add( l );

		RenderedTextBlock r = PixelScene.renderTextBlock( rightText, font(6) );
		r.hardlight( rightColor );
		r.setPos( x + w - 3 - r.width(), y + 3 );
		align( r );
		add( r );
	}

	private void empty( float x, float y ) {
		ColorBlock bg = new ColorBlock( slotPx, slotPx, BG_SLOT );
		bg.x = x; bg.y = y;
		add( bg );
	}

	/** 自绘槽位：深灰底 + 图标 + 右下能耗数字；选中时底偏蓝。 */
	private static class Slot extends Button {
		private final Image icon;
		private final Runnable click;
		private final Runnable onLong;

		private ColorBlock bg;
		private RenderedTextBlock num;

		Slot( Image icon, String badge, boolean highlight, Runnable click, Runnable onLong,
				float x, float y ) {
			// ⚠️子节点不能建在 createChildren() 里：noosa 的 Component 构造器会先调 createChildren()，
			// 那时本类字段还没赋值 —— icon/badge 全是 null，图标会被 if (icon != null) 直接跳过，
			// 界面上就是一排空格子（本次实测踩到的坑）。统一在 super() 跑完后的这里显式创建。
			this.icon = icon;
			this.click = click;
			this.onLong = onLong;

			bg = new ColorBlock( slotPx, slotPx, highlight ? BG_SELECTED : BG_SLOT );
			add( bg );
			if (icon != null) add( icon );
			if (badge != null && !badge.isEmpty()) {
				num = PixelScene.renderTextBlock( badge, font(6) );
				num.hardlight( 0xFFFFFF );
				add( num );
			}

			setRect( x, y, slotPx, slotPx );
		}

		@Override
		protected void layout() {
			super.layout();
			bg.size( width, height );
			bg.x = x; bg.y = y;
			if (icon != null) {
				icon.x = x + (width - icon.width) / 2f;
				icon.y = y + (height - icon.height) / 2f;
				PixelScene.align( icon );
			}
			if (num != null) {
				num.setPos( x + width - num.width() - 1, y + height - num.height() );
				PixelScene.align( num );
			}
		}

		@Override
		protected void onClick() {
			if (click != null) click.run();
		}

		@Override
		protected boolean onLongClick() {
			if (onLong != null) { onLong.run(); return true; }
			return false;
		}
	}
}