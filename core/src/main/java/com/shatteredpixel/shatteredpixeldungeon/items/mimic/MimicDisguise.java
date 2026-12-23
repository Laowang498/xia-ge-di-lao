/*
 * 拟态怪：伪装物品（化身物品）的通用契约。
 * 武器/防具/药水/卷轴四种“委托包装类”实现本接口，统一提供显型入口。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.mimic;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MimicDoppel;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.mimic.MimicDoppelSpawner;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;

public interface MimicDisguise {

	/** 拟态怪载荷；null 表示这不是拟态怪化身。 */
	MimicPayload mimicPayload();

	/** 是否为“尚未显型”的拟态怪化身（显型过的化身物品不再拦炼金/能量转化）。 */
	default boolean isUnrevealedMimic() {
		MimicPayload p = mimicPayload();
		return p != null && !p.revealed;
	}

	/** 生成层（未显型的化身才有意义；用于显型时决定拟态怪属性）。 */
	default int mimicDepth() {
		MimicPayload p = mimicPayload();
		return p == null ? Dungeon.depth : p.depth;
	}

	/**
	 * 触发显型：移除化身物品（无掉落）+ 在指定格生成拟态怪实体。
	 * cell < 0 表示自动选点（英雄相邻空格 → 就近可达 → 脚下）。
	 */
	default void triggerReveal(Hero hero, int cell) {
		reveal((Item) this, mimicPayload(), hero, cell);
	}

	/** 共享显型实现（四种包装类复用，避免重复代码）。 */
	static void reveal(Item self, MimicPayload payload, Hero hero, int cell) {

		if (self == null || payload == null || payload.revealed) {
			return;
		}

		// BUG 修复（2026-10-17，android 实机崩溃日志）：**当前场景不是 GameScene 时一律不显形**。
		// 触发场景：Dungeon.win() 在结算过场里批量鉴定背包（Belongings.identify）→ 拟态药水被鉴定 →
		// 此时 GameScene 已销毁（GameScene.scene == null、Game.scene() 为结局场景），若照常显形会在过场里
		// 生成拟态怪实体并立刻突袭英雄（MimicDoppel.instantStrike → Hero.damage），英雄受伤又触发护甲词条
		// 特效（66 电爆 → CellEmitter.get → GameScene.emitter() 返回 null）→ NullPointerException 崩溃。
		// 此类上下文（结算/结局/换场景过场）里本就没有可玩场景，直接跳过显形；
		// **不置 payload.revealed**：若之后在正常场景里再被鉴定，仍会正常显形。
		if (!(com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.scene()
				instanceof com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene)) {
			return;
		}

		payload.revealed = true;

		// 1) 从英雄的装备栏/背包中移除化身物品（无掉落）
		boolean armorChanged = false;
		if (hero != null && hero.belongings != null) {
			if (hero.belongings.weapon == self) {
				hero.belongings.weapon = null;
			}
			if (hero.belongings.secondWep == self) {
				hero.belongings.secondWep = null;
			}
			if (hero.belongings.armor == self) {
				hero.belongings.armor = null;
				armorChanged = true;
			}
			self.detachAll(hero.belongings.backpack);
			hero.updateHT(false);
		}
		if (armorChanged && hero != null && hero.sprite instanceof HeroSprite) {
			((HeroSprite) hero.sprite).updateArmor();
		}

		// 2) 落点：显式指定格优先（投掷落点），否则自动选点
		int spawnCell = -1;
		if (cell >= 0 && Dungeon.level != null && cell < Dungeon.level.length()
				&& Dungeon.level.passable[cell]
				&& !Dungeon.level.isInUnopenedLockedRoom(cell)
				&& Actor.findBlockingChar(cell) == null) {
			spawnCell = cell;
		}
		if (spawnCell < 0) {
			spawnCell = MimicDoppelSpawner.adjacentFreeCell(hero);
		}

		// 3) 生成拟态怪实体（显型态：虚影宝箱怪）
		MimicDoppel mob = MimicDoppel.spawnRevealed(payload.depth, spawnCell);
		if (mob != null && hero != null) {
			mob.setChase(hero);
		}
	}
}
