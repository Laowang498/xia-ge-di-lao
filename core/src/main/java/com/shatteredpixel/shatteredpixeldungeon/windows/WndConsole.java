/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 内置调试控制台（剑术大师开发配套）：
 * - 呼出方式：游戏内主界面右上"深度/层数"显示连续点击 5 次（5 秒内）
 * - UI：背包式网格（仿 WndBag），每个格子 = 一个功能（图标 + 短标签，长按查看功能说明，桌面端悬停显示全名）
 * - 指令：刷专精道具（天狗面具）/ 刷护甲技能道具（国王王冠）/ 升 1 级 / 指定时长无敌 /
 *         传送到指定楼层（1~31，含最终之地） / 解锁全部图鉴（复用图鉴彩蛋逻辑） /
 *         获得传说天赋（输入编码/名称，经 Dungeon.grantLegendTalent 统一闸门发放，豁免每层上限）
 * - 仅游戏内可用；指令执行后 GLog 提示
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ConsoleRegen;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DebugMobCodeBook;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormState;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobKind;
import com.shatteredpixel.shatteredpixeldungeon.items.DebugItemCodeBook;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.TengusMask;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.shatteredpixel.shatteredpixeldungeon.journal.Journal;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.WarSideLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class WndConsole extends Window {

	//背包式网格布局参数（仿 WndBag：5 列图标格，每格 = 一个控制台功能）
	private static final int WIDTH = 148;
	private static final int COLS = 5;
	private static final int SLOT_SIZE = 28;
	private static final int SLOT_MARGIN = 2;
	private static final int LABEL_H = 10;
	private static final int ROW_GAP = 2;

	//格子底色（与 InventorySlot 背包格一致的暗底）
	private static final int SLOT_BG_COLOR = 0x9953564D;

	//网格排布游标（addGridCell 使用）
	private int gridCol;
	private float gridY;

	//传送允许的层数范围（主分支）；27~31 = 最终之地
	private static final int MIN_DEPTH = 1;
	private static final int MAX_DEPTH = 31;

	public WndConsole() {
		super();

		float pos = 2;

		RenderedTextBlock title = PixelScene.renderTextBlock("调试控制台", 9);
		title.hardlight(TITLE_COLOR);
		title.setPos((WIDTH - title.width()) / 2f, pos);
		add(title);
		pos = title.bottom() + 4;

		//背包式网格：每个格子 = 一个功能，图标 + 底部短标签（点击执行；长按/桌面悬停查看说明）
		gridY = pos;
		gridCol = 0;

		//第 1 行：角色/物品类
		addGridCell(new ItemSprite(ItemSpriteSheet.MASK), "面具", "刷天狗面具(专精)", () -> giveItem(new TengusMask()));
		addGridCell(new ItemSprite(ItemSpriteSheet.CROWN), "王冠", "刷国王王冠(技能)", () -> giveItem(new KingsCrown()));
		addGridCell(Icons.get(Icons.PLUS), "升级", "提升 1 级", WndConsole::levelUp);
		addGridCell(Icons.get(Icons.WELL_HEALTH), "血量", "恢复指定血量", () -> {hide(); promptHeal();});
		addGridCell(Icons.get(Icons.BUFFS), "无敌", "输入回合数，获得无敌效果", () -> {hide(); promptInvulnerability();});
		addGridCell(Icons.get(Icons.BACKPACK), "物品", "刷指定物品", () -> {hide(); promptSpawn();});
		//第 2 行：地图/世界类
		addGridCell(Icons.get(Icons.STAIRS), "传送", "传送到指定楼层", () -> {hide(); promptTeleport();});
		addGridCell(Icons.get(Icons.COMPASS), "支线", "传送到支线副本", () -> {hide(); promptWarSideTeleport();});
		addGridCell(Icons.get(Icons.MAGNIFY), "视野", "切换全图真实视野（黑雾+薄雾全部清除）", WndConsole::revealMap);
		addGridCell(Icons.get(Icons.CATALOG), "图鉴", "解锁全部图鉴", WndConsole::unlockCatalog);
		addGridCell(Icons.get(Icons.SKULL), "精英", "生成精英怪", () -> {hide(); promptSpawnMob();});
		//第 3 行：召唤/形态类
		addGridCell(new ItemSprite(ItemSpriteSheet.HONEYPOT), "宠物", "刷宠物", () -> {hide(); promptSpawnPet();});
		addGridCell(Icons.get(Icons.SHUFFLE), "变身", "变身成指定怪物（怪物挑战）", () -> {hide(); promptMorph();});
		addGridCell(Icons.get(Icons.TALENT), "天赋", "获得传说天赋（滚动列表，点击发放，长按查看说明）", () -> {hide(); GameScene.show(new WndLegendTalentList());});

		//第 4 行（仅调试版 2026-11-11）：调试专属功能，正常版不出现
		if (com.shatteredpixel.shatteredpixeldungeon.DebugFlags.ACTIVE) {
			addGridCell(Icons.get(Icons.EXIT), "跳转", "调试界面跳转（主标题/存档/宝可梦/排行/图鉴/营地及NPC/花园/队伍面板）", () -> {hide(); GameScene.show(new WndDebugJump());});
		}

		//补齐最后一行的网格高度（14 格 = 3 行；调试版 15 格 = 第 4 行 1 格）
		if (gridCol > 0) {
			gridY += SLOT_SIZE + LABEL_H + ROW_GAP;
		}

		resize(WIDTH, (int) gridY);
	}

	/** 向网格添加一个功能格（28×28 图标格 + 底部短标签）；超过列数自动换行 */
	private void addGridCell(Image icon, String label, String desc, Runnable action) {
		float x = gridCol * (SLOT_SIZE + SLOT_MARGIN);

		FuncSlot slot = new FuncSlot(icon, label, desc, action);
		slot.setRect(x, gridY, SLOT_SIZE, SLOT_SIZE);
		add(slot);

		RenderedTextBlock txt = PixelScene.renderTextBlock(label, 7);
		txt.maxWidth(SLOT_SIZE);
		txt.setPos(x + (SLOT_SIZE - txt.width()) / 2f, gridY + SLOT_SIZE + 1);
		add(txt);

		gridCol++;
		if (gridCol >= COLS) {
			gridCol = 0;
			gridY += SLOT_SIZE + LABEL_H + ROW_GAP;
		}
	}

	/** 控制台功能格：背包格样式（暗底 + 居中图标），点击执行功能，长按查看功能说明（桌面端悬停显示全名） */
	private static class FuncSlot extends com.shatteredpixel.shatteredpixeldungeon.ui.Button {

		private final ColorBlock bg;
		private final Image icon;
		private final Runnable action;
		private final String label;
		private final String desc;

		FuncSlot(Image icon, String label, String desc, Runnable action) {
			super();
			this.bg = new ColorBlock(1, 1, SLOT_BG_COLOR);
			add(bg);
			this.icon = icon;
			add(icon);
			this.label = label;
			this.desc = desc;
			this.action = action;
		}

		@Override
		protected void layout() {
			super.layout();
			bg.x = x;
			bg.y = y;
			bg.size(width, height);
			icon.x = x + (width - icon.width()) / 2f;
			icon.y = y + (height - icon.height()) / 2f;
			PixelScene.align(icon);
		}

		@Override
		protected void onPointerDown() {
			icon.brightness(1.5f);
		}

		@Override
		protected void onPointerUp() {
			icon.brightness(1f);
		}

		@Override
		protected void onClick() {
			//检测口（仅调试版输出）：记录每次控制台指令执行
			com.shatteredpixel.shatteredpixeldungeon.DebugLog.anchor("console_action", label);
			action.run();
		}

		@Override
		protected boolean onLongClick() {
			//长按 = 查看功能说明（WndMobSkills / WndTaekwondoSkills 同款信息窗交互）
			GameScene.show(new WndTitledMessage(new Image(icon),
					label + "（控制台功能）",
					desc + "\n\n点击该格子将立即执行此功能。"));
			return true;
		}

		@Override
		protected String hoverText() {
			return desc;
		}
	}

	/** 指令 1/2：道具直接入背包，背包满则掉落地面（避免丢失） */
	private static void giveItem(Item item) {
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || Dungeon.level == null) return;
		if (item.collect(hero.belongings.backpack)) {
			GLog.p("控制台：获得 " + item.name() + "。");
			Item.updateQuickslot();
		} else {
			Dungeon.level.drop(item, hero.pos);
			GLog.w("控制台：背包已满，" + item.name() + " 掉落在脚下。");
		}
	}

	/** 指令 6：弹窗输入血量点数进行恢复 */
	private static void promptHeal() {
		GameScene.show(new WndTextInput("恢复指定血量",
				"输入「血量值 回合数」，血量分回合恢复；只填血量值则立即恢复。如：\"200\"、\"200 10\"。",
				"", 12, false,
				"恢复", "取消") {
			@Override
			public void onSelect(boolean positive, String text) {
				if (positive && text != null) {
					try {
						String[] parts = text.trim().split("[\\s,，]+");
						int amount = Integer.parseInt(parts[0]);
						int turns = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
						restoreHp(amount, turns);
					} catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
						GLog.w("控制台：无效的血量数值。");
					}
				}
			}
		});
	}

	/** 指令 6：恢复血量（精确注入，绕过重伤等减少治疗的过滤）；turns>0 时按回合持续恢复 */
	private static void restoreHp(int amount, int turns) {
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive()) return;
		if (amount <= 0 || turns < 0) {
			GLog.w("控制台：恢复量需为正数。");
			return;
		}
		if (hero.HP >= hero.HT) {
			GLog.w("控制台：生命值已满，无需恢复。");
			return;
		}
		if (turns > 0) {
			//总量平分到 turns 回合，向上取整；每回合实际恢复受生命上限截断
			int perTurn = (amount + turns - 1) / turns;
			Buff.affect(hero, ConsoleRegen.class).set(perTurn, turns);
			GLog.p("控制台：" + amount + " 点血量将在 " + turns + " 回合内恢复（每回合 " + perTurn + " 点）。");
			return;
		}
		int before = hero.HP;
		hero.HP = Math.min(hero.HT, hero.HP + amount);
		GLog.p("控制台：恢复 " + (hero.HP - before) + " 点血量，当前生命 " + hero.HP + "/" + hero.HT + "。");
	}

	/** 控制台：输入回合数，给玩家附加指定时长的无敌 BUFF。 */
	private static void promptInvulnerability() {
		GameScene.show(new WndTextInput("获得无敌",
				"输入无敌持续回合数（例如 10）：",
				"10", 8, false,
				"获得", "取消") {
			@Override
			public void onSelect(boolean positive, String text) {
				if (positive && text != null) {
					try {
						grantInvulnerability(Float.parseFloat(text.trim()));
					} catch (NumberFormatException e) {
						GLog.w("控制台：无效的无敌时间。");
					}
				}
			}
		});
	}

	private static void grantInvulnerability(float duration) {
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive()) return;
		if (Float.isNaN(duration) || Float.isInfinite(duration) || duration <= 0f) {
			GLog.w("控制台：无敌时间必须为正数。");
			return;
		}
		Buff.prolong(hero, Invulnerability.class, duration);
		GLog.p("控制台：玩家获得 " + duration + " 回合无敌。");
	}

	/** 指令 7：弹窗输入物品编码（+可选数量）进行刷出 */
	private static void promptSpawn() {
		GameScene.show(new WndTextInput("刷指定物品",
				"输入物品编码，可附带数量（空格或逗号分隔）；用分号可一次刷多组，如：\n"
						+ "\"42\"、\"42 5\"、\"42 5;30 2;10\"（刷 5 个 42 号 + 2 个 30 号 + 1 个 10 号）。\n"
						+ "常规编码 1~" + DebugItemCodeBook.size() + "；特殊编码 11451 = 调试棒（伤害9999）。\n"
						+ "详见《调试物品编码表》。",
				"", 150, false,
				"刷出", "取消") {
			@Override
			public void onSelect(boolean positive, String text) {
				if (positive && text != null) {
					spawnByCode(text.trim());
				}
			}
		});
	}

	/** 指令 7：按编码（+可选数量）刷出物品；分号分隔可一次刷多组；背包满则掉落地面 */
	private static void spawnByCode(String input) {
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || Dungeon.level == null || input.isEmpty()) return;

		// 多组：分号分隔（兼容回车换行），每组 "编码 [数量]"
		String[] groups = input.split("[;\\n\\r]+");
		int spawned = 0, failed = 0;
		StringBuilder spawnedNames = new StringBuilder();
		StringBuilder failures = new StringBuilder();

		for (String raw : groups) {
			String g = raw.trim();
			if (g.isEmpty()) continue;

			int code;
			int qty = 1;
			try {
				String[] parts = g.split("[,，\\s]+");
				code = Integer.parseInt(parts[0].trim());
				if (parts.length >= 2 && !parts[1].trim().isEmpty()) {
					qty = Integer.parseInt(parts[1].trim());
				}
			} catch (NumberFormatException e) {
				failed++;
				appendFmt(failures, "「" + g + "」");
				continue;
			}
			if (qty < 1) qty = 1;

			Item first = DebugItemCodeBook.create(code);
			if (first == null) {
				failed++;
				appendFmt(failures, code + "号(" + DebugItemCodeBook.className(code) + ")");
				continue;
			}
			first.identify();
			//词条挑战：控制台刷出的装备也掷词条（force：无视挑战开关）
			//调试棒除外：保持固定9999伤害，避免词条干扰调试。
			if (!(first instanceof com.shatteredpixel.shatteredpixeldungeon.items.debug.DebugStick)) {
				com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller.tryAffix(first, true);
			}
			String disp = first.name();
			if (qty > 1 && first.stackable) {
				first.quantity(qty);
				placeItem(first);
				spawned += qty;
				appendFmt(spawnedNames, disp + "×" + qty);
			} else {
				for (int i = 0; i < qty; i++) {
					Item it = (i == 0) ? first : DebugItemCodeBook.create(code);
					if (it == null) continue;
					it.identify();
					//词条挑战：控制台刷出的装备也掷词条（force：无视挑战开关）
					//调试棒除外：保持固定9999伤害，避免词条干扰调试。
					if (!(it instanceof com.shatteredpixel.shatteredpixeldungeon.items.debug.DebugStick)) {
						com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller.tryAffix(it, true);
					}
					placeItem(it);
					spawned++;
				}
				if (qty > 1) appendFmt(spawnedNames, disp + "×" + qty);
				else appendFmt(spawnedNames, disp);
			}
		}

		StringBuilder msg = new StringBuilder("控制台：刷出 ").append(spawned).append(" 件");
		if (spawnedNames.length() > 0) msg.append("（").append(spawnedNames).append("）");
		if (failed > 0) msg.append("；失败 ").append(failed).append(" 项（").append(failures).append("）");
		msg.append("。");
		if (failed > 0) {
			GLog.w(msg.toString());
		} else if (spawned > 0) {
			GLog.p(msg.toString());
		}
	}

	private static void appendFmt(StringBuilder sb, String s) {
		if (sb.length() > 0) sb.append("、");
		sb.append(s);
	}

	/** 道具直接入背包，背包满则掉落地面（不提示，由调用方统一汇总） */
	private static void placeItem(Item item) {
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || Dungeon.level == null) return;
		if (item.collect(hero.belongings.backpack)) {
			Item.updateQuickslot();
		} else {
			Dungeon.level.drop(item, hero.pos);
		}
	}

	/** 指令 8：切换全图真实视野。
	 *  仅把 visited/mapped 置真只会清掉黑雾，薄雾（VISITED/MAPPED 色块）仍会保留一回合；
	 *  这里用 Level.revealAll 让英雄 FOV 恒为全图（FogOfWar 对 visible 格使用全透明），
	 *  黑雾与薄雾才会同时消失；再点一次恢复普通视野。 */
	private static void revealMap() {
		if (Dungeon.level == null || Dungeon.hero == null) return;
		Level level = Dungeon.level;
		level.revealAll = !level.revealAll;
		if (level.revealAll) {
			for (int pos = 0; pos < level.length(); pos++) {
				level.visited[pos] = true;
				level.mapped[pos] = true;
				if (level.discoverable != null && pos < level.discoverable.length) {
					level.discoverable[pos] = true;
				}
				level.heroFOV[pos] = true;
			}
			GLog.p("控制台：全图真实视野已开启（黑雾与薄雾全部清除）。");
		} else {
			// 立即重算一次普通 FOV，避免关闭后仍残留全亮
			level.updateFieldOfView(Dungeon.hero, level.heroFOV);
			GLog.p("控制台：已恢复普通视野（探索过的地图保留薄雾）。");
		}
		GameScene.updateFog();
	}

	/** 指令 9：弹窗输入精英怪编码 */
	private static void promptSpawnMob() {
		GameScene.show(new WndTextInput("生成精英怪",
				"输入精英怪编码，编码见《调试精英怪编码表》。范围 1~" + DebugMobCodeBook.size() + "。",
				"", 4, false,
				"生成", "取消") {
			@Override
			public void onSelect(boolean positive, String text) {
				if (positive && text != null) {
					try {
						spawnMobByCode(Integer.parseInt(text.trim()));
					} catch (NumberFormatException e) {
						GLog.w("控制台：无效的精英怪编码。");
					}
				}
			}
		});
	}

	/** 指令 9：按编码在玩家附近生成 1 只精英怪 */
	private static void spawnMobByCode(int code) {
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || Dungeon.level == null) return;
		if (!DebugMobCodeBook.valid(code)) {
			GLog.w("控制台：编码 " + code + " 无效，有效范围 1~" + DebugMobCodeBook.size() + "。");
			return;
		}
		Mob mob = DebugMobCodeBook.create(code);
		if (mob == null) {
			GLog.w("控制台：编码 " + code + "（" + DebugMobCodeBook.name(code) + "）无法生成。");
			return;
		}
		int cell = findFreeCellNear(hero.pos, mob);
		if (cell == -1) {
			GLog.w("控制台：玩家附近找不到可以生成精英怪的空位。");
			return;
		}
		//拟态怪（编码 46）：按真实设定随机伪装，且**完全可见**。
		//草丛 = 该格地形补成高草（踩上去触发显型）；物品 = 该格落一件伪装物品（外观/拾取与真物品一致）。
		//注意：不能走下方通用流程——那会把怪直接摆成“显型态”，失去伪装设定。
		if (mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MimicDoppel) {
			boolean ok = com.shatteredpixel.shatteredpixeldungeon.mimic.MimicDoppelSpawner.consoleSpawn(cell);
			com.watabou.utils.DeviceCompat.log("MimicDoppel",
					"console 拟态怪 consoleSpawn ok=" + ok + " cell=" + cell);
			if (ok) {
				GLog.p("控制台：已生成拟态怪（随机伪装，完全可见；草丛形态走上去触发，物品形态可直接拾取）。");
			} else {
				GLog.w("控制台：拟态怪生成失败。");
			}
			return;
		}

		mob.pos = cell;
		mob.state = mob.WANDERING;
		Dungeon.level.occupyCell(mob);
		GameScene.add(mob);
		GLog.p("控制台：已生成精英怪【" + DebugMobCodeBook.name(code) + "】（编码 " + code + "）。");
	}

	/** 指令 10：弹窗输入宠物编码（1 = 宠物史莱姆；2 = 宠物食人花；3 = 宠物大嘴食人花；4 = 咕璐璐） */
	private static void promptSpawnPet() {
		GameScene.show(new WndTextInput("刷宠物",
				"输入宠物编码（1 = 宠物史莱姆；2 = 宠物食人花；3 = 宠物大嘴食人花；4 = 咕璐璐）。",
				"", 4, false,
				"生成", "取消") {
			@Override
			public void onSelect(boolean positive, String text) {
				if (positive && text != null) {
					try {
						spawnPetByCode(Integer.parseInt(text.trim()));
					} catch (NumberFormatException e) {
						GLog.w("控制台：无效的宠物编码。");
					}
				}
			}
		});
	}

	/** 指令 10：按编码在玩家附近生成 1 只宠物（1=宠物史莱姆；2=宠物食人花；3=宠物大嘴食人花；4=咕璐璐） */
	private static void spawnPetByCode(int code) {
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || Dungeon.level == null) return;
		if (code != 1 && code != 2 && code != 3 && code != 4) {
			GLog.w("控制台：编码 " + code + " 无效，目前仅 1 = 宠物史莱姆；2 = 宠物食人花；3 = 宠物大嘴食人花；4 = 咕璐璐。");
			return;
		}
		if (code == 4) {
			if (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetGululu.existsAnywhere()) {
				GLog.w("控制台：已有一只咕璐璐，不能重复生成。");
				return;
			}
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetGululu pet =
					new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetGululu();
			int cell = findFreeCellNear(hero.pos, pet);
			if (cell == -1) { GLog.w("控制台：玩家附近找不到可以生成宠物的空位。"); return; }
			pet.pos = cell;
			pet.release();
			GameScene.add(pet);
			Dungeon.level.occupyCell(pet);
			GLog.p("控制台：已生成宠物【咕璐璐】（编码 4）。");
			return;
		}
		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetPiranhaPlant plantPet = null;
		String name;
		switch (code) {
			case 1: {
				PetSlime pet = new PetSlime();
				int cell = findFreeCellNear(hero.pos, pet);
				if (cell == -1) {
					GLog.w("控制台：玩家附近找不到可以生成宠物的空位。");
					return;
				}
				pet.pos = cell;
				GameScene.add(pet);
				Dungeon.level.occupyCell(pet);
				//保底登记：调试刷出的宠物同样登记到记忆buff，避免被清场代码静默抹除后无法还原
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetSlime.markOwned(pet);
				GLog.p("控制台：已生成宠物【宠物史莱姆】（编码 1）。");
				return;
			}
			case 2:
				plantPet = new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetPiranhaPlant();
				name = "宠物食人花";
				break;
			default:
				plantPet = new com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetBigMouthPlant();
				name = "宠物大嘴食人花";
				break;
		}
		int cell = findFreeCellNear(hero.pos, plantPet);
		if (cell == -1) {
			GLog.w("控制台：玩家附近找不到可以生成宠物的空位。");
			return;
		}
		plantPet.pos = cell;
		GameScene.add(plantPet);
		Dungeon.level.occupyCell(plantPet);
		//保底登记：同样登记到记忆buff，避免被清场代码静默抹除后无法还原
		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetPiranhaPlant.markOwned(plantPet);
		GLog.p("控制台：已生成宠物【" + name + "】（编码 " + code + "）。");
	}

	/** 指令 11：变怪物挑战——弹窗输入怪物编号/名字 */
	private static void promptMorph() {
		GameScene.show(new WndTextInput("变身成指定怪物",
				"仅在「变怪物挑战」下可用。\n"
						+ "输入形态编号（按形态表顺序 1~" + MobKind.values().length + "）、中文形态名或英文枚举名。\n"
						+ "例：\"1\"、\"僵尸\"、\"FROST_SLIME\"。",
				"", 40, false,
				"变身", "取消") {
			@Override
			public void onSelect(boolean positive, String text) {
				if (positive && text != null) {
					morphTo(text.trim());
				}
			}
		});
	}

	/** 指令 11：解析名字/编号并变身（仅变怪物挑战激活时可用） */
	private static void morphTo(String input) {
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive()) return;
		if (!MobForm.isActive()) {
			GLog.w("控制台：当前不是「变怪物挑战」，无法变身。");
			return;
		}
		if (input == null || input.isEmpty()) return;

		MobKind kind = resolveMobKind(input);
		if (kind == null) {
			GLog.w("控制台：未找到怪物「" + input + "」（可输入编号 1~" + MobKind.values().length
					+ " / 中文形态名 / 英文枚举名）。");
			return;
		}
		//避免与第1层「初始选择窗」冲突：先标记初始档为已触发
		MobFormState st = MobForm.state(hero);
		if (st != null) {
			st.triggeredInitial = true;
		}
		MobForm.transformTo(hero, kind);
		GLog.p("控制台：已变身为【" + kind.cnName + "】。");
	}

	/** 编号 / 中文形态名 / 英文枚举名 → MobKind（均不匹配返回 null） */
	private static MobKind resolveMobKind(String input) {
		MobKind[] all = MobKind.values();
		//① 纯数字：按形态表顺序 1..N
		try {
			int code = Integer.parseInt(input.trim());
			if (code >= 1 && code <= all.length) {
				return all[code - 1];
			}
		} catch (NumberFormatException ignored) {
		}
		//② 中文形态名精确匹配
		for (MobKind k : all) {
			if (k.cnName.equals(input)) {
				return k;
			}
		}
		//③ 英文枚举名（忽略大小写）
		for (MobKind k : all) {
			if (k.name().equalsIgnoreCase(input)) {
				return k;
			}
		}
		return null;
	}

	/** 指令 12：获得传说天赋——已迁移至 WndLegendTalentList 滚动列表窗
	 * （点击行确认发放，长按行查看说明；编码与《调试传说天赋编码表》一致）。 */

	/** 在玩家附近(曼哈顿距离1~8环)找一个可行走且未被占用的格子；大体积怪避开窄格 */
	private static int findFreeCellNear(int center, Mob mob) {
		Level level = Dungeon.level;
		final int W = level.width();
		int cx = center % W, cy = center / W;
		boolean large = Char.hasProp(mob, Char.Property.LARGE);
		for (int d = 1; d <= 8; d++) {
			ArrayList<Integer> cands = new ArrayList<>();
			for (int dx = -d; dx <= d; dx++) {
				for (int dy = -d; dy <= d; dy++) {
					if (Math.abs(dx) + Math.abs(dy) != d) continue;
					int x = cx + dx, y = cy + dy;
					if (x < 0 || y < 0 || x >= W) continue;
					int cell = x + y * W;
					if (cell >= level.length()) continue;
					if (!level.passable[cell]) continue;
					if (large && !level.openSpace[cell]) continue;
					if (Actor.findChar(cell) != null) continue;
					cands.add(cell);
				}
			}
			if (!cands.isEmpty()) return cands.get(Random.Int(cands.size()));
		}
		return -1;
	}

	/** 指令 3：提升 1 级（一次给足升级所需经验） */
	private static void levelUp() {
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive()) return;
		int need = hero.maxExp() + 1 - hero.exp;
		hero.earnExp(need, WndConsole.class);
		GLog.p("控制台：经验注入，当前等级 " + hero.lvl + "。");
	}

	/** 指令 4：弹窗输入层数并传送（安全走 interlevel RETURN 流程） */
	private static void promptTeleport() {
		GameScene.show(new WndTextInput("传送到指定楼层",
				"输入目标层数（" + MIN_DEPTH + "~" + MAX_DEPTH + "，主分支；27~31 = 最终之地）：",
				Integer.toString(Dungeon.depth), 2, false,
				"传送", "取消") {
			@Override
			public void onSelect(boolean positive, String text) {
				if (positive && text != null) {
					try {
						teleportTo(Integer.parseInt(text.trim()));
					} catch (NumberFormatException e) {
						GLog.w("控制台：无效的层数。");
					}
				}
			}
		});
	}

	private static void teleportTo(int depth) {
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || Dungeon.level == null) return;
		if (depth < MIN_DEPTH || depth > MAX_DEPTH) {
			GLog.w("控制台：层数需在 " + MIN_DEPTH + "~" + MAX_DEPTH + " 之间。");
			return;
		}
		if (!Dungeon.interfloorTeleportAllowed()) {
			GLog.w("控制台：当前无法传送（锁定楼层或特殊区域）。");
			return;
		}
		//最终之地：传送前先把古神/坍塌进度补齐（仅在英雄正身处第 25 层时有效）
		if (depth >= 27){
			prepareFinaleProgress();
		}
		GLog.p("控制台：传送到第 " + depth + " 层。");
		Level.beforeTransition();
		InterlevelScene.mode = InterlevelScene.Mode.RETURN;
		InterlevelScene.returnDepth = depth;
		InterlevelScene.returnBranch = 0;
		InterlevelScene.returnPos = -1;
		Game.switchScene(InterlevelScene.class);
	}

	/** 传送最终之地前的进度补齐：把当前古神层（第 25 层）直接推到「已坍塌」，避免流程缺失。 */
	private static void prepareFinaleProgress() {
		if (Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel){
			((com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel) Dungeon.level).consoleCompleteFinale();
			GLog.i("控制台：已将古神层补至「古神已击败 + 中央坍塌」进度。");
		}
	}

	/** 指令 4b：弹窗输入支线关卡号并传送（1~4=普通关，第5关=Boss关） */
	private static void promptWarSideTeleport() {
		final int maxStage = WarSideLevel.LAST_STAGE + 1;
		GameScene.show(new WndTextInput("传送到支线副本",
				"输入支线关卡号：1~" + WarSideLevel.LAST_STAGE + " = 战火支线第1~" + WarSideLevel.LAST_STAGE + "关，"
						+ maxStage + " = 支线BOSS关。",
				"1", 2, false,
				"传送", "取消") {
			@Override
			public void onSelect(boolean positive, String text) {
				if (positive && text != null) {
					try {
						teleportToWarSide(Integer.parseInt(text.trim()));
					} catch (NumberFormatException e) {
						GLog.w("控制台：无效的关卡号。");
					}
				}
			}
		});
	}

	/** 指令 4b：传送到战火支线副本（1~4=普通关，第5关=Boss关）；走 interlevel RETURN 流程 */
	private static void teleportToWarSide(int stage) {
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || Dungeon.level == null) return;
		final int maxStage = WarSideLevel.LAST_STAGE + 1;
		if (stage < 1 || stage > maxStage) {
			GLog.w("控制台：支线关卡号需在 1~" + maxStage + " 之间。");
			return;
		}
		if (!Dungeon.interfloorTeleportAllowed()) {
			GLog.w("控制台：当前无法传送（锁定楼层或特殊区域）。");
			return;
		}

		//普通关 1~4 → (等效层, branch 3~6)；第5关Boss → (Boss层, branch 7)；全部读常量，不硬编码
		int depth, branch;
		String tip;
		if (stage <= WarSideLevel.LAST_STAGE) {
			depth = WarSideLevel.EFFECTIVE_DEPTH;
			branch = WarSideLevel.BRANCH + stage - 1;
			tip = "控制台：传送到战火支线第 " + stage + " 关。";
		} else {
			depth = WarSideLevel.BOSS_DEPTH;
			branch = WarSideLevel.BOSS_BRANCH;
			tip = "控制台：传送到战火支线BOSS关。";
		}
		GLog.p(tip);
		Level.beforeTransition();
		InterlevelScene.mode = InterlevelScene.Mode.RETURN;
		InterlevelScene.returnDepth = depth;
		InterlevelScene.returnBranch = branch;
		InterlevelScene.returnPos = -1;
		Game.switchScene(InterlevelScene.class);
	}

	/** 指令 5：解锁全部图鉴与文献（同图鉴界面连点 10 次彩蛋） */
	private static void unlockCatalog() {
		Catalog.unlockAll();
		Bestiary.unlockAll();
		for (Document doc : Document.values()) {
			if (doc.isLoreDoc()) {
				for (String page : doc.pageNames()) {
					doc.findPage(page);
				}
			}
		}
		Journal.saveGlobal();
		GLog.p("控制台：已解锁全部物品图鉴、单位图鉴与背景文献。");
	}
}
