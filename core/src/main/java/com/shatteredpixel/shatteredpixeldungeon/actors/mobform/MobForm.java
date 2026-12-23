/*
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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobform;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChooseMobForm;
import com.watabou.noosa.Game;
import com.watabou.utils.Callback;

import java.util.List;

/**
 * 变怪物挑战——门面（对外唯一入口）。
 *
 * 硬门槛：所有对外行为必须经 {@link #isActive()} 或 {@link #isTransformed(Hero)} 判定；
 * 非本挑战运行时零行为变化（观察者模式强制 challenges=0，天然不共存）。
 */
public class MobForm {

	private MobForm(){}

	/** 本挑战是否激活。 */
	public static boolean isActive(){
		return Dungeon.isChallenged( Challenges.MOB_FORM );
	}

	/** 当前状态；未创建/旧档返回 null（供高频路径调用，不产生副作用）。 */
	public static MobFormState stateOrNull( Hero hero ){
		return hero == null ? null : hero.mobForm;
	}

	/** 取状态，不存在则创建（仅在事件路径调用：初始选择 / 夺魂 / 节点触发等）。 */
	public static MobFormState state( Hero hero ){
		if (hero == null){
			return null;
		}
		if (hero.mobForm == null){
			hero.mobForm = new MobFormState();
		}
		return hero.mobForm;
	}

	/** 是否已变形（挑战激活 && 当前有形态）。 */
	public static boolean isTransformed( Hero hero ){
		MobFormState s = stateOrNull( hero );
		return s != null && s.transformed() && isActive();
	}

	/** 当前形态的枚举名；未变形返回 null。 */
	public static String kindName( Hero hero ){
		MobFormState s = stateOrNull( hero );
		return s == null ? null : s.kind;
	}

	/** 当前形态（MobKind）；非本挑战/未变形返回 null（高频挂钩路径，只读不建状态）。 */
	public static MobKind currentKind( Hero hero ){
		if (!isActive()){
			return null;
		}
		return MobKind.fromName( kindName( hero ) );
	}

	/**
	 * 当前形态锁定的武器槽（2026-10-25 武器槽统一）：
	 * 黑暗之剑 / 臻冰之棒 / 雪原哥布林木棒 / 雪原哥布林长矛。
	 * 锁定 = 本形态内不可手动卸下、不可丢弃；投掷另由 {@link #isForcedMainWeapon} 决定。
	 */
	public static boolean isLockedWeaponSlot( Hero hero, Object item ){
		if (!isActive() || hero == null || item == null){
			return false;
		}
		MobKind kind = currentKind( hero );
		if (kind == MobKind.DARK_KNIGHT_ORC){
			return item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkKnightSword;
		}
		if (kind == MobKind.SNOW_MOUNTAIN_BIGFOOT){
			return item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HailIceRod;
		}
		if (kind == MobKind.SNOW_GOBLIN_CLUB){
			return item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WoodenClub
					&& ((com.shatteredpixel.shatteredpixeldungeon.items.Item) item).mobFormBound;
		}
		if (kind == MobKind.SNOW_GOBLIN_SPEAR){
			//长矛：槽位锁定，但保留“长矛投掷/有备无患”的投掷能力（投出落地销毁）
			return item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PlainSpear
					&& ((com.shatteredpixel.shatteredpixeldungeon.items.Item) item).mobFormBound;
		}
		return false;
	}

	/**
	 * 当前形态强制武器中“不可投掷”的那批（黑暗之剑/臻冰之棒/木棒）。
	 * 否则会在背包外留下本体，而形态兜底又补发一把，形成"扔出/卸下无限刷武器"。
	 * 雪原哥布林长矛按既有设计允许投掷（落地销毁）。
	 */
	public static boolean isForcedMainWeapon( Hero hero, Object item ){
		if (!isLockedWeaponSlot( hero, item )){
			return false;
		}
		MobKind kind = currentKind( hero );
		return kind != MobKind.SNOW_GOBLIN_SPEAR;
	}

	/** 该形态是否会强制占用武器槽（用于变形收尾时决定是否恢复暂存原武器）。 */
	public static boolean kindForcesWeapon( MobKind kind ){
		return kind == MobKind.DARK_KNIGHT_ORC
				|| kind == MobKind.SNOW_MOUNTAIN_BIGFOOT
				|| kind == MobKind.SNOW_GOBLIN_CLUB
				|| kind == MobKind.SNOW_GOBLIN_SPEAR;
	}

	/**
	 * 怪物天赋总点数（2级起每级1点，与职业天赋同节奏）。
	 * 2026-10-14 池重构：**低阶池（LOW）形态天赋点上限 -2**（初始/中阶/高阶不变）。
	 * 2026-11-08 玩家口径：小能量史莱姆不受 -2 限制（它多在 1 级初始形态就被选中，
	 * 否则 1~3 级升级永远拿不到天赋点）；其余低阶形态维持原规则。
	 * 上限按「当前形态所属池」实时计算 → 变形退款后按新形态池重算。
	 */
	public static int totalPoints( Hero hero ){
		if (hero == null){
			return 0;
		}
		int base = Math.max( 0, hero.lvl - 1 );
		MobKind kind = currentKind( hero );
		if (kind != null && kind.pool == MobKind.Pool.LOW && kind != MobKind.SMALL_ENERGY_SLIME){
			base = Math.max( 0, base - 2 );
		}
		return base;
	}

	/** 怪物天赋剩余可用点 = 总点数 - 已投（未建状态按已投0计，不产生副作用）。 */
	public static int unspentPoints( Hero hero ){
		MobFormState s = stateOrNull( hero );
		return totalPoints( hero ) - (s == null ? 0 : s.spentPoints());
	}

	/**
	 * 变形应用（初始选择 / 8·15·30 节点共用入口）。
	 * 流程：退款旧天赋 → 记录新形态 → 模型刷新（HeroSprite 变身分支）→
	 *       属性重算（updateHT 基础式替换）→ HP 按原比例保留（防"变形=回血"）→ 演出+日志。
	 */
	public static void transformTo( Hero hero, MobKind kind ){
		if (hero == null || kind == null || !isActive()){
			return;
		}
		MobFormState s = state( hero );
		if (s == null){
			return;
		}

		//2026-10-25 武器槽统一：旧档暂存武器先迁入背包并打标记（防双份序列化）
		MobFormGear.migrateLegacyStash( hero, s );

		//黑暗骑士兽人：离开该形态时快照黑暗之剑状态并卸下（原武器已在背包中暂存）
		MobKind oldKind = MobKind.fromName( s.kind );
		if (oldKind == MobKind.DARK_KNIGHT_ORC && kind != MobKind.DARK_KNIGHT_ORC){
			unequipDarkSword( hero, s );
		}
		//雪山大脚怪（2026-10-19）：离开该形态时卸下「臻冰之棒」（原武器已在背包中暂存）
		if (oldKind == MobKind.SNOW_MOUNTAIN_BIGFOOT && kind != MobKind.SNOW_MOUNTAIN_BIGFOOT){
			unequipHailIceRod( hero, s );
		}

		//变形退款：旧形态天赋作废、点数全额退还（可在新树重分配；总点数=等级-1 不变）
		int refunded = s.spentPoints();
		s.clearTalents();
		//（oldKind 已在函数开头取出：雪原哥布林的装备回收/黑暗之剑归还都需要旧形态）
		s.kind = kind.name();

		//形态追踪器：重置形态专属状态（盾池/闪避衰减），同步飞行与免疫清理
		MobFormTracker.onTransform( hero, kind );

		//主动技能装置：确保在背包中（技能树随形态变化，装置本身长期保留）
		ensureSkillItem( hero );

		//装备发放/回收（雪原哥布林三形态：石头 / 木棒 / 普通长矛；旧形态绑定武器先回收）
		MobFormGear.onTransform( hero, oldKind, kind );

		//黑暗骑士兽人：形态被动——武器被永久替换为黑暗之剑（不可卸下/不可消除）
		if (kind == MobKind.DARK_KNIGHT_ORC){
			equipDarkSword( hero, s );
		}

		//雪山大脚怪（2026-10-19）：形态被动——武器被卸下替换为「臻冰之棒」（不可卸下/不可消除）
		if (kind == MobKind.SNOW_MOUNTAIN_BIGFOOT){
			equipHailIceRod( hero, s );
		}

		//2026-10-25 武器槽统一：若新形态不强制占用武器槽，则把之前暂存的原武器装回；
		//若新形态仍强制武器，原武器继续留在背包（带 mobFormStashed 标记），
		//待离开最后一个强制形态时再恢复。
		if (!kindForcesWeapon( kind )){
			MobFormGear.restoreStashed( hero );
		}

		//模型刷新
		refreshSprite( hero );

		//左下角头像同步为怪物贴图（HeroSprite.avatar 的变身分支；场景未就绪时内部自动跳过）
		com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.updateAvatar();

		//属性刷新：HT 基础式变化 → 重算；HP 按比例保留（至少 1 点）
		int oldHT = Math.max( 1, hero.HT );
		float ratio = (float)hero.HP / oldHT;
		hero.updateHT( false );
		hero.HP = Math.max( 1, Math.min( hero.HT, Math.round( hero.HT * ratio ) ) );

		//演出与日志
		if (hero.sprite != null){
			hero.sprite.operate( hero.pos );
		}
		GLog.p( "你变成了「" + kind.cnName + "」" );
		if (refunded > 0){
			GLog.i( "已退还 " + refunded + " 点怪物天赋点，可在天赋页重新分配" );
		}
	}

	/** 幂等刷新英雄模型（变形/复活用；未变形不动作）。 */
	public static void refreshSprite( Hero hero ){
		if (hero == null){
			return;
		}
		//2026-10-25 武器槽统一：读档/复活时把旧档暂存武器迁入背包并打标记
		MobFormGear.migrateLegacyStash( hero, stateOrNull( hero ) );
		//旧档/异常档：当前形态不占用武器槽时，立即把暂存原武器装回
		MobKind curKind = currentKind( hero );
		if (curKind == null || !kindForcesWeapon( curKind )){
			MobFormGear.restoreStashed( hero );
		}
		//狙击守卫：读档/复活时若正处于战斗中，补初始化本场投掷计数器
		if (curKind == MobKind.SNIPER_GUARD
				&& MobFormTracker.inFightOf( hero )){
			MobTalentFuncs.ensureSniperCombat( hero );
		}
		//黑暗骑士兽人：兜底确保黑暗之剑已装备（读档/复活/变形后）
		ensureDarkSword( hero );
		//雪山大脚怪：兜底确保臻冰之棒已装备（读档/复活/变形后）
		ensureHailIceRod( hero );
		if (hero.sprite == null){
			return;
		}
		MobFormState s = stateOrNull( hero );
		if (s == null || !s.transformed()){
			return;
		}
		if (hero.sprite instanceof com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite){
			((com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) hero.sprite).updateArmor();
		}
	}

	/**
	 * 主动技能装置兜底补发（变形/读档后缺失时；DESIGN §9.4）。
	 * 背包满或背包被夺（LostInventory）时本次跳过，下次回合再试（不落地，防重复生成）。
	 */
	public static void ensureSkillItem( Hero hero ){
		if (hero == null || !isActive() || hero.belongings == null){
			return;
		}
		if (hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory.class ) != null){
			return;
		}
		if (hero.belongings.getItem( com.shatteredpixel.shatteredpixeldungeon.items.MobSkillItem.class ) != null){
			return;
		}
		com.shatteredpixel.shatteredpixeldungeon.items.MobSkillItem item =
				new com.shatteredpixel.shatteredpixeldungeon.items.MobSkillItem();
		item.identify();
		item.collect( hero.belongings.backpack );
	}

	// ———————— 选择入口（初始 / 8·15·30 节点） ————————

	/**
	 * 第1层初始选择入口（GameScene 楼层块调用）。
	 * 未变形即会补弹（必选窗不可取消；强退后重进第1层会再次弹出）。
	 */
	public static void maybeShowInitial( Hero hero ){
		if (hero == null || !isActive()){
			return;
		}
		final MobFormState s = state( hero );
		if (s == null || s.triggeredInitial || s.transformed()){
			return;
		}
		//防重入：场景中已有变形选择窗时不再叠加（进层块与场景重建补检双入口同帧触发时兜底；
		//重复叠加会导致"确认后顶层关闭、底层残留"，表现为选完怪物页面不消失）
		if (com.shatteredpixel.shatteredpixeldungeon.windows.WndChooseMobForm.isShown()){
			return;
		}
		GameScene.show( new WndChooseMobForm( "选择变形怪物", MobFormPool.initialCandidates(),
				new WndChooseMobForm.ChoiceListener(){
					@Override
					public void onChosen( MobKind kind ){
						s.triggeredInitial = true;
						transformTo( hero, kind );
					}
				} ) );
	}

	/** 与传说天赋窗次序：同层先弹传说窗时调用，把初始选择挂起（其关闭后由 maybeShowPendingInitial 补弹）。
	 *  必须用 state()（不存在则创建）：混沌地牢第1层刚进层时 hero.mobForm 为 null，
	 *  若用 stateOrNull 会导致挂起标记丢失 → 传说窗关闭后补弹查不到状态 → 变形选择窗永不弹出。 */
	public static void deferInitial( Hero hero ){
		if (hero == null){
			return;
		}
		MobFormState s = state( hero );
		if (!s.triggeredInitial && !s.transformed()){
			s.pendingInitial = true;
		}
	}

	/** 补弹挂起的初始选择（传说天赋窗关闭路径调用；无挂起则无动作）。
	 *  2026-10-13 审计加固：已有变形选择窗在屏时保留挂起标记（等下次补弹入口），
	 *  避免"清了标记但 maybeShowInitial 因 isShown 防重入拒弹"导致初始窗永久丢失。 */
	public static void maybeShowPendingInitial( Hero hero ){
		if (hero == null || !isActive()){
			return;
		}
		MobFormState s = stateOrNull( hero );
		if (s == null || !s.pendingInitial){
			return;
		}
		//已处理/已变形：清掉挂起标记（不再需要）
		if (s.triggeredInitial || s.transformed()){
			s.pendingInitial = false;
			return;
		}
		//已有变形选择窗在屏：保留挂起标记，等窗口关闭后的补弹入口再来
		if (com.shatteredpixel.shatteredpixeldungeon.windows.WndChooseMobForm.isShown()){
			return;
		}
		s.pendingInitial = false;
		maybeShowInitial( hero );
	}

	/** 升级时检查当前档位，灵魂不足时保留选择机会。 */
	public static void maybeTriggerNode( Hero hero, int lvl ){
		if (hero == null || !isActive()){
			return;
		}
		MobFormState s = state( hero );
		if (!s.transformed()){
			rescueInitial( hero );
			return;
		}
		checkDueNode( hero, s, lvl, true );
	}

	/** 进层或重建场景时补检，未达门槛时保持静默。 */
	public static void maybeCheckDueNodeOnFloor( Hero hero ){
		if (isTransformed( hero )){
			checkDueNode( hero, hero.mobForm, hero.lvl, false );
		}
	}

	private static void checkDueNode( Hero hero, MobFormState s, int lvl, boolean notify ){
		int tier = dueNode( s, lvl );
		if (tier == 0){
			return;
		}
		List<MobKind> candidates = MobFormPool.nodeCandidates( s, tier );
		if (!candidates.isEmpty()){
			showNodeWindow( hero, tier, candidates );
		} else if (notify && tier == 30){
			GLog.i( "30 级变形需要两种不同的高阶灵魂（已获得 "
					+ MobFormPool.soulCount( s, MobKind.Pool.HIGH ) + "/2），集齐后将自动弹出选择。" );
		}
	}

	/** 到达下一档时放弃未处理的低档，跳级也只检查当前档。 */
	private static int dueNode( MobFormState s, int lvl ){
		if (lvl >= 30){
			s.triggeredLow = s.triggeredMid = true;
			return s.triggeredBoss ? 0 : 30;
		}
		if (lvl >= 15){
			s.triggeredLow = true;
			return s.triggeredMid ? 0 : 15;
		}
		return lvl >= 8 && !s.triggeredLow ? 8 : 0;
	}

	/** 未变形兜底：投递渲染线程补弹初始窗（升级路径专用；正常不会触达）。 */
	private static void rescueInitial( Hero hero ){
		final Hero h = hero;
		Game.runOnRenderThread(new Callback(){
			@Override
			public void call(){
				maybeShowInitial( h );
			}
		});
	}

	/** 标记某档已触发（防回撤/跳级重复触发）。 */
	private static void markTriggered( MobFormState s, int nodeLvl ){
		if (nodeLvl == 8){
			s.triggeredLow = true;
		} else if (nodeLvl == 15){
			s.triggeredMid = true;
		} else {
			s.triggeredBoss = true;
		}
	}

	/** 窗口重建或切换场景不消费档位。仅在确认变形或主动放弃时写入已有存档标记。 */
	private static void showNodeWindow( Hero hero, int tier, List<MobKind> candidates ){
		Game.runOnRenderThread(new Callback(){
			@Override
			public void call(){
				if (hero != Dungeon.hero || !isTransformed( hero )
						|| !(com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.scene() instanceof GameScene)
						|| WndChooseMobForm.isShown()){
					return;
				}
				MobFormState s = hero.mobForm;
				if (dueNode( s, hero.lvl ) != tier){
					return;
				}
				GameScene.show( new WndChooseMobForm( "选择变形怪物（" + tier + "级）", candidates, true,
						new WndChooseMobForm.ChoiceListener(){
							@Override
							public void onChosen( MobKind kind ){
								markTriggered( s, tier );
								transformTo( hero, kind );
							}

							@Override
							public void onAbandoned(){
								markTriggered( s, tier );
							}
						} ) );
			}
		});
	}

	/**
	 * 击杀夺魂（由 Mob.die 的"英雄阵营击杀"口径内调用）。
	 * 本挑战首次夺取可变形怪物的灵魂时入账，满级后补检高阶选择。
	 * 阵营/归属判定由调用点保证（镜像复制体已在调用点排除）。
	 */
	public static void onMobKilledByHero( Mob mob ){
		if (mob == null || !isActive()){
			return;
		}
		MobKind kind = MobKind.byMobClass( mob.getClass() );
		//selectable=false 的进化形态（黄金老鼠守卫）不参与夺魂记录（避免"击杀皇家老鼠守卫=夺魂"误记）
		//2026-10-18：雪原哥布林三形态（snowOnly）不参与夺魂，也不入 souls 计数（否则会误记/误算低级池灵魂）
		if (kind == null || !kind.selectable || kind.snowOnly){
			return;
		}
		MobFormState s = state( Dungeon.hero );
		if (s == null){
			return;
		}
		//按类简名记录（混沌地牢换怪不影响；重复击杀同一种只记一次）
		if (s.souls.add( kind.mobClass.getSimpleName() )){
			GLog.i( "你夺取了「" + kind.cnName + "」的灵魂" );
			// 普通局 30 级封顶，之后获得第二种高阶灵魂时不再有升级事件。
			if (kind.pool == MobKind.Pool.HIGH && Dungeon.hero.lvl >= 30 && !s.triggeredBoss && s.transformed()){
				checkDueNode( Dungeon.hero, s, Dungeon.hero.lvl, false );
			}
		}
	}

	// ———————— 黑暗骑士兽人：武器永久替换为黑暗之剑（2026-10-18 新怪） ————————

	/** 幂等：确保黑暗之剑已装备（读档/复活/变形兜底）。 */
	public static void ensureDarkSword( Hero hero ){
		if (hero == null || hero.belongings == null || !isActive()){
			return;
		}
		MobFormState s = stateOrNull( hero );
		if (s == null || MobKind.fromName( s.kind ) != MobKind.DARK_KNIGHT_ORC){
			return;
		}
		equipDarkSword( hero, s );
	}

	/** 进入该形态：先卸下原武器（入背包/落地并打标记），再装备锁定武器槽中的黑暗之剑（幂等）。 */
	public static void equipDarkSword( Hero hero, MobFormState s ){
		if (hero == null || hero.belongings == null || s == null){
			return;
		}
		//已是黑暗之剑：只刷新形态/加成（读档/复活兜底）
		if (hero.belongings.weapon
				instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkKnightSword){
			syncDarkSword( (com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkKnightSword)
					hero.belongings.weapon, s );
			return;
		}
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkKnightSword sword =
				new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkKnightSword();
		syncDarkSword( sword, s );
		sword.identify();
		sword.cursedKnown = s.darkSwordCursed;
		//统一入口：先卸下现有主/副武器（入背包或落地），再装备锁定槽
		MobFormGear.equipLockedMainWeapon( hero, sword );
	}

	/** 离开该形态：快照黑暗之剑数据并移除锁定武器（原武器由 transformTo 收尾恢复）。 */
	public static void unequipDarkSword( Hero hero, MobFormState s ){
		if (hero == null || hero.belongings == null || s == null){
			return;
		}
		if (hero.belongings.weapon
				instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkKnightSword){
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkKnightSword sw =
					(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkKnightSword)
					hero.belongings.weapon;
			s.darkSwordForm = sw.form;
			s.darkSwordSoulBonus = sw.soulBonus();
			s.darkSwordCursed = sw.cursed;
			//锁定武器直接移除（不落地、不复制）；原武器已在背包中带标记暂存
			com.shatteredpixel.shatteredpixeldungeon.Dungeon.quickslot.clearItem( sw );
			sw.updateQuickslot();
			hero.belongings.weapon = null;
		}
		s.stashedWeapon = null;
		s.stashedSecondWep = null;
		hero.updateHT( false );
	}

	/** 把 state 快照写入黑暗之剑实例。 */
	private static void syncDarkSword(
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkKnightSword sword,
			MobFormState s ){
		sword.form = (s.darkSwordForm < 1 || s.darkSwordForm > com.shatteredpixel.shatteredpixeldungeon
				.items.weapon.melee.DarkKnightSword.MAX_FORM) ? 1 : s.darkSwordForm;
		sword.soulBonus = Math.max( 0, s.darkSwordSoulBonus );
		sword.cursed = s.darkSwordCursed;
		sword.syncForm();
	}

	// ———————— 雪山大脚怪（2026-10-19 新形态）：武器被卸下替换为「臻冰之棒」 ————————

	/** 幂等：确保臻冰之棒已装备（读档/复活/变形兜底）。 */
	public static void ensureHailIceRod( Hero hero ){
		if (hero == null || hero.belongings == null || !isActive()){
			return;
		}
		MobFormState s = stateOrNull( hero );
		if (s == null || MobKind.fromName( s.kind ) != MobKind.SNOW_MOUNTAIN_BIGFOOT){
			return;
		}
		equipHailIceRod( hero, s );
	}

	/** 进入该形态：先卸下原武器（入背包/落地并打标记），再装备锁定武器槽中的臻冰之棒（幂等）。 */
	public static void equipHailIceRod( Hero hero, MobFormState s ){
		if (hero == null || hero.belongings == null || s == null){
			return;
		}
		//已装备臻冰之棒：幂等（避免读档/重复变形时重复发放）
		if (hero.belongings.weapon
				instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HailIceRod){
			return;
		}
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HailIceRod rod =
				new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HailIceRod();
		rod.identify();
		//统一入口：先卸下现有主/副武器（入背包或落地），再装备锁定槽
		MobFormGear.equipLockedMainWeapon( hero, rod );
	}

	/** 离开该形态：移除臻冰之棒（原武器由 transformTo 收尾恢复）。 */
	public static void unequipHailIceRod( Hero hero, MobFormState s ){
		if (hero == null || hero.belongings == null || s == null){
			return;
		}
		if (!(hero.belongings.weapon
				instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HailIceRod)){
			return;	//手里不是臻冰之棒：无需处理
		}
		//锁定武器直接移除（不落地、不复制）；原武器已在背包中带标记暂存
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HailIceRod rod =
				(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HailIceRod)
						hero.belongings.weapon;
		com.shatteredpixel.shatteredpixeldungeon.Dungeon.quickslot.clearItem( rod );
		rod.updateQuickslot();
		hero.belongings.weapon = null;
		s.stashedWeapon = null;
		s.stashedSecondWep = null;
		hero.updateHT( false );
	}
}
