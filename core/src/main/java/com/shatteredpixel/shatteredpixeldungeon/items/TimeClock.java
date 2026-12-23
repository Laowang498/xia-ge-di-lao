/*
 * 时间之钟（时间领主掉落物·玩家口径 2026-10-12）：
 *
 * 蕴含时间的法则和奥妙，其可以回溯一定的时间，从而让你拥有后悔药。
 *
 * 被动（随身携带即生效）：每次上下楼后，记录当前位置与当前血量，并在记录位置产生
 *   一个镜像分身（装饰品、非实体、不可被怪物选取）；分身持续到离开本层，重进旧层会重新记录。
 * 激活：道具变为「破损的时间之钟」，传送至分身所在位置，血量恢复为分身记录的血量（只回不退）。
 * 注释：灵魂束缚（SoulBind）期间无法使用；被束缚/眩晕等任何控制效果可以使用。
 *
 * 永恒沙漏（TimekeepersHourglass.eternal）"额外包含"本道具的效果，共用本类的记录读取与
 * 传送工具方法（记录源唯一：沙漏永恒化与掉落时间之钟互斥，见 CONSENSUS §1.4）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulBind;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.ClockSpinEffect;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TimekeepersHourglass;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.TimeClockMirrorSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

public class TimeClock extends Item {

	private static final String AC_ACTIVATE = "ACTIVATE";

	{
		image = ItemSpriteSheet.TIME_CLOCK;
		defaultAction = AC_ACTIVATE;
		bones = false;   //不进骸骨随机掉落池（仅时间领主掉落）
	}

	//=========== 镜像分身记录 ============
	/** 记录所在层（-1 = 无记录）。 */
	public int mirrorDepth = -1;
	public int mirrorBranch = 0;
	/** 记录位置（格）。 */
	public int mirrorPos = -1;
	/** 记录时的血量（激活时以此恢复，只回不退）。 */
	public int mirrorHp = 0;
	/** 记录时的护甲外观等级（分身精灵外观）。 */
	public int mirrorTier = 0;

	//=========== 场景视觉引用（纯表现，不参与存档） ============
	private static TimeClockMirrorSprite activeMirror = null;

	//=========== 按钮 ============
	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_ACTIVATE );
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {

		super.execute( hero, action );

		if (action.equals( AC_ACTIVATE )) {

			//防御：不在身上（被丢弃/替换的瞬间）不可激活
			if (!hero.belongings.contains( this )) {
				return;
			}
			curUser = hero;

			//灵魂束缚期间无法使用（注释口径；其余控制效果不阻断）
			if (hero.buff( SoulBind.class ) != null) {
				GLog.w( Messages.get( this, "soul_bound" ) );
				return;
			}
			//无分身记录 → 提示失败、不消耗（记录需与当前层一致）
			if (!hasRecord() || !recordOnThisFloor()) {
				GLog.w( Messages.get( this, "no_mirror" ) );
				return;
			}
			//分身位置被占/不可站立 → 取消传送、不消耗道具
			if (!validCell( mirrorPos )) {
				GLog.w( Messages.get( this, "mirror_blocked" ) );
				return;
			}

			//传送至分身位置 + 血量恢复为分身记录的血量（只回不退）
			teleportToMirror( hero, mirrorPos, mirrorHp );

			//道具变为破损的时间之钟（原位替换，含快捷栏引用重指）
			replaceWithBroken( hero );

			GLog.p( Messages.get( this, "activated" ) );
			hero.spendAndNext( 1f );
		}
	}

	//=========== 被动：获得时/每次上下楼后记录 ============
	/** 记录当前层位置、血量与外观（拾取时、换层时调用）。 */
	public void recordMirror( Hero hero ) {
		mirrorDepth = Dungeon.depth;
		mirrorBranch = Dungeon.branch;
		mirrorPos = hero.pos;
		mirrorHp = hero.HP;
		mirrorTier = hero.tier();
	}

	public boolean hasRecord() {
		return mirrorDepth != -1 && mirrorPos >= 0 && mirrorHp > 0;
	}

	/** 记录是否属于当前所在层。 */
	public boolean recordOnThisFloor() {
		return mirrorDepth == Dungeon.depth && mirrorBranch == Dungeon.branch;
	}

	/**
	 * 换层钩子（Dungeon.switchLevel 调用，"真正上下楼"时）：
	 * 记录源 = 时间之钟（优先）→ 永恒沙漏；都没有则不记录。
	 */
	public static void onFloorSwitched( Hero hero ) {
		if (hero == null || Dungeon.level == null) return;
		try {
			TimeClock clock = hero.belongings.getItem( TimeClock.class );
			if (clock != null) {
				clock.recordMirror( hero );
				return;
			}
			TimekeepersHourglass hourglass = hero.belongings.getItem( TimekeepersHourglass.class );
			if (hourglass != null && hourglass.eternal) {
				hourglass.recordMirror( hero );
			}
		} catch (Throwable t) {
			com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.reportException( t );
		}
	}

	//=========== 面向永恒沙漏的公共工具 ============
	/** 分身记录快照（不持有物品引用，供显示/传送共用）。 */
	public static class MirrorRecord {
		public final int depth, branch, pos, hp, tier;
		public MirrorRecord( int depth, int branch, int pos, int hp, int tier ) {
			this.depth = depth;
			this.branch = branch;
			this.pos = pos;
			this.hp = hp;
			this.tier = tier;
		}
	}

	/**
	 * 当前可用的分身记录（时间之钟优先；其次永恒沙漏）。
	 * 仅在「记录属于当前层」且「位置有效」时返回，否则 null。
	 */
	public static MirrorRecord findRecord() {
		Hero hero = Dungeon.hero;
		if (hero == null || Dungeon.level == null) return null;
		MirrorRecord rec = null;
		TimeClock clock = hero.belongings.getItem( TimeClock.class );
		if (clock != null && clock.hasRecord()) {
			rec = new MirrorRecord( clock.mirrorDepth, clock.mirrorBranch,
					clock.mirrorPos, clock.mirrorHp, clock.mirrorTier );
		} else {
			TimekeepersHourglass hourglass = hero.belongings.getItem( TimekeepersHourglass.class );
			if (hourglass != null && hourglass.eternal && hourglass.hasMirrorRecord()) {
				rec = new MirrorRecord( hourglass.mirrorDepth, hourglass.mirrorBranch,
						hourglass.mirrorPos, hourglass.mirrorHp, hourglass.mirrorTier );
			}
		}
		if (rec == null) return null;
		if (rec.depth != Dungeon.depth || rec.branch != Dungeon.branch) return null;
		if (!validCell( rec.pos )) return null;
		return rec;
	}

	/** 格子是否可用于落位（图内、非实心、可通行且无其它单位；英雄自身所在格允许）。 */
	public static boolean validCell( int cell ) {
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()) return false;
		if (!Dungeon.level.insideMap( cell )) return false;
		if (Dungeon.level.solid[cell] || !Dungeon.level.passable[cell]) return false;
		Char ch = Actor.findChar( cell );
		return ch == null || ch == Dungeon.hero;
	}

	/** 时间之钟效果：传送至分身位置 + 血量恢复为记录血量（只回不退）。 */
	public static void teleportToMirror( Hero hero, int pos, int hp ) {
		if (hero.pos != pos) {
			ScrollOfTeleportation.appear( hero, pos );
		}
		int target = Math.min( hp, hero.HT );
		if (hero.HP < target) {
			int healed = target - hero.HP;
			hero.HP = target;
			if (hero.sprite != null) {
				hero.sprite.showStatus( CharSprite.POSITIVE, "+" + healed );
			}
		}
		Dungeon.observe();
		//时间回溯演出：玩家头顶时钟旋转（同时间领主技能1/时间回溯）
		if (hero.sprite != null && hero.sprite.parent != null) {
			GameScene.effect( new ClockSpinEffect( hero.sprite.center().x, hero.sprite.center().y ) );
		}
	}

	//=========== 镜像分身视觉（装饰品） ============
	/**
	 * 刷新镜像分身视觉（幂等）：按当前记录源重建装饰精灵。
	 * 调用时机：拾取/永恒化后、GameScene 每次重建（换层/读档回来）。
	 * 场景未就绪 / 无记录 / 记录不在当前层 / 位置无效 → 不显示。
	 */
	public static void refreshMirrorVisual() {
		try {
			TimeClockMirrorSprite old = activeMirror;
			activeMirror = null;
			if (old != null && old.exists) old.killAndErase();

			if (Dungeon.hero == null || Dungeon.level == null) return;
			if (Dungeon.hero.sprite == null || Dungeon.hero.sprite.parent == null) return;

			MirrorRecord rec = findRecord();
			if (rec == null) return;

			TimeClockMirrorSprite mirror = new TimeClockMirrorSprite();
			mirror.updateArmor( rec.tier );
			mirror.placeAt( rec.pos );
			GameScene.addDecorationSprite( mirror );
			activeMirror = mirror;
		} catch (Throwable t) {
			com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.reportException( t );
		}
	}

	//=========== 变形：破损的时间之钟 ============
	/** 原位替换为破损的时间之钟（容器引用与快捷栏引用一起重指，先例：UndoInfoScramble.swap）。 */
	private void replaceWithBroken( Hero hero ) {
		Bag container = null;
		for (Bag bag : hero.belongings.getBags()) {
			if (bag != null && bag.items.contains( this )) {
				container = bag;
				break;
			}
		}
		if (container == null) container = hero.belongings.backpack;

		BrokenTimeClock broken = new BrokenTimeClock();
		int idx = container.items.indexOf( this );
		if (idx >= 0) {
			container.items.set( idx, broken );
		} else {
			container.items.add( broken );
		}
		//快捷栏直接引用重指
		int quickSlot = Dungeon.quickslot.getSlot( this );
		if (quickSlot != -1) {
			Dungeon.quickslot.setSlot( quickSlot, broken );
		}
		//图鉴登记破损件（不经 collect 流程，需手动补）
		Catalog.setSeen( BrokenTimeClock.class );
		Statistics.itemTypesDiscovered.add( BrokenTimeClock.class );
		updateQuickslot();
		//道具已消耗：镜像分身随之消失（无记录源 → 本次重建只清理旧视觉）
		refreshMirrorVisual();
	}

	//=========== 拾取：获得瞬间记录一次 ============
	@Override
	public boolean doPickUp( Hero hero, int pos ) {
		if (super.doPickUp( hero, pos )) {
			//获得时立即记录一次：避免"刚拿到、还没上下楼"时无分身可用
			recordMirror( hero );
			refreshMirrorVisual();
			return true;
		}
		return false;
	}

	//=========== 序列化 ============
	private static final String MIRROR_DEPTH  = "mirror_depth";
	private static final String MIRROR_BRANCH = "mirror_branch";
	private static final String MIRROR_POS    = "mirror_pos";
	private static final String MIRROR_HP     = "mirror_hp";
	private static final String MIRROR_TIER   = "mirror_tier";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( MIRROR_DEPTH, mirrorDepth );
		bundle.put( MIRROR_BRANCH, mirrorBranch );
		bundle.put( MIRROR_POS, mirrorPos );
		bundle.put( MIRROR_HP, mirrorHp );
		bundle.put( MIRROR_TIER, mirrorTier );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		mirrorDepth = bundle.getInt( MIRROR_DEPTH );
		mirrorBranch = bundle.getInt( MIRROR_BRANCH );
		mirrorPos = bundle.getInt( MIRROR_POS );
		mirrorHp = bundle.getInt( MIRROR_HP );
		mirrorTier = bundle.getInt( MIRROR_TIER );
	}

	//=========== 杂项 ============
	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public int value() {
		return 300 * quantity;
	}
}