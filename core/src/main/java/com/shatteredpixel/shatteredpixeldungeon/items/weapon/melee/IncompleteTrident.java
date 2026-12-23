/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 不完整的海神三叉戟：4 阶近战武器（可投掷，被视为矛类）。
 *   - 基础伤害 5~27（每级 +1 最小 / +4 最大）
 *   - 力量需求 15（首次升级 -1，之后每 2 次升级 -1，下限 10）
 *   - 远程投掷较为精准（投掷 ACC 1.2），近战则反之（ACC 0.8）
 *   - 这件武器不会损坏，投掷后返回自身（不落地）
 *   - [封印仪式]：使用升级套件充能后（primed），扔进电场就地升阶为海神三叉戟
 *     （保留等级/附魔/刻印/词条/强化精通等一切状态），三叉戟化虹飞回手中
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

public class IncompleteTrident extends NoAbilityWeapon {

	{
		image = ItemSpriteSheet.INCOMPLETE_TRIDENT;
		hitSound = Assets.Sounds.HIT_STAB;
		hitSoundPitch = 1f;

		tier = 4;

		ACC = 0.8f; //投掷较精准，近战则反之（-20%）
	}

	//数值常量（供 WndUpgrade / 校验复用）
	public static final int BASE_MIN = 5;
	public static final int BASE_MAX = 27;
	public static final int MAX_PER_LEVEL = 4;

	//是否已被升级套件充能（待电场仪式）
	public boolean primed = false;

	@Override
	public int min( int lvl ) {
		return BASE_MIN + Math.max(0, lvl);
	}

	@Override
	public int max( int lvl ) {
		return BASE_MAX + MAX_PER_LEVEL * Math.max(0, lvl);
	}

	//15，首次升级 -1，之后每 2 次升级 -1（下限 10）
	@Override
	public int STRReq( int lvl ) {
		int req = 15 - (lvl >= 1 ? 1 : 0) - Math.max(0, (lvl - 1) / 2);
		if (masteryPotionBonus) {
			req -= 2;
		}
		return Math.max(10, req);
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

	//===== 投掷：命中走投掷管线；随后返回自身（不落地）；充能后扔进电场完成升阶 =====

	@Override
	protected void onThrow( int cell ) {
		if (curUser instanceof Hero) {
			Hero hero = (Hero) curUser;

			boolean electricLanding = ElementalStoneFuncs.electricAt(cell);
			Char enemy = Actor.findChar( cell );
			if (enemy != null && enemy != hero && enemy.alignment != hero.alignment) {
				//命中敌人：用投掷副本走 Hero.shoot（命中判定/伤害/附魔/投掷类天赋）
				hero.shoot( enemy, new Thrown( this ) );
			}

			//[封印仪式]：充能后扔进电场 → 就地升阶为海神三叉戟（飞回手中）
			if (primed && electricLanding) {
				PoseidonTrident trident = new PoseidonTrident();
				transferState( this, trident );

				Sample.INSTANCE.play( Assets.Sounds.LIGHTNING );
				com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter.center( cell ).burst( SparkParticle.FACTORY, 14 );
				GLog.p( Messages.get( this, "transform_log" ) );

				TridentFuncs.returnToOwner( hero, trident );
				return;
			}

			//投掷后返回自身（不损坏、不落地）
			TridentFuncs.returnToOwner( hero, this );
			return;
		}
		super.onThrow( cell );
	}

	/** 升阶状态迁移：等级/鉴定/诅咒/附魔/强化精通/打磨/词条 全部保留。 */
	public static void transferState( IncompleteTrident src, PoseidonTrident dst ) {
		Bundle state = new Bundle();
		src.storeInBundle(state);
		dst.restoreFromBundle(state);
		// Item.restoreFromBundle loads the old form's image; the new form owns its sprite.
		dst.image = ItemSpriteSheet.POSEIDON_TRIDENT;
	}

	/**
	 * 投掷副本：仅用于触发一次投掷攻击（spawnedForEffect，不落地不参与背包/耐久）。
	 * 等级/附魔/伤害与本体一致；投掷精准（ACC 1.2）。
	 */
	public static class Thrown extends MissileWeapon {

		public IncompleteTrident trident;

		{
			image = ItemSpriteSheet.INCOMPLETE_TRIDENT;
			spawnedForEffect = true;
			stackable = false;
			levelKnown = true;
			cursedKnown = true;

			ACC = 1.2f; //远程投掷较为精准（+20%）
		}

		public Thrown() {
			this( null );
		}

		public Thrown( IncompleteTrident trident ) {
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

	@Override
	public String statsInfo() {
		String info = super.statsInfo();
		if (primed) {
			info += "\n\n" + Messages.get( this, "primed_desc" );
		}
		return info;
	}

	//===== 序列化 =====

	private static final String PRIMED = "primed";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( PRIMED, primed );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		primed = bundle.getBoolean( PRIMED );
	}
}
