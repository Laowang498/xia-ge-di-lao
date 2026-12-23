/*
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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobform;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Crab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkOrcSquire;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCaveMagicBot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathCavePioneer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FetidRat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FrostSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollShieldBearer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GreatCrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Guard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HardSpikeZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HermitCrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Monk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Pucci;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RatGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RatKingAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RoyalRatGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Slime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SmallEnergySlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnakeKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowGoblin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowMountainBigfoot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowSpearGoblin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Spinner;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SuperGiantSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Swarm;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Zombie;

/**
 * 变怪物挑战——可变形怪物数据表（14只：首期8只 + 监狱守卫/寄居蟹 + 腐臭老鼠/豺狼重盾手 + 硬甲尖刺僵尸/DM-300）。
 *
 * 数值口径（用户批定的 CONSENSUS §2 M1/M2/M3）：
 *   HT 基础式 = baseHp + (等级-1)×(5 + htGrowth)；dodgeMul 为 defenseSkill 乘区；
 *   dodgeBase ≥ 0 时替换英雄 defenseSkill 基值（英雄默认 5）；strMod 作用于 STR();
 *   dmgMul 为近战伤害乘区。被动全文与 ALIGNMENT 附录A 逐字一致。
 *
 * 池归属（2026-10-14 重构；2026-10-17 鼠王由高阶池迁入中级池）：初始=老鼠/下水道巨蛇/老鼠守卫；
 * 低级=蝇群/螃蟹/史莱姆/腐臭老鼠/豺狼重盾手/僵尸/骷髅；中级=监狱守卫/寄居蟹/硬甲尖刺僵尸/DM-300/鼠王（成就解锁形态）；
 * 高阶（30级，原 BOSS 池）=粘咕/超巨型史莱姆/矮人武僧。
 */
public enum MobKind {

	/** 老鼠（啮齿小鼠）：中立被动（复用 Ratmogrify 鼠化先例）。 */
	RAT( "啮齿小鼠", Rat.class, Pool.INITIAL,
			15, 0, 1f, -1, 0, 1f, false,
			"老鼠类怪物不再主动攻击你，变为中立" ),

	/** 下水道巨蛇：闪避基值 25（被动：战斗中每次闪避 -2、最多 -15、脱战 2 回合恢复）。 */
	SNAKE( "下水道巨蛇", Snake.class, Pool.INITIAL,
			10, 0, 1f, 25, 0, 1f, false,
			"初始闪避值为25；在一场战斗中每闪避一次降低2点（最多降低15点），脱战2回合后恢复" ),

	/** 老鼠守卫：盾池 15+等级（被动：破盾后 50+等级×4 回合重获；远程弹道减伤 50%）。 */
	RAT_GUARD( "老鼠守卫", RatGuard.class, Pool.INITIAL,
			20, 0, 1f, -1, 0, 1f, false,
			"携带一个盾牌，可以抵挡15+等级点近战/投掷伤害；破碎后在50+等级×4回合后重新获得；盾牌抵挡远程弹道伤害时减少50%远程伤害" ),

	/** 蝇群：飞行 + 成长修正（生命-2/闪避-15%/力量-1/攻击-20%）。 */
	SWARM( "蝇群", Swarm.class, Pool.LOW,
			50, -2, 0.85f, -1, -1, 0.8f, true,
			"你处于永久飞行状态" ),

	/** 螃蟹（下水道螃蟹）：水中移速 +100%。 */
	CRAB( "下水道螃蟹", Crab.class, Pool.LOW,
			25, 0, 1f, -1, 0, 1f, false,
			"在水中时移速提升100%" ),

	/** 史莱姆：伤害软化特性。 */
	SLIME( "史莱姆", Slime.class, Pool.LOW,
			20, 0, 1f, -1, 0, 1f, false,
			"具有史莱姆的特性（受到的物理伤害会被软化）" ),

	/** 腐臭老鼠：被动——战斗中对自身1范围释放毒雾（自身免疫毒雾伤害）。 */
	FETID_RAT( "腐臭老鼠", FetidRat.class, Pool.LOW,
			20, 0, 1f, -1, 0, 1f, false,
			"战斗中在自身1范围释放毒雾持续6回合，自身期间免疫中毒伤害；之后每8回合重复一次" ),

	/** 豺狼重盾手：被动——进入战斗获得10+等级点护盾，持续到脱战；每次触发叠1层能量疲劳，之后获得的该护盾−20%/层（持续20回合，上限5层）。 */
	GNOLL_SHIELD_BEARER( "豺狼重盾手", GnollShieldBearer.class, Pool.LOW,
			15, -2, 1f, -1, 0, 0.85f, false,
			"进入战斗获得10+等级点护盾，持续到脱战；每次触发叠加1层能量疲劳（负面状态可见），使之后获得的该护盾−20%（持续20回合，可叠加至−100%）" ),

	/** 僵尸：被动——吞噬：每食用1个食物永久获得1点最大生命值。（2026-10-15 新怪·低阶池） */
	ZOMBIE( "僵尸", Zombie.class, Pool.LOW,
			20, 0, 1f, -1, 0, 1f, false,
			"吞噬：每食用1个食物永久获得1点最大生命值" ),

	/** 骷髅：被动——若你背包里至少有3把飞斧则你会领悟别样的能力（格挡天赋永久变为德莱文）。（2026-10-15 新怪·低阶池） */
	SKELETON( "骷髅", Skeleton.class, Pool.LOW,
			25, 0, 1f, -1, 0, 1f, false,
			"若你背包里至少有3把飞斧则你会领悟别样的能力" ),

	// ———————— 2026-10-18 雪原哥布林（雪原局限定；不参与夺魂/灵魂计数） ————————

	/** 雪原哥布林·投石：低级池（8级）·仅雪原局进池；无视灵魂门槛直接进候选（用户裁定 QA=a）。
	 *  2026-10-18 新增；模型复用既有 SnowGoblin 贴图，不新增真实怪物类（QB=是）。 */
	SNOW_GOBLIN_SLING( "雪原哥布林（投石）", SnowGoblin.class, Pool.LOW,
			20, 0, 1f, -1, 0, 1f, false,
			"获得3个石头（投掷物）",
			Unlock.NONE, true, true ),

	/** 雪原哥布林·木棒：初始池·仅雪原局显示；被动额外把武器变为木棒。 */
	SNOW_GOBLIN_CLUB( "雪原哥布林（木棒）", SnowGoblin.class, Pool.INITIAL,
			20, 0, 1f, -1, 0, 1f, false,
			"获得3个石头（投掷物），武器变为木棒",
			Unlock.NONE, true, true ),

	/** 雪原哥布林·长矛：初始池·仅雪原局显示；被动把武器替换为普通长矛。 */
	SNOW_GOBLIN_SPEAR( "雪原哥布林（长矛）", SnowSpearGoblin.class, Pool.INITIAL,
			20, 0, 1f, -1, 0, 1f, false,
			"武器被替换为普通长矛",
			Unlock.NONE, true, true ),

	// ———————— 2026-10-19 雪原局限定形态（不参与夺魂/灵魂计数，无视灵魂门槛直接进候选） ————————

	/** 冰霜史莱姆：低级池（8级）·仅雪原局进池；形态/天赋见 CONSENSUS §2.2/§2.3。
	 *  模型复用既有 FrostSlimeSprite（贴图 frost_slime.png 55×21）。 */
	FROST_SLIME( "冰霜史莱姆", FrostSlime.class, Pool.LOW,
			20, 0, 1f, -1, 0, 1f, false,
			"投掷物伤害-15%，自身免疫冻伤和冰冻，在冰面上不会减速，战斗开始时自身3×3范围产生冰场持续5回合",
			Unlock.NONE, true, true ),

	/** 雪山大脚怪：高阶池（30级）·仅雪原局进池；被动把武器卸下替换为「臻冰之棒」。
	 *  模型复用既有 SnowMountainBigfootSprite（贴图 snow_mountain_bigfoot.png 67×29）。 */
	SNOW_MOUNTAIN_BIGFOOT( "雪山大脚怪", SnowMountainBigfoot.class, Pool.HIGH,
			45, 0, 1f, -1, 0, 1f, false,
			"免疫冰冻、冻伤、冰面上的减速，武器被卸下替换为臻冰之棒",
			Unlock.NONE, true, true ),

	/** 粘咕：免疫腐蚀、中毒。（2026-10-14 迁入高阶池） */
	GOO( "粘咕", Goo.class, Pool.HIGH,
			50, 0, 1f, -1, 0, 1f, false,
			"免疫腐蚀、中毒效果" ),

	/** 超巨型史莱姆（史莱姆王）：近战 -25%，无法使用投掷武器。（2026-10-14 迁入高阶池） */
	SUPER_SLIME( "超巨型史莱姆", SuperGiantSlime.class, Pool.HIGH,
			50, 0, 1f, -1, 0, 0.75f, false,
			"近战伤害-25%，无法使用投掷武器" ),

	/** 矮人武僧：被动——每场战斗格挡第一次伤害（类似决斗家的格挡）。（2026-10-15 新怪·高阶池） */
	DWARF_MONK( "矮人武僧", Monk.class, Pool.HIGH,
			30, 0, 1f, -1, 0, 1f, false,
			"每场战斗格挡第一次伤害（类似决斗家的格挡）" ),

	/** 黑暗骑士兽人：被动——自然回血效率+50%；武器被永久替换为黑暗之剑（不可卸下/不可消除）。
	 *  2026-10-18 新怪·高阶池；灵魂来源与模型复用既有 DarkOrcSquire（黑暗兽人小骑士，22~24 层刷新）。 */
	DARK_KNIGHT_ORC( "黑暗骑士兽人", DarkOrcSquire.class, Pool.HIGH,
			30, 0, 1f, -1, 0, 1f, false,
			"自然回血效率+50%，你的武器被永久替换为黑暗之剑，不可卸下，不可消除" ),

	/** 蛇王（2026-10-25 新怪·中阶池）：被动——在英雄基础 5 上加 25 闪避；
	 *  战斗中每闪避一次 -2（最多 -15），脱战 2 回合恢复。 */
	SNAKE_KING( "蛇王", SnakeKing.class, Pool.MID,
			18, -2, 1f, 30, 0, 1f, false,
			"闪避值+25；在一场战斗中每闪避一次降低2点（最多降低15点），脱战2回合后恢复" ),

	/** 狙击守卫（2026-10-25 新怪·中阶池）：被动——投掷物精准+50%；近战伤害-25%（投掷不受影响）。 */
	SNIPER_GUARD( "狙击守卫", com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SniperGuard.class, Pool.MID,
			20, 0, 1f, -1, 0, 1f, false,
			"投掷物精准+50%，近战伤害-25%" ),

	/** 监狱守卫：被动——对残废的敌人近战攻击必定命中。 */
	PRISON_GUARD( "监狱守卫", Guard.class, Pool.MID,
			20, 0, 1f, -1, 0, 1f, false,
			"对于残废的敌人攻击必定命中" ),

	/** 寄居蟹：被动——最大防御+3（每3级再+1点）。 */
	HERMIT_CRAB( "寄居蟹", HermitCrab.class, Pool.MID,
			20, 0, 1f, -1, 0, 1f, false,
			"最大防御+3（每3级+1点）" ),

	/** 硬甲尖刺僵尸：被动——反弹30%受到的物理伤害（计算防御前）；仅受到实际伤害才触发，敌人攻击护盾时不会触发。（2026-10-14 新怪·中阶池） */
	HARD_SPIKE_ZOMBIE( "硬甲尖刺僵尸", HardSpikeZombie.class, Pool.MID,
			25, 0, 1f, -1, 0, 0.8f, false,
			"反弹30%受到的物理伤害（计算防御前）；仅受到实际伤害才触发，敌人攻击护盾时不会触发" ),

	/** DM-100：被动——全是数值。（2026-10-14 新怪·中阶池；2026-10-25 由 DM-300 改名并替换模型/怪物类，
	 *  枚举键 DM300 保留以兼容旧存档）。 */
	DM300( "DM-100", DM100.class, Pool.MID,
			15, -2, 1f, -1, 0, 0.65f, false,
			"全是数值" ),

	/** 巨钳螃蟹（2026-10-26 新怪·中阶池）：本体复用幽灵任务 BOSS GreatCrab（HP/HT=25，对上用户给的"血量25"），
	 *  不新建怪物类/贴图。被动——战斗开始时可以格挡一次攻击的**物理**伤害（与矮人武僧同机制）。
	 *  进池门槛（用户 2026-10-26 口径）：**本局必须先击杀一只夺魂**，才进 15 级中级池候选。 */
	GREAT_CRAB( "巨钳螃蟹", GreatCrab.class, Pool.MID,
			25, 0, 1f, -1, 0, 1f, false,
			"战斗开始时可以格挡一次攻击的物理伤害",
			Unlock.NONE, true, false, true ),

	/**
	 * 开拓者机器人（2026-11-15 新怪·中阶池）：近战攻击 -10%、移速 +10%。
	 * 被动——受到3次电流伤害或进入电场时过载6回合：攻速/移速翻倍、每回合结束损失5%最大生命；
	 * 进入水中立刻结束；冷却20回合。模型复用死亡洞窟「开拓者」（DeathCavePioneer）。
	 */
	PIONEER_ROBOT( "开拓者机器人", DeathCavePioneer.class, Pool.MID,
			60, 0, 1f, -1, 0, 1f, false,
			"近战攻击力-10%，移速+10%；受到3次电流伤害或进入电场时过载6回合：攻速与移速翻倍，"
					+ "每回合结束时损失5%最大生命值；进入水里立刻结束该状态；冷却20回合" ),

	/**
	 * 吸血蝙蝠（2026-11-16 新怪·中阶池）：基础血量15；投掷物伤害-40%、近战伤害-10%；
	 * 额外获得的最大生命值-20%（仅本形态；切形态自动还原）；永久飞行；近战攻击15%吸血。
	 * 模型复用 BatSprite（bat.png，15×15）。
	 */
	VAMPIRE_BAT( "吸血蝙蝠", Bat.class, Pool.MID,
			15, 0, 1f, -1, 0, 1f, true,
			"始终处于飞行状态；近战攻击自带15%吸血；投掷物伤害-40%，近战伤害-10%；"
					+ "额外获得的最大生命值-20%" ),

	/**
	 * 蕴魔机器人（2026-12-01 新怪·中阶池）：基础血量 30，近战攻击 -15%。
	 * 被动：每 10 回合生成 1 个魔法光球（至多 2 个）；视野范围有目标时，每回合开始
	 * 1 个魔法光球飞向敌人造成 2~8 点魔法伤害（受法伤、法术增幅、珠光护手加成）。
	 * 进池门槛（用户口径）：**本局必须具有死亡洞窟地图**（Dungeon.deathCaveThisRun）。
	 * 模型复用死亡洞窟「蕴魔机器人」（DeathCaveMagicBot，16×32）。
	 */
	MAGIC_ROBOT( "蕴魔机器人", DeathCaveMagicBot.class, Pool.MID,
			30, 0, 1f, -1, 0, 1f, false,
			"每10回合在周围生成1个魔法光球，至多2个；视野范围有目标时，每回合开始时1个魔法光球飞向敌人造成2~8点魔法伤害"
					+ "（受法伤、法术增幅、珠光护手加成）",
			Unlock.NONE, true, false, false, true ),

	/**
	 * 矿洞蜘蛛（2026-12-01 新怪·中阶池）：基础血量 20。
	 * 被动：可以在蜘蛛网中穿行而不被禁锢（免疫 Web 的缠绕）。
	 * 模型复用原版喷网蜘蛛 Spinner（16×16）。
	 */
	MINE_SPIDER( "矿洞蜘蛛", Spinner.class, Pool.MID,
			20, 0, 1f, -1, 0, 1f, false,
			"可以在蜘蛛网中穿行而不被禁锢" ),

	// ———————— 2026-10-14 成就解锁怪物形态（成就解锁形态与天赋） ————————

	/** 黄金老鼠守卫：老鼠守卫的进化形态（成就146 + 鼠符咒 + 鼠王密室雕像互动进化）。
	 *  仅进化可得，selectable=false：不进任何选择池；数值/被动与老鼠守卫一致（含盾牌）。 */
	GOLD_RAT_GUARD( "黄金老鼠守卫", RoyalRatGuard.class, Pool.EVOLVED,
			20, 0, 1f, -1, 0, 1f, false,
			"携带一个盾牌，可以抵挡15+等级点近战/投掷伤害；破碎后在50+等级×4回合后重新获得；盾牌抵挡远程弹道伤害时减少50%远程伤害",
			Unlock.NONE, false ),

	/** 鼠王：中级怪物池（15级节点）。成就146「怪物之王」解锁；解锁后作为**额外候选**进池（不看击杀，与「小能量史莱姆」同口径）。
	 *  2026-10-17：由高阶池(30级)迁入中级池(15级)——高阶池需本局先夺 ≥2 个高阶灵魂（粘咕/超巨型史莱姆/矮人武僧）
	 *  且到 30 级才弹窗，鼠王实际几乎不会出现；中级池的可夺魂怪更多、节点更早，才符合"解锁即可见"的设计本意。 */
	RAT_KING( "鼠王", RatKingAlly.class, Pool.MID,
			30, 0, 1f, -1, 0, 0.85f, false,
			"近战伤害-15%",
			Unlock.MONSTER_KING, true ),

	/** 小能量史莱姆：低级怪物池（8级节点）。成就147「怪物潜能」解锁；拥有20点能量值（状态栏可见）。 */
	SMALL_ENERGY_SLIME( "小能量史莱姆", SmallEnergySlime.class, Pool.LOW,
			20, 0, 1f, -1, 0, 1f, false,
			"拥有20点能量值，可消耗能量释放特殊能力；默认每10回合恢复1点（能量显示在状态栏）",
			Unlock.MONSTER_POTENTIAL, true ),

	/** 普奇：高阶怪物池（30级节点）。成就156「超越天堂」（击杀普奇/天堂制造）解锁。 */
	PUCCI( "普奇", Pucci.class, Pool.HIGH,
			35, 0, 1f, -1, 0, 1f, false,
			"遇到合适时机可以进化（携带天狗面具受怪物攻击导致生命低于10点5次后，第6次致死且无其他免死手段时进化为「天堂制造」）",
			Unlock.BEYOND_HEAVEN, true ),

	/** 天堂制造：普奇进化形态（仅进化或控制台可得，不进任何选择池）。 */
	MADE_IN_HEAVEN( "天堂制造", Pucci.class, Pool.EVOLVED,
			35, 0, 1f, -1, 0, 1f, false,
			"时间自动加速（非BOSS层每回合+5%%，上限500%%；BOSS层每回合+3%%无上限，脱战3回合重置）；不受BOSS限速影响，任意控制打断清零",
			Unlock.NONE, false );

	/** 选择池（节点对应：初始=开局；LOW=8级；MID=15级；HIGH=30级；EVOLVED=进化形态，不参与任何节点）。 */
	public enum Pool {
		INITIAL,	//初始池：无需击杀，开局三选一
		LOW,		//低级池（8级）：全池随机抽取，无需击杀（天赋点上限 -2）
		MID,		//中级池（15级）：全池随机抽取，无需击杀
		HIGH,		//高阶池（30级）：需本局击败并夺魂
		EVOLVED		//进化形态池（2026-10-14 成就解锁怪物形态）：仅内部持有，不参与节点抽签
	}

	/** 解锁来源（成就解锁怪物形态，2026-10-14）：决定该形态是否需成就解锁后才进池。 */
	public enum Unlock {
		NONE,				//无需解锁（初始固定 / 击杀驱动）
		MONSTER_KING,		//成就「怪物之王」解锁
		MONSTER_POTENTIAL,	//成就「怪物潜能」解锁
		BEYOND_HEAVEN		//成就「超越天堂」解锁
	}

	/** 显示名（与游戏内图鉴口径一致）。 */
	public final String cnName;
	/** 对应怪物类（夺魂匹配 / 窗口实例化用）。 */
	public final Class<?> mobClass;
	/** 所属池。 */
	public final Pool pool;
	/** 基础血量（变形后 HT 基础式的底座）。 */
	public final int baseHp;
	/** 成长修正（每级；正值=额外，负值=减少；0=英雄默认 +5/级）。 */
	public final int htGrowth;
	/** 闪避乘区（defenseSkill 乘算；1=无修正）。 */
	public final float dodgeMul;
	/** 闪避基值替换（≥0 时把英雄 defenseSkill 基值 5 替换为该值；-1=不替换）。 */
	public final int dodgeBase;
	/** 力量修正（STR() 加区）。 */
	public final int strMod;
	/** 近战伤害乘区（1=无修正）。 */
	public final float dmgMul;
	/** 永久飞行。 */
	public final boolean flying;
	/** 自带被动描述（选择窗展示；与 ALIGNMENT 附录A 一致）。 */
	public final String passive;
	/** 解锁来源（NONE=无需解锁）。 */
	public final Unlock unlock;
	/** 是否可作为选择候选（黄金老鼠守卫等进化形态=false：不进任何选择池）。 */
	public final boolean selectable;
	/** 是否仅雪原局可进候选/可显示（2026-10-18 雪原哥布林三形态；此类形态不参与夺魂与灵魂计数）。 */
	public final boolean snowOnly;
	/** 是否要求**本局先击杀夺魂**才进低级/中级池候选（2026-10-26 巨钳螃蟹；默认 false）。 */
	public final boolean requiresKill;
	/** 是否仅「本局有死亡洞窟地图」时进候选（2026-12-01 蕴魔机器人；默认 false）。 */
	public final boolean deathCaveOnly;

	/** 旧构造（9 项数值）：unlock=NONE、selectable=true（既有 14 形态全部走此构造，行为不变）。 */
	MobKind( String cnName, Class<?> mobClass, Pool pool,
			 int baseHp, int htGrowth, float dodgeMul, int dodgeBase, int strMod, float dmgMul, boolean flying,
			 String passive ){
		this( cnName, mobClass, pool, baseHp, htGrowth, dodgeMul, dodgeBase, strMod, dmgMul, flying,
				passive, Unlock.NONE, true, false );
	}

	/** 完整构造（含解锁来源与可选性；snowOnly=false，既有 20 条目行为不变）。 */
	MobKind( String cnName, Class<?> mobClass, Pool pool,
			 int baseHp, int htGrowth, float dodgeMul, int dodgeBase, int strMod, float dmgMul, boolean flying,
			 String passive, Unlock unlock, boolean selectable ){
		this( cnName, mobClass, pool, baseHp, htGrowth, dodgeMul, dodgeBase, strMod, dmgMul, flying,
				passive, unlock, selectable, false );
	}

	/** 完整构造（含 snowOnly：雪原局限定形态用）。 */
	MobKind( String cnName, Class<?> mobClass, Pool pool,
			 int baseHp, int htGrowth, float dodgeMul, int dodgeBase, int strMod, float dmgMul, boolean flying,
			 String passive, Unlock unlock, boolean selectable, boolean snowOnly ){
		this( cnName, mobClass, pool, baseHp, htGrowth, dodgeMul, dodgeBase, strMod, dmgMul, flying,
				passive, unlock, selectable, snowOnly, false );
	}

	/** 完整构造（含 requiresKill：本局先击杀夺魂才进池，2026-10-26 巨钳螃蟹用）。 */
	MobKind( String cnName, Class<?> mobClass, Pool pool,
			 int baseHp, int htGrowth, float dodgeMul, int dodgeBase, int strMod, float dmgMul, boolean flying,
			 String passive, Unlock unlock, boolean selectable, boolean snowOnly, boolean requiresKill ){
		this( cnName, mobClass, pool, baseHp, htGrowth, dodgeMul, dodgeBase, strMod, dmgMul, flying,
				passive, unlock, selectable, snowOnly, requiresKill, false );
	}

	/** 完整构造（含 deathCaveOnly：本局有死亡洞窟地图才进池，2026-12-01 蕴魔机器人用）。 */
	MobKind( String cnName, Class<?> mobClass, Pool pool,
			 int baseHp, int htGrowth, float dodgeMul, int dodgeBase, int strMod, float dmgMul, boolean flying,
			 String passive, Unlock unlock, boolean selectable, boolean snowOnly, boolean requiresKill,
			 boolean deathCaveOnly ){
		this.cnName = cnName;
		this.mobClass = mobClass;
		this.pool = pool;
		this.baseHp = baseHp;
		this.htGrowth = htGrowth;
		this.dodgeMul = dodgeMul;
		this.dodgeBase = dodgeBase;
		this.strMod = strMod;
		this.dmgMul = dmgMul;
		this.flying = flying;
		this.passive = passive;
		this.unlock = unlock;
		this.selectable = selectable;
		this.snowOnly = snowOnly;
		this.requiresKill = requiresKill;
		this.deathCaveOnly = deathCaveOnly;
	}

	/** 是否为"参与夺魂/灵魂计数"的形态（snowOnly 与成就解锁形态均不参与）。 */
	public boolean soulDriven(){
		return unlock == Unlock.NONE && !snowOnly;
	}

	/** 是否为冰霜史莱姆形态（2026-10-19 新形态）。 */
	public static boolean isFrostSlime( MobKind kind ){
		return kind == FROST_SLIME;
	}

	/** 是否为雪山大脚怪形态（2026-10-19 新形态）。 */
	public static boolean isBigfoot( MobKind kind ){
		return kind == SNOW_MOUNTAIN_BIGFOOT;
	}

	/** 按枚举名取（存档恢复用；非法/缺省返回 null）。 */
	public static MobKind fromName( String name ){
		if (name == null || name.isEmpty()){
			return null;
		}
		try {
			return valueOf( name );
		} catch (Exception e){
			return null;
		}
	}

	/** 按怪物类取（夺魂匹配用；无匹配返回 null）。 */
	public static MobKind byMobClass( Class<?> clazz ){
		if (clazz == null){
			return null;
		}
		for (MobKind k : values()){
			if (k.mobClass == clazz){
				return k;
			}
		}
		return null;
	}

	/** 该池的全部怪物（进阶/高阶池均已实装）。 */
	public static java.util.List<MobKind> ofPool( Pool p ){
		java.util.List<MobKind> l = new java.util.ArrayList<>();
		for (MobKind k : values()){
			//selectable=false 的进化形态（黄金老鼠守卫）不进任何选择池
			if (k.pool == p && k.selectable){
				l.add( k );
			}
		}
		return l;
	}

	/** 按解锁来源取（成就解锁形态进池用）。 */
	public static java.util.List<MobKind> ofUnlock( Unlock u ){
		java.util.List<MobKind> l = new java.util.ArrayList<>();
		for (MobKind k : values()){
			if (k.unlock == u && k.selectable){
				l.add( k );
			}
		}
		return l;
	}

	/** 选择窗"属性"行：基础血量/成长修正/闪避/力量/攻击/特殊。 */
	public String attributeText(){
		StringBuilder sb = new StringBuilder();
		sb.append( "基础血量 " ).append( baseHp );
		if (htGrowth != 0){
			sb.append( " · 成长生命 " ).append( htGrowth > 0 ? "+" : "" ).append( htGrowth );
		}
		if (dodgeMul != 1f){
			sb.append( " · 闪避 " ).append( Math.round((dodgeMul - 1f) * 100) ).append( "%" );
		}
		if (this == SNAKE_KING){
			sb.append( " · 闪避 +25" );
		} else if (dodgeBase >= 0){
			sb.append( " · 闪避值 " ).append( dodgeBase );
		}
		if (strMod != 0){
			sb.append( " · 力量 " ).append( strMod > 0 ? "+" : "" ).append( strMod );
		}
		if (dmgMul != 1f){
			sb.append( " · 攻击 " ).append( Math.round((dmgMul - 1f) * 100) ).append( "%" );
		}
		//开拓者机器人：近战攻击 -10%（仅近战/空手）与移速 +10%（不入 dmgMul，避免投掷/弓一起吃减伤）
		if (this == PIONEER_ROBOT){
			sb.append( " · 近战攻击 -10% · 移速 +10%" );
		}
		//吸血蝙蝠：投掷 -40%、近战 -10%、额外最大生命 -20%（飞行已在下方追加）
		if (this == VAMPIRE_BAT){
			sb.append( " · 投掷物伤害 -40% · 近战攻击 -10% · 额外最大生命 -20%" );
		}
		//蕴魔机器人：近战攻击 -15%（魔法球/轰击不受影响）
		if (this == MAGIC_ROBOT){
			sb.append( " · 近战攻击 -15%" );
		}
		if (flying){
			sb.append( " · 永久飞行" );
		}
		return sb.toString();
	}
}