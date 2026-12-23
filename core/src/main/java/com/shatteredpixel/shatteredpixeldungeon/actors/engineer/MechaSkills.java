/*
 * 虾哥地牢 —— 机甲驾驶员·融合机甲技能集（2026-11-27）。
 *
 * 全部技能被视作天赋主动技：冷却用 FlavourBuff，秘术冲拳/冰霜法典按剩余百分比/回合数削减。
 *
 * 技能一览（冷却按用户确认口径）：
 *  - 相位斩（基础，无条件）：下次近战攻击对面前 1×3 斩击，6+0.2×玩家攻击下限 ~ 25+0.36×玩家攻击上限
 *    物理伤害（视作普攻：计算命中/可暴击）；每命中一个单位 +10 护盾（3 回合）。冷却 15。
 *  - 集束火箭（融合集束火箭-蹦蹦）：下回合向视野内所有敌人发射共 20 枚导弹（分摊），每枚 4~5 物理
 *    （计算闪避）；无可打目标则扫描 6 格显型标记（MechaScanMark），下回合发射。冷却 150。
 *  - 毁灭弹幕（融合蕴魔机器人）：四周逐渐生成魔法光球（每层 6 个，可叠加），下回合起每回合
 *    轮流索敌视野内敌人，每球 2~6 魔法伤害（受法术增幅与珠光护手）；光球一次性，
 *    发射后消失不再生，再次施法叠层生成新一批；光球存在期间每回合最大伤害 +1。
 *    机甲消失时光球消失。冷却 40。
 *  - 假·地球上投（融合巨手机器人）：标记 3 格内可通行格，自身冲刺；路径碰撞单位停下上投：
 *    非 BOSS 直接甩出地图处决；BOSS/不可控制施加虚弱 6 回合。冷却 60（默认，待用户确认）。
 *
 * 被动：
 *  - 开拓者（融合巨手）：受物理伤 → 防御 +2~4；受魔法伤 → 魔抗 +1~4；持续到下次受到不同类型伤害切换。
 *  - 基础矿洞机器人（融合基础矿洞）：免疫中毒与中毒伤害；每 6 次攻击重置相位斩冷却
 *    （攻击特效多段按次数累加，如连击特效一次攻击算两次）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicResistBoost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MechaClaw;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

public class MechaSkills {

	// ==================== 冷却常量 ====================
	public static final int CD_PHASE_SLASH    = 15;
	public static final int CD_CLUSTER_ROCKET = 150;
	public static final int CD_DOOM_BARRAGE   = 40;
	/** 默认 60 回合，待用户确认可调。 */
	public static final int CD_EARTH_THROW    = 60;

	/** 相位斩护盾：每命中一个单位 +10，持续 3 回合。 */
	public static final int PHASE_SHIELD_PER_HIT = 10;
	public static final float PHASE_SHIELD_TURNS = 3f;
	/** 扫描标记持续时间（默认 10 回合，待用户确认可调）。 */
	public static final float SCAN_MARK_TURNS = 10f;
	/** 毁灭弹幕光球索敌范围（3 格 + 英雄可见；是否改为蕴魔同款 6 格待用户确认）。 */
	public static final int ORB_RANGE = 3;

	// ==================== 技能授予 / 清理 ====================

	/** 变身时按融合类型授予技能冷却可用性（冷却 Buff 只在可用时挂）。 */
	public static void grantSkills(Hero hero, MechaTransform.FusionState state){
		if (hero == null) return;
		//全能模块 +4：无视合成获得全部技能（虚拟融合；真实融合优先）
		boolean omniAll = omniAllSkills(hero);
		//被动先行（伤害/索敌立即生效）
		if (state.hasType(MechPet.TYPE_GIANT) || omniAll){
			Buff.affect(hero, MechaPioneerBuff.class);
		}
		if (state.hasType(MechPet.TYPE_BASIC) || omniAll){
			Buff.affect(hero, MinePassiveTracker.class);
		}
		//集束火箭：弹幕 pending 在读档/上一形态遗留时清理（防御性）
		Buff.detach(hero, RocketPending.class);
	}

	/** 变身结束清理全部机甲技能状态（MechaTransform.onMorphEnd 调用）。 */
	public static void clearAll(Hero hero){
		Buff.detach(hero, PhaseSlashCharged.class);
		Buff.detach(hero, PhaseSlashShield.class);
		Buff.detach(hero, RocketPending.class);
		Buff.detach(hero, MechMagicOrbBuff.class);
		Buff.detach(hero, MechaPioneerBuff.class);
		Buff.detach(hero, MinePassiveTracker.class);
		//轨道炮标记追踪随变身结束一并清理（机甲专属状态）
		Buff.detach(hero, OrbitalStrikeTracker.class);
		//光球环绕视觉一并清除（2026-11-27）
		com.shatteredpixel.shatteredpixeldungeon.effects.MechOrbRing.removeRing();
		//扫描标记挂在敌人身上，随变身结束一并清理（机甲专属视觉）
		if (Dungeon.level != null){
			for (Mob m : Dungeon.level.mobs){
				Buff.detach(m, MechaScanMark.class);
			}
		}
		//伤害来源标记复位（防跨形态残留）
		phaseSlashDamageActive = false;
	}

	// ==================== 相位斩 ====================

	/**
	 * 相位斩伤害替换标记：executePhaseSlash 对每个目标置位，
	 * MechaClaw.damageRoll 读到后掷相位斩区间（走完整普攻管线：命中/暴击/DR）。
	 */
	public static boolean phaseSlashDamageActive = false;

	/** 点击相位斩：挂"下次攻击增强"标记 + 进入冷却。 */
	public static void castPhaseSlash(Hero hero){
		if (hero == null || !MechaTransform.isMechaForm(hero)) return;
		if (hero.buff(PhaseSlashCooldown.class) != null){
			GLog.w("相位斩冷却中");
			return;
		}
		Buff.affect(hero, PhaseSlashCharged.class);
		//全能模块冷却系数（+1 -15% / +2 -30%）
		Buff.prolong(hero, PhaseSlashCooldown.class, Math.max(1, Math.round(CD_PHASE_SLASH * cdMultiplier(hero))));
		GLog.p("相位斩就绪：你的下次近战攻击将斩击面前 1×3 格");
		hero.spendAndNext(Actor.TICK);
	}

	/**
	 * Hero.attack 开头拦截：相位斩取代本次普攻。
	 * 主目标 + 两侧共 1×3 格，每格独立 hit() 判定（计算命中，可暴击，走普攻管线），
	 * 伤害由 MechaClaw.damageRoll 按相位斩区间掷出。
	 */
	public static boolean executePhaseSlash(Hero hero, Char enemy){
		PhaseSlashCharged charged = hero.buff(PhaseSlashCharged.class);
		if (charged != null) charged.detach();

		Sample.INSTANCE.play(Assets.Sounds.HIT_SLASH, 1f, 1.2f);

		//斩击动画兜底（2026-11-27 用户反馈"横斩没有动画"）：正常路径下 17 帧前摇已在
		//sprite.attack 时播放（phaseSlashAnimPlayed=true）；若异常路径导致前摇未播，
		//在结算点用独立演出对象补播，保证下次近战攻击必有斩击动画
		if (hero.sprite instanceof com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite){
			com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite hs =
					(com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) hero.sprite;
			if (!hs.phaseSlashAnimPlayed){
				hs.playPhaseSlashCosmetic();
			}
			hs.phaseSlashAnimPlayed = false;
		}

		//1×3 目标：主目标格 + 两侧垂直格（与骑士横斩同公式，斜向攻击同样成立）
		ArrayList<Char> targets = new ArrayList<>();
		if (enemy != null && enemy.isAlive()) targets.add(enemy);
		int w = Dungeon.level.width();
		int dx = Integer.signum((enemy.pos % w) - (hero.pos % w));
		int dy = Integer.signum((enemy.pos / w) - (hero.pos / w));
		int[] sides = { enemy.pos + dx * w - dy, enemy.pos - dx * w + dy };
		for (int cell : sides){
			if (cell < 0 || cell >= Dungeon.level.length()) continue;
			Char side = Actor.findChar(cell);
			if (side == null || side == hero || !side.isAlive()) continue;
			if (side.alignment == hero.alignment || side.alignment == Char.Alignment.NEUTRAL) continue;
			targets.add(side);
		}

		int hits = 0;
		for (Char target : targets){
			if (!target.isAlive()) continue;
			phaseSlashDamageActive = true;
			try {
				//斩击特效（2026-11-27 用户反馈"还是没有特效"）：机甲专属紫白双色
				//能量刀光（MechaPhaseSlashFx，代码绘制），每个目标格播放，无论是否命中
				com.shatteredpixel.shatteredpixeldungeon.effects.MechaPhaseSlashFx.show( target );
				//视作普攻：命中判定 + 暴击 + DR 全管线（伤害在 MechaClaw.damageRoll 内替换）
				//attack 返回 true = 命中（后续收尾回合照常）
				if (hero.attack(target, 1f, 0f, 1f)){
					hits++;
				}
			} finally {
				phaseSlashDamageActive = false;
			}
		}

		if (hits > 0){
			gainPhaseShield(hero, hits);
		}
		return false;
	}

	/** 相位斩护盾：每命中一个单位 +10，限时 3 回合（同名刷新取较大值）。 */
	private static void gainPhaseShield(Hero hero, int hitCount){
		PhaseSlashShield shield = hero.buff(PhaseSlashShield.class);
		int add = PHASE_SHIELD_PER_HIT * hitCount;
		if (shield == null){
			shield = Buff.affect(hero, PhaseSlashShield.class);
			shield.setShieldFor(add, PHASE_SHIELD_TURNS);
		} else {
			shield.incShield(add);
			shield.extendTo(PHASE_SHIELD_TURNS);
		}
		hero.sprite.showStatus(CharSprite.POSITIVE, "+" + add);
	}

	/** 相位斩伤害区间：[6+0.2×玩家攻击下限, 25+0.36×玩家攻击上限]（描述与结算同源）。 */
	public static int phaseSlashMin(Hero hero){
		int[] atk = playerAttackRange(hero);
		return 6 + Math.round(atk[0] * 0.2f);
	}

	public static int phaseSlashMax(Hero hero){
		int[] atk = playerAttackRange(hero);
		return 25 + Math.round(atk[1] * 0.36f);
	}

	/**
	 * 玩家本体攻击力区间 [min, max]：取变身备份武器面板（空手按默认 1~12）。
	 * 「玩家攻击力」= 玩家本体武器，不是机甲攻击力（用户 2026-11-27 确认）。
	 */
	public static int[] playerAttackRange(Hero hero){
		KindOfWeapon wep = MorphForm.backupWeaponOf(hero);
		if (wep instanceof Weapon){
			Weapon weapon = (Weapon) wep;
			return new int[]{ Math.max(1, weapon.min()), Math.max(1, weapon.max()) };
		}
		return new int[]{ 1, 12 }; //默认空手口径
	}

	// ==================== 洪荒巨剑（2026-11-27 机甲装甲主动技体系） ====================

	/**
	 * 穿透型伤害标记：洪荒巨剑 / 自爆等「无视盾牌和护盾」结算期间置位，
	 * ShieldBuff.processDamage 读到后跳过护盾吸收（绕过护盾+格挡直接扣血）。
	 * try/finally 保证复位。
	 */
	public static boolean pierceShieldDamageActive = false;

	/** 洪荒巨剑伤害来源标记（物理伤害，无视盾牌和护盾）。 */
	public static class PrimitiveSwordSource {}

	/** 洪荒巨剑最小伤害：+10 + [开天辟地档位最小加成% × 玩家本体攻击下限]（实时更新）。 */
	public static int swordMin(Hero hero){
		int[] atk = playerAttackRange(hero);
		return 10 + Math.round(atk[0] * swordPctMin(hero));
	}

	/** 洪荒巨剑最大伤害：+20 + [开天辟地档位最大加成% × 玩家本体攻击上限]（实时更新）。 */
	public static int swordMax(Hero hero){
		int[] atk = playerAttackRange(hero);
		return 20 + Math.round(atk[1] * swordPctMax(hero));
	}

	/** 开天辟地最小加成：基础 25%；+1 35% / +2 45% / +3 50% / +4 50%。 */
	public static float swordPctMin(Hero hero){
		if (hero == null) return 0.25f;
		switch (hero.pointsInTalent(Talent.EN_SWORD_HEAVEN)){
			case 1: return 0.35f;
			case 2: return 0.45f;
			case 3: case 4: return 0.50f;
			default: return 0.25f;
		}
	}

	/** 开天辟地最大加成：基础 50%；+1 70% / +2 80% / +3 90% / +4 110%。 */
	public static float swordPctMax(Hero hero){
		if (hero == null) return 0.50f;
		switch (hero.pointsInTalent(Talent.EN_SWORD_HEAVEN)){
			case 1: return 0.70f;
			case 2: return 0.80f;
			case 3: return 0.90f;
			case 4: return 1.10f;
			default: return 0.50f;
		}
	}

	/**
	 * 洪荒巨剑结算（PrimitiveGiantSword.activate 调用）：
	 * 直线中心线全额，两侧各扩 2 格（总宽 5 格）50%；无视盾牌和护盾直接扣血；
	 * 未劈中任何单位且点出充能加速时返还充能。
	 *
	 * @param usedCharge 实际扣除的充能（返还基数）
	 */
	public static void executePrimitiveSword(Hero hero, int targetCell, Armor armor, float usedCharge){
		if (hero == null || Dungeon.level == null) return;

		//直线中心线（机甲 → 标记点）
		Ballistica path = new Ballistica(hero.pos, targetCell, Ballistica.STOP_TARGET);
		ArrayList<Integer> centerCells = new ArrayList<>();
		for (int c : path.path){
			if (c == hero.pos) continue;
			if (c < 0 || c >= Dungeon.level.length()) continue;
			centerCells.add(c);
		}
		if (centerCells.isEmpty()) return;

		int w = Dungeon.level.width();
		int first = centerCells.get(0);
		int dx = Integer.signum((first % w) - (hero.pos % w));
		int dy = Integer.signum((first / w) - (hero.pos / w));
		if (dx == 0 && dy == 0) dx = 1; //兜底：标记在自己脚下时按向右

		//两侧各扩 2 格（总宽 5 格；与相位斩侧格同款偏移公式）
		ArrayList<Integer> sideCells = new ArrayList<>();
		for (int c : centerCells){
			for (int k = 1; k <= 2; k++){
				int s1 = c + k * dx * w - k * dy;
				int s2 = c - k * dx * w + k * dy;
				if (s1 >= 0 && s1 < Dungeon.level.length()) sideCells.add(s1);
				if (s2 >= 0 && s2 < Dungeon.level.length()) sideCells.add(s2);
			}
		}

		//演出（候选特效：审核对象）
		com.shatteredpixel.shatteredpixeldungeon.effects.PrimitiveSwordFx.show(hero, targetCell, centerCells, sideCells);

		//收集目标（仅敌方）
		ArrayList<Char> fullTargets = new ArrayList<>();
		ArrayList<Char> halfTargets = new ArrayList<>();
		ArrayList<Integer> centerSet = new ArrayList<>(centerCells);
		collectEnemies(hero, centerCells, fullTargets);
		collectEnemies(hero, sideCells, halfTargets);
		//同格去重：中心格与侧格重复时以全额为准
		for (Char t : new ArrayList<>(halfTargets)){
			if (fullTargets.contains(t)) halfTargets.remove(t);
		}

		int min = swordMin(hero);
		int max = Math.max(min, swordMax(hero));
		int hits = 0;

		pierceShieldDamageActive = true;
		try {
			for (Char t : fullTargets){
				if (!t.isAlive()) continue;
				int dmg = Random.NormalIntRange(min, max);
				dealSwordDamage(hero, t, dmg, true);
				hits++;
			}
			for (Char t : halfTargets){
				if (!t.isAlive()) continue;
				int dmg = Math.max(1, Math.round(Random.NormalIntRange(min, max) * 0.5f));
				dealSwordDamage(hero, t, dmg, false);
				hits++;
			}
		} finally {
			pierceShieldDamageActive = false;
		}

		if (hits == 0 && armor != null && hero.hasTalent(Talent.EN_CHARGE_REFUND)){
			float pct = 0f;
			switch (hero.pointsInTalent(Talent.EN_CHARGE_REFUND)){
				case 1: pct = 0.10f; break;
				case 2: pct = 0.20f; break;
				case 3: pct = 0.25f; break;
				case 4: pct = 0.35f; break;
			}
			if (pct > 0f){
				armor.charge = Math.min(100f, armor.charge + usedCharge * pct);
				Item.updateQuickslot();
				GLog.p("充能加速：洪荒巨剑没有劈中任何单位，返还了部分充能");
			}
		}

		hero.spendAndNext(Actor.TICK);
	}

	/** 洪荒巨剑单目标结算：无视盾牌和护盾直接扣血（闪避/格挡/DR 天然不参与）。 */
	private static void dealSwordDamage(Hero hero, Char t, int dmg, boolean full){
		t.damage(dmg, new PrimitiveSwordSource());
		if (t.sprite != null){
			t.sprite.flash();
			t.sprite.showStatus(full ? CharSprite.NEUTRAL : CharSprite.DEFAULT,
					Integer.toString(dmg));
		}
	}

	/** 收集格子列表上的敌方单位（去重由调用方保证）。 */
	private static void collectEnemies(Hero hero, ArrayList<Integer> cells, ArrayList<Char> out){
		for (int c : cells){
			Char ch = Actor.findChar(c);
			if (ch == null || ch == hero || !ch.isAlive()) continue;
			if (ch.alignment == hero.alignment || ch.alignment == Char.Alignment.NEUTRAL) continue;
			if (out.contains(ch)) continue;
			out.add(ch);
		}
	}

	// ==================== 备用机甲（2026-11-27 机甲装甲主动技体系） ====================

	/**
	 * 备用机甲结算（BackupMecha.activate 调用，未变身且机甲重组冷却中才可用）：
	 * 清除变身冷却 + 挂一次性惩罚标记（下次变身持续时间 -25，在加成后结算）。
	 */
	public static void castBackupMecha(Hero hero){
		if (hero == null) return;
		Buff.detach(hero, MechaTransform.TransformCooldown.class);
		Buff.affect(hero, MechaTransform.BackupMechaPenalty.class);
		GLog.p("备用机甲整备完毕：机甲重组冷却已重置，下次变身持续时间 -25 回合");
		Sample.INSTANCE.play(Assets.Sounds.MECH_ACTIVATE);
	}

	// ==================== 自爆（2026-11-27 机甲装甲主动技体系） ====================

	/**
	 * 自爆结算（TalentQuickButton SELF_DESTRUCT 调用；机甲形态 + 自爆天赋≥1；
	 * 无消耗无冷却）：
	 *  1. 快照机甲剩余持续回合；
	 *  2. 正常结束变身（机器人弹出，全能模块+3 护盾在 onMorphEnd 触发）；
	 *  3. 原地生成残骸实体（2 回合倒计时，可被攻击不致死）。
	 */
	public static void castSelfDestruct(Hero hero){
		if (hero == null || !MorphForm.isMecha(hero)) return; //仅机甲形态（与按钮 available 同口径）
		int lvl = hero.pointsInTalent(Talent.EN_SELF_DESTRUCT);
		if (lvl <= 0) return;
		if (selfDestructAllyActive()){
			GLog.w("已有机甲残骸在自爆倒计时");
			return;
		}

		int remaining = MorphForm.timeLeftOf(hero);
		MorphForm.endMorph(hero);
		MechaSelfDestructAlly.spawn(hero, remaining, lvl);
		hero.spendAndNext(Actor.TICK);
	}

	/** 场上是否已有自爆残骸实体（残骸为独立实体，按地牢实体遍历）。 */
	public static boolean selfDestructAllyActive(){
		if (Dungeon.level == null) return false;
		for (Mob m : Dungeon.level.mobs){
			if (m instanceof MechaSelfDestructAlly && m.isAlive()){
				return true;
			}
		}
		return false;
	}

	// ==================== 轨道炮（2026-11-27 机甲装甲主动技体系） ====================

	/** 轨道炮基础冷却：120 回合（受全能模块与秘术冲拳/冰霜法典削减）。 */
	public static final int CD_ORBITAL = 120;

	/**
	 * 轨道炮结算（TalentQuickButton ORBITAL_CANNON 调用；机甲形态 + 轨道炮天赋≥1）：
	 * 标记区域 → 下回合起每回合激光爆破 1 次。
	 */
	public static void castOrbitalCannon(Hero hero){
		if (hero == null || !MechaTransform.isMechaForm(hero)) return;
		if (hero.pointsInTalent(Talent.EN_ORBITAL_CANNON) <= 0) return;
		if (hero.buff(OrbitalCannonCooldown.class) != null){
			GLog.w("轨道炮冷却中");
			return;
		}

		GameScene.selectCell(new CellSelector.Listener() {
			@Override
			public void onSelect(Integer cell){
				if (cell == null || cell == -1) return;
				if (!Dungeon.level.heroFOV[cell]){
					GLog.w("轨道炮只能标记视野内区域");
					return;
				}
				Hero h = (Hero) Dungeon.hero;
				int lvl = h.pointsInTalent(Talent.EN_ORBITAL_CANNON);

				OrbitalStrikeTracker tracker = Buff.affect(h, OrbitalStrikeTracker.class);
				tracker.setup(lvl, cell);

				Buff.prolong(h, OrbitalCannonCooldown.class,
						Math.max(1, Math.round(CD_ORBITAL * cdMultiplier(h))));
				GLog.p("轨道炮标记完成：下回合开始激光爆破");
				Item.updateQuickslot();
				h.spendAndNext(Actor.TICK);
			}

			@Override
			public String prompt(){
				return "选择轨道炮的标记区域";
			}
		});
	}

	/**
	 * 轨道炮标记追踪（随档）：下回合起每回合爆破 1 次，次数用尽自动消失。
	 * +1/+2：3×3 区域；+3/+4：半径 2（5×5），中心 3×3 全额，其余 -50%。
	 */
	public static class OrbitalStrikeTracker extends FlavourBuff {

		public int lvl = 1;
		public ArrayList<Integer> regionCells = new ArrayList<>();
		public ArrayList<Integer> fullCells = new ArrayList<>();
		public int strikesLeft = 1;
		public int strikesDone = 0;

		{ type = buffType.NEUTRAL; }

		public void setup(int level, int centerCell){
			lvl = Math.max(1, Math.min(4, level));
			regionCells.clear();
			fullCells.clear();

			int w = Dungeon.level.width();
			int cx = centerCell % w;
			int cy = centerCell / w;

			//区域：+1/+2 = 3×3；+3/+4 = 半径 2（5×5）
			int r = (lvl >= 3) ? 2 : 1;
			for (int dy = -r; dy <= r; dy++){
				for (int dx = -r; dx <= r; dx++){
					int x = cx + dx, y = cy + dy;
					if (x < 0 || y < 0 || x >= w || y >= Dungeon.level.height()) continue;
					int c = x + y * w;
					if (!Dungeon.level.insideMap(c)) continue;
					if (Dungeon.level.solid[c]) continue; //实心格不打
					regionCells.add(c);
					//中心 3×3 全额（+3/+4 口径）；+1/+2 区域本身即全额
					if (lvl <= 2 || (Math.abs(dx) <= 1 && Math.abs(dy) <= 1)){
						fullCells.add(c);
					}
				}
			}

			//爆破次数：1 / 2 / 3 / 3
			strikesLeft = (lvl == 1) ? 1 : (lvl == 2) ? 2 : 3;
			strikesDone = 0;

			//标记显示（候选特效：审核对象）
			com.shatteredpixel.shatteredpixeldungeon.effects.OrbitalMarkFx.sync(this);
		}

		@Override
		public boolean act(){
			Hero hero = (Hero) target;
			if (hero == null || !hero.isAlive() || regionCells.isEmpty()){
				detach();
				return true;
			}

			orbitalStrike(hero);
			strikesDone++;
			strikesLeft--;

			if (strikesLeft <= 0){
				detach();
				return true;
			}
			spend(TICK);
			return true;
		}

		/** 单次激光爆破：区域逐格结算魔法伤害（法术增幅 + 珠光护手管线）。 */
		private void orbitalStrike(Hero hero){
			//演出（候选特效：审核对象）
			com.shatteredpixel.shatteredpixeldungeon.effects.OrbitalLaserFx.show(this);

			int min = (lvl == 1) ? 4 : 4;
			int max = (lvl == 1) ? 10 : 12;

			for (Char ch : Actor.chars()){
				if (ch == null || !ch.isAlive()) continue;
				if (ch.alignment != Char.Alignment.ENEMY) continue;
				if (!regionCells.contains(ch.pos)) continue;

				boolean full = fullCells.contains(ch.pos);
				float dmg = Random.NormalIntRange(min, Math.max(min, max));
				if (!full){
					dmg *= 0.5f; //+3/+4 外圈 -50%
				}
				//+4：每次后续爆破 +10% 伤害（累计）
				if (lvl >= 4 && strikesDone > 0){
					dmg *= 1f + 0.1f * strikesDone;
				}
				dmg = MechMagicOrbBuff.applyMagicPipeline(Math.max(1, Math.round(dmg)));
				ch.damage(Math.max(1, Math.round(dmg)), new MechaMagicSource());
				if (ch.sprite != null) ch.sprite.flash(); //视野外没有精灵，直接闪会 NPE
			}
			Sample.INSTANCE.play(Assets.Sounds.ZAP);
		}

		private static final String LVL = "lvl";
		private static final String REGION = "region";
		private static final String FULL = "full";
		private static final String LEFT = "left";
		private static final String DONE = "done";

		@Override
		public void storeInBundle(Bundle bundle){
			super.storeInBundle(bundle);
			bundle.put(LVL, lvl);
			int[] region = new int[regionCells.size()];
			for (int i = 0; i < region.length; i++) region[i] = regionCells.get(i);
			bundle.put(REGION, region);
			int[] full = new int[fullCells.size()];
			for (int i = 0; i < full.length; i++) full[i] = fullCells.get(i);
			bundle.put(FULL, full);
			bundle.put(LEFT, strikesLeft);
			bundle.put(DONE, strikesDone);
		}

		@Override
		public void restoreFromBundle(Bundle bundle){
			super.restoreFromBundle(bundle);
			lvl = Math.max(1, bundle.getInt(LVL));
			for (int c : bundle.getIntArray(REGION)) regionCells.add(c);
			for (int c : bundle.getIntArray(FULL)) fullCells.add(c);
			strikesLeft = bundle.getInt(LEFT);
			strikesDone = bundle.getInt(DONE);
			//读档续标记显示
			if (strikesLeft > 0 && !regionCells.isEmpty()){
				com.shatteredpixel.shatteredpixeldungeon.effects.OrbitalMarkFx.sync(this);
			}
		}

		@Override
		public int icon(){ return BuffIndicator.NONE; }
	}

	/** 轨道炮冷却（机甲技能：秘术冲拳/冰霜法典均可削减）。 */
	public static class OrbitalCannonCooldown extends FlavourBuff {
		{ type = buffType.NEGATIVE; }

		@Override
		public int icon(){ return BuffIndicator.TIME; }
	}

	// ==================== 全能模块（2026-11-27 机甲装甲主动技体系） ====================

	/**
	 * 全能模块冷却系数（+1 -15% / +2 -30%；+3/+4 累计保留 -30%）。
	 * 应用于 5 个机甲技能冷却：相位斩/集束火箭/毁灭弹幕/假·地球上投/轨道炮；
	 * 不含变身冷却 450（用户确认口径）。
	 */
	public static float cdMultiplier(Hero hero){
		if (hero == null) return 1f;
		switch (hero.pointsInTalent(Talent.EN_OMNI_MODULE)){
			case 1: return 0.85f;
			case 2: case 3: case 4: return 0.70f;
			default: return 1f;
		}
	}

	/** 全能模块 +4：无视合成获得全部技能（虚拟融合判定；真实融合优先）。 */
	public static boolean omniAllSkills(Hero hero){
		return hero != null && hero.pointsInTalent(Talent.EN_OMNI_MODULE) >= 4;
	}

	/**
	 * 全能模块 +3 弹出护盾：100 点，1 回合后每回合衰减 5 点（归零消失）。
	 * （MechaTransform.onMorphEnd 触发。）
	 */
	public static class OmniPopShield extends ShieldBuff {
		private float decayDelay = 1f; //1 回合后开始衰减

		{ type = buffType.POSITIVE; }

		@Override
		public boolean act(){
			if (decayDelay > 0){
				decayDelay -= TICK;
			} else if (shielding() > 0){
				decShield(5);
			}
			if (shielding() <= 0){
				detach();
				return true;
			}
			spend(TICK);
			return true;
		}
	}

	// ==================== 集束火箭 ====================

	/** 点击集束火箭：挂 pending（下回合结算），进冷却。 */
	public static void castClusterRocket(Hero hero){
		if (hero == null || !MechaTransform.isMechaForm(hero)) return;
		if (!MechaTransform.hasFusion(hero, MechPet.TYPE_ROCKET)){
			GLog.w("需要融合「集束火箭-蹦蹦」才能使用集束火箭");
			return;
		}
		if (hero.buff(ClusterRocketCooldown.class) != null){
			GLog.w("集束火箭冷却中");
			return;
		}
		if (hero.buff(RocketPending.class) != null){
			GLog.w("导弹已在锁定中");
			return;
		}
		Buff.affect(hero, RocketPending.class);
		//全能模块冷却系数（+1 -15% / +2 -30%）
		Buff.prolong(hero, ClusterRocketCooldown.class, Math.max(1, Math.round(CD_CLUSTER_ROCKET * cdMultiplier(hero))));
		//施法动画：机甲弹幕施法 8 帧单播（zap 通道，不设 busy，回合由 spendAndNext 收尾）
		if (hero.sprite != null){
			hero.sprite.zap(hero.pos);
		}
		GLog.p("集束火箭锁定中：下回合发射");
		hero.spendAndNext(Actor.TICK);
	}

	// ==================== 毁灭弹幕 ====================

	/** 点击毁灭弹幕：光球层数 +1（每层 6 球，可叠加），进冷却。 */
	public static void castDoomBarrage(Hero hero){
		if (hero == null || !MechaTransform.isMechaForm(hero)) return;
		if (!MechaTransform.hasFusion(hero, MechPet.TYPE_MAGIC)){
			GLog.w("需要融合「蕴魔机器人」才能使用毁灭弹幕");
			return;
		}
		if (hero.buff(DoomBarrageCooldown.class) != null){
			GLog.w("毁灭弹幕冷却中");
			return;
		}
		MechMagicOrbBuff orbs = hero.buff(MechMagicOrbBuff.class);
		if (orbs == null){
			orbs = Buff.affect(hero, MechMagicOrbBuff.class);
		}
		orbs.addLayer();
		//全能模块冷却系数（+1 -15% / +2 -30%）
		Buff.prolong(hero, DoomBarrageCooldown.class, Math.max(1, Math.round(CD_DOOM_BARRAGE * cdMultiplier(hero))));
		hero.sprite.operate(hero.pos);
		GLog.p("毁灭弹幕：魔法光球生成中");
		hero.spendAndNext(Actor.TICK);
	}

	// ==================== 假·地球上投 ====================

	/** 点击假·地球上投：选 3 格内可通行格后冲刺。 */
	public static void castEarthThrow(final Hero hero){
		if (hero == null || !MechaTransform.isMechaForm(hero)) return;
		if (!MechaTransform.hasFusion(hero, MechPet.TYPE_GIANT)){
			GLog.w("需要融合「巨手机器人」才能使用假·地球上投");
			return;
		}
		if (hero.buff(EarthThrowCooldown.class) != null){
			GLog.w("假·地球上投冷却中");
			return;
		}
		GameScene.selectCell(new CellSelector.Listener(){
			@Override
			public void onSelect(Integer cell){
				if (cell == null || hero.buff(EarthThrowCooldown.class) != null) return;
				if (!validThrowCell(hero, cell)){
					GLog.w("该位置无法作为落点");
					return;
				}
				//全能模块冷却系数（+1 -15% / +2 -30%）
				Buff.prolong(hero, EarthThrowCooldown.class, Math.max(1, Math.round(CD_EARTH_THROW * cdMultiplier(hero))));
				executeEarthThrow(hero, cell);
			}

			@Override
			public String prompt(){
				return "选择假·地球上投的落点（3 格内可通行格）";
			}
		});
	}

	private static boolean validThrowCell(Hero hero, int cell){
		if (Dungeon.level == null) return false;
		if (cell < 0 || cell >= Dungeon.level.length()) return false;
		if (Dungeon.level.distance(hero.pos, cell) > 3) return false;
		if (!Dungeon.level.passable[cell] || Dungeon.level.solid[cell]) return false;
		return Dungeon.level.heroFOV[cell];
	}

	/** 冲刺结算：沿直线找碰撞点 → 移动 → 上投/落定。 */
	private static void executeEarthThrow(final Hero hero, int targetCell){
		//直线路径（STOP_TARGET：到目标格为止）
		Ballistica path = new Ballistica(hero.pos, targetCell, Ballistica.STOP_TARGET);
		int stopCell = hero.pos;
		Char hitChar = null;
		for (int c : path.path){
			if (c == hero.pos) continue;
			Char ch = Actor.findChar(c);
			if (ch != null && ch != hero && ch.isAlive()
					&& ch.alignment != hero.alignment
					&& ch.alignment != Char.Alignment.NEUTRAL){
				//路径上第一个敌方单位：停在其格，上投
				stopCell = c;
				hitChar = ch;
				break;
			}
			if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]){
				//被墙截断：停在墙前（保持 stopCell 为上一有效格）
				break;
			}
			stopCell = c;
			if (c == targetCell) break;
		}

		final Char thrown = hitChar;
		final int dest = stopCell;
		int from = hero.pos;
		if (dest == from){
			//没有可移动距离：只做一次上投判定（脚下单位）
			Char adjacent = Actor.findChar(from);
			resolveThrow(hero, adjacent != null && adjacent != hero ? adjacent : null);
			return;
		}

		//冲刺视觉：一次跳跃（碰撞点即落点）
		hero.pos = dest;
		Dungeon.level.occupyCell(hero);
		Dungeon.observe();
		GameScene.updateFog();

		try {
			hero.sprite.jump(from, dest, 0.08f, 0.2f, new com.watabou.utils.Callback(){
				@Override
				public void call(){
					resolveThrow(hero, thrown);
				}
			});
		} catch (Throwable ignored){
			resolveThrow(hero, thrown);
		}
	}

	/** 上投结算：非 BOSS 处决；BOSS/不可控制虚弱 6 回合。 */
	private static void resolveThrow(Hero hero, Char thrown){
		if (thrown == null || !thrown.isAlive()){
			hero.spendAndNext(Actor.TICK);
			return;
		}
		boolean boss = Char.hasProp(thrown, Char.Property.BOSS)
				|| Char.hasProp(thrown, Char.Property.IMMOVABLE)
				|| thrown.rooted;
		if (boss){
			//BOSS/不可被控制/击退：虚弱 6 回合
			Buff.prolong(thrown, Weakness.class, 6f);
			if (thrown.sprite != null){
				thrown.sprite.showStatus(CharSprite.WARNING, "虚弱!");
			}
			GLog.p("假·地球上投：无法撼动 " + thrown.name() + "，施加了虚弱");
		} else {
			//非 BOSS（含次级/任务 BOSS）：甩出地图处决
			try {
				if (thrown.sprite != null && thrown.sprite.parent != null){
					//向上抛出的视觉
					thrown.sprite.jump(thrown.pos, thrown.pos, 1.2f, 0.4f, null);
				}
			} catch (Throwable ignored){
			}
			if (thrown.sprite != null){
				thrown.sprite.showStatus(CharSprite.NEUTRAL, "处决!");
			}
			//处决：真实伤害清空生命（绕过减免），仍在场则兜底 die
			com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs
					.dealTrueDamage(thrown, thrown.HP, hero);
			if (thrown.isAlive()){
				thrown.die(hero);
			}
			GLog.p("假·地球上投：把 " + thrown.name() + " 甩出了地图！");
		}
		hero.spendAndNext(Actor.TICK);
	}

	// ==================== 攻击计数（矿洞被动：每 6 次攻击重置相位斩） ====================

	/**
	 * 英雄攻击命中回调（Char.attack 的攻击特效段调用，与秘术冲拳同点位）：
	 * 攻击特效多段按次数累加（连击一次算多次由调用方多次触发）。
	 */
	public static void onHeroAttackHit(Hero hero){
		if (hero == null || !MechaTransform.isMechaForm(hero)) return;
		MinePassiveTracker tracker = hero.buff(MinePassiveTracker.class);
		if (tracker == null) return;
		if (tracker.onAttackHit()){
			PhaseSlashCooldown cd = hero.buff(PhaseSlashCooldown.class);
			if (cd != null){
				cd.detach();
				GLog.p("矿洞机器人重置了相位斩冷却");
			}
		}
	}

	// ==================== Buff 定义 ====================

	// ---------- 相位斩 ----------

	/** 相位斩冷却（15 回合）。 */
	public static class PhaseSlashCooldown extends FlavourBuff {
		@Override
		public int icon(){ return BuffIndicator.TIME; }

		@Override
		public String toString(){ return "相位斩冷却"; }

		@Override
		public String name(){ return toString(); }

		@Override
		public String desc(){ return "相位斩冷却中，剩余 " + Math.max(0, Math.round(visualcooldown())) + " 回合。"; }
	}

	/** 相位斩就绪标记：下次近战攻击被相位斩取代。
	 *  2026-11-28 修复：原继承 FlavourBuff 且 affect 未给时长 → 下一 tick 就 detach，
	 *  标记在玩家下次攻击前已消失（普攻动画不被替换、1×3 结算也不触发）。
	 *  改为普通 Buff（默认 act 只 diactivate，保持挂载），由 executePhaseSlash 消费时手动 detach。 */
	public static class PhaseSlashCharged extends Buff {
		{
			type = buffType.POSITIVE;
		}

		@Override
		public int icon(){ return BuffIndicator.UPGRADE; }

		@Override
		public String toString(){ return "相位斩就绪"; }

		@Override
		public String name(){ return toString(); }

		@Override
		public String desc(){
			return "你的下次近战攻击将对面前 1×3 格进行斩击，造成 "
					+ phaseSlashMin((Hero) target) + "~" + phaseSlashMax((Hero) target)
					+ " 点物理伤害（视作普攻，计算命中，可暴击）。\n每命中一个单位获得 10 点护盾，持续 3 回合。";
		}
	}

	/** 相位斩护盾：+10/命中，3 回合到期整体消失（可叠加数值）。 */
	public static class PhaseSlashShield extends ShieldBuff {

		{
			type = buffType.POSITIVE;
			shieldUsePriority = 0;
		}

		private float left = PHASE_SHIELD_TURNS;

		public void setShieldFor(int value, float turns){
			setShield(value);
			left = Math.max(left, turns);
		}

		public void extendTo(float turns){
			left = Math.max(left, turns);
		}

		@Override
		public boolean act(){
			left -= TICK;
			if (left <= 0f || shielding() <= 0){
				detach();
				return true;
			}
			spend(TICK);
			return true;
		}

		@Override
		public int icon(){ return BuffIndicator.ARMOR; }

		@Override
		public String toString(){ return "相位斩护盾"; }

		@Override
		public String name(){ return toString(); }

		@Override
		public String iconTextDisplay(){ return Integer.toString(shielding()); }

		@Override
		public String desc(){ return "相位斩获得的护盾，当前 " + shielding() + " 点，持续 3 回合。"; }

		private static final String LEFT = "left";

		@Override
		public void storeInBundle(Bundle bundle){
			super.storeInBundle(bundle);
			bundle.put(LEFT, left);
		}

		@Override
		public void restoreFromBundle(Bundle bundle){
			super.restoreFromBundle(bundle);
			left = bundle.contains(LEFT) ? bundle.getFloat(LEFT) : PHASE_SHIELD_TURNS;
		}
	}

	// ---------- 集束火箭 ----------

	/** 集束火箭冷却（150 回合）。 */
	public static class ClusterRocketCooldown extends FlavourBuff {
		@Override
		public int icon(){ return BuffIndicator.TIME; }

		@Override
		public String toString(){ return "集束火箭冷却"; }

		@Override
		public String name(){ return toString(); }

		@Override
		public String desc(){ return "集束火箭冷却中，剩余 " + Math.max(0, Math.round(visualcooldown())) + " 回合。"; }
	}

	/** 集束火箭锁定：下回合发射 20 枚导弹（视野内分摊）；无可打目标则扫描后重试。 */
	public static class RocketPending extends FlavourBuff {

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			detach();
			if (hero == null || !hero.isAlive() || Dungeon.level == null) return true;

			ArrayList<Char> targets = new ArrayList<>();
			for (Mob m : Dungeon.level.mobs){
				if (m.alignment != Char.Alignment.ENEMY || !m.isAlive()) continue;
				if (!Dungeon.level.heroFOV[m.pos]) continue;
				targets.add(m);
			}

			if (targets.isEmpty()){
				//扫描 6 格：被扫描敌人显型标记，下回合重试发射
				scanArea(hero);
				GLog.p("集束火箭扫描周围 6 格，被扫描的敌人已被标记");
				Buff.affect(hero, RocketPending.class);
				return true;
			}

			fireClusterRocket(hero, targets);
			return true;
		}

		/** 20 枚导弹按目标均分（余数给更近者），每枚独立命中判定 4~5 物理。 */
		private void fireClusterRocket(Hero hero, ArrayList<Char> targets){
			//按距离升序：近者优先拿余数
			Collections.sort(targets, new Comparator<Char>(){
				@Override
				public int compare(Char a, Char b){
					return Integer.compare(
							Dungeon.level.distance(hero.pos, a.pos),
							Dungeon.level.distance(hero.pos, b.pos));
				}
			});

			int n = targets.size();
			int base = 20 / n;
			int rem = 20 % n;

			for (int i = 0; i < n; i++){
				Char t = targets.get(i);
				if (!t.isAlive()) continue;
				int count = base + (i < rem ? 1 : 0);
				//视觉：一组弹道
				try {
					if (hero.sprite != null && hero.sprite.parent != null){
						for (int k = 0; k < Math.min(count, 5); k++){
							MagicMissile.boltFromChar(hero.sprite.parent, MagicMissile.MAGIC_MISSILE,
									hero.sprite, t.pos, null);
						}
					}
				} catch (Throwable ignored){
				}
				for (int k = 0; k < count; k++){
					if (!t.isAlive()) break;
					if (Char.hit(hero, t, false)){
						int dmg = Random.NormalIntRange(4, 5);
						t.damage(dmg, hero);
					} else if (t.sprite != null){
						t.sprite.showStatus(CharSprite.NEUTRAL, t.defenseVerb());
					}
				}
			}
			Sample.INSTANCE.play(Assets.Sounds.MISS, 0.8f);
			GLog.p("集束火箭齐射！" + 20 + " 枚导弹砸向 " + n + " 个目标");
		}

		/** 扫描 6 格（视线可达）：敌人挂 MechaScanMark（显型 + 标记）。 */
		private void scanArea(Hero hero){
			for (int c = 0; c < Dungeon.level.length(); c++){
				if (Dungeon.level.distance(hero.pos, c) > 6) continue;
				Char ch = Actor.findChar(c);
				if (ch instanceof Mob && ((Mob) ch).alignment == Char.Alignment.ENEMY && ch.isAlive()){
					Buff.prolong(ch, MechaScanMark.class, SCAN_MARK_TURNS);
					ch.sprite.flash();
				}
			}
			Sample.INSTANCE.play(Assets.Sounds.ZAP);
		}
	}

	/** 扫描标记：被标记敌人无视距离暴露位置（参照灵视 TrueSightMark 口径）。 */
	public static class MechaScanMark extends FlavourBuff {
		{
			type = buffType.NEUTRAL;
		}
	}

	// ---------- 毁灭弹幕 ----------

	/** 毁灭弹幕冷却（40 回合）。 */
	public static class DoomBarrageCooldown extends FlavourBuff {
		@Override
		public int icon(){ return BuffIndicator.TIME; }

		@Override
		public String toString(){ return "毁灭弹幕冷却"; }

		@Override
		public String name(){ return toString(); }

		@Override
		public String desc(){ return "毁灭弹幕冷却中，剩余 " + Math.max(0, Math.round(visualcooldown())) + " 回合。"; }
	}

	/**
	 * 魔法光球 Buff：每层 6 个光球，逐渐生成（每回合 +2），层数可叠加；
	 * 光球一次性（2026-11-27 用户口径）：轮流索敌视野可见敌人发射（蕴魔同款紫色弹道，
	 * 每球 2~6+增幅 魔法伤害），发射后全部消失且不再生——再次点击毁灭弹幕（层数+1）
	 * 才会生成新一批；增幅（每回合最大伤害 +1、体积微增）在光球存在期间累积；
	 * 机甲消失时光球消失。
	 */
	public static class MechMagicOrbBuff extends FlavourBuff {

		/** 当前层数（每层 6 球，可叠加）。 */
		public int layers = 0;
		/** 当前可用光球数。 */
		public int orbs = 0;
		/** 已发射消耗的光球总数（一次性口径：不再生，抵扣层数额度）。 */
		public int fired = 0;
		/** 光球伤害增幅（光球存在期间每回合 +1，加在最大伤害上）。 */
		public int orbBoost = 0;

		public void addLayer(){
			layers++;
		}

		/** 本 Buff 剩余可生成的光球额度（层数×6 - 已消耗）。 */
		private int quota(){
			return Math.max(0, layers * 6 - fired);
		}

		@Override
		public boolean act(){
			Hero hero = (Hero) target;

			//逐渐生成：每回合 +2，不超过剩余额度（一次性：发射后不再生，需再次施法叠层）
			int cap = quota();
			if (orbs < cap){
				orbs = Math.min(cap, orbs + 2);
			}

			//索敌：光球轮流攻击视野内敌人（需英雄可见，2026-11-27 修复"索敌范围错"）
			if (orbs > 0 && hero != null && hero.isAlive()){
				ArrayList<Char> targets = enemiesInRange(hero, ORB_RANGE);
				if (!targets.isEmpty()){
					int vollied = orbs;
					for (int i = 0; i < orbs; i++){
						Char t = targets.get(i % targets.size());
						if (!t.isAlive()) continue;
						//攻击弹道（2026-11-27 修复"没有攻击弹道"）：蕴魔同款紫色光球飞向敌人
						fireOrbBolt(hero, t);
						int minDmg = 2;
						int maxDmg = 6 + orbBoost;
						int dmg = Random.NormalIntRange(minDmg, Math.max(minDmg, maxDmg));
						//魔法管线：法术增幅 + 珠光护手暴击（150%）
						dmg = applyMagicPipeline(dmg);
						t.damage(dmg, new MechaMagicSource());
						t.sprite.flash();
					}
					Sample.INSTANCE.play(Assets.Sounds.ZAP);
					//光球一次性：发射后全部消失，不再生（2026-11-27 用户确认）
					orbs = 0;
					fired += vollied;
				}
				//增幅：光球存在时每回合最大伤害 +1
				orbBoost++;
			}

			//同步环绕光球视觉（含 0 颗时清除）
			com.shatteredpixel.shatteredpixeldungeon.effects.MechOrbRing.sync(hero, orbs, orbBoost);

			if (quota() <= 0 && orbs <= 0){
				detach();
				return true;
			}
			spend(TICK);
			return true;
		}

		/** 单颗光球弹道：蕴魔机器人同款紫色魔法球从机甲飞向目标。 */
		private void fireOrbBolt(Hero hero, Char t){
			try {
				if (hero.sprite != null && hero.sprite.parent != null && t.sprite != null){
					hero.sprite.parent.add(new com.shatteredpixel.shatteredpixeldungeon.effects
							.DeathCaveMagicOrbFx(hero.sprite.center(), t.sprite.destinationCenter()));
				}
			} catch (Throwable ignored){
			}
		}

		/** 索敌范围：射程内 + 英雄可见（隐身/视野外的敌人不打）。 */
		private ArrayList<Char> enemiesInRange(Hero hero, int range){
			ArrayList<Char> list = new ArrayList<>();
			for (Mob m : Dungeon.level.mobs){
				if (m.alignment != Char.Alignment.ENEMY || !m.isAlive()) continue;
				if (Dungeon.level.distance(hero.pos, m.pos) > range) continue;
				if (!Dungeon.level.heroFOV[m.pos]) continue;
				list.add(m);
			}
			return list;
		}

		/** 魔法伤害管线：法术增幅（魔法加值+倍率）+ 珠光护手 150% 暴击（25%+法杖等级）。
	 *  static 公开（2026-11-27）：轨道炮等新机甲技能复用。 */
	public static int applyMagicPipeline(int dmg){
			int bonus = com.shatteredpixel.shatteredpixeldungeon.items.rings.MagicBoostFuncs.armorMagicFlatBonus();
			float mult = com.shatteredpixel.shatteredpixeldungeon.items.rings.MagicBoostFuncs.magicMultiplier();
			float result = (dmg + bonus) * mult;

			//珠光护手：魔法伤害可暴击
			Hero hero = Dungeon.hero;
			if (hero != null && hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.legend.PearlGauntlet.class) != null){
				int critPct = com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
						.pearlGauntletCritPercent(hero);
				float critMult = com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs
						.magicCritMultiplier(hero);
				if (Random.Int(100) < critPct){
					result *= critMult;
					if (hero.sprite != null){
						hero.sprite.showStatus(CharSprite.POSITIVE, "暴击!");
					}
				}
			}
			return Math.max(1, Math.round(result));
		}

		@Override
		public int icon(){ return BuffIndicator.NONE; }

		@Override
		public void detach(){
			//光球 Buff 被移除时同步清除环绕视觉（防御性；正常路径由 clearAll 清理）
			com.shatteredpixel.shatteredpixeldungeon.effects.MechOrbRing.removeRing();
			super.detach();
		}

		private static final String LAYERS = "orb_layers";
		private static final String ORBS   = "orb_count";
		private static final String FIRED  = "orb_fired";
		private static final String BOOST  = "orb_boost";

		@Override
		public void storeInBundle(Bundle bundle){
			super.storeInBundle(bundle);
			bundle.put(LAYERS, layers);
			bundle.put(ORBS, orbs);
			bundle.put(FIRED, fired);
			bundle.put(BOOST, orbBoost);
		}

		@Override
		public void restoreFromBundle(Bundle bundle){
			super.restoreFromBundle(bundle);
			layers = bundle.getInt(LAYERS);
			orbs = bundle.getInt(ORBS);
			//旧档无该键：一次性口径下已消耗数为 0
			fired = bundle.contains(FIRED) ? bundle.getInt(FIRED) : 0;
			orbBoost = bundle.getInt(BOOST);
		}
	}

	/** 机甲魔法伤害源：注册进 AntiMagic.RESISTS，走魔法减免/飘字管线。 */
	public static class MechaMagicSource {
		static {
			AntiMagic.RESISTS.add(MechaMagicSource.class);
		}
	}

	// ---------- 假·地球上投 ----------

	/** 假·地球上投冷却（默认 60 回合）。 */
	public static class EarthThrowCooldown extends FlavourBuff {
		@Override
		public int icon(){ return BuffIndicator.TIME; }

		@Override
		public String toString(){ return "假·地球上投冷却"; }

		@Override
		public String name(){ return toString(); }

		@Override
		public String desc(){ return "假·地球上投冷却中，剩余 " + Math.max(0, Math.round(visualcooldown())) + " 回合。"; }
	}

	// ---------- 被动 ----------

	/**
	 * 开拓者（融合巨手机器人）：
	 * 受物理伤 → 防御 +2~4（伤害减免区间）；受魔法伤 → 魔抗 +1~4；
	 * 持续到下次受到不同类型的伤害时切换。
	 */
	public static class MechaPioneerBuff extends FlavourBuff {

		public static final int MODE_NONE = 0;
		public static final int MODE_PHYS = 1; //物理加成生效中
		public static final int MODE_MAGIC = 2; //魔抗加成生效中

		public int mode = MODE_NONE;
		/** 当前生效的随机值（切到该模式时掷出，持续到切换）。 */
		public int physValue = 0;
		public int magicValue = 0;

		/** 受到伤害回调（Char.damage 钩子调用）：切换模式。 */
		public void onDamaged(boolean magic){
			int newMode = magic ? MODE_MAGIC : MODE_PHYS;
			if (mode != newMode){
				mode = newMode;
				physValue = Random.NormalIntRange(2, 4);
				magicValue = Random.NormalIntRange(1, 4);
			}
		}

		/** 当前物理防御加成（drRoll 追加）。 */
		public int physBonus(){
			return mode == MODE_PHYS ? physValue : 0;
		}

		/** 当前魔抗加成（魔法伤害减免点数，参照 MagicResistBoost 口径）。 */
		public int magicBonus(){
			return mode == MODE_MAGIC ? magicValue : 0;
		}

		@Override
		public boolean act(){
			spend(TICK);
			return true;
		}

		@Override
		public int icon(){ return BuffIndicator.ARMOR; }

		@Override
		public String toString(){ return "开拓者"; }

		@Override
		public String name(){ return toString(); }

		@Override
		public String desc(){
			return "巨手机器人的开拓者被动：受到伤害后机甲获得对应类型的加成，持续到下次受到不同类型的伤害时切换。\n"
					+ "当前加成：物理防御 +" + physBonus() + " / 魔法抗性 +" + magicBonus();
		}

		private static final String MODE  = "pioneer_mode";
		private static final String PHYS  = "pioneer_phys";
		private static final String MAGIC = "pioneer_magic";

		@Override
		public void storeInBundle(Bundle bundle){
			super.storeInBundle(bundle);
			bundle.put(MODE, mode);
			bundle.put(PHYS, physValue);
			bundle.put(MAGIC, magicValue);
		}

		@Override
		public void restoreFromBundle(Bundle bundle){
			super.restoreFromBundle(bundle);
			mode = bundle.getInt(MODE);
			physValue = bundle.getInt(PHYS);
			magicValue = bundle.getInt(MAGIC);
		}
	}

	/** 基础矿洞机器人被动追踪：中毒免疫标记 + 每 6 次攻击重置相位斩。 */
	public static class MinePassiveTracker extends FlavourBuff {

		public static final int ATTACKS_NEEDED = 6;

		private int count = 0;

		/** 矿洞机器人被动：机甲形态下免疫中毒（含中毒伤害）。 */
		@Override
		public java.util.HashSet<Class> immunities(){
			java.util.HashSet<Class> set = super.immunities();
			set.add(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison.class);
			return set;
		}

		/** @return true = 达到 6 次，应重置相位斩冷却。 */
		public boolean onAttackHit(){
			count++;
			if (count >= ATTACKS_NEEDED){
				count = 0;
				return true;
			}
			return false;
		}

		@Override
		public boolean act(){
			spend(TICK);
			return true;
		}

		@Override
		public int icon(){ return BuffIndicator.NONE; }

		private static final String COUNT = "mine_count";

		@Override
		public void storeInBundle(Bundle bundle){
			super.storeInBundle(bundle);
			bundle.put(COUNT, count);
		}

		@Override
		public void restoreFromBundle(Bundle bundle){
			super.restoreFromBundle(bundle);
			count = bundle.getInt(COUNT);
		}
	}
}
