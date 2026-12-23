package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.ScrollOfPerfectClone;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.Hell18Sprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * 复制体（地狱十八层及其他五阶地图精英）：
 * - 初始：HP 100 / 攻 10~20 / 命中 60 / 闪避 60；
 * - 掉落：50% 完美克隆卷轴（ScrollOfPerfectClone）；
 * - 首次发现玩家时，模型和所有属性完全变成玩家的（HP/HT、命中、闪避、移速、攻速、武器与护甲）。
 */
public class Doppelganger extends Mob {

	private boolean copied = false;
	private int copiedAttackSkill = 60;
	private int copiedDefSkill = 60;
	private float copiedSpeed = 1f;
	private float copiedDelay = 1f;
	private Weapon copiedWeapon = null;
	private Armor copiedArmor = null;
	private HeroClass copiedClass = HeroClass.WARRIOR;
	private int copiedTier = 0;

	{
		spriteClass = Hell18Sprite.Double.class;
		HP = HT = 100;
		defenseSkill = 60;
		EXP = 18;
		maxLvl = 30;
	}

	@Override
	protected Char chooseEnemy() {
		Char ch = super.chooseEnemy();
		if (!copied && ch instanceof Hero && enemySeen) {
			copyHero((Hero) ch);
		}
		return ch;
	}

	@Override
	protected boolean act() {
		if (chessUnit == null && !copied && Dungeon.hero != null && Dungeon.hero.isAlive()
				&& fieldOfView != null && Dungeon.hero.pos >= 0 && Dungeon.hero.pos < fieldOfView.length
				&& fieldOfView[Dungeon.hero.pos]) {
			copyHero(Dungeon.hero);
		}
		return super.act();
	}

	public boolean copied() { return copied; }
	public int copiedTier() { return copiedTier; }
	public HeroClass copiedClass() { return copiedClass; }

	public void copyHero(Hero hero) {
		if (copied || hero == null) return;
		copied = true;
		HT = Math.max(1, hero.HT);
		HP = HT;
		copiedAttackSkill = hero.attackSkill(hero);
		copiedDefSkill = hero.defenseSkill(this);
		defenseSkill = copiedDefSkill;
		copiedSpeed = Math.max(0.25f, hero.speed());
		copiedDelay = Math.max(0.25f, hero.attackDelay());
		copiedClass = hero.heroClass;
		copiedTier = hero.tier();

		if (hero.belongings.weapon instanceof Weapon) {
			Weapon w = (Weapon) hero.belongings.weapon;
			copiedWeapon = (Weapon) copyBundleable(w);
		}
		if (hero.belongings.armor instanceof Armor) {
			Armor a = hero.belongings.armor;
			copiedArmor = (Armor) copyBundleable(a);
		}

		if (sprite instanceof Hell18Sprite.Double) ((Hell18Sprite.Double) sprite).morph();
		if (sprite != null && sprite.visible) {
			sprite.showStatus(CharSprite.WARNING, Messages.get(this, "copied"));
		}
	}

	private static com.watabou.utils.Bundlable copyBundleable(com.watabou.utils.Bundlable src) {
		try {
			Bundle b = new Bundle();
			b.put("item", src);
			return b.get("item");
		} catch (Exception e) {
			return null;
		}
	}

	@Override
	public int damageRoll() {
		if (copied && copiedWeapon != null) {
			return copiedWeapon.damageRoll(this);
		}
		return Random.NormalIntRange(10, 20);
	}

	@Override
	public int attackSkill(Char target) {
		return copied ? copiedAttackSkill : 60;
	}

	@Override
	public int defenseSkill(Char enemy) {
		return copied ? copiedDefSkill : 60;
	}

	@Override
	public float speed() {
		return copied ? copiedSpeed : super.speed();
	}

	@Override
	public float attackDelay() {
		return copied ? copiedDelay : super.attackDelay();
	}

	@Override
	public int drRoll() {
		int dr = super.drRoll();
		if (copied && copiedArmor != null) {
			dr += Random.NormalIntRange(copiedArmor.DRMin(), copiedArmor.DRMax());
		}
		return dr;
	}

	@Override
	public int attackProc(Char enemy, int damage) {
		damage = super.attackProc(enemy, damage);
		if (copied && copiedWeapon != null && enemy != null) {
			damage = copiedWeapon.proc(this, enemy, damage);
		}
		return damage;
	}

	@Override
	public int defenseProc(Char enemy, int damage) {
		damage = super.defenseProc(enemy, damage);
		if (copied && copiedArmor != null && enemy != null) {
			damage = copiedArmor.proc(enemy, this, damage);
		}
		return damage;
	}

	@Override
	public void die(Object cause) {
		if (chessUnit != null) {
			super.die(cause);
			return;
		}
		super.die(cause);
		if (Dungeon.level != null && Random.Float() < 0.50f) {
			Dungeon.level.drop(new ScrollOfPerfectClone(), pos).sprite.drop();
		}
	}

	private static final String COPIED = "dg_copied";
	private static final String ATK = "dg_atk";
	private static final String DEF = "dg_def";
	private static final String SPD = "dg_spd";
	private static final String DLY = "dg_dly";
	private static final String WPN = "dg_wpn";
	private static final String ARM = "dg_arm";
	private static final String CLS = "dg_cls";
	private static final String TIER = "dg_tier";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(COPIED, copied);
		bundle.put(ATK, copiedAttackSkill);
		bundle.put(DEF, copiedDefSkill);
		bundle.put(SPD, copiedSpeed);
		bundle.put(DLY, copiedDelay);
		if (copiedWeapon != null) bundle.put(WPN, copiedWeapon);
		if (copiedArmor != null) bundle.put(ARM, copiedArmor);
		if (copiedClass != null) bundle.put(CLS, copiedClass.name());
		bundle.put(TIER, copiedTier);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		copied = bundle.contains(COPIED) && bundle.getBoolean(COPIED);
		copiedAttackSkill = bundle.contains(ATK) ? bundle.getInt(ATK) : 60;
		copiedDefSkill = bundle.contains(DEF) ? bundle.getInt(DEF) : 60;
		copiedSpeed = bundle.contains(SPD) ? bundle.getFloat(SPD) : 1f;
		copiedDelay = bundle.contains(DLY) ? bundle.getFloat(DLY) : 1f;
		copiedWeapon = bundle.contains(WPN) ? (Weapon) bundle.get(WPN) : null;
		copiedArmor = bundle.contains(ARM) ? (Armor) bundle.get(ARM) : null;
		if (bundle.contains(CLS)) {
			try { copiedClass = HeroClass.valueOf(bundle.getString(CLS)); }
			catch (Exception ignored) { copiedClass = HeroClass.WARRIOR; }
		}
		copiedTier = bundle.contains(TIER) ? bundle.getInt(TIER) : 0;
	}
}
