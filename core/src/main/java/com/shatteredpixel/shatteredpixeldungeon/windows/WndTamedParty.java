/*
 * 宝可梦模式·队伍面板（2026-11-16 重设计）
 *
 * 结构：固定标题 + 可滚动内容。
 *   - 队伍行：头像 / 名字+Lv / 族群·属性·特性 / HP 条 / 出战（或状态）+ 放生
 *   - 空位：单行紧凑占位
 *   - 球内宠物：头像 / 名字+Lv / 族群·属性 / HP 条 / 放出（或状态）+ 放生
 *
 * 电脑端内容不足时窗口按内容收缩；手机横屏球内宠物较多时只在窗口内滚动，
 * 不再超出屏幕被裁切。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetElement;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetRace;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetTrait;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob;
import com.shatteredpixel.shatteredpixeldungeon.items.Pokeball;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

public class WndTamedParty extends Window {

	private static final int WIDTH_P = 150;
	private static final int WIDTH_L = 200;

	//横屏按钮并排，竖屏按钮上下叠放；行高随之变化
	private static final int ROW_H_L = 30;
	private static final int ROW_H_P = 40;
	private static final int BALL_H_L = 26;
	private static final int BALL_H_P = 40;
	private static final int EMPTY_H = 20;

	private static final int GOLD = 0xFFC9A227;
	private static final int PORTRAIT = 18;

	private final int width;
	private final boolean landscape;
	private final int rowH;
	private final int ballH;

	private ScrollPane pane;
	private Component content;

	public WndTamedParty(){
		super();

		//打开面板先做一次「队伍 ↔ 精灵球」对账：旧档补家球、清重复球
		PokemonMode.reconcileBalls();

		landscape = PixelScene.landscape();
		width = landscape ? WIDTH_L : WIDTH_P;
		rowH = landscape ? ROW_H_L : ROW_H_P;
		ballH = landscape ? BALL_H_L : BALL_H_P;

		ArrayList<PokemonMode.PetData> party = PokemonMode.party();
		ArrayList<Pokeball> boxed = PokemonMode.storedBalls();
		int active = PokemonMode.activeIndex();

		RenderedTextBlock title = PixelScene.renderTextBlock(
				"队伍 " + party.size() + "/" + PokemonMode.MAX_PARTY, 7 );
		title.maxWidth( width );
		title.setPos( 0, 0 );
		add( title );

		RenderedTextBlock boxInfo = PixelScene.renderTextBlock( "球内 " + boxed.size(), 6 );
		boxInfo.hardlight( boxed.isEmpty() ? 0x888888 : GOLD );
		boxInfo.setPos( width - boxInfo.width(), 1 );
		add( boxInfo );

		float headerH = title.bottom() + 4;

		pane = new ScrollPane( new Component() );
		add( pane );
		content = pane.content();

		float y = 0;
		for (int i = 0; i < PokemonMode.MAX_PARTY; i++){
			PokemonMode.PetData d = i < party.size() ? party.get( i ) : null;
			if (d == null){
				addEmptyRow( y );
				y += EMPTY_H;
			} else {
				addRow( y, d, i, active == i );
				y += rowH;
			}
		}

		//精灵球内（未出战）的宠物：队伍宠物的家球不在这里重复显示
		if (!boxed.isEmpty()){
			y += 2;
			RenderedTextBlock sub = PixelScene.renderTextBlock( "球内宠物（未出战）", 6 );
			sub.hardlight( 0xAAAAAA );
			sub.setPos( 0, y );
			content.add( sub );
			y = sub.bottom() + 2;

			for (Pokeball ball : boxed){
				if (ball.storedPet == null) continue;
				addBallRow( y, ball );
				y += ballH;
			}
		}

		y += 2;
		RenderedTextBlock tip = PixelScene.renderTextBlock(
				"出战/放出消耗 1 回合；放生不消耗回合，返还 1 个普通精灵球。", 5 );
		tip.maxWidth( width );
		tip.hardlight( 0x999999 );
		tip.setPos( 0, y );
		content.add( tip );
		y = tip.bottom() + 2;

		content.setRect( 0, 0, width, y );

		//窗口高度：内容不足时按内容收缩；手机横屏放不下时内部滚动
		int maxH = Math.max( 80, (int)Camera.main.height - 10 );
		int viewH = (int)y;
		int maxView = maxH - (int)headerH - 4;
		if (maxView < 40) maxView = 40;
		if (viewH > maxView) viewH = maxView;

		//先确定窗口最终尺寸，再设置 ScrollPane：
		//ScrollPane.layout() 用父窗口相机换算内容相机位置，顺序反了会把内容整体偏移到窗口外。
		resize( width, (int)(headerH + viewH + 4) );
		pane.setRect( 0, headerH, width, viewH );
	}

	// ==================== 队伍行 ====================

	private void addRow( float y, final PokemonMode.PetData d, final int slot, boolean active ){
		ColorBlock bg = new ColorBlock( width, rowH - 2, active ? 0xCC3A2E10 : 0xCC1A1A1A );
		bg.x = 0; bg.y = y; bg.size( width, rowH - 2 );
		content.add( bg );

		if (active){
			ColorBlock line = new ColorBlock( width, 1, GOLD );
			line.x = 0; line.y = y; line.size( width, 1 );
			content.add( line );
		}

		addPortrait( y, d, rowH - 2 );

		float infoX = 4 + PORTRAIT + 2;
		float btnW = landscape ? 40 : 42;
		float btnX = width - 4 - (landscape ? btnW * 2 + 2 : btnW);
		float contentRight = btnX - 3;
		float contentW = contentRight - infoX;

		//出战宠物优先读场上实体：队伍数据只存基础 HP（不含玩家生命加成）
		TamedMob live = active ? PokemonMode.activePet() : null;
		boolean alive = live != null ? live.isAlive() : PokemonMode.isAliveData( d );
		int shownHp = live != null ? live.HP : d.effectiveHp();
		int shownHpMax = live != null ? live.HT : d.effectiveHpMax();
		float ratio = shownHpMax > 0
				? Math.max( 0f, Math.min( 1f, shownHp / (float)shownHpMax ) ) : 0f;

		RenderedTextBlock name = PixelScene.renderTextBlock(
				d.name + "  Lv." + d.level, 6 );
		name.maxWidth( (int)contentW );
		name.setPos( infoX, y + 2 );
		content.add( name );

		PetRace race = PetRace.values()[Math.max( 0, Math.min(
				PetRace.values().length - 1, d.race ) )];
		PetElement elem = PetElement.values()[Math.max( 0, Math.min(
				PetElement.values().length - 1, d.element ) )];
		String traits = traitNames( d );
		RenderedTextBlock info = PixelScene.renderTextBlock(
				race.cn + " · " + elem.cn + (traits.isEmpty() ? "" : " · " + traits), 5 );
		info.maxWidth( (int)(contentW - 28) );
		info.setPos( infoX, y + 11 );
		content.add( info );

		RenderedTextBlock hp = PixelScene.renderTextBlock(
				shownHp + "/" + shownHpMax, 5 );
		hp.hardlight( ratio > 0.5f ? 0x66DD66 : ratio > 0.2f ? 0xE0B020 : 0xDD5555 );
		hp.setPos( contentRight - hp.width(), y + 10 );
		content.add( hp );

		ColorBlock barBg = new ColorBlock( contentW, 3, 0xFF5A0000 );
		barBg.x = infoX; barBg.y = y + 20; barBg.size( contentW, 3 );
		content.add( barBg );
		if (ratio > 0){
			ColorBlock fill = new ColorBlock( Math.max( 1f, contentW * ratio ), 3, 0xFF33CC33 );
			fill.x = infoX; fill.y = y + 20; fill.size( Math.max( 1f, contentW * ratio ), 3 );
			content.add( fill );
		}

		//状态位：出战/恢复中显示为静态标签，待命才是可点的「出战」
		float btnY = landscape ? y + (rowH - 18) / 2f : y + 1;
		if (active || !alive){
			addStatusChip( btnX, btnY, btnW, active ? "出战中" : "恢复中",
					active ? GOLD : 0x8899AA );
		} else {
			RedButton btnGo = new RedButton( "出战", 5 ){
				@Override
				protected void onClick(){
					if (PokemonMode.canIssuePartyAction() && PokemonMode.switchTo( slot )){
						WndTamedParty.this.hide();
					}
				}
			};
			btnGo.enable( PokemonMode.canIssuePartyAction() );
			btnGo.allowScrollDrag();
			btnGo.givePointerPriority();
			btnGo.setRect( btnX, btnY, btnW, 18 );
			content.add( btnGo );
		}

		float releaseX = landscape ? btnX + btnW + 2 : btnX;
		float releaseY = landscape ? btnY : btnY + 19;
		addReleaseButton( releaseX, releaseY, btnW, d );

		//点击整张怪物卡查看详情
		Button detail = new Button(){
			@Override
			protected void onClick(){
				hide();
				GameScene.show( new WndTamedInfo(
						active ? PokemonMode.activePet() : null, d ) );
			}
		};
		detail.setRect( 0, y, contentRight, rowH - 2 );
		content.add( detail );
	}

	// ==================== 空位 ====================

	private void addEmptyRow( float y ){
		ColorBlock bg = new ColorBlock( width, EMPTY_H - 2, 0xAA101010 );
		bg.x = 0; bg.y = y; bg.size( width, EMPTY_H - 2 );
		content.add( bg );

		ItemSprite ball = new ItemSprite( ItemSpriteSheet.POKEBALL );
		ball.scale.set( 0.75f );
		ball.x = 4;
		ball.y = y + (EMPTY_H - 2 - 12) / 2f;
		content.add( ball );

		RenderedTextBlock empty = PixelScene.renderTextBlock( "空位 · 投球捕获", 5 );
		empty.hardlight( 0x777777 );
		empty.setPos( 4 + PORTRAIT, y + 6 );
		content.add( empty );
	}

	// ==================== 球内宠物 ====================

	private void addBallRow( float y, final Pokeball ball ){
		final PokemonMode.PetData d = ball.storedPet;
		ColorBlock bg = new ColorBlock( width, ballH - 2, 0xCC14202A );
		bg.x = 0; bg.y = y; bg.size( width, ballH - 2 );
		content.add( bg );

		addPortrait( y, d, ballH - 2 );

		float infoX = 4 + PORTRAIT + 2;
		float btnW = landscape ? 40 : 42;
		float btnX = width - 4 - (landscape ? btnW * 2 + 2 : btnW);
		float contentRight = btnX - 3;
		float contentW = contentRight - infoX;

		PetRace race = PetRace.values()[Math.max( 0, Math.min(
				PetRace.values().length - 1, d.race ) )];
		PetElement elem = PetElement.values()[Math.max( 0, Math.min(
				PetElement.values().length - 1, d.element ) )];

		RenderedTextBlock name = PixelScene.renderTextBlock(
				d.name + "  Lv." + d.level, 6 );
		name.maxWidth( (int)contentW );
		name.setPos( infoX, y + 2 );
		content.add( name );

		RenderedTextBlock hp = PixelScene.renderTextBlock(
				d.effectiveHp() + "/" + d.effectiveHpMax(), 5 );
		hp.setPos( contentRight - hp.width(), y + 10 );
		content.add( hp );

		RenderedTextBlock info = PixelScene.renderTextBlock(
				race.cn + " · " + elem.cn, 5 );
		info.maxWidth( (int)(contentW - 28) );
		info.setPos( infoX, y + 11 );
		content.add( info );

		float ratio = d.effectiveHpMax() > 0
				? Math.max( 0f, Math.min( 1f,
						d.effectiveHp() / (float)d.effectiveHpMax() ) ) : 0f;
		ColorBlock barBg = new ColorBlock( contentW, 3, 0xFF5A0000 );
		barBg.x = infoX; barBg.y = y + 20; barBg.size( contentW, 3 );
		content.add( barBg );
		if (ratio > 0){
			ColorBlock fill = new ColorBlock( Math.max( 1f, contentW * ratio ), 3, 0xFF33CC33 );
			fill.x = infoX; fill.y = y + 20; fill.size( Math.max( 1f, contentW * ratio ), 3 );
			content.add( fill );
		}

		float btnY = landscape ? y + (ballH - 18) / 2f : y + 1;
		if (d.down){
			addStatusChip( btnX, btnY, btnW, "恢复中", 0x8899AA );
		} else {
			RedButton btnRelease = new RedButton( "放出", 5 ){
				@Override
				protected void onClick(){
					doReleaseFromBall( ball, d );
				}
			};
			btnRelease.enable( PokemonMode.canIssuePartyAction() );
			btnRelease.allowScrollDrag();
			btnRelease.givePointerPriority();
			btnRelease.setRect( btnX, btnY, btnW, 18 );
			content.add( btnRelease );
		}

		float releaseX = landscape ? btnX + btnW + 2 : btnX;
		float releaseY = landscape ? btnY : btnY + 19;
		addReleaseButton( releaseX, releaseY, btnW, d );

		Button detail = new Button(){
			@Override
			protected void onClick(){
				hide();
				GameScene.show( new WndTamedInfo( null, d ) );
			}
		};
		detail.setRect( 0, y, contentRight, ballH - 2 );
		content.add( detail );
	}

	private void doReleaseFromBall( final Pokeball ball, final PokemonMode.PetData d ){
		if (ball == null || d == null || !PokemonMode.canIssuePartyAction()) return;
		if (d.down){
			GLog.w( "这只宠物还在精灵球里恢复，暂时无法出战。" );
			return;
		}

		//队伍已满：让玩家选择替换哪一只
		final ArrayList<PokemonMode.PetData> party = PokemonMode.party();
		if (party.size() >= PokemonMode.MAX_PARTY){
			String[] opts = new String[party.size() + 1];
			for (int i = 0; i < party.size(); i++){
				opts[i] = "替换：" + party.get(i).name + "  Lv." + party.get(i).level;
			}
			opts[party.size()] = "取消";
			WndTamedParty.this.hide();
			GameScene.show( new WndOptions( "队伍已满", "选择要替换的宠物", opts ){
				@Override
				protected void onSelect( int index ){
					if (index < 0 || index >= party.size()) return;
					doRelease( ball, d, index );
				}
			} );
			return;
		}

		doRelease( ball, d, -1 );
	}

	/** 真正的放出动作：家球保持不变，被替换的宠物回到自己的家球。 */
	private void doRelease( Pokeball ball, PokemonMode.PetData released, int replaceIndex ){
		if (ball == null || released == null || !PokemonMode.canIssuePartyAction()) return;
		if (PokemonMode.isActivePet( released )) return;
		//关键：把宠物绑定到这颗球，死亡后才能回到原球而不是新建一颗空球
		released.sourceBallUid = ball.ensureUid();
		PokemonMode.PetData replaced = PokemonMode.releaseStored(
				released, Dungeon.hero.pos, replaceIndex );
		if (PokemonMode.isActivePet( released )) Dungeon.hero.spendAndNext(
				com.shatteredpixel.shatteredpixeldungeon.actors.Actor.TICK );
		//家球模型：本球仍由 released 携带，不能清空或塞入别的宠物
		ball.storedPet = released;
		ball.lastPet = released;
		if (replaced != null){
			GLog.p( replaced.name + " 回到了自己的精灵球。" );
		}
		WndTamedParty.this.hide();
	}

	// ==================== 放生 ====================

	private void addReleaseButton( float x, float y, float w, final PokemonMode.PetData d ){
		RedButton btnRelease = new RedButton( "放生", 5 ){
			@Override
			protected void onClick(){
				if (PokemonMode.canIssuePartyAction()){
					confirmRelease( d );
				}
			}
		};
		btnRelease.enable( PokemonMode.canIssuePartyAction() );
		btnRelease.allowScrollDrag();
		btnRelease.givePointerPriority();
		btnRelease.setRect( x, y, w, 18 );
		content.add( btnRelease );
	}

	private void confirmRelease( final PokemonMode.PetData d ){
		final boolean active = PokemonMode.isActivePet( d );
		boolean inParty = false;
		for (PokemonMode.PetData p : PokemonMode.party()){
			if (p == d) { inParty = true; break; }
		}
		final boolean last = inParty && PokemonMode.party().size() <= 1;

		StringBuilder body = new StringBuilder();
		body.append( "放生后 " ).append( d.name ).append( " 将永久离开，专属精灵球会消失。\n" );
		body.append( "返还：普通精灵球 ×1。" );
		if (active){
			body.append( "\n放生后会尝试自动放出下一只存活宠物。" );
		}
		if (last){
			body.append( "\n这是队伍中最后一只宠物，放生后怪物会攻击你。" );
		}

		hide();
		GameScene.show( new WndOptions( "放生 " + d.name, body.toString(), "确认放生", "取消" ){
			@Override
			protected void onSelect( int index ){
				if (index == 0){
					if (PokemonMode.releasePet( d )){
						GameScene.show( new WndTamedParty() );
					} else {
						GLog.w( "这只宠物暂时无法放生。" );
					}
				} else {
					GameScene.show( new WndTamedParty() );
				}
			}
		} );
	}

	// ==================== 公共小部件 ====================

	private void addStatusChip( float x, float y, float w, String text, int color ){
		ColorBlock bg = new ColorBlock( w, 18, 0xCC242424 );
		bg.x = x; bg.y = y; bg.size( w, 18 );
		content.add( bg );

		ColorBlock line = new ColorBlock( w, 1, color );
		line.x = x; line.y = y; line.size( w, 1 );
		content.add( line );

		RenderedTextBlock label = PixelScene.renderTextBlock( text, 5 );
		label.hardlight( color );
		label.setPos( x + (w - label.width()) / 2f, y + 6 );
		content.add( label );
	}

	private void addPortrait( float y, PokemonMode.PetData d, float rowHeight ){
		CharSprite portrait = portraitFor( d );
		if (portrait == null) return;

		float max = Math.max( portrait.width(), portrait.height() );
		float scale = max > 0 ? Math.min( 1f, PORTRAIT / max ) : 1f;
		portrait.scale.set( scale );
		portrait.x = 4 + (PORTRAIT - portrait.width() * scale) / 2f;
		portrait.y = y + (rowHeight - portrait.height() * scale) / 2f;
		content.add( portrait );
	}

	private CharSprite portraitFor( PokemonMode.PetData d ){
		try {
			if (d == null || d.spriteClass == null || d.spriteClass.isEmpty()) return null;
			Class<?> c = Class.forName( d.spriteClass );
			if (CharSprite.class.isAssignableFrom( c )){
				CharSprite s = (CharSprite)Reflection.newInstance( c );
				s.idle();
				return s;
			}
		} catch (Exception ignored){
		}
		return null;
	}

	private String traitNames( PokemonMode.PetData d ){
		StringBuilder sb = new StringBuilder();
		if (d.trait1 >= 0 && d.trait1 < PetTrait.values().length){
			sb.append( PetTrait.values()[d.trait1].cn );
		}
		if (d.trait2 >= 0 && d.trait2 < PetTrait.values().length){
			if (sb.length() > 0) sb.append( "/" );
			sb.append( PetTrait.values()[d.trait2].cn );
		}
		return sb.toString();
	}
}
