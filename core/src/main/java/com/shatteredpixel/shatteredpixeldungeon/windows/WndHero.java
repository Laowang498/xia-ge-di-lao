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
import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfAccuracy;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEvasion;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GrowthSpear;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.quests.Quest;
import com.shatteredpixel.shatteredpixeldungeon.quests.QuestManager;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.MobTalentsPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.StatusPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentsPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;
import com.watabou.input.KeyBindings;
import com.watabou.input.KeyEvent;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;

import java.util.ArrayList;
import java.util.Locale;

public class WndHero extends WndTabbed {
	
	private static final int WIDTH		= 120;
	//窗口高度按属性页内容动态计算（底部tab栏需额外空间）
	private int HEIGHT;
	
	private StatsTab stats;
	//属性页滚动面板：窗口高度被屏幕钳制时内容可滚动（2026-11-02 横屏矮屏修复）
	private ScrollPane statsPane;
	private TalentsTab talents;
	private BuffsTab buffs;
	private DamageTab damage;
	private QuestsTab quests;

	public static int lastIdx = 0;

	public WndHero() {
		
		super();
		
		//先创建属性页以测量内容高度（statSlot 仅依赖 WIDTH，不受窗口高度影响）
		stats = new StatsTab();
		//底部tab栏高25≈留28px边距；属性页内容超高时按内容加高
		int desiredH = Math.max( (int)Math.ceil(stats.height()) + 28, 120 );

		//横屏矮屏修复：窗口总高（chrome顶边 + 窗口 + 底部tab栏25）一旦超出屏幕，
		//窗口会上下溢出被裁，底部tab栏与关闭区域不可见。
		//因此把窗口高度钳制到屏幕可用高度内，属性页内容改由滚动面板呈现。
		RectF insets = Game.platform.getSafeInsets( PlatformSupport.INSET_BLK );
		float zoom = PixelScene.uiCamera.zoom;
		float availH = PixelScene.uiCamera.height - (insets.top + insets.bottom) / zoom - 2;
		int maxH = Math.max( 100, (int)(availH - chrome.marginTop() - tabHeight()) );
		HEIGHT = Math.min( desiredH, maxH );

		resize( WIDTH, HEIGHT );
		
		//属性页装入滚动面板（底部28px留给tab栏）；窗口未被钳制时与原布局一致、不显示滚动条
		statsPane = new ScrollPane( stats );
		add( statsPane );
		statsPane.setRect( 0, 0, WIDTH, HEIGHT - 28 );

		talents = new TalentsTab();
		add(talents);
		talents.setRect(0, 0, WIDTH, HEIGHT);

		buffs = new BuffsTab();
		add( buffs );
		buffs.setRect(0, 0, WIDTH, HEIGHT);
		buffs.setupList();

		//伤害统计页签（2026-11-21）：最近 100 条造成/承受记录
		damage = new DamageTab();
		add( damage );
		damage.setRect(0, 0, WIDTH, HEIGHT);

		//弓箭手任务页：显示已接任务与进度
		quests = new QuestsTab();
		add( quests );
		quests.setRect(0, 0, WIDTH, HEIGHT);
		quests.setupList();
		
		add( new IconTab( Icons.get(Icons.RANKINGS) ) {
			protected void select( boolean value ) {
				super.select( value );
				if (selected) {
					lastIdx = 0;
					if (!stats.visible) {
						stats.initialize();
						//重建后内容尺寸可能变化，刷新滚动面板的滚动范围与滚动条
						statsPane.setRect( 0, 0, WIDTH, HEIGHT - 28 );
					}
				}
				statsPane.visible = statsPane.active = selected;
				stats.visible = stats.active = selected;
			}
		} );
		add( new IconTab( Icons.get(Icons.TALENT) ) {
			protected void select( boolean value ) {
				super.select( value );
				if (selected) lastIdx = 1;
				if (selected) StatusPane.talentBlink = 0;
				talents.visible = talents.active = selected;
			}
		} );
		add( new IconTab( Icons.get(Icons.BUFFS) ) {
			protected void select( boolean value ) {
				super.select( value );
				if (selected) lastIdx = 2;
				buffs.visible = buffs.active = selected;
			}
		} );
		add( new IconTab( Icons.get(Icons.DAMAGE) ) {
			protected void select( boolean value ) {
				super.select( value );
				if (selected) {
					lastIdx = 3;
					//每次选中都取最新记录重建（同参考：窗口打开期间游戏暂停）
					damage.build();
				}
				damage.visible = damage.active = selected;
			}
		} );
		add( new IconTab( Icons.get(Icons.JOURNAL) ) {
			protected void select( boolean value ) {
				super.select( value );
				if (selected) lastIdx = 4;
				quests.visible = quests.active = selected;
			}
		} );

		layoutTabs();

		talents.setRect(0, 0, WIDTH, HEIGHT);
		if (talents.pane instanceof TalentsPane) {
			//职业天赋页默认滚到底部（最新解锁层）；怪物天赋页从顶部开始
			talents.pane.scrollTo(0, talents.pane.content().height() - talents.pane.height());
		}
		talents.layout();

		select( lastIdx );
	}

	@Override
	public boolean onSignal(KeyEvent event) {
		if (event.pressed && KeyBindings.getActionForKey( event ) == SPDAction.HERO_INFO) {
			onBackPressed();
			return true;
		} else {
			return super.onSignal(event);
		}
	}

	@Override
	public void offset(int xOffset, int yOffset) {
		super.offset(xOffset, yOffset);
		//窗口位移后刷新属性页滚动面板的内容相机位置
		statsPane.setRect( 0, 0, WIDTH, HEIGHT - 28 );
		talents.layout();
		buffs.layout();
		damage.layout();
	}

	//作为 ScrollPane 的 content 需要 Component 基类（提供宽高尺寸接口）
	private class StatsTab extends Component {
		
		private static final int GAP = 6;
		//两列属性区：列宽=窗口一半；行间距（缩小字号后更紧凑）
		private static final float COL_W = WIDTH / 2f;
		private static final int ROW_GAP = 4;
		
		private float pos;
		
		public StatsTab() {
			initialize();
		}

		public void initialize(){

			for (Gizmo g : members){
				if (g != null) g.destroy();
			}
			clear();
			
			Hero hero = Dungeon.hero;

			IconTitle title = new IconTitle();
			title.icon( HeroSprite.avatar(hero) );
			if (hero.name().equals(hero.className()))
				title.label( Messages.get(this, "title", hero.lvl, hero.className() ).toUpperCase( Locale.ENGLISH ) );
			else
				title.label((hero.name() + "\n" + Messages.get(this, "title", hero.lvl, hero.className())).toUpperCase(Locale.ENGLISH));
			title.color(Window.TITLE_COLOR);
			title.setRect( 0, 0, WIDTH-16, 0 );
			add(title);

			IconButton infoButton = new IconButton(Icons.get(Icons.INFO)){
				@Override
				protected void onClick() {
					super.onClick();
					if (ShatteredPixelDungeon.scene() instanceof GameScene){
						GameScene.show(new WndHeroInfo(hero.heroClass));
					} else {
						ShatteredPixelDungeon.scene().addToFront(new WndHeroInfo(hero.heroClass));
					}
				}

				@Override
				protected String hoverText() {
					return Messages.titleCase(Messages.get(WndKeyBindings.class, "hero_info"));
				}

			};
			infoButton.setRect(title.right(), 0, 16, 16);
			add(infoButton);

			pos = title.bottom() + 2*GAP;

			int strBonus = hero.STR() - hero.STR;
			String strVal;
			if (Dungeon.hasLegendTalent(com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.GREAT_MAGE_HAT)) {
				//大魔法师之帽：力量固定为10——直接显示固定值与溢出点数（不再显示"基础 - 调整"）
				int over = com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.greatMageHatOverflow();
				strVal = com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.GREAT_MAGE_HAT_FIXED_STR
						+ (over > 0 ? "（溢出" + over + "）" : "");
			} else if (strBonus > 0)      strVal = hero.STR + " + " + strBonus;
			else if (strBonus < 0) strVal = hero.STR + " - " + -strBonus;
			else                   strVal = Integer.toString( hero.STR() );

			String hpVal = hero.shielding() > 0
					? hero.HP + "+" + hero.shielding() + "/" + hero.HT
					: (hero.HP) + "/" + hero.HT;

			//—— 属性区（缩小字号，两列并排；含装备当前值，不含战斗中临时状态加成）——
			statRow2( Messages.get(this, "str"), strVal,               Messages.get(this, "health"), hpVal );
			statRow2( Messages.get(this, "exp"), hero.exp + "/" + hero.maxExp(), "命中", attackDisplay( hero ) );
			statRow2( "闪避",     evasionDisplay( hero ),  "穿甲",     armorPenDisplay( hero ) );
			statRow2( "移速",     speedDisplay( hero ),    "攻速",     attackSpeedDisplay( hero ) );
			statRow2( "饥饿",     hungerDisplay( hero ),   "法术增幅", magicAmpDisplay( hero ) );
			statRow2( "暴击率",   critChanceDisplay( hero ), "暴击倍率", critMultDisplay( hero ) );
			statRow2( "伤害增幅", damageAmpDisplay( hero ), "魔抗",    magicResistDisplay( hero ) );
			statRow2( "格挡",     blockDisplay( hero ),    "防御",     defenseDisplay( hero ) );
			statRow2( "幸运",     luckDisplay( hero ),     "伤害减免", damageReductionDisplay( hero ) );

			pos += GAP;

			statSlot( Messages.get(this, "gold"), Statistics.goldCollected );
			statSlot( Messages.get(this, "depth"), Statistics.deepestFloor );
			if (Dungeon.daily){
				if (!Dungeon.dailyReplay) {
					statSlot(Messages.get(this, "daily_for"), "_" + Dungeon.customSeedText + "_");
				} else {
					statSlot(Messages.get(this, "replay_for"), "_" + Dungeon.customSeedText + "_");
				}
			} else if (!Dungeon.customSeedText.isEmpty()){
				statSlot( Messages.get(this, "custom_seed"), "_" + Dungeon.customSeedText + "_" );
			} else {
				statSlot( Messages.get(this, "dungeon_seed"), DungeonSeed.convertToCode(Dungeon.seed) );
			}

			pos += GAP;

			//同步内容尺寸：ScrollPane 依据 content 宽高判定滚动范围与滚动条可见性
			setSize( WIDTH, Math.max( pos, 1 ) );
		}

		private void statSlot( String label, String value ) {

			int size = 9;
			RenderedTextBlock txt;
			do {
				txt = PixelScene.renderTextBlock( label, size );
				size--;
			} while (txt.width() >= WIDTH * 0.55f);
			txt.setPos(0, pos + (6 - txt.height())/2);
			PixelScene.align(txt);
			add( txt );

			size = 9;
			do {
				txt = PixelScene.renderTextBlock( value, size );
				size--;
			} while (txt.width() >= WIDTH * 0.45f);
			txt.setPos(WIDTH * 0.55f, pos + (6 - txt.height())/2);
			PixelScene.align(txt);
			add( txt );
			
			pos += GAP + txt.height();
		}
		
		private void statSlot( String label, int value ) {
			statSlot( label, Integer.toString( value ) );
		}

		/** 两列并排行：左格标签/数值 + 右格标签/数值；整行高度取较高者。labelR 为 null 时仅渲染左格。 */
		private void statRow2( String labelL, String valueL, String labelR, String valueR ) {
			float h = renderStatCell( 0f, labelL, valueL );
			if (labelR != null) {
				h = Math.max( h, renderStatCell( COL_W, labelR, valueR ) );
			}
			pos += h + ROW_GAP;
		}

		/**
		 * 渲染单个两列单元格：标签靠左（自适应缩小），数值紧跟其后、占本列剩余宽度（自适应缩小）。
		 * 最小字号仍超宽时数值右对齐到列右缘，避免溢出到相邻列。返回该格文本高度。
		 */
		private float renderStatCell( float x, String label, String value ) {

			RenderedTextBlock lb = shrinkBlock( label, 7, COL_W * 0.5f );
			lb.setPos( x, pos );
			PixelScene.align( lb );
			add( lb );

			float vx = x + lb.width() + 3f;
			float avail = x + COL_W - vx - 1f;
			RenderedTextBlock vt = shrinkBlock( value, 7, avail );
			if (vt.width() > avail) {
				vx = Math.max( x + lb.width() + 1f, x + COL_W - vt.width() - 1f );
			}
			vt.setPos( vx, pos );
			PixelScene.align( vt );
			add( vt );

			return Math.max( lb.height(), vt.height() );
		}

		/** 以起始字号渲染并逐级缩小，直到宽度小于 maxW（最小 4 号），避免文本溢出单元格。 */
		private RenderedTextBlock shrinkBlock( String text, int startSize, float maxW ) {
			int size = startSize;
			RenderedTextBlock txt;
			do {
				txt = PixelScene.renderTextBlock( text, size );
				size--;
			} while (txt.width() >= maxW && size >= 4);
			return txt;
		}

		/** 命中（含装备当前值）：基础10+等级-1 × 专注环 × 武器精度(含订货惩罚)。空手/体术不含武器因子，与战斗本体一致。 */
		private String attackDisplay( Hero hero ){
			float acc = 10f + (hero.lvl - 1);
			acc *= RingOfAccuracy.accuracyMultiplier( hero );
			KindOfWeapon wep = hero.belongings.attackingWeapon();
			if (wep instanceof Weapon && !RingOfForce.fightingUnarmed( hero )){
				Weapon w = (Weapon) wep;
				int enc = w.STRReq() - hero.STR();
				acc *= enc > 0 ? (float)(w.ACC / Math.pow( 1.5, enc )) : w.ACC;
			}
			//词条挑战：精准增幅
			acc *= com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.accuracyMultiplier( wep );
			return Integer.toString( Math.max( 1, Math.round( acc ) ) );
		}

		/** 闪避（含装备当前值）：基础5+等级-1 × 闪避环 × 防具闪避修正(含轻量化/重甲惩罚)。 */
		private String evasionDisplay( Hero hero ){
			float ev = 5f + (hero.lvl - 1);
			ev *= RingOfEvasion.evasionMultiplier( hero );
			//词条挑战：闪避增幅
			ev *= com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.evasionMultiplier();
			if (hero.belongings.armor() != null){
				ev = hero.belongings.armor().evasionFactor( hero, ev );
			}
			return Integer.toString( Math.max( 1, Math.round( ev ) ) );
		}

		/** 穿甲（当前总值）：成长之矛5级+2；巨型双刃斧按等级成长；金弯刀固定+2；狂热信徒投掷健将已充能的"下一次投掷"穿甲+2/+4（只读不消耗）。 */
		private String armorPenDisplay( Hero hero ){
			int pen = 0;
			GrowthSpear gspear = GrowthSpear.equippedGrowthSpear( hero );
			if (gspear != null && gspear.effLvl() >= 5) pen += 2;
			//巨型双刃斧：基础2，每2级+1（1~4级）；5级起每级+1
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GiantDoubleAxe gaxe =
					com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GiantDoubleAxe.equippedAxe( hero );
			if (gaxe != null) pen += gaxe.armorPierce();
			//金弯刀：固定+2穿甲（升级套件金化形态）
			if (hero.belongings.attackingWeapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scimitar){
				pen += ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scimitar)
						hero.belongings.attackingWeapon()).armorPierce();
			}
			//海盗弯刀：自带穿甲（1点，每3级+1，至多4点）
			if (hero.belongings.attackingWeapon() instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PirateScimitar){
				pen += ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PirateScimitar)
						hero.belongings.attackingWeapon()).armorPierce();
			}
			if (hero.hasTalent( Talent.Z_THROW_MASTER )){
				ZealotTalentFuncs.ThrowMasterTracker t = hero.buff( ZealotTalentFuncs.ThrowMasterTracker.class );
				if (t != null && t.ready){
					pen += hero.pointsInTalent( Talent.Z_THROW_MASTER ) == 1 ? 2 : 4;
				}
			}
			//刺客·盗贼直觉：破甲基础值=天赋点数（目标半血时的额外加成随敌人动态变化，此处仅显示基础值）
			if (com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs.isRogueAssassin( hero )
					&& hero.hasTalent( Talent.ROGUES_FORESIGHT )){
				pen += hero.pointsInTalent( Talent.ROGUES_FORESIGHT );
			}
			//词条挑战：穿甲增幅（本次攻击所用武器 + 护甲）
			pen += com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.armorPen( hero.belongings.attackingWeapon() );
			//剑仙·悟性：穿甲 +0.5/层（按累计值四舍五入，与 Char 计算口径一致）
			pen += com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs.insightArmorPierce( hero );
			return Integer.toString( pen );
		}

		/** 移速：当前每回合可移动格数（基础1.0×各加速/减速状态）。 */
		private String speedDisplay( Hero hero ){
			return String.format( Locale.ENGLISH, "%.1f 格/回合", hero.speed() );
		}

		/** 攻速：当前每次攻击耗时（回合），含武器延迟与全部攻速乘区/末端钳制；不含破碎时钟等一次性免回合。 */
		private String attackSpeedDisplay( Hero hero ){
			float delay = 1f;
			if (RingOfForce.fightingUnarmed( hero )){
				//词条挑战：攻速增幅（徒手/体术同样生效）
				delay = delay / (RingOfFuror.attackSpeedMultiplier( hero )
						* com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.attackSpeedMultiplier() );
			} else if (hero.belongings.attackingWeapon() != null){
				delay *= hero.belongings.attackingWeapon().delayFactor( hero );
			}
			//攻速末端统一链（与 Hero.attackDelay 完全同源，含形态/狂暴/盘古/困惑之眼/速度税/艺术家攻速锁等）
			delay = Hero.applyAttackDelayChain( hero, delay );
			return String.format( Locale.ENGLISH, "%.2f 回合/次", delay );
		}

		/** 饥饿值：档位（饱食/饥饿/濒死）+ 数值（当前/450）。 */
		private String hungerDisplay( Hero hero ){
			Hunger h = hero.buff( Hunger.class );
			if (h == null) return "饱食 0/450";
			String tag;
			if (h.hunger() < Hunger.HUNGRY) tag = "饱食";
			else if (h.hunger() < Hunger.STARVING) tag = "饥饿";
			else tag = "濒死";
			return tag + " " + Math.min( h.hunger(), (int)Hunger.STARVING ) + "/450";
		}

		/** 法术增幅：魔法伤害 ×(1+X/100)（词条 MAGIC 合计，作用于英雄对敌魔法伤害）。 */
		private String magicAmpDisplay( Hero hero ){
			float mult = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.magicMultiplier();
			int pct = Math.round( (mult - 1f) * 100f );
			return (pct >= 0 ? "+" : "") + pct + "%";
		}

		/** 暴击率（0~100%）：玩家「属性里的暴击」= 武器词条 CRIT_CHANCE + 传奇天赋·种子暴击 +35%。 */
		private String critChanceDisplay( Hero hero ){
			float c = com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs
					.playerCritChance( hero.belongings.attackingWeapon() );
			return Math.round( c * 100f ) + "%";
		}

		/** 暴击倍率（默认 x1.50）：仅取自本次攻击所用武器的词条 CRIT_MULT。 */
		private String critMultDisplay( Hero hero ){
			float m = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats
					.critMultiplier( hero.belongings.attackingWeapon() );
			return String.format( Locale.ENGLISH, "x%.2f", m );
		}

		/** 全局伤害增幅：回归基本功 +35% / 坚毅不倒 +15% / 愤怒(战士) 每损失10%生命+5%，相乘叠加。 */
		private String damageAmpDisplay( Hero hero ){
			int pct = com.shatteredpixel.shatteredpixeldungeon.actors.legend.DamageAmpStats
					.damageAmpPercent( hero );
			return (pct >= 0 ? "+" : "") + pct + "%";
		}

		/**
		 * 魔抗（区间）：全部来源合计的最低~最高。
		 * 反魔法符文(区间) + 秘法护甲(Buff) + 魔女斗篷 + 全能护甲 + 圣骑士铠甲 + 词条魔抗增幅(固定值)。
		 */
		private String magicResistDisplay( Hero hero ){
			int min = 0, max = 0;

			//反魔法符文：区间 [round(level×mult), round((3+level×1.5)×mult)]，无该符文时 level=-1
			int amLvl = hero.glyphLevel( com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic.class );
			if (amLvl != -1) {
				float mult = com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph
						.genericProcChanceMultiplier( hero );
				min += Math.round( amLvl * mult );
				max += Math.round( (3 + amLvl * 1.5f) * mult );
			}

			//秘法护甲 Buff：0~等级
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArcaneArmor aa =
					hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArcaneArmor.class );
			if (aa != null) {
				max += aa.level();
			}

			//魔女斗篷 / 全能护甲 / 圣骑士铠甲：穿戴时各自贡献随机区间
			if (hero.belongings.armor() instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.WitchCloak) {
				int lvl = ((com.shatteredpixel.shatteredpixeldungeon.items.armor.WitchCloak)
						hero.belongings.armor()).buffedLvl();
				min += com.shatteredpixel.shatteredpixeldungeon.items.armor.WitchCloak.magicDRMin( lvl );
				max += com.shatteredpixel.shatteredpixeldungeon.items.armor.WitchCloak.magicDRMax( lvl );
			}
			if (hero.belongings.armor() instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor) {
				int lvl = ((com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor)
						hero.belongings.armor()).buffedLvl();
				min += com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor.magicDRMin( lvl );
				max += com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor.magicDRMax( lvl );
			}
			if (hero.belongings.armor() instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.PaladinArmor) {
				int lvl = ((com.shatteredpixel.shatteredpixeldungeon.items.armor.PaladinArmor)
						hero.belongings.armor()).buffedLvl();
				min += com.shatteredpixel.shatteredpixeldungeon.items.armor.PaladinArmor.magicDRMin( lvl );
				max += com.shatteredpixel.shatteredpixeldungeon.items.armor.PaladinArmor.magicDRMax( lvl );
			}

			//词条魔抗增幅（固定值，同时计入最低/最高）
			int fixed = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.magicResist();
			min += fixed;
			max += fixed;

			return min + "~" + max;
		}

		/**
		 * 格挡（区间）：武器自带格挡 + 词条「格挡」(71) 的区间（自带格挡武器的词条值 ×1.25，见 AffixStats）。
		 * 与原版格挡管线同源：min=defenseRollMin、max=defenseFactor；无武器 / 徒手时为 0~0。
		 */
		private String blockDisplay( Hero hero ){
			KindOfWeapon wep = hero.belongings.weapon();
			if (wep == null || RingOfForce.fightingUnarmed( hero )) return "0~0";
			int min = wep.defenseRollMin( hero )
					+ com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.blockMin();
			int max = wep.defenseFactor( hero )
					+ com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.blockMax();
			if (max < min) max = min;
			return min + "~" + max;
		}

		/** 防御值：0~上限（上限含护甲/格挡/词条/天赋/神秘胶囊）。 */
		private String defenseDisplay( Hero hero ){
			return "0~" + Math.max( 0, hero.drMaxValue() );
		}

		/** 幸运：相对基础值的百分比（含词条 + 神秘胶囊）。 */
		private String luckDisplay( Hero hero ){
			int pct = Math.round( (com.shatteredpixel.shatteredpixeldungeon.items.affix
					.AffixStats.luckMultiplier() - 1f) * 100f );
			return (pct > 0 ? "+" : "") + pct + "%";
		}

		/** 伤害减免：正值=减伤，负值=额外受伤（含词条 + 其它减伤来源）。 */
		private String damageReductionDisplay( Hero hero ){
			int pct = Math.round( (1f - com.shatteredpixel.shatteredpixeldungeon.items.affix
					.AffixStats.damageReductionMultiplier()) * 100f );
			return pct + "%";
		}
	}
	//注：内容总高由 initialize() 末尾的 setSize(WIDTH, pos) 同步到 Component.height，
	//构造函数经 stats.height()（Component 接口）读取，供窗口高度计算与 ScrollPane 使用。

	public class TalentsTab extends Component {

		private ScrollPane pane;

		@Override
		protected void createChildren() {
			super.createChildren();
			//变怪物挑战：天赋页替换为"怪物天赋"页（职业天赋全禁用；见 DESIGN §9.3/§10）
			if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.isActive()){
				pane = new MobTalentsPane();
			} else {
				pane = new TalentsPane(TalentButton.Mode.UPGRADE);
			}
			add(pane);
		}

		@Override
		protected void layout() {
			super.layout();
			pane.setRect(x, y, width, height);
		}

	}
	
	/** 弓箭手任务页：显示已接任务与进度（只读；进度跨局累计） */
	private class QuestsTab extends Component {

		private void setupList(){
			clear();

			float y = 0;
			int[] ids = QuestManager.acceptedIds();

			if (ids.length == 0){
				RenderedTextBlock empty = PixelScene.renderTextBlock(
						Messages.get(Quest.class, "no_active"), 7);
				empty.maxWidth((int)width());
				empty.setPos(0, y);
				add(empty);
				y += empty.height();
			} else {
				for (int id : ids){
					Quest.Def d = Quest.def(id);
					if (d == null){
						continue;
					}

					//任务名 + 各项进度 + 奖励金币
					StringBuilder sb = new StringBuilder();
					sb.append(Messages.get(Quest.class, "name_" + id));
					sb.append("  ");
					for (int i = 0; i < d.requirementCount(); i++){
						if (i > 0){
							sb.append(",");
						}
						sb.append(QuestManager.progress(id, i)).append("/").append(d.counts[i]);
					}
					sb.append("  +").append(d.reward);

					RenderedTextBlock tb = PixelScene.renderTextBlock(sb.toString(), 7);
					tb.maxWidth((int)width());
					tb.setPos(0, y);
					//已达成（可回营地提交）的条目以绿色高亮
					if (QuestManager.isReady(id)){
						tb.hardlight(0x00FF00);
					}
					add(tb);
					y += tb.height() + 6;
				}
			}

			setSize(width(), Math.max(y, 1));
		}
	}

	private class BuffsTab extends Component {
		
		private static final int GAP = 2;
		
		private float pos;
		private ScrollPane buffList;
		private ArrayList<BuffSlot> slots = new ArrayList<>();

		@Override
		protected void createChildren() {

			super.createChildren();

			buffList = new ScrollPane( new Component() ){
				@Override
				public void onClick( float x, float y ) {
					int size = slots.size();
					for (int i=0; i < size; i++) {
						if (slots.get( i ).onClick( x, y )) {
							break;
						}
					}
				}
			};
			add(buffList);
		}
		
		@Override
		protected void layout() {
			super.layout();
			buffList.setRect(0, 0, width, height);
		}
		
		private void setupList() {
			Component content = buffList.content();
			for (Buff buff : Dungeon.hero.buffs()) {
				if (buff.icon() != BuffIndicator.NONE) {
					BuffSlot slot = new BuffSlot(buff);
					slot.setRect(0, pos, WIDTH, slot.icon.height());
					content.add(slot);
					slots.add(slot);
					pos += GAP + slot.height();
				}
			}
			content.setSize(buffList.width(), pos);
			buffList.setSize(buffList.width(), buffList.height());
		}

		private class BuffSlot extends Component {

			private Buff buff;

			Image icon;
			RenderedTextBlock txt;

			public BuffSlot( Buff buff ){
				super();
				this.buff = buff;

				icon = new BuffIcon(buff, true);
				icon.y = this.y;
				add( icon );

				txt = PixelScene.renderTextBlock( Messages.titleCase(buff.name()), 8 );
				txt.setPos(
						icon.width + GAP,
						this.y + (icon.height - txt.height()) / 2
				);
				PixelScene.align(txt);
				add( txt );

			}

			@Override
			protected void layout() {
				super.layout();
				icon.y = this.y;
				txt.maxWidth((int)(width - icon.width()));
				txt.setPos(
						icon.width + GAP,
						this.y + (icon.height - txt.height()) / 2
				);
				PixelScene.align(txt);
			}
			
			protected boolean onClick ( float x, float y ) {
				if (inside( x, y )) {
					GameScene.show(new WndInfoBuff(buff));
					return true;
				} else {
					return false;
				}
			}
		}
	}
}
