/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 黑暗机器人·共用精灵基类（DarkBotSprite）：
 *  - 暗红机油血迹（blood）；
 *  - 出场护盾光环（link 时同步 State.SHIELDED）；
 *  - 头顶标记：均伤 > 20 显示红色重锤，均伤 >= 30 改为红色镰刀，
 *    仅在"存活且有索敌目标"时显示（照 UndeadQueenSprite.showScytheMark 漂浮表现）。
 * 行走/飞行两精灵改为继承本类，避免重复实现。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkBot;
import com.watabou.noosa.Game;

public abstract class DarkBotSprite extends MobSprite {

	/** 均伤 > 20 显示重锤 */
	private static final float MARK_HAMMER_MIN = 20f;
	/** 均伤 >= 30 显示镰刀（替换重锤） */
	private static final float MARK_SCYTHE_MIN = 30f;

	/** 0 = 无标记 / 1 = 重锤 / 2 = 镰刀 */
	private int markType = 0;
	private ItemSprite mark = null;
	private float markTime = 0f;

	//机器：暗红机油（与素材死亡帧自带的红色碎片一致）
	@Override
	public int blood() {
		return 0xFF7A1010;
	}

	//挂接后同步出场护盾光环（照 ShieldSkeletonSprite.link 同步外观的先例）
	@Override
	public void link( Char ch ) {
		super.link( ch );
		if (ch instanceof DarkBot && ((DarkBot) ch).hasSpawnShield()) {
			add( State.SHIELDED );
		}
	}

	@Override
	public void update() {
		super.update();

		int desired = 0;
		if (ch instanceof DarkBot && ch.isAlive() && ((DarkBot) ch).hasCombatTarget()) {
			float avg = ((DarkBot) ch).avgDamage();
			if (avg >= MARK_SCYTHE_MIN) {
				desired = 2;
			} else if (avg > MARK_HAMMER_MIN) {
				desired = 1;
			}
		}

		if (desired != markType) {
			clearMark();
			markType = desired;
		}

		//延迟创建（parent 尚未就绪时不丢状态）
		if (markType != 0 && mark == null && parent != null) {
			mark = new ItemSprite(
					markType == 2 ? ItemSpriteSheet.WAR_SCYTHE : ItemSpriteSheet.HEAVY_HAMMER, null );
			mark.hardlight( 0xFF5555 );
			parent.add( mark );
			markTime = 0f;
		}

		//上下略微漂浮
		if (mark != null) {
			markTime += Game.elapsed;
			mark.x = x + width() * 0.5f - mark.width() * 0.5f;
			mark.y = y - 16f + (float) Math.sin( markTime * 4f ) * 1.5f;
		}
	}

	private void clearMark() {
		if (mark != null) {
			mark.killAndErase();
			mark = null;
		}
	}

	@Override
	public void kill() {
		clearMark();
		markType = 0;
		super.kill();
	}
}