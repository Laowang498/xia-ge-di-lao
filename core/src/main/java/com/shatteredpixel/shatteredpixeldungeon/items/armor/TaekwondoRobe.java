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

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTaekwondoSkills;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 跆拳道黑袍（5 阶护甲，成就「功夫擂主」解锁）。
 *
 * 基础：抵挡 0~4 伤害、需 10 力量；穿戴即放下武器并锁定武器槽。
 * 穿戴：+20% 闪避、+30% 攻速、+30% 移速、空手 4~26 伤害。
 * 每级：+4% 闪避（至多 60%）、+10% 攻速（至多 100%）、+10% 移速（至多 100%）、
 *       +1 最小 / +4 最大 空手伤害。
 * 快捷栏点击弹出 3 个主动技能（千拳万语 / 回旋踢 / 会心防守），仅在装备时可用。
 */
public class TaekwondoRobe extends MartialRobe {

	public static final String AC_SKILLS = "SKILLS";

	//技能冷却（回合）
	public static final int FIST_COOLDOWN  = 200;
	public static final int KICK_COOLDOWN  = 90;
	public static final int GUARD_COOLDOWN = 100;

	//千拳万语最远目标距离（格）
	private static final int FIST_RANGE = 2;
	//回旋踢最大击退距离（格）
	private static final int KICK_KNOCKBACK = 5;

	{
		image = ItemSpriteSheet.TAEKWONDO_ROBE;
		bones = false;
	}

	public TaekwondoRobe() {
		super( 5 );
	}

	@Override
	public boolean hasIntrinsicActiveAbility() {
		return true;
	}

	// ==== 抵挡数值：0~4 起，逐级 +1（覆盖 5 阶护甲的默认高防）====
	@Override
	public int DRMax( int lvl ) {
		if (Dungeon.isChallenged( Challenges.NO_ARMOR )) {
			return 1 + lvl + augment.defenseFactor( lvl );
		}
		return 4 + lvl + augment.defenseFactor( lvl );
	}

	// ==== 增益/伤害曲线 ====
	@Override
	protected float evasionBonus( int lvl ) {
		return Math.min( 0.20f + 0.04f * lvl, 0.60f );
	}

	@Override
	protected float attackSpeedBonus( int lvl ) {
		return Math.min( 0.30f + 0.10f * lvl, 1.00f );
	}

	@Override
	protected float moveSpeedBonus( int lvl ) {
		return Math.min( 0.30f + 0.10f * lvl, 1.00f );
	}

	@Override
	protected int[] unarmedRange( int lvl ) {
		return new int[]{ 4 + lvl, 26 + 4 * lvl };
	}

	// ==== 主动技能入口 ====

	/**
	 * 动态默认动作：未装备时点击快捷栏 = 装备；装备后 = 打开技能窗口。
	 */
	@Override
	public String defaultAction() {
		return (Dungeon.hero != null && isEquipped( Dungeon.hero )) ? AC_SKILLS : AC_EQUIP;
	}

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		if (isEquipped( hero )) {
			actions.add( AC_SKILLS );
		}
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {
		super.execute( hero, action );

		if (action.equals( AC_SKILLS )) {
			if (!isEquipped( hero )) {
				GLog.w( Messages.get( this, "need_equip" ) );
			} else {
				GameScene.show( new WndTaekwondoSkills( this, false ) );
			}
		}
	}

	/**
	 * 装备时自动占用一个空快捷栏槽位（不覆盖已有物品），便于点击弹出技能窗口。
	 */
	@Override
	public boolean doEquip( Hero hero ) {
		if (!super.doEquip( hero )) {
			return false;
		}
		if (!Dungeon.quickslot.contains( this )) {
			for (int i = 0; i < QuickSlot.SIZE; i++) {
				if (Dungeon.quickslot.getItem( i ) == null) {
					Dungeon.quickslot.setSlot( i, this );
					Item.updateQuickslot();
					break;
				}
			}
		}
		return true;
	}

	// ==== 技能 1：千拳万语（与大力士装甲主动技一致）====

	public void useFist( final Hero hero ) {
		if (hero.buff( FistCooldown.class ) != null) {
			GLog.w( Messages.get( this, "cooling" ) );
			return;
		}

		GameScene.selectCell( new CellSelector.Listener() {
			@Override
			public void onSelect( Integer target ) {
				if (target == null) {
					return;
				}
				doFist( hero, target );
			}

			@Override
			public String prompt() {
				return Messages.get( TaekwondoRobe.class, "fist_prompt" );
			}
		} );
	}

	private void doFist( Hero hero, int target ) {

		if (hero.rooted) {
			PixelScene.shake( 1, 1f );
			GLog.w( Messages.get( this, "rooted" ) );
			return;
		}

		if (Dungeon.level.distance( hero.pos, target ) > FIST_RANGE) {
			GLog.w( Messages.get( this, "too_far" ) );
			return;
		}

		Char targetChar = Actor.findChar( target );
		//仅对敌方单位生效：排除英雄自身（ALLY）、友军（ALLY）与中立单位（NEUTRAL），与 AoE 口径一致
		if (targetChar == null || targetChar.alignment != Char.Alignment.ENEMY) {
			GLog.w( Messages.get( this, "no_target" ) );
			return;
		}

		//进入冷却
		Buff.prolong( hero, FistCooldown.class, FIST_COOLDOWN );

		//目标集 = 选定目标 + 周围 1 格敌人
		ArrayList<Char> targets = new ArrayList<>();
		targets.add( targetChar );
		for (int i : PathFinder.NEIGHBOURS8) {
			Char mob = Actor.findChar( targetChar.pos + i );
			if (mob != null && mob != hero && mob.alignment == Char.Alignment.ENEMY) {
				targets.add( mob );
			}
		}

		//每次伤害基数 = 当前攻击力 12%
		int hitAmt = Math.max( 1, Math.round( hero.damageRoll() * 0.12f ) );

		hero.busy();
		hero.sprite.operate( hero.pos );

		int hits = 10;
		for (int round = 0; round < hits; round++) {

			Char current = null;
			int cursor = round % Math.max( 1, targets.size() );
			for (int k = 0; k < targets.size(); k++) {
				Char c = targets.get( (cursor + k) % targets.size() );
				if (c.isAlive()) {
					current = c;
					break;
				}
			}

			if (current == null) {
				break;
			}

			if (Char.hit( hero, current, false )) {
				int dmg = Math.max( 1, hitAmt - current.drRoll() );
				current.damageFromPhysicalAttack( dmg, hero );
			}
		}

		PixelScene.shake( 1, 0.3f );
		Invisibility.dispel();
		hero.spendAndNext( Actor.TICK );
	}

	// ==== 技能 2：回旋踢 ====

	public void useKick( final Hero hero ) {
		if (hero.buff( KickCooldown.class ) != null) {
			GLog.w( Messages.get( this, "cooling" ) );
			return;
		}

		GameScene.selectCell( new CellSelector.Listener() {
			@Override
			public void onSelect( Integer target ) {
				if (target == null) {
					return;
				}
				doKick( hero, target );
			}

			@Override
			public String prompt() {
				return Messages.get( TaekwondoRobe.class, "kick_prompt" );
			}
		} );
	}

	private void doKick( Hero hero, int target ) {

		//被定身 / 未装备：禁止发动（与 doFist 一致）
		if (hero.rooted) {
			PixelScene.shake( 1, 1f );
			GLog.w( Messages.get( this, "rooted" ) );
			return;
		}
		if (!isEquipped( hero )) {
			GLog.w( Messages.get( this, "need_equip" ) );
			return;
		}

		//目标必须与英雄相邻 1 格
		if (Dungeon.level.distance( hero.pos, target ) != 1) {
			GLog.w( Messages.get( this, "kick_adjacent" ) );
			return;
		}

		Char targetChar = Actor.findChar( target );
		//仅对敌方单位生效：排除英雄自身、友军与中立单位
		if (targetChar == null || targetChar.alignment != Char.Alignment.ENEMY) {
			GLog.w( Messages.get( this, "no_target" ) );
			return;
		}

		Buff.prolong( hero, KickCooldown.class, KICK_COOLDOWN );

		//伤害 = 12 + 最大空手伤害 × 0.5
		int maxUnarmed = unarmedRange( buffedLvl() )[1];
		int dmg = 12 + Math.round( maxUnarmed * 0.5f );

		hero.busy();
		hero.sprite.operate( targetChar.pos );

		//初始伤害（物理）
		targetChar.damageFromPhysicalAttack( Math.max( 1, dmg - targetChar.drRoll() ), hero );

		//BOSS / 不可移动单位：只受伤害、不被击退、不吃二段
		if (Char.hasProp( targetChar, Char.Property.BOSS )
				|| Char.hasProp( targetChar, Char.Property.IMMOVABLE )) {
			Invisibility.dispel();
			hero.spendAndNext( Actor.TICK );
			return;
		}

		//击退方向（英雄指向目标）：逐格沿主轴推进；对角移动时校验正交相邻格，禁止穿墙角
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int dx = Integer.signum( (targetChar.pos % w) - (hero.pos % w) );
		int dy = Integer.signum( (targetChar.pos / w) - (hero.pos / w) );
		int step = dx + dy * w;

		//模拟击退路径：撞墙/单位停下；踩空坠落
		int cx = targetChar.pos % w;
		int cy = targetChar.pos / w;
		int endPos = targetChar.pos;
		boolean stopped = false;
		Char hitChar = null;
		for (int i = 0; i < KICK_KNOCKBACK; i++) {
			int nx = cx + dx;
			int ny = cy + dy;
			if (nx < 0 || nx >= w || ny < 0 || ny >= h) {
				stopped = true;
				break;
			}
			int next = nx + ny * w;
			//禁止穿墙角：对角移动时，两个正交相邻格都必须不是实心（避免绕过墙角）
			if (dx != 0 && dy != 0) {
				int orthoX = (cx + dx) + cy * w;
				int orthoY = cx + (cy + dy) * w;
				if (Dungeon.level.solid[orthoX] || Dungeon.level.solid[orthoY]) {
					stopped = true;
					break;
				}
			}
			if (Dungeon.level.solid[next]
					|| !(Dungeon.level.passable[next] || Dungeon.level.avoid[next])) {
				stopped = true;
				break;
			}
			Char other = Actor.findChar( next );
			if (other != null && other != hero) {
				stopped = true;
				hitChar = other;
				break;
			}
			//非飞行单位踩空 → 坠入悬崖
			if (!targetChar.flying && Dungeon.level.pit[next]) {
				endPos = next;
				break;
			}
			cx = nx;
			cy = ny;
			endPos = next;
		}

		final boolean fStopped = stopped;
		final Char fHit = hitChar;
		final int fEnd = endPos;

		Actor.add( new Pushing( targetChar, targetChar.pos, fEnd, new Callback() {
			public void call() {
				targetChar.pos = fEnd;
				//掉坑/踩陷阱由 occupyCell 处理（pit → Chasm.mobFall）
				Dungeon.level.occupyCell( targetChar );

				if (fStopped && targetChar.isAlive()) {
					//撞击二段：15% 已损生命值
					int missing = targetChar.HT - targetChar.HP;
					int dmg2 = Math.round( missing * 0.15f );
					if (dmg2 > 0) {
						targetChar.damageFromPhysicalAttack( dmg2, hero );
					}

					//被撞单位：5~25 物理 + 1 格击退
					if (fHit != null && fHit.isAlive()) {
						int dmg3 = Math.max( 1, Random.NormalIntRange( 5, 25 ) - fHit.drRoll() );
						fHit.damageFromPhysicalAttack( dmg3, hero );

						Ballistica push = new Ballistica( fHit.pos, fHit.pos + step, Ballistica.MAGIC_BOLT );
						WandOfBlastWave.throwChar( fHit, push, 1, true, false, hero );
					}
				}

				Dungeon.observe();
				GameScene.updateFog();
				hero.spendAndNext( Actor.TICK );
			}
		} ) );

		Invisibility.dispel();
	}

	// ==== 技能 3：会心防守 ====

	public void useGuard( Hero hero ) {
		if (hero.buff( GuardCooldown.class ) != null) {
			GLog.w( Messages.get( this, "cooling" ) );
			return;
		}

		Buff.prolong( hero, GuardCooldown.class, GUARD_COOLDOWN );
		Buff.affect( hero, FocusedGuard.class );

		hero.sprite.operate( hero.pos );
		Sample.INSTANCE.play( Assets.Sounds.HIT_PARRY, 1, Random.Float( 0.96f, 1.05f ) );
		GLog.p( Messages.get( this, "guard_ready" ) );
		hero.spendAndNext( Actor.TICK );
	}

	// ==== 冷却 buff（隐藏显示，仅作门控）====

	public static class FistCooldown extends FlavourBuff {}

	public static class KickCooldown extends FlavourBuff {}

	public static class GuardCooldown extends FlavourBuff {}

	// ==== 会心防守 buff：未移动时每回合格挡一次 ====

	public static class FocusedGuard extends Buff {

		{
			announced = true;
			type = buffType.POSITIVE;
		}

		//本回合是否已经格挡过（每回合至多一次）
		public boolean blockedThisTurn = false;
		//剩余可格挡回合数
		public int turnsLeft = 3;
		//记录上一回合位置，用于判定是否移动
		public int lastPos = -1;

		@Override
		public boolean attachTo( Char target ) {
			if (super.attachTo( target )) {
				blockedThisTurn = false;
				turnsLeft = 3;
				lastPos = target.pos;
				spend( Actor.TICK );
				return true;
			}
			return false;
		}

		@Override
		public boolean act() {
			//移动或死亡立即失效
			if (target == null || !target.isAlive() || target.pos != lastPos) {
				detach();
				return true;
			}
			//回合数耗尽
			if (turnsLeft <= 0) {
				detach();
				return true;
			}
			lastPos = target.pos;
			blockedThisTurn = false;
			turnsLeft--;
			spend( Actor.TICK );
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.DUEL_GUARD;
		}

		private static final String BLOCKED = "blocked_this_turn";
		private static final String TURNS   = "turns_left";
		private static final String LASTPOS = "last_pos";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( BLOCKED, blockedThisTurn );
			bundle.put( TURNS, turnsLeft );
			bundle.put( LASTPOS, lastPos );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			blockedThisTurn = bundle.getBoolean( BLOCKED );
			turnsLeft = bundle.getInt( TURNS );
			lastPos = bundle.getInt( LASTPOS );
		}
	}
}
