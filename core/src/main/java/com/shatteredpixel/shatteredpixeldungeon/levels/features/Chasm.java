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

package com.shatteredpixel.shatteredpixeldungeon.levels.features;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfFeatherFall;
import com.shatteredpixel.shatteredpixeldungeon.journal.Notes;
import com.shatteredpixel.shatteredpixeldungeon.levels.FinaleLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.WeakFloorRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MobSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

public class Chasm implements Hero.Doom {

	public static boolean jumpConfirmed = false;
	private static int heroPos;

	/**
	 * 拟态怪假楼梯坠落标记（2026-11-23）：
	 * 触发方在调用 heroFall 前置位，落地（heroLand）消费并清零，
	 * 用于把本次坠落与普通深渊坠落区分开（死亡提示/排行榜死因）。
	 */
	private static boolean mimicStairFall = false;

	/** 标记下一次坠落来自拟态怪变成的楼梯。 */
	public static void noteMimicStairFall(){
		mimicStairFall = true;
	}
	
	public static void heroJump( final Hero hero ) {
		//小恶魔宝库（支线层）禁止跳楼：点击深渊不再弹确认窗，避免跳出支线或跳过宝库流程
		if (Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel){
			GLog.w( "小恶魔宝库：宝库内无法跳下深渊" );
			return;
		}
		heroPos = hero.pos;
		Game.runOnRenderThread(new Callback() {
			@Override
			public void call() {
				GameScene.show(
						new WndOptions( new Image(Dungeon.level.tilesTex(), 176, 16, 16, 16),
								Messages.get(Chasm.class, "chasm"),
								Messages.get(Chasm.class, "jump"),
								Messages.get(Chasm.class, "yes"),
								Messages.get(Chasm.class, "no") ) {

							private float elapsed = 0f;

							@Override
							public synchronized void update() {
								super.update();
								elapsed += Game.elapsed;
							}

							@Override
							public void hide() {
								if (elapsed > 0.2f){
									super.hide();
								}
							}

							@Override
							protected void onSelect( int index ) {
								if (index == 0 && elapsed > 0.2f) {
									if (Dungeon.hero.pos == heroPos) {
										jumpConfirmed = true;
										hero.resume();
									}
								}
							}
						}
				);
			}
		});
	}
	
	public static void heroFall( int pos ) {
		
		jumpConfirmed = false;
				
		Sample.INSTANCE.play( Assets.Sounds.FALLING );

		//克苏鲁最终BOSS：玩家坠入克苏鲁制造的深渊 = 直接处决（不切场景、不触发复活）
		//判定按「格子」而不是「BOSS 是否活着/阶段」：南极崩裂斩/虚无/坠落/绝望吧留下的深渊是永久地形，
		//BOSS 被击杀、读档后 phase 判定就失效了，旧写法会把玩家正常坠到 31 层（玩家 2026-10-30 报）。
		if (Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.FinaleBossLevel) {
			com.shatteredpixel.shatteredpixeldungeon.levels.FinaleBossLevel finale =
					(com.shatteredpixel.shatteredpixeldungeon.levels.FinaleBossLevel) Dungeon.level;
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cthulhu boss =
					com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cthulhu.find( Dungeon.level );
			boolean cthulhuAbyss = finale.isCthulhuChasm( pos )
					|| (boss != null && boss.phase >= 2 && finale.inArena( pos ));
			if (cthulhuAbyss && Dungeon.hero != null && Dungeon.hero.isAlive()) {
				Dungeon.hero.interrupt();
				Dungeon.hero.die( new com.shatteredpixel.shatteredpixeldungeon.actors.CthulhuExecution(
						com.shatteredpixel.shatteredpixeldungeon.actors.CthulhuExecution.Source.CHASM_FALL ) );
				return;
			}
		}

		Level.beforeTransition();

		if (Dungeon.hero.isAlive()) {
			Dungeon.hero.interrupt();
			InterlevelScene.mode = InterlevelScene.Mode.FALL;

			//最终之地（2026-10-22）：本层可指定跳崖目标深度（默认 -1 = 原版 depth+1）
			int destDepth = Dungeon.level != null ? Dungeon.level.fallDestination(pos) : -1;
			InterlevelScene.fallDestDepth = destDepth > 0 ? destDepth : 0;

			if (Dungeon.level instanceof RegularLevel &&
						((RegularLevel)Dungeon.level).room( pos ) instanceof WeakFloorRoom){
				InterlevelScene.fallIntoPit = true;
				Notes.remove(Notes.Landmark.DISTANT_WELL);
			} else {
				InterlevelScene.fallIntoPit = false;
			}
			Game.switchScene( InterlevelScene.class );
		} else {
			Dungeon.hero.sprite.visible = false;
		}
	}

	@Override
	public void onDeath() {
		Badges.validateDeathFromFalling();

		Dungeon.fail( Chasm.class );
		GLog.n( Messages.get(Chasm.class, "ondeath") );
	}

	public static void heroLand() {
		
		Hero hero = Dungeon.hero;

		//拟态怪假楼梯（2026-11-23）：本次坠落来源为假楼梯 → 提示 + 专属死亡原因
		boolean mimicStair = mimicStairFall;
		mimicStairFall = false;
		if (mimicStair){
			GLog.w( Messages.get( MimicStairFall.class, "fall" ) );
		}
		
		ElixirOfFeatherFall.FeatherBuff b = hero.buff(ElixirOfFeatherFall.FeatherBuff.class);
		
		if (b != null){
			hero.sprite.emitter().burst( Speck.factory( Speck.JET ), 20);
			b.processFall();
			return;
		}
		
		PixelScene.shake( 4, 1f );

		Dungeon.level.occupyCell(hero );
		Buff.prolong( hero, Cripple.class, Cripple.DURATION );

		//The lower the hero's HP, the more bleed and the less upfront damage.
		//Hero has a 50% chance to bleed out at 66% HP, and begins to risk instant-death at 25%
		//拟态怪假楼梯：坠落引发的流血同样归因到假楼梯，保证后续流血致死时死因一致
		Buff.affect( hero, Bleeding.class).set( Math.round(hero.HT / (6f + (6f*(hero.HP/(float)hero.HT)))),
				mimicStair ? MimicStairFall.class : Chasm.class);

		int dmg = Math.max( hero.HP / 2, Random.NormalIntRange( hero.HP / 2, hero.HT / 4 ) );

		//最终之地：首次从古神层跳入31层时至少保留1 HP，避免刚进图就被坠落伤害摔死
		if (Dungeon.level instanceof FinaleLevel) {
			dmg = Math.min(dmg, Math.max(0, hero.HP - 1));
		}

		hero.damage( dmg, mimicStair ? new MimicStairFall() : new Chasm() );
	}

	public static void mobFall( Mob mob ) {
		//飞行单位不会坠渊：引擎 Level.occupyCell 与 PitfallTrap 本身都对 flying 跳过坠落判定。
		//锁链法杖 / 传送锁链法杖把飞行目标（克苏鲁恒为飞行）直接拖到深渊格时也必须遵守，
		//否则 mob.die(Chasm) 会绕过克苏鲁的阶段夹断被强制判死，且精灵随后会被 fall() 擦除。
		if (mob.flying) return;

		if (mob.isAlive()) {
			Buff.prolong(mob, Trap.HazardAssistTracker.class, Trap.HazardAssistTracker.DURATION);
			mob.die( Chasm.class );
			com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketHooks.onChasmKill(mob);
			com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onEnemyVoidDeath(mob);
		}

		//传奇天赋：地形杀（把敌对单位推入悬崖击杀后触发回血与增伤/减伤）
		com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.onMobFellIntoChasm( mob );

		//法典：空即是无——敌人坠崖（内部自判法典/空手/战斗/次数）
		com.shatteredpixel.shatteredpixeldungeon.items.EmptinessCodex.onEnemyFell( mob );

		if (mob.sprite != null) ((MobSprite)mob.sprite).fall();
	}

	// ------------------------------------------------------------------
	// 防误触：单击悬崖格拦截（需在 0.4s 内再次点击同一格才放行）
	// ------------------------------------------------------------------

	private static int lastPitTapCell = -1;
	private static float lastPitTapTime = -1f;
	private static final float PIT_DOUBLE_TAP_INTERVAL = 0.4f;

	/**
	 * 防误触判定（由 GameScene 默认选格监听在 hero.handle 之前调用）。
	 * - 未开启防误触 / 非悬崖格 / 固体格：返回 false（不拦截，走原有逻辑）；
	 * - 开启后单击会跳崖的格：返回 true（吃掉本次点击，不弹跳崖确认）；
	 * - 0.4s 内在同一格双击：返回 false（放行，走原有跳崖确认流程）。
	 */
	public static boolean onPitTap( int cell ) {

		if (!SPDSettings.misclickGuard()) return false;
		if (Dungeon.level == null) return false;
		if (cell < 0 || cell >= Dungeon.level.length()) return false;
		//仅在真正会触发跳崖的格（悬崖且非固体）上拦截，与 Hero.handle 的判定保持一致
		if (!Dungeon.level.pit[cell] || Dungeon.level.solid[cell]) return false;

		float now = Game.timeTotal;
		boolean doubleTap = (lastPitTapCell == cell) && (now - lastPitTapTime) <= PIT_DOUBLE_TAP_INTERVAL;
		lastPitTapCell = cell;
		lastPitTapTime = now;

		if (doubleTap){
			//双击：清除计时并放行
			lastPitTapCell = -1;
			lastPitTapTime = -1f;
			return false;
		}

		//单击：拦截
		return true;
	}
	
	public static class Falling extends Buff {
		
		{
			actPriority = VFX_PRIO;
		}
		
		@Override
		public boolean act() {
			heroLand();
			detach();
			return true;
		}
	}

}
