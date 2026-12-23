/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dorya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 强化石·女猎手「方向」运行时逻辑集合：
 *  - 方向1【精灵猎手】（DIR_A）：灵能弓→强化灵能弓；追加打击副箭；植物庇护；
 *    扩大箭雨/灵能箭/全能附魔（配合 ArrowRain 装甲技）。
 *  - 方向2【艺术家】（DIR_B）：灵能弓显示为大狙；4的艺术；死亡收割；狙击；死亡恐惧。
 *
 * 设计约束：
 *  - 不新增天赋槽，复用被改造天赋的既有点数；未使用强化石（stoneDirection==0）时全部零副作用。
 *  - 静态计数（暴击武装/攻击计数/攻速溢出）为瞬态，不入存档，读档后自然重置。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.huntress;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.AttackPower;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DirtMound;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EventMuscleGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.IceBlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.EnhancedSpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public final class HuntressStoneFuncs {

	private HuntressStoneFuncs(){
		//工具类：禁止实例化
	}

	//======================================================================
	// 方向判定
	//======================================================================

	public static boolean isElfHunter( Hero hero ){
		return hero != null && hero.heroClass == HeroClass.HUNTRESS
				&& hero.stoneDirection == StoneDirectionFuncs.DIR_A;
	}

	public static boolean isArtist( Hero hero ){
		return hero != null && hero.heroClass == HeroClass.HUNTRESS
				&& hero.stoneDirection == StoneDirectionFuncs.DIR_B;
	}

	public static boolean isHuntressDirected( Hero hero ){
		return isElfHunter( hero ) || isArtist( hero );
	}

	//======================================================================
	// 方向选定（由 SpecialStoneUse.applyDirection 调用）
	//======================================================================

	public static void onDirectionChosen( Hero hero ){
		if (hero == null || !isHuntressDirected( hero )) return;
		swapArmorAbility( hero );
		if (isElfHunter( hero )){
			replaceSpiritBow( hero );
		}
	}

	/** 两方向均把「灵魂飞刃」装甲主动技替换为「箭雨」（已选箭雨则跳过） */
	public static void swapArmorAbility( Hero hero ){
		if (hero == null || !isHuntressDirected( hero )) return;
		if (hero.armorAbility instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.SpectralBlades){
			hero.armorAbility = new com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.ArrowRain();
		}
	}

	//======================================================================
	// 方向1【精灵猎手】：灵能弓 → 强化灵能弓（保留附魔/词条/诅咒等）
	//======================================================================

	/** 优先替换装备位，其次背包位；都不存在则直接发放一把（0 级随英雄等级成长） */
	public static void replaceSpiritBow( Hero hero ){
		if (hero == null || !isElfHunter( hero )) return;

		if (hero.belongings.weapon instanceof SpiritBow
				&& !(hero.belongings.weapon instanceof EnhancedSpiritBow)){
			hero.belongings.weapon = convertBow( (SpiritBow) hero.belongings.weapon );
			Item.updateQuickslot();
			GLog.p( Messages.get( HuntressStoneFuncs.class, "bow_forged" ) );
			return;
		}

		for (Item item : hero.belongings.backpack.items.toArray( new Item[0] )){
			if (item instanceof SpiritBow && !(item instanceof EnhancedSpiritBow)){
				item.detach( hero.belongings.backpack );
				EnhancedSpiritBow nb = convertBow( (SpiritBow) item );
				if (!nb.collect( hero.belongings.backpack )){
					Dungeon.level.drop( nb, hero.pos ).sprite.drop();
				}
				Item.updateQuickslot();
				GLog.p( Messages.get( HuntressStoneFuncs.class, "bow_forged" ) );
				return;
			}
		}

		EnhancedSpiritBow nb = new EnhancedSpiritBow();
		nb.identify();
		if (!nb.collect( hero.belongings.backpack )){
			Dungeon.level.drop( nb, hero.pos ).sprite.drop();
		}
		GLog.p( Messages.get( HuntressStoneFuncs.class, "bow_forged" ) );
	}

	private static EnhancedSpiritBow convertBow( SpiritBow old ){
		EnhancedSpiritBow nb = new EnhancedSpiritBow();
		nb.enchantment = old.enchantment;
		nb.enchantHardened = old.enchantHardened;
		nb.curseInfusionBonus = old.curseInfusionBonus;
		nb.masteryPotionBonus = old.masteryPotionBonus;
		nb.augment = old.augment;
		nb.cursed = old.cursed;
		nb.levelKnown = true;
		nb.cursedKnown = true;
		if (old.affixes() != null){
			for (int[] a : old.affixes()){
				nb.addAffix( a[0], a[1] );
			}
		}
		return nb;
	}

	//======================================================================
	// 方向1【精灵猎手】：追加打击（弓命中→视野内另一敌人发射效能箭）
	//======================================================================

	//瞬态：副箭链深度（副箭结算为异步导弹回调，瞬时布尔无法跨回调，用深度计数防副箭再触发副箭）
	private static int followupDepth = 0;

	/** 英雄攻击命中后的统一入口（Char.attack 攻击特效段调用；withProcs=false 的段不结算） */
	public static void onHeroAttackHit( Hero hero, Char enemy, boolean withProcs ){
		if (hero == null || enemy == null || !enemy.isAlive()) return;
		Item wep = hero.belongings != null ? hero.belongings.attackingWeapon() : null;
		boolean bowShot = wep instanceof SpiritBow.SpiritArrow;
		if (!withProcs || !bowShot) return;

		if (isElfHunter( hero ) && followupDepth == 0){
			int pts = hero.pointsInTalent( Talent.FOLLOWUP_STRIKE );
			if (pts > 0){
				Char other = findFollowupTarget( hero, enemy );
				if (other != null){
					followupDepth++;
					launchFollowupArrow( hero, other, pts >= 2 ? 0.5f : 0.3f );
				}
			}
		}

		if (isArtist( hero )){
			//4的艺术：每 3 次大狙攻击后，下次攻击必定暴击
			int pts = hero.pointsInTalent( Talent.FOLLOWUP_STRIKE );
			if (pts > 0){
				artistAttackCount++;
				if (artistAttackCount >= 3){
					artistAttackCount = 0;
					artistCritArmed = true;
				}
			}
			//死亡收割：攻击使目标血量跌破 5%/7% → 其回合结束时受到 444 点真实伤害
			int rpts = hero.pointsInTalent( Talent.REJUVENATING_STEPS );
			if (rpts > 0 && enemy.HP > 0
					&& enemy.HP / (float) enemy.HT < (rpts >= 2 ? 0.07f : 0.05f)){
				if (enemy.buff( DeathHarvestMark.class ) == null){
					Buff.affect( enemy, DeathHarvestMark.class );
					enemy.sprite.showStatus( CharSprite.NEGATIVE,
							Messages.get( HuntressStoneFuncs.class, "harvest_mark" ) );
				}
			}
		}
	}

	/** 视野内另一个敌对目标（取离英雄最近者） */
	private static Char findFollowupTarget( Hero hero, Char exclude ){
		Char best = null;
		int bestD = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()){
			if (ch == hero || ch == exclude || !ch.isAlive()) continue;
			if (ch.alignment != Char.Alignment.ENEMY) continue;
			//堵门的肌肉监狱守卫免疫一切箭矢/投掷（IMMOVABLE + BUILDING），当作障碍物，不锁定
			if (ch instanceof EventMuscleGuard) continue;
			if (!hero.fieldOfView[ch.pos]) continue;
			int d = Dungeon.level.distance( hero.pos, ch.pos );
			if (d < bestD){
				bestD = d;
				best = ch;
			}
		}
		return best;
	}

	private static void launchFollowupArrow( Hero hero, Char target, float scale ){
		final Char ft = target;
		final SpiritBow.SpiritArrow arrow;
		if (hero.belongings != null && hero.belongings.attackingWeapon() instanceof EnhancedSpiritBow){
			//精灵猎手：副箭使用装备中的强化灵能弓箭矢——计入射箭计数，可触发每4箭的真实伤害箭
			//（副箭伤害=原箭×30%/50%（pierceDamageScale），攻击特效按同比例衰减（proc覆写），真伤箭同样衰减）
			EnhancedSpiritBow bow = (EnhancedSpiritBow) hero.belongings.attackingWeapon();
			final float procScale = scale;
			EnhancedSpiritBow.EnhancedArrow ea = bow.new EnhancedArrow(){
				@Override
				public int proc( Char attacker, Char defender, int damage ){
					int before = damage;
					int after = super.proc( attacker, defender, damage );
					return after + Math.round( Math.max( 0, after - before ) * procScale );
				}
			};
			ea.pierceDamageScale = scale;
			ea.bonusArrow = true;   //不触发灵能箭武装（不消耗灵能箭、不额外消耗回合）
			arrow = ea;
		} else {
			SpiritBow proto = new SpiritBow();
			arrow = proto.knockArrow();
		}
		MissileSprite m = ((MissileSprite) hero.sprite.parent.recycle( MissileSprite.class ));
		m.reset( hero.sprite, target.pos, arrow, new Callback() {
			@Override
			public void call() {
				try {
					if (ft.isAlive() && hero.isAlive()){
						arrow.resolveBonusShot( hero, ft.pos );
					}
				} finally {
					followupDepth--;
				}
			}
		} );
		m.hardlight( 0.6f, 1f, 0.6f );
	}

	//======================================================================
	// 方向1【精灵猎手】：植物庇护（照搬传说天赋·植物分担的消耗草坪）
	//======================================================================

	/** 英雄受伤前置链调用（Hero.damage 内）：近战攻击伤害由草坪抵挡，至多 15/20 点 */
	public static int plantGuard( Hero hero, int dmg, Object src ){
		if (hero == null || dmg <= 0) return dmg;
		if (!isElfHunter( hero )) return dmg;
		int pts = hero.pointsInTalent( Talent.REJUVENATING_STEPS );
		if (pts <= 0 || Dungeon.level == null) return dmg;
		if (!isMeleeFromAdjacent( hero, src )) return dmg;

		int cell = -1;
		if (pts >= 2){
			cell = findGrassNearby( hero );
		} else if (isGrass( hero.pos )){
			cell = hero.pos;
		}
		if (cell == -1) return dmg;

		int maxBlock = pts >= 2 ? 20 : 15;
		int block = Math.min( maxBlock, dmg );
		consumeGrass( cell );
		if (hero.sprite != null){
			hero.sprite.showStatus( CharSprite.POSITIVE,
					Messages.get( HuntressStoneFuncs.class, "plant_guard", block ) );
		}
		CellEmitter.get( cell ).burst( LeafParticle.GENERAL, 10 );
		return Math.max( 0, dmg - block );
	}

	/** 近战攻击：伤害源是相邻的敌方角色 */
	private static boolean isMeleeFromAdjacent( Hero hero, Object src ){
		if (!(src instanceof Char)) return false;
		Char atk = (Char) src;
		if (atk == hero || atk.alignment != Char.Alignment.ENEMY) return false;
		return Dungeon.level.adjacent( atk.pos, hero.pos );
	}

	private static boolean isGrass( int cell ){
		int t = Dungeon.level.map[cell];
		return t == Terrain.HIGH_GRASS || t == Terrain.FURROWED_GRASS;
	}

	private static int findGrassNearby( Hero hero ){
		if (isGrass( hero.pos )) return hero.pos;
		for (int n : PathFinder.NEIGHBOURS8){
			int c = hero.pos + n;
			if (c >= 0 && c < Dungeon.level.length() && isGrass( c )){
				return c;
			}
		}
		return -1;
	}

	private static void consumeGrass( int cell ){
		Dungeon.level.map[cell] = Terrain.GRASS;
		GameSceneUpdateMap( cell );
	}

	private static void GameSceneUpdateMap( int cell ){
		com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.updateMap( cell );
	}

	//======================================================================
	// 方向2【艺术家】：4的艺术
	//======================================================================

	private static int artistAttackCount = 0;      //瞬态
	private static boolean artistCritArmed = false; //瞬态
	private static boolean artistExecPending = false; //瞬态
	private static int lastOverflowPoints = 0;      //瞬态：本次攻速溢出转化的攻击力

	/** 攻速转化上限：300%（与无尽模式「超 300% 视为异常」同口径），防止极小间隔把攻击力撑爆。 */
	private static final float MAX_ARTIST_SPEED = 3f;
	/** 溢出转化点数的硬上限：300% 攻速在 13%/点 口径下约 15 点，留少量余量。 */
	private static final int MAX_OVERFLOW_POINTS = 20;

	/** 攻速固定为 1：溢出攻速按点数（15%/13% 每点）转化为大狙 min/max 攻击力；武器自带攻速不计入 */
	public static float artistFixedDelay( Hero hero, float delay ){
		if (hero == null || !isArtist( hero )) return delay;
		if (!hero.hasTalent( Talent.FOLLOWUP_STRIKE )) return delay;
		//0/负间隔代表「本次不消耗回合」的特殊射击（狙击标记的 NONE 形态、免费攻击等），
		//不是攻速加成：若按 1/delay 换算会被当成上万倍攻速，产出数万点攻击力（一箭几十万伤害的根因）。
		if (delay <= 0f){
			lastOverflowPoints = 0;
			return delay;
		}
		//只计词条与其它攻速加成：武器自带攻速（投机者之刃/拳套等）不转化
		float speed = 1f / delay;
		Item w = hero.belongings == null ? null : hero.belongings.attackingWeapon();
		if (w instanceof Weapon){
			float innate = ((Weapon)w).innateSpeedFactor( hero );
			if (innate > 0f) speed /= innate;
		}
		speed = Math.min( speed, MAX_ARTIST_SPEED );
		int per = hero.pointsInTalent( Talent.FOLLOWUP_STRIKE ) >= 2 ? 13 : 15;
		lastOverflowPoints = speed <= 1f ? 0
				: Math.min( MAX_OVERFLOW_POINTS, (int)(( speed - 1f ) * 100f / per ) );
		return Math.min( delay, 1f );
	}

	/** 大狙攻击力溢出转化（min/max 各 +N） */
	public static int artistOverflowBonus( Hero hero ){
		if (hero == null || !isArtist( hero ) || !hero.hasTalent( Talent.FOLLOWUP_STRIKE )) return 0;
		//硬上限兜底：即使瞬时值被其它路径写入异常值，也不允许把大狙攻击力抬爆
		return Math.max( 0, Math.min( MAX_OVERFLOW_POINTS, lastOverflowPoints ) );
	}

	/**
	 * 4 的艺术是否已武装：每 3 次大狙攻击后置位，下一次命中强制暴击。
	 * 供弹道/音效在出箭时判断“第 4 击”。仅艺术家方向有效。
	 */
	public static boolean isArtistCritArmed(){
		return isArtist( Dungeon.hero ) && artistCritArmed;
	}

	/**
	 * 每 3 次大狙攻击后，下次攻击必定暴击。
	 * 在 Char.attack 暴击段调用；返回 true 表示本次攻击被强制暴击（消耗武装并挂起已损伤害结算）。
	 */
	public static boolean consumeArtistCrit( Hero hero ){
		if (hero == null || !isArtist( hero ) || !artistCritArmed) return false;
		Item wep = hero.belongings != null ? hero.belongings.attackingWeapon() : null;
		if (!(wep instanceof SpiritBow.SpiritArrow)) return false;
		artistCritArmed = false;
		artistExecPending = true;
		return true;
	}

	/** 4的艺术：暴击命中后追加目标 15%（BOSS 5%）已损生命值的伤害（攻击特效段调用，每次结算清挂起） */
	public static void resolveArtistExec( Hero hero, Char enemy ){
		boolean pending = artistExecPending;
		artistExecPending = false;
		if (!pending || hero == null || enemy == null || !enemy.isAlive()) return;
		int pts = hero.pointsInTalent( Talent.FOLLOWUP_STRIKE );
		if (pts <= 0) return;
		boolean boss = Char.hasProp( enemy, Char.Property.BOSS );
		int missing = Math.max( 0, enemy.HT - enemy.HP );
		int extra = Math.round( missing * ( boss ? 0.05f : 0.15f ) );
		if (extra > 0){
			enemy.damage( extra, hero );
			if (enemy.sprite != null){
				enemy.sprite.showStatus( CharSprite.NEGATIVE,
						Messages.get( HuntressStoneFuncs.class, "art_exec", extra ) );
			}
		}
	}

	//======================================================================
	// 方向2【艺术家】：狙击（抵进射击被替换）
	//======================================================================

	/** 大狙命中按距离增伤：+1 每2格+1 / +2 每格+2 / +3 每格+10%本次伤害 */
	public static float sniperBonus( Hero hero, Char enemy, float dmg ){
		if (hero == null || !isArtist( hero ) || enemy == null || Dungeon.level == null) return 0f;
		int pts = hero.pointsInTalent( Talent.POINT_BLANK );
		if (pts <= 0) return 0f;
		int dist = Dungeon.level.distance( hero.pos, enemy.pos );
		if (dist <= 0) return 0f;
		if (pts == 1) return dist / 2f;
		if (pts == 2) return dist * 2f;
		return dmg * 0.10f * dist;
	}

	//======================================================================
	// 方向2【艺术家】：死亡恐惧（探地之矢被替换）
	//======================================================================

	/** 大狙击杀（英雄阵营击杀口径）调用：3回合后死亡位置爆炸（2026-11-06 去掉恐惧效果） */
	public static void onSniperKill( Hero hero, Mob dead, Object killCause ){
		if (hero == null || !isArtist( hero ) || dead == null) return;
		int pts = hero.pointsInTalent( Talent.SEER_SHOT );
		if (pts <= 0) return;
		if (!(killCause instanceof SpiritBow.SpiritArrow) && killCause != hero) return;

		float blastPct = pts >= 3 ? 0.15f : ( pts == 2 ? 0.12f : 0.10f );

		Buff.affect( hero, DeathFearBlast.class ).setup( dead.pos, Math.round( dead.HT * blastPct ) );
		GLog.p( Messages.get( HuntressStoneFuncs.class, "death_fear" ) );
	}

	//======================================================================
	// 方向1【精灵猎手】：全能附魔（额外附魔槽 + 附魔强化）
	//======================================================================

	/** 强化灵能弓额外附魔槽上限：+1/+2=1 个，+3/+4=2 个 */
	public static int extraEnchantMax( Hero hero ){
		if (!isElfHunter( hero )) return 0;
		int pts = hero.pointsInTalent( Talent.SPIRIT_BLADES );
		if (pts >= 3) return 2;
		if (pts >= 1) return 1;
		return 0;
	}

	/**
	 * 额外附魔效能（每次命中额外附魔按此概率生效）：+1=70%、+2=75%、+3=80%、+4=85%。
	 * 非精灵猎手/未选天赋返回 1（无门控）。
	 */
	public static float extraEnchantEff( Hero hero ){
		if (!isElfHunter( hero )) return 1f;
		int pts = hero.pointsInTalent( Talent.SPIRIT_BLADES );
		if (pts >= 4) return 0.85f;
		if (pts >= 3) return 0.80f;
		if (pts >= 2) return 0.75f;
		if (pts >= 1) return 0.70f;
		return 1f;
	}

	//======================================================================
	// 灵能箭追踪器（方向1，箭雨期间由 ArrowRainArea 挂载/武装）
	//======================================================================

	public static class SpiritPierceTracker extends FlavourBuff {

		{ type = buffType.POSITIVE; }

		public int potencyPts = 1;

		public void arm( int pts ){
			potencyPts = pts;
		}

		/** 穿透箭伤害倍率：50/60/70/80% */
		public float dmgScale(){
			return 0.5f + 0.1f * ( potencyPts - 1 );
		}

		/** 穿透箭攻击特效倍率：0/30/40/50% */
		public float procScale(){
			if (potencyPts <= 1) return 0f;
			return 0.1f + 0.1f * potencyPts;
		}

		@Override
		public int icon() {
			return BuffIndicator.NONE;
		}

		private static final String PTS = "potency_pts";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( PTS, potencyPts );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			potencyPts = bundle.getInt( PTS );
		}
	}

	//======================================================================
	// 死亡收割标记（方向2）：挂在敌方单位上，其回合结束时受到 444 点真实伤害
	//======================================================================

	public static class DeathHarvestMark extends Buff {

		{
			type = buffType.NEGATIVE;
		}

		private boolean acted = false;

		@Override
		public boolean act() {
			if (!acted){
				acted = true;
				spend( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.TICK );
				return true;
			}
			if (target instanceof Char){
				Char ch = (Char) target;
				if (ch.isAlive()){
					ch.trueDamageFloat = true;
					try {
						ch.damage( 444, Dungeon.hero );
					} finally {
						ch.trueDamageFloat = false;
					}
				}
			}
			detach();
			return true;
		}

		@Override
		public int icon() {
			return BuffIndicator.NONE;
		}

		private static final String ACTED = "acted";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( ACTED, acted );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			acted = bundle.getBoolean( ACTED );
		}
	}

	//======================================================================
	// 死亡恐惧爆炸（方向2）：挂英雄身上，3 回合后在死亡位置爆炸
	//======================================================================

	public static class DeathFearBlast extends Buff {

		{
			type = buffType.POSITIVE;
		}

		public int cell = -1;
		public int dmg = 0;
		public int turnsLeft = 3;

		/** 同格多次击杀只记第一次（叠加交由多次爆炸） */
		public void setup( int cell, int dmg ){
			if (this.cell == -1){
				this.cell = cell;
				this.dmg = dmg;
				this.turnsLeft = 3;
			}
		}

		@Override
		public boolean act() {
			if (cell == -1 || Dungeon.level == null){
				detach();
				return true;
			}
			turnsLeft--;
			if (turnsLeft <= 0){
				explode();
				detach();
				return true;
			}
			spend( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.TICK );
			return true;
		}

		private void explode(){
			CellEmitter.center( cell ).burst( BlastParticle.FACTORY, 16 );
			Sample.INSTANCE.play( Assets.Sounds.BLAST );

			//爆炸可以炸开土堆（与炸弹同口径，2026-11-06 玩家口径）
			int w = Dungeon.level.width();
			int cx = cell % w, cy = cell / w;
			for (int dy = -2; dy <= 2; dy++){
				for (int dx = -2; dx <= 2; dx++){
					int x = cx + dx, y = cy + dy;
					if (x < 0 || y < 0 || x >= w || y >= Dungeon.level.height()) continue;
					Heap heap = Dungeon.level.heaps.get( x + y * w );
					if (heap != null && heap.type == Heap.Type.DIRT_MOUND){
						DirtMound.blastOpen( heap );
					}
				}
			}

			for (Char ch : Actor.chars()){
				if (ch == target || !ch.isAlive()) continue;
				if (Dungeon.level.distance( cell, ch.pos ) > 2) continue;
				//大冰块（含巨冰）：按炸弹爆炸口径结算，可直接炸开
				if (ch instanceof IceBlock){
					ch.damage( dmg, new Bomb() );
					continue;
				}
				if (ch.alignment != Char.Alignment.ENEMY) continue;
				ch.damage( dmg, Dungeon.hero );
			}
		}

		@Override
		public int icon() {
			return BuffIndicator.NONE;
		}

		private static final String CELL = "cell";
		private static final String DMG = "dmg";
		private static final String TURNS = "turns_left";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( CELL, cell );
			bundle.put( DMG, dmg );
			bundle.put( TURNS, turnsLeft );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			cell = bundle.getInt( CELL );
			dmg = bundle.getInt( DMG );
			turnsLeft = bundle.getInt( TURNS );
		}
	}
}
