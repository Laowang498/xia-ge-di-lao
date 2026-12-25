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

package com.shatteredpixel.shatteredpixeldungeon;

public class Assets {

	public static class Effects {
		public static final String EFFECTS      = "effects/effects.png";
		public static final String FIREBALL     = "effects/fireball.png";
		//沙漠之鹰子弹（2026-11-02）：冰霜/火焰为用户提供的 10 帧序列条，普通弹为 6x2 黄块
		public static final String ICE_BULLET   = "effects/ice_bullet.png";
		public static final String FIRE_BULLET  = "effects/fire_bullet.png";
		public static final String NORMAL_BULLET= "effects/normal_bullet.png";
		/** 女猎手传说皮肤：左轮子弹尾痕（80×5 两帧横排：琥珀/赤红，右端为弹头方向） */
		public static final String REVOLVER_TRAIL = "effects/revolver_trail.png";
		public static final String HUNTRESS_NATURE = "effects/huntress_legend_nature.png";
		public static final String HUNTRESS_HAWK = "effects/huntress_legend_hawk.png";
		public static final String HUNTRESS_SUN = "effects/huntress_legend_sun.png";
		public static final String HUNTRESS_MARK = "effects/huntress_legend_mark.png";
		public static final String HUNTRESS_RAIN_HIT = "effects/huntress_legend_rain_hit.png";
		public static final String HUNTRESS_BLADE_HIT = "effects/huntress_legend_blade_hit.png";
		public static final String HUNTRESS_BLADE = "effects/huntress_legend_blade.png";
		public static final String HUNTRESS_ARROW = "effects/huntress_legend_arrow.png";
		/** 沙漠之鹰·火焰爆炸（2026-11-02）：6 帧 64×64 暴击爆炸条（CC0，opengameart 9keystudio） */
		public static final String CRIT_BOOM    = "effects/crit_boom.png";
		/** 重力爆发（2026-11-03）：9 帧 92×92，镰刀处决特效（CC0，Reactorcore） */
		public static final String GRAVITY_BURST = "effects/gravity_burst.png";
		/** 等离子爆发（2026-11-03）：7 帧 38×38，暗影镰刀「影爆」（CC0，Reactorcore） */
		public static final String PLASMA_BURST  = "effects/plasma_burst.png";
		//第五阶段 BOSS「普奇 / 天堂制造」星空日月天体与 pixelfx 特效图集（2026-12-18）
		public static final String PUCCI_SUN              = "effects/pucci_sun.png";
		public static final String PUCCI_MOON             = "effects/pucci_moon.png";
		public static final String PUCCI_GRAVITY_SLAM     = "effects/pucci_gravity_slam.png";
		public static final String PUCCI_METEOR           = "effects/pucci_meteor.png";
		public static final String PUCCI_HEAVEN_ASCENSION = "effects/pucci_heaven_ascension.png";
		public static final String PUCCI_MIH_SLASH        = "effects/pucci_mih_slash.png";
		public static final String SPECKS       = "effects/specks.png";
		public static final String SPELL_ICONS  = "effects/spell_icons.png";
		public static final String TEXT_ICONS   = "effects/text_icons.png";
		/** 回收台被诅咒持续特效（24×24 × 8 帧无缝循环，192×24 RGBA） */
		public static final String RECYCLING_CURSED  = "effects/recycling_station_cursed_fx.png";
		/** 回收台被驱邪一次性特效（32×32 × 10 帧，320×32 RGBA） */
		public static final String RECYCLING_CLEANSE = "effects/recycling_station_cleanse_fx.png";
	}

	public static class Environment {
		public static final String TERRAIN_FEATURES = "environment/terrain_features.png";
		public static final String RAISED_TERRAIN = "environment/raised_terrain.png";

		public static final String VISUAL_GRID          = "environment/visual_grid.png";
		public static final String WALL_BLOCKING        = "environment/wall_blocking.png";
		public static final String OCCLUSION_SHADOWS    = "environment/occlusion_shadows.png";

		public static final String TILES_SEWERS = "environment/tiles_sewers.png";
		public static final String RECYCLING_STATION = "environment/recycling_station.png";
		public static final String TILES_PRISON = "environment/tiles_prison.png";
		public static final String TILES_CAVES  = "environment/tiles_caves.png";
		public static final String TILES_CITY   = "environment/tiles_city.png";
		public static final String TILES_HALLS  = "environment/tiles_halls.png";
		//五阶段「地狱十八层」：黑曜熔岩主题变体图集（halls骨架换皮，256×256）
		public static final String TILES_HELL_18 = "environment/tiles_hell_18.png";
		//最终之地（27~31层）：大厅骨架手工像素换皮（黑曜石/血肉/血池/骨堆）
		public static final String TILES_FINALE = "environment/tiles_finale.png";

		//破败城市（RuinedCity）：素材重绘图集（prison骨架+废墟城市素材换皮）
		public static final String TILES_RUINED_CITY  = "environment/tiles_ruined_city.png";

		//雪原（Snowfield）：下水道章节主题变体图集（sewers骨架换皮，仅换墙体槽位）
		public static final String TILES_SNOWFIELD    = "environment/tiles_snowfield.png";

		//繁花世界/战火世界（16~19层主题变体）：素材重绘图集（city骨架程序化换皮）
		public static final String TILES_FLOWER       = "environment/tiles_flower.png";
		public static final String TILES_WAR          = "environment/tiles_war.png";
		//家园建筑面板 B 套（灵纹羊皮）9-patch 底板，2026-11-25
		public static final String HOME_UI_PANEL_B    = "environment/home_ui_panel_b.png";
		//繁花世界：草坪上的花朵装饰物（4种花 × 4帧飘动动画，16x16）
		public static final String FLOWERS_DECO       = "environment/flowers_deco.png";

		public static final String TILES_CAVES_CRYSTAL  = "environment/tiles_caves_crystal.png";
		public static final String TILES_CAVES_GNOLL    = "environment/tiles_caves_gnoll.png";

		public static final String WATER_SEWERS = "environment/water0.png";
		public static final String WATER_PRISON = "environment/water1.png";
		public static final String WATER_CAVES  = "environment/water2.png";
		public static final String WATER_CITY   = "environment/water3.png";
		public static final String WATER_HALLS  = "environment/water4.png";
		//五阶段「地狱十八层」：熔岩色调水面贴图（仅视觉替换，实际仍为 Terrain.WATER）
		public static final String WATER_HELL_18 = "environment/water_hell_18.png";

		//破败城市（RuinedCity）：素材重绘水贴图（灰绿浑浊积水）
		public static final String WATER_RUINED_CITY   = "environment/water_ruined_city.png";

		//雪原（Snowfield）：冰面贴图（该地图无水，水位置视觉显示为冰；32x32 纵向无缝）
		public static final String WATER_SNOWFIELD     = "environment/water_snowfield.png";

		//繁花世界/战火世界：重绘水贴图（清澈蓝 / 暗浊血褐）
		public static final String WATER_FLOWER        = "environment/water_flower.png";
		public static final String WATER_WAR           = "environment/water_war.png";
		//普奇二阶段「天堂制造」流动星空地面/水贴图（64×64无缝）
		public static final String WATER_STARRY        = "environment/water_starry.png";

		public static final String CARPET           = "environment/custom_tiles/carpet.png";
		public static final String RAT_KING_ROOM    = "environment/custom_tiles/rat_king_room.png";
		public static final String WEAK_FLOOR       = "environment/custom_tiles/weak_floor.png";
		public static final String SEWER_BOSS       = "environment/custom_tiles/sewer_boss.png";
		public static final String PRISON_QUEST     = "environment/custom_tiles/prison_quest.png";
		public static final String PRISON_EXIT      = "environment/custom_tiles/prison_exit.png";
		public static final String CAVES_QUEST      = "environment/custom_tiles/caves_quest.png";
		public static final String CAVES_BOSS       = "environment/custom_tiles/caves_boss.png";
		public static final String CITY_QUEST       = "environment/custom_tiles/city_quest.png";
		public static final String CITY_BOSS        = "environment/custom_tiles/city_boss.png";
		public static final String HALLS_SP         = "environment/custom_tiles/halls_special.png";
		//死亡洞窟：下载素材候选（16×16铁轨/脆弱地块/深渊/矿洞地板覆盖）
		public static final String DEATH_CAVE_RAILS   = "environment/death_cave/rails.png";
		public static final String DEATH_CAVE_FRAGILE = "environment/death_cave/fragile_stages.png";
		public static final String DEATH_CAVE_CHASM   = "environment/death_cave/stone_chasm.png";
		public static final String DEATH_CAVE_FLOOR   = "environment/death_cave/floor.png";
		//死亡洞窟：MinesCaves 47 格岩壁（透明底，8 邻域 Wang 覆盖 customWalls）
		public static final String DEATH_CAVE_WALLS   = "environment/death_cave/walls.png";
	}
	
	//TODO include other font assets here? Some are platform specific though...
	public static class Fonts {
		public static final String PIXELFONT= "fonts/pixel_font.png";
	}

	public static class Interfaces {
		public static final String ARCS_BG  = "interfaces/arcs1.png";
		public static final String ARCS_FG  = "interfaces/arcs2.png";

		public static final String BANNERS  = "interfaces/banners.png";
		public static final String BADGES   = "interfaces/badges.png";
		public static final String LOCKED   = "interfaces/locked_badge.png";

		public static final String CHROME   = "interfaces/chrome.png";
		public static final String ICONS    = "interfaces/icons.png";
		public static final String STATUS   = "interfaces/status_pane.png";
		public static final String MENU     = "interfaces/menu_pane.png";
		public static final String MENU_BTN = "interfaces/menu_button.png";
		public static final String TOOLBAR  = "interfaces/toolbar.png";
		public static final String SHADOW   = "interfaces/shadow.png";
		public static final String BOSSHP   = "interfaces/boss_hp.png";
		/** 克苏鲁专属BOSS血条（80×32，游戏内2倍绘制） */
		public static final String BOSSHP_CTHULHU = "interfaces/boss_hp_cthulhu.png";
		/** 宝可梦模式·14 个特性图标（8 列 × 2 行，16×16）。 */
		public static final String TRAITS = "interfaces/traits.png";
		/** 宝可梦技能图标：16×16，8 列 × 2 行（技能 ID 1~9）。 */
		public static final String PET_SKILLS = "interfaces/pet_skills.png";

		public static final String SURFACE  = "interfaces/surface.png";

		//地牢之弈（9×9 自动战斗）专用资源，仅在 DungeonChessMode.active 时加载
		public static final String DUNGEON_CHESS_TILES   = "interfaces/dungeon_chess_tiles.png";
		public static final String DUNGEON_CHESS_BTN     = "interfaces/dungeon_chess_btn.png";
		public static final String DUNGEON_CHESS_BANNER  = "interfaces/dungeon_chess_banner.png";
		public static final String DUNGEON_CHESS_PANEL   = "interfaces/dungeon_chess_panel.png";
		public static final String DUNGEON_CHESS_CRYSTAL = "interfaces/dungeon_chess_crystal.png";

		public static final String BUFFS_SMALL      = "interfaces/buffs.png";
		public static final String BUFFS_LARGE      = "interfaces/large_buffs.png";

		public static final String TALENT_ICONS     = "interfaces/talent_icons.png";
		public static final String TALENT_BUTTON    = "interfaces/talent_button.png";

		public static final String HERO_ICONS       = "interfaces/hero_icons.png";

		public static final String RADIAL_MENU      = "interfaces/radial_menu.png";

		public static final String CHANGE_ICONS    = "interfaces/change_icons.png";

		/** 主界面皮肤按钮框体 9-slice 图集（20×9；A 在 x=0，B 在 x=10，border=3） */
		public static final String SKIN_CHROME      = "interfaces/skin_chrome.png";

		/** 花园 5 主题 UI 九宫格图集（160×140，每行 28px 对应一个主题；见 GardenChrome） */
		public static final String GARDEN_CHROME    = "interfaces/garden_ui_chrome.png";

		/** 皮肤 C（精灵之森）按钮框体 9-slice（20×18，border=6） */
		public static final String SKIN_ELF_CHROME  = "interfaces/skin_elf_chrome.png";

		/** 皮肤 D（克苏鲁王座）按钮框体 9-slice（20×18，border=6） */
		public static final String SKIN_D_CHROME    = "interfaces/skin_d_chrome.png";
		/** 皮肤 D 按钮区衬底 9-slice（40×40，border=12） */
		public static final String SKIN_D_PANEL     = "interfaces/skin_d_panel.png";
		/** 皮肤 D 王座石板（176×124，中心半透明；坐姿与青火叠在其上） */
		public static final String THRONE_SLAB      = "interfaces/throne_slab.png";
		/** 皮肤 D 横屏左右克苏鲁石柱（136×256 RGBA，游戏内 34×64，左右镜像） */
		public static final String TITLE_CTHULHU_PILLAR_L = "interfaces/title_cthulhu_pillar_l.png";
		public static final String TITLE_CTHULHU_PILLAR_R = "interfaces/title_cthulhu_pillar_r.png";
	}

	/** 弓箭手任务板（C 方案 · 旅者卷轴）专用素材 */
	public static class QuestUi {
		private static final String DIR = "interfaces/questboard/";

		public static final String PARCHMENT       = DIR + "parchment.png";
		public static final String SCROLL_ROLL     = DIR + "scroll_roll.png";
		public static final String TITLE_BANNER    = DIR + "title_banner.png";
		public static final String ARCHER_PORTRAIT = DIR + "archer_portrait.png";
		public static final String ARCHER_BUST     = DIR + "archer_bust.png";

		public static final String SEAL_INVESTIGATE = DIR + "seal_investigate.png";
		public static final String SEAL_COMBAT      = DIR + "seal_combat.png";
		public static final String SEAL_COLLECT     = DIR + "seal_collect.png";
		public static final String SEAL_OTHER       = DIR + "seal_other.png";

		public static final String STAR_ON  = DIR + "star_on.png";
		public static final String STAR_OFF = DIR + "star_off.png";
		public static final String COIN     = DIR + "coin.png";
		public static final String PIN      = DIR + "pin.png";

		public static final String BTN_ACCEPT  = DIR + "btn_accept.png";
		public static final String BTN_SUBMIT  = DIR + "btn_submit.png";
		public static final String BTN_CLAIMED = DIR + "btn_claimed.png";
		public static final String BTN_CLOSE   = DIR + "btn_close.png";
	}

	//these points to resource bundles, not raw asset files
	public static class Messages {
		public static final String ACTORS   = "messages/actors/actors";
		public static final String ITEMS    = "messages/items/items";
		public static final String JOURNAL  = "messages/journal/journal";
		public static final String LEVELS   = "messages/levels/levels";
		public static final String MISC     = "messages/misc/misc";
		public static final String PLANTS   = "messages/plants/plants";
	public static final String QUESTS   = "messages/quests/quests";
	public static final String SCENES   = "messages/scenes/scenes";
		public static final String UI       = "messages/ui/ui";
		public static final String WINDOWS  = "messages/windows/windows";
	}

	public static class Music {
		public static final String THEME_1              = "music/theme_1.ogg";
		public static final String THEME_2              = "music/theme_2.ogg";
		public static final String THEME_FINALE         = "music/theme_finale.ogg";

		public static final String SEWERS_1             = "music/sewers_1.ogg";
		public static final String SEWERS_2             = "music/sewers_2.ogg";
		public static final String SEWERS_3             = "music/sewers_3.ogg";
		public static final String SEWERS_TENSE         = "music/sewers_tense.ogg";
		public static final String SEWERS_BOSS          = "music/sewers_boss.ogg";

		public static final String PRISON_1             = "music/prison_1.ogg";
		public static final String PRISON_2             = "music/prison_2.ogg";
		public static final String PRISON_3             = "music/prison_3.ogg";
		public static final String PRISON_TENSE         = "music/prison_tense.ogg";
		public static final String PRISON_BOSS          = "music/prison_boss.ogg";

		public static final String CAVES_1              = "music/caves_1.ogg";
		public static final String CAVES_2              = "music/caves_2.ogg";
		public static final String CAVES_3              = "music/caves_3.ogg";
		public static final String CAVES_TENSE          = "music/caves_tense.ogg";
		public static final String CAVES_BOSS           = "music/caves_boss.ogg";
		public static final String CAVES_BOSS_FINALE    = "music/caves_boss_finale.ogg";

		//花园界面：植物大战僵尸风格的花园音乐
		public static final String GARDEN               = "music/garden.ogg";

		public static final String CITY_1               = "music/city_1.ogg";
		public static final String CITY_2               = "music/city_2.ogg";
		public static final String CITY_3               = "music/city_3.ogg";
		public static final String CITY_TENSE           = "music/city_tense.ogg";
		public static final String CITY_BOSS            = "music/city_boss.ogg";
		public static final String CITY_BOSS_FINALE     = "music/city_boss_finale.ogg";

		//战火支线BOSS「RZB-YQ60」：机甲BOSS主题乐（一阶段/二阶段；仅BOSS出现后才切换）。
		//★这两首即用户指定的 音效\机甲BOSS背景音乐\Action1(一阶段)/Action2(二阶段)，
		// 与既有资源 war_3.ogg / war_4.ogg 为同一文件（MD5 一致），故直接复用、不重复入库。
		// BOSS房入场演出期间不播放这两首（见 WarSideBossLevel.PRE_BOSS_TRACKS）。
		public static final String RZB_BOSS_P1          = "music/war_3.ogg";
		public static final String RZB_BOSS_P2          = "music/war_4.ogg";

		//破败城市（RuinedCity）支线主题氛围乐
		public static final String RUINED_CITY_1        = "music/ruined_city_theme.ogg";
		public static final String RUINED_CITY_2        = "music/village_ruins.ogg";
		public static final String RUINED_CITY_3        = "music/village_in_ashes.ogg";

		//雪原（Snowfield）：下水道章节主题变体氛围乐（Ice Cave，已过审）
		public static final String SNOWFIELD_1          = "music/snowfield_1.ogg";

		//最终之地（第31层）：黑暗腐败氛围乐 / BOSS战 / 追逐战（已过审）
		//FINALE_AMBIENT = When The Shadows Gather (CC0)
		//FINALE_BOSS_A  = Hard Boss Battle 1 (CC0)
		//FINALE_BOSS_B  = Heavy Boss Battle 2 (CC0)
		//FINALE_BOSS_C  = Blackmoor Colossus (CC-BY 3.0, Matthew Pablo 等)
		//FINALE_BOSS_P2 = Heavy Boss Battle 1 (CC0, 二阶段)
		//FINALE_CHASE   = Determined Pursuit (GPL3)
		public static final String FINALE_AMBIENT        = "music/finale_ambient.ogg";
		public static final String FINALE_BOSS_A         = "music/finale_boss_a.ogg";
		public static final String FINALE_BOSS_B         = "music/finale_boss_b.ogg";
		public static final String FINALE_BOSS_C         = "music/finale_boss_c.ogg";
		public static final String FINALE_BOSS_P2        = "music/finale_boss_p2.ogg";
		public static final String FINALE_CHASE          = "music/finale_chase.ogg";

		//繁花世界（16~17层）：明亮平和的草地氛围乐（CC0 Calm Pack 6首）
		public static final String FLOWER_1             = "music/flower_1.ogg";
		public static final String FLOWER_2             = "music/flower_2.ogg";
		public static final String FLOWER_3             = "music/flower_3.ogg";
		public static final String FLOWER_4             = "music/flower_4.ogg";
		public static final String FLOWER_5             = "music/flower_5.ogg";
		public static final String FLOWER_6             = "music/flower_6.ogg";

		//花园下雨的环境音（CC0 "AMB Rain Loop 1", opengameart）：只能流式播，
		//所以走 GardenScene 自己开的 com.badlogic.gdx.audio.Music，不走 noosa 的 Music 单例
		public static final String RAIN_AMBIENCE        = "music/rain.ogg";

		//战火世界（18~19层）：黑暗/战火氛围乐（Evil保留2首 + JRPG Pack5 Action 3首，共5首轮换）
		public static final String WAR_1                = "music/war_1.ogg";
		public static final String WAR_2                = "music/war_2.ogg";
		public static final String WAR_3                = "music/war_3.ogg";
		public static final String WAR_4                = "music/war_4.ogg";
		public static final String WAR_5                = "music/war_5.ogg";

		public static final String HALLS_1              = "music/halls_1.ogg";
		public static final String HALLS_2              = "music/halls_2.ogg";
		public static final String HALLS_3              = "music/halls_3.ogg";
		public static final String HALLS_TENSE          = "music/halls_tense.ogg";
		public static final String HALLS_BOSS           = "music/halls_boss.ogg";
		public static final String HALLS_BOSS_FINALE    = "music/halls_boss_finale.ogg";
		//五阶段「地狱十八层」专属背景音乐（仅放入外置扩展音乐包；未安装时回退 halls_1.ogg）
		public static final String HELL_18              = "music/hell_18.ogg";
		//普奇二阶段「天堂制造」背景音乐（仅放入外置扩展音乐包；未安装时回退 halls_boss_finale.ogg）
		public static final String PUCCI_PHASE2         = "music/pucci_heaven.ogg";
	}

	public static class Sounds {
		//时间领主BOSS音效（E:\AI\dilao\音效\时间BOSS，2026-10-10）
		public static final String TL_TIME_STOP     = "sounds/tl_time_stop.mp3";      //时间停止（第一次死亡触发）
		public static final String TL_TIME_REWIND   = "sounds/tl_time_rewind.mp3";    //时间系技能施法（回流/时间回溯）
		public static final String TL_DEATH_COUNTDOWN = "sounds/tl_death_countdown.mp3"; //死亡将至（死亡倒计时）
		public static final String TL_MELEE       = "sounds/tl_melee.mp3";          //时间领主近战攻击（权杖挥击）
		//剑术大师「防守反击」格挡音效（E:\AI\dilao\音效\格挡.mp3，2026-10-10 补齐）
		public static final String DUELIST_BLOCK  = "sounds/duelist_block.mp3";
		public static final String CLICK    = "sounds/click.mp3";
		public static final String BADGE    = "sounds/badge.mp3";
		//超级困难成就（成就第二期）专用达成音效：替换 badge.mp3 播放
		public static final String EPIC_BADGE = "sounds/epic_badge.mp3";
		public static final String GOLD     = "sounds/gold.mp3";
		//花园里把装不下的种子折价卖给商人时的成交音（和地牢里的金币音区分开）
		public static final String BUY      = "sounds/buy.mp3";

		public static final String OPEN     = "sounds/door_open.mp3";
		public static final String UNLOCK   = "sounds/unlock.mp3";
		public static final String ITEM     = "sounds/item.mp3";
		public static final String DEWDROP  = "sounds/dewdrop.mp3";
		public static final String STEP     = "sounds/step.mp3";
		public static final String WATER    = "sounds/water.mp3";
		public static final String GRASS    = "sounds/grass.mp3";
		public static final String TRAMPLE  = "sounds/trample.mp3";
		public static final String STURDY   = "sounds/sturdy.mp3";

		public static final String HIT              = "sounds/hit.mp3";
		public static final String MISS             = "sounds/miss.mp3";
		public static final String HIT_SLASH        = "sounds/hit_slash.mp3";
		//剑仙·突破*穿心斩的刀光音（1 秒，2026-10-31 玩家指定时长并审核）
		public static final String PIERCE_SLASH     = "sounds/pierce_slash.wav";
		public static final String HIT_STAB         = "sounds/hit_stab.mp3";
		public static final String HIT_CRUSH        = "sounds/hit_crush.mp3";
		public static final String HIT_MAGIC        = "sounds/hit_magic.mp3";
		public static final String HIT_STRONG       = "sounds/hit_strong.mp3";
		public static final String HIT_PARRY        = "sounds/hit_parry.mp3";
		public static final String HIT_ARROW        = "sounds/hit_arrow.mp3";
		public static final String ATK_SPIRITBOW    = "sounds/atk_spiritbow.mp3";
		public static final String ATK_CROSSBOW     = "sounds/atk_crossbow.mp3";
		//强化石·女猎手艺术家：大狙射击枪声（CC0, OpenGameArt「Gunshot Sounds」mosin 裁剪混音）
		public static final String ATK_SNIPER       = "sounds/atk_sniper.wav";
		//箭雨装甲技齐射嗖嗖声（CC0, OpenGameArt「Swishes Sound Pack」混音）
		public static final String ARROW_RAIN       = "sounds/arrow_rain.wav";
		//强化石·盗贼刺客【暗影斩】：白光斩冲斩音效（2026-11-05 用户选定：Sword Swing 3，Freesound CC0, Nomagician）
		public static final String SHADOW_SLASH     = "sounds/shadow_slash.mp3";
		//盘龙决「青龙穿云」：1s 龙吼起手音 + 龙击命中音
		//（Mixkit 免费商用：1957 Angry dragon roar echo 裁至 1.0s / 2152 Impact of a blow 去尾静音，2026-11-11）
		public static final String PANLONG_ROAR    = "sounds/panlong_roar.mp3";
		public static final String PANLONG_HIT     = "sounds/panlong_hit.mp3";
		//大嘴食人花吞噬成功音效（玩家提供素材，2026-11-15）
		public static final String BIGMOUTH_DEVOUR = "sounds/bigmouth_devour.mp3";
		//家园炮塔：复用精灵保卫战普通炮塔的开火/爆炸音（2026-11-30）
		public static final String CANNON_SHOT = "sounds/elfdefense/cannon_shot.ogg";
		public static final String CANNON_BOOM = "sounds/elfdefense/cannon_boom.ogg";
		public static final String HEALTH_WARN      = "sounds/health_warn.mp3";
		public static final String HEALTH_CRITICAL  = "sounds/health_critical.mp3";

		public static final String DESCEND  = "sounds/descend.mp3";
		public static final String EAT      = "sounds/eat.mp3";
		public static final String READ     = "sounds/read.mp3";
		public static final String LULLABY  = "sounds/lullaby.mp3";
		public static final String DRINK    = "sounds/drink.mp3";
		public static final String SHATTER  = "sounds/shatter.mp3";
		//雪原章节：冰块被打破的破冰音效（玩家提供素材，见 音效/冰_-_中文_Minecraft_Wiki/冰音效1.ogg）
		public static final String ICE_BREAK = "sounds/ice_break.ogg";
		public static final String ZAP      = "sounds/zap.mp3";
		public static final String LIGHTNING= "sounds/lightning.mp3";
		public static final String LEVELUP  = "sounds/levelup.mp3";
		public static final String DEATH    = "sounds/death.mp3";
		public static final String CHALLENGE= "sounds/challenge.mp3";
		public static final String CURSED   = "sounds/cursed.mp3";
		public static final String TRAP     = "sounds/trap.mp3";
		public static final String EVOKE    = "sounds/evoke.mp3";
		public static final String TOMB     = "sounds/tomb.mp3";
		public static final String ALERT    = "sounds/alert.mp3";
		public static final String MELD     = "sounds/meld.mp3";
		public static final String BOSS     = "sounds/boss.mp3";
		public static final String BLAST    = "sounds/blast.mp3";
		public static final String PLANT    = "sounds/plant.mp3";
		public static final String RAY      = "sounds/ray.mp3";
		public static final String BEACON   = "sounds/beacon.mp3";
		public static final String TELEPORT = "sounds/teleport.mp3";
		public static final String CHARMS   = "sounds/charms.mp3";
		//兼容别名；复用现有 charms.mp3
		public static final String CHARM    = CHARMS;
		//2026-10-25 魅力「榨干」黑屏演出：用户提供的 音效1/音效2
		public static final String CHARM_SOUND_1 = "sounds/charm_sound_1.mp3";
		public static final String CHARM_SOUND_2 = "sounds/charm_sound_2.mp3";
		public static final String MASTERY  = "sounds/mastery.mp3";
		public static final String PUFF     = "sounds/puff.mp3";
		public static final String ROCKS    = "sounds/rocks.mp3";
		//唤魔法师尖刺：MC 唤魔者尖牙音效（minecraft.wiki/images/Evoker_fangs.ogg，2026-11-04）
		public static final String EVOKER_FANGS = "sounds/evoker_fangs.ogg";
		/** 大力士皮肤「深海女仆」：铁盆砸击命中音效（0.55s，音量已按用户口径调大） */
		public static final String BASIN_CLANG = "sounds/basin_clang.wav";
		/** 沙漠之鹰开枪音效（CC0，0.5s，已裁掉前置静音并归一化） */
		public static final String DESERT_EAGLE_SHOT = "sounds/desert_eagle_shot.wav";
		public static final String BURNING  = "sounds/burning.mp3";
		public static final String FALLING  = "sounds/falling.mp3";
		public static final String GHOST    = "sounds/ghost.mp3";
		public static final String SECRET   = "sounds/secret.mp3";
		public static final String BONES    = "sounds/bones.mp3";
		public static final String BEE      = "sounds/bee.mp3";
		public static final String DEGRADE  = "sounds/degrade.mp3";
		public static final String MIMIC    = "sounds/mimic.mp3";
		public static final String DEBUFF   = "sounds/debuff.mp3";
		public static final String CHARGEUP = "sounds/chargeup.mp3";
		public static final String GAS      = "sounds/gas.mp3";
		public static final String CHAINS   = "sounds/chains.mp3";
		public static final String SCAN     = "sounds/scan.mp3";
		public static final String SHEEP    = "sounds/sheep.mp3";
		public static final String MINE    = "sounds/mine.mp3";
		public static final String RAVEN   = "sounds/raven.mp3";

		//长鞭专属音效：由「鞭子武器音效.mp3」按 1.0s 切分（前段=挥击音，后段=命中音）
		public static final String WHIP_ATTACK = "sounds/whip_attack.mp3";
		public static final String WHIP_HIT    = "sounds/whip_hit.mp3";

		//机械核心变身机甲：降临/启动/变形/停机音效（Mixkit 免费商用授权）
		public static final String MECH_DESCENT   = "sounds/mech_descent.wav";
		public static final String MECH_ACTIVATE  = "sounds/mech_activate.wav";
		public static final String MECH_TRANSFORM = "sounds/mech_transform.wav";
		public static final String MECH_SHUTDOWN  = "sounds/mech_shutdown.wav";

		//亡灵术士【暗影步】传送过场音效
		public static final String SHADOW_STEP    = "sounds/shadow_step.mp3";

		//传说天赋「赌徒」及惊喜种子「大奖」演出的持续金币音效
		public static final String JACKPOT_COINS  = "sounds/jackpot_coins.mp3";

		//变怪物挑战·冰霜史莱姆「冰冰冰」音效（E:\AI\dilao\音效\冰冰冰.mp3，2026-10-19 入库）
		public static final String ICE_ICE        = "sounds/ice_ice.mp3";

		//普奇 / 天堂制造技能音效（外置扩展音乐包 sounds/，未安装时回退内置音效；不加入 all[]）
		public static final String PUCCI_GRAVITY_CAST  = "sounds/pucci_gravity_cast.ogg";
		public static final String PUCCI_GRAVITY_SLAM  = "sounds/pucci_gravity_slam.ogg";
		public static final String PUCCI_METEOR_FALL   = "sounds/pucci_meteor_fall.ogg";
		public static final String PUCCI_METEOR_IMPACT = "sounds/pucci_meteor_impact.ogg";
		public static final String PUCCI_ASCEND        = "sounds/pucci_ascend.ogg";
		public static final String PUCCI_MIH_SLASH     = "sounds/pucci_mih_slash.ogg";

		public static final String[] all = new String[]{
				CLICK, BADGE, EPIC_BADGE, GOLD, BUY,

				OPEN, UNLOCK, ITEM, DEWDROP, STEP, WATER, GRASS, TRAMPLE, STURDY,

				HIT, MISS, HIT_SLASH, PIERCE_SLASH, HIT_STAB, HIT_CRUSH, HIT_MAGIC, HIT_STRONG, HIT_PARRY,
				HIT_ARROW, ATK_SPIRITBOW, ATK_CROSSBOW, ATK_SNIPER, ARROW_RAIN, HEALTH_WARN, HEALTH_CRITICAL,

				DESCEND, EAT, READ, LULLABY, DRINK, SHATTER, ICE_BREAK, ZAP, LIGHTNING, LEVELUP, DEATH,
				CHALLENGE, CURSED, TRAP, EVOKE, TOMB, ALERT, MELD, BOSS, BLAST, PLANT, RAY, BEACON,
				TELEPORT, CHARMS, MASTERY, PUFF, ROCKS, BURNING, FALLING, GHOST, SECRET, BONES,
				BEE, DEGRADE, MIMIC, DEBUFF, CHARGEUP, GAS, CHAINS, SCAN, SHEEP, MINE, RAVEN,

				WHIP_ATTACK, WHIP_HIT,

				MECH_DESCENT, MECH_ACTIVATE, MECH_TRANSFORM, MECH_SHUTDOWN,

				SHADOW_STEP, JACKPOT_COINS, ICE_ICE,

				//深海女仆皮肤：铁盆砸击音（未进 all 时 Sample.play 查不到 id，会静默无声）
				BASIN_CLANG,

				//沙漠之鹰开枪音效（未进 all 会静默无声）
				DESERT_EAGLE_SHOT,

				//魅力互动成功音效（未进 all 时 Sample.play 查不到 id，会静默无声）
				CHARM_SOUND_1, CHARM_SOUND_2,

				TL_TIME_STOP, TL_TIME_REWIND, TL_DEATH_COUNTDOWN, TL_MELEE, DUELIST_BLOCK,

				//强化石·盗贼刺客【暗影斩】：白光斩冲斩音效（未进 all 会静默无声）
				SHADOW_SLASH,

				//盘龙决龙吼/龙击命中音（未进 all 时 Sample.play 查不到 id，会静默无声）
				PANLONG_ROAR, PANLONG_HIT,

				//大嘴食人花吞噬成功音（未进 all 时 Sample.play 查不到 id，会静默无声）
				BIGMOUTH_DEVOUR,

				//家园炮塔开火/爆炸音（未进 all 会静默无声）
				CANNON_SHOT, CANNON_BOOM
		};
	}

	public static class Splashes {
		public static final String WARRIOR  = "splashes/warrior.jpg";
		public static final String MAGE     = "splashes/mage.jpg";
		public static final String ROGUE    = "splashes/rogue.jpg";
		public static final String HUNTRESS = "splashes/huntress.jpg";
		public static final String DUELIST  = "splashes/duelist.jpg";
		public static final String CLERIC   = "splashes/cleric.jpg";
		public static final String STRONGMAN = "splashes/strongman.jpg";
		public static final String NECROMANCER = "splashes/necromancer.jpg";
		public static final String ZEALOT = "splashes/zealot.jpg";
		public static final String ELEMENTAL_ELF = "splashes/elemental_elf.jpg";
		public static final String KNIGHT = "splashes/knight.jpg";
		/** 剑仙选人界面背景（由用户角色素材生成：人物居中的深色渐变底） */
		public static final String JIANXIAN = "splashes/jianxian.jpg";
		/** 剑仙选人界面随机海报：御剑飞行 / 偷吃南瓜派 / 吃大虾（每次进入随机一张） */
		public static final String JIANXIAN_SWORD = "splashes/jianxian_sword.jpg";
		public static final String JIANXIAN_PUMPKIN = "splashes/jianxian_pumpkin.jpg";
		public static final String JIANXIAN_SHRIMP = "splashes/jianxian_shrimp.jpg";
		public static final String ELF_SUCCUBUS = "splashes/skins/elf_succubus.jpg";
		public static final String MAGE_VESPER = "splashes/skins/mage_vesper.jpg";
		public static final String MAGE_VESPER_PORTRAIT = "splashes/skins/mage_vesper_portrait.jpg";
		public static final String JIANXIAN_SKIN_LEGEND = "splashes/skins/jianxian_legend.jpg";
		/** 机关师选人背景（2026-11-24 用户审核通过：方案B 插画风立绘） */
		public static final String ENGINEER = "splashes/engineer.jpg";
		/** 皮肤选角海报：未导入高清海报包时使用的轻量像素版。 */
		public static final String PHOEBE = "splashes/skins/phoebe.jpg";
		public static final String DEEPSEEK_MAID = "splashes/skins/deepseek_maid.jpg";
		/** 女猎手传说皮肤选角立绘：未导入高清海报包时的 800x450 轻量版（与高清包同构图，不含虾哥吉祥物）。 */
		public static final String HUNTRESS_SKIN_LEGEND = "splashes/skins/huntress_legend.jpg";

		public static final String SEWERS   = "splashes/sewers.jpg";
		//雪原章节：下水道章节（1~4层）为雪原主题时，第1层过场使用的背景图（由 sewers.jpg 程序化改色生成）
		public static final String SNOWFIELD = "splashes/snowfield.jpg";
		public static final String PRISON   = "splashes/prison.jpg";
		public static final String CAVES    = "splashes/caves.jpg";
		public static final String CITY     = "splashes/city.jpg";
		public static final String HALLS    = "splashes/halls.jpg";

		public static class Title {
			public static final String ARCHS         = "splashes/title/archs.png";
			public static final String BACK_CLUSTERS = "splashes/title/back_clusters.png";
			public static final String MID_MIXED     = "splashes/title/mid_mixed.png";
			public static final String FRONT_SMALL   = "splashes/title/front_small.png";
		}

		/** 主界面皮肤背景（整屏铺满）：A 幽窟晶光 / B 终焉龙焰 */
		public static class TitleSkins {
			public static final String A_PORTRAIT  = "splashes/skins/a_portrait.png";
			public static final String A_LANDSCAPE = "splashes/skins/a_landscape.png";
			public static final String B_PORTRAIT  = "splashes/skins/b_portrait.png";
			public static final String B_LANDSCAPE = "splashes/skins/b_landscape.png";
			public static final String C_PORTRAIT  = "splashes/skins/c_portrait.png";
			public static final String C_LANDSCAPE = "splashes/skins/c_landscape.png";
			public static final String D_PORTRAIT  = "splashes/skins/d_portrait.png";
			public static final String D_LANDSCAPE = "splashes/skins/d_landscape.png";
		}
	}

	public static class Sprites {
		public static final String ITEMS        = "sprites/items.png";
		public static final String ITEM_ICONS   = "sprites/item_icons.png";
		/** 花园背景的天空 + 远山（等比铺满宽度，下半截盖草地） */
		public static final String GARDEN_SKY   = "sprites/garden_sky.png";
		/** 雨天飘过的乌云带（256x64，横向无缝；tools/gen_garden_clouds.py 生成） */
		public static final String GARDEN_CLOUDS = "sprites/garden_clouds.png";
		/** 克苏鲁皮肤（D）专属花园天空：紫青云涡 + 巨影 + 山脊（256×192，压暗版） */
		public static final String GARDEN_SKY_CTHULHU = "sprites/garden_sky_cthulhu.png";
		/** 花园天空 / 云层：幽窟晶光、终焉龙焰、精灵之森（与经典同规格 256×192 / 256×64） */
		public static final String GARDEN_SKY_CRYSTAL = "sprites/garden_sky_crystal.png";
		public static final String GARDEN_SKY_DRAGON  = "sprites/garden_sky_dragon.png";
		public static final String GARDEN_SKY_ELF     = "sprites/garden_sky_elf.png";
		public static final String GARDEN_CLOUDS_CRYSTAL = "sprites/garden_clouds_crystal.png";
		public static final String GARDEN_CLOUDS_DRAGON  = "sprites/garden_clouds_dragon.png";
		public static final String GARDEN_CLOUDS_ELF     = "sprites/garden_clouds_elf.png";
		/** 克苏鲁皮肤（D）专属雨天云层（256×64） */
		public static final String GARDEN_CLOUDS_CTHULHU = "sprites/garden_clouds_cthulhu.png";
		/** 花园建筑模型：露水塔 L1~L5（5 帧横排，32x32/帧；tools/gen_garden_buildings.py 逐像素手工绘制） */
		public static final String GARDEN_BUILD_DEW_TOWER = "sprites/garden_build_dew_tower.png";
		/** 花园建筑模型：金矿场 L1~L5（5 帧横排，32x32/帧；tools/gen_garden_buildings.py 逐像素手工绘制） */
		public static final String GARDEN_BUILD_GOLD_MINE = "sprites/garden_build_gold_mine.png";
		/** 花园建筑模型：土堆 L1~L5（5 帧横排，32x32/帧；tools/gen_garden_build_mound.py 逐像素手工绘制） */
		public static final String GARDEN_BUILD_MOUND = "sprites/garden_build_mound.png";
		/** 花园建筑模型：仓库 L1~L5（5 帧横排，64x64/帧；玩家提供的 2048px 素材裁切缩放生成） */
		public static final String GARDEN_BUILD_WAREHOUSE = "sprites/garden_build_warehouse.png";
		/** 仓库 16x16 小图标（改动公告用，由同一素材缩放生成） */
		public static final String GARDEN_BUILD_WAREHOUSE_ICON = "sprites/garden_build_warehouse_icon.png";
		/** 暗星挑战：必须击杀才能下楼的初始怪，头顶红色倒三角标记（9x7，tools/make_floor_mark.py 逐像素绘制） */
		public static final String FLOOR_MARK_TRIANGLE = "sprites/floor_mark_triangle.png";
		public static final String CLAW_SLASH = "sprites/claw_slash.png"; //爪类「抓痕」攻击特效 8帧图集(28x20/帧)
		public static final String SERPENT_DANCE = "sprites/serpent_dance.png";
		public static final String GOLDEN_SERPENT_DANCE = "sprites/golden_serpent_dance.png";
		public static final String QINGGANG_CUT = "sprites/qinggang_cut.png";
		public static final String LYRE_WAVE = "sprites/lyre_wave.png";
		/** 亚托克斯之剑·黄昏三连斩 特效图集（144x144/帧，2026-11-11 设计稿已批准） */
		public static final String AATROX_SLASH1 = "sprites/aatrox_slash1.png"; //一段·巨剑劈落 15帧
		public static final String AATROX_SLASH2 = "sprites/aatrox_slash2.png"; //二段·锥形横扫 12帧
		public static final String AATROX_SLASH3 = "sprites/aatrox_slash3.png"; //三段·蓄力重砸 20帧
		public static final String FIRE_STRIKE = "sprites/effects/fire_strike.png"; //词条「火焰打击」8帧图集(32x32/帧)
		public static final String ICE_SLASH = "sprites/effects/ice_slash.png"; //词条「冰冻斩击」4帧图集(32x32/帧)
		//恶魔法师·邪恶碎片主动法阵：KILN FX arcane magic circle，12帧循环(64x64/帧)
		public static final String MAGIC_CIRCLE_ARCANE = "sprites/effects/magic_circle_arcane.png";
		//恶魔法师·蓄爆引爆：KILN FX frost explosion 紫调，14帧(64x64/帧)
		public static final String EXPLOSION_ARCANE = "sprites/effects/explosion_arcane.png";
		/** 词条「血色斩击」(62)：玩家素材 攻击剑刃.png，3帧图集(16x28/帧) */
		public static final String BLOOD_SLASH = "sprites/effects/blood_slash.png";
		public static final String EXECUTION_X = "sprites/effects/execution_x.png"; //黑暗之剑·残忍斩杀红×特效
		/** 词条「圣剑打击」(61)：炽天使之剑坠落+落地十字爆闪，14帧图集(32x32/帧) */
		public static final String HOLY_SWORD = "sprites/effects/holy_sword.png";
		/** 暴击命中特效：物理暴击（金白弯月爆闪），8帧图集(32x32/帧)，按伤害 0.6~1.5 格缩放 */
		public static final String CRIT_PHYS = "sprites/effects/crit_phys.png";
		/** 暴击命中特效：法术暴击（紫青符文爆环），8帧图集(32x32/帧)，按伤害 0.6~1.5 格缩放 */
		public static final String CRIT_MAGIC = "sprites/effects/crit_magic.png";
		// 词条「激光打击」(60) 不新增贴图：视觉复用游戏自带 Beam.DeathRay
		/** 词条「地刺」(63)：每格 1 张的 16x16 单图（`_美术审核\地刺词条_20261015` 过审版，**不复用尖刺陷阱**） */
		public static final String AFFIX_SPIKE = "sprites/affix_spike_16.png";
		/** 赞助页「磕头」动图：2 帧横排(98x98/帧)，由 `_美术审核\磕头.gif` 转出，MovieClip 循环播放 */
		public static final String KETOU = "sprites/ketou.png";

		public static final String WARRIOR  = "sprites/warrior.png";
		/** 战士皮肤「铁面战卫」：252x105，7 个护甲 tier 行 × 21 帧，12x15/帧（帧位同原版，画布比原版 256x128 小） */
		public static final String WARRIOR_SKIN_IRONMASK = "sprites/skins/warrior_ironmask.png";
		/** 战士皮肤「赤血战将」：同规格 252x105 */
		public static final String WARRIOR_SKIN_BLOODSWORN = "sprites/skins/warrior_bloodsworn.png";
		/**
		 * 大力士皮肤「深海女仆」：60x60 帧、26 列 × 11 行（1560x660）。
		 * 行：0 饥饿待机15 / 1 待机10 / 2 进食26 / 3 进食过渡3 / 4 攻击24 /
		 *     5 行走12 / 6 闪避5 / 7 忍耐3 / 8 跃击11 / 9 千拳万语9 / 10 死亡4（程序化生成）
		 */
		public static final String STRONGMAN_SKIN_DEEPSEEK = "sprites/skins/strongman_deepseek.png";
		/** 大力士皮肤「深海女仆（鲸鱼娘）」地表胜利动画：64x64 帧、8 列 × 6 行（512x384，48 帧 12fps） */
		public static final String STRONGMAN_DEEPSEEK_VICTORY = "sprites/skins/strongman_deepseek_victory.png";
		/** 大力士皮肤「深海女仆」信息栏头像：独立 24x24（16x16 时脸部看不清，用户 2026-11-01 反馈后加大） */
		public static final String STRONGMAN_SKIN_AVATAR = "sprites/skins/strongman_deepseek_avatar24.png";
		/**
		 * 牧师皮肤「菲比丘比」：60x60 帧、24 列 × 7 行（1440x420）。
		 * 行：0 待机10 / 1 攻击10 / 2 互动6 / 3 胜利2 / 4 进食7 / 5 行走24 / 6 死亡4
		 */
		public static final String CLERIC_SKIN_PHOEBE = "sprites/skins/cleric_phoebe.png";
		/** 牧师皮肤「菲比丘比」地表胜利动画：64x64 帧、9 列 × 8 行（576x512，72 帧 10fps） */
		public static final String CLERIC_PHOEBE_VICTORY = "sprites/skins/cleric_phoebe_victory.png";
		/** 牧师皮肤「菲比丘比」信息栏头像：独立 24x24 */
		public static final String CLERIC_SKIN_AVATAR = "sprites/skins/cleric_phoebe_avatar24.png";
		/** 女猎手传说皮肤：80x80 帧、30 列 × 10 行（2400x800）。 */
		public static final String HUNTRESS_SKIN_LEGEND = "sprites/skins/huntress_legend.png";
		/** 女猎手传说皮肤信息栏头像：独立 24x24。 */
		public static final String HUNTRESS_SKIN_AVATAR = "sprites/skins/huntress_legend_avatar24.png";
		public static final String MAGE     = "sprites/mage.png";
		public static final String ROGUE    = "sprites/rogue.png";
		/** 强化石·盗贼刺客【暗影斩】：暗影分身精灵（12x15 单帧，盗贼实机外观紫黑剪影+发光眼，新绘） */
		public static final String SHADOW_CLONE = "sprites/shadow_clone.png";
		/** 强化石·盗贼刺客【暗影斩】：白光斩光刃贴图（48x48，左上→右下斜线，镜像用于反向，新绘） */
		public static final String SHADOW_SLASH = "sprites/shadow_slash.png";
		public static final String HUNTRESS = "sprites/huntress.png";
		public static final String DUELIST  = "sprites/duelist.png";
		public static final String CLERIC   = "sprites/cleric.png";
		public static final String STRONGMAN = "sprites/strongman.png";
		public static final String NECROMANCER = "sprites/necromancer_hero.png";
		public static final String ZEALOT = "sprites/zealot.png";
		public static final String ELEMENTAL_ELF = "sprites/elemental_elf.png";
		public static final String KNIGHT = "sprites/knight.png";
		/** 骑士无盾变体：未点「盾牌！」时使用（盾牌从源帧中移除并补手部）。 */
		public static final String KNIGHT_NO_SHIELD = "sprites/knight_noshield.png";
		/** 主界面玩偶：70 帧，单帧 66×66（12 挑战通关解锁） */
		public static final String SUCCUBUS_VICTORY = "sprites/skins/elf_succubus/victory.png";
		public static final String SUCCUBUS_DOLL = "sprites/title_doll_succubus.png";
		public static final String SUCCUBUS_THRONE = "sprites/title_throne/elf_succubus.png";
		public static final String TITLE_DOLL = "sprites/title_doll.png";
		/** 皮肤 D（克苏鲁王座）青火：6 帧横排，单帧 90×90（7.14fps 循环） */
		public static final String TITLE_THRONE_FIRE = "sprites/title_throne_fire.png";
		/** 英灵期间武器变黄的变体（保留盾牌 / 无盾）。 */
		public static final String KNIGHT_SPIRIT = "sprites/knight_spirit.png";
		public static final String KNIGHT_NO_SHIELD_SPIRIT = "sprites/knight_noshield_spirit.png";
		/**
		 * 骑士皮肤「幼年骑士 / 青年骑士」基础图集（持盾态，544x320、38x32 帧位与 knight.png 完全一致）。
		 * 无盾 / 英灵变体按文件名后缀派生：knight_child_noshield / _spirit / _noshield_spirit。
		 */
		public static final String KNIGHT_SKIN_CHILD = "sprites/skins/knight_child.png";
		public static final String KNIGHT_SKIN_YOUTH = "sprites/skins/knight_youth.png";
		/**
		 * 剑仙图集：60x60 帧 x 21 帧标准布局（0-1待机 2-7行走 8-12死亡 13-15攻击 16-17互动 18漂浮 19-20读卷轴）。
		 * 帧尺寸大于默认 12x15，由 HeroSprite 的 JIANXIAN 分支按 60x60 取帧，并以 scale 0.62 缩放到 37px 显示。
		 */
		public static final String JIANXIAN = "sprites/jianxian.png";
		public static final String JIANXIAN_VICTORY = "sprites/skins/jianxian_legend/victory.png";
		/**
		 * 剑仙 16x16 原生像素头像（用户审核稿）。
		 * 独立资源：不再从 60x60 图集裁切——图集是 480x480 插画缩帧，裁 16x16 属于二次缩放，必然模糊。
		 */
		public static final String JIANXIAN_AVATAR = "sprites/jianxian_avatar.png";
		/** 剑仙 HUD 角色卡 24×24 立绘（用户审核稿；仅剑仙使用，其他职业仍为 16×16 头像） */
		public static final String JIANXIAN_AVATAR_24 = "sprites/jianxian_avatar_24.png";
		/** 剑仙存档槽 40×40 立绘（用户审核稿；仅剑仙槽加高到 48 后使用） */
		public static final String JIANXIAN_PORTRAIT_40 = "sprites/jianxian_portrait_40.png";
		/**
		 * 机关师角色图集：38×32 帧，39 帧基础动作 + 8 帧电流使用动画（544×320）。
		 * 帧表见 HeroSprite.engineerFrames。
		 */
		public static final String ENGINEER = "sprites/engineer/engineer.png";
		/** 元素精灵翅膀图层（子挂载：独立于本体帧，见 sprites.ElfWings） */
		public static final String ELF_WINGS = "sprites/elf_wings.png";
		/** 强化石·牧师方向B【暗影法球】：环绕英雄的影球贴图（16x16 单帧，见 sprites.ShadowOrbLayer） */
		public static final String SHADOW_ORB = "sprites/shadow_orb.png";
		/** 死亡倒计时：头顶时钟贴图（32x16：左 16x16 表盘 + 右 16x16 指针帧，见 sprites.DeathClockLayer） */
		public static final String DEATH_CLOCK = "sprites/death_clock.png";
		public static final String AVATARS  = "sprites/avatars.png";
		public static final String PET      = "sprites/pet.png";
		public static final String AMULET   = "sprites/amulet.png";

		public static final String RAT      = "sprites/rat.png";
	public static final String BRUTE    = "sprites/brute.png";
	public static final String FULLARMOR_BRUTE = "sprites/fullarmor_brute.png";
	public static final String FULLARMOR_SHIELD_BRUTE = "sprites/fullarmor_shield_brute.png";
	public static final String SPINNER  = "sprites/spinner.png";
		public static final String DM300    = "sprites/dm300.png";
		public static final String WRAITH   = "sprites/wraith.png";
		public static final String UNDEAD   = "sprites/undead.png";
		public static final String KING     = "sprites/king.png";
		public static final String PIRANHA  = "sprites/piranha.png";
		public static final String GREAT_WHITE_SHARK = "sprites/great_white_shark.png"; //大白鲨（稀有食人鱼变种）
		public static final String EYE      = "sprites/eye.png";
		public static final String GNOLL    = "sprites/gnoll.png";
		public static final String GNOLL_SHIELD_BEARER = "sprites/gnoll_shield_bearer.png"; //豺狼重盾手(豺狼+胸甲+能量符石)
		public static final String CRAB     = "sprites/crab.png";
		public static final String GOO      = "sprites/goo.png";
		//沼泽巨兽（8 帧 32×32：待机2 / 移动2 / 攻击2 / 受击1 / 死亡1）
		public static final String SWAMP_BEAST = "sprites/swamp_beast.png";
		public static final String SWARM    = "sprites/swarm.png";
		public static final String SKELETON = "sprites/skeleton.png";
		public static final String SHIELD_SKELETON = "sprites/shield_skeleton.png";
		public static final String CRYSTAL_CRAB   = "sprites/crystal_crab.png";
		public static final String CRYSTAL_SCORPION = "sprites/crystal_scorpion.png";
		public static final String SNIPER_GUARD = "sprites/sniper_guard.png";
		public static final String GIANT_SWORD_GUARD = "sprites/giant_sword_guard.png";
		//黑暗兽人小骑士：56x32/帧，11列x5行（源表 EliteGoblin 重排：待机6 / 跑动8 / 攻击11 / 攻击2段9 / 死亡8）
		public static final String DARK_ORC_SQUIRE = "sprites/dark_orc_squire.png";
		//黑暗法师（26~29 层 15% / 20~24 层 1.5% 稀有怪）：32x32/帧，37帧（待机1 / 跑动6 / 攻击8 / 死亡17 / 施法5）
		public static final String DARK_MAGE = "sprites/dark_mage.png";
		//最终之地·黑暗战甲 / 黑暗持盾战甲：48x48/帧，18帧（待机4 / 跑动5 / 攻击4 / 死亡5）
		public static final String DARK_WAR_ARMOR = "sprites/dark_war_armor.png";
		public static final String DARK_SHIELD_ARMOR = "sprites/dark_shield_armor.png";
		public static final String MYSTERIOUS = "sprites/mysterious.png";
		public static final String MYSTERIOUS_MERCHANT = "sprites/mysterious_merchant.png"; //神秘商人（初始房间事件NPC）
		public static final String TRAINING_DUMMY = "sprites/training_dummy.png"; //训练木偶（战火世界·木桩挑战房事件）
		//永野一夏（祭坛束缚事件房 NPC）：16×16×16 帧，0-3呼吸 / 4-7朝左走 / 8-11朝右走 / 12-15互动
		public static final String EINO_PINK_HAIR = "sprites/eino_pink_hair.png";
		public static final String SHAMAN   = "sprites/shaman.png";
		public static final String THIEF    = "sprites/thief.png";
		public static final String TENGU    = "sprites/tengu.png";
		public static final String SHEEP    = "sprites/sheep.png";
		public static final String KEEPER   = "sprites/shopkeeper.png";
		public static final String BAT      = "sprites/bat.png";
		//回声蝙蝠（11~14 / 21~24 层稀有怪）：原版蝙蝠 7 帧重上 A1 青蓝配色
		public static final String ECHOBAT  = "sprites/echobat.png";
		public static final String ELEMENTAL= "sprites/elemental.png";
		public static final String MONK     = "sprites/monk.png";
		//拳法大师（2026-11-04）：武僧大师变种（困难词条/精英强敌 30% 替换），帧位与 monk.png 一致
		public static final String FISTMASTER = "sprites/fistmaster.png";
		public static final String WARLOCK  = "sprites/warlock.png";
		public static final String WITCH    = "sprites/witch.png";
		public static final String DIRT_MOUND = "sprites/dirt_mound.png";
		//死亡洞窟矿车：18×18，4帧向下行驶（作为矿车NPC精灵）
		public static final String DEATH_CAVE_MINECART = "sprites/death_cave_minecart.png";
		//死亡洞窟机器人（2026-11-14）：16x32 帧，idle4 + walk8 + attack4
		public static final String DEATH_CAVE_BASIC_BOT  = "sprites/death_cave_basic_bot.png";
		public static final String DEATH_CAVE_PIONEER    = "sprites/death_cave_pioneer.png";
		public static final String DEATH_CAVE_ROCKET_BOT = "sprites/death_cave_rocket_bot.png";
		public static final String DEATH_CAVE_GIANT_BOT  = "sprites/death_cave_giant_bot.png";
		//蕴魔机器人：16x40 帧，idle4 + walk8（远程，不补攻击帧）
		public static final String DEATH_CAVE_MAGIC_BOT  = "sprites/death_cave_magic_bot.png";
		//稀有机器人（2026-11-16）：审核图集第7~9排，16x32 帧，idle4 + walk8
		public static final String DEATH_CAVE_ANTIMAGIC_BOT    = "sprites/death_cave_antimagic_bot.png";
		public static final String DEATH_CAVE_HEALER_BOT       = "sprites/death_cave_healer_bot.png";
		public static final String DEATH_CAVE_STONEBREAKER_BOT = "sprites/death_cave_stonebreaker_bot.png";
		//咕璐璐：审核图集第6排，16x32 帧，idle4 + walk8
		public static final String DEATH_CAVE_GULULU = "sprites/death_cave_gululu.png";
		//远程特效素材
		public static final String DEATH_CAVE_ROCKET     = "sprites/death_cave_rocket.png";
		public static final String DEATH_CAVE_MAGIC_ORB  = "sprites/death_cave_magic_orb.png";
		//变怪物挑战·矿洞蜘蛛（2026-12-01）：茧（16x16 x2 帧：完好/破裂）与传送门（16x16 x4 帧漩涡）
		public static final String SPIDER_COCOON = "sprites/spider_cocoon.png";
		public static final String MOB_PORTAL    = "sprites/mob_portal.png";
		//雪原（Snowfield）：冰块装饰物（16x16 单帧）
		public static final String ICE_BLOCK = "sprites/ice_block.png";
		public static final String GIANT_ICE = "sprites/giant_ice.png";
		//雪原（Snowfield）：冰冻食人鱼雕像（12x15，当前仅 1 帧，待美术补齐帧组）
		public static final String FROZEN_PIRANHA_STATUE = "sprites/frozen_piranha_statue.png";
		//最终之地：黑曜石之柱（80x80，10帧；上排未点燃5帧、下排点燃5帧，单帧16x40）
		public static final String OBSIDIAN_PILLAR = "sprites/obsidian_pillar.png";
		public static final String ZOMBIE   = "sprites/zombie.png";
		public static final String ZOMBIE_DOG = "sprites/zombie_dog.png";
		public static final String BOOM_ZOMBIE = "sprites/boom_zombie.png";
		public static final String HEAVY_ZOMBIE = "sprites/heavy_zombie.png";
		public static final String ACID_ZOMBIE = "sprites/acid_zombie.png";
		public static final String GIANT_ZOMBIE = "sprites/giant_zombie.png";
		public static final String GIANT_ZOMBIE_RED = "sprites/giant_zombie_red.png";
		public static final String HARD_SPIKE_ZOMBIE = "sprites/hard_spike_zombie.png";
		public static final String UNDEAD_QUEEN = "sprites/undead_queen.png";
		//时间领主（第20层50%替换矮人国王的BOSS）：背时钟+数值权杖老者，24×24×20帧
		public static final String TIME_LORD = "sprites/time_lord.png";
		//恶魔与人类事件房：勇敢的小骑士，64×32×19帧，0-5待机 / 6-10攻击 / 11-18死亡
		public static final String BRAVE_KNIGHT = "sprites/brave_knight.png";
		//恶魔与人类事件房：恶魔（本体与分裂体共用），64×32×18帧，0-5待机 / 6-9攻击 / 10-17死亡
		public static final String DEMON_IMP = "sprites/demon_imp.png";
		//RZB-YQ60型终结机器人（战火支线BOSS）：32×32×16帧，0-3待机 / 4-7移动 / 8-9钻击 / 10-11施电 / 12-15死亡
		public static final String RZB       = "sprites/rzb.png";
		//机甲驾驶员·融合机甲（2026-11-27）：32×32×32帧（美术审核通过后由候选帧打包生成），
		//0-2变身(单播) / 3-12待机 / 13-21移动 / 22-27弹幕施法 / 28-31攻击
		public static final String MECHA     = "sprites/mecha.png";
		public static final String HORNED_SHEEP = "sprites/horned_sheep.png";
		//火鸡（"火鸡派对"事件 / 中立逃跑生物）：裁自素材图集（作者 VIERGACHT）
		public static final String TURKEY    = "sprites/turkey.png";
		//炸弹小人（炸弹工厂召唤物）：4 帧横排 64×16（0/1 待机、2/3 行走）
		public static final String BOMB_MINION = "sprites/bomb_minion.png";
		//飓风（飓风法杖召唤物）：4 帧横排 64×16（旋转循环）
		public static final String HURRICANE = "sprites/hurricane.png";
		public static final String XINGTIAN  = "sprites/xingtian.png";
		//猎头蟹（6~19层稀有怪）：原版螃蟹躯壳 + 四个职业头颅（行序：战士/女猎手/决斗家/亡灵术士）
		public static final String HEADCRAB = "sprites/headcrab.png";
		//雪原千足虫（雪原层替换蝇群）：头部 8 朝向 × 9 帧 = 72 帧（16×1152）
		public static final String SNOW_CENTIPEDE = "sprites/snow_centipede.png";
		//雪原千足虫躯干：4 轴线变体 × 6 帧 = 24 帧（16×384）
		public static final String SNOW_CENTIPEDE_SEGMENT = "sprites/snow_centipede_segment.png";
		//雪原史莱姆（雪原层替换老鼠）：Tiny Fantasy Slime 素材重上雪色，27 帧（51×21，idle4/run6/attack9/die8）
		public static final String SNOW_SLIME = "sprites/snow_slime.png";
		//雪原哥布林（雪原层替换蛇）：Tiny Fantasy BasicGoblin 素材重上白色衣帽，25 帧（41×25，idle6/run8/attack6/die5）
		public static final String SNOW_GOBLIN = "sprites/snow_goblin.png";
		//雪原持盾哥布林（雪原层替换豺狼重盾手）：同本体 + 左手圆盾，两段 50 帧（41×25；段0=无盾0-24 / 段1=持盾25-49）
		public static final String SNOW_SHIELD_GOBLIN = "sprites/snow_shield_goblin.png";
		//投矛哥布林（雪原层替换豺狼巡查）：同本体 + 细木柄长矛，25 帧（43×26）
		public static final String SNOW_SPEAR_GOBLIN = "sprites/snow_spear_goblin.png";
		//哥布林精英（雪原层替换蛇王稀有补位）：钢甲钢盔 + 钢剑，两段 50 帧（42×26；段0=无盾0-24 / 段1=持盾25-49）
		public static final String GOBLIN_ELITE = "sprites/goblin_elite.png";
		//冰霜史莱姆（雪原层替换螃蟹）：冰块+雪配色 + 双眼，26 帧（55×21，idle4/run6/attack8/die8）
		public static final String FROST_SLIME = "sprites/frost_slime.png";
		//雪山大脚怪（雪原BOSS层BOSS；雪原种子局的第5层替换 Goo）：基素材 PolarGiant(76×50) 裁制，
		//12 帧 32×32（idle 0-1 / run 2-5 / attack 6-7 / die 8-10 / airborne 11）
		public static final String SNOW_MOUNTAIN_BIGFOOT = "sprites/snow_mountain_bigfoot.png";
		//雪人事件房：残破的雪人 / 完整雪人（同图两帧：帧0=残破，帧1=完整）
		public static final String SNOWMAN               = "sprites/snowman.png";
		//奇怪的雪蛋（雪原中立生物）：18×18，18 帧（idle4/run6/attack3/die5）
		public static final String SNOW_EGG              = "sprites/snow_egg.png";
		//恐怖的黑蛋（雪蛋祭坛死亡转化/黑蛋宠物）：18×18，24 帧（idle4/run6/attack4/skill4/die6）
		public static final String BLACK_EGG             = "sprites/black_egg.png";
		//繁花/战火世界（17~19层）新基础怪：刺龟/邪恶矮人战士(双排:无盾/持盾)/邪恶弓箭手/劫掠者
		public static final String SPIKE_TURTLE = "sprites/spike_turtle.png";
		public static final String EVIL_DWARF_WARRIOR = "sprites/evil_dwarf_warrior.png";
		public static final String EVIL_ARCHER = "sprites/evil_archer.png";
		public static final String RAIDER     = "sprites/raider.png";
		//繁花/战火世界（17~19层）基础怪：矮人魔导师（单行10帧：idle/run/attack/die）
		public static final String DWARF_MAGISTER = "sprites/dwarf_magister.png";
		//劫掠者锁定目标的十字型标记
		public static final String CROSS_MARK = "sprites/cross_mark.png";
		//黑暗机器人（16~19层稀有补位怪）：行走型/飞行型序列帧 + 共用枪口火光
		public static final String DARK_WALKER_BOT = "sprites/dark_walker_bot.png";
		public static final String DARK_FLYER_BOT  = "sprites/dark_flyer_bot.png";
		//吸血鬼伯爵（16~19层、持有不朽斗篷时出现的寻仇BOSS）：24×24×20帧
		//帧布局：0-3待机 / 4-7移动 / 8-10攻击 / 11-13施法 / 14-19死亡
		public static final String VAMPIRE_COUNT = "sprites/vampire_count.png";
		public static final String BOT_FLASH       = "sprites/bot_flash.png";
		//围攻事件友方单位（破败城市9层特殊关卡）
		public static final String ELF_ARCHER = "sprites/elf_archer.png";
		public static final String ELF_LEADER = "sprites/elf_leader.png";
		public static final String FLOWER_HERBALIST = "sprites/flower_visitors/herbalist.png";
		public static final String FLOWER_FALCONER = "sprites/flower_visitors/falconer.png";
		public static final String FLOWER_ARCHIVIST = "sprites/flower_visitors/archivist.png";
		public static final String WARRIOR_VILLAGER = "sprites/warrior_villager.png";
		public static final String SHIELD_VILLAGER = "sprites/shield_villager.png";
		public static final String GOLEM    = "sprites/golem.png";
		public static final String STATUE   = "sprites/statue.png";
		public static final String SUCCUBUS = "sprites/succubus.png";
		public static final String SCORPIO  = "sprites/scorpio.png";
		public static final String FISTS    = "sprites/yog_fists.png";
		public static final String YOG      = "sprites/yog.png";
		public static final String LARVA    = "sprites/larva.png";
		public static final String GHOST    = "sprites/ghost.png";
		public static final String MAKER    = "sprites/wandmaker.png";
		public static final String TROLL    = "sprites/blacksmith.png";
		public static final String TROLL_CRAFTSMAN = "sprites/troll_craftsman.png"; //巨魔锻造师（铁匠+圆帽，初始房间事件NPC）
		public static final String IMP      = "sprites/imp.png";
		public static final String RATKING  = "sprites/ratking.png";
		public static final String BEE      = "sprites/bee.png";
		public static final String MIMIC    = "sprites/mimic.png";
		public static final String ROT_LASH = "sprites/rot_lasher.png";
		public static final String ROT_HEART= "sprites/rot_heart.png";
		public static final String GUARD    = "sprites/guard.png";
		public static final String SHIELDED_GUARD = "sprites/guard_shielded.png"; //持盾监狱守卫(上排帧0-14无盾/下排帧21-35持盾)
		public static final String WARDS    = "sprites/wards.png";
		public static final String GUARDIAN = "sprites/guardian.png";
		public static final String SLIME    = "sprites/slime.png";
		//观察者模式独占新怪（2026-10-10）：蟑螂（侧视小虫15帧）与拾露小鼠（原版鼠+手持露珠）
		public static final String COCKROACH       = "sprites/cockroach.png";
		public static final String DEW_RAT         = "sprites/dew_rat.png";
		//黑暗触手（2026-11-13 稀有怪）：128x16 横条带 8 帧 16x16
		//帧布局：0 idle(旋转起点右卷) / 1 idle摇曳 / 2 旋转·下 / 3 旋转·左 / 4 旋转·上 / 5~7 die虚空溶解
		public static final String DARK_TENTACLE = "sprites/dark_tentacle.png";
		//末影人（2026-11-20 稀有怪）：204x20 横条带 17 帧 12x20
		//帧布局：0~1 idle / 2~5 run / 6~9 attack / 10~13 die / 14~16 teleport
		public static final String ENDERMAN = "sprites/enderman.png";
		//观察者模式独占新怪·批次三（2026-10-10）：小能量史莱姆（原版史莱姆换蓝）/ 老鼠守卫（鼠+立矛+圆盾，上下两排：持盾/无盾）
		public static final String SMALL_ENERGY_SLIME = "sprites/small_energy_slime.png";
		public static final String RAT_GUARD          = "sprites/rat_guard.png";
		//鼠王财产事件房（2026-10-12）：皇家老鼠守卫 = 老鼠守卫金色变体（金盾+金头盔；上下两排同布局）
		public static final String ROYAL_RAT_GUARD    = "sprites/royal_rat_guard.png";
		public static final String SUPER_SLIME = "sprites/super_slime.png"; //超巨型史莱姆(皇冠)
		public static final String PET_SLIME  = "sprites/pet_slime.png";    //宠物史莱姆(粉色)
		//食人花（2026-11-04）：秘境花园怪物/可驯服宠物；64×64帧，
		//第1行 idle4帧(0-3)+attack7帧(4-10)，第2行 death10帧(11-20)，画布 704×128
		public static final String PIRANHA_PLANT  = "sprites/piranha_plant.png";  //食人花(紫色)
		public static final String BIGMOUTH_PLANT = "sprites/bigmouth_plant.png"; //大嘴食人花(橙红变种)
		public static final String JUNGLE_HEART   = "sprites/jungle_heart.png";   //丛林之心(蓝绿食人花变种)
		public static final String STEEL_TOOTH_SLIME = "sprites/steel_tooth_slime.png"; //钢牙史莱姆(仅词条模式)
		public static final String FIRE_SLIME = "sprites/fire_slime.png"; //火焰史莱姆(中立·跳跃移动)
		//小熊（3~4层，除观察者模式外）：呆萌棕熊；宠物熊追加红色线圈外观
		public static final String BEAR     = "sprites/bear.png";
		public static final String BEAR_PET = "sprites/bear_pet.png";
		public static final String SNAKE    = "sprites/snake.png";
		public static final String SNAKE_KING = "sprites/snake_king.png"; //蛇王(皇冠)
		public static final String NECRO    = "sprites/necromancer.png";
		public static final String GHOUL    = "sprites/ghoul.png";
		public static final String RIPPER   = "sprites/ripper.png";
		public static final String SPAWNER  = "sprites/spawner.png";
		public static final String DM100    = "sprites/dm100.png";
		public static final String PYLON    = "sprites/pylon.png";
		public static final String DM200    = "sprites/dm200.png";
		public static final String LOTUS    = "sprites/lotus.png";
		public static final String NINJA_LOG        = "sprites/ninja_log.png";
		public static final String SPIRIT_HAWK      = "sprites/spirit_hawk.png";
		public static final String SENTRY           = "sprites/sentry.png";
		public static final String CRYSTAL_WISP     = "sprites/crystal_wisp.png";
		public static final String CRYSTAL_GUARDIAN = "sprites/crystal_guardian.png";
		public static final String CRYSTAL_VANGUARD = "sprites/crystal_vanguard.png";
		public static final String CRYSTAL_SPIRE    = "sprites/crystal_spire.png";
		public static final String GNOLL_GUARD      = "sprites/gnoll_guard.png";
		public static final String GNOLL_SAPPER     = "sprites/gnoll_sapper.png";
		public static final String GNOLL_GEOMANCER  = "sprites/gnoll_geomancer.png";
		public static final String FUNGAL_SPINNER   = "sprites/fungal_spinner.png";
		public static final String FUNGAL_SENTRY    = "sprites/fungal_sentry.png";
		public static final String FUNGAL_CORE      = "sprites/fungal_core.png";
		public static final String VAULT_TOKENS_DOOR= "sprites/vault_tokens_door.png";
		public static final String QUESTION_MARK    = "sprites/question_mark.png";
		public static final String VAULT_MIRROR     = "sprites/vault_mirror.png";
		public static final String VAULT_BOSS_ELEMENTAL= "sprites/vault_boss_elemental.png";
		//元素精灵·装甲主动技【石巨像】召唤物（自绘 17x19 大体积单位）
		public static final String STONE_COLOSSUS   = "sprites/stone_colossus.png";
		//最终BOSS·克苏鲁（自绘 112x80 大体积单位，12列×3行 36帧）
		public static final String CTHULHU          = "sprites/cthulhu.png";
		public static final String HU_YIN           = "sprites/hu_yin.png";
		//第五阶段 BOSS「普奇 / 天堂制造」（2026-12-18）：一阶段 72×72（4×5帧）/ 二阶段 84×84（4×4帧）
		public static final String PUCCI            = "sprites/pucci.png";
		public static final String MADE_IN_HEAVEN   = "sprites/made_in_heaven.png";
		//第五阶段 BOSS「龙泉驿巨龙」（2026-12-24）：90×90（6×7=42帧）；龙蛋 32×32（4×2）；小龙 36×36（4×4）
		public static final String LONGQUANYI_DRAGON     = "sprites/longquanyi_dragon.png";
		public static final String LONGQUANYI_DRAGON_EGG = "sprites/longquanyi_dragon_egg.png";
		public static final String LONGQUANYI_DRAGONLING = "sprites/longquanyi_dragonling.png";

		/** 皮肤 D（克苏鲁王座）：各职业「坐姿」图 90×90（王座已烘焙进图，职业仅换人物） */
		public static class TitleThrone {
			private static final String DIR = "sprites/title_throne/";
			public static final String WARRIOR        = DIR + "warrior.png";
			public static final String MAGE           = DIR + "mage.png";
			public static final String ROGUE          = DIR + "rogue.png";
			public static final String HUNTRESS       = DIR + "huntress.png";
			public static final String DUELIST        = DIR + "duelist.png";
			public static final String CLERIC         = DIR + "cleric.png";
			public static final String STRONGMAN      = DIR + "strongman.png";
			public static final String NECROMANCER    = DIR + "necromancer.png";
			public static final String ZEALOT         = DIR + "zealot.png";
			public static final String ELEMENTAL_ELF  = DIR + "elemental_elf.png";
			public static final String KNIGHT         = DIR + "knight.png";
		}
	}
}
