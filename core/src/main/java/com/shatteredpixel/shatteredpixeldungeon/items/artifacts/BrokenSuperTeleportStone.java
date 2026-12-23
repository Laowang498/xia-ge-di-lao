/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 破损的超能传送石（消耗品）：
 * - 与神器版机制一致（2 层充能显示、两动作、传送后 5 回合麻痹），但无需装备、不可装备；
 * - 任意一次成功传送后整件消失；
 * - 可用维护套装（MaintenanceKit）修复为完整的超能传送石（0 级、充能满）；
 * - 来源：英雄本人使用传送卷轴 / 触发消逝草真实传送时 5% 概率在脚下掉落。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.artifacts;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTextInput;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class BrokenSuperTeleportStone extends Item {

	public static final String AC_TP_FLOOR = "TP_FLOOR";
	public static final String AC_TP_CELL  = "TP_CELL";

	/** 真实传送后的掉落概率。 */
	public static final float DROP_CHANCE = 0.05f;

	/** 展示用充能（与神器版一致显示 x/2）。 */
	private static final int CHARGE_CAP = 2;
	private int charge = 2;

	{
		image = ItemSpriteSheet.BROKEN_SUPER_TELEPORT_STONE;

		stackable = false;
		bones = false;
	}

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
		return 60;
	}

	@Override
	public String status() {
		return charge + "/" + CHARGE_CAP;
	}

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_TP_FLOOR );
		actions.add( AC_TP_CELL );
		return actions;
	}

	@Override
	public String defaultAction() {
		//快捷栏点击直接进入地块传送选取。
		return AC_TP_CELL;
	}

	@Override
	public void execute( Hero hero, String action ) {

		super.execute( hero, action );

		//变怪物挑战·寄居蟹·缩壳：无法使用神器主动效果（装备/丢弃/投掷等基础动作不拦）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.blocksArtifactAction( hero, action )){
			com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w( "缩壳状态：无法使用神器主动效果" );
			return;
		}
		if (action.equals( AC_TP_FLOOR )) {

			if (charge < 1) {
				GLog.w( Messages.get( this, "no_charge" ) );
				return;
			}
			promptFloor( hero );

		} else if (action.equals( AC_TP_CELL )) {

			//usesTargeting 只在真正进入选格时置 true，失败分支必须复位（BUG091）
			if (charge < 1) {
				GLog.w( Messages.get( this, "no_charge" ) );
				usesTargeting = false;
				return;
			}
			usesTargeting = true;
			GameScene.selectCell( cellTargeter );
		}
	}

	/** 传送到指定楼层：弹窗输入层数（仅限到达过的主分支楼层）。 */
	private void promptFloor( final Hero hero ) {
		GameScene.show( new WndTextInput(
				Messages.get( this, "tp_floor_title" ),
				Messages.get( this, "tp_floor_body", Math.max( 1, Dungeon.deepestFloorReached ) ),
				Integer.toString( Dungeon.depth ),
				2, false,
				Messages.get( this, "tp_confirm" ),
				Messages.get( this, "tp_cancel" ) ) {
			@Override
			public void onSelect( boolean positive, String text ) {
				if (!positive || text == null) return;
				if (hero.buff( MagicImmune.class ) != null) return;
				if (charge < 1) {
					GLog.w( Messages.get( BrokenSuperTeleportStone.this, "no_charge" ) );
					return;
				}

				int depth;
				try {
					depth = Integer.parseInt( text.trim() );
				} catch (NumberFormatException e) {
					GLog.w( Messages.get( BrokenSuperTeleportStone.this, "bad_floor" ) );
					return;
				}

				if (!SuperTeleportStone.canTeleportToFloor( hero, depth )) {
					GLog.w( Messages.get( BrokenSuperTeleportStone.this, "bad_floor" ) );
					return;
				}
				if (!Dungeon.interfloorTeleportAllowed()) {
					GLog.w( Messages.get( BrokenSuperTeleportStone.this, "no_tele" ) );
					return;
				}

				consume( hero );
				SuperTeleportStone.doFloorTeleport( hero, depth );
			}
		} );
	}

	/** 传送到指定坐标：选一个可通行、可见、未被黑雾遮蔽且无单位占据的格。 */
	private final CellSelector.Listener cellTargeter = new CellSelector.Listener() {
		@Override
		public void onSelect( Integer cell ) {
			if (cell == null) return;

			Hero hero = Dungeon.hero;
			if (hero == null) return;
			if (hero.buff( MagicImmune.class ) != null) return;
			if (charge < 1) {
				GLog.w( Messages.get( BrokenSuperTeleportStone.this, "no_charge" ) );
				return;
			}
			if (cell == hero.pos || !Dungeon.level.passable[cell] || !Dungeon.level.heroFOV[cell]
					|| Actor.findChar( cell ) != null) {
				GLog.w( Messages.get( BrokenSuperTeleportStone.this, "bad_cell" ) );
				return;
			}

			//先真实传送，成功后再消耗（失败不消耗，规避 BUG056）
			if (!ScrollOfTeleportation.teleportToLocation( hero, cell )) return;

			//任意一次成功传送后整件消失
			consume( hero );
			Buff.prolong( hero, Paralysis.class, 5f );
			hero.spendAndNext( Actor.TICK );
		}

		@Override
		public String prompt() {
			return Messages.get( BrokenSuperTeleportStone.this, "tp_cell_prompt" );
		}
	};

	/** 消耗本件（先判存在与数量，规避 BUG056）。 */
	private void consume( Hero hero ) {
		if (hero == null || hero.belongings == null) return;
		detach( hero.belongings.backpack );
		updateQuickslot();
	}

	/** 英雄本人真实传送后 5% 概率在脚下掉落破损的超能传送石。 */
	public static void tryDropBrokenStone( Char ch ) {
		if (ch == null || ch != Dungeon.hero || Dungeon.level == null) return;
		if (Random.Float() < DROP_CHANCE) {
			Dungeon.level.drop( new BrokenSuperTeleportStone(), ch.pos ).sprite.drop();
		}
	}
}
