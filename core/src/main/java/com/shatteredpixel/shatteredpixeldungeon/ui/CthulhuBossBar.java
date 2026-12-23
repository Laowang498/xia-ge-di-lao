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
 * along with this program. If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cthulhu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;

/**
 * 克苏鲁专属BOSS血条：HUD_Boss.png 2倍绘制，金框内腔按生命比例填充红条。
 * 仅在克苏鲁被 BossHealthBar.assignBoss 指定时显示。
 *
 * 2026-11-03 手机版修复（玩家口径）：
 * 1. 补写 layout()：frame/fill 跟随组件定位（此前钉死在屏幕 (0,0)，GameScene 的居中定位全部失效，
 *    竖屏上血条从屏幕最左压到顶 HUD 且 160px 几乎满屏宽）；
 * 2. 宽度自适应：窄屏（竖屏）按 uiCamera 宽度缩小倍率（上限 2 倍、不超过屏宽 75%、下限 1 倍），
 *    桌面/横屏 ≥213px 时仍保持原 2 倍外观不变；
 * 3. 显示条件加「boss 仍在当前楼层」校验：重开局后旧局克苏鲁对象残留时不再显示血条
 *    （配合 BossHealthBar 的过期引用清理，见该类 update 注释）。
 *
 * 2026-11-15 手机版修复（玩家口径「血条还是没有放在UI里面填充」）：
 * 1. 红条改用 1×1 实色贴图绘制，不再取样 boss_hp_cthulhu.png 第 27~28 行的 2px 红条：
 *    内腔本身只有 2 个源像素高，2px 红条在缩放+采样下会被边框暗色吃掉，实机上表现为
 *    「金框是空的、完全没有填充」。改实色块后填充宽度只由 HP 比例决定，任何分辨率都可见；
 * 2. 填充色取贴图原色（上排 0xA53030 / 下排 0x752438），保持与美术一致；
 * 3. 血条始终在 UI 层（camera=uiCamera），显示时强制 visible/active，隐藏时一起关掉，
 *    避免「只在首帧画过一次」的残留。
 */
public class CthulhuBossBar extends Component {

	/** 最大绘制倍率（桌面/横屏保持原 2 倍外观） */
	private static final float MAX_SCALE = 2f;
	/** 左右各留 4px 边距 */
	private static final float MARGIN = 4f;
	/** 窄屏下血条最多占 UI 宽度的比例 */
	private static final float MAX_WIDTH_RATIO = 0.75f;

	/** 金框内腔（贴图源坐标）：x=3..76 宽 74，y=19..20 高 2。 */
	private static final int INNER_X = 3;
	private static final int INNER_Y = 19;
	private static final int INNER_W = 74;
	private static final int INNER_H = 2;

	/** 红条主色（贴图第 27 行）与底部暗线（第 28 行），保持与原始美术一致。 */
	private static final int FILL_TOP_COLOR = 0xFFA53030;
	private static final int FILL_BOTTOM_COLOR = 0xFF752438;

	private Image frame;
	private Image fillTop;
	private Image fillBottom;
	private float scale = MAX_SCALE;
	/** 自动化验证日志节流：显示状态/血量百分比变化时才写。 */
	private Boolean lastShowState = null;
	private int lastPctLogged = -1;

	public CthulhuBossBar() {
		super();
		//只隐藏，保持 active：noosa 的 Group.update 跳过 inactive 子节点，active=false 会让 update 永不执行
		visible = false;
	}

	@Override
	protected void createChildren() {
		//自适应倍率：uiCamera 宽度不足时按比例缩小（80 = 贴图源宽）
		if (PixelScene.uiCamera != null) {
			scale = Math.max(1f, Math.min(
					MAX_SCALE,
					Math.min((PixelScene.uiCamera.width - MARGIN * 2) / 80f,
							PixelScene.uiCamera.width * MAX_WIDTH_RATIO / 80f)));
		}

		//骷髅+金框（不含第 27 行起的红条）
		frame = new Image(Assets.Interfaces.BOSSHP_CTHULHU, 0, 0, 80, 27);
		frame.scale.set(scale);
		add(frame);

		//红条：1×1 实色贴图按 HP 比例横向拉伸（源图红条只有 2px 高，直接取样容易被边框吃掉）
		fillTop = new Image(TextureCache.createSolid(FILL_TOP_COLOR));
		fillTop.scale.set(0, scale);
		fillTop.visible = false;
		add(fillTop);

		fillBottom = new Image(TextureCache.createSolid(FILL_BOTTOM_COLOR));
		fillBottom.scale.set(0, scale);
		fillBottom.visible = false;
		add(fillBottom);

		width = 80 * scale;
		height = 29 * scale;
	}

	@Override
	protected void layout() {
		//子节点跟随组件定位：GameScene 的 setPos 会触发本方法
		frame.x = x;
		frame.y = y;

		//红条画进金框内腔（源图 x=3..76、y=19..20）
		fillTop.x = fillBottom.x = x + INNER_X * scale;
		fillTop.y = y + INNER_Y * scale;
		fillBottom.y = fillTop.y + scale;
	}

	@Override
	public void update() {
		super.update();
		Mob boss = BossHealthBar.assignedBoss();
		//必须仍在当前楼层（重开局/换层后旧局引用作废），否则血条残留
		boolean show = boss instanceof Cthulhu && boss.isAlive()
				&& Dungeon.level != null && Dungeon.level.mobs.contains(boss);
		if (visible != show) visible = show;
		//无屏幕识别验证用：显示状态/UI 坐标变化时写日志，adb logcat 可直接断言血条落在 UI 内
		if (lastShowState == null || lastShowState != show) {
			lastShowState = show;
			com.watabou.utils.DeviceCompat.log("CthulhuBossBar", "visible=" + show
					+ " x=" + x + " y=" + y + " w=" + width + " h=" + height
					+ " scale=" + scale
					+ " uiW=" + (PixelScene.uiCamera != null ? PixelScene.uiCamera.width : -1)
					+ " uiH=" + (PixelScene.uiCamera != null ? PixelScene.uiCamera.height : -1));
		}
		if (!show) {
			if (fillTop.visible) fillTop.visible = false;
			if (fillBottom.visible) fillBottom.visible = false;
			return;
		}

		//HT 理论上恒为正；无尽模式血量经 long 运算并钳到 MAX_VALUE-1，这里再兜一层，
		//避免任何溢出/异常值把比例算成 0 或 NaN 导致「金框永远是空的」
		int ht = Math.max(boss.HT, 1);
		float pct = Math.max(0, boss.HP) / (float)ht;
		if (!(pct > 0f)) pct = 0f;
		if (pct > 1f) pct = 1f;

		//满血时铺满内腔；残血时至少保留一个源像素宽，保证「血条确实在走」而不是整条消失
		float fillW = INNER_W * scale * pct;
		if (pct > 0f && fillW < scale) fillW = scale;

		fillTop.scale.set(fillW, scale);
		fillBottom.scale.set(fillW, scale);
		fillTop.visible = fillBottom.visible = pct > 0f;

		int pctInt = (int)(pct * 100f);
		if (pctInt != lastPctLogged) {
			lastPctLogged = pctInt;
			com.watabou.utils.DeviceCompat.log("CthulhuBossBar", "hp=" + boss.HP + "/" + boss.HT
					+ " pct=" + pctInt + " fillW=" + fillW);
		}
	}

	/** 当前绘制倍率（GameScene 定位时需要按骷髅装饰高度 13*scale 上移，见该处注释）。 */
	public float barScale() {
		return scale;
	}
}
