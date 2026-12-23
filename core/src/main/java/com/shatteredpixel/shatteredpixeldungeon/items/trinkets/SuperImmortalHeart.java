package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;

/** 不灭之心：每 6 次真实近战命中触发一次附伤/回血/永久最大生命。 */
public class SuperImmortalHeart extends SuperTrinket {

	private int hits = 0;
	/** 本局内每层（depth*100+branch）已获得的永久最大生命；同层反复上下楼不刷新。 */
	private final java.util.HashMap<Integer,Integer> floorGains = new java.util.HashMap<>();

	{
		image = ItemSpriteSheet.SUPER_IMMORTAL_HEART;
	}

	/** 无尽循环（2026-11-16）：清空按层获得的永久生命记账，新循环同层号重新获得额度。 */
	public void onEndlessLoop(){
		floorGains.clear();
		hits = 0;
	}

	public static int healPercent(int level) {
		return 5 + (int) (0.5f * Math.max(0, level)); // 5/5/6/6（用 0.5 时取整，实际显示见 statsDesc）
	}

	public static float healPercentFloat(int level) {
		return 5f + 0.5f * Math.max(0, level);
	}

	public static int maxHpGain(int level) {
		return 1 + Math.max(0, level);
	}

	public static final int FLOOR_CAP = 50;

	@Override
	public String statsDesc() {
		int lvl = activeLevel();
		if (isIdentified()) {
			return Messages.get(this, "stats_desc",
					Messages.decimalFormat("#.#", healPercentFloat(lvl)),
					maxHpGain(lvl),
					Messages.decimalFormat("#.#", healPercentFloat(lvl + 1)),
					maxHpGain(lvl + 1));
		}
		return Messages.get(this, "typical_stats_desc", Messages.decimalFormat("#.#", healPercentFloat(0)), maxHpGain(0));
	}

	/** 真实近战命中（羊刀额外攻击特效不计数）。
	 *  2026-10-30 修复：训练木偶/便携木偶等 NEUTRAL 假人、建筑单位不计入，避免打假人也叠永久最大生命。 */
	public static void onMeleeHit(Hero hero, Char enemy) {
		if (hero == null || enemy == null) return;
		//只认真正敌对怪物：NEUTRAL（假人/木偶/友军）与 BUILDING（冰块等）一律不计数
		if (enemy.alignment != Char.Alignment.ENEMY
				|| Char.hasProp(enemy, Char.Property.BUILDING)) return;
		SuperImmortalHeart heart = hero.belongings.getItem(SuperImmortalHeart.class);
		if (heart == null || !SuperTrinketSystem.enabled() || !heart.isActiveCopy()) return;
		int floor = Dungeon.depth * 100 + Dungeon.branch;
		int gainedThisFloor = heart.floorGains.containsKey(floor) ? heart.floorGains.get(floor) : 0;
		heart.hits++;
		if (heart.hits < 6) return;
		heart.hits = 0;

		int lvl = heart.buffedLvl();
		int bonus = Math.max(1, Math.round(hero.HT * 0.03f));
		if (enemy.isAlive()) {
			enemy.damage(bonus, hero);
			if (enemy.sprite != null) {
				enemy.sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.NEGATIVE, "-" + bonus);
			}
		}
		Hunger hunger = hero.buff(Hunger.class);
		if (hunger == null || !hunger.isStarving()) {
			int missing = Math.max(0, hero.HT - hero.HP);
			int heal = Math.round(missing * healPercentFloat(lvl) / 100f);
			if (heal > 0) {
				hero.heal(heal);
				if (hero.sprite != null) {
					hero.sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE, "+" + heal);
				}
			}
		}
		int gain = maxHpGain(lvl);
		if (gainedThisFloor < FLOOR_CAP) {
			int add = Math.min(gain, FLOOR_CAP - gainedThisFloor);
			heart.floorGains.put(floor, gainedThisFloor + add);
			MaxHpBoost boost = Buff.affect(hero, MaxHpBoost.class);
			boost.boost += add;
			hero.HT += add;
			hero.HP += add;
		}
	}

	/** 永久最大生命加成（必须走 Hero.updateHT，否则升级/换装会抹掉）。 */
	public static class MaxHpBoost extends Buff {
		public int boost = 0;

		{
			//累计的永久最大生命是整局成长：进宝库（Hero.live()）与安卡复活都不能清，
			//否则属性面板会永久掉血上限（玩家反馈的"属性进宝库/退出后消失"同类问题）。
			revivePersists = true;
		}

		@Override
		public boolean act() {
			//文案口径是「永久增加最大生命值」：不再因为饰品暂时不在身上而清空累计加成。
			//原先按"背包里找不到饰品就 detach"处理，会导致进宝库（装备被棱晶整体收走）
			//与安卡复活（物品掉回上一层）时永久掉血上限，出宝库/捡回后也无法恢复。
			spend(1f);
			return true;
		}

		private static final String BOOST = "boost";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(BOOST, boost);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			boost = bundle.getInt(BOOST);
		}
	}

	private static final String HITS = "hits";
	private static final String FLOOR_KEYS = "floor_keys";
	private static final String FLOOR_VALS = "floor_vals";
	//旧档字段：只用于迁移（原先只记录最后一次所在层）
	private static final String LEGACY_LAST_FLOOR = "last_floor";
	private static final String LEGACY_GAINED = "gained";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(HITS, hits);
		int[] keys = new int[floorGains.size()];
		int[] vals = new int[floorGains.size()];
		int i = 0;
		for (java.util.Map.Entry<Integer,Integer> e : floorGains.entrySet()) {
			keys[i] = e.getKey();
			vals[i] = e.getValue();
			i++;
		}
		bundle.put(FLOOR_KEYS, keys);
		bundle.put(FLOOR_VALS, vals);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		hits = bundle.getInt(HITS);
		floorGains.clear();
		if (bundle.contains(FLOOR_KEYS) && bundle.contains(FLOOR_VALS)) {
			int[] keys = bundle.getIntArray(FLOOR_KEYS);
			int[] vals = bundle.getIntArray(FLOOR_VALS);
			int n = Math.min(keys.length, vals.length);
			for (int i = 0; i < n; i++) {
				floorGains.put(keys[i], vals[i]);
			}
		} else if (bundle.contains(LEGACY_LAST_FLOOR)) {
			int lf = bundle.getInt(LEGACY_LAST_FLOOR);
			int gained = bundle.getInt(LEGACY_GAINED);
			if (lf != -1 && gained > 0) {
				floorGains.put(lf, gained);
			}
		}
	}
}
