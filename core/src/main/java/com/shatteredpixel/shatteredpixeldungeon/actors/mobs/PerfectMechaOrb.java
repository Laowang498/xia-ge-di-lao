/*
 * 完美机甲 · 魔法光球（携带技能「魔法光球」的部署物）。
 *
 * 口径：docs/完美机甲BOSS/CONSENSUS §5.1 魔法光球 + §2 已确认决策。
 * - 部署：BOSS 左右两格各 1 只（无碰撞体积，不因占用/墙体跳过——共识 A9）；
 * - 50% 透明度休眠，1 回合后激活（100% 透明度）；
 * - 激活后每回合向 3 格内最近敌人移动（无视墙体），与敌人重叠/相邻时爆炸：
 *   6~12 魔法伤害并消失；（词条挑战/绝命头目/12+挑战）额外施加 2 回合虚弱；
 * - 不可被普通攻击破坏（飘「免疫」）；可被爆炸类伤害与
 *   水爆魔药/露水魔瓶/冰冻场/冰法杖/露水飞弹露珠摧毁（静态钩子 destroyAtCell）；
 * - 无掉落无经验，不进自然刷怪池；随层存档（普通 Mob bundle 路径）。
 *
 * 精灵：复用 ElementalSprite.Shock（电元素球体）+ 透明度控制；后续如需专属光球美术由用户提供。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ExplosiveTrap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ElementalSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class PerfectMechaOrb extends Mob {

	/** 魔法伤害标记：进 AntiMagic.RESISTS（魔伤减免/魔伤飘字口径）。 */
	public static class OrbMagic {}

	{
		spriteClass = ElementalSprite.Shock.class;

		HP = HT = 1;            //不可攻击：伤害入口全部拦截（见 damage），此值仅占位
		EXP = 0;
		maxLvl = 0;
		state = HUNTING;        //走自定义 act，不使用 Mob 常规狩猎 AI

		properties.add( Property.INORGANIC );

		immunities.add( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class );
		immunities.add( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep.class );
		immunities.add( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison.class );
		immunities.add( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class );
		immunities.add( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill.class );
		immunities.add( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror.class );
		immunities.add( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm.class );
	}

	/** 是否已激活（false=休眠 50% 透明度，下回合激活）。 */
	private boolean active = false;

	/** 部署者（完美机甲）引用，仅用于标记/日志，不参与存档。 */
	private PerfectMechaBoss owner;

	public void setOwner( PerfectMechaBoss boss ) {
		this.owner = boss;
	}

	@Override
	public int defenseSkill( Char enemy ) {
		return 1000;   //不可被命中（伤害入口另有一层拦截）
	}

	@Override
	public int drRoll() {
		return 0;
	}

	// ==================== 主循环 ====================

	@Override
	protected boolean act() {
		if (!active) {
			active = true;
			if (sprite != null) {
				sprite.alpha( 1f );
			}
			spend( TICK );
			return true;
		}

		//激活：找 3 格内最近敌方单位（英雄阵营）
		Char target = nearestEnemyWithin( 3 );
		if (target == null) {
			spend( TICK );
			return true;
		}

		//重叠或相邻 → 爆炸
		if (target.pos == pos || Dungeon.level.adjacent( pos, target.pos )) {
			explode( target );
			return true;
		}

		//向目标移动 1 格（无视墙体：无碰撞体积，直接位移；目标格有单位也可进入）
		int w = Dungeon.level.width();
		int dx = Integer.compare( target.pos % w, pos % w );
		int dy = Integer.compare( target.pos / w, pos / w );
		int next = -1;
		if (dx != 0) {
			int cand = (pos / w) * w + (pos % w) + dx;
			if (Dungeon.level.insideMap( cand ) && cand != pos) next = cand;
		}
		if (next == -1 && dy != 0) {
			int cand = pos + dy * w;
			if (Dungeon.level.insideMap( cand ) && cand != pos) next = cand;
		}
		if (next != -1) {
			move( next );
		}
		spend( TICK );
		return true;
	}

	/** 3 格内最近敌方单位（英雄与英雄友军=ALLY 阵营）；无则 null。 */
	private Char nearestEnemyWithin( int range ) {
		Char best = null;
		int bestDist = Integer.MAX_VALUE;
		//英雄优先
		if (Dungeon.hero != null && Dungeon.hero.isAlive()) {
			int d = Dungeon.level.distance( pos, Dungeon.hero.pos );
			if (d <= range) {
				best = Dungeon.hero;
				bestDist = d;
			}
		}
		if (Dungeon.level.mobs != null) {
			for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )) {
				if (m == null || !m.isAlive() || m == this || m == owner) continue;
				if (m.alignment != Alignment.ALLY) continue;   //只打英雄阵营（ALLY=英雄+友军）
				int d = Dungeon.level.distance( pos, m.pos );
				if (d <= range && d < bestDist) {
					best = m;
					bestDist = d;
				}
			}
		}
		return best;
	}

	/** 爆炸：6~12 魔法伤害并自毁；（挑战条件）额外 2 回合虚弱。 */
	private void explode( Char target ) {
		if (target != null && target.isAlive()) {
			int dmg = Random.NormalIntRange( 6, 12 );
			if (target != Dungeon.hero) {
				dmg = Math.max( 0, dmg - target.drRoll() );
			}
			target.damage( dmg, new OrbMagic() );
			//挑战条件：词条挑战 / 绝命头目 / 12+挑战 → 2 回合虚弱
			if (target.isAlive()
					&& (Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE )
					|| Dungeon.isChallenged( Challenges.STRONGER_BOSSES )
					|| Challenges.activeChallenges() >= 12)) {
				Buff.prolong( target, Weakness.class, 2f );
			}
		}

		if (sprite != null) {
			CellEmitter.get( pos ).burst( SparkParticle.FACTORY, 12 );
			CellEmitter.center( pos ).burst( Speck.factory( Speck.BONE), 6 );
		}
		destroy( null );
	}

	// ==================== 摧毁通道 ====================

	@Override
	public void damage( int dmg, Object src ) {
		//普通攻击/普通魔法伤害：完全免疫（飘「免疫」）
		if (isDestructiveSrc( src )) {
			destroy( src );
		} else if (dmg > 0 && sprite != null) {
			sprite.showStatus( CharSprite.POSITIVE, Messages.get( Char.class, "invulnerable" ) );
		}
	}

	/** 爆炸类伤害源（可摧毁光球）。 */
	private static boolean isDestructiveSrc( Object src ) {
		return src instanceof Bomb
				|| src instanceof ExplosiveTrap
				|| src instanceof OrbDestroyer;
	}

	/** 爆炸/水冰摧毁通道共用的伤害源标记。 */
	public static class OrbDestroyer {}

	/**
	 * 静态摧毁入口：水爆魔药（GeyserTrap）/ 冰冻场（Freezing）/ 冰法杖 / 露水飞弹等
	 * 在其作用格调用；该格及相邻格上的光球一并摧毁（水/冰有溅射）。
	 */
	public static void destroyAtCell( int cell ) {
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()) return;
		for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (m instanceof PerfectMechaOrb && m.isAlive()
					&& (m.pos == cell || Dungeon.level.adjacent( m.pos, cell ))) {
				((PerfectMechaOrb) m).destroy( new OrbDestroyer() );
			}
		}
	}

	/** 自毁（无经验无掉落）。 */
	private void destroy( Object src ) {
		if (src != null) {
			GLog.i( Messages.get( PerfectMechaOrb.class, "destroyed" ) );
		}
		if (sprite != null) {
			sprite.die();
		}
		die( src != null ? src : this );
	}

	@Override
	public void die( Object cause ) {
		//不计经验不掉落（心之钢等口径：部署物）
		super.die( cause );
	}

	@Override
	public void rollToDropLoot() {
		//无掉落
	}

	// ==================== 序列化 ====================

	private static final String ACTIVE = "orb_active";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( ACTIVE, active );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		active = bundle.contains( ACTIVE ) && bundle.getBoolean( ACTIVE );
		if (sprite != null) {
			sprite.alpha( active ? 1f : 0.5f );
		}
	}
}
