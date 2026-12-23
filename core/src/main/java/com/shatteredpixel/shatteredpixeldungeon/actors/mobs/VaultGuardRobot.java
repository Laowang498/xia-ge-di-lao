/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 自定义守卫怪：宝库守卫机器人（VaultGuardRobot）。
 * - 通用属性：HP/HT=150，EXP=15，防御/闪避 defenseSkill=8，命中 attackSkill=19。
 *   物理：damageRoll 3~20；护甲 drRoll 3~12。免疫：中毒(Poison)、灼烧(Burning)。体积 LARGE，无机 INORGANIC。
 * - 第19层精英变体（eliteVariant=true，宝库房19层必刷）：HP/HT=230、伤害 6~28、命中 20、闪避 12；
 *   拥有两个额外技能（过载警告/狂暴、导弹发射）；死亡掉落升级机械核心（等级+1）。
 * - 战斗流程（重写 act()）：
 *   ① 脱战（房内无敌人/敌人隐身不可见）：移除护盾、重置战斗状态、每回合恢复 5 HP（上限 HT）；
 *   ② 发现敌人：获得 50 护盾（VaultShield，脱战时消失），首次发现提示；
 *   ③ 常规攻击：距离 1 格=近战（物理砸击）；距离 ≥2 格=**连续间隔发射 2 个矛**（间隔 0.3s），
 *      齐射后间隔 1 回合才能再次发射；
 *      每矛 3~9 物理（19层精英 5~10；困难词条挑战 +1最低/+2最高，绝命头目再 +1/+2，可叠加），
 *      命中判定 19（精英 20）、经防御减免；
 *      矛1 命中施 5 回合残废；矛2 命中施 5 层 10 回合重伤（精英 10 层）；带矛形弹道与音效；
 *   ④ 技能「警告警告」：预警回合（守卫头顶"!" + 两条平行火焰线逐格黄色警示光，1 回合逃离窗口）
 *      ——两条线位于玩家所在线【两侧各偏移 1 格】（玩家所在线不燃），取玩家行/列中可通行更多者为轴；
 *      下一回合自一端至另一端**逐格**生成原版火焰（Fire，持续 5 回合）并点燃其上单位（先线1后线2），
 *      扫掠完成后守卫瞬移到自身 6 范围的一个空格；CD=20、初始6；
 *   ⑤ 精英技能「过载警告」：发出警告"正在进入过载"，下回合进入狂暴状态（OverloadFrenzy，2回合：
 *      攻速/移速翻倍 + 攻击+25%，效果同原版狂暴BUFF）；CD=15、初始8；
 *   ⑥ 精英技能「导弹发射」：自身瞬移到离玩家3格外的随机空格，房间四角召唤4个守卫幻象
 *      （VaultGuardPhantom：不移动、20血、攻4~15、命中22、攻击后消失）；下回合近玩家两角发矛，
 *      再下回合远两角发矛；CD=20、初始10；
 *   ⑦ 生命<50% 且场上无本守卫的存活混沌元素 → 房间四角召唤 4 个元素球（本场战斗仅触发一次，+25回血）。
 * - 掉落：死亡必掉机械核心 MechCore（19层精英掉升级核心，等级+1）；并触发死亡狂怒
 *   （对英雄视野内非友方 Amok 5 回合）。
 * - 区域限制：setVaultBounds 限定房间，战斗内不追出房间。
 * - 次级BOSS特性：1格内无玩家时免疫控制类效果（沉睡/冰冻/眩晕/魅惑/麻痹/缠绕），贴身1格内照常生效。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeavyWound;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.consumables.MechCore;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingSpear;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DM300Sprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Point;
import com.watabou.utils.Random;
import com.watabou.utils.Rect;

import java.util.ArrayList;

public class VaultGuardRobot extends Mob {

	/** 次级BOSS：沉默无效（玩家口径 2026-12-01）。 */
	@Override
	public boolean isBossMob() {
		return true;
	}

	//19层精英变体标记（决定属性档位 + 两个新技能 + 升级核心掉落）。
	//注意：必须声明在实例初始化块【之前】——Java 按文本顺序执行初始化块与字段初始化，
	//字段若写在初始化块下方，会把块内刚设好的 true 又刷回 false，导致19层精英双技能/升级核心全部失效。
	public boolean eliteVariant = false;

	//机械核心是否已掉落（序列化）：保证核心只掉一次，防止死亡流程被重复触发时重复掉落
	private boolean coreDropped = false;

	{
		//TODO 专属贴图待美术，暂用 DM300Sprite 占位（不使用其 zap/slam 以免强转崩溃）
		spriteClass = DM300Sprite.class;

		HP = HT = 150;
		EXP = 15;
		defenseSkill = 8;

		//第19层精英变体：属性和技能显著强化；试炼之地第11层同样是精英。
		if (Dungeon.depth == 19
				|| (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active && Dungeon.depth == 11)){
			eliteVariant = true;
			HP = HT = 230;
			defenseSkill = 12;
		}

		//困难词条挑战（词条挑战 + 设置勾选「更难的词条挑战」）：次级BOSS 血量翻倍
		//（放在精英赋值之后，普通/精英都翻倍；HP/HT 走存档字段，只影响初始化这一瞬，读档不会二次翻倍）
		//新手楼层调整（2026-11-05）：新手前3局主线楼层次级BOSS 按无挑战模式基准结算，跳过本翻倍
		if (BossAffixFuncs.harderAffixChallenge()
				&& !com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust.miniBossBaseline()){
			HP = HT = HT * 2;
		}

		properties.add(Property.LARGE);
		properties.add(Property.INORGANIC);
		//次级BOSS：死亡笔记只挂死亡标记不能秒杀（与亡灵女王同口径）
		properties.add(Property.MINIBOSS);

		immunities.add(Poison.class);
		immunities.add(Burning.class);
	}

	//次级BOSS特性：1格内无玩家时免疫控制类效果（沉睡/冰冻/眩晕/魅惑/麻痹/缠绕），贴身1格内照常生效
	@Override
	public boolean isImmune(Class effect) {
		if (vaultMinibossControlImmune(effect)) return true;
		return super.isImmune(effect);
	}

	@Override
	public int damageRoll() {
		int d = (eliteVariant ? Random.NormalIntRange(6, 28) : Random.NormalIntRange(3, 20));
		//狂暴状态：攻击+25%（效果同原版狂暴BUFF）
		if (isFrenzied()) d = Math.round(d * 1.25f);
		return d;
	}

	@Override
	public int attackSkill(Char target) {
		return eliteVariant ? 20 : 19;
	}

	@Override
	public int drRoll() {
		//困难词条挑战：次级BOSS 防御翻倍（详情「防御」= drRoll，翻倍后同步呈现）
		return Random.NormalIntRange(3, 12) * (BossAffixFuncs.harderAffixChallenge() ? 2 : 1);
	}

	//=========== 区域限制 ===========
	public Rect roomArea = null; // null 表示不限制

	public void setVaultBounds(int left, int top, int right, int bottom) {
		this.roomArea = new Rect(left, top, right, bottom);
		boundsLeft = left;
		boundsTop = top;
		boundsRight = right;
		boundsBottom = bottom;
		hasBounds = true;
	}

	/**
	 * 关卡扩建（第9层地图整体右移 shift 列）时同步平移库房限制区域。
	 * 不平移会让"不追出房间"的判定用错位区域，表现为完全不索敌玩家。
	 */
	@Override
	public void onLevelShifted( int oldWidth, int shift ) {
		super.onLevelShifted( oldWidth, shift );
		if (roomArea != null) {
			roomArea.left += shift;
			roomArea.right += shift;
		}
		if (hasBounds) {
			boundsLeft += shift;
			boundsRight += shift;
		}
	}

	private boolean inRoom(int cell) {
		if (roomArea == null) return true;
		return roomArea.inside(Dungeon.level.cellToPoint(cell));
	}

	//=========== 战斗状态字段 ===========
	private int warningCooldown = 6;      // 警告警告技能冷却，初始 6 回合，技能后 20 回合
	private boolean detectedAnnounced = false;
	private boolean shieldGranted = false;   // 本场战斗是否已获得过护盾（脱战重置）
	private boolean shieldPending = false;   // 护盾充能中（发现后的下一回合才获得）
	private boolean warningPending = false; // 警告警告技能预警阶段标记
	//警告警告：两条平行火焰线（玩家所在线两侧各偏移 1 格）的待点燃格
	private ArrayList<Integer> pendingFireCells = new ArrayList<>();
	private ArrayList<Integer> pendingFireCells2 = new ArrayList<>();
	//逐格点火期间：守卫原地施法（不进行其它行动），避免扫掠跨回合与其它行为并发。
	//**不序列化**：解除锁定的只有 sweepFire() 末尾那个 Actor.addDelayed 匿名 Actor，而延迟 Actor
	//存在静态列表里、从不进存档；一旦把这个 true 写进存档（切后台触发 Dungeon.saveAll），读档后
	//没有任何东西会来清它，act() 的 ④.5 分支就永久原地施法 —— 守卫从此不动不打。故 restoreFromBundle
	//显式置回 false，中断的扫掠直接作废（玩家存档了，这一轮火焰不要了）。
	private boolean fireSweeping = false;

	private boolean lowHealthSummoned = false; // 低于50%血召唤的阈值标记：本场跌破一次后永久置位（序列化），杜绝重复释放

	//双矛齐射后的间隔：发射当回合设为 2，下回合递减为 1（间隔），再下回合递减为 0（可再齐射）
	private int spearCooldown = 0;

	//精英专属：过载狂暴技能（CD15，初始8；警告后下回合进入狂暴2回合）
	private int overloadCooldown = 8;
	private boolean frenzyPending = false;

	//精英专属：导弹发射技能（CD20，初始10）
	private int missileCooldown = 10;

	private static final String LOW_HEALTH_SUMMONED = "low_health_summoned";
	private static final String SPEAR_COOLDOWN = "spear_cooldown";

	private boolean hasBounds = false;
	private int boundsLeft, boundsTop, boundsRight, boundsBottom;

	//=========== 序列化 ===========
	private static final String WARNING_COOLDOWN = "warning_cooldown";
	private static final String DETECTED_ANNOUNCED = "detected_announced";
	private static final String SHIELD_GRANTED = "shield_granted";
	private static final String SHIELD_PENDING = "shield_pending";
	private static final String WARNING_PENDING = "warning_pending";
	private static final String PENDING_FIRE_CELLS = "pending_fire_cells";
	private static final String PENDING_FIRE_CELLS_2 = "pending_fire_cells_2";
	private static final String HAS_BOUNDS = "has_bounds";
	private static final String BOUNDS_LEFT = "bounds_left";
	private static final String BOUNDS_TOP = "bounds_top";
	private static final String BOUNDS_RIGHT = "bounds_right";
	private static final String BOUNDS_BOTTOM = "bounds_bottom";
	private static final String OVERLOAD_COOLDOWN = "overload_cooldown";
	private static final String FRENZY_PENDING = "frenzy_pending";
	private static final String MISSILE_COOLDOWN = "missile_cooldown";
	private static final String ELITE_VARIANT = "elite_variant";
	private static final String CORE_DROPPED = "core_dropped";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(WARNING_COOLDOWN, warningCooldown);
		bundle.put(DETECTED_ANNOUNCED, detectedAnnounced);
		bundle.put(SHIELD_GRANTED, shieldGranted);
		bundle.put(SHIELD_PENDING, shieldPending);
		bundle.put(LOW_HEALTH_SUMMONED, lowHealthSummoned);
		bundle.put(SPEAR_COOLDOWN, spearCooldown);
		bundle.put(WARNING_PENDING, warningPending);
		int[] cells = new int[pendingFireCells.size()];
		for (int i = 0; i < cells.length; i++) cells[i] = pendingFireCells.get(i);
		bundle.put(PENDING_FIRE_CELLS, cells);
		int[] cells2 = new int[pendingFireCells2.size()];
		for (int i = 0; i < cells2.length; i++) cells2[i] = pendingFireCells2.get(i);
		bundle.put(PENDING_FIRE_CELLS_2, cells2);
		bundle.put(HAS_BOUNDS, hasBounds);
		bundle.put(BOUNDS_LEFT, boundsLeft);
		bundle.put(BOUNDS_TOP, boundsTop);
		bundle.put(BOUNDS_RIGHT, boundsRight);
		bundle.put(BOUNDS_BOTTOM, boundsBottom);
		bundle.put(OVERLOAD_COOLDOWN, overloadCooldown);
		bundle.put(FRENZY_PENDING, frenzyPending);
		bundle.put(MISSILE_COOLDOWN, missileCooldown);
		bundle.put(ELITE_VARIANT, eliteVariant);
		bundle.put(CORE_DROPPED, coreDropped);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		warningCooldown = bundle.getInt(WARNING_COOLDOWN);
		detectedAnnounced = bundle.getBoolean(DETECTED_ANNOUNCED);
		shieldGranted = bundle.getBoolean(SHIELD_GRANTED);
		shieldPending = bundle.getBoolean(SHIELD_PENDING);
		lowHealthSummoned = bundle.getBoolean(LOW_HEALTH_SUMMONED);
		spearCooldown = bundle.contains(SPEAR_COOLDOWN) ? bundle.getInt(SPEAR_COOLDOWN) : 0;
		warningPending = bundle.getBoolean(WARNING_PENDING);
		fireSweeping = false; //不能从存档恢复：清它的延迟 Actor 不序列化，见字段注释（否则守卫永久施法卡死）
		pendingFireCells.clear();
		//旧存档可能没有该键（字段后加）：缺省视为空，否则 getIntArray 返回 null 会在 for-each 处崩溃
		if (bundle.contains(PENDING_FIRE_CELLS)) {
			for (int c : bundle.getIntArray(PENDING_FIRE_CELLS)) pendingFireCells.add(c);
		}
		pendingFireCells2.clear();
		if (bundle.contains(PENDING_FIRE_CELLS_2)) {
			for (int c : bundle.getIntArray(PENDING_FIRE_CELLS_2)) pendingFireCells2.add(c);
		}
		hasBounds = bundle.getBoolean(HAS_BOUNDS);
		if (hasBounds) {
			boundsLeft = bundle.getInt(BOUNDS_LEFT);
			boundsTop = bundle.getInt(BOUNDS_TOP);
			boundsRight = bundle.getInt(BOUNDS_RIGHT);
			boundsBottom = bundle.getInt(BOUNDS_BOTTOM);
			roomArea = new Rect(boundsLeft, boundsTop, boundsRight, boundsBottom);
		}
		overloadCooldown = bundle.getInt(OVERLOAD_COOLDOWN);
		frenzyPending = bundle.getBoolean(FRENZY_PENDING);
		missileCooldown = bundle.getInt(MISSILE_COOLDOWN);
		eliteVariant = bundle.getBoolean(ELITE_VARIANT);
		coreDropped = bundle.contains(CORE_DROPPED) && bundle.getBoolean(CORE_DROPPED);
	}

	//=========== 战斗循环 ===========
	@Override
	protected boolean act() {

		//被眩晕/麻痹时无法行动（守卫重写 act 全权处理，需自行处理该状态）
		if (paralysed > 0){
			spend(TICK);
			return true;
		}

		//① 初始化并刷新视野：重写 act() 未调用 super.act()，必须每回合自行重算；
		//否则 fieldOfView 停留在首次行动那一帧，英雄走近也不进视野，守卫将永远脱战（只回血不还手）
		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView(this, fieldOfView);

		boolean heroSeen = Dungeon.hero.isAlive()
				&& Dungeon.hero.invisible <= 0
				&& fieldOfView[Dungeon.hero.pos]
				&& inRoom(Dungeon.hero.pos);

		//② 脱战：移除护盾、重置战斗状态、每回合恢复 5 HP（防玩家拖延/风筝）
		if (!heroSeen) {
			if (enemy != null) enemy = null;
			if (state == HUNTING) {
				Buff.detach(this, VaultShield.class);
				state = WANDERING;
				shieldGranted = false; //脱战后护盾重新就绪
				shieldPending = false;
				warningPending = false;
				frenzyPending = false; //脱战取消未生效的狂暴预警
				pendingFireCells.clear();
				pendingFireCells2.clear();
				fireSweeping = false;
			}
			if (HP < HT && isAlive()) {
				//困难词条挑战：次级BOSS 脱战恢复 5 → 20
				int regen = BossAffixFuncs.harderAffixChallenge() ? 20 : 5;
				HP = Math.min(HT, HP + regen);
				if (sprite != null && Dungeon.level.heroFOV[pos]) {
					sprite.showStatus(CharSprite.POSITIVE, "+" + regen);
				}
			}
			spend(actionCost());
			return true;
		}

		if (enemy == null || !enemy.isAlive() || !fieldOfView[enemy.pos] || !inRoom(enemy.pos)) {
			enemy = Dungeon.hero;
			if (state != HUNTING) state = HUNTING;
		}

		if (enemy == null || !enemy.isAlive()) {
			spend(actionCost());
			return true;
		}

		if (hasBounds) com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.begin(this);

		//③ 护盾：首次发现敌人时提示并开始充能，下一回合获得；每场战斗仅一次（战斗中破盾不刷新）
		if (!shieldGranted) {
			if (!detectedAnnounced) {
				detectedAnnounced = true;
				shieldPending = true; //充能中，下回合才获得护盾
				GLog.w(Messages.get(this, "detected"));
			} else if (shieldPending) {
				shieldPending = false;
				shieldGranted = true;
				Buff.affect(this, VaultShield.class).setShield(50);
			}
		}

		//④ 生命<50% 阈值召唤：本场战斗仅触发一次（跌破即召唤并置位，不再因回血重置、杜绝重复释放）
		if (HP < HT / 2 && !lowHealthSummoned){
			lowHealthSummoned = true;
			spawnChaosElements();
		}

		//④.5 逐格点火期间：原地施法，不进行其它行动（避免扫掠跨回合与其它行为并发）
		if (fireSweeping) {
			spend(actionCost());
			return true;
		}

		//⑤ 警告警告技能预警阶段：上回合已预警，本回合逐格点燃两条火焰线并瞬移
		if (warningPending) {
			warningPending = false;
			sweepFire();
			spend(actionCost());
			return true;
		}

		//⑥ 精英：过载狂暴——上回合已发出警告"正在进入过载"，本回合进入狂暴状态（持续2回合）
		if (frenzyPending) {
			frenzyPending = false;
			Buff.prolong(this, OverloadFrenzy.class, 2f);
			GLog.w(Messages.get(this, "overload_frenzy"));
			if (sprite != null && Dungeon.level.heroFOV[pos]) {
				sprite.showStatus(CharSprite.NEGATIVE, "狂暴");
			}
			Sample.INSTANCE.play(Assets.Sounds.CHALLENGE);
		}

		//⑦ 技能冷却递减（仅精英拥有对应技能时才有意义）
		if (overloadCooldown > 0) overloadCooldown--;
		if (missileCooldown > 0) missileCooldown--;
		if (spearCooldown > 0) spearCooldown--;

		//⑧ 精英技能「过载警告」：发出警告，下回合进入狂暴2回合；冷却15、初始8
		if (eliteVariant && overloadCooldown <= 0) {
			overloadCooldown = 15;
			castOverloadWarning(enemy);
			spend(actionCost());
			return true;
		}

		//⑨ 精英技能「导弹发射」：瞬移+四角召唤幻象；冷却20、初始10
		if (eliteVariant && missileCooldown <= 0) {
			missileCooldown = 20;
			castMissileLaunch(enemy);
			spend(actionCost());
			return true;
		}

		//⑩ 技能「警告警告」：预警回合（感叹号+两条平行火焰线高亮），下回合逐格点火；冷却20、初始6
		if (warningCooldown > 0) {
			warningCooldown--;
		} else {
			warningCooldown = 20;
			castWarningWarning(enemy);
			spend(actionCost());
			return true;
		}

		//⑪ 攻击：≥2 格连发 2 个矛（齐射后间隔 1 回合）；1 格近战
		int dist = Dungeon.level.distance(pos, enemy.pos);
		if (dist >= 2) {
			//间隔回合或射线被挡：尝试靠近，靠近不了则原地警戒
			if (spearCooldown <= 0 && canThrowAt(enemy)) {
				spearCooldown = 2; //本回合齐射；下回合递减为 1 = 间隔；再下回合为 0 可再齐射
				fireTwinSpears(enemy);
				spend(actionCost());
				return true;
			}
			int oldPos = pos;
			if (getCloser(enemy.pos)) {
				spend(1 / speed());
				moveSprite(oldPos, pos);
			} else {
				spend(actionCost());
			}
			return true;
		} else {
			//近战：复用 Mob 的标准攻击流程（动画/命中/spend 由 onAttackComplete 处理）
			return doAttack(enemy);
		}
	}

	//是否有投射射线（用于远程连发双矛）
	private boolean canThrowAt(Char target) {
		if (target == null || !target.isAlive()) return false;
		if (Dungeon.level.distance(pos, target.pos) > 8) return false;
		return new Ballistica(pos, target.pos, Ballistica.PROJECTILE).collisionPos == target.pos;
	}

	//是否处于狂暴状态（攻速/移速翻倍 + 攻击+25%）
	private boolean isFrenzied() {
		return buff(OverloadFrenzy.class) != null;
	}

	//行动成本：过载(OverLoad)或狂暴(OverloadFrenzy)时减半 → 攻速/移速翻倍（战斗内各分支共享）
	private float actionCost() {
		return (buff( ChaosElementalVault.OverLoad.class ) != null || isFrenzied()) ? TICK / 2f : TICK;
	}

	//精英技能「过载警告」前半段：仅发出警告"正在进入过载"，下回合在 act 顶部进入狂暴
	private void castOverloadWarning(Char enemy) {
		GLog.w(Messages.get(this, "overload_warn"));
		Sample.INSTANCE.play(Assets.Sounds.ALERT);
		if (sprite != null && Dungeon.level.heroFOV[pos]) {
			sprite.showStatus(CharSprite.WARNING, "!!");
		}
		frenzyPending = true;
	}

	//精英技能「导弹发射」：瞬移到离玩家3格外的随机空格 + 房间四角召唤4个守卫幻象
	private void castMissileLaunch(Char enemy) {
		tryTeleportAway(enemy);
		spawnPhantoms(enemy);
		GLog.w(Messages.get(this, "missile_launch"));
		Sample.INSTANCE.play(Assets.Sounds.ALERT);
	}

	//瞬移到房间内距离玩家3格外的随机空格；找不到合法落点则原地不瞬移
	private void tryTeleportAway(Char enemy) {
		if (roomArea == null || enemy == null || !Dungeon.level.insideMap(enemy.pos)) return;
		int w = Dungeon.level.width();
		ArrayList<Integer> candidates = new ArrayList<>();
		for (int y = roomArea.top + 1; y <= roomArea.bottom - 1; y++) {
			for (int x = roomArea.left + 1; x <= roomArea.right - 1; x++) {
				int c = x + y * w;
				if (!Dungeon.level.passable[c]) continue;
				if (Actor.findChar(c) != null) continue;
				if (Dungeon.level.distance(c, enemy.pos) <= 3) continue;
				candidates.add(c);
			}
		}
		if (candidates.isEmpty()) return;

		int dest = candidates.get(Random.Int(candidates.size()));
		if (Dungeon.level.heroFOV[pos]) CellEmitter.get(pos).burst(Speck.factory(Speck.WOOL), 6);
		Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
		//瞬移不是走路：先打断可能仍在播放的走路补间，再直接放到落点。
		//旧实现用 sprite.move(oldPos,dest) 播走路补间——补间未结束时又发生别的移动/攻击，
		//会与多个 PosTweener 抢坐标，出现「逻辑位置到了、贴图还在原格」。
		if (sprite != null) {
			sprite.interruptMotion();
			sprite.place(dest);
		}
		move(dest);
		if (Dungeon.level.heroFOV[dest]) CellEmitter.get(dest).burst(Speck.factory(Speck.WOOL), 6);
	}

	//房间四角召唤守卫幻象：近玩家两角=前两个（下回合发矛），远两角=后两个（再下回合发矛）
	private void spawnPhantoms(Char enemy) {
		if (roomArea == null) return;
		int w = Dungeon.level.width();
		int[][] corners = new int[][]{
				{roomArea.left + 1, roomArea.top + 1},
				{roomArea.right - 1, roomArea.top + 1},
				{roomArea.left + 1, roomArea.bottom - 1},
				{roomArea.right - 1, roomArea.bottom - 1}
		};

		//按到玩家的距离升序排列：前两个=最近两角（先发矛），后两个=最远两角（后发矛）
		int heroPos = (enemy != null && enemy.isAlive()) ? enemy.pos : Dungeon.hero.pos;
		for (int i = 0; i < corners.length; i++) {
			for (int j = i + 1; j < corners.length; j++) {
				int di = Dungeon.level.distance(corners[i][0] + corners[i][1] * w, heroPos);
				int dj = Dungeon.level.distance(corners[j][0] + corners[j][1] * w, heroPos);
				if (dj < di) {
					int[] t = corners[i]; corners[i] = corners[j]; corners[j] = t;
				}
			}
		}

		for (int i = 0; i < corners.length; i++) {
			int cell = corners[i][0] + corners[i][1] * w;
			if (!Dungeon.level.passable[cell] || Actor.findChar(cell) != null) continue;
			VaultGuardPhantom p = new VaultGuardPhantom();
			p.eliteVariant = eliteVariant;
			p.delay = (i < 2) ? 0 : 1; //前两个下回合发射，后两个再下回合发射
			p.pos = cell;
			GameScene.add(p, 0f);
			if (Dungeon.level.heroFOV[cell]) CellEmitter.get(cell).burst(Speck.factory(Speck.YELLOW_LIGHT), 6);
		}
	}

	//在房间四角（内缩一格）生成 4 个元素球，供守卫回血/过载
	private void spawnChaosElements() {
		if (roomArea == null) return;
		int w = Dungeon.level.width();
		int[][] corners = new int[][]{
				{roomArea.left + 1, roomArea.top + 1},
				{roomArea.right - 1, roomArea.top + 1},
				{roomArea.left + 1, roomArea.bottom - 1},
				{roomArea.right - 1, roomArea.bottom - 1}
		};
		for (int[] p : corners) {
			int cell = p[0] + p[1] * w;
			if (!Dungeon.level.passable[cell] || Actor.findChar(cell) != null) continue;
			ChaosElementalVault c = new ChaosElementalVault();
			c.setMaster(this); //必须走 setMaster 同步 masterId，否则读档后失联且守卫会重复召唤
			c.pos = cell;
			//战斗运行时生成：必须经 GameScene.add 注册精灵并加入 Actor 行动队列，否则不行动
			GameScene.add( c, 0f );
		}
	}

	//=========== 常规远程：连续间隔发射 2 个矛 ===========
	//矛1：3~9 物理（精英 5~10），命中施加残废 5 回合
	//矛2：0.3s 后发射，同伤害口径，命中施加重伤 5 层 10 回合（精英 10 层）
	//困难词条挑战 +1最低/+2最高；绝命头目再 +1/+2（可叠加）
	private static final int SPEAR_CRIPPLE = 0;
	private static final int SPEAR_HEAVY_WOUND = 1;
	private static final float SPEAR_INTERVAL = 0.3f;

	private void fireTwinSpears(Char target) {
		if (target == null || !target.isAlive()) return;

		//矛1：立即投出
		throwSpear(target, SPEAR_CRIPPLE);

		//矛2：间隔 0.3s 后投出（独立延迟 actor；结算前重新校验存活与射程）
		final Char t = target;
		Actor.addDelayed(new Actor() {
			@Override
			protected boolean act() {
				if (isAlive() && t != null && t.isAlive()
						&& Dungeon.level.distance(pos, t.pos) <= 8) {
					throwSpear(t, SPEAR_HEAVY_WOUND);
				}
				Actor.remove(this);
				return true;
			}
		}, SPEAR_INTERVAL);

		if (sprite != null && Dungeon.level.heroFOV[pos]) {
			sprite.showStatus(CharSprite.WARNING, "!!");
		}
	}

	//投一支矛：弹道视觉 + 音效 + 命中结算
	private void throwSpear(Char target, int kind) {
		if (target == null || !target.isAlive()) return;

		boolean visible = sprite != null && sprite.parent != null
				&& (Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[target.pos]);
		if (visible) {
			Sample.INSTANCE.play(Assets.Sounds.HIT_ARROW);
			MissileSprite m = (MissileSprite) sprite.parent.recycle(MissileSprite.class);
			m.reset(pos, target.pos, new ThrowingSpear(), new Callback() {
				@Override
				public void call() {
					//弹道视觉与数值结算同步（数值在此处即时结算）
				}
			});
		}

		if (Char.hit(this, target, 1f, false)) {
			//基础：普通 3~9、精英 5~10；困难词条挑战 +1最低/+2最高；绝命头目再 +1/+2（可叠加）
			//新手楼层调整（2026-11-05）：新手前3局主线楼层次级BOSS 按无挑战基准结算，
			//跳过困难词条与更强BOSS 的加伤；且最终伤害额外 ×0.7（保底 1）
			boolean newbieBaseline = com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust.miniBossBaseline();
			int dmgMin = eliteVariant ? 5 : 3;
			int dmgMax = eliteVariant ? 10 : 9;
			if (BossAffixFuncs.harderAffixChallenge() && !newbieBaseline) { dmgMin += 1; dmgMax += 2; }
			if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES) && !newbieBaseline) { dmgMin += 1; dmgMax += 2; }
			int dmg = Random.NormalIntRange(dmgMin, dmgMax);
			if (isFrenzied()) dmg = Math.round(dmg * 1.25f); //狂暴攻击+25%
			dmg = Math.max(1, Math.round(com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust.adjustDamage(this, dmg)));
			target.damage(dmg, this);
			if (target.isAlive()) {
				if (kind == SPEAR_CRIPPLE) {
					Buff.prolong(target, Cripple.class, 5f);
				} else {
					//重伤：5 层 10 回合（精英 10 层；HeavyWound 层数上限为 10）
					Buff.affect(target, HeavyWound.class).wound(eliteVariant ? 10 : 5, 10f);
				}
			} else if (target == Dungeon.hero) {
				Dungeon.fail(this);
				GLog.n(Messages.get(this, "kill"));
			}
		} else if (target.sprite != null) {
			target.sprite.showStatus(CharSprite.NEUTRAL, target.defenseVerb());
		}
	}

	//=========== 技能「警告警告」 ===========
	//阶段1（预警）：取玩家所在行/列中可通行更多者为轴；在玩家所在线【两侧各偏移 1 格】生成两条
	//同向平行火焰线（玩家所在线不燃），逐格高亮，给玩家 1 回合逃离窗口。
	private void castWarningWarning(Char enemy) {
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		Point pt = Dungeon.level.cellToPoint(enemy.pos);

		int openHoriz = 0, openVert = 0;
		for (int x = 0; x < w; x++) {
			int c = pt.y * w + x;
			if (Dungeon.level.insideMap(c) && Dungeon.level.passable[c]) openHoriz++;
		}
		for (int y = 0; y < h; y++) {
			int c = y * w + pt.x;
			if (Dungeon.level.insideMap(c) && Dungeon.level.passable[c]) openVert++;
		}

		boolean horizontal = openHoriz >= openVert;

		//两条线：横排取玩家所在行的 y±1；竖排取玩家所在列的 x±1
		pendingFireCells = lineCells(horizontal, pt, -1);
		pendingFireCells2 = lineCells(horizontal, pt, +1);

		//预警视觉：守卫头顶"!"，两条线上每格黄色警示光
		if (sprite != null && Dungeon.level.heroFOV[pos]) {
			sprite.showStatus(CharSprite.WARNING, "!");
		}
		for (int c : pendingFireCells) {
			if (Dungeon.level.heroFOV[c]) {
				CellEmitter.get(c).start(Speck.factory(Speck.YELLOW_LIGHT), 0.1f, 5);
			}
		}
		for (int c : pendingFireCells2) {
			if (Dungeon.level.heroFOV[c]) {
				CellEmitter.get(c).start(Speck.factory(Speck.YELLOW_LIGHT), 0.1f, 5);
			}
		}
		Sample.INSTANCE.play(Assets.Sounds.ALERT);
		GLog.w(Messages.get(this, "warning"));

		warningPending = true;
	}

	/** 取一条火焰线：horizontal=玩家所在行上下偏移 offset 的整行；否则为左右偏移的整列。仅收集「地图内 && 可通行」格，并自一端至另一端排序。 */
	private ArrayList<Integer> lineCells(boolean horizontal, Point pt, int offset) {
		ArrayList<Integer> cells = new ArrayList<>();
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		if (horizontal) {
			int y = pt.y + offset;
			if (y < 0 || y >= h) return cells;
			for (int x = 0; x < w; x++) {
				int c = x + y * w;
				if (Dungeon.level.insideMap(c) && Dungeon.level.passable[c]) cells.add(c);
			}
		} else {
			int x = pt.x + offset;
			if (x < 0 || x >= w) return cells;
			for (int y = 0; y < h; y++) {
				int c = x + y * w;
				if (Dungeon.level.insideMap(c) && Dungeon.level.passable[c]) cells.add(c);
			}
		}
		return cells;
	}

	//阶段2：从一端到另一端逐格生成原版火焰（先第一条线，再第二条线），扫完当回合瞬移
	private void sweepFire() {
		ArrayList<Integer> first = new ArrayList<>(pendingFireCells);
		ArrayList<Integer> second = new ArrayList<>(pendingFireCells2);
		pendingFireCells.clear();
		pendingFireCells2.clear();

		int total = first.size() + second.size();
		if (total <= 0) return;

		//每格间隔 0.06s；格子过多时按比例压缩，保证扫掠总时长 ≤1.5s（避免长时间锁死守卫）
		final float interval = Math.min(0.06f, 1.5f / total);

		int idx = 0;
		for (int i = 0; i < first.size(); i++, idx++) {
			final int cell = first.get(i);
			Actor.addDelayed(new Actor() {
				@Override
				protected boolean act() {
					igniteCell(cell);
					Actor.remove(this);
					return true;
				}
			}, interval * idx);
		}
		for (int i = 0; i < second.size(); i++, idx++) {
			final int cell = second.get(i);
			Actor.addDelayed(new Actor() {
				@Override
				protected boolean act() {
					igniteCell(cell);
					Actor.remove(this);
					return true;
				}
			}, interval * idx);
		}

		fireSweeping = true;
		//扫掠结束：瞬移到玩家 6 范围的一个空格，并解除自身施法锁定
		Actor.addDelayed(new Actor() {
			@Override
			protected boolean act() {
				if (isAlive()) {
					teleportWithin6();
				}
				fireSweeping = false;
				Actor.remove(this);
				return true;
			}
		}, interval * total + 0.15f);

		Sample.INSTANCE.play(Assets.Sounds.BURNING);
	}

	/**
	 * 「警告警告」收尾：瞬移到自身切比雪夫距离 ≤6、房间内（有边界时）、可通行且无单位的随机空格；
	 * 找不到合法落点则原地不动。
	 */
	private void teleportWithin6() {
		if (Dungeon.level == null || sprite == null) return;
		int len = Dungeon.level.length();
		ArrayList<Integer> candidates = new ArrayList<>();
		for (int c = 0; c < len; c++) {
			if (!Dungeon.level.insideMap(c)) continue;
			if (!Dungeon.level.passable[c]) continue;
			if (Actor.findChar(c) != null) continue;
			if (Dungeon.level.distance(pos, c) > 6) continue;
			if (roomArea != null && !inRoom(c)) continue;
			candidates.add(c);
		}
		if (candidates.isEmpty()) return;

		int dest = candidates.get(Random.Int(candidates.size()));
		if (Dungeon.level.heroFOV[pos]) CellEmitter.get(pos).burst(Speck.factory(Speck.WOOL), 6);
		Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
		//瞬移不是走路：先打断可能仍在播放的走路补间，再直接放到落点。
		//旧实现用 sprite.move(oldPos,dest) 播走路补间——补间未结束时又发生别的移动/攻击，
		//会与多个 PosTweener 抢坐标，出现「逻辑位置到了、贴图还在原格」。
		if (sprite != null) {
			sprite.interruptMotion();
			sprite.place(dest);
		}
		move(dest);
		if (Dungeon.level.heroFOV[dest]) CellEmitter.get(dest).burst(Speck.factory(Speck.WOOL), 6);
	}

	//点燃单格：原版地面火焰 + 站位单位直接点燃
	private void igniteCell(int cell) {
		if (!Dungeon.level.insideMap(cell)) return;
		//地面火焰：持续 5 回合（Blob.seed 体积越大燃烧越久，取 5）
		GameScene.add(Blob.seed(cell, 5, Fire.class));
		//站位单位直接点燃
		Char ch = Actor.findChar(cell);
		if (ch != null && ch.isAlive()) {
			Buff.affect(ch, Burning.class).reignite(ch, 5f);
		}
	}

	//=========== 死亡 ===========
	@Override
	public void die(Object cause) {
		super.die(cause);

		//必掉机械核心（19层精英掉落升级核心，等级+1）；
		//coreDropped 守卫位保证只掉一次，避免死亡流程被重复触发时重复掉落（曾出现背包合并成 x2）
		if (!coreDropped && Dungeon.level != null) {
			coreDropped = true;
			MechCore core = new MechCore();
			if (eliteVariant) core.setLevel(1);
			Dungeon.level.drop(core, pos);
		}

		//死亡狂怒：遍历所有怪，对英雄视野内非友方施加 Amok 5 回合
		for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
			if (m != this && m.isAlive() && m.alignment != Char.Alignment.ALLY && Dungeon.level.heroFOV[m.pos]) {
				Buff.prolong(m, Amok.class, 5f);
			}
		}

		GLog.w(Messages.get(this, "rage_death"));
	}

	//=========== 护盾 ===========
	public static class VaultShield extends ShieldBuff {
	}

	//=========== 狂暴状态 ===========
	//效果同原版狂暴BUFF：攻速/移速翻倍（actionCost 减半）+ 攻击+25%（damageRoll/throwSpear 内结算），持续2回合
	public static class OverloadFrenzy extends FlavourBuff {
	}
}