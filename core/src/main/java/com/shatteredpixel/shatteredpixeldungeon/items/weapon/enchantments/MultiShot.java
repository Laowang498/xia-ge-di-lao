/*
 * 虾哥地牢：多重射击 —— 投掷物专属附魔。
 *
 * 主投掷物命中主目标后，以主目标为中心，向半径内其他敌对单位额外发射同款投掷物：
 *   - 基础数量：1 个额外敌人；基础半径：1 格（炸弹弩投射物为 2 格，见 BombCrossbow.multiShotRadius）
 *   - 每 100% 附魔增幅：额外敌人数量 +1、索敌半径 +1（向下取整）
 *   - 复制投掷物独立命中判定，伤害 ×30%、攻击特效 ×30%，不额外消耗耐久/数量
 *   - 只命中敌对单位、不触发递归（复制体 multiShotCopy=true）
 *
 * 触发入口：MissileWeapon.onThrow 命中分支；炸弹弩投射物在自身爆炸结算中调用。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Comparator;

public class MultiShot extends Weapon.Enchantment {

	/** 复制投掷物的伤害/攻击特效系数。 */
	public static final float COPY_SCALE = 0.3f;

	private static final ItemSprite.Glowing ORANGE = new ItemSprite.Glowing( 0xFF9A3C, 0.6f );

	@Override
	public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
		//触发在 MissileWeapon.onThrow 命中分支，命中时本身不额外生效
		return damage;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return ORANGE;
	}

	@Override
	public boolean thrownOnly() {
		return true;
	}

	@Override
	public boolean compatibleWith( Weapon wep ) {
		return wep instanceof MissileWeapon;
	}

	/**
	 * 主投掷命中后触发多重射击。
	 * @param attacker 投掷者
	 * @param thrown   本次投掷物（复制体不会再触发）
	 * @param mainCell 主目标所在格
	 */
	public static void tryTrigger( Char attacker, MissileWeapon thrown, int mainCell ) {
		if (attacker == null || thrown == null || thrown.multiShotCopy) return;
		if (Dungeon.level == null) return;
		if (!(attacker instanceof Hero)) return;
		if (!thrown.hasEnchant( MultiShot.class, attacker )) return;

		Char main = Actor.findChar( mainCell );
		if (main == null || main.alignment != Char.Alignment.ENEMY) return;

		//精灵弓的箭等非静态内部类无法通过反射 duplicate()，直接跳过（弓本体无法正常获得投掷物专属附魔）
		Class<?> cls = thrown.getClass();
		if (Reflection.isMemberClass( cls ) && !Reflection.isStatic( cls )) return;

		//近战武器的投掷副本（三叉戟系 Thrown 等）不触发多重射击
		Class<?> enclosing = cls.getEnclosingClass();
		if (enclosing != null && com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon.class
				.isAssignableFrom( enclosing )) return;

		//每 100% 附魔增幅：数量 +1、半径 +1（向下取整）
		int extra = Math.max( 0,
				(int)Math.floor( Weapon.Enchantment.genericProcChanceMultiplier( attacker ) - 1f ) );
		int count  = 1 + extra;
		int radius = Math.max( 1, thrown.multiShotRadius() ) + extra;

		ArrayList<Char> candidates = new ArrayList<>();
		for (Char ch : Actor.chars()) {
			if (ch == attacker || ch == main) continue;
			if (!ch.isAlive()) continue;
			if (ch.alignment != Char.Alignment.ENEMY) continue;
			if (ch.pos < 0 || ch.pos >= Dungeon.level.length()) continue;
			//只索敌英雄视野内的目标
			if (!Dungeon.level.heroFOV[ch.pos]) continue;
			if (Dungeon.level.distance( mainCell, ch.pos ) > radius) continue;
			//未发现的被动单位（事件 NPC 等）不受误伤
			if (ch instanceof Mob) {
				Mob m = (Mob)ch;
				if (m.state == m.PASSIVE
						&& !(Dungeon.level.mapped[ch.pos] || Dungeon.level.visited[ch.pos])) {
					continue;
				}
			}
			candidates.add( ch );
		}
		if (candidates.isEmpty()) return;

		candidates.sort( Comparator.comparingInt( ch -> Dungeon.level.distance( mainCell, ch.pos ) ) );
		int n = Math.min( count, candidates.size() );

		Hero hero = (Hero)attacker;
		for (int i = 0; i < n; i++) {
			Char target = candidates.get( i );
			if (!target.isAlive()) continue;

			MissileWeapon copy = (MissileWeapon)thrown.duplicate();
			if (copy == null) continue;

			copy.quantity( 1 );
			copy.parent = null;
			copy.setID = thrown.setID;
			copy.spawnedForEffect = true;
			//复制弹不结算回合（整次投掷只消耗 1 回合）
			copy.castNoTurnSpend = true;
			copy.multiShotCopy = true;
			copy.multiShotDamageScale = COPY_SCALE;
			copy.multiShotProcScale = COPY_SCALE;

			copy.cast( hero, target.pos );
		}
	}
}
