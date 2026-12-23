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

package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.GameSettings;
import com.watabou.utils.Point;

import java.util.Locale;

public class SPDSettings extends GameSettings {
	
	//Version info
	
	public static final String KEY_VERSION      = "version";
	
	public static void version( int value)  {
		put( KEY_VERSION, value );
	}
	
	public static int version() {
		return getInt( KEY_VERSION, 0 );
	}
	
	//Display
	
	private static final String KEY_SCENE_LIGHTING = "scene_lighting";

	public static boolean sceneLighting(){
		return getBoolean(KEY_SCENE_LIGHTING, true);
	}

	public static void sceneLighting(boolean enabled){
		put(KEY_SCENE_LIGHTING, enabled);
	}

	private static final String KEY_BOSS_INTRO_ANIMATIONS = "boss_intro_animations";

	public static boolean bossIntroAnimations(){
		return getBoolean(KEY_BOSS_INTRO_ANIMATIONS, true);
	}

	public static void bossIntroAnimations(boolean enabled){
		put(KEY_BOSS_INTRO_ANIMATIONS, enabled);
	}

	private static final String KEY_ADVANCED_ART = "advanced_art_enabled";

	public static boolean advancedArt(){
		return getBoolean(KEY_ADVANCED_ART, false);
	}

	public static void advancedArt(boolean enabled){
		put(KEY_ADVANCED_ART, enabled);
	}

	public static final String KEY_FULLSCREEN	= "fullscreen"; //used to hide navbars on mobile
	public static final String KEY_LANDSCAPE	= "force_landscape";
	public static final String KEY_ZOOM			= "zoom";
	public static final String KEY_BRIGHTNESS	= "brightness";
	public static final String KEY_GRID 	    = "visual_grid";
	public static final String KEY_CAMERA_FOLLOW= "camera_follow";
	public static final String KEY_SCREEN_SHAKE = "screen_shake";
	public static final String KEY_DAMAGE_DISPLAY = "damage_display";
	
	public static void fullscreen( boolean value ) {
		put( KEY_FULLSCREEN, value );
		
		ShatteredPixelDungeon.updateSystemUI();
	}
	
	public static boolean fullscreen() {
		return getBoolean( KEY_FULLSCREEN, true );
	}

	public static void landscape( boolean value ){
		put( KEY_LANDSCAPE, value );
		((ShatteredPixelDungeon)ShatteredPixelDungeon.instance).updateDisplaySize();
	}

	public static boolean landscape(){
		return getBoolean(KEY_LANDSCAPE, false);
	}
	
	public static void zoom( int value ) {
		put( KEY_ZOOM, value );
	}
	
	public static int zoom() {
		return getInt( KEY_ZOOM, 0 );
	}
	
	public static void brightness( int value ) {
		put( KEY_BRIGHTNESS, value );
		GameScene.updateFog();
	}
	
	public static int brightness() {
		return getInt( KEY_BRIGHTNESS, 0, -1, 1 );
	}
	
	public static void visualGrid( int value ){
		put( KEY_GRID, value );
		GameScene.updateMap();
	}
	
	public static int visualGrid() {
		return getInt( KEY_GRID, 0, -1, 2 );
	}

	public static void cameraFollow( int value ){
		put( KEY_CAMERA_FOLLOW, value );
	}

	public static int cameraFollow() {
		return getInt( KEY_CAMERA_FOLLOW, 4, 1, 4 );
	}

	public static void screenShake( int value ){
		put( KEY_SCREEN_SHAKE, value );
	}

	public static int screenShake() {
		return getInt( KEY_SCREEN_SHAKE, 2, 0, 4 );
	}

	//伤害显示模式（0=默认，1=RPG，2=掉落式）
	public static void damageDisplayMode( int value ) {
		put( KEY_DAMAGE_DISPLAY, value );
	}

	public static int damageDisplayMode() {
		return getInt( KEY_DAMAGE_DISPLAY, 0, 0, 2 );
	}
	
	//Interface

	private static final String KEY_TITLE_UI_OPTIMIZED = "title_ui_optimized";

	public static boolean titleUiOptimized(){
		return getBoolean(KEY_TITLE_UI_OPTIMIZED, false);
	}

	public static void titleUiOptimized(boolean value){
		put(KEY_TITLE_UI_OPTIMIZED, value);
	}


	public static final String KEY_UI_SIZE 	    = "full_ui";
	public static final String KEY_SCALE		= "scale";
	public static final String KEY_QUICK_SWAP	= "quickslot_swapper";
	public static final String KEY_FLIPTOOLBAR	= "flipped_ui";
	public static final String KEY_FLIPTAGS 	= "flip_tags";
	public static final String KEY_BARMODE		= "toolbar_mode";
	public static final String KEY_SLOTWATERSKIN= "quickslot_waterskin";
	public static final String KEY_SYSTEMFONT	= "system_font";
	public static final String KEY_VIBRATION    = "vibration";

	public static final String KEY_GAMES_SORT    = "games_sort";

	//0 = mobile, 1 = mixed (large without inventory in main UI), 2 = large
	public static void interfaceSize( int value ){
		put( KEY_UI_SIZE, value );
	}

	public static int interfaceSize(){
		int size = getInt( KEY_UI_SIZE, DeviceCompat.isDesktop() ? 2 : 0 );
		if (size > 0){
			//force mobile UI if there is not enough space for full UI
			float wMin = Game.width / PixelScene.MIN_WIDTH_FULL;
			float hMin = Game.height / PixelScene.MIN_HEIGHT_FULL;
			if (Math.min(wMin, hMin) < 2*Game.density){
				size = 0;
			}
		}
		return size;
	}

	public static void scale( int value ) {
		put( KEY_SCALE, value );
	}

	public static int scale() {
		return getInt( KEY_SCALE, 0 );
	}
	
	public static void quickSwapper(boolean value ){ put( KEY_QUICK_SWAP, value ); }
	
	public static boolean quickSwapper(){ return getBoolean( KEY_QUICK_SWAP, true); }
	
	public static void flipToolbar( boolean value) {
		put(KEY_FLIPTOOLBAR, value );
	}
	
	public static boolean flipToolbar(){ return getBoolean(KEY_FLIPTOOLBAR, false); }
	
	public static void flipTags( boolean value) {
		put(KEY_FLIPTAGS, value );
	}
	
	public static boolean flipTags(){ return getBoolean(KEY_FLIPTAGS, false); }
	
	public static void toolbarMode( String value ) {
		put( KEY_BARMODE, value );
	}
	
	public static String toolbarMode() {
		return getString(KEY_BARMODE, PixelScene.landscape() ? "GROUP" : "SPLIT");
	}

	public static void quickslotWaterskin( boolean value ){
		put( KEY_SLOTWATERSKIN, value);
	}

	public static boolean quickslotWaterskin(){
		return getBoolean( KEY_SLOTWATERSKIN, true );
	}

	public static void systemFont(boolean value){
		put(KEY_SYSTEMFONT, value);
	}

	public static boolean systemFont(){
		return getBoolean(KEY_SYSTEMFONT,
				(language() == Languages.CHI_SMPL || language() == Languages.CHI_TRAD
						|| language() == Languages.KOREAN || language() == Languages.JAPANESE));
	}

	public static void vibration(boolean value){
		put(KEY_VIBRATION, value);
	}

	public static boolean vibration(){
		return getBoolean(KEY_VIBRATION, true);
	}

	//宝可梦模式：宠物自动释放技能（默认关闭 = 只由玩家点击技能键释放）
	public static final String KEY_PET_AUTO_SKILL = "pet_auto_skill";

	public static void petAutoSkill(boolean value){
		put(KEY_PET_AUTO_SKILL, value);
	}

	public static boolean petAutoSkill(){
		return getBoolean(KEY_PET_AUTO_SKILL, false);
	}

	public static final String KEY_UNDO_BUTTON = "undo_button";

	//回撤功能开关（默认关闭）
	public static void undoButton(boolean value){
		put(KEY_UNDO_BUTTON, value);
	}

	public static boolean undoButton(){
		return getBoolean(KEY_UNDO_BUTTON, false);
	}

	public static final String KEY_MISCLICK_GUARD = "misclick_guard";

	//防误触开关（默认关闭）：开启后单击悬崖格不跳崖，需双击才跳
	public static void misclickGuard(boolean value){
		put(KEY_MISCLICK_GUARD, value);
	}

	public static boolean misclickGuard(){
		return getBoolean(KEY_MISCLICK_GUARD, false);
	}

	public static final String KEY_HARDER_AFFIX_CHALLENGE = "harder_affix_challenge";

	//更难的词条挑战（默认开启）：词条挑战模式下，普通/稀有怪物按楼层段增幅（6~9/11~14/16~19/21~24）
	public static void harderAffixChallenge(boolean value){
		put(KEY_HARDER_AFFIX_CHALLENGE, value);
	}

	public static boolean harderAffixChallenge(){
		return getBoolean(KEY_HARDER_AFFIX_CHALLENGE, true);
	}

	// 百词斩的效果偏好独立于永久徽章，旧玩家未手动关闭时沿用原效果。
	private static final String KEY_HUNDRED_AFFIX_EFFECT = "hundred_affix_effect";

	public static boolean hundredAffixEffect(){
		return getBoolean(KEY_HUNDRED_AFFIX_EFFECT, true);
	}

	public static void hundredAffixEffect(boolean enabled){
		put(KEY_HUNDRED_AFFIX_EFFECT, enabled);
	}

	public static final String KEY_GUIDE_REWORK = "guide_rework";

	//探险者手册改进（默认开启）：勾选后使用参考游戏风格的全屏指南；关闭恢复旧版平铺列表
	public static void guideRework(boolean value){
		put(KEY_GUIDE_REWORK, value);
	}

	public static boolean guideRework(){
		return getBoolean(KEY_GUIDE_REWORK, true);
	}

	public static final String KEY_HERO_GRID_UI = "hero_grid_ui";

	//人物界面优化（默认开启）：勾选后竖屏选人界面以两排网格显示全部职业，关闭则恢复底部横向滑动列表
	public static void heroGridUI(boolean value){
		put(KEY_HERO_GRID_UI, value);
	}

	public static boolean heroGridUI(){
		return getBoolean(KEY_HERO_GRID_UI, true);
	}

	public static final String KEY_DODGE_ANIM = "dodge_anim";

	//闪避动画（默认开启）：英雄纯闪避时播放「变透明+后挪半步」的程序动画，关闭则不播放
	public static void dodgeAnimation(boolean value){
		put(KEY_DODGE_ANIM, value);
	}

	public static boolean dodgeAnimation(){
		return getBoolean(KEY_DODGE_ANIM, true);
	}

	public static final String KEY_SNOWFIELD_ANIM_SPEED = "snowfield_anim_speed";

	//雪原动画加速（默认关闭）：开启后雪原系怪物（含BOSS）的攻击动画帧率 ×2（时长减半），
	//变怪物挑战中的雪山大脚怪 / 黑暗骑士兽人英雄形态同样生效；
	//不影响伤害、回合与其它动画（idle/run/die）。
	public static void snowfieldAnimSpeed(boolean value){
		put(KEY_SNOWFIELD_ANIM_SPEED, value);
	}

	public static boolean snowfieldAnimSpeed(){
		return getBoolean(KEY_SNOWFIELD_ANIM_SPEED, false);
	}

	/** 雪原怪物攻击动画帧率：开启「动画加速」时按 2 倍帧率（动画时长减半）。 */
	public static int snowfieldAttackAnimFPS(int baseFPS){
		return snowfieldAnimSpeed() ? baseFPS * 2 : baseFPS;
	}

	public static String gamesInProgressSort(){
		return getString(KEY_GAMES_SORT, "level");
	}

	public static void gamesInProgressSort(String value){
		put(KEY_GAMES_SORT, value);
	}

	//Game State
	
	public static final String KEY_LAST_CLASS	= "last_class";
	public static final String KEY_CHALLENGES	= "challenges";
	public static final String KEY_DOUBLE_HARD	= "challenges_double_hard";
	//观察者模式·超级AI 的独立开关（2026-10-31），与 DOUBLE_HARD 同款：不进普通 challenges 位
	public static final String KEY_SUPER_AI		= "challenges_super_ai";
	public static final String KEY_CUSTOM_SEED	= "custom_seed";
	public static final String KEY_LAST_DAILY	= "last_daily";
	public static final String KEY_LEGEND_TALENTS = "legend_talents";
	//菜鸟模式（2026-11-11）：融合原新手模式（KEY_INTRO 作废）。设定沿用新手模式：
	//①第 1 层入口门藏不藏 ②Hunger 教程期免饿 ③WndGame 继续按钮灰不灰 ④教程引导分支。
	//仅主线普通局生效（观察者/宝可梦/地牢之弈/自定义种子不吃）；新手前 3 局强制开启无法取消。
	public static final String KEY_ROOKIE		= "rookie";
	//无尽模式（2026-10-25）：角色选择界面齿轮菜单里的开关，跨局保留，只在新开局的 Dungeon.init 生效
	public static final String KEY_ENDLESS		= "endless";
	//娱乐挑战（2026-11-21）：独立位掩码，与普通挑战的 KEY_CHALLENGES 完全隔离。
	//隔离原因：娱乐挑战不计入 activeChallenges()，不改变 1.25^n 分数倍率、菜鸟 7 项上限与随机挑战数量。
	public static final String KEY_FUN_CHALLENGES	= "fun_challenges";

	public static final String KEY_SUPPORT_NAGGED= "support_nagged";
	public static final String KEY_VICTORY_NAGGED= "victory_nagged";
	public static final String KEY_VAULT_INJURE_WARNS = "vault_injure_warns";
	//更新公告弹窗：记录上次已弹过的公告版本号，避免同一版本重复弹出
	public static final String KEY_ANNOUNCEMENT_SEEN = "announcement_seen";
	
	//========== 菜鸟模式（2026-11-11）==========

	public static void rookie( boolean value ) {
		put( KEY_ROOKIE, value );
	}

	public static boolean rookie() {
		return getBoolean( KEY_ROOKIE, false );
	}

	/**
	 * 菜鸟模式有效状态（局外口径）：设置开启 或 新手前 3 局强制。
	 * 强制口径 = 排行榜完整结束的局数（死亡/通关都算，强退不算）< 3。
	 * 观察者模式直接视为关闭（菜鸟只限主线）。
	 */
	public static boolean rookieActive() {
		if (SpectatorMode.active) return false;
		if (rookie()) return true;
		Rankings.INSTANCE.load();	//幂等：已加载直接返回
		return Rankings.INSTANCE.totalNumber < 3;
	}

	public static boolean intro() {
		//菜鸟模式融合（2026-11-11）：intro 现在只是菜鸟模式的视图开关，管着全部教程行为：
		//①第 1 层入口门藏不藏（RegularPainter）②Hunger 教程期免饿 ③WndGame 继续按钮灰不灰
		//④WelcomeScene/HeroSelectScene 的教程分支。
		//局内读 Dungeon.rookie 快照（局中改设置不影响当局），局外用有效菜鸟状态。
		if (SpectatorMode.active) return false;
		if (Dungeon.hero != null) return Dungeon.rookie;
		return rookieActive();
	}

	//繁花战火世界：本设备是否已经历过"首次进入"（首次到达第16层）。
	//未经历过则第一次到达第16层必定进入新地图(100%)；之后所有存档恢复50%种子判定。
	public static final String KEY_FLOWER_WAR_FIRST = "flower_war_first";

	public static void flowerWarFirst( boolean value ) {
		put( KEY_FLOWER_WAR_FIRST, value );
	}

	public static boolean flowerWarFirst() {
		return getBoolean( KEY_FLOWER_WAR_FIRST, false );
	}

	//传说天赋开关：仅影响新建存档，已创建的存档不受影响(读旧档时缺省视为启用)
	public static void legendTalents( boolean value ) {
		put( KEY_LEGEND_TALENTS, value );
	}

	public static boolean legendTalents() {
		return getBoolean( KEY_LEGEND_TALENTS, true );
	}

	//传说天赋切屏修复（2026-11-15，默认开启）：
	//选择传说天赋期间切屏（切后台/锁屏/场景重建/读档）时，原样保留当前 3 个选项、
	//已刷新结果与刷新次数，不再消失或重新随机；关闭则恢复旧表现（重建时重新随机，
	//福星 2500 层的奖励性额外选择没有补弹逻辑，会直接消失）。
	public static final String KEY_LEGEND_SWITCH_FIX = "legend_switch_fix";

	public static void legendSwitchFix( boolean value ) {
		put( KEY_LEGEND_SWITCH_FIX, value );
	}

	public static boolean legendSwitchFix() {
		return getBoolean( KEY_LEGEND_SWITCH_FIX, true );
	}

	//传说天赋选择页抽卡动画（0=A 翻牌揭晓，1=B 星尘召唤，2=C 星轨发牌，3=原版列表无动画；默认 B）
	public static final String KEY_LEGEND_CARD_ANIM = "legend_card_anim";

	public static void legendCardAnim( int value ) {
		put( KEY_LEGEND_CARD_ANIM, value );
	}

	public static int legendCardAnim() {
		return getInt( KEY_LEGEND_CARD_ANIM, 1, 0, 3 );
	}

	//超级饰品开关（2026-10-29）：默认关闭；仅正常模式击败克苏鲁后可开；只影响新局
	public static final String KEY_SUPER_TRINKETS = "super_trinkets";

	public static void superTrinkets( boolean value ){
		put( KEY_SUPER_TRINKETS, value );
	}

	public static boolean superTrinkets(){
		return getBoolean( KEY_SUPER_TRINKETS, false );
	}

	//设置页「解锁全图鉴」按钮：默认未点击（按钮可见）；点击一次后置位，按钮不再显示
	public static final String KEY_CATALOG_UNLOCK_USED = "catalog_unlock_used";

	public static void catalogUnlockUsed( boolean value ) {
		put( KEY_CATALOG_UNLOCK_USED, value );
	}

	public static boolean catalogUnlockUsed() {
		return getBoolean( KEY_CATALOG_UNLOCK_USED, false );
	}

	//观察者防守模式：启用加速。
	//开＝非战斗时AI每回合自动行动，进战斗后改为一回合一回合；关＝每一回合都要玩家按「下一回合」。
	public static final String KEY_SPECTATOR_ACCELERATE = "spectator_accelerate";

	public static void spectatorAccelerate( boolean value ) {
		put( KEY_SPECTATOR_ACCELERATE, value );
	}

	public static boolean spectatorAccelerate() {
		return getBoolean( KEY_SPECTATOR_ACCELERATE, true );
	}

	//观察者防守模式：自动跑局（2026-10-11）。
	//开＝无人值守连续刷 AUTO_RUN_LIMIT 局（战斗自动放行 / 求情自动按不给 / 结束自动重开 /
	//超时强制收尾），用来拿每局日志做 AI 行为统计。默认关。
	public static final String KEY_SPECTATOR_AUTORUN = "spectator_autorun";

	public static void spectatorAutoRun( boolean value ) {
		put( KEY_SPECTATOR_AUTORUN, value );
	}

	public static boolean spectatorAutoRun() {
		return getBoolean( KEY_SPECTATOR_AUTORUN, false );
	}

	//观察者防守模式：能量进度的**本地镜像**（玩家口径 2026-10-08「切屏不该把上限重置」）。
	//存档里那份（SpectatorMode.storeInBundle）只在读写档时生效；切屏/进程重启/场景重建都可能
	//让静态字段归零。这里用一行字符串把进度即时存进设置，重进模式时按存档存在与否读回。
	//格式：energy|turns|hurt|cap|capDepth|capThis|phase2(0/1)|etrap
	public static final String KEY_SPECTATOR_PROGRESS = "spectator_progress";

	public static void spectatorProgress( String value ) {
		put( KEY_SPECTATOR_PROGRESS, value );
	}

	public static String spectatorProgress() {
		return getString( KEY_SPECTATOR_PROGRESS, "" );
	}


	//观察者防守模式：配装（Loadout）的**本地镜像**。配装发生在大厅（此时还没有本局存档），
	//所以必须先把选择即时存进设置，切屏/重进模式才不丢；存档里那份（SpectatorLoadout.store）
	//随第 99 槽一起走，续档时以存档为准。
	//格式：tier=mob,mob:trap,trap|tier=...（mob/trap 用类的 simpleName）
	public static final String KEY_SPECTATOR_LOADOUT = "spectator_loadout";

	public static void spectatorLoadout( String value ) {
		put( KEY_SPECTATOR_LOADOUT, value );
	}

	public static String spectatorLoadout() {
		return getString( KEY_SPECTATOR_LOADOUT, "" );
	}

	public static void lastClass( int value ) {
		put( KEY_LAST_CLASS, value );
	}
	
	public static int lastClass() {
		return getInt( KEY_LAST_CLASS, 0, 0, 3 );
	}
	
	public static void challenges( int value ) {
		put( KEY_CHALLENGES, value );
	}

	public static int challenges() {
		//观察者模式专属的 DOUBLE_HARD 位**不进这一项**（2026-10-28 玩家口径「取消勾选无效」）：
		//旧版把它混存在 challenges 里，普通模式挑战页根本不列这一项 → 取消不掉，图标永远是亮的。
		//这里读出来就剥掉，老存档里留下的这一位自然失效。
		return getInt( KEY_CHALLENGES, 0, 0, Challenges.MAX_VALUE ) & ~Challenges.DOUBLE_HARD;
	}

	/** 观察者模式·双重困难的独立开关（旧存档靠 challenges 里的老位迁移，见 {@link #doubleHard()}）。 */
	public static void doubleHard( boolean value ) {
		put( KEY_DOUBLE_HARD, value );
	}

	public static boolean doubleHard() {
		return getBoolean( KEY_DOUBLE_HARD,
				(getInt( KEY_CHALLENGES, 0, 0, Challenges.MAX_VALUE ) & Challenges.DOUBLE_HARD) != 0 );
	}

	/** 观察者模式·超级AI 的独立开关（2026-10-31）。 */
	public static void superAI( boolean value ) {
		put( KEY_SUPER_AI, value );
	}

	public static boolean superAI() {
		return getBoolean( KEY_SUPER_AI, false );
	}

	public static void endless( boolean value ){
		put( KEY_ENDLESS, value );
	}

	public static boolean endless(){
		return getBoolean( KEY_ENDLESS, false );
	}

	//娱乐挑战（2026-11-21）：独立存储；观察者 等模式在 Dungeon.init 里统一剥离，这里只做位掩码钳制。
	public static void funChallenges( int value ) {
		put( KEY_FUN_CHALLENGES, value & Challenges.FUN_ALL );
	}

	public static int funChallenges() {
		return getInt( KEY_FUN_CHALLENGES, 0, 0, Challenges.FUN_ALL ) & Challenges.FUN_ALL;
	}

	public static void customSeed( String value ){
		put( KEY_CUSTOM_SEED, value );
	}

	public static String customSeed() {
		return getString( KEY_CUSTOM_SEED, "", 20);
	}

	//种子工具（查种 / 种子分析，2026-10-12）：与参照包《魔绫的像素地牢》口径一致
	//（默认深度 8、查询模式 = 完全匹配、不查子层）；「挑战代码」直接复用上面的「挑战」设置。
	public static final String KEY_SEEDFINDER_FLOORS = "seedfinder_floors";
	public static final String KEY_SEEDITEMS_TEXT    = "seedfinder_items_text";
	public static final String KEY_SEEDFINDER_COND   = "seedfinder_condition";
	public static final String KEY_SEEDFINDER_BRANCH = "seedfinder_branch";

	public static void seedfinderFloors( int value ) {
		put( KEY_SEEDFINDER_FLOORS, value );
	}

	public static int seedfinderFloors() {
		return getInt( KEY_SEEDFINDER_FLOORS, 8, 1, 30 );
	}

	/** 查种输入框的“上次内容”记忆（同参照包 remember_seeditems_text）。默认值 = 查种结果页的 initial_value。 */
	public static void seeditemsText( String value ) {
		put( KEY_SEEDITEMS_TEXT, value );
	}

	public static String seeditemsText() {
		return getString( KEY_SEEDITEMS_TEXT, "15floor end\n" );
	}

	/** 查询模式：true = 模糊搜寻（命中任意物品即可），false = 完全匹配（必须全部命中）。 */
	public static void seedfinderConditionANY( boolean value ) {
		put( KEY_SEEDFINDER_COND, value );
	}

	public static boolean seedfinderConditionANY() {
		return getBoolean( KEY_SEEDFINDER_COND, false );
	}

	/** 子层搜查模式：开启后连带检查子层（支线层）内容。 */
	public static void seedfinderBranch( boolean value ) {
		put( KEY_SEEDFINDER_BRANCH, value );
	}

	public static boolean seedfinderBranch() {
		return getBoolean( KEY_SEEDFINDER_BRANCH, false );
	}

	public static void lastDaily( long value ){
		put( KEY_LAST_DAILY, value );
	}

	public static long lastDaily() {
		return getLong( KEY_LAST_DAILY, 0);
	}

	public static void supportNagged( boolean value ) {
		put( KEY_SUPPORT_NAGGED, value );
	}

	public static boolean supportNagged() {
		return getBoolean(KEY_SUPPORT_NAGGED, false);
	}

	public static void victoryNagged( boolean value ) {
		put( KEY_VICTORY_NAGGED, value );
	}

	public static boolean victoryNagged() {
		return getBoolean(KEY_VICTORY_NAGGED, false);
	}

	public static void announcementSeen( String value ) {
		put( KEY_ANNOUNCEMENT_SEEN, value );
	}

	public static String announcementSeen() {
		return getString( KEY_ANNOUNCEMENT_SEEN, "" );
	}

	public static void vaultInjureWarns( int value ) {
		put( KEY_VAULT_INJURE_WARNS, value );
	}

	public static int vaultInjureWarns() {
		return getInt(KEY_VAULT_INJURE_WARNS, 0);
	}

	//Input

	public static final String KEY_CONTROLLER_SENS  = "controller_sens";
	public static final String KEY_MOVE_SENS        = "move_sens";

	public static void controllerPointerSensitivity( int value ){
		put( KEY_CONTROLLER_SENS, value );
	}

	public static int controllerPointerSensitivity(){
		return getInt(KEY_CONTROLLER_SENS, 5, 1, 10);
	}

	public static void movementHoldSensitivity( int value ){
		put( KEY_MOVE_SENS, value );
	}

	public static int movementHoldSensitivity(){
		return getInt(KEY_MOVE_SENS, 3, 0, 4);
	}

	//Connectivity

	public static final String KEY_NEWS     = "news";
	public static final String KEY_UPDATES	= "updates";
	public static final String KEY_BETAS	= "betas";
	public static final String KEY_WIFI     = "wifi";

	public static final String KEY_NEWS_LAST_READ = "news_last_read";

	public static void news(boolean value){
		put(KEY_NEWS, value);
	}

	public static boolean newsDefault = true;

	public static boolean news(){
		return getBoolean(KEY_NEWS, newsDefault);
	}

	public static void updates(boolean value){
		put(KEY_UPDATES, value);
	}

	public static boolean updates(){
		return getBoolean(KEY_UPDATES, true);
	}

	public static void betas(boolean value){
		put(KEY_BETAS, value);
	}

	public static boolean betas(){
		return getBoolean(KEY_BETAS, Game.version.contains("BETA") || Game.version.contains("RC"));
	}

	public static void WiFi(boolean value){
		put(KEY_WIFI, value);
	}

	public static boolean WiFi(){
		return getBoolean(KEY_WIFI, true);
	}

	//统计埋点（2026-11-16）：默认开启，关闭时由 Telemetry 清空未上传队列
	public static final String KEY_TELEMETRY      = "telemetry";
	public static final String KEY_TELEMETRY_ANON = "telemetry_anon_id";
	public static final String KEY_TELEMETRY_FOLDER = "telemetry_upload_folder";
	/** 2026-11-30：延迟上报的开局事件（真正开局后才入队，开档即删直接丢弃）。 */
	public static final String KEY_TELEMETRY_PENDING_CLASS = "telemetry_pending_class";
	public static final String KEY_TELEMETRY_PENDING_SLOT = "telemetry_pending_slot";

	public static void telemetry(boolean value){
		put(KEY_TELEMETRY, value);
	}

	public static boolean telemetry(){
		return getBoolean(KEY_TELEMETRY, true);
	}

	public static String telemetryAnonId(){
		return getString(KEY_TELEMETRY_ANON, "");
	}

	public static void telemetryAnonId(String id){
		put(KEY_TELEMETRY_ANON, id == null ? "" : id);
	}

	//按月分目录后，记录本月上次成功使用的目录，列举失败时兜底
	public static String telemetryUploadFolder(){
		return getString(KEY_TELEMETRY_FOLDER, "");
	}

	public static void telemetryUploadFolder(String folder){
		put(KEY_TELEMETRY_FOLDER, folder == null ? "" : folder);
	}

	/** 2026-11-30：延迟上报的开局事件 JSON（空串 = 没有待上报的开局）。 */
	public static String telemetryPendingClass(){
		return getString(KEY_TELEMETRY_PENDING_CLASS, "");
	}

	public static void telemetryPendingClass(String json){
		put(KEY_TELEMETRY_PENDING_CLASS, json == null ? "" : json);
	}

	/** 暂存开局所属的存档槽（删档时用来判断是不是"开了就删"）。 */
	public static int telemetryPendingSlot(){
		return getInt(KEY_TELEMETRY_PENDING_SLOT, -1);
	}

	public static void telemetryPendingSlot(int slot){
		put(KEY_TELEMETRY_PENDING_SLOT, slot);
	}

	public static void newsLastRead(long lastRead){
		put(KEY_NEWS_LAST_READ, lastRead);
	}

	public static long newsLastRead(){
		return getLong(KEY_NEWS_LAST_READ, 0);
	}

	//Audio
	
	public static final String KEY_MUSIC		= "music";
	public static final String KEY_MUSIC_VOL    = "music_vol";
	public static final String KEY_SOUND_FX		= "soundfx";
	public static final String KEY_SFX_VOL      = "sfx_vol";
	public static final String KEY_IGNORE_SILENT= "ignore_silent";
	public static final String KEY_MUSIC_BG     = "music_bg";
	
	public static void music( boolean value ) {
		Music.INSTANCE.enable( value );
		put( KEY_MUSIC, value );
	}
	
	public static boolean music() {
		return getBoolean( KEY_MUSIC, true );
	}
	
	public static void musicVol( int value ){
		Music.INSTANCE.volume(value*value/100f);
		put( KEY_MUSIC_VOL, value );
	}
	
	public static int musicVol(){
		return getInt( KEY_MUSIC_VOL, 10, 0, 10 );
	}
	
	public static void soundFx( boolean value ) {
		Sample.INSTANCE.enable( value );
		put( KEY_SOUND_FX, value );
	}
	
	public static boolean soundFx() {
		return getBoolean( KEY_SOUND_FX, true );
	}
	
	public static void SFXVol( int value ) {
		Sample.INSTANCE.volume(value*value/100f);
		put( KEY_SFX_VOL, value );
	}
	
	public static int SFXVol() {
		return getInt( KEY_SFX_VOL, 10, 0, 10 );
	}

	public static void ignoreSilentMode( boolean value ){
		put( KEY_IGNORE_SILENT, value);
		Game.platform.setHonorSilentSwitch(!value);
	}

	public static boolean ignoreSilentMode(){
		return getBoolean( KEY_IGNORE_SILENT, false);
	}

	public static void playMusicInBackground( boolean value ){
		put( KEY_MUSIC_BG, value);
	}

	public static boolean playMusicInBackground(){
		return getBoolean( KEY_MUSIC_BG, true);
	}
	
	//Languages
	
	public static final String KEY_LANG         = "language";
	
	public static void language(Languages lang) {
		put( KEY_LANG, lang.code());
	}
	
	public static Languages language() {
		String code = getString(KEY_LANG, null);
		if (code == null){
			return Languages.matchLocale(Locale.getDefault());
		} else {
			return Languages.matchCode(code);
		}
	}

	//Window management (desktop only atm)
	
	public static final String KEY_WINDOW_WIDTH     = "window_width";
	public static final String KEY_WINDOW_HEIGHT    = "window_height";
	public static final String KEY_WINDOW_MAXIMIZED = "window_maximized";
	public static final String KEY_FULLSCREEN_MONITOR = "fullscreen_monitor";

	public static void windowResolution( Point p ){
		put(KEY_WINDOW_WIDTH, p.x);
		put(KEY_WINDOW_HEIGHT, p.y);
	}
	
	public static Point windowResolution(){
		return new Point(
				getInt( KEY_WINDOW_WIDTH, 800, 720, Integer.MAX_VALUE ),
				getInt( KEY_WINDOW_HEIGHT, 600, 400, Integer.MAX_VALUE ));
	}
	
	public static void windowMaximized( boolean value ){
		put( KEY_WINDOW_MAXIMIZED, value );
	}
	
	public static boolean windowMaximized(){
		return getBoolean( KEY_WINDOW_MAXIMIZED, false );
	}

	public static void fulLScreenMonitor( int value ){
		put( KEY_FULLSCREEN_MONITOR, value);
	}

	public static int fulLScreenMonitor(){
		return getInt( KEY_FULLSCREEN_MONITOR, 0 );
	}
}
