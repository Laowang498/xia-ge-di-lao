/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 元素精灵装甲主动技【绽放】：
 * - 选中区域：3×3 所有敌人眩晕 1 回合，随后在 3×3 每个空格召唤腐莓触手（20 回合），
 *   并使其立刻进行 3 回合狂暴（TendrilFrenzy，+50% 攻速）；
 * - 触手吃木灵三天赋加成（生命强化/远程触手/狂暴强化）；
 * - 消耗充能 50（受通用天赋「英雄气概」减免）。
 * T4 天赋：鞭打（眩晕同时造成魔法伤害）/ 范围增幅（范围+1~+4，离中心每格伤害衰减）/
 *          连体（每死亡一个触手，其余存活触手获得临时最大生命与攻击、+3/+4 另加防御）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.elf;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.AbyssElfArmorFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.ElfSuccubusFx;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tendril;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

import java.util.ArrayList;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
public class Bloom extends ArmorAbility {

	{
		baseChargeUse = 50f;
	}

	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	public int targetedPos( Char user, int dst ) {
		return dst;
	}

	@Override
	protected void activate( Armor armor, Hero hero, Integer target ) {

		if (target == null) return;

		if (!Dungeon.level.insideMap( target ) || !Dungeon.level.heroFOV[target] || Dungeon.level.solid[target] ){
			GLog.w( Messages.get( this, "no_target" ) );
			return;
		}

		//眩晕/鞭打范围：3×3 基础（半径1）；「范围增幅」每点 +1（至 +4）
		int range = 1 + hero.pointsInTalent( Talent.EF_BLOOM_RANGE );

		armor.charge -= chargeUse( hero );
		Item.updateQuickslot();

		hero.sprite.zap( target );
		ElfSuccubusFx.bloom(hero, target);
		AbyssElfArmorFx.bloom(hero, target);
		int abyssSprouts = 0;

		int lashPts = hero.pointsInTalent( Talent.EF_BLOOM_LASH );

		ArrayList<Integer> cells = ElementalStoneFuncs.cellsAround( target, range );

		//1) 眩晕 + 鞭打（先结算，被击杀的敌人格子可留给触手召唤）
		for (int c : cells){
			Char ch = Actor.findChar( c );
			if (ch == null || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY) continue;

			//眩晕 1 回合（免疫单位会被拒绝）
			Buff.affect( ch, Vertigo.class, 1f );

			//鞭打：眩晕的同时造成魔法伤害；范围增幅后离中心每格按比例衰减（乘算）
			if (lashPts > 0){
				int dist = Dungeon.level.distance( c, target );
				float mult = 1f;
				if (dist > 0){
					float decay = lashPts >= 4 ? 0.4f : lashPts == 3 ? 0.5f : lashPts == 2 ? 0.6f : 0.7f;
					mult = (float)Math.pow( decay, dist );
				}
				int dmg = Math.round( Random.IntRange( lashMin( lashPts ), lashMax( lashPts ) ) * mult );
				if (dmg > 0){
					ch.damage( dmg, new LashMagic() );
				}
			}
		}

		//2) 召唤区内每个空格召唤 1 只腐莓触手（20回合；吃木灵天赋加成），并使其立刻狂暴 3 回合
		//注：召唤区与眩晕/鞭打同步扩大（半径 = 1 +「范围增幅」点数，即 3×3→5×5→…）
		for (int c : cells){
			if (!Dungeon.level.passable[c]) continue;
			if (Actor.findChar( c ) != null) continue;

			Tendril t = Tendril.spawn( hero, c, 20f );
			if (t == null) break;
			Buff.prolong( t, ElfTalentFuncs.TendrilFrenzy.class, 3f );
			ElfSuccubusFx.sprout(hero, c);
			if (abyssSprouts < AbyssElfArmorFx.BLOOM_SPROUT_BUDGET && AbyssElfArmorFx.sprout(hero, c)) {
				abyssSprouts++;
			}

			if (Dungeon.level.heroFOV[c]){
				CellEmitter.get( c ).burst( LeafParticle.GENERAL, 6 );
			}
		}

		Sample.INSTANCE.play( Assets.Sounds.EVOKE );
		hero.sprite.operate( hero.pos );
		GLog.p( Messages.get( this, "cast" ) );

		hero.spendAndNext( Actor.TICK );
	}

	//鞭打伤害区间：10~15 / 14~17 / 18~26 / 24~32
	private static int lashMin( int pts ){
		switch (pts){
			case 4: return 24;
			case 3: return 18;
			case 2: return 14;
			default: return 10;
		}
	}

	private static int lashMax( int pts ){
		switch (pts){
			case 4: return 32;
			case 3: return 26;
			case 2: return 17;
			default: return 15;
		}
	}

	/** 鞭打的魔法伤害源标记（登记 AntiMagic.RESISTS → 魔法口径：吃魔法增幅/魔抗削弱，可被抗魔减免）。 */
	public static class LashMagic {
	}

	@Override
	public int icon() {
		return HeroIcon.ELF_BLOOM;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.EF_BLOOM_LASH, Talent.EF_BLOOM_RANGE, Talent.EF_BLOOM_BOND, Talent.HEROIC_ENERGY};
	}
}
