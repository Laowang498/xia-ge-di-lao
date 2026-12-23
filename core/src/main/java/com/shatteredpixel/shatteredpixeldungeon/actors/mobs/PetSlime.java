/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom mob.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PetSlimeMemory;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PetSlimeShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRing;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.PetSlimeSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

@SuppressWarnings({"rawtypes"})
/**
 * 宠物史莱姆：超巨型史莱姆必定掉落其一(与史莱姆护甲二选一, 各50%)。
 * 粉色外观，直接生成实体跟随玩家(原生holdAllies/restoreAllies跨层机制)。
 * 血25/攻0~4/防1/命中12/闪避9，拥有史莱姆伤害软化特性。
 *
 * 成长(上限15级)：升级经验为玩家同级所需(5+lvl*5)的70%；
 * 5级前每级+5血+1~3攻，之后每级+3血+1~2攻；每提升5级体型略微变大。
 * 玩家获得经验时宠物获得一半(至少1点)。
 *
 * 12级：攻击距离+1，攻击方式变为两段式警示跳砸(周围1格直接伤害，
 * 不经命中判定)，每三次攻击获得20点护盾持续4回合。
 *
 * 双击宠物所在格：切换「等待/跟随」——等待时非战斗状态原地不动、不跟随玩家；
 * 战斗中照常迎战；切换楼层时仍会随行到玩家身旁（跨层机制不受等待影响）。
 */
public class PetSlime extends DirectableAlly {

	{
		spriteClass = PetSlimeSprite.class;

		HP = HT = BASE_HT + giantizeHtBonus();
		defenseSkill = 9;

		EXP = 0;   //宠物不提供经验
	}

	public static final int MAX_LEVEL = 15;

	/** 基础最大生命值。 */
	public static final int BASE_HT = 25;
	/** 巨人化天赋提供的最大生命值加成。 */
	public static final int GIANTIZE_HT_BONUS = 30;

	// ==================== 进化 ====================
	/** 未进化。 */
	public static final int EVO_NONE  = 0;
	/** 治疗史莱姆：最大生命+20、自愈5%且战斗中亦可、砸击治疗友军。 */
	public static final int EVO_HEAL  = 1;
	/** 金属史莱姆：防御4~12、蓄力(警示)阶段50%减伤、自愈5%(仅脱战)、银灰外观。 */
	public static final int EVO_METAL = 2;

	/** 治疗史莱姆：进化时最大生命值加成。 */
	public static final int EVO_HEAL_HT_BONUS = 20;
	/** 进化后每5回合恢复的最大生命比例(5%)。 */
	public static final float EVO_HEAL_RATIO = 0.05f;
	/** 治疗史莱姆砸击：对自身/同阵营友军的治疗量。 */
	public static final int EVO_SMASH_ALLY_HEAL = 10;
	/** 治疗史莱姆砸击：对玩家的治疗量。 */
	public static final int EVO_SMASH_HERO_HEAL = 3;
	/** 金属史莱姆：防御最小值。 */
	public static final int EVO_METAL_DR_MIN = 4;
	/** 金属史莱姆：防御最大值。 */
	public static final int EVO_METAL_DR_MAX = 12;

	/** 巨人化天赋生效时返回 +30 最大生命值加成，否则 0（构造/gainExp/复活统一以此判定）。 */
	public static int giantizeHtBonus() {
		return Dungeon.hasLegendTalent( LegendTalent.GIANTIZE ) ? GIANTIZE_HT_BONUS : 0;
	}

	//成长等级(1~15)与当前经验
	public int petLevel = 1;
	private int petExp = 0;
	//进化类型(0未进化 / 1治疗史莱姆 / 2金属史莱姆)，永久单向
	public int evolution = EVO_NONE;
	//升级累积的额外攻击
	private int bonusAtk = 0;
	//12级+: 每3次攻击计数
	private int attackCount = 0;
	//12级+: 警示阶段标记(本回合警示下回合砸)
	private boolean petWarning = false;
	//12级+: 砸击结算幂等标记(动画回调/兜底只结算一次)
	private boolean petSmashSettled = false;
	//无索敌回血计数(每5回合恢复1%最大生命值, 至少1点)
	private int idleHealTurns = 0;

	//召唤物戒指「重组」：致死伤害时凝滞原地、免疫伤害、不被索敌，每回合+5血直到满血复原
	private boolean reassembling = false;
	/** 重组每回合恢复量 */
	public static final int REASSEMBLY_HEAL = 5;

	//等待模式（双击宠物切换）：开启后非战斗状态原地等待、不跟随玩家；
	//战斗中照常迎战；切换楼层仍会随行到玩家身旁（走 restoreAllies，不受等待影响）
	private boolean waiting = false;

	/** 指令窗口用：执行「前往/驻守/跟随」前清除「等待」态，避免等待态阻断跟随。 */
	public void clearWaitForCommand(){
		waiting = false;
	}

	/** 是否处于「重组」凝滞状态（供 Mob 索敌判断使用）。 */
	public boolean isReassembling(){
		return reassembling;
	}

	@Override
	protected boolean act() {

		//重组中：凝滞原地、无法进行任何操作；每回合恢复5点生命，满血复原
		if (reassembling){
			int healed = 0;
			if (HP < HT){
				healed = Math.min( REASSEMBLY_HEAL, HT - HP );
				HP += healed;
			}
			if (sprite != null && sprite.visible && healed > 0){
				sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( healed ), FloatingText.HEALING );
			}
			if (HP >= HT){
				reassembling = false;
				GLog.p( Messages.get( this, "reassembled" ) );
				if (sprite != null){
					sprite.alpha( 1f );
					sprite.idle();
				}
			}
			spend( TICK );
			return true;
		}

		boolean result = super.act();

		//自愈：每5回合恢复最大生命值(至少1点)。
		// - 未进化/金属史莱姆：仅脱战(无索敌)时触发，恢复1%(金属进化后5%)；
		// - 治疗史莱姆：战斗中亦可触发，恢复5%。
		boolean inCombat = (enemy != null && enemy.isAlive());
		if (evolution == EVO_HEAL || !inCombat) {
			idleHealTurns++;
			if (idleHealTurns >= 5) {
				idleHealTurns = 0;
				if (HP < HT) {
					float ratio = isEvolved() ? EVO_HEAL_RATIO : 0.01f;
					int heal = Math.max( 1, Math.round( HT * ratio ) );
					HP = Math.min( HT, HP + heal );
					if (sprite != null && sprite.visible) {
						sprite.showStatus( CharSprite.POSITIVE, "+" + heal );
					}
				}
			}
		} else {
			idleHealTurns = 0;
		}

		return result;
	}

	@Override
	public int damageRoll() {
		int dmg = Random.NormalIntRange( bonusAtk, 4 + bonusAtk );
		//巨人化天赋：伤害 +25%
		if (Dungeon.hasLegendTalent( LegendTalent.GIANTIZE )) {
			dmg = Math.round( dmg * 1.25f );
		}
		return dmg;
	}

	//巨人化天赋：攻速 +50%（攻击间隔 ÷1.5，含 12 级跳砸的警示/砸击回合）
	@Override
	public float attackDelay() {
		if (Dungeon.hasLegendTalent( LegendTalent.GIANTIZE )) {
			return super.attackDelay() / 1.5f;
		}
		return super.attackDelay();
	}

	@Override
	public int attackSkill( Char target ) {
		return 12;
	}

	@Override
	public int drRoll() {
		//金属史莱姆：防御 4~12
		if (evolution == EVO_METAL) {
			return Random.NormalIntRange( EVO_METAL_DR_MIN, EVO_METAL_DR_MAX );
		}
		return 1;
	}

	//史莱姆软化: 高额伤害按平方根曲线削减
	@Override
	public void damage( int dmg, Object src ) {
		//重组中：免疫一切伤害
		if (reassembling){
			return;
		}
		float scaleFactor = AscensionChallenge.statModifier( this );
		float scaledDmg = dmg / scaleFactor;
		if (scaledDmg >= 5) {
			scaledDmg = 4 + (float) (Math.sqrt( 8 * (scaledDmg - 4) + 1 ) - 1) / 2;
		}
		dmg = (int) (scaledDmg * AscensionChallenge.statModifier( this ));
		//金属史莱姆：蓄力(12级跳砸的警示回合)阶段获得50%伤害减免
		if (evolution == EVO_METAL && petWarning) {
			dmg = Math.round( dmg * 0.5f );
		}
		super.damage( dmg, src );
	}

	//重组中：免疫判定（攻击方会显示"无敌"，不再对凝滞中的宠物出手）
	@Override
	public boolean isInvulnerable(Class effect) {
		return reassembling || super.isInvulnerable( effect );
	}

	//重组拦截（参考水晶守卫）：佩戴召唤物戒指时，HP将≤0 改为进入凝滞恢复
	@Override
	public boolean isAlive() {
		if (HP <= 0 && !reassembling && SummonRing.isWorn()){
			enterReassembly();
		}
		return super.isAlive();
	}

	/** 兜底：任何直接走 die() 的致死路径（如真实伤害）在佩戴戒指时同样转入重组。 */
	@Override
	public void die( Object cause ) {
		if (HP <= 0 && !reassembling && SummonRing.isWorn()){
			enterReassembly();
			return;
		}
		//死亡瞬间把成长快照存入英雄身上的静默追踪buff，进入新楼层时满血复活
		if (Dungeon.hero != null && Dungeon.hero.isAlive()) {
			PetSlimeMemory mem = Buff.affect( Dungeon.hero, PetSlimeMemory.class );
			mem.owned = true;
			mem.dead = true;
			mem.leftBehind = false;
			captureSnapshot( this, mem );
		}
		GLog.n( Messages.get( this, "die" ) );
		super.die( cause );
	}

	/** 进入「重组」：凝滞原地、清状态与索敌、半透明表现；之后每回合 +5 血直到满血。 */
	private void enterReassembly(){
		HP = 1;
		reassembling = true;
		//卸除自身状态（保留 Doom/Cripple，与水晶守卫口径一致；召唤物戒指生命光环保留，避免HT来回抖动）
		for (Buff b : buffs().toArray( new Buff[0] )) {
			if (b instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SummonRingBoost) {
				continue;
			}
			if (!(b instanceof Doom) && !(b instanceof Cripple)) {
				b.detach();
			}
		}
		//清索敌与警示，进入凝滞
		enemy = null;
		petWarning = false;
		state = WANDERING;
		if (sprite instanceof PetSlimeSprite) {
			((PetSlimeSprite) sprite).clearWarn();
		}
		if (sprite != null) {
			sprite.alpha( 0.6f );
			sprite.idle();
		}
		GLog.w( Messages.get( this, "reassembling" ) );
	}

	//升级所需经验: 玩家同级所需(5+lvl*5)的70%
	public int maxExp() {
		return Math.round( (5 + petLevel * 5) * 0.7f );
	}

	//获得经验并处理连续升级（HT 为增量叠加，构造时已含巨人化的 +30，升级后仍保留）
	public void gainExp( int amount ) {
		petExp += amount;
		while (petLevel < MAX_LEVEL && petExp >= maxExp()) {
			petExp -= maxExp();
			petLevel++;
			if (petLevel <= 5) {
				HT += 5;
				HP = Math.min( HT, HP + 5 );
				bonusAtk += Random.NormalIntRange( 1, 3 );
			} else {
				HT += 3;
				HP = Math.min( HT, HP + 3 );
				bonusAtk += Random.NormalIntRange( 1, 2 );
			}
			if (sprite instanceof PetSlimeSprite) {
				((PetSlimeSprite) sprite).applyScale( petLevel );
			}
			if (sprite != null && sprite.visible) {
				sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "levelup" ) );
			}
		}
		//同步成长快照：宠物在本层突然消失时按最新成长还原
		syncMemoryIfOwned();
	}

	/** 若玩家已登记过本宠物，则刷新成长快照（供死亡/消失后还原）。 */
	private void syncMemoryIfOwned() {
		if (Dungeon.hero == null) return;
		PetSlimeMemory mem = Dungeon.hero.buff( PetSlimeMemory.class );
		if (mem != null) captureSnapshot( this, mem );
	}

	//玩家获得经验时, 宠物获得一半(至少1点)
	public static void gainExpFromHero( int heroExp ) {
		for (Char ch : Actor.chars()) {
			if (ch instanceof PetSlime) {
				((PetSlime) ch).gainExp( Math.max( 1, heroExp / 2 ) );
			}
		}
	}

	// ==================== 进化 ====================

	/** 是否已进化。 */
	public boolean isEvolved() {
		return evolution != EVO_NONE;
	}

	/** 进化形态名称(未进化返回空串)。仅显示形态名，不含数值。 */
	public String evolutionName() {
		switch (evolution) {
			case EVO_HEAL:  return Messages.get( this, "evo_heal_name" );
			case EVO_METAL: return Messages.get( this, "evo_metal_name" );
			default:        return "";
		}
	}

	/**
	 * 进化：仅未进化时可调用，type ∈ {EVO_HEAL, EVO_METAL}。
	 * 治疗史莱姆：最大生命+20(当前生命同步+20)；两种形态均应用外观。永久单向，返回是否成功。
	 */
	public boolean evolve( int type ) {
		if (isEvolved() || (type != EVO_HEAL && type != EVO_METAL)) {
			return false;
		}
		evolution = type;
		if (type == EVO_HEAL) {
			HT += EVO_HEAL_HT_BONUS;
			HP = Math.min( HT, HP + EVO_HEAL_HT_BONUS );
		}
		applyEvolutionSprite();
		syncMemoryIfOwned();
		return true;
	}

	/** 把当前进化形态应用到精灵(金属史莱姆变银灰；其他无色差)。 */
	private void applyEvolutionSprite() {
		if (sprite instanceof PetSlimeSprite) {
			((PetSlimeSprite) sprite).applyEvolution( evolution );
		}
	}

	//12级+: 攻击距离+1(交战距离2)
	//不能对空(2026-11-04): 飞行单位一律打不到
	@Override
	protected boolean canAttack( Char enemy ) {
		if (enemy == null || enemy.flying) {
			return false;
		}
		if (petLevel >= 12) {
			return Dungeon.level.distance( enemy.pos, pos ) <= 2;
		}
		return super.canAttack( enemy );
	}

	//不能对空(2026-11-04): 原索敌选中飞行单位时，改选视野内最近的陆地敌人；没有则原地待命
	@Override
	protected Char chooseEnemy() {
		Char enemy = super.chooseEnemy();
		if (enemy == null || !enemy.flying) {
			return enemy;
		}
		Mob best = null;
		int bestD = Integer.MAX_VALUE;
		for (Mob mob : Dungeon.level.mobs) {
			if (mob == this || mob.alignment != Alignment.ENEMY || mob.flying
					|| !fieldOfView[mob.pos] || mob.invisible > 0
					|| mob.isInvulnerable(getClass())) {
				continue;
			}
			if (mob.state == mob.PASSIVE
					|| (intelligentAlly && (mob.state == mob.SLEEPING || mob.state == mob.WANDERING))) {
				continue;
			}
			int d = Dungeon.level.distance(pos, mob.pos);
			if (d < bestD) {
				bestD = d;
				best = mob;
			}
		}
		if (best != null) {
			state = HUNTING;
			return best;
		}
		return null;
	}

	@Override
	protected boolean doAttack( Char enemy ) {
		if (petLevel < 12) {
			return super.doAttack( enemy );
		}

		//12级+: 两段式警示跳砸
		boolean visible = Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[enemy.pos];

		if (!petWarning) {
			//警示回合: 警示自身周围1格空格范围
			petWarning = true;
			warnAround();
			if (visible) {
				sprite.showStatus( CharSprite.WARNING, Messages.get( this, "!" ) );
			}
			spend( attackDelay() );
			return true;
		}

		//攻击回合: 跳起砸下
		petWarning = false;
		petSmashSettled = false;
		if (visible && sprite != null && sprite.parent != null) {
			//动画onComplete回调结算(中断也一定消耗回合, 避免挂起卡死)
			sprite.attack( enemy.pos, new com.watabou.utils.Callback() {
				@Override
				public void call() {
					settlePetSmash();
				}
			} );
			smashFx();
			return false;
		} else {
			settlePetSmash();
			return true;
		}
	}

	//宠物砸击结算(幂等): 伤害+护盾计数+解除暴露+回合消耗
	private void settlePetSmash() {
		if (petSmashSettled) {
			return;
		}
		petSmashSettled = true;
		//重组中（凝滞）：不再结算砸击伤害，但仍走完回合流程避免挂起
		if (!reassembling){
			executePetSmash();
		}
		Invisibility.dispel( this );
		spend( attackDelay() );
		next();
	}

	@Override
	public void onAttackComplete() {
		if (petLevel >= 12) {
			settlePetSmash();
		} else {
			super.onAttackComplete();
		}
	}

	//12级+: 砸击结算——周围2格(交战距离)内敌方直接伤害(不经命中判定), 每3次攻击获得护盾
	private void executePetSmash() {
		for (int cell : areaCells( pos, 2 )) {
			Char ch = Actor.findChar( cell );
			//不能对空(2026-11-04): 跳砸只结算陆地单位
			if (ch != null && ch != this && !ch.flying && ch.alignment != alignment) {
				try {
					//召唤物戒指：跳砸为直接伤害路径，不经过 Char.attack，需要在此同样乘算攻击增幅（逐目标独立 roll）
					int smashDmg = Math.max( 0, Math.round( SummonRingFuncs.applyAttackBonus( this, damageRoll() ) ) );
					ch.damageFromPhysicalAttack( smashDmg, this );
				} catch (Throwable t) {
					com.watabou.noosa.Game.reportException( t );
				}
			}
		}

		//治疗史莱姆：砸击后治疗范围内友军(含自身)与玩家
		if (evolution == EVO_HEAL) {
			healSmashAllies();
		}

		attackCount++;
		if (attackCount >= 3) {
			attackCount = 0;
			Buff.affect( this, PetSlimeShield.class ).setShield( 20 );
			if (sprite != null && sprite.visible) {
				sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "shield" ) );
			}
		}
	}

	/**
	 * 治疗史莱姆砸击治疗：范围内自身/同阵营友军 +10，玩家 +3(不计入"友军")；敌方不受影响，均不超过各自上限。
	 * 注意 areaCells 排除中心格，故自身需单独治疗。
	 */
	private void healSmashAllies() {
		healAlly( this, EVO_SMASH_ALLY_HEAL );
		for (int cell : areaCells( pos, 2 )) {
			Char ch = Actor.findChar( cell );
			if (ch == null || ch == this) continue;
			if (ch == Dungeon.hero) continue;            //玩家单独按 3 点处理
			if (ch.alignment != alignment) continue;     //仅同阵营友军
			healAlly( ch, EVO_SMASH_ALLY_HEAL );
		}
		Hero hero = Dungeon.hero;
		if (hero != null && hero.isAlive()
				&& Dungeon.level.distance( hero.pos, pos ) <= 2) {
			healAlly( hero, EVO_SMASH_HERO_HEAL );
		}
	}

	//治疗目标(不超过上限)，显示绿色飘字
	private static void healAlly( Char target, int amount ) {
		if (target == null || !target.isAlive() || target.HP >= target.HT) return;
		int healed = Math.min( amount, target.HT - target.HP );
		if (healed <= 0) return;
		target.HP += healed;
		if (target.sprite != null && target.sprite.visible) {
			target.sprite.showStatus( CharSprite.POSITIVE, "+" + healed );
		}
	}

	//警示: 自身周围2格通行格(与砸击范围一致, 避免敌人站2格时警示/砸击落空)
	private void warnAround() {
		if (sprite instanceof PetSlimeSprite) {
			((PetSlimeSprite) sprite).warnCells( areaCells( pos, 2 ) );
		}
	}

	//以center为中心、切比雪夫距离<=dist的通行格集合(排除自身)
	private ArrayList<Integer> areaCells( int center, int dist ) {
		ArrayList<Integer> cells = new ArrayList<>();
		//必须按坐标取格：center + dx + dy*width 在左右贴边时会环绕到邻行的错误格
		int w = Dungeon.level.width(), h = Dungeon.level.height();
		int cx = center % w, cy = center / w;
		for (int dy = -dist; dy <= dist; dy++) {
			for (int dx = -dist; dx <= dist; dx++) {
				if (dx == 0 && dy == 0) continue;
				int nx = cx + dx, ny = cy + dy;
				if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
				int cell = ny * w + nx;
				if (Dungeon.level.passable[cell]) {
					cells.add( cell );
				}
			}
		}
		return cells;
	}

	//移动时取消警示(下次需重新警示)
	@Override
	protected boolean getCloser( int target ) {
		if (petWarning) {
			petWarning = false;
			if (sprite instanceof PetSlimeSprite) {
				((PetSlimeSprite) sprite).clearWarn();
			}
		}
		//等待模式：只拦"朝玩家移动"（游荡跟随）；追击敌人(Hunting，target=敌人格)照常
		if (waiting && Dungeon.hero != null && target == Dungeon.hero.pos) {
			return false;
		}
		return super.getCloser( target );
	}

	@Override
	protected boolean getFurther( int target ) {
		if (petWarning) {
			petWarning = false;
			if (sprite instanceof PetSlimeSprite) {
				((PetSlimeSprite) sprite).clearWarn();
			}
		}
		return super.getFurther( target );
	}

	//砸击演出: 警示格爆发
	private void smashFx() {
		if (sprite instanceof PetSlimeSprite) {
			((PetSlimeSprite) sprite).triggerWarn();
		}
	}

	// ==================================================================
	// 双击切换「等待/跟随」（由 GameScene 默认选格监听调用）
	// ==================================================================

	//双击判定（与触手/召唤鼠同口径：同格 0.4s 内两次点击）
	private static int lastTapCell = -1;
	private static float lastTapTime = -1f;
	private static final float DOUBLE_TAP_INTERVAL = 0.4f;

	/**
	 * 双击宠物史莱姆所在格：切换 等待/跟随。
	 * 等待：非战斗状态原地等待、不跟随玩家；战斗中照常迎战；切换楼层时仍会随行到玩家身旁。
	 * 返回 true 表示本次点击已被接管（不要走原有点按逻辑）。
	 */
	public static boolean onGridDoubleTap( Hero hero, int cell ){

		if (hero == null || Dungeon.level == null) return false;

		float now = com.watabou.noosa.Game.timeTotal;
		boolean doubleTap = (cell == lastTapCell) && (now - lastTapTime) <= DOUBLE_TAP_INTERVAL;
		lastTapCell = cell;
		lastTapTime = now;

		if (!doubleTap) return false;
		lastTapCell = -1;
		lastTapTime = -1f;

		Char ch = Actor.findChar( cell );
		if (!(ch instanceof PetSlime) || !ch.isAlive()){
			return false;
		}

		PetSlime pet = (PetSlime) ch;
		pet.waiting = !pet.waiting;
		GLog.i( Messages.get( PetSlime.class, pet.waiting ? "wait_on" : "wait_off" ) );
		if (pet.sprite != null && pet.sprite.visible){
			pet.sprite.showStatus( CharSprite.NEUTRAL,
					Messages.get( PetSlime.class, pet.waiting ? "wait_tag" : "follow_tag" ) );
		}
		return true;
	}

	// ==================================================================
	// 保底：宠物"消失"后必定能还原（硬编码兜底，不依赖死因）
	// ==================================================================

	/** 当前楼层键（层号 + 1000*支线号），用于区分"本层失踪"与"跨层未跟随"。 */
	private static int floorKey() {
		return Dungeon.depth + 1000 * Dungeon.branch;
	}

	/** 是否存在存活的宠物史莱姆实例（含「重组」凝滞中的——二者都算"在场"，不重复生成）。 */
	private static boolean hasLivingPet() {
		if (Dungeon.level != null){
			for (Mob m : Dungeon.level.mobs){
				if (m instanceof PetSlime && m.isAlive()) return true;
			}
		}
		for (Char ch : Actor.chars()) {
			if (ch instanceof PetSlime && ch.isAlive()) return true;
		}
		return false;
	}

	/** 是否处于可安全生成宠物的地牢场景（避免在换层/营地/结算等上下文误生成）。 */
	private static boolean onDungeonFloor() {
		if (Dungeon.hero == null || !Dungeon.hero.isAlive() || Dungeon.level == null) return false;
		if (Dungeon.depth <= 0 || Dungeon.hero.pos < 0) return false;
		return com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.scene()
				instanceof com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
	}

	/**
	 * 记录"玩家已拥有宠物史莱姆"：获得宠物的瞬间就把成长快照写入玩家身上的静默记忆buff（随存档持久化）。
	 * 此后无论宠物因何种原因消失（非 die() 途径被静默移除、跨层搬运丢失、被清场代码误删等）都能据此还原。
	 */
	public static void markOwned( PetSlime pet ) {
		if (Dungeon.hero == null) return;
		PetSlimeMemory mem = Buff.affect( Dungeon.hero, PetSlimeMemory.class );
		mem.owned = true;
		mem.dead = false;
		mem.leftBehind = false;
		mem.lastFloorKey = floorKey();
		captureSnapshot( pet, mem );
	}

	/** 把宠物的当前成长写入记忆快照（死亡/消失后据此还原）。 */
	private static void captureSnapshot( PetSlime pet, PetSlimeMemory mem ) {
		mem.level = pet.petLevel;
		mem.exp = pet.petExp;
		mem.bonusAtk = pet.bonusAtk;
		mem.attackCount = pet.attackCount;
		mem.evolution = pet.evolution;
	}

	/**
	 * 进层保底（每次抵达楼层时由 GameScene 调用：下楼/跌落/上楼/读档/复活/支线返回全覆盖）：
	 * 1) 场上有存活宠物 → 登记/刷新成长快照（兼容旧档首次登记），并清除死亡/未跟随标记；
	 * 2) 宠物已死亡 → 仅在"真正的新楼层"满血复活（沿用既有口径，防上下楼往返刷复活）；
	 * 3) 宠物非死亡却不在场上 → 直接还原（满血）：覆盖一切"非 die() 途径导致宠物消失"的情况。
	 */
	public static void ensureOnFloor( boolean newFloorDescend ) {
		if (!onDungeonFloor()) return;
		PetSlimeMemory mem = Dungeon.hero.buff( PetSlimeMemory.class );

		if (hasLivingPet()){
			if (mem == null) mem = Buff.affect( Dungeon.hero, PetSlimeMemory.class );
			mem.owned = true;
			mem.dead = false;
			mem.leftBehind = false;
			mem.lastFloorKey = floorKey();
			//刷新成长快照（旧档首次进层登记 / 记录最新成长，供之后任何原因消失时还原）
			for (Char ch : Actor.chars()){
				if (ch instanceof PetSlime && ch.isAlive()){
					captureSnapshot( (PetSlime) ch, mem );
				}
			}
			return;
		}

		if (mem == null || !mem.owned) return;

		if (mem.dead){
			//已死亡：只在真正的新楼层复活（既有设计口径：不随上下楼往返刷复活）
			if (newFloorDescend && spawnRevived( mem, Integer.MAX_VALUE )){
				GLog.p( Messages.get( PetSlime.class, "revive" ) );
			}
			return;
		}

		//本次换层刻意不带跨层盟友（16~20层支线 branch 切换）：宠物仍在原层存档里，不算丢失
		if (mem.leftBehind) return;

		//非死亡却不在场上 = 被非 die() 途径清掉了 → 直接还原
		if (spawnRevived( mem, Integer.MAX_VALUE )){
			GLog.w( Messages.get( PetSlime.class, "restore" ) );
		}
	}

	/**
	 * 本层巡检（由 PetSlimeMemory.act 每3个心跳调用一次）：
	 * 仅处理"最后一次被看见就在本层、如今却不在场上"的失踪——做到本层内即刻还原。
	 * 跨层情况（含支线不带走跨层盟友）交给进层保底处理，避免误判导致重复生成。
	 */
	public static void watchdogSweep() {
		if (!onDungeonFloor()) return;
		PetSlimeMemory mem = Dungeon.hero.buff( PetSlimeMemory.class );
		if (mem == null || !mem.owned || mem.dead || mem.leftBehind) return;
		if (mem.lastFloorKey != floorKey()) return;
		if (hasLivingPet()) return;
		if (spawnRevived( mem, Integer.MAX_VALUE )){
			GLog.w( Messages.get( PetSlime.class, "restore" ) );
		}
	}

	/** 本次换层刻意不带跨层盟友（16~20层 branch 切换）时标记：宠物留在原层，避免保底还原误判为丢失。 */
	public static void noteLeftBehindOnTransition() {
		if (Dungeon.hero == null) return;
		PetSlimeMemory mem = Dungeon.hero.buff( PetSlimeMemory.class );
		if (mem != null && mem.owned) mem.leftBehind = true;
	}

	/**
	 * 成就「王的后代」解锁后：宠物饲料可直接在英雄相邻空格，以指定血量复活已死亡的宠物史莱姆。
	 * 保留原成长等级/进化；与"进入新楼层满血复活"互不冲突。
	 * @return 是否成功复活
	 */
	public static boolean reviveAt( int hp ) {
		if (Dungeon.hero == null || !Dungeon.hero.isAlive() || Dungeon.level == null) return false;
		PetSlimeMemory mem = Dungeon.hero.buff( PetSlimeMemory.class );
		if (mem == null || !mem.owned || !mem.dead) return false;

		return spawnRevived( mem, hp );
	}

	/**
	 * 复活核心：在英雄相邻空格生成一只按记忆成长的宠物史莱姆，HP = min(hp, HT)。
	 * 当前层已存在存活宠物 → 不复活（防重复生成）；无空格 → 失败。
	 */
	private static boolean spawnRevived( PetSlimeMemory mem, int hp ) {
		//当前层已存在存活的宠物则不再复活（防止重复生成）
		for (Char ch : Actor.chars()) {
			if (ch instanceof PetSlime && ch.isAlive()) {
				return false;
			}
		}

		//只在「安全可站立」的相邻格重生：passable 且非 avoid（深渊/陷阱/水井都在 avoid 中）。
		//原实现把 avoid 也当成合法落点，导致宠物被复活在深渊上：occupyCell 会立刻触发
		//Chasm.mobFall 使其坠亡，随后又被无条件清掉死亡标记 → 宠物永久无法再复活。
		ArrayList<Integer> spots = new ArrayList<>();
		for (int n : PathFinder.NEIGHBOURS8) {
			int c = Dungeon.hero.pos + n;
			if (Dungeon.level.insideMap( c )
					&& Dungeon.level.passable[c] && !Dungeon.level.avoid[c]
					&& Actor.findChar( c ) == null) {
				spots.add( c );
			}
		}
		if (spots.isEmpty()) return false;

		PetSlime pet = new PetSlime();
		pet.petLevel   = mem.level;
		pet.petExp     = mem.exp;
		pet.bonusAtk   = mem.bonusAtk;
		pet.attackCount = mem.attackCount;
		pet.evolution  = mem.evolution;
		//按成长等级重算最大生命值（基础生命值 + 巨人化加成，5级前每级+5，之后每级+3），
		//治疗史莱姆额外 +20
		pet.HT = BASE_HT + giantizeHtBonus();
		for (int lvl = 2; lvl <= pet.petLevel; lvl++) {
			pet.HT += (lvl <= 5) ? 5 : 3;
		}
		if (pet.evolution == EVO_HEAL) {
			pet.HT += EVO_HEAL_HT_BONUS;
		}
		pet.HP = Math.max( 1, Math.min( hp, pet.HT ) );
		pet.pos = Random.element( spots );

		//先乐观清除死亡标记：若本次放置因落点问题瞬间致死（例如站上深渊/陷阱触发 mobFall），
		//die() 会立即把它重新置回 true，据此可准确判断"复活是否真的成功"，
		//绝不能再像原来那样在放置之后无条件把它清掉 —— 那会把死亡标记抹掉，宠物将永久无法复活。
		mem.dead = false;

		GameScene.add( pet );
		Dungeon.level.occupyCell( pet );
		if (mem.dead) {
			//放置瞬间即致死：保留死亡标记，下次换层再尝试
			return false;
		}
		if (pet.sprite instanceof PetSlimeSprite) {
			((PetSlimeSprite) pet.sprite).applyScale( pet.petLevel );
			((PetSlimeSprite) pet.sprite).applyEvolution( pet.evolution );
		}

		//还原成功：登记拥有状态与本层在场记录（供本层巡检/后续进层保底继续兜底）
		mem.owned = true;
		mem.lastFloorKey = floorKey();

		return true;
	}

	@Override
	public String description() {
		//显示与实际普攻同口径：吃召唤物戒指/石傀儡玩偶的攻击加成，否则描述里永远是裸攻击
		int minAtk = Math.max( 0, Math.round( SummonRingFuncs.applyAttackBonus( this, bonusAtk ) ) );
		int maxAtk = Math.max( 0, Math.round( SummonRingFuncs.applyAttackBonus( this, 4 + bonusAtk ) ) );
		String desc = Messages.get( this, "desc", petLevel, HP, HT, minAtk, maxAtk,
				petExp, maxExp(),
				petLevel >= 12 ? Messages.get( this, "smash_on" ) : Messages.get( this, "smash_off" ),
				SummonRing.isWorn()
						? Messages.get( this, "reassembly_on" )
						: Messages.get( this, "reassembly_off" ) );
		//保留形态名，不显示进化数值
		if (isEvolved()) {
			desc += Messages.get( this, "desc_evo", evolutionName() );
		}
		return desc;
	}

	@Override
	public void updateSpriteState() {
		super.updateSpriteState();
		//读档/链接恢复体型
		if (sprite instanceof PetSlimeSprite) {
			((PetSlimeSprite) sprite).applyScale( petLevel );
			//读档/链接恢复进化外观
			((PetSlimeSprite) sprite).applyEvolution( evolution );
		}
		//重组中的凝滞表现（读档恢复）
		if (reassembling && sprite != null) {
			sprite.alpha( 0.6f );
			sprite.idle();
		}
	}

	private static final String PET_LEVEL     = "petslime_level";
	private static final String PET_EXP       = "petslime_exp";
	private static final String BONUS_ATK     = "petslime_bonus_atk";
	private static final String ATTACK_COUNT  = "petslime_attack_count";
	private static final String PET_WARNING   = "petslime_warning";
	private static final String IDLE_HEAL     = "petslime_idle_heal";
	private static final String REASSEMBLING  = "petslime_reassembling";
	private static final String EVOLUTION     = "petslime_evolution";
	private static final String WAITING       = "petslime_waiting";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( PET_LEVEL, petLevel );
		bundle.put( PET_EXP, petExp );
		bundle.put( BONUS_ATK, bonusAtk );
		bundle.put( ATTACK_COUNT, attackCount );
		bundle.put( PET_WARNING, petWarning );
		bundle.put( IDLE_HEAL, idleHealTurns );
		bundle.put( REASSEMBLING, reassembling );
		bundle.put( EVOLUTION, evolution );
		bundle.put( WAITING, waiting );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		petLevel = bundle.getInt( PET_LEVEL );
		petExp = bundle.getInt( PET_EXP );
		bonusAtk = bundle.getInt( BONUS_ATK );
		attackCount = bundle.getInt( ATTACK_COUNT );
		petWarning = bundle.getBoolean( PET_WARNING );
		idleHealTurns = bundle.getInt( IDLE_HEAL );
		reassembling = bundle.contains( REASSEMBLING ) && bundle.getBoolean( REASSEMBLING );
		evolution = bundle.contains( EVOLUTION ) ? bundle.getInt( EVOLUTION ) : EVO_NONE;
		waiting = bundle.contains( WAITING ) && bundle.getBoolean( WAITING );
	}
}
