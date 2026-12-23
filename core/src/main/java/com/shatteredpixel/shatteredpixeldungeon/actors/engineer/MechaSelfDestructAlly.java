/*
 * 机甲驾驶员·自爆残骸实体（2026-11-27 机甲装甲主动技体系；用户审核对象=变红渐变与爆炸演出）。
 *
 * 自爆点击后的流程（用户确认口径）：
 *  1. 英雄按正常流程弹出机器人（MorphForm.endMorph 全流程，全能模块+3 护盾正常触发）；
 *  2. 机甲本体作为独立实体留在原地，持续 2 回合：
 *     - 可被怪物攻击（ALLY 阵营，怪物会索敌），但 HP 钳制 ≥1 不会致死；
 *     - sprite 逐回合加深红色 tint（渐变红演出）；
 *  3. 2 回合后爆炸：对半径内敌方单位造成 剩余时间×倍率 的物理伤害
 *     （中心 100%，每离中心 1 格按档位衰减；受炸弹增幅；走正常伤害管线，
 *      DR/护盾/格挡按普通结算——待用户确认是否改穿透式）。
 *
 * 随档序列化：remaining / 档位 / 剩余引爆回合中途读档可续。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.effects.MechaSelfDestructFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.PerfectMechaSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class MechaSelfDestructAlly extends Mob {

	/** 引爆倒计时（回合）。 */
	public static final float COUNTDOWN = 2f;

	/** 变身剩余时长快照（爆炸伤害基数）。 */
	public int remaining = 0;
	/** 自爆天赋档位（决定倍率/半径/衰减）。 */
	public int talentLevel = 1;
	/** 剩余引爆倒计时（回合）。 */
	public float turnsLeft = COUNTDOWN;

	{
		spriteClass = PerfectMechaSprite.class;

		EXP = 0;
		maxLvl = 0;

		HP = HT = 1; //HP 钳制 ≥1：可被攻击但不会致死

		//不走 Mob 状态机（覆写 act 自定义倒计时），置 WANDERING 避免沉睡标记
		state = WANDERING;

		//ALLY：怪物会将其作为索敌目标（机甲可被攻击）；英雄不会攻击友方
		alignment = Alignment.ALLY;

		//与炸弹小人同款（2026-11-27 自查修复）：残骸不占格/不可被玩家选中，
		//否则残骸压在英雄原位会导致怪物绕路、英雄无法回到该格
		properties.add( Char.Property.NO_COLLISION );
		properties.add( Char.Property.UNSELECTABLE );
	}

	/** 自爆档位倍率：+1 ×1.6 / +2 ×1.8 / +3 ×2.0 / +4 ×2.2。 */
	public static float multiplier(int lvl){
		switch (lvl){
			case 1: return 1.6f;
			case 2: return 1.8f;
			case 3: return 2.0f;
			case 4: return 2.2f;
			default: return 1.6f;
		}
	}

	/** 自爆档位半径：+1/+3 = 5；+2/+4 = 6。 */
	public static int radius(int lvl){
		return (lvl == 2 || lvl == 4) ? 6 : 5;
	}

	/** 自爆档位每格衰减：20% / 18% / 16% / 14%。 */
	public static float falloffPerCell(int lvl){
		switch (lvl){
			case 1: return 0.20f;
			case 2: return 0.18f;
			case 3: return 0.16f;
			case 4: return 0.14f;
			default: return 0.20f;
		}
	}

	/** 在英雄原位生成残骸（castSelfDestruct 调用）。 */
	public static MechaSelfDestructAlly spawn(Hero hero, int remaining, int talentLevel){
		MechaSelfDestructAlly ally = new MechaSelfDestructAlly();
		ally.remaining = remaining;
		ally.talentLevel = talentLevel;
		ally.turnsLeft = COUNTDOWN;
		//先设位置再入场景：GameScene.add 会立即创建精灵并按 pos 决定可见性
		//（自查修复：原顺序精灵先挂在 pos=0 上，视野/位置错误）
		ally.pos = hero.pos;
		GameScene.add(ally, Actor.TICK);
		GLog.i("机甲残骸进入自爆倒计时（2 回合）！");
		return ally;
	}

	@Override
	protected boolean act() {

		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()){
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView(this, fieldOfView);

		//渐变红演出：剩余越少越红
		float progress = 1f - turnsLeft / COUNTDOWN;
		if (sprite != null){
			sprite.tint(0xFF2A2A, 0.25f + 0.45f * progress);
		}

		turnsLeft -= TICK;
		if (turnsLeft <= 0f){
			explode();
			return true;
		}

		spend(TICK);
		return true;
	}

	/** 引爆：对半径内敌方单位结算（走正常管线：炸弹增幅 → DR → 护盾/格挡 → damage）。 */
	private void explode(){

		int cell = pos;
		int radius = radius(talentLevel);
		float falloff = falloffPerCell(talentLevel);
		float mult = multiplier(talentLevel);

		//演出（候选特效：审核对象）
		MechaSelfDestructFx.show(cell, radius);
		Sample.INSTANCE.play(Assets.Sounds.BLAST);

		//逐目标结算（仅敌方；距离衰减以地图距离为准）
		ArrayList<Char> targets = new ArrayList<>();
		for (Char ch : Actor.chars()){
			if (ch == null || ch == this || !ch.isAlive()) continue;
			if (ch.alignment != Alignment.ENEMY) continue; //只打敌人（英雄弹出流程已完成，不会被误伤）
			int d = Dungeon.level.distance(cell, ch.pos);
			if (d > radius) continue;
			targets.add(ch);
		}

		float base = remaining * mult;
		for (Char ch : targets){
			int d = Dungeon.level.distance(cell, ch.pos);
			float factor = Math.max(0f, 1f - falloff * d);   //中心 100%，每格 -衰减
			float dmg = base * factor;
			if (dmg <= 0f) continue;

			//炸弹增幅（词条挑战，×(1+X/100)，与 BombMinion 同款）
			dmg *= AffixStats.bombMultiplier();

			//护甲减免（与爆炸/近战同口径：楼层缩放 → BOSS 词条 → 怪物词条防御）
			int drRaw = Math.round(ch.drRoll() * AscensionChallenge.statModifier(ch));
			drRaw = Math.round(drRaw
					* com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.drMultiplier(ch));
			if (ch instanceof Mob){
				drRaw += com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.defenseBonusRoll(ch);
			}
			int finalDmg = Math.round(dmg) - drRaw;

			if (finalDmg > 0){
				//正常管线：护盾可吸收、格挡可减免（默认口径；穿透式待用户确认）
				ch.damage(finalDmg, this);
			}
		}

		die(null);
	}

	/** 可被攻击但不会致死：HP 恒 ≥1，仅播红闪。 */
	@Override
	public void damage(int dmg, Object src){
		if (dmg <= 0) return;
		if (sprite != null){
			sprite.flash();
		}
		HP = Math.max(1, HP - Math.max(0, dmg)); //钳制：不会致死
	}

	@Override
	public int defenseProc(Char enemy, int damage){
		return damage;
	}

	@Override
	public void die(Object src){
		super.die(src);
	}

	private static final String REMAINING  = "remaining";
	private static final String TALENT_LVL = "talent_level";
	private static final String TURNS_LEFT = "turns_left";

	@Override
	public void storeInBundle(Bundle bundle){
		super.storeInBundle(bundle);
		bundle.put(REMAINING, remaining);
		bundle.put(TALENT_LVL, talentLevel);
		bundle.put(TURNS_LEFT, turnsLeft);
	}

	@Override
	public void restoreFromBundle(Bundle bundle){
		super.restoreFromBundle(bundle);
		remaining  = bundle.getInt(REMAINING);
		talentLevel = bundle.getInt(TALENT_LVL);
		if (talentLevel < 1) talentLevel = 1;
		turnsLeft  = bundle.getFloat(TURNS_LEFT);
		if (turnsLeft <= 0f) turnsLeft = COUNTDOWN; //兜底：异常档数据按满倒计时续算
		HP = HT = 1;
	}
}
