/*
 * 虾哥地牢 —— 剑仙护甲主动技【千万剑决】（耗 80 充能，限千万剑决专精）。
 *
 * 选择 30 格内一个敌人 → 背包所有剑（含主剑）升空环绕目标成剑阵 →
 * 每 0.2 秒飞出一把斩击：主剑 100% 伤害，其余剑 50%，全部走 Hero.shoot
 * 完整投掷链路（命中/暴击/附魔生效，不消耗、不离开背包）。
 *
 * T4 词条：
 *  - 附伤剑：每剑按 10/12/15/20% 概率额外触发该剑自身的攻击特效（词条）。
 *  - 破晓打击：每剑叠 1 层减伤（每层 2/3/4/4%，持续 2/3/4/5 回合，至多 10 层）。
 *  - 净化：释放时移除大部分负面；+2/+3 物理免疫 1/2 回合；+4 重置主动天赋冷却。
 *  - 无尽追击：剑击杀目标时剩余剑转火 30 格内最近敌人；+2/+3 追加 1 剑，
 *    +4 追加 2 剑；+3/+4 每次击杀返还 2%/3% 充能（2026-11-02 玩家口径）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.jianxian;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DawnStrike;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PurifyShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.JianXianLegendFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.LegendArmorSound;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LegendarySwordBag;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.JunWangSword;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.utils.BArray;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class TenMillionSwords extends ArmorAbility {

	/** 目标选择范围（格） */
	public static final int RANGE = 30;

	/** 主剑 / 其余剑的伤害倍率 */
	public static final float MAIN_MULT = 1f;
	public static final float OTHER_MULT = 0.5f;

	{
		baseChargeUse = 80f;
	}

	@Override
	public String targetingPrompt() {
		return Messages.get( this, "prompt" );
	}

	@Override
	public int targetedPos( Char user, int dst ) {
		return new Ballistica( user.pos, dst, Ballistica.PROJECTILE ).collisionPos;
	}

	@Override
	protected void activate( Armor armor, Hero hero, Integer target ) {
		if (target == null) return;

		//2026-10-25：取消「必须选某专精才能使用」的限制（装甲主动技对两个专精都开放）
		if (!Dungeon.level.heroFOV[target]
				|| Dungeon.level.distance( hero.pos, target ) > RANGE) {
			GLog.w( Messages.get( this, "out_of_range" ) );
			return;
		}

		Char dst = Actor.findChar( target );
		if (dst == null || !dst.isAlive() || dst.alignment != Char.Alignment.ENEMY) {
			GLog.w( Messages.get( this, "bad_target" ) );
			return;
		}

		JunWangSword main = JianXianTalentFuncs.findMainSword( hero );
		ArrayList<Weapon> swords = new ArrayList<>();
		if (main != null) swords.add( main );
		for (Weapon w : LegendarySwordBag.gatherSwords( hero )) {
			if (w != main && !swords.contains( w )) swords.add( w );
		}
		if (swords.isEmpty()) {
			GLog.w( Messages.get( this, "no_swords" ) );
			return;
		}

		//确认释放成立后才扣充能
		armor.charge -= chargeUse( hero );
		Item.updateQuickslot();

		applyPurify( hero );

		Invisibility.dispel( hero );
		GLog.p( Messages.get( this, "active" ) );

		if (hero.sprite == null || hero.sprite.parent == null) {
			//无场景精灵（极端情况）：直接同步结算，避免英雄卡在忙碌状态
			for (Weapon w : swords) {
				if (dst.isAlive()) {
					hero.shoot( dst, w, w == main ? MAIN_MULT : OTHER_MULT, 0f, 1f );
					applyTalents( hero, dst, w );
				}
			}
			hero.spendAndNext( 1f );
			return;
		}

		if (hero.sprite != null) hero.sprite.zap( target );
		hero.busy();
		// 选格可能已停留很久；从确认释放起计，不把瞄准等待误判为引擎停车。
		if (hero == Dungeon.hero) Actor.beat();
		hero.sprite.parent.add( new SwordArray( hero, target, swords, main, armor ) );
	}

	/** 净化：移除大部分负面；+2/+3 物理免疫；+4 重置主动天赋冷却。 */
	private void applyPurify( Hero hero ) {
		int p = hero.pointsInTalent( Talent.JX_AB_PURIFY );
		if (p <= 0) return;

		for (Buff b : hero.buffs().toArray( new Buff[0] )) {
			if (b.type != Buff.buffType.NEGATIVE) continue;
			if (!removable( b )) continue;
			b.detach();
		}

		if (p >= 2) {
			Buff.affect( hero, PurifyShield.class, p >= 3 ? 2f : 1f );
		}
		if (p >= 4) {
			Buff.detach( hero, JianXianTalentFuncs.CalmMindCooldown.class );
			Buff.detach( hero, JianXianTalentFuncs.StepSlashCooldown.class );
			Buff.detach( hero, JianXianTalentFuncs.FormationCooldown.class );
			Buff.detach( hero, JianXianTalentFuncs.RideSwordCooldown.class );
			Buff.detach( hero, JianXianTalentFuncs.TransmuteCooldown.class );
		}
	}

	/** 特殊机制类负面不净化（死亡倒计时/厄运/诅咒/降级/死亡印记/词条压制等）。 */
	private static boolean removable( Buff b ) {
		String n = b.getClass().getSimpleName();
		return !n.equals( "DeathCountdown" ) && !n.equals( "Doom" )
				&& !n.equals( "AllInCurse" ) && !n.equals( "Curse" )
				&& !n.equals( "Degrade" ) && !n.equals( "DeathMarkBuff" )
				&& !n.equals( "AffixSuppress" ) && !n.equals( "BossGapImmunity" )
				&& !n.equals( "Dread" ) && !n.equals( "Amok" );
	}

	/** 单剑命中后的 T4 词条结算。 */
	static void applyTalents( Hero hero, Char dst, Weapon sword ) {
		int p = hero.pointsInTalent( Talent.JX_AB_EXTRA_PROC );
		if (p > 0 && dst.isAlive()) {
			float[] chance = {0.10f, 0.12f, 0.15f, 0.20f};
			if (Random.Float() < chance[Math.min( p, 4 ) - 1]) {
				//附伤剑：额外走一次该剑自身的词条触发；技能类词条由词条系统按既有概率/伤害口径结算
				com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixCombatFuncs
						.onMeleeProc( sword, hero, dst );
			}
		}

		int q = hero.pointsInTalent( Talent.JX_AB_DAWN );
		if (q > 0 && dst.isAlive()) {
			float[] pct = {0.02f, 0.03f, 0.04f, 0.04f};
			float[] dur = {2f, 3f, 4f, 5f};
			int i = Math.min( q, 4 ) - 1;
			DawnStrike d = Buff.prolong( dst, DawnStrike.class, dur[i] );
			d.stacks = Math.min( DawnStrike.MAX_STACKS, d.stacks + 1 );
			d.pct = pct[i];
		}
	}

	@Override
	public int icon() {
		return HeroIcon.JX_TEN_MILLION_SWORDS;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{ Talent.JX_AB_EXTRA_PROC, Talent.JX_AB_DAWN,
				Talent.JX_AB_PURIFY, Talent.JX_AB_PURSUIT, Talent.HEROIC_ENERGY };
	}

	//==================== 剑阵演出 ====================

	/**
	 * 升空 → 环绕目标 → 每 0.2 秒一把飞向目标 → 命中后飞回英雄。
	 * 剑只作为视觉素材出现，始终留在背包里（不 detach / 不落地面）。
	 */
	public static class SwordArray extends Group {

		private static final float INTERVAL = 0.2f;
		private static final float ORBIT_RADIUS = 14f;
		private static final float ORBIT_SPEED = 1.8f;

		private static final float RISE_TIME = 0.35f;

		private final Hero hero;
		private final ArrayList<Weapon> queue;
		private final ArrayList<ItemSprite> orbit = new ArrayList<>();
		private final ArrayList<PointF> starts = new ArrayList<>();
		private final ArrayList<Shot> shots = new ArrayList<>();
		private final JianXianLegendFx.Cast visual;
		private final JunWangSword main;
		private final Armor armor;

		private int targetCell;
		/** 最近一次转火/击杀的参照格，用于找最近的敌人（不影响剑阵视觉中心） */
		private int focusCell;
		private Char target;
		private int launched = 0;
		private int returning = 0;
		private float timer = RISE_TIME;
		private float age = 0f;
		private boolean finished = false;
		/** 整段演出的硬上限（秒）：正常收尾远早于此，超时说明回调丢了；追加剑会顺延 */
		private float maxLife;

		private static class Shot {
			Weapon sword;
			Char target;
			int cell;
			boolean landed = false;
			int visualIndex;
		}

		public SwordArray( Hero hero, int targetCell, ArrayList<Weapon> swords, JunWangSword main,
				Armor armor ) {
			super();
			this.hero = hero;
			this.targetCell = targetCell;
			this.focusCell = targetCell;
			this.target = Actor.findChar( targetCell );
			this.queue = new ArrayList<>( swords );
			this.main = main;
			this.armor = armor;
			this.maxLife = 2.5f + 0.3f * swords.size();
			visual = JianXianLegendFx.begin( hero, targetCell, swords, main );

			PointF center = DungeonTilemap.raisedTileCenterToWorld( targetCell );
			PointF from = hero.sprite != null ? hero.sprite.center() : center;
			for (int i = 0; i < swords.size(); i++) {
				ItemSprite s = new ItemSprite( swords.get( i ).image() );
				s.scale.set( 0.75f );
				s.camera = hero.sprite != null ? hero.sprite.camera() : null;
				float a = i * (float)(Math.PI * 2.0) / swords.size();
				s.x = center.x + (float)Math.cos( a ) * ORBIT_RADIUS - s.width() * 0.75f / 2f;
				s.y = center.y + (float)Math.sin( a ) * ORBIT_RADIUS - s.height() * 0.75f / 2f;
				add( s );
				orbit.add( s );
				starts.add( new PointF( from.x - s.width() * 0.75f / 2f,
						from.y - s.height() * 0.75f / 2f ) );
			}
		}

		@Override
		public void draw() {
			// 保留原剑阵的位置、回调与计时，仅在升空方案接管时跳过重复绘制。
			if (visual == null || !visual.ascending()) super.draw();
		}

		@Override
		public void update() {
			super.update();
			if (finished) return;

			if (hero == null || hero.sprite == null || hero.sprite.parent == null || !hero.isAlive()) {
				abort();
				return;
			}

			//兜底：投掷精灵的命中回调有概率丢（被回收/被别的动画顶掉），丢了就永远等不到
			//activeShots()/returning 归零 → 英雄停在 busy()，actor 线程彻底不醒（左下角一直转圈）。
			//给整段演出一个硬上限：超时强制收尾，宁可少结算几把剑也不能卡死整局。
			if (age > maxLife){
				if (visual != null) visual.cancel();
				finish();
				return;
			}

			orbit();
			timer -= Game.elapsed;

			if (timer <= 0f && !queue.isEmpty()) {
				if (target == null || !target.isAlive()) {
					if (target != null) focusCell = target.pos;
					target = pickRetarget( focusCell );
				}
				launchNext();
				timer = INTERVAL;
			}

			if (queue.isEmpty() && activeShots() == 0 && returning == 0) {
				finish();
			}
		}

		private void orbit() {
			age += Game.elapsed;
			float rise = Math.min( 1f, age / RISE_TIME );
			PointF center = DungeonTilemap.raisedTileCenterToWorld( targetCell );
			float base = Game.timeTotal * ORBIT_SPEED;
			for (int i = 0; i < orbit.size(); i++) {
				ItemSprite s = orbit.get( i );
				if (!s.visible) continue;
				float a = base + i * (float)(Math.PI * 2.0) / orbit.size();
				float ox = center.x + (float)Math.cos( a ) * ORBIT_RADIUS - s.width() * 0.75f / 2f;
				float oy = center.y + (float)Math.sin( a ) * ORBIT_RADIUS - s.height() * 0.75f / 2f;
				PointF start = starts.get( i );
				s.x = start.x + (ox - start.x) * rise;
				s.y = start.y + (oy - start.y) * rise;
			}
		}

		private int activeShots() {
			int n = 0;
			for (Shot s : shots) if (!s.landed) n++;
			return n;
		}

		// 仅实际进度节点续心跳，不按帧续、不改回合，丢失回调仍走原有兜底。
		private void reportProgress() {
			if (!finished && hero == Dungeon.hero && hero.isAlive() && !hero.ready) Actor.beat();
		}

		private void launchNext() {
			reportProgress();
			Weapon w = queue.remove( 0 );
			PointF from = hero.sprite.center();
			if (launched < orbit.size()) {
				ItemSprite src = orbit.get( launched );
				from = src.center();
				src.visible = false;
			}
			launched++;

			Shot s = new Shot();
			s.visualIndex = launched - 1;
			s.sword = w;
			s.target = target;
			s.cell = target != null ? target.pos : targetCell;
			shots.add( s );
			fire( s, from );
		}

		private void fire( final Shot s, PointF from ) {
			if (visual != null) visual.launch( s.visualIndex, s.cell, from );
			MissileSprite m = visual != null && visual.ascending() ? visual.missile()
					: (MissileSprite) hero.sprite.parent.recycle( MissileSprite.class );
			m.reset( from, DungeonTilemap.raisedTileCenterToWorld( s.cell ), s.sword, new Callback() {
				@Override
				public void call() {
					onHit( s );
				}
			} );
			m.angularSpeed = 0f;
			m.trail = true;
		}

		private void onHit( Shot s ) {
			reportProgress();
			s.landed = true;

			Char dst = s.target;
			//飞行途中原目标死亡：改打当前重选的目标
			if (dst == null || !dst.isAlive()) {
				dst = (target != null && target.isAlive()) ? target : null;
			}

			int visualCell = dst == null ? s.cell : dst.pos;
			boolean visualHit = false;
			if (dst != null && dst != hero && dst.isAlive()) {
				try {
					//副剑（非主剑）命中：附伤 ×0.2 / 诅咒不触发 / 词条技能概率 ×0.2（2026-10-26 用户口径）
					boolean subSword = s.sword != main;
					if (subSword) com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
							.JianXianTalentFuncs.subSwordHitBegin();
					boolean hit;
					try (LegendArmorSound.Strike sound = LegendArmorSound.sword(hero,
							visual == null ? null : visual.touchCue(s.visualIndex, visualCell))) {
						hit = hero.shoot( dst, s.sword,
								s.sword == main ? MAIN_MULT : OTHER_MULT, 0f, 1f );
					} finally {
						if (subSword) com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
								.JianXianTalentFuncs.subSwordHitEnd();
					}
					visualHit = hit;
					if (hit) applyTalents( hero, dst, s.sword );
					if (!dst.isAlive()) onKill( dst, s.sword );
				} catch (Throwable t) {
					t.printStackTrace();
				}
			}

			if (visual != null) visual.arrive( s.visualIndex, visualCell, visualHit,
					queue.isEmpty() && activeShots() == 0 );
			flyBack( s );
		}

		private void flyBack( Shot s ) {
			if (hero == null || hero.sprite == null || hero.sprite.parent == null) return;
			returning++;
			MissileSprite m = visual != null && visual.ascending() ? visual.missile()
					: (MissileSprite) hero.sprite.parent.recycle( MissileSprite.class );
			m.reset( s.cell, hero.sprite, s.sword, new Callback() {
				@Override
				public void call() {
					reportProgress();
					returning--;
				}
			} );
			m.angularSpeed = 720f;
			m.trail = true;
		}

		/**
		 * 无尽追击：剑击杀目标后，剩余剑转火 30 格内最近的可见敌人；
		 * +2/+3 追加 1 把剑、+4 追加 2 把（从背包随机抽，排除击杀剑）；
		 * +3/+4 每次击杀返还 2%/3% 充能。击杀可连锁。
		 */
		private void onKill( Char dead, Weapon killer ) {
			int p = hero.pointsInTalent( Talent.JX_AB_PURSUIT );
			if (p <= 0) return;

			//每次击杀都返还（含追加剑/连锁击杀）
			if (p >= 3 && armor != null) {
				armor.charge = Math.min( 100f, armor.charge + (p >= 4 ? 3f : 2f) );
				Item.updateQuickslot();
			}

			//追加剑：全背包（含未装备的主剑），排除击杀剑；不消耗、不离开背包
			if (p >= 2) {
				JunWangSword m = JianXianTalentFuncs.findMainSword( hero );
				ArrayList<Weapon> pool = new ArrayList<>();
				if (m != null && m != killer) pool.add( m );
				for (Weapon w : LegendarySwordBag.gatherSwords( hero )) {
					if (w != killer && w != m && !pool.contains( w )) pool.add( w );
				}
				int extra = p >= 4 ? 2 : 1;
				for (int i = 0; i < extra && !pool.isEmpty(); i++) {
					addExtraSword( pool.remove( Random.Int( pool.size() ) ) );
					maxLife += 0.3f;
				}
			}

			//转火：以死者位置为参照找最近的可见敌人
			focusCell = dead.pos;
			target = nearestEnemy( focusCell, RANGE );
		}

		/** 追加剑加入剑阵：剑阵多一把视觉剑，排队等前面的剑出完再飞出。 */
		private void addExtraSword( Weapon w ) {
			if (visual != null) visual.extra( w, main );
			ItemSprite s = new ItemSprite( w.image() );
			s.scale.set( 0.75f );
			s.camera = hero.sprite != null ? hero.sprite.camera() : null;
			PointF center = DungeonTilemap.raisedTileCenterToWorld( targetCell );
			float a = orbit.size() * (float)(Math.PI * 2.0) / (orbit.size() + 1);
			s.x = center.x + (float)Math.cos( a ) * ORBIT_RADIUS - s.width() * 0.75f / 2f;
			s.y = center.y + (float)Math.sin( a ) * ORBIT_RADIUS - s.height() * 0.75f / 2f;
			add( s );
			orbit.add( s );
			starts.add( new PointF( s.x, s.y ) );
			queue.add( w );
		}

		/** 指定格 range 内、英雄视野中最近的敌人（不含英雄自身）。 */
		private Char nearestEnemy( int center, int range ) {
			if (center < 0 || center >= Dungeon.level.length()) return null;
			Char best = null;
			int bestDist = Integer.MAX_VALUE;
			for (Char c : Actor.chars()) {
				if (c == null || c == hero || !c.isAlive()) continue;
				if (c.alignment != Char.Alignment.ENEMY) continue;
				if (!Dungeon.level.heroFOV[c.pos]) continue;
				int d = Dungeon.level.distance( center, c.pos );
				if (d <= range && d < bestDist) {
					bestDist = d;
					best = c;
				}
			}
			return best;
		}

		private Char pickRetarget( int center ) {
			if (center < 0 || center >= Dungeon.level.length()) return null;
			//无尽追击：+1 起改为转火指定范围内最近的敌人；0 级保留原随机 4 格转火
			if (hero.pointsInTalent( Talent.JX_AB_PURSUIT ) >= 1) {
				return nearestEnemy( center, RANGE );
			}
			PathFinder.buildDistanceMap( center, BArray.not( Dungeon.level.solid, null ), 4 );
			ArrayList<Char> cand = new ArrayList<>();
			for (int i = 0; i < PathFinder.distance.length; i++) {
				if (PathFinder.distance[i] == Integer.MAX_VALUE) continue;
				if (!Dungeon.level.heroFOV[i]) continue;
				Char c = Actor.findChar( i );
				if (c == null || c == hero || !c.isAlive()) continue;
				if (c.alignment != Char.Alignment.ENEMY) continue;
				cand.add( c );
			}
			return cand.isEmpty() ? null : Random.element( cand );
		}

		private void finish() {
			if (visual != null) visual.complete();
			finished = true;
			queue.clear();
			releaseTurn();
			kill();
		}

		private void abort() {
			if (visual != null) visual.cancel();
			finished = true;
			queue.clear();
			releaseTurn();
			kill();
		}

		/** 把英雄从 busy() 里放出来（本演出是唯一收尾者；已就绪时不动，避免重复耗时） */
		private void releaseTurn() {
			if (hero != null && hero.isAlive() && !hero.ready) {
				hero.spendAndNext( 1f );
			}
		}

		/**
		 * 最后一道闸：不论被谁销毁（含整个场景销毁导致的连坐 kill），
		 * 只要演出还没收尾，就必须把英雄的回合放掉 ——
		 * 否则英雄永远 busy、Actor.current 永远指着英雄、actor 线程再也叫不醒。
		 */
		@Override
		public void kill() {
			if (!finished) {
				if (visual != null) visual.cancel();
				finished = true;
				queue.clear();
				releaseTurn();
			}
			super.kill();
			// 皮肤剑阵的原始图标不进回收池；及时释放对应 GPU 缓冲。
			if (visual != null && parent != null) {
				parent.erase( this );
				destroy();
			}
		}
	}
}
