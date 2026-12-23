/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 重装僵尸（HeavyZombie）：破败城市中残存的重装不死士兵。
 * - 属性：生命50、防御0~2、命中15、闪避12、攻击1~5、经验10、移速1、不死。
 * - 携带装备：随机携带 2~4 阶的 1 件近战武器与 1 件护甲，装备的附魔/刻印全部生效
 *   （复刻武装雕像 ArmoredStatue 的携带逻辑），死亡时掉落这两件装备。
 * - 数值口径（叠加式）：伤害 = 基础1~5 + 武器伤害；命中 = 15 × 武器命中系数；
 *   防御 = 基础0~2 + 护甲DR；闪避由护甲的 evasionFactor 修正。
 * 帧布局：0-3 待机 4-7 行走 8-11 举剑劈砍 12-15 死亡（见 HeavyZombieSprite）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Corrupting;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeavyZombieSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

public class HeavyZombie extends Mob {

	{
		spriteClass = HeavyZombieSprite.class;

		HP = HT = 50;
		defenseSkill = 12;

		EXP = 10;
		maxLvl = 15;

		properties.add(Property.UNDEAD);
	}

	//随机携带的武器与护甲（2~4阶），附魔/刻印生效，死亡时掉落
	protected Weapon weapon;
	protected Armor armor;

	/** 棋局：开局无装备时随机获得 2 件临时装备，战斗结束移除。 */
	@Override
	public void makeChessUnit( com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit ) {
		super.makeChessUnit( unit );
		// 独立模式在开战清理旧战斗态后再发，避免新发的两件装备被 resetBattle 立即删除。
		if ( !com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.standalone() ) {
			grantChessGear(com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.wave() + 1);
		}
	}

	public void grantChessGear(int battleWave) {
		com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit = chessUnit;
		if ( unit == null || unit.kit.hasTemporaryGear() ) return;
		com.shatteredpixel.shatteredpixeldungeon.ChessKit kit = unit.kit;
		for ( int i = 0; i < com.shatteredpixel.shatteredpixeldungeon.ChessKit.SLOTS; i++ ) {
			if ( kit.item( i ) != null ) return;
		}
		if ( kit.ankh() != null ) return;
		int wave = battleWave + ( unit.star >= 3 ? 14 : 0 );
		int enemyWave = unit.side == com.shatteredpixel.shatteredpixeldungeon.ChessUnit.SIDE_BLUE ? battleWave : -1;
		for ( int i = 0; i < 2; i++ ) {
			kit.addTemporaryGear( new com.shatteredpixel.shatteredpixeldungeon.ChessGear(
					com.shatteredpixel.shatteredpixeldungeon.ChessGear.rollTemporary( wave, enemyWave ) ) );
		}
		HT = HP = kit.maxHealth( unit );
	}

	//==================== 不死之甲（装甲僵尸携带版，2026-11-03） ====================
	//10% 概率携带不死之甲并「正常触发其效果」：
	//  - 生命低于 12% → 触发一次立刻恢复（burstHeal），随后每回合恢复（同玩家版公式与衰减）；
	//  - 额外新增：首次受到过量致命伤害 → 无效化（血量设 1）并立刻触发该甲，限一次；
	//  - 死亡后走现有掉落逻辑（armor 掉落）。
	protected boolean undyingCarried = false;
	protected boolean undyingArmed = true;      //可触发状态：触发后需脱战重置（僵尸版简化为血量回升≥12%即重置）
	protected boolean undyingRegenMode = false; //每回合恢复模式
	protected boolean undyingLimitUsed = false; //致命伤害无效化已用（限一次）
	protected int[] undyingDecay = new int[8];  //衰减窗口（与玩家版同公式：每层 -20%，200 回合）

	private static final String UNDYING_CARRIED = "undying_carried";
	private static final String UNDYING_ARMED = "undying_armed";
	private static final String UNDYING_REGEN = "undying_regen";
	private static final String UNDYING_LIMIT = "undying_limit";
	private static final String UNDYING_DECAY = "undying_decay";

	/** 当前衰减层数。 */
	public int undyingStacks() {
		int n = 0;
		for (int w : undyingDecay) if (w > 0) n++;
		return n;
	}

	private void undyingAdvanceDecay() {
		for (int i = 0; i < undyingDecay.length; i++) {
			if (undyingDecay[i] > 0) undyingDecay[i]--;
		}
	}

	private void undyingStackDecay() {
		for (int i = 0; i < undyingDecay.length; i++) {
			if (undyingDecay[i] <= 0) {
				undyingDecay[i] = com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor.DECAY_TURNS;
				return;
			}
		}
	}

	/** 触发一次恢复（burst + 开启每回合恢复 + 叠一层衰减）。 */
	private void undyingTrigger() {
		com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor ua =
				(com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor) armor;
		int amount = com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor.capHeal(
				com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor.burstHeal( ua.buffedLvl() ), HT );
		HP = Math.min( HT, HP + amount );
		undyingRegenMode = true;
		undyingArmed = false;
		undyingStackDecay();
		if (sprite != null) {
			sprite.showStatus( CharSprite.POSITIVE, "+" + amount );
			com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter.get( pos )
					.burst( com.shatteredpixel.shatteredpixeldungeon.effects.Speck.factory(
							com.shatteredpixel.shatteredpixeldungeon.effects.Speck.HEALING ), 6 );
		}
	}

	@SuppressWarnings({"unchecked"})
	public HeavyZombie() {
		super();

		// 棋局内不生成主游戏武器/护甲（改用 ChessGear 临时装备）
		if ( com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.standalone()
				|| com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active() ) {
			return;
		}

		//2~4阶随机近战武器：复用 Generator.randomTierWeapon（wepTiers 索引1=T2 2=T3 3=T4，
		//内部已含"roll 到投掷物时重roll"保护）
		weapon = Generator.randomTierWeapon( Random.Int( 1, 4 ) );
		weapon.cursed = false;
		weapon.enchant( Enchantment.randomFor( weapon ) );

		//不死之甲（2026-11-03）：装甲僵尸 10% 概率携带（全局上限 2 件），
		//正常触发其恢复效果 + 首次致命伤害无效化（限一次）；死亡走现有掉落
		if (Dungeon.undyingArmorDropped < UNDYING_CARRY_CAP && Random.Float() < 0.10f) {
			armor = new com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor();
			armor.cursed = false;
			armor.inscribe( Armor.Glyph.random() );
			undyingCarried = true;
			Dungeon.undyingArmorDropped++;
		} else {
			armor = randomArmor();
			armor.cursed = false;
			armor.inscribe( Armor.Glyph.random() );
		}
	}

	/** 不死之甲全局上限（与 Dungeon.undyingArmorDropped 判定配合）。 */
	public static final int UNDYING_CARRY_CAP = 2;

	/** 2~4阶随机护甲（含该阶自定义护甲）；Random.Int(1,4)={1,2,3}=T2/T3/T4 */
	private static Armor randomArmor() {
		int tierIdx = Random.Int( 1, 4 ); //1=T2 2=T3 3=T4
		Armor a = (Armor)Reflection.newInstance( Generator.pickArmorClass( tierIdx ) );
		return (Armor)a.random();
	}

	private static final String WEAPON	= "weapon";
	private static final String ARMOR	= "armor";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		if ( weapon != null ) bundle.put( WEAPON, weapon );
		if ( armor != null ) bundle.put( ARMOR, armor );
		//不死之甲·装甲僵尸版状态（旧档无键：全 false / 全 0，向后兼容）
		bundle.put( UNDYING_CARRIED, undyingCarried );
		bundle.put( UNDYING_ARMED, undyingArmed );
		bundle.put( UNDYING_REGEN, undyingRegenMode );
		bundle.put( UNDYING_LIMIT, undyingLimitUsed );
		bundle.put( UNDYING_DECAY, undyingDecay );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		weapon = (Weapon)bundle.get( WEAPON );
		armor = (Armor)bundle.get( ARMOR );
		undyingCarried = bundle.contains( UNDYING_CARRIED ) && bundle.getBoolean( UNDYING_CARRIED );
		undyingArmed = bundle.contains( UNDYING_ARMED ) ? bundle.getBoolean( UNDYING_ARMED ) : true;
		undyingRegenMode = bundle.contains( UNDYING_REGEN ) && bundle.getBoolean( UNDYING_REGEN );
		undyingLimitUsed = bundle.contains( UNDYING_LIMIT ) && bundle.getBoolean( UNDYING_LIMIT );
		int[] arr = bundle.contains( UNDYING_DECAY ) ? bundle.getIntArray( UNDYING_DECAY ) : null;
		if (arr != null && arr.length == undyingDecay.length) {
			undyingDecay = arr;
		}
	}

	@Override
	public int damageRoll() {
		//棋局内不生成原版武器（改用 ChessGear 临时装备），攻击值由棋子系统统一接管
		if ( chessUnit != null || weapon == null ) return super.damageRoll();
		return Random.NormalIntRange( 1, 5 ) + weapon.damageRoll( this );
	}

	@Override
	public int attackSkill( Char target ) {
		if ( chessUnit != null || weapon == null ) return super.attackSkill( target );
		return Math.round( 15 * weapon.accuracyFactor( this, target ) );
	}

	/** 棋局防御由 ChessKit 的基础防御承担。 */
	@Override
	public float attackDelay() {
		if ( chessUnit != null || weapon == null ) return super.attackDelay();
		return super.attackDelay() * weapon.delayFactor( this );
	}

	@Override
	protected boolean canAttack( Char enemy ) {
		if ( chessUnit != null || weapon == null ) return super.canAttack( enemy );
		return super.canAttack( enemy ) || weapon.canReach( this, enemy.pos );
	}

	@Override
	public int drRoll() {
		if ( chessUnit != null ) return 0;
		if ( weapon == null || armor == null ) return super.drRoll();
		return super.drRoll()
				+ Random.NormalIntRange( 0, 2 )
				+ Random.NormalIntRange( armor.DRMin(), armor.DRMax() );
	}

	@Override
	public int defenseProc( Char enemy, int damage ) {
		if ( chessUnit == null && armor != null ) damage = armor.proc( enemy, this, damage );
		return super.defenseProc( enemy, damage );
	}

	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );
		if ( chessUnit == null && weapon != null ) damage = weapon.proc( this, enemy, damage );
		return damage;
	}

	@Override
	public int glyphLevel( Class<? extends Armor.Glyph> cls ) {
		if (armor != null && armor.hasGlyph( cls, this )) {
			return Math.max( super.glyphLevel( cls ), armor.buffedLvl() );
		} else {
			return super.glyphLevel( cls );
		}
	}

	@Override
	public int defenseSkill( Char enemy ) {
		//棋局内 armor 为 null；直接使用棋子基础闪避，避免空指针
		if ( chessUnit != null || armor == null ) return super.defenseSkill( enemy );
		return Math.round( armor.evasionFactor( this, super.defenseSkill( enemy ) ) );
	}

	@Override
	public void damage( int dmg, Object src ) {
		//不死之甲·装甲僵尸版：首次过量致命伤害无效化（血量设 1）并立刻触发该甲，限一次。
		//预判含护盾：伤害 ≥ 生命+护盾 才算真致命（护盾足以吸收时不浪费次数）。
		if (undyingCarried && !undyingLimitUsed && dmg > 0 && HP + shielding() - dmg <= 0) {
			undyingLimitUsed = true;
			HP = 1;
			GLog.w( Messages.get( com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor.class, "zombie_fatal_block" ) );
			undyingTrigger();
			return;
		}
		super.damage( dmg, src );
	}

	@Override
	protected boolean act() {
		//不死之甲·装甲僵尸版：低血触发 + 每回合恢复（同玩家版公式与衰减）
		if (undyingCarried && HP > 0 && armor instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor) {
			com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor ua =
					(com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor) armor;
			undyingAdvanceDecay();
			float triggerHP = HT * com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor.TRIGGER_HP_FRACTION;
			if (undyingArmed && HP < triggerHP) {
				undyingTrigger();
			} else if (undyingRegenMode && HP < HT) {
				//血量回升到阈值以上 → 重新武装（下次跌破再触发并叠层）
				if (HP >= triggerHP) {
					undyingArmed = true;
				}
				int stacks = undyingStacks();
				if (com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor.decayMultiplier( stacks ) > 0f) {
					int missing = Math.max( 0, HT - HP );
					int amount = com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor.capHeal(
							Math.round( (com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor.regenBase( ua.buffedLvl() )
									+ missing * com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor.MISSING_HP_FRACTION)
									* com.shatteredpixel.shatteredpixeldungeon.items.armor.UndyingArmor.decayMultiplier( stacks ) ), HT );
					if (amount > 0) {
						HP = Math.min( HT, HP + amount );
						if (sprite != null) sprite.showStatus( CharSprite.POSITIVE, "+" + amount );
					}
				}
			}
		}
		return super.act();
	}

	@Override
	public void die( Object cause ) {
		//被腐化时不掉落本体装备（避免与腐化复制体重复掉落）
		if (chessUnit == null && buff( Corrupting.CorruptingTracker.class ) == null) {
			armor.identify( false );
			Dungeon.level.drop( armor, pos ).sprite.drop();
			weapon.identify( false );
			Dungeon.level.drop( weapon, pos ).sprite.drop();
		}
		super.die( cause );
	}

	//描述显示随身武器与护甲（含附魔/刻印名，下划线高亮），照抄武装雕像 ArmoredStatue
	@Override
	public String description() {
		String desc = Messages.get(this, "desc");
		if (weapon != null && armor != null){
			desc += "\n\n" + Messages.get(this, "desc_arm_wep", weapon.name(), armor.name());
		}
		return desc;
	}
}