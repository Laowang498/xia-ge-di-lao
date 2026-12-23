/*
 * 家园系统：人机每日进攻推演器。
 *
 * 每个现实日（GardenData.today() 口径）由 1 个战力最接近玩家的人机进攻玩家家园：
 *  - 玩家保护期（新手局数未满或战力 < 1 万）不进攻、不写日期键，出保护首日立即触发；
 *  - 推演只生成一条待处理战报（HomeData pending），损失数值全部出自 RaidResult.compute，
 *    与真人战报完全同口径；弃防/战败走 applyLocally() 真人战报同一应用链路；
 *  - 迎战（复用 Defense 波次防御战）胜利则 pending 作废 + Q7 夺回（loss×50%，钻石除外）。
 */

package com.shatteredpixel.shatteredpixeldungeon.home.raid.bot;

import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBuilding;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.HomePower;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.HomeSnapshot;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidProfile;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidReport;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidResult;
import com.shatteredpixel.shatteredpixeldungeon.scenes.HomeScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.WndBotRaidAlert;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class BotRaidDirector {

	private BotRaidDirector(){}

	/** 低于该战力的家园视为新手期，人机不进攻（Q4 决策）。 */
	private static final int MIN_DEFENSE_POWER = 10000;

	/** 迎战难度缩放上下限：怪物生命/伤害 × clamp(botPower/playerPower, 0.8, 1.6)。 */
	private static final double SCALE_MIN = 0.8;
	private static final double SCALE_MAX = 1.6;

	/**
	 * 人机来袭冷却（毫秒）：结算（胜/负/弃防）后 12 小时内不再触发新来袭。
	 * 2026-12-10 A7：原门控只看「日历日」，跨零点或 pending 跨日结算后立刻又来一次；
	 * 改为从结算时刻起算（与家园主动防御 12 小时冷却同口径）。改数值只需改这一行。
	 */
	public static final long COOLDOWN_MS = 12 * 3600_000L;

	/** 迎战胜利发放的战斗星星（A8：守住并清完 5 波 = 2 星，单次至多 2；被毁/弃防 = 0）。 */
	public static final int VICTORY_STARS = 2;

	//*************************** 进家园触发 ***************************

	/**
	 * 进家园时机调用（RaidInbox.takePending 之后）：
	 * pending 存在 → 再次弹窗；当天已处理 / 冷却中 → 安静；保护期 → 不进攻不写键；否则推演并弹窗。
	 */
	public static void onEnterHome( HomeScene scene ){
		if (scene == null) return;
		//上次防御战被中断（清后台被杀 / 崩溃 / 断电）：作废本次来袭并进入冷却，不再重弹
		if (HomeData.botRaidActive()){
			HomeData.markBotRaidResolved();
			HomeData.saveNow();
			return;
		}
		HomeBuilding camp = HomeData.camp();
		if (camp != null && camp.damaged) return;
		if (hasPending()){
			//冷却中仍残留 pending = 上次结算后的陈旧数据（回滚/旧档遗留）：清除，不弹窗
			if (cooldownRemainMs() > 0){
				HomeData.clearBotRaidReport();
				HomeData.saveNow();
				return;
			}
			showAlert( scene );
			return;
		}
		if (HomeData.botRaidDay() == GardenData.today()) return;
		if (cooldownRemainMs() > 0) return;
		if (MetaProgress.earlyAccount() || HomePower.ofHome() < MIN_DEFENSE_POWER) return;

		List<HomeSnapshot> candidates = BotHomeCatalog.searchCandidates( HomePower.ofHome(), 1 );
		if (candidates.isEmpty()) return;

		RaidReport report = null;
		try {
			report = simulate( candidates.get( 0 ) );
		} catch (Throwable t){
			//推演异常：降级为 0 星无损失战报（E5）
		}
		if (report == null){
			try {
				report = fallbackReport( candidates.get( 0 ) );
			} catch (Throwable t){
				return;   //快照 capture 失败：当天安静，绝不打断家园流程（E5）
			}
		}
		//战力压制导致推演 0 星且零摧毁零损失：直接静默击退，不弹“0损失弃防 vs 迎战”无意义弹窗
		if (report.stars <= 0 && !hasDamageOrLoss( report )){
			HomeData.markBotRaidResolved();
			RaidReport.recordBotDefenseWin( report.attacker, report.time );
			HomeData.saveNow();
			return;
		}
		String encoded = report.encode();
		if (encoded == null || encoded.isEmpty()) return;
		HomeData.setBotRaidPending( GardenData.today(), encoded );
		HomeData.saveNow();
		showAlert( scene );
	}

	private static boolean hasDamageOrLoss( RaidReport report ){
		if (report == null) return false;
		if (report.campDestroyed || !report.destroyed.isEmpty() || !report.troopDeaths.isEmpty()) return true;
		for (int v : report.loss) if (v > 0) return true;
		return false;
	}

	/** 距离可再次触发人机来袭还需等待的毫秒数（<=0 = 可触发）。 */
	public static long cooldownRemainMs(){
		return HomeData.botRaidCooldownRemainMs( System.currentTimeMillis(), COOLDOWN_MS );
	}

	/** 是否有待处理的人机来袭战报。 */
	public static boolean hasPending(){
		String encoded = HomeData.botRaidReport();
		return encoded != null && !encoded.isEmpty();
	}

	private static void showAlert( HomeScene scene ){
		//最终保底：任何路径走到弹窗前再次确认不在冷却期（冷却中的 pending 一律作废）
		if (cooldownRemainMs() > 0){
			HomeData.clearBotRaidReport();
			HomeData.saveNow();
			return;
		}
		RaidReport report = pendingReport();
		if (report == null) return;
		int botPower = attackerPower( report.attacker );
		float scale = defenseScale( botPower );
		scene.add( new WndBotRaidAlert( report,
				() -> {
					if (cooldownRemainMs() > 0) return;   //保底：窗口停留期间若已结算则不再开战
					scene.startBotDefense( botPower, scale, scale,
							BotRaidDirector::onDefenseVictory, BotRaidDirector::onDefenseEnded );
				},
				() -> {
					//弃防：战报立即应用，并同步刷新资源、建筑裂纹与存活驻军
					onForfeit();
					scene.refreshAfterBotSettlement();
				} ) );
	}

	/** 按战报进攻者名字反查人机战力；查不到返回 0。 */
	private static int attackerPower( String attackerName ){
		for (int i = 0; i < BotHomeCatalog.COUNT; i++){
			if (BotHomeNames.of( i ).equals( attackerName )){
				HomeSnapshot bot = BotHomeCatalog.snapshotOf( BotHomeCatalog.ownerOf( i ) );
				if (bot != null) return Math.max( 1, bot.power );
				break;
			}
		}
		return 0;
	}

	/** 迎战难度缩放：按人机战力与玩家战力之比；查不到战力时 1（不缩放）。 */
	private static float defenseScale( int botPower ){
		if (botPower <= 0) return 1f;
		double ratio = botPower / (double) Math.max( 1, HomePower.ofHome() );
		return (float) Math.max( SCALE_MIN, Math.min( SCALE_MAX, ratio ) );
	}

	/** 读取 pending 战报；解码失败丢弃并返回 null（E4：当天安静，绝不崩溃）。 */
	private static RaidReport pendingReport(){
		String encoded = HomeData.botRaidReport();
		if (encoded == null || encoded.isEmpty()) return null;
		try {
			return RaidReport.decode( encoded );
		} catch (Throwable t){
			HomeData.clearBotRaidReport();
			return null;
		}
	}

	//*************************** 兵力推演 ***************************

	/**
	 * 推演人机进攻玩家的战果：攻守比 → 星级 → 摧毁清单 → 驻军阵亡 → 真人结算公式。
	 * 摧毁建筑直接引用玩家快照对象（坐标与真实家园一致，applyAndRecord 按坐标匹配）。
	 */
	private static RaidReport simulate( HomeSnapshot bot ){
		HomeSnapshot player = HomeSnapshot.capture( RaidProfile.name() );
		if (player == null) return fallbackReport( bot );

		double ratio = Math.max( 1, bot.power ) / (double) Math.max( 1, HomePower.ofSnapshot( player ) );
		int stars;
		boolean campDestroyed;
		if (ratio >= 1.5){ stars = 3; campDestroyed = true; }
		else if (ratio >= 1.0){ stars = 2; campDestroyed = false; }
		else if (ratio >= 0.6){ stars = 1; campDestroyed = false; }
		else { stars = 0; campDestroyed = false; }

		ArrayList<HomeBuilding> intact = new ArrayList<>();
		for (HomeBuilding hb : player.buildings){
			if (hb != null && !hb.damaged && hb.type != null) intact.add( hb );
		}

		//摧毁清单：防御塔/兵营权重高，大本营仅 3 星，仓库随普通建筑混入（真人口径 matchedLoss）
		ArrayList<HomeBuilding> destroyed = new ArrayList<>();
		if (stars > 0 && !intact.isEmpty()){
			int target = (int) Math.floor( intact.size() * destroyedRatio( stars ) );
			ArrayList<HomeBuilding> priority = new ArrayList<>();
			ArrayList<HomeBuilding> normal = new ArrayList<>();
			ArrayList<HomeBuilding> camps = new ArrayList<>();
			for (HomeBuilding hb : intact){
				if (hb.type == HomeBuilding.Type.CAMP) camps.add( hb );
				else if (hb.type.tower() || hb.type == HomeBuilding.Type.BARRACKS) priority.add( hb );
				else normal.add( hb );
			}
			Collections.shuffle( priority );
			Collections.shuffle( normal );
			for (HomeBuilding hb : priority){
				if (destroyed.size() >= target) break;
				destroyed.add( hb );
			}
			for (HomeBuilding hb : normal){
				if (destroyed.size() >= target) break;
				destroyed.add( hb );
			}
			if (campDestroyed && !camps.isEmpty()) destroyed.add( camps.get( 0 ) );
		}

		//驻军阵亡：按 stars×0.3 比例随机抽取玩家驻军索引（1星 30% / 2星 60% / 3星 90%）
		ArrayList<Integer> deaths = new ArrayList<>();
		if (stars > 0 && !player.units.isEmpty()){
			int count = (int) Math.round( player.units.size() * Math.min( 1.0, stars * 0.3 ) );
			ArrayList<Integer> index = new ArrayList<>();
			for (int i = 0; i < player.units.size(); i++) index.add( i );
			Collections.shuffle( index );
			for (int i = 0; i < Math.min( count, index.size() ); i++) deaths.add( index.get( i ) );
		}

		RaidResult result = RaidResult.compute( player, destroyed, campDestroyed, deaths );
		RaidReport report = RaidReport.of( player, result, bot.displayName() );
		report.attackerDeaths = new ArrayList<>();
		return report;
	}

	/** 星级对应的目标摧毁比例（区间内随机）。 */
	private static double destroyedRatio( int stars ){
		switch (stars){
			case 3: return 0.90;
			case 2: return 0.60 + Random.Float() * 0.20;
			case 1: return 0.30 + Random.Float() * 0.15;
			default: return 0;
		}
	}

	/** 降级战报：0 星、零损失、零摧毁（E5）。 */
	private static RaidReport fallbackReport( HomeSnapshot bot ){
		HomeSnapshot player = HomeSnapshot.capture( RaidProfile.name() );
		RaidResult result = RaidResult.compute( player, new ArrayList<HomeBuilding>(), false, new ArrayList<Integer>() );
		RaidReport report = RaidReport.of( player, result, bot.displayName() );
		report.attackerDeaths = new ArrayList<>();
		return report;
	}

	//*************************** 防御战结果回调 ***************************

	/**
	 * 迎战胜利（守住并清完 5 波）：pending 作废 + Q7 夺回（loss × 50% 逐项回补，钻石除外）
	 * + 防守成功条目 + 发放战斗星星（A8：固定 2 星，单次至多 2）。
	 */
	public static void onDefenseVictory(){
		RaidReport report = pendingReport();
		HomeData.markBotRaidResolved();   //无论战报是否可读都必须进入冷却
		if (report == null){
			HomeData.saveNow();
			return;
		}
		for (int i = 0; i < report.loss.length; i++){
			if (i == HomeSnapshot.RES_DIAMOND) continue;
			int amount = report.loss[i] / 2;
			if (amount > 0) HomeData.gain( HomeSnapshot.RES_KEYS[i], amount );
		}
		HomeData.awardBattleStars( VICTORY_STARS );
		RaidReport.recordBotDefenseWin( report.attacker, report.time );
		HomeData.saveNow();
	}

	/** 弃防（WndBotRaidAlert）：pending 应用（真人战报同一链路）；不发星。 */
	public static void onForfeit(){
		applyPending();
	}

	/** 防御战中大本营被毁：pending 应用；不发星（A8：被毁 = 0 星）。 */
	public static void onDefenseEnded(){
		applyPending();
	}

	private static void applyPending(){
		RaidReport report = pendingReport();
		HomeData.markBotRaidResolved();   //无论战报是否可读都必须进入冷却
		if (report == null){
			HomeData.saveNow();
			return;
		}
		report.applyLocally();   //建筑损坏/资源扣除/陷阱消耗/markDefenseUpdatePending（调用方负责 saveNow）
		HomeData.saveNow();
	}
}
