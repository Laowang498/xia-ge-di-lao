/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 腐莓触手（元素精灵·木灵专精召唤物）：
 * - 三条召唤来源：元素魔杖每3次释放后的首次命中 / 腐莓触手种子成熟 / （光环狂暴为强化而非召唤）；
 * - 属性按召唤时楼层（"层"=Dungeon.depth）固定：血量 25+层×2；攻击 4+层×0.5 ~ 8+层×0.5；
 *   命中 8+层；闪避 4+层×0.5；存续 5回合（法杖召唤）/ 20回合（种子长成）；
 * - 木灵三天赋：狂暴强化（攻速/吸血/流血）、生命强化（召唤时加生命与时长，木光环内再加）、
 *   远程触手（召唤时概率解锁远程：攻击范围扩大2/3/4格、远程伤害×75%、命中概率中毒）；
 * - 远程攻击发射小尖刺弹道（纯表现）；"狂暴"由木元素部署光环每回合刷新（TendrilFrenzy）；
 * - 扎根不动（同原版腐莓触手）：不移动、不漫游，只对视野内目标起反应；
 *   视野 = 攻击距离（近战 1 格；远程触手 = rangedRange+1），另有 IMMOVABLE（不可换位/击退/传送）；
 * - 双击触手所在格 → 主动消散（避免堵路；与到期消散同表现，onGridDoubleTap）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ElementalGuardAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingSpike;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RotLasherSprite;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TendrilLife;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Chains;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRing;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public class Tendril extends Mob
		implements com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.SkillCaster {

	/** 单层最多保留的腐莓触手，避免元素反应/词条连锁造成指数增长。 */
	public static final int MAX_ACTIVE_PER_FLOOR = 8;

	{
		//外观 = 原版同名单位「腐莓触手」actors.mobs.RotLasher 的贴图（RotLasherSprite，sprites/rot_lasher.png）；
		// 绿触手本体即绿色，无需额外染色
		spriteClass = RotLasherSprite.class;

		EXP = 0;
		maxLvl = 0;

		properties.add( Property.INORGANIC );
		//扎根不动：同原版腐莓触手（RotLasher），不移动、不可被换位/击退/传送
		properties.add( Property.IMMOVABLE );
		state = WANDERING = new Rooted();
		viewDistance = 1;	//实际值在 spawn()/读档时按"攻击距离"重算
	}

	/** 扎根待机：原地不动；视野内一出现敌人立刻索敌（不走"随机察觉"门槛，避免远程触手白白空转）。 */
	@Override
	public CharSprite sprite() {
		if (alignment == Char.Alignment.ALLY && spriteClass == RotLasherSprite.class
				&& buff(ElementalGuardAlly.class) != null
				&& com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin.isElfSuccubus(Dungeon.hero)) {
			return new RotLasherSprite(true);
		}
		return super.sprite();
	}

	private class Rooted extends Mob.Wandering {

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			if (enemyInFOV) return noticeEnemy();
			return continueWandering();	//getCloser 恒 false → 原地待机
		}
	}

	//召唤时按楼层（"层"）固定并结算（读档需保留）
	public int atkMin = 4;
	public int atkMax = 8;
	public int accSkill = 8;
	public int evaSkill = 4;

	//远程触手（召唤时概率解锁）
	public boolean ranged = false;
	public int rangedRange = 2;		//攻击距离 = 1 + rangedRange（"扩大2/3/4格"）
	public int rangedPoisonPct = 0;	//远程命中中毒概率（15/30）

	//存续回合
	public float life = 5f;

	//绽放 T4「连体」累计的临时加成（可叠加；持续至本触手消失）
	public int bondAtk = 0;
	public int bondDef = 0;

	//死亡广播防重（不入存档：读档后未死亡的触手必然为 false）
	private boolean bondNotified = false;

	//R2 草地加成：基础防御（伤害减免）区间，落地在草地/含植物格时结算一次；与其它防御来源叠加
	public int drMin = 0;
	public int drMax = 0;

	//R5 召唤物戒指主动行为：冷却与待传送（均为回合数；teleportCell=-1 表示无待传送）
	public float meleeHookCd = 0f;		//近战触手：脱视野消失+传送（冷却 20）
	public float rangedHookCd = 0f;		//远程触手：锁链拉人（冷却 30）
	public float teleportDelay = 0f;	//待传送剩余回合（>0 表示已消失、等待落位）
	public int teleportCell = -1;		//待传送目标格

	private static final Callback NOOP = new Callback() {
		@Override
		public void call() {}
	};

	/** 在指定格召唤一只腐莓触手（属性按当前楼层固定；baseLife = 5/20 回合）。 */
	public static Tendril spawn( Hero hero, int pos, float baseLife ) {
		if (Dungeon.level == null || Dungeon.level.mobs == null) return null;
		int active = 0;
		for (Mob mob : Dungeon.level.mobs) {
			if (mob instanceof Tendril && mob.isAlive()) active++;
		}
		if (active >= MAX_ACTIVE_PER_FLOOR) {
			DeviceCompat.log("Tendril", "spawn capped at " + MAX_ACTIVE_PER_FLOOR);
			return null;
		}

		Tendril t = new Tendril();

		int depth = Dungeon.depth;
		t.HT = t.HP = 25 + depth * 2;
		t.atkMin = 4 + Math.round( depth * 0.5f );
		t.atkMax = 8 + Math.round( depth * 0.5f );
		t.accSkill = 8 + depth;
		t.evaSkill = 4 + Math.round( depth * 0.5f );
		//R1：所有召唤来源的存续回合统一 +10
		t.life = baseLife + 10f;

		//R2：落地瞬间若在草地/犁痕草/草丛或含植物格 → 额外 +40 回合，并获得基础防御（伤害减免）
		if (ElementalStoneFuncs.plantAt( pos )){
			t.life += 40f;
			t.drMax = Math.round( 12 + depth * 0.5f );	//drMin 保持 0：最低 0、最高 round(12+层数×0.5)
		}

		//生命强化：额外最大生命与持续时间；在木元素部署范围内额外获得
		int vit = (hero != null) ? hero.pointsInTalent( Talent.EF_TENDRIL_VITALITY ) : 0;
		if (vit > 0){
			int hpBonus = vit >= 3 ? 25 : vit == 2 ? 15 : 10;
			float durBonus = vit >= 3 ? 15f : vit == 2 ? 10f : 5f;
			t.HT += hpBonus;
			t.HP = t.HT;
			t.life += durBonus;

			if (ElementalStoneFuncs.inWoodAura( pos )){
				int hpBonus2 = vit >= 3 ? 25 : vit == 2 ? 15 : 10;
				float durBonus2 = vit >= 3 ? 20f : vit == 2 ? 15f : 10f;
				t.HT += hpBonus2;
				t.HP = t.HT;
				t.life += durBonus2;
			}
		}

		//远程触手：概率解锁远程能力（射程扩大 2/3/4 格）
		int rng = (hero != null) ? hero.pointsInTalent( Talent.EF_TENDRIL_RANGED ) : 0;
		if (rng > 0){
			int pct = rng >= 3 ? 50 : rng == 2 ? 40 : 30;
			if (Random.Int( 100 ) < pct){
				t.ranged = true;
				t.rangedRange = rng >= 3 ? 4 : rng == 2 ? 3 : 2;
				t.rangedPoisonPct = rng >= 3 ? 30 : rng == 2 ? 15 : 0;
			}
		}

		t.alignment = Char.Alignment.ALLY;
		//扎根不动：视野 = 攻击距离（近战 1 格；远程触手 = rangedRange+1），只对射程内目标起反应
		t.viewDistance = t.ranged ? t.rangedRange + 1 : 1;
		Buff.affect( t, ElementalGuardAlly.class );
		//R7：挂载「存续」显示状态（仅显示，真实存活仍由 life 承担）
		Buff.affect( t, TendrilLife.class );

		GameScene.add( t );
		ScrollOfTeleportation.appear( t, pos );

		return t;
	}

	@Override
	protected boolean act() {

		//存续到期：消散
		life -= TICK;
		if (life <= 0f){
			expire();
			return true;
		}

		//沉默（2026-12-01）：召唤物戒指的锁链拉人/脱视野传送属于主动技能；冷却停表，已打出的预警传送作废
		boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this);
		if (silenced){
			cancelPendingTeleport();
		}

		//R5：主动行为冷却递减（沉默期间停表）
		if (!silenced){
			if (meleeHookCd > 0f) meleeHookCd = Math.max( 0f, meleeHookCd - TICK );
			if (rangedHookCd > 0f) rangedHookCd = Math.max( 0f, rangedHookCd - TICK );
		}

		//R4：在水中每回合回复 5 点生命（满血不溢出）
		if (Dungeon.level.water[pos] && HP < HT){
			int heal = Math.min( 5, HT - HP );
			HP += heal;
			if (sprite != null){
				sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( heal ), FloatingText.HEALING );
			}
		}

		//R5a：结算待传送（上回合打出预警标记 → 本回合落位）
		if (teleportCell >= 0){
			resolveTeleport();
		}

		//R5：佩戴召唤物戒指时的主动行为（近战脱视野 / 远程离射程）
		//注：此处尚未调用 super.act()，enemy 仍是上一回合锁定的目标，可据此判断"已脱离视野/射程"
		if (SummonRing.isWorn() && enemy != null && enemy.isAlive()
				&& !silenced
				&& enemy.alignment == Char.Alignment.ENEMY){
			trySummonRingHook();
		}

		return super.act();
	}

	/** 沉默打断：作废已打出预警标记、尚未落位的传送（冷却保留）。 */
	private void cancelPendingTeleport(){
		if (teleportCell < 0 && teleportDelay <= 0f) return;
		teleportCell = -1;
		teleportDelay = 0f;
		//预警期已挂隐身：一并解除，避免永久隐身
		Invisibility.dispel( this );
	}

	@Override
	public void interruptChargingSkill(){
		cancelPendingTeleport();
	}

	/** R5a：结算待传送——解除隐身并瞬移到预警格。 */
	private void resolveTeleport(){

		teleportDelay -= TICK;
		if (teleportDelay > 0f) return;

		int cell = teleportCell;
		teleportCell = -1;
		teleportDelay = 0f;

		Invisibility.dispel( this );

		if (!isAlive() || cell < 0 || cell >= Dungeon.level.length()) return;

		ScrollOfTeleportation.appear( this, cell );
		if (Dungeon.level.heroFOV[cell]){
			CellEmitter.get( cell ).burst( LeafParticle.GENERAL, 6 );
		}
	}

	/** R5：召唤物戒指主动行为（近战=脱视野消失+次回合传送；远程=锁链把敌人拉到面前）。 */
	private void trySummonRingHook(){

		if (ranged){
			//R5b 远程触手：敌人离开攻击范围（> 1 + rangedRange）→ 锁链拉人（冷却 30，每触手独立）
			if (rangedHookCd > 0f) return;
			if (Dungeon.level.distance( pos, enemy.pos ) <= rangedRange + 1) return;
			if (isChainImmune( enemy )) return;			//霸体/免控/不可被击退/BOSS/次级BOSS：不拉

			int dst = pullTargetCell( enemy.pos );
			if (dst == -1) return;						//无合法落点：不拉、不耗冷却

			rangedHookCd = 30f;

			final Char target = enemy;
			Sample.INSTANCE.play( Assets.Sounds.CHAINS );
			if (sprite != null && sprite.parent != null){
				sprite.parent.add( new Chains( target.pos, dst, Effects.Type.CHAIN, new Callback() {
					@Override
					public void call() {
						if (target != null && target.isAlive() && Actor.chars().contains( target )){
							ScrollOfTeleportation.appear( target, dst );
						}
					}
				} ) );
			} else {
				ScrollOfTeleportation.appear( target, dst );
			}

		} else {
			//R5a 近战触手：敌人脱离视野（> viewDistance）→ 消失 + 预警标记 + 次回合传送（冷却 20，每触手独立）
			if (meleeHookCd > 0f) return;
			if (Dungeon.level.distance( pos, enemy.pos ) <= viewDistance) return;

			int mark = markCellNear( enemy.pos );
			if (mark == -1) return;						//无合法落点：不触发、不耗冷却

			meleeHookCd = 20f;
			teleportCell = mark;
			teleportDelay = 1f;

			GameScene.targetedCell( mark, 1f );			//感叹号预警标记
			Buff.affect( this, Invisibility.class );	//消失（下一回合传送后解除）
		}
	}

	/** R5b：锁链落点——触手相邻可站立空格中，最靠近敌人来向者；无则 -1。 */
	private int pullTargetCell( int enemyPos ){

		int best = -1;
		int bestDist = Integer.MAX_VALUE;
		for (int i : PathFinder.NEIGHBOURS8){
			int c = pos + i;
			if (!isStandable( c )) continue;
			int d = Dungeon.level.distance( c, enemyPos );
			if (d < bestDist){
				bestDist = d;
				best = c;
			}
		}
		return best;
	}

	/** R5a：预警标记格——敌人 1 环内离触手最近的可站立空格；无则 -1。 */
	private int markCellNear( int enemyPos ){

		int best = -1;
		int bestDist = Integer.MAX_VALUE;
		for (int i : PathFinder.NEIGHBOURS8){
			int c = enemyPos + i;
			if (!isStandable( c )) continue;
			int d = Dungeon.level.distance( c, pos );
			if (d < bestDist){
				bestDist = d;
				best = c;
			}
		}
		return best;
	}

	/** 可站立：可通行 + 非悬崖 + 无单位。 */
	private boolean isStandable( int cell ){

		if (cell < 0 || cell >= Dungeon.level.length()) return false;
		return Dungeon.level.passable[cell]
				&& !Dungeon.level.pit[cell]
				&& Actor.findChar( cell ) == null;
	}

	/** R5b：锁链无效目标（霸体/不可被击退 = IMMOVABLE；免控 = MagicImmune；BOSS/次级BOSS；定身）。 */
	private static boolean isChainImmune( Char ch ){

		if (ch == null) return true;
		if (Char.hasProp( ch, Property.IMMOVABLE )) return true;
		if (Char.hasProp( ch, Property.BOSS ) || Char.hasProp( ch, Property.MINIBOSS )) return true;
		if (ch.buff( MagicImmune.class ) != null) return true;
		if (ch.rooted) return true;
		return false;
	}

	private void expire(){
		if (sprite != null && sprite.parent != null){
			sprite.emitter().burst( LeafParticle.GENERAL, 8 );
		}
		die( null );
	}

	// ==================================================================
	// 双击消散（由 GameScene 默认选格监听调用）：双击触手所在格 → 触手消失，避免堵路
	// ==================================================================

	//双击判定（与石巨像/老鼠支援同口径：同格 0.4s 内两次点击）
	private static int lastTapCell = -1;
	private static float lastTapTime = -1f;
	private static final float DOUBLE_TAP_INTERVAL = 0.4f;

	/**
	 * 双击任意格（由 GameScene 默认选格监听调用）：仅对腐莓触手所在格生效。
	 * 返回 true 表示本次点击已被接管（不要走原有点按逻辑）。
	 */
	public static boolean onGridDoubleTap( Hero hero, int cell ){

		if (hero == null || Dungeon.level == null) return false;

		float now = com.watabou.noosa.Game.timeTotal;
		boolean doubleTap = (cell == lastTapCell) && (now - lastTapTime) <= DOUBLE_TAP_INTERVAL;
		lastTapCell = cell;
		lastTapTime = now;

		if (!doubleTap) return false;
		lastTapCell = -1;
		lastTapTime = -1f;

		//双击腐莓触手所在格 → 主动消散（与到期消散同表现：叶子粒子 + 死亡广播连体加成）
		Char ch = Actor.findChar( cell );
		if (ch instanceof Tendril && ch.isAlive()){
			((Tendril) ch).dismiss();
			return true;
		}
		return false;
	}

	/** 主动消散（双击触手）：同到期消散表现，立即腾出所在格。 */
	private void dismiss(){
		expire();
		com.shatteredpixel.shatteredpixeldungeon.utils.GLog.p(
				com.shatteredpixel.shatteredpixeldungeon.messages.Messages.get( Tendril.class, "dismiss" ) );
	}

	/** 扎根不动：永不移动（同原版腐莓触手 RotLasher / 护卫结界 Ward 的写法）。 */
	@Override
	protected boolean getCloser( int target ) {
		return false;
	}

	@Override
	protected boolean getFurther( int target ) {
		return false;
	}

	/** 死亡（被打死/到期消散）：向其他存活触手广播「连体」加成（绽放 T4）。 */
	@Override
	public void die( Object src ) {
		try {
			super.die( src );
		} catch (Throwable t) {
			//死亡回调可能同时触发掉落、特效和连体广播；任何一环失败都不能
			//把攻击方的动画收尾链撕断，否则会表现为卡死。
			Game.reportException( t );
			DeviceCompat.log("Tendril", "die failed: " + t);
			if (Dungeon.level != null) Dungeon.level.mobs.remove( this );
			Actor.remove( this );
		} finally {
			if (!bondNotified){
				bondNotified = true;
				try {
					ElfTalentFuncs.onTendrilDied( this );
				} catch (Throwable t) {
					Game.reportException( t );
					DeviceCompat.log("Tendril", "bond notification failed: " + t);
				}
			}
		}
	}

	/** 连体天赋：累计临时加成（+最大生命同时提高当前生命；攻击/防御累计到伤害与闪避）。 */
	public void addBondBonus( int hp, int atk, int def ){
		if (hp > 0){
			HT += hp;
			HP = Math.min( HT, HP + hp );
		}
		if (atk > 0) bondAtk += atk;
		if (def > 0) bondDef += def;
	}

	/** 攻速：木元素部署光环狂暴 +50%；狂暴强化 +25%/50%/70%。 */
	@Override
	public float attackDelay() {
		float bonus = 0f;
		if (buff( ElfTalentFuncs.TendrilFrenzy.class ) != null){
			bonus += 0.5f;
		}
		int fury = furyPts();
		if (fury > 0){
			bonus += fury >= 3 ? 0.7f : fury == 2 ? 0.5f : 0.25f;
		}
		return super.attackDelay() / (1f + bonus);
	}

	/** 远程：1格外且射程内可攻击（小尖刺弹道）。 */
	@Override
	protected boolean canAttack( Char enemy ) {
		if (enemy == null || enemy == this) return false;
		if (ranged && !Dungeon.level.adjacent( pos, enemy.pos )
				&& Dungeon.level.distance( pos, enemy.pos ) <= rangedRange + 1){
			return super.canAttack( enemy )
					|| new Ballistica( pos, enemy.pos, Ballistica.PROJECTILE ).collisionPos == enemy.pos;
		}
		return super.canAttack( enemy );
	}

	@Override
	public int damageRoll() {
		int dmg = Random.NormalIntRange( atkMin, atkMax );
		//远程伤害只有 75%
		if (ranged && enemy != null && !Dungeon.level.adjacent( pos, enemy.pos )){
			dmg = Math.max( 1, Math.round( dmg * 0.75f ) );
		}
		//连体：累计攻击加成（全额，不受远程折减影响）
		return dmg + bondAtk;
	}

	@Override
	public int attackSkill( Char target ) {
		return accSkill;
	}

	@Override
	public int defenseSkill( Char enemy ) {
		return evaSkill + bondDef;
	}

	/** R2：草地加成的基础防御（伤害减免，0 ~ drMax），与树肤/连体等其它防御来源叠加。 */
	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( drMin, drMax );
	}

	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );

		boolean isRanged = ranged && enemy != null && !Dungeon.level.adjacent( pos, enemy.pos );

		//远程：小尖刺弹道（纯表现，不延迟结算）
		if (isRanged && sprite != null && sprite.parent != null && enemy.sprite != null){
			((MissileSprite) sprite.parent.recycle( MissileSprite.class )).reset(
					sprite, enemy.sprite, new ThrowingSpike(), NOOP );
		}

		//远程触手：命中概率中毒（3回合）
		if (isRanged && rangedPoisonPct > 0 && Random.Int( 100 ) < rangedPoisonPct){
			Poison poison = Buff.affect( enemy, Poison.class );
			if (poison != null && poison.target == enemy){
				poison.set( 3f );
			}
		}

		//狂暴强化：攻击命中有概率附加流血（3回合）
		int fury = furyPts();
		if (fury >= 2 && Random.Int( 100 ) < (fury >= 3 ? 20 : 10)){
			Bleeding bleed = Buff.affect( enemy, Bleeding.class );
			if (bleed != null && bleed.target == enemy){
				bleed.set( 3f );
			}
		}

		return damage;
	}

	/** 命中造成实际伤害后的回调（Char.damage 实际扣血处调用）：狂暴强化吸血（按实际伤害）。 */
	public void onDealtActualDamage( int actual ){
		int fury = furyPts();
		if (fury <= 0 || actual <= 0) return;

		float steal = fury >= 3 ? 0.20f : fury == 2 ? 0.15f : 0.10f;
		int heal = Math.max( 1, Math.round( actual * steal ) );
		HP = Math.min( HT, HP + heal );
		if (sprite != null){
			sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( heal ), FloatingText.HEALING );
		}
	}

	@Override
	public void rollToDropLoot() {
		//召唤物不掉落
	}

	private static int furyPts(){
		Hero hero = Dungeon.hero;
		if (hero == null || hero.subClass != HeroSubClass.WOOD_SPIRIT) return 0;
		return hero.pointsInTalent( Talent.EF_TENDRIL_FURY );
	}

	private static final String ATK_MIN = "atk_min";
	private static final String ATK_MAX = "atk_max";
	private static final String ACC_SKILL = "acc_skill";
	private static final String EVA_SKILL = "eva_skill";
	private static final String RANGED = "ranged";
	private static final String RANGED_RANGE = "ranged_range";
	private static final String RANGED_POISON = "ranged_poison";
	private static final String LIFE = "life";
	private static final String BOND_ATK = "bond_atk";
	private static final String BOND_DEF = "bond_def";
	//R2/R5 新增字段（旧档缺省：防御 0、冷却 0、无待传送）
	private static final String DR_MIN = "dr_min";
	private static final String DR_MAX = "dr_max";
	private static final String MELEE_CD = "melee_hook_cd";
	private static final String RANGED_CD = "ranged_hook_cd";
	private static final String TELE_DELAY = "teleport_delay";
	private static final String TELE_CELL = "teleport_cell";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( ATK_MIN, atkMin );
		bundle.put( ATK_MAX, atkMax );
		bundle.put( ACC_SKILL, accSkill );
		bundle.put( EVA_SKILL, evaSkill );
		bundle.put( RANGED, ranged );
		bundle.put( RANGED_RANGE, rangedRange );
		bundle.put( RANGED_POISON, rangedPoisonPct );
		bundle.put( LIFE, life );
		bundle.put( BOND_ATK, bondAtk );
		bundle.put( BOND_DEF, bondDef );
		bundle.put( DR_MIN, drMin );
		bundle.put( DR_MAX, drMax );
		bundle.put( MELEE_CD, meleeHookCd );
		bundle.put( RANGED_CD, rangedHookCd );
		bundle.put( TELE_DELAY, teleportDelay );
		bundle.put( TELE_CELL, teleportCell );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		atkMin = bundle.getInt( ATK_MIN );
		atkMax = bundle.getInt( ATK_MAX );
		accSkill = bundle.getInt( ACC_SKILL );
		evaSkill = bundle.getInt( EVA_SKILL );
		ranged = bundle.getBoolean( RANGED );
		rangedRange = bundle.getInt( RANGED_RANGE );
		rangedPoisonPct = bundle.getInt( RANGED_POISON );
		life = bundle.getFloat( LIFE );
		bondAtk = bundle.contains( BOND_ATK ) ? bundle.getInt( BOND_ATK ) : 0;
		bondDef = bundle.contains( BOND_DEF ) ? bundle.getInt( BOND_DEF ) : 0;
		drMin = bundle.contains( DR_MIN ) ? bundle.getInt( DR_MIN ) : 0;
		drMax = bundle.contains( DR_MAX ) ? bundle.getInt( DR_MAX ) : 0;
		meleeHookCd = bundle.contains( MELEE_CD ) ? bundle.getFloat( MELEE_CD ) : 0f;
		rangedHookCd = bundle.contains( RANGED_CD ) ? bundle.getFloat( RANGED_CD ) : 0f;
		teleportDelay = bundle.contains( TELE_DELAY ) ? bundle.getFloat( TELE_DELAY ) : 0f;
		teleportCell = bundle.contains( TELE_CELL ) ? bundle.getInt( TELE_CELL ) : -1;
		//viewDistance 不随档保存（Char 字段）：读档后按射程重算，保持"扎根只打射程内"
		viewDistance = ranged ? rangedRange + 1 : 1;
	}
}
