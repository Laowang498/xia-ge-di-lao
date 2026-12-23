/*
 * 家园药水配置：三页格子定义、激活判定与生成替换表。
 *
 * 规则（2026-11-19 用户确认）：
 *  - 每格绑定一个原版药水；放原版=保留，放新药水=替换；
 *  - 该页所有格子填满，且格子里的【家园新药水】都已拥有（isOwned：Catalog.isSeen；电脑版视为全部拥有），
 *    该页才激活；放原版药水的格子=保留原版，不需要"已拥有"（2026-11-20 修正，见 canConfigure）；
 *  - 电脑版（HomeUnlocks.configUnlockAll）不受花园解锁限制，所有新药水都可配置；
 *  - 未激活页完全走原版逻辑；
 *  - 激活页只替换随机生成出口，固定来源/炼金产出不替换。
 */

package com.shatteredpixel.shatteredpixeldungeon.home;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfInvisibility;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfParalyticGas;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.BlizzardBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.CausticBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.InfernalBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.ShockingBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.UnstableBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfAquaticRejuvenation;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfArcaneArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfDragonsBlood;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfFeatherFall;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfHoneyedHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfIcyTouch;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfMight;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfToxicEssence;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.ExoticPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDragonsBreath;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfEarthenArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShielding;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.AdaptiveBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.AnestheticPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.BarrierPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.CorrosionPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.DewBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.FlameShieldBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.HomePotionCompat;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.IceBlastPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.InfernalElixir;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.MireBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.PotionOfLurking;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.PotionOfTrenbolone;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.SwampPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.ToxicRingElixir;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.watabou.utils.Bundle;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class HomePotionConfig {

	public enum Page {
		POTION( 15, "home_potion_slots_potion" ),
		EXOTIC( 12, "home_potion_slots_exotic" ),
		ELIXIR_BREW( 14, "home_potion_slots_elixir_brew" );

		public final int slots;
		public final String key;

		Page( int slots, String key ){
			this.slots = slots;
			this.key = key;
		}
	}

	private static List<Class<?>> potionOriginals;
	private static List<Class<?>> exoticOriginals;
	private static List<Class<?>> elixirBrewOriginals;
	private static Map<Class<?>, List<Class<?>>> variants;

	private HomePotionConfig(){}

	private static synchronized void ensureLists(){
		if (potionOriginals != null) return;

		potionOriginals = new ArrayList<>( Arrays.asList( Generator.Category.POTION.classes ) );
		exoticOriginals = new ArrayList<>( ExoticPotion.exoToReg.keySet() );

		elixirBrewOriginals = new ArrayList<>( Arrays.asList(
				ElixirOfHoneyedHealing.class, ElixirOfAquaticRejuvenation.class,
				ElixirOfMight.class, ElixirOfDragonsBlood.class,
				ElixirOfToxicEssence.class, ElixirOfIcyTouch.class,
				ElixirOfArcaneArmor.class, ElixirOfFeatherFall.class,
				InfernalBrew.class, BlizzardBrew.class, ShockingBrew.class,
				CausticBrew.class, AquaBrew.class, UnstableBrew.class ) );

		variants = new LinkedHashMap<>();
		addVariant( PotionOfToxicGas.class, CorrosionPotion.class );
		addVariant( PotionOfToxicGas.class, SwampPotion.class );
		addVariant( PotionOfParalyticGas.class, AnestheticPotion.class );
		addVariant( PotionOfEarthenArmor.class, BarrierPotion.class );
		addVariant( PotionOfShielding.class, AdaptiveBrew.class );
		addVariant( InfernalBrew.class, InfernalElixir.class );
		addVariant( CausticBrew.class, ToxicRingElixir.class );
		addVariant( CausticBrew.class, MireBrew.class );
		addVariant( PotionOfDragonsBreath.class, FlameShieldBrew.class );
		//2026-11-23 第四期：冰爆药水替换冰霜药水；露水魔药替换水爆魔药
		addVariant( PotionOfFrost.class, IceBlastPotion.class );
		addVariant( AquaBrew.class, DewBrew.class );
		//2026-12-02：潜伏药水替换隐身药水；群勃龙药剂替换力量药剂
		addVariant( PotionOfInvisibility.class, PotionOfLurking.class );
		addVariant( PotionOfStrength.class, PotionOfTrenbolone.class );
	}

	private static void addVariant( Class<?> base, Class<?> variant ){
		List<Class<?>> list = variants.get( base );
		if (list == null){
			list = new ArrayList<>();
			variants.put( base, list );
		}
		list.add( variant );
	}

	public static List<Class<?>> originals( Page page ){
		ensureLists();
		switch (page){
			case POTION: return potionOriginals;
			case EXOTIC: return exoticOriginals;
			default: return elixirBrewOriginals;
		}
	}

	public static int slotCount( Page page ){
		return originals( page ).size();
	}

	public static Class<?> original( Page page, int slot ){
		List<Class<?>> list = originals( page );
		return slot >= 0 && slot < list.size() ? list.get( slot ) : null;
	}

	/** 该格可放入的类：原版自身 + 已解锁的绑定新药水 */
	public static List<Class<?>> candidates( Page page, int slot ){
		ensureLists();
		Class<?> base = original( page, slot );
		List<Class<?>> out = new ArrayList<>();
		if (base == null) return out;
		out.add( base );
		List<Class<?>> extra = variants.get( base );
		if (extra != null){
			for (Class<?> cls : extra){
				if (HomeUnlocks.isUnlocked( cls ) || HomeUnlocks.configUnlockAll()) out.add( cls );
			}
		}
		return out;
	}

	/**
	 * 是否已拥有（配置/激活判定）；电脑版视为全部拥有。
	 * 2026-12-10：与 candidates() 同源改用 HomeUnlocks.isUnlocked——解锁来源统一，
	 * 修复「家园已解锁但图鉴没见过 → 列表里能选、canConfigure 却判未拥有而置灰」的错配。
	 */
	public static boolean isOwned( Class<?> cls ){
		if (cls == null) return false;
		return HomeUnlocks.configUnlockAll() || HomeUnlocks.isUnlocked( cls ) || Catalog.isSeen( cls );
	}

	public static boolean canPlace( Page page, int slot, Class<?> cls ){
		if (cls == null) return false;
		return candidates( page, slot ).contains( cls );
	}

	/**
	 * 配置可用性判定（2026-11-20 修复「全部填满仍显示未生效」）：
	 *  - 放原版 = 该格保留原版，不需要"已拥有"；
	 *  - 放家园新药水 = 替换原版，需要玩家已获得（isOwned：图鉴见过）。
	 */
	public static boolean canConfigure( Page page, Class<?> cls ){
		if (cls == null) return false;
		int slot = slotOf( page, cls );
		return slot >= 0 && canPlace( page, slot, cls ) && isOwned( cls );
	}

	/** 类绑定到哪一格；不在此页返回 -1 */
	public static int slotOf( Page page, Class<?> cls ){
		if (cls == null) return -1;
		Class<?> base = HomePotionCompat.baseClass( cls );
		List<Class<?>> list = originals( page );
		return list.indexOf( base );
	}

	/** 类所属页；不属于三页返回 null */
	public static Page pageOf( Class<?> cls ){
		if (cls == null) return null;
		Class<?> base = HomePotionCompat.baseClass( cls );
		if (originals( Page.POTION ).contains( base )) return Page.POTION;
		if (originals( Page.EXOTIC ).contains( base )) return Page.EXOTIC;
		if (originals( Page.ELIXIR_BREW ).contains( base )) return Page.ELIXIR_BREW;
		return null;
	}

	public static List<Class<?>> variantsOf( Class<?> base ){
		ensureLists();
		List<Class<?>> list = variants.get( base );
		return list == null ? new ArrayList<Class<?>>() : list;
	}

	public static String simpleName( Class<?> cls ){
		return cls == null ? "" : cls.getSimpleName();
	}

	/** 按类简名解析为三页内的候选类；未知返回 null */
	public static Class<?> classFor( String simpleName ){
		if (simpleName == null || simpleName.isEmpty()) return null;
		ensureLists();
		for (Page page : Page.values()){
			for (Class<?> base : originals( page )){
				if (base.getSimpleName().equals( simpleName )) return base;
				List<Class<?>> vs = variants.get( base );
				if (vs != null){
					for (Class<?> v : vs){
						if (v.getSimpleName().equals( simpleName )) return v;
					}
				}
			}
		}
		return null;
	}

	public static String[] emptySelection( Page page ){
		String[] arr = new String[slotCount( page )];
		Arrays.fill( arr, "" );
		return arr;
	}

	/** 只做类名校验，不触发 Catalog/拥有判定（供读档早期使用） */
	public static String[] sanitize( Page page, String[] src ){
		String[] dst = emptySelection( page );
		if (src == null) return dst;
		for (int i = 0; i < dst.length && i < src.length; i++){
			if (src[i] == null || src[i].isEmpty()) continue;
			Class<?> cls = classFor( src[i] );
			if (canPlace( page, i, cls )) dst[i] = src[i];
		}
		return dst;
	}

	/** 当前家园配置快照 */
	public static Snapshot currentSnapshot(){
		return HomeData.currentPotionSnapshot();
	}

	/** 新开局快照 */
	public static Snapshot snapshotForNewRun(){
		//激活判定依赖 Catalog.isSeen；确保图鉴已从 journal.dat 载入
		com.shatteredpixel.shatteredpixeldungeon.journal.Journal.loadGlobal();
		return currentSnapshot();
	}

	/** 生成时使用：局内优先本局快照，局外用当前家园配置 */
	public static Snapshot forGeneration(){
		if (Dungeon.hero != null && Dungeon.homePotionSnapshot != null){
			return Dungeon.homePotionSnapshot;
		}
		return currentSnapshot();
	}

	/**
	 * 已配置为家园新药水的条目（按页/格顺序，去重）。
	 * 只返回替换了原版默认值的格子；空格与原版项都不计入。
	 */
	public static List<Class<?>> configuredVariants(){
		Snapshot snap = currentSnapshot();
		List<Class<?>> out = new ArrayList<>();
		for (Page page : Page.values()){
			String[] sel = snap.selected( page );
			for (int i = 0; i < sel.length; i++){
				Class<?> cls = classFor( sel[i] );
				if (cls == null) continue;
				Class<?> base = original( page, i );
				if (cls != base && HomePotionCompat.isVariant( cls ) && !out.contains( cls )){
					out.add( cls );
				}
			}
		}
		return out;
	}

	//*************************** 快照 ***************************

	public static class Snapshot {

		private final EnumMap<Page, String[]> selected = new EnumMap<>( Page.class );
		private final EnumMap<Page, Boolean> active = new EnumMap<>( Page.class );
		private final EnumMap<Page, Integer> filled = new EnumMap<>( Page.class );
		private final Map<Class<?>, Class<?>> replacements = new LinkedHashMap<>();
		private final EnumMap<Page, List<Class<?>>> unowned = new EnumMap<>( Page.class );

		public Snapshot( EnumMap<Page, String[]> raw ){
			this( raw, false );
		}

		private Snapshot( EnumMap<Page, String[]> raw, boolean restoringRun ){
			ensureLists();
			for (Page page : Page.values()){
				String[] src = raw == null ? null : raw.get( page );
				String[] dst = emptySelection( page );
				if (src != null){
					for (int i = 0; i < dst.length && i < src.length; i++){
						dst[i] = src[i] == null ? "" : src[i];
					}
				}
				// 局内快照只验证原版格和已登记的变体，不受读档时家园解锁进度影响。
				for (int i = 0; i < dst.length; i++){
					if (dst[i].isEmpty()) continue;
					Class<?> cls = classFor( dst[i] );
					Class<?> base = original( page, i );
					if (cls == null || (cls != base && !variantsOf( base ).contains( cls ))
							|| (!restoringRun && !canPlace( page, i, cls ))) dst[i] = "";
				}
				selected.put( page, dst );

				int count = 0;
				List<Class<?>> missing = new ArrayList<>();
				for (int i = 0; i < dst.length; i++){
					String name = dst[i];
					if (name == null || name.isEmpty()) continue;
					count++;
					Class<?> cls = classFor( name );
					//放原版=保留，不参与"已拥有"判定；只有替换用的家园新药水需要玩家已获得
					if (!restoringRun && cls != null && !canConfigure( page, cls )) missing.add( cls );
				}
				filled.put( page, count );
				unowned.put( page, missing );

				boolean ok = count == dst.length && missing.isEmpty();
				active.put( page, ok );

				if (ok){
					for (int i = 0; i < dst.length; i++){
						Class<?> cls = classFor( dst[i] );
						Class<?> base = original( page, i );
						if (cls != null && base != null && cls != base && HomePotionCompat.isVariant( cls )){
							replacements.put( base, cls );
						}
					}
				}
			}
		}

		public String[] selected( Page page ){
			String[] arr = selected.get( page );
			return arr == null ? emptySelection( page ) : arr;
		}

		public boolean isActive( Page page ){
			return Boolean.TRUE.equals( active.get( page ) );
		}

		public int filled( Page page ){
			Integer n = filled.get( page );
			return n == null ? 0 : n;
		}

		public List<Class<?>> unowned( Page page ){
			List<Class<?>> list = unowned.get( page );
			return list == null ? new ArrayList<Class<?>>() : list;
		}

		/** 生成出口：命中激活页的替换表时返回新药水类 */
		public Class<?> replace( Class<?> cls ){
			if (cls == null) return null;
			Class<?> target = replacements.get( cls );
			return target == null ? cls : target;
		}

		public void write( Bundle bundle ){
			if (bundle == null) return;
			for (Page page : Page.values()){
				bundle.put( page.key, selected( page ) );
			}
		}

		public static Snapshot read( Bundle bundle ){
			EnumMap<Page, String[]> raw = new EnumMap<>( Page.class );
			for (Page page : Page.values()){
				String[] arr = null;
				if (bundle != null && bundle.contains( page.key )){
					arr = bundle.getStringArray( page.key );
				}
				raw.put( page, arr );
			}
			return new Snapshot( raw, true );
		}

		/** 全空快照（旧档缺键/默认状态） */
		public static Snapshot empty(){
			return new Snapshot( null );
		}
	}
}
