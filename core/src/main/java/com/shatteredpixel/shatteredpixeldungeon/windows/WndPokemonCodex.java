/*
 * 宝可梦模式·独立图鉴
 *
 * 复用原版图鉴（WndJournal）的条目渲染，只按宝可梦模式口径裁剪：
 *   装备：近战武器 / 护甲 / 戒指（宠物可继承）；
 *   消耗品：药水 / 卷轴 / 食物 / 种子等全部；
 *   怪物：只列可捕获怪物（与 tryCapture 同口径）；
 *   说明：属性 / 特性 / 性格 / 技能 四段，分段切换、各自可上下滑动。
 *
 * 入口：宝可梦模式主页面「图鉴」；游戏内宝可梦模式点日志按钮。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.PokemonCodexText;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetElement;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetTrait;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.PetSkillIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollingGridPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.TraitIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;
import java.util.Collection;

public class WndPokemonCodex extends Window {

	private static final int WIDTH_P = 126;
	private static final int HEIGHT_P = 180;
	private static final int WIDTH_L = 216;
	private static final int HEIGHT_L = 130;

	private static final int TAB_H = 18;
	private static final int SEG_H = 16;
	private static final int NUM_TABS = 4;
	private static final int NUM_SEGS = 4;

	/** 装备页：只列宠物可继承的装备。 */
	private static final Catalog[] EQUIP_CATALOGS = {
			Catalog.MELEE_WEAPONS, Catalog.ARMOR, Catalog.RINGS
	};

	private static int lastTab = 0;
	private static int lastSeg = 0;
	private static final int[] tabScroll = new int[NUM_TABS];
	private static final int[] segScroll = new int[NUM_SEGS];

	private final int width;
	private final int height;

	private RedButton[] tabButtons;
	private RedButton[] segButtons;

	private CodexGrid grid;
	private ScrollPane guidePane;
	private Component guideContent;

	private int current;
	private int seg;

	public WndPokemonCodex(){
		super();

		width = PixelScene.landscape() ? WIDTH_L : WIDTH_P;
		height = PixelScene.landscape() ? HEIGHT_L : HEIGHT_P;
		resize( width, height );

		// ==================== 顶部 4 页 ====================
		final String[] tabNames = { "装备", "消耗品", "怪物", "说明" };
		tabButtons = new RedButton[NUM_TABS];
		for (int i = 0; i < NUM_TABS; i++){
			final int idx = i;
			tabButtons[i] = new RedButton( tabNames[i], 6 ){
				@Override
				protected void onClick(){
					switchTab( idx );
				}
			};
			add( tabButtons[i] );
		}

		// ==================== 说明页 4 段 ====================
		final String[] segNames = { "属性", "特性", "性格", "技能" };
		segButtons = new RedButton[NUM_SEGS];
		for (int i = 0; i < NUM_SEGS; i++){
			final int idx = i;
			segButtons[i] = new RedButton( segNames[i], 5 ){
				@Override
				protected void onClick(){
					switchSeg( idx );
				}
			};
			add( segButtons[i] );
		}

		// ==================== 内容 ====================
		grid = new CodexGrid();
		add( grid );

		guideContent = new Component();
		guidePane = new ScrollPane( guideContent ){
			@Override
			public synchronized void update(){
				super.update();
				if (current == 3){
					segScroll[seg] = (int)content().camera.scroll.y;
				}
			}
		};
		add( guidePane );

		current = Math.max( 0, Math.min( NUM_TABS - 1, lastTab ) );
		seg = Math.max( 0, Math.min( NUM_SEGS - 1, lastSeg ) );
		updateList();
	}

	// ==================== 切换 / 刷新 ====================

	private void switchTab( int idx ){
		if (idx == current) return;
		saveScroll();
		current = idx;
		lastTab = idx;
		updateList();
	}

	private void switchSeg( int idx ){
		if (idx == seg) return;
		saveScroll();
		seg = idx;
		lastSeg = idx;
		updateList();
	}

	private void saveScroll(){
		if (current < 3){
			tabScroll[current] = (int)grid.content().camera.scroll.y;
		} else {
			segScroll[seg] = (int)guidePane.content().camera.scroll.y;
		}
	}

	private void updateList(){
		for (int i = 0; i < NUM_TABS; i++){
			tabButtons[i].textColor( i == current ? TITLE_COLOR : 0xFFFFFF );
		}

		boolean guide = current == 3;
		for (int i = 0; i < NUM_SEGS; i++){
			segButtons[i].visible = segButtons[i].active = guide;
			segButtons[i].textColor( i == seg ? TITLE_COLOR : 0xFFFFFF );
		}

		grid.visible = grid.active = !guide;
		guidePane.visible = guidePane.active = guide;

		if (guide){
			buildGuide();
		} else {
			buildCatalog();
		}

		layoutTabs();

		if (guide){
			guidePane.setRect( 0, guideBottom(), width, height - guideBottom() );
			guidePane.scrollTo( 0, segScroll[seg] );
		} else {
			float listY = TAB_H + 1;
			grid.setRect( 0, listY, width, height - listY );
			grid.scrollTo( 0, tabScroll[current] );
		}
	}

	private void layoutTabs(){
		float bw = width / (float)NUM_TABS;
		for (int i = 0; i < NUM_TABS; i++){
			tabButtons[i].setRect( i * bw, 0, bw, TAB_H );
		}

		float sw = width / (float)NUM_SEGS;
		for (int i = 0; i < NUM_SEGS; i++){
			segButtons[i].setRect( i * sw, TAB_H + 1, sw, SEG_H );
		}
	}

	private float guideTop(){
		return TAB_H + 1;
	}

	private float guideBottom(){
		return guideTop() + SEG_H + 1;
	}

	// ==================== 装备 / 消耗品 / 怪物 ====================

	private void buildCatalog(){
		grid.clear();

		if (current == 0){
			addCatalogGroup( "装备图鉴", EQUIP_CATALOGS );
		} else if (current == 1){
			addCatalogGroup( "消耗品图鉴",
					Catalog.consumableCatalogs.toArray( new Catalog[0] ) );
		} else {
			buildCapturableBestiary();
		}
	}

	private void addCatalogGroup( String title, Catalog[] catalogs ){
		int total = 0;
		int seen = 0;
		for (Catalog c : catalogs){
			total += c.items().size();
			for (Class<?> cls : c.items()){
				if (Catalog.isSeen( cls )) seen++;
			}
		}
		grid.addHeader( "_" + title + " (" + seen + "/" + total + ")" + "_", 9, true );

		for (Catalog c : catalogs){
			Collection<Class<?>> items = c.items();
			if (items.isEmpty()) continue;

			int s = 0;
			for (Class<?> cls : items){
				if (Catalog.isSeen( cls )) s++;
			}
			grid.addHeader( "_" + Messages.titleCase( c.title() ) + "_ ("
					+ s + "/" + items.size() + "):" );
			WndJournal.addGridItems( grid, items );
		}
	}

	private void buildCapturableBestiary(){
		ArrayList<ArrayList<Class<?>>> groups = new ArrayList<>();
		int total = 0;
		int seen = 0;

		for (Bestiary b : Bestiary.values()){
			ArrayList<Class<?>> list = new ArrayList<>();
			for (Class<?> cls : b.entities()){
				if (PokemonMode.isCapturableClass( cls )) list.add( cls );
			}
			groups.add( list );
			total += list.size();
			for (Class<?> cls : list){
				if (Bestiary.isSeen( cls )) seen++;
			}
		}

		grid.addHeader( "_怪物图鉴（可捕获） (" + seen + "/" + total + ")" + "_", 9, true );

		int gi = 0;
		for (Bestiary b : Bestiary.values()){
			ArrayList<Class<?>> list = groups.get( gi++ );
			if (list.isEmpty()) continue;

			int s = 0;
			for (Class<?> cls : list){
				if (Bestiary.isSeen( cls )) s++;
			}
			grid.addHeader( "_" + Messages.titleCase( b.title() ) + "_ ("
					+ s + "/" + list.size() + "):" );
			WndJournal.addGridEntities( grid, list );
		}
	}

	// ==================== 说明页 ====================

	private void buildGuide(){
		guideContent.clear();

		if (seg == 0){
			buildElements();
		} else if (seg == 1){
			buildTraits();
		} else if (seg == 2){
			buildNatures();
		} else {
			buildSkills();
		}
	}

	private void buildElements(){
		float y = addHeader( 0, "属性克制", 9, TITLE_COLOR );
		y = addBody( y + 1, "技能属性克制目标时 ×1.3，被克制时 ×0.7，普通属性恒 ×1.0。", 5, 0xAAAAAA );
		y = addBody( y, "只作用于技能直接伤害段；持续伤害与普通攻击不吃倍率。", 5, 0xAAAAAA );
		y += 4;

		for (PetElement e : PetElement.values()){
			ColorBlock dot = new ColorBlock( 6, 6, 0xFF000000 | e.color );
			dot.x = 2;
			dot.y = y + 3;
			guideContent.add( dot );

			RenderedTextBlock name = PixelScene.renderTextBlock( e.cn, 7 );
			name.setPos( 12, y );
			guideContent.add( name );

			RenderedTextBlock rel = PixelScene.renderTextBlock(
					"克制 " + PokemonCodexText.beatsText( e )
							+ "　被克 " + PokemonCodexText.beatenByText( e ), 6 );
			rel.maxWidth( (int)(contentW() - 40) );
			rel.setPos( 40, y + 2 );
			guideContent.add( rel );

			y = Math.max( y + 16, rel.bottom() + 4 );
		}

		guideContent.setSize( width, Math.max( 1, y ) );
	}

	private void buildTraits(){
		float y = addHeader( 0, "特性（" + PetTrait.values().length + "）", 9, TITLE_COLOR );
		y = addBody( y, "宠物最多拥有 2 条特性；野怪随身携带，捕获后保持一致。", 5, 0xAAAAAA );
		y += 4;

		for (PetTrait t : PetTrait.values()){
			TraitIcon icon = new TraitIcon( t );
			icon.x = 2;
			icon.y = y + 1;
			guideContent.add( icon );

			RenderedTextBlock name = PixelScene.renderTextBlock( t.cn, 7 );
			name.setPos( 20, y );
			guideContent.add( name );

			boolean implemented = PokemonCodexText.traitImplemented( t );
			String txt = PokemonCodexText.traitDesc( t );
			if (!implemented){
				txt = "（展示用，暂未实装）" + txt;
			}

			RenderedTextBlock desc = PixelScene.renderTextBlock( txt, 5 );
			desc.maxWidth( (int)(contentW() - 18) );
			desc.setPos( 20, y + 10 );
			desc.hardlight( implemented ? 0xBBBBBB : 0x8A8A8A );
			guideContent.add( desc );

			y = Math.max( y + 20, desc.bottom() + 4 );
		}

		guideContent.setSize( width, Math.max( 1, y ) );
	}

	private void buildNatures(){
		float y = addHeader( 0, "性格（筹备中）", 9, TITLE_COLOR );
		y = addBody( y + 1, "性格系统正在实装中：宠物获得性格后，会修正自身属性与少量行为。", 5, 0xAAAAAA );
		y = addBody( y, "当前版本尚未开放：宠物不显示性格，也不产生任何数值影响。", 5, 0xAAAAAA );
		y += 4;
		y = addBody( y, "实装后本页会列出全部性格及具体加成，并同步到宠物详情与精灵球描述。", 5, 0x888888 );

		guideContent.setSize( width, Math.max( 1, y ) );
	}

	private void buildSkills(){
		float y = addHeader( 0, "技能（" + skillCount() + "）", 9, TITLE_COLOR );
		y = addBody( y, "技能由宠物携带；场上有宠物即可用技能键释放。", 5, 0xAAAAAA );
		y += 4;

		for (int id = 1; id <= PetSkillDef.maxId(); id++){
			PetSkillDef def = PetSkillDef.of( id );
			if (def.id != id) continue;
			if (def.passive) continue;

			PetSkillIcon icon = new PetSkillIcon( id );
			icon.x = 2;
			icon.y = y + 1;
			guideContent.add( icon );

			RenderedTextBlock name = PixelScene.renderTextBlock( def.cn, 7 );
			name.setPos( 20, y );
			guideContent.add( name );

			RenderedTextBlock meta = PixelScene.renderTextBlock(
					def.element.cn + "属性　耗蓝 " + def.manaCost
							+ "　冷却 " + def.cooldown + " 回合", 5 );
			meta.setPos( 20, y + 10 );
			meta.hardlight( 0xAAAAAA );
			guideContent.add( meta );

			RenderedTextBlock desc = PixelScene.renderTextBlock( def.description, 6 );
			desc.maxWidth( (int)(contentW() - 18) );
			desc.setPos( 20, y + 17 );
			guideContent.add( desc );

			y = Math.max( y + 20, desc.bottom() + 5 );
		}

		guideContent.setSize( width, Math.max( 1, y ) );
	}

	private int skillCount(){
		int n = 0;
		for (int id = 1; id <= PetSkillDef.maxId(); id++){
			PetSkillDef def = PetSkillDef.of( id );
			if (def.id != id) continue;
			if (def.passive) continue;
			n++;
		}
		return n;
	}

	private float addHeader( float y, String text, int size, int color ){
		RenderedTextBlock t = PixelScene.renderTextBlock( text, size );
		t.maxWidth( (int)contentW() );
		t.setPos( 2, y );
		t.hardlight( color );
		guideContent.add( t );
		return t.bottom() + 2;
	}

	private float addBody( float y, String text, int size, int color ){
		RenderedTextBlock t = PixelScene.renderTextBlock( text, size );
		t.maxWidth( (int)contentW() );
		t.setPos( 2, y );
		t.hardlight( color );
		guideContent.add( t );
		return t.bottom() + 2;
	}

	private float contentW(){
		return width - 8;
	}

	/** 网格页：持续记录各页滚动位置。 */
	private class CodexGrid extends ScrollingGridPane {
		@Override
		public synchronized void update(){
			super.update();
			if (current < 3){
				tabScroll[current] = (int)content().camera.scroll.y;
			}
		}
	}
}
