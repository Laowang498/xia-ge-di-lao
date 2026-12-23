/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 狂热信徒装甲主动技【分身】：隐身1回合 + 召唤2个分身（复制当前武器与附魔，
 * 拥有本体25%生命/75%攻击，持续40回合；天狗专精分身会使用宗门神器当前弹种）。
 * T4天赋：强化分身（血量/攻击成长）、回收（召回回血+返还充能）、协作（命中回血）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.zealot;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SmokeScreen;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SectArtifact;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.SectArtifact.ShockerAbility.ShockerBlob;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MobSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.tweeners.Tweener;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
public class ShadowDupes extends ArmorAbility {

	{
		baseChargeUse = 50f;
	}

	@Override
	public float chargeUse(Hero hero) {
		if (!getActiveClones().isEmpty()) {
			return 0;
		} else {
			return super.chargeUse(hero);
		}
	}

	@Override
	protected void activate(Armor armor, Hero hero, Integer target) {

		ArrayList<ZealotClone> clones = getActiveClones();

		//分身在场：回收（T4 回收天赋）
		if (!clones.isEmpty()){
			armor.charge -= chargeUse(hero);
			Item.updateQuickslot();

			int heal = 0;
			if (hero.hasTalent(Talent.Z_DUPES_RECALL)){
				heal = (3 + 2 * (hero.pointsInTalent(Talent.Z_DUPES_RECALL) - 1)) * clones.size();
				//返还充能（总）
				armor.charge = Math.min(100f, armor.charge + 10 * hero.pointsInTalent(Talent.Z_DUPES_RECALL));
			}
			for (ZealotClone clone : clones){
				ShadowDupes.appear(clone, clone.pos);
				clone.die(this);
			}
			if (heal > 0 && hero.HP < hero.HT){
				hero.HP = Math.min(hero.HT, hero.HP + heal);
				hero.sprite.showStatus(CharSprite.POSITIVE, "+" + heal);
			}
			GLog.i(Messages.get(this, "recall"));
		} else {
			//召唤分身
			ArrayList<Integer> spawnPoints = new ArrayList<>();
			for (int i = 0; i < PathFinder.NEIGHBOURS8.length; i++) {
				int p = hero.pos + PathFinder.NEIGHBOURS8[i];
				if (Actor.findChar(p) == null && Dungeon.level.passable[p]) {
					spawnPoints.add(p);
				}
			}

			if (spawnPoints.isEmpty()){
				GLog.w(Messages.get(this, "no_space"));
				return;
			}

			armor.charge -= chargeUse(hero);
			Item.updateQuickslot();

			int count = 0;
			for (int i = 0; i < 2 && i < spawnPoints.size(); i++){
				int idx = Random.Int(spawnPoints.size());
				int p = spawnPoints.remove(idx);
				if (Actor.findChar(p) != null) continue;
				ZealotClone clone = new ZealotClone(hero);
				clone.pos = p;
				GameScene.add(clone);
				ShadowDupes.appear(clone, p);
				Buff.affect(clone, ZealotClone.CloneLifetime.class, 40f);
				count++;
			}
			if (count == 0){
				GLog.w(Messages.get(this, "no_space"));
				return;
			}

			//隐身1回合
			Buff.prolong(hero, Invisibility.class, 1f);
			GLog.i(Messages.get(this, "summon", count));
		}

		hero.spendAndNext(Actor.TICK);
	}

	//强化分身：分身血量/攻击百分比（基础25%/75%，强化分身+1/+2/+3 → 45/50/75% × 85/100/115%）
	public static float cloneHPPct(Hero hero){
		int pts = hero.pointsInTalent(Talent.Z_DUPES_STRONG);
		switch (pts){
			case 1: return 0.45f;
			case 2: return 0.50f;
			default: return 0.75f;
		}
	}
	public static float cloneATKPct(Hero hero){
		int pts = hero.pointsInTalent(Talent.Z_DUPES_STRONG);
		switch (pts){
			case 1: return 0.85f;
			case 2: return 1.00f;
			default: return 1.15f;
		}
	}

	private static ArrayList<ZealotClone> getActiveClones(){
		ArrayList<ZealotClone> clones = new ArrayList<>();
		for (Char ch : Actor.chars()){
			if (ch instanceof ZealotClone && ch.isAlive()){
				clones.add((ZealotClone) ch);
			}
		}
		return clones;
	}

	private static void appear( Char ch, int pos ) {

		ch.sprite.interruptMotion();

		if (Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[ch.pos]){
			Sample.INSTANCE.play(Assets.Sounds.PUFF);
		}

		ch.move( pos );
		if (ch.pos == pos) ch.sprite.place( pos );

		if (Dungeon.level.heroFOV[pos] || ch == Dungeon.hero ) {
			ch.sprite.emitter().burst(SmokeParticle.FACTORY, 10);
		}
	}

	@Override
	public int icon() {
		return HeroIcon.ZEALOT_DUPES;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.Z_DUPES_STRONG, Talent.Z_DUPES_RECALL, Talent.Z_DUPES_COOP, Talent.HEROIC_ENERGY};
	}

	/**
	 * 分身：自动跟随/攻击的友方单位，复制玩家武器（含附魔/宗门神器当前弹种）。
	 */
	public static class ZealotClone extends DirectableAlly {

		{
			spriteClass = CloneSprite.class;

			immunities.add(AllyBuff.class);

			properties.add( Char.Property.INORGANIC );
		}

		public ZealotClone(){
			super();
		}

		public ZealotClone( Hero hero ){
			super();
			//本体血量/攻击百分比（强化分身成长）
			HT = HP = Math.max(1, Math.round( hero.HT * ShadowDupes.cloneHPPct( hero ) ));
			this.heroLevel = hero.lvl;
			defenseSkill = hero.lvl + 4;
		}

		private int heroLevel = 0;

		@Override
		public int attackSkill( Char target ) {
			return defenseSkill + 5;
		}

		@Override
		public int damageRoll() {
			int base = Dungeon.hero != null ? Dungeon.hero.damageRoll() : Random.IntRange(2, 7);
			return Math.max(1, Math.round( base * ShadowDupes.cloneATKPct( Dungeon.hero ) ));
		}

		@Override
		public int attackProc( Char enemy, int damage ) {
			damage = super.attackProc( enemy, damage );

			//复制玩家武器附魔/特效
			KindOfWeapon wep = Dungeon.hero.belongings.attackingWeapon();
			if (wep != null && (wep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon)){
				damage = ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon) wep).proc( this, enemy, damage );
			}

			//天狗专精：宗门神器当前弹种效果
			if (Dungeon.hero.subClass == HeroSubClass.TENGU && enemy.isAlive()){
				SectArtifact art = Dungeon.hero.belongings.getItem(SectArtifact.class);
				if (art != null){
					cloneSectMode( art.mode(), enemy );
				}
			}

			//协作：本体与分身各回复伤害的 5%/10%/15%
			if (Dungeon.hero != null && Dungeon.hero.hasTalent(Talent.Z_DUPES_COOP) && damage > 0){
				float ratio = 0.05f * Dungeon.hero.pointsInTalent(Talent.Z_DUPES_COOP);
				healBoth( Math.max(1, Math.round( damage * ratio )) );
			}

			return damage;
		}

		//宗门神器弹种简化实现（分身版）：电击/爆炸/烟雾
		private void cloneSectMode( int mode, Char enemy ){
			try {
				switch (mode){
					case SectArtifact.MODE_ELEC:
						GameScene.add( Blob.seed( enemy.pos, 60, ShockerBlob.class ) );
						if (this.sprite != null && this.sprite.parent != null){
							this.sprite.parent.add( new Lightning( pos, enemy.pos, null ) );
						}
						break;
					case SectArtifact.MODE_BLAST:
					if (this.sprite != null){
						this.sprite.emitter().burst( BlastParticle.FACTORY, 20 );
					}
						for (int n : PathFinder.NEIGHBOURS8){
							int c = enemy.pos + n;
							if (c < 0 || c >= Dungeon.level.length()) continue;
							Char near = Actor.findChar(c);
							if (near != null && near.alignment == Char.Alignment.ENEMY){
								try {
									near.damage( Random.IntRange(3, 7), this );
								} catch (Throwable t){ /*逐目标保护*/ }
							}
						}
						break;
					case SectArtifact.MODE_SMOKE:
						for (int n : PathFinder.NEIGHBOURS8){
							int c = enemy.pos + n;
							if (c < 0 || c >= Dungeon.level.length()) continue;
							GameScene.add( Blob.seed( c, 40, SmokeScreen.class ) );
							Char near = Actor.findChar(c);
							if (near != null && near.alignment == Char.Alignment.ENEMY){
								Buff.prolong( near, Blindness.class, 2f );
							}
						}
						break;
				}
			} catch (Throwable t){
				//弹种效果失败不阻断分身攻击
			}
		}

		private void healBoth( int amount ){
			if (Dungeon.hero != null && Dungeon.hero.isAlive() && Dungeon.hero.HP < Dungeon.hero.HT){
				Dungeon.hero.HP = Math.min( Dungeon.hero.HT, Dungeon.hero.HP + amount );
				Dungeon.hero.sprite.showStatus( CharSprite.POSITIVE, "+" + amount );
			}
			if (isAlive() && HP < HT){
				HP = Math.min( HT, HP + amount );
				sprite.showStatus( CharSprite.POSITIVE, "+" + amount );
			}
		}

		@Override
		public float speed() {
			float speed = super.speed();
			//返回本体时加速（2格移动）——跟随AI流畅
			if (state == WANDERING && defendingPos == -1
					&& Dungeon.level.distance(pos, Dungeon.hero.pos) > 1){
				speed *= 2;
			}
			return speed;
		}

		@Override
		protected boolean act() {
			int oldPos = pos;
			boolean result = super.act();
			if ((pos == target || oldPos == pos) && sprite.looping()){
				sprite.idle();
			}
			//分身死亡时清理
			if (!isAlive()){
				return true;
			}
			return result;
		}

		//分身寿命：40回合后消失
		public static class CloneLifetime extends FlavourBuff {
			@Override
			public void detach() {
				super.detach();
				if (target != null && target.isAlive() && target.buff(AllyBuff.class) != null){
					target.die(this);
				}
			}
		}

		private static final String HERO_LVL = "hero_lvl";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(HERO_LVL, heroLevel);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			heroLevel = bundle.getInt(HERO_LVL);
		}
	}

	//分身精灵：复用狂热信徒贴图，血色半透明
	public static class CloneSprite extends MobSprite {

		public CloneSprite() {
			super();

			texture( HeroClass.ZEALOT.spritesheet() );

			TextureFilm film = new TextureFilm( HeroSprite.tiers(), 6, 12, 15 );

			idle = new Animation( 1, true );
			idle.frames( film, 0, 0, 0, 1, 0, 0, 1, 1 );

			run = new Animation( 20, true );
			run.frames( film, 2, 3, 4, 5, 6, 7 );

			die = new Animation( 20, false );
			die.frames( film, 0 );

			attack = new Animation( 15, false );
			attack.frames( film, 13, 14, 15, 0 );

			idle();
			resetColor();
		}

		@Override
		public void onComplete(Tweener tweener) {
			super.onComplete(tweener);
		}

		@Override
		public void resetColor() {
			super.resetColor();
			alpha(0.8f);
			hardlight( 0.9f, 0.2f, 0.4f );
		}

		@Override
		public void link( Char ch ) {
			super.link( ch );
			renderShadow = false;
		}
	}
}