/*
 * 虾哥地牢 —— 死亡倒计时「头顶时钟」渲染图层（HeroSprite 子挂载）
 *
 * 玩家口径（2026-11-03，美术稿方案A「金色怀表」已审核；同日 BUG 修复见 BUG记忆文档）：
 *  - 两套同名不同义的死亡倒计时都显示时钟（玩家实机反馈 2026-11-03：只接一套会漏显示）：
 *    ① 时间领主「死亡将至」/克苏鲁「死亡标记」的 buffs.DeathCountdown（一圈 = MAX_TURNS，当前 40 回合）；
 *    ② 死亡倒计时挑战的 challenges.DeathCountdownBuff（一圈 = FLOOR_TURNS，当前 470 回合）；同时存在时 ① 优先；
 *  - 指针走一圈 = 对应 Buff 的总回合数（动态同步，不写死回合数）；
 *    倒计时减少 → 顺时针走针；倒计时增加（跳过回合 +3 / 重新施加）→ 指针沿最短路径回转；
 *  - 倒计时归零瞬间播放一次「淡出 → 放大虚化(重影) → 还原」，之后时钟保留、停针在 12 点整；
 *  - 悬浮高度随宿主显示高度（含缩放）自适应：模型越大间隙越大，始终悬在玩家头顶；
 *  - 表盘与指针同贴图（Assets.Sprites.DEATH_CLOCK 左右两帧），指针独立绕轴心旋转保证走针精准；
 *    走针带快速补间（指数平滑），既「精准看到跳格」又不生硬；
 *  - Buff 消失（forceClear/离开本层/换层重挂）即停止绘制；英雄死亡淡出。
 *
 * 结构照抄 DamoclesSwordLayer（同一套子挂载约定）：由 HeroSprite.draw() 在本体之后绘制。
 * 坐标系：host.width()/host.height() 已是宿主显示尺寸（含缩放）。
 * ⚠ 图层实例不持有跨帧游戏状态，读档/换层后自动恢复（视觉层无序列化需求）。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DeathCountdown;
import com.shatteredpixel.shatteredpixeldungeon.challenges.DeathCountdownBuff;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;

class DeathClockLayer {

	/** 时钟显示缩放（16px 表盘缩到约 13px，与头顶悬剑同量级） */
	private static final float CLOCK_SCALE = 0.8f;

	/**
	 * 头顶间隙自适应（玩家口径 2026-11-03：按玩家模型大小调整高度，始终悬在头上）：
	 * 间隙 = 宿主显示高度（含缩放，已随模型大小变化）× GAP_RATIO，下限 GAP_MIN。
	 * 普通模型约 6px，剑仙等大模型按比例放大，不再使用固定间隙。
	 * （2026-11-03 用户复验反馈"再往上挪点"：GAP_MIN 4→6、GAP_RATIO 0.15→0.2 整体上移）
	 */
	private static final float GAP_RATIO = 0.2f;
	private static final float GAP_MIN = 6f;

	/** 上下浮动幅度与速度 */
	private static final float BOB_AMP = 1.0f;
	private static final float BOB_SPEED = 2.0f;

	/** 英雄死亡淡出速度（每秒衰减比例） */
	private static final float FADE_SPEED = 2.5f;

	// —— 走针 ——
	/** 指针补间速度（指数平滑系数，越大越快贴合目标角度） */
	private static final float HAND_LERP = 12f;

	// —— 触发动画时长（秒）：淡出 → 放大虚化 → 还原（与审核用 GIF 同参数） ——
	private static final float FADE_DUR = 0.4f;
	private static final float BLUR_DUR = 0.6f;
	private static final float RESTORE_DUR = 0.5f;
	/** 触发动画的峰值放大倍率（相对 CLOCK_SCALE） */
	private static final float TRIGGER_MAX_MUL = 1.7f;
	/** 虚化重影偏移（显示像素）与重影透明度 */
	private static final float GHOST_OFFSET = 4f;
	private static final float GHOST_ALPHA = 0.35f;

	private final Image face;   // 表盘（贴图左帧）
	private final Image hand;   // 指针（贴图右帧，绕轴心旋转）

	/** 指针当前角度（顺时针度数，12 点整 = 0°） */
	private float displayedDeg = 0f;
	/** 是否已观察到 Buff（首帧观察时不重播触发动画，防读档即结算阶段误播） */
	private boolean sawBuff = false;
	private boolean prevActive = false;
	/** 触发动画进度：>=0 播放中（秒），-1 未播放 */
	private float animTime = -1f;
	/** 虚化重影是否生效（随触发动画阶段变化） */
	private boolean blur = false;
	/** 英雄死亡淡出系数 */
	private float fade = 1f;

	DeathClockLayer() {
		face = new Image( Assets.Sprites.DEATH_CLOCK, 0, 0, 16, 16 );
		hand = new Image( Assets.Sprites.DEATH_CLOCK, 16, 0, 16, 16 );
		//⚠ 必须先 originToCenter() 再 scale.set()：缩放围绕 origin 做，中心定位才不偏移
		face.originToCenter();
		hand.originToCenter();
		face.visible = false;
		hand.visible = false;
	}

	/**
	 * 每帧摆位并推进状态。
	 *
	 * @return 本帧是否该画；无 Buff / 宿主非本体 / 死亡淡出完毕返回 false
	 */
	synchronized boolean follow( CharSprite host ) {
		if (host == null || !host.visible) {
			return false;
		}
		//只跟英雄本体（镜像/观察者等其它 HeroSprite 不画），也避免重复绘制
		if (Dungeon.hero == null || host.ch != Dungeon.hero) {
			return false;
		}
		// —— 解析当前生效的死亡倒计时（时间领主/克苏鲁 优先，挑战次之；都无则不画） ——
		int turnsLeft;
		int maxTurns;
		DeathCountdown lordBuff = Dungeon.hero.buff( DeathCountdown.class );
		DeathCountdownBuff floorBuff = lordBuff == null
				? Dungeon.hero.buff( DeathCountdownBuff.class )
				: null;
		if (lordBuff != null) {
			turnsLeft = lordBuff.turnsLeft();
			maxTurns = DeathCountdown.MAX_TURNS;
		} else if (floorBuff != null) {
			turnsLeft = floorBuff.turnsLeft();
			//挑战版圈长随楼层动态取值（普通层 400 / 广袤层 650，2026-11-03 规则改版）
			maxTurns = DeathCountdownBuff.baseTurnsForFloor( Dungeon.level );
		} else {
			sawBuff = false;
			prevActive = false;
			animTime = -1f;
			blur = false;
			fade = 1f;
			return false;
		}

		if (host.ch != null && !host.ch.isAlive()) {
			fade = Math.max( 0f, fade - Game.elapsed * FADE_SPEED );
			if (fade <= 0f) {
				return false;
			}
		} else {
			fade = 1f;
		}

		// —— 状态推进：触发动画启动 / 读档保护 ——
		boolean active = (lordBuff != null ? lordBuff.triggered() : floorBuff.triggered());
		if (!sawBuff) {
			//首次观察到 Buff：若一上来就在结算阶段（读档），直接停针，不重播动画
			sawBuff = true;
			prevActive = active;
		} else if (active && !prevActive) {
			animTime = 0f;   //倒计时恰好归零 → 播放一次触发动画
		}
		prevActive = active;
		if (animTime >= 0f) {
			animTime += Game.elapsed;
			if (animTime >= FADE_DUR + BLUR_DUR + RESTORE_DUR) {
				animTime = -1f;   //动画结束 → 正常停针显示
			}
		}

		// —— 指针角度：走一圈 = 对应 Buff 总回合数，动态同步 ——
		float targetDeg;
		if (active) {
			targetDeg = 0f;   //触发后停针 12 点整（由 351° 走最短路径 +9° 归位，视觉为完成一圈）
		} else {
			float frac = (maxTurns - turnsLeft) / (float) maxTurns;
			targetDeg = frac * 360f;
		}
		float diff = (targetDeg - displayedDeg) % 360f;
		if (diff > 180f) diff -= 360f;
		if (diff < -180f) diff += 360f;
		displayedDeg += diff * Math.min( 1f, Game.elapsed * HAND_LERP );
		if (displayedDeg < 0f) displayedDeg += 360f;
		if (displayedDeg >= 360f) displayedDeg -= 360f;

		// —— 触发动画参数（缩放倍率 / 透明度 / 虚化） ——
		float scaleMul = 1f;
		float alphaMul = 1f;
		blur = false;
		if (animTime >= 0f) {
			if (animTime < FADE_DUR) {                       //淡出
				float t = animTime / FADE_DUR;
				scaleMul = 1f + 0.15f * t;
				alphaMul = 1f - 0.6f * t;
			} else if (animTime < FADE_DUR + BLUR_DUR) {     //放大 + 虚化
				float t = (animTime - FADE_DUR) / BLUR_DUR;
				scaleMul = 1.15f + (TRIGGER_MAX_MUL - 1.15f) * t;
				alphaMul = 0.4f - 0.22f * t;
				blur = true;
			} else {                                          //还原
				float t = (animTime - FADE_DUR - BLUR_DUR) / RESTORE_DUR;
				scaleMul = TRIGGER_MAX_MUL - (TRIGGER_MAX_MUL - 1f) * t;
				alphaMul = 0.18f + 0.82f * t;
				blur = t < 0.4f;   //还原前段仍带少量重影，后段完全清晰
			}
		}

		// —— 摆位：头顶居中 + 上下浮动；悬浮高度随模型大小自适应 ——
		//（host.width()/height() 已含缩放，居中不另乘 scale；锚定显示框顶部，
		// 间隙 = 显示高度 × GAP_RATIO，模型越大间隙越大，下限 GAP_MIN）
		float w = host.width();
		float h = host.height();
		float cx = host.x + w * 0.5f;
		float gap = Math.max( GAP_MIN, h * GAP_RATIO );
		float bob = (float) Math.sin( Game.timeTotal * BOB_SPEED ) * BOB_AMP;

		float alpha = fade * alphaMul;
		float scale = CLOCK_SCALE * scaleMul;

		face.visible = true;
		hand.visible = true;
		face.camera = host.camera();
		hand.camera = host.camera();
		//翻转会把旋转方向带偏，因此固定不翻转
		face.flipHorizontal = false;
		hand.flipHorizontal = false;
		face.scale.set( scale );
		hand.scale.set( scale );
		face.alpha( alpha );
		hand.alpha( alpha );
		face.x = cx - face.width() * 0.5f;
		face.y = host.y - gap + bob - face.height() * 0.5f;
		//指针与表盘同原点同帧位，绕各自轴心旋转（轴心=表盘视觉中心）
		hand.x = face.x;
		hand.y = face.y;
		hand.angle = -displayedDeg;   //libGDX 角度逆时针为正，顺时针走针取负
		return true;
	}

	void draw() {
		if (!face.visible) {
			return;
		}
		if (blur) {
			//虚化：两份低透明度重影错位（draw() 读当前字段，可复用同一实例，用完即还原）
			drawGhost( -GHOST_OFFSET, -GHOST_OFFSET * 0.5f );
			drawGhost( GHOST_OFFSET, GHOST_OFFSET * 0.5f );
		}
		face.draw();
		hand.draw();
	}

	/** 以低透明度在偏移处补画一次表盘+指针（绘制后恢复字段）。 */
	private void drawGhost( float ox, float oy ) {
		float baseAlpha = face.alpha();
		float faX = face.x, faY = face.y;
		float haX = hand.x, haY = hand.y;

		face.alpha( GHOST_ALPHA * baseAlpha );
		hand.alpha( GHOST_ALPHA * baseAlpha );
		face.x = faX + ox;
		face.y = faY + oy;
		hand.x = haX + ox;
		hand.y = haY + oy;
		face.draw();
		hand.draw();

		face.alpha( baseAlpha );
		hand.alpha( baseAlpha );
		face.x = faX;
		face.y = faY;
		hand.x = haX;
		hand.y = haY;
	}
}
