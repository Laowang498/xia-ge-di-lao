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

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalSpire;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Pylon;
import com.shatteredpixel.shatteredpixeldungeon.items.EnergyCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.CosmicCloak;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.IceArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.KnightPlateArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MagicPlateArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MartialRobe;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MedievalKnightArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PaladinArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.StarNightCloak;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.WaterFlowArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.NecromancerCrystalBall;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.ExoticPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.Ring;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Trinket;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfRegrowth;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfWarding;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkKnightSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DualHuaMoonBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DualMoonBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IncompleteTrident;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PoseidonTrident;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Flail;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GodKingSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IronShovel;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.IronTrident;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MalaySword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PirateScimitar;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scimitar;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SilverSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SmallSickle;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SpiritSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TuningFork;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.OneHandSickle;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MultiToothSickle;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ShadowSickle;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DiamondSickle;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.shatteredpixel.shatteredpixeldungeon.journal.GuideChapters;
import com.shatteredpixel.shatteredpixeldungeon.journal.Journal;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.journal.UnlockHints;
import com.shatteredpixel.shatteredpixeldungeon.home.HomePotionConfig;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeScrollConfig;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.HomePotionIcons;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.HomePotionVariant;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.HomeScrollVariant;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GuideScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.JournalScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SpriteFit;
import com.shatteredpixel.shatteredpixeldungeon.tiles.TerrainFeaturesTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.BadgesGrid;
import com.shatteredpixel.shatteredpixeldungeon.ui.BadgesList;
import com.shatteredpixel.shatteredpixeldungeon.ui.CustomNoteButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickRecipe;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollingGridPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollingListPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.input.KeyBindings;
import com.watabou.input.KeyEvent;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.Visual;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.RectF;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Collection;

public class WndJournal extends WndTabbed {
	
	public static final int WIDTH_P     = 126;
	public static final int HEIGHT_P    = 180;
	
	public static final int WIDTH_L     = 216;
	public static final int HEIGHT_L    = 130;
	
	private static final int ITEM_HEIGHT	= 18;
	
	private GuideTab guideTab;
	private AlchemyTab alchemyTab;
	private NotesTab notesTab;
	private CatalogTab catalogTab;
	private BadgesTab badgesTab;
	private LegendTab legendTab;
	
	public static int last_index = 0;

	private static WndJournal INSTANCE = null;
	
	public WndJournal(){

		if (INSTANCE != null){
			INSTANCE.hide();
		}
		
		int width = PixelScene.landscape() ? WIDTH_L : WIDTH_P;
		int height = PixelScene.landscape() ? HEIGHT_L : HEIGHT_P;
		
		resize(width, height);
		
		guideTab = new GuideTab();
		add(guideTab);
		guideTab.setRect(0, 0, width, height);
		guideTab.updateList();
		
		alchemyTab = new AlchemyTab();
		add(alchemyTab);
		alchemyTab.setRect(0, 0, width, height);
		
		notesTab = new NotesTab();
		add(notesTab);
		notesTab.setRect(0, 0, width, height);
		notesTab.updateList();
		
		catalogTab = new CatalogTab();
		add(catalogTab);
		catalogTab.setRect(0, 0, width, height);
		catalogTab.updateList();

		badgesTab = new BadgesTab();
		add(badgesTab);
		badgesTab.setRect(0, 0, width, height);
		badgesTab.updateList();
		
		legendTab = new LegendTab();
		add(legendTab);
		legendTab.setRect(0, 0, width, height);
		legendTab.updateList();
		
		Tab[] tabs = {
				new IconTab( Icons.JOURNAL.get() ) {
					protected void select( boolean value ) {
						super.select( value );
						notesTab.active = notesTab.visible = value;
						if (value) last_index = 0;
					}

					@Override
					protected String hoverText() {
						return Messages.get(notesTab, "title");
					}
				},
				new IconTab( new ItemSprite(ItemSpriteSheet.MASTERY, null) ) {
					protected void select( boolean value ) {
						super.select( value );
						guideTab.active = guideTab.visible = value;
						if (value) last_index = 1;
					}

					@Override
					protected String hoverText() {
						return Messages.get(guideTab, "title");
					}
				},
				new IconTab( Icons.ALCHEMY.get() ) {
					protected void select( boolean value ) {
						super.select( value );
						alchemyTab.active = alchemyTab.visible = value;
						if (value) last_index = 2;
					}

					@Override
					protected String hoverText() {
						return Messages.get(alchemyTab, "title");
					}
				},
				new IconTab( Icons.CATALOG.get() ) {
					protected void select( boolean value ) {
						super.select( value );
						catalogTab.active = catalogTab.visible = value;
						if (value) last_index = 3;
					}

					@Override
					protected String hoverText() {
						return Messages.get(catalogTab, "title");
					}
				},
				new IconTab( Icons.BADGES.get() ) {
					protected void select( boolean value ) {
						super.select( value );
						badgesTab.active = badgesTab.visible = value;
						if (value) last_index = 4;
					}

					@Override
					protected String hoverText() {
						return Messages.get(badgesTab, "title");
					}
				},
				new IconTab( Icons.TALENT.get() ) {
					protected void select( boolean value ) {
						super.select( value );
						legendTab.active = legendTab.visible = value;
						if (value) last_index = 5;
					}

					@Override
					protected String hoverText() {
						return Messages.get(legendTab, "title");
					}
				}
		};

		for (Tab tab : tabs) {
			add( tab );
		}
		
		layoutTabs();
		
		select(last_index);

		INSTANCE = this;
	}

	@Override
	public boolean onSignal(KeyEvent event) {
		if (event.pressed && KeyBindings.getActionForKey( event ) == SPDAction.JOURNAL) {
			onBackPressed();
			return true;
		} else {
			return super.onSignal(event);
		}
	}

	@Override
	public void offset(int xOffset, int yOffset) {
		super.offset(xOffset, yOffset);
		guideTab.layout();
		alchemyTab.layout();
		notesTab.layout();
		catalogTab.layout();
	}
	
	public static class GuideTab extends Component {

		private ScrollingListPane list;
		
		@Override
		protected void createChildren() {
			list = new ScrollingListPane();
			add( list );
		}
		
		@Override
		protected void layout() {
			super.layout();
			list.setRect( x, y, width, height);
		}
		
		public void updateList(){
			list.clear();

			//探险者手册改进（2026-11-21，默认勾选）：显示全屏指南入口与发现进度
			if (SPDSettings.guideRework()){
				list.addTitle(Document.ADVENTURERS_GUIDE.title());

				String entry = Messages.get( (Class<?>)null, "windows.wndguide.open" )
						+ "  " + GuideChapters.foundPages() + "/" + GuideChapters.totalPages();
				ScrollingListPane.ListItem guideEntry = new ScrollingListPane.ListItem(
						new ItemSprite(ItemSpriteSheet.MASTERY), null, entry ){
					@Override
					public boolean onClick(float x, float y) {
						if (inside( x, y )){
							GuideScene.returnScene =
									(ShatteredPixelDungeon.scene() instanceof GameScene)
											? GameScene.class : JournalScene.class;
							if (INSTANCE != null){
								INSTANCE.hide();
								INSTANCE = null;
							}
							ShatteredPixelDungeon.switchNoFade( GuideScene.class );
							return true;
						}
						return false;
					}
				};
				list.addItem(guideEntry);

				list.setRect( x, y, width, height );
				return;
			}

			list.addTitle(Document.ADVENTURERS_GUIDE.title());

			for (String page : Document.ADVENTURERS_GUIDE.pageNames()){
				boolean found = Document.ADVENTURERS_GUIDE.isPageFound(page);
				ScrollingListPane.ListItem item = new ScrollingListPane.ListItem(
						Document.ADVENTURERS_GUIDE.pageSprite(page),
						null,
						found ? Messages.titleCase(Document.ADVENTURERS_GUIDE.pageTitle(page)) : Messages.titleCase(Messages.get( this, "missing" ))
				){
					@Override
					public boolean onClick(float x, float y) {
						if (inside( x, y ) && found) {
							//BUG 修复（2026-11-12）：教程期从日志列表打开探险者手册页，关闭时同样触发
							//endIntro（此前只有 MenuPane 闪烁按钮路径会恢复教程期隐藏的 UI，列表路径
							//关闭后状态栏/工具栏永久不恢复）
							ShatteredPixelDungeon.scene().addToFront( new WndDocumentPage( Document.ADVENTURERS_GUIDE.pageSprite(page),
									Document.ADVENTURERS_GUIDE.pageTitle(page),
									Document.ADVENTURERS_GUIDE.pageBody(page),
									Document.ADVENTURERS_GUIDE,
									page ){
								@Override
								public void hide() {
									super.hide();
									if (SPDSettings.intro() && !Dungeon.introDone){
										GameScene.endIntro();
									}
								}
							});
							Document.ADVENTURERS_GUIDE.readPage(page);
							return true;
						} else {
							return false;
						}
					}
				};
				if (!found){
					item.hardlight(0x999999);
					item.hardlightIcon(0x999999);
				}
				list.addItem(item);
			}

			list.setRect(x, y, width, height);
	}

}

	public static class LegendTab extends Component {

		private ScrollingListPane list;

		@Override
		protected void createChildren() {
			list = new ScrollingListPane();
			add( list );
		}

		@Override
		protected void layout() {
			super.layout();
			list.setRect( x, y, width, height);
		}

		//展示玩家已选择的传说天赋（含图标/标题，点击查看完整描述）
		public void updateList(){
			list.clear();

			int chosen = Dungeon.chosenLegendTalents.size();
			list.addTitle(Messages.get(this, "title") + " (" + chosen + ")");

			//档位提示：第2层可选 / 第7层第二次 / 第16层第三次（仅简单说明）
			ScrollingListPane.ListItem hint = new ScrollingListPane.ListItem(
					null, Messages.get(this, "hint"));
			list.addItem(hint);

			if (chosen == 0){
				ScrollingListPane.ListItem empty = new ScrollingListPane.ListItem(
						null, Messages.get(this, "empty"));
				list.addItem(empty);
			} else {
				for (String talentName : Dungeon.chosenLegendTalents){
					final LegendTalent t = LegendTalent.byName( talentName );
					if (t == null) continue;
					//天赋图标是1920px高清图，必须缩放到16px再显示，否则会撑破列表布局
					//图还没画的那批天赋退回通用图标，new Image(不存在的路径) 会抛异常
					Image listIcon = t.hasArt() ? new Image(t.image()) : Icons.TALENT.get();
					listIcon.scale.set(16 / listIcon.width());
					ScrollingListPane.ListItem item = new ScrollingListPane.ListItem(
							listIcon, null, LegendTalentFuncs.displayTitle( t )){
						@Override
						public boolean onClick(float x, float y) {
							if (inside(x, y)) {
								//混沌召唤：点击条目即质变（玩家口径 2026-10-11：点中即生效、没有按钮）。
								//旧档遗留的混沌召唤会出现在这里，点一下就换成 2 个随机质变天赋。
								if (t == LegendTalent.CHAOS_SUMMON) {
									com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.mutateChaosSummon();
									//延后一帧刷新列表：本条目正在派发点击事件，立刻重建有迭代风险
									com.watabou.noosa.Game.runOnRenderThread(new com.watabou.utils.Callback() {
										@Override
										public void call() {
											updateList();
										}
									});
									return true;
								}
								//详情窗口同样需要缩放，否则IconTitle图标过大导致窗口撑爆、文字不可见
								Image detailIcon = t.hasArt() ? new Image(t.image()) : Icons.TALENT.get();
								detailIcon.scale.set(16 / detailIcon.width());
								GameScene.show(new WndJournalItem(detailIcon, LegendTalentFuncs.displayTitle( t ), LegendTalentFuncs.displayDesc( t )));
								return true;
							}
							return false;
						}
					};
					list.addItem(item);
				}
			}

			//家园配置的新药水/卷轴：只显示替换过原版默认值的条目
			addConfiguredHomeItems();

			list.setRect(x, y, width, height);
		}

		//未鉴定时随机的药水瓶/卷轴图标（与游戏内未鉴定外观同源，按条目去重）
		private static final int[] RANDOM_POTION_ICONS = {
				ItemSpriteSheet.POTION_CRIMSON, ItemSpriteSheet.POTION_AMBER,
				ItemSpriteSheet.POTION_GOLDEN, ItemSpriteSheet.POTION_JADE,
				ItemSpriteSheet.POTION_TURQUOISE, ItemSpriteSheet.POTION_AZURE,
				ItemSpriteSheet.POTION_INDIGO, ItemSpriteSheet.POTION_MAGENTA,
				ItemSpriteSheet.POTION_BISTRE, ItemSpriteSheet.POTION_CHARCOAL,
				ItemSpriteSheet.POTION_SILVER, ItemSpriteSheet.POTION_IVORY
		};

		private static final int[] RANDOM_SCROLL_ICONS = {
				ItemSpriteSheet.SCROLL_KAUNAN, ItemSpriteSheet.SCROLL_SOWILO,
				ItemSpriteSheet.SCROLL_LAGUZ, ItemSpriteSheet.SCROLL_YNGVI,
				ItemSpriteSheet.SCROLL_GYFU, ItemSpriteSheet.SCROLL_RAIDO,
				ItemSpriteSheet.SCROLL_ISAZ, ItemSpriteSheet.SCROLL_MANNAZ,
				ItemSpriteSheet.SCROLL_NAUDIZ, ItemSpriteSheet.SCROLL_BERKANAN,
				ItemSpriteSheet.SCROLL_ODAL, ItemSpriteSheet.SCROLL_TIWAZ
		};

		/** 已配置的家园药水/卷轴分栏；全部为默认配置时不显示。 */
		private void addConfiguredHomeItems(){
			ArrayList<Class<?>> potions = new ArrayList<>( HomePotionConfig.configuredVariants() );
			ArrayList<Class<?>> scrolls = new ArrayList<>( HomeScrollConfig.configuredVariants() );
			int total = potions.size() + scrolls.size();
			if (total <= 0) return;

			list.addTitle( Messages.get( this, "home_header", total ) );

			boolean[] potionUsed = new boolean[RANDOM_POTION_ICONS.length];
			for (Class<?> cls : potions){
				list.addItem( new ScrollingListPane.ListItem(
						homeItemIcon( cls, true, potionUsed ), Messages.get( cls, "name" ) ) );
			}

			boolean[] scrollUsed = new boolean[RANDOM_SCROLL_ICONS.length];
			for (Class<?> cls : scrolls){
				list.addItem( new ScrollingListPane.ListItem(
						homeItemIcon( cls, false, scrollUsed ), Messages.get( cls, "name" ) ) );
			}
		}

		/**
		 * 家园物品图标：图鉴已收录 → 该物品的正式图标；未收录 → 不重复的随机外观。
		 * 随机外观按类名哈希选起点、线性探测取空位，保证同一配置下每次打开颜色一致。
		 */
		private Image homeItemIcon( Class<?> cls, boolean potion, boolean[] used ){

			if (Catalog.isSeen( cls )){
				Image icon = new Image( Assets.Sprites.ITEMS );
				if (potion){
					icon.frame( ItemSpriteSheet.film.get( HomePotionIcons.display( cls ) ) );
				} else {
					//卷轴走配置面板的固定符文映射，避免随机外观/8x8 角标错图
					icon.frame( ItemSpriteSheet.film.get( HomeScrollConfig.icon( cls ) ) );
				}
				return icon;
			}

			int[] palette = potion ? RANDOM_POTION_ICONS : RANDOM_SCROLL_ICONS;
			int start = Math.floorMod( cls.getSimpleName().hashCode(), palette.length );
			int pick = start;
			for (int i = 0; i < palette.length; i++){
				int idx = (start + i) % palette.length;
				if (!used[idx]){
					used[idx] = true;
					pick = idx;
					break;
				}
			}
			Image icon = new Image( Assets.Sprites.ITEMS );
			icon.frame( ItemSpriteSheet.film.get( palette[pick] ) );
			return icon;
		}

	}
	public static class AlchemyTab extends Component {
		
		private RedButton[] pageButtons;
		private static final int NUM_BUTTONS = 10;

		private static final int[] sprites = {
				ItemSpriteSheet.SEED_HOLDER,
				ItemSpriteSheet.STONE_HOLDER,
				ItemSpriteSheet.FOOD_HOLDER,
				ItemSpriteSheet.POTION_HOLDER,
				ItemSpriteSheet.SCROLL_HOLDER,
				ItemSpriteSheet.BOMB_HOLDER,
				ItemSpriteSheet.MISSILE_HOLDER,
				ItemSpriteSheet.ELIXIR_HOLDER,
				ItemSpriteSheet.SPELL_HOLDER,
				ItemSpriteSheet.WEAPON_HOLDER    //模组新增：武器合成
		};
		
		public static int currentPageIdx   = 0;
		
		private IconTitle title;
		private RenderedTextBlock body;
		
		private ScrollPane list;
		private ArrayList<QuickRecipe> recipes = new ArrayList<>();
		
		@Override
		protected void createChildren() {
			pageButtons = new RedButton[NUM_BUTTONS];
			for (int i = 0; i < NUM_BUTTONS; i++){
				final int idx = i;
				pageButtons[i] = new RedButton( "" ){
					@Override
					protected void onClick() {
						currentPageIdx = idx;
						updateList();
					}
				};
				if (Document.ALCHEMY_GUIDE.isPageFound(i)) {
					pageButtons[i].icon(new ItemSprite(sprites[i], null));
				} else {
					pageButtons[i].icon(new ItemSprite(ItemSpriteSheet.SOMETHING, null));
					pageButtons[i].enable(false);
				}
				add( pageButtons[i] );
			}
			
			title = new IconTitle();
			title.icon( new ItemSprite(ItemSpriteSheet.ALCH_PAGE));
			title.visible = false;

			body = PixelScene.renderTextBlock(6);
			
			list = new ScrollPane(new Component());
			add(list);
		}
		
		@Override
		protected void layout() {
			super.layout();
			
			if (width() >= 180){
				float buttonWidth = width()/pageButtons.length;
				for (int i = 0; i < NUM_BUTTONS; i++) {
					pageButtons[i].setRect(x + i*buttonWidth, y, buttonWidth, ITEM_HEIGHT);
					PixelScene.align(pageButtons[i]);
				}
			} else {
				//for first row
				float buttonWidth = width()/5;
				float y = 0;
				float x = 0;
				for (int i = 0; i < NUM_BUTTONS; i++) {
					pageButtons[i].setRect(this.x + x, this.y + y, buttonWidth, ITEM_HEIGHT);
					PixelScene.align(pageButtons[i]);
					x += buttonWidth;
					if (i == 4){
						y += ITEM_HEIGHT;
						x = 0;
						//模组新增第10页后，两行都是 5 个按钮
						buttonWidth = width()/5;
					}
				}
			}
			
			list.setRect(x, pageButtons[NUM_BUTTONS-1].bottom() + 1, width,
					height - pageButtons[NUM_BUTTONS-1].bottom() + y - 1);
			
			updateList();
		}
		
		public void updateList() {

			if (currentPageIdx != -1 && !Document.ALCHEMY_GUIDE.isPageFound(currentPageIdx)){
				currentPageIdx = -1;
			}

			for (int i = 0; i < NUM_BUTTONS; i++) {
				if (i == currentPageIdx) {
					pageButtons[i].icon().color(TITLE_COLOR);
				} else {
					pageButtons[i].icon().resetColor();
				}
			}
			
			if (currentPageIdx == -1){
				return;
			}
			
			for (QuickRecipe r : recipes){
				if (r != null) {
					r.killAndErase();
					r.destroy();
				}
			}
			recipes.clear();
			
			Component content = list.content();
			
			content.clear();
			
			title.visible = true;
			title.label(Document.ALCHEMY_GUIDE.pageTitle(currentPageIdx));
			title.setRect(0, 0, width(), 10);
			content.add(title);
			
			body.maxWidth((int)width());
			body.text(Document.ALCHEMY_GUIDE.pageBody(currentPageIdx));
			body.setPos(0, title.bottom());
			content.add(body);

			Document.ALCHEMY_GUIDE.readPage(currentPageIdx);
			
			ArrayList<QuickRecipe> toAdd = QuickRecipe.getRecipes(currentPageIdx);
			
			float left;
			float top = body.bottom()+2;
			int w;
			ArrayList<QuickRecipe> toAddThisRow = new ArrayList<>();
			while (!toAdd.isEmpty()){
				if (toAdd.get(0) == null){
					toAdd.remove(0);
					top += 6;
				}
				
				w = 0;
				while(!toAdd.isEmpty() && toAdd.get(0) != null
						&& w + toAdd.get(0).width() <= width()){
					toAddThisRow.add(toAdd.remove(0));
					w += toAddThisRow.get(0).width();
				}
				
				float spacing = (width() - w)/(toAddThisRow.size() + 1);
				left = spacing;
				while (!toAddThisRow.isEmpty()){
					QuickRecipe r = toAddThisRow.remove(0);
					r.setPos(left, top);
					left += r.width() + spacing;
					if (!toAddThisRow.isEmpty()) {
						ColorBlock spacer = new ColorBlock(1, 16, 0xFF222222);
						spacer.y = top;
						spacer.x = left - spacing / 2 - 0.5f;
						PixelScene.align(spacer);
						content.add(spacer);
					}
					recipes.add(r);
					content.add(r);
				}
				
				if (!toAdd.isEmpty() && toAdd.get(0) == null){
					toAdd.remove(0);
				}
				
				if (!toAdd.isEmpty() && toAdd.get(0) != null) {
					ColorBlock spacer = new ColorBlock(width(), 1, 0xFF222222);
					spacer.y = top + 16;
					spacer.x = 0;
					content.add(spacer);
				}
				top += 17;
				toAddThisRow.clear();
			}
			top -= 1;
			content.setSize(width(), top);
			list.setSize(list.width(), list.height());
			list.scrollTo(0, 0);
		}
	}
	
	private static class NotesTab extends Component {
		
		private ScrollingGridPane grid;
		private CustomNoteButton custom;
		
		@Override
		protected void createChildren() {
			grid = new ScrollingGridPane();
			add(grid);
		}
		
		@Override
		protected void layout() {
			super.layout();
			grid.setRect( x, y, width, height);
		}
		
		private void updateList(){

			grid.addHeader("_" + Messages.get(this, "title") + "_", 9, true);

			grid.addHeader(Messages.get(this, "desc"), 6, true);

			ArrayList<Notes.CustomRecord> customRecs = Notes.getRecords(Notes.CustomRecord.class);

			if (!customRecs.isEmpty()){
				grid.addHeader("_" + Messages.get(this, "custom_notes") + "_ (" + customRecs.size() + "/" + Notes.customRecordLimit() + ")");

				for (Notes.CustomRecord rec : customRecs){
					ScrollingGridPane.GridItem gridItem = new ScrollingGridPane.GridItem(rec.icon()){
						@Override
						public boolean onClick(float x, float y) {
							if (inside(x, y)) {
								GameScene.show(new CustomNoteButton.CustomNoteWindow(rec, WndJournal.INSTANCE));
								return true;
							} else {
								return false;
							}
						}
					};

					Visual secondIcon = rec.secondIcon();
					if (secondIcon != null){
						gridItem.addSecondIcon( secondIcon );
					}

					grid.addItem(gridItem);
				}
			}

			for (int i = Statistics.deepestFloor; i > 0; i--){

				ArrayList<Notes.Record> recs = Notes.getRecords(i);

				if (i == Dungeon.depth) {
					grid.addHeader("_" + Messages.get(this, "floor_header", i) + "_");
				} else {
					grid.addHeader(Messages.get(this, "floor_header", i));
				}
				for( Notes.Record rec : recs){

					ScrollingGridPane.GridItem gridItem = new ScrollingGridPane.GridItem(rec.icon()){
						@Override
						public boolean onClick(float x, float y) {
							if (inside(x, y)) {
								GameScene.show(new WndJournalItem(rec.icon(),
										Messages.titleCase(rec.title()),
										rec.desc()));
								return true;
							} else {
								return false;
							}
						}
					};

					Visual secondIcon = rec.secondIcon();
					if (secondIcon != null){
						gridItem.addSecondIcon( secondIcon );
					}

					grid.addItem(gridItem);
				}
			}

			custom = new CustomNoteButton();
			grid.content().add(custom);
			custom.setPos(width-custom.width()-1, 0);

			grid.setRect(x, y, width, height);

		}
		
	}
	
	public static class CatalogTab extends Component{
		
		private RedButton[] itemButtons;
		private static final int NUM_BUTTONS = 5;

		public static int currentItemIdx   = 0;
		private static float[] scrollPositions = new float[NUM_BUTTONS];

		//图鉴彩蛋：连续点击图鉴标题文字 10 次解锁全部图鉴
		private int secretClicks = 0;
		private static boolean unlockedAll = false;
		
		//sprite locations
		private static final int EQUIP_IDX = 0;
		private static final int CONSUM_IDX = 1;
		private static final int BESTIARY_IDX = 2;
		private static final int LORE_IDX = 3;
		private static final int LEGEND_IDX = 4;

		private GridPane grid;
		//第 5 页「传说天赋」：文字 + 描述的滚动列表（不带图标）
		private LegendPane legendPane;
		private Component legendContent;
		
		@Override
		protected void createChildren() {
			itemButtons = new RedButton[NUM_BUTTONS];
			for (int i = 0; i < NUM_BUTTONS; i++){
				final int idx = i;
				itemButtons[i] = new RedButton( "" ){
					@Override
					protected void onClick() {
						currentItemIdx = idx;
						updateList();
					}
				};
				add( itemButtons[i] );
			}
			itemButtons[EQUIP_IDX].icon(new ItemSprite(ItemSpriteSheet.WEAPON_HOLDER));
			itemButtons[CONSUM_IDX].icon(new ItemSprite(ItemSpriteSheet.POTION_HOLDER));
			itemButtons[BESTIARY_IDX].icon(new ItemSprite(ItemSpriteSheet.MOB_HOLDER));
			itemButtons[LORE_IDX].icon(new ItemSprite(ItemSpriteSheet.DOCUMENT_HOLDER));
			itemButtons[LEGEND_IDX].icon( Icons.TALENT.get() );

			grid = new GridPane();
			add( grid );

			legendContent = new Component();
			legendPane = new LegendPane( legendContent );
			legendPane.visible = legendPane.active = false;
			add( legendPane );
		}
		
		@Override
		protected void layout() {
			super.layout();
			
			int perRow = NUM_BUTTONS;
			float buttonWidth = width()/perRow;
			
			for (int i = 0; i < NUM_BUTTONS; i++) {
				itemButtons[i].setRect(x +(i%perRow) * (buttonWidth),
						y + (i/perRow) * (ITEM_HEIGHT ),
						buttonWidth, ITEM_HEIGHT);
				PixelScene.align(itemButtons[i]);
			}
			
			float paneY = itemButtons[NUM_BUTTONS-1].bottom() + 1;
			float paneH = height - itemButtons[NUM_BUTTONS-1].height() - 1;
			grid.setRect(x, paneY, width, paneH);
			legendPane.setRect(x, paneY, width, paneH);
		}
		
		public void updateList() {

			//按钮高亮
			for (int i = 0; i < NUM_BUTTONS; i++){
				if (i == currentItemIdx){
					itemButtons[i].icon().color(TITLE_COLOR);
				} else {
					itemButtons[i].icon().resetColor();
				}
			}

			float paneY = itemButtons[NUM_BUTTONS-1].bottom() + 1;
			float paneH = height - itemButtons[NUM_BUTTONS-1].height() - 1;

			//第 5 页「传说天赋」：文字列表走单独一套滚动面板，与前 4 页的图标网格互斥显示
			if (currentItemIdx == LEGEND_IDX){
				grid.enabled( false );
				legendPane.enabled( true );
				buildLegendList( paneY, paneH );
				return;
			}

			grid.enabled( true );
			legendPane.enabled( false );

			grid.clear();

			if (unlockedAll){
				grid.addHeader("_" + Messages.get(this, "all_unlocked") + "_", 9, true);
			}

			if (currentItemIdx == EQUIP_IDX) {
				int totalItems = 0;
				int totalSeen = 0;
				for (Catalog catalog : Catalog.equipmentCatalogs){
					totalItems += catalog.totalItems();
					totalSeen += catalog.totalSeen();
				}
				addCatalogTitle(Messages.get(this, "title_equipment") + " (" + totalSeen + "/" + totalItems + ")");

				for (Catalog catalog : Catalog.equipmentCatalogs){
					grid.addHeader("_" + Messages.titleCase(catalog.title()) + "_ (" + catalog.totalSeen() + "/" + catalog.totalItems() + "):");
					addGridItems(grid, catalog.items());
				}

			} else if (currentItemIdx == CONSUM_IDX){
				int totalItems = 0;
				int totalSeen = 0;
				for (Catalog catalog : Catalog.consumableCatalogs){
					totalItems += catalog.totalItems();
					totalSeen += catalog.totalSeen();
				}
				addCatalogTitle(Messages.get(this, "title_consumables") + " (" + totalSeen + "/" + totalItems + ")");

				for (Catalog catalog : Catalog.consumableCatalogs){
					grid.addHeader("_" + Messages.titleCase(catalog.title()) + "_ (" + catalog.totalSeen() + "/" + catalog.totalItems() + "):");
					addGridItems(grid, catalog.items());
				}

			} else if (currentItemIdx == BESTIARY_IDX){
				int totalItems = 0;
				int totalSeen = 0;
				for (Bestiary bestiary : Bestiary.values()){
					totalItems += bestiary.totalEntities();
					totalSeen += bestiary.totalSeen();
				}
				addCatalogTitle(Messages.get(this, "title_bestiary") + " (" + totalSeen + "/" + totalItems + ")");

				for (Bestiary bestiary : Bestiary.values()){
					grid.addHeader("_" + Messages.titleCase(bestiary.title()) + "_ (" + bestiary.totalSeen() + "/" + bestiary.totalEntities() + "):");
					addGridEntities(grid, bestiary.entities());
				}

			} else {
				int totalItems = 0;
				int totalSeen = 0;
				for (Document doc : Document.values()){
					if (!doc.isLoreDoc()){
						continue;
					}
					for (String page : doc.pageNames()){
						totalItems++;
						if (doc.isPageFound(page)){
							totalSeen++;
						}
					}
				}
				addCatalogTitle(Messages.get(this, "title_lore") + " (" + totalSeen + "/" + totalItems + ")");

				for (Document doc : Document.values()){
					if (!doc.isLoreDoc()){
						continue;
					}

					for (String page : doc.pageNames()){
						totalItems++;
						if (doc.isPageFound(page)){
							totalSeen++;
						}
					}
				}
				for (Document doc : Document.values()){
					if (!doc.isLoreDoc()){
						continue;
					}
					totalItems = totalSeen = 0;
					for (String page : doc.pageNames()){
						totalItems++;
						if (doc.isPageFound(page)){
							totalSeen++;
						}
					}
					if (!doc.anyPagesFound()){
						grid.addHeader("_???_ (" + totalSeen + "/" + totalItems + "):");
					} else {
						grid.addHeader("_" + Messages.titleCase(doc.title()) + "_ (" + totalSeen + "/" + totalItems + "):");
					}
					addGridDocuments(grid, doc);
				}
			}

			//注意：必须等内容全部加完再 setRect —— ScrollPane 的 setRect 才会触发网格排版，
			//提前调用会让所有条目停在校验原点(0,0)重叠（曾出现的回归）
			grid.setRect( x, paneY, width, paneH );
			grid.scrollTo(0, scrollPositions[currentItemIdx]);
		}

		/**
		 * 第 5 页「传说天赋」：可上下滑动、逐条列出全部**非花园**传说天赋。
		 * 行内只放文字（名称 + 描述），有出现条件的再跟一行红字；不带图标。
		 */
		private void buildLegendList( float paneY, float paneH ){

			legendContent.clear();

			//右侧给滚动条留位
			float textW = Math.max( 20, width - 5 );

			ArrayList<LegendTalent> talents = new ArrayList<>();
			for (LegendTalent t : LegendTalent.values()){
				if (!t.requiresGardenUnlock()){
					talents.add( t );
				}
			}

			RenderedTextBlock header = PixelScene.renderTextBlock( 9 );
			header.hardlight( Window.TITLE_COLOR );
			header.text( Messages.get(this, "legend_header", talents.size()), (int)textW );
			header.setPos( 2, 0 );
			legendContent.add( header );

			float ty = header.height() + 4;
			for (LegendTalent t : talents){
				Component row = legendRow( t, textW );
				row.setPos( 0, ty );
				legendContent.add( row );
				ty += row.height() + 2;
			}

			legendContent.setSize( width, Math.max( 1f, ty ) );

			legendPane.setRect( x, paneY, width, paneH );
			legendPane.scrollTo( 0, scrollPositions[LEGEND_IDX] );
		}

		/**
		 * 一行：名称 + 描述（+ 条件红字）。
		 * 不带图标：天赋大图是 1920² 量级，一屏十几张会爆显存（同花园天赋清单口径）。
		 * 必须自己覆写 layout()：noosa 没有父子坐标偏移，子项位置得按 this.y 自己重排。
		 */
		private Component legendRow( LegendTalent t, float rowW ){

			final float gap = 3f;
			final float textW = rowW - gap * 2f;

			final RenderedTextBlock name = PixelScene.renderTextBlock( 7 );
			name.hardlight( t.rarity() == LegendTalent.Rarity.RARE ? 0xFFA030 : 0xFFFFFF );
			name.text( t.title(), (int)textW );

			final RenderedTextBlock desc = PixelScene.renderTextBlock( 5 );
			desc.hardlight( 0xBBBBBB );
			desc.text( t.desc(), (int)textW );

			String restrict = t.restrictionText();
			final RenderedTextBlock cond;
			if (restrict == null){
				cond = null;
			} else {
				cond = PixelScene.renderTextBlock( 5 );
				//红字：LOCK_COLOR 必须是 6 位色，传 0xFFFF0000 会被渲染成黑色（已记录的坑）
				cond.hardlight( WndTitledMessage.LOCK_COLOR );
				cond.text( restrict, (int)textW );
			}

			final float h = name.height() + 3 + desc.height()
					+ (cond != null ? 3 + cond.height() : 0) + gap;

			Component row = new Component(){
				@Override
				protected void layout(){
					float yPos = y;
					name.setPos( gap, yPos );
					yPos += name.height() + 3;
					desc.setPos( gap, yPos );
					yPos += desc.height();
					if (cond != null){
						yPos += 3;
						cond.setPos( gap, yPos );
					}
				}
			};
			row.setSize( rowW, h );
			row.add( name );
			row.add( desc );
			if (cond != null){
				row.add( cond );
			}
			return row;
		}

		/** 前 4 页的图标网格：切页时连同输入控制器一起启停，隐藏页不再抢手势。 */
		private static class GridPane extends ScrollingGridPane {
			@Override
			public synchronized void update(){
				super.update();
				//在「传说天赋」页时本面板已停用，别用它的滚动位置覆盖那一页的记忆
				if (currentItemIdx < LEGEND_IDX){
					scrollPositions[currentItemIdx] = content.camera.scroll.y;
				}
			}
			void enabled( boolean on ){
				active = visible = on;
				controller.active = controller.visible = on;
			}
		}

		/** 第 5 页「传说天赋」的文字滚动列表（内容由 buildLegendList 逐次重建）。 */
		private static class LegendPane extends ScrollPane {
			LegendPane( Component content ){
				super( content );
			}
			@Override
			public synchronized void update(){
				super.update();
				if (currentItemIdx == LEGEND_IDX){
					scrollPositions[LEGEND_IDX] = content.camera.scroll.y;
				}
			}
			void enabled( boolean on ){
				active = visible = on;
				controller.active = controller.visible = on;
			}
		}

		//图鉴彩蛋：标题文字可点击，连续点击 10 次解锁全部图鉴
		private void addCatalogTitle(String title){
			grid.addHeader("_" + title + "_", 9, true, this::onCatalogTitleClicked);
		}

		private void onCatalogTitleClicked(){
			secretClicks++;
			GLog.p("图鉴彩蛋点击计数: " + secretClicks + "/10"); //诊断日志
			if (secretClicks >= 10){
				secretClicks = 0;
				Catalog.unlockAll();
				Bestiary.unlockAll();
				for (Document doc : Document.values()){
					if (doc.isLoreDoc()){
						for (String page : doc.pageNames()){
							doc.findPage(page);
						}
					}
				}
				unlockedAll = true;
				Journal.saveGlobal();
				GLog.p(Messages.get(this, "catalog_unlocked_log"));
				updateList();
			}
		}

	}

	/**
	 * 图鉴专用：返回该武器下一进阶形态的展示实例；不可进阶或非武器返回 null。
	 * 武器分支与 UpgradeKit.canUpgrade 保持一致，仅用于图鉴展示，实际进阶逻辑仍在 UpgradeKit。
	 */
	static Item nextUpgrade(Item item) {
		if (item == null) return null;

		//金化形态：克隆后标记 golden/upgraded，并换成进阶图标
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SerpentSpear
				&& !((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SerpentSpear) item).isGolden()) {
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SerpentSpear next =
					new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SerpentSpear();
			next.gild();
			return next;
		}
		if (item instanceof SilverSpear && !((SilverSpear) item).golden) {
			SilverSpear next = new SilverSpear();
			next.golden = true;
			next.image = ItemSpriteSheet.GOLD_SPEAR;
			return next;
		}
		if (item instanceof IronShovel && !((IronShovel) item).golden) {
			IronShovel next = new IronShovel();
			next.golden = true;
			next.image = ItemSpriteSheet.GOLDEN_SHOVEL;
			return next;
		}
		if (item instanceof Flail && !((Flail) item).golden) {
			Flail next = new Flail();
			next.golden = true;
			next.image = ItemSpriteSheet.GOLD_FLAIL;
			return next;
		}
		if (item instanceof Scimitar && !((Scimitar) item).golden) {
			Scimitar next = new Scimitar();
			next.golden = true;
			next.image = ItemSpriteSheet.GOLD_SCIMITAR;
			return next;
		}
		if (item instanceof IronTrident && !((IronTrident) item).golden) {
			IronTrident next = new IronTrident();
			next.golden = true;
			next.image = ItemSpriteSheet.GOLD_TRIDENT;
			return next;
		}
		if (item instanceof PirateScimitar && !((PirateScimitar) item).golden) {
			PirateScimitar next = new PirateScimitar();
			next.golden = true;
			next.image = ItemSpriteSheet.GOLD_PIRATE_SCIMITAR;
			return next;
		}
		if (item instanceof SmallSickle && !((SmallSickle) item).golden) {
			SmallSickle next = new SmallSickle();
			next.golden = true;
			next.image = ItemSpriteSheet.GOLD_SMALL_SICKLE;
			return next;
		}
		if (item instanceof MalaySword && !((MalaySword) item).golden) {
			MalaySword next = new MalaySword();
			next.golden = true;
			next.image = ItemSpriteSheet.GOLD_MALAY_SWORD;
			return next;
		}
		if (item instanceof SpiritSpear && !((SpiritSpear) item).upgraded) {
			SpiritSpear next = new SpiritSpear();
			next.upgraded = true;
			next.image = ItemSpriteSheet.TREE_SPEAR;
			return next;
		}

		//==== 护甲进阶路线（2026-11-14 补齐：与 UpgradeKit.canUpgrade 对齐） ====
		//金形态护甲：克隆后标记 golden 并换成金图标
		if (item instanceof KnightPlateArmor && !((KnightPlateArmor) item).golden) {
			KnightPlateArmor next = new KnightPlateArmor();
			next.golden = true;
			next.image = ItemSpriteSheet.GOLD_KNIGHT_PLATE;
			return next;
		}
		if (item instanceof MagicPlateArmor && !((MagicPlateArmor) item).golden) {
			MagicPlateArmor next = new MagicPlateArmor();
			next.golden = true;
			next.image = ItemSpriteSheet.GOLD_MAGIC_PLATE;
			return next;
		}
		//星夜斗篷 → 宇宙斗篷
		if (item instanceof StarNightCloak) {
			return new CosmicCloak();
		}
		//中世纪骑士铠甲 → 圣骑士铠甲（实机牧师限定；图鉴按进阶路线展示，不做职业门控）
		if (item instanceof MedievalKnightArmor) {
			return new PaladinArmor();
		}
		//水流护甲 → 寒冰护甲（升级套件 或 冰场特殊转化，特殊说明见 specialUpgradeNote）
		if (item instanceof WaterFlowArmor) {
			return new IceArmor();
		}

		//不完整的海神三叉戟 → 海神三叉戟（套件充能后投掷进电场完成升阶仪式）
		if (item instanceof IncompleteTrident && !((IncompleteTrident) item).primed) {
			return new PoseidonTrident();
		}

		//收割镰刀系（2026-11-03）：单手镰刀 → 多齿镰刀
		if (item instanceof OneHandSickle){
			return new MultiToothSickle();
		}

		//多形态武器：克隆后升一阶
		if (item instanceof TuningFork && ((TuningFork) item).form < TuningFork.MAX_FORM) {
			TuningFork next = new TuningFork();
			next.form = ((TuningFork) item).form + 1;
			next.syncForm();
			return next;
		}
		if (item instanceof GodKingSword && ((GodKingSword) item).form < GodKingSword.MAX_FORM) {
			GodKingSword next = new GodKingSword();
			next.form = ((GodKingSword) item).form + 1;
			next.syncForm();
			return next;
		}
		if (item instanceof DarkKnightSword && ((DarkKnightSword) item).form < DarkKnightSword.MAX_FORM) {
			DarkKnightSword next = new DarkKnightSword();
			next.form = ((DarkKnightSword) item).form + 1;
			next.syncForm();
			return next;
		}
		//神圣之剑：升级套件仅支持一阶 → 二阶（更高阶走游戏内进化）
		if (item instanceof HolySword && ((HolySword) item).form == 1) {
			HolySword next = new HolySword();
			next.form = 2;
			next.syncForm();
			return next;
		}
		//双月刃 → 双华月刃（须先在营地商人处解锁）
		if (item instanceof DualMoonBlade && !(item instanceof DualHuaMoonBlade)
				&& com.shatteredpixel.shatteredpixeldungeon.camp.CampMerchant.isUnlocked(DualHuaMoonBlade.class)) {
			return new DualHuaMoonBlade();
		}

		return null;
	}

	/**
	 * 图鉴「!」入口的多分支版本：多齿镰刀可进化为暗影镰刀 / 钻石镰刀两种；
	 * 其余武器沿用 {@link #nextUpgrade(Item)} 的单链结果。
	 */
	static Item[] nextUpgrades(Item item) {
		if (item instanceof MultiToothSickle) {
			return new Item[]{ new ShadowSickle(), new DiamondSickle() };
		}
		Item next = nextUpgrade(item);
		return next == null ? null : new Item[]{ next };
	}

	/**
	 * 图鉴专用：特殊进阶（非升级套件转化）路线说明，黄色显示在图鉴详情描述下方；
	 * 仅影响图鉴（WndJournalItem），不写入物品 info()/desc()。
	 * 返回 null = 该物品没有特殊进阶说明。
	 */
	static String specialUpgradeNote(Item item) {
		if (item instanceof WaterFlowArmor) {
			return "特殊进阶：将水流护甲丢弃在水地块上且处于冰场范围（形态冰场/霜花之路/破碎冰场）内，"
					+ "下个回合会自动转化为寒冰护甲（无需升级套件）；也可直接使用升级套件进阶。";
		}
		if (item instanceof OneHandSickle) {
			return "特殊进阶：[灵魂收割]击杀非幽灵单位积攒 20 个灵魂后自动进阶为多齿镰刀（无需升级套件）。";
		}
		if (item instanceof MultiToothSickle) {
			return "特殊进阶：积攒 50 个灵魂后可选择进化为暗影镰刀或钻石镰刀（无需升级套件）。";
		}
		if (item instanceof IncompleteTrident && !((IncompleteTrident) item).primed) {
			return "特殊进阶：先用升级套件充能，再把充能后的三叉戟投掷进电场，完成升阶仪式变为海神三叉戟。";
		}
		return null;
	}

	/**
	 * 图鉴「!」弹窗的进阶方式标题行：全部路线为特殊进阶（非升级套件）的物品不冒充升级套件文案。
	 */
	static String upgradePopupHeader(Item item) {
		boolean specialOnly = item instanceof OneHandSickle
				|| item instanceof MultiToothSickle
				|| (item instanceof IncompleteTrident && !((IncompleteTrident) item).primed);
		return specialOnly ? "可通过特殊方式进阶为：" : "使用【升级套件】可进阶为：";
	}

	//also includes item-like things such as enchantments, glyphs, curses.
	//包内可见：宝可梦模式独立图鉴（WndPokemonCodex）复用同一套条目渲染。
	static void addGridItems( ScrollingGridPane grid, Collection<Class<?>> classes) {
		for (Class<?> itemClass : classes) {

			boolean seen = Catalog.isSeen(itemClass);;
			ItemSprite sprite = null;
			Image secondIcon = null;
			String title = "";
			String desc = "";
			Item[] upgradeTo = null;
			String upgradeHeader = null; //「!」弹窗的进阶方式标题行（特殊进阶物品不冒充升级套件）
			String upgradeNote = null;   //特殊进阶黄色说明（仅图鉴详情显示）

			if (Item.class.isAssignableFrom(itemClass)) {

				Item item = (Item) Reflection.newInstance(itemClass);

				if (seen) {
					if (item instanceof Ring) {
						((Ring) item).anonymize();
					} else if (item instanceof Potion) {
						((Potion) item).anonymize();
					} else if (item instanceof Scroll) {
						((Scroll) item).anonymize();
					} else if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem) {
						((com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem) item).anonymize();
						item.levelKnown = true;
						item.cursedKnown = true;
					}
				}

				//2026-11-23 家园新物品：图鉴使用专属图标，避免匿名化后显示占位图/继承图标
				int journalImage = item.image;
				if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem){
					journalImage = com.shatteredpixel.shatteredpixeldungeon.items.gems.GemClasses.realSprite(
							((com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem) item).getClass());
				} else if (seen && item instanceof HomePotionVariant){
					journalImage = HomePotionIcons.display( item.getClass() );
				} else if (seen && item instanceof HomeScrollVariant){
					journalImage = HomeScrollConfig.icon( item.getClass() );
				}

				sprite = new ItemSprite(journalImage, seen ? item.glowing() : null);
				if (!seen)  {
					if (item instanceof ExoticPotion){
						sprite.frame(ItemSpriteSheet.POTION_CRIMSON);
					}
					sprite.lightness(0);
					title = "???";
					desc = Messages.get(CatalogTab.class, "not_seen_item");
					desc += "\n\n" + Messages.get(item, "discover_hint");
				} else {
					title = Messages.titleCase( item.name() );
					//some items don't include direct stats, generally when they're not applicable
					if ((item instanceof Armor && ((Armor)item).isHeroic()) || item instanceof SpiritBow){
						desc += item.desc();
					} else if (item instanceof NecromancerCrystalBall){
						//亡灵法师的水晶球：技能说明仅在图鉴中显示
						desc += ((NecromancerCrystalBall) item).codexInfo();
					} else if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.artifacts.FencersRelic){
						//剑姬的遗物：技能说明仅在图鉴中显示
						desc += ((com.shatteredpixel.shatteredpixeldungeon.items.artifacts.FencersRelic) item).codexInfo();
					} else if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.artifacts.RecycleForge){
						//回收锻炉：技能说明仅在图鉴中显示
						desc += ((com.shatteredpixel.shatteredpixeldungeon.items.artifacts.RecycleForge) item).codexInfo();
					} else if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.artifacts.OmniscientEye){
						//全知之眼：数值与来源说明仅在图鉴中显示
						desc += ((com.shatteredpixel.shatteredpixeldungeon.items.artifacts.OmniscientEye) item).codexInfo();
					} else if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SuperTeleportStone){
						//超能传送石：机制与来源说明仅在图鉴中显示
						desc += ((com.shatteredpixel.shatteredpixeldungeon.items.artifacts.SuperTeleportStone) item).codexInfo();
					} else if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LegendarySwordBag){
						//传奇剑袋：技能说明仅在图鉴中显示
						desc += ((com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LegendarySwordBag) item).codexInfo();
					} else if (item instanceof MartialRobe){
						//空手道护甲（空手道布衣/跆拳道黑袍）：图鉴按「已鉴定」口径展示完整描述，
						//补上抵挡/力量需求行 与 轻功/空手增益行（与用户要求的完整文本一致）
						item.levelKnown = true;
						desc += item.info();
					} else {
						desc += item.info();
					}

					if (Catalog.useCount(itemClass) > 1) {
						if (item.isUpgradable() || item instanceof Artifact) {
							desc += "\n\n" + Messages.get(CatalogTab.class, "upgrade_count", Catalog.useCount(itemClass));
						} else if (item instanceof Trinket) {
							desc += "\n\n" + Messages.get(CatalogTab.class, "trinket_count", Catalog.useCount(itemClass));
						} else if (item instanceof Gold) {
							desc += "\n\n" + Messages.get(CatalogTab.class, "gold_count", Catalog.useCount(itemClass));
						} else if (item instanceof EnergyCrystal) {
							desc += "\n\n" + Messages.get(CatalogTab.class, "energy_count", Catalog.useCount(itemClass));
						} else {
							desc += "\n\n" + Messages.get(CatalogTab.class, "use_count", Catalog.useCount(itemClass));
						}
					}

					//mage's staff normally has 2 pixels extra at the top for particle effects, we chop that off here
					if (item instanceof MagesStaff){
						RectF frame = sprite.frame();
						frame.top += frame.height()/8f;
						sprite.frame(frame);
					}

					if (item.icon != -1) {
						secondIcon = new Image(Assets.Sprites.ITEM_ICONS);
						secondIcon.frame(ItemSpriteSheet.Icons.film.get(item.icon));
					}
				}

				//可进阶武器/护甲：详情窗右上角显示「!」入口（仅已收录条目）
				if (seen) {
					upgradeTo = nextUpgrades(item);
					upgradeNote = specialUpgradeNote(item);
					upgradeHeader = upgradePopupHeader(item);
				}

			} else if (Weapon.Enchantment.class.isAssignableFrom(itemClass)){

				Weapon.Enchantment ench = (Weapon.Enchantment) Reflection.newInstance(itemClass);

				if (seen){
					sprite = new ItemSprite(ItemSpriteSheet.WORN_SHORTSWORD, ench.glowing());
					title = Messages.titleCase(ench.name());
					desc = ench.desc();
				} else {
					sprite = new ItemSprite(ItemSpriteSheet.WORN_SHORTSWORD);
					sprite.lightness(0f);
					title = "???";
					desc = Messages.get(CatalogTab.class, "not_seen_enchantment");
					desc += "\n\n" + Messages.get(ench, "discover_hint");
				}

			} else if (Armor.Glyph.class.isAssignableFrom(itemClass)){

				Armor.Glyph glyph = (Armor.Glyph) Reflection.newInstance(itemClass);

				if (seen){
					sprite = new ItemSprite(ItemSpriteSheet.ARMOR_CLOTH, glyph.glowing());
					title = Messages.titleCase(glyph.name());
					desc = glyph.desc();
				} else {
					sprite = new ItemSprite(ItemSpriteSheet.ARMOR_CLOTH);
					sprite.lightness(0f);
					title = "???";
					desc = Messages.get(CatalogTab.class, "not_seen_glyph");
					desc += "\n\n" + Messages.get(glyph, "discover_hint");
				}

			}

			String finalTitle = title;
			String finalDesc = desc;
			Item[] finalUpgradeTo = upgradeTo;
			String finalUpgradeHeader = upgradeHeader;
			String finalUpgradeNote = upgradeNote;
			//已收录但掉落方式未解锁：标题红名 + 描述顶部红字提示解锁途径（未收录的 ??? 保持原样）
			boolean locked = seen && Item.class.isAssignableFrom(itemClass) && !UnlockHints.isUnlocked(itemClass);
			int finalTitleColor = locked ? WndTitledMessage.LOCK_COLOR : -1;
			String finalLockLine = locked ? UnlockHints.lockLine(itemClass) : null;
			ScrollingGridPane.GridItem gridItem = new ScrollingGridPane.GridItem(sprite) {
				@Override
				public boolean onClick(float x, float y) {
					if (inside(x, y)) {
						Image sprite = new ItemSprite();
						sprite.copy(icon);
						if (ShatteredPixelDungeon.scene() instanceof GameScene){
							GameScene.show(new WndJournalItem(sprite, finalTitle, finalDesc, finalTitleColor, finalLockLine, finalUpgradeTo, finalUpgradeHeader, finalUpgradeNote));
						} else {
							ShatteredPixelDungeon.scene().addToFront(new WndJournalItem(sprite, finalTitle, finalDesc, finalTitleColor, finalLockLine, finalUpgradeTo, finalUpgradeHeader, finalUpgradeNote));
						}
						return true;
					} else {
						return false;
					}
				}
			};
			if (secondIcon != null){
				gridItem.addSecondIcon(secondIcon);
			}
			if (!seen) {
				gridItem.hardLightBG(2f, 1f, 2f);
			}
			grid.addItem(gridItem);
		}
	}

	//包内可见：宝可梦模式独立图鉴复用同一套怪物条目渲染。
	static void addGridEntities(ScrollingGridPane grid, Collection<Class<?>> classes) {
		for (Class<?> entityCls : classes){

			boolean seen = Bestiary.isSeen(entityCls);
			Mob mob = null;
			Image icon = null;
			String title = null;
			String desc = null;

			if (Mob.class.isAssignableFrom(entityCls)) {

				mob = (Mob) Reflection.newInstance(entityCls);

				//实例化失败（构造异常等）时跳过该条目，避免下方 mob.sprite() 空指针导致整个图鉴崩溃
				if (mob == null) {
					continue;
				}

				if (mob instanceof Mimic || mob instanceof Pylon || mob instanceof CrystalSpire) {
					mob.alignment = Char.Alignment.ENEMY;
				}
				if (mob instanceof WandOfWarding.Ward){
					if (mob instanceof WandOfWarding.Ward.WardSentry){
						((WandOfWarding.Ward) mob).upgrade(3);
						((WandOfWarding.Ward) mob).upgrade(3);
						((WandOfWarding.Ward) mob).upgrade(3);
						((WandOfWarding.Ward) mob).upgrade(3);
					} else {
						((WandOfWarding.Ward) mob).upgrade(0);
					}
				}

				CharSprite sprite = mob.sprite();
				//2026-11-20 BUG修复：精灵构造异常时 mob.sprite() 会返回 null，
				//此处直接跳过该条目，避免整个图鉴崩溃。
				if (sprite == null) {
					continue;
				}
				sprite.idle();

				icon = new Image(sprite);
				if (seen) {
					title = Messages.titleCase(mob.name());
					desc = mob.description();
					if (Bestiary.encounterCount(entityCls) > 1){
						desc += "\n\n" + Messages.get(CatalogTab.class, "enemy_count", Bestiary.encounterCount(entityCls));
					}
				} else {
					icon.lightness(0f);
					title = "???";
					if (mob instanceof WandOfRegrowth.Lotus){
						desc = Messages.get(CatalogTab.class, "not_seen_plant");
					} else if (mob.alignment == Char.Alignment.ENEMY){
						desc = Messages.get(CatalogTab.class, "not_seen_enemy");
					} else {
						desc = Messages.get(CatalogTab.class, "not_seen_ally");
					}
					desc += "\n\n" + Messages.get(mob, "discover_hint");
				}

				//图鉴实体缩略图适配：大帧精灵（新增怪物的雪原哥布林 41×25、冰霜史莱姆 55×21、雪原千足虫 24×24，
				//以及 BOSS time_lord 21×24、rzb 27×30 等）按**美术包围盒**裁整并等比缩进 17px 格子，
				//不再"从帧里裁一块 17×17 窗口"（那会把头/脚/武器切掉，即玩家反馈的"裁剪"）；
				//常规 16×16 精灵不受影响（SpriteFit 内直接返回）。
				SpriteFit.fit( icon, THUMB_SIZE );
			} else if (Trap.class.isAssignableFrom(entityCls)){

				Trap trap = (Trap) Reflection.newInstance(entityCls);
				icon = TerrainFeaturesTilemap.getTrapVisual(trap);

				if (seen) {
					title = Messages.titleCase(trap.name());
					desc = trap.desc();
					if (Bestiary.encounterCount(entityCls) > 1){
						desc += "\n\n" + Messages.get(CatalogTab.class, "trap_count", Bestiary.encounterCount(entityCls));
					}
				} else {
					icon.lightness(0f);
					title = "???";
					desc = Messages.get(CatalogTab.class, "not_seen_trap");
					desc += "\n\n" + Messages.get(trap, "discover_hint");
				}

			} else if (Plant.class.isAssignableFrom(entityCls)){

				Plant plant = (Plant) Reflection.newInstance(entityCls);
				icon = TerrainFeaturesTilemap.getPlantVisual(plant);

				if (seen) {
					title = Messages.titleCase(plant.name());
					desc = plant.desc();
					if (Bestiary.encounterCount(entityCls) > 1){
						desc += "\n\n" + Messages.get(CatalogTab.class, "plant_count", Bestiary.encounterCount(entityCls));
					}
				} else {
					icon.lightness(0f);
					title = "???";
					desc = Messages.get(CatalogTab.class, "not_seen_plant");
					desc += "\n\n" + Messages.get(plant, "discover_hint");
				}

			}

			Mob finalMob = mob;
			String finalTitle = title;
			String finalDesc = desc;
			String finalTopLine = null; //词条规则提示已移到探险者手册「词条详解」页，图鉴条目不再显示
			ScrollingGridPane.GridItem gridItem = new ScrollingGridPane.GridItem(icon) {
				@Override
				public boolean onClick(float x, float y) {
					if (inside(x, y)) {
						Image image;
						if (seen && finalMob != null){
							//副本：详情窗只做展示，绝不能再改动场景中那只怪的活精灵（frame/scale 会被裁整）
							image = new Image(finalMob.sprite());
							//大帧精灵（新增怪物 41×25 / 55×21 / 24×24 等）按美术包围盒裁整并等比缩进 16px：
							//否则整帧铺开，美术只占一小块、四周全是透明留白，标题被白白顶远（玩家反馈的"显示不正常"）；
							//常规 16×16 精灵不受影响（SpriteFit 内直接返回，与螃蟹等原版怪完全一致）。
							SpriteFit.fit(image, 16f);
						} else {
							image = new Image(icon);
						}

						if (ShatteredPixelDungeon.scene() instanceof GameScene){
							GameScene.show(new WndJournalItem(image, finalTitle, finalDesc, -1, finalTopLine, null));
						} else {
							ShatteredPixelDungeon.scene().addToFront(new WndJournalItem(image, finalTitle, finalDesc, -1, finalTopLine, null));
						}

						return true;
					} else {
						return false;
					}
				}
			};
			if (!seen) {
				gridItem.hardLightBG(2f, 1f, 2f);
			}
			grid.addItem(gridItem);
		}
	};

	/** 图鉴缩略图边长（格子边长，同 ScrollingGridPane.ITEM_SIZE = 17px）。 */
	private static final float THUMB_SIZE = 17f;

	private static void addGridDocuments( ScrollingGridPane grid, Document doc ){
		for (String page : doc.pageNames()){

			Image sprite = doc.pageSprite(page);

			boolean seen = doc.isPageFound(page);
			boolean read = doc.isPageRead(page);

			//地牢区域介绍：局内按本局实际地图主题显示对应标题与正文；主菜单无存档时保持原版。
			final String themePage = doc.runThemePage(page);
			final String displayTitle = themePage != null ? doc.pageTitle(themePage) : doc.pageTitle(page);
			final String displayBody = themePage != null ? doc.pageBody(themePage) : doc.pageBody(page);

			if (!seen){
				sprite.lightness(0f);
			}

			ScrollingGridPane.GridItem gridItem = new ScrollingGridPane.GridItem(sprite) {
				@Override
				public boolean onClick(float x, float y) {
					if (inside(x, y)) {
						Image sprite = new Image(icon);
						if (seen) {
							if (ShatteredPixelDungeon.scene() instanceof GameScene){
								GameScene.show(new WndDocumentPage(sprite, displayTitle, displayBody, doc));
							} else {
								ShatteredPixelDungeon.scene().addToFront(new WndDocumentPage(sprite, displayTitle, displayBody, doc));
							}

							doc.readPage(page);
							hardLightBG(1, 1, 1);
						} else {
							if (ShatteredPixelDungeon.scene() instanceof GameScene){
								GameScene.show(new WndJournalItem(sprite, "???",
										Messages.get(CatalogTab.class, "not_seen_lore") + "\n\n" + doc.discoverHint()));
							} else {
								ShatteredPixelDungeon.scene().addToFront(new WndJournalItem(sprite, "???",
										Messages.get(CatalogTab.class, "not_seen_lore") + "\n\n" + doc.discoverHint()));
							}

						}
						return true;
					} else {
						return false;
					}
				}
			};

			if (seen){
				BitmapText text = new BitmapText(Integer.toString(doc.pageIdx(page)+1), PixelScene.pixelFont);
				text.measure();
				gridItem.addSecondIcon( text );
				if (!read) {
					gridItem.hardLightBG(0.6f, 1f, 2f);
				}
			} else {
				gridItem.hardLightBG(2.2f, 1f, 2.2f);
			}
			grid.addItem(gridItem);
		}
	}

	public static class BadgesTab extends Component {

		private RedButton btnLocal;
		private RedButton btnGlobal;

		private RenderedTextBlock title;

		private Component badgesLocal;
		private Component badgesGlobal;

		public static boolean global = false;

		@Override
		protected void createChildren() {

			//局内（有英雄）= 显示「本局/全局」两页，且全局页对「本局已无法解锁」的徽章打叉；
			//主菜单（无英雄）= 只显示全局页，且不打叉（不影响主页面的成就系统）。
			boolean inGame = Dungeon.hero != null;

			if (inGame) {
				btnLocal = new RedButton(Messages.get(this, "this_run")) {
					@Override
					protected void onClick() {
						super.onClick();
						global = false;
						updateList();
					}
				};
				btnLocal.icon(Icons.BADGES.get());
				add(btnLocal);

				btnGlobal = new RedButton(Messages.get(this, "overall")) {
					@Override
					protected void onClick() {
						super.onClick();
						global = true;
						updateList();
					}
				};
				btnGlobal.icon(Icons.BADGES.get());
				add(btnGlobal);

				if (Badges.filterReplacedBadges(false).size() <= 8){
					badgesLocal = new BadgesList(false);
				} else {
					badgesLocal = new BadgesGrid(false, inGame);
				}
				add( badgesLocal );
			} else {
				title = PixelScene.renderTextBlock(Messages.get(this, "title_main_menu"), 9);
				title.hardlight(Window.TITLE_COLOR);
				add(title);
			}

			badgesGlobal = new BadgesGrid(true, inGame);
			add( badgesGlobal );
		}

		@Override
		protected void layout() {
			super.layout();

			if (btnLocal != null) {
				btnLocal.setRect(x, y, width / 2, 18);
				btnGlobal.setRect(x + width / 2, y, width / 2, 18);

				badgesLocal.setRect(x, y + 20, width, height-20);
				badgesGlobal.setRect( x, y + 20, width, height-20);
			} else {
				title.setPos( x + (width - title.width())/2, y + (12-title.height())/2);

				badgesGlobal.setRect( x, y + 14, width, height-14);
			}
		}

		private void updateList(){
			if (btnLocal != null) {
				badgesLocal.visible = badgesLocal.active = !global;
				badgesGlobal.visible = badgesGlobal.active = global;

				btnLocal.textColor(global ? Window.WHITE : Window.TITLE_COLOR);
				btnGlobal.textColor(global ? Window.TITLE_COLOR : Window.WHITE);
			} else {
				badgesGlobal.visible = badgesGlobal.active = true;
			}
		}

	}
	
}
