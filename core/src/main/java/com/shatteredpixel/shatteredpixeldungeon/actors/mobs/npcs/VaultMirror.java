/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.DarkWand;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.VaultMirrorSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTitledMessage;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

public class VaultMirror extends NPC {

	{
		spriteClass = VaultMirrorSprite.class;

		properties.add(Property.IMMOVABLE);
		properties.add(Property.OBJECT);
	}

	@Override
	protected void throwItems() {
		Heap heap = Dungeon.level.heaps.get( pos );
		if (heap != null) {
			Dungeon.level.drop( heap.pickUp(), pos+Dungeon.level.width() ).sprite.drop( pos );
		}
	}

	public Item reward = null;

	@SuppressWarnings({"unchecked"})
	public void createReward(HeroClass cls){
		//we create a new generator here as some heroes call RNG here and some don't
		Random.pushGenerator(Random.Long());
			switch (cls) {
				case WARRIOR:
					reward = new BrokenSeal().upgrade().identify(false);
					((BrokenSeal)reward).setGlyph(Armor.Glyph.random());
					break;
				case MAGE:
					//2026-11-12 根查：黑镜不得给出任何职业的初始武器（玩家口径，与宝库战利品/嬗变池同款）。
					//法师原为 MagesStaff（法师初始武器）副本 → 改为独立的魔法飞弹法杖（法杖主题、非初始）
					reward = new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile().upgrade(3).identify(false);
					break;
				case ROGUE:
					reward = new CloakOfShadows().upgrade(8).identify(false);
					((CloakOfShadows) reward).directCharge(8);
					break;
				case HUNTRESS:
					//2026-11-12 根查：原为 SpiritBow（女猎手初始武器，艺术家分支显示「大狙」）副本 → 改为弩（远程主题、非初始）
					reward = new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Crossbow().upgrade(3).identify(false);
					((MeleeWeapon)reward).enchant();
					break;
				case DUELIST:
					reward = new MirrorSword().upgrade(3).identify(false);
					((MeleeWeapon)reward).enchant();
					break;
				case CLERIC:
					reward = new HolyTome().upgrade(8).identify(false);
					((HolyTome) reward).directCharge(8);
					break;
				case STRONGMAN:
					//2026-11-12 根查：原为 BoxingGloves（大力士初始武器）副本 → 改为格斗手套（5阶、非初始、主题一致）
					reward = new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Gauntlet().upgrade(8).identify(false);
					break;
				case NECROMANCER:
					//2026-11-12 根查：原为 DarkStaff（亡灵法师初始武器）副本 → 改为独立的黑暗法杖（亡灵主题、非初始）。
					//DarkWand 是 DamageWand 子类，可独立使用
					reward = new DarkWand().upgrade(8).identify(false);
					break;
				case ZEALOT:
					//2026-11-12 根查：阶段A的 Dagger 占位残留（Dagger 是盗贼初始武器！）→ 改为刺客之刃（狂徒暗杀主题、非初始非门控）
					reward = new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AssassinsBlade().upgrade(8).identify(false);
					break;
				case ELEMENTAL_ELF:
					//元素精灵：元素魔杖（背包施法道具）
					reward = new com.shatteredpixel.shatteredpixeldungeon.items.wands.ElementalWand().upgrade(8).identify(false);
					break;
				case KNIGHT:
					//骑士：专属骑士盔甲（黑镜给予本职业标志性装备，与其它职业口径一致）
					reward = new com.shatteredpixel.shatteredpixeldungeon.items.armor.KnightArmor().upgrade(8).identify(false);
					break;
				case JIANXIAN:
					//剑仙：5阶板甲（2026-10-27 玩家口径：黑镜不得给出英雄甲——剑仙甲是王冠赋能的进阶奖励，
					//且英雄甲不是 unique，评分≥4000 时能被逃脱棱晶带出宝库永久获得，故改为普通 T5 护甲）
					reward = new com.shatteredpixel.shatteredpixeldungeon.items.armor.PlateArmor().upgrade(8).identify(false);
					break;
			}
		Random.popGenerator();
	}

	@Override
	public boolean interact(Char c) {
		if (c instanceof Hero) {
			ShatteredPixelDungeon.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					if (reward != null) {

						String sceneText = Messages.get(VaultMirror.class, "approach") + "\n\n";
						switch (((Hero) c).heroClass){
							case WARRIOR:
								sceneText += Messages.get(VaultMirror.class, "scene_warrior");
								break;
							case MAGE:
								sceneText += Messages.get(VaultMirror.class, "scene_mage");
								break;
							case ROGUE:
								sceneText += Messages.get(VaultMirror.class, "scene_rogue");
								break;
							case HUNTRESS:
								sceneText += Messages.get(VaultMirror.class, "scene_huntress");
								break;
							case DUELIST:
								sceneText += Messages.get(VaultMirror.class, "scene_duelist");
								break;
							case CLERIC:
								sceneText += Messages.get(VaultMirror.class, "scene_cleric");
								break;
							case NECROMANCER:
								sceneText += Messages.get(VaultMirror.class, "scene_necromancer");
								break;
							case ZEALOT:
								sceneText += Messages.get(VaultMirror.class, "scene_zealot");
								break;
							case ELEMENTAL_ELF:
								sceneText += Messages.get(VaultMirror.class, "scene_elemental_elf");
								break;
							case KNIGHT:
								sceneText += Messages.get(VaultMirror.class, "scene_knight");
								break;
							case JIANXIAN:
								sceneText += Messages.get(VaultMirror.class, "scene_jianxian");
								break;
							case STRONGMAN:
								sceneText += Messages.get(VaultMirror.class, "scene_strongman");
								break;
						}
						sceneText += "\n\n" + Messages.get(VaultMirror.class, "scene_final");

						GameScene.show(new WndOptions(sprite(),
								Messages.titleCase(name()),
								sceneText,
								Messages.get(VaultMirror.class, "take")) {
							@Override
							protected void onSelect(int index) {
								super.onSelect(index);
								if (index == 0) {
									GameScene.show(new WndTitledMessage(sprite(), Messages.titleCase(name()), Messages.get(VaultMirror.class, "scene_take")));
									if (reward.doPickUp((Hero) c)) {
										GLog.i( Messages.capitalize(Messages.get(Dungeon.hero, "you_now_have", reward.name())) );
									} else {
										Dungeon.level.drop(reward, c.pos).sprite.drop();
									}
									Imp.Quest.mirrorUsed = true;
									reward = null;
								}
							}
						});
					} else {
						GameScene.show(new WndTitledMessage(sprite(), Messages.titleCase(name()), Messages.get(VaultMirror.class, "scene_nothing")));
					}
				}
			});
		}
		return false;
	}

	@Override
	public int defenseSkill( Char enemy ) {
		return INFINITE_EVASION;
	}

	@Override
	public void damage( int dmg, Object src ) {
		//do nothing
	}

	@Override
	public boolean add( Buff buff ) {
		return false;
	}

	@Override
	public boolean reset() {
		return true;
	}

	private static final String REWARD = "reward";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		if (reward != null) {
			bundle.put(REWARD, reward);
		}
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains(REWARD)){
			reward = (Item) bundle.get(REWARD);
		}
	}

	public static class MirrorSword extends Greatsword {

		{
			//cannot be taken out of the vault
			unique = true;
		}

	}

}
