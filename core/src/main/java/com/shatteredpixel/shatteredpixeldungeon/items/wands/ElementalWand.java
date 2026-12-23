/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 元素魔杖（元素精灵初始施法道具）：
 * - 常驻背包、不装备，仅通过「释放」选格发射绿光魔法弹；
 * - 伤害 5~8，每级 最低+1 / 最高+3（DamageWand 基类自动提供升级行「魔法伤害」）；
 * - 初始充能 3，每级+1充能上限（至多6）；
 * - 充能速度沿用原版法杖公式（10 + 40 × 充能因数^缺失充能数；基础0.875、魔法皮套内0.85、
 *   受充能BUFF/能量戒指加成）——该公式为注释级机制，不显示在描述中。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.wands;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tendril;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.HashSet;

public class ElementalWand extends DamageWand {

	{
		image = ItemSpriteSheet.ELEMENTAL_WAND;
	}

	/** 初始充能数 */
	private static final int INITIAL_CHARGES = 3;
	/** 充能上限封顶 */
	private static final int MAX_CHARGE_CAP = 6;

	@Override
	public int min(int lvl) {
		return 5 + lvl;
	}

	@Override
	public int max(int lvl) {
		return 8 + 3 * lvl;
	}

	@Override
	public int initialCharges() {
		return INITIAL_CHARGES;
	}

	/** 每级+1充能上限（至多6），覆盖原版 +1/级、上限10 的规则 */
	@Override
	public void updateLevel() {
		maxCharges = Math.min(INITIAL_CHARGES + level(), MAX_CHARGE_CAP) + affixChargeCapBonus();
		curCharges = Math.min(curCharges, maxCharges);
	}

	@Override
	public int maxChargeCap() {
		return MAX_CHARGE_CAP;
	}

	@Override
	public void onZap(Ballistica bolt) {

		Char ch = Actor.findChar( bolt.collisionPos );
		if (ch != null) {

			Hero hero = (curUser != null && curUser == Dungeon.hero) ? Dungeon.hero : null;

			int dmg = damageRoll();
			//元素之石：金/火附着（法杖远程命中）
			if (hero != null) {
				dmg = com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs.onHeroAttackBonus( hero, dmg );
			}
			//元素精灵·元素之杖（T2）：基于元素之石当前元素的额外伤害（金=额外魔法伤害）
			dmg += com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.onElementalWandDamageBonus( hero );

			int hpBefore = ch.HP;
			wandProc(ch, chargesPerCast());
			ch.damage(dmg, this);
			if (hero != null) {
				int hpLost = Math.max( 0, hpBefore - ch.HP );
				com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs.onHeroAttackDealt( hero, ch, hpLost );
				//元素精灵·元素之杖（T2）：五行效果（水/火/木/土）
				com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.onElementalWandHit( hero, ch, hpLost );
				//元素精灵·木灵专精：每3次释放后的首次命中，在敌人身边生成腐莓触手
				com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.onElementalWandWoodHit( hero, ch );
			}
			Sample.INSTANCE.play( Assets.Sounds.HIT_MAGIC, 1, Random.Float(0.87f, 1.15f) );

			//绿光命中闪光
			ch.sprite.burst(0xFF66FF66, buffedLvl() / 2 + 2);

		} else {
			Dungeon.level.pressCell(bolt.collisionPos);
		}
	}

	@Override
	public void onHit(MagesStaff staff, Char attacker, Char defender, int damage) {
		//元素魔杖不进入法师法杖体系，无内嵌近战效果
	}

	/**
	 * 弹道忽略名单：己方腐莓触手（Tendril，召唤物）不触发“撞停”，
	 * 魔法飞弹直接穿过去，只对敌方单位结算命中。
	 */
	@Override
	protected HashSet<Integer> ballisticIgnoreStopIds(){
		if (Dungeon.level == null) return null;
		HashSet<Integer> ids = null;
		for (Mob m : Dungeon.level.mobs) {
			if (m instanceof Tendril && m.isAlive()) {
				if (ids == null) ids = new HashSet<>();
				ids.add( m.id() );
			}
		}
		return ids;
	}

	@Override
	public void fx(Ballistica bolt, Callback callback) {
		//绿光魔法弹
		MagicMissile.boltFromChar( curUser.sprite.parent,
				MagicMissile.CORROSION,
				curUser.sprite,
				bolt.collisionPos,
				callback);
		Sample.INSTANCE.play( Assets.Sounds.ZAP );
	}

	@Override
	public void wandUsed() {
		super.wandUsed();
		//元素精灵·来自森林的伙伴（T2）：充能恰好耗尽时召唤森林伙伴并给护盾
		if (curCharges == 0 && curUser == Dungeon.hero) {
			com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.onWandDepleted( Dungeon.hero );
		}
		//元素精灵·木灵专精：每次"释放"计数（每3次后首次命中生成腐莓触手）
		if (curUser != null && curUser == Dungeon.hero) {
			com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.onElementalWandWoodCharge( Dungeon.hero );
		}
	}
}