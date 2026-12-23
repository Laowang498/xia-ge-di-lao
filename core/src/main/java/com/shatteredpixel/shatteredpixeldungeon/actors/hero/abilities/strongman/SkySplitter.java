/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 大力士装甲主动技【开天辟地】：
 * 选定4格内的一个位置，跳跃到该位置（可跃墙），然后对周围1格产生爆炸，
 * 造成自身20%最大生命值的物理伤害，充能消耗 35。
 * 专属天赋：痛击 / 英雄登场 / 震慑恐惧
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.strongman;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.effects.StrongmanSunriseFx;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
public class SkySplitter extends ArmorAbility {

	{
		baseChargeUse = 35f;
	}

	//最远跳跃距离（格）
	private static final int MAX_RANGE = 4;

	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	protected void activate(Armor armor, Hero hero, Integer target) {

		if (target == null) return;

		if (hero.rooted){
			PixelScene.shake( 1, 1f );
			GLog.w( Messages.get(this, "rooted") );
			return;
		}

		//可跃墙：不遇障碍物停止，直接以目标格为终点
		//注意：Ballistica.path 是穿过目标后延伸到地图边缘的完整路径，
		//到目标格的真实步数必须用 route.dist（目标格在路径中的索引），不能用 path.size()-1
		Ballistica route = new Ballistica(hero.pos, target, Ballistica.STOP_TARGET);

		if (route.dist > MAX_RANGE){
			GLog.w( Messages.get(this, "too_far") );
			return;
		}

		//落点处理：从目标格沿路径回退，找最近的可站立且未被占据的格子
		int idx = route.dist;
		int dest = -1;
		while (idx >= 0){
			int cell = route.path.get(idx);
			if (Dungeon.level.passable[cell] && !Dungeon.level.solid[cell]
					&& Actor.findChar(cell) == null && !Dungeon.level.pit[cell]){
				dest = cell;
				break;
			}
			idx--;
		}
		if (dest == -1 || dest == hero.pos){
			GLog.w( Messages.get(this, "no_landing") );
			return;
		}

		armor.charge -= chargeUse(hero);
		Item.updateQuickslot();

		//高清皮肤演出（非该皮肤空操作）：11 帧跃击动作，末帧停 0.2s
		if (hero.sprite instanceof com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite){
			((com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) hero.sprite).playHdLeap();
		}

		final int landing = dest;
		StrongmanSunriseFx.leap(hero, hero.pos, landing);
		hero.busy();
		hero.sprite.jump(hero.pos, landing, new Callback() {
			@Override
			public void call() {
				hero.move(landing);
				Dungeon.level.occupyCell(hero);
				Dungeon.observe();
				GameScene.updateFog();
				if (hero.sprite instanceof HeroSprite) ((HeroSprite) hero.sprite).markSunriseLanding();
				StrongmanSunriseFx.land(hero, landing);

				//痛击：落点若有敌人，额外倍率伤害并眩晕
				Char landingEnemy = Actor.findChar(hero.pos);
				if (hero.hasTalent(Talent.SM_CRUSH) && landingEnemy != null
						&& landingEnemy != hero && landingEnemy.alignment != Char.Alignment.ALLY){
					int pts = hero.pointsInTalent(Talent.SM_CRUSH);
					float mult = (pts == 1) ? 1.5f : (pts == 2 ? 1.6f : (pts == 3 ? 1.7f : 1.8f));
					int base = Math.round(hero.HT * 0.20f);
					int dmg = Math.round(base * mult);
					landingEnemy.damageFromPhysicalAttack(dmg, hero);
					landingEnemy.sprite.flash();
					Buff.prolong(landingEnemy, Paralysis.class, 1f);
				}

				//对周围1格造成自身20%最大生命值的物理伤害（范围伤害额外+X%）
				int base = Math.round(hero.HT * 0.20f);
				if (hero.hasTalent(Talent.SM_CRUSH) && hero.pointsInTalent(Talent.SM_CRUSH) >= 3){
					base = Math.round(base * (hero.pointsInTalent(Talent.SM_CRUSH) == 3 ? 1.05f : 1.10f));
				}
				for (int i : PathFinder.NEIGHBOURS8) {
					Char mob = Actor.findChar(hero.pos + i);
					if (mob != null && mob != hero && mob.alignment != Char.Alignment.ALLY){
						mob.damageFromPhysicalAttack(base, hero);
						mob.sprite.flash();
					}
				}

				WandOfBlastWave.BlastWave.blast(landing, 2);
				//落地：落石音效 + 更强的震动（用户 2026-11-01 口径）
				com.watabou.noosa.audio.Sample.INSTANCE.play(
						com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.ROCKS);
				PixelScene.shake(4, 0.8f);

				//英雄登场：自身与范围内友军获得护盾
				if (hero.hasTalent(Talent.SM_HERO_ENTRY)){
					int pts = hero.pointsInTalent(Talent.SM_HERO_ENTRY);
					int heroShield = Math.round(hero.HT * (pts == 1 ? 0.15f : (pts == 2 ? 0.18f : (pts == 3 ? 0.21f : 0.25f))));
					int heroTurns = pts == 4 ? 4 : 3;
					int allyShield = heroShield;
					int allyTurns = heroTurns + (pts == 4 ? 3 : 2);

					com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SmShieldVie heroVie =
							Buff.affect(hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SmShieldVie.class);
					heroVie.grantShield(heroShield, heroTurns);

					for (int i : PathFinder.NEIGHBOURS8) {
						Char ally = Actor.findChar(hero.pos + i);
						if (ally != null && ally != hero && ally.alignment == Char.Alignment.ALLY){
							com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SmShieldVie allyVie =
									Buff.affect(ally, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SmShieldVie.class);
							allyVie.grantShield(allyShield, allyTurns);
						}
					}
				}

				//震慑恐惧：所有索敌hero的敌人被虚弱
				if (hero.hasTalent(Talent.SM_FEAR)){
					int pts = hero.pointsInTalent(Talent.SM_FEAR);
					for (Mob mob : Dungeon.level.mobs){
						if (!mob.isAlive()) continue;
						if (mob.alignment == Char.Alignment.ENEMY && mob.isTargeting(hero)){
							Buff.affect(mob, Weakness.class, pts + 1f);
						}
					}
				}

				Invisibility.dispel();
				hero.spendAndNext(Actor.TICK);
			}
		});
	}

	@Override
	public int icon() {
		return HeroIcon.SHOCKWAVE;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.SM_CRUSH, Talent.SM_HERO_ENTRY, Talent.SM_FEAR, Talent.HEROIC_ENERGY};
	}
}