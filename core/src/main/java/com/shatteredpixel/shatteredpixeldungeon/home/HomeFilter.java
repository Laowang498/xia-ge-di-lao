/*
 * 家园系统：药水/卷轴随机生成白名单。
 *
 * 三种状态：
 *  - HomeData 里保存的「当前配置」；
 *  - 配置面板打开时的「草稿」；
 *  - 新开局写入 Dungeon 的「本局快照」。
 *
 * 本类只做数据判定，不引用任何场景/UI 类，后续战斗掉落、商店等系统可直接复用。
 */

package com.shatteredpixel.shatteredpixeldungeon.home;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfBerserk;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfStrength;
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
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ExoticScroll;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Bundle;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class HomeFilter {

	public enum Category {
		POTION,
		EXOTIC,
		BREW,
		ELIXIR,
		SCROLL
	}

	/** 固定出现、不可配置关闭的物品 */
	private static final Set<Class<?>> FIXED = new HashSet<>( Arrays.asList(
			PotionOfHealing.class,
			PotionOfStrength.class,
			ScrollOfUpgrade.class
	) );

	/** 分类 -> 条目类列表；惰性构建，避免 HomeFilter 初始化时过早触发 Generator 的静态初始化 */
	private static EnumMap<Category, List<Class<?>>> lists;

	/** 条目显示缓存（名称/图标只建一次） */
	private static final Map<Class<?>, Entry> entryCache = new LinkedHashMap<>();

	private HomeFilter(){}

	private static synchronized void ensureLists(){
		if (lists != null) return;

		lists = new EnumMap<>( Category.class );
		lists.put( Category.POTION, new ArrayList<>( Arrays.asList( Generator.Category.POTION.classes ) ) );

		List<Class<?>> exotic = new ArrayList<>();
		for (Class<? extends ExoticPotion> c : ExoticPotion.regToExo.values()){
			exotic.add( c );
		}
		lists.put( Category.EXOTIC, exotic );

		lists.put( Category.BREW, new ArrayList<>( Arrays.asList(
				AquaBrew.class, BlizzardBrew.class, CausticBrew.class,
				InfernalBrew.class, ShockingBrew.class, UnstableBrew.class ) ) );

		lists.put( Category.ELIXIR, new ArrayList<>( Arrays.asList(
				ElixirOfArcaneArmor.class, ElixirOfAquaticRejuvenation.class,
				ElixirOfDragonsBlood.class, ElixirOfFeatherFall.class,
				ElixirOfHoneyedHealing.class, ElixirOfIcyTouch.class,
				ElixirOfMight.class, ElixirOfToxicEssence.class ) ) );

		List<Class<?>> scrolls = new ArrayList<>( Arrays.asList( Generator.Category.SCROLL.classes ) );
		for (Class<? extends ExoticScroll> c : ExoticScroll.regToExo.values()){
			scrolls.add( c );
		}
		lists.put( Category.SCROLL, scrolls );
	}

	public static List<Class<?>> classes( Category cat ){
		ensureLists();
		return lists.get( cat );
	}

	/** 分类归属；不在任何列表里（固定/特殊物品）返回 null */
	public static Category categoryOf( Class<?> cls ){
		if (cls == null) return null;
		ensureLists();
		for (Category c : Category.values()){
			if (lists.get( c ).contains( cls )) return c;
		}
		return null;
	}

	public static boolean isFixed( Class<?> cls ){
		return FIXED.contains( cls );
	}

	public static String simpleName( Class<?> cls ){
		return cls == null ? "" : cls.getSimpleName();
	}

	/** 显示条目（名称/图标/来源标签/固定标记），供配置面板使用 */
	public static class Entry {
		public final Class<?> cls;
		public final Category category;
		public final String name;
		public final int icon;
		public final boolean fixed;
		public final String source;   // random / convert / alchemy / fixed

		private Entry( Class<?> cls, Category category ){
			this.cls = cls;
			this.category = category;
			this.fixed = isFixed( cls );
			this.name = resolveName( cls );
			this.icon = resolveIcon( cls );
			this.source = resolveSource( category, cls, fixed );
		}
	}

	private static String resolveName( Class<?> cls ){
		try {
			String n = Messages.get( cls, "name" );
			if (n != null && !n.isEmpty() && !Messages.NO_TEXT_FOUND.equals( n )){
				return n;
			}
		} catch (Exception ignored){}
		return simpleName( cls );
	}

	private static int resolveIcon( Class<?> cls ){
		try {
			//药水：使用固定图标映射，避免随机未鉴定外观/8x8角标索引造成错图
			if (Potion.class.isAssignableFrom( cls )){
				return com.shatteredpixel.shatteredpixeldungeon.items.potions.home.HomePotionIcons
						.display( cls );
			}
			Item item = (Item)Reflection.newInstance( cls );
			if (item != null){
				return item.icon >= 0 ? item.icon : item.image();
			}
		} catch (Exception ignored){}
		return com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet.SOMETHING;
	}

	private static String resolveSource( Category cat, Class<?> cls, boolean fixed ){
		if (fixed) return "fixed";
		if (cat == Category.EXOTIC) return "convert";
		if (cat == Category.BREW || cat == Category.ELIXIR) return "alchemy";
		if (cat == Category.SCROLL && ExoticScroll.class.isAssignableFrom( cls )) return "convert";
		return "random";
	}

	public static synchronized Entry entry( Class<?> cls ){
		Entry e = entryCache.get( cls );
		if (e == null){
			Category c = categoryOf( cls );
			if (c == null) return null;
			e = new Entry( cls, c );
			entryCache.put( cls, e );
		}
		return e;
	}

	public static List<Entry> entries( Category cat ){
		ensureLists();
		List<Entry> out = new ArrayList<>();
		for (Class<?> cls : lists.get( cat )){
			Entry e = entry( cls );
			if (e != null) out.add( e );
		}
		return out;
	}

	//*************************** 快照 ***************************

	/**
	 * 不可变白名单快照：只保存「被禁用的类简名」，缺键/空集合 = 全部启用。
	 * 存禁用而不是存启用，是为了让后续版本新增的物品默认启用。
	 */
	public static class Snapshot {

		private final EnumMap<Category, HashSet<String>> disabled;

		Snapshot( EnumMap<Category, HashSet<String>> disabled ){
			this.disabled = new EnumMap<>( Category.class );
			for (Category c : Category.values()){
				HashSet<String> set = disabled.get( c );
				this.disabled.put( c, set == null ? new HashSet<String>() : new HashSet<>( set ) );
			}
			sanitize();
		}

		private void sanitize(){
			for (Category c : Category.values()){
				HashSet<String> set = disabled.get( c );
				for (Class<?> fixed : FIXED){
					if (categoryOf( fixed ) == c){
						set.remove( simpleName( fixed ) );
					}
				}
			}
		}

		public static Snapshot all(){
			return new Snapshot( new EnumMap<Category, HashSet<String>>( Category.class ) );
		}

		public boolean isAllowed( Class<?> cls ){
			//v6（2026-11-19）：旧药水/卷轴白名单全部退役；
			//随机药水走 HomePotionConfig，随机卷轴走 HomeScrollConfig。保留本方法仅为兼容旧调用。
			return true;
		}

		public boolean isConversionAllowed( Class<?> base, Class<?> target ){
			return isAllowed( base ) && isAllowed( target );
		}

		/** 禁用集合为空返回 null，表示可走原逻辑、零行为变化 */
		public boolean[] allowedMask( Generator.Category genCat ){
			Category c = fromGenerator( genCat );
			if (c == null) return null;
			if (disabled.get( c ).isEmpty()) return null;
			Class<?>[] classes = genCat.classes;
			boolean[] mask = new boolean[classes.length];
			boolean any = false;
			for (int i = 0; i < classes.length; i++){
				mask[i] = isAllowed( classes[i] );
				any |= !mask[i];
			}
			return any ? mask : null;
		}

		/** 按禁用集合掩码一份权重；没有禁用项返回 null */
		public float[] mask( Generator.Category genCat, float[] weights ){
			boolean[] allowed = allowedMask( genCat );
			if (allowed == null) return null;
			float[] out = weights.clone();
			for (int i = 0; i < out.length && i < allowed.length; i++){
				if (!allowed[i]) out[i] = 0f;
			}
			return out;
		}

		/** 该分类是否还有可随机项（按默认权重判断；非随机分类只看是否有启用项） */
		public boolean hasRollable( Category cat ){
			if (!disabled.get( cat ).isEmpty()){
				boolean any = false;
				for (Class<?> cls : classes( cat )){
					if (isAllowed( cls )){
						any = true;
						break;
					}
				}
				if (!any) return false;
			}
			if (cat == Category.POTION || cat == Category.SCROLL){
				Generator.Category gen = cat == Category.POTION
						? Generator.Category.POTION : Generator.Category.SCROLL;
				Class<?>[] classes = gen.classes;
				float[] a = gen.defaultProbs;
				float[] b = gen.defaultProbs2;
				for (int i = 0; i < classes.length; i++){
					if (!isAllowed( classes[i] )) continue;
					float w = 0f;
					if (a != null && i < a.length) w = Math.max( w, a[i] );
					if (b != null && i < b.length) w = Math.max( w, b[i] );
					if (w > 0f) return true;
				}
				return false;
			}
			return true;
		}

		/** 供 HomeData 持久化/复制使用 */
		public EnumMap<Category, HashSet<String>> copyDisabled(){
			EnumMap<Category, HashSet<String>> out = new EnumMap<>( Category.class );
			for (Category c : Category.values()){
				out.put( c, new HashSet<>( disabled.get( c ) ) );
			}
			return out;
		}

		public void write( Bundle bundle ){
			for (Category c : Category.values()){
				bundle.put( key( c ), disabled.get( c ).toArray( new String[0] ) );
			}
		}

		public static Snapshot read( Bundle bundle ){
			EnumMap<Category, HashSet<String>> map = new EnumMap<>( Category.class );
			for (Category c : Category.values()){
				HashSet<String> set = new HashSet<>();
				if (bundle != null && bundle.contains( key( c ) )){
					String[] arr = bundle.getStringArray( key( c ) );
					if (arr != null){
						for (String s : arr){
							if (s != null && !s.isEmpty()) set.add( s );
						}
					}
				}
				map.put( c, set );
			}
			return new Snapshot( map );
		}

		private static String key( Category c ){
			switch (c){
				case POTION: return "home_disabled_potion";
				case EXOTIC: return "home_disabled_exotic";
				case BREW:   return "home_disabled_brew";
				case ELIXIR: return "home_disabled_elixir";
				default:     return "home_disabled_scroll";
			}
		}
	}

	//*************************** 草稿 ***************************

	/** 配置面板的草稿：确认前不影响 HomeData */
	public static class Draft {

		private final EnumMap<Category, HashSet<String>> disabled = new EnumMap<>( Category.class );

		public Draft( Snapshot base ){
			for (Category c : Category.values()){
				disabled.put( c, new HashSet<String>() );
			}
			// Snapshot 的 disabled 是私有的；通过 isAllowed 反推当前禁用项
			for (Category c : Category.values()){
				for (Class<?> cls : classes( c )){
					if (!base.isAllowed( cls ) && !isFixed( cls )){
						disabled.get( c ).add( simpleName( cls ) );
					}
				}
			}
		}

		public boolean isEnabled( Category cat, Class<?> cls ){
			if (isFixed( cls )) return true;
			return !disabled.get( cat ).contains( simpleName( cls ) );
		}

		public void setEnabled( Category cat, Class<?> cls, boolean enabled ){
			if (isFixed( cls )) return;
			if (enabled) disabled.get( cat ).remove( simpleName( cls ) );
			else disabled.get( cat ).add( simpleName( cls ) );
		}

		public void resetPage( Category cat ){
			disabled.get( cat ).clear();
		}

		public Snapshot snapshot(){
			return new Snapshot( disabled );
		}
	}

	/** 当前家园配置的快照 */
	public static Snapshot current(){
		return HomeData.currentSnapshot();
	}

	/** 生成时使用：局内优先本局快照，局外（营地/标题）用当前家园配置 */
	public static Snapshot forGeneration(){
		if (Dungeon.hero != null && Dungeon.homeFilter != null){
			return Dungeon.homeFilter;
		}
		return current();
	}

	/** 新开局快照（即使全启用也返回非 null，和旧档「缺快照」区分开） */
	public static Snapshot snapshotForNewRun(){
		return current();
	}

	private static Category fromGenerator( Generator.Category genCat ){
		//v6（2026-11-19）：卷轴配置迁到图书馆后，旧白名单不再参与任何随机生成过滤
		return null;
	}
}
