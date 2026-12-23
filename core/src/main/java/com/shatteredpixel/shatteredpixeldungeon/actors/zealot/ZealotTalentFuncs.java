/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 狂热信徒天赋效果统一调度。仅作用于 Dungeon.hero（heroClass == ZEALOT）。
 * T1：狼吞虎咽 Z_GORGE / 禁忌邪术 Z_FORBIDDEN / 去而往返 Z_RETURN / 流血之殇 Z_BLEED_WOE
 * T2：领域强化 Z_DOMAIN_BUFF / 宽广领域 Z_WIDE_DOMAIN / 滋养 Z_NOURISH / 血色之盾 Z_BLOOD_SHIELD / 破损的宗门秘典 Z_EXSANGUINE
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.zealot;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BloodCutBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EarthWakeTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SectNoteReplay;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RustedDagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BloodChakram;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

public final class ZealotTalentFuncs {

	private ZealotTalentFuncs(){
	}

	public static boolean isZealot( Hero hero ){
		//本职业，或经"蜕变秘卷"获得狂热信徒天赋的其他职业（各效果内部再按 hasTalent 判定）
		return hero != null && hero.isClassOrMeta( HeroClass.ZEALOT );
	}

	public static boolean isMelee( Hero hero ){
		return !(hero.belongings.attackingWeapon() instanceof MissileWeapon)
				&& !(hero.belongings.attackingWeapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow);
	}

	/**
	 * 攻击伤害修正（近战与投掷通用，由 Talent.onAttackProc 调用）。
	 * 流血之殇：对带流血效果的敌人造成额外伤害。
	 */
	public static int onAttackProc( Hero hero, Char enemy, int dmg ){

		//狂暴药剂：狂暴期间攻击力固定+25%（全职业生效）
		if (hero != null && hero.buff( PotionBerserk.class ) != null){
			//强化石·战士×狂战士「怒气狂魔」：狂暴 buff 属性对自身提升 15%/25%/40%
			dmg = Math.round( dmg * 1.25f * com.shatteredpixel.shatteredpixeldungeon.actors.warrior.BerserkerRageFuncs
					.catalystAmpMult( hero ) );
		}

		if (!isZealot( hero )) return dmg;

		//流血之殇：自身对带有流血效果的敌人造成额外伤害
		if (hero.hasTalent( Talent.Z_BLEED_WOE )
				&& enemy.buff(BloodCutBuff.class) != null){
			dmg += hero.pointsInTalent( Talent.Z_BLEED_WOE ) == 1
				? Random.Int(1, 3) : Random.Int(2, 5);
		}

		//统一狂暴：嗜血狂暴攻击力提升（+25%/+30%/+35%，Z_BLOODTHIRST覆盖）
		if (hero.buff( BerserkBuff.class ) != null){
			dmg = Math.round( dmg * berserkDamageMult( hero ) );
		}

		//终极狂暴：处决（对生命<30%目标增伤）+ 永无停止之日转移攻击加成
		if (BerserkBuff.berserkType( hero ) == 1){
			float mult = berserkExecuteMult( hero, enemy ) * endlessTransferMult( hero );
			if (mult > 1f){
				dmg = Math.round( dmg * mult );
			}
		}

		return dmg;
	}

	/**
	 * 近战命中后效果（Char.attack 命中块调用）：
	 * - 狼吞虎咽：血量低于60%食用食物后，接下来3/5次攻击命中恢复1点生命
	 * - 流血之殇：近战攻击15%/30%概率附带流血4回合
	 * - 宽广领域：攻击命中敌人后，领域范围+1，每回合耗能降低，持续10/12回合
	 */
	public static void onMeleeHit( Hero hero, Char enemy, int dmg, boolean attackEffect ){

		if (!isZealot( hero )) return;

		//狼吞虎咽 / 流血之殇属「攻击特效」：多段攻击的"无特效额外段"（attackEffect=false）不触发；
		//宽广领域 / 嗜血疯狂累计 / 终极狂暴横斩不算攻击特效，照常每段执行。

		//狼吞虎咽：命中回复（全程触发，无论近战远程）
		if (attackEffect && hero.hasTalent( Talent.Z_GORGE )){
			GorgeTracker tracker = hero.buff( GorgeTracker.class );
			if (tracker != null && tracker.charges > 0){
				int heal = 1;
				hero.heal( heal );
				hero.sprite.showStatus( CharSprite.POSITIVE, "+" + heal );
				tracker.charges--;
				if (tracker.charges <= 0) tracker.detach();
			}
		}

		//流血之殇：近战攻击概率附带流血4回合
		if (attackEffect
				&& hero.hasTalent( Talent.Z_BLEED_WOE )
				&& isMelee( hero )
				&& Random.Int(100) < 15 * hero.pointsInTalent( Talent.Z_BLEED_WOE )
				&& enemy.isAlive()){
			BloodCutBuff bleed = Buff.affect( enemy, BloodCutBuff.class );
			//免疫/正在阶段转换的BOSS（如天狗）会拒绝附加buff，Buff.append返回的实例target为null，跳过防止NPE
			if (bleed != null && bleed.target != null){
				bleed.setLeft( 4f );
			}
		}

		//宽广领域：攻击命中后获得领域强化buff（持续10/12回合）；嗜血疯狂者替换为狂暴溅射
		if (hero.hasTalent( Talent.Z_WIDE_DOMAIN )){
			if (!isBloodMadman( hero )){
				Buff.affect( hero, WideDomainBuff.class, 10f + 2*(hero.pointsInTalent( Talent.Z_WIDE_DOMAIN )-1) );
			} else {
				//狂暴期间命中敌人：对其1格范围(8邻格)其他敌人造成25%/40%溅射伤害
				onWideDomainSplash( hero, enemy, dmg );
			}
		}

		//禁忌邪术·嗜血疯狂者：狂暴期间每次命中（近战/投掷）结算有效伤害累计，每满10点+1/+2临时最大生命
		onBerserkForbiddenAccum( hero, dmg );

		//终极狂暴：横斩（对目标周围8格敌人溅射）
		onBerserkCleave( hero, enemy, dmg );
	}

	//击杀钩子（Mob.die / 英雄阵营击杀记账处调用）
	public static void onZealotKill( Hero hero, Char enemy ){
		if (hero == null) return;
		//吞噬：狂暴期间击杀敌人恢复锈蚀小刀充能
		onKill( hero, enemy );
	}

	//======================================================================

	//狼吞虎咽追踪：食用食物时若血量<60%挂载，记录剩余命中次数
	public static class GorgeTracker extends Buff {

		public int charges = 0;

		@Override
		public boolean act() {
			//持续buff不衰减，charges归零后由外部detach
			spend( Float.MAX_VALUE );
			return true;
		}

		@Override
		public String toString() {
			return Messages.get( this, "name" );
		}

		private static final String CHARGES = "charges";
		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( CHARGES, charges );
		}
		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			charges = bundle.getInt( CHARGES );
		}
	}

	//宽广领域buff：10/12回合内领域范围+1、每回合耗能降低
	public static class WideDomainBuff extends FlavourBuff {
		{
			//时长在affect时设置
		}

		@Override
		public String toString() {
			return Messages.get( this, "name" );
		}

		@Override
		public void detach() {
			super.detach();
			if (Dungeon.hero != null && Dungeon.hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BloodDomainBuff.class ) != null){
				GLog.i( Messages.get( this, "fade" ) );
			}
		}
	}

	//获取宽广领域剩余回合（用于BloodDomainBuff结算耗能）；嗜血疯狂者替换为狂暴溅射，不生效
	public static boolean wideDomainActive( Hero hero ){
		return hero != null && !isBloodMadman( hero )
				&& hero.hasTalent( Talent.Z_WIDE_DOMAIN )
				&& hero.buff( WideDomainBuff.class ) != null;
	}

	//宽广领域耗能减少：+1 = -2%，+2 = -3%（嗜血疯狂者不生效，返回原耗能）
	public static float wideDomainCost( Hero hero ){
		if (!wideDomainActive( hero )) return 10f;
		if (hero.pointsInTalent( Talent.Z_WIDE_DOMAIN ) == 1) return 9.8f;
		return 9.7f;
	}

	//宽广领域·嗜血疯狂者：狂暴期间命中敌人时，对其1格范围其他敌人造成溅射伤害（+1=25%，+2=40%）
	public static void onWideDomainSplash( Hero hero, Char enemy, int dmg ){
		if (!isBloodMadman( hero ) || !inAnyBerserk( hero )) return;
		if (dmg <= 0) return;
		float ratio = hero.pointsInTalent( Talent.Z_WIDE_DOMAIN ) == 1 ? 0.25f : 0.40f;
		int splash = Math.round( dmg * ratio );
		if (splash <= 0) return;
		for (int n : com.watabou.utils.PathFinder.NEIGHBOURS8){
			int c = enemy.pos + n;
			if (c < 0 || c >= Dungeon.level.length()) continue;
			Char near = Actor.findChar( c );
			if (near == null || near.alignment != Char.Alignment.ENEMY || near == enemy) continue;
			try {
				if (near.isAlive()){
					near.damageFromPhysicalAttack( splash, hero );
				}
			} catch (Throwable t){
				//逐目标异常保护
			}
		}
	}

	//======================================================================

	//禁忌邪术：领域伤害吸取敌人最大生命，增加自身临时最大生命
	//在 BloodDomainBuff 结算各位敌人后调用；嗜血疯狂者替换为狂暴伤害累计（onBerserkForbiddenAccum）
	public static void onDomainDamage( Char enemy ){
		Hero hero = Dungeon.hero;
		if (!isZealot( hero ) || !hero.hasTalent( Talent.Z_FORBIDDEN ) || !enemy.isAlive()) return;
		if (isBloodMadman( hero )) return; //疯狂者：狂暴期间改为每10实际伤害+1/+2临时最大生命

		int amount = hero.pointsInTalent( Talent.Z_FORBIDDEN );
		//吸取敌人最大生命
		enemy.HT = Math.max( 1, enemy.HT - amount );
		enemy.HP = Math.min( enemy.HP, enemy.HT );
		//增加自身临时最大生命（8回合后过期回落）
		ForbiddenHTBuff buff = Buff.affect( hero, ForbiddenHTBuff.class );
		buff.boost += amount;
		buff.left = 8f;
		hero.updateHT( true );
		BuffIndicator.refreshHero();
	}

	//禁忌邪术临时最大生命buff：boost值挂Hero.updateHT
	public static class ForbiddenHTBuff extends Buff {
		public int boost = 0;
		public float left = 8f;

		@Override
		public boolean act() {
			left--;
			if (left <= 0) {
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public void detach() {
			super.detach();
			if (Dungeon.hero != null) Dungeon.hero.updateHT( false );
		}

		@Override
		public int icon() {
			return BuffIndicator.HEART;
		}

		@Override
		public void tintIcon( Image icon ) {
			icon.hardlight( 1f, 0.4f, 0.3f );
		}

		@Override
		public String iconTextDisplay() {
			return "+" + boost;
		}

		@Override
		public String toString() {
			return "禁忌邪术";
		}

		@Override
		public String name() {
			return toString();
		}

		@Override
		public String desc() {
			return "你的最大生命因禁忌邪术临时提升 " + boost + " 点，剩余 " + (int) Math.ceil( left ) + " 回合后回落。";
		}

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( "boost", boost );
			bundle.put( "left", left );
		}
		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			boost = bundle.getInt( "boost" );
			left = bundle.getFloat( "left" );
		}
	}

	//禁忌邪术·嗜血疯狂者：狂暴期间每造成10点实际伤害（近战/投掷），增加1/2点临时最大生命，持续到狂暴结束
	//累计余数（不满10点）保留不清零，狂暴结束时由 BerserkBuff.detach() 移除
	public static void onBerserkForbiddenAccum( Hero hero, int dmg ){
		if (!isBloodMadman( hero ) || !hero.hasTalent( Talent.Z_FORBIDDEN )) return;
		if (!inAnyBerserk( hero ) || dmg <= 0) return;
		BerserkHTBuff buff = hero.buff( BerserkHTBuff.class );
		if (buff == null){
			buff = Buff.affect( hero, BerserkHTBuff.class );
		}
		int pts = hero.pointsInTalent( Talent.Z_FORBIDDEN );
		buff.acc += dmg;
		while (buff.acc >= 10){
			buff.acc -= 10;
			buff.boost += pts;
			hero.updateHT( true );
			BuffIndicator.refreshHero();
			hero.sprite.showStatus( CharSprite.POSITIVE, "+" + pts + " HP" );
		}
	}

	//禁忌邪术·疯狂者临时最大生命buff：boost挂在Hero.updateHT，持续到狂暴结束
	public static class BerserkHTBuff extends Buff {
		public int boost = 0;
		public int acc = 0; //未满10点的累计伤害余数

		@Override
		public boolean act() {
			spend( Float.MAX_VALUE );
			return true;
		}

		@Override
		public void detach() {
			super.detach();
			if (Dungeon.hero != null) Dungeon.hero.updateHT( false );
		}

		@Override
		public int icon() {
			return BuffIndicator.HEART;
		}

		@Override
		public void tintIcon( Image icon ) {
			icon.hardlight( 1f, 0.4f, 0.3f );
		}

		@Override
		public String iconTextDisplay() {
			return "+" + boost;
		}

		@Override
		public String toString() {
			return "禁忌邪术";
		}

		@Override
		public String name() {
			return toString();
		}

		@Override
		public String desc() {
			int pts = (target instanceof Hero && ((Hero) target).hasTalent( Talent.Z_FORBIDDEN ))
					? ((Hero) target).pointsInTalent( Talent.Z_FORBIDDEN ) : 1;
			return "嗜血疯狂者：狂暴期间每造成10点实际伤害（近战/投掷），提升 " + pts + " 点临时最大生命值，当前已提升 " + boost + " 点，持续到狂暴结束。";
		}

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( "boost", boost );
			bundle.put( "acc", acc );
		}
		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			boost = bundle.getInt( "boost" );
			acc = bundle.getInt( "acc" );
		}
	}

	//领域强化：范围内友军防御。BloodDomainBuff 结算时对范围内友军调用；嗜血疯狂者替换为狂暴期自身防御
	public static int domainDefenseBonus( Hero hero ){
		if (!isZealot( hero ) || !hero.hasTalent( Talent.Z_DOMAIN_BUFF )) return 0;
		if (isBloodMadman( hero )) return 0; //疯狂者：不再给友军加防御，改狂暴期自身防御
		if (hero.pointsInTalent( Talent.Z_DOMAIN_BUFF ) == 1) return 1; //+1：友军防御固定1
		return Random.IntRange( 1, 2 ); //+2：友军防御随机1~2
	}

	//领域强化·嗜血疯狂者：狂暴期间自身防御加成（+1=固定1，+2=随机1~3），Hero.defenseSkill挂钩
	public static int berserkDomainDefense( Hero hero ){
		if (!isBloodMadman( hero ) || !hero.hasTalent( Talent.Z_DOMAIN_BUFF )) return 0;
		if (!inAnyBerserk( hero )) return 0;
		if (hero.pointsInTalent( Talent.Z_DOMAIN_BUFF ) == 1) return 1;
		return Random.IntRange( 1, 3 );
	}

	//======================================================================

	//滋养：血滴子命中流血敌人30%概率恢复1耐久；击杀敌人恢复1耐久；击杀返回时获得护盾
	public static void onChakramHit( Char enemy, BloodChakram chakram ){
		Hero hero = Dungeon.hero;
		if (!isZealot( hero ) || !hero.hasTalent( Talent.Z_NOURISH )) return;

		//真实耐久载体：投掷时 cast→detach→split 会生成 durability 恒=MAX 的投掷副本并挂 parent=源堆，
		//每次投掷耐久实际由源堆扣减；修复必须作用到源堆才真正生效（否则修的是恒满耐久的副本，毫无作用）
		MissileWeapon target = chakram;
		while (target.parent != null){
			target = target.parent;
		}

		if (enemy.buff( BloodCutBuff.class ) != null && Random.Float() < 0.30f){
			target.repair( target.durabilityPerUse() );
		}

		if (!enemy.isAlive()){
			//滋养击杀恢复：+1恢复1次使用量、+2恢复2次使用量（按天赋点数翻倍）
			target.repair( target.durabilityPerUse() * hero.pointsInTalent( Talent.Z_NOURISH ) );
			nourishKillShield( hero );
		}
	}

	//滋养：宗门神器击杀敌人时同样获得护盾（不计耐久，神器永不损耗）
	public static void onTenguHit( Char enemy ){
		Hero hero = Dungeon.hero;
		if (!isZealot( hero ) || !hero.hasTalent( Talent.Z_NOURISH )) return;
		if (!enemy.isAlive()){
			nourishKillShield( hero );
		}
	}

	//滋养击杀护盾：2回合后每回合衰减1
	private static void nourishKillShield( Hero hero ){
		int shield = hero.pointsInTalent( Talent.Z_NOURISH ) == 1 ? 4 : 8;
		ShieldBuff buff = Buff.affect( hero, NourishShield.class );
		buff.incShield( shield );
		hero.sprite.showStatus( CharSprite.POSITIVE, "+" + shield );
	}

	//滋养护盾：2回合后每回合衰减1
	public static class NourishShield extends ShieldBuff {
		private float delay = 2f;

		@Override
		public boolean act() {
			if (delay > 0){
				delay--;
				spend( TICK );
				return true;
			}
			decShield( 1 );
			if (shielding() <= 0){
				detach();
			} else {
				spend( TICK );
			}
			return true;
		}

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( "delay", delay );
		}
		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			delay = bundle.getFloat( "delay" );
		}
	}

	//===============去而往返：投掷武器返回 ===============

	//去而往返：投掷武器命中后返回（血滴子概率更高）；宗门神器按血滴子判定
	public static boolean shouldReturn( Hero hero, Class<? extends MissileWeapon> cls ){
		if (!isZealot( hero ) || !hero.hasTalent( Talent.Z_RETURN )) return false;

		if (cls == BloodChakram.class || cls == com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SectArtifact.class){
			//血滴子/宗门神器：+1 = 90%，+2 = 100%
			float ch = hero.pointsInTalent( Talent.Z_RETURN ) == 1 ? 0.90f : 1.0f;
			return Random.Float() < ch;
		} else {
			//其他投掷：+1 = 40%，+2 = 60%
			float ch = hero.pointsInTalent( Talent.Z_RETURN ) == 1 ? 0.40f : 0.60f;
			return Random.Float() < ch;
		}
	}

	//===============血色之盾：流血成长护盾 ===============

	//每次有敌人受到流血伤害时，狂热信徒获得1/2护盾（可叠加，持续到下层）
	public static void onBleedDamageDealt( Char target ){
		Hero hero = Dungeon.hero;
		if (hero == null || !isZealot( hero ) || !hero.hasTalent( Talent.Z_BLOOD_SHIELD )) return;

		int shield = hero.pointsInTalent( Talent.Z_BLOOD_SHIELD );
		ShieldBuff buff = Buff.affect( hero, BloodShield.class );
		buff.incShield( shield );
	}

	//血色之盾：护盾持续到下一层（不随时间衰减）
	public static class BloodShield extends ShieldBuff {

		private int depth = -1;

		@Override
		public void onAdd() {
			super.onAdd();
			if (depth == -1) depth = Dungeon.depth;
		}

		@Override
		public boolean act() {
			//不随时间衰减，仅由跨层逻辑移除
			if (Dungeon.depth != depth){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			depth = bundle.getInt( "depth" );
			if (depth == -1) depth = Dungeon.depth;
		}
		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( "depth", depth );
		}
	}

	//===============破损的宗门秘典（原无血者）：卷轴充能 ===============

	//破损的宗门秘典：真实卷轴读取后调用（Scroll.readAnimation 内、!anonymous 门后，法术/咒书投射不触发）。
	//+1：每4次（天狗3次）可复制卷轴后，下次使用卷轴效果复制一次（共触发2次；不可复制升级/鉴定/驱邪，天狗仅不可复制升级）
	//+2（覆盖+1）：基础每3次后下次使用返还该卷轴（不排除卷轴）；天狗每2次后下次使用效果复制一次（不可复制升级）
	public static void onScrollTomeUsed( Hero hero, Class<?extends Item> cls ){

		if (!isZealot( hero ) || !hero.hasTalent( Talent.Z_EXSANGUINE )) return;
		if (!(Scroll.class.isAssignableFrom( cls ))) return;

		ScrollTomeTracker tracker = hero.buff( ScrollTomeTracker.class );
		if (tracker == null){
			tracker = Buff.affect( hero, ScrollTomeTracker.class );
		}

		if (tracker.ready){
			//已充能：本次使用触发效果（不可复制的卷轴不消耗充能，保留至下一次）
			if (tomeEligible( hero, cls )){
				tracker.ready = false;
				tracker.uses = 0;
				if (tomeRefund( hero )){
					//+2 基础：返还使用的卷轴
					Scroll refund = (Scroll) Reflection.newInstance( cls );
					refund.collect();
					GLog.p( Messages.get( ScrollTomeTracker.class, "refund" ) );
				} else {
					//复制一次（下次卷轴效果重复/间隔1回合）：当回合已正常释放1次，
					//记录待重放卷轴类，下一回合由 SectNoteReplay 再重放一次，避免同帧重叠。
					SectNoteReplay.schedule( hero, cls );
					GLog.i( Messages.get( ScrollTomeTracker.class, "duplicate" ) );
				}
			}
		} else {
			//未充能：仅可复制的卷轴计入次数
			if (tomeEligible( hero, cls )){
				tracker.uses++;
				if (tracker.uses >= tomeThreshold( hero )){
					tracker.uses = 0;
					tracker.ready = true;
					GLog.i( Messages.get( ScrollTomeTracker.class, "ready" ) );
				}
			}
		}
	}

	//充能阈值：+1基础4/天狗3；+2基础3/天狗2
	private static int tomeThreshold( Hero hero ){
		if (hero.pointsInTalent( Talent.Z_EXSANGUINE ) >= 2){
			return hero.subClass == HeroSubClass.TENGU ? 2 : 3;
		}
		return hero.subClass == HeroSubClass.TENGU ? 3 : 4;
	}

	//+2 基础为返还，其余为复制
	private static boolean tomeRefund( Hero hero ){
		return hero.pointsInTalent( Talent.Z_EXSANGUINE ) >= 2
				&& hero.subClass != HeroSubClass.TENGU;
	}

	//可触发/计入次数的卷轴判定
	private static boolean tomeEligible( Hero hero, Class<?extends Item> cls ){
		//升级卷轴在任何情况下（复制/返还）均不可触发、不计入次数，也不消耗充能
		if (cls == ScrollOfUpgrade.class) return false;
		if (tomeRefund( hero )){
			//+2 基础返还：除升级卷轴外，不排除其他卷轴（返还不涉及 actor 线程重放）
			return true;
		}
		//复制：只有能在 actor 线程安全重放的卷轴才可复制，否则充能白耗
		//（鉴定/驱邪/变化/升级等需选物品的卷轴，以及预知/注魔/变化/神秘等需弹窗的卷轴）
		return SectNoteReplay.replayable( cls );
	}

	//卷轴充能追踪：记录已使用次数与是否已充能（复活持久，绑定永久天赋）
	public static class ScrollTomeTracker extends Buff {

		public int uses = 0;
		public boolean ready = false;

		{
			revivePersists = true;
		}

		@Override
		public boolean act() {
			spend( Float.MAX_VALUE );
			return true;
		}

		@Override
		public String toString() {
			return Messages.get( this, "name" );
		}

		private static final String USES = "uses";
		private static final String READY = "ready";
		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( USES, uses );
			bundle.put( READY, ready );
		}
		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			uses = bundle.getInt( USES );
			ready = bundle.getBoolean( READY );
		}
	}

	//===============狼吞虎咽：食用食物 ===============

	//狼吞虎咽：食用食物后若血量低于60%，接下来3/5次攻击命中恢复1生命；食物只花1回合
	public static void onFoodEaten( Hero hero ){
		if (!isZealot( hero ) || !hero.hasTalent( Talent.Z_GORGE )) return;

		if (hero.HP / (float)hero.HT < 0.6f){
			GorgeTracker tracker = Buff.affect( hero, GorgeTracker.class );
			tracker.charges = 3 + 2 * (hero.pointsInTalent( Talent.Z_GORGE ) - 1);
		}
	}

	//狼吞虎咽：食物只花1回合（Food.eatingTime 挂钩，返回true表示跳过原版耗时）
	public static boolean gorgeQuickEat( Hero hero ){
		return isZealot( hero ) && hero.hasTalent( Talent.Z_GORGE );
	}

	//===============宗门神器弹种（天狗 T3）===============

	//宗门神器联动（去而往返/滋养）已由 shouldReturn/onTenguHit 实现，见上文

	//电手雷伤害加成：随武器等级 +1~3（每级）
	public static int elecDamageBonus( Hero hero ){
		if (hero == null) return 0;
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SectArtifact art =
				(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SectArtifact) hero.belongings.getItem(
						com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SectArtifact.class);
		if (art == null) return 0;
		return Random.IntRange(1, 3) * Math.max(0, art.level());
	}

	//爆炸伤害加成：随武器等级 +3~6（每级）；天狗[Z_BLAST]额外增加固定伤害
	public static int blastDamageBonus( Hero hero ){
		if (hero == null) return 0;
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SectArtifact art =
				(com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SectArtifact) hero.belongings.getItem(
						com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SectArtifact.class);
		if (art == null) return 0;
		int bonus = Random.Int(3, 7) * Math.max(0, art.level());
		int pts = hero.pointsInTalent( Talent.Z_BLAST );
		if (pts == 1) bonus += Random.Int(2, 5);
		else if (pts == 2) bonus += Random.Int(5, 9);
		else if (pts == 3) bonus += Random.Int(7, 13);
		return bonus;
	}

	//===============投掷健将（共有T3）：每命中3次，下次投掷+伤害+穿甲 ===============

	//投掷命中计数挂点（MissileWeapon.proc 命中后调用）
	public static void onThrowHit( Hero hero ){
		if (!isZealot( hero ) || !hero.hasTalent( Talent.Z_THROW_MASTER )) return;

		ThrowMasterTracker tracker = hero.buff( ThrowMasterTracker.class );
		if (tracker == null){
			tracker = Buff.affect( hero, ThrowMasterTracker.class );
		}
		tracker.hits++;
		if (tracker.hits >= 3){
			tracker.hits = 0;
			tracker.ready = true;
			BuffIndicator.refreshHero();
			GLog.i( Messages.get( ThrowMasterTracker.class, "ready" ) );
		}
	}

	//下次投掷伤害加成：+20%/+40%
	public static float throwMasterDamageBonus( Hero hero ){
		if (!isZealot( hero ) || !hero.hasTalent( Talent.Z_THROW_MASTER )) return 1f;
		ThrowMasterTracker tracker = hero.buff( ThrowMasterTracker.class );
		if (tracker != null && tracker.ready){
			tracker.ready = false;
			BuffIndicator.refreshHero();
			return hero.pointsInTalent( Talent.Z_THROW_MASTER ) == 1 ? 1.2f : 1.4f;
		}
		return 1f;
	}

	//下次投掷穿甲：+2/+4
	public static int throwMasterArmorPen( Hero hero ){
		if (!isZealot( hero ) || !hero.hasTalent( Talent.Z_THROW_MASTER )) return 0;
		ThrowMasterTracker tracker = hero.buff( ThrowMasterTracker.class );
		if (tracker != null && tracker.ready){
			return hero.pointsInTalent( Talent.Z_THROW_MASTER ) == 1 ? 2 : 4;
		}
		return 0;
	}

	//===============嗜血疯狂者（BLOOD_MADMAN）===============

	public static boolean isBloodMadman( Hero hero ){
		return hero != null && hero.heroClass == HeroClass.ZEALOT
				&& hero.subClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.BLOOD_MADMAN;
	}

	//吸血鬼：生命上限 -40%/-50%/-60%（Hero.updateHT 挂钩）
	public static float vampireHTFactor( Hero hero ){
		if (!isBloodMadman( hero ) || !hero.hasTalent( Talent.Z_VAMPIRE )) return 1f;
		switch (hero.pointsInTalent( Talent.Z_VAMPIRE )){
			case 1: default: return 0.60f;
			case 2: return 0.50f;
			case 3: return 0.40f;
		}
	}

	//吸血鬼：近战/投掷造成实际物理伤害后吸血（Char.attack 命中块调用）
	//普通模式：+1=18%/+2=26%/+3=35%；词条挑战模式下调为 +1=8%/+2=15%/+3=20%
	//嗜血狂暴额外吸血与吸血鬼天赋加算（+1=15%/+2=20%/+3=25%）
	public static void onAttackDealt( Hero hero, Char enemy, int dmg ){
		if (!isBloodMadman( hero ) || dmg <= 0) return;
		float heal = 0f;
		if (hero.hasTalent( Talent.Z_VAMPIRE )){
			//词条挑战模式：吸血比例整体下调（普通模式保持原值）
			boolean affix = Dungeon.isChallenged( com.shatteredpixel.shatteredpixeldungeon.Challenges.AFFIX_CHALLENGE );
			switch (hero.pointsInTalent( Talent.Z_VAMPIRE )){
				case 1: default: heal = affix ? 0.08f : 0.18f; break;
				case 2: heal = affix ? 0.15f : 0.26f; break;
				case 3: heal = affix ? 0.20f : 0.35f; break;
			}
		}
		//嗜血狂暴额外吸血（加算）
		heal += berserkLifesteal( hero );
		int amount = Math.round( dmg * heal );
		if (amount > 0 && hero.HP < hero.HT){
			//统一吸血入口：受饥饿/吸血疲劳限制，并统计吸血治疗量
			int healed = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LifestealFatigue.heal( hero, amount );
			if (healed > 0){
				hero.sprite.showStatus( CharSprite.POSITIVE, "+" + healed );
			}
		}
	}

	//吞噬：狂暴期间击杀敌人恢复锈蚀小刀充能（+1=2%/+2=3%/+3=4%，任意狂暴状态、任意击杀途径，无每层上限）
	//并重新获得霸体3回合（刷新回3回合，不叠加）
	public static void onKill( Hero hero, Char enemy ){
		if (!isBloodMadman( hero ) || !hero.hasTalent( Talent.Z_DEVOUR )) return;
		if (!inAnyBerserk( hero )) return;
		//霸体：狂暴期间击杀敌人重新获得3回合（即使未携带锈蚀小刀也生效）
		SuperArmorBuff.grant( hero );
		RustedDagger dagger = hero.belongings.getItem( RustedDagger.class );
		if (dagger == null) return;
		int pts = hero.pointsInTalent( Talent.Z_DEVOUR );
		float amount = pts == 1 ? 2f : (pts == 2 ? 3f : 4f);
		dagger.gainCharge( amount );
		hero.sprite.showStatus( CharSprite.POSITIVE, "+" + (int) amount + "%" );
	}

	//===============吞噬·霸体（SuperArmorBuff）===============

	/**
	 * 霸体：只无视控制类负面效果（麻痹/魅惑/眩晕/缠绕/睡眠/魔法睡眠/冻结），不免除任何伤害。
	 * 进入狂暴（嗜血/终极/药剂）时获得3回合；狂暴期间击杀敌人刷新回3回合（不叠加）。
	 * 拦截逻辑位于 Char.add()。
	 */
	public static class SuperArmorBuff extends Buff {

		public static final float DURATION = 3f;

		//剩余回合（持久化）
		private float left = DURATION;

		{
			type = buffType.POSITIVE;
			announced = true;
		}

		@Override
		public boolean act() {
			left--;
			if (left <= 0f){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		//获得/刷新霸体：无则挂载；已有则刷新回3回合（不叠加、不缩短）
		public static void grant( Hero hero ){
			if (hero == null) return;
			SuperArmorBuff b = hero.buff( SuperArmorBuff.class );
			if (b == null){
				b = Buff.affect( hero, SuperArmorBuff.class );
				b.left = DURATION;
			} else if (b.left < DURATION){
				b.left = DURATION;
			}
		}

		//当前是否处于霸体（供 Char.add 拦截判定）
		public static boolean active( Hero hero ){
			return hero != null && hero.buff( SuperArmorBuff.class ) != null;
		}

		//拦截控制类负面效果时的反馈
		public static void onBlocked( Hero hero ){
			if (hero == null) return;
			if (hero.sprite != null){
				hero.sprite.showStatus( CharSprite.POSITIVE, Messages.get( SuperArmorBuff.class, "blocked" ) );
			}
		}

		@Override
		public int icon() {
			return BuffIndicator.SEAL_SHIELD;
		}

		@Override
		public void tintIcon( Image icon ) {
			icon.hardlight( 1f, 0.78f, 0.2f );
		}

		@Override
		public float iconFadePercent() {
			return Math.max( 0f, (DURATION - left) / DURATION );
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString( (int)Math.ceil( left ) );
		}

		@Override
		public String toString() {
			return Messages.get( this, "name" );
		}

		@Override
		public String desc() {
			return Messages.get( this, "desc", (int)Math.ceil( left ) );
		}

		private static final String LEFT = "left";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( LEFT, left );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			left = bundle.getFloat( LEFT );
		}
	}

	//===============吸血鬼之殇：嗜血狂暴（完全接管） ===============

	//统一狂暴攻击力倍数：基础+25%；点出吸血鬼之殇(Z_BLOODTHIRST)覆盖为 +1=25%/+2=30%/+3=35%（任意狂暴生效）
	//狂暴药剂攻击力固定+25%，已在 onAttackProc 全职业入口单独处理
	public static float berserkDamageMult( Hero hero ){
		if (hero.buff( BerserkBuff.class ) == null) return 1f;
		if (!hero.hasTalent( Talent.Z_BLOODTHIRST )) return 1.25f;
		switch (hero.pointsInTalent( Talent.Z_BLOODTHIRST )){
			case 1: return 1.25f;
			case 2: default: return 1.30f;
			case 3: return 1.35f;
		}
	}

	//统一狂暴额外吸血：基础15%；点出吸血鬼之殇(Z_BLOODTHIRST)覆盖为 +1=15%/+2=20%/+3=25%（任意狂暴生效）
	//狂暴药剂吸血固定15%，已由 onPotionBerserkLifesteal 全职业入口单独处理
	public static float berserkLifesteal( Hero hero ){
		if (hero.buff( BerserkBuff.class ) == null) return 0f;
		if (!hero.hasTalent( Talent.Z_BLOODTHIRST )) return 0.15f;
		switch (hero.pointsInTalent( Talent.Z_BLOODTHIRST )){
			case 1: return 0.15f;
			case 2: default: return 0.20f;
			case 3: return 0.25f;
		}
	}

	//狂暴药剂：狂暴期间每次攻击造成实际伤害后回复15%（全职业生效，由 Char.attack 命中块调用）
	public static void onPotionBerserkLifesteal( Hero hero, int dmg ){
		if (hero == null || dmg <= 0) return;
		if (hero.buff( PotionBerserk.class ) == null) return;
		//强化石·战士×狂战士「怒气狂魔」：狂暴 buff 属性对自身提升 15%/25%/40%
		float lifesteal = 0.15f * com.shatteredpixel.shatteredpixeldungeon.actors.warrior.BerserkerRageFuncs
				.catalystAmpMult( hero );
		int amount = Math.round( dmg * lifesteal );
		if (amount > 0 && hero.HP < hero.HT){
			//统一吸血入口：受饥饿/吸血疲劳限制，并统计吸血治疗量
			int healed = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LifestealFatigue.heal( hero, amount );
			if (healed > 0 && hero.sprite != null){
				hero.sprite.showStatus( CharSprite.POSITIVE, "+" + healed );
			}
		}
	}

	//狂暴每回合能量衰竭（+1=5，+2=4，+3=3）
	public static int berserkEnergyCost( Hero hero ){
		if (hero == null) return 5;
		switch (hero.pointsInTalent( Talent.Z_BLOODTHIRST )){
			case 1: return 5;
			case 2: default: return 4;
			case 3: return 3;
		}
	}

	/**
	 * 统一狂暴状态：可由锈蚀小刀主动技（type=0 嗜血狂暴，能量驱动）或
	 * 终极狂暴装甲技（type=1 锁定目标驱动）开启，后开启者覆盖前者。
	 * 狂暴基础效果：攻速/移速翻倍（Hero接点）、攻击力+25%、额外15%吸血
	 * （点出吸血鬼之殇后按天赋覆盖：+1=25%/15%、+2=30%/20%、+3=35%/25%，任意狂暴生效）。
	 * 每回合由 Hero.act() 顶部调用 driveTurn() 驱动。
	 */
	public static class BerserkBuff extends Buff {

		public int type = 0; //0=嗜血狂暴（锈蚀小刀能量驱动），1=终极狂暴（锁定目标）
		public int targetID = -1;          //终极狂暴：锁定目标id
		public boolean teleported = false; //终极狂暴：是否已瞬移至目标旁
		public int transferBoost = 0;      //永无停止之日：累计转移层数（攻击+10/15/20%/层）

		@Override
		public boolean act() {
			spend( TICK );
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.BERSERK;
		}

		@Override
		public String iconTextDisplay() {
			if (type == 1){
				return transferBoost > 0 ? Integer.toString( transferBoost ) : "";
			}
			RustedDagger dagger = Dungeon.hero != null ? Dungeon.hero.belongings.getItem( RustedDagger.class ) : null;
			return dagger != null ? Integer.toString( (int)Math.ceil( dagger.charge ) ) : "";
		}

		@Override
		public String toString() {
			return Messages.get( this, type == 1 ? "name_ultimate" : "name" );
		}

		@Override
		public String desc() {
			return Messages.get( this, type == 1 ? "desc_ultimate" : "desc" );
		}

		@Override
		public void detach() {
			super.detach();
			if (Dungeon.hero != null){
				//狂暴结束：移除禁忌邪术·疯狂者的狂暴临时最大生命
				BerserkHTBuff ht = Dungeon.hero.buff( BerserkHTBuff.class );
				if (ht != null) ht.detach();
				Dungeon.hero.curAction = null;
			}
		}

		//开启狂暴（后开启者覆盖前者）。type=0 嗜血狂暴（锈蚀小刀调用）；type=1 终极狂暴（装甲技调用）
		public static BerserkBuff activate( Hero hero, int type ){
			BerserkBuff old = hero.buff( BerserkBuff.class );
			if (old != null) old.detach();
			//防御：同时清理药剂狂暴，避免与天赋狂暴并存导致攻击加成/吸血双叠加
			PotionBerserk p = hero.buff( PotionBerserk.class );
			if (p != null) p.detach();
			BerserkBuff b = Buff.affect( hero, BerserkBuff.class );
			b.type = type;
			//吞噬：进入狂暴时获得霸体3回合（点出吞噬天赋才生效）
			if (isBloodMadman( hero ) && hero.hasTalent( Talent.Z_DEVOUR )){
				SuperArmorBuff.grant( hero );
			}
			GLog.p( Messages.get( BerserkBuff.class, type == 1 ? "on_ultimate" : "on" ) );
			return b;
		}

		//当前狂暴类型：0=嗜血狂暴，1=终极狂暴，-1=未狂暴
		public static int berserkType( Hero hero ){
			BerserkBuff b = hero != null ? hero.buff( BerserkBuff.class ) : null;
			return b != null ? b.type : -1;
		}

		/**
		 * 驱动英雄自动行动（在 Hero.act() 顶部调用）。
		 * @return 0=本轮已原地处理（英雄已结算本回合）；1=已设置curAction，走正常行动流程；
		 *         2=狂暴结束，buff已移除，恢复玩家控制
		 */
		public static int driveTurn( Hero hero ){
			BerserkBuff berserk = hero.buff( BerserkBuff.class );
			if (berserk == null) return 2;
			return berserk.type == 1 ? driveUltimate( hero, berserk ) : driveBloodthirsty( hero, berserk );
		}

		//嗜血狂暴（type=0）：锈蚀小刀能量衰竭驱动，全图索敌最近敌人追击/攻击
		private static int driveBloodthirsty( Hero hero, BerserkBuff berserk ){

			hero.resting = false;

			//1) 每回合衰竭能量
			RustedDagger dagger = hero.belongings.getItem( RustedDagger.class );
			if (dagger == null){
				end( hero, "weapon_lost" );
				return 2;
			}
			dagger.charge = Math.max( 0f, dagger.charge - berserkEnergyCost( hero ) );
			Item.updateQuickslot();
			if (dagger.charge <= 0f){
				end( hero, "energy_out" );
				return 2;
			}

			//2) 全图最近的敌人（无视视野，排除隐身与中立单位）。
			//用 findReachableEnemy：够不着的怪（锁房里/隔断后）跳过，别把狂暴回合白烧在追不上的人身上
			Char enemy = findReachableEnemy( hero );
			if (enemy == null){
				end( hero, "no_enemy" );
				return 2;
			}

			//3) 相邻→攻击；否则朝敌人走一步
			if (Dungeon.level.adjacent( hero.pos, enemy.pos )){
				hero.curAction = new HeroAction.Attack( enemy );
				return 1;
			} else {
				if (hero.rooted){
					hero.curAction = null;
					hero.spendAndNext( Actor.TICK );
					return 0;
				}
				int step = Dungeon.findStep( hero, enemy.pos, Dungeon.level.passable, Dungeon.level.heroFOV, true );
				if (step != -1){
					hero.curAction = new HeroAction.Move( step );
					return 1;
				} else {
					hero.curAction = null;
					hero.spendAndNext( Actor.TICK );
					return 0;
				}
			}
		}

		//终极狂暴（type=1）：锁定目标驱动，目标死亡（或转移）前不会停止
		private static int driveUltimate( Hero hero, BerserkBuff berserk ){

			hero.resting = false;

			Char target = berserk.findTarget();
			//目标失效，或该目标正是魅惑施行者（被魅惑时无法攻击它）→ 视同目标失效，走转移/结束
			if (target == null || hero.isCharmedBy( target )){
				//永无停止之日：转移到最近敌人继续狂暴
				if (hero.hasTalent( Talent.Z_BERSERK_ENDLESS )){
					Char next = findNearestEnemy( hero );
					if (next != null){
						berserk.targetID = next.id();
						berserk.teleported = false;
						berserk.transferBoost += hero.pointsInTalent( Talent.Z_BERSERK_ENDLESS );
						GLog.p( Messages.get( BerserkBuff.class, "transfer" ) );
						target = next;
					} else {
						end( hero, "end" );
						return 2;
					}
				} else {
					end( hero, "end" );
					return 2;
				}
			}

			//首次：瞬移至目标旁
			if (!berserk.teleported){
				int cell = teleportAdjacent( hero, target );
				if (cell != hero.pos){
					//传奇天赋：大地苏醒（终极狂暴首次瞬移属于位移）
					EarthWakeTracker.onHeroDisplaced( hero.pos, cell );
					hero.pos = cell;
					Dungeon.level.occupyCell( hero );
					Dungeon.observe();
					com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.updateFog();
					hero.sprite.place( hero.pos );
					if (Dungeon.level.heroFOV[hero.pos]){
						hero.sprite.emitter().burst( com.shatteredpixel.shatteredpixeldungeon.effects.Speck.factory(
								com.shatteredpixel.shatteredpixeldungeon.effects.Speck.WOOL ), 8 );
					}
				}
				berserk.teleported = true;
			}

			//追击/攻击（锁定该目标）
			if (Dungeon.level.adjacent( hero.pos, target.pos )){
				hero.curAction = new HeroAction.Attack( target );
				return 1;
			} else {
				if (hero.rooted){
					hero.curAction = null;
					hero.spendAndNext( Actor.TICK );
					return 0;
				}
				int step = Dungeon.findStep( hero, target.pos, Dungeon.level.passable, Dungeon.level.heroFOV, true );
				if (step != -1){
					hero.curAction = new HeroAction.Move( step );
					return 1;
				} else {
					hero.curAction = null;
					hero.spendAndNext( Actor.TICK );
					return 0;
				}
			}
		}

		private Char findTarget(){
			if (targetID == -1) return null;
			for (Char c : Actor.chars()){
				if (c.id() == targetID && c.isAlive() && c.alignment == Char.Alignment.ENEMY){
					return c;
				}
			}
			return null;
		}

		private static int teleportAdjacent( Hero hero, Char target ){
			int best = hero.pos;
			int bestD = Integer.MAX_VALUE;
			for (int n : com.watabou.utils.PathFinder.NEIGHBOURS8){
				int c = target.pos + n;
				if (c < 0 || c >= Dungeon.level.length()) continue;
				if (!Dungeon.level.passable[c] || Actor.findChar( c ) != null) continue;
				int d = Dungeon.level.distance( hero.pos, c );
				if (d < bestD){
					bestD = d;
					best = c;
				}
			}
			return best;
		}

		private static void end( Hero hero, String key ){
			BerserkBuff b = hero.buff( BerserkBuff.class );
			if (b != null) b.detach();
			GLog.w( Messages.get( BerserkBuff.class, key ) );
			hero.curAction = null;
			RustedDagger dagger = hero.belongings.getItem( RustedDagger.class );
			if (dagger != null) Item.updateQuickslot();
		}

		private static final String TYPE = "btype";
		private static final String TARGET = "target_id";
		private static final String TELE = "teleported";
		private static final String BOOST = "transfer_boost";
		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( TYPE, type );
			bundle.put( TARGET, targetID );
			bundle.put( TELE, teleported );
			bundle.put( BOOST, transferBoost );
		}
		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			type = bundle.getInt( TYPE );
			targetID = bundle.getInt( TARGET );
			teleported = bundle.getBoolean( TELE );
			transferBoost = bundle.getInt( BOOST );
		}
	}

	/**
	 * 狂暴药剂状态：饮用后获得10回合狂暴（行为与嗜血狂暴一致：全图自动索敌攻击、
	 * 攻速/移速翻倍、攻击+25%、吸血15%）。任意职业可用；
	 * 已处于任意狂暴状态（药剂/嗜血/终极）时饮用回到冷静。
	 */
	public static class PotionBerserk extends Buff {

		public float left = 10f;

		@Override
		public boolean act() {
			left--;
			if (left <= 0){
				detach();
				GLog.i( Messages.get( PotionBerserk.class, "end" ) );
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public void detach() {
			super.detach();
			//药剂狂暴结束：同步清除禁忌邪术·疯狂者的狂暴临时最大生命（与 BerserkBuff 一致，防止残留）
			if (Dungeon.hero != null){
				BerserkHTBuff ht = Dungeon.hero.buff( BerserkHTBuff.class );
				if (ht != null) ht.detach();
			}
		}

		@Override
		public int icon() {
			return BuffIndicator.BERSERK;
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString( (int)Math.ceil( left ) );
		}

		@Override
		public String toString() {
			return Messages.get( this, "name" );
		}

		@Override
		public String desc() {
			return Messages.get( this, "desc" );
		}

		//驱动英雄自动行动（Hero.act() 顶部调用，语义同嗜血狂暴但按回合数计）
		public static int driveTurn( Hero hero ){
			PotionBerserk b = hero.buff( PotionBerserk.class );
			if (b == null) return 2;
			hero.resting = false;

			//用 findReachableEnemy：只锁够得着的敌人 —— 锁房里/隔断后的怪"看起来更近"，
			//追它只会每回合 findStep=-1 站桩白烧狂暴回合（肌肉监狱守卫房解不开的根因）
			Char enemy = findReachableEnemy( hero );
			if (enemy == null){
				b.detach();
				GLog.i( Messages.get( PotionBerserk.class, "end" ) );
				return 2;
			}
			if (Dungeon.level.adjacent( hero.pos, enemy.pos )){
				hero.curAction = new HeroAction.Attack( enemy );
				return 1;
			} else {
				if (hero.rooted){
					hero.curAction = null;
					hero.spendAndNext( Actor.TICK );
					return 0;
				}
				int step = Dungeon.findStep( hero, enemy.pos, Dungeon.level.passable, Dungeon.level.heroFOV, true );
				if (step != -1){
					hero.curAction = new HeroAction.Move( step );
					return 1;
				}
				hero.curAction = null;
				hero.spendAndNext( Actor.TICK );
				return 0;
			}
		}

		private static final String LEFT = "left";
		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( LEFT, left );
		}
		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			left = bundle.getFloat( LEFT );
		}
	}

	//饮用狂暴药剂：已处于任意狂暴（药剂/嗜血/终极）→清除自身狂暴进入冷静；否则获得10回合药剂狂暴
	public static void drinkBerserkPotion( Hero hero ){
		PotionBerserk p = hero.buff( PotionBerserk.class );
		BerserkBuff b = hero.buff( BerserkBuff.class );
		if (p != null || b != null){
			//共享判定、可互解：无论当前是药剂狂暴还是天赋狂暴（嗜血/终极），饮用后一并解除进入冷静
			if (p != null) p.detach();
			if (b != null) b.detach();
			GLog.i( Messages.get( PotionBerserk.class, "calm" ) );
		} else {
			PotionBerserk pb = Buff.affect( hero, PotionBerserk.class );
			//词条挑战：药水效果增幅（状态类延长持续时间）；女巫被动 ×1.5
			pb.left = Math.round(10f * com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.potionMultiplier()
					* com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.witchPotionMult());
			//吞噬：进入狂暴时获得霸体3回合（点出吞噬天赋才生效）
			if (isBloodMadman( hero ) && hero.hasTalent( Talent.Z_DEVOUR )){
				SuperArmorBuff.grant( hero );
			}
			GLog.p( Messages.get( PotionBerserk.class, "on" ) );
		}
	}

	//===============快速转移（共有T3）：双击英雄获得瞬移 ===============

	//双击英雄：激活/取消瞬移（基础：持续瞬移；天狗：选点传送3/4格内、4/5次制）
	public static boolean tryToggleBlink( Hero hero ){
		if (!isZealot( hero ) || !hero.hasTalent( Talent.Z_BLINK )) return false;

		//天狗：完全替换为选点传送（次数制+冷却恢复）
		if (hero.subClass == HeroSubClass.TENGU){
			return tryToggleTenguBlink( hero );
		}

		BlinkBuff blink = hero.buff( BlinkBuff.class );
		BlinkCooldown cd = hero.buff( BlinkCooldown.class );
		if (cd != null){
			GLog.w( Messages.get( BlinkBuff.class, "cd", Math.round(cd.visualcooldown()) ) );
			return true;
		}

		if (blink != null){
			blink.detach();
			GLog.i( Messages.get( BlinkBuff.class, "off" ) );
		} else {
			int dur = 2 + (hero.pointsInTalent( Talent.Z_BLINK ) - 1);
			Buff.affect( hero, BlinkBuff.class ).setup( dur );
			Buff.affect( hero, BlinkCooldown.class, Math.max(1, 50 - hero.talentCooldownReduce()) );
			if (hero.pointsInTalent( Talent.Z_BLINK ) == 2){
				//+2：额外获得1回合瞬间攻击（攻击不消耗回合）
				Buff.affect( hero, InstantStrikeBuff.class, 1f );
				GLog.p( Messages.get( BlinkBuff.class, "on2", dur ) );
			} else {
				GLog.p( Messages.get( BlinkBuff.class, "on", dur ) );
			}
		}
		return true;
	}

	//天狗传送：双击进入选点模式，点击≤3/4格内可通行格子瞬移，每次消耗1次；
	//次数用完进入50回合冷却，冷却结束后恢复满次数（4/5次）
	private static boolean tryToggleTenguBlink( Hero hero ){
		BlinkCooldown cd = hero.buff( BlinkCooldown.class );
		if (cd != null){
			GLog.w( Messages.get( BlinkBuff.class, "cd", Math.round(cd.visualcooldown()) ) );
			return true;
		}
		TenguBlinkTracker tracker = hero.buff( TenguBlinkTracker.class );
		//冷却结束（cd==null）后恢复满次数
		if (tracker == null || tracker.uses <= 0){
			tracker = Buff.affect( hero, TenguBlinkTracker.class );
			tracker.uses = hero.pointsInTalent( Talent.Z_BLINK ) == 1 ? 4 : 5;
		}
		final int range = hero.pointsInTalent( Talent.Z_BLINK ) == 1 ? 3 : 4;
		com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.selectCell( new com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector.Listener() {
			@Override
			public String prompt() {
				return Messages.get( BlinkBuff.class, "tengu_prompt", range );
			}

			@Override
			public void onSelect( Integer cell ) {
				if (cell == null){
					//取消（Esc返回/点击其他区域）：GameScene.ready() 已由 cellSelector 复位
					GLog.i( Messages.get( BlinkBuff.class, "cancel" ) );
					return;
				}
				TenguBlinkTracker t = hero.buff( TenguBlinkTracker.class );
				if (t == null || t.uses <= 0){
					return; //次数已尽（理论上选点期间不会发生）
				}
				if (Dungeon.level.distance( hero.pos, cell ) > range){
					GLog.w( Messages.get( BlinkBuff.class, "tengu_range", range ) );
					return; //超出范围：保持选点模式
				}
				if (!(Dungeon.level.passable[cell] || (Dungeon.level.avoid[cell] && Actor.findChar( cell ) == null))){
					GLog.w( Messages.get( BlinkBuff.class, "tengu_blocked" ) );
					return; //不可通行：保持选点模式
				}
				//传送
				t.uses--;
				//传奇天赋：大地苏醒（瞬移能力选点瞬移属于位移）
				EarthWakeTracker.onHeroDisplaced( hero.pos, cell );
				hero.pos = cell;
				Dungeon.level.occupyCell( hero );
				Dungeon.observe();
				com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.updateFog();
				hero.sprite.place( hero.pos );
				cellFlicker( cell );
				GLog.p( Messages.get( BlinkBuff.class, "tengu_use", t.uses ) );
				if (t.uses <= 0){
					//次数用尽：进入50回合冷却，冷却结束后（cd到期）恢复满次数
					Buff.affect( hero, BlinkCooldown.class, Math.max(1, 50 - hero.talentCooldownReduce()) );
					GLog.w( Messages.get( BlinkBuff.class, "tengu_cd" ) );
				}
				hero.spendAndNext( Actor.TICK );
				com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.ready();
			}
		});
		return true;
	}

	//每次移动前检查：若瞬移buff激活则进行瞬移（Hero.move钩子）
	public static boolean tryBlinkTeleport( Hero hero, int from, int to ){
		BlinkBuff blink = hero.buff( BlinkBuff.class );
		if (blink == null || !blink.canBlink()) return false;

		//瞬移到目标格（无视路径，仅需可通行）
		if (Dungeon.level.passable[to] || (Dungeon.level.avoid[to] && Actor.findChar(to) == null)){
			//传奇天赋：大地苏醒（快速转移"移动变瞬移"属于位移）
			EarthWakeTracker.onHeroDisplaced( from, to );
			hero.pos = to;
			Dungeon.level.occupyCell( hero );
			Dungeon.observe();
			com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.updateFog();
			hero.sprite.place( hero.pos );
			hero.sprite.turnTo( from, to );
			cellFlicker( to );
			blink.blinked();
			return true;
		}
		return false;
	}

	private static void cellFlicker( int cell ){
		if (Dungeon.level.heroFOV[cell]){
			com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter.get( cell ).burst(
					com.shatteredpixel.shatteredpixeldungeon.effects.Speck.factory( com.shatteredpixel.shatteredpixeldungeon.effects.Speck.WOOL ), 6 );
			com.watabou.noosa.audio.Sample.INSTANCE.play( com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.PUFF );
		}
	}

	//瞬移buff：持续2/3回合，每回合最多瞬移一次
	public static class BlinkBuff extends Buff {

		private float left = 2f;
		private boolean blinked = false;

		public void setup( float dur ){
			left = dur;
		}

		public boolean canBlink(){
			return !blinked && left > 0;
		}

		public void blinked(){
			blinked = true;
		}

		@Override
		public boolean act() {
			left--;
			blinked = false; //新回合重置瞬移次数
			if (left <= 0){
				detach();
				GLog.i( Messages.get( this, "fade" ) );
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public String toString() {
			return Messages.get( this, "name" );
		}

		private static final String LEFT = "left";
		private static final String BLINKED = "blinked";
		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( LEFT, left );
			bundle.put( BLINKED, blinked );
		}
		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			left = bundle.getFloat( LEFT );
			blinked = bundle.getBoolean( BLINKED );
		}
	}

	//快速转移冷却（50回合）
	public static class BlinkCooldown extends FlavourBuff {
		@Override
		public String toString() {
			return Messages.get( this, "name" );
		}

		@Override
		public int icon() {
			return BuffIndicator.TIME; //冷却时钟图标（与项目其它冷却Buff一致）
		}
	}

	//天狗传送次数追踪：次数用尽进冷却，冷却结束后恢复满次数
	public static class TenguBlinkTracker extends Buff {
		public int uses = 0;

		@Override
		public boolean act() {
			spend( Float.MAX_VALUE );
			return true;
		}

		@Override
		public String toString() {
			return Messages.get( this, "name" );
		}

		private static final String USES = "uses";
		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( USES, uses );
		}
		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			uses = bundle.getInt( USES );
		}
	}

	//瞬间攻击（快速转移+2）：1回合内攻击不消耗回合（Hero.onAttackComplete 挂钩）
	public static class InstantStrikeBuff extends FlavourBuff {
		@Override
		public String toString() {
			return Messages.get( this, "name" );
		}
	}

	public static class ThrowMasterTracker extends Buff {
		public int hits = 0;
		public boolean ready = false;

		@Override
		public int icon() {
			return ready ? BuffIndicator.WEAPON : BuffIndicator.NONE;
		}

		@Override
		public void tintIcon( Image icon ) {
			icon.hardlight( 1f, 0.55f, 0.1f );
		}

		@Override
		public String toString() {
			return "投掷健将";
		}

		@Override
		public String name() {
			return toString();
		}

		@Override
		public String desc() {
			int pts = (target instanceof Hero && ((Hero) target).hasTalent( Talent.Z_THROW_MASTER ))
					? ((Hero) target).pointsInTalent( Talent.Z_THROW_MASTER ) : 1;
			return "命中3次投掷武器后下一次投掷强化：造成 +" + (pts == 1 ? 20 : 40) + "% 伤害并忽略 " + (pts == 1 ? 2 : 4) + " 点护甲。";
		}

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( "hits", hits );
			bundle.put( "ready", ready );
		}
		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			hits = bundle.getInt( "hits" );
			ready = bundle.getBoolean( "ready" );
		}
	}

	//=============== 终极狂暴（T4） ===============
	//终极狂暴已并入统一 BerserkBuff（type=1），见上方嗜血/终极两套驱动逻辑

	//处决：终极狂暴期间对生命<30%的目标伤害 +30%/+50%/+70%（onAttackProc调用）
	public static float berserkExecuteMult( Hero hero, Char enemy ){
		if (BerserkBuff.berserkType( hero ) != 1 || enemy == null) return 1f;
		if (enemy.HP * 100 < enemy.HT * 30){
			return 1.30f + 0.20f * (hero.pointsInTalent( Talent.Z_BERSERK_EXECUTE ) - 1);
		}
		return 1f;
	}

	//横斩：终极狂暴期近战命中时对目标周围8格敌人溅射 30%/45%/60% 伤害（onMeleeHit调用）
	public static void onBerserkCleave( Hero hero, Char enemy, int dmg ){
		if (BerserkBuff.berserkType( hero ) != 1 || !hero.hasTalent( Talent.Z_BERSERK_CLEAVE )) return;
		if (dmg <= 0) return;
		float ratio = 0.30f + 0.15f * (hero.pointsInTalent( Talent.Z_BERSERK_CLEAVE ) - 1);
		int splash = Math.round( dmg * ratio );
		if (splash <= 0) return;
		for (int n : com.watabou.utils.PathFinder.NEIGHBOURS8){
			int c = enemy.pos + n;
			if (c < 0 || c >= Dungeon.level.length()) continue;
			Char near = Actor.findChar( c );
			if (near == null || near.alignment != Char.Alignment.ENEMY || near == enemy) continue;
			try {
				if (near.isAlive()){
					near.damageFromPhysicalAttack( splash, hero );
				}
			} catch (Throwable t){
				//逐目标异常保护
			}
		}
	}

	//终极狂暴转移攻击加成（onAttackProc调用）
	public static float endlessTransferMult( Hero hero ){
		BerserkBuff b = hero != null ? hero.buff( BerserkBuff.class ) : null;
		if (b == null || b.type != 1) return 1f;
		if (b.transferBoost <= 0 || !hero.hasTalent( Talent.Z_BERSERK_ENDLESS )) return 1f;
		return 1f + 0.10f * b.transferBoost;
	}

	//任意狂暴状态判定（统一 BerserkBuff / 狂暴药剂 PotionBerserk）：攻速/移速翻倍、狂暴相关判定共用
	public static boolean inAnyBerserk( Hero hero ){
		return hero != null && (hero.buff( BerserkBuff.class ) != null
				|| hero.buff( PotionBerserk.class ) != null);
	}

	//全图最近敌人（嗜血狂暴/终极狂暴转移共用）
	public static Char findNearestEnemy( Hero hero ){
		Char nearest = null;
		int best = Integer.MAX_VALUE;
		for (Mob m : Dungeon.level.mobs){
			if (m == null || !m.isAlive() || m.alignment != Char.Alignment.ENEMY) continue;
			if (m.invisible > 0) continue;
			//被魅惑的单位不能攻击魅惑施行者：狂暴自动索敌必须跳过它，否则选中后 actAttack 会拒绝攻击、
			//既不消耗回合也不推进时间 → 英雄永远停摆（整局卡死）。门槛与 BUG 166（蛇王魅惑）一致。
			if (hero.isCharmedBy( m )) continue;
			int d = Dungeon.level.distance( hero.pos, m.pos );
			if (d < best){
				best = d;
				nearest = m;
			}
		}
		return nearest;
	}

	/**
	 * 全图最近敌人中挑「真的够得着」的那只：相邻，或能朝它走出一步。
	 * 狂暴驱动（药剂狂暴/嗜血狂暴）专用 —— findNearestEnemy 只按网格距离挑人、无视墙体，
	 * 锁房里/隔断后的怪会"看起来更近"，追它只会每回合 findStep=-1 站桩白烧狂暴回合
	 * （2026-10-09 玩家报：AI 模式肌肉监狱守卫房不解 —— 药剂狂暴全耗在够不着的怪身上，守卫一下没挨）。
	 * 直接跳过够不着的候选，取可达集合里最近的那只；全部够不着返回 null（由调用方结束狂暴）。
	 * 注意：EventMuscleGuard 照常参与 —— 它正是狂暴唯一能敲动的目标（damage() 特判）。
	 */
	public static Char findReachableEnemy( Hero hero ){
		Level lvl = Dungeon.level;
		Char best = null;
		int bestD = Integer.MAX_VALUE;
		for (Mob m : lvl.mobs){
			if (m == null || !m.isAlive() || m.alignment != Char.Alignment.ENEMY) continue;
			if (m.invisible > 0) continue;
			//同上：被魅惑时无法攻击魅惑施行者，狂暴索敌直接跳过（否则选中即卡死，见 findNearestEnemy 注释）
			if (hero.isCharmedBy( m )) continue;
			int d = lvl.distance( hero.pos, m.pos );
			if (d >= bestD) continue;                       //不比已选的近，不用看
			//只认「真的够得着」的：相邻，或能朝它走出一步（锁房里/隔断后的怪在这里被跳过）
			if (!lvl.adjacent( hero.pos, m.pos )
					&& Dungeon.findStep( hero, m.pos, lvl.passable, lvl.heroFOV, true ) == -1){
				continue;
			}
			best = m;
			bestD = d;
		}
		return best;
	}
}