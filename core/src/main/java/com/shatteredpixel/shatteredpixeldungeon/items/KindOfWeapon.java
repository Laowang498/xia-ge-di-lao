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

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

abstract public class KindOfWeapon extends EquipableItem {

	protected String hitSound = Assets.Sounds.HIT;
	protected float hitSoundPitch = 1f;
	
	@Override
	public void execute(Hero hero, String action) {
		if (hero.subClass == HeroSubClass.CHAMPION && action.equals(AC_EQUIP)){
			usesTargeting = false;
			String primaryName = Messages.titleCase(hero.belongings.weapon != null ? hero.belongings.weapon.trueName() : Messages.get(KindOfWeapon.class, "empty"));
			String secondaryName = Messages.titleCase(hero.belongings.secondWep != null ? hero.belongings.secondWep.trueName() : Messages.get(KindOfWeapon.class, "empty"));
			if (primaryName.length() > 18) primaryName = primaryName.substring(0, 15) + "...";
			if (secondaryName.length() > 18) secondaryName = secondaryName.substring(0, 15) + "...";
			GameScene.show(new WndOptions(
					new ItemSprite(this),
					Messages.titleCase(name()),
					Messages.get(KindOfWeapon.class, "which_equip_msg"),
					Messages.get(KindOfWeapon.class, "which_equip_primary", primaryName),
					Messages.get(KindOfWeapon.class, "which_equip_secondary", secondaryName)
			){
				@Override
				protected void onSelect(int index) {
					super.onSelect(index);
					if (index == 0 || index == 1){
						//In addition to equipping itself, item reassigns itself to the quickslot
						//This is a special case as the item is being removed from inventory, but is staying with the hero.
						int slot = Dungeon.quickslot.getSlot( KindOfWeapon.this );
						slotOfUnequipped = -1;
						if (index == 0) {
							doEquip(hero);
						} else {
							equipSecondary(hero);
						}
						if (slot != -1) {
							Dungeon.quickslot.setSlot( slot, KindOfWeapon.this );
							updateQuickslot();
						//if this item wasn't quickslotted, but the item it is replacing as equipped was
						//then also have the item occupy the unequipped item's quickslot
						} else if (slotOfUnequipped != -1 && defaultAction() != null) {
							Dungeon.quickslot.setSlot( slotOfUnequipped, KindOfWeapon.this );
							updateQuickslot();
						}
					}
				}
			});
		} else {
			super.execute(hero, action);
		}
	}

	@Override
	public boolean isEquipped( Hero hero ) {
		return hero != null && (hero.belongings.weapon() == this || hero.belongings.secondWep() == this);
	}

	private static boolean isSwiftEquipping = false;

	protected float timeToEquip( Hero hero ) {
		return isSwiftEquipping ? 0f : super.timeToEquip(hero);
	}
	
	@Override
	public boolean doEquip( Hero hero ) {
		if (PokemonWeaponPolicy.blocked(getClass())) {
			GLog.w("这件武器自带特殊主动操作，无法在宝可梦模式中装备。");
			return false;
		}

		//变怪物挑战·黑暗骑士兽人：武器被永久替换为黑暗之剑，拒绝装备其它武器（防顶替）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.isActive()
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.currentKind( hero )
					== com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobKind.DARK_KNIGHT_ORC){
			com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w( "黑暗之剑已占据武器槽，无法装备其它武器" );
			return false;
		}

		// 空手道护甲：锁定武器槽期间拒绝装备武器
		if (hero.belongings.armor() instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.MartialRobe){
			GLog.w(Messages.get(KindOfWeapon.class, "weapon_locked"));
			return false;
		}

		// 回归基本功：4~5 阶近战武器拒绝装备（投掷武器、法杖不限）
		if (com.shatteredpixel.shatteredpixeldungeon.Dungeon.hasLegendTalent(
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.BACK_TO_BASICS)
				&& com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.isRestrictedGear(this)) {
			com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w("回归基本功：无法装备 4~5 阶近战武器");
			return false;
		}

		isSwiftEquipping = false;
		if (hero.belongings.contains(this) && hero.hasTalent(Talent.SWIFT_EQUIP)){
			if (hero.buff(Talent.SwiftEquipCooldown.class) == null
					|| hero.buff(Talent.SwiftEquipCooldown.class).hasSecondUse()){
				isSwiftEquipping = true;
			}
		}

		// 15/25% chance
		if (hero.heroClass != HeroClass.CLERIC && hero.hasTalent(Talent.HOLY_INTUITION)
				&& cursed && !cursedKnown
				&& Random.Int(20) < 1 + 2*hero.pointsInTalent(Talent.HOLY_INTUITION)){
			cursedKnown = true;
			GLog.p(Messages.get(this, "curse_detected"));
			return false;
		}

		detachAll( hero.belongings.backpack );
		
		if (hero.belongings.weapon == null || hero.belongings.weapon.doUnequip( hero, true )) {
			
			hero.belongings.weapon = this;
			activate( hero );
			//空手道具·法典：武器入槽即永久销毁
			com.shatteredpixel.shatteredpixeldungeon.items.EmptinessCodex.onWeaponEquipped(hero);
			//传说天赋（2026-11-19）：装备武器时刷新空手道精神/悟心之拳/我独自升级状态
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.KarateSpiritTracker.onWeaponEquipped( hero );
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.MindFistTracker.onWeaponEquipped( hero );
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.SoloLevelingTracker.onWeaponEquipped( hero );
			//词条挑战：生命增幅随换装重算
			hero.updateHT( false );
			Talent.onItemEquipped(hero, this);
			Badges.validateDuelistUnlock();
			updateQuickslot();

			cursedKnown = true;
			if (cursed) {
				equipCursed( hero );
				GLog.n( Messages.get(KindOfWeapon.class, "equip_cursed") );
				//回撤防刷：诅咒武器已握在手中（无法取下），作废回撤记录，禁止用回撤把它脱下来
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.UndoManager.clearForCursedEquip();
			}

			hero.spendAndNext( timeToEquip(hero) );
			if (isSwiftEquipping) {
				GLog.i(Messages.get(this, "swift_equip"));
				if (hero.buff(Talent.SwiftEquipCooldown.class) == null){
					Buff.affect(hero, Talent.SwiftEquipCooldown.class, 19f)
							.secondUse = hero.pointsInTalent(Talent.SWIFT_EQUIP) == 2;
				} else if (hero.buff(Talent.SwiftEquipCooldown.class).hasSecondUse()) {
					hero.buff(Talent.SwiftEquipCooldown.class).secondUse = false;
				}
				isSwiftEquipping = false;
			}
			return true;
			
		} else {
			isSwiftEquipping = false;
			collect( hero.belongings.backpack );
			return false;
		}
	}

	public boolean equipSecondary( Hero hero ){

		// 空手道护甲：锁定武器槽期间拒绝装备副手武器
		if (hero.belongings.armor() instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.MartialRobe){
			GLog.w(Messages.get(KindOfWeapon.class, "weapon_locked"));
			return false;
		}

		isSwiftEquipping = false;
		if (hero.belongings.contains(this) && hero.hasTalent(Talent.SWIFT_EQUIP)){
			if (hero.buff(Talent.SwiftEquipCooldown.class) == null
					|| hero.buff(Talent.SwiftEquipCooldown.class).hasSecondUse()){
				isSwiftEquipping = true;
			}
		}

		detachAll( hero.belongings.backpack );

		if (hero.belongings.secondWep == null || hero.belongings.secondWep.doUnequip( hero, true )) {

			hero.belongings.secondWep = this;
			activate( hero );
			//空手道具·法典：副手武器入槽同样永久销毁
			com.shatteredpixel.shatteredpixeldungeon.items.EmptinessCodex.onWeaponEquipped(hero);
			//传说天赋（2026-11-19）：副手装备同样视为“装备任意武器”
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.KarateSpiritTracker.onWeaponEquipped( hero );
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.MindFistTracker.onWeaponEquipped( hero );
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.SoloLevelingTracker.onWeaponEquipped( hero );
			Talent.onItemEquipped(hero, this);
			Badges.validateDuelistUnlock();
			updateQuickslot();

			cursedKnown = true;
			if (cursed) {
				equipCursed( hero );
				GLog.n( Messages.get(KindOfWeapon.class, "equip_cursed") );
				//回撤防刷：诅咒副手武器已装备（无法取下），作废回撤记录，禁止用回撤把它脱下来
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.UndoManager.clearForCursedEquip();
			}

			hero.spendAndNext( timeToEquip(hero) );
			if (isSwiftEquipping) {
				GLog.i(Messages.get(this, "swift_equip"));
				if (hero.buff(Talent.SwiftEquipCooldown.class) == null){
					Buff.affect(hero, Talent.SwiftEquipCooldown.class, 19f)
							.secondUse = hero.pointsInTalent(Talent.SWIFT_EQUIP) == 2;
				} else if (hero.buff(Talent.SwiftEquipCooldown.class).hasSecondUse()) {
					hero.buff(Talent.SwiftEquipCooldown.class).secondUse = false;
				}
				isSwiftEquipping = false;
			}
			return true;

		} else {
			isSwiftEquipping = false;
			collect( hero.belongings.backpack );
			return false;
		}
	}

	/**
	 * 形态锁定武器（雪原哥布林长矛）的投掷专用脱离：
	 * 只从装备位摘下（不入背包、不落地），交给 Item.cast 的投掷回调接管；
	 * 不改变正常玩家的卸装/丢弃规则。
	 */
	public boolean detachForLockedThrow( Hero hero ){
		if (hero == null || hero.belongings == null){
			return false;
		}
		if (hero.belongings.weapon == this){
			hero.belongings.weapon = null;
		} else if (hero.belongings.secondWep == this){
			hero.belongings.secondWep = null;
		} else {
			return false;
		}
		onDetach();
		Dungeon.quickslot.clearItem( this );
		updateQuickslot();
		hero.updateHT( false );
		return true;
	}

	@Override
	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {

		//变怪物挑战：形态锁定武器槽（黑暗之剑/臻冰之棒/雪原哥布林武器）不可卸下、不可消除
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm
				.isLockedWeaponSlot( hero, this )){
			com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w( name() + "无法卸下" );
			return false;
		}
		//机甲变身的临时武器（DM300 发射器 / 终结者钻头）不可卸下（防经出售/换装脱离形态后被永久保留）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm
				.isTemporaryMorphWeapon( this )){
			com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w( name() + "无法卸下" );
			return false;
		}

		boolean second = hero.belongings.secondWep == this;

		if (second){
			//do this first so that the item can go to a full inventory
			hero.belongings.secondWep = null;
		}

		if (super.doUnequip( hero, collect, single )) {

			if (!second){
				hero.belongings.weapon = null;
			}
			//词条挑战：生命增幅随换装重算
			hero.updateHT( false );
			return true;

		} else {

			if (second){
				hero.belongings.secondWep = this;
			}
			return false;

		}
	}

	public int min(){
		//变怪物挑战·巨钳螃蟹·单手武器：背包无近战武器时装备武器面板最低伤害加成（其它情况 0）
		//传奇天赋·双重麻烦：与背包同款武器成对时提升最小攻击力（面板与实战同源）
		return min(buffedLvl())
				+ com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.crabWeaponPanelBonus( this, true )
				+ (com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
						.doubleTroublePaired( this )
					? com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
						.doubleTroubleBonusMin() : 0);
	}

	public int max(){
		//变怪物挑战·巨钳螃蟹·单手武器：背包无近战武器时装备武器面板最高伤害加成（其它情况 0）
		//传奇天赋·双重麻烦：与背包同款武器成对时提升最大攻击力（面板与实战同源）
		return max(buffedLvl())
				+ com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.crabWeaponPanelBonus( this, false )
				+ (com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
						.doubleTroublePaired( this )
					? com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
						.doubleTroubleBonusMax() : 0);
	}

	abstract public int min(int lvl);
	abstract public int max(int lvl);

	public int damageRoll( Char owner ) {
		int dmgMin = min();
		int dmgMax = max();
		if (owner instanceof Hero){
			//神秘胶囊·红色：只抬/降英雄武器伤害区间的上限（空手不走本方法）
			dmgMax += com.shatteredpixel.shatteredpixeldungeon.actors.hero.CapsuleStats.maxDamageBonus();
			if (dmgMax < dmgMin) dmgMax = dmgMin;
			return Hero.heroDamageIntRange(dmgMin, dmgMax);
		} else {
			return Random.NormalIntRange(dmgMin, dmgMax);
		}
	}
	
	public float accuracyFactor( Char owner, Char target ) {
		return 1f;
	}
	
	public float delayFactor( Char owner ) {
		return 1f;
	}

	public int reachFactor( Char owner ){
		return 1;
	}
	
	public boolean canReach( Char owner, int target){
		return canReach( owner, target, 0 );
	}

	/**
	 * 完整近战攻击距离（亮剑快照与 canReach 判定共用）：
	 * 武器基础 + 强化石【突刺】额外距离 + 词条 + 橡胶手臂/矮人武僧/血斩/骑士等临时加成。
	 * 不含「亮剑」的固定 1 格压制（那段只写在 canReach 里）。
	 */
	public int effectiveReach( Char owner, int extraReach ){
		int reach = reachFactor(owner) + Math.max( 0, extraReach );
		//词条挑战：攻击距离增幅（仅英雄）
		if (owner == Dungeon.hero){
			reach += com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.reachBonus(this);
		}
		//传奇天赋：橡胶手臂（投掷命中后，接下来 2 次近战攻击 +1 距离；投掷武器本身不受益）
		if (owner == Dungeon.hero
				&& !(this instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon)
				&& Dungeon.hasLegendTalent(com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.RUBBER_ARM)){
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.RubberArmBuff ra =
					owner.buff(com.shatteredpixel.shatteredpixeldungeon.actors.legend.RubberArmBuff.class);
			if (ra != null && ra.charges() > 0){
					reach += 1;
				}
			}
			//变怪物挑战·矮人武僧·蓄能拳击+2：下一次近战攻击 +1 攻击距离（命中后消耗）
			if (owner == Dungeon.hero
					&& !(this instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon)
					&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.monkReachBonus( Dungeon.hero ) > 0){
				reach += 1;
			}
			//变怪物挑战·黑暗骑士兽人·血斩：激活后下一次近战攻击 +1/+2 攻击距离（命中后消耗）
			if (owner == Dungeon.hero
					&& !(this instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon)){
				int bloodReach = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.bloodSlashReachBonus( Dungeon.hero );
				if (bloodReach > 0){
					reach += bloodReach;
				}
			}
			//骑士：冲锋/巨大化/英灵提供额外攻击距离
			if (owner == Dungeon.hero
					&& !(this instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon)){
				reach += com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
						.reachBonus(Dungeon.hero);
			}
		//词条挑战·负数模式：攻击距离钳制 ≥1（防负数导致无法攻击/寻路异常）
		if (reach < 1) reach = 1;
		return reach;
	}

	public boolean canReach( Char owner, int target, int extraReach ){
		int reach = effectiveReach( owner, extraReach );
		//传奇天赋·亮剑：攻击距离固定为 1（忽略武器/词条/临时加成）
		if (owner == Dungeon.hero
				&& Dungeon.hasLegendTalent(com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.BRIGHT_SWORD)){
			reach = 1;
		}
		if (Dungeon.level.distance( owner.pos, target ) > reach){
			return false;
		} else {
			boolean[] passable = BArray.not(Dungeon.level.solid, null);
			for (Char ch : Actor.chars()) {
				if (ch != owner) passable[ch.pos] = false;
			}
			
			PathFinder.buildDistanceMap(target, passable, reach);
			
			return PathFinder.distance[owner.pos] <= reach;
		}
	}

	public int defenseFactor( Char owner ) {
		return 0;
	}

	/** 武器格挡投掷：默认 0~defenseFactor；带"最小格挡值"的武器（双节棍系）可覆写。 */
	public int defenseRoll( Char owner ) {
		return Random.NormalIntRange( 0, defenseFactor( owner ) );
	}

	/**
	 * 武器格挡投掷的**下限**（与 defenseRoll 配对）。
	 * 仅供属性页显示「格挡 最小~最大」使用，**不参与任何减伤结算**（结算走 defenseRoll / defenseFactor）。
	 * 默认 0；带"最小格挡值"的武器（双节棍系）覆写。
	 */
	public int defenseRollMin( Char owner ) {
		return 0;
	}
	
	public int proc( Char attacker, Char defender, int damage ) {
		return damage;
	}

	public void hitSound( float pitch ){
		Sample.INSTANCE.play(hitSound, 1, pitch * hitSoundPitch);
	}

	/**
	 * 近战挥击音：英雄发起挥砍瞬间播放（与命中音相互独立）。
	 * 默认无音效，需要专属挥击音的武器可覆写（如长鞭）。
	 */
	public void playAttackSound(){
		//no-op by default
	}
	
}
