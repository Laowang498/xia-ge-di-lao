/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 变怪物挑战——主动技能效果中枢（T15~T17：除老鼠支援外的 8 个主动技能）。
 *
 * 技能清单（天赋文本为规格，数值逐字对照 MobTalent.desc1/desc2）：
 *  ① GUARD_CHARGE 冲锋盾击（老鼠守卫）：朝 2/3 格指定地点位移，命中敌人停下、击退 1 格并造成 2~7 / 5~9 伤害，
 *     击退到墙上眩晕 2 回合；不可越墙；冷却 75。
 *  ② CRAB_BURROW 挖洞（下水道螃蟹）：原地生成土堆并隐身不可选取，最多持续 6/10 回合；
 *     离开该格立刻结束、土堆消失；冷却 80。
 *  ③ SLIME_BASH 史莱姆撞击（史莱姆）：冲向 4 格内敌人，击退 1/2 格，
 *     自身获得 4+15% / 6+25% 当前生命值护盾持续 3/5 回合；冷却 30。
 *  ④ GOO_SLAM 砸击（粘咕）：原地 3×3 标识 → 下回合扩大为 5×5 并砸下，15~25 / 20~35 物理；冷却 25/20。
 *  ⑤ KING_SLAM 砸击（超巨型史莱姆）：原地 3×3 标识 → 下回合砸下，10~22 / 13~28 物理；冷却 12；受法术增幅+珠光护手。
 *  ⑥ KING_LEAP 跃击（超巨型史莱姆）：标记 12 格内一个空格 3×3 → 下回合扩为 5×5 → 再下回合跳至该地砸下，
 *     10~22 / 15~32 物理；技能期间自身无法操作；冷却 40；受法术增幅+珠光护手。
 *  ⑦ KING_DASH 冲刺撞击（超巨型史莱姆）：标记 6 格十字范围内目标 → 下回合冲刺至多 8 格，
 *     路径敌人受 12~24 / 15~30 物理；撞墙则标记撞点 4 格内 50% 空格，下回合落石 15~30；
 *     受法术增幅+珠光护手；无法攻击空中单位（天赋文本未写冷却 → 无冷却，待用户复核）。
 *  ⑧ KING_MIST 毒雾（超巨型史莱姆）：在自身位置释放毒雾逐渐扩散（约 10 回合）；冷却 100/80；
 *     本形态对毒雾免疫（复用 SuperGiantSlime 自产毒雾免疫口径，见 MobFormTracker.immunities）。
 *
 * 通用口径：
 *  - 硬门槛：全部入口经 MobTalentFuncs.useActiveSkill（挑战激活 + 当前形态匹配 + 档位>0）；
 *  - 冲击/砸击类为地面效果：飞行（flying）单位不受伤害（"无法攻击空中单位"）；
 *  - "受法术增幅和珠光护手效果增幅" = 伤害先乘 AffixStats.magicMultiplier()，
 *    再走 LegendTalentFuncs.applyColossusSkillCrit（珠光护手暴击显式入口，物理口径先例）；
 *  - 多回合蓄力/冲刺状态用挂英雄的 Buff 承载（随存档持久化，跨读档不丢）；换楼层作废（LandingMarker 先例）；
 *  - 击退统一走 WandOfBlastWave.throwChar（ElfColossusFuncs.knockbackAway 同款）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobform;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ColossusShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MobEnergy;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DelayedRockFall;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DirtMound;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Chains;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.shatteredpixel.shatteredpixeldungeon.effects.PioneerBarrierFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.effects.SupportBombFx;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class MobFormSkillFuncs {

	private MobFormSkillFuncs(){}

	// ==================== 伤害/表现通用 ====================

	/** "受法术增幅和珠光护手效果增幅"：法术增幅乘区 + 珠光护手暴击（物理口径显式入口）。 */
	private static int ampDamage( Char victim, int dmg, boolean amp ){
		if (!amp || victim == null || dmg <= 0){
			return dmg;
		}
		dmg = Math.round( dmg * AffixStats.magicMultiplier() );
		return LegendTalentFuncs.applyColossusSkillCrit( victim, dmg );
	}

	/** 砸击/冲刺为地面效果：飞行单位不受伤害（"无法攻击空中单位"）。 */
	private static boolean groundable( Char ch ){
		return ch != null && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY && !ch.flying;
	}

	/** 以 center 为中心、切比雪夫距离 ≤ dist 的通行格集合（SuperGiantSlime.areaCells 同款）。 */
	private static ArrayList<Integer> areaCells( int center, int dist ){
		ArrayList<Integer> cells = new ArrayList<>();
		for (int dy = -dist; dy <= dist; dy++){
			for (int dx = -dist; dx <= dist; dx++){
				int cell = center + dx + dy * Dungeon.level.width();
				if (cell >= 0 && cell < Dungeon.level.length() && Dungeon.level.passable[cell]){
					cells.add( cell );
				}
			}
		}
		return cells;
	}

	/** 砸地表现：落石粒子 + 震屏 + 音效。 */
	private static void fxSlam( int center, int radius ){
		for (int cell : areaCells( center, radius )){
			CellEmitter.get( cell ).start( Speck.factory( Speck.ROCK ), 0.07f, 8 );
		}
		PixelScene.shake( 3, 0.5f );
		Sample.INSTANCE.play( Assets.Sounds.ROCKS );
	}

	/** 1 回合地面预警标记（ElfColossusFuncs.scheduleLanding 同款视觉）。 */
	private static void markCells( ArrayList<Integer> cells, float dur ){
		for (int cell : cells){
			GameScene.targetedCell( cell, dur );
		}
	}

	// ==================== ① 冲锋盾击（老鼠守卫） ====================

	public static void useGuardCharge( final Hero hero, final int lv ){
		final int maxCells = (lv >= 2) ? 3 : 2;
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null || hero.pos == cell){
					return;	//取消/原地：不消耗
				}
				if (Dungeon.level.distance( hero.pos, cell ) > maxCells){
					GLog.w( "冲锋盾击：目标超出 " + maxCells + " 格范围" );
					return;
				}
				Ballistica path = new Ballistica( hero.pos, cell,
						Ballistica.STOP_SOLID | Ballistica.STOP_TARGET );
				ChargeResult r = walkChargePath( hero, path, maxCells, true );
				moveHero( hero, r.stopCell );

				Char hit = r.hitEnemy;
				if (hit != null){
					int dmg = (lv >= 2) ? Random.NormalIntRange( 5, 9 ) : Random.NormalIntRange( 2, 7 );
					hit.damageFromPhysicalAttack( dmg, hero );
					if (hit.isAlive()){
						knockbackWallStun( hero, hit, 1 );
					}
					GLog.p( "冲锋盾击：撞上了 " + hit.name() + "！" );
					//黄金老鼠守卫·黄金卫队+2：所有召唤的黄金老鼠守卫也朝目标使用冲锋盾击
					if (hit.isAlive() && MobTalentFuncs.levelOf( hero, MobTalent.GUARD_GOLDEN_TEAM ) >= 2){
						goldenGuardsCharge( hit.pos, lv );
					}
				}
				//冷却 75 回合（天赋文本两档均为75；与其它技能同口径：成功执行时设置，取消/超范围不消耗）
				MobFormTracker.setCooldown( hero, MobTalent.GUARD_CHARGE, 75 );
				hero.spendAndNext( Actor.TICK );
			}

			@Override
			public String prompt(){
				return "冲锋盾击：选择 " + maxCells + " 格内的地点/目标（撞到敌人会停下并击退）";
			}
		} );
	}

	/** 击退 cells 格；去路被堵（撞墙/被占）则眩晕 2 回合（冲锋盾击专属口径）。 */
	private static void knockbackWallStun( Char origin, Char victim, int cells ){
		if (victim == null || !victim.isAlive()){
			return;
		}
		//方向：从 origin 指向 victim 的延长线（ElfColossusFuncs.knockbackAway 同款）
		Ballistica dir = new Ballistica( origin.pos, victim.pos, Ballistica.MAGIC_BOLT );
		if (dir.path.size() <= dir.dist + 1){
			return;
		}
		int next = dir.path.get( dir.dist + 1 );
		boolean blocked = (next == victim.pos)
				|| !Dungeon.level.insideMap( next )
				|| Dungeon.level.solid[next]
				|| Actor.findChar( next ) != null;
		if (blocked){
			//撞到墙上：原地眩晕 2 回合
			Buff.prolong( victim, Paralysis.class, 2f );
			if (Dungeon.level.heroFOV[ victim.pos ]){
				GLog.w( victim.name() + " 被撞在墙上，眩晕了 2 回合！" );
			}
			return;
		}
		//逐格击退（途中受阻则提前停）
		for (int i = 0; i < cells && victim.isAlive(); i++){
			if (!Dungeon.level.insideMap( next ) || Dungeon.level.solid[next] || Actor.findChar( next ) != null){
				break;
			}
			WandOfBlastWave.throwChar( victim, new Ballistica( victim.pos, next, Ballistica.MAGIC_BOLT ),
					1, false, false, origin );
			if (victim.pos != next){
				break;	//免疫击退/被挡，不再推
			}
			dir = new Ballistica( origin.pos, victim.pos, Ballistica.MAGIC_BOLT );
			if (dir.path.size() <= dir.dist + 1){
				break;
			}
			next = dir.path.get( dir.dist + 1 );
		}
	}

	// ==================== ② 挖洞（下水道螃蟹 / 寄居蟹·蟹不bro） ====================

	/** 蟹不bro（下水道螃蟹）：冷却键=CRAB_BURROW（兼容旧入口）。 */
	public static void useCrabBurrow( Hero hero, int lv ){
		useBurrow( hero, MobTalent.CRAB_BURROW, lv, 80 );
	}

	/**
	 * 挖洞通用入口（蟹·蟹不bro / 寄居蟹·蟹不bro 共用实现，冷却键=各自天赋）。
	 * @param talent 主动技能天赋（决定冷却归属）
	 * @param lv 天赋档位（1/2 → 6/10 回合）
	 * @param cooldown 施放成功后的冷却回合
	 */
	public static void useBurrow( Hero hero, MobTalent talent, int lv, int cooldown ){
		int cell = hero.pos;
		//该格已有堆（物品/土堆）时不能挖：placeHeap 会覆盖堆导致物品丢失
		if (Dungeon.level.heaps.get( cell ) != null){
			GLog.w( "挖洞：这一格已有物品堆积，无法挖洞" );
			return;
		}
		float turns = (lv >= 2) ? 10f : 6f;

		//原地生成临时钻地土堆（标记为 burrow，不可挖掘/炸开/震地出奖励）
		DirtMound.placeBurrowHeap( Dungeon.level, cell );
		GameScene.updateMap( cell );

		//不用定时版 affect：定时 FlavourBuff 的 act() 只在到期那一刻运行一次，
		//期间"离开该格立刻结束"的位置检查永远不会执行（BUG：移动后隐身不解除）。
		//改用非定时 attach + 每回合 act 手动倒计时（2026-10-13 修复）
		Burrow burrow = Buff.affect( hero, Burrow.class );
		burrow.left = turns;
		burrow.burrowCell = cell;
		burrow.moundCell = cell;
		burrow.depth = Dungeon.depth;

		MobFormTracker.setCooldown( hero, talent, cooldown );
		hero.spendAndNext( Actor.TICK );
		GLog.p( "挖洞：钻入土堆隐藏行踪（最多 " + (int)turns + " 回合，离开该格立刻结束）" );
	}

	/**
	 * 挖洞隐身（继承原版 Invisibility：怪物不可选取/索敌丢失；攻击会打破隐身，原版口径）。
	 * 额外规则：离开该格立刻结束并移除土堆；持续到时也移除土堆。
	 * 每回合 act 检查位置与剩余时长（非定时 attach，见 useCrabBurrow 注释）；
	 * 隐身期间隐藏螃蟹模型——视觉上"变为土堆"（土堆堆落已在该格渲染，TimeLord 同款每回合刷新防重置）。
	 */
	public static class Burrow extends Invisibility {

		public int burrowCell = -1;
		public int moundCell = -1;
		public int depth = -1;
		/** 归属主动技能（蟹·蟹不bro / 寄居蟹·蟹不bro；随存档持久，用于形态切换自毁判定）。 */
		public MobTalent talent = MobTalent.CRAB_BURROW;
		/** 剩余回合数（非定时 attach，手动倒计时；随存档持久化） */
		public float left = 0f;

		{
			type = buffType.POSITIVE;
		}

		@Override
		public boolean attachTo( Char target ){
			if (super.attachTo( target )){
				hideSprite();
				return true;
			}
			return false;
		}

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			//离开该格 / 换层 / 到时 / 换形态（天赋失效） / 异常 → 立刻结束
			if (hero == null || !hero.isAlive()
					|| hero.pos != burrowCell || Dungeon.depth != depth
					|| MobTalentFuncs.levelOf( hero, talent ) <= 0
					|| (left -= Actor.TICK) <= 0f){
				detach();
				return true;
			}
			hideSprite();   //每回合重申（防其它逻辑恢复透明度，同 TimeLord 口径）
			spend( TICK );
			return true;
		}

		private void hideSprite(){
			if (target != null && target.sprite != null && target.sprite.visible){
				target.sprite.alpha( 0f );
			}
		}

		@Override
		public void detach(){
			removeMound();
			if (target != null && target.sprite != null){
				target.sprite.alpha( 1f );
			}
			super.detach();
		}

		private void removeMound(){
			if (moundCell < 0 || Dungeon.level == null){
				return;
			}
			Heap heap = Dungeon.level.heaps.get( moundCell );
			if (heap != null && heap.type == Heap.Type.DIRT_MOUND){
				Dungeon.level.heaps.remove( moundCell );
				if (heap.sprite != null){
					heap.sprite.kill();
				}
				GameScene.updateMap( moundCell );
			}
			moundCell = -1;
		}

		private static final String BURROW_CELL = "burrowCell";
	private static final String MOUND_CELL  = "moundCell";
	private static final String DEPTH	    = "burrowDepth";
	private static final String LEFT	    = "burrowLeft";
	private static final String TALENT	    = "burrowTalent";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( BURROW_CELL, burrowCell );
		bundle.put( MOUND_CELL, moundCell );
		bundle.put( DEPTH, depth );
		bundle.put( LEFT, left );
		bundle.put( TALENT, talent == null ? MobTalent.CRAB_BURROW.name() : talent.name() );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		burrowCell = bundle.getInt( BURROW_CELL );
		moundCell = bundle.getInt( MOUND_CELL );
		depth = bundle.getInt( DEPTH );
		left = bundle.contains( LEFT ) ? bundle.getFloat( LEFT ) : Math.max( 1f, cooldown() );
		if (bundle.contains( TALENT )){
			MobTalent t = MobTalent.fromName( bundle.getString( TALENT ) );
			talent = (t == null) ? MobTalent.CRAB_BURROW : t;
		}
	}

	//非定时 attach：cooldown() 不再反映剩余时长，UI 倒计时改用手动 left
	@Override
	public float visualcooldown(){
		return left;
	}
}

	// ==================== ③ 史莱姆撞击（史莱姆） ====================

	public static void useSlimeBash( final Hero hero, final int lv ){
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null){
					return;	//取消：不消耗
				}
				Char enemy = Actor.findChar( cell );
				if (enemy == null || enemy.alignment != Char.Alignment.ENEMY){
					GLog.w( "史莱姆撞击：需要选择一个敌人" );
					return;
				}
				if (Dungeon.level.distance( hero.pos, cell ) > 4){
					GLog.w( "史莱姆撞击：目标超出 4 格范围" );
					return;
				}
				Ballistica path = new Ballistica( hero.pos, cell,
						Ballistica.STOP_SOLID | Ballistica.STOP_TARGET );
				//冲刺到敌人相邻格（不停在敌人身上）
				ChargeResult r = walkChargePath( hero, path, 4, true );
				moveHero( hero, r.stopCell );

				if (enemy.isAlive()){
					knockbackWallStun( hero, enemy, (lv >= 2) ? 2 : 1 );
				}

				//护盾：4+15% / 6+25% 当前生命值，持续 3/5 回合
				int shield = (lv >= 2)
						? Math.max( 1, Math.round( 6 + hero.HP * 0.25f ) )
						: Math.max( 1, Math.round( 4 + hero.HP * 0.15f ) );
				ColossusShieldBuff sh = Buff.affect( hero, ColossusShieldBuff.class );
				if (sh != null){
					sh.setShieldFor( shield, (lv >= 2) ? 5f : 3f );
				}
				MobFormTracker.setCooldown( hero, MobTalent.SLIME_BASH, 30 );
				GLog.p( "史莱姆撞击：获得 " + shield + " 点护盾（持续 " + ((lv >= 2) ? 5 : 3) + " 回合）" );
				hero.spendAndNext( Actor.TICK );
			}

			@Override
			public String prompt(){
				return "史莱姆撞击：选择 4 格内的一个敌人（击退并凝结护盾）";
			}
		} );
	}

	// ==================== ④⑤⑥ 砸击/跃击（粘咕/超巨型史莱姆） ====================

	/** 粘咕·砸击：原地 3×3 标识 → 下回合 5×5 砸下。 */
	public static void useGooSlam( Hero hero, int lv ){
		int center = hero.pos;
		markCells( areaCells( center, 1 ), 1f );
		SlamCharge charge = Buff.affect( hero, SlamCharge.class );
		charge.talent = MobTalent.GOO_SLAM;
		charge.center = center;
		charge.radius = 2;                  //下回合扩大为 5×5
		charge.leap = false;
		charge.lv = lv;
		charge.depth = Dungeon.depth;
		charge.stage = 1;
		//粘咕·愤怒：血量低于50%期间砸击冷却减半（硬门槛在实现内）
		MobFormTracker.setCooldown( hero, MobTalent.GOO_SLAM,
				MobTalentFuncs.angrySlamCooldown( hero, (lv >= 2) ? 20 : 25 ) );
		hero.spendAndNext( Actor.TICK );
		GLog.i( "砸击：蓄力中……（下回合砸下）" );
	}

	/** 史莱姆王·砸击：原地 3×3 标识 → 下回合砸下。 */
	public static void useKingSlam( Hero hero, int lv ){
		int center = hero.pos;
		markCells( areaCells( center, 1 ), 1f );
		SlamCharge charge = Buff.affect( hero, SlamCharge.class );
		charge.talent = MobTalent.KING_SLAM;
		charge.center = center;
		charge.radius = 1;                  //保持 3×3
		charge.leap = false;
		charge.lv = lv;
		charge.depth = Dungeon.depth;
		charge.stage = 1;
		//史莱姆王·愤怒（同粘咕）：血量低于50%期间砸击冷却减半（硬门槛在实现内）
		MobFormTracker.setCooldown( hero, MobTalent.KING_SLAM,
				MobTalentFuncs.angrySlamCooldown( hero, 12 ) );
		hero.spendAndNext( Actor.TICK );
		GLog.i( "砸击：蓄力中……（下回合砸下）" );
	}

	/** 史莱姆王·跃击：12 格内空格 3×3 → 5×5 → 跳至该地砸下；技能期间无法操作。 */
	public static void useKingLeap( final Hero hero, int lv ){
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null){
					return;	//取消：不消耗
				}
				if (!Dungeon.level.insideMap( cell ) || !Dungeon.level.heroFOV[cell]
						|| Dungeon.level.solid[cell] || Actor.findChar( cell ) != null){
					GLog.w( "跃击：需要选择视野内一个可站立的空格" );
					return;
				}
				if (Dungeon.level.distance( hero.pos, cell ) > 12){
					GLog.w( "跃击：目标超出 12 格范围" );
					return;
				}
				markCells( areaCells( cell, 1 ), 2f );
				SlamCharge charge = Buff.affect( hero, SlamCharge.class );
				charge.talent = MobTalent.KING_LEAP;
				charge.center = cell;
				charge.radius = 2;
				charge.leap = true;
				charge.lv = lv;
				charge.depth = Dungeon.depth;
				charge.stage = 1;
				//技能期间自身无法操作（覆盖 2 个蓄力回合）
				Buff.prolong( hero, Paralysis.class, 2f );
				MobFormTracker.setCooldown( hero, MobTalent.KING_LEAP, 40 );
				hero.spendAndNext( Actor.TICK );
				GLog.i( "跃击：标记落点，技能期间无法操作！" );
			}

			@Override
			public String prompt(){
				return "跃击：选择 12 格内的一个空格（下回合扩为 5×5，再下回合砸下）";
			}
		} );
	}

	/** 蓄力砸击状态（粘咕砸击 / 史莱姆王砸击 / 跃击共用；挂英雄，随存档持久化）。 */
	public static class SlamCharge extends FlavourBuff {

		public MobTalent talent = MobTalent.GOO_SLAM;
		public int center = -1;
		/** 砸击半径（1=3×3；2=5×5）。 */
		public int radius = 1;
		/** 是否为跃击（需先扩大标识再跳跃）。 */
		public boolean leap = false;
		public int lv = 1;
		public int depth = -1;
		public int stage = 1;

		{
			type = buffType.NEUTRAL;
		}

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			//死亡/换层/失去形态 → 作废
			if (hero == null || !hero.isAlive() || Dungeon.depth != depth || !MobForm.isTransformed( hero )){
				detach();
				return true;
			}

			if (leap){
				if (stage == 1){
					//下回合扩大为 5×5
					stage = 2;
					markCells( areaCells( center, 2 ), 1f );
					Sample.INSTANCE.play( Assets.Sounds.CHARGEUP );
					spend( TICK );
					return true;
				}
				//再下回合：跳跃至落点并砸下
				jumpToLanding( hero, center );
				resolveSlam( hero, talent, center, radius, lv );
				spend( TICK );
				detach();
				return true;
			}

			//原地砸：下回合砸下（粘咕先瞬间展示 5×5 扩大再结算，对应"扩大为5×5，回合结束时砸下"）
			if (radius > 1){
				markCells( areaCells( center, radius ), 0.5f );
			}
			resolveSlam( hero, talent, center, radius, lv );
			spend( TICK );
			detach();
			return true;
		}

		/** 跃击落点：优先标记格，被占则 5×5 内就近空格；全被堵则原地砸。 */
		private void jumpToLanding( Hero hero, int targetCell ){
			int landing = -1;
			if (Dungeon.level.passable[targetCell] && Actor.findChar( targetCell ) == null){
				landing = targetCell;
			} else {
				ArrayList<Integer> candidates = new ArrayList<>();
				for (int cell : areaCells( targetCell, 2 )){
					if (cell != targetCell && Dungeon.level.passable[cell] && Actor.findChar( cell ) == null){
						candidates.add( cell );
					}
				}
				int bestDist = Integer.MAX_VALUE;
				for (int cell : candidates){
					int d = Dungeon.level.distance( targetCell, cell );
					if (d < bestDist){
						bestDist = d;
						landing = cell;
					}
				}
			}
			//2026-11-29 统一位移拦截：被缠绕/束地时无法跳跃（跳过位移，后续效果照常）
			if (landing != -1 && landing != hero.pos && !com.shatteredpixel.shatteredpixeldungeon.actors.DisplacementFuncs.tryDisplace( hero )){
				int oldPos = hero.pos;
				hero.move( landing );
				hero.sprite.jump( oldPos, landing, null );
				com.shatteredpixel.shatteredpixeldungeon.actors.Displacement.notify( hero, oldPos, landing );
			}
		}

		// ———— 存档 ————

		private static final String TALENT = "talent";
		private static final String CENTER = "center";
		private static final String RADIUS = "radius";
		private static final String LEAP   = "leap";
		private static final String LV	   = "lv";
		private static final String DEPTH  = "depth";
		private static final String STAGE  = "stage";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( TALENT, talent.name() );
			bundle.put( CENTER, center );
			bundle.put( RADIUS, radius );
			bundle.put( LEAP, leap );
			bundle.put( LV, lv );
			bundle.put( DEPTH, depth );
			bundle.put( STAGE, stage );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			talent = MobTalent.fromName( bundle.getString( TALENT ) );
			if (talent == null){
				talent = MobTalent.GOO_SLAM;
			}
			center = bundle.getInt( CENTER );
			radius = bundle.getInt( RADIUS );
			leap = bundle.getBoolean( LEAP );
			lv = bundle.getInt( LV );
			depth = bundle.getInt( DEPTH );
			stage = bundle.getInt( STAGE );
		}
	}

	/** 砸击结算：范围内敌人受固定物理伤害（直接伤害，不经命中；飞行单位免疫）。 */
	private static void resolveSlam( Hero hero, MobTalent talent, int center, int radius, int lv ){
		boolean amp = (talent == MobTalent.KING_SLAM || talent == MobTalent.KING_LEAP);
		int min, max;
		switch (talent){
			case GOO_SLAM:	min = (lv >= 2) ? 20 : 15;	max = (lv >= 2) ? 35 : 25;	break;
			case KING_SLAM:	min = (lv >= 2) ? 13 : 10;	max = (lv >= 2) ? 28 : 22;	break;
			case KING_LEAP:	min = (lv >= 2) ? 15 : 10;	max = (lv >= 2) ? 32 : 22;	break;
			default:		return;
		}
		for (int cell : areaCells( center, radius )){
			Char ch = Actor.findChar( cell );
			if (groundable( ch )){
				int dmg = Random.NormalIntRange( min, max );
				ch.damageFromPhysicalAttack( ampDamage( ch, dmg, amp ), hero );
			}
		}
		fxSlam( center, radius );
	}

	// ==================== ⑦ 冲刺撞击（超巨型史莱姆） ====================

	public static void useKingDash( final Hero hero, final int lv ){
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null || hero.pos == cell){
					return;	//取消/原地：不消耗
				}
				//十字范围：同行或同列，且 ≤6 格
				int w = Dungeon.level.width();
				int dx = Math.abs( cell % w - hero.pos % w );
				int dy = Math.abs( cell / w - hero.pos / w );
				if ((dx != 0 && dy != 0) || Math.max( dx, dy ) > 6){
					GLog.w( "冲刺撞击：只能标记十字方向 6 格内的地点" );
					return;
				}

				//先算冲刺路径并做地面标记（下回合冲刺）
				Ballistica path = new Ballistica( hero.pos, cell,
						Ballistica.STOP_SOLID | Ballistica.STOP_TARGET );
				ArrayList<Integer> plan = planPath( hero, path, 8 );
				if (plan.size() <= 1){
					GLog.w( "冲刺撞击：没有可冲刺的路径" );
					return;
				}
				markCells( plan, 1f );

				KingDashCharge charge = Buff.affect( hero, KingDashCharge.class );
				charge.targetCell = cell;
				charge.lv = lv;
				charge.depth = Dungeon.depth;
				hero.spendAndNext( Actor.TICK );
				GLog.i( "冲刺撞击：标记完成（下回合冲刺）" );
			}

			@Override
			public String prompt(){
				return "冲刺撞击：选择十字方向 6 格内的地点（下回合冲刺，撞墙触发落石）";
			}
		} );
	}

	/** 冲刺撞击状态：下一回合沿标记路径冲刺（挂英雄，随存档持久化）。 */
	public static class KingDashCharge extends FlavourBuff {

		public int targetCell = -1;
		public int lv = 1;
		public int depth = -1;

		{
			type = buffType.NEUTRAL;
		}

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive() || Dungeon.depth != depth
					|| !MobForm.isTransformed( hero ) || targetCell < 0){
				detach();
				return true;
			}

			Ballistica path = new Ballistica( hero.pos, targetCell,
					Ballistica.STOP_SOLID | Ballistica.STOP_TARGET );
			ChargeResult r = walkChargePath( hero, path, 8, false );
			moveHero( hero, r.stopCell );

			//路径敌人受 12~24 / 15~30 物理（受法术增幅+珠光护手；无法攻击空中单位）
			int min = (lv >= 2) ? 15 : 12;
			int max = (lv >= 2) ? 30 : 24;
			for (int cell : r.pathCells){
				if (cell == r.stopCell){
					continue;
				}
				Char ch = Actor.findChar( cell );
				if (groundable( ch )){
					ch.damageFromPhysicalAttack( ampDamage( ch, Random.NormalIntRange( min, max ), true ), hero );
				}
			}

			//撞墙：标记撞点 4 格内 50% 空格 → 下回合落石 15~30
			if (r.wallHit){
				ArrayList<Integer> rockCells = new ArrayList<>();
				ArrayList<Integer> empties = new ArrayList<>();
				for (int cell : areaCells( r.stopCell, 4 )){
					if (!Dungeon.level.solid[cell] && Actor.findChar( cell ) == null){
						empties.add( cell );
					}
				}
				int rocks = (empties.size() + 1) / 2;	//50%（向上取整）
				for (int i = 0; i < rocks && !empties.isEmpty(); i++){
					int idx = Random.Int( empties.size() );
					rockCells.add( empties.remove( idx ) );
				}
				if (!rockCells.isEmpty()){
					markCells( rockCells, 1f );
					Buff.append( hero, KingRockFall.class, 1f ).setRockPositions( rockCells );
					GLog.w( "冲刺撞击：撞上了墙，落石即将砸下！" );
				}
			}

			spend( TICK );
			detach();
			return true;
		}

		private static final String TARGET = "targetCell";
		private static final String LV	   = "lv";
		private static final String DEPTH  = "depth";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( TARGET, targetCell );
			bundle.put( LV, lv );
			bundle.put( DEPTH, depth );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			targetCell = bundle.getInt( TARGET );
			lv = bundle.getInt( LV );
			depth = bundle.getInt( DEPTH );
		}
	}

	/** 冲刺落石：15~30 物理（受法术增幅+珠光护手）。 */
	public static class KingRockFall extends DelayedRockFall {

		@Override
		public void affectChar( Char ch ){
			if (ch.alignment == Char.Alignment.ENEMY){
				int dmg = Random.NormalIntRange( 15, 30 );
				ch.damageFromPhysicalAttack( ampDamage( ch, dmg, true ), Dungeon.hero );
			}
		}

		@Override
		public void affectCell( int cell ){
			//不改变地形
		}
	}

	// ==================== ⑧ 毒雾（超巨型史莱姆） ====================

	public static void useKingMist( Hero hero, int lv ){
		//在自身位置及周围播散毒雾（原版 ToxicGas 自然扩散/消散，约 10 回合）
		GameScene.add( BlobHolder.seed( hero.pos, 80 ) );
		for (int n : PathFinder.NEIGHBOURS8){
			int cell = hero.pos + n;
			if (cell >= 0 && cell < Dungeon.level.length() && Dungeon.level.passable[cell]){
				GameScene.add( BlobHolder.seed( cell, 25 ) );
			}
		}
		MobFormTracker.setCooldown( hero, MobTalent.KING_MIST, (lv >= 2) ? 80 : 100 );
		hero.spendAndNext( Actor.TICK );
		GLog.p( "毒雾：释放了致命毒雾（本形态免疫毒雾）" );
	}

	/** 毒雾播散包装（集中一处，便于后续替换/调整）。 */
	private static class BlobHolder {
		private static com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob seed( int cell, int volume ){
			return com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.seed(
					cell, volume, com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas.class );
		}
	}

	// ==================== ⑨ 喷射毒雾（腐臭老鼠） ====================

	/** 喷射毒雾：朝6格选中方向喷射逐渐向前的毒雾（持续10/12回合；+2 每段1回合后左右各扩展1格）。 */
	public static void useFetidSpray( final Hero hero, final int lv ){
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null || hero.pos == cell){
					return;	//取消/原地：不消耗
				}
				if (Dungeon.level.distance( hero.pos, cell ) > 6){
					GLog.w( "喷射毒雾：目标超出 6 格范围" );
					return;
				}
				int life = (lv >= 2) ? 12 : 10;
				int[] path = buildSprayPath( hero.pos, cell, life );
				if (path.length == 0){
					GLog.w( "喷射毒雾：该方向无法喷射" );
					return;
				}
				com.shatteredpixel.shatteredpixeldungeon.actors.blobs.FetidSprayGas spray =
						com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.seed(
								path[0], 15,
								com.shatteredpixel.shatteredpixeldungeon.actors.blobs.FetidSprayGas.class );
				if (spray == null){
					return;
				}
				spray.path = path;
				spray.step = 1;		//path[0] 已在 seed 时播种
				spray.life = life;
				spray.sideExpand = (lv >= 2);
				GameScene.add( spray );
				MobFormTracker.setCooldown( hero, MobTalent.FETID_MIST_SPRAY, (lv >= 2) ? 80 : 100 );
				GLog.p( "喷射毒雾：向前喷射毒雾（持续 " + life + " 回合）" );
				hero.spendAndNext( Actor.TICK );
			}

			@Override
			public String prompt(){
				return "喷射毒雾：选择 6 格内的一个方向（逐渐向前喷射毒雾）";
			}
		} );
	}

	/** 构造喷射路径：自英雄朝向目标格，沿方向逐格向前（最多 maxCells 格，遇障碍停止）。 */
	private static int[] buildSprayPath( int from, int target, int maxCells ){
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		Ballistica b = new Ballistica( from, target, Ballistica.STOP_SOLID | Ballistica.STOP_TARGET );
		ArrayList<Integer> cells = new ArrayList<>();
		for (int i = 1; i < b.path.size() && cells.size() < maxCells; i++){
			int c = b.path.get( i );
			if (c < 0 || c >= Dungeon.level.length()) break;
			if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) break;
			cells.add( c );
		}
		// 在选中格之后再沿方向继续延伸（逐渐向前）
		if (cells.size() >= 2 && cells.size() < maxCells){
			int last = cells.get( cells.size() - 1 );
			int prev = cells.get( cells.size() - 2 );
			int dx = Integer.compare( last % w - prev % w, 0 );
			int dy = Integer.compare( last / w - prev / w, 0 );
			int x = last % w, y = last / w;
			//方向为 0,0（弹道首尾同格/重复格）时继续循环会原地死循环：直接终止延伸
			while (cells.size() < maxCells && (dx != 0 || dy != 0)){
				x += dx; y += dy;
				if (x < 0 || x >= w || y < 0 || y >= h) break;
				int c = x + y * w;
				if (c < 0 || c >= Dungeon.level.length()) break;
				if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]) break;
				cells.add( c );
			}
		}
		int[] out = new int[cells.size()];
		for (int i = 0; i < out.length; i++){
			out[i] = cells.get( i );
		}
		return out;
	}

	// ==================== 冲刺/位移通用 ====================

	/** 冲刺路径结算结果。 */
	private static class ChargeResult {
		ArrayList<Integer> pathCells = new ArrayList<>();	//实际经过的格（含停点）
		int stopCell;										//停点（英雄落点）
		Char hitEnemy;										//撞到的敌人（null=无）
		boolean wallHit;									//是否撞墙停
	}

	/**
	 * 沿 Ballistica 路径规划冲刺：最多 maxCells 格。
	 * @param stopOnEnemy true=撞到敌人停下（冲锋盾击/史莱姆撞击，敌人记入 hitEnemy）；
	 *                    false=穿过敌人继续冲（史莱姆王冲刺，敌人格记入 pathCells 用于结算伤害），只在撞墙/到距离时停
	 */
	private static ChargeResult walkChargePath( Hero hero, Ballistica path, int maxCells, boolean stopOnEnemy ){
		ChargeResult r = new ChargeResult();
		r.stopCell = hero.pos;
		int steps = Math.min( path.dist, maxCells );
		for (int i = 1; i <= steps; i++){
			int cell = path.path.get( i );
			Char ch = Actor.findChar( cell );
			if (ch != null && ch != hero){
				if (ch.alignment == Char.Alignment.ENEMY && !Dungeon.level.solid[cell]){
					if (stopOnEnemy){
						r.hitEnemy = ch;	//停在敌人前一格
						break;
					}
					r.pathCells.add( cell );	//穿过：记入伤害格
					continue;
				}
				break;	//友方/中立阻挡：停在其前一格
			}
			if (Dungeon.level.solid[cell] || !Dungeon.level.passable[cell]){
				r.wallHit = true;
				break;
			}
			r.pathCells.add( cell );
			r.stopCell = cell;
		}
		return r;
	}

	/** 英雄位移（Char.move 统一处理占用/占用格系；精灵用跳跃动画表现冲刺）。 */
	private static void moveHero( Hero hero, int dest ){
		if (dest == hero.pos || dest < 0){
			return;
		}
		//2026-11-29 统一位移拦截：被缠绕/束地时无法冲刺位移
		if (com.shatteredpixel.shatteredpixeldungeon.actors.DisplacementFuncs.tryDisplace( hero )){
			return;
		}
		int oldPos = hero.pos;
		hero.move( dest );
		hero.sprite.jump( oldPos, dest, null );
		//统一位移事件（2026-10-28：冲锋盾击/腾空踢等怪物形态技能此前未触发大地苏醒）
		com.shatteredpixel.shatteredpixeldungeon.actors.Displacement.notify( hero, oldPos, dest );
		Dungeon.observe();
	}

	/** 仅为规划预览用：取路径上最多 maxCells 的格序列（与 walkChargePath 口径一致）。 */
	private static ArrayList<Integer> planPath( Hero hero, Ballistica path, int maxCells ){
		ArrayList<Integer> cells = new ArrayList<>();
		cells.add( hero.pos );
		int steps = Math.min( path.dist, maxCells );
		for (int i = 1; i <= steps; i++){
			int cell = path.path.get( i );
			if (Actor.findChar( cell ) != null || Dungeon.level.solid[cell] || !Dungeon.level.passable[cell]){
				break;
			}
			cells.add( cell );
		}
		return cells;
	}

	// ==================== 查询（WndMobSkills 置灰用） ====================

	/** 该技能是否处于蓄力/引导中（同技能不可重复施放）。 */
	public static boolean isCharging( Hero hero, MobTalent talent ){
		if (hero == null){
			return false;
		}
		SlamCharge slam = hero.buff( SlamCharge.class );
		if (slam != null && slam.talent == talent){
			return true;
		}
		if (talent == MobTalent.KING_DASH && hero.buff( KingDashCharge.class ) != null){
			return true;
		}
		return false;
	}

	// ==================== ⑩ 急速闪避（蝇群，T15 补全批次） ====================

	/**
	 * 蝇群·急速闪避：进入虚影状态 3 回合——期间闪避 ×1.8/×2.5、无法使用近战攻击；
	 * 冷却 25 回合（玩家 2026-10-13 裁定）。虚影 Buff 与各乘区实现在 MobTalentFuncs 的 T15-A 区块。
	 */
	public static void useSwarmDodge( Hero hero, int lv ){
		if (hero == null || MobTalentFuncs.levelOf( hero, MobTalent.SWARM_DODGE ) <= 0){
			return;
		}
		//虚影状态 3 回合（到期自动解除）
		Buff.affect( hero, MobTalentFuncs.ShadowDodge.class, 3f );
		MobFormTracker.setCooldown( hero, MobTalent.SWARM_DODGE, 25 );
		GLog.p( "急速闪避：进入虚影状态（3 回合内闪避率提升，期间无法近战）" );
		hero.spendAndNext( Actor.TICK );
	}

	// ==================== ⑪ 锁链（监狱守卫） ====================

	/**
	 * 锁链：选中 4/6 范围内 1 个可见目标，将其拉到自身面前（可越墙）并施加残废 5/10 回合；冷却 40/35。
	 * 二阶·蜘蛛侠：可对墙体使用 → 将自身拉至墙旁（+2 本次冷却减半）。
	 * 二阶·铁索连环：命中敌人时额外连锁 1 范围内 1 个 / 2 范围内 2 个其他敌人（同拉同残废）。
	 */
	public static void useChain( final Hero hero, final int lv ){
		final int maxDist = (lv >= 2) ? 6 : 4;
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null || cell == hero.pos){
					return;	//取消/原地：不消耗
				}
				if (Dungeon.level.distance( hero.pos, cell ) > maxDist){
					GLog.w( "锁链：目标超出 " + maxDist + " 格范围" );
					return;
				}
				if (!Dungeon.level.heroFOV[cell]){
					GLog.w( "锁链：需要选择一个可见目标" );
					return;
				}
				Char target = Actor.findChar( cell );
				if (target != null && target.alignment == Char.Alignment.ENEMY){
					//不可移动单位（BOSS/结构）：无法拉拽
					if (Char.hasProp( target, Char.Property.IMMOVABLE )){
						GLog.w( "锁链：无法拉拽 " + target.name() );
						return;
					}
					//—— 拉敌人：拉到英雄面前的空闲格（离目标最近的邻格） ——
					int hitPos = target.pos;
					java.util.HashSet<Integer> taken = new java.util.HashSet<>();
					int dest = pullDest( hero, hitPos, taken );
					if (dest == -1){
						GLog.w( "锁链：你身边没有可拉拽的空位" );
						return;
					}
					taken.add( dest );
					int cripple = (lv >= 2) ? 10 : 5;
					chainFx( hero.pos, hitPos );
					pullTo( target, dest, cripple );
					//—— 铁索连环：额外连锁 ——
					chainExtra( hero, hitPos, (lv >= 2) ? 10 : 5, taken );
					MobFormTracker.setCooldown( hero, MobTalent.PRISON_CHAIN, (lv >= 2) ? 35 : 40 );
					GLog.p( "锁链：将 " + target.name() + " 拉至面前并施加残废" );
					hero.spendAndNext( Actor.TICK );
				} else if (Dungeon.level.solid[cell]){
					//—— 蜘蛛侠：对墙体使用 → 自身拉至墙旁 ——
					if (MobTalentFuncs.levelOf( hero, MobTalent.PRISON_SPIDER ) <= 0){
						GLog.w( "锁链：需要选择一个敌人（解锁『蜘蛛侠』后可对墙体使用）" );
						return;
					}
					int dest = wallAdjacentOpen( hero, cell );
					if (dest == -1){
						GLog.w( "锁链：墙体旁没有可站立的空位" );
						return;
					}
					chainFx( hero.pos, dest );
					moveHero( hero, dest );
					int cd = (lv >= 2) ? 35 : 40;
					if (MobTalentFuncs.levelOf( hero, MobTalent.PRISON_SPIDER ) >= 2){
						cd = Math.max( 1, Math.round( cd / 2f ) );	//剩余冷却减半
					}
					MobFormTracker.setCooldown( hero, MobTalent.PRISON_CHAIN, cd );
					GLog.p( "锁链：将自己拉至墙边" );
					hero.spendAndNext( Actor.TICK );
				} else {
					GLog.w( "锁链：需要选择一个敌人，或（已解锁蜘蛛侠时）一面墙体" );
				}
			}

			@Override
			public String prompt(){
				return "锁链：选择 " + maxDist + " 格内的一个可见敌人（可越墙拉拽）或墙体";
			}
		} );
	}

	/** 英雄 8 邻格内"可通行/非实心/无单位/非危险格"里离目标最近的格（拉到自身面前用；exclude=已预定落点）。 */
	private static int pullDest( Hero hero, int targetCell, java.util.HashSet<Integer> exclude ){
		int best = -1;
		int bestDist = Integer.MAX_VALUE;
		int w = Dungeon.level.width();
		for (int n : PathFinder.NEIGHBOURS8){
			int p = hero.pos + n;
			if (p < 0 || p >= Dungeon.level.length()){
				continue;
			}
			//防行环绕：x 差必须 ≤1
			if (Math.abs( (p % w) - (hero.pos % w) ) > 1){
				continue;
			}
			if (exclude != null && exclude.contains( p )){
				continue;	//已被前一个目标预定（Pushing 尚未落位，findChar 查不到）
			}
			if (Dungeon.level.solid[p] || !Dungeon.level.passable[p]
					|| Dungeon.level.avoid[p] || Actor.findChar( p ) != null){
				continue;
			}
			int d = Dungeon.level.distance( p, targetCell );
			if (d < bestDist){
				bestDist = d;
				best = p;
			}
		}
		return best;
	}

	/** 从墙格出发，取英雄 8 邻格中可达的墙旁空格（蜘蛛侠拉自身）。 */
	private static int wallAdjacentOpen( Hero hero, int wallCell ){
		//需求：目标墙格必须与英雄相邻（拉自身到"选中的墙体旁"）
		if (Dungeon.level.distance( hero.pos, wallCell ) > 1){
			//非相邻墙体：把英雄拉到墙旁的、离英雄最近的空格
			int best = -1;
			int bestDist = Integer.MAX_VALUE;
			int w = Dungeon.level.width();
			for (int n : PathFinder.NEIGHBOURS8){
				int p = wallCell + n;
				if (p < 0 || p >= Dungeon.level.length()){
					continue;
				}
				if (Math.abs( (p % w) - (wallCell % w) ) > 1){
					continue;
				}
				if (Dungeon.level.solid[p] || !Dungeon.level.passable[p]
						|| Dungeon.level.avoid[p] || Actor.findChar( p ) != null){
					continue;
				}
				int d = Dungeon.level.distance( hero.pos, p );
				if (d < bestDist){
					bestDist = d;
					best = p;
				}
			}
			return best;
		}
		//相邻墙体：英雄已在其旁，视为原地（返回英雄当前格=无位移）
		return hero.pos;
	}

	/** 对敌人结算铁索连环：主目标 hitPos 的 1/2 范围内额外 1/2 个最近敌人同拉同残废（taken=已预定落点）。 */
	private static void chainExtra( Hero hero, int hitPos, int crippleTurns, java.util.HashSet<Integer> taken ){
		int lv = MobTalentFuncs.levelOf( hero, MobTalent.PRISON_CHAIN_MULTI );
		if (lv <= 0){
			return;
		}
		int radius = (lv >= 2) ? 2 : 1;
		int count = (lv >= 2) ? 2 : 1;
		//收集范围内其他存活敌人（排除不可移动单位与主目标），按与 hitPos 的距离升序
		ArrayList<Char> candidates = new ArrayList<>();
		for (Char ch : Actor.chars()){
			if (ch == null || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY || ch.pos == hitPos){
				continue;
			}
			if (Char.hasProp( ch, Char.Property.IMMOVABLE )){
				continue;
			}
			if (Dungeon.level.distance( hitPos, ch.pos ) <= radius){
				candidates.add( ch );
			}
		}
		candidates.sort( (a, b) -> Integer.compare(
				Dungeon.level.distance( hitPos, a.pos ), Dungeon.level.distance( hitPos, b.pos ) ) );
		int pulled = 0;
		for (Char ch : candidates){
			if (pulled >= count){
				break;
			}
			int dest = pullDest( hero, ch.pos, taken );
			if (dest == -1){
				break;	//身旁无空位：剩余连锁跳过
			}
			taken.add( dest );
			int from = ch.pos;
			chainFx( hero.pos, from );
			pullTo( ch, dest, crippleTurns );
			pulled++;
		}
	}

	/** 锁链视觉（两侧任一可见时播放特效+音效）。 */
	private static void chainFx( int from, int to ){
		if (Dungeon.level == null || !Dungeon.level.heroFOV[from] && !Dungeon.level.heroFOV[to]){
			return;
		}
		Sample.INSTANCE.play( Assets.Sounds.CHAINS );
		if (Dungeon.hero != null && Dungeon.hero.sprite != null && Dungeon.hero.sprite.parent != null){
			Dungeon.hero.sprite.parent.add( new Chains( from, to, Effects.Type.CHAIN, null ) );
		}
	}

	/** 拉拽单位到 dest 并施加残废（同步位移，参照 Guard.pullEnemy；异步动画由 Pushing 承载）。 */
	private static void pullTo( final Char target, final int dest, final int crippleTurns ){
		if (target == null || dest < 0 || dest == target.pos){
			return;
		}
		Actor.add( new Pushing( target, target.pos, dest, new Callback(){
			@Override
			public void call(){
				if (!target.isAlive()){
					return;
				}
				int fromPos = target.pos;
				target.pos = dest;
				if (target.sprite != null){
					target.sprite.place( dest );
					target.sprite.visible = Dungeon.level.heroFOV[dest];
				}
				Dungeon.level.occupyCell( target );
				com.shatteredpixel.shatteredpixeldungeon.actors.Displacement.notify( target, fromPos, dest );
				Buff.prolong( target, Cripple.class, crippleTurns );
				Dungeon.observe();
				GameScene.updateFog();
			}
		} ) );
	}

	// ==================== ⑫ 锁链鞭打（监狱守卫） ====================

	/**
	 * 锁链鞭打：激活后下 3 次近战攻击必定命中并发射锁链（额外 1~6 / 3~12 魔法伤害，受法术增幅和珠光护手影响）；冷却 50。
	 */
	public static void useChainWhip( Hero hero, int lv ){
		MobTalentFuncs.ChainWhip b = Buff.affect( hero, MobTalentFuncs.ChainWhip.class );
		if (b != null){
			b.charges = 3;
		}
		MobFormTracker.setCooldown( hero, MobTalent.PRISON_CHAIN_WHIP, 50 );
		GLog.p( "锁链鞭打：接下来 3 次近战攻击必定命中并发射锁链" );
		hero.spendAndNext( Actor.TICK );
	}

	// ==================== ⑬ 缩壳（寄居蟹） ====================

	/**
	 * 缩壳（开关型主动）：未处于缩壳 → 进入缩壳状态（无法攻击、最小防御+3/+5、移速-50%）；
	 * 已处于缩壳 → 再次激活取消该状态并进入 2 回合冷却。
	 */
	public static void useHermitShell( Hero hero, int lv ){
		if (hero == null || MobTalentFuncs.levelOf( hero, MobTalent.HERMIT_SHELL ) <= 0){
			return;
		}
		//冷却中不可施放（取消缩壳会设置 2 回合冷却）
		int cd = MobFormTracker.cooldownOf( hero, MobTalent.HERMIT_SHELL );
		if (cd > 0){
			GLog.w( "缩壳：冷却中（剩余 " + cd + " 回合）" );
			return;
		}
		if (hero.buff( MobTalentFuncs.HermitShell.class ) != null){
			Buff.detach( hero, MobTalentFuncs.HermitShell.class );
			MobFormTracker.setCooldown( hero, MobTalent.HERMIT_SHELL, 2 );
			GLog.i( "缩壳：解除缩壳状态" );
		} else {
			Buff.affect( hero, MobTalentFuncs.HermitShell.class );
			GLog.p( "缩壳：进入缩壳状态（无法进行任何攻击；最小防御提升，移速-50%）" );
		}
		hero.spendAndNext( Actor.TICK );
	}

	// ================================================================================================
	// ==================== 硬甲尖刺僵尸 / DM-300（中阶池 · 2026-10-14） ====================
	// ================================================================================================

	private static final Callback NOOP = new Callback(){
		@Override
		public void call(){}
	};

	/** 单元格中心（有角色取角色精灵中心，否则取地块中心）。 */
	private static com.watabou.utils.PointF cellCenter( int cell ){
		Char ch = Actor.findChar( cell );
		if (ch != null && ch.sprite != null){
			return ch.sprite.center();
		}
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()){
			return null;
		}
		return com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap.raisedTileCenterToWorld( cell );
	}

	/** 闪电弧线表现（两格之间；任一可见即播放）。 */
	private static void lightningArc( int fromCell, int toCell ){
		if (Dungeon.hero == null || Dungeon.hero.sprite == null || Dungeon.hero.sprite.parent == null){
			return;
		}
		if (Dungeon.level == null
				|| !Dungeon.level.heroFOV[fromCell] && !Dungeon.level.heroFOV[toCell]){
			return;
		}
		com.watabou.utils.PointF a = cellCenter( fromCell );
		com.watabou.utils.PointF b = cellCenter( toCell );
		if (a == null || b == null){
			return;
		}
		Sample.INSTANCE.play( Assets.Sounds.LIGHTNING );
		java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.effects.Lightning.Arc> arcs =
				new java.util.ArrayList<>();
		arcs.add( new com.shatteredpixel.shatteredpixeldungeon.effects.Lightning.Arc( a, b ) );
		Dungeon.hero.sprite.parent.addToFront(
				new com.shatteredpixel.shatteredpixeldungeon.effects.Lightning( arcs, null ) );
	}

	// ==================== ⑭ 炸裂尖刺（硬甲尖刺僵尸） ====================

	/**
	 * 炸裂尖刺：施放后被动反伤失效 80 回合（=冷却期），朝自身 8 方向各发射 1 根尖刺飞行 4 格，
	 * 遇墙反弹 1（+2 2）次后继续飞完剩余格数；命中路径首个敌人造成 (2+最小防御)~(4+最大防御) 物理伤害（+2：(4+最小)~(10+最大)）。
	 */
	public static void useExplosiveSpike( Hero hero, int lv ){
		MobFormTracker.setCooldown( hero, MobTalent.EXPLOSIVE_SPIKE, 80 );
		GLog.p( "炸裂尖刺：被动反伤暂时失效（80 回合），尖刺朝八方飞出！" );
		int bounces = (lv >= 2) ? 2 : 1;
		int baseMin = (lv >= 2) ? 4 : 2;
		int baseMax = (lv >= 2) ? 10 : 4;
		int min = baseMin + hero.drRoll();
		int max = baseMax + hero.drMaxValue();
		for (int dir : PathFinder.NEIGHBOURS8){
			fireSpike( hero, dir, 4, bounces, min, max );
		}
		hero.spendAndNext( Actor.TICK );
	}

	/** 单根尖刺：从英雄位置沿 dir 飞行 len 格；遇墙反弹 bounces 次；命中首个敌人结算伤害并停止。 */
	private static void fireSpike( Hero hero, int dir, int len, int bounces, int min, int max ){
		if (Dungeon.level == null || hero == null){
			return;
		}
		int w = Dungeon.level.width();
		int cell = hero.pos;
		int d = dir;
		int remaining = len;
		int bounceLeft = bounces;
		while (remaining > 0){
			int next = cell + d;
			if (next < 0 || next >= Dungeon.level.length()){
				break;
			}
			if (Math.abs( (next % w) - (cell % w) ) > 1){
				break;	//防行环绕
			}
			if (Dungeon.level.solid[next] || !Dungeon.level.passable[next]){
				if (bounceLeft <= 0){
					break;
				}
				bounceLeft--;
				int bd = bounceDir( d, cell, next );
				if (bd == 0){
					break;
				}
				d = bd;
				continue;
			}
			remaining--;
			Char ch = Actor.findChar( next );
			if (ch != null && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY){
				//尖刺命中表现：中性白闪爆点（非闪电——避免与魔法伤害混淆）
				CellEmitter.get( next ).burst( Speck.factory( Speck.LIGHT ), 6 );
				int dmg = Random.NormalIntRange( min, max );
				ch.damageFromPhysicalAttack( dmg, hero );
				if (ch.sprite != null){
					ch.sprite.showStatus(
							com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.NEUTRAL, Integer.toString( dmg ) );
				}
				//刺破②：战斗开始前4回合内命中敌人 → 临时生命
				MobTalentFuncs.spikeCombatHitHT( hero );
				return;	//该方向命中即停止
			}
			cell = next;
		}
	}

	/** 遇墙反弹方向：优先翻转"被挡的那一轴"（两个候选里取可通行者）；无可用方向返回 0。 */
	private static int bounceDir( int d, int cur, int blocked ){
		if (Dungeon.level == null){
			return 0;
		}
		int w = Dungeon.level.width();
		int dx = (blocked % w) - (cur % w);
		int dy = (blocked / w) - (cur / w);
		int[] cands = new int[2];
		int n = 0;
		if (dx != 0){
			cands[n++] = cur + (-dx) + dy * w;
		}
		if (dy != 0){
			cands[n++] = cur + dx + (-dy) * w;
		}
		for (int i = 0; i < n; i++){
			int c = cands[i];
			if (c >= 0 && c < Dungeon.level.length()
					&& Math.abs( (c % w) - (cur % w) ) <= 1
					&& !Dungeon.level.solid[c] && Dungeon.level.passable[c]){
				return c - cur;
			}
		}
		return 0;
	}

	// ==================== ⑮ 恐怖尖刺（硬甲尖刺僵尸） ====================

	/** 恐怖尖刺：限时状态（5/+2 8 回合）：反伤翻倍且为真实伤害；冷却 100/90。 */
	public static void useTerrorSpike( Hero hero, int lv ){
		Buff.affect( hero, MobTalentFuncs.TerrorSpike.class, (lv >= 2) ? 8f : 5f );
		MobFormTracker.setCooldown( hero, MobTalent.TERROR_SPIKE, (lv >= 2) ? 90 : 100 );
		GLog.p( "恐怖尖刺：反伤翻倍且转为真实伤害（" + ((lv >= 2) ? 8 : 5) + " 回合）" );
		hero.spendAndNext( Actor.TICK );
	}

	// ==================== ⑯ 闪电（DM-300） ====================

	/** 闪电：选择 2 格外（距离 ≥3）一个敌人，发射闪电链（5~12/+2 7~18 魔法，受法术增幅）；冷却 15/12。 */
	public static void useLightning( final Hero hero, final int lv ){
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null){
					return;	//取消：不消耗
				}
				Char target = Actor.findChar( cell );
				if (target == null || target.alignment != Char.Alignment.ENEMY){
					GLog.w( "闪电：需要选择一个敌人" );
					return;
				}
				//玩家口径 2026-11-02：闪电是「2 格以外」的技能，2 格以内（含贴脸）选不中。
				//口径与本工程既有写法一致 —— 见 Raider：「2 格外 = ≥3 格」。
				if (Dungeon.level.distance( hero.pos, cell ) <= 2){
					GLog.w( "闪电：目标在 2 格以内，无法选取" );
					return;
				}
				castLightning( hero, lv, target );
			}

			@Override
			public String prompt(){
				return "闪电：选择 2 格以外的一个敌人";
			}
		} );
	}

	/** 闪电结算：主目标 + 蓄能附加/红色闪电 + 连锁闪电 + 连锁反应 + 冷却。 */
	private static void castLightning( Hero hero, int lv, Char target ){
		if (hero == null || target == null || !target.isAlive()){
			return;
		}
		int layers = MobTalentFuncs.storedLightningLayers( hero );
		boolean red = layers >= 4;
		int dmg = Random.NormalIntRange( (lv >= 2) ? 7 : 5, (lv >= 2) ? 18 : 12 );
		dmg += MobTalentFuncs.storedLightningBonus( hero );
		if (red){
			dmg = Math.round( dmg * ((lv >= 2) ? 1.30f : 1.25f) );
		}
		//法术增幅（注释：除常规增幅额外受法术增幅影响）+ 珠光护手
		dmg = Math.round( dmg * AffixStats.magicMultiplier() );
		dmg = LegendTalentFuncs.applyColossusSkillCrit( target, dmg );

		int mainDmg = dmg;
		boolean killed = false;

		lightningArc( hero.pos, target.pos );
		int before = target.HP;
		target.damage( mainDmg, MobTalentFuncs.LIGHTNING_MAGIC );
		if (before > 0 && !target.isAlive()){
			killed = true;
		}
		//红色闪电：额外真实伤害
		if (red && target.isAlive()){
			int trueDmg = Math.round( mainDmg * ((lv >= 2) ? 0.30f : 0.25f) );
			target.damage( trueDmg, MobTalentFuncs.LIGHTNING_MAGIC );
			GLog.p( "蓄能闪电：红色闪电！额外造成 " + trueDmg + " 点真实伤害" );
		}
		//连锁闪电：1/+2 2 范围内最近的 2/+2 3 个其他敌人，50%/75% 伤害
		int chainLv = MobTalentFuncs.levelOf( hero, MobTalent.CHAIN_LIGHTNING );
		if (chainLv > 0){
			int radius = (chainLv >= 2) ? 2 : 1;
			int count = (chainLv >= 2) ? 3 : 2;
			float pct = (chainLv >= 2) ? 0.75f : 0.5f;
			java.util.ArrayList<Char> cands = new java.util.ArrayList<>();
			for (Char ch : Actor.chars()){
				if (ch != null && ch.isAlive() && ch != target
						&& ch.alignment == Char.Alignment.ENEMY
						&& Dungeon.level.distance( target.pos, ch.pos ) <= radius){
					cands.add( ch );
				}
			}
			cands.sort( (a, b) -> Integer.compare(
					Dungeon.level.distance( target.pos, a.pos ), Dungeon.level.distance( target.pos, b.pos ) ) );
			int done = 0;
			for (Char ch : cands){
				if (done >= count){
					break;
				}
				lightningArc( target.pos, ch.pos );
				int beforeC = ch.HP;
				ch.damage( Math.round( mainDmg * pct ), MobTalentFuncs.LIGHTNING_MAGIC );
				if (beforeC > 0 && !ch.isAlive()){
					killed = true;
				}
				done++;
			}
		}
		//连锁反应：概率释放背包随机一根法杖的效果（不消耗充能）
		int crLv = MobTalentFuncs.levelOf( hero, MobTalent.CHAIN_REACTION );
		if (crLv > 0 && Random.Float() < ((crLv >= 2) ? 0.30f : 0.15f)){
			releaseRandomWand( hero, target.pos );
		}
		//冷却 / 蓄能清零 / 急速充能击杀减冷却
		MobFormTracker.setCooldown( hero, MobTalent.LIGHTNING, MobTalentFuncs.dmLightningCooldown( hero, lv ) );
		MobTalentFuncs.clearStoredLightning( hero );
		if (killed){
			MobTalentFuncs.onDmLightningKill( hero );
		}
		hero.spendAndNext( Actor.TICK );
	}

	/** 连锁反应：随机取背包内一根法杖，以 targetPos 为落点释放其效果一次（不消耗充能；无可用法杖则跳过）。 */
	private static void releaseRandomWand( Hero hero, int targetPos ){
		if (hero == null || hero.sprite == null || Dungeon.level == null){
			return;
		}
		java.util.ArrayList<com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand> wands =
				hero.belongings.getAllItems( com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand.class );
		if (wands == null || wands.isEmpty()){
			return;
		}
		com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand w = Random.element( wands );
		w.setCurrent( hero );
		Ballistica shot = new Ballistica( hero.pos, targetPos, w.collisionProperties( targetPos ) );
		if (shot.collisionPos == hero.pos){
			return;	//落点在自己脚下 → 会自伤，跳过
		}
		hero.sprite.zap( shot.collisionPos );
		w.fx( shot, NOOP );
		//onZap 即法杖的"生效"入口：不消耗充能、无状态副作用（同 ㊽ 双重施法的既有口径）
		w.onZap( shot );
		GLog.i( "连锁反应：释放了「" + w.name() + "」的效果" );
	}

	// ==================== ⑰ 充能闪电（DM-300） ====================

	/** 充能闪电：使用后自身获得 3 层充能（下 3 次近战普攻附带 3/+2 4 点魔法伤害）；冷却 75。 */
	public static void useChargedLightning( Hero hero, int lv ){
		MobTalentFuncs.ChargedLightning b = Buff.affect( hero, MobTalentFuncs.ChargedLightning.class );
		if (b != null){
			b.charges = 3;
		}
		MobFormTracker.setCooldown( hero, MobTalent.CHARGED_LIGHTNING, 75 );
		GLog.p( "充能闪电：接下来 3 次近战普攻附带额外魔法伤害" );
		hero.spendAndNext( Actor.TICK );
	}

	// ==================== ⑱ 超频（DM-300） ====================

	/** 超频：获得速度效果 5/+2 7 回合，结束后移速 -50% 3/+2 4 回合；冷却 60。 */
	public static void useOverclock( Hero hero, int lv ){
		int speedTurns = (lv >= 2) ? 7 : 5;
		int slowTurns = (lv >= 2) ? 4 : 3;
		Buff.affect( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Speed.class, speedTurns );
		MobTalentFuncs.OverclockSlow slow = Buff.affect( hero, MobTalentFuncs.OverclockSlow.class );
		if (slow != null){
			slow.wait = speedTurns;
			slow.left = slowTurns;
		}
		MobFormTracker.setCooldown( hero, MobTalent.OVERCLOCK, 60 );
		GLog.p( "超频：获得速度效果 " + speedTurns + " 回合（之后移速 -50% 持续 " + slowTurns + " 回合）" );
		hero.spendAndNext( Actor.TICK );
	}

	// ================================================================================================
	// ==================== 黄金老鼠守卫 / 小能量史莱姆 / 鼠王（成就解锁怪物形态 · 2026-10-14） ====================
	// ================================================================================================

	// ———— 黄金老鼠守卫·黄金卫队（主动，持续50回合，结束后冷却） ————

	/** 黄金卫队（黄金老鼠守卫·二阶）：在自身左右空格召唤 2 个黄金老鼠守卫，持续 50 回合；结束后冷却 120。 */
	public static void useGuardGoldenTeam( Hero hero, int lv ){
		if (MobTalentFuncs.summonTimerOf( hero, MobTalent.GUARD_GOLDEN_TEAM ) > 0){
			GLog.w( "黄金卫队：召唤仍在持续中" );
			return;
		}
		if (MobFormTracker.cooldownOf( hero, MobTalent.GUARD_GOLDEN_TEAM ) > 0){
			GLog.w( "黄金卫队：冷却中" );
			return;
		}
		if (!MobTalentFuncs.summonGoldenGuards( hero, false )){
			GLog.w( "黄金卫队：左右两侧有空位被阻挡，无法使用" );
			return;
		}
		MobTalentFuncs.beginSummonTimer( hero, MobTalent.GUARD_GOLDEN_TEAM, 50, 120 );
		GLog.p( "黄金卫队：召唤了 2 个黄金老鼠守卫（持续 50 回合）" );
		hero.spendAndNext( Actor.TICK );
	}

	/** 黄金卫队（鼠王）：左右空格召唤 2 个黄金老鼠守卫，持续 50 回合；结束后冷却 180（两档相同）。lv2 额外：命中/闪避 +当前楼层数。 */
	public static void useKingGoldenTeam( Hero hero, int lv ){
		if (MobTalentFuncs.summonTimerOf( hero, MobTalent.KING_GOLDEN_TEAM ) > 0){
			GLog.w( "黄金卫队：召唤仍在持续中" );
			return;
		}
		if (MobFormTracker.cooldownOf( hero, MobTalent.KING_GOLDEN_TEAM ) > 0){
			GLog.w( "黄金卫队：冷却中" );
			return;
		}
		boolean kingDepth = (lv >= 2);
		if (!MobTalentFuncs.summonGoldenGuards( hero, kingDepth )){
			GLog.w( "黄金卫队：左右两侧有空位被阻挡，无法使用" );
			return;
		}
		MobTalentFuncs.beginSummonTimer( hero, MobTalent.KING_GOLDEN_TEAM, 50, 180 );
		GLog.p( "黄金卫队：召唤了 2 个黄金老鼠守卫（持续 50 回合" + (kingDepth ? "，命中/闪避 +" + Dungeon.depth : "") + "）" );
		hero.spendAndNext( Actor.TICK );
	}

	/** 黄金卫队联动：所有存活的黄金守卫朝目标发起冲锋（位移至其身旁并结算冲锋伤害）。 */
	private static void goldenGuardsCharge( int targetPos, int chargeLv ){
		if (Dungeon.level == null || targetPos < 0 || targetPos >= Dungeon.level.length()){
			return;
		}
		for (Char ch : Actor.chars()){
			if (!(ch instanceof MobAllyGoldenRatGuard) || !ch.isAlive()){
				continue;
			}
			Char target = Actor.findChar( targetPos );
			if (target == null || !target.isAlive()){
				break;	//目标已死：剩余守卫不再冲锋
			}
			int dest = freeCellNear( targetPos );
			if (dest != -1){
				moveSummon( ch, dest );
			}
			int dmg = (chargeLv >= 2) ? Random.NormalIntRange( 5, 9 ) : Random.NormalIntRange( 2, 7 );
			target.damageFromPhysicalAttack( dmg, ch );
			if (target.isAlive()){
				knockbackWallStun( ch, target, 1 );
			}
		}
	}

	/** 目标 8 邻格中的可行走空格（冲锋落点；无返回 -1）。 */
	private static int freeCellNear( int targetPos ){
		int w = Dungeon.level.width();
		int tx = targetPos % w;
		for (int n : PathFinder.NEIGHBOURS8){
			int p = targetPos + n;
			if (p < 0 || p >= Dungeon.level.length()){
				continue;
			}
			if (Math.abs( (p % w) - tx ) > 1){
				continue;	//防行环绕
			}
			if (Dungeon.level.solid[p] || !Dungeon.level.passable[p] || Dungeon.level.avoid[p]){
				continue;
			}
			if (Actor.findChar( p ) != null){
				continue;
			}
			return p;
		}
		return -1;
	}

	/** 召唤物瞬时位移（直接落位并刷新精灵；供黄金守卫冲锋联动用）。 */
	private static void moveSummon( Char ch, int dest ){
		if (ch == null || dest < 0 || dest == ch.pos){
			return;
		}
		ch.pos = dest;
		if (ch.sprite != null){
			ch.sprite.place( dest );
			ch.sprite.visible = Dungeon.level.heroFOV[dest];
		}
		Dungeon.level.occupyCell( ch );
		Dungeon.observe();
	}

	// ———— 鼠王·腐臭老鼠（主动） ————

	/** 腐臭老鼠（鼠王·二阶）：召唤 1 个腐臭老鼠持续 70 回合；lv2 额外携带 40 点护盾持续 5 回合；冷却 170/160。 */
	public static void useKingFetidRat( Hero hero, int lv ){
		if (MobTalentFuncs.summonTimerOf( hero, MobTalent.KING_FETID_RAT ) > 0){
			GLog.w( "腐臭老鼠：召唤仍在持续中" );
			return;
		}
		if (MobFormTracker.cooldownOf( hero, MobTalent.KING_FETID_RAT ) > 0){
			GLog.w( "腐臭老鼠：冷却中" );
			return;
		}
		if (!MobTalentFuncs.summonFetidRat( hero, lv )){
			GLog.w( "腐臭老鼠：你周围没有可召唤的空位" );
			return;
		}
		int cd = (lv >= 2) ? 160 : 170;
		MobTalentFuncs.beginSummonTimer( hero, MobTalent.KING_FETID_RAT, 70, cd );
		GLog.p( "腐臭老鼠：召唤了 1 个腐臭老鼠（持续 70 回合）" );
		hero.spendAndNext( Actor.TICK );
	}

	// ———— 小能量史莱姆·附魔（主动，消耗能量） ————

	/** 附魔：魔法：80 回合内近战命中附带 2/3 点魔法伤害；冷却 150，消耗 10 能量。 */
	public static void useSlimeEnchantMagic( Hero hero, int lv ){
		if (MobEnergy.current( hero ) < 10){
			GLog.w( "附魔：魔法：能量不足（需要 10 点）" );
			return;
		}
		if (!MobEnergy.spend( hero, 10 )){
			GLog.w( "附魔：魔法：能量不足（需要 10 点）" );
			return;
		}
		Buff.affect( hero, MobTalentFuncs.EnchantMagic.class, 80f );
		MobFormTracker.setCooldown( hero, MobTalent.SLIME_ENCHANT_MAGIC, 150 );
		GLog.p( "附魔：魔法：接下来 80 回合内近战命中附带额外魔法伤害" );
		hero.spendAndNext( Actor.TICK );
	}

	/** 附魔：火焰打击：朝 1 范围内 1 个敌人释放火焰打击，4~12/8~20 火焰伤害并灼烧 3 回合；冷却 12，消耗 8 能量。 */
	public static void useSlimeEnchantFire( final Hero hero, final int lv ){
		if (MobEnergy.current( hero ) < 8){
			GLog.w( "附魔：火焰打击：能量不足（需要 8 点）" );
			return;
		}
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null){
					return;	//取消：不消耗
				}
				Char target = Actor.findChar( cell );
				if (target == null || target.alignment != Char.Alignment.ENEMY){
					GLog.w( "附魔：火焰打击：需要选择一个敌人" );
					return;
				}
				if (Dungeon.level.distance( hero.pos, cell ) > 1){
					GLog.w( "附魔：火焰打击：目标超出 1 格范围" );
					return;
				}
				if (!MobEnergy.spend( hero, 8 )){
					GLog.w( "附魔：火焰打击：能量不足（需要 8 点）" );
					return;
				}
				int dmg = (lv >= 2) ? Random.NormalIntRange( 8, 20 ) : Random.NormalIntRange( 4, 12 );
				//复用词条「火焰打击」的机制：火焰元素伤害源（Burning 子类）+ 火焰斩击特效
				com.shatteredpixel.shatteredpixeldungeon.effects.FireStrikeFx.show( target );
				Sample.INSTANCE.play( Assets.Sounds.BURNING );
				target.damage( dmg,
						new com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixCombatFuncs.AffixFireStrikeSource() );
				if (target.isAlive()
						&& !target.isImmune( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning.class )){
					com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning burn =
							Buff.affect( target, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning.class );
					if (burn != null && burn.target != null){
						burn.reignite( target, 3f );
					}
				}
				MobFormTracker.setCooldown( hero, MobTalent.SLIME_ENCHANT_FIRE, 12 );
				GLog.p( "附魔：火焰打击：造成 " + dmg + " 点火焰伤害并灼烧 3 回合" );
				hero.spendAndNext( Actor.TICK );
			}

			@Override
			public String prompt(){
				return "附魔：火焰打击：选择 1 格内的一个敌人";
			}
		} );
	}

	/** 附魔：寒冰：朝 1 范围内 1 个敌人寒冰打击，2~8/3~12 魔法伤害并施加冻伤 3 回合；冷却 15，消耗 8 能量。 */
	public static void useSlimeEnchantIce( final Hero hero, final int lv ){
		if (MobEnergy.current( hero ) < 8){
			GLog.w( "附魔：寒冰：能量不足（需要 8 点）" );
			return;
		}
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null){
					return;
				}
				Char target = Actor.findChar( cell );
				if (target == null || target.alignment != Char.Alignment.ENEMY){
					GLog.w( "附魔：寒冰：需要选择一个敌人" );
					return;
				}
				if (Dungeon.level.distance( hero.pos, cell ) > 1){
					GLog.w( "附魔：寒冰：目标超出 1 格范围" );
					return;
				}
				if (!MobEnergy.spend( hero, 8 )){
					GLog.w( "附魔：寒冰：能量不足（需要 8 点）" );
					return;
				}
				int dmg = (lv >= 2) ? Random.NormalIntRange( 3, 12 ) : Random.NormalIntRange( 2, 8 );
				target.damage( dmg, MobTalentFuncs.SLIME_MAGIC );
				if (target.isAlive()){
					Buff.affect( target, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill.class, 3f );
				}
				MobFormTracker.setCooldown( hero, MobTalent.SLIME_ENCHANT_ICE, 15 );
				GLog.p( "附魔：寒冰：造成 " + dmg + " 点魔法伤害并施加冻伤 3 回合" );
				hero.spendAndNext( Actor.TICK );
			}

			@Override
				public String prompt(){
					return "附魔：寒冰：选择 1 格内的一个敌人";
				}
			} );
	}

	// ==================== 僵尸·僵尸来袭（2026-10-15 新怪 · 低阶池） ====================

	/**
	 * 僵尸来袭：立即在自身周围2格空格召唤1个僵尸，并触发僵尸增援；
	 * 每4回合在地图随机位置生成一波僵尸（+1共2波、+2共3波，+2每波2只且每个10%为装甲僵尸）；
	 * 召唤的单位持续90回合；冷却140。
	 */
	public static void useZombieRaid( final Hero hero, final int lv ){
		if (MobTalentFuncs.zombieRaidActive( hero )){
			GLog.w( "僵尸来袭：增援仍在进行中" );
			return;
		}
		int cd = MobFormTracker.cooldownOf( hero, MobTalent.ZOMBIE_RAID );
		if (cd > 0){
			GLog.w( "僵尸来袭：冷却中（剩余 " + cd + " 回合）" );
			return;
		}
		//自身周围2格空格
		ArrayList<Integer> spawnPoints = new ArrayList<>();
		for (int p = 0; p < Dungeon.level.length(); p++){
			if (Dungeon.level.distance( hero.pos, p ) <= 2
					&& Actor.findChar( p ) == null
					&& Dungeon.level.passable[p] && !Dungeon.level.solid[p] && !Dungeon.level.avoid[p]){
				spawnPoints.add( p );
			}
		}
		if (spawnPoints.isEmpty()){
			GLog.w( "僵尸来袭：周围2格内没有可召唤的空格" );
			return;
		}
		int cell = Random.element( spawnPoints );
		MobAllyZombie z = MobTalentFuncs.spawnZombieAt( cell );
		if (lv >= 2 && Random.Float() < 0.10f){
			z.makeArmored();
			z.applyArmorTint();
		}
		MobTalentFuncs.startZombieRaid( hero, lv );
		MobFormTracker.setCooldown( hero, MobTalent.ZOMBIE_RAID, 140 );

		//触发增援横幅："一大波僵尸即将来袭"（屏幕中央，由小放大）
		com.watabou.noosa.Game.runOnRenderThread( new Callback(){
			@Override
			public void call(){
				com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.showZombieWaveBanner();
			}
		} );

		GLog.p( "僵尸来袭：召唤了 1 只僵尸并触发增援（共 " + ((lv >= 2) ? 3 : 2) + " 波）" );
		hero.spendAndNext( Actor.TICK );
	}

	// ==================== 骷髅·开天辟地（2026-10-15 新怪 · 低阶池） ====================

	/**
	 * 开天辟地：朝指定地点扔出一把旋转的飞斧，对路径上所有敌人造成 1~3 / 1~7 点物理伤害，
	 * 并往左右（垂直于投掷方向）击退 1 格；左右被阻挡则不会被击退；冷却 80。
	 */
	public static void useSkySplitting( final Hero hero, final int lv ){
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null || cell == hero.pos){
					return;	//取消/原地：不消耗
				}
				//飞斧弹道：直线上遇墙/目标停止
				Ballistica path = new Ballistica( hero.pos, cell,
						Ballistica.STOP_SOLID | Ballistica.STOP_TARGET );

				//表现：飞斧投掷
				hero.sprite.zap( cell );
				Sample.INSTANCE.play( Assets.Sounds.HIT_SLASH, 0.9f );

				int dmgMax = (lv >= 2) ? 7 : 3;
				int hitCount = 0;
				int[] dir = directionOf( hero.pos, path );
				for (int c : path.path){
					Char ch = Actor.findChar( c );
					if (ch == null || ch == hero || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY){
						continue;
					}
					int dmg = Random.NormalIntRange( 1, dmgMax );
					ch.damageFromPhysicalAttack( dmg, hero );
					hitCount++;
					//往左右击退1格（垂直于投掷方向；两侧都被阻挡则不击退）
					knockbackSide( hero, ch, dir );
				}
				MobFormTracker.setCooldown( hero, MobTalent.SKELETON_SKY, 80 );
				GLog.p( "开天辟地：飞斧横扫命中 " + hitCount + " 个敌人" );
				hero.spendAndNext( Actor.TICK );
			}

			@Override
			public String prompt(){
				return "开天辟地：选择一个方向扔出旋转的飞斧";
			}
		} );
	}

	/** 投掷方向单位向量（dx,dy）——由起点与弹道第二格推导。 */
	private static int[] directionOf( int from, Ballistica path ){
		if (path.path.size() < 2 || Dungeon.level == null){
			return new int[]{ 1, 0 };
		}
		int next = path.path.get( 1 );
		int w = Dungeon.level.width();
		int dx = (next % w) - (from % w);
		int dy = (next / w) - (from / w);
		return new int[]{ dx, dy };
	}

	/** 往左右（垂直于投掷方向）击退1格：优先垂直方向，两手都选被阻挡则不击退。 */
	private static void knockbackSide( Hero hero, Char enemy, int[] dir ){
		if (enemy == null || !enemy.isAlive() || Dungeon.level == null){
			return;
		}
		int w = Dungeon.level.width();
		//垂直于 dir 的两个方向
		int[][] perps = {
				{ -dir[1], dir[0] },
				{ dir[1], -dir[0] }
		};
		for (int[] pd : perps){
			int tx = (enemy.pos % w) + pd[0];
			int ty = (enemy.pos / w) + pd[1];
			if (tx < 0 || ty < 0 || tx >= w){
				continue;
			}
			int target = enemy.pos + pd[0] + pd[1] * w;
			if (target < 0 || target >= Dungeon.level.length()){
				continue;
			}
			//被阻挡（墙/占用）→ 不能击退
			if (!Dungeon.level.passable[target] || Dungeon.level.solid[target]){
				continue;
			}
			if (Actor.findChar( target ) != null){
				continue;
			}
			Ballistica trajectory = new Ballistica( enemy.pos, target,
					Ballistica.STOP_SOLID | Ballistica.STOP_TARGET );
			WandOfBlastWave.throwChar( enemy, trajectory, 1, false, false, hero );
			return;	//只往单侧击退
		}
	}

	// ==================== 骷髅·德莱文（2026-10-15 新怪 · 低阶池） ====================

	/**
	 * 德莱文：使用后你下次飞斧必定命中且不消耗回合，且造成额外 50% 伤害；
	 * 其会掉在目标周围 2 格的随机空格，拾取后刷新该效果并使冷却重置；冷却 40。
	 */
	public static void useDraven( final Hero hero, final int lv ){
		if (!MobTalentFuncs.dravenMode( hero )){
			GLog.w( "德莱文：需要背包里至少有 3 把飞斧" );
			return;
		}
		MobTalentFuncs.armDraven( hero );
		MobFormTracker.setCooldown( hero, MobTalent.DRAVEN, 40 );
		GLog.p( "德莱文：下一次飞斧必定命中、不消耗回合、额外 +50% 伤害" );
	}

	// ==================== 矮人武僧（2026-10-15 新怪 · 高阶池） ====================

	/** 供 MobTalentFuncs（腾空踢落点结算）调用的公共位移入口。 */
	public static void moveHeroPublic( Hero hero, int dest ){
		moveHero( hero, dest );
	}

	/**
	 * 蓄能拳击：对 1 范围 1 个目标造成其 10% 当前生命值的物理伤害并击退 1 格；
	 * 自身获得 12/15 点护盾持续到战斗结束；+2 额外使下次近战攻击 +1 攻击距离；冷却 15。
	 */
	public static void useMonkChargedPunch( final Hero hero, final int lv ){
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null){
					return;
				}
				Char target = Actor.findChar( cell );
				if (target == null || target.alignment != Char.Alignment.ENEMY){
					GLog.w( "蓄能拳击：需要选择 1 格内的一个敌人" );
					return;
				}
				if (Dungeon.level.distance( hero.pos, cell ) > 1){
					GLog.w( "蓄能拳击：目标超出 1 格范围" );
					return;
				}
				int dmg = Math.max( 1, Math.round( target.HP * 0.10f ) );
				target.damageFromPhysicalAttack( dmg, hero );
				if (target.isAlive()){
					//击退 1 格（背离英雄方向）
					int w = Dungeon.level.width();
					int dx = Integer.signum( (target.pos % w) - (hero.pos % w) );
					int dy = Integer.signum( (target.pos / w) - (hero.pos / w) );
					if (dx != 0 || dy != 0){
						int away = target.pos + dx + dy * w;
						if (away >= 0 && away < Dungeon.level.length()
								&& Dungeon.level.passable[away] && !Dungeon.level.solid[away]
								&& Actor.findChar( away ) == null){
							WandOfBlastWave.throwChar( target, new Ballistica( target.pos, away,
									Ballistica.STOP_SOLID | Ballistica.STOP_TARGET ), 1, false, false, hero );
						}
					}
				}
				MobTalentFuncs.monkGrantCombatShield( hero, (lv >= 2) ? 15 : 12 );
				if (lv >= 2){
					MobTalentFuncs.setMonkReach( hero );
				}
				MobFormTracker.setCooldown( hero, MobTalent.MONK_CHARGED_PUNCH, 15 );
				GLog.p( "蓄能拳击：造成 " + dmg + " 点物理伤害，获得护盾" );
				hero.spendAndNext( Actor.TICK );
			}

			@Override
			public String prompt(){
				return "蓄能拳击：选择 1 格内的一个敌人";
			}
		} );
	}

	/**
	 * 飞身踢：往后位移 1 格（被阻挡则不位移），随后朝 5 范围目标位移，撞到单位时停下并击退其 3/4 格；
	 * 撞墙则造成「15% 最大生命值 + 12/20」物理伤害并眩晕 2 回合；目标碰撞后血量低于 10% 直接处决；冷却 90。
	 */
	public static void useMonkFlyingKick( final Hero hero, final int lv ){
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null){
					return;
				}
				Char target = Actor.findChar( cell );
				if (target == null || target == hero || target.alignment != Char.Alignment.ENEMY){
					GLog.w( "飞身踢：需要选择一个敌人" );
					return;
				}
				if (Dungeon.level.distance( hero.pos, cell ) > 5){
					GLog.w( "飞身踢：目标超出 5 格范围" );
					return;
				}
				int w = Dungeon.level.width();
				int dirX = Integer.signum( (cell % w) - (hero.pos % w) );
				int dirY = Integer.signum( (cell / w) - (hero.pos / w) );
				//① 往后位移1格（背离目标；被阻挡则不位移）
				int back = hero.pos - dirX - dirY * w;
				if (back >= 0 && back < Dungeon.level.length()
						&& Dungeon.level.passable[back] && !Dungeon.level.solid[back]
						&& Actor.findChar( back ) == null){
					moveHero( hero, back );
				}
				//② 朝目标冲锋：沿直线移动到与目标相邻或受阻
				Ballistica path = new Ballistica( hero.pos, target.pos,
						Ballistica.STOP_SOLID | Ballistica.STOP_TARGET );
				int stop = hero.pos;
				for (int i = 1; i < path.path.size(); i++){
					int c = path.path.get( i );
					if (c == target.pos){
						break;
					}
					Char ch = Actor.findChar( c );
					if (ch != null || Dungeon.level.solid[c] || !Dungeon.level.passable[c]){
						break;
					}
					stop = c;
				}
				moveHero( hero, stop );
				//③ 命中目标：击退 + 撞墙伤害/眩晕 + 处决
				if (target.isAlive()){
					monkFlyingKickResolve( hero, target, lv );
				}
				MobFormTracker.setCooldown( hero, MobTalent.MONK_FLYING_KICK, 90 );
				hero.spendAndNext( Actor.TICK );
			}

			@Override
			public String prompt(){
				return "飞身踢：选择 5 格内的一个敌人";
			}
		} );
	}

	/** 飞身踢结算：击退链 + 撞墙伤害/眩晕 + 低血处决。 */
	private static void monkFlyingKickResolve( Hero hero, Char target, int lv ){
		if (Dungeon.level == null || target == null || !target.isAlive()){
			return;
		}
		int knock = (lv >= 2) ? 4 : 3;
		int w = Dungeon.level.width();
		int dirX = Integer.signum( (target.pos % w) - (hero.pos % w) );
		int dirY = Integer.signum( (target.pos / w) - (hero.pos / w) );
		if (dirX == 0 && dirY == 0){
			return;
		}
		int dest = target.pos;
		boolean wallHit = false;
		int chainCell = -1;
		for (int step = 0; step < knock; step++){
			int next = dest + dirX + dirY * w;
			if (next < 0 || next >= Dungeon.level.length()
					|| Dungeon.level.solid[next] || !Dungeon.level.passable[next]){
				wallHit = true;
				break;
			}
			Char other = Actor.findChar( next );
			if (other != null){
				chainCell = next;
				break;
			}
			dest = next;
		}
		//位移目标（标准击退，无额外碰撞伤害）
		if (dest != target.pos){
			WandOfBlastWave.throwChar( target, new Ballistica( target.pos, dest,
					Ballistica.STOP_SOLID | Ballistica.STOP_TARGET ), knock, false, false, hero );
		}
		//连锁：挡路单位往左右击退 1 格受 35% 伤害；无法击退则双方停下、无伤害、双方眩晕 2 回合
		if (chainCell >= 0){
			Char other = Actor.findChar( chainCell );
			if (other != null && !monkPushSide( hero, other, dirX, dirY )){
				Buff.affect( other, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo.class, 2f );
				Buff.affect( target, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo.class, 2f );
				GLog.w( "飞身踢：被阻挡，双方被震住" );
			}
		}
		//撞墙：15% 最大生命值 + 12/20 物理伤害 + 眩晕 2 回合
		if (wallHit){
			int dmg = Math.max( 1, Math.round( target.HT * 0.15f ) ) + ((lv >= 2) ? 20 : 12);
			target.damageFromPhysicalAttack( dmg, hero );
			if (target.isAlive()){
				Buff.affect( target, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo.class, 2f );
			}
			GLog.p( "飞身踢：目标撞墙，受到 " + dmg + " 点伤害并眩晕 2 回合" );
		}
		//处决：碰撞后血量低于 10%
		if (target.isAlive() && target.HP * 10 < target.HT){
			target.damage( target.HP, hero );
			GLog.p( "飞身踢：处决了 " + target.name() + "！" );
		}
	}

	/** 连锁击退：把挡路单位往**左右（垂直于飞身踢方向）**击退 1 格并造成其 35% 最大生命值伤害；返回是否成功击退。 */
	private static boolean monkPushSide( Hero hero, Char other, int dirX, int dirY ){
		if (Dungeon.level == null || other == null || !other.isAlive()){
			return false;
		}
		int w = Dungeon.level.width();
		//垂直于踢击方向的两个方向（"往左右"）
		int[][] perps = { { -dirY, dirX }, { dirY, -dirX } };
		for (int[] d : perps){
			if (d[0] == 0 && d[1] == 0){
				continue;
			}
			int tx = (other.pos % w) + d[0];
			int ty = (other.pos / w) + d[1];
			if (tx < 0 || tx >= w || ty < 0){
				continue;
			}
			int target = other.pos + d[0] + d[1] * w;
			if (target < 0 || target >= Dungeon.level.length()){
				continue;
			}
			if (!Dungeon.level.passable[target] || Dungeon.level.solid[target]){
				continue;
			}
			if (Actor.findChar( target ) != null){
				continue;
			}
			WandOfBlastWave.throwChar( other, new Ballistica( other.pos, target,
					Ballistica.STOP_SOLID | Ballistica.STOP_TARGET ), 1, false, false, hero );
			int dmg = Math.max( 1, Math.round( other.HT * 0.35f ) );
			other.damageFromPhysicalAttack( dmg, hero );
			return true;
		}
		return false;
	}

	/**
	 * 腾空踢：标记一个空地块 → 自身漂浮 1 回合 → 下回合位移到该地块，
	 * 对 1 范围敌人造成 12~24 / 12~32 物理伤害（命中基于当前命中率）；冷却 35。
	 */
	public static void useMonkSkyKick( final Hero hero, final int lv ){
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null){
					return;
				}
				if (Actor.findChar( cell ) != null || !Dungeon.level.passable[cell] || Dungeon.level.solid[cell]){
					GLog.w( "腾空踢：需要选择一个空地块" );
					return;
				}
				MobTalentFuncs.startMonkSkyKick( hero, cell, lv );
				MobFormTracker.setCooldown( hero, MobTalent.MONK_SKY_KICK, 35 );
				GLog.p( "腾空踢：标记地块并进入漂浮，下回合腾空落下" );
				hero.spendAndNext( Actor.TICK );
			}

			@Override
			public String prompt(){
				return "腾空踢：选择一个空地块";
			}
		} );
	}

	// ================================================================================================
	// ==================== 黑暗骑士兽人（2026-10-18 新怪 · 高阶池） ====================
	// ================================================================================================

	/** 黑暗之魂：可被消耗武器选择器（排除黑暗之剑自身与已装备武器；选中后二次确认再真实删除）。 */
	private static com.shatteredpixel.shatteredpixeldungeon.windows.WndBag.ItemSelector darkSoulSelectorFor( final Hero hero, final int lv ){
		return new com.shatteredpixel.shatteredpixeldungeon.windows.WndBag.ItemSelector(){
			@Override
			public String textPrompt(){
				return "黑暗之魂：选择一把武器消耗（黑暗之剑将永久提升攻击力）";
			}
			@Override
			public boolean itemSelectable( com.shatteredpixel.shatteredpixeldungeon.items.Item item ){
				return MobTalentFuncs.canConsumeAsSoul( hero, item );
			}
			@Override
			public void onSelect( final com.shatteredpixel.shatteredpixeldungeon.items.Item item ){
				if (item == null){
					return;
				}
				//二次确认（防误删）：确认后才真实删除并结算
				com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.show(
						new com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions(
								"黑暗之魂",
								"确定要消耗【" + item.name() + "】吗？该操作会永久删除这把武器，无法撤销。",
								"确认消耗", "取消" ){
							@Override
							protected void onSelect( int index ){
								super.onSelect( index );
								if (index != 0){
									return;	//取消：不消耗
								}
								if (!MobTalentFuncs.consumeSoulWeapon( hero, item, lv )){
									GLog.w( "黑暗之魂：消耗失败" );
									return;
								}
								MobFormTracker.setCooldown( hero, MobTalent.DARK_SOUL, 50 );
								hero.spendAndNext( Actor.TICK );
							}
						} );
			}
		};
	}

	/**
	 * 黑暗之魂：从**背包**选择一把武器消耗（真实删除，二次确认防误删；排除黑暗之剑自身）；
	 * 效果：黑暗之剑 addSoulBonus(2) + 被消耗武器等级 × 每级随机值（+1 档每级 0~1；+2 档每级 1）；
	 * 被消耗武器带诅咒 → 黑暗之剑附加随机一种诅咒。冷却 50。
	 * 无武器可消耗 → 提示且**不消耗回合/冷却**。
	 */
	public static void useDarkSoul( Hero hero, int lv ){
		if (hero == null || hero.belongings == null || lv <= 0){
			return;
		}
		if (MobTalentFuncs.findDarkKnightSword( hero ) == null){
			GLog.w( "黑暗之魂：你没有黑暗之剑" );
			return;
		}
		//无武器可消耗：提示且不消耗回合/冷却
		if (!MobTalentFuncs.hasSoulWeapon( hero )){
			GLog.w( "黑暗之魂：背包里没有可用于消耗的武器" );
			return;
		}
		com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene
				.selectItem( darkSoulSelectorFor( hero, lv ) );
	}

	/**
	 * 幽患之径：选中 8 范围内 1 格 → 朝该格生成逐渐前进的黑雾（持续 6/+2 8 回合）；
	 * 自身站在黑雾中时移速 ×1.5/+2 ×2.0（MobFormHooks.moveSpeedMultiplier 叠加）。冷却 100。
	 */
	public static void useDarkPath( final Hero hero, final int lv ){
		final int maxCells = 8;
		com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null || hero.pos == cell){
					return;	//取消/原地：不消耗
				}
				if (Dungeon.level.distance( hero.pos, cell ) > maxCells){
					GLog.w( "幽患之径：目标超出 " + maxCells + " 格范围" );
					return;
				}
				int turns = (lv >= 2) ? 8 : 6;
				com.shatteredpixel.shatteredpixeldungeon.actors.blobs.DarkFogField.spawn( hero, cell, turns );
				MobFormTracker.setCooldown( hero, MobTalent.DARK_PATH, 100 );
				GLog.p( "幽患之径：黑雾自你身后蔓延（持续 " + turns + " 回合）" );
				hero.spendAndNext( Actor.TICK );
			}

			@Override
			public String prompt(){
				return "幽患之径：选择 " + maxCells + " 格内的目标地点";
			}
		} );
	}

	/**
	 * 血斩：激活后自身获得「下次近战攻击有效」状态：
	 * 攻击距离 +1（+1）/ +2（+2）（KindOfWeapon.canReach 通道），命中时触发一次血色斩击
	 * （BloodSlashFx + 额外 50% 本次伤害的物理伤害，下限 4 点）。冷却 35。
	 */
	public static void useBloodSlash( Hero hero, int lv ){
		if (hero == null || lv <= 0){
			return;
		}
		MobTalentFuncs.armBloodSlash( hero );
		MobFormTracker.setCooldown( hero, MobTalent.BLOOD_SLASH, 35 );
		int reach = (lv >= 2) ? 2 : 1;
		GLog.p( "血斩：下一次近战攻击距离 +" + reach + "，命中时触发血色斩击" );
		hero.spendAndNext( Actor.TICK );
	}

	// ================================================================================================
	// ==================== 冰霜史莱姆 / 雪山大脚怪（2026-10-19 新形态） ====================
	// ================================================================================================

	/** 形态冰场持续回合（D9：战斗开始时 3×3 冰场 5 回合）。 */
	public static final int FROST_FIELD_TURNS = 5;
	/**
	 * 形态被动「冰场」持续回合（2026-10-30 玩家口径：被动冰场 5 → 4 回合）。
	 * 与主动技「霜花之路」铺出的冰场分开计：后者仍用 FROST_FIELD_TURNS。
	 */
	public static final int FROST_FIELD_PASSIVE_TURNS = 4;
	/** 形态冰场半径（3×3 → 1）。 */
	private static final int FROST_FIELD_RADIUS = 1;
	/** 冰冰冰：自身冰冻回合数。 */
	private static final float ICE_ICE_TURNS = 3f;
	/** 冰场施加的冻伤回合数。 */
	private static final float FIELD_CHILL_TURNS = 3f;

	/** int 集合 → int[]（FrostField 存档用）。 */
	private static int[] toIntArray( java.util.Collection<Integer> cells ){
		int[] a = new int[cells.size()];
		int i = 0;
		for (int c : cells){
			a[i++] = c;
		}
		return a;
	}

	// ———— ① 冰冰冰（冰霜史莱姆·一阶主动） ————

	/**
	 * 冰冰冰：将自身冰冻 3 回合（`Frost` 会 paralysed++ → 期间自身无法行动；
	 * 本 mod `Frost` 受击不解冻 → 天然满足"受击不会解除冰冻"）；
	 * 期间提供 60/80 点物理伤害吸收池；每回合恢复 3/5 点血量（走 `Hero.heal`，受治疗增幅影响）；冷却 200。
	 */
	public static void useFrostIceIceIce( Hero hero, int lv ){
		if (hero == null || lv <= 0){
			return;
		}
		Buff.affect( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class, ICE_ICE_TURNS );

		int pool = (lv >= 2) ? 80 : 60;
		int heal = (lv >= 2) ? 5 : 3;
		IceIceGuard g = Buff.affect( hero, IceIceGuard.class );
		if (g != null){
			g.pool = pool;
			g.healPerTurn = heal;
		}
		Sample.INSTANCE.play( Assets.Sounds.ICE_ICE );
		MobFormTracker.setCooldown( hero, MobTalent.FROST_ICE_ICE_ICE, 200 );
		GLog.p( "冰冰冰：将自己冻结 3 回合（可格挡 " + pool + " 点物理伤害，每回合恢复 " + heal + " 点血量）" );
		hero.spendAndNext( Actor.TICK );
	}

	/**
	 * 冰冰冰：冰冻期间物理吸收池 + 每回合回血（挂英雄，随存档持久）。
	 * 吸收入口 {@link #iceIceAbsorb} 由 `Hero.damage` 前置调用。
	 */
	public static class IceIceGuard extends Buff {

		/** 剩余物理吸收池。 */
		public int pool = 0;
		/** 每回合恢复血量。 */
		public int healPerTurn = 0;

		{
			type = buffType.POSITIVE;
		}

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive()
					|| MobTalentFuncs.levelOf( hero, MobTalent.FROST_ICE_ICE_ICE ) <= 0){
				detach();
				return true;
			}
			if (healPerTurn > 0){
				hero.heal( healPerTurn );    //走 Hero.heal → 受治疗增幅影响
			}
			spend( TICK );
			return true;
		}

		/** 物理伤害吸收：返回穿透后被吸空的剩余伤害。 */
		public int absorb( int dmg ){
			if (dmg <= 0 || pool <= 0){
				return dmg;
			}
			int used = Math.min( pool, dmg );
			pool -= used;
			return dmg - used;
		}

		private static final String POOL = "iceIcePool";
		private static final String HEAL = "iceIceHeal";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( POOL, pool );
			bundle.put( HEAL, healPerTurn );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			pool = bundle.getInt( POOL );
			healPerTurn = bundle.getInt( HEAL );
		}
	}

	/** 冰冰冰吸收池入口（`Hero.damage` 前置调用；仅物理攻击 = Char 近战/远程 or 投掷物）。 */
	public static int iceIceAbsorb( Hero hero, int dmg, Object src ){
		if (hero == null || dmg <= 0){
			return dmg;
		}
		IceIceGuard g = hero.buff( IceIceGuard.class );
		if (g == null){
			return dmg;
		}
		boolean physical = (src instanceof Char)
				|| (src instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon);
		if (!physical){
			return dmg;
		}
		if (src instanceof Char && ((Char) src) == hero){
			return dmg;    //自伤不计
		}
		return g.absorb( dmg );
	}

	// ———— ② 形态冰场 / 循环之冰 / 霜花之路（冰霜史莱姆） ————

	/**
	 * 形态冰场（D9/D11/D12）：挂英雄。
	 *  · cells 为空 → 以英雄为中心 3×3（形态被动：战斗开始时开启，随英雄移动）；
	 *  · cells 非空 → 固定格集合（霜花之路铺设的冰场）。
	 * 每回合对范围内敌人施加 `Chill`；`damageLv>0`（循环之冰）时附加 4/6 点魔法伤害；
	 * `speedLv>0`（霜花之路）时英雄站在冰场格内获得移速加成。
	 */
	public static class FrostField extends Buff {

		/** 剩余回合。 */
		public int left = 0;
		/** 循环之冰档位（0=无伤害；1→4 点；2→6 点）。 */
		public int damageLv = 0;
		/** 霜花之路移速档位（0=无；1→+50%；2→+100%）。 */
		public int speedLv = 0;
		/** 固定冰场格（空=以英雄为中心的 3×3）。 */
		public int[] cells = new int[0];
		/** 冰水覆盖层所属层数（换层时用于清空旧层覆盖）。 */
		private int fieldDepth = Dungeon.depth;

		{
			type = buffType.POSITIVE;
		}

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive() || !MobForm.isTransformed( hero ) || left <= 0){
				detach();
				return true;
			}
			if (fieldDepth != Dungeon.depth){
				//离开关卡：清空上一层的冰水覆盖，避免残留在旧层存档里
				com.shatteredpixel.shatteredpixeldungeon.tiles.FrostFieldIceOverlay.clear();
				fieldDepth = Dungeon.depth;
			}
			left--;
			tickField( hero );
			spend( TICK );
			return true;
		}

		/** 本回合冰场结算：Chill（+循环之冰伤害）。 */
		private void tickField( Hero hero ){
			if (Dungeon.level == null){
				return;
			}
			java.util.ArrayList<Integer> list = new java.util.ArrayList<>();
			if (cells != null && cells.length > 0){
				for (int c : cells){
					list.add( c );
				}
			} else {
				list.addAll( areaCells( hero.pos, FROST_FIELD_RADIUS ) );
			}
			//霜花之路铺出的固定冰场（"冰冻地带"）：每回合补一小簇雪花粒子。
			//原先只有施放瞬间的一次性 burst，冰场持续的 5 回合里看不出哪里是冰冻地带（玩家 2026-10-19 报）。
			if (cells != null && cells.length > 0){
				burstFieldParticles( list );
			}
			//20 层以前：范围内的水显示为冰水（雪原贴图），站在其上移速 +50%（飞行除外）
			if (Dungeon.depth < 20){
				com.shatteredpixel.shatteredpixeldungeon.tiles.FrostFieldIceOverlay.refresh( list );
			} else {
				com.shatteredpixel.shatteredpixeldungeon.tiles.FrostFieldIceOverlay.clear();
			}
			for (int cell : list){
				if (cell < 0 || cell >= Dungeon.level.length()){
					continue;
				}
				Char ch = Actor.findChar( cell );
				if (ch == null || ch == hero || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY){
					continue;
				}
				Buff.prolong( ch, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill.class, FIELD_CHILL_TURNS );
				MobTalentFuncs.onChillApplied( hero, ch );
				if (damageLv > 0){
					int dmg = (damageLv >= 2) ? 6 : 4;
					dmg = Math.round( dmg * AffixStats.magicMultiplier() );
					dmg = LegendTalentFuncs.applyColossusSkillCrit( ch, dmg );
					ch.damage( dmg, hero );
				}
			}
			//寒冰护甲系冰场结算：水流护甲进阶 / 掉落寒冰护甲激活 100 回合（2026-11-03）
			com.shatteredpixel.shatteredpixeldungeon.items.armor.IceArmorFuncs.onIceFieldTick( list );
		}

		/**
		 * 冰冻地带表现：在给定格上补一小簇雪花粒子（纯表现、不占格、不参与结算）。
		 * 必须投递到渲染线程——{@code CellEmitter.get()} 内部会 {@code GameScene.emitter()} 触碰场景组件，
		 * 在 actor 线程直接调用有并发风险（同"木偶头顶伤害数字"被错误地在引擎线程创建的成因）。
		 */
		private static void burstFieldParticles( java.util.ArrayList<Integer> cells ){
			final int[] snap = new int[ cells.size() ];
			for (int i = 0; i < cells.size(); i++){
				snap[i] = cells.get( i );
			}
			com.watabou.noosa.Game.runOnRenderThread( new Callback(){
				@Override
				public void call(){
					if (Dungeon.level == null){
						return;
					}
					for (int c : snap){
						if (c < 0 || c >= Dungeon.level.length()){
							continue;
						}
						CellEmitter.get( c ).burst(
								com.shatteredpixel.shatteredpixeldungeon.effects.particles.SnowParticle.FACTORY, 3 );
					}
				}
			} );
		}

		@Override
		public void detach(){
			//冰场结束：立刻清空冰水覆盖层
			com.shatteredpixel.shatteredpixeldungeon.tiles.FrostFieldIceOverlay.clear();
			super.detach();
		}

		/** 移速乘区：霜花之路要求英雄**站在冰场格内**（cells 为空时为英雄身周，恒满足）。 */
		public float speedMultiplier( Hero hero ){
			if (speedLv <= 0 || hero == null){
				return 1f;
			}
			if (cells != null && cells.length > 0){
				for (int c : cells){
					if (c == hero.pos){
						return speedLv >= 2 ? 2f : 1.5f;
					}
				}
				return 1f;
			}
			return speedLv >= 2 ? 2f : 1.5f;
		}

		private static final String LEFT = "ffLeft";
		private static final String DMG = "ffDamage";
		private static final String SPEED = "ffSpeed";
		private static final String CELLS = "ffCells";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( LEFT, left );
			bundle.put( DMG, damageLv );
			bundle.put( SPEED, speedLv );
			bundle.put( CELLS, cells );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			left = bundle.getInt( LEFT );
			damageLv = bundle.getInt( DMG );
			speedLv = bundle.getInt( SPEED );
			cells = bundle.contains( CELLS ) ? bundle.getIntArray( CELLS ) : new int[0];
		}
	}

	/** 形态被动：战斗开始时开启以英雄为中心的 3×3 冰场（4 回合；`MobTalentFuncs.onCombatStart` 调用，每形态一次）。 */
	public static void startFormFrostField( Hero hero ){
		if (hero == null){
			return;
		}
		FrostField f = Buff.affect( hero, FrostField.class );
		if (f != null){
			f.left = FROST_FIELD_PASSIVE_TURNS;
			f.cells = new int[0];
			f.damageLv = MobTalentFuncs.levelOf( hero, MobTalent.FROST_CYCLE_ICE );
			f.speedLv = 0;
			f.fieldDepth = Dungeon.depth;
		}
	}

	/** 循环之冰：使用主动技能时刷新被动冰场（不存在则开启）。 */
	public static void refreshFormFrostField( Hero hero ){
		if (hero == null){
			return;
		}
		FrostField f = hero.buff( FrostField.class );
		if (f == null){
			startFormFrostField( hero );
			f = hero.buff( FrostField.class );
		}
		if (f != null){
			f.left = FROST_FIELD_PASSIVE_TURNS;
			f.cells = new int[0];
			f.damageLv = MobTalentFuncs.levelOf( hero, MobTalent.FROST_CYCLE_ICE );
			f.fieldDepth = Dungeon.depth;
		}
	}

	/** 霜花之路：朝 7 格选点铺冰场（沿途 + 落点 3×3），自身在场内提速；冷却 70/60。 */
	public static void useFrostPath( final Hero hero, final int lv ){
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null || cell == hero.pos){
					return;    //取消/原地：不消耗
				}
				if (Dungeon.level.distance( hero.pos, cell ) > 7){
					GLog.w( "霜花之路：目标超出 7 格范围" );
					return;
				}
				java.util.LinkedHashSet<Integer> cells = new java.util.LinkedHashSet<>();
				Ballistica path = new Ballistica( hero.pos, cell, Ballistica.STOP_SOLID );
				for (int i = 1; i < path.path.size(); i++){
					int c = path.path.get( i );
					if (c < 0 || c >= Dungeon.level.length()){
						break;
					}
					if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]){
						break;
					}
					cells.add( c );
				}
				cells.addAll( areaCells( cell, FROST_FIELD_RADIUS ) );

				FrostField f = Buff.affect( hero, FrostField.class );
				if (f != null){
					f.left = FROST_FIELD_TURNS;
					f.cells = toIntArray( cells );
					f.damageLv = MobTalentFuncs.levelOf( hero, MobTalent.FROST_CYCLE_ICE );
					f.speedLv = (lv >= 2) ? 2 : 1;
					f.fieldDepth = Dungeon.depth;
				}
				//施放瞬间就刷新冰水覆盖层（不等下一回合 tick）
				if (Dungeon.depth < 20){
					com.shatteredpixel.shatteredpixeldungeon.tiles.FrostFieldIceOverlay.refresh(
							new java.util.ArrayList<>( cells ) );
				} else {
					com.shatteredpixel.shatteredpixeldungeon.tiles.FrostFieldIceOverlay.clear();
				}
				for (int c : cells){
					CellEmitter.get( c ).burst(
							com.shatteredpixel.shatteredpixeldungeon.effects.particles.SnowParticle.FACTORY, 3 );
				}
				MobFormTracker.setCooldown( hero, MobTalent.FROST_FROST_PATH, (lv >= 2) ? 60 : 70 );
				GLog.p( "霜花之路：冰场自脚下铺向前方（自身在冰场中提速 " + ((lv >= 2) ? "100%" : "50%") + "）" );
				hero.spendAndNext( Actor.TICK );
			}

			@Override
			public String prompt(){
				return "霜花之路：选择 7 格内的目标位置";
			}
		} );
	}

	// ———— ③ 砸击（雪山大脚怪·一阶主动） ————

	/** 砸击：标记 2 格内一个空地块 + 自身 3×3，下回合跳跃落地范围伤害（视作攻击，受暴击率/爆伤影响）；冷却 5。 */
	public static void useBigfootSmash( final Hero hero, final int lv ){
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null){
					return;    //取消：不消耗
				}
				if (!Dungeon.level.passable[cell] || Dungeon.level.solid[cell]
						|| Actor.findChar( cell ) != null){
					GLog.w( "砸击：需要选择一个空地块" );
					return;
				}
				if (Dungeon.level.distance( hero.pos, cell ) > 2){
					GLog.w( "砸击：目标超出 2 格范围" );
					return;
				}
				//范围标记：玩家自己释放的技能 → **绿色**（敌方才是红色，2026-10-19 用户口径）
				for (int c : areaCells( hero.pos, 1 )){
					GameScene.targetedCell( c, TargetedCell.COLOR_PLAYER, Actor.TICK );
				}
				GameScene.targetedCell( cell, TargetedCell.COLOR_PLAYER, Actor.TICK );
				SmashCharge charge = Buff.affect( hero, SmashCharge.class );
				if (charge != null){
					charge.targetCell = cell;
					charge.lv = lv;
					charge.depth = Dungeon.depth;
				}
				MobFormTracker.setCooldown( hero, MobTalent.BIGFOOT_SMASH, 5 );
				GLog.i( "砸击：标记完成（下回合跳跃砸下）" );
				hero.spendAndNext( Actor.TICK );
			}

			@Override
			public String prompt(){
				return "砸击：选择 2 格内的一个空地块";
			}
		} );
	}

	/** 砸击：下一回合跳跃至标记格并结算落点 3×3（挂英雄，随存档持久）。 */
	public static class SmashCharge extends FlavourBuff {

		public int targetCell = -1;
		public int lv = 1;
		public int depth = -1;

		{
			type = buffType.NEUTRAL;
		}

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive() || Dungeon.depth != depth
					|| !MobForm.isTransformed( hero ) || targetCell < 0){
				detach();
				return true;
			}
			//清除选取时的绿色标记（起跳点 3×3 与标记点），避免标记残留
			for (int c : areaCells( hero.pos, 1 )){
				clearMarker( c );
			}
			clearMarker( targetCell );
			//跳跃至标记格（被占则取最近空格；全堵则原地）
			int from = hero.pos;
			int dest = targetCell;
			if (!Dungeon.level.passable[dest] || Dungeon.level.solid[dest]
					|| Actor.findChar( dest ) != null){
				dest = nearestOpenCell( targetCell );
			}
			if (dest < 0){
				dest = from;
			}
			//2026-11-29 统一位移拦截：被缠绕/束地时无法跳跃位移（跳过位移，落地伤害照常结算）
			boolean boundJump = com.shatteredpixel.shatteredpixeldungeon.actors.DisplacementFuncs.tryDisplace( hero );
			if (!boundJump && hero.sprite != null && hero.sprite.parent != null){
				hero.sprite.jump( from, dest, 3f, 0.55f, null );
			}
			if (!boundJump && dest != from){
				hero.move( dest );
				com.shatteredpixel.shatteredpixeldungeon.actors.Displacement.notify( hero, from, dest );
			}

			//落地范围伤害（视为攻击：走命中判定，受暴击率/暴击倍率影响；跳过飞行单位）
			int min = (lv >= 2) ? 16 : 14;
			int max = (lv >= 2) ? 30 : 24;
			for (int c : areaCells( hero.pos, 1 )){
				Char ch = Actor.findChar( c );
				if (ch == null || ch == hero || !ch.isAlive()
						|| ch.alignment != Char.Alignment.ENEMY || ch.flying){
					continue;
				}
				if (Char.hit( hero, ch, false )){
					int dmg = applyHeroCrit( hero, Random.NormalIntRange( min, max ) );
					ch.critDamageFloat = dmg > 0 && hero.critDamageFloat;
					ch.damageFromPhysicalAttack( dmg, hero );
					ch.critDamageFloat = false;
				} else if (ch.sprite != null){
					ch.sprite.showStatus(
							com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.NEUTRAL, ch.defenseVerb() );
				}
			}
			//落地表现
			PixelScene.shake( 4, 0.4f );
			Sample.INSTANCE.play( Assets.Sounds.HIT_STRONG );
			CellEmitter.get( hero.pos ).burst( Speck.factory( Speck.ROCK ), 10 );
			spend( TICK );
			detach();
			return true;
		}

		private static final String TARGET = "smashTarget";
		private static final String LV = "smashLv";
		private static final String DEPTH = "smashDepth";

		@Override
		public void detach(){
			//任何退出路径都清掉绿色标记，避免残留
			if (targetCell >= 0){
				clearMarker( targetCell );
			}
			super.detach();
		}

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( TARGET, targetCell );
			bundle.put( LV, lv );
			bundle.put( DEPTH, depth );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			targetCell = bundle.getInt( TARGET );
			lv = bundle.getInt( LV );
			depth = bundle.getInt( DEPTH );
		}
	}

	/** 目标格及其 3×3 内最近的可站立空格（砸击/南极崩裂斩落点用；无返回 -1）。 */
	private static int nearestOpenCell( int center ){
		if (center < 0 || Dungeon.level == null){
			return -1;
		}
		int best = -1;
		int bestDist = Integer.MAX_VALUE;
		for (int c : areaCells( center, 1 )){
			if (Actor.findChar( c ) != null){
				continue;
			}
			int d = Dungeon.level.distance( center, c );
			if (d < bestDist){
				bestDist = d;
				best = c;
			}
		}
		return best;
	}

	/** 砸击「受暴击率和暴击倍率影响」：按玩家的暴击率/暴击倍率修正本次伤害。 */
	private static int applyHeroCrit( Hero hero, int dmg ){
		if (hero == null || hero.belongings == null){
			return dmg;
		}
		com.shatteredpixel.shatteredpixeldungeon.items.Item wep = hero.belongings.attackingWeapon();
		if (wep == null){
			return dmg;
		}
		float chance = LegendTalentFuncs.playerCritChance( wep );
		if (chance > 0f && Random.Float() < chance){
			dmg = Math.round( dmg * AffixStats.critMultiplier( wep ) );
			hero.critDamageFloat = true;    //本次视为暴击（供飘字红字）
		} else {
			hero.critDamageFloat = false;
		}
		return dmg;
	}

	// ———— ④ 南极崩裂斩 + 决斗场（雪山大脚怪·二阶主动） ————

	/** 南极崩裂斩/钻地/给我砸 期间挂在单位上的不可选取标记（`Char.isUntargetable` 读取）。 */
	public static class MobUntargetable extends Buff {

		/** 无合法宿主控制态时的宽限回合计数；连续 2 回合无宿主则自动自愈卸除，杜绝永久不可选取残留。 */
		private int orphanTicks = 0;

		{
			type = buffType.NEUTRAL;
		}

		private boolean hasActiveOwner(){
			if (target == null || !target.isAlive()) return false;
			if (target.buff( AntarcticSlashCharge.class ) != null) return true;
			if (target.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burrowed.class ) != null) return true;
			if (target.buff( com.shatteredpixel.shatteredpixeldungeon.actors.legend.KarateSkills.KarateSlamCharge.class ) != null) return true;
			if (Dungeon.hero != null){
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.KarateSkills.KarateSlamCharge slam =
						Dungeon.hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.legend.KarateSkills.KarateSlamCharge.class );
				if (slam != null && slam.isVictim( target )) return true;
			}
			return false;
		}

		@Override
		public boolean act(){
			if (hasActiveOwner()){
				orphanTicks = 0;
				spend( TICK );
				return true;
			}
			orphanTicks++;
			if (orphanTicks >= 2){
				final Char t = target;
				detach();
				if (t != null && t.sprite != null){
					t.sprite.alpha( 1f );
					t.sprite.visible = true;
				}
				return true;
			}
			spend( TICK );
			return true;
		}
	}

	/**
	 * 南极崩裂斩：标记**任意已探明**坐标（`level.mapped`，不受自身视野限制）→ 自身跳出地图外不可选取
	 * → 下回合落回原地（震动/音效）→ 移动到标记地块 → 自原地向标记点方向推进冰块，
	 * 冰块命中的敌人受 30~60/40~80 物理 + `Frost` 2 回合；已处于 `Frost` 者本次 1.5 倍；冷却 200。
	 */
	public static void useBigfootAntarcticSlash( final Hero hero, final int lv ){
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null || cell == hero.pos){
					return;    //取消/原地：不消耗
				}
				//用户口径（2026-10-19）：**任意地块均可标记**，不受自身视野/探明状态限制
				//指示器：标记**沿途全部路径**（绿色 = 玩家释放），终点额外加亮
				Ballistica previewPath = new Ballistica( hero.pos, cell, Ballistica.STOP_TARGET );
				for (int pc : previewPath.path){
					if (pc >= 0 && pc < Dungeon.level.length()){
						GameScene.targetedCell( pc, TargetedCell.COLOR_PLAYER, Actor.TICK );
					}
				}
				GameScene.targetedCell( cell, TargetedCell.COLOR_PLAYER, Actor.TICK );
				AntarcticSlashCharge c = Buff.affect( hero, AntarcticSlashCharge.class );
				if (c != null){
					c.markedCell = cell;
					c.originCell = hero.pos;
					c.lv = lv;
					c.depth = Dungeon.depth;
					c.stage = 1;
				}
				//跳出地图外：不可选取（MobUntargetable）+ **真实"跳出屏幕"位移动画**（精灵抛物飞向屏幕上方之外）
				Buff.affect( hero, MobUntargetable.class );
				launchOutOfScreen( hero );
				MobFormTracker.setCooldown( hero, MobTalent.BIGFOOT_ANTARCTIC_SLASH, 200 );
				GLog.i( "南极崩裂斩：标记坐标并跳出地图外……（下回合归来）" );
				hero.spendAndNext( Actor.TICK );
			}

			@Override
			public String prompt(){
				return "南极崩裂斩：选择任意一个目标地块（不受视野限制）";
			}
		} );
	}

	/** 南极崩裂斩：多回合状态（挂英雄，随存档持久）。 */
	public static class AntarcticSlashCharge extends FlavourBuff {

		public int markedCell = -1;
		public int originCell = -1;
		public int lv = 1;
		public int depth = -1;
		public int stage = 1;

		{
			type = buffType.NEUTRAL;
		}

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive() || Dungeon.depth != depth || !MobForm.isTransformed( hero )){
				restoreHero( hero );
				detach();
				return true;
			}
			if (stage == 1){
				stage = 2;
				//先清除"选取时"铺的绿色路径标记（落地即清，避免标记残留）
				clearPathMarkers( originCell, markedCell );
				//落地演出：解除不可选取 + 精灵从屏幕外**真实落回**自身所在格
				restoreHero( hero );
				dropBackInPlace( hero, 0.5f, null );
				PixelScene.shake( 6, 1f );
				Sample.INSTANCE.play( Assets.Sounds.ROCKS );
				CellEmitter.get( hero.pos ).burst( Speck.factory( Speck.ROCK ), 20 );
				//劈地：冰块自原地向标记点方向**逐渐衍生**并结算（每块持续 1.5s）
				resolveAntarctic( hero, originCell, markedCell, lv );
				//决斗场：以自身实际位置（原地）为圆心（二阶；内部自判档位）
				MobTalentFuncs.onAntarcticLanded( hero, hero.pos );
				spend( TICK );
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		/** 恢复英雄可选取性与可见性（多入口幂等；不含精灵定位）。 */
		private void restoreHero( Hero hero ){
			if (hero == null){
				return;
			}
			if (hero.sprite != null){
				hero.sprite.alpha( 1f );
			}
			Buff.detach( hero, MobUntargetable.class );
		}

		/** 异常退出（死亡/换层/失去形态）时把精灵**立刻**归位，避免残留在屏幕外。 */
		private void snapHeroSprite( Hero hero ){
			if (hero == null || hero.sprite == null){
				return;
			}
			hero.sprite.point(
					com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap.tileToWorld( hero.pos ) );
		}

		@Override
		public void detach(){
			//任何退出路径（含死亡/换层/失去形态）都清掉绿色标记并把精灵归位，避免残留
			clearPathMarkers( originCell, markedCell );
			restoreHero( target instanceof Hero ? (Hero) target : null );
			snapHeroSprite( target instanceof Hero ? (Hero) target : null );
			super.detach();
		}

		private static final String MARK = "asMark";
		private static final String ORIGIN = "asOrigin";
		private static final String LV = "asLv";
		private static final String DEPTH = "asDepth";
		private static final String STAGE = "asStage";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( MARK, markedCell );
			bundle.put( ORIGIN, originCell );
			bundle.put( LV, lv );
			bundle.put( DEPTH, depth );
			bundle.put( STAGE, stage );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			markedCell = bundle.getInt( MARK );
			originCell = bundle.getInt( ORIGIN );
			lv = bundle.getInt( LV );
			depth = bundle.getInt( DEPTH );
			stage = bundle.getInt( STAGE );
		}
	}

	/**
	 * 南极崩裂斩结算：冰块自 from 向 to **逐渐衍生**（第 i 块延迟 0.1s·i 浮现，浮现后持续 **1.5s** 再碎裂），
	 * 冰块命中当格敌人**立即结算**单体伤害 + `Frost`（冰冻）4 回合；
	 * 命中时已处于冰冻的敌人：伤害 ×2 且走真实伤害通道（无视护甲/格挡，白色飘字），不再附加冰冻。
	 * 自身不移动（用户口径：留在原地）。
	 */
	private static void resolveAntarctic( Hero hero, int from, int to, int lv ){
		if (hero == null || from < 0 || to < 0 || Dungeon.level == null){
			return;
		}
		Ballistica path = new Ballistica( from, to, Ballistica.STOP_TARGET );
		int min = (lv >= 2) ? 40 : 30;
		int max = (lv >= 2) ? 80 : 60;
		java.util.ArrayList<Integer> cells = new java.util.ArrayList<>( path.path );
		int index = 0;
		for (int c : cells){
			if (c < 0 || c >= Dungeon.level.length()){
				continue;
			}
			//① 表现：冰块自起点逐渐衍生（每块延迟 0.1s，浮现后持续 1.5s 破碎）
			spawnFrostShardFx( c, 0.1f * index );
			index++;
			//② 结算：冰块命中该格的敌人
			Char ch = Actor.findChar( c );
			if (ch == null || ch == hero || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY){
				continue;
			}
			boolean frozen = ch.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class ) != null;
			int dmg = Random.NormalIntRange( min, max );
			if (frozen){
				//已冰冻 → 暴击：2 倍伤害，走真实伤害通道（无视护甲/格挡，白色飘字）
				dmg = dmg * 2;
				ch.trueDamageFloat = true;
				try {
					ch.damage( dmg, hero );
				} finally {
					ch.trueDamageFloat = false;
				}
			} else {
				ch.damage( dmg, hero );
				if (ch.isAlive()){
					Buff.prolong( ch, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class, 4f );
				}
			}
		}
	}

	/** 冰块特效投放（纯表现、不占格）：延迟 delay 秒浮现，浮现后持续 1.5s 再碎裂消失。 */
	private static void spawnFrostShardFx( int cell, float delay ){
		//必须走 effectOverFog：普通 effects 层在迷雾之下，会被地板/迷雾遮住看不见
		GameScene.effectOverFog( new FrostShardFx( cell, delay ) );
	}

	/** 清除某一格上的范围标记：把 TargetedCell 的 time 置 0（不再"保持高亮"，立刻开始淡出）。 */
	private static void clearMarker( int cell ){
		if (cell < 0){
			return;
		}
		TargetedCell tc = TargetedCell.cells.get( cell );
		if (tc != null){
			tc.time = 0f;
		}
	}

	/** 空手道精神·给我砸 / 南极崩裂斩：把单位精灵抛出屏幕上方之外（通用：英雄/被抓目标）。 */
	public static void karateLaunchOutOfScreen( Char ch ){
		launchOutOfScreen( ch );
	}

	/** 空手道精神·给我砸 / 南极崩裂斩：精灵自屏幕外落回自身所在格（默认 0.5s）。 */
	public static void karateDropBackInPlace( Char ch ){
		dropBackInPlace( ch, 0.5f, null );
	}

	/** 落地演出：可指定时长；onComplete 在渲染线程执行，只用于表现层与投递调度。 */
	public static void karateDropBackInPlace( Char ch, float duration, Runnable onComplete ){
		dropBackInPlace( ch, duration, onComplete );
	}

	/**
	 * 南极崩裂斩·升空演出（2026-11-20 引擎化）：精灵沿抛物线**真实位移**飞出屏幕上方之外（非"隐形"）。
	 * 由 effects.anim.Timeline / SpriteAnim 驱动，视觉与旧版一致。
	 */
	private static void launchOutOfScreen( final Char ch ){
		if (ch == null || ch.sprite == null || ch.sprite.parent == null){
			return;
		}
		com.shatteredpixel.shatteredpixeldungeon.effects.anim.Timeline.begin()
				.then( com.shatteredpixel.shatteredpixeldungeon.effects.anim.SpriteAnim.liftToSky( ch, 0.6f ) )
				.start( ch.sprite.parent );
	}

	/**
	 * 南极崩裂斩·落地演出（2026-11-20 引擎化）：精灵自屏幕外**真实位移**落回自身所在格。
	 * 本函数可能被 actor 线程调用（技能 Charge.act / 异常兜底），场景对象创建统一
	 * 经 Game.runOnRenderThread 投回渲染线程，消除旧版直加 Tweener 的跨线程竞态。
	 */
	private static void dropBackInPlace( final Char ch, float duration, final Runnable onComplete ){
		if (ch == null){
			if (onComplete != null){
				onComplete.run();
			}
			return;
		}
		com.watabou.noosa.Game.runOnRenderThread( new com.watabou.utils.Callback(){
			@Override
			public void call(){
				//场景已切换/精灵已销毁：跳过视觉，但逻辑回调仍要执行（伤害结算/状态解除）
				if (Game.scene() == null || ch.sprite == null || ch.sprite.parent == null){
					if (onComplete != null){
						onComplete.run();
					}
					return;
				}
				com.shatteredpixel.shatteredpixeldungeon.effects.anim.Timeline.begin()
						.then( com.shatteredpixel.shatteredpixeldungeon.effects.anim.SpriteAnim
								.fallToCell( ch, duration, onComplete ) )
						.start( ch.sprite.parent );
			}
		} );
	}

	/** 清除"起点 → 终点"整条路径（含终点）上的范围标记。 */
	private static void clearPathMarkers( int from, int to ){
		if (Dungeon.level == null || from < 0 || to < 0){
			return;
		}
		Ballistica p = new Ballistica( from, to, Ballistica.STOP_TARGET );
		for (int c : p.path){
			clearMarker( c );
		}
		clearMarker( to );
	}

	/** 南极崩裂斩·冰块特效（纯表现，不阻挡/不占用格子）。 */
	public static class FrostShardFx extends com.watabou.noosa.Image {

		private int cell;
		private float delay;
		/** <0 = 尚未出现；≥0 = 已出现的计时秒数。 */
		private float shown = -1f;

		public FrostShardFx( int cell, float delay ){
			super( Assets.Sprites.ICE_BLOCK );
			com.watabou.noosa.TextureFilm film = new com.watabou.noosa.TextureFilm( texture, 16, 16 );
			frame( film.get( 0 ) );
			point( com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap.tileToWorld( cell ) );
			this.cell = cell;
			this.delay = delay;
			alpha( 0f );
		}

		@Override
		public void update(){
			super.update();
			float dt = com.watabou.noosa.Game.elapsed;
			if (shown < 0f){
				delay -= dt;
				if (delay > 0f){
					return;    //尚未到出现时间
				}
				shown = 0f;
				CellEmitter.get( cell ).burst(
						com.shatteredpixel.shatteredpixeldungeon.effects.particles.SnowParticle.FACTORY, 3 );
				return;
			}
			shown += dt;
			if (shown < 0.15f){
				alpha( Math.min( 1f, shown / 0.15f ) );    //快速浮现
				return;
			}
			if (shown >= 1.5f){
				//碎裂消失
				CellEmitter.get( cell ).burst( Speck.factory( Speck.STAR ), 4 );
				killAndErase();
				return;
			}
			//最后 0.4s 淡出
			alpha( Math.max( 0f, 1f - Math.max( 0f, shown - 1.1f ) / 0.4f ) );
		}
	}

	/**
	 * 决斗场（雪山大脚怪·二阶）：南极崩裂斩落地后，在自身切比雪夫距离 ==4 的一圈空格创造冰块阻挡，
	 * 对 ≤4 范围敌人施加 `Chill` 5 回合；角斗场（该圈围出的内部区域）内自身获得 5%/15% 伤害减免。
	 */
	public static void useDuelArena( Hero hero, int lv ){
		if (hero == null || Dungeon.level == null){
			return;
		}
		int center = hero.pos;
		int radius = 4;
		int len = Dungeon.level.length();
		int entrance = Dungeon.level.entrance();
		int exit = Dungeon.level.exit();
		//① 一圈冰块（切比雪夫距离 == 4 的空格）
		for (int c = 0; c < len; c++){
			if (!Dungeon.level.insideMap( c )){
				continue;
			}
			if (Dungeon.level.distance( center, c ) != radius){
				continue;
			}
			if (!Dungeon.level.passable[c] || Dungeon.level.solid[c]){
				continue;
			}
			if (Actor.findChar( c ) != null || c == entrance || c == exit){
				continue;
			}
			int t = Dungeon.level.map[c];
			if (t == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.ENTRANCE
					|| t == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.ENTRANCE_SP
					|| t == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EXIT
					|| t == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.LOCKED_EXIT){
				continue;
			}
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.IceBlock block =
					new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.IceBlock();
			block.pos = c;
			block.state = block.PASSIVE;
			block.setEmptyContent();    //不携带物品（避免破碎时掉落随机内容）
			GameScene.add( block );
			Dungeon.level.occupyCell( block );
		}
		//② ≤4 范围敌人施加冻伤 5 回合
		for (int c = 0; c < len; c++){
			if (!Dungeon.level.insideMap( c ) || Dungeon.level.distance( center, c ) > radius){
				continue;
			}
			Char ch = Actor.findChar( c );
			if (ch == null || ch == hero || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY){
				continue;
			}
			Buff.prolong( ch, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill.class, 5f );
			MobTalentFuncs.onChillApplied( hero, ch );
		}
		//③ 角斗场状态（圈内自身伤害减免）
		DuelArena arena = Buff.affect( hero, DuelArena.class );
		if (arena != null){
			arena.center = center;
			arena.lv = lv;
			arena.depth = Dungeon.depth;
		}
		GLog.p( "决斗场：一圈冰块升起，圈内敌人被冻伤 5 回合" );
	}

	/** 决斗场状态：记录圆心与档位；英雄在切比雪夫距离 ≤4 的圈内时按档位减伤。 */
	public static class DuelArena extends Buff {

		public int center = -1;
		public int lv = 1;
		public int depth = -1;

		{
			type = buffType.POSITIVE;
		}

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive() || Dungeon.depth != depth || !MobForm.isTransformed( hero )){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		/** 圈内减伤比例（0 = 不在圈内/无效果）。 */
		public float damageReduction( Hero hero ){
			if (hero == null || center < 0 || Dungeon.level == null){
				return 0f;
			}
			if (Dungeon.level.distance( center, hero.pos ) > 4){
				return 0f;
			}
			return (lv >= 2) ? 0.15f : 0.05f;
		}

		private static final String CENTER = "arenaCenter";
		private static final String LV = "arenaLv";
		private static final String DEPTH = "arenaDepth";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( CENTER, center );
			bundle.put( LV, lv );
			bundle.put( DEPTH, depth );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			center = bundle.getInt( CENTER );
			lv = bundle.getInt( LV );
			depth = bundle.getInt( DEPTH );
		}
	}

	// ================================================================================================
	// ==================== 蛇王（2026-10-25 新怪 · 中级池）主动技能 ====================
	// ================================================================================================

	/** 喷射毒牙：选择可见敌人 → 毒雾弹道 → 命中施加中毒 4/6 回合；冷却 8。 */
	public static void useSpitFang( final Hero hero, final int lv ){
		if (hero == null){
			return;
		}
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null){
					return;
				}
				Char target = Actor.findChar( cell );
				if (target == null || target == hero || target.alignment != Char.Alignment.ENEMY || !target.isAlive()){
					GLog.w( "喷射毒牙：需要选择一个可见的敌人" );
					return;
				}
				if (Dungeon.level.heroFOV == null || cell < 0 || cell >= Dungeon.level.heroFOV.length
						|| !Dungeon.level.heroFOV[cell]){
					GLog.w( "喷射毒牙：目标不在视野内" );
					return;
				}
				MobFormTracker.setCooldown( hero, MobTalent.SNAKE_SPIT_FANG, 8 );
				if (hero.sprite != null && hero.sprite.parent != null && target.sprite != null){
					com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile.boltFromChar(
							hero.sprite.parent,
							com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile.POISON,
							hero.sprite, cell,
							new com.watabou.utils.Callback(){
								@Override
								public void call(){
									resolveSpitFang( hero, target, lv );
								}
							} );
				} else {
					resolveSpitFang( hero, target, lv );
				}
				GLog.p( "喷射毒牙：毒雾子弹射向 " + target.name() );
				hero.spendAndNext( Actor.TICK );
			}

			@Override
			public String prompt(){
				return "喷射毒牙：选择一个可见的敌人";
			}
		} );
	}

	private static void resolveSpitFang( Hero hero, Char target, int lv ){
		if (hero == null || target == null || !target.isAlive()){
			return;
		}
		if (!Char.hit( hero, target, true )){
			if (target.sprite != null){
				target.sprite.showStatus( com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.NEUTRAL,
						target.defenseVerb() );
			}
			return;
		}
		Buff.affect( target, Poison.class ).set( (lv >= 2) ? 6f : 4f );
		GLog.p( "喷射毒牙：命中 " + target.name() + "，中毒 " + ((lv >= 2) ? 6 : 4) + " 回合" );
	}

	/** 困惑之眼：选择可见非 BOSS 目标 → 施加 ConfusionEye 3/4 回合；冷却 60。 */
	public static void useConfuseEye( final Hero hero, final int lv ){
		if (hero == null){
			return;
		}
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null){
					return;
				}
				Char target = Actor.findChar( cell );
				if (target == null || target == hero || target.alignment != Char.Alignment.ENEMY || !target.isAlive()){
					GLog.w( "困惑之眼：需要选择一个可见的敌人" );
					return;
				}
				if (Dungeon.level.heroFOV == null || cell < 0 || cell >= Dungeon.level.heroFOV.length
						|| !Dungeon.level.heroFOV[cell]){
					GLog.w( "困惑之眼：目标不在视野内" );
					return;
				}
				if (Char.hasProp( target, Char.Property.BOSS )){
					GLog.w( "困惑之眼：对 BOSS 无效" );
					return;
				}
				int turns = (lv >= 2) ? 4 : 3;
				if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ConfusionEye
						.apply( target, turns ) == null){
					GLog.w( "困惑之眼：目标免疫该效果" );
					return;
				}
				MobFormTracker.setCooldown( hero, MobTalent.SNAKE_CONFUSE_EYE, 60 );
				GLog.p( "困惑之眼：对 " + target.name() + " 施加困惑之眼 " + turns + " 回合" );
				hero.spendAndNext( Actor.TICK );
			}

			@Override
			public String prompt(){
				return "困惑之眼：选择一个可见的非 BOSS 敌人";
			}
		} );
	}

	/** 蜕皮：立刻 +1 级，随后原地禁锢 40/35 回合（DR=0），限 3/4 次；冷却 800。 */
	public static void useMolt( final Hero hero, final int lv ){
		if (hero == null){
			return;
		}
		int used = MobTalentFuncs.moltUses( hero );
		int max = MobTalentFuncs.moltMaxUses( hero );
		if (used >= max){
			GLog.w( "蜕皮：本形态可用次数已耗尽（" + used + "/" + max + "）" );
			return;
		}
		if (hero.lvl >= hero.maxLevel()){
			GLog.w( "蜕皮：已达到等级上限，无法再提升" );
			return;
		}
		int turns = (lv >= 2) ? 35 : 40;
		//正常升级链路：补足到下一级所需经验（会触发升级节点/属性成长）
		int need = Math.max( 0, hero.maxExp() - hero.exp );
		if (need > 0){
			hero.earnExp( need, MobTalent.class );
		}
		MoltPose.apply( hero, turns );
		MobTalentFuncs.onMoltUsed( hero );
		MobFormTracker.setCooldown( hero, MobTalent.SNAKE_MOLT, 800 );
		GLog.p( "蜕皮：你立刻提升了 1 级，但接下来 " + turns + " 回合无法行动且防御为 0" );
		hero.spendAndNext( Actor.TICK );
	}

	// ==================== 夹住（巨钳螃蟹，2026-10-26） ====================

	/**
	 * 巨钳螃蟹·夹住：两步选择——① 与自己相邻的一个非BOSS单位；② 任意可见、可站立、非阻挡地形的地块。
	 * 将该单位直接扔到所选地块（不造成伤害），+2 额外眩晕 1 回合。冷却 20 回合。
	 *
	 * 两步选择的实现说明：CellSelector 在每次 onSelect 返回后都会走 GameScene.ready() 把监听器
	 * 重置为 defaultCellListener，所以在第一步的 onSelect 里直接再调 GameScene.selectCell 会被
	 * 同一帧覆盖；改为 Game.runOnRenderThread 把第二步排到下一帧（此时 ready() 已完成）。
	 */
	public static void useClamp( final Hero hero, final int lv ){
		if (hero == null){
			return;
		}
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null){
					return;	//取消：不消耗
				}
				final Char target = Actor.findChar( cell );
				if (target == null || target == hero || !target.isAlive()
						|| target.alignment != Char.Alignment.ENEMY){
					GLog.w( "夹住：需要选择与自己相邻的一个敌人" );
					return;
				}
				if (Dungeon.level.distance( hero.pos, cell ) > 1){
					GLog.w( "夹住：目标必须与自己相邻" );
					return;
				}
				if (Char.hasProp( target, Char.Property.BOSS )){
					GLog.w( "夹住：对 BOSS 无效" );
					return;
				}
				//第二步：选落点（下一帧再挂监听器，避开 ready() 的监听器重置）
				com.watabou.noosa.Game.runOnRenderThread( new Callback(){
					@Override
					public void call(){
						if (!MobTalentFuncs.isGreatCrab( hero ) || !hero.isAlive() || !target.isAlive()){
							return;
						}
						GameScene.selectCell( new CellSelector.Listener(){
							@Override
							public void onSelect( Integer dest ){
								if (dest == null){
									GLog.i( "夹住：已取消（目标已放下）" );
									return;	//取消：不消耗
								}
								if (!Dungeon.level.insideMap( dest ) || !Dungeon.level.heroFOV[dest]){
									GLog.w( "夹住：需要选择视野内的一个地块" );
									return;
								}
								if (Dungeon.level.solid[dest] || !Dungeon.level.passable[dest]){
									GLog.w( "夹住：不可扔到阻挡地形" );
									return;
								}
								if (Actor.findChar( dest ) != null){
									GLog.w( "夹住：目标落点已被占用" );
									return;
								}
								throwTo( target, dest, (lv >= 2) );
								MobFormTracker.setCooldown( hero, MobTalent.CRAB_CLAMP, 20 );
								GLog.p( "夹住：将 " + target.name() + " 扔了出去"
										+ ((lv >= 2) ? "（眩晕1回合）" : "") );
								hero.spendAndNext( Actor.TICK );
							}

							@Override
							public String prompt(){
								return "夹住：选择要把目标扔到的地块（不可为阻挡地形）";
							}
						} );
					}
				} );
			}

			@Override
			public String prompt(){
				return "夹住：选择与自己相邻的一个非BOSS单位";
			}
		} );
	}

	/** 把单位直接拍到 dest（Pushing 动画 + 落点落地；stun=true 时追加眩晕 1 回合）。 */
	private static void throwTo( final Char target, final int dest, final boolean stun ){
		final int from = target.pos;
		Actor.add( new Pushing( target, from, dest, new Callback(){
			@Override
			public void call(){
				if (!target.isAlive()){
					return;
				}
				target.pos = dest;
				if (target.sprite != null){
					target.sprite.place( dest );
					target.sprite.visible = Dungeon.level.heroFOV[dest];
				}
				Dungeon.level.occupyCell( target );
				com.shatteredpixel.shatteredpixeldungeon.actors.Displacement.notify( target, from, dest );
				if (stun){
					Buff.prolong( target, Paralysis.class, 1f );
				}
				Dungeon.observe();
				GameScene.updateFog();
			}
		} ) );
	}

	// ================================================================================================
	// ==================== 开拓者机器人（2026-11-15 新怪 · 中级池）主动技能 ====================
	// ================================================================================================

	/**
	 * 回收利用：从背包选择一件未装备的防具并销毁，
	 * 获得「该防具最大防御值 ×2/×2.5」点护盾，每层持续25回合、可叠加；无冷却，消耗1回合。
	 */
	public static void useRecycleArmor( final Hero hero, final int lv ){
		if (hero == null || hero.belongings == null){
			return;
		}
		if (!hasRecyclableArmor( hero )){
			GLog.w( "回收利用：背包里没有可回收的防具" );
			return;
		}
		GameScene.show( new com.shatteredpixel.shatteredpixeldungeon.windows.WndBag(
				hero.belongings.backpack,
				new com.shatteredpixel.shatteredpixeldungeon.windows.WndBag.ItemSelector(){
					@Override
					public String textPrompt(){
						return "回收利用：选择一件要销毁的防具（护盾 = 最大防御值 ×"
								+ (lv >= 2 ? "2.5" : "2") + "，持续25回合）";
					}

					@Override
					public boolean itemSelectable( Item item ){
						return item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor
								&& !item.isEquipped( hero );
					}

					@Override
					public void onSelect( Item item ){
						if (!(item instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor)
								|| item.isEquipped( hero )){
							return;
						}
						com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor armor =
								(com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor) item;
						int dr = armor.DRMax();
						int shield = Math.max( 1, Math.round( dr * (lv >= 2 ? 2.5f : 2f) ) );
						String name = armor.name();
						item.detachAll( hero.belongings.backpack );
						Buff.affect( hero, RecycleShield.class ).addLayer( shield );
						GLog.p( "回收利用：销毁 " + name + "，获得 " + shield + " 点护盾（25回合，可叠加）" );
						hero.spendAndNext( Actor.TICK );
					}
				} ) );
	}

	/** 背包（含子背包）里是否有未装备的防具。 */
	private static boolean hasRecyclableArmor( Hero hero ){
		try {
			for (com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag bag : hero.belongings.getBags()){
				for (Item it : bag.items.toArray( new Item[0] )){
					if (it instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor
							&& !it.isEquipped( hero )){
						return true;
					}
				}
			}
		} catch (RuntimeException race){
			return true;
		}
		return false;
	}

	/**
	 * 回收护盾：分层叠加，每层独立 25 回合；护盾值走 ShieldBuff 既有减伤/护盾机制。
	 */
	public static class RecycleShield extends ShieldBuff {

		/** [护盾值, 剩余回合]。 */
		private final java.util.ArrayList<int[]> layers = new java.util.ArrayList<>();

		{
			type = buffType.POSITIVE;
		}

		/** 新增一层护盾（护盾增幅后按实际增加值记录，保证到期扣除与显示一致）。 */
		public void addLayer( int amount ){
			if (amount <= 0){
				return;
			}
			int before = shielding();
			incShield( amount );
			int added = shielding() - before;
			if (added > 0){
				layers.add( new int[]{ added, 25 } );
			}
		}

		@Override
		public boolean act(){
			if (!(target instanceof Hero) || !target.isAlive()
					|| MobForm.currentKind( (Hero) target ) != MobKind.PIONEER_ROBOT){
				detach();
				return true;
			}
			for (java.util.Iterator<int[]> it = layers.iterator(); it.hasNext();){
				int[] layer = it.next();
				if (--layer[1] <= 0){
					//护盾可能已被伤害消耗一部分：到期只扣当前剩余量，避免出现负护盾
					decShield( Math.min( layer[0], Math.max( 0, shielding() ) ) );
					it.remove();
				}
			}
			if (layers.isEmpty() && shielding() <= 0){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.ARMOR;
		}

		@Override
		public void tintIcon( com.watabou.noosa.Image icon ){
			icon.hardlight( 0.5f, 0.72f, 1f );
		}

		@Override
		public String iconTextDisplay(){
			return Integer.toString( shielding() );
		}

		@Override
		public String desc(){
			StringBuilder sb = new StringBuilder( "回收护盾：" ).append( shielding() ).append( " 点" );
			for (int[] layer : layers){
				sb.append( "\n· " ).append( layer[0] ).append( " 点（剩余 " ).append( layer[1] ).append( " 回合）" );
			}
			return sb.toString();
		}

		private static final String LAYERS = "recycleLayers";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			int[] packed = new int[layers.size() * 2];
			for (int i = 0; i < layers.size(); i++){
				packed[i * 2] = layers.get( i )[0];
				packed[i * 2 + 1] = layers.get( i )[1];
			}
			bundle.put( LAYERS, packed );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			layers.clear();
			if (bundle.contains( LAYERS )){
				int[] packed = bundle.getIntArray( LAYERS );
				if (packed != null){
					for (int i = 0; i + 1 < packed.length; i += 2){
						layers.add( new int[]{ packed[i], packed[i + 1] } );
					}
				}
			}
		}
	}

	/**
	 * 支援炸弹：连续标记 2/3 个视野内 8 格空地块；2 回合后逐颗落下，每颗对落点 3×3 造成 15~25 物理。
	 */
	public static void useSupportBomb( final Hero hero, final int lv ){
		final int count = (lv >= 2) ? 3 : 2;
		selectSupportBombCell( hero, lv, count, new java.util.ArrayList<Integer>() );
	}

	private static void selectSupportBombCell( final Hero hero, final int lv, final int count,
			final java.util.ArrayList<Integer> chosen ){
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null){
					for (int c : chosen){
						clearMarker( c );
					}
					if (!chosen.isEmpty()){
						GLog.i( "支援炸弹：已取消标记" );
					}
					return;
				}
				if (!Dungeon.level.insideMap( cell ) || Dungeon.level.heroFOV == null
						|| cell < 0 || cell >= Dungeon.level.heroFOV.length
						|| !Dungeon.level.heroFOV[cell]){
					GLog.w( "支援炸弹：需要选择视野内的地块" );
					return;
				}
				if (Dungeon.level.distance( hero.pos, cell ) > 8){
					GLog.w( "支援炸弹：目标超出 8 格范围" );
					return;
				}
				if (!Dungeon.level.passable[cell] || Dungeon.level.solid[cell]
						|| Actor.findChar( cell ) != null){
					GLog.w( "支援炸弹：需要选择一个空地块" );
					return;
				}
				if (chosen.contains( cell )){
					GLog.w( "支援炸弹：该地块已经标记" );
					return;
				}
				chosen.add( cell );
				GameScene.targetedCell( cell, TargetedCell.COLOR_PLAYER, 2f );
				if (chosen.size() < count){
					//下一帧再挂监听器（同巨钳螃蟹·夹住的两步选择写法）
					com.watabou.noosa.Game.runOnRenderThread( new Callback(){
						@Override
						public void call(){
							if (hero.isAlive() && MobForm.currentKind( hero ) == MobKind.PIONEER_ROBOT){
								selectSupportBombCell( hero, lv, count, chosen );
							}
						}
					} );
					return;
				}
				SupportBombStrike strike = Buff.affect( hero, SupportBombStrike.class );
				strike.cells = new int[chosen.size()];
				for (int i = 0; i < chosen.size(); i++){
					strike.cells[i] = chosen.get( i );
				}
				strike.lv = lv;
				strike.left = 2;
				strike.index = 0;
				strike.depth = Dungeon.depth;
				MobFormTracker.setCooldown( hero, MobTalent.PIONEER_SUPPORT_BOMB, 60 );
				GLog.p( "支援炸弹：已标记 " + chosen.size() + " 个坐标，2 回合后炸弹落下" );
				hero.spendAndNext( Actor.TICK );
			}

			@Override
			public String prompt(){
				return "支援炸弹：标记第 " + (chosen.size() + 1) + " / " + count + " 个空地块（视野内 8 格）";
			}
		} );
	}

	/** 支援炸弹结算：2 回合后逐颗落下。 */
	public static class SupportBombStrike extends Buff {

		public int[] cells = new int[0];
		public int lv = 1;
		/** 剩余延迟回合。 */
		public int left = 2;
		/** 已落下颗数。 */
		public int index = 0;
		public int depth = Dungeon.depth;
		/** 正在下落的炸弹落点；-1 = 没有等待落地的炸弹。 */
		public int pending = -1;

		{
			type = buffType.NEUTRAL;
		}

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive()
					|| MobForm.currentKind( hero ) != MobKind.PIONEER_ROBOT
					|| depth != Dungeon.depth){
				detach();
				return true;
			}
			//上一颗炸弹已播放完下落动画：落地结算
			if (pending >= 0){
				int cell = pending;
				pending = -1;
				resolveSupportBomb( hero, cell );
				if (cells == null || index >= cells.length){
					detach();
					return true;
				}
				spend( 0.15f );
				return true;
			}
			if (left > 0){
				left--;
				spend( TICK );
				return true;
			}
			if (cells == null || index >= cells.length){
				detach();
				return true;
			}
			int cell = cells[index++];
			pending = cell;
			SupportBombFx.show( cell );
			//等待炸弹真正落下再结算伤害（真实时长约 0.34s，与特效一致）
			spend( 0.35f );
			return true;
		}

		private void resolveSupportBomb( Hero hero, int cell ){
			if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()){
				return;
			}
			com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter.get( cell ).burst(
					com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle.FACTORY, 20 );
			com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter.get( cell ).start(
					com.shatteredpixel.shatteredpixeldungeon.effects.Speck.factory(
							com.shatteredpixel.shatteredpixeldungeon.effects.Speck.SMOKE ), 0.05f, 6 );
			Sample.INSTANCE.play( Assets.Sounds.BLAST );
			PixelScene.shake( 2, 0.3f );
			for (int c : areaCells( cell, 1 )){
				Char ch = Actor.findChar( c );
				if (ch == null || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY){
					continue;
				}
				int dmg = Random.NormalIntRange( 15, 25 );
				dmg = Math.max( 1, dmg - ch.drRoll() );
				ch.damageFromPhysicalAttack( dmg, hero );
				if (ch.sprite != null){
					ch.sprite.flash();
				}
			}
		}

		private static final String CELLS = "supportBombCells";
		private static final String LV = "supportBombLv";
		private static final String LEFT = "supportBombLeft";
		private static final String INDEX = "supportBombIndex";
		private static final String DEPTH = "supportBombDepth";
		private static final String PENDING = "supportBombPending";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( CELLS, cells );
			bundle.put( LV, lv );
			bundle.put( LEFT, left );
			bundle.put( INDEX, index );
			bundle.put( DEPTH, depth );
			bundle.put( PENDING, pending );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			cells = bundle.contains( CELLS ) ? bundle.getIntArray( CELLS ) : new int[0];
			lv = bundle.getInt( LV );
			left = bundle.getInt( LEFT );
			index = bundle.getInt( INDEX );
			depth = bundle.getInt( DEPTH );
			pending = bundle.contains( PENDING ) ? bundle.getInt( PENDING ) : -1;
		}
	}

	/**
	 * 立体屏蔽场：以自身为中心、半径3的圆形领域（2026-11-16 玩家口径，由半圆改全圆）；
	 * 领域内玩家阵营单位受到远程弹道伤害时优先扣领域护盾池（60/80），至多20回合；冷却100。
	 */
	public static void useDomeShield( final Hero hero, final int lv ){
		if (hero == null){
			return;
		}
		if (hero.buff( PioneerShieldField.class ) != null){
			GLog.w( "立体屏蔽场：领域已存在" );
			return;
		}

		PioneerShieldField field = Buff.affect( hero, PioneerShieldField.class );
		field.center = hero.pos;
		field.maxPool = (lv >= 2) ? 80 : 60;
		field.pool = field.maxPool;
		field.left = 20;
		field.depth = Dungeon.depth;
		field.refreshVisual();
		MobFormTracker.setCooldown( hero, MobTalent.PIONEER_DOME_SHIELD, 100 );
		GLog.p( "立体屏蔽场：半径3圆形护盾展开（耐久 " + field.maxPool + "，至多20回合）" );
		hero.spendAndNext( Actor.TICK );
	}

	/** 立体屏蔽场领域（挂英雄；不占格、不阻挡移动，只拦截远程弹道）。 */
	public static class PioneerShieldField extends Buff {

		public int center = -1;
		/** 旧版半圆方向字段：仅为兼容旧存档保留，当前圆形领域不再使用。 */
		public int dirX = 0;
		public int dirY = -1;
		public int maxPool = 60;
		public int pool = 60;
		public int left = 20;
		public int depth = Dungeon.depth;

		private PioneerBarrierFx fx;

		{
			type = buffType.POSITIVE;
		}

		/** 该格是否在领域圆形内（半径3，欧氏距离）。 */
		public boolean contains( int cell ){
			if (Dungeon.level == null || center < 0
					|| cell < 0 || cell >= Dungeon.level.length()){
				return false;
			}
			int w = Dungeon.level.width();
			int dx = (cell % w) - (center % w);
			int dy = (cell / w) - (center / w);
			return dx * dx + dy * dy <= 12;
		}

		/** 吸收远程弹道伤害，返回剩余伤害。 */
		public int absorb( int dmg ){
			int take = Math.min( pool, dmg );
			pool -= take;
			return dmg - take;
		}

		@Override
		public boolean act(){
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive()
					|| MobForm.currentKind( hero ) != MobKind.PIONEER_ROBOT
					|| depth != Dungeon.depth || --left <= 0){
				detach();
				return true;
			}
			refreshVisual();
			spend( TICK );
			return true;
		}

		/** 确保圆形光幕存在（渲染线程创建，避免在 Actor 线程触碰场景组件）。 */
		public void refreshVisual(){
			if (Dungeon.level == null || center < 0){
				return;
			}
			final int c = center;
			com.watabou.noosa.Game.runOnRenderThread( new Callback(){
				@Override
				public void call(){
					if (fx == null || fx.parent == null){
						PioneerBarrierFx created = PioneerBarrierFx.show( c );
						//场景尚未就绪时 show 不会挂到 floorEffects，丢弃即可，下次 act 再建
						if (created != null && created.parent != null){
							fx = created;
						}
					}
				}
			} );
		}

		@Override
		public void detach(){
			final PioneerBarrierFx old = fx;
			fx = null;
			if (old != null){
				com.watabou.noosa.Game.runOnRenderThread( new Callback(){
					@Override
					public void call(){
						old.putOut();
					}
				} );
			}
			super.detach();
		}

		@Override
		public int icon(){
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.ARMOR;
		}

		@Override
		public String iconTextDisplay(){
			return Integer.toString( pool );
		}

		@Override
		public String desc(){
			return "立体屏蔽场：半径3圆形领域内的友军抵挡远程弹道伤害。\n剩余耐久：" + pool + "/" + maxPool
					+ "\n剩余回合：" + left;
		}

		private static final String CENTER = "domeCenter";
		private static final String DIRX = "domeDirX";
		private static final String DIRY = "domeDirY";
		private static final String MAXPOOL = "domeMaxPool";
		private static final String POOL = "domePool";
		private static final String LEFT = "domeLeft";
		private static final String DEPTH = "domeDepth";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( CENTER, center );
			bundle.put( DIRX, dirX );
			bundle.put( DIRY, dirY );
			bundle.put( MAXPOOL, maxPool );
			bundle.put( POOL, pool );
			bundle.put( LEFT, left );
			bundle.put( DEPTH, depth );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			center = bundle.contains( CENTER ) ? bundle.getInt( CENTER ) : -1;
			dirX = bundle.getInt( DIRX );
			dirY = bundle.getInt( DIRY );
			maxPool = bundle.getInt( MAXPOOL );
			pool = bundle.getInt( POOL );
			left = bundle.getInt( LEFT );
			depth = bundle.getInt( DEPTH );
		}
	}

	/** Char.damage 钩子：领域内玩家阵营单位受到远程弹道伤害时，由屏蔽场护盾池优先吸收。 */
	public static int pioneerDomeAbsorb( Char target, int dmg, Object src ){
		if (target == null || dmg <= 0 || Dungeon.hero == null){
			return dmg;
		}
		PioneerShieldField field = Dungeon.hero.buff( PioneerShieldField.class );
		if (field == null || field.pool <= 0){
			return dmg;
		}
		if (target.alignment != Char.Alignment.ALLY || !field.contains( target.pos )){
			return dmg;
		}
		if (!MobFormHooks.isRangedProjectile( src, target )){
			return dmg;
		}
		int leftover = field.absorb( dmg );
		int absorbed = dmg - leftover;
		if (absorbed > 0 && target.sprite != null){
			target.sprite.showStatus( CharSprite.NEUTRAL, "格挡" );
			target.sprite.flash();
		}
		if (field.pool <= 0){
			GLog.i( "立体屏蔽场：护盾已破碎" );
			field.detach();
		}
		return leftover;
	}

	/** 开路先锋：摧毁相邻1格墙壁（边界墙/特殊房/密室墙不可摧毁）；冷却50/35。 */
	public static void usePathfinder( final Hero hero, final int lv ){
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null){
					return;
				}
				if (!Dungeon.level.insideMap( cell )
						|| Dungeon.level.distance( hero.pos, cell ) > 1){
					GLog.w( "开路先锋：需要选择相邻1格的墙壁" );
					return;
				}
				int terrain = Dungeon.level.map[cell];
				if (terrain != com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WALL
						&& terrain != com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WALL_DECO){
					GLog.w( "开路先锋：该格不是墙壁" );
					return;
				}
				if (isBoundaryWall( cell )){
					GLog.w( "开路先锋：无法摧毁边界墙" );
					return;
				}
				if (isEventRoomWall( cell )){
					GLog.w( "开路先锋：无法摧毁事件房的墙" );
					return;
				}
				com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(
						cell, com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.EMPTY );
				Dungeon.level.updateCellFlags( cell );
				GameScene.updateMap( cell );
				Dungeon.observe();
				GameScene.updateFog();
				MobFormTracker.setCooldown( hero, MobTalent.PIONEER_PATHFINDER, (lv >= 2) ? 35 : 50 );
				GLog.p( "开路先锋：墙壁被摧毁" );
				hero.spendAndNext( Actor.TICK );
			}

			@Override
			public String prompt(){
				return "开路先锋：选择相邻1格要摧毁的墙壁";
			}
		} );
	}

	/** 吸血蝙蝠·超音速飞行：移速 ×3/×3.5，3/4回合；结束后移速×0.5，5回合；冷却60。 */
	public static void useSupersonicFlight( final Hero hero, final int lv ){
		if (hero == null){
			return;
		}
		if (hero.buff( MobTalentFuncs.VampireSupersonic.class ) != null){
			GLog.w( "超音速飞行：效果仍在持续中" );
			return;
		}
		MobTalentFuncs.VampireSupersonic buff = Buff.affect( hero,
				MobTalentFuncs.VampireSupersonic.class, (lv >= 2) ? 4f : 3f );
		buff.lv = lv;
		MobFormTracker.setCooldown( hero, MobTalent.VAMPIRE_SUPERSONIC, 60 );
		GLog.p( "超音速飞行：移速 +" + ((lv >= 2) ? "250%" : "200%") + "，持续 "
				+ ((lv >= 2) ? 4 : 3) + " 回合（结束后移速 -50% 持续5回合）" );
		hero.spendAndNext( Actor.TICK );
	}

	/** 吸血蝙蝠·蝙蝠支援：相邻8格召唤2只继承属性的蝙蝠，持续20/30；冷却在持续结束后开始。 */
	public static void useVampireBatSupport( final Hero hero, final int lv ){
		if (hero == null){
			return;
		}
		if (MobFormTracker.summonTimer( hero, MobTalent.VAMPIRE_BAT_SUPPORT ) > 0){
			GLog.w( "蝙蝠支援：召唤仍在持续中" );
			return;
		}
		int cd = MobFormTracker.cooldownOf( hero, MobTalent.VAMPIRE_BAT_SUPPORT );
		if (cd > 0){
			GLog.w( "蝙蝠支援：冷却中（剩余 " + cd + " 回合）" );
			return;
		}
		java.util.ArrayList<Integer> spawnPoints = new java.util.ArrayList<>();
		for (int n : PathFinder.NEIGHBOURS8){
			int p = hero.pos + n;
			if (Dungeon.level.insideMap( p ) && Actor.findChar( p ) == null
					&& Dungeon.level.passable[p] && !Dungeon.level.solid[p] && !Dungeon.level.avoid[p]){
				spawnPoints.add( p );
			}
		}
		if (spawnPoints.isEmpty()){
			GLog.w( "蝙蝠支援：相邻8格内没有可召唤的空格" );
			return;
		}
		int summoned = 0;
		while (summoned < 2 && !spawnPoints.isEmpty()){
			int index = Random.index( spawnPoints );
			MobAllyVampireBat bat = new MobAllyVampireBat();
			bat.applyScaling( hero, lv );
			bat.state = bat.HUNTING;
			Buff.affect( bat, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge.AscensionBuffBlocker.class );
			GameScene.add( bat );
			com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation
					.appear( bat, spawnPoints.get( index ) );
			spawnPoints.remove( index );
			summoned++;
		}
		MobFormTracker.setSummonTimer( hero, MobTalent.VAMPIRE_BAT_SUPPORT, (lv >= 2) ? 30 : 20 );
		GLog.p( "蝙蝠支援：召唤了 " + summoned + " 只吸血蝙蝠（持续 "
				+ ((lv >= 2) ? 30 : 20) + " 回合）" );
		hero.spendAndNext( Actor.TICK );
	}

	/** 吸血蝙蝠·音速攻击：攻速 ×2/×3，3回合；1范围友军获得50%效果；结束后自身攻速下降6回合；冷却60。 */
	public static void useSonicAttack( final Hero hero, final int lv ){
		if (hero == null){
			return;
		}
		MobTalentFuncs.VampireSonicAttack buff = Buff.affect( hero,
				MobTalentFuncs.VampireSonicAttack.class, 3f );
		buff.lv = lv;

		float allyMult = (lv >= 2) ? 2f : 1.5f;
		int affected = 0;
		for (Char ch : Actor.chars()){
			if (ch == null || ch == hero || !ch.isAlive()
					|| ch.alignment != Char.Alignment.ALLY
					|| Dungeon.level.distance( hero.pos, ch.pos ) > 1){
				continue;
			}
			MobTalentFuncs.VampireSonicAlly ally = Buff.affect( ch,
					MobTalentFuncs.VampireSonicAlly.class, 3f );
			ally.mult = allyMult;
			affected++;
		}
		MobFormTracker.setCooldown( hero, MobTalent.VAMPIRE_SONIC_ATTACK, 60 );
		GLog.p( "音速攻击：自身攻速 +" + ((lv >= 2) ? "200%" : "100%") + " 3回合"
				+ (affected > 0 ? "，" + affected + " 名友军获得50%效果" : "")
				+ "（结束后自身攻速下降6回合）" );
		hero.spendAndNext( Actor.TICK );
	}

	/** 地图边界墙（最外圈或四邻有出界格）。 */
	private static boolean isBoundaryWall( int cell ){
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int x = cell % w;
		int y = cell / w;
		if (x <= 0 || y <= 0 || x >= w - 1 || y >= h - 1){
			return true;
		}
		for (int n : PathFinder.NEIGHBOURS4){
			if (!Dungeon.level.insideMap( cell + n )){
				return true;
			}
		}
		return false;
	}

	/** 事件房（特殊房/密室）内的墙。 */
	private static boolean isEventRoomWall( int cell ){
		if (!(Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel)){
			return false;
		}
		int w = Dungeon.level.width();
		com.watabou.utils.Point p = new com.watabou.utils.Point( cell % w, cell / w );
		for (com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room r
				: ((com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel) Dungeon.level).rooms()){
			if (r.inside( p )
					&& (r instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SpecialRoom
						|| r instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.SecretRoom)){
				return true;
			}
		}
		return false;
	}

	// ================================================================================================
	// ==================== 蕴魔机器人（2026-12-01 新怪 · 中级池）主动技能 ====================
	// ================================================================================================

	/** 轰击：标记视野内 3×3 区域，下回合落下激光爆炸（3~10 / 4~12 + 法伤）；冷却 60。 */
	public static void useRobotBombard( final Hero hero, final int lv ){
		if (hero == null){
			return;
		}
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null){
					return;
				}
				if (cell < 0 || cell >= Dungeon.level.length() || !Dungeon.level.heroFOV[cell]){
					GLog.w( "轰击：只能标记视野内区域" );
					return;
				}
				MobFormTracker.setCooldown( hero, MobTalent.ROBOT_BOMBARD, 60 );
				MobTalentFuncs.RobotBombardTracker tracker =
						Buff.affect( hero, MobTalentFuncs.RobotBombardTracker.class );
				tracker.setup( lv, cell );
				GLog.p( "轰击：标记完成，下回合落下激光爆炸" );
				hero.spendAndNext( Actor.TICK );
			}

			@Override
			public String prompt(){
				return "轰击：选择3×3标记区域中心";
			}
		} );
	}

	/** 魔法汲取：选择 6 格内可见单位 → 1 点魔法伤害 + 沉默 6/8 回合 + 自身法伤 1~3/1~5；冷却 60/50。 */
	public static void useMagicDrain( final Hero hero, final int lv ){
		if (hero == null){
			return;
		}
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null){
					return;
				}
				Char target = Actor.findChar( cell );
				if (target == null || target == hero || !target.isAlive()
						|| target.alignment != Char.Alignment.ENEMY){
					GLog.w( "魔法汲取：需要选择一个可见的敌人" );
					return;
				}
				if (Dungeon.level.heroFOV == null || cell < 0 || cell >= Dungeon.level.heroFOV.length
						|| !Dungeon.level.heroFOV[cell]){
					GLog.w( "魔法汲取：目标不在视野内" );
					return;
				}
				if (Dungeon.level.distance( hero.pos, cell ) > 6){
					GLog.w( "魔法汲取：目标超出 6 格范围" );
					return;
				}
				MobFormTracker.setCooldown( hero, MobTalent.ROBOT_MAGIC_DRAIN, (lv >= 2) ? 50 : 60 );

				target.damage( 1, new com.shatteredpixel.shatteredpixeldungeon.actors.legend
						.LegendTalentFuncs.LegendMagic() );
				int silence = (lv >= 2) ? 8 : 6;
				//BOSS 免疫沉默（玩家口径 2026-12-01）：主 BOSS / 次级BOSS 一律不挂沉默
				boolean boss = MobTalentFuncs.isBossLike( target );
				if (!boss && target.isAlive()){
					Buff.affect( target, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.class,
							(float)silence );
				}

				int gain = Random.NormalIntRange( 1, (lv >= 2) ? 5 : 3 );
				MobFormTracker.addRobotMagicPower( hero, gain );
				if (hero.sprite != null && target.sprite != null){
					com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile.boltFromChar(
							hero.sprite.parent,
							com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile.SHADOW,
							hero.sprite, target.pos, null );
				}
				GLog.p( "魔法汲取：对 " + target.name() + " 造成 1 点魔法伤害"
						+ (boss ? "（BOSS免疫沉默）" : "并沉默 " + silence + " 回合")
						+ "；自身法伤 +" + gain );
				hero.spendAndNext( Actor.TICK );
			}

			@Override
			public String prompt(){
				return "魔法汲取：选择一个6格内的可见敌人";
			}
		} );
	}

	// ================================================================================================
	// ==================== 矿洞蜘蛛（2026-12-01 新怪 · 中级池）主动技能 ====================
	// ================================================================================================

	/** 吐丝：选择 8 格内可见格 → 弹道 → 3×3 蜘蛛网 + 禁锢 3 回合；冷却 120/100。 */
	public static void useSpiderSpit( final Hero hero, final int lv ){
		if (hero == null){
			return;
		}
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null){
					return;
				}
				if (cell < 0 || cell >= Dungeon.level.length() || !Dungeon.level.heroFOV[cell]){
					GLog.w( "吐丝：只能选择视野内范围格" );
					return;
				}
				if (Dungeon.level.distance( hero.pos, cell ) > 8){
					GLog.w( "吐丝：目标超出 8 格范围" );
					return;
				}
				Ballistica b = new Ballistica( hero.pos, cell,
						Ballistica.PROJECTILE | Ballistica.IGNORE_SOFT_SOLID );
				int landing = b.collisionPos;
				if (landing < 0 || landing >= Dungeon.level.length() || Dungeon.level.solid[landing]
						|| Dungeon.level.pit[landing]
						|| Dungeon.level.map[landing] == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.CHASM){
					GLog.w( "吐丝：该位置无法落网" );
					return;
				}
				//吐丝弹道视作弹道飞行物：路径上被单位挡下即被摧毁（盾牌/阻挡单位）
				Char blocker = Actor.findChar( landing );
				if (blocker != null && blocker != hero
						&& (landing != cell || blocker.alignment != Char.Alignment.ENEMY)){
					if (blocker != hero){
						GLog.w( "吐丝：蛛丝被 " + blocker.name() + " 挡下并摧毁" );
						MobFormTracker.setCooldown( hero, MobTalent.SPIDER_SPIT, (lv >= 2) ? 100 : 120 );
						hero.spendAndNext( Actor.TICK );
						return;
					}
				}

				int webTurns = (lv >= 2) ? 6 : 4;
				MobFormTracker.setCooldown( hero, MobTalent.SPIDER_SPIT, (lv >= 2) ? 100 : 120 );
				final int center = landing;
				if (hero.sprite != null && hero.sprite.parent != null){
					com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile.boltFromChar(
							hero.sprite.parent,
							com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile.FOLIAGE,
							hero.sprite, center, new Callback(){
								@Override
								public void call(){
									resolveSpiderSpit( hero, center, webTurns );
								}
							} );
				} else {
					resolveSpiderSpit( hero, center, webTurns );
				}
				GLog.p( "吐丝：蛛丝飞向目标，落点生成 3×3 蜘蛛网" );
				hero.spendAndNext( Actor.TICK );
			}

			@Override
			public String prompt(){
				return "吐丝：选择8格内的可见范围格";
			}
		} );
	}

	/** 吐丝落点结算：3×3 铺网 + 禁锢敌人 3 回合。 */
	private static void resolveSpiderSpit( Hero hero, int center, int webTurns ){
		if (hero == null || !hero.isAlive() || Dungeon.level == null
				|| center < 0 || center >= Dungeon.level.length()){
			return;
		}
		int w = Dungeon.level.width();
		int cx = center % w;
		int cy = center / w;
		ArrayList<Integer> cells = new ArrayList<>();
		for (int dy = -1; dy <= 1; dy++){
			for (int dx = -1; dx <= 1; dx++){
				int x = cx + dx;
				int y = cy + dy;
				if (x < 0 || y < 0 || x >= w || y >= Dungeon.level.height()){
					continue;
				}
				int c = x + y * w;
				if (Dungeon.level.solid[c] || Dungeon.level.pit[c]
						|| Dungeon.level.map[c] == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.CHASM){
					continue;
				}
				GameScene.add( com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.seed(
						c, webTurns, com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Web.class ) );
				MobFormTracker.addSpiderWeb( hero, c, webTurns );
				cells.add( c );
			}
		}
		for (Char ch : Actor.chars()){
			if (ch == null || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY
					|| !cells.contains( ch.pos )){
				continue;
			}
			Buff.prolong( ch, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class, 3f );
			MobTalentFuncs.onCharEnteredSpiderWeb( ch, ch.pos );
		}
		try {
			com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter.get( center )
					.burst( com.shatteredpixel.shatteredpixeldungeon.effects.particles.WebParticle.FACTORY, 8 );
		} catch (Throwable ignored){
		}
	}

	/** 蜘网铺路：选择 7 格内可见格 → 沿途铺网（含悬崖）→ 桥上敌人 -50% 移速；持续 10/15。 */
	public static void useSpiderWebPath( final Hero hero, final int lv ){		if (hero == null){
			return;
		}
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null){
					return;
				}
				if (cell < 0 || cell >= Dungeon.level.length() || !Dungeon.level.heroFOV[cell]){
					GLog.w( "蜘网铺路：只能选择视野内范围格" );
					return;
				}
				if (Dungeon.level.distance( hero.pos, cell ) > 7){
					GLog.w( "蜘网铺路：目标超出 7 格范围" );
					return;
				}
				int turns = (lv >= 2) ? 15 : 10;
				Ballistica b = new Ballistica( hero.pos, cell, Ballistica.WONT_STOP );
				ArrayList<Integer> path = new ArrayList<>();
				for (int c : b.path){
					if (c == hero.pos || c < 0 || c >= Dungeon.level.length()){
						continue;
					}
					if (Dungeon.level.solid[c]){
						continue;
					}
					//允许悬崖（CHASM / pit）：其余必须可通行
					boolean chasm = Dungeon.level.map[c] == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.CHASM
							|| Dungeon.level.pit[c];
					if (!Dungeon.level.passable[c] && !chasm){
						continue;
					}
					path.add( c );
				}
				if (path.isEmpty()){
					GLog.w( "蜘网铺路：路径上没有可铺网的位置" );
					return;
				}
				MobFormTracker.setCooldown( hero, MobTalent.SPIDER_WEB_PATH, 152 );
				for (int c : path){
					GameScene.add( com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.seed(
							c, turns, com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Web.class ) );
					MobFormTracker.addSpiderWeb( hero, c, turns );
				}
				MobFormTracker.startSpiderBridge( hero, path, turns );
				for (Char ch : Actor.chars()){
					if (ch == null || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY
							|| !path.contains( ch.pos )){
						continue;
					}
					MobTalentFuncs.onCharEnteredSpiderWeb( ch, ch.pos );
				}
				GLog.p( "蜘网铺路：沿途生成蜘蛛网，持续 " + turns + " 回合" );
				hero.spendAndNext( Actor.TICK );
			}

			@Override
			public String prompt(){
				return "蜘网铺路：选择7范围内的可见格";
			}
		} );
	}

	/**
	 * 探囊取物：连续选择 A、B 两个可见格，召唤双向传送门；持续 4/6 回合，冷却 120/100。
	 * 进入 A/B 的非 BOSS 单位（含飞行）与物品/宝箱会传送到另一端；任意传送后两门冷却 2 回合（变淡）。
	 */
	public static void useRobotPortal( final Hero hero, final int lv ){
		if (hero == null){
			return;
		}
		GameScene.selectCell( new CellSelector.Listener(){

			private int first = -1;

			@Override
			public void onSelect( Integer cell ){
				if (cell == null){
					return;
				}
				if (cell < 0 || cell >= Dungeon.level.length() || !Dungeon.level.heroFOV[cell]){
					GLog.w( "探囊取物：只能选择视野内的位置" );
					return;
				}
				if (!Dungeon.level.passable[cell] || Dungeon.level.solid[cell]
						|| Dungeon.level.map[cell] == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.CHASM){
					GLog.w( "探囊取物：该位置无法放置传送门" );
					return;
				}
				if (first < 0){
					first = cell;
					reselectNextFrame( this );
					return;
				}
				if (cell == first){
					GLog.w( "探囊取物：B 地点不能与 A 地点相同" );
					reselectNextFrame( this );
					return;
				}

				MobFormTracker.setCooldown( hero, MobTalent.ROBOT_PORTAL, (lv >= 2) ? 100 : 120 );
				MobTalentFuncs.RobotPortalTracker tracker =
						Buff.affect( hero, MobTalentFuncs.RobotPortalTracker.class, (lv >= 2) ? 6f : 4f );
				tracker.setup( first, cell );
				GLog.p( "探囊取物：两个传送门已开启，持续 " + ((lv >= 2) ? 6 : 4) + " 回合" );
				hero.spendAndNext( Actor.TICK );
			}

			@Override
			public String prompt(){
				return first < 0 ? "探囊取物：选择A地点" : "探囊取物：选择B地点";
			}
		} );
	}

	/**
	 * 二段选格续接：CellSelector.select 在 onSelect 返回后会立刻调用 GameScene.ready()，
	 * 把监听器重置为默认走格；若在 onSelect 里直接再调 selectCell，会被同一次 ready() 覆盖。
	 * 因此第二段（探囊取物 A→B）必须延后一帧再发起。
	 */
	private static void reselectNextFrame( final CellSelector.Listener listener ){
		if (listener == null){
			return;
		}
		Game.runOnRenderThread( new Callback(){
			@Override
			public void call(){
				if (Dungeon.hero != null && Dungeon.hero.isAlive() && Dungeon.level != null){
					GameScene.selectCell( listener );
				}
			}
		} );
	}

	// ==================== 普奇 / 天堂制造（2026-12-19 高阶成就解锁） ====================

	public static void usePucciGravity( final Hero hero, final int lv ){
		if (hero == null || Dungeon.level == null) return;
		if (hero.buff( MobPucciFuncs.PucciGravityCooldown.class ) != null){
			GLog.w( "重力操控冷却中（剩余 " + (int)Math.ceil( hero.buff( MobPucciFuncs.PucciGravityCooldown.class ).visualcooldown() ) + " 回合）" );
			return;
		}
		final MobPucciFuncs.PucciGravityHold hold = hero.buff( MobPucciFuncs.PucciGravityHold.class );
		if (hold != null && hold.isHoldingExternal()){
			GameScene.selectCell( new CellSelector.Listener(){
				@Override
				public void onSelect( Integer cell ){
					if (cell == null || !Dungeon.level.insideMap( cell ) || !Dungeon.level.heroFOV[cell]){
						return;
					}
					hold.releaseAt( hero, cell );
					hero.spendAndNext( Actor.TICK );
				}
				@Override public String prompt(){ return "选择重力投掷目标格（视野内）"; }
			} );
			return;
		}
		if (hold != null && hold.isSelfFlying()){
			GLog.w( "你正处于重力浮空状态中。" );
			return;
		}
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null || !Dungeon.level.insideMap( cell ) || !Dungeon.level.heroFOV[cell]){
					return;
				}
				if (cell == hero.pos){
					Buff.affect( hero, MobPucciFuncs.PucciGravityHold.class ).beginSelf( hero );
					hero.spendAndNext( Actor.TICK );
					return;
				}
				Char ch = Actor.findChar( cell );
				if (ch != null){
					if (MobPucciFuncs.isBlockingDoorGuard( ch )){
						GLog.w( "无法操控正在堵门的监狱守卫。" );
						return;
					}
					if (!MobPucciFuncs.canLiftChar( hero, ch )){
						GLog.w( "该单位免疫控制或为 BOSS，无法被重力操控。" );
						return;
					}
					Buff.affect( hero, MobPucciFuncs.PucciGravityHold.class ).beginUnit( hero, ch );
					hero.spendAndNext( Actor.TICK );
					return;
				}
				if (MobPucciFuncs.canLiftTerrain( Dungeon.level, cell )){
					Buff.affect( hero, MobPucciFuncs.PucciGravityHold.class ).beginDeco( hero, cell );
					hero.spendAndNext( Actor.TICK );
					return;
				}
				GLog.w( "此处没有可抓取的单位或可移动装饰物。" );
			}
			@Override public String prompt(){ return "选择要抬起的非BOSS单位、装饰物或自身"; }
		} );
	}

	public static void usePucciWeightRev( final Hero hero, final int lv ){
		if (hero == null) return;
		if (hero.buff( MobPucciFuncs.WeightReversalCooldown.class ) != null){
			GLog.w( "重量反转冷却中（剩余 " + (int)Math.ceil( hero.buff( MobPucciFuncs.WeightReversalCooldown.class ).visualcooldown() ) + " 回合）" );
			return;
		}
		int dur = MobPucciFuncs.weightRevDuration( hero );
		int cd = MobPucciFuncs.weightRevCooldown( hero );
		Buff.prolong( hero, MobPucciFuncs.WeightReversalBuff.class, dur );
		Buff.affect( hero, MobPucciFuncs.WeightReversalCooldown.class, cd );
		if (hero.sprite != null){
			hero.sprite.showStatus( CharSprite.POSITIVE, "重量反转" );
		}
		GLog.p( "术式反转：重量反转生效 " + dur + " 回合，所有弹道攻击将作用于攻击者自身（陨石除外）！" );
		hero.spendAndNext( Actor.TICK );
	}

	public static void usePucciMeteor( final Hero hero, final int lv ){
		if (hero == null || Dungeon.level == null) return;
		if (hero.buff( MobPucciFuncs.PucciMeteorCooldown.class ) != null){
			GLog.w( "陨石坠冷却中（剩余 " + (int)Math.ceil( hero.buff( MobPucciFuncs.PucciMeteorCooldown.class ).visualcooldown() ) + " 回合）" );
			return;
		}
		if (hero.buff( MobPucciFuncs.PucciMeteorBuff.class ) != null){
			GLog.w( "已有一颗陨石正在蓄势坠落！" );
			return;
		}
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null || !Dungeon.level.insideMap( cell ) || !Dungeon.level.heroFOV[cell]){
					return;
				}
				MobPucciFuncs.PucciMeteorBuff mb = Buff.affect( hero, MobPucciFuncs.PucciMeteorBuff.class );
				mb.start( cell );
				GLog.w( "陨石坠：已标记 3×3 区域，下回合扩大至 7×7，再下回合坠落！" );
				hero.spendAndNext( Actor.TICK );
			}
			@Override public String prompt(){ return "选择陨石坠落目标格（视野内）"; }
		} );
	}
}

