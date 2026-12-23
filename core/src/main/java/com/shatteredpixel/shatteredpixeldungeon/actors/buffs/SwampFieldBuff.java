/*
 * 家园药水：沼泽地块（SwampFieldBuff）。
 *
 * 口径（2026-11-19 用户确认）：
 *  - 持续 15 回合；
 *  - 上方非飞行敌人减速 50%；
 *  - 上方非飞行/机器敌人每回合获得 2 回合腐蚀淤泥（用 Corrosion 承载）；
 *  - 每 2 回合在沼泽格生成毒雾；
 *  - 沼泽地上的非飞行单位无法释放位移技能。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SwampToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.SwampFieldFx;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.home.HomePotionEffects;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

import java.util.HashSet;
import java.util.Set;

public class SwampFieldBuff extends Buff {

	public static final int DURATION = 15;
	private static final int GAS_PER_CELL = 160;
	private static final float CORROSION_DURATION = 2f;
	private static final int CORROSION_DAMAGE = 2;

	private int center = -1;
	private int minDist = 0;
	private int maxDist = 2;
	private int turns = DURATION;
	private int gasTick = 0;

	private transient Level level;
	private transient SwampFieldFx fx;
	private transient Set<Integer> cells;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	public static void apply( Hero caster, int center, int minDist, int maxDist ){
		apply( caster, center, minDist, maxDist, 1f );
	}

	/** 女巫专精适配：沼泽持续时间按倍率延长（mult=1 时与原效果一致）。 */
	public static void apply( Hero caster, int center, int minDist, int maxDist, float mult ){
		if (caster == null || Dungeon.level == null || !Dungeon.level.insideMap( center )) return;
		SwampFieldBuff old = caster.buff( SwampFieldBuff.class );
		if (old != null) old.detach();

		SwampFieldBuff b = Buff.affect( caster, SwampFieldBuff.class );
		b.center = center;
		b.minDist = Math.max( 0, minDist );
		b.maxDist = Math.max( b.minDist, maxDist );
		b.turns = Math.max( 1, Math.round( DURATION * mult ) );
		b.gasTick = 0;
		b.level = Dungeon.level;
		b.cells = b.collectCells();
		b.fx = SwampFieldFx.show( b.cells );
		BuffIndicator.refreshHero();
	}

	/** 沼泽禁位移：非飞行单位站在任一沼泽格上时返回 true。 */
	public static boolean blocksDisplacement( Char ch ){
		return ch != null && !ch.flying && isInSwamp( ch );
	}

	/** 任意单位（含飞行）是否站在沼泽格上。 */
	public static boolean isInSwamp( Char ch ){
		if (ch == null) return false;
		Hero hero = Dungeon.hero;
		if (hero == null) return false;
		SwampFieldBuff b = hero.buff( SwampFieldBuff.class );
		if (b == null) return false;
		Set<Integer> cells = b.cells != null ? b.cells : b.collectCells();
		return cells.contains( ch.pos );
	}

	private Set<Integer> collectCells(){
		Set<Integer> out = new HashSet<>();
		if (Dungeon.level == null) return out;
		for (int i = 0; i < Dungeon.level.length(); i++){
			if (!Dungeon.level.passable[i]) continue;
			int d = Dungeon.level.distance( center, i );
			if (d >= minDist && d <= maxDist) out.add( i );
		}
		return out;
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
		if (cells == null) cells = collectCells();
		if (fx == null) fx = SwampFieldFx.show( cells );

		for (int cell : cells){
			Char ch = Actor.findChar( cell );
			if (ch == null || !ch.isAlive() || ch.alignment != Char.Alignment.ENEMY) continue;

			if (!ch.flying){
				MudSlowBuff.apply( ch, 50 );
			}
			if (!ch.flying && !HomePotionEffects.isMachine( ch )){
				Buff.affect( ch, Corrosion.class ).set( CORROSION_DURATION, CORROSION_DAMAGE );
			}
		}

		gasTick++;
		if (gasTick % 2 == 0){
			for (int cell : cells){
				SwampToxicGas gas = Blob.seed( cell, GAS_PER_CELL, SwampToxicGas.class );
				gas.refreshLife();
				gas.markPotionSourced();
				GameScene.add( gas );
			}
		}

		turns--;
		if (turns <= 0){
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	@Override
	public void detach(){
		if (Dungeon.level != null){
			Blob gas = Dungeon.level.blobs.get( SwampToxicGas.class );
			if (gas != null) gas.fullyClear();
		}
		if (fx != null){
			fx.close();
			fx = null;
		}
		super.detach();
	}

	@Override
	public int icon(){
		return BuffIndicator.CRIPPLE;
	}

	@Override
	public void tintIcon( Image icon ){
		icon.hardlight( 0.8f, 1.1f, 0.5f );
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( Math.max( 1, turns ) );
	}

	@Override
	public String desc(){
		return Messages.get( this, "desc", Math.max( 1, turns ) );
	}

	private static final String CENTER = "center";
	private static final String MIN = "min_dist";
	private static final String MAX = "max_dist";
	private static final String TURNS = "turns";
	private static final String GAS = "gas_tick";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( CENTER, center );
		bundle.put( MIN, minDist );
		bundle.put( MAX, maxDist );
		bundle.put( TURNS, turns );
		bundle.put( GAS, gasTick );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		center = bundle.getInt( CENTER );
		minDist = bundle.getInt( MIN );
		maxDist = bundle.getInt( MAX );
		turns = bundle.getInt( TURNS );
		gasTick = bundle.getInt( GAS );
		//level/cells/fx 为 transient：读档后由 act() 首次 tick 重新绑定关卡并重算格子
	}
}
