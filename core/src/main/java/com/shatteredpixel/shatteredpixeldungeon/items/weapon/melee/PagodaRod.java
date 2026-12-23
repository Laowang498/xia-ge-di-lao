/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 宝塔铁棒（3阶近战·2026-11-03）：
 *  - 较为精准：+15%命中率（ACC = 1.15）。
 *  - 数值：0级 6~20 / 14力；前3级每级+3最大伤害，第4级起每级+1最小+3最大；
 *    力量需求首次升级-1、此后每2级-1（下限10）。
 *  - 击退：每个敌人第一次被命中时必击退1格，之后每次命中10%概率击退1格；
 *    无法击退到悬崖；被击退撞墙（墙体/地图边界阻挡）时受到10%最大生命值的真实伤害并麻痹1回合；
 *    无法击退不能击退的单位（rooted / IMMOVABLE）；对BOSS无效。
 *    （走 WandOfBlastWave.throwChar 修复后的"先逻辑落位后演出"链路，滑行期间锁回合）
 *  - 武术家武技：防御架势（同铁头棍，3+强化等级回合闪避3倍）。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;

public class PagodaRod extends MeleeWeapon {

	{
		image = ItemSpriteSheet.PAGODA_ROD;
		hitSound = Assets.Sounds.HIT_CRUSH;
		hitSoundPitch = 1f;

		tier = 3;
		ACC = 1.15f;    //较为精准：+15%命中率
	}

	public static final int BASE_MIN = 6;
	public static final int BASE_MAX = 20;
	public static final float KNOCK_CHANCE = 0.10f;     //首次命中后每次击退概率
	public static final float WALL_CRASH_PCT = 0.10f;   //撞墙真伤 = 目标最大生命值 × 10%

	@Override
	public int min( int lvl ) {
		return BASE_MIN + Math.max(0, lvl - 3);         //前3级最小伤害不变，第4级起每级+1
	}

	@Override
	public int max( int lvl ) {
		return BASE_MAX + 3 * Math.max(0, lvl);         //每级+3最大伤害
	}

	@Override
	public int STRReq( int lvl ) {
		int req = 14;
		if (lvl >= 1) req -= 1 + lvl / 2;               //首次升级-1，此后每2级-1
		if (masteryPotionBonus) req -= 2;
		return Math.max(10, req);
	}

	@Override
	public int proc( Char attacker, Char defender, int damage ) {
		damage = super.proc( attacker, defender, damage );
		if (attacker == null || defender == null || !defender.isAlive()) return damage;
		if (attacker != Dungeon.hero) return damage;                    //仅英雄本人攻击触发
		if (defender.alignment == attacker.alignment) return damage;    //敌对目标
		if (defender.properties().contains( Char.Property.BOSS )) return damage;    //对BOSS无效

		boolean first = defender.buff( FirstHitMark.class ) == null;
		if (first) Buff.affect( defender, FirstHitMark.class );
		if (first || Random.Float() < KNOCK_CHANCE) {
			knockbackOnce( attacker, defender );
		}
		return damage;
	}

	/** 击退1格；撞墙（墙体/地图边界）→ 10%最大HP真伤+麻痹1回合；悬崖/被单位挡住 → 不位移不触发。 */
	private void knockbackOnce( Char attacker, Char victim ) {
		if (!victim.isAlive()) return;
		if (victim.rooted
				|| victim.properties().contains( Char.Property.IMMOVABLE )) return; //无法击退的单位

		Ballistica dir = new Ballistica( attacker.pos, victim.pos, Ballistica.MAGIC_BOLT );
		if (dir.path.size() <= dir.dist + 1) return;
		int next = dir.path.get( dir.dist + 1 );

		if (next == victim.pos) return;
		if (!Dungeon.level.insideMap( next )) {         //地图边界：撞墙
			wallCrash( victim, attacker );
			return;
		}
		if (Dungeon.level.pit[next]) {                  //悬崖：无法击退到悬崖，不位移不触发
			return;
		}
		if (Dungeon.level.solid[next]) {                //墙体：撞墙
			wallCrash( victim, attacker );
			return;
		}
		if (Actor.findChar( next ) != null) {           //被其他单位挡住：不位移不触发
			return;
		}

		WandOfBlastWave.throwChar( victim, new Ballistica( victim.pos, next, Ballistica.MAGIC_BOLT ),
				1, false, false, attacker );
	}

	/** 撞墙：10%×目标最大生命值真实伤害（绕过护甲，同鞭打词条口径）+ 麻痹1回合。 */
	private void wallCrash( Char victim, Char attacker ) {
		if (!victim.isAlive()) return;
		int dmg = Math.round( victim.HT * WALL_CRASH_PCT );
		if (dmg > 0) {
			victim.trueDamageFloat = true;
			try {
				victim.damage( dmg, attacker );
			} finally {
				victim.trueDamageFloat = false;
			}
		}
		if (victim.isAlive() && Dungeon.level.heroFOV[victim.pos]) {
			GLog.w( victim.name() + " 被撞在墙上！" );
		}
		if (victim.isAlive()) {
			Buff.prolong( victim, Paralysis.class, 1f );
		}
	}

	/** 首次命中标记：每个敌人第一次被宝塔铁棒命中时挂上（随死亡自动移除）。 */
	public static class FirstHitMark extends Buff {}

	// ==================== 武术家武技：防御架势（同铁头棍） ====================

	@Override
	protected void duelistAbility( Hero hero, Integer target ) {
		beforeAbilityUsed( hero, null );
		//1 turn less as using the ability is instant
		Buff.prolong( hero, DefensiveStance.class, 3 + buffedLvl() );
		hero.sprite.operate( hero.pos );
		hero.next();
		afterAbilityUsed( hero );
	}

	@Override
	public String abilityInfo() {
		if (levelKnown) {
			return Messages.get( this, "ability_desc", 4 + buffedLvl() );
		} else {
			return Messages.get( this, "typical_ability_desc", 4 );
		}
	}

	@Override
	public String upgradeAbilityStat( int level ) {
		return Integer.toString( 4 + level );
	}

	public static class DefensiveStance extends FlavourBuff {

		{
			announced = true;
			type = buffType.POSITIVE;
		}

		@Override
		public int icon() {
			return BuffIndicator.DUEL_EVASIVE;
		}

		@Override
		public float iconFadePercent() {
			return Math.max( 0, (4 - visualcooldown()) / 4 );
		}
	}
}
