/*
 * 宝可梦模式·等级
 *
 * 阶段 = (层数-1)/5 + 1；阶段 n 等级上限 = 5n，最高 100。
 * 成长（线性，避免 100 级复利爆炸）：
 *   每级 HP + 基础 HP×8%；攻击 +1；每 2 级命中/闪避 +1；每 3 级 DR 上限 +1。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.pokemon.PokemonMapRoute;
import com.watabou.utils.Random;

public final class PokemonLevel {

	public static final int MAX_LEVEL = 100;

	private PokemonLevel(){}

	public static int stage( int depth ){
		return Math.max( 1, Math.min( 20, (depth - 1) / 5 + 1 ) );
	}

	public static int capForDepth( int depth ){
		return Math.min( MAX_LEVEL, stage( depth ) * 5 );
	}

	public static int capHere(){
		return capForDepth( Dungeon.depth );
	}

	/** 普通怪：上限下 5 级内随机；精英/稀有更高概率取上限。 */
	public static int rollForMob( Mob mob ){
		int cap = capHere();
		boolean elite = mob != null && mob.buff( ChampionEnemy.class ) != null;
		if (elite){
			return Math.max( 1, cap - Random.Int( 0, 1 ) );
		}
		return Random.Int( Math.max( 1, cap - 4 ), cap );
	}

	/**
	 * 开放地图专用：按「阶段 + 环」重算野怪等级与生命，不影响主线 rollForMob。
	 *
	 * ensurePokeProfile() 默认用 Dungeon.depth 决定等级；开放地图的 Dungeon.depth 只是
	 * 阶段起始层，无法体现四环强度差。本方法在档案生成后按环覆盖等级、HP 与技能表。
	 * 只在宝可梦模式生效；非敌对 / BOSS / 事件怪维持原样（等级 1）。
	 *
	 * @return 最终等级（1~100）
	 */
	public static int rollForOpenMap( Mob mob, int stage, int ring ){
		if (mob == null) return 1;
		if (!PokemonMode.active) return Math.max( 1, mob.pokeLevel );
		if (!mob.pokeProfiled) mob.ensurePokeProfile();
		if (!eligible( mob )){
			mob.pokeLevel = 1;
			return 1;
		}
		// 非敌对 / 场景物没有基础 HP 档案，不参与等级成长
		if (mob.pokeBaseHt <= 0){
			mob.pokeLevel = 1;
			return 1;
		}

		int[] range = PokemonMapRoute.levelRollRange( stage, ring );
		boolean elite = mob.buff( ChampionEnemy.class ) != null;
		int level;
		if (elite){
			// 精英怪取本环区间的高位，保持与 rollForMob 精英口径一致
			level = Random.IntRange( Math.max( range[0], range[1] - 1 ), range[1] );
		} else {
			level = Random.IntRange( range[0], range[1] );
		}
		level = Math.max( 1, Math.min( MAX_LEVEL, level ) );

		int base = mob.pokeBaseHt > 0 ? mob.pokeBaseHt : Math.max( 1, mob.HT );
		mob.pokeLevel = level;
		mob.pokeBaseHt = base;
		mob.HT = hpAtLevel( base, level );
		mob.HP = mob.HT;

		// 大力士：最大生命恒定 +15%（至少 +8），与 ensurePokeProfile 的结算保持一致
		if (mob.hasPokeTrait( PetTrait.STRONG )){
			int bonus = Math.max( 8, Math.round( mob.HT * 0.15f ) );
			int oldHT = mob.HT;
			mob.HT += bonus;
			if (mob.HP >= oldHT) mob.HP = mob.HT;
		}

		// 等级变化后按同一张表重算技能 / 被动（避免提前拿到高等级技能）
		String cls = mob.getClass().getSimpleName();
		int[] skills = PetSkillDef.skillsFor( cls, mob.pokeVariant, level );
		mob.pokeSkill1 = skills[0];
		mob.pokeSkill2 = skills[1];
		mob.pokeSkill3 = skills.length > 2 ? skills[2] : PokemonMode.SKILL_NONE;
		mob.pokePassive = PetSkillDef.passiveFor( cls, mob.pokeVariant, level );
		return level;
	}

	/** 是否参与等级生成：排除 BOSS / 次级 BOSS / 事件专用怪。 */
	public static boolean eligible( Mob mob ){
		if (mob == null) return false;
		if (Char.hasProp( mob, Char.Property.BOSS ) || Char.hasProp( mob, Char.Property.MINIBOSS )) return false;
		String cn = mob.getClass().getSimpleName().toLowerCase();
		if (cn.contains( "mimic" ) || cn.contains( "statue" ) || cn.contains( "wraith" )
				|| cn.contains( "bandit" ) || cn.contains( "ratking" )
				|| cn.contains( "quest" ) || cn.contains( "vault" ) || cn.contains( "boss" )){
			return false;
		}
		return true;
	}

	/** 线性 HP：基础 HP × (1 + 8%×(等级-1))。 */
	public static int hpAtLevel( int baseHp, int level ){
		level = Math.max( 1, Math.min( MAX_LEVEL, level ) );
		return Math.max( 1, Math.round( baseHp * (1f + 0.08f * (level - 1)) ) );
	}

	/** 每级 HP 成长量（线性，固定为基础 HP 的 8%）。 */
	public static int hpPerLevel( int baseHp ){
		return Math.max( 1, Math.round( baseHp * 0.08f ) );
	}

	public static int accEvaBonus( int level ){
		return Math.max( 0, level - 1 ) / 2;
	}

	public static int drBonus( int level ){
		return Math.max( 0, level - 1 ) / 3;
	}

	/**
	 * 升级经验：与玩家一致（Hero.maxExp = 5 + 等级×5）。
	 * 1 级只需 10 点，之后每级 +5。
	 */
	public static int expToNext( int level ){
		return level >= MAX_LEVEL ? 0 : 5 + 5 * level;
	}

	/** 旧宠物存档迁移：从复利 HP 反推线性基础 HP。 */
	public static int baseHpFromCurrent( int hpMax, int level ){
		level = Math.max( 1, Math.min( MAX_LEVEL, level ) );
		float factor = 1f + 0.08f * (level - 1);
		return Math.max( 1, Math.round( hpMax / factor ) );
	}
}
