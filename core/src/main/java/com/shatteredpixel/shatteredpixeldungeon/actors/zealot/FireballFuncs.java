/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 狂热信徒装甲主动技「豪火球之术」全部效果实现（复用天狗锥形火焰机制）：
 * - ConeFire：3宽锥形逐回合向前扩散（撞障碍物停止），施放回合标记烟雾，下回合产生火焰
 * - FireballBlob：火焰命中 10~20(+业火) 火焰伤害并灼烧 8(+业火) 回合（对自身无效）
 * - 业火：命中火焰伤害加成 / 灼烧时长加成 / 命中火焰伤害按比例转为真实伤害
 * - 引爆：投掷命中结算灼烧（50%→100%）；技能灼烧每回合+1/+2/+3；灼烧致死半径1爆炸生成火焰
 * - 火焰护盾：施放后20回合免疫灼烧与火焰伤害；+2以上每回合对相邻8格敌人造成火焰伤害
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.zealot;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.GameMath;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.HashSet;

public final class FireballFuncs {

	//=============== 豪火球之术（T4） ===============

	//==================== 业火 ====================

	//业火：命中火焰伤害加成（+1:2~4 / +2:3~7 / +3:4~10 / +4:5~12）
	public static int karmaFireBonus( Hero hero ){
		if (hero == null || !hero.hasTalent( Talent.Z_FIRE_KARMA )) return 0;
		switch (hero.pointsInTalent( Talent.Z_FIRE_KARMA )){
			case 1: default:
				return Random.IntRange( 2, 4 );
			case 2:
				return Random.IntRange( 3, 7 );
			case 3:
				return Random.IntRange( 4, 10 );
			case 4:
				return Random.IntRange( 5, 12 );
		}
	}

	//业火：灼烧时长加成（+1:+1 / +2:+1 / +3:+2 / +4:+3）
	public static float karmaBurnBonus( Hero hero ){
		if (hero == null || !hero.hasTalent( Talent.Z_FIRE_KARMA )) return 0;
		switch (hero.pointsInTalent( Talent.Z_FIRE_KARMA )){
			case 1: default:
			case 2:
				return 1f;
			case 3:
				return 2f;
			case 4:
				return 3f;
		}
	}

	//业火：命中火焰伤害转为真实伤害的比例（+1:0% / +2:50% / +3:75% / +4:100%）
	public static float karmaTruePct( Hero hero ){
		if (hero == null || !hero.hasTalent( Talent.Z_FIRE_KARMA )) return 0;
		switch (hero.pointsInTalent( Talent.Z_FIRE_KARMA )){
			case 1: default:
				return 0f;
			case 2:
				return 0.5f;
			case 3:
				return 0.75f;
			case 4:
				return 1f;
		}
	}

	//==================== 引爆 ====================

	//引爆：投掷命中结算剩余灼烧的比例（+1~3:50% / +4:100%）
	public static float detonateSettlePct( Hero hero ){
		if (hero == null || !hero.hasTalent( Talent.Z_FIRE_DETONATE )) return 0;
		int lvl = hero.pointsInTalent( Talent.Z_FIRE_DETONATE );
		return lvl >= 4 ? 1f : 0.5f;
	}

	//引爆：技能火焰挂上的灼烧每回合额外伤害（+1:0 / +2:1 / +3:2 / +4:3）
	public static int detonateBurnBonus( Hero hero ){
		if (hero == null || !hero.hasTalent( Talent.Z_FIRE_DETONATE )) return 0;
		int lvl = hero.pointsInTalent( Talent.Z_FIRE_DETONATE );
		if (lvl <= 1) return 0;
		return lvl - 1;
	}

	//引爆：灼烧致死是否爆炸（+3/+4 生效）
	public static boolean detonateExplode( Hero hero ){
		return hero != null && hero.hasTalent( Talent.Z_FIRE_DETONATE )
				&& hero.pointsInTalent( Talent.Z_FIRE_DETONATE ) >= 3;
	}

	//引爆结算（MissileWeapon.proc 投掷命中钩子调用）：对携带灼烧的目标立即结算剩余灼烧伤害
	public static void onThrowHitDetonate( Hero hero, Char enemy ){
		if (hero == null || enemy == null || enemy == hero) return;
		float pct = detonateSettlePct( hero );
		if (pct <= 0) return;

		Burning burn = enemy.buff( Burning.class );
		if (burn == null) return;

		int total = burn.totalIncomingDMG();
		if (total <= 0) return;

		int settled = Math.round( total * pct );
		if (settled > 0){
			enemy.damage( settled, hero );
			if (Dungeon.level.heroFOV[enemy.pos]){
				enemy.sprite.emitter().burst( Speck.factory( Speck.STEAM ), 6 );
			}
		}

		//结算后灼烧保留剩余一半（+4 全额结算直接熄灭）
		float newDur = burn.left() * (1f - pct);
		Buff.detach( enemy, Burning.class );
		if (newDur > 0){
			Burning b = Buff.affect( enemy, Burning.class );
			//目标免疫/已死亡/阶段转换会拒绝附加（返回实例target为null），跳过防止NPE
			if (b != null && b.target != null){
				b.reignite( enemy, newDur );
				//技能灼烧每回合+伤害标记（若未结算死亡）
				int bonus = detonateBurnBonus( hero );
				if (bonus > 0){
					SkillBurnBoost sbb = Buff.affect( enemy, SkillBurnBoost.class );
					if (sbb != null && sbb.target != null){
						sbb.boost = bonus;
						sbb.left = newDur;
					}
				}
			}
		}
	}

	//灼烧致死爆炸（Mob.die 击杀钩子调用）：半径1范围生成火焰
	public static void onBurnDeath( Char victim ){
		if (victim == null || Dungeon.hero == null) return;
		if (!detonateExplode( Dungeon.hero )) return;

		if (Dungeon.level.heroFOV[victim.pos]){
			Sample.INSTANCE.play( Assets.Sounds.BURNING );
		}
		//以死亡单位为中心，半径1（含自身格）生成火焰
		GameScene.add( Blob.seed( victim.pos, 2, FireballBlob.class ) );
		for (int n : PathFinder.NEIGHBOURS8){
			int c = victim.pos + n;
			if (c >= 0 && c < Dungeon.level.length()){
				GameScene.add( Blob.seed( c, 2, FireballBlob.class ) );
			}
		}
	}

	//==================== 火焰护盾 ====================

	//火焰护盾：每回合对相邻8格敌人的火焰伤害上限（+2:3 / +3:5 / +4:6；+1无伤害）
	public static int shieldDamageMax( Hero hero ){
		if (hero == null || !hero.hasTalent( Talent.Z_FIRE_SHIELD )) return 0;
		switch (hero.pointsInTalent( Talent.Z_FIRE_SHIELD )){
			case 1: default:
				return 0;
			case 2:
				return 3;
			case 3:
				return 5;
			case 4:
				return 6;
		}
	}

	//施放豪火球之术时附加火焰护盾 buff（20回合）
	public static void applyShield( Hero hero ){
		FireballShieldBuff b = Buff.affect( hero, FireballShieldBuff.class );
		b.left = 20f;
		b.updateIcon();
	}

	//火焰护盾 buff：20回合免疫灼烧与火焰伤害；+2以上每回合对相邻8格敌人造成火焰伤害
	public static class FireballShieldBuff extends Buff {

		public float left = 20f;

		{
			type = buffType.POSITIVE;
			immunities.add( Burning.class );
			immunities.add( Fire.class );
			immunities.add( FireballBlob.class );
		}

		@Override
		public boolean act() {
			int max = Dungeon.hero != null ? shieldDamageMax( Dungeon.hero ) : 0;
			if (max > 0 && target == Dungeon.hero){
				for (int n : PathFinder.NEIGHBOURS8){
					int c = target.pos + n;
					if (c < 0 || c >= Dungeon.level.length()) continue;
					Char ch = Actor.findChar( c );
					if (ch != null && ch.alignment == Char.Alignment.ENEMY && ch.isAlive()){
						int dmg = Random.Int( 1, max );
						ch.damage( dmg, Dungeon.hero );
						if (Dungeon.level.heroFOV[c]){
							ch.sprite.emitter().burst( Speck.factory( Speck.STEAM ), 4 );
						}
					}
				}
			}
			spend( TICK );
			if ((left -= TICK) <= 0) detach();
			return true;
		}

		@Override
		public boolean attachTo( Char target ) {
			if (super.attachTo( target )){
				Buff.detach( target, Burning.class );
				return true;
			}
			return false;
		}

		public void updateIcon(){
			BuffIndicator.refreshHero();
		}

		@Override
		public int icon() {
			return BuffIndicator.IMMUNITY;
		}

		@Override
		public float iconFadePercent() {
			return Math.max( 0, (20f - left) / 20f );
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString( (int)Math.ceil( left ) );
		}

		@Override
		public void tintIcon( com.watabou.noosa.Image icon ) {
			icon.hardlight( 1f, 0.55f, 0.15f );
		}

		@Override
		public String toString() {
			return Messages.get( this, "name" );
		}

		@Override
		public String desc() {
			return Messages.get( this, "desc", Math.round( left ) );
		}

		private static final String LEFT = "left";
		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( LEFT, left );
		}
		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			left = bundle.getFloat( LEFT );
		}
	}

	//技能灼烧强化：仅技能火焰挂上的灼烧每回合额外伤害（灼烧消失或到期自动移除）
	public static class SkillBurnBoost extends Buff {

		public int boost = 0;
		public float left = 1f;

		@Override
		public boolean act() {
			//目标灼烧已消失则移除多余加成
			if (target == null || target.buff( Burning.class ) == null || !target.isAlive()){
				detach();
				return true;
			}
			if (boost > 0){
				target.damage( boost, Dungeon.hero );
				if (Dungeon.level.heroFOV[target.pos]){
					target.sprite.showStatus( CharSprite.NEGATIVE, Integer.toString( boost ) );
				}
			}
			spend( TICK );
			if ((left -= TICK) <= 0) detach();
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.NONE;
		}

		@Override
		public String toString() {
			return Messages.get( this, "name" );
		}

		@Override
		public String desc() {
			return Messages.get( this, "desc", boost );
		}

		private static final String BOOST = "boost";
		private static final String LEFT = "left";
		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( BOOST, boost );
			bundle.put( LEFT, left );
		}
		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			boost = bundle.getInt( BOOST );
			left = bundle.getFloat( LEFT );
		}
	}

	//==================== 锥形扩散（复用天狗锥形火焰） ====================

	/**
	 * 锥形火焰扩散 buff（挂载在施放者身上）：
	 * 每回合从当前火焰格向前/左/右 3 格扩散并播种 FireballBlob，直至撞到障碍物停止。
	 * 首回合标记烟雾（播种火焰 blobs），之后回合产生火焰伤害。
	 */
	public static class ConeFire extends Buff {

		public int direction;
		private int[] curCells;

		HashSet<Integer> toCells = new HashSet<>();

		@Override
		public boolean act() {

			toCells.clear();

			if (curCells == null){
				curCells = new int[1];
				curCells[0] = target.pos;
				spreadFromCell( curCells[0] );

			} else {
				for (Integer c : curCells) {
					if (FireballBlob.volumeAt(c, FireballBlob.class) > 0) spreadFromCell(c);
				}
			}

			for (Integer c : curCells){
				toCells.remove(c);
			}

			if (toCells.isEmpty()){
				detach();
			} else {
				curCells = new int[toCells.size()];
				int i = 0;
				for (Integer c : toCells){
					GameScene.add(Blob.seed(c, 2, FireballBlob.class));
					curCells[i] = c;
					i++;
				}
			}

			spend( TICK );
			return true;
		}

		private void spreadFromCell( int cell ){
			if (!Dungeon.level.solid[cell + PathFinder.CIRCLE8[left(direction)]]){
				toCells.add(cell + PathFinder.CIRCLE8[left(direction)]);
			}
			if (!Dungeon.level.solid[cell + PathFinder.CIRCLE8[direction]]){
				toCells.add(cell + PathFinder.CIRCLE8[direction]);
			}
			if (!Dungeon.level.solid[cell + PathFinder.CIRCLE8[right(direction)]]){
				toCells.add(cell + PathFinder.CIRCLE8[right(direction)]);
			}
		}

		private int left(int direction){
			return direction == 0 ? 7 : direction-1;
		}

		private int right(int direction){
			return direction == 7 ? 0 : direction+1;
		}

		private static final String DIRECTION = "direction";
		private static final String CUR_CELLS = "cur_cells";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put( DIRECTION, direction );
			if (curCells != null) bundle.put( CUR_CELLS, curCells );
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			direction = bundle.getInt( DIRECTION );
			if (bundle.contains( CUR_CELLS )) curCells = bundle.getIntArray( CUR_CELLS );
		}

		@Override
		public int icon() {
			return BuffIndicator.NONE;
		}

		@Override
		public String toString() {
			return Messages.get( this, "name" );
		}

		@Override
		public String desc() {
			return Messages.get( this, "desc" );
		}
	}

	/**
	 * 豪火球之术火焰 blob：与天狗 FireBlob 相同的演化逻辑，
	 * 额外对命中单位造成 10~20(+业火) 火焰伤害（按业火比例转真实伤害）并灼烧 8(+业火) 回合，
	 * 对施放者（英雄）无效。
	 */
	public static class FireballBlob extends Blob {

		{
			actPriority = BUFF_PRIO - 1;
			alwaysVisible = true;
		}

		@Override
		protected void evolve() {

			boolean observe = false;
			boolean burned = false;

			int cell;
			for (int i = area.left; i < area.right; i++){
				for (int j = area.top; j < area.bottom; j++){
					cell = i + j* Dungeon.level.width();
					off[cell] = (int)GameMath.gate(0, cur[cell] - 1, 1);

					if (off[cell] > 0) {
						volume += off[cell];
					}

					if (cur[cell] > 0 && off[cell] == 0){

						//火焰消散命中：对非施放者且无火焰免疫的单位造成伤害+灼烧
						Char ch = Actor.findChar( cell );
						Hero hero = Dungeon.hero;
						if (ch != null && ch != Dungeon.hero && !ch.isImmune(Fire.class) && hero != null) {
								int total = Random.IntRange( 10, 20 ) + karmaFireBonus( hero );
								float truePct = karmaTruePct( hero );
								int truePart = Math.round( total * truePct );
								int firePart = total - truePart;
								if (firePart > 0){
									if (Dungeon.level.heroFOV[cell]){
										ch.sprite.emitter().burst( FlameParticle.FACTORY, 8 );
									}
									ch.damage( firePart, hero );
								}
								if (truePart > 0){
									ch.trueDamageFloat = true;
									ch.damage( truePart, hero );
									ch.trueDamageFloat = false;
								}
							}
							//灼烧 8(+业火) 回合（命中即挂，含无业火时的基础灼烧）
						if (ch != null && ch != Dungeon.hero && hero != null && !ch.isImmune(Fire.class)){
							Burning burn = Buff.affect( ch, Burning.class );
							//目标免疫灼烧(如元素类)/已死亡/阶段转换会拒绝附加，跳过防止后续访问失效实例
							if (burn != null && burn.target != null){
								burn.reignite( ch, 8f + karmaBurnBonus( hero ) );
								//引爆：技能灼烧每回合+伤害标记
								int detBonus = detonateBurnBonus( hero );
								if (detBonus > 0){
									SkillBurnBoost sbb = Buff.affect( ch, SkillBurnBoost.class );
									if (sbb != null && sbb.target != null){
										sbb.left = 8f + karmaBurnBonus( hero );
										sbb.boost = detBonus;
									}
								}
							}
						}

						Heap heap = Dungeon.level.heaps.get( cell );
						if (heap != null) {
							heap.burn();
						}

						Plant plant = Dungeon.level.plants.get( cell );
						if (plant != null){
							plant.wither();
						}

						if (Dungeon.level.flamable[cell]){
							Dungeon.level.destroy( cell );

							observe = true;
							GameScene.updateMap( cell );
						}

						burned = true;
						com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter.get(cell).start(FlameParticle.FACTORY, 0.03f, 10);
					}
				}
			}

			if (observe) {
				Dungeon.observe();
			}

			if (burned){
				Sample.INSTANCE.play(Assets.Sounds.BURNING);
			}
		}

		@Override
		public void use(BlobEmitter emitter) {
			super.use(emitter);

			emitter.pour( Speck.factory( Speck.STEAM ), 0.2f );
		}

		@Override
		public String tileDesc() {
			return Messages.get(this, "desc");
		}
	}

}