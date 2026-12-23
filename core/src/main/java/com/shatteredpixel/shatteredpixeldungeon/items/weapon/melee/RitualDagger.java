/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 仪式匕首：5阶近战武器（仅亡灵术士法师任务50%概率出现）。
 * 无法用升级卷轴升级，只能通过"血液喂养"消耗自身生命升级：
 * 每次扣除 2 + 武器等级x6 点当前生命（血量不足无法使用）。
 * 每级 +1~1 伤害；每2级 -1 力量需求（最低12）。
 * 5级时名字变为"泣血的仪式匕首"，新增：击杀敌人恢复1%最大生命（至少1点）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DyingCounterShield;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PointF;

import java.util.ArrayList;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

public class RitualDagger extends MeleeWeapon {

	{
		image = ItemSpriteSheet.RITUAL_DAGGER;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1.3f;

		tier = 5;
	}

	//本武器不提供决斗家武技：隐藏武技按钮，避免出现 NO TEXT 的无效按钮
	@Override
	public boolean hasDuelistAbility(){
		return false;
	}

	//升级卷轴/铁匠等一切常规升级途径均无法选中该武器，只能血液喂养
	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public int min(int lvl) {
		lvl = Math.max(0, lvl);
		return 4 + lvl; //每级 +1 下限
	}

	@Override
	public int max(int lvl) {
		lvl = Math.max(0, lvl);
		return 21 + lvl; //每级 +1 上限（初始最高伤害 +7）
	}

	@Override
	public int STRReq(int lvl) {
		lvl = Math.max(0, lvl);
		//基础14，每2级 -1（最低12）
		return Math.max(12, 14 - lvl / 2);
	}

	@Override
	public String name() {
		return level() >= 5 ? Messages.get(this, "wept_name") : super.name();
	}

	@Override
	public String info() {
		String info = super.info();
		//血液喂养说明（附加在常规属性之后）
		info += "\n\n" + Messages.get(this, "feed_desc");
		if (level() >= 5) {
			info += "\n\n" + Messages.get(this, "wept_desc");
		}
		return info;
	}

	//-------- 血液喂养 --------

	public static final String AC_FEED = "FEED";

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		if (hero.belongings.contains(this)) {
			actions.add(AC_FEED);
		}
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);
		if (action.equals(AC_FEED)) {
			int cost = feedCost();
			//血量不足（必须剩余至少1点，不允许自杀）
			if (hero.HP <= cost) {
				GLog.w(Messages.get(this, "feed_no_hp", cost));
				return;
			}
			int oldLevel = level();
			hero.HP -= cost;
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HuYinDescent.onSacrifice(hero, cost);
			com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketHooks.onSelfDamage(hero, cost, this);
			upgrade();
			//视觉反馈：主角喷溅血液
			if (hero.sprite != null) {
				Splash.at(hero.sprite.center(), -PointF.PI / 2, PointF.PI / 6,
						hero.sprite.blood(), 8);
			}
			Sample.INSTANCE.play(Assets.Sounds.HIT_STAB);
			GLog.w(Messages.get(this, "feed", cost, level()));
			//5级觉醒提示
			if (oldLevel < 5 && level() >= 5) {
				GLog.p(Messages.get(this, "awaken"));
			}
			hero.spendAndNext(1f);
		}
	}

	//喂养消耗：2 + 等级 x 6
	public int feedCost() {
		return 2 + Math.max(0, level()) * 6;
	}

	//-------- 泣血的仪式匕首（5级+）：击杀敌人恢复1%最大生命（至少1点） --------
	//由 NecromancerTalentFuncs.onMeleeHit 在近战伤害结算后调用

	public void onMeleeKill(Hero hero, Char enemy) {
		if (level() < 5 || enemy.isAlive()) return;
		//传奇天赋：濒死反击护盾存在期间无法获得治疗
		if (DyingCounterShield.healingBlocked(hero)) return;
		if (hero.HP >= hero.HT) return;
		int heal = Math.max(1, (int) (hero.HT * 0.01f));
		hero.HP = Math.min(hero.HP + heal, hero.HT);
		hero.sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE,
				"+" + heal);
		GLog.p(Messages.get(this, "wept_heal", heal));
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.2f );
	}
}
