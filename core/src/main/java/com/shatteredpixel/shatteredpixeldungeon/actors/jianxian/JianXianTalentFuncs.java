/*
 * 虾哥地牢 —— 剑仙天赋逻辑
 *
 * 本类集中实现剑仙一层天赋的实际效果，挂点尽量复用现有 buff / 钩子体系：
 *   - 剑力掌控：JunWangSword.proc（每次近战命中后）累计计数，满 2 次触发一次齐射
 *   - 齐射：背包中符合条件的剑依次飞向当前目标，各造成主剑 20% 伤害（不消耗回合）
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.jianxian;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CounterBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.JunWangSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Callback;

import java.util.ArrayList;

public class JianXianTalentFuncs {

	/** 蓄满齐射所需的主剑攻击次数（蓄满后的**下一次**攻击触发齐射；2026-10-26 用户口径：2 → 3） */
	public static final int VOLLEY_INTERVAL = 3;
	/** 其他剑的伤害系数（基于主剑） */
	public static final float VOLLEY_MULT = 0.20f;

	/**
	 * 剑力掌控：命中计数（跨读档保留，靠 CounterBuff 自带序列化）。
	 * revivePersists=true：进宝库 / 安卡复活会走 Hero.live() 清除非持久 buff，
	 * 这里的蓄力进度必须保留，否则等于每次进宝库都被重置。
	 */
	public static class SwordCtrlCounter extends CounterBuff {
		{ revivePersists = true; }
	}

	/** 武器精通：近战命中计数（每 30 次自动鉴定背包一件近战武器） */
	public static class WeaponMasteryCounter extends CounterBuff {
		{ revivePersists = true; }
	}

	/** 武器精通触发所需的命中次数 */
	public static final int MASTERY_HITS = 30;

	/**
	 * 剑仙「格挡」：跳过回合后本回合进入格挡姿态，额外抵消 1~5（+2：2~6）点伤害。
	 * 持续 1 回合（FlavourBuff 自带 TICK 到期），由 Hero.drRoll() 读取数值。
	 *
	 * 注意：这里**不能**设 actPriority = HERO_PRIO + 1（那天赋会永远不生效）。
	 * 跳回合时本 buff 与怪物同为 T+1，HERO_PRIO+1 比怪物（MOB_PRIO）先结算，
	 * 会在怪物出手前就 detach，等于没有格挡。用 Buff 默认优先级（DEFAULT，在怪物之后）
	 * 才能在整回合内都吃到减伤。
	 */
	public static class ParryGuard extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff {

		@Override
		public int icon() {
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.ARMOR;
		}

		@Override
		public void tintIcon( com.watabou.noosa.Image icon ) {
			icon.hardlight( 0.35f, 0.75f, 0.95f );
		}
	}

	/** 本回合格挡的伤害减免值（未点天赋返回 0） */
	public static int parryGuardAmount( Hero hero ) {
		int lvl = hero.pointsInTalent( Talent.JX_PARRY );
		if (lvl <= 0) return 0;
		return lvl >= 2
				? com.watabou.utils.Random.NormalIntRange( 2, 6 )
				: com.watabou.utils.Random.NormalIntRange( 1, 5 );
	}

	/** 跳过回合时进入格挡姿态（要求：剑仙 / 已点格挡 / 正装备剑类近战武器） */
	public static void enterParryGuard( Hero hero ) {
		if (hero == null) return;
		if (hero.pointsInTalent( Talent.JX_PARRY ) <= 0) return;
		if (!(hero.belongings.attackingWeapon() instanceof MeleeWeapon)) return;
		//文案口径「使用剑类武器时」：复用剑袋的剑类判定（排除手里剑/破损剑柄等伪剑）。
		//原实现只判 MeleeWeapon，斧/锤等任意近战也能触发，与天赋描述不符（已修复）。
		if (!com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LegendarySwordBag
				.isSwordWeapon( hero.belongings.attackingWeapon() )) return;
		Buff.affect( hero, ParryGuard.class, com.shatteredpixel.shatteredpixeldungeon.actors.Actor.TICK );
	}

	//==================== T2：净心 / 悟心剑决 ====================

	/**
	 * 回合追踪器：统一维护「连续跳过回合数」与「脱战回合数」。
	 * 挂在英雄身上，每回合结算一次（actPriority 保证在英雄行动之后）。
	 */
	public static class TurnTracker extends Buff {
		public int skipTurns = 0;      // 连续跳过回合（移动/攻击/受击清零）
		public int calmTurns = 0;      // 脱战且未对敌人造成伤害的回合数
		public boolean inCombat = false;   // 上一回合是否处于战斗（用于筑墙的进出战斗检测）
		{ actPriority = HERO_PRIO + 1; }

		@Override
		public boolean act() {
			if (target instanceof Hero) {
				Hero hero = (Hero) target;
				updateCombatState( hero );
				tickCalmMind( hero );
			}
			spend( com.shatteredpixel.shatteredpixeldungeon.actors.Actor.TICK );
			return true;
		}

		private static final String SKIP = "skip_turns";
		private static final String CALM = "calm_turns";
		private static final String IN_COMBAT = "in_combat";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( SKIP, skipTurns );
			bundle.put( CALM, calmTurns );
			bundle.put( IN_COMBAT, inCombat );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ) {
			super.restoreFromBundle( bundle );
			skipTurns = bundle.getInt( SKIP );
			calmTurns = bundle.getInt( CALM );
			inCombat = bundle.getBoolean( IN_COMBAT );
		}
	}

	/** 进出战斗检测：进入战斗触发「筑墙」，离开战斗清理临时等级 */
	private static void updateCombatState( Hero hero ) {
		TurnTracker t = hero.buff( TurnTracker.class );
		if (t == null) return;

		boolean now = enemyInSight( hero );
		if (!t.inCombat && now) {
			t.inCombat = true;
			onPanguCombatStart( hero );
		} else if (t.inCombat && !now) {
			t.inCombat = false;
			onPanguCombatEnd( hero );
		}
	}

	/** 净心冷却（回合数） */
	public static class CalmMindCooldown extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff {
	}

	/** 取得（必要时创建）回合追踪器 */
	public static TurnTracker tracker( Hero hero ) {
		return Buff.affect( hero, TurnTracker.class );
	}

	/**
	 * 兜底挂载回合追踪器（由 Hero.act 每回合调用）。
	 * 净心（JX_CALM_MIND）与筑墙（盘古专精）都依赖它每回合检测战斗状态；
	 * 旧存档 / 专精后首次进入战斗时可能尚未挂载，这里按需补挂。
	 */
	public static void ensureTurnTracker( Hero hero ) {
		if (hero == null) return;
		//蜕变秘卷跨职业获得「净心」时也要挂追踪器，否则该天赋永远不会结算
		if (!hero.isClassOrMeta( HeroClass.JIANXIAN )) return;
		if (hero.buff( TurnTracker.class ) != null) return;
		if (hero.pointsInTalent( Talent.JX_CALM_MIND ) > 0 || hasSpecialty( hero, SPEC_PANGU )) {
			tracker( hero );
		}
	}

	/** 移动/攻击等主动行为：连续跳过计数清零 */
	public static void resetSkipTurns( Hero hero ) {
		if (hero == null) return;
		TurnTracker t = hero.buff( TurnTracker.class );
		if (t != null) t.skipTurns = 0;
	}

	/**
	 * 对敌人造成伤害：净心脱战计数清零（视为重新进入战斗）。
	 * <p>
	 * 【BUG 修复 2026-10-30】这里原实现还会 `Buff.detach(hero, CalmMindCooldown.class)`，
	 * 等于「打完第一只怪冷却就消失」——净心回血后只要再攻击一次，180/150 回合冷却被整段清掉，
	 * 脱战 5/4 回合又能回血，表现就是「净心没有冷却」。
	 * 冷却只应在到期（FlavourBuff 到时自动 detach）或被「净化」主动重置时消失，
	 * 造成伤害只需清空脱战计数。
	 */
	public static void resetCalmTurns( Hero hero ) {
		if (hero == null) return;
		TurnTracker t = hero.buff( TurnTracker.class );
		if (t != null) t.calmTurns = 0;
	}

	/** 视野内有活着的敌人才算「在战斗中」（供大反派脱战清除等外部判断复用） */
	public static boolean enemyInSight( Hero hero ) {
		if (com.shatteredpixel.shatteredpixeldungeon.Dungeon.level == null) return false;
		for (Char ch : com.shatteredpixel.shatteredpixeldungeon.actors.Actor.chars()) {
			if (ch == hero || !ch.isAlive()) continue;
			if (ch.alignment != Char.Alignment.ENEMY) continue;
			if (ch.pos < 0 || ch.pos >= com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.heroFOV.length) continue;
			if (!com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.heroFOV[ch.pos]) continue;
			if (com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.distance( hero.pos, ch.pos ) > 7) continue;
			return true;
		}
		return false;
	}

	/** 净心：每回合结算（脱战 N 回合 → 回血 + 进入冷却） */
	private static void tickCalmMind( Hero hero ) {
		int lvl = hero.pointsInTalent( Talent.JX_CALM_MIND );
		if (lvl <= 0) {
			return;
		}
		TurnTracker t = hero.buff( TurnTracker.class );
		if (t == null) return;

		//冷却中：不累计
		if (hero.buff( CalmMindCooldown.class ) != null) {
			t.calmTurns = 0;
			return;
		}
		//战斗中：重置
		if (enemyInSight( hero )) {
			t.calmTurns = 0;
			return;
		}

		t.calmTurns++;
		int need = lvl >= 2 ? 4 : 5;
		if (t.calmTurns >= need) {
			int heal = isStarving( hero ) ? 0 : (lvl >= 2 ? 12 : 8);
			if (heal > 0) {
				hero.HP = Math.min( hero.HT, hero.HP + heal );
				GLog.p( com.shatteredpixel.shatteredpixeldungeon.messages.Messages
						.get( JianXianTalentFuncs.class, "calm_mind_heal", heal ) );
				if (hero.sprite != null) hero.sprite.showStatus( CharSprite.POSITIVE, "+" + heal );
			} else {
				GLog.w( "饥饿难耐，无法静心回血。" );
			}
			t.calmTurns = 0;
			Buff.affect( hero, CalmMindCooldown.class, lvl >= 2 ? 150f : 180f );
		}
	}

	/** 饥饿度归零（饿肚子）时不能靠天赋回血（含净心 / 悟心剑决） */
	private static boolean isStarving( Hero hero ) {
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger h =
				hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger.class );
		return h != null && h.isStarving();
	}

	/**
	 * 悟心剑决：在原地连续跳过回合，达标后回血并获得经验，每级有次数上限。
	 * 由 Hero.rest(!fullRest) 每次调用 +1；移动/攻击会清零。
	 */
	public static void onRestTurn( Hero hero ) {
		int lvl = hero.pointsInTalent( Talent.JX_MEDITATION );
		if (lvl <= 0) return;

		TurnTracker t = tracker( hero );
		t.skipTurns++;

		int need = lvl >= 2 ? 20 : 30;
		if (t.skipTurns < need) return;

		//次数上限：+1 每级 2 次，+2 每级 3 次
		int limit = lvl >= 2 ? 3 : 2;
		MeditationUses uses = hero.buff( MeditationUses.class );
		if (uses == null) uses = Buff.affect( hero, MeditationUses.class );
		if (uses.used >= limit) return;

		uses.used++;
		t.skipTurns = 0;

		int heal = isStarving( hero ) ? 0 : (lvl >= 2 ? 10 : 5);
		float expPct = lvl >= 2 ? 0.08f : 0.05f;

		if (heal > 0) {
			hero.HP = Math.min( hero.HT, hero.HP + heal );
			if (hero.sprite != null) hero.sprite.showStatus( CharSprite.POSITIVE, "+" + heal );
		} else {
			GLog.w( "饥饿难耐，无法静心回血。" );
		}

		//经验：按当前等级上限的百分比折算（earnExp 内部会处理升级与加成）
		int expGain = Math.max( 1, Math.round( hero.maxExp() * expPct * 0.15f ) );
		hero.sprite.showStatus( CharSprite.POSITIVE, "+" + expGain + " EXP" );
		hero.earnExp( expGain, JianXianTalentFuncs.class );

		GLog.p( com.shatteredpixel.shatteredpixeldungeon.messages.Messages
				.get( JianXianTalentFuncs.class, "meditation_done", heal ) );
	}

	/** 悟心剑决：本层已用次数（升级或换层时清零；升级清零见 onHeroLevelUp） */
	public static class MeditationUses extends Buff {
		public int used = 0;
		/** 追踪的层号（-1 = 尚未对齐；不随存档持久化，读档后首次 act 对齐当前层、不误清零） */
		private transient int lastDepth = -1;
		{
			actPriority = HERO_PRIO + 1;
			//「每级/每层 N 次」的已用次数属于本层进度，进宝库/复活不能被清空
			revivePersists = true;
		}

		@Override
		public boolean act() {
			//换层清零：原实现从未清零，注释与文案「每级/每层 N 次」均未生效（已修复）。
			//用 act() 内检测 depth 自包含实现，无需外部挂点；lastDepth 为瞬态，
			//读档后首次 act 先对齐当前层（不清零），之后真实换层才重置。
			if (lastDepth == -1){
				lastDepth = com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth;
			} else if (com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth != lastDepth){
				lastDepth = com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth;
				used = 0;
			}
			spend( com.shatteredpixel.shatteredpixeldungeon.actors.Actor.TICK );
			return true;
		}

		private static final String USED = "used";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( USED, used );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ) {
			super.restoreFromBundle( bundle );
			used = bundle.getInt( USED );
		}
	}

	//==================== T2：踏空斩 ====================

	/** 踏空斩冷却（90 / 80 回合） */
	public static class StepSlashCooldown extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff {
	}

	//==================== 突破（2026-10-31）====================

	/** 突破*穿心斩：踏空斩改名为穿心斩，可对穿过的所有单位生效（伤害 ×0.65） */
	public static boolean hasPierceSlash( Hero hero ) {
		return insightCount( hero, INS_PIERCE_SLASH ) > 0;
	}

	/** 突破*踏雪斩：施放后 3 回合内闪避失败时额外判定 1 次 */
	public static boolean hasSnowSlash( Hero hero ) {
		return insightCount( hero, INS_SNOW_SLASH ) > 0;
	}

	/** 技能显示名：拿到穿心斩突破后改名，其余情况仍叫踏空斩 */
	public static String stepSlashName( Hero hero ) {
		return hero != null && hasPierceSlash( hero ) ? "穿心斩" : "踏空斩";
	}

	/** 穿心斩单目标效果系数（对穿过的所有单位生效，效果降低 35%） */
	public static final float PIERCING_MULT = 0.65f;

	/** 踏雪斩：施放后 3 回合内闪避失败时额外判定 1 次（由 Char.hitRoll 读取） */
	public static class SnowSlashBuff extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff {
	}

	/** 踏空斩的 3 段延迟伤害：挂在目标身上，每回合结算一次 */
	public static class StepSlashDamage extends Buff {
		public int hitsLeft = 3;
		public int min = 2, max = 4;
		public float missingPct = 0.04f;
		/** 对 BOSS 的已损生命系数（悟性「踏空斩增幅」每层 +0.2%） */
		public float bossPct = 0.01f;
		{ actPriority = HERO_PRIO + 1; }

		@Override
		public boolean act() {
			//2026-10-25 修复：原判定多要求 target.HP < target.HT，导致满血目标
			//永远不结算这 3 段延迟伤害（与共识文档「下回合受 3 次伤害」不符）。
			//现在满血也照常结算基础伤害，已损生命值加成为 0。
			if (target.isAlive() && hitsLeft > 0) {
				int missing = target.HT - target.HP;
				boolean boss = target.properties().contains( Char.Property.BOSS );
				float pct = boss ? bossPct : missingPct;
				int lostBonus = missing > 0 ? Math.max( 1, Math.round( missing * pct ) ) : 0;
				int dmg = com.watabou.utils.Random.NormalIntRange( min, max ) + lostBonus;
				//第几次结算 → 第几段剑光（3→↗、2→↘、1→✕）
				int stage = 4 - hitsLeft;
				target.damage( dmg, this );
				com.shatteredpixel.shatteredpixeldungeon.effects.StepSlashFx.show( target, stage );
				hitsLeft--;
				if (target.sprite != null) {
					com.watabou.noosa.audio.Sample.INSTANCE.play( Assets.Sounds.HIT_SLASH,
							1f, com.watabou.utils.Random.Float( 0.9f, 1.1f ) );
				}
			}
			spend( com.shatteredpixel.shatteredpixeldungeon.actors.Actor.TICK );
			if (hitsLeft <= 0 || !target.isAlive()) detach();
			return true;
		}

		private static final String HITS = "hits";
		private static final String MIN = "min";
		private static final String MAX = "max";
		private static final String PCT = "pct";
		private static final String BOSS_PCT = "boss_pct";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( HITS, hitsLeft );
			bundle.put( MIN, min );
			bundle.put( MAX, max );
			bundle.put( PCT, missingPct );
			bundle.put( BOSS_PCT, bossPct );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ) {
			super.restoreFromBundle( bundle );
			hitsLeft = bundle.getInt( HITS );
			min = bundle.getInt( MIN );
			max = bundle.getInt( MAX );
			missingPct = bundle.getFloat( PCT );
			bossPct = bundle.contains( BOSS_PCT ) ? bundle.getFloat( BOSS_PCT ) : 0.01f;   //旧档无此字段
		}
	}

	/** 踏空斩可用性：已点天赋 / 不在冷却 / 未被控制 */
	public static boolean canCastStepSlash( Hero hero ) {
		if (hero == null || !hero.isAlive()) return false;
		if (hero.pointsInTalent( Talent.JX_STEP_SLASH ) <= 0) return false;
		if (hero.buff( StepSlashCooldown.class ) != null) return false;
		if (hero.paralysed > 0 || hero.rooted) return false;
		return true;
	}

	/** 点击按钮：进入选目标状态 */
	public static void tryCastStepSlash( Hero hero ) {
		if (!canCastStepSlash( hero )) {
			if (hero != null && hero.pointsInTalent( Talent.JX_STEP_SLASH ) > 0
					&& hero.buff( StepSlashCooldown.class ) != null) {
				GLog.w( com.shatteredpixel.shatteredpixeldungeon.messages.Messages
						.get( JianXianTalentFuncs.class, "step_slash_cooling", stepSlashName( hero ) ) );
			}
			return;
		}
		com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.selectCell( caster );
	}

	private static final com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector.Listener caster =
			new com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector.Listener() {

		@Override
		public void onSelect( Integer cell ) {
			if (cell == null) return;
			Hero hero = com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;
			if (hero == null || !canCastStepSlash( hero )) return;

			//目标必须站在该格，且距离 <= 4
			Char enemy = null;
			for (Char ch : com.shatteredpixel.shatteredpixeldungeon.actors.Actor.chars()) {
				if (ch.pos == cell && ch.alignment == Char.Alignment.ENEMY && ch.isAlive()) {
					enemy = ch;
					break;
				}
			}
			if (enemy == null
					|| com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.distance( hero.pos, cell ) > 4) {
				GLog.w( com.shatteredpixel.shatteredpixeldungeon.messages.Messages
						.get( JianXianTalentFuncs.class, "step_slash_bad_target", stepSlashName( hero ) ) );
				return;
			}

			//落点 = 目标身后 1 格（沿 hero → enemy 方向继续前进一格）
			int behind = behindCell( hero.pos, enemy.pos );
			if (behind == -1) {
				GLog.w( com.shatteredpixel.shatteredpixeldungeon.messages.Messages
						.get( JianXianTalentFuncs.class, "step_slash_no_landing" ) );
				return;
			}

			playAbilityThenSlash( hero, enemy, behind );
		}

		@Override
		public String prompt() {
			return com.shatteredpixel.shatteredpixeldungeon.messages.Messages
					.get( JianXianTalentFuncs.class, "step_slash_prompt" );
		}
	};

	/** 目标身后一格：方向从 hero 指向 enemy 再前进一格；不可通行返回 -1 */
	private static int behindCell( int from, int to ) {
		com.shatteredpixel.shatteredpixeldungeon.levels.Level lvl =
				com.shatteredpixel.shatteredpixeldungeon.Dungeon.level;
		int w = lvl.width();
		int fx = from % w, fy = from / w;
		int tx = to % w, ty = to / w;
		int dx = Integer.signum( tx - fx );
		int dy = Integer.signum( ty - fy );
		int bx = tx + dx, by = ty + dy;
		if (bx < 0 || by < 0 || bx >= w || by >= lvl.height()) return -1;
		int cell = by * w + bx;
		if (lvl.solid[cell]) return -1;   // 不可通行（墙/实体）
		boolean[] fov = com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.heroFOV;
		if (cell >= fov.length || !fov[cell]) return -1;
		for (Char ch : com.shatteredpixel.shatteredpixeldungeon.actors.Actor.chars()) {
			if (ch.pos == cell && ch.isAlive()) return -1;
		}
		return cell;
	}

	/**
	 * 先播主动技动画（帧22-26），播完再触发踏空斩效果（用户口径：动画播放完再触发后续效果）。
	 * 计时用挂在 sprite.parent 上的 Group（同 VolleySequence：纯演出对象，不占回合、不进存档），
	 * 与「动画播完事件」解耦 —— 动画万一被受击/移动打断，效果也照常按时触发。
	 * 时长 0.34s = 5 帧 / 15fps，与 HeroSprite.jxAbility 帧率一致。
	 */
	private static void playAbilityThenSlash( final Hero hero, final Char enemy, final int landing ) {
		boolean playing = false;
		if (hero.sprite != null && hero.sprite.parent != null
				&& hero.sprite instanceof com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) {
			playing = ((com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) hero.sprite)
					.playAbilityAnim();
		}
		if (!playing || hero.sprite == null || hero.sprite.parent == null) {
			executeStepSlash( hero, enemy, landing );
			return;
		}
		hero.sprite.parent.add( new com.watabou.noosa.Group() {
			private float wait = 0.34f;

			@Override
			public void update() {
				super.update();
				wait -= com.watabou.noosa.Game.elapsed;
				if (wait > 0f) return;
				kill();
				if (hero.isAlive() && enemy != null && enemy.isAlive()) {
					executeStepSlash( hero, enemy, landing );
				}
			}
		} );
	}

	/** 落点是否仍可站立：界内、非实体、无其他存活角色（延迟结算前二次校验） */
	private static boolean canLandAt( Hero hero, int cell ) {
		com.shatteredpixel.shatteredpixeldungeon.levels.Level lvl =
				com.shatteredpixel.shatteredpixeldungeon.Dungeon.level;
		if (lvl == null || cell < 0 || cell >= lvl.length()) return false;
		if (lvl.solid[cell]) return false;
		if (cell == hero.pos) return true;
		for (Char ch : com.shatteredpixel.shatteredpixeldungeon.actors.Actor.chars()) {
			if (ch != hero && ch.pos == cell && ch.isAlive()) return false;
		}
		return true;
	}

	/** 执行：穿身位移 → 眩晕 → 挂 3 段伤害 → 冷却 */
	private static void executeStepSlash( Hero hero, Char enemy, int landing ) {
		int lvl = hero.pointsInTalent( Talent.JX_STEP_SLASH );

		//位移（穿过目标落到身后）：SPD v4 不维护 occupied 数组，位置由 Char.pos 唯一决定。
		//落点二次校验：动画延迟 0.34s 内目标可能死亡/被击退、别的怪可能走进落点，
		//若此时仍强行落点会让两个 Char 处于同一格（寻路、索敌、存档都会出问题），原地结算伤害即可。
		int from = hero.pos;
		boolean dashed = false;
		if (canLandAt( hero, landing )) {
			dashed = true;
			hero.pos = landing;
			if (hero.sprite != null) {
				//先打断可能仍在播放的走路/跳跃补间：只 place 不打断时 PosTweener 会继续把
				//精灵拖回旧落点，表现就是「人已经瞬移过去，图片还留在原地」
				hero.sprite.interruptMotion();
				hero.sprite.place( landing );
			}
			//统一位移事件（2026-10-28：踏空斩此前绕过检测，导致大地苏醒不触发）
			com.shatteredpixel.shatteredpixeldungeon.actors.Displacement.notify( hero, from, landing );
			//落点事件与视野（原实现直接改 pos 绕过了 cell 事件与视野重算——修复）：
			//pressCell 触发门/陷阱/踩踏物品等落点事件；observe+updateFog 重算视野与迷雾，
			//否则瞬移后 heroFOV 仍是旧位置，索敌/可见性判定全部失真。
			com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.pressCell( landing );
			com.shatteredpixel.shatteredpixeldungeon.Dungeon.observe();
			com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.updateFog();
		} else {
			GLog.w( com.shatteredpixel.shatteredpixeldungeon.messages.Messages
					.get( JianXianTalentFuncs.class, "step_slash_no_landing" ) );
		}

		//突破*穿心斩：位移路径上穿过的所有敌人都是目标（效果 ×0.65）
		boolean pierce = hasPierceSlash( hero );
		ArrayList<Char> targets = new ArrayList<>();
		if (pierce && dashed) {
			int w = Dungeon.level.width();
			int fx = from % w, fy = from / w;
			int lx = landing % w, ly = landing / w;
			int dx = Integer.signum( lx - fx ), dy = Integer.signum( ly - fy );
			int steps = Math.max( Math.abs( lx - fx ), Math.abs( ly - fy ) );
			for (int k = 1; k < steps; k++) {
				int cell = (fy + dy * k) * w + (fx + dx * k);
				for (Char ch : com.shatteredpixel.shatteredpixeldungeon.actors.Actor.chars()) {
					if (ch != hero && ch.pos == cell && ch.isAlive()
							&& ch.alignment == Char.Alignment.ENEMY && !targets.contains( ch )) {
						targets.add( ch );
					}
				}
			}
			//穿心斩刀光：从起始位置一路斩到落点（自身当前位置）
			com.shatteredpixel.shatteredpixeldungeon.effects.StepSlashFx.showLine( from, landing );
			com.watabou.noosa.audio.Sample.INSTANCE.play( Assets.Sounds.PIERCE_SLASH, 1f );
		}
		if (!targets.contains( enemy )) targets.add( enemy );

		//眩晕 1 回合 + 3 段延迟伤害（悟性属性 8「踏空斩增幅」：每层 最低/最高各 +1、已损 +0.5%、对 BOSS +0.2%）
		int slashBonus = insightCount( hero, INS_STEP_SLASH );
		int baseMin = (lvl >= 2 ? 3 : 2) + slashBonus;
		int baseMax = (lvl >= 2 ? 6 : 4) + slashBonus;
		float baseMissing = (lvl >= 2 ? 0.05f : 0.04f) + 0.005f * slashBonus;
		float baseBoss = 0.01f + 0.002f * slashBonus;
		float mul = pierce ? PIERCING_MULT : 1f;
		for (Char target : targets) {
			Buff.affect( target, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis.class, 1f );
			StepSlashDamage dmg = Buff.affect( target, StepSlashDamage.class );
			dmg.hitsLeft = 3;
			dmg.min = Math.max( 1, Math.round( baseMin * mul ) );
			dmg.max = Math.max( dmg.min, Math.round( baseMax * mul ) );
			dmg.missingPct = baseMissing * mul;
			dmg.bossPct = baseBoss * mul;
		}

		//冷却
		Buff.affect( hero, StepSlashCooldown.class, lvl >= 2 ? 80f : 90f );

		//突破*踏雪斩：下 3 回合闪避失败额外判定 1 次；同时获得加速 2 回合
		if (hasSnowSlash( hero )) {
			Buff.affect( hero, SnowSlashBuff.class, 3f );
			//原版加速 buff：已有更长的加速时不缩短
			Buff.prolong( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste.class, 2f );
		}

		//攻击音效（穿心斩用 1 秒刀光音，踏空斩保留原来的 3 次命中音）
		if (!pierce) {
			for (int i = 0; i < 3; i++) {
				com.watabou.noosa.audio.Sample.INSTANCE.play( Assets.Sounds.HIT_SLASH, 1f,
						com.watabou.utils.Random.Float( 0.85f, 1.15f ) );
			}
		}

		GLog.p( com.shatteredpixel.shatteredpixeldungeon.messages.Messages
				.get( JianXianTalentFuncs.class, "step_slash_cast" ) );
	}

	//==================== T2：悟性 ====================

	/** 11 项属性下标（与用户文案顺序一致） */
	public static final int INS_HP = 0;          // 1 最大生命 +2
	public static final int INS_SWORD_DMG = 1;   // 2 剑类武器伤害 +0~1
	public static final int INS_PARRY = 2;       // 3 格挡天赋 +1~1 点值
	public static final int INS_CRIT = 3;        // 4 暴击率 +2%
	public static final int INS_CRIT_DMG = 4;    // 5 暴击伤害 +4%
	public static final int INS_PIERCE = 5;      // 6 穿甲 +0.5
	public static final int INS_SPEED = 6;       // 7 攻速 +1%，移速 +1%
	// 8 踏空斩增幅：每层 最低/最高伤害各 +1、已损生命 +0.5%、对 BOSS +0.2%（2026-10-25 改版，至多 10 层）
	public static final int INS_STEP_SLASH = 7;
	/** 踏空斩增幅的选取上限（10 层 = 伤害 +10、已损 +5%、对 BOSS +2%） */
	public static final int STEP_SLASH_INSIGHT_CAP = 10;
	public static final int INS_SWORD_CTRL = 8;  // 9 剑力掌控伤害 +5%（至多 50%）
	public static final int INS_EXP = 9;         // 10 经验获取 +5%
	public static final int INS_DODGE = 10;      // 11 净心改为灵巧闪避（限一次）
	/** 普通属性项数（候选池只从这 11 项里抽） */
	public static final int INSIGHT_RANDOM_COUNT = 11;
	// 突破（2026-10-31）：不进普通池，每级 1% 概率替换一个选项出现，30 级必出；两项互斥，选过一个另一个永不再出现
	public static final int INS_PIERCE_SLASH = 11;   // 突破*穿心斩
	public static final int INS_SNOW_SLASH = 12;     // 突破*踏雪斩
	public static final int INSIGHT_COUNT = 13;

	/** 剑力掌控增幅上限（20% → 70%） */
	public static final float SWORD_CTRL_CAP = 0.50f;

	/** 悟性累计属性（跨读档） */
	public static class InsightStats extends Buff {
		public final int[] counts = new int[INSIGHT_COUNT];
		/**
		 * 待加点次数（跨读档）：
		 * 每个升级先记 1 次，玩家点完选项才扣 1。旧版只在升级当场同步弹窗，
		 * 弹窗失败（线程/异常/关窗）这次加点就凭空消失；现在即使当场没弹出来，
		 * 重新进游戏或换层也会补弹。
		 */
		public int pending;
		{
			actPriority = HERO_PRIO + 1;
			//悟性加点属于「整局永久成长」：进宝库（CityLevel 调 Hero.live()）与安卡复活
			//都会清除非持久 buff，不加这一行会把 11 项属性与待加点一起清空（玩家反馈的属性消失）。
			revivePersists = true;
		}

		@Override
		public boolean act() {
			spend( com.shatteredpixel.shatteredpixeldungeon.actors.Actor.TICK );
			return true;
		}

		private static final String COUNTS = "counts";
		private static final String PENDING = "pending";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ) {
			super.storeInBundle( bundle );
			StringBuilder sb = new StringBuilder();
			for (int i = 0; i < INSIGHT_COUNT; i++) {
				sb.append( counts[i] ).append( ',' );
			}
			bundle.put( COUNTS, sb.toString() );
			bundle.put( PENDING, pending );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ) {
			super.restoreFromBundle( bundle );
			pending = bundle.getInt( PENDING );
			String s = bundle.getString( COUNTS );
			if (s != null && !s.isEmpty()) {
				String[] parts = s.split( "," );
				for (int i = 0; i < INSIGHT_COUNT && i < parts.length; i++) {
					try {
						counts[i] = Integer.parseInt( parts[i].trim() );
					} catch (NumberFormatException ignored) {
					}
				}
			}
		}
	}

	public static InsightStats stats( Hero hero ) {
		return Buff.affect( hero, InsightStats.class );
	}

	public static int insightCount( Hero hero, int which ) {
		//标题界面/观战等场景没有 Dungeon.hero，天赋标题查询会传 null（2026-11-02 崩溃日志）
		if (hero == null) return 0;
		InsightStats s = hero.buff( InsightStats.class );
		return s == null ? 0 : s.counts[which];
	}

	/** 剑力掌控的实际倍率（基础 20% + 悟性增幅，上限 +50%） */
	public static float volleyMultiplier( Hero hero ) {
		float bonus = Math.min( SWORD_CTRL_CAP, 0.05f * insightCount( hero, INS_SWORD_CTRL ) );
		return VOLLEY_MULT + bonus;
	}

	/** 升级时触发：弹出属性选择（+1 三选一 / +2 五选一） */
	public static void onHeroLevelUp( Hero hero ) {
		try {
			//悟心剑决：升级清零已用次数（文案「每级可进行 N 次」；换层清零在 MeditationUses.act 内）
			MeditationUses mu = hero.buff( MeditationUses.class );
			if (mu != null) mu.used = 0;

			int lvl = hero.pointsInTalent( Talent.JX_INSIGHT );
			if (lvl <= 0) return;

			//2026-10-26 修复（玩家反馈「悟性升级有概率卡死、面板不出现、读档后加点消失」）：
			//升级结算在经验链路里，御剑飞剑 / 投掷 / 持续伤害击杀时这段跑在 actor 线程；
			//旧版在这里**同步**创建 WndOptions，窗口/按键监听在非渲染线程创建会与渲染线程并发，
			//有概率窗口画不出来、界面被它的拦截层挡住 → 整局无法操作，且这次加点没有留任何记录。
			//现在只记账（pending 随存档保存），弹窗统一交给渲染线程的下一帧。
			stats( hero ).pending++;
			scheduleOffer( hero );
		} catch (Throwable t) {
			//这里的异常绝不能打断 gainExp：否则英雄会停在动作未收尾的 busy 状态（表现即卡死）
			com.watabou.utils.DeviceCompat.log( "JianXian", "onHeroLevelUp failed", t );
		}
	}

	/** 当前正在显示的悟性选择窗（防重复弹；场景重建时由 reofferPendingInsights 清空） */
	private static com.shatteredpixel.shatteredpixeldungeon.ui.Window activeOffer;

	/**
	 * 读档 / 换层后补弹「上次没来得及加的点」（由 GameScene.create 调用）。
	 * 老存档没有 pending 字段，读到的是 0，不会凭空多出加点。
	 */
	public static void reofferPendingInsights() {
		activeOffer = null;
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isClassOrMeta( HeroClass.JIANXIAN )) return;
		InsightStats s = hero.buff( InsightStats.class );
		if (s == null || s.pending <= 0) return;
		scheduleOffer( hero );
	}

	/** 把弹窗投递到渲染线程：即便本来就在渲染线程也只是延后一帧，避免在攻击/击杀结算栈里重入 */
	private static void scheduleOffer( final Hero hero ) {
		com.watabou.noosa.Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				showOffer( hero );
			}
		} );
	}

	/** 真正创建并显示一次选择窗（渲染线程） */
	private static void showOffer( Hero hero ) {
		try {
			if (hero == null || hero != Dungeon.hero) return;

			InsightStats st = hero.buff( InsightStats.class );
			if (st == null || st.pending <= 0) return;

			int lvl = hero.pointsInTalent( Talent.JX_INSIGHT );
			if (lvl <= 0) {
				//已洗掉天赋：待加点作废，避免以后反复弹
				st.pending = 0;
				return;
			}

			//自己上一次的窗口还开着就不再弹（被演出/关窗逻辑收掉时 parent 会变 null，可以重弹）
			if (activeOffer != null && activeOffer.parent != null) return;

			// 候选池：剔除已达上限的项（属性 9 满 50% 后移除；属性 11 限一次）
			// 突破项不进普通池，见下方 picks 生成后的替换逻辑
			ArrayList<Integer> pool = new ArrayList<>();
			//盘古重剑没有悬浮剑，剑力掌控完全无效 → 不再进悟性候选（2026-11-06 玩家报）
			final boolean pangu = hasSpecialty( hero, SPEC_PANGU );
			for (int i = 0; i < INSIGHT_RANDOM_COUNT; i++) {
				if (i == INS_SWORD_CTRL && (pangu || insightCount( hero, i ) >= 10)) continue;   // 10×5% = 50%
				if (i == INS_DODGE && insightCount( hero, i ) >= 1) continue;         // 限一次
				if (i == INS_STEP_SLASH && insightCount( hero, i ) >= STEP_SLASH_INSIGHT_CAP) continue;   // 踏空斩增幅至多 10 层
				pool.add( i );
			}
			if (pool.isEmpty()) {
				st.pending = 0;
				return;
			}

			final ArrayList<Integer> picks = new ArrayList<>();
			int n = lvl >= 2 ? 5 : 3;
			while (picks.size() < n && !pool.isEmpty()) {
				//属性 11「灵巧闪避」的出现概率额外 -20%（权重 0.8，其余 1.0）
				float total = 0f;
				for (int i : pool) total += (i == INS_DODGE ? 0.8f : 1f);
				float roll = com.watabou.utils.Random.Float( total );
				int chosen = pool.get( pool.size() - 1 );
				for (int i : pool) {
					roll -= (i == INS_DODGE ? 0.8f : 1f);
					if (roll < 0f) {
						chosen = i;
						break;
					}
				}
				Integer pick = chosen;
				pool.remove( pick );
				picks.add( pick );
			}
			if (picks.isEmpty()) {
				st.pending = 0;
				return;
			}

			//突破（2026-10-31 玩家口径）：每级 1% 概率出现，30 级必定出现；
			//两项互斥——选过任何一个后另一个永不出现，且不再重复出现。
			boolean btDone = insightCount( hero, INS_PIERCE_SLASH ) > 0
					|| insightCount( hero, INS_SNOW_SLASH ) > 0;
			if (!btDone && (hero.lvl >= 30 || com.watabou.utils.Random.Float() < 0.01f)) {
				int bt = com.watabou.utils.Random.Int( 2 ) == 0 ? INS_PIERCE_SLASH : INS_SNOW_SLASH;
				picks.set( picks.size() - 1, bt );   // 替换最后一个选项，总选项数不变
			}

			String[] options = new String[picks.size()];
			for (int i = 0; i < picks.size(); i++) {
				options[i] = insightTitle( picks.get( i ) );
			}

			final InsightStats statsRef = st;
			com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions wnd =
					new com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions(
							com.shatteredpixel.shatteredpixeldungeon.ui.Icons.get(
									com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.JIANXIAN ),
							com.shatteredpixel.shatteredpixeldungeon.messages.Messages
									.get( JianXianTalentFuncs.class, "insight_title" ),
							com.shatteredpixel.shatteredpixeldungeon.messages.Messages
									.get( JianXianTalentFuncs.class, "insight_desc" ),
							options ){
						@Override
						protected void onSelect( int index ) {
							activeOffer = null;
							if (index >= 0 && index < picks.size()) {
								//先扣账再应用：万一 applyInsight 抛错也不会让同一笔 pending 反复弹窗
								if (statsRef.pending > 0) statsRef.pending--;
								applyInsight( hero, picks.get( index ) );
							}
							//还有欠着的加点（连升多级 / 上次没弹出来的）就接着弹
							scheduleOffer( hero );
						}

						/**
						 * 悟性选择不能取消（2026-10-26 用户口径）：窗口默认按返回键/等待键会 hide()，
						 * 那样可以直接跳过这次加点，所以把关闭动作压掉，必须点一个选项。
						 */
						@Override
						public void onBackPressed() {
						}

						/** 「踏空斩增幅」文案最长，字号缩小（9 → 7）以免挤成一团 */
						@Override
						protected int optionTextSize( int index ) {
							return index >= 0 && index < picks.size()
								&& (picks.get( index ) == INS_STEP_SLASH
									|| picks.get( index ) == INS_PIERCE_SLASH
									|| picks.get( index ) == INS_SNOW_SLASH) ? 7 : 9;
						}
					};

			activeOffer = wnd;
			com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.show( wnd );
		} catch (Throwable t) {
			//弹窗失败不影响游戏推进：pending 留着，读档/换层时由 reofferPendingInsights 补弹
			com.watabou.utils.DeviceCompat.log( "JianXian", "showOffer failed", t );
		}
	}

	private static String insightTitle( int which ) {
		return com.shatteredpixel.shatteredpixeldungeon.messages.Messages
				.get( JianXianTalentFuncs.class, "insight_" + which );
	}

	/** 应用一项属性 */
	private static void applyInsight( Hero hero, int which ) {
		InsightStats s = stats( hero );
		s.counts[which]++;

		// 生命上限：立刻生效
		//2026-10-26 修复：原来先 hero.HT += 2 再 updateHT(false)，而 updateHT 是按公式从零重算 HT，
		//刚加的 2 点当场被抹掉（等于完全没加）。现在加成走 updateHT 钩子（insightMaxHpBonus），
		//这里只负责带上「加多少血也补多少当前生命」的 updateHT(true)。
		if (which == INS_HP) {
			hero.updateHT( true );
		}
		GLog.p( com.shatteredpixel.shatteredpixeldungeon.messages.Messages
				.get( JianXianTalentFuncs.class, "insight_gain", insightTitle( which ) ) );
	}

	/** 剑类武器伤害加成（悟性属性 2：每层 max +1） */
	public static int insightSwordMaxBonus( Hero hero ) {
		return insightCount( hero, INS_SWORD_DMG );
	}

	/**
	 * 最大生命加成（悟性属性 1：每层 +2）。
	 * 必须在 Hero.updateHT 里读取——updateHT 每次都按公式重算 HT，
	 * 只在加点那一刻改 HT 会被下一次重算（升级/换装/其它 buff 变动）直接抹掉。
	 */
	public static int insightMaxHpBonus( Hero hero ) {
		return hero == null ? 0 : 2 * insightCount( hero, INS_HP );
	}

	/** 格挡加成（悟性属性 3：每层 +1 点） */
	public static int insightParryBonus( Hero hero ) {
		return insightCount( hero, INS_PARRY );
	}

	/** 经验加成（悟性属性 10：每层 +5%） */
	public static float insightExpMultiplier( Hero hero ) {
		return 1f + 0.05f * insightCount( hero, INS_EXP );
	}

	/** 暴击率加成（悟性属性 4：每层 +2%） */
	public static float insightCritChanceBonus( Hero hero ) {
		return hero == null ? 0f : 0.02f * insightCount( hero, INS_CRIT );
	}

	/** 暴击伤害倍率加成（悟性属性 5：每层 +4%） */
	public static float insightCritDamageBonus( Hero hero ) {
		return hero == null ? 0f : 0.04f * insightCount( hero, INS_CRIT_DMG );
	}

	/** 穿甲（悟性属性 6：每层 +0.5，游戏 DR 为整数，按累计值四舍五入） */
	public static int insightArmorPierce( Hero hero ) {
		return hero == null ? 0 : Math.round( 0.5f * insightCount( hero, INS_PIERCE ) );
	}

	/** 攻速/移速乘区（悟性属性 7：每层 +1%） */
	public static float insightSpeedMultiplier( Hero hero ) {
		return hero == null ? 1f : 1f + 0.01f * insightCount( hero, INS_SPEED );
	}

	/** 闪避乘区（悟性属性 11：按悟性等级 +20%/+40%，仅能选一次） */
	public static float insightEvasionMultiplier( Hero hero ) {
		if (hero == null || insightCount( hero, INS_DODGE ) <= 0) return 1f;
		return hero.pointsInTalent( Talent.JX_INSIGHT ) >= 2 ? 1.4f : 1.2f;
	}

	//==================== T3：专精二选一 ====================

	/** 千万剑决专精 */
	public static final int SPEC_FORMATION = 1;
	/** 盘古重剑专精 */
	public static final int SPEC_PANGU = 2;

	/** 专精状态（跨读档；0 = 未选） */
	public static class Specialty extends Buff {
		public int spec = 0;
		{
			actPriority = HERO_PRIO + 1;
			//专精在子职业之外还要做旧档兼容与快速读取，进宝库/复活不能被清掉
			revivePersists = true;
		}

		@Override
		public boolean act() {
			spend( com.shatteredpixel.shatteredpixeldungeon.actors.Actor.TICK );
			return true;
		}

		private static final String SPEC = "spec";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( SPEC, spec );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ) {
			super.restoreFromBundle( bundle );
			spec = bundle.getInt( SPEC );
		}
	}

	public static int specialty( Hero hero ) {
		if (hero == null) return 0;
		Specialty s = hero.buff( Specialty.class );
		if (s != null && s.spec != 0) return s.spec;
		//2026-10-25：专精改为原生子职业（天狗面具选择），子职业是唯一权威来源；
		//Specialty Buff 只作旧存档兼容与快速读取。
		if (hero.subClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.JX_FORMATION){
			return SPEC_FORMATION;
		}
		if (hero.subClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.JX_PANGU){
			return SPEC_PANGU;
		}
		return 0;
	}

	public static boolean hasSpecialty( Hero hero, int which ) {
		return specialty( hero ) == which;
	}

	/** 天狗面具选定剑仙专精后调用：把子职业同步进 Specialty Buff（并提示玩家） */
	public static void onSubclassChosen( Hero hero,
			com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass way ) {
		if (hero == null) return;
		int spec = way == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.JX_FORMATION
				? SPEC_FORMATION : SPEC_PANGU;
		Buff.affect( hero, Specialty.class ).spec = spec;
		GLog.p( com.shatteredpixel.shatteredpixeldungeon.messages.Messages
				.get( JianXianTalentFuncs.class, "specialty_chosen",
						spec == SPEC_FORMATION
								? com.shatteredpixel.shatteredpixeldungeon.messages.Messages
										.get( JianXianTalentFuncs.class, "specialty_formation" )
								: com.shatteredpixel.shatteredpixeldungeon.messages.Messages
										.get( JianXianTalentFuncs.class, "specialty_pangu" ) ) );
	}

	/**
	 * 旧存档兼容：专精以前只存在 Specialty Buff 里、hero.subClass 恒为 NONE。
	 * 读档时（重建天赋树之前）把 Buff 里的专精迁移成原生子职业，否则 T3 天赋点永远是 0。
	 */
	public static void migrateLegacySpecialty( Hero hero ) {
		if (hero == null) return;
		if (hero.heroClass != com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.JIANXIAN) return;
		if (hero.subClass != com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.NONE) return;
		Specialty s = hero.buff( Specialty.class );
		if (s == null || s.spec == 0) return;
		hero.subClass = s.spec == SPEC_FORMATION
				? com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.JX_FORMATION
				: com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.JX_PANGU;
	}

	//==================== T3 千万剑决：剑阵 / 熟练 / 飞剑 / 踏剑而行 ====================

	/** 剑阵格挡姿态：持续 2 回合，完全格挡一次物理伤害后立即结束 */
	public static class FormationStance extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff {
		/** 最近攻击者（硬控反弹用；瞬态，不持久化） */
		public Char lastAttacker = null;

		{ actPriority = HERO_PRIO + 1; }

		@Override
		public int icon() {
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.DUEL_GUARD;
		}

		@Override
		public void tintIcon( com.watabou.noosa.Image icon ) {
			icon.hardlight( 0.3f, 0.55f, 1f );
		}

		@Override
		public String toString() {
			return "剑阵";
		}

		@Override
		public String name() {
			return toString();
		}

		@Override
		public String desc() {
			return "剑阵：所有剑护在身前，可完全格挡一次物理伤害。";
		}
	}

	/** 剑阵剑位冷却：期间可悬浮剑数量 -1（该剑被占用，不销毁） */
	public static class FormationCooldown extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff {
		public float totalCooldown = 180f;

		@Override
		public int icon() {
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.TIME;
		}

		@Override
		public void tintIcon( com.watabou.noosa.Image icon ) {
			icon.hardlight( 0.35f, 0.55f, 0.95f );
		}

		@Override
		public float iconFadePercent() {
			return Math.max( 0, visualcooldown() / Math.max( 1f, totalCooldown ) );
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString( (int)Math.ceil( visualcooldown() ) );
		}

		@Override
		public String toString() {
			return "剑阵冷却";
		}

		@Override
		public String name() {
			return toString();
		}

		@Override
		public String desc() {
			return "剑阵冷却中，剩余 " + (int)Math.ceil( visualcooldown() ) + " 回合，期间可悬浮剑数量 -1。";
		}
	}

	/** 反击：完全格挡后短时间提升攻速/移速 */
	public static class CounterSpeed extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff {
		public float mult = 0.2f;

		@Override
		public int icon() {
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.HASTE;
		}

		@Override
		public void tintIcon( com.watabou.noosa.Image icon ) {
			icon.hardlight( 0.95f, 0.65f, 0.25f );
		}

		@Override
		public String toString() {
			return "反击";
		}

		@Override
		public String name() {
			return toString();
		}

		@Override
		public String desc() {
			return "反击：攻速与移速提升 " + (int)(mult * 100) + "%。";
		}

		private static final String MULT = "mult";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( MULT, mult );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ) {
			super.restoreFromBundle( bundle );
			mult = bundle.getFloat( MULT );
		}
	}

	/** 踏剑而行：飞行状态（角色骑剑；被选中的那把剑不参与攻击） */
	public static class RideSwordBuff extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff {
		public String swordClass = null;
		public int swordLevel = 0;

		@Override
		public int icon() {
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.LEVITATION;
		}

		@Override
		public void tintIcon( com.watabou.noosa.Image icon ) {
			icon.hardlight( 0.4f, 0.8f, 1f );
		}

		@Override
		public String toString() {
			return "踏剑而行";
		}

		@Override
		public String name() {
			return toString();
		}

		@Override
		public String desc() {
			return "踏剑而行：骑剑飞行中，剩余 " + (int)Math.ceil( visualcooldown() ) + " 回合。";
		}

		private static final String SWORD_CLASS = "sword_class";
		private static final String SWORD_LEVEL = "sword_level";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( SWORD_CLASS, swordClass == null ? "" : swordClass );
			bundle.put( SWORD_LEVEL, swordLevel );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ) {
			super.restoreFromBundle( bundle );
			swordClass = bundle.getString( SWORD_CLASS );
			if (swordClass != null && swordClass.isEmpty()) swordClass = null;
			swordLevel = bundle.getInt( SWORD_LEVEL );
		}
	}

	/** 踏剑而行冷却 */
	public static class RideSwordCooldown extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff {
		public float totalCooldown = 250f;

		@Override
		public int icon() {
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.TIME;
		}

		@Override
		public void tintIcon( com.watabou.noosa.Image icon ) {
			icon.hardlight( 0.4f, 0.75f, 0.95f );
		}

		@Override
		public float iconFadePercent() {
			return Math.max( 0, visualcooldown() / Math.max( 1f, totalCooldown ) );
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString( (int)Math.ceil( visualcooldown() ) );
		}

		@Override
		public String toString() {
			return "踏剑冷却";
		}

		@Override
		public String name() {
			return toString();
		}

		@Override
		public String desc() {
			return "踏剑而行冷却中，剩余 " + (int)Math.ceil( visualcooldown() ) + " 回合。";
		}
	}

	public static boolean isFormationGuarding( Hero hero ) {
		return hero != null && hero.buff( FormationStance.class ) != null;
	}

	/** Consume one formation block against a projectile that carries an effect instead of damage. */
	public static boolean interceptStatusProjectile(Hero hero, Char attacker) {
		FormationStance stance = hero == null ? null : hero.buff(FormationStance.class);
		if (stance == null) return false;
		stance.lastAttacker = attacker;
		stance.detach();
		onFullBlock(hero, attacker);
		return true;
	}

	/** 剑阵：消耗一个悬浮剑位，进入格挡姿态并跳过本回合 */
	public static boolean tryEnterFormation( final Hero hero ) {
		if (hero == null || !hero.isAlive()) return false;
		if (!hasSpecialty( hero, SPEC_FORMATION )) return false;
		int lvl = hero.pointsInTalent( Talent.JX_FORMATION );
		if (lvl <= 0) return false;
		if (hero.paralysed > 0) return false;

		if (hero.buff( FormationCooldown.class ) != null) {
			GLog.w( "剑阵：剑位冷却中（剩余 "
					+ (int)Math.ceil( hero.buff( FormationCooldown.class ).visualcooldown() ) + " 回合）" );
			return true;
		}
		if (floatingSwords( hero ).isEmpty()) {
			GLog.w( "剑阵：没有可用的悬浮剑。" );
			return true;
		}

		float cd = lvl >= 3 ? 140f : (lvl >= 2 ? 150f : 180f);
		cd = Math.max( 1f, cd - hero.talentCooldownReduce() );

		Buff.affect( hero, FormationStance.class, 2f );
		FormationCooldown cdBuff = Buff.affect( hero, FormationCooldown.class, cd );
		cdBuff.totalCooldown = cd;

		if (hero.sprite != null) {
			hero.sprite.showStatus( CharSprite.POSITIVE, "剑阵" );
		}
		com.watabou.noosa.audio.Sample.INSTANCE.play( Assets.Sounds.DUELIST_BLOCK );
		GLog.p( "剑阵：万剑护体，本回合完全格挡一次物理伤害！" );

		hero.spendAndNext( 1f );
		return true;
	}

	/**
	 * Char.damage 钩子：剑阵完全格挡一次物理伤害（魔法/DOT 不挡）；
	 * 踏剑而行 +3 减免 20% 近身非远程伤害。
	 */
	public static int onHeroDamaged( Hero hero, int dmg, Object src ) {
		if (hero == null || dmg <= 0) return dmg;

		FormationStance stance = hero.buff( FormationStance.class );

		//落石（2026-10-31）：剑阵整块挡下，改为下回合沿来源方向前方 6 格落石反弹
		if (stance != null
				&& com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RockfallParry.isRockfall()) {
			Char attacker = src instanceof Char ? (Char)src : null;
			stance.lastAttacker = attacker;
			Buff.detach( hero, FormationStance.class );

			com.watabou.noosa.audio.Sample.INSTANCE.play( Assets.Sounds.DUELIST_BLOCK );
			if (hero.sprite != null) {
				hero.sprite.showStatus( CharSprite.POSITIVE, "格挡!" );
			}
			GLog.p( "剑阵：格挡了落石！" );
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RockfallParry
					.reflect( hero, attacker, dmg );
			onFullBlock( hero, attacker );
			return 0;
		}

		if (stance != null
				&& com.shatteredpixel.shatteredpixeldungeon.items.armor.BreakableMail
						.isPhysicalDamageSource( src )) {
			Char attacker = src instanceof Char ? (Char)src : null;
			stance.lastAttacker = attacker;
			Buff.detach( hero, FormationStance.class );

			com.watabou.noosa.audio.Sample.INSTANCE.play( Assets.Sounds.DUELIST_BLOCK );
			if (hero.sprite != null) {
				hero.sprite.showStatus( CharSprite.POSITIVE, "格挡!" );
			}
			GLog.p( "剑阵：完全格挡了 " + dmg + " 点物理伤害！" );
			onFullBlock( hero, attacker );
			return 0;
		}

		//踏剑而行 +3：飞行时减免 20% 近身（非远程）伤害
		if (hero.buff( RideSwordBuff.class ) != null
				&& hero.pointsInTalent( Talent.JX_RIDE_SWORD ) >= 3
				&& src instanceof Char
				&& ((Char)src).alignment == Char.Alignment.ENEMY
				&& com.shatteredpixel.shatteredpixeldungeon.Dungeon.level != null
				&& com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.adjacent(
						hero.pos, ((Char)src).pos )) {
			dmg = Math.max( 1, Math.round( dmg * 0.8f ) );
		}

		return dmg;
	}

	/** 完全格挡后的「反击」：攻速/移速 buff；+3 立刻反击一次 */
	private static void onFullBlock( Hero hero, Char attacker ) {
		int lvl = hero.pointsInTalent( Talent.JX_COUNTER );
		if (lvl <= 0) return;

		float pct = lvl >= 3 ? 0.6f : (lvl >= 2 ? 0.4f : 0.2f);
		CounterSpeed cs = Buff.affect( hero, CounterSpeed.class, 2f );
		cs.mult = pct;

		if (lvl >= 3 && attacker != null && attacker.isAlive()
				&& com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.adjacent(
						hero.pos, attacker.pos )) {
			if (hero.sprite != null) hero.sprite.attack( attacker.pos );
			hero.attack( attacker );
			GLog.p( "反击：顺势还了一剑！" );
		}
	}

	/** 反击 buff 的攻速/移速倍率（无 buff 返回 1） */
	public static float counterSpeedMultiplier( Hero hero ) {
		if (hero == null) return 1f;
		CounterSpeed cs = hero.buff( CounterSpeed.class );
		return cs == null ? 1f : 1f + cs.mult;
	}

	/** Char.add 钩子：剑阵期间免疫硬控并反弹（与武术大师同口径） */
	public static boolean onHardControlBlocked( Hero hero ) {
		FormationStance stance = hero.buff( FormationStance.class );
		if (stance == null) return false;

		Buff.detach( hero, FormationStance.class );
		com.watabou.noosa.audio.Sample.INSTANCE.play( Assets.Sounds.DUELIST_BLOCK );

		if (stance.lastAttacker != null && stance.lastAttacker.isAlive()) {
			Buff.affect( stance.lastAttacker,
					com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo.class, 2f );
			GLog.w( "剑阵：格挡了硬控，并反弹使 " + stance.lastAttacker.name() + " 眩晕 2 回合！" );
		} else {
			GLog.w( "剑阵：格挡了硬控效果！" );
		}
		onFormationStatusBlocked( hero );
		return true;
	}

	/** 成功格挡状态类效果 → 返还 50% 剩余剑位冷却（与武术大师口径一致） */
	public static void onFormationStatusBlocked( Hero hero ) {
		FormationCooldown cd = hero.buff( FormationCooldown.class );
		if (cd == null) return;
		float left = cd.cooldown();
		if (left <= 0f) return;
		cd.reduceCooldownBy( left * 0.5f );
		if (hero.sprite != null) hero.sprite.showStatus( CharSprite.POSITIVE, "冷却返还!" );
	}

	/** 熟练：命中精度倍率（-35% / -25% / -5%）；未选专精或无天赋返回 1 */
	public static float proficiencyAccuracyMultiplier( Hero hero ) {
		if (hero == null || !hasSpecialty( hero, SPEC_FORMATION )) return 1f;
		int lvl = hero.pointsInTalent( Talent.JX_PROFICIENCY );
		if (lvl <= 0) return 1f;
		return lvl >= 3 ? 0.95f : (lvl >= 2 ? 0.75f : 0.65f);
	}

	/** 飞剑 +3：无视墙体攻击 */
	public static boolean flyingSwordIgnoresWalls( Hero hero ) {
		return hero != null && hasSpecialty( hero, SPEC_FORMATION )
				&& hero.pointsInTalent( Talent.JX_FLYING_SWORD ) >= 3;
	}

	/** 飞剑转移目标：优先最近敌人；+2 优先低生命值 */
	private static Char retargetEnemy( Hero hero ) {
		if (hero == null || com.shatteredpixel.shatteredpixeldungeon.Dungeon.level == null) return null;
		int lvl = hero.pointsInTalent( Talent.JX_FLYING_SWORD );
		boolean lowHpFirst = lvl >= 2;
		boolean throughWalls = lvl >= 3;

		Char best = null;
		float bestHp = Float.MAX_VALUE;
		int bestDist = Integer.MAX_VALUE;
		for (Char c : com.shatteredpixel.shatteredpixeldungeon.actors.Actor.chars()) {
			if (c == hero || !c.isAlive() || c.alignment != Char.Alignment.ENEMY) continue;
			int d = com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.distance( hero.pos, c.pos );
			if (d > com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.JunWangSword.REACH) continue;
			if (!throughWalls
					&& !com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.heroFOV[c.pos]) continue;

			float hp = c.HP / (float)Math.max( 1, c.HT );
			if (best == null
					|| (lowHpFirst && hp < bestHp)
					|| (lowHpFirst && hp == bestHp && d < bestDist)
					|| (!lowHpFirst && d < bestDist)) {
				best = c; bestHp = hp; bestDist = d;
			}
		}
		return best;
	}

	/**
	 * 一把悬浮剑出手：+2 对 15% 以下生命目标把 20% 伤害转为真实伤害。
	 * 走 shoot 完整投掷链路，保证命中/暴击/词条/攻击特效生效。
	 */
	private static void fireFloatingSword( Hero hero, final MeleeWeapon w, Char target, float mult ) {
		if (hero == null || w == null || target == null || !target.isAlive()) return;

		if (hero.pointsInTalent( Talent.JX_FLYING_SWORD ) >= 2
				&& target.HP < target.HT * 0.15f) {
			int estimate = Math.max( 1, Math.round( w.damageRoll( hero ) * mult ) );
			int truePart = Math.max( 1, Math.round( estimate * 0.2f ) );
			com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs
					.dealTrueDamage( target, truePart, hero );
			mult *= 0.8f;
			if (!target.isAlive()) return;
		}
		//虾哥之英灵：金光期间飞剑沿途伤害（主目标由下方 shoot 结算；处斩回血见 onHit）
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SpiritBlade spirit =
				hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SpiritBlade.class );
		if (spirit != null) spirit.swordPath( w, target, mult );
		if (!target.isAlive()) return;

		//副剑命中：附伤 ×0.2 / 诅咒不触发 / 词条技能概率 ×0.2（主剑射出去时不置位，仍全效）
		boolean subSword = !isMainSwordAttack( hero, w );
		if (subSword) subSwordHitBegin();
		boolean hit;
		try {
			hit = hero.shoot( target, w, mult, 0f, 1f );
		} finally {
			if (subSword) subSwordHitEnd();
		}
		if (hit && spirit != null && hero.isAlive()) spirit.onHit( hero );
	}

	/** 德玛西亚「大反派」：记录敌人对英雄造成的实际掉血（仅本场战斗，脱战即清除）。 */
	public static void onEnemyHpLost( Hero hero, Char attacker, int hpLost ) {
		if (hero == null || attacker == null || hpLost <= 0) return;
		if (hero.heroClass != com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.JIANXIAN) return;
		if (attacker == hero || attacker.alignment != Char.Alignment.ENEMY) return;
		if (hero.pointsInTalent( Talent.JX_DM_VILLAIN ) < 1) return;

		com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.jianxian.Demacia.VillainTracker t =
				Buff.affect( hero, com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.jianxian
						.Demacia.VillainTracker.class );
		Integer prev = t.lost.get( attacker.id() );
		t.lost.put( attacker.id(), (prev == null ? 0 : prev) + hpLost );
	}

	/** 德玛西亚「真伤打击」：主剑命中的 5/10/15/20% 伤害转为真实伤害。 */
	public static int convertMainSwordTrueDamage( Hero hero, Char defender, int dmg ) {
		if (hero == null || defender == null || dmg <= 0) return dmg;
		int p = hero.pointsInTalent( Talent.JX_DM_TRUEDMG );
		if (p <= 0) return dmg;

		float[] pct = {0.05f, 0.10f, 0.15f, 0.20f};
		int truePart = Math.max( 1, Math.round( dmg * pct[Math.min( p, 4 ) - 1] ) );
		//命中本身要留下伤害，且不在 proc 里把目标打死（避免后续结算访问死亡目标）
		if (truePart >= dmg || defender.HP <= truePart) return dmg;

		com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs
				.dealTrueDamage( defender, truePart, hero );
		return dmg - truePart;
	}

	/** 踏剑而行：选择一把悬浮剑起飞 */
	public static boolean tryRideSword( final Hero hero ) {
		if (hero == null || !hero.isAlive()) return false;
		if (!hasSpecialty( hero, SPEC_FORMATION )) return false;
		int lvl = hero.pointsInTalent( Talent.JX_RIDE_SWORD );
		if (lvl <= 0) return false;
		if (hero.paralysed > 0) return false;

		if (hero.buff( RideSwordBuff.class ) != null) {
			GLog.w( "踏剑而行：已经在飞行中。" );
			return true;
		}
		if (hero.buff( RideSwordCooldown.class ) != null) {
			GLog.w( "踏剑而行：冷却中（剩余 "
					+ (int)Math.ceil( hero.buff( RideSwordCooldown.class ).visualcooldown() ) + " 回合）" );
			return true;
		}

		ArrayList<MeleeWeapon> swords = floatingSwords( hero );
		if (swords.isEmpty()) {
			GLog.w( "踏剑而行：没有可用的悬浮剑。" );
			return true;
		}

		if (swords.size() == 1) {
			startRide( hero, swords.get( 0 ), lvl );
		} else {
			final String[] options = new String[swords.size()];
			for (int i = 0; i < swords.size(); i++) {
				options[i] = swords.get( i ).name() + " +" + swords.get( i ).level();
			}
			final ArrayList<MeleeWeapon> list = swords;
			com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.show(
					new com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions(
							com.shatteredpixel.shatteredpixeldungeon.ui.Icons.get(
									com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.JIANXIAN ),
							"踏剑而行", "选择要踏的剑：", options ) {
						@Override
						protected void onSelect( int index ) {
							if (index >= 0 && index < list.size()) {
								startRide( hero, list.get( index ), lvl );
							}
						}
					} );
		}
		return true;
	}

	private static void startRide( Hero hero, MeleeWeapon sword, int lvl ) {
		float turns = 15f;
		float cd = lvl >= 2 ? 220f : 250f;
		cd = Math.max( 1f, cd - hero.talentCooldownReduce() );

		RideSwordBuff buff = Buff.affect( hero, RideSwordBuff.class, turns );
		buff.swordClass = sword.getClass().getName();
		buff.swordLevel = sword.level();
		RideSwordCooldown cooldown = Buff.affect( hero, RideSwordCooldown.class, cd );
		cooldown.totalCooldown = cd;
		Buff.prolong( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Levitation.class, turns );

		if (hero.sprite != null) hero.sprite.operate( hero.pos );
		com.watabou.noosa.audio.Sample.INSTANCE.play( Assets.Sounds.EVOKE );
		//+2 视野越墙：立即刷新一次 FOV，避免要等下次移动才生效
		com.shatteredpixel.shatteredpixeldungeon.Dungeon.observe();
		GLog.p( "踏剑而行：你御剑而起，持续 " + (int)turns + " 回合。" );
	}

	/** +2：飞行时视野越墙 */
	public static boolean hasWallSight( Hero hero ) {
		return hero != null && hero.buff( RideSwordBuff.class ) != null
				&& hero.pointsInTalent( Talent.JX_RIDE_SWORD ) >= 2;
	}

	/** +3：飞行时闪避 +20% */
	public static float rideEvasionMultiplier( Hero hero ) {
		return hero != null && hero.buff( RideSwordBuff.class ) != null
				&& hero.pointsInTalent( Talent.JX_RIDE_SWORD ) >= 3 ? 1.2f : 1f;
	}

	/** 该剑是否正被当作坐骑（飞行期间不参与攻击） */
	private static boolean isMountedSword( Hero hero, MeleeWeapon w ) {
		RideSwordBuff r = hero.buff( RideSwordBuff.class );
		return r != null && r.swordClass != null
				&& r.swordClass.equals( w.getClass().getName() )
				&& r.swordLevel == w.level();
	}

	//==================== 通用：小甜点也爱吃 ====================

	/** 击杀掉落破损蜂蜜罐（5%/7%/9%） */
	public static void onHeroKill( Hero hero, Char victim ) {
		if (hero == null || victim == null) return;
		int lvl = hero.pointsInTalent( Talent.JX_DESSERT );
		if (lvl <= 0) return;

		float chance = lvl >= 3 ? 0.09f : (lvl >= 2 ? 0.07f : 0.05f);
		if (com.watabou.utils.Random.Float() >= chance) return;

		com.shatteredpixel.shatteredpixeldungeon.items.Honeypot.ShatteredPot pot =
				new com.shatteredpixel.shatteredpixeldungeon.items.Honeypot.ShatteredPot();
		if (!pot.collect( hero.belongings.backpack )) {
			com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.drop( pot, hero.pos );
		}
		GLog.p( "小甜点也爱吃：捡到一份破损蜂蜜罐。" );
	}

	/** 食用蜂蜜食物：回血 3/5/10 + 滋润 15/20/25 回合 */
	public static void onFoodEaten( Hero hero, Item food ) {
		if (hero == null || food == null) return;
		int lvl = hero.pointsInTalent( Talent.JX_DESSERT );
		if (lvl <= 0) return;
		if (!(food instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.HoneyPie)
				&& !(food instanceof com.shatteredpixel.shatteredpixeldungeon.items.food.HoneyBeef)) {
			return;
		}

		int heal = lvl >= 3 ? 10 : (lvl >= 2 ? 5 : 3);
		int nourish = lvl >= 3 ? 25 : (lvl >= 2 ? 20 : 15);

		heal = Math.min( heal, hero.HT - hero.HP );
		if (heal > 0) {
			hero.HP += heal;
			if (hero.sprite != null) {
				hero.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( heal ),
						com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText.HEALING );
			}
		}
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Nourished n =
				Buff.affect( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Nourished.class );
		n.add( nourish );
		GLog.p( "小甜点也爱吃：蜂蜜的甜意在心头化开（+" + heal + " 生命，滋润 " + nourish + " 回合）。" );
	}

	//==================== T3 盘古重剑：回收 / 巨剑格挡 / 筑墙 ====================

	/** 盘古重剑专精：本命主剑的攻击间隔下限（最快 1 回合攻击一次） */
	public static final float PANGU_MIN_DELAY = 1f;
	/** 盘古重剑专精：本命主剑的攻击间隔上限（最慢 2 回合攻击一次） */
	public static final float PANGU_MAX_DELAY = 2f;

	/**
	 * 盘古重剑专精（2026-11-01 玩家口径）：本命主剑的最终攻击间隔锁定在 1~2 回合。
	 * 不管悟性/反击/亮剑/狂暴/护甲等攻速加成叠多少，最快也是 1 回合一次；
	 * 等级进阶带来的减速最多拖到 2 回合一次。
	 * 只在「用本命主剑攻击」时生效；困惑之眼、克苏鲁速度税这类强制改速的效果仍然优先（本方法在它们之前调用）。
	 */
	public static float panguFixedDelay( Hero hero, float delay ) {
		if (hero == null || !hasSpecialty( hero, SPEC_PANGU )) return delay;
		if (hero.belongings == null) return delay;
		if (!isMainSwordAttack( hero, hero.belongings.attackingWeapon() )) return delay;
		return Math.max( PANGU_MIN_DELAY, Math.min( PANGU_MAX_DELAY, delay ) );
	}

	/** 主剑临时等级（筑墙，战斗内有效） */
	public static class PanguTempLevel extends Buff {
		public int amount = 0;

		@Override
		public boolean act() {
			spend( com.shatteredpixel.shatteredpixeldungeon.actors.Actor.TICK );
			return true;
		}

		private static final String AMT = "amt";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( AMT, amount );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ) {
			super.restoreFromBundle( bundle );
			amount = bundle.getInt( AMT );
		}
	}

	/** 主剑当前的临时等级加成（筑墙） */
	public static int tempSwordLevel( Hero hero ) {
		if (hero == null) return 0;
		PanguTempLevel t = hero.buff( PanguTempLevel.class );
		return t == null ? 0 : t.amount;
	}

	/** 是否可回收为「主剑升级」：盘古专精 / 背包中的近战武器 / 非主剑本身 / 主剑在手 */
	public static boolean canRecycleToMainSword( Item item, Hero hero ) {
		if (hero == null || !(item instanceof MeleeWeapon)) return false;
		if (!hasSpecialty( hero, SPEC_PANGU )) return false;
		if (item instanceof JunWangSword) return false;
		//装备中的武器不可回收（与骑士「维修匠」口径一致，避免回收后武器槽变空）
		if (item.isEquipped(hero)) return false;
		//必须先持有主剑，否则回收无处可去
		return findMainSword( hero ) != null;
	}

	/**
	 * 这次攻击是不是**本命主剑**发起的（近战、投掷、千万剑决射出去的主剑都算）。
	 * 其他悬浮剑（齐射 / 千万剑决里的副剑）返回 false。
	 * 剑力掌控的计数入口：默认只看主剑；千万剑决专精时额外接受任意剑类武器攻击
	 * （见 Hero.attack 入口的 inSubSwordHit 排除）。
	 */
	public static boolean isMainSwordAttack( Hero hero, Item weapon ) {
		if (hero == null || !(weapon instanceof JunWangSword)) return false;
		return weapon == findMainSword( hero );
	}

	/** 在随身物品中查找本命主剑（含装备槽与背包） */
	public static JunWangSword findMainSword( Hero hero ) {
		if (hero == null || hero.belongings == null) return null;
		//【并发】本方法也在渲染线程（JianXianSwordLayer.follow）每帧调用：
		//Belongings 迭代器会同时遍历背包 ArrayList，actor 线程增删时会抛 CME 导致闪退。
		//改为「先看装备槽 → 再遍历背包快照」。
		KindOfWeapon w = hero.belongings.weapon();
		if (w instanceof JunWangSword) return (JunWangSword) w;
		Item second = hero.belongings.secondWep();
		if (second instanceof JunWangSword) return (JunWangSword) second;
		try {
			for (Item it : hero.belongings.backpack.items.toArray( new Item[0] )) {
				if (it instanceof JunWangSword) return (JunWangSword) it;
			}
		} catch (RuntimeException race) {
			//并发增删背包：这一帧当作没找到，下一帧重算
		}
		return null;
	}

	/**
	 * 回收：消耗该近战武器，主剑 +1 级（成长 1-1、10 级后 1-2，见 JunWangSword.min/max）
	 */
	public static void recycleToMainSword( Hero hero, Item item ) {
		if (!canRecycleToMainSword( item, hero )) return;

		JunWangSword main = findMainSword( hero );
		if (main == null) {
			GLog.w( com.shatteredpixel.shatteredpixeldungeon.messages.Messages
					.get( JianXianTalentFuncs.class, "recycle_no_main" ) );
			return;
		}

		String oldName = item.name();
		main.upgrade();                       // 主剑 +1 级（阶段进阶：贴图随等级变化）
		item.detachAll( hero.belongings.backpack );
		Item.updateQuickslot();               // 快捷栏图标立即刷新为新阶段

		GLog.p( com.shatteredpixel.shatteredpixeldungeon.messages.Messages
				.get( JianXianTalentFuncs.class, "recycle_done",
						com.shatteredpixel.shatteredpixeldungeon.messages.Messages.titleCase( oldName ) ) );
	}

	/** 巨剑格挡：使用主剑攻击后获得护盾（20/40/50，持续到战斗结束），4 回合冷却 */
	public static void onPanguAttack( Hero hero ) {
		if (hero == null || !hasSpecialty( hero, SPEC_PANGU )) return;
		int lvl = hero.pointsInTalent( Talent.JX_GREAT_PARRY );
		if (lvl <= 0) return;
		//2026-10-26 用户口径：新增 4 回合冷却，冷却中不再刷新护盾
		if (hero.buff( GreatParryCooldown.class ) != null) return;

		int shield = lvl >= 3 ? 50 : (lvl >= 2 ? 40 : 20);
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier b =
				Buff.affect( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier.class );
		if (b.shielding() < shield) b.setShield( shield );
		Buff.affect( hero, GreatParryCooldown.class, 4f );
	}

	/** 巨剑格挡冷却：4 回合内无法再次获得格挡护盾 */
	public static class GreatParryCooldown extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff {
		@Override
		public int icon() {
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.TIME;
		}

		@Override
		public void tintIcon( com.watabou.noosa.Image icon ) {
			icon.hardlight( 0.85f, 0.7f, 0.4f );
		}

		@Override
		public float iconFadePercent() {
			return Math.max( 0, Math.min( 1f, visualcooldown() / 4f ) );
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString( (int)Math.ceil( visualcooldown() ) );
		}

		@Override
		public String toString() {
			return "巨剑格挡冷却";
		}

		@Override
		public String name() {
			return toString();
		}

		/** 补文案：原先未覆写 desc，buff 详情会显示 NO TEXT FOUND。 */
		@Override
		public String desc() {
			return "巨剑格挡冷却中，剩余 " + (int)Math.ceil( visualcooldown() ) + " 回合，期间无法再次获得格挡护盾。";
		}
	}

	/** 筑墙：战斗开始时获得护盾并使主剑临时提升等级 */
	public static void onPanguCombatStart( Hero hero ) {
		if (hero == null || !hasSpecialty( hero, SPEC_PANGU )) return;
		int lvl = hero.pointsInTalent( Talent.JX_BUILD_WALL );
		if (lvl <= 0) return;

		int shield = lvl >= 3 ? 50 : (lvl >= 2 ? 40 : 20);
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier b =
				Buff.affect( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier.class );
		if (b.shielding() < shield) b.setShield( shield );

		PanguTempLevel t = Buff.affect( hero, PanguTempLevel.class );
		t.amount = lvl;

		if (hero.sprite != null) {
			hero.sprite.showStatus( CharSprite.POSITIVE, "+" + shield );
		}
		GLog.p( com.shatteredpixel.shatteredpixeldungeon.messages.Messages
				.get( JianXianTalentFuncs.class, "build_wall_start", shield, lvl ) );
	}

	/** 战斗结束时清理：移除主剑临时等级 + 清空大反派记录 */
	public static void onPanguCombatEnd( Hero hero ) {
		if (hero == null) return;
		Buff.detach( hero, PanguTempLevel.class );
		//2026-10-26 用户口径：大反派是临时效果，脱战即清除
		Buff.detach( hero, com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.jianxian
				.Demacia.VillainTracker.class );
	}

	//==================== 变化之术 ====================

	/** 变化之术冷却：按楼层计（readyDepth 之前不可再嬗变） */
	public static class TransmuteCooldown extends Buff {
		public int readyDepth = 0;
		{ actPriority = HERO_PRIO + 1; }

		@Override
		public boolean act() {
			spend( com.shatteredpixel.shatteredpixeldungeon.actors.Actor.TICK );
			return true;
		}

		private static final String READY_DEPTH = "ready_depth";

		@Override
		public void storeInBundle( com.watabou.utils.Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( READY_DEPTH, readyDepth );
		}

		@Override
		public void restoreFromBundle( com.watabou.utils.Bundle bundle ) {
			super.restoreFromBundle( bundle );
			readyDepth = bundle.getInt( READY_DEPTH );
		}
	}

	/** 当前是否处于嬗变冷却中 */
	public static boolean transmuteOnCooldown( Hero hero ) {
		TransmuteCooldown cd = hero.buff( TransmuteCooldown.class );
		return cd != null && com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth < cd.readyDepth;
	}

	/**
	 * 是否可嬗变：剑仙 / 已点变化之术 / 目标已鉴定未诅咒 / 冷却就绪，
	 * 且必须是「剑类」（名字带「剑」）；变化之术 +2 额外开放「名字带刃」的武器。
	 * 主剑（君王之剑）不可嬗变。
	 */
	public static boolean canTransmute( Item item, Hero hero ) {
		if (hero == null || !(item instanceof MeleeWeapon)) return false;
		//蜕变秘卷跨职业获得「变化之术」时同样可用（与项目统一口径 isClassOrMeta 对齐）
		if (!hero.isClassOrMeta( HeroClass.JIANXIAN )) return false;
		int lvl = hero.pointsInTalent( Talent.JX_TRANSMUTE );
		if (lvl <= 0) return false;

		MeleeWeapon w = (MeleeWeapon) item;
		if (!w.isIdentified() || w.cursed) return false;
		if (w instanceof JunWangSword) return false;   // 本命主剑不可嬗变
		//剑类判定口径：只看名字带不带「剑」（2026-10-25 用户口径，不看类型/阶数）
		if (!isSword( w ) && !(lvl >= 2 && isBlade( w ))) return false;
		return !transmuteOnCooldown( hero );
	}

	/**
	 * 剑类：名字带「剑」。
	 * 直接复用剑袋的判断（同一条口径），额外排除「破损剑柄」这类名字带剑的伪剑，
	 * 否则能拿废铁柄嬗变出一把真剑。
	 */
	public static boolean isSword( Item item ) {
		return item != null && com.shatteredpixel.shatteredpixeldungeon.items.artifacts
				.LegendarySwordBag.isSwordWeapon( item );
	}

	/** 刃类：名字带「刃」（变化之术 +2 才可嬗变） */
	public static boolean isBlade( Item item ) {
		return item != null && item.name().contains( "刃" );
	}

	/**
	 * 变化之术：把目标剑替换为同阶的另一把随机剑（保留强化等级），并进入楼层冷却。
	 */
	public static void transmute( Hero hero, Item item ) {
		if (!canTransmute( item, hero )) return;

		MeleeWeapon old = (MeleeWeapon) item;
		MeleeWeapon replacement = randomSameTierSword( old.tier, old );
		if (replacement == null) {
			GLog.w( com.shatteredpixel.shatteredpixeldungeon.messages.Messages
					.get( JianXianTalentFuncs.class, "transmute_no_target" ) );
			return;
		}

		//保留强化等级与鉴定状态
		replacement.level( old.level() );
		replacement.identify();

		//装备槽里的武器（主手/副手）不走 collect：否则同一实例会同时存在于背包与装备槽，
		//日后换装/丢弃时被当成两把剑（复制品）；旧实现只处理主手，副手嬗变后原剑还留在副手槽。
		boolean inWeaponSlot = hero.belongings.weapon == old;
		boolean inSecondSlot = !inWeaponSlot && hero.belongings.secondWep == old;

		old.detachAll( hero.belongings.backpack );
		if (inWeaponSlot){
			hero.belongings.weapon = replacement;
			replacement.activate( hero );
		} else if (inSecondSlot){
			hero.belongings.secondWep = replacement;
			replacement.activate( hero );
		} else {
			replacement.collect( hero.belongings.backpack );
		}

		//楼层冷却：+1 为 2 层，+2 为 1 层
		int lvl = hero.pointsInTalent( Talent.JX_TRANSMUTE );
		TransmuteCooldown cd = Buff.affect( hero, TransmuteCooldown.class );
		cd.readyDepth = com.shatteredpixel.shatteredpixeldungeon.Dungeon.depth + (lvl >= 2 ? 1 : 2);

		GLog.p( com.shatteredpixel.shatteredpixeldungeon.messages.Messages
				.get( JianXianTalentFuncs.class, "transmute_done",
						com.shatteredpixel.shatteredpixeldungeon.messages.Messages.titleCase( replacement.name() ) ) );
	}

	/**
	 * 同阶随机剑（只取名字带「剑」的，排除 unique 与自身同类）。
	 * 同阶没有别的剑时退回「任意阶随机剑」——否则某些阶只有一把剑，嬗变会直接失败。
	 * 注意：必须遍历 WEP_T1~WEP_T5。武器生成早已按阶拆分类别，
	 * Category.WEAPON.classes 是空数组（2026-10-25 排查：旧实现遍历它，池子恒空 → 任何剑都嬗变不了）。
	 */
	private static MeleeWeapon randomSameTierSword( int tier, MeleeWeapon exclude ) {
		ArrayList<MeleeWeapon> sameTier = new ArrayList<>();
		ArrayList<MeleeWeapon> anyTier  = new ArrayList<>();
		for (com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category cat : new com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category[]{
				com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.WEP_T1,
				com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.WEP_T2,
				com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.WEP_T3,
				com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.WEP_T4,
				com.shatteredpixel.shatteredpixeldungeon.items.Generator.Category.WEP_T5 }) {
			for (Class<?> c : cat.classes) {
				if (!MeleeWeapon.class.isAssignableFrom( c )) continue;
				if (c ==JunWangSword.class) continue;
				try {
					MeleeWeapon w = (MeleeWeapon) c.newInstance();
					if (!isSword( w )) continue;
					if (w.unique) continue;
					if (exclude != null && w.getClass() == exclude.getClass()) continue;
					anyTier.add( w );
					if (w.tier == tier) sameTier.add( w );
				} catch (Exception ignored) {
				}
			}
		}
		ArrayList<MeleeWeapon> pool = sameTier.isEmpty() ? anyTier : sameTier;
		if (pool.isEmpty()) return null;
		return pool.get( com.watabou.utils.Random.Int( pool.size() ) );
	}

	/**
	 * 剑仙「武器精通」：装备近战武器命中敌人时累计，满 30 次自动鉴定背包中一件近战武器。
	 * 只鉴定「未鉴定」的近战武器；背包里没有可鉴定目标时计数保留，等有目标再触发。
	 */
	public static void onMeleeHitForMastery( Hero hero ) {
		if (hero == null) return;
		if (hero.pointsInTalent( Talent.JX_WEAPON_MASTERY ) <= 0) return;

		WeaponMasteryCounter counter = Buff.affect( hero, WeaponMasteryCounter.class );
		counter.countUp( 1 );

		if (counter.count() >= MASTERY_HITS) {
			Item target = null;
			for (Item it : hero.belongings.backpack.items) {
				if (it instanceof MeleeWeapon && !it.isIdentified()) {
					target = it;
					break;
				}
			}
			if (target != null) {
				counter.countDown( MASTERY_HITS );
				target.identify();
				GLog.p( com.shatteredpixel.shatteredpixeldungeon.messages.Messages
						.get( JianXianTalentFuncs.class, "mastery_identify",
								com.shatteredpixel.shatteredpixeldungeon.messages.Messages.titleCase( target.name() ) ) );
			}
		}
	}

	/** 千万剑决专精固定的悬浮剑位（不含主剑） */
	public static final int FORMATION_SLOTS = 3;

	/** 悬浮剑位总数（不含主剑）：剑力掌控 +0~2，千万剑决 +3；剑阵冷却期间 -1。盘古重剑恒为 0。 */
	public static int floatingSlotCount( Hero hero ) {
		if (hero == null) return 0;
		//盘古重剑：只有本命主剑能悬浮，副剑位一律不给（玩家 2026-10-27 口径）
		if (hasSpecialty( hero, SPEC_PANGU )) return 0;
		int max = hero.pointsInTalent( Talent.JX_SWORD_CTRL );
		if (hasSpecialty( hero, SPEC_FORMATION )) max += FORMATION_SLOTS;
		//剑阵冷却期间该剑位被占用：可悬浮数量 -1（剑本身不销毁）
		if (hero.buff( FormationCooldown.class ) != null) max--;
		return max;
	}

	/**
	 * 可悬浮的剑列表（背包上方的优先）。
	 * 条件（用户口径）：已鉴定、未被诅咒、力量足够；主剑本身不计入其他剑。
	 * 数量上限 = 剑力掌控天赋点数（+1 一把 / +2 两把）
	 *          + 千万剑决专精固定 +3（选了子职业就给，不占天赋点）。
	 * 见 {@link #floatingSlotCount(Hero)}。
	 */
	public static ArrayList<MeleeWeapon> floatingSwords( Hero hero ) {
		ArrayList<MeleeWeapon> out = new ArrayList<>();
		if (hero == null || hero.belongings == null) return out;

		int max = floatingSlotCount( hero );
		if (max <= 0) return out;

		//【并发崩溃修复】本方法每帧在渲染线程被 JianXianSwordLayer.follow 调用（HeroSprite.draw 路径），
		//而 actor 线程会同时增删 hero.belongings.backpack.items（拾取/掉落/嬗变/回收等）。
		//直接 for-each 背包 ArrayList 会抛 ConcurrentModificationException
		//（实机 FATAL: SHPD Render Thread / floatingSwords）。统一兜 RuntimeException
		//（CME 与 AIOOBE 均覆盖）；命中则返回本帧已选出的部分，下一帧重算，绝不崩溃。
		//findMainSword 遍历 hero.belongings 也在 try 内（同一并发风险）。
		//口径同 SquadHealthBar.update 的 v2 修复。
		try {
			//主剑按实例排除：本命主剑可能在装备槽，也可能在背包里（装备了别的武器时），
			//两种位置都不算「其他剑」，否则它会作为齐射剑飞出去、命中后又算一次主剑攻击
			MeleeWeapon mainSword = findMainSword( hero );

			boolean mountedSkipped = false;
			for (Item it : hero.belongings.backpack.items) {
				if (out.size() >= max) break;
				if (!(it instanceof MeleeWeapon)) continue;

				MeleeWeapon w = (MeleeWeapon) it;
				if (w == hero.belongings.weapon()) continue;   // 主剑不算「其他剑」
				if (mainSword != null && w == mainSword) continue;
				//文案口径「背包中的剑」：复用剑袋的剑类判定（排除锤/斧/矛及手里剑等伪剑）
				if (!com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LegendarySwordBag
						.isSwordWeapon( w )) continue;
				if (!w.isIdentified()) continue;
				if (w.cursed) continue;
				//熟练：可无视力量需求悬浮剑
				if (w.STRReq() > hero.STR()
						&& hero.pointsInTalent( Talent.JX_PROFICIENCY ) <= 0) continue;
				//踏剑而行：飞行期间作为坐骑的剑不参与攻击（只排除一把）
				if (!mountedSkipped && isMountedSword( hero, w )) {
					mountedSkipped = true;
					continue;
				}

				out.add( w );
			}
		} catch (RuntimeException race) {
			//并发增删背包：放弃本帧剩余候选
		}
		return out;
	}

	//==================== 副剑命中削弱（2026-10-26 用户口径）====================
	// 副剑（剑力掌控齐射 / 千万剑决里的非主剑）只造成主剑 20% 的伤害，
	// 命中时的词条效果也按同一口径削：附伤 ×0.2、诅咒不触发、词条技能概率 ×0.2。
	// 主剑自己射出去（远程）仍按全效结算，所以只有非主剑的结算才置位。
	// 结算在同一线程里同步发生（hero.shoot → Char.attack → Weapon.proc），用计数器兼容嵌套。
	private static volatile int subSwordHits = 0;

	/** 当前是否正在结算「副剑」的命中（Weapon.proc / AffixCombatFuncs 只读这个） */
	public static boolean inSubSwordHit() {
		return subSwordHits > 0;
	}

	public static void subSwordHitBegin() {
		subSwordHits++;
	}

	public static void subSwordHitEnd() {
		if (subSwordHits > 0) subSwordHits--;
	}

	/**
	 * 装备本命主剑近战攻击时调用（Hero.attack 入口，只算真实的主剑挥砍）。
	 * 选择千万剑决专精后，Hero.attack 对任意剑类武器攻击也会调用本方法。
	 * 累计 VOLLEY_INTERVAL(3) 次只是「蓄满」，真正触发齐射的是**下一次**攻击（齐射不额外消耗回合）。
	 */
	public static void onSwordHit( Hero hero, Char enemy ) {
		if (hero == null || enemy == null || !enemy.isAlive()) return;
		//千万剑决专精自带剑位：没点剑力掌控也能触发齐射（否则选了子职业反而打不出剑）
		if (floatingSlotCount( hero ) <= 0) return;

		SwordCtrlCounter counter = Buff.affect( hero, SwordCtrlCounter.class );
		counter.countUp( 1 );
		//> 而不是 >=：第 3 次攻击只蓄满，下一击（第 4 次）才放齐射
		if (counter.count() > VOLLEY_INTERVAL) {
			counter.countDown( VOLLEY_INTERVAL + 1 );
			volley( hero, enemy );
		}
	}

	/**
	 * 飞剑演出：把悬浮层里那把剑**本体**飞向目标（出鞘 → 斜劈 → 飞回），
	 * onHit 在「抵达目标」那一刻回调（伤害与后续逻辑都在这里结算）。
	 *
	 * 返回 false = 这次没法演（非剑仙 / 这把剑不在悬浮位 / 已在演出中），
	 * 调用方应立刻同步执行 onHit，保证逻辑不丢。
	 */
	public static boolean playSwordFxFlight( final Hero hero, final MeleeWeapon w,
			final Char target, final Callback onHit ) {
		if (hero == null || w == null || target == null
				|| hero.sprite == null || hero.sprite.parent == null
				|| target.sprite == null) {
			return false;
		}
		if (!(hero.sprite instanceof com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite)) {
			return false;
		}
		final com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite hs =
				(com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) hero.sprite;
		//多把剑可同时飞：每次演出各拿一个 id，互不干扰（旧实现同时只允许一把，第二把只能静默结算）
		final int flightId = hs.startSwordFlight( w, target.sprite );
		if (flightId < 0) return false;

		hero.sprite.parent.add( new com.watabou.noosa.Group() {
			private boolean hitDone = false;
			@Override
			public void update() {
				super.update();
				int r = hs.advanceSwordFlight( flightId, com.watabou.noosa.Game.elapsed );
				if (r == 1 && !hitDone) {
					hitDone = true;
					if (onHit != null) onHit.call();
				}
				if (r == 2) {
					//到达终点前回调还没跑过（演出被提前结束）：补一次，绝不让逻辑悬空
					if (!hitDone && onHit != null) onHit.call();
					kill();
				}
			}
		} );
		return true;
	}

	/**
	 * 一次主剑攻击的「视觉」入口（纯演出，不承载任何结算）：
	 *  - 虾哥之英灵（SpiritBlade）金光期间：悬浮剑平射飞出 + 粒子尾痕（与传奇剑袋同款口径）
	 *  - 平时：悬浮剑本体飘到敌人面前 → 斜劈 → 飞回（见 JianXianSwordLayer）
	 */
	public static void playSwordAttackFx( Hero hero, MeleeWeapon w, Char target ) {
		if (hero == null || w == null || target == null) return;
		if (hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SpiritBlade.class ) != null) {
			playFlatSwordShot( hero, w, target, null );
		} else {
			playSwordFxFlight( hero, w, target, null );
		}
	}

	/**
	 * 平射飞剑：剑锋朝向飞行方向（不旋转）+ 粒子尾痕。
	 * 口径照抄 LegendarySwordBag.SwordAttackSequence.fire（「类似剑袋」）。
	 * 没有场景时直接同步回调，绝不把逻辑悬空。
	 */
	public static void playFlatSwordShot( Hero hero, MeleeWeapon w, Char target, Callback onArrive ) {
		if (hero == null || w == null || target == null || target.sprite == null
				|| hero.sprite == null || hero.sprite.parent == null) {
			if (onArrive != null) onArrive.call();
			return;
		}
		com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite m =
				(com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite) hero.sprite.parent.recycle(
						com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite.class );
		m.reset( hero.sprite.center(),
				com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap
						.raisedTileCenterToWorld( target.pos ),
				w, onArrive );
		m.angularSpeed = 0f;
		m.trail = true;
	}

	/**
	 * 齐射：其他剑依次飞向目标，各造成主剑 20% 伤害。
	 * 每把剑间隔 0.2 秒发射，走 Hero.shoot 的投掷链路（命中/暴击/词条/攻击特效全部生效）。
	 */
	public static void volley( final Hero hero, final Char target ) {
		if (hero == null || target == null || !target.isAlive()) return;

		ArrayList<MeleeWeapon> swords = floatingSwords( hero );
		if (swords.isEmpty()) return;

		final float mult = volleyMultiplier( hero );   // 基础 20% + 悟性属性 9 增幅（上限 +50%）

		//有场景精灵：按间隔逐把发射；否则（极端情况）同步逐把结算
		if (hero.sprite == null || hero.sprite.parent == null) {
			for (MeleeWeapon w : swords) fireVolleySword( hero, w, target, mult );
			return;
		}
		hero.sprite.parent.add( new VolleySequence( hero, target, swords, mult ) );
	}

	/** 齐射单把：结算前再判一次目标存活（飞剑 +1：已死则转向最近敌人，+2 低血优先） */
	static void fireVolleySword( Hero hero, MeleeWeapon w, Char target, float mult ) {
		if (hero == null || !hero.isAlive() || w == null) return;
		Char t = target;
		if (t == null || !t.isAlive()) {
			if (hero.pointsInTalent( Talent.JX_FLYING_SWORD ) <= 0) return;
			t = retargetEnemy( hero );
			if (t == null) return;
		}
		fireFloatingSword( hero, w, t, mult );
	}

	/** 齐射发射序列：按 INTERVAL 逐把射出剑（纯演出，不占回合、不进存档）。 */
	public static class VolleySequence extends com.watabou.noosa.Group {

		//一把剑的完整演出（出鞘 0.14 + 劈砍 0.12 + 归位 0.16 = 0.42s）。
		//2026-10-26：悬浮层支持多把并发演出后，间隔只需让肉眼看清「依次飞出」，
		//不必等前一把回位（5 把剑全演出完也不再拖到 2.2s）。
		private static final float INTERVAL = 0.32f;

		private final Hero hero;
		private final Char target;
		private final ArrayList<MeleeWeapon> queue;
		private final float mult;

		private float timer = 0f;   //第一把立即发射

		public VolleySequence( Hero hero, Char target, ArrayList<MeleeWeapon> swords, float mult ) {
			super();
			this.hero = hero;
			this.target = target;
			this.queue = new ArrayList<>( swords );
			this.mult = mult;
		}

		@Override
		public void update() {
			super.update();
			if (hero == null || !hero.isAlive()
					|| hero.sprite == null || hero.sprite.parent == null) {
				queue.clear();
				kill();
				return;
			}

			timer -= com.watabou.noosa.Game.elapsed;
			if (timer <= 0f && !queue.isEmpty()) {
				final MeleeWeapon w = queue.remove( 0 );

				//每射出一把剑就播一次攻击动作（用户口径：有多少剑就进行多少次攻击动画）
				if (hero.sprite instanceof com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) {
					((com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) hero.sprite)
							.playCosmeticAttack( target != null ? target.pos : -1 );
				}

				//发射时先挑一个活着的目标（原目标已死 → 飞剑 +1 转火）
				Char t = target;
				if (t == null || !t.isAlive()) {
					t = hero.pointsInTalent( Talent.JX_FLYING_SWORD ) > 0 ? retargetEnemy( hero ) : null;
				}

				if (t != null && t.sprite != null) {
					final Char dst = t;
					final Callback onArrive = new Callback() {
						@Override
						public void call() {
							fireVolleySword( hero, w, dst, mult );
						}
					};
					//虾哥之英灵：悬浮剑平射飞出 + 尾痕（与剑袋同款）；平时由剑本体飘出斜劈
					if (hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SpiritBlade.class ) != null) {
						playFlatSwordShot( hero, w, dst, onArrive );
					} else if (!playSwordFxFlight( hero, w, dst, onArrive )) {
						onArrive.call();
					}
				} else {
					//没有可飞的目标：直接结算（内部还会再判一次存活）
					fireVolleySword( hero, w, target, mult );
				}
				timer = INTERVAL;
			}

			if (queue.isEmpty()) kill();
		}
	}
}
