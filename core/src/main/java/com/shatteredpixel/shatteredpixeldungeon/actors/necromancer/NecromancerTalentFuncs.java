/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 亡灵术士天赋效果统一调度。所有亡灵术士专有天赋的效果实现都集中于此，
 * 由各系统钩子调用：
 * - onWandHit      ：DarkWand 远程命中附加效果（查理的低语 / 恐惧交战判定）
 * - onWandCurseHit ：任意法杖远程命中施加诅咒（Wand.wandProc 统一触发，NC_CURSE）
 * - onMeleeHit     ：Char.attack 近战命中（诅咒之刃 / VEIL_STEAL / NC_CURSE / 恐惧增生击杀恐慌）
 * - onCurseKill    ：Mob.die 诅咒致死（灵魂吞噬 / 女巫恶性传播 / 维嘉亡灵召唤记录）
 * - onFearGrowthBonus：近战命中对低血量敌人附加额外物理伤害（NC_FEAR_GROWTH 恐惧增生，BOSS无效）
 * - onFloorDescend ：进入新楼层（乌鸦视野 / 药水大师刷新药水）
 * - onHeroKill     ：角色击杀（乌鸦视野+2 / 药水大师能量）
 * - onHeroAct      ：回合开始（维嘉亡灵召唤计时）
 * - onNegativeBuffApplied：施加负面效果时（诲语 / 恶性传播T2）
 * - onAttackDamage ：被诅咒的敌对单位造成的物理伤害（VEIL_QUELL 暗影压制）
 * - onVikjaWitherAttack：凋零（维嘉，对敌伤害×负面效果数）
 * - onWitchCurseKill：女巫诅咒（死于诅咒/黑暗权杖的敌人为黑暗权杖回充能+命中强化）
 * - onPainLinkDamage：痛苦连锁（诅咒单位伤害均摊）
 * - onDarkShieldBlock：黑暗之盾（抵挡远程/陷阱伤害）
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.necromancer;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Curse;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CurveView;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CrowSight;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DarkShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DyingCounterShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LegionMightBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.NecromancerAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.NecromancerStaffEmpower;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShadowStep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulShardFound;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SummonTimer;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WhisperShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WitchCurseCooldown;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.AcidZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalWisp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Eye;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Shaman;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogFist;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DarkShopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.EnergyCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SoulShard;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfParalyticGas;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.BlizzardBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.ShockingBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfCorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShroudingFog;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfStormClouds;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.AnestheticPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.MireBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.SwampBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.SwampPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.ToxicRingElixir;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.DarkWand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkStaff;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.DarkRealmRoom;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;

public class NecromancerTalentFuncs {

	public static boolean isNecromancer(Hero hero){
		//本职业，或经"蜕变秘卷"获得亡灵术士天赋的其他职业（各效果内部再按 hasTalent 判定）
		return hero != null && hero.isClassOrMeta(HeroClass.NECROMANCER);
	}

	//=================================================================
	//恐惧增生"交战回合"追踪
	//=================================================================
	//记录"最后一次被近战/诅咒命中"的全局回合(Dungeon.turn)，
	//用于判定击杀是否发生在"交战2回合内"。键为目标的 id()。
	//仅用于内存闪存，不跨存档保存（楼层内有效即可）。
	private static final java.util.HashMap<Integer,Integer> lastFearHitTurn = new java.util.HashMap<>();

	//追踪归属：英雄实例或楼层变化即视为"换了上下文"，旧追踪一律作废
	//（原实现只在进新楼层清理，新开一局/回撤时旧 id 追踪会残留）
	private static Hero fearTrackOwner = null;
	private static int fearTrackDepth = -1;

	private static void ensureFearTrackingFresh(){
		if (fearTrackOwner != Dungeon.hero || fearTrackDepth != Dungeon.depth){
			lastFearHitTurn.clear();
			fearTrackOwner = Dungeon.hero;
			fearTrackDepth = Dungeon.depth;
		}
	}

	//记录本回合对该目标造成了近战伤害（交战）
	private static void noteFearHit(Char enemy){
		if (enemy == null || enemy.id() == -1) return;
		ensureFearTrackingFresh();
		lastFearHitTurn.put(enemy.id(), (int)Actor.now());
	}

	//判定：该目标最后一次被命中是否在"最近2回合内"（含本回合）
	private static boolean inCombatTwoTurns(Char enemy){
		if (enemy == null) return false;
		ensureFearTrackingFresh();
		Integer last = lastFearHitTurn.get(enemy.id());
		return last != null && ((int)Actor.now() - last) <= 2;
	}

	//清理：进入新楼层时失效旧追踪（避免旧怪残留干扰）
	private static void clearFearHitTracking(){
		lastFearHitTurn.clear();
	}

	//法杖远程命中·附加效果（黑暗权杖普通飞弹专用）：查理的低语 + 恐惧增生交战判定。
//注：诅咒天赋(NC_CURSE)已改为在 Wand.wandProc 中统一触发，对所有法杖生效，此处不再处理，避免重复。
	public static void onWandHit(Hero hero, Char enemy){
		onHitUndetected( hero, enemy );
		//法杖远程命中(施加诅咒)也算"交战"，计入恐惧增生2回合判定
		noteFearHit(enemy);
	}

	//诅咒天赋（NC_CURSE）：任意法杖远程攻击命中敌人时施加诅咒。
//统一由 Wand.wandProc 触发，覆盖所有法杖（含黑暗权杖/元素魔杖/被诅咒法杖等）。
	public static void onWandCurseHit(Hero hero, Char enemy){
		if (enemy == null || !enemy.isAlive()) return;
		if (enemy == hero || enemy.alignment == Char.Alignment.ALLY) return;
		if (!isNecromancer(hero)) return;

		if (!hero.hasTalent(Talent.NC_CURSE)) return;
		int pts = hero.pointsInTalent(Talent.NC_CURSE);
		int layers = (pts >= 2) ? Random.IntRange(3,5) : Random.IntRange(2,4);
		float dur   = (pts >= 2) ? 12f : 8f; //诅咒回合：8/12
		Curse c = Buff.affect(enemy, Curse.class);
		//目标免疫诅咒/已死亡/阶段转换会拒绝附加（返回实例target为null），跳过防止NPE
		if (c != null && c.target != null){
			c.curse(layers, dur);
			//恶性传播+2/+3：施加诅咒时触发诅咒爆发
			onHeroAppliedCurse(enemy);
		}
	}

	//近战命中：诅咒之刃（任意武器附带诅咒）+ NC_CURSE(DarkStaff 对诅咒目标+1层)
	public static void onMeleeHit(Hero hero, Char enemy, int dmg){
		if (!isNecromancer(hero)) return;

		//恐惧增生：记录本回合对该敌造成伤害——仅"交战2回合内击杀"才触发
		//（交战=该敌曾几何时被近战/诅咒击中，最后一次命中距击杀不超过2回合）
		noteFearHit(enemy);

		//恐惧增生：近战击杀敌人（且2回合内交战）后，恐惧至多N个索敌自身的敌人
		if (enemy != null && !enemy.isAlive() && inCombatTwoTurns(enemy)){
			fearGrowthOnKill(hero);
		}

		//「攻击特效」门控：多段攻击的"无特效额外段"（suppressAttackProc=true）不再触发
		//诅咒之刃 / 切割诅咒 / 黑暗权杖+2 / 泣血；恐惧增生"交战追踪"已在上方完成，不受影响。
		if (hero.suppressAttackProc) return;

		//诅咒之刃（女巫/维嘉共用）：任意武器近战命中附带1/1/2层诅咒4/6/6回合；武器带诅咒额外2~4/3~5/4~6层（2026-10-11 玩家设定，原3~5/4~7/5~9）
		if ((hero.subClass == HeroSubClass.NECROMANCER_WITCH || hero.subClass == HeroSubClass.NECROMANCER_VIKJA)
				&& hero.hasTalent(Talent.NC_WITCH_CURSED_BLADE)
				&& enemy != null && enemy.isAlive()){
			int bpts  = hero.pointsInTalent(Talent.NC_WITCH_CURSED_BLADE);
			int blayers = (bpts >= 3) ? 2 : 1;
			float bdur  = (bpts >= 2) ? 6f : 4f; //+1:4回合 +2:6回合 +3:6回合
			Curse cb = Buff.affect(enemy, Curse.class);
			if (cb != null && cb.target != null){
				cb.curse(blayers, bdur);
				if (hero.belongings.weapon != null && hero.belongings.weapon.cursed){
					int extra = (bpts >= 3) ? Random.IntRange(4, 6)
							: (bpts >= 2) ? Random.IntRange(3, 5)
							: Random.IntRange(2, 4);
					cb.curse(extra, bdur);
				}
				//恶性传播+2/+3：施加诅咒时触发诅咒爆发
				onHeroAppliedCurse(enemy);
			}
		}

		//切割诅咒（诅咒天赋选择仪式匕首后转化而来）：
		//仅仪式匕首近战命中触发，+1施加1~2层诅咒3回合；+2施加1~3层诅咒4回合，25%概率附加流血
		if (hero.hasTalent(Talent.NC_CURSE_CUT)
				&& hero.belongings.weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RitualDagger
				&& enemy != null && enemy.isAlive()){
			int cutPts = hero.pointsInTalent(Talent.NC_CURSE_CUT);
			int layers = (cutPts >= 2) ? Random.IntRange(1, 3) : Random.IntRange(1, 2);
			float dur = (cutPts >= 2) ? 4f : 3f;
			Curse cc = Buff.affect(enemy, Curse.class);
			if (cc != null && cc.target != null){
				cc.curse(layers, dur);
				if (cutPts >= 2 && Random.Int(4) == 0){
					com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding bleed = Buff.affect(enemy, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding.class);
					if (bleed != null && bleed.target != null) bleed.set(3);
				}
				//恶性传播+2/+3：施加诅咒时触发诅咒爆发
				onHeroAppliedCurse(enemy);
			}
		}

		//泣血的仪式匕首（5级+）：击杀敌人恢复1%最大生命（至少1点）
		if (hero.belongings.weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RitualDagger
				&& enemy != null && !enemy.isAlive()){
			((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RitualDagger) hero.belongings.weapon)
					.onMeleeKill(hero, enemy);
		}

		if (hero.pointsInTalent(Talent.NC_CURSE) < 2) return;
		if (!(hero.belongings.weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkStaff)) return;
		Curse c = enemy.buff(Curse.class);
		if (c != null){
			c.curse(1, 2f);
			//恶性传播+2/+3：施加诅咒时触发诅咒爆发
			onHeroAppliedCurse(enemy);
		}
	}

	//凋零（维嘉）：对拥有负面效果的目标造成的任意攻击伤害提升
	public static int onVikjaWitherAttack(Hero hero, Char enemy, int dmg){
		if (!isNecromancer(hero) || hero.subClass != HeroSubClass.NECROMANCER_VIKJA) return dmg;
		if (!hero.hasTalent(Talent.NC_VIKJA_WITHER)) return dmg;
		if (enemy == null || !enemy.isAlive()) return dmg;

		int negativeCount = 0;
		for (Buff b : enemy.buffs()){
			if (b.type == Buff.buffType.NEGATIVE) negativeCount++;
		}
		if (negativeCount <= 0) return dmg;

		int pts = hero.pointsInTalent(Talent.NC_VIKJA_WITHER);
		float per = (pts >= 3) ? 0.15f : (pts >= 2) ? 0.12f : 0.08f; //+1:+8% +2:+12% +3:+15%
		dmg = (int)(dmg * (1f + per * negativeCount));
		return dmg;
	}

	//女巫诅咒（女巫T3）：死于诅咒或黑暗权杖远程攻击的敌人为黑暗权杖恢复1层充能
	//（冷却门控整体：+1=16回合 / +2=8回合 / +3=6回合；有冷却则本次击杀不触发任何效果）
	//+2/+3 同时授予"下次施法法杖等级+1/+2"的强化
	public static void onWitchCurseKill(Hero hero, Mob victim, Object cause){
		if (!isNecromancer(hero) || hero.subClass != HeroSubClass.NECROMANCER_WITCH) return;
		if (!hero.hasTalent(Talent.NC_WITCH_CURSE)) return;
		//不对本就是召唤物/非战斗单位的击杀起效（与亡灵召唤判定一致）
		if (victim == null
				|| victim instanceof SummonedSkeleton
				|| victim.buff(NecromancerAlly.class) != null) return;
		if (victim.EXP <= 0 || victim.maxLvl <= 0) return;

		boolean byCurse    = (cause instanceof Curse);
		boolean byDarkWand = (cause instanceof DarkWand);
		if (!byCurse && !byDarkWand) return;

		//冷却门控整体：冷却期间击杀不触发
		if (hero.buff(WitchCurseCooldown.class) != null) return;

		int pts = hero.pointsInTalent(Talent.NC_WITCH_CURSE);

		//为黑暗权杖恢复1层充能
		DarkStaff staff = hero.belongings.getItem(DarkStaff.class);
		if (staff != null){
			staff.gainCharge(1f);
			GLog.p(Messages.get(NecromancerTalentFuncs.class, "witch_curse_charge"));
		}

		//+2/+3：下次施放法杖等级+1/+2
		if (pts >= 2){
			NecromancerStaffEmpower.apply(hero, pts >= 3 ? 2 : 1);
			GLog.p(Messages.get(NecromancerTalentFuncs.class, "witch_curse_empower"));
		}

		//进入冷却：16/8/6 回合
		float cd = (pts >= 3) ? 6f : (pts >= 2) ? 8f : 16f;
		Buff.prolong(hero, WitchCurseCooldown.class, cd);
	}

	//药水大师+2/+3：扔出/使用药水后下次释放的法杖等级+1/+2
	public static void onWitchPotionEmpower(Hero hero){
		if (!isNecromancer(hero) || hero.subClass != HeroSubClass.NECROMANCER_WITCH) return;
		if (!hero.hasTalent(Talent.NC_WITCH_POTION_MASTER)) return;
		int pts = hero.pointsInTalent(Talent.NC_WITCH_POTION_MASTER);
		if (pts < 2) return;
		if (hero.buff(NecromancerStaffEmpower.class) == null){
			GLog.p(Messages.get(NecromancerTalentFuncs.class, "potion_master_empower"));
		}
		//+2=等级+1，+3=等级+2
		NecromancerStaffEmpower.apply(hero, pts >= 3 ? 2 : 1);
	}

	//诅咒致死：灵魂吞噬（50%掉落灵魂碎片）+ 女巫恶性传播（散布剩余诅咒）
	//（维嘉亡灵召唤的记录统一由 Mob.die 的 onUndeadSummonDeath 处理）
	public static void onCurseKill(Mob mob){
		Hero hero = Dungeon.hero;
		if (!isNecromancer(hero)) return;

		//恐惧增生：诅咒击杀敌人（该目标已死，且2回合内交战即诅咒也算）同样可触发
		if (mob != null && !mob.isAlive() && inCombatTwoTurns(mob)){
			fearGrowthOnKill(hero);
		}
		if (mob != null) noteFearHit(mob);

		//女巫恶性传播：死于诅咒时，剩余诅咒层数与时间传播给周围敌人
		if (hero.subClass == HeroSubClass.NECROMANCER_WITCH
				&& hero.hasTalent(Talent.NC_WITCH_MALIGN)){
			Curse c = mob.buff(Curse.class);
			if (c != null){
				spreadCurseOnDeath(hero, mob, c);
			}
		}

		if (!hero.hasTalent(Talent.NC_SOUL_DEVOUR)) return;

		int max = 1 + 2*hero.pointsInTalent(Talent.NC_SOUL_DEVOUR); //3/5
		SoulShardFound found = Buff.affect(hero, SoulShardFound.class);
		if (found.count() >= max) return;

		if (Random.Int(2) == 0){
			found.countUp(1);
			Dungeon.level.drop(new SoulShard(), mob.pos).sprite.drop();
			GLog.p(Messages.get(NecromancerTalentFuncs.class, "soul_shard_drop"));
		}
	}

	//女巫恶性传播：+1 层数与时间全额传给1格内随机1个敌人（时间翻倍）；
	//+2 均摊传播给2格内2个敌人（仅1个则全额，时间翻倍）；+3 均摊传播给2格内3个敌人（不足则全额，时间翻倍）
	private static void spreadCurseOnDeath(Hero hero, Mob victim, Curse source){
		int pts = hero.pointsInTalent(Talent.NC_WITCH_MALIGN);
		int layers = source.layers();
		float dur   = source.left() * 2f; //剩余时间翻倍
		if (layers <= 0 || dur <= 0) return;
		//防递归：Buff.affect(target, Curse.class) 会触发 onNegativeBuffApplied 钩子，
		//若不阻断会再次进入"恶性传播"分支形成链式传播（高诅咒层数时可能深层递归）
		if (inSpread) return;

		ArrayList<Mob> candidates = new ArrayList<>();
		int radius = (pts >= 2) ? 2 : 1;
		for (Mob m : Dungeon.level.mobs){
			if (!m.isAlive() || m == victim || m.alignment != Char.Alignment.ENEMY) continue;
			if (Dungeon.level.distance(victim.pos, m.pos) > radius) continue;
			candidates.add(m);
		}
		if (candidates.isEmpty()) return;

		inSpread = true;
		try {
			int spreadCount = (pts >= 3) ? 3 : (pts >= 2) ? 2 : 1;
			if (candidates.size() <= spreadCount){
				//敌人不多于传播目标数：全部全额传播
				for (Mob target : candidates){
					Curse c = Buff.affect(target, Curse.class);
					if (c != null && c.target != null) c.curse(layers, dur);
					if (target.sprite != null) target.sprite.centerEmitter().burst(ShadowParticle.CURSE, 6);
				}
			} else {
				//+2/+3：均摊层数（向上取整），时间全额翻倍，传播给前 spreadCount 个
				Random.shuffle(candidates);
				int each = (int)Math.ceil(layers / (float)spreadCount);
				for (int i = 0; i < spreadCount; i++){
					Mob target = candidates.get(i);
					Curse c = Buff.affect(target, Curse.class);
					if (c != null && c.target != null) c.curse(each, dur);
					if (target.sprite != null) target.sprite.centerEmitter().burst(ShadowParticle.CURSE, 6);
				}
			}
		} finally {
			inSpread = false;
		}
		GLog.p(Messages.get(NecromancerTalentFuncs.class, "witch_malign"));
	}

	//恶性传播+2/+3：你施加诅咒时敌人每有10层诅咒爆发1次，受到 2~5（+3:3~6）点魔法伤害。
	//上限爆发 3 次（2026-10-11 玩家设定）：诅咒层数再高，单次施放至多爆发 3 次。
	//仅在英雄主动施加诅咒的路径调用（法杖远程/近战诅咒之刃/切割诅咒/黑暗权杖激光等），
	//传播过程（inSpread）不触发，避免递归与刷屏
	public static void onHeroAppliedCurse(Char target){
		Hero hero = Dungeon.hero;
		if (!isNecromancer(hero)) return;
		if (hero.subClass != HeroSubClass.NECROMANCER_WITCH) return;
		if (!hero.hasTalent(Talent.NC_WITCH_MALIGN)) return;
		int pts = hero.pointsInTalent(Talent.NC_WITCH_MALIGN);
		if (pts < 2) return;
		if (inSpread) return; //防重入
		if (target == null || !target.isAlive()) return;

		Curse applied = target.buff(Curse.class);
		if (applied == null) return;
		int bursts = Math.min(3, applied.layers() / 10); //上限爆发3次
		if (bursts <= 0) return;

		int dmg = bursts * Random.IntRange(pts >= 3 ? 3 : 2, pts >= 3 ? 6 : 5);
		target.damage(dmg, magicSource());
		if (target.sprite != null) target.sprite.centerEmitter().burst(ShadowParticle.CURSE, 10);
		GLog.p(Messages.get(NecromancerTalentFuncs.class, "witch_malign_burst", bursts, dmg));
	}

	//近战命中：恐惧增生（对生命值低于50%的敌人附加额外物理伤害，对BOSS无效）
	public static int onFearGrowthBonus(Hero hero, Char enemy, int dmg){
		if (!isNecromancer(hero)) return dmg;
		if (!hero.hasTalent(Talent.NC_FEAR_GROWTH)) return dmg;
		if (enemy == null || !enemy.isAlive()) return dmg;
		if (Char.hasProp(enemy, Char.Property.BOSS)) return dmg; //对BOSS无效
		if (enemy.HP * 2 >= enemy.HT) return dmg; //仅对生命值低于50%的单位生效
		int pts = hero.pointsInTalent(Talent.NC_FEAR_GROWTH);
		int extra = (pts >= 2) ? Random.IntRange(1, 5) : Random.IntRange(1, 3);
		return dmg + extra;
	}

	//灾厄打击（传奇天赋）：法杖/仪式匕首近战命中时，敌人每5层诅咒额外造成1点物理伤害；若诅咒<5则附加1层诅咒3回合
	public static int onDoomStrike(Hero hero, Char enemy, int dmg){
		if (!isNecromancer(hero)) return dmg;
		if (!Dungeon.hasLegendTalent(LegendTalent.DOOM_STRIKE)) return dmg;
		if (enemy == null || !enemy.isAlive()) return dmg;
		if (!(hero.belongings.weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkStaff)
				&& !(hero.belongings.weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RitualDagger)) return dmg;
		Curse c = enemy.buff(Curse.class);
		if (c != null && c.layers() >= 5){
			int bonus = c.layers() / 5;
			dmg += bonus;
			GLog.p("灾厄打击：诅咒 " + c.layers() + " 层，额外造成 " + bonus + " 点物理伤害");
		} else {
			Curse dc = Buff.affect(enemy, Curse.class);
			if (dc != null && dc.target != null){
				dc.curse(1, 3f);
				GLog.p("灾厄打击：附加 1 层诅咒 3 回合");
			}
		}
		return dmg;
	}

	//恐惧增生：单次近战击杀敌人后，恐惧至多N个索敌自身的敌人（对BOSS无效）
	private static void fearGrowthOnKill(Hero hero){
		if (!hero.hasTalent(Talent.NC_FEAR_GROWTH)) return;
		int pts = hero.pointsInTalent(Talent.NC_FEAR_GROWTH);
		int max = (pts >= 2) ? 2 : 1;
		float dur = (pts >= 2) ? 4f : 2f;

		ArrayList<Mob> candidates = new ArrayList<>();
		for (Mob m : Dungeon.level.mobs){
			if (!m.isAlive() || m.alignment != Char.Alignment.ENEMY) continue;
			if (Char.hasProp(m, Char.Property.BOSS)) continue; //对BOSS无效
			if (!m.isTargeting(hero)) continue; //仅索敌自身的敌人
			candidates.add(m);
		}
		Random.shuffle(candidates);
		int count = 0;
		for (int i = 0; i < Math.min(max, candidates.size()); i++){
			Buff.affect(candidates.get(i), Terror.class, dur).object = hero.id();
			count++;
		}
		if (count > 0){
			GLog.w("恐惧增生：" + count + " 名敌人感到恐惧");
		}
	}

	//进入新楼层：乌鸦视野 + 药水大师刷新药水 + 亡灵召唤列表清空
	public static void onFloorDescend(Hero hero){
		//恐惧增生"交战回合"追踪：进入新楼层时清空旧怪残留（避免旧目标干扰判定）
		clearFearHitTracking();

		//亡灵召唤：跨楼层清空待召唤记录
		pendingSpawns.clear();

		if (!isNecromancer(hero)) return;

	//仅真正到达不同的新楼层才触发"进层一次性"效果（乌鸦视野首次进入 / 药水大师刷新药水）
	//防止重复上下楼反复虚弱新刷怪 / 反复刷药水
	boolean newFloor = Dungeon.depth != Dungeon.lastFloorGrantsDepth;
	Dungeon.lastFloorGrantsDepth = Dungeon.depth;

	//乌鸦视野：仅首次进入真正的新楼层触发——透视全图怪物位置
		//+1：持续 2 回合；+2：持续 8 回合，并额外显示全图物品位置（挂 CrowSight）
		int ravenPts = hero.pointsInTalent(Talent.NC_RAVEN_SIGHT);
		if (newFloor && ravenPts >= 1){
			float dur = (ravenPts >= 2) ? 8f : 2f;
			for (Mob m : new ArrayList<>(Dungeon.level.mobs)){
				if (!m.isAlive() || m.alignment == Char.Alignment.ALLY) continue;
				//与 MindVision 一致：隐匿拟态怪与物件类单位不透视
				if (m instanceof Mimic && m.alignment == Char.Alignment.NEUTRAL && ((Mimic) m).stealthy()) continue;
				if (Char.hasProp(m, Char.Property.OBJECT)) continue;
				//CurveView 标记的除雾链路：Level.updateFieldOfView 把标记怪物周围写入
				//英雄视野（heroMindFov→heroFOV），Dungeon.observe() 再把 heroFOV 写入
				//visited[] 并调用 GameScene.updateFog() 重绘迷雾——黑雾才真正消失
				Buff.prolong(m, CurveView.class, dur);
			}
			if (ravenPts >= 2){
				//+2：全图物品位置也可见（CrowSight，参照 Awareness 的除雾链路）
				Buff.prolong(hero, CrowSight.class, dur);
			}
			//立即刷新视野：进层瞬间去除全图标记点的黑雾，无需等待英雄首次行动
			Dungeon.observe();
			//乌鸦叫音效（CC0 公共领域鸦科叫声，约1秒）
			Sample.INSTANCE.play(Assets.Sounds.RAVEN);
			GLog.p(Messages.get(NecromancerTalentFuncs.class, "raven_sight"));
		}

		//至暗之角位置揭示：乌鸦视野天赋 + 当前层有至暗领域 → 提示并驱散房间区域迷雾
		if (newFloor && ravenPts >= 1
				&& Dungeon.level instanceof RegularLevel){
			RegularLevel rl = (RegularLevel) Dungeon.level;
			Room darkRoom = rl.room(DarkRealmRoom.class);
			if (darkRoom != null){
				int w = Dungeon.level.width();
				boolean[] visited = Dungeon.level.visited;
				boolean[] mapped = Dungeon.level.mapped;
				for (int y = darkRoom.top; y <= darkRoom.bottom; y++){
					for (int x = darkRoom.left; x <= darkRoom.right; x++){
						int cell = x + y * w;
						if (cell >= 0 && cell < visited.length){
							visited[cell] = true;
							mapped[cell] = true;
						}
					}
				}
				GameScene.updateFog();
				GLog.p(Messages.get(NecromancerTalentFuncs.class, "raven_dark_corner"));
			}
		}

	//药水大师 +2：地图额外刷新 1~2 个随机药水——仅首次进入真正的新楼层
	if (newFloor
			&& hero.subClass == HeroSubClass.NECROMANCER_WITCH
			&& hero.pointsInTalent(Talent.NC_WITCH_POTION_MASTER) >= 2){
			int n = Random.IntRange(1, 2);
			for (int i = 0; i < n; i++){
				int cell = Dungeon.level.randomRespawnCell(Dungeon.hero);
				if (cell < 0) cell = hero.pos;
				Potion potion = (Potion) Generator.random(Generator.Category.POTION);
				potion.identify();
				Dungeon.level.drop(potion, cell).sprite.drop();
			}
			GLog.p(Messages.get(NecromancerTalentFuncs.class, "potion_master_floor"));
		}
	}

	//至暗之角：非商店层/非BOSS层每层 30% 概率生成至暗领域
	public static boolean shouldSpawnDarkRealm(){
		if (!isNecromancer(Dungeon.hero)) return false;
		if (!Dungeon.hero.hasTalent(Talent.NC_DARK_CORNER)) return false;
		if (Dungeon.shopOnLevel() || Dungeon.bossLevel(Dungeon.depth)) return false;
		return Random.Float() < 0.3f;
	}

	//至暗之角：击杀主线 BOSS 后刷新至暗领域内全部商品
	public static void onBossKilled(Mob boss){
		if (boss == null || Dungeon.hero == null) return;
		if (!isNecromancer(Dungeon.hero)) return;
		if (!Dungeon.hero.hasTalent(Talent.NC_DARK_CORNER)) return;
		if (!com.shatteredpixel.shatteredpixeldungeon.actors.Char.hasProp(boss,
				com.shatteredpixel.shatteredpixeldungeon.actors.Char.Property.BOSS)) return;
		DarkShopkeeper.refreshStockAll();
	}

	//击杀单位：药水大师炼金能量
	public static void onHeroKill(Hero hero, Char victim){
		if (!isNecromancer(hero)) return;

		//药水大师：击杀敌人概率掉落 2~5 点炼金能量（10%/25%/50%）
		if (hero.subClass == HeroSubClass.NECROMANCER_WITCH
				&& hero.hasTalent(Talent.NC_WITCH_POTION_MASTER)){
			int pts = hero.pointsInTalent(Talent.NC_WITCH_POTION_MASTER);
			if (Random.Int(100) < (pts >= 3 ? 50 : pts >= 2 ? 25 : 10)){
				EnergyCrystal crystal = new EnergyCrystal();
				crystal.quantity(Random.IntRange(2, 5));
				Dungeon.level.drop(crystal, victim.pos).sprite.drop();
				GLog.p(Messages.get(NecromancerTalentFuncs.class, "potion_master_energy"));
			}
		}
	}

	//魔法伤害源标记（供 DarkVeilBuff 黑粒子飞弹等使用）
	//每次新建：避免跨局共享同一可变 Item 实例（仅作伤害来源标记，不参与结算）
	public static DarkWand magicSource(){ return new DarkWand(); }

	//====================================================================
	// 第二层天赋效果
	//====================================================================

	//-------- 恶性传播：目标被施加中毒/灼烧/诅咒(+2含虚弱)时，概率向周围1格敌人传播 --------
	private static boolean inSpread = false; //防御递归

	public static void onNegativeBuffApplied(Hero hero, Char target, Buff b){
		if (!isNecromancer(hero)) return;

		//黑暗笼罩：每次被施加(除诅咒外)负面效果时，额外获得 3 层诅咒
		if (hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DarkVeilBuff.class) != null
				&& !(b instanceof Curse)
				&& target != hero
				&& target.alignment == Char.Alignment.ENEMY){
			float left = hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DarkVeilBuff.class).left();
			Curse c2 = Buff.affect(target, Curse.class);
			if (c2 != null && c2.target != null) c2.curse(3, Math.max(left, 1f));
		}

		//诲语：任一负面效果施加时，角色获得可叠加护盾
		if (hero.hasTalent(Talent.NC_WHISPERS)){
			int pts = hero.pointsInTalent(Talent.NC_WHISPERS);
			WhisperShield ws = Buff.affect(hero, WhisperShield.class);
			ws.gain( pts >= 2 ? 4 : 3, pts >= 2 ? 6 : 4 );
		}

		boolean spreadType = (b instanceof Curse) || (b instanceof Poison) || (b instanceof Burning)
				|| (b instanceof Weakness);
		if (!spreadType || inSpread) return;

		//禁止向己方盟友传播；仅向敌对Mob传播
		if (target == hero || target.alignment == hero.alignment) return;

		inSpread = true;
		try {
			//恶性传播（第2层）：35%/50%
			if (hero.hasTalent(Talent.NC_MALIGN_SPREAD)){
				int chance = (hero.pointsInTalent(Talent.NC_MALIGN_SPREAD) >= 2) ? 50 : 35;
				if (Random.Int(100) < chance){
					spreadToRandomNeighbor(target, b);
				}
			}
		} finally {
			inSpread = false;
		}
	}

	//向目标周围1格随机一个敌对单位传播 buff
	private static void spreadToRandomNeighbor(Char target, Buff b){
		float dur;
		if (b instanceof Curse)     dur = ((Curse)b).left();
		else if (b instanceof Poison)   dur = ((Poison)b).left();
		else if (b instanceof Burning)  dur = ((Burning)b).left();
		else                            dur = ((Weakness)b).visualcooldown();
		if (dur <= 0) return;

		ArrayList<Integer> candidates = new ArrayList<>();
		for (int n : PathFinder.NEIGHBOURS8){
			int c = target.pos + n;
			if (!Dungeon.level.insideMap(c)) continue; //边界保护，防数组越界
			if (!(Dungeon.level.passable[c] || Dungeon.level.avoid[c])) continue;
			Char ch = Actor.findChar(c);
			if (!(ch instanceof Mob)) continue; //非敌对怪物（如主角）不传播
			Mob m = (Mob) ch;
			if (!m.isAlive() || m.alignment == target.alignment || m.alignment == Char.Alignment.ALLY) continue;
			candidates.add(c);
		}
		if (candidates.isEmpty()) return;
		int cell = Random.element(candidates);
		Char ch2 = Actor.findChar(cell);
		if (!(ch2 instanceof Mob)) return;
		Mob m = (Mob) ch2;
		if (b instanceof Curse){
			Curse c3 = Buff.affect(m, Curse.class);
			if (c3 != null && c3.target != null) c3.curse(1, dur);
		} else if (b instanceof Poison)   Buff.affect(m, Poison.class).set(dur);
		else if (b instanceof Burning)  Buff.affect(m, Burning.class).reignite(m, dur);
		else                            Buff.prolong(m, Weakness.class, dur);
		GLog.p(Messages.get(NecromancerTalentFuncs.class, "malign_spread"));
	}

	//-------- 查理的低语：攻击不在当前视野内的单位后施加负面效果 --------
	public static void onHitUndetected(Hero hero, Char enemy){
		if (!isNecromancer(hero) || !hero.hasTalent(Talent.NC_CHARLIES_WHISPER)) return;
		if (enemy == null || !enemy.isAlive()) return;
		//目标仍在当前视野内则不触发
		if (Dungeon.level.heroFOV[enemy.pos]) return;

		int pts = hero.pointsInTalent(Talent.NC_CHARLIES_WHISPER);
		float dur = (pts >= 2) ? 8f : 5f;
		int layers = (pts >= 2) ? 15 : 10;

		Buff.prolong(enemy, Weakness.class, dur);
		Buff.prolong(enemy, Cripple.class, dur);
		if (pts >= 2) Buff.prolong(enemy, Vulnerable.class, dur);
		Curse c4 = Buff.affect(enemy, Curse.class);
		if (c4 != null && c4.target != null) c4.curse(layers, dur);

		GLog.p(Messages.get(NecromancerTalentFuncs.class, "charlies_whisper"));
	}

	//-------- 暗影步（改造）--------
	//双击主角：武装（下一次移动瞬移）或取消武装。
	//返回 true 表示本次双击已处理（武装/取消），拦截普通点击。
	public static boolean tryToggleShadowStep(Hero hero){
		if (hero == null || !isNecromancer(hero) || !hero.hasTalent(Talent.NC_SHADOW_STEP)) return false;
		if (!hero.isAlive()) return false;

		ShadowStep ss = hero.buff(ShadowStep.class);
		if (ss == null){
			ss = Buff.affect(hero, ShadowStep.class);
		}
		if (!ss.ready()){
			GLog.w(Messages.get(NecromancerTalentFuncs.class, "shadow_step_cd", ss.iconTextDisplay()));
			return true;
		}
		if (ss.armed()){
			ss.setArmed(false);
			GLog.p(Messages.get(NecromancerTalentFuncs.class, "shadow_step_disarm"));
		} else {
			ss.setArmed(true);
			GLog.p(Messages.get(NecromancerTalentFuncs.class, "shadow_step_arm", ss.radius(hero)));
		}
		return true;
	}

	//移动时：仅在武装且目标点在范围内时瞬移；范围外返回 false（按普通移动处理，不吞武装状态）
	public static boolean maybeShadowStepTeleport(Hero hero, int cell){
		if (!isNecromancer(hero) || !hero.hasTalent(Talent.NC_SHADOW_STEP)) return false;
		if (cell == hero.pos) return false;

		ShadowStep ss = hero.buff(ShadowStep.class);
		if (ss == null) return false;
		//必须武装且就绪才会瞬移
		if (!ss.armed() || !ss.ready()) return false;

		if (Actor.findChar(cell) != null) return false;
		if (!(Dungeon.level.passable[cell] || Dungeon.level.avoid[cell])) return false;

		//超出范围：不瞬移也不吞武装，交给普通移动继续
		if (chebyshev(hero.pos, cell) > ss.radius(hero)) return false;

		//执行瞬移（不消耗回合）
		int from = hero.pos;
		hero.interrupt();
		ss.consume(hero);
		//传奇天赋：大地苏醒（暗影步瞬移属于位移）
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EarthWakeTracker.onHeroDisplaced(from, cell);

		//过场演出：角色化黑粒子消失 → 视角挪到落点 → 黑粒子降临 → 角色显型、视角/操作恢复
		if (!com.shatteredpixel.shatteredpixeldungeon.effects.ShadowStepEffect.start(hero, from, cell)){
			//无游戏场景时退化为瞬时传送（pos 变更 + 视野刷新）
			hero.pos = cell;
			Dungeon.level.occupyCell(hero);
			Dungeon.observe();
			GameScene.updateFog();
			hero.sprite.place(hero.pos);
		}

		//暗影传送 +4：传送后获得虚化（短暂隐身）1回合
		if (hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DarkVeilBuff.class) != null
				&& hero.pointsInTalent(Talent.NC_VEIL_BLINK) >= 4){
			Buff.prolong(hero, Invisibility.class, 1f);
		}
		GLog.p(Messages.get(NecromancerTalentFuncs.class, "shadow_step"));
		GameScene.ready();
		return true;
	}

	//====================================================================
	// 维嘉 · 子职业钩子
	//====================================================================

	//痛苦连锁：诅咒单位伤害均摊
	private static boolean inPainLink = false;

	public static int onPainLinkDamage(Char victim, int dmg, Object src){
		if (!inPainLink && dmg > 1 && victim != Dungeon.hero && victim.buff(Curse.class) != null
				&& isNecromancer(Dungeon.hero)
				&& Dungeon.hero.subClass == HeroSubClass.NECROMANCER_VIKJA
				&& Dungeon.hero.hasTalent(Talent.NC_VIKJA_PAIN_LINK)){

			ArrayList<Char> chain = collectLinkedCursed(victim);
			if (chain != null && chain.size() > 1){
				int pts = Dungeon.hero.pointsInTalent(Talent.NC_VIKJA_PAIN_LINK);
				int each = dmg / chain.size();
				if (each < 1 && pts >= 2) each = 1; //+2：至少均摊1点

				inPainLink = true;
				try {
					for (Char c : chain){
						if (c == victim || !c.isAlive()) continue;
						c.damage(each, src);
						//可视化的连锁粒子
						if (c.sprite != null && c.sprite.visible){
							c.sprite.centerEmitter().burst(ShadowParticle.CURSE, 4);
						}
					}
				} finally {
					inPainLink = false;
				}
				return Math.max(each, 1);
			}
		}
		return dmg;
	}

	//收集与 victim 组成"链接（LOS 无墙阻挡）"连通分量的所有诅咒单位
	private static ArrayList<Char> collectLinkedCursed(Char start){
		ArrayList<Char> all = new ArrayList<>();
		for (Actor a : Actor.all()){
			if (a instanceof Char){
				Char c = (Char) a;
				//痛苦连锁不连接英雄自身（英雄对齐为NEUTRAL而非ALLY，需显式排除）
				if (c != Dungeon.hero
						&& c.isAlive() && c.buff(Curse.class) != null
						&& c.alignment != Char.Alignment.ALLY){
					all.add(c);
				}
			}
		}
		if (all.isEmpty()) return null;

		//BFS 求连通分量：用 HashSet 做 O(1) 去重。
		//原实现用 ArrayList.contains + while(changed) 反复全量重扫，最坏 O(n³)
		ArrayList<Char> comp = new ArrayList<>();
		HashSet<Char> visited = new HashSet<>();
		ArrayDeque<Char> queue = new ArrayDeque<>();
		comp.add(start);
		visited.add(start);
		queue.add(start);
		while (!queue.isEmpty()){
			Char cur = queue.poll();
			for (Char c : all){
				if (visited.contains(c)) continue;
				if (noWallBetween(c.pos, cur.pos)){
					visited.add(c);
					comp.add(c);
					queue.add(c);
				}
			}
		}
		return comp.size() > 1 ? comp : null;
	}

	//Bresenham 直线：两点之间存在墙体/门阻挡则返回 false（痛苦连锁的连接判定）
	private static boolean noWallBetween(int a, int b){
		if (Dungeon.level == null) return false;
		int w = Dungeon.level.width();
		int x0 = a % w, y0 = a / w;
		int x1 = b % w, y1 = b / w;
		if (Math.abs(x0 - x1) > 8 || Math.abs(y0 - y1) > 8) return false; //过远不连
		int dx = Math.abs(x1 - x0), dy = Math.abs(y1 - y0);
		int sx = x0 < x1 ? 1 : -1, sy = y0 < y1 ? 1 : -1;
		int err = dx - dy;
		int x = x0, y = y0;
		while (true){
			if (x == x1 && y == y1) break;
			int e2 = 2 * err;
			if (e2 > -dy){ err -= dy; x += sx; }
			if (e2 < dx){ err += dx; y += sy; }
			if (x == x1 && y == y1) break;
			if (Dungeon.level.solid[x + y * w]) return false;
		}
		return true;
	}

	//================ 纳兹尔维嘉：死亡爆炸（新增设定 2026-10-11） ================
	//诅咒的敌人或自身骷髅死亡时爆炸：以死亡格为中心 3×3 范围的敌人受到 10~25 点魔法伤害。
	//痛苦连锁联动：爆炸额外伤害基于死者的最大生命值，100 血及以上达到最大值 +20/+30（按痛苦连锁档位）。
	//隐藏口径：爆炸伤害源为 LegendMagic（魔法伤害）——自动受法术增幅/魔法戒指加成，可被珠光护手魔法暴击。
	//表现：紫色诅咒爆炸（醒目）：爆闪 + 诅咒粒子 + 爆炸音效（仅视野内播放）。

	/** 诅咒的敌人死亡时爆炸（Mob.die 敌方分支调用，仅纳兹尔维嘉子职业）。 */
	public static void onVikjaExplosionDeath(Mob dead){
		if (dead == null) return;
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive()) return;
		if (hero.subClass != HeroSubClass.NECROMANCER_VIKJA) return;
		//必须是"诅咒的敌人"（身上带诅咒即触发，无论死因）
		if (dead.buff(Curse.class) == null) return;
		vikjaExplosion( dead.pos, dead.HT );
	}

	/** 自身召唤骷髅死亡时爆炸（SummonedSkeleton.die 调用，仅纳兹尔维嘉子职业）。 */
	public static void onVikjaSkeletonDeath(SummonedSkeleton skeleton){
		if (skeleton == null) return;
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive()) return;
		if (hero.subClass != HeroSubClass.NECROMANCER_VIKJA) return;
		vikjaExplosion( skeleton.pos, skeleton.HT );
	}

	/** 痛苦连锁联动加成上限：+1=20、+2=30、未点=0。 */
	private static int vikjaExplosionBonusCap(Hero hero){
		int pts = hero.pointsInTalent(Talent.NC_VIKJA_PAIN_LINK);
		if (pts <= 0) return 0;
		return pts >= 2 ? 30 : 20;
	}

	/** 执行爆炸：3×3 范围（含中心格），仅敌方单位受 10~25 + maxHP 联动加成 魔法伤害。 */
	private static void vikjaExplosion(int cell, int victimMaxHP){
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()) return;
		Hero hero = Dungeon.hero;
		int bonusCap = vikjaExplosionBonusCap(hero);

		//伤害：基础 10~25 + 痛苦连锁联动（死者最大生命 100 及以上取满，不足按比例）
		int dmg = Random.IntRange(10, 25);
		if (bonusCap > 0){
			float scale = Math.min(1f, Math.max(0f, victimMaxHP / 100f));
			dmg += Math.round(bonusCap * scale);
		}

		//目标快照：3×3 内的存活敌人（快照后再结算，防止连锁死亡修改遍历集）
		ArrayList<Char> targets = new ArrayList<>();
		int w = Dungeon.level.width();
		int cx = cell % w, cy = cell / w;
		for (int dy = -1; dy <= 1; dy++){
			for (int dx = -1; dx <= 1; dx++){
				int x = cx + dx, y = cy + dy;
				if (x < 0 || y < 0 || x >= w || y >= Dungeon.level.height()) continue;
				Char ch = Actor.findChar(x + y * w);
				if (ch != null && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY){
					targets.add(ch);
				}
			}
		}

		//醒目爆炸表现：爆闪 + 紫黑诅咒粒子 + 爆炸音效（视野内）
		if (Dungeon.level.heroFOV[cell]){
			Sample.INSTANCE.play(Assets.Sounds.BLAST);
			com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter.center(cell).burst(
					com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle.FACTORY, 22);
			com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter.center(cell).burst(
					ShadowParticle.CURSE, 18);
			com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter.center(cell).burst(
					com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle.UP, 12);
		}

		for (Char t : targets){
			if (t == null || !t.isAlive()) continue;
			//魔法伤害：LegendMagic 通道（法术增幅/魔法戒指/珠光护手暴击自动生效）
			t.damage(dmg, new LegendTalentFuncs.LegendMagic());
			if (t.sprite != null){
				t.sprite.showStatus(CharSprite.NEGATIVE, Integer.toString(dmg));
			}
		}
		if (!targets.isEmpty()){
			GLog.p("亡灵爆炸：" + targets.size() + " 个敌人受到 " + dmg + " 点魔法伤害！");
		}
	}

	//亡灵召唤（维嘉）：死于诅咒或黑暗法杖远程攻击的单位，1回合后原地召唤骷髅
	public static class PendingSummon {
		public int pos;
		public int turnsLeft;
		public int depth; //记录来源楼层，防止残留记录跨局/越层误召唤
		public PendingSummon(int pos, int turnsLeft){
			this.pos = pos;
			this.turnsLeft = turnsLeft;
			this.depth = Dungeon.depth;
		}
	}

	private static final ArrayList<PendingSummon> pendingSpawns = new ArrayList<>();

	public static void onUndeadSummonDeath(Hero hero, Mob victim, Object cause){
		if (!isNecromancer(hero) || hero.subClass != HeroSubClass.NECROMANCER_VIKJA) return;
		if (!hero.hasTalent(Talent.NC_VIKJA_UNDEAD_SUMMON)) return;

		//不对本就是召唤物的单位起效
		if (victim instanceof SummonedSkeleton
				|| victim.buff(NecromancerAlly.class) != null) return;
		if (victim.EXP <= 0 || victim.maxLvl <= 0) return;

		boolean byCurse    = (cause instanceof Curse);
		boolean byDarkWand = (cause instanceof DarkWand);
		if (!byCurse && !byDarkWand) return;

		pendingSpawns.add(new PendingSummon(victim.pos, 1));
	}

	//回合开始：乌鸦视野+2被动显示位置 + 处理待召唤的亡灵
	public static void onHeroAct(Hero hero){
		//黑暗法杖兜底自愈（职业机制，非天赋）：持有中（装备栏/背包/含嵌套背包）即持续充能。
		//充能计时器 Wand.Charger 不是 revivePersists buff，复活（Hero.live()）等路径会清掉它，
		//这里每回合检查并在缺失时补挂，保证任何"重挂白名单遗漏"都不会让背包里的黑暗法杖停止充能；
		//失物背包未拾回期间按其设定不充能（LostBackpack.doPickUp 拾回时补挂）。
		if (!hero.belongings.lostInventory()){
			DarkStaff darkStaff = hero.belongings.getItem(DarkStaff.class);
			if (darkStaff != null) darkStaff.ensureWandChargeBuff(hero);
		}

		//黑暗之盾：确保状态buff常驻（覆盖旧存档/异常缺失），保证状态栏图标与"准备好"粒子正常显示
		if (hero.pointsInTalent(Talent.NC_VIKJA_DARK_SHIELD) > 0
				&& (hero.subClass == HeroSubClass.NECROMANCER_WITCH || hero.subClass == HeroSubClass.NECROMANCER_VIKJA)
				&& hero.buff(DarkShieldBuff.class) == null){
			Buff.affect(hero, DarkShieldBuff.class).ensureArmed();
		}

		//乌鸦视野+2被动：带诅咒buff或血量低于50%的单位会持续显示位置（除雾）
		if (isNecromancer(hero) && hero.pointsInTalent(Talent.NC_RAVEN_SIGHT) >= 2){
			for (Mob m : Dungeon.level.mobs){
				if (!m.isAlive() || m.alignment == Char.Alignment.ALLY) continue;
				Curse revealCurse = m.buff(Curse.class);
				if (revealCurse != null || m.HP * 2 < m.HT){
					Buff.prolong(m, CurveView.class, 2f);
				}
			}
		}

		if (pendingSpawns.isEmpty()) return;
		if (!isNecromancer(hero) || hero.subClass != HeroSubClass.NECROMANCER_VIKJA) return;
		if (!hero.hasTalent(Talent.NC_VIKJA_UNDEAD_SUMMON)) return;

		int pts = hero.pointsInTalent(Talent.NC_VIKJA_UNDEAD_SUMMON);
		float dur = (pts >= 3) ? 50f : (pts >= 2) ? 32f : 24f; //骷髅持续24/32/50回合
		int maxSkeletons = (pts >= 3) ? 4 : (pts >= 2) ? 3 : 2; //同时最多2/3/4个骷髅（2026-10-11 玩家设定，原3/4/5）

		//统计当前楼层存活召唤骷髅数量（含亡灵军团召唤的骷髅），达到上限则不再召唤
		int aliveSkeletons = 0;
		for (Actor a : Actor.all()){
			if (a instanceof SummonedSkeleton && ((Mob) a).isAlive()){
				aliveSkeletons++;
			}
		}

		Iterator<PendingSummon> it = pendingSpawns.iterator();
		while (it.hasNext()){
			PendingSummon p = it.next();
			//来源楼层与当前不符的残留记录（跨局/异常）直接丢弃
			if (p.depth != Dungeon.depth){
				it.remove();
				continue;
			}
			p.turnsLeft--;
			if (p.turnsLeft > 0) continue;

			//同时最多N个骷髅：已达上限则丢弃本次召唤
			if (aliveSkeletons >= maxSkeletons){
				it.remove();
				continue;
			}

			it.remove();
			if (!(Dungeon.level.passable[p.pos] || Dungeon.level.avoid[p.pos])) continue;
			if (Actor.findChar(p.pos) != null) continue;

			SummonedSkeleton skel = new SummonedSkeleton();
			skel.alignment = Char.Alignment.ALLY;
			skel.state = skel.HUNTING;
			Buff.affect(skel, NecromancerAlly.class);
			Buff.affect(skel, SummonTimer.class);
			//玩家等级加成：额外血量=等级x3、额外攻击力=等级x0.3~等级
			skel.applyLevelScaling(hero);
			GameScene.add(skel);
			SummonTimer timer = skel.buff(SummonTimer.class);
			if (timer != null) timer.setLeft(dur);
			ScrollOfTeleportation.appear(skel, p.pos);
			GLog.p(Messages.get(NecromancerTalentFuncs.class, "vikja_summon"));
		}
	}

	//黑暗之盾（女巫/维嘉共用）：拦截远程/陷阱伤害（已武装时）
	public static int onDarkShieldBlock(Hero hero, int dmg, Object src){
		boolean elfShield = hasElfTempShield(hero);
		if (!isNecromancer(hero) && !elfShield) return dmg;
		if (isNecromancer(hero)
				&& hero.subClass != HeroSubClass.NECROMANCER_WITCH && hero.subClass != HeroSubClass.NECROMANCER_VIKJA) return dmg;
		if (isNecromancer(hero) && !hero.hasTalent(Talent.NC_VIKJA_DARK_SHIELD)) return dmg;
		if (dmg <= 0) return dmg;

		//只拦截远程/陷阱来源：法杖、投掷武器、陷阱、陷阱触发的爆炸、远程魔法弹（暗弹/土弹/闪电/光束/死凝视/酸液）
		//蝎子系（含绿蝎 Acidic、Yog 蝎）只远程攻击（canAttack 要求非相邻），其飞针伤害源就是本体 —— 一并拦截
		boolean ranged = (src instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand)
				|| (src instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap)
				|| (src instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.ExplosiveTrap.TrapBomb)
				|| (src instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon)
				|| (src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Scorpio)
				|| isRangedMagicBolt(src);
		if (!ranged) return dmg;

		DarkShieldBuff shield = Buff.affect(hero, DarkShieldBuff.class);
		shield.ensureArmed(); //首次挂载立即武装（防"刚获得时挡不住第一发"）
		if (shield.blockAndConsume()){
			GLog.w(Messages.get(NecromancerTalentFuncs.class, "dark_shield_block"));
			return 0;
		}
		return dmg;
	}

	/**
	 * 陷阱附加的负面效果拦截（黑暗之盾）：盾可用时消耗一次充能并返回 true（该次效果不施加）。
	 * 由 Trap.trigger() 在“状态类陷阱”白名单内调用（见 Trap.blockableByDarkShield()）——
	 * 整陷阱效果被抵挡，伤害与状态均不生效，只消耗一次充能。
	 */
	public static boolean tryBlockTrapEffect(Hero hero){
		if (hero == null || !hero.isAlive()) return false;
		boolean elfShield = hasElfTempShield(hero);
		if (!isNecromancer(hero) && !elfShield) return false;
		if (isNecromancer(hero)
				&& hero.subClass != HeroSubClass.NECROMANCER_WITCH && hero.subClass != HeroSubClass.NECROMANCER_VIKJA) return false;
		if (isNecromancer(hero) && !hero.hasTalent(Talent.NC_VIKJA_DARK_SHIELD)) return false;

		DarkShieldBuff shield = Buff.affect(hero, DarkShieldBuff.class);
		shield.ensureArmed();
		if (shield.blockAndConsume()){
			GLog.w(Messages.get(NecromancerTalentFuncs.class, "dark_shield_block"));
			return true;
		}
		return false;
	}

	/** 元素精灵·元素之石「暗」：临时黑暗之盾（tempMode）同样可被拦截判定使用。 */
	private static boolean hasElfTempShield(Hero hero){
		if (hero == null) return false;
		DarkShieldBuff shield = hero.buff(DarkShieldBuff.class);
		return shield != null && shield.isTempMode();
	}

	/**
	 * 远程魔法弹判定：敌方发射的魔法弹道伤害源（AntiMagic 魔法伤害口径中的弹道类，
	 * 不含近战/命中触发的附魔类与持续伤害类）。
	 */
	private static boolean isRangedMagicBolt(Object src){
		return src instanceof Warlock.DarkBolt                 //术士暗弹 / 正义小队暗影飞弹
				|| src instanceof Shaman.EarthenBolt            //萨满土弹
				|| src instanceof DM100.LightningBolt           //DM-100 闪电 / 库房哨兵
				|| src instanceof CrystalWisp.LightBeam         //水晶精灵光束
				|| src instanceof Eye.DeathGaze                 //眼魔死亡凝视 / 宝库激光
				|| src instanceof YogFist.BrightFist.LightBeam  //光明之拳光束
				|| src instanceof YogFist.DarkFist.DarkBolt     //黑暗之拳暗弹
				|| src instanceof AcidZombie.AcidSpit;          //酸液僵尸吐酸
	}

	//黑暗权杖命中友军：黑暗之盾为友军提供护盾
	public static void onAllyStaffZap(Hero hero, Char ally, int staffDamage){
		if (!isNecromancer(hero)) return;
		if (hero.subClass != HeroSubClass.NECROMANCER_WITCH && hero.subClass != HeroSubClass.NECROMANCER_VIKJA) return;
		if (!hero.hasTalent(Talent.NC_VIKJA_DARK_SHIELD)) return;

		int pts = hero.pointsInTalent(Talent.NC_VIKJA_DARK_SHIELD);
		int amt = (pts >= 3) ? (int)(staffDamage * 1.5f)
				: (pts >= 2) ? (int)(staffDamage * 1.25f)
				: staffDamage;
		Barrier barrier = Buff.affect(ally, Barrier.class);
		barrier.setShield(amt);
		barrier.delay(pts >= 3 ? 16f : pts >= 2 ? 8f : 5f);
		if (ally.sprite != null) ally.sprite.centerEmitter().burst(ShadowParticle.CURSE, 6);
		GLog.p(Messages.get(NecromancerTalentFuncs.class, "dark_shield_ally", amt));
	}

	//药水大师：草丛捡种子概率加成（HighGrass 调用），+2/+3 均为中幅提升故封顶 2
	public static int grassSeedBonus(Hero hero){
		if (isNecromancer(hero)
				&& hero.subClass == HeroSubClass.NECROMANCER_WITCH
				&& hero.hasTalent(Talent.NC_WITCH_POTION_MASTER)){
			return Math.min(2, hero.pointsInTalent(Talent.NC_WITCH_POTION_MASTER));
		}
		return 0;
	}

	//=================================================================
	//传奇女巫子职业被动（不占天赋点，选子职业即生效）
	//=================================================================

	/** 是否传奇女巫子职业。 */
	public static boolean isWitch(Hero hero){
		return hero != null && hero.subClass == HeroSubClass.NECROMANCER_WITCH;
	}

	/**
	 * 女巫被动：除治疗/力量/经验药水外，药水效果 ×1.5。
	 * 与词条挑战的 AffixStats.potionMultiplier() 相乘，各药水处调用。
	 */
	public static float witchPotionMult(){
		return isWitch(Dungeon.hero) ? 1.5f : 1f;
	}

	/** 雾气类药水/合剂清单（女巫扔出后这些雾气不再对自己生效）。 */
	private static final HashSet<Class<?extends Item>> WITCH_GAS_POTS = new HashSet<>();
	static{
		WITCH_GAS_POTS.add(PotionOfToxicGas.class);
		WITCH_GAS_POTS.add(PotionOfParalyticGas.class);
		WITCH_GAS_POTS.add(PotionOfCorrosiveGas.class);
		WITCH_GAS_POTS.add(PotionOfShroudingFog.class);
		WITCH_GAS_POTS.add(PotionOfStormClouds.class);
		//合剂（扔出后产生雾气/云类效果的两种；腐蚀/炼狱合剂产生酸液与火焰，不算雾气类）
		WITCH_GAS_POTS.add(BlizzardBrew.class);
		WITCH_GAS_POTS.add(ShockingBrew.class);
		// 按投掷后实际生成的麻醉气体或毒雾判定。腐蚀药水只施加腐蚀暴露。
		WITCH_GAS_POTS.add(AnestheticPotion.class);
		WITCH_GAS_POTS.add(SwampPotion.class);
		WITCH_GAS_POTS.add(SwampBrew.class);
		WITCH_GAS_POTS.add(MireBrew.class);
		WITCH_GAS_POTS.add(ToxicRingElixir.class);
	}

	/**
	 * 女巫被动：扔出雾气类药水时给自己挂"雾气庇护"（WitchGasWard，20回合，扔出刷新）。
	 * 期间毒气/麻痹/腐蚀/暴雪/电云/风暴云等雾气 Blob 不再对她生效（各 Blob 内检查 blocks()）。
	 * 仅由 Potion.onThrow 调用——直接喝下雾气药水仍会正常生效（按"扔出"口径）。
	 */
	public static void onWitchGasPotionThrown(Hero hero, Item potion){
		if (!isWitch(hero) || potion == null) return;
		if (!WITCH_GAS_POTS.contains(potion.getClass())) return;
		Buff.affect(hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WitchGasWard.class)
				.setLeft(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WitchGasWard.DURATION);
	}

	/**
	 * 女巫被动：获得子职业瞬间鉴定所有药剂（含精华/合剂/灵药）。
	 * 之后拾取/获得的药水由 Potion.collect() 自动鉴定。
	 */
	public static void onWitchChosen(Hero hero){
		if (!isWitch(hero) || hero.belongings == null || hero.belongings.backpack == null) return;
		int count = 0;
		for (Item item : new ArrayList<>(hero.belongings.backpack.items)){
			if (item instanceof Potion && !item.isIdentified()){
				item.identify();
				count++;
			}
		}
		if (count > 0){
			Item.updateQuickslot();
			GLog.p(Messages.get(NecromancerTalentFuncs.class, "witch_identified", count));
		}
	}

	//秘境精华（药水狂欢 T4）：扔出/使用药水时自身恢复 2~5 点生命
	//女巫子职业被动：治疗量翻倍（4~10）
	public static void onPotionUsed(Hero hero){
		if (!isNecromancer(hero) || !hero.hasTalent(Talent.NC_FEAST_HEAL)) return;
		//传奇天赋：濒死反击护盾存在期间无法获得治疗
		if (DyingCounterShield.healingBlocked(hero)) return;
		int pts = hero.pointsInTalent(Talent.NC_FEAST_HEAL);
		int heal = 2 + pts; //2/3/4/5
		if (isWitch(hero)){
			heal *= 2; //女巫被动翻倍：4/6/8/10
		}
		hero.heal( heal );
		GLog.p(Messages.get(NecromancerTalentFuncs.class, "feast_heal", heal));
	}

	//亡灵军团战意：每层 +10% 攻击速度
	public static float onLegionMightSpeed(Hero hero, float delay){
		LegionMightBuff might = hero.buff(LegionMightBuff.class);
		if (might == null || might.stacks() <= 0) return delay;
		return delay / (1f + 0.10f * might.stacks());
	}

	//亡灵军团战意：每层 +1 攻击力（0~1 取 1）
	public static int onLegionMightDmg(Hero hero, int dmg){
		LegionMightBuff might = hero.buff(LegionMightBuff.class);
		if (might == null || might.stacks() <= 0) return dmg;
		return dmg + might.stacks();
	}

	private static int chebyshev(int a, int b){
		int w = Dungeon.level.width();
		return Math.max( Math.abs(a%w - b%w), Math.abs(a/w - b/w) );
	}
}
