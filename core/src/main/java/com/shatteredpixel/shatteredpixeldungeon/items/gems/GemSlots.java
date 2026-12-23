package com.shatteredpixel.shatteredpixeldungeon.items.gems;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collection;

public class GemSlots implements Bundlable {

	public interface HasGemSlots {
		GemSlots gemSlots();
	}

	public static final int MAX_CAPACITY = 3;

	public int capacity = 0;
	public final ArrayList<Gem> gems = new ArrayList<>();

	public GemSlots() {
		this(0);
	}

	public GemSlots(int capacity) {
		this.capacity = Math.max(0, Math.min(MAX_CAPACITY, capacity));
	}

	public void initRandom() {
		if (gems.isEmpty()) capacity = Random.IntRange(0, MAX_CAPACITY);
	}

	public void ensureCapacity(int cap) {
		this.capacity = Math.max(0, Math.min(MAX_CAPACITY, cap));
	}

	public int usedCount() {
		return gems.size();
	}

	public int emptyCount() {
		return Math.max(0, capacity - gems.size());
	}

	public boolean canSocket() {
		return capacity > 0 && gems.size() < capacity;
	}

	public int firstEmptyIndex() {
		return canSocket() ? gems.size() : -1;
	}

	public boolean socket(Gem gem) {
		if (gem == null || !canSocket() || gems.contains(gem)) return false;
		gem.cursedKnown = gem.cursedKnown || gem.cursed;
		gems.add(gem);
		return true;
	}

	public Gem removeAt(int index) {
		if (index < 0 || index >= gems.size()) return null;
		return gems.remove(index);
	}

	// Called only when transmutation replaces the original item.
	public void transferTo(Item replacement, Hero hero) {
		GemSlots target = of(replacement);
		if (target == this) return;
		if (target == null || target.hasAnyGem()) {
			removeAllToHero(hero);
			return;
		}
		target.capacity = capacity;
		target.gems.addAll(gems);
		gems.clear();
	}

	public void removeAllToHero(Hero hero) {
		if (hero == null || gems.isEmpty()) return;
		ArrayList<Gem> copy = new ArrayList<>(gems);
		gems.clear();
		for (Gem g : copy) {
			if (g == null) continue;
			if (!g.collect(hero.belongings.backpack)) {
				if (Dungeon.level != null) {
					Dungeon.level.drop(g, hero.pos);
				}
			}
		}
		Item.updateQuickslot();
	}

	public boolean hasAnyGem() {
		return !gems.isEmpty();
	}

	public boolean hasNonCursedGem() {
		for (Gem g : gems) {
			if (g != null && !g.cursed) return true;
		}
		return false;
	}

	public boolean hasCursedGem() {
		for (Gem g : gems) {
			if (g != null && g.cursed) return true;
		}
		return false;
	}

	public static boolean supportsGems(Item item) {
		return item instanceof MeleeWeapon || item instanceof Armor || item instanceof Artifact;
	}

	public static GemSlots of(Item item) {
		if (item instanceof HasGemSlots) {
			return ((HasGemSlots) item).gemSlots();
		}
		return null;
	}

	public String formatInfoSection() {
		if (capacity <= 0) return "";
		StringBuilder sb = new StringBuilder();
		sb.append(Gem.msg("slots_header", "宝石槽位 (%d/%d)", gems.size(), capacity));
		for (int i = 0; i < capacity; i++) {
			sb.append("\n");
			int slotNum = i + 1;
			if (i < gems.size() && gems.get(i) != null) {
				Gem g = gems.get(i);
				if (!g.isKnown()) {
					sb.append(Gem.msg("slot_unknown", "[槽位 %d] ？？？(未鉴定)", slotNum));
					if (g.cursed && g.cursedKnown) sb.append(" ").append(Gem.msg("slot_cursed_tag", "[诅咒]"));
				} else {
					String lvText = g.levelKnown && g.level() > 0 ? " +" + g.level() : "";
					String curseText = g.cursed && g.cursedKnown ? " " + Gem.msg("slot_cursed_tag", "[诅咒]") : "";
					sb.append(Gem.msg("slot_filled", "[槽位 %d] %s%s%s", slotNum, g.name(), lvText, curseText));
				}
			} else {
				sb.append(Gem.msg("slot_empty", "[槽位 %d] 空槽", slotNum));
			}
		}
		return sb.toString();
	}

	public static String effectInfo(Gem gem, Item host, Hero hero) {
		if (gem == null) return "";
		if (!gem.isIdentified()) return Gem.msg("slot_hidden", "鉴定前隐藏效果");
		boolean cursed = gem.cursed && gem.cursedKnown;
		int tier = gem.effectTier();
		String effect;
		if (gem instanceof NormalGems.JadeGem) {
			effect = cursed ? "调息时持续损失生命" : "静止50回合回复200点生命，移动中断";
		} else if (gem instanceof HighGems.SupremeCrystalGem) {
			effect = cursed ? "晶壁脆弱，无法有效反弹伤害" : "晶壁持续2回合，抵挡并反弹伤害，结束时驱散周围3格气体。期间无法直接攻击外部，投掷的药水在原地碎裂。";
		} else if (gem instanceof NormalGems.SapphireGem) {
			int turns = tier == 1 ? 3 : tier == 2 ? 5 : 8;
			effect = "本件主动冷却 " + (cursed ? "+" : "-") + turns + " 回合";
			if (host instanceof Artifact) effect += "，神器充能量 " + (cursed ? "-" : "+") + turns + "%";
			if (tier == 3 && !cursed) effect += "\n武器技能返还10%冷却（不叠加）";
		} else if (gem instanceof NormalGems.EmeraldGem) {
			effect = "生命上限 " + (cursed ? "-" : "+") + (tier * 5);
			if (tier == 3 && !cursed) effect += "\n非饥饿且脱战时，每5回合恢复1点生命";
		} else if (gem instanceof NormalGems.RubyGem) {
			int damage = tier == 1 ? 2 : tier == 2 ? 3 : 5;
			effect = "攻击伤害 " + (cursed ? "-" : "+") + damage;
			if (tier == 3 && !cursed && host instanceof MeleeWeapon) effect += "，武器暴击率 +15%";
		} else {
			effect = gem.effectDesc(tier, cursed);
		}
		if (!gem.isActiveGem()) return effect;
		String state;
		if (hero == null || !host.isEquipped(hero)) {
			state = Gem.msg("slot_unequipped", "未装备");
		} else if (GemActiveSkill.getActiveGem(hero) != gem) {
			state = Gem.msg("slot_inactive", "其他主动宝石优先");
		} else {
			int remaining = GemActiveSkill.cooldownRemaining(hero, gem);
			state = remaining > 0 ? Gem.msg("slot_remaining", "剩余 %d 回合", remaining)
					: Gem.msg("slot_ready", "主动可用");
		}
		int cooldown = Math.max(1, gem.activeCooldown() - GemEffects.sapphireCdReduction(host));
		return effect + "\n" + state + " · " + Gem.msg("slot_cooldown", "冷却 %d 回合", cooldown);
	}

	private static final String CAPACITY = "gem_slots_cap";
	private static final String GEMS = "gem_slots_list";

	@Override
	public void storeInBundle(Bundle bundle) {
		if (capacity <= 0 && gems.isEmpty()) return;
		bundle.put(CAPACITY, capacity);
		if (!gems.isEmpty()) {
			bundle.put(GEMS, gems);
		}
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		gems.clear();
		capacity = bundle.contains(CAPACITY) ? Math.max(0, Math.min(MAX_CAPACITY, bundle.getInt(CAPACITY))) : 0;
		if (bundle.contains(GEMS)) {
			Collection<Bundlable> list = bundle.getCollection(GEMS);
			if (list != null) {
				for (Bundlable b : list) {
					if (b instanceof Gem) {
						gems.add((Gem) b);
					}
				}
			}
		}
		if (gems.size() > capacity) {
			capacity = Math.min(MAX_CAPACITY, gems.size());
		}
	}
}
