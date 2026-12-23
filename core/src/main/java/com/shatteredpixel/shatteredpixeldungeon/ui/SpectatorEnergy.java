package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.SkinnedBlock;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Point;
import com.watabou.utils.PointF;

import java.util.ArrayList;

/**
 * 惊天大变（观察者防守）—— 左上角能量条。
 * 只在 SpectatorMode.active 时由 GameScene 挂上；正常游玩根本不会 new 这个类。
 *
 * 数值由 SpectatorMode 维护：自然恢复每 10 个完整英雄回合 +1；上限 = 基础 15 + 受伤换来的加成
 * （每 +1 能量同时 +1 上限，每层最多 +5、跨层累计），所以数字右半边会随着挨打变大。
 *
 * 外观（2026-10-06 二次改版）：**宽度不再写死，直接取血条宽度 StatusPane.hpBarMaxWidth**，
 * 高度压到 8（血条是 4，再矮就放不下 8×7 的能量图标）。外圈亮青描边 + 深底 + 内填充，
 * 左边嵌原版小能量图标（Icons.ENERGY_SML），数字改成 0.5 倍（和血条数字同尺寸）挪到条的右侧同一行。
 * 改版原因：上一版固定 100×10 太长太占地方，玩家要求「和血量条差不多长度和大小」。
 *
 * 注意：血条宽度是 GameScene.create() 里先算出再赋给 StatusPane.hpBarMaxWidth 的，
 * 而本组件在那之前就被 setPos() 了 —— 所以第一次 layout() 可能拿到上一场的旧值，
 * update() 里每帧比对一次，宽度变了就重排（见 update 开头）。
 *
 * 这里同时是「受伤蓄能」动画的落点：SpectatorMode 每满阈值（基础 15；第 6 层起 20，见 hurtThreshold）
 * 点来自怪物的真实扣血就记一笔账，
 * 能量条下一帧在 update() 里领走 —— 因为伤害结算跑在 actor 线程上，UI 只能在渲染线程动。
 * 领到后就从英雄当前位置生成一个能量图标飞过来、落进左边那个图标槽，期间条放大一下、右边飘一个 +1。
 * 图标是能量条的子节点，所以换场景/退出模式会跟着一起消失，不需要额外回收。
 * 注意 noosa 的 Group.draw() 不套用自己的 scale，所以「条变大一下」必须缩放里面的 Image，
 * 不能直接缩放 Component 本身（缩了不会有任何效果）。
 */
public class SpectatorEnergy extends Component {

	//宽度 = 血条宽度（StatusPane.hpBarMaxWidth）。再窄也要留下图标槽 + 填充的余地。
	private static final int MIN_BAR_W = 16;
	private static final int BAR_H  = 8;                        //血条只有 4；8 是「差不多」的下限——再矮塞不下 8×7 图标
	private static final int INSET  = 1;                        //外圈描边厚度
	private static final int PAD    = 1;                        //描边到内部内容/填充的留白
	private static final int ICON_W = 8;                        //Icons.ENERGY_SML 是 8×7
	private static final int ICON_X = INSET + PAD;              //图标槽（= 飞过来的图标落点）
	private static final int FILL_X = ICON_X + ICON_W + 2;      //填充起点：图标槽右边留 2px 缝
	private static final int FILL_Y = INSET + PAD;
	private static final int FILL_H = BAR_H - 2 * (INSET + PAD);//= 4，正好和血条一样高
	private static final int TEXT_GAP = 3;                      //条右沿到数字的间距
	private static final float TEXT_SCALE = 0.5f;               //和血条上的数字同尺寸
	//受伤蓄能子条：紧贴主条下沿，等宽、更细；中间显示 当前进度/上限。
	private static final int SUB_H = 5;                         //比主条(8)更细

	private static final float POP_TIME  = 0.15f;               //条放大后回落的时间
	private static final float POP_GAIN  = 0.18f;               //放大到 1.18 倍
	private static final float FLY_TIME  = 0.45f;               //图标飞行时间
	private static final float PLUS_TIME = 0.8f;                //+1 文字存活时间

	private SkinnedBlock rim;   //外圈亮青
	private SkinnedBlock back;  //内层深底
	private SkinnedBlock fill;  //填充
	private Image icon;         //左边图标（飞过来的图标就落在这）
	private BitmapText text;

	private SkinnedBlock subBack;   //受伤蓄能子条：深底
	private SkinnedBlock subFill;   //受伤蓄能子条：填充
	private BitmapText subText;     //受伤蓄能子条：居中数字 当前/上限

	private float pop = 0f;

	private final ArrayList<Flyer> flyers = new ArrayList<>();
	private final ArrayList<Plus> pluses = new ArrayList<>();

	private static class Flyer {
		Image img;
		float sx, sy, t;
	}

	private static class Plus {
		BitmapText txt;
		float t, sy;
	}

	/** 条宽 = 血条宽度。读的是静态字段，各设备自动跟血条对齐。 */
	private static int barWidth() {
		return Math.max(MIN_BAR_W, StatusPane.hpBarMaxWidth);
	}

	@Override
	protected void createChildren() {
		//外圈亮青 + 深底：两层纯色块叠出 1px 描边，比画四条边省事，也不依赖原版九宫格
		rim = new SkinnedBlock(barWidth(), BAR_H, TextureCache.createSolid(0xFF6FD8FF));
		rim.originToCenter();
		add(rim);

		back = new SkinnedBlock(barWidth() - 2 * INSET, BAR_H - 2 * INSET, TextureCache.createSolid(0xF0121C26));
		back.originToCenter();
		add(back);

		icon = Icons.get(Icons.ENERGY_SML);
		add(icon);

		//初始宽度随便给，layout()/update() 每帧按血条宽度和当前能量重算
		fill = new SkinnedBlock(FILL_H, FILL_H, TextureCache.createSolid(0xFF2FC4F0));
		fill.originToCenter();
		add(fill);

		text = new BitmapText(PixelScene.pixelFont);
		text.hardlight(0xDDF7FF);
		text.scale.set(TEXT_SCALE);
		add(text);

		//受伤蓄能子条（玩家口径 2026-10-07）：紧贴主条下沿、等宽、更细；中间数字 = 当前/上限。
		subBack = new SkinnedBlock(barWidth(), SUB_H, TextureCache.createSolid(0xF0121C26));
		add(subBack);

		//这个填充不做 originToCenter：保持 origin 在左上角，宽度直接按比例往右长（从左往右）
		subFill = new SkinnedBlock(0, SUB_H, TextureCache.createSolid(0xFF2FC4F0));
		add(subFill);

		subText = new BitmapText(PixelScene.pixelFont);
		subText.hardlight(0xDDF7FF);
		subText.scale.set(TEXT_SCALE);
		add(subText);
	}

	@Override
	protected void layout() {
		int barW = barWidth();

		rim.size(barW, BAR_H);
		rim.x = x;
		rim.y = y;
		rim.originToCenter();

		back.size(barW - 2 * INSET, BAR_H - 2 * INSET);
		back.x = x + INSET;
		back.y = y + INSET;
		back.originToCenter();

		icon.x = x + ICON_X;
		icon.y = y + (BAR_H - icon.height()) / 2f;
		PixelScene.align(icon);

		//宽度交给 update() 按能量比例算，这里只定位
		fill.x = x + FILL_X;
		fill.y = y + FILL_Y;

		//数字挪到条的右侧同一行（原来是占条下面一行，太占地方）
		text.x = x + barW + TEXT_GAP;
		text.y = y + (BAR_H - (text.baseLine() + text.scale.y)) / 2f;
		text.y -= 0.001f; //prefer to be slightly higher
		PixelScene.align(text);

		//受伤蓄能子条：紧贴主条下沿（y + BAR_H）。深底固定，填充宽度交给 update() 按比例算。
		float subY = y + BAR_H;
		subBack.size(barW, SUB_H);
		subBack.x = x;
		subBack.y = subY;
		subBack.originToCenter();

		subFill.x = x;
		subFill.y = subY;

		//数字在子条中间：位置随内容宽度变，统一放 update() 里每帧算。

		//崩溃修复（2026-10-06）：这里必须直接写宽高字段，绝不能调 setSize()。
		//Component.setSize() 内部会回调 layout()，而 layout() 又是被 setPos/setRect 调进来的
		//—— 在 layout() 里调 setSize 就是无限递归，进游戏瞬间 StackOverflowError。
		//（SpectatorControls.layout() 用的也是这个写法。）
		width  = barW;
		height = BAR_H + SUB_H;
	}

	@Override
	public void update() {
		super.update();

		//血条宽度是 GameScene.create() 里算完才赋给 StatusPane.hpBarMaxWidth 的，而本组件在那之前
		//就 setPos() 了 —— 第一次 layout 可能是旧值。这里每帧自纠一次，宽度变了就重排（不会递归：
		//layout() 只写 width/height 字段，不调 setSize）。
		if ((int) width != barWidth()) layout();

		//受伤蓄能：伤害结算在 actor 线程上，那边只记账（SpectatorMode.onHeroDamaged），
		//真正建图标/动 UI 只能在渲染线程 —— 也就是这里领走。
		int gains = SpectatorMode.drainPendingGains();
		for (int i = 0; i < gains; i++) spawnGain( i );

		int cap = SpectatorMode.energyCap();
		float ratio = Math.min(1f, SpectatorMode.energy / (float) cap);
		int fullW = Math.max(0, barWidth() - FILL_X - PAD);
		fill.size(Math.max(0, Math.round(fullW * ratio)), FILL_H);
		fill.originToCenter();
		text.text(SpectatorMode.energy + "/" + cap);

		//受伤蓄能子条：填充（按当前累计/上限）+ 居中数字。
		int hp = SpectatorMode.hurtProgress();
		int ht = SpectatorMode.hurtThreshold();
		int subW = barWidth();
		float subRatio = ht > 0 ? Math.min(1f, hp / (float) ht) : 0f;
		subFill.size(Math.max(0, Math.round(subW * subRatio)), SUB_H);
		subText.text(hp + "/" + ht);
		subText.x = x + (subW - subText.width * TEXT_SCALE) / 2f;
		subText.y = y + BAR_H + (SUB_H - (subText.baseLine() + subText.scale.y)) / 2f - 0.001f;
		PixelScene.align(subText);

		//「条变大一下」：外圈/深底/填充一起涨、涨完回落
		if (pop > 0f) pop = Math.max(0f, pop - Game.elapsed);
		float s = pop > 0f ? 1f + POP_GAIN * (pop / POP_TIME) : 1f;
		rim.scale.set(s);
		back.scale.set(s);
		fill.scale.set(s);

		//受伤蓄能的图标：从生成位置缓出飞向图标槽，路上 2 倍大、落地回到原大小
		float tx = x + ICON_X;
		float ty = y + (BAR_H - icon.height()) / 2f;
		for (int i = flyers.size() - 1; i >= 0; i--) {
			Flyer f = flyers.get(i);
			f.t += Game.elapsed;
			float p = Math.max(0f, Math.min(1f, f.t / FLY_TIME));  //起始点延迟用负数表示，先停在原地
			float e = 1f - (1f - p) * (1f - p);
			f.img.x = f.sx + (tx - f.sx) * e;
			f.img.y = f.sy + (ty - f.sy) * e;
			float sc = 2f - e;
			f.img.scale.set(sc);
			if (p >= 1f) {
				f.img.killAndErase();
				flyers.remove(i);
			}
		}

		//+1 文字：数字右边，一边上飘一边淡出
		for (int i = pluses.size() - 1; i >= 0; i--) {
			Plus q = pluses.get(i);
			q.t += Game.elapsed;
			float p = Math.max(0f, Math.min(1f, q.t / PLUS_TIME));
			q.txt.y = q.sy - 8f * p;
			q.txt.alpha(1f - p);
			if (p >= 1f) {
				q.txt.killAndErase();
				pluses.remove(i);
			}
		}
	}

	/**
	 * 放一次「受伤蓄能到手」的动画：条放大一下 + 从英雄当前位置飞一个能量图标过来 + 右边飘一个 +1。
	 * 只在渲染线程调用（update 里领账）。delayIndex 让同一帧领到的多个错开出发，免得糊成一坨。
	 */
	private void spawnGain( int delayIndex ) {
		pop = POP_TIME;

		Hero hero = Dungeon.hero;
		if (hero != null && hero.sprite != null && Camera.main != null) {
			//英雄在世界相机里，能量条在 UI 相机里：先投影到屏幕像素，再换回 UI 坐标
			Point screen = Camera.main.cameraToScreen(hero.sprite.center().x, hero.sprite.center().y);
			PointF ui = PixelScene.uiCamera.screenToCamera(screen.x, screen.y);

			Image img = Icons.get(Icons.ENERGY_SML);
			img.x = ui.x;
			img.y = ui.y;
			add(img);

			Flyer f = new Flyer();
			f.img = img;
			f.sx = ui.x;
			f.sy = ui.y;
			f.t = -0.12f * delayIndex;
			flyers.add(f);
		}

		//跟在数字右边（数字宽度按 0.5 倍缩放后的实际值算），多条同时存在时错开免得叠成一坨
		BitmapText txt = new BitmapText(PixelScene.pixelFont);
		txt.text("+1");
		txt.hardlight(0x44CCFF);
		txt.scale.set(0.7f);
		txt.x = text.x + text.width * TEXT_SCALE + 3f;
		txt.y = y + 2 + 6 * pluses.size();
		txt.alpha(1f);
		add(txt);

		Plus q = new Plus();
		q.txt = txt;
		q.t = 0f;
		q.sy = txt.y;
		pluses.add(q);
	}
}