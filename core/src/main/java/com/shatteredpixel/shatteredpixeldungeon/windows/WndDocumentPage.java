/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 手册页翻阅窗口（可上下滑动）。
 * 与 WndStory 同一视觉样式，但正文过长时改为可滚动，避免长正文（如词条详解页）撑破屏幕。
 * 点击窗口外区域仍然关闭；窗口内可上下拖拽/滚轮翻阅。
 *
 * 新手引导（2026-11-05）：探险者手册页 + 新手玩家 + 未完成滑动教学时——
 * 打开即弹出「往下滑动」提示条；未滑动到内容最底部前，点窗外/返回键均无法关闭窗口；
 * 首次滑到底后全局永久标记完成（提示条消失、关闭解锁）。
 */
package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.NewbieGuide;
import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.ui.Component;

public class WndDocumentPage extends Window {

	private static final int WIDTH_P = 125;
	private static final int WIDTH_L = 180;
	private static final int MARGIN = 2;

	//新手滑动教学（2026-11-05）：提示条样式常量
	private static final int HINT_HEIGHT = 14;

	private ScrollPane pane;

	//新手滑动教学状态
	private final boolean newbieScrollLock;
	private boolean scrollDoneMarked = false;
	private ColorBlock hintBg;
	private RenderedTextBlock hintTxt;
	private Image hintIcon;
	private float hintPulse = 0f;

	/** 当前打开的页标识（旧 4 参构造为 null）。 */
	private final String pageKey;

	/**
	 * 词条规则提示只出现在探险者手册的「词条详解」6 页最上方
	 * （武器/防具/法杖/神器/投掷物/BOSS 词条页），不再显示在其他手册页与图鉴物品上。
	 */
	private static boolean isAffixIntroPage( String page ){
		return Document.GUIDE_WEAPON_AFFIX.equals( page )
				|| Document.GUIDE_ARMOR_AFFIX.equals( page )
				|| Document.GUIDE_WAND_AFFIX.equals( page )
				|| Document.GUIDE_ARTIFACT_AFFIX.equals( page )
				|| Document.GUIDE_MISSILE_AFFIX.equals( page )
				|| Document.GUIDE_MOB_AFFIX.equals( page )
				|| Document.GUIDE_BOSS_AFFIX.equals( page );
	}

	public WndDocumentPage( Image icon, String title, String text, Document doc ) {
		this( icon, title, text, doc, null );
	}

	public WndDocumentPage( Image icon, String title, String text, Document doc, String page ) {
		super( 0, 0, Chrome.get( Chrome.Type.SCROLL ) );
		this.pageKey = page;

		int width = PixelScene.landscape() ? WIDTH_L - MARGIN * 2 : WIDTH_P - MARGIN * 2;

		Component content = new Component();

		float y = MARGIN;
		if (icon != null && title != null){
			IconTitle ttl = new IconTitle(icon, title);
			ttl.setRect(MARGIN, y, width - 2*MARGIN, 0);
			y = ttl.bottom() + MARGIN;
			content.add(ttl);
			ttl.tfLabel.invert();
		}

		// Separate affix rows so narrow screens wrap each entry independently.
		String[] entries = doc == Document.ADVENTURERS_GUIDE && isAffixIntroPage(pageKey)
				? text.split("\n\n") : new String[]{text};
		for (String entry : entries) {
			RenderedTextBlock row = PixelScene.renderTextBlock(entry, 6);
			row.maxWidth(width);
			row.invert();
			row.setPos(MARGIN, y);
			content.add(row);
			y = row.bottom() + (entries.length > 1 ? 4 : MARGIN);
		}
		content.setSize(width + 2*MARGIN, y);

		//窗口最大高度：不超过当前朝向的安全内容高度，超出部分靠滑动查看
		float maxHeight = (PixelScene.landscape() ? PixelScene.MIN_HEIGHT_L : PixelScene.MIN_HEIGHT_P) - 10;

		//新手引导：打开探险者手册页视为完成箭头引导（箭头全局永久消失）
		if (doc == Document.ADVENTURERS_GUIDE){
			NewbieGuide.onGuideOpened();
		}

		//新手滑动教学锁：仅新手 + 未完成滑动教学 + 探险者手册页生效
		newbieScrollLock = NewbieGuide.scrollLockActive( doc );

		//「点击窗口外关闭」遮罩放底层；正文滚动区放上层，先于遮罩接收输入（拖拽翻阅）
		PointerArea blocker = new PointerArea( 0, 0, PixelScene.uiCamera.width, PixelScene.uiCamera.height ) {
			@Override
			protected void onClick( PointerEvent event ) {
				onBackPressed();
			}
		};
		blocker.camera = PixelScene.uiCamera;
		add( blocker );

		pane = new ScrollPane( content );
		add( pane );

		resize( width + 2*MARGIN, (int)Math.min( content.height(), maxHeight ) );
		pane.setRect( 0, 0, width + 2*MARGIN, height );
		pane.scrollTo( 0, 0 );

		//正文不满一屏（本页不可滚动）：视为已到底，直接完成教学且不显示提示条
		if (newbieScrollLock && pane.scrolledToBottom()){
			scrollDoneMarked = true;
			MetaProgress.markGuideScrollDone();
		} else if (newbieScrollLock){
			buildHintBar( width + 2*MARGIN );
		}
	}

	/** 兼容旧签名：不携带文档引用（不参与新手滑动教学） */
	public WndDocumentPage( Image icon, String title, String text ) {
		this( icon, title, text, null );
	}

	/** 构建「往下滑动」提示条（窗口底部，脉冲动画，程序化绘制） */
	private void buildHintBar( int w ){
		hintBg = new ColorBlock( w, HINT_HEIGHT, 0xAA000000 );
		hintBg.y = height - HINT_HEIGHT;
		hintBg.x = 0;
		add( hintBg );

		hintTxt = PixelScene.renderTextBlock(
				Messages.get( WndDocumentPage.class, "scroll_hint" ), 6 );
		hintTxt.invert();
		hintTxt.maxWidth( w - 4 );
		hintTxt.setPos(
				(w - hintTxt.width())/2f,
				height - (HINT_HEIGHT + hintTxt.height())/2f );
		add( hintTxt );

		//右向小箭头顺时针旋转 90° = 向下，配合文案指示滑动方向（绕中心旋转）
		hintIcon = new Image( Icons.ARROW.get() );
		hintIcon.origin.set( hintIcon.width / 2f, hintIcon.height / 2f );
		hintIcon.angle = 90;
		hintIcon.x = hintTxt.left() - hintIcon.width - 2;
		hintIcon.y = hintTxt.top() + (hintTxt.height() - hintIcon.height) / 2f;
		add( hintIcon );
	}

	@Override
	public void update() {
		super.update();

		//新手滑动教学：每次到底判定（滑到底 → 全局永久标记 + 提示条移除）
		if (newbieScrollLock && pane != null && pane.scrolledToBottom()){
			if (!scrollDoneMarked){
				scrollDoneMarked = true;
				MetaProgress.markGuideScrollDone();
			}
			if (hintBg != null){
				hintBg.killAndErase();
				hintTxt.killAndErase();
				hintIcon.killAndErase();
				hintBg = null;
				hintTxt = null;
				hintIcon = null;
			}
		}

		//提示条脉冲动画（左右浮动 + 呼吸闪烁）
		if (hintBg != null){
			hintPulse += 3f * Game.elapsed;
			float wave = (float)Math.sin( hintPulse * 2.0 );
			float offsetX = (float)Math.round( wave * 1.5 );
			hintTxt.setPos(
					(width - hintTxt.width())/2f + offsetX,
					hintTxt.top() );
			hintIcon.x = hintTxt.left() - hintIcon.width - 2;
			hintIcon.y = hintTxt.top() + (hintTxt.height() - hintIcon.height) / 2f + offsetX;
			float alpha = 0.7f + 0.3f * (float)Math.sin( hintPulse * 1.5 );
			hintBg.am = alpha;
			hintIcon.alpha( alpha );
		}
	}

	@Override
	public void onBackPressed() {
		//新手滑动教学：未滑动到最底部前不允许关闭（点窗外关闭遮罩同样走这里）
		if (newbieScrollLock && pane != null && !pane.scrolledToBottom()){
			return;
		}
		super.onBackPressed();
	}
}
