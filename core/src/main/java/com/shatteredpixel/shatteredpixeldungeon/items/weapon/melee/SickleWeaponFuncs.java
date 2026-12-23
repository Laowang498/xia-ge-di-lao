/*
 * 六把镰刀/弯刀（2026-11-03）公共结算：
 * - 「撕肉」（锯齿强盗弯刀）：命中后按实际伤害的 30% 施加 6 回合流血，可叠加
 * - 「收集者」（多齿/暗影/钻石镰刀）：命中后敌人 HP 低于阈值（BOSS 1%，其余 5%）→ 999 真实伤害处决并掉金币
 * - 「灵魂收割」（单手/多齿镰刀）：击杀非幽灵单位 +1 灵魂
 * - 「劫掠」（强盗掠刀/锯齿强盗弯刀）：击杀可掉落单位时按绝对概率额外掉落
 *
 * 调用点：Char.attack 伤害结算后（Weapon.proc 早于 enemy.damage，收集者必须在这里判定）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SpectralNecromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Ghost;
import com.shatteredpixel.shatteredpixeldungeon.effects.GravityBurstFx;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public final class SickleWeaponFuncs {

	private SickleWeaponFuncs(){
		//工具类
	}

	public static void onAttackSettled( Hero hero, Char enemy, int hpLost ){
		if (hero == null || enemy == null || hero.belongings == null) return;
		KindOfWeapon wep = hero.belongings.attackingWeapon();
		if (wep == null) return;

		if (hpLost > 0){
			//撕肉：总量 = 本次实际伤害 30%，6 回合内结算，可叠加
			if (wep instanceof SawtoothBanditScimitar){
				Buff.affect( enemy, SawtoothBleed.class ).add( hpLost * 0.30f, 6 );
			}
			//收集者
			if (wep instanceof SoulSickle){
				SoulSickle sickle = (SoulSickle) wep;
				if (sickle.hasCollector()){
					tryCollector( hero, enemy, sickle.collectorGoldMin(), sickle.collectorGoldMax() );
				}
			}
		}

		if (!enemy.isAlive()){
			//灵魂收割：非幽灵单位 +1 灵魂（任务鬼魂/幽灵/哀怨之灵/幽灵necromancer 除外）
			if (wep instanceof SoulSickle && !isGhost(enemy)){
				((SoulSickle) wep).addSoul(1);
			}
			//劫掠：绝对概率额外掉落（仅可掉落单位）
			if (wep instanceof BanditBlade){
				tryPlunder( hero, enemy, ((BanditBlade) wep).plunderChance() );
			}
		}
	}

	private static boolean isGhost( Char ch ){
		return ch instanceof Wraith
				|| ch instanceof Ghost
				|| ch instanceof SpectralNecromancer;
	}

	private static void tryCollector( Hero hero, Char enemy, int goldMin, int goldMax ){
		if (goldMin < 0 || goldMax < goldMin) return;
		if (!enemy.isAlive() || enemy.HP <= 0) return;

		float threshold = Char.hasProp(enemy, Char.Property.BOSS) ? 0.01f : 0.05f;
		if (enemy.HP >= enemy.HT * threshold) return;

		if (enemy.sprite != null && enemy.sprite.parent != null){
			enemy.sprite.parent.add( new GravityBurstFx( enemy.sprite.center() ) );
		}
		Sample.INSTANCE.play( Assets.Sounds.BLAST );
		GLog.p( Messages.get( SickleWeaponFuncs.class, "executed", enemy.name() ) );

		enemy.trueDamageFloat = true;
		try {
			enemy.damage( 999, hero );   //damage 签名为 int：999f 是类型笔误（2026-11-03 时钟特效任务顺手修复，逻辑不变）
		} finally {
			enemy.trueDamageFloat = false;
		}

		if (!enemy.isAlive()){
			Dungeon.level.drop( new Gold( Random.IntRange( goldMin, goldMax ) ), enemy.pos ).sprite.drop();
		}
	}

	/** 劫掠：击杀可掉落单位时按绝对概率额外掉落一件随机物品。 */
	private static void tryPlunder( Hero hero, Char victim, float chance ){
		if (chance <= 0f || Dungeon.level == null) return;
		if (!(victim instanceof Mob) || victim.alignment != Char.Alignment.ENEMY) return;
		if (Random.Float() >= chance) return;

		Item loot = Generator.random();
		if (loot != null){
			Dungeon.level.drop( loot, victim.pos ).sprite.drop();
		}
	}

	/** 撕肉流血：6 回合内结算剩余总量，重复命中叠加并刷新回合数。 */
	public static class SawtoothBleed extends Buff {

		{
			type = buffType.NEGATIVE;
			announced = true;
		}

		private float remaining;
		private int turnsLeft;

		public void add( float amount, int turns ){
			if (amount <= 0f) return;
			remaining += amount;
			turnsLeft = Math.max( turnsLeft, turns );
		}

		@Override
		public boolean act(){
			if (target.isAlive() && remaining > 0f && turnsLeft > 0){
				int dmg = Math.max( 1, Math.round( remaining / turnsLeft ) );
				target.damage( dmg, this );
				remaining -= dmg;
				turnsLeft--;
			}
			if (!target.isAlive() || remaining <= 0.5f || turnsLeft <= 0){
				detach();
			} else {
				spend( TICK );
			}
			return true;
		}

		@Override
		public int icon(){
			return BuffIndicator.BLEEDING;
		}

		@Override
		public String iconTextDisplay(){
			return Integer.toString( Math.round( remaining ) );
		}

		private static final String REMAINING = "remaining";
		private static final String TURNS_LEFT = "turns_left";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( REMAINING, remaining );
			bundle.put( TURNS_LEFT, turnsLeft );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			remaining = bundle.getFloat( REMAINING );
			turnsLeft = bundle.getInt( TURNS_LEFT );
		}
	}
}
