/*
 * 家园药水：毒圈秘药的地图边缘毒雾圈。
 *
 * 口径（2026-11-19 用户确认）：
 *  - 使用后从地图最边缘生成一圈毒雾；
 *  - 每 5 回合向内收缩一圈；
 *  - 持续到玩家死亡或离开当前楼层。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

import java.util.HashSet;

public class ToxicRingBuff extends Buff {

	private static final int SHRINK_TURNS = 5;
	private static final int GAS_PER_CELL = 300;

	private int ring = 0;
	private int ticks = 0;
	private int gasPerCell = GAS_PER_CELL;

	private transient Level level;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	public static void apply( Hero hero ){
		apply( hero, 1f );
	}

	/** 女巫专精适配：每格毒雾浓度按倍率提升（mult=1 时与原效果一致）。 */
	public static void apply( Hero hero, float mult ){
		if (hero == null) return;
		Buff.detach( hero, ToxicRingBuff.class );
		ToxicRingBuff b = Buff.affect( hero, ToxicRingBuff.class );
		b.ring = 0;
		b.ticks = 0;
		b.gasPerCell = Math.max( 1, Math.round( GAS_PER_CELL * mult ) );
		b.level = Dungeon.level;
		b.seedRing( 0 );
		b.ring = 1;
		BuffIndicator.refreshHero();
	}

	@Override
	public boolean act(){
		if (Dungeon.level == null){
			detach();
			return true;
		}
		//读档时 Dungeon.level 在英雄恢复前被置空，此处首次 tick 采纳当前关卡，避免效果被误判为换层
		if (level == null){
			level = Dungeon.level;
		}
		if (Dungeon.level != level){
			detach();
			return true;
		}

		ticks++;
		if (ticks % SHRINK_TURNS == 0){
			seedRing( ring );
			ring++;
		}
		spend( TICK );
		return true;
	}

	private void seedRing( int r ){
		if (Dungeon.level == null) return;
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		if (r < 0 || r >= Math.min( w, h ) / 2){
			detach();
			return;
		}

		HashSet<Integer> cells = new HashSet<>();
		for (int x = 0; x < w; x++){
			addCell( cells, r * w + x );
			addCell( cells, (h - 1 - r) * w + x );
		}
		for (int y = 0; y < h; y++){
			addCell( cells, y * w + r );
			addCell( cells, y * w + (w - 1 - r) );
		}

		for (int cell : cells){
			Blob gas = Blob.seed( cell, gasPerCell, ToxicGas.class );
			gas.markPotionSourced();
			GameScene.add( gas );
		}
	}

	private void addCell( HashSet<Integer> cells, int cell ){
		if (Dungeon.level == null || !Dungeon.level.insideMap( cell )) return;
		if (Dungeon.level.solid[cell]) return;
		if (Dungeon.level.map[cell] == Terrain.CHASM) return;
		cells.add( cell );
	}

	@Override
	public int icon(){
		return BuffIndicator.POISON;
	}

	@Override
	public void tintIcon( Image icon ){
		icon.hardlight( 0.6f, 1.4f, 0.4f );
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( ring );
	}

	@Override
	public String desc(){
		return Messages.get( this, "desc", SHRINK_TURNS );
	}

	private static final String RING = "ring";
	private static final String TICKS = "ticks";
	private static final String GAS = "gas_per_cell";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( RING, ring );
		bundle.put( TICKS, ticks );
		bundle.put( GAS, gasPerCell );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		ring = bundle.getInt( RING );
		ticks = bundle.getInt( TICKS );
		gasPerCell = bundle.contains( GAS ) ? bundle.getInt( GAS ) : GAS_PER_CELL;
		//level 为 transient：读档时 Dungeon.level 尚为 null，交给 act() 首次 tick 绑定
	}
}
