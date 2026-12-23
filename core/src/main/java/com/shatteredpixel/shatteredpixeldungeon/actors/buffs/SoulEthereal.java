package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

/**
 * 灵魂无实体（灵魂药水）：
 * - 饮用后获得 1 回合无实体（单次伤害上限 1，且可穿墙移动）；
 * - 若该回合未受到攻击，自动再延长 1 回合（至多延长 1 次）；
 * - 效果结束时若仍卡在墙体/不可通行格，拉回饮用前记录的安全位置。
 */
public class SoulEthereal extends Buff {

	{
		type = buffType.POSITIVE;
		announced = true;
		actPriority = HERO_PRIO - 1;
	}

	private int turnsLeft = 1;
	private boolean extended = false;
	private boolean hitThisTurn = false;
	private int safePos = -1;

	public void init(int safePos) {
		this.safePos = safePos;
		this.turnsLeft = 1;
		this.extended = false;
		this.hitThisTurn = false;
	}

	public void onDamaged() {
		hitThisTurn = true;
	}

	@Override
	public boolean act() {
		if (!extended && !hitThisTurn) {
			extended = true;
			turnsLeft = 1;
			hitThisTurn = false;
			if (target != null && target.sprite != null) {
				target.sprite.showStatus(CharSprite.POSITIVE, Messages.get(this, "extended"));
			}
			spend(TICK);
			return true;
		}
		turnsLeft--;
		if (turnsLeft <= 0) {
			detach();
			return true;
		}
		hitThisTurn = false;
		spend(TICK);
		return true;
	}

	@Override
	public void detach() {
		Char t = target;
		int fallback = safePos;
		super.detach();
		if (t != null && Dungeon.level != null) {
			if (t.pos < 0 || t.pos >= Dungeon.level.length() || Dungeon.level.solid[t.pos] || !Dungeon.level.passable[t.pos]) {
				int dest = findSafeCell(t, fallback);
				if (dest >= 0 && dest != t.pos) {
					t.pos = dest;
					if (t.sprite != null) {
						t.sprite.place(dest);
						t.sprite.showStatus(CharSprite.WARNING, Messages.get(this, "eject"));
					}
					if (t instanceof Hero) {
						Dungeon.observe();
					}
				}
			}
		}
	}

	private static int findSafeCell(Char ch, int preferred) {
		if (Dungeon.level == null) return -1;
		if (preferred >= 0 && preferred < Dungeon.level.length()
				&& !Dungeon.level.solid[preferred] && Dungeon.level.passable[preferred]
				&& Actor.findChar(preferred) == null) {
			return preferred;
		}
		for (int off : PathFinder.NEIGHBOURS8) {
			int c = ch.pos + off;
			if (c >= 0 && c < Dungeon.level.length()
					&& !Dungeon.level.solid[c] && Dungeon.level.passable[c]
					&& Actor.findChar(c) == null) {
				return c;
			}
		}
		return preferred;
	}

	@Override
	public int icon() {
		return BuffIndicator.IMMUNITY;
	}

	@Override
	public void tintIcon(com.watabou.noosa.Image icon) {
		icon.hardlight(0.6f, 0.9f, 1.0f);
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", turnsLeft + (extended ? 0 : 1));
	}

	private static final String TURNS = "se_turns";
	private static final String EXTENDED = "se_extended";
	private static final String HIT = "se_hit";
	private static final String SAFE_POS = "se_safe_pos";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(TURNS, turnsLeft);
		bundle.put(EXTENDED, extended);
		bundle.put(HIT, hitThisTurn);
		bundle.put(SAFE_POS, safePos);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		turnsLeft = bundle.contains(TURNS) ? bundle.getInt(TURNS) : 1;
		extended = bundle.contains(EXTENDED) && bundle.getBoolean(EXTENDED);
		hitThisTurn = bundle.contains(HIT) && bundle.getBoolean(HIT);
		safePos = bundle.contains(SAFE_POS) ? bundle.getInt(SAFE_POS) : -1;
	}
}
