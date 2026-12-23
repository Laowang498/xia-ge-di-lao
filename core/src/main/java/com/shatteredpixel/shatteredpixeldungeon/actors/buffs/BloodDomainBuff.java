/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 血色领域：锈蚀小刀主动技的每回合结算buff。
 * - 每回合对英雄周围1格（3x3方形）内所有敌人造成 1~3+领域伤害 点物理伤害
 * - 每回合消耗10点能量；无能量时改为扣除5%最大生命（至少3）
 * - 血量不足时自动终止（detach）
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RustedDagger;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
public class BloodDomainBuff extends Buff {

	@Override
	public boolean act() {
		if (!(target instanceof Hero)) {
			detach();
			return true;
		}
		Hero hero = (Hero) target;

		//锈蚀小刀丢失（背包/身上均无）则终止领域（不再要求必须装备）
		if (hero.belongings.getItem( RustedDagger.class ) == null) {
			GLog.w(Messages.get(BloodDomainBuff.class, "weapon_lost"));
			detach();
			return true;
		}
		RustedDagger dagger = hero.belongings.getItem( RustedDagger.class );

		//先耗能/扣血（宽广领域降低耗能）
		float energyCost = com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.wideDomainCost( hero );
		if (dagger.charge >= energyCost) {
			dagger.charge -= energyCost;
			Item.updateQuickslot();
		} else {
			int cost = Math.max(3, Math.round(hero.HT * 0.05f));
			if (hero.HP <= cost) {
				//血量不足，自动终止
				GLog.w(Messages.get(BloodDomainBuff.class, "no_hp"));
				detach();
				return true;
			}
			hero.HP -= cost;
			hero.sprite.showStatus(CharSprite.NEGATIVE, Integer.toString(cost));
			GLog.w(Messages.get(BloodDomainBuff.class, "life_cost", cost));
		}

		//领域伤害：基础1~3 + 锈蚀小刀升级永久累积的领域伤害加成（前3级+0~1、之后每级+1~2）
		int dmg = Random.IntRange(1, 3) + dagger.domainDamageBonus;

		//宽广领域：范围+1（敌扩大到第2格）
		int radius = com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.wideDomainActive( hero ) ? 2 : 1;

		//领域范围可视化：每回合在领域格上泛起血色粒子
		for (int n : PathFinder.NEIGHBOURS8) {
			int cell = hero.pos + n;
			if (cell >= 0 && cell < Dungeon.level.length() && !Dungeon.level.solid[cell]) {
				com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter.get(cell).burst(
						com.shatteredpixel.shatteredpixeldungeon.effects.particles.SacrificialParticle.FACTORY, 3);
			}
		}
		if (radius > 1){
			for (int dx = -2; dx <= 2; dx++){
				for (int dy = -2; dy <= 2; dy++){
					if (Math.max(Math.abs(dx), Math.abs(dy)) != 2) continue;
					int w = Dungeon.level.width();
					int nx = hero.pos % w + dx;
					int ny = hero.pos / w + dy;
					if (nx < 0 || nx >= w || ny < 0 || ny >= Dungeon.level.height()) continue;
					int c2 = ny * w + nx;
					if (!Dungeon.level.solid[c2]) {
						com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter.get(c2).burst(
								com.shatteredpixel.shatteredpixeldungeon.effects.particles.SacrificialParticle.FACTORY, 3);
					}
				}
			}
		}

		//对周围1格所有敌对单位造成物理伤害，并结算禁忌邪术
		int domainDef = com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.domainDefenseBonus( hero );
		for (int n : PathFinder.NEIGHBOURS8) {
			int cell = hero.pos + n;
			Char ch = Actor.findChar(cell);
			if (ch != null && ch.alignment == Char.Alignment.ENEMY) {
				refreshBleed( ch ); //领域内流血保底至少1回合
				ch.damage(dmg, dagger);
				if (ch.isAlive()) {
					ch.sprite.showStatus(CharSprite.NEGATIVE, Integer.toString(dmg));
				}
				//禁忌邪术：吸取敌人最大生命，增加自身临时最大生命
				com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.onDomainDamage( ch );
			} else if (ch != null && domainDef > 0 && ch != hero){
				//领域强化：范围内友军+防御（挂短效标记buff，由防御结算读取）
				Buff.affect(ch, DomainDefenseBuff.class, 1f);
				Buff.affect(ch, DomainDefenseBuff.class).bonus = domainDef;
			}
		}
		//领域强化对自身也生效
		if (domainDef > 0){
			Buff.affect(hero, DomainDefenseBuff.class, 1f);
			Buff.affect(hero, DomainDefenseBuff.class).bonus = domainDef;
		}

		//宽广领域：范围+1时对第2格敌人也造成伤害
		if (radius > 1){
			//对第2圈敌人结算（行列边界校验，防止贴边格错位/越界）
			java.util.ArrayList<Integer> ring2 = new java.util.ArrayList<>();
			int w = Dungeon.level.width();
			int h = Dungeon.level.height();
			int cx = hero.pos % w;
			int cy = hero.pos / w;
			for (int dx = -2; dx <= 2; dx++){
				for (int dy = -2; dy <= 2; dy++){
					if (Math.max(Math.abs(dx), Math.abs(dy)) == 2){
						int nx = cx + dx;
						int ny = cy + dy;
						if (nx >= 0 && nx < w && ny >= 0 && ny < h){
							ring2.add(ny * w + nx);
						}
					}
				}
			}
			for (int c2 : ring2){
				Char ch2 = Actor.findChar(c2);
				if (ch2 != null && ch2.alignment == Char.Alignment.ENEMY){
					refreshBleed( ch2 ); //领域内流血保底至少1回合
					ch2.damage(dmg, dagger);
					if (ch2.isAlive()) {
						ch2.sprite.showStatus(CharSprite.NEGATIVE, Integer.toString(dmg));
					}
					com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.onDomainDamage( ch2 );
				}
			}
		}

		spend(Actor.TICK);
		return true;
	}

	//领域内流血保底：带剩余回合的流血buff（BloodCutBuff）至少保持1回合，不因回合自然消失
	private void refreshBleed( Char ch ){
		BloodCutBuff cut = ch.buff( BloodCutBuff.class );
		if (cut != null && cut.left() < 1f){
			cut.setLeft( 1f );
		}
	}

	//领域强化防御标记（1回合内防御+bonus，由Char/defenseSkill钩子读取）
	public static class DomainDefenseBuff extends FlavourBuff {
		public int bonus = 0;

		@Override
		public int icon() {
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.ARMOR;
		}

		@Override
		public String desc() {
			return Messages.get(this, "desc", bonus);
		}
	}
}