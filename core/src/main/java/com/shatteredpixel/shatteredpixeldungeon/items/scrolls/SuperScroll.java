/*
 * 超级卷轴（SuperScroll）：
 *  成就「我爱读书」（累积使用 100 个卷轴）解锁后，击杀天狗（第三关 BOSS）20% 概率掉落。
 *
 *  使用（二级窗口，代理范式同神秘卷轴 ScrollOfMystery）：
 *   阅读后弹出卷轴选择窗（普通 12 种 + 异化 12 种），选择其一，
 *   以代理卷轴的执行上下文完整执行其 doRead()（curUser / curItem 必须指向代理实例本身，
 *   否则 InventoryScroll 子类（升级/鉴定/去咒/变化等）的选择回调会因安全检查直接失效）。
 *  所选效果真正结算时（readAnimation）消耗本卷轴 1 件；玩家取消选择则不消耗。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.scrolls;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSuperScroll;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
public class SuperScroll extends Scroll {

	{
		image = ItemSpriteSheet.SUPER_SCROLL;

		stackable = true;
	}

	//发放/掉落时即为已鉴定状态，且不参与原版卷轴 handler 的鉴定体系（本类不在 SCROLL.classes 中）
	@Override
	public boolean isKnown() {
		return true;
	}

	//本类不在卷轴 handler 中，Scroll.reset() 会回落到 KAUNAN 外观，故固定使用自定义图标
	@Override
	public void reset() {
		super.reset();
		image = ItemSpriteSheet.SUPER_SCROLL;
	}

	@Override
	public void doRead() {
		//二级窗口：选择要代理释放的卷轴效果（普通/异化）
		GameScene.show( new WndSuperScroll( this, curUser ) );
	}

	// ---------- 代理执行与消耗（由 WndSuperScroll 调用） ----------

	//待结算的代理卷轴：选中后、效果真正结算前保持；玩家取消选择（无 readAnimation）则不消耗超级卷轴。
	//重放/复制类系统已通过 SectNoteReplay.replayable 排除本卷轴，不会在本卷轴上出现脏状态。
	private static Scroll pendingProxy = null;
	private static SuperScroll pendingOwner = null;

	/**
	 * 以代理卷轴的执行上下文执行其 doRead（与神秘卷轴同范式）。
	 * 消耗时机由 readAnimation 回调 consumeIfPending 统一处理：
	 * 直接卷轴读取即结算；需选目标的卷轴在选中并结算时消耗；取消选择则保留本卷轴。
	 */
	public void castProxy( Hero hero, Scroll proxy ) {
		if (proxy == null) return;
		if (hero == null) hero = Dungeon.hero;
		if (hero == null) return;
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver.blocksBenefit(hero)&&com.shatteredpixel.shatteredpixeldungeon.actors.doorweaver.ConsumableGaze.blocksScroll(proxy)) {
			consumeOne(hero);
			com.shatteredpixel.shatteredpixeldungeon.actors.doorweaver.ConsumableGaze.showBlankScroll(hero);
			return;
		}
		Item.curUser = hero;
		curItem = proxy;
		pendingProxy = proxy;
		pendingOwner = this;
		proxy.doRead();
	}

	/**
	 * 由 Scroll.readAnimation 转发：仅当结算者正是待定的代理卷轴时，消耗超级卷轴本体。
	 */
	public static void consumeIfPending( Scroll proxy ) {
		if (pendingProxy == null || pendingProxy != proxy || pendingOwner == null) {
			return;
		}
		SuperScroll owner = pendingOwner;
		pendingProxy = null;
		pendingOwner = null;
		owner.consumeOne( Dungeon.hero );
	}

	/**
	 * 使用后消耗 1 件（数量−1，减到 0 从背包移除）。
	 * 注意：必须先判数量再 detach——Item.detach() 对 quantity<=0 返回 null 且不做事。
	 */
	public void consumeOne( Hero hero ) {
		if (hero == null) hero = Dungeon.hero;
		if (hero == null) return;

		if (quantity() > 1) {
			quantity( quantity() - 1 );
			updateQuickslot();
		} else {
			detach( hero.belongings.backpack );
		}
	}
}