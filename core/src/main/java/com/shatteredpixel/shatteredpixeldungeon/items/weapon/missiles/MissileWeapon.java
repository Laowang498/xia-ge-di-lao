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

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Momentum;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PinCushion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RevealedArea;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.AttackPower;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultBossElemental;
import com.shatteredpixel.shatteredpixeldungeon.effects.ThrowAcoustics;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.Affix;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixDurabilityHolder;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.MagicalHolster;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfSharpshooting;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ParchmentScrap;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ShardOfOblivion;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Blasting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Explosive;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Slippery;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Crystal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Draven;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.GhostPiercing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Projecting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.WeakPiercing;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.DravenMark;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.InventoryPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;

abstract public class MissileWeapon extends Weapon implements AffixDurabilityHolder {

	// Char.attack and Hero.hitSound have already handled blocks and legendary replacements.
	@Override
	public void hitSound(float pitch) {
		if (!ThrowAcoustics.hit(this, hitSound, pitch * hitSoundPitch)) {
			super.hitSound(pitch);
		}
	}

	{
		stackable = true;
		quantity = defaultQuantity();
		
		bones = true;

		defaultAction = AC_THROW;
		usesTargeting = true;
	}

	//TODO maybe make this like actor IDs, instead of random? collisions unlikely, but it's messy
	public long setID = new SecureRandom().nextLong();

	//whether or not this instance of the item exists purely to trigger its effect. i.e. no dropping
	public boolean spawnedForEffect = false;

	//================ 多重射击附魔：复制投掷物运行态 ================

	/** 多重射击生成的复制投掷物标记：阻止复制体再次触发多重射击（防递归）。瞬态，不入档。 */
	public transient boolean multiShotCopy = false;

	/** 复制体伤害系数（默认 1；多重射击复制体为 0.3）。瞬态，不入档。 */
	public transient float multiShotDamageScale = 1f;

	/** 复制体攻击特效系数（默认 -1 表示不干预；多重射击复制体为 0.3）。瞬态，不入档。 */
	public transient float multiShotProcScale = -1f;

	/** 多重射击的索敌半径（格）。默认 1；炸弹弩投射物覆写为 2。 */
	public int multiShotRadius(){
		return 1;
	}

	//变怪物挑战·雪原哥布林·穿透（天赋）：本次命中是否为"天赋穿透的后续目标"（伤害按 0.7/0.8 衰减）
	//瞬态标记，不入档（整次投掷内即时置位/清零，见 pierceThrough）
	public transient boolean talentPierceFollowup = false;

	//弱效穿透（投掷物专属附魔）：穿透链中后续敌人的伤害衰减序号（1=×0.8，2=×0.6，3=×0.4）
	//瞬态计数，不入档（整次投掷内即时递增/清零，见 pierceAlong）
	public transient int enchPierceFollowupIndex = 0;

	/** 狙击守卫「穿墙」：本次实际投出的落点是否走了穿墙放行（瞬态，用于只在真正穿墙时扣次数）。
	 *  注意：投掷时会 detach → split(1) 生成新的投掷实例，`split` 必须把本字段带到子实例。 */
	public transient int sniperWallCell = -1;
	
	protected boolean sticky = true;
	
	public static final float MAX_DURABILITY = 100;
	protected float durability = maxDurability();

	//================ 词条挑战：投掷物额外耐久 ================

	/** 词条加成后的额外耐久上限（随物品入档）。 */
	protected int affixDurability = 0;

	/** 该投掷物的实际耐久上限（基础 100 + 词条加成）。 */
	public float maxDurability(){
		return MAX_DURABILITY + affixDurability;
	}

	/** 指定真实等级下的耐久上限（默认不随等级成长；上限成长型投掷物如竹矛/小投斧/开天双刃巨斧覆写，供升级预览精确显示）。 */
	public float maxDurability( int trueLvl ){
		return maxDurability();
	}

	/**
	 * 把耐久加成设为 target，并同步当前耐久（幂等）。
	 * 加词条的路径有 5 处（生成掷点 / 巨魔锻造师 / 传奇天赋 forceAffixes / 新华字典 / 万能词典），
	 * 以前靠各调用点自己补一刀 extendDurabilityByAffix，漏一处就是「词条在、耐久没涨」，
	 * 所以加成值统一从词条表推导（见 addAffix），这里只负责补足/收回当前耐久的差值。
	 */
	private void applyDurabilityAffix( int target ){
		target = Math.max( 0, target );
		int delta = target - affixDurability;
		if (delta == 0) return;
		affixDurability = target;
		//上限涨了 → 当前耐久同步补上（剩余次数一起涨）；上限跌了 → 只削掉超出新上限的部分
		if (delta > 0){
			durability = Math.min( maxDurability(), durability + delta );
		} else {
			durability = Math.min( durability, maxDurability() );
		}
	}

	/** 按词条表里的「投掷物额外耐久(16)」重算加成（幂等，重复调用不叠加）。 */
	private void syncDurabilityAffix(){
		int target = 0;
		if (hasAffixes()){
			for (int[] a : affixes()){
				if (a[0] == Affix.THROW_DURABILITY.id() && a[1] > 0) target = Math.max( target, a[1] );
			}
		}
		applyDurabilityAffix( target );
	}

	/** 任何路径加词条都走这里，投掷物额外耐久自动同步（不再依赖调用点记得补一刀）。 */
	@Override
	public void addAffix( int id, int value ){
		super.addAffix( id, value );
		if (id == Affix.THROW_DURABILITY.id()) syncDurabilityAffix();
	}

	/** 词条挑战：附加额外耐久（上限 +amount，当前耐久同步补上）。重复调用不会叠加。 */
	@Override
	public void extendDurabilityByAffix( int amount ){
		if (amount <= 0) return;
		syncDurabilityAffix();
	}

	/** 词条重掷：耐久加成直接设为 bonus（补足或收回差值，避免"显示变小、实际仍是大值"）。 */
	@Override
	public void setDurabilityAffixBonus( int bonus ){
		applyDurabilityAffix( bonus );
	}

	/** 当前词条耐久加成值。 */
	@Override
	public int durabilityAffixBonus(){
		return affixDurability;
	}
	protected float baseUses = 8;
	
	public boolean holster;
	
	//used to reduce durability from the source weapon stack, rather than the one being thrown.
	public MissileWeapon parent;
	
	public int tier;

	protected int usesToID(){
		return 10; //half of a melee weapon
	}
	
	@Override
	public int min() {
		if (Dungeon.hero != null){
			return Math.max(0, min(buffedLvl() + RingOfSharpshooting.levelDamageBonus(Dungeon.hero)));
		} else {
			return Math.max(0 , min( buffedLvl() ));
		}
	}
	
	@Override
	public int min(int lvl) {
		return  2 * tier +                      //base
				lvl;                            //level scaling
	}
	
	@Override
	public int max() {
		if (Dungeon.hero != null){
			return Math.max(0, max( buffedLvl() + RingOfSharpshooting.levelDamageBonus(Dungeon.hero) ));
		} else {
			return Math.max(0 , max( buffedLvl() ));
		}
	}
	
	@Override
	public int max(int lvl) {
		return  5 * tier +                      //base
				tier*lvl;                       //level scaling
	}
	
	public int STRReq(int lvl){
		int req = STRReq(tier, lvl) - 1; //1 less str than normal for their tier
		if (masteryPotionBonus){
			req -= 2;
		}
		return req;
	}

	//use the parent item if this has been thrown from a parent
	public int buffedLvl(){
		if (parent != null) {
			return parent.buffedLvl();
		} else {
			return super.buffedLvl();
		}
	}

	public Item upgrade( boolean enchant ) {
		if (!bundleRestoring) {
			durability = maxDurability();
			extraThrownLeft = false;
			quantity = defaultQuantity();
			if (Dungeon.hero != null){
				Buff.affect(Dungeon.hero, UpgradedSetTracker.class).levelThresholds.put(setID, trueLevel()+1);
			}
		}
		//thrown weapons don't get curse weakened
		boolean wasCursed = cursed;
		super.upgrade( enchant );
		if (wasCursed && hasCurseEnchant()){
			cursed = wasCursed;
		}
		return this;
	}
	
	@Override
	public Item upgrade() {
		if (!bundleRestoring) {
			durability = maxDurability();
			extraThrownLeft = false;
			quantity = defaultQuantity();
			if (Dungeon.hero != null){
				Buff.affect(Dungeon.hero, UpgradedSetTracker.class).levelThresholds.put(setID, trueLevel()+1);
			}
		}
		return super.upgrade();
	}

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		actions.remove( AC_EQUIP );
		return actions;
	}
	
	@Override
	public boolean collect(Bag container) {
		if (container instanceof MagicalHolster) holster = true;
		return super.collect(container);
	}

	public boolean isSimilar( Item item ) {
		return trueLevel() == item.trueLevel() && getClass() == item.getClass() && setID == (((MissileWeapon) item).setID);
	}
	
	@Override
	public int throwPos(Hero user, int dst) {

		//每次重新计算落点都先清掉上一次的穿墙标记（避免预览/取消后残留旧落点）
		sniperWallCell = -1;

		//狙击守卫·穿墙：本场剩余次数内无视距离与墙体，直接落点。
		//这里只放行落点、不扣次数（targetingPos 预览也会调用本方法），真正消耗在 onThrow。
		//仅对“瞄准敌人”的投掷物预初始化计数器（弓/箭不算），避免空投/预览白白消耗。
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
				.isSniperThrownItem( this )
				&& user != null
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.isSniperForm( user )
				&& Actor.findChar( dst ) != null){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.ensureSniperCombat( user );
			if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.hasSniperWall( user )){
				sniperWallCell = dst;
				return dst;
			}
		}

		int projecting = 0;
		if (hasEnchant(Projecting.class, user)){
			projecting += 4;
		}
		if ((!(this instanceof SpiritBow.SpiritArrow) && Random.Int(3) < user.pointsInTalent(Talent.SHARED_ENCHANTMENT))){
			SpiritBow bow = Dungeon.hero.belongings.getItem(SpiritBow.class);
			if (bow != null && bow.hasEnchant(Projecting.class, user)) {
				projecting += 4;
			}
		}

		if (projecting > 0
				&& (Dungeon.level.passable[dst] || Dungeon.level.avoid[dst] || Actor.findChar(dst) != null)
				&& Dungeon.level.distance(user.pos, dst) <= Math.round(projecting * Enchantment.genericProcChanceMultiplier(user))){
			return dst;
		}

		//幽灵穿透（投掷物专属附魔）：落点有敌对单位时无视墙体/视线直接放行（最远 8 格）
		if (hasEnchant( GhostPiercing.class, user )
				&& dst != user.pos){
			Char ghostTarget = Actor.findChar( dst );
			if (ghostTarget != null && ghostTarget != user
					&& ghostTarget.alignment == Char.Alignment.ENEMY
					&& Dungeon.level.distance( user.pos, dst ) <= 8){
				return dst;
			}
		}

		return super.throwPos(user, dst);
	}

	@Override
	public float accuracyFactor(Char owner, Char target) {
		float accFactor = super.accuracyFactor(owner, target);

		accFactor *= adjacentAccFactor(owner, target);

		//变怪物挑战·骷髅（2026-10-15）：
		//① 德莱文武装 → 本次飞斧必定命中（精准乘一个极大值）；
		//② 骷髅弓箭手+1 → 投掷类武器 +15% 精准。
		if (owner == Dungeon.hero && com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.isActive()
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.currentKind( (Hero) owner )
						== com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobKind.SKELETON){
			if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
					.dravenArmed( Dungeon.hero )){
				return accFactor * 1000f;
			}
			accFactor *= com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
					.skeletonArcherAccuracyMul( Dungeon.hero );
		}

		//狙击守卫（2026-10-25）：被动投掷精准 +50%；狙击镜调试未命中补偿（+50%/必定命中）
		//仅投掷物生效（弓/箭不算）
		if (owner == Dungeon.hero
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.isSniperThrownItem( this )){
			accFactor *= com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
					.sniperAccuracyMultiplier( (Hero) owner );
		}

		//猎人皮甲（2026-11-18）：投掷物精准 +8%
		if (owner == Dungeon.hero && Dungeon.hero.belongings != null
				&& Dungeon.hero.belongings.armor() instanceof
						com.shatteredpixel.shatteredpixeldungeon.items.armor.HunterLeatherArmor){
			accFactor *= com.shatteredpixel.shatteredpixeldungeon.items.armor.HunterLeatherArmor.ACCURACY_MULT;
		}

		return accFactor;
	}

	protected float adjacentAccFactor(Char owner, Char target){
		if (Dungeon.level.adjacent( owner.pos, target.pos )) {
			if (owner instanceof Hero){
				//强化石·女猎手方向2【艺术家】：抵进射击被替换为「狙击」，原版近距精准不再生效
				if (com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs
						.isArtist( (Hero) owner )){
					return 0.5f;
				}
				return (0.5f + 0.25f*((Hero) owner).pointsInTalent(Talent.POINT_BLANK));
			} else {
				return 0.5f;
			}
		} else {
			return 1.5f;
		}
	}

	/**
	 * 该投掷武器使用时是否会破除使用者的隐身状态（默认会）。
	 * 忍者飞刀覆写为 false（悄无声息地猎杀，不破隐）。
	 */
	public boolean breaksInvisibility(){
		return true;
	}

	@Override
	public void doThrow(Hero hero) {
		parent = null; //reset parent before throwing, just in case
		if (((levelKnown && level() > 0) || hasGoodEnchant() || masteryPotionBonus || enchantHardened)
				&& !extraThrownLeft && quantity() == 1 && durabilityLeft() <= durabilityPerUse()){
			GameScene.show(new WndOptions(new ItemSprite(this), Messages.titleCase(title()),
					Messages.get(MissileWeapon.class, "break_upgraded_warn_desc"),
					Messages.get(MissileWeapon.class, "break_upgraded_warn_yes"),
					Messages.get(MissileWeapon.class, "break_upgraded_warn_no")){
				@Override
				protected void onSelect(int index) {
					if (index == 0){
						MissileWeapon.super.doThrow(hero);
					} else {
						QuickSlotButton.cancel();
						InventoryPane.cancelTargeting();
					}
				}

				@Override
				public void onBackPressed() {
					super.onBackPressed();
					QuickSlotButton.cancel();
					InventoryPane.cancelTargeting();
				}
			});

		} else {
			super.doThrow(hero);
		}
	}

	@Override
	protected void onThrow( int cell ) {
		Char enemy = Actor.findChar( cell );
		//狙击守卫：仅投掷物参与（弓/箭不算）
		Hero sniperHero = (curUser instanceof Hero
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.isSniperThrownItem( this )) ? (Hero) curUser : null;
		//狙击守卫·穿墙：只有本次投出的落点确实走了穿墙放行才消耗 1 次
		//（预览不消耗；投空地且未走穿墙也不消耗）
		boolean usedSniperWall = sniperHero != null && enemy != null && sniperWallCell == cell;
		sniperWallCell = -1;
		if (usedSniperWall){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.consumeSniperWall( sniperHero );
		}
		if (enemy == null || enemy == curUser) {
			parent = null;

			//metamorphed seer shot logic
			if (curUser.hasTalent(Talent.SEER_SHOT)
					&& curUser.heroClass != HeroClass.HUNTRESS
					&& curUser.buff(Talent.SeerShotCooldown.class) == null){
				if (Actor.findChar(cell) == null) {
					RevealedArea a = Buff.affect(curUser, RevealedArea.class, 5 * curUser.pointsInTalent(Talent.SEER_SHOT));
					a.depth = Dungeon.depth;
					a.pos = cell;
					Buff.affect(curUser, Talent.SeerShotCooldown.class, 20f);
				}
			}

			//观察者模式·超级AI·盗贼（2026-10-31）：飞刀/飞镖掷空也直接回背包（不落地、不耗耐久）
			boolean superAIReturned = !spawnedForEffect
					&& com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.superAIRogueReturn( curUser, this )
					&& collect();
			if (superAIReturned){
				//已回背包：跳过落地
			} else if (!spawnedForEffect) super.onThrow( cell );
			//变怪物挑战·雪原哥布林（长矛）·有备无患：掷向空地也算"扔出"，同样触发复制装备
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.onHeroSpearThrown( curUser, this );
			//狙击守卫：投空地不消耗未命中补偿；清除本次免费首投激活标记
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
					.onSniperThrowResolved( sniperHero, false );
		} else {
			//狙击守卫·AWM +2：本次投掷前累计暴击层数
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
					.onSniperThrowUsed( sniperHero );
			//多重射击复制体：本次投掷的攻击特效按 30% 结算（只包裹本次 shoot，结束后恢复）
			boolean hit;
			float prevProcScale = curUser.attackProcScale;
			if (multiShotProcScale >= 0f) curUser.attackProcScale = multiShotProcScale;
			try {
				hit = curUser.shoot( enemy, this );
			} finally {
				if (multiShotProcScale >= 0f) curUser.attackProcScale = prevProcScale;
			}
			//狙击守卫：先结算“上一次未命中补偿”的消耗与免费首投激活标记，
			//再根据本次是否命中决定是否写入新的补偿（顺序不能反，否则未命中补偿会被立刻清掉）。
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
					.onSniperThrowResolved( sniperHero, true );
			if (!hit) {
				rangedMiss( cell );
				//狙击守卫·狙击镜调试：未命中 → 下次 +50% / 必定命中
				com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.onSniperThrownMiss( sniperHero );
			} else {
				//变怪物挑战·雪原哥布林（长矛）·长矛投掷 +2：命中附加残废 3 回合
				com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.onHeroSpearThrowHit( curUser, enemy );
				//狙击守卫·AWM +1：投掷击杀刷新穿墙（统一在 Char.attack 结算，覆盖穿透击杀）
				//词条挑战：穿透——命中首个目标后沿直线继续结算后续敌对目标（整次投掷只扣 1 次耐久）
				pierceThrough( cell );
				rangedHit( enemy, cell );
				//多重射击附魔：主投掷命中主目标后，对半径内其他敌对单位发射 30% 复制投掷物
				//复制体 multiShotCopy=true，内部不会再次触发，杜绝递归
				if (!multiShotCopy){
					com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.MultiShot
							.tryTrigger( curUser, this, cell );
				}

			}
			//变怪物挑战·雪原哥布林（长矛）·有备无患：扔出长矛时复制并装备
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.onHeroSpearThrown( curUser, this );
		}
	}

	/**
	 * 穿透链入口（词条挑战：穿透 + 弱效穿透投掷物专属附魔 共用）。
	 * 词条穿透次数（无额外衰减）优先结算，弱效穿透次数（+3，后续每个敌人伤害衰竭 20%）其后结算；
	 * 两种来源共享同一条直线链，同一个敌人不会被重复命中。
	 */
	protected void pierceThrough( int firstCell ){
		if (curUser == null || curUser != Dungeon.hero) return;
		int affixHits = AffixStats.pierceCount( this );
		//武器固有穿透（竹矛：25%概率穿透1个敌人），与词条穿透共用同一链路
		if (affixHits <= 0) affixHits = intrinsicPierceCount();
		int enchHits = hasEnchant( WeakPiercing.class, curUser ) ? 3 : 0;
		pierceAlong( firstCell, affixHits, enchHits );
	}

	/**
	 * 穿透链（词条穿透 + 弱效穿透共享）：命中首个目标后，沿投掷方向直线继续前进，
	 * 对路径上的敌对单位逐一结算完整命中；沿途被墙体/关闭的门阻挡即停止（深渊/水面可飞越）；
	 * 只命中 ENEMY 阵营，跳过使用者自身、友军/中立与"未发现的被动单位"（同黑暗激光的保护规则）。
	 * @param affixHits 词条穿透次数（无额外衰减；天赋穿透的后续目标衰减沿用 talentPierceFollowup）
	 * @param enchHits  弱效穿透次数（每个后续敌人伤害衰竭 20%，×0.8/×0.6/×0.4）
	 * 注意：整次投掷只扣 1 次耐久（rangedHit 仅对首个目标调用一次）。
	 */
	private void pierceAlong( int firstCell, int affixHits, int enchHits ){
		if (curUser == null || curUser != Dungeon.hero) return;
		if (affixHits <= 0 && enchHits <= 0) return;

		//全路径弹道（不撞停）：从使用者到目标并自动延伸至地图边缘
		Ballistica ball = new Ballistica( curUser.pos, firstCell, Ballistica.WONT_STOP );
		int startIdx = ball.path.indexOf( firstCell );
		if (startIdx < 0) return;

		int affixLeft = affixHits;
		int enchLeft = enchHits;
		for (int i = startIdx + 1; i < ball.path.size() && (affixLeft + enchLeft) > 0; i++){
			int c = ball.path.get( i );
			if (c < 0 || c >= Dungeon.level.length()) break;

			Char ch = Actor.findChar( c );
			//无单位 且 不可通行（墙体/关闭的门）→ 被阻挡停止；深渊/水面（avoid）可飞越
			if (ch == null && !Dungeon.level.passable[c] && !Dungeon.level.avoid[c]) break;

			if (ch == null || ch == curUser) continue;
			if (ch.alignment != Char.Alignment.ENEMY) continue;
			//未发现的被动单位（如事件NPC）不受穿透误伤
			if (ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob){
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m =
						(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) ch;
				if (m.state == m.PASSIVE && !(Dungeon.level.mapped[c] || Dungeon.level.visited[c])) continue;
			}
			if (!ch.isAlive()) continue;

			//完整命中链路（命中判定 + 命中特效/附伤/暴击各自独立结算）
			if (affixLeft > 0){
				//词条穿透：无额外衰减
				//变怪物挑战·雪原哥布林（长矛）·穿透：天赋穿透的**后续**目标伤害衰减（0.7/0.8）
				talentPierceFollowup = true;
				((Hero) curUser).shoot( ch, this );
				talentPierceFollowup = false;
				affixLeft--;
			} else {
				//弱效穿透：每个后续敌人伤害衰竭 20%（×0.8/×0.6/×0.4，在 damageRoll 中应用）
				enchPierceFollowupIndex++;
				((Hero) curUser).shoot( ch, this );
				enchLeft--;
			}
		}
		enchPierceFollowupIndex = 0;
	}

	/**
	 * 武器固有穿透数（区别于词条穿透）：默认无。
	 * 竹矛：每次投掷25%概率穿透1个敌人（对后续目标伤害×0.8，见 damageRoll）。
	 * 具备固有穿透的武器同词条口径：持盾怪无法格挡（ShieldPool.missilePierceCapable）。
	 */
	protected int intrinsicPierceCount() {
		return 0;
	}

	@Override
	public int proc(Char attacker, Char defender, int damage) {
		if (attacker == Dungeon.hero && Random.Int(3) < Dungeon.hero.pointsInTalent(Talent.SHARED_ENCHANTMENT)){
			SpiritBow bow = Dungeon.hero.belongings.getItem(SpiritBow.class);
			if (bow != null && bow.enchantment != null && Dungeon.hero.buff(MagicImmune.class) == null) {
				if (bow.enchantment instanceof Crystal){
					//crystal specifically needs to proc on the bow, but it's just based on dmg so it doesn't really matter
					damage = bow.enchantment.proc(bow, attacker, defender, damage);
				} else {
					damage = bow.enchantment.proc(this, attacker, defender, damage);
				}
			}
		}

		//投掷健将（狂热信徒共有T3）：投掷命中计数
		if (attacker == Dungeon.hero && Dungeon.hero.heroClass == HeroClass.ZEALOT){
			com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.onThrowHit(Dungeon.hero);
			int armorPen = com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.throwMasterArmorPen(Dungeon.hero);
			if (armorPen > 0){
				damage += armorPen;
			}
			//引爆（豪火球之术T4）：投掷命中立即结算目标身上的灼烧
			com.shatteredpixel.shatteredpixeldungeon.actors.zealot.FireballFuncs.onThrowHitDetonate(Dungeon.hero, defender);
		}

		//超级饰品·阎魔之心：投掷命中沿英雄到目标的路径点火
		if (attacker == Dungeon.hero
				&& com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem.installed(
						com.shatteredpixel.shatteredpixeldungeon.items.trinkets.EnmaHeart.class)) {
			com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketHooks.EnmaHeartFire
					.tryRangedFire((Hero) attacker, defender);
		}

		if ((cursed || hasCurseEnchant()) && !cursedKnown){
			GLog.n(Messages.get(this, "curse_discover"));
		}
		cursedKnown = true;
		if (parent != null) parent.cursedKnown = true;

		//instant ID with the right talent
		if (attacker == Dungeon.hero && Dungeon.hero.pointsInTalent(Talent.SURVIVALISTS_INTUITION) == 2){
			usesLeftToID = Math.min(usesLeftToID, 0);
			availableUsesToID =  Math.max(usesLeftToID, 0);
		}

		//变怪物挑战·骷髅（2026-10-15）：
		//① 骷髅弓箭手+2：投掷命中额外造成 1~5 点物理伤害（可暴击）；
		//② 德莱文：武装状态下本次飞斧额外 +50% 伤害（消耗在其后的 rangedHit/rangedMiss）。
		if (attacker == Dungeon.hero
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.isActive()
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.currentKind( Dungeon.hero )
						== com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobKind.SKELETON){
			damage += com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
					.skeletonArcherExtraHit( Dungeon.hero, defender );
			if (this instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Tomahawk
					&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
							.dravenArmed( Dungeon.hero )){
				damage = Math.round( damage * 1.5f );
			}
		}

		int result = super.proc(attacker, defender, damage);

		//handle ID progress over parent/child
		if (parent != null && parent.usesLeftToID > usesLeftToID){
			float diff = parent.usesLeftToID - usesLeftToID;
			parent.usesLeftToID -= diff;
			parent.availableUsesToID -= diff;
			if (usesLeftToID <= 0) {
				if (ShardOfOblivion.passiveIDDisabled()){
					parent.setIDReady();
				} else {
					parent.identify();
				}
			}
		} else if (parent != null && isIdentified() && !parent.isIdentified()){
			parent.identify();
		}

		if (attacker == Dungeon.hero && !isIdentified() && ShardOfOblivion.passiveIDDisabled()){
			Buff.prolong(Dungeon.hero, ShardOfOblivion.ThrownUseTracker.class, 50f);
		}

		return result;
	}

	@Override
	public Item virtual() {
		Item item = super.virtual();

		((MissileWeapon)item).setID = setID;

		return item;
	}

	public int defaultQuantity(){
		return 3;
	}

	//mainly used to track warnings relating to throwing the last upgraded one, not super accurate
	public boolean extraThrownLeft = false;

	@SuppressWarnings({"unchecked"})
	@Override
	public Item random() {
		//+0: 75% (3/4)
		//+1: 20% (4/20)
		//+2: 5%  (1/20)
		int n = 0;
		if (Random.Int(4) == 0) {
			n++;
			if (Random.Int(5) == 0) {
				n++;
			}
		}
		level(n);

		//we use a separate RNG here so that variance due to things like parchment scrap
		//does not affect levelgen
		Random.pushGenerator(Random.Long());

			//30% chance to be cursed
			//10% chance to be enchanted
			float effectRoll = Random.Float();
			//观察者模式设定（2026-10-07）：出现的物品都不带诅咒 —— 跳过随机诅咒掷点，附魔掷点照旧
			if (!SpectatorMode.active && effectRoll < 0.3f * ParchmentScrap.curseChanceMultiplier()) {
				//投掷物随机诅咒：50% 概率从投掷物专属诅咒池抽（爆破/滑溜），否则走通用诅咒池
				enchant(Enchantment.randomThrownCurse(this));
				cursed = true;
			} else if (effectRoll >= 1f - (0.1f * ParchmentScrap.enchantChanceMultiplier())){
				//投掷物随机附魔：50% 概率从投掷物专属附魔池抽（幽灵穿透/弱效穿透/德莱文），否则走通用池
				enchant(Enchantment.randomThrown(this));
			}

		Random.popGenerator();

		return this;
	}

	public String status() {
		//show quantity even when it is 1
		return Integer.toString( quantity );
	}

	/**
	 * 投掷前的统一拦截（巨手机器人擒抱 / 滑溜诅咒）。
	 * @return true 表示本次投掷已被拦截，调用方应直接返回、不再继续投掷。
	 */
	protected boolean preCastGuards( final Hero user, final int dst ) {
		//巨手机器人擒抱：被抓住时无法投掷
		if (user.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GiantHandGrab.class) != null) {
			com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w("你被巨手机器人抓住，无法投掷！");
			return true;
		}
		//滑溜诅咒（投掷物专属）：25% 概率手滑，投掷物未掷出、直接掉落在英雄脚下（回合照常消耗）
		//（弹道动画前拦截；SpiritArrow 有自己的滑溜判定，这里排除防双判；连发投掷不触发，避免破坏连发）
		if (!(this instanceof SpiritBow.SpiritArrow)
				&& !castNoTurnSpend
				&& user == Dungeon.hero && !spawnedForEffect
				&& hasEnchant( Slippery.class, user )
				&& Random.Float() < 0.25f){
			Item dropped = detach( user.belongings.backpack );
			if (dropped != null){
				Dungeon.level.drop( dropped, user.pos ).sprite.drop();
			}
			user.sprite.zap( user.pos );
			user.busy();
			throwSound();
			GLog.n( Messages.get( MissileWeapon.class, "slippery_drop" ) );
			user.spendAndNext( castDelay( user, dst ) );
			return true;
		}
		return false;
	}

	@Override
	public void cast( final Hero user, final int dst ) {
		if (preCastGuards( user, dst )) return;
		super.cast( user, dst );
	}

	@Override
	public float castDelay(Char user, int cell) {
		//德莱文附魔：踩标记触发的自动再投不消耗回合（免费投掷标记即时消费）
		if (user == Dungeon.hero && DravenMark.consumeFreeThrow()){
			return 0f;
		}

		//狙击守卫·大人时代变了：本场首次使用投掷物不消耗回合
		//（2026-10-25 合并重复方法：原文件里同时存在两处 castDelay 定义，编译直接报错；
		//  这里把狙击守卫分支并入既有的骷髅形态分支，两个功能都保留。）
		Char aimTarget = Actor.findChar( cell );
		if (user instanceof Hero
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.isSniperThrownItem( this )
				&& aimTarget != null && aimTarget != user
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.consumeSniperFreeThrow( (Hero) user )){
			return 0f;
		}

		//变怪物挑战·骷髅（2026-10-15）：
		//① 德莱文武装：本次飞斧不消耗回合；
		//② 急速转移+2：拾取后「下回合扔出投掷武器不消耗回合」。
		if (user == Dungeon.hero && com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.isActive()
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.currentKind( (Hero) user )
						== com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobKind.SKELETON){
			if (this instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Tomahawk
					&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
							.dravenArmed( Dungeon.hero )){
				return 0f;
			}
			if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
					.consumeSwiftFreeThrow( Dungeon.hero )){
				return 0f;
			}
		}
		if (Actor.findChar(cell) != null && Actor.findChar(cell) != user){
			//困惑之眼：投掷（攻击）同样按状态强制攻速（效果结束后恢复正常值）
			float d = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ConfusionEye
					.forcedDelay( user, delayFactor( user ) );
			//与 Hero.attackDelay() 末尾链保持一致：速度税 → 女猎手艺术家「4的艺术」攻速锁1
			//（此前直接返回 delayFactor 会绕过 Hero.attackDelay 的钳制，艺术家攻速锁失效）
			if (user instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero){
				com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero =
						(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) user;
				d = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CthulhuSpeedTax.modifyDelay( hero, d );
				d = com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs.artistFixedDelay( hero, d );
				//机关师专精：攻速上限 300%（与 Hero.applyAttackDelayChain 末端同源）
				d = com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero
						.clampSubclassAttackSpeedCap( hero, delayFactor( user ), d );
			}
			return com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver.attackCap(user,d);
		} else {
			return super.castDelay(user, cell);
		}
	}
	
	protected void rangedHit( Char enemy, int cell ){
		//德莱文附魔：斧类投掷物命中敌人时，在英雄附近 1 格生成绿色标记（持续 2 回合，上限 3 格）
		if (!spawnedForEffect && curUser == Dungeon.hero
				&& ThrownAxeFuncs.isAxeThrown( this )
				&& hasEnchant( Draven.class, curUser )){
			DravenMark.spawnNear( (Hero) curUser );
		}
		//爆破诅咒（投掷物专属）：15% 概率投掷物命中后直接消失（不回收、不卡肉、不落地）
		if (!spawnedForEffect && curUser == Dungeon.hero
				&& hasEnchant( Blasting.class, curUser )
				&& Random.Float() < 0.15f){
			GLog.n( Messages.get( MissileWeapon.class, "blasting_vanish" ) );
			return;
		}
		//观察者模式·超级AI·盗贼（2026-10-31）：飞刀/飞镖命中后必定回背包，且不消耗耐久
		if (!spawnedForEffect
				&& com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.superAIRogueReturn( curUser, this )
				&& collect()){
			return;
		}
		decrementDurability();
		//猎人皮甲（2026-11-18）：投掷物击杀恢复耐久
		if (!spawnedForEffect && curUser == Dungeon.hero && enemy != null && !enemy.isAlive()
				&& Dungeon.hero.belongings != null
				&& Dungeon.hero.belongings.armor() instanceof
						com.shatteredpixel.shatteredpixeldungeon.items.armor.HunterLeatherArmor){
			com.shatteredpixel.shatteredpixeldungeon.items.armor.HunterLeatherArmor.onThrowKill(
					this,
					((com.shatteredpixel.shatteredpixeldungeon.items.armor.HunterLeatherArmor)
							Dungeon.hero.belongings.armor()).buffedLvl() );
		}
		if (durability > 0 && !spawnedForEffect){
			//词条挑战-投掷物返回：命中后按（护甲+投掷物本体）合计概率直接返回背包（不落地不留下）
			float affixReturn = AffixStats.throwReturnChance( this );
			if (affixReturn > 0 && Random.Float() < affixReturn){
				if (collect()) {
					GLog.i( Messages.get(MissileWeapon.class, "returned_affix") );
					return;
				}
			}
			//狂热信徒-去而往返：投掷武器命中后有概率立刻回到身上（血滴子概率更高）
			//（蜕变秘卷：其他职业获得该天赋后同样生效；职业判定在 shouldReturn 内部）
			if (Dungeon.hero != null
					&& com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.shouldReturn( Dungeon.hero, getClass() )){
				//直接返回背包（不落地不留下）
				if (collect()) {
					com.shatteredpixel.shatteredpixeldungeon.utils.GLog.i(
							com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get(MissileWeapon.class, "returned") );
					return;
				}
			}
			//变怪物挑战·骷髅弓箭手+1：投掷类武器不会卡在敌人身上、改为掉在地上
			//（仅英雄本人投掷时生效；敌方投出的投掷物不受影响）
			boolean heroThrew = curUser == Dungeon.hero;
			boolean forceDropOnHit = heroThrew
					&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
							.skeletonArcherForceDrop( Dungeon.hero );
			//德莱文附魔：斧类投掷物命中后卡在敌人身上（供玩家踩标记收回；骷髅弓箭手强制落地优先）
			boolean dravenStick = ThrownAxeFuncs.isAxeThrown( this ) && hasEnchant( Draven.class, curUser );
			//ALL projectiles stick to the vault boss elemental, as it has custom logic for it
			boolean doesStick = (sticky && !forceDropOnHit) || enemy instanceof VaultBossElemental
					|| (dravenStick && !forceDropOnHit);
			//attempt to stick the missile weapon to the enemy, just drop it if we can't.
			if (doesStick && enemy != null && enemy.isActive() && enemy.alignment != Char.Alignment.ALLY){
				PinCushion p = Buff.affect(enemy, PinCushion.class);
				if (p.target == enemy){
					p.stick(this);
					return;
				}
			}
			//变怪物挑战·德莱文：飞斧命中后消耗武装，落点改为目标周围2格的随机空格
			int dravenDrop = cell;
			if (heroThrew
					&& this instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Tomahawk
					&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
							.dravenArmed( Dungeon.hero )){
				com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.consumeDravenArm( Dungeon.hero );
				int alt = randomEmptyCellWithin2( cell );
				if (alt >= 0){
					dravenDrop = alt;
				}
			}
			Dungeon.level.drop( this, dravenDrop ).sprite.drop();
		}
	}

	/** 目标（cell）周围 2 格内的随机空格（德莱文飞斧落点；找不到返回 -1）。 */
	private static int randomEmptyCellWithin2( int center ){
		if (Dungeon.level == null){
			return -1;
		}
		java.util.ArrayList<Integer> cells = new java.util.ArrayList<>();
		int w = Dungeon.level.width();
		for (int dy = -2; dy <= 2; dy++){
			for (int dx = -2; dx <= 2; dx++){
				int c = center + dx + dy * w;
				if (c < 0 || c >= Dungeon.level.length()){
					continue;
				}
				if (Dungeon.level.passable[c] && !Dungeon.level.solid[c] && Actor.findChar( c ) == null){
					cells.add( c );
				}
			}
		}
		if (cells.isEmpty()){
			return -1;
		}
		return com.watabou.utils.Random.element( cells );
	}
	
	protected void rangedMiss( int cell ) {
		parent = null;
		//变怪物挑战·德莱文：英雄本人的飞斧未命中（罕见）同样消耗武装
		if (curUser == Dungeon.hero
				&& this instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Tomahawk
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
						.dravenArmed( Dungeon.hero )){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
					.consumeDravenArm( Dungeon.hero );
		}
		//观察者模式·超级AI·盗贼（2026-10-31）：飞刀/飞镖未命中同样直接回背包（不落地）
		if (!spawnedForEffect
				&& com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.superAIRogueReturn( curUser, this )
				&& collect()){
			return;
		}
		if (!spawnedForEffect) super.onThrow(cell);
	}

	public float durabilityLeft(){
		return durability;
	}

	public void repair( float amount ){
		durability += amount;
		durability = Math.min(durability, maxDurability());
	}

	/** 击杀恢复耐久（猎人皮甲）：若本次投掷已把耐久打到 0，先恢复到一次用量再计入恢复。 */
	public void restoreDurabilityOnKill( int amount ){
		if (amount <= 0) return;
		if (durability <= 0){
			durability = durabilityPerUse();
		}
		repair( amount );
	}

	public void damage( float amount ){
		durability -= amount;
		durability = Math.max(durability, 1); //cannot break from doing this
	}

	public final float durabilityPerUse(){
		return durabilityPerUse(level());
	}

	//classes that add steps onto durabilityPerUse can turn rounding off, to do their own rounding after more logic
	protected boolean useRoundingInDurabilityCalc = true;

	public float durabilityPerUse( int level ){
		float usages = baseUses * (float)(Math.pow(1.5f, level));

		//+50%/75% durability
		if (Dungeon.hero != null && Dungeon.hero.hasTalent(Talent.DURABLE_PROJECTILES)){
			usages *= 1.25f + (0.25f*Dungeon.hero.pointsInTalent(Talent.DURABLE_PROJECTILES));
		}
		if (holster) {
			usages *= MagicalHolster.HOLSTER_DURABILITY_FACTOR;
		}

		//+50% durability on speed aug, -33% durability on damage aug
		usages /= augment.delayFactor(1f);

		if (Dungeon.hero != null) {
			usages *= RingOfSharpshooting.durabilityMultiplier( Dungeon.hero );
		}

		if (enchantment instanceof Crystal){
			usages = Math.min(usages/2f, 50); //cannot exceed 50 uses with crystal enchant
		}

		//at 100 uses, items just last forever.
		if (usages >= 100f) return 0;

		if (useRoundingInDurabilityCalc){
			usages = Math.round(usages);
			//add a tiny amount to account for rounding error for calculations like 1/3
			return (MAX_DURABILITY/usages) + 0.001f;
		} else {
			//rounding can be disabled for classes that override durability per use
			return MAX_DURABILITY/usages;
		}
	}

	@Override
	public Weapon enchant(Enchantment ench) {
		if (ench instanceof Crystal){
			((Crystal) ench).setThrownWep();
			//start repairing if thrown wep was already damaged
			//（图鉴/掉落等无英雄上下文时 Dungeon.hero==null，跳过，避免空指针）
			if (durability < maxDurability() && Dungeon.hero != null) {
				Buff.affect(Dungeon.hero, Crystal.CrystalRepair.class);
			}
		}
		//套装附魔进度只对玩家持有武器有意义；无英雄上下文（如图鉴实例化怪物时生成武器）时跳过
		if (Dungeon.hero != null) {
			if (ench == null){
				Buff.affect(Dungeon.hero, UpgradedSetTracker.class).appliedEnchants.remove(setID);
			} else {
				Buff.affect(Dungeon.hero, UpgradedSetTracker.class).appliedEnchants.put(setID, ench.getClass());
			}
		}
		return super.enchant(ench);
	}

	protected void decrementDurability(){
		//if this weapon was thrown from a source stack, degrade that stack.
		//unless a weapon is about to break, then break the one being thrown
		if (parent != null){
			if (parent.durability <= parent.durabilityPerUse()){
				durability = 0;
				parent.durability = parent.maxDurability();
				parent.extraThrownLeft = false;
				if (parent.durabilityPerUse() < 100f) {
					GLog.n(Messages.get(this, "has_broken"));
				}
			} else {
				parent.durability -= parent.durabilityPerUse();
				if (parent.durability > 0 && parent.durability <= parent.durabilityPerUse()){
					GLog.w(Messages.get(this, "about_to_break"));
				}
			}
			parent = null;
		} else {
			durability -= durabilityPerUse();
			if (durability > 0 && durability <= durabilityPerUse()){
				GLog.w(Messages.get(this, "about_to_break"));
			} else if (durabilityPerUse() < 100f && durability <= 0){
				GLog.n(Messages.get(this, "has_broken"));
			}
		}
	}
	
	@Override
	public int damageRoll(Char owner) {
		int damage = augment.damageFactor(super.damageRoll( owner ));
		
		if (owner instanceof Hero) {
			//投掷健将（狂热信徒共有T3）：叠加的加成在原版应用后计算
			if (Dungeon.hero != null && Dungeon.hero.heroClass == HeroClass.ZEALOT){
				damage = Math.round( damage * com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.throwMasterDamageBonus(Dungeon.hero) );
			}

			int exStr = ((Hero)owner).STR() - STRReq();
			if (exStr > 0) {
				damage += Hero.heroDamageIntRange( 0, exStr );
			}
			if (owner.buff(Momentum.class) != null && owner.buff(Momentum.class).freerunning()) {
				damage = Math.round(damage * (1f + 0.15f * ((Hero) owner).pointsInTalent(Talent.PROJECTILE_MOMENTUM)));
			}
		}
		
		//变怪物挑战·雪原哥布林（长矛）·穿透：天赋穿透的后续命中目标伤害衰减（+1 0.7；+2 0.8）
		if (talentPierceFollowup && owner instanceof Hero){
			damage = Math.max( 1, Math.round( damage
					* com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
							.spearPierceFollowupFactor( (Hero) owner ) ) );
		}

		//弱效穿透（投掷物专属附魔）：穿透的后续每个敌人伤害衰竭 20%（×0.8/×0.6/×0.4）
		if (enchPierceFollowupIndex > 0 && owner instanceof Hero){
			damage = Math.max( 1, Math.round( damage * (1f - 0.2f * enchPierceFollowupIndex) ) );
		}

		//竹矛·刺穿：固有穿透的后续目标伤害×0.8（隐藏数值）
		if (talentPierceFollowup && this instanceof BambooSpear){
			damage = Math.max( 1, Math.round( damage * 0.8f ) );
		}

		//多重射击复制体：伤害按系数缩放（默认 1，复制体 0.3）
		if (multiShotDamageScale != 1f){
			damage = Math.max( 1, Math.round( damage * multiShotDamageScale ) );
		}

		return damage;
	}
	
	@Override
	public void reset() {
		super.reset();
		durability = maxDurability();
	}
	
	@Override
	public Item merge(Item other) {
		super.merge(other);
		if (isSimilar(other)) {
			extraThrownLeft = false;

			//词条挑战：并入对方的额外耐久（取较大者），合并后钳制到本件上限
			affixDurability = Math.max(affixDurability, ((MissileWeapon) other).affixDurability);
			//词条挑战：若本体无词条而对方有，则继承对方词条（避免合并时词条丢失）
			if (!hasAffixes() && other.hasAffixes()){
				for (int[] a : other.affixes()){
					addAffix(a[0], a[1]);
				}
			}
			durability += ((MissileWeapon)other).durability;
			durability -= MAX_DURABILITY;
			while (durability <= 0){
				quantity -= 1;
				durability += MAX_DURABILITY;
			}
			durability = Math.min(durability, maxDurability());

			//hashcode check is for pre-3.2 saves, 0 check is for darts
			if (quantity > defaultQuantity() && setID != 0 && setID != getClass().getSimpleName().hashCode()){
				quantity = defaultQuantity();
				durability = maxDurability();
			}

			levelKnown = levelKnown || other.levelKnown;
			cursedKnown = cursedKnown || other.cursedKnown;
			if (((Weapon)other).readyToIdentify()){
				setIDReady();
			}

			masteryPotionBonus = masteryPotionBonus || ((MissileWeapon) other).masteryPotionBonus;
			enchantHardened = enchantHardened || ((MissileWeapon) other).enchantHardened;

			//if other has a curse/enchant status that's a higher priority, copy it. in the following order:
			//curse infused
			if (!curseInfusionBonus && ((MissileWeapon) other).curseInfusionBonus && ((MissileWeapon) other).hasCurseEnchant()){
				enchantment = ((MissileWeapon) other).enchantment;
				curseInfusionBonus = true;
				cursed = cursed || other.cursed;
			//enchanted
			} else if (!curseInfusionBonus && !hasGoodEnchant() && ((MissileWeapon) other).hasGoodEnchant()){
				enchantment = ((MissileWeapon) other).enchantment;
				cursed = other.cursed;
			//nothing
			} else if (!curseInfusionBonus && hasCurseEnchant() && !((MissileWeapon) other).hasCurseEnchant()){
				enchantment = ((MissileWeapon) other).enchantment;
				cursed = other.cursed;
			}
			//cursed (no copy as other cannot have a higher priority status)

			//special case for explosive, as it tracks a variable
			if (((MissileWeapon) other).enchantment instanceof Explosive
				&& enchantment instanceof Explosive){
				((Explosive) enchantment).merge((Explosive) ((MissileWeapon) other).enchantment);
			}
		}
		return this;
	}
	
	@Override
	public Item split(int amount) {
		bundleRestoring = true;
		Item split = super.split(amount);
		bundleRestoring = false;

		//unless the thrown weapon will break, split off a max durability item and
		//have it reduce the durability of the main stack. Cleaner to the player this way
		if (split != null){
			MissileWeapon m = (MissileWeapon)split;
			m.durability = m.maxDurability();
			m.parent = this;
			//投掷实例是 detach → split(1) 产生的新对象：把本次「穿墙放行落点」带过去，
			//否则 onThrow 读到的永远是 -1，穿墙次数永远不会被消耗。
			m.sniperWallCell = sniperWallCell;
			extraThrownLeft = m.extraThrownLeft = true;

			//explosive durability is tracked only in the parent
			if (m.enchantment instanceof Explosive){
				((Explosive) m.enchantment).clear();
			}
		}
		
		return split;
	}
	
	@Override
	public boolean doPickUp(Hero hero, int pos) {
		parent = null;
		//变怪物挑战·德莱文：拾回飞斧 → 刷新武装并使冷却重置
		com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.onDravenAxePickedUp( hero );
		if (!UpgradedSetTracker.pickupValid(hero, this)){
			Sample.INSTANCE.play( Assets.Sounds.ITEM );
			hero.spendAndNext( pickupDelay() );
			GLog.w(Messages.get(this, "dust"));
			quantity(0);
			return true;
		} else {
			extraThrownLeft = false;
			UpgradedSetTracker.filterEnchantOnPickup(hero, this);
			return super.doPickUp(hero, pos);
		}
	}
	
	@Override
	public boolean isIdentified() {
		return levelKnown && cursedKnown;
	}
	
	@Override
	public String info() {

		String info = super.info();

		if (isIdentified()) {
			//词条挑战·装备描述统一化（T5）：鉴定后该行数值改为「实际伤害」
			//（基础掷点 + 全部攻击力加成，与伤害结算同源，走 AttackPower，不消耗随机数）
			int baseMin = augment.damageFactor(min());
			int baseMax = augment.damageFactor(max());
			int[] total = AttackPower.totalFrom(this, Dungeon.hero, AttackPower.Scope.THROWN, baseMin, baseMax);
			int dmgMin = total != null ? total[0] : baseMin;
			int dmgMax = total != null ? total[1] : baseMax;
			info += "\n\n" + Messages.get(MissileWeapon.class, "stats_known", tier, dmgMin, dmgMax, STRReq());
			if (Dungeon.hero != null) {
				if (STRReq() > Dungeon.hero.STR()) {
					info += " " + Messages.get(Weapon.class, "too_heavy");
				} else if (Dungeon.hero.STR() > STRReq()) {
					info += " " + Messages.get(Weapon.class, "excess_str", Dungeon.hero.STR() - STRReq());
				}
			}
		} else {
			//未鉴定：只显示 0 级（基础）数值，不泄露等级与词条
			info += "\n\n" + Messages.get(MissileWeapon.class, "stats_unknown", tier, min(0), max(0), STRReq(0));
			if (Dungeon.hero != null && STRReq(0) > Dungeon.hero.STR()) {
				info += " " + Messages.get(MissileWeapon.class, "probably_too_heavy");
			}
		}

		if (enchantment != null && (cursedKnown || !enchantment.curse())){
			info += "\n\n" + Messages.capitalize(Messages.get(Weapon.class, "enchanted", enchantment.name()));
			if (enchantHardened) info += " " + Messages.get(Weapon.class, "enchant_hardened");
			info += " " + enchantment.desc();
		} else if (enchantHardened){
			info += "\n\n" + Messages.get(Weapon.class, "hardened_no_enchant");
		}

		if (cursedKnown && cursed) {
			info += "\n\n" + Messages.get(Weapon.class, "cursed");
		} else if (!isIdentified() && cursedKnown){
			info += "\n\n" + Messages.get(Weapon.class, "not_cursed");
		}

		info += "\n\n";
		String statsInfo = statsInfo();
		if (!statsInfo.equals("")) info += statsInfo + " ";
		info += Messages.get(MissileWeapon.class, "distance");

		switch (augment) {
			case SPEED:
				info += " " + Messages.get(Weapon.class, "faster");
				break;
			case DAMAGE:
				info += " " + Messages.get(Weapon.class, "stronger");
				break;
			case NONE:
		}

		if (levelKnown) {
			if (durabilityPerUse() > 0) {
				info += "\n\n" + Messages.get(this, "uses_left",
						(int) Math.ceil(durability / durabilityPerUse()),
						(int) Math.ceil(maxDurability() / durabilityPerUse()));
			} else {
				info += "\n\n" + Messages.get(this, "unlimited_uses");
			}
		}  else {
			if (durabilityPerUse(0) > 0) {
				info += "\n\n" + Messages.get(this, "unknown_uses", (int) Math.ceil(MAX_DURABILITY / durabilityPerUse(0)));
			} else {
				info += "\n\n" + Messages.get(this, "unlimited_uses");
			}
		}

		//词条挑战：鉴定后追加词条行
		String affixLines = affixInfo();
		if (!affixLines.equals("")) info += "\n\n" + affixLines;
		
		return info;
	}

	public String statsInfo(){
		return Messages.get(this, "stats_desc");
	}
	
	@Override
	public int value() {
		return vanillaValue();
	}

	/**
	 * 原版投掷武器定价公式（无视子类覆写）。
	 * 玩家出售价统一用这个值，保证自定义投掷武器和同阶原版武器卖价一致（见 Shopkeeper.playerSellValue）。
	 */
	public int vanillaValue() {
		int price = 5 * tier * quantity;
		if (hasGoodEnchant()) {
			price *= 1.5;
		}
		if (cursedKnown && (cursed || hasCurseEnchant())) {
			price /= 2;
		}
		if (levelKnown && level() > 0) {
			price *= (level() + 1);
		}
		if (price < 1) {
			price = 1;
		}
		return price;
	}

	private static final String SET_ID = "set_id";

	private static final String SPAWNED = "spawned";
	private static final String DURABILITY = "durability";
	private static final String EXTRA_LEFT = "extra_left";
	private static final String AFFIX_DURA = "affix_dura";
	
	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(SET_ID, setID);
		bundle.put(SPAWNED, spawnedForEffect);
		bundle.put(DURABILITY, durability);
		bundle.put(EXTRA_LEFT, extraThrownLeft);
		bundle.put(AFFIX_DURA, affixDurability);
	}
	
	//protected：上限成长型投掷物（竹矛/小投斧/开天双刃巨斧）的 upgrade 覆写需要读取该标记
	protected static boolean bundleRestoring = false;
	
	@Override
	public void restoreFromBundle(Bundle bundle) {
		bundleRestoring = true;
		super.restoreFromBundle(bundle);
		bundleRestoring = false;

		if (bundle.contains(SET_ID)){
			setID = bundle.getLong(SET_ID);
		//pre v3.2.0 logic
		} else {
			//if we have a higher than 0 level, assume that this was a solitary thrown wep upgrade
			//turn it into a set of full quantity
			if (level() > 0){
				//set ID will be a random long
				quantity = defaultQuantity();

			//otherwise treat all currently spawned thrown weapons of the same class as if they are part of the same set
			//darts already do this though and need no conversion
			} else if (!(this instanceof Dart)){
				levelKnown = cursedKnown = true;
				setID = getClass().getSimpleName().hashCode();
			}
		}

		spawnedForEffect = bundle.getBoolean(SPAWNED);
		durability = bundle.getFloat(DURABILITY);
		//词条挑战：投掷物额外耐久上限（旧档无键 = 0）
		affixDurability = bundle.contains(AFFIX_DURA) ? bundle.getInt(AFFIX_DURA) : 0;
		extraThrownLeft = bundle.getBoolean(EXTRA_LEFT);
	}

	public static class PlaceHolder extends MissileWeapon {

		{
			image = ItemSpriteSheet.MISSILE_HOLDER;
		}

		@Override
		public boolean isSimilar(Item item) {
			//yes, even though it uses a dart outline
			return item instanceof MissileWeapon && !(item instanceof Dart);
		}

		@Override
		public String status() {
			return null;
		}

		@Override
		public String info() {
			return "";
		}
	}

	//also used by liquid metal crafting to track when a set is consumed
	public static class UpgradedSetTracker extends Buff {

		{
			revivePersists = true;
		}

		public HashMap<Long, Integer> levelThresholds = new HashMap<>();
		public HashMap<Long, Class<? extends Enchantment>> appliedEnchants = new HashMap<>();

		public static boolean pickupValid(Hero h, MissileWeapon w){
			if (h.buff(UpgradedSetTracker.class) != null){
				HashMap<Long, Integer> levelThresholds = h.buff(UpgradedSetTracker.class).levelThresholds;
				if (levelThresholds.containsKey(w.setID)){
					return w.trueLevel() >= levelThresholds.get(w.setID);
				}
				return true;
			}
			return true;
		}

		//if a picked up thrown weapon has an enchant that doesn't match with the most recent application
		// we cleanse it, to prevent exploits. Currently this assumes enchants are only ever cleared via upgrading
		public static void filterEnchantOnPickup(Hero h, MissileWeapon w){
			if (h.buff(UpgradedSetTracker.class) != null){
				Class<? extends Enchantment> enchantCLS = h.buff(UpgradedSetTracker.class).appliedEnchants.get(w.setID);
				if (enchantCLS != null && w.enchantment != null && w.enchantment.getClass() != enchantCLS){
					w.enchantment = null;
					w.curseInfusionBonus = false; //must be false as no enchantment
				}
			}
		}

		public static final String SET_IDS = "set_ids";
		public static final String SET_LEVELS = "set_levels";

		public static final String SET_IDS_ENCHANTS = "set_ids_enchants";
		public static final String SET_ENCHANTS = "set_enchants";

		@SuppressWarnings({"rawtypes"})
		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			long[] IDs = new long[levelThresholds.size()];
			int[] levels = new int[levelThresholds.size()];
			int i = 0;
			for (Long ID : levelThresholds.keySet()){
				IDs[i] = ID;
				levels[i] = levelThresholds.get(ID);
				i++;
			}
			bundle.put(SET_IDS, IDs);
			bundle.put(SET_LEVELS, levels);

			IDs = new long[appliedEnchants.size()];
			Class[] enchants = new Class[appliedEnchants.size()];
			i = 0;
			for (Long ID : appliedEnchants.keySet()){
				IDs[i] = ID;
				enchants[i] = appliedEnchants.get(ID);
				i++;
			}
			bundle.put(SET_IDS_ENCHANTS, IDs);
			bundle.put(SET_ENCHANTS, enchants);
		}

		@SuppressWarnings({"rawtypes", "unchecked"})
		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			long[] IDs = bundle.getLongArray(SET_IDS);
			int[] levels = bundle.getIntArray(SET_LEVELS);
			levelThresholds.clear();
			for (int i = 0; i < IDs.length; i++){
				levelThresholds.put(IDs[i], levels[i]);
			}

			// pre-v4.0.0 saves
			if (!bundle.contains(SET_IDS_ENCHANTS)){
				appliedEnchants = new HashMap<>();
			} else {
				IDs = bundle.getLongArray(SET_IDS_ENCHANTS);
				Class[] enchants = bundle.getClassArray(SET_ENCHANTS);
				appliedEnchants.clear();
				for (int i = 0; i < IDs.length; i++){
					appliedEnchants.put(IDs[i], enchants[i]);
				}
			}

		}
	}
}
