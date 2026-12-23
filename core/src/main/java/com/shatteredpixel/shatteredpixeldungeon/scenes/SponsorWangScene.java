package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.services.sponsors.SponsorList;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.watabou.noosa.ui.Component;
import java.util.Arrays;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.RectF;

import java.util.ArrayList;

/**
 * 赞助老王页（玩家口径 2026-10-30）：由「关于/赞助虾哥」二级页的「赞助老王」按钮进入。
 * 标题下方是描述文案，再下方居中列赞助名单；最底部左右各循环播放一只「磕头」动图
 * （`_美术审核\磕头.gif` 转成的 2 帧图集，原图朝左，所以左图镜像朝右）。
 */
public class SponsorWangScene extends PixelScene {

	private static final int FRAME_W = 98;
	private static final int FRAME_H = 98;
	// 98px 原图在手机竖屏（相机宽约 135）里会占满整行，缩到一半
	private static final float CLIP_SCALE = 0.5f;

	/** 前三个名字的彩色流动调色板（红→橙→黄→绿→蓝→紫）。 */
	private static final int[] RAINBOW = {
			0xFFE04444, 0xFFE0792F, 0xFFE0C23A, 0xFF4FC35A, 0xFF3AA8D6, 0xFF8F5BE0
	};

	/** 需要彩色流动的前三个名字块。 */
	private final ArrayList<RenderedTextBlock> rainbowNames = new ArrayList<>();
	/** 上一次刷新的渐变相位，避免每帧重复重建文字。 */
	private int lastRainbowShift = -1;
	/** 彩色流动的真实累计时间（秒）。⚠不能用 Game.elapsed 直接取相位：
	 *  它只是"本帧时长"（约 0.016s），(int)(Game.elapsed*8) 恒为 0 → 颜色永远不轮转。 */
	private float rainbowTime = 0f;
	private ScrollPane namesPane;
	private String[] displayedNames;
	private float listX, listY, listWidth, listHeight;

	@Override
	public void create() {
		super.create();

		int w = Camera.main.width;
		int h = Camera.main.height;
		RectF insets = getCommonInsets();

		add( new TitleBackground( w, h ) );

		w -= insets.left + insets.right;
		h -= insets.top + insets.bottom;

		ExitButton btnExit = new ExitButton();
		btnExit.setPos( insets.left + w - btnExit.width(), insets.top );
		add( btnExit );

		RenderedTextBlock title = PixelScene.renderTextBlock( "赞助老王", 9 );
		title.hardlight( Window.TITLE_COLOR );
		title.setPos( insets.left + (w - title.width()) / 2f, insets.top + 8 );
		align( title );
		add( title );

		RenderedTextBlock desc = PixelScene.renderTextBlock(
				"虾哥制作真的很不易，有能力的可以支持一下\n小虾在此感谢以下赞助的大佬，谢谢你们给我的动力", 6 );
		desc.maxWidth( w - 8 );
		desc.align( RenderedTextBlock.CENTER_ALIGN );
		desc.setPos( insets.left + (w - desc.width()) / 2f, title.bottom() + 8 );
		align( desc );
		add( desc );

		float clipScale = h < 140 ? 0.28f : CLIP_SCALE;
		float gifTop = insets.top + h - FRAME_H * clipScale - 2f;
		listX = insets.left + 4f;
		listY = desc.bottom() + 6f;
		listWidth = w - 8f;
		listHeight = Math.max(12f, gifTop - listY - 4f);
		displayNames(SponsorList.names());
		SponsorList.refresh();

		//最底部左右各一只，底部对齐；左图镜像后朝右，右图保持原图朝左
		MovieClip leftClip = ketou( true, clipScale );
		leftClip.x = insets.left + 2;
		leftClip.y = gifTop;
		add( leftClip );

		MovieClip rightClip = ketou( false, clipScale );
		rightClip.x = insets.left + w - rightClip.width() - 2;
		rightClip.y = gifTop;
		add( rightClip );

		fadeIn();
	}

	/** 前三个名字的彩色流动：按时间旋转调色板，营造颜色横向流动的效果。 */
	@Override
	public void update() {
		super.update();
		String[] latest = SponsorList.names();
		if (!Arrays.equals(displayedNames, latest)) displayNames(latest);
		if (rainbowNames.isEmpty()) return;
		//2026-11-10 修复：Game.elapsed 是"本帧时长"，(int)(Game.elapsed*8) 永远是 0，
		//所以此前颜色只在 create 时定过一次、从不轮转。改为累计真实时间。
		rainbowTime += Game.elapsed;
		int shift = (int)(rainbowTime * 6f);
		if (shift == lastRainbowShift) return;
		lastRainbowShift = shift;
		for (int b = 0; b < rainbowNames.size(); b++) {
			int[] palette = new int[RAINBOW.length];
			for (int i = 0; i < palette.length; i++) {
				palette[i] = RAINBOW[(i + shift + b * 2) % RAINBOW.length];
			}
			rainbowNames.get(b).setGradientColors( palette );
		}
	}

	private void displayNames(String[] names) {
		if (namesPane != null) {
			namesPane.killAndErase();
			namesPane.destroy();
		}
		displayedNames = names;
		rainbowNames.clear();
		lastRainbowShift = -1;
		Component content = new Component();
		float y = 0f;
		for (int i = 0; i < names.length; i++) {
			RenderedTextBlock block = PixelScene.renderTextBlock(names[i], i < 3 ? 9 : 7);
			block.maxWidth((int) listWidth);
			block.align(RenderedTextBlock.CENTER_ALIGN);
			if (i < 3) {
				block.setGradientColors(RAINBOW);
				rainbowNames.add(block);
			} else block.hardlight(Window.TITLE_COLOR);
			block.setPos((listWidth - block.width()) / 2f, y);
			align(block);
			content.add(block);
			y += block.height() + 3f;
		}
		content.setSize(listWidth, Math.max(0f, y - 3f));
		namesPane = new ScrollPane(content);
		//2026-11-12 修复：必须先 add 再 setRect——未加入场景前 ScrollPane.layout() 里
		//camera() 为 null，cameraToScreen 直接 NPE 崩溃（点「赞助老王」必闪退的根因）。
		add(namesPane);
		namesPane.setRect(listX, listY, listWidth, listHeight);
	}

	/** 循环播放的「磕头」动图；faceRight=true 时水平镜像（原图朝左）。 */
	private static MovieClip ketou( boolean faceRight, float scale ) {
		MovieClip clip = new MovieClip( Assets.Sprites.KETOU );
		TextureFilm film = new TextureFilm( Assets.Sprites.KETOU, FRAME_W, FRAME_H );
		MovieClip.Animation anim = new MovieClip.Animation( 14, true );
		anim.frames( film, 0, 1 );
		clip.play( anim );
		clip.scale.set( scale );
		clip.flipHorizontal = faceRight;
		return clip;
	}

	@Override
	protected void onBackPressed() {
		ShatteredPixelDungeon.switchNoFade( AboutMenuScene.class );
	}
}
