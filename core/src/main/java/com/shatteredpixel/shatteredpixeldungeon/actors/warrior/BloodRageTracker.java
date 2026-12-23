/*
 * 虾哥地牢 · 狂暴战士天赋「血怒」追踪器。
 *
 * 记录对每个敌人的近战命中次数；对同一敌人累计满 6 次触发：
 *   - 对其施加易伤（+1/+2：3 回合；+3：4 回合）；
 *   - 自身攻击力提高 力量×0.2/0.3/0.4（不可叠加，持续到战斗结束）。
 * 羊刀（传说天赋·连打变体）触发命中的那一次由 RageWarriorFuncs 额外 +1 计数。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.warrior;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

import java.util.HashMap;
import java.util.Map;

public class BloodRageTracker extends Buff {

	{
		actPriority = Actor.VFX_PRIO;
	}

	/** 每个敌人 id → 已累计的近战命中次数。 */
	public HashMap<Integer,Integer> hits = new HashMap<>();
	/** 攻击力加成（力量×0.2/0.3/0.4），持续到战斗结束；不可叠加。 */
	public float attackBonus = 0f;

	/** 记一次近战命中；达 6 次触发易伤 + 攻击力加成，随后该敌人计数清零。 */
	public void addHit( int enemyId, int pts ){
		int count = hits.containsKey( enemyId ) ? hits.get( enemyId ) : 0;
		count++;
		if (count >= 6){
			trigger( enemyId, pts );
			count = 0;
		}
		hits.put( enemyId, count );
	}

	private void trigger( int enemyId, int pts ){
		Hero hero = (Hero) target;
		//攻击力加成：不可叠加，按当前天赋档位直接覆盖
		float factor = (pts >= 3) ? 0.4f : (pts == 2 ? 0.3f : 0.2f);
		attackBonus = hero.STR * factor;

		//易伤：+1/+2 为 3 回合；+3 为 4 回合
		Actor a = Actor.findById( enemyId );
		if (a instanceof Char){
			Char enemy = (Char) a;
			if (enemy.isAlive()){
				float dur = (pts >= 3) ? 4f : 3f;
				Buff.affect( enemy, Vulnerable.class, dur );
			}
		}
	}

	@Override
	public boolean act(){
		if (!(target instanceof Hero) || ((Hero) target).subClass != HeroSubClass.RAGE_WARRIOR){
			attackBonus = 0f;
			hits.clear();
			detach();
			return true;
		}
		Hero hero = (Hero) target;
		//「持续到战斗结束」：脱离战斗即清除攻击力加成
		if (attackBonus != 0f && !StoneDirectionFuncs.inCombat( hero )){
			attackBonus = 0f;
		}
		spend( TICK );
		return true;
	}

	/** 当前对单一敌人的最高累计命中次数。 */
	public int maxHitCount(){
		int max = 0;
		for (Integer v : hits.values()){
			if (v != null && v > max) max = v;
		}
		return max;
	}

	@Override
	public int icon(){
		//有累计进度或已获得攻击力加成时才显示图标，避免全程占用状态栏
		return (attackBonus > 0f || maxHitCount() > 0) ? BuffIndicator.BERSERK : BuffIndicator.NONE;
	}

	@Override
	public void tintIcon( Image icon ){
		icon.hardlight( 1f, 0.3f, 0.3f );
	}

	@Override
	public String iconTextDisplay(){
		if (attackBonus > 0f) return "+" + Math.round( attackBonus );
		return Integer.toString( maxHitCount() );
	}

	@Override
	public String name(){
		return "血怒";
	}

	@Override
	public String desc(){
		return "对同一敌人近战命中累计：" + maxHitCount() + "/6\n"
				+ "满 6 次：对其施加易伤，自身攻击力提高 力量×0.2~0.4，持续到战斗结束"
				+ (attackBonus > 0f ? "\n当前攻击力加成：+" + Math.round( attackBonus ) : "");
	}

	@Override
	public String toString(){
		return "血怒";
	}

	private static final String HITS_IDS  = "hits_ids";
	private static final String HITS_VALS = "hits_vals";
	private static final String BONUS     = "attack_bonus";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		int n = hits.size();
		int[] ids = new int[n];
		int[] vals = new int[n];
		int i = 0;
		for (Map.Entry<Integer,Integer> e : hits.entrySet()){
			ids[i] = e.getKey();
			vals[i] = e.getValue();
			i++;
		}
		bundle.put( HITS_IDS, ids );
		bundle.put( HITS_VALS, vals );
		bundle.put( BONUS, attackBonus );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		hits.clear();
		int[] ids = bundle.getIntArray( HITS_IDS );
		int[] vals = bundle.getIntArray( HITS_VALS );
		if (ids != null && vals != null && ids.length == vals.length){
			for (int i = 0; i < ids.length; i++){
				hits.put( ids[i], vals[i] );
			}
		}
		attackBonus = bundle.getFloat( BONUS );
	}
}
