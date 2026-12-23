/*
 * 虾哥地牢 —— 达克摩斯之剑（祭坛事件物品）
 *
 * 玩家口径（2026-10-29）：
 *  - 占 1 个背包格，拾取后无法丢弃 / 无法存入储物袋 / 无法出售 / 无法装备 / 无法主动使用；
 *  - 剑锋所指即头顶悬剑，持有期间开箱会复制箱子（见 Heap.open）；
 *  - 邪力初始 3/3，可用祛邪卷轴逐点消除，归零时物品与头顶悬剑同时消失；
 *  - 生命值低于 10% 时剑落、受怪物攻击掉血 0.5% 直接剑落：造成 999 点真实伤害（见 DamoclesCurse）。
 *
 * 持久化：evil_power 必须随档（不能只存在内存字段）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DamoclesCurse;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

public class DamoclesSword extends Item {

	/** 邪力上限与初始值 */
	public static final int MAX_EVIL_POWER = 3;

	/** 当前邪力（持久化，键 evil_power） */
	public int evilPower = MAX_EVIL_POWER;

	public DamoclesSword() {
		//复用黑暗之剑一阶图标（不新增图集槽位）
		image = ItemSpriteSheet.DARK_SWORD_FORM1;
		stackable = false;
		levelKnown = true;
		cursedKnown = true;
	}

	/** 背包里是否持有该剑；渲染层与各处判定统一走这里，不做第二份状态。 */
	public static DamoclesSword carriedBy( Hero hero ) {
		if (hero == null || hero.belongings == null) {
			return null;
		}
		return hero.belongings.getItem( DamoclesSword.class );
	}

	/** 邪力 -1；返回是否已归零（归零后由调用方移除物品与 Buff）。 */
	public boolean reduceEvilPower() {
		if (evilPower > 0) {
			evilPower--;
		}
		return evilPower <= 0;
	}

	@Override
	public ArrayList<String> actions( Hero hero ) {
		//不可丢弃 / 不可投掷：不提供任何操作按钮，物品窗只展示信息
		return new ArrayList<>();
	}

	@Override
	public boolean collect( Bag container ) {
		//只允许放在英雄主背包：禁止进入储物袋 / 药水袋等子容器
		if (!(container instanceof Belongings.Backpack)) {
			return false;
		}
		boolean collected = super.collect( container );
		if (collected && Dungeon.hero != null && Dungeon.hero.isAlive()) {
			//拾取即附着诅咒状态（低血剑落 / 受击判定都挂在它上面）
			Buff.affect( Dungeon.hero, DamoclesCurse.class );
		}
		return collected;
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", evilPower, MAX_EVIL_POWER );
	}

	private static final String EVIL_POWER = "evil_power";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( EVIL_POWER, evilPower );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		//旧档缺键 → 默认满邪力
		evilPower = bundle.contains( EVIL_POWER ) ? bundle.getInt( EVIL_POWER ) : MAX_EVIL_POWER;
	}
}
