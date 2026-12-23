/*
 * 虾哥地牢
 *
 * 职业与传说天赋选取统计埋点。
 * 事件先写入本地队列，启动进入主界面时批量匿名上传到 OSS 的 telemetry/ 目录。
 * 队列达到 25 条才上传；单批不超过 256KB；上传成功后才删除本地已上传记录。
 * 目录按月划分，每个目录最多 50 个 JSON，满后使用同月序号目录（2026-11-1、2026-11-2…）。
 * 不采集设备号、账号、昵称等个人信息；可在设置中关闭，关闭时清空未上传队列。
 */

package com.shatteredpixel.shatteredpixeldungeon.services.telemetry;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Net;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.TrialMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.CthulhuExecution;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cthulhu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FinaleGate;
import com.shatteredpixel.shatteredpixeldungeon.items.Amulet;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.FinaleBossLevel;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.FileUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Random;
import java.util.UUID;

public final class Telemetry {

	private static final String TAG = "Telemetry";
	private static final String QUEUE_FILE = "telemetry_queue.dat";
	private static final String RETRY_KEY = "retry";
	// 统计对象只允许写入 telemetry/ 前缀，桶权限已按此前缀限定
	private static final String UPLOAD_BASE = "https://gengxing11.oss-cn-chengdu.aliyuncs.com/";
	private static final int MAX_QUEUE = 500;
	// 队列达到该条数后，在下次启动时上传
	static final int MIN_BATCH_RECORDS = 25;
	// 单个批次 JSON 的硬上限（UTF-8 字节）；超过则拆批
	static final int MAX_BATCH_BYTES = 256 * 1024;
	private static final int TIMEOUT_MS = 5000;
	// 每个目录最多 50 个 JSON，满后在当月目录下递增序号
	static final int FILES_PER_FOLDER = 50;
	private static final int MAX_FOLDER_INDEX = 20;

	// 每条事件保存为 [对象路径, JSON]，对象路径固定后重试可命中同一对象
	private static final ArrayList<String[]> queue = new ArrayList<>();
	private static final ArrayList<Batch> batches = new ArrayList<>();
	private static final Random random = new Random();

	private static boolean loaded = false;
	private static boolean uploading = false;
	private static boolean uploadTried = false;
	// 上次上传失败标记：为 true 时下次启动无条件重试，不再要求 25 条
	private static boolean retryPending = false;
	private static int batchIndex = 0;

	// 每局只记录一次的结算事件标记；新开局时在 recordClass 中重置
	private static boolean winRecorded = false;
	private static boolean deathRecorded = false;
	private static boolean cthulhuKillRecorded = false;
	private static boolean cthulhuDeathRecorded = false;

	//2026-11-30 延迟上报的开局事件（玩家口径：开了就删不算开局）。
	//recordClass 只暂存，等真正开局（下第 2 层 / 选天赋 / 专精 / 装甲技 / 击杀克苏鲁 / 死亡 / 通关）才入队。
	private static String pendingClass = null;
	private static boolean pendingLoaded = false;

	private Telemetry() {}

	/** 设置开关变化：关闭时立即清空未上传队列，避免继续保留玩家数据。 */
	public static void setEnabled(boolean enabled) {
		SPDSettings.telemetry(enabled);
		if (!enabled) {
			load();
			synchronized (queue) {
				queue.clear();
				batches.clear();
				retryPending = false;
				uploading = false;
				save();
			}
			discardClass();
		}
	}

	/** 新开一局时记录职业。 */
	public static void recordClass(HeroClass heroClass) {
		//新开局重置本局结算事件标记，避免上一局状态串到下一局
		winRecorded = false;
		deathRecorded = false;
		cthulhuKillRecorded = false;
		cthulhuDeathRecorded = false;

		if (heroClass == null || !enabled() || excludedRun()){
			//不记录的局同样要清掉暂存，避免上一局的开局事件串到本局
			discardClass();
			return;
		}

		//challenge_count 为普通挑战数量（不含娱乐挑战），报表按 ≥12 分高/低挑战统计职业选取率
		String json = "{\"v\":1,\"event\":\"class\",\"class\":\"" + heroClass.name() + "\""
				+ ",\"challenge_count\":" + Challenges.activeChallenges(Dungeon.challenges)
				+ commonFields() + "}";
		//2026-11-30（玩家口径）：开了就删的局不增加开局数/职业选取率/每日趋势。
		//这里只暂存，等真正开局后才入队；中途删档由 Dungeon.deleteGame 丢弃暂存。
		pendingClass = json;
		SPDSettings.telemetryPendingClass(json);
		SPDSettings.telemetryPendingSlot(GamesInProgress.curSlot);
	}

	/** 暂存的开局事件入队（真正开局后调用；没有暂存时是空操作，可安全地高频调用）。 */
	public static void flushClass() {
		ensurePendingLoaded();
		if (pendingClass == null) return;
		String json = pendingClass;
		discardClass();
		if (!enabled()) return;      //中途关掉统计：直接丢弃，不再上报
		enqueue(json);
	}

	/** 丢弃暂存的开局事件（删档 / 关闭统计 / 排除局）。 */
	public static void discardClass() {
		pendingClass = null;
		SPDSettings.telemetryPendingClass("");
		SPDSettings.telemetryPendingSlot(-1);
	}

	/** 暂存开局所属的存档槽；没有暂存返回 -1。 */
	public static int pendingClassSlot() {
		ensurePendingLoaded();
		return pendingClass == null ? -1 : SPDSettings.telemetryPendingSlot();
	}

	private static void ensurePendingLoaded() {
		if (pendingLoaded) return;
		pendingLoaded = true;
		String json = SPDSettings.telemetryPendingClass();
		pendingClass = (json == null || json.isEmpty()) ? null : json;
	}

	/** 成功选中传说天赋时记录；控制台发放与作弊局不上报。 */
	public static void recordTalent(LegendTalent talent, String source, HeroClass heroClass, int depth) {
		//真正开局后先把延迟的开局事件入队（哪怕是作弊局，开局本身也是真的）
		flushClass();
		if (talent == null || source == null || "CONSOLE".equals(source)) return;
		if (!enabled() || excludedRun() || Dungeon.consoleCheated) return;

		String cls = (heroClass == null) ? "UNKNOWN" : heroClass.name();
		String json = "{\"v\":1,\"event\":\"talent\",\"talent\":\"" + talent.name() + "\""
				+ ",\"source\":\"" + source + "\",\"class\":\"" + cls + "\",\"depth\":" + depth
				+ commonFields() + "}";
		enqueue(json);
	}

	/** 选定职业专精时记录一次（子职业选取率）。 */
	public static void recordSubclass(HeroClass heroClass, HeroSubClass subClass) {
		flushClass();
		if (heroClass == null || subClass == null || subClass == HeroSubClass.NONE) return;
		if (!enabled() || excludedRun()) return;

		String json = "{\"v\":1,\"event\":\"subclass\",\"class\":\"" + heroClass.name()
				+ "\",\"subclass\":\"" + subClass.name() + "\"" + commonFields() + "}";
		enqueue(json);
	}

	/** 选定装甲主动技时记录一次（主动技选取率）。 */
	public static void recordArmorAbility(HeroClass heroClass, HeroSubClass subClass, ArmorAbility ability) {
		flushClass();
		if (ability == null) return;
		if (!enabled() || excludedRun()) return;

		String cls = (heroClass == null) ? "UNKNOWN" : heroClass.name();
		String sub = (subClass == null) ? "NONE" : subClass.name();
		String json = "{\"v\":1,\"event\":\"ability\",\"class\":\"" + cls
				+ "\",\"subclass\":\"" + sub + "\",\"ability\":\"" + simpleName(ability.getClass())
				+ "\"" + commonFields() + "}";
		enqueue(json);
	}

	/** 通关时记录结算快照：两种通关都算，装备只记当前装备名字。 */
	public static void recordWin(Object cause) {
		flushClass();
		if (winRecorded) return;
		if (!enabled() || excludedRun() || Dungeon.consoleCheated) return;
		if (Dungeon.hero == null) return;

		winRecorded = true;
		String json = "{\"v\":1,\"event\":\"win\""
				+ ",\"class\":\"" + Dungeon.hero.heroClass.name() + "\""
				+ ",\"ending\":\"" + endingName(cause) + "\""
				+ ",\"depth\":" + Dungeon.depth
				+ ",\"challenges\":" + Dungeon.challenges
				//challenge_count 与 class 事件同口径（不含娱乐挑战），报表按 ≥12 分高/低挑战统计通关率
				+ ",\"challenge_count\":" + Challenges.activeChallenges(Dungeon.challenges)
				+ ",\"endless_loops\":" + Dungeon.endlessLoops
				+ ",\"talents\":" + talentArray(Dungeon.chosenLegendTalents)
				+ ",\"weapon\":\"" + itemName(Dungeon.hero.belongings.weapon()) + "\""
				+ ",\"armor\":\"" + itemName(Dungeon.hero.belongings.armor()) + "\""
				+ ",\"ring\":\"" + itemName(Dungeon.hero.belongings.ring()) + "\""
				+ ",\"misc\":\"" + itemName(Dungeon.hero.belongings.misc()) + "\""
				+ commonFields() + "}";
		enqueue(json);
	}

	/** 玩家死亡（本局失败）：只有真正战死才记录，删档/放弃不计入。 */
	public static void recordDeath(Object cause) {
		flushClass();
		if (deathRecorded) return;
		if (!enabled() || excludedRun() || Dungeon.consoleCheated) return;
		if (Dungeon.hero == null) return;

		deathRecorded = true;
		String json = "{\"v\":1,\"event\":\"death\""
				+ ",\"class\":\"" + Dungeon.hero.heroClass.name() + "\""
				+ ",\"depth\":" + Dungeon.depth
				+ ",\"challenges\":" + Dungeon.challenges
				//与 win/class 同口径，报表按挑战分组统计通关率（分母=通关+死亡）
				+ ",\"challenge_count\":" + Challenges.activeChallenges(Dungeon.challenges)
				+ ",\"endless_loops\":" + Dungeon.endlessLoops
				+ ",\"cause\":\"" + deathCauseName(cause) + "\""
				+ commonFields() + "}";
		enqueue(json);
	}

	/** 击杀克苏鲁：只统计真实终局 BOSS 分支。 */
	public static void recordCthulhuKill() {
		flushClass();
		if (cthulhuKillRecorded) return;
		if (!enabled() || excludedRun() || Dungeon.consoleCheated) return;
		if (Dungeon.hero == null) return;
		if (!(Dungeon.level instanceof FinaleBossLevel) || Dungeon.depth != 30) return;

		cthulhuKillRecorded = true;
		String json = "{\"v\":1,\"event\":\"cthulhu_kill\""
				+ ",\"class\":\"" + Dungeon.hero.heroClass.name() + "\""
				+ ",\"depth\":" + Dungeon.depth
				+ commonFields() + "}";
		enqueue(json);
	}

	/** 克苏鲁 30 层内任何死亡：BOSS 本体、处决、环境/陷阱等统一计入。 */
	public static void recordCthulhuDeath(Object cause) {
		flushClass();
		if (cthulhuDeathRecorded) return;
		if (!enabled() || excludedRun() || Dungeon.consoleCheated) return;
		if (Dungeon.hero == null) return;
		if (!(Dungeon.level instanceof FinaleBossLevel) || Dungeon.depth != 30) return;

		cthulhuDeathRecorded = true;
		String json = "{\"v\":1,\"event\":\"cthulhu_death\""
				+ ",\"class\":\"" + Dungeon.hero.heroClass.name() + "\""
				+ ",\"depth\":" + Dungeon.depth
				+ ",\"cause\":\"" + deathCauseName(cause) + "\""
				+ commonFields() + "}";
		enqueue(json);
	}

	private static String endingName(Object cause) {
		Class<?> type = cause instanceof Class ? (Class<?>) cause : cause != null ? cause.getClass() : null;
		if (type == Amulet.class) return "AMULET";
		if (type == FinaleGate.class) return "CTHULHU";
		return type == null ? "UNKNOWN" : simpleName(type);
	}

	private static String deathCauseName(Object cause) {
		Class<?> type = cause instanceof Class ? (Class<?>) cause : cause != null ? cause.getClass() : null;
		if (type == Cthulhu.class) return "CTHULHU";
		if (type == CthulhuExecution.class) return "CTHULHU_EXECUTION";
		return type == null ? "UNKNOWN" : simpleName(type);
	}

	private static String simpleName(Class<?> type) {
		String name = type.getSimpleName();
		return name == null || name.isEmpty() ? type.getName() : name;
	}

	private static String itemName(Item item) {
		if (item == null) return "";
		String name = item.getClass().getSimpleName();
		return name == null || name.isEmpty() ? item.getClass().getName() : name;
	}

	private static String talentArray(Collection<String> talents) {
		StringBuilder sb = new StringBuilder("[");
		boolean first = true;
		if (talents != null) {
			for (String talent : talents) {
				if (talent == null || talent.isEmpty()) continue;
				if (!first) sb.append(',');
				sb.append('"').append(talent).append('"');
				first = false;
			}
		}
		return sb.append(']').toString();
	}

	private static String commonFields() {
		return ",\"ver\":" + Game.versionCode
				+ ",\"platform\":\"" + platform() + "\""
				+ ",\"anon\":\"" + anonId() + "\""
				+ ",\"ts\":" + (System.currentTimeMillis() / 1000L);
	}

	private static boolean enabled() {
		return SPDSettings.telemetry();
	}

	/** 排除模式局与自定义种子局；查种工具不走 Dungeon.init，天然不会记录。 */
	private static boolean excludedRun() {
		return SpectatorMode.active
				|| PokemonMode.active
				|| DungeonChessMode.active
				|| TrialMode.active
				//每日挑战与每日回放的 customSeedText 会被写成日期，需用 daily/dailyReplay 区分
				|| (!Dungeon.daily && !Dungeon.dailyReplay && !Dungeon.customSeedText.isEmpty());
	}

	private static String platform() {
		if (DeviceCompat.isAndroid()) return "android";
		if (DeviceCompat.isDesktop()) return "desktop";
		return "ios";
	}

	private static String anonId() {
		String id = SPDSettings.telemetryAnonId();
		if (id == null || id.isEmpty()) {
			id = UUID.randomUUID().toString();
			SPDSettings.telemetryAnonId(id);
		}
		return id;
	}

	private static void enqueue(String json) {
		load();
		synchronized (queue) {
			queue.add(new String[]{objectKey(), json, ""});
			while (queue.size() > MAX_QUEUE) {
				queue.remove(0);
			}
			save();
		}
	}

	private static String objectKey() {
		String day = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(new Date());
		long rand = random.nextLong() & 0x7fffffffffffffffL;
		return "telemetry/" + day + "/" + (System.currentTimeMillis() / 1000L)
				+ "_" + Long.toHexString(rand) + ".json";
	}

	/** 是否需要上传：失败待重试时无条件上传，否则必须攒够 25 条。 */
	static boolean shouldUpload(int count, boolean retry) {
		return retry || count >= MIN_BATCH_RECORDS;
	}

	/**
	 * 启动时尝试上传一次。没有队列、未开启统计、或本次进程已尝试过时直接返回。
	 * 上传失败保留队列并标记 retry，下次启动无条件重试。
	 * 上传前先沿当月目录链找到第一个未满 50 个文件的目录。
	 */
	public static void tryUpload() {
		if (uploadTried || uploading) return;
		if (!enabled()) return;

		load();
		synchronized (queue) {
			if (queue.isEmpty()) {
				//没有待上传记录时顺便清掉可能残留的队列文件/重试标记
				retryPending = false;
				save();
				return;
			}
			if (!shouldUpload(queue.size(), retryPending)) return;
			if (Gdx.net == null || Gdx.app == null) return;

			uploadTried = true;
			//先持久化重试标记，网络失败或进程被杀后下次启动仍会重试
			retryPending = true;
			save();
			uploading = true;
		}

		selectFolder(monthKey(), 0);
	}

	/** 设备本地月份，如 2026-11。 */
	private static String monthKey() {
		return new SimpleDateFormat("yyyy-MM", Locale.ROOT).format(new Date());
	}

	/** 序号 0 是当月主目录，之后是 2026-11-1、2026-11-2… */
	private static String folderName(String month, int index) {
		return index <= 0 ? "telemetry/" + month + "/" : "telemetry/" + month + "-" + index + "/";
	}

	/**
	 * 顺序探查当月目录链，找到第一个未满 FILES_PER_FOLDER 的目录后停止。
	 * 只沿当月链判断，不扫描旧日期目录，也不跨月。
	 */
	private static void selectFolder(final String month, final int index) {
		final String folder = folderName(month, index);
		Net.HttpRequest request = new Net.HttpRequest(Net.HttpMethods.GET);
		request.setUrl(UPLOAD_BASE + "?list-type=2&prefix=" + folder
				+ "&max-keys=" + (FILES_PER_FOLDER + 1));
		request.setTimeOut(TIMEOUT_MS);

		try {
			Gdx.net.sendHttpRequest(request, new Net.HttpResponseListener() {
				@Override
				public void handleHttpResponse(Net.HttpResponse httpResponse) {
					int count = -1;
					if (httpResponse.getStatus().getStatusCode() == 200) {
						try {
							count = countJsonKeys(httpResponse.getResultAsString());
						} catch (Exception e) {
							DeviceCompat.log(TAG, "parse list failed: " + e);
						}
					}
					final int result = count;
					if (Gdx.app == null) {
						uploading = false;
						batches.clear();
						return;
					}
					Gdx.app.postRunnable(new Runnable() {
						@Override
						public void run() {
							onFolderProbed(month, index, folder, result);
						}
					});
				}

				@Override
				public void failed(Throwable t) {
					DeviceCompat.log(TAG, "list failed: " + t);
					fallbackFolder(month);
				}

				@Override
				public void cancelled() {
					fallbackFolder(month);
				}
			});
		} catch (Exception e) {
			//列举异常不能影响启动；回退到上次目录继续上传
			DeviceCompat.log(TAG, "send list failed: " + e);
			fallbackFolder(month);
		}
	}

	private static void onFolderProbed(String month, int index, String folder, int count) {
		if (!uploading || !enabled()) {
			abortUpload();
			return;
		}
		if (count < 0) {
			fallbackFolder(month);
			return;
		}
		if (count < FILES_PER_FOLDER) {
			startUpload(folder);
			return;
		}
		if (index < MAX_FOLDER_INDEX) {
			selectFolder(month, index + 1);
			return;
		}
		//所有序号都满时复用最后一个目录，避免无限探测
		startUpload(folder);
	}

	/** 列举失败时使用本月上次成功的目录，没有记录则用主目录。 */
	private static void fallbackFolder(final String month) {
		if (Gdx.app == null) {
			abortUpload();
			return;
		}
		Gdx.app.postRunnable(new Runnable() {
			@Override
			public void run() {
				if (!uploading || !enabled()) {
					abortUpload();
					return;
				}
				String saved = SPDSettings.telemetryUploadFolder();
				String folder = isMonthFolder(saved, month) ? saved : folderName(month, 0);
				DeviceCompat.log(TAG, "list failed, fallback " + folder);
				startUpload(folder);
			}
		});
	}

	private static boolean isMonthFolder(String folder, String month) {
		return folder != null && folder.matches("telemetry/" + month + "(-\\d+)?/");
	}

	private static void abortUpload() {
		uploading = false;
		batches.clear();
	}

	/** 目录确定后写入队列并组批上传；已保存目录的记录沿用原目录。 */
	private static void startUpload(String folder) {
		if (!uploading || !enabled()) {
			abortUpload();
			return;
		}

		SPDSettings.telemetryUploadFolder(folder);

		synchronized (queue) {
			for (String[] entry : queue) {
				if (entry.length > 2 && (entry[2] == null || entry[2].isEmpty())) {
					entry[2] = folder;
				}
			}
			save();

			batches.clear();
			try {
				batches.addAll(groupBatchesByFolder(queue, anonId(), System.currentTimeMillis()));
			} catch (Exception e) {
				//组批异常不能影响启动；保留队列等下次重试
				DeviceCompat.log(TAG, "build batches failed: " + e);
				batches.clear();
				uploading = false;
				return;
			}
		}
		if (batches.isEmpty()) {
			uploading = false;
			return;
		}

		batchIndex = 0;
		uploadNext();
	}

	/** 按记录里保存的目录分组，避免重试换目录导致重复对象。 */
	private static ArrayList<Batch> groupBatchesByFolder(ArrayList<String[]> queue, String player, long now) {
		ArrayList<Batch> result = new ArrayList<>();
		LinkedHashMap<String, ArrayList<String[]>> groups = new LinkedHashMap<>();
		for (String[] entry : queue) {
			String folder = entry.length > 2 && entry[2] != null ? entry[2] : "";
			ArrayList<String[]> group = groups.get(folder);
			if (group == null) {
				group = new ArrayList<>();
				groups.put(folder, group);
			}
			group.add(entry);
		}
		for (String folder : groups.keySet()) {
			if (folder.isEmpty()) continue;
			result.addAll(buildBatches(groups.get(folder), player, now, folder));
		}
		return result;
	}

	/** 统计 ListObjectsV2 响应中的 .json 对象数，忽略占位目录对象。 */
	private static int countJsonKeys(String xml) {
		if (xml == null) return 0;
		int count = 0;
		int cursor = 0;
		while (true) {
			int start = xml.indexOf("<Key>", cursor);
			if (start < 0) break;
			int end = xml.indexOf("</Key>", start);
			if (end < 0) break;
			if (xml.substring(start + 5, end).endsWith(".json")) count++;
			cursor = end + 6;
		}
		return count;
	}

	private static void uploadNext() {
		//上传途中玩家关闭统计：立即停止，避免继续发送
		if (!enabled()) {
			uploading = false;
			batches.clear();
			return;
		}
		if (batchIndex >= batches.size()) {
			finishUpload();
			return;
		}

		final Batch current = batches.get(batchIndex);
		Net.HttpRequest request = new Net.HttpRequest(Net.HttpMethods.PUT);
		request.setUrl(UPLOAD_BASE + current.key);
		request.setHeader("Content-Type", "application/json");
		request.setTimeOut(TIMEOUT_MS);
		request.setContent(current.json);

		try {
			Gdx.net.sendHttpRequest(request, new Net.HttpResponseListener() {
				@Override
				public void handleHttpResponse(Net.HttpResponse httpResponse) {
					int code = httpResponse.getStatus().getStatusCode();
					// 409/412：同名对象已存在，说明上一次其实已经写入成功
					boolean ok = code == 200 || code == 204 || code == 409 || code == 412;
					continueUpload(ok);
				}

				@Override
				public void failed(Throwable t) {
					continueUpload(false);
				}

				@Override
				public void cancelled() {
					continueUpload(false);
				}
			});
		} catch (Exception e) {
			// 网络层异常不能影响游戏启动；保留队列等下次重试
			DeviceCompat.log(TAG, "send failed: " + e);
			uploading = false;
			batches.clear();
		}
	}

	private static void continueUpload(final boolean success) {
		if (Gdx.app == null) {
			uploading = false;
			batches.clear();
			return;
		}
		Gdx.app.postRunnable(new Runnable() {
			@Override
			public void run() {
				//上传途中关闭统计、或发送异常导致批次被清空时，迟到的回调不能再取批次
				if (batchIndex < 0 || batchIndex >= batches.size()) {
					uploading = false;
					batches.clear();
					return;
				}
				final Batch batch = batches.get(batchIndex);
				if (success) {
					synchronized (queue) {
						//只有上传成功后才删除本地对应记录
						queue.removeAll(batch.entries);
						save();
					}
					batchIndex++;
					uploadNext();
				} else {
					synchronized (queue) {
						retryPending = true;
						save();
					}
					uploading = false;
					batches.clear();
				}
			}
		});
	}

	private static void finishUpload() {
		synchronized (queue) {
			//全部批次成功：清掉重试标记；队列为空时 save() 会删除 telemetry_queue.dat
			retryPending = false;
			save();
		}
		uploading = false;
		batches.clear();
	}

	/**
	 * 把队列按顺序拆成批次。
	 * 纯函数，便于独立验证；不访问 Gdx/文件。
	 */
	static ArrayList<Batch> buildBatches(ArrayList<String[]> queue, String player, long now, String folder) {
		ArrayList<Batch> result = new ArrayList<>();
		if (queue == null || queue.isEmpty()) return result;

		String prefix = playerPrefix(player);
		int cursor = 0;

		while (cursor < queue.size()) {
			ArrayList<String[]> entries = new ArrayList<>();
			StringBuilder events = new StringBuilder();
			int eventsBytes = 0;
			//预留 count 字段最多 8 位数字的空间，避免逐条重算整个 JSON
			int baseBytes = batchJson(player, now, 0, "").getBytes(StandardCharsets.UTF_8).length + 8;

			while (cursor + entries.size() < queue.size()) {
				String[] entry = queue.get(cursor + entries.size());
				String event = entry[1];
				int eventBytes = event.getBytes(StandardCharsets.UTF_8).length;
				int nextBytes = eventsBytes + eventBytes + (entries.isEmpty() ? 0 : 1);

				//单条事件自身超限时允许单独成批，避免死循环
				if (!entries.isEmpty() && baseBytes + nextBytes > MAX_BATCH_BYTES) {
					break;
				}

				if (!entries.isEmpty()) events.append(',');
				events.append(event);
				eventsBytes = nextBytes;
				entries.add(entry);
			}

			if (entries.isEmpty()) break;

			String json = batchJson(player, now, entries.size(), events.toString());
			String key = batchKey(folder, prefix, entries, now);
			result.add(new Batch(entries, key, json));
			cursor += entries.size();
		}

		return result;
	}

	private static String batchJson(String player, long now, int count, String events) {
		return "{\"v\":2,\"type\":\"batch\",\"player\":\"" + player + "\""
				+ ",\"ts\":" + (now / 1000L)
				+ ",\"count\":" + count
				+ ",\"events\":[" + events + "]}";
	}

	private static String batchKey(String folder, String playerPrefix, ArrayList<String[]> entries, long now) {
		String firstKey = entries.get(0)[0];
		int slash = firstKey.lastIndexOf('/');
		String fileName = slash >= 0 ? firstKey.substring(slash + 1) : firstKey;
		if (fileName.endsWith(".json")) {
			fileName = fileName.substring(0, fileName.length() - 5);
		}
		if (fileName.isEmpty()) {
			fileName = Long.toString(now / 1000L);
		}
		return folder + playerPrefix + "_" + fileName + "_"
				+ contentHash(entries) + "_batch.json";
	}

	/** 玩家码前 8 位，仅用于文件名可读性；完整 UUID 仍在批次 player 字段。 */
	static String playerPrefix(String player) {
		if (player == null) return "unknown";
		String compact = player.replace("-", "");
		if (compact.isEmpty()) return "unknown";
		return compact.length() > 8 ? compact.substring(0, 8) : compact;
	}

	/** 批次内容摘要：同一内容重试得到同一 key，内容变化得到新 key。 */
	private static String contentHash(ArrayList<String[]> entries) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			for (String[] entry : entries) {
				digest.update(entry[1].getBytes(StandardCharsets.UTF_8));
				digest.update((byte) '\n');
			}
			byte[] hash = digest.digest();
			StringBuilder sb = new StringBuilder(16);
			for (int i = 0; i < 8; i++) {
				String hex = Integer.toHexString(hash[i] & 0xff);
				if (hex.length() == 1) sb.append('0');
				sb.append(hex);
			}
			return sb.toString();
		} catch (Exception e) {
			return Integer.toHexString(entries.size() * 31 + entries.get(0)[1].hashCode());
		}
	}

	private static void load() {
		if (loaded) return;
		loaded = true;

		synchronized (queue) {
			queue.clear();
			retryPending = false;
			try {
				if (!FileUtils.fileExists(QUEUE_FILE)) return;

				Bundle bundle = FileUtils.bundleFromFile(QUEUE_FILE);
				retryPending = bundle.getBoolean(RETRY_KEY);
				int count = bundle.getInt("count");
				if (count < 0) count = 0;
				if (count > MAX_QUEUE) count = MAX_QUEUE;
				for (int i = 0; i < count; i++) {
					String key = bundle.getString("k" + i);
					String json = bundle.getString("j" + i);
					String folder = bundle.getString("f" + i);
					if (key != null && !key.isEmpty() && json != null && !json.isEmpty()) {
						queue.add(new String[]{key, json, folder == null ? "" : folder});
					}
				}
			} catch (Exception e) {
				// 文件损坏时清空重建，不能影响游戏
				DeviceCompat.log(TAG, "load failed: " + e);
				queue.clear();
				retryPending = false;
			}
		}
	}

	private static void save() {
		try {
			if (queue.isEmpty()) {
				FileUtils.deleteFile(QUEUE_FILE);
				return;
			}

			Bundle bundle = new Bundle();
			bundle.put(RETRY_KEY, retryPending);
			bundle.put("count", queue.size());
			for (int i = 0; i < queue.size(); i++) {
				String[] entry = queue.get(i);
				bundle.put("k" + i, entry[0]);
				bundle.put("j" + i, entry[1]);
				bundle.put("f" + i, entry.length > 2 && entry[2] != null ? entry[2] : "");
			}
			FileUtils.bundleToFile(QUEUE_FILE, bundle);
		} catch (Exception e) {
			DeviceCompat.log(TAG, "save failed: " + e);
		}
	}

	/** 一个待上传批次：entries 为队列中的原始记录引用，成功后按引用删除。 */
	static final class Batch {
		final ArrayList<String[]> entries;
		final String key;
		final String json;

		Batch(ArrayList<String[]> entries, String key, String json) {
			this.entries = entries;
			this.key = key;
			this.json = json;
		}
	}
}
