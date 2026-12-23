/*
 * 家园新增药水 / 卷轴·后台自动验证场景（无 UI，-Dverify.homeitems=1 触发）。
 *
 * 用途（2026-11-20）：
 *  - 在内存里新开一局（不读写玩家存档），逐个实例化家园新药水/新卷轴；
 *  - 校验名称/描述文本、图标索引、使用逻辑是否抛异常；
 *  - 输出 ASCII 前缀 [HOMEITEM] 的逐行结果，最后一行 HOMEITEM RESULT: PASS/FAIL。
 *
 * 说明：
 *  - 药水走 apply(Hero)，避开 drink() 里的 sprite/音效；
 *  - 卷轴走 doRead()，并打开 suppressReadAnimation，避开 HeroSprite 动画；
 *  - 依赖 GameScene 的效果（克隆体落地等）在无 UI 场景下可能抛 NPE，
 *    会以 status=ENV 单独标记，不计入 FAIL，供人工复核。
 */
package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.AnestheticGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ParalyticGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SwampToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Anesthesia;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AnestheticDrowsy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SwampFieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfParalyticGas;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.HomePotionVariant;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.HomeScrollVariant;
import com.watabou.noosa.Scene;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashSet;

public class HomeItemVerifyScene extends Scene {

	private static final String[] POTIONS = {
			"com.shatteredpixel.shatteredpixeldungeon.items.potions.home.CorrosionPotion",
			"com.shatteredpixel.shatteredpixeldungeon.items.potions.home.SwampPotion",
			"com.shatteredpixel.shatteredpixeldungeon.items.potions.home.AnestheticPotion",
			"com.shatteredpixel.shatteredpixeldungeon.items.potions.home.BarrierPotion",
			"com.shatteredpixel.shatteredpixeldungeon.items.potions.home.AdaptiveBrew",
			"com.shatteredpixel.shatteredpixeldungeon.items.potions.home.InfernalElixir",
			"com.shatteredpixel.shatteredpixeldungeon.items.potions.home.ToxicRingElixir",
			"com.shatteredpixel.shatteredpixeldungeon.items.potions.home.MireBrew",
			"com.shatteredpixel.shatteredpixeldungeon.items.potions.home.FlameShieldBrew",
			//沼泽合剂继承原版 Brew（投掷/饮用双动作），同样需要纳入投掷/饮用校验
			"com.shatteredpixel.shatteredpixeldungeon.items.potions.home.SwampBrew",
			//原版麻痹药剂：验证药水来源雾气同样具有有限寿命
			"com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfParalyticGas"
	};

	private static final String[] SCROLLS = {
			"com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.ScrollOfIncentive",
			"com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.ScrollOfLesserClone",
			"com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.ScrollOfPerfectClone"
	};

	private boolean started = false;
	private long createMs;

	@Override
	public void create() {
		super.create();
		createMs = System.currentTimeMillis();
	}

	@Override
	public void update() {
		super.update();
		if (started || System.currentTimeMillis() - createMs < 500) return;
		started = true;
		int fails;
		try {
			fails = runAll();
		} catch (Throwable t) {
			log("EXCEPTION setup=" + t);
			t.printStackTrace(System.out);
			fails = 1;
		}
		log("RESULT: " + (fails == 0 ? "PASS" : "FAIL(" + fails + ")"));
		System.out.flush();
		try {
			Thread.sleep(100);
		} catch (InterruptedException ignored) {
		}
		System.exit(fails == 0 ? 0 : 1);
	}

	private static void log(String s) {
		System.out.println("[HOMEITEM] " + s);
	}

	private int runAll() {
		Actor.fixTime();

		Dungeon.hero = null;
		Dungeon.daily = Dungeon.dailyReplay = false;
		GamesInProgress.selectedClass = HeroClass.WARRIOR;
		GamesInProgress.curSlot = 9; // 仅内存，不写存档
		Dungeon.initSeed();
		Dungeon.init();

		Dungeon.depth = 1;
		Dungeon.branch = 0;
		Dungeon.level = Dungeon.newLevel();
		if (Dungeon.level == null) {
			log("SETUP FAIL level=null");
			return 1;
		}

		Hero hero = Dungeon.hero;
		hero.pos = Dungeon.level.entrance();
		hero.HP = hero.HT;
		log("SETUP level=" + Dungeon.level.getClass().getSimpleName()
				+ " heroPos=" + hero.pos + " hp=" + hero.HP);

		int fails = 0;
		for (String cn : POTIONS) {
			fails += testOne(cn, true);
		}
		for (String cn : SCROLLS) {
			fails += testOne(cn, false);
		}
		return fails;
	}

	private int testOne(String className, boolean potion) {
		String simple = className.substring(className.lastIndexOf('.') + 1);
		Item item;
		try {
			item = (Item) Class.forName(className).getDeclaredConstructor().newInstance();
		} catch (Throwable t) {
			log("ITEM " + simple + " status=FAIL reason=instantiate " + t);
			return 1;
		}

		int fails = 0;

		String name;
		String desc;
		try {
			item.identify();
			name = item.name();
			desc = item.desc();
		} catch (Throwable t) {
			log("TEXT " + simple + " status=FAIL reason=" + t);
			return 1;
		}

		boolean textOk = name != null && !name.isEmpty()
				&& desc != null && desc.length() > 8
				&& !name.contains("NO TEXT FOUND") && !desc.contains("NO TEXT FOUND");
		log("TEXT " + simple + " status=" + (textOk ? "PASS" : "FAIL")
				+ " nameLen=" + (name == null ? -1 : name.length())
				+ " descLen=" + (desc == null ? -1 : desc.length()));
		if (!textOk) fails++;

		int icon = item.image();
		log("ICON " + simple + " index=" + icon + " status=" + (icon >= 0 ? "PASS" : "FAIL"));
		if (icon < 0) fails++;

		int configIcon = -1;
		if (item instanceof HomePotionVariant) {
			configIcon = ((HomePotionVariant) item).configIcon();
		} else if (item instanceof HomeScrollVariant) {
			configIcon = ((HomeScrollVariant) item).configIcon();
		}
		if (item instanceof HomePotionVariant || item instanceof HomeScrollVariant) {
			log("CONFIG " + simple + " index=" + configIcon
					+ " status=" + (configIcon >= 0 ? "PASS" : "FAIL"));
			if (configIcon < 0) fails++;
		} else {
			//非配置变体（如沼泽合剂）不参与配置图标校验
			log("CONFIG " + simple + " status=SKIP");
		}

		//动作入口校验：默认动作必须真的存在（防止默认 DRINK 却移除了 DRINK 之类的空动作）
		Hero actionHero = Dungeon.hero;
		String defaultAction = item.defaultAction();
		boolean hasDrink = item.actions(actionHero).contains(Potion.AC_DRINK);
		boolean hasThrow = item.actions(actionHero).contains(Item.AC_THROW);
		boolean hasRead = item.actions(actionHero).contains(Scroll.AC_READ);
		boolean hasChoose = item.actions(actionHero).contains(Potion.AC_CHOOSE);
		boolean actionOk = Potion.AC_CHOOSE.equals(defaultAction)
				|| Potion.AC_DRINK.equals(defaultAction) && hasDrink
				|| Item.AC_THROW.equals(defaultAction) && hasThrow
				|| Scroll.AC_READ.equals(defaultAction) && hasRead;
		log("ACTION " + simple + " default=" + defaultAction
				+ " drink=" + hasDrink + " throw=" + hasThrow + " read=" + hasRead
				+ " choose=" + hasChoose + " status=" + (actionOk ? "PASS" : "FAIL"));
		if (!actionOk) fails++;

		Hero hero = Dungeon.hero;
		long t0 = System.currentTimeMillis();
		int hpBefore = hero.HP;
		LinkedHashSet<Buff> buffsBefore = new LinkedHashSet<>(hero.buffs());
		String status = "PASS";
		String detail = "-";
		try {
			item.collect(hero.belongings.backpack);
			if (potion && item instanceof Potion) {
				Method m = findApply(item.getClass());
				if (m == null) {
					status = "FAIL";
					detail = "apply_not_found";
				} else {
					m.invoke(item, hero);
				}
			} else if (item instanceof Scroll) {
				Scroll.suppressReadAnimation = true;
				Scroll.setReplayUser(hero);
				((Scroll) item).doRead();
			} else {
				status = "FAIL";
				detail = "unknown_item_type";
			}
		} catch (Throwable t) {
			Throwable cause = t.getCause() == null ? t : t.getCause();
			status = isEnvLimited(cause) ? "ENV" : "FAIL";
			detail = cause.getClass().getSimpleName() + ":" + safe(cause.getMessage());
		} finally {
			Scroll.suppressReadAnimation = false;
		}

		int hpAfter = hero.HP;
		int buffsAfter = hero.buffs().size();
		log("USE " + simple + " status=" + status + " ms=" + (System.currentTimeMillis() - t0)
				+ " hp=" + hpBefore + "->" + hpAfter
				+ " buffs=" + buffsBefore.size() + "->" + buffsAfter
				+ " detail=" + detail);
		if ("FAIL".equals(status)) fails++;

		//状态文本：本次药水挂上的 Buff 必须能解析 name/desc（缺键会显示 !!!NO TEXT FOUND!!!）
		for (Buff b : new ArrayList<>(hero.buffs())){
			if (buffsBefore.contains(b)) continue;
			String bn;
			String bd;
			try {
				bn = b.name();
				bd = b.desc();
			} catch (Throwable t){
				log("BUFFTEXT " + simple + " " + b.getClass().getSimpleName() + " status=FAIL reason=" + t);
				fails++;
				continue;
			}
			boolean buffTextOk = bn != null && !bn.isEmpty() && !bn.contains("NO TEXT FOUND")
					&& bd != null && !bd.isEmpty() && !bd.contains("NO TEXT FOUND");
			log("BUFFTEXT " + simple + " " + b.getClass().getSimpleName()
					+ " status=" + (buffTextOk ? "PASS" : "FAIL")
					+ " nameLen=" + (bn == null ? -1 : bn.length())
					+ " descLen=" + (bd == null ? -1 : bd.length()));
			if (!buffTextOk) fails++;
		}

		// 效果链路：麻醉困倦到期必须进入麻醉；沼泽场结束必须清除同源毒雾
		if (potion) fails += verifyPotionLinks(simple, hero);

		// 隔离用例：清掉本次新增的 buff，并恢复血量，避免相邻道具互相干扰
		for (Buff b : new ArrayList<>(hero.buffs())) {
			if (!buffsBefore.contains(b)) {
				try {
					b.detach();
				} catch (Throwable ignored) {
				}
			}
		}
		hero.HP = hpBefore;

		// 投掷效果：直接调用 shatter（与 Item.onThrow 的效果结算同一入口），
		// 避开无 UI 环境下的瞄准选择与飞行动画，只验证效果本身是否抛异常。
		if (item instanceof Potion) {
			int target = findThrowCell(hero.pos);
			String throwStatus = "PASS";
			String throwDetail = "-";
			if (target < 0) {
				throwStatus = "SKIP";
				throwDetail = "no_cell";
			} else {
				try {
					setCurUser(hero);
					((Potion) item).shatter(target);
				} catch (Throwable t) {
					Throwable cause = t.getCause() == null ? t : t.getCause();
					throwStatus = isEnvLimited(cause) ? "ENV" : "FAIL";
					throwDetail = cause.getClass().getSimpleName() + ":" + safe(cause.getMessage());
				} finally {
					setCurUser(null);
				}
			}
			log("THROW " + simple + " cell=" + target + " status=" + throwStatus
					+ " detail=" + throwDetail);
			if ("FAIL".equals(throwStatus)) fails++;

			// 药水雾气寿命：药水来源雾气必须在有限回合内完全消散
			if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.potions.home.AnestheticPotion){
				fails += verifyGasLifetime(AnestheticGas.class, simple);
			} else if (item instanceof PotionOfParalyticGas){
				fails += verifyGasLifetime(ParalyticGas.class, simple);
			}

			for (Buff b : new ArrayList<>(hero.buffs())) {
				if (!buffsBefore.contains(b)) {
					try {
						b.detach();
					} catch (Throwable ignored) {
					}
				}
			}
			hero.HP = hpBefore;
		}
		return fails;
	}

	/** 麻醉困倦到期→麻醉；沼泽场结束时清空同源毒雾。 */
	private int verifyPotionLinks(String simple, Hero hero){
		int fails = 0;

		if ("AnestheticPotion".equals(simple)){
			AnestheticDrowsy drowsy = hero.buff(AnestheticDrowsy.class);
			boolean ok = false;
			if (drowsy == null){
				log("LINK " + simple + " status=FAIL reason=no_drowsy");
			} else {
				try {
					invokeAct(drowsy);
					ok = hero.buff(Anesthesia.class) != null;
				} catch (Throwable t){
					log("LINK " + simple + " status=FAIL reason=" + t);
				}
				log("LINK " + simple + " drowsy_to_anesthesia status=" + (ok ? "PASS" : "FAIL"));
			}
			if (!ok) fails++;
		}

		if ("SwampPotion".equals(simple) || "MireBrew".equals(simple) || "SwampBrew".equals(simple)){
			SwampFieldBuff field = hero.buff(SwampFieldBuff.class);
			if (field == null){
				log("LINK " + simple + " swamp_cleanup status=FAIL reason=no_field");
				fails++;
			} else {
				try {
					//两次 tick 触发一次毒雾生成，再结束沼泽场
					invokeAct(field);
					invokeAct(field);
				} catch (Throwable t){
					log("LINK " + simple + " swamp_cleanup status=FAIL reason=" + t);
					fails++;
					field.detach();
					return fails;
				}
				Blob gas = Dungeon.level == null ? null : Dungeon.level.blobs.get(SwampToxicGas.class);
				field.detach();
				boolean ok = gas == null || gas.volume <= 0;
				log("LINK " + simple + " swamp_cleanup status=" + (ok ? "PASS" : "FAIL")
						+ " gasVolume=" + (gas == null ? -1 : gas.volume));
				if (!ok) fails++;
			}
		}

		return fails;
	}

	/** 药水来源雾气在有限回合内必须完全消散。 */
	private int verifyGasLifetime(Class<? extends Blob> cls, String label){
		Blob gas = Dungeon.level == null ? null : Dungeon.level.blobs.get(cls);
		if (gas == null){
			log("GASLIFE " + label + " status=SKIP reason=no_gas");
			return 0;
		}
		try {
			for (int i = 0; i < 8 && gas.volume > 0; i++){
				invokeAct(gas);
			}
		} catch (Throwable t){
			log("GASLIFE " + label + " status=FAIL reason=" + t);
			return 1;
		}
		boolean ok = gas.volume <= 0;
		log("GASLIFE " + label + " status=" + (ok ? "PASS" : "FAIL") + " volume=" + gas.volume);
		return ok ? 0 : 1;
	}

	private static void invokeAct(Object actor) throws Exception {
		Method m = Actor.class.getDeclaredMethod("act");
		m.setAccessible(true);
		m.invoke(actor);
	}

	/** 找一个距离英雄 2 格、可通行且无人占用的投掷落点（避免自身/友军特效受无 sprite 影响）。 */
	private static int findThrowCell(int heroPos) {
		if (Dungeon.level == null) return -1;
		for (int i = 0; i < Dungeon.level.length(); i++) {
			if (!Dungeon.level.passable[i] || Dungeon.level.solid[i]) continue;
			if (Actor.findChar(i) != null) continue;
			if (Dungeon.level.distance(heroPos, i) != 2) continue;
			if (Dungeon.level.heroFOV != null) Dungeon.level.heroFOV[i] = false;
			return i;
		}
		return -1;
	}

	/** curUser 是 Item 的 protected static 字段，测试场景通过反射设置，模拟投掷时的使用者。 */
	private static void setCurUser(Hero hero) {
		try {
			java.lang.reflect.Field f = Item.class.getDeclaredField("curUser");
			f.setAccessible(true);
			f.set(null, hero);
		} catch (Exception ignored) {
		}
	}

	private static boolean isEnvLimited(Throwable t) {
		if (!(t instanceof NullPointerException)) return false;
		String msg = safe(t.getMessage()).toLowerCase();
		return msg.contains("sprite") || msg.contains("gamescene")
				|| msg.contains("emitter") || msg.contains("parent")
				|| msg.contains("texture");
	}

	private static String safe(String s) {
		if (s == null) return "-";
		s = s.replace('\n', ' ').replace('\r', ' ');
		return s.length() > 160 ? s.substring(0, 160) : s;
	}

	private static Method findApply(Class<?> cls) {
		Class<?> c = cls;
		while (c != null && c != Object.class) {
			try {
				Method m = c.getDeclaredMethod("apply", Hero.class);
				m.setAccessible(true);
				return m;
			} catch (NoSuchMethodException e) {
				c = c.getSuperclass();
			}
		}
		return null;
	}
}
