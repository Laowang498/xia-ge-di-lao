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

package com.shatteredpixel.shatteredpixeldungeon.actors.hero;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CounterBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EnhancedRings;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PhysicalEmpower;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RevealedArea;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ScrollEmpower;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.WandEmpower;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.DivineSense;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.RecallInscription;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CloakOfShadows;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.Runestone;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfIntuition;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.ShardOfOblivion;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Gloves;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.GameMath;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;

public enum Talent {

	//Warrior T1
	HEARTY_MEAL(0), VETERANS_INTUITION(1), PROVOKED_ANGER(2), IRON_WILL(3),
	//Warrior T2
	IRON_STOMACH(4), LIQUID_WILLPOWER(5), RUNIC_TRANSFERENCE(6), LETHAL_MOMENTUM(7), IMPROVISED_PROJECTILES(8),
	//Warrior T3
	HOLD_FAST(9, 3), STRONGMAN(10, 3),
	//Berserker T3
	ENDLESS_RAGE(11, 3), DEATHLESS_FURY(12, 3), ENRAGED_CATALYST(13, 3),
	//Gladiator T3
	CLEAVE(14, 3), LETHAL_DEFENSE(15, 3), ENHANCED_COMBO(16, 3),
	//狂暴战士 (RAGE_WARRIOR) T3：忍痛/重振精神/血怒
	//（图标暂复用既有可见帧占位：23=坚忍、84=恐惧收割、11=无尽怒火；待美术审核后替换专属图标）
	RW_ENDURE(23, 3), RW_DECAP_FEAR(84, 3), RW_BLOOD_RAGE(11, 3),
	//Heroic Leap T4
	BODY_SLAM(17, 4), IMPACT_WAVE(18, 4), DOUBLE_JUMP(19, 4),
	//Shockwave T4
	EXPANDING_WAVE(20, 4), STRIKING_WAVE(21, 4), SHOCK_FORCE(22, 4),
	//Endure T4
	SUSTAINED_RETRIBUTION(23, 4), SHRUG_IT_OFF(24, 4), EVEN_THE_ODDS(25, 4),

	//Mage T1
	EMPOWERING_MEAL(32), SCHOLARS_INTUITION(33), LINGERING_MAGIC(34), BACKUP_BARRIER(35),
	//Mage T2
	ENERGIZING_MEAL(36), INSCRIBED_POWER(37), WAND_PRESERVATION(38), ARCANE_VISION(39), SHIELD_BATTERY(40),
	//Mage T3
	DESPERATE_POWER(41, 3), ALLY_WARP(42, 3),
	//Battlemage T3
	EMPOWERED_STRIKE(43, 3), MYSTICAL_CHARGE(44, 3), EXCESS_CHARGE(45, 3),
	//Warlock T3
	SOUL_EATER(46, 3), SOUL_SIPHON(47, 3), NECROMANCERS_MINIONS(48, 3),
	//恶魔法师 (EVIL_MAGE) T3：邪恶碎片 / 充能进食 / 珠光魔杖
	//（图标暂复用既有可见帧占位：46=灵魂吞噬、36=充能进食、49=冲击波；待美术审核后替换专属图标）
	EM_SHARD(46, 3), EM_CHARGE_FEED(36, 3), EM_PEARL_WAND(49, 3),
	//Death Barrage T4：魔弹增幅 / 蓄爆 / 奥数护盾
	EM_BARRAGE_AMP(52, 4), EM_ORB_DETONATE(53, 4), EM_ARCANE_SHIELD(51, 4),
	//Elemental Blast T4
	BLAST_RADIUS(49, 4), ELEMENTAL_POWER(50, 4), REACTIVE_BARRIER(51, 4),
	//Wild Magic T4
	WILD_POWER(52, 4), FIRE_EVERYTHING(53, 4), CONSERVED_MAGIC(54, 4),
	//Warp Beacon T4
	TELEFRAG(55, 4), REMOTE_BEACON(56, 4), LONGRANGE_WARP(57, 4),

	//Rogue T1
	CACHED_RATIONS(64), THIEFS_INTUITION(65), SUCKER_PUNCH(66), PROTECTIVE_SHADOWS(67),
	//Rogue T2
	MYSTICAL_MEAL(68), INSCRIBED_STEALTH(69), WIDE_SEARCH(70), SILENT_STEPS(71), ROGUES_FORESIGHT(72),
	//Rogue T3
	ENHANCED_RINGS(73, 3), LIGHT_CLOAK(74, 3),
	//Assassin T3
	ENHANCED_LETHALITY(75, 3), ASSASSINS_REACH(76, 3), BOUNTY_HUNTER(77, 3),
	//Freerunner T3
	EVASIVE_ARMOR(78, 3), PROJECTILE_MOMENTUM(79, 3), SPEEDY_STEALTH(80, 3),
	//Smoke Bomb T4
	HASTY_RETREAT(81, 4), BODY_REPLACEMENT(82, 4), SHADOW_STEP(83, 4),
	//Death Mark T4
	FEAR_THE_REAPER(84, 4), DEATHLY_DURABILITY(85, 4), DOUBLE_MARK(86, 4),
	//Shadow Clone T4
	SHADOW_BLADE(87, 4), CLONED_ARMOR(88, 4), PERFECT_COPY(89, 4),

	//Huntress T1
	NATURES_BOUNTY(96), SURVIVALISTS_INTUITION(97), FOLLOWUP_STRIKE(98), NATURES_AID(99),
	//Huntress T2
	INVIGORATING_MEAL(100), LIQUID_NATURE(101), REJUVENATING_STEPS(102), HEIGHTENED_SENSES(103), DURABLE_PROJECTILES(104),
	//Huntress T3
	POINT_BLANK(105, 3), SEER_SHOT(106, 3),
	//Sniper T3
	FARSIGHT(107, 3), SHARED_ENCHANTMENT(108, 3), SHARED_UPGRADES(109, 3),
	//Warden T3
	DURABLE_TIPS(110, 3), BARKSKIN(111, 3), SHIELDING_DEW(112, 3),
	//Spectral Blades T4
	FAN_OF_BLADES(113, 4), PROJECTING_BLADES(114, 4), SPIRIT_BLADES(115, 4),
	//Natures Power T4
	GROWING_POWER(116, 4), NATURES_WRATH(117, 4), WILD_MOMENTUM(118, 4),
	//Spirit Hawk T4
	EAGLE_EYE(119, 4), GO_FOR_THE_EYES(120, 4), SWIFT_SPIRIT(121, 4),

	//Duelist T1
	STRENGTHENING_MEAL(128), ADVENTURERS_INTUITION(129), PATIENT_STRIKE(130), AGGRESSIVE_BARRIER(131),
	//Duelist T2
	FOCUSED_MEAL(132), LIQUID_AGILITY(133), WEAPON_RECHARGING(134), LETHAL_HASTE(135), SWIFT_EQUIP(136),
	//Duelist T3
	PRECISE_ASSAULT(137, 3), DEADLY_FOLLOWUP(138, 3),
	//Champion T3
	VARIED_CHARGE(139, 3), TWIN_UPGRADES(140, 3), COMBINED_LETHALITY(141, 3),
	//Monk T3
	UNENCUMBERED_SPIRIT(142, 3), MONASTIC_VIGOR(143, 3), COMBINED_ENERGY(144, 3),
	//Challenge T4
	CLOSE_THE_GAP(145, 4), INVIGORATING_VICTORY(146, 4), ELIMINATION_MATCH(147, 4),
	//Elemental Strike T4
	ELEMENTAL_REACH(148, 4), STRIKING_FORCE(149, 4), DIRECTED_POWER(150, 4),
	//Feint T4
	FEIGNED_RETREAT(151, 4), EXPOSE_WEAKNESS(152, 4), COUNTER_ABILITY(153, 4),

	//Cleric T1
	SATIATED_SPELLS(160), HOLY_INTUITION(161), SEARING_LIGHT(162), SHIELD_OF_LIGHT(163),
	//Cleric T2
	ENLIGHTENING_MEAL(164), RECALL_INSCRIPTION(165), SUNRAY(166), DIVINE_SENSE(167), BLESS(168),
	//Cleric T3
	CLEANSE(169, 3), LIGHT_READING(170, 3),
	//Priest T3
	HOLY_LANCE(171, 3), HALLOWED_GROUND(172, 3), MNEMONIC_PRAYER(173, 3),
	//Paladin T3
	LAY_ON_HANDS(174, 3), AURA_OF_PROTECTION(175, 3), WALL_OF_LIGHT(176, 3),
	//Ascended Form T4
	DIVINE_INTERVENTION(177, 4), JUDGEMENT(178, 4), FLASH(179, 4),
	//Trinity T4
	BODY_FORM(180, 4), MIND_FORM(181, 4), SPIRIT_FORM(182, 4),
	//Power of Many T4
	BEAMING_RAY(183, 4), LIFE_LINK(184, 4), STASIS(185, 4),

	//Strongman T1
	SM_STRONG(192), SM_POTATO(193), SM_VITALITY(194), SM_WEAPONRY(195),
	//Strongman T2
	SM_BULLY(196), SM_FEARLESS(197), SM_VANGUARD(198), SM_SLEDGE(199),
	//One Punch T3
	SM_SERIOUS_PUNCH(200), SM_ANCHOR(201), SM_BLITZ(202), SM_HYPERREGEN(203),
	//Boxer T3
	SM_CHAIN(204), SM_VAMPIRIC(205, 3), SM_AGILE(206), SM_RELENTLESS(207, 3),
	//Strongman T3 第五期重构（双子职业共用 + 拳击手新天赋）
	SM_FAST_HANDS(211, 3), SM_FOCUS(212, 3),

	//Strongman ArmorAbility T4 (HunkerDown 挺住系)
	SM_PAIN_ENDURANCE(220, 4), SM_COUNTER(222, 4), SM_ENDURANCE_UP(223, 4),
	//Strongman ArmorAbility T4 (SkySplitter 开天辟地系)
	SM_CRUSH(224, 4), SM_HERO_ENTRY(226, 4), SM_FEAR(227, 4),
	//Strongman ArmorAbility T4 (ThousandFists 千拳万语系)
	SM_EXECUTE_LEG(228, 4), SM_BANDAGE(230, 4), SM_PIERCE(231, 4),

	//Necromancer T1
		NC_CURSE(232), NC_SOUL_DEVOUR(233), NC_FEAR_GROWTH(234), NC_RAVEN_SIGHT(235),
		//Necromancer T1（选择仪式匕首后由诅咒转化而来）
		NC_CURSE_CUT(256),
	//Necromancer T2
	NC_MALIGN_SPREAD(236), NC_SHADOW_STEP(237), NC_CHARLIES_WHISPER(238), NC_WHISPERS(239), NC_DARK_CORNER(257, 2),

	//Necromancer ArmorAbility T4 (DarkVeil 黑暗笼罩系)
	NC_VEIL_ORB(241, 4), NC_VEIL_DARKNESS(242, 4), NC_VEIL_BLINK(243, 4),
	//Necromancer ArmorAbility T4 (UndeadLegion 亡灵军团系)
	NC_LEGION_ELITE(244, 4), NC_LEGION_ABSORB(245, 4), NC_LEGION_DEATHCURSE(246, 4),
	//Necromancer ArmorAbility T4 (PotionFeast 药水狂欢系)
	NC_FEAST_BOOM(247, 4), NC_FEAST_HEAL(248, 4), NC_FEAST_CALAMITY(249, 4),

	//传奇女巫 (NECROMANCER_WITCH) 传统女巫：女巫诅咒/恶性传播/诅咒之刃/药水大师
	NC_WITCH_CURSE(250, 3), NC_WITCH_MALIGN(251, 3), NC_WITCH_CURSED_BLADE(252, 3), NC_WITCH_POTION_MASTER(253, 3),
	//纳兹尔维嘉 (NECROMANCER_VIKJA) 恐怖召唤：痛苦连锁/亡灵召唤/黑暗之盾/凋零
		NC_VIKJA_PAIN_LINK(254, 2), NC_VIKJA_UNDEAD_SUMMON(255, 3), NC_VIKJA_DARK_SHIELD(209, 3), NC_VIKJA_WITHER(210, 3),

		//剑术大师 (SWORD_MASTER) 剑的艺术：快速觉察/防守反击/剑的艺术
	DU_SWIFT_AWARENESS(258, 3), DU_COUNTER_GUARD(259, 3), DU_SWORD_ART(260, 3),

	//狂热信徒 T1
	Z_GORGE(273), Z_FORBIDDEN(274), Z_RETURN(275), Z_BLEED_WOE(276),
	//狂热信徒 T2
	Z_DOMAIN_BUFF(277), Z_WIDE_DOMAIN(278), Z_NOURISH(279, 2), Z_BLOOD_SHIELD(280), Z_EXSANGUINE(281),
	//天狗 T3（宗门神器弹种强化）
	Z_ELEC(282, 3), Z_BLAST(283, 3), Z_SMOKE(284, 3),
	//双子职业共有 T3
	Z_BLINK(285, 2), Z_THROW_MASTER(286, 2),
	//嗜血疯狂者 T3
	Z_VAMPIRE(287, 3), Z_DEVOUR(288, 3), Z_BLOODTHIRST(289, 3),

	//狂热信徒 T4（装甲主动技天赋）
	//分身：强化分身/回收/协作
	Z_DUPES_STRONG(290, 3), Z_DUPES_RECALL(291, 3), Z_DUPES_COOP(292, 3),
	//豪火球之术：业火/引爆/火焰护盾
	Z_FIRE_KARMA(293, 4), Z_FIRE_DETONATE(294, 4), Z_FIRE_SHIELD(295, 4),
	//终极狂暴：处决/横斩/永无停止之日
	Z_BERSERK_EXECUTE(296, 3), Z_BERSERK_CLEAVE(297, 3), Z_BERSERK_ENDLESS(298, 3),

	//元素精灵 T1
	EF_FLIGHT(300), EF_FIVE_ELEMENTS(301), EF_REGROWTH(302), EF_VEGGIE(303),
	//元素精灵 T2
	EF_BLOOM(305), EF_JUNGLE(306), EF_STAFF(307), EF_NECTAR(308), EF_COMPANION(309),
	//元素精灵 T3（专精天赋；前两项"移形换位/自适应魔法石"为两专精通用）
	EF_SWAP(310, 3), EF_ADAPTIVE_STONE(311, 3),
	//木灵专精 T3
	EF_TENDRIL_FURY(312, 3), EF_TENDRIL_VITALITY(313, 3), EF_TENDRIL_RANGED(314, 3),
	//元素专精 T3
	EF_ELEMENT_AMP(315, 3), EF_ELEMENT_REACT(316, 3), EF_MORE_ELEMENTS(317, 3),

	//元素精灵 T4（装甲主动技天赋）
	//混沌爆发：魔法屏障/魔抗削弱/魔液强化
	EF_BURST_SHIELD(261, 4), EF_BURST_PIERCE(262, 4), EF_BURST_POTION(263, 4),
	//绽放：鞭打/范围增幅/连体
	EF_BLOOM_LASH(264, 4), EF_BLOOM_RANGE(265, 4), EF_BLOOM_BOND(266, 4),
	//石巨像：猛击/保护我！/冲锋！
	EF_COLOSSUS_SMASH(267, 4), EF_COLOSSUS_PROTECT(268, 4), EF_COLOSSUS_CHARGE(269, 4),

	//骑士 T1
	K_CHIVALRY(318), K_ARMOR_MASTERY(319), K_FEARLESS(320), K_SWORD_MASTERY(321),
	//骑士 T2
	K_SHIELD(322), K_ENERGY_ABSORB(323), K_REPAIRMAN(324), K_CHARGE(325), K_ARMOR_BOOST(326),
	//圣光骑士 T3
	K_SHIELD_MASTERY(327, 2), K_DESPERATE_SHIELD(328, 3), K_SHIELD_SPECIALTY(329, 3),
	K_SHIELD_THROW(330, 3), K_WEAPON_CARE(331, 3), K_ALL_DEFENSE(332, 3),
	K_FEARLESS_KNIGHT(333, 1), K_HORIZONTAL_SLASH(334, 3), K_SEVEN_IN_OUT(335, 3), K_UNDYING(336, 3),
	//圣光之盾 T4
	K_HOLY_LIGHT(337, 4), K_SPRING(338, 4), K_HOLY_STRIKE(339, 4),
	//巨大化 T4
	K_GIANT_BODY(340, 4), K_GIANT_CRUSH(341, 4), K_GIANT_DURATION(342, 4),
	//圣骑士之英灵 T4
	K_SPIRIT_LIGHT(343, 4), K_SPIRIT_HEAL(344, 4), K_SPIRIT_LEGEND(345, 4),

	//universal T4
	HEROIC_ENERGY(26, 4), //See icon() and title() for special logic for this one
	//Ratmogrify T4
	RATSISTANCE(215, 4), RATLOMACY(216, 4), RATFORCEMENTS(217, 4),

	//==== 剑仙 ====
	//T1：剑力掌控 / 武器精通 / 格挡 / 变化之术
	JX_SWORD_CTRL(372), JX_WEAPON_MASTERY(347), JX_PARRY(348), JX_TRANSMUTE(349),
	//T2：踏空斩 / 悟心剑决 / 净心 / 悟性
	JX_STEP_SLASH(350), JX_MEDITATION(351), JX_CALM_MIND(352), JX_INSIGHT(353),
	//T3 千万剑决：剑阵 / 熟练 / 飞剑 / 踏剑而行
	JX_FORMATION(354, 3), JX_PROFICIENCY(355, 3), JX_FLYING_SWORD(356, 3), JX_RIDE_SWORD(357, 3),
	//T3 盘古重剑：额外强化 / 巨剑格挡 / 筑墙
	JX_ENHANCE(358, 3), JX_GREAT_PARRY(359, 3), JX_BUILD_WALL(360, 3),
	//通用天赋：反击 / 小甜点也爱吃
	JX_COUNTER(361, 3), JX_DESSERT(362, 3),
	//T4 千万剑决技能词条：附伤剑 / 破晓打击 / 净化
	JX_AB_EXTRA_PROC(363, 4), JX_AB_DAWN(364, 4), JX_AB_PURIFY(365, 4),
	//T4 德玛西亚技能词条：大反派 / 裂地斩 / 真伤打击
	JX_DM_VILLAIN(366, 4), JX_DM_CRACK(367, 4), JX_DM_TRUEDMG(368, 4),
	//T4 虾哥之英灵技能词条：处斩 / 无尽之刃 / 传奇飞剑
	JX_SP_EXECUTE(369, 4), JX_SP_ENDLESS(370, 4), JX_SP_LEGEND(371, 4),
	//T4 千万剑决技能词条：无尽追击（图标复用飞剑 356）
	JX_AB_PURSUIT(356, 4),

	//==== 机关师（2026-11-23 M5 F5：新天赋树整体替换旧塔防 17 项；2026-11-24 换装专属 27 枚图标）====
	//图标位于 interfaces/talent_icons.png 第 13 行新增空槽（帧号 384~410），不再复用原版 0~16 帧。
	//T1：浆果采集 / 挖掘打击 / 更深的挖掘 / 沙袋建筑
	EN_BERRY_FORAGE(384), EN_DIG_SMITE(385), EN_DEEP_DIG(386), EN_SANDBAG(387),
	//T2：干劲十足 / 泡茶 / 能工巧匠 / 拆除 / 多功能陷阱
	EN_VIGOR(388), EN_TEA(389), EN_CRAFTSMAN(390), EN_DISARM(391), EN_DOOR_TRAP(392),
	//T3 建筑学博士：破碎水晶塔 / 维修 / 兵营 / 冰炮塔
	EN_CRYSTAL_TOWER(393, 3), EN_TOWER_REPAIR(394, 3), EN_BARRACKS_UP(395, 3), EN_ICE_CANNON(396, 3),
	//T3 两专精通用：构造物解析 / 协同攻击
	EN_CONSTRUCT_ANALYSIS(397, 3), EN_SYNERGY(398, 3),
	//T3 机甲驾驶员：机体强化 / 超级进化 / 维修
	EN_MECH_ARMOR(399, 3), EN_MECH_EVOLVE(400, 3), EN_MECH_REPAIR(401, 3),
	//T4 淘金热：无敌 / 联动攻击 / 超级炮弹
	EN_GOLD_INVINCIBLE(402, 4), EN_GOLD_LINK(403, 4), EN_GOLD_SHELL(404, 4),
	//T4 克隆技术：延时 / 转移 / 跨越伦理
	EN_CLONE_DELAY(405, 4), EN_CLONE_TRANSFER(406, 4), EN_CLONE_ETHICS(407, 4),
	//T4 移动堡垒：生命 / 嘲讽 / 反击
	EN_FORT_HP(408, 4), EN_FORT_TAUNT(409, 4), EN_FORT_COUNTER(410, 4),
	//T4 洪荒巨剑：开天辟地 / 充能加速（2026-11-27 机甲装甲主动技体系）
	//图标帧 416~421 = talent_icons.png 新增第 14 行（每行 32 帧，384~415 已被占满）
	EN_SWORD_HEAVEN(416, 4), EN_CHARGE_REFUND(417, 4),
	//T4 核能（机甲持续时间延长）
	EN_NUCLEAR(418, 4),
	//T4 自爆 / 全能模块 / 轨道炮
	EN_SELF_DESTRUCT(419, 4), EN_OMNI_MODULE(420, 4), EN_ORBITAL_CANNON(421, 4);

	public static class ImprovisedProjectileCooldown extends FlavourBuff{
		public int icon() { return BuffIndicator.TIME; }
		public void tintIcon(Image icon) { icon.hardlight(0.15f, 0.2f, 0.5f); }
		public float iconFadePercent() { return Math.max(0, visualcooldown() / 50); }
	};
	public static class LethalMomentumTracker extends FlavourBuff{};
	public static class StrikingWaveTracker extends FlavourBuff{};
	public static class WandPreservationCounter extends CounterBuff{{revivePersists = true;}};
	public static class EmpoweredStrikeTracker extends FlavourBuff{
		//blast wave on-hit doesn't resolve instantly, so we delay detaching for it
		public boolean delayedDetach = false;
	};
	public static class ProtectiveShadowsTracker extends Buff {
		float barrierInc = 0.5f;

		@Override
		public boolean act() {
			//强化石·盗贼方向B：暗影庇护被「突刺」完全替换，不再提供隐身护盾
			if (StoneDirectionFuncs.isRogueAssassin((Hero)target)){
				detach();
				return true;
			}
			//barrier every 2/1 turns, to a max of 3/5
			if (((Hero)target).hasTalent(Talent.PROTECTIVE_SHADOWS) && target.invisible > 0){
				Barrier barrier = Buff.affect(target, Barrier.class);
				if (barrier.shielding() < 1 + 2*((Hero)target).pointsInTalent(Talent.PROTECTIVE_SHADOWS)) {
					barrierInc += 0.5f * ((Hero) target).pointsInTalent(Talent.PROTECTIVE_SHADOWS);
				}
				if (barrierInc >= 1){
					barrierInc = 0;
					barrier.incShield(1);
				} else {
					barrier.incShield(0); //resets barrier decay
				}
			} else {
				detach();
			}
			spend( TICK );
			return true;
		}

		private static final String BARRIER_INC = "barrier_inc";
		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put( BARRIER_INC, barrierInc);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			barrierInc = bundle.getFloat( BARRIER_INC );
		}
	}
	//************************************************************************************
	// 强化石 · 方向改造 Tracker（T4~T7）
	// 说明：这些 buff 为「强化石」选定方向后替换现有天赋效果的运行时承载，
	// 判定一律走 StoneDirectionFuncs（依据 Hero.stoneDirection + 职业），
	// 未使用强化石时不会挂载，原有天赋效果完全不受影响。
	//************************************************************************************

	/** 战士方向A【持盾勇士】：钢铁意志→脱战后每 6/5 回合 +1 护盾（至多 8/12） */
	public static class IronWillShieldTracker extends Buff {

		{
			revivePersists = true;
			type = buffType.POSITIVE;
		}

		private int sinceCombat = 0;
		private int charge = 0;

		@Override
		public boolean act() {
			Hero hero = target instanceof Hero ? (Hero)target : null;
			if (hero == null || !StoneDirectionFuncs.isWarriorGuardian(hero) || !hero.hasTalent(IRON_WILL)){
				detach();
				return true;
			}

			//战斗事件标记：连续 4 回合无任何战斗事件即视为脱战（D4）
			if (StoneDirectionFuncs.consumeCombatMark()){
				sinceCombat = 0;
				charge = 0;
			} else {
				sinceCombat++;
			}

			if (sinceCombat >= 4){
				int pts = hero.pointsInTalent(IRON_WILL);
				int interval = pts >= 2 ? 5 : 6;
				int cap = pts >= 2 ? 12 : 8;
				Barrier barrier = Buff.affect(hero, Barrier.class);
				if (barrier.shielding() < cap){
					charge++;
					if (charge >= interval){
						charge = 0;
						barrier.incShield(1);
					} else {
						barrier.incShield(0); //刷新，阻止护盾自然衰减
					}
				}
			}

			spend(TICK);
			return true;
		}

		private static final String SINCE_COMBAT = "since_combat";
		private static final String CHARGE = "charge";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(SINCE_COMBAT, sinceCombat);
			bundle.put(CHARGE, charge);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			sinceCombat = bundle.getInt(SINCE_COMBAT);
			charge = bundle.getInt(CHARGE);
		}
	}

	/** 战士方向B【斩将先锋】：钢铁意志→每损失 5 点血蓄 1 层，15 回合内下次受到的物理伤害 -1/-2 每层 */
	public static class WoundShieldTracker extends Buff {

		{
			revivePersists = true;
			type = buffType.POSITIVE;
		}

		public int stacks = 0;
		private float turnsLeft = 0f;
		private int loseProgress = 0;

		/** 记录损失血量：每累计 5 点获得 1 层，并把有效期刷新为 15 回合 */
		public void addLoss(int lostHp){
			if (lostHp <= 0) return;
			loseProgress += lostHp;
			int gained = loseProgress / 5;
			if (gained > 0){
				loseProgress -= gained * 5;
				stacks += gained;
				turnsLeft = 15f;
			}
		}

		/** 取用全部层数并清空 */
		public int consume(){
			int s = stacks;
			stacks = 0;
			turnsLeft = 0;
			return s;
		}

		@Override
		public boolean act() {
			Hero hero = target instanceof Hero ? (Hero)target : null;
			if (hero == null || !StoneDirectionFuncs.isWarriorSpearhead(hero) || !hero.hasTalent(IRON_WILL)){
				detach();
				return true;
			}
			//层数在 15 回合窗口内有效；未满 5 点的累计进度需保留，故 buff 常驻
			if (stacks > 0){
				turnsLeft--;
				if (turnsLeft <= 0){
					stacks = 0;
				}
			}
			spend(TICK);
			return true;
		}

		@Override
		public int icon() {
			return stacks > 0 ? BuffIndicator.TIME : BuffIndicator.NONE;
		}

		@Override
		public float iconFadePercent() {
			return Math.max(0, turnsLeft / 15f);
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString(stacks);
		}

		private static final String STACKS = "stacks";
		private static final String TURNS = "turns_left";
		private static final String PROGRESS = "lose_progress";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(STACKS, stacks);
			bundle.put(TURNS, turnsLeft);
			bundle.put(PROGRESS, loseProgress);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			stacks = bundle.getInt(STACKS);
			turnsLeft = bundle.getFloat(TURNS);
			loseProgress = bundle.getInt(PROGRESS);
		}
	}

	/** 战士方向A【不灭之盾】：50 回合冷却 */
	public static class ImmortalShieldCooldown extends FlavourBuff{
		public int icon() { return BuffIndicator.TIME; }
		public void tintIcon(Image icon) { icon.hardlight(0.75f, 0.6f, 0.15f); }
		public float iconFadePercent() { return Math.max(0, visualcooldown() / 50f); }
	}

	/** 战士方向A【不灭之盾】：激活后若干回合内完全格挡若干次近战/远程攻击 */
	public static class ImmortalShieldBlockBuff extends FlavourBuff{

		{
			announced = true;
			type = buffType.POSITIVE;
		}

		public int blocks = 0;

		@Override
		public int icon() { return BuffIndicator.ARMOR; }

		@Override
		public void tintIcon(Image icon) { icon.hardlight(0.95f, 0.8f, 0.2f); }

		@Override
		public String iconTextDisplay() { return Integer.toString(blocks); }

		public boolean tryBlock(){
			if (blocks <= 0) return false;
			blocks--;
			if (blocks <= 0) detach();
			return true;
		}

		private static final String BLOCKS = "blocks";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(BLOCKS, blocks);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			blocks = bundle.getInt(BLOCKS);
		}
	}

	/** 盗贼方向B【刺客·突刺】：投掷武器命中后进入"武装"，下次攻击增加距离并位移到敌人身旁 */
	public static class ShadowStrikeTracker extends Buff {

		{
			revivePersists = true;
			type = buffType.POSITIVE;
		}

		@Override
		public boolean act() {
			Hero hero = target instanceof Hero ? (Hero)target : null;
			if (hero == null || !StoneDirectionFuncs.isRogueAssassin(hero) || !hero.hasTalent(PROTECTIVE_SHADOWS)){
				detach();
				return true;
			}
			spend(TICK);
			return true;
		}
	}

	/** 盗贼方向A【忍者·盗贼直觉增强】：每回合使 3 范围内的隐身敌人显型 */
	public static class RoguesForesightTracker extends Buff {

		{
			revivePersists = true;
		}

		@Override
		public boolean act() {
			Hero hero = target instanceof Hero ? (Hero)target : null;
			if (hero == null || !StoneDirectionFuncs.isRogueNinja(hero) || !hero.hasTalent(ROGUES_FORESIGHT)){
				detach();
				return true;
			}
			StoneDirectionFuncs.revealInvisibleNearby( hero, 3 );
			spend(TICK);
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.NONE;
		}
	}

	public static class BountyHunterTracker extends FlavourBuff{};
	public static class RejuvenatingStepsCooldown extends FlavourBuff{
		public int icon() { return BuffIndicator.TIME; }
		public void tintIcon(Image icon) { icon.hardlight(0f, 0.35f, 0.15f); }
		public float iconFadePercent() { return GameMath.gate(0, visualcooldown() / (15 - 5*Dungeon.hero.pointsInTalent(REJUVENATING_STEPS)), 1); }
	};
	public static class RejuvenatingStepsFurrow extends CounterBuff{{revivePersists = true;}};
	public static class SeerShotCooldown extends FlavourBuff{
		public int icon() { return target.buff(RevealedArea.class) != null ? BuffIndicator.NONE : BuffIndicator.TIME; }
		public void tintIcon(Image icon) { icon.hardlight(0.7f, 0.4f, 0.7f); }
		public float iconFadePercent() { return Math.max(0, visualcooldown() / 20); }
	};
	public static class SpiritBladesTracker extends FlavourBuff{};
	public static class AggressiveBarrierCooldown extends FlavourBuff{
		public int icon() { return BuffIndicator.TIME; }
		public void tintIcon(Image icon) { icon.hardlight(0.35f, 0f, 0.7f); }
		public float iconFadePercent() { return Math.max(0, visualcooldown() / 50); }
	};
	public static class LethalHasteCooldown extends FlavourBuff{
		public int icon() { return BuffIndicator.TIME; }
		public void tintIcon(Image icon) { icon.hardlight(0.35f, 0f, 0.7f); }
		public float iconFadePercent() { return Math.max(0, visualcooldown() / 100); }
	};
	public static class SwiftEquipCooldown extends FlavourBuff{
		public boolean secondUse;
		public boolean hasSecondUse(){
			return secondUse;
		}

		public int icon() { return BuffIndicator.TIME; }
		public void tintIcon(Image icon) {
			if (hasSecondUse()) icon.hardlight(0.85f, 0f, 1.0f);
			else                icon.hardlight(0.35f, 0f, 0.7f);
		}
		public float iconFadePercent() { return GameMath.gate(0, visualcooldown() / 20f, 1); }

		private static final String SECOND_USE = "second_use";
		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(SECOND_USE, secondUse);
		}
		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			secondUse = bundle.getBoolean(SECOND_USE);
		}
	};
	public static class DeadlyFollowupTracker extends FlavourBuff{
		public int object;
		{ type = Buff.buffType.POSITIVE; }
		public int icon() { return BuffIndicator.INVERT_MARK; }
		public void tintIcon(Image icon) { icon.hardlight(0.5f, 0f, 1f); }
		public float iconFadePercent() { return Math.max(0, 1f - (visualcooldown() / 5)); }
		private static final String OBJECT    = "object";
		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(OBJECT, object);
		}
		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			object = bundle.getInt(OBJECT);
		}
	}
	public static class PreciseAssaultTracker extends FlavourBuff{
		{ type = buffType.POSITIVE; }
		public int icon() { return BuffIndicator.INVERT_MARK; }
		public void tintIcon(Image icon) { icon.hardlight(1f, 1f, 0.0f); }
		public float iconFadePercent() { return Math.max(0, 1f - (visualcooldown() / 5)); }
	};
	@SuppressWarnings({"rawtypes"})
	public static class VariedChargeTracker extends Buff{
		public Class weapon;

		private static final String WEAPON    = "weapon";
		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(WEAPON, weapon);
		}
		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			weapon = bundle.getClass(WEAPON);
		}
	}
	public static class CombinedLethalityAbilityTracker extends FlavourBuff{
		public MeleeWeapon weapon;
	};
	public static class CombinedEnergyAbilityTracker extends FlavourBuff{
		public boolean monkAbilused = false;
		public boolean wepAbilUsed = false;

		private static final String MONK_ABIL_USED  = "monk_abil_used";
		private static final String WEP_ABIL_USED   = "wep_abil_used";
		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(MONK_ABIL_USED, monkAbilused);
			bundle.put(WEP_ABIL_USED, wepAbilUsed);
		}
		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			monkAbilused = bundle.getBoolean(MONK_ABIL_USED);
			wepAbilUsed = bundle.getBoolean(WEP_ABIL_USED);
		}
	}
	public static class CounterAbilityTacker extends FlavourBuff{}
	public static class SatiatedSpellsTracker extends Buff{
		@Override
		public int icon() {
			return BuffIndicator.SPELL_FOOD;
		}
	}
	//used for metamorphed searing light
	public static class SearingLightCooldown extends FlavourBuff{
		@Override
		public int icon() {
			return BuffIndicator.TIME;
		}
		public void tintIcon(Image icon) { icon.hardlight(0f, 0f, 1f); }
		public float iconFadePercent() { return Math.max(0, visualcooldown() / 20); }
	}

	int icon;
	int maxPoints;

	// tiers 1/2/3/4 start at levels 2/7/13/21
	public static int[] tierLevelThresholds = new int[]{0, 2, 7, 13, 21, 31};

	Talent( int icon ){
		this(icon, 2);
	}

	Talent( int icon, int maxPoints ){
		this.icon = icon;
		this.maxPoints = maxPoints;
	}

	public int icon(){
		if (this == HEROIC_ENERGY){
			if (Ratmogrify.useRatroicEnergy){
				return 218;
			}
			HeroClass cls = Dungeon.hero != null ? Dungeon.hero.heroClass : GamesInProgress.selectedClass;
			switch (cls){
				case WARRIOR: default:
					return 26;
				case MAGE:
					return 58;
				case ROGUE:
					return 90;
				case HUNTRESS:
					return 122;
				case DUELIST:
					return 154;
				case CLERIC:
					return 186;
				case STRONGMAN:
					return 208;
				case NECROMANCER:
					return 240;
				case ZEALOT:
					return 272;
				case ELEMENTAL_ELF:
					return 304;
				case KNIGHT:
					return 346;
				case JIANXIAN:
					return 373;
			}
		} else if (this == Z_EXSANGUINE && Dungeon.hero != null && Dungeon.hero.subClass == HeroSubClass.TENGU){
			//变身天狗后，破损的宗门秘典显示为完整版图标（槽位299）
			return 299;
		} else {
			return icon;
		}
	}

	public int maxPoints(){
		return maxPoints;
	}

	public String title(){
		if (this == HEROIC_ENERGY && Ratmogrify.useRatroicEnergy){
			return Messages.get(this, name() + ".rat_title");
		}
		//机关师·机甲驾驶员（2026-11-27）：构造物解析在该专精下显示为「机甲增幅」
		if (this == EN_CONSTRUCT_ANALYSIS && Dungeon.hero != null
				&& Dungeon.hero.subClass == HeroSubClass.ENGINEER_MECHANIC){
			return Messages.get(this, name() + ".mecha_title");
		}
		if (this == Z_EXSANGUINE && Dungeon.hero != null && Dungeon.hero.subClass == HeroSubClass.TENGU){
			//变身天狗后，破损的宗门秘典显示为"完整的宗门秘典"
			return Messages.get(this, name() + ".tengu_title");
		}
		//剑仙·突破*穿心斩（2026-10-31）：拿到突破后「踏空斩」改名「穿心斩」
		if (this == JX_STEP_SLASH && com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
				.JianXianTalentFuncs.hasPierceSlash( Dungeon.hero )){
			return Messages.get(this, name() + ".piercing_title");
		}
		//强化石·决斗家：破绽打击被方向改造后显示方向版名称（炫技 / 闪避打击）
		String dirTitle = directionTitle();
		if (dirTitle != null) return dirTitle;
		return Messages.get(this, name() + ".title");
	}

	public final String desc(){
		return desc(false);
	}

	public String desc(boolean metamorphed){
		//机关师·机甲驾驶员（2026-11-27）：构造物解析在该专精下显示「机甲增幅」效果
		if (this == EN_CONSTRUCT_ANALYSIS && Dungeon.hero != null
				&& Dungeon.hero.subClass == HeroSubClass.ENGINEER_MECHANIC){
			return Messages.get(this, name() + ".mecha_desc");
		}
		//强化石：选定方向后，被改造的天赋显示对应方向版本的描述
		String dirDesc = directionDesc();
		if (dirDesc != null){
			if (metamorphed){
				String metaDesc = Messages.get(this, name() + ".meta_desc");
				if (!metaDesc.equals(Messages.NO_TEXT_FOUND)){
					return dirDesc + "\n\n" + metaDesc;
				}
			}
			return dirDesc;
		}

		if (metamorphed){
			String metaDesc = Messages.get(this, name() + ".meta_desc");
			if (!metaDesc.equals(Messages.NO_TEXT_FOUND)){
				return Messages.get(this, name() + ".desc") + "\n\n" + metaDesc;
			}
		}
		//剑仙天赋的实际数值随悟性加点变化（2026-10-28 玩家口径）：
		//「剑力掌控 / 踏空斩」在基础描述后再追加一行「当前实际数值」，升级页面里看到的才是真实生效值。
		String desc = Messages.get(this, name() + ".desc");
		if (this == JX_SWORD_CTRL || this == JX_STEP_SLASH){
			String now = jianxianActualDesc();
			if (now != null) desc = desc + "\n\n" + now;
		}
		//剑仙·突破（2026-10-31）：拿到突破后在天赋描述末尾补一行该突破的实际效果
		if (this == JX_STEP_SLASH && Dungeon.hero != null){
			String extra = null;
			if (com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
					.hasPierceSlash( Dungeon.hero )){
				extra = Messages.get(this, name() + ".piercing_extra");
			} else if (com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
					.hasSnowSlash( Dungeon.hero )){
				extra = Messages.get(this, name() + ".snow_extra");
			}
			if (extra != null && !extra.equals( Messages.NO_TEXT_FOUND )) desc = desc + "\n\n" + extra;
		}
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active){
			String pokemon = pokemonModeDesc();
			if (pokemon != null) desc = desc + "\n\n" + pokemon;
		}
		return desc;
	}

	/** 宝可梦模式下实际转移给出战宠物的职业天赋效果。 */
	private String pokemonModeDesc(){
		switch (this){
			case HEARTY_MEAL:
				return "宝可梦模式：出战宠物生命低于 50% 时，进食额外恢复 3/6 点生命。";
			case IRON_WILL:
				return "宝可梦模式：出战宠物生命低于 50% 时获得自身最大生命 10%/15% 的护盾，持续 3 回合，触发后冷却 10 回合。";
			case IRON_STOMACH:
				return "宝可梦模式：进食时出战宠物也获得与英雄相同的进食伤害抗性。";
			case LIQUID_WILLPOWER:
				return "宝可梦模式：药剂增幅产生的护盾也会给予出战宠物。";
			case LETHAL_MOMENTUM:
				return "宝可梦模式：出战宠物击杀敌人时有 34%/67% 概率不消耗本次行动。";
			case LINGERING_MAGIC:
				return "宝可梦模式：出战宠物技能造成伤害时，也可消耗英雄的余威追踪并附加点数~2伤害。";
			case BACKUP_BARRIER:
				return "宝可梦模式：该天赋触发时，出战宠物也获得相同数值的护盾。";
			case ARCANE_VISION:
				return "宝可梦模式：出战宠物技能命中敌人时，也会延长其灵视感知 5/10 回合。";
			case SHIELD_BATTERY:
				return "宝可梦模式：储能护盾触发时，出战宠物也获得相同数值的护盾。";
			default:
				return null;
		}
	}

	/**
	 * 剑仙天赋的「当前实际数值」行（2026-10-28 玩家口径）。
	 * 只在「剑仙局 + 已点该天赋」时返回文案；选人界面（无 Dungeon.hero）或未加点返回 null，不追加任何行。
	 */
	private String jianxianActualDesc(){
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isClassOrMeta(HeroClass.JIANXIAN)) return null;
		int pts = hero.pointsInTalent( this );
		if (pts <= 0) return null;

		if (this == JX_SWORD_CTRL){
			//每把剑的伤害倍率 = 基础 20% + 悟性「剑力掌控增幅」每层 +5%，上限 70%（增幅 +50%）
			int ins = com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
					.insightCount( hero, com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs.INS_SWORD_CTRL );
			int per = Math.round( com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
					.volleyMultiplier( hero ) * 100 );
			int insBonus = Math.min( 50, ins * 5 );
			String txt = Messages.get( this, name() + ".now", per, insBonus );
			return txt.equals( Messages.NO_TEXT_FOUND ) ? null : txt;
		}

		//踏空斩：与 executeStepSlash 完全同一套算式（伤害区间 / 已损比例 / 对 BOSS 比例 / 冷却）
		int ins = com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
				.insightCount( hero, com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs.INS_STEP_SLASH );
		int min = (pts >= 2 ? 3 : 2) + ins;
		int max = (pts >= 2 ? 6 : 4) + ins;
		float missing = (pts >= 2 ? 0.05f : 0.04f) + 0.005f * ins;
		float boss = 0.01f + 0.002f * ins;
		int cd = pts >= 2 ? 80 : 90;
		//突破*穿心斩：对穿过的每个单位生效，全部伤害数值 ×0.65
		boolean pierce = com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
				.hasPierceSlash( hero );
		if (pierce){
			float mul = com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs.PIERCING_MULT;
			min = Math.max( 1, Math.round( min * mul ) );
			max = Math.max( min, Math.round( max * mul ) );
			missing *= mul;
			boss *= mul;
		}
		//保留 1 位小数（6.5% / 1.8%），避免浮点长尾
		float missingPct = Math.round( missing * 1000f ) / 10f;
		float bossPct = Math.round( boss * 1000f ) / 10f;
		String txt = Messages.get( this, name() + (pierce ? ".piercing_now" : ".now"),
				min, max, missingPct, bossPct, cd, ins );
		return txt.equals( Messages.NO_TEXT_FOUND ) ? null : txt;
	}

	//======================================================================
	// 强化石·专职预览（选人界面信息栏用；瞬态、不存档；关闭信息界面即清空）
	// 可用强化石「选方向」的职业：战士 / 盗贼 / 决斗家 / 牧师（与 SpecialStoneUse 一致）
	//======================================================================

	/** 预览中的职业（null=无预览） */
	private static HeroClass previewClass = null;
	/** 预览中的方向（0=无预览，1/2=DIR_A/DIR_B） */
	private static int previewDirection = 0;

	/** 该职业是否可用强化石选择「专职方向」（有专职方向才有预览入口）。 */
	public static boolean supportsSpecialization( HeroClass cls ){
		return cls == HeroClass.WARRIOR || cls == HeroClass.ROGUE
				|| cls == HeroClass.DUELIST || cls == HeroClass.CLERIC
				|| cls == HeroClass.HUNTRESS;
	}

	/** 某天赋是否属于该职业被「方向改造」的天赋（改方向后名称/描述会被替换）。 */
	public static boolean isDirectionTalent( HeroClass cls, Talent talent ){
		if (cls == null || talent == null) return false;
		if (cls == HeroClass.WARRIOR){
			return talent == IRON_WILL || talent == IMPROVISED_PROJECTILES
					//强化石·战士（两方向共用）：狂战士三天赋替换为「愤怒」系统方向版
					|| talent == ENDLESS_RAGE || talent == DEATHLESS_FURY || talent == ENRAGED_CATALYST;
		}
		if (cls == HeroClass.ROGUE){
			//刺客方向（DIR_B）：影铸造之刃/影塑之甲/完美映像替换为暗影斩版效果（忍者方向走原描述）
			return talent == PROTECTIVE_SHADOWS || talent == ROGUES_FORESIGHT
					|| talent == SHADOW_BLADE || talent == CLONED_ARMOR || talent == PERFECT_COPY;
		}
		if (cls == HeroClass.DUELIST){
			return talent == PATIENT_STRIKE || talent == LETHAL_HASTE || talent == LIQUID_AGILITY;
		}
		if (cls == HeroClass.CLERIC){
			return talent == SEARING_LIGHT || talent == DIVINE_SENSE;
		}
		if (cls == HeroClass.HUNTRESS){
			//方向1【精灵猎手】：追加打击/复春步伐/T4三件；方向2【艺术家】：追加打击/复春步伐/抵进射击/探地之矢
			return talent == FOLLOWUP_STRIKE || talent == REJUVENATING_STEPS
					|| talent == FAN_OF_BLADES || talent == PROJECTING_BLADES || talent == SPIRIT_BLADES
					|| talent == POINT_BLANK || talent == SEER_SHOT;
		}
		return false;
	}

	/** 设置专职预览：仅影响「名称 + 描述」的显示，不写入存档、不影响实际效果。 */
	public static void setPreview( HeroClass cls, int dir ){
		previewClass = cls;
		previewDirection = dir;
	}

	/** 清除专职预览（信息界面关闭时调用）。 */
	public static void clearPreview(){
		previewClass = null;
		previewDirection = 0;
	}

	/** 某天赋当前是否处于专职预览中（供 TalentButton 绘制描边）。 */
	public static boolean isPreviewing( Talent talent ){
		if (previewClass == null || previewDirection == 0){
			return false;
		}
		return isDirectionTalent( previewClass, talent );
	}

	/** 当前预览方向（0=无预览）。 */
	public static int previewDirection(){
		return previewDirection;
	}

	/** 强化石方向版描述：未使用/非本职业被改造天赋时返回 null（走原描述） */
	private String directionDesc(){
		HeroClass cls;
		int dir;
		Hero hero = Dungeon.hero;
		if (hero != null && hero.isAlive() && hero.stoneDirection != 0){
			cls = hero.heroClass;
			dir = hero.stoneDirection;
		} else if (previewClass != null && previewDirection != 0){
			//选人界面专职预览：无英雄时按预览职业/方向显示
			cls = previewClass;
			dir = previewDirection;
		} else {
			return null;
		}
		String key = null;
		if (cls == HeroClass.WARRIOR && dir != StoneDirectionFuncs.NONE
				&& (this == ENDLESS_RAGE || this == DEATHLESS_FURY || this == ENRAGED_CATALYST)){
			//强化石·战士（两方向共用）：狂战士三天赋的「愤怒」方向版描述
			key = name() + ".desc_stone";
		} else if (cls == HeroClass.WARRIOR && (this == IRON_WILL || this == IMPROVISED_PROJECTILES)){
			key = name() + (dir == StoneDirectionFuncs.DIR_A ? ".desc_guardian" : ".desc_spearhead");
		} else if (cls == HeroClass.ROGUE && (this == PROTECTIVE_SHADOWS || this == ROGUES_FORESIGHT)){
			key = name() + (dir == StoneDirectionFuncs.DIR_A ? ".desc_ninja" : ".desc_assassin");
		} else if (cls == HeroClass.ROGUE && dir == StoneDirectionFuncs.DIR_B
				&& (this == SHADOW_BLADE || this == CLONED_ARMOR || this == PERFECT_COPY)){
			//刺客方向：影铸造之刃/影塑之甲/完美映像的暗影斩版描述（忍者方向走原描述）
			key = name() + ".desc_assassin";
		} else if (cls == HeroClass.DUELIST
				&& (this == PATIENT_STRIKE || this == LETHAL_HASTE || this == LIQUID_AGILITY)){
			//决斗家方向：破绽打击→炫技/闪避打击；夺命余势、液蕴机敏换效果
			key = name() + (dir == StoneDirectionFuncs.DIR_A ? ".desc_weaponmaster" : ".desc_gracemaster");
		} else if (cls == HeroClass.CLERIC && (this == SEARING_LIGHT || this == DIVINE_SENSE)){
			//牧师方向：治愈牧师（方向1）/ 月影教派（方向2）
			key = name() + (dir == StoneDirectionFuncs.DIR_A ? ".desc_clhealer" : ".desc_clmoonsect");
		} else if (cls == HeroClass.HUNTRESS){
			//女猎手方向：1=精灵猎手（追加打击/复春步伐/T4三件）/ 2=艺术家（追加打击/复春步伐/抵进射击/探地之矢）
			if (dir == StoneDirectionFuncs.DIR_A && (this == FOLLOWUP_STRIKE || this == REJUVENATING_STEPS
					|| this == FAN_OF_BLADES || this == PROJECTING_BLADES || this == SPIRIT_BLADES)){
				key = name() + ".desc_elfhunter";
			} else if (dir == StoneDirectionFuncs.DIR_B && (this == FOLLOWUP_STRIKE || this == REJUVENATING_STEPS
					|| this == POINT_BLANK || this == SEER_SHOT)){
				key = name() + ".desc_artist";
			}
		}
		if (key == null) return null;
		String s = Messages.get(this, key);
		return s.equals(Messages.NO_TEXT_FOUND) ? null : s;
	}

	/** 强化石方向版天赋名：决斗家·破绽打击与牧师两天赋按方向改名，其余返回 null 走原名 */
	private String directionTitle(){
		HeroClass cls;
		int dir;
		Hero hero = Dungeon.hero;
		if (hero != null && hero.isAlive() && hero.stoneDirection != 0){
			cls = hero.heroClass;
			dir = hero.stoneDirection;
		} else if (previewClass != null && previewDirection != 0){
			cls = previewClass;
			dir = previewDirection;
		} else {
			return null;
		}
		String key = null;
		if (cls == HeroClass.WARRIOR && dir != StoneDirectionFuncs.NONE && this == ENRAGED_CATALYST){
			//强化石·战士（两方向共用）：怒气导魔 → 怒气狂魔
			key = name() + ".title_stone";
		} else if (cls == HeroClass.DUELIST && this == PATIENT_STRIKE){
			key = name() + (dir == StoneDirectionFuncs.DIR_A ? ".title_weaponmaster" : ".title_gracemaster");
		} else if (cls == HeroClass.HUNTRESS){
			//女猎手：方向1改名（植物庇护/扩大箭雨/灵能箭/全能附魔）；方向2改名（4的艺术/死亡收割/狙击/死亡恐惧）
			if (dir == StoneDirectionFuncs.DIR_A && (this == REJUVENATING_STEPS || this == FAN_OF_BLADES
					|| this == PROJECTING_BLADES || this == SPIRIT_BLADES)){
				key = name() + ".title_elfhunter";
			} else if (dir == StoneDirectionFuncs.DIR_B && (this == FOLLOWUP_STRIKE || this == REJUVENATING_STEPS
					|| this == POINT_BLANK || this == SEER_SHOT)){
				key = name() + ".title_artist";
			}
		} else if (cls == HeroClass.CLERIC){
			if (this == SEARING_LIGHT && dir == StoneDirectionFuncs.DIR_B){
				key = name() + ".title_clmoonsect";
			} else if (this == DIVINE_SENSE){
				key = name() + (dir == StoneDirectionFuncs.DIR_A ? ".title_clhealer" : ".title_clmoonsect");
			}
		}
		if (key == null) return null;
		String s = Messages.get(this, key);
		return s.equals(Messages.NO_TEXT_FOUND) ? null : s;
	}

	public static void onTalentUpgraded( Hero hero, Talent talent ){
		//统一攻击力属性：天赋升级会影响攻击力来源（攻击力增幅类天赋/充能等）→ 让描述缓存失效
		AttackPower.invalidate();
		//for metamorphosis
		if (talent == IRON_WILL && hero.heroClass != HeroClass.WARRIOR){
			Buff.affect(hero, BrokenSeal.WarriorShield.class);
		}

		if (talent == VETERANS_INTUITION && hero.pointsInTalent(VETERANS_INTUITION) == 2){
			if (hero.belongings.armor() != null && !ShardOfOblivion.passiveIDDisabled())  {
				hero.belongings.armor.identify();
			}
		}
		if (talent == THIEFS_INTUITION && hero.pointsInTalent(THIEFS_INTUITION) == 2){
			if (hero.belongings.ring instanceof Ring && !ShardOfOblivion.passiveIDDisabled()) {
				hero.belongings.ring.identify();
			}
			if (hero.belongings.misc instanceof Ring && !ShardOfOblivion.passiveIDDisabled()) {
				hero.belongings.misc.identify();
			}
			for (Item item : Dungeon.hero.belongings){
				if (item instanceof Ring){
					((Ring) item).setKnown();
				}
			}
		}
		if (talent == THIEFS_INTUITION && hero.pointsInTalent(THIEFS_INTUITION) == 1){
			if (hero.belongings.ring instanceof Ring) hero.belongings.ring.setKnown();
			if (hero.belongings.misc instanceof Ring) ((Ring) hero.belongings.misc).setKnown();
		}
		if (talent == ADVENTURERS_INTUITION && hero.pointsInTalent(ADVENTURERS_INTUITION) == 2){
			if (hero.belongings.weapon() != null && !ShardOfOblivion.passiveIDDisabled()){
				hero.belongings.weapon().identify();
			}
			if (hero.belongings.secondWep() != null && !ShardOfOblivion.passiveIDDisabled()){
				hero.belongings.secondWep().identify();
			}
		}

		if (talent == PROTECTIVE_SHADOWS && hero.invisible > 0
				&& !StoneDirectionFuncs.isRogueAssassin(hero)){
			Buff.affect(hero, Talent.ProtectiveShadowsTracker.class);
		}

		//骑士：获得「盾牌！」/「冲锋」时立即挂上常驻盾牌状态（提供主动格挡按钮与冲锋扫描）
		if (hero.isClassOrMeta(HeroClass.KNIGHT) && (talent == K_SHIELD || talent == K_CHARGE)){
			com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs.ensureShield(hero);
		}
		//骑士·盾牌精通升级瞬间：清掉可能残留的持盾状态，避免「激活时点天赋→永久持盾」
		if (hero.heroClass == HeroClass.KNIGHT && talent == K_SHIELD_MASTERY){
			com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
					.onShieldMasteryUpgraded(hero);
		}

		//强化石·战士方向A【持盾勇士】：钢铁意志→脱战护盾 Tracker
		if (talent == IRON_WILL && StoneDirectionFuncs.isWarriorGuardian(hero)){
			Buff.affect(hero, Talent.IronWillShieldTracker.class);
		}

		if (talent == LIGHT_CLOAK && hero.heroClass == HeroClass.ROGUE){
			for (Item item : Dungeon.hero.belongings.backpack){
				if (item instanceof CloakOfShadows){
					if (!hero.belongings.lostInventory() || item.keptThroughLostInventory()) {
						((CloakOfShadows) item).activate(Dungeon.hero);
					}
				}
			}
		}

		if (talent == HEIGHTENED_SENSES || talent == FARSIGHT || talent == DIVINE_SENSE){
			Dungeon.observe();
		}

		if (talent == TWIN_UPGRADES || talent == DESPERATE_POWER
				|| talent == STRONGMAN || talent == DURABLE_PROJECTILES){
			Item.updateQuickslot();
		}

		//吸血鬼（狂热信徒·嗜血疯狂者）：点选/升级的瞬间立即重算最大生命值，
		//使生命上限削减即时生效（不再等下次升级/药水等触发 updateHT 才扣减）
		if (talent == Z_VAMPIRE && hero.heroClass == HeroClass.ZEALOT){
			hero.updateHT( false );
		}

		//亡灵术士·黑暗之盾（女巫/维嘉共用）：选择/升级瞬间立即挂载状态buff，
		//保证状态栏图标与"准备好"粒子即时生效（首次挂载即武装）
		if (talent == NC_VIKJA_DARK_SHIELD){
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DarkShieldBuff shield =
					Buff.affect(hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DarkShieldBuff.class);
			shield.ensureArmed();
		}

		if (talent == UNENCUMBERED_SPIRIT && hero.pointsInTalent(talent) == 3){
			Item toGive = new ClothArmor().identify();
			if (!toGive.collect()){
				Dungeon.level.drop(toGive, hero.pos).sprite.drop();
			}
			toGive = new Gloves().identify();
			if (!toGive.collect()){
				Dungeon.level.drop(toGive, hero.pos).sprite.drop();
			}
		}

		if (talent == LIGHT_READING && hero.heroClass == HeroClass.CLERIC){
			for (Item item : Dungeon.hero.belongings.backpack){
				if (item instanceof HolyTome){
					if (!hero.belongings.lostInventory() || item.keptThroughLostInventory()) {
						((HolyTome) item).activate(Dungeon.hero);
					}
				}
			}
		}

		//if we happen to have spirit form applied with a ring of might
		if (talent == SPIRIT_FORM){
			Dungeon.hero.updateHT(false);
		}

		//元素精灵·自适应魔法石：确保元素之石回充监控存在（未装备也可充能）
		if (talent == EF_ADAPTIVE_STONE){
			com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ElementalStone.ensureRechargeTicker(hero);
		}

		//强化石：方向生效时的天赋改造挂载（钢铁意志→脱战护盾/蓄能，盗贼直觉→显型等）
		StoneDirectionFuncs.onTalentUpgraded(hero, talent);

		//骑士：加点后确保无畏/七进七出/不灭的层数 Buff 已挂载
		if (hero.isClassOrMeta(HeroClass.KNIGHT)){
			com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
					.ensureCombatBuffs(hero);
		}

		//恶魔法师：加点后确保「邪恶碎片 / 珠光魔杖 / 奥数护盾」的追踪 Buff 已挂载
		if (talent == EM_SHARD || talent == EM_PEARL_WAND || talent == EM_ARCANE_SHIELD){
			com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs
					.ensurePassiveBuffs(hero);
		}
	}

	public static class CachedRationsDropped extends CounterBuff{{revivePersists = true;}};
	public static class NatureBerriesDropped extends CounterBuff{{revivePersists = true;}};

	public static void onFoodEaten( Hero hero, float foodVal, Item foodSource ){
		if (hero.hasTalent(HEARTY_MEAL)){
			//4/6 HP healed, when hero is below 33% health (with a little rounding up)
			if (hero.HP/(float)hero.HT < 0.334f) {
				int healing = 2 + 2 * hero.pointsInTalent(HEARTY_MEAL);
				hero.HP = Math.min(hero.HP + healing, hero.HT);
				hero.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(healing), FloatingText.HEALING);

			}
		}
		if (hero.hasTalent(IRON_STOMACH)){
			if (hero.cooldown() > 0) {
				Buff.affect(hero, WarriorFoodImmunity.class, hero.cooldown());
			}
		}
		if (hero.hasTalent(EMPOWERING_MEAL)){
			//2/3 bonus wand damage for next 3 zaps
			Buff.affect( hero, WandEmpower.class).set(1 + hero.pointsInTalent(EMPOWERING_MEAL), 3);
			ScrollOfRecharging.charge( hero );
		}
		int wandChargeTurns = 0;
		if (hero.hasTalent(ENERGIZING_MEAL)){
			//5/8 turns of recharging
			wandChargeTurns += 2 + 3*hero.pointsInTalent(ENERGIZING_MEAL);
		}
		int artifactChargeTurns = 0;
		if (hero.hasTalent(MYSTICAL_MEAL)){
			//3/5 turns of recharging
			artifactChargeTurns += 1 + 2*hero.pointsInTalent(MYSTICAL_MEAL);
		}
		if (hero.hasTalent(INVIGORATING_MEAL)){
			//effectively 1/2 turns of haste
			Buff.prolong( hero, Haste.class, 0.67f+hero.pointsInTalent(INVIGORATING_MEAL));
		}
		if (hero.hasTalent(STRENGTHENING_MEAL)){
			//3 bonus physical damage for next 2/3 attacks
			Buff.affect( hero, PhysicalEmpower.class).set(3, 1 + hero.pointsInTalent(STRENGTHENING_MEAL));
		}
		if (hero.hasTalent(FOCUSED_MEAL)){
			if (hero.heroClass == HeroClass.DUELIST){
				//0.67/1 charge for the duelist
				Buff.affect( hero, MeleeWeapon.Charger.class ).gainCharge((hero.pointsInTalent(FOCUSED_MEAL)+1)/3f);
				ScrollOfRecharging.charge( hero );
			} else {
				// lvl/3 / lvl/2 bonus dmg on next hit for other classes
				Buff.affect( hero, PhysicalEmpower.class).set(Math.round(hero.lvl / (4f - hero.pointsInTalent(FOCUSED_MEAL))), 1);
			}
		}
		if (hero.hasTalent(SATIATED_SPELLS)){
			if (hero.heroClass == HeroClass.CLERIC) {
				Buff.affect(hero, SatiatedSpellsTracker.class);
			} else {
				//3/5 shielding, delayed up to 10 turns
				int amount = 1 + 2*hero.pointsInTalent(SATIATED_SPELLS);
				Barrier b = Buff.affect(hero, Barrier.class);
				if (b.shielding() <= amount){
					b.setShield(amount);
					b.delay(Math.max(10-b.cooldown(), 0));
				}
			}
		}
		if (hero.hasTalent(ENLIGHTENING_MEAL)){
			if (hero.heroClass == HeroClass.CLERIC) {
				HolyTome tome = hero.belongings.getItem(HolyTome.class);
				if (tome != null) {
					// 2/3 of a charge at +1, 1 full charge at +2
					tome.directCharge( (1+hero.pointsInTalent(ENLIGHTENING_MEAL))/3f );
					ScrollOfRecharging.charge(hero);
				}
			} else {
				//2/3 turns of recharging, both kinds
				wandChargeTurns += 1 + hero.pointsInTalent(ENLIGHTENING_MEAL);
				artifactChargeTurns += 1 + hero.pointsInTalent(ENLIGHTENING_MEAL);
			}
		}

		//we process these at the end as they can stack together from some talents
		if (wandChargeTurns > 0){
			Buff.prolong( hero, Recharging.class, wandChargeTurns );
			ScrollOfRecharging.charge( hero );
			SpellSprite.show(hero, SpellSprite.CHARGE);
		}
		if (artifactChargeTurns > 0){
			ArtifactRecharge buff = Buff.affect( hero, ArtifactRecharge.class);
			if (buff.left() < artifactChargeTurns){
				buff.set(artifactChargeTurns).ignoreHornOfPlenty = foodSource instanceof HornOfPlenty;
			}
			ScrollOfRecharging.charge( hero );
			SpellSprite.show(hero, SpellSprite.CHARGE, 0, 1, 1);
		}

		//宝可梦模式：宠物继承进食类天赋（丰盛一餐 / 钢铁之胃）
		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetTalentSupport.onFoodEaten( hero );
	}

	public static class WarriorFoodImmunity extends FlavourBuff{
		{ actPriority = HERO_PRIO+1; }
	}

	public static float itemIDSpeedFactor( Hero hero, Item item ){
		float factor = 1f;

		// Affected by both Warrior(1.75x/2.5x) and Duelist(2.5x/inst.) talents
		if (item instanceof MeleeWeapon){
			factor *= 1f + 1.5f*hero.pointsInTalent(ADVENTURERS_INTUITION); //instant at +2 (see onItemEquipped)
			factor *= 1f + 0.75f*hero.pointsInTalent(VETERANS_INTUITION);
		}
		// Affected by both Warrior(2.5x/inst.) and Duelist(1.75x/2.5x) talents
		if (item instanceof Armor){
			factor *= 1f + 0.75f*hero.pointsInTalent(ADVENTURERS_INTUITION);
			factor *= 1f + hero.pointsInTalent(VETERANS_INTUITION); //instant at +2 (see onItemEquipped)
		}
		// 3x/instant for Mage (see Wand.wandUsed())
		if (item instanceof Wand){
			factor *= 1f + 2.0f*hero.pointsInTalent(SCHOLARS_INTUITION);
		}
		// 3x/instant speed with Huntress talent (see MissileWeapon.proc)
		if (item instanceof MissileWeapon){
			factor *= 1f + 2.0f*hero.pointsInTalent(SURVIVALISTS_INTUITION);
		}
		// 2x/instant for Rogue (see onItemEqupped), also id's type on equip/on pickup
		if (item instanceof Ring){
			factor *= 1f + hero.pointsInTalent(THIEFS_INTUITION);
		}
		// 武器专精：大力士的武器与护甲鉴定速度+75%（+2装备即鉴定，见onItemEquipped）
		//（蜕变秘卷：其他职业获得该天赋后同样放行）
		if (hero.isClassOrMeta( HeroClass.STRONGMAN )
				&& (item instanceof Weapon || item instanceof Armor)){
			factor *= 1f + 0.75f*hero.pointsInTalent(SM_WEAPONRY);
		}
		// 变怪物挑战·怪物天赋：监狱守卫·武器专精（武器）/ 寄居蟹·护甲精通（护甲）——×1.75 鉴定速度
		if (item instanceof Weapon){
			factor *= com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
					.prisonWeaponIDSpeed( hero );
		}
		if (item instanceof Armor){
			factor *= com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs
					.hermitArmorIDSpeed( hero );
		}
		// 骑士·护甲专精：护甲鉴定速度 +75%（+2 装备即鉴定，见 onItemEquipped）
		if (hero.isClassOrMeta(HeroClass.KNIGHT) && item instanceof Armor
				&& hero.pointsInTalent(K_ARMOR_MASTERY) > 0){
			factor *= 1.75f;
		}
		// 剑仙·武器精通：近战武器鉴定速度 +75%（+2 装备即鉴定，见 onItemEquipped）
		if (hero.isClassOrMeta(HeroClass.JIANXIAN) && item instanceof MeleeWeapon){
			factor *= 1f + 0.75f*hero.pointsInTalent(JX_WEAPON_MASTERY);
		}
		return factor;
	}

	public static void onPotionUsed( Hero hero, int cell, float factor ){
		if (hero.hasTalent(LIQUID_WILLPOWER)){
			// 6.5/10% of max HP
			int shieldToGive = Math.round( factor * hero.HT * (0.030f + 0.035f*hero.pointsInTalent(LIQUID_WILLPOWER)));
			//飘字显示实际生效值（含治疗护盾词条增幅）
			Barrier barrier = Buff.affect(hero, Barrier.class);
			barrier.setShield(shieldToGive);
			hero.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(barrier.shielding()), FloatingText.SHIELDING);
			//宝可梦模式：宠物获得相同数值的护盾
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetTalentSupport
					.givePetShield( shieldToGive );
		}
		if (hero.hasTalent(LIQUID_NATURE)){
			ArrayList<Integer> grassCells = new ArrayList<>();
			for (int i : PathFinder.NEIGHBOURS9){
				grassCells.add(cell+i);
			}
			Random.shuffle(grassCells);
			for (int grassCell : grassCells){
				Char ch = Actor.findChar(grassCell);
				if (ch != null && ch.alignment == Char.Alignment.ENEMY){
					//1/2 turns of roots
					Buff.affect(ch, Roots.class, factor * hero.pointsInTalent(LIQUID_NATURE));
				}
				if (Dungeon.level.map[grassCell] == Terrain.EMPTY ||
						Dungeon.level.map[grassCell] == Terrain.EMBERS ||
						Dungeon.level.map[grassCell] == Terrain.EMPTY_DECO){
					Level.set(grassCell, Terrain.GRASS);
					GameScene.updateMap(grassCell);
				}
				CellEmitter.get(grassCell).burst(LeafParticle.LEVEL_SPECIFIC, 4);
			}
			// 4/6 cells total
			int totalGrassCells = (int) (factor * (2 + 2 * hero.pointsInTalent(LIQUID_NATURE)));
			while (grassCells.size() > totalGrassCells){
				grassCells.remove(0);
			}
			for (int grassCell : grassCells){
				int t = Dungeon.level.map[grassCell];
				if ((t == Terrain.EMPTY || t == Terrain.EMPTY_DECO || t == Terrain.EMBERS
						|| t == Terrain.GRASS || t == Terrain.FURROWED_GRASS)
						&& Dungeon.level.plants.get(grassCell) == null){
					Level.set(grassCell, Terrain.HIGH_GRASS);
					GameScene.updateMap(grassCell);
				}
			}
			Dungeon.observe();
		}
		//亡灵术士药水大师 +2/+3：扔出/使用药水后下次释放的法杖等级+1/+2
		com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.onWitchPotionEmpower(hero);
	}

	public static void onScrollUsed( Hero hero, int pos, float factor, Class<?extends Item> cls ){
		if (hero.hasTalent(INSCRIBED_POWER)){
			// 2/3 empowered wand zaps
			Buff.affect(hero, ScrollEmpower.class).reset((int) (factor * (1 + hero.pointsInTalent(INSCRIBED_POWER))));
		}
		if (hero.hasTalent(INSCRIBED_STEALTH)){
			// 3/5 turns of stealth
			Buff.affect(hero, Invisibility.class, factor * (1 + 2*hero.pointsInTalent(INSCRIBED_STEALTH)));
			Sample.INSTANCE.play( Assets.Sounds.MELD );
		}
		if (hero.hasTalent(RECALL_INSCRIPTION) && Scroll.class.isAssignableFrom(cls) && cls != ScrollOfUpgrade.class){
			if (hero.heroClass == HeroClass.CLERIC){
				Buff.prolong(hero, RecallInscription.UsedItemTracker.class, hero.pointsInTalent(RECALL_INSCRIPTION) == 2 ? 300 : 10).item = cls;
			} else {
				// 10/15%
				if (Random.Int(20) < 1 + hero.pointsInTalent(RECALL_INSCRIPTION)){
					Reflection.newInstance(cls).collect();
					GLog.p(Messages.get(Talent.class, RECALL_INSCRIPTION.name() + ".refunded"));
				}
			}
		}
	}

	public static void onRunestoneUsed( Hero hero, int pos, Class<?extends Item> cls ){
		if (hero.hasTalent(RECALL_INSCRIPTION) && Runestone.class.isAssignableFrom(cls)){
			if (hero.heroClass == HeroClass.CLERIC){
				Buff.prolong(hero, RecallInscription.UsedItemTracker.class, hero.pointsInTalent(RECALL_INSCRIPTION) == 2 ? 300 : 10).item = cls;
			} else {

				//don't trigger on 1st intuition use
				if (cls.equals(StoneOfIntuition.class) && hero.buff(StoneOfIntuition.IntuitionUseTracker.class) != null){
					return;
				}
				// 10/15%
				if (Random.Int(20) < 1 + hero.pointsInTalent(RECALL_INSCRIPTION)){
					Reflection.newInstance(cls).collect();
					GLog.p(Messages.get(Talent.class, RECALL_INSCRIPTION.name() + ".refunded"));
				}
			}
		}
	}

	public static void onArtifactUsed( Hero hero ){
		if (hero.hasTalent(ENHANCED_RINGS)){
			Buff.prolong(hero, EnhancedRings.class, 3f*hero.pointsInTalent(ENHANCED_RINGS));
		}

		if (Dungeon.hero.heroClass != HeroClass.CLERIC
				&& Dungeon.hero.hasTalent(Talent.DIVINE_SENSE)){
			Buff.prolong(Dungeon.hero, DivineSense.DivineSenseTracker.class, Dungeon.hero.cooldown()+1);
		}

		// 10/20/30%
		if (Dungeon.hero.heroClass != HeroClass.CLERIC
				&& Dungeon.hero.hasTalent(Talent.CLEANSE)
				&& Random.Int(10) < Dungeon.hero.pointsInTalent(Talent.CLEANSE)){
			boolean removed = false;
			for (Buff b : Dungeon.hero.buffs()) {
				if (b.type == Buff.buffType.NEGATIVE
						&& !(b instanceof LostInventory)
						//不朽之渴：斗篷自带的渴血计时不属于可净化负面状态
						&& !(b instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ImmortalThirstBuff)) {
					b.detach();
					removed = true;
				}
			}
			if (removed && Dungeon.hero.sprite != null) {
				new Flare( 6, 32 ).color(0xFF4CD2, true).show( Dungeon.hero.sprite, 2f );
			}
		}
	}

	public static void onItemEquipped( Hero hero, Item item ){
		//成就「过激忘词」：装备了「已带词条」的物品 ⇒ 本局判定作废
		//（此处是所有装备路径的唯一汇合点：KindOfWeapon/Armor/KindofMisc.doEquip 与强化石强制装备）
		if (item != null && item.hasAffixes()){
			com.shatteredpixel.shatteredpixeldungeon.Badges.markForgetWordDirty();
		}
		boolean identify = false;
		if (hero.pointsInTalent(VETERANS_INTUITION) == 2 && item instanceof Armor){
			identify = true;
		}
		if (hero.hasTalent(THIEFS_INTUITION) && item instanceof Ring){
			if (hero.pointsInTalent(THIEFS_INTUITION) == 2){
				identify = true;
			}
			((Ring) item).setKnown();
		}
		if (hero.pointsInTalent(ADVENTURERS_INTUITION) == 2 && item instanceof Weapon){
			identify = true;
		}
		// 武器专精+2：大力士装备武器时立即鉴定（玩家口径 2026-10-31：只认武器，不再是所有物品）
		if (hero.pointsInTalent(SM_WEAPONRY) == 2 && item instanceof Weapon){
			identify = true;
		}
		// 变怪物挑战·怪物天赋：武器专精+2（装备武器即鉴定）/ 护甲精通+2（装备护甲即鉴定）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.instantIdentifyOnEquip(hero, item)){
			identify = true;
		}
		// 骑士·护甲专精+2：装备护甲即鉴定
		if (hero.isClassOrMeta(HeroClass.KNIGHT) && hero.pointsInTalent(K_ARMOR_MASTERY) == 2 && item instanceof Armor){
			identify = true;
		}
		// 剑仙·武器精通+2：装备近战武器即鉴定
		if (hero.isClassOrMeta(HeroClass.JIANXIAN)
				&& hero.pointsInTalent(JX_WEAPON_MASTERY) == 2 && item instanceof MeleeWeapon){
			identify = true;
		}
		// 骑士·盾牌专精：装备盾牌武器即鉴定
		if (hero.heroClass == HeroClass.KNIGHT && hero.hasTalent(K_SHIELD_SPECIALTY)
				&& com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs.isShieldWeapon(item)){
			identify = true;
		}

		if (identify) {
			if (ShardOfOblivion.passiveIDDisabled()) {
				if (item instanceof Weapon){
					((Weapon) item).setIDReady();
				} else if (item instanceof Armor){
					((Armor) item).setIDReady();
				} else if (item instanceof Ring){
					((Ring) item).setIDReady();
				}
			} else {
				item.identify();
			}
		}
	}

	public static void onItemCollected( Hero hero, Item item ){
		if (hero.pointsInTalent(THIEFS_INTUITION) == 2){
			if (item instanceof Ring) ((Ring) item).setKnown();
		}
	}

	public static int onAttackProc( Hero hero, Char enemy, int dmg ){

		if (hero.hasTalent(Talent.PROVOKED_ANGER)
			&& hero.buff(ProvokedAngerTracker.class) != null){
			dmg += 1 + 2*hero.pointsInTalent(Talent.PROVOKED_ANGER);
			hero.buff(ProvokedAngerTracker.class).detach();
		}

		if (hero.hasTalent(Talent.LINGERING_MAGIC)
				&& hero.buff(LingeringMagicTracker.class) != null){
			dmg += Random.IntRange(hero.pointsInTalent(Talent.LINGERING_MAGIC) , 2);
			hero.buff(LingeringMagicTracker.class).detach();
		}

		if (hero.hasTalent(Talent.SUCKER_PUNCH)
				&& enemy instanceof Mob && ((Mob) enemy).surprisedBy(hero)
				&& enemy.buff(SuckerPunchTracker.class) == null){
			dmg += Random.IntRange(hero.pointsInTalent(Talent.SUCKER_PUNCH) , 2);
			Buff.affect(enemy, SuckerPunchTracker.class);
		}

		if (hero.hasTalent(Talent.FOLLOWUP_STRIKE) && enemy.isAlive() && enemy.alignment == Char.Alignment.ENEMY) {
			if (hero.belongings.attackingWeapon() instanceof MissileWeapon
					&& !((MissileWeapon) hero.belongings.attackingWeapon()).spawnedForEffect) {
				Buff.prolong(hero, FollowupStrikeTracker.class, 5f).object = enemy.id();
			} else if (hero.buff(FollowupStrikeTracker.class) != null
					&& hero.buff(FollowupStrikeTracker.class).object == enemy.id()){
				dmg += 1 + hero.pointsInTalent(FOLLOWUP_STRIKE);
				hero.buff(FollowupStrikeTracker.class).detach();
			}
		}

		if (hero.buff(Talent.SpiritBladesTracker.class) != null
				&& Random.Int(10) < 3*hero.pointsInTalent(Talent.SPIRIT_BLADES)){
			SpiritBow bow = hero.belongings.getItem(SpiritBow.class);
			if (bow != null) dmg = bow.proc( hero, enemy, dmg );
			hero.buff(Talent.SpiritBladesTracker.class).detach();
		}

		if (hero.hasTalent(DEADLY_FOLLOWUP) && enemy.alignment == Char.Alignment.ENEMY) {
			if (hero.belongings.attackingWeapon() instanceof MissileWeapon
					&& !((MissileWeapon) hero.belongings.attackingWeapon()).spawnedForEffect) {
				if (!(hero.belongings.attackingWeapon() instanceof SpiritBow.SpiritArrow)) {
					Buff.prolong(hero, DeadlyFollowupTracker.class, 5f).object = enemy.id();
				}
			} else if (hero.buff(DeadlyFollowupTracker.class) != null
					&& hero.buff(DeadlyFollowupTracker.class).object == enemy.id()){
				dmg = Math.round(dmg * (1.0f + .1f*hero.pointsInTalent(DEADLY_FOLLOWUP)));
			}
		}

		dmg = com.shatteredpixel.shatteredpixeldungeon.actors.strongman.StrongmanTalentFuncs.onAttackProc(hero, enemy, dmg);
		dmg = com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.onAttackProc(hero, enemy, dmg);

		return dmg;
	}

	public static class ProvokedAngerTracker extends FlavourBuff{
		{ type = Buff.buffType.POSITIVE; }
		public int icon() { return BuffIndicator.WEAPON; }
		public void tintIcon(Image icon) { icon.hardlight(1.43f, 1.43f, 1.43f); }
		public float iconFadePercent() { return Math.max(0, 1f - (visualcooldown() / 5)); }
	}
	public static class LingeringMagicTracker extends FlavourBuff{
		{ type = Buff.buffType.POSITIVE; }
		public int icon() { return BuffIndicator.WEAPON; }
		public void tintIcon(Image icon) { icon.hardlight(1.43f, 1.43f, 0f); }
		public float iconFadePercent() { return Math.max(0, 1f - (visualcooldown() / 5)); }
	}
	public static class SuckerPunchTracker extends Buff{};
	public static class FollowupStrikeTracker extends FlavourBuff{
		public int object;
		{ type = Buff.buffType.POSITIVE; }
		public int icon() { return BuffIndicator.INVERT_MARK; }
		public void tintIcon(Image icon) { icon.hardlight(0f, 0.75f, 1f); }
		public float iconFadePercent() { return Math.max(0, 1f - (visualcooldown() / 5)); }
		private static final String OBJECT    = "object";
		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(OBJECT, object);
		}
		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			object = bundle.getInt(OBJECT);
		}
	};

	public static final int MAX_TALENT_TIERS = 4;

	public static void initClassTalents( Hero hero ){
		initClassTalents( hero.heroClass, hero.talents, hero.metamorphedTalents );
	}

	public static void initClassTalents( HeroClass cls, ArrayList<LinkedHashMap<Talent, Integer>> talents){
		initClassTalents( cls, talents, new LinkedHashMap<>());
	}

	public static void initClassTalents( HeroClass cls, ArrayList<LinkedHashMap<Talent, Integer>> talents, LinkedHashMap<Talent, Talent> replacements ){
		while (talents.size() < MAX_TALENT_TIERS){
			talents.add(new LinkedHashMap<>());
		}

		ArrayList<Talent> tierTalents = new ArrayList<>();

		//tier 1
		switch (cls){
			case WARRIOR: default:
				Collections.addAll(tierTalents, HEARTY_MEAL, VETERANS_INTUITION, PROVOKED_ANGER, IRON_WILL);
				break;
			case MAGE:
				Collections.addAll(tierTalents, EMPOWERING_MEAL, SCHOLARS_INTUITION, LINGERING_MAGIC, BACKUP_BARRIER);
				break;
			case ROGUE:
				Collections.addAll(tierTalents, CACHED_RATIONS, THIEFS_INTUITION, SUCKER_PUNCH, PROTECTIVE_SHADOWS);
				break;
			case HUNTRESS:
				Collections.addAll(tierTalents, NATURES_BOUNTY, SURVIVALISTS_INTUITION, FOLLOWUP_STRIKE, NATURES_AID);
				break;
			case DUELIST:
				Collections.addAll(tierTalents, STRENGTHENING_MEAL, ADVENTURERS_INTUITION, PATIENT_STRIKE, AGGRESSIVE_BARRIER);
				break;
			case CLERIC:
				Collections.addAll(tierTalents, SATIATED_SPELLS, HOLY_INTUITION, SEARING_LIGHT, SHIELD_OF_LIGHT);
				break;
			case STRONGMAN:
				Collections.addAll(tierTalents, SM_BULLY, SM_POTATO, SM_VITALITY, SM_WEAPONRY);
				break;
			case NECROMANCER:
				Collections.addAll(tierTalents, NC_CURSE, NC_SOUL_DEVOUR, NC_FEAR_GROWTH, NC_RAVEN_SIGHT);
				break;
			case ZEALOT:
				//T1天赋：狼吞虎咽/禁忌邪术/去而往返/流血之殇
				Collections.addAll(tierTalents, Z_GORGE, Z_FORBIDDEN, Z_RETURN, Z_BLEED_WOE);
				break;
			case ELEMENTAL_ELF:
				//T1天赋：精灵飞行/液蕴五行/复苏/素食之胃
				Collections.addAll(tierTalents, EF_FLIGHT, EF_FIVE_ELEMENTS, EF_REGROWTH, EF_VEGGIE);
				break;
			case KNIGHT:
				//T1：骑士礼仪/护甲专精/无畏/剑类专精
				Collections.addAll(tierTalents, K_CHIVALRY, K_ARMOR_MASTERY, K_FEARLESS, K_SWORD_MASTERY);
				break;
			case JIANXIAN:
				//T1：剑力掌控/武器精通/格挡/变化之术
				Collections.addAll(tierTalents, JX_SWORD_CTRL, JX_WEAPON_MASTERY, JX_PARRY, JX_TRANSMUTE);
				break;
			case ENGINEER:
				//T1：浆果采集/挖掘打击/更深的挖掘/沙袋建筑
				Collections.addAll(tierTalents, EN_BERRY_FORAGE, EN_DIG_SMITE, EN_DEEP_DIG, EN_SANDBAG);
				break;
		}
		for (Talent talent : tierTalents){
			if (replacements.containsKey(talent)){
				talent = replacements.get(talent);
			}
			talents.get(0).put(talent, 0);
		}
		tierTalents.clear();

		//tier 2
		switch (cls){
			case WARRIOR: default:
				Collections.addAll(tierTalents, IRON_STOMACH, LIQUID_WILLPOWER, RUNIC_TRANSFERENCE, LETHAL_MOMENTUM, IMPROVISED_PROJECTILES);
				break;
			case MAGE:
				Collections.addAll(tierTalents, ENERGIZING_MEAL, INSCRIBED_POWER, WAND_PRESERVATION, ARCANE_VISION, SHIELD_BATTERY);
				break;
			case ROGUE:
				Collections.addAll(tierTalents, MYSTICAL_MEAL, INSCRIBED_STEALTH, WIDE_SEARCH, SILENT_STEPS, ROGUES_FORESIGHT);
				break;
			case HUNTRESS:
				Collections.addAll(tierTalents, INVIGORATING_MEAL, LIQUID_NATURE, REJUVENATING_STEPS, HEIGHTENED_SENSES, DURABLE_PROJECTILES);
				break;
			case DUELIST:
				Collections.addAll(tierTalents, FOCUSED_MEAL, LIQUID_AGILITY, WEAPON_RECHARGING, LETHAL_HASTE, SWIFT_EQUIP);
				break;
			case CLERIC:
				Collections.addAll(tierTalents, ENLIGHTENING_MEAL, RECALL_INSCRIPTION, SUNRAY, DIVINE_SENSE, BLESS);
				break;
			case STRONGMAN:
				Collections.addAll(tierTalents, SM_STRONG, SM_FEARLESS, SM_VANGUARD, SM_SLEDGE);
				break;
			case NECROMANCER:
				Collections.addAll(tierTalents, NC_MALIGN_SPREAD, NC_SHADOW_STEP, NC_CHARLIES_WHISPER, NC_WHISPERS, NC_DARK_CORNER);
				break;
			case ZEALOT:
				//T2天赋：领域强化/宽广领域/滋养/血色之盾/无血者
				Collections.addAll(tierTalents, Z_DOMAIN_BUFF, Z_WIDE_DOMAIN, Z_NOURISH, Z_BLOOD_SHIELD, Z_EXSANGUINE);
				break;
			case ELEMENTAL_ELF:
				//T2天赋：生机绽放/丛林之隐/元素之杖/珍馐蜜露/来自森林的伙伴
				Collections.addAll(tierTalents, EF_BLOOM, EF_JUNGLE, EF_STAFF, EF_NECTAR, EF_COMPANION);
				break;
			case KNIGHT:
				//T2：盾牌！/能量吸收/维修匠/冲锋/护甲提升
				Collections.addAll(tierTalents, K_SHIELD, K_ENERGY_ABSORB, K_REPAIRMAN, K_CHARGE, K_ARMOR_BOOST);
				break;
			case JIANXIAN:
				//T2：踏空斩/悟心剑决/净心/悟性
				Collections.addAll(tierTalents, JX_STEP_SLASH, JX_MEDITATION, JX_CALM_MIND, JX_INSIGHT);
				break;
			case ENGINEER:
				//T2：干劲十足/泡茶/能工巧匠/拆除/多功能陷阱
				Collections.addAll(tierTalents, EN_VIGOR, EN_TEA, EN_CRAFTSMAN, EN_DISARM, EN_DOOR_TRAP);
				break;
		}
		for (Talent talent : tierTalents){
			if (replacements.containsKey(talent)){
				talent = replacements.get(talent);
			}
			talents.get(1).put(talent, 0);
		}
		tierTalents.clear();

		//tier 3
		switch (cls){
			case WARRIOR: default:
				Collections.addAll(tierTalents, HOLD_FAST, STRONGMAN);
				break;
			case MAGE:
				Collections.addAll(tierTalents, DESPERATE_POWER, ALLY_WARP);
				break;
			case ROGUE:
				Collections.addAll(tierTalents, ENHANCED_RINGS, LIGHT_CLOAK);
				break;
			case HUNTRESS:
				Collections.addAll(tierTalents, POINT_BLANK, SEER_SHOT);
				break;
			case DUELIST:
				Collections.addAll(tierTalents, PRECISE_ASSAULT, DEADLY_FOLLOWUP);
				break;
			case CLERIC:
				Collections.addAll(tierTalents, CLEANSE, LIGHT_READING);
				break;
			case STRONGMAN:
				//Strongman has no class tier-3 talents; subclass talents are injected below.
				break;
			case NECROMANCER:
				//亡灵术士无职业T3天赋；子职业天赋后续迭代注入
				break;
			case ZEALOT:
				//狂热信徒无职业T3天赋；子职业天赋阶段D注入
				break;
			case ELEMENTAL_ELF:
				//元素精灵无职业T3天赋；子职业天赋后续注入
				break;
			case KNIGHT:
				//骑士无职业T3天赋；子职业「圣光骑士」天赋后续注入
				break;
			case JIANXIAN:
				//剑仙无职业T3天赋；三层专精（千万剑决 / 盘古重剑）天赋在阶段5注入
				break;
			case ENGINEER:
				//T3 基座为空：机关师三层天赋全部来自专精（建筑学博士 / 机甲驾驶员）
				break;
		}
		for (Talent talent : tierTalents){
			if (replacements.containsKey(talent)){
				talent = replacements.get(talent);
			}
			talents.get(2).put(talent, 0);
		}
		tierTalents.clear();

		//tier4
		//TBD
	}

	/** 各职业"职业天赋集合"缓存（T1~T3），用于蜕变秘卷跨职业放行判定。 */
	private static final HashMap<HeroClass, HashSet<Talent>> CLASS_TALENT_CACHE = new HashMap<>();

	/** 判断某天赋是否属于指定职业的职业天赋（T1~T3）。 */
	public static boolean isClassTalentOf( HeroClass cls, Talent talent ){
		if (cls == null || talent == null) return false;
		HashSet<Talent> set = CLASS_TALENT_CACHE.get( cls );
		if (set == null){
			set = new HashSet<>();
			ArrayList<LinkedHashMap<Talent, Integer>> list = new ArrayList<>();
			initClassTalents( cls, list );
			for (LinkedHashMap<Talent, Integer> tier : list) set.addAll( tier.keySet() );
			CLASS_TALENT_CACHE.put( cls, set );
		}
		return set.contains( talent );
	}

	public static void initSubclassTalents( Hero hero ){
		initSubclassTalents( hero.subClass, hero.talents );

		//狂暴战士：挂载主动技 Buff（提供「狂暴」按钮、并管理 60 回合冷却）
		if (hero.subClass == HeroSubClass.RAGE_WARRIOR){
			Buff.affect( hero, com.shatteredpixel.shatteredpixeldungeon.actors.warrior.RageWarriorRage.class );
		}
	}

	public static void initSubclassTalents( HeroSubClass cls, ArrayList<LinkedHashMap<Talent, Integer>> talents ){
		if (cls == HeroSubClass.NONE) return;

		while (talents.size() < MAX_TALENT_TIERS){
			talents.add(new LinkedHashMap<>());
		}

		ArrayList<Talent> tierTalents = new ArrayList<>();

		//tier 3
		switch (cls){
			case BERSERKER: default:
				Collections.addAll(tierTalents, ENDLESS_RAGE, DEATHLESS_FURY, ENRAGED_CATALYST);
				break;
			case GLADIATOR:
				Collections.addAll(tierTalents, CLEAVE, LETHAL_DEFENSE, ENHANCED_COMBO);
				break;
			case RAGE_WARRIOR:
				Collections.addAll(tierTalents, RW_ENDURE, RW_DECAP_FEAR, RW_BLOOD_RAGE);
				break;
			case BATTLEMAGE:
				Collections.addAll(tierTalents, EMPOWERED_STRIKE, MYSTICAL_CHARGE, EXCESS_CHARGE);
				break;
			case WARLOCK:
				Collections.addAll(tierTalents, SOUL_EATER, SOUL_SIPHON, NECROMANCERS_MINIONS);
				break;
			case EVIL_MAGE:
				Collections.addAll(tierTalents, EM_SHARD, EM_CHARGE_FEED, EM_PEARL_WAND);
				break;
			case ASSASSIN:
				Collections.addAll(tierTalents, ENHANCED_LETHALITY, ASSASSINS_REACH, BOUNTY_HUNTER);
				break;
			case FREERUNNER:
				Collections.addAll(tierTalents, EVASIVE_ARMOR, PROJECTILE_MOMENTUM, SPEEDY_STEALTH);
				break;
			case SNIPER:
				Collections.addAll(tierTalents, FARSIGHT, SHARED_ENCHANTMENT, SHARED_UPGRADES);
				break;
			case WARDEN:
				Collections.addAll(tierTalents, DURABLE_TIPS, BARKSKIN, SHIELDING_DEW);
				break;
			case CHAMPION:
				Collections.addAll(tierTalents, VARIED_CHARGE, TWIN_UPGRADES, COMBINED_LETHALITY);
				break;
			case MONK:
				Collections.addAll(tierTalents, UNENCUMBERED_SPIRIT, MONASTIC_VIGOR, COMBINED_ENERGY);
				break;
			case PRIEST:
				Collections.addAll(tierTalents, HOLY_LANCE, HALLOWED_GROUND, MNEMONIC_PRAYER);
				break;
			case PALADIN:
				Collections.addAll(tierTalents, LAY_ON_HANDS, AURA_OF_PROTECTION, WALL_OF_LIGHT);
				break;
			case ONE_PUNCH:
				Collections.addAll(tierTalents, SM_SERIOUS_PUNCH, SM_ANCHOR, SM_BLITZ, SM_HYPERREGEN);
				//防守/吸血之拳双子职业共用
				Collections.addAll(tierTalents, SM_VAMPIRIC);
				break;
			case BOXER:
				Collections.addAll(tierTalents, SM_FAST_HANDS, SM_VAMPIRIC, SM_FOCUS, SM_RELENTLESS);
				//防守双子职业共用
				Collections.addAll(tierTalents, SM_ANCHOR);
				break;
			case NECROMANCER_WITCH:
				Collections.addAll(tierTalents, NC_WITCH_CURSE, NC_WITCH_MALIGN, NC_WITCH_CURSED_BLADE, NC_WITCH_POTION_MASTER);
				//诅咒之刃/黑暗之盾子职业共用
				Collections.addAll(tierTalents, NC_VIKJA_DARK_SHIELD);
				break;
			case NECROMANCER_VIKJA:
				Collections.addAll(tierTalents, NC_VIKJA_PAIN_LINK, NC_VIKJA_UNDEAD_SUMMON, NC_VIKJA_DARK_SHIELD, NC_VIKJA_WITHER);
				//诅咒之刃/黑暗之盾子职业共用
				Collections.addAll(tierTalents, NC_WITCH_CURSED_BLADE);
				break;
			case SWORD_MASTER:
				Collections.addAll(tierTalents, DU_SWIFT_AWARENESS, DU_COUNTER_GUARD, DU_SWORD_ART);
				break;
			case TENGU:
				//天狗弹种强化 + 双子共有天赋
				Collections.addAll(tierTalents, Z_ELEC, Z_BLAST, Z_SMOKE);
				Collections.addAll(tierTalents, Z_BLINK, Z_THROW_MASTER);
				break;
			case BLOOD_MADMAN:
				//嗜血疯狂者 + 双子共有天赋
				Collections.addAll(tierTalents, Z_VAMPIRE, Z_DEVOUR, Z_BLOODTHIRST);
				Collections.addAll(tierTalents, Z_BLINK, Z_THROW_MASTER);
				break;
			case WOOD_SPIRIT:
				//木灵专精 + 两专精通用（移形换位/自适应魔法石）
				Collections.addAll(tierTalents, EF_TENDRIL_FURY, EF_TENDRIL_VITALITY, EF_TENDRIL_RANGED);
				Collections.addAll(tierTalents, EF_SWAP, EF_ADAPTIVE_STONE);
				break;
			case ELEMENT_MASTER:
				//元素专精 + 两专精通用（移形换位/自适应魔法石）
				Collections.addAll(tierTalents, EF_ELEMENT_AMP, EF_ELEMENT_REACT, EF_MORE_ELEMENTS);
				Collections.addAll(tierTalents, EF_SWAP, EF_ADAPTIVE_STONE);
				break;
			case HOLY_KNIGHT:
				//圣光骑士 T3：盾牌精通/绝望之盾/盾牌专精/掷盾/武器保养/因为怕痛所以全点了防御
				Collections.addAll(tierTalents, K_SHIELD_MASTERY, K_DESPERATE_SHIELD, K_SHIELD_SPECIALTY,
						K_SHIELD_THROW, K_WEAPON_CARE, K_ALL_DEFENSE);
				break;
			case FEARLESS_KNIGHT:
				//无畏骑士 T3：横斩/七进七出/不灭（移速为子职业被动，不再占用天赋点）
				//武器保养/因为怕痛为两个专精的通用天赋，必须同时出现在本专精池中
				Collections.addAll(tierTalents, K_HORIZONTAL_SLASH, K_SEVEN_IN_OUT, K_UNDYING,
						K_WEAPON_CARE, K_ALL_DEFENSE);
				break;
			case JX_FORMATION:
				//剑仙·千万剑决 T3：剑阵/熟练/飞剑/踏剑而行
				Collections.addAll(tierTalents, JX_FORMATION, JX_PROFICIENCY, JX_FLYING_SWORD, JX_RIDE_SWORD);
				//两专精通用：反击/小甜点也爱吃
				Collections.addAll(tierTalents, JX_COUNTER, JX_DESSERT);
				break;
			case JX_PANGU:
				//剑仙·盘古重剑 T3：额外强化/巨剑格挡/筑墙
				Collections.addAll(tierTalents, JX_ENHANCE, JX_GREAT_PARRY, JX_BUILD_WALL);
				//两专精通用：反击/小甜点也爱吃
				Collections.addAll(tierTalents, JX_COUNTER, JX_DESSERT);
				break;
			case ENGINEER_ARCHITECT:
				//机关师·建筑学博士 T3：水晶塔/塔维修/兵营/冰炮塔 + 两专精通用
				Collections.addAll(tierTalents, EN_CRYSTAL_TOWER, EN_TOWER_REPAIR, EN_BARRACKS_UP,
						EN_ICE_CANNON, EN_CONSTRUCT_ANALYSIS, EN_SYNERGY);
				break;
			case ENGINEER_MECHANIC:
				//机关师·机甲驾驶员 T3：机体强化/超级进化/维修 + 两专精通用
				Collections.addAll(tierTalents, EN_MECH_ARMOR, EN_MECH_EVOLVE, EN_MECH_REPAIR,
						EN_CONSTRUCT_ANALYSIS, EN_SYNERGY);
				break;
		}
		for (Talent talent : tierTalents){
			talents.get(2).put(talent, 0);
		}
		tierTalents.clear();

	}

	public static void initArmorTalents( Hero hero ){
		initArmorTalents( hero.armorAbility, hero.talents);
	}

	public static void initArmorTalents(ArmorAbility abil, ArrayList<LinkedHashMap<Talent, Integer>> talents ){
		if (abil == null) return;

		while (talents.size() < MAX_TALENT_TIERS){
			talents.add(new LinkedHashMap<>());
		}

		for (Talent t : abil.talents()){
			//putIfAbsent：已投入的点数不能被重复初始化清零（读档/查看详情页都会进这里）
			if (!talents.get(3).containsKey(t)) talents.get(3).put(t, 0);
		}
	}

	private static final String TALENT_TIER = "talents_tier_";

	public static void storeTalentsInBundle( Bundle bundle, Hero hero ){
		for (int i = 0; i < MAX_TALENT_TIERS; i++){
			LinkedHashMap<Talent, Integer> tier = hero.talents.get(i);
			Bundle tierBundle = new Bundle();

			for (Talent talent : tier.keySet()){
				if (tier.get(talent) > 0){
					tierBundle.put(talent.name(), tier.get(talent));
				}
				if (tierBundle.contains(talent.name())){
					tier.put(talent, Math.min(tierBundle.getInt(talent.name()), talent.maxPoints()));
				}
			}
			bundle.put(TALENT_TIER+(i+1), tierBundle);
		}

		Bundle replacementsBundle = new Bundle();
		for (Talent t : hero.metamorphedTalents.keySet()){
			replacementsBundle.put(t.name(), hero.metamorphedTalents.get(t));
		}
		bundle.put("replacements", replacementsBundle);
	}

	private static final HashSet<String> removedTalents = new HashSet<>();
	static{
		//nothing atm
	}

	private static final HashMap<String, String> renamedTalents = new HashMap<>();
	static{
		//血流成河→豪火球之术：旧天赋点数迁移到新天赋
		renamedTalents.put("Z_BLOOD_TASTE", "Z_FIRE_KARMA");
		renamedTalents.put("Z_BLOOD_BARRIER", "Z_FIRE_DETONATE");
		renamedTalents.put("Z_BLOOD_INFUSE", "Z_FIRE_SHIELD");
	}

	public static void restoreTalentsFromBundle( Bundle bundle, Hero hero ){
		if (bundle.contains("replacements")){
			Bundle replacements = bundle.getBundle("replacements");
			for (String key : replacements.getKeys()){
				String value = replacements.getString(key);
				if (renamedTalents.containsKey(key)) key = renamedTalents.get(key);
				if (renamedTalents.containsKey(value)) value = renamedTalents.get(value);
				if (!removedTalents.contains(key) && !removedTalents.contains(value)){
					try {
						hero.metamorphedTalents.put(Talent.valueOf(key), Talent.valueOf(value));
					} catch (Exception e) {
						ShatteredPixelDungeon.reportException(e);
					}
				}
			}
		}

		if (hero.heroClass != null)     initClassTalents(hero);
		if (hero.subClass != null)      initSubclassTalents(hero);
		if (hero.armorAbility != null)  initArmorTalents(hero);

		for (int i = 0; i < MAX_TALENT_TIERS; i++){
			LinkedHashMap<Talent, Integer> tier = hero.talents.get(i);
			Bundle tierBundle = bundle.contains(TALENT_TIER+(i+1)) ? bundle.getBundle(TALENT_TIER+(i+1)) : null;

			if (tierBundle != null){
				for (String tName : tierBundle.getKeys()){
					int points = tierBundle.getInt(tName);
					if (renamedTalents.containsKey(tName)) tName = renamedTalents.get(tName);
					if (!removedTalents.contains(tName)) {
						try {
							Talent talent = Talent.valueOf(tName);
							if (tier.containsKey(talent)) {
								tier.put(talent, Math.min(points, talent.maxPoints()));
							}
						} catch (Exception e) {
							ShatteredPixelDungeon.reportException(e);
						}
					}
				}
			}
		}

		//骑士：读档后确保无畏/七进七出/不灭的层数 Buff 已挂载
		if (hero.isClassOrMeta(HeroClass.KNIGHT)){
			com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs
					.ensureCombatBuffs(hero);
		}
	}

}
