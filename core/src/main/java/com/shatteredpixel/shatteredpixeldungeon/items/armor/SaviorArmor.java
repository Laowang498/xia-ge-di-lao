/*
 * 救主之甲（2026-11-03）
 *
 * 2 阶布甲：抵挡 0 ~ 3+2×lvl，力量 12（三角数衰减）。
 * - 隐藏技能（不写入 effect 行）：限一次；穿戴时受到伤害导致血量低于 15% 时，
 *   随机传送（teleportChar）；BOSS 层不触发；触发后 burntOut=true（随存档持久化），
 *   图标切换为暗版 + 描述追加「他现在已经燃尽了」；
 * - 触发传送时 1% 概率在脚下掉落破碎传送石；
 * - 重新充能：破碎传送石落到消逝草格（Level.drop 判定）→ 石头被消逝草卷走（无论成败）；
 *   背包/装备栏有燃尽的救主之甲时 50% 充能成功（图标描述恢复），失败提示「未能重新充能」；
 * - 掉落：所有掉落 2 阶护甲的地方，抽取权重 0.94（相对降 6%）；
 *   紫宝箱开启时 7% 概率额外追加（Heap.open）；
 * - 购买价比同阶原版护甲高 15%（value() = vanillaValue×1.15）；
 *   出售价与同阶原版一致。
 * 开发注释（不入游戏文案）：每级+2最大抵挡值。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.BrokenSuperTeleportStone;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class SaviorArmor extends Armor {

	/** 触发传送时掉落破碎传送石的概率。 */
	public static final float STONE_DROP_CHANCE = 0.01f;
	/** 消逝草充能成功率。 */
	public static final float RECHARGE_CHANCE = 0.5f;

	//是否已燃尽（限一次技能已用）；随存档持久化
	public boolean burntOut = false;

	{
		image = ItemSpriteSheet.SAVIOR_ARMOR;
	}

	public SaviorArmor() {
		super( 2 );
	}

	@Override
	public int DRMax( int lvl ) {
		return 3 + 2 * Math.max( 0, lvl );
	}

	@Override
	public int STRReq( int lvl ) {
		//12；原版三角数衰减
		int req = Math.max( 1, 12 - (int) ((Math.sqrt( 8 * Math.max( 0, lvl ) + 1 ) - 1) / 2) );
		return applyMasteryPotion( req );
	}

	@Override
	public int value() {
		return Math.max( 1, Math.round( vanillaValue() * 1.15f ) );
	}

	/** 燃尽后图标切换为暗版（背包/装备/图鉴均走 image() 动态取图）。 */
	@Override
	public int image() {
		return burntOut ? ItemSpriteSheet.SAVIOR_ARMOR_DARK : ItemSpriteSheet.SAVIOR_ARMOR;
	}

	@Override
	public String info() {
		String info = super.info();
		if (burntOut) {
			info += "\n\n" + Messages.get( this, "burnt_desc" );
		}
		return info;
	}

	//==================== 触发（由 Hero.damage 在真实掉血后调用） ====================

	/**
	 * 受到伤害导致血量低于 15% → 限一次随机传送（BOSS 层不触发）。
	 */
	public static void onHeroDamaged( Hero hero ) {
		if (hero == null || hero.belongings == null || !hero.isAlive()) return;
		if (!(hero.belongings.armor() instanceof SaviorArmor)) return;
		SaviorArmor sa = (SaviorArmor) hero.belongings.armor();
		if (sa.burntOut) return;
		if (hero.HP <= 0) return;
		//血量低于 15% 才触发
		if (hero.HP >= Math.round( hero.HT * 0.15f )) return;
		//BOSS 房不触发（含试炼 BOSS 层）
		if (Dungeon.bossLevel()) return;

		sa.burntOut = true;
		GLog.p( Messages.get( SaviorArmor.class, "triggered" ) );

		//随机传送（被动触发，不额外消耗玩家回合）
		if (ScrollOfTeleportation.teleportChar( hero )) {
			if (hero.sprite != null) {
				CellEmitter.get( hero.pos ).burst( Speck.factory( Speck.WOOL ), 6 );
			}
			//触发传送时 1% 概率掉落破碎传送石
			if (Random.Float() < STONE_DROP_CHANCE) {
				Dungeon.level.drop( new BrokenSuperTeleportStone(), hero.pos ).sprite.drop();
			}
		}
		Item.updateQuickslot();
	}

	//==================== 重新充能（由 Level.drop 判定破碎传送石落点） ====================

	/** 查找背包/装备栏中燃尽的救主之甲；没有返回 null。 */
	private static SaviorArmor findBurntOut( Hero hero ) {
		if (hero.belongings == null) return null;
		if (hero.belongings.armor() instanceof SaviorArmor
				&& ((SaviorArmor) hero.belongings.armor()).burntOut) {
			return (SaviorArmor) hero.belongings.armor();
		}
		return hero.belongings.getItem( SaviorArmor.class );
	}

	/**
	 * 破碎传送石落到消逝草格：石头被消逝草卷走（无论成败）；
	 * 有燃尽的救主之甲 → 50% 充能成功 / 失败提示「未能重新充能」。
	 */
	public static void tryRechargeAt() {
		Hero hero = Dungeon.hero;
		if (hero == null || hero.belongings == null) return;
		SaviorArmor sa = findBurntOut( hero );
		if (sa == null) return;   //无燃尽的甲：石头照样被卷走，不判定

		if (Random.Float() < RECHARGE_CHANCE) {
			sa.burntOut = false;
			GLog.p( Messages.get( SaviorArmor.class, "recharged" ) );
			Item.updateQuickslot();
		} else {
			GLog.w( Messages.get( SaviorArmor.class, "recharge_failed" ) );
		}
	}

	//==================== 持久化 ====================

	private static final String BURNT_OUT = "burnt_out";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( BURNT_OUT, burntOut );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		burntOut = bundle.getBoolean( BURNT_OUT );
	}
}
