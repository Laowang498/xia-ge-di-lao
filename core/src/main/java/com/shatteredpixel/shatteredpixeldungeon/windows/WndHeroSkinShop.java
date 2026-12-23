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
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.LittleSkullSkin;

import com.badlogic.gdx.Input;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CampScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.CampPalette;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.input.KeyEvent;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.ChibiPosterPack;

import java.util.ArrayList;
import java.util.EnumMap;

import static com.shatteredpixel.shatteredpixeldungeon.ui.CampPalette.block;
import static com.shatteredpixel.shatteredpixeldungeon.windows.SkinShopDisplay.*;

/** Camp wardrobe. Preview changes never write to the player's inventory or equipped outfit. */
public class WndHeroSkinShop extends Window {

	private static final int GAP = 3;
	private final int BAR;
	private final int BODY_Y;
	private static final int WHITE_INK = 0xF4F0E8;
	private static final int MUTED = 0xB2BED1;
	private static final int MINT = 0x84F1CA;
	private static final int ALERT = 0xFF6464;

	private final CampPalette theme = CampPalette.current();
	private final ArrayList<HeroClass> classes = HeroSkin.classesWithSkins();
	private final EnumMap<HeroClass,HeroSkin> recent = new EnumMap<>(HeroClass.class);
	private final ArrayList<SkinCard> cards = new ArrayList<>();
	private final ArrayList<Action> actions = new ArrayList<>();
	private ArrayList<HeroSkin> skins;
	private HeroClass selectedClass;
	private HeroSkin selected;
	private Component page;
	private ScrollPane details, shelf;
	private RenderedTextBlock notice;
	private Image preview;
	private boolean side, closed, phonePortrait;
	private int revision;
	private int focus = -1;
	private float cooldown;

	public WndHeroSkinShop(){
		this(null);
	}

	public WndHeroSkinShop(String selectedId){
		this(resolveClass(selectedId), selectedId);
	}

	public WndHeroSkinShop(HeroClass cls, String selectedId){
		super();
		int span = CampPalette.windowWidth(330);
		int tall = CampPalette.windowHeight();
		side = span >= 198 && span > tall;
		phonePortrait = !side && span < tall && tall >= 203;
		BAR = phonePortrait ? Math.max(24,Math.min(30,(int)Math.ceil(48f*Game.density/Math.max(1,PixelScene.defaultZoom)))) : 20;
		BODY_Y = BAR*2+GAP;
		resize(side ? span : Math.min(phonePortrait ? 232 : 210,span), Math.min(side ? 222 : phonePortrait ? 355 : 315,tall));
		open(cls == null ? resolveClass(selectedId) : cls, HeroSkin.get(selectedId));
	}

	private static String msg(String key, Object... args){
		return Messages.get(WndHeroSkinShop.class,key,args);
	}

	private static HeroClass resolveClass(String skinId){
		HeroSkin s = HeroSkin.get(skinId);
		if (s != null) return s.heroClass;
		ArrayList<HeroClass> list = HeroSkin.classesWithSkins();
		for (HeroClass cls : list){
			if (HeroSkin.equippedFor(cls) != null) return cls;
		}
		return list.isEmpty() ? HeroClass.WARRIOR : list.get(0);
	}

	private void open(HeroClass cls, HeroSkin candidate){
		if (closed) return;
		if (!classes.contains(cls) && !classes.isEmpty()) cls = classes.get(0);
		selectedClass = cls;
		skins = HeroSkin.forClass(cls);
		if (candidate == null || !skins.contains(candidate)) candidate = recent.get(cls);
		if (candidate == null) candidate = HeroSkin.equippedFor(cls);
		selected = skins.contains(candidate) ? candidate : skins.isEmpty() ? null : skins.get(0);
		rebuild();
	}

	private void stepClass(int amount){
		int count = classes.size();
		if (count > 1) open(classes.get((classes.indexOf(selectedClass) + amount + count) % count),null);
	}

	private void choose(HeroSkin next){
		if (!closed && next != selected && skins.contains(next)){
			selected = next;
			rebuild();
		}
	}

	// Keep one Window + one input blocker. Release old cameras and listeners synchronously.
	private void rebuild(){
		revision++;
		if (page != null) {
			remove(page);
			page.destroy();
		}
		page = new Component();
		page.setSize(width,height);
		add(page);
		cards.clear();
		actions.clear();
		shelf = details = null;
		focus = -1;
		block(page,0,0,width,height,phonePortrait?0xFF0D1B27:0xFF000000 | theme.ink);
		header();
		int footer = height - BAR - 2;
		// The original huntress entry predates the quality field. Never infer audio from art resolution.
		notice = null;
		if (SkinShopFeatures.customSound(selected)){
			notice = PixelScene.renderTextBlock(msg("audio_notice"),6);
			if (notice.width() > (width-8)*1.16f) notice.maxWidth(width-8);
			notice.align(RenderedTextBlock.CENTER_ALIGN);
			CampPalette.fit(notice,width-8,Math.min(23,Math.max(11,height/9)));
			notice.hardlight(ALERT);
			notice.setPos(PixelScene.align((width-notice.width())/2f),PixelScene.align(footer-notice.height()-3));
			block(page,2,notice.top()-1,width-4,notice.height()+2,0x38A43242);
			page.add(notice);
		}
		int bodyH = (notice == null ? footer : (int)notice.top())-BODY_Y-4;
		if (selected == null){
			label(page,msg("empty"),7,MUTED,width/2f,BODY_Y+bodyH/2f,width-8,12);
			return;
		}
		recent.put(selectedClass,selected);
		preview = model(selected);
		int w = width-2*GAP, h = bodyH;
		if (skins.size() > 1){
			if (side) {
				int sideW = Math.max(66,Math.min(100,w/3));
				w -= sideW + GAP;
				catalog(GAP+w+GAP,BODY_Y,sideW,h);
			} else {
				int stripH = Math.max(30,Math.min(52,h/4+5));
				h -= stripH + GAP;
				catalog(GAP,BODY_Y+h+GAP,w,stripH);
			}
		}
		showModel(GAP,BODY_Y,w,h);
		footer(footer);
	}

	private void header(){
		block(page,1,0,width-2,BAR-1,phonePortrait?0xFF142532:0xA4000000);
		if (phonePortrait) block(page,1,BAR-1,width-2,1,0xFFAA8958);
		int x = phonePortrait ? BAR+2 : 2;
		float headY=phonePortrait?(BAR-2)/2f:9;
		int nameW = Math.min(74,width/3);
		label(page,msg("title"),width < 145 ? 7 : 9,theme.text,x+nameW/2f,headY,nameW,11);
		int split = (width-BAR-nameW-6)/2;
		int start = x+nameW+1;
		balance(Icons.GOLD.get(),MetaProgress.bankedGold(),start,split,0xFFD474);
		balance(new Image(Assets.Sprites.AMULET),MetaProgress.yendorCharms(),start+split,split,0xFFA18B);
		new Action("", (phonePortrait?Icons.LEFTARROW:Icons.CLOSE).get(), phonePortrait?0:width-BAR,0,BAR,BAR, WHITE_INK, this::hide);
		int nav=phonePortrait?BAR:23;
		new Action("", Icons.LEFTARROW.get(),2,BAR,nav,BAR,theme.text,() -> stepClass(-1));
		new Action("", Icons.RIGHTARROW.get(),width-nav-2,BAR,nav,BAR,theme.text,() -> stepClass(1));
		String title = Messages.titleCase(selectedClass.title());
		if (!classes.isEmpty()) title += "   " + (classes.indexOf(selectedClass)+1) + "/" + classes.size();
		Action picker = new Action(title,null,nav+4,BAR,width-2*nav-8,BAR,theme.text,this::index);
		if (picker.reqWidth()+20 > picker.width()) return;
		block(page,width-37,BAR+9,5,1,0xFF000000|theme.edge);
		block(page,width-36,BAR+10,3,1,0xFF000000|theme.edge);
		block(page,width-35,BAR+11,1,1,0xFF000000|theme.edge);
	}

	private void index(){
		if (!closed && !classes.isEmpty()) ShatteredPixelDungeon.scene().addToFront(new ClassIndex());
	}

	private void balance(Image currency, int n, int x, int w, int color){
		int sz = Math.min(12,Math.max(8,w/3));
		float headY=phonePortrait?(BAR-2)/2f:9;
		RenderedTextBlock t = label(page,String.valueOf(n),7,color,0,headY,w-sz-3,10);
		float left = x+(w-sz-t.width()-1)/2f;
		image(page,currency,left+sz/2f,headY,sz,sz);
		t.setPos(PixelScene.align(left+sz+1),t.top());
	}

	private void showModel(int x, int y, int w, int h){
		int quality = color(selected);
		if (phonePortrait && h>=100 && portraitModel(x,y,w,h,quality)) return;
		if (!side && h >= 111) {
			// Tall screens give the model centre stage. Keep a generous strip for the lore.
			int artH = Math.min(h-65,Math.min(w+14, h*63/100));
			artH = Math.max(52,artH);
			stage(page,preview,x,y,w,artH,quality);
			float cx = x+w/2f;
			label(page,msg(selected.id+"_name"),10,WHITE_INK,cx,y+artH+9,w-8,12);
			label(page,msg("quality_"+rank(selected)),7,quality,cx-w/5f,y+artH+21,w*.36f,9);
			label(page,state(selected),7,equipped(selected)?MINT:theme.text,cx+w/5f,y+artH+21,w*.36f,9);
			block(page,cx-1,y+artH+20,2,2,0xFF000000 | theme.edge);
			description(x+2,y+artH+31,w-4,h-artH-31);
			return;
		}
		int artW = side ? Math.min(h, w*46/100) : Math.min(w/2,(int)(h*.66f));
		int artH = side ? h : Math.min(h-16,Math.min(artW+13,(int)(h*.69f)));
		stage(page,preview,x,y,artW,artH,quality);
		int dx = x+artW+4;
		int textW = w-artW-5;
		int headerH = side ? Math.min(46,h-15) : artH;
		int nameH = Math.min(18,headerH/3);
		float center = dx + textW/2f;
		float baseline = y+headerH/2f;
		label(page,msg(selected.id+"_name"),textW >= 75 ? 10 : 8,WHITE_INK,center,baseline-nameH,textW,nameH-1);
		label(page,msg("quality_"+rank(selected)),7,quality,center,baseline,textW-2,nameH-2);
		label(page,state(selected),7,equipped(selected)?MINT:theme.text,center,baseline+nameH,textW,nameH-1);
		int tx = side ? dx : x+1;
		int tw = side ? textW : w-2;
		int ty = y+headerH+2;
		int th = Math.max(8,y+h-ty);
		description(tx,ty,tw,th);
	}


	private boolean portraitModel(int x,int y,int w,int h,int quality){
		String art;
		switch(selected.id){
			case "cleric_ribbon":
			case "necromancer_little_skull":
				art = ChibiPosterPack.defaultAsset(selected.id,true);
				break;
			case "elf_abyss": art="splashes/skins/elf_abyss_portrait.png"; break;
			case "warrior_abyss": art="splashes/skins/warrior_abyss_portrait.png"; break;
			case "mage_vesper": art=Assets.Splashes.MAGE_VESPER_PORTRAIT; break;
			case "jianxian_legend": art=Assets.Splashes.JIANXIAN_SKIN_LEGEND; break;
			case "huntress_legend": art=Assets.Splashes.HUNTRESS_SKIN_LEGEND; break;
			case "phoebe": art=Assets.Splashes.PHOEBE; break;
			case "deepseek_maid": art=Assets.Splashes.DEEPSEEK_MAID; break;
			case "elf_succubus": art="splashes/skins/elf_succubus.jpg"; break;
			default: return false;
		}
		int ih=Math.min(h-37,Math.max(57,h*2/3));
		Image picture=cover(art,w,ih);
		if(picture==null) return false;
		picture.x=x;
		picture.y=y;
		page.add(picture);
		for(int i=0;i<6;i++)block(page,x,y+ih-24+i*4,w,4,(50+i*38)<<24 | 0x0D1B27);
		block(page,x,y+ih,w,1,0xFFAA8958);
		int modelSize=Math.min(37,w/4);
		stage(page,preview,x+w-modelSize-3,y+ih-modelSize-4,modelSize,modelSize,quality);
		float room=w-modelSize-9;
		RenderedTextBlock current=PixelScene.renderTextBlock(msg(selected.id+"_name"),11);
		current.hardlight(0xFFE8AD);
		CampPalette.fit(current,room,13);
		current.setPos(PixelScene.align(x+3),PixelScene.align(y+ih-14));
		page.add(current);
		String q=msg("quality_"+rank(selected));
		RenderedTextBlock pill=PixelScene.renderTextBlock(q,7);
		pill.hardlight(quality);
		CampPalette.fit(pill,room,10);
		block(page,x+3,y+ih-26,pill.width()+5,10,0xE82A2142);
		pill.setPos(PixelScene.align(x+5),PixelScene.align(y+ih-25));
		page.add(pill);
		description(x+2,y+ih+4,w-4,h-ih-4);
		return true;
	}


	private int features(Component body,int w,int y){
		SkinShopFeatures.Feature[] features = SkinShopFeatures.forSkin(selected);
		if(features.length==0 || w<30) return y;
		RenderedTextBlock section = PixelScene.renderTextBlock(msg("feature_title"),8);
		section.hardlight(0xF6E9C5);
		CampPalette.fit(section,w-2,12);
		section.setPos(1,y);
		body.add(section);
		int top=y+(int)Math.ceil(section.height())+3,x=0;
		final int step=14;
		for(SkinShopFeatures.Feature feature:features){
			RenderedTextBlock text=PixelScene.renderTextBlock(msg(feature.key),7);
			CampPalette.fit(text,w-10,9);
			int chipW=Math.min(w-2,(int)Math.ceil(text.width())+10);
			if(x+chipW>w){
				x=0;
				top+=step;
			}
			block(body,x+1,top,chipW-2,12,0xFF000000 | feature.edge);
			block(body,x,top+1,chipW,10,0xFF000000 | feature.edge);
			block(body,x+1,top+1,chipW-2,10,0xFF000000 | feature.background);
			block(body,x+3,top+5,2,2,0xFF000000 | feature.ink);
			text.hardlight(feature.ink);
			text.setPos(PixelScene.align(x+7),PixelScene.align(top+(12-text.height())/2f));
			body.add(text);
			x+=chipW+3;
		}
		return top+step+2;
	}

	private void description(int tx, int ty, int tw, int th){
		block(page,tx,ty-2,tw,1,0xFF000000 | theme.fill);
		Component body = new Component();
		int end = features(body,tw,0);
		if (preview == null) end = paragraph(body,tw,end,msg("missing"),ALERT);
		if (!selectedClass.isUnlocked()) end = paragraph(body,tw,end,msg("hero_locked"),theme.text);
		end = paragraph(body,tw,end,msg(selected.id+"_desc"),WHITE_INK);
		String detail = msg(selected.id+"_effect");
		end = paragraph(body,tw,end,selected.isAbyssSkin() ? detail : msg("effect_label",detail),MUTED);
		body.setSize(tw,Math.max(th,end));
		details = new ScrollPane(body);
		page.add(details);
		details.setRect(tx,ty,tw,th);
	}

	private int paragraph(Component body, int w, int top, String value, int rgb){
		RenderedTextBlock text = PixelScene.renderTextBlock(value,6);
		// A short sentence can otherwise wrap only its closing punctuation to the next line.
		if (text.width() > w-4 && text.width() <= (w-4)*1.10f && value.indexOf('\n') < 0){
			CampPalette.fit(text,w-4,9);
		} else {
			text.maxWidth(w-4);
		}
		text.hardlight(rgb);
		text.setPos(0,top);
		body.add(text);
		return (int)Math.ceil(text.bottom())+3;
	}

	private boolean owned(HeroSkin s){
		return MetaProgress.heroSkinOwned(s.id);
	}

	private boolean equipped(HeroSkin s){
		if (LittleSkullSkin.is(s)) return LittleSkullSkin.is(HeroSkin.equippedFor(s.heroClass));
		return owned(s) && s.id.equals(MetaProgress.equippedHeroSkin(s.heroClass.name()))
				&& !LittleSkullSkin.override(s.heroClass);
	}

	private String state(HeroSkin s){
		if (LittleSkullSkin.is(s) && !owned(s) && LittleSkullSkin.trialOpen())
			return msg(equipped(s) ? "little_skull_wearing" : "little_skull_available");
		return msg(equipped(s) ? "card_equipped" : owned(s) ? "card_owned" : "card_locked");
	}

	/** Real scroll viewport. Cards have no independent listeners outside that viewport. */
	private void catalog(int x, int y, int w, int h){
		Component body = new Component();
		int n = skins.size();
		int extent = (side ? h : w)+2;
		int slots = Math.max(1, Math.min(n,extent/(side ? 24 : 35)));
		int step = Math.min(side ? 40 : 62,extent/slots);
		int cw = side ? w-3 : step-2;
		int ch = side ? step-2 : h-3;
		int length = n*step-2;
		int start = Math.max(0, ((side?h:w)-length)/2);
		for (int i=0; i<n; i++){
			SkinCard card = new SkinCard(skins.get(i),side?0:start+step*i,side?start+step*i:0,cw,ch);
			cards.add(card);
			body.add(card);
		}
		body.setSize(side ? w : Math.max(w,length), side ? Math.max(h,length) : h);
		shelf = new ScrollPane(body){
			@Override protected void onTap(float x,float y,float downX,float downY){
				for (SkinCard card : cards){
					if (card.inside(x,y) && card.inside(downX,downY)){
						choose(card.skin);
						return;
					}
				}
			}
		};
		page.add(shelf);
		shelf.setRect(x,y,w,h);
		int pageSize = Math.max(1,((side?h:w)+2)/step);
		int offset = step*pageSize*(skins.indexOf(selected)/pageSize);
		shelf.scrollTo(side?0:offset,side?offset:0);
		if (!side && length > w){
			block(page,x,y+h-2,w,1,0xFF000000 | theme.fill);
			ColorBlock thumb = new ColorBlock(w*w/(float)length,1,0xFF000000 | theme.edge){
				@Override public void update(){
					super.update();
					this.x = PixelScene.align(shelf.left()+body.camera.scroll.x*shelf.width()/body.width());
				}
			};
			thumb.x = x+body.camera.scroll.x*w/body.width();
			thumb.y = y+h-2;
			page.add(thumb);
		}
	}

	private final class SkinCard extends Component {
		final HeroSkin skin;

		SkinCard(HeroSkin s,int x,int y,int w,int h){
			skin = s;
			setRect(x,y,w,h);
			boolean current = selected == s;
			block(this,x,y,w,h,0xFF000000 | (current?theme.edge:0x474A5D));
			block(this,x+1,y+1,w-2,h-2,0xFF000000 | (current?theme.fill:0x111421));
			Image img = model(s);
			if (img == null) img = Icons.INFO.get();
			if (side){
				int split = Math.min(w/3,h-4);
				image(this,img,x+2+split/2f,y+h/2f,split,h-5);
				float cx = x+(split+w)/2f;
				label(this,msg(s.id+"_name"),7,color(s),cx,y+h/2f-5,w-split-5,9);
				label(this,state(s),6,equipped(s)?MINT:MUTED,cx,y+h/2f+5,w-split-5,8);
			} else {
				image(this,img,x+w/2f,y+(h-8)/2f,w-6,h-12);
				label(this,msg(s.id+"_name"),6,color(s),x+w/2f,y+h-6,w-4,8);
				if (owned(s)){
					block(this,x+w-7,y+2,5,5,0xFF000000 | (equipped(s)?MINT:theme.edge));
					block(this,x+w-6,y+3,3,3,0xFF000000 | theme.ink);
					if (equipped(s)) block(this,x+w-5,y+4,1,1,0xFF000000 | MINT);
				}
			}
		}
	}

	private void footer(int y){
		final HeroSkin offer = selected;
		int full = width - 4, first = (full-2)/2, second = full-2-first;
		if (LittleSkullSkin.is(offer) && !owned(offer)) {
			if (LittleSkullSkin.trialOpen()) {
				boolean wearing = LittleSkullSkin.borrowedChoice();
				Action button = new Action(msg(wearing?"little_skull_remove":"little_skull_equip"),null,2,y,full,BAR,MINT,() -> {
					if (LittleSkullSkin.trialOpen()) LittleSkullSkin.setBorrowed(!wearing);
					rebuild();
				});
				button.enable(wearing || preview != null);
				actions.add(button);
			} else label(page,msg("little_skull_closed"),7,MUTED,width/2f,y+BAR/2f,full,13);
			return;
		}
		if (owned(offer)){
			boolean style = HeroSkin.JIANXIAN_LEGEND.equals(offer.id);
			boolean wearing = equipped(offer);
			Action equip = new Action(msg(wearing ? "unequip" : "equip"),null,2,y,style?first:full,BAR,MINT,() -> {
				if (!owned(offer) || equipped(offer)!=wearing) return;
				if (offer.heroClass == HeroClass.NECROMANCER) LittleSkullSkin.setBorrowed(false);
				if (wearing) MetaProgress.unequipHeroSkin(offer.heroClass.name());
				else MetaProgress.equipHeroSkin(offer.heroClass.name(),offer.id);
				rebuild();
			});
			equip.enable(wearing || preview != null);
			actions.add(equip);
			if (style) actions.add(new Action(animationLabel(),null,4+first,y,second,BAR,theme.text,() -> {
				if (!owned(offer)) return;
				HeroSkin.jianxianAscendEnabled(!HeroSkin.jianxianAscendEnabled());
				rebuild();
			}));
			return;
		}
		boolean gold = offer.goldCost > 0, charm = offer.charmCost > 0;
		if (gold) price(offer,true,2,y,charm ? first : full);
		if (charm) price(offer,false,gold?4+first:2,y,gold?second:full);
		if (!gold && !charm) label(page,msg(HeroSkin.ELF_SUCCUBUS.equals(offer.id) ? "elf_succubus_lock" : "unavailable"),7,MUTED,width/2f,y+BAR/2f,full,13);
	}

	private void price(HeroSkin s, boolean gold, int x,int y,int w){
		int cost = gold ? s.goldCost : s.charmCost;
		boolean enough = (gold ? MetaProgress.bankedGold() : MetaProgress.yendorCharms()) >= cost;
		// Low-balance offers stay inspectable and display the original exact shortfall message.
		Action button = new Action(msg(gold?"buy_gold":"buy_charm",cost),null,x,y,w,BAR,
				enough ? (gold ? 0xFFE18C : 0xFFCCAF) : 0xCE9B97,() -> purchase(s,gold,cost));
		button.enable(preview != null);
		actions.add(button);
	}

	private void purchase(HeroSkin offer,boolean gold,int cost){
		if (closed || offer != selected || preview == null || owned(offer) || cost <= 0
				|| cost != (gold ? offer.goldCost : offer.charmCost)) return;
		if (!(gold ? MetaProgress.withdraw(cost) : MetaProgress.spendYendorCharm(cost))){
			showMessage(msg(gold ? "not_enough_gold" : "not_enough_charm",cost,
					gold ? MetaProgress.bankedGold() : MetaProgress.yendorCharms()));
			return;
		}
		MetaProgress.unlockHeroSkin(offer.id);
		if (offer.isAbyssSkin()) {
			MetaProgress.saveGlobal();
		}
		Sample.INSTANCE.play(Assets.Sounds.GOLD);
		if (ShatteredPixelDungeon.scene() instanceof CampScene){
			((CampScene)ShatteredPixelDungeon.scene()).refreshBalance();
		}
		// A second tap at the same coordinates must not accidentally equip after buying.
		cooldown = .28f;
		rebuild();
	}

	private String animationLabel(){
		return msg(HeroSkin.jianxianAscendEnabled() ? "jianxian_legend_ascend" : "jianxian_legend_stream");
	}

	private void showMessage(String text){
		ShatteredPixelDungeon.scene().addToFront(new WndTitledMessage(Icons.INFO.get(),msg("title"),text));
	}

	private final class Action extends CampPalette.Action {
		private final Runnable command;
		private final int generation;

		Action(String text,Image img,int x,int y,int w,int h,int color,Runnable command){
			super(Chrome.Type.GREY_BUTTON,text,w<85?6:8);
			this.command = command;
			this.generation = revision;
			if (img != null) icon(img);
			setRect(x,y,w,h);
			textColor(color);
			page.add(this);
		}

		@Override protected void onClick(){
			if (!closed && generation == revision && active && visible
					&& !(cooldown > 0 && actions.contains(this))) command.run();
		}

		void blur(){ bg.hardlight(theme.text); }

		@Override public void update(){
			super.update();
			if (focus >= 0 && focus < actions.size() && actions.get(focus)==this) bg.hardlight(1.1f,1.6f,1.8f);
		}

		@Override protected String hoverText(){
			return icon()!=null && left()==(phonePortrait?0:WndHeroSkinShop.this.width-BAR) && top()==0 ? msg("close") : null;
		}
	}


	private static int key(KeyEvent event){
		int k = event.code;
		return k >= Input.Keys.DPAD_UP+1000 && k <= Input.Keys.DPAD_RIGHT+1000 ? k-1000 : k;
	}

	@Override public boolean onSignal(KeyEvent event){
		if (!event.pressed || closed) return true;
		int k = key(event);
		if (k == Input.Keys.TAB || k == Input.Keys.BUTTON_Y){
			index();
		} else if (k == Input.Keys.LEFT || k == Input.Keys.RIGHT){
			int step = k==Input.Keys.LEFT ? -1:1;
			if (focus < 0) stepClass(step);
			else {
				actions.get(focus).blur();
				focus = (focus+step+actions.size()) % actions.size();
			}
		} else if (k == Input.Keys.UP || k == Input.Keys.DOWN){
			if (focus >= 0) {
				actions.get(focus).blur();
				focus = -1;
			} else if (!skins.isEmpty()){
				int s = k==Input.Keys.UP ? -1:1;
				choose(skins.get((skins.indexOf(selected)+s+skins.size()) % skins.size()));
			}
		} else if (k == Input.Keys.ENTER || k == Input.Keys.BUTTON_A){
			if (!actions.isEmpty()){
				if (focus < 0) focus = 0;
				else actions.get(focus).onClick();
			}
		} else if (k == Input.Keys.BUTTON_B || k == Input.Keys.ESCAPE){
			onBackPressed();
		} else return super.onSignal(event);
		return true;
	}

	@Override public void onBackPressed(){
		if (focus >= 0){
			actions.get(focus).blur();
			focus = -1;
		} else hide();
	}

	@Override public void update(){
		super.update();
		if (cooldown>0) cooldown = Math.max(0,cooldown-Game.elapsed);
	}

	@Override public void destroy(){
		closed = true;
		super.destroy();
	}

	@Override public void offset(int x,int y){
		super.offset(x,y);
		if (details != null) details.setPos(details.left(),details.top());
		if (shelf != null) shelf.setPos(shelf.left(),shelf.top());
	}

	/** All currently registered classes are one tap away; the underlying wardrobe keeps focus. */
	private final class ClassIndex extends Window {
		private int cursor = classes.indexOf(selectedClass);
		private final ArrayList<CampPalette.Action> entries = new ArrayList<>();
		private final int columns;

		ClassIndex(){
			super();
			int w = CampPalette.windowWidth(260)-2;
			columns = w>=200 ? 4 : w>=158 ? 3 : 2;
			int rows = (classes.size()+columns-1)/columns;
			int rh = Math.min(27,(CampPalette.windowHeight()-24)/rows);
			resize(w,rh*rows+24);
			block(this,0,0,width,height,0xFF000000 | theme.ink);
			label(this,msg("classes"),8,theme.text,width/2f,10,width-44,10);
			CampPalette.Action close = new CampPalette.Action(Chrome.Type.GREY_BUTTON,""){
				@Override protected void onClick(){ hide(); }
			};
			close.icon(Icons.CLOSE.get());
			close.setRect(width-BAR,0,BAR,BAR);
			add(close);
			int cw = (width-2)/columns;
			for (HeroClass cls : classes){
				int i = entries.size();
				CampPalette.Action btn = new CampPalette.Action(Chrome.Type.GREY_BUTTON,Messages.titleCase(cls.title()),7){
					@Override protected void onClick(){ select(cls); }
				};
				int rowCount = Math.min(columns,classes.size()-i/columns*columns);
				int left = 2+(columns-rowCount)*cw/2;
				btn.setRect(left+i%columns*cw,22+i/columns*rh,cw-2,rh-2);
				add(btn);
				entries.add(btn);
			}
			mark();
		}

		private void select(HeroClass value){
			hide();
			open(value,null);
		}

		private void mark(){
			for (int i=0;i<entries.size();i++) entries.get(i).textColor(i==cursor ? MINT : WHITE_INK);
		}

		@Override public boolean onSignal(KeyEvent event){
			if (!event.pressed) return true;
			int k = key(event);
			if (k==Input.Keys.ENTER || k==Input.Keys.BUTTON_A){
				select(classes.get(cursor));
				return true;
			}
			if (k==Input.Keys.LEFT || k==Input.Keys.RIGHT || k==Input.Keys.UP || k==Input.Keys.DOWN){
				int delta = k==Input.Keys.LEFT ? -1 : k==Input.Keys.RIGHT ? 1 : k==Input.Keys.UP ? -columns : columns;
				cursor = (cursor+delta+classes.size())%classes.size();
				mark();
				return true;
			}
			if (k==Input.Keys.ESCAPE || k==Input.Keys.BUTTON_B || k==Input.Keys.TAB) {
				hide();
				return true;
			}
			return super.onSignal(event);
		}
	}
}
