/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 沉默（Silence）：通用负面 Buff（本任务随「完美机甲」BOSS 新增，首次实现玩家与怪物双侧限制）。
 *
 * 玩家侧（CONSENSUS §5.9，范围 AI 设计、审批确认）：
 *  - 禁用「天赋主动技」按钮与「装备主动技」按钮（护甲职业能力 / 神器·饰品主动 / 武器主动技等
 *    「装备主动释放技能」入口），点击提示「你被沉默了」；
 *  - 不禁：普攻、移动、投掷物、药水/卷轴/食物等常规使用。
 * 怪物侧（用户口径 2026-11-27 / 2026-12-01）：
 *  - 只禁「主动技能」：施法分支跳过、蓄力/预警中的技能立即作废（冷却不返还）；
 *  - 不禁：移动、近战普攻、普通弓箭/飞矛等基础远程射击；
 *  - 以施法作为常规远攻的怪物（萨满/术士/DM-100 等）被沉默后退化为近战或移动；
 *  - 技能冷却暂停：回合推进时冷却不递减（各怪物在自己的 act() 里检查 isSilenced）。
 *
 * 「蓄力」定义（2026-12-01 明确）：
 *  已经锁定目标/落点、进入多回合准备状态，但伤害、状态、召唤或爆炸尚未结算的主动技能阶段
 *  （典型：预警圈、充能光束、标记待引爆、待释放队列、读条施法）。沉默挂载瞬间必须清掉这些
 *  待释放状态与对应预警表现；已经发射/生成的弹体、召唤物、持续场地与阶段转换**不算**蓄力，
 *  按自身生命周期继续推进。冷却值保留在原处停表，不因打断而返还或重置。
 *
 * 文案键：actors.buffs.silence.*（zh 先行）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

public class Silence extends FlavourBuff {

	{
		type = buffType.NEGATIVE;
	}

	/** 统一入口：目标当前是否被沉默。 */
	public static boolean isSilenced( Char ch ){
		return ch != null && (ch.buff( Silence.class ) != null
				|| (ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob
				&& ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) ch).chessSkillsSealed()));
	}

	/** 主动技能是否被封锁：沉默只禁主动技能，不禁移动/普攻/基础远程射击。 */
	public static boolean blocksActiveSkill( Char ch ){
		return isSilenced( ch );
	}

	/** 蓄力/预警打断钩子：怪物实现本接口后，沉默挂载瞬间会收到一次打断通知。
	 *  实现方需清掉「已锁定但尚未结算」的待释放状态与预警表现，冷却值保持原样（不返还）。 */
	public interface SkillCaster {
		void interruptChargingSkill();
	}

	@Override
	public boolean attachTo( Char target ) {
		//BOSS 豁免（玩家口径 2026-12-01）：BOSS / 次级BOSS 不受沉默影响，直接拒绝挂载
		if (target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) {
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob mob =
					(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob) target;
			boolean chessCombatant = mob.chessUnit != null && mob.dueling && !mob.chessShopDisplay
					&& com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.standalone();
			if (!chessCombatant && (mob.isBossMob()
					|| com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar.isBoss(mob))) {
				return false;
			}
		}
		boolean attached = super.attachTo( target );
		//施加瞬间：打断已经进入蓄力/预警、尚未释放的主动技能（已发射弹体/召唤物不动）
		if ( attached && target instanceof SkillCaster ){
			try {
				((SkillCaster) target).interruptChargingSkill();
			} catch ( Throwable ignored ){
				//打断失败不能影响沉默本身挂载
			}
		}
		return attached;
	}

	@Override
	public int icon() {
		//复用致盲图标（沉默语义接近：无法发声施法）；紫色调区分
		return BuffIndicator.BLINDNESS;
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight( 0.6f, 0.4f, 0.9f );
	}

	@Override
	public float iconFadePercent() {
		return Math.max( 0, visualcooldown() / 20f );
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( Math.max( 0, (int) visualcooldown() ) );
	}

	@Override
	public String toString() {
		return Messages.get( this, "name" );
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", (int) Math.ceil( visualcooldown() ) );
	}
}
