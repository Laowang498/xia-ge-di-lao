/*
 * 万能宝石适应之甲（2026-10-29）
 *
 * 6 阶护甲：抵挡 5+lvl ~ 12+4×lvl，力量 22（每 2 级 -1）。
 * - 适应：受到伤害后，后续同类型伤害每层 -40%，最多 3 层（封顶 100%），
 *   持续 4 回合；新同类型伤害刷新时长；护盾吸收也算“受到伤害”。
 * - 六类：物理 / 魔法 / 火焰 / 电流 / 毒蚀 / 流血。
 * - 来源：12 挑战克苏鲁高级池随机实体；或全能甲+无序结晶+时间之钟+30 炼金能量合成。
 * - 不进入常规 T1~T5 掉落池。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.TimeClock;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.UnstableSpell;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;

import java.util.ArrayList;
import java.util.EnumMap;

public class OmniGemAdaptArmor extends Armor {

	/** 每层减伤 40%；最多 3 层（封顶 100%）；持续 4 回合。 */
	public static final int ADAPT_REDUCTION = 40;
	public static final int ADAPT_MAX_STACKS = 3;
	public static final int ADAPT_TURNS = 4;

	{
		image = ItemSpriteSheet.OMNI_GEM_ADAPT_ARMOR;
	}

	public OmniGemAdaptArmor() {
		super( 6 );
	}

	@Override
	public int DRMax( int lvl ) {
		return 12 + 4 * Math.max( 0, lvl );
	}

	@Override
	public int DRMin( int lvl ) {
		return 5 + Math.max( 0, lvl );
	}

	@Override
	public int STRReq( int lvl ) {
		//22；每 2 级 -1（最低 1，避免负数）
		int req = Math.max( 1, 22 - Math.max( 0, lvl ) / 2 );
		return applyMasteryPotion( req );
	}

	@Override
	public int value() {
		return 0;
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect", ADAPT_REDUCTION, ADAPT_MAX_STACKS, ADAPT_TURNS );
		return info;
	}

	public enum DamageKind {
		PHYSICAL,
		MAGIC,
		FIRE,
		SHOCK,
		POISON,
		BLEED
	}

	/** 伤害类型归类：复用项目现有判定，不新增全局伤害枚举。 */
	public static DamageKind kindOf( Object src ) {
		if (src == null){
			return DamageKind.PHYSICAL;
		}
		//火焰/电流优先于“魔法”归类：火焰法杖、闪电法杖同时也在 AntiMagic.RESISTS 里，
		//但适应甲要按玩家看到的元素类型分通道。
		if (PrismaticArmor.isFireSource( src ) || src instanceof Burning || src instanceof Fire
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast){
			return DamageKind.FIRE;
		}
		if (PrismaticArmor.isShockSource( src ) || src instanceof Electricity
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning){
			return DamageKind.SHOCK;
		}
		if (src instanceof Poison || src instanceof Corrosion || src instanceof Ooze){
			return DamageKind.POISON;
		}
		if (src instanceof Bleeding){
			return DamageKind.BLEED;
		}
		if (AntiMagic.RESISTS.contains( src.getClass() )){
			return DamageKind.MAGIC;
		}
		return DamageKind.PHYSICAL;
	}

	/** 取（或惰性挂载）适应跟踪器；未穿本甲时返回 null。 */
	private static AdaptationTracker tracker( Hero hero ) {
		if (hero == null || hero.belongings == null) return null;
		if (!(hero.belongings.armor() instanceof OmniGemAdaptArmor)) return null;
		return Buff.affect( hero, AdaptationTracker.class );
	}

	/** 按当前层数降低本次伤害（在最终伤害落地前调用）。 */
	public static int reduceDamage( Hero hero, int dmg, Object src ) {
		if (dmg <= 0) return dmg;
		AdaptationTracker tracker = tracker( hero );
		if (tracker == null) return dmg;
		int pct = tracker.reduction( kindOf( src ) );
		if (pct <= 0) return dmg;
		return Math.max( 0, Math.round( dmg * (1f - pct / 100f) ) );
	}

	/** 本次实际受到伤害后叠层（护盾吸收也算）。 */
	public static void onHeroDamaged( Hero hero, Object src, int dmg ) {
		if (dmg <= 0) return;
		AdaptationTracker tracker = tracker( hero );
		if (tracker != null){
			tracker.addStack( kindOf( src ) );
		}
	}

	@Override
	public void activate( Char ch ) {
		super.activate( ch );
		if (ch instanceof Hero && ((Hero) ch).belongings.armor() == this){
			Buff.affect( (Hero) ch, AdaptationTracker.class );
		}
	}

	@Override
	public boolean doEquip( Hero hero ) {
		boolean ok = super.doEquip( hero );
		if (ok){
			Buff.affect( hero, AdaptationTracker.class );
		}
		return ok;
	}

	@Override
	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {
		boolean ok = super.doUnequip( hero, collect, single );
		if (ok){
			Buff.detach( hero, AdaptationTracker.class );
		}
		return ok;
	}

	// ==================================================================
	// 适应跟踪器
	// ==================================================================

	public static class AdaptationTracker extends Buff {

		private final EnumMap<DamageKind, Integer> stacks = new EnumMap<>( DamageKind.class );
		private final EnumMap<DamageKind, Float> remaining = new EnumMap<>( DamageKind.class );

		{
			type = buffType.POSITIVE;
			announced = false;
		}

		public void addStack( DamageKind kind ) {
			int stack = stacks.containsKey( kind ) ? stacks.get( kind ) : 0;
			stacks.put( kind, Math.min( ADAPT_MAX_STACKS, stack + 1 ) );
			remaining.put( kind, (float) ADAPT_TURNS );
		}

		public int reduction( DamageKind kind ) {
			int stack = stacks.containsKey( kind ) ? stacks.get( kind ) : 0;
			return Math.min( 100, ADAPT_REDUCTION * stack );
		}

		@Override
		public boolean act() {
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive()
					|| !(hero.belongings != null && hero.belongings.armor() instanceof OmniGemAdaptArmor)){
				detach();
				return true;
			}

			for (DamageKind kind : DamageKind.values()){
				Float left = remaining.get( kind );
				if (left == null) continue;
				left -= TICK;
				if (left <= 0f){
					remaining.remove( kind );
					stacks.remove( kind );
				} else {
					remaining.put( kind, left );
				}
			}

			spend( TICK );
			return true;
		}

		private static final String ADAPT = "adapt_stacks";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			String[] entries = new String[stacks.size()];
			int i = 0;
			for (DamageKind kind : DamageKind.values()){
				Integer stack = stacks.get( kind );
				if (stack == null || stack <= 0) continue;
				float left = remaining.containsKey( kind ) ? remaining.get( kind ) : 0f;
				entries[i++] = kind.name() + ":" + stack + ":" + left;
			}
			bundle.put( ADAPT, entries );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			stacks.clear();
			remaining.clear();
			if (!bundle.contains( ADAPT )) return;
			for (String entry : bundle.getStringArray( ADAPT )){
				if (entry == null || entry.isEmpty()) continue;
				String[] parts = entry.split( ":" );
				if (parts.length < 3) continue;
				try {
					DamageKind kind = DamageKind.valueOf( parts[0] );
					int stack = Math.max( 0, Math.min( ADAPT_MAX_STACKS, Integer.parseInt( parts[1] ) ) );
					float left = Math.max( 0f, Math.min( (float) ADAPT_TURNS, Float.parseFloat( parts[2] ) ) );
					if (stack > 0 && left > 0f){
						stacks.put( kind, stack );
						remaining.put( kind, left );
					}
				} catch (Exception ignored){
					//旧档/脏数据：忽略该条
				}
			}
		}
	}

	// ==================================================================
	// 炼金配方：全能甲 + 无序结晶 + 时间之钟 + 30 能量 → 万能宝石适应之甲
	// ==================================================================

	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe {

		@Override
		public boolean testIngredients( ArrayList<Item> ingredients ) {
			if (!MetaProgress.isArmorUnlocked( OmniGemAdaptArmor.class.getSimpleName() )){
				return false;
			}
			if (ingredients == null || ingredients.size() != 3){
				return false;
			}
			boolean prismatic = false;
			boolean spell = false;
			boolean clock = false;
			for (Item item : ingredients){
				if (item instanceof PrismaticArmor){
					if (!item.isIdentified() || item.cursed) return false;
					prismatic = true;
				} else if (item instanceof UnstableSpell){
					spell = true;
				} else if (item instanceof TimeClock){
					clock = true;
				}
			}
			return prismatic && spell && clock;
		}

		@Override
			public int cost( ArrayList<Item> ingredients ) {
			return 30;
		}

		@Override
		public Item sampleOutput( ArrayList<Item> ingredients ) {
			OmniGemAdaptArmor out = new OmniGemAdaptArmor();
			out.identify( false );
			return out;
		}

		@Override
		public Item brew( ArrayList<Item> ingredients ) {
			if (!testIngredients( ingredients )) return null;

			for (Item item : ingredients){
				Dungeon.quickslot.clearItem( item );
				if (item.quantity() > 1){
					item.quantity( item.quantity() - 1 );
				} else {
					item.quantity( 0 );
				}
			}

			OmniGemAdaptArmor out = new OmniGemAdaptArmor();
			out.cursed = false;
			out.cursedKnown = true;
			out.identify( false );
			return out;
		}
	}
}
