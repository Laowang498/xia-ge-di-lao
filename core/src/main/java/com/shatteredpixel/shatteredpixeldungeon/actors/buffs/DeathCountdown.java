/*
 * 技能2「死亡将至」给玩家挂的「死亡倒计时」。
 * - 计数初始 20；每英雄回合 -1；英雄「跳过回合（等待）」则 +3（上限 20）。
 * - 计数归零后：每回合对英雄施放 2 次 999 点魔法伤害。
 * - 不可被任何效果免除（覆写 detach 拦截）；仅在离开本层时自动消散。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class DeathCountdown extends Buff {

	public static final int MAX_TURNS = 40;
	private static final int DELAY_ON_WAIT = 3;
	private static final int DAMAGE_PER_HIT = 999;

	private int turns = MAX_TURNS;
	private int attachDepth = -1;
	private boolean active = false;      // 倒计时归零后开始结算
	private boolean allowDetach = false; // 仅内部调用可移除

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	/**
	 * 由时间领主「死亡将至」/克苏鲁「死亡标记」调用（每场战斗仅一次）。
	 * 保护判定与克苏鲁 tryDeathMark 同口径：魔法屏障 / 净化屏障在身时本次无效。
	 * @return 是否真正挂上（被保护或其它免疫拦下时为 false，调用方不应提示"死亡将至"）。
	 */
	public static boolean applyTo( Char ch ) {
		if (ch == null) return false;
		if (ch.buff( ArmorShieldBuff.class ) != null
				|| com.shatteredpixel.shatteredpixeldungeon.actors.legend.PurifyBarrierBuff.active( ch )) {
			return false;
		}
		DeathCountdown d = Buff.affect( ch, DeathCountdown.class );
		d.turns = MAX_TURNS;
		d.active = false;
		d.attachDepth = Dungeon.depth;
		//其它免疫（词条/骑士天赋等）可能让 attachTo 失败，只认真正进列表的实例
		return ch.buff( DeathCountdown.class ) != null;
	}

	/** 英雄「跳过回合」时调用：倒计时 +3（不超过 20）。 */
	public static void onHeroWait( Char ch ) {
		if (ch == null) return;
		DeathCountdown d = ch.buff( DeathCountdown.class );
		if (d != null && !d.active) {
			d.turns = Math.min( MAX_TURNS, d.turns + DELAY_ON_WAIT );
		}
	}

	@Override
	public boolean act() {
		if (target == null || !target.isAlive()) {
			forceDetach();
			return true;
		}
		// 离开本层自动消散
		if (Dungeon.depth != attachDepth) {
			forceDetach();
			return true;
		}

		if (active) {
			for (int i = 0; i < 2; i++) {
				// 以法杖实例作为伤害来源 → 走本模组「魔法伤害」口径（受英雄魔抗影响，仍足以致死）
				target.damage( DAMAGE_PER_HIT,
						new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile() );
			}
		} else {
			turns--;
			if (turns <= 0) {
				//恰好 20 回合后触发（20→0 共 20 个英雄回合）
				active = true;
				turns = 0;
				target.sprite.showStatus( com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.NEGATIVE,
						Messages.get( this, "triggered" ) );
			}
		}

		spend( TICK );
		return true;
	}

	@Override
	public void detach() {
		if (allowDetach) {
			super.detach();
		}
	}

	public void forceDetach() {
		allowDetach = true;
		detach();
	}

	/**
	 * 强制清除（静态便捷入口）：无视"不可被任何效果免除"的拦截。
	 * 供时间领主二阶段回溯（{@code TimeLord.triggerRevive}）等路径显式调用，确保死亡倒计时必定消失、
	 * 不会在回溯之后继续结算（玩家口径 2026-10-19）。
	 */
	public static void forceClear( Char ch ) {
		if (ch == null) return;
		DeathCountdown d = ch.buff( DeathCountdown.class );
		if (d != null) d.forceDetach();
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
		return active ? "--" : Integer.toString( Math.max(0, turns) );
	}

	@Override
	public String name() {
		return Messages.get( this, "name" );
	}

	@Override
	public String desc() {
		return active ? Messages.get( this, "desc_active" ) : Messages.format( Messages.get( this, "desc" ), turns );
	}

	/** 魔法伤害来源见 act()：直接用 WandOfMagicMissile 实例，无需额外类。 */

	private static final String TURNS = "turns";
	private static final String DEPTH = "depth";
	private static final String ACTIVE = "active";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( TURNS, turns );
		bundle.put( DEPTH, attachDepth );
		bundle.put( ACTIVE, active );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		turns = bundle.getInt( TURNS );
		attachDepth = bundle.contains( DEPTH ) ? bundle.getInt( DEPTH ) : Dungeon.depth;
		active = bundle.contains( ACTIVE ) && bundle.getBoolean( ACTIVE );
		allowDetach = false;
	}
}