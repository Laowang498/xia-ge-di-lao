/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 海神三叉戟：5 阶近战武器（可投掷，被视为矛类；不完整的海神三叉戟在电场中完成仪式后升阶）。
 *   - 基础伤害 6~34（每级 +1 最小 / +5 最大）
 *   - 力量需求 17（首次升级 -1，之后每 2 次升级 -1，下限 10）
 *   - 远程投掷较为精准（投掷 ACC 1.2），近战则反之（ACC 0.8）
 *   - 这件武器不会损坏，投掷后返回自身（不落地）
 *   - 生成时自带电击附魔（Shocking，可被常规方式替换）
 *   - [雷暴]：投掷命中敌人后，下回合对落点 3×3 范围降下闪电，造成 6~13 点电流伤害；
 *     处于水中的敌人额外麻痹 1 回合；电流随水传导，对连通水格上的其他敌人造成同等伤害。
 *     冷却 6 回合（两次雷暴之间）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Shocking;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class PoseidonTrident extends NoAbilityWeapon {

	{
		image = ItemSpriteSheet.POSEIDON_TRIDENT;
		hitSound = Assets.Sounds.HIT_STAB;
		hitSoundPitch = 1f;

		tier = 5;

		ACC = 0.8f; //投掷较精准，近战则反之（-20%）
	}

	//数值常量（供 WndUpgrade / 校验复用）
	public static final int BASE_MIN = 6;
	public static final int BASE_MAX = 34;
	public static final int MAX_PER_LEVEL = 5;

	//雷暴常量
	public static final int STORM_MIN = 6;
	public static final int STORM_MAX = 13;
	public static final int STORM_COOLDOWN = 6;

	//雷暴冷却（挂在英雄身上的 Buff 计数，随存档持久化；复活/进宝库不丢失）
	public static final int STORM_COOLDOWN_TURNS = STORM_COOLDOWN;

	@Override
	public int min( int lvl ) {
		return BASE_MIN + Math.max(0, lvl);
	}

	@Override
	public int max( int lvl ) {
		return BASE_MAX + MAX_PER_LEVEL * Math.max(0, lvl);
	}

	//17，首次升级 -1，之后每 2 次升级 -1（下限 10）
	@Override
	public int STRReq( int lvl ) {
		int req = 17 - (lvl >= 1 ? 1 : 0) - Math.max(0, (lvl - 1) / 2);
		if (masteryPotionBonus) {
			req -= 2;
		}
		return Math.max(10, req);
	}

	//生成时自带电击附魔（可被常规方式替换）
	@Override
	public Item random() {
		super.random();
		if (enchantment == null) {
			enchant( new Shocking() );
		}
		return this;
	}

	@Override
	public String statsInfo() {
		String info = super.statsInfo();
		info += "\n" + Messages.get( this, "storm_desc", STORM_MIN, STORM_MAX, STORM_COOLDOWN );
		return info;
	}

	//默认动作固定为投掷（可进快捷栏；同 IronTrident）
	@Override
	public String defaultAction() {
		return AC_THROW;
	}

	//盘龙决口径：近战+投掷混合武器，不属于纯近战
	@Override
	public boolean isPureMelee(){
		return false;
	}

	//装备在主手时也能直接投掷：先把手上的本体收回背包（同 IronTrident）
	@Override
	public void doThrow( Hero hero ) {
		if ( isEquipped( hero ) ) {
			if ( cursed && hero.buff( MagicImmune.class ) == null ) {
				GLog.w( Messages.get( EquipableItem.class, "unequip_cursed" ) );
				return;
			}
			boolean second = hero.belongings.secondWep == this;
			if ( second ) {
				hero.belongings.secondWep = null;
			} else {
				hero.belongings.weapon = null;
			}
			if ( !collect( hero.belongings.backpack ) ) {
				if ( second ) {
					hero.belongings.secondWep = this;
				} else {
					hero.belongings.weapon = this;
				}
				GLog.w( Messages.get( this, "throw_full" ) );
				return;
			}
			updateQuickslot();
		}
		super.doThrow( hero );
	}

	//===== 投掷：命中走投掷管线 + [雷暴]；随后返回自身（不落地） =====

	@Override
	protected void onThrow( int cell ) {
		if (curUser instanceof Hero) {
			Hero hero = (Hero) curUser;

			boolean hitEnemy = false;
			Char enemy = Actor.findChar( cell );
			if (enemy != null && enemy != hero && enemy.alignment != hero.alignment) {
				//命中敌人：用投掷副本走 Hero.shoot（命中判定/伤害/附魔/投掷类天赋）
				hero.shoot( enemy, new Thrown( this ) );
				hitEnemy = true;
			}

			//[雷暴]：投掷命中后（冷却完毕时）下回合对落点 3×3 降下闪电
			if (hitEnemy && hero.buff( StormCooldown.class ) == null) {
				Buff.affect( hero, StormCooldown.class ).reset();

				StormPending storm = Buff.affect( hero, StormPending.class );
				if (storm != null && storm.target != null) {
					storm.cell = cell;
					storm.weapon = this;
					storm.turns = 1;
					GLog.p( Messages.get( this, "storm_scheduled" ) );
				}
			}

			//投掷后返回自身（不损坏、不落地）
			TridentFuncs.returnToOwner( hero, this );
			return;
		}
		super.onThrow( cell );
	}

	/**
	 * [雷暴]结算：对 center 的 3×3 范围降下闪电。
	 * · 范围内每个敌对目标 6~13 电流伤害；处于水中的敌人额外麻痹 1 回合；
	 * · 电流随水传导：从落点 3×3 的水格起洪泛连通水格，水格上的其他敌人受同等伤害；
	 * · 特效：每格一道天降闪电电弧 + 火花，全程播放闪电音效。
	 */
	public void strike( int center ) {
		if (Dungeon.level == null || !Dungeon.level.insideMap( center )) return;

		Sample.INSTANCE.play( Assets.Sounds.LIGHTNING );

		ArrayList<Char> hit = new ArrayList<>();
		int w = Dungeon.level.width();

		//3×3 直击
		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				int c = center + dx + dy * w;
				if (!Dungeon.level.insideMap( c )) continue;
				boltFx( c );
				Char ch = Actor.findChar( c );
				if (ch != null && ch.alignment == Char.Alignment.ENEMY && ch.isAlive() && !hit.contains( ch )) {
					hit.add( ch );
					zap( ch );
				}
			}
		}

		//水传导：从 3×3 内的水格洪泛连通水格（含落点本身为水的情形）
		boolean[] visited = new boolean[Dungeon.level.length()];
		ArrayList<Integer> queue = new ArrayList<>();
		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				int c = center + dx + dy * w;
				if (c < 0 || c >= visited.length) continue;
				if (Dungeon.level.water[c] && !visited[c]) {
					visited[c] = true;
					queue.add( c );
				}
			}
		}
		for (int i = 0; i < queue.size(); i++) {
			int c = queue.get( i );
			int cx = c % w, cy = c / w;
			int[] neighbours = {c - 1, c + 1, c - w, c + w};
			for (int n : neighbours) {
				if (n < 0 || n >= visited.length || visited[n]) continue;
				//只沿同行/同列相邻扩散（c-1/c+1 防止跨行）
				if ((n == c - 1 && cx == 0) || (n == c + 1 && cx == w - 1)) continue;
				if (Dungeon.level.water[n]) {
					visited[n] = true;
					queue.add( n );
				}
			}
			Char ch = Actor.findChar( c );
			if (ch != null && ch.alignment == Char.Alignment.ENEMY && ch.isAlive() && !hit.contains( ch )) {
				hit.add( ch );
				boltFx( c );
				zap( ch );
			}
		}
	}

	/** 对单个目标结算雷暴电流：6~13 电流伤害；水中额外麻痹 1 回合。 */
	private void zap( Char ch ) {
		int dmg = Random.NormalIntRange( STORM_MIN, STORM_MAX );
		ch.damage( dmg, this );
		if (ch.sprite != null && ch.sprite.parent != null) {
			ch.sprite.centerEmitter().burst( SparkParticle.FACTORY, 6 );
			ch.sprite.flash();
		}
		if (Dungeon.level.water[ch.pos]) {
			//处于水中的敌人额外麻痹 1 回合（免疫目标 Buff.affect 返回 target=null 实例，不取用即可）
			Buff.affect( ch, Paralysis.class, 1f );
		}
	}

	/** 天降闪电特效：一格一道从上而下的电弧 + 火花。 */
	private void boltFx( int cell ) {
		CellEmitter.center( cell ).burst( SparkParticle.FACTORY, 5 );
		PointF to = DungeonTilemap.tileCenterToWorld( cell );
		PointF from = new PointF( to.x, to.y - 48f );
		ArrayList<Lightning.Arc> arcs = new ArrayList<>();
		arcs.add( new Lightning.Arc( from, to ) );
		//挂在英雄精灵所在图层（与 SectArtifact/ShadowDupes 的电弧同范式；GameScene.add 非静态不可用）
		if (Dungeon.hero != null && Dungeon.hero.sprite != null && Dungeon.hero.sprite.parent != null) {
			Dungeon.hero.sprite.parent.add( new Lightning( arcs, null ) );
		}
	}

	/**
	 * [雷暴]延迟器：挂在英雄身上，1 回合后对记录的落点降雷（随存档持久化）。
	 */
	public static class StormPending extends Buff {

		public int cell = -1;
		public int turns = 1;
		public PoseidonTrident weapon;

		{
			type = buffType.POSITIVE;
		}

		@Override
		public boolean act() {
			if (--turns > 0) {
				spend( TICK );
				return true;
			}
			if (weapon != null && cell >= 0) {
				weapon.strike( cell );
			}
			detach();
			return true;
		}

		private static final String CELL = "stormCell";
		private static final String TURNS = "stormTurns";
		private static final String WEAPON = "stormWeapon";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( CELL, cell );
			bundle.put( TURNS, turns );
			bundle.put( WEAPON, weapon );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			cell = bundle.getInt( CELL );
			turns = bundle.getInt( TURNS );
			weapon = bundle.contains( WEAPON )
					? (PoseidonTrident) bundle.get( WEAPON ) : null;
		}
	}

	/**
	 * 投掷副本：仅用于触发一次投掷攻击（spawnedForEffect，不落地不参与背包/耐久）。
	 * 等级/附魔/伤害与本体一致；投掷精准（ACC 1.2）。
	 */
	public static class Thrown extends MissileWeapon {

		public PoseidonTrident trident;

		{
			image = ItemSpriteSheet.POSEIDON_TRIDENT;
			spawnedForEffect = true;
			stackable = false;
			levelKnown = true;
			cursedKnown = true;

			ACC = 1.2f; //远程投掷较为精准（+20%）
		}

		public Thrown() {
			this( null );
		}

		public Thrown( PoseidonTrident trident ) {
			this.trident = trident;
			if (trident != null) {
				level( trident.level() );
				enchantment = trident.enchantment;
				masteryPotionBonus = trident.masteryPotionBonus;
			}
		}

		@Override
		public int defaultQuantity() {
			return 1;
		}

		@Override
		public int STRReq( int lvl ) {
			return trident != null ? trident.STRReq( lvl ) : super.STRReq( lvl );
		}

		@Override
		public int damageRoll( Char owner ) {
			return trident != null ? trident.damageRoll( owner ) : super.damageRoll( owner );
		}

		@Override
		public String name() {
			return trident != null ? trident.name() : super.name();
		}

		@Override
		public Item random() {
			return this;
		}
	}

	/**
	 * [雷暴]冷却：挂在英雄身上，按回合递减（随存档持久化；复活/进宝库不丢失，同 DM100EyeCooldown 口径）。
	 */
	public static class StormCooldown extends Buff {

		{
			revivePersists = true;
		}

		private int left = STORM_COOLDOWN;

		/** 触发雷暴后重置冷却（6 回合）。 */
		public void reset() {
			left = STORM_COOLDOWN;
			spend( TICK );
			BuffIndicator.refreshHero();
		}

		public int left() {
			return left;
		}

		@Override
		public boolean act() {
			left--;
			if (left <= 0) {
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		private static final String LEFT = "stormCdLeft";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( LEFT, left );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			left = Math.max( 1, bundle.getInt( LEFT ) );
		}
	}
}
