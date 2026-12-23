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
 */

package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.ProjectileBarrierBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalWisp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Eye;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogFist;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ChaliceOfBlood;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ReinforcedDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.ShockingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TenguDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

/**
 * 罡气护符（成就「大道至简」解锁的饰品）：
 * <p>
 * - 随身携带时自动挂载 {@link GasShieldTracker}：护盾不在冷却中即自动生成一圈「气体护盾」，
 *   为你抵挡远程<b>弹道</b>伤害（法杖弹/投掷武器/陷阱/敌方魔法弹）与<b>鲜血圣杯的「刺血」自伤</b>；
 *   <b>不能</b>抵挡激光与闪电；
 * - 护盾存在时，快捷动作按钮出现，点击「摧毁陷阱」→ 护盾炸裂进入冷却，并以英雄为中心
 *   半径 {@link #BURST_RADIUS} 的冲击波摧毁范围内所有陷阱（含隐藏、不触发、不造成伤害）；
 * - 与传奇天赋「弹射物屏障」叠加时，护盾不单独开血条，而是把自身血量并入弹射物屏障；
 * - 数值：血量 = 40 + 玩家等级×2 + 每护符级 10；冷却 = 400 − 每护符级 30。
 */
public class GangQiTalisman extends Trinket {

	{
		image = ItemSpriteSheet.GANGQI_TALISMAN;
	}

	/** 护盾基础血量 */
	public static final int BASE_HP = 40;
	/** 每点玩家等级增加的血量 */
	public static final int HP_PER_HERO_LEVEL = 2;
	/** 每护符级增加的血量 */
	public static final int HP_PER_TRINKET_LEVEL = 10;
	/** 护盾炸裂后的基础冷却回合数 */
	public static final int BASE_COOLDOWN = 400;
	/** 每护符级减少的冷却回合数 */
	public static final int CD_REDUCTION_PER_LEVEL = 30;
	/** 摧毁陷阱的冲击波半径（格） */
	public static final int BURST_RADIUS = 2;

	/** 当前护符等级对应的冷却回合数（负等级按 0 处理）。 */
	public static int cooldownFor( int trinketLevel ){
		return BASE_COOLDOWN - CD_REDUCTION_PER_LEVEL * Math.max( 0, trinketLevel );
	}

	/** 英雄是否随身携带该护符（用于挂载/卸载护盾 Buff）。 */
	public static boolean installed(){
		return trinketLevel( GangQiTalisman.class ) != -1;
	}

	@Override
	protected int upgradeEnergyCost() {
		//与其他饰品一致：6 -> 6(12) -> 8(20) -> 10(30)
		return 6 + 2 * level();
	}

	@Override
	public String statsDesc() {
		int lvl = buffedLvl();
		int hp = BASE_HP + (Dungeon.hero != null ? Dungeon.hero.lvl * HP_PER_HERO_LEVEL : 0)
				+ HP_PER_TRINKET_LEVEL * Math.max( 0, lvl );
		if (isIdentified()){
			return Messages.get(this, "stats_desc", hp, cooldownFor( lvl ));
		} else {
			return Messages.get(this, "typical_stats_desc", hp, cooldownFor( 0 ));
		}
	}

	//*************************** 伤害拦截（由 Char.damage 调用） ***************************

	/**
	 * 气体护盾拦截：英雄受到远程弹道伤害时，优先由护盾承担（未与弹射物屏障叠加时）。
	 * 返回吸收后剩余的溢出伤害（完全吸收返回 0）。
	 * 注意：若已与弹射物屏障叠加，护盾血量已并入屏障，由 {@link ProjectileBarrierBuff} 统一承担。
	 */
	public static int onGasShieldBlock( Hero hero, int dmg, Object src ){
		if (hero == null || dmg <= 0) return dmg;
		//护符不在身上时效果挂起（Buff 只为保留冷却/血量状态而存在）
		if (!installed()) return dmg;
		GasShieldTracker shield = hero.buff( GasShieldTracker.class );
		if (shield == null || shield.shieldHp() <= 0) return dmg;
		if (shield.isMerged()) return dmg;               //已并入弹射物屏障，交给屏障承担
		if (!isBlockable( hero, src )) return dmg;        //只挡弹道与鲜血圣杯自伤，不挡激光/闪电

		int overflow = shield.absorb( dmg );
		return overflow;
	}

	/**
	 * 可拦截判定：
	 * 可挡 = 法杖弹 / 投掷武器 / 敌方魔法弹 / 远距离单位攻击 / <b>飞镖类陷阱</b> / <b>鲜血圣杯「刺血」自伤</b>；
	 * 不可挡 = 激光（棱光/死亡凝视/光明之拳光束/水晶精灵光束）、闪电（DM-100 闪电、闪电法杖、电击陷阱），
	 * 以及除飞镖类以外的其他陷阱（爆炸/落石等不属于弹道）。
	 */
	private static boolean isBlockable( Hero hero, Object src ){
		if (src == null) return false;

		//可抵挡：鲜血圣杯「刺血」自伤（本体非弹道，但属护盾应替英雄承担的伤害）
		if (src instanceof ChaliceOfBlood) return true;

		//不可抵挡：激光与闪电（须先于通用判定，因为闪电法杖是 Wand、电击陷阱是 Trap）
		if (src instanceof DM100.LightningBolt) return false;
		if (src instanceof WandOfLightning) return false;
		if (src instanceof ShockingTrap) return false;
		if (src instanceof CrystalWisp.LightBeam) return false;
		if (src instanceof Eye.DeathGaze) return false;
		if (src instanceof YogFist.BrightFist.LightBeam) return false;

		//可抵挡：法杖弹 / 投掷武器 / 敌方魔法弹
		if (src instanceof Wand) return true;
		if (src instanceof MissileWeapon) return true;
		if (AntiMagic.RESISTS.contains( src.getClass() )) return true;

		//陷阱：仅「飞镖类陷阱」属于弹道可抵挡，其余陷阱一律不挡
		if (src instanceof WornDartTrap || src instanceof PoisonDartTrap
				|| src instanceof TenguDartTrap || src instanceof ReinforcedDartTrap) return true;

		//远距离单位攻击
		if (src instanceof Char && hero.pos >= 0 && Dungeon.level != null && hero.pos < Dungeon.level.length()){
			Char attacker = (Char) src;
			return !Dungeon.level.adjacent( attacker.pos, hero.pos );
		}
		return false;
	}

	//*************************** 摧毁陷阱冲击波 ***************************

	/**
	 * 以英雄为中心、半径 {@link #BURST_RADIUS} 的冲击波：摧毁范围内所有陷阱
	 * （含未发现的隐藏陷阱；直接从地图移除、不触发效果、不造成伤害）。
	 * 返回被摧毁的陷阱数量。
	 */
	public static int burstDestroyTraps( Hero hero ){
		if (hero == null || Dungeon.level == null) return 0;
		Level level = Dungeon.level;
		int destroyed = 0;

		if (level.traps != null && level.traps.size > 0){
			int[] cells = level.traps.keyArray();
			for (int cell : cells){
				if (cell < 0 || cell >= level.length()) continue;
				if (level.distance( hero.pos, cell ) > BURST_RADIUS) continue;
				if (level.traps.get( cell ) == null) continue;
				//移出地图并把地形还原为普通地面（Level.set 内部会移除该格陷阱对象）
				Level.set( cell, Terrain.EMPTY );
				GameScene.updateMap( cell );
				destroyed++;
			}
		}

		//冲击波视觉：逐格喷出青色气体（由近及远，读作向外扩散的圆环）
		CellEmitter.get( hero.pos ).burst( Speck.factory( Speck.STEAM ), 12 );
		for (int cell = 0; cell < level.length(); cell++){
			int d = level.distance( hero.pos, cell );
			if (d > 0 && d <= BURST_RADIUS && level.heroFOV[cell]){
				CellEmitter.get( cell ).burst( Speck.factory( Speck.STEAM ), 4 );
			}
		}
		if (hero.sprite != null){
			hero.sprite.centerEmitter().burst( Speck.factory( Speck.STEAM ), 10 );
		}
		Sample.INSTANCE.play( Assets.Sounds.GAS );
		return destroyed;
	}

	/**
	 * 气体护盾跟踪 Buff：挂在英雄身上，负责护盾血量/冷却记账、自动生成、按钮挂载。
	 * 饰品被丢弃时效果挂起（护盾失效、按钮收起、图标隐藏），但血量与冷却状态保留，
	 * 防止「丢地再捡起」刷新冷却或回满护盾；护盾存活期间由快捷动作按钮
	 * {@link com.shatteredpixel.shatteredpixeldungeon.ui.GasShieldQuickButton} 触发「摧毁陷阱」。
	 */
	public static class GasShieldTracker extends Buff {

		{
			type = buffType.POSITIVE;
			//复活/宝库往返时保留护盾与冷却，避免刷盾
			revivePersists = true;
		}

		/** 当前护盾血量（0 = 无护盾） */
		private int shieldHp = 0;
		/** 满血值（按英雄等级与护符等级重算） */
		private int maxShieldHp = 0;
		/** 剩余冷却回合（>0 表示冷却中，不生成护盾） */
		private int cooldownTurns = 0;
		/** 是否已把血量并入传奇天赋「弹射物屏障」 */
		private boolean merged = false;

		public int shieldHp(){ return shieldHp; }
		public int maxShieldHp(){ return maxShieldHp; }
		public boolean isMerged(){ return merged; }

		/** 护盾是否处于可用状态（按钮显示条件）。 */
		public boolean shieldActive(){ return shieldHp > 0; }

		@Override
		public boolean act(){
			if (target == null || !target.isAlive()){
				detach();
				return true;
			}

			Hero hero = Dungeon.hero;
			ProjectileBarrierBuff barrier = (hero != null) ? hero.buff( ProjectileBarrierBuff.class ) : null;

			if (merged && shieldHp > 0 && barrier == null){
				//叠加的弹射物屏障被击碎 → 气体随之飘散，进入冷却（护符不在身上时也要结算）
				shieldHp = 0;
				maxShieldHp = 0;
				merged = false;
				startCooldown();
			}

			//饰品已丢弃/移出背包 → 挂起效果并收起快捷按钮，但保留护盾血量与冷却进度。
			//不能直接 detach：重新携带时 Regeneration 会挂载全新的 Buff（冷却清零），
			//丢地再捡起即可刷新冷却、回满护盾。
			if (!GangQiTalisman.installed()){
				if (cooldownTurns > 0){
					cooldownTurns--;
				}
				//既无护盾也不在冷却 → 没有需要保留的状态，卸载；重新携带时按正常流程生成护盾
				if (cooldownTurns <= 0 && shieldHp <= 0 && !merged){
					detach();
					return true;
				}
				BuffIndicator.refreshHero();
				spend( 1f );
				return true;
			}

			if (cooldownTurns > 0){
				cooldownTurns--;
				if (cooldownTurns == 0){
					spawnShield( hero );
				}
				BuffIndicator.refreshHero();
				spend( 1f );
				return true;
			}

			if (hero != null){
				if (shieldHp <= 0){
					//自动生成（不在冷却中即补满）
					spawnShield( hero );
				} else {
					if (!merged && barrier != null){
						//护盾已存在、此刻才出现弹射物屏障（如本层刚获得该天赋）→ 并入屏障
						merged = true;
						barrier.addGasHp( shieldHp );
					} else if (merged && barrier != null){
						//楼层刷新后重新并入（弹射物屏障每层刷新会重置血量，需把气体加成补回去）
						barrier.resyncGasHp( shieldHp );
					}
				}
			}

			BuffIndicator.refreshHero();
			spend( 1f );
			return true;
		}

		/** 生成护盾：血量 = 40 + 玩家等级×2 + 每护符级 10；若已有弹射物屏障则并入之。 */
		private void spawnShield( Hero hero ){
			int lvl = GangQiTalisman.trinketLevel( GangQiTalisman.class );
			int heroLvl = (hero != null) ? hero.lvl : 0;
			int hp = BASE_HP + heroLvl * HP_PER_HERO_LEVEL + HP_PER_TRINKET_LEVEL * Math.max( 0, lvl );

			ProjectileBarrierBuff barrier = (hero != null) ? hero.buff( ProjectileBarrierBuff.class ) : null;
			if (barrier != null){
				merged = true;
				shieldHp = hp;
				maxShieldHp = hp;
				barrier.addGasHp( hp );
			} else {
				merged = false;
				shieldHp = hp;
				maxShieldHp = hp;
			}

			BuffIndicator.refreshHero();
			if (hero != null && hero.sprite != null){
				hero.sprite.centerEmitter().burst( Speck.factory( Speck.STEAM ), 8 );
			}
			Sample.INSTANCE.play( Assets.Sounds.GAS );
			GLog.p( Messages.get( GangQiTalisman.class, "spawn", hp ) );
		}

		private void startCooldown(){
			cooldownTurns = cooldownFor( GangQiTalisman.trinketLevel( GangQiTalisman.class ) );
			merged = false;
			BuffIndicator.refreshHero();
		}

		/** 未叠加时：消耗护盾血量吸收伤害，返回剩余溢出伤害。血量耗尽则进入冷却。 */
		public int absorb( int dmg ){
			if (dmg <= 0 || shieldHp <= 0) return dmg;
			int absorbed = Math.min( dmg, shieldHp );
			shieldHp -= absorbed;
			if (shieldHp <= 0){
				shieldHp = 0;
				maxShieldHp = 0;
				startCooldown();
				GLog.w( Messages.get( GangQiTalisman.class, "broken" ) );
			} else {
				BuffIndicator.refreshHero();
			}
			return dmg - absorbed;
		}

		//==================== 摧毁陷阱（由 ui/GasShieldQuickButton 调用） ====================

		public void doAction(){
			//饰品已不在身上（丢弃后的下一回合前按了快捷按钮）→ 直接撤销
			if (!GangQiTalisman.installed() || !shieldActive()){
				return;
			}
			Hero hero = Dungeon.hero;
			if (hero == null || !hero.isAlive()) return;

			//若已叠加到弹射物屏障：从屏障中移除并入的气体血量
			ProjectileBarrierBuff barrier = hero.buff( ProjectileBarrierBuff.class );
			if (merged && barrier != null){
				if (barrier.removeGasHp()){
					barrier.detach();
				}
			}

			shieldHp = 0;
			maxShieldHp = 0;
			merged = false;
			startCooldown();

			int destroyed = burstDestroyTraps( hero );
			if (destroyed > 0){
				GLog.w( Messages.get( GangQiTalisman.class, "burst", destroyed ) );
			} else {
				GLog.w( Messages.get( GangQiTalisman.class, "burst_none" ) );
			}
		}

		@Override
		public void detach(){
			super.detach();
		}

		//==================== 持久化 ====================

		private static final String SHIELD_HP = "shield_hp";
		private static final String MAX_SHIELD_HP = "max_shield_hp";
		private static final String COOLDOWN_TURNS = "cooldown_turns";
		private static final String MERGED = "merged";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( SHIELD_HP, shieldHp );
			bundle.put( MAX_SHIELD_HP, maxShieldHp );
			bundle.put( COOLDOWN_TURNS, cooldownTurns );
			bundle.put( MERGED, merged );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			shieldHp = bundle.getInt( SHIELD_HP );
			maxShieldHp = bundle.getInt( MAX_SHIELD_HP );
			cooldownTurns = bundle.getInt( COOLDOWN_TURNS );
			merged = bundle.getBoolean( MERGED );

			//存档字段异常/旧档缺字段时修正，避免血条出现 0/0（NaN）或负冷却
			if (shieldHp < 0) shieldHp = 0;
			if (maxShieldHp < shieldHp) maxShieldHp = shieldHp;
			if (cooldownTurns < 0) cooldownTurns = 0;
		}

		//==================== Buff 图标/文本 ====================

		@Override
		public int icon(){
			//护符不在身上时隐藏 Buff 图标（Buff 仅为保留冷却/护盾血量而挂起）
			return GangQiTalisman.installed() ? BuffIndicator.ARMOR : BuffIndicator.NONE;
		}

		@Override
		public void tintIcon( Image icon ){
			icon.hardlight( 0.17f, 0.85f, 0.78f ); //青色罡气
		}

		@Override
		public String iconTextDisplay(){
			if (cooldownTurns > 0) return Integer.toString( cooldownTurns );
			return Integer.toString( shieldHp );
		}

		@Override
		public String name(){
			return Messages.get( GangQiTalisman.class, "shield_name" );
		}

		@Override
		public String desc(){
			if (cooldownTurns > 0){
				return Messages.get( GangQiTalisman.class, "shield_desc_cooldown", cooldownTurns );
			}
			return Messages.get( GangQiTalisman.class, "shield_desc", shieldHp, maxShieldHp );
		}
	}
}
