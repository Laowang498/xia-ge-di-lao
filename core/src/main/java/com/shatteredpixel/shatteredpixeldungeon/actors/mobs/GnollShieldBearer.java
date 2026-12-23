/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 豺狼重盾手：3/4层新增怪（各+2条，不动原版豺狼巡查）。
 * 属性：HP12 / DR0~1 / 命中11 / 闪避4 / 攻1~4 / 经验2 / maxLvl8。
 * 主动·能量护盾：发现敌人后的下一次自身行动回合若仍能看到敌人，则获得 12 点护盾（不衰减），
 *   脱战（失去目标/丢失视野）即消失；若发现后下一回合已丢失视野则不获得，回到未获得状态重新循环。
 * 被动·护盾转移：攻击命中敌人时，自身1格范围内的其他豺狼各获得 2 点护盾、持续 4 回合；
 *   可叠加（每次命中 +2 并把剩余持续时间刷新回 4 回合）。
 * 掉落：50% 金币(20~80，固定区间) 与 10% 随机符石，两条独立判定。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArmorShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GnollEnergyShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GnollShieldBearerSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.HashSet;

public class GnollShieldBearer extends Gnoll {

	{
		spriteClass = GnollShieldBearerSprite.class;

		HP = HT = 12;
		defenseSkill = 4;

		EXP = 2;
		maxLvl = 8;

		//掉落沿用 Gnoll 的 50% 金币通道（数量由 createLoot() 固定为 20~80）
		loot = Gold.class;
		lootChance = 0.5f;

		//覆写索敌状态：接入主动护盾的"发现→下回合仍可见才发放"状态机
		HUNTING = new Hunting();
	}

	//本格攻击力 1~4
	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 1, 4 );
	}

	//命中 11
	@Override
	public int attackSkill( Char target ) {
		return 11;
	}

	//防御力 0~1
	@Override
	public int drRoll() {
		return Random.NormalIntRange( 0, 1 );
	}

	//金币数量固定 20~80（不随深度）
	@Override
	public Item createLoot() {
		return new Gold( Random.NormalIntRange( 20, 80 ) );
	}

	/**
	 * 掉落：金币走默认 loot 通道（50%），符石为独立的 10% 判定（两者可同时出现）。
	 */
	@Override
	public void rollToDropLoot() {
		super.rollToDropLoot();

		if (Dungeon.hero.lvl > maxLvl + 2) return;
		MasterThievesArmband.StolenTracker stolen = buff( MasterThievesArmband.StolenTracker.class );
		if (stolen != null && stolen.itemWasStolen()) return;

		if (Random.Float() < 0.1f) {
			//随机符石（走 STONE 权重池，天然排除概率为 0 的特异强化石）
			Dungeon.level.drop( Generator.random( Generator.Category.STONE ), pos ).sprite.drop();
		}
	}

	//"豺狼家族"：豺狼全家族 + 暴徒系（含全甲变体）+ 其他豺狼重盾手
	private static final HashSet<Class<? extends Mob>> GNOLL_KIN = new HashSet<>();
	static {
		GNOLL_KIN.add( Gnoll.class );
		GNOLL_KIN.add( GnollExile.class );
		GNOLL_KIN.add( GnollGuard.class );
		GNOLL_KIN.add( GnollSapper.class );
		GNOLL_KIN.add( GnollGeomancer.class );
		GNOLL_KIN.add( GnollTrickster.class );
		GNOLL_KIN.add( GnollShieldBearer.class );
		GNOLL_KIN.add( Brute.class );
		GNOLL_KIN.add( ArmoredBrute.class );
		GNOLL_KIN.add( FullArmorBrute.class );
		GNOLL_KIN.add( FullArmorShieldBrute.class );
	}

	private static boolean isGnollKin( Char ch ) {
		for (Class<? extends Mob> c : GNOLL_KIN) {
			if (c.isInstance( ch )) return true;
		}
		return false;
	}

	//被动·护盾转移：攻击命中敌人时触发（覆盖近战与投掷，均经 4 参 attack 通道）
	@Override
	public boolean attack( Char enemy, float dmgMulti, float dmgBonus, float accMulti ) {
		boolean connected = super.attack( enemy, dmgMulti, dmgBonus, accMulti );
		if (connected) {
			transferShieldToKin();
		}
		return connected;
	}

	//自身1格内其他豺狼各 +2 护盾，持续4回合；可叠加且刷新持续回合
	private void transferShieldToKin() {
		for (Char ch : Actor.chars()) {
			if (ch == this || !(ch instanceof Mob)) continue;
			if (!ch.isAlive()) continue;
			if (Dungeon.level.distance( pos, ch.pos ) > 1) continue;
			if (!isGnollKin( ch )) continue;

			ArmorShieldBuff sb = ch.buff( ArmorShieldBuff.class );
			if (sb == null) {
				sb = Buff.affect( ch, ArmorShieldBuff.class );
				sb.setBlock( 2, false, 4f );
			} else {
				sb.incShield( 2 );
				sb.setBlock( sb.shielding(), false, 4f );
			}
		}
	}

	//本次交战是否已发放过主动护盾（脱战/失去目标时复位）
	private boolean shieldGranted = false;

	//发现敌人时登记，下一次自身行动回合若仍在视野内则发放 12 点护盾
	private class Hunting extends Mob.Hunting {
		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			//enemySeen 在 super.act 内被更新，故先取旧值
			boolean wasSeen = enemySeen;

			if (!enemyInFOV) {
				//丢失视野：护盾立即消失，回到未获得状态，等待下次发现重新循环
				shieldGranted = false;
				GnollEnergyShieldBuff sb = buff( GnollEnergyShieldBuff.class );
				if (sb != null) sb.detach();
			} else if (wasSeen && !shieldGranted) {
				//发现后的下一回合仍可见 → 发放 12 点护盾（不衰减，脱战才消失）
				shieldGranted = true;
				GnollEnergyShieldBuff sb = Buff.affect( GnollShieldBearer.this, GnollEnergyShieldBuff.class );
				sb.setValue( 12 );
				if (sprite != null) {
					sprite.showStatus( CharSprite.POSITIVE, Messages.get( GnollShieldBearer.this, "shield_gain" ) );
				}
			}

			return super.act( enemyInFOV, justAlerted );
		}
	}

	//彻底失去敌人（hero 死亡/传送等）时同样视为脱战
	@Override
	public void clearEnemy() {
		super.clearEnemy();
		shieldGranted = false;
		GnollEnergyShieldBuff sb = buff( GnollEnergyShieldBuff.class );
		if (sb != null) sb.detach();
	}

	private static final String SHIELD_GRANTED = "shield_granted";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( SHIELD_GRANTED, shieldGranted );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		shieldGranted = bundle.getBoolean( SHIELD_GRANTED );
	}
}