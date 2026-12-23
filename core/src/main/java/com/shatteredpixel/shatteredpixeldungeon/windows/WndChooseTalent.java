/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent selection window.
 * Shows 3 random talents from the pool; each slot has a refresh button (1 use by default;
 * 2 uses once the 「绝世天骄」 achievement is unlocked).
 * Pick 1 of 3. Clicking outside / back key only closes temporarily (the choice is preserved and
 * re-offered on floor re-entry); only the 「放弃选择」 button (with confirm) forfeits the choice.
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Image;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class WndChooseTalent extends Window {

	//这 6 张原图是八角形白色外角风格，裁切时需避开四角白块，否则卡片上会出现白色三角。
	private static final java.util.HashSet<String> WHITE_CORNER_ARTS = new java.util.HashSet<>(java.util.Arrays.asList(
			"sprites/legend_talents/ambush.jpg",
			"sprites/legend_talents/energy_repay.jpg",
			"sprites/legend_talents/land_reform.jpg",
			"sprites/legend_talents/rainy_day.jpg",
			"sprites/legend_talents/rat_talisman.jpg",
			"sprites/legend_talents/seed_crit.jpg"
	));

	private static final int WIDTH = 120;
	private static final int SLOT_H = 40;
	private static final float GAP = 2;

	//Window 骨架成员数量：index 0=blocker、1=shadow、2=chrome，
	//重建内容时绝不能销毁它们，否则窗口背景/边框/遮挡层丢失。
	private static final int SKELETON_COUNT = 3;

	private ArrayList<LegendTalent> slots = new ArrayList<>();
	// 已选天赋（第7层时排除，避免重复选择）
	private ArrayList<LegendTalent> exclude;
	// 本窗口出现过的所有天赋（初始 3 个 + 每次刷新产生的新天赋）。
	// 刷新时一并排除，保证被刷掉的旧天赋也不会再次出现在本次池子里。
	private ArrayList<LegendTalent> seen = new ArrayList<>();
	// 3 张天赋卡片（卡片式抽卡界面）
	private TalentCard[] cards = new TalentCard[3];
	// 正在播放刷新翻牌的槽位
	private boolean[] refreshing = new boolean[3];
	// 当前抽卡动画：0=A 翻牌，1=B 星尘，2=C 星轨（默认 B）
	private int animType = 1;
	private boolean portrait;
	private int W, H;
	private float cardW, cardH, cardY;
	private final float[] restX = new float[3];
	private final float[] restY = new float[3];
	private final float[] startX = new float[3];
	private final float[] startY = new float[3];
	private boolean introPlaying, introPlayed;
	private float introT;
	private Component fxLayer;
	private ColorBlock beam, flash;
	private final ArrayList<ColorBlock> sparks = new ArrayList<>();
	//竖屏上下结构入场：方块光效层（在卡片之上）与每张卡的落位时间
	private Component burstLayer;
	private final ArrayList<ColorBlock> burstBlocks = new ArrayList<>();
	private final ColorBlock[] burstFlash = new ColorBlock[3];
	private static final int BURST_PER_CARD = 12;
	private static final float BURST_DUR = 0.46f;
	private static final float INTRO_START = 0.18f;
	private static final float INTRO_STAGGER = 0.30f;
	private static final float INTRO_SLIDE = 0.42f;
	private static final float INTRO_FLIP_DELAY = 0.16f;
	private static final float INTRO_FLIP_DUR = 0.26f;
	private RedButton skipButton;
	private CardButton ownedButton, forfeitButton;
	private RenderedTextBlock hint, footerHint;
	private Chip chanceChip, floorChip;
	private IconButton closeButton;
	// 每个槽位已刷新次数（默认每天赋 1 次；成就「绝世天骄」解锁后 2 次）
	private int[] refreshCount = new int[3];
	// 每天赋允许的最大刷新次数（构造时定格：成就「绝世天骄」解锁后为 2，否则 1）
	private int maxRefresh = 1;
	// 指定候选池（null = 使用完整天赋池）；花园全解锁后的第 1 层额外选择用「已解锁的花园天赋」作池
	private ArrayList<LegendTalent> candidatePool;
	// 是否为「花园全解锁」的第 1 层额外选择（放弃时标记的是 legendGardenOffered）
	private boolean gardenExtra;
	// 是否为「黑龙水晶」提供的每局额外一次花园天赋选择（消费标记 legendCrystalOffered）
	private boolean crystalExtra;
	// 是否为「延迟等待」排期到下个阶段的额外选择（消费 Dungeon.legendDelayPending；豁免每层上限）
	private boolean delayExtra;
	// 是否为第 2 层的主选择（显式标记）：选完/放弃都要把 legendMainSelectionDone 置 true。
	// 之前用 exclude 是否为空来推断（第2层不传 exclude、第7/16层传），现在第 2 层也会传
	// 已选天赋做排除（防止花园额外选择拿到的天赋重复刷出），推断不再可靠。
	private boolean mainSelection;
	// 是否为第 16 层（第三次）选择：关闭时要写 legendThirdOffered（第 7 层写 legendSecondOffered）。
	private boolean thirdSelection;
	// 是否为「奖励性质的额外选择」（2026-10-16 福星系统 2500 层奖励）：
	// 不写任何机会消费标记、豁免每层上限；误触关闭时不消费（重新弹出，必须显式选择或放弃）。
	private boolean bonusSelection;
	// 调试预览窗只演示界面，不占用正式选择机会，也不写入待处理快照。
	private boolean previewOnly;

	// 本窗口的幂等锁：无论"选择成功 / 放弃 / 误触关闭"，同一实例只允许收尾一次。
	// 授予前先置位——即使 onTalentChosen 抛异常，也不会二次发放（BUG-20261013-06 加固）。
	private boolean consumed = false;

	/** 本次机会的显示身份（仅用于日志埋点）。 */
	private String offerTag(){
		if (delayExtra) return "DELAY";
		if (bonusSelection) return "BONUS";
		if (crystalExtra) return "CRYSTAL";
		if (gardenExtra) return "GARDEN";
		if (mainSelection) return "MAIN";
		if (thirdSelection) return "THIRD";
		return "SECOND";
	}

	/** 传说天赋状态变更日志埋点（logcat / 桌面日志文件；不进游戏内日志，不影响玩家）。 */
	private static void logLegend(String msg){
		com.watabou.utils.DeviceCompat.log("LegendTalent", msg);
	}

	/** 当前场景中是否有"花园额外选择"窗实例（防延迟回调重复弹出同一局的花园窗；destroy 时清空）。 */
	private static WndChooseTalent gardenShown;

	/**
	 * 当前在屏的**任意**传说天赋选择窗（不分机会：主选择/第 7/16 层/花园）。
	 * <p>用途：同一机会在同一场景里被弹两次会产生"叠窗"——上面的窗确认后消费掉机会，
	 * 下面的窗再点任何一个天赋都会走 finish 的"本次选择机会已结束"分支（玩家口径：
	 * "已经选好天赋了界面还在 / 下次选就提示已经选过"）。故所有弹窗点都必须先过本闸门。
	 * <p>由于传说窗全部是顺序弹的（主窗关闭后才补弹花园窗），"同时至多一个"是合法不变量。
	 * destroy()（无论是主动 hide 还是随场景销毁）都会清空，故换层/重建后仍可正常补弹。
	 */
	private static WndChooseTalent legendShown;

	/** 是否已有传说天赋选择窗在屏（GameScene 弹窗前调用，防叠窗）。 */
	public static boolean anyLegendWindowShown(){
		return legendShown != null;
	}

	/** 花园额外选择窗是否已在屏（LegendTalentFuncs.showGardenExtraSelection 防重入用）。 */
	public static boolean gardenIsShown(){
		return gardenShown != null;
	}

	/** 指定次数的正式选择窗是否正在屏（1=主、2=第二次、3=第三次），供补弹链区分"挡住的是不是它自己"。 */
	public static boolean primaryIsShown(int index){
		if (legendShown == null) return false;
		if (index == 1) return legendShown.mainSelection;
		if (index == 2){
			return !legendShown.mainSelection && !legendShown.thirdSelection
					&& !legendShown.gardenExtra && !legendShown.bonusSelection
					&& !legendShown.crystalExtra && !legendShown.delayExtra;
		}
		return legendShown.thirdSelection;
	}

	@Override
	public void destroy(){
		if (previewOnly){
			if (legendShown == this) legendShown = null;
			super.destroy();
			return;
		}
		//切屏快照：主动消费（选中/放弃，consumed=true）或开关关闭时清空；
		//切屏/场景重建销毁窗口时保留，供 GameScene.create 原样恢复（见 restorePendingOffer）。
		if (consumed || !SPDSettings.legendSwitchFix()){
			Dungeon.legendPendingOffer = null;
		}
		if (gardenShown == this){
			gardenShown = null;
		}
		if (legendShown == this){
			legendShown = null;
		}
		super.destroy();
	}

	// 每个槽位的羊刀变体标记：刷到「连打」时 50% 概率以「羊刀」名称出现（效果替换）。
	// 槽位刷新时重掷；选中时随 onTalentChosen 传入 ComboStrikeBuff.variant。
	private boolean[] goatVariant = new boolean[3];
	// 原版设置（旧版列表界面）的 3 个槽位按钮；刷新时按新天赋重建对应按钮
	private RedButton[] slotButtons = new RedButton[3];

	public WndChooseTalent(ArrayList<LegendTalent> exclude) {
		this(exclude, null, false, false, false, false, false);
	}

	/** 第 2 层主选择（显式标记主选择身份，与花园额外选择、第 7/16 层选择区分开）。 */
	public WndChooseTalent(ArrayList<LegendTalent> exclude, boolean mainSelection) {
		this(exclude, null, false, false, false, mainSelection, false);
	}

	/** 第 16 层（第三次）选择：显式标记，关闭时写 legendThirdOffered。 */
	public WndChooseTalent(ArrayList<LegendTalent> exclude, boolean mainSelection, boolean thirdSelection) {
		this(exclude, null, false, false, false, mainSelection, thirdSelection);
	}

	public WndChooseTalent() {
		this(null);
	}

	/**
	 * 调试版专用预览入口。预览中的选择、刷新和关闭都不会改动本局天赋、机会标记或存档快照。
	 */
	public static WndChooseTalent debugPreview() {
		return new WndChooseTalent(null, null, false, false, false, false, false, true);
	}

	/**
	 * 「延迟等待」排期到下个阶段的额外选择：不写正式机会标记，
	 * 消费 Dungeon.legendDelayPending；豁免每层天赋上限。
	 */
	public static WndChooseTalent delayedSelection(ArrayList<LegendTalent> exclude) {
		return new WndChooseTalent(exclude, null, false, false, false, false, false, false, true);
	}

	/** 指定候选池 + 花园额外选择模式（供花园全解锁后第 1 层使用）。 */
	public WndChooseTalent(ArrayList<LegendTalent> exclude, ArrayList<LegendTalent> pool, boolean gardenExtra) {
		this(exclude, pool, gardenExtra, false, false, false, false);
	}

	/**
	 * 指定候选池 + 花园额外选择模式 + 奖励性质额外选择（2026-10-16 福星系统 2500 层）。
	 * @param bonusSelection true = 奖励性质的额外 3 选 1：不写机会消费标记、豁免每层上限，
	 *                       误触关闭不消费（重新弹出，玩家必须显式选择或放弃）
	 */
	public WndChooseTalent(ArrayList<LegendTalent> exclude, ArrayList<LegendTalent> pool,
			boolean gardenExtra, boolean bonusSelection) {
		this(exclude, pool, gardenExtra, bonusSelection, false, false, false);
	}

	/**
	 * 黑龙水晶额外选择：与花园额外选择同池，但使用独立的每局消费标记。
	 */
	public WndChooseTalent(ArrayList<LegendTalent> exclude, ArrayList<LegendTalent> pool,
			boolean gardenExtra, boolean bonusSelection, boolean crystalExtra) {
		this(exclude, pool, gardenExtra, bonusSelection, crystalExtra, false, false);
	}

	/**
	 * 唯一主构造：所有机会标记在掷槽**之前**就位（切屏快照按机会身份匹配，
	 * 旧实现由派生构造在 super 之后再补 main/third 标记，掷槽时身份还不完整）。
	 */
	private WndChooseTalent(ArrayList<LegendTalent> exclude, ArrayList<LegendTalent> pool,
			boolean gardenExtra, boolean bonusSelection, boolean crystalExtra,
			boolean mainSelection, boolean thirdSelection) {
		this(exclude, pool, gardenExtra, bonusSelection, crystalExtra,
				mainSelection, thirdSelection, false);
	}

	private WndChooseTalent(ArrayList<LegendTalent> exclude, ArrayList<LegendTalent> pool,
			boolean gardenExtra, boolean bonusSelection, boolean crystalExtra,
			boolean mainSelection, boolean thirdSelection, boolean previewOnly) {
		this(exclude, pool, gardenExtra, bonusSelection, crystalExtra,
				mainSelection, thirdSelection, previewOnly, false);
	}

	private WndChooseTalent(ArrayList<LegendTalent> exclude, ArrayList<LegendTalent> pool,
			boolean gardenExtra, boolean bonusSelection, boolean crystalExtra,
			boolean mainSelection, boolean thirdSelection, boolean previewOnly, boolean delayExtra) {
		super();
		this.exclude = (exclude == null) ? new ArrayList<LegendTalent>() : new ArrayList<LegendTalent>(exclude);
		this.candidatePool = (pool == null) ? null : new ArrayList<LegendTalent>(pool);
		this.gardenExtra = gardenExtra;
		this.bonusSelection = bonusSelection;
		this.crystalExtra = crystalExtra;
		this.delayExtra = delayExtra;
		this.mainSelection = mainSelection;
		this.thirdSelection = thirdSelection;
		this.previewOnly = previewOnly;
		//刷新次数上限：成就「绝世天骄」解锁后每个天赋可刷新 2 次，否则 1 次
		this.maxRefresh = MetaProgress.isPeerlessGeniusUnlocked() ? 2 : 1;
		//传说天赋切屏修复（默认开启）：场景重建/读档后按快照原样恢复，不重新随机
		if (previewOnly || !tryRestoreSnapshot()) {
			slots = (this.candidatePool == null)
					? LegendTalent.randomPool(3, this.exclude)
					: LegendTalent.randomFromPool(this.candidatePool, 3, this.exclude);
			//记录本窗口初始出现的 3 个天赋
			seen.addAll( slots );
		}
		layout();
		//窗口一出现就把当前选项写进快照：切屏时的自动存档一定带着它（不必等窗口销毁）
		if (!previewOnly) saveSnapshot();
		//登记花园额外选择窗（防延迟回调重复弹出；destroy 清空）
		if (gardenExtra){
			gardenShown = this;
		}
		//登记"在屏传说窗"闸门（所有传说窗共用；destroy 清空）
		if (legendShown != null && legendShown != this){
			//诊断埋点：任何绕过 GameScene 闸门直接 new 的路径都会在此留下证据
			logLegend("WARN duplicate legend window created (one already on screen)");
		}
		legendShown = this;
	}

	/** 槽位天赋确定时掷变体：连打 50% 概率变羊刀、饮血剑 50% 概率变血宴，其余天赋重置为 false。 */
	private void rollGoatVariant(int idx, LegendTalent t) {
		goatVariant[idx] = (t == LegendTalent.COMBO_STRIKE || t == LegendTalent.DRINK_BLOOD_SWORD)
				&& Random.Int(2) == 0;
	}

	//==================== 传说天赋切屏修复（2026-11-15） ====================
	//
	// 旧行为：选择窗只存在于当前 GameScene 里，切屏（切后台/锁屏/分辨率变化触发场景重建/读档）会连同窗口一起销毁：
	//   · 主选择 / 第 7/16 层 / 花园 / 黑龙水晶：由 GameScene 补弹，但会**重新随机** 3 个天赋（玩家报「刷新」）；
	//   · 福星 2500 层的奖励性额外选择：没有任何补弹逻辑，直接**消失**。
	// 修复：窗口一打开就把「这次机会 + 当前 3 个选项 + 已出现集合 + 刷新次数 + 羊刀变体」写进
	// Dungeon.legendPendingOffer（随存档持久化）；场景重建/读档后由 GameScene.create →
	// WndChooseTalent.restorePendingOffer() 原样恢复。主动消费（选中/放弃）时清空快照。
	// 由设置「传说天赋切屏修复」（SPDSettings.legendSwitchFix，默认开）总控；关闭时不写不读，行为与旧版一致。

	/** 快照字段分隔符（天赋名是枚举名，只用 A-Z_，不含 | 与 ,） */
	private static final String SNAP_SEP = "\\|";

	/** 一个传说天赋选择窗的切屏快照（含重建窗口所需的全部信息）。 */
	private static final class OfferSnapshot {
		String tag = "";
		int depth = 0;
		int branch = 0;
		final ArrayList<LegendTalent> slots = new ArrayList<>();
		final ArrayList<LegendTalent> seen = new ArrayList<>();
		final int[] refreshCount = new int[3];
		final boolean[] goatVariant = new boolean[3];
		final ArrayList<LegendTalent> exclude = new ArrayList<>();
		/** 花园/黑龙水晶的候选池；null = 全池 */
		ArrayList<LegendTalent> pool = null;

		static OfferSnapshot capture(WndChooseTalent w) {
			OfferSnapshot s = new OfferSnapshot();
			s.tag = w.offerTag();
			s.depth = Dungeon.depth;
			s.branch = Dungeon.branch;
			s.slots.addAll(w.slots);
			s.seen.addAll(w.seen);
			System.arraycopy(w.refreshCount, 0, s.refreshCount, 0, 3);
			System.arraycopy(w.goatVariant, 0, s.goatVariant, 0, 3);
			s.exclude.addAll(w.exclude);
			s.pool = (w.candidatePool == null) ? null : new ArrayList<>(w.candidatePool);
			return s;
		}

		String serialize() {
			StringBuilder sb = new StringBuilder();
			sb.append(tag).append('|').append(depth).append('|').append(branch).append('|');
			sb.append(names(slots)).append('|').append(names(seen)).append('|');
			sb.append(refreshCount[0]).append(',').append(refreshCount[1]).append(',').append(refreshCount[2]).append('|');
			sb.append(goatVariant[0] ? '1' : '0').append(',').append(goatVariant[1] ? '1' : '0')
					.append(',').append(goatVariant[2] ? '1' : '0').append('|');
			sb.append(names(exclude)).append('|');
			sb.append(pool == null ? "-" : names(pool));
			return sb.toString();
		}

		private static String names(ArrayList<LegendTalent> list) {
			StringBuilder sb = new StringBuilder();
			for (LegendTalent t : list) {
				if (t == null) continue;
				if (sb.length() > 0) sb.append(',');
				sb.append(t.name());
			}
			return sb.toString();
		}

		/** 解析失败/旧格式/空串一律返回 null（按"没有快照"处理，行为与旧版一致）。 */
		static OfferSnapshot parse(String s) {
			if (s == null || s.isEmpty()) return null;
			String[] f = s.split(SNAP_SEP, -1);
			if (f.length < 9) return null;
			try {
				OfferSnapshot o = new OfferSnapshot();
				o.tag = f[0];
				if (o.tag.isEmpty()) return null;
				o.depth = Integer.parseInt(f[1]);
				o.branch = Integer.parseInt(f[2]);
				for (LegendTalent t : parseNames(f[3])) o.slots.add(t);
				for (LegendTalent t : parseNames(f[4])) o.seen.add(t);
				if (o.slots.isEmpty() || o.slots.size() > 3) return null;
				String[] rc = f[5].split(",", -1);
				String[] gv = f[6].split(",", -1);
				if (rc.length < 3 || gv.length < 3) return null;
				for (int i = 0; i < 3; i++) {
					o.refreshCount[i] = Math.max(0, Integer.parseInt(rc[i].trim()));
					o.goatVariant[i] = "1".equals(gv[i].trim());
				}
				for (LegendTalent t : parseNames(f[7])) o.exclude.add(t);
				if (!"-".equals(f[8])) {
					o.pool = new ArrayList<>();
					for (LegendTalent t : parseNames(f[8])) o.pool.add(t);
				}
				return o;
			} catch (RuntimeException bad) {
				return null;
			}
		}

		private static ArrayList<LegendTalent> parseNames(String csv) {
			ArrayList<LegendTalent> out = new ArrayList<>();
			if (csv == null || csv.isEmpty()) return out;
			for (String n : csv.split(",", -1)) {
				String name = n.trim();
				if (name.isEmpty()) continue;
				LegendTalent t = LegendTalent.byName(name);
				if (t != null) out.add(t);
			}
			return out;
		}
	}

	/** 当前快照是否仍属于"尚未消费"的机会（与实例方法 isOfferOpen 同口径，供静态恢复用）。 */
	private static boolean offerOpenForTag(String tag) {
		switch (tag) {
			case "MAIN":    return !Dungeon.legendMainSelectionDone;
			case "SECOND":  return !Dungeon.legendSecondOffered;
			case "THIRD":   return !Dungeon.legendThirdOffered;
			case "GARDEN":  return !Dungeon.legendGardenOffered;
			case "CRYSTAL": return !Dungeon.legendCrystalOffered;
			case "BONUS":   return true;   //奖励性额外选择无消费标记（由每层上限与幂等锁兜底）
			case "DELAY":   return Dungeon.legendDelayPending > 0;
			default:        return false;
		}
	}

	/** 把当前窗口状态写进持久化快照（设置关闭 / 已消费时改为清空）。 */
	private void saveSnapshot() {
		if (!SPDSettings.legendSwitchFix() || consumed) {
			Dungeon.legendPendingOffer = null;
			return;
		}
		Dungeon.legendPendingOffer = OfferSnapshot.capture(this).serialize();
	}

	/** 按持久化快照原样恢复本窗口的槽位/刷新次数/变体；返回 false = 无快照或不属于本次机会。 */
	private boolean tryRestoreSnapshot() {
		if (!SPDSettings.legendSwitchFix()) return false;
		OfferSnapshot s = OfferSnapshot.parse(Dungeon.legendPendingOffer);
		if (s == null) return false;
		if (!offerTag().equals(s.tag) || s.depth != Dungeon.depth || s.branch != Dungeon.branch
				|| !isOfferOpen()) {
			//快照属于别的机会/别的楼层，或本次机会已被消费：丢弃，按原逻辑重新随机
			Dungeon.legendPendingOffer = null;
			return false;
		}
		slots.clear();
		slots.addAll(s.slots);
		seen.clear();
		seen.addAll(s.seen.isEmpty() ? s.slots : s.seen);
		System.arraycopy(s.refreshCount, 0, refreshCount, 0, 3);
		System.arraycopy(s.goatVariant, 0, goatVariant, 0, 3);
		restoredOffer = true;
		logLegend("restore pending offer: " + offerTag() + " floor=" + Dungeon.depth
				+ " refreshed=" + refreshCount[0] + "/" + refreshCount[1] + "/" + refreshCount[2]);
		return true;
	}

	/**
	 * GameScene.create() 调用：场景重建/读档后，把切屏前正在选择的那一窗原样恢复。
	 * 覆盖福星 2500 层额外选择（它没有 GameScene 的补弹逻辑，旧版切屏后直接消失）。
	 * 各补弹分支都以 anyLegendWindowShown() 为闸门，故必须先于进层块执行，不会叠窗。
	 */
	public static boolean restorePendingOffer() {
		if (Dungeon.chessBlocksLegendTalents()) return false;
		if (!SPDSettings.legendSwitchFix()) return false;
		OfferSnapshot s = OfferSnapshot.parse(Dungeon.legendPendingOffer);
		if (s == null) return false;
		if (anyLegendWindowShown()){
			//旧场景销毁时窗口对象理论上会走 destroy() 清空静态引用；安卓切屏/重建的极端时序下
			//可能留下一个已脱离场景（parent==null）的悬空引用，会让 anyLegendWindowShown() 恒真、
			//选择窗永远补不回来（表现为"切屏后消失"）。这里以"是否挂在场景上"为准清理。
			if (legendShown != null && legendShown.parent == null){
				logLegend("clear stale legend window ref (detached)");
				legendShown = null;
				gardenShown = null;
			} else {
				return false;   //已有窗在屏：不重复弹（快照保留）
			}
		}
		if (Dungeon.hero == null || !Dungeon.hero.isAlive()
				|| !Dungeon.legendTalentsEnabled
				|| com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active
				|| com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) {
			Dungeon.legendPendingOffer = null;
			return false;
		}
		if (s.depth != Dungeon.depth || s.branch != Dungeon.branch || !offerOpenForTag(s.tag)) {
			Dungeon.legendPendingOffer = null;
			return false;
		}
		WndChooseTalent w;
		switch (s.tag) {
			case "MAIN":    w = new WndChooseTalent(s.exclude, true); break;
			case "THIRD":   w = new WndChooseTalent(s.exclude, false, true); break;
			case "GARDEN":  w = new WndChooseTalent(s.exclude, s.pool, true); break;
			case "CRYSTAL": w = new WndChooseTalent(s.exclude, s.pool, false, false, true); break;
			case "BONUS":   w = new WndChooseTalent(s.exclude, null, false, true); break;
			case "DELAY":   w = WndChooseTalent.delayedSelection(s.exclude); break;
			default:        w = new WndChooseTalent(s.exclude); break;   //SECOND
		}
		GameScene.show(w);
		return true;
	}

	/** 新局/界面重置时清空快照（Dungeon.init 里已经清空字段，这里供其它入口复用）。 */
	public static void clearPendingOffer() {
		Dungeon.legendPendingOffer = null;
	}

	/** 本次窗口是否由切屏快照恢复：恢复的窗口保留快照里的羊刀变体，不再在 layout 里重掷。 */
	private boolean restoredOffer = false;

	/** 创建一张天赋卡片（卡片本身只负责显示与交互，数据仍由窗口统一管理）。 */
	private TalentCard createCard(int idx) {
		TalentCard c = new TalentCard(idx, slots.get(idx), goatVariant[idx], cardW, cardH);
		c.setSize(cardW, cardH);
		c.setPos(restX[idx], restY[idx]);
		return c;
	}

	/** 刷新单个槽位：排除当前槽位/已选/本次出现过的天赋，成功后写入快照。 */
	private LegendTalent refreshSlot(int idx) {
		if (refreshCount[idx] >= maxRefresh) return null;
		ArrayList<LegendTalent> excluding = new ArrayList<>(slots);
		excluding.addAll(this.exclude);
		excluding.addAll(seen);
		LegendTalent next = (candidatePool == null)
				? LegendTalent.refresh(excluding)
				: LegendTalent.refreshFromPool(candidatePool, excluding);
		if (next != null) {
			refreshCount[idx]++;
			seen.add(next);
			slots.set(idx, next);
			rollGoatVariant(idx, next);
			if (!previewOnly) saveSnapshot();
		}
		return next;
	}

	/** 卡片上的刷新按钮：翻到背面 -> 换牌 -> 翻回正面。 */
	private void refreshCard(final int idx) {
		if (introPlaying || refreshing[idx] || consumed) return;
		if (refreshCount[idx] >= maxRefresh) return;
		final LegendTalent next = refreshSlot(idx);
		if (next == null) return;

		refreshing[idx] = true;
		final TalentCard old = cards[idx];
		if (old == null) {
			refreshing[idx] = false;
			return;
		}
		old.setFocus(false);
		old.startFlip(1f, 0f, 0.16f, new Callback() {
			@Override
			public void call() {
				Game.runOnRenderThread(new Callback() {
					@Override
					public void call() {
						if (consumed || WndChooseTalent.this.parent == null || cards[idx] != old) {
							refreshing[idx] = false;
							return;
						}
						remove(old);
						old.destroy();

						final TalentCard fresh = createCard(idx);
						cards[idx] = fresh;
						add(fresh);
						fresh.applyFlip(0f);
						fresh.setFocus(true);
						fresh.setHighlight(portrait || idx == 1);
						fresh.startFlip(0f, 1f, 0.16f, new Callback() {
							@Override
							public void call() {
								refreshing[idx] = false;
								if (cards[idx] == fresh) {
									fresh.setFocus(true);
								}
								updateOwnedButton();
							}
						});
					}
				});
			}
		});
	}

	private String ownedLabel() {
		return "已选天赋 " + Dungeon.chosenLegendTalents.size();
	}

	private void updateOwnedButton() {
		if (ownedButton != null) ownedButton.setLabel(ownedLabel());
	}

	/** 已选天赋列表：保留原有详情查看与混沌召唤“点中即质变”的行为。 */
	private void showOwned() {
		if (Dungeon.chosenLegendTalents.isEmpty()) {
			GLog.i("当前还没有已选天赋。");
			return;
		}

		final Window w = new Window();
		float uiW = PixelScene.uiCamera.width;
		float uiH = PixelScene.uiCamera.height;
		int wW = (int) Math.min(uiW - 16, 116);
		int wH = (int) Math.min(uiH - 20, 168);

		RenderedTextBlock title = PixelScene.renderTextBlock(7);
		title.text("已选天赋", wW - 6);
		title.hardlight(TITLE_COLOR);
		title.setPos(2, 2);
		w.add(title);

		Component content = new Component();
		float y = 0;
		for (final String talentName : Dungeon.chosenLegendTalents) {
			final LegendTalent owned = LegendTalent.byName(talentName);
			if (owned == null) continue;

			RedButton ownedBtn = new RedButton(LegendTalentFuncs.displayTitle(owned), 5) {
				@Override
				protected void onClick() {
					if (owned == LegendTalent.CHAOS_SUMMON) {
						LegendTalentFuncs.mutateChaosSummon();
						w.hide();
						updateOwnedButton();
						return;
					}
					Image detailIcon = owned.hasArt() ? new Image(owned.image()) : Icons.TALENT.get();
					detailIcon.scale.set(12 / detailIcon.width());
					GameScene.show(new WndJournalItem(detailIcon,
							LegendTalentFuncs.displayTitle(owned),
							LegendTalentFuncs.displayDesc(owned)));
				}
			};
			ownedBtn.leftJustify = true;
			ownedBtn.multiline = true;
			ownedBtn.setRect(0, y, wW - 10, 12);
			if (owned.hasArt()) {
				Image ownedImg = new Image(owned.image());
				ownedImg.scale.set(9 / ownedImg.width());
				ownedBtn.icon(ownedImg);
			}
			content.add(ownedBtn);
			y = ownedBtn.bottom() + 1;
		}
		content.setSize(wW - 10, y);

		ScrollPane pane = new ScrollPane(content);
		w.add(pane);
		w.resize(wW, wH);
		float paneH = Math.min(y, wH - title.bottom() - 6);
		pane.setRect(0, title.bottom() + 2, wW - 4, paneH);
		w.resize(wW, (int) (title.bottom() + 2 + paneH + 2));

		GameScene.show(w);
	}

	//==================== 抽卡入场动画 ====================

	private void startIntro() {
		introPlaying = true;
		introPlayed = false;
		introT = 0f;
		updateHint();

		if (ownedButton != null) ownedButton.visible = false;
		if (forfeitButton != null) forfeitButton.visible = false;
		if (footerHint != null) footerHint.visible = false;

		for (int i = 0; i < 3; i++) {
			if (cards[i] == null) continue;
			cards[i].setFocus(true);
			cards[i].applyFlip(0f);
			cards[i].visible = portrait || animType != 1;
		}

		if (animType == 1 && !portrait) createFx();

		float centerX = (W - cardW) / 2f;
		if (portrait) {
			//竖屏上下结构：三张卡都从左侧屏外依次滑入自己的位置，落位后再翻面。
			createPortraitBurst();
			for (int i = 0; i < 3; i++) {
				startX[i] = -cardW - 8f;
				startY[i] = restY[i];
				if (cards[i] != null) {
					cards[i].setPos(startX[i], startY[i]);
					cards[i].visible = true;
				}
			}
		} else if (animType == 0) {
			// A：三张牌从中央叠放 -> 发到牌位 -> 依次翻面
			for (int i = 0; i < 3; i++) {
				startX[i] = centerX + (i - 1) * 1.5f;
				startY[i] = cardY + cardH * 0.22f;
				if (cards[i] != null) cards[i].setPos(startX[i], startY[i]);
			}
		} else if (animType == 2) {
			// C：从底部牌堆弧形发牌
			for (int i = 0; i < 3; i++) {
				startX[i] = centerX;
				startY[i] = H + 2 + i * 1.5f;
				if (cards[i] != null) cards[i].setPos(startX[i], startY[i]);
			}
		} else {
			// B：光柱中央先出现一张，再展开
			for (int i = 0; i < 3; i++) {
				startX[i] = centerX;
				startY[i] = cardY + cardH * 0.10f;
				if (cards[i] != null) cards[i].setPos(startX[i], startY[i]);
			}
		}

		if (skipButton == null) {
			skipButton = new RedButton("跳过", 4) {
				@Override
				protected void onClick() {
					finishIntro();
				}
			};
			skipButton.setRect(W - 28, H - 11, 26, 9);
			add(skipButton);
		}
		skipButton.visible = true;
	}

	private void updateIntro() {
		float t = introT;
		if (portrait) {
			updatePortraitIntro(t);
			return;
		}
		if (animType == 0) {
			float centerX = (W - cardW) / 2f;
			for (int i = 0; i < 3; i++) {
				if (cards[i] == null) continue;
				float p = clamp((t - 0.08f - i * 0.06f) / 0.45f, 0f, 1f);
				float e = easeOut(p);
				cards[i].setPos(lerp(centerX, restX[i], e), lerp(cardY + cardH * 0.22f, restY[i], e));
				float fp = clamp((t - 0.55f - i * 0.14f) / 0.28f, 0f, 1f);
				cards[i].applyFlip(fp);
			}
			if (t > 1.35f) finishIntro();
		} else if (animType == 2) {
			float centerX = (W - cardW) / 2f;
			for (int i = 0; i < 3; i++) {
				if (cards[i] == null) continue;
				float p = clamp((t - 0.08f - i * 0.05f) / 0.50f, 0f, 1f);
				float e = easeOut(p);
				float x = lerp(centerX, restX[i], e);
				float y = lerp(H + 2 + i * 1.5f, restY[i], e) - (float) Math.sin(Math.PI * e) * cardH * 0.18f;
				cards[i].setPos(x, y);
				float fp = clamp((t - 0.65f - i * 0.13f) / 0.25f, 0f, 1f);
				cards[i].applyFlip(fp);
			}
			if (t > 1.45f) finishIntro();
		} else {
			updateFx();
			int center = 1;
			float centerX = (W - cardW) / 2f;
			float centerY = cardY + cardH * 0.10f;
			if (t >= 0.82f) {
				TalentCard mid = cards[center];
				if (mid != null) {
					mid.visible = true;
					mid.setPos(centerX, centerY);
					mid.applyFlip(1f);
				}
			}
			if (t >= 1.02f) {
				float e = easeOut(clamp((t - 1.02f) / 0.40f, 0f, 1f));
				for (int i = 0; i < 3; i++) {
					if (cards[i] == null) continue;
					cards[i].visible = true;
					float x = lerp(centerX, restX[i], e);
					float y = lerp(centerY, restY[i], e);
					cards[i].setPos(x, y);
					if (i != center) {
						float fp = clamp((t - 1.46f - (i == 0 ? 0f : 0.06f)) / 0.22f, 0f, 1f);
						cards[i].applyFlip(fp);
					}
				}
			}
			if (t > 1.90f) finishIntro();
		}
	}

	/**
	 * 竖屏上下结构入场：每张卡从左侧屏外依次滑入自己的上下卡位，落位瞬间喷出方块光效，随后翻面。
	 * 三张卡共用同一时间轴，间隔 {@link #INTRO_STAGGER}，避免同时挤在左侧。
	 */
	private void updatePortraitIntro(float t) {
		updatePortraitBurst(t);

		for (int i = 0; i < 3; i++) {
			TalentCard card = cards[i];
			if (card == null) continue;
			float s0 = INTRO_START + i * INTRO_STAGGER;
			float e = easeOut(clamp((t - s0) / INTRO_SLIDE, 0f, 1f));
			card.setPos(lerp(-cardW - 8f, restX[i], e), restY[i]);
			card.visible = true;
			float fp = clamp((t - (portraitLandTime(i) + INTRO_FLIP_DELAY)) / INTRO_FLIP_DUR, 0f, 1f);
			card.applyFlip(fp);
		}

		if (t > portraitLandTime(2) + INTRO_FLIP_DELAY + INTRO_FLIP_DUR + 0.15f) finishIntro();
	}

	/** 第 i 张卡的落位时刻。 */
	private static float portraitLandTime(int i) {
		return INTRO_START + i * INTRO_STAGGER + INTRO_SLIDE;
	}

	/** 在卡片之上创建方块光效层：每张卡一组散射方块 + 一条落位横光。 */
	private void createPortraitBurst() {
		removePortraitBurst();
		burstLayer = new Component();
		add(burstLayer);
		for (int i = 0; i < 3; i++) {
			ColorBlock f = new ColorBlock(cardW * 0.9f, 2f, 0xFFFFF2C8);
			f.visible = false;
			burstFlash[i] = f;
			burstLayer.add(f);
			for (int j = 0; j < BURST_PER_CARD; j++) {
				ColorBlock b = new ColorBlock(2f, 2f, 0xFFFFE9A8);
				b.visible = false;
				burstBlocks.add(b);
				burstLayer.add(b);
			}
		}
	}

	private void updatePortraitBurst(float t) {
		if (burstLayer == null) return;
		for (int i = 0; i < 3; i++) {
			float age = t - portraitLandTime(i);
			boolean active = age >= 0f && age <= BURST_DUR;
			float p = active ? age / BURST_DUR : 0f;

			ColorBlock f = burstFlash[i];
			if (f != null) {
				if (!active) {
					f.visible = false;
				} else {
					float w = cardW * (0.22f + 0.78f * easeOut(Math.min(1f, p * 1.8f)));
					f.visible = true;
					f.size(w, Math.max(1.2f, 2.2f * (1f - p)));
					f.x = restX[i] + (cardW - w) / 2f;
					f.y = restY[i] + cardH / 2f - f.height() / 2f;
					f.alpha(0.9f * (1f - p * p));
				}
			}

			for (int j = 0; j < BURST_PER_CARD; j++) {
				int k = i * BURST_PER_CARD + j;
				if (k >= burstBlocks.size()) break;
				ColorBlock b = burstBlocks.get(k);
				if (!active) {
					b.visible = false;
					continue;
				}
				float e = easeOut(p);
				double ang = Math.PI * 2.0 * j / BURST_PER_CARD + i * 0.37;
				float r = lerp(cardW * 0.10f, Math.max(cardW, cardH) * 0.62f, e);
				float size = lerp(j % 3 == 0 ? 3.6f : 2.4f, 0.6f, p);
				b.size(size, size);
				b.x = restX[i] + cardW / 2f + (float) Math.cos(ang) * r - size / 2f;
				b.y = restY[i] + cardH / 2f + (float) Math.sin(ang) * r * 0.60f - size / 2f;
				b.visible = true;
				b.alpha(0.95f * (1f - p * p));
			}
		}
	}

	private void removePortraitBurst() {
		for (ColorBlock b : burstBlocks) b.destroy();
		burstBlocks.clear();
		for (int i = 0; i < 3; i++) {
			if (burstFlash[i] != null) {
				burstFlash[i].destroy();
				burstFlash[i] = null;
			}
		}
		if (burstLayer != null) {
			remove(burstLayer);
			burstLayer.destroy();
			burstLayer = null;
		}
	}

	private void finishIntro() {
		if (!introPlaying) return;
		introPlaying = false;
		introPlayed = true;

		for (int i = 0; i < 3; i++) {
			if (cards[i] == null) continue;
			cards[i].visible = true;
			cards[i].setPos(restX[i], restY[i]);
			cards[i].applyFlip(1f);
			cards[i].setFocus(true);
			cards[i].setHighlight(portrait || i == 1);
		}

		if (skipButton != null) {
			remove(skipButton);
			skipButton.destroy();
			skipButton = null;
		}
		removeFx();
		if (ownedButton != null) ownedButton.visible = true;
		if (forfeitButton != null) forfeitButton.visible = true;
		if (footerHint != null) footerHint.visible = true;
		updateHint();
	}

	private void showRest() {
		introPlaying = false;
		for (int i = 0; i < 3; i++) {
			if (cards[i] == null) continue;
			cards[i].visible = true;
			cards[i].setPos(restX[i], restY[i]);
			cards[i].applyFlip(1f);
			cards[i].setFocus(true);
			cards[i].setHighlight(portrait || i == 1);
		}
		if (skipButton != null) {
			remove(skipButton);
			skipButton.destroy();
			skipButton = null;
		}
		removeFx();
		if (ownedButton != null) ownedButton.visible = true;
		if (forfeitButton != null) forfeitButton.visible = true;
		if (footerHint != null) footerHint.visible = true;
		updateHint();
	}

	private void updateHint() {
		if (hint == null) return;
		String text;
		if (introPlaying) {
			text = "正在抽取传奇天赋……点击「跳过」立即揭晓";
		} else {
			text = "从 3 个随机天赋中选择 1 个。每张卡可刷新 " + maxRefresh + " 次。";
		}
		hint.text(text, W - 4);
		hint.hardlight(0xB8AE9A);
	}

	//==================== B 版光柱特效 ====================

	private void createFx() {
		if (fxLayer == null) return;
		beam = new ColorBlock(2, H, 0xFFBFFFE8);
		beam.visible = false;
		fxLayer.add(beam);

		for (int i = 0; i < 18; i++) {
			ColorBlock s = new ColorBlock(1.5f, 1.5f, 0xFFBFFFE8);
			s.visible = false;
			sparks.add(s);
			fxLayer.add(s);
		}

		if (flash == null) {
			flash = new ColorBlock(W, H, 0xFFFFFFFF);
			flash.visible = false;
			add(flash);
		}
	}

	private void updateFx() {
		if (beam == null) return;
		float t = introT;
		float p = clamp(t / 0.80f, 0f, 1f);
		beam.visible = t < 1.02f;
		beam.size(2 + 9 * p, H);
		beam.x = (W - beam.width()) / 2f;
		beam.y = 0;
		beam.alpha(0.65f * p);

		float cx = W / 2f;
		float cy = cardY + cardH * 0.5f;
		for (int i = 0; i < sparks.size(); i++) {
			ColorBlock s = sparks.get(i);
			s.visible = t < 1.02f;
			float a = (float) (i * Math.PI * 2f / sparks.size()) + p * 2.4f;
			float radius = lerp(Math.max(W, cardH) * 0.72f, 6f, p);
			s.x = cx + (float) Math.cos(a) * radius;
			s.y = cy + (float) Math.sin(a) * radius * 0.62f;
			s.alpha(0.25f + 0.75f * p);
		}

		if (flash != null) {
			float fa = 0f;
			if (t >= 0.74f && t < 0.98f) {
				fa = (float) Math.sin(Math.PI * clamp((t - 0.74f) / 0.24f, 0f, 1f)) * 0.75f;
			} else if (t >= 1.52f && t < 1.70f) {
				fa = (float) Math.sin(Math.PI * clamp((t - 1.52f) / 0.18f, 0f, 1f)) * 0.32f;
			}
			flash.visible = fa > 0.01f;
			flash.alpha(fa);
		}
	}

	private void removeFx() {
		if (beam != null) {
			beam.destroy();
			beam = null;
		}
		for (ColorBlock s : sparks) {
			s.destroy();
		}
		sparks.clear();
		if (fxLayer != null) {
			remove(fxLayer);
			fxLayer.destroy();
			fxLayer = null;
		}
		if (flash != null) {
			remove(flash);
			flash.destroy();
			flash = null;
		}
		removePortraitBurst();
	}

	//==================== 主界面布局 ====================

	/** 界面模式分派：0=A / 1=B / 2=C 使用卡片抽卡界面；3=原版设置使用旧版列表界面（无动画）。 */
	private void layout() {
		animType = SPDSettings.legendCardAnim();
		if (animType == 3) {
			layoutOriginal();
		} else {
			layoutCards();
		}
	}

	private void layoutCards() {
		// 只销毁内容区（index >= SKELETON_COUNT）的旧子组件，保留 blocker/shadow/chrome。
		while (length > SKELETON_COUNT) {
			Gizmo g = members.remove(length - 1);
			length--;
			if (g != null) {
				g.parent = null;
				g.destroy();
			}
		}
		for (int i = 0; i < 3; i++) {
			cards[i] = null;
			refreshing[i] = false;
		}
		fxLayer = null;
		beam = null;
		flash = null;
		burstLayer = null;
		burstBlocks.clear();
		for (int i = 0; i < 3; i++) burstFlash[i] = null;
		skipButton = null;
		ownedButton = null;
		forfeitButton = null;
		closeButton = null;
		sparks.clear();

		portrait = !PixelScene.landscape();
		float uiW = PixelScene.uiCamera.width;
		float uiH = PixelScene.uiCamera.height;
		//竖屏铺满可用宽度（手机屏宽），横屏限制最大宽度避免卡片被拉得过大
		W = (int) (uiW - 12);
		if (!portrait) W = Math.min(W, 460);
		H = (int) (uiH - 12);
		resize(W, H);

		//深色底板：盖住默认米色窗口底，保证卡片区域是暗色
		ColorBlock panel = new ColorBlock(W, H, 0xFF07090A);
		panel.x = 0;
		panel.y = 0;
		add(panel);

		//标题左侧的金色菱形标识，对应预览图里的宝石图标
		Image gem = Icons.TALENT.get();
		gem.hardlight(0xE8C874);
		float gemScale = 9f / Math.max(1f, gem.width());
		gem.scale.set(gemScale);
		gem.x = 2;
		gem.y = 4;
		add(gem);

		RenderedTextBlock title = PixelScene.renderTextBlock(11);
		title.text("传奇天赋", Math.max(20, W - 70));
		title.hardlight(0xE8C874);
		title.setPos(13, 2);
		add(title);

		closeButton = new IconButton(Icons.get(Icons.CLOSE)) {
			@Override
			protected void onClick() {
				onBackPressed();
			}
		};
		closeButton.setRect(W - 12, 1, 10, 10);
		add(closeButton);

		//竖屏把“层数 + 机会”合并到一个标签里，与竖屏预览一致
		String chipText = portrait
				? "第 " + Math.max(1, Dungeon.depth) + " 层 · 1/1"
				: "第 " + Math.max(1, Dungeon.depth) + " 层";
		floorChip = new Chip(chipText, 5, false);
		float floorW = floorChip.textWidth() + 7;
		floorChip.setRect(W - 14 - floorW, 2, floorW, 10);
		add(floorChip);
		if (!portrait) {
			chanceChip = new Chip("选择机会 1/1", 5, false);
			float chanceW = chanceChip.textWidth() + 7;
			chanceChip.setRect(floorChip.left() - chanceW - 2, 2, chanceW, 10);
			add(chanceChip);
		}

		hint = PixelScene.renderTextBlock(5);
		hint.hardlight(0xB8AE9A);
		hint.maxWidth(W - 4);
		hint.setPos(2, title.bottom() + 1);
		add(hint);
		//先填充文本，否则 hint 高度为 0，卡片会向上覆盖副标题
		updateHint();

		float footerH = 11;
		float footerHintH = 8;
		//竖屏上下结构不再需要轮播圆点
		//预留“待确认”页签向上探出的空间，避免压住副标题
		cardY = hint.bottom() + 6;
		float areaH = H - footerH - footerHintH - 2 - cardY;

		float gap = 2;
		if (portrait) {
			//竖屏改为上下结构：三张卡等分可用高度，全部同时可见
			gap = 6;
			cardH = (areaH - gap * 2) / 3f;
			//保持接近参考图的方卡比例，两侧留出与预览图一致的边距
			cardW = Math.min(W - 10f, cardH * 1.30f);
		} else {
			cardW = (W - 4 - gap * 2) / 3f;
			cardH = Math.min(areaH, cardW * 1.50f);
		}
		if (!portrait) cardY += (areaH - cardH) / 2f;
		float centerX = (W - cardW) / 2f;
		for (int i = 0; i < 3; i++) {
			restX[i] = portrait ? centerX : 2 + i * (cardW + gap);
			restY[i] = portrait ? cardY + i * (cardH + gap) : cardY;
		}

		// 光柱层在卡片下方；即使非 B 版也保留空层，避免反复增删。
		fxLayer = new Component();
		add(fxLayer);

		for (int i = 0; i < 3; i++) {
			cards[i] = createCard(i);
			add(cards[i]);
			cards[i].setPos(restX[i], restY[i]);
			cards[i].setHighlight(portrait || i == 1);
		}

		footerHint = PixelScene.renderTextBlock(4);
		footerHint.text("点击卡片选中 · 点击窗外仅暂时关闭（不放弃） · 「放弃选择」永久放弃", W - 4);
		footerHint.align(RenderedTextBlock.CENTER_ALIGN);
		footerHint.hardlight(0x8D8474);
		footerHint.setPos(2, H - footerH - footerHintH - 1);
		add(footerHint);

		ownedButton = new CardButton(ownedLabel(), 4, false) {
			@Override
			protected void onClick() {
				showOwned();
			}
		};
		float ownedW = Math.max(40, ownedButton.preferredWidth());
		ownedButton.setRect(2, H - footerH, ownedW, 9);
		ownedButton.givePointerPriority();
		add(ownedButton);

		forfeitButton = new CardButton("放弃选择", 4, false) {
			@Override
			protected void onClick() {
				confirmForfeit();
			}
		};
		float forfeitW = Math.max(40, forfeitButton.preferredWidth());
		forfeitButton.setRect(W - 2 - forfeitW, H - footerH, forfeitW, 9);
		forfeitButton.givePointerPriority();
		add(forfeitButton);

		if (!introPlayed) {
			startIntro();
		} else {
			showRest();
		}
	}

	//==================== 原版设置：旧版列表界面（无动画） ====================
	//
	// 选择「原版设置」后完全沿用引入抽卡卡片之前的选择窗：窗口直接弹出，
	// 3 个天赋以「标题 + 描述」按钮平铺，右侧刷新图标，底部已选天赋与放弃选择。
	// 不创建任何卡片、光效、入场/翻牌动画。数据（快照恢复、刷新排除、羊刀变体等）与卡片模式共用。

	/** 创建一个原版列表槽位按钮：标题+描述，描述超长自动缩小字号。 */
	private RedButton createListSlotButton(final int idx, LegendTalent t, float top) {
		boolean goat = (t == LegendTalent.COMBO_STRIKE || t == LegendTalent.DRINK_BLOOD_SWORD) && goatVariant[idx];
		//羊刀文案统一取自 LegendTalentFuncs（已选天赋列表也走同一口径，避免两处分叉）
		String shownTitle = LegendTalentFuncs.slotTitle(t, goat);
		String shownDesc = LegendTalentFuncs.slotDesc(t, goat);
		int len = shownDesc.length();
		int fontSize = (len > 110) ? 3 : (len > 45) ? 4 : 5;
		RedButton slot = new RedButton(shownTitle + "\n" + shownDesc, fontSize) {
			@Override
			protected void onClick() {
				//从 slots 读取当前天赋（刷新后可能已变化），不要用捕获的旧 t
				confirm(slots.get(idx), goatVariant[idx]);
			}
		};
		slot.leftJustify = true;
		slot.multiline = true;
		slot.setRect(0, top, WIDTH - 18, SLOT_H - 4);

		//天赋专属图标（生成的高清图），缩放到按钮左侧显示；图还没画的天赋就不放图标
		if (t.hasArt()) {
			Image talentImg = new Image(t.image());
			talentImg.scale.set((SLOT_H - 12) / talentImg.width());
			slot.icon(talentImg);
		}
		return slot;
	}

	/** 用新按钮替换原版列表指定槽位的旧按钮（理由同 replaceSlotButton 的旧版注释）。 */
	private void replaceListSlotButton(int idx, RedButton fresh) {
		RedButton old = slotButtons[idx];
		if (old != null) {
			members.remove(old);
			length--;
			old.destroy();
		}
		add(fresh);
		slotButtons[idx] = fresh;
	}

	private void layoutOriginal() {
		// 只销毁内容区（index >= SKELETON_COUNT）的旧子组件，保留 blocker/shadow/chrome。
		while (length > SKELETON_COUNT) {
			Gizmo g = members.remove(length - 1);
			length--;
			if (g != null) {
				g.parent = null;
				g.destroy();
			}
		}
		// 清理卡片模式的运行时引用，避免切换到原版后 update() 误触已销毁的卡片
		for (int i = 0; i < 3; i++) {
			cards[i] = null;
			refreshing[i] = false;
			slotButtons[i] = null;
		}
		introPlaying = false;
		introPlayed = true;
		fxLayer = null;
		beam = null;
		flash = null;
		burstLayer = null;
		burstBlocks.clear();
		for (int i = 0; i < 3; i++) burstFlash[i] = null;
		sparks.clear();
		skipButton = null;
		ownedButton = null;
		forfeitButton = null;
		closeButton = null;
		hint = null;
		footerHint = null;
		floorChip = null;
		chanceChip = null;

		float y = 0;

		RenderedTextBlock title = PixelScene.renderTextBlock(7);
		title.text("选择传奇天赋", WIDTH);
		title.setPos(0, y);
		add(title);
		y = title.bottom() + GAP;

		RenderedTextBlock hintText = PixelScene.renderTextBlock(5);
		String refreshTip = (maxRefresh > 1) ? "每个天赋最多可刷新 2 次" : "每个天赋仅可刷新一次";
		hintText.text("从 3 个随机天赋中选择 1 个。点击右侧按钮可刷新单个天赋（" + refreshTip + "）。点击窗口外/返回键可暂时关闭（不放弃），点「放弃选择」永久放弃。", WIDTH);
		hintText.setPos(0, y);
		add(hintText);
		y = hintText.bottom() + 3 * GAP;

		for (int i = 0; i < slots.size(); i++) {
			final int idx = i;
			final LegendTalent t = slots.get(i);
			//槽位天赋确定：连打 50% 掷羊刀变体。
			//切屏快照恢复的窗口保留快照里的变体，不再重掷（否则切屏=免费重摇羊刀）。
			if (!restoredOffer) {
				rollGoatVariant(idx, t);
			}

			RedButton slot = createListSlotButton(idx, t, y);
			add(slot);
			slotButtons[i] = slot;

			IconButton refresh = new IconButton(Icons.SHUFFLE.get()) {
				@Override
				protected void onClick() {
					//刷新次数上限：默认 1 次；成就「绝世天骄」解锁后 2 次（用满即忽略后续点击）
					if (refreshCount[idx] >= maxRefresh) return;
					ArrayList<LegendTalent> excluding = new ArrayList<>(slots);
					excluding.addAll(WndChooseTalent.this.exclude);
					excluding.addAll(seen);
					LegendTalent next = (candidatePool == null)
							? LegendTalent.refresh(excluding)
							: LegendTalent.refreshFromPool(candidatePool, excluding);
					if (next != null) {
						refreshCount[idx]++;
						seen.add(next);
						slots.set(idx, next);
						rollGoatVariant(idx, next);
						//按新天赋重建该槽位按钮（描述长度不同→字号档位可能变化）
						RedButton fresh = createListSlotButton(idx, next, slotButtons[idx].top());
						replaceListSlotButton(idx, fresh);
						//刷新结果同步进切屏快照
						if (!previewOnly) saveSnapshot();
						if (refreshCount[idx] >= maxRefresh) {
							enable(false);
						}
					}
				}

				@Override
				protected String hoverText() {
					if (maxRefresh <= 1) return "刷新（仅一次）";
					int left = maxRefresh - refreshCount[idx];
					return "刷新（还可 " + left + " 次）";
				}
			};
			refresh.setRect(WIDTH - 16, slot.top() + (slot.height() - 16) / 2, 16, 16);
			if (refreshCount[idx] >= maxRefresh) {
				refresh.enable(false);
			}
			add(refresh);

			y = slot.bottom() + GAP;
		}

		//已选天赋区：列出当前已拥有的传说天赋（质变天赋显示"质变*"前缀）
		if (!Dungeon.chosenLegendTalents.isEmpty()) {
			RenderedTextBlock ownedTitle = PixelScene.renderTextBlock(7);
			ownedTitle.text("已选天赋", WIDTH);
			ownedTitle.setPos(0, y);
			add(ownedTitle);
			y = ownedTitle.bottom() + GAP;

			for (final String talentName : Dungeon.chosenLegendTalents) {
				final LegendTalent owned = LegendTalent.byName(talentName);
				if (owned == null) continue;

				RedButton ownedBtn = new RedButton(LegendTalentFuncs.displayTitle(owned), 5) {
					@Override
					protected void onClick() {
						//混沌召唤：点击条目即质变（点中即生效、没有按钮）。
						if (owned == LegendTalent.CHAOS_SUMMON) {
							LegendTalentFuncs.mutateChaosSummon();
							//延后一帧重建列表：本按钮正在派发点击事件，立刻销毁自身有迭代风险。
							//必须用 WndChooseTalent.this.layout()，会按当前设置重新分派到原版布局。
							Game.runOnRenderThread(new Callback() {
								@Override
								public void call() {
									WndChooseTalent.this.layout();
								}
							});
							return;
						}
						//点击查看天赋详情（图标与图鉴一致，缩放到 16px 防止撑爆窗口）
						Image detailIcon = owned.hasArt() ? new Image(owned.image()) : Icons.TALENT.get();
						detailIcon.scale.set(16 / detailIcon.width());
						GameScene.show(new WndJournalItem(
								detailIcon, LegendTalentFuncs.displayTitle(owned), LegendTalentFuncs.displayDesc(owned)));
					}
				};
				ownedBtn.leftJustify = true;
				ownedBtn.multiline = true;
				ownedBtn.setRect(0, y, WIDTH - 32, 16);
				if (owned.hasArt()) {
					Image ownedImg = new Image(owned.image());
					ownedImg.scale.set(12 / ownedImg.width());
					ownedBtn.icon(ownedImg);
				}
				add(ownedBtn);
				y = ownedBtn.bottom() + GAP;
			}
			y += GAP;
		}

		RedButton cancel = new RedButton("放弃选择", 6) {
			@Override
			protected void onClick() {
				//主动放弃是"永久消费选择权"的不可逆操作 → 先二次确认，防误触
				confirmForfeit();
			}
		};
		cancel.setRect(WIDTH - 52, y, 52, 16);
		add(cancel);

		resize(WIDTH, (int) cancel.bottom() + 6);
	}

	/** 竖屏“左图右文”布局的插画方框边长。 */
	private static float cardArtSide(float cw, float ch) {
		return Math.min(ch - 6, cw * 0.42f);
	}

	/** 竖屏文本列相对卡片左边的起始偏移。 */
	private static float cardTextX(float cw, float ch) {
		return 3 + cardArtSide(cw, ch) + 4;
	}

	/** 竖屏文本列宽度。 */
	private static float cardTextW(float cw, float ch) {
		return Math.max(8, cw - cardTextX(cw, ch) - 4);
	}

	/** 描边按钮：深色底 + 灰/金描边 + 文本，贴近抽卡预览的按钮样式。 */
	private class CardButton extends Button {
		private ColorBlock bg, fillGold, borderGrey, borderGold;
		private RenderedTextBlock label;
		private boolean goldText;
		private boolean primary;
		private int fixedLabelColor = -1;

		CardButton(String text, int size, boolean goldText) {
			super();
			this.goldText = goldText;
			//先画外框，再画内嵌填充，保证按钮呈“深色底 + 1px 描边”而不是整块实心。
			borderGrey = new ColorBlock(1, 1, 0xFF5A5348);
			add(borderGrey);
			borderGold = new ColorBlock(1, 1, 0xFFE8C874);
			add(borderGold);
			fillGold = new ColorBlock(1, 1, 0xFFD9B45C);
			add(fillGold);
			bg = new ColorBlock(1, 1, 0xFF11100D);
			add(bg);
			label = PixelScene.renderTextBlock(size);
			label.text(text);
			add(label);
			setPrimary(false);
		}

		/** 主按钮：金色实心 + 深色文字；非主按钮：深色底 + 描边。 */
		void setPrimary(boolean value) {
			primary = value;
			borderGold.visible = value;
			borderGrey.visible = !value;
			fillGold.visible = value;
			bg.visible = !value;
			applyLabelColor();
		}

		/** 固定文本色与字形描边：选择按钮用红色、不加粗（描边是游戏里“加粗观感”的来源）。 */
		void setLabelStyle(int color, boolean bold) {
			fixedLabelColor = color;
			label.border(bold);
			applyLabelColor();
		}

		private void applyLabelColor() {
			if (label == null) return;
			if (!active) {
				label.hardlight(0x6E6656);
			} else if (fixedLabelColor != -1) {
				label.hardlight(fixedLabelColor);
			} else {
				label.hardlight(primary ? 0x1A1710 : (goldText ? 0xE8C874 : 0xD8D2C4));
			}
		}

		void setLabel(String text) {
			label.text(text);
			layout();
		}

		float preferredWidth() {
			return label.width() + 8;
		}

		void setEnabled(boolean value) {
			active = value;
			applyLabelColor();
		}

		@Override
		protected void layout() {
			//同步 Button 的点击热区，否则 hotArea 恒为 0x0，按钮无法响应点击
			super.layout();
			borderGrey.x = borderGold.x = x;
			borderGrey.y = borderGold.y = y;
			borderGrey.size(width, height);
			borderGold.size(width, height);
			fillGold.x = bg.x = x + 1;
			fillGold.y = bg.y = y + 1;
			fillGold.size(width - 2, height - 2);
			bg.size(width - 2, height - 2);
			if (label != null) {
				label.maxWidth(Math.max(8, (int) width - 4));
				label.setPos(x + (width - label.width()) / 2f, y + (height - label.height()) / 2f);
			}
		}
	}

	/** 小型信息标签，如“传奇”“待确认”“第2层”。 */
	private class Chip extends Component {
		private ColorBlock bg, fill, border;
		private RenderedTextBlock label;
		private boolean goldStyle;

		Chip(String text, int size, boolean gold) {
			this(text, size, gold, false);
		}

		/** filled=true：金色实心标签（如“待确认”），文字用深色。 */
		Chip(String text, int size, boolean gold, boolean filled) {
			super();
			goldStyle = gold;
			border = new ColorBlock(1, 1, gold ? 0xFFE8C874 : 0xFF5A5348);
			add(border);
			fill = new ColorBlock(1, 1, 0xFFE8C874);
			add(fill);
			bg = new ColorBlock(1, 1, 0xFF14120E);
			add(bg);
			label = PixelScene.renderTextBlock(size);
			label.text(text, 200);
			add(label);
			setFilled(filled);
		}

		void setFilled(boolean filled) {
			fill.visible = filled;
			bg.visible = !filled;
			label.hardlight(filled ? 0x1A1710 : (goldStyle ? 0xE8C874 : 0xB8AE9A));
		}

		float textWidth() {
			return label.width();
		}

		void setText(String text) {
			label.text(text, 200);
			layout();
		}

		@Override
		protected void layout() {
			border.x = x;
			border.y = y;
			border.size(width, height);
			fill.x = bg.x = x + 1;
			fill.y = bg.y = y + 1;
			fill.size(width - 2, height - 2);
			bg.size(width - 2, height - 2);
			label.setPos(x + (width - label.width()) / 2f, y + (height - label.height()) / 2f);
		}
	}

	/** 卡片组件：一张天赋卡，负责显示、翻转、聚焦与按钮交互。 */
	private class TalentCard extends Component {

		private final int idx;
		private final LegendTalent talent;
		private final boolean goat;
		private ColorBlock bg, artBg, border, borderGold, backTint, divider;
		private Image art;
		private PointerArea touch;
		private float artBaseSX = 1f;
		//插画可用区域：竖屏=左侧方框，横屏=整卡宽度。
		//applyFlip 每帧都会重算 art.x，必须按这个区域定位，不能在整卡上重新居中，否则插画会压住文字列。
		private float artBoxX = 0f, artBoxW = 1f;
		private float artNaturalW = 1f, artNaturalH = 1f;
		private RenderedTextBlock name, tag, desc, backQ, backLabel;
		private CardButton refreshBtn, selectBtn;
		private Chip legendChip, confirmChip;
		private boolean focused = true;
		private boolean highlighted = true;
		private float flipP = 1f;
		private boolean flipping;
		private float flipFrom = 1f, flipTo = 1f, flipT, flipDur;
		private Callback flipDone;

		TalentCard(int idx, LegendTalent t, boolean goat, float cw, float ch) {
			super();
			this.idx = idx;
			this.talent = t;
			this.goat = goat;
			this.width = cw;
			this.height = ch;
			this.artBoxW = cw;

			//先画外框，再用内嵌的深色底盖住内部，只留下 1px 边框
			border = new ColorBlock(cw, ch, 0xFF5C6675);
			add(border);
			borderGold = new ColorBlock(cw, ch, 0xFFE8C874);
			borderGold.visible = false;
			add(borderGold);
			bg = new ColorBlock(cw - 4, ch - 4, 0xFF12141A);
			add(bg);
			//插画底板：比卡片再深一点，形成预览图里的“画框”层次
			artBg = new ColorBlock(cw - 6, 1, 0xFF1B1D24);
			add(artBg);

			//整卡点击/滑动：点按选中或切换聚焦，横向拖动切换上一张/下一张
			touch = new PointerArea(0, 0, 0, 0) {
				private float downX = -1;
				@Override
				protected void onPointerDown(PointerEvent event) {
					downX = event.current.x;
				}
				@Override
				protected void onPointerUp(PointerEvent event) {
					if (downX < 0) return;
					downX = -1;
					if (introPlaying) return;
					if (flipP < 0.9f || refreshing[idx]) return;
					confirm(slots.get(idx), goatVariant[idx]);
				}
			};
			add(touch);

			if (t.hasArt()) {
				art = new Image(t.image());
				boolean whiteCorner = WHITE_CORNER_ARTS.contains(t.image());
				//裁掉原图的黑框/右下角水印，让插画占满卡片上半区；
				//白色外角风格的原图改用内缩裁切，避开四角白块。
				int aw = Math.max(8, (int) art.width());
				int ah = Math.max(8, (int) art.height());
				int left = (int) (aw * (whiteCorner ? 0.20f : 0.10f));
				int top = (int) (ah * (whiteCorner ? 0.20f : 0.08f));
				int right = (int) (aw * (whiteCorner ? 0.82f : 0.80f));
				int bottom = (int) (ah * (whiteCorner ? 0.84f : 0.85f));
				art.frame(left, top, Math.max(8, right - left), Math.max(8, bottom - top));
			} else {
				art = Icons.TALENT.get();
			}
			//记录未缩放尺寸：layout() 可能被多次调用，不能用已缩放的 art.width() 反推
			artNaturalW = Math.max(1f, art.width());
			artNaturalH = Math.max(1f, art.height());
			add(art);

			backTint = new ColorBlock(cw - 2, ch - 2, 0xFF0E0D0A);
			add(backTint);
			backQ = PixelScene.renderTextBlock(portrait ? 18 : 12);
			backQ.text("?", Math.max(8, (int) cw - 4));
			backQ.hardlight(0xE0B860);
			add(backQ);
			backLabel = PixelScene.renderTextBlock(portrait ? 5 : 4);
			backLabel.text("传奇天赋", Math.max(8, (int) cw - 4));
			backLabel.hardlight(0x9C8F76);
			add(backLabel);

			String shownTitle = LegendTalentFuncs.slotTitle(t, goat);
			String shownDesc = LegendTalentFuncs.slotDesc(t, goat);

			//名称必须保持单行：竖屏文本列很窄，长名（如「神秘人的宝藏」）换成两行会把标签和描述整体挤下去。
			//从最大字号逐级缩小，直到一行放得下；最小 5 号。
			float textColW = Math.max(8, portrait ? cardTextW(cw, ch) : cw - 6);
			RenderedTextBlock nameBlock = null;
			for (int size = portrait ? 9 : 8; size >= 5; size--) {
				RenderedTextBlock candidate = PixelScene.renderTextBlock(size);
				candidate.text(shownTitle, (int) textColW);
				if (nameBlock != null) nameBlock.destroy();
				nameBlock = candidate;
				if (candidate.nLines <= 1 || size == 5) break;
			}
			name = nameBlock;
			name.hardlight(0xF2E4B8);
			add(name);

			tag = PixelScene.renderTextBlock(portrait ? 5 : 4);
			tag.text("传奇天赋", (int) textColW);
			tag.hardlight(0x9E9686);
			add(tag);

			divider = new ColorBlock(cw - 4, 1, 0xFF3E3A32);
			add(divider);

			//描述可用高度按真实版面计算：竖屏 = 标签/分割线之下到按钮之上；横屏额外扣掉顶部插画
			float descTop = portrait
					? 5 + name.height() + 1 + tag.height() + 4
					: Math.min(ch * 0.52f, cw) + 3 + name.height() + 1 + tag.height() + 4;
			float available = (ch - (portrait ? 12 : 9) - 3) - descTop - 2;
			int descSize = portrait ? 5 : 6;
			desc = null;
			for (; descSize >= 3; descSize--) {
				RenderedTextBlock candidate = PixelScene.renderTextBlock(descSize);
				candidate.text(shownDesc, (int) textColW);
				if (candidate.height() <= available || descSize == 3) {
					desc = candidate;
					break;
				}
				candidate.destroy();
			}
			if (desc == null) {
				desc = PixelScene.renderTextBlock(3);
				desc.text(shownDesc, (int) textColW);
			}
			desc.hardlight(0xCFC9BC);
			add(desc);

			legendChip = new Chip("传奇", 4, true);
			add(legendChip);
			confirmChip = new Chip("待确认", 4, true, true);
			add(confirmChip);

			//竖屏按钮很窄，5 号「刷新 0/2」会撑出按钮框；窄按钮改用 4 号字号换两行
			int refreshSize = (portrait && textColW * 0.34f >= 22f) ? 5 : 4;
			refreshBtn = new CardButton("刷新 " + refreshCount[idx] + "/" + maxRefresh, refreshSize, false) {
				@Override
				protected void onClick() {
					refreshCard(idx);
				}
			};
			refreshBtn.setEnabled(refreshCount[idx] < maxRefresh);
			add(refreshBtn);
			refreshBtn.givePointerPriority();

			selectBtn = new CardButton("选择", portrait ? 6 : 5, true) {
				@Override
				protected void onClick() {
					if (!refreshing[idx]) confirm(slots.get(idx), goatVariant[idx]);
				}
			};
			//选择按钮：红色文字 + 关闭字形描边（需求口径：红色不加粗）
			selectBtn.setLabelStyle(0xD32F2F, false);
			add(selectBtn);
			selectBtn.givePointerPriority();

			applyFlip(1f);
		}

		@Override
		protected void layout() {
			float pad = 2;
			bg.x = x + 2;
			bg.y = y + 2;
			bg.size(width - 4, height - 4);

			border.x = x;
			border.y = y;
			border.size(width, height);
			borderGold.x = x;
			borderGold.y = y;
			borderGold.size(width, height);

			touch.x = x;
			touch.y = y;
			touch.width = width;
			touch.height = height;

			float textX, textW, textY;
			if (portrait) {
				//竖屏上下结构：短卡改为左图右文，避免插画被压成横条后两侧留黑
				float artSide = cardArtSide(width, height);
				artBoxX = x + 3;
				artBoxW = artSide;
				artBg.x = x + 3;
				artBg.y = y + (height - artSide) / 2f;
				artBg.size(artSide, artSide);
				if (art != null) {
					float sx = Math.min((artSide - pad * 2 - 2) / artNaturalW,
							(artSide - pad * 2 - 2) / artNaturalH);
					artBaseSX = sx;
					art.scale.set(sx);
					art.x = artBoxX + (artBoxW - art.width()) / 2f;
					art.y = artBg.y + (artSide - art.height()) / 2f;
				}
				textX = x + cardTextX(width, height);
				textW = cardTextW(width, height);
				textY = y + 5;
			} else {
				float artH = Math.min(height * 0.52f, width);
				artBoxX = x;
				artBoxW = width;
				artBg.x = x + 3;
				artBg.y = y + 3;
				artBg.size(width - 6, artH);
				if (art != null) {
					float sx = Math.min((width - pad * 4) / artNaturalW, (artH - 4) / artNaturalH);
					artBaseSX = sx;
					art.scale.set(sx);
					art.x = artBoxX + (artBoxW - art.width()) / 2f;
					art.y = y + 3 + (artH - art.height()) / 2f;
				}
				textX = x + pad + 1;
				textW = Math.max(8, width - pad * 2 - 2);
				textY = y + artH + 3;
			}

			backTint.x = x + 1;
			backTint.y = y + 1;
			backTint.size(width - 2, height - 2);
			backQ.setPos(x + (width - backQ.width()) / 2f, y + height * 0.34f);
			backLabel.setPos(x + (width - backLabel.width()) / 2f, y + height * 0.34f + backQ.height() + 3);

			name.maxWidth(Math.max(8, (int) textW));
			name.setPos(textX, textY);
			tag.maxWidth(Math.max(8, (int) textW));
			tag.setPos(textX, name.bottom() + 1);
			divider.x = textX;
			divider.y = tag.bottom() + 2;
			divider.size(textW, 1);
			desc.maxWidth(Math.max(8, (int) textW));
			desc.setPos(textX, divider.y + 2);
			//maxWidth 会重建字形，重建后必须重新上色，否则会回到默认绿色
			name.hardlight(0xF2E4B8);
			tag.hardlight(0x9E9686);
			desc.hardlight(0xCFC9BC);

			float chipH = 8;
			legendChip.setRect(x + 3, y + 3, 20, chipH);
			//“待确认”是压在卡片上边框上的金色实心页签
			confirmChip.setRect(x + (width - 30) / 2f, y - 4, 30, chipH + 1);

			float btnH = portrait ? 12 : 9;
			float btnY = y + height - btnH - 3;
			float btnX = portrait ? textX : x + pad + 1;
			float btnW = portrait ? textW : width - pad * 2 - 2;
			float refreshW = btnW * 0.34f;
			refreshBtn.setRect(btnX, btnY, refreshW, btnH);
			selectBtn.setRect(refreshBtn.right() + 2, btnY,
					btnX + btnW - (refreshBtn.right() + 2), btnH);

			applyFlip(flipP);
		}

		void setFocus(boolean value) {
			focused = value;
			if (art != null) {
				if (focused) art.resetColor();
				else art.hardlight(0.52f, 0.56f, 0.56f);
			}
			applyFlip(flipP);
		}

		void setHighlight(boolean value) {
			highlighted = value;
			applyFlip(flipP);
		}

		void startFlip(float from, float to, float duration, Callback done) {
			flipping = true;
			flipFrom = from;
			flipTo = to;
			flipT = 0f;
			flipDur = Math.max(0.01f, duration);
			flipDone = done;
			applyFlip(from);
		}

		void applyFlip(float p) {
			flipP = clamp(p, 0f, 1f);
			float squash = (float) Math.abs(Math.cos(Math.PI * flipP));
			boolean front = flipP >= 0.5f;

			if (art != null) {
				art.visible = front && squash > 0.06f;
				float sx = artBaseSX * Math.max(0.02f, squash);
				art.scale.x = sx;
				//按插画区域定位：竖屏固定在左侧方框内，横屏居中于整卡宽度。
				//（旧实现恒按整卡宽度居中，竖屏时插画会盖住右侧名称/描述）
				art.x = artBoxX + (artBoxW - art.width()) / 2f;
			}

			backTint.visible = !front;
			boolean backText = !front && squash > 0.22f;
			backQ.visible = backText;
			backLabel.visible = backText;
			//牌面朝前且不在翻牌中时才接收点击/滑动
			touch.active = front && squash > 0.5f;

			boolean frontText = front && squash > 0.90f;
			//竖屏上下结构三张卡全部展开显示完整信息
			name.visible = tag.visible = divider.visible = desc.visible = frontText && focused;
			legendChip.visible = frontText && focused;
			//竖屏上下结构三张卡都是候选，不再显示会重复三份的“待确认”页签
			confirmChip.visible = frontText && focused && highlighted && !WndChooseTalent.this.portrait;
			boolean showButtons = frontText && focused && !refreshing[idx];
			refreshBtn.visible = selectBtn.visible = showButtons;
			selectBtn.setPrimary(highlighted);

			borderGold.visible = highlighted && front;
			border.visible = !borderGold.visible;
			if (borderGold.visible) {
				borderGold.alpha(0.9f);
			}
		}

		@Override
		public void update() {
			super.update();
			if (flipping) {
				flipT += Math.min(Game.elapsed, 0.05f);
				float p = clamp(flipT / flipDur, 0f, 1f);
				float t = lerp(flipFrom, flipTo, p);
				applyFlip(t);
				if (p >= 1f) {
					flipping = false;
					applyFlip(flipTo);
					Callback done = flipDone;
					flipDone = null;
					if (done != null) done.call();
				}
			}
		}
	}

	private static float clamp(float v, float min, float max) {
		return v < min ? min : (v > max ? max : v);
	}

	private static float lerp(float a, float b, float p) {
		return a + (b - a) * p;
	}

	private static float easeOut(float p) {
		return 1f - (1f - p) * (1f - p) * (1f - p);
	}


	private void confirm(final LegendTalent talent, final boolean goat) {
		boolean isGoat = (talent == LegendTalent.COMBO_STRIKE) && goat;
		boolean isFeast = (talent == LegendTalent.DRINK_BLOOD_SWORD) && goat;
		String title = isGoat ? "羊刀" : (isFeast ? "饮血剑·血宴" : talent.title());
		String desc = isGoat
				? "攻击额外附带 1~3 点魔法伤害\n攻击每命中 4 次，下次攻击命中附带 2 次攻击特效"
				: LegendTalentFuncs.slotDesc( talent, goat );
		GameScene.show(new WndOptions(Icons.get(Icons.WARNING),
				title,
				"确定选择该传奇天赋？\n" + desc,
				"确定",
				"再想想") {
			@Override
			protected void onSelect(int index) {
				if (index == 0) {
					finish(talent, goat);
				}
			}
		});
	}

	/**
	 * 选择确定（唯一发放路径）。
	 * <p>三重保底：①窗口幂等锁 consumed ——同一实例只发一次；②机会合法性 isOfferOpen ——防止
	 * 同一机会被两个窗口各发一次；③Dungeon.grantLegendTalent 统一闸门 ——去重 + 每层硬上限。
	 * 授予前先置 consumed / 写消费标记，即使 onTalentChosen 抛异常也不会二次发放。
	 */
	private void finish(LegendTalent talent, boolean goat) {
		if (previewOnly){
			logLegend("preview selected: " + talent.name());
			consumed = true;
			closeAndResume();
			return;
		}
		//① 窗口幂等：本实例已收尾过 → 忽略
		if (consumed){
			logLegend("finish ignored (window already consumed): " + talent.name());
			return;
		}
		//② 机会合法性：本次机会已在别处被消费（重复弹窗/并发）→ 关闭且不再发放
		if (!isOfferOpen()){
			GLog.w("本次传奇天赋选择机会已结束，本次选择不再生效。");
			logLegend("finish rejected (offer already consumed): " + offerTag() + " " + talent.name());
			consumeAndClose();
			return;
		}
		//②.5 延迟等待：本次不获得传说天赋，只发放药水/金币并消费机会（不进入 grantLegendTalent）
		if (talent == LegendTalent.DELAY_WAIT) {
			consumed = true;
			writeConsumeMarker();
			logLegend("finish delay: " + offerTag() + " floor=" + Dungeon.depth);
			try {
				LegendTalentFuncs.applyDelayWait( Dungeon.hero );
			} finally {
				closeAndResume();
			}
			return;
		}
		//保险：该天赋已拥有（槽位异常/旧档残留）→ 拒绝，保留窗口让玩家换槽
		if (!Dungeon.canChooseLegendTalent( talent )) {
			GLog.w("你已经拥有该传奇天赋，无法重复选择。");
			logLegend("finish rejected (already owned): " + talent.name());
			return;
		}
		//③ 每层硬上限：每个选择窗都是一次独立机会（主/第二/第三/花园/水晶/福星/延迟），
		//重复发放由窗口幂等锁 + isOfferOpen 消费标记 + grantLegendTalent 去重拦截。
		//旧档/试炼补发时多个正式选择可能同层到期；若仍按"每层 1 次"会吞掉后到期的选择（漏发），
		//因此选择窗统一豁免每层上限。Dungeon.legendFloorGrantAllowed 保留给未来非选择窗发放路径。
		boolean exempt = true;
		if (!Dungeon.legendFloorGrantAllowed( exempt )){
			GLog.w("本层已获得过传奇天赋，无法再次获得。");
			logLegend("finish rejected (floor " + Dungeon.depth + " already granted): " + talent.name());
			consumeAndClose();
			return;
		}
		//统一发放闸门（幂等 + 上限复核；当前所有选择窗统一传 true 豁免每层上限）
		if (!Dungeon.grantLegendTalent( talent, exempt, offerTag() )){
			consumeAndClose();
			return;
		}
		consumed = true;
		//消费标记：选择成功与放弃共用同一口径（"关闭才消费"，详见 writeConsumeMarker 注释）
		writeConsumeMarker();
		logLegend("finish granted: " + offerTag() + " " + talent.name() + " goat=" + goat + " floor=" + Dungeon.depth);
		try {
			LegendTalentFuncs.onTalentChosen( Dungeon.hero, talent, goat );
		} finally {
			//即便状态挂钩抛异常，也保证窗口关闭 + 场景恢复（consumed 已置位，不会二次发放）
			closeAndResume();
		}
	}

	/**
	 * 写本次窗口对应的"已消费"标记。仅两条路径调用：
	 * ① 选择成功 → {@link #finish}（发完天赋后消费）；② 主动放弃 → {@link #forfeit}（按钮 + 二次确认）。
	 * <p>误触关闭（点击窗外/返回键 → {@link #dismiss}）<b>不写标记</b>：本次选择权保留，
	 * 下次进层/读档重建时按"未消费"补弹同一机会窗口，玩家可重新选择（满足"上下楼层重置后再选"）。
	 * 重复领取由两层硬保底兜住：Dungeon.grantLegendTalent 的"每层硬上限 1 次" +
	 * 各机会消费标记的合法性复核（{@link #isOfferOpen}），故"误触关闭不消费"不再有"反复进层无限选"漏洞。
	 */
	private void writeConsumeMarker(){
		if (delayExtra) {
			//延迟等待排期的一次额外选择：消费待弹计数（选中/放弃都算用掉）
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.consumeDelayPending();
		} else if (bonusSelection) {
			//奖励性额外选择：不存在"机会消费标记"（2026-11-05 反复收菜改版后，该选择可随 2500 层档位重复获得，
			//由每层收菜一次的无尽门禁与重新叠层成本天然限频）
		} else if (crystalExtra) {
			Dungeon.legendCrystalOffered = true;
			Dungeon.legendCrystalPending = false;
		} else if (gardenExtra) {
			Dungeon.legendGardenOffered = true;
		} else if (mainSelection) {
			Dungeon.legendMainSelectionDone = true;
		} else if (thirdSelection) {
			Dungeon.legendThirdOffered = true;
		} else {
			Dungeon.legendSecondOffered = true;
		}
	}

	/** 本次选择机会是否仍"未消费"（状态合法性校验：防止同一机会被两个窗口各发一次）。 */
	private boolean isOfferOpen(){
		if (delayExtra) return Dungeon.legendDelayPending > 0;
		if (bonusSelection) return true;   //奖励性额外选择：无机会标记，恒合法（幂等由窗口 consumed 锁兜底）
		if (crystalExtra) return !Dungeon.legendCrystalOffered;
		if (gardenExtra) return !Dungeon.legendGardenOffered;
		if (mainSelection) return !Dungeon.legendMainSelectionDone;
		if (thirdSelection) return !Dungeon.legendThirdOffered;
		return !Dungeon.legendSecondOffered;
	}

	/** 关闭窗口并恢复场景交互，随后按顺序补弹挂起的额外选择（花园 / 黑龙水晶 / 福星奖励 / 变形窗）。 */
	private void closeAndResume(){
		hide();
		if (previewOnly){
			//预览窗可能运行在独立 PixelScene 中，不能调用 GameScene.ready()。
			return;
		}
		GameScene.ready();
		//统一补弹链：主选择/花园/水晶/福星奖励可能同层到期，当前窗关闭后按顺序补弹
		LegendTalentFuncs.maybeShowPendingLegendSelection();
	}

	/** 消费本次机会（幂等：写一次消费标记）并关闭窗口。 */
	private void consumeAndClose(){
		if (!consumed){
			consumed = true;
			writeConsumeMarker();
		}
		closeAndResume();
	}

	/**
	 * 误触关闭（点击窗口外 / 返回键）：只关闭窗口，<b>不写消费标记</b> → 本次选择权保留，
	 * 玩家可继续游玩；下次通过上下楼层 / 读档重建时按"未消费"补弹同一机会窗口继续选择。
	 * 与「放弃选择」按钮（主动放弃 → {@link #forfeit}，写标记）严格区分。
	 */
	private void dismiss(){
		if (previewOnly){
			consumed = true;
			closeAndResume();
			return;
		}
		if (!consumed){
			logLegend("dismiss not consumed (choice preserved): " + offerTag() + " floor=" + Dungeon.depth);
		}
		final boolean rebonus = bonusSelection && !consumed;
		//奖励性额外选择（福星 2500 层）：误触关闭不消费 → 重新进入统一队列，
		//由补弹链在当前窗/其它待弹窗关闭后重新弹出（避免直接叠窗）。
		//必须先计数再 closeAndResume：后者会立即触发补弹链。
		if (rebonus){
			Dungeon.legendBonusPending++;
		}
		closeAndResume();
	}

	/** 主动放弃需二次确认（防误触丢失不可逆的选择权）。 */
	private void confirmForfeit(){
		GameScene.show(new WndOptions(Icons.get(Icons.WARNING),
				"放弃选择",
				"确定放弃本次传奇天赋选择吗？\n放弃后本层将不再提示。",
				"确定放弃",
				"再想想") {
			@Override
			protected void onSelect(int index) {
				if (index == 0) {
					forfeit();
				}
			}
		});
	}

	/**
	 * 主动放弃选择权（写对应消费标记；花园=legendGardenOffered；主选择=legendMainSelectionDone；
	 * 第 7/16 层=legendSecondOffered/legendThirdOffered），恢复交互并补弹挂起窗。
	 * <p>2026-10-13 审计（沿用）：放弃<b>不写 legendTalentChosen</b>——它表示"本局获得过传说天赋"，
	 * 是成就「大道至简」（从未获得任何传说天赋通关）的判据；只有"选择成功"
	 * （Dungeon.grantLegendTalent → chooseLegendTalent）才应置位。
	 * 此前放弃也置位会让"全程放弃"的玩家拿不到该成就（误判为获得过）。
	 */
	private void forfeit() {
		if (consumed){
			closeAndResume();
			return;
		}
		logLegend("forfeit (choice permanently given up): " + offerTag() + " floor=" + Dungeon.depth);
		consumeAndClose();
	}

	/**
	 * 误触关闭入口：点击窗口外（{@code Window} 的 blocker）与返回键都会走本方法。
	 * 这里刻意<b>不走</b> {@link #forfeit}——只关闭、不消费，保住玩家的选择权；
	 * 防"反复进层无限选"由每层硬上限（Dungeon.grantLegendTalent）+ 机会消费标记复核
	 * （{@link #isOfferOpen}）兜底。
	 */
	@Override
	public void update() {
		super.update();
		float dt = Math.min(Game.elapsed, 0.05f);
		if (introPlaying) {
			introT += dt;
			updateIntro();
		}
	}

	@Override
	public void onBackPressed() {
		//动画播放中：先跳过动画，不误关选择窗；动画结束后再按返回键才是“暂时关闭”
		if (introPlaying) {
			finishIntro();
			return;
		}
		dismiss();
	}
}
