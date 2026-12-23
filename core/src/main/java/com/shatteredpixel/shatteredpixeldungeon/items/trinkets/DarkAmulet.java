package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/** 黑暗护符：每 3 个推入深渊击杀 → 2 格内生成黑暗宝箱；每层最多一次。 */
public class DarkAmulet extends SuperTrinket {

	private int kills = 0;
	private int lastFloor = -1;
	private final java.util.ArrayList<String> nerfs = new java.util.ArrayList<>();

	{
		image = ItemSpriteSheet.DARK_AMULET;
	}

	/** 无尽循环（2026-11-16）：层号回退后“每层一次黑暗宝箱”应在新循环重新生效。 */
	public void onEndlessLoop(){
		lastFloor = -1;
	}

	@Override
	protected int upgradeEnergyCost() {
		return 0;
	}

	@Override
	public boolean canUpgradeInAlchemy() {
		return false;
	}

	@Override
	public String statsDesc() {
		return Messages.get(this, "stats_desc");
	}

	public static void onChasmKill(Mob mob) {
		if (mob == null || Dungeon.hero == null) return;
		DarkAmulet amulet = Dungeon.hero.belongings.getItem(DarkAmulet.class);
		if (amulet == null || !SuperTrinketSystem.enabled() || !amulet.isActiveCopy()) return;
		int floor = Dungeon.depth * 100 + Dungeon.branch;
		if (amulet.lastFloor == floor) return; // 每层仅生效一次
		amulet.kills++;
		if (amulet.kills < 3) return;
		amulet.kills = 0;
		if (spawnDarkChest()) {
			amulet.lastFloor = floor;
			com.shatteredpixel.shatteredpixeldungeon.utils.GLog.p(Messages.get(DarkAmulet.class, "chest"));
		}
	}

	/** 在玩家附近生成一个黑暗宝箱（2026-11-03 改 public：死亡倒计时挑战奖励复用同一实现）。 */
	public static boolean spawnDarkChest() {
		if (Dungeon.level == null || Dungeon.hero == null) return false;
		int heroPos = Dungeon.hero.pos;
		java.util.ArrayList<Integer> cells = new java.util.ArrayList<>();
		for (int off : com.watabou.utils.PathFinder.NEIGHBOURS8) {
			int cell = heroPos + off;
			if (cell < 0 || cell >= Dungeon.level.length()) continue;
			if (Dungeon.level.solid[cell] || Dungeon.level.pit[cell]) continue;
			if (Dungeon.level.heaps.get(cell) != null) continue;
			if (com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(cell) != null) continue;
			cells.add(cell);
		}
		// 自身 2 格范围（先 8 邻域，再半径 2）
		for (int cell = 0; cell < Dungeon.level.length(); cell++) {
			if (Dungeon.level.distance(heroPos, cell) > 2 || Dungeon.level.distance(heroPos, cell) < 2) continue;
			if (Dungeon.level.solid[cell] || Dungeon.level.pit[cell]) continue;
			if (Dungeon.level.heaps.get(cell) != null) continue;
			if (com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(cell) != null) continue;
			cells.add(cell);
		}
		if (cells.isEmpty()) return false;
		int cell = Random.element(cells);
		Heap heap = new Heap();
		heap.pos = cell;
		heap.type = Heap.Type.CHEST;
		heap.darkChest = true;
		heap.seen = Dungeon.level.heroFOV[cell];
		Dungeon.level.heaps.put(cell, heap);
		GameScene.add(heap);
		if (heap.sprite != null) heap.sprite.hardlight(0.55f, 0.35f, 0.75f);
		GameScene.updateMap(cell);
		return true;
	}

	/** 黑暗宝箱：20% 概率记录一条怪物削弱（掉落物由 Heap.open 另行生成，这里不再清空）。 */
	public static void fillDarkChest(Heap heap) {
		if (heap == null) return;
		if (Random.Float() >= 0.20f) return;
		DarkAmulet amulet = Dungeon.hero == null ? null : Dungeon.hero.belongings.getItem(DarkAmulet.class);
		if (amulet == null) return;
		Class<?> mobClass = null;
		if (Dungeon.level != null && !Dungeon.level.mobs.isEmpty()) {
			mobClass = Random.element(Dungeon.level.mobs).getClass();
		}
		if (mobClass == null) mobClass = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat.class;
		int kind = Random.Int(3);
		if (kind == 0) {
			amulet.nerfs.add(mobClass.getName() + "|hp|" + Random.IntRange(2, 10));
		} else if (kind == 1) {
			amulet.nerfs.add(mobClass.getName() + "|atk|" + Random.IntRange(1, 4));
		} else {
			amulet.nerfs.add(mobClass.getName() + "|def|" + Random.IntRange(1, 5));
		}
		com.shatteredpixel.shatteredpixeldungeon.utils.GLog.p(Messages.get(DarkAmulet.class, "nerf", mobClass.getSimpleName()));
	}

	public static void applyNerfOnNotice(Mob mob) {
		if (mob == null || Dungeon.hero == null) return;
		DarkAmulet amulet = Dungeon.hero.belongings.getItem(DarkAmulet.class);
		if (amulet == null || !SuperTrinketSystem.enabled() || !amulet.isActiveCopy()) return;
		if (mob.buff(NerfBuff.class) != null) return;
		int hpPct = 0, atk = 0, def = 0;
		for (String s : amulet.nerfs) {
			String[] p = s.split("\\|");
			if (p.length != 3 || !p[0].equals(mob.getClass().getName())) continue;
			int v = Integer.parseInt(p[2]);
			if ("hp".equals(p[1])) hpPct += v;
			else if ("atk".equals(p[1])) atk += v;
			else if ("def".equals(p[1])) def += v;
		}
		if (hpPct <= 0 && atk <= 0 && def <= 0) return;
		int hpReduce = Math.min(mob.HP - 1, Math.max(0, Math.round(mob.HT * hpPct / 100f)));
		if (hpReduce > 0) {
			mob.HP -= hpReduce;
			mob.HT = Math.max(1, mob.HT - hpReduce);
		}
		NerfBuff b = Buff.affect(mob, NerfBuff.class);
		b.atk = atk;
		b.def = def;
		if (mob.sprite != null) {
			String text = (hpPct > 0 ? Messages.get(DarkAmulet.class, "hp_down") : "")
					+ (atk > 0 ? Messages.get(DarkAmulet.class, "atk_down") : "")
					+ (def > 0 ? Messages.get(DarkAmulet.class, "def_down") : "");
			if (!text.isEmpty()) mob.sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.NEGATIVE, text);
		}
	}

	public static class NerfBuff extends Buff {
		public int atk = 0;
		public int def = 0;

		@Override
		public boolean act() {
			spend(1f);
			return true;
		}

		private static final String ATK = "atk";
		private static final String DEF = "def";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(ATK, atk);
			bundle.put(DEF, def);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			atk = bundle.getInt(ATK);
			def = bundle.getInt(DEF);
		}
	}

	private static final String KILLS = "kills";
	private static final String LAST_FLOOR = "last_floor";
	private static final String NERFS = "nerfs";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(KILLS, kills);
		bundle.put(LAST_FLOOR, lastFloor);
		bundle.put(NERFS, nerfs.toArray(new String[0]));
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		kills = bundle.getInt(KILLS);
		lastFloor = bundle.getInt(LAST_FLOOR);
		nerfs.clear();
		if (bundle.contains(NERFS)) {
			for (String s : bundle.getStringArray(NERFS)) if (s != null && !s.isEmpty()) nerfs.add(s);
		}
	}
}
