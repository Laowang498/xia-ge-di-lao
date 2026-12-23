/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传说天赋「空手道精神」的两个主动技能：
 *  - 饥渴难耐：+50% 移速 5 回合；下两次空手攻击追加 5 + 8% 目标最大生命值的物理伤害。
 *  - 给我砸：抓起 1 格内非 BOSS / 次级BOSS 敌人一起飞到天上（双方均不可选取），
 *            下回合目标先重重落地并结算伤害，随后玩家落地。
 *            主目标 45% 最大生命值物理伤害，2 范围内敌人受 75% 伤害，清除范围内的草与冰块。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.IceBlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormSkillFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.KarateCrackFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class KarateSkills {

	public static final int THIRST_COOLDOWN = 45;
	public static final int SLAM_COOLDOWN = 150;

	// ==================== 饥渴难耐 ====================

	public static void tryCastThirst( Hero hero ) {
		if (!canUse( hero )) return;
		if (hero.buff( KarateThirstCooldown.class ) != null) {
			GLog.w( "饥渴难耐：冷却中" );
			return;
		}
		Buff.affect( hero, KarateThirstBuff.class, 5f );
		Buff.affect( hero, KarateThirstCooldown.class, THIRST_COOLDOWN );
		GLog.p( "饥渴难耐：移动速度 +50%，下两次空手攻击附带额外物理伤害" );
		hero.spendAndNext( Actor.TICK );
	}

	/** 空手命中：消耗一层饥渴难耐，追加 5 + 8% 目标最大生命值的物理伤害。 */
	public static void onUnarmedHit( Hero hero, Char enemy ) {
		if (hero == null || enemy == null || !enemy.isAlive()) return;
		KarateThirstBuff b = hero.buff( KarateThirstBuff.class );
		if (b == null || b.hitsLeft <= 0) return;
		if (!RingOfForce.fightingUnarmed( hero )) return;
		int extra = 5 + Math.round( enemy.HT * 0.08f );
		enemy.damageFromPhysicalAttack( extra, hero );
		b.hitsLeft--;
		if (b.hitsLeft <= 0) b.detach();
	}

	// ==================== 给我砸 ====================

	public static void tryCastSlam( Hero hero ) {
		if (!canUse( hero )) return;
		if (hero.buff( KarateSlamCooldown.class ) != null) {
			GLog.w( "给我砸：冷却中" );
			return;
		}
		GameScene.selectCell( new CellSelector.Listener() {
			@Override
			public void onSelect( Integer cell ) {
				if (cell == null) return;
				if (Dungeon.level.distance( hero.pos, cell ) > 1) {
					GLog.w( "给我砸：目标必须在 1 格范围内" );
					return;
				}
				Char target = Actor.findChar( cell );
				if (target == null || target == hero || target.alignment != Char.Alignment.ENEMY) {
					GLog.w( "给我砸：没有可抓取的目标" );
					return;
				}
				//BOSS 与次级BOSS（含任务BOSS：下水道老鼠/豺狼骗子/大螃蟹等 MINIBOSS）均不可抓取
				if (Char.hasProp( target, Char.Property.BOSS )
						|| Char.hasProp( target, Char.Property.MINIBOSS )
						|| Char.hasProp( target, Char.Property.IMMOVABLE )
						|| target.isUntargetable()) {
					GLog.w( "给我砸：该目标无法被控制" );
					return;
				}
				startSlam( hero, target );
			}

			@Override
			public String prompt() {
				return "给我砸：选择 1 格内可被控制的非 BOSS / 次级BOSS 敌人";
			}
		} );
	}

	private static void startSlam( Hero hero, Char target ) {
		Buff.affect( hero, MobFormSkillFuncs.MobUntargetable.class );
		//2026-11-20：被抓的目标也一起升空，期间同样不可选取
		Buff.affect( target, MobFormSkillFuncs.MobUntargetable.class );
		Buff.affect( target, Paralysis.class, 1f );
		Buff.affect( hero, KarateSlamCooldown.class, SLAM_COOLDOWN );

		KarateSlamCharge charge = Buff.affect( hero, KarateSlamCharge.class );
		charge.victim = target;
		charge.victimId = target.id();
		charge.originCell = hero.pos;
		charge.targetCell = target.pos;
		charge.depth = Dungeon.depth;
		charge.stage = 1;

		//2026-11-20：镜头钉在施放格——升空/砸落全程画面保持地面，
		//怪物落回与裂地特效全程可见，落地后恢复镜头跟随（见 beginSlamDown）
		com.shatteredpixel.shatteredpixeldungeon.effects.anim.Timeline.begin()
				.then( com.shatteredpixel.shatteredpixeldungeon.effects.anim.SpriteAnim.pinCamera( hero ) )
				.start( hero.sprite != null ? hero.sprite.parent : null );

		MobFormSkillFuncs.karateLaunchOutOfScreen( hero );
		MobFormSkillFuncs.karateLaunchOutOfScreen( target );
		GLog.i( "给我砸：你抓起 " + target.name() + " 一同飞向空中……（下回合砸下）" );
		hero.spendAndNext( Actor.TICK );
	}

	private static boolean canUse( Hero hero ) {
		if (hero == null || !hero.isAlive()) return false;
		if (!Dungeon.hasLegendTalent( LegendTalent.KARATE_SPIRIT )) return false;
		if (hero.belongings == null) return false;
		if (hero.belongings.weapon() != null || hero.belongings.secondWep() != null) {
			GLog.w( "空手道精神：需要空手才能使用该技能" );
			return false;
		}
		return true;
	}

	// ==================== 状态 Buff ====================

	/** 饥渴难耐：5 回合加速 + 下两次空手攻击追加伤害。 */
	public static class KarateThirstBuff extends FlavourBuff {
		public int hitsLeft = 2;
		{
			type = buffType.POSITIVE;
			announced = true;
		}
		@Override public int icon() { return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.HASTE; }
		private static final String HITS = "karate_thirst_hits";
		@Override public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( HITS, hitsLeft );
		}
		@Override public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			hitsLeft = bundle.contains( HITS ) ? bundle.getInt( HITS ) : 2;
		}
	}

	public static class KarateThirstCooldown extends FlavourBuff {
		{ type = buffType.NEGATIVE; announced = false; }
	}

	public static class KarateSlamCooldown extends FlavourBuff {
		{ type = buffType.NEGATIVE; announced = false; }
	}

	/** 给我砸：双方飞空 1 回合后，目标先落地结算，玩家随后落地。 */
	public static class KarateSlamCharge extends Buff {
		/** 被抓起的敌人（Buff.target 是英雄本身，存档仅保存 id，防止反序列化出脱离楼层的副本）。 */
		public Char victim;
		public int victimId = -1;
		public int originCell = -1;
		public int targetCell = -1;
		public int depth = -1;
		public int stage = 1;
		/** 正常进入落地演出时置 true，避免 detach() 抢跑打断落地动画。 */
		private boolean settling = false;

		{ type = buffType.NEUTRAL; announced = false; }

		/** 通过实时引用或 Actor ID 取回楼层中的真实目标实体。 */
		public Char resolveVictim() {
			if (victim != null && Actor.chars().contains( victim )) return victim;
			if (victimId > 0) {
				Actor a = Actor.findById( victimId );
				if (a instanceof Char) {
					victim = (Char) a;
					return victim;
				}
			}
			return victim;
		}

		public boolean isVictim( Char ch ) {
			if (ch == null) return false;
			if (ch == victim) return true;
			return victimId > 0 && ch.id() == victimId;
		}

		@Override
		public boolean act() {
			Hero hero = this.target instanceof Hero ? (Hero) this.target : null;
			if (hero == null || !hero.isAlive() || Dungeon.depth != depth) {
				cleanup( hero );
				detach();
				return true;
			}
			if (stage == 1) {
				stage = 2;
				settling = true;
				beginSlamDown( hero );
				spend( TICK );
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		/**
		 * 完整落地演出（2026-11-20 引擎化）：目标先重重落地（裂地/音效/伤害结算），
		 * 0.5 秒后玩家再落地并恢复镜头跟随。
		 * 线程口径：精灵位移与表现回调在渲染线程（Timeline / karateDropBackInPlace 内部
		 * 统一经 Game.runOnRenderThread 投递）；伤害结算经 Actor.scheduleRealtime 投回 actor 线程。
		 */
		private void beginSlamDown( final Hero hero ) {
			final Char main = resolveVictim();
			if (main == null || !main.isAlive()) {
				//目标中途死亡/丢失：直接把玩家放回地面
				MobFormSkillFuncs.karateDropBackInPlace( hero );
				cleanup( hero );
				return;
			}
			final int castDepth = depth;
			MobFormSkillFuncs.karateDropBackInPlace( main, 0.4f, new Runnable() {
				@Override
				public void run() {
					//目标落地（渲染线程）：裂地特效（方案B「尘爆」）+ 震屏 + 音效 + 碎石
					if (main.sprite != null) main.sprite.alpha( 1f );
					PixelScene.shake( 8, 1f );
					Sample.INSTANCE.play( Assets.Sounds.ROCKS );
					CellEmitter.get( main.pos ).burst( Speck.factory( Speck.ROCK ), 24 );
					GameScene.effectOverFog( new KarateCrackFx( main.pos ) );

					//伤害结算：投回 actor 线程执行
					Actor.scheduleRealtime( 0f, new Runnable() {
						@Override
						public void run() {
							if (Dungeon.depth != castDepth) {
								Buff.detach( main, MobFormSkillFuncs.MobUntargetable.class );
								return;
							}
							if (hero.isAlive() && main.isAlive()) {
								resolve( hero, main );
							}
							if (main.isAlive()) {
								Buff.detach( main, MobFormSkillFuncs.MobUntargetable.class );
							}
						}
					} );

					//目标落地后，玩家再落地（0.5s），落地帧恢复镜头跟随
					Actor.scheduleRealtime( 0.35f, new Runnable() {
						@Override
						public void run() {
							MobFormSkillFuncs.karateDropBackInPlace( hero, 0.5f, new Runnable() {
								@Override
								public void run() {
									//渲染线程：玩家落地收尾 + 恢复镜头跟随
									if (hero.sprite != null) hero.sprite.alpha( 1f );
									if (Game.scene() instanceof GameScene
											&& hero.sprite != null && hero.sprite.parent != null) {
										com.shatteredpixel.shatteredpixeldungeon.effects.anim.Timeline.begin()
												.then( com.shatteredpixel.shatteredpixeldungeon.effects.anim
														.SpriteAnim.releaseCamera( hero ) )
												.start( hero.sprite.parent );
									}
								}
							} );
							Buff.detach( hero, MobFormSkillFuncs.MobUntargetable.class );
						}
					} );
				}
			} );
		}

		private void resolve( Hero hero, Char main ) {
			if (main == null) main = resolveVictim();
			if (main == null) return;
			int mainDamage = Math.round( main.HT * 0.45f );
			boolean crit = false;
			if (hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.legend.PearlGauntlet.class ) != null) {
				if (Random.Float() < com.shatteredpixel.shatteredpixeldungeon.actors.mage
						.EvilMageFuncs.magicCritChance( hero )) {
					mainDamage = Math.round( mainDamage * com.shatteredpixel.shatteredpixeldungeon.actors.mage
							.EvilMageFuncs.magicCritMultiplier( hero ) );
					crit = true;
				}
			}
			main.critDamageFloat = crit;
			main.damageFromPhysicalAttack( mainDamage, hero );
			main.critDamageFloat = false;

			int aoe = Math.round( mainDamage * 0.75f );
			int w = Dungeon.level.width();
			for (int dy = -2; dy <= 2; dy++) {
				for (int dx = -2; dx <= 2; dx++) {
					int cell = main.pos + dx + dy * w;
					if (!Dungeon.level.insideMap( cell )) continue;

					//草与冰块：全部击破
					int t = Dungeon.level.map[cell];
					if (t == Terrain.GRASS || t == Terrain.HIGH_GRASS || t == Terrain.FURROWED_GRASS) {
						com.shatteredpixel.shatteredpixeldungeon.levels.Level.set( cell, Terrain.EMPTY );
						GameScene.updateMap( cell );
					}
					Char ch = Actor.findChar( cell );
					if (ch instanceof IceBlock && ch.isAlive()) {
						((IceBlock) ch).die( hero );
					}

					//2 范围敌人：75% 伤害
					if (ch != null && ch != main && ch.alignment == Char.Alignment.ENEMY && ch.isAlive()
							&& Dungeon.level.distance( main.pos, ch.pos ) <= 2) {
						ch.damageFromPhysicalAttack( aoe, hero );
					}
				}
			}
			Dungeon.observe();
			GameScene.updateFog();
		}

		private void cleanup( Hero hero ) {
			if (hero != null) {
				Buff.detach( hero, MobFormSkillFuncs.MobUntargetable.class );
				//异常退出（死亡/换层/目标丢失）：渲染线程里把精灵立刻归位并恢复镜头跟随，
				//避免残留屏幕外 / 镜头永远钉死
				com.watabou.noosa.Game.runOnRenderThread( new com.watabou.utils.Callback() {
					@Override
					public void call() {
						if (hero.sprite != null) {
							com.shatteredpixel.shatteredpixeldungeon.effects.anim.SpriteAnim.snapToCell( hero );
						}
						if (Game.scene() instanceof GameScene) {
							com.shatteredpixel.shatteredpixeldungeon.effects.anim.SpriteAnim
									.releaseCameraNow( hero );
						}
					}
				} );
			}
			final Char v = resolveVictim();
			if (v != null) {
				Buff.detach( v, MobFormSkillFuncs.MobUntargetable.class );
				//被抓目标同样兜底归位（若其精灵尚在场景中）
				com.watabou.noosa.Game.runOnRenderThread( new com.watabou.utils.Callback() {
					@Override
					public void call() {
						if (v.sprite != null && v.sprite.parent != null) {
							com.shatteredpixel.shatteredpixeldungeon.effects.anim.SpriteAnim.snapToCell( v );
						}
					}
				} );
			}
		}

		@Override
		public void detach() {
			//非正常落地流程（死亡/换层/被外部移除）才立即强清，避免抢跑打断正常落地动画
			if (!settling) {
				cleanup( target instanceof Hero ? (Hero) target : null );
			}
			super.detach();
		}

		private static final String TARGET = "karate_slam_target";
		private static final String TARGET_ID = "karate_slam_target_id";
		private static final String ORIGIN = "karate_slam_origin";
		private static final String TARGET_CELL = "karate_slam_cell";
		private static final String DEPTH = "karate_slam_depth";
		private static final String STAGE = "karate_slam_stage";

		@Override public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			int id = victim != null ? victim.id() : victimId;
			if (id > 0) bundle.put( TARGET_ID, id );
			bundle.put( ORIGIN, originCell );
			bundle.put( TARGET_CELL, targetCell );
			bundle.put( DEPTH, depth );
			bundle.put( STAGE, stage );
		}
		@Override public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			victimId = bundle.contains( TARGET_ID ) ? bundle.getInt( TARGET_ID ) : -1;
			victim = null;
			if (victimId <= 0 && bundle.contains( TARGET )) {
				Char legacy = (Char) bundle.get( TARGET );
				if (legacy != null) victimId = legacy.id();
			}
			originCell = bundle.getInt( ORIGIN );
			targetCell = bundle.getInt( TARGET_CELL );
			depth = bundle.getInt( DEPTH );
			stage = bundle.getInt( STAGE );
		}
	}
}
