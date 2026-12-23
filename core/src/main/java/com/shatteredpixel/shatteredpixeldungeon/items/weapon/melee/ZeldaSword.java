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

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * 塞尔达之剑：1 阶成长型近战武器（林克的初始武器）。
 * 基础伤害 1~11、力量需求 10。武器【等级】即成长等级：玩家每升 1 级，
 * 身上所有塞尔达之剑（背包/快捷栏/装备/副手）等级各 +1（无法用升级卷轴提升），
 * 但【可被附魔】（附魔石/附魔卷轴可用，见 ScrollOfEnchantment.enchantable）。
 *
 * 成长伤害：1~10 级每级 +1min/+3max；11 级起每级 +1min/+1max。
 *
 * 等级解锁能力（描述中未解锁条目灰色，已解锁数值黄色）：
 *   [5级]  每 3 次普攻，第 3 次向目标方向发射一道光刃（弹道最多 3 格，自动触发）
 *   [10级] 光刃命中飞行路径上的所有敌人，对次目标只造成 50% 伤害
 *   [15级] 光刃每命中一个敌人，自身恢复 5% 已损生命值
 *
 * 光刃视觉复用炽天使之剑的火刃弹道（改为绿色）。
 * 武技：与普通剑相同（横扫）。
 */
public class ZeldaSword extends MeleeWeapon {

	/** 光刃触发间隔（每 N 次普攻触发一次） */
	public static final int BLADE_EVERY = 3;
	/** 光刃弹道最大格数（英雄所在格不计，等于"距离+2"） */
	public static final int BLADE_CELLS = 3;

	public static final int LV_BLADE = 5;
	public static final int LV_PIERCE = 10;
	public static final int LV_LIFESTEAL = 15;

	/** 距离下次光刃还差几次普攻（存于武器，可序列化） */
	public int swingsSinceBlade = 0;

	{
		image = ItemSpriteSheet.ZELDA_SWORD;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1f;

		tier = 1;
	}

	/** 有效成长等级 = 武器真实等级。 */
	public int effLvl(){
		return Math.max(0, level());
	}

	@Override
	public int min( int lvl ) {
		return 1 + Math.max(0, lvl);
	}

	@Override
	public int max( int lvl ) {
		lvl = Math.max(0, lvl);
		if (lvl <= 10){
			return 11 + 3 * lvl;
		}
		return 11 + 30 + (lvl - 10);
	}

	//力量需求固定 10，不随等级变化
	@Override
	public int STRReq( int lvl ) {
		return 10;
	}

	//成长武器：不可用升级卷轴升级（但可附魔）
	@Override
	public boolean isUpgradable() {
		return false;
	}

	//--------------------------------------------------------------
	// 武技：普通剑的横扫
	//--------------------------------------------------------------

	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		int dmgBoost = augment.damageFactor(5 + effLvl());
		Sword.cleaveAbility(hero, target, 1, dmgBoost, this);
	}

	@Override
	public String abilityInfo() {
		int dmgBoost = 5 + effLvl();
		if (levelKnown){
			return Messages.get(this, "ability_desc",
					augment.damageFactor(min(effLvl()) + dmgBoost),
					augment.damageFactor(max(effLvl()) + dmgBoost));
		} else {
			return Messages.get(this, "typical_ability_desc", min(0) + dmgBoost, max(0) + dmgBoost);
		}
	}

	public String upgradeAbilityStat(int level){
		int dmgBoost = 5 + Math.max(0, level);
		return augment.damageFactor(min(level) + dmgBoost) + "-" + augment.damageFactor(max(level) + dmgBoost);
	}

	//--------------------------------------------------------------
	// 成长：玩家升级时全部实例 +1
	//--------------------------------------------------------------

	/** 玩家升级时调用：令玩家身上【所有】塞尔达之剑（含背包/快捷栏/装备/副手）等级各 +1。 */
	public static void onHeroLevelUp(Hero hero){
		if (hero == null || hero.belongings == null) return;
		boolean updated = false;
		java.util.HashSet<ZeldaSword> seen = new java.util.HashSet<>();
		java.util.Iterator<Item> it = hero.belongings.iterator();
		while (it.hasNext()){
			Item i = it.next();
			if (i instanceof ZeldaSword && seen.add((ZeldaSword) i)){
				ZeldaSword z = (ZeldaSword) i;
				z.level( z.level() + 1 );
				z.levelKnown = true;
				updated = true;
			}
		}
		if (updated){
			Item.updateQuickslot();
		}
	}

	/** 当前英雄近战是否使用塞尔达之剑。 */
	public static ZeldaSword equippedZeldaSword(Hero hero){
		if (hero != null && hero.belongings.attackingWeapon() instanceof ZeldaSword){
			return (ZeldaSword) hero.belongings.attackingWeapon();
		}
		return null;
	}

	//--------------------------------------------------------------
	// 光刃
	//--------------------------------------------------------------

	/**
	 * 普通近战命中时调用（由 Hero.attack 触发）：累计普攻次数，满 {@link #BLADE_EVERY} 次发射光刃。
	 */
	public void onNormalAttack(Hero hero, Char target){
		if (effLvl() < LV_BLADE || target == null) return;
		swingsSinceBlade++;
		if (swingsSinceBlade >= BLADE_EVERY){
			swingsSinceBlade = 0;
			fireLightBlade(hero, target);
		}
	}

	/** 光刃伤害（与武器面板同源）。 */
	public int bladeMin(){ return min(effLvl()); }
	public int bladeMax(){ return max(effLvl()); }

	/**
	 * 发射光刃：沿"英雄→目标"方向飞行至多 {@link #BLADE_CELLS} 格。
	 * 10 级起命中路径上全部敌人（次目标 50% 伤害）；15 级起每命中 1 人恢复 5% 已损生命。
	 */
	public void fireLightBlade(final Hero hero, final Char target){
		if (hero == null || hero.sprite == null || hero.sprite.parent == null || target == null) return;
		if (Dungeon.level == null) return;

		Ballistica ball = new Ballistica(hero.pos, target.pos, Ballistica.WONT_STOP);
		java.util.ArrayList<Char> victims = new java.util.ArrayList<>();
		java.util.ArrayList<Integer> cells = new java.util.ArrayList<>();
		for (int i = 1; i < ball.path.size() && i <= BLADE_CELLS; i++){
			int c = ball.path.get(i);
			cells.add(c);
			Char ch = Actor.findChar(c);
			//【2026-11-05 修复「光刃打到友方/中立 NPC 崩溃」】
			//原口径 ch.alignment != hero.alignment（hero=ALLY）会把 NEUTRAL 单位全部纳入受害者：
			//神秘商人/悲伤幽灵/巨魔锻造师/土堆/中立生物/塔防建筑等友方或中立 NPC 被光刃扫中后
			//触发各自的 damage/激怒/任务链，直接崩溃。
			//现收紧为「仅 ENEMY + 原版拟态怪（Mimic 系，含水晶拟态怪）」——与 Hero.attack 的
			//wasEnemy 口径（Hero.java:838）一致：拟态怪是 NEUTRAL 且本就允许玩家攻击。
			if (ch != null && ch != hero
					&& (ch.alignment == Char.Alignment.ENEMY || ch instanceof Mimic)){
				victims.add(ch);
			}
		}
		if (cells.isEmpty()) return;

		//弹道视觉（复用炽天使火刃弹道，绿色贴图）
		MissileSprite m = (MissileSprite) hero.sprite.parent.recycle(MissileSprite.class);
		m.reset(hero.pos, cells.get(cells.size() - 1), new LightBladeVFX(), null);
		m.trail = true;

		boolean pierce = effLvl() >= LV_PIERCE;
		int hitCount = 0;
		for (int i = 0; i < victims.size(); i++){
			if (i > 0 && !pierce) break;
			Char enemy = victims.get(i);
			//前一个受害者的死亡可能触发连锁移除：已不在 Actor 队列的单位跳过结算
			if (enemy == null || !enemy.isAlive() || !Actor.chars().contains( enemy )) continue;

			float acuStat = hero.attackSkill(enemy);
			float defStat = enemy.defenseSkill(hero);
			if (Random.Float() >= acuStat / (acuStat + defStat)) continue;

			float multi = (i == 0) ? 1f : 0.5f;
			int dmg = Math.round(Random.NormalIntRange(bladeMin(), bladeMax()) * multi);
			dmg = proc(hero, enemy, dmg);
			enemy.damageFromPhysicalAttack(dmg, this);
			hitCount++;
			//视为远程攻击：触发远程命中天赋
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onRangedHit(hero, enemy);
		}

		//15 级：每命中 1 个敌人恢复 5% 已损生命
		if (effLvl() >= LV_LIFESTEAL && hitCount > 0){
			int missing = hero.HT - hero.HP;
			int heal = Math.round(missing * 0.05f) * hitCount;
			if (heal > 0){
				heal = Math.min(heal, missing);
				int healed = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LifestealFatigue.heal(hero, heal);
				if (healed > 0 && hero.sprite != null){
					hero.sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE, "+" + healed);
				}
			}
		}
	}

	//--------------------------------------------------------------
	// 数值 / 描述 / 序列化
	//--------------------------------------------------------------

	@Override
	public String statsInfo() {
		String info = super.statsInfo();
		StringBuilder sb = new StringBuilder();
		sb.append(Messages.get(this, "growth_desc"));
		String sep = (info == null || info.trim().isEmpty()) ? "" : "\n";
		if (effLvl() >= LV_BLADE){
			sb.append("\n").append(Messages.get(this, "blade_desc", BLADE_EVERY, BLADE_CELLS));
			if (effLvl() >= LV_PIERCE){
				sb.append("\n").append(Messages.get(this, "pierce_desc"));
			}
			if (effLvl() >= LV_LIFESTEAL){
				sb.append("\n").append(Messages.get(this, "lifesteal_desc"));
			}
		} else {
			sb.append("\n").append(Messages.get(this, "locked_desc", LV_BLADE, LV_PIERCE, LV_LIFESTEAL));
		}
		return (info == null || info.trim().isEmpty()) ? sb.toString() : info + sep + sb.toString();
	}

	@Override
	public int value() {
		//按普通武器定价（原版公式），此处不覆写额外特例
		return super.value();
	}

	private static final String SWINGS = "swings_since_blade";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( SWINGS, swingsSinceBlade );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		swingsSinceBlade = bundle.getInt( SWINGS );
	}

	//--------------------------------------------------------------
	// 光刃弹道用的隐藏物品（仅作 MissileSprite 视觉载体，不可获得）
	//--------------------------------------------------------------

	public static class LightBladeVFX extends Item {
		{
			image = ItemSpriteSheet.GREEN_LIGHT_BLADE;
		}

		@Override
		public String name() {
			return Messages.get(ZeldaSword.class, "blade_name");
		}

		@Override
		public boolean isUpgradable() {
			return false;
		}

		@Override
		public boolean isIdentified() {
			return true;
		}
	}
}
