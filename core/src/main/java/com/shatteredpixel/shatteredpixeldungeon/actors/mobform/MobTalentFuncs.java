/*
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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobform;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AdrenalineSurge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArcaneArmor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barkskin;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Drowsy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GreaterHaste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hex;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Levitation;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MobEnergy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Nourished;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WellFed;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.BreakableMail;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.items.food.HoneyBeef;
import com.shatteredpixel.shatteredpixeldungeon.items.food.HoneyPie;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

/**
 * 变怪物挑战——怪物天赋效果（一阶）。
 *
 * 硬门槛：全部入口经 {@link #levelOf}（挑战激活 && 当前形态 == 天赋所属怪）；非本挑战/未变形恒 0，零影响。
 * 数值以 MobTalent.desc1/desc2（ALIGNMENT 附录A 逐字）为准，实现后逐条核对。
 *
 * 本批（T14）：鼠·超爱吃甜 / 鼠·细菌毒素 / 蛇·毒牙 / 蛇·毒素注入。
 */
public class MobTalentFuncs {

	private MobTalentFuncs(){}

	/** 当前形态下某天赋的档位（0/1/2）；非当前形态恒 0（硬门槛）。 */
	public static int levelOf( Hero hero, MobTalent talent ){
		if (hero == null || talent == null || !MobForm.isActive()){
			return 0;
		}
		if (!talent.appliesTo( MobForm.currentKind( hero ) )){
			return 0;
		}
		//德莱文：骷髅被动达成后自动获得（无需投点）
		if (talent == MobTalent.DRAVEN){
			return dravenMode( hero ) ? 1 : 0;
		}
		MobFormState s = MobForm.stateOrNull( hero );
		return s == null ? 0 : s.levelOf( talent );
	}

	/** 加点：点数足够且未满档时投入1点（返回是否成功；所有加点入口共用）。 */
	public static boolean tryUpgrade( Hero hero, MobTalent talent ){
		if (hero == null || talent == null || !MobForm.isActive()){
			return false;
		}
		//德莱文：自动获得（无需投点、不可升级）
		if (talent == MobTalent.DRAVEN){
			return false;
		}
		MobFormState s = MobForm.stateOrNull( hero );
		if (s == null || !talent.appliesTo( MobForm.currentKind( hero ) )){
			return false;
		}
		int lv = s.levelOf( talent );
		if (lv >= 2 || MobForm.unspentPoints( hero ) <= 0){
			return false;
		}
		s.chosenTalents.put( talent.name(), lv + 1 );
		//BOSS之心（粘咕/史莱姆王）：加点后立刻重算最大生命（+10/+20）
		if (talent == MobTalent.GOO_HEART || talent == MobTalent.KING_HEART){
			hero.updateHT( true );
		}
		return true;
	}

	// ==================== 老鼠·超爱吃甜 ====================

	/** 食用食物（Food.execute 调用）：含蜂蜜制品（蜂蜜馅饼/蜜汁牛肉）触发。 */
	public static void onFoodEaten( Hero hero, Item food ){
		if (hero == null || food == null){
			return;
		}

		//—— 监狱守卫·贪婪进食：食用食物后若生命低于50%则回血（+1：立即3%；+2：2回合内共6%） ——
		int glut = levelOf( hero, MobTalent.PRISON_GLUTTONY );
		if (glut > 0 && hero.HP * 2 < hero.HT){
			if (glut >= 2){
				//+2：2回合内恢复6%（每回合3%最大生命，至少1点/跳；由追踪器逐回合结算）
				MobFormTracker.setCounter( hero, "prisonGluttonyLeft", 2 );
			} else {
				//+1：立即恢复3%最大生命值（至少1点）
				int heal = Math.max( 1, Math.round( hero.HT * 0.03f ) );
				//词条挑战：治疗护盾增幅
				heal = Math.max( 1, Math.round( heal * com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.healShieldMultiplier() ) );
				heal = Math.min( heal, hero.HT - hero.HP );
				if (heal > 0){
					hero.HP += heal;
					if (hero.sprite != null){
						hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( heal ), FloatingText.HEALING );
					}
				}
			}
		}

		//—— 寄居蟹·进食狂暴：食用食物后下3次攻击额外造成 2/4 点物理伤害 ——
		int rage = levelOf( hero, MobTalent.HERMIT_FEED_RAGE );
		if (rage > 0){
			Buff.affect( hero, FeedRage.class ).charges = 3;
			GLog.p( "进食狂暴：接下来 3 次攻击附带额外物理伤害" );
		}

		//—— 僵尸·被动「吞噬」：每食用1个食物永久获得1点最大生命值 ——
		zombieDevourOnFood( hero );

		//—— 僵尸·生食+2：食用生食物恢复5点血量 ——
		int zombieRawHeal = zombieRawFoodHeal( hero );
		if (zombieRawHeal > 0 && isRawFood( food )){
			int heal = Math.min( zombieRawHeal, hero.HT - hero.HP );
			heal = Math.max( 0, Math.round( heal
					* com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.healShieldMultiplier() ) );
			heal = Math.min( heal, hero.HT - hero.HP );
			if (heal > 0){
				hero.HP += heal;
				if (hero.sprite != null){
					hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( heal ), FloatingText.HEALING );
				}
			}
		}

		//—— 鼠·超爱吃甜（蜂蜜制品） ——
		int lv = levelOf( hero, MobTalent.RAT_SWEET_TOOTH );
		if (lv <= 0){
			return;
		}
		if (!(food instanceof HoneyPie) && !(food instanceof HoneyBeef)){
			return;
		}
		//+1：20回合滋养 + 永久+3最大生命；+2：40回合滋养 + 立刻回复4点血量 + 永久+3最大生命
		int nourish = (lv >= 2) ? 40 : 20;
		Buff.affect( hero, Nourished.class ).set( nourish );
		MobFormTracker.addBonusHT( hero, 3 );
		if (lv >= 2 && hero.HP < hero.HT){
			int heal = Math.min( 4, hero.HT - hero.HP );
			//词条挑战：治疗护盾增幅
			heal = Math.max( 1, Math.round( heal * com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.healShieldMultiplier() ) );
			heal = Math.min( heal, hero.HT - hero.HP );
			hero.HP += heal;
			if (hero.sprite != null){
				hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( heal ), FloatingText.HEALING );
			}
		}
		GLog.p( "超爱吃甜：滋养+" + nourish + "回合，永久最大生命+3" );
	}

	/** 食用露水（Dewdrop.consumeDew 成功路径调用）：鼠·超爱吃甜获得滋养；蝇群·露珠拾取恢复饱食度。 */
	public static void onDewUsed( Hero hero, int quantity ){
		if (hero == null || quantity <= 0){
			return;
		}
		//—— 鼠·超爱吃甜：+1：每露水12回合滋养；+2：25回合（效果可叠加） ——
		int lv = levelOf( hero, MobTalent.RAT_SWEET_TOOTH );
		if (lv > 0){
			Buff.affect( hero, Nourished.class ).set( (lv >= 2 ? 25 : 12) * quantity );
		}
		//—— 蝇群·露珠拾取：每使用1露珠恢复 30/50 饱食度（效果可叠加） ——
		int dew = levelOf( hero, MobTalent.SWARM_DEW );
		if (dew > 0){
			Buff.affect( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger.class )
					.satisfy( quantity * (dew >= 2 ? 50 : 30) );
		}
	}

	// ==================== 命中类（Hero.attackProc 调用；仅近战命中） ====================

	/**
	 * 近战命中（鼠·细菌毒素 / 蛇·毒牙 / 蛇·毒素注入）。
	 * 由 Hero.attackProc 调用：投掷/弓等远程命中不触发（天赋文本限定"近战攻击"）。
	 */
	public static void onHeroMeleeHit( Hero hero, Char enemy ){
		if (hero == null || enemy == null || !enemy.isAlive() || !MobForm.isActive()){
			return;
		}
		if (hero.belongings == null
				|| hero.belongings.attackingWeapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon){
			return;
		}
		if (enemy.alignment != Char.Alignment.ENEMY){
			return;
		}

		//—— 吸血蝙蝠·渴血：仅对命中前已流血的目标结算（先于流血打击，避免本次新流血被立刻加速） ——
		vampireBloodThirstOnMeleeHit( hero, enemy );

		//—— 细菌毒素（鼠）：额外毒素伤害 + 每5次命中→下次命中附加中毒 ——
		int toxin = levelOf( hero, MobTalent.RAT_TOXIN );
		if (toxin > 0){
			int extra = (toxin >= 2) ? Random.NormalIntRange( 1, 3 ) : 1;
			enemy.damage( extra, AffixStats.poisonDamageSource() );
			if (enemy.isAlive() && MobFormTracker.toxinChargedOnHit( hero )){
				Buff.affect( enemy, Poison.class ).set( (toxin >= 2) ? 4f : 2f );
			}
		}

		//—— 毒牙（蛇）：额外毒素伤害，对有中毒的敌人翻倍 ——
		int fang = levelOf( hero, MobTalent.SNAKE_FANG );
		if (fang > 0){
			int extra = (fang >= 2) ? Random.NormalIntRange( 2, 4 ) : Random.NormalIntRange( 1, 2 );
			if (enemy.buff( Poison.class ) != null){
				extra *= 2;
			}
			enemy.damage( extra, AffixStats.poisonDamageSource() );
		}

		//—— 侵骨毒素（蛇王）：额外 1~3/1~4 中毒伤害；目标带中毒 → 额外 5%/8% 当前生命（BOSS 1%） ——
		int boneToxin = levelOf( hero, MobTalent.SNAKE_BONE_TOXIN );
		if (boneToxin > 0){
			int extra = (boneToxin >= 2) ? Random.NormalIntRange( 1, 4 ) : Random.NormalIntRange( 1, 3 );
			enemy.damage( extra, AffixStats.poisonDamageSource() );
			if (enemy.isAlive() && enemy.buff( Poison.class ) != null){
				float pct = (boneToxin >= 2) ? 0.08f : 0.05f;
				if (com.shatteredpixel.shatteredpixeldungeon.actors.Char.hasProp(
						enemy, com.shatteredpixel.shatteredpixeldungeon.actors.Char.Property.BOSS )){
					pct = 0.01f;
				}
				int hpDmg = Math.max( 1, Math.round( enemy.HP * pct ) );
				enemy.damage( hpDmg, AffixStats.poisonDamageSource() );
			}
		}

		//—— 毒素注入（蛇）：50%概率施加中毒；+2 对无防御敌人改100% ——
		int inject = levelOf( hero, MobTalent.SNAKE_INJECT );
		if (inject > 0 && enemy.isAlive()){
			boolean guaranteed = (inject >= 2) && enemy.drRoll() <= 0;
			if (guaranteed || Random.Float() < 0.5f){
				Buff.affect( enemy, Poison.class ).set( (inject >= 2) ? 5f : 3f );
			}
		}

		//—— 毒伤（史莱姆王）：近战命中附带额外毒素伤害（+1：1~2；+2：1~4） ——
		int kingPoison = levelOf( hero, MobTalent.KING_POISON );
		if (kingPoison > 0 && enemy.isAlive()){
			int extra = (kingPoison >= 2) ? Random.NormalIntRange( 1, 4 ) : Random.NormalIntRange( 1, 2 );
			enemy.damage( extra, AffixStats.poisonDamageSource() );
		}

		//—— 细菌毒咬（腐臭老鼠）：近战攻击附带 0~2 / 1~4 点中毒伤害 ——
		int bite = levelOf( hero, MobTalent.FETID_GERM_BITE );
		if (bite > 0 && enemy.isAlive()){
			int extra = (bite >= 2) ? Random.NormalIntRange( 1, 4 ) : Random.NormalIntRange( 0, 2 );
			if (extra > 0){
				enemy.damage( extra, AffixStats.poisonDamageSource() );
			}
		}

		//—— 蜘蛛毒牙（矿洞蜘蛛 · 2026-12-01）：空手/匕首近战命中附带 1~3 / 1~5 点中毒伤害 ——
		int spiderFang = levelOf( hero, MobTalent.SPIDER_FANG );
		if (spiderFang > 0 && enemy.isAlive() && isUnarmedOrDagger( hero )){
			int extra = (spiderFang >= 2) ? Random.NormalIntRange( 1, 5 ) : Random.NormalIntRange( 1, 3 );
			enemy.damage( extra, AffixStats.poisonDamageSource() );
		}

		//—— 腐蚀打击（腐臭老鼠）：近战命中时概率施加腐蚀（35%/4回合；50%/6回合） ——
		int corrode = levelOf( hero, MobTalent.FETID_CORRODE_STRIKE );
		if (corrode > 0 && enemy.isAlive()){
			float chance = (corrode >= 2) ? 0.5f : 0.35f;
			if (Random.Float() < chance){
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion c =
						Buff.affect( enemy, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion.class );
				c.set( (corrode >= 2) ? 6f : 4f, 1 );
			}
		}

		//—— 行尸走肉（僵尸）+2：近战攻击 25% 概率施加中毒 3 回合 ——
		int walkingDead = levelOf( hero, MobTalent.ZOMBIE_WALKING_DEAD );
		if (walkingDead >= 2 && enemy.isAlive() && Random.Float() < 0.25f){
			Buff.affect( enemy, Poison.class ).set( 3f );
		}

		//—— DM-300·充能闪电：下3次近战普攻附带额外魔法伤害（+2 4点；命中消耗1层） ——
		int clLv = levelOf( hero, MobTalent.CHARGED_LIGHTNING );
		ChargedLightning cl = hero.buff( ChargedLightning.class );
		if (clLv > 0 && cl != null && cl.charges > 0){
			cl.charges--;
			int extra = (clLv >= 2) ? 4 : 3;
			enemy.damage( extra, LIGHTNING_MAGIC );
			//充能闪电II：附带的普攻命中时小型电流弹射
			chargedLightningII( hero, enemy );
			if (cl.charges <= 0){
				cl.detach();
			}
		}

		//—— 矮人武僧（2026-10-15 新怪 · 高阶池）——
		//空手道：空手时近战额外伤害 1~12 / 1~22
		int karateBonus = monkUnarmedBonus( hero );
		if (karateBonus > 0 && enemy.isAlive()){
			enemy.damageFromPhysicalAttack( karateBonus, hero );
		}
		//格挡+2：近战命中累计（每 10 次刷新 1 次格挡机会；羊刀触发另有 +2）
		monkCountMeleeHit( hero );
		//巨钳螃蟹·钳住：近战命中非BOSS单位施加束缚（2026-10-26）
		crabPinOnMeleeHit( hero, enemy );
		//迅捷步伐：命中后获得 1 回合瞬间移动（冷却 3/2）
		monkSwiftStepOnHit( hero );
		//蓄能拳击+2：消耗「下次近战 +1 攻击距离」标记
		consumeMonkReach( hero );

		//—— 黑暗骑士兽人·残忍：近战命中非 BOSS 时 2%/4% 概率造成 999 点物理伤害（红×特效） ——
		darkKnightCruelty( hero, enemy );

		//—— 雪原哥布林·敲头：命中前掷点命中时，本次施加眩晕（1/+2 回合） ——
		goblinHammerStunOnHit( hero, enemy );
	}

	/** 充能闪电II：充能附带的普攻命中时，在目标及其1范围敌人之间弹射 2/+2 3 次，每次 1~4/+2 1~5 魔法伤害。 */
	private static void chargedLightningII( Hero hero, Char target ){
		int lv = levelOf( hero, MobTalent.CHARGED_LIGHTNING_II );
		if (lv <= 0 || target == null || !target.isAlive() || Dungeon.level == null){
			return;
		}
		int bounces = (lv >= 2) ? 3 : 2;
		int max = (lv >= 2) ? 5 : 4;
		java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.effects.Lightning.Arc> arcs =
				new java.util.ArrayList<>();
		Char cur = target;
		for (int i = 0; i < bounces; i++){
			if (cur == null || !cur.isAlive()){
				break;
			}
			java.util.ArrayList<Char> cands = new java.util.ArrayList<>();
			for (Char ch : Actor.chars()){
				if (ch != null && ch.isAlive() && ch != cur
						&& ch.alignment == Char.Alignment.ENEMY
						&& Dungeon.level.distance( cur.pos, ch.pos ) <= 1){
					cands.add( ch );
				}
			}
			Char next = cands.isEmpty() ? cur : Random.element( cands );
			if (cur.sprite != null && next.sprite != null){
				arcs.add( new com.shatteredpixel.shatteredpixeldungeon.effects.Lightning.Arc(
						cur.sprite.center(), next.sprite.center() ) );
			}
			next.damage( Random.NormalIntRange( 1, max ), LIGHTNING_MAGIC );
			cur = next;
		}
		if (!arcs.isEmpty() && hero.sprite != null && hero.sprite.parent != null){
			hero.sprite.parent.addToFront( new com.shatteredpixel.shatteredpixeldungeon.effects.Lightning(
					arcs, null ) );
		}
	}

	// ==================== 主动技能（MobSkillItem 调用） ====================

	/** 主动技能天赋清单（T14 鼠支援 + T15~T17 其余9项，全部已实现）。 */
	private static final MobTalent[] ACTIVE_TALENTS = {
			MobTalent.RAT_SUPPORT,
			MobTalent.GUARD_CHARGE,
			MobTalent.CRAB_BURROW,
			MobTalent.SLIME_BASH,
			MobTalent.GOO_SLAM,
			MobTalent.KING_SLAM,
			MobTalent.KING_DASH,
			MobTalent.KING_MIST,
			MobTalent.KING_LEAP,
			MobTalent.SWARM_DODGE,
			//监狱守卫 / 寄居蟹（新增两怪物）
			MobTalent.PRISON_CHAIN,
			MobTalent.PRISON_CHAIN_WHIP,
			MobTalent.HERMIT_SHELL,
			MobTalent.HERMIT_BURROW,
			//腐臭老鼠（低阶池）
			MobTalent.FETID_MIST_SPRAY,
			//硬甲尖刺僵尸（中阶池 · 2026-10-14）
			MobTalent.EXPLOSIVE_SPIKE,
			MobTalent.TERROR_SPIKE,
			//DM-300（中阶池 · 2026-10-14）
			MobTalent.LIGHTNING,
			MobTalent.CHARGED_LIGHTNING,
			MobTalent.OVERCLOCK,
			//黄金老鼠守卫 / 小能量史莱姆 / 鼠王（成就解锁怪物形态 · 2026-10-14）
			MobTalent.GUARD_GOLDEN_TEAM,
			MobTalent.SLIME_ENCHANT_MAGIC,
			MobTalent.SLIME_ENCHANT_FIRE,
			MobTalent.SLIME_ENCHANT_ICE,
			MobTalent.KING_GOLDEN_TEAM,
			MobTalent.KING_FETID_RAT,
			//僵尸 / 骷髅（2026-10-15 新怪 · 低阶池）
			MobTalent.ZOMBIE_RAID,
			MobTalent.SKELETON_SKY,
			MobTalent.DRAVEN,
			//矮人武僧（2026-10-15 新怪 · 高阶池）
			MobTalent.MONK_CHARGED_PUNCH,
			MobTalent.MONK_TWIN_FIST,
			MobTalent.MONK_FLYING_KICK,
			MobTalent.MONK_SKY_KICK,
			//黑暗骑士兽人（2026-10-18 新怪 · 高阶池）
			MobTalent.DARK_SOUL,
			MobTalent.DARK_PATH,
			MobTalent.BLOOD_SLASH,
			//冰霜史莱姆（2026-10-19 新怪 · 低级池）
			MobTalent.FROST_ICE_ICE_ICE,
			MobTalent.FROST_FROST_PATH,
			//雪山大脚怪（2026-10-19 新怪 · 高级池）
			MobTalent.BIGFOOT_SMASH,
			MobTalent.BIGFOOT_ANTARCTIC_SLASH,
			//蛇王（2026-10-25 新怪 · 中级池）
			MobTalent.SNAKE_SPIT_FANG,
			MobTalent.SNAKE_CONFUSE_EYE,
			MobTalent.SNAKE_MOLT,
			//巨钳螃蟹（2026-10-26 新怪 · 中级池）
			MobTalent.CRAB_CLAMP,
			//开拓者机器人（2026-11-15 新怪 · 中级池）
			MobTalent.PIONEER_RECYCLE,
			MobTalent.PIONEER_SUPPORT_BOMB,
			MobTalent.PIONEER_DOME_SHIELD,
			MobTalent.PIONEER_PATHFINDER,
			//吸血蝙蝠（2026-11-16 新怪 · 中级池）
			MobTalent.VAMPIRE_SUPERSONIC,
			MobTalent.VAMPIRE_BAT_SUPPORT,
			MobTalent.VAMPIRE_SONIC_ATTACK,
			//蕴魔机器人（2026-12-01 新怪 · 中级池）
			MobTalent.ROBOT_BOMBARD,
			MobTalent.ROBOT_MAGIC_DRAIN,
			MobTalent.ROBOT_PORTAL,
			//矿洞蜘蛛（2026-12-01 新怪 · 中级池）
			MobTalent.SPIDER_SPIT,
			MobTalent.SPIDER_WEB_PATH,
			//普奇 / 天堂制造（2026-12-19 高阶成就解锁）
			MobTalent.PUCCI_GRAVITY,
			MobTalent.PUCCI_WEIGHT_REV,
			MobTalent.PUCCI_METEOR
	};

	/** 当前形态已解锁的主动技能天赋（供 MobSkillItem.actions 展示）。 */
	public static List<MobTalent> activeTalents( Hero hero ){
		ArrayList<MobTalent> list = new ArrayList<>();
		if (hero == null || !MobForm.isActive()){
			return list;
		}
		for (MobTalent t : ACTIVE_TALENTS){
			if (levelOf( hero, t ) > 0){
				list.add( t );
			}
		}
		return list;
	}

	/** 技能是否处于"持续中"（老鼠支援：召唤期；多回合蓄力技能：蓄力期；缩壳/锁链鞭打：开关/层数）。 */
	public static boolean isChanneling( Hero hero, MobTalent talent ){
		if (talent == MobTalent.RAT_SUPPORT){
			return MobFormTracker.summonLeft( hero ) > 0;
		}
		//黄金卫队 / 腐臭老鼠：召唤持续中（期间不可再次施放）
		if (talent == MobTalent.GUARD_GOLDEN_TEAM || talent == MobTalent.KING_GOLDEN_TEAM
				|| talent == MobTalent.KING_FETID_RAT){
			return summonTimerOf( hero, talent ) > 0;
		}
		//缩壳：状态存在即为"持续中"（再次点击取消）
		if (talent == MobTalent.HERMIT_SHELL){
			return hero != null && hero.buff( HermitShell.class ) != null;
		}
		//锁链鞭打：剩余层数 >0 即为"持续中"
		if (talent == MobTalent.PRISON_CHAIN_WHIP){
			return chainWhipCharges( hero ) > 0;
		}
		//僵尸来袭：增援/召唤持续中（期间不可再次施放）
		if (talent == MobTalent.ZOMBIE_RAID){
			return zombieRaidActive( hero );
		}
		//双拳模式：开启中即为"持续中"
		if (talent == MobTalent.MONK_TWIN_FIST){
			return monkTwinFistOn( hero );
		}
		//腾空踢：已标记落点（蓄力期）
		if (talent == MobTalent.MONK_SKY_KICK){
			return MobFormTracker.counter( hero, "monkSkyCell" ) > 0;
		}
		//黑暗骑士兽人·血斩：已激活（等待下次近战攻击生效）即为"持续中"
		if (talent == MobTalent.BLOOD_SLASH){
			return MobForm.currentKind( hero ) == MobKind.DARK_KNIGHT_ORC
					&& MobFormTracker.counter( hero, "bloodSlashArmed" ) > 0;
		}
		//冰冰冰（冰霜史莱姆）：自身处于冰冻（Frost）期间即"持续中"
		if (talent == MobTalent.FROST_ICE_ICE_ICE){
			return hero != null
					&& hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class ) != null;
		}
		//开拓者机器人·支援炸弹：炸弹落下结算期间不可重复施放
		if (talent == MobTalent.PIONEER_SUPPORT_BOMB){
			return hero != null && hero.buff( MobFormSkillFuncs.SupportBombStrike.class ) != null;
		}
		//开拓者机器人·立体屏蔽场：领域存在期间不可重复施放
		if (talent == MobTalent.PIONEER_DOME_SHIELD){
			return hero != null && hero.buff( MobFormSkillFuncs.PioneerShieldField.class ) != null;
		}
		//吸血蝙蝠·蝙蝠支援：召唤持续期间不可重复施放
		if (talent == MobTalent.VAMPIRE_BAT_SUPPORT){
			return hero != null && MobFormTracker.summonTimer( hero, talent ) > 0;
		}
		return MobFormSkillFuncs.isCharging( hero, talent );
	}

	/** 主动技能入口（MobSkillItem.execute 调用；内部自校验形态/档位/冷却）。 */
	public static void useActiveSkill( Hero hero, MobTalent talent ){
		if (hero == null || talent == null || !MobForm.isActive()){
			return;
		}
		int lv = levelOf( hero, talent );
		if (lv <= 0){
			return;
		}
		if (talent == MobTalent.RAT_SUPPORT){
			useRatSupport( hero, lv );
			return;
		}
		//僵尸来袭：召唤+波次型（自校验持续中/冷却，不受下面通用冷却拦截）
		if (talent == MobTalent.ZOMBIE_RAID){
			MobFormSkillFuncs.useZombieRaid( hero, lv );
			return;
		}
		//缩壳：开关型——已处于缩壳状态时再次点击=取消（进入 2 回合冷却），不受冷却拦截
		if (talent == MobTalent.HERMIT_SHELL){
			MobFormSkillFuncs.useHermitShell( hero, lv );
			return;
		}
		//双拳模式：开关型（再次激活取消；不受冷却拦截）
		if (talent == MobTalent.MONK_TWIN_FIST){
			monkTwinFistToggle( hero );
			return;
		}

		//蓄力中不可重复发起同一技能
		if (MobFormSkillFuncs.isCharging( hero, talent )){
			GLog.w( talent.cnName + "：技能正在蓄力中" );
			return;
		}

		//冷却中不可施放（按钮已置灰；此处为权威兜底，防其它入口绕过）
		int cd = MobFormTracker.cooldownOf( hero, talent );
		if (cd > 0){
			GLog.w( talent.cnName + "：冷却中（剩余 " + cd + " 回合）" );
			return;
		}

		//冰霜史莱姆·循环之冰：使用主动技能时刷新形态冰场（内部自判形态/档位）
		if (MobForm.currentKind( hero ) == MobKind.FROST_SLIME
				&& levelOf( hero, MobTalent.FROST_CYCLE_ICE ) > 0){
			MobFormSkillFuncs.refreshFormFrostField( hero );
		}

		switch (talent){
			case GUARD_CHARGE:	MobFormSkillFuncs.useGuardCharge( hero, lv );	break;
			case CRAB_BURROW:	MobFormSkillFuncs.useCrabBurrow( hero, lv );	break;
			case SLIME_BASH:	MobFormSkillFuncs.useSlimeBash( hero, lv );		break;
			case GOO_SLAM:		MobFormSkillFuncs.useGooSlam( hero, lv );		break;
			case KING_SLAM:		MobFormSkillFuncs.useKingSlam( hero, lv );		break;
			case KING_DASH:		MobFormSkillFuncs.useKingDash( hero, lv );		break;
			case KING_MIST:		MobFormSkillFuncs.useKingMist( hero, lv );		break;
			case KING_LEAP:		MobFormSkillFuncs.useKingLeap( hero, lv );		break;
			case SWARM_DODGE:	MobFormSkillFuncs.useSwarmDodge( hero, lv );	break;
			case PRISON_CHAIN:		MobFormSkillFuncs.useChain( hero, lv );			break;
			case PRISON_CHAIN_WHIP:MobFormSkillFuncs.useChainWhip( hero, lv );		break;
			case HERMIT_BURROW:		MobFormSkillFuncs.useBurrow( hero, MobTalent.HERMIT_BURROW, lv, 80 );	break;
			case FETID_MIST_SPRAY:	MobFormSkillFuncs.useFetidSpray( hero, lv );	break;
			case EXPLOSIVE_SPIKE:	MobFormSkillFuncs.useExplosiveSpike( hero, lv );	break;
			case TERROR_SPIKE:		MobFormSkillFuncs.useTerrorSpike( hero, lv );	break;
			case LIGHTNING:			MobFormSkillFuncs.useLightning( hero, lv );	break;
			case CHARGED_LIGHTNING:	MobFormSkillFuncs.useChargedLightning( hero, lv );	break;
			case OVERCLOCK:			MobFormSkillFuncs.useOverclock( hero, lv );	break;
			//黄金老鼠守卫 / 小能量史莱姆 / 鼠王（成就解锁怪物形态 · 2026-10-14）
			case GUARD_GOLDEN_TEAM:	MobFormSkillFuncs.useGuardGoldenTeam( hero, lv );	break;
			case SLIME_ENCHANT_MAGIC:	MobFormSkillFuncs.useSlimeEnchantMagic( hero, lv );	break;
			case SLIME_ENCHANT_FIRE:	MobFormSkillFuncs.useSlimeEnchantFire( hero, lv );	break;
			case SLIME_ENCHANT_ICE:		MobFormSkillFuncs.useSlimeEnchantIce( hero, lv );	break;
			case KING_GOLDEN_TEAM:	MobFormSkillFuncs.useKingGoldenTeam( hero, lv );	break;
			case KING_FETID_RAT:	MobFormSkillFuncs.useKingFetidRat( hero, lv );		break;
			//骷髅（2026-10-15 新怪 · 低阶池）
			case SKELETON_SKY:		MobFormSkillFuncs.useSkySplitting( hero, lv );	break;
			case DRAVEN:			MobFormSkillFuncs.useDraven( hero, lv );		break;
			//矮人武僧（2026-10-15 新怪 · 高阶池）
			case MONK_CHARGED_PUNCH:	MobFormSkillFuncs.useMonkChargedPunch( hero, lv );	break;
			case MONK_FLYING_KICK:		MobFormSkillFuncs.useMonkFlyingKick( hero, lv );	break;
			case MONK_SKY_KICK:			MobFormSkillFuncs.useMonkSkyKick( hero, lv );		break;
			//黑暗骑士兽人（2026-10-18 新怪 · 高阶池）
			case DARK_SOUL:				MobFormSkillFuncs.useDarkSoul( hero, lv );		break;
			case DARK_PATH:				MobFormSkillFuncs.useDarkPath( hero, lv );		break;
			case BLOOD_SLASH:			MobFormSkillFuncs.useBloodSlash( hero, lv );	break;
			//冰霜史莱姆（2026-10-19 新怪 · 低级池）
			case FROST_ICE_ICE_ICE:		MobFormSkillFuncs.useFrostIceIceIce( hero, lv );	break;
			case FROST_FROST_PATH:		MobFormSkillFuncs.useFrostPath( hero, lv );		break;
			//雪山大脚怪（2026-10-19 新怪 · 高级池）
			case BIGFOOT_SMASH:			MobFormSkillFuncs.useBigfootSmash( hero, lv );	break;
			case BIGFOOT_ANTARCTIC_SLASH:	MobFormSkillFuncs.useBigfootAntarcticSlash( hero, lv );	break;
			//蛇王（2026-10-25 新怪 · 中级池）
			case SNAKE_SPIT_FANG:		MobFormSkillFuncs.useSpitFang( hero, lv );	break;
			case SNAKE_CONFUSE_EYE:		MobFormSkillFuncs.useConfuseEye( hero, lv );	break;
			case SNAKE_MOLT:			MobFormSkillFuncs.useMolt( hero, lv );		break;
			//巨钳螃蟹（2026-10-26 新怪 · 中级池）
			case CRAB_CLAMP:			MobFormSkillFuncs.useClamp( hero, lv );	break;
			//开拓者机器人（2026-11-15 新怪 · 中级池）
			case PIONEER_RECYCLE:		MobFormSkillFuncs.useRecycleArmor( hero, lv );	break;
			case PIONEER_SUPPORT_BOMB:	MobFormSkillFuncs.useSupportBomb( hero, lv );	break;
			case PIONEER_DOME_SHIELD:	MobFormSkillFuncs.useDomeShield( hero, lv );		break;
			case PIONEER_PATHFINDER:	MobFormSkillFuncs.usePathfinder( hero, lv );		break;
			//吸血蝙蝠（2026-11-16 新怪 · 中级池）
			case VAMPIRE_SUPERSONIC:	MobFormSkillFuncs.useSupersonicFlight( hero, lv );	break;
			case VAMPIRE_BAT_SUPPORT:	MobFormSkillFuncs.useVampireBatSupport( hero, lv );	break;
			case VAMPIRE_SONIC_ATTACK:	MobFormSkillFuncs.useSonicAttack( hero, lv );		break;
			//蕴魔机器人（2026-12-01 新怪 · 中级池）
			case ROBOT_BOMBARD:			MobFormSkillFuncs.useRobotBombard( hero, lv );		break;
			case ROBOT_MAGIC_DRAIN:		MobFormSkillFuncs.useMagicDrain( hero, lv );		break;
			case ROBOT_PORTAL:			MobFormSkillFuncs.useRobotPortal( hero, lv );		break;
			//矿洞蜘蛛（2026-12-01 新怪 · 中级池）
			case SPIDER_SPIT:			MobFormSkillFuncs.useSpiderSpit( hero, lv );		break;
			case SPIDER_WEB_PATH:		MobFormSkillFuncs.useSpiderWebPath( hero, lv );		break;
			//普奇 / 天堂制造（2026-12-19 高阶成就解锁）
			case PUCCI_GRAVITY:			MobFormSkillFuncs.usePucciGravity( hero, lv );		break;
			case PUCCI_WEIGHT_REV:		MobFormSkillFuncs.usePucciWeightRev( hero, lv );	break;
			case PUCCI_METEOR:			MobFormSkillFuncs.usePucciMeteor( hero, lv );		break;
			default:
				GLog.w( talent.cnName + "：该天赋不是主动技能" );
				break;
		}
	}

	// ================================================================================================
	// ==================== 补全批次入口（T15~T19 共24项天赋；各分组区块由子任务实现） ====================
	// 说明：以下入口由核心文件（Hero/Mob/Regeneration/MobFormTracker/MobFormHooks）统一调用，
	//       硬门槛由各实现内部经 levelOf 自校验；未点/非本形态/非本挑战一律返回无影响默认值。
	// ================================================================================================

	// ———————— T15-A 区块：鼠守卫 + 蝇群 ————————

	// ———— 鼠守卫·防守转化 ————

	/** 防守转化累计键（格挡量持续累积；盾牌破碎时每满5点结算一份护盾）。 */
	private static final String KEY_GUARD_ABSORB = "guardConvertAbsorb";

	/** 鼠守卫·防守转化：盾牌实际格挡伤害时调用（absorbed>0；仅累积，护盾在盾破时统一发放）。 */
	public static void onShieldAbsorb( Hero hero, int absorbed ){
		if (hero == null || absorbed <= 0){
			return;
		}
		int lv = levelOf( hero, MobTalent.GUARD_CONVERT );
		if (lv <= 0){
			return;
		}
		MobFormTracker.addCounter( hero, KEY_GUARD_ABSORB, absorbed );
	}

	/**
	 * 鼠守卫·防守转化：盾牌破碎时结算（用户口径：效果改为盾牌破碎后提供，护盾累积）。
	 * 每 5 点累计格挡发放一份护盾（2 + 血量低于一半时 +1/+3，持续12回合）；不足5点的余量保留，累积到下次破碎。
	 */
	public static void onShieldBreak( Hero hero ){
		if (hero == null){
			return;
		}
		int lv = levelOf( hero, MobTalent.GUARD_CONVERT );
		if (lv <= 0){
			return;
		}
		int acc = MobFormTracker.counter( hero, KEY_GUARD_ABSORB );
		int shares = acc / 5;
		if (shares <= 0){
			return;
		}
		acc -= shares * 5;
		MobFormTracker.setCounter( hero, KEY_GUARD_ABSORB, acc );
		while (shares-- > 0){
			//护盾 = 2 +（血量低于一半时 +1/+3）
			int shield = 2 + ((hero.HP * 2 < hero.HT) ? (lv >= 2 ? 3 : 1) : 0);
			ConvertShield sb = Buff.affect( hero, ConvertShield.class );
			if (sb != null){
				int before = sb.shielding();
				sb.arm( 12 );
				sb.incShield( shield );
				shield = sb.shielding() - before;	//飘字显示实际生效值（含治疗护盾词条增幅）
			}
			if (hero.sprite != null){
				hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, "+" + shield, FloatingText.SHIELDING );
			}
		}
	}

	/** 鼠守卫·强化盾牌：盾池上限加值（+5/+10；未点=0）。 */
	public static int guardShieldBonus( Hero hero ){
		int lv = levelOf( hero, MobTalent.GUARD_SHIELD );
		return lv >= 2 ? 10 : (lv == 1 ? 5 : 0);
	}

	/** 鼠守卫·矛类专精：当前武器名含"矛"时返回本次额外伤害（1~3/2~4）；否则0。 */
	public static int spearFlatBonus( Hero hero ){
		if (hero == null || hero.belongings == null){
			return 0;
		}
		return spearFlatBonus( hero, hero.belongings.attackingWeapon() );
	}

	/**
	 * 鼠守卫·矛类专精（指定武器口径）：结算/描述一律用**实际参与本次攻击的武器**判定，
	 * 不能回落到 attackingWeapon()——投掷武器的伤害可能在精灵回调里异步结算，
	 * 那时 thrownWeapon 已清空，回落读到的会是装备槽主剑，导致竹矛等投掷矛吃不到加成（2026-11-03 玩家报）。
	 */
	public static int spearFlatBonus( Hero hero, Item weapon ){
		if (hero == null || hero.belongings == null){
			return 0;
		}
		int lv = levelOf( hero, MobTalent.GUARD_SPEAR );
		if (lv <= 0){
			return 0;
		}
		if (weapon == null){
			return 0;
		}
		//武器显示名（Item.name() 为本地化名）含"矛"才生效；英文环境补 "spear" 兜底（先做中文版，英文兼容）
		String name = weapon.name();
		if (name == null || (!name.contains( "矛" ) && !name.toLowerCase().contains( "spear" ))){
			return 0;
		}
		return (lv >= 2) ? Random.NormalIntRange( 2, 4 ) : Random.NormalIntRange( 1, 3 );
	}

	// ———— 蝇群·快速飞行 ————

	/** 蝇群·快速飞行：脱战后的移速乘区（1/1.5/2）；无=1。 */
	public static float swarmFlightSpeedMultiplier( Hero hero ){
		if (hero == null){
			return 1f;
		}
		int lv = levelOf( hero, MobTalent.SWARM_FLIGHT );
		if (lv <= 0){
			return 1f;
		}
		int need = (lv >= 2) ? 3 : 4;
		if (MobFormTracker.sinceCombatOf( hero ) < need){
			return 1f;
		}
		return (lv >= 2) ? 2f : 1.5f;
	}

	// ———— 蝇群·急速闪避（主动技能，实现在 MobFormSkillFuncs.useSwarmDodge） ————

	/** 蝇群·急速闪避：虚影状态是否生效（主动技，3回合）。 */
	public static boolean inSwarmShadow( Hero hero ){
		return hero != null
				&& levelOf( hero, MobTalent.SWARM_DODGE ) > 0
				&& hero.buff( ShadowDodge.class ) != null;
	}

	/** 蝇群·急速闪避：虚影期间闪避乘区（×1.8/×2.5）；无=1。 */
	public static float swarmShadowDodgeMultiplier( Hero hero ){
		if (!inSwarmShadow( hero )){
			return 1f;
		}
		return (levelOf( hero, MobTalent.SWARM_DODGE ) >= 2) ? 2.5f : 1.8f;
	}

	/** 蝇群·急速闪避：虚影期间禁止近战攻击（投掷武器/法杖不受限）。 */
	public static boolean blocksMeleeAttack( Hero hero ){
		if (!inSwarmShadow( hero )){
			return false;
		}
		//投掷武器不受限；法杖不是近战武器，本就不经此判定
		if (hero.belongings != null
				&& hero.belongings.attackingWeapon()
						instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon){
			return false;
		}
		return true;
	}

	// ———— 蝇群·分裂 ————

	/** 蝇群·分裂：受到1次攻击伤害（effectiveDamage>0）时调用，生成复制体（上限4）。 */
	public static void onHeroDamagedSwarm( Hero hero, int dmg, Object src ){
		if (hero == null || dmg <= 0 || Dungeon.level == null){
			return;
		}
		int lv = levelOf( hero, MobTalent.SWARM_SPLIT );
		if (lv <= 0){
			return;
		}
		//仅敌方角色造成的攻击伤害触发
		if (!(src instanceof Char) || ((Char) src).alignment != Char.Alignment.ENEMY){
			return;
		}
		if (hero.pos < 0 || hero.pos >= Dungeon.level.length()){
			return;
		}
		//上限4：统计场上存活的复制体
		int count = 0;
		for (Char ch : Actor.chars()){
			if (ch instanceof MobSwarmClone && ch.isAlive()){
				count++;
			}
		}
		if (count >= 4){
			return;
		}
		//自身8邻格中的空格（不含障碍/危险格）
		ArrayList<Integer> candidates = new ArrayList<>();
		for (int n : com.watabou.utils.PathFinder.NEIGHBOURS8){
			int p = hero.pos + n;
			if (p < 0 || p >= Dungeon.level.length() || Dungeon.level.distance( hero.pos, p ) != 1){
				continue;
			}
			if (Actor.findChar( p ) != null
					|| !Dungeon.level.passable[p] || Dungeon.level.solid[p] || Dungeon.level.avoid[p]){
				continue;
			}
			candidates.add( p );
		}
		if (candidates.isEmpty()){
			return;
		}

		int cell = Random.element( candidates );
		MobSwarmClone clone = new MobSwarmClone();
		//继承自身当前生命值；攻击力快照 50%/70%；持续 8/12 回合
		clone.HP = clone.HT = Math.max( 1, hero.HP );
		clone.attackPower = Math.max( 1, Math.round( hero.damageRoll() * (lv >= 2 ? 0.7f : 0.5f) ) );
		clone.turnsLeft = (lv >= 2) ? 12 : 8;
		clone.state = clone.HUNTING;
		//与召唤鼠同口径：屏蔽升华挑战的增幅
		Buff.affect( clone, AscensionChallenge.AscensionBuffBlocker.class );
		//玩家口径 2026-10-14：分裂即"从本体分出去"——复制体继承英雄当前的原版BUFF
		//（正面负面均继承；天赋/mod自定义状态不继承）。该机制不写入天赋描述文本。
		inheritSwarmCloneBuffs( hero, clone );
		GameScene.add( clone );
		ScrollOfTeleportation.appear( clone, cell );
	}

	// ———— 蝇群·分裂：复制体继承英雄的原版BUFF ————

	/**
	 * 可被分裂复制体继承的"原版SPD"BUFF白名单（正负面均含；玩家口径 2026-10-14）。
	 * 白名单之外一律不继承：mod自定义状态（领域/词条/职业/天赋状态/系统tracker）、
	 * 英雄专属系统状态（饥饿/物品栏/视野/充能/职业与武器机制状态）、
	 * 敌对专属状态（狂乱Amok/恐惧升级Dread）、以及无公开剩余值接口的腐蚀Corrosion
	 * （原样附加会是0伤害空图标，无法按剩余值复制，直接排除）。
	 */
	private static final HashSet<Class<? extends Buff>> SWARM_CLONE_INHERIT_BUFFS = new HashSet<>( Arrays.asList(
			//—— 正面 ——
			Adrenaline.class, AdrenalineSurge.class, ArcaneArmor.class, Barkskin.class, Barrier.class, Bless.class,
			BlobImmunity.class, GreaterHaste.class, Haste.class, Invisibility.class, Invulnerability.class,
			Levitation.class, WellFed.class,
			//—— 负面 ——
			Blindness.class, Bleeding.class, Burning.class, Charm.class, Chill.class, Cripple.class, Doom.class,
			Drowsy.class, Frost.class, Hex.class, MagicalSleep.class, Ooze.class, Paralysis.class, Poison.class,
			Roots.class, Sleep.class, Slow.class, Terror.class, Vertigo.class, Vulnerable.class, Weakness.class
	) );

	/** 把英雄当前的原版BUFF（白名单内）复制到分裂复制体上（生成瞬间快照）。 */
	private static void inheritSwarmCloneBuffs( Hero hero, MobSwarmClone clone ){
		if (hero == null || clone == null){
			return;
		}
		for (Buff b : hero.buffs()){
			if (b != null && SWARM_CLONE_INHERIT_BUFFS.contains( b.getClass() )){
				inheritSwarmCloneBuff( clone, b );
			}
		}
	}

	/**
	 * 单个BUFF的继承规则：
	 * - 燃烧：重燃（reignite，原版蝇群分裂同款）；中毒：按剩余回合复制；流血：按当前强度复制；
	 * - 魅惑/恐惧：连"施放者引用"（object）一起复制，保证行为正确；
	 * - FlavourBuff 计时状态（虚弱/易伤/目盲/减速/麻痹/失眠/缓速/冰寒等）：精确继承剩余回合数；
	 * - 其余自带内部计时的状态（树皮/饱腹/护盾/法甲/超疾速/肾上腺激增/厄运/黏液/魔法睡眠）：原样附加。
	 */
	private static void inheritSwarmCloneBuff( MobSwarmClone clone, Buff src ){
		Class<? extends Buff> cls = src.getClass();
		if (cls == Burning.class){
			Buff.affect( clone, Burning.class ).reignite( clone );
			return;
		}
		if (cls == Poison.class){
			float left = ((Poison) src).left();
			if (left >= 1f){
				Buff.affect( clone, Poison.class ).set( left );
			}
			return;
		}
		if (cls == Bleeding.class){
			float level = ((Bleeding) src).level();
			if (level >= 1f){
				Buff.affect( clone, Bleeding.class ).set( level );
			}
			return;
		}
		if (cls == Charm.class || cls == Terror.class){
			float remain = ((FlavourBuff) src).cooldown();
			if (remain > 0f){
				FlavourBuff dst = (FlavourBuff) Buff.affect( clone, cls );
				if (src instanceof Charm){
					((Charm) dst).object = ((Charm) src).object;
				} else {
					((Terror) dst).object = ((Terror) src).object;
				}
				dst.reduceCooldownBy( -remain );
			}
			return;
		}
		if (src instanceof FlavourBuff){
			float remain = ((FlavourBuff) src).cooldown();
			if (remain > 0f){
				((FlavourBuff) Buff.affect( clone, cls )).reduceCooldownBy( -remain );
			}
			return;
		}
		//无外部计时、自带内部计时的原版状态：原样附加
		Buff.affect( clone, cls );
	}

	// ———— 蝇群·露珠拾取 ————

	/** 蝇群·露珠拾取：英雄移动一格后调用（踏平脚下草丛 + 自动拾取露珠）。 */
	public static void onHeroMovedSwarm( Hero hero, int cell, boolean travelling ){
		if (hero == null || !travelling || Dungeon.level == null){
			return;
		}
		if (cell < 0 || cell >= Dungeon.level.length()){
			return;
		}
		if (levelOf( hero, MobTalent.SWARM_DEW ) <= 0){
			return;
		}
		//① 踏平脚下高草（复用原版踩草：判定/掉落/粒子与手动踩踏完全一致）
		if (Dungeon.level.map[cell] == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.HIGH_GRASS){
			com.shatteredpixel.shatteredpixeldungeon.levels.features.HighGrass.trample( Dungeon.level, cell );
		}
		//② 自动拾取该格露珠（遍历快照，避免边遍历边改堆）
		com.shatteredpixel.shatteredpixeldungeon.items.Heap heap = Dungeon.level.heaps.get( cell );
		if (heap == null){
			return;
		}
		for (Item item : new ArrayList<>( heap.items )){
			if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop){
				autoPickDew( hero, heap, (com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop) item, cell );
			}
		}
	}

	/**
	 * 自动拾取一颗露珠：复刻 Dewdrop.doPickUp 的收集/消耗分支（水袋未满 → 入袋；
	 * 否则 → 回血/护盾），成功后从堆中移除（成功路径与手动拾取完全一致）。
	 * 与手动拾取唯一差异：不调用 hero.spendAndNext(pickupDelay())——本钩子位于 Hero.move
	 * 的移动流程中，额外过回合会打乱移动计时，故自动拾取不额外占回合。
	 */
	private static void autoPickDew( Hero hero, com.shatteredpixel.shatteredpixeldungeon.items.Heap heap,
			com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop dew, int cell ){
		if (hero.belongings == null){
			return;
		}
		com.shatteredpixel.shatteredpixeldungeon.journal.Catalog.setSeen(
				com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop.class );
		com.shatteredpixel.shatteredpixeldungeon.Statistics.itemTypesDiscovered.add(
				com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop.class );

		com.shatteredpixel.shatteredpixeldungeon.items.Waterskin flask =
				hero.belongings.getItem( com.shatteredpixel.shatteredpixeldungeon.items.Waterskin.class );
		if (flask != null && !flask.isFull()){
			flask.collectDew( dew );
			GameScene.pickUp( dew, cell );
		} else {
			int terr = Dungeon.level.map[cell];
			boolean force = terr == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.ENTRANCE
					|| terr == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.ENTRANCE_SP
					|| terr == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EXIT
					|| terr == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.UNLOCKED_EXIT;
			//满血且无护盾可吃时 consumeDew 返回 false → 收不进，保留原地
			if (!com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop.consumeDew( 1, hero, force )){
				return;
			}
			com.shatteredpixel.shatteredpixeldungeon.journal.Catalog.countUse(
					com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop.class );
		}

		com.watabou.noosa.audio.Sample.INSTANCE.play(
				com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.DEWDROP );
		//从堆中移除（Heap.remove 为空时自动销毁堆）
		heap.remove( dew );
	}

	// ———— T15-A 嵌套状态（限时护盾 / 虚影） ————

	/** 鼠守卫·防守转化护盾：限时护盾（12回合），到期后剩余护盾一并消失。 */
	public static class ConvertShield extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff {

		private int turnsLeft = 12;

		{
			type = buffType.POSITIVE;
		}

		/** 刷新/设置持续回合（重复触发时重置为满）。 */
		public void arm( int turns ){
			turnsLeft = turns;
		}

		/** 图标名（避免缺文本回退到 NO TEXT FOUND）。 */
		@Override
		public String name(){
			return "转化护盾";
		}

		/** 图标（护盾类，Buff 栏可见剩余回合）。 */
		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.ARMOR;
		}

		/** 护盾视觉（与 Barrier 同口径：盾牌精灵状态）。 */
		@Override
		public void fx( boolean on ){
			if (target == null || target.sprite == null){
				return;
			}
			if (on){
				target.sprite.add( CharSprite.State.SHIELDED );
			} else if (target.buff( com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking.BlockBuff.class ) == null){
				target.sprite.remove( CharSprite.State.SHIELDED );
			}
		}

		/** 说明（图标详情窗 WndInfoBuff 展示）。 */
		@Override
		public String desc(){
			return "防守转化：盾牌破碎时按格挡累计获得的护盾，剩余 " + Math.max( 0, turnsLeft ) + " 回合。";
		}

		@Override
		public boolean act(){
			turnsLeft--;
			if (turnsLeft <= 0){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		private static final String TURNS_LEFT = "turnsLeft";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( TURNS_LEFT, turnsLeft );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
			super.restoreFromBundle( bundle );
			turnsLeft = bundle.getInt( TURNS_LEFT );
		}
	}

	/** 蝇群·急速闪避虚影状态（3回合；到期自动解除）。 */
	public static class ShadowDodge
			extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff {

		{
			type = buffType.POSITIVE;
		}

		@Override
		public String toString(){
			return "急速闪避";
		}

		/** 图标名（避免缺文本回退到 NO TEXT FOUND）。 */
		@Override
		public String name(){
			return "虚影";
		}

		/** 图标（虚影=阴影类，Buff 栏可见剩余回合）。 */
		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.SHADOWS;
		}

		/** 说明（图标详情窗 WndInfoBuff 展示）。 */
		@Override
		public String desc(){
			return "急速闪避：闪避大幅提升，但期间无法使用近战攻击（剩余 " + dispTurns() + " 回合）。";
		}
	}

	// ———————— T16-B 区块：螃蟹 + 史莱姆 ————————

	/**
	 * 蟹钳攻击（螃蟹·蟹钳攻击 / 寄居蟹·蟹钳攻击共用）：第二次攻击的伤害与攻击特效系数（0.3/0.5）；
	 * 无 = 0（不触发双段）。攻击特效的缩放由 Char.attackProcScale 统一处理（附魔概率/词条/命中钩子）。
	 */
	public static float crabClawSecondHitPct( Hero hero ){
		int lv = levelOf( hero, MobTalent.CRAB_CLAW );
		if (lv <= 0){
			lv = levelOf( hero, MobTalent.HERMIT_CLAW );
		}
		if (lv <= 0){
			return 0f;
		}
		//+1：第二次攻击只造成30%伤害和30%攻击特效；+2：50%
		return (lv >= 2) ? 0.5f : 0.3f;
	}

	/** 蟹·坚硬外壳：当前防御加成（供 Hero.drRoll 读取；无=0）。 */
	public static int crabShellDefense( Hero hero ){
		//硬门槛：仅在螃蟹形态且已点该天赋时生效（未变形/换形态后残余 Buff 一律不计）
		if (hero == null || levelOf( hero, MobTalent.CRAB_SHELL ) <= 0){
			return 0;
		}
		MobShellBuff shell = hero.buff( MobShellBuff.class );
		return shell == null ? 0 : shell.bonus;
	}

	/** 蟹·露水汲取：英雄阵营击杀时调用（敌人处于水中→概率掉落露水）。 */
	public static void onKillCrabDew( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob, Object cause ){
		if (mob == null || Dungeon.level == null){
			return;
		}
		//词条挑战·镜像分裂：镜像复制体不算真实击杀（与夺魂同口径）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.isMirror( mob )){
			return;
		}
		//变怪物挑战·黄金老鼠守卫·击杀类天赋（凯旋 / 英勇号角；硬门槛在实现内）
		onHeroKillMobFormForms( mob );
		int lv = levelOf( Dungeon.hero, MobTalent.CRAB_DEW );
		if (lv <= 0){
			return;
		}
		//pos 范围校验（死亡位移/异常位置时越界）
		int pos = mob.pos;
		if (pos < 0 || pos >= Dungeon.level.length() || !Dungeon.level.water[pos]){
			return;
		}
		//+1：50%掉落露水；+2：再独立25%概率额外掉落1个
		if (Random.Float() < 0.5f){
			dropDewAt( pos );
		}
		if (lv >= 2 && Random.Float() < 0.25f){
			dropDewAt( pos );
		}
	}

	/** 史莱姆/粘咕·粘液：受到1次攻击伤害（effectiveDamage>0）时调用（概率十字喷射腐蚀）。 */
	public static void onHeroDamagedMucus( Hero hero, int dmg, Object src ){
		if (hero == null || Dungeon.level == null){
			return;
		}
		//仅"受到攻击伤害"：来源必须是敌方单位（非 Char 来源如陷阱/坠落不计）
		if (!(src instanceof Char) || ((Char) src).alignment != Char.Alignment.ENEMY){
			return;
		}
		//两形态互斥：最多一个 >0（各取自己档位概率）
		int slimeLv = levelOf( hero, MobTalent.SLIME_MUCUS );
		int gooLv = levelOf( hero, MobTalent.GOO_MUCUS );
		int lv = Math.max( slimeLv, gooLv );
		if (lv <= 0){
			return;
		}
		float chance;
		if (gooLv > 0){
			chance = (gooLv >= 2) ? 0.5f : 0.25f;	//粘咕 25%/50%
		} else {
			chance = (slimeLv >= 2) ? 0.25f : 0.15f;	//史莱姆 15%/25%
		}
		if (Random.Float() >= chance){
			return;
		}
		float turns = (lv >= 2) ? 8f : 4f;

		//十字范围：英雄的4个正交邻格（按坐标判定，避免行环绕）
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int x = hero.pos % w;
		int y = hero.pos / w;
		int[] neighbors = new int[4];
		int n = 0;
		if (x > 0){ neighbors[n++] = hero.pos - 1; }
		if (x < w - 1){ neighbors[n++] = hero.pos + 1; }
		if (y > 0){ neighbors[n++] = hero.pos - w; }
		if (y < h - 1){ neighbors[n++] = hero.pos + w; }

		for (int i = 0; i < n; i++){
			int cell = neighbors[i];
			if (cell < 0 || cell >= Dungeon.level.length()){
				continue;
			}
			//腐蚀色粒子：轻量一簇，不刷日志
			com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter.get( cell )
					.burst( com.shatteredpixel.shatteredpixeldungeon.effects.particles.CorrosionParticle.SPLASH, 3 );
			Char ch = Actor.findChar( cell );
			if (ch != null && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY){
				applyMobCorrosion( hero, ch, turns );
			}
		}
	}

	/** 史莱姆·格挡：受击平砍减免（1~3/1~5），仅物理伤害可格挡；返回减免后伤害（并保证 ≥0）。（入口在 Hero.damage） */
	public static int slimeBlockReduce( Hero hero, int dmg, Object src ){
		int lv = levelOf( hero, MobTalent.SLIME_BLOCK );
		if (lv <= 0 || dmg <= 0){
			return dmg;
		}
		//仅物理伤害可格挡：魔法/元素/持续伤害（DOT）/饥饿均不减免（与护甲破损同口径）
		if (!BreakableMail.isPhysicalDamageSource( src )){
			return dmg;
		}
		int reduce = Random.NormalIntRange( 1, (lv >= 2) ? 5 : 3 );
		return Math.max( 0, dmg - reduce );
	}

	/** 史莱姆·复生：血量低于50%时自然恢复效率乘数（1/1.5/2）；无=1。 */
	public static float slimeReviveRegenMultiplier( Hero hero ){
		int lv = levelOf( hero, MobTalent.SLIME_REVIVE );
		if (lv <= 0 || hero.HP * 2 >= hero.HT){
			return 1f;
		}
		//+1：+50%；+2：+100%
		return (lv >= 2) ? 2f : 1.5f;
	}

	/** 给敌人施加"你施加的腐蚀"（GOO·腐蚀强化>0 时改按敌人当前生命值百分比伤害）。 */
	public static void applyMobCorrosion( Hero hero, Char enemy, float turns ){
		if (hero == null || enemy == null || !enemy.isAlive() || !MobForm.isActive()){
			return;
		}
		//硬门槛：仅史莱姆/粘咕形态会施加"你施加的腐蚀"（其他形态/未变形一律零影响）
		MobKind kind = MobForm.currentKind( hero );
		if (kind != MobKind.SLIME && kind != MobKind.GOO){
			return;
		}
		if (levelOf( hero, MobTalent.GOO_ENHANCE ) > 0){
			//粘咕·腐蚀强化：按敌人当前生命值百分比持续掉血（BOSS 减半）
			MobFormCorrosion.apply( hero, enemy, turns );
		} else {
			//普通腐蚀：与腐蚀气体标准口径一致（Corrosion 默认初始伤害 1，随回合成长）
			Buff.affect( enemy, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion.class )
					.set( turns, 1 );
		}
	}

	// ———————— T17/T19-C 区块：粘咕 + 史莱姆王 ————————

	/** 愤怒天赋档位：按当前形态互斥取粘咕/史莱姆王（未变形/非本形态恒 0）。 */
	private static int angerLevel( Hero hero ){
		int lv = levelOf( hero, MobTalent.GOO_ANGER );
		return lv > 0 ? lv : levelOf( hero, MobTalent.KING_ANGER );
	}

	/** 粘液增生天赋档位：按当前形态互斥取粘咕/史莱姆王（未变形/非本形态恒 0）。 */
	private static int growthLevel( Hero hero ){
		int lv = levelOf( hero, MobTalent.GOO_GROWTH );
		return lv > 0 ? lv : levelOf( hero, MobTalent.KING_GROWTH );
	}

	/** 粘咕/史莱姆王·愤怒：血量低于50%时的攻速乘区（1.15/1.25）；无=1。 */
	public static float angerAttackSpeedMultiplier( Hero hero ){
		if (hero == null){
			return 1f;
		}
		//愤怒仅"血量低于50%期间"生效（实时判定，回血超过50%即解除）：HP*2 < HT
		int lv = angerLevel( hero );
		if (lv > 0 && hero.HP * 2 < hero.HT){
			return (lv >= 2) ? 1.25f : 1.15f;
		}
		return 1f;
	}

	/** 粘咕/史莱姆王·愤怒：砸击冷却（愤怒时减半）。base=原冷却。 */
	public static int angrySlamCooldown( Hero hero, int base ){
		if (hero == null){
			return base;
		}
		int lv = angerLevel( hero );
		if (lv > 0 && hero.HP * 2 < hero.HT){
			return Math.max( 1, base / 2 );
		}
		return base;
	}

	/** 史莱姆王·毒伤：免疫中毒。 */
	public static boolean kingPoisonImmune( Hero hero ){
		return levelOf( hero, MobTalent.KING_POISON ) > 0;
	}

	/** BOSS之心：最大生命加成（+10/+20）。 */
	public static int heartHTBonus( Hero hero ){
		int lv = levelOf( hero, MobTalent.GOO_HEART );
		if (lv <= 0){
			lv = levelOf( hero, MobTalent.KING_HEART );
		}
		if (lv <= 0){
			return 0;
		}
		return (lv >= 2) ? 20 : 10;
	}

	/** 腐蚀吞噬：临时最大生命加成（供 Hero.updateHT 读取）。 */
	public static int tempHTBonus( Hero hero ){
		if (hero == null){
			return 0;
		}
		MobTempHT b = hero.buff( MobTempHT.class );
		return b == null ? 0 : b.boost;
	}

	/** 粘咕/史莱姆王·周期结算（水之滋润回血 / 粘液增生绿露珠时效与生成检查）。 */
	public static void onTrackerTickGoo( Hero hero ){
		if (hero == null || !MobForm.isActive() || Dungeon.level == null){
			return;
		}

		//—— 水之滋润：在水上且饱食度>50%（饥饿度 < 半饱阈值 STARVING*0.5）时每 6/4 回合恢复 1 血 ——
		int water = levelOf( hero, MobTalent.GOO_WATER );
		if (water > 0 && hero.pos >= 0 && hero.pos < Dungeon.level.length()
				&& Dungeon.level.water[hero.pos]){
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger hunger =
					hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger.class );
			//饥饿度 level 私有：用公开 hunger()（ceil(level)）与 STARVING 半值比较
			boolean fed = (hunger == null)
					|| hunger.hunger() < com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger.STARVING * 0.5f;
			if (fed){
				int every = (water >= 2) ? 4 : 6;
				int tick = MobFormTracker.addCounter( hero, "gooWaterTick", 1 );
				if (tick >= every){
					MobFormTracker.setCounter( hero, "gooWaterTick", 0 );
					if (hero.HP < hero.HT){
						hero.HP++;
						if (hero.sprite != null){
							hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, "1", FloatingText.HEALING );
						}
					}
				}
			}
		}

		//—— 粘液增生：扫描当前层的堆，推进绿露珠计时并清理（到期50回合 / 敌人3×3范围） ——
		java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.items.Heap> heaps =
				new java.util.ArrayList<>( Dungeon.level.heaps.valueList() );
		for (com.shatteredpixel.shatteredpixeldungeon.items.Heap heap : heaps){
			for (Item item : heap.items.toArray( new Item[0] )){
				if (!(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.mobform.MobGreenDew)){
					continue;
				}
				com.shatteredpixel.shatteredpixeldungeon.items.mobform.MobGreenDew dew =
						(com.shatteredpixel.shatteredpixeldungeon.items.mobform.MobGreenDew) item;
				dew.age++;
				boolean expired = dew.age >= 50;
				boolean enemyNear = false;
				if (!expired){
					for (Char ch : Actor.chars()){
						if (ch != null && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY
								&& Dungeon.level.distance( heap.pos, ch.pos ) <= 1){
							enemyNear = true;
							break;
						}
					}
				}
				if (expired || enemyNear){
					//单件移除（勿整堆清除，防误伤同格其他物品；堆可能已被前一次移除销毁，先存在性校验）
					if (heap.items.contains( dew )){
						heap.remove( dew );
					}
					GLog.i( "绿露珠消失了" );
				}
			}
		}
	}

	/** 粘咕/史莱姆王·受击结算（愤怒进入提示 / 粘液增生损失血量累计）。 */
	public static void onHeroDamagedGoo( Hero hero, int dmg, Object src ){
		if (hero == null || dmg <= 0 || !MobForm.isActive()){
			return;
		}

		//—— 愤怒：首次跌破50%时提示一次（效果本身实时判定，此处仅避免重复刷屏） ——
		if (angerLevel( hero ) > 0){
			boolean below = hero.HP * 2 < hero.HT;
			boolean was = MobFormTracker.counter( hero, "gooAngerOn" ) > 0;
			if (below && !was){
				MobFormTracker.setCounter( hero, "gooAngerOn", 1 );
				GLog.w( "你陷入了愤怒！攻速提升、砸击冷却减半" );
			} else if (!below && was){
				MobFormTracker.setCounter( hero, "gooAngerOn", 0 );
			}
		}
		//愤怒提示计数兜底复位：回血超过50%（无受伤事件）时清零，保证下一次跌破能再次提示
		if (MobFormTracker.counter( hero, "gooAngerOn" ) > 0 && hero.HP * 2 >= hero.HT){
			MobFormTracker.setCounter( hero, "gooAngerOn", 0 );
		}

		//—— 粘液增生：累计损失血量，每满一个阈值生成 1 个绿露珠（大伤害可分多次跨越） ——
		int lv = growthLevel( hero );
		if (lv > 0){
			int threshold = Math.max( 1, Math.round( hero.HT * (lv >= 2 ? 0.12f : 0.15f) ) );
			int acc = MobFormTracker.addCounter( hero, "gooGrowthAccum", dmg );
			while (acc >= threshold){
				acc -= threshold;
				spawnGreenDew( hero, (lv >= 2) ? 7 : 5 );
			}
			MobFormTracker.setCounter( hero, "gooGrowthAccum", acc );
		}
	}

	/** 生成 1 个绿露珠：英雄 25 格（Chebyshev）内随机可行走格；随机尝试若干次，失败放弃本次。 */
	private static void spawnGreenDew( Hero hero, int pct ){
		if (hero == null || Dungeon.level == null || hero.pos < 0
				|| hero.pos >= Dungeon.level.length()){
			return;
		}
		int cell = -1;
		for (int i = 0; i < 60; i++){
			int c = Random.Int( Dungeon.level.length() );
			if (Dungeon.level.insideMap( c )
					&& Dungeon.level.distance( hero.pos, c ) <= 25
					&& Dungeon.level.passable[c] && !Dungeon.level.solid[c]){
				cell = c;
				break;
			}
		}
		if (cell == -1){
			return;
		}
		com.shatteredpixel.shatteredpixeldungeon.items.mobform.MobGreenDew dew =
				new com.shatteredpixel.shatteredpixeldungeon.items.mobform.MobGreenDew();
		dew.pct = pct;
		com.shatteredpixel.shatteredpixeldungeon.items.Heap heap = Dungeon.level.drop( dew, cell );
		if (heap != null && heap.sprite != null){
			heap.sprite.drop();
		}
		GLog.i( "附近生成了一片绿露珠" );
	}

	/** 腐蚀吞噬：英雄阵营击杀时调用（敌人带腐蚀/死于腐蚀→临时最大生命）。 */
	public static void onKillGooDevour( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob, Object cause ){
		Hero hero = Dungeon.hero;
		if (hero == null || mob == null){
			return;
		}
		//词条挑战·镜像分裂：镜像复制体不算真实击杀（与夺魂同口径）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.isMirror( mob )){
			return;
		}
		int lv = levelOf( hero, MobTalent.GOO_DEVOUR );
		if (lv <= 0){
			return;
		}
		//带腐蚀（普通版或腐蚀强化版；Char.buff 为精确类匹配，子类需显式列出）或本次击杀的伤害来源就是腐蚀
		boolean corroded = mob.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion.class ) != null
				|| mob.buff( MobFormCorrosion.class ) != null
				|| cause instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion;
		if (!corroded){
			return;
		}
		//叠加语义：boost 累加；持续时间刷新为最新（非延长）
		MobTempHT buff = Buff.affect( hero, MobTempHT.class );
		if (buff == null){
			return;
		}
		buff.boost += (lv >= 2) ? 4 : 3;
		buff.left = (lv >= 2) ? 24f : 12f;
		hero.updateHT( true );
		GLog.i( "腐蚀吞噬：临时最大生命 +" + buff.boost + "（" + (int)buff.left + " 回合）" );
	}

	/**
	 * 腐蚀吞噬·"敌人死于腐蚀"支路：由 Mob.die 在英雄阵营白名单**之外**调用（腐蚀 DoT 致死不进白名单）。
	 * 仅当死因为腐蚀时结算（转交 onKillGooDevour），因此与白名单内的调用不会重复发放。
	 */
	public static void onKillGooDevourByCorrosion( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob, Object cause ){
		if (!(cause instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion)){
			return;
		}
		onKillGooDevour( mob, cause );
	}

	/**
	 * 腐蚀吞噬·临时最大生命 Buff：boost 经 MobFormHooks.baseHT（→ tempHTBonus）挂入 Hero.updateHT；
	 * 到期/移除时随本 Buff 一并回落。叠加：boost 累加、持续时间刷新为最新。
	 */
	public static class MobTempHT extends Buff {

		/** 临时最大生命加成（叠加累加）。 */
		public int boost = 0;
		/** 剩余回合（刷新为最新）。 */
		public float left = 12f;

		{
			type = buffType.POSITIVE;
		}

		@Override
		public boolean act(){
			left--;
			if (left <= 0f){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public void detach(){
			super.detach();
			//boost 随本 Buff 失效，重算最大生命回落
			if (Dungeon.hero != null){
				Dungeon.hero.updateHT( false );
			}
		}

		@Override
		public String toString(){
			return "腐蚀吞噬";
		}

		@Override
		public String name(){
			return toString();
		}

		/** 图标（临时最大生命=心形，Buff 栏可见剩余回合）。 */
		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.HEART;
		}

		@Override
		public String desc(){
			return "腐蚀吞噬：暂时提升最大生命 " + boost + " 点，剩余 " + (int)Math.ceil( left ) + " 回合。";
		}

		private static final String BOOST = "boost";
		private static final String LEFT  = "left";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( BOOST, boost );
			bundle.put( LEFT, left );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
			super.restoreFromBundle( bundle );
			boost = bundle.getInt( BOOST );
			left = bundle.getFloat( LEFT );
		}
	}

	// ———————— 周期结算（蟹 / 史莱姆） ————————

	/** 蟹·坚硬外壳周期计时（每80回合获得1~2/1~4点防御持续40回合）。 */
	public static void onTrackerTickCrab( Hero hero ){
		if (hero == null){
			return;
		}
		int lv = levelOf( hero, MobTalent.CRAB_SHELL );
		if (lv <= 0){
			return;
		}
		//每回合累计，满80回合发放一次（计数随存档持久）
		int timer = MobFormTracker.addCounter( hero, "crabShellTimer", 1 );
		if (timer >= 80){
			MobFormTracker.setCounter( hero, "crabShellTimer", 0 );
			//+1：1~2点；+2：1~4点
			int bonus = Random.NormalIntRange( 1, (lv >= 2) ? 4 : 2 );
			MobShellBuff shell = Buff.affect( hero, MobShellBuff.class, 40f );
			shell.bonus = bonus;
			GLog.p( "坚硬外壳：获得 " + bonus + " 点防御（持续 40 回合）" );
		}
	}

	/** 史莱姆·复生+2：每8回合额外恢复1点血量（血量低于50%时）。 */
	public static void onTrackerTickSlime( Hero hero ){
		if (hero == null){
			return;
		}
		int lv = levelOf( hero, MobTalent.SLIME_REVIVE );
		if (lv < 2 || hero.HP * 2 >= hero.HT){
			//仅 +2 档且血量低于50%时开始累计
			return;
		}
		int tick = MobFormTracker.addCounter( hero, "slimeReviveTick", 1 );
		if (tick >= 8){
			MobFormTracker.setCounter( hero, "slimeReviveTick", 0 );
			if (hero.HP < hero.HT){
				hero.HP++;
				if (hero.sprite != null){
					hero.sprite.showStatus( CharSprite.POSITIVE, "1" );
				}
			}
		}
	}

	/** 蟹·露水汲取掉落（参考 HighGrass 露水掉落写法；sprite 判空）。 */
	private static void dropDewAt( int cell ){
		if (Dungeon.level == null){
			return;
		}
		com.shatteredpixel.shatteredpixeldungeon.items.Heap heap = Dungeon.level
				.drop( new com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop(), cell );
		if (heap != null && heap.sprite != null){
			heap.sprite.drop();
		}
	}

	/**
	 * 蟹·坚硬外壳：周期获得的防御加成（持续 40 回合的时效 Buff）。
	 * 继承 FlavourBuff：由 Buff.affect(...,40f) 排程，到点自动 detach；期间 bonus 恒定。
	 */
	public static class MobShellBuff extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff {

		public int bonus = 0;

		{
			type = buffType.POSITIVE;
		}

		/** 图标名（避免缺文本回退到 NO TEXT FOUND）。 */
		@Override
		public String name(){
			return "坚硬外壳";
		}

		/** 图标（防御类，Buff 栏可见剩余回合）。 */
		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.ARMOR;
		}

		/** 说明（图标详情窗 WndInfoBuff 展示）。 */
		@Override
		public String desc(){
			return "坚硬外壳：防御 +" + bonus + "（剩余 " + dispTurns() + " 回合）。";
		}

		private static final String BONUS = "mobShellBonus";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( BONUS, bonus );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
			super.restoreFromBundle( bundle );
			bonus = bundle.getInt( BONUS );
		}
	}

	/**
	 * 粘咕·腐蚀强化：英雄施加的腐蚀（按敌人当前生命值百分比持续掉血，BOSS 减半）。
	 * 继承原版 Corrosion —— 使"腐蚀吞噬"的 mob.buff(Corrosion.class) 能命中本子类；
	 * 完全覆盖 act()/totalIncomingDMG()，不使用父类按固定值成长的逻辑。
	 */
	public static class MobFormCorrosion extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion {

		/** 剩余持续回合（自持，随存档持久）。 */
		private float mobLeftTurns = 0f;
		/** 每跳伤害占敌人当前生命值比例（BOSS 已减半）。 */
		private float mobPct = 0.05f;

		{
			type = buffType.NEGATIVE;
		}

		/** 静态施加：turns=持续回合；百分比由天赋档位决定（5%/8%），BOSS 减半。 */
		public static MobFormCorrosion apply( Hero hero, Char enemy, float turns ){
			if (enemy == null || !enemy.isAlive()){
				return null;
			}
			int lv = levelOf( hero, MobTalent.GOO_ENHANCE );
			float pct = (lv >= 2) ? 0.08f : 0.05f;
			if (Char.hasProp( enemy, Char.Property.BOSS )){
				pct /= 2f;
			}
			MobFormCorrosion c = Buff.affect( enemy, MobFormCorrosion.class );
			c.mobLeftTurns = Math.max( c.mobLeftTurns, turns );
			c.mobPct = pct;
			return c;
		}

		@Override
		public boolean act(){
			//目标丢失（理论上不可达）：直接结束，避免父类 detach() 解引用 target 空指针
			if (target == null){
				return true;
			}
			//目标已死 → 直接结束（不调用 super.act()）
			if (!target.isAlive()){
				detach();
				return true;
			}
			//每跳 = 当前生命值 × 百分比（至少 1 点）
			int dmg = Math.max( 1, Math.round( target.HP * mobPct ) );
			target.damage( dmg, this );
			spend( TICK );
			mobLeftTurns -= TICK;
			//持续到点或目标已死亡 → 结束
			if (mobLeftTurns <= 0f || target == null || !target.isAlive()){
				detach();
			} else {
				target.needsIncomingDOTUpdate = true;
			}
			return true;
		}

		@Override
		public int totalIncomingDMG(){
			//仅供血条"预计受到伤害"估算（当前生命值口径随掉血递减）
			if (target == null || !target.isAlive()){
				return 0;
			}
			int per = Math.max( 1, Math.round( target.HP * mobPct ) );
			return per * Math.max( 0, (int)Math.ceil( mobLeftTurns ) );
		}

		/** 图标名（避免继承 Corrosion 的"腐蚀"名导致语义偏差）。 */
		@Override
		public String name(){
			return "腐蚀强化";
		}

		/** 说明（图标详情窗 WndInfoBuff 展示；父类 desc 会误用私有 damage/left，须覆盖）。 */
		@Override
		public String desc(){
			return "腐蚀强化：每回合损失当前生命值的 " + Math.round( mobPct * 100f )
					+ "%（至少1点），剩余 " + (int)Math.ceil( mobLeftTurns ) + " 回合。";
		}

		/** 图标角标（百分比；父类会误用私有 damage 字段，须覆盖）。 */
		@Override
		public String iconTextDisplay(){
			return Math.round( mobPct * 100f ) + "%";
		}

		private static final String LEFT_TURNS = "mobLeftTurns";
		private static final String PCT		= "mobPct";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( LEFT_TURNS, mobLeftTurns );
			bundle.put( PCT, mobPct );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
			super.restoreFromBundle( bundle );
			if (bundle.contains( LEFT_TURNS )){
				mobLeftTurns = bundle.getFloat( LEFT_TURNS );
			}
			if (bundle.contains( PCT )){
				mobPct = bundle.getFloat( PCT );
			}
		}
	}

	// ———— 老鼠支援 ————

	private static void useRatSupport( Hero hero, int lv ){
		if (MobFormTracker.summonLeft( hero ) > 0){
			GLog.w( "老鼠支援：召唤仍在持续中" );
			return;
		}
		int cd = MobFormTracker.cooldownOf( hero, MobTalent.RAT_SUPPORT );
		if (cd > 0){
			GLog.w( "老鼠支援：冷却中（剩余 " + cd + " 回合）" );
			return;
		}

		//在自身2格内的空格召唤 3/4 只老鼠（与鼠化能力同口径：ALLY + HUNTING + 屏蔽升华增幅）
		ArrayList<Integer> spawnPoints = new ArrayList<>();
		for (int p = 0; p < Dungeon.level.length(); p++){
			if (Dungeon.level.distance( hero.pos, p ) <= 2
					&& Actor.findChar( p ) == null
					&& Dungeon.level.passable[p] && !Dungeon.level.solid[p] && !Dungeon.level.avoid[p]){
				spawnPoints.add( p );
			}
		}
		if (spawnPoints.isEmpty()){
			GLog.w( "老鼠支援：周围2格内没有可召唤的空格" );
			return;
		}

		int count = (lv >= 2) ? 4 : 3;
		int summoned = 0;
		while (summoned < count && !spawnPoints.isEmpty()){
			int index = Random.index( spawnPoints );
			//2026-10-14 修复：lv2（+2）召唤图鉴怪物"老鼠守卫"（RatGuardAlly 盟友版，带盾牌），
			//与天赋描述"召唤4只老鼠护卫"一致；lv1 仍为普通跟随鼠
			Mob rat = (lv >= 2) ? new MobAllyRatGuard() : new MobAllyRat();
			rat.state = rat.HUNTING;
			Buff.affect( rat, AscensionChallenge.AscensionBuffBlocker.class );
			GameScene.add( rat );
			ScrollOfTeleportation.appear( rat, spawnPoints.get( index ) );
			spawnPoints.remove( index );
			summoned++;
		}

		//持续时间到才会开始冷却（125/100）；计时由英雄侧追踪器统一管理
		MobFormTracker.startSummon( hero, (lv >= 2) ? 80 : 60, lv );
		GLog.p( "老鼠支援：召唤了 " + summoned + " 只" + ((lv >= 2) ? "老鼠守卫" : "老鼠") + "（持续 " + ((lv >= 2) ? 80 : 60) + " 回合）" );
	}

	/** 持续时间到：全体召唤鼠消散（无尸体无掉落）。 */
	public static void expireSummonedRats(){
		for (Char ch : Actor.chars()){
			if (ch instanceof MobAllyRat && ch.isAlive()){
				((MobAllyRat) ch).expire();
			} else if (ch instanceof MobAllyRatGuard && ch.isAlive()){
				((MobAllyRatGuard) ch).expire();
			}
		}
	}

	// ———— 双击指挥（GameScene 默认选格监听调用） ————

	private static float lastTapTime = -1f;
	private static int lastTapCell = -1;
	private static final float DOUBLE_TAP_INTERVAL = 0.4f;

	/**
	 * 双击任意格：双击召唤鼠所在格 → 进入选点模式，指挥其前往指定格子防守。
	 * 返回 true 表示本次点击已被接管（不走原有点按逻辑）。
	 */
	public static boolean onGridDoubleTap( Hero hero, int cell ){
		float now = Game.timeTotal;
		boolean doubleTap = (cell == lastTapCell) && (now - lastTapTime) <= DOUBLE_TAP_INTERVAL;
		lastTapCell = cell;
		lastTapTime = now;

		if (!doubleTap){
			return false;
		}
		lastTapCell = -1;
		lastTapTime = -1f;

		if (hero == null || !MobForm.isActive()){
			return false;
		}
		Char ch = Actor.findChar( cell );
		if (!(ch instanceof MobAllyRat || ch instanceof MobAllyRatGuard) || !ch.isAlive()){
			return false;
		}
		final DirectableAlly rat = (DirectableAlly) ch;

		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer target ){
				if (target == null || !rat.isAlive()){
					return;
				}
				if (target < 0 || target >= Dungeon.level.length()
						|| !Dungeon.level.passable[target] || Dungeon.level.solid[target]
						|| Dungeon.level.avoid[target]){
					GLog.w( "召唤鼠：无法驻守在那一格。" );
					return;
				}
				rat.defendPos( target );
				GLog.i( "召唤鼠：前往标记点防守。" );
			}

			@Override
			public String prompt(){
				return "选择一个格子让召唤鼠前往防守";
			}
		} );
		return true;
	}

	// ================================================================================================
	// ==================== 监狱守卫 / 寄居蟹（新增两怪物 · 2026-10-13） ====================
	// ================================================================================================

	// ———— 监狱守卫·贪婪进食 ————

	/** 监狱守卫·贪婪进食：食用食物只花费1回合（Food.eatingTime 调用）。 */
	public static boolean prisonQuickEat( Hero hero ){
		return levelOf( hero, MobTalent.PRISON_GLUTTONY ) > 0;
	}

	// ———— 技能/装备（武器专精 / 护甲精通） ————

	/** 监狱守卫·武器专精：武器鉴定速度倍率（1/1.75；Talent.itemIDSpeedFactor 调用）。 */
	public static float prisonWeaponIDSpeed( Hero hero ){
		return levelOf( hero, MobTalent.PRISON_WEAPONRY ) > 0 ? 1.75f : 1f;
	}

	/** 寄居蟹·护甲精通：护甲鉴定速度倍率（1/1.75；Talent.itemIDSpeedFactor 调用）。 */
	public static float hermitArmorIDSpeed( Hero hero ){
		return levelOf( hero, MobTalent.HERMIT_ARMOR ) > 0 ? 1.75f : 1f;
	}

	/** 装备即鉴定判定（Talent.onItemEquipped 调用；武器专精+2 → 武器 / 护甲精通+2 → 护甲）。 */
	public static boolean instantIdentifyOnEquip( Hero hero, Item item ){
		if (hero == null || item == null || !MobForm.isActive()){
			return false;
		}
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon){
			return levelOf( hero, MobTalent.PRISON_WEAPONRY ) >= 2;
		}
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor){
			return levelOf( hero, MobTalent.HERMIT_ARMOR ) >= 2;
		}
		return false;
	}

	// ———— 监狱守卫·被动（残废必中）/ 锁链鞭打必中 ————

	/** 变怪物挑战·近战强制命中（Char.hitRoll 调用）：监狱守卫对残废敌人 + 锁链鞭打层数期间。 */
	public static boolean mobFormMeleeForcedHit( Hero hero, Char defender ){
		if (hero == null || defender == null || !MobForm.isActive()){
			return false;
		}
		//仅近战（投掷/弓不算；玩家 2026-10-13 裁定）
		if (hero.belongings != null
				&& hero.belongings.attackingWeapon()
						instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon){
			return false;
		}
		//监狱守卫被动：对残废（Cripple）的敌人攻击必定命中
		if (MobForm.currentKind( hero ) == MobKind.PRISON_GUARD
				&& defender.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple.class ) != null){
			return true;
		}
		//锁链鞭打：层数>0 期间近战必定命中
		return chainWhipCharges( hero ) > 0;
	}

	/** 锁链鞭打：当前剩余层数（0=未激活；含形态硬门槛，换形态后余留实例不计）。 */
	public static int chainWhipCharges( Hero hero ){
		if (hero == null || levelOf( hero, MobTalent.PRISON_CHAIN_WHIP ) <= 0){
			return 0;
		}
		ChainWhip b = hero.buff( ChainWhip.class );
		return b == null ? 0 : Math.max( 0, b.charges );
	}

	// ———— 攻击命中结算（Hero.attackProc 调用） ————

	/**
	 * 攻击命中结算（近战/投掷共用入口）：
	 * 致残打击（对残废目标的伤害乘区）+ 锁链鞭打（近战耗层链击）+ 进食狂暴（近战耗层附加伤）。
	 */
	public static int onHeroAttackProcMobForm( Hero hero, Char enemy, int damage ){
		if (hero == null || enemy == null){
			return damage;
		}

		//—— 小能量史莱姆·能量恢复：累计对敌人造成的伤害，每满 22/18 点恢复 1 点能量 ——
		int regenLv = levelOf( hero, MobTalent.SLIME_ENERGY_REGEN );
		if (regenLv > 0 && damage > 0 && enemy.isAlive() && enemy.alignment == Char.Alignment.ENEMY){
			int need = (regenLv >= 2) ? 18 : 22;
			int acc = MobFormTracker.addCounter( hero, KEY_SLIME_ENERGY_ACCUM, damage );
			while (acc >= need){
				acc -= need;
				MobEnergy.add( hero, 1 );
			}
			MobFormTracker.setCounter( hero, KEY_SLIME_ENERGY_ACCUM, acc );
		}

		//—— 监狱守卫·致残打击：对残废（Cripple）目标的伤害乘区（标准攻击链路） ——
		int cripple = levelOf( hero, MobTalent.PRISON_CRIPPLE_STRIKE );
		if (cripple > 0 && damage > 0
				&& enemy.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple.class ) != null){
			damage = Math.round( damage * ((cripple >= 2) ? 1.30f : 1.15f) );
		}

		//—— 豺狼重盾手·护盾打击：有护盾时攻击额外造成 0~2 / 1~3 点物理伤害（近战+投掷通用） ——
		int sbStrike = levelOf( hero, MobTalent.SHIELDBEAR_STRIKE );
		if (sbStrike > 0 && damage > 0 && hero.shielding() > 0){
			damage += Random.NormalIntRange( (sbStrike >= 2) ? 1 : 0, (sbStrike >= 2) ? 3 : 2 );
		}

		//—— 雪原哥布林·吃饱了就打人：进食后下 2/3 次攻击额外 +2/+3 物理伤害（近战+投掷通用） ——
		int goblinFull = levelOf( hero, MobTalent.GOBLIN_FULL_ATTACK );
		if (goblinFull > 0 && damage > 0 && enemy.isAlive()){
			int fullLeft = MobFormTracker.counter( hero, "goblinFullAttack" );
			if (fullLeft > 0){
				MobFormTracker.setCounter( hero, "goblinFullAttack", fullLeft - 1 );
				damage += (goblinFull >= 2) ? 3 : 2;
			}
		}

		//—— 以下仅近战（投掷不算） ——
		if (hero.belongings != null
				&& hero.belongings.attackingWeapon()
						instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon){
			return damage;
		}
		if (!enemy.isAlive() || enemy.alignment != Char.Alignment.ENEMY){
			return damage;
		}

		//—— 锁链鞭打：每次近战命中消耗1层并发射锁链（额外魔法伤，受法术增幅和珠光护手影响） ——
		int whip = levelOf( hero, MobTalent.PRISON_CHAIN_WHIP );
		ChainWhip wb = hero.buff( ChainWhip.class );
		if (whip > 0 && wb != null && wb.charges > 0){
			wb.charges--;
			//锁链表现（两侧任一可见时播放；与 Guard.chain 同款特效/音效）
			if (hero.sprite != null && enemy.sprite != null
					&& (hero.sprite.visible || enemy.sprite.visible)
					&& hero.sprite.parent != null){
				com.watabou.noosa.audio.Sample.INSTANCE.play(
						com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.CHAINS );
				hero.sprite.parent.add( new com.shatteredpixel.shatteredpixeldungeon.effects.Chains(
						hero.pos, enemy.pos, com.shatteredpixel.shatteredpixeldungeon.effects.Effects.Type.CHAIN, null ) );
			}
			//1~6 / 3~12 魔法伤害（法术增幅 ×magicMultiplier；珠光护手 applyColossusSkillCrit）
			int dmg = Random.NormalIntRange( (whip >= 2) ? 3 : 1, (whip >= 2) ? 12 : 6 );
			dmg = Math.round( dmg * AffixStats.magicMultiplier() );
			dmg = com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
					.applyColossusSkillCrit( enemy, dmg );
			enemy.damage( dmg, CHAIN_WHIP_MAGIC );
			if (wb.charges <= 0){
				wb.detach();
			}
		}

		//—— 寄居蟹·进食狂暴：每次近战命中消耗1层并附加 2/4 点物理伤害 ——
		if (enemy.isAlive()){
			int feed = levelOf( hero, MobTalent.HERMIT_FEED_RAGE );
			FeedRage fb = hero.buff( FeedRage.class );
			if (feed > 0 && fb != null && fb.charges > 0){
				fb.charges--;
				enemy.damageFromPhysicalAttack( (feed >= 2) ? 4 : 2, hero );
				if (fb.charges <= 0){
					fb.detach();
				}
			}
		}

		//—— 小能量史莱姆·附魔：魔法：附魔期间每次近战命中附带 2/3 点魔法伤害 ——
		if (enemy.isAlive()){
			int emLv = levelOf( hero, MobTalent.SLIME_ENCHANT_MAGIC );
			if (emLv > 0 && hero.buff( EnchantMagic.class ) != null){
				enemy.damage( (emLv >= 2) ? 3 : 2, SLIME_MAGIC );
			}
		}

		//—— 豺狼重盾手：燃盾打击（消耗累计护盾减少值）+ 护盾给予（给2范围友军护盾） ——
		if (enemy.isAlive()){
			int bs = MobFormTracker.counter( hero, "shieldbearBurnStrike" );
			if (bs > 0 && levelOf( hero, MobTalent.SHIELDBEAR_BURN_STRIKE ) > 0){
				MobFormTracker.setCounter( hero, "shieldbearBurnStrike", 0 );
				MobFormTracker.setCounter( hero, "shieldbearBurnStrikeTurns", 0 );
				enemy.damage( bs, hero );
				if (enemy.sprite != null){
					enemy.sprite.showStatus( CharSprite.NEUTRAL, Integer.toString( bs ) );
				}
			}
			int give = levelOf( hero, MobTalent.SHIELDBEAR_GIVE );
			if (give > 0){
				shieldbearGiveAllies( hero, (give >= 2) ? 3 : 2 );
			}
		}

		//—— 黑暗骑士兽人·血斩：激活后本次近战命中触发血色斩击（消耗标记 + 一次额外物理伤害） ——
		int bloodSlashLv = levelOf( hero, MobTalent.BLOOD_SLASH );
		if (bloodSlashLv > 0 && enemy.isAlive()
				&& MobFormTracker.counter( hero, "bloodSlashArmed" ) > 0){
			MobFormTracker.setCounter( hero, "bloodSlashArmed", 0 );
			//额外物理伤害 = 本次伤害的 50%（下限 4 点；不设上限）
			int extra = Math.max( 4, Math.round( damage * 0.5f ) );
			com.shatteredpixel.shatteredpixeldungeon.effects.BloodSlashFx.show( enemy );
			enemy.damageFromPhysicalAttack( extra, hero );
			GLog.p( "血斩：命中触发血色斩击，追加 " + extra + " 点物理伤害" );
		}

		return damage;
	}

	// ———— 监狱守卫·坚韧（战斗中首次受伤 → 临时最大生命直到战斗结束） ————

	/** 坚韧：临时最大生命加成（供 MobFormHooks.baseHT 读取；无=0）。 */
	public static int toughHTBonus( Hero hero ){
		if (hero == null){
			return 0;
		}
		ToughHT b = hero.buff( ToughHT.class );
		return b == null ? 0 : Math.max( 0, b.boost );
	}

	/** 坚韧：受敌方伤害时调用（战斗中的首次受伤 → 获得 +10/+15 临时最大生命；战斗结束由追踪器移除）。 */
	public static void onHeroDamagedTough( Hero hero, int dmg, Object src ){
		if (hero == null || dmg <= 0 || !MobForm.isActive()){
			return;
		}
		//黄金老鼠守卫·凯旋：按敌人累计其对英雄造成的实际伤害（击杀时按累计值结算回复）
		onHeroDamagedTriumph( hero, dmg, src );
		if (!(src instanceof Char) || ((Char) src).alignment != Char.Alignment.ENEMY){
			return;
		}
		int lv = levelOf( hero, MobTalent.PRISON_TOUGHNESS );
		if (lv <= 0 || hero.buff( ToughHT.class ) != null){
			return;	//本场战斗已发放（战斗结束移除后才可再次获得）
		}
		ToughHT b = Buff.affect( hero, ToughHT.class );
		if (b == null){
			return;
		}
		b.boost = (lv >= 2) ? 15 : 10;
		hero.updateHT( false );
		GLog.p( "坚韧：获得 " + b.boost + " 点临时最大生命（战斗结束移除）" );
	}

	// ———— 战斗开始/结束（追踪器调用；强化外壳 + 坚韧共用） ————

	/** 战斗开始（MobFormTracker.act 调用）：寄居蟹·强化外壳 + 腐臭老鼠·毒雾 + 豺狼重盾手·被动护盾。 */
	public static void onCombatStart( Hero hero ){
		if (hero == null){
			return;
		}
		//冰霜史莱姆（2026-10-19）：战斗开始时开启以自身为中心的 3×3 冰场（持续 4 回合，形态自带被动）。
		//2026-10-30 玩家口径：该被动**全局只能自动触发一次**（换形态再换回来、读档、复活都不再自动铺冰场；
		//循环之冰的主动刷新不受影响）。标记存于 MobFormTracker 专属字段，不随变形清空。
		if (MobForm.currentKind( hero ) == MobKind.FROST_SLIME
				&& !MobFormTracker.frostFieldPassiveUsed( hero )){
			MobFormTracker.setFrostFieldPassiveUsed( hero );
			MobFormSkillFuncs.startFormFrostField( hero );
		}
		//腐臭老鼠·被动毒雾：战斗开始释放（之后每8回合由追踪器重复）
		if (MobForm.currentKind( hero ) == MobKind.FETID_RAT){
			releaseFetidBurstMist( hero );
			MobFormTracker.setCounter( hero, "fetidMistTick", 0 );
		}
		//豺狼重盾手·被动护盾：进入战斗获得 10+等级(+能量核心) 点护盾，持续到脱战
		if (MobForm.currentKind( hero ) == MobKind.GNOLL_SHIELD_BEARER){
			shieldbearGrantPassive( hero );
		}
		//寄居蟹·强化外壳
		int lv = levelOf( hero, MobTalent.HERMIT_SHELL_BOOST );
		if (lv > 0){
			ShellBoost b = Buff.affect( hero, ShellBoost.class, (lv >= 2) ? 7f : 5f );
			if (b != null){
				b.bonus = (lv >= 2) ? 5 : 3;
				GLog.p( "强化外壳：战斗开始，最小防御 +" + b.bonus + "（" + ((lv >= 2) ? 7 : 5) + " 回合）" );
			}
		}
		//硬甲尖刺僵尸·刺盾 + 刺破战斗回合计数（+2 8回合）
		onCombatStartSpike( hero );
		//雪原哥布林·冲锋：战斗开始时获得 1 回合速度（Haste）
		goblinChargeOnCombatStart( hero );
		//狙击守卫：本场投掷计数器初始化（穿墙次数 / 首投免费 / 未命中补偿）。
		//若战斗是由先手投掷/瞄准触发的预初始化，则沿用已消耗后的计数，不再重置。
		if (isSniperForm( hero )){
			if (MobFormTracker.counter( hero, KEY_SNIPER_PREINIT ) > 0){
				MobFormTracker.setCounter( hero, KEY_SNIPER_PREINIT, 0 );
			} else {
				resetSniperCombat( hero );
			}
		}
	}

	/** 战斗结束（MobFormTracker.act 调用）：移除坚韧的临时最大生命 + 豺狼重盾手被动护盾。 */
	public static void onCombatEnd( Hero hero ){
		if (hero == null){
			return;
		}
		//腐臭老鼠·毒雾：脱战停表（下次战斗重新计时）
		MobFormTracker.setCounter( hero, "fetidMistTick", 0 );
		//蕴魔机器人·魔法屏障（2026-12-01）：脱战重置"每场战斗一次"标记
		MobFormTracker.setRobotBarrierUsed( hero, false );
		//豺狼重盾手·被动护盾：脱战移除（"持续到脱战"）
		Buff.detach( hero, ShieldbearShield.class );
		ToughHT b = hero.buff( ToughHT.class );
		if (b != null){
			b.detach();
			hero.updateHT( false );
			GLog.i( "坚韧：战斗结束，临时最大生命移除" );
		}
		//硬甲尖刺僵尸：刺盾/刺破临时生命移除 + 硬化层数清零
		onCombatEndSpike( hero );
		//矮人武僧：格挡次数清零 + 移除"持续到战斗结束"的蓄能护盾（2026-10-15）
		monkOnCombatEnd( hero );
		//巨钳螃蟹：本场战斗格挡次数清零（2026-10-26）
		crabOnCombatEnd( hero );
		//狙击守卫：本场投掷计数器清空
		onSniperCombatEnd( hero );
		//开拓者机器人：适应性"直到脱战"结束
		MobFormTracker.resetPioneerAdapt( hero );
	}

	/** 变形清理（MobFormTracker.onTransform 调用）：停掉全部形态专属状态（含余留临时最大生命）。 */
	public static void onTransformCleanup( Hero hero ){
		if (hero == null){
			return;
		}
		boolean htChanged = hero.buff( ToughHT.class ) != null
				|| hero.buff( SpikeShieldHT.class ) != null
				|| hero.buff( SpikePierceHT.class ) != null;
		Buff.detach( hero, HermitShell.class );
		Buff.detach( hero, ChainWhip.class );
		Buff.detach( hero, ToughHT.class );
		Buff.detach( hero, ShellBoost.class );
		Buff.detach( hero, FeedRage.class );
		//豺狼重盾手·被动护盾（换形态即失效）
		Buff.detach( hero, ShieldbearShield.class );
		//豺狼重盾手·能量疲劳 / 燃尽冷却（换形态即失效）
		Buff.detach( hero, ShieldbearFatigue.class );
		Buff.detach( hero, ShieldbearBurnoutCd.class );
		//硬甲尖刺僵尸 / DM-300（换形态即失效）
		Buff.detach( hero, SpikeShieldHT.class );
		Buff.detach( hero, SpikePierceHT.class );
		Buff.detach( hero, TerrorSpike.class );
		Buff.detach( hero, ChargedLightning.class );
		Buff.detach( hero, OverclockSlow.class );
		//开拓者机器人（2026-11-15 新形态·中级池）：过载/屏蔽场/回收护盾随形态切换失效
		Buff.detach( hero, PioneerOverload.class );
		Buff.detach( hero, MobFormSkillFuncs.PioneerShieldField.class );
		Buff.detach( hero, MobFormSkillFuncs.SupportBombStrike.class );
		Buff.detach( hero, MobFormSkillFuncs.RecycleShield.class );
		//蕴魔机器人 / 矿洞蜘蛛（2026-12-01 新形态·中级池）：过载、轰击标记、光球环、桥状态随形态切换失效
		Buff.detach( hero, RobotOverload.class );
		Buff.detach( hero, RobotBombardTracker.class );
		try {
			com.shatteredpixel.shatteredpixeldungeon.effects.MechOrbRing.removeRing();
			com.shatteredpixel.shatteredpixeldungeon.effects.OrbitalMarkFx.removeMark();
		} catch (Throwable ignored){
		}
		MobFormTracker.clearSpiderWebs( hero );
		MobFormTracker.clearSpiderBridge( hero );
		//缠丝 / 探囊取物（2026-12-01）：离开形态即解除茧中状态、移除场上茧与传送门
		Buff.detach( hero, InCocoon.class );
		Buff.detach( hero, RobotPortalTracker.class );
		removeAllCocoons();
		//吸血蝙蝠（2026-11-16 新形态·中级池）：移速/攻速增益与后遗症、血液护盾、召唤蝙蝠
		Buff.detach( hero, VampireSupersonic.class );
		Buff.detach( hero, VampireSupersonicSlow.class );
		Buff.detach( hero, VampireSonicAttack.class );
		Buff.detach( hero, VampireSonicSlow.class );
		Buff.detach( hero, VampireBloodShield.class );
		expireVampireBats();
		MobFormTracker.setSummonTimer( hero, MobTalent.VAMPIRE_BAT_SUPPORT, 0 );
		//黄金老鼠守卫 / 小能量史莱姆 / 鼠王（成就解锁怪物形态 · 2026-10-14）
		Buff.detach( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MobEnergy.class );
		Buff.detach( hero, EnchantMagic.class );
		Buff.detach( hero, HeroicHorn.class );
		Buff.detach( hero, MartyrRage.class );
		if (htChanged){
			hero.updateHT( false );
		}
	}

	// ———— 寄居蟹·缩壳 ————

	/** 缩壳：是否处于缩壳状态（硬门槛：本挑战+本形态+已点该天赋）。 */
	public static boolean inShell( Hero hero ){
		return hero != null && levelOf( hero, MobTalent.HERMIT_SHELL ) > 0
				&& hero.buff( HermitShell.class ) != null;
	}

	/** 缩壳：最小防御加成（+3/+5；仅缩壳状态）。 */
	public static int shellMinDrBonus( Hero hero ){
		if (!inShell( hero )){
			return 0;
		}
		return (levelOf( hero, MobTalent.HERMIT_SHELL ) >= 2) ? 5 : 3;
	}

	/** 强化外壳：当前限时最小防御加成（含形态硬门槛；无=0）。 */
	public static int shellBoostBonus( Hero hero ){
		if (hero == null || levelOf( hero, MobTalent.HERMIT_SHELL_BOOST ) <= 0){
			return 0;
		}
		ShellBoost b = hero.buff( ShellBoost.class );
		return b == null ? 0 : Math.max( 0, b.bonus );
	}

	/** 英雄"最小防御"总加成（缩壳 + 强化外壳 + 豺狼重盾手·重盾防御 + 硬甲尖刺僵尸·硬化；供 Hero.drRoll 读取；无=0）。 */
	public static int heroDrMinBonus( Hero hero ){
		return shellMinDrBonus( hero ) + shellBoostBonus( hero ) + shieldbearDefenseMin( hero )
				+ hardenDefenseBonus( hero );
	}

	/** 寄居蟹被动：最大防御加成 = 3 + 等级/3（硬门槛：本形态）。 */
	public static int hermitMaxDrBonus( Hero hero ){
		if (hero == null || MobForm.currentKind( hero ) != MobKind.HERMIT_CRAB){
			return 0;
		}
		return 3 + hero.lvl / 3;
	}

	/** 英雄"最大防御"总加成（供 Hero.drRoll/drMaxValue 读取；无=0）。 */
	public static int heroDrMaxBonus( Hero hero ){
		return hermitMaxDrBonus( hero ) + shieldbearDefenseMax( hero ) + hardenDefenseBonus( hero );
	}

	/** 缩壳：移速乘区（0.5；仅缩壳状态，与其它移速乘区相乘）。 */
	public static float shellMoveSpeedMultiplier( Hero hero ){
		return inShell( hero ) ? 0.5f : 1f;
	}

	/** 缩壳：封锁攻击（Hero.attack 拦截；近战与投掷均经此）。 */
	public static boolean blocksAttacks( Hero hero ){
		return inShell( hero );
	}

	/** 缩壳：封锁投掷武器（Item.execute(AC_THROW)/Item.throw 调用）。 */
	public static boolean blocksWeaponThrowing( Hero hero ){
		return inShell( hero );
	}

	/** 缩壳：封锁神器主动动作（各神器 execute 顶层调用；装备/丢弃/投掷等基础动作不拦）。 */
	public static boolean blocksArtifactAction( Hero hero, String action ){
		if (!inShell( hero )){
			return false;
		}
		if (action == null){
			return true;
		}
		return !action.equals( Item.AC_DROP )
				&& !action.equals( Item.AC_THROW )
				&& !action.equals( com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem.AC_EQUIP )
				&& !action.equals( com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem.AC_UNEQUIP );
	}

	// ———— 寄居蟹·招架 ————

	/** 招架：远程弹道物理攻击受击结算（Hero.damage 调用；返回减免后的伤害）。 */
	public static int hermitParryReduce( Hero hero, int dmg, Object src ){
		if (hero == null || dmg <= 0){
			return dmg;
		}
		int lv = levelOf( hero, MobTalent.HERMIT_PARRY );
		if (lv <= 0){
			return dmg;
		}
		//仅"远程弹道"（投掷物/法杖/陷阱/非相邻单位攻击）+ 物理伤害
		if (!MobFormHooks.isRangedProjectile( src, hero )){
			return dmg;
		}
		if (!com.shatteredpixel.shatteredpixeldungeon.items.armor.BreakableMail.isPhysicalDamageSource( src )){
			return dmg;
		}
		if (Random.Float() >= ((lv >= 2) ? 0.35f : 0.25f)){
			return dmg;
		}
		int block = Random.NormalIntRange( (lv >= 2) ? 8 : 5, (lv >= 2) ? 25 : 15 );
		int blocked = Math.min( block, dmg );
		if (blocked > 0 && hero.sprite != null){
			hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( blocked ), FloatingText.SHIELDING );
		}
		return Math.max( 0, dmg - block );
	}

	// ———— 周期结算（寄居蟹·水生生物 / 监狱守卫·贪婪进食+2） ————

	/** 水生生物：追踪器每回合结算（在水上每 7/5 回合恢复1点；脱战时同周期恢复翻倍为2点）。 */
	public static void onTrackerTickHermit( Hero hero, boolean inFight ){
		if (hero == null || !MobForm.isActive() || Dungeon.level == null){
			return;
		}
		int lv = levelOf( hero, MobTalent.HERMIT_AQUATIC );
		if (lv <= 0){
			return;
		}
		if (hero.pos < 0 || hero.pos >= Dungeon.level.length() || !Dungeon.level.water[hero.pos]){
			return;	//仅在水上计时（离水暂停、不清零）
		}
		int every = (lv >= 2) ? 5 : 7;
		int tick = MobFormTracker.addCounter( hero, "hermitAquaticTick", 1 );
		if (tick < every){
			return;
		}
		MobFormTracker.setCounter( hero, "hermitAquaticTick", 0 );
		//脱战时恢复翻倍（每周期 2 点）
		int heal = inFight ? 1 : 2;
		//词条挑战：治疗护盾增幅
		heal = Math.max( 1, Math.round( heal * com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.healShieldMultiplier() ) );
		heal = Math.min( heal, hero.HT - hero.HP );
		if (heal > 0){
			hero.HP += heal;
			if (hero.sprite != null){
				hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( heal ), FloatingText.HEALING );
			}
		}
	}

	/** 贪婪进食+2：追踪器每回合结算（2回合内每回合恢复3%最大生命，共6%）。 */
	public static void onTrackerTickPrison( Hero hero ){
		if (hero == null || !MobForm.isActive()){
			return;
		}
		int left = MobFormTracker.counter( hero, "prisonGluttonyLeft" );
		if (left <= 0){
			return;
		}
		if (levelOf( hero, MobTalent.PRISON_GLUTTONY ) <= 0){
			MobFormTracker.setCounter( hero, "prisonGluttonyLeft", 0 );
			return;
		}
		MobFormTracker.setCounter( hero, "prisonGluttonyLeft", left - 1 );
		int heal = Math.max( 1, Math.round( hero.HT * 0.03f ) );
		//词条挑战：治疗护盾增幅
		heal = Math.max( 1, Math.round( heal * com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.healShieldMultiplier() ) );
		heal = Math.min( heal, hero.HT - hero.HP );
		if (heal > 0){
			hero.HP += heal;
			if (hero.sprite != null){
				hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( heal ), FloatingText.HEALING );
			}
		}
	}

	// ———— 嵌套状态（监狱守卫 / 寄居蟹） ————

	/** 锁链鞭打魔法伤害来源标记（注册 AntiMagic 魔法集合 → 魔法图标/魔法减免通道；击杀归因见 Mob.die 白名单）。 */
	public static class ChainWhipMagic {}

	static {
		com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic.RESISTS.add( ChainWhipMagic.class );
	}

	private static final Object CHAIN_WHIP_MAGIC = new ChainWhipMagic();

	/** 锁链鞭打状态（3层；近战命中消耗，层数耗尽消失）。 */
	public static class ChainWhip extends Buff {

		public int charges = 0;

		{ type = buffType.POSITIVE; }

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive() || levelOf( hero, MobTalent.PRISON_CHAIN_WHIP ) <= 0){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public String toString(){
			return "锁链鞭打";
		}

		@Override
		public String name(){
			return toString();
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.WEAPON;
		}

		@Override
		public String desc(){
			return "锁链鞭打：接下来 " + Math.max( 0, charges ) + " 次近战攻击必定命中并发射锁链链击。";
		}

		private static final String CHARGES = "charges";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( CHARGES, charges );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
			super.restoreFromBundle( bundle );
			if (bundle.contains( CHARGES )){
				charges = bundle.getInt( CHARGES );
			}
		}
	}

	/** 缩壳状态（无时长；再次施放取消并进入2回合冷却）。 */
	public static class HermitShell extends Buff {

		{ type = buffType.POSITIVE; }

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive() || levelOf( hero, MobTalent.HERMIT_SHELL ) <= 0){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public String toString(){
			return "缩壳";
		}

		@Override
		public String name(){
			return toString();
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.ARMOR;
		}

		@Override
		public String desc(){
			return "缩壳：无法进行任何攻击，最小防御提升，移速-50%（再次施放取消）。";
		}
	}

	/** 坚韧：临时最大生命（战斗结束时由追踪器移除；形态失效时自毁并回落）。 */
	public static class ToughHT extends Buff {

		public int boost = 0;

		{ type = buffType.POSITIVE; }

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive() || levelOf( hero, MobTalent.PRISON_TOUGHNESS ) <= 0){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public void detach(){
			super.detach();
			//boost 随本 Buff 失效，重算最大生命回落（同 MobTempHT 口径）
			if (Dungeon.hero != null){
				Dungeon.hero.updateHT( false );
			}
		}

		@Override
		public String toString(){
			return "坚韧";
		}

		@Override
		public String name(){
			return toString();
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.HEART;
		}

		@Override
		public String desc(){
			return "坚韧：临时最大生命 +" + boost + "（战斗结束移除）。";
		}

		private static final String BOOST = "boost";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( BOOST, boost );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
			super.restoreFromBundle( bundle );
			if (bundle.contains( BOOST )){
				boost = bundle.getInt( BOOST );
			}
		}
	}

	/** 强化外壳：战斗开始时获得的限时最小防御加成（FlavourBuff 排程，到期自动移除）。 */
	public static class ShellBoost extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff {

		public int bonus = 0;

		{ type = buffType.POSITIVE; }

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive() || levelOf( hero, MobTalent.HERMIT_SHELL_BOOST ) <= 0){
				detach();
				return true;
			}
			return super.act();
		}

		@Override
		public String name(){
			return "强化外壳";
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.ARMOR;
		}

		@Override
		public String desc(){
			return "强化外壳：最小防御 +" + bonus + "（剩余 " + dispTurns() + " 回合）。";
		}

		private static final String BONUS = "bonus";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( BONUS, bonus );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
			super.restoreFromBundle( bundle );
			if (bundle.contains( BONUS )){
				bonus = bundle.getInt( BONUS );
			}
		}
	}

	/** 进食狂暴状态（3层；近战命中消耗，层数耗尽消失）。 */
	public static class FeedRage extends Buff {

		public int charges = 0;

		{ type = buffType.POSITIVE; }

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive() || levelOf( hero, MobTalent.HERMIT_FEED_RAGE ) <= 0){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public String toString(){
			return "进食狂暴";
		}

		@Override
		public String name(){
			return toString();
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.FURY;
		}

		@Override
		public String desc(){
			return "进食狂暴：接下来 " + Math.max( 0, charges ) + " 次攻击额外造成物理伤害。";
		}

		private static final String CHARGES = "charges";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( CHARGES, charges );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
			super.restoreFromBundle( bundle );
			if (bundle.contains( CHARGES )){
				charges = bundle.getInt( CHARGES );
			}
		}
	}

	// ================================================================================================
	// ==================== 腐臭老鼠 / 豺狼重盾手（低阶池 · 2026-10-13） ====================
	// ================================================================================================

	// ———— 腐臭老鼠·毒雾 ————

	/** 腐臭老鼠·被动毒雾：在自身及1范围释放毒雾（持续6回合）；战斗开始及每8回合重复释放。 */
	public static void releaseFetidBurstMist( Hero hero ){
		if (hero == null || Dungeon.level == null
				|| MobForm.currentKind( hero ) != MobKind.FETID_RAT){
			return;
		}
		if (hero.pos < 0 || hero.pos >= Dungeon.level.length()){
			return;
		}
		com.shatteredpixel.shatteredpixeldungeon.actors.blobs.FetidMistGas gas =
				com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.seed(
						hero.pos, 80, com.shatteredpixel.shatteredpixeldungeon.actors.blobs.FetidMistGas.class );
		for (int n : com.watabou.utils.PathFinder.NEIGHBOURS8){
			int cell = hero.pos + n;
			if (cell >= 0 && cell < Dungeon.level.length() && Dungeon.level.passable[cell]){
				com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.seed(
						cell, 25, com.shatteredpixel.shatteredpixeldungeon.actors.blobs.FetidMistGas.class );
			}
		}
		if (gas != null){
			gas.arm( 6 );
			GameScene.add( gas );
		}
		GLog.i( "毒雾：释放毒雾（本形态免疫）" );
	}

	/** 强化毒雾+1：毒雾对敌人额外造成的中毒伤害（0/1）。 */
	public static int fetidMistExtraDamage( Hero hero ){
		return levelOf( hero, MobTalent.FETID_MIST_POTENT ) > 0 ? 1 : 0;
	}

	/** 强化毒雾+2：毒雾在释放2回合后朝外扩展1格。 */
	public static boolean fetidMistExpands( Hero hero ){
		return levelOf( hero, MobTalent.FETID_MIST_POTENT ) >= 2;
	}

	/** 毒雾每回合结算（强化毒雾额外中毒伤害 + 剧毒腐雾命中计数）；由毒雾 Blob 在 evolve 后调用。 */
	public static void onMistEvolve( Hero hero, int[] cur, com.watabou.utils.Rect area, Class<?> gasClass ){
		if (hero == null || cur == null || area == null || area.isEmpty()){
			return;
		}
		if (MobForm.currentKind( hero ) != MobKind.FETID_RAT || Dungeon.level == null){
			return;
		}
		int extra = fetidMistExtraDamage( hero );
		int w = Dungeon.level.width();
		for (int i = area.left; i < area.right; i++){
			for (int j = area.top; j < area.bottom; j++){
				int cell = i + j * w;
				if (cell < 0 || cell >= cur.length || cur[cell] <= 0){
					continue;
				}
				Char ch = Actor.findChar( cell );
				if (ch == null || ch == hero || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY){
					continue;
				}
				if (gasClass != null && ch.isImmune( gasClass )){
					continue;
				}
				if (extra > 0){
					ch.damage( extra, AffixStats.poisonDamageSource() );
				}
				markFetidMistHit( hero, ch );
			}
		}
	}

	/** 剧毒腐雾：毒雾每对敌人造成 4/3 次伤害 → 施加麻痹1回合（+2 另加腐蚀3回合）。 */
	public static void markFetidMistHit( Hero hero, Char enemy ){
		if (hero == null || enemy == null || !enemy.isAlive()){
			return;
		}
		int lv = levelOf( hero, MobTalent.FETID_VIRULENT_MIST );
		if (lv <= 0 || MobForm.currentKind( hero ) != MobKind.FETID_RAT){
			return;
		}
		FetidMistHits tr = Buff.affect( enemy, FetidMistHits.class );
		if (tr == null){
			return;
		}
		tr.count++;
		int need = (lv >= 2) ? 3 : 4;
		if (tr.count >= need){
			tr.count = 0;
			Buff.prolong( enemy, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class, 1f );
			if (lv >= 2 && enemy.isAlive()){
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion c =
						Buff.affect( enemy, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion.class );
				c.set( 3f, 1 );
			}
		}
	}

	/** 剧毒腐雾计数（挂在敌人身上的隐形累计；阈值触发后清零，形态失效时自毁）。 */
	public static class FetidMistHits extends Buff {

		public int count = 0;

		{ type = buffType.NEGATIVE; }

		@Override
		public boolean act(){
			if (!MobForm.isActive() || MobForm.currentKind( Dungeon.hero ) != MobKind.FETID_RAT){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public String toString(){
			return "毒雾侵蚀";
		}

		@Override
		public String name(){
			return toString();
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.POISON;
		}

		@Override
		public String desc(){
			return "剧毒腐雾：被毒雾累计侵蚀，达到阈值将触发麻痹。";
		}

		private static final String COUNT = "count";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( COUNT, count );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
			super.restoreFromBundle( bundle );
			if (bundle.contains( COUNT )){
				count = bundle.getInt( COUNT );
			}
		}
	}

	// ———— 腐臭老鼠·生食 ————

	/** 生食：天赋是否已点（1或2档）。 */
	public static boolean fetidRawFoodTalent( Hero hero ){
		return levelOf( hero, MobTalent.FETID_RAW_FOOD ) > 0;
	}

	/** 生食：是否为"生食物"（未烹饪的肉：神秘的肉 / 生火鸡肉）。 */
	public static boolean isRawFood( Item food ){
		return food instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat
				|| food instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.RawTurkeyMeat;
	}

	/** 生食：进食只花费1回合（**仅生食物**；Food.eatingTime 调用）。 */
	public static boolean fetidRawFoodQuickEat( Hero hero, Item food ){
		return fetidRawFoodTalent( hero ) && isRawFood( food );
	}

	/** 生食：食用生食物不再有负面效果（MysteryMeat / RawTurkeyMeat 调用）。 */
	public static boolean fetidRawFoodSafe( Hero hero ){
		return fetidRawFoodTalent( hero );
	}

	// ———— 腐臭老鼠·淤泥免疫 ————

	/** 淤泥免疫：受到的**腐蚀淤泥（Ooze）**伤害转为治疗（返回转治疗后的伤害；0=已完全转化）。
	 *  玩家口径 2026-10-18：认「腐蚀淤泥」而**不是**「酸蚀」（Corrosion）——
	 *  Ooze 每回合跳伤的 src 就是那坨淤泥 buff 本身（Ooze.act() → target.damage(n, this)），
	 *  粘咕的 settleTurns() 一次性结算同样以它为 src，两条路都自动命中。
	 *  与 MobFormTracker.immunities() 无冲突：腐臭老鼠形态只免疫 ToxicGas，Ooze 照常挂得上。 */
	public static int sludgeImmuneConvert( Hero hero, int dmg, Object src ){
		if (hero == null || dmg <= 0 || !MobForm.isActive()){
			return dmg;
		}
		int lv = levelOf( hero, MobTalent.FETID_SLUDGE_IMMUNE );
		if (lv <= 0 || MobForm.currentKind( hero ) != MobKind.FETID_RAT){
			return dmg;
		}
		if (!(src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze)){
			return dmg;
		}
		if (lv >= 2){
			//+2：受治疗增幅影响（走统一治疗入口）
			int before = hero.HP;
			hero.heal( dmg );
			int healed = Math.max( 0, hero.HP - before );
			if (healed > 0 && hero.sprite != null){
				hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( healed ), FloatingText.HEALING );
			}
		} else {
			//+1：直接回血，不受治疗增幅
			healNow( hero, dmg );
		}
		return 0;
	}

	// ———— 腐臭老鼠·强健体魄 ————

	/** 强健体魄：受到物理伤害使血量低于50%时回血（50%；+2 另在3回合内补回另外50%）。 */
	public static void onHeroDamagedFetidSturdy( Hero hero, int hpLoss, Object src ){
		if (hero == null || hpLoss <= 0 || !MobForm.isActive()){
			return;
		}
		int lv = levelOf( hero, MobTalent.FETID_STURDY );
		if (lv <= 0 || MobForm.currentKind( hero ) != MobKind.FETID_RAT){
			return;
		}
		if (hero.HP * 2 >= hero.HT){
			return;	//未低于50%
		}
		if (!com.shatteredpixel.shatteredpixeldungeon.items.armor.BreakableMail.isPhysicalDamageSource( src )){
			return;
		}
		if (MobFormTracker.cooldownOf( hero, MobTalent.FETID_STURDY ) > 0){
			return;
		}
		int heal = Math.max( 1, Math.round( hpLoss * 0.5f ) );
		healNow( hero, heal );
		if (lv >= 2){
			MobFormTracker.setCounter( hero, "fetidSturdyHealRemain", heal );
			MobFormTracker.setCounter( hero, "fetidSturdyHealLeft", 3 );
		}
		MobFormTracker.setCooldown( hero, MobTalent.FETID_STURDY, 20 );
		GLog.p( "强健体魄：恢复 " + heal + " 点生命" );
	}

	/** 直接回血（不走统一治疗入口，不受治疗增幅；用于"不受增幅影响"的回血口径）。 */
	private static void healNow( Hero hero, int amount ){
		if (hero == null || amount <= 0){
			return;
		}
		amount = Math.min( amount, hero.HT - hero.HP );
		if (amount <= 0){
			return;
		}
		hero.HP += amount;
		if (hero.sprite != null){
			hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( amount ), FloatingText.HEALING );
		}
	}

	/** 腐臭老鼠·周期结算：被动毒雾每8回合重复释放 / 强健体魄+2 的3回合分期回血。 */
	public static void onTrackerTickFetid( Hero hero ){
		if (hero == null || !MobForm.isActive()){
			return;
		}
		if (MobForm.currentKind( hero ) != MobKind.FETID_RAT){
			MobFormTracker.setCounter( hero, "fetidMistTick", 0 );
			MobFormTracker.setCounter( hero, "fetidSturdyHealLeft", 0 );
			MobFormTracker.setCounter( hero, "fetidSturdyHealRemain", 0 );
			return;
		}
		//强健体魄+2：3回合内补回另外50%
		int left = MobFormTracker.counter( hero, "fetidSturdyHealLeft" );
		if (left > 0){
			if (levelOf( hero, MobTalent.FETID_STURDY ) < 2){
				MobFormTracker.setCounter( hero, "fetidSturdyHealLeft", 0 );
				MobFormTracker.setCounter( hero, "fetidSturdyHealRemain", 0 );
			} else {
				int remain = MobFormTracker.counter( hero, "fetidSturdyHealRemain" );
				int heal = Math.max( 1, Math.round( remain / (float)left ) );
				heal = Math.min( heal, remain );
				if (heal > 0){
					healNow( hero, heal );
				}
				MobFormTracker.setCounter( hero, "fetidSturdyHealRemain", Math.max( 0, remain - heal ) );
				MobFormTracker.setCounter( hero, "fetidSturdyHealLeft", left - 1 );
			}
		}
		//被动毒雾：战斗中每8回合重复释放
		if (MobFormTracker.inFightOf( hero )){
			int t = MobFormTracker.addCounter( hero, "fetidMistTick", 1 );
			if (t >= 8){
				MobFormTracker.setCounter( hero, "fetidMistTick", 0 );
				releaseFetidBurstMist( hero );
			}
		}
	}

	// ———— 豺狼重盾手·被动护盾 ————

	/** 被动护盾值 = 10 + 等级 + 稳定的能量核心加成（+5/+10）。 */
	public static int shieldbearPassiveValue( Hero hero ){
		if (hero == null){
			return 0;
		}
		return 10 + hero.lvl + shieldbearCoreBonus( hero );
	}

	/** 稳定的能量核心：护盾值加成（+5/+10）。 */
	public static int shieldbearCoreBonus( Hero hero ){
		int lv = levelOf( hero, MobTalent.SHIELDBEAR_CORE );
		return lv >= 2 ? 10 : (lv == 1 ? 5 : 0);
	}

	// ———— 豺狼重盾手·能量疲劳（玩家口径 2026-10-14；只影响"被动护盾"，不影响其他护盾来源） ————
	// 每次触发被动（进入战斗发放被动护盾）后，自身叠加 1 层「能量疲劳」（负面状态，buff 栏可见）；
	// 每层使“之后”获得的被动护盾 −20%（叠加：1 层 −20% … 上限 5 层 = −100%）；
	// 持续 20 回合：每次触发把计时刷新为 20 回合；计时归零则层数全部清空。
	// 数据存于 ShieldbearFatigue buff 实例（随存档持久化；act 自身递减计时，换形态即失效）；
	// 下方 KEY_* 常量仅为旧档一次性迁移保留（旧版疲劳/冷却存于 MobFormTracker 计数器）。
	private static final String KEY_SHIELDBEAR_FATIGUE_STACKS = "shieldbearFatigueStacks";	//旧档迁移键
	private static final String KEY_SHIELDBEAR_FATIGUE_TURNS  = "shieldbearFatigueTurns";	//旧档迁移键
	private static final String KEY_SHIELDBEAR_BURNOUT_CD     = "shieldbearBurnoutCd";		//旧档迁移键
	private static final int SHIELDBEAR_FATIGUE_TURNS = 20;
	private static final int SHIELDBEAR_FATIGUE_MAX_STACKS = 5;

	/** 能量疲劳 buff（含旧档一次性迁移：计数器 → buff）。 */
	private static ShieldbearFatigue fatigueBuff( Hero hero ){
		if (hero == null){
			return null;
		}
		ShieldbearFatigue b = hero.buff( ShieldbearFatigue.class );
		if (b != null){
			return b;
		}
		int oldStacks = MobFormTracker.counter( hero, KEY_SHIELDBEAR_FATIGUE_STACKS );
		int oldTurns = MobFormTracker.counter( hero, KEY_SHIELDBEAR_FATIGUE_TURNS );
		if (oldStacks > 0 && oldTurns > 0){
			b = Buff.affect( hero, ShieldbearFatigue.class );
			if (b != null){
				b.stacks = Math.min( SHIELDBEAR_FATIGUE_MAX_STACKS, oldStacks );
				b.turns = oldTurns;
			}
		}
		MobFormTracker.setCounter( hero, KEY_SHIELDBEAR_FATIGUE_STACKS, 0 );
		MobFormTracker.setCounter( hero, KEY_SHIELDBEAR_FATIGUE_TURNS, 0 );
		return b;
	}

	/** 能量疲劳：当前层数（0~5）。 */
	public static int shieldbearFatigueStacks( Hero hero ){
		ShieldbearFatigue b = fatigueBuff( hero );
		return b == null ? 0 : Math.max( 0, b.stacks );
	}

	/** 能量疲劳：当前剩余回合（0=已结束）。 */
	public static int shieldbearFatigueTurns( Hero hero ){
		ShieldbearFatigue b = fatigueBuff( hero );
		return b == null ? 0 : Math.max( 0, b.turns );
	}

	/** 能量疲劳：被动护盾的削减乘区（每层 −20%，下限 0）。 */
	public static float shieldbearFatigueMul( Hero hero ){
		return Math.max( 0f, 1f - 0.2f * shieldbearFatigueStacks( hero ) );
	}

	/** 燃尽核心冷却 buff（含旧档一次性迁移：计数器 → buff）。 */
	private static ShieldbearBurnoutCd burnoutCdBuff( Hero hero ){
		if (hero == null){
			return null;
		}
		ShieldbearBurnoutCd b = hero.buff( ShieldbearBurnoutCd.class );
		if (b != null){
			return b;
		}
		int old = MobFormTracker.counter( hero, KEY_SHIELDBEAR_BURNOUT_CD );
		if (old > 0){
			b = Buff.affect( hero, ShieldbearBurnoutCd.class );
			if (b != null){
				b.turns = old;
			}
		}
		MobFormTracker.setCounter( hero, KEY_SHIELDBEAR_BURNOUT_CD, 0 );
		return b;
	}

	/** 燃尽核心冷却：剩余回合（0=冷却结束）。 */
	public static int shieldbearBurnoutCdTurns( Hero hero ){
		ShieldbearBurnoutCd b = burnoutCdBuff( hero );
		return b == null ? 0 : Math.max( 0, b.turns );
	}

	/**
	 * 被动护盾：进入战斗获得（燃尽核心冷却期内不发放）；持续到脱战。
	 * <p>能量疲劳：本次按"触发前已有层数"削减；发放后再叠加 1 层并刷新 20 回合计时
	 * （故“之后”获得的护盾才吃本次新增的那一层，符合“每次触发被动后续获得的护盾减少 20%”）。
	 */
	public static void shieldbearGrantPassive( Hero hero ){
		if (hero == null || !MobForm.isActive()){
			return;
		}
		if (MobForm.currentKind( hero ) != MobKind.GNOLL_SHIELD_BEARER){
			return;
		}
		if (shieldbearBurnoutCdTurns( hero ) > 0){
			return;	//燃尽核心冷却期内被动不发放
		}
		int stacks = shieldbearFatigueStacks( hero );
		int value = Math.max( 0, Math.round( shieldbearPassiveValue( hero ) * shieldbearFatigueMul( hero ) ) );
		ShieldbearShield b = Buff.affect( hero, ShieldbearShield.class );
		if (b != null){
			b.setShield( value );
			value = b.shielding();	//显示实际生效值（含治疗护盾词条增幅）
		}
		//触发后叠加 1 层能量疲劳并刷新计时（负面状态，buff 栏可见）
		ShieldbearFatigue fb = fatigueBuff( hero );
		if (fb == null){
			fb = Buff.affect( hero, ShieldbearFatigue.class );
		}
		int nextStacks;
		if (fb != null){
			fb.stacks = Math.min( SHIELDBEAR_FATIGUE_MAX_STACKS, stacks + 1 );
			fb.turns = SHIELDBEAR_FATIGUE_TURNS;
			nextStacks = fb.stacks;
		} else {
			nextStacks = Math.min( SHIELDBEAR_FATIGUE_MAX_STACKS, stacks + 1 );
		}
		if (value <= 0){
			GLog.w( "豺狼重盾手：能量疲劳 " + nextStacks + " 层，本次被动护盾被完全压制（0 点）" );
		} else {
			GLog.p( "豺狼重盾手：进入战斗，获得 " + value + " 点护盾；能量疲劳叠加至 " + nextStacks
					+ " 层（此后被动护盾 −" + (nextStacks * 20) + "%，持续 " + SHIELDBEAR_FATIGUE_TURNS + " 回合）" );
		}
	}

	/** 重盾防御：拥有护盾时的最小防御加成（+1）。 */
	public static int shieldbearDefenseMin( Hero hero ){
		if (hero == null || levelOf( hero, MobTalent.SHIELDBEAR_DEFENSE ) <= 0){
			return 0;
		}
		if (MobForm.currentKind( hero ) != MobKind.GNOLL_SHIELD_BEARER){
			return 0;
		}
		return hero.shielding() > 0 ? 1 : 0;
	}

	/** 重盾防御：拥有护盾时的最大防御加成（+2/+4）。 */
	public static int shieldbearDefenseMax( Hero hero ){
		if (hero == null){
			return 0;
		}
		int lv = levelOf( hero, MobTalent.SHIELDBEAR_DEFENSE );
		if (lv <= 0 || MobForm.currentKind( hero ) != MobKind.GNOLL_SHIELD_BEARER){
			return 0;
		}
		return hero.shielding() > 0 ? ((lv >= 2) ? 4 : 2) : 0;
	}

	/** 燃尽核心：受到致命物理伤害时获得双倍被动值护盾（5/10回合），然后被动进入 500/450 回合冷却。 */
	public static void tryShieldbearBurnout( Hero hero, int dmg, Object src ){
		if (hero == null || dmg <= 0 || !MobForm.isActive()){
			return;
		}
		if (MobForm.currentKind( hero ) != MobKind.GNOLL_SHIELD_BEARER){
			return;
		}
		int lv = levelOf( hero, MobTalent.SHIELDBEAR_BURNOUT );
		if (lv <= 0){
			return;
		}
		if (shieldbearBurnoutCdTurns( hero ) > 0){
			return;
		}
		if (!com.shatteredpixel.shatteredpixeldungeon.items.armor.BreakableMail.isPhysicalDamageSource( src )){
			return;
		}
		//非致命（含现有护盾可挡下）时不触发
		if (dmg < hero.HP + hero.shielding()){
			return;
		}
		int value = shieldbearPassiveValue( hero ) * 2;
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ColossusShieldBuff sh =
				Buff.affect( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ColossusShieldBuff.class );
		if (sh != null){
			sh.setShieldFor( value, (lv >= 2) ? 10f : 5f );
			value = sh.shielding();	//显示实际生效值（含治疗护盾词条增幅）
		}
		//冷却写入负面状态 buff（buff 栏可见剩余回合）
		int cdTurns = (lv >= 2) ? 450 : 500;
		ShieldbearBurnoutCd cd = burnoutCdBuff( hero );
		if (cd == null){
			cd = Buff.affect( hero, ShieldbearBurnoutCd.class );
		}
		if (cd != null){
			cd.turns = cdTurns;
		}
		GLog.w( "燃尽核心：燃尽能量，获得 " + value + " 点护盾！被动进入 " + cdTurns + " 回合冷却（状态栏可见）" );
	}

	/** 护盾因伤害减少/耗尽结算：燃盾打击累计 + 重重护盾补发。 */
	public static void onHeroShieldDamaged( Hero hero, int consumed, Object src ){
		if (hero == null || consumed <= 0 || !MobForm.isActive()){
			return;
		}
		if (MobForm.currentKind( hero ) != MobKind.GNOLL_SHIELD_BEARER){
			return;
		}
		if (src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger){
			return;
		}
		boolean attack = isAttackSource( src );

		//燃盾打击：+1 仅"护盾因攻击减少"时累计；+2 任意伤害导致护盾减少均累计
		int burnLv = levelOf( hero, MobTalent.SHIELDBEAR_BURN_STRIKE );
		if (burnLv > 0 && (burnLv >= 2 || attack)){
			MobFormTracker.addCounter( hero, "shieldbearBurnStrike", consumed );
			MobFormTracker.setCounter( hero, "shieldbearBurnStrikeTurns", 2 );
		}

		//重重护盾：战斗中护盾因攻击消耗完毕 → 50%/75% 被动值护盾持续 5/10 回合（冷却40）
		int heavyLv = levelOf( hero, MobTalent.SHIELDBEAR_HEAVY_SHIELD );
		if (heavyLv > 0 && attack
				&& hero.shielding() <= 0
				&& MobFormTracker.inFightOf( hero )
				&& MobFormTracker.cooldownOf( hero, MobTalent.SHIELDBEAR_HEAVY_SHIELD ) <= 0){
			int value = Math.max( 1, Math.round( shieldbearPassiveValue( hero ) * ((heavyLv >= 2) ? 0.75f : 0.5f) ) );
			float turns = (heavyLv >= 2) ? 10f : 5f;
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ColossusShieldBuff sh =
					Buff.affect( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ColossusShieldBuff.class );
			if (sh != null){
				sh.setShieldFor( value, turns );
				value = sh.shielding();	//显示实际生效值（含治疗护盾词条增幅）
			}
			MobFormTracker.setCooldown( hero, MobTalent.SHIELDBEAR_HEAVY_SHIELD, 40 );
			GLog.p( "重重护盾：护盾耗尽，重新获得 " + value + " 点护盾（持续" + (int)turns + "回合）" );
		}
	}

	/**
	 * 是否为"攻击"来源（燃盾打击+1 与 重重护盾的判定口径）：
	 * 敌方单位造成的近战/远程攻击，或投掷武器/法杖造成的伤害；陷阱/坠落/持续伤害(DOT)等不算。
	 */
	private static boolean isAttackSource( Object src ){
		if (src instanceof Char){
			return ((Char) src).alignment == Char.Alignment.ENEMY;
		}
		return src instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
	}

	/** 护盾给予：近战命中时给2范围友军可叠加护盾（2/3 点，持续4回合）。 */
	private static void shieldbearGiveAllies( Hero hero, int amount ){
		if (hero == null || Dungeon.level == null){
			return;
		}
		for (Char ch : Actor.chars()){
			if (ch == hero || !ch.isAlive() || ch.alignment != Char.Alignment.ALLY){
				continue;
			}
			if (Dungeon.level.distance( hero.pos, ch.pos ) > 2){
				continue;
			}
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArmorShieldBuff sb =
					Buff.affect( ch, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArmorShieldBuff.class );
			if (sb != null){
				sb.incShield( amount );
				sb.setBlock( sb.shielding(), false, 4f );
			}
		}
	}

	/** 蓝盾：击破护盾的额外伤害乘区（1 / 0.5 / 0；仅豺狼重盾手形态）。 */
	public static float shieldBreakExtraMultiplier( Char victim ){
		if (!(victim instanceof Hero) || !MobForm.isActive()){
			return 1f;
		}
		Hero hero = (Hero) victim;
		int lv = levelOf( hero, MobTalent.SHIELDBEAR_BLUE_SHIELD );
		if (lv <= 0 || MobForm.currentKind( hero ) != MobKind.GNOLL_SHIELD_BEARER){
			return 1f;
		}
		return (lv >= 2) ? 0f : 0.5f;
	}

	/** 豺狼重盾手·周期结算：燃盾打击计时到期（能量疲劳/燃尽冷却计时已迁移至各自 buff 的 act 递减）。 */
	public static void onTrackerTickShieldbearer( Hero hero ){
		if (hero == null || !MobForm.isActive()){
			return;
		}
		if (MobForm.currentKind( hero ) != MobKind.GNOLL_SHIELD_BEARER){
			return;
		}
		//燃盾打击：有效回合递减（未命中则效果消失）
		int bst = MobFormTracker.counter( hero, "shieldbearBurnStrikeTurns" );
		if (bst > 0){
			MobFormTracker.setCounter( hero, "shieldbearBurnStrikeTurns", bst - 1 );
			if (bst - 1 <= 0){
				MobFormTracker.setCounter( hero, "shieldbearBurnStrike", 0 );
			}
		}
	}

	/** 豺狼重盾手·被动护盾（进入战斗获得，持续到脱战；换形态/形态失效时自毁）。 */
	public static class ShieldbearShield extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff {

		{ type = buffType.POSITIVE; }

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive()
					|| MobForm.currentKind( hero ) != MobKind.GNOLL_SHIELD_BEARER){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public String toString(){
			return "能量护盾";
		}

		@Override
		public String name(){
			return toString();
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.ARMOR;
		}

		@Override
		public void fx( boolean on ){
			if (target == null || target.sprite == null){
				return;
			}
			if (on){
				target.sprite.add( CharSprite.State.SHIELDED );
			} else if (target.buff( com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking.BlockBuff.class ) == null){
				target.sprite.remove( CharSprite.State.SHIELDED );
			}
		}

		@Override
		public String desc(){
			return "豺狼重盾手被动护盾：进入战斗获得，持续到脱战。剩余 " + shielding() + " 点。";
		}
	}

	/** 能量疲劳（负面状态，buff 栏可见）：每次触发被动护盾叠加 1 层并刷新 20 回合计时；
	 *  每层使之后获得的被动护盾 −20%（上限 5 层 = −100%）；act 每回合递减计时，归零自毁清层；
	 *  换形态/形态失效即消失。层数与计时随存档持久化。 */
	public static class ShieldbearFatigue extends Buff {

		/** 当前层数（0~5）。 */
		public int stacks = 0;
		/** 剩余回合（>0 期间生效）。 */
		public int turns = 0;

		{ type = buffType.NEGATIVE; }

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive() || !MobForm.isActive()
					|| MobForm.currentKind( hero ) != MobKind.GNOLL_SHIELD_BEARER){
				detach();
				return true;
			}
			if (turns > 0){
				turns--;
			}
			if (turns <= 0){
				stacks = 0;
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public String toString(){
			return "能量疲劳";
		}

		@Override
		public String name(){
			return toString();
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.TIME;
		}

		@Override
		public String desc(){
			return "能量疲劳：每次触发被动护盾叠加 1 层并刷新计时，使之后获得的被动护盾 −" + (Math.max( 0, stacks ) * 20)
					+ "%（剩余 " + Math.max( 0, turns ) + " 回合，归零清空）。";
		}

		private static final String STACKS = "stacks";
		private static final String TURNS  = "turns";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( STACKS, stacks );
			bundle.put( TURNS, turns );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
			super.restoreFromBundle( bundle );
			if (bundle.contains( STACKS )){
				stacks = bundle.getInt( STACKS );
			}
			if (bundle.contains( TURNS )){
				turns = bundle.getInt( TURNS );
			}
		}
	}

	/** 燃尽核心冷却（负面状态，buff 栏可见）：触发燃尽后进入 500/450 回合冷却；
	 *  冷却期间被动护盾不发放、燃尽保命无法触发；act 每回合递减，归零自毁；
	 *  换形态/形态失效即消失。剩余回合随存档持久化。 */
	public static class ShieldbearBurnoutCd extends Buff {

		/** 冷却剩余回合。 */
		public int turns = 0;

		{ type = buffType.NEGATIVE; }

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive() || !MobForm.isActive()
					|| MobForm.currentKind( hero ) != MobKind.GNOLL_SHIELD_BEARER){
				detach();
				return true;
			}
			if (turns > 0){
				turns--;
			}
			if (turns <= 0){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public String toString(){
			return "燃尽冷却";
		}

		@Override
		public String name(){
			return toString();
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.DEFERRED;
		}

		@Override
		public String desc(){
			return "燃尽核心冷却中：受到致命物理伤害时的保命护盾无法触发，进入战斗的被动护盾也不发放（剩余 "
					+ Math.max( 0, turns ) + " 回合）。";
		}

		private static final String TURNS = "turns";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( TURNS, turns );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
			super.restoreFromBundle( bundle );
			if (bundle.contains( TURNS )){
				turns = bundle.getInt( TURNS );
			}
		}
	}

	// ================================================================================================
	// ==================== 硬甲尖刺僵尸 / DM-300（中阶池 · 2026-10-14） ====================
	// ================================================================================================

	private static final String KEY_SPIKE_STILL		= "spikeStillTurns";	//连续未移动回合数
	private static final String KEY_SPIKE_HARDEN	= "spikeHardenLayers";	//硬化层数
	private static final String KEY_SPIKE_COMBAT_TURN = "spikeCombatTurn";	//战斗内回合计数（刺破前4回合判定）
	private static final String KEY_SPIKE_ROSE_DEPTH = "spikeRoseDepth";	//带刺玫瑰：已判定楼层
	private static final String KEY_DM_STORED		= "dmStoredLayers";		//蓄能闪电层数
	private static final String KEY_DM_STORED_TICK	= "dmStoredTick";		//蓄能闪电计时

	// ———— 硬甲尖刺僵尸·硬化（HARDEN） ————

	/** 硬化：最大层数（+1 5；+2 7；未点=0）。 */
	private static int hardenMaxLayers( Hero hero ){
		int lv = levelOf( hero, MobTalent.HARDEN );
		return lv <= 0 ? 0 : (lv >= 2 ? 7 : 5);
	}

	/** 硬化：当前层数（0~上限；硬门槛：本形态+已点）。 */
	public static int hardenLayers( Hero hero ){
		if (hero == null || hardenMaxLayers( hero ) <= 0){
			return 0;
		}
		return Math.min( hardenMaxLayers( hero ),
				Math.max( 0, MobFormTracker.counter( hero, KEY_SPIKE_HARDEN ) ) );
	}

	/** 硬化：防御加成（= 层数；供 Hero.drRoll/drMaxValue）。 */
	public static int hardenDefenseBonus( Hero hero ){
		return hardenLayers( hero );
	}

	/** 硬化：英雄移动一格后调用（重置"连续未移动"计数；层数保留到战斗结束）。 */
	public static void onHeroMovedSpike( Hero hero ){
		if (hero == null || !MobForm.isActive()){
			return;
		}
		if (hardenMaxLayers( hero ) > 0){
			MobFormTracker.setCounter( hero, KEY_SPIKE_STILL, 0 );
		}
	}

	// ———— 硬甲尖刺僵尸·被动反伤（Hero.defenseProc 记录基准 → Hero.damage 结算） ————

	/** 被动反伤是否可用（本形态；炸裂尖刺冷却期内被动失效）。 */
	public static boolean spikeReflectEnabled( Hero hero ){
		if (hero == null || MobForm.currentKind( hero ) != MobKind.HARD_SPIKE_ZOMBIE){
			return false;
		}
		return MobFormTracker.cooldownOf( hero, MobTalent.EXPLOSIVE_SPIKE ) <= 0;
	}

	/** 被动反伤比例 = 基础30% ×（1 + 尖刺强化15%/20% + 硬化层数×2%/3%）；恐怖尖刺期间翻倍。 */
	public static float spikeReflectRatio( Hero hero ){
		float mul = 1f;
		int enh = levelOf( hero, MobTalent.SPIKE_ENHANCE );
		if (enh > 0){
			mul += (enh >= 2) ? 0.20f : 0.15f;
			int layers = hardenLayers( hero );
			if (layers > 0){
				mul += layers * ((enh >= 2) ? 0.03f : 0.02f);
			}
		}
		float ratio = 0.30f * mul;
		if (hero.buff( TerrorSpike.class ) != null){
			ratio *= 2f;
		}
		return ratio;
	}

	/**
	 * 被动反伤结算（Hero.damage 尾部调用；attacker/base 由 Hero.defenseProc 记录）。
	 * 仅"实际掉血"才触发（调用方已判 HP 下降）；反弹为物理（走攻击者 DR）；
	 * 恐怖尖刺期间改为真实伤害（无视目标防御）。
	 */
	public static void spikeReflect( Hero hero, Char attacker, int preDefenseDamage ){
		if (hero == null || attacker == null || preDefenseDamage <= 0 || !attacker.isAlive()){
			return;
		}
		if (!spikeReflectEnabled( hero )){
			return;
		}
		boolean terror = hero.buff( TerrorSpike.class ) != null;
		int reflected = Math.round( preDefenseDamage * spikeReflectRatio( hero ) );
		if (!terror){
			reflected = Math.max( 0, reflected - attacker.drRoll() );
		}
		if (reflected <= 0){
			return;
		}
		attacker.damage( reflected, hero );
		if (attacker.sprite != null){
			attacker.sprite.showStatus( CharSprite.NEUTRAL, Integer.toString( reflected ) );
		}
		//刺破①：反伤命中概率流血
		if (attacker.isAlive()){
			spikeApplyBleeding( hero, attacker );
		}
		//刺破②：战斗开始前4回合内命中敌人 → 临时生命
		spikeCombatHitHT( hero );
	}

	/** 刺破①：反伤命中时概率施加流血4回合（+1 10%/75%对无防御；+2 12%/100%）。 */
	private static void spikeApplyBleeding( Hero hero, Char enemy ){
		int lv = levelOf( hero, MobTalent.SPIKE_PIERCE );
		if (lv <= 0 || enemy == null || !enemy.isAlive()){
			return;
		}
		float chance = (lv >= 2) ? 0.12f : 0.10f;
		if (enemy.drRoll() <= 0){
			chance = (lv >= 2) ? 1.0f : 0.75f;
		}
		if (Random.Float() < chance){
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding b =
					Buff.affect( enemy, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding.class );
			if (b != null){
				b.set( 4f );
			}
		}
	}

	/** 刺破②：战斗开始前4回合内每次尖刺/反伤命中敌人 → +2/+3 临时最大生命（持续到战斗结束，第4回合后逐回合衰竭）。 */
	public static void spikeCombatHitHT( Hero hero ){
		int lv = levelOf( hero, MobTalent.SPIKE_PIERCE );
		if (lv <= 0 || hero == null){
			return;
		}
		if (MobFormTracker.counter( hero, KEY_SPIKE_COMBAT_TURN ) > 4){
			return;
		}
		SpikePierceHT b = Buff.affect( hero, SpikePierceHT.class );
		if (b != null){
			b.boost += (lv >= 2) ? 3 : 2;
			hero.updateHT( false );
		}
	}

	/** 刺盾/刺破：临时最大生命加成（供 MobFormHooks.baseHT 读取；无=0）。 */
	public static int spikeHTBonus( Hero hero ){
		if (hero == null){
			return 0;
		}
		int sum = 0;
		SpikeShieldHT s = hero.buff( SpikeShieldHT.class );
		if (s != null){
			sum += Math.max( 0, s.boost );
		}
		SpikePierceHT p = hero.buff( SpikePierceHT.class );
		if (p != null){
			sum += Math.max( 0, p.boost );
		}
		return sum;
	}

	/** 硬甲尖刺僵尸·超强再生：自然恢复效率乘区（1/1.5/2；供 Regeneration 的 delay ÷= 本值）。 */
	public static float spikeRegenMultiplier( Hero hero ){
		int lv = levelOf( hero, MobTalent.SUPER_REGEN );
		if (lv <= 0){
			return 1f;
		}
		return (lv >= 2) ? 2f : 1.5f;
	}

	/** 战斗开始（onCombatStart 调用）：刺盾发放 + 刺破/硬化计数复位。 */
	public static void onCombatStartSpike( Hero hero ){
		if (hero == null || MobForm.currentKind( hero ) != MobKind.HARD_SPIKE_ZOMBIE){
			return;
		}
		MobFormTracker.setCounter( hero, KEY_SPIKE_COMBAT_TURN, 0 );
		MobFormTracker.setCounter( hero, KEY_SPIKE_STILL, 0 );
		int lv = levelOf( hero, MobTalent.SPIKE_SHIELD );
		if (lv <= 0){
			return;
		}
		int ht = hero.drMaxValue();
		if (lv >= 2){
			ht = (int)Math.ceil( ht * 1.2f );
		}
		if (ht > 0){
			SpikeShieldHT b = Buff.affect( hero, SpikeShieldHT.class );
			if (b != null){
				b.boost = ht;
				hero.updateHT( false );
			}
			GLog.p( "刺盾：获得 " + ht + " 点临时最大生命（战斗结束移除）" );
		}
	}

	/** 战斗结束（onCombatEnd 调用）：刺盾/刺破临时生命与恐怖尖刺移除 + 硬化层数清零。 */
	public static void onCombatEndSpike( Hero hero ){
		if (hero == null){
			return;
		}
		boolean changed = hero.buff( SpikeShieldHT.class ) != null
				|| hero.buff( SpikePierceHT.class ) != null;
		Buff.detach( hero, SpikeShieldHT.class );
		Buff.detach( hero, SpikePierceHT.class );
		Buff.detach( hero, TerrorSpike.class );
		MobFormTracker.setCounter( hero, KEY_SPIKE_HARDEN, 0 );
		MobFormTracker.setCounter( hero, KEY_SPIKE_STILL, 0 );
		if (changed){
			hero.updateHT( false );
		}
	}

	// ———— 硬甲尖刺僵尸·周期结算（硬化累积 / 带刺玫瑰） ————

	/** 硬甲尖刺僵尸·追踪器每回合结算：硬化累积（连续未移动≥2回合后每回合+0~1层）+ 带刺玫瑰进层判定。 */
	public static void onTrackerTickSpike( Hero hero, boolean inFight ){
		if (hero == null || !MobForm.isActive() || MobForm.currentKind( hero ) != MobKind.HARD_SPIKE_ZOMBIE){
			return;
		}
		//带刺玫瑰：进入新楼层时 15% 概率刷阳春草（每层一次；首次（计数为0）只记录不判定）
		int roseLv = levelOf( hero, MobTalent.THORN_ROSE );
		if (roseLv > 0 && Dungeon.level != null){
			int lastDepth = MobFormTracker.counter( hero, KEY_SPIKE_ROSE_DEPTH );
			if (lastDepth == 0){
				MobFormTracker.setCounter( hero, KEY_SPIKE_ROSE_DEPTH, Dungeon.depth );
			} else if (lastDepth != Dungeon.depth){
				MobFormTracker.setCounter( hero, KEY_SPIKE_ROSE_DEPTH, Dungeon.depth );
				if (Random.Float() < 0.15f){
					int n = (roseLv >= 2) ? Random.NormalIntRange( 1, 2 ) : 1;
					for (int i = 0; i < n; i++){
						plantSungrass( hero );
					}
				}
			}
		}
		//战斗回合计数（刺破的"战斗开始前4回合"判定 + 刺破临时生命的衰竭节奏；已点刺破才需计数）
		if (inFight && levelOf( hero, MobTalent.SPIKE_PIERCE ) > 0){
			MobFormTracker.addCounter( hero, KEY_SPIKE_COMBAT_TURN, 1 );
		}
		//硬化：仅战斗中累计
		int max = hardenMaxLayers( hero );
		if (max <= 0 || !inFight){
			return;
		}
		int still = MobFormTracker.addCounter( hero, KEY_SPIKE_STILL, 1 );
		if (still >= 2 && Random.Float() < 0.5f){
			int layers = MobFormTracker.counter( hero, KEY_SPIKE_HARDEN );
			if (layers < max){
				MobFormTracker.setCounter( hero, KEY_SPIKE_HARDEN, layers + 1 );
			}
		}
	}

	/** 带刺玫瑰：在英雄 25 格内随机可行走空格种 1 株原版阳春草（随机尝试若干次，失败放弃）。 */
	private static void plantSungrass( Hero hero ){
		if (hero == null || Dungeon.level == null || hero.pos < 0
				|| hero.pos >= Dungeon.level.length()){
			return;
		}
		int cell = -1;
		for (int i = 0; i < 60; i++){
			int c = Random.Int( Dungeon.level.length() );
			if (Dungeon.level.insideMap( c )
					&& Dungeon.level.distance( hero.pos, c ) <= 25
					&& Dungeon.level.passable[c] && !Dungeon.level.solid[c]
					&& Actor.findChar( c ) == null
					&& Dungeon.level.plants.get( c ) == null){
				cell = c;
				break;
			}
		}
		if (cell == -1){
			return;
		}
		Dungeon.level.plant( new com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass.Seed(), cell );
		GLog.i( "带刺玫瑰：附近生长出了一株阳春草" );
	}

	// ———— 硬甲尖刺僵尸·状态类 ————

	/** 刺盾：战斗开始时获得的临时最大生命（战斗结束由 onCombatEndSpike 移除）。 */
	public static class SpikeShieldHT extends Buff {

		public int boost = 0;

		{ type = buffType.POSITIVE; }

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive() || MobForm.currentKind( hero ) != MobKind.HARD_SPIKE_ZOMBIE){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public void detach(){
			super.detach();
			if (Dungeon.hero != null){
				Dungeon.hero.updateHT( false );
			}
		}

		@Override
		public String toString(){
			return "刺盾";
		}

		@Override
		public String name(){
			return toString();
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.HEART;
		}

		@Override
		public String desc(){
			return "刺盾：临时最大生命 +" + boost + "（战斗结束移除）。";
		}

		private static final String BOOST = "boost";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( BOOST, boost );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
			super.restoreFromBundle( bundle );
			if (bundle.contains( BOOST )){
				boost = bundle.getInt( BOOST );
			}
		}
	}

	/** 刺破：战斗开始前4回合命中敌人累积的临时最大生命（第4回合后逐回合 -1，战斗结束移除）。 */
	public static class SpikePierceHT extends Buff {

		public int boost = 0;

		{ type = buffType.POSITIVE; }

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive() || MobForm.currentKind( hero ) != MobKind.HARD_SPIKE_ZOMBIE){
				detach();
				return true;
			}
			int combatTurn = MobFormTracker.counter( hero, KEY_SPIKE_COMBAT_TURN );
			if (combatTurn > 4 && boost > 0){
				boost--;
				hero.updateHT( false );
			}
			if (boost <= 0){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public void detach(){
			super.detach();
			if (Dungeon.hero != null){
				Dungeon.hero.updateHT( false );
			}
		}

		@Override
		public String toString(){
			return "刺破";
		}

		@Override
		public String name(){
			return toString();
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.HEART;
		}

		@Override
		public String desc(){
			return "刺破：临时最大生命 +" + boost + "（战斗开始 4 回合后每回合 -1，战斗结束移除）。";
		}

		private static final String BOOST = "boost";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( BOOST, boost );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
			super.restoreFromBundle( bundle );
			if (bundle.contains( BOOST )){
				boost = bundle.getInt( BOOST );
			}
		}
	}

	/** 恐怖尖刺：限时状态（反伤翻倍且为真实伤害）。 */
	public static class TerrorSpike extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff {

		{ type = buffType.POSITIVE; }

		/** 图标名（避免缺文本回退到 NO TEXT FOUND）。 */
		@Override
		public String name(){
			return "恐怖尖刺";
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.FURY;
		}

		@Override
		public String desc(){
			return "恐怖尖刺：反伤翻倍且为真实伤害（剩余 " + dispTurns() + " 回合）。";
		}
	}

	// ———— DM-300·闪电 / 急速充能 ————

	/** 闪电施放后的冷却（含急速充能缩减：充能BUFF ×1.25；+2 再叠充能速度属性）。 */
	public static int dmLightningCooldown( Hero hero, int lv ){
		int base = (lv >= 2) ? 12 : 15;
		int rc = levelOf( hero, MobTalent.RAPID_CHARGE );
		if (rc <= 0 || hero == null){
			return base;
		}
		float mul = 1f;
		if (hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging.class ) != null
				|| hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge.class ) != null){
			mul *= 1.25f;
		}
		if (rc >= 2){
			mul *= AffixStats.chargeMultiplier();
		}
		if (mul <= 1f){
			return base;
		}
		return Math.max( 1, Math.round( base / mul ) );
	}

	/** 急速充能：闪电击杀敌人 → 剩余冷却 -1（无冷却/未点=无动作）。 */
	public static void onDmLightningKill( Hero hero ){
		if (hero == null || levelOf( hero, MobTalent.RAPID_CHARGE ) <= 0){
			return;
		}
		int cd = MobFormTracker.cooldownOf( hero, MobTalent.LIGHTNING );
		if (cd > 0){
			MobFormTracker.setCooldown( hero, MobTalent.LIGHTNING, cd - 1 );
		}
	}

	/** 蓄能闪电：当前层数（0~4；未点=0）。 */
	public static int storedLightningLayers( Hero hero ){
		if (levelOf( hero, MobTalent.STORED_LIGHTNING ) <= 0){
			return 0;
		}
		return Math.min( 4, Math.max( 0, MobFormTracker.counter( hero, KEY_DM_STORED ) ) );
	}

	/** 蓄能闪电：闪电释放后层数/计时清零。 */
	public static void clearStoredLightning( Hero hero ){
		MobFormTracker.setCounter( hero, KEY_DM_STORED, 0 );
		MobFormTracker.setCounter( hero, KEY_DM_STORED_TICK, 0 );
	}

	/** 蓄能闪电：蓄能附加伤害（每层 1~3 / +2 1~5；逐层掷点累加）。 */
	public static int storedLightningBonus( Hero hero ){
		int layers = storedLightningLayers( hero );
		if (layers <= 0){
			return 0;
		}
		int lv = levelOf( hero, MobTalent.STORED_LIGHTNING );
		int max = (lv >= 2) ? 5 : 3;
		int sum = 0;
		for (int i = 0; i < layers; i++){
			sum += Random.NormalIntRange( 1, max );
		}
		return sum;
	}

	/** DM-300·追踪器每回合结算：蓄能闪电累计（闪电就绪期间每20回合+1层，上限4）。 */
	public static void onTrackerTickDm( Hero hero ){
		if (hero == null || !MobForm.isActive() || MobForm.currentKind( hero ) != MobKind.DM300){
			return;
		}
		if (levelOf( hero, MobTalent.STORED_LIGHTNING ) <= 0){
			return;
		}
		//仅"闪电冷却完毕"期间累计
		if (MobFormTracker.cooldownOf( hero, MobTalent.LIGHTNING ) > 0){
			MobFormTracker.setCounter( hero, KEY_DM_STORED_TICK, 0 );
			return;
		}
		if (MobFormTracker.counter( hero, KEY_DM_STORED ) >= 4){
			return;
		}
		int tick = MobFormTracker.addCounter( hero, KEY_DM_STORED_TICK, 1 );
		if (tick >= 20){
			MobFormTracker.setCounter( hero, KEY_DM_STORED_TICK, 0 );
			int now = Math.min( 4, MobFormTracker.counter( hero, KEY_DM_STORED ) + 1 );
			MobFormTracker.setCounter( hero, KEY_DM_STORED, now );
			GLog.i( "蓄能闪电：蓄能 +1 层（" + now + "/4）" );
		}
	}

	// ———— DM-300·充能闪电 ————

	/** 充能闪电：当前剩余层数（0=未激活）。 */
	public static int chargedLightningCharges( Hero hero ){
		if (hero == null || levelOf( hero, MobTalent.CHARGED_LIGHTNING ) <= 0){
			return 0;
		}
		ChargedLightning b = hero.buff( ChargedLightning.class );
		return b == null ? 0 : Math.max( 0, b.charges );
	}

	/** DM-300·魔法伤害来源标记（充能闪电/蓄能闪电；注册 AntiMagic 魔法集合，飘字魔法图标）。 */
	public static class LightningMagic {}

	static {
		com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic.RESISTS.add( LightningMagic.class );
	}

	/** 充能闪电魔法伤害源（单例）。 */
	public static final Object LIGHTNING_MAGIC = new LightningMagic();

	/** 充能闪电：3层状态（近战普攻命中消耗；层数耗尽消失）。 */
	public static class ChargedLightning extends Buff {

		public int charges = 0;

		{ type = buffType.POSITIVE; }

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive() || levelOf( hero, MobTalent.CHARGED_LIGHTNING ) <= 0){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public String toString(){
			return "充能闪电";
		}

		@Override
		public String name(){
			return toString();
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.WEAPON;
		}

		@Override
		public String desc(){
			return "充能闪电：接下来 " + Math.max( 0, charges ) + " 次近战普攻附带额外魔法伤害。";
		}

		private static final String CHARGES = "charges";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( CHARGES, charges );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
			super.restoreFromBundle( bundle );
			if (bundle.contains( CHARGES )){
				charges = bundle.getInt( CHARGES );
			}
		}
	}

	// ———— DM-300·超频 ————

	/** 超频·减速状态（速度效果结束后生效：仅移动速度 ×0.5）。 */
	public static class OverclockSlow extends Buff {

		/** 速度效果剩余回合（>0 期间不减速）。 */
		public int wait = 0;
		/** 减速剩余回合（>0 期间减速生效）。 */
		public int left = 0;

		{ type = buffType.NEGATIVE; }

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive() || MobForm.currentKind( hero ) != MobKind.DM300){
				detach();
				return true;
			}
			if (wait > 0){
				wait--;
			} else if (left > 0){
				left--;
			}
			if (wait <= 0 && left <= 0){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public String toString(){
			return "超频过载";
		}

		@Override
		public String name(){
			return toString();
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.TIME;
		}

		@Override
		public String desc(){
			return wait > 0
					? "超频：速度效果剩余 " + wait + " 回合，之后移速 -50% 持续 " + left + " 回合。"
					: "超频过载：移速 -50%（剩余 " + Math.max( 0, left ) + " 回合）。";
		}

		private static final String WAIT = "wait";
		private static final String LEFT = "left";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( WAIT, wait );
			bundle.put( LEFT, left );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
			super.restoreFromBundle( bundle );
			if (bundle.contains( WAIT )){
				wait = bundle.getInt( WAIT );
			}
			if (bundle.contains( LEFT )){
				left = bundle.getInt( LEFT );
			}
		}
	}

	/** 超频：移速乘区（减速生效期间 ×0.5；供 MobFormHooks.moveSpeedMultiplier）。 */
	public static float overclockSlowMultiplier( Hero hero ){
		if (hero == null){
			return 1f;
		}
		OverclockSlow b = hero.buff( OverclockSlow.class );
		return (b != null && b.left > 0) ? 0.5f : 1f;
	}

	// ================================================================================================
	// ==================== 新增形态（黄金老鼠守卫 / 小能量史莱姆 / 鼠王）· 2026-10-14 ====================
	// ================================================================================================

	// ———— 稳定计数键（随存档持久化于 MobFormTracker.counters） ————
	private static final String KEY_SLIME_ENERGY_ACCUM = "slimeEnergyAccum";		//小能量史莱姆·能量恢复累计
	private static final String KEY_TRIUMPH_DMG_PREFIX = "triumphDmg_";			//黄金守卫·凯旋：按敌人累计伤害
	private static final String KEY_TRIUMPH_REMAIN = "triumphHealRemain";		//凯旋：剩余待回复
	private static final String KEY_TRIUMPH_LEFT   = "triumphHealLeft";			//凯旋：剩余回合
	private static final String KEY_KING_CMD_TICK  = "kingCmdTick";				//英勇指挥：周期计时
	private static final String KEY_KING_LEAD_ON   = "kingLeadershipActive";		//统领：是否已接管 MobTempHT
	private static final String KEY_SUMMON_CD_PREFIX = "summonCd_";				//召唤结束后的冷却值（按天赋名）

	// ———— 小能量史莱姆·附魔：魔法 伤害源标记（注册 AntiMagic 魔法集合 → 飘字魔法图标/魔法减免通道） ————
	public static class SlimeMagicDamage {}
	static {
		com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic.RESISTS.add( SlimeMagicDamage.class );
	}
	/** 附魔：魔法 的魔法伤害源（单例）。 */
	public static final Object SLIME_MAGIC = new SlimeMagicDamage();

	// ———— 黄金老鼠守卫·叹息之盾 ————
	/** 叹息之盾：盾牌基础血量加值（+10/+20；未点=0）。 */
	public static int guardSighShieldBonus( Hero hero ){
		int lv = levelOf( hero, MobTalent.GUARD_SIGH_SHIELD );
		return lv >= 2 ? 20 : (lv == 1 ? 10 : 0);
	}

	// ———— 召唤计时（按天赋名，随存档持久；不随变形清空，保证召唤物按时消散） ————

	/** 当前召唤剩余回合（0=无召唤进行中）。 */
	static int summonTimerOf( Hero hero, MobTalent talent ){
		return MobFormTracker.summonTimer( hero, talent );
	}

	/** 开始一次召唤计时并记录结束后的冷却值。 */
	static void beginSummonTimer( Hero hero, MobTalent talent, int turns, int cooldown ){
		MobFormTracker.setSummonTimer( hero, talent, turns );
		MobFormTracker.setCounter( hero, KEY_SUMMON_CD_PREFIX + talent.name(), cooldown );
	}

	/** 读取某召唤技能结束后的冷却值（未记录=默认 0）。 */
	private static int summonCdOf( Hero hero, MobTalent talent ){
		return MobFormTracker.counter( hero, KEY_SUMMON_CD_PREFIX + talent.name() );
	}

	// ———— 黄金老鼠守卫·黄金卫队（主动）召唤公共逻辑 ————

	/**
	 * 在英雄左右空格各召唤 1 个黄金老鼠守卫（左右任一被阻挡则返回 false，不消耗冷却；由主动技能入口提示）。
	 * @param kingDepth 是否为"鼠王版"（启用楼层命中/闪避加成）
	 */
	static boolean summonGoldenGuards( Hero hero, boolean kingDepth ){
		int w = Dungeon.level.width();
		int x = hero.pos % w;
		int leftCell = (x > 0) ? hero.pos - 1 : -1;
		int rightCell = (x < w - 1) ? hero.pos + 1 : -1;
		if (!cellFreeForSummon( leftCell ) || !cellFreeForSummon( rightCell )){
			return false;
		}
		spawnGoldenGuard( hero, leftCell, kingDepth );
		spawnGoldenGuard( hero, rightCell, kingDepth );
		return true;
	}

	private static boolean cellFreeForSummon( int cell ){
		return cell >= 0 && cell < Dungeon.level.length()
				&& Dungeon.level.passable[cell] && !Dungeon.level.solid[cell] && !Dungeon.level.avoid[cell]
				&& Actor.findChar( cell ) == null;
	}

	private static void spawnGoldenGuard( Hero hero, int cell, boolean kingDepth ){
		MobAllyGoldenRatGuard g = new MobAllyGoldenRatGuard();
		g.applyScaling( hero.lvl, kingDepth );
		g.state = g.HUNTING;
		Buff.affect( g, AscensionChallenge.AscensionBuffBlocker.class );
		GameScene.add( g );
		ScrollOfTeleportation.appear( g, cell );
		com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs.onSummonSpawned( g );
	}

	// ———— 鼠王·腐臭老鼠（主动）召唤 ————

	/** 在英雄相邻空格召唤 1 个腐臭老鼠（无空位返回 false）。 */
	static boolean summonFetidRat( Hero hero, int lv ){
		int w = Dungeon.level.width();
		ArrayList<Integer> cand = new ArrayList<>();
		for (int n : com.watabou.utils.PathFinder.NEIGHBOURS8){
			int p = hero.pos + n;
			if (p >= 0 && p < Dungeon.level.length()
					&& Math.abs( (p % w) - (hero.pos % w) ) <= 1
					&& cellFreeForSummon( p )){
				cand.add( p );
			}
		}
		if (cand.isEmpty()){
			return false;
		}
		int cell = Random.element( cand );
		MobAllyFetidRat r = new MobAllyFetidRat();
		r.applyScaling( hero.lvl );
		r.state = r.HUNTING;
		Buff.affect( r, AscensionChallenge.AscensionBuffBlocker.class );
		GameScene.add( r );
		ScrollOfTeleportation.appear( r, cell );
		com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs.onSummonSpawned( r );
		if (lv >= 2){
			//+2：携带 40 点护盾持续 5 回合
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ColossusShieldBuff sh =
					Buff.affect( r, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ColossusShieldBuff.class );
			if (sh != null){
				sh.setShieldFor( 40, 5f );
			}
		}
		return true;
	}

	/** 黄金卫队召唤物全体消散（无尸体无掉落）。 */
	static void expireGoldenGuards(){
		for (Char ch : Actor.chars()){
			if (ch instanceof MobAllyGoldenRatGuard && ch.isAlive()){
				((MobAllyGoldenRatGuard) ch).expire();
			}
		}
	}

	/** 腐臭老鼠召唤物消散。 */
	static void expireFetidRat(){
		for (Char ch : Actor.chars()){
			if (ch instanceof MobAllyFetidRat && ch.isAlive()){
				((MobAllyFetidRat) ch).expire();
			}
		}
	}

	// ———— 黄金老鼠守卫·凯旋 ————

	/** 凯旋：英雄受到敌方伤害时按敌人累计（供击杀时结算回复）。 */
	static void onHeroDamagedTriumph( Hero hero, int dmg, Object src ){
		if (hero == null || dmg <= 0 || !MobForm.isActive()){
			return;
		}
		if (levelOf( hero, MobTalent.GUARD_TRIUMPH ) <= 0){
			return;
		}
		if (!(src instanceof Char) || ((Char) src).alignment != Char.Alignment.ENEMY){
			return;
		}
		MobFormTracker.addCounter( hero, KEY_TRIUMPH_DMG_PREFIX + ((Char) src).id(), dmg );
	}

	// ———— 黄金老鼠守卫·击杀类天赋统一入口（凯旋 / 英勇号角；由 Mob.die 的击杀结算调用） ————

	/** 英雄阵营击杀单位时调用：凯旋（按该敌人累计伤害分期回血）+ 英勇号角（击杀后攻速/移速增益）。 */
	public static void onHeroKillMobFormForms( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob ){
		Hero hero = Dungeon.hero;
		if (hero == null || mob == null || !MobForm.isActive()){
			return;
		}
		//凯旋
		int lv = levelOf( hero, MobTalent.GUARD_TRIUMPH );
		if (lv > 0){
			int total = MobFormTracker.counter( hero, KEY_TRIUMPH_DMG_PREFIX + mob.id() );
			MobFormTracker.setCounter( hero, KEY_TRIUMPH_DMG_PREFIX + mob.id(), 0 );
			int heal = Math.round( total * ((lv >= 2) ? 0.5f : 0.35f) );
			if (heal > 0){
				int turns = (lv >= 2) ? 7 : 8;
				MobFormTracker.setCounter( hero, KEY_TRIUMPH_REMAIN,
						MobFormTracker.counter( hero, KEY_TRIUMPH_REMAIN ) + heal );
				int left = Math.max( MobFormTracker.counter( hero, KEY_TRIUMPH_LEFT ), turns );
				MobFormTracker.setCounter( hero, KEY_TRIUMPH_LEFT, left );
				GLog.p( "凯旋：将在 " + left + " 回合内恢复 " + heal + " 点生命" );
			}
		}
		//英勇号角
		int horn = levelOf( hero, MobTalent.GUARD_HEROIC_HORN );
		if (horn > 0){
			applyHeroicHorn( hero, horn );
		}
	}

	/** 凯旋：分期回复结算（每回合按剩余回合均摊，至少 1 点）。 */
	private static void tickTriumph( Hero hero ){
		int left = MobFormTracker.counter( hero, KEY_TRIUMPH_LEFT );
		if (left <= 0 || levelOf( hero, MobTalent.GUARD_TRIUMPH ) <= 0){
			return;
		}
		int remain = MobFormTracker.counter( hero, KEY_TRIUMPH_REMAIN );
		if (remain <= 0){
			MobFormTracker.setCounter( hero, KEY_TRIUMPH_LEFT, 0 );
			return;
		}
		int heal = Math.max( 1, Math.round( remain / (float) left ) );
		heal = Math.min( heal, remain );
		healNow( hero, heal );
		MobFormTracker.setCounter( hero, KEY_TRIUMPH_REMAIN, Math.max( 0, remain - heal ) );
		MobFormTracker.setCounter( hero, KEY_TRIUMPH_LEFT, left - 1 );
	}

	// ———— 黄金老鼠守卫·英勇号角 ————

	/** 英勇号角：击杀单位后触发（英雄 +25%/50% 攻速移速，召唤物双倍；不可叠加，刷新取最高）。 */
	private static void applyHeroicHorn( Hero hero, int lv ){
		int turns = (lv >= 2) ? 6 : 4;
		float pct = (lv >= 2) ? 0.5f : 0.25f;
		HeroicHorn hh = Buff.affect( hero, HeroicHorn.class );
		if (hh != null){
			hh.apply( pct, pct, turns );
		}
		GLog.p( "英勇号角：攻速/移速 +" + Math.round( pct * 100 ) + "%（" + turns + " 回合）" );
		//所有召唤物获得双倍（刷新取最高，不叠加）
		for (Char ch : Actor.chars()){
			if (ch == hero || !ch.isAlive() || ch.alignment != Char.Alignment.ALLY){
				continue;
			}
			if (com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs.isSummon( ch )
					|| ch instanceof MobAllyFetidRat){
				HeroicHorn sh = Buff.affect( ch, HeroicHorn.class );
				if (sh != null){
					sh.apply( pct * 2f, pct * 2f, turns );
				}
			}
		}
	}

	/** 英雄当前英勇号角·攻速乘区（无=1）。 */
	public static float heroicHornAttackMultiplier( Hero hero ){
		if (hero == null){
			return 1f;
		}
		HeroicHorn b = hero.buff( HeroicHorn.class );
		if (b == null || levelOf( hero, MobTalent.GUARD_HEROIC_HORN ) <= 0){
			return 1f;
		}
		return b.atkMultiplier();
	}

	/** 英雄当前英勇号角·移速乘区（无=1）。 */
	public static float heroicHornMoveMultiplier( Hero hero ){
		if (hero == null){
			return 1f;
		}
		HeroicHorn b = hero.buff( HeroicHorn.class );
		if (b == null || levelOf( hero, MobTalent.GUARD_HEROIC_HORN ) <= 0){
			return 1f;
		}
		return b.moveMultiplier();
	}

	/** 英勇号角状态（攻速/移速加成；不可叠加——刷新取最高）。 */
	public static class HeroicHorn extends Buff {

		public float atkPct = 0f;
		public float movePct = 0f;
		public int turns = 0;

		{ type = buffType.POSITIVE; }

		/** 应用/刷新（取最高，不叠加）。 */
		public void apply( float atk, float move, int turns ){
			this.atkPct = Math.max( this.atkPct, atk );
			this.movePct = Math.max( this.movePct, move );
			this.turns = Math.max( this.turns, turns );
		}

		public float atkMultiplier(){
			return 1f + atkPct;
		}

		public float moveMultiplier(){
			return 1f + movePct;
		}

		@Override
		public boolean act(){
			if (target instanceof Hero){
				Hero hero = (Hero) target;
				if (!hero.isAlive() || levelOf( hero, MobTalent.GUARD_HEROIC_HORN ) <= 0){
					detach();
					return true;
				}
			}
			if (turns <= 0 || --turns <= 0){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public String toString(){
			return "英勇号角";
		}

		@Override
		public String name(){
			return toString();
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.HASTE;
		}

		@Override
		public String desc(){
			return "英勇号角：攻速/移速 +" + Math.round( atkPct * 100 ) + "%（剩余 " + Math.max( 0, turns ) + " 回合）。";
		}

		private static final String ATK = "atkPct";
		private static final String MOVE = "movePct";
		private static final String TURNS = "turns";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( ATK, atkPct );
			bundle.put( MOVE, movePct );
			bundle.put( TURNS, turns );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
			super.restoreFromBundle( bundle );
			if (bundle.contains( ATK )){ atkPct = bundle.getFloat( ATK ); }
			if (bundle.contains( MOVE )){ movePct = bundle.getFloat( MOVE ); }
			if (bundle.contains( TURNS )){ turns = bundle.getInt( TURNS ); }
		}
	}

	// ———— 鼠王·殉职狂暴 ————

	/** 召唤物死亡（被击杀/到期消散）时调用：鼠王·殉职狂暴叠加 1 层（+攻速/攻击/防御，12 回合，可叠加）。 */
	public static void onSummonDeath( Hero hero ){
		if (hero == null || !MobForm.isActive()){
			return;
		}
		int lv = levelOf( hero, MobTalent.KING_MARTYR_RAGE );
		if (lv <= 0){
			return;
		}
		MartyrRage b = Buff.affect( hero, MartyrRage.class );
		if (b == null){
			return;
		}
		b.stacks++;
		b.turns = 12;
		b.atkPct = (lv >= 2) ? 0.12f : 0.10f;
		b.dmgPct = (lv >= 2) ? 0.10f : 0.08f;
		b.drPct  = (lv >= 2) ? 0.12f : 0.10f;
		GLog.p( "殉职狂暴：召唤物阵亡，你获得强化（" + b.stacks + " 层）" );
	}

	/** 殉职狂暴·攻速乘区（无=1）。 */
	public static float martyrAttackSpeedMultiplier( Hero hero ){
		MartyrRage b = (hero == null) ? null : hero.buff( MartyrRage.class );
		if (b == null || levelOf( hero, MobTalent.KING_MARTYR_RAGE ) <= 0){
			return 1f;
		}
		return 1f + b.stacks * b.atkPct;
	}

	/** 殉职狂暴·攻击乘区（无=1）。 */
	public static float martyrDamageMultiplier( Hero hero ){
		MartyrRage b = (hero == null) ? null : hero.buff( MartyrRage.class );
		if (b == null || levelOf( hero, MobTalent.KING_MARTYR_RAGE ) <= 0){
			return 1f;
		}
		return 1f + b.stacks * b.dmgPct;
	}

	/**
	 * 殉职狂暴·防御加成（"+X%防御"折合为整数防御；以固定参考基数 10 折算：如 +10% → +1）。
	 * 说明：英雄防御为随机掷点（drRoll），无稳定的"基础防御值"可供百分比换算，
	 *      故按固定参考基数折算为整数防御，接入 MobFormHooks.rollDrBonus / maxDrBonus。
	 */
	public static int martyrDefenseBonus( Hero hero ){
		MartyrRage b = (hero == null) ? null : hero.buff( MartyrRage.class );
		if (b == null || levelOf( hero, MobTalent.KING_MARTYR_RAGE ) <= 0){
			return 0;
		}
		return Math.round( b.stacks * b.drPct * 10f );
	}

	/** 殉职狂暴状态（层数 + 剩余回合；可叠加）。 */
	public static class MartyrRage extends Buff {

		public int stacks = 0;
		public int turns = 0;
		public float atkPct = 0.10f;
		public float dmgPct = 0.08f;
		public float drPct = 0.10f;

		{ type = buffType.POSITIVE; }

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive() || levelOf( hero, MobTalent.KING_MARTYR_RAGE ) <= 0){
				detach();
				return true;
			}
			if (turns <= 0 || --turns <= 0){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public String toString(){
			return "殉职狂暴";
		}

		@Override
		public String name(){
			return toString();
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.FURY;
		}

		@Override
		public String desc(){
			return "殉职狂暴：攻速 +" + Math.round( stacks * atkPct * 100 ) + "%、攻击 +"
					+ Math.round( stacks * dmgPct * 100 ) + "%、防御 +" + Math.round( stacks * drPct * 100 )
					+ "%（" + stacks + " 层，剩余 " + Math.max( 0, turns ) + " 回合）。";
		}

		private static final String STACKS = "stacks";
		private static final String TURNS  = "turns";
		private static final String ATK = "atkPct";
		private static final String DMG = "dmgPct";
		private static final String DR  = "drPct";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( STACKS, stacks );
			bundle.put( TURNS, turns );
			bundle.put( ATK, atkPct );
			bundle.put( DMG, dmgPct );
			bundle.put( DR, drPct );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
			super.restoreFromBundle( bundle );
			if (bundle.contains( STACKS )){ stacks = bundle.getInt( STACKS ); }
			if (bundle.contains( TURNS )){ turns = bundle.getInt( TURNS ); }
			if (bundle.contains( ATK )){ atkPct = bundle.getFloat( ATK ); }
			if (bundle.contains( DMG )){ dmgPct = bundle.getFloat( DMG ); }
			if (bundle.contains( DR )){ drPct = bundle.getFloat( DR ); }
		}
	}

	// ———— 鼠王·统领 / 英勇指挥 ————

	/** 当前属于"你的召唤物"的数量（DirectableAlly 召唤 + mod 腐臭老鼠召唤）。 */
	private static int countSummons( Hero hero ){
		int n = 0;
		for (Char ch : Actor.chars()){
			if (ch == null || ch == hero || !ch.isAlive() || ch.alignment != Char.Alignment.ALLY){
				continue;
			}
			if (com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs.isSummon( ch )
					|| ch instanceof MobAllyFetidRat){
				n++;
			}
		}
		return n;
	}

	/** 统领：按当前召唤物数量重算临时最大生命（+2/+4 每召唤物；复用 MobTempHT）。 */
	private static void tickKingLeadership( Hero hero ){
		int lv = levelOf( hero, MobTalent.KING_LEADERSHIP );
		if (lv <= 0){
			//仅回收本天赋自己挂的临时生命（避免误伤其它来源共用 MobTempHT）
			if (MobFormTracker.counter( hero, KEY_KING_LEAD_ON ) > 0){
				MobFormTracker.setCounter( hero, KEY_KING_LEAD_ON, 0 );
				MobTempHT old = hero.buff( MobTempHT.class );
				if (old != null){
					old.detach();
				}
			}
			return;
		}
		int count = countSummons( hero );
		int boost = count * ((lv >= 2) ? 4 : 2);
		MobTempHT b = hero.buff( MobTempHT.class );
		if (boost > 0){
			if (b == null){
				b = Buff.affect( hero, MobTempHT.class );
			}
			if (b != null){
				MobFormTracker.setCounter( hero, KEY_KING_LEAD_ON, 1 );
				b.left = 12f;
				if (b.boost != boost){
					b.boost = boost;
					hero.updateHT( false );
				}
			}
		} else {
			MobFormTracker.setCounter( hero, KEY_KING_LEAD_ON, 0 );
			if (b != null){
				b.detach();	//detach 内部会 updateHT 回落
			}
		}
	}

	/** 英勇指挥：每 2 回合为你 2/4 范围内的召唤物恢复 3/4 点血量。 */
	private static void tickKingHeroicCommand( Hero hero ){
		int lv = levelOf( hero, MobTalent.KING_HEROIC_COMMAND );
		if (lv <= 0){
			MobFormTracker.setCounter( hero, KEY_KING_CMD_TICK, 0 );
			return;
		}
		int tick = MobFormTracker.addCounter( hero, KEY_KING_CMD_TICK, 1 );
		if (tick < 2){
			return;
		}
		MobFormTracker.setCounter( hero, KEY_KING_CMD_TICK, 0 );
		int radius = (lv >= 2) ? 4 : 2;
		int heal = (lv >= 2) ? 4 : 3;
		for (Char ch : Actor.chars()){
			if (ch == null || ch == hero || !ch.isAlive() || ch.alignment != Char.Alignment.ALLY){
				continue;
			}
			if (!(com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs.isSummon( ch )
					|| ch instanceof MobAllyFetidRat)){
				continue;
			}
			if (Dungeon.level.distance( hero.pos, ch.pos ) > radius){
				continue;
			}
			if (ch.HP < ch.HT){
				int real = Math.min( heal, ch.HT - ch.HP );
				ch.HP += real;
				if (ch.sprite != null){
					ch.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( real ), FloatingText.HEALING );
				}
			}
		}
	}

	// ———— 鼠王·子子孙孙（药水钩子） ————

	/** 子子孙孙：使用任意药水时，黄金卫队与老鼠支援的剩余冷却/召唤剩余 -5/-10 回合。 */
	public static void onPotionUsed( Hero hero ){
		if (hero == null || !MobForm.isActive()){
			return;
		}
		int lv = levelOf( hero, MobTalent.KING_DESCENDANTS );
		if (lv <= 0){
			return;
		}
		int reduce = (lv >= 2) ? 10 : 5;
		reduceCooldownAndSummon( hero, MobTalent.RAT_SUPPORT, reduce );
		reduceCooldownAndSummon( hero, MobTalent.KING_GOLDEN_TEAM, reduce );
		reduceCooldownAndSummon( hero, MobTalent.GUARD_GOLDEN_TEAM, reduce );
		GLog.p( "子子孙孙：药水生效，召唤冷却 -" + reduce + " 回合" );
	}

	private static void reduceCooldownAndSummon( Hero hero, MobTalent talent, int amount ){
		int cd = MobFormTracker.cooldownOf( hero, talent );
		if (cd > 0){
			MobFormTracker.setCooldown( hero, talent, Math.max( 0, cd - amount ) );
		}
		if (talent == MobTalent.RAT_SUPPORT){
			//老鼠支援：召唤剩余由 tracker 的 summonLeft 管理（保留至少 1 回合，避免计时归零后不触发消散）
			if (MobFormTracker.summonLeft( hero ) > 0){
				MobFormTracker.reduceSummonLeft( hero, amount );
			}
			return;
		}
		int timer = MobFormTracker.summonTimer( hero, talent );
		if (timer > 0){
			MobFormTracker.setSummonTimer( hero, talent, Math.max( 1, timer - amount ) );
		}
	}

	// ———— 周期结算（新增形态统一入口；由 MobFormTracker.act 调用） ————

	/** 新增形态（黄金老鼠守卫 / 小能量史莱姆 / 鼠王）周期结算。 */
	public static void onTrackerTickNewForms( Hero hero ){
		if (hero == null || !MobForm.isActive()){
			return;
		}
		//召唤持续时间递减（到期消散并开始冷却）
		tickSummon( hero, MobTalent.GUARD_GOLDEN_TEAM );
		tickSummon( hero, MobTalent.KING_GOLDEN_TEAM );
		tickSummon( hero, MobTalent.KING_FETID_RAT );
		//吸血蝙蝠·蝙蝠支援（2026-11-16）：召唤计时/到期消散/120回合冷却
		tickVampireBatSupport( hero );
		//凯旋分期回复
		tickTriumph( hero );
		//统领临时最大生命重算
		tickKingLeadership( hero );
		//英勇指挥周期回血
		tickKingHeroicCommand( hero );
	}

	private static void tickSummon( Hero hero, MobTalent talent ){
		int left = MobFormTracker.summonTimer( hero, talent );
		if (left <= 0){
			return;
		}
		left--;
		MobFormTracker.setSummonTimer( hero, talent, left );
		if (left > 0){
			return;
		}
		if (talent == MobTalent.KING_FETID_RAT){
			expireFetidRat();
		} else {
			expireGoldenGuards();
		}
		int cd = summonCdOf( hero, talent );
		MobFormTracker.setCooldown( hero, talent, cd );
		GLog.i( talent.cnName + "：召唤已消散（冷却 " + cd + " 回合）" );
	}

	// ———— 小能量史莱姆·附魔：魔法 计时状态 ————

	/** 附魔：魔法 状态（80 回合内近战命中附带额外魔法伤害；形态/天赋失效时自毁）。 */
	public static class EnchantMagic extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff {

		{ type = buffType.POSITIVE; }

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive() || levelOf( hero, MobTalent.SLIME_ENCHANT_MAGIC ) <= 0){
				detach();
				return true;
			}
			return super.act();
		}

		/** 图标名（避免缺文本回退到 NO TEXT FOUND）。 */
		@Override
		public String name(){
			return "附魔：魔法";
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.WEAPON;
		}

		@Override
		public String desc(){
			return "附魔：魔法——近战命中附带额外魔法伤害（剩余 " + dispTurns() + " 回合）。";
		}
	}

	// ================================================================================================
	// ==================== 僵尸 · 骷髅（2026-10-15 新怪 · 低阶池） ====================
	// ================================================================================================

	// ———— 骷髅被动：背包≥3把飞斧 → 「格挡」永久变为「德莱文」 ————

	/** 统计背包（含快捷栏/装备/堆叠）里的飞斧（Tomahawk）数量。 */
	public static int countTomahawks( Hero hero ){
		if (hero == null || hero.belongings == null){
			return 0;
		}
		int n = 0;
		for (com.shatteredpixel.shatteredpixeldungeon.items.Item it : hero.belongings){
			if (it instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Tomahawk){
				n += it.quantity();
			}
		}
		return n;
	}

	/**
	 * 骷髅被动是否达成（当前形态为骷髅 && 背包里飞斧数量≥3）。
	 * 达成即持久记录（跨变形保留；之后回落到 &lt;3 把也不还原）。
	 */
	public static boolean dravenMode( Hero hero ){
		if (hero == null || !MobForm.isActive()){
			return false;
		}
		if (MobForm.currentKind( hero ) != MobKind.SKELETON){
			return false;
		}
		if (MobFormTracker.dravenUnlocked( hero )){
			return true;
		}
		if (countTomahawks( hero ) >= 3){
			MobFormTracker.setDravenUnlocked( hero );
			return true;
		}
		return false;
	}

	/** 骷髅·德莱文：是否已武装（下一次飞斧必定命中、不消耗回合、+50% 伤害，命中后落点周围2格）。 */
	public static boolean dravenArmed( Hero hero ){
		return MobForm.isActive() && MobForm.currentKind( hero ) == MobKind.SKELETON
				&& MobFormTracker.counter( hero, "dravenArmed" ) > 0;
	}

	/** 德莱文：武装（使用主动技能时调用）。 */
	public static void armDraven( Hero hero ){
		MobFormTracker.setCounter( hero, "dravenArmed", 1 );
	}

	/** 德莱文：命中后消耗武装（并返回是否消耗了）。 */
	public static boolean consumeDravenArm( Hero hero ){
		if (!dravenArmed( hero )){
			return false;
		}
		MobFormTracker.setCounter( hero, "dravenArmed", 0 );
		return true;
	}

	/** 德莱文：拾取飞斧后刷新效果并使冷却重置（MissileWeapon.doPickUp / 急速转移自动拾取调用）。 */
	public static void onDravenAxePickedUp( Hero hero ){
		if (hero == null || !MobForm.isActive() || MobForm.currentKind( hero ) != MobKind.SKELETON){
			return;
		}
		if (!dravenMode( hero )){
			return;
		}
		armDraven( hero );
		MobFormTracker.setCooldown( hero, MobTalent.DRAVEN, 0 );
		GLog.i( "德莱文：拾回飞斧，效果已刷新（冷却已重置）" );
	}

	// ———— 僵尸/骷髅·格挡：30%/40% 概率格挡 2~4 / 2~7 点物理伤害 ————

	/** 格挡：受击时按概率格挡物理伤害（返回格挡后的伤害；仅物理；骷髅德莱文状态下已失效）。入口在 Hero.damage。 */
	public static int mobBlockReduce( Hero hero, int dmg, Object src ){
		if (hero == null || dmg <= 0 || !MobForm.isActive()){
			return dmg;
		}
		MobKind kind = MobForm.currentKind( hero );
		if (kind != MobKind.ZOMBIE && kind != MobKind.SKELETON){
			return dmg;
		}
		if (kind == MobKind.SKELETON && dravenMode( hero )){
			return dmg;	//格挡已被德莱文替换
		}
		int lv = levelOf( hero, MobTalent.MOB_BLOCK );
		if (lv <= 0){
			return dmg;
		}
		//仅物理伤害（近战/投掷/物理弹道/物理陷阱/坠落；魔法/毒/真实不格挡）
		if (!com.shatteredpixel.shatteredpixeldungeon.items.armor.BreakableMail.isPhysicalDamageSource( src )){
			return dmg;
		}
		if (Random.Float() >= ((lv >= 2) ? 0.40f : 0.30f)){
			return dmg;
		}
		int block = Random.NormalIntRange( 2, (lv >= 2) ? 7 : 4 );
		int blocked = Math.min( block, dmg );
		if (blocked > 0 && hero.sprite != null){
			hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( blocked ), FloatingText.SHIELDING );
		}
		return Math.max( 0, dmg - block );
	}

	// ———— 僵尸·被动「吞噬」 ————

	/** 僵尸·被动「吞噬」：每食用1个食物永久获得1点最大生命值（onFoodEaten 调用）。 */
	public static void zombieDevourOnFood( Hero hero ){
		if (hero == null || !MobForm.isActive() || MobForm.currentKind( hero ) != MobKind.ZOMBIE){
			return;
		}
		MobFormTracker.addBonusHT( hero, 1 );
		GLog.i( "吞噬：永久最大生命 +1" );
	}

	// ———— 僵尸·生食 ————

	/** 生食（僵尸）：天赋是否已点（1或2档；内部要求当前形态为僵尸）。 */
	public static boolean zombieRawFoodTalent( Hero hero ){
		return levelOf( hero, MobTalent.ZOMBIE_RAW ) > 0;
	}

	/** 生食：进食只花费1回合（仅生食物；Food.eatingTime 调用）。 */
	public static boolean zombieRawFoodQuickEat( Hero hero, Item food ){
		return zombieRawFoodTalent( hero ) && isRawFood( food );
	}

	/** 生食：食用生食物不再有负面效果（MysteryMeat / RawTurkeyMeat 调用）。 */
	public static boolean zombieRawFoodSafe( Hero hero ){
		return zombieRawFoodTalent( hero );
	}

	/** 生食+2：食用生食物恢复5点血量（0=无）。 */
	public static int zombieRawFoodHeal( Hero hero ){
		return levelOf( hero, MobTalent.ZOMBIE_RAW ) >= 2 ? 5 : 0;
	}

	// ———— 僵尸·行尸走肉 ————

	/** 行尸走肉：免疫中毒BUFF（天赋档位>0 且当前形态为僵尸）。 */
	public static boolean zombiePoisonImmune( Hero hero ){
		if (hero == null || !MobForm.isActive() || MobForm.currentKind( hero ) != MobKind.ZOMBIE){
			return false;
		}
		return levelOf( hero, MobTalent.ZOMBIE_WALKING_DEAD ) > 0;
	}

	// ———— 骷髅·骷髅弓箭手 ————

	/** 骷髅弓箭手+1：投掷武器不粘在敌人身上、改为掉在地上。 */
	public static boolean skeletonArcherForceDrop( Hero hero ){
		if (hero == null || !MobForm.isActive() || MobForm.currentKind( hero ) != MobKind.SKELETON){
			return false;
		}
		return levelOf( hero, MobTalent.SKELETON_ARCHER ) > 0;
	}

	/** 骷髅弓箭手+1：投掷武器精准乘区（+15%）。 */
	public static float skeletonArcherAccuracyMul( Hero hero ){
		if (hero == null || !MobForm.isActive() || MobForm.currentKind( hero ) != MobKind.SKELETON){
			return 1f;
		}
		return levelOf( hero, MobTalent.SKELETON_ARCHER ) > 0 ? 1.15f : 1f;
	}

	/** 骷髅弓箭手+2：投掷命中额外造成 1~5 点物理伤害（可暴击）；返回附伤（0=无）。 */
	public static int skeletonArcherExtraHit( Hero hero, Char defender ){
		if (hero == null || !MobForm.isActive() || MobForm.currentKind( hero ) != MobKind.SKELETON){
			return 0;
		}
		if (levelOf( hero, MobTalent.SKELETON_ARCHER ) < 2){
			return 0;
		}
		int extra = Random.NormalIntRange( 1, 5 );
		//可以暴击：按当前投掷武器的词条暴击率/倍率结算
		com.shatteredpixel.shatteredpixeldungeon.items.Item wep =
				hero.belongings == null ? null : hero.belongings.attackingWeapon();
		if (wep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon){
			float chance = com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.playerCritChance( wep );
			if (chance > 0f && Random.Float() < chance){
				extra = Math.round( extra * com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.critMultiplier( wep ) );
			}
		}
		return extra;
	}

	// ———— 骷髅·急速转移 ————

	/** 急速转移：移动一格后调用（拥有速度BUFF时踩到投掷武器堆 → 直接拾取、不消耗回合；拾取获得速度效果）。 */
	public static void onHeroMovedSkeleton( Hero hero, int cell, boolean travelling ){
		if (hero == null || !travelling || Dungeon.level == null || !MobForm.isActive()){
			return;
		}
		if (MobForm.currentKind( hero ) != MobKind.SKELETON){
			return;
		}
		int lv = levelOf( hero, MobTalent.SKELETON_SWIFT );
		if (lv <= 0){
			return;
		}
		//必须有速度BUFF（Haste）
		if (hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste.class ) == null){
			return;
		}
		if (cell < 0 || cell >= Dungeon.level.length()){
			return;
		}
		com.shatteredpixel.shatteredpixeldungeon.items.Heap heap = Dungeon.level.heaps.get( cell );
		if (heap == null){
			return;
		}
		for (com.shatteredpixel.shatteredpixeldungeon.items.Item item :
				new ArrayList<>( heap.items )){
			if (!(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon)){
				continue;
			}
			if (hero.belongings == null){
				return;
			}
			if (!item.collect( hero.belongings.backpack )){
				return;
			}
			com.shatteredpixel.shatteredpixeldungeon.journal.Catalog.setSeen( item.getClass() );
			com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.pickUp( item, cell );
			heap.remove( item );
			//拾取获得速度效果（3/4 回合）
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong( hero,
					com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste.class, lv >= 2 ? 4f : 3f );
			if (lv >= 2){
				//下回合扔出投掷武器不消耗回合
				MobFormTracker.setCounter( hero, "swiftFreeThrow", 1 );
			}
			onDravenAxePickedUp( hero );
			GLog.i( "急速转移：直接拾取了投掷武器（获得 " + (lv >= 2 ? 4 : 3) + " 回合速度）" );
			break;
		}
	}

	/** 急速转移+2：是否消耗「下回合投掷不消耗回合」标记（MissileWeapon.castDelay 调用）。 */
	public static boolean consumeSwiftFreeThrow( Hero hero ){
		if (hero == null || !MobForm.isActive() || MobForm.currentKind( hero ) != MobKind.SKELETON){
			return false;
		}
		if (MobFormTracker.counter( hero, "swiftFreeThrow" ) <= 0){
			return false;
		}
		MobFormTracker.setCounter( hero, "swiftFreeThrow", 0 );
		return true;
	}

	// ———— 僵尸·僵尸来袭（波次与召唤计时） ————

	private static final String KEY_ZOMBIE_WAVES_LEFT = "zombieWavesLeft";
	private static final String KEY_ZOMBIE_WAVE_TICK  = "zombieWaveTick";
	private static final String KEY_ZOMBIE_RAID_LV    = "zombieRaidLv";

	/** 僵尸来袭是否处于"持续中"（剩余波次>0 或 召唤单位计时>0）；供技能窗显示/防重复施放。 */
	public static boolean zombieRaidActive( Hero hero ){
		if (hero == null || !MobForm.isActive()){
			return false;
		}
		return MobFormTracker.counter( hero, KEY_ZOMBIE_WAVES_LEFT ) > 0
				|| MobFormTracker.summonTimer( hero, MobTalent.ZOMBIE_RAID ) > 0;
	}

	/** 僵尸来袭·追踪器每回合结算：召唤单位持续计时 + 每4回合触发一波增援。 */
	public static void onTrackerTickZombieRaid( Hero hero ){
		if (hero == null || !MobForm.isActive()){
			return;
		}
		//召唤单位持续计时（90 回合；跨变形继续走完）
		int left = MobFormTracker.summonTimer( hero, MobTalent.ZOMBIE_RAID );
		if (left > 0){
			MobFormTracker.setSummonTimer( hero, MobTalent.ZOMBIE_RAID, left - 1 );
			if (left - 1 <= 0){
				expireSummonedZombies();
				GLog.i( "僵尸来袭：召唤的僵尸已消散" );
			}
		}
		//波次增援仅在本形态为僵尸时推进（变形后剩余波次停止）
		int waves = MobFormTracker.counter( hero, KEY_ZOMBIE_WAVES_LEFT );
		if (waves <= 0){
			return;
		}
		if (MobForm.currentKind( hero ) != MobKind.ZOMBIE){
			return;
		}
		int tick = MobFormTracker.addCounter( hero, KEY_ZOMBIE_WAVE_TICK, 1 );
		if (tick < 4){
			return;
		}
		MobFormTracker.setCounter( hero, KEY_ZOMBIE_WAVE_TICK, 0 );
		spawnZombieWave( hero, MobFormTracker.counter( hero, KEY_ZOMBIE_RAID_LV ) );
		MobFormTracker.setCounter( hero, KEY_ZOMBIE_WAVES_LEFT, waves - 1 );
	}

	/** 僵尸来袭：开始增援（记录档位/波次/召唤计时；由技能入口调用）。 */
	public static void startZombieRaid( Hero hero, int lv ){
		MobFormTracker.setCounter( hero, KEY_ZOMBIE_RAID_LV, lv );
		//+1：总共2波；+2：总共3波
		MobFormTracker.setCounter( hero, KEY_ZOMBIE_WAVES_LEFT, (lv >= 2) ? 3 : 2 );
		MobFormTracker.setCounter( hero, KEY_ZOMBIE_WAVE_TICK, 0 );
		//召唤单位持续 90 回合
		MobFormTracker.setSummonTimer( hero, MobTalent.ZOMBIE_RAID, 90 );
	}

	/**
	 * 僵尸来袭：触发一波增援（在地图随机位置生成僵尸）。
	 * +1：每波 1 个；+2：每波 2 个，每个 10% 概率为装甲僵尸。
	 */
	public static void spawnZombieWave( Hero hero, int lv ){
		int count = (lv >= 2) ? 2 : 1;
		int spawned = 0;
		for (int i = 0; i < count; i++){
			MobAllyZombie z = spawnOneZombieAtRandom();
			if (z == null){
				break;
			}
			if (lv >= 2 && Random.Float() < 0.10f){
				z.makeArmored();
				z.applyArmorTint();
			}
			spawned++;
		}
		if (spawned > 0){
			GLog.p( "僵尸增援：一大波僵尸即将来袭（本波 " + spawned + " 只）" );
		}
	}

	/** 在地图随机位置生成 1 个召唤僵尸（找不到空格返回 null）。 */
	public static MobAllyZombie spawnOneZombieAtRandom(){
		if (Dungeon.level == null){
			return null;
		}
		ArrayList<Integer> cells = new ArrayList<>();
		for (int p = 0; p < Dungeon.level.length(); p++){
			if (Dungeon.level.passable[p] && !Dungeon.level.solid[p] && !Dungeon.level.avoid[p]
					&& Actor.findChar( p ) == null){
				cells.add( p );
			}
		}
		if (cells.isEmpty()){
			return null;
		}
		int cell = Random.element( cells );
		return spawnZombieAt( cell );
	}

	/** 在指定格生成 1 个召唤僵尸（HUNTING + 屏蔽升华增幅；返回实例）。 */
	public static MobAllyZombie spawnZombieAt( int cell ){
		MobAllyZombie z = new MobAllyZombie();
		z.state = z.HUNTING;
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect( z,
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge.AscensionBuffBlocker.class );
		com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add( z );
		com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation.appear( z, cell );
		return z;
	}

	/** 僵尸来袭：召唤计时到期 → 全体召唤僵尸消散（无尸体无掉落）。 */
	public static void expireSummonedZombies(){
		for (Char ch : Actor.chars()){
			if (ch instanceof MobAllyZombie && ch.isAlive()){
				((MobAllyZombie) ch).expire();
			}
		}
	}

	// ================================================================================================
	// ==================== 矮人武僧（2026-10-15 新怪 · 高阶池） ====================
	// ================================================================================================

	/** 当前形态是否为矮人武僧。 */
	public static boolean isMonk( Hero hero ){
		return hero != null && MobForm.isActive() && MobForm.currentKind( hero ) == MobKind.DWARF_MONK;
	}

	/** 是否空手（未装备近战武器）。 */
	public static boolean isUnarmed( Hero hero ){
		return hero != null && hero.belongings != null && hero.belongings.weapon() == null;
	}

	// ———— 格挡（被动 + 格挡天赋 + 完美格挡） ————

	/** 每场战斗格挡次数上限：基础 1 次；「格挡」+1/+2 为 2 次。 */
	private static int monkBlockCharges( Hero hero ){
		return levelOf( hero, MobTalent.MONK_BLOCK ) >= 1 ? 2 : 1;
	}

	/** 战斗结束：清除本场标记并移除"持续到战斗结束"的武僧护盾。 */
	public static void monkOnCombatEnd( Hero hero ){
		if (hero == null){
			return;
		}
		MobFormTracker.setCounter( hero, "monkBattle", 0 );
		MobFormTracker.setCounter( hero, "monkBlocksLeft", 0 );
		MobFormTracker.setCounter( hero, "monkHits", 0 );
		MonkCombatShield s = hero.buff( MonkCombatShield.class );
		if (s != null){
			s.detach();
		}
	}

	/** 新一场战斗首次受击时发放本场格挡次数（monkBattle==0 视作新战斗）。 */
	private static void monkEnsureBattleCharges( Hero hero ){
		if (MobFormTracker.counter( hero, "monkBattle" ) != 0){
			return;
		}
		MobFormTracker.setCounter( hero, "monkBattle", 1 );
		MobFormTracker.setCounter( hero, "monkBlocksLeft", monkBlockCharges( hero ) );
		MobFormTracker.setCounter( hero, "monkHits", 0 );
	}

	/**
	 * 矮人武僧·格挡（Char.damage 顶部钩子）：每场战斗完全格挡 1（+1/+2 时 2）次**物理**伤害
	 * （魔法/元素/持续伤害/饥饿等非物理来源不格挡）。
	 * 成功格挡后「完美格挡」：攻击者在 1 范围内则立刻反击一次（回合外）；+2 命中回复 8% 已损生命。
	 * 返回 0 = 已完全格挡；否则返回原伤害。
	 */
	public static int monkBlockDamage( Hero hero, int dmg, Object src ){
		if (hero == null || dmg <= 0 || !isMonk( hero )){
			return dmg;
		}
		//格挡只挡**物理**伤害（2026-10-16）：魔法/元素/持续伤害(DOT)/饥饿等非物理来源不格挡；
		//物理口径复用 BreakableMail.isPhysicalDamageSource（近战/远程/投掷/物理陷阱/坠落算物理）。
		if (!com.shatteredpixel.shatteredpixeldungeon.items.armor.BreakableMail.isPhysicalDamageSource( src )){
			return dmg;
		}
		monkEnsureBattleCharges( hero );
		if (MobFormTracker.counter( hero, "monkBlocksLeft" ) <= 0){
			return dmg;
		}
		MobFormTracker.addCounter( hero, "monkBlocksLeft", -1 );

		com.watabou.noosa.audio.Sample.INSTANCE.play(
				com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.DUELIST_BLOCK );
		if (hero.sprite != null){
			hero.sprite.showStatus( CharSprite.POSITIVE, "格挡!" );
		}
		GLog.p( "格挡：格挡了 " + dmg + " 点伤害" );

		//完美格挡：成功格挡后立刻反击（回合外；仅"命中时"回血）
		final int perfect = levelOf( hero, MobTalent.MONK_PERFECT_BLOCK );
		Char attacker = src instanceof Char ? (Char) src : null;
		if (perfect > 0 && attacker != null && attacker.isAlive()
				&& Dungeon.level != null
				&& Dungeon.level.distance( hero.pos, attacker.pos ) <= 1){
			boolean counterHit = hero.attack( attacker );
			if (perfect >= 2 && counterHit && hero.HP < hero.HT){
				int heal = Math.max( 1, Math.round( (hero.HT - hero.HP) * 0.08f ) );
				heal = Math.min( heal, hero.HT - hero.HP );
				if (heal > 0){
					hero.HP += heal;
					if (hero.sprite != null){
						hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( heal ), FloatingText.HEALING );
					}
				}
			}
		}
		return 0;
	}

	/** 格挡+2：近战命中累计（每 10 次给回 1 次格挡机会）。 */
	public static void monkCountMeleeHit( Hero hero ){
		if (hero == null || levelOf( hero, MobTalent.MONK_BLOCK ) < 2){
			return;
		}
		monkAddHitCount( hero, 1 );
	}

	private static void monkAddHitCount( Hero hero, int add ){
		int hits = MobFormTracker.addCounter( hero, "monkHits", add );
		if (hits >= 10){
			MobFormTracker.addCounter( hero, "monkHits", -10 );
			//刷新 1 次格挡机会（同时确保本场已初始化，避免被 ensure 覆盖）
			MobFormTracker.setCounter( hero, "monkBattle", 1 );
			MobFormTracker.addCounter( hero, "monkBlocksLeft", 1 );
			GLog.p( "格挡：命中 10 次，刷新 1 次格挡机会" );
		}
	}

	// ———— 空手道 ————

	/** 空手道：空手时近战额外伤害（1~12 / 1~22）；0=无。 */
	public static int monkUnarmedBonus( Hero hero ){
		int lv = levelOf( hero, MobTalent.MONK_KARATE );
		if (lv <= 0 || !isUnarmed( hero )){
			return 0;
		}
		return Random.NormalIntRange( 1, (lv >= 2) ? 22 : 12 );
	}

	/** 空手道+2：空手时攻速乘区（1.25）。 */
	public static float monkAttackSpeedMultiplier( Hero hero ){
		return (levelOf( hero, MobTalent.MONK_KARATE ) >= 2 && isUnarmed( hero )) ? 1.25f : 1f;
	}

	/** 空手道+2：空手时闪避乘区（1.15）。 */
	public static float monkDodgeMultiplier( Hero hero ){
		return (levelOf( hero, MobTalent.MONK_KARATE ) >= 2 && isUnarmed( hero )) ? 1.15f : 1f;
	}

	// ———— 迅捷步伐 ————

	/** 迅捷步伐：近战命中时获得「1 回合瞬间移动」（冷却 3/2）。 */
	public static void monkSwiftStepOnHit( Hero hero ){
		int lv = levelOf( hero, MobTalent.MONK_SWIFT_STEP );
		if (lv <= 0 || MobFormTracker.cooldownOf( hero, MobTalent.MONK_SWIFT_STEP ) > 0){
			return;
		}
		com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.BlinkBuff b =
				Buff.affect( hero, com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.BlinkBuff.class );
		b.setup( 1f );
		MobFormTracker.setCooldown( hero, MobTalent.MONK_SWIFT_STEP, (lv >= 2) ? 2 : 3 );
		GLog.i( "迅捷步伐：获得 1 回合瞬间移动" );
	}

	// ———— 双拳模式（开关） ————

	/** 双拳模式是否开启。 */
	public static boolean monkTwinFistOn( Hero hero ){
		return isMonk( hero ) && MobFormTracker.counter( hero, "monkTwinFist" ) > 0;
	}

	/** 双拳模式开关（再次激活取消）；返回切换后的状态。 */
	public static boolean monkTwinFistToggle( Hero hero ){
		int v = MobFormTracker.counter( hero, "monkTwinFist" );
		MobFormTracker.setCounter( hero, "monkTwinFist", v > 0 ? 0 : 1 );
		boolean on = v <= 0;
		GLog.p( on ? "双拳模式：开启（空手攻击将造成 50%/60% 伤害后再攻击一次）"
				: "双拳模式：已取消" );
		return on;
	}

	/** 双拳模式第二段伤害比例（0=未开启或非空手；否则 0.5/0.6）。 */
	public static float monkTwinFistPct( Hero hero ){
		if (!monkTwinFistOn( hero ) || !isUnarmed( hero )){
			return 0f;
		}
		return (levelOf( hero, MobTalent.MONK_TWIN_FIST ) >= 2) ? 0.6f : 0.5f;
	}

	// ———— 蓄能拳击 ————

	/** 蓄能拳击+2：下一次近战攻击 +1 攻击距离（KindOfWeapon.canReach 读取）。 */
	public static int monkReachBonus( Hero hero ){
		return isMonk( hero ) ? MobFormTracker.counter( hero, "monkReach" ) : 0;
	}

	/** 蓄能拳击+2：写入「+1 攻击距离」待生效标记。 */
	public static void setMonkReach( Hero hero ){
		MobFormTracker.setCounter( hero, "monkReach", 1 );
	}

	/** 蓄能拳击+2：消耗「+1 攻击距离」标记（近战命中/落空后）。 */
	public static void consumeMonkReach( Hero hero ){
		if (MobFormTracker.counter( hero, "monkReach" ) > 0){
			MobFormTracker.setCounter( hero, "monkReach", 0 );
		}
	}

	/** 蓄能拳击：获得"持续到战斗结束"的护盾（12/15 点；重复使用取较大值刷新）。 */
	public static void monkGrantCombatShield( Hero hero, int amount ){
		if (hero == null || amount <= 0){
			return;
		}
		MonkCombatShield s = Buff.affect( hero, MonkCombatShield.class );
		if (s.shielding() < amount){
			s.setShield( amount );
		}
	}

	/** 武僧·蓄能拳击护盾：持续到战斗结束（由 monkOnCombatEnd 显式移除）。 */
	public static class MonkCombatShield extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff {

		{
			type = buffType.POSITIVE;
			detachesAtZero = true;
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.NONE;
		}

		@Override
		public String name(){
			return "蓄能护盾";
		}

		@Override
		public String desc(){
			return "蓄能拳击获得的护盾（持续到战斗结束）。";
		}

		@Override
		public boolean act(){
			spend( TICK );
			return true;
		}
	}

	// ———— 腾空踢 ————

	/** 腾空踢：标记落点 + 自身进入漂浮 1 回合（下回合由追踪器结算位移与范围伤害）。 */
	public static void startMonkSkyKick( Hero hero, int cell, int lv ){
		MobFormTracker.setCounter( hero, "monkSkyCell", cell + 1 );	//+1 以 0 表示"无"
		MobFormTracker.setCounter( hero, "monkSkyLv", lv );
		Buff.affect( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Levitation.class, 1f );
	}

	/** 腾空踢：追踪器每回合结算（若已标记落点 → 位移过去并对 1 范围敌人造成范围伤害）。 */
	public static void onTrackerTickMonk( Hero hero ){
		if (hero == null || !MobForm.isActive()){
			return;
		}
		int marked = MobFormTracker.counter( hero, "monkSkyCell" );
		if (marked <= 0){
			return;
		}
		MobFormTracker.setCounter( hero, "monkSkyCell", 0 );
		if (!isMonk( hero )){
			return;
		}
		int cell = marked - 1;
		int lv = MobFormTracker.counter( hero, "monkSkyLv" );
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()
				|| Actor.findChar( cell ) != null || !Dungeon.level.passable[cell]){
			GLog.w( "腾空踢：落点已不可用" );
			return;
		}
		//位移到落点
		com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormSkillFuncs.moveHeroPublic( hero, cell );
		//对 1 范围敌人造成 12~24 / 12~32 物理伤害（命中基于当前命中率）
		int dmgMax = (lv >= 2) ? 32 : 24;
		int hits = 0;
		for (Char ch : Actor.chars()){
			if (ch == null || ch == hero || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY){
				continue;
			}
			if (Dungeon.level.distance( hero.pos, ch.pos ) > 1){
				continue;
			}
			boolean hit = Random.Float() * hero.attackSkill( ch ) > ch.defenseSkill( hero );
			if (!hit){
				if (ch.sprite != null){
					ch.sprite.showStatus( CharSprite.NEUTRAL, "闪避" );
				}
				continue;
			}
			ch.damageFromPhysicalAttack( Random.NormalIntRange( 12, dmgMax ), hero );
			hits++;
		}
		GLog.p( "腾空踢：落点冲击命中 " + hits + " 个敌人" );
	}

	// ================================================================================================
	// ==================== 黑暗骑士兽人（2026-10-18 新怪 · 高阶池） ====================
	// 硬门槛：全部入口内部经 levelOf / isDarkKnightOrc 自校验（挑战激活 && 当前形态 == DARK_KNIGHT_ORC）；
	// 非本挑战/未变形/其它形态一律零行为变化。
	// ================================================================================================

	/** 当前形态是否为黑暗骑士兽人（硬门槛）。 */
	public static boolean isDarkKnightOrc( Hero hero ){
		return hero != null && MobForm.isActive() && MobForm.currentKind( hero ) == MobKind.DARK_KNIGHT_ORC;
	}

	/** 目标是否为 BOSS（项目图鉴 BOSS 区清单判定，口径同 DarkOrcSquire / DarkKnightSword）。 */
	private static boolean isBossChar( Char ch ){
		return ch != null && com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary.BOSSES
				.entities().contains( ch.getClass() );
	}

	// ———— ① 黑暗之魂（主动技能，入口 MobFormSkillFuncs.useDarkSoul） ————

	/** 英雄持有的黑暗之剑（背包/装备位任一；无=null）。 */
	public static com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkKnightSword findDarkKnightSword( Hero hero ){
		if (hero == null || hero.belongings == null){
			return null;
		}
		for (Item it : hero.belongings){
			if (it instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkKnightSword){
				return (com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkKnightSword) it;
			}
		}
		return null;
	}

	/**
	 * 黑暗之魂：该物品是否可作为"灵魂"被消耗。
	 * 条件：背包/装备位中的武器；**排除黑暗之剑自身**；排除已装备的武器（避免删除/卸装异常）；
	 * 排除投掷类武器（玩家口径 2026-11-01：投掷物是消耗品，不该被"消耗武器"顺手吃掉）。
	 */
	public static boolean canConsumeAsSoul( Hero hero, Item item ){
		if (hero == null || item == null){
			return false;
		}
		if (!(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon)){
			return false;
		}
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkKnightSword){
			return false;
		}
		//投掷类武器（飞刀/飞斧/标枪等）不能当灵魂
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon){
			return false;
		}
		return !item.isEquipped( hero );
	}

	/** 黑暗之魂：背包内是否至少有一把可消耗武器（无 → 提示且不消耗回合/冷却）。 */
	public static boolean hasSoulWeapon( Hero hero ){
		if (hero == null || hero.belongings == null){
			return false;
		}
		for (Item it : hero.belongings){
			if (canConsumeAsSoul( hero, it )){
				return true;
			}
		}
		return false;
	}

	/**
	 * 黑暗之魂：真实删除被选武器 → 黑暗之剑永久 +2 最大攻击力，并按"被消耗武器等级 × 每级随机值"再加
	 * （+1 档每级 0~1；+2 档每级 1）。
	 * 若被消耗武器带诅咒 → 黑暗之剑附加随机一种诅咒（沿用武器诅咒附魔机制：Weapon.Enchantment.randomCurse）。
	 * @return 是否成功（成功即由技能入口设置 50 回合冷却并消耗回合）
	 */
	public static boolean consumeSoulWeapon( Hero hero, Item weapon, int lv ){
		if (lv <= 0 || !canConsumeAsSoul( hero, weapon )){
			return false;
		}
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkKnightSword sword = findDarkKnightSword( hero );
		if (sword == null){
			GLog.w( "黑暗之魂：你没有黑暗之剑" );
			return false;
		}
		int wlvl = Math.max( 0, ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon) weapon).level() );
		//+1：每级 0~1；+2：每级 1（= 等级本身）
		int extra = (lv >= 2) ? wlvl : Random.NormalIntRange( 0, wlvl );
		boolean wasCursed = weapon.cursed;

		//真实删除（二次确认由技能入口的 WndOptions 负责）
		weapon.detach( hero.belongings.backpack );
		sword.addSoulBonus( 2 + extra );

		//被消耗武器带诅咒 → 黑暗之剑附加随机诅咒（避免与已有诅咒重复）
		if (wasCursed){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment curse =
					(sword.enchantment != null)
							? com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment
									.randomCurseFor( sword, sword.enchantment.getClass() )
							: com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment.randomCurseFor( sword );
			sword.enchant( curse );
			sword.cursed = true;
			sword.cursedKnown = true;
			GLog.w( "黑暗之魂：黑暗之剑被附加了随机诅咒（" + curse.name() + "）" );
		}
		Item.updateQuickslot();
		GLog.p( "黑暗之魂：黑暗之剑攻击力 +" + (2 + extra) + "（累计 +" + sword.soulBonus() + "）" );
		return true;
	}

	// ———— ② 黑暗之铠（Char.damage 顶部挂钩） ————

	/**
	 * 黑暗之铠：该形态受到**物理**伤害时，在 DR 与护盾之前先 ×0.85（+1）/ ×0.70（+2）。
	 * 物理口径复用 BreakableMail.isPhysicalDamageSource（近战/远程/投掷/物理陷阱/坠落）。
	 * 非本形态/未点/非物理一律返回原伤害。
	 */
	public static int darkArmorReduce( Hero hero, int dmg, Object src ){
		int lv = levelOf( hero, MobTalent.DARK_ARMOR );
		if (lv <= 0 || dmg <= 0){
			return dmg;
		}
		if (!com.shatteredpixel.shatteredpixeldungeon.items.armor.BreakableMail.isPhysicalDamageSource( src )){
			return dmg;
		}
		return Math.max( 0, Math.round( dmg * ((lv >= 2) ? 0.70f : 0.85f) ) );
	}

	// ———— ③ 幽患之径（主动技能，入口 MobFormSkillFuncs.useDarkPath；移速挂钩） ————

	/** 幽患之径：自身站在黑雾中时的移速乘区（1.5/2.0）；不在雾中/未点=1。 */
	public static float darkPathSpeedMultiplier( Hero hero ){
		int lv = levelOf( hero, MobTalent.DARK_PATH );
		if (lv <= 0 || hero == null
				|| !com.shatteredpixel.shatteredpixeldungeon.actors.blobs.DarkFogField.inFog( hero )){
			return 1f;
		}
		return (lv >= 2) ? 2f : 1.5f;
	}

	// ———— ④ 腐化（英雄阵营击杀回调，Mob.die 尾部挂钩） ————

	/**
	 * 腐化：英雄阵营击杀"可腐化"怪物时掷概率 +5%/+10%（敌人处于黑雾中额外 +5%/+10% → 合计 10%/20%），
	 * 成功后沿用原版腐化法杖口径把该怪变成友方：
	 *   可腐化判定 = 非 BOSS/小BOSS && 不免疫 Corruption && 未处于 Corruption/Doom 状态；
	 *   变友方 = Multiplicity.duplicate 复制一只（保留数值）→ GameScene.add → Corruption.corruptionHeal → Buff.affect(Corruption)。
	 * 仅在"英雄阵营击杀"（heroAligned）且当前形态为黑暗骑士兽人时结算。
	 */
	public static void onMobKilledDarkCorruption( Mob mob, boolean heroAligned, int pos ){
		Hero hero = Dungeon.hero;
		if (hero == null || mob == null || !heroAligned || Dungeon.level == null){
			return;
		}
		int lv = levelOf( hero, MobTalent.DARK_CORRUPTION );
		if (lv <= 0){
			return;
		}
		//可腐化判定（原版口径）：BOSS/小BOSS 与免疫腐化者不触发
		if (Char.hasProp( mob, Char.Property.BOSS ) || Char.hasProp( mob, Char.Property.MINIBOSS )){
			return;
		}
		if (mob.isImmune( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption.class )){
			return;
		}
		if (mob.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption.class ) != null
				|| mob.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom.class ) != null){
			return;
		}
		//基础概率 5%/10%；敌人处于黑雾中额外 +5%/+10%
		float chance = (lv >= 2) ? 0.10f : 0.05f;
		if (com.shatteredpixel.shatteredpixeldungeon.actors.blobs.DarkFogField.inFog( pos )){
			chance += (lv >= 2) ? 0.10f : 0.05f;
		}
		if (Random.Float() >= chance){
			return;
		}
		//复制一只（保留数值/等级），转友方并施加原版 Corruption
		Mob corrupted = com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Multiplicity.duplicate( mob );
		if (corrupted == null){
			return;
		}
		corrupted.timeToNow();
		corrupted.pos = pos;
		com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add( corrupted );
		Dungeon.level.occupyCell( corrupted );
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption.corruptionHeal( corrupted );
		Buff.affect( corrupted, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption.class );
		if (Dungeon.level.heroFOV != null && pos >= 0 && pos < Dungeon.level.heroFOV.length
				&& Dungeon.level.heroFOV[pos]){
			com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter.get( pos )
					.burst( com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle.CURSE, 6 );
			com.watabou.noosa.audio.Sample.INSTANCE.play(
					com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.CURSED );
		}
		GLog.p( "腐化：敌人被黑暗侵蚀，成为你的盟友！" );
	}

	// ———— ⑤ 残忍（近战命中链路，onHeroMeleeHit 末尾） ————

	/** 残忍：近战命中非 BOSS 怪物时 2%（+1）/4%（+2）概率造成 999 点物理伤害，并播放红×斩杀特效。 */
	private static void darkKnightCruelty( Hero hero, Char enemy ){
		int lv = levelOf( hero, MobTalent.CRUELTY );
		if (lv <= 0 || enemy == null || !enemy.isAlive() || isBossChar( enemy )){
			return;
		}
		if (Random.Float() >= ((lv >= 2) ? 0.04f : 0.02f)){
			return;
		}
		com.shatteredpixel.shatteredpixeldungeon.effects.ExecutionX.show( enemy.pos );
		GLog.p( "残忍：斩杀了 " + enemy.name() + "！" );
		enemy.damage( 999, hero );
	}

	// ———— ⑥ 血斩（主动技能，入口 MobFormSkillFuncs.useBloodSlash） ————

	/** 血斩：激活后下一次近战攻击 +1（+1）/ +2（+2）攻击距离（KindOfWeapon.canReach 读取）。 */
	public static int bloodSlashReachBonus( Hero hero ){
		int lv = levelOf( hero, MobTalent.BLOOD_SLASH );
		if (lv <= 0 || MobFormTracker.counter( hero, "bloodSlashArmed" ) <= 0){
			return 0;
		}
		return (lv >= 2) ? 2 : 1;
	}

	/** 血斩：写入「下次近战攻击有效」待生效标记（命中后由 onHeroAttackProcMobForm 消耗）。 */
	public static void armBloodSlash( Hero hero ){
		MobFormTracker.setCounter( hero, "bloodSlashArmed", 1 );
	}

	// ———— ⑦ 黑暗之锤（暴击率 + 溢出转爆伤） ————

	/** 黑暗之锤：该形态暴击率加成（0.08/0.15；非本形态/未点=0）。 */
	public static float darkHammerCritChanceBonus( Hero hero ){
		int lv = levelOf( hero, MobTalent.DARK_HAMMER );
		if (lv <= 0){
			return 0f;
		}
		return (lv >= 2) ? 0.15f : 0.08f;
	}

	/**
	 * 黑暗之锤：暴击率**溢出**（总暴击率 &gt; 100%）部分按每 4%（+1）/3%（+2）转化为 +1% 爆伤倍率（基点 1.5）。
	 * 总暴击率口径与 playerCritChance 同源：武器词条暴击率 + 种子暴击 +35% + 黑暗之锤加成。
	 * @return 加在 1.5 基点上的倍率增量（0=无溢出/非本形态）
	 */
	public static float darkHammerCritMultiplierBonus( Hero hero, Item attacking ){
		int lv = levelOf( hero, MobTalent.DARK_HAMMER );
		if (lv <= 0 || hero == null || hero.belongings == null){
			return 0f;
		}
		Item wep = (attacking != null) ? attacking : hero.belongings.attackingWeapon();
		float total = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.critChance( wep )
				+ com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.seedCritBonusChance()
				+ ((lv >= 2) ? 0.15f : 0.08f);
		float over = Math.max( 0f, total - 1f );
		if (over <= 0f){
			return 0f;
		}
		int step = (lv >= 2) ? 3 : 4;
		return over * 100f / step * 0.01f;
	}

	// ———— ⑧ 进食格挡（Food.execute / Food.eatingTime / Hero.defenseProc 挂钩） ————

	/** 进食格挡：进食只花费 1 回合（Food.eatingTime 调用）。 */
	public static boolean eatingBlockQuickEat( Hero hero ){
		return levelOf( hero, MobTalent.EATING_BLOCK ) > 0;
	}

	/** 进食格挡：开始进食时挂 1 回合状态（期间物理伤害 100% 格挡 1 次 / 2 次；Food.execute 调用）。 */
	public static void onFoodEatStart( Hero hero ){
		int lv = levelOf( hero, MobTalent.EATING_BLOCK );
		if (lv <= 0){
			return;
		}
		EatingBlock b = Buff.affect( hero, EatingBlock.class, 1f );
		if (b != null){
			b.charges = (lv >= 2) ? 2 : 1;
		}
	}

	/**
	 * 进食格挡：进食回合内 100% 格挡**物理**伤害（无额度上限；至多 1 次 / 2 次），
	 * 用完或回合结束失效。入口为 Hero.defenseProc（带形态硬门槛分支）。
	 * @return 0 = 已完全格挡；否则返回原伤害
	 */
	public static int eatingBlockReduce( Hero hero, int dmg, Object src ){
		if (hero == null || dmg <= 0){
			return dmg;
		}
		EatingBlock b = hero.buff( EatingBlock.class );
		if (b == null || b.charges <= 0){
			return dmg;
		}
		if (levelOf( hero, MobTalent.EATING_BLOCK ) <= 0){
			b.detach();	//换形态后余留实例不作数
			return dmg;
		}
		if (!com.shatteredpixel.shatteredpixeldungeon.items.armor.BreakableMail.isPhysicalDamageSource( src )){
			return dmg;	//只格挡物理伤害
		}
		b.charges--;
		if (hero.sprite != null){
			hero.sprite.showStatus( CharSprite.POSITIVE, "格挡!" );
		}
		GLog.p( "进食格挡：格挡了 " + dmg + " 点伤害（剩余 " + Math.max( 0, b.charges ) + " 次）" );
		if (b.charges <= 0){
			b.detach();
		}
		return 0;
	}

	// ==================== 雪原哥布林（2026-10-18 新增 · 低级池 A（投石）/ 初始池 B（木棒）、C（长矛）） ====================

	/** 棉衣 +1：免疫冰冻（Frost）。 */
	public static boolean goblinFreezeImmune( Hero hero ){
		return MobFormHooks.isGoblinForm( hero ) && levelOf( hero, MobTalent.GOBLIN_COTTON ) > 0;
	}

	/** 棉衣 +2：额外免疫冰面减速（Chill 冻伤，最多 −50% 移速）。 */
	public static boolean goblinChillImmune( Hero hero ){
		return MobFormHooks.isGoblinForm( hero ) && levelOf( hero, MobTalent.GOBLIN_COTTON ) >= 2;
	}

	// ———— 吃饱了就打人（Food.eatingTime / Food.execute / 命中附伤） ————

	/** 吃饱了就打人：食用食物只花费 1 回合（Food.eatingTime 调用）。 */
	public static boolean goblinQuickEat( Hero hero ){
		return levelOf( hero, MobTalent.GOBLIN_FULL_ATTACK ) > 0;
	}

	/** 吃饱了就打人：进食后登记"下 N 次攻击额外附伤"（Food.execute 调用）。 */
	public static void onFoodEatStartGoblin( Hero hero ){
		int lv = levelOf( hero, MobTalent.GOBLIN_FULL_ATTACK );
		if (lv <= 0){
			return;
		}
		MobFormTracker.setCounter( hero, "goblinFullAttack", (lv >= 2) ? 3 : 2 );
	}

	/** 吃饱了就打人：近战命中消耗 1 层（实际结算在 onHeroAttackProcMobForm 内）。 */

	// ———— 敲头（命中前掷点 → 本次必定暴击；命中后施加眩晕） ————

	/** 敲头"锤类"清单（名称含"锤"者；含投掷锤）。 */
	private static boolean isHammerWeapon( com.shatteredpixel.shatteredpixeldungeon.items.Item wep ){
		return wep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Mace
				|| wep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SmallHammer
				|| wep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WarHammer
				|| wep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HeavyHammer
				|| wep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ClawHammer
				|| wep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergizedWarhammer
				|| wep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DiamondGreatHammer
				|| wep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingHammer;
	}

	/**
	 * 敲头：攻击命中判定**之前**掷点（由 Char.attack 的暴击段调用）。
	 * 命中概率则登记待施加眩晕回合数并返回 true ⇒ 本次攻击必定暴击；
	 * 未命中（attackProc 不触发）时，下次攻击掷点会先把残留标记清零。
	 */
	public static boolean goblinHammerStunPreRoll( Hero hero ){
		if (hero == null || hero.belongings == null){
			return false;
		}
		//每次攻击前清掉上一次未命中残留的待生效眩晕
		MobFormTracker.setCounter( hero, "goblinStunArmed", 0 );
		int lv = levelOf( hero, MobTalent.GOBLIN_HAMMER_STUN );
		if (lv <= 0){
			return false;
		}
		if (!isHammerWeapon( hero.belongings.attackingWeapon() )){
			return false;
		}
		if (Random.Float() >= ((lv >= 2) ? 0.08f : 0.05f)){
			return false;
		}
		MobFormTracker.setCounter( hero, "goblinStunArmed", (lv >= 2) ? 2 : 1 );
		return true;
	}

	/** 敲头：本次攻击已判定为必定暴击时，命中后施加眩晕 1（+1）/2（+2）回合。 */
	public static void goblinHammerStunOnHit( Hero hero, Char enemy ){
		if (hero == null){
			return;
		}
		int armed = MobFormTracker.counter( hero, "goblinStunArmed" );
		if (armed <= 0){
			return;
		}
		MobFormTracker.setCounter( hero, "goblinStunArmed", 0 );
		if (enemy != null && enemy.isAlive()){
			Buff.affect( enemy, Paralysis.class, armed );
		}
	}

	// ———— 冲锋（战斗开始给速度；朝敌人移动则延长） ————

	/** 冲锋：战斗开始时获得 1 回合速度（Haste）。 */
	public static void goblinChargeOnCombatStart( Hero hero ){
		if (levelOf( hero, MobTalent.GOBLIN_CHARGE ) > 0){
			Buff.prolong( hero, Haste.class, 1f );
		}
	}

	/** 冲锋：追踪器每回合调用——本回合相较上回合更接近敌人（=朝敌人移动）则延长速度。 */
	public static void onTrackerTickGoblinCharge( Hero hero ){
		int lv = levelOf( hero, MobTalent.GOBLIN_CHARGE );
		if (lv <= 0 || hero.buff( Haste.class ) == null){
			return;
		}
		int dist = nearestEnemyDistance( hero );
		int last = MobFormTracker.counter( hero, "goblinChargeDist" );
		MobFormTracker.setCounter( hero, "goblinChargeDist", Math.max( 0, dist ) );
		if (dist < 0 || last <= 0 || dist >= last){
			return;
		}
		Buff.prolong( hero, Haste.class, (lv >= 2) ? 2f : 1f );
	}

	/** 最近的敌对存活单位距离（无敌人返回 -1）。 */
	private static int nearestEnemyDistance( Hero hero ){
		if (hero == null || Dungeon.level == null){
			return -1;
		}
		int best = -1;
		for (Char ch : Actor.chars()){
			if (ch == null || ch == hero || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY){
				continue;
			}
			int d = Dungeon.level.distance( hero.pos, ch.pos );
			if (best < 0 || d < best){
				best = d;
			}
		}
		return best;
	}

	// ———— 长矛投掷 / 有备无患 / 穿透（C 形态） ————

	/** 矛类清单：名称含"矛"的近战/投掷武器 + 三叉戟系（与 CONSENSUS §1.5 一致）。 */
	public static boolean isSpearWeapon( com.shatteredpixel.shatteredpixeldungeon.items.Item it ){
		return it instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Spear
				|| it instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PlainSpear
				|| it instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BarbedSpear
				|| it instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Glaive
				|| it instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SpiritSpear
				|| it instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SilverSpear
				|| it instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GrowthSpear
				|| it instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IronTrident
				|| it instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IncompleteTrident
				|| it instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PoseidonTrident
				|| it instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingSpear;
	}

	/** 穿透（雪原哥布林·长矛）：矛类投出时的额外穿透层数（+1：1；+2：2；否则 0）。 */
	public static int spearPierceBonus( com.shatteredpixel.shatteredpixeldungeon.items.Item thrown ){
		Hero hero = Dungeon.hero;
		int lv = levelOf( hero, MobTalent.SPEAR_PIERCE );
		if (lv <= 0 || !MobFormHooks.isGoblinForm( hero )){
			return 0;
		}
		if (!isSpearWeapon( thrown )){
			return 0;
		}
		return (lv >= 2) ? 2 : 1;
	}

	/** 穿透：被天赋穿透命中的**后续**目标伤害衰减系数（+1：0.7；+2：0.8；否则 1）。 */
	public static float spearPierceFollowupFactor( Hero hero ){
		int lv = levelOf( hero, MobTalent.SPEAR_PIERCE );
		if (lv <= 0){
			return 1f;
		}
		return (lv >= 2) ? 0.8f : 0.7f;
	}

	/** 长矛投掷 +2：投出的矛命中敌人时附加残废 3 回合（投掷武器路径，见 MissileWeapon.onThrow）。 */
	public static void onHeroSpearThrowHit( Char thrower, Char enemy ){
		if (!(thrower instanceof Hero) || enemy == null || !enemy.isAlive()){
			return;
		}
		Hero hero = (Hero) thrower;
		int lv = levelOf( hero, MobTalent.SPEAR_THROW_ANY );
		if (lv < 2 || !MobFormHooks.isGoblinForm( hero )){
			return;
		}
		Buff.affect( enemy, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple.class, 3f );
	}

	/**
	 * 长矛投掷 / 穿透（**近战矛**投出路径：`Item.cast → Item.onThrow`）。
	 *
	 * ★为什么必须单独接这条路径：近战矛（Spear/PlainSpear/…）不是 `MissileWeapon`，
	 *   原版投出只走 `Item.cast → Item.onThrow`，**既不结算伤害也不触发任何 MissileWeapon 钩子**；
	 *   只有 `ThrowingSpear` 才走 `MissileWeapon.onThrow`。故此处负责：
	 *   ① 「长矛投掷 +1/+2」：命中判定 → 造成该矛的武器伤害（+2 另附残废 3 回合）；
	 *   ② 「穿透 +1/+2」：沿弹道继续命中后续敌人，伤害按 0.7（+1）/0.8（+2）衰减；
	 *   ③ 「长矛投掷」：扔出长矛时复制并装备（5/10 回合，拾回任意矛即消失）。
	 * 全部内建硬门槛：非本挑战 / 非哥布林形态 / 对应天赋未点 → 原版行为完全不变。
	     */
	public static boolean onHeroMeleeSpearThrow( Char thrower, com.shatteredpixel.shatteredpixeldungeon.items.Item thrown, int cell ){
		if (!(thrower instanceof Hero) || thrown == null
				|| !MobFormHooks.isGoblinForm( (Hero) thrower )){
			return false;
		}
		Hero hero = (Hero) thrower;
		if (!isSpearWeapon( thrown )
				|| !(thrown instanceof com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon)){
			return false;
		}

		//① 命中判定 + 伤害（仅「长矛投掷」≥1 才能把矛当投掷物造成伤害）
		int throwLv = levelOf( hero, MobTalent.SPEAR_THROW_ANY );
		Char enemy = Actor.findChar( cell );
		if (throwLv > 0 && enemy != null && enemy != hero
				&& enemy.alignment == Char.Alignment.ENEMY && enemy.isAlive()){
			if (!Char.hit( hero, enemy, false )){
				if (enemy.sprite != null){
					enemy.sprite.showStatus(
							com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.NEUTRAL, enemy.defenseVerb() );
				}
			} else {
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility.dispel( hero );
				com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon wep =
						(com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon) thrown;
				//「长矛投掷」：只有武器基础伤害，不触发附魔/词条附伤/武器特效/暴击
				int dmg = wep.damageRoll( hero );
				enemy.damageFromPhysicalAttack( dmg, thrown );
				enemy.critDamageFloat = false;
				//② 「长矛投掷 +2」：命中附加残废 3 回合
				onHeroSpearThrowHit( hero, enemy );
				//③ 穿透：+1/+2 层，后续敌人伤害衰减
				meleeSpearPierce( hero, thrown, cell );
			}
		}

		//④ 长矛投掷：扔出长矛时复制扔出的长矛并装备（5/10 回合或拾取矛后消失）。
		//原始矛照常落地/按形态绑定规则销毁；复制体由 onHeroSpearThrown 统一发放与计时。
		if (throwLv > 0){
			onHeroSpearThrown( hero, thrown );
		}
		return false;
	}

	/**
	 * 有备无患（2026-10-30 改版）：BOSS 封房时在 BOSS 房内预埋 1（+1）/2（+2）个**埋藏的雪宝箱**。
	 *
	 * 口径：
	 *  · 仅主分支 BOSS 层（5/10/15/20/25/30）的 `Level.seal()` 首次锁房时执行；
	 *  · 雪宝箱初始不可见/不可交互，需**主动搜索**或**探地卷轴**显型（见 Heap.bury/revealBuried）；
	 *  · 放置点优先取「地图可通行区域质心附近」，并避开入口/出口、单位、已有物品堆与危险格；
	 *  · 同一层已存在埋藏雪宝箱则直接跳过（读档/重复封房不会重复生成）。
	 */
	public static void trySpawnSpareSnowChests( com.shatteredpixel.shatteredpixeldungeon.levels.Level level, Hero hero ){
		if (level == null || hero == null
				|| !MobForm.isActive() || Dungeon.branch != 0 || !Dungeon.bossLevel()){
			return;
		}
		if (!MobFormHooks.isGoblinForm( hero )){
			return;
		}
		int lv = levelOf( hero, MobTalent.SPEAR_SPARE_COPY );
		if (lv <= 0){
			return;
		}

		//幂等：本层只要是「有备无患」生成的埋藏雪宝箱（无论已揭示/已打开），都不再补生成
		for (com.shatteredpixel.shatteredpixeldungeon.items.Heap h : level.heaps.valueList()){
			if (h.snowChest && h.buried){
				return;
			}
		}

		int count = (lv >= 2) ? 2 : 1;
		int w = level.width();

		//质心（所有可通行、非危险格的坐标平均值）——BOSS 房通常位于地图中部的可战斗区域
		long sx = 0, sy = 0;
		int total = 0;
		for (int cell = 0; cell < level.length(); cell++){
			if (spareChestCandidate( level, hero, cell )){
				sx += cell % w;
				sy += cell / w;
				total++;
			}
		}
		if (total == 0){
			return;
		}
		int cx = (int)(sx / total);
		int cy = (int)(sy / total);

		int[] chosen = new int[count];
		int found = 0;
		for (int i = 0; i < count; i++){
			int best = -1;
			int bestScore = Integer.MAX_VALUE;
			//第一轮：距质心近 + 距英雄 2~12 格，且与已选格至少隔 2 格（两个箱子不会挤在同一处）
			for (int cell = 0; cell < level.length(); cell++){
				if (!spareChestCandidate( level, hero, cell )){
					continue;
				}
				int x = cell % w, y = cell / w;
				int hd = Math.max( Math.abs( x - hero.pos % w ), Math.abs( y - hero.pos / w ) );
				if (hd < 2 || hd > 12){
					continue;
				}
				boolean tooClose = false;
				for (int j = 0; j < found; j++){
					int ox = chosen[j] % w, oy = chosen[j] / w;
					if (Math.max( Math.abs( x - ox ), Math.abs( y - oy ) ) < 2){
						tooClose = true;
						break;
					}
				}
				if (tooClose){
					continue;
				}
				int score = Math.abs( x - cx ) + Math.abs( y - cy );
				score = score * 3 + Math.abs( hd - 4 );
				if (score < bestScore){
					bestScore = score;
					best = cell;
				}
			}
			//第二轮兜底：放宽距离与箱子间隔，仍优先质心
			if (best < 0){
				for (int cell = 0; cell < level.length(); cell++){
					if (!spareChestCandidate( level, hero, cell )){
						continue;
					}
					int x = cell % w, y = cell / w;
					int score = Math.abs( x - cx ) + Math.abs( y - cy );
					if (score < bestScore){
						bestScore = score;
						best = cell;
					}
				}
			}
			if (best < 0){
				break;
			}
			chosen[found++] = best;
		}

		int spawned = 0;
		for (int i = 0; i < found; i++){
			com.shatteredpixel.shatteredpixeldungeon.items.Heap heap =
					com.shatteredpixel.shatteredpixeldungeon.items.SnowChest.drop( level, chosen[i] );
			if (heap != null){
				heap.bury();
				spawned++;
			}
		}
		if (spawned > 0){
			GLog.i( "有备无患：BOSS房里埋着雪宝箱（搜索或探地卷轴可以发现）" );
		}
	}

	/** 有备无患：候选落点——可通行、非危险、非入口/出口、无单位、无物品堆。 */
	private static boolean spareChestCandidate( com.shatteredpixel.shatteredpixeldungeon.levels.Level level, Hero hero, int cell ){
		if (cell < 0 || cell >= level.length() || !level.passable[cell] || level.solid[cell] || level.avoid[cell]){
			return false;
		}
		if (cell == level.entrance() || cell == level.exit() || cell == hero.pos){
			return false;
		}
		return Actor.findChar( cell ) == null && level.heaps.get( cell ) == null;
	}

	/**
	 * 有备无患（2026-10-19 旧版）：投出的矛 **1 回合后返回自身**（挂英雄，随存档持久）。
	 * · 归还有三档降级（**绝不销毁**）：武器槽空 → 立刻装备；否则 → 入背包；背包满 → 落回脚下；
	 * · 异常退出：死亡 → 落地；离开哥布林（长矛）形态 / 换层 → 立即归还（不做跨状态持有）；
	 * · 同一次未归还期间再投一把 → 先把旧的还给英雄再接管新的（防物品丢失）。
	 */
	public static class SpearCircleBack extends Buff {

		private com.shatteredpixel.shatteredpixeldungeon.items.Item spear;
		private int depth = -1;
		private int turns = 1;

		{
			type = buffType.POSITIVE;
		}

		public void setup( com.shatteredpixel.shatteredpixeldungeon.items.Item spear, int depth ){
			//已有未归还的矛：先还给英雄，再接管新的（避免物品丢失）
			if (this.spear != null && target instanceof Hero){
				returnSpear( (Hero) target );
			}
			this.spear = spear;
			this.depth = depth;
			this.turns = 1;
		}

		/**
		 * 非 act 路径的移除也必须先把矛处理掉：
		 * 进宝库 / 安卡复活都会走 Hero.live() 直接 detach，原实现会连整把矛一起静默销毁。
		 * 这里统一落地到当前层（该层会被 saveAll 存盘，回头可取），绝不销毁物品。
		 */
		@Override
		public void detach(){
			if (spear != null){
				dropSpear();
			}
			super.detach();
		}

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive() || spear == null){
				dropSpear();
				detach();
				return true;
			}
			//离开哥布林（长矛）形态 / 换层：立即归还，不做跨状态持有
			if (!MobFormHooks.isGoblinForm( hero ) || Dungeon.depth != depth){
				returnSpear( hero );
				detach();
				return true;
			}
			if (--turns > 0){
				spend( TICK );
				return true;
			}
			returnSpear( hero );
			detach();
			return true;
		}

		/** 归还有三档降级：武器槽空→立刻装备；否则→入背包；背包满→落地（绝不销毁）。 */
		private void returnSpear( Hero hero ){
			com.shatteredpixel.shatteredpixeldungeon.items.Item it = spear;
			spear = null;
			if (it == null || hero == null){
				return;
			}
			com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon wep =
					(it instanceof com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon)
							? (com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon) it : null;
			if (wep != null && hero.belongings != null && hero.belongings.weapon == null){
				hero.belongings.weapon = wep;
				wep.activate( hero );
				hero.updateHT( false );
				GLog.i( "有备无患：长矛飞回手中" );
				return;
			}
			if (hero.belongings != null && it.collect( hero.belongings.backpack )){
				GLog.i( "有备无患：长矛飞回背包" );
				return;
			}
			if (Dungeon.level != null){
				Dungeon.level.drop( it, hero.pos ).sprite.drop();
			}
			GLog.w( "有备无患：背包已满，长矛落在脚边" );
		}

		/** 异常退出（死亡 / 进宝库 / 复活）：落到英雄所在格（绝不销毁）。 */
		private void dropSpear(){
			if (spear == null || Dungeon.level == null){
				//没有层可落地时保持持有（不要先置空；否则后续 detach 会直接丢物品）
				return;
			}
			com.shatteredpixel.shatteredpixeldungeon.items.Item it = spear;
			spear = null;
			Hero hero = Dungeon.hero;
			int at = (hero != null && hero.isAlive()) ? hero.pos : Dungeon.level.entrance();
			Dungeon.level.drop( it, at ).sprite.drop();
		}

		private static final String SPEAR = "scbSpear";
		private static final String DEPTH = "scbDepth";
		private static final String TURNS = "scbTurns";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( SPEAR, spear );
			bundle.put( DEPTH, depth );
			bundle.put( TURNS, turns );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
			super.restoreFromBundle( bundle );
			spear = bundle.contains( SPEAR )
					? (com.shatteredpixel.shatteredpixeldungeon.items.Item) bundle.get( SPEAR ) : null;
			depth = bundle.getInt( DEPTH );
			turns = bundle.getInt( TURNS );
		}
	}

	/** 近战矛投出的「天赋穿透」：沿弹道继续命中后续敌对目标，伤害按 0.7/0.8 衰减（同 MissileWeapon 口径）。 */
	private static void meleeSpearPierce( Hero hero, com.shatteredpixel.shatteredpixeldungeon.items.Item thrown, int firstCell ){
		int pierce = spearPierceBonus( thrown );
		if (pierce <= 0 || hero == null || Dungeon.level == null){
			return;
		}
		float factor = spearPierceFollowupFactor( hero );
		com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica ball =
				new com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica( hero.pos, firstCell,
						com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica.WONT_STOP );
		int start = ball.path.indexOf( firstCell );
		if (start < 0){
			return;
		}
		int hits = 0;
		for (int i = start + 1; i < ball.path.size() && hits < pierce; i++){
			int c = ball.path.get( i );
			if (c < 0 || c >= Dungeon.level.length()){
				break;
			}
			Char ch = Actor.findChar( c );
			//无单位 且 不可通行（墙体/关闭的门）→ 被阻挡停止；深渊/水面（avoid）可飞越
			if (ch == null && !Dungeon.level.passable[c] && !Dungeon.level.avoid[c]){
				break;
			}
			if (ch == null || ch == hero || ch.alignment != Char.Alignment.ENEMY || !ch.isAlive()){
				continue;
			}
			//未发现的被动单位（事件NPC）不受穿透误伤
			if (ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob){
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m =
						(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) ch;
				if (m.state == m.PASSIVE && !(Dungeon.level.mapped[c] || Dungeon.level.visited[c])){
					continue;
				}
			}
			if (!Char.hit( hero, ch, false )){
				continue;
			}
			int dmg = Math.max( 1, Math.round(
					((com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon) thrown).damageRoll( hero ) * factor ) );
			ch.damageFromPhysicalAttack( dmg, thrown );
			hits++;
		}
	}

	/**
	 * 长矛投掷：扔出（可装备的）矛时复制一支并装备，持续 5（+1）/10（+2）回合；
	 * 复制保留全部信息（等级/附魔/词条）；已存在复制体时不重复复制。
	 */
	public static void onHeroSpearThrown( Char thrower, com.shatteredpixel.shatteredpixeldungeon.items.Item thrown ){
		if (!(thrower instanceof Hero)){
			return;
		}
		Hero hero = (Hero) thrower;
		int lv = levelOf( hero, MobTalent.SPEAR_THROW_ANY );
		if (lv <= 0 || hero.belongings == null || !MobFormHooks.isGoblinForm( hero )){
			return;
		}
		if (!isSpearWeapon( thrown ) || !(thrown instanceof com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon)){
			return;	//仅可装备的矛才谈得上"复制并装备"
		}
		com.shatteredpixel.shatteredpixeldungeon.items.Item cur = hero.belongings.weapon;
		if (cur != null && cur.talentSpearCopy){
			return;	//已有复制体：不叠加
		}
		com.shatteredpixel.shatteredpixeldungeon.items.Item dupe = thrown.duplicate();
		if (dupe == null){
			return;
		}
		dupe.talentSpearCopy = true;
		dupe.identify();
		//「复制并装备」——但绝不把玩家原有的武器弄丢：
		//① 手上无武器（正常情形：刚把手中的矛投出）→ 直接装备；
		//② 手上是别的武器 → 先收回背包再装备复制体；
		//③ 背包已满（收不回去）→ 复制体退背包，再不行则落地（非绑定，不销毁）。
		com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon curWep =
				(com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon) cur;
		boolean canEquip = (curWep == null || curWep.talentSpearCopy);
		if (!canEquip){
			canEquip = curWep.doUnequip( hero, true, false );
		}
		if (canEquip){
			hero.belongings.weapon = (com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon) dupe;
			((com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon) dupe).activate( hero );
			hero.updateHT( false );
		} else {
			if (!dupe.collect( hero.belongings.backpack ) && Dungeon.level != null){
				Dungeon.level.drop( dupe, hero.pos ).sprite.drop( hero.pos );
			}
			GLog.w( "背包已满，复制的长矛放进了背包" );
		}
		MobFormTracker.setCounter( hero, "spearCopyLeft", (lv >= 2) ? 10 : 5 );
		GLog.i( "长矛投掷：复制了一支矛（" + ((lv >= 2) ? 10 : 5) + " 回合）" );
	}

	/** 长矛投掷：追踪器每回合递减计时；到期或换形态后移除复制体。 */
	public static void onTrackerTickSpearCopy( Hero hero ){
		if (hero == null || hero.belongings == null){
			return;
		}
		int lv = levelOf( hero, MobTalent.SPEAR_THROW_ANY );
		int left = MobFormTracker.counter( hero, "spearCopyLeft" );
		if (lv <= 0 || left <= 0){
			removeSpearCopy( hero );
			return;
		}
		if (--left <= 0){
			MobFormTracker.setCounter( hero, "spearCopyLeft", 0 );
			removeSpearCopy( hero );
			GLog.i( "长矛投掷：复制的长矛已消失" );
			return;
		}
		MobFormTracker.setCounter( hero, "spearCopyLeft", left );
	}

	/** 长矛投掷：拾取任意矛 → 复制体消失（Item.doPickUp 调用）。 */
	public static void onPickUpSpear( Hero hero, com.shatteredpixel.shatteredpixeldungeon.items.Item picked ){
		if (hero == null || picked == null || picked.talentSpearCopy){
			return;
		}
		if (levelOf( hero, MobTalent.SPEAR_THROW_ANY ) <= 0){
			return;
		}
		if (!isSpearWeapon( picked ) || MobFormTracker.counter( hero, "spearCopyLeft" ) <= 0){
			return;
		}
		MobFormTracker.setCounter( hero, "spearCopyLeft", 0 );
		removeSpearCopy( hero );
		GLog.i( "长矛投掷：拾回长矛，复制的长矛已消失" );
	}

	/** 移除场上（装备位/背包）的长矛投掷复制体。 */
	private static void removeSpearCopy( Hero hero ){
		if (hero == null || hero.belongings == null){
			return;
		}
		com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon w = hero.belongings.weapon;
		if (w instanceof com.shatteredpixel.shatteredpixeldungeon.items.Item && ((com.shatteredpixel.shatteredpixeldungeon.items.Item) w).talentSpearCopy){
			hero.belongings.weapon = null;
			((com.shatteredpixel.shatteredpixeldungeon.items.Item) w).detachAll( hero.belongings.backpack );
		}
	}

	/** 进食格挡状态（1 回合；期间物理伤害 100% 格挡 charges 次，用完或到期失效）。 */
	public static class EatingBlock extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff {

		{ type = buffType.POSITIVE; }

		/** 剩余格挡次数（+1：1；+2：2）。 */
		public int charges = 1;

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive() || levelOf( hero, MobTalent.EATING_BLOCK ) <= 0){
				detach();
				return true;
			}
			return super.act();	//FlavourBuff：到期即 detach
		}

		@Override
		public String toString(){
			return "进食格挡";
		}

		@Override
		public String name(){
			return toString();
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.NONE;
		}

		@Override
		public String desc(){
			return "进食格挡：进食期间可格挡 " + Math.max( 0, charges ) + " 次物理伤害（剩余 "
					+ dispTurns() + " 回合）。";
		}

		private static final String CHARGES = "charges";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( CHARGES, charges );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
			super.restoreFromBundle( bundle );
			if (bundle.contains( CHARGES )){
				charges = bundle.getInt( CHARGES );
			}
		}
	}

	// ================================================================================================
	// ============ 冰霜史莱姆 / 雪山大脚怪（2026-10-19 新形态）被动与触发挂钩 ============
	// ================================================================================================

	/** 冰锤：近战命中计数（每 3 次后第 4 次强化）。 */
	private static final String KEY_ICE_HAMMER = "bigfootIceHammerHits";
	/** 临死温暖：冻伤计数前缀（+ 敌人 id）。 */
	private static final String PREFIX_WARMTH = "dyingWarmth:";
	/** 千年血脉：冷却计时（记录触发时的"最深楼层"）。 */
	private static final String KEY_ANCIENT_DEEPEST = "ancientBloodDeepest";

	/** 英雄命中结算中的递归保护（冰锤/破冰的额外伤害不得再次触发本入口）。 */
	private static boolean resolvingHeroHit = false;

	/**
	 * 英雄造成伤害后的统一结算入口（`Char.damage` 中 src==hero 且目标为敌方时调用）：
	 * ① 破冰（冰霜史莱姆）；② 冰锤（雪山大脚怪）。
	 * 全部内建形态+天赋硬门槛；非本挑战/非本形态 → 零影响。
	 */
	public static int onHeroDealtDamage( Hero hero, Char victim ){
		if (hero == null || victim == null || victim == hero
				|| victim.alignment != Char.Alignment.ENEMY || resolvingHeroHit){
			return 0;
		}
		if (levelOf( hero, MobTalent.FROST_BREAK_ICE ) <= 0
				&& levelOf( hero, MobTalent.BIGFOOT_ICE_HAMMER ) <= 0){
			return 0;    //两项天赋都没点：完全零开销
		}
		resolvingHeroHit = true;
		try {
			breakIce( hero, victim );
			//冰锤的额外伤害并入本次攻击的主伤害里一起结算（玩家口径 2026-10-31：是「额外伤害」不是独立一击）
			return iceHammer( hero, victim );
		} finally {
			resolvingHeroHit = false;
		}
	}

	/** 破冰：敌人处于 `Frost` 时，你对其造成伤害 → 解除其冰冻并追加最大生命值百分比魔法伤害。 */
	private static void breakIce( Hero hero, Char victim ){
		int lv = levelOf( hero, MobTalent.FROST_BREAK_ICE );
		if (lv <= 0
				|| victim.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class ) == null){
			return;
		}
		Buff.detach( victim, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class );
		boolean boss = Char.hasProp( victim, Char.Property.BOSS );
		float pct = boss ? 0.05f : ((lv >= 2) ? 0.20f : 0.15f);
		int dmg = Math.max( 1, Math.round( victim.HT * pct ) );
		dmg = Math.round( dmg * com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.magicMultiplier() );
		dmg = com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.applyColossusSkillCrit( victim, dmg );
		victim.damage( dmg, hero );
		GLog.p( "破冰：击碎了 " + victim.name() + " 的冰冻（追加 " + dmg + " 点魔法伤害）！" );
	}

	/** 冰锤：每 3 次近战命中后，第 4 次命中附加额外伤害并击退 1 格。返回本次并入主伤害的额外值。 */
	private static int iceHammer( Hero hero, Char victim ){
		int lv = levelOf( hero, MobTalent.BIGFOOT_ICE_HAMMER );
		if (lv <= 0){
			return 0;
		}
		//仅"近战"命中计数：排除投掷武器
		com.shatteredpixel.shatteredpixeldungeon.items.Item wep =
				(hero.belongings == null) ? null : hero.belongings.attackingWeapon();
		if (wep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon){
			return 0;
		}
		int n = MobFormTracker.addCounter( hero, KEY_ICE_HAMMER, 1 );
		if (n < 4){
			return 0;
		}
		MobFormTracker.setCounter( hero, KEY_ICE_HAMMER, 0 );
		int extra = (lv >= 2) ? Random.NormalIntRange( 5, 12 ) : Random.NormalIntRange( 3, 8 );
		//击退 1 格（背离英雄方向；落点非法则不击退）
		if (victim.isAlive() && Dungeon.level != null){
			int w = Dungeon.level.width();
			int dx = Integer.signum( (victim.pos % w) - (hero.pos % w) );
			int dy = Integer.signum( (victim.pos / w) - (hero.pos / w) );
			if (dx != 0 || dy != 0){
				int away = victim.pos + dx + dy * w;
				if (away >= 0 && away < Dungeon.level.length()
						&& Dungeon.level.passable[away] && !Dungeon.level.solid[away]
						&& com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar( away ) == null){
					com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave.throwChar(
							victim,
							new com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica(
									victim.pos, away,
									com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica.STOP_SOLID
											| com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica.STOP_TARGET ),
							1, false, false, hero );
				}
			}
		}
		GLog.p( "冰锤：第 4 次攻击额外造成 " + extra + " 点伤害并击退敌人 1 格" );
		return extra;
	}

	/**
	 * 冻伤施加登记（本形态各来源：形态冰场 / 霜花之路 / 决斗场 → 统一调用）：
	 * 临死温暖：同一敌人第 4 次被冻伤 → 施「狂暴」5 回合（攻击+25%、受伤+15%，每回合损失已损生命 2%/4%）。
	 */
	public static void onChillApplied( Hero hero, Char victim ){
		if (hero == null || victim == null || victim == hero){
			return;
		}
		if (levelOf( hero, MobTalent.BIGFOOT_DYING_WARMTH ) <= 0){
			return;
		}
		int n = MobFormTracker.addCounter( hero, PREFIX_WARMTH + System.identityHashCode( victim ), 1 );
		if (n < 4){
			return;
		}
		MobFormTracker.setCounter( hero, PREFIX_WARMTH + System.identityHashCode( victim ), 0 );
		int lv = levelOf( hero, MobTalent.BIGFOOT_DYING_WARMTH );
		WarmthBerserk b = Buff.affect( victim, WarmthBerserk.class );
		if (b != null){
			b.lv = lv;
		}
		GLog.w( victim.name() + " 陷入「临死温暖」的狂暴（每回合流失已损生命）！" );
	}

	/** 临死温暖：敌人「狂暴」状态（攻击 ×1.25、受伤 ×1.15、每回合损失已损生命 2%/4%），持续 5 回合。 */
	public static class WarmthBerserk extends Buff {

		public int lv = 1;
		/** 剩余回合（自管计时；注意 `FlavourBuff.act()` 就是无条件 detach，不能用它计时）。 */
		public int left = 5;

		{
			type = buffType.NEGATIVE;
		}

		@Override
		public boolean act(){
			if (target == null || !target.isAlive()){
				detach();
				return true;
			}
			int missing = Math.max( 0, target.HT - target.HP );
			int loss = Math.round( missing * ((lv >= 2) ? 0.04f : 0.02f) );
			if (loss > 0){
				target.damage( loss, this );
			}
			if (--left <= 0 || target == null || !target.isAlive()){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		/** 攻击乘区（`Char.attack` 结算时读取）。 */
		public float attackMultiplier(){
			return 1.25f;
		}

		/** 受伤乘区（`Char.damage` 结算时读取）。 */
		public float damageTakenMultiplier(){
			return 1.15f;
		}

		private static final String LV = "warmthLv";
		private static final String LEFT = "warmthLeft";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( LV, lv );
			bundle.put( LEFT, left );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
			super.restoreFromBundle( bundle );
			lv = bundle.contains( LV ) ? bundle.getInt( LV ) : 1;
			left = bundle.contains( LEFT ) ? bundle.getInt( LEFT ) : 5;
		}
	}

	/** 寒冷刺骨：处于冻伤（Chill）的敌人闪避 −30%/−50%（仅"雪山大脚怪形态"的攻击方生效）。 */
	public static float bitingColdDodgeMultiplier( Char attacker, Char defender ){
		if (attacker == null || defender == null || !(attacker instanceof Hero)){
			return 1f;
		}
		Hero hero = (Hero) attacker;
		int lv = levelOf( hero, MobTalent.BIGFOOT_BITING_COLD );
		if (lv <= 0 || defender.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill.class ) == null){
			return 1f;
		}
		return (lv >= 2) ? 0.5f : 0.7f;
	}

	/** 食肉者：饱腹状态（饱食度 < HUNGRY）时攻击力 ×1.15/×1.25（并入形态近战乘区）。 */
	public static float satiatedAttackMultiplier( Hero hero ){
		if (hero == null){
			return 1f;
		}
		int lv = levelOf( hero, MobTalent.BIGFOOT_MEAT_EATER );
		if (lv <= 0){
			return 1f;
		}
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger h =
				hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger.class );
		if (h == null || h.hunger() >= com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger.HUNGRY){
			return 1f;    //非饱腹
		}
		return (lv >= 2) ? 1.25f : 1.15f;
	}

	/** 食肉者：是否为可享受加成的"肉类"（沿用雪山大脚怪 BOSS 的喂食白名单）。 */
	public static boolean isMeatForEater( com.shatteredpixel.shatteredpixeldungeon.items.Item item ){
		return com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowMountainBigfoot.isMeat( item );
	}

	/** 食肉者：进食耗时覆盖（肉类 → 1 回合）。 */
	public static float meatEaterEatTime( Hero hero, com.shatteredpixel.shatteredpixeldungeon.items.Item food,
			float base ){
		if (hero == null || levelOf( hero, MobTalent.BIGFOOT_MEAT_EATER ) <= 0){
			return base;
		}
		return isMeatForEater( food ) ? 1f : base;
	}

	/** 食肉者：食用肉类额外回血 10/15（受治疗增幅影响）。 */
	public static void onFoodEatMeatEater( Hero hero, com.shatteredpixel.shatteredpixeldungeon.items.Item food ){
		if (hero == null){
			return;
		}
		int lv = levelOf( hero, MobTalent.BIGFOOT_MEAT_EATER );
		if (lv <= 0 || !isMeatForEater( food )){
			return;
		}
		hero.heal( (lv >= 2) ? 15 : 10 );
	}

	/** 千年血脉：血量 <50% 触发，10 回合内每回合回 4%/5% 最大生命；冷却 = 跨 2 个新楼层。 */
	public static void onTrackerTickAncientBlood( Hero hero, boolean inFight ){
		if (hero == null){
			return;
		}
		int lv = levelOf( hero, MobTalent.BIGFOOT_ANCIENT_BLOOD );
		if (lv <= 0 || hero.buff( AncientBlood.class ) != null || hero.HP * 2 >= hero.HT){
			return;
		}
		int deepest = MobFormTracker.counter( hero, KEY_ANCIENT_DEEPEST );
		if (deepest > 0 && Dungeon.deepestFloorReached < deepest + 2){
			return;    //冷却未过（需跨 2 个新楼层）
		}
		MobFormTracker.setCounter( hero, KEY_ANCIENT_DEEPEST, Math.max( 1, Dungeon.deepestFloorReached ) );
		AncientBlood b = Buff.affect( hero, AncientBlood.class );
		if (b != null){
			b.lv = lv;
		}
		GLog.p( "千年血脉：血脉苏醒（每回合恢复最大生命，持续 10 回合）" );
	}

	/** 千年血脉：10 回合内每回合回 round(HT×4%/5%)（自管回合计数，见 WarmthBerserk 注释）。 */
	public static class AncientBlood extends Buff {

		public int lv = 1;
		/** 剩余回合。 */
		public int left = 10;

		{
			type = buffType.POSITIVE;
		}

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive()
					|| levelOf( hero, MobTalent.BIGFOOT_ANCIENT_BLOOD ) <= 0){
				detach();
				return true;
			}
			int heal = Math.max( 1, Math.round( hero.HT * ((lv >= 2) ? 0.05f : 0.04f) ) );
			hero.heal( heal );
			if (--left <= 0){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		private static final String LV = "ancientBloodLv";
		private static final String LEFT = "ancientBloodLeft";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( LV, lv );
			bundle.put( LEFT, left );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
			super.restoreFromBundle( bundle );
			lv = bundle.contains( LV ) ? bundle.getInt( LV ) : 1;
			left = bundle.contains( LEFT ) ? bundle.getInt( LEFT ) : 10;
		}
	}

	/** 决斗场：圈内伤害减免比例（0 = 不在圈内 / 无效果）。 */
	public static float arenaDamageReduction( Hero hero ){
		if (hero == null){
			return 0f;
		}
		MobFormSkillFuncs.DuelArena arena = hero.buff( MobFormSkillFuncs.DuelArena.class );
		return arena == null ? 0f : arena.damageReduction( hero );
	}

	/** 临死温暖「狂暴」：攻击乘区读取（`Char.attack` 调用）。 */
	public static float warmthBerserkAttackMultiplier( Char ch ){
		if (ch == null){
			return 1f;
		}
		WarmthBerserk b = ch.buff( WarmthBerserk.class );
		return b == null ? 1f : b.attackMultiplier();
	}

	/** 临死温暖「狂暴」：受伤乘区读取（`Char.damage` 调用）。 */
	public static float warmthBerserkDamageTakenMultiplier( Char ch ){
		if (ch == null){
			return 1f;
		}
		WarmthBerserk b = ch.buff( WarmthBerserk.class );
		return b == null ? 1f : b.damageTakenMultiplier();
	}

	/** 南极崩裂斩落地：触发决斗场（二阶；内部自判档位）。 */
	public static void onAntarcticLanded( Hero hero, int center ){
		if (hero == null){
			return;
		}
		int lv = levelOf( hero, MobTalent.BIGFOOT_ARENA );
		if (lv <= 0){
			return;
		}
		MobFormSkillFuncs.useDuelArena( hero, lv );
	}

	// ================================================================================================
	// ============ 蛇王（2026-10-25 新怪·中级池）：蛇群召唤 / 锐利之牙 / 蜕皮计数 ============
	// ================================================================================================

	/** 蛇群召唤：同时最多 3 只。 */
	public static final int SNAKE_SWARM_CAP = 3;
	/** 蛇群召唤：召唤物持续回合。 */
	public static final int SNAKE_SWARM_DURATION = 50;
	/** 蜕皮：已使用次数计数键。 */
	private static final String KEY_MOLT_USES = "snakeMoltUses";

	/**
	 * 蛇群召唤：受到敌方攻击伤害导致 HP 实际下降时调用（Hero.damage 尾部）。
	 * 每次事件最多召唤 1 只；同时最多 3 只；强化档位由天赋等级决定。
	 */
	public static void onHeroDamagedByEnemyAttack( Hero hero, Object src ){
		int lv = levelOf( hero, MobTalent.SNAKE_SWARM );
		if (lv <= 0 || hero == null || !hero.isAlive() || Dungeon.level == null){
			return;
		}
		//只认敌方单位造成的攻击伤害（毒/陷阱/环境/自伤不触发）
		if (!(src instanceof Char) || ((Char) src).alignment != Char.Alignment.ENEMY){
			return;
		}
		if (liveSnakeSwarms() >= SNAKE_SWARM_CAP){
			return;
		}
		ArrayList<Integer> cand = new ArrayList<>();
		int w = Dungeon.level.width();
		for (int n : com.watabou.utils.PathFinder.NEIGHBOURS8){
			int p = hero.pos + n;
			if (p >= 0 && p < Dungeon.level.length()
					&& Math.abs( (p % w) - (hero.pos % w) ) <= 1
					&& Dungeon.level.passable[p] && !Dungeon.level.solid[p]
					&& !Dungeon.level.avoid[p] && Actor.findChar( p ) == null){
				cand.add( p );
			}
		}
		if (cand.isEmpty()){
			return;
		}
		int cell = Random.element( cand );
		MobAllySnake snake = new MobAllySnake();
		snake.applyScaling( hero.defenseSkill( (Char) src ), lv >= 2 );
		snake.state = snake.HUNTING;
		Buff.affect( snake, AscensionChallenge.AscensionBuffBlocker.class );
		GameScene.add( snake );
		ScrollOfTeleportation.appear( snake, cell );
		com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs.onSummonSpawned( snake );
		GLog.p( "蛇群召唤：召唤了一只" + (lv >= 2 ? "强化" : "") + "蛇" );
	}

	/** 场上存活的蛇群召唤物数量。 */
	private static int liveSnakeSwarms(){
		int n = 0;
		for (Char ch : Actor.chars()){
			if (ch instanceof MobAllySnake && ch.isAlive()){
				n++;
			}
		}
		return n;
	}

	/** 离开蛇王形态时清理蛇群（无尸体无掉落）。 */
	public static void expireSnakeSwarms(){
		for (Char ch : Actor.chars()){
			if (ch instanceof MobAllySnake && ch.isAlive()){
				((MobAllySnake) ch).expire();
			}
		}
	}

	/**
	 * 锐利之牙：空手攻击时目标 DR 的乘区（+1 0.9 / +2 0.8；非本形态/未点/非空手=1）。
	 * 由 Char.attack 的 DR 结算段调用。
	 */
	public static float sharpFangDrMultiplier( Hero hero ){
		int lv = levelOf( hero, MobTalent.SNAKE_SHARP_FANG );
		if (lv <= 0){
			return 1f;
		}
		if (!com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce.fightingUnarmed( hero )){
			return 1f;
		}
		return (lv >= 2) ? 0.8f : 0.9f;
	}

	/** 蜕皮：已使用次数（0~4）。 */
	public static int moltUses( Hero hero ){
		return MobFormTracker.counter( hero, KEY_MOLT_USES );
	}

	/** 蜕皮：本次可用次数上限（+1 3 次 / +2 4 次）。 */
	public static int moltMaxUses( Hero hero ){
		int lv = levelOf( hero, MobTalent.SNAKE_MOLT );
		if (lv <= 0){
			return 0;
		}
		return (lv >= 2) ? 4 : 3;
	}

	/** 蜕皮：记录一次使用。 */
	public static void onMoltUsed( Hero hero ){
		MobFormTracker.addCounter( hero, KEY_MOLT_USES, 1 );
	}

	// ================================================================================================
	// ============ 狙击守卫（2026-10-25 新怪·中级池）：投掷精准 / 未命中补偿 / 首投 / 远射 / 穿墙 / AWM / 爆头 / 军粮 ============
	// ================================================================================================

	private static final String KEY_SNIPER_AIM = "sniperAim";		// 0=无 / 1=+50% / 2=必定命中
	private static final String KEY_SNIPER_WALL = "sniperWall";		// 剩余越墙投掷次数
	private static final String KEY_SNIPER_CRIT = "sniperCrit";		// AWM +2 暴击层数（每层+10%）
	private static final String KEY_SNIPER_FREE = "sniperFree";		// 1=本场首个投掷尚未使用免费
	private static final String KEY_SNIPER_FREE_ACTIVE = "sniperFreeActive";	// 1=本次投掷为免费首投（攻击结算读取）
	private static final String KEY_SNIPER_COMBAT = "sniperCombat";	// 1=本场战斗计数器已初始化
	private static final String KEY_SNIPER_PREINIT = "sniperPreInit";	// 1=战斗开始前已因首投预初始化
	private static final String KEY_SNIPER_FLOOR = "sniperFloor";	// 上次军粮判定楼层

	/** 是否处于狙击守卫形态。 */
	public static boolean isSniperForm( Hero hero ){
		return hero != null && MobForm.isActive() && MobForm.currentKind( hero ) == MobKind.SNIPER_GUARD;
	}

	/** 是否为“投掷物”（排除 SpiritBow 箭矢；狙击守卫全部投掷天赋只对投掷物生效）。 */
	public static boolean isSniperThrownItem( com.shatteredpixel.shatteredpixeldungeon.items.Item item ){
		return item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon
				&& !(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow.SpiritArrow);
	}

	/** 懒初始化本场战斗的狙击计数器（先手投掷时也生效）。 */
	public static void ensureSniperCombat( Hero hero ){
		if (!isSniperForm( hero )){
			return;
		}
		if (MobFormTracker.counter( hero, KEY_SNIPER_COMBAT ) > 0){
			return;
		}
		//战斗尚未开始（由先手投掷/瞄准触发）：标记“预初始化”，
		//onCombatStart 时不再重置，避免同一场战斗白送两次首投/穿墙。
		MobFormTracker.setCounter( hero, KEY_SNIPER_PREINIT,
				MobFormTracker.inFightOf( hero ) ? 0 : 1 );
		resetSniperCombat( hero );
	}

	/** 无条件初始化/重置本场战斗的狙击计数器。 */
	public static void resetSniperCombat( Hero hero ){
		if (!isSniperForm( hero )){
			return;
		}
		MobFormTracker.setCounter( hero, KEY_SNIPER_COMBAT, 1 );
		MobFormTracker.setCounter( hero, KEY_SNIPER_AIM, 0 );
		MobFormTracker.setCounter( hero, KEY_SNIPER_FREE_ACTIVE, 0 );
		//AWM +2 暴击层数不随战斗重置：文案为“直到暴击为止”，跨战斗保留

		MobFormTracker.setCounter( hero, KEY_SNIPER_FREE,
				levelOf( hero, MobTalent.SNIPER_FIRST_THROW ) > 0 ? 1 : 0 );
		int wallLv = levelOf( hero, MobTalent.SNIPER_WALL );
		MobFormTracker.setCounter( hero, KEY_SNIPER_WALL,
				wallLv <= 0 ? 0 : (wallLv >= 2 ? 2 : 1) );
	}

	/** 战斗结束：清空本场计数器。 */
	public static void onSniperCombatEnd( Hero hero ){
		if (!isSniperForm( hero )){
			return;
		}
		MobFormTracker.setCounter( hero, KEY_SNIPER_COMBAT, 0 );
		MobFormTracker.setCounter( hero, KEY_SNIPER_AIM, 0 );
		MobFormTracker.setCounter( hero, KEY_SNIPER_WALL, 0 );
		//AWM +2 暴击层数跨战斗保留（直到暴击为止）
		MobFormTracker.setCounter( hero, KEY_SNIPER_FREE, 0 );
		MobFormTracker.setCounter( hero, KEY_SNIPER_FREE_ACTIVE, 0 );
		MobFormTracker.setCounter( hero, KEY_SNIPER_PREINIT, 0 );
	}

	/** 大人时代变了：消耗本场首次投掷免费（返回是否本次免费）。 */
	public static boolean consumeSniperFreeThrow( Hero hero ){
		if (!isSniperForm( hero ) || levelOf( hero, MobTalent.SNIPER_FIRST_THROW ) <= 0){
			return false;
		}
		ensureSniperCombat( hero );
		if (MobFormTracker.counter( hero, KEY_SNIPER_FREE ) <= 0){
			return false;
		}
		MobFormTracker.setCounter( hero, KEY_SNIPER_FREE, 0 );
		MobFormTracker.setCounter( hero, KEY_SNIPER_FREE_ACTIVE, 1 );
		return true;
	}

	/** 穿墙：本场是否还有可用次数。 */
	public static boolean hasSniperWall( Hero hero ){
		if (!isSniperForm( hero ) || levelOf( hero, MobTalent.SNIPER_WALL ) <= 0){
			return false;
		}
		//只读：计数器由战斗开始/投掷入口初始化（避免 UI 预览线程写入计数器）
		return MobFormTracker.counter( hero, KEY_SNIPER_WALL ) > 0;
	}

	/** 穿墙：消耗 1 次。 */
	public static void consumeSniperWall( Hero hero ){
		if (!hasSniperWall( hero )){
			return;
		}
		MobFormTracker.addCounter( hero, KEY_SNIPER_WALL, -1 );
	}

	/** AWM +1：投掷击杀刷新 1 次穿墙（必须先拥有「穿墙」天赋；刷新不超过该天赋本场初始次数）。 */
	public static void onSniperThrownKill( Hero hero ){
		if (!isSniperForm( hero ) || levelOf( hero, MobTalent.SNIPER_AWM ) < 1){
			return;
		}
		int wallLv = levelOf( hero, MobTalent.SNIPER_WALL );
		if (wallLv <= 0){
			return;	//没有穿墙天赋时无可刷新
		}
		int max = (wallLv >= 2) ? 2 : 1;
		if (MobFormTracker.counter( hero, KEY_SNIPER_WALL ) < max){
			MobFormTracker.addCounter( hero, KEY_SNIPER_WALL, 1 );
		}
	}

	/** AWM +2：每次使用投掷物 +10% 暴击（本次投掷前累计）。 */
	public static void onSniperThrowUsed( Hero hero ){
		if (!isSniperForm( hero ) || levelOf( hero, MobTalent.SNIPER_AWM ) < 2){
			return;
		}
		ensureSniperCombat( hero );
		MobFormTracker.addCounter( hero, KEY_SNIPER_CRIT, 1 );
	}

	/** AWM +2：当前暴击率加成（层数×10%）。 */
	public static float sniperBonusCritChance( Hero hero ){
		if (!isSniperForm( hero ) || levelOf( hero, MobTalent.SNIPER_AWM ) < 2){
			return 0f;
		}
		return MobFormTracker.counter( hero, KEY_SNIPER_CRIT ) * 0.1f;
	}

	/** AWM +2：暴击后清零层数。 */
	public static void onSniperCrit( Hero hero ){
		if (!isSniperForm( hero )){
			return;
		}
		MobFormTracker.setCounter( hero, KEY_SNIPER_CRIT, 0 );
	}

	/** 暴击率口径：狙击守卫被动 + 未命中补偿（+50%/必定命中）。 */
	public static float sniperAccuracyMultiplier( Hero hero ){
		if (!isSniperForm( hero )){
			return 1f;
		}
		float m = 1.5f;	//被动：投掷物精准 +50%
		int aim = MobFormTracker.counter( hero, KEY_SNIPER_AIM );
		if (aim >= 2){
			return 1000f;	//必定命中
		}
		if (aim == 1){
			m *= 1.5f;
		}
		return m;
	}

	/** 狙击镜调试：投掷未命中 → 下次 +50% / 必定命中。 */
	public static void onSniperThrownMiss( Hero hero ){
		if (!isSniperForm( hero )){
			return;
		}
		int lv = levelOf( hero, MobTalent.SNIPER_SCOPE );
		if (lv <= 0){
			return;
		}
		ensureSniperCombat( hero );
		MobFormTracker.setCounter( hero, KEY_SNIPER_AIM, lv >= 2 ? 2 : 1 );
	}

	/** 一次投掷结算完成：消耗未命中补偿（投空地不消耗），并清除“免费首投”激活标记。 */
	public static void onSniperThrowResolved( Hero hero, boolean hadEnemy ){
		if (!isSniperForm( hero )){
			return;
		}
		MobFormTracker.setCounter( hero, KEY_SNIPER_FREE_ACTIVE, 0 );
		if (hadEnemy){
			MobFormTracker.setCounter( hero, KEY_SNIPER_AIM, 0 );
		}
	}

	/** 远射手：投掷距离增伤（相邻=1格无加成；每多1格+10%，上限50%/100%）。 */
	public static float sniperDistanceDamageMultiplier( Hero hero, Char enemy ){
		if (!isSniperForm( hero ) || enemy == null || Dungeon.level == null){
			return 1f;
		}
		int lv = levelOf( hero, MobTalent.SNIPER_LONGSHOT );
		if (lv <= 0){
			return 1f;
		}
		int dist = Dungeon.level.distance( hero.pos, enemy.pos );
		float bonus = 0.1f * Math.max( 0, dist - 1 );
		bonus = Math.min( bonus, lv >= 2 ? 1.0f : 0.5f );
		return 1f + bonus;
	}

	/** 大人时代变了 +2：本次免费首投是否构成伏击（额外 20% 真实伤害）。 */
	public static boolean sniperAmbushEligible( Hero hero, Char enemy, com.shatteredpixel.shatteredpixeldungeon.items.Item wep ){
		if (!isSniperForm( hero ) || enemy == null || !(enemy instanceof Mob)
				|| levelOf( hero, MobTalent.SNIPER_FIRST_THROW ) < 2
				|| !isSniperThrownItem( wep )){
			return false;
		}
		return MobFormTracker.counter( hero, KEY_SNIPER_FREE_ACTIVE ) > 0
				&& ((Mob) enemy).surprisedBy( hero, true );
	}

	/** 吃了养肝看得远：视野半径（6=+1；Integer.MAX_VALUE=+2全图；0=未点）。 */
	public static int sniperVisionRadius( Hero hero ){
		if (!isSniperForm( hero )){
			return 0;
		}
		int lv = levelOf( hero, MobTalent.SNIPER_VISION );
		if (lv <= 0){
			return 0;
		}
		return (lv >= 2) ? Integer.MAX_VALUE : 6;
	}

	/** 狙击守卫视野：GameScene.afterObserve 读取（仅视觉可见，不改变实际 FOV）。 */
	public static boolean sniperSees( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob ){
		if (mob == null || Dungeon.hero == null || Dungeon.level == null){
			return false;
		}
		int radius = sniperVisionRadius( Dungeon.hero );
		if (radius <= 0){
			return false;
		}
		return radius == Integer.MAX_VALUE
				|| Dungeon.level.distance( Dungeon.hero.pos, mob.pos ) <= radius;
	}

	/** 狙击手军粮：在进入新楼层时额外刷新小份口粮（每层一次）。 */
	public static void onSniperFloorTick( Hero hero ){
		if (!isSniperForm( hero ) || Dungeon.level == null){
			return;
		}
		int lv = levelOf( hero, MobTalent.SNIPER_RATION );
		if (lv <= 0){
			return;
		}
		int last = MobFormTracker.counter( hero, KEY_SNIPER_FLOOR );
		if (last == 0){
			MobFormTracker.setCounter( hero, KEY_SNIPER_FLOOR, Dungeon.depth );
			return;
		}
		//只认“更深的首次抵达”：上下来回不会重复刷军粮（与项目“新楼层”口径一致）
		if (Dungeon.depth <= last){
			return;
		}
		MobFormTracker.setCounter( hero, KEY_SNIPER_FLOOR, Dungeon.depth );
		int count = (lv >= 2) ? Random.IntRange( 2, 3 ) : 1;
		int placed = 0;
		int w = Dungeon.level.width();
		for (int attempt = 0; attempt < 200 && placed < count; attempt++){
			int cell = Random.Int( Dungeon.level.length() );
			if (cell < 0 || cell >= Dungeon.level.length()){
				continue;
			}
			if (!Dungeon.level.passable[cell] || Dungeon.level.solid[cell] || Dungeon.level.avoid[cell]){
				continue;
			}
			if (Actor.findChar( cell ) != null){
				continue;
			}
			if (Dungeon.level.distance( hero.pos, cell ) > 8){
				continue;
			}
			int x = cell % w;
			int hx = hero.pos % w;
			if (Math.abs( x - hx ) > 8){
				continue;
			}
			Dungeon.level.drop( new com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation(), cell )
					.sprite.drop( cell );
			placed++;
		}
		if (placed > 0){
			GLog.i( "狙击手军粮：本层额外刷新了 " + placed + " 个小份口粮" );
		}
	}

	/** 进入狙击守卫形态：记录当前楼层（避免刚变形态就误判为“新地图”）。 */
	public static void initSniperFloor( Hero hero ){
		if (isSniperForm( hero )){
			MobFormTracker.setCounter( hero, KEY_SNIPER_FLOOR, Dungeon.depth );
		}
	}

	// ================================================================================================
	// ==================== 巨钳螃蟹（2026-10-26 新怪 · 中级池；本体复用 GreatCrab） ====================
	// ================================================================================================

	/** 当前形态是否为巨钳螃蟹。 */
	public static boolean isGreatCrab( Hero hero ){
		return hero != null && MobForm.isActive() && MobForm.currentKind( hero ) == MobKind.GREAT_CRAB;
	}

	// ———— 被动：战斗开始时格挡 1 次物理伤害（强化巨钳 +1/+2 次） ————

	/** 每场战斗格挡次数：基础 1 次；强化巨钳 +1 → 2 次、+2 → 3 次。 */
	private static int crabBlockCharges( Hero hero ){
		int extra = levelOf( hero, MobTalent.CRAB_REINFORCED_CLAW );
		return 1 + (extra >= 2 ? 2 : (extra >= 1 ? 1 : 0));
	}

	/** 新一场战斗首次受击时发放本场格挡次数（crabBattle==0 视作新战斗）。 */
	private static void crabEnsureBattleCharges( Hero hero ){
		if (MobFormTracker.counter( hero, "crabBattle" ) != 0){
			return;
		}
		MobFormTracker.setCounter( hero, "crabBattle", 1 );
		MobFormTracker.setCounter( hero, "crabBlocksLeft", crabBlockCharges( hero ) );
	}

	/** 战斗结束：清零本场格挡次数（康住的 70 回合冷却跨战斗保留）。 */
	public static void crabOnCombatEnd( Hero hero ){
		if (hero == null){
			return;
		}
		MobFormTracker.setCounter( hero, "crabBattle", 0 );
		MobFormTracker.setCounter( hero, "crabBlocksLeft", 0 );
	}

	/** 康住：该陷阱来源能否被格挡（+1 仅飞镖类陷阱；+2 追加塌方/爆炸/全部陷阱）。 */
	private static boolean crabTrapBlockable( int lv, Object src ){
		if (lv >= 2){
			return src instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap
					|| src instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.ExplosiveTrap.TrapBomb;
		}
		//飞镖类陷阱：PoisonDartTrap 系（TenguDartTrap 继承 PoisonDartTrap）/ WornDartTrap / ReinforcedDartTrap
		return src instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.ReinforcedDartTrap;
	}

	/**
	 * 巨钳螃蟹·受击结算（Char.damage 钩子，在武僧格挡之后）：
	 * 1) 坚不可摧：最终物理伤害 ≥20 时 -10/-20（保底 1 点）；
	 * 2) 被动格挡：每场战斗完全格挡 1（强化巨钳 +1/+2）次**物理**伤害；
	 *    陷阱默认不挡，需「康住」才挡（并进入 70 回合冷却）。
	 * 返回 0 = 已完全格挡；否则返回剩余伤害。
	 */
	public static int crabBlockDamage( Hero hero, int dmg, Object src ){
		if (hero == null || dmg <= 0 || !isGreatCrab( hero )){
			return dmg;
		}
		final boolean physical = com.shatteredpixel.shatteredpixeldungeon.items.armor.BreakableMail
				.isPhysicalDamageSource( src );

		//坚不可摧：最终物理伤害 ≥20 → 减 10/20，保底 1（不消耗格挡次数）
		int ind = levelOf( hero, MobTalent.CRAB_INDESTRUCTIBLE );
		if (ind > 0 && physical && dmg >= 20){
			dmg = Math.max( 1, dmg - (ind >= 2 ? 20 : 10) );
		}

		final boolean trap = src instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
		final boolean trapBomb = src instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.ExplosiveTrap.TrapBomb;
		final boolean trapLike = trap || trapBomb;
		if (!trapLike && !physical){
			return dmg;
		}
		if (trapLike){
			//康住：陷阱伤害也要占用每场战斗的格挡次数，且成功格挡后 70 回合冷却
			int w = levelOf( hero, MobTalent.CRAB_WITHSTAND );
			if (w <= 0 || !crabTrapBlockable( w, src )){
				return dmg;
			}
			if (MobFormTracker.counter( hero, "crabTrapCd" ) > 0){
				return dmg;
			}
		}

		crabEnsureBattleCharges( hero );
		if (MobFormTracker.counter( hero, "crabBlocksLeft" ) <= 0){
			return dmg;
		}
		MobFormTracker.addCounter( hero, "crabBlocksLeft", -1 );
		if (trapLike){
			MobFormTracker.setCounter( hero, "crabTrapCd", 70 );
		}

		com.watabou.noosa.audio.Sample.INSTANCE.play(
				com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.DUELIST_BLOCK );
		if (hero.sprite != null){
			hero.sprite.showStatus( CharSprite.POSITIVE, "格挡!" );
		}
		GLog.p( "巨钳格挡：格挡了 " + dmg + " 点伤害" + (trapLike ? "（陷阱，冷却70回合）" : "") );
		return 0;
	}

	// ———— 钳住：近战命中施加缠绕 ————

	/** 钳住施加的缠绕标记（与其它来源的缠绕区分，便于只清理自己施加的）。 */
	public static class CrabPin extends Roots {}

	/** 钳住：近战命中非BOSS单位施加 3 回合（+2 为 5 回合）束缚；不相邻的处理见 onTrackerTickGreatCrab。 */
	private static void crabPinOnMeleeHit( Hero hero, Char enemy ){
		int lv = levelOf( hero, MobTalent.CRAB_PIN );
		if (lv <= 0 || enemy == null || !enemy.isAlive()){
			return;
		}
		if (Char.hasProp( enemy, Char.Property.BOSS )){
			return;
		}
		Buff.affect( enemy, CrabPin.class, (lv >= 2) ? 5f : 3f );
	}

	// ———— 每回合结算：康住冷却递减 + 钳住不相邻处理 ————

	public static void onTrackerTickGreatCrab( Hero hero, boolean inFight ){
		if (!isGreatCrab( hero )){
			return;
		}
		//康住：70 回合陷阱格挡冷却（跨战斗保留）
		int cd = MobFormTracker.counter( hero, "crabTrapCd" );
		if (cd > 0){
			MobFormTracker.setCounter( hero, "crabTrapCd", cd - 1 );
		}

		int pin = levelOf( hero, MobTalent.CRAB_PIN );
		if (pin <= 0 || Dungeon.level == null){
			return;
		}
		for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )){
			CrabPin p = m.buff( CrabPin.class );
			if (p == null || Dungeon.level.distance( hero.pos, m.pos ) <= 1){
				continue;
			}
			if (pin >= 2){
				//+2：不相邻时剩余持续时间压到 2 回合（之后不再回升）
				if (p.cooldown() > 2f){
					p.reduceCooldownBy( p.cooldown() - 2f );
				}
			} else {
				//+1：不相邻立刻结束
				p.detach();
			}
		}
	}

	// ———— 水上极行 ————

	/** 水上极行：站在水上时移速 ×1.25 / ×1.5（未点/不在水上/非本形态 = 1f）。 */
	public static float crabWaterSpeedMultiplier( Hero hero ){
		int lv = levelOf( hero, MobTalent.CRAB_WATER_STRIDE );
		if (lv <= 0 || !isGreatCrab( hero ) || Dungeon.level == null){
			return 1f;
		}
		if (hero.pos < 0 || hero.pos >= Dungeon.level.length() || !Dungeon.level.water[hero.pos]){
			return 1f;
		}
		return (lv >= 2) ? 1.5f : 1.25f;
	}

	// ———— 单手武器 / 坚硬护甲（背包为空时提升装备面板） ————

	/**
	 * 背包（主背包 + 收纳袋）里是否有近战武器。
	 * 注意：本方法会被 KindOfWeapon.min()/max() 在渲染线程调用（物品描述/升级页），
	 * 而 actor 线程会同时增删背包 → 必须快照 + 兜 RuntimeException（CME/AIOOBE），
	 * 并发失败时按"有"处理（不发加成），绝不闪退。
	 */
	private static boolean bagHasMeleeWeapon( Hero hero ){
		if (hero == null || hero.belongings == null){
			return true;	//取不到背包时按"有"处理，避免误发加成
		}
		try {
			for (com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag bag : hero.belongings.getBags()){
				for (com.shatteredpixel.shatteredpixeldungeon.items.Item it
						: bag.items.toArray( new com.shatteredpixel.shatteredpixeldungeon.items.Item[0] )){
					if (it instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon){
						return true;
					}
				}
			}
		} catch (RuntimeException race){
			return true;
		}
		return false;
	}

	/** 背包（主背包 + 收纳袋）里是否有任何装备（EquipableItem）；并发读取口径同 bagHasMeleeWeapon。 */
	private static boolean bagHasEquipment( Hero hero ){
		if (hero == null || hero.belongings == null){
			return true;
		}
		try {
			for (com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag bag : hero.belongings.getBags()){
				for (com.shatteredpixel.shatteredpixeldungeon.items.Item it
						: bag.items.toArray( new com.shatteredpixel.shatteredpixeldungeon.items.Item[0] )){
					if (it instanceof com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem){
						return true;
					}
				}
			}
		} catch (RuntimeException race){
			return true;
		}
		return false;
	}

	/** 单手武器：装备栏主手武器面板 min/max 加成（KindOfWeapon.min()/max() 调用；无则 0）。 */
	public static int crabWeaponPanelBonus( Object weapon, boolean min ){
		Hero hero = Dungeon.hero;
		if (hero == null || hero.belongings == null || weapon == null){
			return 0;
		}
		if (hero.belongings.weapon() != weapon
				|| !(weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon)){
			return 0;
		}
		int lv = levelOf( hero, MobTalent.CRAB_ONE_HANDED );
		if (lv <= 0 || bagHasMeleeWeapon( hero )){
			return 0;
		}
		if (min){
			return (lv >= 2) ? 3 : 2;
		}
		return (lv >= 2) ? 9 : 6;
	}

	/** 坚硬护甲：装备栏防具抵挡面板 min/max 加成（Armor.DRMin()/DRMax() 调用；无则 0）。 */
	public static int crabArmorPanelBonus( Object armor, boolean min ){
		Hero hero = Dungeon.hero;
		if (hero == null || hero.belongings == null || armor == null){
			return 0;
		}
		if (hero.belongings.armor() != armor){
			return 0;
		}
		int lv = levelOf( hero, MobTalent.CRAB_HARD_ARMOR );
		if (lv <= 0 || bagHasEquipment( hero )){
			return 0;
		}
		if (min){
			return (lv >= 2) ? 3 : 2;
		}
		return (lv >= 2) ? 5 : 3;
	}

	// ================================================================================================
	// ==================== 开拓者机器人（2026-11-15 新怪 · 中级池） ====================
	// ================================================================================================

	/** 适应性类型：无。 */
	public static final int PIONEER_ADAPT_NONE = 0;
	/** 适应性类型：物理防御。 */
	public static final int PIONEER_ADAPT_PHYS = 1;
	/** 适应性类型：魔法抗性。 */
	public static final int PIONEER_ADAPT_MAGIC = 2;

	/** 电流伤害来源（沿用死亡洞窟机器人口径，再补英雄侧常见电系）。 */
	private static final HashSet<Class> PIONEER_ELECTRIC_SOURCES = new HashSet<>();

	static {
		PIONEER_ELECTRIC_SOURCES.addAll( com.shatteredpixel.shatteredpixeldungeon.actors.Char.Property.ELECTRIC.resistances() );
		PIONEER_ELECTRIC_SOURCES.add( com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ElectricField.class );
		PIONEER_ELECTRIC_SOURCES.add( com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity.class );
		PIONEER_ELECTRIC_SOURCES.add( com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ElectricHorn.class );
		PIONEER_ELECTRIC_SOURCES.add( com.shatteredpixel.shatteredpixeldungeon.levels.traps.ShockingTrap.class );
		PIONEER_ELECTRIC_SOURCES.add( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HornedSheep.LightningBolt.class );
		PIONEER_ELECTRIC_SOURCES.add( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100.LightningBolt.class );
	}

	/** 是否为电场伤害来源（进入电场/电场伤害 → 立即过载）。 */
	private static boolean isElectricFieldSource( Object src ){
		return src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ElectricField
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
	}

	/** 是否为电流伤害来源。 */
	private static boolean isElectricSource( Object src ){
		if (src == null){
			return false;
		}
		for (Class c : PIONEER_ELECTRIC_SOURCES){
			if (c.isInstance( src )){
				return true;
			}
		}
		return false;
	}

	/** 当前是否处于过载（开拓者机器人）。 */
	public static boolean pioneerOverloaded( Hero hero ){
		return hero != null
				&& MobForm.currentKind( hero ) == MobKind.PIONEER_ROBOT
				&& hero.buff( PioneerOverload.class ) != null;
	}

	/** 过载攻速乘区（攻速 ×2；供 MobFormHooks.attackSpeedMultiplier）。 */
	public static float pioneerAttackSpeedMultiplier( Hero hero ){
		return pioneerOverloaded( hero ) ? 2f : 1f;
	}

	/** Char.damage：英雄受到电流伤害时累计；电场伤害直接过载，非电场累计3次过载。 */
	public static void onHeroTookElectricDamage( Hero hero, Object src ){
		if (hero == null || src == null){
			return;
		}
		//开拓者机器人：进入电场立即过载；非电场累计 3 次过载
		if (MobForm.currentKind( hero ) == MobKind.PIONEER_ROBOT){
			if (isElectricFieldSource( src )){
				triggerPioneerOverload( hero, true );
				return;
			}
			if (!isElectricSource( src )){
				return;
			}
			int hits = MobFormTracker.addPioneerElectricHit( hero );
			if (hits >= 3){
				triggerPioneerOverload( hero, false );
			}
			return;
		}
		//蕴魔机器人（2026-12-01）：同样受 3 次电流伤害进入过载
		if (MobForm.currentKind( hero ) == MobKind.MAGIC_ROBOT){
			if (levelOf( hero, MobTalent.ROBOT_OVERLOAD ) <= 0){
				return;
			}
			if (isElectricFieldSource( src )){
				triggerRobotOverload( hero, true );
				return;
			}
			if (!isElectricSource( src )){
				return;
			}
			if (MobFormTracker.addRobotElectricHit( hero ) >= 3){
				triggerRobotOverload( hero, false );
			}
		}
	}

	/**
	 * 进入过载（冷却中/已过载忽略）。
	 * @param fromField true=进入电场触发（提示文案不同）
	 */
	public static void triggerPioneerOverload( Hero hero, boolean fromField ){
		if (hero == null || !hero.isAlive() || MobForm.currentKind( hero ) != MobKind.PIONEER_ROBOT){
			return;
		}
		if (hero.buff( PioneerOverload.class ) != null){
			return;
		}
		if (MobFormTracker.pioneerOverloadCooldown( hero ) > 0){
			return;
		}
		Buff.affect( hero, PioneerOverload.class, PioneerOverload.DURATION );
		MobFormTracker.setPioneerOverloadCooldown( hero, 20 );
		MobFormTracker.resetPioneerElectricHits( hero );
		if (hero.sprite != null){
			hero.sprite.centerEmitter().burst(
					com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle.FACTORY, 12 );
			hero.sprite.flash();
		}
		GLog.p( "过载！攻速与移速翻倍 6 回合，但每回合结束损失 5% 最大生命"
				+ (fromField ? "（电场触发）" : "") );
	}

	/**
	 * 过载状态：6回合攻速/移速翻倍；每回合结束自损 5% 最大生命；
	 * 电流场天赋按自损值对1范围敌人造成电流伤害；进入水中立即结束。
	 */
	public static class PioneerOverload extends FlavourBuff {

		public static final float DURATION = 6f;

		{
			type = buffType.POSITIVE;
			announced = true;
		}

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive()
					|| MobForm.currentKind( hero ) != MobKind.PIONEER_ROBOT){
				detach();
				return true;
			}
			if (Dungeon.level != null && hero.pos >= 0 && hero.pos < Dungeon.level.length()
					&& Dungeon.level.map[hero.pos] == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER){
				GLog.i( "进入水中，过载立刻结束" );
				detach();
				return true;
			}

			//每回合结束损失 5% 最大生命（直接扣血，绕过护盾/防御）
			int loss = Math.max( 1, Math.round( hero.HT * 0.05f ) );
			hero.HP -= loss;
			if (hero.sprite != null){
				hero.sprite.showStatus( CharSprite.NEGATIVE, Integer.toString( loss ) );
				hero.sprite.centerEmitter().burst(
						com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle.FACTORY, 3 );
			}
			if (hero.HP <= 0){
				hero.die( this );
				detach();
				return true;
			}

			//电流场：自损值×0.3/0.45 的电流伤害，1范围敌人
			int lv = levelOf( hero, MobTalent.PIONEER_ELECTRIC_FIELD );
			if (lv > 0 && Dungeon.level != null){
				int dmg = Math.max( 1, Math.round( loss * (lv >= 2 ? 0.45f : 0.3f) ) );
				for (Char ch : Actor.chars()){
					if (ch == null || ch == hero || !ch.isAlive()
							|| ch.alignment != Char.Alignment.ENEMY
							|| Dungeon.level.distance( hero.pos, ch.pos ) > 1){
						continue;
					}
					ch.damage( dmg, new PioneerElectricDamage() );
					if (ch.sprite != null){
						ch.sprite.centerEmitter().burst(
								com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle.FACTORY, 4 );
					}
				}
				if (hero.sprite != null){
					hero.sprite.centerEmitter().burst(
							com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle.FACTORY, 8 );
				}
			}

			spend( TICK );
			if (cooldown() <= 0f){
				detach();
			}
			return true;
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.HASTE;
		}

		@Override
		public void tintIcon( com.watabou.noosa.Image icon ){
			icon.hardlight( 0.85f, 0.45f, 1f );
		}

		@Override
		public float iconFadePercent(){
			return Math.max( 0f, cooldown() / DURATION );
		}

		@Override
		public String iconTextDisplay(){
			return Integer.toString( (int)cooldown() );
		}

		@Override
		public String desc(){
			return "过载：攻速与移速翻倍，持续 " + (int)cooldown() + " 回合；每回合结束损失 5% 最大生命。";
		}
	}

	/** 战斗伤害判定（同死亡洞窟开拓者：近战/投掷/魔法弹；DOT/陷阱/环境/饥饿不算）。 */
	private static boolean isCombatDamageSource( Object src ){
		if (src == null){
			return false;
		}
		if (src instanceof Char || src instanceof Item){
			return true;
		}
		if (src instanceof Buff
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger){
			return false;
		}
		return com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic.RESISTS.contains( src.getClass() );
	}

	/** 适应性：本场战斗首次受到战斗伤害时，按类型掷 1~4/1~6 防御或魔抗，直到脱战。 */
	public static void pioneerAdaptOnDamage( Hero hero, Object src, int effectiveDamage ){
		if (hero == null || !hero.isAlive() || effectiveDamage <= 0
				|| MobForm.currentKind( hero ) != MobKind.PIONEER_ROBOT){
			return;
		}
		int lv = levelOf( hero, MobTalent.PIONEER_ADAPT );
		if (lv <= 0 || MobFormTracker.pioneerAdaptType( hero ) != PIONEER_ADAPT_NONE){
			return;
		}
		if (!isCombatDamageSource( src )){
			return;
		}
		boolean magic = com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic.RESISTS
				.contains( src.getClass() );
		int value = Random.NormalIntRange( 1, (lv >= 2) ? 6 : 4 );
		MobFormTracker.setPioneerAdapt( hero, magic ? PIONEER_ADAPT_MAGIC : PIONEER_ADAPT_PHYS, value );
		GLog.p( "适应性：获得 " + value + (magic ? " 点魔抗" : " 点防御") + "，直到脱战" );
	}

	/** 适应性·物理防御加值（进入 drRoll / drMaxValue）。 */
	public static int pioneerAdaptDefenseBonus( Hero hero ){
		if (hero == null || MobForm.currentKind( hero ) != MobKind.PIONEER_ROBOT){
			return 0;
		}
		return MobFormTracker.pioneerAdaptType( hero ) == PIONEER_ADAPT_PHYS
				? MobFormTracker.pioneerAdaptValue( hero ) : 0;
	}

	/** 适应性·魔法抗性加值（每次魔法伤害固定减伤）。 */
	public static int pioneerAdaptMagicResist( Hero hero ){
		if (hero == null || MobForm.currentKind( hero ) != MobKind.PIONEER_ROBOT){
			return 0;
		}
		return MobFormTracker.pioneerAdaptType( hero ) == PIONEER_ADAPT_MAGIC
				? MobFormTracker.pioneerAdaptValue( hero ) : 0;
	}

	/** 铁头：免疫中毒 buff（+1/+2 均生效）。 */
	public static boolean pioneerIronHeadPoisonBuffImmune( Hero hero ){
		return levelOf( hero, MobTalent.PIONEER_IRON_HEAD ) > 0;
	}

	/** 铁头：+2 免疫中毒伤害（Poison/ToxicGas/毒镖陷阱/毒元素附伤；不含腐蚀）。 */
	public static boolean pioneerPoisonDamageImmune( Hero hero, Object src ){
		if (levelOf( hero, MobTalent.PIONEER_IRON_HEAD ) < 2 || src == null){
			return false;
		}
		return src instanceof Poison
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap;
	}

	/**
	 * 抗性提升：装备词条伤害减免低于 20%/30% 时，把差额作为独立最终乘区补足。
	 * （既有词条减伤仍先结算；本乘区按「目标总减伤 ÷ 当前总减伤」折算，保证最终合计达到阈值。）
	 */
	public static int pioneerResistanceBoostReduce( Hero hero, int dmg ){
		if (hero == null || dmg <= 0){
			return dmg;
		}
		int lv = levelOf( hero, MobTalent.PIONEER_RESIST_BOOST );
		if (lv <= 0){
			return dmg;
		}
		int threshold = (lv >= 2) ? 30 : 20;
		int current = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.damageReductionPercent();
		if (current >= threshold){
			return dmg;
		}
		float currentMul = Math.max( 0.01f, 1f - current / 100f );
		float targetMul = 1f - threshold / 100f;
		return Math.max( 0, Math.round( dmg * (targetMul / currentMul) ) );
	}

	/** 移动后即时结算：进入水中立刻结束过载；踩进电场立刻过载。 */
	public static void onHeroMovedPioneer( Hero hero ){
		if (hero == null || MobForm.currentKind( hero ) != MobKind.PIONEER_ROBOT
				|| Dungeon.level == null || hero.pos < 0 || hero.pos >= Dungeon.level.length()){
			return;
		}
		boolean inWater = Dungeon.level.map[hero.pos] == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER;
		PioneerOverload overload = hero.buff( PioneerOverload.class );
		if (overload != null && inWater){
			GLog.i( "进入水中，过载立刻结束" );
			overload.detach();
			return;
		}
		if (overload == null && MobFormTracker.pioneerOverloadCooldown( hero ) <= 0
				&& com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs.electricAt( hero.pos )){
			triggerPioneerOverload( hero, true );
		}
	}

	// ================================================================================================
	// ==================== 吸血蝙蝠（2026-11-16 新怪 · 中级池） ====================
	// ================================================================================================

	/** 近战吸血百分比：基础15%；目标带流血时按渴血档位 +10%/+15%。 */
	public static float vampireBatLifestealPct( Hero hero, Char enemy ){
		if (hero == null || MobForm.currentKind( hero ) != MobKind.VAMPIRE_BAT){
			return 0f;
		}
		float pct = 0.15f;
		int thirst = levelOf( hero, MobTalent.VAMPIRE_BLOOD_THIRST );
		if (thirst > 0 && enemy != null && enemy.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding.class ) != null){
			pct += (thirst >= 2) ? 0.15f : 0.10f;
		}
		return pct;
	}

	/** 渴血：近战命中时，对命中前已流血的目标立刻结算 1/2 回合流血伤害并扣除对应强度。 */
	private static void vampireBloodThirstOnMeleeHit( Hero hero, Char enemy ){
		int lv = levelOf( hero, MobTalent.VAMPIRE_BLOOD_THIRST );
		if (lv <= 0 || enemy == null || !enemy.isAlive()){
			return;
		}
		//弓射击虽走 near-melee 链路，但不是近战攻击：渴血不生效
		if (hero.belongings == null
				|| hero.belongings.attackingWeapon()
						instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow){
			return;
		}
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding bleed =
				enemy.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding.class );
		if (bleed == null){
			return;
		}
		int turns = (lv >= 2) ? 2 : 1;
		int tick = Math.round( bleed.level() );
		if (tick > 0){
			enemy.damage( tick * turns, hero );
		}
		bleed.consumeTurns( turns );
	}

	/** 流血打击：近战命中 15%/25% 概率施加流血 4/5 回合。 */
	public static void vampireBleedStrikeOnMeleeHit( Hero hero, Char enemy ){
		int lv = levelOf( hero, MobTalent.VAMPIRE_BLEED_STRIKE );
		if (lv <= 0 || enemy == null || !enemy.isAlive()){
			return;
		}
		float chance = (lv >= 2) ? 0.25f : 0.15f;
		if (Random.Float() < chance){
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding bleed =
					Buff.affect( enemy, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding.class );
			if (bleed != null){
				bleed.set( (lv >= 2) ? 5f : 4f );
			}
		}
	}

	/** 吸血鬼之牙：本形态吸血疲劳持续时间 7/3 回合（无该天赋=0）。 */
	public static int vampireFatigueTurns( Hero hero ){
		int lv = levelOf( hero, MobTalent.VAMPIRE_FANG );
		return (lv >= 2) ? 3 : (lv > 0 ? 7 : 0);
	}

	/** 血液屏障：吸血过量治疗转护盾（上限 15/30，持续到被打破），返回未转化溢出。 */
	public static int vampireBloodBarrierOverflow( Hero hero, int overflow ){
		if (hero == null || overflow <= 0){
			return overflow;
		}
		int lv = levelOf( hero, MobTalent.VAMPIRE_BLOOD_BARRIER );
		if (lv <= 0){
			return overflow;
		}
		int cap = (lv >= 2) ? 30 : 15;
		VampireBloodShield shield = hero.buff( VampireBloodShield.class );
		if (shield == null){
			shield = Buff.affect( hero, VampireBloodShield.class );
		}
		int add = Math.min( overflow, Math.max( 0, cap - shield.shielding() ) );
		if (add > 0){
			//严格上限：跳过治疗护盾增幅，避免超出 15/30
			shield.incShieldRaw( add );
			if (hero.sprite != null){
				hero.sprite.showStatus( CharSprite.POSITIVE, "+" + add );
			}
		}
		return overflow - add;
	}

	/** 流血伤害钩子（Bleeding.act 调用）：1范围内敌人流血时，舔舐回复英雄。 */
	public static void onEnemyBleedDamage( Char victim, int lostHp ){
		if (victim == null || lostHp <= 0 || victim.alignment != Char.Alignment.ENEMY
				|| Dungeon.hero == null || Dungeon.level == null){
			return;
		}
		Hero hero = Dungeon.hero;
		int lv = levelOf( hero, MobTalent.VAMPIRE_LICK );
		if (lv <= 0 || !hero.isAlive()
				|| Dungeon.level.distance( hero.pos, victim.pos ) > 1){
			return;
		}
		int heal = Math.max( 1, Math.round( lostHp * ((lv >= 2) ? 1f : 0.5f) ) );
		heal = Math.max( 1, Math.round( heal
				* com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.healShieldMultiplier() ) );
		heal = Math.min( heal, hero.HT - hero.HP );
		if (heal > 0){
			hero.HP += heal;
			if (hero.sprite != null){
				hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( heal ), FloatingText.HEALING );
			}
		}
	}

	/** 超音速飞行/后遗症移速乘区（非蝙蝠形态/无状态=1）。 */
	public static float vampireMoveMultiplier( Hero hero ){
		float mult = 1f;
		if (hero == null || MobForm.currentKind( hero ) != MobKind.VAMPIRE_BAT){
			return 1f;
		}
		VampireSupersonic fast = hero.buff( VampireSupersonic.class );
		if (fast != null){
			mult *= (fast.lv >= 2) ? 3.5f : 3f;
		}
		if (hero.buff( VampireSupersonicSlow.class ) != null){
			mult *= 0.5f;
		}
		return mult;
	}

	/** 音速攻击/后遗症攻速乘区（非蝙蝠形态/无状态=1）。 */
	public static float vampireAttackSpeedMultiplier( Hero hero ){
		float mult = 1f;
		if (hero == null || MobForm.currentKind( hero ) != MobKind.VAMPIRE_BAT){
			return 1f;
		}
		VampireSonicAttack fast = hero.buff( VampireSonicAttack.class );
		if (fast != null){
			mult *= (fast.lv >= 2) ? 3f : 2f;
		}
		VampireSonicSlow slow = hero.buff( VampireSonicSlow.class );
		if (slow != null){
			mult *= (slow.lv >= 2) ? 0.6f : 0.75f;
		}
		return mult;
	}

	/** 蝙蝠支援：召唤持续计时；到期消散并开始 120 回合冷却。 */
	public static void tickVampireBatSupport( Hero hero ){
		int left = MobFormTracker.summonTimer( hero, MobTalent.VAMPIRE_BAT_SUPPORT );
		if (left <= 0){
			return;
		}
		left--;
		MobFormTracker.setSummonTimer( hero, MobTalent.VAMPIRE_BAT_SUPPORT, left );
		if (left > 0){
			return;
		}
		expireVampireBats();
		MobFormTracker.setCooldown( hero, MobTalent.VAMPIRE_BAT_SUPPORT, 120 );
		GLog.i( "蝙蝠支援：召唤的蝙蝠已消散（冷却 120 回合）" );
	}

	/** 全体召唤蝙蝠消散（无尸体/无掉落）。 */
	public static void expireVampireBats(){
		for (Char ch : Actor.chars()){
			if (ch instanceof MobAllyVampireBat && ch.isAlive()){
				((MobAllyVampireBat) ch).expire();
			}
		}
	}

	/** 超音速飞行：移速 ×3/×3.5，3/4 回合；自然结束后移速 ×0.5 持续 5 回合。 */
	public static class VampireSupersonic extends FlavourBuff {

		public int lv = 1;

		{
			type = buffType.POSITIVE;
			announced = true;
		}

		@Override
		public boolean act(){
			if (!(target instanceof Hero) || MobForm.currentKind( (Hero) target ) != MobKind.VAMPIRE_BAT){
				detach();
				return true;
			}
			spend( TICK );
			if (cooldown() <= 0f){
				Buff.affect( (Hero) target, VampireSupersonicSlow.class, 5f ).lv = lv;
				detach();
			}
			return true;
		}

		@Override public int icon(){ return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.HASTE; }
		@Override public void tintIcon( com.watabou.noosa.Image icon ){ icon.hardlight(0.4f, 0.9f, 1f); }
		@Override public String desc(){ return "超音速飞行：移速大幅提升，持续 " + (int)Math.ceil(cooldown()) + " 回合。"; }

		@Override public void storeInBundle( com.watabou.utils.Bundle b ){
			super.storeInBundle( b ); b.put( "vampireSupersonicLv", lv );
		}
		@Override public void restoreFromBundle( com.watabou.utils.Bundle b ){
			super.restoreFromBundle( b ); lv = b.getInt( "vampireSupersonicLv" );
		}
	}

	/** 超音速飞行后遗症：移速 ×0.5 持续 5 回合。 */
	public static class VampireSupersonicSlow extends FlavourBuff {
		public int lv = 1;
		{ type = buffType.NEGATIVE; }
		@Override public int icon(){ return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.HASTE; }
		@Override public void tintIcon( com.watabou.noosa.Image icon ){ icon.hardlight(1f, 0.3f, 0.3f); }
		@Override public String desc(){ return "超音速飞行后遗症：移速 -50%，持续 " + (int)Math.ceil(cooldown()) + " 回合。"; }
		@Override public void storeInBundle( com.watabou.utils.Bundle b ){
			super.storeInBundle( b ); b.put( "vampireSupersonicSlowLv", lv );
		}
		@Override public void restoreFromBundle( com.watabou.utils.Bundle b ){
			super.restoreFromBundle( b ); lv = b.getInt( "vampireSupersonicSlowLv" );
		}
	}

	/** 音速攻击：攻速 ×2/×3，3 回合；自然结束后攻速 ×0.75/×0.6 持续 6 回合。 */
	public static class VampireSonicAttack extends FlavourBuff {

		public int lv = 1;

		{
			type = buffType.POSITIVE;
			announced = true;
		}

		@Override
		public boolean act(){
			if (!(target instanceof Hero) || MobForm.currentKind( (Hero) target ) != MobKind.VAMPIRE_BAT){
				detach();
				return true;
			}
			spend( TICK );
			if (cooldown() <= 0f){
				Buff.affect( (Hero) target, VampireSonicSlow.class, 6f ).lv = lv;
				detach();
			}
			return true;
		}

		@Override public int icon(){ return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.HASTE; }
		@Override public void tintIcon( com.watabou.noosa.Image icon ){ icon.hardlight(1f, 0.8f, 0.2f); }
		@Override public String desc(){ return "音速攻击：攻速大幅提升，持续 " + (int)Math.ceil(cooldown()) + " 回合。"; }

		@Override public void storeInBundle( com.watabou.utils.Bundle b ){
			super.storeInBundle( b ); b.put( "vampireSonicLv", lv );
		}
		@Override public void restoreFromBundle( com.watabou.utils.Bundle b ){
			super.restoreFromBundle( b ); lv = b.getInt( "vampireSonicLv" );
		}
	}

	/** 音速攻击后遗症：攻速 ×0.75/×0.6 持续 6 回合。 */
	public static class VampireSonicSlow extends FlavourBuff {
		public int lv = 1;
		{ type = buffType.NEGATIVE; }
		@Override public int icon(){ return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.HASTE; }
		@Override public void tintIcon( com.watabou.noosa.Image icon ){ icon.hardlight(1f, 0.3f, 0.3f); }
		@Override public String desc(){ return "音速攻击后遗症：攻速下降，持续 " + (int)Math.ceil(cooldown()) + " 回合。"; }
		@Override public void storeInBundle( com.watabou.utils.Bundle b ){
			super.storeInBundle( b ); b.put( "vampireSonicSlowLv", lv );
		}
		@Override public void restoreFromBundle( com.watabou.utils.Bundle b ){
			super.restoreFromBundle( b ); lv = b.getInt( "vampireSonicSlowLv" );
		}
	}

	/** 音速攻击·友军增益：攻速 ×1.5/×2，3 回合（Mob.attackDelay 读取）。 */
	public static class VampireSonicAlly extends FlavourBuff {
		public float mult = 1.5f;
		{ type = buffType.POSITIVE; }
		@Override public int icon(){ return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.HASTE; }
		@Override public void tintIcon( com.watabou.noosa.Image icon ){ icon.hardlight(1f, 0.8f, 0.2f); }
		@Override public String desc(){ return "音速攻击：攻速提升，持续 " + (int)Math.ceil(cooldown()) + " 回合。"; }
		@Override public void storeInBundle( com.watabou.utils.Bundle b ){
			super.storeInBundle( b ); b.put( "vampireSonicAllyMult", mult );
		}
		@Override public void restoreFromBundle( com.watabou.utils.Bundle b ){
			super.restoreFromBundle( b ); mult = b.getFloat( "vampireSonicAllyMult" );
		}
	}

	/** 血液屏障：吸血溢出转化的护盾（上限 15/30，持续到被打破）。 */
	public static class VampireBloodShield extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff {
		{ type = buffType.POSITIVE; }
		@Override public boolean act(){ spend( TICK ); return true; }
		@Override public int icon(){ return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.ARMOR; }
		@Override public void tintIcon( com.watabou.noosa.Image icon ){ icon.hardlight(1f, 0.35f, 0.35f); }
		@Override public String iconTextDisplay(){ return Integer.toString( shielding() ); }
		@Override public String desc(){ return "血液屏障：" + shielding() + " 点护盾（吸血溢出转化）。"; }
	}

	// ================================================================================================
	// ==================== 蕴魔机器人（2026-12-01 新怪 · 中级池） ====================
	// ================================================================================================

	/** 魔法光球上限。 */
	private static final int ROBOT_ORB_CAP = 2;
	/** 产球基础间隔（回合）。 */
	private static final int ROBOT_ORB_INTERVAL = 10;
	/** 过载结束后的锁定回合。 */
	private static final int ROBOT_OVERLOAD_LOCK = 20;

	/** 每英雄回合结算（MobFormTracker.act 调用）。 */
	public static void onTrackerTickMagicBot( Hero hero ){
		if (hero == null || MobForm.currentKind( hero ) != MobKind.MAGIC_ROBOT || !hero.isAlive()){
			return;
		}

		//过载结束后的锁定递减
		int lock = MobFormTracker.robotOverloadCooldown( hero );
		if (lock > 0){
			MobFormTracker.setRobotOverloadCooldown( hero, lock - 1 );
		}

		//每回合开始：视野内最近、弹道可达的敌人 → 1 颗光球飞向敌人
		if (MobFormTracker.robotOrbCount( hero ) > 0){
			Char target = findRobotOrbTarget( hero );
			if (target != null){
				fireRobotOrb( hero, target );
			}
		}

		//产球计时：过载期间间隔减半；拥有充能 BUFF 时每回合额外 +1 计时
		boolean overload = hero.buff( RobotOverload.class ) != null;
		int interval = overload ? Math.max( 1, ROBOT_ORB_INTERVAL / 2 ) : ROBOT_ORB_INTERVAL;
		int step = 1;
		if (hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging.class ) != null
				|| hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge.class ) != null){
			step++;
		}
		int timer = MobFormTracker.robotOrbTimer( hero ) + step;
		if (timer >= interval){
			timer -= interval;
			MobFormTracker.setRobotOrbCount( hero,
					Math.min( ROBOT_ORB_CAP, MobFormTracker.robotOrbCount( hero ) + 1 ) );
		}
		MobFormTracker.setRobotOrbTimer( hero, timer );
		syncRobotOrbs( hero );

		//充电：持有充能 BUFF 时每回合回血（+2 追加回饥饿）
		int recharge = levelOf( hero, MobTalent.ROBOT_RECHARGE );
		if (recharge > 0 && (hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging.class ) != null
				|| hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge.class ) != null)){
			int heal = (recharge >= 2) ? 3 : 2;
			if (hero.HP < hero.HT){
				hero.HP = Math.min( hero.HT, hero.HP + heal );
				if (hero.sprite != null){
					hero.sprite.showStatus( CharSprite.POSITIVE, "+" + heal );
				}
			}
			if (recharge >= 2){
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger hunger =
						hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger.class );
				if (hunger != null){
					hunger.satisfy( 15 );
				}
			}
		}

		//魔法屏障：血量低于 50% 时获得魔法免疫（每场战斗一次）
		onHeroHpBelowHalfForBarrier( hero );
	}

	/** 魔法光球索敌：视野内、6 格内、直线弹道可达的最近敌人。 */
	private static Char findRobotOrbTarget( Hero hero ){
		if (Dungeon.level == null){
			return null;
		}
		Char best = null;
		int bestDist = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()){
			if (ch == null || ch == hero || !ch.isAlive()){
				continue;
			}
			if (ch.alignment != Char.Alignment.ENEMY){
				continue;
			}
			if (ch.pos < 0 || ch.pos >= Dungeon.level.heroFOV.length || !Dungeon.level.heroFOV[ch.pos]){
				continue;
			}
			int d = Dungeon.level.distance( hero.pos, ch.pos );
			if (d > 6 || d >= bestDist){
				continue;
			}
			if (new com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica(
					hero.pos, ch.pos, com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica.MAGIC_BOLT
			).collisionPos != ch.pos){
				continue;
			}
			best = ch;
			bestDist = d;
		}
		return best;
	}

	/** 发射 1 颗魔法光球：2~8 + 法杖回收加成 + 法伤，走 LegendMagic 通道（法术增幅/珠光护手自动生效）。 */
	private static void fireRobotOrb( Hero hero, Char target ){
		if (target == null || !target.isAlive()){
			return;
		}
		MobFormTracker.setRobotOrbCount( hero, MobFormTracker.robotOrbCount( hero ) - 1 );

		//蕴魔机器人同款紫色魔法球弹道（纯表现，异常不影响结算）
		try {
			if (hero.sprite != null && hero.sprite.parent != null && target.sprite != null){
				hero.sprite.parent.add( new com.shatteredpixel.shatteredpixeldungeon.effects.DeathCaveMagicOrbFx(
						hero.sprite.center(), target.sprite.destinationCenter() ) );
			}
		} catch (Throwable ignored){
		}

		int min = 2 + MobFormTracker.robotWandMinBonus( hero );
		int max = 8 + MobFormTracker.robotWandMaxBonus( hero );
		int base = Random.NormalIntRange( min, Math.max( min, max ) )
				+ MobFormTracker.robotMagicPower( hero );
		target.damage( Math.max( 1, base ), new com.shatteredpixel.shatteredpixeldungeon.actors.legend
				.LegendTalentFuncs.LegendMagic() );
		if (target.sprite != null){
			target.sprite.flash();
		}
		com.watabou.noosa.audio.Sample.INSTANCE.play(
				com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.ZAP );
		syncRobotOrbs( hero );
	}

	/** 同步英雄周围的光球环绕视觉（复用机甲毁灭弹幕的光球环）。 */
	private static void syncRobotOrbs( Hero hero ){
		try {
			int count = MobFormTracker.robotOrbCount( hero );
			if (count <= 0){
				com.shatteredpixel.shatteredpixeldungeon.effects.MechOrbRing.removeRing();
			} else {
				com.shatteredpixel.shatteredpixeldungeon.effects.MechOrbRing.sync( hero, count, 0 );
			}
		} catch (Throwable ignored){
		}
	}

	/** 进入过载（冷却中/已过载/未学天赋忽略）。 */
	public static void triggerRobotOverload( Hero hero, boolean fromField ){
		if (hero == null || !hero.isAlive() || MobForm.currentKind( hero ) != MobKind.MAGIC_ROBOT){
			return;
		}
		if (levelOf( hero, MobTalent.ROBOT_OVERLOAD ) <= 0){
			return;
		}
		if (hero.buff( RobotOverload.class ) != null){
			return;
		}
		if (MobFormTracker.robotOverloadCooldown( hero ) > 0){
			return;
		}
		Buff.affect( hero, RobotOverload.class, 8f );
		MobFormTracker.resetRobotElectricHits( hero );
		if (hero.sprite != null){
			hero.sprite.centerEmitter().burst(
					com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle.FACTORY, 12 );
			hero.sprite.flash();
		}
		GLog.p( "过载！魔法光球生成加速 8 回合"
				+ (levelOf( hero, MobTalent.ROBOT_OVERLOAD ) >= 2 ? "、移速 +50%" : "")
				+ "，结束后麻痹 2 回合" + (fromField ? "（电场触发）" : "") );
	}

	/** 过载 +2：过载期间移速 ×1.5（供 MobFormHooks.moveSpeedMultiplier）。 */
	public static float robotMoveMultiplier( Hero hero ){
		if (hero == null || MobForm.currentKind( hero ) != MobKind.MAGIC_ROBOT){
			return 1f;
		}
		if (hero.buff( RobotOverload.class ) != null && levelOf( hero, MobTalent.ROBOT_OVERLOAD ) >= 2){
			return 1.5f;
		}
		return 1f;
	}

	/** 禁魔石：每次受到魔法伤害独立掷点 1~3 / 1~5（供 MobFormHooks.magicResistBonus）。 */
	public static int magicStoneMagicResist( Hero hero ){
		int lv = levelOf( hero, MobTalent.ROBOT_MAGIC_STONE );
		if (lv <= 0){
			return 0;
		}
		return Random.NormalIntRange( 1, (lv >= 2) ? 5 : 3 );
	}

	/** 魔法屏障：血量低于 50% 时挂魔法免疫（每场战斗一次；由 Hero.damage 调用）。 */
	public static void onHeroHpBelowHalfForBarrier( Hero hero ){
		if (hero == null || !hero.isAlive() || MobForm.currentKind( hero ) != MobKind.MAGIC_ROBOT){
			return;
		}
		if (hero.HP <= 0 || hero.HP * 2 >= hero.HT){
			return;
		}
		int lv = levelOf( hero, MobTalent.ROBOT_MAGIC_BARRIER );
		if (lv <= 0 || MobFormTracker.robotBarrierUsed( hero )){
			return;
		}
		MobFormTracker.setRobotBarrierUsed( hero, true );
		int turns = (lv >= 2) ? 8 : 5;
		Buff.affect( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune.class, (float)turns );
		GLog.p( "魔法屏障：获得魔法免疫 " + turns + " 回合" );
	}

	/** 法杖回收：本形态且已学天赋、目标为伤害类法杖时可吞噬。 */
	public static boolean canDevourWand( Hero hero, Item item ){
		return hero != null
				&& item instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.DamageWand
				&& MobForm.currentKind( hero ) == MobKind.MAGIC_ROBOT
				&& levelOf( hero, MobTalent.ROBOT_WAND_RECYCLE ) > 0;
	}

	/** 法杖回收：吞噬法杖，把其最高/最低伤害的 40%/50% 永久累计为魔法球加成。 */
	public static void devourWand( Hero hero, Item item ){
		if (!canDevourWand( hero, item )){
			return;
		}
		int lv = levelOf( hero, MobTalent.ROBOT_WAND_RECYCLE );
		float pct = (lv >= 2) ? 0.5f : 0.4f;
		com.shatteredpixel.shatteredpixeldungeon.items.wands.DamageWand wand =
				(com.shatteredpixel.shatteredpixeldungeon.items.wands.DamageWand) item;
		int min = Math.max( 0, (int)Math.floor( wand.min() * pct ) );
		int max = Math.max( min, (int)Math.floor( wand.max() * pct ) );

		String name = wand.name();
		com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag owner =
				findBagContaining( hero.belongings.backpack, item );
		if (owner == null){
			GLog.w( "法杖回收：无法从背包中取出该法杖" );
			return;
		}
		Dungeon.quickslot.clearItem( item );
		item.updateQuickslot();
		item.detach( owner );
		//确认已从背包移除后再累计加成，避免异常路径下"吞了但没消失"
		MobFormTracker.addRobotWandBonus( hero, min, max );
		GLog.p( "法杖回收：吞噬「" + name + "」，魔法球伤害 +" + min + "~" + max );
		hero.spendAndNext( Actor.TICK );
	}

	/** 递归查找物品所在背包（含法杖袋等子背包）。 */
	private static com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag findBagContaining(
			com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag bag, Item item ){
		if (bag == null || item == null){
			return null;
		}
		if (bag.items.contains( item )){
			return bag;
		}
		for (Item it : bag.items){
			if (it instanceof com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag){
				com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag found =
						findBagContaining( (com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag)it, item );
				if (found != null){
					return found;
				}
			}
		}
		return null;
	}

	/** 过载状态：8 回合；不可净化；结束麻痹 2 回合并进入 20 回合锁定。 */
	public static class RobotOverload extends FlavourBuff {

		public static final float DURATION = 8f;

		{
			type = buffType.POSITIVE;
			announced = true;
		}

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero)target : null;
			if (hero == null || !hero.isAlive() || MobForm.currentKind( hero ) != MobKind.MAGIC_ROBOT){
				detach();
				return true;
			}
			spend( TICK );
			if (cooldown() <= 0f){
				detach();
			}
			return true;
		}

		@Override
		public void detach(){
			Hero hero = target instanceof Hero ? (Hero)target : null;
			boolean applyEnd = hero != null && hero.isAlive()
					&& MobForm.currentKind( hero ) == MobKind.MAGIC_ROBOT;
			super.detach();
			if (applyEnd){
				Buff.prolong( hero, Paralysis.class, 2f );
				MobFormTracker.setRobotOverloadCooldown( hero, ROBOT_OVERLOAD_LOCK );
				MobFormTracker.resetRobotElectricHits( hero );
				GLog.i( "过载结束：麻痹 2 回合，20 回合内无法再次过载" );
			}
		}

		@Override public int icon(){ return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.HASTE; }
		@Override public void tintIcon( com.watabou.noosa.Image icon ){ icon.hardlight(0.85f, 0.45f, 1f); }
		@Override public float iconFadePercent(){ return Math.max( 0f, cooldown() / DURATION ); }
		@Override public String iconTextDisplay(){ return Integer.toString( (int)cooldown() ); }
		@Override public String desc(){
			return "过载：魔法光球生成加速" + (levelOf( Dungeon.hero, MobTalent.ROBOT_OVERLOAD ) >= 2 ? "、移速 +50%" : "")
					+ "，持续 " + (int)cooldown() + " 回合；结束后麻痹 2 回合。";
		}
	}

	/**
	 * 轰击标记追踪：标记 3×3 区域，下回合激光爆炸一次（3~10 / 4~12 + 法伤）。
	 * 复用轨道炮的标记与激光特效；伤害走 LegendMagic 通道。
	 */
	public static class RobotBombardTracker extends FlavourBuff {

		public int lv = 1;
		public ArrayList<Integer> cells = new ArrayList<>();
		/** 施放时所在楼层：换层后标记作废，避免在新楼层同格误炸。 */
		public int depth = -1;

		{ type = buffType.NEUTRAL; }

		public void setup( int level, int center ){
			lv = Math.max( 1, Math.min( 2, level ) );
			depth = Dungeon.depth;
			cells.clear();
			if (Dungeon.level == null || center < 0){
				return;
			}
			int w = Dungeon.level.width();
			int cx = center % w;
			int cy = center / w;
			for (int dy = -1; dy <= 1; dy++){
				for (int dx = -1; dx <= 1; dx++){
					int x = cx + dx;
					int y = cy + dy;
					if (x < 0 || y < 0 || x >= w || y >= Dungeon.level.height()){
						continue;
					}
					int c = x + y * w;
					if (Dungeon.level.solid[c]){
						continue;
					}
					cells.add( c );
				}
			}
			try {
				com.shatteredpixel.shatteredpixeldungeon.effects.OrbitalMarkFx.syncCells( cells, cells );
			} catch (Throwable ignored){
			}
		}

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero)target : null;
			if (hero == null || !hero.isAlive() || MobForm.currentKind( hero ) != MobKind.MAGIC_ROBOT
					|| depth != Dungeon.depth || cells.isEmpty()){
				cleanupFx();
				detach();
				return true;
			}
			try {
				com.shatteredpixel.shatteredpixeldungeon.effects.OrbitalLaserFx.show( cells, 1 );
			} catch (Throwable ignored){
			}
			int min = (lv >= 2) ? 4 : 3;
			int max = (lv >= 2) ? 12 : 10;
			for (Char ch : Actor.chars()){
				if (ch == null || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY
						|| !cells.contains( ch.pos )){
					continue;
				}
				int dmg = Random.NormalIntRange( min, max ) + MobFormTracker.robotMagicPower( hero );
				ch.damage( Math.max( 1, dmg ), new com.shatteredpixel.shatteredpixeldungeon.actors.legend
						.LegendTalentFuncs.LegendMagic() );
				if (ch.sprite != null){
					ch.sprite.flash();
				}
			}
			GLog.p( "轰击：激光爆炸落下！" );
			cleanupFx();
			detach();
			return true;
		}

		private void cleanupFx(){
			try {
				com.shatteredpixel.shatteredpixeldungeon.effects.OrbitalMarkFx.removeMark();
			} catch (Throwable ignored){
			}
		}

		@Override public int icon(){ return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.NONE; }
		@Override public String desc(){ return "轰击：下回合落下激光爆炸。"; }

		private static final String LV = "robotBombardLv";
		private static final String CELLS = "robotBombardCells";
		private static final String DEPTH = "robotBombardDepth";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( LV, lv );
			bundle.put( DEPTH, depth );
			int[] arr = new int[cells.size()];
			for (int i = 0; i < arr.length; i++) arr[i] = cells.get( i );
			bundle.put( CELLS, arr );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
			super.restoreFromBundle( bundle );
			lv = Math.max( 1, bundle.getInt( LV ) );
			depth = bundle.contains( DEPTH ) ? bundle.getInt( DEPTH ) : -1;
			cells.clear();
			for (int c : bundle.getIntArray( CELLS )) cells.add( c );
			if (!cells.isEmpty()){
				try {
					com.shatteredpixel.shatteredpixeldungeon.effects.OrbitalMarkFx.syncCells( cells, cells );
				} catch (Throwable ignored){
				}
			}
		}
	}

	// ================================================================================================
	// ==================== 矿洞蜘蛛（2026-12-01 新怪 · 中级池） ====================
	// ================================================================================================

	/** 每英雄回合结算（MobFormTracker.act 调用）。 */
	public static void onTrackerTickMineSpider( Hero hero ){
		if (hero == null || MobForm.currentKind( hero ) != MobKind.MINE_SPIDER){
			return;
		}
		MobFormTracker.tickSpiderWebs( hero );
		MobFormTracker.tickSpiderBridge( hero );
	}

	/** 是否为「空手或匕首类武器」攻击（供毒牙/毒液注入）。 */
	public static boolean isUnarmedOrDagger( Hero hero ){
		if (hero == null || hero.belongings == null){
			return false;
		}
		com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon w = hero.belongings.attackingWeapon();
		if (w == null){
			return true;
		}
		return w instanceof Item
				&& com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GreatWhiteSharkDagger
						.isDagger( (Item)w );
	}

	/**
	 * 近战命中且实际掉血（Hero.attack 攻击特效段调用）：
	 * 毒液注入概率中毒；攻击已中毒目标额外推进 1 回合中毒结算。
	 */
	public static void onHeroMeleeDamageDealt( Hero hero, Char enemy, int hpLost ){
		if (hero == null || enemy == null || !enemy.isAlive() || hpLost <= 0){
			return;
		}
		if (MobForm.currentKind( hero ) != MobKind.MINE_SPIDER){
			return;
		}
		if (enemy.alignment != Char.Alignment.ENEMY || !isUnarmedOrDagger( hero )){
			return;
		}
		int lv = levelOf( hero, MobTalent.SPIDER_VENOM );
		if (lv <= 0){
			return;
		}
		//攻击已经中毒的敌人：加速其 1 回合的中毒结算（先取旧中毒，避免把本次新挂的中毒也算进去）
		Poison old = enemy.buff( Poison.class );
		if (old != null){
			int tick = (int)(old.left() / 3) + 1;
			enemy.damage( tick, old );
			old.extend( -1f );
			if (old.left() <= 0f && old.target != null){
				old.detach();
			}
			if (enemy.sprite != null){
				enemy.sprite.showStatus( CharSprite.NEGATIVE, Integer.toString( tick ) );
			}
		}
		if (enemy.isAlive() && Random.Float() < ((lv >= 2) ? 0.5f : 0.35f)){
			Buff.affect( enemy, Poison.class ).set( (lv >= 2) ? 8f : 4f );
		}
	}

	/** 强化束缚/蛛网命中：敌人踏入「自己生成的网」或蜘蛛桥时施加虚弱。 */
	public static void onCharEnteredSpiderWeb( Char ch, int cell ){
		if (ch == null || Dungeon.hero == null){
			return;
		}
		Hero hero = Dungeon.hero;
		if (ch == hero || ch.alignment != Char.Alignment.ENEMY){
			return;
		}
		int lv = levelOf( hero, MobTalent.SPIDER_BIND );
		if (lv <= 0){
			return;
		}
		if (!MobFormTracker.isOwnSpiderWeb( hero, cell ) && !MobFormTracker.isSpiderBridgeCell( cell )){
			return;
		}
		Buff.prolong( ch, Weakness.class, (lv >= 2) ? 10f : 6f );
	}

	/** 蜘网支撑：站在网中/蜘蛛桥上时获得防御下限。 */
	public static int spiderWebDefenseMin( Hero hero ){
		if (levelOf( hero, MobTalent.SPIDER_WEB_SUPPORT ) <= 0 || !spiderOnWeb( hero )){
			return 0;
		}
		return 1;
	}

	/** 蜘网支撑：站在网中/蜘蛛桥上时获得防御上限（1~2 / 1~4）。 */
	public static int spiderWebDefenseMax( Hero hero ){
		int lv = levelOf( hero, MobTalent.SPIDER_WEB_SUPPORT );
		if (lv <= 0 || !spiderOnWeb( hero )){
			return 0;
		}
		return (lv >= 2) ? 4 : 2;
	}

	/** 是否处于蜘蛛网/蜘蛛桥中（自己的网或原版 Web 均可）。 */
	private static boolean spiderOnWeb( Hero hero ){
		if (hero == null || Dungeon.level == null || hero.pos < 0){
			return false;
		}
		boolean webHere = com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob
				.volumeAt( hero.pos, com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Web.class ) > 0;
		//任意蜘蛛网（含自己生成的网 / 蜘网铺路桥）都算"在网中"；网被火焰烧毁后不再算
		return webHere;
	}

	/** 蛛网之下 +2：网内血量 <50% 且伤害减免不足 20% 时获得 20% 减伤（Hero.damage 调用）。 */
	public static int spiderUnderWebDamageReduce( Hero hero, int dmg ){
		if (dmg <= 0 || levelOf( hero, MobTalent.SPIDER_UNDER_WEB ) < 2){
			return dmg;
		}
		if (!spiderOnWeb( hero ) || hero.HP * 2 >= hero.HT){
			return dmg;
		}
		if (com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.damageReductionPercent() >= 20){
			return dmg;
		}
		return Math.max( 1, Math.round( dmg * 0.8f ) );
	}

	/** 蛛网之下 +2：网内血量 <50% 且伤害减免已达 20%、但总伤害增幅不足 15% 时 +15% 伤害。 */
	public static float spiderUnderWebDamageAmp( Hero hero ){
		if (hero == null || levelOf( hero, MobTalent.SPIDER_UNDER_WEB ) < 2){
			return 1f;
		}
		if (!spiderOnWeb( hero ) || hero.HP * 2 >= hero.HT){
			return 1f;
		}
		if (com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.damageReductionPercent() < 20){
			return 1f;
		}
		if (com.shatteredpixel.shatteredpixeldungeon.actors.legend.DamageAmpStats
				.damageAmpPercent( hero ) >= 15){
			return 1f;
		}
		return 1.15f;
	}

	// ==================== 缠丝：茧 ====================

	/** 场上茧上限。 */
	private static final int MAX_COCOONS = 3;

	/** 英雄当前所在的茧（不在茧中返回 null）。 */
	public static SpiderCocoon cocoonOf( Hero hero ){
		if (hero == null){
			return null;
		}
		InCocoon buff = hero.buff( InCocoon.class );
		if (buff == null){
			return null;
		}
		return buff.resolveCocoon();
	}

	/** 英雄是否在茧中（供移动封锁）。 */
	public static boolean isInCocoon( Hero hero ){
		return cocoonOf( hero ) != null;
	}

	/** 场上现有茧数量。 */
	private static int countCocoons(){
		if (Dungeon.level == null){
			return 0;
		}
		int n = 0;
		for (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m : Dungeon.level.mobs){
			if (m instanceof SpiderCocoon && m.isAlive()){
				n++;
			}
		}
		return n;
	}

	/** 近战击杀 / 网内死亡生成茧（Mob.die 英雄阵营击杀段调用）。 */
	public static void onKillSpiderCocoon( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob victim,
			Object killCause ){
		Hero hero = Dungeon.hero;
		if (hero == null || victim == null || Dungeon.level == null){
			return;
		}
		if (MobForm.currentKind( hero ) != MobKind.MINE_SPIDER){
			return;
		}
		int cocoonLv = levelOf( hero, MobTalent.SPIDER_COCOON );
		if (cocoonLv <= 0){
			return;
		}
		//格坐标兜底：非法 pos 不得参与地形/网判定（pit/map 直接取下标会越界）
		if (victim.pos < 0 || victim.pos >= Dungeon.level.length()){
			return;
		}
		boolean inWeb = com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob
						.volumeAt( victim.pos, com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Web.class ) > 0
				&& MobFormTracker.isOwnSpiderWeb( hero, victim.pos );
		//深渊/悬崖上不生成茧（无法站稳）
		if (Dungeon.level.pit[victim.pos]
				|| Dungeon.level.map[victim.pos] == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.CHASM){
			return;
		}
		boolean underWeb = levelOf( hero, MobTalent.SPIDER_UNDER_WEB ) >= 1 && inWeb;
		//近战口径：伤害源为英雄本人（空手）或武器，且与目标相邻；毒/火/法杖等不生成
		boolean meleeCause = killCause == hero
				|| killCause instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
		boolean melee = meleeCause && Dungeon.level.distance( hero.pos, victim.pos ) <= 1;
		if (!melee && !underWeb){
			return;
		}
		//同格已有茧 / 达到上限：不生成
		for (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m : Dungeon.level.mobs){
			if (m instanceof SpiderCocoon && m.pos == victim.pos && m.isAlive()){
				return;
			}
		}
		if (countCocoons() >= MAX_COCOONS){
			GLog.w( "缠丝：场上最多存在 " + MAX_COCOONS + " 个茧" );
			return;
		}
		SpiderCocoon cocoon = SpiderCocoon.create( hero, victim.pos, cocoonLv );
		if (cocoon == null){
			return;
		}
		com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.add( cocoon );
		GLog.p( "缠丝：在敌人位置生成了一个茧" );
	}

	/**
	 * 缠丝（2026-12-01 新设定）：在茧中点击移动 → 撑破茧钻出，茧直接消失（不结算破碎伤害）。
	 * 由 Hero.getCloser 在移动前调用；解除后本次移动照常进行。
	 */
	public static void breakCocoonOnMove( Hero hero ){
		SpiderCocoon cocoon = cocoonOf( hero );
		if (cocoon == null){
			return;
		}
		InCocoon buff = hero.buff( InCocoon.class );
		if (buff != null){
			buff.detach();
		}
		if (cocoon.isAlive()){
			cocoon.destroy();
		}
		GLog.i( "你撑破茧钻了出来，茧被破坏消失了" );
	}

	/** 进入茧（长按茧窗口/短按调用）。 */
	public static void enterCocoon( Hero hero, SpiderCocoon cocoon ){		if (hero == null || cocoon == null || !cocoon.isAlive() || !hero.isAlive()){
			return;
		}
		if (isInCocoon( hero )){
			GLog.w( "你已经在茧中" );
			return;
		}
		if (Dungeon.level == null
				|| (hero.pos != cocoon.pos && Dungeon.level.distance( hero.pos, cocoon.pos ) > 1)){
			GLog.w( "需要靠近茧才能进入" );
			return;
		}
		//进入茧格（茧无碰撞体积）
		hero.pos = cocoon.pos;
		if (hero.sprite != null){
			hero.sprite.place( cocoon.pos );
			hero.sprite.visible = false;
		}
		Dungeon.level.occupyCell( hero );
		Dungeon.observe();
		com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.updateFog();
		if (hero.pos != cocoon.pos){
			//进入茧格时被传送门等效果移走：本次不进入
			if (hero.sprite != null){
				hero.sprite.visible = true;
			}
			return;
		}

		InCocoon buff = Buff.affect( hero, InCocoon.class );
		buff.bind( cocoon );
		GLog.p( "你钻进了茧中（茧破碎后才会钻出）" );
		hero.spendAndNext( Actor.TICK );
	}

	/** 茧破碎/被移除：若英雄在里面则弹出（溢出伤害已丢弃）。 */
	public static void onSpiderCocoonDestroyed( SpiderCocoon cocoon ){
		if (cocoon == null || Dungeon.hero == null){
			return;
		}
		InCocoon buff = Dungeon.hero.buff( InCocoon.class );
		if (buff != null && buff.resolveCocoon() == cocoon){
			buff.detach();
			GLog.w( "茧破碎了，你从茧中钻出" );
		}
	}

	/** 换形态/离开楼层：清理全部茧与进入状态。 */
	public static void removeAllCocoons(){
		if (Dungeon.hero != null){
			InCocoon buff = Dungeon.hero.buff( InCocoon.class );
			if (buff != null){
				buff.detach();
			}
		}
		if (Dungeon.level == null){
			return;
		}
		java.util.ArrayList<SpiderCocoon> list = new java.util.ArrayList<>();
		for (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m : Dungeon.level.mobs){
			if (m instanceof SpiderCocoon){
				list.add( (SpiderCocoon)m );
			}
		}
		for (SpiderCocoon c : list){
			c.destroy();
		}
	}

	/** 茧中状态：隐藏英雄贴图、伤害转移到茧；茧破碎后自动弹出。 */
	public static class InCocoon extends FlavourBuff {

		private SpiderCocoon cocoon;
		private int cocoonPos = -1;

		{ type = buffType.POSITIVE; announced = true; }

		public void bind( SpiderCocoon cocoon ){
			this.cocoon = cocoon;
			this.cocoonPos = cocoon == null ? -1 : cocoon.pos;
		}

		public SpiderCocoon resolveCocoon(){
			if (cocoon != null && cocoon.isAlive() && cocoon.pos == cocoonPos){
				return cocoon;
			}
			if (Dungeon.level == null || cocoonPos < 0){
				return null;
			}
			cocoon = null;
			for (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m : Dungeon.level.mobs){
				if (m instanceof SpiderCocoon && m.isAlive() && m.pos == cocoonPos){
					cocoon = (SpiderCocoon)m;
					break;
				}
			}
			return cocoon;
		}

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero)target : null;
			if (hero == null || !hero.isAlive() || resolveCocoon() == null){
				detach();
				return true;
			}
			//被传送/位移离开茧格：自动钻出
			if (hero.pos != cocoonPos){
				detach();
				return true;
			}
			if (hero.sprite != null){
				hero.sprite.visible = false;
			}
			spend( TICK );
			return true;
		}

		@Override
		public void detach(){
			if (target instanceof Hero && target.sprite != null){
				target.sprite.visible = true;
			}
			cocoon = null;
			super.detach();
		}

		@Override public int icon(){ return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.NONE; }
		@Override public String desc(){ return "你藏在茧中：伤害由茧承担，茧破碎后钻出。"; }

		private static final String POS = "cocoonPos";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( POS, cocoonPos );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
			super.restoreFromBundle( bundle );
			cocoonPos = bundle.getInt( POS );
			cocoon = null;
		}
	}

	// ==================== 探囊取物：双传送门 ====================

	/** 取当前传送门追踪器（无返回 null）。 */
	public static RobotPortalTracker portalTracker( Hero hero ){
		return hero == null ? null : hero.buff( RobotPortalTracker.class );
	}

	/** 落点/单位进入传送门时的目标格；无传送返回原格。物品/宝箱传送同样触发 2 回合门冷却。 */
	public static int portalRedirectCell( int cell ){
		Hero hero = Dungeon.hero;
		RobotPortalTracker t = portalTracker( hero );
		if (t == null || !t.ready()){
			return cell;
		}
		int to = cell;
		if (cell == t.a){
			to = t.b;
		} else if (cell == t.b){
			to = t.a;
		} else {
			return cell;
		}
		t.onTeleport();
		return to;
	}

	/** BOSS / 次级BOSS 判定（BOSS 属性、isBossMob 覆写、当前血条 BOSS 三口径合一）。 */
	public static boolean isBossLike( Char ch ){
		if (ch == null){
			return false;
		}
		if (Char.hasProp( ch, Char.Property.BOSS )){
			return true;
		}
		if (ch instanceof Mob){
			Mob m = (Mob) ch;
			return m.isBossMob()
					|| com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar.isBoss( m );
		}
		return false;
	}

	/**
	 * 单位踏入传送门：传送到另一端（非 BOSS，含飞行单位）。
	 * 由 Level.occupyCell 顶部调用；返回 true 表示已传送并完成落点结算。
	 */
	public static boolean tryPortalTeleport( Char ch ){
		Hero hero = Dungeon.hero;
		RobotPortalTracker t = portalTracker( hero );
		if (ch == null || t == null || !t.ready() || Dungeon.level == null){
			return false;
		}
		//BOSS 不传送（物品堆由 Level.drop 单独处理）
		if (isBossLike( ch )){
			return false;
		}
		int to;
		if (ch.pos == t.a){
			to = t.b;
		} else if (ch.pos == t.b){
			to = t.a;
		} else {
			return false;
		}
		if (to < 0 || to >= Dungeon.level.length() || Dungeon.level.solid[to]){
			return false;
		}
		Char blocker = Actor.findBlockingChar( to );
		if (blocker != null && blocker != ch && !Char.hasProp( blocker, Char.Property.NO_COLLISION )){
			return false;
		}
		//先进入 2 回合冷却，防止递归 occupyCell 时来回弹
		t.onTeleport();
		if (ch == hero){
			hero.interrupt();
		}
		ch.pos = to;
		if (ch.sprite != null){
			ch.sprite.place( to );
			ch.sprite.visible = Dungeon.level.heroFOV[to];
		}
		//落点结算（陷阱/网/深渊等）；传送门处于冷却，不会再次触发
		Dungeon.level.occupyCell( ch );
		if (ch == hero){
			Dungeon.observe();
			com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.updateFog();
		}
		GLog.i( "传送门：将 " + ch.name() + " 传送到了另一端" );
		return true;
	}

	/** 探囊取物追踪器：A/B 两个门、持续回合、传送后的 2 回合冷却。 */
	public static class RobotPortalTracker extends FlavourBuff {

		public int a = -1;
		public int b = -1;
		public int lockTurns = 0;
		public int depth = -1;

		{ type = buffType.NEUTRAL; }

		public void setup( int a, int b ){
			this.a = a;
			this.b = b;
			this.lockTurns = 0;
			this.depth = Dungeon.depth;
			try {
				com.shatteredpixel.shatteredpixeldungeon.effects.MobPortalFx.sync( this );
			} catch (Throwable ignored){
			}
		}

		public boolean active(){
			return a >= 0 && b >= 0 && a != b && depth == Dungeon.depth;
		}

		public boolean ready(){
			return active() && lockTurns <= 0;
		}

		public void onTeleport(){
			lockTurns = 2;
			try {
				com.shatteredpixel.shatteredpixeldungeon.effects.MobPortalFx.sync( this );
			} catch (Throwable ignored){
			}
		}

		@Override
		public boolean act(){
			if (!active()){
				detach();
				return true;
			}
			if (lockTurns > 0){
				lockTurns--;
			}
			try {
				com.shatteredpixel.shatteredpixeldungeon.effects.MobPortalFx.sync( this );
			} catch (Throwable ignored){
			}
			spend( TICK );
			if (cooldown() <= 0f){
				detach();
			}
			return true;
		}

		@Override
		public void detach(){
			try {
				com.shatteredpixel.shatteredpixeldungeon.effects.MobPortalFx.removePortals();
			} catch (Throwable ignored){
			}
			super.detach();
		}

		@Override public int icon(){ return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.NONE; }
		@Override public String desc(){ return "探囊取物：A/B 两个传送门，双向传送。"; }

		private static final String A = "portalA";
		private static final String B = "portalB";
		private static final String LOCK = "portalLock";
		private static final String DEPTH = "portalDepth";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( A, a );
			bundle.put( B, b );
			bundle.put( LOCK, lockTurns );
			bundle.put( DEPTH, depth );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
			super.restoreFromBundle( bundle );
			a = bundle.getInt( A );
			b = bundle.getInt( B );
			lockTurns = bundle.getInt( LOCK );
			depth = bundle.getInt( DEPTH );
			try {
				com.shatteredpixel.shatteredpixeldungeon.effects.MobPortalFx.sync( this );
			} catch (Throwable ignored){
			}
		}
	}
}