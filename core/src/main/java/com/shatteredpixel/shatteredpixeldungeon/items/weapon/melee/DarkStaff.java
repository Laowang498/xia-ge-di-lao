/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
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

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SoulShard;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.DarkWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

/**
 * 黑暗权杖：亡灵术士的初始武器。
 * - 近战：1阶，1~6基础伤害，STR=10；升级时每级伤害上限+1（1~5级额外再+1，6级起恢复每级+1）、每2级伤害下限+1
 * - 远程：内置黑暗魔杖(DarkWand)，施放黑暗粒子飞弹，2~8基础魔法伤害（每级+1下限/+3上限，7级后下限停止成长、上限每级+2）；
 *   初始充能上限3次，每次升级+1（上限8）
 * - 灌注：消耗1个灵魂碎片，下次法杖远程攻击改为发射黑暗激光（穿透+魔法伤害+5~10层诅咒持续12回合，每级下限+1、上限+2；
 *   激光伤害每级+2下限/+4上限，7级后下限停止成长、上限每级+2）
 */
public class DarkStaff extends MeleeWeapon {

	private Wand wand;

	public static final String AC_IMBUE = "IMBUE";
	public static final String AC_ZAP	= "ZAP";

	private static final float STAFF_SCALE_FACTOR = 0.75f;

	{
		image = ItemSpriteSheet.DARK_STAFF;
		hitSound = Assets.Sounds.HIT;
		hitSoundPitch = 1.1f;

		tier = 1;

		defaultAction = AC_ZAP;
		usesTargeting = true;

		unique = true;
		bones = false;
	}

	//本武器不提供决斗家武技：隐藏武技按钮，避免出现 NO TEXT 的无效按钮
	@Override
	public boolean hasDuelistAbility(){
		return false;
	}

	//盘龙决口径：近战+施放法杖魔弹的混合武器，不属于纯近战
	@Override
	public boolean isPureMelee(){
		return false;
	}

	public DarkStaff() {
		wand = null;
	}

	@Override
	public int min(int lvl) {
		//每2级伤害下限+1
		return 1 + lvl / 2;
	}

	@Override
	public int max(int lvl) {
		//每级伤害上限+1；1~5级额外再+1（前期成长更快，6级起恢复每级+1）
		return 6 + lvl + (lvl >= 1 && lvl <= 5 ? 1 : 0);
	}

	public DarkStaff(Wand wand){
		this();
		wand.identify();
		wand.cursed = false;
		this.wand = wand;
		updateWand(false);
		//黑暗权杖基础充能上限取魔杖的初始充能数（DarkWand 为3），每次升级+1，最高8（按用户需求从10下调）
		wand.maxCharges = Math.min(wand.initialCharges(), 8);
		wand.curCharges = wand.maxCharges;
	}

	/** 内嵌魔杖本体（可能为 null）。词条口径需要判定"这支法杖属于哪一类"，故开只读出口。 */
	public Wand getWand() {
		return wand;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions( hero );
		if (wand instanceof DarkWand
				&& !((DarkWand)wand).isLaserCharged()
				&& hero.belongings.getItem(SoulShard.class) != null){
			actions.add( AC_IMBUE );
		}
		if (wand != null && wand.curCharges > 0) {
			actions.add( AC_ZAP );
		}
		return actions;
	}

	@Override
	public String defaultAction() {
		return AC_ZAP;
	}

	@Override
	public void activate( Char ch ) {
		super.activate(ch);
		//词条挑战：外层法杖的「充能上限(32)」需在内嵌魔杖上重算。
		//此刻法杖已进入装备槽，wandCarrier 才能反查成功，故装备时刷新一次。
		if (wand != null) updateWand(false);
		applyWandChargeBuff(ch);
	}

	/** 词条挑战：新增词条后同步内嵌魔杖的充能上限（充能上限词条记在外层法杖上）。 */
	@Override
	public void addAffix( int id, int value ) {
		super.addAffix(id, value);
		if (wand != null) updateWand(false);
	}

	@Override
	public int targetingPos(Hero user, int dst) {
		if (wand != null) {
			return wand.targetingPos(user, dst);
		} else {
			return super.targetingPos(user, dst);
		}
	}

	@Override
	public void execute(Hero hero, String action) {

		super.execute(hero, action);

		if (action.equals(AC_IMBUE)){

			SoulShard shard = hero.belongings.getItem(SoulShard.class);
			if (shard == null){
				GLog.w( Messages.get(this, "imbue_no_shard") );
				return;
			}
			if (!(wand instanceof DarkWand) || ((DarkWand)wand).isLaserCharged()){
				return;
			}
			shard.detach( hero.belongings.backpack );
			((DarkWand)wand).chargeLaser();
			updateQuickslot();
			Sample.INSTANCE.play( Assets.Sounds.CHARGEUP );
			GLog.p( Messages.get(this, "imbue") );

		} else if (action.equals(AC_ZAP)){

			if (wand == null) {
				return;
			}

			if (cursed || hasCurseEnchant()) wand.cursed = true;
			else                             wand.cursed = false;
			wand.execute(hero, AC_ZAP);
		}
	}

	public void gainCharge( float amt ){
		gainCharge(amt, false);
	}

	public void gainCharge( float amt, boolean overcharge ){
		if (wand != null){
			wand.gainCharge(amt, overcharge);
		}
	}

	public void applyWandChargeBuff(Char owner){
		if (wand != null){
			wand.charge(owner, STAFF_SCALE_FACTOR);
		}
	}

	/**
	 * 兜底自愈：持有黑暗法杖时确保充能计时器挂在持有者身上（仅缺失时补挂，幂等）。
	 * 计时器不是 revivePersists buff，复活（Hero.live()）会清掉它；本方法保证"持有即持续充能"的设定。
	 */
	public void ensureWandChargeBuff(Char owner){
		if (wand != null && !wand.isChargingOn(owner)){
			wand.charge(owner, STAFF_SCALE_FACTOR);
		}
	}

	public Class<?extends Wand> wandClass(){
		return wand != null ? wand.getClass() : null;
	}

	@Override
	public Item upgrade(boolean enchant) {
		super.upgrade( enchant );

		updateWand(true);

		return this;
	}

	@Override
	public Item degrade() {
		super.degrade();

		updateWand(false);

		return this;
	}

	public void updateWand(boolean levelled){
		if (wand != null) {
			int curCharges = wand.curCharges;
			//wand.level() 内部 updateLevel() 已按 initialCharges()+level() 计算每级+1（即 3+level）
			wand.level(level());
			//仅需封顶到8（按用户需求从10下调），不再额外+1避免重复叠加
			//词条挑战：充能上限加成不参与封顶，封顶上限放宽 capBonus（否则高等级时会被 8 吃掉）
			wand.maxCharges = Math.min(wand.maxCharges, 8 + wand.affixChargeCapBonus());
			wand.curCharges = Math.min(curCharges + (levelled ? 1 : 0), wand.maxCharges);
			updateQuickslot();
		}
	}

	@Override
	public boolean collect( Bag container ) {
		if (super.collect(container)) {
			if (container.owner != null) {
				applyWandChargeBuff(container.owner);
			}
			return true;
		} else {
			return false;
		}
	}

	@Override
	public void onDetach( ) {
		if (wand != null) wand.stopCharging();
	}

	@Override
	public String status() {
		if (wand == null) return super.status();
		else return wand.status();
	}

	@Override
	public String name() {
		return Messages.get(this, "name");
	}

	@Override
	public String info() {
		String info = super.info();

		if (wand != null){
			info += "\n\n" + Messages.get(this, "has_wand", Messages.get(wand, "name"));
			if ((!cursed && !hasCurseEnchant()) || !cursedKnown)    info += " " + wand.statsDesc();
			else                                                    info += " " + Messages.get(this, "cursed_wand");
		}

		return info;
	}

	private static final String WAND = "wand";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(WAND, wand);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		wand = (Wand) bundle.get(WAND);
		if (wand != null) {
			//重新计算 maxCharges：initialCharges()+level()（即 3+level，每级+1），封顶8
			//修正旧档因 updateWand 曾误多+1 导致 maxCharges 偏高的问题
			wand.maxCharges = Math.min(wand.initialCharges() + level(), 8);
			wand.curCharges = Math.min(wand.curCharges, wand.maxCharges);
		}
	}

	@Override
	public int value() {
		return 0;
	}
}