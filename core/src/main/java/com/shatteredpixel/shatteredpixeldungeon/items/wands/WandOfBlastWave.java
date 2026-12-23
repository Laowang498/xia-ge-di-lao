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

package com.shatteredpixel.shatteredpixeldungeon.items.wands;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Door;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TenguDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

public class WandOfBlastWave extends DamageWand {

	{
		image = ItemSpriteSheet.WAND_BLAST_WAVE;

		collisionProperties = Ballistica.PROJECTILE;
	}

	public int min(int lvl){
		return 1+lvl;
	}

	public int max(int lvl){
		return 3+3*lvl;
	}

	@Override
	public void onZap(Ballistica bolt) {
		Sample.INSTANCE.play( Assets.Sounds.BLAST );
		BlastWave.blast(bolt.collisionPos);

		//presses all tiles in the AOE first, with the exception of tengu dart traps
		for (int i : PathFinder.NEIGHBOURS9){
			if (!(Dungeon.level.traps.get(bolt.collisionPos+i) instanceof TenguDartTrap)) {
				Dungeon.level.pressCell(bolt.collisionPos + i);
			}
		}

		//throws other chars around the center.
		for (int i  : PathFinder.NEIGHBOURS8){
			Char ch = Actor.findChar(bolt.collisionPos + i);

			if (ch != null){
				wandProc(ch, chargesPerCast());
				if (ch.alignment != Char.Alignment.ALLY) ch.damage(damageRoll(), this);

				//do not push chars that are dieing over a pit, or that move due to the damage
				if ((ch.isAlive() || ch.flying || !Dungeon.level.pit[ch.pos])
						&& ch.pos == bolt.collisionPos + i) {
					Ballistica trajectory = new Ballistica(ch.pos, ch.pos + i, Ballistica.MAGIC_BOLT | Ballistica.IGNORE_CHAIN_FENCE);
					int strength = Math.round(1.5f + buffedLvl() / 2f);
					throwChar(ch, trajectory, strength, false, true, this);
				}

			}
		}

		//throws the char at the center of the blast
		Char ch = Actor.findChar(bolt.collisionPos);
		if (ch != null){
			wandProc(ch, chargesPerCast());
			ch.damage(damageRoll(), this);

			//do not push chars that are dieing over a pit, or that move due to the damage
			if ((ch.isAlive() || ch.flying || !Dungeon.level.pit[ch.pos])
					&& bolt.path.size() > bolt.dist+1 && ch.pos == bolt.collisionPos) {
				Ballistica trajectory = new Ballistica(ch.pos, bolt.path.get(bolt.dist + 1), Ballistica.MAGIC_BOLT | Ballistica.IGNORE_CHAIN_FENCE);
				int strength = buffedLvl() + 3;
				throwChar(ch, trajectory, strength, false, true, this);
			}
		}
		
	}

	public static void throwChar(final Char ch, final Ballistica trajectory, int power,
	                             boolean closeDoors, boolean collideDmg, Object cause){
		if (ch.properties().contains(Char.Property.BOSS)) {
			power = (power+1)/2;
		}

		//力量被倍率算成 0/负数时直接结束：否则 Math.min 会得到负下标，path.get 越界崩溃
		if (power <= 0) return;

		int dist = Math.min(trajectory.dist, power);

		boolean collided = dist == trajectory.dist;

		if (ch.rooted
				|| ch.properties().contains(Char.Property.IMMOVABLE)) return;

		//large characters cannot be moved into non-open space
		if (Char.hasProp(ch, Char.Property.LARGE)) {
			for (int i = 1; i <= dist; i++) {
				if (!Dungeon.level.openSpace[trajectory.path.get(i)]){
					dist = i-1;
					collided = true;
					break;
				}
			}
		}

		//用 findBlockingChar 而不是 findChar：无碰撞体积的单位（炸弹小人 / 事件 NPC）不该挡击退
		//dist == 0 时 path[0] 就是被击退者自己的格子，不能把自己当成挡路单位；
		//否则“贴墙击退”会直接 dist=-1 返回，麻痹与撞击结算全部失效（2026-10-29 修）
		if (dist > 0 && Actor.findBlockingChar(trajectory.path.get(dist)) != null){
			dist--;
			collided = true;
		}

		final int newPos = trajectory.path.get(dist);

		//撞墙（紧贴墙 / 体型过大挤不动 / 去路被挡）：位置不变，但撞击伤害与麻痹照常结算。
		//原写法 dist <= 0 直接 return，这才是"击退到墙上却没麻痹"的成因（2026-10-27）
		if (newPos == ch.pos) {
			if (collided && collideDmg && ch.isActive()) {
				collide(ch, 0, cause);
			}
			return;
		}

		final int finalDist = dist;
		final boolean finalCollided = collided && collideDmg;
		final int initialpos = ch.pos;

		//【2026-10-29 击退顺序】先落位、后演出：
		//逻辑位置立刻更新（与拉拽类 Pushing 的既有做法一致），Pushing 只负责滑行表现；
		//滑行期间 Pushing 会锁住该角色的回合，等落位回调（撞击/踩格/关门）结算完才放行。
		//这样敌人不会在旧位置先行动，也不会出现“先行动一次、然后才被推走”的顺序错乱。
		ch.pos = newPos;
		com.shatteredpixel.shatteredpixeldungeon.actors.Displacement.notify( ch, initialpos, newPos );

		//撞击/踩格/关门/视野刷新：有精灵可演出时放到滑行落位回调里；没有精灵时直接同步结算
		Runnable landed = new Runnable() {
			@Override
			public void run() {
				if (ch.pos != newPos) {
					//滑行期间被其它位移改写：以真实位置为准，不重复结算
					if (ch.sprite != null) ch.sprite.place(ch.pos);
					return;
				}
				if (finalCollided && ch.isActive()) {
					collide(ch, finalDist, cause);
				}
				if (closeDoors && Dungeon.level.map[initialpos] == Terrain.OPEN_DOOR){
					Door.leave(initialpos);
				}
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuYinArena.onNonTeleportMove(ch, initialpos, newPos);
				if (ch.isAlive()) Dungeon.level.occupyCell(ch);
				if (ch == Dungeon.hero){
					Dungeon.observe();
					GameScene.updateFog();
				} else if (Dungeon.level.heroFOV[initialpos] != Dungeon.level.heroFOV[newPos]){
					Dungeon.observe();
				}
			}
		};

		if (ch.sprite != null && ch.sprite.parent != null) {
			Actor.add(new Pushing(ch, initialpos, newPos, new Callback() {
				public void call() {
					landed.run();
				}
			}));
		} else {
			//视野外/未挂接：没有滑行动画，但逻辑必须照常落地，不能被整段吞掉
			landed.run();
		}
	}

	/**
	 * 撞击结算：按撞墙距离给伤害 + 麻痹；英雄被自己弹死时走失败流程。
	 * dist = 0 表示原地贴墙（推不动），只给最低限度的麻痹、不造成伤害。
	 */
	private static void collide( Char ch, int dist, Object cause ){
		if (dist > 0) {
			ch.damage(Random.NormalIntRange(dist, 2*dist), new Knockback());
		}
		if (ch.isActive()) {
			Paralysis.prolong(ch, Paralysis.class, 1 + dist/2f);
		} else if (ch == Dungeon.hero){
			if (cause instanceof Wand || cause instanceof Weapon.Enchantment){
				Badges.validateDeathFromFriendlyMagic();
			}
			GLog.n(Messages.get(WandOfBlastWave.class, "knockback_ondeath"));
			Dungeon.fail(cause);
		}
	}

	public static class Knockback{}

	@Override
	public void onHit(MagesStaff staff, Char attacker, Char defender, int damage) {

		if (defender.buff(Paralysis.class) != null && defender.buff(BWaveOnHitTracker.class) == null){
			defender.buff(Paralysis.class).detach();
			int dmg = Hero.heroDamageIntRange(8+2*buffedLvl(), 12+3*buffedLvl());
			defender.damage(Math.round(procChanceMultiplier(attacker) * dmg), this);
			BlastWave.blast(defender.pos);
			Sample.INSTANCE.play( Assets.Sounds.BLAST );

			//brief immunity, to prevent stacking absurd damage with it with things like para gas
			Buff.prolong(defender, BWaveOnHitTracker.class, 3f);
		}
	}

	public static class BWaveOnHitTracker extends FlavourBuff{}

	@Override
	public String upgradeStat2(int level) {
		return Integer.toString(3 + level);
	}

	@Override
	public void fx(Ballistica bolt, Callback callback) {
		MagicMissile.boltFromChar( curUser.sprite.parent,
				MagicMissile.FORCE,
				curUser.sprite,
				bolt.collisionPos,
				callback);
		Sample.INSTANCE.play(Assets.Sounds.ZAP);
	}

	@Override
	public void staffFx(MagesStaff.StaffParticle particle) {
		particle.color( 0x664422 ); particle.am = 0.6f;
		particle.setLifespan(3f);
		particle.speed.polar(Random.Float(PointF.PI2), 0.3f);
		particle.setSize( 1f, 2f);
		particle.radiateXY(2.5f);
	}

	public static class BlastWave extends Image {

		private static final float TIME_TO_FADE = 0.2f;

		private float time;
		private float size;

		public BlastWave(){
			super(Effects.get(Effects.Type.RIPPLE));
			origin.set(width / 2, height / 2);
		}

		public void reset(int pos, float size) {
			revive();

			x = (pos % Dungeon.level.width()) * DungeonTilemap.SIZE + (DungeonTilemap.SIZE - width) / 2;
			y = (pos / Dungeon.level.width()) * DungeonTilemap.SIZE + (DungeonTilemap.SIZE - height) / 2;

			resetColor();
			scale.set(0);

			time = TIME_TO_FADE;
			this.size = size;
		}

		@Override
		public void update() {
			super.update();

			if ((time -= Game.elapsed) <= 0) {
				kill();
			} else {
				float p = time / TIME_TO_FADE;
				alpha(p);
				scale.y = scale.x = (1-p)*size;
			}
		}

		public static void blast(int pos) {
			blast(pos, 3);
		}

		public static void blast(int pos, float radius) {
			blast(pos, radius, -1);
		}

		public static void blast(int pos, float radius, int hardLight){
			Group parent = Dungeon.hero.sprite.parent;
			BlastWave b = (BlastWave) parent.recycle(BlastWave.class);
			parent.bringToFront(b);
			b.reset(pos, radius);
			if (hardLight != -1){
				b.hardlight(hardLight);
			}
		}

	}
}
