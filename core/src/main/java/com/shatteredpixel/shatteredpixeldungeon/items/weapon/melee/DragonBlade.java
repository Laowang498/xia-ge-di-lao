package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.DragonQueenFx;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ElmoParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndDragonBladeSkills;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

/**
 * 神龙之庵（5 阶近战武器）：
 * - 基础伤害 10~35，需求力量 17；
 * - 成长：每级 +1 最低伤害 / +5 最高伤害，首次升级 -1 力量、后续每 2 级 -1；
 * - 主动技能（参考跆拳道黑袍/牧师神圣法典双技能窗，必须装备、非沉默、非被控制）：
 *   1. [神龙之力]（CD 400）：6 回合内 6 次攻击伤害 +(6 + min(100, 2×等级))，挥砍同时攻击敌人垂直两侧两格敌人；
 *   2. [闪]（CD 120）：1 回合内格挡并反弹一切来自正面的近战/远程攻击，期间只能移动；
 * - 技能持续期间失去/卸下本武器立即打断；[神龙之力] 作为强化类不会被沉默/控制打断。
 * - 掉落：所有 5 阶武器掉落池权重 -25%，鼠王宝库/次级 BOSS 房默认权重不变。
 */
public class DragonBlade extends MeleeWeapon {

	public static final String AC_SKILLS = "SKILLS";
	public static final int POWER_CD = 400;
	public static final int DEFLECT_CD = 120;
	public static final int POWER_BASE_BONUS = 6;
	public static final int POWER_MAX_EXTRA = 100;
	public static final int POWER_TURNS = 6;
	public static final int POWER_HITS = 6;

	public float powerCd = 0f;
	public float deflectCd = 0f;

	private transient boolean cleaving = false;
	private static boolean reflecting = false;

	{
		image = ItemSpriteSheet.DRAGON_BLADE;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1.08f;

		tier = 5;
		defaultAction = AC_SKILLS;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return new ItemSprite.Glowing(0x38D694, 0.75f);
	}

	@Override
	public boolean hasDuelistAbility() {
		return false;
	}

	@Override
	public int min(int lvl) {
		return 10 + Math.max(0, lvl);
	}

	@Override
	public int max(int lvl) {
		return 35 + 5 * Math.max(0, lvl);
	}

	@Override
	public int STRReq(int lvl) {
		if (lvl <= 0) return 17;
		return Math.max(10, 17 - (lvl + 1) / 2);
	}

	public int dragonPowerBonus(int lvl) {
		return POWER_BASE_BONUS + Math.min(POWER_MAX_EXTRA, 2 * Math.max(0, lvl));
	}

	/** 通用武器主动技校验：必须装备、未被沉默、未被控制。 */
	public static boolean canCastActiveSkill(Hero hero, Item weapon) {
		if (hero == null || !hero.isAlive()) return false;
		if (weapon == null || !weapon.isEquipped(hero)) {
			GLog.w(Messages.get(DragonBlade.class, "need_equip"));
			return false;
		}
		if (Silence.isSilenced(hero)) {
			GLog.w(Messages.get(Silence.class, "no_skill"));
			return false;
		}
		if (isHeroControlled(hero)) {
			GLog.w(Messages.get(DragonBlade.class, "controlled"));
			return false;
		}
		return true;
	}

	public static boolean isHeroControlled(Hero hero) {
		return hero != null && (
				hero.buff(Paralysis.class) != null
				|| hero.buff(Frost.class) != null
				|| hero.buff(Vertigo.class) != null
				|| hero.buff(Sleep.class) != null
				|| hero.buff(Charm.class) != null
				|| hero.buff(Terror.class) != null
		);
	}

	public static boolean isDeflectLockingActions(Hero hero) {
		return hero != null && hero.buff(DragonDeflectBuff.class) != null;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		if (isEquipped(hero)) {
			actions.add(AC_SKILLS);
		}
		return actions;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (AC_SKILLS.equals(action)) {
			return Messages.get(this, "ac_skills");
		}
		return super.actionName(action, hero);
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);
		if (AC_SKILLS.equals(action)) {
			if (!canCastActiveSkill(hero, this)) return;
			if (isDeflectLockingActions(hero)) {
				GLog.w(Messages.get(this, "deflect_only_move"));
				return;
			}
			GameScene.show(new WndDragonBladeSkills(this, false));
		}
	}

	public void castDragonPower(Hero hero) {
		if (!canCastActiveSkill(hero, this)) return;
		if (isDeflectLockingActions(hero)) {
			GLog.w(Messages.get(this, "deflect_only_move"));
			return;
		}
		if (powerCd > 0f) {
			GLog.w(Messages.get(this, "on_cooldown", (int) Math.ceil(powerCd)));
			return;
		}
		DragonPowerBuff buff = Buff.affect(hero, DragonPowerBuff.class, POWER_TURNS);
		buff.bonusDmg = dragonPowerBonus(buffedLvl());
		buff.hitsLeft = POWER_HITS;
		powerCd = POWER_CD;

		Sample.INSTANCE.play(Assets.Sounds.CHARGEUP, 1.0f, 1.15f);
		DragonQueenFx.summon(hero.sprite);
		if (hero.sprite != null) {
			hero.sprite.showStatus(CharSprite.POSITIVE, Messages.get(this, "power_on"));
			hero.sprite.operate(hero.pos);
		}
		GLog.p(Messages.get(this, "power_log", buff.bonusDmg));
		hero.spendAndNext(1f);
		updateQuickslot();
	}

	public void castDeflect(Hero hero) {
		if (!canCastActiveSkill(hero, this)) return;
		if (deflectCd > 0f) {
			GLog.w(Messages.get(this, "on_cooldown", (int) Math.ceil(deflectCd)));
			return;
		}
		DragonDeflectBuff buff = Buff.affect(hero, DragonDeflectBuff.class, 1f);
		initFacing(hero, buff);
		deflectCd = DEFLECT_CD;

		Sample.INSTANCE.play(Assets.Sounds.MISS, 1.1f, 0.7f);
		DragonQueenFx.flash(hero.sprite, buff.faceDx, buff.faceDy);
		if (hero.sprite != null) {
			hero.sprite.showStatus(CharSprite.POSITIVE, Messages.get(this, "deflect_on"));
			hero.sprite.operate(hero.pos);
		}
		GLog.p(Messages.get(this, "deflect_log"));
		hero.spendAndNext(1f);
		updateQuickslot();
	}

	private void initFacing(Hero hero, DragonDeflectBuff buff) {
		if (Dungeon.level == null) return;
		int w = Dungeon.level.width();
		int hx = hero.pos % w, hy = hero.pos / w;
		Mob nearest = null;
		int bestDist = Integer.MAX_VALUE;
		for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
			if (m.isAlive() && m.alignment == Char.Alignment.ENEMY && Dungeon.level.heroFOV[m.pos]) {
				int d = Dungeon.level.distance(hero.pos, m.pos);
				if (d < bestDist) {
					bestDist = d;
					nearest = m;
				}
			}
		}
		if (nearest != null) {
			buff.faceDx = Integer.compare(nearest.pos % w, hx);
			buff.faceDy = Integer.compare(nearest.pos / w, hy);
		} else if (buff.faceDx == 0 && buff.faceDy == 0) {
			buff.faceDx = 0;
			buff.faceDy = -1;
		}
	}

	public static void onHeroMoved(Hero hero, int from, int to) {
		if (hero == null || from == to || Dungeon.level == null) return;
		DragonDeflectBuff buff = hero.buff(DragonDeflectBuff.class);
		if (buff != null) {
			int w = Dungeon.level.width();
			int dx = Integer.compare(to % w, from % w);
			int dy = Integer.compare(to / w, from / w);
			if (dx != 0 || dy != 0) {
				buff.faceDx = dx;
				buff.faceDy = dy;
			}
		}
	}

	/** 检查并拦截来自正面的近战/远程攻击并反弹。返回 true 表示已完全格挡反弹。 */
	public static boolean tryDeflect(Hero hero, Char attacker, int incomingDmg) {
		if (reflecting || hero == null || attacker == null || attacker == hero || incomingDmg <= 0) {
			return false;
		}
		DragonDeflectBuff buff = hero.buff(DragonDeflectBuff.class);
		if (buff == null) return false;
		if (hero.belongings == null || !(hero.belongings.weapon instanceof DragonBlade)) {
			buff.detach();
			return false;
		}
		if (Dungeon.level == null) return false;

		int w = Dungeon.level.width();
		int hx = hero.pos % w, hy = hero.pos / w;
		int ax = attacker.pos % w, ay = attacker.pos / w;
		int vx = ax - hx, vy = ay - hy;
		// 正面半圆（点积 >= 0，含正左/正右）
		int dot = vx * buff.faceDx + vy * buff.faceDy;
		if (dot < 0) return false;

		reflecting = true;
		try {
			Sample.INSTANCE.play(Assets.Sounds.HIT_PARRY, 1.0f, 1.2f);
			if (hero.sprite != null) {
				hero.sprite.showStatus(CharSprite.POSITIVE, Messages.get(DragonBlade.class, "deflect_hit"));
			}
			CellEmitter.get(hero.pos).burst(ElmoParticle.FACTORY, 6);
			if (attacker.isAlive()) {
				attacker.damage(incomingDmg, hero);
			}
		} finally {
			reflecting = false;
		}
		return true;
	}

	@Override
	public int proc(Char attacker, Char defender, int damage) {
		damage = super.proc(attacker, defender, damage);
		DragonPowerBuff power = attacker != null ? attacker.buff(DragonPowerBuff.class) : null;
		if (power != null && power.hitsLeft > 0 && !cleaving && Dungeon.level != null && defender != null) {
			if (attacker instanceof Hero && !isEquipped((Hero) attacker)) {
				power.detach();
				return damage;
			}
			int totalDmg = damage + power.bonusDmg;
			power.hitsLeft--;
			cleaving = true;
			try {
				int w = Dungeon.level.width();
				int ax = attacker.pos % w, ay = attacker.pos / w;
				int tx = defender.pos % w, ty = defender.pos / w;
				int dx = Integer.compare(tx, ax);
				int dy = Integer.compare(ty, ay);
				// 相对攻击方向的垂直两侧（左右攻时为地图上下，上下攻时为地图左右）
				int px = -dy;
				int py = dx;
				if (px == 0 && py == 0) {
					px = 0;
					py = 1;
				}
				for (int sign : new int[]{-1, 1}) {
					int cx = tx + px * sign;
					int cy = ty + py * sign;
					if (cx < 0 || cx >= w || cy < 0 || cy >= Dungeon.level.height()) continue;
					int cell = cy * w + cx;
					Char side = Actor.findChar(cell);
					if (side != null && side != attacker && side != defender && side.isAlive()
							&& side.alignment != attacker.alignment && side.alignment != Char.Alignment.NEUTRAL) {
						int cleaveDmg = Math.max(1, damageRoll(attacker) + power.bonusDmg - side.drRoll());
						side.damage(cleaveDmg, attacker);
						CellEmitter.get(cell).burst(ElmoParticle.FACTORY, 5);
					}
				}
			} finally {
				cleaving = false;
			}
			if (power.hitsLeft <= 0) {
				power.detach();
			}
			return totalDmg;
		}
		return damage;
	}

	public void onHeroAct(Hero hero) {
		if (powerCd > 0f) powerCd = Math.max(0f, powerCd - 1f);
		if (deflectCd > 0f) deflectCd = Math.max(0f, deflectCd - 1f);
		if (powerCd > 0f || deflectCd > 0f) updateQuickslot();
	}

	/** 持续期间若失去/卸下武器，立即打断神龙之力与闪。 */
	public static void checkInterruptOnWeaponLoss(Hero hero) {
		if (hero == null || hero.belongings == null) return;
		if (!(hero.belongings.weapon instanceof DragonBlade)) {
			DragonPowerBuff power = hero.buff(DragonPowerBuff.class);
			if (power != null) power.detach();
			DragonDeflectBuff deflect = hero.buff(DragonDeflectBuff.class);
			if (deflect != null) deflect.detach();
		}
	}

	@Override
	public String status() {
		int p = (int) Math.ceil(powerCd);
		int d = (int) Math.ceil(deflectCd);
		if (p > 0 || d > 0) {
			return Math.min(p == 0 ? d : p, d == 0 ? p : d) + "";
		}
		return super.status();
	}

	@Override
	public String statsInfo() {
		int lvl = levelKnown ? buffedLvl() : 0;
		return Messages.get(this, "stats_desc", dragonPowerBonus(lvl));
	}

	private static final String KEY_PCD = "db_pcd";
	private static final String KEY_DCD = "db_dcd";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(KEY_PCD, powerCd);
		bundle.put(KEY_DCD, deflectCd);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		powerCd = bundle.contains(KEY_PCD) ? bundle.getFloat(KEY_PCD) : 0f;
		deflectCd = bundle.contains(KEY_DCD) ? bundle.getFloat(KEY_DCD) : 0f;
	}

	public static class DragonPowerBuff extends FlavourBuff {
		public int bonusDmg = POWER_BASE_BONUS;
		public int hitsLeft = POWER_HITS;

		{
			type = buffType.POSITIVE;
		}

		@Override
		public int icon() {
			return BuffIndicator.WEAPON;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(0.22f, 0.90f, 0.58f);
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString(hitsLeft);
		}

		@Override
		public String desc() {
			return Messages.get(DragonBlade.class, "power_buff_desc", bonusDmg, hitsLeft, dispTurns());
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("dp_bonus", bonusDmg);
			bundle.put("dp_hits", hitsLeft);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			bonusDmg = bundle.contains("dp_bonus") ? bundle.getInt("dp_bonus") : POWER_BASE_BONUS;
			hitsLeft = bundle.contains("dp_hits") ? bundle.getInt("dp_hits") : POWER_HITS;
		}
	}

	public static class DragonDeflectBuff extends FlavourBuff {
		public int faceDx = 0;
		public int faceDy = -1;

		{
			type = buffType.POSITIVE;
		}

		@Override
		public int icon() {
			return BuffIndicator.ARMOR;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(0.35f, 1.0f, 0.80f);
		}

		@Override
		public String desc() {
			return Messages.get(DragonBlade.class, "deflect_buff_desc", dispTurns());
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("dd_dx", faceDx);
			bundle.put("dd_dy", faceDy);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			faceDx = bundle.contains("dd_dx") ? bundle.getInt("dd_dx") : 0;
			faceDy = bundle.contains("dd_dy") ? bundle.getInt("dd_dy") : -1;
		}
	}
}
