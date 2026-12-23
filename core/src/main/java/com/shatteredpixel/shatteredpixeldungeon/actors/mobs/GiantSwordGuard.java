/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 巨剑守卫：16~19 层稀有中立单位（12% 概率出现，场上至多一只）。
 * 属性：HP140（2026-11-01 血量翻倍，原 70）/ 攻14~20 / 防0 / 命中28 / 闪避18 / 经验12。
 * 被动：每回合恢复 2 点生命（2026-11-01）。
 *
 * 中立：平时对你没有主动敌意（PASSIVE），受到伤害或负面状态后转为敌对。
 * 攻击节奏（三循环节）：
 *   第一次攻击 = 最大伤害值（显示"暴击"字样）
 *   第二次攻击 = 最小伤害值
 *   第三次行动 = 不攻击，获得 15 点护盾持续 6 回合；如此重复
 * 移动限制：每移动 3 次后，下一次不能移动（攻击不受影响）。
 * 掉落：50% 巨型阔剑 / 50% 4~5 阶随机武器（必掉其一）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArmorShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GiantBroadsword;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GiantSwordGuardSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class GiantSwordGuard extends Mob {

	{
		spriteClass = GiantSwordGuardSprite.class;

		HP = HT = 140;
		defenseSkill = 18;

		EXP = 12;
		maxLvl = 24;

		//中立单位：平时没有主动敌意
		alignment = Alignment.NEUTRAL;
		state = PASSIVE;

		lootChance = 1f; //必掉一件武器
	}

	/**
	 * 中立但可被玩家主动攻击：点击巨剑守卫 = 攻击。
	 * 默认 Mob 实现对非敌对阵营返回 true，点击只会"交互/换位"，导致打不到它
	 * （与火鸡/角羊/火焰史莱姆同口径）。
	 */
	@Override
	public boolean heroShouldInteract() {
		return false;
	}

	//攻击节奏：0=第一次攻击(最大伤害+暴击) 1=第二次攻击(最小伤害) 2=第三次行动(不攻击+护盾)
	private int attackCycle = 0;

	//移动限制：每移动3次后下一次不能移动
	private int movesSinceRest = 0;
	private boolean mustRest = false;

	/** 每回合恢复的生命值（2026-11-01 玩家口径：每回合 +2） */
	public static final int HP_REGEN = 2;

	//==================== 绝命精英「史诗级加强」（2026-11-15 玩家口径）====================
	// 精英翻倍后再 +60 最大生命；受到近战攻击时 30% 概率完全格挡该次近战伤害及附魔/词条附伤。
	/** 本次近战攻击是否被完美格挡（瞬态，不存档）。 */
	private boolean perfectBlockedThisAttack = false;
	/** 完美格挡对应的攻击者：只吞掉该攻击者在本次攻击中的伤害，避免误吞后续其他来源。 */
	private Char perfectBlockAttacker = null;

	@Override
	protected void onEliteBoost(){
		HT += 60;
		HP += 60;
	}

	@Override
	public boolean meleeFullyBlockedThisAttack(){
		return perfectBlockedThisAttack || super.meleeFullyBlockedThisAttack();
	}

	@Override
	public int defenseProc( Char enemy, int damage ) {
		perfectBlockedThisAttack = false;
		perfectBlockAttacker = null;
		//近战判定：非远程物理弹道、物理来源、距离不超过 2 格（含长柄武器）
		if (eliteBoosted && enemy != null && damage > 0
				&& Dungeon.level.distance( pos, enemy.pos ) <= 2
				&& !ShieldPool.isRangedPhysicalHit( enemy )
				&& MobAffixFuncs.isPhysicalSource( enemy )
				&& Random.Float() < 0.3f){
			perfectBlockedThisAttack = true;
			perfectBlockAttacker = enemy;
			if (sprite != null) {
				sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "perfect_block" ) );
			}
			if (Dungeon.level.heroFOV[pos]) {
				Sample.INSTANCE.play( Assets.Sounds.HIT_PARRY, 1f, 1.1f );
			}
			//返回 0：伤害归零；Weapon.proc 会通过 meleeFullyBlockedThisAttack() 跳过附魔/词条附伤
			return 0;
		}
		return super.defenseProc( enemy, damage );
	}

	@Override
	protected boolean act() {
		if (isAlive() && HP < HT) {
			HP = Math.min( HT, HP + HP_REGEN );
		}
		return super.act();
	}

	@Override
	public int damageRoll() {
		if (attackCycle == 0) return 20; //第一次攻击：始终为最大伤害值
		if (attackCycle == 1) return 14; //第二次攻击：始终为最小伤害值
		return Random.NormalIntRange(14, 20);
	}

	@Override
	public int attackSkill(Char target) {
		return 28;
	}

	//灵视属性面板：damageRoll() 按攻击轮次分段返回（20/14/14~20），需用纯函数给出包络区间
	@Override
	public int[] displayDamageRange() {
		return new int[]{ 14, 20 };
	}

	@Override
	public int drRoll() {
		return 0; //防御0
	}

	//第三次行动：不攻击，获得15点护盾持续6回合
	@Override
	protected boolean doAttack(Char enemy) {
		if (attackCycle == 2) {
			ArmorShieldBuff sb = Buff.affect(this, ArmorShieldBuff.class);
			sb.setBlock(15, false, 6f);
			if (sprite != null) {
				sprite.showStatus(CharSprite.POSITIVE, Messages.get(this, "shield_gain") + " 15");
			}
			Invisibility.dispel(this);
			spend(attackDelay());
			attackCycle = 0; //循环重新开始
			return true;
		}
		return super.doAttack(enemy);
	}

	//攻击结算完成后推进循环节（命中与否都算一次攻击行动）
	@Override
	public boolean attack(Char enemy, float dmgMulti, float dmgBonus, float accMulti) {
		boolean result = super.attack(enemy, dmgMulti, dmgBonus, accMulti);
		if (attackCycle < 2) attackCycle++;
		return result;
	}

	//第一次攻击命中时显示"暴击"字样
	@Override
	public int attackProc(Char enemy, int damage) {
		damage = super.attackProc(enemy, damage);
		if (attackCycle == 0 && enemy != null && enemy.sprite != null) {
			enemy.sprite.showStatus(CharSprite.NEGATIVE, Messages.get(this, "crit"));
		}
		return damage;
	}

	//每移动3次后，下一次不能移动（本次尝试直接消耗休息回合，攻击不受影响）
	@Override
	protected boolean getCloser(int target) {
		if (mustRest) {
			mustRest = false;
			return false;
		}
		if (super.getCloser(target)) {
			movesSinceRest++;
			if (movesSinceRest >= 3) {
				movesSinceRest = 0;
				mustRest = true;
			}
			return true;
		}
		return false;
	}

	//中立：受击后转为敌对
	@Override
	public void damage(int dmg, Object src) {
		//完美格挡：吞掉该攻击者本次攻击的主伤害与附加特效伤害（含天赋真伤等），
		//并在第一次伤害调用后立即消费标记，避免误吞后续回合的法杖/环境伤害。
		if (perfectBlockedThisAttack && src == perfectBlockAttacker) {
			dmg = 0;
			perfectBlockedThisAttack = false;
			perfectBlockAttacker = null;
		}
		becomeHostile(src);
		super.damage(dmg, src);
	}

	//中立：受到负面状态后转为敌对
	@Override
	public boolean add(Buff buff) {
		if (super.add(buff)) {
			if (buff.type == Buff.buffType.NEGATIVE) {
				becomeHostile(null);
			}
			return true;
		}
		return false;
	}

	//中立：不接受引诱
	@Override
	public void beckon(int cell) {
		if (state != PASSIVE) {
			super.beckon(cell);
		}
	}

	private void becomeHostile(Object src) {
		if (alignment != Alignment.NEUTRAL) return;
		alignment = Alignment.ENEMY;
		if (src instanceof Char && ((Char) src).isAlive()) {
			aggro((Char) src);
		} else {
			aggro(Dungeon.hero);
		}
		state = HUNTING;
	}

	//掉落：50% 巨型阔剑 / 50% 4~5阶随机武器
	@Override
	public Item createLoot() {
		if (Random.Float() < 0.5f) {
			return new GiantBroadsword();
		}
		Generator.Category cat = Random.Int(2) == 0
				? Generator.Category.WEP_T4 : Generator.Category.WEP_T5;
		return Generator.random(cat);
	}

	private static final String ATTACK_CYCLE = "attack_cycle";
	private static final String MOVES_SINCE_REST = "moves_since_rest";
	private static final String MUST_REST = "must_rest";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(ATTACK_CYCLE, attackCycle);
		bundle.put(MOVES_SINCE_REST, movesSinceRest);
		bundle.put(MUST_REST, mustRest);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		attackCycle = bundle.getInt(ATTACK_CYCLE);
		movesSinceRest = bundle.getInt(MOVES_SINCE_REST);
		mustRest = bundle.getBoolean(MUST_REST);
		if (state != PASSIVE && alignment == Alignment.NEUTRAL) {
			alignment = Alignment.ENEMY;
		}
	}
}
