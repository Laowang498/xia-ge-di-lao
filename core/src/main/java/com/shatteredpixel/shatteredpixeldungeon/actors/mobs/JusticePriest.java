/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DelayedHealBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GuardBlessBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HolyShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.JusticeHeroSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

/**
 * 天狗剧情：正义小队·牧师。
 * HP125/攻3~14/防1~7/命中15/闪避10。
 * 被动：攻击命中敌人时自身恢复1点血。
 * 技能1（圣盾）：血量最低友军获得20点神圣护盾（2回合宽限后每回合-2）；冷却8/初始3。
 * 技能2（圣光）：血量最低2名友军即时恢复10+5%已损，全部友军1回合后再恢复5+15%已损；冷却12/初始12。
 * 技能3（净化）：5范围内友军（不含自身）有负面效果→净化其一个负面效果并恢复20点血量；冷却20/初始15。
 * 防御周期：每10回合提示，下回合行动改为给所有友军防御+1（上下限+1），可叠至+5永久持续。
 * 友军 = 存活正义小队成员+骷髅（含自己，不含天狗/玩家）。
 */
public class JusticePriest extends JusticeSquadMob
		implements com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.SkillCaster {

	/** 防御祝福周期：每10回合一次 */
	private static final int ARMOR_PERIOD = 10;
	/** 距下次防御祝福的剩余回合 */
	private int armorCountdown = ARMOR_PERIOD;
	/** 已达周期、下回合行动改为施放防御祝福 */
	private boolean armorPending = false;

	private static final String ARMOR_COUNTDOWN = "armor_countdown";
	private static final String ARMOR_PENDING = "armor_pending";

	/** 技能3（净化）独立冷却（初始15） */
	private int skill3Cooldown = 15;

	private static final String SKILL3_COOLDOWN = "skill3_cooldown";

	{
		spriteClass = JusticePriestSprite.class;  //原版玩家牧师职业造型

		HP = HT = 125;
		defenseSkill = 10;  //闪避

		skillCooldown = 3;    //技能1（圣盾）初始冷却
		skill2Cooldown = 12;  //技能2（圣光）初始冷却
	}

	/** 技能2（圣光）独立冷却 */
	private int skill2Cooldown = 12;

	private static final String SKILL2_COOLDOWN = "skill2_cooldown";

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 3, 14 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 15;  //命中
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 1, 7 );  //防御
	}

	//*************************** 三冷却框架 ***************************

	@Override
	protected boolean act() {
		//沉默（2026-12-01）：圣盾/圣光/净化/防御祝福属于主动技能；冷却停表，待释放的防御祝福作废
		boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this);
		if (silenced) {
			armorPending = false;
		} else {
			if (skill2Cooldown > 0) skill2Cooldown--;
			if (skill3Cooldown > 0) skill3Cooldown--;
		}

		//防御祝福周期：倒计时到0 → 提示回合（占整回合），下回合行动改为释放
		if (!silenced && !armorPending && --armorCountdown <= 0) {
			armorPending = true;
			armorCountdown = ARMOR_PERIOD;
			if (sprite != null) {
				sprite.showStatus( CharSprite.WARNING, "防御肃立" );
				sprite.operate( pos );
			}
			Sample.INSTANCE.play( Assets.Sounds.ALERT );
			spend( TICK );
			return true;
		}

		return super.act();  //基类递减skill1
	}

	/** 被动：攻击命中敌人时自身恢复1点血 */
	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );
		if (enemy.isAlive() && HP < HT) {
			HP++;
			if (sprite != null) {
				sprite.showStatus( CharSprite.POSITIVE, "+1" );
			}
		}
		return damage;
	}

	@Override
	protected int skillMaxCooldown() {
		return 8;
	}

	protected int skill2MaxCooldown() {
		return 12;
	}

	protected boolean skill2Ready() {
		return skill2Cooldown <= 0;
	}

	protected boolean useSkill2() {
		doSkill2();
		skill2Cooldown = skill2MaxCooldown();
		spend( TICK );
		return true;
	}

	protected int skill3MaxCooldown() {
		return 20;
	}

	protected boolean skill3Ready() {
		return skill3Cooldown <= 0;
	}

	protected boolean useSkill3() {
		doSkill3();
		skill3Cooldown = skill3MaxCooldown();
		spend( TICK );
		return true;
	}

	/** 5范围内是否存在带负面效果的友军（技能3触发前提，不含自身） */
	private boolean hasPurifyTarget() {
		for (Char a : liveAlliesInRange5()) {
			if (a != this && hasNegativeBuff( a )) return true;
		}
		return false;
	}

	/** 是否存在任一负面效果 */
	private boolean hasNegativeBuff( Char c ) {
		for (Buff b : c.buffs()) {
			if (b.type == Buff.buffType.NEGATIVE) return true;
		}
		return false;
	}

	/** 防御祝福：给所有友军1点防御（持续2回合），占整回合（下次行动触发） */
	protected boolean useArmorBless() {
		doArmorBless();
		armorPending = false;
		spend( TICK );
		return true;
	}

	//*************************** 技能实现 ***************************

	@Override
	protected void doSkill() {
		ArrayList<Char> allies = liveAllies();
		if (allies.isEmpty()) return;

		//血量最低友军（HP绝对值最小）
		Char lowest = allies.get(0);
		for (Char a : allies) {
			if (a.HP < lowest.HP) lowest = a;
		}

		HolyShieldBuff shield = Buff.affect( lowest, HolyShieldBuff.class );
		shield.setShield( 20 );
		if (lowest.sprite != null) {
			lowest.sprite.emitter().start( Speck.factory( Speck.LIGHT ), 0.4f, 4 );
		}
		sprite.showStatus( CharSprite.WARNING, "圣盾庇护" );
		sprite.operate( pos );
	}

	protected void doSkill2() {
		ArrayList<Char> allies = liveAllies();

		//血量最低2名友军即时恢复：10 + 5%已损生命
		Collections.sort( allies, new Comparator<Char>() {
			@Override
			public int compare(Char a, Char b) {
				return a.HP - b.HP;
			}
		} );
		int healCount = Math.min( 2, allies.size() );
		for (int i = 0; i < healCount; i++) {
			Char a = allies.get(i);
			if (a.HP < a.HT) {
				int heal = 10 + Math.round( (a.HT - a.HP) * 0.05f );
				a.HP = Math.min( a.HT, a.HP + heal );
				if (a.sprite != null) {
					a.sprite.showStatus( CharSprite.POSITIVE, "+" + heal );
					a.sprite.emitter().start( Speck.factory( Speck.HEALING ), 0.4f, 4 );
				}
			}
		}

		//全部友军挂延迟治疗（1回合后恢复：5 + 15%已损，按施放时刻快照）
		for (Char a : allies) {
			int delayed = 5 + Math.round( (a.HT - a.HP) * 0.15f );
			DelayedHealBuff buff = Buff.affect( a, DelayedHealBuff.class, 1f );
			buff.setAmount( delayed );
		}
		if (sprite != null) {
			sprite.showStatus( CharSprite.WARNING, "圣光治疗" );
			sprite.operate( pos );
		}
	}

	/** 防御祝福本体：所有友军防御+1（上下限+1），可叠至+5、永久持续 */
	protected void doArmorBless() {
		ArrayList<Char> allies = liveAllies();
		for (Char a : allies) {
			GuardBlessBuff bless = a.buff( GuardBlessBuff.class );
			if (bless != null) {
				bless.stack();
			} else {
				Buff.affect( a, GuardBlessBuff.class );
			}
			if (a.sprite != null) {
				a.sprite.showStatus( CharSprite.POSITIVE, "+1 防" );
				a.sprite.emitter().start( Speck.factory( Speck.LIGHT ), 0.3f, 3 );
			}
		}
		if (sprite != null) {
			sprite.showStatus( CharSprite.WARNING, "防御祝福" );
			sprite.operate( pos );
		}
		Sample.INSTANCE.play( Assets.Sounds.PUFF );
	}

	/** 技能3（净化）：5范围友军（不含自身）有负面效果→净化其一个负面效果并恢复20点血量 */
	protected void doSkill3() {
		//选血量最低且带负面效果的友军
		Char target = null;
		int lowest = Integer.MAX_VALUE;
		for (Char a : liveAlliesInRange5()) {
			if (a == this) continue;                       //不含自身
			if (!hasNegativeBuff( a )) continue;
			if (a.HP < lowest) {
				lowest = a.HP;
				target = a;
			}
		}
		if (target == null) return;  //无目标不施放（Hunting 已避免进入，双保险）

		//净化一个负面效果（取首个负面buff）
		for (Buff b : target.buffs()) {
			if (b.type == Buff.buffType.NEGATIVE) {
				b.detach();
				break;
			}
		}

		//恢复20点血量
		int heal = Math.min( 20, target.HT - target.HP );
		target.HP += heal;
		if (target.sprite != null) {
			target.sprite.showStatus( CharSprite.POSITIVE, "+" + heal );
			target.sprite.emitter().start( Speck.factory( Speck.HEALING ), 0.4f, 4 );
		}
		if (sprite != null) {
			sprite.showStatus( CharSprite.WARNING, "净化" );
			sprite.operate( pos );
		}
		Sample.INSTANCE.play( Assets.Sounds.PUFF );
	}

	/** 5范围友军 = 存活正义小队成员 + 骷髅（含自己） */
	private ArrayList<Char> liveAlliesInRange5() {
		ArrayList<Char> result = new ArrayList<>();
		for (Mob m : Dungeon.level.mobs) {
			if (m.isAlive() && (m instanceof JusticeSquadMob || m instanceof StorySkeleton)
					&& Dungeon.level.distance( pos, m.pos ) <= 5) {
				result.add( m );
			}
		}
		return result;
	}

	/** 友军 = 存活正义小队成员 + 骷髅（含自己，不含天狗/玩家） */
	private ArrayList<Char> liveAllies() {
		ArrayList<Char> result = new ArrayList<>();
		for (Mob m : Dungeon.level.mobs) {
			if (m.isAlive() && (m instanceof JusticeSquadMob || m instanceof StorySkeleton)) {
				result.add( m );
			}
		}
		return result;
	}

	@Override
	public void interruptChargingSkill() {
		//沉默瞬间：作废已提示、尚未释放的防御祝福（周期计时保留在原处，不重置）
		armorPending = false;
	}

	//技能介入：防御祝福待释放最优先；否则HUNTING敌人在视野：技能1(圣盾)→技能3(净化)→技能2(圣光)
	public class Hunting extends Mob.Hunting {

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			//沉默（2026-12-01）：沉默期间不放主动技能，只剩普攻/移动
			boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced( JusticePriest.this );
			if (armorPending && !silenced) {
				return useArmorBless();
			}
			if (enemyInFOV && enemy != null && !silenced) {
				if (skillReady()) {
					return useSkill();
				}
				if (skill3Ready() && hasPurifyTarget()) {
					return useSkill3();
				}
				if (skill2Ready()) {
					return useSkill2();
				}
			}
			return super.act( enemyInFOV, justAlerted );
		}
	}

	{
		HUNTING = new Hunting();
	}

	//*************************** 持久化 ***************************

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put( SKILL2_COOLDOWN, skill2Cooldown );
		bundle.put( SKILL3_COOLDOWN, skill3Cooldown );
		bundle.put( ARMOR_COUNTDOWN, armorCountdown );
		bundle.put( ARMOR_PENDING, armorPending );
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains( SKILL2_COOLDOWN )) {
			skill2Cooldown = bundle.getInt( SKILL2_COOLDOWN );
		}
		if (bundle.contains( SKILL3_COOLDOWN )) {
			skill3Cooldown = bundle.getInt( SKILL3_COOLDOWN );
		}
		if (bundle.contains( ARMOR_COUNTDOWN )) {
			armorCountdown = bundle.getInt( ARMOR_COUNTDOWN );
		}
		if (bundle.contains( ARMOR_PENDING )) {
			armorPending = bundle.getBoolean( ARMOR_PENDING );
		}
	}

	//*************************** 文案 ***************************

	@Override
	protected String storyDescription() {
		return "正义小队的牧师，自称肩负着净化邪教徒的神圣使命。"
				+ "她双手捧着圣典，低声吟诵的祷词里满是对狂热信徒的憎恶——"
				+ "在她眼中，那个救助了天狗的家伙与邪教徒别无二致，"
				+ "唯有圣光与利刃才能洗清这座监狱的罪孽。\n\n"
				+ "她擅长_圣盾_与_圣光_：为血量最低的同伴献上神圣护盾，"
				+ "或以圣光治疗伤势最重的两名同伴，并让全队沐浴在延迟愈合的辉光中。"
				+ "她的每次命中都会汲取敌人的生命力修复自身，"
				+ "每隔十回合还会为全体同伴布下_防御祝福_。";
	}

	@Override
	public String name() {
		return "正义小队·牧师";
	}

	//原版玩家牧师职业造型（JusticeHeroSprite 基类）
	public static class JusticePriestSprite extends JusticeHeroSprite {

		public JusticePriestSprite() {
			super( Assets.Sprites.CLERIC );
		}
	}
}
