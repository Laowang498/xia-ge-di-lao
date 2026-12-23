/*
 * 宝可梦模式·穿戴护甲（寄居蟹）
 *
 * 把玩家当前装备的护甲临时穿到施法者身上 5 回合：
 *  - 玩家装备槽暂时清空，护甲对象由本 Buff 持有；
 *  - 施法者获得护甲 DR、闪避、刻印 proc、刻印等级与可投影的词条数值；
 *  - 时间到 / 施法者死亡 / 被收回时自动归还玩家（槽位为空则重新装备，否则进背包）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.Affix;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class BorrowedArmorBuff extends Buff {

	private static final int TOTAL_TURNS = 5;

	private Armor armor;
	private int turns = TOTAL_TURNS;

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	/** 借用玩家护甲；玩家没有护甲或已有本 Buff 时返回 false。 */
	public static boolean apply( Char target ){
		if (target == null || Dungeon.hero == null || Dungeon.hero.belongings == null) return false;
		if (target == Dungeon.hero) return false;
		if (target.buff( BorrowedArmorBuff.class ) != null) return false;

		Armor borrowed = Dungeon.hero.belongings.armor;
		if (borrowed == null) return false;
		Dungeon.hero.belongings.armor = null;

		BorrowedArmorBuff b = Buff.affect( target, BorrowedArmorBuff.class );
		b.armor = borrowed;
		b.turns = TOTAL_TURNS;
		return true;
	}

	public static Armor armorOf( Char ch ){
		BorrowedArmorBuff b = ch == null ? null : ch.buff( BorrowedArmorBuff.class );
		return b == null ? null : b.armor;
	}

	/** 存档/换层前强制归还所有借出的护甲，避免玩家跨层后装备锁在旧层怪物身上。 */
	public static void returnAll(){
		if (Dungeon.hero == null) return;
		for (Char ch : com.shatteredpixel.shatteredpixeldungeon.actors.Actor.chars()){
			BorrowedArmorBuff b = ch == null ? null : ch.buff( BorrowedArmorBuff.class );
			if (b != null) b.detach();
		}
	}

	public static int affix( Char ch, Affix affix ){
		Armor a = armorOf( ch );
		return a == null || affix == null ? 0 : Math.max( 0, a.affixValue( affix.id() ) );
	}

	public static float speedMultiplier( Char ch ){
		return 1f + affix( ch, Affix.MOVE_SPEED ) / 100f;
	}

	public static float accuracyMultiplier( Char ch ){
		return 1f + affix( ch, Affix.ACCURACY ) / 100f;
	}

	public static int attackBonus( Char ch ){
		return affix( ch, Affix.ATTACK );
	}

	public static float evasionFactor( Char ch, float base ){
		Armor a = armorOf( ch );
		if (a == null) return base;
		float eva = a.evasionFactor( ch, base );
		return eva * (1f + affix( ch, Affix.EVASION ) / 100f);
	}

	public static int proc( Char defender, Char attacker, int damage ){
		Armor a = armorOf( defender );
		return a == null ? damage : a.proc( attacker, defender, damage );
	}

	public static int glyphLevel( Char ch, Class<? extends Armor.Glyph> cls ){
		Armor a = armorOf( ch );
		return a == null || cls == null || !a.hasGlyph( cls, ch ) ? 0 : a.buffedLvl();
	}

	/** 词条减伤（DMG_REDUCE，百分比，整体上限 50%）。 */
	public static int reduceDamage( Char ch, int damage ){
		int pct = Math.min( 50, affix( ch, Affix.DMG_REDUCE ) );
		if (pct <= 0 || damage <= 0) return damage;
		return Math.max( 0, Math.round( damage * (1f - pct / 100f) ) );
	}

	@Override
	public boolean act(){
		turns--;
		if (turns <= 0){
			detach();
		} else {
			spend( TICK );
		}
		return true;
	}

	@Override
	public void detach(){
		returnArmor();
		super.detach();
	}

	private void returnArmor(){
		if (armor == null) return;
		Armor a = armor;
		armor = null;

		if (Dungeon.hero == null || Dungeon.hero.belongings == null){
			if (Dungeon.level != null && target != null && target.pos >= 0){
				Dungeon.level.drop( a, target.pos ).sprite.drop();
			}
			return;
		}

		if (Dungeon.hero.belongings.armor == null){
			Dungeon.hero.belongings.armor = a;
		} else if (!a.collect() && Dungeon.level != null){
			Dungeon.level.drop( a, Dungeon.hero.pos ).sprite.drop();
		}
	}

	@Override
	public int icon(){
		return BuffIndicator.ARMOR;
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( Math.max( 1, turns ) );
	}

	@Override
	public String desc(){
		String name = armor == null ? "护甲" : armor.name();
		return "临时穿戴 " + name + "，剩余 " + Math.max( 1, turns ) + " 回合。";
	}

	private static final String ARMOR = "borrowed_armor";
	private static final String TURNS = "borrowed_armor_turns";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		if (armor != null) bundle.put( ARMOR, armor );
		bundle.put( TURNS, turns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		armor = bundle.contains( ARMOR ) ? (Armor)bundle.get( ARMOR ) : null;
		turns = bundle.getInt( TURNS );
	}
}
