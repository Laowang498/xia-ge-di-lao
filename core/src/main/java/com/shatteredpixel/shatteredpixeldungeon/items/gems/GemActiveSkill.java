package com.shatteredpixel.shatteredpixeldungeon.items.gems;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DragonBlade;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

public final class GemActiveSkill {

	private GemActiveSkill() {}

	/**
	 * Active gem exclusivity: scans Weapon -> Armor -> Artifact in order;
	 * returns the first active gem encountered, or null.
	 */
	public static Gem getActiveGem(Hero hero) {
		if (hero == null || hero.belongings == null) return null;
		for (Item item : GemEffects.equippedHosts(hero)) {
			GemSlots slots = GemSlots.of(item);
			if (slots == null) continue;
			for (Gem g : slots.gems) {
				if (g != null && g.isActiveGem()) {
					return g;
				}
			}
		}
		return null;
	}

	public static int cooldownRemaining(Hero hero, Gem gem) {
		if (hero == null || gem == null) return 0;
		GemBuffs.GemCooldowns cds = hero.buff(GemBuffs.GemCooldowns.class);
		return cds != null ? cds.remaining(gem.gemKey()) : 0;
	}

	public static int adjustedCooldown(Hero hero, Gem gem) {
		if (gem == null) return 0;
		int base = gem.activeCooldown();
		int reduction = 0;
		for (Item host : GemEffects.equippedHosts(hero)) {
			if (host != null && GemEffects.gemsOnItem(host).contains(gem)) {
				reduction = GemEffects.sapphireCdReduction(host);
				break;
			}
		}
		return Math.max(1, base - reduction);
	}

	public static boolean isReady(Hero hero, Gem gem) {
		return gem != null && cooldownRemaining(hero, gem) <= 0;
	}

	private static boolean canCastGemSkill(Hero hero) {
		if (hero == null || !hero.isAlive()) return false;
		if (Silence.isSilenced(hero)) {
			GLog.w(Messages.get(Silence.class, "no_skill"));
			return false;
		}
		if (DragonBlade.isHeroControlled(hero)) {
			GLog.w(Messages.get(DragonBlade.class, "controlled"));
			return false;
		}
		return true;
	}

	public static boolean triggerActiveGem(Hero hero) {
		if (!canCastGemSkill(hero)) return false;
		Gem gem = getActiveGem(hero);
		if (gem == null) {
			GLog.w(Gem.msg("no_active_gem", "当前装备没有可激活的主动宝石。"));
			return false;
		}
		int rem = cooldownRemaining(hero, gem);
		if (rem > 0) {
			GLog.w(Gem.msg("active_gem_cd", "%s 冷却中，还需 %d 回合。", gem.name(), rem));
			return false;
		}
		if (gem instanceof NormalGems.WindGem) {
			return triggerWind(hero, gem);
		} else if (gem instanceof NormalGems.JadeGem) {
			return triggerJade(hero, gem, false);
		} else if (gem instanceof HighGems.PrismGem) {
			return triggerPrism(hero, gem);
		} else if (gem instanceof HighGems.SupremeCrystalGem) {
			return triggerSupreme(hero, gem, false);
		}
		return false;
	}

	private static void applyCooldown(Hero hero, Gem gem) {
		GemBuffs.GemCooldowns cds = Buff.affect(hero, GemBuffs.GemCooldowns.class);
		cds.set(gem.gemKey(), adjustedCooldown(hero, gem));
	}

	public static boolean triggerWind(final Hero hero, final Gem gem) {
		if (hero == null || gem == null) return false;
		if (!isReady(hero, gem)) {
			GLog.w(Gem.msg("active_gem_cd", "%s 冷却中，还需 %d 回合。", gem.name(), cooldownRemaining(hero, gem)));
			return false;
		}
		GameScene.selectCell(new CellSelector.Listener() {
			@Override
			public void onSelect(Integer cell) {
				if (cell == null || Dungeon.level == null) return;
				if (!canCastGemSkill(hero) || getActiveGem(hero) != gem) return;
				if (!Dungeon.level.heroFOV[cell]) {
					GLog.w(Gem.msg("target_not_visible", "只能选择视野内的目标！"));
					return;
				}
				Char target = Actor.findChar(cell);
				if (target == null) {
					GLog.w(Gem.msg("target_empty", "该位置没有可选中的角色。"));
					return;
				}
				if (gem.cursed) {
					target = hero;
				}
				if (target.properties().contains(Char.Property.BOSS)
						|| target.isImmune(GemBuffs.TornadoFlight.class)) {
					GLog.w(Gem.msg("wind_immune", "%s 免疫旋风吹飞！", target.name()));
					return;
				}
				int lv = gem.effectTier();
				int turns = lv == 1 ? 5 : (lv == 2 ? 7 : 9);
				boolean grantLanding = lv >= 3 && !gem.cursed;
				Buff.affect(target, GemBuffs.TornadoFlight.class).set(turns, grantLanding);
				Sample.INSTANCE.play(Assets.Sounds.BLAST, 0.8f, 1.4f);
				CellEmitter.center(target.pos).burst(Speck.factory(Speck.JET), 10);
				if (target.sprite != null) {
					target.sprite.showStatus(CharSprite.NEUTRAL, Gem.msg("wind_blown", "旋风吹飞!"));
				}
				applyCooldown(hero, gem);
				hero.spendAndNext(1f);
			}

			@Override
			public String prompt() {
				return Gem.msg("wind_prompt", "选择视野内要吹飞的目标（含自身）");
			}
		});
		return true;
	}

	public static boolean triggerJade(Hero hero, Gem gem, boolean fromBag) {
		if (hero == null || gem == null) return false;
		if (fromBag ? !hero.belongings.backpack.contains(gem) : getActiveGem(hero) != gem) return false;
		if (!fromBag && !isReady(hero, gem)) {
			GLog.w(Gem.msg("active_gem_cd", "%s 冷却中，还需 %d 回合。", gem.name(), cooldownRemaining(hero, gem)));
			return false;
		}
		GemBuffs.JadeRegen regen = Buff.affect(hero, GemBuffs.JadeRegen.class);
		regen.start(hero, gem.cursed);
		Sample.INSTANCE.play(Assets.Sounds.CHARMS);
		if (hero.sprite != null) {
			hero.sprite.emitter().burst(Speck.factory(Speck.HEALING), 6);
		}
		GLog.p(gem.cursed
				? Gem.msg("jade_start_cursed", "受诅咒影响，翡翠调息反而开始侵蚀你的生机！")
				: Gem.msg("jade_start", "开始翡翠调息：50回合内恢复200点生命，移动将中断。"));
		if (fromBag) {
			gem.detach(hero.belongings.backpack);
		} else {
			applyCooldown(hero, gem);
		}
		hero.spendAndNext(1f);
		return true;
	}

	public static boolean triggerPrism(final Hero hero, final Gem gem) {
		if (hero == null || gem == null) return false;
		if (!isReady(hero, gem)) {
			GLog.w(Gem.msg("active_gem_cd", "%s 冷却中，还需 %d 回合。", gem.name(), cooldownRemaining(hero, gem)));
			return false;
		}
		GameScene.selectCell(new CellSelector.Listener() {
			@Override
			public void onSelect(Integer cell) {
				if (cell == null || Dungeon.level == null) return;
				if (!canCastGemSkill(hero) || getActiveGem(hero) != gem) return;
				if (!Dungeon.level.heroFOV[cell]) {
					GLog.w(Gem.msg("target_not_visible", "只能选择视野内的目标！"));
					return;
				}
				final Char target = Actor.findChar(cell);
				if (target == null || target == hero || target.alignment == hero.alignment) {
					GLog.w(Gem.msg("prism_need_enemy", "请选择一名可见敌人。"));
					return;
				}
				final Ballistica bolt = new Ballistica(hero.pos, cell, Ballistica.MAGIC_BOLT);
				if (gem.cursed) {
					applyCooldown(hero, gem);
					hero.busy();
					CursedWand.cursedZap(gem, hero, bolt, new Callback() {
						@Override
						public void call() {
							hero.spendAndNext(1f);
						}
					});
					return;
				}
				if (hero.sprite != null && hero.sprite.parent != null && target.sprite != null) {
					hero.sprite.zap(target.pos);
					hero.sprite.parent.add(new Beam.LightRay(hero.sprite.center(), target.sprite.center()));
					MagicMissile.boltFromChar(hero.sprite.parent, MagicMissile.RAINBOW, hero.sprite, target.pos, null);
				}
				Sample.INSTANCE.play(Assets.Sounds.ZAP);
				int lv = gem.effectTier();
				int min = lv == 1 ? 3 : (lv == 2 ? 4 : 5);
				int max = lv == 1 ? 6 : (lv == 2 ? 7 : 8);
				float herbMult = GemEffects.consumeHerbMagicMult(hero);
				for (int i = 0; i < 3; i++) {
					if (!target.isAlive()) break;
					int elem = Random.Int(4);
					int dmg = Math.max(1, Math.round(Random.NormalIntRange(min, max) * herbMult));
					Object src;
					if (elem == 0) {
						src = new WandOfFireblast();
						if (Random.Float() < 0.25f) Buff.affect(target, Burning.class).reignite(target, 2f);
					} else if (elem == 1) {
						src = new WandOfFrost();
						Buff.prolong(target, Chill.class, 2f);
					} else if (elem == 2) {
						src = new WandOfLightning();
					} else {
						src = Poison.class;
						if (Random.Float() < 0.25f) Buff.affect(target, Poison.class).set(2f);
					}
					dmg = GemEffects.applyWitherMultiplier(hero, target, dmg);
					target.damage(dmg, src);
				}
				applyCooldown(hero, gem);
				hero.spendAndNext(1f);
			}

			@Override
			public String prompt() {
				return Gem.msg("prism_prompt", "选择视野内要发射彩虹光束的敌人");
			}
		});
		return true;
	}

	public static boolean triggerSupreme(Hero hero, Gem gem, boolean fromBag) {
		if (hero == null || gem == null) return false;
		if (fromBag ? !hero.belongings.backpack.contains(gem) : getActiveGem(hero) != gem) return false;
		if (!fromBag && !isReady(hero, gem)) {
			GLog.w(Gem.msg("active_gem_cd", "%s 冷却中，还需 %d 回合。", gem.name(), cooldownRemaining(hero, gem)));
			return false;
		}
		GemBuffs.SupremeBarrier barrier = Buff.affect(hero, GemBuffs.SupremeBarrier.class);
		barrier.start(gem.cursed);
		Sample.INSTANCE.play(Assets.Sounds.CHARGEUP);
		if (hero.sprite != null) {
			hero.sprite.emitter().burst(Speck.factory(Speck.LIGHT), 12);
		}
		GLog.p(gem.cursed
				? Gem.msg("supreme_start_cursed", "受诅咒影响，至臻晶壁变得极其脆弱！")
				: Gem.msg("supreme_start", "至臻晶壁展开！2回合内反弹一切伤害，结束时驱散3格内气体。"));
		if (fromBag) {
			gem.detach(hero.belongings.backpack);
		} else {
			applyCooldown(hero, gem);
		}
		hero.spendAndNext(1f);
		return true;
	}
}
