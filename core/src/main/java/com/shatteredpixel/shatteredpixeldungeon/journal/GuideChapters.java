/*
 * 探险者手册改进（2026-11-21）
 * 章节数据：按实际用途组织 Document.ADVENTURERS_GUIDE 的页面。
 * 页面内容、找到/已读状态仍由 Document / Journal 全局记录维护，本类只负责分组与配色。
 */

package com.shatteredpixel.shatteredpixeldungeon.journal;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;

public final class GuideChapters {

	public static final class Chapter {
		public final String id;
		public final int color;
		public final Icons icon;
		public final String[] pages;

		Chapter( String id, int color, Icons icon, String... pages ){
			this.id = id;
			this.color = color;
			this.icon = icon;
			this.pages = pages;
		}

		public String title(){
			return Messages.get( (Class<?>)null, "windows.wndguide.chapter_" + id );
		}
	}

	//章序与配色参考 Warped 下潜指南的区域色，按本项目内容重新分章
	private static final Chapter[] CHAPTERS = new Chapter[]{
			new Chapter( "basics", 0x59B848, Icons.STAIRS,
					Document.GUIDE_INTRO,
					Document.GUIDE_EXAMINING,
					Document.GUIDE_SURPRISE_ATKS,
					Document.GUIDE_IDING,
					Document.GUIDE_FOOD,
					Document.GUIDE_SEARCHING,
					"Strength",
					"Upgrades",
					"Looting",
					"Levelling",
					"Positioning",
					"Magic",
					Document.GUIDE_DIEING ),
			new Chapter( "gear", 0xA99B67, Icons.BACKPACK,
					Document.GUIDE_ALCHEMY,
					"Special_Stone",
					"Equipment_Upgrade",
					Document.GUIDE_RECYCLING,
					Document.GUIDE_GEMS ),
			new Chapter( "recovery", 0xC04848, Icons.WELL_HEALTH,
					Document.GUIDE_LIFESTEAL_RECOVERY ),
			new Chapter( "camp", 0xE0A54C, Icons.SACRIFICE_ALTAR,
					"Camp_Gold",
					Document.GUIDE_YENDOR_CHARM ),
			new Chapter( "allies", 0x6AA8C8, Icons.SKULL,
					"Muscle_Guard",
					"Dirt_Mound",
					Document.GUIDE_SHIELD_UNITS,
					Document.GUIDE_VAULT_GUARD ),
			new Chapter( "legend", 0xD8A860, Icons.TALENT,
					Document.GUIDE_LEGEND_TALENTS,
					"Elemental_Stone",
					"Elemental_Power" ),
			new Chapter( "garden", 0x64BB4C, Icons.GRASS,
					"Garden_Intro",
					"Garden_Seeds",
					"Garden_Talents",
					"Garden_Items" ),
			new Chapter( "home", 0xD8A860, Icons.SACRIFICE_ALTAR,
					Document.GUIDE_HOME_INTRO,
					Document.GUIDE_HOME_BUILDINGS,
					Document.GUIDE_HOME_UNITS,
					Document.GUIDE_HOME_POTIONS,
					Document.GUIDE_HOME_SCROLLS ),
			new Chapter( "affix", 0xB07048, Icons.SCROLL_COLOR,
					Document.GUIDE_WEAPON_AFFIX,
					Document.GUIDE_ARMOR_AFFIX,
					Document.GUIDE_WAND_AFFIX,
					Document.GUIDE_ARTIFACT_AFFIX,
					Document.GUIDE_MISSILE_AFFIX,
					Document.GUIDE_MOB_AFFIX,
					Document.GUIDE_BOSS_AFFIX ),
			new Chapter( "siege", 0xE84848, Icons.CHALLENGE_COLOR,
					Document.GUIDE_SIEGE_EVENT,
					Document.GUIDE_SIEGE_REWARD ),
			new Chapter( "pokemon", 0x48B8D8, Icons.COMPASS,
					Document.GUIDE_POKEMON_INTRO,
					Document.GUIDE_POKEMON_CAPTURE,
					Document.GUIDE_POKEMON_BATTLE,
					Document.GUIDE_POKEMON_MAP,
					Document.GUIDE_POKEMON_ITEMS,
					Document.GUIDE_POKEMON_RANKING ),
	};

	private GuideChapters(){}

	public static Chapter[] chapters(){
		return CHAPTERS;
	}

	public static int totalPages(){
		int n = 0;
		for (Chapter c : CHAPTERS){
			n += c.pages.length;
		}
		return n;
	}

	public static int foundPages(){
		int n = 0;
		for (Chapter c : CHAPTERS){
			for (String p : c.pages){
				if (Document.ADVENTURERS_GUIDE.isPageFound( p )){
					n++;
				}
			}
		}
		return n;
	}

	public static int unreadPages(){
		int n = 0;
		for (Chapter c : CHAPTERS){
			for (String p : c.pages){
				if (Document.ADVENTURERS_GUIDE.isPageFound( p )
						&& !Document.ADVENTURERS_GUIDE.isPageRead( p )){
					n++;
				}
			}
		}
		return n;
	}
}
