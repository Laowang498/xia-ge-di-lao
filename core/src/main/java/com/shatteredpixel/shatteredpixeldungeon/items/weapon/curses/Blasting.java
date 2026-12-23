/*
 * 虾哥地牢：爆破 —— 投掷物专属诅咒。
 *
 * 投掷物命中时有 35% 概率爆炸：目标承受 125% 伤害，
 * 目标周围 1 格内的其他敌人受到 50% 伤害（真实伤害，不触发暴击/其他附魔链）。
 * 投掷物另有 15% 概率在命中后直接消失（不回收、不卡肉、不落地，在 MissileWeapon.rangedHit 中结算）。
 * （概率数值不在物品描述中显示，仅存在于代码注释：35% / 15% 为独立判定，可同时发生）
 * 精灵弓：箭命中同样可引爆（箭经 hasEnchant 自动共享弓本体的该诅咒，proc 经 SpiritBow.proc 转发）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

public class Blasting extends Weapon.Enchantment {

	private static final ItemSprite.Glowing ORANGE = new ItemSprite.Glowing( 0xFF8822 );

	@Override
	public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
		//仅投掷物系武器生效（防御：该附魔经 isThrownWeapon 过滤，一般不会绑到近战武器）
		if (!(weapon instanceof MissileWeapon) && !(weapon instanceof SpiritBow)){
			return damage;
		}
		if (attacker == null || defender == null || attacker == defender){
			return damage;
		}
		if (!defender.isAlive()){
			return damage;
		}

		//35% 概率爆炸（受附魔概率增幅影响）
		if (Random.Float() >= 0.35f * procChanceMultiplier( attacker )){
			return damage;
		}

		//爆炸特效与音效
		CellEmitter.center( defender.pos ).burst( BlastParticle.FACTORY, 12 );
		CellEmitter.center( defender.pos ).burst( SmokeParticle.FACTORY, 6 );
		Sample.INSTANCE.play( Assets.Sounds.BLAST );
		GLog.w( Messages.get( Blasting.class, "blast" ) );

		//目标周围 1 格内的其他敌人受到 50% 真实伤害（伤害源为投掷者，计入击杀统计）
		int splash = Math.max( 1, Math.round( damage * 0.5f ) );
		for (Char ch : Actor.chars()){
			if (ch == defender || ch == attacker || !ch.isAlive()){
				continue;
			}
			if (ch.alignment != Char.Alignment.ENEMY){
				continue;
			}
			if (!Dungeon.level.adjacent( defender.pos, ch.pos )){
				continue;
			}
			ch.damage( splash, attacker );
		}

		//目标承受 125% 伤害
		return Math.round( damage * 1.25f );
	}

	@Override
	public boolean curse() {
		return true;
	}

	@Override
	public boolean thrownOnly() {
		return true;
	}

	@Override
	public ItemSprite.Glowing glowing() {
		return ORANGE;
	}
}
