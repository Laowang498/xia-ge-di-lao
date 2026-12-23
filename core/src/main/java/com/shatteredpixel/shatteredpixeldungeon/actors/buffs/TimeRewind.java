/*
 * 技能3「时间回溯」：把玩家某个装备槽临时替换为「第6层刚下楼时」的装备，持续 8 回合后还原。
 * 完全套用 MorphForm（DM300变身）的「备份→替换→到期还原」范式。
 * 备份 = 当前槽位装备；临时 = 快照装备副本；到期把备份放回原槽位。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class TimeRewind extends Buff {

	public static final int SLOT_WEAPON = 0;
	public static final int SLOT_ARMOR  = 1;

	private int turns = 8;
	private int slot = SLOT_WEAPON;
	private KindOfWeapon backupWeapon;
	private Armor backupArmor;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	/** 机甲/终结者变身的临时默认武器：不能作为回溯快照，也不能被回溯换下。 */
	public static boolean isMechDefaultWeapon( Object item ){
		return item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DM300Launcher
				|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TerminatorDrill;
	}

	/** 该槽位能否执行回溯：类型匹配，且武器槽不涉及机甲默认武器。 */
	public static boolean canRewind( Hero hero, int slot, Object item ){
		if (hero == null || item == null) return false;
		if (slot == SLOT_WEAPON){
			return item instanceof KindOfWeapon
					&& !isMechDefaultWeapon( item )
					&& !isMechDefaultWeapon( hero.belongings == null ? null : hero.belongings.weapon );
		}
		if (slot == SLOT_ARMOR){
			return item instanceof Armor;
		}
		return false;
	}

	/**
	 * 施放。item 必须与 slot 匹配（武器或护甲），且 buff 必须**真正附着成功**才替换装备。
	 *
	 * <p>关键修复（2026-10-19）：负面 buff 遇到"负面效果免疫(70)/净化屏障/词条免疫"时，
	 * {@code Buff.affect} 会返回一个**未附着**的实例（{@code hero.buff(TimeRewind.class) == null}）。
	 * 旧实现不管附着与否都照常替换装备 → 该 buff 永不 tick、永不到期还原 → 武器被永久换走（不再还原）。
	 * 现在：只有 buff 确认已挂在英雄身上才替换。
	 *
	 * @return 是否成功替换（false = 本次技能未生效，调用方不应提示）
	 */
	public static boolean applyTo( Hero hero, int slot, Object item ) {
		if (hero == null || item == null) return false;
		if (hero.buff(TimeRewind.class) != null) return false; // 已生效时不重复
		if (!canRewind( hero, slot, item )) return false;

		Buff.affect( hero, TimeRewind.class );
		TimeRewind r = hero.buff( TimeRewind.class );
		//控制/免疫保护：未真正附着 → 绝不替换装备（否则没有"到期还原"的执行者）
		if (r == null) return false;

		r.slot = slot;
		if (slot == SLOT_WEAPON) {
			r.backupWeapon = hero.belongings.weapon;
			hero.belongings.weapon = (KindOfWeapon) item;
			((KindOfWeapon) item).activate( hero ); //同 MorphForm：换上后激活（法杖充能等）
		} else {
			r.backupArmor = hero.belongings.armor;
			hero.belongings.armor = (Armor) item;
		}
		com.shatteredpixel.shatteredpixeldungeon.items.Item.updateQuickslot();
		return true;
	}

	/**
	 * 若英雄身上仍有回溯状态：立即还原并移除。
	 * 供 BOSS 二阶段回溯（{@code TimeLord.triggerRevive}）、英雄死亡（{@code Hero.die}）等
	 * "必须确保装备回到玩家身上"的路径显式调用（幂等）。
	 */
	public static void restoreIfActive( Hero hero ) {
		if (hero == null) return;
		TimeRewind r = hero.buff( TimeRewind.class );
		if (r == null) return;
		r.detach();   // detach() 内先还原装备、再移除自身
	}

	@Override
	public boolean act() {
		turns--;
		if (turns <= 0) {
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	@Override
	public void detach() {
		restoreEquipment();
		super.detach();
	}

	/** 把临时替换掉的武器/护甲还原回英雄身上（幂等；异常安全）。 */
	private void restoreEquipment() {
		try {
			if (target instanceof Hero) {
				Hero h = (Hero) target;
				if (slot == SLOT_WEAPON) {
					h.belongings.weapon = backupWeapon;
					if (backupWeapon != null) backupWeapon.activate( h ); //还原本体武器（同 MorphForm）
				} else if (slot == SLOT_ARMOR) {
					h.belongings.armor = backupArmor;
					h.updateHT( false );   //护甲改变最大生命加成 → 还原后刷新
				}
				com.shatteredpixel.shatteredpixeldungeon.items.Item.updateQuickslot();
			}
		} catch (Throwable t) {
			com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.reportException( t );
		}
	}

	@Override
	public int icon() {
		return BuffIndicator.PREPARATION;
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( Math.max(0, turns) );
	}

	@Override
	public String name() {
		return Messages.get( this, "name" );
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc" );
	}

	private static final String TURNS = "turns";
	private static final String SLOT = "slot";
	private static final String BACKUP_W = "backup_w";
	private static final String BACKUP_A = "backup_a";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( TURNS, turns );
		bundle.put( SLOT, slot );
		if (backupWeapon != null) bundle.put( BACKUP_W, backupWeapon );
		if (backupArmor != null) bundle.put( BACKUP_A, backupArmor );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		turns = bundle.getInt( TURNS );
		slot = bundle.getInt( SLOT );
		backupWeapon = bundle.contains( BACKUP_W ) ? (KindOfWeapon) bundle.get( BACKUP_W ) : null;
		backupArmor = bundle.contains( BACKUP_A ) ? (Armor) bundle.get( BACKUP_A ) : null;
	}
}