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

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.effects.MapAmbience;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.CampPalette;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndHeroSkinShop;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMerchantShop;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleSkin;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndQuestBoard;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTextInput;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTitleSkin;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTitledMessage;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.GameMath;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;
import com.watabou.utils.RectF;

import java.util.ArrayList;

/**
 * 局外营地场景：跨局永久存在的安全区，玩家在此查看营地金币余额并与 NPC 互动。
 * <p>
 * 本场景为纯 PixelScene：不创建 Level / Hero / Actor，不触碰 Dungeon 状态，不写入局内存档，
 * 因此与冒险引擎完全解耦，不引入关卡生成与存档相关风险。
 */
public class CampScene extends PixelScene {

	/** 商人：原版商店老板贴图（32×16，14×14/帧，两帧待机动画） */
	private static final String MERCHANT = "sprites/shopkeeper.png";
	private static final String HERMIT   = "sprites/camp_hermit.png";
	/** 弓箭手：精灵弓箭手序列帧贴图（256×16，16×16/帧，帧0~3为待机） */
	private static final String ARCHER   = "sprites/elf_archer.png";


	/** NPC 显示倍率（整数缩放，保持像素锐利） */
	private static final float NPC_SCALE = 2f;

	private static final int BAR_HEIGHT = 23;
	private CampPalette palette;
	private float balanceWidth;

	private boolean compact;


	/** 余额金币图标（同时是任务奖励金币飞入的终点 + 到账脉冲动画对象） */
	private Image goldIcon;
	/** 余额数字文本（任务提交后刷新数字） */
	private RenderedTextBlock balanceText;
	/** 余额组（图标+文本）整体居中的中心 X（刷新重排用） */
	private float balanceCenterX;
	/** 底部工具栏 y（刷新重排用） */
	private float balanceBarY;

	/** 顶栏右侧护符图标与数量 */
	private Image charmIcon;
	private RenderedTextBlock charmText;

	/** 顶栏左侧昵称框底块（兼点击热区），与其中的文字一起在设置名字后重排 */
	private ColorBlock nameBox;
	/** 昵称文字：没设名字时显示「请输入名字」占位 */
	private RenderedTextBlock nameText;

	@Override
	public void create() {
		super.create();
		add( MapAmbience.camp() );

		//检测口（仅调试版输出）：营地场景进入
		com.shatteredpixel.shatteredpixeldungeon.DebugLog.anchor( "camp_enter", "" );

		//营地余额加载（幂等：主菜单进入时通常已加载，此处兜底）
		MetaProgress.loadGlobal();
		//成就「大富翁」：进入营地时判定营地金币是否达到 10 万（一次性解锁，花掉不清除）
		Badges.validateRichMan();
		//弓箭手任务：进入营地时把待落盘的任务状态刷盘（无脏数据时零写入）。
		//任务面板读的是内存态、必然最新；这里保证"内存态=磁盘态"，杀进程后不丢进度。
		MetaProgress.saveGlobal();
		//花园数据（含玩家昵称）：昵称框要读它，进营地先确保已初始化
		GardenData.ensureInitialized();

		Music.INSTANCE.playTracks(
				new String[]{Assets.Music.THEME_2, Assets.Music.THEME_1},
				new float[]{1, 1},
				false);

		int w = Camera.main.width;
		int h = Camera.main.height;
		RectF insets = getCommonInsets();

		int sceneSkin = MetaProgress.titleSkin();
		palette = CampPalette.of(sceneSkin);
		float left = insets.left + 3, right = w - insets.right - 3;
		float top = insets.top + 3, barY = h - insets.bottom - BAR_HEIGHT - 3;
		float span = right - left, mid = (left + right)/2;
		if (w < h && h - insets.bottom - insets.top >= 229 && span >= 119){
			buildPortrait(w, h, insets, sceneSkin);
			return;
		}
		compact = span < 202;

		// Cover the viewport on extra-wide displays too. Use a relative focal point,
		// since the throne painting is a different size from the camp paintings.
		// The old A/B paintings were simply recoloured versions of the same tent.
		// Reuse each unlocked world’s own cave, dragon portal or throne artwork.
		boolean tent = sceneSkin == TitleSkin.CLASSIC || sceneSkin == TitleSkin.INTERACTIVE;
		String art = tent ? TitleSkin.campBackground(sceneSkin) : TitleSkin.background(sceneSkin,w>=h);
		CampPalette.block(this,0,0,w,h,0xFF000000 | palette.ink);
		Image background = new Image(art);
		background.scale.set(Math.max(w/background.width,(h-2*BAR_HEIGHT)/background.height));
		float focus = tent ? .525f : .50f;
		background.x = GameMath.gate(w - background.width(), mid - background.width()*focus, 0);
		background.y = (h - background.height())/2f;
		align(background);
		add(background);
		add(new CampPalette.Air(sceneSkin,w,h));

		float npcY = barY - 19;
		float side = Math.min(span*.325f,106);
		float step = Math.min(side-3,60);
		boolean hasArcher = MetaProgress.siegeCompleted();
		float hermitX = mid-side;
		float merchantX = mid;
		Image hermit = npcImage(HERMIT,hermitX,npcY-2);
		station(hermit,"hermit",hermitX,npcY,step,this::showHermit);
		if (hasArcher){
			MovieClip archer = npcClip(ARCHER,16,16,3,mid+side,npcY-3,0,1,0,3);
			station(archer,"archer",mid+side,npcY,step,this::showQuestBoard);
		}
		String sheet = TitleSkin.merchantSheet(sceneSkin);
		MovieClip merchant = sheet.equals(Assets.Sprites.KEEPER)
				? npcClip(MERCHANT,14,14,10,merchantX,npcY,1,1,1,1,1,0,0,0,0)
				: npcClipScaled(sheet,24,24,4,1f,merchantX,npcY,0,1,2,3);
		station(merchant,"merchant",merchantX,npcY,step,this::showMerchant);

		palette.plate(this,left,top,span,BAR_HEIGHT,false);
		float nameW = Math.min(72,span*.39f);
		nameBox = CampPalette.block(this,left+2,top+2,nameW,BAR_HEIGHT-4,0xFF000000 | palette.fill);
		nameText = renderTextBlock(8);
		nameText.hardlight(palette.text);
		add(nameText);
		layoutName();
		add(new PointerArea(left,top,nameW+4,BAR_HEIGHT){
			@Override protected void onClick(PointerEvent event){ showNameInput(); }
		});

		float titleX = compact ? mid+5 : mid;
		RenderedTextBlock title = renderTextBlock(Messages.get(CampScene.class,"title"),9);
		title.hardlight(palette.text);
		CampPalette.center(title,titleX,top+BAR_HEIGHT/2f,compact ? span*.17f : 52,11);
		add(title);
		if (span>=224){
			palette.crest(this,title.left()-8,top+BAR_HEIGHT/2f,1);
			palette.crest(this,title.right()+8,top+BAR_HEIGHT/2f,1);
		} else {
			CampPalette.block(this,titleX-3,top+BAR_HEIGHT,6,4,0xFF000000 | palette.ink);
			palette.crest(this,titleX,top+BAR_HEIGHT+1,1);
		}

		charmIcon = new Image(Assets.Sprites.AMULET);
		charmIcon.scale.set(12f / Math.max(charmIcon.width,charmIcon.height));
		add(charmIcon);
		charmText = renderTextBlock(String.valueOf(MetaProgress.yendorCharms()),8);
		charmText.hardlight(0xFFE49B);
		add(charmText);
		layoutCharms(w,insets);

		palette.plate(this,left,barY,span,BAR_HEIGHT,false);
		palette.plate(this,left,barY,23,BAR_HEIGHT,true);
		float gateWidth = Math.min(87,span*(compact ? .40f : .34f));
		add(new GardenGate(right-gateWidth,barY,gateWidth));

		//返回按钮（左下）。观察者模式开启时回**模式主页面**（玩家口径 2026-10-10，营地从那里进入）；
		//主游戏路径回主菜单不变。
		IconButton btnReturn = campBack(false);
		btnReturn.setRect(left,barY,23,BAR_HEIGHT);
		add(btnReturn);

		//营地金币余额（居中显示；金色图标兼作任务奖励金币的飞入终点）
		goldIcon = Icons.GOLD.get();
		goldIcon.origin.set(goldIcon.width / 2f, goldIcon.height / 2f);
		balanceText = renderTextBlock(8);
		balanceText.hardlight(0xFFE49B);
		balanceWidth = span - gateWidth - 27;
		balanceCenterX = left + 25 + balanceWidth/2;
		balanceBarY = barY;
		refreshBalance();
		add(goldIcon);
		add(balanceText);
	}

	private IconButton campBack(boolean portrait){
		return new IconButton((portrait?Icons.LEFTARROW:Icons.EXIT).get()){
			@Override
			protected void onClick(){
				if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) {
					ShatteredPixelDungeon.switchScene(SpectatorTitleScene.class);
				} else {
					ShatteredPixelDungeon.switchScene(TitleScene.class);
				}
			}
		};
	}

	/** The approved phone portrait composition; compact landscape keeps its original arrangement. */
	private void buildPortrait(int w, int h, RectF insets, int sceneSkin) {
		float left = insets.left + 3, right = w - insets.right - 3;
		float span = right - left, mid = (right + left) / 2f;
		float top = insets.top + 3, bottom = h - insets.bottom - 3;
		float header = Math.max(BAR_HEIGHT, Math.min(29f, 48f * Game.density / Math.max(1, defaultZoom)));
		float target = Math.max(24, Math.min(29f, 48f * Game.density / Math.max(1, defaultZoom)));
		float gateY = bottom - target, entriesY = gateY - 10 - 2 * (target + 3);
		float npcBase = entriesY - 37;
		// Keep the stage centred with a landscape background, and reserve a separate dark panel below it.
		CampPalette.block(this, 0, 0, w, h, 0xFF091923);
		boolean tent = sceneSkin == TitleSkin.CLASSIC || sceneSkin == TitleSkin.INTERACTIVE;
		Image art = new Image(tent ? TitleSkin.campBackground(sceneSkin) : TitleSkin.background(sceneSkin, false));
		float artTop = top + header, artBottom = npcBase + 5;
		float zoom = Math.max(w / art.width, Math.max(10f, artBottom - artTop) / art.height);
		art.scale.set(zoom);
		float center = tent ? .525f : .50f;
		art.x = align(GameMath.gate(w - art.width(), mid - art.width() * center, 0));
		art.y = align(artTop - Math.max(0, art.height() - (artBottom - artTop)) / 2f);
		add(art);
		add(new CampPalette.Air(sceneSkin, w, Math.max(1, artBottom)));
		CampPalette.block(this, 0, artBottom, w, h - artBottom, 0xFF091923);
		for(int i = 0; i < 8; i++){
			CampPalette.block(this, 0, artBottom - 16 + 2*i, w, 2, (25+i*29)<<24 | 0x091923);
		}
		CampPalette.block(this, 0, 0, w, top + header, 0xFF142532);
		CampPalette.block(this, left, top + header - 1, span, 1, 0xFFAA8958);
		IconButton back = campBack(true);
		back.setRect(left, top, target, header);
		add(back);
		RenderedTextBlock title = renderTextBlock(Messages.get(CampScene.class,"title"),10);
		title.hardlight(0xFFE8AD);
		CampPalette.center(title, left+target+12, top+header/2f, 23, 12);
		add(title);
		goldIcon = Icons.GOLD.get();
		goldIcon.origin.set(goldIcon.width / 2f, goldIcon.height / 2f);
		balanceText = renderTextBlock(8);
		balanceText.hardlight(0xF5D189);
		compact = true; // number only; coloured icon supplies currency context in the compact header.
		balanceWidth = Math.max(29f, span*.34f);
		balanceCenterX = left + span*.63f;
		balanceBarY = top + (header-BAR_HEIGHT)/2f;
		charmIcon = new Image(Assets.Sprites.AMULET);
		charmIcon.scale.set(11f / Math.max(charmIcon.width, charmIcon.height));
		charmText = renderTextBlock(String.valueOf(MetaProgress.yendorCharms()),8);
		charmText.hardlight(0xFFE8AD);
		add(goldIcon);
		add(balanceText);
		add(charmIcon);
		add(charmText);
		layoutCharms(w,insets);
		refreshBalance();
		float nameW = Math.min(span * .5f, 90f), nameY = artTop + 3;
		nameBox = CampPalette.block(this,mid-nameW/2,nameY + 3,nameW,target-6,0xEE101F29);
		nameText = renderTextBlock(8);
		nameText.hardlight(0xF4DEAA);
		add(nameText);
		layoutName();
		add(new PointerArea(mid-nameW/2,nameY,nameW,target) {
			@Override protected void onClick(PointerEvent event){ showNameInput(); }
		});

		float side = span / 3f;
		portraitStation(npcImage(HERMIT, mid-side, npcBase-6), "hermit", "wardrobe_hermit_hint",
				mid-side, npcBase-6, side, this::showHermit);
		String sheet = TitleSkin.merchantSheet(sceneSkin);
		Image merchant = sheet.equals(Assets.Sprites.KEEPER)
				? npcClip(MERCHANT,14,14,10,mid,npcBase,1,1,1,1,1,0,0,0,0)
				: npcClipScaled(sheet,24,24,4,1f,mid,npcBase,0,1,2,3);
		portraitStation(merchant,"merchant","wardrobe_merchant_hint",mid,npcBase,side,this::showMerchant);
		if (MetaProgress.siegeCompleted()){
			Image archer = npcClip(ARCHER,16,16,3,mid+side,npcBase-6,0,1,0,3);
			portraitStation(archer,"archer","wardrobe_archer_hint",mid+side,npcBase-6,side,this::showQuestBoard);
		}
		CampPalette.block(this,left,entriesY-5,span,1,0xFF786548);
		palette.crest(this,mid,entriesY-5,1);
		portraitEntry(left, entriesY, span, target, Icons.SHPX.get(),
				Messages.get(CampScene.class,"hermit_option_hero_skin"), null,
				() -> showWnd(new WndHeroSkinShop()));
		portraitEntry(left, entriesY+target+3, span, target, Icons.DISPLAY.get(),
				Messages.get(CampScene.class,"wardrobe_theme_title"),
				Messages.get(CampScene.class,"theme_name_"+sceneSkin),
				() -> showWnd(new WndTitleSkin()));
		portraitEntry(left, gateY, span, target, Icons.SEED.get(),
				Messages.get(CampScene.class,"garden_gate"), null, () -> ShatteredPixelDungeon.switchScene(GardenScene.class));
	}

	private void portraitStation(Image npc, String key, String hint, float cx, float y, float lane, Runnable action){
		float left=cx-lane/2+2, cardW=lane-4;
		add(npc);
		palette.plate(this,left,y,cardW,13,true);
		RenderedTextBlock name=renderTextBlock(Messages.get(CampScene.class,key),8);
		name.hardlight(0xFFE8AD);
		CampPalette.center(name,cx,y+6.5f,cardW-4,10);
		add(name);
		RenderedTextBlock caption=renderTextBlock(Messages.get(CampScene.class,hint),7);
		caption.hardlight(0xBFD2D5);
		CampPalette.center(caption,cx,y+20,cardW-2,10);
		add(caption);
		add(new PointerArea(left-1,npc.y,cardW+2,Math.max(25f,y+27-npc.y)){
			@Override protected void onPointerDown(PointerEvent event){ name.hardlight(0xFFFFFF); }
			@Override protected void onPointerUp(PointerEvent event){ name.hardlight(0xFFE8AD); }
			@Override protected void onClick(PointerEvent event){
				Sample.INSTANCE.play(Assets.Sounds.CLICK);
				action.run();
			}
		});
	}

	private void portraitEntry(float x, float y, float w, float h, Image icon, String label, String trailing, Runnable action){
		boolean primary = trailing == null && label.equals(Messages.get(CampScene.class,"garden_gate"));
		int base = primary ? 0xFF246757 : 0xFF182A36;
		int edge = primary ? 0xFFE0B976 : 0xFF627579;
		CampPalette.block(this,x+1,y,w-2,h,edge);
		ColorBlock face = CampPalette.block(this,x+2,y+1,w-4,h-2,base);
		CampPalette.block(this,x+3,y+2,w-6,1,primary?0xFF7AC6AB:0xFF344B55);
		CampPalette.block(this,x+3,y+h-3,w-6,1,0xFF0B1922);
		icon.x=align(x+7);
		icon.y=align(y+(h-icon.height())/2f);
		add(icon);
		RenderedTextBlock title=renderTextBlock(label,primary?10:9);
		title.hardlight(primary?0xFFE8AD:0xF5F0E1);
		if (primary){
			CampPalette.center(title,x+w/2,y+h/2,w-41,12);
		} else {
			CampPalette.fit(title,Math.max(20f,trailing==null?w-48:w*.43f-11),12);
			title.setPos(align(x+26),align(y+(h-title.height())/2f));
		}
		add(title);
		if(trailing!=null){
			RenderedTextBlock state=renderTextBlock(trailing,7);
			state.hardlight(0x9CDEC9);
			CampPalette.fit(state,Math.max(18,(w-55)*.43f),11);
			state.setPos(align(x+w-18-state.width()),align(y+(h-state.height())/2f));
			add(state);
		}
		Image arrow=Icons.RIGHTARROW.get();
		arrow.hardlight(0xF5D189);
		arrow.x=align(x+w-arrow.width()-5);
		arrow.y=align(y+(h-arrow.height())/2f);
		add(arrow);
		add(new PointerArea(x,y,w,h){
			@Override protected void onPointerDown(PointerEvent event){ face.color(primary?0xFF398A76:0xFF263B47); }
			@Override protected void onPointerUp(PointerEvent event){ face.color(base); }
			@Override protected void onClick(PointerEvent event){
				Sample.INSTANCE.play(Assets.Sounds.CLICK);
				action.run();
			}
		});
	}

	/** 余额组布局：图标与数字文本作为一组水平居中于底栏（用图标基础宽度，避免脉冲缩放时错位） */
	private void layoutBalance(){
		CampPalette.fit(balanceText,balanceWidth-goldIcon.width-2,11);
		float groupW = goldIcon.width + 2 + balanceText.width();
		float groupX = balanceCenterX - groupW/2f;
		goldIcon.x = groupX;
		goldIcon.y = balanceBarY + (BAR_HEIGHT - goldIcon.height)/2f;
		align(goldIcon);

		balanceText.setPos(goldIcon.x + goldIcon.width + 2, balanceBarY + (BAR_HEIGHT - balanceText.height())/2f);
		align(balanceText);
	}

	/** 刷新余额数字（按最新 MetaProgress 值重排）；营地商人购买/解锁后由窗口调用，保证实时更新 */
	public void refreshBalance(){
		balanceText.text(compact ? String.valueOf(MetaProgress.bankedGold())
				: Messages.get(CampScene.class,"balance",MetaProgress.bankedGold()));
		layoutBalance();
		if (charmText != null && !charmText.text().equals(String.valueOf(MetaProgress.yendorCharms()))){
			charmText.text(String.valueOf(MetaProgress.yendorCharms()));
			layoutCharms(Camera.main.width, getCommonInsets());
		}
	}

	/** 顶栏右侧护符：图标 + 数量整体贴右缘居中。 */
	private void layoutCharms(int w, RectF insets){
		float right = w - insets.right - 7;
		CampPalette.fit(charmText,Math.max(14, (w-insets.left-insets.right)*.31f-18),11);
		charmIcon.x = align(right - charmIcon.width() - 2 - charmText.width());
		charmIcon.y = align(insets.top + 3 + (BAR_HEIGHT-charmIcon.height())/2);
		charmText.setPos(align(right-charmText.width()),align(insets.top+3+(BAR_HEIGHT-charmText.height())/2));
	}

	/** 昵称框布局：显示名字（没设就显示占位「请输入名字」），在底块里居中 */
	private void layoutName(){
		String n = GardenData.playerName();
		nameText.text(n == null || n.isEmpty()
				? Messages.get(CampScene.class, "name_hint")
				: n);
		CampPalette.center(nameText,nameBox.x+nameBox.width()/2,nameBox.y+nameBox.height()/2,nameBox.width()-4,11);
	}

	/** 点昵称框：弹输入框改名字（上限 6 个字，见 {@link GardenData#NAME_MAX}），确认后落盘并重排 */
	private void showNameInput(){
		showWnd(new WndTextInput(
				Messages.get(CampScene.class, "name_title"),
				Messages.get(CampScene.class, "name_body"),
				GardenData.playerName(), GardenData.NAME_MAX, false,
				Messages.get(CampScene.class, "name_ok"),
				Messages.get(CampScene.class, "name_cancel")){
			@Override
			public void onSelect( boolean positive, String text ){
				if (positive){
					GardenData.setPlayerName(text);
					layoutName();
				}
			}
		});
	}

	/**
	 * 任务提交奖励金币飞入特效（由任务面板调用；坐标为场景世界坐标）。
	 * 返回 true 表示特效已开始播放且 onFinish 会在金币全部到账时回调（调用方应把窗口重建交给回调）。
	 */
	public static boolean playRewardFx( float fromX, float fromY, int reward, Runnable onFinish ){
		if (!(ShatteredPixelDungeon.scene() instanceof CampScene)){
			return false;
		}
		CampScene scene = (CampScene)ShatteredPixelDungeon.scene();
		if (scene.goldIcon == null){
			return false;
		}
		Sample.INSTANCE.play( Assets.Sounds.GOLD );
		scene.addToFront( scene.new CoinFly( fromX, fromY, reward, onFinish ) );
		return true;
	}

	/** 创建 NPC 精灵：底部对齐到 bottomY，水平以 centerX 居中，整数放大显示 */
	private Image npcImage( String asset, float centerX, float bottomY ){
		Image img = new Image(asset);
		img.scale.set(NPC_SCALE);
		img.x = centerX - img.width()/2f;
		img.y = bottomY - img.height();
		align(img);
		return img;
	}

	/**
	 * 创建带动画的 NPC 精灵：底部对齐到 bottomY，水平以 centerX 居中，整数放大显示。
	 * 按 frameW×frameH 的帧布局切图，循环播放指定待机动画帧序列（fps 为播放速度）。
	 */
	private MovieClip npcClip( String asset, int frameW, int frameH, int fps, float centerX, float bottomY, Object... frames ){
		return npcClipScaled( asset, frameW, frameH, fps, NPC_SCALE, centerX, bottomY, frames );
	}

	/**
	 * 指定缩放的 NPC 动画精灵：底部对齐 bottomY、水平以 centerX 居中。
	 * 用于帧尺寸更大的素材（克苏鲁商人的黑暗法师 32×32），避免统一 2x 后过高。
	 */
	private MovieClip npcClipScaled( String asset, int frameW, int frameH, int fps, float scale,
									 float centerX, float bottomY, Object... frames ){
		MovieClip clip = new MovieClip(asset);
		TextureFilm film = new TextureFilm(asset, frameW, frameH);
		MovieClip.Animation idle = new MovieClip.Animation(fps, true);
		idle.frames(film, frames);
		clip.play(idle);
		clip.scale.set(scale);
		clip.x = centerX - clip.width()/2f;
		clip.y = bottomY - clip.height();
		align(clip);
		return clip;
	}

	/** 打开商人界面：上栏购买初始物品（下局开局生效）/ 下栏解锁武器 */
	private void showMerchant(){
		showWnd(new WndMerchantShop());
	}

	/** 打开弓箭手任务面板 */
	private void showQuestBoard(){
		showWnd(new WndQuestBoard());
	}

	/** 占位 NPC 提示（功能未开放） */
	private void showWip( String npcName ){
		showWnd(new WndTitledMessage(
				Icons.INFO.get(),
				Messages.get(CampScene.class, "wip_title"),
				npcName + "\n\n" + Messages.get(CampScene.class, "wip")));
	}

	/**
	 * 隐士：入口菜单（剑仙解锁 / 精灵解锁 / 更换主界面皮肤 / 人物皮肤 / 离开）。
	 */
	private void showHermit(){
		showWnd(new WndOptions(
				Icons.get(Icons.INFO),
				Messages.get(CampScene.class, "hermit_menu_title"),
				Messages.get(CampScene.class, "hermit_menu_desc"),
				Messages.get(CampScene.class, "hermit_option_jianxian"),
				Messages.get(CampScene.class, "hermit_option_elf"),
				Messages.get(CampScene.class, "hermit_option_skin"),
				Messages.get(CampScene.class, "hermit_option_hero_skin"),
				Messages.get(CampScene.class, "hermit_option_leave")){
			@Override
			protected void onSelect( int index ){
				if (index == 0){
					showJianXian();
				} else if (index == 1){
					showElf();
				} else if (index == 2){
					showWnd(new WndTitleSkin());
				} else if (index == 3){
					showWnd(new WndHeroSkinShop());
				}
			}
		});
	}

	/** 隐士处解锁「元素精灵」的价格：30000 营地金币（2026-10-30 用户口径）。 */
	private static final int ELF_GOLD_COST = 30000;

	/**
	 * 隐士：元素精灵解锁（2026-10-30 用户口径）。
	 * 完成围攻事件仍可免费解锁；这里提供**营地金币 30000** 的付费替代路径。
	 * 已解锁时只显示提示，不扣钱。
	 */
	private void showElf(){
		if (com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.ELEMENTAL_ELF.isUnlocked()){
			showWnd(new WndTitledMessage(
					Icons.get(com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.ELEMENTAL_ELF),
					Messages.get(CampScene.class, "hermit_elf_unlocked_title"),
					Messages.get(CampScene.class, "hermit_elf_unlocked_desc")));
			return;
		}

		showWnd(new WndOptions(
				Icons.get(com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.ELEMENTAL_ELF),
				Messages.get(CampScene.class, "hermit_elf_title"),
				Messages.get(CampScene.class, "hermit_elf_desc", ELF_GOLD_COST, MetaProgress.bankedGold()),
				Messages.get(CampScene.class, "hermit_buy_gold", ELF_GOLD_COST),
				Messages.get(CampScene.class, "hermit_cancel")){
			@Override
			protected void onSelect( int index ){
				if (index == 0){
					if (MetaProgress.withdraw( ELF_GOLD_COST )){
						unlockElf();
					} else {
						showWnd(new WndTitledMessage(
								Icons.INFO.get(),
								Messages.get(CampScene.class, "hermit_elf_title"),
								Messages.get(CampScene.class, "hermit_no_gold", ELF_GOLD_COST,
										MetaProgress.bankedGold())));
					}
				}
			}
		});
	}

	/** 解锁元素精灵并提示（徽章点亮 + 顶栏营地余额刷新） */
	private void unlockElf(){
		com.shatteredpixel.shatteredpixeldungeon.Badges.validateElfUnlock();
		refreshBalance();
		showWnd(new WndTitledMessage(
				Icons.get(com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.ELEMENTAL_ELF),
				Messages.get(CampScene.class, "hermit_elf_unlocked_title"),
				Messages.get(CampScene.class, "hermit_elf_unlocked_desc")));
	}

	/**
	 * 隐士：剑仙职业解锁。
	 * 只能用护符支付：3 护符（2026-10-25 用户口径，取消 30000 营地金币的支付方式）；已解锁时只显示提示。
	 * 支付成功 → 点亮 UNLOCK_JIANXIAN 徽章（跨局永久）→ 选人界面下次刷新即可见。
	 */
	private void showJianXian(){
		if (com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.JIANXIAN.isUnlocked()){
			showWnd(new WndTitledMessage(
					Icons.get(com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.JIANXIAN),
					Messages.get(CampScene.class, "hermit_unlocked_title"),
					Messages.get(CampScene.class, "hermit_unlocked_desc")));
			return;
		}

		final int CHARM_COST = 3;

		showWnd(new WndOptions(
				Icons.get(com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.JIANXIAN),
				Messages.get(CampScene.class, "hermit_title"),
				Messages.get(CampScene.class, "hermit_desc", CHARM_COST),
				Messages.get(CampScene.class, "hermit_buy_charm", CHARM_COST),
				Messages.get(CampScene.class, "hermit_cancel")){
			@Override
			protected void onSelect( int index ){
				if (index == 0){
					if (MetaProgress.spendYendorCharm( CHARM_COST, "解锁剑仙" )){
						unlockJianXian();
					} else {
						showWnd(new WndTitledMessage(
								Icons.INFO.get(),
								Messages.get(CampScene.class, "hermit_title"),
								Messages.get(CampScene.class, "hermit_no_charm", CHARM_COST,
										MetaProgress.yendorCharms())));
					}
				}
			}
		});
	}

	/** 解锁剑仙并提示（徽章点亮 + 刷新顶栏护符数量） */
	private void unlockJianXian(){
		com.shatteredpixel.shatteredpixeldungeon.Badges.validateJianXianUnlock();
		if (charmText != null){
			charmText.text( String.valueOf( MetaProgress.yendorCharms() ) );
			layoutCharms( Camera.main.width, getCommonInsets() );
		}
		showWnd(new WndTitledMessage(
				Icons.get(com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.JIANXIAN),
				Messages.get(CampScene.class, "hermit_unlocked_title"),
				Messages.get(CampScene.class, "hermit_unlocked_desc")));
	}
	

	/** 在场景最上层显示窗口（本场景非 GameScene，需自行挂载） */
	private void showWnd( Window wnd ){
		if (wnd != null){
			addToFront(wnd);
		}
	}

	/**
	 * 任务奖励金币飞入特效：
	 * 金币自点击位置出现 → 加速飞向底栏余额金币图标（每 100 金币 1 枚，不足 100 按 100 算）；
	 * 每枚到账触发图标放大缩小脉冲；全部到账后刷新余额数字，并在余额文字上方显示 +N（停留后逐渐消逝）。
	 */
	private class CoinFly extends Group {

		/** 每枚金币代表的奖励（每 100 金币 1 枚，不足 100 也按 100 算即出 1 枚） */
		private static final int COIN_VALUE = 100;
		/** 相邻金币起飞间隔 / 单枚飞行时间 */
		private static final float STAGGER  = 0.05f;
		private static final float FLY_TIME = 0.38f;
		/** 图标脉冲时长 / +N 停留时长 / +N 淡出时长 */
		private static final float PULSE_TIME = 0.28f;
		private static final float HOLD_TIME  = 0.45f;
		private static final float FADE_TIME  = 0.6f;

		private final ArrayList<Image> coins = new ArrayList<>();
		private final ArrayList<PointF> starts = new ArrayList<>();
		private final ArrayList<Float> delays = new ArrayList<>();
		private final ArrayList<Float> durations = new ArrayList<>();
		private final PointF target = new PointF();
		private final int reward;
		private final int coinCount;
		private final Runnable onFinish;

		private float time = 0f;
		/** 图标脉冲剩余时间（每枚到账清零重计） */
		private float pulse = 0f;
		private int landed = 0;
		private boolean firstLanded = false;
		private boolean allLanded = false;
		private boolean finished = false;
		private float landedTime = 0f;
		private RenderedTextBlock plus;

		CoinFly( float fromX, float fromY, int reward, Runnable onFinish ){
			this.reward = reward;
			this.onFinish = onFinish;
			//每 100 金币 1 枚，不足 100 按 100 算；至少 1 枚（零/异常奖励也要有反馈）
			this.coinCount = Math.max( 1, (reward + COIN_VALUE - 1) / COIN_VALUE );
			//终点 = 余额金币图标中心（用基础坐标；脉冲缩放不改变图标中心）
			target.set( goldIcon.x + goldIcon.width/2f, goldIcon.y + goldIcon.height/2f );

			for (int i = 0; i < coinCount; i++){
				Image coin = Icons.COIN_SML.get();
				coin.origin.set( coin.width/2f, coin.height/2f );
				float sx = fromX + Random.Float( -5f, 5f );
				float sy = fromY + Random.Float( -5f, 5f );
				coin.x = sx;
				coin.y = sy;
				coin.scale.set( 1.2f );
				add( coin );
				coins.add( coin );
				starts.add( new PointF( sx, sy ) );
				delays.add( i * STAGGER + Random.Float( 0f, STAGGER ) );
				durations.add( FLY_TIME * Random.Float( 0.85f, 1.15f ) );
			}
		}

		@Override
		public void update(){
			super.update();
			time += Game.elapsed;

			//余额图标脉冲：1 → 1.35 → 1（三角波）
			if (pulse > 0f){
				pulse -= Game.elapsed;
				float t = 1f - Math.max( 0f, pulse ) / PULSE_TIME;
				float curve = 1f - Math.abs( 2f * t - 1f );
				goldIcon.scale.set( 1f + 0.35f * curve );
			} else if (goldIcon.scale.x != 1f){
				goldIcon.scale.set( 1f );
			}

			//金币飞行：加速飞入（ease-in）并逐渐缩小
			for (int i = 0; i < coins.size(); i++){
				Image coin = coins.get( i );
				if (coin == null){
					continue;
				}
				float t = (time - delays.get( i )) / durations.get( i );
				if (t < 0f){
					continue;
				}
				if (t >= 1f){
					coin.killAndErase();
					coins.set( i, null );
					onCoinLanded();
					continue;
				}
				float p = t * t;
				PointF s = starts.get( i );
				coin.x = s.x + (target.x - s.x) * p;
				coin.y = s.y + (target.y - s.y) * p;
				coin.scale.set( 1.2f - 0.3f * t );
			}

			//全部到账：刷新数字 → 通知调用方（重建任务面板）→ 显示 +N
			if (!allLanded && landed >= coinCount){
				allLanded = true;
				landedTime = time;
				refreshBalance();
				if (onFinish != null){
					onFinish.run();
				}
				spawnPlus();
			}

			//+N 停留后逐渐消逝，淡出结束即销毁特效
			if (allLanded){
				float t = time - landedTime - HOLD_TIME;
				if (t >= FADE_TIME){
					if (plus != null){
						plus.killAndErase();
						plus = null;
					}
					if (!finished){
						finished = true;
						killAndErase();
					}
				} else if (t > 0f && plus != null){
					plus.alpha( 1f - t / FADE_TIME );
				}
			}
		}

		/** 单枚金币到账：触发图标脉冲；首枚到账即让数字增长（与飞入过程同步） */
		private void onCoinLanded(){
			landed++;
			pulse = PULSE_TIME;
			if (!firstLanded){
				firstLanded = true;
				refreshBalance();
			}
		}

		/** 余额文字正上方居中显示 +N（金色），随后由 update 淡出 */
		private void spawnPlus(){
			if (reward <= 0){
				return;
			}
			plus = PixelScene.renderTextBlock( "+" + reward, 7 );
			plus.hardlight( 0xFFD700 );
			plus.setPos( balanceText.left() + (balanceText.width() - plus.width())/2f,
					balanceText.top() - plus.height() - 1f );
			CampScene.this.addToFront( plus );
		}
	}

	/** The whole character + nameplate is one target. Invisible NPCs never get a target. */
	private void station(Image npc, String key, float cx, float floor, float width, Runnable action){
		float left=align(cx-width/2), y=floor+1;
		CampPalette.block(this,cx-13,npc.y+npc.height()-2,26,3,0x68070A16);
		add(npc);
		palette.plate(this,left,y,width,13,true);
		RenderedTextBlock label = renderTextBlock(Messages.get(CampScene.class,key),7);
		label.hardlight(palette.text);
		CampPalette.center(label,cx,y+6.5f,width-4,9);
		add(label);
		add(new PointerArea(left,npc.y,width,y+14-npc.y){
			@Override protected void onPointerDown(PointerEvent event){ label.hardlight(0xFFFFFF); }
			@Override protected void onPointerUp(PointerEvent event){ label.hardlight(palette.text); }
			@Override protected void onClick(PointerEvent event){
				Sample.INSTANCE.play(Assets.Sounds.CLICK);
				action.run();
			}
		});
	}

	private class GardenGate extends Group {
		private final Image arrow;
		private final float base;
		GardenGate(float x, float y, float width){
			palette.plate(this,x,y,width,BAR_HEIGHT,true);
			arrow = Icons.RIGHTARROW.get();
			arrow.color(palette.edge);
			base = align(x+width-arrow.width()-4);
			arrow.x=base;
			arrow.y=align(y+(BAR_HEIGHT-arrow.height())/2f);
			add(arrow);
			RenderedTextBlock label = renderTextBlock(Messages.get(CampScene.class,"garden_gate"),8);
			label.hardlight(palette.text);
			float room=width-arrow.width()-6;
			CampPalette.center(label,x+room/2+2,y+BAR_HEIGHT/2f,room-1,11);
			add(label);
			add(new PointerArea(x,y,width,BAR_HEIGHT){
				@Override protected void onPointerDown(PointerEvent event){ arrow.color(0xFFFFFF); }
				@Override protected void onPointerUp(PointerEvent event){ arrow.color(palette.edge); }
				@Override protected void onClick(PointerEvent event){
					Sample.INSTANCE.play(Assets.Sounds.CLICK);
					ShatteredPixelDungeon.switchScene(GardenScene.class);
				}
			});
		}

		@Override public void update(){
			super.update();
			arrow.x=base+Math.round(1.25f*(float)Math.sin(Game.timeTotal*3));
		}
	}
}
