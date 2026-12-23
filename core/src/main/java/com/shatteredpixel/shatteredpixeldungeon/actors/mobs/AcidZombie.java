/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 酸液僵尸（AcidZombie）：破败城市的特化不死族，取代异化骷髅的生态位（仅废墟城市6~9层）。
 * - 属性：生命25、防御0~2、命中14、闪避10、近战3~10/远程3~7、经验5、移速1、不死。
 * - 远程状态机（复刻萨满 Shaman 模板）：与目标距离≥2 且弹道通 → 喷吐；随机各50%：
 *   ①毒液弹：魔法口径命中判定（14 vs 目标闪避），命中 3~7 伤害（不吃护甲DR，
 *     可被抗魔减免，AcidSpit 已注册 AntiMagic.RESISTS）+ 3回合中毒；
 *   ②酸雾弹：无命中判定，敌方所在格直接起酸雾并自然扩散（可伤及场上所有单位，
 *     含其他敌人——可被玩家引怪利用）。
 * - 掉落：25% 腐蚀酸雾合剂（异域药水）。
 * 帧布局：0-3 待机（酸囊两拍明暗） 4-7 行走（飘滴） 8-11 喷吐（蓄→喷→溅→收）
 *          12-15 死亡（呕→坠→淌→池）（见 AcidZombieSprite）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.ChessAcidBlast;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.AcidZombieSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;

public class AcidZombie extends NaturalZombie {

	{
		spriteClass = AcidZombieSprite.class;

		HP = HT = 25;
		defenseSkill = 10;

		EXP = 5;
		maxLvl = 10;

		loot = new PotionOfCorrosiveGas();
		lootChance = 0.25f;

		properties.add(Property.UNDEAD);
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 3, 10 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 14;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, 2 );
	}

	@Override
	protected boolean canAttack( Char enemy ) {
		if (chessSkillsSealed()) return super.canAttack(enemy);
		return super.canAttack(enemy)
				|| new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT).collisionPos == enemy.pos;
	}

	//==================== 喷吐重入闸（2026-10-09 玩家报「几帧之间连发多次弹幕」）====================
	//远程分支 `sprite.zap(); return false;` 是原版萨满模板：return false = **这一拍不推进时间**，
	//收尾靠弹道落地回调 onZapComplete()。但本引擎的 actor 线程是被 GameScene 每 1/60s notify 一次的
	//（GameScene.update：`notifyDelay += 1/60f; actorThread.notify();`），act() 一返回 false 就
	//wait 到下一帧 → 重新选中**仍然是最小时刻**的这只僵尸 → 再进 doAttack。旧代码此时会**再喷一发**，
	//于是弹道落地前几帧内连喷多次（视觉上就是「瞬间几发弹幕」）。
	//闸门：同一发未结算前不再补发（返回 false 只是等回调，不会自旋 —— 自旋检测只看"返回 true 且时间未推进"）。
	//兜底：动画完成事件有概率丢（经验/易错点总结.md 5.1；BUG 062/066 同源），若被连问 ZAP_REENTRY_LIMIT
	//次仍没等到回调，就**放弃这一发**并推进一拍 —— 绝不能让僵尸永久停在"等回调"上：
	//它停在最小时刻会把英雄的回合一起饿死（引擎每帧只问它，英雄永远拿不到回合）。
	private boolean zapping = false;
	private int zapWaits = 0;
	/** ≈2 秒（每帧一次询问）。弹道是按格推进的，百帧已是极宽的余量。 */
	private static final int ZAP_REENTRY_LIMIT = 120;
	/** 检测口：本轮喷吐被重复询问的次数。>1 就是旧代码会连发的那种情形。 */
	private int zapReentry = 0;

	/**
	 * 射击间隔（玩家口径 2026-10-28）：喷一次之后**空 1 回合**再喷，也就是两回合才喷一发。
	 * zap() 末尾置 1，远程分支开头先减掉这一拍（原地等一回合）。近战分支不受影响 —— 贴脸照样每回合打。
	 * ⚠️玩家口径是「**在该模式**有 1 回合射击间隔」→ 只在观察者模式里生效（SpectatorMode.active），
	 * 主模式一个字节都不变（主模式里 spitCooldown 永远是 0，两个分支都不进）。
	 */
	private int spitCooldown = 0;

	@Override
	protected boolean doAttack( Char enemy ) {
		if (chessSkillsSealed()) return super.doAttack(enemy);

		//相邻近战；弹道被挡（Ballistica 不可达目标）同样转近战追击
		if (Dungeon.level.adjacent( pos, enemy.pos )
				|| new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT).collisionPos != enemy.pos) {

			return super.doAttack( enemy );

		} else {

			//射击间隔（2026-10-28）：上一发之后空出来的那一回合，原地等一拍，不喷。
			if (spitCooldown > 0 && !zapping) {
				spitCooldown--;
				spend( TICK );
				return true;
			}

			if (sprite != null && (sprite.visible || enemy.sprite.visible)) {

				if (zapping) {
					zapReentry++;
					if (++zapWaits >= ZAP_REENTRY_LIMIT) {
						zapping = false;
						zapWaits = 0;
						com.watabou.utils.DeviceCompat.log( "AcidZap",
								"回调丢了，放弃这一发 pos=" + pos + " reentry=" + zapReentry );
						spend( TICK );
						return true;
					}
					return false;
				}

				zapping = true;
				zapWaits = 0;
				zapReentry = 1;
				sprite.zap( enemy.pos );
				return false;

			} else {
				zap();
				return true;
			}
		}
	}

	//used so resistances can differentiate between melee and magical attacks
	public static class AcidSpit{}

	private void zap() {
		spendRangedAttack(1f);
		//射击间隔（2026-10-28）：这一发之后空 1 回合再喷 —— **只在观察者模式**（玩家口径「在该模式」）
		spitCooldown = com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active ? 1 : 0;

		Invisibility.dispel(this);
		Char enemy = this.enemy;

		//弹道回调时目标可能已死亡/被清空（this.enemy 会置 null），必须先早退，
		//否则 hit()/sprite 解引用 NPE（同 SniperGuard/SnakeKing 的防护口径）
		if (enemy == null || !enemy.isAlive() || (chessUnit != null && !isChessOpponent(enemy))) {
			return;
		}

		if (Random.Int( 2 ) == 0) {

			//毒液弹：魔法口径命中判定，伤害不吃护甲DR、可被抗魔减免
			if (hit( this, enemy, true )) {

				int dmg = Random.NormalIntRange( 3, 7 );
				dealChessSkillDamage( enemy, chessSkillDamage(dmg), new AcidSpit() );

				if (enemy.isAlive()) {
					//玩家口径 2026-10-09：僵尸挂的中毒也算「受伤蓄能」的伤害来源 —— 除了 set 时长，
					//还要打上来源标记（SpectatorMode.onHeroDamaged 只认带标记的 Poison，见 Poison.byAcidZombie）
					float poisonTurns = chessUnit == null ? 3f
							: (chessUnit.star >= 3 ? 8f : chessUnit.star == 2 ? 5f : 3f);
					Poison poison = Buff.affect( enemy, Poison.class );
					poison.set( poisonTurns );
					poison.byAcidZombie = true;
				}

				if (!enemy.isAlive() && enemy == Dungeon.hero) {
					Dungeon.fail( this );
					GLog.n( Messages.get(this, "spit_kill") );
				}
			} else {
				enemy.sprite.showStatus( CharSprite.NEUTRAL, enemy.defenseVerb() );
			}
		} else {

			//酸雾弹：无命中判定，敌方所在格直接起酸雾（原版酸雾自然扩散，可伤及所有单位）
			int gasStrength = chessUnit == null ? 3
					: (chessUnit.star >= 3 ? 5 : chessUnit.star == 2 ? 3 : 2);
			if (ChessAcidBlast.wand(chessUnit)) {
				ChessAcidBlast.naturalGas(enemy.pos, 25, gasStrength);
			} else {
				GameScene.add( Blob.seed( enemy.pos, 25, CorrosiveGas.class )
						.setStrength( gasStrength, AcidZombie.class ) );
			}
		}
	}

	public void onZapComplete() {
		zapping = false;
		zapWaits = 0;
		//检测口：>1 说明这一次喷吐期间引擎重复询问过（旧代码在这些询问上会各喷一发）。
		//正常情况下应当是 reentry=1（只有首次进入）或 2（闸门挡了一下）。
		if (zapReentry > 2) {
			com.watabou.utils.DeviceCompat.log( "AcidZap",
					"reentry=" + zapReentry + " pos=" + pos + "（>2 = 旧代码会在这些询问上连发）" );
		}
		zap();
		next();
	}
}
