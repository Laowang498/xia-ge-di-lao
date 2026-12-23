/*
 * 家园药水配置：炼金兼容归一工具。
 *
 * 规则：新药水在炼金台/快捷配方中按对应原版药水计数；匹配前统一走 baseClass()。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.potions.home;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;

public final class HomePotionCompat {

	private HomePotionCompat(){}

	/** 物品参与配方匹配时使用的类（新药水归一为原版药水类） */
	public static Class<?> baseClass( Item item ){
		if (item instanceof HomePotionVariant){
			return ((HomePotionVariant) item).baseClass();
		}
		return item == null ? null : item.getClass();
	}

	/** 类级别的归一（用于配置/图鉴） */
	public static Class<?> baseClass( Class<?> cls ){
		if (cls != null && HomePotionVariant.class.isAssignableFrom( cls )){
			try {
				HomePotionVariant v = (HomePotionVariant) cls.newInstance();
				return v.baseClass();
			} catch (Exception ignored){}
		}
		return cls;
	}

	public static boolean matches( Item item, Class<?> expected ){
		return expected != null && baseClass( item ) == expected;
	}

	public static boolean isVariant( Class<?> cls ){
		return cls != null && HomePotionVariant.class.isAssignableFrom( cls );
	}

	/** 投掷该家园变体时是否应显示“有害药水”确认。 */
	public static boolean isHarmfulWhenThrown( Class<?> cls ){
		return cls == CorrosionPotion.class
				|| cls == SwampPotion.class
				|| cls == AnestheticPotion.class
				|| cls == InfernalElixir.class
				|| cls == ToxicRingElixir.class
				|| cls == MireBrew.class
				|| cls == SwampBrew.class;
	}

	/** Also count home potions with a beneficial or area effect on impact. */
	public static boolean hasThrowEffect(Potion potion) {
		return potion instanceof HomeBrew || potion instanceof BarrierPotion
				|| potion instanceof FlameShieldBrew || potion instanceof IceBlastPotion;
	}

	/** 判断某个类是否可视为某个原版药水类（含本身） */
	public static boolean isSameBase( Class<?> cls, Class<?> base ){
		if (cls == null || base == null) return false;
		return cls == base || baseClass( cls ) == base;
	}

	@SuppressWarnings("unchecked")
	public static Class<? extends Potion> asPotionClass( Class<?> cls ){
		return cls != null && Potion.class.isAssignableFrom( cls ) ? (Class<? extends Potion>) cls : null;
	}
}
