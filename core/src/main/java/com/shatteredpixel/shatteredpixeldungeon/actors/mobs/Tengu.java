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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.TenguClone;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Curse;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SummonedMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.TengusMask;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.SuperScroll;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LloydsBeacon;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.TenguSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.GameMath;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashSet;

public class Tengu extends Mob {

	@Override
	public void advanceChessOpening(int turns) {
		chessGrenadeCd = Math.max(0, chessGrenadeCd - turns);
	}
	
	{
		spriteClass = TenguSprite.class;
		
		//词条挑战：首个BOSS +50%、其余×2（按初始血量算，与更强BOSS加法叠加）
		HP = HT = BossAffixFuncs.bossHp( 200, 50 );
		BossAffixFuncs.applyToBoss( this );
		EXP = 20;
		defenseSkill = 15;
		
		HUNTING = new Hunting();
		
		properties.add(Property.BOSS);
		
		viewDistance = 12;
	}

	//成就「我爱读书」奖励掉落：解锁「超级卷轴」后，击杀天狗 20% 概率掉落（见 die()）
	public static final float SUPER_SCROLL_DROP_CHANCE = 0.2f;
	
	@Override
	public int damageRoll() {
		if (chessUnit != null) {
			return Random.NormalIntRange(chessUnit.attackMin, chessUnit.attackMax);
		}
		return Random.NormalIntRange( 6, 12 );
	}
	
	@Override
	public int attackSkill( Char target ) {
		if (Dungeon.level.adjacent(pos, target.pos)){
			return 10;
		} else {
			return 20;
		}
	}
	
	@Override
	public int drRoll() {
		if (chessUnit != null) return 0;
		return super.drRoll() + Random.NormalIntRange(0, 5);
	}

	//==================== 棋局天狗（2026-12-08） ====================
	/**
	 * 棋局瞬移间隔：每 3 个自身回合固定瞬移一次（2026-12-10 用户需求：
	 * 原实现按"每 3 次攻击"计数，打不到目标时永远不瞬移；改为按自身回合固定结算）。
	 */
	public static final int CHESS_JUMP_INTERVAL = 3;
	private int chessTurnCount = 0;
	private boolean chessVolleyReady = false;
	private int chessGrenadeCd = 2;
	private boolean chessShurikenInFlight;
	private int chessShurikenSequence;
	/** 手里剑出手时刻（Game.timeTotal 秒），用于弹道回调丢失后的自愈复位。 */
	private float chessShurikenThrownAt = -1f;

	public int chessGrenadeCooldown() { return chessGrenadeCd; }
	/** 距离下次固定瞬移还剩几个自身回合。 */
	public int chessTurnsUntilJump() { return CHESS_JUMP_INTERVAL - chessTurnCount % CHESS_JUMP_INTERVAL; }

	private boolean standaloneChess() {
		return chessUnit != null && (com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.standalone()
				|| com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active());
	}

	@Override
	public void makeChessUnit( com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit ) {
		super.makeChessUnit( unit );
		if ( unit != null ) {
			HUNTING = new Mob.Hunting();
			state = HUNTING;
			chessTurnCount = 0;
			chessVolleyReady = false;
			chessGrenadeCd = 2;
			//棋局棋子不吃词条挑战的BOSS词条（事件模式可能在带挑战的存档里进入）
			com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixBuff affix =
					buff( com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixBuff.class );
			if ( affix != null ) affix.detach();
		}
	}

	@Override
	protected boolean doAttack( Char enemy ) {
		if (standaloneChess()) {
			spend(attackDelay());
			if (chessShurikenInFlight) {
				//自愈（2026-12-09）：弹道回调丢失 >2.5s 未结算时强制复位，避免棋子永久停摆
				if (chessShurikenThrownAt > 0
						&& com.watabou.noosa.Game.timeTotal - chessShurikenThrownAt > 2.5f) {
					chessShurikenInFlight = false;
				} else {
					return true;
				}
			}
			Invisibility.dispel(this);
			Level level = Dungeon.level;

			//瞬移后下一击：向另 2 个目标齐射手里剑（语义保持不变）
			if (chessVolleyReady) {
				fireChessShurikens( enemy );
				chessVolleyReady = false;
			}

			int sequence = ++chessShurikenSequence;
			chessShurikenInFlight = true;
			chessShurikenThrownAt = com.watabou.noosa.Game.timeTotal;
			Runnable impact = () -> {
				if (!chessShurikenInFlight || sequence != chessShurikenSequence) return;
				chessShurikenInFlight = false;
				if (Dungeon.level == level && isAlive() && level.mobs.contains(this) && isChessOpponent(enemy)
						&& com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.phase()
						== com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.Phase.BATTLE) {
					attack(enemy);
				}
			};
			if (sprite instanceof TenguSprite && sprite.parent != null
					&& (sprite.visible || (enemy.sprite != null && enemy.sprite.visible))) {
				((TenguSprite) sprite).throwShuriken(enemy.pos, () -> Actor.scheduleRealtime(0f, impact));
				Actor.scheduleRealtime(0.8f, impact);
			} else {
				impact.run();
			}

			//2026-12-10：瞬移改为按自身回合固定结算（见 act()），出手瞬间不再计数瞬移
			return true;
		}
		boolean result = super.doAttack( enemy );
		if ( chessUnit != null ) {
			registerChessAttack( enemy );
		}
		return result;
	}

	/** 记录一次棋局攻击：手里剑待发则先齐射（瞬移由 act() 按自身回合固定结算）。 */
	private void registerChessAttack( Char primary ) {
		if ( chessVolleyReady ) {
			fireChessShurikens( primary );
			chessVolleyReady = false;
		}
	}

	/** 瞬移到棋盘上离所有敌人最远的空格（不含玩家准备区/备战席）。 */
	private boolean teleportChessFarthest() {
		return teleportChessFarthest(this);
	}

	static boolean teleportChessFarthest(Mob tengu) {
		if ( Dungeon.level == null ) return false;
		ArrayList<Char> enemies = new ArrayList<>();
		for ( Char ch : Actor.chars() ) {
			if ( ch != tengu && ch.isAlive() && tengu.isChessOpponent( ch ) ) enemies.add( ch );
		}
		if ( enemies.isEmpty() ) return false;

		int best = -1;
		float bestScore = -1f;
		for ( int cell = 0; cell < Dungeon.level.length(); cell++ ) {
			if ( !com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel
					.isCombatCell( cell ) ) continue;
			if ( Dungeon.level.solid[cell] || !Dungeon.level.passable[cell] ) continue;
			if ( Actor.findChar( cell ) != null ) continue;
			float minDist = Float.MAX_VALUE;
			for ( Char ch : enemies ) {
				minDist = Math.min( minDist, Dungeon.level.trueDistance( cell, ch.pos ) );
			}
			if ( minDist > bestScore ) {
				bestScore = minDist;
				best = cell;
			}
		}
		if ( best < 0 ) return false;

		tengu.pos = best;
		if ( tengu.sprite != null ) {
			tengu.sprite.interruptMotion();
			tengu.sprite.place( best );
			tengu.sprite.flash();
		}
		Sample.INSTANCE.play( Assets.Sounds.PUFF );
		return true;
	}

	@Override
	public Mob duelOpponent() {
		if (chessUnit != null) return ChessBossMob.pickTenguFrontlineOpponent(this);
		return super.duelOpponent();
	}

	/** 瞬移后的下次攻击：额外向 2 个目标发射 25% 伤害手里剑（优先前排，有前排时不打后排法师/射手，物理伤害）。 */
	private void fireChessShurikens( Char primary ) {
		if (Dungeon.level == null) return;
		ArrayList<Mob> frontline = new ArrayList<>();
		ArrayList<Mob> backline = new ArrayList<>();
		for ( Mob m : Dungeon.level.mobs ) {
			if ( m == this || m == primary || !m.isAlive() || !isChessOpponent( m ) || chessLockBlocks(m) ) continue;
			if ( m.chessInvulnerable() || isChessBenchUnit( m ) ) continue;
			if ( m.chessStealthVeiled() && Dungeon.level.distance( pos, m.pos ) > 1 ) continue;
			if ( ChessBossMob.isChessBackline( m ) ) backline.add( m );
			else frontline.add( m );
		}
		boolean hasAnyFrontline = (primary != null && primary.isAlive() && !ChessBossMob.isChessBackline( primary ))
				|| !frontline.isEmpty();
		ArrayList<Mob> pool = hasAnyFrontline ? frontline : backline;
		if ( pool.isEmpty() ) return;
		pool.sort( (a, b) -> Integer.compare(
				Dungeon.level.distance( pos, a.pos ),
				Dungeon.level.distance( pos, b.pos ) ) );

		Level level = Dungeon.level;
		int count = Math.min( 2, pool.size() );
		com.shatteredpixel.shatteredpixeldungeon.ChessKit kit = com.shatteredpixel.shatteredpixeldungeon.ChessKit.of(this);
		for ( int i = 0; i < count; i++ ) {
			final Char target = pool.get( i );
			int atkRoll = kit != null ? kit.attackRoll(this, false) : damageRoll();
			final int dmg = Math.max( 1, Math.round( atkRoll * 0.25f ) );
			final boolean[] settled = {false};
			Runnable impact = () -> {
				if (settled[0]) return;
				settled[0] = true;
				if (Dungeon.level != level || !isAlive() || !level.mobs.contains(this)
						|| !target.isAlive() || !isChessOpponent(target)) return;
				if (hit(this, target, false)) {
					dealChessSkillDamage( target, dmg, new ChessBossMob.TenguShurikenDamage(), false, 1 );
					if (target.sprite != null && target.sprite.visible) target.sprite.flash();
				} else if (target.sprite != null) {
					target.sprite.showStatus( CharSprite.NEUTRAL, target.defenseVerb() );
				}
			};
			if ( sprite instanceof TenguSprite && sprite.parent != null
					&& (sprite.visible || (target.sprite != null && target.sprite.visible)) ) {
				((TenguSprite) sprite).throwShuriken( target.pos, () -> Actor.scheduleRealtime( 0f, impact ) );
				Actor.scheduleRealtime( 0.8f, impact );
			} else {
				impact.run();
			}
		}
	}

	boolean loading = false;

	//天狗剧情（狂热信徒A路线）：友军化天狗标记——剧情BOSS战建场时置位（alignment→ALLY），随存档持久化。
	//所有剧情行为分支均以本旗标为前提；B路线（false）行为与原版完全一致。
	public boolean storyAlly = false;

	/**
	 * 天狗剧情：友军化天狗的伤害来源白名单——
	 * 正义小队成员近战/技能、剧情骷髅近战、亡灵术士的诅咒（Curse走BOSS伤害路径）、
	 * 法师的暗弹（普攻远程与法阵标记结算均以此伤害源）。
	 * 其余来源（玩家、玩家召唤物、炸弹/火焰/法杖等误伤）一律无效。
	 */
	private boolean isStoryDamageSource(Object src) {
		return src instanceof JusticeSquadMob
				|| src instanceof StorySkeleton
				|| src instanceof Curse
				|| src instanceof Warlock.DarkBolt;
	}

	//Tengu is immune to debuffs and damage when removed from the level
	@Override
	public boolean add(Buff buff) {
		if (Actor.chars().contains(this) || buff instanceof Doom || loading){
			return super.add(buff);
		}
		return false;
	}

	//词条挑战·天狗分身状态（本场一次性；随存档持久化，旧档缺省天然兼容）
	private int affixLockTurns = 0;              //无敌窗口剩余回合（时间制，按天狗自身回合递减）
	private boolean affixLockUsed = false;       //本场是否已触发锁血
	private boolean affixClonesSummoned = false; //分身是否已成功召唤

	@Override
	public void damage(int dmg, Object src) {
		//读档重建关卡时 Dungeon.level 尚未赋值（Dungeon.loadLevel 先置 null 再反序列化 Level），
		//此时任何来源对天狗的伤害都会在 Dungeon.level.mobs 上抛 NPE，导致"移动楼层时致命错误"崩溃
		//（2026-10-28 崩溃修复：词条·昆虫标本在 BOSS 上血条钩子里结算伤害时命中）。
		if (Dungeon.level == null || !Dungeon.level.mobs.contains(this)){
			return;
		}

		//棋局天狗：不走BOSS八段锁血/半血跳场/词条分身/剧情结算，按普通棋子直接结算
		if (chessUnit != null){
			super.damage(dmg, src);
			return;
		}

		//词条挑战·天狗分身：无敌窗口内免疫一切伤害（持续 2 个天狗自身回合，到时恢复受击）
		if (affixLockTurns > 0){
			return;
		}

		//天狗剧情：友军化时仅小队/骷髅的攻击与诅咒/暗弹伤害生效，玩家与其余来源一律无效
		if (storyAlly && !isStoryDamageSource(src)) {
			return;
		}

		//天狗正常只在监狱BOSS层存在，但调试刷怪(DebugMobCodeBook)可在任意层生成，
		//无条件强转会在第一次受击时抛 ClassCastException → 加 instanceof 守卫。
		//state 为 null 时下面两个用它的分支（FIGHT_ARENA/FIGHT_START）自然都不成立，
		//其内部的 ((PrisonBossLevel)Dungeon.level) 强转因此也进不去。
		PrisonBossLevel.State state = (Dungeon.level instanceof PrisonBossLevel)
				? ((PrisonBossLevel)Dungeon.level).state()
				: null;

		int hpBracket = HT / 8;

		int curbracket = HP / hpBracket;

		int beforeHitHP = HP;
		super.damage(dmg, src);

		//cannot be hit through multiple brackets at a time
		if (HP <= (curbracket-1)*hpBracket){
			HP = (curbracket-1)*hpBracket + 1;
		}

		int newBracket =  HP / hpBracket;
		dmg = beforeHitHP - HP;

		//词条挑战·天狗分身：二阶段血量首次跨入 25% 以下 → 本刀正常结算后进入 2 回合无敌窗口，
		//下个回合开始时召唤四角分身（本场一次性，不重复锁血；剧情友军化天狗不生效）
		if (HP > 0 && !affixLockUsed
				&& state == PrisonBossLevel.State.FIGHT_ARENA
				&& Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE)
				&& !storyAlly
				&& HP < HT / 4){
			affixLockUsed = true;
			affixLockTurns = 2;
			affixClonesSummoned = false;
		}

		//天狗剧情：友军化天狗受伤不延长玩家的楼层封锁（自然回血抑制），B路线行为不变
		LockedFloor lock = Dungeon.hero.buff(LockedFloor.class);
		if (lock != null && !storyAlly && !isImmune(src.getClass()) && !isInvulnerable(src.getClass())){
			if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES))   lock.addTime(2*dmg/3f);
			else                                                    lock.addTime(dmg);
		}

		//phase 2 of the fight is over
		if (HP == 0 && state == PrisonBossLevel.State.FIGHT_ARENA) {
			//天狗剧情：剧情战中天狗阵亡不走原版progress()结算——胜利由小队全灭驱动（storyVictory
			//保底结算地面面具，见PrisonBossLevel.onSquadMemberDied），此处按友军单位死亡处理，战斗继续
			if (storyAlly) {
				die(src);
				return;
			}
			//let full attack action complete first
			Actor.add(new Actor() {

				{
					actPriority = VFX_PRIO;
				}

				@Override
				protected boolean act() {
					Actor.remove(this);
					((PrisonBossLevel)Dungeon.level).progress();
					return true;
				}
			});
			return;
		}

		//phase 1 of the fight is over
		//天狗剧情：友军化时不走一阶段转场（剧情战复用FIGHT_ARENA，正常不会进入FIGHT_START，此处双保险）
		if (state == PrisonBossLevel.State.FIGHT_START && HP <= HT/2 && !storyAlly){
			HP = (HT/2);
			yell(Messages.get(this, "interesting"));
			((PrisonBossLevel)Dungeon.level).progress();
			BossHealthBar.bleed(true);

		//if tengu has lost a certain amount of hp, jump
		} else if (newBracket != curbracket) {
			//let full attack action complete first
			Actor.add(new Actor() {

				{
					actPriority = VFX_PRIO;
				}

				@Override
				protected boolean act() {
					Actor.remove(this);
					jump();
					return true;
				}
			});
			return;
		}
	}

	@Override
	protected boolean act() {
		boolean result = actTurn();
		chessTurnEnd();
		return result;
	}

	/**
	 * 棋局天狗回合结算（2026-12-10 用户需求）：每 3 个自身回合固定瞬移到离所有敌人最远的棋盘格。
	 * 改为按自身回合计数（原实现按攻击次数，打不到目标时永远不瞬移）；
	 * 仅战斗中（dueling）、且单位站在棋盘格上时结算，备战席/商店展示单位不参与。
	 */
	void chessTurnEnd() {
		if (chessUnit == null || !dueling || chessShopDisplay || !isAlive()) return;
		if (Dungeon.level == null || !Dungeon.level.mobs.contains(this)) return;
		if (!com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isCombatCell(pos)) return;
		if (++chessTurnCount % CHESS_JUMP_INTERVAL == 0) {
			if (teleportChessFarthest()) chessVolleyReady = true;
		}
	}

	private boolean actTurn() {

		//棋局天狗：按原版节奏投掷电手雷（冷却 1~4 回合，与原版一致），不走BOSS阶段逻辑
		if ( chessUnit != null && !chessActiveBlocked() ) {
			if ( chessGrenadeCd > 0 ) chessGrenadeCd--;
			if ( chessGrenadeCd == 0 && enemy != null && enemy.isAlive()
					&& (!standaloneChess() || (dueling && !chessShurikenInFlight))
					&& Dungeon.level != null && Dungeon.level.mobs.contains( this ) ) {
				if ( throwShocker( this, enemy ) ) {
					chessGrenadeCd = chessCastCooldown(Random.IntRange( 1, 4 ));
					spend( 2 * TICK );
					return true;
				} else {
					chessGrenadeCd = 1;
				}
			}
		}

		//回合开始：无敌窗口内且分身尚未召唤成功 → 四角召唤（全部落点不可用则下回合重试）
		if (affixLockTurns > 0 && !affixClonesSummoned
				&& Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE) && !storyAlly){
			if (summonAffixClones()){
				affixClonesSummoned = true;
			}
		}

		boolean result = super.act();

		//本回合内死亡（如 Doom 结算）则不再做后续回合逻辑
		if (!isAlive() || !Dungeon.level.mobs.contains(this)){
			return result;
		}

		//回合结束：无敌窗口计时（时间制，按天狗自身回合递减，到时恢复受击）
		if (affixLockTurns > 0){
			affixLockTurns--;
		}

		//回合结束：与随机一个存活分身互换位置（分身全灭后恢复正常移动、不再换位）
		if (affixLockUsed && hasAffixClones()){
			swapWithRandomClone();
		}

		return result;
	}

	@Override
	public int defenseSkill( Char enemy ) {
		int def = super.defenseSkill( enemy );
		//词条挑战·天狗分身：分身存在时闪避翻倍 15→30（分身全灭后恢复正常）
		if (!storyAlly && affixLockUsed && hasAffixClones()){
			def *= 2;
		}
		return def;
	}

	/**
	 * 词条挑战·天狗分身：竞技场四角按顺时针（左上→右上→右下→左下）召唤 4 个分身。
	 * 落点为四角内缩 1 格解析到的最近可站立空格（复用 PrisonBossLevel 解析范式），被占则跳过该角；
	 * 一个都没成功返回 false（下回合重试）。
	 */
	private boolean summonAffixClones(){
		if (!(Dungeon.level instanceof PrisonBossLevel)) return false;
		PrisonBossLevel level = (PrisonBossLevel) Dungeon.level;

		ArrayList<Integer> used = new ArrayList<>();
		int spawned = 0;
		for (Point p : level.affixCornerTargets()){
			int cell = level.nearestStandableInArena( p, used );
			if (cell == -1) continue; //该角不可用则跳过

			TenguClone clone = new TenguClone();
			clone.init( this, cell );
			Buff.affect( clone, SummonedMark.class ); //召唤物口径（随分身死亡一并消失）
			GameScene.add( clone );
			Dungeon.level.occupyCell( clone );
			CellEmitter.get( cell ).burst( Speck.factory( Speck.WOOL ), 6 );
			spawned++;
		}

		if (spawned > 0){
			Sample.INSTANCE.play( Assets.Sounds.PUFF );
		}
		return spawned > 0;
	}

	/** 是否存在存活的自身分身（ownerId 匹配）。 */
	private boolean hasAffixClones(){
		for (Mob m : Dungeon.level.mobs){
			if (m instanceof TenguClone && m.isAlive() && ((TenguClone) m).ownerId() == id()){
				return true;
			}
		}
		return false;
	}

	/** 与随机一个存活分身互换位置（瞬间交换，两端羊毛爆点+音效，同天狗跳跃表现）。 */
	private void swapWithRandomClone(){
		ArrayList<TenguClone> clones = new ArrayList<>();
		for (Mob m : Dungeon.level.mobs){
			if (m instanceof TenguClone && m.isAlive() && ((TenguClone) m).ownerId() == id()){
				clones.add( (TenguClone) m );
			}
		}
		if (clones.isEmpty()) return;

		//2026-11-29 统一位移拦截：被缠绕/束地时无法换位，技能落空
		if (com.shatteredpixel.shatteredpixeldungeon.actors.DisplacementFuncs.tryDisplace( this )) return;

		TenguClone swap = clones.get( Random.Int( clones.size() ) );

		int myOld = pos;
		int cloneOld = swap.pos;

		//瞬间互换（travelling=false 传送语义，不经寻路）
		swap.move( myOld, false );
		move( cloneOld, false );
		if (sprite != null) sprite.place( pos );
		if (swap.sprite != null) swap.sprite.place( swap.pos );

		//表现：两端羊毛爆点 + 音效
		if (Dungeon.level.heroFOV[myOld] || Dungeon.level.heroFOV[cloneOld]){
			CellEmitter.get( myOld ).burst( Speck.factory( Speck.WOOL ), 6 );
			CellEmitter.get( cloneOld ).burst( Speck.factory( Speck.WOOL ), 6 );
			Sample.INSTANCE.play( Assets.Sounds.PUFF );
		}
	}

	/** 词条挑战：本体死亡时分身一并消散（收集后处理，防 ConcurrentModificationException）。 */
	private void clearAffixClones(){
		for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])){
			if (m instanceof TenguClone && ((TenguClone) m).ownerId() == id()){
				if (m.pos >= 0 && m.pos < Dungeon.level.length()){
					CellEmitter.get( m.pos ).burst( Speck.factory( Speck.WOOL ), 6 );
				}
				Actor.remove( m );
				Dungeon.level.mobs.remove( m );
				if (m.sprite != null) m.sprite.killAndErase();
			}
		}
	}

	@Override
	public boolean isAlive() {
		return super.isAlive() || Dungeon.level.mobs.contains(this); //Tengu has special death rules, see prisonbosslevel.progress()
	}

	@Override
	public void die( Object cause ) {

		//棋局天狗：不走BOSS掉落面具/徽章/分数/信标升级等原版死亡流程
		if (chessUnit != null){
			super.die( cause );
			return;
		}

		//词条挑战：本体死亡时分身一并消散（覆盖原版死亡与 progress() 胜利两条路径）
		clearAffixClones();

		//天狗剧情：友军化天狗阵亡不走原版BOSS死亡流程（不掉面具、不算击杀分/徽章/专精判定）——
		//面具由小队全灭后的storyVictory结算统一发放（天狗存活给玩家背包、阵亡地面保底）。
		//super.die按ALLY阵营处理（Mob.die的敌方击杀结算块自然跳过），正常移除单位与精灵。
		if (storyAlly) {
			super.die( cause );
			return;
		}

		if (Dungeon.hero.subClass == HeroSubClass.NONE) {
			Dungeon.level.drop( new TengusMask(), pos ).sprite.drop();
		}

		//成就「我爱读书」奖励：解锁「超级卷轴」后，击杀天狗 20% 概率掉落
		if (MetaProgress.isSuperScrollUnlocked() && Random.Float() < SUPER_SCROLL_DROP_CHANCE) {
			Dungeon.level.drop( new SuperScroll(), pos ).sprite.drop();
		}
		
		GameScene.bossSlain();
		super.die( cause );
		
		Badges.validateBossSlain();
		//狂热信徒解锁：击杀天狗解锁
		Badges.validateZealotUnlock();
		if (Statistics.qualifiedForBossChallengeBadge){
			Badges.validateBossChallengeCompleted();
		}
		Statistics.bossScores[1] += 2000;
		
		LloydsBeacon beacon = Dungeon.hero.belongings.getItem(LloydsBeacon.class);
		if (beacon != null) {
			beacon.upgrade();
		}
		
		yell( Messages.get(this, "defeated") );
	}
	
	@Override
	protected boolean canAttack( Char enemy ) {
		return new Ballistica( pos, enemy.pos, Ballistica.PROJECTILE).collisionPos == enemy.pos;
	}
	
	private void jump() {
		
		//in case tengu hasn't had a chance to act yet
		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()){
			fieldOfView = new boolean[Dungeon.level.length()];
			Dungeon.level.updateFieldOfView( this, fieldOfView );
		}
		
		if (enemy == null) enemy = chooseEnemy();
		if (enemy == null) enemy = Dungeon.hero; //jump away from hero if nothing else is being targeted
		
		int newPos;
		if (Dungeon.level instanceof PrisonBossLevel){
			PrisonBossLevel level = (PrisonBossLevel) Dungeon.level;
			
			//if we're in phase 1, want to warp around within the room
			if (level.state() == PrisonBossLevel.State.FIGHT_START) {
				
				level.cleanTenguCell();

				int tries = 100;
				do {
					newPos = ((PrisonBossLevel)Dungeon.level).randomTenguCellPos();
					tries--;
				} while ( tries > 0 && (level.trueDistance(newPos, enemy.pos) <= 3.5f
						|| level.trueDistance(newPos, Dungeon.hero.pos) <= 3.5f
						|| Actor.findChar(newPos) != null));

				if (tries <= 0) newPos = pos;

				if (level.heroFOV[pos]) CellEmitter.get( pos ).burst( Speck.factory( Speck.WOOL ), 6 );
				
				sprite.move( pos, newPos );
				move( newPos );
				
				if (level.heroFOV[newPos]) CellEmitter.get( newPos ).burst( Speck.factory( Speck.WOOL ), 6 );
				Sample.INSTANCE.play( Assets.Sounds.PUFF );

				float fill = 0.9f - 0.5f*((HP-(HT/2f))/(HT/2f));
				level.placeTrapsInTenguCell(fill);
				
			//otherwise, jump in a larger possible area, as the room is bigger
			} else {

				//天狗剧情：友军化时跳跃参照=当前敌人（B路线enemy即hero，行为等价）
				Char jumpRef = (storyAlly && enemy != null && enemy.isAlive()) ? enemy : Dungeon.hero;

				int tries = 100;
				do {
					newPos = Random.Int(level.length());
					tries--;
				} while (  tries > 0 &&
						(level.solid[newPos] ||
								level.distance(newPos, enemy.pos) < 5 ||
								level.distance(newPos, enemy.pos) > 7 ||
								level.distance(newPos, jumpRef.pos) < 5 ||
								level.distance(newPos, jumpRef.pos) > 7 ||
								level.distance(newPos, pos) < 5 ||
								Actor.findChar(newPos) != null ||
								Dungeon.level.heaps.get(newPos) != null));

				if (tries <= 0) newPos = pos;

				if (level.heroFOV[pos]) CellEmitter.get( pos ).burst( Speck.factory( Speck.WOOL ), 6 );
				
				sprite.move( pos, newPos );
				move( newPos );
				
				if (arenaJumps < 4) arenaJumps++;
				
				if (level.heroFOV[newPos]) CellEmitter.get( newPos ).burst( Speck.factory( Speck.WOOL ), 6 );
				Sample.INSTANCE.play( Assets.Sounds.PUFF );
				
			}
			
		//if we're on another type of level
		} else {
			Level level = Dungeon.level;
			
			newPos = level.randomRespawnCell( this );
			
			if (level.heroFOV[pos]) CellEmitter.get( pos ).burst( Speck.factory( Speck.WOOL ), 6 );
			
			sprite.move( pos, newPos );
			move( newPos );
			
			if (level.heroFOV[newPos]) CellEmitter.get( newPos ).burst( Speck.factory( Speck.WOOL ), 6 );
			Sample.INSTANCE.play( Assets.Sounds.PUFF );
			
		}
		
	}
	
	@Override
	public void notice() {
		//棋局天狗：不上BOSS血条、不播登场台词
		if (chessUnit != null){
			return;
		}
		super.notice();
		//天狗剧情：友军化天狗不上BOSS血条、不播敌对登场台词（BOSS战血条由小队合计血条SquadHealthBar承担）
		if (storyAlly) {
			return;
		}
		com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.begin(this);
		if (!BossHealthBar.isAssigned()) {
			BossHealthBar.assignBoss(this);
			if (HP <= HT/2) BossHealthBar.bleed(true);
			if (HP == HT) {
				yell(Messages.get(this, "notice_gotcha", Dungeon.hero.name()));
				for (Char ch : Actor.chars()){
					if (ch instanceof DriedRose.GhostHero){
						((DriedRose.GhostHero) ch).sayBoss();
					}
				}
			} else {
				yell(Messages.get(this, "notice_have", Dungeon.hero.name()));
			}
		}
	}
	
	{
		immunities.add( Roots.class );
		immunities.add( Blindness.class );
		immunities.add( Dread.class );
		immunities.add( Terror.class );
	}
	
	private static final String LAST_ABILITY     = "last_ability";
	private static final String ABILITIES_USED   = "abilities_used";
	private static final String ARENA_JUMPS      = "arena_jumps";
	private static final String ABILITY_COOLDOWN = "ability_cooldown";
	private static final String STORY_ALLY       = "story_ally";
	private static final String AFFIX_LOCK_TURNS    = "affix_lock_turns";
	private static final String AFFIX_LOCK_USED     = "affix_lock_used";
	private static final String AFFIX_CLONES_SUMMONED = "affix_clones_summoned";
	private static final String CHESS_TURN_COUNT = "chess_turn_count";
	private static final String CHESS_VOLLEY_READY = "chess_volley_ready";
	private static final String CHESS_GRENADE_CD   = "chess_grenade_cd";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put( LAST_ABILITY, lastAbility );
		bundle.put( ABILITIES_USED, abilitiesUsed );
		bundle.put( ARENA_JUMPS, arenaJumps );
		bundle.put( ABILITY_COOLDOWN, abilityCooldown );
		bundle.put( STORY_ALLY, storyAlly );
		bundle.put( AFFIX_LOCK_TURNS, affixLockTurns );
		bundle.put( AFFIX_LOCK_USED, affixLockUsed );
		bundle.put( AFFIX_CLONES_SUMMONED, affixClonesSummoned );
		bundle.put( CHESS_TURN_COUNT, chessTurnCount );
		bundle.put( CHESS_VOLLEY_READY, chessVolleyReady );
		bundle.put( CHESS_GRENADE_CD, chessGrenadeCd );
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		loading = true;
		super.restoreFromBundle(bundle);
		loading = false;
		lastAbility = bundle.getInt( LAST_ABILITY );
		abilitiesUsed = bundle.getInt( ABILITIES_USED );
		arenaJumps = bundle.getInt( ARENA_JUMPS );
		abilityCooldown = bundle.getInt( ABILITY_COOLDOWN );

		//词条挑战·天狗分身状态恢复（旧档缺省 0/false 天然兼容）
		affixLockTurns = bundle.getInt( AFFIX_LOCK_TURNS );
		affixLockUsed = bundle.getBoolean( AFFIX_LOCK_USED );
		affixClonesSummoned = bundle.getBoolean( AFFIX_CLONES_SUMMONED );

		//天狗剧情：友军化标记随存档恢复（旧档缺省false天然兼容）；
		//alignment不随bundle持久化，读档时需重新置为ALLY
		storyAlly = bundle.getBoolean( STORY_ALLY );

		//棋局天狗：回合计数/手里剑待发/电手雷冷却回档（旧档缺省天然兼容）
		chessTurnCount = bundle.getInt( CHESS_TURN_COUNT );
		chessVolleyReady = bundle.getBoolean( CHESS_VOLLEY_READY );
		chessGrenadeCd = bundle.contains( CHESS_GRENADE_CD ) ? bundle.getInt( CHESS_GRENADE_CD ) : 2;

		if (chessUnit != null){
			//棋局天狗读档：不上BOSS血条
			return;
		}
		if (storyAlly) {
			alignment = Alignment.ALLY;
		} else {
			BossHealthBar.assignBoss(this);
			if (HP <= HT/2) BossHealthBar.bleed(true);
		}
	}

	//tengu is always hunting, and can use simpler rules because he never moves
	private class Hunting extends Mob.Hunting{
		
		@Override
		public boolean act(boolean enemyInFOV, boolean justAlerted) {
			
			enemySeen = enemyInFOV;
			if (enemyInFOV && !isCharmedBy( enemy ) && canAttack( enemy )) {
				
				if (canUseAbility()){
					return useAbility();
				}

				recentlyAttackedBy.clear();
				target = enemy.pos;
				return doAttack( enemy );
				
			} else {

				return handleUnreachableTarget(enemyInFOV, justAlerted);
			}
		}

		@Override
		protected boolean handleUnreachableTarget(boolean enemyInFOV, boolean justAlerted) {
			Char oldEnemy = enemy;
			enemy = null;
			enemy = chooseEnemy();
			if (enemy != null && enemy != oldEnemy) {
				recursing = true;
				boolean result = act(enemyInFOV, justAlerted);
				recursing = false;
				return result;
			}

			//attempt to use an ability, even if enemy can't be decided
			//Tengu is always hunting, so we don't lose enemy in this case
			if (canUseAbility()){
				return useAbility();
			}

			spend( TICK );
			return true;

		}
	}
	
	//*****************************************************************************************
	//***** Tengu abilities. These are expressed in game logic as buffs, blobs, and items *****
	//*****************************************************************************************
	
	//so that mobs can also use this
	private static Char throwingChar;
	
	private int lastAbility = -1;
	private int abilitiesUsed = 0;
	private int arenaJumps = 0;
	
	//starts at 2, so one turn and then first ability
	private int abilityCooldown = 2;
	
	private static final int BOMB_ABILITY    = 0;
	private static final int FIRE_ABILITY    = 1;
	private static final int SHOCKER_ABILITY = 2;
	
	//expects to be called once per turn;
	public boolean canUseAbility(){
		
		//天狗剧情：友军化天狗保持满血，若沿用"半血以下才能用技能"门槛将永无法用技能
		//（只剩普攻手里剑），故友军化时绕过该门槛，炸弹/火焰/电手雷按原版节奏释放
		//沉默（2026-12-01）：主动技能（炸弹/火焰/电手雷）封锁，且冷却停表（本行提前返回，不递减 abilityCooldown）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) return false;

		if (HP > HT/2 && !storyAlly) return false;
		
		if (abilitiesUsed >= targetAbilityUses()){
			return false;
		} else {
			
			abilityCooldown--;
			
			if (targetAbilityUses() - abilitiesUsed >= 4 && !Dungeon.isChallenged(Challenges.STRONGER_BOSSES)){
				//Very behind in ability uses, use one right away!
				//but not on bosses challenge, we already cast quickly then
				abilityCooldown = 0;
				
			} else if (targetAbilityUses() - abilitiesUsed >= 3){
				//moderately behind in uses, use one every other action.
				if (abilityCooldown == -1 || abilityCooldown > 1) abilityCooldown = 1;
				
			} else {
				//standard delay before ability use, 1-4 turns
				if (abilityCooldown == -1) abilityCooldown = Random.IntRange(1, 4);
			}
			
			if (abilityCooldown == 0){
				return true;
			} else {
				return false;
			}
		}
	}
	
	private int targetAbilityUses(){
		//1 base ability use, plus 2 uses per jump
		int targetAbilityUses = 1 + 2*arenaJumps;
		
		//and ane extra 2 use for jumps 3 and 4
		targetAbilityUses += Math.max(0, arenaJumps-2);
		
		return targetAbilityUses;
	}
	
	public boolean useAbility(){
		boolean abilityUsed = false;
		int abilityToUse = -1;

		//天狗剧情：技能目标=当前敌人（B路线下enemy即hero，行为等价；友军化时指向小队成员），
		//enemy为空时回退hero（与原版一致）
		Char abilityTarget = (enemy != null && enemy.isAlive()) ? enemy : Dungeon.hero;

		while (!abilityUsed){

			if (abilitiesUsed == 0){
				abilityToUse = BOMB_ABILITY;
			} else if (abilitiesUsed == 1){
				abilityToUse = SHOCKER_ABILITY;
			} else if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES)) {
				abilityToUse = Random.Int(2)*2; //0 or 2, can't roll fire ability with challenge
			} else {
				abilityToUse = Random.Int(3);
			}

			//all abilities target Tengu's current enemy
			//(vanilla: always the hero; story ally mode: the nearest squad member)

			//If we roll the same ability as last time, 9/10 chance to reroll
			if (abilityToUse != lastAbility || Random.Int(10) == 0){
				switch (abilityToUse){
					case BOMB_ABILITY : default:
						abilityUsed = throwBomb(Tengu.this, abilityTarget);
						//if Tengu cannot use his bomb ability first, use fire instead.
						if (abilitiesUsed == 0 && !abilityUsed){
							abilityToUse = FIRE_ABILITY;
							abilityUsed = throwFire(Tengu.this, abilityTarget);
						}
						break;
					case FIRE_ABILITY:
						abilityUsed = throwFire(Tengu.this, abilityTarget);
						break;
					case SHOCKER_ABILITY:
						abilityUsed = throwShocker(Tengu.this, abilityTarget);
						//if Tengu cannot use his shocker ability second, use fire instead.
						if (abilitiesUsed == 1 && !abilityUsed){
							abilityToUse = FIRE_ABILITY;
							abilityUsed = throwFire(Tengu.this, abilityTarget);
						}
						break;
				}
				//always use the fire ability with the bosses challenge
				if (abilityUsed && abilityToUse != FIRE_ABILITY && Dungeon.isChallenged(Challenges.STRONGER_BOSSES)){
					throwFire(Tengu.this, abilityTarget);
				}
			}

		}
		
		//spend 1 less turn if seriously behind on ability uses
		if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES)){
			if (targetAbilityUses() - abilitiesUsed >= 4) {
				//spend no time
			} else {
				spend(TICK);
			}
		} else {
			if (targetAbilityUses() - abilitiesUsed >= 4) {
				spend(TICK);
			} else {
				spend(2 * TICK);
			}
		}
		
		lastAbility = abilityToUse;
		abilitiesUsed++;
		return lastAbility == FIRE_ABILITY;
	}
	
	//******************
	//***Bomb Ability***
	//******************
	
	//returns true if bomb was thrown
	public static boolean throwBomb(final Char thrower, final Char target){
		
		int targetCell = -1;
		
		//Targets closest cell which is adjacent to target and has no existing bombs
		for (int i : PathFinder.NEIGHBOURS8){
			int cell = target.pos + i;
			boolean bombHere = false;
			for (BombAbility b : thrower.buffs(BombAbility.class)){
				if (b.bombPos == cell){
					bombHere = true;
				}
			}
			if (!bombHere && !Dungeon.level.solid[cell] &&
					(targetCell == -1 || Dungeon.level.trueDistance(cell, thrower.pos) < Dungeon.level.trueDistance(targetCell, thrower.pos))){
				targetCell = cell;
			}
		}
		
		if (targetCell == -1){
			return false;
		}
		
		final int finalTargetCell = targetCell;
		final BombAbility.BombItem item = new BombAbility.BombItem();
		thrower.sprite.zap(finalTargetCell);
		((MissileSprite) thrower.sprite.parent.recycle(MissileSprite.class)).
				reset(thrower.sprite,
						finalTargetCell,
						item,
						new Callback() {
							@Override
							public void call() {
								//throwingChar 是 static 单槽，必须在**落地这一刻**才置位。
								//提前到投掷时置位，多个投掷物同时在飞就会被后来的覆盖：先落地的
								//回调把槽消费掉并置 null，剩下的回调只能退化到 curUser —— 怪物
								//投掷时 curUser 恒为 null，Buff.append(null, ...) 直接 NPE 崩游戏。
								//（2026-10-11 实测：世界按 CPU 速度推回合时天狗几百颗炸弹挤在同一帧。）
								throwingChar = thrower;
								item.onThrow(finalTargetCell);
								thrower.next();
							}
						});
		return true;
	}
	
	public static class BombAbility extends Buff {
		
		public int bombPos = -1;
		private int timer = 3;

		private ArrayList<Emitter> smokeEmitters = new ArrayList<>();
		
		@Override
		public boolean act() {

			if (smokeEmitters.isEmpty()){
				fx(true);
			}
			
			PointF p = DungeonTilemap.raisedTileCenterToWorld(bombPos);
			if (timer == 3) {
				FloatingText.show(p.x, p.y, bombPos, "3...", CharSprite.WARNING);
			} else if (timer == 2){
				FloatingText.show(p.x, p.y, bombPos, "2...", CharSprite.WARNING);
			} else if (timer == 1){
				FloatingText.show(p.x, p.y, bombPos, "1...", CharSprite.WARNING);
			} else {
				PathFinder.buildDistanceMap( bombPos, BArray.not( Dungeon.level.solid, null ), 2 );
				//天狗剧情：友军化天狗的炸弹不伤及玩家（伤害照常命中小队单位；B路线行为不变）
				boolean spareHero = target instanceof Tengu && ((Tengu) target).storyAlly;
				for (int cell = 0; cell < PathFinder.distance.length; cell++) {

					if (PathFinder.distance[cell] < Integer.MAX_VALUE) {
						Char ch = Actor.findChar(cell);
						if (ch != null && !(ch instanceof Tengu) && !(spareHero && ch == Dungeon.hero)) {
							int dmg = Random.NormalIntRange(5 + Dungeon.scalingDepth(), 10 + Dungeon.scalingDepth() * 2);
							dmg -= ch.drRoll();

							if (dmg > 0) {
								ch.damage(dmg, Bomb.class);
							}

							if (ch == Dungeon.hero){
								Statistics.qualifiedForBossChallengeBadge = false;
								Statistics.bossScores[1] -= 100;

								if (!ch.isAlive()) {
									Dungeon.fail(Tengu.class);
								}
							}
						}
					}

				}

				Heap h = Dungeon.level.heaps.get(bombPos);
				if (h != null) {
					for (Item i : h.items.toArray(new Item[0])) {
						if (i instanceof BombItem) {
							h.remove(i);
						}
					}
				}
				Sample.INSTANCE.play(Assets.Sounds.BLAST);
				detach();
				return true;
			}
			
			timer--;
			spend(TICK);
			return true;
		}

		@Override
		public void fx(boolean on) {
			if (on && bombPos != -1){
				PathFinder.buildDistanceMap( bombPos, BArray.not( Dungeon.level.solid, null ), 2 );
				for (int i = 0; i < PathFinder.distance.length; i++) {
					if (PathFinder.distance[i] < Integer.MAX_VALUE) {
						Emitter e = CellEmitter.get(i);
						e.pour( SmokeParticle.FACTORY, 0.25f );
						smokeEmitters.add(e);
					}
				}
			} else if (!on) {
				for (Emitter e : smokeEmitters){
					e.burst(BlastParticle.FACTORY, 2);
				}
			}
		}

		private static final String BOMB_POS = "bomb_pos";
		private static final String TIMER = "timer";
		
		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put( BOMB_POS, bombPos );
			bundle.put( TIMER, timer );
		}
		
		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			bombPos = bundle.getInt( BOMB_POS );
			timer = bundle.getInt( TIMER );
		}
		
		public static class BombItem extends Item {
			
			{
				dropsDownHeap = true;
				unique = true;
				
				image = ItemSpriteSheet.TENGU_BOMB;
			}
			
			@Override
			public boolean doPickUp(Hero hero, int pos) {
				GLog.w( Messages.get(this, "cant_pickup") );
				return false;
			}
			
			@Override
			protected void onThrow(int cell) {
				super.onThrow(cell);
				if (throwingChar != null){
					Buff.append(throwingChar, BombAbility.class).bombPos = cell;
					throwingChar = null;
				} else {
					Buff.append(curUser, BombAbility.class).bombPos = cell;
				}
			}
			
			@Override
			public Emitter emitter() {
				Emitter emitter = new Emitter();
				emitter.pos(7.5f, 3.5f);
				emitter.fillTarget = false;
				emitter.pour(SmokeParticle.SPEW, 0.05f);
				return emitter;
			}
		}
	}
	
	//******************
	//***Fire Ability***
	//******************
	
	public static boolean throwFire(final Char thrower, final Char target){
		
		Ballistica aim = new Ballistica(thrower.pos, target.pos, Ballistica.WONT_STOP);
		
		for (int i = 0; i < PathFinder.CIRCLE8.length; i++){
			if (aim.sourcePos+PathFinder.CIRCLE8[i] == aim.path.get(1)){
				thrower.sprite.zap(target.pos);
				Buff.append(thrower, Tengu.FireAbility.class).direction = i;
				
				thrower.sprite.emitter().start(Speck.factory(Speck.STEAM), .03f, 10);
				return true;
			}
		}
		
		return false;
	}
	
	public static class FireAbility extends Buff {
		
		public int direction;
		private int[] curCells;
		
		HashSet<Integer> toCells = new HashSet<>();
		
		@Override
		public boolean act() {

			toCells.clear();

			if (curCells == null){
				curCells = new int[1];
				curCells[0] = target.pos;
				spreadFromCell( curCells[0] );

			} else {
				for (Integer c : curCells) {
					if (FireBlob.volumeAt(c, FireBlob.class) > 0) spreadFromCell(c);
				}
			}
			
			for (Integer c : curCells){
				toCells.remove(c);
			}
			
			if (toCells.isEmpty()){
				detach();
			} else {
				curCells = new int[toCells.size()];
				int i = 0;
				for (Integer c : toCells){
					GameScene.add(Blob.seed(c, 2, FireBlob.class));
					curCells[i] = c;
					i++;
				}
			}
			
			spend(TICK);
			return true;
		}
		
		private void spreadFromCell( int cell ){
			if (!Dungeon.level.solid[cell + PathFinder.CIRCLE8[left(direction)]]){
				toCells.add(cell + PathFinder.CIRCLE8[left(direction)]);
			}
			if (!Dungeon.level.solid[cell + PathFinder.CIRCLE8[direction]]){
				toCells.add(cell + PathFinder.CIRCLE8[direction]);
			}
			if (!Dungeon.level.solid[cell + PathFinder.CIRCLE8[right(direction)]]){
				toCells.add(cell + PathFinder.CIRCLE8[right(direction)]);
			}
		}
		
		private int left(int direction){
			return direction == 0 ? 7 : direction-1;
		}
		
		private int right(int direction){
			return direction == 7 ? 0 : direction+1;
		}
		
		private static final String DIRECTION = "direction";
		private static final String CUR_CELLS = "cur_cells";
		
		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put( DIRECTION, direction );
			if (curCells != null) bundle.put( CUR_CELLS, curCells );
		}
		
		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			direction = bundle.getInt( DIRECTION );
			if (bundle.contains( CUR_CELLS )) curCells = bundle.getIntArray( CUR_CELLS );
		}
		
		public static class FireBlob extends Blob {
			
			{
				actPriority = BUFF_PRIO - 1;
				alwaysVisible = true;
			}
			
			@Override
			protected void evolve() {

				boolean observe = false;
				boolean burned = false;

				//天狗剧情：友军化天狗的火焰不点燃玩家、不扣BOSS挑战分（B路线无友军化天狗，行为不变）
				boolean storyFire = false;
				for (Mob m : Dungeon.level.mobs){
					if (m instanceof Tengu && ((Tengu) m).storyAlly && m.buff(FireAbility.class) != null){
						storyFire = true;
						break;
					}
				}

				int cell;
				for (int i = area.left; i < area.right; i++){
					for (int j = area.top; j < area.bottom; j++){
						cell = i + j* Dungeon.level.width();
						off[cell] = (int)GameMath.gate(0, cur[cell] - 1, 1);

						if (off[cell] > 0) {
							volume += off[cell];
						}

						if (cur[cell] > 0 && off[cell] == 0){

							//similar to fire.burn(), but Tengu is immune, and hero loses score
							Char ch = Actor.findChar( cell );
							if (ch != null && !ch.isImmune(Fire.class) && !(ch instanceof Tengu)
									&& !(storyFire && ch == Dungeon.hero)) {
								Buff.affect( ch, Burning.class ).reignite( ch );
							}
							if (ch == Dungeon.hero && !storyFire){
								Statistics.qualifiedForBossChallengeBadge = false;
								Statistics.bossScores[1] -= 100;
							}

							Heap heap = Dungeon.level.heaps.get( cell );
							if (heap != null) {
								heap.burn();
							}

							Plant plant = Dungeon.level.plants.get( cell );
							if (plant != null){
								plant.wither();
							}
							
							if (Dungeon.level.flamable[cell]){
								Dungeon.level.destroy( cell );
								
								observe = true;
								GameScene.updateMap( cell );
							}
							
							burned = true;
							CellEmitter.get(cell).start(FlameParticle.FACTORY, 0.03f, 10);
						}
					}
				}
				
				if (observe) {
					Dungeon.observe();
				}
				
				if (burned){
					Sample.INSTANCE.play(Assets.Sounds.BURNING);
				}
			}
			
			@Override
			public void use(BlobEmitter emitter) {
				super.use(emitter);
				
				emitter.pour( Speck.factory( Speck.STEAM ), 0.2f );
			}
			
			@Override
			public String tileDesc() {
				return Messages.get(this, "desc");
			}
		}
	}
	
	//*********************
	//***Shocker Ability***
	//*********************
	
	//returns true if shocker was thrown
	public static boolean throwShocker(final Char thrower, final Char target){
		
		int targetCell = -1;
		
		//Targets closest cell which is adjacent to target, and not adjacent to thrower or another shocker
		for (int i : PathFinder.NEIGHBOURS8){
			int cell = target.pos + i;
			if (Dungeon.level.distance(cell, thrower.pos) >= 2 && !Dungeon.level.solid[cell]){
				boolean validTarget = true;
				for (ShockerAbility s : thrower.buffs(ShockerAbility.class)){
					if (Dungeon.level.distance(cell, s.shockerPos) < 2){
						validTarget = false;
						break;
					}
				}
				if (validTarget && (targetCell == -1
						|| Dungeon.level.trueDistance(cell, thrower.pos) < Dungeon.level.trueDistance(targetCell, thrower.pos))){
					targetCell = cell;
				}
			}
		}
		
		if (targetCell == -1){
			return false;
		}
		
		final int finalTargetCell = targetCell;
		final ShockerAbility.ShockerItem item = new ShockerAbility.ShockerItem();
		thrower.sprite.zap(finalTargetCell);
		((MissileSprite) thrower.sprite.parent.recycle(MissileSprite.class)).
				reset(thrower.sprite,
						finalTargetCell,
						item,
						new Callback() {
							@Override
							public void call() {
								//同 BombItem：throwingChar 只能在落地这一刻置位，见 throwBomb 里的说明。
								throwingChar = thrower;
								item.onThrow(finalTargetCell);
								thrower.next();
							}
						});
		return true;
	}
	
	public static class ShockerAbility extends Buff {
	
		public int shockerPos;
		private Boolean shockingOrdinals = null;

		/**
		 * 观察者模式下的电场寿命（玩家需求 2026-10-31：「天狗的电手雷只能持续 4 回合」，
		 * 口径 = 第 4 回合末电场**直接清空**，不是自然衰减）。
		 * 原版是无限续：每回合 spreadblob 重新播种，整个 BOSS 房永远带电，AI 没有落脚点。
		 */
		private int life = 4;

		@Override
		public boolean act() {

			if (shockingOrdinals == null){
				shockingOrdinals = Random.Int(2) == 1;
				
				spreadblob();
			} else if (shockingOrdinals){
				
				target.sprite.parent.add(new Lightning(shockerPos - 1 - Dungeon.level.width(), shockerPos + 1 + Dungeon.level.width(), null));
				target.sprite.parent.add(new Lightning(shockerPos - 1 + Dungeon.level.width(), shockerPos + 1 - Dungeon.level.width(), null));
				
				if (Dungeon.level.distance(Dungeon.hero.pos, shockerPos) <= 1){
					Sample.INSTANCE.play( Assets.Sounds.LIGHTNING );
				}
				
				shockingOrdinals = false;
				spreadblob();
			} else {
				
				target.sprite.parent.add(new Lightning(shockerPos - Dungeon.level.width(), shockerPos + Dungeon.level.width(), null));
				target.sprite.parent.add(new Lightning(shockerPos - 1, shockerPos + 1, null));
				
				if (Dungeon.level.distance(Dungeon.hero.pos, shockerPos) <= 1){
					Sample.INSTANCE.play( Assets.Sounds.LIGHTNING );
				}
				
				shockingOrdinals = true;
				spreadblob();
			}

			//观察者模式（玩家需求 2026-10-31）：电场只存在 4 个回合，第 4 回合末直接清空整片电阵。
			//放在 spreadblob 之后：第 4 个回合照常散布，散完立刻清掉 —— 玩家口径「回合末清空」。
			if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active && --life <= 0){
				Blob gas = Dungeon.level.blobs.get(ShockerBlob.class);
				if (gas != null) gas.fullyClear();
				detach();
				return true;
			}

			spend(TICK);
			return true;
		}
		
		private void spreadblob(){
			GameScene.add(Blob.seed(shockerPos, 1, ShockerBlob.class));
			for (int i = shockingOrdinals ? 0 : 1; i < PathFinder.CIRCLE8.length; i += 2){
				if (!Dungeon.level.solid[shockerPos+PathFinder.CIRCLE8[i]]) {
					GameScene.add(Blob.seed(shockerPos + PathFinder.CIRCLE8[i], 2, ShockerBlob.class));
				}
			}
		}
		
		private static final String SHOCKER_POS = "shocker_pos";
		private static final String SHOCKING_ORDINALS = "shocking_ordinals";
		private static final String LIFE = "life";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put( SHOCKER_POS, shockerPos );
			if (shockingOrdinals != null) bundle.put( SHOCKING_ORDINALS, shockingOrdinals );
			bundle.put( LIFE, life );
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			shockerPos = bundle.getInt( SHOCKER_POS );
			if (bundle.contains(SHOCKING_ORDINALS)) shockingOrdinals = bundle.getBoolean( SHOCKING_ORDINALS );
			//旧档没有这个键 → 保持默认 4 回合
			if (bundle.contains(LIFE)) life = bundle.getInt( LIFE );
		}
		
		public static class ShockerBlob extends Blob {
			
			{
				actPriority = BUFF_PRIO - 1;
				alwaysVisible = true;
			}
			
			@Override
			protected void evolve() {

				boolean shocked = false;

				//天狗剧情：友军化天狗的发生器不电击玩家、不扣BOSS挑战分（B路线无友军化天狗，行为不变）
				boolean storyShocker = false;
				for (Mob m : Dungeon.level.mobs){
					if (m instanceof Tengu && ((Tengu) m).storyAlly && m.buff(ShockerAbility.class) != null){
						storyShocker = true;
						break;
					}
				}

				int cell;
				for (int i = area.left; i < area.right; i++){
					for (int j = area.top; j < area.bottom; j++){
						cell = i + j* Dungeon.level.width();
						off[cell] = cur[cell] > 0 ? cur[cell] - 1 : 0;

						if (off[cell] > 0) {
							volume += off[cell];
						}

						if (cur[cell] > 0 && off[cell] == 0){

							shocked = true;

							Char ch = Actor.findChar(cell);
							if (ch != null && !(ch instanceof Tengu) && !(storyShocker && ch == Dungeon.hero)){
								ch.damage(2 + Dungeon.scalingDepth(), new Electricity());

								if (ch == Dungeon.hero){
									Statistics.qualifiedForBossChallengeBadge = false;
									Statistics.bossScores[1] -= 100;
									if (!ch.isAlive()) {
										Dungeon.fail(Tengu.class);
										GLog.n(Messages.get(Electricity.class, "ondeath"));
									}
								}
							}

						}
					}
				}

				if (shocked) Sample.INSTANCE.play( Assets.Sounds.LIGHTNING );
				
			}
			
			@Override
			public void use(BlobEmitter emitter) {
				super.use(emitter);
				
				emitter.pour( SparkParticle.STATIC, 0.10f );
			}
			
			@Override
			public String tileDesc() {
				return Messages.get(this, "desc");
			}
		}
		
		public static class ShockerItem extends Item {
			
			{
				dropsDownHeap = true;
				unique = true;
				
				image = ItemSpriteSheet.TENGU_SHOCKER;
			}
			
			@Override
			public boolean doPickUp(Hero hero, int pos) {
				GLog.w( Messages.get(this, "cant_pickup") );
				return false;
			}
			
			@Override
			protected void onThrow(int cell) {
				super.onThrow(cell);
				ShockerAbility buff;
				if (throwingChar != null){
					buff = Buff.append(throwingChar, ShockerAbility.class);
					throwingChar = null;
				} else {
					buff = Buff.append(curUser, ShockerAbility.class);
				}
				buff.shockerPos = cell;
				buff.spendToWhole(); //to ensure its aligned with blob logic
			}
			
			@Override
			public Emitter emitter() {
				Emitter emitter = new Emitter();
				emitter.pos(5, 5);
				emitter.fillTarget = false;
				emitter.pour(SparkParticle.FACTORY, 0.1f);
				return emitter;
			}
		}
		
	}
}
