/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 亡灵法师的水晶球（亡灵术士专属神器，仅在金宝箱/水晶宝库中有概率出现）：
 * - 能量型神器：能量 0~100%，物品下方显示百分比
 * - 3 个动作：灌注（消费灵魂碎片 +25% 能量）/ 保护（消耗全部能量提供护盾）/ 诅咒（消耗 25% 能量施加诅咒）
 * - 技能升级：每成功使用 3/5/7/9… 次（保护或诅咒）提升 1 级，护盾与诅咒数值随之增强
 */

package com.shatteredpixel.shatteredpixeldungeon.items.artifacts;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Curse;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CrystalShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SoulShard;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class NecromancerCrystalBall extends Artifact {

	{
		image = ItemSpriteSheet.ARTIFACT_CRYSTAL_BALL;

		//能量：0~100%，物品下方显示百分比
		charge = 0;
		chargeCap = 100;

		levelCap = 10;

		unique = true;
		bones = false;
	}

	public static final String AC_INFUSE = "INFUSE";
	public static final String AC_PROTECT = "PROTECT";
	public static final String AC_CURSE = "CURSE";

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );

		//灌注：拥有灵魂碎片时显示（背包或装备中均可使用）
		if (hero.belongings.getItem(SoulShard.class) != null) {
			actions.add( AC_INFUSE );
		}

		//保护/诅咒：需装备且未受魔法免疫
		if (isEquipped( hero ) && !cursed && hero.buff(MagicImmune.class) == null) {
			if (charge > 0)            actions.add( AC_PROTECT );
			if (charge >= 25)          actions.add( AC_CURSE );
		}

		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {

		super.execute(hero, action);

		//变怪物挑战·寄居蟹·缩壳：无法使用神器主动效果（装备/丢弃/投掷等基础动作不拦）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.blocksArtifactAction( hero, action )){
			com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w( "缩壳状态：无法使用神器主动效果" );
			return;
		}
		if (action.equals( AC_INFUSE )) {

			SoulShard shard = hero.belongings.getItem(SoulShard.class);
			if (shard == null) {
				GLog.w( Messages.get(this, "no_shard") );
				return;
			}
			shard.detach( hero.belongings.backpack );
			charge = Math.min( 100, charge + 25 );
			Sample.INSTANCE.play( Assets.Sounds.CHARGEUP );
			GLog.p( Messages.get(this, "infuse_ok", charge) );
			updateQuickslot();

		} else if (action.equals( AC_PROTECT )) {

			if (!isEquipped( hero )) {
				GLog.i( Messages.get(Artifact.class, "need_to_equip") );
				return;
			}
			if (hero.buff(MagicImmune.class) != null) return;
			if (charge <= 0) {
				GLog.w( Messages.get(this, "no_energy_protect") );
				return;
			}
			GameScene.selectCell( protectTargeter );

		} else if (action.equals( AC_CURSE )) {

			if (!isEquipped( hero )) {
				GLog.i( Messages.get(Artifact.class, "need_to_equip") );
				return;
			}
			if (hero.buff(MagicImmune.class) != null) return;
			if (charge < 25) {
				GLog.w( Messages.get(this, "no_energy_curse") );
				return;
			}
			GameScene.selectCell( curseTargeter );
		}
	}

	/** 保护结算：消耗全部能量，护盾 = (10 + 等级×2.5) × (1 + 能量%)，向下取整；前 4 回合不衰减。 */
	private void useProtect( Char ch ) {
		Hero hero = Dungeon.hero;

		int consumed = charge;
		charge = 0;
		int base = (int) Math.floor( 10 + level() * 2.5f );
		int shield = (int) Math.floor( base * (1 + consumed / 100f) );

		CrystalShield buff = Buff.affect( ch, CrystalShield.class );
		buff.setShield( shield );
		buff.delay( 4f );

		Invisibility.dispel( hero );
		Sample.INSTANCE.play( Assets.Sounds.EVOKE );
		CellEmitter.center( ch.pos ).burst( Speck.factory(Speck.HEALING), 8 );

		hero.busy();
		hero.spend( 1f );
		hero.sprite.operate( hero.pos );

		GLog.p( Messages.get(this, "protect_ok", ch.name(), shield, consumed) );
		exp++;
		tryLevelUp();
		updateQuickslot();
	}

	/** 诅咒结算：消耗 25% 能量，施加 (2 + 等级×2) 层诅咒，持续 10 回合。 */
	private void useCurse( Char ch ) {
		Hero hero = Dungeon.hero;

		charge -= 25;
		int layers = 2 + level() * 2;
		Buff.affect( ch, Curse.class ).curse( layers, 10f );

		Invisibility.dispel( hero );
		Sample.INSTANCE.play( Assets.Sounds.DEBUFF );
		CellEmitter.center( ch.pos ).burst( Speck.factory(Speck.CONFUSION), 6 );

		hero.busy();
		hero.spend( 1f );
		hero.sprite.operate( hero.pos );

		GLog.p( Messages.get(this, "curse_ok", ch.name(), layers) );
		exp++;
		tryLevelUp();
		updateQuickslot();
	}

	/** 技能升级：当前等级升下一级所需次数 = 3 + 等级×2（即 3、5、7、9…）。 */
	private void tryLevelUp() {
		if (level() >= levelCap) return;
		int need = 3 + 2 * level();
		if (exp >= need) {
			exp -= need;
			upgrade();
			GLog.p( Messages.get(this, "levelup", level()) );
			updateQuickslot();
		}
	}

	/** 目标是否合法：6 格范围内、视野可见的单位。 */
	private boolean validTarget( Char ch, int cell ) {
		return ch != null
				&& Dungeon.level.distance( Dungeon.hero.pos, cell ) <= 6
				&& Dungeon.level.heroFOV[cell];
	}

	private final CellSelector.Listener protectTargeter = new CellSelector.Listener() {
		@Override
		public void onSelect( Integer cell ) {
			if (cell == null) return;
			Char ch = Actor.findChar( cell );
			if (!validTarget( ch, cell )) {
				GLog.w( Messages.get(NecromancerCrystalBall.this, "bad_target") );
				return;
			}
			useProtect( ch );
		}

		@Override
		public String prompt() {
			return Messages.get( NecromancerCrystalBall.this, "protect_prompt" );
		}
	};

	private final CellSelector.Listener curseTargeter = new CellSelector.Listener() {
		@Override
		public void onSelect( Integer cell ) {
			if (cell == null) return;
			Char ch = Actor.findChar( cell );
			if (!validTarget( ch, cell )) {
				GLog.w( Messages.get(NecromancerCrystalBall.this, "bad_target") );
				return;
			}
			useCurse( ch );
		}

		@Override
		public String prompt() {
			return Messages.get( NecromancerCrystalBall.this, "curse_prompt" );
		}
	};

	@Override
	public String info() {
		//物品信息窗口：仅一句话描述（技能说明只显示在图鉴中）
		String info = Messages.get( this, "desc" );
		//词条挑战：鉴定后追加词条行（与武器/护甲/其它神器口径一致）
		String affixLines = affixInfo();
		if (!affixLines.equals("")) info += "\n\n" + affixLines;
		return info;
	}

	/** 图鉴完整说明：一句话描述 + 3 技能说明 + 来源（仅在物品图鉴中显示）。 */
	public String codexInfo() {
		return info() + "\n\n" + Messages.get( this, "codex_desc" );
	}

	/** 水晶球生成判定：仅亡灵术士职业 10% 概率（金宝箱 / 水晶宝库共用）。 */
	public static boolean shouldRollForHero() {
		return Dungeon.hero != null
				&& Dungeon.hero.heroClass == HeroClass.NECROMANCER
				&& Random.Float() < 0.1f;
	}

	/**
	 * 穿上就崩溃的修复（2026-10-06）。
	 * <p>
	 * 崩溃根因：本类原本没有覆写 passiveBuff()，而基类 Artifact.passiveBuff() 返回 null，
	 * 但 Artifact.activate() 是无条件执行下面两句的（Artifact.java L96-97）：
	 * <pre>
	 *     passiveBuff = passiveBuff();
	 *     passiveBuff.attachTo(ch);   ← passiveBuff 为 null → NullPointerException
	 * </pre>
	 * 会走到 activate() 的入口有三处，所以不覆写 = 必崩：
	 * <ul>
	 *   <li>装备：EquipableItem.execute(AC_EQUIP) → KindofMisc.doEquip() L156 activate(hero)</li>
	 *   <li>读档：Belongings.restoreFromBundle() → artifact().activate(owner)</li>
	 *   <li>复活：Hero.resurrect() → 循环 activate()</li>
	 * </ul>
	 * 需求里的"无被动 buff"指的是**不加任何被动效果**，而不是"不要 buff 对象"——
	 * SPD 里所有神器都是挂一个 ArtifactBuff 当作已装备的标记，本类也必须照做。
	 * <p>
	 * 这个空转 buff 没有副作用，且是必需的挂钩：
	 * <ul>
	 *   <li>不显示图标：Buff.icon() 默认返回 BuffIndicator.NONE，BuffIndicator 会跳过它；</li>
	 *   <li>不参与回合结算：不覆写 act() 即走 Buff.act() 默认实现（diactivate() 把自己
	 *       挂到 Actor 队列末尾 + return true），只空转一次；</li>
	 *   <li>"神器充能"靠它生效：ArtifactRecharge 遍历英雄身上的 ArtifactBuff 逐一调
	 *       charge()，没有这个 buff 水晶球就永远吃不到充能加成。</li>
	 * </ul>
	 */
	@Override
	protected ArtifactBuff passiveBuff() {
		return new CrystalBallPassive();
	}

	/** 水晶球的被动标记 buff：无被动效果，存在意义见 passiveBuff() 的注释。 */
	public class CrystalBallPassive extends ArtifactBuff {
		//故意什么都不写 —— 默认 type 为 NEUTRAL、默认 act() 即空转
	}
}