package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.quests.Quest;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.NinePatch;

/**
 * 任务板 C 方案（旅者卷轴）通用绘制工具。
 * <p>
 * 只负责“画”，不参与任务逻辑；主面板 {@link WndQuestBoard} 与详情窗 {@link WndQuestDetail} 共用。
 * 所有坐标先取整再落位，保证像素对齐。
 */
final class QuestBoardSkin {

	// ---- 色板（与已审核素材一致） ----
	public static final int INK        = 0x2B1A0D;
	public static final int LEATHER_D  = 0x4A2F18;
	public static final int LEATHER    = 0x6B4A2A;
	public static final int PARCH      = 0xE8D3A9;
	public static final int PARCH_L    = 0xF1E2C2;
	public static final int PARCH_D    = 0xE8D6B4;
	public static final int ROW_LINE   = 0xB08A52;
	public static final int ROW_LIGHT  = 0xF6E8C0;
	public static final int GOLD       = 0xD9A441;
	public static final int GOLD_L     = 0xF0D58B;
	public static final int GOLD_D     = 0x7C590E;
	public static final int GREEN      = 0x4F7A33;
	public static final int GREEN_D    = 0x2D4A1A;
	public static final int RED        = 0x8C3B32;
	public static final int AMBER      = 0xA5642F;
	public static final int INDIGO     = 0x5B5F8F;
	public static final int GRAY       = 0x8A7F7A;
	public static final int GRAY_D     = 0x6B625C;
	public static final int WHITE      = 0xFFFFFF;

	private QuestBoardSkin(){}

	private static NinePatch patch( String asset, int l, int t, int r, int b ){
		return new NinePatch( asset, 0, 0, 0, 0, l, t, r, b );
	}

	/**
	 * 羊皮纸底板：9-patch 描边 + 中心 26×26 平铺。
	 * 不能只用 9-patch 拉伸中心，否则噪点会被拉成大色块（历史问题）。
	 */
	public static void parchment( Group g, int x, int y, int w, int h ){
		NinePatch border = patch( Assets.QuestUi.PARCHMENT, 3, 3, 3, 3 );
		border.x = x;
		border.y = y;
		border.size( w, h );
		g.add( border );

		int ix = x + 3;
		int iy = y + 3;
		int iw = w - 6;
		int ih = h - 6;
		for (int ty = 0; ty < ih; ty += 26){
			int ch = Math.min( 26, ih - ty );
			for (int tx = 0; tx < iw; tx += 26){
				int cw = Math.min( 26, iw - tx );
				Image tile = new Image( Assets.QuestUi.PARCHMENT, 3, 3, cw, ch );
				tile.x = ix + tx;
				tile.y = iy + ty;
				g.add( tile );
			}
		}
	}

	/** 卷轴四角图钉（在卷边之后绘制，压在卷边之上） */
	public static void pins( Group g, int x, int y, int w, int h ){
		pin( g, x + 1, y + 8 );
		pin( g, x + w - 9, y + 8 );
		pin( g, x + 1, y + h - 16 );
		pin( g, x + w - 9, y + h - 16 );
	}

	/** 上下木质卷边（flip=true 为底部翻转） */
	public static void roll( Group g, int x, int y, int w, boolean flip ){
		NinePatch n = patch( Assets.QuestUi.SCROLL_ROLL, 8, 0, 8, 0 );
		n.x = x;
		n.y = y;
		n.size( w, 16 );
		n.flipVertical( flip );
		g.add( n );
	}

	/** 标题木带（横向 9-patch，两端燕尾与金环不拉伸） */
	public static void banner( Group g, int x, int y, int w ){
		NinePatch n = patch( Assets.QuestUi.TITLE_BANNER, 8, 0, 8, 0 );
		n.x = x;
		n.y = y;
		n.size( w, 16 );
		g.add( n );
	}

	public static void pin( Group g, int x, int y ){
		Image im = new Image( Assets.QuestUi.PIN );
		im.x = x;
		im.y = y;
		g.add( im );
	}

	public static void seal( Group g, Quest.Category c, int x, int y ){
		Image im = new Image( sealAsset( c ) );
		im.x = x;
		im.y = y;
		g.add( im );
	}

	public static void star( Group g, int x, int y, boolean on ){
		Image im = new Image( on ? Assets.QuestUi.STAR_ON : Assets.QuestUi.STAR_OFF );
		im.x = x;
		im.y = y;
		g.add( im );
	}

	public static void coin( Group g, int x, int y ){
		Image im = new Image( Assets.QuestUi.COIN );
		im.x = x;
		im.y = y;
		g.add( im );
	}

	/** 虚线分隔（3px 块 + 3px 空） */
	public static void dashed( Group g, int x, int y, int w, int color ){
		for (int dx = 0; dx < w; dx += 6){
			ColorBlock blk = new ColorBlock( Math.min( 3, w - dx ), 1, color );
			blk.x = x + dx;
			blk.y = y;
			g.add( blk );
		}
	}

	/** 实心矩形块 */
	public static void block( Group g, int x, int y, int w, int h, int color ){
		ColorBlock blk = new ColorBlock( w, h, color );
		blk.x = x;
		blk.y = y;
		g.add( blk );
	}

	public static RenderedTextBlock text( String s, int size, int color ){
		//2026-11-20 手机竖屏文字重影修复（配合 PlatformSupport.getFont 的 renderCount 修复）：
		//旧写法 renderTextBlock(s,size) 会先用 border=true 构建一遍，再 border(false) 重建、
		//maxWidth 时又重建——同一批字符会生成 border=true/false 两套字体变体进字形图集。
		//改为「空文本创建 → 先关描边 → 再填文本」的单次构建，只生成 border=false 一套变体。
		RenderedTextBlock t = PixelScene.renderTextBlock( "", size );
		t.border( false );
		if (color >= 0){
			t.hardlight( color );
		}
		t.text( s );
		return t;
	}

	public static int categoryColor( Quest.Category c ){
		switch (c){
			case KILL:        return RED;
			case FETCH:       return GREEN;
			case ESCORT:      return INDIGO;
			case RESCUE:      return INDIGO;
			case INVESTIGATE:
			default:          return AMBER;
		}
	}

	public static String categoryKey( Quest.Category c ){
		switch (c){
			case KILL:        return "cat_kill";
			case FETCH:       return "cat_fetch";
			case ESCORT:      return "cat_escort";
			case RESCUE:      return "cat_rescue";
			case INVESTIGATE:
			default:          return "cat_investigate";
		}
	}

	public static String sealAsset( Quest.Category c ){
		switch (c){
			case KILL:        return Assets.QuestUi.SEAL_COMBAT;
			case FETCH:       return Assets.QuestUi.SEAL_COLLECT;
			case ESCORT:      return Assets.QuestUi.SEAL_OTHER;
			case RESCUE:      return Assets.QuestUi.SEAL_OTHER;
			case INVESTIGATE:
			default:          return Assets.QuestUi.SEAL_INVESTIGATE;
		}
	}
}
