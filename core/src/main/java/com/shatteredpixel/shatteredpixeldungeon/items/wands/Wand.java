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

package com.shatteredpixel.shatteredpixeldungeon.items.wands;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ScrollEmpower;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.mage.WildMagic;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.DivineSense;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.GuidingLight;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.MagicalHolster;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ShardOfOblivion;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.WondrousResin;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashSet;

public abstract class Wand extends Item {

	public static final String AC_ZAP	= "ZAP";
	/** 变怪物挑战·蕴魔机器人·法杖回收（2026-12-01）：吞噬法杖换取魔法球加成。 */
	public static final String AC_DEVOUR	= "DEVOUR";

	private static final float TIME_TO_ZAP	= 1f;
	
	public int maxCharges = initialCharges();
	public int curCharges = maxCharges;
	public float partialCharge = 0f;
	
	protected Charger charger;
	
	public boolean curChargeKnown = false;
	
	public boolean curseInfusionBonus = false;
	public int resinBonus = 0;

	private static final int USES_TO_ID = 10;
	private float usesLeftToID = USES_TO_ID;
	private float availableUsesToID = USES_TO_ID/2f;

	protected int collisionProperties = Ballistica.MAGIC_BOLT;
	
	{
		defaultAction = AC_ZAP;
		usesTargeting = true;
		bones = true;
	}
	
	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		if (curCharges > 0 || !curChargeKnown) {
			actions.add( AC_ZAP );
		}
		//变怪物挑战·蕴魔机器人·法杖回收（2026-12-01）：本形态下把伤害类法杖加入「吞噬」动作
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
				.canDevourWand( hero, this )){
			actions.add( AC_DEVOUR );
		}

		return actions;
	}

	@Override
	public String actionName( String action, Hero hero ){
		if (AC_DEVOUR.equals( action )){
			return "吞噬";
		}
		return super.actionName( action, hero );
	}
	
	@Override
	public void execute( Hero hero, String action ) {

		super.execute( hero, action );

		//变怪物挑战·蕴魔机器人·法杖回收（2026-12-01）
		if (AC_DEVOUR.equals( action )){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
					.devourWand( hero, this );
			return;
		}

		if (action.equals( AC_ZAP )) {
			
			//变怪物挑战·寄居蟹·缩壳：无法进行任何攻击（含法杖施放；内部自判形态/状态）
			if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.blocksAttacks( hero )){
				GLog.w( "缩壳状态：无法进行任何攻击" );
				return;
			}
			
			curUser = hero;
			curItem = this;
			GameScene.selectCell( zapper );
			
		}
	}

	@Override
	public int targetingPos(Hero user, int dst) {
		if (cursed && cursedKnown){
			return new Ballistica(user.pos, dst, Ballistica.MAGIC_BOLT).collisionPos;
		} else {
			return new Ballistica(user.pos, dst, collisionProperties, ballisticIgnoreStopIds()).collisionPos;
		}
	}

	/**
	 * 计算弹道时忽略“撞停”的单位 id 集合（默认 null 表示不忽略任何单位）。
	 * 子类可覆写，让弹射物直接穿过指定单位（如元素魔杖的魔法飞弹穿过己方腐莓触手）。
	 */
	protected HashSet<Integer> ballisticIgnoreStopIds(){
		return null;
	}

	public abstract void onZap(Ballistica attack);

	public abstract void onHit( MagesStaff staff, Char attacker, Char defender, int damage);

	//not affected by enchantment proc chance changers
	public static float procChanceMultiplier( Char attacker ){
		if (attacker.buff(Talent.EmpoweredStrikeTracker.class) != null){
			return 1f + ((Hero)attacker).pointsInTalent(Talent.EMPOWERED_STRIKE)/2f;
		}
		return 1f;
	}

	public boolean tryToZap( Hero owner, int target ){

		if (com.shatteredpixel.shatteredpixeldungeon.items.gems.GemBuffs.hasSupremeBarrier(owner)){
			GLog.w( com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem.msg("supreme_block_zap", "至臻水晶包裹期间无法对外释放法杖攻击！") );
			return false;
		}

		if (owner.buff(WildMagic.WildMagicTracker.class) == null && owner.buff(MagicImmune.class) != null){
			GLog.w( Messages.get(this, "no_magic") );
			return false;
		}

		//if we're using wild magic, then assume we have charges
		if ( owner.buff(WildMagic.WildMagicTracker.class) != null || curCharges >= chargesPerCast()){
			return true;
		} else {
			GLog.w(Messages.get(this, "fizzles"));
			return false;
		}
	}

	/**
	 * 观察者模式AI：同步放一发（口径对齐 Item.aiThrow —— 无输入、无等待、当场结算完）。
	 *
	 * 为什么不走 execute/AC_ZAP 那条路：那条要弹选格窗（AI 会卡在窗上），而且它的收尾是**异步**的 ——
	 * fx 的弹道动画落地才回调 onZap/wandUsed（Wand.java:843-894），而 AI 是每帧重问一次 decide()，
	 * 动画没跑完时同一只怪会被连放好几发。这里改成一口气走完，回到 decide() 时回合已经花掉。
	 *
	 * ⚠️fx 不能省（哪怕回调是空的）：闪电法杖的 affected 名单是在 fx 里建的
	 * （WandOfLightning.java:173-198），不走 fx 直接 onZap 一发都打不到；顺带弹道动画和音效也照常播。
	 * 空回调 = 弹道落地那一下什么都不做（结算已经提前做完了），视觉上略快于动画，仅此而已。
	 *
	 * 没照搬的只有施法者自身的词条/天赋附加效果（双重施法、法杖元素附伤、LegendTalentFuncs 那串，
	 * Wand.java:846-880）—— AI 这一发因此略弱于玩家手动放的同一发。这是**有意**的：
	 * 那串里塞满 AffixStats/词条判定，抄一遍出错的风险比省下这点伤害大得多。
	 *
	 * @return true = 真放了、回合已花掉（wandUsed 内部 spendAndNext）；false = 没放成、**不消耗回合**。
	 *         调用方不能把 false 当成已行动，否则 hero.act 会原地自旋。
	 */
	public boolean aiZap( Hero hero, int target ) {
		if (hero == null || hero.sprite == null) return false;

		//先自己堵掉「充能不够」这一种，免得 tryToZap 里的 GLog 每回合往游戏日志刷一行刷成刷屏
		if (curCharges < chargesPerCast() && hero.buff(WildMagic.WildMagicTracker.class) == null) return false;
		if (!tryToZap( hero, target )) return false;

		setCurrent( hero );                    //fx / onZap / wandUsed 全靠这两个静态字段
		Ballistica shot = new Ballistica( hero.pos, target, collisionProperties( target ) );
		if (shot.collisionPos == hero.pos) return false;   //落点在自己脚下 → 会自伤，不干

		hero.sprite.zap( shot.collisionPos );
		fx( shot, NOOP );
		com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CaptiveHand.withHeroControl(hero, ()->onZap(shot));
		wandUsed();
		return true;
	}

	/** aiZap 用的空回调：弹道动画落地那下什么都不做 */
	private static final Callback NOOP = new Callback() {
		public void call() {}
	};

	@Override
	public boolean collect( Bag container ) {
		if (super.collect( container )) {
			if (container.owner != null) {
				if (container instanceof MagicalHolster)
					charge( container.owner, MagicalHolster.HOLSTER_SCALE_FACTOR );
				else
					charge( container.owner );
			}
			return true;
		} else {
			return false;
		}
	}

	public void gainCharge( float amt ){
		gainCharge( amt, false );
	}

	/** 死亡弹幕：充能禁用判定（挂在角色身上的 Buff）。 */
	public static boolean chargeGainBlocked( Char target ){
		if (target == null) return false;
		com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs.ChargeDisabled cd =
				target.buff( com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs.ChargeDisabled.class );
		if (cd == null) return false;
		//兜底：显式回合计时已到点但 Buff actor 尚未跑到时，立即解除，避免永久无法回充
		if (cd.isExpired()){
			cd.detach();
			return false;
		}
		return true;
	}

	public void gainCharge( float amt, boolean overcharge ){
		//死亡弹幕：充能禁用期间无法获得任何充能
		if (charger != null && chargeGainBlocked( charger.target )) return;
		partialCharge += amt;
		while (partialCharge >= 1) {
			if (overcharge) curCharges = Math.min(maxCharges+(int)amt, curCharges+1);
			else curCharges = Math.min(maxCharges, curCharges+1);
			partialCharge--;
			updateQuickslot();
		}
	}
	
	public void charge( Char owner ) {
		if (charger == null) charger = new Charger();
		charger.attachTo( owner );
	}

	public void charge( Char owner, float chargeScaleFactor ){
		charge( owner );
		charger.setScaleFactor( chargeScaleFactor );
	}

	protected void wandProc(Char target, int chargesUsed){
		wandProc(target, buffedLvl(), chargesUsed);
	}

	//TODO Consider externalizing char awareness buff
	protected static void wandProc(Char target, int wandLevel, int chargesUsed){
		if (Dungeon.hero.hasTalent(Talent.ARCANE_VISION)) {
			int dur = 5 + 5*Dungeon.hero.pointsInTalent(Talent.ARCANE_VISION);
			Buff.append(Dungeon.hero, TalismanOfForesight.CharAwareness.class, dur).charID = target.id();
		}

		if (target != Dungeon.hero &&
				Dungeon.hero.subClass == HeroSubClass.WARLOCK &&
				//standard 1 - 0.92^x chance, plus 7%. Starts at 15%
				Random.Float() > (Math.pow(0.92f, (wandLevel*chargesUsed)+1) - 0.07f)){
			SoulMark.prolong(target, SoulMark.class, SoulMark.DURATION + wandLevel);
		}

		if (Dungeon.hero.subClass == HeroSubClass.PRIEST && target.buff(GuidingLight.Illuminated.class) != null) {
			target.buff(GuidingLight.Illuminated.class).detach();
			target.damage(Dungeon.hero.lvl+5, GuidingLight.INSTANCE);
		}

		if (target.alignment != Char.Alignment.ALLY
				&& Dungeon.hero.heroClass != HeroClass.CLERIC
				&& Dungeon.hero.hasTalent(Talent.SEARING_LIGHT)
				&& Dungeon.hero.buff(Talent.SearingLightCooldown.class) == null){
			Buff.affect(target, GuidingLight.Illuminated.class);
			Buff.affect(Dungeon.hero, Talent.SearingLightCooldown.class, 20f);
		}

		if (target.alignment != Char.Alignment.ALLY
				&& Dungeon.hero.heroClass != HeroClass.CLERIC
				&& Dungeon.hero.hasTalent(Talent.SUNRAY)){
			// 15/25% chance
			if (Random.Int(20) < 1 + 2*Dungeon.hero.pointsInTalent(Talent.SUNRAY)){
				Buff.prolong(target, Blindness.class, 4f);
			}
		}

		//元素精灵·液蕴五行：法杖远程命中附带随机元素效果（对任意法杖生效）
		if (target != null && Dungeon.hero != null && target != Dungeon.hero){
			com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.onAttackDealt( Dungeon.hero, target );
			//元素精灵·木灵专精：命中敌人时其周围1格的植物直接对其触发
			com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.onWandHitTriggerPlants( target );
			//亡灵术士·诅咒天赋：任意法杖远程攻击命中敌人时施加诅咒（不再局限于黑暗权杖）
			com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.onWandCurseHit( Dungeon.hero, target );
		}
	}

	@Override
	public void onDetach( ) {
		stopCharging();
	}

	public void stopCharging() {
		if (charger != null) {
			charger.detach();
			charger = null;
		}
	}

	/**
	 * 该魔杖的充能计时器当前是否正挂在指定角色身上（供黑暗权杖兜底重挂判定）。
	 * 注意：计时器被 Hero.live() 清除后本字段仍非空，所以必须按实例同一性查 buff 集合，不能只看 charger 是否为空。
	 */
	public boolean isChargingOn( Char owner ) {
		if (charger == null || owner == null) return false;
		return owner.buffs().contains( charger );
	}
	
	public Item level( int value) {
		super.level( value );
		updateLevel();
		return this;
	}
	
	@Override
	public Item identify( boolean byHero ) {
		
		curChargeKnown = true;
		super.identify(byHero);
		
		updateQuickslot();
		
		return this;
	}

	public void setIDReady(){
		usesLeftToID = -1;
	}

	public boolean readyToIdentify(){
		return !isIdentified() && usesLeftToID <= 0;
	}
	
	public void onHeroGainExp( float levelPercent, Hero hero ){
		levelPercent *= Talent.itemIDSpeedFactor(hero, this);
		if (!isIdentified() && availableUsesToID <= USES_TO_ID/2f) {
			//gains enough uses to ID over 1 level
			availableUsesToID = Math.min(USES_TO_ID/2f, availableUsesToID + levelPercent * USES_TO_ID/2f);
		}
	}

	@Override
	public String info() {
		String desc = super.info();

		desc += "\n\n" + statsDesc();

		if (resinBonus == 1){
			desc += "\n\n" + Messages.get(Wand.class, "resin_one");
		} else if (resinBonus > 1){
			desc += "\n\n" + Messages.get(Wand.class, "resin_many", resinBonus);
		}

		if (cursed && cursedKnown) {
			desc += "\n\n" + Messages.get(Wand.class, "cursed");
		} else if (!isIdentified() && cursedKnown){
			desc += "\n\n" + Messages.get(Wand.class, "not_cursed");
		}

		if (Dungeon.hero != null && Dungeon.hero.subClass == HeroSubClass.BATTLEMAGE){
			desc += "\n\n" + Messages.get(this, "bmage_desc");
		}

		//词条挑战：鉴定后追加词条行（与武器/护甲/投掷物口径一致）
		String affixLines = affixInfo();
		if (!affixLines.equals("")) desc += "\n\n" + affixLines;

		return desc;
	}

	public String statsDesc(){
		return Messages.get(this, "stats_desc");
	}

	public String upgradeStat1(int level){
		return null;
	}

	public String upgradeStat2(int level){
		return null;
	}

	public String upgradeStat3(int level){
		return null;
	}
	
	@Override
	public boolean isIdentified() {
		return super.isIdentified() && curChargeKnown;
	}
	
	@Override
	public String status() {
		if (levelKnown) {
			return (curChargeKnown ? curCharges : "?") + "/" + maxCharges;
		} else {
			return null;
		}
	}
	
	@Override
	public int level() {
		if (!cursed && curseInfusionBonus){
			curseInfusionBonus = false;
			updateLevel();
		}
		int level = super.level();
		if (curseInfusionBonus) level += 1 + level/6;
		level += resinBonus;
		return level;
	}
	
	@Override
	public Item upgrade() {

		super.upgrade();

		if (Random.Int(3) == 0) {
			cursed = false;
		}

		if (resinBonus > 0){
			resinBonus--;
		}

		updateLevel();
		curCharges = Math.min( curCharges + 1, maxCharges );
		updateQuickslot();
		
		return this;
	}
	
	@Override
	public Item degrade() {
		super.degrade();
		
		updateLevel();
		updateQuickslot();
		
		return this;
	}

	@Override
	public int buffedLvl() {
		int lvl = super.buffedLvl();

		if (charger != null && charger.target != null) {

			//inside staff, still need to apply degradation
			if (charger.target == Dungeon.hero
					&& !Dungeon.hero.belongings.contains(this)
					&& Dungeon.hero.buff( Degrade.class ) != null){
				lvl = Degrade.reduceLevel(lvl);
			}

			if (charger.target.buff(ScrollEmpower.class) != null){
				lvl += 2;
			}

			//亡灵术士法杖强化（女巫诅咒+2/+3、药水大师+2/+3）：下次施法视为等级+X
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.NecromancerStaffEmpower ncEmpower =
					charger.target.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.NecromancerStaffEmpower.class);
			//加固：内嵌法杖（如黑暗权杖中的黑暗魔杖）充电器未挂接时，直接读取英雄身上的强化，确保效果稳定生效
			if (ncEmpower == null && Dungeon.hero != null && !Dungeon.hero.belongings.contains(this)){
				ncEmpower = Dungeon.hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.NecromancerStaffEmpower.class);
			}
			if (ncEmpower != null){
				lvl += ncEmpower.bonus;
			}

			//元素精灵·自适应魔法石：临时法杖等级（跨法杖共享次数池）
			lvl += com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.adaptiveStoneBonus( charger.target );

			if (curCharges == 1 && charger.target instanceof Hero && ((Hero)charger.target).hasTalent(Talent.DESPERATE_POWER)){
				lvl += ((Hero)charger.target).pointsInTalent(Talent.DESPERATE_POWER);
			}

			if (charger.target.buff(WildMagic.WildMagicTracker.class) != null){
				int bonus = 4 + ((Hero)charger.target).pointsInTalent(Talent.WILD_POWER);
				if (Random.Int(2) == 0) bonus++;
				bonus /= 2; // +2/+2.5/+3/+3.5/+4 at 0/1/2/3/4 talent points

				int maxBonusLevel = 3 + ((Hero)charger.target).pointsInTalent(Talent.WILD_POWER);
				if (lvl < maxBonusLevel) {
					lvl = Math.min(lvl + bonus, maxBonusLevel);
				}
			}

			WandOfMagicMissile.MagicCharge buff = charger.target.buff(WandOfMagicMissile.MagicCharge.class);
			if (buff != null && buff.level() > lvl){
				return buff.level();
			}
		}
		return lvl;
	}

	public void updateLevel() {
		maxCharges = Math.min( initialCharges() + level(), 10 ) + affixChargeCapBonus();
		curCharges = Math.min( curCharges, maxCharges );
	}

	/**
	 * 词条挑战：充能上限（32）加成。
	 * 法杖不在装备槽，equipped() 看不到它，故直接读本体词条追加；
	 * 法师之杖/黑暗权杖的内嵌魔杖要反查回外层法杖（词条记在外层法杖上）。
	 */
	public int affixChargeCapBonus() {
		Item carrier = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.wandCarrier(this);
		return Math.max(0, (carrier != null ? carrier : this)
				.affixValue(com.shatteredpixel.shatteredpixeldungeon.items.affix.Affix.CHARGE_CAP.id()));
	}

	/** 词条挑战：新增词条后立刻重算充能上限（否则刚生成的法杖在本体加词条后仍显示旧上限）。 */
	@Override
	public void addAffix( int id, int value ) {
		super.addAffix(id, value);
		updateLevel();
	}
	
	public int initialCharges() {
		return 2;
	}

	protected int chargesPerCast() {
		return 1;
	}

	/** 升级界面显示的充能上限封顶（默认10；自定义法杖可覆写，如元素魔杖为6） */
	public int maxChargeCap() {
		return 10;
	}
	
	public void fx(Ballistica bolt, Callback callback) {
		MagicMissile.boltFromChar( curUser.sprite.parent,
				MagicMissile.MAGIC_MISSILE,
				curUser.sprite,
				bolt.collisionPos,
				callback);
		Sample.INSTANCE.play( Assets.Sounds.ZAP );
	}

	public void staffFx( MagesStaff.StaffParticle particle ){
		particle.color(0xFFFFFF); particle.am = 0.3f;
		particle.setLifespan( 1f);
		particle.speed.polar( Random.Float(PointF.PI2), 2f );
		particle.setSize( 1f, 2f );
		particle.radiateXY(0.5f);
	}

	public void wandUsed() {
		if (!isIdentified()) {
			float uses = Math.min( availableUsesToID, Talent.itemIDSpeedFactor(Dungeon.hero, this) );
			availableUsesToID -= uses;
			usesLeftToID -= uses;
			if (usesLeftToID <= 0 || Dungeon.hero.pointsInTalent(Talent.SCHOLARS_INTUITION) == 2) {
				if (ShardOfOblivion.passiveIDDisabled()){
					if (usesLeftToID > -1){
						GLog.p(Messages.get(ShardOfOblivion.class, "identify_ready"), name());
					}
					setIDReady();
				} else {
					identify();
					GLog.p(Messages.get(Wand.class, "identify"));
					Badges.validateItemLevelAquired(this);
				}
			}
			if (ShardOfOblivion.passiveIDDisabled()){
				Buff.prolong(curUser, ShardOfOblivion.WandUseTracker.class, 50f);
			}
		}

		//inside staff
		if (charger != null && charger.target == Dungeon.hero && !Dungeon.hero.belongings.contains(this)){
			if (Dungeon.hero.hasTalent(Talent.EXCESS_CHARGE) && curCharges >= maxCharges){
				int shieldToGive = Math.round(buffedLvl()*0.67f*Dungeon.hero.pointsInTalent(Talent.EXCESS_CHARGE));
				//飘字显示实际生效值（含治疗护盾词条增幅）
				Barrier excessBarrier = Buff.affect(Dungeon.hero, Barrier.class);
				excessBarrier.setShield(shieldToGive);
				Dungeon.hero.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(excessBarrier.shielding()), FloatingText.SHIELDING);
			}
		}
		
		//恶魔法师：充能进食（战斗中消耗充能恢复饱食度）/ 奥数护盾（使用法杖计时）
		int chargesUsed = cursed ? 1 : chargesPerCast();
		curCharges -= chargesUsed;
		if (curUser instanceof Hero){
			Hero wandHero = (Hero) curUser;
			com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs
					.onWandChargeSpent( wandHero, chargesUsed );
			com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs
					.onWandUsedForShield( wandHero );
		}

		//remove magic charge at a higher priority, if we are benefiting from it are and not the
		//wand that just applied it
		WandOfMagicMissile.MagicCharge buff = curUser.buff(WandOfMagicMissile.MagicCharge.class);
		if (buff != null
				&& buff.wandJustApplied() != this
				&& buff.level() == buffedLvl()
				&& buffedLvl() > super.buffedLvl()){
			buff.detach();
		} else {
			ScrollEmpower empower = curUser.buff(ScrollEmpower.class);
			if (empower != null){
				empower.use();
			}
		}

		//亡灵术士法杖强化：本次施法（伤害按 buffedLvl+X 结算在 onZap 完成）后消耗
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.NecromancerStaffEmpower ncEmpower =
				curUser.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.NecromancerStaffEmpower.class);
		if (ncEmpower != null){
			ncEmpower.use();
		}

		//元素精灵·自适应魔法石：任意法杖施放一次即消耗一次强化（共享次数池）
		if (curUser instanceof Hero){
			com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs.onAdaptiveStoneWandUsed( (Hero) curUser );
		}

		//If hero owns wand but it isn't in belongings it must be in the staff
		if (Dungeon.hero.hasTalent(Talent.EMPOWERED_STRIKE)
				&& charger != null && charger.target == Dungeon.hero
				&& !Dungeon.hero.belongings.contains(this)){

			Buff.prolong(Dungeon.hero, Talent.EmpoweredStrikeTracker.class, 10f);
		}

		if (Dungeon.hero.hasTalent(Talent.LINGERING_MAGIC)
				&& charger != null && charger.target == Dungeon.hero){

			Buff.prolong(Dungeon.hero, Talent.LingeringMagicTracker.class, 5f);
		}

		if (Dungeon.hero.heroClass != HeroClass.CLERIC
				&& Dungeon.hero.hasTalent(Talent.DIVINE_SENSE)){
			Buff.prolong(Dungeon.hero, DivineSense.DivineSenseTracker.class, Dungeon.hero.cooldown()+1);
		}

		// 10/20/30%
		if (Dungeon.hero.heroClass != HeroClass.CLERIC
				&& Dungeon.hero.hasTalent(Talent.CLEANSE)
				&& Random.Int(10) < Dungeon.hero.pointsInTalent(Talent.CLEANSE)){
			boolean removed = false;
			for (Buff b : Dungeon.hero.buffs()) {
				if (b.type == Buff.buffType.NEGATIVE
						&& !(b instanceof LostInventory)
						//不朽之渴：斗篷自带的渴血计时不属于可净化负面状态
						&& !(b instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ImmortalThirstBuff)) {
					b.detach();
					removed = true;
				}
			}
			if (removed) new Flare( 6, 32 ).color(0xFF4CD2, true).show( Dungeon.hero.sprite, 2f );
		}

		Invisibility.dispel();
		updateQuickslot();

		curUser.spendAndNext( TIME_TO_ZAP );
	}
	
	@Override
	public Item random() {
		//+0: 66.67% (2/3)
		//+1: 26.67% (4/15)
		//+2: 6.67%  (1/15)
		int n = 0;
		if (Random.Int(3) == 0) {
			n++;
			if (Random.Int(5) == 0){
				n++;
			}
		}
		level(n);
		curCharges += n;
		
		//30% chance to be cursed
		//观察者模式设定（2026-10-07）：出现的物品都不带诅咒（掷点照常消耗，保持随机数序列不变）
		float curseRoll = Random.Float();
		if (!SpectatorMode.active && curseRoll < 0.3f) {
			cursed = true;
		}

		return this;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		if (resinBonus == 0) return null;

		return new ItemSprite.Glowing(0xFFFFFF, 1f/(float)resinBonus);
	}

	@Override
	public int value() {
		int price = 75;
		if (cursed && cursedKnown) {
			price /= 2;
		}
		if (levelKnown) {
			if (level() > 0) {
				price *= (level() + 1);
			} else if (level() < 0) {
				price /= (1 - level());
			}
		}
		if (price < 1) {
			price = 1;
		}
		return price;
	}
	
	private static final String USES_LEFT_TO_ID     = "uses_left_to_id";
	private static final String AVAILABLE_USES      = "available_uses";
	private static final String CUR_CHARGES         = "curCharges";
	private static final String CUR_CHARGE_KNOWN    = "curChargeKnown";
	private static final String PARTIALCHARGE       = "partialCharge";
	private static final String CURSE_INFUSION_BONUS= "curse_infusion_bonus";
	private static final String RESIN_BONUS         = "resin_bonus";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( USES_LEFT_TO_ID, usesLeftToID );
		bundle.put( AVAILABLE_USES, availableUsesToID );
		bundle.put( CUR_CHARGES, curCharges );
		bundle.put( CUR_CHARGE_KNOWN, curChargeKnown );
		bundle.put( PARTIALCHARGE , partialCharge );
		bundle.put( CURSE_INFUSION_BONUS, curseInfusionBonus );
		bundle.put( RESIN_BONUS, resinBonus );
	}
	
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		usesLeftToID = bundle.getInt( USES_LEFT_TO_ID );
		availableUsesToID = bundle.getInt( AVAILABLE_USES );
		curseInfusionBonus = bundle.getBoolean(CURSE_INFUSION_BONUS);
		resinBonus = bundle.getInt(RESIN_BONUS);

		updateLevel();

		curCharges = bundle.getInt( CUR_CHARGES );
		curChargeKnown = bundle.getBoolean( CUR_CHARGE_KNOWN );
		partialCharge = bundle.getFloat( PARTIALCHARGE );
	}
	
	@Override
	public void reset() {
		super.reset();
		usesLeftToID = USES_TO_ID;
		availableUsesToID = USES_TO_ID/2f;
	}

	public int collisionProperties(int target){
		if (cursed)     return Ballistica.MAGIC_BOLT;
		else            return collisionProperties;
	}

	public static class PlaceHolder extends Wand {

		{
			image = ItemSpriteSheet.WAND_HOLDER;
		}

		@Override
		public boolean isSimilar(Item item) {
			return item instanceof Wand;
		}

		@Override
		public void onZap(Ballistica attack) {}
		public void onHit(MagesStaff staff, Char attacker, Char defender, int damage) {}

		@Override
		public String info() {
			return "";
		}
	}
	
	protected static CellSelector.Listener zapper = new  CellSelector.Listener() {
		
		@Override
		public void onSelect( Integer target ) {
			
			if (target != null) {
				
				//FIXME this safety check shouldn't be necessary
				//it would be better to eliminate the curItem static variable.
				final Wand curWand;
				if (curItem instanceof Wand) {
					curWand = (Wand) Wand.curItem;
				} else {
					return;
				}

				final Ballistica shot = new Ballistica( curUser.pos, target, curWand.collisionProperties(target),
						curWand.ballisticIgnoreStopIds());
				int cell = shot.collisionPos;
				
				if (target == curUser.pos || cell == curUser.pos) {
					if (target == curUser.pos && curUser.hasTalent(Talent.SHIELD_BATTERY)){

						if (curUser.buff(MagicImmune.class) != null){
							GLog.w( Messages.get(Wand.class, "no_magic") );
							return;
						}

						if (curWand.curCharges == 0){
							GLog.w( Messages.get(Wand.class, "fizzles") );
							return;
						}

						float shield = curUser.HT * (0.04f*curWand.curCharges);
						if (curUser.pointsInTalent(Talent.SHIELD_BATTERY) == 2) shield *= 1.5f;
						//飘字显示实际生效值（含治疗护盾词条增幅）
						Barrier batteryBarrier = Buff.affect(curUser, Barrier.class);
						batteryBarrier.setShield(Math.round(shield));
						curUser.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(batteryBarrier.shielding()), FloatingText.SHIELDING);
						//宝可梦模式：储能护盾同样给宠物护盾
						com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetTalentSupport
								.givePetShield( Math.round(shield) );
						curWand.curCharges = 0;
						curUser.sprite.operate(curUser.pos);
						Sample.INSTANCE.play(Assets.Sounds.CHARGEUP);
						ScrollOfRecharging.charge(curUser);
						updateQuickslot();
						curUser.spendAndNext(Actor.TICK);
						return;
					}
					GLog.i( Messages.get(Wand.class, "self_target") );
					return;
				}

				curUser.sprite.zap(cell);

				//attempts to target the cell aimed at if something is there, otherwise targets the collision pos.
				if (Actor.findChar(target) != null)
					QuickSlotButton.target(Actor.findChar(target));
				else
					QuickSlotButton.target(Actor.findChar(cell));
				
				if (curWand.tryToZap(curUser, target)) {
					
					//圣骑士铠甲：使用法杖施放时触发守护/赐福状态
					com.shatteredpixel.shatteredpixeldungeon.items.armor.PaladinArmor.onWandCast( curUser );
					
					curUser.busy();

					//传奇天赋：迅捷步伐（施放法杖也算一次攻击，叠加 10 层）
					if (curUser == Dungeon.hero){
						com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onAttack( (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero)curUser );
					}

					//backup barrier logic
					//This triggers before the wand zap, mostly so the barrier helps vs skeletons
					if (curUser.hasTalent(Talent.BACKUP_BARRIER)
							&& curWand.curCharges == curWand.chargesPerCast()
							&& curWand.charger != null && curWand.charger.target == curUser){

						//regular. If hero owns wand but it isn't in belongings it must be in the staff
						if (curUser.heroClass == HeroClass.MAGE && !curUser.belongings.contains(curWand)){
							//grants 3/5 shielding
							int shieldToGive = 1 + 2 * Dungeon.hero.pointsInTalent(Talent.BACKUP_BARRIER);
							//飘字显示实际生效值（含治疗护盾词条增幅）
							Barrier backupBarrier = Buff.affect(Dungeon.hero, Barrier.class);
							backupBarrier.setShield(shieldToGive);
							Dungeon.hero.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(backupBarrier.shielding()), FloatingText.SHIELDING);
							//宝可梦模式：备用屏障同样给宠物护盾
							com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetTalentSupport
									.givePetShield( shieldToGive );

						//metamorphed. Triggers if wand is highest level hero has
						} else if (curUser.heroClass != HeroClass.MAGE) {
							boolean highest = true;
							for (Item i : curUser.belongings.getAllItems(Wand.class)){
								if (i.level() > curWand.level()){
									highest = false;
								}
							}
							if (highest){
								//grants 3/5 shielding
								int shieldToGive = 1 + 2 * Dungeon.hero.pointsInTalent(Talent.BACKUP_BARRIER);
								//飘字显示实际生效值（含治疗护盾词条增幅）
								Barrier metaBarrier = Buff.affect(Dungeon.hero, Barrier.class);
								metaBarrier.setShield(shieldToGive);
								Dungeon.hero.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(metaBarrier.shielding()), FloatingText.SHIELDING);
								//宝可梦模式：备用屏障同样给宠物护盾
								com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetTalentSupport
										.givePetShield( shieldToGive );
							}
						}
					}
					
					if (curWand.cursed){
						if (!curWand.cursedKnown){
							GLog.n(Messages.get(Wand.class, "curse_discover", curWand.name()));
						}
						CursedWand.cursedZap(curWand,
								curUser,
								new Ballistica(curUser.pos, target, Ballistica.MAGIC_BOLT),
								new Callback() {
									@Override
									public void call() {
										curWand.wandUsed();
									}
								});
					} else {
						//词条挑战：㊼ 双重飞弹——在施法瞬间与第一发同时掷点并生成第二发；
						//落点用本次真实弹道的首个阻挡格（cell = shot.collisionPos），不再等第一发命中后
						//拿旧格补射（怪物走位后会落在移动前的空地、且路径上的单位不参与阻挡）。
						float dblBolt = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats
								.doubleBoltChance(curWand);
						com.shatteredpixel.shatteredpixeldungeon.actors.Char dblBoltAim =
								com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(cell);
						final boolean dblBoltProc = dblBolt > 0f
								&& curWand instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.DamageWand
								&& dblBoltAim != null && dblBoltAim != curUser
								&& dblBoltAim.alignment == com.shatteredpixel.shatteredpixeldungeon.actors.Char.Alignment.ENEMY
								&& Random.Float() < dblBolt;
						final int dblBoltDamage = dblBoltProc
								? Math.max(1, Math.round(
									((com.shatteredpixel.shatteredpixeldungeon.items.wands.DamageWand) curWand).damageRoll() * 0.5f))
								: 0;
						if (dblBoltProc){
							MagicMissile.boltFromChar(curUser.sprite.parent, MagicMissile.MAGIC_MISSILE,
									curUser.sprite, cell, null);
						}
						curWand.fx(shot, new Callback() {
							public void call() {
								com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CaptiveHand.withHeroControl(curUser, ()->curWand.onZap(shot));
								//词条挑战：㊽ 双重施法——按 X% 概率把本次法术的"生效"入口再走一遍（不额外消耗充能）。
								//onZap 即各法杖的实际结算口（fx 只做表现与几何），故重放它 = 再施放一次；onZap 内不消耗充能、无状态副作用。
								float dblCast = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.doubleCastChance(curWand);
								if (dblCast > 0f && Random.Float() < dblCast){
									com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CaptiveHand.withHeroControl(curUser, ()->curWand.onZap(shot));
								}
								//传奇天赋：迅捷步伐 / 黑暗收割 / 艾黎（法杖命中后触发）
								if (curUser == com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero){
									com.shatteredpixel.shatteredpixeldungeon.actors.Char zapHit = com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar( cell );
									//命中目标必须是敌对单位（BUG 251）：召唤/升级/治疗类法杖（哨卫法杖等）在 onZap 里
									//会在该格生成或占用友军（ALLY，如哨位），若不判阵营，法杖元素附伤（27/28 火/毒）
									//与毁灭陨石/火焰打击等附加词条效果会把自家召唤物当目标打死（同 BUG 150 口径）。
									if (zapHit != null && zapHit != curUser
										&& zapHit.alignment == com.shatteredpixel.shatteredpixeldungeon.actors.Char.Alignment.ENEMY){
										com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onRangedHit( curUser, zapHit );
										//强化石·牧师方向B【暗影法球】：法杖（含所有魔法飞弹）远程命中敌人 → 发射影球。
										//该块在 onZap（伤害已结算）之后执行，zapHit 为 Actor.findChar 的重新取值：
										//敌人已被击杀时 findChar 返回 null（Char.die 会移出 Actor），故此处的存活判定
										//天然满足「只要没有致死敌人就飞过去一个」。
										if (zapHit.isAlive()){
											com.shatteredpixel.shatteredpixeldungeon.actors.cleric.ClericStoneFuncs.onRangedHit( Dungeon.hero, zapHit );
										}
										//词条挑战：法杖元素附伤（27/28）——魔杖不走 Weapon.proc，释放时在此结算
										int wandFire = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.fireBonus(curWand);
										if (wandFire > 0){
											zapHit.damage( wandFire, com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.fireDamageSource() );
										}
										if (zapHit.isAlive()){
											int wandPoison = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.poisonBonus(curWand);
											if (wandPoison > 0){
												zapHit.damage( wandPoison, com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.poisonDamageSource() );
											}
										}
										//词条挑战：㊼ 双重飞弹——第二发已在施法瞬间与第一发同时飞出（见上方），
										//此处只结算其 50% 伤害；命中对象取阻挡格上的敌对单位（首发已击杀则自然为空）。
										if (dblBoltProc){
											com.shatteredpixel.shatteredpixeldungeon.actors.Char boltHit =
													com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar( cell );
											if (boltHit != null && boltHit != curUser
													&& boltHit.alignment == com.shatteredpixel.shatteredpixeldungeon.actors.Char.Alignment.ENEMY){
												boltHit.damage( dblBoltDamage, curWand );
											}
										}
										//词条挑战·第三期（49~53）：毁灭陨石/火焰打击/冰冻斩击/藤蔓打击/嘲讽（法杖触发，含内置冷却）
										if (zapHit.isAlive()){
											com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixCombatFuncs
													.onWandZap(curWand, (com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) curUser, zapHit);
										}
									}
								}
								if (Random.Float() < WondrousResin.extraCurseEffectChance()){
									WondrousResin.forcePositive = true;
									CursedWand.cursedZap(curWand,
											curUser,
											new Ballistica(curUser.pos, target, Ballistica.MAGIC_BOLT), new Callback() {
												@Override
												public void call() {
													WondrousResin.forcePositive = false;
													curWand.wandUsed();
												}
											});
								} else {
									curWand.wandUsed();
								}
							}
						});

					}
					curWand.cursedKnown = true;
					
				}
				
			}
		}
		
		@Override
		public String prompt() {
			return Messages.get(Wand.class, "prompt");
		}
	};
	
	public class Charger extends Buff {
		
		private static final float BASE_CHARGE_DELAY = 10f;
		private static final float SCALING_CHARGE_ADDITION = 40f;
		private static final float NORMAL_SCALE_FACTOR = 0.875f;

		private static final float CHARGE_BUFF_BONUS = 0.25f;

		float scalingFactor = NORMAL_SCALE_FACTOR;

		@Override
		public boolean attachTo( Char target ) {
			if (super.attachTo( target )) {
				//if we're loading in and the hero has partially spent a turn, delay for 1 turn
				if (target instanceof Hero && Dungeon.hero == null && cooldown() == 0 && target.cooldown() > 0) {
					spend(TICK);
				}
				return true;
			}
			return false;
		}
		
		@Override
		public boolean act() {
			//死亡弹幕：充能禁用期间停止一切自然回充（部分充能也冻结）
			if (chargeGainBlocked(target)){
				spend( TICK );
				return true;
			}
			if (curCharges < maxCharges && target.buff(MagicImmune.class) == null)
				recharge();
			
			while (partialCharge >= 1 && curCharges < maxCharges) {
				partialCharge--;
				curCharges++;
				updateQuickslot();
			}
			
			if (curCharges == maxCharges){
				partialCharge = 0;
			}
			
			spend( TICK );
			
			return true;
		}

		private void recharge(){
			int missingCharges = maxCharges - curCharges;
			missingCharges = Math.max(0, missingCharges);

			float turnsToCharge = (float) (BASE_CHARGE_DELAY
					+ (SCALING_CHARGE_ADDITION * Math.pow(scalingFactor, missingCharges)));

			//克苏鲁最终BOSS战：战斗极长，LockedFloor 50/20 回合窗口必耗尽导致整场停充——
			//该层法杖充能不受 LockedFloor 影响（自然回血仍按原版设定停摆，2026-11-03 修复）
			boolean bossFloorChargeOverride = Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.FinaleBossLevel;

			if (Regeneration.regenOn() || bossFloorChargeOverride)
				partialCharge += (1f/turnsToCharge) * RingOfEnergy.wandChargeMultiplier(target)
						//词条挑战：充能速度（17）——法杖本体词条也参与合算（法杖不在装备槽）
						* com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.chargeMultiplier(Wand.this)
						//恶魔法师·邪恶碎片法阵：阵内初始法杖充能速度 +15%
						* com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs
								.initialStaffRechargeMultiplier(target, Wand.this);

			for (Recharging bonus : target.buffs(Recharging.class)){
				if (bonus != null && bonus.remainder() > 0f) {
					partialCharge += CHARGE_BUFF_BONUS * bonus.remainder();
				}
			}
		}
		
		public Wand wand(){
			return Wand.this;
		}

		public void gainCharge(float charge){
			//死亡弹幕：充能禁用期间，食物/雷电石/野生能量等直接给 Charger 回充的入口同样拦截
			if (chargeGainBlocked(target)) return;
			if (curCharges < maxCharges) {
				partialCharge += charge;
				while (partialCharge >= 1f) {
					curCharges++;
					partialCharge--;
				}
				if (curCharges >= maxCharges){
					partialCharge = 0;
					curCharges = maxCharges;
				}
				updateQuickslot();
			}
		}

		private void setScaleFactor(float value){
			this.scalingFactor = value;
		}
	}
}
