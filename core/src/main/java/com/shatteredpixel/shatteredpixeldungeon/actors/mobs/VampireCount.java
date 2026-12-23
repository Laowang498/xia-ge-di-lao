/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 吸血鬼伯爵：德古拉伯爵的寻仇者（BOSS 级独特怪物）。
 *
 * 出现：玩家背包持有「不朽斗篷」时，才会在第 16~19 层中由种子确定的某一层出现（全局仅一个）。
 * 数值：血量 500 / 近战远程 15~26 / 防御 0~8 / 闪避 20 / 命中 28 / 移速 2 / 吸血 25%。
 * 特殊：受到火焰伤害时额外受到自身最大生命 5% 的伤害。
 * 凝滞：受到"非火焰"致命伤害时不死亡，改为凝滞状态，每回合恢复 15 血量，满血时恢复行动（口径同水晶守卫）。
 * 被动·鲜血啃咬：每 3 次近战攻击后，下次攻击必定命中、施加 5 回合流血、额外造成 50% 真实伤害（撕咬特效）。
 * 技能·吸血鬼越击：玩家脱离自身视野时标记其所在格，自身化为蝙蝠（移速 4）直到到达标记格或 3 回合；冷却 20 回合。
 * 召唤：与敌人距离 ≥2 时在自身周围空格召唤 1 只蝙蝠（蝙蝠一次攻击或 20 回合，其伤害回复伯爵）。
 * 中立化：玩家在其视野内扔下不朽斗篷 → 说出「算你识相」→ 变为中立，走去拾取斗篷，下回合消失（斗篷被取走）。
 * 进化：玩家「装备着」不朽斗篷时伯爵死亡（不限死因）→ 该斗篷进化为始祖不朽斗篷（继承等级与词条）。
 * 跟随：玩家越过伯爵下楼时，伯爵会跟到下一层的出口房间（不进入 BOSS 房）。
 * 掉落：无。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ImmortalThirstBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PinCushion;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.VampireBiteFx;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.AncestorImmortalCloak;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloak;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ImmortalCloakFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.VampireCountSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class VampireCount extends Mob {

	{
		spriteClass = VampireCountSprite.class;

		HP = HT = 380;
		defenseSkill = 20;      // 闪避 20
		baseSpeed = 2f;         // 移速 2

		EXP = 20;

		state = HUNTING;
		properties.add( Property.MINIBOSS );
	}

	/** 吸血比例（攻击造成伤害后回复自身的百分比） */
	public static final float LIFESTEAL = 0.25f;
	/** 火焰易伤：额外受到自身最大生命值的百分比 */
	public static final float FIRE_EXTRA_HT_PCT = 0.05f;
	/** 凝滞状态每回合恢复的血量 */
	public static final int STAGGER_HEAL = 15;
	/** 鲜血啃咬：每 N 次近战攻击触发一次 */
	public static final int BITE_EVERY = 3;
	/** 鲜血啃咬：额外真实伤害比例 */
	public static final float BITE_TRUE_PCT = 0.5f;
	/** 吸血鬼越击：冷却回合 / 持续回合 / 蝙蝠形态移速 */
	public static final int LEAP_CD = 20;
	public static final int LEAP_TURNS = 3;
	public static final float LEAP_SPEED = 4f;

	//==================== 状态字段 ====================
	/** 凝滞状态（非火焰致命后不死，每回合回血，满血恢复行动） */
	private boolean staggered = false;
	/** 近战攻击计数（每 3 次后下一次为鲜血啃咬） */
	private int meleeCount = 0;
	/** 下一次近战攻击为鲜血啃咬（必定命中） */
	private boolean biteReady = false;
	/** 本次近战攻击正在结算鲜血啃咬 */
	private boolean biteActive = false;
	/** 越击冷却 / 进行中的剩余回合 / 标记格 */
	private int leapCd = 0;
	private int leapTurns = 0;
	private int leapTarget = -1;
	/** 中立化：已收下斗篷（下回合消失） / 斗篷所在格 / 正在消失 */
	private boolean bribed = false;
	private int cloakTarget = -1;
	private boolean vanishing = false;
	/** 中立化已持续回合数：防止"斗篷够不到"时原地卡死永不消散。 */
	private int bribeTurns = 0;

	//==================== 属性 ====================
	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 9, 28 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 28;              // 命中 28
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange( 0, 8 );     // 防御 0~8
	}

	@Override
	public float speed() {
		//越击期间化为蝙蝠：移速 4
		return leapTurns > 0 ? LEAP_SPEED : super.speed();
	}

	//==================== 视野内的斗篷 ====================
	/** 视野内地上是否有不朽斗篷（返回其所在格，无则 -1） */
	private int droppedCloakCell() {
		if (Dungeon.level == null || fieldOfView == null) return -1;
		for (int cell : Dungeon.level.heaps.keyArray()) {
			if (cell < 0 || cell >= fieldOfView.length) continue;
			if (!fieldOfView[cell]) continue;
			Heap h = Dungeon.level.heaps.get( cell );
			if (h == null) continue;
			for (Item i : h.items) {
				if (i instanceof ImmortalCloak || i instanceof AncestorImmortalCloak) {
					return cell;
				}
			}
		}
		return -1;
	}

	/** 时间领主同款口径：拾取（移除）斗篷；空堆随即销毁 */
	private void takeCloak() {
		if (cloakTarget < 0 || Dungeon.level == null) return;
		Heap h = Dungeon.level.heaps.get( cloakTarget );
		if (h == null) return;
		Item cloak = null;
		for (Item i : h.items) {
			if (i instanceof ImmortalCloak || i instanceof AncestorImmortalCloak) {
				cloak = i;
				break;
			}
		}
		if (cloak != null) {
			h.items.remove( cloak );
			if (h.items.isEmpty()) {
				h.destroy();
			}
		}
	}

	//==================== 召唤蝙蝠 ====================
	/** 场上自己召唤的蝙蝠数 */
	private int batCount() {
		if (Dungeon.level == null || Dungeon.level.mobs == null) return 0;
		int n = 0;
		for (Mob m : Dungeon.level.mobs) {
			if (m instanceof VampireCountBat && m.isAlive()) n++;
		}
		return n;
	}

	/** 在自身周围空格召唤 1 只蝙蝠（场上至多 1 只） */
	private boolean summonBat() {
		if (batCount() > 0) return false;
		ArrayList<Integer> spots = new ArrayList<>();
		for (int n : PathFinder.NEIGHBOURS8) {
			int c = pos + n;
			if (Dungeon.level.insideMap( c )
					&& (Dungeon.level.passable[c] || Dungeon.level.avoid[c])
					&& Actor.findChar( c ) == null) {
				spots.add( c );
			}
		}
		if (spots.isEmpty()) return false;

		int cell = Random.element( spots );
		VampireCountBat bat = new VampireCountBat();
		GameScene.add( bat );
		com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation.appear( bat, cell );
		return true;
	}

	//==================== 行动 ====================
	@Override
	protected boolean act() {

		//凝滞状态优先：僵直不动，每回合恢复 15 血；满血恢复行动
		if (staggered) {
			if (buff( PinCushion.class ) != null) {
				buff( PinCushion.class ).detach();
			}
			HP = Math.min( HT, HP + STAGGER_HEAL );
			if (Dungeon.level.heroFOV[pos] && sprite != null) {
				sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( STAGGER_HEAL ), FloatingText.HEALING );
			}
			if (HP >= HT) {
				staggered = false;
				if (sprite instanceof VampireCountSprite) {
					((VampireCountSprite) sprite).endStagger();
				}
			}
			spend( TICK );
			return true;
		}

		//硬控/睡眠/失明：一律交回基类状态机，不做任何自定义主动行为（越击、攻击、召唤、拾取）。
		//基类 Mob.act 负责：麻痹不行动、SLEEPING 不进攻、失明时视野被压到最小（enemySeen=false）。
		if (paralysed > 0 || state == SLEEPING || buff( Blindness.class ) != null) {
			return super.act();
		}

		//视野（越击判定与中立化拾取都需要）
		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView( this, fieldOfView );

		//冷却递减
		if (leapCd > 0) leapCd--;

		//中立化：走到斗篷上拾取，随后消失
		if (bribed) {
			bribeTurns++;
			//消失：已取到斗篷 / 目标失效 / 够不到超时（防"原地卡死永不消散"）
			if (vanishing || cloakTarget < 0 || bribeTurns > 40) {
				if (sprite != null) sprite.alpha( 0.4f );
				die( null );
				return true;
			}
			//斗篷已被玩家捡走/移走 → 直接消散
			Heap h = Dungeon.level.heaps.get( cloakTarget );
			boolean stillThere = false;
			if (h != null) {
				for (Item i : h.items) {
					if (i instanceof ImmortalCloak || i instanceof AncestorImmortalCloak) {
						stillThere = true;
						break;
					}
				}
			}
			if (!stillThere) {
				die( null );
				return true;
			}
			if (Dungeon.level.distance( pos, cloakTarget ) <= 1) {
				takeCloak();
				GLog.w( Messages.get( this, "bribe_take" ) );
				vanishing = true;
				spend( TICK );
				return true;
			}
			int oldPos = pos;
			if (getCloser( cloakTarget )) {
				spend( 1 / speed() );
				moveSprite( oldPos, pos );
			} else {
				spend( TICK );
			}
			return true;
		}

		//玩家在视野内扔下不朽斗篷 → 中立化（严格只认斗篷：ImmortalCloak / AncestorImmortalCloak，
		//玩家扔下其它任何物品都不触发）
		int cloakCell = droppedCloakCell();
		if (cloakCell >= 0) {
			Heap cloakHeap = Dungeon.level.heaps.get( cloakCell );
			com.watabou.utils.DeviceCompat.log( "VampDiag",
					"bribe trigger: cloak heap at " + cloakCell + ", count at " + pos
							+ ", heap items=" + (cloakHeap == null ? 0 : cloakHeap.items.size()) );
			bribed = true;
			bribeTurns = 0;
			cloakTarget = cloakCell;
			alignment = Alignment.NEUTRAL;
			enemy = null;
			yell( Messages.get( this, "bribe" ) );
			GLog.w( Messages.get( this, "bribe_log" ) );
			spend( TICK );
			return true;
		}

		//越击进行中
		if (leapTurns > 0) {
			leapTurns--;
			if (leapTarget >= 0 && pos == leapTarget) {
				endLeap();
			} else if (leapTurns <= 0) {
				endLeap();
			} else {
				int oldPos = pos;
				if (getCloser( leapTarget )) {
					spend( 1 / speed() );
					moveSprite( oldPos, pos );
				} else {
					spend( TICK );
				}
				return true;
			}
		}

		//越击判定需要自身视野（已在上方刷新，此处直接使用）
		//玩家脱离自身视野 → 标记其所在格并化蝙蝠追击（吸血鬼越击）
		if (Dungeon.hero != null && Dungeon.hero.isAlive() && leapCd <= 0 && leapTurns <= 0) {
			int heroPos = Dungeon.hero.pos;
			boolean heroVisible = heroPos >= 0 && heroPos < fieldOfView.length && fieldOfView[heroPos];
			if (!heroVisible) {
				startLeap( heroPos );
				spend( TICK );
				return true;
			}
		}

		//常规战斗：视野、寻路、射程与 doAttack 的调度全部交给基类裁决
		//（射程与视线在 canAttack() 中裁决；远近切换在 doAttack() 中裁决）
		return super.act();
	}

	@Override
	public synchronized void updateSpriteState() {
		super.updateSpriteState();
		if (sprite instanceof VampireCountSprite) {
			VampireCountSprite count = (VampireCountSprite) sprite;
			if (leapTurns > 0) count.batForm( true );
			if (staggered) count.stagger();
		}
	}

	//==================== 越击 ====================
	private void startLeap( int cell ) {
		leapTarget = cell;
		leapTurns = LEAP_TURNS;
		leapCd = LEAP_CD;
		if (sprite instanceof VampireCountSprite) {
			((VampireCountSprite) sprite).batForm( true );
		}
		if (Dungeon.level.heroFOV[pos]) {
			yell( Messages.get( this, "leap" ) );
		}
	}

	private void endLeap() {
		leapTurns = 0;
		leapTarget = -1;
		if (sprite instanceof VampireCountSprite) {
			((VampireCountSprite) sprite).batForm( false );
		}
	}

	//==================== 攻击（远近切换，口径完全对齐既有远程单位）====================
	/** 远程射程上限（法球），与既有远程单位同口径（邪恶弓箭手 RANGE=6） */
	public static final int RANGE = 6;

	/**
	 * 可否攻击：相邻 → 近战；否则须「射程 ≤ RANGE」且「法球弹道无阻挡」。
	 * <p>用 {@link Ballistica#MAGIC_BOLT} 做直线视线判定：被墙体阻挡时 collisionPos 不是敌人所在格 → 拒绝远程。
	 * 视野（fieldOfView）由基类 Mob.act 在调用 doAttack 前已裁决（失明/无视野时根本不会走到这里）。
	 */
	@Override
	protected boolean canAttack( Char enemy ) {
		if (super.canAttack( enemy )) return true;
		return Dungeon.level.distance( pos, enemy.pos ) <= RANGE
				&& new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT ).collisionPos == enemy.pos;
	}

	/**
	 * 攻击调度：相邻或被阻挡 → 近战（标准流程，内可触发鲜血啃咬）；
	 * 否则先召唤蝙蝠（场上至多 1 只），再发射血色法球。
	 */
	@Override
	protected boolean doAttack( Char enemy ) {

		//相邻，或法球弹道被墙挡住 → 近战
		if (Dungeon.level.adjacent( pos, enemy.pos )
				|| new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT ).collisionPos != enemy.pos) {
			return super.doAttack( enemy );
		}

		//距离 ≥2 且视线通畅：先召唤 1 只蝙蝠索敌（场上至多 1 只）
		if (batCount() == 0 && summonBat()) {
			if (sprite != null) sprite.zap( enemy.pos );
			spend( attackDelay() );
			return true;
		}

		//远程：发射血色法球（红袍萨满同款红色弹道）。
		//表现与结算分离且同步：弹道仅作视觉，伤害本回合即时结算——避免依赖弹道回调推进回合
		//（本项目已知缺陷类：回调丢失会导致 actor 线程冻结）。
		if (sprite != null && (sprite.visible || enemy.sprite.visible)) {
			if (sprite instanceof VampireCountSprite) {
				((VampireCountSprite) sprite).bloodBolt( enemy.pos );
			}
			MagicMissile.boltFromChar( sprite.parent, MagicMissile.SHAMAN_RED, sprite, enemy.pos, null );
		}
		rangedStrike( enemy, damageRoll() );
		Invisibility.dispel( this );
		spend( attackDelay() );
		return true;
	}

	/** 鲜血啃咬：下一次近战攻击必定命中（accMulti 放大到必中档） */
	@Override
	public boolean attack( Char enemy, float dmgMulti, float dmgBonus, float accMulti ) {
		if (biteReady) {
			biteReady = false;
			biteActive = true;
			return super.attack( enemy, dmgMulti, dmgBonus, 1000f );
		}
		return super.attack( enemy, dmgMulti, dmgBonus, accMulti );
	}

	/** 远程结算：命中判定 → 伤害（走标准 damage 流程，受目标防御结算）→ 25% 吸血 */
	private void rangedStrike( Char enemy, int dmg ) {
		if (enemy == null || !enemy.isAlive()) return;
		if (hit( this, enemy, true )) {
			enemy.damage( dmg, this );
			lifestealOnHit( dmg );
		} else if (enemy.sprite != null) {
			enemy.sprite.showStatus( CharSprite.NEUTRAL, enemy.defenseVerb() );
		}
	}

	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );

		//吸血 25%：按本次伤害回复自身
		lifestealOnHit( damage );

		//近战计数：每 3 次后，下一次近战为鲜血啃咬
		meleeCount++;
		if (meleeCount % BITE_EVERY == 0) {
			biteReady = true;
		}

		//本次为鲜血啃咬：流血 5 回合 + 额外 50% 真实伤害（口径同「时间领主」强化普攻）+ 撕咬特效
		if (biteActive) {
			biteActive = false;
			Buff.affect( enemy, Bleeding.class ).set( 5f, this.getClass() );
			VampireBiteFx.show( enemy );
			int extra = Math.round( damage * BITE_TRUE_PCT );
			if (extra > 0 && enemy.isAlive()) {
				enemy.damage( extra, this );
				if (enemy.sprite != null) {
					enemy.sprite.showStatus( CharSprite.NEGATIVE, Messages.get( this, "true_dmg", extra ) );
				}
			}
			GLog.w( Messages.get( this, "blood_bite" ) );
		}
		return damage;
	}

	/** 吸血 25%：近战与远程共用（按本次造成的伤害回复自身） */
	private void lifestealOnHit( int dmg ) {
		int heal = Math.round( dmg * LIFESTEAL );
		if (heal > 0 && HP < HT) {
			HP = Math.min( HT, HP + heal );
			if (sprite != null) {
				sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( heal ), FloatingText.HEALING );
			}
		}
	}

	//==================== 受伤：火焰易伤 + 凝滞 ====================
	@Override
	public void damage( int dmg, Object src ) {

		//火焰易伤：额外受到自身最大生命 5% 的伤害
		if (dmg > 0 && ImmortalCloakFuncs.isFireSource( src )) {
			dmg += Math.max( 1, Math.round( HT * FIRE_EXTRA_HT_PCT ) );
		}

		//非火焰致命：不死亡，转为凝滞（HP 压到 1，每回合回血，满血恢复行动）
		if (!ImmortalCloakFuncs.isFireSource( src ) && dmg > 0 && isAlive() && dmg >= HP && HP > 0) {
			if (HP > 1) {
				super.damage( HP - 1, src );
			}
			enterStagger();
			return;
		}

		super.damage( dmg, src );
	}

	private void enterStagger() {
		if (!staggered) {
			staggered = true;
			if (sprite instanceof VampireCountSprite) {
				//把斗篷裹在身上遮住自己（专用动画帧）+ 整体透明度 70%
				((VampireCountSprite) sprite).stagger();
			}
			//凝滞时的一句嘲讽（只喊一次；staggered 标志本身保证幂等）
			yell( Messages.get( this, "taunt_stagger" ) );
			GLog.w( Messages.get( this, "stagger" ) );
		}
	}

	/** 凝滞期间：防御归零（更容易被继续命中），但非火焰伤害不会致死 */
	@Override
	public int defenseSkill( Char enemy ) {
		if (staggered) return 0;
		return super.defenseSkill( enemy );
	}

	//==================== 死亡与进化 ====================
	@Override
	public void notice() {
		super.notice();
		Bestiary.setSeen( getClass() );
		Bestiary.countEncounter( getClass() );
	}

	@Override
	public void die( Object cause ) {
		//本次遭遇了结：击杀、或被"交还斗篷"后消失（此后不再跨层跟随）
		Dungeon.vampireCountResolved = true;

		//进化口径（2026-10-22 调整）：装备着不朽斗篷时，伯爵【死亡即进化】，不再限定"玩家击杀"——
		//  火焰、陷阱、其它怪物、环境等任何致死来源都算；
		//  "交还斗篷后消失"走 die(null)（bribed=true）属于中立消散、不是死亡，仍不进化。
		Hero hero = Dungeon.hero;
		if (!bribed && hero != null && hero.isAlive() && hero.belongings != null) {
			if (hero.belongings.armor instanceof ImmortalCloak) {
				//已装备：原地替换为始祖斗篷
				ImmortalCloak old = (ImmortalCloak) hero.belongings.armor;
				AncestorImmortalCloak evolved = old.evolve();
				hero.belongings.armor = evolved;
				hero.updateHT( false );
				if (hero.sprite instanceof HeroSprite) {
					//沿用白银狮子头的安全换装：挂起换装、待当前动画收尾后再刷新（避免打断动画导致英雄 busy）
					((HeroSprite) hero.sprite).requestArmorRefresh();
				}
				Buff.affect( hero, ImmortalThirstBuff.class );
				GLog.p( Messages.get( this, "evolve" ) );
			} else if (ImmortalCloakFuncs.carryingImmortalCloak( hero )) {
				//斗篷在背包：找到实例，进化后放回原背包位置（已装备时只处理装备槽，避免复制）
				ImmortalCloak carried = findCarriedImmortalCloak( hero );
				if (carried != null) {
					AncestorImmortalCloak evolved = carried.evolve();
					if (replaceItemInBags( hero, carried, evolved )) {
						Buff.affect( hero, ImmortalThirstBuff.class );
						GLog.p( Messages.get( this, "evolve" ) );
					}
				}
			}
		}

		//专属掉落：玩家击杀时 10% 概率掉落噬血剑（吸血鬼家族最喜爱的剑）
		if (cause == Dungeon.hero && Dungeon.hero != null && Dungeon.hero.isAlive()
				&& Random.Float() < 0.10f) {
			Dungeon.level.drop( new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BloodthirstSword(), pos ).sprite.drop();
		}

		super.die( cause );
	}

	/** 在英雄的背包树（主背包 + 各子背包）中查找不朽斗篷实例（不含装备槽）。 */
	private static ImmortalCloak findCarriedImmortalCloak( Hero hero ) {
		if (hero == null || hero.belongings == null) return null;
		for (Bag bag : hero.belongings.getBags()) {
			if (bag == null) continue;
			for (Item it : bag.items) {
				if (it instanceof ImmortalCloak) return (ImmortalCloak) it;
			}
		}
		return null;
	}

	/**
	 * 用进化后的斗篷原地替换背包中的旧实例（保持所在背包与索引），并迁移快捷栏槽位。
	 * 返回是否替换成功；找不到（并发/已被移走）时返回 false，调用方不做任何额外处理。
	 */
	private static boolean replaceItemInBags( Hero hero, Item oldItem, Item newItem ) {
		if (hero == null || hero.belongings == null) return false;
		for (Bag bag : hero.belongings.getBags()) {
			if (bag == null) continue;
			for (int i = 0; i < bag.items.size(); i++) {
				if (bag.items.get( i ) == oldItem) {
					int slot = Dungeon.quickslot.getSlot( oldItem );
					bag.items.set( i, newItem );
					if (slot != -1) Dungeon.quickslot.setSlot( slot, newItem );
					Item.updateQuickslot();
					return true;
				}
			}
		}
		return false;
	}

	//==================== 序列化 ====================
	private static final String STAGGERED = "staggered";
	private static final String MELEE_COUNT = "melee_count";
	private static final String BITE_READY = "bite_ready";
	private static final String KEY_LEAP_CD = "leap_cd";
	private static final String KEY_LEAP_TURNS = "leap_turns";
	private static final String LEAP_TARGET = "leap_target";
	private static final String BRIBED = "bribed";
	private static final String CLOAK_TARGET = "cloak_target";
	private static final String VANISHING = "vanishing";
	private static final String BRIBE_TURNS = "bribe_turns";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( STAGGERED, staggered );
		bundle.put( MELEE_COUNT, meleeCount );
		bundle.put( BITE_READY, biteReady );
		bundle.put( KEY_LEAP_CD, leapCd );
		bundle.put( KEY_LEAP_TURNS, leapTurns );
		bundle.put( LEAP_TARGET, leapTarget );
		bundle.put( BRIBED, bribed );
		bundle.put( CLOAK_TARGET, cloakTarget );
		bundle.put( VANISHING, vanishing );
		bundle.put( BRIBE_TURNS, bribeTurns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		staggered = bundle.getBoolean( STAGGERED );
		meleeCount = bundle.getInt( MELEE_COUNT );
		biteReady = bundle.getBoolean( BITE_READY );
		leapCd = bundle.getInt( KEY_LEAP_CD );
		leapTurns = bundle.getInt( KEY_LEAP_TURNS );
		leapTarget = bundle.getInt( LEAP_TARGET );
		bribed = bundle.getBoolean( BRIBED );
		cloakTarget = bundle.getInt( CLOAK_TARGET );
		vanishing = bundle.getBoolean( VANISHING );
		bribeTurns = bundle.contains( BRIBE_TURNS ) ? bundle.getInt( BRIBE_TURNS ) : 0;
		if (bribed) {
			alignment = Alignment.NEUTRAL;
		}
	}
}
