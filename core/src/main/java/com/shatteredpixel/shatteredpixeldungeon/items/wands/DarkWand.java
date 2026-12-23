/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 黑暗魔杖（DarkWand）：黑暗权杖内部承载的专属魔杖
 * - 普通弹：黑暗粒子飞弹，命中造成 2~8 点基础魔法伤害（7级前每级下限+1、上限+2；
 *   7级后下限仍+1、上限放缓为每级+1）
 * - 灌注激光：被黑暗权杖"灌注"（消耗1个灵魂碎片）后，下一次发射为黑暗激光，
 *   穿透路径上所有单位，造成魔法伤害并施加 5~10 层诅咒持续12回合（每级下限+1、上限+2）；
 *   激光伤害 10级前每级下限+1、上限+3；10级后每级下限+2、上限+5
 * - 初始充能3次（黑暗权杖基础充能上限，每次升级+1）
 */

package com.shatteredpixel.shatteredpixeldungeon.items.wands;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Curse;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class DarkWand extends DamageWand {

	private boolean laserCharged = false;

	{
		image = ItemSpriteSheet.WAND_MAGIC_MISSILE;
	}

	//普通弹：0级2~8，7级前每级下限+1、上限+2；7级后下限仍+1、上限放缓为每级+1
	public int min(int lvl){
		return 2 + lvl;
	}

	public int max(int lvl){
		return (lvl <= 7) ? 8 + 2*lvl : 22 + (lvl - 7);
	}

	//灌注激光伤害：0级2~8，10级前每级下限+1、上限+3；10级后每级下限+2、上限+5
	public static int laserMin(int lvl){
		return (lvl <= 10) ? 2 + lvl : 12 + 2*(lvl - 10);
	}

	public static int laserMax(int lvl){
		return (lvl <= 10) ? 8 + 3*lvl : 38 + 5*(lvl - 10);
	}

	//灌注激光的诅咒层数：0级5~10，每级下限+1、上限+2（随黑暗权杖等级成长）
	public static int curseMin(int lvl){
		return 5 + lvl;
	}

	public static int curseMax(int lvl){
		return 10 + 2*lvl;
	}

	//黑暗权杖的基础充能上限为3（每次升级+1，权杖侧封顶8）
	@Override
	public int initialCharges(){
		return 3;
	}

	@Override
	public String statsDesc(){
		int lvl = level();
		//未鉴定：只给 0 级基础数值，不泄露等级/词条（与其余 DamageWand 口径一致）
		if (!isIdentified()){
			return Messages.get(this, "stats_desc", min(0), max(0),
					laserMin(0), laserMax(0), curseMin(0), curseMax(0));
		}
		//词条挑战·装备描述统一化（T4）：鉴定后显示「实际伤害」——含㊺法伤与法术增幅，
		//与 DamageWand.damageRoll / Char.damage 的魔法结算同源（此前本杖直接印 min()/max()，
		//词条加了数值面板却不变，看起来就像「法伤词条在黑暗权杖不生效」）。
		int aMin = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.magicDamageMin(this);
		int aMax = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.magicDamageMax(this);
		float mult = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.magicMultiplier();

		//恶魔法师被动 / 邪恶碎片加成（与 DamageWand.damageRoll 同源）
		int evilMin = 0;
		int evilMax = 0;
		if (com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero != null
				&& com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero.subClass
						== com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.EVIL_MAGE){
			evilMin = com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs
					.wandMinBonus( com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero );
			evilMax = com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs
					.wandMaxBonus( com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero );
		}

		int bMin = Math.max(0, Math.round((min() + evilMin + aMin) * mult));
		int bMax = Math.max(0, Math.round((max() + evilMax + aMax) * mult));
		if (bMax < bMin) bMax = bMin;

		int lMin = Math.max(0, Math.round((laserMin(buffedLvl()) + evilMin + aMin) * mult));
		int lMax = Math.max(0, Math.round((laserMax(buffedLvl()) + evilMax + aMax) * mult));
		if (lMax < lMin) lMax = lMin;

		return Messages.get(this, "stats_desc", bMin, bMax, lMin, lMax,
				curseMin(lvl), curseMax(lvl));
	}

	//灌注：下次发射为穿透激光
	public void chargeLaser(){
		laserCharged = true;
	}

	public boolean isLaserCharged(){
		return laserCharged;
	}

	@Override
	public int collisionProperties(int target){
		if (laserCharged) return Ballistica.WONT_STOP;
		return super.collisionProperties(target);
	}

	@Override
	public void onZap(Ballistica bolt) {

		if (laserCharged){
			laserCharged = false;
			updateQuickslot();

			//黑暗激光：穿透并诅咒路径上所有单位
			int maxDistance = Math.min(bolt.dist, distance());
			ArrayList<Char> chars = new ArrayList<>();

			for (int c : bolt.subPath(1, maxDistance)) {
				Char ch = Actor.findChar(c);
				if (ch != null){
					if (ch instanceof Mob && ((Mob) ch).state == ((Mob) ch).PASSIVE
							&& !(Dungeon.level.mapped[c] || Dungeon.level.visited[c])){
						//avoid harming undiscovered passive chars
					} else {
						chars.add(ch);
					}
				}
				CellEmitter.center(c).burst(ShadowParticle.CURSE, 1);
			}

			int lvl = buffedLvl() + (chars.size()-1);
			for (Char ch : chars){
				wandProc(ch, chargesPerCast());
					//凋零（维嘉）：敌人负面效果越多伤害越高
					int laserDmg = NecromancerTalentFuncs.onVikjaWitherAttack(Dungeon.hero, ch, damageRoll(lvl, laserMin(lvl), laserMax(lvl)));
					ch.damage( laserDmg, this );
					//传奇天赋：黑暗收割追加伤害判定（目标低于半血时）
					LegendTalentFuncs.onHeroAlignedDarkHarvest( Dungeon.hero, ch );
					//英雄阵营击杀统一记账已移入 Mob.die()
					ch.sprite.centerEmitter().burst( ShadowParticle.CURSE, Random.IntRange(3, 6) );
					ch.sprite.flash();
					//施加5~10层诅咒（0级，每级下限+1、上限+2），持续12回合（诅咒层数按权杖等级，不受穿透目标数加成）
					Curse c = Buff.affect(ch, Curse.class);
					c.curse(Random.IntRange(curseMin(level()), curseMax(level())), 12f);
					//恶性传播+2/+3：施加诅咒时触发诅咒爆发
					NecromancerTalentFuncs.onHeroAppliedCurse(ch);
			}

		} else {

			//普通黑暗飞弹
			Char ch = Actor.findChar( bolt.collisionPos );
			if (ch != null) {
				//黑暗之盾（维嘉）：黑暗权杖可选取友军，命中时为其提供伤害值护盾
				if (ch.isAlive() && ch.alignment == Char.Alignment.ALLY
						&& Dungeon.hero != null){
					NecromancerTalentFuncs.onAllyStaffZap(Dungeon.hero, ch, damageRoll());
					return;
				}

				wandProc(ch, chargesPerCast());
					//凋零（维嘉）：敌人负面效果越多伤害越高
					int boltDmg = NecromancerTalentFuncs.onVikjaWitherAttack(Dungeon.hero, ch, damageRoll());
					ch.damage( boltDmg, this );
					Sample.INSTANCE.play( Assets.Sounds.HIT_MAGIC, 1, Random.Float(0.87f,1.15f) );
					ch.sprite.centerEmitter().burst( ShadowParticle.CURSE, Random.IntRange(3, 6) );
					//天赋：查理的低语 + 恐惧交战判定（诅咒天赋已改由 Wand.wandProc 统一对所有法杖触发）
					NecromancerTalentFuncs.onWandHit( Dungeon.hero, ch );
					//传奇天赋：黑暗收割追加伤害判定（目标低于半血时）
					LegendTalentFuncs.onHeroAlignedDarkHarvest( Dungeon.hero, ch );
					//英雄阵营击杀统一记账已移入 Mob.die()
			} else {
				Dungeon.level.pressCell( bolt.collisionPos );
			}
		}
	}

	@Override
	public void onHit(MagesStaff staff, Char attacker, Char defender, int damage) {
		//近战命中相关天赋在 DarkStaff/NecromancerTalentFuncs 处理
	}

	@Override
	public void fx(Ballistica bolt, Callback callback) {
		if (laserCharged){
			int cell = bolt.path.get(Math.min(bolt.dist, distance()));
			curUser.sprite.parent.add(new Beam.DeathRay(curUser.sprite.center(), DungeonTilemap.raisedTileCenterToWorld( cell )));
			Sample.INSTANCE.play( Assets.Sounds.RAY );
			callback.call();
		} else {
			MagicMissile.boltFromChar( curUser.sprite.parent,
					MagicMissile.SHADOW,
					curUser.sprite,
					bolt.collisionPos,
					callback);
			Sample.INSTANCE.play( Assets.Sounds.ZAP );
		}
	}

	@Override
	public void staffFx(MagesStaff.StaffParticle particle){
		particle.color(0x2A0A35);
		particle.am = 0.6f;
		particle.setLifespan( 1f );
		particle.speed.polar( Random.Float(com.watabou.utils.PointF.PI2), 2f );
		particle.setSize( 0.5f, 3f );
		particle.radiateXY( 0.5f );
	}

	private int distance() {
		return buffedLvl()*2 + 6;
	}

	private static final String LASER_CHARGED = "laser_charged";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(LASER_CHARGED, laserCharged);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		laserCharged = bundle.getBoolean(LASER_CHARGED);
	}
}