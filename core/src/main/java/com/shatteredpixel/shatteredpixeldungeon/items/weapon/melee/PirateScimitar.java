/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 海盗弯刀：2 阶近战武器。
 * 基础伤害 4~12、力量需求 12；每级 +1 最小 / +3 最大，首次升级 -1 力量需求。
 *
 * 特性：[锋利] 自带 1 点穿甲（忽视目标护甲），每 3 级 +1，至多 4 点；
 *   穿甲在 Char.attack 的护甲结算处生效，并计入人物属性面板"穿甲"。
 *
 * 升级套件金化 → 金海盗弯刀：伤害 +3~4（直接加到面板、不额外显示）；
 *   追加：击杀敌人时有 15% 概率掉落 20~100 金币（仅金化形态，且必须由该武器造成击杀）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class PirateScimitar extends MeleeWeapon {

	{
		image = ItemSpriteSheet.PIRATE_SCIMITAR;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 0.9f;

		tier = 2;
	}

	//金海盗弯刀形态（升级套件强化）
	public boolean golden = false;

	//穿甲上限
	public static final int MAX_PIERCE = 4;

	//金化击杀掉金币：概率与数量
	public static final float GOLD_DROP_CHANCE = 0.15f;
	public static final int GOLD_DROP_MIN = 20;
	public static final int GOLD_DROP_MAX = 100;

	@Override
	public int min( int lvl ) {
		//金化直接 +3（不额外显示）
		return (golden ? 7 : 4) + lvl;
	}

	@Override
	public int max( int lvl ) {
		//金化直接 +4（不额外显示），升级曲线保持每级 +3
		return (golden ? 16 : 12) + 3 * lvl;
	}

	@Override
	public int STRReq( int lvl ) {
		//12，首次升级 -1
		int req = 12 - (lvl >= 1 ? 1 : 0);
		if (masteryPotionBonus){
			req -= 2;
		}
		return Math.max(10, req);
	}

	/** 穿甲：自带 1 点，每 3 级 +1，至多 4 点。 */
	public int armorPierce(){
		return Math.min(MAX_PIERCE, 1 + level() / 3);
	}

	/** 当前是否手持海盗弯刀（供人物面板"穿甲"显示）。 */
	public static PirateScimitar equippedScimitar( Hero hero ){
		if (hero == null) return null;
		if (hero.belongings.attackingWeapon() instanceof PirateScimitar){
			return (PirateScimitar) hero.belongings.attackingWeapon();
		}
		return null;
	}

	//金海盗弯刀名称（保留附魔前缀显示）
	@Override
	public String name() {
		if (golden) {
			String base = Messages.get(this, "name_gold");
			return enchantment != null && (cursedKnown || !enchantment.curse())
					? enchantment.name(base)
					: base;
		}
		return super.name();
	}

	//信息栏：速度/精准行 + 穿甲行（数值随等级）+ 金化新增效果
	@Override
	public String statsInfo() {
		String info = super.statsInfo();
		if (isIdentified()){
			info += "\n" + Messages.get(this, "pierce_desc", armorPierce());
		} else {
			info += "\n" + Messages.get(this, "typical_pierce_desc", 1);
		}
		if (golden) {
			info += "\n\n" + Messages.get(this, "gold_desc");
		}
		return info;
	}

	//武技：原版Scimitar类「剑舞」
	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		beforeAbilityUsed(hero, null);
		//1 turn less as using the ability is instant
		Buff.prolong(hero, Scimitar.SwordDance.class, 3+buffedLvl());
		hero.sprite.operate(hero.pos);
		hero.next();
		afterAbilityUsed(hero);
	}

	@Override
	public String abilityInfo() {
		if (levelKnown){
			return Messages.get(this, "ability_desc", 4+buffedLvl());
		} else {
			return Messages.get(this, "typical_ability_desc", 4);
		}
	}

	@Override
	public String upgradeAbilityStat(int level) {
		return Integer.toString(4+level);
	}

	/**
	 * 金海盗弯刀：击杀敌人时有 15% 概率掉落 20~100 金币。
	 * 结算口径：英雄本人近战（cause == hero）或该武器附魔直接伤害击杀（见 Mob.die 英雄阵营击杀块）；
	 * 火/毒元素附伤击杀已在 Mob.die 统一归因为英雄本人（killCause），此处自然覆盖。
	 */
	public static void onScimitarKill( Hero hero, Char victim, Object cause ){
                if (hero == null || victim == null || !hero.isAlive()) return;
                //英雄本人近战（cause == hero）或该武器附魔直接伤害击杀（与死亡之刃粹灵同口径）
                if (cause != hero && !(cause instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment)) return;
                if (!(hero.belongings.attackingWeapon() instanceof PirateScimitar)) return;

		PirateScimitar scimitar = (PirateScimitar) hero.belongings.attackingWeapon();
		if (!scimitar.golden) return;
		if (Random.Float() >= GOLD_DROP_CHANCE) return;

		Dungeon.level.drop( new Gold( Random.NormalIntRange( GOLD_DROP_MIN, GOLD_DROP_MAX ) ), victim.pos ).sprite.drop();
	}

	private static final String GOLDEN = "golden";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( GOLDEN, golden );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		golden = bundle.getBoolean( GOLDEN );
		//金海盗弯刀形态恢复对应图标
		if (golden) {
			image = ItemSpriteSheet.GOLD_PIRATE_SCIMITAR;
		}
	}
}