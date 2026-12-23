/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom mob: 神秘人（MysteriousAssassin）——通用传奇天赋「神秘人的宝藏」的刺客。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.PoisonParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MysteriousAssassinSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * 神秘人（刺客组织成员）：
 * - 属性随楼层成长（HP/攻击/防御/经验均由 Dungeon.depth 折算）
 * - 携带 1 瓶一次性药水：50% 毒药水（远距离投掷使敌人中毒）/ 50% 治疗药水（为受伤的同类投掷）
 * - 7 层后获得飞镖远程攻击（弹药 = 3 + 楼层×0.2，伤害≈近战×125%），弹药用尽转近战
 * - 掉落：30% 金币 10~50；10% 随机 1~2 阶武器/投掷武器
 */
public class MysteriousAssassin extends Mob {

	@Override
	public void advanceChessOpening(int turns) {
		chessPotionCd = Math.max(0, chessPotionCd - turns);
	}

	private static final int POTION_POISON = 1;
	private static final int POTION_HEAL   = 2;

	private int potionType = 0;
	private boolean potionUsed = false;
	private int ammo = 0;

	// ==================== 棋局常量与状态（2026-12-11） ====================
	public static final int CHESS_RANGE = 4;
	public static final int CHESS_POTION_CD = 8;
	public static final int CHESS_HEAL_TURNS = 3;

	private int chessPotionCd = CHESS_POTION_CD;

	public int chessPotionCooldownRemaining() {
		return Math.max( 0, chessPotionCd );
	}

	public static int chessHealTotal( int star ) {
		return star >= 3 ? 35 : star == 2 ? 25 : 15;
	}

	public static int chessPoisonTurns( int star ) {
		return star >= 3 ? 10 : star == 2 ? 8 : 5;
	}

	@Override
	public void makeChessUnit( com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit ) {
		super.makeChessUnit( unit );
		if (unit != null) {
			chessPotionCd = CHESS_POTION_CD;
			potionUsed = true;
			ammo = 0;
		}
	}

	{
		spriteClass = MysteriousAssassinSprite.class;

		int depth = Dungeon.depth;
		HP = HT = 15 + depth * 2;
		defenseSkill = 8;
		EXP = 8 + (int)(depth * 0.6f);
		maxLvl = 30;

		potionType = Random.Int( 2 ) == 0 ? POTION_POISON : POTION_HEAL;
		if (depth >= 7){
			ammo = 3 + (int)(depth * 0.2f);
		}
	}

	@Override
	public int damageRoll() {
		if (chessUnit != null) {
			return Random.NormalIntRange( chessUnit.attackMin, chessUnit.attackMax );
		}
		int d = Dungeon.depth;
		//初始攻击力削弱为 0~5，仍随楼层成长
		return Random.NormalIntRange( 0 + (int)(d * 0.2f), 5 + (int)(d * 0.4f) );
	}

	@Override
	public int drRoll() {
		if (chessUnit != null) {
			return super.drRoll();
		}
		int d = Dungeon.depth;
		return Random.NormalIntRange( 1, 3 ) + (int)(d * 0.5f);
	}

	@Override
	public int attackSkill( Char target ) {
		return 13;
	}

	@Override
	protected boolean canAttack( Char enemy ) {
		if (chessUnit != null) {
			return Dungeon.level.distance( pos, enemy.pos ) <= CHESS_RANGE + chessExtraReach()
					&& new Ballistica( pos, enemy.pos, Ballistica.PROJECTILE ).collisionPos == enemy.pos;
		}
		return super.canAttack( enemy );
	}

	@Override
	protected boolean doAttack( Char enemy ) {
		if (chessUnit != null) {
			fireChessDart( enemy );
			if (chessUnit.star >= 3 && isAlive()) {
				Char second = pickSecondDartTarget( enemy );
				if (second != null && second.isAlive()) {
					fireChessDart( second );
				}
			}
			spend( attackDelay() );
			return true;
		}
		return super.doAttack( enemy );
	}

	private void fireChessDart( Char target ) {
		if (target == null || !target.isAlive() || !isChessOpponent( target )) return;
		if (sprite != null && sprite.parent != null && (sprite.visible || (target.sprite != null && target.sprite.visible))) {
			((MissileSprite) sprite.parent.recycle( MissileSprite.class )).reset( pos, target.pos, new Dart(), null );
		}
		attack( target );
	}

	/** 3★ 双飞镖副目标：优先射程内另一名敌方单位；无其他目标时再射主目标。 */
	private Char pickSecondDartTarget( Char primary ) {
		if (Dungeon.level == null) return primary;
		int maxRange = CHESS_RANGE + chessExtraReach();
		Mob best = null;
		int bestDist = Integer.MAX_VALUE;
		for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (m == null || m == this || m == primary || !m.isAlive()) continue;
			if (!isChessOpponent( m ) || m.chessInvulnerable() || chessLockBlocks(m)) continue;
			if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isBenchCell( m.pos )) continue;
			if (m.chessStealthVeiled() && Dungeon.level.distance( pos, m.pos ) > 1) continue;
			int d = Dungeon.level.distance( pos, m.pos );
			if (d <= maxRange && hasClearLine( m.pos ) && d < bestDist) {
				bestDist = d;
				best = m;
			}
		}
		if (best != null) return best;
		return (primary != null && primary.isAlive()) ? primary : null;
	}

	@Override
	public boolean act() {
		if (chessUnit != null) {
			if (!dueling) {
				spend( TICK );
				return true;
			}
			boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced( this );
			if (chessPotionCd > 0 && !silenced) {
				chessPotionCd--;
			}
			if (chessPotionCd <= 0 && !silenced && tryChessPotion()) {
				return true;
			}
			return super.act();
		}
		if (enemy != null && enemy.isAlive()){

			//毒药水：敌人距离>3 且直线可见时投掷
			if (!potionUsed && potionType == POTION_POISON
					&& Dungeon.level.distance( pos, enemy.pos ) > 3
					&& hasClearLine( enemy.pos )){
				throwPotion( enemy.pos, true );
				return true;
			}

			//治疗药水：为视野内生命<50% 的同类投掷
			if (!potionUsed && potionType == POTION_HEAL){
				for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])){
					if (m instanceof MysteriousAssassin && m != this && m.isAlive()
							&& m.HP * 2 < m.HT
							&& Dungeon.level.distance( pos, m.pos ) <= viewDistance
							&& hasClearLine( m.pos )){
						throwPotion( m.pos, false );
						return true;
					}
				}
			}

			//7 层后：飞镖远程（弹药有限）
			if (Dungeon.depth >= 7 && ammo > 0 && !canAttack( enemy )
					&& Dungeon.level.distance( pos, enemy.pos ) > 2
					&& hasClearLine( enemy.pos )){
				throwDart( enemy.pos );
				return true;
			}
		}
		return super.act();
	}

	/** 直线视野：弹道不被墙壁阻挡。 */
	private boolean hasClearLine( int cell ) {
		if (cell == pos) return false;
		return new Ballistica( pos, cell, Ballistica.PROJECTILE ).collisionPos == cell;
	}

	private void throwPotion( int targetCell, boolean poison ) {
		potionUsed = true;
		Char target = Actor.findChar( targetCell );
		if (target == null || !target.isAlive()){
			spend( 1f );
			return;
		}
		Sample.INSTANCE.play( Assets.Sounds.PUFF );

		if (sprite != null && sprite.visible){
			final int from = pos;
			final int to = targetCell;
			final Item view = poison ? new PotionOfToxicGas() : new PotionOfHealing();
			//必须先recycle挂到parent再reset，否则reset内部用到parent会NPE
			((MissileSprite) sprite.parent.recycle(MissileSprite.class)).reset( from, to, view, null );
		}

		if (poison){
			//毒药水：5 点即时毒伤 + 3 回合中毒（引擎 Poison 为时长模型）
			target.damage( 5, this );
			Poison po = Buff.affect( target, Poison.class );
			if (po != null){ //免毒目标（如净化屏障）affect 返回 null，需判空防 NPE
				po.set( 3f );
			}
			if (target.sprite != null){
				CellEmitter.center( target.pos ).burst( PoisonParticle.SPLASH, 6 );
			}
		} else {
			int healed = Math.min( 25, target.HT - target.HP );
			if (healed > 0){
				target.HP += healed;
				if (target.sprite != null){
					target.sprite.showStatusWithIcon( CharSprite.POSITIVE,
							Integer.toString(healed), FloatingText.HEALING );
				}
			}
		}
		spend( 1f );
	}

	private void throwDart( int targetCell ) {
		ammo--;
		Char target = Actor.findChar( targetCell );
		if (target == null || !target.isAlive()){
			spend( 1f );
			return;
		}
		Sample.INSTANCE.play( Assets.Sounds.HIT );

		if (sprite != null && sprite.visible){
			final int from = pos;
			final int to = targetCell;
			//必须先recycle挂到parent再reset，否则reset内部用到parent会NPE
			((MissileSprite) sprite.parent.recycle(MissileSprite.class)).reset( from, to, new Dart(), null );
		}

		//飞镖伤害 = 2+楼层数x0.2 ~ 7+楼层数x0.6（固定公式，不再随近战伤害浮动，也不受目标护甲减免）
		int d = Dungeon.depth;
		int dmg = Random.NormalIntRange( 2 + (int)(d * 0.2f), 7 + (int)(d * 0.6f) );
		target.damage( dmg, this );
		spend( 1f );
	}

	@Override
	public void rollToDropLoot() {
		int roll = Random.Int( 100 );
		if (roll < 30){
			//30%：掉落 10~50 金币
			Dungeon.level.drop( new Gold( Random.IntRange( 10, 50 ) ), pos ).sprite.drop();
		} else if (roll < 40){
			//10%：随机 1~2 阶武器 / 投掷武器
			Item loot;
			switch ( Random.Int( 4 ) ){
				case 0:  loot = Generator.random( Generator.Category.WEP_T1 ); break;
				case 1:  loot = Generator.random( Generator.Category.WEP_T2 ); break;
				case 2:  loot = Generator.random( Generator.Category.MIS_T1 ); break;
				default: loot = Generator.random( Generator.Category.MIS_T2 ); break;
			}
			if (loot != null){
				Dungeon.level.drop( loot, pos ).sprite.drop();
			}
		}
		super.rollToDropLoot();
	}

	/** 棋局主动技能·治疗/毒药水（冷却 8 回合，消耗回合）。 */
	private boolean tryChessPotion() {
		if (Dungeon.level == null) return false;
		int maxRange = CHESS_RANGE + chessExtraReach();
		// 1) 优先检查攻击范围内是否有友军血量低于 35%
		Mob lowAlly = null;
		float bestRatio = 2f;
		for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (m == null || !m.isAlive()) continue;
			if (m.chessUnit == null || m.chessShopDisplay || m.chessIntro || !m.dueling) continue;
			if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isBenchCell( m.pos )) continue;
			if (m.duelTeam != duelTeam) continue;
			if (m.HP * 100 >= m.HT * 35) continue;
			int d = Dungeon.level.distance( pos, m.pos );
			if (d > maxRange) continue;
			if (m != this && !hasClearLine( m.pos )) continue;
			float r = m.HP / (float) Math.max( 1, m.HT );
			if (r < bestRatio) {
				bestRatio = r;
				lowAlly = m;
			}
		}
		if (lowAlly != null) {
			chessPotionCd = chessCastCooldown(CHESS_POTION_CD);
			int total = chessHealTotal( chessUnit.star );
			com.shatteredpixel.shatteredpixeldungeon.ChessKit kit =
					com.shatteredpixel.shatteredpixeldungeon.ChessKit.of( this );
			if (kit != null) total = kit.amplifyRecovery( this, total, true );
			Sample.INSTANCE.play( Assets.Sounds.PUFF, 0.7f );
			if (lowAlly != this && sprite != null && sprite.parent != null && sprite.visible) {
				((MissileSprite) sprite.parent.recycle( MissileSprite.class ))
						.reset( pos, lowAlly.pos, new PotionOfHealing(), null );
			}
			Buff.affect( lowAlly, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.ChessTimedHeal.class )
					.addHeal(this, total, CHESS_HEAL_TURNS);
			if (lowAlly != this) {
				com.shatteredpixel.shatteredpixeldungeon.ChessKit.onAllySupport( this, lowAlly, total, true );
			}
			if (lowAlly.sprite != null && lowAlly.sprite.visible) {
				lowAlly.sprite.showStatus( CharSprite.POSITIVE, "治疗药水" );
			}
			spend( TICK );
			return true;
		}

		// 2) 否则朝射程内敌人扔毒药水（5/8/10 回合中毒）
		Mob target = null;
		int bestDist = Integer.MAX_VALUE;
		for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (m == null || m == this || !m.isAlive()) continue;
			if (!isChessOpponent( m ) || m.chessInvulnerable() || chessLockBlocks(m)) continue;
			if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isBenchCell( m.pos )) continue;
			if (m.chessStealthVeiled() && Dungeon.level.distance( pos, m.pos ) > 1) continue;
			int d = Dungeon.level.distance( pos, m.pos );
			if (d <= maxRange && hasClearLine( m.pos ) && d < bestDist) {
				bestDist = d;
				target = m;
			}
		}
		if (target == null) return false;

		chessPotionCd = chessCastCooldown(CHESS_POTION_CD);
		int turns = chessPoisonTurns( chessUnit.star );
		Sample.INSTANCE.play( Assets.Sounds.PUFF, 0.7f );
		if (sprite != null && sprite.parent != null && sprite.visible) {
			((MissileSprite) sprite.parent.recycle( MissileSprite.class ))
					.reset( pos, target.pos, new PotionOfToxicGas(), null );
		}
		Poison po = Buff.affect( target, Poison.class );
		if (po != null) {
			po.set( Math.max( po.cooldown(), turns ) );
		}
		if (target.sprite != null) {
			CellEmitter.center( target.pos ).burst( PoisonParticle.SPLASH, 6 );
		}
		spend( TICK );
		return true;
	}

	private static final String POTION       = "potion";
	private static final String POTION_USED  = "potion_used";
	private static final String AMMO         = "ammo";
	private static final String CHESS_POT_CD = "chess_potion_cd";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( POTION, potionType );
		bundle.put( POTION_USED, potionUsed );
		bundle.put( AMMO, ammo );
		if (chessUnit != null) bundle.put( CHESS_POT_CD, chessPotionCd );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		potionType = bundle.getInt( POTION );
		potionUsed = bundle.getBoolean( POTION_USED );
		ammo = bundle.getInt( AMMO );
		if (bundle.contains( CHESS_POT_CD )) {
			chessPotionCd = Math.max( 0, bundle.getInt( CHESS_POT_CD ) );
		}
	}
}