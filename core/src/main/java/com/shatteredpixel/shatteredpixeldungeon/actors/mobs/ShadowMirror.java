/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 强化石·盗贼刺客【完美克隆】方向版镜像：暗影斩效果结束时，按命中斩击次数生成的
 * 可指挥镜像（DirectableAlly 体系，属战斗型召唤物 ⇒ 自动受「召唤物增幅/召唤物戒指」）。
 * 属性在生成时按英雄快照换算：生命=英雄最大生命×N%（+4 额外获得斩击伤害值的基础生命），
 * 攻击=英雄攻击面板×N%；持续 N 回合后消散。
 * 序列化：全字段入档，读档后寿命/属性还原；到期/死亡自然清理，不影响刷新逻辑。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.AttackPower;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MobSprite;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class ShadowMirror extends DirectableAlly {

	{
		spriteClass = ShadowMirrorSprite.class;

		immunities.add( AllyBuff.class );
		properties.add( Property.INORGANIC );
	}

	public int lifetime = 5;
	public int dmgMin = 1;
	public int dmgMax = 2;

	public ShadowMirror(){
		super();
	}

	/** 生成时按英雄快照换算属性（参照 RogueStoneFuncs.spawnMirrors 的口径） */
	public void setupStats( Hero hero, float hpPct, float atkPct, int turns, int bonusHp ){
		HT = Math.max( 1, Math.round( hero.HT * hpPct ) + bonusHp );
		HP = HT;
		int[] r = null;
		if (hero.belongings != null && hero.belongings.weapon() != null){
			r = AttackPower.range( (com.shatteredpixel.shatteredpixeldungeon.items.Item) hero.belongings.weapon(),
					hero, AttackPower.Scope.MELEE );
		}
		if (r != null){
			dmgMin = Math.max( 1, Math.round( r[0] * atkPct ) );
			dmgMax = Math.max( dmgMin, Math.round( r[1] * atkPct ) );
		} else {
			//空手：1~5 按点数同比例缩放
			dmgMin = 1;
			dmgMax = Math.max( 1, Math.round( 5 * atkPct ) );
		}
		lifetime = turns;
		defenseSkill = hero.lvl + 4;    //与英雄基础防御技能一致（参照 ShadowAlly）
	}

	@Override
	protected boolean act() {
		lifetime--;
		if (lifetime <= 0){
			expire();
			return true;
		}
		return super.act();
	}

	/** 到期消散：白烟散去后消失（不参与击杀统计） */
	private void expire(){
		if (sprite != null && sprite.parent != null){
			sprite.emitter().burst( SmokeParticle.FACTORY, 8 );
		}
		die( null );
	}

	@Override
	public int attackSkill( Char target ) {
		return defenseSkill + 5;    //与英雄基础攻击技能一致（参照 ShadowAlly）
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( dmgMin, dmgMax );
	}

	private static final String LIFETIME = "lifetime";
	private static final String DMG_MIN  = "dmg_min";
	private static final String DMG_MAX  = "dmg_max";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( LIFETIME, lifetime );
		bundle.put( DMG_MIN, dmgMin );
		bundle.put( DMG_MAX, dmgMax );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		lifetime = bundle.getInt( LIFETIME );
		dmgMin = bundle.getInt( DMG_MIN );
		dmgMax = bundle.getInt( DMG_MAX );
		if (dmgMin < 1) dmgMin = 1;
		if (dmgMax < dmgMin) dmgMax = dmgMin;
		if (lifetime < 1) lifetime = 1;
	}

	//======================================================================
	// 镜像精灵：shadow_clone.png 单帧（紫黑剪影+发光品红眼），无烟雾
	//======================================================================

	public static class ShadowMirrorSprite extends MobSprite {

		public ShadowMirrorSprite(){
			super();
			texture( com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.SHADOW_CLONE );

			TextureFilm film = new TextureFilm( texture, 12, 15 );

			idle = new Animation( 1, true );
			idle.frames( film, 0 );

			run = new Animation( 10, true );
			run.frames( film, 0 );

			attack = new Animation( 15, false );
			attack.frames( film, 0 );

			die = new Animation( 15, false );
			die.frames( film, 0 );

			idle();
			resetColor();
		}

		@Override
		public void resetColor() {
			super.resetColor();
			alpha( 0.9f );
			brightness( 0.0f );
		}

		@Override
		public void link( Char ch ) {
			super.link( ch );
			renderShadow = false;
		}
	}

	/** 召唤出场烟雾（与 ShadowAlly.appear 同款观感） */
	public static void appear( ShadowMirror mirror, int pos ){
		mirror.sprite.interruptMotion();
		if (com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.heroFOV[ pos ]){
			mirror.sprite.emitter().burst( SmokeParticle.FACTORY, 10 );
			com.watabou.noosa.audio.Sample.INSTANCE.play( com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.PUFF );
		}
		mirror.sprite.place( pos );
		com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.occupyCell( mirror );
		Item.updateQuickslot();
	}
}
