/*
 * 虾哥地牢 —— 机甲驾驶员·机甲变身主控（2026-11-27）。
 *
 * 口径（用户确认）：
 *  - 天赋主动按钮触发；持续 100 回合（受传说天赋「机甲变身」时长加成）。
 *  - 变身时存活的机器人宠物立刻飞向自身融合，按融合类型获得技能/被动；
 *    变身结束（死亡/超时）弹出机器人（原类型/进化等级，满血）。
 *  - 与其他变身互斥（MorphForm.isActive / MobFormHooks.blockMorphCore）。
 *  - 机甲数值：血 100+等级×3（MorphForm）、攻 10~30+等级×0.5（MechaClaw）、
 *    防 2~7+等级×0.3（mechaDrRoll）、攻速/移速 1、命中/闪避用玩家本体。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormHooks;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class MechaTransform {

	/**
	 * 变身冷却（2026-11-27 用户确认：100 → 450 回合）。
	 * 免疫秘术冲拳的百分比削减；冰霜法典（固定回合削减）仍生效。
	 */
	public static final int TRANSFORM_COOLDOWN = 450;
	/** 机甲防御下限/上限（+ 等级×0.3 四舍五入，两端同加）。 */
	public static final int DR_BASE_MIN = 2;
	public static final int DR_BASE_MAX = 7;
	/** 机甲升级上限（构造物解析→机甲增幅天赋，2026-11-27）。 */
	public static final int UPGRADE_MAX = 5;
	/** 每级升级加成：+10 最大生命 / +2 最大攻击力（机甲形态）。 */
	public static final int UPGRADE_HP_PER = 10;
	public static final int UPGRADE_MAXATK_PER = 2;
	// ==================== 核能天赋 / 备用机甲惩罚（2026-11-27 机甲装甲主动技体系） ====================

	/** 核能天赋（EN_NUCLEAR）：机甲持续时间延长 0/15/25/35/45 回合。 */
	public static int nuclearDurationBonus(Hero hero){
		if (hero == null) return 0;
		int pts = hero.pointsInTalent(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.EN_NUCLEAR);
		switch (pts){
			case 1: return 15;
			case 2: return 25;
			case 3: return 35;
			case 4: return 45;
			default: return 0;
		}
	}

	/**
	 * 备用机甲惩罚标记（一次性）：下次变身持续时间 -25 回合，
	 * 在核能延长与传说天赋倍率之后结算（用户确认顺序：先加成、再乘倍率、最后 -25）。
	 */
	public static class BackupMechaPenalty extends FlavourBuff {
		{
			//仅存活期间有效：死亡清除，随档保存（FlavourBuff 默认随档）
			type = buffType.NEUTRAL;
		}

		@Override
		public int icon(){
			return BuffIndicator.TIME;
		}

		@Override
		public String toString(){
			return "备用机甲";
		}

		@Override
		public String desc(){
			return "备用机甲已整备：变身冷却已重置。\n下次变身的机甲持续时间 -25 回合。";
		}

		@Override
		public boolean act(){
			//无时限：只在下次变身时消耗（act 仅推进时间）
			spend(TICK);
			return true;
		}
	}

	// ==================== 查询接口 ====================

	/** 是否处于机甲驾驶员融合机甲形态。 */
	public static boolean isMechaForm(Hero hero){
		return MorphForm.isMecha(hero);
	}

	/** 当前融合是否包含指定机器人类型。 */
	public static boolean hasFusion(Hero hero, int petType){
		if (hero == null) return false;
		//全能模块 +4「无视合成获得全部技能」：所有技能门控都走本方法，
		//在这里兜底最关键——否则按钮能点、点下去 cast 仍报「需要融合」。
		if (MechaSkills.omniAllSkills(hero)) return true;
		FusionState state = hero.buff(FusionState.class);
		return state != null && state.hasType(petType);
	}

	/** 机甲防御掷点：NormalIntRange(2+adj, 7+adj)，adj=round(lvl*0.3)。 */
	public static int mechaDrRoll(Hero hero){
		int adj = drLevelAdj(hero);
		return Random.NormalIntRange(DR_BASE_MIN + adj, DR_BASE_MAX + adj);
	}

	/** 机甲防御等级加成（上下限同加；防御区间描述也用它）。 */
	public static int drLevelAdj(Hero hero){
		return hero == null ? 0 : Math.round(hero.lvl * 0.3f);
	}

	// ==================== 机甲升级（机甲增幅天赋，2026-11-27） ====================

	/** 当前机甲升级等级（0~5；未点天赋恒 0）。持久存档（MechaUpgradeTracker 随档）。 */
	public static int mechaUpgradeLevel(Hero hero){
		if (hero == null) return 0;
		MechaUpgradeTracker tracker = hero.buff(MechaUpgradeTracker.class);
		return tracker == null ? 0 : Math.min(UPGRADE_MAX, tracker.upgradeLevel);
	}

	/** 升级所需铁锭数（按「构造物解析/机甲增幅」天赋等级 +1/+2/+3 → 10/8/6；未点天赋返回 -1 表示不可升级）。 */
	public static int mechaUpgradeIronCost(Hero hero){
		if (hero == null || hero.subClass != HeroSubClass.ENGINEER_MECHANIC) return -1;
		int talent = hero.pointsInTalent(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.EN_CONSTRUCT_ANALYSIS);
		if (talent <= 0) return -1;
		return talent >= 3 ? 6 : talent >= 2 ? 8 : 10;
	}

	/** 当前是否满足升级条件（天赋已点 / 等级未满；材料是否够由调用方判）。 */
	public static boolean canUpgradeMecha(Hero hero){
		return mechaUpgradeIronCost(hero) > 0 && mechaUpgradeLevel(hero) < UPGRADE_MAX;
	}

	/**
	 * 执行机甲升级：消耗传入的材料（useCore=true 消耗 1 个变身钥匙（机械核心/终结者核心），
	 * false 消耗对应数量铁锭）。调用方负责扣除材料，这里只推进等级与提示。
	 */
	public static void doUpgradeMecha(Hero hero){
		if (hero == null || !canUpgradeMecha(hero)) return;
		MechaUpgradeTracker tracker = hero.buff(MechaUpgradeTracker.class);
		if (tracker == null){
			tracker = Buff.affect(hero, MechaUpgradeTracker.class);
		}
		tracker.upgradeLevel++;
		GLog.p("机甲增幅：机甲升级至 " + tracker.upgradeLevel + " 级"
				+ "（最大生命 +" + UPGRADE_HP_PER + "，最大攻击力 +" + UPGRADE_MAXATK_PER + "）");
		Sample.INSTANCE.play(Assets.Sounds.LEVELUP);
		if (tracker.upgradeLevel >= UPGRADE_MAX){
			GLog.p("机甲已达满级：机甲结束时你与弹出的机器人将获得 1 回合无敌");
		}
	}

	// ==================== 查询接口（旧） ====================

	// ==================== 变身入口 ====================

	/** 尝试变身（按钮调用）；失败只提示不消耗。 */
	public static void tryTransform(Hero hero){
		if (hero == null || Dungeon.level == null) return;

		if (hero.subClass != HeroSubClass.ENGINEER_MECHANIC){
			return;
		}
		if (MobFormHooks.blockMorphCore(hero)){
			GLog.w("变怪物挑战：形态已锁定，无法变身为机甲");
			return;
		}
		if (MorphForm.isActive(hero)){
			GLog.w("你已处于变身状态");
			return;
		}
		if (hero.buff(TransformCooldown.class) != null){
			GLog.w("机甲重组中（剩余 " + Math.round(hero.buff(TransformCooldown.class).visualcooldown()) + " 回合）");
			return;
		}

		//收集存活的机器人宠物
		ArrayList<MechPet> pets = collectAlivePets();
		if (pets.isEmpty()){
			GLog.w("周围没有可融合的机器人（没有技能加成，仅有基础机甲）");
		}

		//融合：机器人飞向英雄后移除
		ArrayList<FusionState.PetInfo> infos = new ArrayList<>();
		for (MechPet pet : pets){
			infos.add(new FusionState.PetInfo(pet.type(), pet.evolveLevel(), pet.pos));
			absorbPet(pet);
		}

		if (!infos.isEmpty()){
			GLog.p("机甲融合！" + infos.size() + " 台机器人合入机体");
		}

		//记录融合状态（随档），再进入变身
		FusionState state = Buff.affect(hero, FusionState.class);
		state.setPets(infos);

		MorphForm.startMorph(hero, MorphForm.KIND_MECHA, 0);

		//按融合类型授予技能/被动（T3~T7 实现点）
		MechaSkills.grantSkills(hero, state);

		//进入冷却
		Buff.prolong(hero, TransformCooldown.class, TRANSFORM_COOLDOWN);

		//变身消耗 1 回合
		hero.spendAndNext(Actor.TICK);
	}

	/** 收集当前层存活且属于本局召唤的机器人宠物。 */
	private static ArrayList<MechPet> collectAlivePets(){
		ArrayList<MechPet> pets = new ArrayList<>();
		if (Dungeon.level == null) return pets;
		for (Mob m : Dungeon.level.mobs){
			if (m instanceof MechPet && m.isAlive()){
				pets.add((MechPet) m);
			}
		}
		return pets;
	}

	/** 融合表现由 MechaShiftFx 根据来源格绘制，宠物立即移除。 */
	private static void absorbPet(MechPet pet){
		Actor.remove(pet);
		if (pet.sprite != null) pet.sprite.killAndErase();
		pet.sprite = null;
		Dungeon.level.mobs.remove(pet);
	}

	// ==================== 变身结束（MorphForm 回调） ====================

	/** 变身结束（死亡/超时）回调：弹出机器人 + 清理技能状态 + 满级无敌。 */
	public static void onMorphEnd(Hero hero, boolean grantExitInvulnerability){
		if (hero == null) return;
		FusionState state = hero.buff(FusionState.class);
		ArrayList<MechPet> popped = new ArrayList<>();
		if (state != null){
			for (FusionState.PetInfo info : state.pets){
				MechPet pet = popOutPet(hero, info, state.sameFloor());
				if (pet != null) popped.add(pet);
			}
			if (!state.pets.isEmpty()){
				GLog.p("机甲解体，" + state.pets.size() + " 台机器人重新部署");
			}
			state.detach();
		}
		MechaSkills.clearAll(hero);

		//全能模块 +3（2026-11-27）：弹出机甲时获得 100 点护盾，1 回合后每回合衰减 5 点
		//（触发场景 = 超时/死亡/自爆三种弹出路径，均走本回调）
		if (hero.isAlive()){
			int omni = hero.pointsInTalent(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.EN_OMNI_MODULE);
			if (omni >= 3){
				com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.OmniPopShield shield
						= Buff.affect(hero, com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.OmniPopShield.class);
				shield.setShield(100);
				GLog.p("全能模块：弹出机甲，获得 100 点护盾（1 回合后每回合 -5）");
			}
		}

		//机甲增幅满级（2026-11-27）：机甲结束（血尽/超时）→ 英雄与弹出的机器人 1 回合无敌
		if (grantExitInvulnerability){
			if (hero.isAlive()){
				Buff.prolong(hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability.class, 1f);
				GLog.p("满级机甲的余能护盾：你获得了 1 回合无敌");
			}
			for (MechPet pet : popped){
				if (pet.isAlive()){
					Buff.prolong(pet, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability.class, 1f);
				}
			}
		}
	}

	/** 弹出一台机器人：优先原位置，被占则找邻近空格。 */
	private static MechPet popOutPet(Hero hero, FusionState.PetInfo info, boolean sameFloor){
		// 不同层（含分支），或旧档没有来源时：旧地图的一维格号没有意义。
		int cell = sameFloor ? info.originPos : -1;
		if (!validSpawnCell(cell)){
			cell = -1;
			for (int n : com.watabou.utils.PathFinder.NEIGHBOURS8){
				int c = hero.pos + n;
				if (sameFloor ? validSpawnCell(c) : validArrivalCell(c)){
					cell = c;
					break;
				}
			}
		}
		if (cell < 0 && !sameFloor) cell = nearestArrivalCell(hero.pos);
		if (cell < 0){
			//实在没有空格：弹在英雄脚下（覆盖 occupyCell，机器人不阻挡英雄）
			cell = hero.pos;
		}
		return MechPilotFuncs.spawnPet(info.type, cell, info.evolveLevel);
	}

	private static boolean validArrivalCell(int cell) {
		if (!validSpawnCell(cell) || !Dungeon.level.insideMap(cell) || Dungeon.level.pit[cell]
				|| cell == Dungeon.hero.pos) return false;
		for (Mob mob : Dungeon.level.mobs) {
			if (mob.pos == cell) return false;
		}
		return true;
	}

	// 邻位全占时，从玩家一侧沿可走地面找最近空位；不用全局 PathFinder 缓冲区。
	private static int nearestArrivalCell(int source) {
		int size = Dungeon.level.length();
		boolean[] seen = new boolean[size];
		int[] cells = new int[size];
		int head = 0, tail = 0;
		cells[tail++] = source;
		seen[source] = true;
		while (head < tail) {
			int from = cells[head++];
			for (int offset : com.watabou.utils.PathFinder.NEIGHBOURS8) {
				int c = from + offset;
				if (c < 0 || c >= size || seen[c] || !Dungeon.level.insideMap(c)) continue;
				seen[c] = true;
				if (Dungeon.level.solid[c] || Dungeon.level.pit[c] || !Dungeon.level.passable[c]) continue;
				if (validArrivalCell(c)) return c;
				cells[tail++] = c;
			}
		}
		return -1;
	}

	private static boolean validSpawnCell(int cell){
		if (Dungeon.level == null) return false;
		if (cell < 0 || cell >= Dungeon.level.length()) return false;
		if (!Dungeon.level.passable[cell] || Dungeon.level.solid[cell]) return false;
		return Actor.findChar(cell) == null;
	}

	// ==================== 变身冷却 Buff ====================

	public static class TransformCooldown extends FlavourBuff {
		@Override
		public int icon(){
			return BuffIndicator.TIME;
		}

		@Override
		public String toString(){
			return "机甲重组";
		}

		@Override
		public String name(){
			return toString();
		}

		@Override
		public String desc(){
			return "机甲正在重组，冷却中（剩余 " + Math.max(0, Math.round(visualcooldown())) + " 回合）。\n重组完成后可再次融合变身。";
		}
	}

	// ==================== 机甲升级追踪 Buff（随档持久） ====================

	/** 机甲升级等级（0~5）；构造物解析/机甲增幅天赋驱动，随档持久（英雄复活也保留）。 */
	public static class MechaUpgradeTracker extends Buff {

		public int upgradeLevel = 0;

		{
			revivePersists = true;
		}

		@Override
		public boolean act(){
			spend(TICK);
			return true;
		}

		private static final String LEVEL = "upgrade_level";

		@Override
		public void storeInBundle(Bundle bundle){
			super.storeInBundle(bundle);
			bundle.put(LEVEL, upgradeLevel);
		}

		@Override
		public void restoreFromBundle(Bundle bundle){
			super.restoreFromBundle(bundle);
			upgradeLevel = bundle.getInt(LEVEL);
		}
	}

	// ==================== 融合状态 Buff（随档） ====================

	public static class FusionState extends Buff {

		public static class PetInfo {
			public int type;
			public int evolveLevel;
			public int originPos;

			public PetInfo(){}
			public PetInfo(int type, int evolveLevel, int originPos){
				this.type = type;
				this.evolveLevel = evolveLevel;
				this.originPos = originPos;
			}
		}

		private ArrayList<PetInfo> pets = new ArrayList<>();

		public ArrayList<PetInfo> pets(){
			return pets;
		}

		public void setPets(ArrayList<PetInfo> pets){
			originDepth = Dungeon.depth;
			originBranch = Dungeon.branch;
			this.pets = pets == null ? new ArrayList<PetInfo>() : pets;
		}

		public boolean hasType(int petType){
			for (PetInfo p : pets){
				if (p.type == petType) return true;
			}
			return false;
		}

		@Override
		public boolean act(){
			spend(TICK);
			return true;
		}

		private static final String PETS = "fusion_pets";
		private static final String DEPTH = "fusion_depth", BRANCH = "fusion_branch";
		private int originDepth = -1, originBranch = -1;

		private boolean sameFloor() {
			return originDepth >= 0 && originDepth == Dungeon.depth && originBranch == Dungeon.branch;
		}

		@Override
		public void storeInBundle(Bundle bundle){
			super.storeInBundle(bundle);
			int[] data = new int[pets.size() * 3];
			for (int i = 0; i < pets.size(); i++){
				data[i * 3]     = pets.get(i).type;
				data[i * 3 + 1] = pets.get(i).evolveLevel;
				data[i * 3 + 2] = pets.get(i).originPos;
			}
			bundle.put(PETS, data);
			bundle.put(DEPTH, originDepth);
			bundle.put(BRANCH, originBranch);
		}

		@Override
		public void restoreFromBundle(Bundle bundle){
			super.restoreFromBundle(bundle);
			pets = new ArrayList<>();
			originDepth = bundle.contains(DEPTH) ? bundle.getInt(DEPTH) : -1;
			originBranch = bundle.contains(BRANCH) ? bundle.getInt(BRANCH) : -1;
			if (bundle.contains(PETS)){
				int[] data = bundle.getIntArray(PETS);
				for (int i = 0; i + 2 < data.length; i += 3){
					pets.add(new PetInfo(data[i], data[i + 1], data[i + 2]));
				}
			}
		}
	}
}
