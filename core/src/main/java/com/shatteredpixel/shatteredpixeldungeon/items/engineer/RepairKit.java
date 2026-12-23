/*
 * 虾哥地牢 —— 机关师制作产物「维修套件」（M5 重制 F3b）
 *
 * 规格（ALIGNMENT_M5 第 7 条）：可维修净水器，使其恢复 3 点耐久；使用后消耗 1 个套件、1 回合。
 * 图标先复用工具箱占位，等待专属图标审核后替换。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.Tower;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.ArrayList;

public class RepairKit extends Item {

	public static final String AC_REPAIR = "REPAIR";
	private static final float REPAIR_TURNS = 1f;

	{
		image = ItemSpriteSheet.ARTIFACT_TOOLKIT; // 占位：专属图标审核后再替换
		defaultAction = AC_REPAIR;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_REPAIR);
		return actions;
	}

	@Override
	public String defaultAction() {
		return AC_REPAIR;
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);
		if (AC_REPAIR.equals(action)) {
			repairFirstDamaged(hero);
		}
	}

	/** 投掷落到防御塔/机器人/残骸所在格：修不了则留在原地。 */
	@Override
	protected void onThrow(int cell) {
		Char target = Actor.findChar(cell);
		Hero hero = curUser != null ? curUser : Dungeon.hero;

		//机甲驾驶员·维修：扔到机器人身上直接治疗
		if (target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechPet
				&& hero != null){
			if (repairMech((com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechPet) target, hero)) {
				return;
			}
			if (hero.pos >= 0) Dungeon.level.drop(this, hero.pos);
			return;
		}

		//超级进化 +2：3 个维修套件复活残骸（投出的这个 + 背包 2 个）
		if (target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechWreck
				&& hero != null){
			if (com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechPilotFuncs
					.reviveFromWreck(hero,
							(com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechWreck) target)) {
				return;
			}
			if (hero.pos >= 0) Dungeon.level.drop(this, hero.pos);
			return;
		}

		if (target instanceof Tower && hero != null
				&& EngineerTalentFuncs.repairTowerAmount(hero) > 0) {
			if (repairTower((Tower) target, hero)) {
				return; //cast 已结算回合，这里不再 spend
			}
			//塔满血：不浪费套件，落回脚边
			if (hero.pos >= 0) {
				Dungeon.level.drop(this, hero.pos);
			}
			return;
		}
		super.onThrow(cell);
	}

	/** 维修（机甲）+1：机器人立刻回复 10（+2 后 20）点，并在 5 回合内共回复 15（+2 后 25）点。 */
	public boolean repairMech(com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechPet pet,
							  Hero hero) {
		int level = hero.pointsInTalent(
				com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.EN_MECH_REPAIR);
		if (pet == null || !pet.isAlive() || level <= 0) {
			return false;
		}
		if (pet.HP >= pet.HT) {
			GLog.i(pet.name() + " 生命已满");
			return false;
		}
		int amount = 10 + (level >= 2 ? 10 : 0);
		pet.HP = Math.min(pet.HT, pet.HP + amount);
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff
				.affect(pet, com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechPilotFuncs.MechRepair.class, 5f)
				.setTotal(15 + (level >= 2 ? 10 : 0));
		GLog.p("维修 " + pet.name() + "，恢复 " + amount + " 点生命");
		return true;
	}

	/** 修复指定防御塔；返回是否实际消耗套件。 */
	public boolean repairTower(Tower tower, Hero hero) {
		int amount = EngineerTalentFuncs.repairTowerAmount(hero);
		if (tower == null || amount <= 0 || !tower.isAlive()) {
			return false;
		}
		if (tower.HP >= tower.HT) {
			GLog.i(tower.name() + " 生命已满");
			return false;
		}
		int healed = Math.min(amount, tower.HT - tower.HP);
		tower.HP += healed;
		GLog.p("维修 " + tower.name() + "，恢复 " + healed + " 点生命");
		return true;
	}

	/** 维修背包中第一件耐久未满的净水器。 */
	public boolean repairFirstDamaged(Hero hero) {
		for (Item item : hero.belongings.backpack.items) {
			if (item instanceof WaterPurifier && ((WaterPurifier) item).repair()) {
				GLog.p("净水器已维修（耐久 " + WaterPurifier.MAX_DURABILITY + "）");
				detach(hero.belongings.backpack);
				hero.spendAndNext(REPAIR_TURNS);
				return true;
			}
		}
		GLog.w("背包里没有需要维修的净水器");
		return false;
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
