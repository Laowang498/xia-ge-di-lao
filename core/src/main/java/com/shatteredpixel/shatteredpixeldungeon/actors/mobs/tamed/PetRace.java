/*
 * 宝可梦模式·怪物族群（文字标签，不改变战斗逻辑）
 *
 * 场景物/装饰/不可影响对象不算族群：带 OBJECT / STATIC / IMMOVABLE / UNSELECTABLE
 * 的单位在捕获入口就会被排除。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;

import java.util.Locale;

public enum PetRace {

	RAT("老鼠类"),
	SLIME("史莱姆类"),
	BEASTMAN("兽人类"),
	BAT("蝙蝠类"),
	UNDEAD("亡灵类"),
	ARTHROPOD("节肢类"),
	PLANT("植物类"),
	CONSTRUCT("构装类"),
	DEMON("恶魔类"),
	ELEMENTAL("元素类"),
	HUMAN("人类/强盗类"),
	BEAST("野兽类"),
	BOSS("首领/异形"),
	NONE("未归类");

	public final String cn;

	PetRace( String cn ){
		this.cn = cn;
	}

	public static PetRace of( Mob mob ){
		if (mob == null) return NONE;

		//场景物/装饰/不可影响对象不是族群
		if (mob.properties().contains( Char.Property.OBJECT )
				|| mob.properties().contains( Char.Property.STATIC )
				|| mob.properties().contains( Char.Property.IMMOVABLE )
				|| mob.properties().contains( Char.Property.UNSELECTABLE )){
			return NONE;
		}

		if (mob.properties().contains( Char.Property.BOSS )) return BOSS;
		if (mob.properties().contains( Char.Property.UNDEAD )) return UNDEAD;
		if (mob.properties().contains( Char.Property.DEMONIC )) return DEMON;
		if (mob.properties().contains( Char.Property.INORGANIC )) return CONSTRUCT;

		String n = mob.getClass().getSimpleName().toLowerCase( Locale.ROOT );

		//堵门肌肉男、木桩、冰墙/冰块、土堆按场景处理
		if (n.contains( "muscleguard" ) || n.contains( "woodenplank" )
				|| n.contains( "iceblock" ) || n.contains( "giantice" )
				|| n.contains( "dirtmound" )){
			return NONE;
		}

		//亡灵类先判：ZombieDog / VampireCountBat 这类带其它关键词的也归亡灵
		if (n.contains( "zombie" ) || n.contains( "skeleton" ) || n.contains( "wraith" )
				|| n.contains( "ghoul" ) || n.contains( "necromancer" ) || n.contains( "vampire" )
				|| n.contains( "undead" )) return UNDEAD;

		if (n.contains( "rat" ) || n.contains( "albino" )) return RAT;
		if (n.contains( "slime" ) || n.contains( "goo" ) || n.contains( "acidic" )) return SLIME;

		if (n.contains( "gnoll" ) || n.contains( "goblin" ) || n.contains( "brute" )
				|| n.contains( "shaman" ) || n.contains( "orc" )) return BEASTMAN;

		if (n.contains( "bat" )) return BAT;

		if (n.contains( "crab" ) || n.contains( "scorpio" ) || n.contains( "spinner" )
				|| n.contains( "cockroach" ) || n.contains( "centipede" ) || n.contains( "bee" )
				|| n.contains( "swarm" ) || n.contains( "headcrab" ) || n.contains( "blackegg" )) return ARTHROPOD;

		if (n.contains( "piranha" ) || n.contains( "plant" ) || n.contains( "tendril" )
				|| n.contains( "rot" ) || n.contains( "fungal" ) || n.contains( "flower" )) return PLANT;

		if (n.contains( "golem" ) || n.contains( "statue" ) || n.contains( "dm1" ) || n.contains( "dm2" )
				|| n.contains( "dm3" ) || n.contains( "darkbot" ) || n.contains( "darkflyer" )
				|| n.contains( "darkwalker" ) || n.contains( "darkshield" ) || n.contains( "darkwar" )
				|| n.contains( "vaultguard" ) || n.contains( "pylon" ) || n.contains( "crystalspire" )
				|| n.contains( "crystalguardian" ) || n.contains( "obsidian" ) || n.contains( "mimic" )
				|| n.contains( "bombminion" ) || n.contains( "lantern" ) || n.contains( "finalegate" )
				|| n.contains( "earthguard" ) || n.contains( "buildingunit" )) return CONSTRUCT;

		if (n.contains( "demon" ) || n.contains( "ripper" ) || n.contains( "succubus" )
				|| n.contains( "eye" )) return DEMON;

		if (n.contains( "elemental" ) || n.contains( "wisp" ) || n.contains( "tesla" )
				|| n.contains( "hurricane" ) || n.contains( "chaos" )) return ELEMENTAL;

		if (n.contains( "bear" ) || n.contains( "turkey" ) || n.contains( "sheep" )
				|| n.contains( "snake" ) || n.contains( "bigfoot" ) || n.contains( "turtle" )
				|| n.contains( "snowegg" )) return BEAST;

		if (n.contains( "guard" ) || n.contains( "bandit" ) || n.contains( "thief" )
				|| n.contains( "raider" ) || n.contains( "monk" ) || n.contains( "senior" )
				|| n.contains( "fist" ) || n.contains( "mage" ) || n.contains( "warlock" )
				|| n.contains( "witch" ) || n.contains( "elf" ) || n.contains( "evil" )
				|| n.contains( "dwarf" ) || n.contains( "justice" ) || n.contains( "assassin" )
				|| n.contains( "hilo" ) || n.contains( "eino" ) || n.contains( "villager" )
				|| n.contains( "muscle" )) return HUMAN;

		return NONE;
	}
}
