/*
 * 克苏鲁护甲池（2026-10-29）：普通池 / 高级池的解锁与 12 挑战实体发放。
 *
 * 口径（玩家 2026-10-29 确认）：
 *  - 任意封印克苏鲁击杀：从未解锁的普通池中随机解锁 1 件；
 *    非 12 挑战不含亚特兰蒂斯，12 挑战含亚特兰蒂斯。
 *  - 12 挑战击杀：额外处理高级池 1 件；优先未解锁件（解锁 + 发实体），
 *    两件都已解锁时发随机重复实体。
 *  - 已有「终焉霸神」的旧档：首次加载时普通池全解锁 + 高级池随机 1 件解锁，
 *    不发实体；用 meta 的一次性标记防重复。
 *  - 观察者 / 自定义种子 / 控制台作弊局不产生任何解锁/发放。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

public final class CthulhuArmorPool {

	private CthulhuArmorPool(){
		//工具类：禁止实例化
	}

	/** 普通克苏鲁池：灵魂披风 / 残破的克苏鲁之甲 / 亚特兰蒂斯之甲 */
	@SuppressWarnings("unchecked")
	private static final Class<? extends Armor>[] NORMAL_POOL = new Class[]{
			SoulCloakArmor.class,
			BrokenCthulhuArmor.class,
			AtlantisArmor.class
	};

	/** 高级克苏鲁池：科摩罗多创世之甲 / 万能宝石适应之甲 */
	@SuppressWarnings("unchecked")
	private static final Class<? extends Armor>[] ADVANCED_POOL = new Class[]{
			KomorodoArmor.class,
			OmniGemAdaptArmor.class
	};

	/** 元进度补发专用随机源：不碰游戏 Random，避免在加载/关卡生成期扰动随机流。 */
	private static final java.util.Random META_RANDOM = new java.util.Random();

	/** 普通池候选：twelve = true 时亚特兰蒂斯才参与 */
	private static ArrayList<Class<? extends Armor>> normalCandidates( boolean twelve ){
		ArrayList<Class<? extends Armor>> result = new ArrayList<>();
		if (!MetaProgress.isArmorUnlocked( SoulCloakArmor.class.getSimpleName() )){
			result.add( SoulCloakArmor.class );
		}
		if (!MetaProgress.isArmorUnlocked( BrokenCthulhuArmor.class.getSimpleName() )){
			result.add( BrokenCthulhuArmor.class );
		}
		if (twelve && !MetaProgress.isArmorUnlocked( AtlantisArmor.class.getSimpleName() )){
			result.add( AtlantisArmor.class );
		}
		return result;
	}

	/** 高级池未解锁候选 */
	private static ArrayList<Class<? extends Armor>> advancedCandidates(){
		ArrayList<Class<? extends Armor>> result = new ArrayList<>();
		for (Class<? extends Armor> cls : ADVANCED_POOL){
			if (!MetaProgress.isArmorUnlocked( cls.getSimpleName() )){
				result.add( cls );
			}
		}
		return result;
	}

	private static Class<? extends Armor> randomOf( ArrayList<Class<? extends Armor>> list ){
		return list.get( Random.Int( list.size() ) );
	}

	/** 永久解锁并让图鉴“见过”该护甲：解锁后图鉴从锁定红字转为正常条目。 */
	private static void unlock( Class<? extends Armor> cls ){
		MetaProgress.unlockArmor( cls.getSimpleName() );
		Catalog.setSeen( cls );
	}

	private static boolean suppressed(){
		return Dungeon.hero == null
				|| SpectatorMode.active
				|| Dungeon.consoleCheated
				|| !Dungeon.customSeedText.isEmpty();
	}

	/**
	 * 封印克苏鲁击杀结算：普通池必随机解锁 1 件；12 挑战额外处理高级池 1 件。
	 * 由 {@code Cthulhu.die()} 在 FinaleBossLevel + locked 分支调用。
	 */
	public static void onCthulhuSlain( int challenges ){
		if (suppressed()){
			//观察者/种子/控制台局不产生解锁；同时标记旧档补发已处理，
			//避免这类局意外拿到 FINAL_OVERLORD 后，下次启动又走“老玩家补发”。
			MetaProgress.markCthulhuArmorBackfillDone();
			MetaProgress.saveGlobal();
			return;
		}

		boolean twelve = challenges >= 12;
		Hero hero = Dungeon.hero;

		ArrayList<Class<? extends Armor>> normal = normalCandidates( twelve );
		if (!normal.isEmpty()){
			Class<? extends Armor> cls = randomOf( normal );
			unlock( cls );
			GLog.p( Messages.get( CthulhuArmorPool.class, "unlocked", displayName( cls ) ) );
		}

		if (twelve){
			ArrayList<Class<? extends Armor>> advanced = advancedCandidates();
			Class<? extends Armor> cls = advanced.isEmpty()
					? ADVANCED_POOL[Random.Int( ADVANCED_POOL.length )]
					: randomOf( advanced );
			unlock( cls );
			Item item = makeArmor( cls );
			grant( hero, item );
			GLog.p( Messages.get( CthulhuArmorPool.class, "reward", displayName( cls ) ) );

			//新达成「终焉霸神」的玩家不享受“普通池全解锁”旧档补发：
			//本次 12 挑战击杀已经按每击规则发过，后续加载不再补发。
			MetaProgress.markCthulhuArmorBackfillDone();
		}

		MetaProgress.saveGlobal();
	}

	/**
	 * 旧档补发：只对「加载时已经拥有终焉霸神」的玩家执行一次。
	 * 普通池三件全解锁 + 高级池随机一件解锁，不发实体。
	 * 由 {@link MetaProgress#loadGlobal()} 在徽章同步之后调用。
	 */
	public static void backfillExistingAchieverIfNeeded(){
		if (MetaProgress.isCthulhuArmorBackfillDone()){
			return;
		}
		if (!Badges.isUnlocked( Badges.Badge.FINAL_OVERLORD )){
			return;
		}

		for (Class<? extends Armor> cls : NORMAL_POOL){
			unlock( cls );
		}
		Class<? extends Armor> advanced = ADVANCED_POOL[META_RANDOM.nextInt( ADVANCED_POOL.length )];
		unlock( advanced );

		MetaProgress.markCthulhuArmorBackfillDone();
		//补发是一次性随机（高级池只随机一件）：必须立即落盘，否则反复启动会反复重抽直到抽满。
		MetaProgress.saveGlobal();
	}

	/** 生成一件奖励护甲：+0、已鉴定、无诅咒、无刻印 */
	public static Item makeArmor( Class<? extends Armor> cls ){
		Armor armor = (Armor) Reflection.newInstance( cls );
		armor.cursed = false;
		armor.cursedKnown = true;
		armor.inscribe( null );
		armor.level( 0 );
		armor.identify( false );
		return armor;
	}

	/** 发放到背包；背包满则丢在英雄脚下（沿用 Item.collect 口径） */
	private static void grant( Hero hero, Item item ){
		if (hero == null || item == null){
			return;
		}
		if (!item.collect( hero.belongings.backpack )){
			if (Dungeon.level != null && hero.pos >= 0){
				Dungeon.level.drop( item, hero.pos ).sprite.drop( hero.pos );
			}
		}
	}

	private static String displayName( Class<?> cls ){
		return Messages.titleCase( Messages.get( cls, "name" ) );
	}
}
