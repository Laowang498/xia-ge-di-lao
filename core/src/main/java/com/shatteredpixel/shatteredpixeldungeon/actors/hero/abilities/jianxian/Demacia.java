/*
 * 虾哥地牢 —— 剑仙护甲主动技【德玛西亚】（耗 70 充能，限盘古重剑专精）。
 *
 * 选择 30 格内一个敌人 → 巨剑从天而降砸落：
 * 造成 20 + 35% 已损生命的物理伤害（BOSS 为 15%）。
 *
 * T4 词条：
 *  - 大反派：目标累计对英雄造成 ≥30 实际掉血时，伤害的 50/70/80/100% 转为真实伤害，
 *            并额外 +5/10/15 基础伤害（跨战斗累计）。
 *  - 裂地斩：落地时对周围 1/1/2/2 格敌人造成本次伤害 25/35/45/55% 的物理伤害。
 *  - 真伤打击：常驻主剑被动（见 JunWangSword.proc），主剑 5/10/15/20% 伤害转真伤。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.jianxian;

import com.shatteredpixel.shatteredpixeldungeon.effects.LegendArmorSound;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.JianXianLegendFx;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.HolySwordFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.utils.Bundle;

import java.util.HashMap;
import java.util.Map;

public class Demacia extends ArmorAbility {

	/** 目标选择范围（格） */
	public static final int RANGE = 30;

	/** 大反派判定所需的累计实际掉血 */
	public static final int VILLAIN_THRESHOLD = 30;

	{
		baseChargeUse = 70f;
	}

	@Override
	public String targetingPrompt() {
		return Messages.get( this, "prompt" );
	}

	@Override
	public int targetedPos( Char user, int dst ) {
		return new Ballistica( user.pos, dst, Ballistica.PROJECTILE ).collisionPos;
	}

	@Override
	protected void activate( Armor armor, Hero hero, Integer target ) {
		if (target == null) return;

		//2026-10-25：取消「必须选某专精才能使用」的限制（装甲主动技对两个专精都开放）
		if (!Dungeon.level.heroFOV[target]
				|| Dungeon.level.distance( hero.pos, target ) > RANGE) {
			GLog.w( Messages.get( this, "out_of_range" ) );
			return;
		}

		Char dst = Actor.findChar( target );
		if (dst == null || !dst.isAlive() || dst.alignment != Char.Alignment.ENEMY) {
			GLog.w( Messages.get( this, "bad_target" ) );
			return;
		}

		armor.charge -= chargeUse( hero );
		Item.updateQuickslot();

		Invisibility.dispel( hero );
		GLog.p( Messages.get( this, "active" ) );

		if (hero.sprite == null || hero.sprite.parent == null) {
			strike( hero, target );
			hero.spendAndNext( 1f );
			return;
		}

		hero.busy();
		hero.sprite.zap( target );
		hero.sprite.parent.add( new FallingSword( hero, target ) );
	}

	/** 落地结算：主目标伤害 + 裂地斩溅射。 */
	static void strike( Hero hero, int cell ) {
		Char dst = Actor.findChar( cell );
		if (dst == null || !dst.isAlive() || dst.alignment != Char.Alignment.ENEMY) return;

		int dmg = baseDamage( dst );

		int villain = hero.pointsInTalent( Talent.JX_DM_VILLAIN );
		float truePct = 0f;
		if (villain > 0 && dealtToHero( hero, dst ) >= VILLAIN_THRESHOLD) {
			int[] bonus = {5, 10, 15, 15};
			float[] conv = {0.5f, 0.7f, 0.8f, 1f};
			int i = Math.min( villain, 4 ) - 1;
			dmg += bonus[i];
			truePct = conv[i];
		}

		int truePart = Math.round( dmg * truePct );
		int phys = Math.max( 0, dmg - truePart );
		if (phys > 0) dst.damageFromPhysicalAttack( phys, hero );
		if (truePart > 0 && dst.isAlive()) {
			ElementalStoneFuncs.dealTrueDamage( dst, truePart, hero );
		}

		int crack = hero.pointsInTalent( Talent.JX_DM_CRACK );
		if (crack > 0) {
			int[] range = {1, 1, 2, 2};
			float[] pct = {0.25f, 0.35f, 0.45f, 0.55f};
			int i = Math.min( crack, 4 ) - 1;
			int splash = Math.max( 1, Math.round( dmg * pct[i] ) );
			for (Char c : ElementalStoneFuncs.enemiesAround( cell, range[i] )) {
				if (c == dst) continue;
				c.damageFromPhysicalAttack( splash, hero );
			}
		}
	}

	/** 20 + 35% 已损生命（BOSS 15%） */
	static int baseDamage( Char dst ) {
		float missing = Math.max( 0, dst.HT - dst.HP );
		float pct = dst.properties().contains( Char.Property.BOSS ) ? 0.15f : 0.35f;
		return Math.max( 1, 20 + Math.round( missing * pct ) );
	}

	/** 目标累计对英雄造成的实际掉血（大反派判定） */
	static int dealtToHero( Hero hero, Char attacker ) {
		VillainTracker t = hero.buff( VillainTracker.class );
		if (t == null || attacker == null) return 0;
		Integer v = t.lost.get( attacker.id() );
		return v == null ? 0 : v;
	}

	@Override
	public int icon() {
		return HeroIcon.JX_DEMACIA;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{ Talent.JX_DM_VILLAIN, Talent.JX_DM_CRACK,
				Talent.JX_DM_TRUEDMG, Talent.HEROIC_ENERGY };
	}

	/**
	 * 大反派：各敌人对英雄造成的累计实际掉血。
	 * 2026-10-26 用户口径：只是当前这场战斗的临时记录——脱战即清除，且不随存档保存。
	 */
	public static class VillainTracker extends Buff {

		public final HashMap<Integer, Integer> lost = new HashMap<>();

		@Override
		public boolean act() {
			//脱战（视野内没有存活敌人）立即清除，不做跨战斗累计
			if (!(target instanceof Hero)
					|| !com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
							.enemyInSight( (Hero) target )) {
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}
	}

	//==================== 巨剑下落演出 ====================

	/** 巨剑从目标上方砸落（约 0.45 秒加速下落），落地震屏、溅射后结算。 */
	public static class FallingSword extends Group {

		/** 巨型光剑倍率（32px 素材 ×3.5 ≈ 112px，占满一格还往外冒） */
		private static final float GIANT_SCALE = 3.5f;
		/** 落地后再让爆闪/粒子飘完，然后销毁本组 */
		private static final float LINGER = HolySwordFx.TOTAL_TIME - HolySwordFx.LAND_TIME;

		private final Hero hero;
		private final int cell;

		private float elapsed = 0f;
		private boolean landed = false;

		public FallingSword( Hero hero, int cell ) {
			super();
			this.hero = hero;
			this.cell = cell;

			//圣剑打击的「炽天使之剑」图集：6 帧自天而落 → 十字爆闪 → 粒子飘散，
			//按剑尖对齐地块中心放大 3.5 倍，就是德玛西亚的巨型光剑。
			HolySwordFx.spawnAt( cell, GIANT_SCALE, this );
			JianXianLegendFx.seal( hero, cell );
			LegendArmorSound.play(hero, "j3_decree");
		}

		@Override
		public void update() {
			super.update();

			//落地后的余韵：等图集放完再销毁
			if (landed) {
				elapsed += Game.elapsed;
				if (elapsed >= LINGER) kill();
				return;
			}

			if (hero == null || !hero.isAlive()) {
				kill();
				return;
			}
			if (hero.sprite == null || hero.sprite.parent == null) {
				landed = true;
				strike( hero, cell );
				hero.spendAndNext( 1f );
				kill();
				return;
			}

			elapsed += Game.elapsed;
			//与图集第 6 帧（剑尖落地、十字爆闪）对齐结算
			if (elapsed >= HolySwordFx.LAND_TIME) {
				LegendArmorSound.play(hero, "j3_land");
				landed = true;
				elapsed = 0f;
				Camera.main.shake( 6f, 0.3f );
				CellEmitter.get( cell ).burst( Speck.factory( Speck.LIGHT ), 12 );
				strike( hero, cell );
				hero.spendAndNext( 1f );
			}
		}

		/**
		 * 兜底：被外力销毁（换层/读档时整场景 kill）也要把英雄的回合放掉，
		 * 否则英雄停在 busy()、Actor.current 一直指着它，actor 线程再也不醒（左下角转圈）。
		 */
		@Override
		public void kill() {
			if (!landed && hero != null && hero.isAlive() && !hero.ready) {
				landed = true;
				hero.spendAndNext( 1f );
			}
			super.kill();
		}
	}
}
