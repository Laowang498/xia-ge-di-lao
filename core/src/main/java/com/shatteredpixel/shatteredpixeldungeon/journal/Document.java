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

package com.shatteredpixel.shatteredpixeldungeon.journal;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfBerserk;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IronShovel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ElfLeaderSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ShieldedGuardSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.Reflection;

import java.util.Collection;
import java.util.LinkedHashMap;

public enum Document {
	
	ADVENTURERS_GUIDE(ItemSpriteSheet.GUIDE_PAGE, false),
	ALCHEMY_GUIDE(ItemSpriteSheet.ALCH_PAGE, false),

	INTROS(Icons.STAIRS, true),
	SEWERS_GUARD(ItemSpriteSheet.SEWER_PAGE, true),
	PRISON_WARDEN(ItemSpriteSheet.PRISON_PAGE, true),
	CAVES_EXPLORER(ItemSpriteSheet.CAVES_PAGE, true),
	CITY_WARLOCK(ItemSpriteSheet.CITY_PAGE, true),
	HALLS_KING(ItemSpriteSheet.HALLS_PAGE, true);
	
	Document( int sprite, boolean lore ){
		pageIcon = null;
		pageSprite = sprite;
		loreDocument = lore;
	}

	Document( Icons icon, boolean lore ){
		pageIcon = icon;
		pageSprite = 0;
		loreDocument = lore;
	}

	public static final int NOT_FOUND = 0;
	public static final int FOUND = 1;
	public static final int READ = 2;
	private LinkedHashMap<String, Integer> pagesStates = new LinkedHashMap<>();
	
	public boolean findPage( String page ) {
		if (pagesStates.containsKey(page) && pagesStates.get(page) == NOT_FOUND){
			pagesStates.put(page, FOUND);
			Journal.saveNeeded = true;
			Badges.validateCatalogBadges();
			return true;
		}
		return false;
	}

	public boolean findPage( int pageIdx ) {
		return findPage( pagesStates.keySet().toArray(new String[0])[pageIdx] );
	}

	public boolean deletePage( String page ){
		if (pagesStates.containsKey(page) && pagesStates.get(page) != NOT_FOUND){
			pagesStates.put(page, NOT_FOUND);
			Journal.saveNeeded = true;
			return true;
		}
		return false;
	}

	public boolean deletePage( int pageIdx ) {
		return deletePage( pagesStates.keySet().toArray(new String[0])[pageIdx] );
	}

	public boolean unreadPage( String page ){
		if (pagesStates.containsKey(page) && pagesStates.get(page) == READ){
			pagesStates.put(page, FOUND);
			Journal.saveNeeded = true;
			return true;
		}
		return false;
	}

	public boolean unreadPage( int pageIdx ) {
		return deletePage( pagesStates.keySet().toArray(new String[0])[pageIdx] );
	}

	public boolean isPageFound( String page ){
		return pagesStates.containsKey(page) && pagesStates.get(page) > NOT_FOUND;
	}

	public boolean isPageFound( int pageIdx ){
		return isPageFound( pagesStates.keySet().toArray(new String[0])[pageIdx] );
	}

	public boolean anyPagesFound(){
		for( Integer val : pagesStates.values()){
			if (val != NOT_FOUND){
				return true;
			}
		}
		return false;
	}

	public boolean allPagesFound(){
		for( Integer val : pagesStates.values()){
			if (val == NOT_FOUND){
				return false;
			}
		}
		return true;
	}

	public boolean readPage( String page ) {
		if (pagesStates.containsKey(page)){
			pagesStates.put(page, READ);
			Journal.saveNeeded = true;
			Badges.validateCatalogBadges();
			return true;
		}
		return false;
	}

	public boolean readPage( int pageIdx ) {
		return readPage( pagesStates.keySet().toArray(new String[0])[pageIdx] );
	}

	public boolean isPageRead( String page ){
		return pagesStates.containsKey(page) && pagesStates.get(page) == READ;
	}

	public boolean isPageRead( int pageIdx ){
		return isPageRead( pagesStates.keySet().toArray(new String[0])[pageIdx] );
	}

	public Collection<String> pageNames(){
		return pagesStates.keySet();
	}

	public int pageIdx(String name){
		int i = 0;
		for( String page : pagesStates.keySet()){
			if (page.equals(name)){
				return i;
			}
			i++;
		}
		return -1;
	}

	private int pageSprite;
	private Icons pageIcon;
	public Image pageSprite(){
		return pageSprite("");
	}

	public Image pageSprite(String page){
		if (page.isEmpty() || !isPageFound(page) || this != ADVENTURERS_GUIDE){
			if (pageIcon != null){
				return Icons.get(pageIcon);
			} else {
				return new ItemSprite(pageSprite);
			}
		} else {
			//special per-page visuals for guidebook
			switch (page){
				case Document.GUIDE_INTRO: default:
					return new ItemSprite(ItemSpriteSheet.MASTERY);
				case "Examining":
					return Icons.get(Icons.MAGNIFY);
				case "Surprise_Attacks":
					return Icons.get(Icons.SNAKE);
				case "Identifying":
					return new ItemSprite( new ScrollOfIdentify() );
				case "Food":
					return new ItemSprite( ItemSpriteSheet.PASTY );
				case Document.GUIDE_LIFESTEAL_RECOVERY:
					//吸血与恢复页：页头图用血之圣杯
					return new ItemSprite( ItemSpriteSheet.ARTIFACT_CHALICE1 );
				case "Alchemy":
					return new ItemSprite( ItemSpriteSheet.TRINKET_CATA );
				case "Dieing":
					return new ItemSprite( ItemSpriteSheet.TOMB );
				case Document.GUIDE_SEARCHING:
					return Icons.get(Icons.MAGNIFY);
				case "Strength":
					return new ItemSprite( ItemSpriteSheet.GREATAXE );
				case "Upgrades":
					return new ItemSprite( ItemSpriteSheet.RING_EMERALD );
				case "Looting":
					return new ItemSprite( ItemSpriteSheet.CRYSTAL_KEY );
				case "Levelling":
					return Icons.get(Icons.TALENT);
				case "Positioning":
					return new ItemSprite( ItemSpriteSheet.SPIRIT_BOW );
				case "Magic":
						return new ItemSprite( ItemSpriteSheet.WAND_FIREBOLT );
					case "Elemental_Stone":
					case "Elemental_Power":
						return new ItemSprite( ItemSpriteSheet.ELEMENTAL_STONE );
					case "Camp_Gold":
						return new ItemSprite( ItemSpriteSheet.GOLD );
					case "Special_Stone":
						return new ItemSprite( ItemSpriteSheet.SPECIAL_STONE );
					case "Equipment_Upgrade":
						return new ItemSprite( ItemSpriteSheet.UPGRADE_KIT );
					case Document.GUIDE_GEMS:
						return new ItemSprite( ItemSpriteSheet.GEM_EMERALD );
					case Document.GUIDE_RECYCLING:
						return new ItemSprite( ItemSpriteSheet.RECYCLING_HIGH_MATERIAL );
					case "Muscle_Guard":
						//解法就是狂暴药剂，直接用物品图标
						return new ItemSprite( new PotionOfBerserk() );
					case "Dirt_Mound":
						//土堆的唯一挖掘工具
						return new ItemSprite( new IronShovel() );
					case "Garden_Items":
						//花园道具页：用肥料当图标
						return new ItemSprite( ItemSpriteSheet.GARDEN_FERTILIZER );
					case Document.GUIDE_WEAPON_AFFIX:
						return new ItemSprite( ItemSpriteSheet.GREATAXE );
					case Document.GUIDE_ARMOR_AFFIX:
						return new ItemSprite( ItemSpriteSheet.ARMOR_CLOTH );
					case Document.GUIDE_WAND_AFFIX:
						return new ItemSprite( ItemSpriteSheet.WAND_FIREBOLT );
					case Document.GUIDE_ARTIFACT_AFFIX:
						return new ItemSprite( ItemSpriteSheet.RING_EMERALD );
					case Document.GUIDE_MISSILE_AFFIX:
						return new ItemSprite( ItemSpriteSheet.THROWING_KNIFE );
					case Document.GUIDE_MOB_AFFIX:
					case Document.GUIDE_BOSS_AFFIX:
						return Icons.get( Icons.SKULL );
					case Document.GUIDE_LEGEND_TALENTS:
						//传说天赋页：页头图用天赋图标
						return Icons.get( Icons.TALENT );
					case Document.GUIDE_SHIELD_UNITS: {
						//带盾单位：页头图用「持盾监狱守卫」的持盾外观（帧集偏移由精灵类自带）
						CharSprite guard = Reflection.newInstance( ShieldedGuardSprite.class );
						guard.idle();
						return new Image( guard );
					}
					case Document.GUIDE_VAULT_GUARD:
						//次级BOSS库房：页头图用水晶宝箱（房内最核心的奖励）
						return new ItemSprite( ItemSpriteSheet.CRYSTAL_CHEST );
					case Document.GUIDE_YENDOR_CHARM:
						//护符获取规则：页头图用 Yendor 护符
						return new ItemSprite( ItemSpriteSheet.AMULET );
					case Document.GUIDE_SIEGE_EVENT: {
						//围攻事件：页头图用「精灵首领」立绘（待机帧）
						CharSprite leader = Reflection.newInstance( ElfLeaderSprite.class );
						leader.idle();
						return new Image( leader );
					}
					case Document.GUIDE_SIEGE_REWARD:
						//围攻事件奖励页：页头图用强化灵能弓
						return new ItemSprite( ItemSpriteSheet.ENHANCED_SPIRIT_BOW );
					case Document.GUIDE_HOME_INTRO:
						//家园·总览：页头图用金币
						return new ItemSprite( ItemSpriteSheet.GOLD );
					case Document.GUIDE_HOME_BUILDINGS:
						//家园·建筑：页头图用营地祭坛图标
						return Icons.get( Icons.SACRIFICE_ALTAR );
					case Document.GUIDE_HOME_UNITS:
						//家园·单位：页头图用巨斧
						return new ItemSprite( ItemSpriteSheet.GREATAXE );
					case Document.GUIDE_HOME_POTIONS:
						//家园·药水配置：页头图用红药水
						return new ItemSprite( ItemSpriteSheet.POTION_CRIMSON );
					case Document.GUIDE_HOME_SCROLLS:
						//家园·卷轴配置：页头图用卡南海卷轴符文
						return new ItemSprite( ItemSpriteSheet.SCROLL_KAUNAN );
					case Document.GUIDE_POKEMON_INTRO:
						//宝可梦·总览：页头图用红白精灵球
						return new ItemSprite( ItemSpriteSheet.POKEBALL );
					case Document.GUIDE_POKEMON_CAPTURE:
						//宝可梦·捕获：页头图用束缚球
						return new ItemSprite( ItemSpriteSheet.POKEMON_BINDING_BALL );
					case Document.GUIDE_POKEMON_BATTLE:
						//宝可梦·战斗：页头图用驯兽指挥杖
						return new ItemSprite( ItemSpriteSheet.POKEMON_COMMAND_BATON );
					case Document.GUIDE_POKEMON_MAP:
						//宝可梦·开放地图：页头图用指南针
						return Icons.get( Icons.COMPASS );
					case Document.GUIDE_POKEMON_ITEMS:
						//宝可梦·道具：页头图用缚兽钩枪
						return new ItemSprite( ItemSpriteSheet.POKEMON_TAMING_HOOK );
					case Document.GUIDE_POKEMON_RANKING:
						//宝可梦·排行榜：页头图用排行榜图标
						return Icons.get( Icons.RANKINGS );
				}
		}
	}

	private boolean loreDocument;
	public boolean isLoreDoc(){
		return loreDocument;
	}

	/**
	 * 局内「地牢区域介绍」按本局实际地图主题显示：
	 * 第 1 阶段雪原、第 2 阶段破败城市、第 3 阶段死亡洞窟、第 4 阶段战火地带。
	 * 返回对应介绍页键；没有主题替换或不在局内（主菜单图鉴）时返回 null，保持原版固定页。
	 */
	public String runThemePage( String page ){
		if (this != INTROS || Dungeon.hero == null){
			return null;
		}
		switch (page){
			case "Sewers":
				return Dungeon.snowfieldSewers() ? "snowfield" : null;
			case "Prison":
				return Dungeon.ruinedCityPrison() ? "ruinedcity" : null;
			case "Caves":
				return Dungeon.deathCaveThisRun ? "deathcave" : null;
			case "City":
				return Dungeon.previewFlowerWarCity() ? "warzone" : null;
			default:
				return null;
		}
	}
	
	public String title(){
		return Messages.get( this, name() + ".title");
	}

	public String discoverHint(){
		return Messages.get( this, name() + ".discover_hint");
	}
	
	public String pageTitle( String page ){
		return Messages.get( this, name() + "." + page + ".title");
	}
	
	public String pageTitle( int pageIdx ){
		return pageTitle( pagesStates.keySet().toArray(new String[0])[pageIdx] );
	}
	
	public String pageBody( String page ){
		String body = Messages.get( this, name() + "." + page + ".body");
		if (this == ADVENTURERS_GUIDE) body = AffixHandbook.append(page, body);
		if (this == INTROS && "Halls".equals(page) && Dungeon.hero != null && Dungeon.huYinInHalls()) {
			body += "\n\n" + Messages.get(this, "intros.halls.hu_yin");
		}
		return body;
	}
	
	public String pageBody( int pageIdx ){
		return pageBody( pagesStates.keySet().toArray(new String[0])[pageIdx] );
	}

	public static final String GUIDE_INTRO          = "Intro";
	public static final String GUIDE_EXAMINING      = "Examining";
	public static final String GUIDE_SURPRISE_ATKS  = "Surprise_Attacks";
	public static final String GUIDE_IDING          = "Identifying";
	public static final String GUIDE_FOOD           = "Food";
	//模组新增：吸血与恢复（饥饿门槛 / 吸血疲劳 / 龙虾之王的法令）
	public static final String GUIDE_LIFESTEAL_RECOVERY = "Lifesteal_Recovery";
	public static final String GUIDE_ALCHEMY        = "Alchemy";
	public static final String GUIDE_GEMS           = "Gems";
	public static final String GUIDE_RECYCLING      = "Equipment_Recycling";
	public static final String GUIDE_DIEING         = "Dieing";

	public static final String GUIDE_SEARCHING      = "Searching";

	//模组新增：词条详解（武器/防具/法杖/神器/投掷物 5 页）与 BOSS 词条页
	public static final String GUIDE_WEAPON_AFFIX   = "Weapon_Affix";
	public static final String GUIDE_ARMOR_AFFIX    = "Armor_Affix";
	public static final String GUIDE_WAND_AFFIX     = "Wand_Affix";
	public static final String GUIDE_ARTIFACT_AFFIX = "Artifact_Affix";
	public static final String GUIDE_MISSILE_AFFIX  = "Missile_Affix";
	public static final String GUIDE_MOB_AFFIX      = "Mob_Affix";
	public static final String GUIDE_BOSS_AFFIX     = "Boss_Affix";

	//模组新增：带盾单位介绍（近战格挡 / 远程减免 / 碎盾 / 穿透与破盾）
	public static final String GUIDE_SHIELD_UNITS   = "Shield_Units";

	//模组新增：次级BOSS库房介绍（黑钥匙门 / 两种次级BOSS / 奖励与攻略）
	public static final String GUIDE_VAULT_GUARD    = "Vault_Guard";

	//模组新增：护符（局外货币）获取规则，只写通关类来源
	public static final String GUIDE_YENDOR_CHARM   = "Yendor_Charm";

	//模组新增：传说天赋介绍与机制（开局常驻可读）
	public static final String GUIDE_LEGEND_TALENTS = "Legend_Talents";

	//模组新增：围攻事件（破败城市9层支线）玩法说明 + 奖励与强化灵能弓
	public static final String GUIDE_SIEGE_EVENT     = "Siege_Event";
	public static final String GUIDE_SIEGE_REWARD    = "Siege_Reward";

	//模组新增：家园系统独立章节（总览/建筑/单位/药水配置/卷轴配置）
	public static final String GUIDE_HOME_INTRO      = "Home_Intro";
	public static final String GUIDE_HOME_BUILDINGS  = "Home_Buildings";
	public static final String GUIDE_HOME_UNITS      = "Home_Units";
	public static final String GUIDE_HOME_POTIONS    = "Home_Potions";
	public static final String GUIDE_HOME_SCROLLS    = "Home_Scrolls";

	//模组新增：宝可梦模式独立章节（玩法总览/捕获与养成/战斗与技能/开放地图/道具与装备/排行榜）
	public static final String GUIDE_POKEMON_INTRO    = "Pokemon_Intro";
	public static final String GUIDE_POKEMON_CAPTURE  = "Pokemon_Capture";
	public static final String GUIDE_POKEMON_BATTLE   = "Pokemon_Battle";
	public static final String GUIDE_POKEMON_MAP      = "Pokemon_Map";
	public static final String GUIDE_POKEMON_ITEMS    = "Pokemon_Items";
	public static final String GUIDE_POKEMON_RANKING  = "Pokemon_Ranking";

	public static final String KING_ATTRITION       = "attrition";

	//pages and default states
	static {
		boolean debug = DeviceCompat.isDebug();
		//hero gets these when guidebook is collected
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_INTRO,          debug ? READ : NOT_FOUND);
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_EXAMINING,      debug ? READ : NOT_FOUND);
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_SURPRISE_ATKS,  debug ? READ : NOT_FOUND);
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_IDING,          debug ? READ : NOT_FOUND);
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_FOOD,           debug ? READ : NOT_FOUND);
		//模组新增：吸血与恢复，与饥饿页相邻、开局常驻可读
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_LIFESTEAL_RECOVERY, READ);
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_ALCHEMY,        debug ? READ : NOT_FOUND);
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_DIEING,         debug ? READ : NOT_FOUND);
		//given in sewers
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_SEARCHING,      debug ? READ : NOT_FOUND);
		ADVENTURERS_GUIDE.pagesStates.put("Strength",           debug ? READ : NOT_FOUND);
		ADVENTURERS_GUIDE.pagesStates.put("Upgrades",           debug ? READ : NOT_FOUND);
		ADVENTURERS_GUIDE.pagesStates.put("Looting",            debug ? READ : NOT_FOUND);
		ADVENTURERS_GUIDE.pagesStates.put("Levelling",          debug ? READ : NOT_FOUND);
		ADVENTURERS_GUIDE.pagesStates.put("Positioning",        debug ? READ : NOT_FOUND);
		ADVENTURERS_GUIDE.pagesStates.put("Magic",              debug ? READ : NOT_FOUND);
		//元素之石（模组新增）：元素精灵专属指南页，选择该职业时自动获得并标记已读
		ADVENTURERS_GUIDE.pagesStates.put("Elemental_Stone",    debug ? READ : NOT_FOUND);
		ADVENTURERS_GUIDE.pagesStates.put("Elemental_Power",    debug ? READ : NOT_FOUND);

		//新增三主题（模组新增）：营地金币/特异强化石/装备合成升级，开局自带并已读
		ADVENTURERS_GUIDE.pagesStates.put("Camp_Gold",          READ);
		ADVENTURERS_GUIDE.pagesStates.put("Special_Stone",      READ);
		ADVENTURERS_GUIDE.pagesStates.put("Equipment_Upgrade",  READ);
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_RECYCLING,      READ);
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_GEMS,           READ);
		//模组新增：事件房与地块机制讲解，与上面三页一样常驻可读
		ADVENTURERS_GUIDE.pagesStates.put("Muscle_Guard",       READ);
		ADVENTURERS_GUIDE.pagesStates.put("Dirt_Mound",         READ);
		//模组新增：花园玩法、种子设定、传说天赋领悟，同样是常驻可读的一页
		ADVENTURERS_GUIDE.pagesStates.put("Garden_Intro",       READ);
		ADVENTURERS_GUIDE.pagesStates.put("Garden_Seeds",       READ);
		ADVENTURERS_GUIDE.pagesStates.put("Garden_Talents",     READ);
		//花园新内容（2026-10-08）：花园道具一览（肥料 / 露珠 / 浇水壶 / 升级套件 / 符咒等）
		ADVENTURERS_GUIDE.pagesStates.put("Garden_Items",       READ);
		//模组新增：传说天赋介绍与机制，开局常驻可读
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_LEGEND_TALENTS, READ);
		//模组新增：词条详解 5 页 + BOSS 词条页，开局常驻可读（词条挑战模式的规则说明）
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_WEAPON_AFFIX,   READ);
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_ARMOR_AFFIX,    READ);
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_WAND_AFFIX,     READ);
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_ARTIFACT_AFFIX, READ);
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_MISSILE_AFFIX,  READ);
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_MOB_AFFIX,      READ);
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_BOSS_AFFIX,     READ);
		//模组新增：带盾单位介绍，开局常驻可读（配图＝持盾监狱守卫）
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_SHIELD_UNITS,   READ);
		//模组新增：次级BOSS库房介绍，开局常驻可读（配图＝水晶宝箱）
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_VAULT_GUARD,    READ);
		//模组新增：护符获取规则（通关类来源），开局常驻可读（配图＝Yendor护符）
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_YENDOR_CHARM,   READ);
		//模组新增：围攻事件玩法 + 奖励说明，开局常驻可读（配图＝精灵首领 / 强化灵能弓）
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_SIEGE_EVENT,    READ);
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_SIEGE_REWARD,   READ);
		//模组新增：家园系统 5 页，开局常驻可读（总览/建筑/单位/药水配置/卷轴配置）
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_HOME_INTRO,      READ);
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_HOME_BUILDINGS,  READ);
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_HOME_UNITS,      READ);
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_HOME_POTIONS,    READ);
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_HOME_SCROLLS,    READ);
		//模组新增：宝可梦模式 6 页，开局常驻可读（配图＝精灵球系图标 / 指南针 / 排行榜）
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_POKEMON_INTRO,   READ);
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_POKEMON_CAPTURE, READ);
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_POKEMON_BATTLE,  READ);
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_POKEMON_MAP,     READ);
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_POKEMON_ITEMS,   READ);
		ADVENTURERS_GUIDE.pagesStates.put(GUIDE_POKEMON_RANKING, READ);

		//given in sewers
		ALCHEMY_GUIDE.pagesStates.put("Potions",                debug ? READ : NOT_FOUND);
		ALCHEMY_GUIDE.pagesStates.put("Stones",                 debug ? READ : NOT_FOUND);
		ALCHEMY_GUIDE.pagesStates.put("Energy_Food",            debug ? READ : NOT_FOUND);
		ALCHEMY_GUIDE.pagesStates.put("Exotic_Potions",         debug ? READ : NOT_FOUND);
		ALCHEMY_GUIDE.pagesStates.put("Exotic_Scrolls",         debug ? READ : NOT_FOUND);
		//given in prison
		ALCHEMY_GUIDE.pagesStates.put("Bombs",                  debug ? READ : NOT_FOUND);
		ALCHEMY_GUIDE.pagesStates.put("Weapons",                debug ? READ : NOT_FOUND);
		ALCHEMY_GUIDE.pagesStates.put("Brews_Elixirs",          debug ? READ : NOT_FOUND);
		ALCHEMY_GUIDE.pagesStates.put("Spells",                 debug ? READ : NOT_FOUND);
		//模组新增：武器合成（全部装备类炼金配方一览），开局常驻可读
		ALCHEMY_GUIDE.pagesStates.put("Weapon_Crafting",        READ);

		INTROS.pagesStates.put("Dungeon",                       READ);
		INTROS.pagesStates.put("Sewers",                        debug ? READ : NOT_FOUND);
		INTROS.pagesStates.put("Prison",                        debug ? READ : NOT_FOUND);
		INTROS.pagesStates.put("Caves",                         debug ? READ : NOT_FOUND);
		INTROS.pagesStates.put("City",                          debug ? READ : NOT_FOUND);
		INTROS.pagesStates.put("Halls",                         debug ? READ : NOT_FOUND);

		SEWERS_GUARD.pagesStates.put("new_position",            debug ? READ : NOT_FOUND);
		SEWERS_GUARD.pagesStates.put("dangerous",               debug ? READ : NOT_FOUND);
		SEWERS_GUARD.pagesStates.put("crabs",                   debug ? READ : NOT_FOUND);
		SEWERS_GUARD.pagesStates.put("guild",                   debug ? READ : NOT_FOUND);
		SEWERS_GUARD.pagesStates.put("lost",                    debug ? READ : NOT_FOUND);
		SEWERS_GUARD.pagesStates.put("not_worth",               debug ? READ : NOT_FOUND);

		PRISON_WARDEN.pagesStates.put("journal",                debug ? READ : NOT_FOUND);
		PRISON_WARDEN.pagesStates.put("recruits",               debug ? READ : NOT_FOUND);
		PRISON_WARDEN.pagesStates.put("mines",                  debug ? READ : NOT_FOUND);
		PRISON_WARDEN.pagesStates.put("rotberry",               debug ? READ : NOT_FOUND);
		PRISON_WARDEN.pagesStates.put("no_support",             debug ? READ : NOT_FOUND);
		PRISON_WARDEN.pagesStates.put("letter",                 debug ? READ : NOT_FOUND);

		CAVES_EXPLORER.pagesStates.put("expedition",            debug ? READ : NOT_FOUND);
		CAVES_EXPLORER.pagesStates.put("gold",                  debug ? READ : NOT_FOUND);
		CAVES_EXPLORER.pagesStates.put("troll",                 debug ? READ : NOT_FOUND);
		CAVES_EXPLORER.pagesStates.put("city",                  debug ? READ : NOT_FOUND);
		CAVES_EXPLORER.pagesStates.put("alive",                 debug ? READ : NOT_FOUND);
		CAVES_EXPLORER.pagesStates.put("report",                debug ? READ : NOT_FOUND);

		CITY_WARLOCK.pagesStates.put("old_king",                debug ? READ : NOT_FOUND);
		CITY_WARLOCK.pagesStates.put("resistance",              debug ? READ : NOT_FOUND);
		CITY_WARLOCK.pagesStates.put("failure",                 debug ? READ : NOT_FOUND);
		CITY_WARLOCK.pagesStates.put("more_powerful",           debug ? READ : NOT_FOUND);
		CITY_WARLOCK.pagesStates.put("new_power",               debug ? READ : NOT_FOUND);
		CITY_WARLOCK.pagesStates.put("seen_it",                 debug ? READ : NOT_FOUND);

		HALLS_KING.pagesStates.put("Rejection",                 debug ? READ : NOT_FOUND);
		HALLS_KING.pagesStates.put("amulet",                    debug ? READ : NOT_FOUND);
		HALLS_KING.pagesStates.put("ritual",                    debug ? READ : NOT_FOUND);
		HALLS_KING.pagesStates.put("new_king",                  debug ? READ : NOT_FOUND);
		HALLS_KING.pagesStates.put("thing",                     debug ? READ : NOT_FOUND);
		HALLS_KING.pagesStates.put(KING_ATTRITION,              debug ? NOT_FOUND : NOT_FOUND);

	}
	
	private static final String DOCUMENTS = "documents";
	
	public static void store( Bundle bundle ){
		
		Bundle docsBundle = new Bundle();
		
		for ( Document doc : values()){
			Bundle pagesBundle = new Bundle();
			boolean empty = true;
			for (String page : doc.pageNames()){
				if (doc.pagesStates.get(page) != NOT_FOUND){
					pagesBundle.put(page, doc.pagesStates.get(page));
					empty = false;
				}
			}
			if (!empty){
				docsBundle.put(doc.name(), pagesBundle);
			}
		}
		
		bundle.put( DOCUMENTS, docsBundle );
		
	}
	
	//*************************** 局外数据导入：取并集合并 ***************************

	/**
	 * 把外来 Bundle（别人导出的 journal.dat）里的文档进度并进本机，只增不减。
	 * 页面状态是单调递增的序号：NOT_FOUND(0) &lt; FOUND(1) &lt; READ(2)，
	 * 所以取较大值就是"取更靠后的进度"。
	 */
	public static void mergeGlobal( Bundle foreign ){

		if (foreign == null || !foreign.contains( DOCUMENTS )){
			return;
		}

		Bundle docsBundle = foreign.getBundle( DOCUMENTS );

		for (Document doc : values()){
			if (!docsBundle.contains( doc.name() )){
				continue;
			}

			Bundle pagesBundle = docsBundle.getBundle( doc.name() );

			for (String page : doc.pageNames()){
				if (!pagesBundle.contains( page )){
					continue;
				}

				Integer current = doc.pagesStates.get( page );
				if (current == null){
					continue;
				}

				int merged = Math.max( current, pagesBundle.getInt( page ) );
				if (merged != current){
					doc.pagesStates.put( page, merged );
					Journal.saveNeeded = true;
				}
			}
		}
	}

	public static void restore( Bundle bundle ){

		if (!bundle.contains( DOCUMENTS )){
			return;
		}
		
		Bundle docsBundle = bundle.getBundle( DOCUMENTS );
		
		for ( Document doc : values()){
			if (docsBundle.contains(doc.name())){
				Bundle pagesBundle = docsBundle.getBundle(doc.name());

				for (String page : doc.pageNames()) {
					if (pagesBundle.contains(page)) {
						doc.pagesStates.put(page, pagesBundle.getInt(page));
					}
				}
			}
		}
	}
	
}
