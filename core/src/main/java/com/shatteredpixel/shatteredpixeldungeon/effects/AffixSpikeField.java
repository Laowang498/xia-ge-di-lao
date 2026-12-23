/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 词条「地刺」(63) 的地刺场（纯表现 + 伤害结算，2026-10-16，T21）：
 * - 口径（用户 CONFIRMED）：以**受击点为固定中心**、**环绕自身 8 格**（半径 1）生成、**生成即结算**；
 *   下回合半径 +1（上限 2）并**只对新覆盖的格子**再结算一次；共 **2 回合**后消失；
 * - 伤害：范围内 ENEMY 受 `5+[最小DR] ~ 12+[最大DR]` 物理（DR 取英雄当前护甲面板区间）；**自身免伤**（只打 ENEMY）；
 * - 视觉：每格一张 16x16 单图 `Assets.Sprites.AFFIX_SPIKE`（过审版，**不复用尖刺陷阱**），
 *   只为英雄可见格作画；回合结束时统一 `killAndErase`；
 * - 跨层安全：延迟回调用 `Dungeon.level` 同一性校验（换层/读档即作废，与既有词条清理口径一致）。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixArmorSkillFuncs;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;

public final class AffixSpikeField {

	private AffixSpikeField(){
		//工具类：禁止实例化
	}

	/** 半径上限（初始 1 = 环绕 8 格；下回合扩到 2 = 外圈 16 格）。 */
	private static final int MAX_RADIUS = 2;

	/**
	 * 生成地刺场（**生成即结算**）并开始 2 回合计时。
	 * @param hero  受击的英雄（中心 + 伤害基准 DR 的来源）
	 * @param level 生成时的楼层（延迟回调据此校验跨层）
	 */
	public static void spawn( Hero hero, Level level ){
		if (hero == null || hero.sprite == null || hero.sprite.parent == null || level == null) return;

		final int center = hero.pos;
		final Group parent = hero.sprite.parent;
		final ArrayList<Integer> covered = new ArrayList<>();
		final ArrayList<Image> visuals = new ArrayList<>();

		settle( hero, level, parent, center, 1, covered, visuals );

		//下回合：半径 +1（上限 2）→ 只对新覆盖的格子结算
		Actor.addDelayed( new Actor(){
			@Override
			protected boolean act(){
				Actor.remove( this );
				if (Dungeon.level == null || Dungeon.level != level){
					AffixSpikeField.clear( visuals );	//限定到本类，避免解析到继承来的 Actor.clear()
					return true;
				}
				settle( hero, level, parent, center, MAX_RADIUS, covered, visuals );
				//再下回合：地刺消失
				Actor.addDelayed( new Actor(){
					@Override
					protected boolean act(){
						Actor.remove( this );
						AffixSpikeField.clear( visuals );	//限定到本类，避免解析到继承来的 Actor.clear()
						return true;
					}
				}, 1f );
				return true;
			}
		}, 1f );
	}

	/**
	 * 结算某一半径的**环**（Chebyshev 距离 == radius）：对未覆盖格画图 + 对格内 ENEMY 结算物理伤害。
	 * 自身格（radius 0）不在任何环里 ⇒ 天然不伤害英雄本人。
	 */
	private static void settle( Hero hero, Level level, Group parent, int center, int radius,
								ArrayList<Integer> covered, ArrayList<Image> visuals ){
		int w = level.width();
		int cx = center % w;
		int cy = center / w;
		int hits = 0;

		for (int dy = -radius; dy <= radius; dy++){
			for (int dx = -radius; dx <= radius; dx++){
				if (Math.max( Math.abs( dx ), Math.abs( dy ) ) != radius) continue;	//只取该半径的环
				int x = cx + dx, y = cy + dy;
				if (x < 0 || y < 0 || x >= w) continue;
				int cell = y * w + x;
				if (cell < 0 || cell >= level.length()) continue;
				if (covered.contains( cell )) continue;
				covered.add( cell );

				//视觉：只为英雄可见格作画（不可见格照常结算，避免"看不见却被打"的信息缺失）
				if (level.heroFOV != null && cell < level.heroFOV.length && level.heroFOV[cell]){
					Image img = new Image( Assets.Sprites.AFFIX_SPIKE );
					PointF p = DungeonTilemap.raisedTileCenterToWorld( cell );
					img.x = p.x - img.width() / 2f;
					img.y = p.y - img.height() / 2f;
					parent.add( img );
					visuals.add( img );
				}

				Char ch = Actor.findChar( cell );
				if (ch == null || ch == hero || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY) continue;
				ch.damage( spikeDamage( hero ), new AffixArmorSkillFuncs.AffixSpikeSource() );
				hits++;
			}
		}

		if (hits > 0) GLog.p( "地刺：刺穿 " + hits + " 个敌人！" );
	}

	/** 伤害 = `5+最小DR ~ 12+最大DR`（DR 取英雄当前护甲面板区间；无护甲按 0）。 */
	private static int spikeDamage( Hero hero ){
		int mn = 0, mx = 0;
		if (hero.belongings != null && hero.belongings.armor != null){
			mn = Math.max( 0, hero.belongings.armor.DRMin() );
			mx = Math.max( 0, hero.belongings.armor.DRMax() );
		}
		return Random.IntRange( 5 + mn, 12 + mx );
	}

	/** 地刺消失：移除全部贴图。 */
	private static void clear( ArrayList<Image> visuals ){
		for (Image img : visuals){
			if (img != null) img.killAndErase();
		}
		visuals.clear();
	}
}
