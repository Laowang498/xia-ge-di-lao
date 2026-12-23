/*
 * Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 残破的宗门笔记/破损的宗门秘典 的"延迟1回合重放"。
 * 卷轴效果不落在同一帧重叠：读卷轴当回合正常释放1次，记录待重放卷轴类，
 * 下一回合(下一帧) 由本Buff自动重放一次该卷轴效果，然后消散。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.InventoryScroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMystery;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.SuperScroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfDivination;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfEnchantment;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Reflection;

public class SectNoteReplay extends Buff {

	private Class<? extends Item> pendingScroll = null;

	public void scheduleReplay(Class<? extends Item> cls){
		pendingScroll = cls;
	}

	//创建一个挂到目标上的延迟重放：记录待重放卷轴类，下一回合(1f)自动重放该卷轴效果一次
	public static SectNoteReplay schedule( Char target, Class<? extends Item> cls ){
		SectNoteReplay note = Buff.append( target, SectNoteReplay.class );
		note.pendingScroll = cls;
		note.spend( 1f );
		return note;
	}

	//该卷轴能否被复制/延迟重放：重放发生在 actor 线程，需要玩家选目标或弹窗的卷轴
	//（InventoryScroll 子类，以及预知卷轴、注魔卷轴、变化卷轴、神秘卷轴、超级卷轴）会在 actor 线程
	//构造窗口并测量文字，直接抛 "Text measured from the actor thread!" 把游戏打死，
	//故一律不可复制（这类卷轴不消耗宗门秘典充能，宗门笔记标记保留至下一次）。
	public static boolean replayable( Class<? extends Item> cls ){
		if (cls == null || !Scroll.class.isAssignableFrom( cls )) return false;
		if (InventoryScroll.class.isAssignableFrom( cls )) return false;
		return cls != ScrollOfDivination.class
				&& cls != ScrollOfEnchantment.class
				&& cls != ScrollOfMetamorphosis.class
				&& cls != ScrollOfMystery.class
				&& cls != SuperScroll.class;
	}

	@Override
	public boolean act() {
		//落一次效果：反射重放该卷轴 doRead()，抑制耗时/动画/计数（复制不应再触发自身）
		//（旧存档中可能残留不可重放的待重放项，此处二次兜底：直接跳过，避免读档即崩的死循环）
		if (replayable( pendingScroll ) && target instanceof Hero){
			Scroll copy = (Scroll) Reflection.newInstance( pendingScroll );
			//副本不在背包中，且 actor 线程里 curUser 可能为 null（读档后尚未使用过物品）
			Scroll.setReplayUser( (Hero) target );
			Scroll.suppressReadAnimation = true;
			try {
				copy.doRead();
			} catch (Throwable t) {
				//重放只是额外福利，任何异常都不允许打死 actor 线程（会导致读档即崩的死循环）
				Game.reportException( t );
			} finally {
				Scroll.suppressReadAnimation = false;
			}
		}
		detach();
		return true;
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc");
	}

	private static final String PENDING = "pending_scroll";
	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		if (pendingScroll != null) bundle.put(PENDING, pendingScroll.getName());
	}
	@SuppressWarnings({"unchecked"})
	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains(PENDING)) {
			try {
				Class<?> cls = Class.forName(bundle.getString(PENDING));
				pendingScroll = (Class<? extends Item>) cls;
			} catch (Throwable ignored) {
				pendingScroll = null;
			}
		}
	}
}