/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 超能传送石（充能型神器）：
 * - 这块六边形石头内部蕴含无限回转的黑洞，使用时跨过黑洞瞬间抵达某处；因为"晕车"，传送后会眩晕。
 * - 充能：初始 2、上限固定 2（不随等级提升）；充能间隔 = 300 - 10×等级（0级300 → 10级200）。
 * - 升级：每成功传送 3 次升 1 级，至多 10 级。
 * - 动作：传送到指定楼层 / 传送到指定坐标，各消耗 1 层充能；传送后获得 5 回合麻痹。
 * - 充能受所有充能加速属性/buff影响（能量戒指倍率；外部充能按"等价自然回合"折算）。
 * - Q9：等级 ≥5 后，即使未装备（在背包内）也自行充能，效率 ×0.75；<5 级未装备不回充。
 * - 来源：所有掉神器的地方（Generator.randomArtifact 出口）1% 改写，且本局唯一。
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
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTextInput;
import com.watabou.noosa.Game;

import java.util.ArrayList;

public class SuperTeleportStone extends Artifact {

	public static final String AC_TP_FLOOR = "TP_FLOOR";
	public static final String AC_TP_CELL  = "TP_CELL";

	/** 传送后落地麻痹的待处理标记（跨层用；由 doFloorTeleport 置位、GameScene 进层钩子消费）。 */
	public static boolean pendingLandingStun = false;

	{
		image = ItemSpriteSheet.SUPER_TELEPORT_STONE;

		//初始充能 2、上限固定 2（不随等级提升）
		charge = 2;
		chargeCap = 2;

		levelCap = 10;

		unique = true;
		bones = false;
	}

	// ------------------------------------------------------------------
	// 充能参数
	// ------------------------------------------------------------------

	/** 充能间隔（回合/层）= 300 - 10×等级，最低 1。 */
	public int rechargeInterval() {
		return Math.max( 1, 300 - 10 * level() );
	}

	/** 充能上限固定为 2：忽略"充能上限"词条加成。 */
	@Override
	public int chargeCapWithAffix() {
		return chargeCap;
	}

	/** 自然回充效率：装备时 1；未装备且携带且等级 ≥5 时 0.75；否则 0（不回充）。 */
	public float rechargeFactor( Hero hero ) {
		if (hero == null) return 0f;
		if (isEquipped( hero )) return 1f;
		if (hero.belongings == null || !hero.belongings.contains( this )) return 0f;
		return level() >= 5 ? 0.75f : 0f;
	}

	/** 每回合自然回充：partialCharge += 效率 / 间隔 × 能量戒指倍率。 */
	public void naturalRecharge( Hero hero ) {
		if (hero == null || cursed) return;
		float factor = rechargeFactor( hero );
		if (factor <= 0f) return;
		if (hero.buff( MagicImmune.class ) != null) return;

		if (charge >= chargeCapWithAffix()) {
			partialCharge = 0;
			return;
		}

		float gain = factor / rechargeInterval() * RingOfEnergy.artifactChargeMultiplier( hero );
		partialCharge += gain;

		boolean changed = false;
		while (partialCharge >= 1f && charge < chargeCapWithAffix()) {
			partialCharge--;
			charge++;
			changed = true;
		}
		if (charge >= chargeCapWithAffix()) partialCharge = 0;
		if (changed) updateQuickslot();
	}

	/**
	 * 外部充能（充能BUFF/神秘能量等）：amount 视为"等价自然回合数"，
	 * 按与自然回充相同的尺度折算，从而受所有充能加速属性/buff影响。
	 */
	@Override
	public void charge( Hero target, float amount ) {
		if (target == null || amount <= 0f || cursed) return;
		if (target.buff( MagicImmune.class ) != null) return;
		if (charge >= chargeCapWithAffix()) {
			partialCharge = 0;
			return;
		}

		partialCharge += amount * RingOfEnergy.artifactChargeMultiplier( target ) / rechargeInterval();

		boolean changed = false;
		while (partialCharge >= 1f && charge < chargeCapWithAffix()) {
			partialCharge--;
			charge++;
			changed = true;
		}
		if (charge >= chargeCapWithAffix()) partialCharge = 0;
		if (changed) updateQuickslot();
	}

	// ------------------------------------------------------------------
	// 常驻回充监控（静态嵌套，可序列化；跨层/复活后仍生效，规避 BUG044）
	// ------------------------------------------------------------------

	/** 确保回充监控存在（装备时/被动 tick/打开物品栏时调用；兼容旧存档）。 */
	public static void ensureRechargeTicker( Hero hero ) {
		if (hero == null || hero.belongings == null) return;
		if (hero.belongings.getItem( SuperTeleportStone.class ) == null) return;
		Buff.affect( hero, StoneRecharge.class );
	}

	/** 超能传送石回充监控（隐藏；随存档保留；石头离身后自动移除）。 */
	public static class StoneRecharge extends Buff {

		{
			revivePersists = true;
		}

		@Override
		public int icon() {
			return BuffIndicator.NONE;
		}

		@Override
		public boolean act() {
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null) {
				detach();
				return true;
			}

			SuperTeleportStone stone = hero.belongings != null
					? hero.belongings.getItem( SuperTeleportStone.class ) : null;
			if (stone == null) {
				detach();
				return true;
			}

			stone.naturalRecharge( hero );

			spend( TICK );
			return true;
		}
	}

	@Override
	public void activate( Char ch ) {
		super.activate( ch );
		if (ch instanceof Hero) {
			ensureRechargeTicker( (Hero) ch );
		}
	}

	/** 拾取时重建回充监控：避免「丢弃后重新拾取」导致 5 级以上的背包自动回充失效。 */
	@Override
	public boolean doPickUp( Hero hero, int pos ) {
		boolean picked = super.doPickUp( hero, pos );
		if (picked) {
			ensureRechargeTicker( hero );
		}
		return picked;
	}

	@Override
	protected ArtifactBuff passiveBuff() {
		return new StonePassive();
	}

	/** 装备被动：仅负责维持回充监控存在。 */
	public class StonePassive extends ArtifactBuff {
		@Override
		public boolean act() {
			if (target instanceof Hero) {
				ensureRechargeTicker( (Hero) target );
			}
			spend( TICK );
			return true;
		}
	}

	// ------------------------------------------------------------------
	// 动作
	// ------------------------------------------------------------------

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		if (isEquipped( hero ) && !cursed && hero.buff( MagicImmune.class ) == null) {
			actions.add( AC_TP_FLOOR );
			actions.add( AC_TP_CELL );
		}
		return actions;
	}

	@Override
	public String defaultAction() {
		//快捷栏点击直接进入同层地块传送选取；完整传送石仍由 execute() 校验装备状态。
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

			if (!isEquipped( hero )) {
				GLog.i( Messages.get( Artifact.class, "need_to_equip" ) );
				return;
			}
			if (hero.buff( MagicImmune.class ) != null || cursed) return;
			if (charge < 1) {
				GLog.w( Messages.get( this, "no_charge" ) );
				return;
			}
			promptFloor( hero );

		} else if (action.equals( AC_TP_CELL )) {

			//usesTargeting 只在真正进入选格时置 true，失败分支必须复位（BUG091）
			if (!isEquipped( hero )) {
				GLog.i( Messages.get( Artifact.class, "need_to_equip" ) );
				usesTargeting = false;
				return;
			}
			if (hero.buff( MagicImmune.class ) != null || cursed) {
				usesTargeting = false;
				return;
			}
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
				if (!isEquipped( hero ) || hero.buff( MagicImmune.class ) != null || cursed) return;
				if (charge < 1) {
					GLog.w( Messages.get( SuperTeleportStone.this, "no_charge" ) );
					return;
				}

				int depth;
				try {
					depth = Integer.parseInt( text.trim() );
				} catch (NumberFormatException e) {
					GLog.w( Messages.get( SuperTeleportStone.this, "bad_floor" ) );
					return;
				}

				if (!canTeleportToFloor( hero, depth )) {
					GLog.w( Messages.get( SuperTeleportStone.this, "bad_floor" ) );
					return;
				}
				if (!Dungeon.interfloorTeleportAllowed()) {
					GLog.w( Messages.get( SuperTeleportStone.this, "no_tele" ) );
					return;
				}

				consumeAndLevelUp( hero );
				doFloorTeleport( hero, depth );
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
			if (!isEquipped( hero )) {
				GLog.i( Messages.get( Artifact.class, "need_to_equip" ) );
				return;
			}
			if (hero.buff( MagicImmune.class ) != null || cursed) return;
			if (charge < 1) {
				GLog.w( Messages.get( SuperTeleportStone.this, "no_charge" ) );
				return;
			}
			if (cell == hero.pos || !Dungeon.level.passable[cell] || !Dungeon.level.heroFOV[cell]
					|| Actor.findChar( cell ) != null) {
				GLog.w( Messages.get( SuperTeleportStone.this, "bad_cell" ) );
				return;
			}

			//先真实传送，成功后再扣充能（失败不消耗，规避 BUG056）
			if (!ScrollOfTeleportation.teleportToLocation( hero, cell )) return;

			consumeAndLevelUp( hero );
			//同层传送：立即施加 5 回合麻痹
			Buff.prolong( hero, Paralysis.class, 5f );
			hero.spendAndNext( Actor.TICK );
		}

		@Override
		public String prompt() {
			return Messages.get( SuperTeleportStone.this, "tp_cell_prompt" );
		}
	};

	// ------------------------------------------------------------------
	// 传送与升级
	// ------------------------------------------------------------------

	/** 目标楼层合法性：可达、已生成、非当前层。 */
	public static boolean canTeleportToFloor( Hero hero, int depth ) {
		if (hero == null || !hero.isAlive() || Dungeon.level == null) return false;
		//试炼之地（2026-10-31）：本局楼层全在 TRIAL_BRANCH，不能按 branch 0 去查“已生成”。
		int branch = com.shatteredpixel.shatteredpixeldungeon.TrialMode.active
				? com.shatteredpixel.shatteredpixeldungeon.TrialMode.TRIAL_BRANCH : 0;
		if (depth < 1 || depth > Dungeon.deepestFloorReached) return false;
		if (depth == Dungeon.depth && Dungeon.branch == branch) return false;
		return Dungeon.levelHasBeenGenerated( depth, branch );
	}

	/** 跨层传送：置落地麻痹标记并走 interlevel RETURN 流程（参考 WndConsole.teleportTo）。 */
	public static void doFloorTeleport( Hero hero, int depth ) {
		pendingLandingStun = true;
		Level.beforeTransition();
		InterlevelScene.mode = InterlevelScene.Mode.RETURN;
		InterlevelScene.returnDepth = depth;
		InterlevelScene.returnBranch = com.shatteredpixel.shatteredpixeldungeon.TrialMode.active
				? com.shatteredpixel.shatteredpixeldungeon.TrialMode.TRIAL_BRANCH : 0;
		InterlevelScene.returnPos = -1;
		Game.switchScene( InterlevelScene.class );
	}

	/** 楼层载入后施加待处理的落地麻痹（GameScene 进层块调用）。 */
	public static void applyPendingLandingStun( Hero hero ) {
		if (!pendingLandingStun) return;
		pendingLandingStun = false;
		if (hero != null) {
			Buff.prolong( hero, Paralysis.class, 5f );
		}
	}

	private void consumeAndLevelUp( Hero hero ) {
		charge--;
		exp++;
		tryLevelUp();
		updateQuickslot();
	}

	/** 每成功传送 3 次升 1 级（至 levelCap）。 */
	private void tryLevelUp() {
		if (level() >= levelCap) return;
		if (exp >= 3) {
			exp -= 3;
			upgrade();
			GLog.p( Messages.get( this, "levelup", level() ) );
		}
	}

	/** 供维护套装使用：产出一枚已鉴定、充能满的新超能传送石。 */
	public static SuperTeleportStone createFull() {
		SuperTeleportStone stone = new SuperTeleportStone();
		stone.identify();
		stone.charge = stone.chargeCap;
		stone.partialCharge = 0;
		//词条挑战：神器产出出口尝试附加词条
		com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller.tryAffix(stone);
		return stone;
	}

	// ------------------------------------------------------------------
	// 显示
	// ------------------------------------------------------------------

	@Override
	public String info() {
		String result = super.info();
		if (isEquipped( Dungeon.hero ) && !cursed) {
			result += "\n\n" + Messages.get( this, "stats_desc",
					charge, chargeCapWithAffix(), rechargeInterval() );
		}
		return result;
	}

	@Override
	public Item upgrade() {
		super.upgrade();
		//充能上限固定为 2，等级只缩短充能间隔
		chargeCap = 2;
		if (charge > chargeCap) charge = chargeCap;
		return this;
	}

	/** 图鉴完整说明：物品信息 + 机制与来源（仅在物品图鉴中显示）。 */
	public String codexInfo() {
		return info() + "\n\n" + Messages.get( this, "codex_desc" );
	}
}
