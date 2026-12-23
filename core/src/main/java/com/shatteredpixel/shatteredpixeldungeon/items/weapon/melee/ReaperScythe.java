package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.Hell18Vfx;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Grim;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

/**
 * 死神镰刀（5 阶近战武器）：
 * - 基础伤害 15~42，力量 18；隐藏：攻速上限为 1（延迟 >= 1f）、精准度 -15%；
 * - 每级 +2 最低伤害、+6 最高伤害；
 * - 每次攻击挥击周围一圈（8 格）所有敌人，播放占位挥击环特效；
 * - 自带死神附魔（Grim）；
 * - 可用升级套件进阶为「真*死神镰刀」：战斗中每 2 回合攻击力 +1（min/max 均 +1），脱战 2 回合后清空。
 */
public class ReaperScythe extends MeleeWeapon {

	public boolean trueForm = false;
	private int combatStacks = 0;
	private int combatTurns = 0;
	private int idleTurns = 0;
	private transient boolean sweeping = false;

	{
		image = ItemSpriteSheet.REAPER_SCYTHE;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 0.72f;

		tier = 5;
		ACC = 0.85f; // 精准度 -15%
		enchant(new Grim());
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return trueForm
				? new ItemSprite.Glowing(0xFF1122, 0.5f)
				: new ItemSprite.Glowing(0x661122, 0.85f);
	}

	@Override
	public boolean hasDuelistAbility() {
		return false;
	}

	@Override
	public String name() {
		return trueForm ? Messages.get(this, "true_name") : super.name();
	}

	@Override
	public String desc() {
		return trueForm ? Messages.get(this, "true_desc") : super.desc();
	}

	@Override
	public int min(int lvl) {
		return 15 + 2 * Math.max(0, lvl) + (trueForm ? combatStacks : 0);
	}

	@Override
	public int max(int lvl) {
		return 42 + 6 * Math.max(0, lvl) + (trueForm ? combatStacks : 0);
	}

	@Override
	public float delayFactor(Char owner) {
		// 隐藏：使用该武器时攻速最大为 1（延迟不得低于 1f）
		return Math.max(1f, super.delayFactor(owner));
	}

	@Override
	public int STRReq(int lvl) {
		return super.STRReq(lvl); // 5 阶默认 18 力量，随等级递减公式同其他武器
	}

	public void upgradeToTrueForm() {
		trueForm = true;
		combatStacks = 0;
		combatTurns = 0;
		idleTurns = 0;
		if (enchantment == null) {
			enchant(new Grim());
		}
	}

	public void onHeroAct(Hero hero) {
		if (!trueForm || !isEquipped(hero) || Dungeon.level == null) return;
		if (inCombat(hero)) {
			idleTurns = 0;
			combatTurns++;
			if (combatTurns >= 2) {
				combatTurns = 0;
				combatStacks++;
				if (hero.sprite != null) {
					hero.sprite.showStatus(CharSprite.POSITIVE, Messages.get(this, "stack_up", combatStacks));
				}
			}
		} else if (combatStacks > 0 || combatTurns > 0) {
			combatTurns = 0;
			idleTurns++;
			if (idleTurns >= 2) {
				idleTurns = 0;
				combatStacks = 0;
			}
		}
	}

	private boolean inCombat(Hero hero) {
		if (hero.visibleEnemies() > 0) return true;
		return false;
	}

	@Override
	public int proc(Char attacker, Char defender, int damage) {
		damage = super.proc(attacker, defender, damage);
		if (attacker != null && !sweeping && Dungeon.level != null) {
			sweeping = true;
			try {
				Hell18Vfx.scytheSweep(attacker.pos, trueForm ? 0xFFFF2233 : 0xFFBB3344);
				for (int off : PathFinder.NEIGHBOURS8) {
					int c = attacker.pos + off;
					if (c < 0 || c >= Dungeon.level.length()) continue;
					Char target = Actor.findChar(c);
					if (target != null && target != attacker && target != defender
							&& target.isAlive() && target.alignment != attacker.alignment
							&& target.alignment != Char.Alignment.NEUTRAL) {
						int splash = damageRoll(attacker);
						if (enchantment != null) {
							splash = enchantment.proc(this, attacker, target, splash);
						}
						target.damage(Math.max(1, splash - target.drRoll()), attacker);
					}
				}
			} finally {
				sweeping = false;
			}
		}
		return damage;
	}

	@Override
	public String statsInfo() {
		if (trueForm) {
			return Messages.get(this, "true_stats_desc", combatStacks);
		}
		return Messages.get(this, "stats_desc");
	}

	private static final String TRUE_FORM = "rs_true";
	private static final String STACKS = "rs_stacks";
	private static final String COMBAT_TURNS = "rs_ct";
	private static final String IDLE_TURNS = "rs_it";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(TRUE_FORM, trueForm);
		bundle.put(STACKS, combatStacks);
		bundle.put(COMBAT_TURNS, combatTurns);
		bundle.put(IDLE_TURNS, idleTurns);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		trueForm = bundle.contains(TRUE_FORM) && bundle.getBoolean(TRUE_FORM);
		combatStacks = bundle.contains(STACKS) ? bundle.getInt(STACKS) : 0;
		combatTurns = bundle.contains(COMBAT_TURNS) ? bundle.getInt(COMBAT_TURNS) : 0;
		idleTurns = bundle.contains(IDLE_TURNS) ? bundle.getInt(IDLE_TURNS) : 0;
	}
}
