/*
 * 亡灵灯笼（UndeadLantern）：从亡灵女王手中掠夺的暗魂灯笼（法杖形态）。
 * - 仅由亡灵女王掉落（不进任何随机池；不可被升级卷轴升级）。
 * - 充能：0~100% 进度条（物品格显示 "N%"）。3 格内敌人死亡时灵魂飞向持有者：
 *   普通 +5% 充能 +1 层灵魂；精英（图鉴稀有单位）+10% 充能 +1 层灵魂。
 *   充能满 100% 才可释放法术；释放后清空充能条。
 * - 灵魂：永久累积（描述显示"当前灵魂：N"），每吸收 20 灵魂提升 1 级；
 *   等级增幅法术基础伤害（每级 +1 亡爆光明/吸取）。
 * - 三个法术（快捷栏双击切换，也可用物品动作切换），强化档位按灵魂层数解锁：
 *   ① 亡灵召唤：1 格内空格召唤 1 个僵尸，持续 20 回合（不跟随换层）；
 *      20/40/60/90 层灵魂替换为 僵尸狗/BOOM僵尸/装甲僵尸/巨人。
 *   ② 亡爆光明：视野内所有"索敌持有者"的敌人获得 5 回合虚弱+失明，
 *      并造成 5+灵魂×0.5+等级 点魔法伤害；20/40/60 层回合数 +2/+4/+6；90 层额外造成 5% 已损生命伤害。
 *   ③ 吸取：选择 2 格内 1 个敌对单位，造成 10+灵魂+等级 点魔法伤害，
 *      并使其在 2 回合内造成的攻击伤害为 0；20/40/60/90 层回复 10%/20%/30%/40% 实际伤害生命。
 * - 重复击杀亡灵女王：已持有灯笼时不再掉落，改为第一把灯笼吞噬残余灵魂 +20 层。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.wands;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LanternSummon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.CurseSoulParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;

public class UndeadLantern extends Wand {

	//充能上限（百分比）
	public static final int MAX_CHARGE = 100;

	//法术
	public static final int MODE_SUMMON = 0; //亡灵召唤
	public static final int MODE_BURST  = 1; //亡爆光明
	public static final int MODE_DRAIN  = 2; //吸取

	public static final String AC_SWITCH = "SWITCH";

	{
		image = ItemSpriteSheet.WAND_UNDEAD_LANTERN;
		defaultAction = AC_ZAP;
		usesTargeting = true;
		bones = false;
		stackable = false;

		//弹道必须在目标格停止：父类默认的 MAGIC_BOLT 不含 STOP_TARGET，
		//瞄准空地时弹道会穿过目标格一直延伸到地图边缘，校验拿到的"碰撞格"
		//会远离目标（召唤必然误报"只能指定自身 1 格内的空地"）。
		collisionProperties = Ballistica.PROJECTILE;

		//亡灵灯笼为专属掉落，直接以已鉴定状态呈现
		levelKnown = true;
		curChargeKnown = true;
		cursedKnown = true;
		cursed = false;
	}

	//充能进度（0~100%）：吸收灵魂增长，释放法术清空
	public int soulCharge = 0;
	//灵魂层数（永久累积）：每 10 层提升 1 级
	public int soulStacks = 0;
	//当前释放的法术
	private int mode = MODE_SUMMON;

	//=========== 基础覆写 ============

	//不自动充能（充能仅来自吸收灵魂）
	@Override
	public void charge( Char owner ) {
		//亡灵灯笼不挂自动充能计时器
	}

	//带系数的重载必须一并空实现：父类实现会访问 charger（本类下恒为 null），
	//法杖包(MagicalHolster)/黑暗权杖/法师法杖等入口都会走这个重载，不覆写会直接空指针崩溃
	@Override
	public void charge( Char owner, float chargeScaleFactor ) {
		//亡灵灯笼不挂自动充能计时器
	}

	//不可被升级卷轴/升级套件升级（等级唯一来源=吸收灵魂）
	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public int initialCharges() {
		return 1;
	}

	//物品格显示充能百分比
	@Override
	public String status() {
		return soulCharge + "%";
	}

	//法杖抽象方法：亡灵灯笼不通过近战法杖触发附魔（空实现）
	@Override
	public void onHit( com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff staff,
			Char attacker, Char defender, int damage ) {
		//亡灵灯笼不通过法师法杖触发效果
	}

	//=========== 切换法术（快捷栏双击 / 物品动作） ============

	@Override
	public String switchAction() {
		return AC_SWITCH;
	}

	@Override
	public java.util.ArrayList<String> actions( Hero hero ) {
		java.util.ArrayList<String> actions = super.actions( hero );
		actions.add( AC_SWITCH );
		return actions;
	}

	@Override
	public String actionName( String action, Hero hero ) {
		if (action.equals( AC_SWITCH )) {
			return Messages.upperCase( Messages.get( this, "switch_name" ) );
		}
		return super.actionName( action, hero );
	}

	@Override
	public void execute( Hero hero, String action ) {

		if (action.equals( AC_SWITCH )) {
			//切换法术：亡灵召唤→亡爆光明→吸取→亡灵召唤（不消耗回合）
			mode = (mode + 1) % 3;
			GLog.i( Messages.get( this, "switch_to", modeName() ) );
			updateQuickslot();
			return;
		}

		//亡爆光明无需选点：直接释放
		if (action.equals( AC_ZAP ) && mode == MODE_BURST ) {
			curUser = hero;
			curItem = this;

			if (hero.buff( MagicImmune.class ) != null) {
				GLog.w( Messages.get( this, "no_magic" ) );
				return;
			}
			if (soulCharge < MAX_CHARGE) {
				GLog.w( Messages.get( this, "not_charged", soulCharge ) );
				return;
			}

			hero.sprite.zap( hero.pos );
			hero.busy();
			onZap( new Ballistica( hero.pos, hero.pos, Ballistica.MAGIC_BOLT ) );
			wandUsed();
			return;
		}

		super.execute( hero, action );
	}

	//=========== 释放校验（充能满 100% + 目标合法性） ============

	@Override
	public boolean tryToZap( Hero owner, int target ) {

		if (owner.buff( MagicImmune.class ) != null) {
			GLog.w( Messages.get( this, "no_magic" ) );
			return false;
		}

		if (soulCharge < MAX_CHARGE) {
			GLog.w( Messages.get( this, "not_charged", soulCharge ) );
			return false;
		}

		//与选格流程(Wand.zapper)使用同一条弹道参数，确保校验格=释放格
		int cell = new Ballistica( owner.pos, target, collisionProperties( target ) ).collisionPos;

		if (mode == MODE_SUMMON) {
			//亡灵召唤：仅可指定自身 1 格内的空格
			if (Dungeon.level.distance( owner.pos, cell ) > 1
					|| !Dungeon.level.passable[cell]
					|| Actor.findChar( cell ) != null) {
				GLog.w( Messages.get( this, "bad_summon_cell" ) );
				return false;
			}
		} else if (mode == MODE_DRAIN) {
			//吸取：仅可指定 2 格内、视野内的敌对单位
			Char c = Actor.findChar( cell );
			if (c == null || c == owner || c.alignment == owner.alignment
					|| Dungeon.level.distance( owner.pos, cell ) > 2
					|| !Dungeon.level.heroFOV[cell]) {
				GLog.w( Messages.get( this, "bad_drain_target" ) );
				return false;
			}
		}

		return true;
	}

	//=========== 弹道与结算 ============

	//魂火弹道（幽绿）
	@Override
	public void fx( Ballistica bolt, Callback callback ) {
		MagicMissile.boltFromChar( curUser.sprite.parent,
				MagicMissile.POISON,
				curUser.sprite,
				bolt.collisionPos,
				callback );
		Sample.INSTANCE.play( Assets.Sounds.ZAP );
	}

	@Override
	public void onZap( Ballistica attack ) {
		Hero hero = (curUser instanceof Hero) ? (Hero) curUser : Dungeon.hero;
		if (hero == null) return;
		int cell = attack.collisionPos;

		switch (mode) {
			case MODE_SUMMON:
				castSummon( hero, cell );
				break;
			case MODE_BURST:
				castBurst( hero );
				break;
			case MODE_DRAIN:
				castDrain( hero, cell );
				break;
		}
	}

	//释放消耗：清空充能条 + 消耗 1 回合
	@Override
	public void wandUsed() {
		soulCharge = 0;
		//魔法戒指联动：每次成功释放任一技能后返还 10% 充能
		if (com.shatteredpixel.shatteredpixeldungeon.items.rings.MagicRing.isWorn()){
			soulCharge = Math.min( MAX_CHARGE, soulCharge + 10 );
		}
		updateQuickslot();
		curUser.spendAndNext( 1f );
	}

	//=========== 法术1：亡灵召唤 ============

	//按灵魂层数返回召唤变体（20/40/60/90 层依次升级）
	public int summonVariant() {
		if (soulStacks >= 90) return LanternSummon.V_GIANT;
		if (soulStacks >= 60) return LanternSummon.V_ARMORED;
		if (soulStacks >= 40) return LanternSummon.V_BOOM;
		if (soulStacks >= 20) return LanternSummon.V_DOG;
		return LanternSummon.V_ZOMBIE;
	}

	private void castSummon( Hero hero, int cell ) {
		LanternSummon s = new LanternSummon();
		s.setVariant( summonVariant() );
		s.alignment = Char.Alignment.ALLY;
		s.state = s.HUNTING;
		s.pos = cell;
		GameScene.add( s, 0f );
		Buff.affect( s, LanternSummon.SummonDuration.class );
		ScrollOfTeleportation.appear( s, cell );
		CellEmitter.get( cell ).burst( Speck.factory( Speck.LIGHT ), 6 );
		Sample.INSTANCE.play( Assets.Sounds.ZAP );
		GLog.p( Messages.get( this, "summon_ok" ) );
	}

	//=========== 法术2：亡爆光明 ============

	//基础伤害：5 + 灵魂×0.5 + 等级（每级 +1）
	public int burstDamage() {
		return Math.round( 5 + soulStacks * 0.5f + level() );
	}

	//虚弱/失明回合：5；20/40/60 层 +2/+4/+6
	public int burstTurns() {
		if (soulStacks >= 60) return 5 + 6;
		if (soulStacks >= 40) return 5 + 4;
		if (soulStacks >= 20) return 5 + 2;
		return 5;
	}

	private void castBurst( Hero hero ) {
		int dmg = burstDamage();
		int turns = burstTurns();
		boolean extraExec = soulStacks >= 90; //90 层：额外造成 5% 已损生命伤害

		boolean any = false;
		for (Char c : Actor.chars()) {
			if (c == hero || !c.isAlive()) continue;
			if (c.alignment != Char.Alignment.ENEMY) continue;
			if (!Dungeon.level.heroFOV[c.pos]) continue; //不含视野外
			//仅影响"索敌持有者"的单位
			if (c instanceof Mob && ((Mob) c).enemyTarget() != hero) continue;

			any = true;

			Buff.affect( c, Weakness.class, turns );
			Buff.affect( c, Blindness.class, turns );

			int d = dmg;
			if (extraExec) {
				d += Math.round( Math.max( 0, c.HT - c.HP ) * 0.05f );
			}
			c.damage( d, new LanternMagic() );

			if (c.sprite != null) {
				c.sprite.centerEmitter().burst( FlameParticle.FACTORY, 6 );
			}
		}

		Sample.INSTANCE.play( Assets.Sounds.CHARGEUP );
		if (any) {
			GLog.p( Messages.get( this, "burst_ok", dmg ) );
		} else {
			GLog.i( Messages.get( this, "burst_none" ) );
		}
	}

	//=========== 法术3：吸取 ============

	//基础伤害：10 + 灵魂 + 等级（每级 +1）
	public int drainDamage() {
		return 10 + soulStacks + level();
	}

	//回复生命比例：20/40/60/90 层 10%/20%/30%/40%
	public float drainHealPct() {
		if (soulStacks >= 90) return 0.4f;
		if (soulStacks >= 60) return 0.3f;
		if (soulStacks >= 40) return 0.2f;
		if (soulStacks >= 20) return 0.1f;
		return 0f;
	}

	private void castDrain( Hero hero, int cell ) {
		Char target = Actor.findChar( cell );
		if (target == null || !target.isAlive()) return;

		int before = target.HP;
		target.damage( drainDamage(), new LanternMagic() );
		int actual = Math.max( 0, before - target.HP );

		//2 回合内攻击力变为 0
		if (target.isAlive()) {
			Buff.affect( target, DrainZero.class, 2f );
		}

		if (target.sprite != null) {
			target.sprite.centerEmitter().burst( CurseSoulParticle.SOUL, 6 );
		}

		//吸血：回复实际伤害的一定比例（统一吸血入口：受饥饿/吸血疲劳限制，并统计吸血量）
		float pct = drainHealPct();
		if (pct > 0 && actual > 0) {
			int healed = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LifestealFatigue.heal( hero, Math.round( actual * pct ) );
			if (healed > 0) {
				hero.sprite.showStatus( CharSprite.POSITIVE, "+" + healed );
			}
		}

		Sample.INSTANCE.play( Assets.Sounds.ZAP );
	}

	//=========== 灵魂吸收（由 Mob.die 全局钩子调用） ============

	/** 敌人死亡时调用：3 格内的持有者吸收灵魂（普通 +5%/精英 +10% 充能，+1 层灵魂）。 */
	public static void onEnemyKilled( Char victim ) {
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || victim == null) return;
		if (Dungeon.level == null || !Dungeon.level.insideMap( victim.pos )) return;
		if (Dungeon.level.distance( hero.pos, victim.pos ) > 3) return;

		for (UndeadLantern lantern : hero.belongings.getAllItems( UndeadLantern.class )) {
			lantern.absorbSoul( victim );
		}
	}

	private void absorbSoul( Char victim ) {
		boolean elite = Bestiary.RARE.entities().contains( victim.getClass() );
		int chargeGain = elite ? 10 : 5;

		soulCharge = Math.min( MAX_CHARGE, soulCharge + chargeGain );
		soulStacks += 1;

		//每吸收 20 灵魂提升 1 级（等级增幅法术基础伤害）
		syncLevelFromSouls();

		//灵魂位移视觉：从死亡点升腾的亡魂 + 持有者头顶充能提示
		CellEmitter.get( victim.pos ).burst( CurseSoulParticle.SOUL, 5 );
		Hero hero = Dungeon.hero;
		if (hero != null && hero.sprite != null) {
			hero.sprite.showStatus( CharSprite.POSITIVE, "+" + chargeGain + "%" );
		}

		updateQuickslot();
	}

	/**
	 * 按灵魂层数校正等级：每 20 层提升 1 级（只升不降，防等级丢失）。
	 * absorbSoul / absorbQueenSoul / 读档恢复共用。
	 */
	private void syncLevelFromSouls() {
		int shouldLevel = soulStacks / 20;
		while (level() < shouldLevel) {
			upgrade( 1 );
		}
	}

	/**
	 * 吞噬亡灵女王的残余灵魂（重复击杀女王时替代掉落灯笼的奖励）：
	 * 仅增加灵魂层数（每 20 层提级），不增加充能；由 UndeadQueen.die 调用。
	 */
	public void absorbQueenSoul( int amount ) {
		soulStacks += amount;
		syncLevelFromSouls();

		//持有者头顶提示灵魂层数增长
		Hero hero = Dungeon.hero;
		if (hero != null && hero.sprite != null) {
			hero.sprite.showStatus( CharSprite.POSITIVE, "+" + amount );
		}

		updateQuickslot();
	}

	//=========== 描述 ============

	public String modeName() {
		switch (mode) {
			case MODE_BURST: return Messages.get( this, "mode_burst" );
			case MODE_DRAIN: return Messages.get( this, "mode_drain" );
			default:         return Messages.get( this, "mode_summon" );
		}
	}

	public int modeIndex() {
		return mode;
	}

	@Override
	public String info() {
		String info = super.info();

		info += "\n\n" + Messages.get( this, "cur_state",
				modeName(), soulStacks );

		switch (mode) {
			case MODE_SUMMON:
				info += "\n\n" + Messages.get( this, "mode_summon_desc" );
				break;
			case MODE_BURST:
				info += "\n\n" + Messages.get( this, "mode_burst_desc", burstDamage(), burstTurns() );
				break;
			case MODE_DRAIN:
				info += "\n\n" + Messages.get( this, "mode_drain_desc", drainDamage() );
				break;
		}

		return info;
	}

	//=========== 序列化 ============

	private static final String SOUL_CHARGE = "soul_charge";
	private static final String SOUL_STACKS = "soul_stacks";
	private static final String MODE = "mode";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( SOUL_CHARGE, soulCharge );
		bundle.put( SOUL_STACKS, soulStacks );
		bundle.put( MODE, mode );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		soulCharge = Math.max( 0, Math.min( MAX_CHARGE, bundle.getInt( SOUL_CHARGE ) ) );
		soulStacks = Math.max( 0, bundle.getInt( SOUL_STACKS ) );
		mode = bundle.getInt( MODE );

		//读档后按灵魂层数校正等级（每 20 层 1 级；只升不降，防等级丢失）
		syncLevelFromSouls();
	}

	//=========== 魔法伤害源（已注册进 AntiMagic.RESISTS） ============
	public static class LanternMagic {
	}

	//=========== 吸取状态：2 回合内造成的攻击伤害为 0（Char.attack 处结算） ============
	public static class DrainZero extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff {
		{
			type = buffType.NEGATIVE;
			announced = true;
		}

		@Override
		public String toString() {
			return Messages.get( this, "name" );
		}

		@Override
		public int icon() {
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.WEAKNESS;
		}

		@Override
		public void tintIcon( com.watabou.noosa.Image icon ) {
			icon.hardlight( 0.35f, 0.2f, 0.5f );
		}
	}
}