/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 回收锻炉（巨魔铁匠任务神器）：
 * - 冷却型神器：充能上限初始 1，每进入一个新楼层恢复 1 点充能
 *   （回撤不恢复；重下已访问过的楼层也不恢复，仅比历史最深处更深时才结算）
 * - 升级方式（2026-10-15 改版）：进入新楼层时，若上一层**没有使用充能**，
 *   则锻炉**等级 +1**（至多 10 级）、**充能上限 +1**（至多 +3，即上限最高 4）；
 *   进入新的一层**恢复 1 点充能**
 * - 回收：回收一件已鉴定的武器/护甲（诅咒物品、成长武器除外），
 *   然后选择一件等级不高于回收物的武器/护甲进行升级
 * 　（成长之矛/塞尔达之剑等级随玩家自动增长，既不可作为回收物也不可作为升级目标）
 * - 回收0级物品时相当于升级卷轴（只能选择无等级物品，升1级）；回收N级物品可将不高于N级的物品升N级
 * - 单次升级上限：每次回收最多为一件物品升3级（选取界面顶部黄字提示"一次最多只能升3级"）
 * - 阶级差封顶（阶级差 = 目标阶级 − 回收物阶级）：同阶/回收物更高阶按回收物等级全额升级
 *   （同阶且目标>5级仍递减）；差1阶最多+2级；差2阶最多+1级；差3阶及以上不可选
 * - 来源：巨魔铁匠奖励窗花费3000人情兑换；水晶宝库的水晶宝箱抽中神器类别时5%概率改写产出
 */

package com.shatteredpixel.shatteredpixeldungeon.items.artifacts;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DarkStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.GrowthSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RitualDagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ZeldaSword;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;

import java.util.ArrayList;

public class RecycleForge extends Artifact {

	{
		image = ItemSpriteSheet.ARTIFACT_RECYCLE_FORGE;

		//充能随楼层恢复：初始上限 1（每"空过一层"上限 +1，至多 +3 → 最高 4）
		charge = 1;
		chargeCap = 1;

		levelCap = 10;

		unique = true;
		bones = false;
	}

	public static final String AC_RECYCLE = "RECYCLE";

	/** 充能上限提升次数（每次"空过一层"+1，至多 3 次 → 上限最高 4） */
	private static final int MAX_CAP_INCREASES = 3;

	/** 历史到达过的最深楼层：仅当下到比它更深的楼层时结算（回撤/重下旧楼层不结算） */
	private int lastSeenDepth = 0;

	/** 充能上限已提升次数（0~3），随存档保存 */
	private int capIncreases = 0;

	/** 本层是否已使用过充能（回收过即置真；进入新楼层时据此判定是否给升级/上限奖励） */
	private boolean recycledThisFloor = false;

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		if (isEquipped( hero ) && !cursed && hero.buff(MagicImmune.class) == null) {
			actions.add( AC_RECYCLE );
		}
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {

		super.execute(hero, action);

		//变怪物挑战·寄居蟹·缩壳：无法使用神器主动效果（装备/丢弃/投掷等基础动作不拦）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.blocksArtifactAction( hero, action )){
			com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w( "缩壳状态：无法使用神器主动效果" );
			return;
		}
		if (action.equals( AC_RECYCLE )) {

			if (!isEquipped( hero )) {
				GLog.i( Messages.get(Artifact.class, "need_to_equip") );
				return;
			}
			if (hero.buff(MagicImmune.class) != null) return;
			if (cursed) return;
			//使用前同步楼层冷却，避免刚下楼的瞬间 Buff 尚未结算导致误判为"已使用"
			syncDepthCharge();
			if (charge < 1) {
				GLog.w( Messages.get(this, "no_charge") );
				return;
			}
			//第一步：选择要回收的武器/护甲
			GameScene.selectItem( recycleSelector );
		}
	}

	/**
	 * 新楼层结算（仅当进入比历史最深处更深的楼层时；回撤/重下旧楼层不结算）：
	 *  ① 上一层**没有使用充能** → 锻炉等级+1（至多10级）、充能上限+1（至多+3，上限最高4）；
	 *  ② 进入新的一层 → 恢复1点充能（不超过当前上限）；
	 * 获得锻炉的那一层只记录深度，不发放奖励（避免刚拿到就白送一级）。
	 */
	private void syncDepthCharge() {
		int depth = Dungeon.depth;

		//首次生效（刚获得锻炉 / 旧档首次加载）：只记录深度，不发奖励
		if (lastSeenDepth == 0) {
			lastSeenDepth = depth;
			chargeCap = 1 + capIncreases;
			charge = Math.min( chargeCapWithAffix(), Math.max( 1, charge ) );
			partialCharge = 0;
			updateQuickslot();
			return;
		}

		if (depth > lastSeenDepth) {
			lastSeenDepth = depth;

			//① 上一层没有使用充能：等级+1，充能上限+1（至多+3）
			if (!recycledThisFloor) {
				if (level() < levelCap) {
					upgrade();
					GLog.p( Messages.get(this, "levelup", level()) );
				}
				if (capIncreases < MAX_CAP_INCREASES) {
					capIncreases++;
					chargeCap = 1 + capIncreases;
					GLog.p( Messages.get(this, "cap_up", chargeCapWithAffix()) );
				}
			}

			//② 进入新的一层：恢复1点充能
			charge = Math.min( chargeCapWithAffix(), charge + 1 );

			recycledThisFloor = false;
			partialCharge = 0;
			updateQuickslot();
		}
	}

	/**
	 * 无尽循环（2026-11-16）：地图重置回第 1 层后层号回退，depth > lastSeenDepth 长期不成立，
	 * 旧实现会让整个新循环都不恢复充能、也不结算升级。这里把基准对齐到新循环第 1 层，
	 * 并按“进入新的一层”恢复 1 点充能（不发放升级/上限奖励，避免循环白送）。
	 */
	public void onEndlessLoop(){
		lastSeenDepth = Dungeon.depth;
		recycledThisFloor = false;
		partialCharge = 0;
		charge = Math.min( chargeCapWithAffix(), charge + 1 );
		updateQuickslot();
	}

	/** 回收物合法性：已鉴定的近战武器或护甲，非诅咒；成长武器（等级随玩家自动增长）不参与锻造；
	 *  仪式匕首/黑暗法杖为职业任务专属装备，禁止回收（用户设定 2026-10-13） */
	private boolean recyclable( Item item ) {
		return (item instanceof MeleeWeapon || item instanceof Armor)
				&& item.isIdentified()
				&& !item.cursed
				&& !isGrowthWeapon( item )
				&& !(item instanceof RitualDagger)
				&& !(item instanceof DarkStaff);
	}

	/**
	 * 成长武器：等级随玩家等级自动 +1（成长之矛、塞尔达之剑），其等级并非升级投入所得，
	 * 且本身无法用升级卷轴升级。禁止作为回收物（否则可按玩家等级换取巨额升级次数）
	 * 或升级目标（否则可绕过"无法升级"限制）。
	 */
	private static boolean isGrowthWeapon( Item item ) {
		return item instanceof GrowthSpear || item instanceof ZeldaSword;
	}

	/** 第一步：选择回收物。选中后延迟到下一帧发起第二步选物，避免同帧重置选物监听器 */
	private final WndBag.ItemSelector recycleSelector = new WndBag.ItemSelector() {
		@Override
		public String textPrompt() {
			return Messages.get( RecycleForge.this, "recycle_prompt" );
		}

		@Override
		public Class<? extends Bag> preferredBag() {
			return Belongings.Backpack.class;
		}

		@Override
		public boolean itemSelectable( Item item ) {
			return recyclable( item );
		}

		@Override
		public void onSelect( Item item ) {
			if (item == null) return;
			final Item recycled = item;
			final int recycledLevel = item.trueLevel();
			Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					GameScene.selectItem( new UpgradeSelector( recycled, recycledLevel ) );
				}
			});
		}
	};

	/** 第二步：选择升级目标（等级不高于回收物）。取消则整个流程作废，不销毁不扣充能 */
	private class UpgradeSelector extends WndBag.ItemSelector {

		private final Item recycled;
		private final int recycledLevel;
		private final int recycledTier;

		UpgradeSelector( Item recycled, int recycledLevel ) {
			this.recycled = recycled;
			this.recycledLevel = recycledLevel;
			this.recycledTier = itemTier( recycled );
		}

		@Override
		public String textPrompt() {
			return Messages.get( RecycleForge.this, "upgrade_prompt", recycledLevel );
		}

		@Override
		public Class<? extends Bag> preferredBag() {
			return Belongings.Backpack.class;
		}

		@Override
		public boolean itemSelectable( Item item ) {
			//等级不高于回收物，且阶级差不超过 2（相差3阶及以上无法升级）；
			//回收物本身不可作为升级目标（用户设定 2026-10-22）
			return item != recycled
					&& recyclable( item )
					&& item.trueLevel() <= recycledLevel
					&& itemTier( item ) - recycledTier <= 2;
		}

		@Override
		public void onSelect( Item item ) {
			if (item == null) return;
			completeRecycle( recycled, item, recycledLevel );
		}
	}

	/** 回收结算：销毁回收物 → 扣1充能 → 升级目标 → 计数升级锻炉 */
	private void completeRecycle( Item recycled, Item target, int recycledLevel ) {
		Hero hero = Dungeon.hero;

		//销毁回收物（装备中先卸下；护甲的破损封印单独掉落）
		if (recycled.isEquipped( hero )) {
			((EquipableItem) recycled).doUnequip( hero, false );
		}
		recycled.detachAll( hero.belongings.backpack );
		if (recycled instanceof Armor) {
			BrokenSeal seal = ((Armor) recycled).checkSeal();
			if (seal != null) {
				Dungeon.level.drop( seal, hero.pos ).sprite.drop();
			}
		}

		//消耗本层可用次数
		charge--;

		//升级目标：回收0级相当于升级卷轴（+1级）；回收N级则升N级。好附魔/刻印逐级保留
		int times = Math.max( 1, recycledLevel );
		//按"阶级差 = 目标阶级 - 回收物阶级"分级封顶：
		//  差0阶（同阶）或回收物阶级更高：保持原有规则——全额升级；同阶且目标等级>5时按 (等级-5) 递减，最低1级
		//  差1阶：最多 +2 级
		//  差2阶：最多 +1 级
		//  差3阶及以上：不升级（UpgradeSelector 已置为不可选，这里只做兜底，不销毁/不扣次数）
		int tierDiff = itemTier( target ) - itemTier( recycled );
		if (tierDiff >= 3) {
			GLog.w( Messages.get( this, "tier_too_far" ) );
			return;
		} else if (tierDiff == 2) {
			times = Math.min( times, 1 );
		} else if (tierDiff == 1) {
			times = Math.min( times, 2 );
		} else if (tierDiff == 0 && target.level() > 5) {
			times = Math.max( 1, times - (target.level() - 5) );
		}
		//单次回收最多为一件物品升3级（用户设定 2026-10-13）
		times = Math.min( times, 3 );
		for (int i = 0; i < times; i++) {
			if (target instanceof Weapon && ((Weapon) target).hasGoodEnchant()) {
				((Weapon) target).upgrade( true );
			} else if (target instanceof Armor && ((Armor) target).hasGoodGlyph()) {
				((Armor) target).upgrade( true );
			} else {
				target.upgrade();
			}
		}

		Invisibility.dispel( hero );
		Sample.INSTANCE.play( Assets.Sounds.EVOKE );
		ScrollOfUpgrade.upgrade( hero );
		hero.sprite.operate( hero.pos );
		hero.busy();
		hero.spend( 1f );

		Badges.validateItemLevelAquired( target );

		GLog.p( Messages.get(this, "recycle_ok", recycled.name()) );
		GLog.p( Messages.get(this, "upgrade_ok", target.name()) );

		//本层已使用充能：进入下一层时不再获得"等级+1 / 充能上限+1"
		recycledThisFloor = true;
		updateQuickslot();
	}

	/** 物品阶级（tier）：回收与升级仅涉及近战武器/护甲。 */
	private static int itemTier( Item item ) {
		if (item instanceof Armor) return ((Armor) item).tier;
		if (item instanceof MeleeWeapon) return ((MeleeWeapon) item).tier;
		return 0;
	}

	@Override
	public String info() {
		String result = Messages.get( this, "desc" );
		if (isEquipped( Dungeon.hero ) && !cursed) {
			result += "\n\n" + Messages.get( this, "stats_desc" );
		}
		//词条挑战：鉴定后追加词条行（与武器/护甲/其它神器口径一致）
		String affixLines = affixInfo();
		if (!affixLines.equals("")) result += "\n\n" + affixLines;
		return result;
	}

	/** 图鉴完整说明：描述 + 机制 + 来源（仅在物品图鉴中显示） */
	public String codexInfo() {
		return info() + "\n\n" + Messages.get( this, "codex" );
	}

	@Override
	protected ArtifactBuff passiveBuff() {
		return new forgeRecharge();
	}

	/** 装备时监听楼层变化：下到新楼层即刷新本层冷却（每层仅可回收一次） */
	public class forgeRecharge extends ArtifactBuff {
		@Override
		public boolean act() {
			syncDepthCharge();
			spend( TICK );
			return true;
		}
	}

	private static final String LASTDEPTH = "lastSeenDepth";
	//动态充能上限：capIncreases 随存档保存；父类 charge 键固定叫 "charge"（Artifact 私有常量）
	private static final String CAP_INCREASES = "cap_increases";
	private static final String RECYCLED_THIS_FLOOR = "recycled_this_floor";
	private static final String CHARGE_KEY = "charge";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle(bundle);
		bundle.put( LASTDEPTH, lastSeenDepth );
		bundle.put( CAP_INCREASES, capIncreases );
		bundle.put( RECYCLED_THIS_FLOOR, recycledThisFloor );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle(bundle);
		lastSeenDepth = bundle.getInt( LASTDEPTH );
		capIncreases = bundle.getInt( CAP_INCREASES );
		recycledThisFloor = bundle.getBoolean( RECYCLED_THIS_FLOOR );

		//动态充能上限存档修正：父类 restore 会按构造器的 chargeCap(=1) 截断 charge，
		//故这里按 capIncreases 还原上限，并重读 "charge" 键恢复真实充能。
		chargeCap = 1 + capIncreases;
		charge = Math.min( chargeCapWithAffix(), bundle.getInt( CHARGE_KEY ) );
	}
}
