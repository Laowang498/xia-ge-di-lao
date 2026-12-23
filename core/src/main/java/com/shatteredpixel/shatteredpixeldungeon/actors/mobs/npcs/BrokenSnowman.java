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
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

/*
 * 雪原「残破的雪人」事件房核心交互体（纯交互静态 NPC，非战斗单位）。
 *
 * 交互状态机（对齐 DESIGN §5.1）：
 *   INIT      --首次交互-->  弹提示「你能帮我修补身体吗…」+ 本层随机空地刷 5~7 个雪球
 *   PROMPTED  --背包雪球<4--> 弹「用这些不够啊...」（不扣任何雪球、不改状态）
 *   PROMPTED  --背包雪球>=4--> 恰扣 4 个、贴图切完整、挂 SnowmanRepair 驱动延迟演出
 *   REPAIRING --延迟1回合-->  地图漂浮文字「谢谢你」
 *   THANKED   --再延迟2回合--> 原地生成雪宝箱 + 雪人淡出消失
 *
 * 关键实现口径（实测确认，勿照抄 DESIGN 旧稿）：
 *  1) Room 无 createMobs()：雪人由 {@link BrokenSnowmanRoom#paint} 在生成期放入 level.mobs。
 *  2) Char.add(Buff) 才是真正的入队点：add() 覆写必须把 SnowmanRepair 转发给 super.add()，
 *     否则 Buff 既不在 buffs 列表也不在 Actor 队列，永不 tick（其余 buff 一律免疫返回 false）。
 *  3) Actor.spend 是相对累加（time += t），框架不自动推进时间 →
 *     begin(){spend(1f)} / act#1{spend(2f)} 天然实现「延迟1回合 → 再延迟2回合」。
 *  4) 不覆写 act()：NEUTRAL + PASSIVE 状态下 NPC/Mob 的基类 act() 每回合 spend(TICK)，
 *     覆写 act(){return true;} 会退化为 Actor 级 diactivate()，导致雪人永不再醒来。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.SnowChest;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Snowball;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BrokenSnowmanSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.utils.Bundle;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class BrokenSnowman extends NPC {

	{
		spriteClass = BrokenSnowmanSprite.class;
	}

	// —— 状态（全部存档，旧档缺键一律 false 兜底）——
	/** 首次提示是否已弹（该提示不重复；雪人仍可继续交互） */
	public boolean prompted = false;
	/** 本层雪球是否已生成（幂等位，读档后再交互不重放） */
	public boolean snowballsSpawned = false;
	/** 是否已修复（贴图已切完整、演出已开始） */
	public boolean repaired = false;
	/** 是否已消失（宝箱已出；读档不重复出箱） */
	public boolean gone = false;

	// —— 纯交互物：不可被攻击 / 不被索敌 / 不挂负面 buff ——

	@Override
	public int defenseSkill( Char enemy ) {
		return INFINITE_EVASION;
	}

	@Override
	public void damage( int dmg, Object src ) {
		//do nothing：不可受伤
	}

	/**
	 * 仅放行自身的修复演出计时器；其余 buff 一律免疫。
	 * 注意：必须转发 super.add(buff)，否则 Buff 不会进入 buffs 列表与 Actor 队列。
	 */
	@Override
	public boolean add( Buff buff ) {
		if (buff instanceof SnowmanRepair) {
			return super.add( buff );
		}
		return false;
	}

	// —— 交互入口 ——

	@Override
	public boolean interact( Char c ) {

		if (repaired || gone) {
			//已修复/已消失：无更多可交互内容
			return true;
		}

		if (!prompted) {
			//首次交互：弹提示，并在本层随机可达空地刷 5~7 个雪球
			sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "prompt" ) );
			if (c == Dungeon.hero) {
				spawnSnowballs();
				Dungeon.hero.spendAndNext( 1f );
			}
			prompted = true;
			return true;
		}

		if (c != Dungeon.hero) {
			return true;
		}

		Hero hero = Dungeon.hero;

		// 统计背包（含装备槽）里的雪球总数
		ArrayList<Snowball> stacks = hero.belongings.getAllItems( Snowball.class );
		int count = 0;
		for (Snowball sb : stacks) {
			count += sb.quantity();
		}

		if (count < 4) {
			sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "insufficient" ) );
			hero.spendAndNext( 1f );
			return true;
		}

		// 恰扣 4 个雪球：先收集快照再修改，避免遍历时并发修改
		int need = 4;
		for (Snowball sb : stacks) {
			if (need <= 0) {
				break;
			}
			int take = Math.min( need, sb.quantity() );
			if (take >= sb.quantity()) {
				// 整堆移除：装备槽需先摘除，容器的 detachAll 对不在容器内的物品不生效
				if (hero.belongings.weapon == sb) {
					hero.belongings.weapon = null;
				} else if (hero.belongings.secondWep == sb) {
					hero.belongings.secondWep = null;
				} else if (hero.belongings.thrownWeapon == sb) {
					hero.belongings.thrownWeapon = null;
				} else {
					sb.detachAll( hero.belongings.backpack );
				}
			} else {
				sb.quantity( sb.quantity() - take );
			}
			need -= take;
		}
		Item.updateQuickslot();

		// 修复：贴图切完整帧，并挂上延迟演出计时器
		repaired = true;
		if (sprite instanceof BrokenSnowmanSprite) {
			((BrokenSnowmanSprite) sprite).showRepaired();
		}
		SnowmanRepair rep = Buff.affect( this, SnowmanRepair.class );
		if (rep != null) {
			rep.begin();
		}

		hero.spendAndNext( 1f );
		return true;
	}

	/** 本层随机可达空地刷 5~7 个雪球（避开门口/楼梯/出口、既有堆、雪人自身格、未开启的锁房）。 */
	private void spawnSnowballs() {

		if (snowballsSpawned) {
			return;
		}
		snowballsSpawned = true;

		ArrayList<Integer> candidates = new ArrayList<>();
		for (int i = 0; i < Dungeon.level.length(); i++) {

			if (!Dungeon.level.passable[i]) {
				continue;
			}
			int t = Dungeon.level.map[i];
			if (t == Terrain.DOOR || t == Terrain.OPEN_DOOR
					|| t == Terrain.LOCKED_DOOR || t == Terrain.SECRET_DOOR
					|| t == Terrain.CRYSTAL_DOOR || t == Terrain.HERO_LKD_DR
					|| t == Terrain.ENTRANCE || t == Terrain.ENTRANCE_SP
					|| t == Terrain.EXIT || t == Terrain.LOCKED_EXIT
					|| t == Terrain.UNLOCKED_EXIT) {
				continue;
			}
			if (Dungeon.level.heaps.get( i ) != null) {
				continue;
			}
			if (i == pos) {
				continue;
			}
			// 未开启的锁房里刷雪球会拿不到，排除
			if (Dungeon.level.isInUnopenedLockedRoom( i )) {
				continue;
			}

			candidates.add( i );
		}

		if (candidates.isEmpty()) {
			return;
		}

		int n = Math.min( Random.IntRange( 5, 7 ), candidates.size() );
		for (int k = 0; k < n; k++) {
			int cell = candidates.remove( Random.Int( candidates.size() ) );
			Dungeon.level.drop( new Snowball(), cell );
		}
	}

	/** 修复演出终点：原地生成雪宝箱 + 雪人淡出消失（由 {@link SnowmanRepair} 第 2 阶段调用）。 */
	public void finishRepair() {

		if (gone) {
			return;
		}
		gone = true;

		HP = 0;
		destroy();
		if (sprite != null) {
			sprite.die();
		}

		// 原地生成雪宝箱（普通宝箱内容 + 额外 3% 冰霜法典 / 10% 雪球 1~5）
		SnowChest.drop( pos );
	}

	// —— 存档 ——

	private static final String PROMPTED           = "prompted";
	private static final String SNOWBALLS_SPAWNED  = "snowballs_spawned";
	private static final String REPAIRED           = "repaired";
	private static final String GONE               = "gone";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( PROMPTED, prompted );
		bundle.put( SNOWBALLS_SPAWNED, snowballsSpawned );
		bundle.put( REPAIRED, repaired );
		bundle.put( GONE, gone );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		prompted = bundle.contains( PROMPTED ) && bundle.getBoolean( PROMPTED );
		snowballsSpawned = bundle.contains( SNOWBALLS_SPAWNED ) && bundle.getBoolean( SNOWBALLS_SPAWNED );
		repaired = bundle.contains( REPAIRED ) && bundle.getBoolean( REPAIRED );
		gone = bundle.contains( GONE ) && bundle.getBoolean( GONE );
	}

	/**
	 * 修复演出计时器（挂在雪人身上，随宿主一并存档）。
	 * 阶段 1：延迟 1 回合 → 地图漂浮文字「谢谢你」，并再推迟 2 回合；
	 * 阶段 2：再延迟 2 回合 → 原地出雪宝箱，雪人淡出消失。
	 */
	public static class SnowmanRepair extends Buff {

		private int stage = 1;

		/** 挂上后从"延迟 1 回合"开始计时。 */
		public void begin() {
			stage = 1;
			spend( 1f );
		}

		@Override
		public boolean act() {

			BrokenSnowman snowman = (target instanceof BrokenSnowman) ? (BrokenSnowman) target : null;
			if (snowman == null || snowman.gone) {
				detach();
				return true;
			}

			if (stage == 1) {
				PointF p = DungeonTilemap.raisedTileCenterToWorld( snowman.pos );
				FloatingText.show( p.x, p.y, snowman.pos,
						Messages.get( BrokenSnowman.class, "thanks" ), CharSprite.NEUTRAL );
				stage = 2;
				spend( 2f );
			} else {
				snowman.finishRepair();
				detach();
			}

			return true;
		}

		private static final String STAGE = "stage";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( STAGE, stage );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			stage = bundle.contains( STAGE ) ? bundle.getInt( STAGE ) : 1;
		}
	}
}
