/*
 * 虾哥地牢 · 机关师护甲主动技「移动堡垒」。
 *
 * 基础：在英雄相邻空格部署一座跟随英雄移动的堡垒，持续 15 回合，嘲讽周围敌人。
 *       消耗充能 35。
 *
 * T4 词条（2026-11-23 用户确认）：+1 堡垒生命 +50%；+2 嘲讽范围 +1 格且自身减伤 30%；
 * +3 每回合反击 3 格内敌人（层数×3 物理伤害）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MobileFortressAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.PathFinder;

public class MobileFortress extends ArmorAbility {

	{
		baseChargeUse = 35f;
	}

	@Override
	protected void activate( Armor armor, Hero hero, Integer target ) {
		int cell = freeNeighbour( hero );
		if (cell < 0){
			GLog.w( "附近没有可部署堡垒的空位" );
			return;
		}

		armor.charge -= chargeUse( hero );
		Item.updateQuickslot();

		MobileFortressAlly fortress = new MobileFortressAlly();
		fortress.pos = cell;
		fortress.initialize();
		GameScene.add( fortress );
		Dungeon.level.occupyCell( fortress );

		GLog.p( "移动堡垒：展开，持续 " + MobileFortressAlly.DURATION + " 回合" );
	}

	private static int freeNeighbour( Hero hero ){
		for (int n : PathFinder.NEIGHBOURS8){
			int cell = hero.pos + n;
			if (cell < 0 || cell >= Dungeon.level.length()){
				continue;
			}
			if (Dungeon.level.passable[cell] && !Dungeon.level.solid[cell]
					&& !Dungeon.level.pit[cell] && Actor.findChar( cell ) == null){
				return cell;
			}
		}
		return -1;
	}

	@Override
	public boolean availableFor(Hero hero) {
		//2026-11-27：移动堡垒仅建筑学博士可选；机甲驾驶员三选一中替换为新装甲技。
		//旧档已选择移动堡垒的机甲驾驶员不受影响（护甲上已存实例保留可用）。
		return hero == null || hero.subClass != HeroSubClass.ENGINEER_MECHANIC;
	}

	@Override
	public int icon() {
		return HeroIcon.COMBO; // 占位：专属图标审核后替换
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.EN_FORT_HP, Talent.EN_FORT_TAUNT, Talent.EN_FORT_COUNTER, Talent.HEROIC_ENERGY};
	}
}
