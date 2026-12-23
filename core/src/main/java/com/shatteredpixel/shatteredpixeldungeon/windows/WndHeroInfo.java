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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentsPane;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;

public class WndHeroInfo extends WndTabbed {

	private HeroInfoTab heroInfo;
	private TalentInfoTab talentInfo;
	private SubclassInfoTab subclassInfo;
	private ArmorAbilityInfoTab abilityInfo;

	private static int WIDTH = 120;
	private static int MIN_HEIGHT = 125;
	private static int MARGIN = 2;

	public WndHeroInfo( HeroClass cl ){

		Image tabIcon;
		switch (cl){
			case WARRIOR: default:
				tabIcon = new ItemSprite(ItemSpriteSheet.SEAL, null);
				break;
			case MAGE:
				tabIcon = new ItemSprite(ItemSpriteSheet.MAGES_STAFF, null);
				break;
			case ROGUE:
				tabIcon = new ItemSprite(ItemSpriteSheet.ARTIFACT_CLOAK, null);
				break;
			case HUNTRESS:
				tabIcon = new ItemSprite(ItemSpriteSheet.SPIRIT_BOW, null);
				break;
			case DUELIST:
				tabIcon = new ItemSprite(ItemSpriteSheet.RAPIER, null);
				break;
			case CLERIC:
				tabIcon = new ItemSprite(ItemSpriteSheet.ARTIFACT_TOME, null);
				break;
			case STRONGMAN:
				tabIcon = new ItemSprite(ItemSpriteSheet.GLOVES, null);
				break;
			case NECROMANCER:
				tabIcon = new ItemSprite(ItemSpriteSheet.DARK_STAFF, null);
				break;
			case ZEALOT:
				tabIcon = new ItemSprite(ItemSpriteSheet.DAGGER, null);
				break;
			case ELEMENTAL_ELF:
				//暂用魔法飞弹法杖图标占位；待元素魔杖图标经审核写入 items.png 后替换
				tabIcon = new ItemSprite(ItemSpriteSheet.WAND_MAGIC_MISSILE, null);
				break;
			case KNIGHT:
				tabIcon = new ItemSprite(ItemSpriteSheet.WORN_SHORTSWORD, null);
				break;
			case JIANXIAN:
				tabIcon = new ItemSprite(ItemSpriteSheet.JUNWANG_SWORD_S1, null);
				break;
			case ENGINEER:
				//M1 占位：复用破旧短剑图标；专属图标审核后替换
				tabIcon = new ItemSprite(ItemSpriteSheet.WORN_SHORTSWORD, null);
				break;
		}

		int finalHeight = MIN_HEIGHT;

		heroInfo = new HeroInfoTab(cl);
		add(heroInfo);
		heroInfo.setSize(WIDTH, MIN_HEIGHT);
		finalHeight = (int)Math.max(finalHeight, heroInfo.height());

		add( new IconTab( tabIcon ){
			@Override
			protected void select(boolean value) {
				super.select(value);
				heroInfo.visible = heroInfo.active = value;
			}
		});

		talentInfo = new TalentInfoTab(cl);
		add(talentInfo);
		talentInfo.setSize(WIDTH, MIN_HEIGHT);
		finalHeight = (int)Math.max(finalHeight, talentInfo.height());

		add( new IconTab( Icons.get(Icons.TALENT) ){
			@Override
			protected void select(boolean value) {
				super.select(value);
				talentInfo.visible = talentInfo.active = value;
			}
		});

		//2026-10-26：专精页 / 护甲主动技页改成**所有职业常驻显示**。
		//原来这两页分别卡在 BOSS_SLAIN_2（10 层）与 BOSS_SLAIN_4（20 层）徽章上，
		//只有剑仙因为写了职业特判才看得见，其它职业全部缺席（玩家口径：这是严重问题）。
		//这两页本来就只是预览，不涉及任何解锁，去掉徽章门槛。
		subclassInfo = new SubclassInfoTab(cl);
		add(subclassInfo);
		subclassInfo.setSize(WIDTH, MIN_HEIGHT);
		finalHeight = (int)Math.max(finalHeight, subclassInfo.height());

		add(new IconTab(new ItemSprite(ItemSpriteSheet.MASK, null)) {
			@Override
			protected void select(boolean value) {
				super.select(value);
				subclassInfo.visible = subclassInfo.active = value;
			}
		});

		abilityInfo = new ArmorAbilityInfoTab(cl);
		add(abilityInfo);
		abilityInfo.setSize(WIDTH, MIN_HEIGHT);
		finalHeight = (int)Math.max(finalHeight, abilityInfo.height());

		add(new IconTab(new ItemSprite(ItemSpriteSheet.CROWN, null)) {
			@Override
			protected void select(boolean value) {
				super.select(value);
				abilityInfo.visible = abilityInfo.active = value;
			}
		});

		resize(WIDTH, finalHeight);

		layoutTabs();
		talentInfo.layout();

		select(0);

	}

	@Override
	public void offset(int xOffset, int yOffset) {
		super.offset(xOffset, yOffset);
		talentInfo.layout();
	}

	@Override
	public void hide() {
		super.hide();
		//强化石·牧师专职预览为纯显示状态（不写入存档）：关闭信息界面即重置
		Talent.clearPreview();
	}

	private static class HeroInfoTab extends Component {

		private RenderedTextBlock title;
		private RenderedTextBlock[] info;
		private Image[] icons;

		public HeroInfoTab(HeroClass cls){
			super();
			title = PixelScene.renderTextBlock(Messages.titleCase(cls.title()), 9);
			title.hardlight(TITLE_COLOR);
			add(title);

			String[] desc_entries = cls.desc().split("\n\n");

			info = new RenderedTextBlock[desc_entries.length];

			for (int i = 0; i < desc_entries.length; i++){
				info[i] = PixelScene.renderTextBlock(desc_entries[i], 6);
				add(info[i]);
			}

			switch (cls){
				case WARRIOR: default:
					icons = new Image[]{ new ItemSprite(ItemSpriteSheet.SEAL),
							new ItemSprite(ItemSpriteSheet.WORN_SHORTSWORD),
							new ItemSprite(ItemSpriteSheet.SCROLL_ISAZ)};
					break;
				case MAGE:
					icons = new Image[]{ new ItemSprite(ItemSpriteSheet.MAGES_STAFF),
							new ItemSprite(ItemSpriteSheet.WAND_MAGIC_MISSILE),
							new ItemSprite(ItemSpriteSheet.SCROLL_ISAZ)};
					break;
				case ROGUE:
					icons = new Image[]{ new ItemSprite(ItemSpriteSheet.ARTIFACT_CLOAK),
							Icons.get(Icons.STAIRS),
							new ItemSprite(ItemSpriteSheet.DAGGER),
							new ItemSprite(ItemSpriteSheet.SCROLL_ISAZ)};
					break;
				case HUNTRESS:
					icons = new Image[]{ new ItemSprite(ItemSpriteSheet.SPIRIT_BOW),
							Icons.GRASS.get(),
							new ItemSprite(ItemSpriteSheet.GLOVES),
							new ItemSprite(ItemSpriteSheet.SCROLL_ISAZ)};
					break;
				case DUELIST:
					icons = new Image[]{ new ItemSprite(ItemSpriteSheet.RAPIER),
							new ItemSprite(ItemSpriteSheet.WAR_HAMMER),
							new ItemSprite(ItemSpriteSheet.THROWING_SPIKE),
							new ItemSprite(ItemSpriteSheet.SCROLL_ISAZ)};
					break;
				case CLERIC:
					icons = new Image[]{ new ItemSprite(ItemSpriteSheet.ARTIFACT_TOME),
							Icons.TALENT.get(),
							new ItemSprite(ItemSpriteSheet.CUDGEL),
							new ItemSprite(ItemSpriteSheet.SCROLL_ISAZ)};
					break;
				//desc 为4段，icons 必须为4个，否则 layout() 中 icons[i] 越界崩溃
				case STRONGMAN:
					icons = new Image[]{ new ItemSprite(ItemSpriteSheet.GLOVES),
							//主图集图标：力量药水=绯红药水瓶（Icons.* 是 8×8 小图标索引，不能喂给 ItemSprite）
							new ItemSprite(ItemSpriteSheet.POTION_CRIMSON),
							new ItemSprite(ItemSpriteSheet.MEAT),
							new ItemSprite(ItemSpriteSheet.SCROLL_ISAZ)};
					break;
				//desc 为4段，icons 必须为4个：权杖/毒液药瓶/口粮/鉴定卷轴
				case NECROMANCER:
					icons = new Image[]{ new ItemSprite(ItemSpriteSheet.DARK_STAFF),
							//主图集图标：剧毒药水=湛蓝药水瓶
							new ItemSprite(ItemSpriteSheet.POTION_AZURE),
							new ItemSprite(ItemSpriteSheet.MEAT),
							new ItemSprite(ItemSpriteSheet.SCROLL_ISAZ)};
					break;
				//狂热信徒：desc为4段（小刀/血滴子/复仇卷轴/鉴定卷轴），icons 必须为4个
				case ZEALOT:
					icons = new Image[]{ new ItemSprite(ItemSpriteSheet.DAGGER),
							new ItemSprite(ItemSpriteSheet.THROWING_SPIKE),
							new ItemSprite(ItemSpriteSheet.SCROLL_NAUDIZ),
							new ItemSprite(ItemSpriteSheet.SCROLL_ISAZ)};
					break;
				//元素精灵：desc为4段（魔杖/元素之石/镶钉手套/鉴定卷轴），icons 必须为4个
				case ELEMENTAL_ELF:
					icons = new Image[]{ new ItemSprite(ItemSpriteSheet.WAND_MAGIC_MISSILE),
							new ItemSprite(ItemSpriteSheet.SPECIAL_STONE),
							new ItemSprite(ItemSpriteSheet.GLOVES),
							new ItemSprite(ItemSpriteSheet.SCROLL_ISAZ)};
					break;
				case KNIGHT:
					icons = new Image[]{ new ItemSprite(ItemSpriteSheet.WORN_SHORTSWORD),
							new ItemSprite(ItemSpriteSheet.ARMOR_MAIL),
							new ItemSprite(ItemSpriteSheet.MEAT),
							new ItemSprite(ItemSpriteSheet.SCROLL_ISAZ)};
					break;
				//剑仙：desc 为4段（君王之剑/御剑被动/初始携带/开局鉴定），icons 必须为4个
				case JIANXIAN:
					icons = new Image[]{ new ItemSprite(ItemSpriteSheet.JUNWANG_SWORD_S1),
							new TalentIcon(Talent.JX_SWORD_CTRL),
							new ItemSprite(ItemSpriteSheet.ARMOR_CLOTH),
							new ItemSprite(ItemSpriteSheet.SCROLL_ISAZ)};
					break;
				//机关师：desc 为5段（零件建塔/塔的机制/首版四塔/初始携带/开局鉴定），icons 必须为5个
				case ENGINEER:
					icons = new Image[]{ new ItemSprite(ItemSpriteSheet.SPECIAL_STONE),
							new ItemSprite(ItemSpriteSheet.ARMOR_MAIL),
							new ItemSprite(ItemSpriteSheet.THROWING_SPIKE),
							new ItemSprite(ItemSpriteSheet.WORN_SHORTSWORD),
							new ItemSprite(ItemSpriteSheet.SCROLL_ISAZ)};
					break;
			}
			for (Image im : icons) {
				add(im);
			}

		}

		@Override
		protected void layout() {
			super.layout();

			title.setPos((width-title.width())/2, MARGIN);

			float pos = title.bottom()+4*MARGIN;

			for (int i = 0; i < info.length; i++){
				info[i].maxWidth((int)width - 20);
				info[i].setPos(20, pos);

				icons[i].x = (20-icons[i].width())/2;
				icons[i].y = info[i].top() + (info[i].height() - icons[i].height())/2;
				PixelScene.align(icons[i]);

				pos = info[i].bottom() + 4*MARGIN;
			}

			height = Math.max(height, pos - 4*MARGIN);

		}
	}

	private static class TalentInfoTab extends Component {

		private RenderedTextBlock title;
		private RenderedTextBlock message;
		private TalentsPane talentPane;
		/** 强化石专职预览入口「!」：可「选方向」的职业（战士/盗贼/决斗家/牧师）天赋页创建（显示在标题「天赋」右侧） */
		private IconButton specBtn;
		/** 本页所属职业（专职预览对话框据此取方向选项） */
		private final HeroClass heroClass;

		public TalentInfoTab( HeroClass cls ){
			super();
			heroClass = cls;
			title = PixelScene.renderTextBlock(Messages.titleCase(Messages.get(WndHeroInfo.class, "talents")), 9);
			title.hardlight(TITLE_COLOR);
			add(title);

			message = PixelScene.renderTextBlock(Messages.get(WndHeroInfo.class, "talents_msg"), 6);
			add(message);

			ArrayList<LinkedHashMap<Talent, Integer>> talents = new ArrayList<>();
			Talent.initClassTalents(cls, talents);
			talents.get(2).clear(); //we show T3 talents with subclasses

			talentPane = new TalentsPane(TalentButton.Mode.INFO, talents);
			add(talentPane);

			//强化石专职预览：可「选方向」的职业（战士/盗贼/决斗家/牧师）天赋页在标题「天赋」文字右侧提供「!」入口
			//（选人界面与局内角色信息是同一个窗口，故两处一致；关闭本窗口即由 hide() 清空预览）
			if (Talent.supportsSpecialization( cls )){
				specBtn = new IconButton( Icons.get( Icons.INFO ) ){
					@Override
					protected void onClick(){
						super.onClick();
						showSpecializationDialog();
					}
				};
				add( specBtn );
			}
		}

		/**
		 * 专职选择对话框：选定后写入「预览」状态（仅影响名称/描述的显示，不写入存档）。
		 * 天赋按钮的金边由 TalentButton.update()/layout() 逐帧读取 Talent.isPreviewing 刷新；
		 * 天赋名称与描述在玩家点开某天赋时由 WndInfoTalent 现场读取，因此选完即生效，无需重建面板。
		 */
		private void showSpecializationDialog(){
			Game.scene().addToFront( new WndOptions( Icons.get( Icons.INFO ),
					Messages.get( WndHeroInfo.class, "spec_title" ),
					Messages.get( WndHeroInfo.class, "spec_prompt" ),
					Messages.get( WndHeroInfo.class, directionOptionKey( heroClass, 1 ) ),
					Messages.get( WndHeroInfo.class, directionOptionKey( heroClass, 2 ) ) ){
				@Override
				protected void onSelect( int index ){
					if (index < 0){
						return;
					}
					//专职顺序：0=方向1、1=方向2 ⇒ stoneDirection 1/2
					Talent.setPreview( heroClass, index + 1 );
				}
			} );
		}

		/** 各职业「方向选项」文本键：战士 guardian/spearhead、盗贼 ninja/assassin、决斗家 weaponmaster/gracemaster、牧师 healer/moonsect、女猎手 elfhunter/artist */
		private static String directionOptionKey( HeroClass cls, int dir ){
			String suffix;
			if (cls == HeroClass.WARRIOR){
				suffix = dir == 1 ? "guardian" : "spearhead";
			} else if (cls == HeroClass.ROGUE){
				suffix = dir == 1 ? "ninja" : "assassin";
			} else if (cls == HeroClass.DUELIST){
				suffix = dir == 1 ? "weaponmaster" : "gracemaster";
			} else if (cls == HeroClass.HUNTRESS){
				//女猎手：1=精灵猎手 / 2=艺术家
				suffix = dir == 1 ? "elfhunter" : "artist";
			} else {
				//牧师（沿用既有键名 spec_healer / spec_moonsect）
				suffix = dir == 1 ? "healer" : "moonsect";
			}
			return "spec_" + suffix;
		}

		@Override
		protected void layout() {
			super.layout();

			title.setPos((width-title.width())/2, MARGIN);
			message.maxWidth((int)width);
			message.setPos(0, title.bottom()+4*MARGIN);

			if (specBtn != null){
				//紧贴标题文字右缘（用户指定位置），与标题行垂直居中
				specBtn.setRect(title.right() + 2, title.top() + (title.height() - 20) / 2f, 20, 20);
				//局内已选定专职方向后不再提供预览入口（选人界面 Dungeon.hero == null，仍然显示）
				specBtn.visible = specBtn.active =
						(Dungeon.hero == null || !Dungeon.hero.isAlive() || Dungeon.hero.stoneDirection == 0);
			}

			talentPane.setRect(0, message.bottom() + 3*MARGIN, width, 85);

			height = Math.max(height, talentPane.bottom());
		}
	}

	private static class SubclassInfoTab extends Component {

		private RenderedTextBlock title;
		private RenderedTextBlock message;
		private RenderedTextBlock[] subClsDescs;
		private IconButton[] subClsInfos;

		public SubclassInfoTab( HeroClass cls ){
			super();
			title = PixelScene.renderTextBlock(Messages.titleCase(Messages.get(WndHeroInfo.class, "subclasses")), 9);
			title.hardlight(TITLE_COLOR);
			add(title);

			//2026-10-25：剑仙已接入原生子职业（千万剑决 / 盘古重剑），不再特判，
			//统一走下面的 subClasses() 循环（标题/描述来自 HeroSubClass 文案）
			message = PixelScene.renderTextBlock(Messages.get(WndHeroInfo.class, "subclasses_msg"), 6);
			add(message);

			HeroSubClass[] subClasses = cls.subClasses();

			subClsDescs = new RenderedTextBlock[subClasses.length];
			subClsInfos = new IconButton[subClasses.length];

			for (int i = 0; i < subClasses.length; i++){
				subClsDescs[i] = PixelScene.renderTextBlock(subClasses[i].shortDesc(), 6);
				int finalI = i;
				subClsInfos[i] = new IconButton( Icons.get(Icons.INFO) ){
					@Override
					protected void onClick() {
						Game.scene().addToFront(new WndInfoSubclass(cls, subClasses[finalI]));
					}
				};
				add(subClsDescs[i]);
				add(subClsInfos[i]);
			}

		}

		@Override
		protected void layout() {
			super.layout();

			title.setPos((width-title.width())/2, MARGIN);
			message.maxWidth((int)width);
			message.setPos(0, title.bottom()+4*MARGIN);

			float pos = message.bottom()+4*MARGIN;

			for (int i = 0; i < subClsDescs.length; i++){
				subClsDescs[i].maxWidth((int)width - 20);
				subClsDescs[i].setPos(0, pos);

				subClsInfos[i].setRect(width-20, subClsDescs[i].top() + (subClsDescs[i].height()-20)/2, 20, 20);

				pos = subClsDescs[i].bottom() + 4*MARGIN;
			}

			height = Math.max(height, pos - 4*MARGIN);

		}
	}

	private static class ArmorAbilityInfoTab extends Component {

		private RenderedTextBlock title;
		private RenderedTextBlock message;
		private RenderedTextBlock[] abilityDescs;
		private IconButton[] abilityInfos;

		public ArmorAbilityInfoTab(HeroClass cls){
			super();
			title = PixelScene.renderTextBlock(Messages.titleCase(Messages.get(WndHeroInfo.class, "abilities")), 9);
			title.hardlight(TITLE_COLOR);
			add(title);

			message = PixelScene.renderTextBlock(Messages.get(WndHeroInfo.class,
					cls == HeroClass.JIANXIAN ? "abilities_msg_jianxian" : "abilities_msg"), 6);
			add(message);

			ArmorAbility[] abilities = cls.armorAbilities(Dungeon.hero);

			abilityDescs = new RenderedTextBlock[abilities.length];
			abilityInfos = new IconButton[abilities.length];

			for (int i = 0; i < abilities.length; i++){
				abilityDescs[i] = PixelScene.renderTextBlock(abilities[i].shortDesc(), 6);
				int finalI = i;
				abilityInfos[i] = new IconButton( Icons.get(Icons.INFO) ){
					@Override
					protected void onClick() {
						Game.scene().addToFront(new WndInfoArmorAbility(cls, abilities[finalI]));
					}
				};
				add(abilityDescs[i]);
				add(abilityInfos[i]);
			}

		}

		@Override
		protected void layout() {
			super.layout();

			title.setPos((width-title.width())/2, MARGIN);
			message.maxWidth((int)width);
			message.setPos(0, title.bottom()+4*MARGIN);

			float pos = message.bottom()+4*MARGIN;

			for (int i = 0; i < abilityDescs.length; i++){
				abilityDescs[i].maxWidth((int)width - 20);
				abilityDescs[i].setPos(0, pos);

				abilityInfos[i].setRect(width-20, abilityDescs[i].top() + (abilityDescs[i].height()-20)/2, 20, 20);

				pos = abilityDescs[i].bottom() + 4*MARGIN;
			}

			height = Math.max(height, pos - 4*MARGIN);

		}
	}

}
