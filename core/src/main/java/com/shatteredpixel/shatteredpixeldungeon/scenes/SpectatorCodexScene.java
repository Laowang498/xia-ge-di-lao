package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorLoadout;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorTier;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorUnlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.SpectatorMonsterItem;
import com.shatteredpixel.shatteredpixeldungeon.items.SpectatorTrapItem;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollingGridPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.SpectatorIcons;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndJournalItem;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Image;
import com.watabou.utils.Random;
import com.watabou.utils.RectF;
import com.watabou.utils.Reflection;

/**
 * 惊天大变（观察者防守）—— 模式专属图鉴（玩家口径 2026-10-10）。
 *
 * 「新增独立图鉴区别于主图鉴，整体界面复刻已有图鉴，该图鉴只记录该模式的怪物和陷阱详细数值和描述」：
 *   · 只收录 SpectatorLoadout 目录里的 27 怪 + 5 陷阱，与主图鉴（WndJournal）互不影响；
 *   · 顶部五个品级分类按钮（普通/优秀/精品/史诗/传说，含 已解锁/总数 计数）；
 *   · 网格复刻 CatalogTab 样式（ScrollingGridPane + GridItem），点格子弹 WndJournalItem 详情；
 *   · 未解锁条目**完全不显示**（Q5 口径，与配装界面一致）。
 *
 * 单位详情 = 生命(含放置附加)/伤害区间/防御区间/命中/闪避/速度 + 放置元数据 + mob.description()；
 * 陷阱详情 = 能耗/解锁层/放置时间/冷却 + trap.desc()。
 * 区间取值与灵视面板（WndInfoMob.rollRange）同源：displayXxxRange → Random 区间捕获 → {0,0} 兜底。
 */
public class SpectatorCodexScene extends PixelScene {

	/** 当前选中品级（静态：seamlessResetScene 重建后保持）。 */
	private static int currentTier = 0;

	private static final int BTN_H = 18;

	@Override
	public void create() {
		super.create();

		int w = Camera.main.width;
		int h = Camera.main.height;
		RectF insets = getCommonInsets();

		add( new TitleBackground( w, h ) );

		w -= insets.left + insets.right;
		h -= insets.top + insets.bottom;

		ExitButton btnExit = new ExitButton(){
			@Override
			protected void onClick() {
				goBack();
			}
		};
		btnExit.setPos( insets.left + w - btnExit.width(), insets.top );
		add( btnExit );

		RenderedTextBlock title = PixelScene.renderTextBlock(
				"惊天大变 · 图鉴", 9 );
		title.hardlight( Window.TITLE_COLOR );
		title.setPos( insets.left + (w - title.width()) / 2f, insets.top + 4 );
		align( title );
		add( title );

		RenderedTextBlock sub = PixelScene.renderTextBlock( "只收录本模式的单位与陷阱 · 点格看详细数值", 7 );
		sub.hardlight( 0x9AB0C8 );
		sub.setPos( insets.left + (w - sub.width()) / 2f, title.bottom() + 2 );
		align( sub );
		add( sub );

		// ---- 品级分类按钮（五个，含计数；无条目的品级灰显） ----
		float btnW = (Math.min( w, PixelScene.MIN_WIDTH_L ) ) / SpectatorTier.values().length - 1;
		float by = sub.bottom() + 4;
		float bx = insets.left + (w - (btnW + 1) * SpectatorTier.values().length) / 2f;
		for (int i = 0; i < SpectatorTier.values().length; i++) {
			final int ti = i;
			int[] cnt = tierCounts( ti );
			StyledButton tab = new StyledButton(
					i == currentTier ? Chrome.Type.RED_BUTTON : Chrome.Type.GREY_BUTTON,
					SpectatorTier.values()[i].label + " " + cnt[0] + "/" + cnt[1], 7 ) {
				@Override
				protected void onClick() {
					currentTier = ti;
					ShatteredPixelDungeon.seamlessResetScene();
				}
			};
			tab.textColor( cnt[1] == 0 ? 0x666666 : SpectatorTier.values()[i].color );
			tab.setRect( bx + i * (btnW + 1), by, btnW, BTN_H );
			add( tab );
		}

		// ---- 网格（复刻 CatalogTab：区块头 + 格子） ----
		ScrollingGridPane grid = new ScrollingGridPane();
		add( grid );
		buildList( grid );
		float top = by + BTN_H + 4;
		grid.setRect( insets.left, top, w, insets.top + h - top - 2 );

		fadeIn();
	}

	@Override
	protected void onBackPressed() {
		goBack();
	}

	private static void goBack(){
			ShatteredPixelDungeon.switchNoFade( SpectatorTitleScene.class );
	}

	// ── 数据 ────────────────────────────────────────────────────

	/** 某品级的 [已解锁数, 总数]（怪 + 陷阱一起数）。 */
	private static int[] tierCounts( int ti ) {
		int total = 0, unlocked = 0;
		for (SpectatorMonsterItem it : SpectatorLoadout.mobCatalog()) {
			if (it.tier.ordinal() != ti) continue;
			total++;
			if (SpectatorUnlock.isUnlocked( it.mob )) unlocked++;
		}
		for (SpectatorTrapItem it : SpectatorLoadout.trapCatalog()) {
			if (it.tier.ordinal() != ti) continue;
			total++;
			if (SpectatorUnlock.isUnlocked( it.trap )) unlocked++;
		}
		return new int[]{ unlocked, total };
	}

	private static void buildList( ScrollingGridPane grid ) {
		grid.clear();
		grid.scrollTo( 0, 0 );

		SpectatorTier tier = SpectatorTier.values()[ currentTier ];

		int mobsTotal = 0, mobsSeen = 0;
		for (SpectatorMonsterItem it : SpectatorLoadout.mobCatalog()) {
			if (it.tier != tier) continue;
			mobsTotal++;
			if (SpectatorUnlock.isUnlocked( it.mob )) mobsSeen++;
		}
		int trapsTotal = 0, trapsSeen = 0;
		for (SpectatorTrapItem it : SpectatorLoadout.trapCatalog()) {
			if (it.tier != tier) continue;
			trapsTotal++;
			if (SpectatorUnlock.isUnlocked( it.trap )) trapsSeen++;
		}

		grid.addHeader( "_" + tier.label + " · 单位_ (" + mobsSeen + "/" + mobsTotal + "):", 9, true );
		for (SpectatorMonsterItem it : SpectatorLoadout.mobCatalog()) {
			//未解锁也展示（灰显 + 解锁提示，2026-10-10 玩家口径：图鉴应包含未解锁单位；原口径 Q5"未解锁不显示"作废）
			if (it.tier != tier) continue;
			addMobItem( grid, it, SpectatorUnlock.isUnlocked( it.mob ) );
		}

		grid.addHeader( "_" + tier.label + " · 陷阱_ (" + trapsSeen + "/" + trapsTotal + "):", 9, true );
		for (SpectatorTrapItem it : SpectatorLoadout.trapCatalog()) {
			//同上：未解锁陷阱也展示（首领强化 / 反能已改为箱子解锁，未解锁时灰显 + 提示）
			if (it.tier != tier) continue;
			addTrapItem( grid, it, SpectatorUnlock.isUnlocked( it.trap ) );
		}
	}

	private static void addMobItem( ScrollingGridPane grid, final SpectatorMonsterItem it, boolean unlocked ) {
		final Image icon = SpectatorIcons.monsterIcon( it );
		if (icon != null && !unlocked) icon.brightness( 0.4f );   //未解锁灰显（同成就图鉴 BadgesGrid 口径）
		final String title = it.name() + "〔" + it.tier.label + "〕" + (unlocked ? "" : "（未解锁）");
		final String desc = unlocked ? mobDetail( it ) : LOCKED_HINT;
		grid.addItem( new ScrollingGridPane.GridItem( icon != null ? icon
				: new ItemSprite( ItemSpriteSheet.SOMETHING, null ) ) {
			@Override
			public boolean onClick( float x, float y ) {
				if (!inside( x, y )) return false;
				Image img = detailIcon( it.mob, icon );
				if (img != null && !unlocked) img.brightness( 0.4f );   //详情大图同样灰显
				ShatteredPixelDungeon.scene().addToFront( new WndJournalItem( img, title, desc ) );
				return true;
			}
		} );
	}

	private static void addTrapItem( ScrollingGridPane grid, final SpectatorTrapItem it, boolean unlocked ) {
		final Image icon = SpectatorIcons.trapIcon( it );
		if (icon != null && !unlocked) icon.brightness( 0.4f );
		final String title = it.name() + "〔" + it.tier.label + "〕" + (unlocked ? "" : "（未解锁）");
		final String desc = unlocked ? trapDetail( it ) : LOCKED_HINT;
		grid.addItem( new ScrollingGridPane.GridItem( icon != null ? icon
				: new ItemSprite( ItemSpriteSheet.SOMETHING, null ) ) {
			@Override
			public boolean onClick( float x, float y ) {
				if (!inside( x, y )) return false;
				ShatteredPixelDungeon.scene().addToFront( new WndJournalItem(
						icon != null ? new Image( icon ) : new ItemSprite( ItemSpriteSheet.SOMETHING, null ),
						title, desc ) );
				return true;
			}
		} );
	}

	/** 详情窗的大图：重开一个 idle 的序列帧（网格里那张是共用实例，直接给会从格子里被拽走）。 */
	private static Image detailIcon( Class<? extends Mob> mobCls, Image fallback ) {
		try {
			Mob mob = Reflection.newInstance( mobCls );
			if (mob != null) {
				return new Image( mob.sprite() );
			}
		} catch (Throwable t) {
			//实例化失败就用网格里那张的拷贝兜底
		}
		return fallback != null ? new Image( fallback ) : null;
	}

	// ── 详情文本 ────────────────────────────────────────────────

	/** 未解锁单位的提示文本（2026-10-10 玩家口径：图鉴包含未解锁单位，但不展示详细属性）。 */
	private static final String LOCKED_HINT =
			"尚未解锁。\n\n" +
			"怪物：从观察者箱子开出怪物种子、在花园种出后解锁；\n" +
			"陷阱：箱子掉落直接解锁；\n" +
			"强化飞镖陷阱 / 毒镖陷阱：完成「陷阱大师」成就解锁。\n\n" +
			"解锁后可在此查看详细属性，并在配装界面配置。";

	private static String mobDetail( SpectatorMonsterItem it ) {
		Mob mob = Reflection.newInstance( it.mob );
		StringBuilder sb = new StringBuilder();
		if (mob != null) {
			int hp = mob.HT + (it.bonusHp > 0 ? it.bonusHp : 0);
			sb.append( "生命 " ).append( hp );
			if (it.bonusHp > 0) sb.append( "（放置附加 +" ).append( it.bonusHp ).append( "）" );
			sb.append( '\n' );

			int[] dmg = rollRange( mob, true );
			sb.append( "伤害 " ).append( dmg[0] ).append( "~" ).append( dmg[1] ).append( '\n' );
			int[] def = rollRange( mob, false );
			sb.append( "防御 " ).append( def[0] ).append( "~" ).append( def[1] ).append( '\n' );
			sb.append( "命中 " ).append( safeSkill( mob, true ) )
					.append( " · 闪避 " ).append( safeSkill( mob, false ) ).append( '\n' );
			sb.append( "速度 " ).append( String.format( "%.1f", safeSpeed( mob ) ) ).append( '\n' );
		}
		sb.append( "放置能耗 " ).append( it.cost ).append( " · 放置 " ).append( it.placeTurns ).append( " 回合" );
		if (it.cooldown > 0) sb.append( " · 冷却 " ).append( it.cooldown ).append( " 回合" );
		sb.append( '\n' );
		sb.append( "第 " ).append( it.unlockDepth ).append( " 层解锁" );
		if (it.placeCount > 1) sb.append( " · 每次放置 " ).append( it.placeCount ).append( " 只" );
		sb.append( "\n\n" );
		sb.append( mob != null ? mob.description() : it.name() );
		return sb.toString();
	}

	private static String trapDetail( SpectatorTrapItem it ) {
		StringBuilder sb = new StringBuilder();
		sb.append( "放置能耗 " ).append( it.cost ).append( " · 放置 " ).append( it.placeTurns ).append( " 回合" );
		if (it.cooldown > 0) sb.append( " · 冷却 " ).append( it.cooldown ).append( " 回合" );
		sb.append( '\n' );
		sb.append( "第 " ).append( it.unlockDepth ).append( " 层解锁" );
		sb.append( "\n\n" );
		try {
			com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap t =
					Reflection.newInstance( it.trap );
			if (t != null) sb.append( t.desc() );
		} catch (Throwable ignored) {
		}
		return sb.toString();
	}

	/** 攻击/防御区间：displayXxxRange → Random 区间捕获 → {0,0}（与 WndInfoMob.rollRange 同源，不扰动随机流）。 */
	private static int[] rollRange( Mob mob, boolean attack ) {
		int[] r = null;
		try {
			r = attack ? mob.displayDamageRange() : mob.displayDefenseRange();
		} catch (Throwable ignored) {
			//个别怪覆写的 displayXxxRange 可能解引用目标/场外状态 —— 异常一律走下方随机区间兜底
		}
		if (r == null || r.length != 2) {
			r = null;
			Random.beginRangeCapture();
			try {
				if (attack) mob.damageRoll();
				else        mob.drRoll();
			} catch (Throwable ignored) {
			} finally {
				r = Random.endRangeCapture();
			}
		}
		if (r == null || r.length != 2) r = new int[]{0, 0};
		return new int[]{ Math.max( 0, Math.min( r[0], r[1] ) ), Math.max( 0, Math.max( r[0], r[1] ) ) };
	}

	/**
	 * 速度：Mob.speed() 会级联到刻印/挑战/词条等修正，其中刻印（Flow/Swiftness/Bulk）与挑战在
	 * 无地牢的菜单场景会解引用 Dungeon.level —— 异常一律回退 1.0，保证图鉴永不因速度显示崩溃。
	 */
	private static float safeSpeed( Mob mob ) {
		try {
			float s = mob.speed();
			if ( s > 0 && !Float.isNaN( s ) && !Float.isInfinite( s ) ) return s;
		} catch (Throwable t ) {
		}
		return 1f;
	}

	/** 命中/闪避：个别怪的 attackSkill/defenseSkill 会解引用目标，菜单里没有目标 —— 异常一律显示 0。 */
	private static int safeSkill( Mob mob, boolean attack ) {
		try {
			return attack ? mob.attackSkill( null ) : mob.defenseSkill( null );
		} catch (Throwable t) {
			return 0;
		}
	}
}
