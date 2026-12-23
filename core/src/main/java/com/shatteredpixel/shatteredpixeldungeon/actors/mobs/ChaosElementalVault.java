/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 自定义怪：混沌元素（电元素，宝库守卫的支援单位）。
 * - 属性：HP/HT=30，defenseSkill=5（drRoll 2~5），EXP=0，不主动攻击。
 * - 行为（重写 act()）：不攻击玩家；朝守卫 VaultGuardRobot 移动，
 *     当相邻（距离<=1）时为守卫一次性充能（+15 血并给守卫上「过载」6 回合），随后自身消散。
 * - 若守卫死亡/不存在，则原地停留。
 * - 受击电击：重写 defenseProc()，被命中后在 1 格正交十字(上下左右) 内的敌人施放 6~12 电流伤害。
 * - 通过 master/masterId 关联守卫（序列化存 masterId，读档后按 id 重找）。
 * - 精灵：原版混沌元素球形贴图（ElementalSprite.Chaos，不调用 zap 以免回调强转）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ElementalSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public class ChaosElementalVault extends Mob {

	{
		//元素球：复用原版混沌元素贴图（球形元素，不用 zap 以免回调强转）
		spriteClass = ElementalSprite.Chaos.class;

		HP = HT = 30;
		defenseSkill = 5;

		EXP = 0;
	}

	public VaultGuardRobot master = null;
	public int masterId = 0;

	public void setMaster(VaultGuardRobot master) {
		this.master = master;
		this.masterId = (master == null ? 0 : master.id());
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange(2, 5);
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange(2, 5);
	}

	@Override
	public int attackSkill(Char target) {
		return 1; // 混沌元素不主动攻击
	}

	private static final String MASTER_ID = "master_id";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(MASTER_ID, masterId);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains(MASTER_ID)) masterId = bundle.getInt(MASTER_ID);
	}

	private VaultGuardRobot findMaster() {
		for (Mob m : Dungeon.level.mobs) {
			if (m instanceof VaultGuardRobot && m.id() == masterId) {
				return (VaultGuardRobot) m;
			}
		}
		return null;
	}

	@Override
	protected boolean act() {

		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
			fieldOfView = new boolean[Dungeon.level.length()];
			Dungeon.level.updateFieldOfView(this, fieldOfView);
		}

		if (master == null || !master.isAlive()) {
			master = findMaster();
		}

		//守卫不存在/已死亡 -> 原地停留
		if (master == null || !master.isAlive()) {
			spend(TICK);
			return true;
		}

		//朝守卫移动
		int dist = Dungeon.level.distance(pos, master.pos);
		if (dist > 1) {
			int oldPos = pos;
			if (getCloser(master.pos)) {
				spend(1 / speed());
				moveSprite(oldPos, pos);
			} else {
				spend(TICK);
			}
			return true;
		}

		//相邻：一次性充能——回血 + 过载，随后自身消散
		if (master.isAlive()) {
			master.heal(25);
			Buff.prolong(master, OverLoad.class, 6f);
			if (sprite != null && Dungeon.level.heroFOV[pos]) {
				sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE, "+25HP");
			}
			Sample.INSTANCE.play(Assets.Sounds.LIGHTNING);
			spend(TICK);
			//充能完毕：消散（无尸体无掉落）
			destroy();
			if (sprite != null) sprite.killAndErase();
			return true;
		}
		spend(TICK);
		return true;
	}

	//受击电击：随机「正交十字 4 格」或「对角 X 形 4 格」二选一
	@Override
	public int defenseProc(Char enemy, int damage) {
		int d = super.defenseProc(enemy, damage);
		if (isAlive()) {
			Sample.INSTANCE.play(Assets.Sounds.LIGHTNING);
			int[] dirs = (Random.Int( 2 ) == 0) ? PathFinder.NEIGHBOURS4 : diagNeighbours();
			for (int i : dirs) {
				int c = pos + i;
				if (!Dungeon.level.insideMap(c)) continue;
				Char ch = Actor.findChar(c);
				//只电击敌对阵营（玩家），避免误伤贴身的守卫（master 同阵营）
				if (ch != null && ch != this && ch.isAlive() && ch.alignment != alignment) {
					ch.damage(Random.NormalIntRange(6, 12), this);
				}
			}
		}
		return d;
	}

	//对角 X 形 4 格（NEIGHBOURS8 中剔除正交 4 格）
	private static int[] diagNeighbours() {
		int[] diag = new int[4];
		int k = 0;
		for (int i : PathFinder.NEIGHBOURS8) {
			boolean orth = false;
			for (int o : PathFinder.NEIGHBOURS4) {
				if (i == o) { orth = true; break; }
			}
			if (!orth) diag[k++] = i;
		}
		return diag;
	}

	//过载占位标记（FlavourBuff 持续 6 回合）
	public static class OverLoad extends FlavourBuff {
	}
}