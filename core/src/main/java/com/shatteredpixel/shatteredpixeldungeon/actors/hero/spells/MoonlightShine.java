/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 强化石·牧师方向B【月影教派】· 月光照耀（替换神圣感知）。
 *
 * 玩家设定（2026-10-15）：
 *   +1：可主动释放，10 回合内视野扩大 200%，并减少所有敌人 10% 伤害；之后自身失明 10 回合；冷却 400 回合。
 *   +2：同上，敌人伤害 -15%，冷却 350 回合。
 *
 * 实现：牧师法典（HolyTome）中的主动法术；仅在「方向2 + 已点神圣感知」时出现在法术列表。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells;

import com.shatteredpixel.shatteredpixeldungeon.effects.RibbonClericFx;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.cleric.ClericStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HolyTome;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;

public class MoonlightShine extends ClericSpell {

	public static final MoonlightShine INSTANCE = new MoonlightShine();

	@Override
	public int icon(){
		//与神圣感知同一天赋槽，复用其图标帧（不新增美术）
		return HeroIcon.DIVINE_SENSE;
	}

	@Override
	public float chargeUse( Hero hero ){
		return 2;
	}

	@Override
	public boolean canCast( Hero hero ){
		return super.canCast( hero )
				&& hero.hasTalent( Talent.DIVINE_SENSE )
				&& StoneDirectionFuncs.isClericMoonSect( hero )
				&& hero.buff( ClericStoneFuncs.MoonlightShineCooldown.class ) == null;
	}

	@Override
	public void onCast( HolyTome tome, Hero hero ){
		//状态 + 全图揭示快照 + 给所有敌人挂「月光·削弱」（玩家口径：全图视野 + 敌人身上可见的伤害削弱 BUFF）
		ClericStoneFuncs.onCastMoonlight( hero );
		Buff.affect( hero, ClericStoneFuncs.MoonlightShineCooldown.class,
				ClericStoneFuncs.moonlightCooldown( hero ) );

		Dungeon.observe();
		GameScene.updateFog();

		Sample.INSTANCE.play( Assets.Sounds.READ );
		SpellSprite.show( hero, SpellSprite.VISION );
		hero.sprite.operate( hero.pos );
		RibbonClericFx.cast(hero, RibbonClericFx.Clip.MOON, hero);
		GLog.p( Messages.get( MoonlightShine.class, "cast" ) );
		hero.next();

		onSpellCast( tome, hero );
	}

	@Override
	public String desc(){
		Hero hero = Dungeon.hero;
		int pts = hero != null ? hero.pointsInTalent( Talent.DIVINE_SENSE ) : 1;
		if (pts < 1) pts = 1;
		int reduce = pts >= 2 ? 15 : 10;
		int cd = pts >= 2 ? 350 : 400;
		return Messages.get( this, "desc", reduce, cd )
				+ "\n\n" + Messages.get( this, "charge_cost", (int) chargeUse( hero ) );
	}
}
