/*
 * 围攻事件（破败城市9层特殊关卡）友方单位基类。
 *
 * 框架职责：
 * - 阵营 ALLY：原版 Mob.chooseEnemy 的 ALLY 分支自动索敌 ENEMY 单位；
 *   同时敌方单位（僵尸方）会自动把 ALLY 单位（含本类）纳入敌人（原版 ENEMY 分支），无需改僵尸代码。
 * - 无经验无掉落：EXP=0、loot 保持 null；不计入主线图鉴统计（由关卡/图鉴侧控制）。
 * - 玩家伤害免疫：英雄直接造成的伤害（近战/射击/投掷）无效并给出提示。
 * - 远程攻击框架：rangedRange()>0 的单位在射程内且弹道无阻挡时发射箭矢（MissileSprite 弹道视觉），
 *   相邻时自动切换为近战（doAttack 分支）。
 * - 相邻点击 = 互换位置（Char.interact 默认实现，消耗玩家 1 回合），无需额外代码。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.CrystalMineLevel;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.ArrayList;

public abstract class SiegeAllyMob extends Mob {

	{
		alignment = Alignment.ALLY;
		EXP = 0;      // 击杀不提供经验（无经验奖励）
		maxLvl = 0;
		intelligentAlly = false;  // 见敌就战（不挑剔敌人是否在游荡/睡眠）
		//默认 Hunting 的攻击分支被 enemyInFOV 门控（友方单位的视野数据不可靠，表现为"只靠近不攻击"），
		//这里统一改用自定义索敌：能攻击（远程=射程内且弹道通畅；近战=相邻）就攻击，否则靠近。
		HUNTING = new SiegeHunting();
		state = HUNTING;
	}

	// Stay inside normal Mob.act: paralysis, sleep, fear, taunt and attacks still come first.
	private boolean orderedHere() {
		return Dungeon.level instanceof CrystalMineLevel
				&& ((CrystalMineLevel) Dungeon.level).hasOrder(this);
	}

	@Override
	protected boolean act() {
		// A temporary panic can leave a surviving escort wandering after it wears off.
		if (state == WANDERING && orderedHere()) state = HUNTING;
		return super.act();
	}

	private boolean marchOrWait() {
		if (orderedHere() && !rooted) {
			int old = pos;
			int next = ((CrystalMineLevel) Dungeon.level).nextPost(this);
			if (next >= 0 && next != pos && Dungeon.level.adjacent(pos, next) && getCloser(next)) {
				spend(1 / speed());
				return moveSprite(old, pos);
			}
		}
		spend(TICK);
		return true;
	}


	/**
	 * 友方单位专用索敌（不依赖 enemyInFOV）：
	 * 目标失效时重新索敌；可攻击则攻击（远程/近战由 canAttack 分支决定）；否则向目标靠近。
	 */
	protected class SiegeHunting extends Mob.Hunting {
		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			enemySeen = enemyInFOV;

			if (enemy == null || !enemy.isAlive() || !Actor.chars().contains( enemy )) {
				enemy = chooseEnemy();
			}
			if (enemy == null || !enemy.isAlive() || enemy.invisible > 0) {
				return marchOrWait();
			}

			if (canAttack( enemy )) {
				target = enemy.pos;
				return doAttack( enemy );
			}

			int oldPos = pos;
			if (getCloser( enemy.pos )) {
				spend( 1 / speed() );
				return moveSprite( oldPos, pos );
			}
			return marchOrWait();
		}
	}

	//*************************** 属性（子类构造时赋值） ***************************

	protected int meleeDmgMin, meleeDmgMax, meleeAcc;
	protected int rangedDmgMin, rangedDmgMax, rangedAcc;

	/** 远程射程（<=1 表示纯近战单位） */
	protected int rangedRange() {
		return 0;
	}

	protected boolean isRanged() {
		return rangedRange() > 0;
	}

	/** 本次攻击是否为远程（瞬态；doAttack 分支设置，damageRoll/attackSkill 据此取值） */
	protected boolean rangedAttack = false;

	@Override
	public int damageRoll() {
		if (rangedAttack && isRanged()) {
			return Random.NormalIntRange( rangedDmgMin, rangedDmgMax );
		}
		return Random.NormalIntRange( meleeDmgMin, meleeDmgMax );
	}

	@Override
	public int attackSkill( Char target ) {
		if (rangedAttack && isRanged()) {
			return rangedAcc;
		}
		return meleeAcc;
	}

	//*************************** 玩家伤害免疫 ***************************

	//限流提示（静态，避免每次攻击刷屏）
	private static float lastWarnTime = -100f;

	@Override
	public void damage( int dmg, Object src ) {
		//玩家造成的伤害对友军无效：英雄本体（近战/射击/投掷）、武器附魔附加伤害、牧师法术等
		if (isPlayerCaused( src )) {
			if (Game.elapsed - lastWarnTime > 2f) {
				lastWarnTime = Game.elapsed;
				GLog.w("这是友军，你的攻击无法伤害他。");
			}
			return;
		}
		super.damage( dmg, src );
	}

	/**
	 * 是否为玩家来源的伤害。
	 * 英雄本体 → src 是 Hero；附魔附加伤害 → src 是附魔实例（Weapon.Enchantment）；
	 * 牧师法术附伤（圣光武器/重击）→ src 是 ClericSpell 实例。
	 * 敌人攻击的 src 恒为其 Char 自身，天然不命中本判定。
	 */
	private static boolean isPlayerCaused( Object src ) {
		return src == Dungeon.hero
				|| src instanceof Weapon.Enchantment
				|| src instanceof ClericSpell;
	}

	//*************************** 远程攻击框架 ***************************

	/** 可攻击判定：远程=射程内且弹道无墙阻挡；近战=相邻（原版） */
	@Override
	protected boolean canAttack( Char enemy ) {
		if (isRanged() && !Dungeon.level.adjacent( pos, enemy.pos )) {
			//弹道判定刻意不含 STOP_CHARS：角色（含前排友军）不阻挡弹道，
			//符合"远程攻击穿过友方单位"的设定；用 PROJECTILE 会被前排友军挡住 → 弓箭手无射界只靠近。
			return Dungeon.level.distance( pos, enemy.pos ) <= rangedRange()
					&& new Ballistica( pos, enemy.pos,
							Ballistica.STOP_TARGET | Ballistica.STOP_SOLID ).collisionPos == enemy.pos;
		}
		return super.canAttack( enemy );
	}

	@Override
	protected boolean doAttack( Char enemy ) {
		if (isRanged() && !Dungeon.level.adjacent( pos, enemy.pos ) ) {
			return doRangedAttack( enemy );
		}
		rangedAttack = false;
		return super.doAttack( enemy );
	}

	/** 远程射击：消耗回合时间 → 播放射击动画 + 箭矢弹道 → 落地回调结算 */
	protected boolean doRangedAttack( final Char enemy ) {
		rangedAttack = true;
		spend( attackDelay() );

		if (sprite != null && (sprite.visible || enemy.sprite.visible)) {
			sprite.zap( enemy.pos );
			try {
				((MissileSprite) sprite.parent.recycle( MissileSprite.class ))
						.reset( sprite, enemy.pos, new SiegeArrow(), new Callback() {
							@Override
							public void call() {
								rangedAttackResolve( enemy );
								next();
							}
						} );
				return false;
			} catch (Throwable t) {
				//弹道失败也要完成伤害结算，避免卡回合
				Game.reportException( t );
				rangedAttackResolve( enemy );
				return true;
			}
		} else {
			rangedAttackResolve( enemy );
			return true;
		}
	}

	/** 远程命中判定与结算（弹道落地时调用；目标可能已死亡/离场） */
	protected void rangedAttackResolve( Char enemy ) {
		if (enemy == null || !enemy.isAlive() || !Dungeon.level.mobs.contains( enemy )) {
			return;
		}
		if (hit( this, enemy, false )) {
			int dmg = damageRoll();
			enemy.damage( dmg, this );
		} else if (enemy.sprite != null) {
			enemy.sprite.showStatus( CharSprite.NEUTRAL, enemy.defenseVerb() );
		}
	}

	/** 弓箭弹道视觉用轻量道具（仅用于 MissileSprite 显示，不参与实际投掷/结算） */
	public static class SiegeArrow extends MissileWeapon {

		{
			image = ItemSpriteSheet.SPIRIT_ARROW;
			hitSound = Assets.Sounds.HIT_ARROW;
		}

		@Override
		public ArrayList<String> actions( Hero hero ) {
			return new ArrayList<>();
		}

		@Override
		public String defaultAction() {
			return null;
		}

		@Override
		public int defaultQuantity() {
			return 1;
		}

		@Override
		public int damageRoll( Char owner ) {
			return 0;
		}

		@Override
		public Item split( int amount ) {
			return null;
		}

		@Override
		public boolean isUpgradable() {
			return false;
		}
	}
}