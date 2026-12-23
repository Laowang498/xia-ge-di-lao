/*
 * 伤害统计（2026-11-21）
 * 战斗钩子门面：只读取生命/护盾/名字快照，绝不修改伤害、随机数或战斗流程。
 * 所有入口 try/catch；异常只记录一次并停用统计，避免影响战斗。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.ledger;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

public final class DamageStats {

	private DamageStats(){}

	private static boolean broken = false;
	private static boolean warned = false;

	private static int nextSerial = 1;

	/** Local to one attack, not a globally shared "last roll". */
	public static HitTrace start(Char attacker, Char defender) {
		if (broken || Dungeon.hero == null || attacker == null || defender == null
				|| attacker == defender || (attacker != Dungeon.hero && defender != Dungeon.hero)) return null;
		return new HitTrace();
	}

	private static void observe(HitTrace t, Char other) {
		if (other == null) return;
		t.name = text(other.name());
		if (other.sprite != null) {
			t.portrait = other.sprite.ledgerSheet();
			if (t.portrait != null) t.crop = other.sprite.ledgerCrop();
		}
	}

	private static void attach(HitRecord r, HitTrace t) {
		if (t == null) return;
		r.trace = t;
		r.rolled = t.rolled;
		r.portrait = t.portrait;
		r.crop = t.crop;
		if (t.name != null) r.name = t.name;
	}

	/** A regular attack keeps its trace on the stack until the main damage
	 * packet. A projectile may instead call hit() and then damage() directly. */
	public static void onHitRoll(Char attacker, Char defender, boolean hit, HitTrace t, boolean standalone) {
		if (t == null || broken || Dungeon.hero == null) return;
		try {
			t.rolled = true;
			boolean dealt = attacker == Dungeon.hero;
			if (!dealt && defender == Dungeon.hero) Dungeon.hero.pendingLedgerHit = null;
			if (!dealt || !hit) observe(t, dealt ? defender : attacker);
			if (hit) {
				if (!dealt && standalone) pending(attacker, t);
				return;
			}
			HitRecord r = base(dealt, HitRecord.BLOW, HitRecord.MISS, defender.HP, defender.HP,
					defender.shielding(), defender.shielding(), defender.HT);
			r.icon = dealt ? FloatingText.PHYS_DMG : iconFor(attacker);
			attach(r, t);
			add(r);
		} catch (RuntimeException e) { fail(e); }
	}

	public static void pending(Char attacker, HitTrace t) {
		if (t == null || Dungeon.hero == null) return;
		try {
			if (t.name == null) observe(t, attacker);
			t.at = Actor.now();
			t.source = System.identityHashCode(attacker);
			Dungeon.hero.pendingLedgerHit = t;
		} catch (RuntimeException e) { fail(e); }
	}

	public static HitTrace takeIncoming(Hero defender, Object src) {
		HitTrace t = defender.pendingLedgerHit;
		defender.pendingLedgerHit = null;
		if (t == null || defender != Dungeon.hero || src instanceof Buff || t.at != Actor.now()) return null;
		// A ranged attack's marker (beam, bolt, etc.) is not necessarily the mob.
		Object owner = src instanceof Char ? src : defender.lastHitAttacker;
		return owner != null && t.source == System.identityHashCode(owner) ? t : null;
	}

	public static void onHeroBlow(Char enemy, boolean crit, int hpBefore, int hpAfter,
			int shieldBefore, int shieldAfter, HitTrace t) {
		if (broken || Dungeon.hero == null || enemy == null || enemy == Dungeon.hero) return;
		try {
			HitRecord r = base(true, HitRecord.BLOW, HitRecord.HIT, hpBefore, hpAfter,
					shieldBefore, shieldAfter, enemy.HT);
			r.crit = crit;
			r.kill = !enemy.isAlive();
			if (t != null) observe(t, enemy);
			else r.name = text(enemy.name());
			attach(r, t);
			r.icon = heroBlowIcon();
			add(r);
		} catch (RuntimeException e) { fail(e); }
	}

	/** incoming is the packet at the boundary of super.damage, not a fresh armor roll. */
	public static void onHeroDamaged(Object src, int incoming, int hpBefore, int hpAfter, int hpMax,
			int shieldBefore, int shieldAfter, int effective, HitTrace t) {
		if (broken || Dungeon.hero == null) return;
		try {
			boolean dot = src instanceof Buff;
			boolean rolled = t != null && t.rolled;
			int kind = dot ? HitRecord.DOT : (rolled ? HitRecord.BLOW : HitRecord.DIRECT);
			int amount = Math.max(0, effective);
			if (!dot && !rolled && amount <= 0) return;
			HitRecord r = base(false, kind, HitRecord.HIT, hpBefore, hpAfter,
					shieldBefore, shieldAfter, hpMax);
			if (t == null && src instanceof Char) {
				t = new HitTrace();
				observe(t, (Char) src);
			}
			if (t == null || t.name == null) r.name = nameOf(src);
			attach(r, t);
			r.crit = t != null && t.crit;
			r.icon = iconFor(src);
			r.srcClass = src != null ? src.getClass().getName() : null;
			r.kill = hpAfter <= 0;
			r.armorCut = dot ? 0 : Math.max(0, incoming - amount);
			if (dot && Dungeon.hero.damageLog.mergeNewestDot(r)) return;
			add(r);
		} catch (RuntimeException e) { fail(e); }
	}

	private static HitRecord base( boolean dealt, int kind, int outcome, int hpBefore, int hpAfter,
			int shieldBefore, int shieldAfter, int hpMax ){
		HitRecord r = new HitRecord();
		r.dealt = dealt;
		r.kind = kind;
		r.outcome = outcome;
		r.serial = nextSerial++;
		r.turn = (int)Actor.now();
		r.depth = Dungeon.depth;
		r.hpBefore = hpBefore;
		r.hpAfter = hpAfter;
		r.hpMax = Math.max( 1, hpMax );
		r.shieldBefore = shieldBefore;
		r.shieldAfter = shieldAfter;
		r.amount = Math.max( 0, (hpBefore + shieldBefore) - (hpAfter + shieldAfter) );
		return r;
	}

	private static void add( HitRecord r ){
		if (Dungeon.hero != null && Dungeon.hero.damageLog != null){
			Dungeon.hero.damageLog.add( r );
		}
	}

	private static String nameOf( Object src ){
		if (src == null){
			return "?";
		}
		if (src instanceof Char){
			return text( ((Char)src).name() );
		}
		if (src instanceof Buff){
			return text( ((Buff)src).name() );
		}
		if (src instanceof String){
			return (String)src;
		}
		try {
			String s = Messages.get( src.getClass(), "name" );
			if (s != null && !s.isEmpty() && !Messages.NO_TEXT_FOUND.equals( s )){
				return text( s );
			}
		} catch (RuntimeException ignored){
			// 无本地化文本时退回类名
		}
		return src.getClass().getSimpleName();
	}

	private static String text( String s ){
		return s == null ? "?" : Messages.titleCase( s );
	}

	private static int iconFor( Object src ){
		if (src == null){
			return FloatingText.HIT_ARM;
		}
		String cn = src.getClass().getSimpleName().toLowerCase( java.util.Locale.ENGLISH );
		if (cn.contains( "poison" )){
			return FloatingText.POISON;
		}
		if (cn.contains( "burn" )){
			return FloatingText.BURNING;
		}
		if (cn.contains( "bleed" )){
			return FloatingText.BLEEDING;
		}
		if (cn.contains( "ooze" )){
			return FloatingText.OOZE;
		}
		if (cn.contains( "corros" ) || cn.contains( "acid" )){
			return FloatingText.CORROSION;
		}
		if (cn.contains( "frost" ) || cn.contains( "chill" )){
			return FloatingText.FROST;
		}
		if (cn.contains( "hunger" )){
			return FloatingText.HUNGER;
		}
		if (cn.contains( "shock" ) || cn.contains( "electric" )){
			return FloatingText.SHOCKING;
		}
		if (cn.contains( "toxic" )){
			return FloatingText.TOXIC;
		}
		if (cn.contains( "corrupt" )){
			return FloatingText.CORRUPTION;
		}
		//扩展伤害类型（2026-11-22）：与 Char.damage 的飘字图标口径对齐
		if (cn.contains( "fire" ) || cn.contains( "flame" ) || cn.contains( "blaze" )){
			return FloatingText.BURNING;
		}
		if (cn.contains( "defered" ) || cn.contains( "deferred" ) || cn.contains( "delayed" )){
			return FloatingText.DEFERRED;
		}
		if (cn.contains( "geyser" ) || cn.contains( "stormcloud" )
				|| cn.contains( "water" ) || cn.contains( "drown" )){
			return FloatingText.WATER;
		}
		if (cn.contains( "pickaxe" )){
			return FloatingText.PICK_DMG;
		}
		if (cn.contains( "ascension" )){
			return FloatingText.AMULET;
		}
		if (cn.contains( "chaingun" ) || cn.contains( "wand" ) || cn.contains( "magic" )
				|| cn.contains( "arcane" ) || cn.contains( "bolt" ) || cn.contains( "blast" )
				|| cn.contains( "disintegrat" ) || cn.contains( "prismatic" ) || cn.contains( "lightning" )){
			return FloatingText.MAGIC_DMG;
		}
		return FloatingText.HIT_ARM;
	}

	/** 英雄主攻击的图标：按当前武器附魔/载体区分伤害类型。 */
	private static int heroBlowIcon(){
		try {
			Hero hero = Dungeon.hero;
			if (hero == null || hero.belongings == null){
				return FloatingText.PHYS_DMG;
			}
			com.shatteredpixel.shatteredpixeldungeon.items.Item w = hero.belongings.attackingWeapon();
			if (w instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon
					&& ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon) w).enchantment != null){
				String cn = ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon) w)
						.enchantment.getClass().getSimpleName().toLowerCase( java.util.Locale.ENGLISH );
				if (cn.contains( "blaz" ) || cn.contains( "fire" ) || cn.contains( "flame" )){
					return FloatingText.BURNING;
				}
				if (cn.contains( "chill" ) || cn.contains( "frost" ) || cn.contains( "ice" )){
					return FloatingText.FROST;
				}
				if (cn.contains( "shock" ) || cn.contains( "lightning" ) || cn.contains( "electric" )){
					return FloatingText.SHOCKING;
				}
				if (cn.contains( "poison" ) || cn.contains( "venom" )){
					return FloatingText.POISON;
				}
				if (cn.contains( "corrupt" )){
					return FloatingText.CORRUPTION;
				}
				if (cn.contains( "vampir" ) || cn.contains( "blood" ) || cn.contains( "bleed" )){
					return FloatingText.BLEEDING;
				}
			}
		} catch (RuntimeException ignored){
			//统计失败时退回普通物理图标，不影响战斗
		}
		return FloatingText.PHYS_DMG;
	}

	private static void fail( RuntimeException e ){
		if (!warned){
			warned = true;
			try {
				com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w(
						"伤害统计记录异常，本条已跳过。" );
			} catch (RuntimeException ignored){
				// 日志系统不可用时静默
			}
		}
	}
}
