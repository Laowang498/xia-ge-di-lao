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

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorDrop;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenPlant;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GardenScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ui.Component;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

/**
 * 局外存档数据明细窗（2026-10-14）。
 * <p>
 * 由 {@code MetaBackupScene} 的「存档数据」按钮点开，把原来平铺在页面上的几行状态
 * 连同<b>新加的传说天赋解锁 / 可叠加层数</b>与<b>花园存档</b>一起、分组、可滑动地展示出来。
 * <p>
 * 只读展示：这一层不改动任何存档内容。数据全部取自内存态（
 * {@link MetaProgress#loadGlobal()} + {@link GardenData#ensureInitialized()}），
 * 与「导出数据」看到的完全一致。
 */
public class WndMetaData extends Window {

	private static final int MAX_WIDTH  = 132;
	private static final int MAX_HEIGHT = 158;

	private int w;
	private int h;
	private float top;

	public WndMetaData(){
		super();

		//数据源先就位：两者都幂等，重复调用无副作用（花园首次调用会补发初始物资，与进花园时一致）
		MetaProgress.loadGlobal();
		GardenData.ensureInitialized();

		w = Math.min( MAX_WIDTH, Math.max( 60, Camera.main.width - 8 ) );
		h = Math.min( MAX_HEIGHT, Math.max( 60, Camera.main.height - 8 ) );

		resize( w, h );

		ScrollPane pane = new ScrollPane( new Component() );
		add( pane );
		pane.setRect( 0, 0, w, h );

		Component content = pane.content();

		IconTitle title = new IconTitle( Icons.get( Icons.DATA ), Messages.get( this, "title" ) );
		title.setRect( 0, 0, w, 0 );
		title.setPos( 0, 0 );
		content.add( title );

		IconButton close = new IconButton( Icons.get( Icons.CLOSE ) ){
			@Override
			protected void onClick() {
				hide();
			}
		};
		close.icon().hardlight( 1f, 0.4f, 0.4f );
		close.setRect( w - 15, 1, 15, 15 );
		add( close );

		top = title.bottom() + 3;

		buildBasic( content );
		buildHeroes( content );
		buildBadges( content );
		buildTalents( content );
		buildGarden( content );
		buildOther( content );

		content.setRect( 0, 0, w, top + 2 );
		pane.setRect( 0, 0, w, h );
	}

	//*************************** 基础数据 ***************************

	private void buildBasic( Component content ){
		top = heading( content, Messages.get( this, "sec_basic" ) );
		top = line( content, Messages.get( this, "basic_gold", MetaProgress.bankedGold() ) );
		top = line( content, Messages.get( this, "basic_charms", MetaProgress.yendorCharms() ) );
		buildCharmLog( content );
		top = line( content, Messages.get( this, "basic_runs", MetaProgress.runsFinished() ) );
		top = line( content, Messages.get( this, "basic_weapons", MetaProgress.unlockedWeaponCount() ) );
		top = line( content, Messages.get( this, MetaProgress.siegeCompleted() ? "siege_done" : "siege_locked" ) );
		top = line( content, Messages.get( this, "gate_word_sword", gate( MetaProgress.isWordSwordUnlocked() ) ) );
		top = line( content, Messages.get( this, "gate_xinhua", gate( MetaProgress.isXinhuaDictUnlocked() ) ) );
		top = line( content, Messages.get( this, "gate_karate", gate( MetaProgress.isKarateUnlocked() ) ) );
		top = line( content, Messages.get( this, "gate_savior", gate( MetaProgress.isSaviorRewardUnlocked() ) ) );
		top = line( content, Messages.get( this, "gate_backpacker", gate( MetaProgress.isBackpackerUnlocked() ) ) );
		top = line( content, Messages.get( this, "gate_super_scroll", gate( MetaProgress.isSuperScrollUnlocked() ) ) );
		//2026-10-16：把此后新增的成就门控全补进来——原先只列到「超级卷轴」，
		//成就第二期之后的解锁开关一个都没进这个窗口，核对存档时根本看不出在不在
		top = line( content, Messages.get( this, "gate_godking", gate( MetaProgress.isGodkingDescentUnlocked() ) ) );
		top = line( content, Messages.get( this, "gate_grave", gate( MetaProgress.isGraveRobberUnlocked() ) ) );
		top = line( content, Messages.get( this, "gate_king", gate( MetaProgress.isKingDescendantUnlocked() ) ) );
		top = line( content, Messages.get( this, "gate_hundred", gate( MetaProgress.isHundredAffixUnlocked() ) ) );
		top = line( content, Messages.get( this, "gate_sword_bag", gate( MetaProgress.isLegendarySwordBagUnlocked() ) ) );
		top = line( content, Messages.get( this, "gate_speedy", gate( MetaProgress.isSpeedyVictoryUnlocked() ) ) );
		top = line( content, Messages.get( this, "gate_trap", gate( MetaProgress.isTrapMasterUnlocked() ) ) );
		top = line( content, Messages.get( this, "gate_monster_master", gate( MetaProgress.isMonsterMasterUnlocked() ) ) );
		top = line( content, Messages.get( this, "gate_gas", gate( MetaProgress.isGasTalismanUnlocked() ) ) );
		top = line( content, Messages.get( this, "gate_monster_king", gate( MetaProgress.isMonsterKingUnlocked() ) ) );
		top = line( content, Messages.get( this, "gate_monster_potential", gate( MetaProgress.isMonsterPotentialUnlocked() ) ) );
		top = line( content, Messages.get( this, "gate_forget_word", gate( MetaProgress.isForgetWordUnlocked() ) ) );
	}

	private String gate( boolean unlocked ){
		return Messages.get( this, unlocked ? "gate_done" : "gate_locked" );
	}

	//*************************** 护符流水（2026-10-26）***************************

	/** 明细窗里最多列几条流水（存档里留 40 条，导出包全带走；这里只看最近几笔） */
	private static final int CHARM_LOG_SHOWN = 6;

	private void buildCharmLog( Component content ){
		ArrayList<String> log = MetaProgress.charmLog();
		if (log.isEmpty()){
			top = line( content, Messages.get( this, "charm_log_none" ) );
			return;
		}
		//最近的在上：核对时最想知道的是"刚花掉的那几枚去哪了"
		for (int i = log.size() - 1; i >= Math.max( 0, log.size() - CHARM_LOG_SHOWN ); i--){
			top = line( content, charmLogLine( log.get( i ) ) );
		}
	}

	private String charmLogLine( String entry ){
		String[] p = entry.split( "\\|", -1 );
		if (p.length < 3){
			return entry;
		}
		long ts;
		try {
			ts = Long.parseLong( p[0] );
		} catch (NumberFormatException e){
			return entry;
		}
		String when = new SimpleDateFormat( "MM-dd HH:mm", Locale.US ).format( new Date( ts ) );
		return Messages.get( this, "charm_log_row", when, p[1],
				p[2].isEmpty() ? Messages.get( this, "charm_log_unknown" ) : p[2] );
	}

	//*************************** 角色解锁（2026-10-26）***************************

	/**
	 * 主模式职业解锁：数据在 badges.dat 的 UNLOCK_* 徽章里，导出/导入一直带着，
	 * 之前这个窗口不列，等于没法核对导出的包到底有没有把它带走。
	 */
	private void buildHeroes( Component content ){
		top = heading( content, Messages.get( this, "sec_heroes" ) );
		for (HeroClass cls : HeroClass.values()){
			top = line( content, Messages.get( this, "hero_row", cls.title(), gate( cls.isUnlocked() ) ) );
		}
	}

	//*************************** 成就（本作新增的成就）***************************

	/**
	 * 本作新增成就的解锁状态（2026-10-16 补）。
	 * <p>
	 * 这些成就的解锁状态存在 badges.dat 的 global 集合里（{@link Badges}），
	 * 「导出数据」会把它一起打包、导入端也做并集合并——所以这一栏就是导出包能带走的东西，
	 * 用来核对「新成就解锁后到底有没有存下来、导不导得出去」。
	 * <p>
	 * 已解锁与未解锁都列出来（不只列已解锁）：只列已解锁的话，没解锁的那些等于在这个窗口里
	 * 不存在，出新成就时还是会漏。
	 */
	private void buildBadges( Component content ){
		top = heading( content, Messages.get( this, "sec_badges" ) );

		Badges.loadGlobal();

		ArrayList<Badges.Badge> all = new ArrayList<>();
		ArrayList<String> unlockedNames = new ArrayList<>();
		ArrayList<String> lockedNames = new ArrayList<>();
		for (Badges.Badge b : Badges.Badge.values()){
			if (!Badges.isAchievementOfThisMod( b )){
				continue;
			}
			all.add( b );
			if (Badges.isUnlocked( b )){
				unlockedNames.add( b.title() );
			} else {
				lockedNames.add( b.title() );
			}
		}

		top = line( content, Messages.get( this, "badge_count", unlockedNames.size(), all.size() ) );

		if (all.isEmpty()){
			return;
		}

		top = line( content, unlockedNames.isEmpty()
				? Messages.get( this, "badge_unlocked_none" )
				: Messages.get( this, "badge_unlocked", join( unlockedNames ) ) );

		top = line( content, lockedNames.isEmpty()
				? Messages.get( this, "badge_locked_none" )
				: Messages.get( this, "badge_locked", join( lockedNames ) ) );
	}

	//*************************** 传说天赋（花园领悟解锁 + 可叠加层数）***************************

	private void buildTalents( Component content ){
		top = heading( content, Messages.get( this, "sec_talents" ) );

		int total = 0;
		for (LegendTalent t : LegendTalent.values()){
			if (t.requiresGardenUnlock()){
				total++;
			}
		}
		ArrayList<LegendTalent> unlocked = LegendTalent.unlockedPool();
		top = line( content, Messages.get( this, "talent_count", unlocked.size(), total ) );

		if (unlocked.isEmpty()){
			top = line( content, Messages.get( this, "talent_none" ) );
		} else {
			StringBuilder sb = new StringBuilder();
			for (LegendTalent t : unlocked){
				if (sb.length() > 0){
					sb.append( "、" );
				}
				sb.append( t.title() );
			}
			top = line( content, Messages.get( this, "talent_list", sb.toString() ) );
		}

		//可叠加天赋（私房钱 / 能量代还）：解锁后还能反复抽到、一层层叠上去，层数单独报
		for (LegendTalent t : LegendTalent.values()){
			if (!t.isStackable()){
				continue;
			}
			int stacks = MetaProgress.talentStack( t.name() );
			if (stacks > 0){
				top = line( content, Messages.get( this, "talent_stack", t.title(), stacks ) );
			}
		}
	}

	//*************************** 花园存档 ***************************

	private void buildGarden( Component content ){
		top = heading( content, Messages.get( this, "sec_garden" ) );

		top = line( content, Messages.get( this, "garden_dew", GardenData.dew(), GardenData.dewMax() ) );

		int developed = 0;
		for (int i = 0; i < GardenData.PLOTS; i++){
			if (GardenData.developed( i )){
				developed++;
			}
		}
		top = line( content, Messages.get( this, "garden_plots", developed, GardenData.PLOTS ) );

		ArrayList<String> planted = new ArrayList<>();
		for (int i = 0; i < GardenData.PLOTS; i++){
			GardenData.Plot p = GardenData.plot( i );
			if (p == null || !p.planted()){
				continue;
			}
			planted.add( Messages.get( this, "garden_plot", i + 1, plantLabel( p ) ) );
		}
		if (planted.isEmpty()){
			top = line( content, Messages.get( this, "garden_planted_none" ) );
		} else {
			top = line( content, Messages.get( this, "garden_planted", join( planted ) ) );
		}

		ArrayList<String> tools = new ArrayList<>();
		for (GardenData.Tool t : GardenData.Tool.values()){
			if (GardenData.ownsTool( t )){
				tools.add( toolName( t ) );
			}
		}
		top = line( content, tools.isEmpty()
				? Messages.get( this, "garden_tools_none" )
				: Messages.get( this, "garden_tools", join( tools ) ) );

		top = line( content, Messages.get( this, "garden_chests", GardenData.chestCount() ) );

		String name = GardenData.playerName();
		top = line( content, Messages.get( this, "garden_name",
				name == null || name.isEmpty() ? Messages.get( this, "garden_name_none" ) : name ) );

		//建筑区（2026-10-20 补齐）：露水塔 / 金矿场及其等级、存金与派遣人数；
		//没付费解锁就单报一句，免得摆一列全「空」让人误以为已解锁
		if (!GardenData.buildUnlocked()){
			top = line( content, Messages.get( this, "garden_build_none" ) );
		} else {
			ArrayList<String> buildings = new ArrayList<>();
			for (int i = 0; i < GardenData.BUILD_SLOTS; i++){
				GardenData.Building b = GardenData.building( i );
				String label;
				if (b == null || !b.built()){
					label = Messages.get( this, "garden_build_empty" );
				} else if (b.isGoldMine()){
					//矿场额外报「存了多少金、派了几只怪」；人数上限按等级查表，越界一律按 0（防脏数据崩窗）
					//2026-11-14：普通形态叫「矿场」，升级套件强化后叫「金矿场」（分键显示）
					int cap = (b.level >= 1 && b.level <= GardenData.GOLD_MINE_SLOTS.length)
							? GardenData.GOLD_MINE_SLOTS[b.level - 1] : 0;
					int have = 0;
					if (b.workers != null){
						for (GardenData.Worker w : b.workers){
							if (w != null){
								have++;
							}
						}
					}
					label = Messages.get( this, b.golden ? "garden_mine_detail_gold" : "garden_mine_detail",
							b.level, b.stored, have, cap );
				} else {
					label = "露水塔 LV" + b.level;
				}
				buildings.add( Messages.get( this, "garden_build_slot", i + 1, label ) );
			}
			top = line( content, Messages.get( this, "garden_build", join( buildings ) ) );
		}
	}

	/** 一格农田的作物名：普通种子走植物显示名，怪物种子走观察者条目名（查不到就退回原始简名） */
	private String plantLabel( GardenData.Plot p ){
		if (p.mobSeed != null){
			SpectatorDrop.Drop d = SpectatorDrop.byId( p.mobSeed );
			return d != null ? d.name : p.mobSeed;
		}
		return p.plant == null ? "" : plantName( p.plant );
	}

	/** 花园工具的显示名；英文 / 繁体尚未完整翻译时退回枚举名，避免界面出现 NO_TEXT_FOUND */
	private String toolName( GardenData.Tool t ){
		String name = Messages.get( GardenScene.class, "tool_" + t.id );
		return Messages.NO_TEXT_FOUND.equals( name ) ? t.name() : name;
	}

	/** 植物显示名；同上，缺译时退回枚举名 */
	private String plantName( GardenPlant p ){
		String name = p.displayName();
		return Messages.NO_TEXT_FOUND.equals( name ) ? p.name() : name;
	}

	//*************************** 其他 ***************************

	private void buildOther( Component content ){
		top = heading( content, Messages.get( this, "sec_other" ) );
		top = line( content, Messages.get( this, "other_spectator", MetaProgress.spectatorUnlockCount() ) );
	}

	//*************************** 排版小工具 ***************************

	/** 小节标题（7 号字、主题色） */
	private float heading( Component content, String text ){
		RenderedTextBlock head = PixelScene.renderTextBlock( text, 7 );
		head.hardlight( TITLE_COLOR );
		head.maxWidth( w - 2 );
		head.setPos( 0, top );
		content.add( head );
		return head.bottom() + 2;
	}

	/** 正文行（6 号字、自动换行到窗宽） */
	private float line( Component content, String text ){
		RenderedTextBlock block = PixelScene.renderTextBlock( text, 6 );
		block.maxWidth( w - 2 );
		block.setPos( 0, top );
		content.add( block );
		return block.bottom() + 2;
	}

	private static String join( ArrayList<String> parts ){
		StringBuilder sb = new StringBuilder();
		for (String s : parts){
			if (sb.length() > 0){
				sb.append( "，" );
			}
			sb.append( s );
		}
		return sb.toString();
	}
}
