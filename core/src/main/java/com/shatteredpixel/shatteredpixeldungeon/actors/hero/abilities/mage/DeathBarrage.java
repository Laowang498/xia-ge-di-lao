/*
 * 虾哥地牢 · 法师（恶魔法师）护甲主动技【死亡弹幕】。
 *
 * 选取一名可见敌人：清空全部法杖充能，并在 100 回合内无法获得充能；
 * 下回合开始时朝目标倾泻魔弹（基础 20 发，每发 2~4 魔法伤害，受 20% 法术增幅，
 * 可触发法术暴击但暴击倍率固定 1.3）。
 *
 * T4 天赋：魔弹增幅 / 蓄爆 / 奥数护盾。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.mage;

import com.shatteredpixel.shatteredpixeldungeon.effects.LegendArmorSound;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class DeathBarrage extends ArmorAbility {

	{
		baseChargeUse = 100f;
	}

	@Override
	public String targetingPrompt(){
		return Messages.get( this, "prompt" );
	}

	@Override
	public int targetedPos( Char user, int dst ){
		return dst;
	}

	@Override
	protected void activate( Armor armor, Hero hero, Integer target ){
		if (target == null) return;

		if (!Dungeon.level.insideMap( target ) || !Dungeon.level.heroFOV[target]){
			GLog.w( Messages.get( this, "no_target" ) );
			return;
		}

		Char foe = Actor.findChar( target );
		if (foe == null || foe == hero || !foe.isAlive() || foe.alignment != Char.Alignment.ENEMY){
			GLog.w( Messages.get( this, "no_target" ) );
			return;
		}

		armor.charge -= chargeUse( hero );
		Item.updateQuickslot();

		//凝聚所有法杖的力量：清空全部法杖充能
		EvilMageFuncs.clearAllWandCharges( hero );

		//100 回合内无法获得充能（显式回合计数；重复施放只重置不叠加，到点强制解除）
		EvilMageFuncs.applyChargeDisabled( hero, EvilMageFuncs.CHARGE_DISABLE_TURNS );

		int ampPts = hero.pointsInTalent( Talent.EM_BARRAGE_AMP );
		int orbPts = hero.pointsInTalent( Talent.EM_ORB_DETONATE );
		int shots = 20 + EvilMageFuncs.barrageBonusShots( ampPts );

		Buff.append( hero, EvilMageFuncs.DeathBarrageBuff.class ).setup( foe, shots, ampPts, orbPts );

		hero.sprite.zap( foe.pos );
		LegendArmorSound.play(hero, "m4_chant");
		GLog.p( "死亡弹幕：法杖充能已凝聚，下回合倾泻 " + shots + " 发魔弹！" );

		hero.spendAndNext( Actor.TICK );
	}

	@Override
	public String desc(){
		//面板同步：按当前法杖㊺法伤词条 + 30% 法术增幅实时计算每发区间
		int[] range = EvilMageFuncs.barrageDamageRange( Dungeon.hero );
		return Messages.get( this, "desc" )
				+ "\n\n当前每发伤害：" + range[0] + "~" + range[1]
				+ "\n\n" + Messages.get( this, "cost", (int)baseChargeUse );
	}

	@Override
	public int icon(){
		//图标暂用空间信标占位，待专属图标审核后替换
		return HeroIcon.WARP_BEACON;
	}

	@Override
	public Talent[] talents(){
		return new Talent[]{
				Talent.EM_BARRAGE_AMP,
				Talent.EM_ORB_DETONATE,
				Talent.EM_ARCANE_SHIELD,
				Talent.HEROIC_ENERGY
		};
	}
}
