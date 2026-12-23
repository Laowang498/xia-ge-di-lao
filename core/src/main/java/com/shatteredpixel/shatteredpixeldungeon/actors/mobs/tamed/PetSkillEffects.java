/*
 * 宝可梦模式·新技能公共结算
 *
 * 扰乱 / 跳砸 / 冲撞 的公共逻辑，宠物与野怪共用。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.Displacement;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BuzzDisturb;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GnollEnergyShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RatReinforceBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RoyalRatRallyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SummonTimer;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBashStanceBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SwiftStepBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HermitCrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldPool;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RoyalRatGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowShieldGoblin;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Bundle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class PetSkillEffects {

	private PetSkillEffects(){}

	private static final Map<Integer, ChainGroup> CHAIN_GROUPS = new HashMap<>();
	private static int nextChainId = 1;
	private static boolean propagatingChain = false;

	private static class ChainGroup {
		final int id = nextChainId++;
		final ArrayList<Char> members = new ArrayList<>();
		int turns = 4;
		float ratio;
		Char caster;
		int slot;
	}

	/** 最近的敌对目标（range 内、视野内优先）。 */
	public static Char nearestEnemy( Char caster, int range ){
		if (caster == null || Dungeon.level == null) return null;
		Char best = null;
		int bestDist = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()){
			if (ch == null || ch == caster || !ch.isAlive()) continue;
			if (ch.alignment == caster.alignment) continue;
			int dist = Dungeon.level.distance( caster.pos, ch.pos );
			if (dist > range) continue;
			if (caster.fieldOfView != null && ch.pos >= 0 && ch.pos < caster.fieldOfView.length
					&& !caster.fieldOfView[ch.pos]) continue;
			if (dist < bestDist){
				best = ch;
				bestDist = dist;
			}
		}
		return best;
	}

	public static boolean hasDisturb( Char ch ){
		if (ch instanceof TamedMob){
			TamedMob pet = (TamedMob)ch;
			return pet.skillAt( 0 ) == PokemonMode.SKILL_DISTURB
					|| pet.skillAt( 1 ) == PokemonMode.SKILL_DISTURB
					|| pet.skillAt( 2 ) == PokemonMode.SKILL_DISTURB;
		}
		if (ch instanceof Mob){
			Mob mob = (Mob)ch;
			return mob.pokeSkillAt( 0 ) == PokemonMode.SKILL_DISTURB
					|| mob.pokeSkillAt( 1 ) == PokemonMode.SKILL_DISTURB
					|| mob.pokeSkillAt( 2 ) == PokemonMode.SKILL_DISTURB;
		}
		return false;
	}

	/** 扰乱：1 格内敌人叠命中削减，并让 1 格内其它苍蝇免费跟唱。 */
	public static void disturb( Char caster ){
		if (caster == null || Dungeon.level == null) return;
		applyBuzz( caster );

		for (Char ch : Actor.chars()){
			if (ch == null || ch == caster || !ch.isAlive()) continue;
			if (ch.alignment != caster.alignment) continue;
			if (Dungeon.level.distance( caster.pos, ch.pos ) > 1) continue;
			String cn = ch.getClass().getSimpleName().toLowerCase();
			if (!cn.contains( "swarm" ) && !cn.contains( "fly" )) continue;
			if (!hasDisturb( ch )) continue;
			applyBuzz( ch );
		}
	}

	private static void applyBuzz( Char center ){
		for (Char ch : Actor.chars()){
			if (ch == null || !ch.isAlive() || ch == center) continue;
			if (ch.alignment == center.alignment) continue;
			if (Dungeon.level.distance( center.pos, ch.pos ) <= 1){
				BuzzDisturb.add( ch, 1 );
			}
		}
		CellEmitter.get( center.pos ).burst( Speck.factory( Speck.STORM ), 4 );
	}

	/** 跳砸：2 格内目标，位移到其身旁、造成物理伤害并击退 1 格。 */
	public static void slam( Char caster, int level ){
		Char target = nearestEnemy( caster, 2 );
		if (target == null) return;

		GameScene.targetedCell( target.pos, TargetedCell.COLOR_PLAYER, 0.35f );
		int from = caster.pos;
		int dest = freeCellNear( target.pos, caster );
		if (dest != target.pos) teleport( caster, dest );

		int min = 4 + Math.round( level * 0.28f );
		int max = 12 + Math.round( level * 0.5f );
		int dmg = Random.NormalIntRange( min, Math.max( min, max ) );
		dmg = PokemonCombat.skillDamage( caster, target, dmg );
		target.damage( dmg, caster );

		CellEmitter.get( target.pos ).burst( Speck.factory( Speck.STAR ), 6 );
		if (target.isAlive()){
			knockback( caster, target );
		}
		castTag( caster, "跳砸!" );
	}

	/** 冲撞：6 格内目标，沿路径伤害所有敌人并击退 1 格。 */
	public static void charge( Char caster, int level ){
		Char target = nearestEnemy( caster, 6 );
		if (target == null) return;

		Ballistica line = new Ballistica( caster.pos, target.pos, Ballistica.STOP_TARGET );
		int from = caster.pos;
		int dest = freeCellNear( target.pos, caster );

		for (int cell : line.path){
			if (cell == caster.pos) continue;
			GameScene.targetedCell( cell, TargetedCell.COLOR_PLAYER, 0.25f );
			Char ch = Actor.findChar( cell );
			if (ch == null || !ch.isAlive() || ch.alignment == caster.alignment || ch == caster) continue;

			int min = 2 + Math.round( level * 0.2f );
			int max = 6 + Math.round( level * 0.4f );
			int dmg = Random.NormalIntRange( min, Math.max( min, max ) );
			dmg = PokemonCombat.skillDamage( caster, ch, dmg );
			ch.damage( dmg, caster );
			if (ch.isAlive()) knockback( caster, ch );
		}

		if (dest != caster.pos) teleport( caster, dest );
		CellEmitter.get( dest ).burst( Speck.factory( Speck.STORM ), 5 );
		castTag( caster, "冲撞!" );
	}

	/** 巨型史莱姆·砸击：下回合跳至指定中心，攻击中心 1 格范围。 */
	public static void giantSlam( Char caster, int level, int center, int slot ){
		if (caster == null || Dungeon.level == null) return;
		if (center < 0) {
			Char target = nearestEnemy( caster, 2 );
			center = target == null ? -1 : target.pos;
		}
		if (center < 0 || Dungeon.level.distance( caster.pos, center ) > 2) return;
		int width = Dungeon.level.width();
		int markX = center % width, markY = center / width;
		for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++){
			int x = markX + dx, y = markY + dy;
			if (x >= 0 && y >= 0 && x < width && y < Dungeon.level.height())
				GameScene.targetedCell( y * width + x, TargetedCell.COLOR_ENEMY, 0.35f );
		}
		GiantSlamPending b = Buff.affect( caster, GiantSlamPending.class );
		b.center = center;
		b.level = Math.max( 1, level );
		b.slot = slot;
		castTag( caster, "砸击!" );
	}

	/** 为了鼠王：移动速度 +50%，持续 4 回合。 */
	public static void ratKingRally( Char caster ){
		RoyalRatRallyBuff.apply( caster );
		castTag( caster, "为了鼠王!" );
	}

	/** 支援我：开始 45 回合增援窗口。 */
	public static void ratReinforce( Char caster, int slot ){
		RatReinforceBuff.apply( caster, slot );
		castTag( caster, "支援我!" );
	}

	/** 骨粉：基于自身等级提高最大防御。 */
	public static void boneDust( Char caster, int level ){
		HardenArmor.apply( caster, 3 + Math.round( Math.max( 1, level ) * 0.3f ), 3 );
		castTag( caster, "骨粉!" );
	}

	/** 性感露骨：魅惑范围内最近敌人 3 回合。 */
	public static void seductive( Char caster ){
		Char target = nearestEnemy( caster, 3 );
		if (target == null) return;
		Charm charm = Buff.affect( target, Charm.class, 3f );
		charm.object = caster.id();
		castTag( caster, "魅惑!" );
	}

	/** 锁链：拉墙或拉敌人。目标格由技能按钮手动指定，自动施法时取最近敌人。 */
	public static void chainPull( Char caster, int cell ){
		if (Dungeon.level == null) return;
		if (cell < 0){
			Char target = nearestEnemy( caster, 6 );
			cell = target == null ? -1 : target.pos;
		}
		if (cell < 0 || Dungeon.level.distance( caster.pos, cell ) > 6) return;
		Char target = Actor.findChar( cell );
		if (target != null && target != caster && target.isAlive() && target.alignment != caster.alignment){
			int dest = freeCellNear( caster.pos, target );
			if (dest >= 0 && dest != target.pos) teleport( target, dest );
			Buff.affect( target, Cripple.class, 4f );
			castTag( caster, "锁链!" );
			return;
		}
		if (Dungeon.level.passable[cell]) return;
		int dest = freeCellNear( cell, caster );
		if (dest >= 0) teleport( caster, dest );
		castTag( caster, "锁链!" );
	}

	/** 铁索连环：把目标格附近最多 3 名敌人放入同一传导组。 */
	public static void chainLink( Char caster, int cell, int level ){
		chainLink( caster, cell, level, 0 );
	}

	public static void chainLink( Char caster, int cell, int level, int slot ){
		if (Dungeon.level == null) return;
		if (cell < 0){
			Char target = nearestEnemy( caster, 4 );
			cell = target == null ? -1 : target.pos;
		}
		if (cell < 0 || Dungeon.level.distance( caster.pos, cell ) > 4) return;
		ArrayList<Char> targets = new ArrayList<>();
		for (Char ch : Actor.chars()){
			if (ch == null || !ch.isAlive() || ch.alignment == caster.alignment) continue;
			if (Dungeon.level.distance( cell, ch.pos ) <= 1 && Dungeon.level.distance( caster.pos, ch.pos ) <= 4){
				targets.add( ch );
			}
		}
		if (targets.isEmpty()) return;
		//编译修复：cell 在上方可能被重新赋值，lambda 只能捕获 effectively final，先落一个 final 快照
		final int originCell = cell;
		targets.sort( Comparator.comparingInt( ch -> Dungeon.level.distance( originCell, ch.pos ) ) );
		ChainGroup group = new ChainGroup();
		group.ratio = 0.30f + Math.max( 1, level ) * 0.004f;
		group.caster = caster;
		group.slot = slot;
		for (int i = 0; i < Math.min( 3, targets.size() ); i++) group.members.add( targets.get(i) );
		CHAIN_GROUPS.put( group.id, group );
		for (Char target : group.members){
			ChainLinkBuff buff = Buff.affect( target, ChainLinkBuff.class );
			buff.groupId = group.id;
		}
		castTag( caster, "铁索连环!" );
	}

	/** 附金打击：按当前攻击力计算下一次金属性附伤。 */
	public static void goldStrike( Char caster, int level ){
		int attack = Math.max( 1, caster.damageRoll() );
		int min = 1 + Math.round( attack * 0.1f );
		int max = 3 + Math.round( Math.max( 1, level ) * 0.1f + attack * 0.25f );
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PokeStrikeBuff
				.applyRange( caster, 1, min, Math.max( min, max ), PetElement.METAL );
		castTag( caster, "附金打击!" );
	}

	/** 支援我召唤一只宝可梦模式盟友皇家老鼠守卫。 */
	public static void summonRoyalRatGuard( Char caster, int wave ){
		if (Dungeon.level == null || caster == null || !caster.isAlive()) return;
		int cell = -1;
		int best = Integer.MAX_VALUE;
		for (int c = 0; c < Dungeon.level.length(); c++){
			if (!Dungeon.level.passable[c] || Actor.findChar( c ) != null) continue;
			int dist = Dungeon.level.distance( caster.pos, c );
			if (dist < 5 || dist >= best) continue;
			cell = c;
			best = dist;
		}
		if (cell < 0) cell = freeCellNear( caster.pos, caster );
		if (cell < 0) return;
		RoyalRatGuard guard = new RoyalRatGuard();
		guard.alignment = Char.Alignment.ALLY;
		guard.state = guard.HUNTING;
		guard.pos = cell;
		guard.applyReinforcement( wave );
		GameScene.add( guard );
		Dungeon.level.occupyCell( guard );
		Buff.affect( guard, SummonTimer.class ).setLeft( 45f );
		guard.beckon( caster.pos );
	}

	public static void teleport( Char ch, int to ){
		if (ch == null || Dungeon.level == null || to < 0 || to >= Dungeon.level.length()) return;
		int from = ch.pos;
		if (from == to) return;
		ch.pos = to;
		if (ch.sprite != null){
			ch.sprite.place( to );
			ch.sprite.jump( from, to, null );
		}
		Displacement.notify( ch, from, to );
	}

	public static void knockback( Char source, Char victim ){
		if (source == null || victim == null || !victim.isAlive()) return;
		Ballistica push = new Ballistica( source.pos, victim.pos, Ballistica.PROJECTILE );
		WandOfBlastWave.throwChar( victim, push, 1, false, false, source );
	}

	// ==================== 盾系技能公共结算 ====================

	/** 燃盾打击的护盾消耗量。 */
	public static int shieldBurnCost( int level ){
		return 5 + Math.round( Math.max( 1, level ) * 0.5f );
	}

	/** 是否持盾：雪原持盾哥布林/宠物实体盾看盾池，其余看护盾 Buff。 */
	public static boolean hasUsableShield( Char ch ){
		if (ch == null) return false;
		//宠物实体盾牌（ShieldPool）：持盾怪捕获后仍按盾牌口径，不是护盾 Buff
		if (ch instanceof TamedMob){
			ShieldPool petShield = ((TamedMob)ch).shieldPool();
			if (petShield != null) return !petShield.broken();
		}
		if (ch instanceof SnowShieldGoblin){
			SnowShieldGoblin goblin = (SnowShieldGoblin)ch;
			if (!goblin.shieldBroken()) return true;
		}
		return ShieldBuff.totalShielding( ch ) > 0;
	}

	/** 消耗护盾，返回实际消耗量（不会溢出到生命）。 */
	public static int consumeShield( Char ch, int amount ){
		if (ch == null || amount <= 0) return 0;

		//宠物实体盾牌：优先扣盾池耐久；没有盾池的宠物（如豺狼重盾手）继续走护盾 Buff
		if (ch instanceof TamedMob){
			ShieldPool pool = ((TamedMob)ch).shieldPool();
			if (pool != null){
				int before = pool.hp();
				pool.applyFlatShieldDamage( amount );
				((TamedMob)ch).syncSkillCooldowns();
				return Math.max( 0, before - pool.hp() );
			}
		}

		if (ch instanceof SnowShieldGoblin){
			ShieldPool pool = ((SnowShieldGoblin)ch).shieldPool();
			if (pool == null) return 0;
			int before = pool.hp();
			pool.applyFlatShieldDamage( amount );
			return Math.max( 0, before - pool.hp() );
		}

		int before = ShieldBuff.totalShielding( ch );
		ShieldBuff.burnShield( ch, amount );
		return Math.max( 0, before - ShieldBuff.totalShielding( ch ) );
	}

	/** 自动把全部护盾转移给 4 格内没有护盾的友军（含玩家）。 */
	public static boolean autoTransferShield( Char caster, int range ){
		if (caster == null || Dungeon.level == null) return false;

		int amount = ShieldBuff.totalShielding( caster );
		if (amount <= 0) return false;

		Char best = null;
		int bestDist = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()){
			if (ch == null || ch == caster || !ch.isAlive()) continue;
			if (ch.alignment != caster.alignment) continue;
			int dist = Dungeon.level.distance( caster.pos, ch.pos );
			if (dist > range) continue;
			//只转移给真正需要保护的目标，避免把自身护盾白白送走
			if (ch.HP >= ch.HT) continue;
			if (ShieldBuff.totalShielding( ch ) > 0) continue;
			//宠物实体盾牌未碎：已有盾，不再接收护盾转移
			if (ch instanceof TamedMob){
				ShieldPool petShield = ((TamedMob)ch).shieldPool();
				if (petShield != null && !petShield.broken()) continue;
			}
			if (ch instanceof SnowShieldGoblin && !((SnowShieldGoblin)ch).shieldBroken()) continue;
			if (dist < bestDist){
				best = ch;
				bestDist = dist;
			}
		}
		if (best == null) return false;

		ShieldBuff.burnShield( caster, amount );
		GnollEnergyShieldBuff sb = Buff.affect( best, GnollEnergyShieldBuff.class );
		sb.setValue( sb.shielding() + amount );

		CellEmitter.get( best.pos ).burst( Speck.factory( Speck.STAR ), 5 );
		castTag( caster, "护盾转移!" );
		return true;
	}

	/** 技能施放前置条件（野怪与宠物共用）。 */
	public static boolean canCast( Char caster, int skillId, int level ){
		return castBlockReason( caster, skillId, level ) == null;
	}

	/** 手动选格技能的目标合法性检查。 */
	public static boolean isManualTargetValid( Char caster, int skillId, int cell ){
		if (caster == null || Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()) return false;
		int range = PetSkillDef.of( skillId ).range;
		if (Dungeon.level.distance( caster.pos, cell ) > range) return false;
		if (skillId == PokemonMode.SKILL_GIANT_SLAM){
			return Dungeon.level.passable[cell] && !Dungeon.level.solid[cell];
		}
		if (skillId == PokemonMode.SKILL_CHAIN_PULL){
			Char target = Actor.findChar( cell );
			return (target != null && target.isAlive() && target.alignment != caster.alignment)
					|| !Dungeon.level.passable[cell];
		}
		if (skillId == PokemonMode.SKILL_CHAIN_LINK){
			for (Char ch : Actor.chars()){
				if (ch != null && ch.isAlive() && ch.alignment != caster.alignment
						&& Dungeon.level.distance( cell, ch.pos ) <= 1
						&& Dungeon.level.distance( caster.pos, ch.pos ) <= range) return true;
			}
			return false;
		}
		return true;
	}

	/** 技能不能释放的具体原因；null = 可以释放。 */
	public static String castBlockReason( Char caster, int skillId, int level ){
		if (caster == null) return "无法释放技能。";

		if (skillId == PokemonMode.SKILL_SWIFT_STEP){
			return caster.buff( SwiftStepBuff.class ) != null ? "迅捷步伐仍在持续。" : null;
		}
		if (skillId == PokemonMode.SKILL_RAT_KING_RALLY){
			return caster.buff( RoyalRatRallyBuff.class ) != null ? "为了鼠王仍在持续。" : null;
		}
		if (skillId == PokemonMode.SKILL_RAT_REINFORCE){
			return caster.buff( RatReinforceBuff.class ) != null ? "支援警报仍在持续。" : null;
		}
		if (skillId == PokemonMode.SKILL_SHIELD_REBUILD){
			return hasUsableShield( caster ) ? "已经有护盾，无需重构。" : null;
		}
		if (skillId == PokemonMode.SKILL_SHIELD_BURN){
			int cost = shieldBurnCost( level );
			int have = ShieldBuff.totalShielding( caster );
			return have < cost ? "护盾不足（需要 " + cost + "，当前 " + have + "）。" : null;
		}
		if (skillId == PokemonMode.SKILL_SHIELD_BASH){
			if (!hasUsableShield( caster )) return "没有可用的盾牌。";
			if (caster.buff( ShieldBashStanceBuff.class ) != null) return "盾击防反仍在持续。";
			return null;
		}
		if (skillId == PokemonMode.SKILL_VIGOR){
			return caster.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TempHpBuff.class ) != null
					? "强化体魄仍在持续。" : null;
		}
		if (skillId == PokemonMode.SKILL_WEAR_ARMOR){
			if (Dungeon.hero == null || Dungeon.hero.belongings == null
					|| Dungeon.hero.belongings.armor == null){
				return "玩家没有装备护甲。";
			}
			return caster.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BorrowedArmorBuff.class ) != null
					? "已经穿戴了护甲。" : null;
		}
		return null;
	}

	/** 乱棍击打：对目标快速攻击 3 次，每次 30% 伤害 / 30% 攻击特效。 */
	public static void flurry( Char caster, Char target ){
		if (caster == null || target == null) return;
		for (int i = 0; i < 3; i++){
			if (!target.isAlive()) break;
			float prev = caster.attackProcScale;
			caster.attackProcScale = 0.3f;
			try {
				caster.attack( target, 0.3f, 0f, 1f );
			} finally {
				caster.attackProcScale = prev;
			}
			CellEmitter.get( target.pos ).burst( Speck.factory( Speck.STAR ), 2 );
		}
		castTag( caster, "乱棍击打!" );
	}

	/** 盾击防反：结束姿态，反击一次土属性伤害并击退；撞墙则麻痹 1 回合。 */
	public static void shieldBashCounter( Char caster, Char attacker ){
		if (countering) return;
		if (caster == null || attacker == null || !attacker.isAlive() || !caster.isAlive()) return;
		if (!ShieldBashStanceBuff.consume( caster )) return;

		countering = true;
		try {
			int base = Math.max( 1, caster.damageRoll() );
			int dmg = elementDamage( caster, attacker, base, PetElement.EARTH );
			if (dmg > 0){
				attacker.damage( dmg, caster );
			}
			CellEmitter.get( attacker.pos ).burst( Speck.factory( Speck.STAR ), 4 );
			if (attacker.isAlive()){
				knockbackOrParalyze( caster, attacker );
			}
			castTag( caster, "盾击!" );
		} finally {
			countering = false;
		}
	}

	/** 反击/技能专用元素伤害（吃属性克制与技能增幅）。 */
	public static int elementDamage( Char attacker, Char target, int base, PetElement element ){
		if (base <= 0) return 0;
		float mul = PetElement.skillDamageMultiplier( element, PetElement.ofChar( target ) );
		int dmg = Math.max( 1, Math.round( base * mul ) );
		dmg = PokemonCombat.skillDamage( attacker, target, dmg );
		if (attacker instanceof TamedMob && mul > 1f){
			((TamedMob)attacker).showPetTag( "克制!" );
		}
		ChainLinkBuff.propagate( target, dmg, element );
		return Math.max( 0, dmg );
	}

	/** 巨型史莱姆砸击的延迟落点。 */
	public static class GiantSlamPending extends Buff {
		private int center = -1;
		private int level = 1;
		private int slot = 0;
		private boolean armed = false;
		{ type = buffType.POSITIVE; announced = true; }
		@Override public boolean act(){
			if (!armed){ armed = true; spend( TICK ); return true; }
			Char caster = target;
			detach();
			if (caster == null || !caster.isAlive() || Dungeon.level == null) return true;
			int dest = freeCellNear( center, caster );
			if (dest >= 0) teleport( caster, dest );
			int attack = Math.max( 1, caster.damageRoll() );
			int min = 3 + Math.round( level * 0.2f + attack * 0.5f );
			int max = 8 + Math.round( level * 0.45f + attack );
			int w = Dungeon.level.width();
			int cx = center % w, cy = center / w;
			for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++){
				int x = cx + dx, y = cy + dy;
				if (x < 0 || y < 0 || x >= w || y >= Dungeon.level.height()) continue;
				Char ch = Actor.findChar( y * w + x );
				if (ch == null || !ch.isAlive() || ch.alignment == caster.alignment) continue;
				int dmg = Random.NormalIntRange( min, Math.max( min, max ) );
				dmg = PokemonCombat.skillDamage( caster, ch, dmg );
				ChainLinkBuff.propagate( ch, dmg, PetElement.EARTH );
				ch.damage( dmg, caster );
			}
			if (caster instanceof TamedMob) ((TamedMob)caster).syncSkillCooldowns();
			return true;
		}
		@Override public int icon(){ return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.TARGETED; }
		@Override public String desc(){ return "下回合跳至标记区域砸击。"; }
		@Override public void storeInBundle( Bundle b ){
			super.storeInBundle( b ); b.put( "giant_slam_center", center ); b.put( "giant_slam_level", level );
			b.put( "giant_slam_slot", slot ); b.put( "giant_slam_armed", armed );
		}
		@Override public void restoreFromBundle( Bundle b ){
			super.restoreFromBundle( b ); center = b.getInt( "giant_slam_center" ); level = b.getInt( "giant_slam_level" );
			slot = b.getInt( "giant_slam_slot" ); armed = b.getBoolean( "giant_slam_armed" );
		}
	}

	/** 铁索连环的传导标记。 */
	public static class ChainLinkBuff extends Buff {
		private int groupId = 0;
		private int left = 4;
		{ type = buffType.NEGATIVE; announced = true; }
		@Override public boolean act(){
			ChainGroup group = CHAIN_GROUPS.get( groupId );
			if (group == null || --left <= 0){
				if (group != null && group.members.stream().filter( ch -> ch != null && ch.buff( ChainLinkBuff.class ) != null ).count() <= 1){
					CHAIN_GROUPS.remove( groupId );
					if (group.caster instanceof TamedMob){
						((TamedMob)group.caster).setSkillCd( group.slot, 50 );
						((TamedMob)group.caster).syncSkillCooldowns();
					} else if (group.caster instanceof Mob){
						((Mob)group.caster).pokeSetCd( group.slot, 50 );
					}
				}
				detach();
			} else spend( TICK );
			return true;
		}
		@Override public int icon(){ return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.TARGETED; }
		@Override public String desc(){ return "铁索连环，剩余 " + Math.max( 1, left ) + " 回合。"; }
		public static void propagate( Char source, int damage, PetElement element ){
			if (propagatingChain || source == null || damage <= 0 || element == null) return;
			ChainLinkBuff marker = source.buff( ChainLinkBuff.class );
			if (marker == null) return;
			ChainGroup group = CHAIN_GROUPS.get( marker.groupId );
			if (group == null) return;
			propagatingChain = true;
			try {
				int transfer = Math.max( 1, Math.round( damage * group.ratio ) );
				for (Char target : group.members){
					if (target == source || target == null || !target.isAlive()) continue;
					int dealt = PokemonCombat.skillDamage( source, target, transfer );
					target.damage( dealt, source );
				}
			} finally { propagatingChain = false; }
		}
		@Override public void storeInBundle( Bundle b ){ super.storeInBundle( b ); b.put( "chain_link_group", groupId ); b.put( "chain_link_left", left ); }
		@Override public void restoreFromBundle( Bundle b ){ super.restoreFromBundle( b ); groupId = b.getInt( "chain_link_group" ); left = b.contains( "chain_link_left" ) ? b.getInt( "chain_link_left" ) : 4; }
	}

	/** 击退 1 格；正后方是墙/不可通行格时改为麻痹 1 回合。 */
	public static void knockbackOrParalyze( Char source, Char victim ){
		if (Dungeon.level == null || source == null || victim == null || !victim.isAlive()) return;

		int w = Dungeon.level.width();
		int dx = Integer.compare( victim.pos % w, source.pos % w );
		int dy = Integer.compare( victim.pos / w, source.pos / w );
		int dest = victim.pos + dx + dy * w;

		boolean wall = dest < 0 || dest >= Dungeon.level.length()
				|| !Dungeon.level.passable[dest] || Dungeon.level.solid[dest];
		if (wall){
			Buff.affect( victim, Paralysis.class, 1f );
			if (victim.sprite != null){
				victim.sprite.showStatus( CharSprite.NEGATIVE, "麻痹" );
			}
			CellEmitter.get( victim.pos ).burst( Speck.factory( Speck.STAR ), 3 );
		} else {
			knockback( source, victim );
		}
	}

	/** 防反递归保护：盾击反击不再触发对方的盾击。 */
	private static boolean countering = false;

	// ==================== 白鼠 / 寄居蟹新技能 ====================

	/** 强化体魄：30 点临时生命。 */
	public static boolean vigor( Char caster, int slot ){
		boolean ok = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TempHpBuff
				.apply( caster, slot );
		if (ok) castTag( caster, "强化体魄!" );
		return ok;
	}

	/** 心智扰乱：3 格内最近单位虚弱 + 易伤 3 回合。 */
	public static void mindDisrupt( Char caster ){
		Char target = nearestEnemy( caster, 3 );
		if (target == null) return;
		float dur = 3f;
		Buff.affect( target, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness.class,
				dur * PokemonCombat.debuffDurationFactor( target,
						com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness.class ) );
		Buff.affect( target, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable.class,
				dur * PokemonCombat.debuffDurationFactor( target,
						com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable.class ) );
		CellEmitter.get( target.pos ).burst( Speck.factory( Speck.STAR ), 4 );
		castTag( caster, "心智扰乱!" );
	}

	/** 吐泥：2 格内最近敌人减速，基础 50%，每 10 级 +10%，至多 80%。 */
	public static void mudSpit( Char caster, int level ){
		Char target = nearestEnemy( caster, 2 );
		if (target == null) return;
		int pct = 50 + 10 * (Math.max( 1, level ) / 10);
		pct = Math.max( 0, Math.min( 80, pct ) );
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MudSlowBuff.apply( target, pct );
		CellEmitter.get( target.pos ).burst( Speck.factory( Speck.DUST ), 5 );
		castTag( caster, "吐泥!" );
	}

	/** 土元素之击：2 回合内下一次命中附加土属性伤害。 */
	public static void earthStrike( Char caster, int level ){
		int def = maxDefense( caster );
		int min = 1 + Math.round( Math.max( 1, level ) * 0.12f + def * 0.17f );
		int max = 3 + Math.round( Math.max( 1, level ) * 0.2f + def * 0.4f );
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PokeStrikeBuff
				.applyRange( caster, 2, min, max, PetElement.EARTH );
		castTag( caster, "土元素之击!" );
	}

	/** 穿戴护甲：借用玩家护甲 5 回合。 */
	public static boolean wearArmor( Char caster ){
		boolean ok = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BorrowedArmorBuff
				.apply( caster );
		if (ok) castTag( caster, "穿戴护甲!" );
		return ok;
	}

	/** 最大防御（面板意义上的上限）：宠物/寄居蟹按基础最大 DR + 借来的护甲。 */
	public static int maxDefense( Char ch ){
		if (ch instanceof TamedMob) return ((TamedMob)ch).maxDefense();
		if (ch instanceof HermitCrab) return ((HermitCrab)ch).maxDefense();
		return Math.max( 0, ch == null ? 0 : ch.drRoll() );
	}

	public static int freeCellNear( int cell, Char self ){
		if (Dungeon.level == null) return cell;
		if (cell >= 0 && cell < Dungeon.level.length()
				&& Dungeon.level.passable[cell] && Actor.findChar( cell ) == null){
			return cell;
		}
		for (int i : PathFinder.NEIGHBOURS8){
			int c = cell + i;
			if (c >= 0 && c < Dungeon.level.length()
					&& Dungeon.level.passable[c]
					&& (Actor.findChar( c ) == null || Actor.findChar( c ) == self)){
				return c;
			}
		}
		return cell;
	}

	private static void castTag( Char caster, String text ){
		if (caster instanceof TamedMob){
			((TamedMob)caster).showPetTag( text );
		}
	}
}
