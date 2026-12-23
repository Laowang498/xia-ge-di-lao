/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 强化石·盗贼方向2【刺客】装甲主动技：暗影斩（替换「暗影映像」）。
 * 指定一个可见敌人，在其四角召唤自身映像（分身不可选取，纯视觉实体）；
 * 从下回合开始，每个未斩击的映像挨个朝敌人位移斩击并穿过敌人（每回合一个，共 4 回合），
 * 每次斩击造成 7~15 点物理伤害；最后一个映像斩击完毕后英雄穿身并穿回原位置（起止同格），
 * 对敌人造成 15% 已损生命值的物理伤害（BOSS 为 7%，向下取整保底 1 点）。
 *
 * 天赋（刺客方向版，复用原点数）：
 *  - 影铸造之刃 SHADOW_BLADE：映像命中 25/40/70/100% 麻醉 1 回合，25/35/50/70% 使用主人武器附魔；
 *  - 影塑之甲 CLONED_ARMOR：映像命中时英雄获得护甲 DR 面板 10/15/20/25% 防御增幅，持续 3/3/4/5 回合。
 * 充能消耗 80；四角被占时回退敌人 8 邻格最近空格，全无空格则施放失败不耗充能。
 * 序列走英雄 Buff（ArrowRainArea 同款模式）：换层失效、字段全序列化，旧存档零影响。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.rogue.RogueStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.ShadowSlashFx;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class ShadowSlash extends ArmorAbility {

	{
		baseChargeUse = 80f;
	}

	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	/** 动态面板：按当前装备显示实际 7+N~15+M 伤害区间与珠光护手暴击率。 */
	@Override
	public String desc() {
		int[] range = RogueStoneFuncs.slashDamageRange( com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero );
		int crit = com.shatteredpixel.shatteredpixeldungeon.Dungeon.hasLegendTalent(
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.PEARL_GAUNTLET )
				? com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
						.pearlGauntletCritPercent( com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero )
				: -1;
		if (crit >= 0){
			return Messages.get( this, "desc_crit", range[0], range[1], crit );
		}
		return Messages.get( this, "desc_plain", range[0], range[1] );
	}

	@Override
	protected void activate( Armor armor, Hero hero, Integer target ) {
		if (target == null){
			return;
		}

		if (hero.buff( ShadowSlashSequence.class ) != null){
			GLog.w( Messages.get( this, "already_active" ) );
			return;
		}

		Char enemy = Actor.findChar( target );
		if (enemy == null || enemy == hero || !enemy.isAlive()
				|| enemy.alignment != Char.Alignment.ENEMY
				|| !Dungeon.level.heroFOV[enemy.pos]){
			GLog.w( Messages.get( this, "no_target" ) );
			return;
		}

		ArrayList<Integer> cells = pickCornerCells( enemy );
		if (cells.isEmpty()){
			GLog.w( Messages.get( this, "no_space" ) );
			return;
		}

		ShadowSlashSequence seq = Buff.affect( hero, ShadowSlashSequence.class );
		seq.setup( enemy, cells );

		armor.charge -= chargeUse( hero );
		Item.updateQuickslot();

		ShadowSlashFx.summon( cells );
		GLog.p( Messages.get( this, "active" ) );

		hero.busy();
		hero.spendAndNext( 1f );
	}

	/**
	 * 四角选取：对角 4 格优先；被占用/不可通行 → 敌人 8 邻格最近空格（各角去重）；
	 * 全无空格返回空列表（施放失败）。
	 */
	private static ArrayList<Integer> pickCornerCells( Char enemy ){
		ArrayList<Integer> picked = new ArrayList<>();
		int w = Dungeon.level.width();
		int[] diagonals = { -(w + 1), -(w - 1), w - 1, w + 1 };
		for (int d : diagonals){
			int c = enemy.pos + d;
			if (freeCell( c ) && !picked.contains( c )){
				picked.add( c );
				continue;
			}
			//回退：敌人 8 邻格中最近的可用空格（去重、不在已选集合）
			int best = -1;
			int bestD = Integer.MAX_VALUE;
			for (int n : PathFinder.NEIGHBOURS8){
				int cand = enemy.pos + n;
				if (!freeCell( cand ) || picked.contains( cand ) || cand == enemy.pos) continue;
				int dist = Math.abs( cand % w - (enemy.pos + d) % w )
						+ Math.abs( cand / w - (enemy.pos + d) / w );
				if (dist < bestD){
					bestD = dist;
					best = cand;
				}
			}
			if (best != -1){
				picked.add( best );
			}
		}
		return picked;
	}

	private static boolean freeCell( int cell ){
		Level level = Dungeon.level;
		if (level == null || cell < 0 || cell >= level.length()) return false;
		if (!level.passable[cell]) return false;
		return Actor.findChar( cell ) == null;
	}

	@Override
	public int icon() {
		return HeroIcon.SHADOW_SLASH;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.SHADOW_BLADE, Talent.CLONED_ARMOR, Talent.PERFECT_COPY, Talent.HEROIC_ENERGY};
	}

	//======================================================================
	// 暗影斩序列（英雄 Buff）：0~3 = 分身逐回合斩击，4 = 英雄终结斩
	//======================================================================

	public static class ShadowSlashSequence extends Buff {

		{
			type = buffType.POSITIVE;
		}

		public int stage = 0;
		public int enemyId = 0;
		public int hitCount = 0;            //命中斩击数（完美克隆镜像数量）
		private int lastSlashBase = 11;     //最近一次斩击基础伤害（7~15，+4 镜像生命用；瞬态不入档）
		public ArrayList<Integer> cells = new ArrayList<>();
		private int depth = -1;
		private int branch = -1;
		private boolean started = false;    //跳过激活当回合，实现「从下回合开始」

		public void setup( Char enemy, ArrayList<Integer> cells ){
			this.stage = 0;
			this.enemyId = enemy.id();
			this.hitCount = 0;
			this.cells = new ArrayList<>( cells );
			this.started = false;
			this.depth = Dungeon.depth;
			this.branch = Dungeon.branch;
		}

		private ArrayList<Integer> remainingCells(){
			ArrayList<Integer> rest = new ArrayList<>();
			for (int i = stage; i < cells.size(); i++){
				rest.add( cells.get( i ) );
			}
			return rest;
		}

		@Override
		public boolean act() {
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || Dungeon.level == null
					|| depth != Dungeon.depth || branch != Dungeon.branch){
				ShadowSlashFx.dissipateAll( remainingCells() );
				detach();
				return true;
			}

			//激活当回合只等待，斩击从下回合开始
			if (!started){
				started = true;
				spend( TICK );
				return true;
			}

			Char enemy = (Char) Actor.findById( enemyId );
			if (enemy == null || !enemy.isAlive()){
				//目标已死亡：剩余分身消散，终结斩取消；效果结束仍按命中斩击数生成镜像
				ShadowSlashFx.dissipateAll( remainingCells() );
				RogueStoneFuncs.spawnMirrors( hero, hitCount, lastSlashBase );
				detach();
				return true;
			}

			if (stage < cells.size()){
				int from = cells.get( stage );
				int to = 2 * enemy.pos - from;      //对角镜像：穿过敌人到对侧
				boolean hit = Char.hit( hero, enemy, false );
				boolean inFov = Dungeon.level.heroFOV[enemy.pos] || Dungeon.level.heroFOV[from];
				ShadowSlashFx.cloneDash( from, to, enemy, hit, inFov );
				if (hit){
					//伤害区间：基础 7~15 + 攻击力增强（面板实际数值）；珠光护手可暴击（×1.5 封顶）
					int[] range = RogueStoneFuncs.slashDamageRange( hero );
					int dmg = Random.NormalIntRange( range[0], range[1] );
					lastSlashBase = dmg;            //记录基础斩击伤害（完美克隆 +4 镜像生命用）
					dmg = com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
							.applyPearlSkillCrit( enemy, dmg );
					hitCount++;
					//影铸造之刃（附魔在伤害前结算）+ 影塑之甲（防御增幅）
					dmg = RogueStoneFuncs.onImageHit( hero, enemy, dmg );
					enemy.damageFromPhysicalAttack( dmg, hero );
					if (enemy.isAlive()){
						RogueStoneFuncs.applyNumb( hero, enemy );   //影铸造之刃·麻醉（伤害后）
					} else {
						ShadowSlashFx.dissipateAll( remainingCells() );
						RogueStoneFuncs.spawnMirrors( hero, hitCount, lastSlashBase );
						detach();
						return true;
					}
				} else if (enemy.sprite != null){
					enemy.sprite.showStatus( CharSprite.NEUTRAL, enemy.defenseVerb() );
				}
				stage++;
			} else {
				//终结斩：英雄冲向敌人攻击一次触发斩击（演出），随后穿回原位置；
				//伤害与终结提示延迟到攻击瞬间结算（瞬时 actor，不入档：极小概率存档窗口内丢失，无崩溃风险）
				float ratio = enemy.properties().contains( Char.Property.BOSS ) ? 0.07f : 0.15f;
				final int finishDmg = Math.max( 1, Math.round( (enemy.HT - enemy.HP) * ratio ) );
				ShadowSlashFx.heroFinish( hero, enemy );
				final Hero fHero = hero;
				final Char fEnemy = enemy;
				final int fBase = lastSlashBase;
				Actor delayed = new Actor(){
					@Override
					protected boolean act() {
						Actor.remove( this );
						if (fHero.isAlive() && fEnemy.isAlive()){
							//终结斩同样可被珠光护手暴击（×1.5 封顶）
							int dmg = com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
									.applyPearlSkillCrit( fEnemy, finishDmg );
							fEnemy.damageFromPhysicalAttack( dmg, fHero );
							GLog.p( Messages.get( ShadowSlashSequence.class, "finish", dmg ) );
						}
						return true;
					}
				};
				Actor.addDelayed( delayed, 0.2f );
				//效果结束：完美克隆按命中斩击数生成镜像
				RogueStoneFuncs.spawnMirrors( hero, hitCount, fBase );
				detach();
				return true;
			}

			spend( TICK );
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.NONE;
		}

		private static final String STAGE   = "stage";
		private static final String ENEMY   = "enemy_id";
		private static final String CELLS   = "cells";
		private static final String DEPTH   = "depth";
		private static final String BRANCH  = "branch";
		private static final String STARTED = "started";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( STAGE, stage );
			bundle.put( ENEMY, enemyId );
			int[] arr = new int[cells.size()];
			for (int i = 0; i < arr.length; i++) arr[i] = cells.get( i );
			bundle.put( CELLS, arr );
			bundle.put( DEPTH, depth );
			bundle.put( BRANCH, branch );
			bundle.put( STARTED, started );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			stage = bundle.getInt( STAGE );
			enemyId = bundle.getInt( ENEMY );
			cells = new ArrayList<>();
			if (bundle.contains( CELLS )){
				for (int c : bundle.getIntArray( CELLS )){
					cells.add( c );
				}
			}
			depth = bundle.getInt( DEPTH );
			branch = bundle.getInt( BRANCH );
			started = bundle.getBoolean( STARTED );
		}
	}

	//======================================================================
	// 影塑之甲·防御增幅（护甲 DR 面板 ×N%，FlavourBuff 自然计时）
	//======================================================================

	public static class ShadowArmorBoost extends FlavourBuff {

		{
			type = buffType.POSITIVE;
		}

		public float pct = 0f;

		public int bonusDr( Hero hero ){
			if (pct <= 0 || hero == null || hero.belongings == null || hero.belongings.armor() == null){
				return 0;
			}
			return Math.round( hero.belongings.armor().DRMax() * pct );
		}

		@Override
		public int icon() {
			return BuffIndicator.NONE;
		}

		private static final String PCT = "pct";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( PCT, pct );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			pct = bundle.getFloat( PCT );
		}
	}
}
