/*
 * 虾哥地牢 —— 机关师「能工巧匠」制作主动键（M5 重制 F3a）
 *
 * 与天赋主动技同款金色像素键（20×24），由 Toolbar 排进「背包按钮上方」的竖排。
 * 仅机关师且「能工巧匠」天赋点亮后显示；冷却中盖上灰罩并显示剩余回合。
 * 点击打开 3×3 制作界面（WndCrafting）。
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerCraft;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCrafting;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.noosa.ColorBlock;

public class EngineerCraftButton extends Button {

	public static final int W = 20;
	public static final int H = 24;

	private static final int SHADE_COLOR = 0x000000B4;

	//金色像素键配色（与 TalentQuickButton / PetSkillButton / GasShieldQuickButton 一致）
	private static final int GOLD_MAIN = 0xC9A227;
	private static final int GOLD_HI   = 0xE8C552;
	private static final int GOLD_LO   = 0x7A5A12;
	private static final int PANEL     = 0xF2E8D0;
	private static final int PANEL_IN  = 0x9C8A5E;
	private static final int BORDER     = 2;

	private ItemSprite icon;
	private ColorBlock[] bgParts;
	private ColorBlock coolShade;
	private RenderedTextBlock coolText;

	private int lastCd = -1;
	private int lastUiState = -2;

	public EngineerCraftButton(){
		super();
		setSize( W, H );
		visible = false;
	}

	@Override
	protected void createChildren(){
		super.createChildren();

		bgParts = new ColorBlock[]{
				new ColorBlock( 1, 1, GOLD_MAIN ),
				new ColorBlock( 1, 1, GOLD_HI ),
				new ColorBlock( 1, 1, GOLD_HI ),
				new ColorBlock( 1, 1, GOLD_LO ),
				new ColorBlock( 1, 1, GOLD_LO ),
				new ColorBlock( 1, 1, PANEL ),
				new ColorBlock( 1, 1, PANEL_IN ),
				new ColorBlock( 1, 1, PANEL_IN ),
				new ColorBlock( 1, 1, PANEL_IN ),
				new ColorBlock( 1, 1, PANEL_IN )
		};
		for (ColorBlock c : bgParts){
			add( c );
		}

		icon = new ItemSprite( ItemSpriteSheet.ARTIFACT_TOOLKIT ); // 占位：专属图标审核后再替换
		add( icon );

		coolShade = new ColorBlock( 1, 1, SHADE_COLOR );
		coolShade.visible = false;
		add( coolShade );

		coolText = PixelScene.renderTextBlock( 8 );
		coolText.hardlight( 0xFFFFFF );
		coolText.visible = false;
		add( coolText );
	}

	@Override
	protected void layout(){
		super.layout();

		width = W;
		height = H;

		bgParts[0].x = x; bgParts[0].y = y; bgParts[0].size( W, H );
		bgParts[1].x = x; bgParts[1].y = y; bgParts[1].size( W, 1 );
		bgParts[2].x = x; bgParts[2].y = y; bgParts[2].size( 1, H );
		bgParts[3].x = x; bgParts[3].y = y + H - 1; bgParts[3].size( W, 1 );
		bgParts[4].x = x + W - 1; bgParts[4].y = y; bgParts[4].size( 1, H );

		float panelX = x + BORDER;
		float panelY = y + BORDER;
		float panelW = W - BORDER * 2f;
		float panelH = H - BORDER * 2f;
		bgParts[5].x = panelX; bgParts[5].y = panelY; bgParts[5].size( panelW, panelH );
		bgParts[6].x = panelX; bgParts[6].y = panelY; bgParts[6].size( panelW, 1 );
		bgParts[7].x = panelX; bgParts[7].y = panelY + panelH - 1; bgParts[7].size( panelW, 1 );
		bgParts[8].x = panelX; bgParts[8].y = panelY; bgParts[8].size( 1, panelH );
		bgParts[9].x = panelX + panelW - 1; bgParts[9].y = panelY; bgParts[9].size( 1, panelH );

		if (icon != null){
			icon.x = PixelScene.align( x + (W - icon.width()) / 2f );
			icon.y = PixelScene.align( y + (H - icon.height()) / 2f );
		}

		if (coolShade != null){
			coolShade.x = x;
			coolShade.y = y;
		}
		placeCoolText();
	}

	private void placeCoolText(){
		if (coolText != null){
			coolText.setPos(
					PixelScene.align( x + (W - coolText.width()) / 2f ),
					PixelScene.align( y + (H - coolText.height()) / 2f ) );
		}
	}

	@Override
	public void update(){
		super.update();

		Hero hero = Dungeon.hero;
		boolean show = hero != null && hero.isAlive()
				&& EngineerCraft.isUnlocked( hero )
				//变身期间（机甲/守卫/终结者）隐藏玩家天赋主动技（2026-11-27 用户反馈）
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm.isActive( hero )
				&& !SpectatorMode.active;

		visible = show;
		if (!show){
			lastCd = -1;
			lastUiState = -2;
			return;
		}

		int cd = EngineerCraft.cooldownRemaining( hero );
		boolean ready = hero.ready;
		int uiState = cd > 0 ? -1 : (ready ? 1 : 0);

		if (uiState != lastUiState || cd != lastCd){
			lastUiState = uiState;
			lastCd = cd;

			if (cd > 0){
				float frac = Math.min( 1f, cd / (float)EngineerCraft.COOLDOWN_TURNS );

				coolShade.visible = true;
				coolShade.size( W, Math.max( 1f, H * frac ) );

				coolText.visible = true;
				coolText.text( Integer.toString( cd ) );
				placeCoolText();

				icon.hardlight( 0.5f, 0.5f, 0.5f );
				icon.alpha( 0.55f );
				bgAlpha( 0.85f );
			} else {
				coolShade.visible = false;
				coolText.visible = false;
				icon.resetColor();
				float a = ready ? 1f : 0.4f;
				icon.alpha( a );
				bgAlpha( a );
			}
		} else if (cd > 0){
			coolShade.x = x;
			coolShade.y = y;
			placeCoolText();
		}
	}

	@Override
	protected void onClick(){
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || !hero.ready) return;
		if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.restrictsHeroActions()) return;

		// 冷却期间只打开图鉴，不允许制作或回收。
		EngineerCraft.startCrafting( hero );
	}

	@Override
	protected String hoverText(){
		Hero hero = Dungeon.hero;
		if (EngineerCraft.isCooling( hero )){
			return Messages.get(WndCrafting.class, "tooltip_cd", EngineerCraft.cooldownRemaining( hero ));
		}
		return Messages.get(WndCrafting.class, "tooltip");
	}

	public void alpha( float value ){
		bgAlpha( value );
		if (icon != null) icon.alpha( value );
	}

	private void bgAlpha( float value ){
		if (bgParts == null) return;
		for (ColorBlock c : bgParts) c.alpha( value );
	}
}
