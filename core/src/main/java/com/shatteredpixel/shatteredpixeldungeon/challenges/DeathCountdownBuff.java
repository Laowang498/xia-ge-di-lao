package com.shatteredpixel.shatteredpixeldungeon.challenges;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

/**
 * 死亡倒计时挑战·每层倒计时（玩家口径 2026-11-03 规则改版）：
 * **每层倒计时独立**（状态存 Level.deathCountdownTurns/Active/Cleared，随层存档）：上下楼各自恢复；
 * 每层开始（含 BOSS 层）施加基础倒计时：1 层 300 回合，随层数线性递减至 20 层 150 回合，广袤层额外 +100；
 * 击杀「初始怪物」每只延长 15 回合，随层数线性提升至 20 层 25 回合（召唤物/后刷单位不计，结算期不延长）；
 * 原地跳过回合：仅 BOSS 层 +3 回合（普通层等待不再延长）；
 * 归 0 后每回合受到 2 次致命魔法伤害
 * （与时间领主「死亡倒计时」同口径：魔法免疫可暂时抵消伤害，免疫结束继续结算）；
 * 倒计时内击杀楼层所有初始怪物 → 解除倒计时并在玩家附近生成黑暗宝箱（见 DeathCountdownHooks）。
 *
 * 与时间领主技能的 buffs.DeathCountdown 为不同机制（同名不同义），本类仅服务本挑战。
 * 图标复用现成 BuffIndicator.PREPARATION（不新增美术资源），图标上叠加剩余回合数。
 *
 * 2026-11-29 玩家口径：
 * · 本 Buff **不可被任何净化手段免除**（净化屏障/净化合剂/洁净等一律无效），
 *   只能被魔法屏障与魔法免疫抵挡其结算伤害（伤害走 WandOfMagicMissile 魔法伤害口径，原有行为不变）；
 *   覆写 detach() 拦截外部移除，仅 dispel()/syncOnEnter()/act() 等内部路径经 forceDetach() 可移除；
 * · 倒计时结算致死玩家时，本层倒计时恢复至初始值（复活后重新计时，见 act()）。
 */
public class DeathCountdownBuff extends Buff {

	/** 1 层基础倒计时 300 回合（2026-11-03 玩家口径：400 → 300）。 */
	public static final int FLOOR_TURNS = 300;
	/** 20 层起基础倒计时下限 150 回合（楼层越高基础回合越少）。 */
	public static final int FLOOR_TURNS_MIN = 150;
	/** 广袤层在当层基础值上额外 +100 回合（含破败城市/试炼等按广袤规格生成的层，口径同 DarknessMode）。 */
	public static final int LARGE_FLOOR_BONUS = 100;
	/** 1 层击杀初始怪物延长的回合数；随层数递增，20 层起达到 KILL_EXTEND_MAX。 */
	public static final int EXTEND_ON_KILL = 15;
	/** 20 层起击杀初始怪物延长的回合数上限。 */
	public static final int KILL_EXTEND_MAX = 25;
	/** 楼层尺度上限：20 层。 */
	private static final int DEPTH_MAX = 20;
	/** BOSS 层原地跳过回合延长的回合数（普通层等待不再延长）。 */
	private static final int DELAY_ON_WAIT = 3;
	private static final int DAMAGE_PER_HIT = 999;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	private int turns = FLOOR_TURNS;
	private boolean active = false; // 倒计时归零后开始结算伤害
	/** 仅内部路径（dispel/syncOnEnter/act）可移除；外部净化/清除一律拦截（2026-11-29 玩家口径）。 */
	private boolean allowDetach = false;

	/** 楼层进度 0（1 层）~1（20 层及以上）。 */
	private static float depthProgress(){
		int d = Math.max( 1, Math.min( DEPTH_MAX, Dungeon.depth ) );
		return (d - 1) / (float)(DEPTH_MAX - 1);
	}

	/** 本层基础倒计时：1 层 300 线性降到 20 层 150；广袤层再 +100（楼层生成期 Dungeon.level 未赋值，必须用传入的 level）。 */
	public static int baseTurnsForFloor( Level level ){
		float t = depthProgress();
		int turns = Math.round( FLOOR_TURNS + (FLOOR_TURNS_MIN - FLOOR_TURNS) * t );
		if (level instanceof RegularLevel && ((RegularLevel) level).isLargeLevel()){
			turns += LARGE_FLOOR_BONUS;
		}
		return turns;
	}

	/** 当层击杀初始怪物延长的回合数：1 层 15 线性升到 20 层 25。 */
	public static int killExtendTurns(){
		float t = depthProgress();
		return Math.round( EXTEND_ON_KILL + (KILL_EXTEND_MAX - EXTEND_ON_KILL) * t );
	}

	/**
	 * 进入楼层（新建 / 上下楼返回 / 读档）统一入口：按**该层自己的状态**恢复倒计时
	 * （2026-11-03 玩家口径：每个楼层的倒计时独立）。
	 *
	 * 修复的刷奖励手法：下到下一楼（原来会在新层重置计时）→ 回上一层清怪领黑暗宝箱 →
	 * 再下楼，此时该层已生成过、不再施加倒计时（无倒计时直接下楼）。
	 * 现在计时状态随层存档（Level.deathCountdownTurns/Active/Cleared）：
	 * · 首次进入某层：按层数初始化基础回合；
	 * · 返回已来过的层：恢复该层剩余回合 / 结算期 / 已解除状态；
	 * · 已解除的层：不再重新计时，也不会重复发奖励。
	 */
	public static void syncOnEnter( Level level ){
		Hero hero = Dungeon.hero;
		if (hero == null || level == null) return;

		//2026-11-08 玩家口径：繁花地带第 16 层是和平层（生成期清空全部非友好单位、不注册刷怪器），
		//没有可杀的怪，倒计时挂上就永远解不掉 → 这层直接不触发（记成已解除，重进也不会再挂）。
		if (level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.FlowerWorldLevel
				&& Dungeon.depth == 16){
			level.deathCountdownTurns = 0;
			level.deathCountdownActive = false;
			level.deathCountdownCleared = true;
			DeathCountdownBuff b = hero.buff( DeathCountdownBuff.class );
			if (b != null) b.forceDetach();
			return;
		}

		if (level.deathCountdownTurns < 0){
			level.deathCountdownTurns = baseTurnsForFloor( level );
			level.deathCountdownActive = false;
			level.deathCountdownCleared = false;
		}

		DeathCountdownBuff b = hero.buff( DeathCountdownBuff.class );
		if (level.deathCountdownCleared){
			if (b != null) b.forceDetach();
			return;
		}
		if (b == null) b = Buff.affect( hero, DeathCountdownBuff.class );
		b.turns = level.deathCountdownTurns;
		b.active = level.deathCountdownActive;
	}

	/** 清怪奖励：解除倒计时（同时记入本层状态，返回本层不再计时/不再发奖励）。 */
	public static void dispel(){
		Level l = Dungeon.level;
		if (l != null){
			l.deathCountdownCleared = true;
			l.deathCountdownTurns = 0;
			l.deathCountdownActive = false;
		}
		Hero hero = Dungeon.hero;
		if (hero == null) return;
		DeathCountdownBuff b = hero.buff( DeathCountdownBuff.class );
		if (b != null) b.forceDetach();
	}

	/** 从英雄身上传送/隔离移除倒计时 Buff，但不把当前所在主线层的 deathCountdownCleared 写死。 */
	public static void detachFromHero(){
		Hero hero = Dungeon.hero;
		if (hero == null) return;
		DeathCountdownBuff b = hero.buff( DeathCountdownBuff.class );
		if (b != null) b.forceDetach();
	}

	/** 倒计时状态回写本层（每回合 / 延长时调用，保证层存档里始终是最新值）。 */
	private void syncToLevel(){
		Level l = Dungeon.level;
		if (l == null || l.deathCountdownCleared) return;
		l.deathCountdownTurns = Math.max( 0, turns );
		l.deathCountdownActive = active;
	}

	/**
	 * 击杀初始怪物延长倒计时（2026-11-03 玩家口径：15~25 回合随层数提升，无上限）。
	 * 倒计时已归零进入结算期后不再延长；无 Buff 时静默。
	 * @return 实际延长后的剩余回合数（无 Buff / 结算期返回 -1，调用方据此决定是否播报）
	 */
	public static int extendOnKill(){
		Hero hero = Dungeon.hero;
		if (hero == null) return -1;
		DeathCountdownBuff b = hero.buff( DeathCountdownBuff.class );
		if (b == null || b.active) return -1;
		b.turns += killExtendTurns();
		b.syncToLevel();
		return b.turns;
	}

	/** 英雄「原地跳过回合」时调用：仅 BOSS 层 +3（普通层等待不再延长，2026-11-03 玩家口径）。 */
	public static void onHeroWait( Char ch ){
		if (ch == null) return;
		if (!Dungeon.bossLevel()) return;
		DeathCountdownBuff b = ch.buff( DeathCountdownBuff.class );
		if (b != null && !b.active){
			b.turns += DELAY_ON_WAIT;
			b.syncToLevel();
		}
	}

	@Override
	public boolean act() {
		if (target == null || !target.isAlive()){
			forceDetach();
			return true;
		}
		if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isolatesExternalChallenges()){
			forceDetach();
			return true;
		}
		if (active){
			//与时间领主「死亡倒计时」同口径：魔法伤害源 → 魔法免疫（isImmune）期间伤害为 0
			for (int i = 0; i < 2; i++){
				target.damage( DAMAGE_PER_HIT,
						new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile() );
			}
			//2026-11-29 玩家口径：倒计时结算致死玩家时，本层倒计时恢复至该层初始值
			//（用安卡/十字架等复活后 syncOnEnter 按恢复后的层状态重新计时，不再卡在 0 回合继续结算）
			if (!target.isAlive()){
				Level l = Dungeon.level;
				if (l != null && !l.deathCountdownCleared){
					l.deathCountdownTurns = baseTurnsForFloor( l );
					l.deathCountdownActive = false;
				}
			}
		} else {
			turns--;
			if (turns <= 0){
				turns = 0;
				active = true;
				GLog.n( Messages.get( DeathCountdownHooks.class, "expired" ) );
			}
			syncToLevel();
		}
		spend( TICK );
		return true;
	}

	/** 外部净化/清除一律拦截（2026-11-29 玩家口径）：倒计时不可被免除，仅内部路径可移除。 */
	@Override
	public void detach() {
		if (allowDetach) super.detach();
	}

	/** 内部路径专用移除：dispel()/syncOnEnter()/act() 等受控解除。 */
	public void forceDetach() {
		allowDetach = true;
		detach();
	}

	@Override
	public int icon() {
		return BuffIndicator.PREPARATION;
	}

	/** 剩余回合数（触发后恒为 0；头顶时钟特效层读取用，见 sprites.DeathClockLayer）。 */
	public int turnsLeft() {
		return Math.max( 0, turns );
	}

	/** 倒计时是否已归零进入结算阶段（ true 时时钟停针在 12 点整）。 */
	public boolean triggered() {
		return active;
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( Math.max( 0, turns ) );
	}

	@Override
	public String name() {
		return Messages.get( this, "name" );
	}

	@Override
	public String desc() {
		return Messages.format( Messages.get( this, "desc" ), Math.max( 0, turns ) );
	}

	private static final String TURNS = "turns";
	private static final String ACTIVE = "active";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( TURNS, turns );
		bundle.put( ACTIVE, active );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		turns = bundle.contains( TURNS ) ? bundle.getInt( TURNS ) : FLOOR_TURNS;
		active = bundle.contains( ACTIVE ) && bundle.getBoolean( ACTIVE );
		allowDetach = false;
	}
}
