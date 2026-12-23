/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 强化石「方向」运行时逻辑集合：按 hero.stoneDirection 分支实现战士/盗贼被改造天赋的效果。
 * 方向：0=未选；战士 1=持盾勇士 / 2=斩将先锋；盗贼 1=忍者 / 2=刺客。
 *
 * 设计约束：
 *  - 不新增天赋槽，全部复用被改造天赋的既有点数（0/1/2），天赋名称不变，只替换效果。
 *  - 未使用强化石（stoneDirection==0）时，所有函数均为无副作用直通，原版天赋行为完全不受影响。
 *  - 战斗事件标记 combatMark 为瞬态静态标志，不入存档。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EarthWakeTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CrystalShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RoundShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TrueShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public final class StoneDirectionFuncs {

	private StoneDirectionFuncs(){
		//工具类：禁止实例化
	}

	public static final int NONE  = 0;
	public static final int DIR_A = 1;
	public static final int DIR_B = 2;

	/** 不灭之盾：盾牌物品操作里的主动激活按钮 */
	public static final String AC_IMMORTAL_SHIELD = "IMMORTAL_SHIELD";

	/** 当前英雄选定方向（无英雄时返回 0） */
	public static int direction(){
		return Dungeon.hero != null ? Dungeon.hero.stoneDirection : NONE;
	}

	/** 是否选了指定方向（仅该职业有效） */
	public static boolean is( Hero hero, HeroClass cls, int dir ){
		return hero != null && hero.heroClass == cls && hero.stoneDirection == dir;
	}

	public static boolean isWarriorGuardian( Hero hero ){ return is( hero, HeroClass.WARRIOR, DIR_A ); }
	public static boolean isWarriorSpearhead( Hero hero ){ return is( hero, HeroClass.WARRIOR, DIR_B ); }
	public static boolean isRogueNinja( Hero hero ){ return is( hero, HeroClass.ROGUE, DIR_A ); }
	public static boolean isRogueAssassin( Hero hero ){ return is( hero, HeroClass.ROGUE, DIR_B ); }

	//决斗家：1=武器大师 / 2=轻功大师
	public static boolean isDuelistWeaponMaster( Hero hero ){ return is( hero, HeroClass.DUELIST, DIR_A ); }
	public static boolean isDuelistGraceMaster( Hero hero ){ return is( hero, HeroClass.DUELIST, DIR_B ); }

	//牧师：1=治愈牧师 / 2=月影教派
	public static boolean isClericHealer( Hero hero ){ return is( hero, HeroClass.CLERIC, DIR_A ); }
	public static boolean isClericMoonSect( Hero hero ){ return is( hero, HeroClass.CLERIC, DIR_B ); }

	//======================================================================
	// 战斗事件标记（脱战判定用）
	//======================================================================

	private static boolean combatMark = false;

	/** 标记本回合发生过战斗事件（英雄造成伤害 / 受到敌方伤害） */
	public static void markCombat(){
		combatMark = true;
	}

	/** 读取并清零战斗事件标记（每回合由 IronWillShieldTracker 调用一次） */
	public static boolean consumeCombatMark(){
		boolean b = combatMark;
		combatMark = false;
		return b;
	}

	//======================================================================
	// 方向选定 / 天赋升级时的挂载
	//======================================================================

	/** 方向选定时的初始化：按方向挂载所需 Tracker */
	public static void onDirectionChosen( Hero hero ){
		if (hero == null) return;

		if (isWarriorGuardian( hero )){
			//钢铁意志 → 脱战护盾
			if (hero.hasTalent( Talent.IRON_WILL )){
				Buff.affect( hero, Talent.IronWillShieldTracker.class );
			}
			Buff.detach( hero, Talent.WoundShieldTracker.class );
		} else if (isWarriorSpearhead( hero )){
			//钢铁意志 → 蓄能减伤
			if (hero.hasTalent( Talent.IRON_WILL )){
				Buff.affect( hero, Talent.WoundShieldTracker.class );
			}
			Buff.detach( hero, Talent.IronWillShieldTracker.class );
		}

		//强化石·战士×狂战士「愤怒」：任一方向都替换原版狂暴专精 → 清除残留 Berserk
		if (hero.heroClass == HeroClass.WARRIOR){
			com.shatteredpixel.shatteredpixeldungeon.actors.warrior.BerserkerRageFuncs
					.disableVanillaBerserk( hero );
		} else if (isRogueNinja( hero )){
			//保留暗影庇护本体；盗贼直觉增强（3 范围隐身敌人显型）
			if (hero.hasTalent( Talent.ROGUES_FORESIGHT )){
				Buff.affect( hero, Talent.RoguesForesightTracker.class );
			}
			Buff.detach( hero, Talent.ShadowStrikeTracker.class );
		} else if (isRogueAssassin( hero )){
			//暗影庇护本体被突刺替换
			Buff.detach( hero, Talent.ProtectiveShadowsTracker.class );
			Buff.detach( hero, Talent.ShadowStrikeTracker.class );
		} else if (isDuelistWeaponMaster( hero ) || isDuelistGraceMaster( hero )){
			//决斗家：清空两方向可能残留的方向 tracker，防止叠加
			com.shatteredpixel.shatteredpixeldungeon.actors.duelist.DuelistStoneFuncs.clearTrackers( hero );
		} else if (hero.heroClass == HeroClass.CLERIC){
			//牧师：方向2【月影教派】挂载暗影法球追踪器；方向1【治愈牧师】自动卸除
			com.shatteredpixel.shatteredpixeldungeon.actors.cleric.ClericStoneFuncs.ensureOrbTracker( hero );
		}
	}

	/** 天赋升级时的挂载（由 Talent.onTalentUpgraded 末尾统一调用） */
	public static void onTalentUpgraded( Hero hero, Talent talent ){
		if (hero == null || talent == null) return;

		if (talent == Talent.IRON_WILL){
			if (isWarriorGuardian( hero )){
				Buff.affect( hero, Talent.IronWillShieldTracker.class );
			} else if (isWarriorSpearhead( hero )){
				Buff.affect( hero, Talent.WoundShieldTracker.class );
			}
		}

		if (talent == Talent.ROGUES_FORESIGHT && isRogueNinja( hero )){
			Buff.affect( hero, Talent.RoguesForesightTracker.class );
		}

		//决斗家：被改造天赋升级时清理方向 tracker（下次触发时按新点数重建）
		if (isDuelistWeaponMaster( hero ) || isDuelistGraceMaster( hero )){
			if (talent == Talent.PATIENT_STRIKE
					|| talent == Talent.LETHAL_HASTE
					|| talent == Talent.LIQUID_AGILITY){
				com.shatteredpixel.shatteredpixeldungeon.actors.duelist.DuelistStoneFuncs.clearTrackers( hero );
			}
		}

		//牧师：灼热之光点数变化时同步暗影法球追踪器（0 点自动卸除）
		if (hero.heroClass == HeroClass.CLERIC && talent == Talent.SEARING_LIGHT){
			com.shatteredpixel.shatteredpixeldungeon.actors.cleric.ClericStoneFuncs.ensureOrbTracker( hero );
		}
	}

	//======================================================================
	// 战士 · 方向A【持盾勇士】
	//======================================================================

	/** 钢铁意志被方向改造后，破甲守护（BrokenSeal）不再提供 IRON_WILL 护盾上限加成 */
	public static boolean ironWillReplaced( Hero hero ){
		return hero != null && hero.heroClass == HeroClass.WARRIOR && hero.stoneDirection != NONE;
	}

	/** 不灭之盾：常驻被动防御加成（持有盾牌时 +0~1 / +1~2） */
	public static int immortalShieldDrBonus( Hero hero ){
		if (!immortalShieldPassive( hero )) return 0;
		//Random.Int 为 [min,max) 上限排除，须用 IntRange 才含上界（BUG 015 教训）
		return hero.pointsInTalent( Talent.IMPROVISED_PROJECTILES ) >= 2
				? Random.IntRange( 1, 2 ) : Random.IntRange( 0, 1 );
	}

	/** 不灭之盾：常驻被动防御加成上限（drMaxValue 用） */
	public static int immortalShieldDrMax( Hero hero ){
		if (!immortalShieldPassive( hero )) return 0;
		return hero.pointsInTalent( Talent.IMPROVISED_PROJECTILES ) >= 2 ? 2 : 1;
	}

	private static boolean immortalShieldPassive( Hero hero ){
		if (!isWarriorGuardian( hero ) || !hero.hasTalent( Talent.IMPROVISED_PROJECTILES )) return false;
		return isShield( (Item) hero.belongings.weapon() ) || isShield( (Item) hero.belongings.secondWep() );
	}

	/** 盾牌物品操作：是否可显示「不灭之盾」按钮（方向A + 有天赋 + 冷却就绪） */
	public static boolean showImmortalShieldAction( Hero hero ){
		return hero != null && isWarriorGuardian( hero )
				&& hero.hasTalent( Talent.IMPROVISED_PROJECTILES )
				&& hero.buff( Talent.ImmortalShieldCooldown.class ) == null;
	}

	/** 盾牌物品操作：追加「不灭之盾」按钮 */
	public static void appendShieldActions( Item item, Hero hero, ArrayList<String> actions ){
		if (item == null || actions == null) return;
		if (!isShield( item )) return;
		if (!showImmortalShieldAction( hero )) return;
		if (!actions.contains( AC_IMMORTAL_SHIELD )){
			actions.add( AC_IMMORTAL_SHIELD );
		}
	}

	/** 物品操作名：接管「不灭之盾」的名称（避免 NO TEXT FOUND） */
	public static String shieldActionName( String action ){
		if (AC_IMMORTAL_SHIELD.equals( action )){
			return Messages.get( StoneDirectionFuncs.class, "ac_immortal_shield" );
		}
		return null;
	}

	/** 物品操作执行：处理「不灭之盾」激活 */
	public static boolean handleShieldAction( Hero hero, Item item, String action ){
		if (!AC_IMMORTAL_SHIELD.equals( action )) return false;
		if (!isShield( item )) return false;
		if (hero == null || !isWarriorGuardian( hero ) || !hero.hasTalent( Talent.IMPROVISED_PROJECTILES )){
			return false;
		}
		if (hero.buff( Talent.ImmortalShieldCooldown.class ) != null){
			GLog.w( Messages.get( StoneDirectionFuncs.class, "immortal_shield_cooldown" ) );
			return true;
		}
		activateImmortalShield( hero );
		return true;
	}

	/** 激活不灭之盾：2/3 回合内完全格挡 1/2 次近战·远程攻击，进入 50 回合冷却 */
	public static void activateImmortalShield( Hero hero ){
		if (hero == null) return;
		int pts = Math.max( 1, hero.pointsInTalent( Talent.IMPROVISED_PROJECTILES ) );
		int turns  = pts >= 2 ? 3 : 2;
		int blocks = pts >= 2 ? 2 : 1;

		Talent.ImmortalShieldBlockBuff b =
				Buff.affect( hero, Talent.ImmortalShieldBlockBuff.class, turns );
		b.blocks = Math.max( b.blocks, blocks );

		Buff.affect( hero, Talent.ImmortalShieldCooldown.class, 50f );

		Sample.INSTANCE.play( Assets.Sounds.LEVELUP, 0.7f, 1.2f );
		GLog.p( Messages.get( StoneDirectionFuncs.class, "immortal_shield_active" ) );
	}

	/**
	 * 不灭之盾：完全格挡一次近战/远程攻击。
	 * 只在 Char.hit 判定阶段调用（attacker 为敌方角色），返回 true 表示本次攻击被完全格挡。
	 */
	public static boolean tryImmortalShieldBlock( Hero hero, Char attacker ){
		if (hero == null || attacker == null) return false;
		if (attacker.alignment != Char.Alignment.ENEMY) return false;
		//只格挡近战/远程"攻击"，魔法类伤害不格挡（与黑暗之盾同一魔法源集合）
		if (AntiMagic.RESISTS.contains( attacker.getClass() )) return false;
		Talent.ImmortalShieldBlockBuff b = hero.buff( Talent.ImmortalShieldBlockBuff.class );
		if (b == null) return false;
		if (b.tryBlock()){
			hero.sprite.showStatus( CharSprite.POSITIVE,
					Messages.get( StoneDirectionFuncs.class, "blocked" ) );
			return true;
		}
		return false;
	}

	/**
	 * 掷盾前置处理：装备中的盾牌先自动收回背包，再进入投掷瞄准。
	 * 投掷流程从背包 detach 物品，装备中的盾牌不在背包里（会导致投掷落空/物品复制），
	 * 故与铁三叉戟同款做法：先把手上的本体收回背包（不额外消耗回合，投掷流程本身会消耗）。
	 * 仅在【斩将先锋】方向 + 拥有即兴投掷天赋 + 盾牌时生效，不影响原版其他武器的既有行为。
	 *
	 * @return true 表示已中止投掷（诅咒无法卸下 / 背包已满，均已还原装备状态）
	 */
	public static boolean prepareShieldThrow( Hero hero, Item item ){
		if (hero == null || item == null) return false;
		if (!isShieldThrow( hero, item )) return false;
		if (!item.isEquipped( hero )) return false;

		//诅咒盾牌无法从手上取下（与原版装备规则一致）
		if (item.cursed && hero.buff( MagicImmune.class ) == null){
			GLog.w( Messages.get( EquipableItem.class, "unequip_cursed" ) );
			return true;
		}

		boolean second = hero.belongings.secondWep == item;
		if (second){
			hero.belongings.secondWep = null;
		} else {
			hero.belongings.weapon = null;
		}
		if (!item.collect( hero.belongings.backpack )){
			//背包已满：还原装备状态并中止（不消耗回合）
			if (second){
				hero.belongings.secondWep = (KindOfWeapon) item;
			} else {
				hero.belongings.weapon = (KindOfWeapon) item;
			}
			GLog.w( Messages.get( item, "throw_full" ) );
			return true;
		}
		Item.updateQuickslot();
		return false;
	}

	/** 盾牌在快捷栏里的默认动作：斩将先锋=掷盾；持盾勇士=不灭之盾；其它情况=null（不改变原版行为） */
	public static String shieldQuickslotAction( Hero hero, Item item ){
		if (!isShield( item )) return null;
		if (isWarriorSpearhead( hero ) && hero.hasTalent( Talent.IMPROVISED_PROJECTILES )){
			return Item.AC_THROW;
		}
		if (isWarriorGuardian( hero ) && hero.hasTalent( Talent.IMPROVISED_PROJECTILES )){
			return AC_IMMORTAL_SHIELD;
		}
		return null;
	}

	/**
	 * 掷盾命中结算：由 Item.cast 的落点回调在「回收/落地判定之前」调用。
	 * 命中敌人时走一次标准投掷管线（力量/精准/附魔/投掷类天赋），伤害取自盾牌自身近战面板。
	 * 掷盾即为一次普通攻击（投掷管线，thrownWeapon 置位）：掷盾伤害不算「近战攻击伤害」，
	 * 因此掷盾回合结束会照常按「未造成近战伤害」获得格挡（见 TrueShield.onHeroTurnEnd）。
	 */
	public static void onShieldThrownHit( Hero user, Item item, int cell ){
		if (user == null || item == null || Dungeon.level == null) return;
		if (!isShieldThrow( user, item )) return;
		Char enemy = Actor.findChar( cell );
		if (enemy == null || enemy == user) return;
		user.shoot( enemy, new ThrownShield( (Weapon) item ) );
	}

	//======================================================================
	// 战士 · 方向B【斩将先锋】
	//======================================================================

	/** 即兴投掷被「掷盾」替换（该方向下不再致盲） */
	public static boolean improvisedProjectilesReplaced( Hero hero ){
		return isWarriorSpearhead( hero );
	}

	/** 是否为「掷盾」场景：方向B + 有即兴投掷天赋 + 物品是盾牌 */
	public static boolean isShieldThrow( Hero hero, Item item ){
		return hero != null && isWarriorSpearhead( hero )
				&& hero.hasTalent( Talent.IMPROVISED_PROJECTILES )
				&& isShield( item );
	}

	/** 掷盾返还概率：+1=20%，+2=40% */
	public static float shieldReturnChance( Hero hero ){
		if (hero == null) return 0f;
		return hero.pointsInTalent( Talent.IMPROVISED_PROJECTILES ) >= 2 ? 0.40f : 0.20f;
	}

	/**
	 * 掷盾落地时的返还判定（由 Item.cast 回调调用）。
	 * 返回 true 表示已直接收回背包，调用方不应再让它落地。
	 */
	public static boolean tryReturnThrownShield( Hero hero, Item item ){
		if (hero == null || item == null) return false;
		if (!isShieldThrow( hero, item )) return false;
		if (Random.Float() >= shieldReturnChance( hero )) return false;
		if (item.collect( hero.belongings.backpack )){
			GLog.p( Messages.get( StoneDirectionFuncs.class, "shield_returned" ) );
			//回收后手上没有武器则直接装备（不消耗回合）
			tryAutoEquipThrownShield( hero, item );
			return true;
		}
		return false;
	}

	/**
	 * 掷盾的「自动装备」：拾取/回收掷出的盾牌时，若英雄手上没有武器，则直接装备到主手（不消耗回合）。
	 * 仅对【斩将先锋 + 有即兴投掷 + 盾牌】生效，其余情况零副作用；诅咒盾牌不自动装备（避免锁手）。
	 * 不消耗回合的直接装备沿用模组既有做法（见 SpecialStoneUse.replaceWarriorInitialWeapon）。
	 */
	public static void tryAutoEquipThrownShield( Hero hero, Item item ){
		if (hero == null || item == null) return;
		if (!isShieldThrow( hero, item )) return;
		if (!(item instanceof KindOfWeapon)) return;
		//手上已有武器（含丢失背包时保留的）则不处理
		if (hero.belongings.weapon() != null) return;
		//诅咒盾牌不自动装备：装备后无法取下，交由玩家自行决定
		if (item.cursed && hero.buff( MagicImmune.class ) == null) return;

		item.detach( hero.belongings.backpack );
		hero.belongings.weapon = (KindOfWeapon) item;
		((KindOfWeapon) item).activate( hero );
		Talent.onItemEquipped( hero, item );
		Item.updateQuickslot();
		GLog.p( Messages.get( StoneDirectionFuncs.class, "shield_auto_equipped" ) );
	}

	/**
	 * 是否处于战斗状态：附近存在已发现英雄的敌人（Mob.HUNTING）；非 Mob 的敌对单位直接视为战斗中。
	 */
	public static boolean inCombat( Hero hero ){
		if (hero == null) return false;
		for (Char ch : Actor.chars()){
			if (ch == hero || !ch.isAlive()) continue;
			if (ch.alignment != Char.Alignment.ENEMY) continue;
			if (!(ch instanceof Mob) || ((Mob) ch).state == ((Mob) ch).HUNTING){
				return true;
			}
		}
		return false;
	}

	/**
	 * 蓄能减伤：每损失 5 点血蓄 1 层，下次受到的物理伤害按层数 -1/-2，随后消耗全部层数。
	 */
	public static int onHeroPhysicalDamage( Hero hero, int dmg, Object src ){
		if (hero == null || dmg <= 0) return dmg;
		if (!isWarriorSpearhead( hero ) || !hero.hasTalent( Talent.IRON_WILL )) return dmg;
		//仅物理伤害：来源类型在魔法减免集合中的即为魔法
		if (src == null || AntiMagic.RESISTS.contains( src.getClass() )) return dmg;

		Talent.WoundShieldTracker tracker = hero.buff( Talent.WoundShieldTracker.class );
		if (tracker == null || tracker.stacks <= 0) return dmg;

		int per = hero.pointsInTalent( Talent.IRON_WILL ) >= 2 ? 2 : 1;
		int reduce = tracker.consume() * per;
		if (reduce <= 0) return dmg;

		int result = Math.max( 0, dmg - reduce );
		if (result < dmg && hero.sprite != null){
			hero.sprite.showStatus( CharSprite.POSITIVE,
					Messages.get( StoneDirectionFuncs.class, "wound_shield_block" ) );
		}
		return result;
	}

	/** 记录英雄损失的血量，用于蓄能 */
	public static void onHeroHpLoss( Hero hero, int lostHp ){
		if (hero == null || lostHp <= 0) return;
		if (!isWarriorSpearhead( hero ) || !hero.hasTalent( Talent.IRON_WILL )) return;
		Talent.WoundShieldTracker tracker =
				Buff.affect( hero, Talent.WoundShieldTracker.class );
		tracker.addLoss( lostHp );
	}

	//======================================================================
	// 盗贼 · 方向A【忍者】
	//======================================================================

	/** 忍者：隐身期间不会触发陷阱（+1 / +2 均生效） */
	public static boolean ninjaTrapImmune( Hero hero ){
		return hero != null && isRogueNinja( hero )
				&& hero.hasTalent( Talent.PROTECTIVE_SHADOWS )
				&& hero.invisible > 0;
	}

	/** 忍者：隐身期间闪避所有攻击（仅 +2） */
	public static boolean ninjaDodgesAll( Hero hero ){
		return ninjaTrapImmune( hero )
				&& hero.pointsInTalent( Talent.PROTECTIVE_SHADOWS ) >= 2;
	}

	/** 使指定范围内的隐身敌人显型（盗贼直觉增强） */
	public static void revealInvisibleNearby( Hero hero, int range ){
		if (hero == null || Dungeon.level == null) return;
		for (Char ch : Actor.chars()){
			if (ch == hero || !ch.isAlive()) continue;
			if (ch.alignment != Char.Alignment.ENEMY) continue;
			if (ch.invisible <= 0) continue;
			if (Dungeon.level.distance( hero.pos, ch.pos ) <= range){
				Invisibility.dispel( ch );
			}
		}
	}

	//======================================================================
	// 盗贼 · 方向B【刺客】
	//======================================================================

	/** 刺客：破甲值（+1=1 / +2=2；目标生命低于 50% 时再额外 +1/+2） */
	public static int assassinArmorPierce( Hero hero, Char enemy ){
		if (hero == null || !isRogueAssassin( hero )) return 0;
		if (!hero.hasTalent( Talent.ROGUES_FORESIGHT )) return 0;
		int pts = hero.pointsInTalent( Talent.ROGUES_FORESIGHT );
		int pierce = pts;
		if (enemy != null && enemy.HP * 2 < enemy.HT){
			pierce += pts;
		}
		return pierce;
	}

	/** 突刺：是否处于「武装」状态（投掷命中敌人后挂载） */
	public static boolean isShadowStrikeArmed( Hero hero ){
		return hero != null && hero.buff( Talent.ShadowStrikeTracker.class ) != null;
	}

	/** 突刺：武装状态下的攻击距离加成（+1 / +2） */
	public static int shadowStrikeReachBonus( Hero hero ){
		if (hero == null || !isRogueAssassin( hero )) return 0;
		if (!isShadowStrikeArmed( hero )) return 0;
		return hero.pointsInTalent( Talent.PROTECTIVE_SHADOWS ) >= 2 ? 2 : 1;
	}

	/** 突刺：投掷武器命中敌人后进入武装状态 */
	public static void onHeroThrownHit( Hero hero ){
		if (hero == null || !isRogueAssassin( hero )) return;
		if (!hero.hasTalent( Talent.PROTECTIVE_SHADOWS )) return;
		Buff.affect( hero, Talent.ShadowStrikeTracker.class );
	}

	/**
	 * 突刺结算（由 Hero.onAttackComplete 在攻击后调用）：
	 * 解除武装；命中则位移到敌人身旁；若本次为伏击则眩晕 1 回合。
	 */
	public static void resolveShadowStrike( Hero hero, Char target, boolean hit, boolean ambush ){
		if (hero == null) return;
		Buff.detach( hero, Talent.ShadowStrikeTracker.class );
		if (!hit || target == null) return;

		if (ambush){
			Buff.affect( target, Paralysis.class, 1f );
			if (target.sprite != null){
				target.sprite.showStatus( CharSprite.NEGATIVE,
						Messages.get( StoneDirectionFuncs.class, "shadow_strike_stun" ) );
			}
		}

		int cell = nearestFreeCellAdjacent( hero, target );
		if (cell != hero.pos){
			//传奇天赋：大地苏醒（暗影突袭位移到敌人身旁属于位移）
			EarthWakeTracker.onHeroDisplaced( hero.pos, cell );
			hero.pos = cell;
			Dungeon.level.occupyCell( hero );
			Dungeon.observe();
			GameScene.updateFog();
			hero.sprite.place( hero.pos );
		}
	}

	/** 取目标 8 邻格中离英雄最近的空格（无可选时返回英雄当前位置） */
	private static int nearestFreeCellAdjacent( Hero hero, Char target ){
		int best = hero.pos;
		int bestD = Integer.MAX_VALUE;
		for (int n : PathFinder.NEIGHBOURS8){
			int c = target.pos + n;
			if (c < 0 || c >= Dungeon.level.length()) continue;
			if (!Dungeon.level.passable[c]) continue;
			if (Actor.findChar( c ) != null) continue;
			if (c == hero.pos) continue;
			int d = Dungeon.level.distance( hero.pos, c );
			if (d < bestD){
				bestD = d;
				best = c;
			}
		}
		return best;
	}

	//======================================================================
	// 进入新楼层
	//======================================================================

	/** 进入新楼层：挂载盗贼直觉增强；+2 时揭示全图隐藏陷阱 */
	public static void onLevelEnter( Hero hero ){
		if (hero == null || Dungeon.level == null) return;
		if (!isRogueNinja( hero ) || !hero.hasTalent( Talent.ROGUES_FORESIGHT )) return;

		Buff.affect( hero, Talent.RoguesForesightTracker.class );

		if (hero.pointsInTalent( Talent.ROGUES_FORESIGHT ) >= 2){
			boolean any = false;
			for (int i = 0; i < Dungeon.level.length(); i++){
				if (Dungeon.level.map[i] == Terrain.SECRET_TRAP){
					Dungeon.level.discover( i );
					any = true;
				}
			}
			if (any){
				GLog.p( Messages.get( StoneDirectionFuncs.class, "traps_revealed" ) );
			}
		}
	}

	//======================================================================
	// 通用
	//======================================================================

	/** 是否为盾牌类物品 */
	public static boolean isShield( Item item ){
		if (item == null) return false;
		return item instanceof TrueShield
				|| item instanceof RoundShield
				|| item instanceof CrystalShield
				|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SmallWoodenShield;
	}

	//======================================================================
	// 掷盾投掷副本
	//======================================================================

	/**
	 * 掷盾的投掷副本：仅用于触发一次投掷攻击（spawnedForEffect，不落地、不进背包、不耗耐久）。
	 * 等级/附魔/打磨与盾牌本体一致，伤害直接复用盾牌自身的近战面板（与铁三叉戟投掷同款做法）。
	 */
	public static class ThrownShield extends MissileWeapon {

		public Weapon shield;

		{
			spawnedForEffect = true;
			stackable = false;
			levelKnown = true;
			cursedKnown = true;
		}

		public ThrownShield(){
			this( null );
		}

		public ThrownShield( Weapon shield ){
			this.shield = shield;
			if (shield != null){
				image = shield.image;
				level( shield.level() );
				enchantment = shield.enchantment;
				masteryPotionBonus = shield.masteryPotionBonus;
			}
		}

		@Override
		public int defaultQuantity(){
			return 1;
		}

		@Override
		public int STRReq( int lvl ){
			return shield != null ? shield.STRReq( lvl ) : super.STRReq( lvl );
		}

		//投掷伤害与盾牌近战面板完全一致（含等级成长、力量加成与附魔）
		@Override
		public int damageRoll( Char owner ){
			return shield != null ? shield.damageRoll( owner ) : super.damageRoll( owner );
		}

		@Override
		public String name(){
			return shield != null ? shield.name() : super.name();
		}

		@Override
		public Item random(){
			return this;
		}
	}
}