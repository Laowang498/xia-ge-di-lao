/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 黑暗飞行机器人（DarkFlyerBot）：稀有补位怪（16~19 层 12%、21~24 层 18% 概率补位一只，同层至多 1 只）。
 * 数值：生命45 / 护盾30 / 防御2~12 / 闪避20 / 远程17~32(命中40) / 经验11 / 移速1 / maxLvl22。
 * 特性：免疫中毒、灼烧；飞行（flying=true，类似蝇群：可跨水面/深渊，死亡在深渊上方会坠落）。
 * 行为：
 *  - 纯远程（贴脸也射击，无近战）；距敌 ≤7 且弹道通 → 远程火焰粒子弹（物理伤害 + 5 回合灼烧）；
 *  - 敌人距离 ≤2 格 → 本回合改为远离（风筝走位，精灵同步移动）；
 *  - 技能·集群导弹（冷却 8 回合，初始 8）：冷却好的下一次攻击变为 3 枚 ——
 *      主弹（自身，满伤 17~32 + 5 回合灼烧）+ 左侧格 1 枚 + 右侧格 1 枚（各 50% 伤害 + 2 回合灼烧）；
 *      三枚各自独立结算命中/闪避；侧格为墙/被占不影响（粒子仍从该侧坐标飞出，仅视觉）。
 *  - 新增·能量吸取：进入战斗后的第 2 个行动回合固定蓄能（粒子 + 音效），
 *      吸取索敌目标能量：对其施加虚弱 3 回合；自身获得（持续到战斗结束）
 *      最小攻击 +round(目标武器min×0.3)、最大攻击 +round(目标武器max×0.5)、
 *      命中 +round(目标命中×0.5)；同一目标已被其它飞行机器人吸取过则本次改为普通攻击，
 *      但仍获得命中加成（不提升攻击力、不施加虚弱）。
 *      加成在脱战 1 回合后清零；吸取行为消耗该回合。
 * 掉落：20% 金币 100~200 + 12% 随机卷轴（两次独立判定）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AttackSiphonMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ElmoParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DarkFlyerBotSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class DarkFlyerBot extends DarkBot {

	@Override
	public void advanceChessOpening(int turns) {
		missileCooldown = Math.max(0, missileCooldown - turns);
	}

	//集群导弹冷却（初始 8，冷却 8 回合）
	private int missileCooldown = 8;

	public static final int MISSILE_COOLDOWN = 8;
	private static final int MISSILE_RANGE = 7;

	// ------------------------------ 能量吸取状态 ------------------------------

	/** 交战中的行动回合计数（脱战清零） */
	private int combatActions = 0;

	/** 本次交战是否已完成"第 2 行动"吸取结算 */
	private boolean siphonResolved = false;

	/** 吸取获得的最小攻击力加成 */
	private int atkMinBonus = 0;

	/** 吸取获得的最大攻击力加成 */
	private int atkMaxBonus = 0;

	/** 吸取获得的命中率加成 */
	private int accBonus = 0;

	/** 连续脱战回合数（>=2 时清零加成，即"脱战后 1 回合才清 0"） */
	private int outOfCombat = 0;

	{
		spriteClass = DarkFlyerBotSprite.class;

		HP = HT = 45;
		defenseSkill = 20; //闪避 20

		EXP = 11;
		maxLvl = 22;

		//类似蝇群：可跨水面/深渊
		flying = true;

		//出场护盾 30
		ensureSpawnShield();
	}

	@Override
	protected int spawnShield() {
		return 30;
	}

	@Override
	protected int meleeAccuracy() {
		return 40 + accBonus; //纯远程单位：近战口径不参与判定，保持一致避免歧义
	}

	@Override
	protected int rangedAccuracy() {
		return 40 + accBonus;
	}

	@Override
	public int minDamage() {
		return 17 + atkMinBonus;
	}

	@Override
	public int maxDamage() {
		return 32 + atkMaxBonus;
	}

	//纯远程：攻击力 17~32（含吸取加成，无近战）
	@Override
	public int damageRoll() {
		return rangedDamageRoll();
	}

	//防御力 2~12
	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 2, 12 );
	}

	// ------------------------------ 行为 ------------------------------

	//敌人靠近 2 格内先远离（照 JusticeSquadMob.tryFleeNearEnemy：必须 moveSprite）
	private boolean tryFleeNearEnemy() {
		if ( enemy == null || !enemy.isAlive() || !fieldOfView[enemy.pos] ) return false;
		if ( Dungeon.level.distance( pos, enemy.pos ) > 2 ) return false;
		int oldPos = pos;
		if ( getFurther( enemy.pos ) ) {
			spend( 1 / speed() );
			moveSprite( oldPos, pos );
			return true;
		}
		return false;
	}

	//技能介入：第 2 行动吸取；敌人靠近 2 格 → 先远离；否则照常远程/移动
	public class Hunting extends Mob.Hunting {

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			if ( enemyInFOV ) {
				combatActions++;
				if ( combatActions == 2 && !siphonResolved ) {
					siphonResolved = true;
					if ( trySiphon( enemy ) ) {
						spend( TICK );
						return true;
					}
					//目标已被其它飞行机器人吸取过：本回合改为普通攻击（不风筝）
					return super.act( enemyInFOV, justAlerted );
				}
			}
			if ( enemyInFOV && tryFleeNearEnemy() ) {
				return true;
			}
			return super.act( enemyInFOV, justAlerted );
		}
	}

	{
		HUNTING = new Hunting();
	}

	/**
	 * 执行第 2 行动的能量吸取。
	 * @return true 表示完成吸取（消耗该回合）；false 表示目标已被吸取过，改走普通攻击。
	 */
	private boolean trySiphon( Char target ) {

		boolean alreadySiphoned = target.buff( AttackSiphonMark.class ) != null;

		//命中率加成：无论目标是否已被吸取过都生效（持续到战斗结束）
		accBonus += Math.round( target.attackSkill( this ) * 0.5f );

		if ( alreadySiphoned ) {
			return false;
		}

		//蓄能表现：迸发蓄能粒子 + 音效
		if ( sprite != null ) {
			sprite.centerEmitter().burst( ElmoParticle.FACTORY, 8 );
		}
		Sample.INSTANCE.play( Assets.Sounds.CHARGEUP );

		//虚弱 3 回合
		Buff.affect( target, Weakness.class, 3f );

		//攻击力加成（按目标当前武器面板区间）
		atkMinBonus += Math.round( targetWeaponMin( target ) * 0.3f );
		atkMaxBonus += Math.round( targetWeaponMax( target ) * 0.5f );

		//标记目标已被吸取攻击力
		Buff.affect( target, AttackSiphonMark.class );

		return true;
	}

	//目标当前武器面板最小伤害（空手/非法目标回退 0）
	private static int targetWeaponMin( Char target ) {
		if ( target instanceof Hero ) {
			Hero h = (Hero) target;
			if ( !RingOfForce.fightingUnarmed( h ) ) {
				KindOfWeapon wep = h.belongings.attackingWeapon();
				if ( wep != null ) return wep.min();
			}
		}
		return 0;
	}

	//目标当前武器面板最大伤害（空手/非法目标回退 0）
	private static int targetWeaponMax( Char target ) {
		if ( target instanceof Hero ) {
			Hero h = (Hero) target;
			if ( !RingOfForce.fightingUnarmed( h ) ) {
				KindOfWeapon wep = h.belongings.attackingWeapon();
				if ( wep != null ) return wep.max();
			}
		}
		return 0;
	}

	//纯远程：距敌 ≤7（含斜向）且弹道通即可攻击（贴脸也射击）
	@Override
	protected boolean canAttack( Char enemy ) {
		return Dungeon.level.distance( pos, enemy.pos ) <= MISSILE_RANGE
				&& new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT ).collisionPos == enemy.pos;
	}

	@Override
	protected boolean doAttack( Char enemy ) {

		if ( !canAttack( enemy ) ) {
			//兜底：弹道被挡/超距时照常靠近追击（与原版远程单位一致）
			return super.doAttack( enemy );
		}

		boolean visible = sprite != null && (sprite.visible || enemy.sprite.visible);

		//沉默（2026-12-01）：集群导弹属于主动技能，被沉默时退化为普通远程单发
		if ( missileCooldown <= 0
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this) ) {

			//集群导弹：主弹 + 左右两侧格各一枚
			missileCooldown = chessCastCooldown(MISSILE_COOLDOWN);

			if ( visible ) {
				((DarkFlyerBotSprite) sprite).clusterZap( enemy.pos );
				return false;
			} else {
				onClusterZapComplete();
				return true;
			}

		} else {

			//普通远程单发
			if ( visible ) {
				sprite.zap( enemy.pos );
				return false;
			} else {
				zap();
				return true;
			}
		}
	}

	//冷却递减（麻痹时不推进）+ 交战计数/加成清零
	@Override
	protected boolean act() {
		boolean result = super.act();

		if ( paralysed <= 0 && missileCooldown > 0
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this) ) {
			missileCooldown--;
		}

		if ( enemy == null || !enemy.isAlive() ) {
			//脱战：行动计数立即清零
			combatActions = 0;
			siphonResolved = false;
			//加成：脱战后 1 回合才清零
			outOfCombat++;
			if ( outOfCombat >= 2 ) {
				atkMinBonus = 0;
				atkMaxBonus = 0;
				accBonus = 0;
			}
		} else {
			outOfCombat = 0;
		}

		return result;
	}

	// ------------------------------ 弹道结算 ------------------------------

	public void onZapComplete() {
		zap();
		next();
	}

	//普通单发：17~32 物理伤害 + 5 回合灼烧
	private void zap() {
		spendRangedAttack(1f);
		fireBolt( enemy, rangedDamageRoll(), 5f );
	}

	//集群导弹·主弹：满伤 + 5 回合灼烧（占整回合）
	public void onClusterZapComplete() {
		spendRangedAttack(1f);
		fireBolt( enemy, rangedDamageRoll(), 5f );
		next();
	}

	//集群导弹·侧弹：50% 伤害 + 2 回合灼烧（不消耗回合）
	public void onSideBoltResolved() {
		Char target = enemy;
		if ( target == null || !target.isAlive() ) return;
		fireBolt( target, Math.round( rangedDamageRoll() * 0.5f ), 2f );
	}

	// ------------------------------ 存档 ------------------------------

	private static final String MISSILE_COOLDOWN_TAG = "missile_cooldown";
	private static final String COMBAT_ACTIONS_TAG   = "combat_actions";
	private static final String SIPHON_RESOLVED_TAG  = "siphon_resolved";
	private static final String ATK_MIN_TAG          = "atk_min_bonus";
	private static final String ATK_MAX_TAG          = "atk_max_bonus";
	private static final String ACC_TAG              = "acc_bonus";
	private static final String OUT_OF_COMBAT_TAG    = "out_of_combat";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( MISSILE_COOLDOWN_TAG, missileCooldown );
		bundle.put( COMBAT_ACTIONS_TAG, combatActions );
		bundle.put( SIPHON_RESOLVED_TAG, siphonResolved );
		bundle.put( ATK_MIN_TAG, atkMinBonus );
		bundle.put( ATK_MAX_TAG, atkMaxBonus );
		bundle.put( ACC_TAG, accBonus );
		bundle.put( OUT_OF_COMBAT_TAG, outOfCombat );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		missileCooldown = bundle.getInt( MISSILE_COOLDOWN_TAG );
		combatActions = bundle.getInt( COMBAT_ACTIONS_TAG );
		siphonResolved = bundle.getBoolean( SIPHON_RESOLVED_TAG );
		atkMinBonus = bundle.getInt( ATK_MIN_TAG );
		atkMaxBonus = bundle.getInt( ATK_MAX_TAG );
		accBonus = bundle.getInt( ACC_TAG );
		outOfCombat = bundle.getInt( OUT_OF_COMBAT_TAG );
	}
}
