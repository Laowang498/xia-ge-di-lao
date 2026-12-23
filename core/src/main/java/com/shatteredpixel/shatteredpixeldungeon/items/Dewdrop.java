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

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DyingCounterShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.VialOfBlood;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

public class Dewdrop extends Item {
	
	{
		image = ItemSpriteSheet.DEWDROP;
		
		stackable = true;
		dropsDownHeap = true;
	}
	
	@Override
	public boolean doPickUp(Hero hero, int pos) {
		
		Waterskin flask = hero.belongings.getItem( Waterskin.class );
		Catalog.setSeen(getClass());
		Statistics.itemTypesDiscovered.add(getClass());
		
		if (flask != null && !flask.isFull()){

			flask.collectDew( this );
			GameScene.pickUp( this, pos );

		} else {

			int terr = Dungeon.level.map[pos];
			if (!consumeDew(1, hero, terr == Terrain.ENTRANCE || terr == Terrain.ENTRANCE_SP
					|| terr == Terrain.EXIT || terr == Terrain.UNLOCKED_EXIT)){
				return false;
			} else {
				Catalog.countUse(getClass());
			}
			
		}
		
		Sample.INSTANCE.play( Assets.Sounds.DEWDROP );
		hero.spendAndNext( pickupDelay() );
		
		return true;
	}

	public static boolean consumeDew(int quantity, Hero hero, boolean force){
		//20 drops for a full heal
		int effect = Math.round( hero.HT * 0.05f * quantity );
		//元素精灵·珍馐蜜露：露水治疗效果提升 25%/40%
		effect = Math.round( effect * com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.dewHealMultiplier( hero ) );

		int heal = Math.min( hero.HT - hero.HP, effect );

		//超级饰品·蓄血袋：露珠过量治疗优先存入袋中（与护盾天赋冲突时，袋优先）。
		//★BUG 修复（2026-11-04）：原先在判定"本次露珠是否真的被消耗"之前就把过量治疗入袋——
		//  满血时拾取露珠：露珠不消耗（返回 false 留在地上）却已经存了血（白嫖）。
		//  现改为：只有装了蓄血袋且确有溢出时，本次露珠视为已消耗（正常入包扣减），
		//  实际入袋结算统一推迟到本方法末尾（见 bagOverflow）。
		int dewOverflow = Math.max( 0, effect - heal );
		boolean bagOverflow = false;
		if (dewOverflow > 0
				&& com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.enabled()
				&& com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.installed(
						com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperBloodBag.class)){
			effect = heal;
			bagOverflow = true;
		}

		int shield = 0;
		if (hero.hasTalent(Talent.SHIELDING_DEW)){

			//When vial is present, this allocates exactly as much of the effect as is needed
			// to get to 100% HP, and the rest is then given as shielding (without the vial boost)
			if (quantity > 1 && heal < effect && VialOfBlood.delayBurstHealing()){
				heal = Math.round(heal/VialOfBlood.totalHealMultiplier());
			}

			shield = effect - heal;

			int maxShield = Math.round(hero.HT *0.2f*hero.pointsInTalent(Talent.SHIELDING_DEW));
			int curShield = 0;
			if (hero.buff(Barrier.class) != null) curShield = hero.buff(Barrier.class).shielding();
			shield = Math.min(shield, maxShield-curShield);
		}

		if (heal > 0 || shield > 0) {

			//传奇天赋：濒死反击护盾存在期间无法获得治疗（护盾叠加不受影响）
			if (heal > 0 && !DyingCounterShield.healingBlocked(hero) && quantity > 1 && VialOfBlood.delayBurstHealing()){
				Healing healing = Buff.affect(hero, Healing.class);
				healing.setHeal(heal, 0, VialOfBlood.maxHealPerTurn(), true);
			} else {
				if (heal > 0 && !DyingCounterShield.healingBlocked(hero)){
					//词条挑战：治疗护盾增幅（绕过统一治疗入口的直接回血，需乘增幅后重新封顶）
					heal = Math.max(1, Math.round(heal * com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.healShieldMultiplier()));
					heal = Math.min(heal, hero.HT - hero.HP);
					hero.HP += heal;
					hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString(heal), FloatingText.HEALING);
				}
			}

			if (shield > 0) {
				Barrier dewBarrier = Buff.affect(hero, Barrier.class);
				int shieldBefore = dewBarrier.shielding();
				dewBarrier.incShield(shield);
				shield = dewBarrier.shielding() - shieldBefore;	//飘字显示实际生效值（含治疗护盾词条增幅）
				hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString(shield), FloatingText.SHIELDING );
			}

		} else if (!force && !bagOverflow) {
			//满血且无蓄血袋兜底：露珠不消耗（保持原版"已满"规则，也不存血）
			GLog.i( Messages.get(Dewdrop.class, "already_full") );
			return false;
		}

		//实际入袋结算（含 force 与满血+蓄血袋场景）：统一在此处触发，保证与露珠真实消耗同步
		if (dewOverflow > 0){
			com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketHooks.onOverheal( hero, dewOverflow );
		}

		//元素精灵·珍馐蜜露：每滴露水恢复 15/20 点饱食度
		float satiety = com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.dewSatiety( hero );
		if (satiety > 0){
			Buff.affect( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger.class ).satisfy( satiety * quantity );
		}

		//变怪物挑战·超爱吃甜：每食用1露水获得滋养（内部自过滤形态/天赋）
		com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.onDewUsed( hero, quantity );

		//宝可梦模式·饮蜜分享：带该被动的宠物恢复相同生命
		if (heal > 0){
			com.shatteredpixel.shatteredpixeldungeon.PokemonMode.onHeroDewHeal( heal );
		}

		return true;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	//max of one dew in a stack

	@Override
	public Item merge( Item other ){
		if (isSimilar( other )){
			quantity = 1;
			other.quantity = 0;
		}
		return this;
	}

	@Override
	public Item quantity(int value) {
		quantity = Math.min( value, 1);
		return this;
	}

}
