/*
 * 家园进攻系统：进攻/防守单位。
 *
 * 与 HomeScene.Soldier 完全解耦：只依赖快照战斗（RaidCombat）与
 * 兵种数值表 / 贴图表，不读写 HomeData 的静态世界状态。
 *
 * 行为口径（docs/ALIGNMENT_家园进攻系统.md 2.4）：
 *  - 进攻方自动：侦测到防守单位先打，否则打最近的完好建筑，最后向中心推进；
 *  - 手动接管后永久手动：只走到指定点，原地自动攻击射程内目标，不再自动追击；
 *  - 防守方：侦测范围内追击进攻方，否则原地待命。
 */

package com.shatteredpixel.shatteredpixeldungeon.home.raid;

import com.watabou.glwrap.Texture;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTroop;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBattleTech;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeRonin;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTechnology;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeDamage;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTroopRecovery;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeStatus;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeFlySplit;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeMine;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeMonsterDef;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTrapBattle;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeUnit;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeUnitArt;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.utils.Random;

import java.util.ArrayList;

public final class RaidUnit extends Group implements HomeUnit, HomeTrapBattle.Unit, com.shatteredpixel.shatteredpixeldungeon.home.HomeCrowd.Body {

	/** 家园进攻：进攻方单位额外 +10 基础生命（2026-12-06 用户口径）。 */
	public static final int ATTACKER_BASE_HP_BONUS = 10;

	public final HomeTroop troop;
	public final int level;

	/** 进攻方 = true；防守方 = false。 */
	public final boolean attacker;

	/** 防守方在快照 units 列表中的下标；进攻方为 -1。 */
	public final int defenderIndex;

	/** 进攻方对应的本地驻军实例（结算阵亡时用）；防守方为 null。 */
	public final HomeData.TroopUnit source;

	public float x, y;
	/** 炮塔预判用：上帧坐标与速度（px/秒）。 */
	public float prevX, prevY, velX, velY;
	public float hp, maxHp;
	public boolean dead;

	private float deathTimer;

	public int shield, shieldMax;
	private float shieldBreakCd;
	public final HomeStatus status = new HomeStatus();
	private HomeFlySplit flySplit;
	private int ammo;

	public boolean selected;
	public boolean moving;

	/** 玩家是否已手动接管（接管后永不恢复自动 AI）。 */
	public boolean manual;
	private boolean hasManualTarget;
	private float manualX, manualY;

	private float attackCd, attackHold;
	private Runnable pendingShot;
	private RaidUnit focusTarget;
	private float focusBlockedFor;
	private final HomeBattleTech research;
	final HomeRonin ronin;
	private boolean warrior, lastHero;
	private float secondsMoving;
	private float stationaryTime, defenderRetargetIn;
	private RaidUnit pursuitTarget;
	private float hurtTimer, animT;
	private float lungeX, lungeY;
	private float attackDirX, attackDirY;

	/**
	 * 2026-12-07 性能：自动索敌节流与目标缓存。
	 * 原先每个进攻单位每帧全量扫描敌人（攻×防）和最近建筑（攻×建筑），
	 * 单位一多就是每帧数万次距离计算。现在目标缓存 + 定时重扫，
	 * 目标死亡/离开侦测距离/建筑被毁时立即失效。
	 */
	private RaidUnit scannedEnemy;
	private float enemyScanIn;
	private RaidBuilding scannedBuilding;
	private float buildingScanIn;
	private float allyScanIn;
	private boolean nearAlly;
	/** 死亡淡出结束后不再逐帧刷帧/绘制。 */
	private boolean deathFinished;
	/** 精灵帧索引与朝向，未变化时不重复上传顶点缓冲。 */
	private int lastSpriteFrame = -1;
	private boolean lastFlip;
	private final HomeStatus.DamageTarget damageTarget = (type, damage, source) -> {
		takeDamage( Math.round( damage ), type, false, false );
		return !dead;
	};

	/** 骷髅自爆兵引信剩余（秒），>0 时倒计时爆炸。 */
	private float bombFuse;
	private float bombGlow;

	private final RaidCombat combat;
	private HomeMine.Monster mineEnemy;
	/** 最后一次直接命中本单位的单位，用于矿洞击杀经验归属。 */
	RaidUnit lastAttacker;
	/** 巨型史莱姆分裂体：不再分裂、不掉落、不给经验。 */
	private boolean giantSlimeSplit;
	private final HomeTroopRecovery recovery = new HomeTroopRecovery();
	private boolean burrowing, burrowStarted;
	private boolean revealed;
	private float emergeLock, buildingBonus, burrowX, burrowY;
	private float retreatSeconds, retreatX, retreatY;

	/** DM-200 导弹（2026-12-10）：剩余弹药 / 标记目标 / 标记倒计时 / 上次标记目标（瞬态，战斗结束销毁即重置）。 */
	private int missilesLeft;
	private RaidBuilding missileMark;
	private float missileMarkTimer;
	private RaidBuilding lastMissileTarget;
	/** 老鹰冲锋（2026-12-10）：接敌 3 格内移动提速 50%，其余场景 1 倍速。 */
	private float chargeBoost = 1f;

	private HomeUnitArt art;
	private final Image sprite;
	private final Image selectRing;
	private final ColorBlock hpBg, hpFg, shieldBg, shieldFg;

	private final ArrayList<int[]> path = new ArrayList<>();
	private int pathIndex;
	private int pathGoalX = -1, pathGoalY = -1;
	private float pathTimer;

	public RaidUnit( RaidCombat combat, boolean attacker, HomeTroop troop, int level,
			float x, float y, int defenderIndex, HomeData.TroopUnit source ){
		this.combat = combat;
		this.attacker = attacker;
		this.troop = troop;
		this.level = Math.max( 1, level );
		this.x = x;
		this.y = y;
		this.defenderIndex = defenderIndex;
		this.source = source;
		ammo = troop.maxAmmo( this.level );
		//DM-200（2026-12-10）：每场战斗携带 2 枚导弹，单位实例销毁即重置
		missilesLeft = troop == HomeTroop.DM200 ? HomeTroop.DM200_MISSILE_COUNT : 0;
		research = attacker ? combat.attackResearch : combat.defenseResearch;
		ronin = troop.infantry() && (!combat.mineMode() || !attacker) && research.has( HomeTechnology.RONIN )
				? new HomeRonin() : null;

		maxHp = hp = baseMaxHp() + research.bonusHp( troop, this.level, false, false );
		shieldMax = troop.effShieldHp( this.level );
		shield = shieldMax;

		art = HomeUnitArt.forTroop( troop );
		sprite = new Image( art.texture );
		sprite.texture.filter( art.smoothArt() ? Texture.LINEAR : Texture.NEAREST,
				art.smoothArt() ? Texture.LINEAR : Texture.NEAREST );
		sprite.scale.set( art.scale );
		setFrame( art.idle[0] );
		add( sprite );

		hpBg = new ColorBlock( 16, 4, 0xFF161616 );
		hpFg = new ColorBlock( 14, 2, attacker != combat.mineMode() ? 0xFF6FD36F : 0xFFE0705A );
		shieldBg = new ColorBlock( 16, 4, 0xFF161616 );
		shieldFg = new ColorBlock( 14, 2, 0xFF6FB6FF );
		shieldBg.visible = false;
		shieldFg.visible = false;
		add( hpBg );
		add( hpFg );
		add( shieldBg );
		add( shieldFg );

		selectRing = new Image( "sprites/home/select_ring.png" );
		selectRing.visible = false;
		add( selectRing );

		sync();
	}

	void setWarrior(){
		warrior = true;
		refreshHealth();
	}

	void setLastHero( boolean active ){
		if (active == lastHero) return;
		lastHero = active;
		refreshHealth();
	}

	private float baseMaxHp(){
		return troop.effHp( level ) + (attacker && !combat.mineMode() ? ATTACKER_BASE_HP_BONUS : 0);
	}

	private void refreshHealth(){
		float nextMax = baseMaxHp() + research.bonusHp( troop, level, lastHero, warrior );
		hp = Math.max( 1f, hp + nextMax - maxHp );
		maxHp = nextMax;
		sync();
	}

	//*************************** 每帧 ***************************

	public void update( float dt ){
		if (dead){
			updateDeath( dt );
			return;
		}
		if (combat == null || combat.finished()) return;
		if (mineEnemy != null && !mineEnemy.awake){
			RaidUnit seen = combat.nearestDefender( x, y, detectionRange(), this );
			if (seen == null) return;
			boolean clear = mineEnemy.type.flying
					? combat.clearMineFlightLine( x, y, seen.x, seen.y )
					: combat.clearLine( x, y, seen.x, seen.y );
			if (!clear) return;
			mineEnemy.awake = true;
		}
		if (!combat.started()){
			animate( dt );
			sync();
			return;
		}
		if (ronin != null){
			//友军检测是 O(全场单位)，每 0.3 秒刷新一次即可
			allyScanIn -= dt;
			if (allyScanIn <= 0f){
				allyScanIn = 0.3f;
				nearAlly = combat.hasNearbyAlly( this );
			}
			ronin.update( dt, nearAlly );
		}
		if (burrowing){
			updateBurrow( dt );
			return;
		}
		buildingBonus = Math.max( 0f, buildingBonus - dt );

		boolean paralyzed = status.paralyzed();
		boolean frozen = status.frozen();
		status.update( dt, damageTarget );
		if (flySplit != null) takeDirectDamage( flySplit.decayDamage( dt ) );
		if (dead) return;
		if (frozen){
			moving = false;
			//DM-200（2026-12-10）：导弹标记被冰冻打断——取消标记、保留弹药
			if (missileMark != null){
				combat.removeMissileMarker( this );
				missileMark = null;
			}
			sync();
			return;
		}
		hp = recovery.update( troop, inWater(), hp, maxHp, dt );
		shieldBreakCd = Math.max( 0f, shieldBreakCd - dt );
		attackCd -= dt * status.attackSpeedMultiplier();
		hurtTimer -= dt;
		moving = false;
		if (emergeLock > 0f){
			emergeLock -= dt;
			animate( dt );
			sync();
			return;
		}

		if (attackHold > 0f){
			secondsMoving = 0f;
			attackHold -= dt;
			if (pendingShot != null && attackHold <= art.attackDuration() - arrowReleaseTime()){
				Runnable shot = pendingShot;
				pendingShot = null;
				shot.run();
			}
			lungeX = attackDirX * 2.5f;
			lungeY = attackDirY * 2.5f;
			if (attackHold <= 0f){
				attackHold = 0f;
				lungeX = lungeY = 0f;
			}
			animate( dt );
			sync();
			return;
		}
		lungeX = lungeY = 0f;

		if (bombFuse > 0f){
			bombFuse -= dt;
			bombGlow = 1f - Math.max( 0f, bombFuse ) / Math.max( 0.01f, troop.bombFuseSeconds() );
			if (bombFuse <= 0f){
				explode();
				return;
			}
			animate( dt );
			sync();
			return;
		}

		//DM-200 导弹标记（2026-12-10）：标记期间原地站桩，1 秒后发射；
		//目标被毁或被麻痹则取消标记并保留弹药，回到正常 AI 重新索敌
		if (missileMark != null){
			if (!missileMark.alive() || status.paralyzed()){
				combat.removeMissileMarker( this );
				missileMark = null;
			} else {
				missileMarkTimer -= dt;
				if (missileMarkTimer <= 0f){
					RaidBuilding launchTarget = missileMark;
					combat.removeMissileMarker( this );
					missileMark = null;
					launchMissile( launchTarget );
				} else {
					animate( dt );
					sync();
					return;
				}
			}
		}

		if (!paralyzed){
			//地面单位若意外身处阻挡格（建筑新建/搬迁/挤入），先脱困到最近可行走格，杜绝永久卡死
			if (!troop.airborne() && combat.isBlocked( cellX(), cellY() )){
				stepOutOfBlockedCell( dt );
			} else if (!manual && retreatSeconds > 0f){
				retreatSeconds = Math.max( 0f, retreatSeconds - dt );
				moveToward( retreatX, retreatY, dt );
			} else if (attacker || combat.mineMode()) updateAttackerAI( dt );
			else updateDefenderAI( dt );
		}
		if (troop.airborne()) secondsMoving = moving ? Math.min( 1f, secondsMoving + dt ) : 0f;
		if (troop == HomeTroop.ARCHER) stationaryTime = moving ? 0f : stationaryTime + dt;

		animate( dt );
		sync();
	}

	private void updateAttackerAI( float dt ){
		boolean explorer = combat.mineMode() && !attacker;
		if (focusTarget != null){
			if (focusTarget.targetable()){
				float distance = distanceTo( focusTarget.x, focusTarget.y );
				boolean canReach = troop.airborne()
						? (!combat.mineMode() || combat.clearMineFlightLine( x, y, focusTarget.x, focusTarget.y ))
						: combat.clearLine( x, y, focusTarget.x, focusTarget.y );
				engage( focusTarget, dt );
				if (moving || (canReach && distance <= attackRangePx())) focusBlockedFor = 0f;
				else focusBlockedFor += dt;
				if (focusBlockedFor < 1.25f) return;
			}
			focusTarget = null;
			manual = false;
		}
		if (manual){
			if (hasManualTarget){
				if (!moveToward( manualX, manualY, dt )) hasManualTarget = false;
			}
			//手动单位不追击，只打射程内目标
			if (canAttack()){
				if (explorer ? troop != HomeTroop.SKELETON_BALLOON : troop.targetsUnits()){
					RaidUnit enemy = explorer ? combat.nearestMineEnemy( x, y, attackRangePx(), this )
							: combat.nearestDefender( x, y, attackRangePx(), this );
					if (enemy != null){
						engage( enemy, dt );
						return;
					}
				}
				RaidBuilding b = !explorer && troop.targetsGround()
						? combat.nearestBuildingInRange( x, y, attackRangePx() ) : null;
				if (b != null) attackBuilding( b );
			}
			//手动模式下同样允许导弹（行军中不打断，驻留时才标记）
			if (tryAcquireMissile( explorer )) return;
			return;
		}

		//DM-200 导弹优先（2026-12-10）：射程 7 内有建筑/防御塔即标记发射；矿洞无建筑目标不触发
		if (tryAcquireMissile( explorer )) return;

		//自爆兵与骷髅热气球只认建筑，不索敌任何单位
		if (explorer ? troop != HomeTroop.SKELETON_BALLOON : troop.targetsUnits()){
			RaidUnit enemy = scanEnemy( explorer, dt );
			if (enemy != null){
				engage( enemy, dt );
				return;
			}
		}

		if (explorer || !troop.targetsGround()) return;
		RaidBuilding b = scanBuilding( dt );
		if (b == null){
			//没有可拆建筑：向地图中心推进
			if (mineEnemy == null) moveToward( combat.worldSize() / 2f, combat.worldSize() / 2f, dt );
			return;
		}
		float distance = distanceTo( b );
		if (distance < minAttackRangePx()){
			retreatFrom( b.centerX(), b.centerY(), dt );
		} else if (distance <= attackRangePx()){
			if (canAttack()) attackBuilding( b );
		} else {
			moveTowardBuilding( b, dt );
		}
	}

	/** DM-200 导弹索敌（2026-12-10）：射程内完好建筑/防御塔，跳过上次标记目标（每次不重复标记同一目标）；
	 * 矿洞探索或无候选时返回 false，继续普通子弹 AI。 */
	private boolean tryAcquireMissile( boolean explorer ){
		if (troop != HomeTroop.DM200 || missilesLeft <= 0 || missileMark != null || explorer) return false;
		RaidBuilding missileTarget = combat.missileTargetFor( x, y, troop.missileRangePx(), lastMissileTarget );
		if (missileTarget == null) return false;
		missileMark = missileTarget;
		missileMarkTimer = HomeTroop.DM200_MISSILE_MARK_SECONDS;
		combat.addMissileMarker( this, missileTarget );
		return true;
	}

	/** DM-200：对已标记目标发射导弹（独立弹道，命中后中心 1 格全额、1.5 格内溅射 50%，不吃建筑减免）。 */
	private void launchMissile( RaidBuilding target ){
		missilesLeft--;
		lastMissileTarget = target;
		int dmg = Random.IntRange( troop.missileMinDamage( level ), troop.missileMaxDamage( level ) );
		combat.fireMissile( this, target, dmg );
	}

	/** 0.25 秒重扫一次最近敌人；缓存目标死亡/不可选中/离开侦测范围时立即失效。 */
	private RaidUnit scanEnemy( boolean explorer, float dt ){
		float range = detectionRange();
		if (scannedEnemy != null && (!scannedEnemy.targetable()
				|| !canTargetUnit( scannedEnemy )
				|| explorer && !scannedEnemy.visible
				|| distanceSquared( scannedEnemy.x, scannedEnemy.y ) > range * range)){
			scannedEnemy = null;
			enemyScanIn = 0f;
		}
		if (enemyScanIn > 0f) return scannedEnemy;
		enemyScanIn = 0.25f;
		scannedEnemy = explorer ? combat.nearestMineEnemy( x, y, range, this )
				: combat.nearestDefender( x, y, range, this );
		return scannedEnemy;
	}

	/** 0.5 秒重扫一次最近建筑；建筑被摧毁时立即失效。 */
	private RaidBuilding scanBuilding( float dt ){
		if (scannedBuilding != null && !scannedBuilding.alive()){
			scannedBuilding = null;
			buildingScanIn = 0f;
		}
		if (buildingScanIn > 0f) return scannedBuilding;
		buildingScanIn = 0.5f;
		scannedBuilding = mineEnemy == null ? combat.nearestBuilding( x, y )
				: combat.nearestBuildingInRange( x, y, detectionRange() );
		return scannedBuilding;
	}

	private void updateDefenderAI( float dt ){
		defenderRetargetIn -= dt;
		if (defenderRetargetIn <= 0f || (pursuitTarget != null && pursuitTarget.dead)){
			pursuitTarget = combat.nearestReachableAttacker( this, attackRangePx() );
			defenderRetargetIn = 0.5f;
		}
		RaidUnit enemy = pursuitTarget;
		if (enemy == null) return;
		engage( enemy, dt );
	}

	private void engage( RaidUnit enemy, float dt ){
		float distance = distanceTo( enemy.x, enemy.y );
		//老鹰冲锋（2026-12-10）：接敌 3 格内移动提速 50%
		chargeBoost = troop == HomeTroop.EAGLE && distance <= HomeTroop.EAGLE_CHARGE_RANGE_CELLS * 16f
				? HomeTroop.EAGLE_CHARGE_MULTIPLIER : 1f;
		if (distance < minAttackRangePx()){
			retreatFrom( enemy.x, enemy.y, dt );
		} else if (distance <= attackRangePx()
				&& (troop.airborne()
						? (!combat.mineMode() || combat.clearMineFlightLine( x, y, enemy.x, enemy.y ))
						: combat.clearLine( x, y, enemy.x, enemy.y ))){
			if (canAttack()){
				if (combat.mineMode() && !attacker && troop.trait == HomeTroop.Trait.SKELETON_BOMBER){
					bombFuse = troop.bombFuseSeconds();
				} else attackUnit( enemy );
			}
		} else {
			moveToward( enemy.x, enemy.y, dt );
		}
	}

	private void retreatFrom( float tx, float ty, float dt ){
		float dx = x - tx, dy = y - ty;
		if (dx == 0f && dy == 0f) dx = 1f;
		float angle = (float)Math.atan2( dy, dx );
		for (int step = 0; step < 5; step++){
			float direction = angle + (step % 2 == 0 ? -1 : 1) * ((step + 1) / 2) * 0.60f;
			float goalX = x + 16f * (float)Math.cos( direction );
			float goalY = y + 16f * (float)Math.sin( direction );
			if (goalX < 4f || goalY < 4f || goalX >= combat.worldSize() - 4f
					|| goalY >= combat.worldSize() - 4f || combat.isBlocked( (int)(goalX / 16f), (int)(goalY / 16f) )) continue;
			moveToward( goalX, goalY, dt );
			return;
		}
	}

	private float arrowReleaseTime(){
		return Math.min( 0.28f, art.attackDuration() * 0.55f );
	}

	private boolean canAttack(){
		return attackCd <= 0f && (troop != HomeTroop.ARCHER
				|| (!moving && stationaryTime >= HomeTroop.ARCHER_SETTLE_SECONDS));
	}

	//*************************** 攻击 ***************************

	private void attackUnit( RaidUnit target ){
		if (!target.targetable() || !canTargetUnit( target )) return;
		if (!spearRangeValid( distanceTo( target.x, target.y ) )) return;
		startAttackAnim( target.x, target.y );
		int dmg = rollDamage();

		//柴狼重盾手：交战时获得一次性护盾（简化：对兵种口径）
		if (troop.trait == HomeTroop.Trait.SHIELD_BEARER && shield <= 0 && shieldBreakCd <= 0f){
			shield = shieldMax = troop.lockShield( false, level );
		}

		if (rangedAttack()){
			pendingShot = () -> {
				if (target.targetable() && spearRangeValid( distanceTo( target.x, target.y ) )){
					if (troop == HomeTroop.SPEAR_GOBLIN) ammo--;
					combat.fireProjectile( this, target, dmg, true );
				}
			};
		} else {
			combat.hitUnit( this, target, dmg );
			if (mineEnemy != null && mineEnemy.type.poisonMist && !target.dead){
				target.status.apply( HomeStatus.Type.POISON, 3f, 1f, this );
			}
			if (troop == HomeTroop.DRAGONFLY && !manual){
				retreatSeconds = 3f;
				retreatX = Math.max( 8f, Math.min( combat.worldSize() - 8f, x - attackDirX * 160f ) );
				retreatY = Math.max( 8f, Math.min( combat.worldSize() - 8f, y - attackDirY * 160f ) );
			}
			//老鹰打带跑（2026-12-10）：攻击后逃跑 2 秒，再重新索敌-加速-攻击循环
			if (troop == HomeTroop.EAGLE && !manual){
				chargeBoost = 1f;
				retreatSeconds = HomeTroop.EAGLE_RETREAT_SECONDS;
				retreatX = Math.max( 8f, Math.min( combat.worldSize() - 8f, x - attackDirX * 120f ) );
				retreatY = Math.max( 8f, Math.min( combat.worldSize() - 8f, y - attackDirY * 120f ) );
			}
		}
	}

	private void attackBuilding( RaidBuilding target ){
		float distance = distanceTo( target );
		if (distance < minAttackRangePx() || !spearRangeValid( distance )) return;
		if (troop.trait == HomeTroop.Trait.SKELETON_BOMBER){
			if (bombFuse <= 0f){
				bombFuse = troop.bombFuseSeconds();
				bombGlow = 0f;
			}
			return;
		}
		startAttackAnim( target.centerX(), target.centerY() );
		int dmg = rollDamage();
		dmg = troop.damageAgainstBuilding( dmg, target.data.type );
		if (buildingBonus > 0f) dmg += 10;
		if (troop.trait == HomeTroop.Trait.SHIELD_BEARER && shield <= 0 && shieldBreakCd <= 0f){
			shield = shieldMax = troop.lockShield( true, level );
		}

		if (rangedAttack()){
			int damage = dmg;
			pendingShot = () -> {
				if (target.alive() && spearRangeValid( distanceTo( target ) )){
					if (troop == HomeTroop.SPEAR_GOBLIN) ammo--;
					combat.fireProjectile( this, target, damage, true );
				}
			};
		} else if (troop == HomeTroop.SKELETON_BALLOON){
			//骷髅热气球：只轰炸建筑，标记落点扔弹，0.5 秒后落地爆炸（仅伤害建筑）
			combat.fireBomb( this, target.centerX(), target.centerY(), dmg );
		} else {
			combat.sound.play( com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.HIT_CRUSH,
					target.centerX(), target.centerY(), 0.75f, 1f );
			combat.damageBuilding( target, dmg, HomeDamage.PHYSICAL );
		}
	}

	private void startAttackAnim( float tx, float ty ){
		attackHold = art.attackDuration();
		attackCd = mineEnemy == null ? troop.rollAttackInterval() / (inWater() ? 1.5f : 1f)
				: mineEnemy.type.attackInterval;
		if (inWater()) attackHold = Math.min( attackHold, attackCd );
		animT = 0f;
		float dx = tx - x, dy = ty - y;
		float d = (float)Math.hypot( dx, dy );
		if (d > 0.1f){
			attackDirX = dx / d;
			attackDirY = dy / d;
			lungeX = attackDirX * 2.5f;
			lungeY = attackDirY * 2.5f;
		} else {
			attackDirX = attackDirY = 0f;
		}
		sprite.flipHorizontal = art.facesLeft ? dx > 0 : dx < 0;
	}

	private void explode(){
		float radius = troop.bombRadiusPx();
		int dmg = research.rollDamage( troop, level, lastHero, warrior );
		combat.explode( this, radius, dmg );
		hp = 0f;
		die();
	}

	//*************************** 移动 ***************************

	private float attackRangePx(){
		if (mineEnemy != null) return mineEnemy.type.ranged() ? mineEnemy.type.rangeCells * 16f : 14f;
		return troop.ranged() || troop.airborne() || troop.unlockDurationMs > 0
				? troop.attackRangePx( ammo ) : troop.attackRangePx() + 6f;
	}

	private float minAttackRangePx(){
		return mineEnemy == null ? troop.minAttackRangePx( ammo ) : 0f;
	}

	private boolean spearRangeValid( float distance ){
		return troop != HomeTroop.SPEAR_GOBLIN
				|| distance >= minAttackRangePx() && distance <= attackRangePx();
	}

	private float detectionRange(){
		return mineEnemy == null ? troop.detectRangePx() : mineEnemy.type.detectCells * 16f;
	}

	boolean rangedAttack(){
		if (mineEnemy != null) return mineEnemy.type.ranged();
		return troop == HomeTroop.SPEAR_GOBLIN ? ammo > 0 : troop.ranged();
	}

	public int ammo(){ return ammo; }

	private int rollDamage(){
		if (mineEnemy == null){
			int damage = research.rollDamage( troop, level, lastHero, warrior );
			return flySplit == null ? damage : HomeFlySplit.attackDamage( damage );
		}
		HomeMonsterDef type = mineEnemy.type;
		int min = type.ranged() ? type.rangedMin : type.minDamageAtLevel( level );
		int max = type.ranged() ? type.rangedMax : type.maxDamageAtLevel( level );
		return Random.IntRange( min, Math.max( min, max ) );
	}

	void useMineEnemy( HomeMine.Monster state ){
		mineEnemy = state;
		maxHp = state.type.hpAtLevel( level );
		hp = Math.min( state.hp, maxHp );
		shield = shieldMax = state.type.shieldAtLevel( level );
		switch (state.type){
			case GNOLL: case CORRUPT_RAT:
				applyArt( state.type.poisonMist ? HomeUnitArt.RAT : HomeUnitArt.GNOLL );
				break;
			case SNOW_SPEAR_GOBLIN: applyArt( HomeUnitArt.SNOW_SPEAR_GOBLIN ); break;
			case MINE_BAT: applyArt( HomeUnitArt.BAT ); break;
			case MINE_SHIELD_SKELETON: applyArt( HomeUnitArt.SHIELD_SKELETON ); break;
			case MINE_GIANT_SLIME: applyArt( HomeUnitArt.GIANT_SLIME ); break;
			default: break;
		}
	}

	HomeMonsterDef mineType(){ return mineEnemy == null ? null : mineEnemy.type; }

	boolean isGiantSlimeSplit(){ return giantSlimeSplit; }

	/** 矿洞巨型史莱姆分裂体：继承母体数值，固定 20 血，不再分裂/掉落/给经验。 */
	void initializeGiantSlimeSplit( RaidUnit parent ){
		mineEnemy = parent.mineEnemy;
		giantSlimeSplit = true;
		maxHp = mineEnemy != null && mineEnemy.type.splitHp > 0 ? mineEnemy.type.splitHp : 20f;
		hp = maxHp;
		shield = shieldMax = 0;
		applyArt( HomeUnitArt.SLIME );
		sync();
	}

	/** 矿洞怪对空覆盖：盾牌骷髅可打飞行目标。 */
	boolean canTargetUnit( RaidUnit target ){
		if (target == null || target.troop == null) return false;
		if (mineEnemy != null && mineEnemy.type.targetsAir && target.troop.airborne()) return true;
		return troop.canTarget( target.troop );
	}

	private boolean inWater(){ return troop == HomeTroop.CRAB && combat.waterAt( x, y ); }

	void markBurrow(){
		burrowing = true;
		burrowX = x;
		burrowY = y;
		sync();
	}

	boolean occupiesDeployment( float wx, float wy ){
		return Math.hypot( (burrowing ? burrowX : x) - wx, (burrowing ? burrowY : y) - wy ) < 10f;
	}

	boolean targetable(){ return !dead && !burrowing; }

	void reveal(){
		if (burrowing && !revealed){
			revealed = true;
			sync();
		}
	}

	private void updateBurrow( float dt ){
		if (!burrowStarted){
			burrowStarted = true;
			float far = RaidTerrain.TILES * 16f - 8f;
			float nearestX = burrowX <= far / 2f + 4f ? 8f : far;
			float nearestY = burrowY <= far / 2f + 4f ? 8f : far;
			if (Math.abs( x - nearestX ) <= Math.abs( y - nearestY )) x = nearestX;
			else y = nearestY;
		}
		float dx = burrowX - x, dy = burrowY - y;
		float distance = (float)Math.hypot( dx, dy );
		float step = troop.effSpeedPx( level ) * 1.3f * dt;
		if (distance <= step){
			x = burrowX;
			y = burrowY;
			burrowing = false;
			emergeLock = 1f;
			buildingBonus = 10f;
			combat.emerge( this, dx, dy );
		} else {
			x += step * dx / distance;
			y += step * dy / distance;
		}
		sync();
	}

	private void moveTowardBuilding( RaidBuilding b, float dt ){
		if (troop.airborne()){
			moveToward( b.centerX(), b.centerY(), dt );
			return;
		}
		int[] cell = RaidPath.nearestFreeCellNextTo( b.data.x, b.data.y, b.data.w, b.data.h,
				cellX(), cellY(), combat.blocked() );
		if (cell == null){
			moveToward( b.centerX(), b.centerY(), dt );
			return;
		}
		moveToward( cell[0] * 16f + 8f, cell[1] * 16f + 8f, dt );
	}

	/** 清空缓存寻路并在下帧立即重算（建筑增删或搬迁时调用）。 */
	void clearPath(){
		path.clear();
		pathIndex = 0;
		pathTimer = 0f;
	}

	/** 被新建/搬迁建筑覆盖时安全移至最近可行走格。 */
	void evictTo( float nx, float ny ){
		x = prevX = nx;
		y = prevY = ny;
		velX = velY = 0f;
		clearPath();
		sync();
	}

	/** 若地面单位当前落在阻挡格内，直接朝最近可通行格中心迈步脱困。 */
	private boolean stepOutOfBlockedCell( float dt ){
		int[] escape = combat.freeCell( cellX(), cellY() );
		if (escape == null) return false;
		float ex = escape[0] * 16f + 8f, ey = escape[1] * 16f + 8f;
		float dx = ex - x, dy = ey - y;
		float len = (float)Math.hypot( dx, dy );
		if (len <= 0.5f){
			x = ex;
			y = ey;
			clearPath();
			return false;
		}
		float speed = troop.movingSpeedPx( level, secondsMoving + dt * 0.5f ) * (inWater() ? 1.5f : 1f)
				* HomeBattleTech.speedMultiplier( lastHero, warrior ) * status.speedMultiplier() * chargeBoost;
		if (mineEnemy != null){
			speed = mineEnemy.type.speedCellsAt( secondsMoving + dt * 0.5f )
					* 16f * status.speedMultiplier();
		}
		float step = Math.min( len, Math.max( 24f, speed ) * dt );
		sprite.flipHorizontal = art.facesLeft ? dx > 0 : dx < 0;
		x += dx / len * step;
		y += dy / len * step;
		moving = true;
		clearPath();
		return true;
	}

	private boolean moveToward( float tx, float ty, float dt ){
		if (troop.airborne()){
			float mapMax = combat.worldSize() - 0.5f;
			tx = Math.max( 0.5f, Math.min( mapMax, tx ) );
			ty = Math.max( 0.5f, Math.min( mapMax, ty ) );
		} else if (combat.isBlocked( cellX(), cellY() )){
			return stepOutOfBlockedCell( dt );
		}
		float dx = tx - x, dy = ty - y;
		float len = (float)Math.hypot( dx, dy );
		//到达容差必须小于「攻击射程 - 相邻格中心到建筑边的最远距离(≈11.3px)」，
		//否则近战单位会停在射程外 0.x px 处原地卡死（2026-11-30 联调发现：3px 时 14.31>14）
		if (len <= 0.5f) return false;

		float speed = troop.movingSpeedPx( level, secondsMoving + dt * 0.5f ) * (inWater() ? 1.5f : 1f)
				* HomeBattleTech.speedMultiplier( lastHero, warrior ) * status.speedMultiplier() * chargeBoost;
		if (mineEnemy != null){
			speed = mineEnemy.type.speedCellsAt( secondsMoving + dt * 0.5f )
					* 16f * status.speedMultiplier();
		}

		//矿洞内飞行单位可跨越地面/矿点/建筑，但必须绕开墙体；地面单位必须保证直线全程含终点均无阻挡。
		boolean direct;
		if (combat.mineMode() && troop.airborne()){
			direct = combat.clearMineFlightLine( x, y, tx, ty );
		} else {
			direct = troop.airborne() || combat.clearWalkLine( x, y, tx, ty );
		}
		if (direct){
			float step = Math.min( len, speed * dt );
			float nx = x + dx / len * step;
			float ny = y + dy / len * step;
			boolean blockedStep = troop.airborne()
					? (combat.mineMode() && combat.mineWallAt( nx, ny ))
					: combat.isBlocked( cellX( nx ), cellY( ny ) );
			if (!blockedStep){
				path.clear();
				pathIndex = 0;
				sprite.flipHorizontal = art.facesLeft ? dx > 0 : dx < 0;
				x = nx;
				y = ny;
				moving = true;
				return true;
			}
		}

		int gx = cellX( tx ), gy = cellY( ty );
		pathTimer -= dt;
		boolean needPath = path.isEmpty() || pathIndex >= path.size()
				|| Math.abs( gx - pathGoalX ) > 1 || Math.abs( gy - pathGoalY ) > 1;
		if (needPath && pathTimer <= 0f){
			path.clear();
			pathTimer = 0.6f;
			int[] free = combat.freeCell( gx, gy );
			if (free != null){
				pathGoalX = free[0];
				pathGoalY = free[1];
				//目标就是当前格且实际点击在阻挡格上时，走向当前格中心后自然停下，避免冲进建筑
				if (free[0] == cellX() && free[1] == cellY()){
					path.add( free );
				} else if (!combat.reachable( x, y, free[0] * 16f + 8f, free[1] * 16f + 8f )){
					//目标在另一个连通域（被建筑完全围死）时没有路径，别反复跑全图 A*。
					pathTimer = 1.2f;
				} else {
					java.util.List<int[]> found = RaidPath.find( cellX(), cellY(), free[0], free[1],
							combat.blocked() );
					if (found != null) path.addAll( found );
					else pathTimer = 1.2f;
				}
			}
			pathIndex = 0;
		}

		if (!path.isEmpty() && pathIndex < path.size()){
			int[] wp = path.get( pathIndex );
			//若前方路点被新建/搬迁的建筑挡住，立即清空并重算路径
			if (!troop.airborne() && combat.isBlocked( wp[0], wp[1] )){
				clearPath();
				return false;
			}
			float wx = wp[0] * 16f + 8f, wy = wp[1] * 16f + 8f;
			float wdx = wx - x, wdy = wy - y;
			float wl = (float)Math.hypot( wdx, wdy );
			if (wl <= 3f){
				pathIndex++;
				if (pathIndex >= path.size()) return false;
				wp = path.get( pathIndex );
				if (!troop.airborne() && combat.isBlocked( wp[0], wp[1] )){
					clearPath();
					return false;
				}
				wx = wp[0] * 16f + 8f;
				wy = wp[1] * 16f + 8f;
				wdx = wx - x;
				wdy = wy - y;
				wl = (float)Math.hypot( wdx, wdy );
			}
			if (wl <= 0.001f) return false;
			sprite.flipHorizontal = art.facesLeft ? wdx > 0 : wdx < 0;
			float step = Math.min( wl, speed * dt );
			float nx = x + wdx / wl * step;
			float ny = y + wdy / wl * step;
			if (!troop.airborne() && combat.isBlocked( cellX( nx ), cellY( ny ) )){
				clearPath();
				return false;
			}
			x = nx;
			y = ny;
			moving = true;
			return true;
		}
		return false;
	}

	private int cellX(){ return (int)Math.floor( x / 16f ); }
	private int cellY(){ return (int)Math.floor( y / 16f ); }
	private int cellX( float wx ){ return (int)Math.floor( wx / 16f ); }
	private int cellY( float wy ){ return (int)Math.floor( wy / 16f ); }

	private float distanceTo( float tx, float ty ){
		return (float)Math.hypot( tx - x, ty - y );
	}

	/** 平方距离：只做范围比较时用它，避免热路径上的 hypot。 */
	private float distanceSquared( float tx, float ty ){
		float dx = tx - x, dy = ty - y;
		return dx * dx + dy * dy;
	}

	/** 到建筑矩形最近边的距离。 */
	private float distanceTo( RaidBuilding b ){
		float left = b.data.worldX(), top = b.data.worldY();
		float right = left + b.data.worldW(), bottom = top + b.data.worldH();
		float nx = Math.max( left, Math.min( x, right ) );
		float ny = Math.max( top, Math.min( y, bottom ) );
		return (float)Math.hypot( x - nx, y - ny );
	}

	//*************************** 伤害/死亡 ***************************

	public void takeDamage( int raw, HomeDamage type, boolean melee ){
		takeDamage( raw, type, melee, true );
	}

	private void takeDamage( int raw, HomeDamage type, boolean melee, boolean attack ){
		if (!targetable() || raw <= 0) return;
		//老鹰（2026-12-10）：任何伤害都重置 6 秒回血计时
		if (troop == HomeTroop.EAGLE) recovery.onDamaged();
		if (mineEnemy != null) mineEnemy.awake = true;
		if (type.bypassesShield()){
			takeDirectDamage( raw );
			return;
		}
		if (troop.trait == HomeTroop.Trait.SHIELD_SKELETON){
			if (type == HomeDamage.MAGIC){
				takeDirectDamage( raw );
				return;
			}
			if (shield > 0){
				shield = Math.max( 0, shield - (melee ? raw : Math.max( 1, Math.round( raw * 0.5f ) )) );
				if (shield == 0) applyArt( HomeUnitArt.SKELETON );
				return;
			}
		}
		int reduction = type.usesPhysicalReduction() ? research.flatReduction( troop, warrior, hp, maxHp ) : 0;
		int dmg = Math.max( 1, (int)( raw * (1f - troop.defenseRate) ) - reduction );

		if (shield > 0){
			int absorbed = Math.min( shield, dmg );
			shield -= absorbed;
			dmg -= absorbed;
			if (shield <= 0 && troop.trait == HomeTroop.Trait.SHIELD_BEARER) shieldBreakCd = 10f;
		}
		takeDirectDamage( dmg );
		if (attack && type == HomeDamage.PHYSICAL && dmg > 0 && !dead && troop == HomeTroop.FLY && flySplit == null){
			combat.splitFly( this );
		}
	}

	void initializeFlyCopy( RaidUnit parent ){
		flySplit = new HomeFlySplit();
		maxHp = parent.maxHp;
		hp = parent.hp;
		parent.status.copyBeneficialTo( status );
		sync();
	}

	boolean isFlyCopy(){ return flySplit != null; }

	boolean expiredFlyCopy(){ return isFlyCopy() && dead && deathTimer <= 0f; }

	private void takeDirectDamage( int dmg ){
		if (dmg > 0 && !dead){
			hp -= ronin == null ? dmg : ronin.absorb( dmg );
			hurtTimer = 0.12f;
			if (hp <= 0f) die();
		}
	}

	@Override public boolean trapAlive(){ return !dead; }
	@Override public boolean trapEnemy(){ return attacker; }
	@Override public boolean grounded(){ return !burrowing && !troop.airborne(); }

	@Override
	public void trapDamage( int amount, HomeDamage type ){
		takeDamage( amount, type, false, false );
		if (!dead && type == HomeDamage.POISON) status.markPoisonGasExposure();
	}

	void knockback( float dx, float dy ){
		int steps = Math.max( 1, (int)Math.ceil( Math.hypot( dx, dy ) ) );
		for (int i = 0; i < steps; i++){
			float nx = x + dx / steps, ny = y + dy / steps;
			boolean blocked = troop.airborne() && combat.mineMode()
					? combat.mineWallAt( nx, ny )
					: combat.isBlocked( (int)Math.floor( nx / 16f ), (int)Math.floor( ny / 16f ) );
			if (blocked) break;
			x = nx;
			y = ny;
		}
		path.clear();
		pathIndex = 0;
		pathTimer = 0f;
		sync();
	}

	@Override
	public void trapTeleport( float x, float y ){
		this.x = prevX = x;
		this.y = prevY = y;
		velX = velY = 0f;
		path.clear();
		pathIndex = 0;
		pathTimer = 0f;
		attackHold = lungeX = lungeY = 0f;
		sync();
	}

	private void die(){
		if (dead) return;
		dead = true;
		status.clear();
		if (ronin != null) ronin.clear();
		//DM-200（2026-12-10）：死亡取消导弹标记（弹药随实例销毁重置；已发射的导弹照常飞行爆炸）
		if (missileMark != null){
			combat.removeMissileMarker( this );
			missileMark = null;
		}
		hp = 0f;
		deathTimer = art.dieDuration() + 0.25f;
		hpBg.visible = false;
		hpFg.visible = false;
		shieldBg.visible = false;
		shieldFg.visible = false;
		selectRing.visible = false;
		combat.onUnitDied( this );
	}

	private void updateDeath( float dt ){
		//淡出结束后尸体不再参与任何绘制/刷帧，避免大战后大量透明单位继续占 draw call
		if (deathFinished) return;
		deathTimer -= dt;
		float total = art.dieDuration() + 0.25f;
		float elapsed = total - Math.max( 0f, deathTimer );
		int step = Math.min( (int)( elapsed * art.dieFps ), art.die.length - 1 );
		setFrame( art.die[step] );
		if (elapsed > art.dieDuration()){
			sprite.alpha( Math.max( 0f, 1f - (elapsed - art.dieDuration()) / 0.25f ) );
		}
		if (deathTimer <= 0f){
			deathFinished = true;
			sprite.visible = false;
			return;
		}
		sync();
	}

	//*************************** 渲染 ***************************

	private void applyArt( HomeUnitArt next ){
		art = next;
		sprite.texture( art.texture );
		sprite.texture.filter( art.smoothArt() ? Texture.LINEAR : Texture.NEAREST,
				art.smoothArt() ? Texture.LINEAR : Texture.NEAREST );
		sprite.scale.set( art.scale );
		//贴图已换，帧索引缓存必须重置，否则 idle[0] 相同会被跳过
		lastSpriteFrame = -1;
		setFrame( art.idle[0] );
	}

	private void animate( float dt ){
		if (attackHold > 0f){
			int step = (int)( (art.attackDuration() - attackHold) * art.attackFps );
			step = Math.max( 0, Math.min( step, art.attack.length - 1 ) );
			setFrame( art.attack[step] );
		} else if (moving){
			animT += dt;
			setFrame( art.run[( (int)( animT * art.runFps ) ) % art.run.length] );
		} else {
			animT += dt;
			setFrame( art.idle[( (int)( animT * art.idleFps ) ) % art.idle.length] );
		}
		if (bombGlow > 0f){
			int g = Math.round( 0xFF - (0xFF - 0x50) * Math.min( 1f, bombGlow ) );
			int b = Math.round( 0xFF - (0xFF - 0x30) * Math.min( 1f, bombGlow ) );
			sprite.hardlight( 0xFF0000 | (g << 8) | b );
		} else {
			sprite.hardlight( hurtTimer > 0f ? 0xFF9A9A : 0xFFFFFF );
		}
	}

	private void setFrame( int frame ){
		//帧索引与朝向都没变时不重复 frame()，省掉每帧的顶点缓冲重传
		if (frame == lastSpriteFrame && sprite.flipHorizontal == lastFlip) return;
		if (art.film().get( frame ) != null){
			lastSpriteFrame = frame;
			lastFlip = sprite.flipHorizontal;
			sprite.frame( art.film().get( frame ) );
		}
	}

	private void sync(){
		//注意：visible 是矿洞视野/潜行用的游戏标记，不能拿来做相机剔除
		sprite.visible = !burrowing || revealed;
		//满血单位隐藏血条（与家园防守战的怪物/士兵口径一致），受伤才显示
		hpBg.visible = hpFg.visible = (!burrowing || revealed) && !dead && hp < maxHp;
		float anchor = sprite.flipHorizontal ? art.frameW - art.anchorX : art.anchorX;
		sprite.x = Math.round( x - anchor * art.scale + lungeX );
		sprite.y = Math.round( y - art.frameH * art.scale + lungeY - (troop.airborne() && !dead ? 9f : 0f) );

		hpBg.x = Math.round( x - 8f );
		hpBg.y = Math.round( sprite.y - 14f );
		hpFg.x = hpBg.x + 1f;
		hpFg.y = hpBg.y + 1f;
		hpFg.scale.x = 14f * Math.max( 0f, Math.min( 1f, hp / Math.max( 1f, maxHp ) ) );

		boolean showShield = shieldMax > 0 && shield > 0 && !dead;
		shieldBg.visible = showShield;
		shieldFg.visible = showShield;
		if (showShield){
			shieldBg.x = hpBg.x;
			shieldBg.y = hpBg.y + 5f;
			shieldFg.x = shieldBg.x + 1f;
			shieldFg.y = shieldBg.y + 1f;
			shieldFg.scale.x = 14f * Math.max( 0f,
					Math.min( 1f, shield / (float)Math.max( 1, shieldMax ) ) );
		}

		selectRing.visible = (burrowing || selected) && !dead;
		selectRing.x = Math.round( (burrowing ? burrowX : x) - 8f );
		selectRing.y = Math.round( (burrowing ? burrowY : y) - 8f );
	}

	//*************************** HomeUnit ***************************

	@Override
	public boolean selectable(){
		return !isFlyCopy() && attacker != combat.mineMode() && targetable();
	}

	@Override public boolean crowdActive(){ return targetable() && (mineEnemy == null || mineEnemy.awake); }
	@Override public boolean crowdAirborne(){ return troop.airborne(); }

	@Override
	public void crowdShift( float dx, float dy ){
		float nx = x + dx, ny = y + dy;
		boolean blocked = troop.airborne()
				? combat.mineMode() && combat.mineWallAt( nx, ny )
				: combat.isBlocked( (int)(nx / 16f), (int)(ny / 16f) );
		if (status.paralyzed() || status.frozen() || nx < 4f || ny < 4f || nx >= combat.worldSize() - 4f || ny >= combat.worldSize() - 4f
				|| blocked) return;
		x = nx;
		y = ny;
	}

	@Override
	public float centerX(){ return x; }

	@Override
	public float centerY(){ return y; }

	float selectionY(){
		return y - 7f - (troop.airborne() ? 9f : 0f);
	}

	public void commandFocus( RaidUnit target ){
		if (status.frozen() || !selectable() || target.attacker == attacker || !canTargetUnit( target )
				|| (!combat.mineMode() && !troop.targetsUnits())) return;
		focusTarget = target;
		focusBlockedFor = 0f;
		hasManualTarget = false;
		retreatSeconds = 0f;
	}

	@Override
	public void commandMove( float tx, float ty ){
		if (status.frozen() || !selectable()) return;
		manual = true;
		focusTarget = null;
		pendingShot = null;
		//DM-200（2026-12-10）：手动行军打断导弹标记（保留弹药，驻留后重新索敌）
		if (missileMark != null){
			combat.removeMissileMarker( this );
			missileMark = null;
		}
		chargeBoost = 1f;
		hasManualTarget = true;
		manualX = tx;
		manualY = ty;
		attackHold = 0f;
		lungeX = lungeY = 0f;
		path.clear();
		pathIndex = 0;
		pathTimer = 0f;
	}

	@Override
	public void onSelected(){ selected = true; }

	@Override
	public void onDeselected(){
		selected = false;
		if (combat.mineMode()) return;
		manual = false;
		hasManualTarget = false;
		focusTarget = null;
		focusBlockedFor = 0f;
		path.clear();
		pathIndex = 0;
		pathTimer = 0f;
	}
}
