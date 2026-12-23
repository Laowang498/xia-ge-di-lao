/*
 * 家园卷轴配置：两页格子定义、激活判定与生成替换表（v6，图书馆）。
 *
 * 规则与药水格子一致（2026-11-19 用户确认）：
 *  - 基础卷轴 12 格、异界卷轴 12 格，每格绑定一个原版卷轴；
 *  - 放原版 = 保留，放家园变体 = 替换随机生成结果；
 *  - 该页全部格子填满，且格子里的【家园新卷轴】都已拥有（isOwned：Catalog.isSeen；电脑版视为全部拥有），
 *    该页才激活；放原版卷轴的格子=保留原版，不需要"已拥有"（2026-11-20 修正，见 canConfigure）；
 *  - 电脑版（HomeUnlocks.configUnlockAll）不受花园解锁限制，所有家园卷轴都可配置；
 *  - 未激活页完全走原版逻辑；激活页只替换随机生成出口，固定来源/炼金产出不替换。
 */

package com.shatteredpixel.shatteredpixeldungeon.home;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ExoticScroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfPrismaticImage;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.HomeScrollVariant;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.ScrollOfDigging;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.ScrollOfEarthquake;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.ScrollOfIncentive;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.ScrollOfLesserClone;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.ScrollOfPerfectClone;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class HomeScrollConfig {

	public enum Page {
		BASE( 12, "home_scroll_slots_base" ),
		EXOTIC( 12, "home_scroll_slots_exotic" );

		public final int slots;
		public final String key;

		Page( int slots, String key ){
			this.slots = slots;
			this.key = key;
		}
	}

	private static List<Class<?>> baseOriginals;
	private static List<Class<?>> exoticOriginals;
	private static Map<Class<?>, List<Class<?>>> variants;

	private HomeScrollConfig(){}

	private static synchronized void ensureLists(){
		if (baseOriginals != null) return;

		baseOriginals = new ArrayList<>( Arrays.asList( Generator.Category.SCROLL.classes ) );
		exoticOriginals = new ArrayList<>( ExoticScroll.regToExo.values() );

		variants = new LinkedHashMap<>();
		addVariant( ScrollOfRecharging.class, ScrollOfIncentive.class );
		addVariant( ScrollOfMirrorImage.class, ScrollOfLesserClone.class );
		addVariant( ScrollOfPrismaticImage.class, ScrollOfPerfectClone.class );
		addVariant( ScrollOfMagicMapping.class, ScrollOfDigging.class );
		//2026-12-02：震地卷轴替换探地卷轴
		addVariant( ScrollOfMagicMapping.class, ScrollOfEarthquake.class );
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
		return page == Page.EXOTIC ? exoticOriginals : baseOriginals;
	}

	public static int slotCount( Page page ){
		return originals( page ).size();
	}

	public static Class<?> original( Page page, int slot ){
		List<Class<?>> list = originals( page );
		return slot >= 0 && slot < list.size() ? list.get( slot ) : null;
	}

	/** 该格可放入的类：原版自身 + 已解锁的家园卷轴 */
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
	 *  - 放家园新卷轴 = 替换原版，需要玩家已获得（isOwned：图鉴见过）。
	 */
	public static boolean canConfigure( Page page, Class<?> cls ){
		if (cls == null) return false;
		int slot = slotOf( page, cls );
		if (slot < 0) return false;
		if (original( page, slot ) == cls) return true;
		return isOwned( cls );
	}

	/** 类绑定到哪一格；不在此页返回 -1 */
	public static int slotOf( Page page, Class<?> cls ){
		if (cls == null) return -1;
		Class<?> base = baseClass( cls );
		return originals( page ).indexOf( base );
	}

	/** 类所属页；不属于两页返回 null */
	public static Page pageOf( Class<?> cls ){
		if (cls == null) return null;
		Class<?> base = baseClass( cls );
		if (originals( Page.BASE ).contains( base )) return Page.BASE;
		if (originals( Page.EXOTIC ).contains( base )) return Page.EXOTIC;
		return null;
	}

	/** 家园变体归一为对应原版卷轴；普通卷轴原样返回 */
	public static Class<?> baseClass( Class<?> cls ){
		if (cls != null && HomeScrollVariant.class.isAssignableFrom( cls )){
			try {
				HomeScrollVariant v = (HomeScrollVariant) cls.newInstance();
				return v.baseClass();
			} catch (Exception ignored){}
		}
		return cls;
	}

	public static boolean isVariant( Class<?> cls ){
		return cls != null && HomeScrollVariant.class.isAssignableFrom( cls );
	}

	public static String simpleName( Class<?> cls ){
		return cls == null ? "" : cls.getSimpleName();
	}

	/**
	 * 配置面板固定图标：基础卷轴按 SCROLL.classes 顺序对应 12 个符文，
	 * 异界卷轴对应同名异界符文。
	 * 卷轴物品自身外观由 ItemStatusHandler 每局随机分配，直接读 item.icon/image
	 * 会显示成随机符文或 8x8 角标错图，所以面板必须走这张固定映射。
	 */
	public static int icon( Class<?> cls ){
		ensureLists();
		//钻地卷轴有独立 16×16 主图标（第45行第1槽），不再借用探地卷轴符文
		if (cls == ScrollOfDigging.class){
			return ItemSpriteSheet.SCROLL_DIGGING;
		}
		//震地卷轴正式图标审核通过前，暂用探地卷轴符文占位
		if (cls == ScrollOfEarthquake.class){
			return ItemSpriteSheet.SCROLL_KAUNAN + 7;
		}
		Class<?> base = baseClass( cls );
		int idx = baseOriginals.indexOf( base );
		if (idx >= 0 && idx < 12) return ItemSpriteSheet.SCROLL_KAUNAN + idx;
		idx = exoticOriginals.indexOf( base );
		if (idx >= 0 && idx < 12) return ItemSpriteSheet.EXOTIC_KAUNAN + idx;
		return ItemSpriteSheet.SCROLL_HOLDER;
	}

	/** 按类简名解析为两页内的候选类；未知返回 null */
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
		return HomeData.currentScrollSnapshot();
	}

	/** 新开局快照 */
	public static Snapshot snapshotForNewRun(){
		//激活判定依赖 Catalog.isSeen；确保图鉴已从 journal.dat 载入
		com.shatteredpixel.shatteredpixeldungeon.journal.Journal.loadGlobal();
		return currentSnapshot();
	}

	/** 生成时使用：局内优先本局快照，局外用当前家园配置 */
	public static Snapshot forGeneration(){
		if (Dungeon.hero != null && Dungeon.homeScrollSnapshot != null){
			return Dungeon.homeScrollSnapshot;
		}
		return currentSnapshot();
	}

	/**
	 * 已配置为家园新卷轴的条目（按页/格顺序，去重）。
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
				if (cls != base && isVariant( cls ) && !out.contains( cls )){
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
			ensureLists();
			for (Page page : Page.values()){
				String[] src = raw == null ? null : raw.get( page );
				String[] dst = emptySelection( page );
				if (src != null){
					for (int i = 0; i < dst.length && i < src.length; i++){
						dst[i] = src[i] == null ? "" : src[i];
					}
				}
				//校验：只保留该格允许的类名
				for (int i = 0; i < dst.length; i++){
					if (dst[i].isEmpty()) continue;
					Class<?> cls = classFor( dst[i] );
					if (!canPlace( page, i, cls )) dst[i] = "";
				}
				selected.put( page, dst );

				int count = 0;
				List<Class<?>> missing = new ArrayList<>();
				for (int i = 0; i < dst.length; i++){
					String name = dst[i];
					if (name == null || name.isEmpty()) continue;
					count++;
					Class<?> cls = classFor( name );
					//放原版=保留，不参与"已拥有"判定；只有替换用的家园新卷轴需要玩家已获得
					if (cls != null && !canConfigure( page, cls )) missing.add( cls );
				}
				filled.put( page, count );
				unowned.put( page, missing );

				boolean ok = count == dst.length && missing.isEmpty();
				active.put( page, ok );

				if (ok){
					for (int i = 0; i < dst.length; i++){
						Class<?> cls = classFor( dst[i] );
						Class<?> base = original( page, i );
						if (cls != null && base != null && cls != base && isVariant( cls )){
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

		/** 生成出口：命中激活页的替换表时返回家园卷轴类 */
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
			//激活判定依赖 Catalog.isSeen；读档时确保图鉴已载入
			com.shatteredpixel.shatteredpixeldungeon.journal.Journal.loadGlobal();
			EnumMap<Page, String[]> raw = new EnumMap<>( Page.class );
			for (Page page : Page.values()){
				String[] arr = null;
				if (bundle != null && bundle.contains( page.key )){
					arr = bundle.getStringArray( page.key );
				}
				raw.put( page, arr );
			}
			return new Snapshot( raw );
		}

		/** 全空快照（旧档缺键/默认状态） */
		public static Snapshot empty(){
			return new Snapshot( null );
		}
	}
}
