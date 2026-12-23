/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 奇怪的雪蛋（SnowEgg）——雪原中立生物。
 *
 * 出现：仅本局存在「残破的雪人」事件房时，整局 5% 一次，随机落在雪原 1~4 层中的一层。
 * 数值：HP50 / 攻击 2~15 / 防御 0 / 命中 11 / 闪避 4 / 攻速 0.5（攻击间隔 ×2）。
 * 行为：
 *  - 中立，不主动攻击玩家/友军/其他怪；
 *  - 视野内出现敌方单位或受到攻击 → 移速 2 逃跑（自定义 EggFleeing，绝不回头战斗）；
 *  - 主动敲冰块（排除巨冰）；
 *  - 吃地上肉类食物，回复 10 点；
 *  - 与 1 格内雪原哥布林系对话（双方转向、头顶飘字、暂停 1 回合、30 回合冷却）。
 * 驯服：雪球命中 → 20% 概率变成宠物雪蛋（Snowball.proc 调用 becomePet）。
 * 祭坛死亡：在 SacrificialFire 附近死亡 → 原地生成野生黑蛋（BlackEgg）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.food.FrozenCarpaccio;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnowEggSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public class SnowEgg extends Mob {

	/** 单次雪球驯服概率。 */
	public static final float TAME_CHANCE = 0.20f;

	/** 哥布林对话冷却（回合）。 */
	private static final int CHAT_COOLDOWN = 30;

	/** 逃跑时保留威胁目标的最少回合（威胁离开视野后仍继续跑）。 */
	private static final int FLEE_SETTLE_TURNS = 3;

	private Char fleeThreat;
	private int chatCooldown = 0;
	private int fleeSettleTurns = 0;

	{
		spriteClass = SnowEggSprite.class;

		HP = HT = 50;
		defenseSkill = 4;      //闪避

		EXP = 0;               //中立生物：不给经验
		maxLvl = 0;

		alignment = Alignment.NEUTRAL;
		state = WANDERING;

		//自定义逃跑 AI：只远离，不会在走投无路时回头反击
		FLEEING = new EggFleeing();
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 2, 15 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 11;             //命中
	}

	@Override
	public int drRoll() {
		return 0;              //防御 0
	}

	/** 中立但可被玩家攻击（用于祭坛事件击杀/让它在祭坛死亡后转化黑蛋）。 */
	@Override
	public boolean heroShouldInteract() {
		return false;
	}

	/** 攻速 0.5：攻击间隔 ×2。 */
	@Override
	public float attackDelay() {
		return super.attackDelay() * 2f;
	}

	/** 进入战斗状态时移速变为 2；平时 1。 */
	@Override
	public float speed() {
		return super.speed() * (state == FLEEING ? 2f : 1f);
	}

	/**
	 * 被攻击：不反击，直接进入逃跑。
	 * 注意 Mob.defenseProc 内部会调用 aggro(enemy)，这里覆写 aggro 即可把“受击”转成逃跑。
	 */
	@Override
	public void aggro( Char ch ) {
		if (ch == null) return;
		fleeThreat = ch;
		enemy = ch;
		target = ch.pos;
		fleeSettleTurns = FLEE_SETTLE_TURNS;
		state = FLEEING;
	}

	/**
	 * 中立生物不主动索敌；只有逃跑时把威胁作为“敌人”交给 Fleeing 使用。
	 */
	@Override
	protected Char chooseEnemy() {
		if (state == FLEEING) {
			if (enemy != null && enemy.isAlive()) return enemy;
			if (fleeThreat != null && fleeThreat.isAlive()) return fleeThreat;
		}
		return null;
	}

	@Override
	protected boolean act() {

		if (Dungeon.level == null) {
			diactivate();
			return true;
		}

		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView( this, fieldOfView );

		if (paralysed > 0) {
			spend( TICK );
			return true;
		}

		if (chatCooldown > 0) chatCooldown--;

		//1) 威胁检测：视野内任何敌方单位（或被玩家/友军攻击后的攻击者）都触发逃跑
		Char threat = findThreat();
		if (threat != null) {
			fleeThreat = threat;
			enemy = threat;
			target = threat.pos;
			fleeSettleTurns = FLEE_SETTLE_TURNS;
			state = FLEEING;
		} else if (state == FLEEING) {
			fleeSettleTurns--;
			if (fleeSettleTurns <= 0) {
				state = WANDERING;
				fleeThreat = null;
				enemy = null;
				target = -1;
			}
		}

		//2) 非逃跑状态下的优先行为：吃肉 > 哥布林对话 > 敲冰块
		if (state != FLEEING) {
			if (tryEatMeat()) return true;
			if (tryChatWithGoblin()) return true;
			if (tryAttackIceBlock()) return true;
		}

		//3) 交给父类状态机（WANDERING 随机蹦跳 / FLEEING 远离）
		return super.act();
	}

	/** 视野内最近的威胁：敌方单位 + 当前逃跑威胁（可能是玩家/友军）。 */
	private Char findThreat() {
		if (fieldOfView == null || Dungeon.level == null) return null;

		Char best = null;
		int bestDist = Integer.MAX_VALUE;

		for (Char ch : Actor.chars()) {
			if (ch == this || !ch.isAlive() || ch.invisible > 0) continue;
			if (ch.pos < 0 || ch.pos >= fieldOfView.length || !fieldOfView[ch.pos]) continue;
			//雪原哥布林是朋友：不作为威胁，否则会与“和哥布林友好互动”冲突
			if (isGoblinFriend( ch )) continue;
			if (ch.alignment != Alignment.ENEMY && ch != fleeThreat) continue;

			int d = Dungeon.level.distance( pos, ch.pos );
			if (d < bestDist) {
				bestDist = d;
				best = ch;
			}
		}
		return best;
	}

	private static boolean isGoblinFriend( Char ch ) {
		return ch instanceof SnowGoblin || ch instanceof SnowSpearGoblin
				|| ch instanceof SnowShieldGoblin || ch instanceof GoblinElite;
	}

	//======================== 吃肉 ========================

	/** 地上肉类食物集合：小熊肉类 + 雪原冰冻的肉。 */
	public static boolean isMeat( Item it ) {
		return Bear.isMeat( it ) || it instanceof FrozenCarpaccio;
	}

	private boolean tryEatMeat() {
		if (Dungeon.level == null || Dungeon.level.heaps == null || fieldOfView == null) return false;

		int meatCell = -1;
		int bestDist = Integer.MAX_VALUE;
		for (Heap h : Dungeon.level.heaps.valueList()) {
			if (h == null || h.pos < 0 || h.pos >= fieldOfView.length || !fieldOfView[h.pos]) continue;
			boolean hasMeat = false;
			for (Item it : h.items) {
				if (isMeat( it )) { hasMeat = true; break; }
			}
			if (!hasMeat) continue;
			int d = Dungeon.level.distance( pos, h.pos );
			if (d < bestDist) {
				bestDist = d;
				meatCell = h.pos;
			}
		}
		if (meatCell == -1) return false;

		if (meatCell == pos) {
			consumeMeat( meatCell );
			spend( TICK );
			return true;
		}

		int old = pos;
		if (getCloser( meatCell )) {
			spend( 1f / speed() );
			return moveSprite( old, pos );
		}
		return false;
	}

	private void consumeMeat( int cell ) {
		if (Dungeon.level == null || Dungeon.level.heaps == null) return;
		Heap h = Dungeon.level.heaps.get( cell );
		if (h == null) return;

		Item consumed = null;
		for (Item it : h.items) {
			if (isMeat( it )) { consumed = it; break; }
		}
		if (consumed == null) return;
		h.remove( consumed );

		int healed = Math.min( 10, HT - HP );
		if (healed > 0) {
			HP += healed;
			if (sprite != null && sprite.visible) {
				sprite.showStatus( CharSprite.POSITIVE, "+" + healed );
			}
		}
	}

	//======================== 哥布林对话 ========================

	private boolean tryChatWithGoblin() {
		if (chatCooldown > 0 || Dungeon.level == null) return false;

		Char goblin = null;
		for (Char ch : Actor.chars()) {
			if (ch == this || !ch.isAlive()) continue;
			if (!(ch instanceof SnowGoblin || ch instanceof SnowSpearGoblin
					|| ch instanceof SnowShieldGoblin || ch instanceof GoblinElite)) continue;
			if (Dungeon.level.distance( pos, ch.pos ) <= 1) {
				goblin = ch;
				break;
			}
		}
		if (goblin == null) return false;

		if (sprite != null && goblin.sprite != null) {
			sprite.turnTo( pos, goblin.pos );
			goblin.sprite.turnTo( goblin.pos, pos );
			sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "chat_egg" ) );
			goblin.sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "chat_goblin" ) );
		}
		chatCooldown = CHAT_COOLDOWN;
		spend( TICK );
		return true;
	}

	//======================== 敲冰块 ========================

	private boolean tryAttackIceBlock() {
		if (Dungeon.level == null) return false;

		//1) 先直接检查相邻 8 格：冰块是实体阻挡物，不能依赖 FOV/标准命中判定，
		//   否则会出现“贴脸敲冰块但冰块不掉血”的情况。
		IceBlock adjacentBlock = null;
		for (int n : PathFinder.NEIGHBOURS8) {
			int cell = pos + n;
			if (cell < 0 || cell >= Dungeon.level.length()) continue;
			Char ch = Actor.findChar( cell );
			if (ch instanceof IceBlock && !(ch instanceof GiantIce) && ch.isAlive()) {
				adjacentBlock = (IceBlock) ch;
				break;
			}
		}
		if (adjacentBlock != null) {
			enemy = adjacentBlock;
			target = adjacentBlock.pos;
			if (sprite != null && sprite.parent != null) {
				sprite.attack( adjacentBlock.pos );     //撞击动画
			}
			//冰块 damage() 会按伤害来源映射为固定扣血（雪蛋来源=4）；
			//直接结算，绕过 hit/闪避/无敌判定，保证冰块一定掉血。
			adjacentBlock.damage( 4, this );
			spend( attackDelay() );
			return true;
		}

		if (fieldOfView == null) return false;

		//2) 相邻没有冰块：找视野内最近的冰块，走过去
		IceBlock block = null;
		int bestDist = Integer.MAX_VALUE;
		for (Mob m : Dungeon.level.mobs) {
			if (!(m instanceof IceBlock) || m instanceof GiantIce || !m.isAlive()) continue;
			if (m.pos < 0 || m.pos >= fieldOfView.length || !fieldOfView[m.pos]) continue;
			int d = Dungeon.level.distance( pos, m.pos );
			if (d < bestDist) {
				bestDist = d;
				block = (IceBlock) m;
			}
		}
		if (block == null) return false;

		int old = pos;
		if (getCloser( block.pos )) {
			spend( 1f / speed() );
			return moveSprite( old, pos );
		}
		return false;
	}

	//======================== 驯服 ========================

	/** 雪球命中后的驯服入口（由 Snowball.proc 调用）。 */
	public void tryTame() {
		if (sprite != null) {
			sprite.centerEmitter().start( Speck.factory( Speck.HEART ), 0.2f, 8 );
		}
		becomePet();
	}

	/** 原地变为宠物雪蛋（保留当前位置与当前血量比例）。 */
	public void becomePet() {
		if (Dungeon.level == null) return;

		PetSnowEgg pet = new PetSnowEgg();
		float ratio = HT > 0 ? HP / (float) HT : 1f;
		pet.HP = Math.max( 1, Math.min( pet.HT, Math.round( pet.HT * ratio ) ) );
		int p = pos;

		Dungeon.level.mobs.remove( this );
		if (sprite != null) {
			sprite.killAndErase();
		}
		destroy();

		pet.pos = p;
		GameScene.add( pet );
		Dungeon.level.occupyCell( pet );
		PetSnowEgg.markOwned( pet );
	}

	//======================== 祭坛死亡 ========================

	/** 是否在祭坛献祭之火范围内死亡（脚下或相邻 1 格有火焰体积 / 身上带献祭标记）。 */
	public static boolean isAltarDeath( Char ch ) {
		if (ch == null || Dungeon.level == null) return false;

		SacrificialFire fire = (SacrificialFire) Dungeon.level.blobs.get( SacrificialFire.class );
		if (fire == null || fire.volume <= 0) return false;

		if (ch.buff( SacrificialFire.Marked.class ) != null) return true;
		if (fire.cur == null || ch.pos < 0) return false;

		for (int n : PathFinder.NEIGHBOURS9) {
			int cell = ch.pos + n;
			if (cell >= 0 && cell < fire.cur.length && fire.cur[cell] > 0) {
				return true;
			}
		}
		return false;
	}

	@Override
	public void die( Object cause ) {
		boolean altar = isAltarDeath( this );
		super.die( cause );
		if (altar && Dungeon.level != null && pos >= 0) {
			BlackEgg.spawnAt( pos );
		}
	}

	/** 中立生物不掉落、不提供经验。 */
	@Override
	public void rollToDropLoot() {
		// no-op
	}

	//======================== 存档 ========================

	private static final String CHAT_COOLDOWN_KEY = "snowegg_chat_cd";
	private static final String FLEE_SETTLE_KEY   = "snowegg_flee_settle";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( CHAT_COOLDOWN_KEY, chatCooldown );
		bundle.put( FLEE_SETTLE_KEY, fleeSettleTurns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		chatCooldown = bundle.getInt( CHAT_COOLDOWN_KEY );
		fleeSettleTurns = bundle.getInt( FLEE_SETTLE_KEY );
		//逃跑目标由基类 enemy_id 恢复；这里补回 fleeThreat 引用
		if (state == FLEEING && enemy != null) {
			fleeThreat = enemy;
		}
	}

	/** 自定义逃跑 AI：只远离，绝不走投无路时回头攻击。 */
	protected class EggFleeing implements AiState {

		public static final String TAG = "FLEEING";

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			enemySeen = enemyInFOV;
			if (enemyInFOV && enemy != null) {
				target = enemy.pos;
			}

			int old = pos;
			if (target != -1 && getFurther( target )) {
				spend( 1f / speed() );
				return moveSprite( old, pos );
			}

			//被逼到角落也继续尝试随机方向远离，不做反击
			int dest = Dungeon.level.randomDestination( SnowEgg.this );
			if (dest != -1 && getCloser( dest )) {
				spend( 1f / speed() );
				return moveSprite( old, pos );
			}

			spend( TICK );
			return true;
		}
	}
}
