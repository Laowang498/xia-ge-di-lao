/*
 * 单手镰刀（2026-11-03）：2 阶近战武器。
 * 2~17 伤害、力量 12；[灵魂收割] 击杀非幽灵单位 +1 灵魂，满 20 自动进阶为多齿镰刀（2026-11-03 由 40 下调）。
 * 背包内不能与炽天使之剑（神王之剑 5 阶）/神圣之剑共存，冲突时自动丢弃。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class OneHandSickle extends SoulSickle {

	{
		image = ItemSpriteSheet.ONE_HAND_SICKLE;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1f;

		tier = 2;
	}

	@Override
	public int min( int lvl ){
		return 2 + lvl;
	}

	@Override
	public int max( int lvl ){
		return 17 + 3 * lvl;
	}

	@Override
	public int STRReq( int lvl ){
		int req = 12 - (lvl >= 1 ? 1 : 0) - Math.max( 0, (lvl - 1) / 2 );
		if (masteryPotionBonus){
			req -= 2;
		}
		return Math.max( 5, req );
	}

	@Override
	public int soulCap(){
		//2026-11-03 玩家设定：进阶需求 40 → 20
		return 20;
	}

	@Override
	protected void onSoulsChanged(){
		if (souls >= soulCap() && Dungeon.hero != null && Dungeon.hero.isAlive()){
			advance();
		}
	}

	private void advance(){
		replaceWith( new MultiToothSickle(), Dungeon.hero );
		GLog.p( Messages.get( OneHandSickle.class, "advanced" ) );
	}

	/**
	 * 2 阶掉落出口统一调用：全局唯一。
	 * 已掉过则替换为普通镰刀，保证本局不会再出第二把。
	 */
	public static Item markDrop( Item result ){
		if (!(result instanceof OneHandSickle)) return result;
		if (Dungeon.LimitedDrops.ONE_HAND_SICKLE.count > 0){
			return new Sickle().random();
		}
		Dungeon.LimitedDrops.ONE_HAND_SICKLE.count++;
		return result;
	}

	//--------------------------------------------------------------
	// 圣剑冲突：自动丢弃
	//--------------------------------------------------------------

	@Override
	public boolean collect( Bag container ){
		Hero hero = Dungeon.hero;
		if (hero != null && hasHolySword( hero )){
			GLog.w( Messages.get( OneHandSickle.class, "conflict" ) );
			return false;
		}
		return super.collect( container );
	}

	/**
	 * 获得神圣之剑 / 炽天使之剑时调用：背包内的单手镰刀自动丢弃到脚下。
	 * （反方向的冲突在 collect 里拦截，方向不同但结果一致）
	 */
	public static void dropIfHolySwordGained( Hero hero ){
		if (hero == null || hero.belongings == null) return;
		OneHandSickle s = hero.belongings.getItem( OneHandSickle.class );
		if (s == null) return;
		if (s.isEquipped( hero )){
			s.doUnequip( hero, false, false );
		}
		for (Bag b : hero.belongings.getBags()){
			if (b.items.contains( s )){
				GLog.w( Messages.get( OneHandSickle.class, "conflict" ) );
				s.detachAll( b );
				if (Dungeon.level != null){
					Dungeon.level.drop( s, hero.pos ).sprite.drop();
				}
				return;
			}
		}
	}

	private static boolean hasHolySword( Hero hero ){
		if (hero.belongings == null) return false;
		if (hero.belongings.getItem( HolySword.class ) != null) return true;
		Item godKing = hero.belongings.getItem( GodKingSword.class );
		return godKing instanceof GodKingSword && ((GodKingSword) godKing).form >= 5;
	}
}
