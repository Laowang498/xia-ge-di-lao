package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.ChessGear;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ChessUnit;
import com.shatteredpixel.shatteredpixeldungeon.ChessUnitInfo;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ChessBossMob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollingGridPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 地牢之奕专属图鉴弹窗（2026-12-10）。
 *
 * 参考原版 WndJournal 的标签页 + 分组图标网格形式，提供：
 *  - 怪物图鉴（1~5 阶棋子、稀有棋子、阶段 BOSS，默认全部可见，已移出混沌元素）
 *  - 武器装备图鉴（低级装备、中级装备、特殊道具，默认全部可见）
 *
 * ChessMonsterTab / ChessGearTab 同样复用于全屏图鉴场景 DungeonChessJournalScene。
 */
public class WndChessJournal extends WndTabbed {

	public static final int WIDTH_P = 126;
	public static final int HEIGHT_P = 180;

	public static final int WIDTH_L = 216;
	public static final int HEIGHT_L = 136;

	public static int last_index = 0;

	private final ChessMonsterTab monsterTab;
	private final ChessGearTab gearTab;

	public WndChessJournal(){
		super();

		int width = PixelScene.landscape() ? WIDTH_L : WIDTH_P;
		int height = PixelScene.landscape() ? HEIGHT_L : HEIGHT_P;
		resize( width, height );

		monsterTab = new ChessMonsterTab();
		add( monsterTab );
		monsterTab.setRect( 0, 0, width, height );
		monsterTab.updateList();

		gearTab = new ChessGearTab();
		add( gearTab );
		gearTab.setRect( 0, 0, width, height );
		gearTab.updateList();

		Tab[] tabs = {
				new IconTab( new ItemSprite( ItemSpriteSheet.MOB_HOLDER ) ){
					@Override
					protected void select( boolean value ){
						super.select( value );
						monsterTab.active = monsterTab.visible = value;
						if (value) last_index = 0;
					}
					@Override
					protected String hoverText(){
						return "怪物图鉴";
					}
				},
				new IconTab( new ItemSprite( ItemSpriteSheet.WEAPON_HOLDER ) ){
					@Override
					protected void select( boolean value ){
						super.select( value );
						gearTab.active = gearTab.visible = value;
						if (value) last_index = 1;
					}
					@Override
					protected String hoverText(){
						return "武器装备图鉴";
					}
				}
		};

		for (Tab tab : tabs){
			add( tab );
		}
		layoutTabs();
		select( Math.max( 0, Math.min( tabs.length - 1, last_index ) ) );
	}

	/** 缩放精灵以适配原版 17×17 图鉴格的 GridItem。 */
	private static class CodexGridItem extends ScrollingGridPane.GridItem {

		private final Runnable onTap;

		CodexGridItem( Image srcIcon, Runnable onTap ){
			super( srcIcon );
			this.onTap = onTap;
			fitIcon();
		}

		private void fitIcon(){
			if (icon == null) return;
			float maxDim = Math.max( icon.width, icon.height );
			if (maxDim > 15f){
				icon.scale.set( 15f / maxDim );
			}
		}

		@Override
		public boolean onClick( float x, float y ){
			if (inside( x, y )){
				if (onTap != null) onTap.run();
				return true;
			}
			return false;
		}
	}

	// ======================== 怪物图鉴（含 1~5 阶、稀有棋子、阶段 BOSS） ========================

	public static class ChessMonsterTab extends Component {

		private ScrollingGridPane grid;
		private static float scrollPos = 0f;

		private static final String[] TIER_TITLES = {
				"", "一阶棋子", "二阶棋子", "三阶棋子", "四阶棋子", "五阶棋子"
		};

		private static final class BossEntry {
			final ChessBossMob.Kind kind;
			final int stage;
			final String waveLabel;
			final String mechanism;

			BossEntry( ChessBossMob.Kind kind, int stage, String waveLabel, String mechanism ){
				this.kind = kind;
				this.stage = stage;
				this.waveLabel = waveLabel;
				this.mechanism = mechanism;
			}
		}

		private static final BossEntry[] BOSS_ENTRIES = {
				new BossEntry( ChessBossMob.Kind.GOO, 1, "第 10 波 · 一阶段首领",
						"近战重击首领。周期性蓄力发动高额范围重砸，前排承伤压力极大。" ),
				new BossEntry( ChessBossMob.Kind.TENGU, 2, "第 20 波 · 二阶段首领",
						"远程刺客首领。每 3 回合固定瞬移至距所有敌方最远的棋盘格，瞬移落位后立即连续发射 3 枚手里剑（优先索敌不同目标，每枚 5～12 伤害）。" ),
				new BossEntry( ChessBossMob.Kind.RZB, 3, "第 30 波 · 三阶段首领",
						"固定炮台首领。每 " + ChessBossMob.RZB_VOLLEY_INTERVAL + " 回合发动导弹齐射（首发 "
								+ ChessBossMob.RZB_FIRST_MISSILES + " 枚，每次齐射递增 "
								+ ChessBossMob.RZB_MISSILE_GROWTH + " 枚，每枚 "
								+ ChessBossMob.RZB_MISSILE_MIN + "～" + ChessBossMob.RZB_MISSILE_MAX
								+ " 伤害，射程 " + ChessBossMob.RZB_MISSILE_RANGE + " 格）；"
								+ "生命首次低于 50% 时获得 50% 最大生命值护盾（每回合衰减 5%）。" ),
				new BossEntry( ChessBossMob.Kind.TIME_LORD, 4, "第 40 波 · 四阶段首领",
						"攻击 10～20。回溯至两次自身行动开始前的生命并清除负面状态，冷却 6 回合。生命首次低于 50% 时在棋盘四角召出 4 个半血半攻镜像；"
								+ "镜像只发射不限射程的魔法飞弹并优先攻击前排。本体不可选取、停行动与技能，待镜像全部阵亡后于原位出现。"
								+ "每 3 次攻击成功后，下次命中附加 50% 真实伤害；每 7 次命中把目标随机传送到距离目标 2 格的合法棋盘格。" ),
				new BossEntry( ChessBossMob.Kind.YOG, 5, "第 50 波 · 五阶段最终首领",
						"古神本体固定不动，不进行普攻：每 " + ChessBossMob.YOG_LASER_INTERVAL + " 回合释放六向直线激光（每道 "
								+ ChessBossMob.YOG_LASER_MIN + "～" + ChessBossMob.YOG_LASER_MAX
								+ " + 目标 " + Math.round(ChessBossMob.YOG_LASER_MAX_HP_PCT * 100f)
								+ "% 最大生命值魔法伤害）；"
								+ "每损失 25% 最大生命召唤 1 尊巨手（共 3 次，场上最多同时存在 4 尊巨手）。"
								+ "场上存在任意巨手时古神本体完全无敌！" ),
				new BossEntry( ChessBossMob.Kind.FIST_FIRE, 5, "第 50 波 · 古神召唤巨手",
						"古神护卫巨手之一，拥有强力近战与火焰压制能力；需优先击杀以解除古神无敌。" ),
				new BossEntry( ChessBossMob.Kind.FIST_SOIL, 5, "第 50 波 · 古神召唤巨手",
						"古神护卫巨手之一，偏向稳健抗伤与近战推进；需击杀以解除古神无敌。" ),
				new BossEntry( ChessBossMob.Kind.FIST_ROT, 5, "第 50 波 · 古神召唤巨手",
						"古神护卫巨手之一，附带腐化持续压制能力；需击杀以解除古神无敌。" ),
				new BossEntry( ChessBossMob.Kind.FIST_RUST, 5, "第 50 波 · 古神召唤巨手",
						"古神护卫巨手之一，拥有高达 600 点基础生命与更高近战伤害，是五尊巨手中最厚重的一尊。" ),
				new BossEntry( ChessBossMob.Kind.FIST_BRIGHT, 5, "第 50 波 · 古神召唤巨手",
						"古神护卫巨手之一，攻守均衡并能远程施压；需击杀以解除古神无敌。" ),
				new BossEntry( ChessBossMob.Kind.PERFECT_MECHA, 3, "对弈事件第 10 波 · 剧情首领",
						"咕璐璐水晶对弈事件最终波登场的固定远程机甲首领，火力猛烈且具备高护甲。" )
		};

		@Override
		protected void createChildren(){
			grid = new ScrollingGridPane();
			add( grid );
		}

		@Override
		protected void layout(){
			super.layout();
			grid.setRect( x, y, width, height );
		}

		public void updateList(){
			grid.clear();
			grid.addHeader( "_地牢之弈 · 怪物图鉴_", 9, true );
			grid.addHeader( "点击任意棋子或阶段首领查看属性与技能（已移除混沌元素）", 6, true );

			// 1~5 阶普通池（全局单位归入下方「全局棋子」分组，避免跨 5 阶重复展示）
			for (int tier = 1; tier <= 5; tier++){
				int[] kinds = ChessUnit.tierKinds( tier );
				// 去重保护（如二阶蝇群）
				ArrayList<Integer> unique = new ArrayList<>();
				for (int k : kinds){
					if (ChessUnit.isGlobalKind( k )) continue;
					if (!unique.contains( k )) unique.add( k );
				}
				grid.addHeader( "_" + TIER_TITLES[tier] + "_ (" + unique.size() + ")" );
				for (int kind : unique){
					final int fKind = kind;
					final int fTier = tier;
					ChessUnit preview = ChessUnit.codexPreview( fKind, fTier, 1 );
					Image icon = preview.icon();
					if (icon == null) icon = new ItemSprite( ItemSpriteSheet.MOB_HOLDER );
					CodexGridItem item = new CodexGridItem( icon, () ->
							ShatteredPixelDungeon.scene().addToFront( new WndChessUnitCodex( fKind, fTier, false ) ) );
					grid.addItem( item );
				}
			}

			// 全局棋子（1~5 阶均出现，属性随阶段变化）
			grid.addHeader( "_精灵专属棋子_" );
			ChessUnit tendril = ChessUnit.codexPreview(ChessUnit.KIND_ELF_TENDRIL, 1, 1);
			grid.addItem(new CodexGridItem(tendril.icon(), () ->
					ShatteredPixelDungeon.scene().addToFront(new WndChessUnitCodex(ChessUnit.KIND_ELF_TENDRIL, 1, false))));

			int[] globals = { ChessUnit.KIND_STATUE, ChessUnit.KIND_BIG_MOUTH_PLANT, ChessUnit.KIND_PIRANHA_PLANT };
			grid.addHeader( "_全局棋子 · 1～5阶_ (" + globals.length + ")" );
			for (int gKind : globals){
				final int fKind = gKind;
				final boolean isRare = ChessUnit.isRareKind( fKind );
				ChessUnit preview = ChessUnit.codexPreview( fKind, 1, 1 );
				Image icon = preview.icon();
				if (icon == null) icon = new ItemSprite( ItemSpriteSheet.MOB_HOLDER );
				CodexGridItem item = new CodexGridItem( icon, () ->
						ShatteredPixelDungeon.scene().addToFront( new WndChessUnitCodex( fKind, 1, isRare ) ) );
				if (isRare) item.hardLightBG( 1.25f, 1.05f, 0.55f );
				else item.hardLightBG( 0.72f, 1.05f, 0.90f );
				grid.addItem( item );
			}

			// 稀有棋子池（汇总 1~5 阶，全局稀有已单独展示，跨阶稀有去重）
			ArrayList<int[]> rares = new ArrayList<>();
			ArrayList<Integer> seenRareKinds = new ArrayList<>();
			for (int tier = 1; tier <= 5; tier++){
				for (int kind : ChessUnit.rareKinds( tier )){
					if (ChessUnit.isGlobalKind( kind ) || seenRareKinds.contains( kind )) continue;
					seenRareKinds.add( kind );
					rares.add( new int[]{ kind, tier } );
				}
			}
			grid.addHeader( "_稀有棋子_ (" + rares.size() + ")" );
			for (int[] entry : rares){
				final int fKind = entry[0];
				final int fTier = entry[1];
				ChessUnit preview = ChessUnit.codexPreview( fKind, fTier, 1 );
				Image icon = preview.icon();
				if (icon == null) icon = new ItemSprite( ItemSpriteSheet.MOB_HOLDER );
				CodexGridItem item = new CodexGridItem( icon, () ->
						ShatteredPixelDungeon.scene().addToFront( new WndChessUnitCodex( fKind, fTier, true ) ) );
				item.hardLightBG( 1.25f, 1.05f, 0.55f );
				grid.addItem( item );
			}

			// 阶段 BOSS
			grid.addHeader( "_阶段 BOSS_ (" + BOSS_ENTRIES.length + ")" );
			for (BossEntry boss : BOSS_ENTRIES){
				final BossEntry fBoss = boss;
				ChessBossMob preview = new ChessBossMob( boss.kind, boss.stage );
				Image icon = preview.bossIcon();
				if (icon == null) icon = new ItemSprite( ItemSpriteSheet.MOB_HOLDER );
				CodexGridItem item = new CodexGridItem( icon, () ->
						ShatteredPixelDungeon.scene().addToFront( new WndChessBossCodex( fBoss ) ) );
				item.hardLightBG( 1.25f, 0.68f, 0.68f );
				grid.addItem( item );
			}

			//2026-12-10 修复图鉴条目全部叠在原点(0,0)的严重错乱：必须等内容全部加完再 setRect
			//——ScrollPane 的 setRect 才会触发网格排版（同 WndJournal.CatalogTab 既定模式）
			grid.setRect( x, y, width, height );
			grid.scrollTo( 0, scrollPos );
		}

		@Override
		public void destroy(){
			if (grid != null){
				scrollPos = grid.content().camera.scroll.y;
			}
			super.destroy();
		}
	}

	// ======================== 武器 / 装备图鉴 ========================

	public static class ChessGearTab extends Component {

		private ScrollingGridPane grid;
		private static float scrollPos = 0f;

		@Override
		protected void createChildren(){
			grid = new ScrollingGridPane();
			add( grid );
		}

		@Override
		protected void layout(){
			super.layout();
			grid.setRect( x, y, width, height );
		}

		public void updateList(){
			grid.clear();
			grid.addHeader( "_地牢之弈 · 武器装备图鉴_", 9, true );
			grid.addHeader( "点击任意装备或特殊道具查看档位、价格与效果", 6, true );

			ArrayList<ChessGear.Kind> low = new ArrayList<>();
			ArrayList<ChessGear.Kind> mid = new ArrayList<>();
			ArrayList<ChessGear.Kind> high = new ArrayList<>();
			ArrayList<ChessGear.Kind> artifacts = new ArrayList<>();
			ArrayList<ChessGear.Kind> special = new ArrayList<>();
			for (ChessGear.Kind k : ChessGear.Kind.values()){
				if (k.grade == ChessGear.Grade.ARTIFACT){
					artifacts.add(k);
				} else if (!k.isOrdinary()){
					special.add( k );
				} else if (k.isHigh()){
					high.add( k );
				} else if (k.middle){
					mid.add( k );
				} else {
					low.add( k );
				}
			}

			grid.addHeader( "_低级装备 · 40 金_ (" + low.size() + ")" );
			for (ChessGear.Kind k : low){
				final ChessGear.Kind fk = k;
				CodexGridItem item = new CodexGridItem( new ItemSprite( fk.image ), () ->
						ShatteredPixelDungeon.scene().addToFront( new WndChessGearCodex( fk ) ) );
				grid.addItem( item );
			}

			grid.addHeader( "_中级装备 · 60 金_ (" + mid.size() + ")" );
			for (ChessGear.Kind k : mid){
				final ChessGear.Kind fk = k;
				CodexGridItem item = new CodexGridItem( new ItemSprite( fk.image ), () ->
						ShatteredPixelDungeon.scene().addToFront( new WndChessGearCodex( fk ) ) );
				item.hardLightBG( 0.72f, 0.96f, 1.25f );
				grid.addItem( item );
			}

			grid.addHeader( "_高级装备 · 210 金（2 阶段后出现）_ (" + high.size() + ")" );
			for (ChessGear.Kind k : high){
				final ChessGear.Kind fk = k;
				CodexGridItem item = new CodexGridItem( new ItemSprite( fk.image ), () ->
						ShatteredPixelDungeon.scene().addToFront( new WndChessGearCodex( fk ) ) );
				item.hardLightBG( 1.30f, 0.82f, 0.45f );
				grid.addItem( item );
			}

			grid.addHeader( "_" + Messages.get(ChessGear.class, "artifact_grade") + "_ (" + artifacts.size() + ")" );
			for (ChessGear.Kind k : artifacts){
				final ChessGear.Kind fk = k;
				CodexGridItem item = new CodexGridItem( new ItemSprite( fk.image ), () ->
						ShatteredPixelDungeon.scene().addToFront( new WndChessGearCodex( fk ) ) );
				item.hardLightBG( 1.15f, 0.75f, 1.30f );
				grid.addItem( item );
			}

			grid.addHeader( "_特殊道具_ (" + special.size() + ")" );
			for (ChessGear.Kind k : special){
				final ChessGear.Kind fk = k;
				CodexGridItem item = new CodexGridItem( new ItemSprite( fk.image ), () ->
						ShatteredPixelDungeon.scene().addToFront( new WndChessGearCodex( fk ) ) );
				item.hardLightBG( 1.25f, 1.05f, 0.55f );
				grid.addItem( item );
			}

			//2026-12-10 修复图鉴条目全部叠在原点(0,0)的严重错乱：必须等内容全部加完再 setRect
			grid.setRect( x, y, width, height );
			grid.scrollTo( 0, scrollPos );
		}

		@Override
		public void destroy(){
			if (grid != null){
				scrollPos = grid.content().camera.scroll.y;
			}
			super.destroy();
		}
	}

	// ======================== 棋子详情弹窗（支持 1★ / 2★ / 3★ 切换） ========================

	public static class WndChessUnitCodex extends Window {

		private static final int PAD = 5;
		private static final int BTN_H = 16;

		private final int kind;
		private int tier;
		private int currentStar = 1;
		private final boolean rare;
		private final int cardW;

		private Image icon;
		private RenderedTextBlock title;
		private RenderedTextBlock sub;
		private final StyledButton[] starBtns = new StyledButton[3];
		private final StyledButton[] tierBtns;
		private final int[] tierChoices;
		private ScrollPane pane;
		private StyledButton btnClose;
		private float bodyTop;

		public WndChessUnitCodex( int kind, int tier, boolean rare ){
			super();
			this.kind = kind;
			this.tier = tier;
			this.rare = rare;
			this.cardW = (int)Math.min( 162, PixelScene.uiCamera.width - 12 );

			if (ChessUnit.isGlobalKind( kind )){
				tierChoices = new int[]{ 1, 2, 3, 4, 5 };
			} else if (kind == ChessUnit.KIND_HORNED_SHEEP){
				tierChoices = new int[]{ 3, 4 };
			} else if (kind == ChessUnit.KIND_MYSTERIOUS_ASSASSIN || kind == ChessUnit.KIND_FETID_RAT){
				tierChoices = new int[]{ 1, 2 };
			} else {
				tierChoices = null;
			}

			float btnW = (cardW - PAD * 4) / 3f;
			for (int i = 0; i < 3; i++){
				final int star = i + 1;
				starBtns[i] = new StyledButton( Chrome.Type.GREY_BUTTON_TR, star + "星", 7 ){
					@Override
					protected void onClick(){
						showStar( star );
					}
				};
				starBtns[i].setRect( PAD + i * (btnW + PAD), 32, btnW, BTN_H );
				add( starBtns[i] );
			}
			bodyTop = starBtns[0].bottom() + 4;

			if (tierChoices != null){
				tierBtns = new StyledButton[tierChoices.length];
				float tw = (cardW - PAD * (tierChoices.length + 1)) / (float) tierChoices.length;
				for (int i = 0; i < tierChoices.length; i++){
					final int t = tierChoices[i];
					tierBtns[i] = new StyledButton( Chrome.Type.GREY_BUTTON_TR, t + "阶", 6 ){
						@Override
						protected void onClick(){
							WndChessUnitCodex.this.tier = t;
							showStar( currentStar );
						}
					};
					tierBtns[i].setRect( PAD + i * (tw + PAD), bodyTop, tw, 14 );
					add( tierBtns[i] );
				}
				bodyTop = tierBtns[0].bottom() + 4;
			} else {
				tierBtns = null;
			}

			btnClose = new StyledButton( Chrome.Type.GREY_BUTTON_TR, "关闭", 7 ){
				@Override
				protected void onClick(){
					hide();
				}
			};
			add( btnClose );

			showStar( 1 );
		}

		private void showStar( int star ){
			currentStar = star;
			for (int i = 0; i < 3; i++){
				starBtns[i].textColor( (i + 1 == star) ? TITLE_COLOR : 0xFFFFFF );
			}
			if (tierBtns != null){
				for (int i = 0; i < tierBtns.length; i++){
					tierBtns[i].textColor( tierChoices[i] == tier ? TITLE_COLOR : 0xFFFFFF );
				}
			}
			if (icon != null){ remove( icon ); icon.destroy(); }
			if (title != null){ remove( title ); title.destroy(); }
			if (sub != null){ remove( sub ); sub.destroy(); }
			if (pane != null){ remove( pane ); pane.destroy(); }

			ChessUnit u = ChessUnit.codexPreview( kind, tier, star );
			icon = u.icon();
			if (icon != null){
				float maxD = Math.max( icon.width, icon.height );
				icon.scale.set( 20f / Math.max( 1f, maxD ) );
				icon.x = PAD;
				icon.y = PAD;
				add( icon );
			}

			int nameX = PAD + 25;
			title = PixelScene.renderTextBlock( u.name() + (rare ? "（稀有）" : ""), 8 );
			title.hardlight( rare ? 0xFFD966 : TITLE_COLOR );
			title.maxWidth( cardW - nameX - PAD );
			title.setPos( nameX, PAD );
			add( title );

			int price = DungeonChessEventController.priceForTier( tier, kind );
			String roleName = roleDisplay( u.role() );
			sub = PixelScene.renderTextBlock(
					kind == ChessUnit.KIND_ELF_TENDRIL ? "精灵专属 · " + roleName + " · 人口 0"
							: tier + "阶 · " + roleName + " · 人口 " + u.populationCost + " · 售价 " + price + " 金", 6 );
			sub.hardlight( 0xCFE3F4 );
			sub.maxWidth( cardW - nameX - PAD );
			sub.setPos( nameX, title.bottom() + 2 );
			add( sub );

			Component content = new Component();
			float bodyW = cardW - PAD * 2;
			float y = 0;

			int tankDr = u.tankPhysicalDamageReductionPct();
			String statText = "生命值：" + u.maxHp
					+ "    攻击力：" + u.attackMin + "～" + u.attackMax
					+ "\n护甲值：" + u.defenseMin + "～" + u.defenseMax
					+ "    攻击距离：" + ChessUnitInfo.attackRange( u )
					+ (tankDr > 0 ? "\n物理减免：" + tankDr + "%" : "")
					 + (kind == ChessUnit.KIND_ANTI_MAGIC_GARGOYLE ? "\n基础魔抗：" + (u.star - 1) + "～" + (u.star == 3 ? 15 : u.star == 2 ? 13 : 12) : "")
					+ (kind == ChessUnit.KIND_DWARF_MAGISTER ? "\n基础魔抗：1～3" : "")
					+ "\n攻速加成：+" + u.baseAttackSpeed + "%"
					+ (u.critChance > 0 ? "    暴击率：" + u.critChance + "%" : "");
			RenderedTextBlock stats = PixelScene.renderTextBlock( statText, 6 );
			stats.hardlight( 0xE6F2FF );
			stats.maxWidth( (int)bodyW - 4 );
			ColorBlock statBg = new ColorBlock( bodyW, stats.height() + 6, 0x55121822 );
			statBg.x = 0;
			statBg.y = y;
			content.add( statBg );
			stats.setPos( 2, y + 3 );
			content.add( stats );
			y = statBg.y + statBg.height() + 5;

			// 技能信息（复用 ChessUnitInfo）
			Mob dummy = ChessUnit.createMob( kind );
			dummy.chessUnit = u;
			List<ChessUnitInfo.Skill> skills = ChessUnitInfo.skills( dummy );
			if (skills != null && !skills.isEmpty()){
				RenderedTextBlock sh = PixelScene.renderTextBlock( "技能与特性", 7 );
				sh.hardlight( TITLE_COLOR );
				sh.setPos( 0, y );
				content.add( sh );
				y = sh.bottom() + 3;

				for (ChessUnitInfo.Skill sk : skills){
					String tag = sk.active ? "[主动] " : "[被动] ";
					RenderedTextBlock sn = PixelScene.renderTextBlock( tag + sk.name, 6 );
					sn.hardlight( sk.active ? 0xFFE680 : 0x9BE0FF );
					sn.maxWidth( (int)bodyW );
					sn.setPos( 0, y );
					content.add( sn );
					y = sn.bottom() + 1;

					String detail = sk.effect;
					if (sk.cooldown != null && !sk.cooldown.isEmpty()){
						detail += "\n（" + sk.cooldown + "）";
					}
					RenderedTextBlock sd = PixelScene.renderTextBlock( detail, 6 );
					sd.hardlight( 0xD0DCE8 );
					sd.maxWidth( (int)bodyW );
					sd.setPos( 0, y );
					content.add( sd );
					y = sd.bottom() + 4;
				}
			} else {
				RenderedTextBlock none = PixelScene.renderTextBlock( "常规作战棋子，无额外特殊技能。", 6 );
				none.hardlight( 0xA8B8C8 );
				none.maxWidth( (int)bodyW );
				none.setPos( 0, y );
				content.add( none );
				y = none.bottom() + 4;
			}

			content.setSize( bodyW, y );
			pane = new ScrollPane( content );
			add( pane );
			float maxPaneH = PixelScene.uiCamera.height - bodyTop - BTN_H - 28;
			float paneH = Math.max( 28, Math.min( y, maxPaneH ) );
			btnClose.setRect( PAD, bodyTop + paneH + 5, cardW - PAD * 2, BTN_H );
			resize( cardW, (int)Math.ceil( btnClose.bottom() + PAD ) );
			pane.setRect( PAD, bodyTop, bodyW, paneH );
			pane.scrollTo( 0, 0 );
		}

		private static String roleDisplay( ChessUnit.Role role ){
			if (role == null) return "近战";
			switch (role){
				case TANK: return "坦克";
				case RANGED: return "远程";
				case MAGE: return "法师";
				case SPECIAL: return "特殊";
				case ASSASSIN: return "刺客";
				default: return "战士";
			}
		}
	}

	// ======================== 阶段 BOSS 详情弹窗 ========================

	public static class WndChessBossCodex extends Window {

		private static final int PAD = 6;

		public WndChessBossCodex( ChessMonsterTab.BossEntry entry ){
			super();
			int w = (int)Math.min( 162, PixelScene.uiCamera.width - 12 );
			ChessBossMob mob = new ChessBossMob( entry.kind, entry.stage );

			Image icon = mob.bossIcon();
			float y = PAD;
			if (icon != null){
				float maxD = Math.max( icon.width, icon.height );
				icon.scale.set( 22f / Math.max( 1f, maxD ) );
				icon.x = PAD;
				icon.y = y;
				add( icon );
			}

			int nameX = PAD + 27;
			RenderedTextBlock title = PixelScene.renderTextBlock( mob.bossTitle(), 9 );
			title.hardlight( 0xFF7777 );
			title.maxWidth( w - nameX - PAD );
			title.setPos( nameX, y );
			add( title );

			RenderedTextBlock wave = PixelScene.renderTextBlock( entry.waveLabel, 6 );
			wave.hardlight( TITLE_COLOR );
			wave.maxWidth( w - nameX - PAD );
			wave.setPos( nameX, title.bottom() + 2 );
			add( wave );

			y = Math.max( PAD + 24, wave.bottom() + 5 );

			int atkMin = entry.kind == ChessBossMob.Kind.TIME_LORD
					? com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ChessTimeLordRules.ATK_MIN : mob.bossAtkMin();
			int atkMax = entry.kind == ChessBossMob.Kind.TIME_LORD
					? com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ChessTimeLordRules.ATK_MAX : mob.bossAtkMax();
			String atkStr = atkMin == 0 && atkMax == 0 ? "无普攻（纯技能输出）" : atkMin + "～" + atkMax;
			String statText = "基础生命：" + mob.HT
					+ "\n攻击力：" + atkStr
					+ "\n护甲值：" + mob.bossDrMin() + "～" + mob.bossDrMax()
					+ "\n特性：" + (mob.bossRanged() ? "远程单位" : "近战单位")
					+ (mob.bossImmovable() ? " · 固定不动" : " · 可移动");

			RenderedTextBlock stats = PixelScene.renderTextBlock( statText, 6 );
			stats.hardlight( 0xE6F2FF );
			stats.maxWidth( w - PAD * 2 - 6 );
			ColorBlock bg = new ColorBlock( w - PAD * 2, stats.height() + 8, 0x55221216 );
			bg.x = PAD;
			bg.y = y;
			add( bg );
			stats.setPos( PAD + 3, y + 4 );
			add( stats );
			y = bg.y + bg.height() + 6;

			RenderedTextBlock mh = PixelScene.renderTextBlock( "首领机制", 7 );
			mh.hardlight( TITLE_COLOR );
			mh.setPos( PAD, y );
			add( mh );
			y = mh.bottom() + 3;

			RenderedTextBlock desc = PixelScene.renderTextBlock( entry.mechanism, 6 );
			desc.hardlight( 0xD8E4F0 );
			desc.maxWidth( w - PAD * 2 );
			desc.setPos( PAD, y );
			add( desc );
			y = desc.bottom() + 8;

			StyledButton btnClose = new StyledButton( Chrome.Type.GREY_BUTTON_TR, "关闭", 7 ){
				@Override
				protected void onClick(){
					hide();
				}
			};
			btnClose.setRect( PAD, y, w - PAD * 2, 18 );
			add( btnClose );

			resize( w, (int)Math.ceil( btnClose.bottom() + PAD ) );
		}
	}

	// ======================== 武器 / 装备详情弹窗 ========================

	public static class WndChessGearCodex extends Window {

		private static final int PAD = 6;

		public WndChessGearCodex( ChessGear.Kind kind ){
			super();
			int w = (int)Math.min( 158, PixelScene.uiCamera.width - 12 );

			Image icon = new ItemSprite( kind.image );
			icon.x = PAD;
			icon.y = PAD;
			add( icon );

			int nameX = PAD + 22;
			RenderedTextBlock title = PixelScene.renderTextBlock( kind.title(), 8 );
			title.hardlight( TITLE_COLOR );
			title.maxWidth( w - nameX - PAD );
			title.setPos( nameX, PAD );
			add( title );

			String gradeLabel;
			String priceLabel;
			if (kind.grade == ChessGear.Grade.ARTIFACT){
				gradeLabel = Messages.get(ChessGear.class, "artifact_grade");
				priceLabel = null;
			} else if (kind.isAnkh()){
				gradeLabel = "特殊道具 · 复活";
				priceLabel = (kind == ChessGear.Kind.ANKH ? "120" : "90") + " + 当前波数 × 1.5 金";
			} else if (kind.isForgeTool()){
				gradeLabel = WndChessSmith.msg("consumable");
				priceLabel = kind == ChessGear.Kind.REFORGER ? "70 + 当前波数 金" : "100 + 当前波数 × 1.3 金";
			} else if (kind.isSpecialSlot()){
				gradeLabel = WndChessSmith.msg("consumable");
				priceLabel = kind == ChessGear.Kind.EMERGENCY_BOTTLE ? "50 + 当前波数 × 1.35 金" : "15 + 当前波数 金";
			} else if (kind == ChessGear.Kind.UPGRADE_SCROLL){
				gradeLabel = WndChessSmith.msg("exclusive");
				priceLabel = null;
			} else if (kind.isDuplicator()){
				gradeLabel = "特殊道具 · 复制";
				priceLabel = "100 金";
			} else if (kind.isHigh()){
				gradeLabel = "高级装备（2 阶段后出现）";
				priceLabel = kind.grade().price + " 金";
			} else if (kind.middle){
				gradeLabel = "中级装备";
				priceLabel = kind.grade().price + " 金";
			} else {
				gradeLabel = "低级装备";
				priceLabel = kind.grade().price + " 金";
			}

			RenderedTextBlock meta = PixelScene.renderTextBlock( priceLabel == null ? gradeLabel : gradeLabel + " · 价格 " + priceLabel, 6 );
			meta.hardlight( 0xCFE3F4 );
			meta.maxWidth( w - nameX - PAD );
			meta.setPos( nameX, title.bottom() + 2 );
			add( meta );

			float y = Math.max( icon.y + icon.height() + 5, meta.bottom() + 6 );
			ColorBlock sep = new ColorBlock( w - PAD * 2, 1, 0xFF444444 );
			sep.x = PAD;
			sep.y = y;
			add( sep );
			y += 5;

			RenderedTextBlock desc = PixelScene.renderTextBlock( kind.codexDetails(), 6 );
			desc.hardlight( 0xE6F2FF );
			desc.maxWidth( w - PAD * 2 );
			desc.setPos( PAD, y );
			add( desc );
			y = desc.bottom() + 8;

			StyledButton btnClose = new StyledButton( Chrome.Type.GREY_BUTTON_TR, "关闭", 7 ){
				@Override
				protected void onClick(){
					hide();
				}
			};
			btnClose.setRect( PAD, y, w - PAD * 2, 18 );
			add( btnClose );

			resize( w, (int)Math.ceil( btnClose.bottom() + PAD ) );
		}
	}
}
