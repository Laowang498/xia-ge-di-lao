/*
 * 宝可梦模式·野怪特性每回合结算
 *
 * 只挂在野怪身上（TamedMob 有自己的特性逻辑，不使用本 Buff）。
 * 负责：蓄水护盾、蓄能/闪火剩余回合、孢子冷却、恐吓触发。
 * 不显示 Buff 图标，仅作为野怪特性的计时器/状态容器。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.watabou.utils.Bundle;

public class WildTraitBuff extends Buff {

	{
		type = buffType.POSITIVE;
		announced = false;
	}

	public int waterShield = 0;
	public int chargedTurns = 0;
	public int fireEmpowerTurns = 0;
	public int sporeCd = 0;
	public int staticCd = 0;
	private boolean intimidateDone = false;
	private int adaptableOutOfCombatTurns = 0;

	@Override
	public boolean act(){
		if (!(target instanceof Mob) || !target.isAlive()){
			detach();
			return true;
		}
		Mob mob = (Mob)target;
		mob.ensurePokeProfile();
		Char target = mob.enemyTarget();
		if (target == null || !target.isAlive()){
			mob.pokeFocusStacks = 0;
			if (mob.hasPokeTrait( PetTrait.ADAPTABLE )){
				adaptableOutOfCombatTurns++;
				if (adaptableOutOfCombatTurns >= 3
						&& (adaptableOutOfCombatTurns - 3) % 2 == 0
						&& mob.HP > 0 && mob.HP < mob.HT){
					mob.HP = Math.min( mob.HT, mob.HP + 1 );
				}
			}
		} else {
			adaptableOutOfCombatTurns = 0;
		}

		//楼层切换/退场期间坐标可能暂时非法，跳过本回合的空间判定
		if (Dungeon.level == null || mob.pos < 0 || mob.pos >= Dungeon.level.length()){
			spend( TICK );
			return true;
		}

		//野怪蓝量：与宠物同规则（初始 10/上限 20，每 5 回合 +1；法师 4 回合）
		mob.pokeManaTick++;
		int manaInterval = PokemonCombat.manaRegenInterval(
				mob, mob.hasPokeTrait( PetTrait.MAGE ) ? 4 : 5 );
		if (mob.pokeManaTick >= manaInterval){
			mob.pokeManaTick = 0;
			if (mob.pokeMana < mob.pokeManaMax) mob.pokeMana++;
		}
		if (mob.pokeSkillCd1 > 0) mob.pokeSkillCd1--;
		if (mob.pokeSkillCd2 > 0) mob.pokeSkillCd2--;
		if (mob.pokeSkillCd3 > 0) mob.pokeSkillCd3--;
		if (mob.pokePermafrostCd > 0) mob.pokePermafrostCd--;

		//永冻深冰：低血自我冰冻（野怪版）
		if (mob.pokePassive == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.PASSIVE_PERMAFROST
				&& mob.HT > 0 && mob.HP < mob.HT * 0.5f
				&& mob.pokePermafrostCd <= 0
				&& mob.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PermafrostBuff.class ) == null){
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PermafrostBuff
					.apply( mob, Math.max( 1, mob.pokeLevel ) );
		}

		//冷却好就释放：槽 1 → 2 → 3；睡眠/麻痹时不施法
		if (mob.paralysed <= 0 && mob.state != mob.SLEEPING
				&& mob.pokeReadySkill == PokemonMode.SKILL_NONE && !mob.pokePierceReady){
			for (int slot = 0; slot < 3; slot++){
				if (mob.tryCastPokeSkill( slot )) break;
			}
		}

		//3 级被动·护盾转移：把护盾转给 4 格内没有护盾的友军
		if (mob.pokeShieldTransferCd > 0) mob.pokeShieldTransferCd--;
		if (mob.pokePassive == PokemonMode.PASSIVE_SHIELD_TRANSFER
				&& mob.pokeLevel >= 3
				&& mob.pokeShieldTransferCd <= 0
				&& PetSkillEffects.autoTransferShield( mob, 4 )){
			mob.pokeShieldTransferCd = 10;
		}

		if (chargedTurns > 0) chargedTurns--;
		if (fireEmpowerTurns > 0) fireEmpowerTurns--;
		if (sporeCd > 0) sporeCd--;
		if (staticCd > 0) staticCd--;

		//蓄水：水面累计护盾，离水衰减
		if (mob.hasPokeTrait( PetTrait.WATER_GUARD ) && Dungeon.level != null){
			if (Dungeon.level.water[mob.pos]){
				waterShield = Math.min( waterShieldMax( mob ), waterShield + 1 );
			} else {
				waterShield = Math.max( 0, waterShield - 2 );
			}
		}

		//恐吓：进入战斗时削弱 3 格内的英雄/宠物 2 回合
		if (mob.hasPokeTrait( PetTrait.INTIMIDATE )){
			if (mob.enemyTarget() == null || !mob.enemyTarget().isAlive()){
				intimidateDone = false;
			} else if (!intimidateDone){
				intimidateDone = true;
				intimidate( mob );
			}
		}

		spend( TICK );
		return true;
	}

	private static int waterShieldMax( Mob mob ){
		return 8 + Math.round( mob.HT * 0.15f );
	}

	private void intimidate( Mob mob ){
		if (Dungeon.level == null) return;
		if (Dungeon.hero != null && Dungeon.hero.isAlive()
				&& Dungeon.level.distance( mob.pos, Dungeon.hero.pos ) <= 3){
			Buff.affect( Dungeon.hero, Weakness.class, 2f );
		}
		for (Mob other : Dungeon.level.mobs){
			if (other == mob || !other.isAlive()) continue;
			if (other.alignment == Char.Alignment.ALLY
					&& Dungeon.level.distance( mob.pos, other.pos ) <= 3){
				Buff.affect( other, Weakness.class, 2f );
			}
		}
	}

	private static final String WATER_SHIELD = "wild_water_shield";
	private static final String CHARGED = "wild_charged";
	private static final String FIRE = "wild_fire";
	private static final String SPORE_CD = "wild_spore_cd";
	private static final String STATIC_CD = "wild_static_cd";
	private static final String INTIMIDATE = "wild_intimidate";
	private static final String ADAPTABLE_TURNS = "wild_adaptable_turns";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( WATER_SHIELD, waterShield );
		bundle.put( CHARGED, chargedTurns );
		bundle.put( FIRE, fireEmpowerTurns );
		bundle.put( SPORE_CD, sporeCd );
		bundle.put( STATIC_CD, staticCd );
		bundle.put( INTIMIDATE, intimidateDone );
		bundle.put( ADAPTABLE_TURNS, adaptableOutOfCombatTurns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		waterShield = bundle.getInt( WATER_SHIELD );
		chargedTurns = bundle.getInt( CHARGED );
		fireEmpowerTurns = bundle.getInt( FIRE );
		sporeCd = bundle.getInt( SPORE_CD );
		staticCd = bundle.contains( STATIC_CD ) ? bundle.getInt( STATIC_CD ) : 0;
		intimidateDone = bundle.getBoolean( INTIMIDATE );
		adaptableOutOfCombatTurns = bundle.contains( ADAPTABLE_TURNS )
				? bundle.getInt( ADAPTABLE_TURNS ) : 0;
	}
}
