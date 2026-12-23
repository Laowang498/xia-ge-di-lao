/*
 * 虾哥地牢 · 机关师：防御塔基类。
 *
 * 设计口径：
 *   - 塔是固定的友方 NPC（占格、可被攻击、可拆除），随 Level.mobs 自动存档。
 *   - 每回合结算一次：冷却中则递减；冷却好且有射程内 LOS 敌人则攻击并进入冷却。
 *   - 索敌只遍历 Actor.chars()，不做全图扫描。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.effects.TowerProjectileFx;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.TowerSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

public abstract class Tower extends NPC {

	public TowerType type;
	public int level = 1;
	/** 累计投入零件，用于拆除返还。 */
	public int investedScrap = 0;
	/** 剩余冷却回合。 */
	public int cooldown = 0;
	/** 脱战回血计数（维修 +3：每 2 回合 +1）。 */
	private int regenTicker = 0;

	{
		spriteClass = TowerSprite.class;

		alignment = Alignment.ALLY;
		properties.add( Property.IMMOVABLE );
		properties.add( Property.INORGANIC );

		state = PASSIVE;
		viewDistance = 5;
	}

	public void initialize( TowerType type, int level, int investedScrap ){
		this.type = type;
		this.level = level;
		this.investedScrap = investedScrap;
		HT = HP = towerHPFor( level );
	}

	public abstract int intervalTurns();

	public abstract int rangeCells();

	protected abstract boolean doAttack( Char target );

	/** 塔生命计算钩子（水晶塔受联动攻击降血、冰炮塔受超级炮弹翻倍）。 */
	protected int towerHPFor( int level ){
		return EngineerBalance.towerHP( type, level );
	}

	/** 是否无视墙体/单位阻挡（投矛塔越墙、冰炮塔抛掷）。 */
	protected boolean ignoresWalls(){
		return false;
	}

	@Override
	public String name(){
		return type == null ? "防御塔" : type.displayName;
	}

	@Override
	protected boolean act(){
		if (cooldown > 0){
			cooldown--;
			spend( TICK );
			return true;
		}

		Char target = findTarget();
		if (target == null){
			tickIdleRegen();
			spend( TICK );
			return true;
		}

		if (doAttack( target )){
			//口径为「攻击间隔 N 回合」：本回合已开火，剩余等待 N-1 回合
			//（N=1 表示每回合开火；N=2 表示隔 1 回合再开火）
			int interval = intervalTurns();
			//淘金热：攻速翻倍 = 间隔减半（向上取整，最低 1）
			if (buff( TowerGoldRushBuff.class ) != null){
				interval = Math.max( 1, (interval + 1) / 2 );
			}
			cooldown = Math.max( 0, interval - 1 );
		}
		spend( TICK );
		return true;
	}

	/** 脱战回血：维修 +3 时每 2 回合恢复 1 点生命；受伤或交战中计数清零。 */
	public void tickIdleRegen(){
		if (!EngineerTalentFuncs.towerRegenEnabled() || HP >= HT){
			regenTicker = 0;
			return;
		}
		if (++regenTicker >= 2){
			regenTicker = 0;
			HP++;
		}
	}

	/** 射程内、LOS 可达、距离最近的敌人；同距离取血量最低者。 */
	protected Char findTarget(){
		Char best = null;
		int bestDist = Integer.MAX_VALUE;
		TowerGoldRushBuff goldRush = buff( TowerGoldRushBuff.class );
		int range = rangeCells() * (goldRush != null && goldRush.rangeDouble ? 2 : 1);
		for (Char c : Actor.chars()){
			if (c == this || !c.isAlive() || c.alignment != Alignment.ENEMY){
				continue;
			}
			int dist = Dungeon.level.distance( pos, c.pos );
			if (dist > range){
				continue;
			}
			if (!ignoresWalls()
					&& new Ballistica( pos, c.pos, Ballistica.PROJECTILE ).collisionPos != c.pos){
				continue;
			}
			if (best == null || dist < bestDist
					|| (dist == bestDist && c.HP < best.HP)){
				best = c;
				bestDist = dist;
			}
		}
		return best;
	}

	protected int rollDamage(){
		int damage = Random.NormalIntRange(
				EngineerBalance.minDamage( type, level ),
				EngineerBalance.maxDamage( type, level ) );
		TowerGoldRushBuff buff = buff( TowerGoldRushBuff.class );
		if (buff != null){
			damage = Math.round( damage * (1f + buff.damagePct) );
		}
		//T3 构造物解析：召唤物攻击增幅按比例作用于防御塔
		damage = EngineerTalentFuncs.constructAttackBonus( damage );
		return damage;
	}

	/** 远程单体攻击的公共表现：朝向特效 + 直接伤害。 */
	protected boolean shoot( Char target ){
		if (sprite != null){
			sprite.zap( target.pos );
		}
		target.damage( rollDamage(), this );
		EngineerTalentFuncs.markTarget( target );
		return true;
	}

	/**
	 * 带弹道的远程攻击：朝向/投手动效 + 飞行特效，命中后再结算伤害。
	 * 无 sprite 环境（无头自测）退回即时结算，保证逻辑可测。
	 */
	protected boolean projectileAttack( Char target, String texture, float duration ){
		if (sprite == null || target.sprite == null || sprite.parent == null){
			return shoot( target );
		}

		final Char tgt = target;
		final int dmg = rollDamage();
		final Tower self = this;

		sprite.zap( target.pos );

		PointF from = sprite.center();
		from.y -= sprite.height() * 0.28f;

		sprite.parent.add( new TowerProjectileFx( texture, duration,
				from, target.sprite.destinationCenter(),
				new Callback(){
					@Override
					public void call(){
						//飞行途中目标可能已被其他来源击杀
						if (tgt.isAlive()){
							tgt.damage( dmg, self );
							EngineerTalentFuncs.markTarget( tgt );
						}
					}
				} ) );
		return true;
	}

	// ==================== 受击/交互 ====================

	@Override
	public int defenseSkill( Char enemy ){
		return 6 + Dungeon.depth + level;
	}

	@Override
	public int drRoll(){
		return Random.NormalIntRange( 0, 2 );
	}

	@Override
	public boolean canInteract( Char c ){
		//与其他 NPC 一致：必须相邻才能交互；远处点塔会先寻路靠近
		return c == Dungeon.hero && Dungeon.level.adjacent( pos, c.pos );
	}

	@Override
	public boolean interact( Char c ){
		if (c != Dungeon.hero){
			return true;
		}
		final boolean canUpgrade = level < EngineerBalance.maxLevel( type );
		final Hero hero = Dungeon.hero;
		final boolean ready = hero != null && EngineerBuildCooldown.ready( hero, type );
		final int cd = hero == null ? 0 : EngineerBuildCooldown.remaining( hero, type );

		String info = "等级 " + level + "　生命 " + HP + "/" + HT
				+ "\n伤害 " + EngineerBalance.damageText( type, level )
				+ "　射程 " + rangeCells() + " 格"
				+ (canUpgrade
						? (ready ? "\n升级：不耗材料，进入 " + EngineerBalance.buildCooldown( type ) + " 回合冷却"
								: "\n升级冷却中（剩余 " + cd + " 回合）")
						: "\n已达最高等级");

		final String[] options = canUpgrade
				? new String[]{ "升级", "拆除", "取消" }
				: new String[]{ "拆除", "取消" };

		Game.runOnRenderThread( new Callback(){
			@Override
			public void call(){
				GameScene.show( new WndOptions( name(), info, options ){
					@Override
					protected void onSelect( int index ){
						if (canUpgrade){
							if (index == 0){
								upgrade();
							} else if (index == 1){
								demolish();
							}
						} else if (index == 0){
							demolish();
						}
					}
				} );
			}
		} );
		return true;
	}

	/** 升 1 级：不耗材料，但该塔种须在建造冷却外；升级后刷新冷却并按上限差值补血。 */
	public boolean upgrade(){
		if (level >= EngineerBalance.maxLevel( type )){
			GLog.w( "已达最高等级" );
			return false;
		}
		Hero hero = Dungeon.hero;
		if (hero == null){
			return false;
		}
		if (!EngineerBuildCooldown.ready( hero, type )){
			GLog.w( "升级冷却中（剩余 " + EngineerBuildCooldown.remaining( hero, type ) + " 回合）" );
			return false;
		}

		int oldHT = HT;
		level++;
		HT = towerHPFor( level );
		HP = Math.min( HT, HP + Math.max( 0, HT - oldHT ) );
		cooldown = 0;
		EngineerBuildCooldown.trigger( hero, type );

		GLog.p( name() + " 升级到 L" + level );
		return true;
	}

	/** 主动拆除：直接移除，不返还材料。 */
	public void demolish(){
		GLog.i( "拆除 " + name() );
		die( null );
	}

	// ==================== 存档 ====================

	private static final String TOWER_TYPE = "eng_tower_type";
	private static final String TOWER_LEVEL = "eng_tower_level";
	private static final String TOWER_INVESTED = "eng_tower_invested";
	private static final String TOWER_COOLDOWN = "eng_tower_cooldown";
	private static final String TOWER_REGEN_TICKER = "eng_tower_regen_ticker";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( TOWER_TYPE, type == null ? TowerType.ARROW.name() : type.name() );
		bundle.put( TOWER_LEVEL, level );
		bundle.put( TOWER_INVESTED, investedScrap );
		bundle.put( TOWER_COOLDOWN, cooldown );
		bundle.put( TOWER_REGEN_TICKER, regenTicker );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		TowerType restored = TowerType.ARROW;
		if (bundle.contains( TOWER_TYPE )){
			try {
				restored = TowerType.valueOf( bundle.getString( TOWER_TYPE ) );
			} catch (Exception e){
				//未知塔种：保持默认，避免旧档/未来删塔导致崩溃
				restored = TowerType.ARROW;
			}
		}
		type = restored;
		level = Math.max( 1, bundle.getInt( TOWER_LEVEL ) );
		investedScrap = bundle.getInt( TOWER_INVESTED );
		cooldown = bundle.getInt( TOWER_COOLDOWN );
		regenTicker = bundle.contains( TOWER_REGEN_TICKER ) ? bundle.getInt( TOWER_REGEN_TICKER ) : 0;
	}
}
