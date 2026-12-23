/*
 * 探险者手册改进（2026-11-21）
 * 参考 Warped Pixel Dungeon「下潜指南」的阅读体验：
 *  - 全屏场景 + 缩进章节卡片（窄屏优先；不做缩放/平移/活体演示）
 *  - 章节展开/折叠、未读金色脉冲、发现进度
 *  - 搜索标题与正文、点页打开现有 WndDocumentPage
 * 页面内容与找到/已读状态沿用 Document.ADVENTURERS_GUIDE，不新增存档字段。
 */

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.NewbieGuide;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.shatteredpixel.shatteredpixeldungeon.journal.GuideChapters;
import com.shatteredpixel.shatteredpixeldungeon.journal.Journal;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndDocumentPage;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTextInput;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.RectF;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;

public class GuideScene extends PixelScene {

	/** 返回时去向：标题日志或游戏内；一次性，用后重置。 */
	public static Class<? extends PixelScene> returnScene = JournalScene.class;

	private static final int TOP_BAR = 26;
	private static final int CHAPTER_H = 22;
	private static final int PAGE_H = 18;
	private static final int INDENT = 9;

	private static final int CHAPTER_BG = 0xFF211C18;
	private static final int PAGE_BG = 0xFF151210;
	private static final int GREY = 0x999999;
	private static final int LOCKED = 0x777777;
	private static final int GOLD = 0xFFCC44;
	private static final int UNREAD_TITLE = 0xFFF0B0;
	private static final int READ_TITLE = 0xCCCCCC;

	/** 本次会话内折叠的章节；默认全部展开。 */
	private static final HashSet<String> collapsed = new HashSet<>();

	private RenderedTextBlock titleLine;
	private RenderedTextBlock progressLine;
	private StyledButton btnSearch;
	private ExitButton btnExit;
	private RenderedTextBlock toast;
	private float toastLeft;

	private CleanContent content;
	private ScrollPane pane;
	private final ArrayList<Card> cards = new ArrayList<>();
	private final ArrayList<ColorBlock> glows = new ArrayList<>();
	private float glowT = 0f;

	private String query = "";
	private int w, h;
	private RectF insets;

	@Override
	public void create(){
		super.create();

		boolean fromGame = returnScene == GameScene.class;

		Journal.loadGlobal();
		//只在从游戏内打开时完成手册箭头引导；标题界面打开不提前消耗新手引导
		if (fromGame){
			NewbieGuide.onGuideOpened();
		}

		uiCamera.visible = false;
		w = Camera.main.width;
		h = Camera.main.height;
		insets = getCommonInsets();

		add( new TitleBackground( w, h ) );
		add( new ColorBlock( w, h, 0xC4101014 ) );

		buildTopBar();

		content = new CleanContent();
		pane = new ScrollPane( content ){
			@Override
			public void onClick( float x, float y ){
				tap( x, y );
			}
		};
		add( pane );

		float left = insets.left + 2;
		float top = insets.top + TOP_BAR + 1;
		float paneW = w - insets.left - insets.right - 4;
		float paneH = h - insets.bottom - top - 2;
		pane.setRect( left, top, paneW, paneH );

		build( false );

		fadeIn();
	}

	private void buildTopBar(){
		float left = insets.left;
		float top = insets.top;
		float right = w - insets.right;

		ColorBlock bar = new ColorBlock( (int)(right - left), TOP_BAR, 0xE6101014 );
		bar.x = left;
		bar.y = top;
		add( bar );
		ColorBlock rule = new ColorBlock( (int)(right - left), 1, 0xFF3A3530 );
		rule.x = left;
		rule.y = top + TOP_BAR;
		add( rule );

		boolean wide = right - left >= 180;

		btnSearch = new StyledButton( Chrome.Type.GREY_BUTTON_TR, wide ? txt( "search" ) : "" ){
			@Override
			protected void onClick(){
				super.onClick();
				if (query.isEmpty()){
					showSearch();
				} else {
					query = "";
					build( true );
				}
			}
		};
		btnSearch.icon( Icons.get( Icons.MAGNIFY ) );
		btnSearch.setRect( left + 2, top + 4, wide ? 52 : 18, 16 );
		add( btnSearch );

		btnExit = new ExitButton(){
			@Override
			protected void onClick(){
				onBackPressed();
			}
		};
		btnExit.setPos( right - btnExit.width(), top + 2 );
		add( btnExit );

		float barLeft = btnSearch.right() + 2;
		float barRight = btnExit.left() - 2;

		titleLine = PixelScene.renderTextBlock( txt( "title" ), 9 );
		if (titleLine.width() > barRight - barLeft){
			titleLine.killAndErase();
			titleLine = PixelScene.renderTextBlock( txt( "title" ), 7 );
		}
		titleLine.hardlight( 0xFFFF44 );
		titleLine.setPos( barLeft + (barRight - barLeft - titleLine.width()) / 2f, top + 1 );
		align( titleLine );
		add( titleLine );

		progressLine = PixelScene.renderTextBlock( "", 6 );
		progressLine.hardlight( GREY );
		add( progressLine );

		topBarLeft = barLeft;
		topBarRight = barRight;
	}

	private float topBarLeft, topBarRight;

	private void updateProgress(){
		int total = GuideChapters.totalPages();
		int found = GuideChapters.foundPages();
		int unread = GuideChapters.unreadPages();

		if (!query.isEmpty()){
			progressLine.text( txt( "search" ) + ": " + query + " (" + matchCount( query ) + ")" );
		} else if (unread > 0){
			progressLine.text( txt( "pages_found", found, total, unread ) );
		} else {
			progressLine.text( txt( "pages_all_read", found, total ) );
		}

		if (progressLine.width() > topBarRight - topBarLeft){
			progressLine.maxWidth( (int)(topBarRight - topBarLeft) );
		}
		progressLine.setPos( topBarLeft + (topBarRight - topBarLeft - progressLine.width()) / 2f,
				titleLine.bottom() + 1 );
		align( progressLine );

		btnSearch.text( query.isEmpty()
				? (w - insets.left - insets.right >= 180 ? txt( "search" ) : "")
				: (w - insets.left - insets.right >= 180 ? txt( "clear_search" ) : "") );
	}

	private void build( boolean resetScroll ){
		float keep = pane.content().camera != null ? pane.content().camera.scroll.y : 0f;
		if (resetScroll) keep = 0f;

		content.wipe();
		cards.clear();
		glows.clear();

		Document doc = Document.ADVENTURERS_GUIDE;
		float cw = pane.width();
		float y = 0;

		for (GuideChapters.Chapter ch : GuideChapters.chapters()){
			if (!chapterShown( doc, ch )){
				continue;
			}

			addChapterCard( ch, y, cw );
			y += CHAPTER_H + 4;

			boolean open = !collapsed.contains( ch.id ) || !query.isEmpty();
			if (open){
				for (String page : ch.pages){
					if (!pageShown( doc, page )){
						continue;
					}
					addPageCard( doc, ch, page, y, cw );
					y += PAGE_H + 3;
				}
			}
			y += 2;
		}

		content.setSize( cw, Math.max( y, pane.height() ) );
		updateProgress();

		if (pane.content().camera != null){
			pane.scrollTo( 0, keep );
		}
	}

	private boolean pageShown( Document doc, String page ){
		if (query.isEmpty()){
			return true;
		}
		if (!doc.isPageFound( page )){
			return false;
		}
		String q = query.toLowerCase( Locale.ENGLISH );
		return doc.pageTitle( page ).toLowerCase( Locale.ENGLISH ).contains( q )
				|| doc.pageBody( page ).toLowerCase( Locale.ENGLISH ).contains( q );
	}

	private boolean chapterShown( Document doc, GuideChapters.Chapter ch ){
		if (query.isEmpty()){
			return true;
		}
		for (String page : ch.pages){
			if (pageShown( doc, page )){
				return true;
			}
		}
		return false;
	}

	private int matchCount( String q ){
		if (q.isEmpty()){
			return 0;
		}
		Document doc = Document.ADVENTURERS_GUIDE;
		int n = 0;
		String lower = q.toLowerCase( Locale.ENGLISH );
		for (GuideChapters.Chapter ch : GuideChapters.chapters()){
			for (String page : ch.pages){
				if (!doc.isPageFound( page )){
					continue;
				}
				if (doc.pageTitle( page ).toLowerCase( Locale.ENGLISH ).contains( lower )
						|| doc.pageBody( page ).toLowerCase( Locale.ENGLISH ).contains( lower )){
					n++;
				}
			}
		}
		return n;
	}

	private void addChapterCard( GuideChapters.Chapter ch, float y, float cw ){
		ColorBlock bg = new ColorBlock( (int)cw, CHAPTER_H, CHAPTER_BG );
		bg.alpha( 0.92f );
		bg.x = 0;
		bg.y = y;
		content.add( bg );

		ColorBlock strip = new ColorBlock( 2, CHAPTER_H, 0xFF000000 | ch.color );
		strip.x = 0;
		strip.y = y;
		content.add( strip );

		Image icon = Icons.get( ch.icon );
		icon.x = 5;
		icon.y = y + (CHAPTER_H - icon.height()) / 2f;
		content.add( icon );

		RenderedTextBlock title = PixelScene.renderTextBlock( ch.title(), 8 );
		title.hardlight( 0xF0DCA8 );
		title.setPos( 24, y + (CHAPTER_H - title.height()) / 2f );
		align( title );
		content.add( title );

		int found = 0;
		for (String p : ch.pages){
			if (Document.ADVENTURERS_GUIDE.isPageFound( p )){
				found++;
			}
		}
		boolean open = !collapsed.contains( ch.id ) || !query.isEmpty();
		Image chevron = Icons.get( open ? Icons.CHEVRON : Icons.RIGHTARROW );
		chevron.x = cw - 4 - chevron.width();
		chevron.y = y + (CHAPTER_H - chevron.height()) / 2f;
		content.add( chevron );

		RenderedTextBlock count = PixelScene.renderTextBlock(
				txt( "chapter_count", found, ch.pages.length ), 6 );
		count.hardlight( GREY );
		count.setPos( chevron.x - 4 - count.width(), y + (CHAPTER_H - count.height()) / 2f );
		align( count );
		content.add( count );

		cards.add( new Card( true, ch.id, null, 0, y, cw, CHAPTER_H ) );
	}

	private void addPageCard( Document doc, GuideChapters.Chapter ch, String page, float y, float cw ){
		boolean found = doc.isPageFound( page );
		boolean read = doc.isPageRead( page );

		ColorBlock bg = new ColorBlock( (int)(cw - INDENT), PAGE_H, PAGE_BG );
		bg.alpha( found ? 0.6f : 0.35f );
		bg.x = INDENT;
		bg.y = y;
		content.add( bg );

		// 章节主干与页面肘线（1px）
		ColorBlock trunk = new ColorBlock( 1, PAGE_H + 3, 0xFF000000 | ch.color );
		trunk.alpha( 0.45f );
		trunk.x = 4;
		trunk.y = y;
		content.add( trunk );
		ColorBlock elbow = new ColorBlock( INDENT - 5, 1, 0xFF000000 | ch.color );
		elbow.alpha( 0.45f );
		elbow.x = 5;
		elbow.y = y + PAGE_H / 2f;
		content.add( elbow );

		Image icon = doc.pageSprite( page );
		float scale = Math.min( 1f, 14f / Math.max( icon.width(), icon.height() ) );
		icon.scale.set( scale, scale );
		icon.x = INDENT + 4;
		icon.y = y + (PAGE_H - icon.height() * scale) / 2f;
		content.add( icon );

		String label = found ? doc.pageTitle( page ) : txt( "missing" );
		RenderedTextBlock title = PixelScene.renderTextBlock( label, 7 );
		title.hardlight( !found ? LOCKED : (read ? READ_TITLE : UNREAD_TITLE) );
		title.maxWidth( (int)Math.max( 20, cw - INDENT - 48 ) );
		title.setPos( INDENT + 22, y + (PAGE_H - title.height()) / 2f );
		align( title );
		content.add( title );

		String status = !found ? "" : (read ? txt( "read" ) : txt( "unread" ));
		if (!status.isEmpty()){
			RenderedTextBlock st = PixelScene.renderTextBlock( status, 6 );
			st.hardlight( read ? GREY : GOLD );
			st.setPos( cw - 4 - st.width(), y + (PAGE_H - st.height()) / 2f );
			align( st );
			content.add( st );
		}

		if (found && !read){
			addGlowBorder( INDENT, y, cw - INDENT, PAGE_H );
		}

		cards.add( new Card( false, ch.id, page, INDENT, y, cw - INDENT, PAGE_H ) );
	}

	private void addGlowBorder( float x, float y, float w, float h ){
		ColorBlock top = new ColorBlock( (int)w, 1, GOLD );
		top.x = x; top.y = y; top.alpha( 0.4f );
		content.add( top ); glows.add( top );

		ColorBlock bottom = new ColorBlock( (int)w, 1, GOLD );
		bottom.x = x; bottom.y = y + h - 1; bottom.alpha( 0.4f );
		content.add( bottom ); glows.add( bottom );

		ColorBlock left = new ColorBlock( 1, (int)h, GOLD );
		left.x = x; left.y = y; left.alpha( 0.4f );
		content.add( left ); glows.add( left );

		ColorBlock right = new ColorBlock( 1, (int)h, GOLD );
		right.x = x + w - 1; right.y = y; right.alpha( 0.4f );
		content.add( right ); glows.add( right );
	}

	private void tap( float x, float y ){
		for (Card c : cards){
			if (x >= c.x && x <= c.x + c.w && y >= c.y && y <= c.y + c.h){
				if (c.chapter){
					if (!collapsed.remove( c.id )){
						collapsed.add( c.id );
					}
					build( false );
				} else {
					openPage( c.page );
				}
				return;
			}
		}
	}

	private void openPage( String page ){
		Document doc = Document.ADVENTURERS_GUIDE;
		if (!doc.isPageFound( page )){
			toast( txt( "locked_body" ) );
			return;
		}

		doc.readPage( page );
		addToFront( new WndDocumentPage( doc.pageSprite( page ), doc.pageTitle( page ),
				doc.pageBody( page ), doc, page ){
			@Override
			public void hide(){
				super.hide();
				if (ShatteredPixelDungeon.scene() instanceof GameScene
						&& SPDSettings.intro() && !Dungeon.introDone){
					GameScene.endIntro();
				}
				build( false );
			}
		} );
		build( false );
	}

	private void showSearch(){
		addToFront( new WndTextInput( txt( "search_title" ), txt( "search_body" ), query, 30, false,
				txt( "search_confirm" ), txt( "search_cancel" ) ){
			@Override
			public void onSelect( boolean positive, String text ){
				if (!positive){
					return;
				}
				String q = text == null ? "" : text.trim();
				if (!q.isEmpty() && matchCount( q ) == 0){
					toast( txt( "no_match", q ) );
					query = "";
				} else {
					query = q;
				}
				build( true );
			}
		} );
	}

	private void toast( String text ){
		if (toast != null){
			toast.killAndErase();
		}
		toast = PixelScene.renderTextBlock( text, 7 );
		toast.maxWidth( (int)(w - insets.left - insets.right - 12) );
		toast.hardlight( GOLD );
		toast.setPos( (w - toast.width()) / 2f, h - insets.bottom - 16 );
		align( toast );
		add( toast );
		toastLeft = 2.4f;
	}

	@Override
	public void update(){
		super.update();

		glowT += Game.elapsed;
		float a = 0.3f + 0.35f * (0.5f + 0.5f * (float)Math.sin( glowT * 3.2f ));
		for (ColorBlock g : glows){
			g.alpha( a );
		}

		if (toastLeft > 0f){
			toastLeft -= Game.elapsed;
			if (toastLeft <= 0f && toast != null){
				toast.killAndErase();
				toast = null;
			} else if (toast != null){
				toast.alpha( Math.min( 1f, toastLeft * 2f ) );
			}
		}
	}

	@Override
	protected void onBackPressed(){
		Class<? extends PixelScene> dest = returnScene;
		returnScene = JournalScene.class;
		ShatteredPixelDungeon.switchNoFade( dest );
	}

	@Override
	public void destroy(){
		Journal.saveGlobal();
		super.destroy();
	}

	private static String txt( String key, Object... args ){
		return Messages.get( (Class<?>)null, "windows.wndguide." + key, args );
	}

	private static class Card {
		final boolean chapter;
		final String id;
		final String page;
		final float x, y, w, h;

		Card( boolean chapter, String id, String page, float x, float y, float w, float h ){
			this.chapter = chapter;
			this.id = id;
			this.page = page;
			this.x = x;
			this.y = y;
			this.w = w;
			this.h = h;
		}
	}

	/** 可销毁子成员的容器：Group.clear() 只解除引用，重建前需要 destroy 掉旧卡片。 */
	private static class CleanContent extends Component {
		void wipe(){
			if (members != null){
				for (Gizmo g : members){
					if (g != null){
						g.destroy();
					}
				}
			}
			clear();
		}
	}
}
