/*
 * 家园系统：新药水/卷轴的解锁状态（v7）。
 *
 * 规则（2026-11-20 用户确认）：
 *  - 所有家园新增可配置物品默认锁定；
 *  - 解锁后才允许在药水房/图书馆配置，并才会通过配置进入随机生成；
 *  - 解锁来源：花园箱子、营地 5 星任务、家园防御胜利宝箱；
 *  - 状态随花园存档持久化（HomeData.home_unlocked）。
 */

package com.shatteredpixel.shatteredpixeldungeon.home;

import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.AdaptiveBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.AnestheticPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.BarrierPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.CorrosionPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.DewBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.FlameShieldBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.IceBlastPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.InfernalElixir;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.MireBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.PotionOfLurking;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.PotionOfTrenbolone;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.SwampBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.SwampPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.ToxicRingElixir;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.ScrollOfDigging;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.ScrollOfEarthquake;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.ScrollOfIncentive;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.ScrollOfLesserClone;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.home.ScrollOfPerfectClone;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.noosa.Game;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;

public final class HomeUnlocks {

	/** 受解锁系统管理的全部家园新物品（顺序稳定，面板/日志用）。 */
	private static final List<Class<?>> ALL = Arrays.asList(
			ToxicRingElixir.class,
			BarrierPotion.class,
			AdaptiveBrew.class,
			CorrosionPotion.class,
			InfernalElixir.class,
			SwampPotion.class,
			SwampBrew.class,
			MireBrew.class,
			AnestheticPotion.class,
			FlameShieldBrew.class,
			ScrollOfIncentive.class,
			ScrollOfLesserClone.class,
			ScrollOfPerfectClone.class,
			//2026-11-23 第四期
			ScrollOfDigging.class,
			DewBrew.class,
			IceBlastPotion.class,
			//2026-12-02
			PotionOfLurking.class,
			PotionOfTrenbolone.class,
			ScrollOfEarthquake.class );

	private static final LinkedHashSet<String> unlocked = new LinkedHashSet<>();

	private HomeUnlocks(){}

	public static List<Class<?>> all(){
		return new ArrayList<>( ALL );
	}

	public static boolean isManaged( Class<?> cls ){
		return cls != null && ALL.contains( cls );
	}

	public static boolean isUnlocked( Class<?> cls ){
		return cls == null || !isManaged( cls ) || unlocked.contains( cls.getSimpleName() );
	}

	/**
	 * 电脑版配置全解锁（2026-11-20 用户要求）：
	 * 电脑版不再受花园解锁/图鉴拥有限制，所有药水、卷轴都能直接配置并生效。
	 */
	public static boolean configUnlockAll(){
		return Game.platform != null && Game.platform.isDesktop();
	}

	/** 只返回受管且已解锁的物品（非受管物品不在此列） */
	public static boolean unlock( Class<?> cls ){
		if (!isManaged( cls )) return false;
		return unlocked.add( cls.getSimpleName() );
	}

	public static List<Class<?>> locked(){
		List<Class<?>> out = new ArrayList<>();
		for (Class<?> cls : ALL){
			if (!unlocked.contains( cls.getSimpleName() )) out.add( cls );
		}
		return out;
	}

	public static int lockedCount(){
		return locked().size();
	}

	public static int unlockedCount(){
		return unlocked.size();
	}

	/** 随机解锁最多 count 个未解锁物品；返回实际解锁的类 */
	public static List<Class<?>> unlockRandom( int count ){
		List<Class<?>> pool = locked();
		List<Class<?>> result = new ArrayList<>();
		if (count <= 0 || pool.isEmpty()) return result;

		//洗牌，避免总按固定顺序
		for (int i = pool.size() - 1; i > 0; i--){
			int j = Random.Int( i + 1 );
			Class<?> tmp = pool.get( i );
			pool.set( i, pool.get( j ) );
			pool.set( j, tmp );
		}
		int n = Math.min( count, pool.size() );
		for (int i = 0; i < n; i++){
			Class<?> cls = pool.get( i );
			unlocked.add( cls.getSimpleName() );
			result.add( cls );
		}
		return result;
	}

	public static void reset(){
		unlocked.clear();
	}

	/** 读档：只接受受管类名；未知/脏数据静默跳过 */
	public static void load( String[] names ){
		unlocked.clear();
		if (names == null) return;
		for (String name : names){
			if (name == null || name.isEmpty()) continue;
			for (Class<?> cls : ALL){
				if (cls.getSimpleName().equals( name )){
					unlocked.add( name );
					break;
				}
			}
		}
	}

	public static String[] toArray(){
		return unlocked.toArray( new String[0] );
	}

	public static String displayName( Class<?> cls ){
		if (cls == null) return "";
		String name = Messages.get( cls, "name" );
		return name == null || name.isEmpty() ? cls.getSimpleName() : name;
	}

	/** 解锁结果拼成“A、B”形式，供 toast/公告使用 */
	public static String namesOf( List<Class<?>> classes ){
		if (classes == null || classes.isEmpty()) return "";
		StringBuilder sb = new StringBuilder();
		for (Class<?> cls : classes){
			if (sb.length() > 0) sb.append( "、" );
			sb.append( displayName( cls ) );
		}
		return sb.toString();
	}
}
