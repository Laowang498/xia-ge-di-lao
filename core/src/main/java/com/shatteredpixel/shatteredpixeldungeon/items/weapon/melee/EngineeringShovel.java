/*
 * 虾哥地牢 —— 机关师初始武器「工程铲」（M5 重制 F0 基础物品层 / F1 挖掘）
 *
 * 数值：1 阶近战武器，基础伤害 1~7，需求 10 点力量（tier=1 → 8+1*2=10）。
 * 成长：每级最小/最大各 +1（L+0 = 1~7，L+1 = 2~8 ……）。
 *
 * 交互（F1）：
 *  - 可挖掘/攻击敌人；可铲除草皮预防火灾；
 *  - 可对土堆（DIRT_MOUND）挖掘，复用 DirtMound 的结算；
 *  - 可挖开坟墓（TOMB），走 Heap.open 现有路径，装备时不会出现鬼魂（见 Heap）；
 *  - 可放快捷栏快捷挖掘（无需装备也可使用），1 格内没有可挖目标时只提示、不消耗回合。
 *
 * 图标：先复用铁铲图集常量占位，待专属图标审核通过后替换。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DirtMound;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.EngineerDevicePlacement;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.EngineeringSnareTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.EngineeringSpikeTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;

import java.util.ArrayList;

public class EngineeringShovel extends MeleeWeapon {

	{
		image = ItemSpriteSheet.IRON_SHOVEL; // 占位：专属图标审核后再替换
		hitSound = Assets.Sounds.HIT;
		hitSoundPitch = 1.1f;

		tier = 1;
		bones = false;
	}

	//本武器不提供决斗家武技：隐藏武技按钮，避免出现 NO TEXT 的无效按钮
	@Override
	public boolean hasDuelistAbility() {
		return false;
	}

	@Override
	public int min(int lvl) {
		return 1 + Math.max(0, lvl);
	}

	@Override
	public int max(int lvl) {
		return 7 + Math.max(0, lvl);
	}

	//==================== F1 挖掘 ====================

	public static final String AC_DIG = "DIG";

	/** 挖草坪 1 回合；挖土堆复用 DirtMound 的 3 回合口径。 */
	private static final float DIG_GRASS_TURNS = 1f;
	private static final float DIG_MOUND_TURNS = 3f;

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		//无需装备也能挖掘（快捷栏同样依赖 defaultAction）
		actions.add(AC_DIG);
		return actions;
	}

	@Override
	public String defaultAction() {
		//快捷栏点击直接进入挖掘选格；可用性由 execute()/dig() 校验
		return AC_DIG;
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);

		if (AC_DIG.equals(action)) {
			if (!hasDiggableTarget(hero)) {
				GLog.w(Messages.get(this, "no_target"));
				return;
			}
			curUser = hero;
			curItem = this;
			GameScene.selectCell(digSelector);
		}
	}

	protected CellSelector.Listener digSelector = new CellSelector.Listener() {
		@Override
		public void onSelect(Integer target) {
			if (target != null && curItem instanceof EngineeringShovel) {
				((EngineeringShovel) curItem).dig(curUser, target);
			}
		}

		@Override
		public String prompt() {
			return Messages.get(EngineeringShovel.class, "prompt");
		}
	};

	/** 身边 1 格（8 方向、不含脚下）是否有可见的可挖目标。 */
	private boolean hasDiggableTarget(Hero hero) {
		if (Dungeon.level == null) return false;
		for (int n : PathFinder.NEIGHBOURS8) {
			int cell = hero.pos + n;
			if (cell < 0 || cell >= Dungeon.level.length()) continue;
			if (Dungeon.level.distance(hero.pos, cell) != 1) continue;
			if (!Dungeon.level.heroFOV[cell]) continue;
			if (isDiggable(cell)) return true;
		}
		return false;
	}

	private boolean isDiggable(int cell) {
		if (Dungeon.level.traps.get(cell) instanceof EngineeringSnareTrap
				|| Dungeon.level.traps.get(cell) instanceof EngineeringSpikeTrap) {
			return true;
		}
		int terr = Dungeon.level.map[cell];
		if (terr == Terrain.GRASS || terr == Terrain.HIGH_GRASS || terr == Terrain.FURROWED_GRASS) {
			return true;
		}
		Heap heap = Dungeon.level.heaps.get(cell);
		return heap != null && (heap.type == Heap.Type.DIRT_MOUND || heap.type == Heap.Type.TOMB);
	}

	/**
	 * 挖掘指定格：草坪 → 普通土地（1 回合）；土堆 → DirtMound 结算（3 回合）；
	 * 坟墓 → Heap.open（1 回合，工程铲装备时不生成鬼魂）。
	 * 目标不合法时只提示，不消耗回合。
	 */
	public void dig(Hero hero, int cell) {
		if (cell == hero.pos) {
			GLog.w(Messages.get(this, "no_target"));
			return;
		}
		if (!Dungeon.level.adjacent(hero.pos, cell)) {
			GLog.w(Messages.get(this, "too_far"));
			return;
		}
		if (!Dungeon.level.heroFOV[cell]) {
			GLog.w(Messages.get(this, "no_dig"));
			return;
		}

		//机关师装置：可被任意铲子挖回
		if (EngineerDevicePlacement.retrieve(hero, cell)) {
			return;
		}

		int terr = Dungeon.level.map[cell];
		if (terr == Terrain.GRASS || terr == Terrain.HIGH_GRASS || terr == Terrain.FURROWED_GRASS) {
			Level.set(cell, Terrain.EMPTY);
			GameScene.updateMap(cell);
			if (Dungeon.level.heroFOV[cell]) {
				CellEmitter.get(cell).burst(LeafParticle.GENERAL, 6);
				Dungeon.observe();
			}
			Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG);
			hero.sprite.operate(cell);
			GLog.p(Messages.get(this, "grass_done"));
			hero.spendAndNext(EngineerTalentFuncs.actionTime(hero, DIG_GRASS_TURNS));
			//仅草坪挖掘分支回调，供 F5 接入「浆果采集 / 更深的挖掘 / 挖掘打击」
			EngineerTalentFuncs.onDig(hero, cell);
			return;
		}

		Heap heap = Dungeon.level.heaps.get(cell);
		if (heap != null && heap.type == Heap.Type.DIRT_MOUND) {
			Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG);
			hero.sprite.operate(cell);
			if (DirtMound.digOpen(heap)) {
				//有奖励：转普通堆让物品落地（与 DirtMound.blastOpen 一致）
				heap.type = Heap.Type.HEAP;
				if (heap.sprite != null) {
					heap.sprite.link();
					heap.sprite.drop();
				}
			}
			hero.spendAndNext(EngineerTalentFuncs.actionTime(hero, DIG_MOUND_TURNS));
			EngineerTalentFuncs.onAnyDig(hero);
			return;
		}

		if (heap != null && heap.type == Heap.Type.TOMB) {
			Sample.INSTANCE.play(Assets.Sounds.TOMB);
			hero.sprite.operate(cell);
			//走 Heap 现有墓碑路径（含「工程铲装备时不出鬼魂」判定）
			heap.open(hero);
			hero.spendAndNext(EngineerTalentFuncs.actionTime(hero, 1f));
			EngineerTalentFuncs.onAnyDig(hero);
			return;
		}

		GLog.w(Messages.get(this, "no_dig"));
	}
}
