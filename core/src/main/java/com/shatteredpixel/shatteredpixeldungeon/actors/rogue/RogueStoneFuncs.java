/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 强化石·盗贼方向运行时逻辑（参照 HuntressStoneFuncs 模式）。
 * 方向2【刺客】：装甲主动技「暗影映像」→「暗影斩」；
 * 天赋「影铸造之刃/影塑之甲/完美映像」替换为方向版效果（复用原点数，名称不变）。
 * 未使用强化石（stoneDirection==0）与忍者方向（DIR_A）零影响。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.rogue;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowClone;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.ShadowSlash;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;

import java.util.ArrayList;

public final class RogueStoneFuncs {

	private RogueStoneFuncs(){
		//工具类：禁止实例化
	}

	public static boolean isRogueAssassin( Hero hero ){
		return StoneDirectionFuncs.isRogueAssassin( hero );
	}

	//======================================================================
	// 方向选定（由 SpecialStoneUse.applyDirection 调用）
	//======================================================================

	/** 刺客方向：装甲主动技「暗影映像」→「暗影斩」（已选暗影斩则跳过） */
	public static void onDirectionChosen( Hero hero ){
		if (hero == null || !isRogueAssassin( hero )) return;
		if (hero.armorAbility instanceof ShadowClone){
			hero.armorAbility = new ShadowSlash();
			GLog.p( com.shatteredpixel.shatteredpixeldungeon.messages.Messages
					.get( RogueStoneFuncs.class, "ability_swapped" ) );
		}
	}

	//======================================================================
	// 影铸造之刃（SHADOW_BLADE）·刺客方向版：麻醉 / 附魔
	//======================================================================

	/** 麻醉概率：+1=25% / +2=40% / +3=70% / +4=100% */
	private static float numbChance( Hero hero ){
		int pts = hero.pointsInTalent( Talent.SHADOW_BLADE );
		switch (pts){
			case 1:  return 0.25f;
			case 2:  return 0.40f;
			case 3:  return 0.70f;
			case 4:  return 1.00f;
			default: return 0f;
		}
	}

	/** 附魔概率：+1=25% / +2=35% / +3=50% / +4=70% */
	private static float enchantChance( Hero hero ){
		int pts = hero.pointsInTalent( Talent.SHADOW_BLADE );
		switch (pts){
			case 1:  return 0.25f;
			case 2:  return 0.35f;
			case 3:  return 0.50f;
			case 4:  return 0.70f;
			default: return 0f;
		}
	}

	/**
	 * 暗影映像命中（伤害结算前调用）：
	 *  1) 影塑之甲：按点数给英雄挂/刷新防御增幅（10/15/20/25%，持续 3/3/4/5 回合）；
	 *  2) 影铸造之刃·附魔：按点数概率使用主人武器附魔（proc 可修改伤害，随返回值结算）。
	 * @return 结算伤害（可能被附魔修改）
	 */
	public static int onImageHit( Hero hero, Char enemy, int damage ){
		if (hero == null || enemy == null) return damage;

		//影塑之甲：防御增幅（命中时提供，可刷新）
		int armorPts = hero.pointsInTalent( Talent.CLONED_ARMOR );
		if (armorPts > 0){
			float pct   = 0.05f + 0.05f * armorPts;                        //10/15/20/25%
			float turns = armorPts >= 4 ? 5f : (armorPts >= 3 ? 4f : 3f);  //3/3/4/5
			ShadowSlash.ShadowArmorBoost boost =
					Buff.affect( hero, ShadowSlash.ShadowArmorBoost.class, turns );
			boost.pct = pct;
		}

		//影铸造之刃·附魔：按概率使用主人武器附魔
		if (hero.hasTalent( Talent.SHADOW_BLADE )
				&& Random.Float() < enchantChance( hero )
				&& hero.belongings != null && hero.belongings.weapon() != null){
			return hero.belongings.weapon().proc( hero, enemy, damage );
		}
		return damage;
	}

	/** 暗影映像命中（伤害结算后、目标存活时调用）：影铸造之刃·麻醉 1 回合 */
	public static void applyNumb( Hero hero, Char enemy ){
		if (hero == null || enemy == null || !enemy.isAlive()) return;
		if (!hero.hasTalent( Talent.SHADOW_BLADE )) return;
		if (Random.Float() < numbChance( hero )){
			Buff.affect( enemy, Paralysis.class, 1f );
			if (enemy.sprite != null){
				enemy.sprite.showStatus( com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.NEGATIVE,
						com.shatteredpixel.shatteredpixeldungeon.messages.Messages
								.get( RogueStoneFuncs.class, "numb" ) );
			}
		}
	}

	//======================================================================
	// 暗影斩伤害面板（7~15 基础 + 攻击力增强；desc 动态显示）
	//======================================================================

	/**
	 * 暗影斩斩击伤害区间：
	 * 最低 = 7 + 面板攻击力均值×10%；最高 = 15 + 面板攻击力均值×25%（向下取整）。
	 * 无英雄/无武器时返回基础 7~15。
	 */
	public static int[] slashDamageRange( Hero hero ){
		int atk = 0;
		if (hero != null && hero.belongings != null){
			int[] r = com.shatteredpixel.shatteredpixeldungeon.actors.hero.AttackPower.range(
					(com.shatteredpixel.shatteredpixeldungeon.items.Item) hero.belongings.weapon(), hero,
					com.shatteredpixel.shatteredpixeldungeon.actors.hero.AttackPower.Scope.MELEE );
			if (r != null){
				atk = ( r[0] + r[1] + 1 ) / 2;   //面板攻击力取均值
			}
		}
		return new int[]{
				7 + (int)(atk * 0.10f),
				15 + (int)(atk * 0.25f)
		};
	}

	//======================================================================
	// 影塑之甲·防御增幅（Hero.drRoll 挂钩）
	//======================================================================

	/** 护甲 DR 面板 ×N% 加入减伤（未挂增幅 buff 时为 0） */
	public static int shadowArmorDrBonus( Hero hero ){
		if (hero == null) return 0;
		ShadowSlash.ShadowArmorBoost boost = hero.buff( ShadowSlash.ShadowArmorBoost.class );
		return boost != null ? boost.bonusDr( hero ) : 0;
	}

	//======================================================================
	// 完美克隆（PERFECT_COPY）·刺客方向版：暗影斩结束时按命中斩击数生成镜像
	//======================================================================

	/**
	 * 暗影斩效果结束时调用：完美克隆每点数对应一组镜像属性——
	 *  +1：20% 生命 / 40% 攻击 / 5 回合；+2：30% / 50% / 8 回合；
	 *  +3：40% / 50% / 12 回合；+4：60% / 60% / 15 回合，且每个镜像额外获得
	 *  斩击伤害值（基础 7~15）的生命。镜像为 DirectableAlly 战斗型召唤物
	 *  ⇒ 自动受「召唤物增幅」词条与召唤物戒指（生命光环由 GameScene.add 挂载）。
	 */
	public static void spawnMirrors( Hero hero, int hitCount, int slashBaseDmg ){
		if (hero == null || !hero.isAlive()) return;
		int pts = hero.pointsInTalent( Talent.PERFECT_COPY );
		if (pts <= 0 || hitCount <= 0) return;

		float hpPct  = pts == 1 ? 0.20f : pts == 2 ? 0.30f : pts == 3 ? 0.40f : 0.60f;
		float atkPct = pts == 1 ? 0.40f : pts == 2 ? 0.50f : pts == 3 ? 0.50f : 0.60f;
		int turns    = pts == 1 ? 5 : pts == 2 ? 8 : pts == 3 ? 12 : 15;

		int spawned = 0;
		for (int i = 0; i < Math.min( hitCount, 4 ); i++){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShadowMirror mirror =
					new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShadowMirror();
			//+4：每个镜像额外获得斩击伤害值的基础生命
			int bonusHp = pts >= 4 ? Math.max( 7, Math.min( 15, slashBaseDmg ) ) : 0;
			mirror.setupStats( hero, hpPct, atkPct, turns, bonusHp );
			int cell = findSpawnCell( hero, spawned );
			if (cell == -1) break;
			mirror.pos = cell;
			com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add( mirror );
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShadowMirror.appear( mirror, cell );
			spawned++;
		}
		if (spawned > 0){
			GLog.p( com.shatteredpixel.shatteredpixeldungeon.messages.Messages
					.get( RogueStoneFuncs.class, "mirror_spawn", spawned ) );
		}
	}

	/** 英雄 8 邻格中第 noff 个可用空格（不可用时向周围扩一格），无空格返回 -1 */
	private static int findSpawnCell( Hero hero, int noff ){
		com.shatteredpixel.shatteredpixeldungeon.levels.Level level =
				com.shatteredpixel.shatteredpixeldungeon.Dungeon.level;
		ArrayList<Integer> free = new ArrayList<>();
		for (int n : com.watabou.utils.PathFinder.NEIGHBOURS8){
			int c = hero.pos + n;
			if (c < 0 || c >= level.length()) continue;
			if (!level.passable[c]) continue;
			if (com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar( c ) != null) continue;
			free.add( c );
		}
		if (free.isEmpty()) return -1;
		return free.get( noff % free.size() );
	}
}
