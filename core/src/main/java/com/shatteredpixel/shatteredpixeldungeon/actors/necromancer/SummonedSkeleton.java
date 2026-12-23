/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 亡灵军团召唤的骷髅（SummonedSkeleton）：
 * - 独立于原版 Skeleton 实现，避免盟友死亡时的原版骨爆误伤英雄。
 * - 精英骷髅：变异形态（蓝紫色、属性提升）、出生护盾。
 * - 吸纳诅咒：按全图被诅咒单位数/总层数强化生命与攻击；攻击带诅咒目标吸血。
 * - 骨爆：死亡时周围 1 格 4 点物理伤害；若命中且造成伤害则附加诅咒层数；
 *         每个骷髅死亡为友军叠加战意（攻速/攻击，见 LegionMightBuff）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.necromancer;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Curse;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LegionMightBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SkeletonSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public class SummonedSkeleton extends Mob {

	public boolean mutant = false;        //精英变异
	public int bonusDmg = 0;             //吸纳诅咒带来的攻击力加成
	public int vampirism = 0;            //攻击带诅咒目标时吸血上限
	public int roarCooldown = 10;        //变异骷髅怒吼倒计时（每10回合）

	//纯表现标记：变异外观是否已补色（不序列化，默认 false 表示尚未补色）
	private boolean mutantColored = false;

	{
		spriteClass = SkeletonSprite.class;

		HP = HT = 25;
		defenseSkill = 9;

		EXP = 0;
		maxLvl = 0;

		properties.add(Property.UNDEAD);
		properties.add(Property.INORGANIC);
	}

	//精英骷髅天赋：变异概率（15/25/35/45%）与全队出生护盾（+4 档 15 点护盾 2 回合）
	public void applyEliteTalent(Hero hero, int pts){
		int[] mutantChances = {15, 25, 35, 45};
		int chance = (pts >= 1) ? mutantChances[pts-1] : 0;
		if (pts >= 1 && Random.Int(100) < chance){
			mutant = true;
			HT += 20;
			HP = HT;
			if (sprite != null){
				sprite.hardlight(0.4f, 0.2f, 0.9f); //变异：蓝紫色
			}
		}
		if (pts >= 4){
			Barrier barrier = Buff.affect(this, Barrier.class);
			barrier.setShield(15);
			barrier.delay(2f);
		}
	}

	//吸纳诅咒天赋：按全图被诅咒单位数量/总诅咒层数强化
	public void applyAbsorbTalent(Hero hero){
		if (hero == null || !hero.hasTalent(Talent.NC_LEGION_ABSORB)) return;
		int pts = hero.pointsInTalent(Talent.NC_LEGION_ABSORB);

		if (pts >= 4){
			//+4：全图所有单位诅咒层数总和点最大生命与 2~4 攻击力、吸血 0~7
			int totalLayers = 0;
			for (Actor a : Actor.all()){
				if (a instanceof Char){
					Curse c = ((Char)a).buff(Curse.class);
					if (c != null) totalLayers += c.layers();
				}
			}
			HT += totalLayers;
			bonusDmg = Random.IntRange(2, 4);
			vampirism = 7;
		} else {
			//+1~+3：统计全图被诅咒单位数
			int cursedUnits = 0;
			for (Actor a : Actor.all()){
				if (a instanceof Char && ((Char)a).buff(Curse.class) != null){
					cursedUnits++;
				}
			}
			int perCursed = (pts >= 3) ? 8 : (pts >= 2) ? 4 : 2; //+1=2x +2=4x +3=8x
			HT += perCursed * cursedUnits;

			if (pts >= 2) bonusDmg = Random.IntRange(0, 1);
			if (pts >= 3){
				bonusDmg = Random.IntRange(1, 2);
				vampirism = 5;
			}
		}
		HP = HT;
	}

	//玩家等级加成（所有召唤骷髅）：
	//额外血量 = 玩家等级 x 3（变异骷髅为 x 5）；额外攻击力 = 玩家等级 x 0.3 ~ 玩家等级
	public void applyLevelScaling(Hero hero){
		if (hero == null) return;
		int lvl = hero.lvl;
		if (mutant){
			HT += lvl * 5;
		} else {
			HT += lvl * 3;
		}
		int minDmg = Math.max(1, (int) Math.ceil(0.3 * lvl));
		bonusDmg += Random.IntRange(minDmg, Math.max(minDmg, lvl));
		HP = HT;
	}

	//变异骷髅怒吼：每10回合发出怒吼，吸引2格范围内的敌人攻击自己
	private void roar(){
		boolean any = false;
		for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])){
			if (!m.isAlive() || m == this || m.alignment == Char.Alignment.ALLY) continue;
			//NPC（商人、雅克布等中立单位）不参与嘲讽，避免被强转 HUNTING 产生异常行为
			if (m instanceof NPC) continue;
			if (Dungeon.level.distance(m.pos, pos) > 2) continue;
			//被恐惧的敌人不受嘲讽影响
			if (m.buff(Terror.class) != null) continue;
			m.aggro(this);
			m.sprite.flash();
			any = true;
		}
		if (any){
			Sample.INSTANCE.play(Assets.Sounds.CHALLENGE);
			GLog.w(Messages.get(this, "roar"));
		}
	}

	@Override
	protected boolean act() {
		//变异外观补色：读档恢复时 sprite 可能尚未挂接，故首次 act 补一次（纯表现）
		if (mutant && !mutantColored && sprite != null){
			sprite.hardlight(0.4f, 0.2f, 0.9f);
			mutantColored = true;
		}
		//变异骷髅每10回合怒吼嘲讽（roarCooldown 已随存档序列化，读档不会重置）
		if (mutant){
			roarCooldown--;
			if (roarCooldown <= 0){
				roar();
				roarCooldown = 10;
			}
		}
		return super.act();
	}

	@Override
	public int damageRoll() {
		int dmg = Random.NormalIntRange(2, 10) + bonusDmg;
		if (mutant) dmg += Random.IntRange(0, 2);
		return dmg;
	}

	@Override
	public int attackSkill(Char target) {
		return 12;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 5);
	}

	@Override
	public void rollToDropLoot() {
		//盟友骷髅当前不掉落
	}

	//吸纳诅咒：骷髅攻击命中带诅咒的单位时恢复自身生命
	@Override
	public int attackProc(Char enemy, int damage) {
		int effective = super.attackProc(enemy, damage);
		if (vampirism > 0 && enemy != null && enemy.buff(Curse.class) != null){
			int heal = Random.IntRange(0, vampirism);
			if (heal > 0){
				heal( heal );
			}
		}
		return effective;
	}

	//英雄阵营击杀记账：骷髅击杀敌人时触发传奇击杀天赋（金币掠夺者 / 清晰头脑 / 黑暗收割）
	@Override
	public boolean attack(Char enemy, float dmgMulti, float dmgBonus, float accMulti) {
		boolean hit = super.attack(enemy, dmgMulti, dmgBonus, accMulti);
		if (hit && Dungeon.hero != null && enemy != null){
			LegendTalentFuncs.onHeroAlignedDarkHarvest( Dungeon.hero, enemy );
			//英雄阵营击杀统一记账已移入 Mob.die()
		}
		return hit;
	}

	@Override
	public void die(Object cause) {
		//纳兹尔维嘉：自身骷髅死亡时爆炸（3×3 范围魔法伤害，新增设定 2026-10-11）
		com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.onVikjaSkeletonDeath(this);

		if (Dungeon.hero != null && Dungeon.hero.hasTalent(Talent.NC_LEGION_DEATHCURSE)){
			int pts = Dungeon.hero.pointsInTalent(Talent.NC_LEGION_DEATHCURSE);
			int curseLayers = 2 * pts; //2/4/6/8 层诅咒，3 回合

			//亡语：周围 1 格 4 点物理伤害；命中且对血量造成伤害则附加诅咒
			boolean dealtDamage = false;
			for (int n : PathFinder.NEIGHBOURS8){
				Char ch = Actor.findChar(pos + n);
				if (ch != null && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY){
					int before = ch.HP;
					ch.damage(4, this);
					if (ch.HP < before) dealtDamage = true;
				}
			}
			if (dealtDamage && curseLayers > 0){
				for (int n : PathFinder.NEIGHBOURS8){
					Char ch = Actor.findChar(pos + n);
					if (ch != null && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY){
						Curse c = Buff.affect(ch, Curse.class);
						if (c != null && c.target != null) c.curse(curseLayers, 3f);
					}
				}
			}

			//每个召唤骷髅死亡：友军获得战意（+10%攻速、+0~1 攻击，可叠加）
			Hero hero = Dungeon.hero;
			LegionMightBuff might = Buff.affect(hero, LegionMightBuff.class);
			might.incStacks();
			GLog.p(Messages.get(LegionMightBuff.class, "gained"));
		}
		super.die(cause);
	}

	//精英/强化字段必须序列化：否则读档后变异骷髅退化为普通骷髅
	//（变异属性、吸血、怒吼全部丢失，蓝紫色外观也消失）
	private static final String MUTANT      = "mutant";
	private static final String BONUS_DMG   = "bonus_dmg";
	private static final String VAMPIRISM   = "vampirism";
	private static final String ROAR_CD     = "roar_cd";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( MUTANT, mutant );
		bundle.put( BONUS_DMG, bonusDmg );
		bundle.put( VAMPIRISM, vampirism );
		bundle.put( ROAR_CD, roarCooldown );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		//Bundle 的 getX 对缺失键返回默认值，旧档不会因缺键报错
		mutant = bundle.getBoolean( MUTANT );
		bonusDmg = bundle.getInt( BONUS_DMG );
		vampirism = bundle.getInt( VAMPIRISM );
		roarCooldown = bundle.getInt( ROAR_CD );
		mutantColored = false; //外观在首次 act 时补色
	}
}