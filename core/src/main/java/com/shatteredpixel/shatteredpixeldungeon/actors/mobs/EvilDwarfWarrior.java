/*
 * 繁花/战火世界（17~19层）新基础怪：邪恶矮人战士（EvilDwarfWarrior）。
 * 属性：HP85 / 攻12~25 / 防7~25 / 命中32 / 闪避20 / 经验11。
 * 特性1 持盾：盾牌血量 200。近战 100% 完全格挡（伤害全额扣盾血）；
 *   远程投掷物只受 20% 伤害作用于盾牌（含投掷物附带的附加伤害）。
 *   保留规则：未索敌不格挡；真实伤害（独立 damage 调用）穿透；魔法飞弹/法杖远程不格挡；碎盾后永久失效。
 * 特性2 碎盾狂暴：盾碎后 4 回合内——攻速翻倍（攻击间隔×0.5）、移速翻倍（移动只耗半回合）、
 *   吸血 50%（按造成的实际伤害）、并获得 15 点护盾（ArmorShieldBuff，持续 4 回合）。
 *   狂暴期间获得「冻伤(Chill)」或「冻结(Frost)」→ 狂暴立刻结束（护盾保留其自身 4 回合时限）。
 * 掉落：6% 随机 3~4 阶武器；10% 狂暴药水（本局首次击杀 50%，走 LimitedDrops）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArmorShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfBerserk;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.EvilDwarfWarriorSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class EvilDwarfWarrior extends Mob {

	{
		spriteClass = EvilDwarfWarriorSprite.class;

		HP = HT = 85;
		EXP = 11;
		maxLvl = 24; //与同层段（16~19）兄弟单位一致（巨剑守卫24 / 黑暗机器人22）

		//掉落完全自管
		loot = null;
		lootChance = 0f;
	}

	//盾牌血量池（近战全额扣 / 远程仅 20% 扣）
	private final ShieldPool shield = new ShieldPool( 200 );

	/** 怪物词条·盾牌增幅：暴露盾池供放大。 */
	@Override
	public ShieldPool shieldPool(){ return shield; }
	//碎盾特效是否已播放（避免重复播）
	private boolean shatterFx = false;
	//狂暴剩余回合（>0 即处于碎盾狂暴；自身管理，随存档）
	private float frenzyTurns = 0f;

	public static final int SHIELD_HP = 200;
	public static final int FRENZY_TURNS = 4;
	public static final int FRENZY_SHIELD = 15;
	public static final float FRENZY_LIFESTEAL = 0.5f;

	/** 棋局盾牌血量随星级成长：1★50 / 2★100 / 3★160。 */
	public static int chessShieldHp( int star ) {
		return star >= 3 ? 160 : star == 2 ? 100 : 50;
	}

	@Override
	public void makeChessUnit( com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit ) {
		super.makeChessUnit( unit );
		if (unit != null) {
			shield.resetMax( chessShieldHp( unit.star ) );
			shatterFx = false;
			frenzyTurns = 0f;
		}
	}

	public boolean shieldBroken() {
		return shield.broken();
	}

	public boolean frenzied() {
		return frenzyTurns > 0f;
	}

	// ---------------- 属性 ----------------

	@Override
	public int damageRoll() {
		if (chessUnit != null) {
			return Random.NormalIntRange( chessUnit.attackMin, chessUnit.attackMax );
		}
		return Random.NormalIntRange( 12, 25 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 32;
	}

	@Override
	public int defenseSkill( Char enemy ) {
		return 20;
	}

	@Override
	public int drRoll() {
		if (chessUnit != null) {
			return super.drRoll();
		}
		return super.drRoll() + Random.NormalIntRange( 7, 25 );
	}

	//狂暴：攻速翻倍（攻击间隔减半）
	@Override
	public float attackDelay() {
		float delay = super.attackDelay();
		return frenzied() ? delay * 0.5f : delay;
	}

	//狂暴：移速翻倍（本次移动只消耗半回合）
	@Override
	public void move( int step, boolean travelling ) {
		super.move( step, travelling );
		if (frenzied()) {
			spend( -TICK / 2f );
		}
	}

	//狂暴：吸血 50%（按造成的实际生命损失）
	@Override
	public boolean attack( Char enemy, float dmgMulti, float dmgBonus, float accMulti ) {
		int hpBefore = enemy.HP;
		boolean connected = super.attack( enemy, dmgMulti, dmgBonus, accMulti );
		if (connected && frenzied() && enemy.isAlive()) {
			int dealt = Math.max( 0, hpBefore - enemy.HP );
			if (dealt > 0 && HP < HT) {
				int heal = Math.min( HT - HP, Math.round( dealt * FRENZY_LIFESTEAL ) );
				if (heal > 0) {
					if (chessUnit != null) {
						heal( heal );
					} else {
						HP += heal;
						if (sprite != null) {
							sprite.showStatus( CharSprite.POSITIVE, "+" + heal );
						}
					}
				}
			}
		}
		return connected;
	}

	// ---------------- 盾牌格挡 ----------------

	//远程格挡入口：仅拦截投掷武器/箭（MissileWeapon），魔法类飞弹不格挡；只受 20% 伤害作用于盾牌
	@Override
	public void damage( int dmg, Object src ) {
		if (tryBlockRanged( src, dmg )) return;
		super.damage( dmg, src );
	}

	//近战格挡：defenseProc 仅由 Char.attack()（近战/投掷流程）调用；真实伤害为独立 damage() 调用天然穿透
	@Override
	public int defenseProc( Char attacker, int damage ) {
		//远程投掷走 damage() 的 tryBlockRanged（远程仅20%扣盾），此处排除，避免被当近战格挡
		boolean alert = enemySeen || (chessUnit != null && dueling);
		if (!ShieldPool.isRangedPhysicalHit( attacker )
				&& !shield.broken() && alert && damage > 0) {
			shield.absorbMelee( damage, attacker );
			if (sprite != null) {
				sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "def_verb" ) );
			}
			if (Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
				Sample.INSTANCE.play( Assets.Sounds.BONES, 0.8f, 0.9f );
			}
			checkShatter();
			return 0;
		}
		return super.defenseProc( attacker, damage );
	}

	/** 远程格挡：20% 扣盾血，80% 被盾牌抗掉；@return true 表示本次伤害完全由盾牌承受 */
	public boolean tryBlockRanged( Object src, int dmg ) {
		boolean alert = enemySeen || (chessUnit != null && dueling);
		if (shield.broken() || !alert || dmg <= 0) return false;
		if (!ShieldPool.isRangedPhysicalHit( src )) return false;

		MissileWeapon missile = ShieldPool.rangedMissile( src );
		//竹矛：固有穿透的投掷物无视盾牌完全格挡（同词条穿透口径，2026-11-03）
		if (missile instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BambooSpear){
			return false;
		}

		//开天双刃巨斧：无视投掷物削减——先对盾固定200点；盾存活则本次伤害全额扣盾，盾碎则本次伤害落本体
		if (missile instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SkySplitterAxe){
			boolean shieldAlive = shield.applyFlatShieldDamage(
					com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SkySplitterAxe.FLAT_SHIELD_DAMAGE );
			if (sprite != null) {
				sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "def_verb" ) );
			}
			if (Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
				Sample.INSTANCE.play( Assets.Sounds.BONES, 0.8f, 0.9f );
			}
			checkShatter();
			if (shieldAlive){
				shield.absorbMelee( dmg, src );
				if (sprite != null) {
					sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "def_verb" ) );
				}
				if (Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
					Sample.INSTANCE.play( Assets.Sounds.BONES, 0.8f, 0.9f );
				}
				checkShatter();
				return true;
			}
			return false;
		}

		shield.absorbRanged( dmg, missile );

		if (sprite != null) {
			sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "def_verb" ) );
		}
		if (Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
			Sample.INSTANCE.play( Assets.Sounds.BONES, 0.8f, 0.9f );
		}
		checkShatter();
		return true;
	}

	/** 碎盾判定 + 进入狂暴 */
	private void checkShatter() {
		if (!shield.broken() || shatterFx) return;
		shatterFx = true;

		if (sprite != null) {
			sprite.showStatus( CharSprite.WARNING, Messages.get( this, "shield_break" ) );
			if (sprite instanceof EvilDwarfWarriorSprite) {
				((EvilDwarfWarriorSprite) sprite).breakShield();
			}
		}
		if (Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
			GLog.w( Messages.get( this, "shield_break_log" ) );
		}

		//碎盾狂暴：4 回合 + 15 点护盾（4 回合）
		frenzyTurns = FRENZY_TURNS;
		ArmorShieldBuff sb = Buff.affect( this, ArmorShieldBuff.class );
		sb.setBlock( FRENZY_SHIELD, false, FRENZY_TURNS );
	}

	// ---------------- 狂暴计时（被冰克制） ----------------

	@Override
	protected boolean act() {
		if (frenzyTurns > 0f) {
			//被冰冻/冻伤 → 狂暴立刻结束
			if (buff( Chill.class ) != null || buff( Frost.class ) != null) {
				frenzyTurns = 0f;
				if (sprite != null) {
					sprite.showStatus( CharSprite.NEGATIVE, Messages.get( this, "frenzy_end" ) );
				}
			} else {
				frenzyTurns -= 1f;
				if (frenzyTurns <= 0f) {
					frenzyTurns = 0f;
				}
			}
		}
		return super.act();
	}

	// ---------------- 掉落 ----------------

	@Override
	public void rollToDropLoot() {
		if (Dungeon.hero.lvl > maxLvl + 2) return;

		super.rollToDropLoot();

		MasterThievesArmband.StolenTracker stolen = buff( MasterThievesArmband.StolenTracker.class );
		if (stolen != null && stolen.itemWasStolen()) return;

		//6% 随机 3~4 阶近战武器
		if (Random.Float() < 0.06f) {
			dropTierWeapon();
		}
		//狂暴药水：本局首次击杀 50%，之后 10%
		boolean first = Dungeon.LimitedDrops.EVIL_DWARF_BERSERK.count == 0;
		float chance = first ? 0.50f : 0.10f;
		if (Random.Float() < chance) {
			Dungeon.LimitedDrops.EVIL_DWARF_BERSERK.count = 1;
			Dungeon.level.drop( new PotionOfBerserk(), pos ).sprite.drop();
		} else if (first) {
			//首杀未触发也消耗首杀标记（保持"首次击杀 50%"的一次性口径）
			Dungeon.LimitedDrops.EVIL_DWARF_BERSERK.count = 1;
		}
	}

	/** 随机 3~4 阶近战武器（WEP_T3/T4 池，重 roll 排除投掷物） */
	private void dropTierWeapon() {
		for (int i = 0; i < 100; i++) {
			Item item = Generator.random( Random.Float() < 0.5f
					? Generator.Category.WEP_T3
					: Generator.Category.WEP_T4 );
			if (item instanceof MeleeWeapon) {
				Dungeon.level.drop( item, pos ).sprite.drop();
				return;
			}
		}
		//兜底：按 3 阶常规掉落
		Dungeon.level.drop( Generator.randomWeapon( 2 ), pos ).sprite.drop();
	}

	// ---------------- 存档 ----------------

	private static final String FRENZY_TURNS_KEY = "frenzy_turns";
	private static final String SHATTER_FX = "shatter_fx";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( FRENZY_TURNS_KEY, frenzyTurns );
		bundle.put( SHATTER_FX, shatterFx );
		shield.store( bundle );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		frenzyTurns = bundle.getFloat( FRENZY_TURNS_KEY );
		shatterFx = bundle.getBoolean( SHATTER_FX );
		if (bundle.contains( "shield_hp" )) {
			shield.restore( bundle );
		} else {
			//旧档不存在此怪，无需迁移；防御性初始化
			shield.restoreLegacy( 0, SHIELD_HP, false );
		}
	}
}
