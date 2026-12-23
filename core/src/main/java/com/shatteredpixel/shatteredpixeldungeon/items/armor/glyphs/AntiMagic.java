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

package com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hex;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.ElementalStrike;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.mage.ElementalBlast;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.mage.WarpBeacon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.GuidingLight;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyLance;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.HolyWeapon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Judgement;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Smite;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.Sunray;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.AcidZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalScorpion;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalWisp;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Eye;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HornedSheep;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Shaman;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Warlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Witch;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogFist;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ChaliceOfBlood;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.ArcaneBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.HolyBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRetribution;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfPsionicBlast;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.DarkWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.ElementalWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfDisintegration;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLivingEarth;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfPrismaticLight;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfTransfusion;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blazing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Crystal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Grim;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Shocking;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.HolyDart;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisintegrationTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrimTrap;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.utils.Random;

import java.util.HashSet;

@SuppressWarnings({"rawtypes"})
public class AntiMagic extends Armor.Glyph {

	private static ItemSprite.Glowing TEAL = new ItemSprite.Glowing( 0x88EEFF );
	
	public static final HashSet<Class> RESISTS = new HashSet<>();
	static {
		//唤魔法师·尖刺波：按魔法伤害结算（魔法减免 / 魔法飘字）
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SpellcallerNecromancer.SpikeMagic.class );
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuYin.WrathMagic.class );
		RESISTS.add( MagicalSleep.class );
		RESISTS.add( Charm.class );
		RESISTS.add( Weakness.class );
		RESISTS.add( Vulnerable.class );
		RESISTS.add( Hex.class );
		RESISTS.add( Degrade.class );
		
		RESISTS.add( DisintegrationTrap.class );
		RESISTS.add( GrimTrap.class );

		RESISTS.add( ArcaneBomb.class );
		RESISTS.add( HolyBomb.HolyDamage.class );
		RESISTS.add( ScrollOfRetribution.class );
		RESISTS.add( ScrollOfPsionicBlast.class );
		RESISTS.add( ScrollOfTeleportation.class );
		RESISTS.add( HolyDart.class );
		RESISTS.add(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver.DoorBolt.class);
		RESISTS.add(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CaptiveHand.Bolt.class);

		RESISTS.add( GuidingLight.class );
		RESISTS.add( HolyWeapon.class );
		RESISTS.add( Sunray.class );
		RESISTS.add( HolyLance.class );
		RESISTS.add( Smite.class );
		RESISTS.add( Judgement.class );

		RESISTS.add( ElementalBlast.class );
		RESISTS.add( CursedWand.class );
		RESISTS.add( WandOfBlastWave.class );
		RESISTS.add( WandOfDisintegration.class );
		RESISTS.add( WandOfFireblast.class );
		RESISTS.add( WandOfFrost.class );
		RESISTS.add( WandOfLightning.class );
		//词条挑战·防具技能词条「电爆」(66)：电流伤害源，登记后天然被识别为魔法伤害
		//（法术增幅/珠光护手/魔抗走既有通道；电流元素抗性另由 RingOfElements.RESISTS 的 Electricity 覆盖）
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixArmorSkillFuncs.AffixShockSource.class );
		RESISTS.add( WandOfLivingEarth.class );
		RESISTS.add( WandOfMagicMissile.class );
		RESISTS.add( WandOfPrismaticLight.class );
		RESISTS.add( WandOfTransfusion.class );
		RESISTS.add( WandOfWarding.Ward.class );
		RESISTS.add( DarkWand.class );
		RESISTS.add( ElementalWand.class );
		//元素之石：其一切魔法伤害统一走魔法口径（珠光护手/法术增幅/反魔法符文均识别）
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ElementalStone.class );
		//元素之石·火：火焰直接伤害专用标记源（显示火焰图标 + 走魔法口径）
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs.FireDamage.class );

		RESISTS.add( ChaliceOfBlood.class );

		RESISTS.add( ElementalStrike.class );
		RESISTS.add( Blazing.class );
		RESISTS.add( Shocking.class );
		RESISTS.add( Grim.class );
		RESISTS.add( Crystal.class );

		RESISTS.add( WarpBeacon.class );

		//传奇天赋（彗星/艾黎）的魔法伤害标记
		RESISTS.add( LegendTalentFuncs.LegendMagic.class );

		//恶魔法师·死亡弹幕魔弹（按魔法伤害显示/减免；增幅与暴击由 EvilMageFuncs 手动结算）
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs.DeathBarrageMagic.class );

		//完美机甲：魔法光球爆炸 / 机甲激光与射线（魔法伤害源）
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PerfectMechaBoss.MechaMagic.class );
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PerfectMechaOrb.OrbMagic.class );

		RESISTS.add( DM100.LightningBolt.class );
		//地牢对弈 BOSS 魔法弹（ChessBossMob 远程施法）：魔法伤害，吃法术增幅与魔法减免
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ChessBossMob.ChessBossBolt.class );
		//地牢之奕：水晶螃蟹反弹 / 冰霜史莱姆 2★+ 寒冰地带 / 法师开战魔法飞弹（吃法术增幅与魔抗）
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.CrystalReflectMagic.class );
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.FrostZoneMagic.class );
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.ChessClassBonus.MageOpeningMissile.class );
		RESISTS.add( HornedSheep.LightningBolt.class );
		RESISTS.add( Shaman.EarthenBolt.class );
		RESISTS.add( AcidZombie.AcidSpit.class );
		RESISTS.add( Witch.Magic.class );          //女巫魔法弹（此前漏注册，导致魔法防御不生效）
		RESISTS.add( CrystalScorpion.CrystalLaser.class );
		RESISTS.add( CrystalWisp.LightBeam.class );
		RESISTS.add( Warlock.DarkBolt.class );
		RESISTS.add( Eye.DeathGaze.class );
		RESISTS.add( YogFist.BrightFist.LightBeam.class );
		RESISTS.add( YogFist.DarkFist.DarkBolt.class );

		//亡灵女王（鬼火飞弹）与亡灵灯笼（亡爆光明/吸取）的魔法伤害源
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.UndeadQueen.QueenMagic.class );
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.items.wands.UndeadLantern.LanternMagic.class );

		//魔法斗篷（星夜/宇宙）飞弹：魔法伤害源；连锁防护由其专属标记类在增幅判定中显式排除
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.items.rings.MagicBoostFuncs.CloakBolt.class );

		//元素精灵装甲主动技·绽放「鞭打」：魔法伤害源
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.elf.Bloom.LashMagic.class );

		//精灵长矛·神树长矛「植物侵染」：按最大生命值结算的魔法伤害源
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SpiritSpear.PlantInfectionMagic.class );

		//神圣之剑·三阶圣光「圣光」：魔法伤害源（走魔法口径：法术增幅/珠光护手/反魔法符文均识别）
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword.HolyLightMagic.class );
		//强化石·牧师方向：暗影法球（方向2）与备用药水 3×3 伤害（方向1）均走魔法口径
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.actors.cleric.ClericStoneFuncs.ShadowOrbMagic.class );
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.actors.cleric.ClericStoneFuncs.HealBurstMagic.class );
		//最终BOSS克苏鲁·一阶段「吸血」：按魔法伤害源结算（魔抗/魔法口径）
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cthulhu.DrainMagic.class );
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuYin.WrathMagic.class );
		//回声蝙蝠「声波」：3×3 魔法伤害（魔抗/魔法飘字均需识别）
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EchoBat.SonicMagic.class );
		//机关师·魔法塔：以塔本体为伤害源，登记后按魔法口径结算（魔抗/魔法飘字生效，物理减伤不生效）
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.actors.engineer.tower.MagicTower.class );
		//机关师·协同攻击：标记消耗的追加伤害按魔法口径结算
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTalentFuncs.SynergyMagic.class );
		//机关师·水晶塔激光 / 冰炮塔炮弹：魔法口径
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTalentFuncs.CrystalLaser.class );
		RESISTS.add( com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerTalentFuncs.IceCannonMagic.class );
	}
	
	@Override
	public int proc(Armor armor, Char attacker, Char defender, int damage) {
		//no proc effect, triggers in Char.damage
		return damage;
	}
	
	public static int drRoll( Char owner, int level ){
		if (level == -1){
			return 0;
		} else {
			return Random.NormalIntRange(
					Math.round(level * genericProcChanceMultiplier(owner)),
					Math.round((3 + (level * 1.5f)) * genericProcChanceMultiplier(owner)));
		}
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return TEAL;
	}

}
