package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DemonFlameStance;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

/**
 * 鬼灭之刃（5 阶近战武器）：
 * - 基础伤害 6~17，力量 17；隐藏 +100% 攻速（DLY=0.5f，不显示在描述）；
 * - 升级：每级 +1 最低伤害、+4 最高伤害，每次攻击至多治疗 +2；
 * - 主动技能 [烈火刀法]（CD 75 回合）：接下来 7 回合内每次攻击伤害 25% 转为火焰伤害并挂灼烧，
 *   对已灼烧的敌人造成火焰伤害时恢复实际伤害值的血量（单次至多 6 + 2×等级）；
 * - 掉落：双刃鬼武士（首 30% / 后 10%）及宝箱内按常规 5 阶武器权重 -80% 掉落。
 */
public class DemonSlayerBlade extends MeleeWeapon {

	public static final String AC_FLAME_STYLE = "FLAME_STYLE";
	public static final int SKILL_CD = 75;
	public static final int BASE_MAX_HEAL = 6;

	private float cooldown = 0f;

	{
		image = ItemSpriteSheet.DEMON_SLAYER_BLADE;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1.15f;

		tier = 5;
		DLY = 0.5f; // +100% 攻速（隐藏注释，不写进描述）
		defaultAction = AC_FLAME_STYLE;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return new ItemSprite.Glowing(0xFF5522, 0.7f);
	}

	@Override
	public boolean hasDuelistAbility() {
		return false;
	}

	@Override
	public int min(int lvl) {
		return 6 + Math.max(0, lvl);
	}

	@Override
	public int max(int lvl) {
		return 17 + 4 * Math.max(0, lvl);
	}

	public int maxHealPerHit(int lvl) {
		return BASE_MAX_HEAL + 2 * Math.max(0, lvl);
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		if (isEquipped(hero)) {
			actions.add(AC_FLAME_STYLE);
		}
		return actions;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (AC_FLAME_STYLE.equals(action)) {
			return Messages.get(this, "ac_flame_style");
		}
		return super.actionName(action, hero);
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);
		if (AC_FLAME_STYLE.equals(action)) {
			if (!isEquipped(hero)) {
				GLog.w(Messages.get(this, "need_equip"));
				return;
			}
			if (cooldown > 0f) {
				GLog.w(Messages.get(this, "on_cooldown", (int) Math.ceil(cooldown)));
				return;
			}
			DemonFlameStance stance = Buff.affect(hero, DemonFlameStance.class, DemonFlameStance.DURATION);
			stance.maxHealPerHit = maxHealPerHit(buffedLvl());
			cooldown = gemSkillCooldown(hero, SKILL_CD);
			Sample.INSTANCE.play(Assets.Sounds.BURNING);
			CellEmitter.get(hero.pos).burst(FlameParticle.FACTORY, 10);
			GLog.p(Messages.get(this, "flame_style_on"));
			hero.sprite.operate(hero.pos);
			hero.spendAndNext(1f);
			updateQuickslot();
		}
	}

	public void onHeroAct(Hero hero) {
		if (cooldown > 0f) {
			cooldown = Math.max(0f, cooldown - 1f);
			updateQuickslot();
		}
	}

	@Override
	public String status() {
		if (cooldown > 0f) {
			return (int) Math.ceil(cooldown) + "";
		}
		return super.status();
	}

	@Override
	public int proc(Char attacker, Char defender, int damage) {
		damage = super.proc(attacker, defender, damage);
		DemonFlameStance stance = attacker != null ? attacker.buff(DemonFlameStance.class) : null;
		if (stance != null && defender != null && defender.isAlive() && damage > 0) {
			boolean wasBurning = defender.buff(Burning.class) != null;
			int firePart = Math.max(1, Math.round(damage * 0.25f));
			int physPart = Math.max(0, damage - firePart);

			// 挂载灼烧（只挂灼烧）
			Burning b = Buff.affect(defender, Burning.class);
			b.reignite(defender, 3f);

			// 单独结算 25% 火焰伤害（使用 Burning 作为伤害源）
			int hpBefore = defender.HP;
			defender.damage(firePart, new Burning());
			int actualFireDmg = Math.max(0, hpBefore - defender.HP);

			if (wasBurning && actualFireDmg > 0 && attacker.isAlive()) {
				int heal = Math.min(stance.maxHealPerHit, Math.min(actualFireDmg, attacker.HT - attacker.HP));
				if (heal > 0) {
					attacker.HP += heal;
					if (attacker.sprite != null) {
						attacker.sprite.showStatus(CharSprite.POSITIVE, "+" + heal);
					}
				}
			}
			CellEmitter.get(defender.pos).burst(FlameParticle.FACTORY, 5);
			return physPart;
		}
		return damage;
	}

	@Override
	public String statsInfo() {
		int lvl = levelKnown ? buffedLvl() : 0;
		return Messages.get(this, "stats_desc", maxHealPerHit(lvl));
	}

	private static final String CD = "dsb_cd";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CD, cooldown);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		cooldown = bundle.contains(CD) ? bundle.getFloat(CD) : 0f;
	}
}
