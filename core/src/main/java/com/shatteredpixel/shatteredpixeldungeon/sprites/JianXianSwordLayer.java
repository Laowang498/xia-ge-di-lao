/*
 * 虾哥地牢 —— 剑仙「主剑悬浮」渲染图层（HeroSprite 子挂载）
 *
 * 设定：剑仙武器槽里的剑会漂浮在她周围，攻击时剑飞向敌人。
 * 这里只负责「始终悬浮的主剑」这一把的视觉：
 *   - 挂在英雄身后（朝右时在左后方），轻微上下浮动
 *   - 英雄死亡时淡出
 *   - 跟随英雄移动 / 上下楼（坐标每帧由宿主精灵推算）
 *
 * 结构照抄 ElfWings（同一套子挂载约定）：
 *   由 HeroSprite.draw() 在 super.draw() 之前调用 ⇒ 画在本体背后；
 *   子挂载不受帧位限制，剑可以画到 60x60 帧之外。
 *
 * 坐标系：宿主精灵（HeroSprite）的 x/y 是未缩放的 60x60 帧左上角，
 * 而剑仙实际以 JIANXIAN_SCALE 缩放显示，因此子图层坐标必须乘缩放系数换算。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.JunWangSword;
import com.watabou.noosa.Game;
import com.watabou.utils.PointF;

class JianXianSwordLayer {

	/** 悬浮剑的显示缩放（16px 图标缩到约 9px，符合「小剑悬于身侧」的观感）；2026-10-26 用户要求整体 +10% */
	private static final float SWORD_SCALE = 0.605f;

	/**
	 * 悬浮排布（显示像素，相对角色显示中心；y 为负表示向上）。
	 * 角度一律 -45°：图标原生是右上 45° 斜放，逆时针 45° 后剑尖正好朝正上
	 * （2026-10-25 用户口径：左右两侧的剑也要剑头朝上，不要斜着）。
	 * 位置口径：主剑在头顶正中，其余分列左右两侧、再往外是右上 / 左上，最后一把在正上方。
	 * 第 0 项给主剑，第 1 项起依次对应背包里的悬浮剑。
	 * 容量 = 剑力掌控 +2（天赋上限） + 千万剑决 +3（子职业）= 5 把副剑；间距均已避开互相压图。
	 */
	private static final float[][] SLOTS = {
			{   0f, -22f },   //头顶（主剑）
			{  16f,  -4f },   //右侧
			{ -16f,  -4f },   //左侧
			{  15f, -16f },   //右上
			{ -15f, -16f },   //左上
			{   0f, -36f },   //主剑正上方（千万剑决第 3 把）
	};

	/** 剑尖朝正上的旋转角（图标原生 +45° 斜放，逆时针 45° 即竖直）；竖画的图标用 0 */
	private static final float UP_ANGLE = -45f;

	/**
	 * 每个图标的原生朝向（剑尖相对正上方顺时针偏了多少度）。
	 * 绝大多数剑图标是「右上 45°」斜放；但有几把是本模组新画的**竖版**图标（剑尖本来就朝上），
	 * 对它们再统一逆时针 45° 反而会歪——这正是「其他剑不朝上」的根因。
	 * 竖版图标清单来自 assets/sprites/items.png 实际像素核对（2026-10-26）。
	 */
	static float nativeDeg( int image ) {
		//图集槽位是运行时算出来的（xy()），不是编译期常量，所以只能用 if 链，不能 switch
		if (image == ItemSpriteSheet.LUCKY_STAR_SWORD
				|| image == ItemSpriteSheet.WORD_SWORD
				|| image == ItemSpriteSheet.ZELDA_SWORD
				|| image == ItemSpriteSheet.PLAIN_SWORD
				|| image == ItemSpriteSheet.FINE_STEEL_SWORD
				|| image == ItemSpriteSheet.FINE_STEEL_MACHETE
				|| image == ItemSpriteSheet.SAWTOOTH_BLOOD_SWORD) {
			return 0f;
		}
		return -UP_ANGLE;
	}

	/** 上下浮动幅度（显示像素）与速度 */
	private static final float BOB_AMP = 1.8f;
	private static final float BOB_SPEED = 2.4f;

	/** 死亡淡出速度（每秒衰减比例） */
	private static final float FADE_SPEED = 2.5f;

	private final ItemSprite sword;
	/** 剑阵姿态下一起护身的悬浮剑（剑力掌控最多 2 把，预留到 SLOTS 上限） */
	private final ItemSprite[] extra = new ItemSprite[SLOTS.length - 1];
	private float fade = 1f;
	/** 上一帧使用的主剑图标；等级进阶后变化，用于避免每帧重设贴图 */
	private int lastIcon = -1;
	/** 本帧是否处于剑阵格挡姿态（此时画在英雄身前，遮挡本体） */
	boolean covering = false;
	/** 当前显示缩放：基础值 ×（1 + 主剑等级 × 2%），盘古重剑越进阶越大 */
	private float scale = SWORD_SCALE;

	//==================== 飞剑演出（剑本体飞出去 → 斜劈 → 飞回）====================

	/** 出鞘 / 劈砍 / 归位 三段时长（秒） */
	private static final float T_OUT = 0.14f, T_SLASH = 0.12f, T_BACK = 0.16f;
	/**
	 * 演出硬超时（秒）：正常由驱动 Group 的 advanceFlight 在 0.42s 收尾，
	 * 但驱动 Group 可能被外力 kill（换层/读档/被别的动画顶掉），回调一丢，
	 * 这次演出就永远留在 flights 里 —— 剑身卡在飞行轨迹上，且该剑后续再也飞不出去。
	 * 超时后直接丢弃（剑下一帧回到悬浮位）。
	 */
	private static final float FLIGHT_TIMEOUT = 2f;
	/** 劈砍时剑身相对飞行方向再压多少度（斜向劈砍的幅度） */
	private static final float SLASH_DEG = 38f;

	/** 正在飞的那些剑（可能同时多把：齐射时逐把飞出，每把都有自己的动画） */
	private final java.util.ArrayList<Flight> flights = new java.util.ArrayList<>();
	private int nextFlightId = 1;

	/** 一次飞剑演出的状态。sprite 同时是悬浮层里的 sword / extra[i] 本体 */
	private static final class Flight {
		int id;
		ItemSprite sprite;
		float t;
		/** 开始时间（Game.timeTotal），用于超时清理 */
		float bornAt;
		float x0, y0, x1, y1;        //起点/落点（中心坐标）
		float restAngle;             //悬浮静止角（= -nativeDeg，竖版图标为 0）
		float angleTo, angleSlash;
		boolean arrived;
	}

	/**
	 * 开始一次飞剑演出：把悬浮位置上的那把剑本体飞向 target。
	 *
	 * @return -1 = 这把剑不在悬浮位（没有场景 / 不是可悬浮的剑 / 同一把剑已在飞）；否则返回演出 id
	 */
	synchronized int startFlight( com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon w,
			CharSprite target, CharSprite host ) {
		if (w == null || target == null || host == null) return -1;

		com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero =
				com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;
		if (hero == null) return -1;

		ItemSprite s = null;
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon main =
				com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
						.findMainSword( hero );
		if (main != null && w == main) {
			s = sword;
		} else {
			java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon>
					floating = com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
							.JianXianTalentFuncs.floatingSwords( hero );
			for (int i = 0; i < extra.length && i < floating.size(); i++) {
				if (floating.get( i ) == w) {
					s = extra[i];
					break;
				}
			}
		}
		if (s == null) return -1;
		//同一把剑不叠加演出
		for (Flight f : flights) {
			if (f.sprite == s) return -1;
		}

		Flight f = new Flight();
		f.id = nextFlightId++;
		f.sprite = s;
		f.t = 0f;
		f.bornAt = Game.timeTotal;
		f.arrived = false;
		f.x0 = s.x + s.width() * 0.5f;
		f.y0 = s.y + s.height() * 0.5f;

		//落点：目标身体中心，再朝本方退 7px —— 「飘到敌人面前」而不是穿进身体里
		float tx = target.x + target.width() * 0.5f;
		float ty = target.y + target.height() * 0.42f;
		float dx = f.x0 - tx, dy = f.y0 - ty;
		float len = (float)Math.sqrt( dx * dx + dy * dy );
		if (len < 1f) len = 1f;
		f.x1 = tx + dx / len * 7f;
		f.y1 = ty + dy / len * 7f;

		//剑头朝向：图标原生朝向 native（相对正上方顺时针），剑尖屏幕方向 = -90° + native + angle，
		//所以让剑尖指向飞行方向 θ 时，angle = θ + 90° - native（斜放图标 native=45 ⇒ θ+45°，与旧算法一致）。
		float nativeAngle = nativeDeg( w.image() );
		f.restAngle = -nativeAngle;
		float theta = (float)Math.toDegrees( Math.atan2( f.y1 - f.y0, f.x1 - f.x0 ) );
		f.angleTo = theta + 90f - nativeAngle;
		f.angleSlash = f.angleTo + SLASH_DEG;

		flights.add( f );
		return f.id;
	}

	/**
	 * 推进某次飞剑演出的计时（由场景里的 Group 每帧调用，不依赖悬浮层是否被绘制）。
	 *
	 * @return 0 = 进行中；1 = 刚抵达目标（调用方在这里结算伤害）；2 = 演出结束（或不存在）
	 */
	synchronized int advanceFlight( int id, float dt ) {
		Flight f = null;
		for (Flight it : flights) {
			if (it.id == id) { f = it; break; }
		}
		if (f == null) return 2;

		f.t += dt;
		if (!f.arrived && f.t >= T_OUT) {
			f.arrived = true;
			return 1;
		}
		if (f.t >= T_OUT + T_SLASH + T_BACK) {
			flights.remove( f );
			return 2;
		}
		return 0;
	}

	/** 演出被强制中断（场景销毁等）时清理，避免下一帧还按飞行轨迹画 */
	synchronized void cancelFlight() {
		flights.clear();
	}

	/** 把所有正在飞的剑按当前阶段摆到轨迹上（覆盖 follow 里算好的悬浮位）；调用方 follow 已持锁 */
	private void applyFlights( CharSprite host ) {
		//先清掉驱动回调已丢的僵尸演出，否则它的剑会一直卡在轨迹上、且再也飞不出去
		for (java.util.Iterator<Flight> it = flights.iterator(); it.hasNext();) {
			if (Game.timeTotal - it.next().bornAt > FLIGHT_TIMEOUT) it.remove();
		}
		for (Flight f : flights) {
			applyFlight( host, f );
		}
	}

	private void applyFlight( CharSprite host, Flight flight ) {
		ItemSprite e = flight.sprite;
		e.camera = host.camera();
		e.scale.set( scale );
		e.alpha( fade );
		e.flipHorizontal = false;

		float t = flight.t;
		float px, py, ang;
		if (t < T_OUT) {
			//出鞘：快速飘到目标面前（缓出）
			float p = t / T_OUT;
			p = 1f - (1f - p) * (1f - p);
			px = flight.x0 + (flight.x1 - flight.x0) * p;
			py = flight.y0 + (flight.y1 - flight.y0) * p;
			ang = flight.restAngle + (flight.angleTo - flight.restAngle) * p;
		} else if (t < T_OUT + T_SLASH) {
			//斜向劈砍：剑压在目标身上转一个角度
			float q = (t - T_OUT) / T_SLASH;
			px = flight.x1 + (flight.x1 - flight.x0) * 0.06f * q;
			py = flight.y1 + (flight.y1 - flight.y0) * 0.06f * q;
			ang = flight.angleTo + SLASH_DEG * q;
		} else {
			//归位：飞回悬浮位
			float r = (t - T_OUT - T_SLASH) / T_BACK;
			if (r > 1f) r = 1f;
			px = flight.x1 + (flight.x0 - flight.x1) * r;
			py = flight.y1 + (flight.y0 - flight.y1) * r;
			ang = flight.angleSlash + (flight.restAngle - flight.angleSlash) * r;
		}

		e.x = px - e.width() * 0.5f;
		e.y = py - e.height() * 0.5f;
		e.angle = ang;
		e.visible = true;
	}

	JianXianSwordLayer() {
		sword = new ItemSprite( JunWangSword.IMAGE );
		//绕剑中心旋转：朝上姿态与剑阵横剑都必须以中心为轴，否则会甩出半个剑身
		sword.originToCenter();
		for (int i = 0; i < extra.length; i++) {
			extra[i] = new ItemSprite( JunWangSword.IMAGE );
			//剑阵两侧的悬浮剑也按中心旋转（否则 ±45° 会绕左上角甩位）
			extra[i].originToCenter();
		}
	}

	/**
	 * 每帧摆位。
	 *
	 * @return 本帧是否该画；宿主不可见或死亡淡出完毕返回 false
	 */
	//渲染线程每帧调、actor 线程改 flights：整段加锁，避免并发改列表时画到半成品
	synchronized boolean follow( CharSprite host ) {
		if (host == null || !host.visible) {
			return false;
		}
		//2026-10-25：怪物挑战激活时剑仙「御剑」被动失效——不绘制悬浮主剑
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.isActive()) {
			return false;
		}

		//阶段进阶：悬浮主剑跟随真实等级换图（回收升级后下一帧自动生效）
		int icon = JunWangSword.IMAGE;
		com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero =
				com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;
		if (hero != null) {
			JunWangSword main =
					com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
							.findMainSword( hero );
			if (main != null) {
				icon = main.image();
				//盘古重剑（Q8）专精：主剑每升 1 级，悬浮剑体型 +2%。
				//2026-10-26 用户口径：体积随等级增长只属于该专精分支，未点专精时体型固定。
				boolean pangu = com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
						.hasSpecialty( hero, com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
								.JianXianTalentFuncs.SPEC_PANGU );
				scale = pangu
						? SWORD_SCALE * (1f + 0.02f * Math.max( 0, main.level() ))
						: SWORD_SCALE;
			} else {
				scale = SWORD_SCALE;
			}
		}
		if (icon != lastIcon) {
			lastIcon = icon;
			((ItemSprite) sword).frame( icon );
		}

		if (host.ch != null && !host.ch.isAlive()) {
			fade = Math.max( 0f, fade - Game.elapsed * FADE_SPEED );
			if (fade <= 0f) {
				return false;
			}
		} else {
			fade = 1f;
		}

		float s = HeroSprite.JIANXIAN_SCALE;
		float w = HeroSprite.JIANXIAN_FRAME_WIDTH * s;
		float h = HeroSprite.JIANXIAN_FRAME_HEIGHT * s;

		//宿主显示中心
		float cx = host.x + w * 0.5f;
		float cy = host.y + h * 0.5f;

		//剑阵格挡姿态：剑横在身前遮住本体（HeroSprite 改为在本体之后绘制）
		covering = hero != null
				&& com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
						.isFormationGuarding( hero );

		sword.camera = host.camera();
		sword.scale.set( scale );
		sword.alpha( fade );

		if (covering) {
			//横剑护身：主剑居中横向摆放（调朝向）
			sword.flipHorizontal = host.flipHorizontal;
			sword.angle = 90f;
			//width()/height() 已含缩放，不能再乘一次 scale（否则整把剑向右下偏）
			sword.x = cx - sword.width() * 0.5f;
			sword.y = cy - sword.height() * 0.5f;

			//其余悬浮剑斜向排在两侧，形成「万剑护体」的遮挡
			java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon>
					floating = com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
							.JianXianTalentFuncs.floatingSwords( hero );
			for (int i = 0; i < extra.length; i++) {
				ItemSprite e = extra[i];
				if (i < floating.size()) {
					int side = (i % 2 == 0) ? -1 : 1;
					int tier = i / 2;
					e.visible = true;
					e.camera = host.camera();
					e.frame( floating.get( i ).image() );
					e.flipHorizontal = host.flipHorizontal;
					e.scale.set( scale );
					e.alpha( fade );
					e.angle = side < 0 ? -45f : 45f;
					//width()/height() 已含缩放，居中不能再乘 scale（否则整把剑偏离）
					e.x = cx + side * (7f + 5f * tier) * s - e.width() * 0.5f;
					e.y = cy + (5f + 2f * tier) * s - e.height() * 0.5f;
				} else {
					e.visible = false;
				}
			}
		} else {
			float bob = (float)Math.sin( Game.timeTotal * BOB_SPEED ) * BOB_AMP;
			//剑尖朝上：图标原生为右上斜放（45°），逆时针转 45° 即竖直向上；
			//翻转会把旋转方向带偏成横放，因此悬浮剑固定不翻转。
			sword.flipHorizontal = false;
			sword.angle = -nativeDeg( icon );
			sword.x = cx + SLOTS[0][0] - sword.width() * 0.5f;
			sword.y = cy + SLOTS[0][1] + bob - sword.height() * 0.5f;

			//背包剑平时也要悬浮（2026-10-25 用户反馈：点了剑力掌控但背包的剑没有悬浮）。
			//排布按用户口径：主剑头顶、其余左右两侧，再多则右上/左上（见 SLOTS）。
			java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon>
					floating = com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
							.JianXianTalentFuncs.floatingSwords( hero );
			float bobSlow = (float)Math.sin( Game.timeTotal * BOB_SPEED * 0.75f + 1.3f ) * BOB_AMP;
			for (int i = 0; i < extra.length; i++) {
				ItemSprite e = extra[i];
				if (i < floating.size() && i + 1 < SLOTS.length) {
					float[] slot = SLOTS[i + 1];
					e.visible = true;
					e.camera = host.camera();
					e.frame( floating.get( i ).image() );
					e.flipHorizontal = false;
					e.scale.set( scale * 0.9f );
					e.alpha( fade * 0.9f );
					//剑尖朝上要按每个图标自己的原生朝向算：斜放图标 -45°，竖版图标 0°
					e.angle = -nativeDeg( floating.get( i ).image() );
					e.x = cx + slot[0] - e.width() * 0.5f;
					e.y = cy + slot[1] + bobSlow - e.height() * 0.5f;
				} else {
					e.visible = false;
				}
			}
		}

		//飞剑演出覆盖上面算好的悬浮位（剑本体离开剑位再飞回）；可同时多把在飞
		if (!flights.isEmpty()) {
			applyFlights( host );
		}

		return true;
	}

	/** 世界坐标，0 为主剑。读取与 follow 相同的格挡/悬浮基准，不受临时飞行覆盖。 */
	PointF slot( CharSprite host, int index ) {
		int i = Math.max( 0, Math.min( index, SLOTS.length - 1 ) );
		float s = HeroSprite.JIANXIAN_SCALE;
		float cx = host.x + HeroSprite.JIANXIAN_FRAME_WIDTH * s * 0.5f;
		float cy = host.y + HeroSprite.JIANXIAN_FRAME_HEIGHT * s * 0.5f;
		com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero =
				com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;
		if (hero != null && com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
				.isFormationGuarding( hero )) {
			if (i == 0) return new PointF( cx, cy );
			int tier = (i - 1) / 2;
			return new PointF( cx + (i % 2 == 1 ? -1 : 1) * (7f + 5f * tier) * s,
					cy + (5f + 2f * tier) * s );
		}
		float phase = Game.timeTotal * BOB_SPEED;
		float bob = (float)Math.sin( i == 0 ? phase : phase * 0.75f + 1.3f ) * BOB_AMP;
		return new PointF( cx + SLOTS[i][0], cy + SLOTS[i][1] + bob );
	}

	void draw() {
		sword.draw();
		for (ItemSprite e : extra) {
			if (e.visible) e.draw();
		}
	}
}
