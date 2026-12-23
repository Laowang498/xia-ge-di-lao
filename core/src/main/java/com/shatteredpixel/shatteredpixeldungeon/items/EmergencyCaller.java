/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 紧急救援呼救器：营地商人高价商品（2000 金币）。
 * 描述文本只写风味（不显示实际效果），实际效果按序：
 *   1. 恢复全部生命；
 *   2. 获得 200 点衰竭护盾（持续 4 回合，之后每回合衰减 2 点）；
 *   3. 向 8 范围内视野可见的敌方非BOSS单位各发射一道闪电并造成 99 点魔法伤害；
 *   4. 在周围 2 范围空格生成 4 瓶治疗药水。
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EmergencyShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.BArray;
import com.watabou.utils.PathFinder;

import java.util.ArrayList;

public class EmergencyCaller extends Item {

	{
		image = ItemSpriteSheet.EMERGENCY_CALLER;

		stackable = true;

		defaultAction = AC_USE;

		bones = false;
	}

	private static final String AC_USE = "USE";

	/** 护盾值 / 满值持续回合 / 衰减步长（用户设定） */
	private static final int SHIELD_VALUE   = 200;
	private static final float SHIELD_TURNS = 4f;
	private static final int SHIELD_DECAY   = 2;
	/** 闪电作用半径与魔法伤害（用户设定） */
	private static final int BLAST_RANGE    = 8;
	private static final int BLAST_DAMAGE   = 99;
	/** 生成的治疗药水数量（用户设定） */
	private static final int POTIONS       = 4;

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_USE);
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {

		super.execute(hero, action);

		if (action.equals(AC_USE)) {

			curUser = hero;

			//1) 恢复全部生命
			hero.HP = hero.HT;

			//2) 巨额衰竭护盾：200 点，持续 4 回合，之后每回合衰减 2 点
			EmergencyShield shield = Buff.affect(hero, EmergencyShield.class);
			shield.setEmergencyShield( SHIELD_VALUE, SHIELD_TURNS, SHIELD_DECAY );

			//3) 8 范围内视野可见的敌方非BOSS单位：闪电 + 99 点魔法伤害
			//目标先一次性收集，避免逐个结算时（击杀死单位）集合变化
			ArrayList<Mob> targets = new ArrayList<>();
			for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )){
				if (m == null || !m.isAlive() || m.alignment != Char.Alignment.ENEMY){
					continue;
				}
				if (Char.hasProp( m, Char.Property.BOSS ) || Char.hasProp( m, Char.Property.MINIBOSS )){
					continue;
				}
				if (!Dungeon.level.heroFOV[m.pos]){
					continue;
				}
				if (Dungeon.level.distance( hero.pos, m.pos ) > BLAST_RANGE){
					continue;
				}
				targets.add( m );
			}
			for (Mob m : targets){
				if (m.sprite != null && hero.sprite != null && hero.sprite.parent != null){
					hero.sprite.parent.addToFront( new Lightning( hero.pos, m.pos, null ) );
				}
				m.damage( BLAST_DAMAGE, LegendTalentFuncs.LegendMagic.class );
			}
			if (!targets.isEmpty()){
				Sample.INSTANCE.play( Assets.Sounds.LIGHTNING );
			}

			//4) 周围 2 范围空格生成 4 瓶治疗药水
			spawnPotions( hero );

			consumeOne( hero );
		}
	}

	/** 在英雄周围 2 范围空格生成治疗药水（空位不足时允许同格叠加） */
	private void spawnPotions( Hero hero ){
		PathFinder.buildDistanceMap( hero.pos, BArray.not( Dungeon.level.solid, null ), 2 );
		ArrayList<Integer> cells = new ArrayList<>();
		for (int i = 0; i < PathFinder.distance.length; i++){
			if (PathFinder.distance[i] < Integer.MAX_VALUE
					&& Dungeon.level.insideMap(i)
					&& Actor.findChar(i) == null
					&& !Dungeon.level.pit[i]){
				cells.add(i);
			}
		}
		if (cells.isEmpty()){
			GLog.w( Messages.get(this, "no_space") );
			return;
		}

		for (int n = 0; n < POTIONS; n++){
			int cell = cells.get( com.watabou.utils.Random.Int( cells.size() ) );
			//治疗药水按本局既定鉴定状态落地（不强制鉴定，避免泄露药水颜色识别信息）
			Dungeon.level.drop( new PotionOfHealing(), cell );
			CellEmitter.get( cell ).burst( Speck.factory( Speck.HEALING ), 3 );
		}
	}

	/** 消耗 1 件（叠放数量减一，减到 0 则从背包移除）并消耗 1 回合 */
	//注意：必须先判数量再 detach——Item.detach() 对 quantity<=0 直接返回不做事，
	//若先减到 0 再 detach 会导致物品残留背包（BUG 056 教训）
	private void consumeOne( Hero hero ){
		if (quantity() > 1){
			quantity( quantity() - 1 );
			updateQuickslot();
		} else {
			detach( hero.belongings.backpack );
		}
		hero.spendAndNext( 1f );
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public int value() {
		return 2000 * quantity;
	}
}