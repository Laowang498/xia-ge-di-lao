/*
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

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.watabou.gltextures.SmartTexture;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import com.watabou.utils.RectF;

/**
 * 贴图帧「美术适配」工具（图鉴/头像等**静态**展示用，不影响场景内的活精灵）。
 *
 * 为什么需要它：本 mod 新增怪物的美术帧普遍**远大于美术本体**（为容纳挥砍/投掷等大幅动作，
 * 帧被留成整段并集窗口，四周留大量透明），例如
 *   雪原哥布林 41×25（本体仅 21×18 @15,7）、哥布林精英 42×26（22×18）、
 *   投矛哥布林 43×26（24×18）、冰霜史莱姆 55×21（19×9 @14,11）、哥布林王 56×32 等；
 * 而原版怪物（螃蟹/老鼠 16×15…）美术是**填满帧**的。于是凡是"把整帧当图标展示"的地方都会出问题：
 *   - 图鉴网格：旧实现把大帧居中裁成 17×17 窗口 → 头/脚/武器被切（用户反馈的"裁剪"）；
 *   - 图鉴详情：整帧铺开 → 缩略图区域大半是透明留白，标题被顶到很右边；
 *   - 变怪物挑战左下角头像：整帧等比缩进 16×16 → 美术只剩几个像素，又小又偏。
 *
 * 处理规则（三条展示路径统一口径）：
 *   - 帧在两轴上都不超过目标方框（常规 16×16/16×15 精灵）→ 直接返回，完全沿用原逻辑，零回归；
 *   - 否则把 frame 改为**当前帧的真实美术包围盒**（去掉四周透明留白，而不是裁 17 窗口），
 *     美术任一边超过方框时再**整体等比缩小**刚好放进方框（只缩不放，避免像素被拉伸/糊化）。
 *
 * 注意：调用方若拿的是场景中活精灵（如 Mob.sprite()），必须先 `new Image(sprite)` 复制一份再裁，
 * 且本类内部用**整体赋值** `img.scale = new PointF(...)` 而非 `scale.set()`——
 * noosa 的 `Image.copy()` 会让副本与源共享同一个 PointF 实例，用 set() 会把活精灵一起缩小。
 */
public final class SpriteFit {

	private SpriteFit(){}

	/**
	 * 把一帧美术裁整到自身包围盒并等比缩进边长 box 的方框。
	 * @param img 待处理图像（会就地修改 frame / scale 的引用）
	 * @param box 目标方框边长（图鉴网格 17、图鉴详情与头像 16）
	 */
	public static void fit( Image img, float box ) {

		if (img == null) return;

		RectF frame = img.frame();
		SmartTexture tex = img.texture;
		if (frame == null || tex == null || tex.bitmap == null) return;

		int fx = Math.round( frame.left * tex.width );
		int fy = Math.round( frame.top * tex.height );
		int fw = Math.round( frame.right * tex.width ) - fx;
		int fh = Math.round( frame.bottom * tex.height ) - fy;
		if (fw <= 0 || fh <= 0) return;

		//帧本身没超框：常规小精灵原样显示（零回归）
		if (fw <= box && fh <= box) return;

		//美术内容包围盒（纹理像素坐标，含端点）：优先真实美术范围；整帧无美术像素时退回整帧
		int[] art = artBounds( tex, fx, fy, fw, fh );
		int x0 = art == null ? fx : art[0];
		int y0 = art == null ? fy : art[1];
		int x1 = art == null ? fx + fw - 1 : art[2];
		int y1 = art == null ? fy + fh - 1 : art[3];
		int artW = x1 - x0 + 1;
		int artH = y1 - y0 + 1;
		if (artW <= 0 || artH <= 0) return;

		img.frame( new RectF(
				x0 / (float)tex.width,        y0 / (float)tex.height,
				(x1 + 1) / (float)tex.width,  (y1 + 1) / (float)tex.height ) );

		//美术任一边超过方框 → 等比缩小到刚好放下（只缩不放）
		float scale = Math.min( 1f, Math.min( box / artW, box / artH ) );
		if (scale < 1f) {
			img.scale = new PointF( scale, scale );
		}
	}

	/**
	 * 扫描帧像素求非透明美术包围盒 [x0, y0, x1, y1]（含端点，纹理像素坐标）。
	 * 只扫当前帧，每个条目一次，开销可忽略；整帧无美术像素时返回 null。
	 */
	public static int[] artBounds( SmartTexture tex, int fx, int fy, int fw, int fh ) {

		if (tex == null || tex.bitmap == null) return null;

		int left = Math.max( 0, fx );
		int top = Math.max( 0, fy );
		int right = Math.min( tex.bitmap.getWidth(), fx + fw );
		int bottom = Math.min( tex.bitmap.getHeight(), fy + fh );
		if (left >= right || top >= bottom) return null;

		int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, x1 = -1, y1 = -1;
		for (int y = top; y < bottom; y++) {
			for (int x = left; x < right; x++) {
				if ((tex.getPixel( x, y ) & 0xFF000000) != 0) {    //alpha 非 0 即美术像素
					if (x < x0) x0 = x;
					if (x > x1) x1 = x;
					if (y < y0) y0 = y;
					if (y > y1) y1 = y;
				}
			}
		}
		return x1 < 0 ? null : new int[]{ x0, y0, x1, y1 };
	}
}
