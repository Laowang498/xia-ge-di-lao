package com.shatteredpixel.shatteredpixeldungeon;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.gltextures.TextureCache;
import com.watabou.glwrap.Texture;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.Scene;
import com.watabou.utils.PointF;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;

/**
 * 惊天大变（观察者防守）—— 玩家对自己放置的怪物下达「驻守」指令。
 *
 * 规则（与玩家逐条确认，见 docs/观察者驻守与能量进度条）：
 *   1. 点击自己放的怪（{@link Mob#playerPlaced}）→ 选中该怪，进入「完全冻结」（不移动/不攻击/不用技能）。
 *   2. 选中状态下点击地图一格 → 该格成为驻守点，怪解冻并走向该格；该格显示一个白色倒三角（到达即消失）。
 *   3. 驻守中的怪不自由游荡（游荡目标固定为驻守格），但照常用原版视野发现敌人并追击/攻击；
 *      敌人死亡或跟丢后自动走回驻守点。逻辑全在 {@link Mob} 里（garrisonCell / spectatorFrozen），本类只管"下令"。
 *   4. 选中中 / 驻守中的怪，头顶显示一个白色倒三角。
 *   5. 同一时刻只允许选中一只；点另一只玩家怪 = 切换选中；再点当前选中的本人 = 取消选中并解除驻守，恢复自由。
 *   6. 只能操作玩家自己放的怪；引擎原生怪 / 英雄不可选中。
 *
 * 隔离：所有入口都在 {@link SpectatorMode#active} 下；正常游玩永远走不到这里。
 * 线程：点击与标记渲染都在渲染线程；{@link Mob} 里那两个字段是 volatile，actor 线程能立刻读到。
 */
public class SpectatorGarrison {

	private SpectatorGarrison(){}

	/** 当前被选中的玩家怪（同时最多一只）。 */
	private static Mob selected = null;

	/** 头顶白三角：选中中 / 驻守中的怪各一个，跟随其精灵。 */
	private static final HashMap<Mob, Image> headMarks = new HashMap<>();
	/** 地面白三角：标在驻守点上；怪到达后移除。 */
	private static final HashMap<Mob, Image> groundMarks = new HashMap<>();

	/** 记账：换层 / 换场景时整批重建（旧图已随旧场景销毁）。 */
	private static Level lastLevel = null;
	private static Scene lastScene = null;

	/** 倒三角贴图（运行时生成、全工程共用一张）。 */
	private static final String TRI_KEY = "spectator_tri_white";
	private static final int TRI_W = 9;
	private static final int TRI_H = 6;

	public static Mob selected() {
		return selected;
	}

	public static boolean isSelected( Mob m ) {
		return m != null && m == selected;
	}

	/**
	 * 观察者点击地图的一格（唯一调用点：CellSelector.select 的观察者拦截分支）。
	 * 返回 true = 这次点击被本系统消费。渲染线程调用。
	 */
	public static boolean handleTap( int cell ) {
		if (!SpectatorMode.active) return false;
		Level lvl = Dungeon.level;
		if (lvl == null) return false;

		//这一格上有没有"玩家放的、活着的怪"
		Mob hit = null;
		if (cell >= 0 && cell < lvl.length()) {
			Char ch = Actor.findChar( cell );
			if (ch instanceof Mob && ch.isAlive() && ((Mob) ch).playerPlaced) hit = (Mob) ch;
		}

		//选中的怪已失效（死亡/换层）→ 先清掉，再按"无选中"处理
		if (selected != null && !isValid( selected )) {
			releaseFreeze( selected );
			selected = null;
		}

		if (selected == null) {
			if (hit != null) {
				selected = hit;
				hit.spectatorFrozen = true;   // 选中即冻结
				GLog.i( hit.name() + " 已被选中（暂停行动），再点地面一格指定驻守点" );
				return true;
			}
			return false;
		}

		Mob a = selected;

		if (hit == a) {
			//再点本人 → 取消选中 + 解除驻守，恢复自由游荡
			releaseFreeze( a );
			a.garrisonCell = -1;
			selected = null;
			GLog.i( a.name() + " 已解除指挥，恢复自由行动" );
			return true;
		}

		if (hit != null) {
			//点另一只玩家怪 → 切换选中（旧的解冻；旧的驻守若在则保留）
			releaseFreeze( a );
			selected = hit;
			hit.spectatorFrozen = true;
			GLog.i( hit.name() + " 已被选中（暂停行动），再点地面一格指定驻守点" );
			return true;
		}

		//点地面 → 下令驻守
		String why = rejectGarrison( lvl, cell, a );
		if (why != null) {
			GLog.w( why );
			return true;   //消费点击，保持选中，允许重新点
		}
		a.garrisonCell = cell;
		releaseFreeze( a );
		selected = null;
		GLog.i( a.name() + " 前往驻守该地点" );
		return true;
	}

	/** 驻守点校验。返回 null = 可以驻守，否则返回给玩家看的原因。 */
	private static String rejectGarrison( Level lvl, int cell, Mob mob ) {
		if (cell < 0 || cell >= lvl.length()) return "这里不能驻守";
		if (lvl.solid[cell] || !lvl.passable[cell]) return "这一格不能驻守（不可通行）";
		Char other = Actor.findChar( cell );
		if (other != null && other != mob) return "这一格已经有角色了";
		return null;
	}

	private static void releaseFreeze( Mob m ) {
		if (m != null) m.spectatorFrozen = false;
	}

	private static boolean isValid( Mob m ) {
		Level lvl = Dungeon.level;
		return m != null && m.isAlive() && lvl != null && lvl.mobs.contains( m );
	}

	private static boolean wantsHead( Mob m ) {
		return isValid( m ) && (m == selected || m.garrisonCell >= 0);
	}

	private static boolean wantsGround( Mob m ) {
		return isValid( m ) && m.garrisonCell >= 0 && m.pos != m.garrisonCell;
	}

	/** 换层 / 退出模式 / 重开一局：清选中（{@link SpectatorMode#reset()} 调用）。 */
	public static void clearSelection() {
		if (selected != null) releaseFreeze( selected );
		selected = null;
	}

	/** 彻底清账：清选中 + 丢标记 + 丢记账。退出模式 / 重开一局时调用。 */
	public static void reset() {
		clearSelection();   //顺带解除冻结，避免退出模式时留下被冻住的怪
		killAll( headMarks );
		killAll( groundMarks );
		lastLevel = null;
		lastScene = null;
	}

	/**
	 * 每帧 reconcile（唯一调用点：GameScene 里挂的 Overlay.update）。
	 * 负责：换层/换场重建、选中失效清理、头顶/地面标记的创建、跟随、移除。
	 */
	public static void sync() {
		if (!SpectatorMode.active) return;

		Scene scene = Game.scene();
		Level lvl = Dungeon.level;

		if (!(scene instanceof GameScene) || lvl == null) {
			//不在游戏场景（过场 / 读档窗口）：旧图已随旧场景销毁，清账即可。
			//用 clearSelection（会解除冻结）而非直接 selected=null —— 同层换场景返回时怪不会被永久冻住。
			headMarks.clear();
			groundMarks.clear();
			lastLevel = null;
			lastScene = null;
			clearSelection();
			return;
		}

		//换层 / 换场景 → 旧图已随旧场景一起没了，整批重建（选中作废并解除冻结）
		if (lvl != lastLevel || scene != lastScene) {
			headMarks.clear();
			groundMarks.clear();
			lastLevel = lvl;
			lastScene = scene;
			clearSelection();
		}

		//选中失效 → 清
		if (selected != null && !isValid( selected )) {
			releaseFreeze( selected );
			selected = null;
		}

		//头顶白三角
		for (Iterator<Mob> it = headMarks.keySet().iterator(); it.hasNext(); ) {
			Mob m = it.next();
			if (!wantsHead( m )) { erase( headMarks.get( m ) ); it.remove(); }
		}
		for (Mob m : new ArrayList<>( lvl.mobs )) {
			if (!wantsHead( m )) continue;
			CharSprite sp = m.sprite;
			if (sp == null) continue;
			Image img = headMarks.get( m );
			if (img == null) {
				img = triangle();
				GameScene.effectOverFog( img );   // 角色层之上、雾之上
				headMarks.put( m, img );
			}
			img.x = sp.x + (sp.width() - img.width) / 2f;
			img.y = sp.y - img.height - 1f;
			img.visible = sp.visible;
		}

		//地面白三角（驻守点，到达即消失）
		for (Iterator<Mob> it = groundMarks.keySet().iterator(); it.hasNext(); ) {
			Mob m = it.next();
			if (!wantsGround( m )) { erase( groundMarks.get( m ) ); it.remove(); }
		}
		for (Mob m : new ArrayList<>( lvl.mobs )) {
			if (!wantsGround( m )) continue;
			Image g = groundMarks.get( m );
			if (g == null) {
				g = triangle();
				GameScene.addTrapGhost( g );      // 地面之上、角色之下
				groundMarks.put( m, g );
			}
			PointF c = DungeonTilemap.tileCenterToWorld( m.garrisonCell );
			g.x = c.x - g.width / 2f;
			g.y = c.y - g.height / 2f;
		}
	}

	// ── 倒三角贴图与标记 ────────────────────────────────────────

	private static Image triangle() {
		ensureTexture();
		Image img = new Image( TRI_KEY );
		img.camera = null;   // 世界坐标：和特效 / 陷阱残影同一套坐标
		return img;
	}

	private static void ensureTexture() {
		if (TextureCache.contains( TRI_KEY )) return;
		Pixmap pm = TextureCache.create( TRI_KEY, TRI_W, TRI_H ).bitmap;
		pm.setColor( 0x00000000 );
		pm.fill();
		pm.setColor( 0xFFFFFFFF );   // 纯白
		pm.fillTriangle( 0, 0, TRI_W - 1, 0, TRI_W / 2, TRI_H - 1 );   // 倒三角
		TextureCache.get( TRI_KEY ).filter( Texture.NEAREST, Texture.NEAREST );
	}

	private static void erase( Image img ) {
		if (img == null) return;
		if (img.parent != null) img.killAndErase();
		else img.kill();
	}

	private static void killAll( HashMap<Mob, Image> map ) {
		for (Image img : map.values()) erase( img );
		map.clear();
	}
}
