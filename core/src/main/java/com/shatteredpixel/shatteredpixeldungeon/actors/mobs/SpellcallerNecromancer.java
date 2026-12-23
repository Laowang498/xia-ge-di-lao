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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char.Alignment;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EtherealForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SpellcallerNecromancerSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.tweeners.AlphaTweener;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Iterator;

/**
 * 唤魔法师：亡灵法师的稀有变种（生成亡灵法师时 3% 替换）。
 *
 * 数值与幽魂法师一致，攻击方式改为：
 * 朝目标方向至多 6 格，当回合尖刺逐格前进，对路径上的敌人造成 17~28 魔法伤害
 * （2026-12-07 玩家口径：基础伤害 +5，无需先标记、下回合才出尖刺）
 * （命中 100，算作攻击伤害；困难词条挑战/精英强敌下额外 5% 最大生命魔法伤害）。
 * 玩家靠近 2 格时只逃跑；召唤冷却 10 回合（初始 3），每次在周围空处召唤 2 个白幽魂
 * （困难词条挑战/精英强敌为 3 个），同时最多 3 个（困难/精英为 6 个）。
 * 2026-11-06 玩家口径：召唤物不再随唤魔法师死亡而死亡（本体死后白幽魂继续留场）。
 */
public class SpellcallerNecromancer extends Necromancer {

	@Override
	public void advanceChessOpening(int turns) {
		summonCooldown = Math.max(0, summonCooldown - turns);
	}

	{
		spriteClass = SpellcallerNecromancerSprite.class;

		//与幽魂法师同数值（HP/闪避/经验/掉落均继承亡灵法师）
		HUNTING = new SpellHunting();
	}

	private boolean casting = false;
	public static final int CHESS_SUMMON_COOLDOWN = 10;
	private int summonCooldown = 3;
	private int spikeCooldown = 0;
	private int teleportCooldown = 0;
	//困难词条挑战：首次受击无实体 / 召唤物死亡后下个自身回合结束无实体
	private boolean firstHitEthereal = false;
	private boolean pendingEthereal = false;
	private ArrayList<Integer> summonIDs = new ArrayList<>();

	private static final int MAX_SUMMONS = 3;
	private static final int MAX_SUMMONS_EMPOWERED = 6;

	private static boolean empowered(){
		return BossAffixFuncs.harderAffixChallenge()
				|| Dungeon.isChallenged(Challenges.CHAMPION_ENEMIES);
	}

	private static int maxSummons(){
		return empowered() ? MAX_SUMMONS_EMPOWERED : MAX_SUMMONS;
	}

	private static int summonsPerCast(){
		return empowered() ? 3 : 2;
	}

	/** 命中数值 100：尖刺只走这一条判定。 */
	@Override
	public int attackSkill(Char target){
		return 100;
	}

	@Override
	protected Char chooseEnemy(){
		//靠近 2 格内即使不在视野也要起身逃跑
		if (chessUnit == null && Dungeon.hero != null && Dungeon.hero.isAlive() && Dungeon.hero.invisible <= 0
				&& Dungeon.level.distance(pos, Dungeon.hero.pos) <= 2){
			state = HUNTING;
			return Dungeon.hero;
		}
		return super.chooseEnemy();
	}

	private static boolean isControl(Buff buff){
		return buff instanceof Paralysis
				|| buff instanceof Frost
				|| buff instanceof MagicalSleep
				|| buff instanceof Sleep
				|| buff instanceof Roots
				|| buff instanceof Charm
				|| buff instanceof Terror
				|| buff instanceof Dread
				|| buff instanceof Vertigo
				|| buff instanceof Amok;
	}

	private boolean controlled(){
		return paralysed > 0
				|| buff(Paralysis.class) != null
				|| buff(Frost.class) != null
				|| buff(MagicalSleep.class) != null
				|| buff(Sleep.class) != null
				|| buff(Roots.class) != null
				|| buff(Charm.class) != null
				|| buff(Terror.class) != null
				|| buff(Dread.class) != null
				|| buff(Vertigo.class) != null
				|| buff(Amok.class) != null;
	}

	@Override
	public boolean add(Buff buff){
		boolean added = super.add(buff);
		//施法被控制立刻打断（不等到下一次行动）
		if (added && casting && isControl(buff)){
			cancelCast();
		}
		return added;
	}

	@Override
	public void die(Object cause){
		//2026-11-06 玩家口径：召唤物不再随本体死亡而死亡（旧口径：同步清空全部白幽魂）
		summonIDs.clear();
		super.die(cause);
	}

	@Override
	protected boolean act(){
		boolean result = super.act();
		//召唤物死亡 → 自身回合结束时获得 1 回合无实体
		if (pendingEthereal){
			pendingEthereal = false;
			if (isAlive()) Buff.prolong(this, EtherealForm.class, 1f);
		}
		return result;
	}

	@Override
	public void damage(int dmg, Object src){
		//困难词条挑战：首次受击获得 2 回合无实体，当次伤害同样只按 1 点结算
		if (dmg > 0 && BossAffixFuncs.harderAffixChallenge() && !firstHitEthereal){
			firstHitEthereal = true;
			Buff.prolong(this, EtherealForm.class, 2f);
		}
		//怪物版无实体：单次伤害降低至 1（EtherealForm 原本只在 Hero.damage 里实现）
		if (dmg > 1 && buff(EtherealForm.class) != null){
			dmg = 1;
		}
		super.damage(dmg, src);
	}

	/** 白幽魂死亡时回调。 */
	void onSummonDied(){
		if (BossAffixFuncs.harderAffixChallenge()){
			pendingEthereal = true;
		}
	}

	private int aliveSummons(){
		int count = 0;
		Iterator<Integer> it = summonIDs.iterator();
		while (it.hasNext()){
			Actor a = Actor.findById(it.next());
			if (a instanceof WhiteWraith && ((WhiteWraith) a).isAlive()){
				count++;
			} else {
				it.remove();
			}
		}
		return count;
	}

	private boolean hasSummonSpace(){
		for (int off : PathFinder.NEIGHBOURS8){
			int cell = pos + off;
			if (Dungeon.level.insideMap(cell)
					&& Dungeon.level.passable[cell]
					&& Actor.findChar(cell) == null){
				return true;
			}
		}
		return false;
	}

	private void beginCast(){
		casting = true;
		summonCooldown = chessRepeatCooldown(CHESS_SUMMON_COOLDOWN);
		Sample.INSTANCE.play(Assets.Sounds.CHARGEUP);
		if (sprite instanceof SpellcallerNecromancerSprite) {
			((SpellcallerNecromancerSprite) sprite).charge();
		}
		spend(TICK);
	}

	private void cancelCast(){
		casting = false;
		if (sprite != null) sprite.idle();
	}

	private void finishCast(){
		casting = false;
		spend(TICK);
		if (sprite != null) sprite.idle();
		CellEmitter.get(pos).burst(Speck.factory(Speck.WOOL), 6);
		Sample.INSTANCE.play(Assets.Sounds.CURSED);

		ArrayList<Integer> free = new ArrayList<>();
		for (int off : PathFinder.NEIGHBOURS8){
			int cell = pos + off;
			if (Dungeon.level.insideMap(cell)
					&& Dungeon.level.passable[cell]
					&& Actor.findChar(cell) == null){
				free.add(cell);
			}
		}
		Random.shuffle(free);

		int toSpawn = Math.min(summonsPerCast(), maxSummons() - aliveSummons());
		if (toSpawn > 0 && !free.isEmpty()) com.shatteredpixel.shatteredpixeldungeon.ChessKit.activeSkillCast(this);
		for (int i = 0; i < toSpawn && i < free.size(); i++){
			WhiteWraith wraith = new WhiteWraith();
			wraith.setSummoner(this);
			wraith.inheritChessFrom(this, true);
			wraith.pos = free.get(i);
			wraith.state = wraith.HUNTING;
			GameScene.add(wraith);
			Dungeon.level.occupyCell(wraith);
			wraith.sprite.alpha(0f);
			//淡入到 0.82（与 WhiteWraithSprite.resetColor 的半透明一致）
			wraith.sprite.parent.add(new AlphaTweener(wraith.sprite, 0.82f, 0.5f));
			SummonTags.markSummoned(wraith);
			summonIDs.add(wraith.id());
		}
	}

	/** 朝目标直线方向至多 6 格，当回合立即逐格释放尖刺（2026-12-07 不再延迟一回合）。 */
	private boolean castSpike(Char target){
		//用原版 Ballistica 取直线：只按 8 方向步进的话，斜向但非 45° 的目标（如 dx=1,dy=3）永远不在路径上
		ArrayList<Integer> cells = new ArrayList<>();
		for (int cell : new Ballistica(pos, target.pos, Ballistica.STOP_SOLID).path){
			if (cell == pos) continue;
			if (Dungeon.level.solid[cell] || cells.size() >= 6) break;
			cells.add(cell);
		}
		if (cells.isEmpty()) return false;

		int[] path = new int[cells.size()];
		for (int i = 0; i < path.length; i++) path[i] = cells.get(i);
		scheduleSpikeWave(this, path);
		//只需一回合：本次施法后下个自身回合即可再次释放
		spikeCooldown = chessCastCooldown(1);
		if (sprite != null) sprite.zap(target.pos);
		spend(TICK);
		return true;
	}

	/** 当回合逐格释放尖刺：按真实秒错开，避免一帧内全部结算。 */
	private static void scheduleSpikeWave(Char caster, int[] path){
		final com.shatteredpixel.shatteredpixeldungeon.levels.Level level = Dungeon.level;
		if (caster == null || !caster.isAlive() || path == null || level == null) return;
		Sample.INSTANCE.play(Assets.Sounds.EVOKER_FANGS);
		for (int i = 0; i < path.length; i++){
			final int cell = path[i];
			Actor.scheduleRealtime(0.07f * i, () -> {
				if (Dungeon.level != level || !caster.isAlive()) return;
				spikeCell(cell, caster);
			});
		}
	}

	/** 玩家贴身时的逃脱技：传送到离玩家正好 5 格的空位，并获得 1 回合无实体。 */
	private boolean teleportAway(Char opponent){
		if (opponent == null || Dungeon.level == null) return false;

		ArrayList<Integer> candidates = new ArrayList<>();
		int size = Dungeon.level.width() * Dungeon.level.height();
		for (int cell = 0; cell < size; cell++){
			if (!Dungeon.level.insideMap(cell) || !Dungeon.level.passable[cell]) continue;
			if (chessUnit != null && !com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isCombatCell(cell)) continue;
			if (Dungeon.level.distance(cell, opponent.pos) != 5) continue;
			if (Actor.findChar(cell) != null) continue;
			candidates.add(cell);
		}
		if (candidates.isEmpty()) return false;

		if (!ScrollOfTeleportation.teleportToLocation(this, Random.element(candidates))) return false;
		Buff.prolong(this, EtherealForm.class, 1f);
		teleportCooldown = chessCastCooldown(6);
		//teleportToLocation 的淡入会把透明度拉到 1，恢复唤魔法师本体的半透明
		Actor.scheduleRealtime(0.5f, () -> {
			if (sprite != null) sprite.alpha(0.85f);
		});
		spend(TICK);
		return true;
	}

	private class SpellHunting extends Mob.Hunting {
		@Override
		public boolean act(boolean enemyInFOV, boolean justAlerted){
			if (chessActiveBlocked()) {
				if (casting) cancelCast();
				return super.act(enemyInFOV, justAlerted);
			}
			if (summonCooldown > 0) summonCooldown--;
			if (spikeCooldown > 0) spikeCooldown--;
			if (teleportCooldown > 0) teleportCooldown--;

			if (enemy == null || !enemy.isAlive()){
				if (casting) cancelCast();
				state = WANDERING;
				target = -1;
				spend(TICK);
				return true;
			}

			boolean seen = enemyInFOV || canSense(enemy);
			enemySeen = seen;

			boolean close = Dungeon.level.distance(pos, enemy.pos) <= 2;

			//施法打断：被控制或玩家贴身
			if (casting){
				if (close || controlled()){
					cancelCast();
				} else {
					finishCast();
					return true;
				}
			}

			//玩家靠近 2 格：优先传送拉开距离，其次只逃跑，不攻击不施法
			if (close){
				if (teleportCooldown <= 0 && teleportAway(chessUnit == null ? Dungeon.hero : enemy)){
					return true;
				}
				int oldPos = pos;
				if (getFurther(enemy.pos)){
					spend(1 / speed());
					//必须走 moveSprite：getFurther 只改逻辑坐标，不跟动画精灵就停在原地（表现为不逃跑/可重叠）
					return moveSprite(oldPos, pos);
				}
				spend(TICK);
				return true;
			}

			if (!seen){
				state = WANDERING;
				target = -1;
				spend(TICK);
				return true;
			}

			if (!controlled() && summonCooldown <= 0 && aliveSummons() < maxSummons() && hasSummonSpace()){
				beginCast();
				return true;
			}

			if (spikeCooldown <= 0 && Dungeon.level.distance(pos, enemy.pos) <= 6 && castSpike(enemy)){
				return true;
			}

			if (Dungeon.level.distance(pos, enemy.pos) > 6){
				int oldPos = pos;
				if (getCloser(enemy.pos)){
					spend(1 / speed());
					return moveSprite(oldPos, pos);
				}
			}

			spend(TICK);
			return true;
		}
	}

	private boolean canSense(Char ch){
		return ch != null && ch.isAlive() && ch.invisible <= 0
				&& Dungeon.level != null
				&& Dungeon.level.distance(pos, ch.pos) <= 6;
	}

	/** 魔法伤害来源：登记到 AntiMagic 以走魔法减免/魔法飘字，并算作「攻击伤害」。 */
	public static class SpikeMagic {}

	/** 下一回合逐格前进的尖刺波。 */
	public static class DelayedSpike extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff {

		private int[] cells;

		public void setCells(ArrayList<Integer> cells){
			this.cells = new int[cells.size()];
			for (int i = 0; i < cells.size(); i++){
				this.cells[i] = cells.get(i);
			}
		}

		@Override
		public boolean act(){
			//旧存档中已挂起的延迟尖刺：读档后仍按下回合释放
			scheduleSpikeWave(target, cells);
			detach();
			return true;
		}

		private static final String CELLS = "cells";

		@Override
		public void storeInBundle(Bundle bundle){
			super.storeInBundle(bundle);
			bundle.put(CELLS, cells);
		}

		@Override
		public void restoreFromBundle(Bundle bundle){
			super.restoreFromBundle(bundle);
			cells = bundle.getIntArray(CELLS);
		}
	}

	private static void spikeCell(int cell, Char caster){
		if (Dungeon.level == null || !Dungeon.level.insideMap(cell)) return;

		if (Dungeon.level.heroFOV[cell] && Dungeon.hero != null
				&& Dungeon.hero.sprite != null && Dungeon.hero.sprite.parent != null){
			final Image img = new Image(Assets.Sprites.AFFIX_SPIKE);
			PointF p = DungeonTilemap.raisedTileCenterToWorld(cell);
			img.x = p.x - img.width() / 2f;
			img.y = p.y - img.height() / 2f;
			Dungeon.hero.sprite.parent.add(img);
			//同样按真实秒移除，否则 0.45 个游戏回合同样会被一帧内清掉，等于没有特效
			Actor.scheduleRealtime(0.35f, img::killAndErase);
		}

		Char ch = Actor.findChar(cell);
		if (ch == null || ch == caster || !ch.isAlive()
				|| ch.alignment == caster.alignment
				|| ch.alignment == Alignment.NEUTRAL){
			return;
		}

		if (Char.hit(caster, ch, 1f, false)){
			//2026-12-07 玩家口径：基础伤害 +5（12~23 → 17~28）
			int dmg = Random.NormalIntRange(17, 28);
			if (empowered()){
				dmg += Math.max(1, Math.round(ch.HT * 0.05f));
			}
			Sample.INSTANCE.play(Assets.Sounds.HIT_STAB, 0.6f);
			if (caster instanceof Mob && ((Mob)caster).chessUnit != null) {
				Mob mob = (Mob)caster;
				//对弈棋子技能伤害统一 3~10，本次尖刺在此口径上额外 +5（2026-12-07 玩家口径）
				int chessDamage = mob.chessSkillDamage(dmg);
				if (!mob.chessSummon) chessDamage += 5;
				mob.dealChessSkillDamage(ch, chessDamage, new SpikeMagic());
			} else {
				ch.damage(dmg, new SpikeMagic());
			}
			if (ch == Dungeon.hero && !ch.isAlive()){
				Badges.validateDeathFromEnemyMagic();
				Dungeon.fail(caster);
				GLog.n(Messages.capitalize(Messages.get(Char.class, "kill", caster.name())));
			}
		}
	}

	private static final String CASTING = "casting";
	private static final String SUMMON_CD = "summon_cd";
	private static final String SPIKE_CD = "spike_cd";
	private static final String TELE_CD = "teleport_cd";
	private static final String FIRST_HIT_ETHEREAL = "first_hit_ethereal";
	private static final String PENDING_ETHEREAL = "pending_ethereal";
	private static final String SUMMON_IDS = "summon_ids";

	@Override
	public void storeInBundle(Bundle bundle){
		super.storeInBundle(bundle);
		bundle.put(CASTING, casting);
		bundle.put(SUMMON_CD, summonCooldown);
		bundle.put(SPIKE_CD, spikeCooldown);
		bundle.put(TELE_CD, teleportCooldown);
		bundle.put(FIRST_HIT_ETHEREAL, firstHitEthereal);
		bundle.put(PENDING_ETHEREAL, pendingEthereal);
		int[] ids = new int[summonIDs.size()];
		for (int i = 0; i < ids.length; i++) ids[i] = summonIDs.get(i);
		bundle.put(SUMMON_IDS, ids);
	}

	@Override
	public void restoreFromBundle(Bundle bundle){
		super.restoreFromBundle(bundle);
		casting = bundle.getBoolean(CASTING);
		summonCooldown = bundle.getInt(SUMMON_CD);
		spikeCooldown = bundle.getInt(SPIKE_CD);
		teleportCooldown = bundle.getInt(TELE_CD);
		firstHitEthereal = bundle.getBoolean(FIRST_HIT_ETHEREAL);
		pendingEthereal = bundle.getBoolean(PENDING_ETHEREAL);
		summonIDs.clear();
		for (int id : bundle.getIntArray(SUMMON_IDS)){
			summonIDs.add(id);
		}
	}
}
