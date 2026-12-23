/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 元素之石（元素精灵初始神器）：五色石之一的木石结晶，可在木/金/火/水/土五种元素间切换。
 * - 3 个动作：释放法术（直接使用）/ 扔出（选格施法）/ 元素切换（按地块类型换元素）；
 * - 释放与扔出各消耗 1 充能；每累计释放 4 次升 1 级；
 * - 初始充能 0（需靠自然回充积攒）；充能上限初始 2，每 2 级 +1（至多 3）；
 * - 回充：固定每 80 回合充能 1 层，完全不受任何充能加速影响
 *   （能量戒指、神器充能BUFF、神秘能量卷轴等一律无效）；
 * - 描述栏只显示当前元素的具体数值（不显示成长公式）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.artifacts;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.ElfSuccubusFx;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;

import java.util.ArrayList;

public class ElementalStone extends Artifact {

	public enum Element {
		WOOD,   //木
		METAL,  //金
		FIRE,   //火
		WATER,  //水
		EARTH,  //土
		ELECTRIC, //电（「更多元素」+1 解锁：电场/电陷阱）
		DARK      //暗（「更多元素」+2 解锁：虚空/悬崖）
	}

	public static final String AC_RELEASE    = "RELEASE";
	public static final String AC_ELEM_THROW = "ELEM_THROW";
	public static final String AC_SWITCH     = "SWITCH";

	{
		image = ItemSpriteSheet.ELEMENTAL_STONE;
		levelCap = 8;

		//初始充能为 0（上限 chargeCap 不变：初始2、每2级+1至多3）
		charge = 0;

		unique = true;
		bones = false;

		//默认动作=扔出（选格施法）：使元素之石可放入快捷栏（QuickSlotButton 以 defaultAction()!=null 判定可放入），
		//点击快捷栏直接进入投掷选格；「释放」「切换」仍走背包动作按钮。
		defaultAction = AC_ELEM_THROW;
	}

	/** 当前元素：初始为木 */
	public Element element = Element.WOOD;

	/** 元素专精·元素增幅：切换元素后，首次「扔出」增幅是否待发 */
	public boolean ampReady = false;

	/** 自然回充：每 80 回合充能 1 层（固定值，不受任何加速影响）。 */
	private static final int RECHARGE_TURNS = 80;

	/** 元素等级对应的充能上限：初始2，每2级+1，至多3 */
	public int chargeCap() {
		return Math.min( 3, 2 + level() / 2 );
	}

	/** 刷新充能上限并夹取当前充能；元素等级变化后调用 */
	public void updateChargeCap() {
		chargeCap = chargeCap();
		charge = Math.min( charge, chargeCap );
	}

	@Override
	public void activate( Char ch ) {
		updateChargeCap();
		super.activate( ch );
		if (ch instanceof Hero) {
			ensureRechargeTicker( (Hero) ch );
		}
	}

	// ------------------------------------------------------------------
	// 动作
	// ------------------------------------------------------------------

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );

		if (usable( hero ) && !cursed && hero.buff( MagicImmune.class ) == null ) {
			if (charge > 0) {
				actions.add( AC_RELEASE );
				actions.add( AC_ELEM_THROW );
			}
			actions.add( AC_SWITCH );
		}

		return actions;
	}

	/** 可用条件：装备中；或（自适应魔法石）携带于背包。 */
	private boolean usable( Hero hero ) {
		if (hero == null) return false;
		if (isEquipped( hero )) return true;
		if (hero.belongings == null || !hero.belongings.contains( this )) return false;
		return ElfTalentFuncs.adaptiveStoneUnlocked( hero );
	}

	@Override
	public void execute( Hero hero, String action ) {

		super.execute( hero, action );

		//变怪物挑战·寄居蟹·缩壳：无法使用神器主动效果（装备/丢弃/投掷等基础动作不拦）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.blocksArtifactAction( hero, action )){
			com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w( "缩壳状态：无法使用神器主动效果" );
			return;
		}
		if (action.equals( AC_RELEASE )) {

			if (!usable( hero )) {
				GLog.i( Messages.get( Artifact.class, "need_to_equip" ) );
				return;
			}
			if (hero.buff( MagicImmune.class ) != null) return;
			if (charge <= 0) {
				GLog.w( Messages.get( this, "no_charge" ) );
				return;
			}
			useRelease( hero );

		} else if (action.equals( AC_ELEM_THROW )) {

			//usesTargeting 只在真正进入选格时置 true，失败分支必须复位：
			//快捷栏/背包等入口在 execute 返回后读取该标记决定是否进入自动瞄准态，
			//若“未开选格却为 true”，下一次点击快捷栏会被当作瞄准格子（可能导致英雄误移动）。
			if (!usable( hero )) {
				GLog.i( Messages.get( Artifact.class, "need_to_equip" ) );
				usesTargeting = false;
				return;
			}
			if (hero.buff( MagicImmune.class ) != null) {
				usesTargeting = false;
				return;
			}
			if (charge <= 0) {
				GLog.w( Messages.get( this, "no_charge" ) );
				usesTargeting = false;
				return;
			}
			usesTargeting = true;
			GameScene.selectCell( throwTargeter );

		} else if (action.equals( AC_SWITCH )) {

			if (!usable( hero )) {
				GLog.i( Messages.get( Artifact.class, "need_to_equip" ) );
				return;
			}
			GameScene.selectCell( switchTargeter );
		}
	}

	// ------------------------------------------------------------------
	// 释放法术（直接使用）
	// ------------------------------------------------------------------

	private void useRelease( Hero hero ) {
		//实际效果由 ElementalStoneFuncs 统一结算（与装甲主动技·混沌爆发共用）
		ElementalStoneFuncs.applyReleaseEffect( hero, this, element );
		ElfSuccubusFx.release(hero, element);
		afterRelease( hero );
	}

	// ------------------------------------------------------------------
	// 扔出（选格施法）
	// ------------------------------------------------------------------

	private final CellSelector.Listener throwTargeter = new CellSelector.Listener() {
		@Override
		public void onSelect( Integer cell ) {
			if (cell == null) return;

			Hero hero = Dungeon.hero;
			if (hero == null) return;
			if (!usable( hero )) {
				GLog.i( Messages.get( Artifact.class, "need_to_equip" ) );
				return;
			}
			if (hero.buff( MagicImmune.class ) != null) return;
			if (charge <= 0) {
				GLog.w( Messages.get( ElementalStone.this, "no_charge" ) );
				return;
			}
			if (cell == hero.pos || !Dungeon.level.heroFOV[cell]) {
				GLog.w( Messages.get( ElementalStone.this, "bad_cell" ) );
				return;
			}

			useThrow( hero, cell );
		}

		@Override
		public String prompt() {
			return Messages.get( ElementalStone.this, "throw_prompt" );
		}
	};

	private void useThrow( Hero hero, int cell ) {

		//自适应魔法石：本次消耗的是"最后一点充能"
		boolean lastCharge = charge == 1;

		charge--;
		updateQuickslot();
		gainReleaseExp();

		if (lastCharge) {
			ElfTalentFuncs.onStoneChargeDepleted( hero );
		}

		//扔出的是弹道复制体（元素之石本体留在身上作为容器），落地时结算
		Sample.INSTANCE.play( Assets.Sounds.ZAP );
		hero.sprite.zap( cell );
		hero.busy();

		MissileSprite stoneFlight = (MissileSprite) hero.sprite.parent.recycle( MissileSprite.class );
		stoneFlight.resetElementalStone(
				hero, cell, this, new Callback() {
					@Override
					public void call() {
						resolveThrow( hero, cell );

						Sample.INSTANCE.play( Assets.Sounds.EVOKE );
						hero.sprite.operate( hero.pos );
						hero.spendAndNext( Actor.TICK );
					}
				} );
		ElfSuccubusFx.flight(hero, element, cell, stoneFlight);
	}

	/** 弹道落地后按当前元素结算「扔出」效果（效果本体在 ElementalStoneFuncs，与混沌爆发共用）。 */
	private void resolveThrow( Hero hero, int cell ) {

		boolean amped = ElementalStoneFuncs.applyThrowEffect( hero, this, element, cell, ampReady );
		ElfSuccubusFx.impact(hero, element, cell);

		//元素增幅：本次扔出已消耗增幅待发
		if (amped) {
			ampReady = false;
			updateQuickslot();
		}
	}

	// ------------------------------------------------------------------
	// 元素切换（按地块类型）
	// ------------------------------------------------------------------

	private final CellSelector.Listener switchTargeter = new CellSelector.Listener() {
		@Override
		public void onSelect( Integer cell ) {
			if (cell == null) return;

			Hero hero = Dungeon.hero;
			if (hero == null) return;
			if (!usable( hero )) {
				GLog.i( Messages.get( Artifact.class, "need_to_equip" ) );
				return;
			}
			if (!Dungeon.level.visited[cell] && !Dungeon.level.heroFOV[cell]) {
				GLog.w( Messages.get( ElementalStone.this, "bad_cell" ) );
				return;
			}

			Element target = ElementalStoneFuncs.elementFromCell( cell );
			if (target == null) {
				GLog.w( Messages.get( ElementalStone.this, "bad_cell" ) );
				return;
			}

			element = target;
			ElfSuccubusFx.switched(hero, element, cell);
			ampReady = true; //元素增幅：切换后首次扔出增幅待发
			GLog.p( Messages.get( ElementalStone.this, "switched", elementName() ) );
			updateQuickslot();

			hero.sprite.operate( hero.pos );
			hero.spendAndNext( Actor.TICK );
		}

		@Override
		public String prompt() {
			return Messages.get( ElementalStone.this, "switch_prompt" );
		}
	};

	// ------------------------------------------------------------------
	// 结算与成长
	// ------------------------------------------------------------------

	private void afterRelease( Hero hero ) {
		//自适应魔法石：本次消耗的是"最后一点充能"
		boolean lastCharge = charge == 1;

		charge--;
		updateQuickslot();
		gainReleaseExp();

		if (lastCharge) {
			ElfTalentFuncs.onStoneChargeDepleted( hero );
		}

		Sample.INSTANCE.play( Assets.Sounds.EVOKE );
		hero.sprite.operate( hero.pos );
		hero.spendAndNext( Actor.TICK );
	}

	/** 每累计释放 4 次升 1 级（至 levelCap）。 */
	private void gainReleaseExp() {
		if (level() >= levelCap) return;

		exp++;
		if (exp >= 4) {
			exp -= 4;
			upgrade();
			updateChargeCap();
			updateQuickslot();
			GLog.p( Messages.get( this, "levelup", level() ) );
		}
	}

	// ------------------------------------------------------------------
	// 显示（当前元素 + 具体数值）
	// ------------------------------------------------------------------

	public String elementName() {
		return Messages.get( this, "element_" + element.name().toLowerCase() );
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n\n" + Messages.get( this, "current_element", elementName() );
		info += "\n\n" + elementSkillInfo();
		return info;
	}

	private String elementSkillInfo() {
		switch (element) {
			case WOOD:
				return Messages.get( this, "wood_release", woodArmor() )
						+ "\n\n" + Messages.get( this, "wood_throw", woodThrowArmor() );
			case METAL:
				return Messages.get( this, "metal_release", metalBonus() )
						+ "\n\n" + Messages.get( this, "metal_throw", metalGold() );
			case FIRE:
				return Messages.get( this, "fire_release", fireBurnTurns(), fireBonusMin(), fireBonusMax() )
						+ "\n\n" + Messages.get( this, "fire_throw", fireThrowMin(), fireThrowMax() );
			case WATER:
				return Messages.get( this, "water_passive", waterHeal() )
						+ "\n\n" + Messages.get( this, "water_release" )
						+ "\n\n" + Messages.get( this, "water_throw" );
			case EARTH:
				return Messages.get( this, "earth_release", earthBarkskinArmor() )
						+ "\n\n" + Messages.get( this, "earth_throw", EARTH_THROW_CHARGE_PENALTY );
			case ELECTRIC:
				return Messages.get( this, "electric_release" )
						+ "\n\n" + Messages.get( this, "electric_throw" );
			case DARK:
				return Messages.get( this, "dark_release" )
						+ "\n\n" + Messages.get( this, "dark_throw" );
		}
		return "";
	}

	private int heroLvl() {
		return Dungeon.hero != null ? Dungeon.hero.lvl : 0;
	}

	//数值成长（四舍五入到整数；只显示结果，不显示公式）

	public int woodArmor() {
		return Math.round( 2 + 0.3f * heroLvl() ) + level();
	}

	public int woodThrowArmor() {
		return 2 + level();
	}

	public int metalBonus() {
		return Math.round( 2 + 0.5f * heroLvl() ) + level();
	}

	public int metalGold() {
		return 20 + heroLvl() * 8 + level() * 10;
	}

	public int fireBonusMin() {
		return 1 + level();
	}

	public int fireBonusMax() {
		return 2 + 2 * level();
	}

	public int fireBurnTurns() {
		return 2 + level() / 2;
	}

	public int fireThrowMin() {
		return 4 + 2 * level();
	}

	public int fireThrowMax() {
		return 6 + 4 * level();
	}

	/** 水元素被动：每 7 回合回复 1 点生命（固定 1 点，不随等级提升）。 */
	public int waterHeal() {
		return 1;
	}

	public int earthShield() {
		int ht = Dungeon.hero != null ? Dungeon.hero.HT : 20;
		return Math.round( 5 + ht * 0.2f ) + 2 * level();
	}

	/**
	 * 土元素「地缚根」护甲等级（用户设定 2026-10-17）：**(楼层 + 5) / 2**，整数除法向下取整。
	 * 描述只显示该实际数值（不显示公式）；护甲随"移动即失效"，见 EarthBarkskinBuff。
	 */
	public int earthBarkskinArmor() {
		return (Dungeon.depth + 5) / 2;
	}

	/** 土元素「扔出」的代价：下次充能时间延长 50 回合（用户设定 2026-10-17）。 */
	public static final int EARTH_THROW_CHARGE_PENALTY = 50;

	/**
	 * 把「下次充能」延后 turns 回合：扣减等量的回充进度（按当前回充效率折算，
	 * 故"延后 50 回合"在装备/未装备两种效率下都恰好是 50 回合）。效率为 0 时不产生任何影响。
	 */
	public void delayNextCharge( Hero hero, int turns ) {
		float factor = rechargeFactor( hero );
		if (factor <= 0f) return;
		partialCharge -= turns * factor / RECHARGE_TURNS;
		updateQuickslot();
	}

	// ------------------------------------------------------------------
	// 回充（自适应魔法石：无需装备也可用/可充能，效率 -50%/40%/30%）
	// ------------------------------------------------------------------

	/** 回充效率：装备时 1；未装备且携带（需自适应魔法石）时 0.5/0.6/0.7；否则 0（不回充）。 */
	public float rechargeFactor( Hero hero ) {
		if (hero == null) return 0f;
		if (isEquipped( hero )) return 1f;
		if (hero.belongings == null || !hero.belongings.contains( this )) return 0f;
		int pts = hero.pointsInTalent( Talent.EF_ADAPTIVE_STONE );
		if (pts <= 0) return 0f;
		return pts >= 3 ? 0.7f : pts == 2 ? 0.6f : 0.5f;
	}

	/**
	 * 每回合自然回充：固定 80 回合充能 1 层。
	 * 完全不受任何充能加速影响：不乘能量戒指倍率、不随缺失充能加速、也不接受充能BUFF。
	 * 装备中效率 1；未装备且携带（自适应魔法石天赋）时按 0.5/0.6/0.7 折扣（80 回合的对应倍数）。
	 */
	public void naturalRecharge( Hero hero ) {
		float factor = rechargeFactor( hero );
		if (factor <= 0f || cursed) return;
		if (charge >= chargeCapWithAffix()) {
			partialCharge = 0;
			return;
		}
		if (!Regeneration.regenOn()) return;

		partialCharge += factor / RECHARGE_TURNS;

		boolean changed = false;
		while (partialCharge >= 1f && charge < chargeCapWithAffix()) {
			partialCharge--;
			charge++;
			changed = true;
		}
		if (charge >= chargeCapWithAffix()) partialCharge = 0;
		if (changed) updateQuickslot();
	}

	/**
	 * 不再接受任何外部充能（神器充能BUFF / 神秘能量卷轴 / 魔法皮塔 / 野性能量等均无效）：
	 * 元素之石的回充只有固定 80 回合/层一条途径。
	 */
	@Override
	public void charge( Hero target, float amount ) {
		//空实现：复用神器充能通道会绕过"固定80回合"的设计
	}

	/** 确保元素之石回充监控存在（装备时/点出天赋/打开物品栏时调用；兼容旧存档）。 */
	public static void ensureRechargeTicker( Hero hero ) {
		if (hero == null || hero.belongings == null) return;
		if (hero.belongings.getItem( ElementalStone.class ) == null) return;
		Buff.affect( hero, StoneRecharge.class );
	}

	/** 元素之石回充监控（隐藏；随存档保留；石头离身后自动移除）。 */
	public static class StoneRecharge extends Buff {

		{
			revivePersists = true;
		}

		@Override
		public int icon(){ return BuffIndicator.NONE; }

		@Override
		public boolean act() {
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null) {
				detach();
				return true;
			}

			ElementalStone stone = hero.belongings != null
					? hero.belongings.getItem( ElementalStone.class ) : null;
			if (stone == null) {
				detach();
				return true;
			}

			stone.naturalRecharge( hero );

			spend( TICK );
			return true;
		}
	}

	// ------------------------------------------------------------------
	// 被动：水元素时在水中每7回合回复1点生命
	// ------------------------------------------------------------------

	@Override
	protected ArtifactBuff passiveBuff() {
		return new StonePassive();
	}

	public class StonePassive extends ArtifactBuff {

		private int turnCounter = 0;

		/**
		 * 水元素被动是否允许回血（2026-11-03 用户口径）：处于**饥饿状态**（饥饿/极度饥饿，
		 * Hunger.isHungry()，即饥饿度达到 HUNGRY 阈值）时**无法触发**：进度暂停、不回复生命；
		 * 只有饱食（未达 HUNGRY 阈值）才回血。无饥饿系统时（Hunger buff 为空）视为饱食。
		 * （覆盖 2026-10-24 的"饥饿值 != 0"口径——该判定对饥饿态恒为真，实际拦不住，等于失效）
		 */
		private boolean canHeal( Hero hero ){
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger h =
					hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger.class );
			return h == null || !h.isHungry();
		}

		@Override
		public boolean act() {
			//确保回充监控常驻（装备中即挂载，兼容旧存档）
			if (target instanceof Hero) {
				ensureRechargeTicker( (Hero) target );
			}

			if (target instanceof Hero && isEquipped( (Hero) target )
					&& element == Element.WATER
					&& Dungeon.level != null && Dungeon.level.water[target.pos]
					&& canHeal( (Hero) target )) {
				//2026-11-03 用户口径：处于饥饿状态（Hunger.isHungry()，含极度饥饿）时不计进度、不回血

				turnCounter++;
				if (turnCounter >= 7) {
					turnCounter = 0;
					int heal = waterHeal();
					target.HP = Math.min( target.HT, target.HP + heal );
					if (target.sprite != null) {
						target.sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( heal ), FloatingText.HEALING );
					}
				}
			} else {
				turnCounter = 0;
			}

			spend( TICK );
			return true;
		}

		private static final String TURN_COUNTER = "turn_counter";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( TURN_COUNTER, turnCounter );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			turnCounter = bundle.getInt( TURN_COUNTER );
		}
	}

	// ------------------------------------------------------------------
	// 存档
	// ------------------------------------------------------------------

	private static final String ELEMENT = "element";
	private static final String AMP_READY = "amp_ready";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( ELEMENT, element );
		bundle.put( AMP_READY, ampReady );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		element = bundle.getEnum( ELEMENT, Element.class );
		ampReady = bundle.getBoolean( AMP_READY );
		updateChargeCap();
	}
}