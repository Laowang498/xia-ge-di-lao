/*
 * 虾哥地牢 —— 机关师主动技「克隆技术」的克隆单位（2026-11-23）。
 *
 * 复用 BOSS 词条镜像的外观/属性复制逻辑（BossMirrorMob），改为友方阵营、只能普攻。
 * 持续 40 回合（BOSS 为 20 回合）；T4「延时」到期后改为每回合受最大生命百分比饥饿伤害。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossMirrorMob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.TrainingDummySprite;
import com.watabou.utils.Bundle;

public class EngineerClone extends BossMirrorMob {

	private int turns = 40;
	/** 0 = 到期死亡；否则到期后每回合受到的最大生命百分比伤害。 */
	private int delayPct = 0;
	/** T4「跨越伦理」：自己克隆时为 true，攻击会附带英雄武器特效。 */
	private boolean selfClone = false;
	/** 攻击特效触发概率（50/60/70/70）。 */
	private int effectPct = 0;
	/** 跨越伦理等级 0~4（决定是否复制自身状态）。 */
	private int ethics = 0;
	/** 跨层同步计时（瞬态）。 */
	private transient int syncTick = 0;

	private static final String TURNS = "eng_clone_turns";
	private static final String DELAY_PCT = "eng_clone_delay";
	private static final String SELF = "eng_clone_self";
	private static final String EFFECT_PCT = "eng_clone_effect";
	private static final String ETHICS = "eng_clone_ethics";

	{
		alignment = Alignment.ALLY;
		state = HUNTING;
		EXP = 0;
		maxLvl = 0;
	}

	public void initClone(Char target, int turns, int delayPct) {
		this.turns = turns;
		this.delayPct = delayPct;

		int atk = target.attackSkill(target);
		int dmg = Math.max(1, target.damageRoll() / 2);
		int def = target.defenseSkill(target);
		int dr = Math.max(0, target.drRoll());
		int ht = Math.max(1, target.HT);
		int hp = Math.max(1, target.HP);

		//非 Mob 单位没有公开外观字段，用训练木偶占位
		Class<? extends CharSprite> sprite = target instanceof Mob
				? ((Mob) target).spriteClass
				: TrainingDummySprite.class;
		init(sprite, target.name(), ht, hp, atk, dmg, def, dr);
		alignment = Alignment.ALLY;
	}

	/** T4「跨越伦理」：克隆英雄自己，攻击按天赋百分比结算。 */
	public void initSelfClone(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero,
							  int turns, int delayPct, int attackPct, int ethics) {
		this.turns = turns;
		this.delayPct = delayPct;
		this.selfClone = true;
		this.ethics = ethics;
		//+4：攻击 100%、特效 70%；+1~+3：特效同攻击百分比
		this.effectPct = ethics >= 4 ? 70 : attackPct;

		int atk = hero.attackSkill(hero);
		int dmg = Math.max(1, Math.round(hero.damageRoll() * attackPct / 100f));
		int def = hero.defenseSkill(hero);
		int dr = Math.max(0, hero.drRoll());

		init(com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite.class,
				hero.name(), Math.max(1, hero.HT), Math.max(1, hero.HP), atk, dmg, def, dr);
		alignment = Alignment.ALLY;

		//+2 起：复制英雄身上的增益状态
		if (ethics >= 2) {
			copyHeroBuffs(hero);
		}
	}

	/** ponytail: 只复制常见持续性增益（FlavourBuff），不做任意 Buff 深拷贝。 */
	private void copyHeroBuffs(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero) {
		Class<? extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff>[] COPY =
				new Class[]{
						com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste.class,
						com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility.class,
						com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Levitation.class,
						com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision.class,
						com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging.class
				};
		for (Class<? extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff> cls : COPY) {
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff buff = hero.buff(cls);
			if (buff != null && buff.cooldown() > 0f) {
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(
						this, cls, buff.cooldown());
			}
		}
	}

	/** 普攻命中时按概率附带英雄武器的附魔/词条特效。 */
	@Override
	public int attackProc(Char enemy, int damage) {
		damage = super.attackProc(enemy, damage);
		if (!selfClone || enemy == null || !enemy.isAlive()) {
			return damage;
		}
		com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero =
				com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;
		if (hero == null || hero.belongings == null) {
			return damage;
		}
		com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon w = hero.belongings.weapon();
		if (w instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon
				&& com.watabou.utils.Random.Float() * 100f < effectPct) {
			damage = ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon) w)
					.proc(this, enemy, damage);
		}
		return damage;
	}

	@Override
	protected boolean act() {
		if (turns > 0) {
			turns--;
		} else if (delayPct > 0) {
			// T4 延时：到期后不死，每回合受最大生命百分比饥饿伤害
			damage(Math.max(1, Math.round(HT * delayPct / 100f)), this);
			if (!isAlive()) return true;
		} else {
			die(null);
			return true;
		}
		//ponytail: 每 5 回合同步一次（每回合序列化整个克隆体太贵）；跨层最多丢 4 回合状态
		if (++syncTick % 5 == 0) {
			CloneTech.syncTracker(this);
		}
		return super.act();
	}

	@Override
	public void die(Object cause) {
		CloneTech.clearTracker();
		super.die(cause);
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(TURNS, turns);
		bundle.put(DELAY_PCT, delayPct);
		bundle.put(SELF, selfClone);
		bundle.put(EFFECT_PCT, effectPct);
		bundle.put(ETHICS, ethics);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		turns = bundle.getInt(TURNS);
		delayPct = bundle.getInt(DELAY_PCT);
		selfClone = bundle.getBoolean(SELF);
		effectPct = bundle.getInt(EFFECT_PCT);
		ethics = bundle.getInt(ETHICS);
	}
}
