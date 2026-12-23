/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeavyWound;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SuccubusSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

public class Succubus extends Mob {

	private int blinkCooldown = 0;

	//新增：魅惑成功后，登记目标，在魅魔的下一个回合对其施加 10 层重伤（持续 1 回合）
	private Char pendingWoundTarget = null;

	//新增：前女友变体（生成时 35% 概率）——仅改名 + 血量 15000 + 每次攻击命中自身损失 15% 最大生命值
	//protected：供子类（祭坛束缚事件房的"前女友"）在生成时强制指定变体
	protected boolean exGirlfriend = false;

	/** Whether this instance is the high-HP Ex-Girlfriend variant, including event variants. */
	public final boolean isExGirlfriend() {
		return exGirlfriend;
	}
	
	{
		spriteClass = SuccubusSprite.class;

		//前女友变体：生成时 15% 概率（其余属性/机制/掉落沿用魅魔）
		exGirlfriend = Random.Float() < 0.15f;

		HP = HT = exGirlfriend ? 15000 : 80;
		defenseSkill = 25;
		viewDistance = Light.DISTANCE;
		
		EXP = 12;
		maxLvl = 25;
		
		loot = Generator.Category.SCROLL;
		lootChance = 0.33f;

		properties.add(Property.DEMONIC);
	}
	
	@Override
	public void makeChessUnit(com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit) {
		exGirlfriend = false;
		super.makeChessUnit(unit);
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 25, 30 );
	}
	
	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );
		
		if (enemy.buff(Charm.class) != null ){
			if (chessUnit != null) {
				int shield = chessUnit.star >= 3 ? 35 : chessUnit.star == 2 ? 20 : 10;
				Buff.affect(this, Barrier.class).setShield(shield);
				if (sprite != null) {
					sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(shield), FloatingText.SHIELDING);
				}
				if (Dungeon.level.heroFOV[pos]) {
					Sample.INSTANCE.play( Assets.Sounds.CHARMS );
				}
				return damage;
			}
			int shield = (HP - HT) + (5 + damage);
			if (shield > 0){
				HP = HT;
				if (shield < 5){
					sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(5-shield), FloatingText.HEALING);
				}

				Buff.affect(this, Barrier.class).setShield(shield);
				sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(shield), FloatingText.SHIELDING);
			} else {
				HP += Math.round( 5 + damage );
				sprite.showStatusWithIcon(CharSprite.POSITIVE, "5", FloatingText.HEALING);
			}
			if (Dungeon.level.heroFOV[pos]) {
				Sample.INSTANCE.play( Assets.Sounds.CHARMS );
			}
		} else if (Random.Int( 3 ) == 0) {
			Charm c = Buff.affect( enemy, Charm.class, Charm.DURATION/2f );
			c.object = id();
			c.ignoreNextHit = true; //so that the -5 duration from succubus hit is ignored
			//登记目标：下一个回合若其仍被魅惑，则施加 10 层重伤
			pendingWoundTarget = enemy;
			if (Dungeon.level.heroFOV[enemy.pos]) {
				enemy.sprite.centerEmitter().start(Speck.factory(Speck.HEART), 0.2f, 5);
				Sample.INSTANCE.play(Assets.Sounds.CHARMS);
			}
		}

		//前女友：每次攻击命中自身损失 15% 最大生命值（自损，不走护盾/护甲）
		//自损触发条件抽成 selfInflictOn(enemy)，子类可覆写（如：只对玩家自损、打 NPC 不自损）
		if (selfInflictOn(enemy)) {
			selfInflict();
		}

		return damage;
	}

	/**
	 * 是否本次命中触发"前女友自损"。默认 = 前女友变体即触发（原版行为不变）。
	 * 子类可覆写为"仅在攻击玩家时触发"。
	 */
	protected boolean selfInflictOn(Char enemy) {
		return exGirlfriend;
	}

	/** 前女友命中自损：默认 20% 最大生命值；子类可覆写（事件房版本保持 15%）。 */
	protected float selfInflictRatio() {
		return 0.20f;
	}

	/** 前女友每次受到火焰伤害额外附加的最大生命比例（默认 12%）。 */
	protected float fireExtraRatio() {
		return 0.12f;
	}

	private void selfInflict() {
		if (!isAlive()) return;
		int self = Math.round( HT * selfInflictRatio() );
		if (self <= 0) return;

		HP -= self;
		if (sprite != null) {
			sprite.showStatus( CharSprite.NEGATIVE, "-" + self );
		}
		if (HP <= 0) {
			HP = 0;
			die(this);
		}
	}

	//新增：前女友受到火焰伤害时，额外受到 5% 最大生命值的火焰伤害。
	//重入保护：追加的那次火焰伤害不再触发追加，避免无限递归。
	private transient boolean fireExtraApplying = false;

	@Override
	public void damage( int dmg, Object src ) {
		boolean fire = exGirlfriend && !fireExtraApplying && dmg > 0 && isAlive() && isFireDamage( src );
		super.damage( dmg, src );
		if (fire && isAlive()) {
			int extra = Math.max( 1, Math.round( HT * fireExtraRatio() ) );
			fireExtraApplying = true;
			try {
				//以火焰伤害源结算该追加伤害，享受火焰减免/抗性；飘字由 Char.damage 统一显示
				damage( extra, com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.fireDamageSource() );
			} finally {
				fireExtraApplying = false;
			}
		}
	}

	/** 是否火焰伤害来源：灼烧 DOT / 元素之石火元素 / 火焰法杖（与火鸡的判定口径一致）。 */
	private static boolean isFireDamage( Object src ) {
		return PrismaticArmor.isFireSource( src ) || src instanceof WandOfFireblast;
	}

	@Override
	public String name() {
		return exGirlfriend ? "前女友" : super.name();
	}

	//==================== 2026-10-25 魅力「谈判」 ====================

	/** 谈判成功：转为中立、停止索敌玩家（黑屏演出期间保持）。 */
	public void prepareCharmNeutral() {
		alignment = Alignment.NEUTRAL;
		enemy = null;
		state = PASSIVE;
		pendingWoundTarget = null;
	}

	/** 演出正常结束：静默移除（不算击杀、不掉落、不给经验）。 */
	public void vanishAfterCharm() {
		if (Dungeon.level != null) {
			Dungeon.level.mobs.remove(this);
		}
		Actor.remove(this);
		if (sprite != null) {
			sprite.killAndErase();
		}
	}

	/** 演出被打断：恢复敌对（不消失，可再次长按谈判）。事件前女友在子类覆写为恢复对 NPC 的敌意。 */
	public void restoreAfterCharmInterrupted() {
		alignment = Alignment.ENEMY;
		enemy = null;
		state = HUNTING;
	}

	//新增：魅魔的下一个回合，对被魅惑的目标施加 10 层重伤（持续 1 回合）；若魅惑已被驱散则不施加。
	@Override
	protected boolean act() {
		if (pendingWoundTarget != null) {
			Char target = pendingWoundTarget;
			pendingWoundTarget = null;
			if (target.isAlive() && target.buff(Charm.class) != null) {
				Buff.affect(target, HeavyWound.class).wound(10, 1f);
			}
		}
		return super.act();
	}
	
	@Override
	protected boolean getCloser( int target ) {
		if (!chessActiveBlocked() && fieldOfView[target] && Dungeon.level.distance( pos, target ) > 2 && blinkCooldown <= 0 && !rooted) {
			
			if (blink( target )) {
				spend(-1 / speed());
				return true;
			} else {
				return false;
			}
			
		} else {

			if (!chessActiveBlocked()) blinkCooldown--;
			return super.getCloser( target );
			
		}
	}
	
	private boolean blink( int target ) {
		
		Ballistica route = new Ballistica( pos, target, Ballistica.PROJECTILE);
		int cell = route.collisionPos;

		//can't occupy the same cell as another char, so move back one.
		if (Actor.findChar( cell ) != null && cell != this.pos)
			cell = route.path.get(route.dist-1);

		if (Dungeon.level.avoid[ cell ] || (properties().contains(Property.LARGE) && !Dungeon.level.openSpace[cell])){
			ArrayList<Integer> candidates = new ArrayList<>();
			for (int n : PathFinder.NEIGHBOURS8) {
				cell = route.collisionPos + n;
				if (Dungeon.level.passable[cell]
						&& Actor.findChar( cell ) == null
						&& (!properties().contains(Property.LARGE) || Dungeon.level.openSpace[cell])) {
					candidates.add( cell );
				}
			}
			if (candidates.size() > 0)
				cell = Random.element(candidates);
			else {
				blinkCooldown = chessUnit != null
						? chessRepeatCooldown(chessUnit.star >= 3 ? 4 : chessUnit.star == 2 ? 5 : 6)
						: Random.IntRange(4, 6);
				return false;
			}
		}
		
		ScrollOfTeleportation.appear( this, cell );

		blinkCooldown = chessUnit != null
				? chessCastCooldown(chessUnit.star >= 3 ? 4 : chessUnit.star == 2 ? 5 : 6)
				: Random.IntRange(4, 6);
		return true;
	}
	
	@Override
	public int attackSkill( Char target ) {
		return 40;
	}
	
	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 10);
	}

	@SuppressWarnings({"unchecked"})
	@Override
	public Item createLoot() {
		//家园白名单：先按允许池抽；尽量避开鉴定/升级，但若允许池只剩它们也不死循环
		Class<?extends Scroll> loot = null;
		for (int i = 0; i < 8; i++){
			loot = (Class<? extends Scroll>) Generator.randomClassFiltered( Generator.Category.SCROLL );
			if (loot != ScrollOfIdentify.class && loot != ScrollOfUpgrade.class){
				break;
			}
		}
		if (loot == null){
			loot = (Class<? extends Scroll>) Generator.randomClassFiltered( Generator.Category.SCROLL );
		}
		Scroll drop = Reflection.newInstance(loot);
		// Filtered loot bypasses Generator.random: initialize the replacement only.
		return drop instanceof com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.HomeScrollVariant
				? drop.random() : drop;
	}

	{
		immunities.add( Charm.class );
	}

	private static final String BLINK_CD = "blink_cd";
	private static final String EX_GIRLFRIEND = "ex_girlfriend";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(BLINK_CD, blinkCooldown);
		bundle.put(EX_GIRLFRIEND, exGirlfriend);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		blinkCooldown = bundle.getInt(BLINK_CD);
		exGirlfriend = bundle.getBoolean(EX_GIRLFRIEND);
	}
}
