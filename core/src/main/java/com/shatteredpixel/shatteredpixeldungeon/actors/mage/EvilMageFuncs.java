/*
 * 虾哥地牢 · 法师第三专精「恶魔法师」逻辑集中类。
 *
 * 常驻被动：所有伤害法杖法伤下限 +2、上限 +6；近战攻击伤害 -15%。
 * 专精天赋（T3，各 3 级）：
 *   EM_SHARD       邪恶碎片：击杀永久 +1 最大法伤（稀有/BOSS +3），每层上限 7/12/18（无尽 3/6/8）。
 *   EM_CHARGE_FEED 充能进食：战斗中消耗法杖充能恢复 10/20/30 饱食度；100 回合窗口上限 80/100/140；
 *                  缩餐节食挑战下恢复值按 1/3 结算，窗口上限按实际恢复量累计。
 *   EM_PEARL_WAND  珠光魔杖：魔法伤害可暴击；无珠光护手时 15% + 每级法杖 3/4/5% 暴击率；
 *                  已有珠光护手时不再叠加暴击率，改为 +10/15/20% 法术暴击伤害。
 * 护甲主动技「死亡弹幕」相关（T4）：
 *   EM_BARRAGE_AMP 魔弹增幅：魔弹数量与死亡追踪。
 *   EM_ORB_DETONATE 蓄爆：能量球累计与低血引爆。
 *   EM_ARCANE_SHIELD 奥数护盾：法杖使用 3 回合后按魔法伤害转化护盾。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mage;

import com.shatteredpixel.shatteredpixeldungeon.effects.LegendArmorSound;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.CritFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.EnergyOrbFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.ExplosionArcaneFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicCircleFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.ScatterMissileFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.HashMap;

public final class EvilMageFuncs {

	private EvilMageFuncs(){
		//工具类：禁止实例化
	}

	/** 是否为本专精（恶魔法师）。 */
	public static boolean isEvilMage( Hero hero ){
		return hero != null && hero.subClass == HeroSubClass.EVIL_MAGE;
	}

	// ==================== 常驻被动 ====================

	/** 所有伤害法杖：法伤下限加成。 */
	public static int wandMinBonus( Hero hero ){
		if (!isEvilMage( hero )) return 0;
		int bonus = 2;
		MagicCircleBuff circle = hero.buff( MagicCircleBuff.class );
		if (circle != null && circle.heroInside()){
			bonus += circle.minBonus( hero.pointsInTalent( Talent.EM_SHARD ) );
		}
		return bonus;
	}

	/** 所有伤害法杖：法伤上限加成（+6 被动 + 邪恶碎片永久层数 + 法阵内加成）。 */
	public static int wandMaxBonus( Hero hero ){
		if (!isEvilMage( hero )) return 0;
		int bonus = 6 + shardBonus( hero );
		MagicCircleBuff circle = hero.buff( MagicCircleBuff.class );
		if (circle != null && circle.heroInside()){
			bonus += circle.maxBonus( hero.pointsInTalent( Talent.EM_SHARD ) );
		}
		return bonus;
	}

	/** 当前装备的施法法杖（法师之杖内嵌 / 手持法杖）。 */
	public static Wand equippedStaffWand( Hero hero ){
		if (hero == null || hero.belongings == null) return null;
		Item weapon = hero.belongings.weapon;
		if (weapon instanceof MagesStaff){
			return ((MagesStaff) weapon).getWand();
		}
		if (weapon instanceof Wand){
			return (Wand) weapon;
		}
		return null;
	}

	/**
	 * 死亡弹幕每发伤害区间：
	 * 基础 1~3；只吃当前法杖㊺法伤词条的 7%（下限）/12%（上限）；
	 * 再乘 30% 法术增幅（100% 法术增幅 → +30% 伤害）。
	 * 法阵的 +法伤不逐发作用于死亡弹幕（按玩家确认）。
	 */
	public static int[] barrageDamageRange( Hero hero ){
		Wand wand = equippedStaffWand( hero );
		int flatMin = wand != null ? AffixStats.magicDamageMin( wand ) : 0;
		int flatMax = wand != null ? AffixStats.magicDamageMax( wand ) : 0;

		float amp = hero == null ? 1f : AffixStats.magicMultiplier();
		float factor = Math.max( 0.1f, 1f + (amp - 1f) * 0.30f );

		int min = Math.max( 1, Math.round( (1f + 0.07f * flatMin) * factor ) );
		int max = Math.max( min, Math.round( (3f + 0.12f * flatMax) * factor ) );
		return new int[]{min, max};
	}

	/** 邪恶碎片提供的永久最大法伤加成。 */
	public static int shardBonus( Hero hero ){
		if (hero == null) return 0;
		EvilShardTracker t = hero.buff( EvilShardTracker.class );
		return t == null ? 0 : t.permanent;
	}

	/** 近战攻击伤害乘区（-15%）。 */
	public static float meleeMultiplier( Hero hero ){
		return isEvilMage( hero ) ? 0.85f : 1f;
	}

	/** 确保专精被动追踪 Buff 已挂载（专精选择/天赋升级时调用）。 */
	public static void ensurePassiveBuffs( Hero hero ){
		if (!isEvilMage( hero )) return;
		//邪恶碎片的永久叠层从 +2 才开始，+1 只有主动法阵
		if (hero.pointsInTalent( Talent.EM_SHARD ) >= 2){
			Buff.affect( hero, EvilShardTracker.class );
		}
		if (hero.pointsInTalent( Talent.EM_PEARL_WAND ) > 0){
			Buff.affect( hero, PearlWandBuff.class );
		}
		if (hero.pointsInTalent( Talent.EM_ARCANE_SHIELD ) > 0){
			Buff.affect( hero, ArcaneShieldTracker.class );
		}
	}

	// ==================== 邪恶碎片 ====================

	/** 法阵内用法杖击杀的每层上限：+2 为 7，+3 为 11；+1 无永久叠层。 */
	public static int shardCap( Hero hero, int pts ){
		if (pts >= 3) return 11;
		if (pts == 2) return 7;
		return 0;
	}

	/** 英雄阵营击杀记账（由 Mob.die 调用）。只有法阵内、法杖魔法击杀才永久 +1 最大法伤。 */
	public static void onHeroKill( Hero hero, Mob killed, Object cause ){
		if (hero == null || killed == null || !isEvilMage( hero )) return;
		int pts = hero.pointsInTalent( Talent.EM_SHARD );
		if (pts < 2) return;
		if (Char.hasProp( killed, Char.Property.BUILDING )) return;

		//只认法杖魔法击杀；法杖近战（MagesStaff）和死亡弹幕（DeathBarrageMagic）都不算
		if (!(cause instanceof Wand)) return;

		MagicCircleBuff circle = hero.buff( MagicCircleBuff.class );
		if (circle == null || !circle.isInside( killed.pos )) return;

		EvilShardTracker t = Buff.affect( hero, EvilShardTracker.class );

		int cap = shardCap( hero, pts );
		if (t.gainedThisFloor() >= cap) return;

		t.addFloorGain();
		t.permanent += 1;
		GLog.p( "邪恶碎片：法阵内法杖击杀，最大法伤 +1（本层 "
				+ t.gainedThisFloor() + "/" + cap + "，累计 +" + t.permanent + "）" );
		BuffIndicator.refreshHero();
	}

	/** 邪恶碎片：永久累计 + 本层上限追踪。 */
	public static class EvilShardTracker extends Buff {

		public int permanent = 0;

		/**
		 * 按层记账：key = depth + 1000×branch，value = 该层已获得层数。
		 * 上下楼往返回到同一层时沿用该层已获得数，绝不因离开再回来而重置额度。
		 */
		private final HashMap<Integer,Integer> floorGains = new HashMap<>();

		{
			type = buffType.POSITIVE;
			revivePersists = true;
		}

		private static int floorKey(){
			return Dungeon.depth + 1000 * Dungeon.branch;
		}

		/** 当前楼层已获得的层数（未访问过的楼层为 0）。 */
		public int gainedThisFloor(){
			Integer gained = floorGains.get( floorKey() );
			return gained == null ? 0 : gained;
		}

		public void addFloorGain(){
			floorGains.put( floorKey(), gainedThisFloor() + 1 );
		}

		/** 无尽循环（2026-11-18）：层号回退后按层上限不能沿用旧循环同一层号；永久累计保留。 */
		public void onEndlessLoop(){
			floorGains.clear();
		}

		@Override
		public boolean act(){
			if (!(target instanceof Hero)){ detach(); return true; }
			Hero hero = (Hero) target;
			if (!isEvilMage( hero ) || hero.pointsInTalent( Talent.EM_SHARD ) < 2){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public int icon(){
			return BuffIndicator.WAND;
		}

		@Override
		public void tintIcon( Image icon ){
			icon.hardlight( 0.85f, 0.55f, 1f );
		}

		@Override
		public String iconTextDisplay(){
			return Integer.toString( permanent );
		}

		@Override
		public String toString(){
			return "邪恶碎片";
		}

		@Override
		public String name(){
			return "邪恶碎片";
		}

		@Override
		public String desc(){
			Hero hero = Dungeon.hero;
			int pts = hero == null ? 0 : hero.pointsInTalent( Talent.EM_SHARD );
			int cap = shardCap( hero, pts );
			return "在「邪恶碎片」法阵内用法杖击杀敌人时，永久 +1 最大法伤。\n"
					+ "永久加成：+" + permanent + "\n"
					+ "本层已叠加：" + gainedThisFloor() + "/" + cap;
		}

		private static final String PERMANENT = "permanent";
		private static final String FLOOR_KEYS = "floor_keys";
		private static final String FLOOR_VALUES = "floor_values";
		//旧档字段：仅用于迁移（旧实现只记录当前层已叠层数 + 层号）
		private static final String LEGACY_GAINED = "gained";
		private static final String LEGACY_DEPTH = "depth";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( PERMANENT, permanent );
			int[] keys = new int[floorGains.size()];
			int[] vals = new int[floorGains.size()];
			int i = 0;
			for (HashMap.Entry<Integer,Integer> e : floorGains.entrySet()){
				keys[i] = e.getKey();
				vals[i] = e.getValue();
				i++;
			}
			bundle.put( FLOOR_KEYS, keys );
			bundle.put( FLOOR_VALUES, vals );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			permanent = bundle.getInt( PERMANENT );
			floorGains.clear();
			if (bundle.contains( FLOOR_KEYS ) && bundle.contains( FLOOR_VALUES )){
				int[] keys = bundle.getIntArray( FLOOR_KEYS );
				int[] vals = bundle.getIntArray( FLOOR_VALUES );
				for (int i = 0; i < keys.length && i < vals.length; i++){
					floorGains.put( keys[i], vals[i] );
				}
			} else if (bundle.contains( LEGACY_DEPTH )){
				//旧档迁移：旧逻辑只记录“离开前那一层”的已叠层数，原样迁入该层
				int oldDepth = bundle.getInt( LEGACY_DEPTH );
				int oldGained = bundle.getInt( LEGACY_GAINED );
				if (oldDepth >= 0 && oldGained > 0){
					floorGains.put( oldDepth, oldGained );
				}
			}
		}
	}

	// ==================== 邪恶碎片：主动魔法阵 ====================

	public static final int MAGIC_CIRCLE_TURNS = 20;
	public static final int MAGIC_CIRCLE_COOLDOWN = 170;
	/** 法阵内英雄额外获得的法术穿透（口径同法杖词条 ㊻：固定无视 X 点目标魔抗，不是百分比）。 */
	public static final int MAGIC_CIRCLE_MAGIC_PEN = 3;

	/** 英雄站在法阵内时额外获得 3 点法术穿透（只对恶魔法师、且仅阵内生效）。 */
	public static int magicCircleMagicPen( Hero hero ){
		if (!isEvilMage( hero )) return 0;
		MagicCircleBuff circle = hero.buff( MagicCircleBuff.class );
		return (circle != null && circle.heroInside()) ? MAGIC_CIRCLE_MAGIC_PEN : 0;
	}

	/** 主动键入口：以英雄脚下为中心展开 3×3 法阵（固定位置，不跟随）。 */
	public static boolean tryCastMagicCircle( Hero hero ){
		if (hero == null || !hero.isAlive() || !isEvilMage( hero )) return false;
		if (hero.paralysed > 0) return false;
		int pts = hero.pointsInTalent( Talent.EM_SHARD );
		if (pts < 1) return false;

		MagicCircleCooldown cd = hero.buff( MagicCircleCooldown.class );
		if (cd != null){
			GLog.w( "魔法阵：冷却中（剩余 " + (int)Math.ceil( cd.visualcooldown() ) + " 回合）" );
			return true;
		}
		if (hero.buff( MagicCircleBuff.class ) != null){
			GLog.w( "魔法阵：已在展开中" );
			return true;
		}

		int pool = pts >= 3 ? 30 : (pts == 2 ? 20 : 10);
		Buff.affect( hero, MagicCircleBuff.class ).setup( hero.pos, Dungeon.depth, pool );

		MagicCircleCooldown cdBuff = Buff.affect( hero, MagicCircleCooldown.class, MAGIC_CIRCLE_COOLDOWN );
		cdBuff.totalCooldown = MAGIC_CIRCLE_COOLDOWN;

		Sample.INSTANCE.play( Assets.Sounds.ZAP, 0.8f, 0.8f );
		GLog.p( "邪恶碎片：展开 3×3 魔法阵，持续 " + MAGIC_CIRCLE_TURNS + " 回合！" );
		hero.spendAndNext( 1f );
		return true;
	}

	/** 法阵内「初始法杖」充能速度 +15%（法师初始的魔弹杖；被灌注替换后不再生效）。 */
	public static float initialStaffRechargeMultiplier( Char target, Wand wand ){
		if (!(target instanceof Hero) || wand == null) return 1f;
		Hero hero = (Hero) target;
		if (!isEvilMage( hero )) return 1f;

		MagicCircleBuff circle = hero.buff( MagicCircleBuff.class );
		if (circle == null || !circle.heroInside()) return 1f;
		if (!(hero.belongings.weapon instanceof MagesStaff)) return 1f;
		MagesStaff staff = (MagesStaff) hero.belongings.weapon;
		if (staff.getWand() != wand) return 1f;
		if (!(wand instanceof com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile)) return 1f;
		return 1.15f;
	}

	/** 法阵内敌人攻击力 -10%/-15%。 */
	public static int applyMagicCircleEnemyDamage( Char enemy, int dmg ){
		if (enemy == null || dmg <= 0 || enemy.alignment != Char.Alignment.ENEMY) return dmg;
		Hero hero = Dungeon.hero;
		if (hero == null) return dmg;
		MagicCircleBuff circle = hero.buff( MagicCircleBuff.class );
		if (circle == null || !circle.isInside( enemy.pos )) return dmg;

		int pts = hero.pointsInTalent( Talent.EM_SHARD );
		float mult = pts >= 3 ? 0.85f : (pts == 2 ? 0.90f : 1f);
		if (mult >= 1f) return dmg;
		return Math.max( 1, Math.round( dmg * mult ) );
	}

	/** 法阵内为英雄完全吸收魔法伤害；过量伤害也不作用自身。 */
	public static boolean tryAbsorbMagicDamage( Hero hero, int dmg, Object src ){
		if (hero == null || dmg <= 0 || src == null) return false;
		if (!com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic.RESISTS
				.contains( src.getClass() )) return false;
		MagicCircleBuff circle = hero.buff( MagicCircleBuff.class );
		return circle != null && circle.tryAbsorb( hero, dmg );
	}

	/** 邪恶碎片主动法阵：3×3、20 回合、固定位置、魔法护盾池。 */
	public static class MagicCircleBuff extends Buff {

		private int center = -1;
		private int depth = -1;
		private int turnsLeft = 0;
		private int pool = 0;
		private transient MagicCircleFx fx;

		{
			type = buffType.POSITIVE;
		}

		public void setup( int center, int depth, int pool ){
			this.center = center;
			this.depth = depth;
			this.turnsLeft = MAGIC_CIRCLE_TURNS;
			this.pool = pool;
			//从下一回合开始计时，保证完整 20 回合
			spend( TICK );
			if (target != null && target.sprite != null){
				fx( true );
			}
		}

		public boolean heroInside(){
			return target instanceof Hero && depth == Dungeon.depth && Dungeon.level != null
					&& center >= 0 && Dungeon.level.distance( ((Hero) target).pos, center ) <= 1;
		}

		public boolean isInside( int pos ){
			return depth == Dungeon.depth && Dungeon.level != null && center >= 0 && pos >= 0
					&& Dungeon.level.distance( pos, center ) <= 1;
		}

		public int minBonus( int pts ){
			return pts >= 3 ? 3 : (pts == 2 ? 3 : 2);
		}

		public int maxBonus( int pts ){
			return pts >= 3 ? 9 : (pts == 2 ? 7 : 4);
		}

		public boolean tryAbsorb( Hero hero, int dmg ){
			if (dmg <= 0 || !heroInside() || pool <= 0) return false;
			pool = Math.max( 0, pool - dmg );
			if (hero.sprite != null){
				hero.sprite.showStatus( CharSprite.POSITIVE, "魔法阵吸收" );
			}
			GLog.i( "魔法阵：抵挡 " + dmg + " 点魔法伤害"
					+ (pool > 0 ? "（护盾剩余 " + pool + "）" : "（护盾耗尽）") );
			return true;
		}

		@Override
		public boolean act(){
			if (!(target instanceof Hero)){ detach(); return true; }
			Hero hero = (Hero) target;
			if (!isEvilMage( hero ) || hero.pointsInTalent( Talent.EM_SHARD ) < 1
					|| depth != Dungeon.depth){
				detach();
				return true;
			}
			if (fx == null && target.sprite != null){
				fx( true );
			}
			if (turnsLeft > 0){
				turnsLeft--;
			}
			if (turnsLeft <= 0){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public void fx( boolean on ){
			if (on){
				if (fx != null){
					fx.putOut();
					fx = null;
				}
				fx = MagicCircleFx.show( center );
			} else if (fx != null){
				fx.putOut();
				fx = null;
			}
		}

		@Override
		public int icon(){
			return BuffIndicator.ARMOR;
		}

		@Override
		public void tintIcon( Image icon ){
			icon.hardlight( 0.75f, 0.55f, 1f );
		}

		@Override
		public String iconTextDisplay(){
			return Integer.toString( Math.max( 0, turnsLeft ) );
		}

		@Override
		public String toString(){
			return "魔法阵";
		}

		@Override
		public String name(){
			return "魔法阵";
		}

		@Override
		public String desc(){
			Hero hero = Dungeon.hero;
			int pts = hero == null ? 0 : hero.pointsInTalent( Talent.EM_SHARD );
			int dmgMin = minBonus( pts );
			int dmgMax = maxBonus( pts );
			String enemy = pts >= 2
					? "\n阵内敌人攻击力 -" + (pts >= 3 ? 15 : 10) + "%"
					: "";
			return "3×3 魔法阵：剩余 " + Math.max( 0, turnsLeft ) + " 回合\n"
					+ "阵内法伤 +" + dmgMin + "~" + dmgMax + "\n"
					+ "阵内法术穿透 +" + MAGIC_CIRCLE_MAGIC_PEN + "\n"
					+ "魔法护盾：" + pool + " 点" + enemy;
		}

		private static final String CENTER = "center";
		private static final String DEPTH = "depth";
		private static final String TURNS = "turns";
		private static final String POOL = "pool";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( CENTER, center );
			bundle.put( DEPTH, depth );
			bundle.put( TURNS, turnsLeft );
			bundle.put( POOL, pool );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			center = bundle.getInt( CENTER );
			depth = bundle.getInt( DEPTH );
			turnsLeft = bundle.getInt( TURNS );
			pool = bundle.getInt( POOL );
		}
	}

	/** 魔法阵冷却 170 回合。 */
	public static class MagicCircleCooldown extends FlavourBuff {

		public float totalCooldown = MAGIC_CIRCLE_COOLDOWN;

		@Override
		public int icon(){
			return BuffIndicator.TIME;
		}

		@Override
		public void tintIcon( Image icon ){
			icon.hardlight( 0.75f, 0.55f, 1f );
		}

		@Override
		public float iconFadePercent(){
			return Math.max( 0f, Math.min( 1f, visualcooldown() / Math.max( 1f, totalCooldown ) ) );
		}

		@Override
		public String iconTextDisplay(){
			return Integer.toString( (int)Math.ceil( visualcooldown() ) );
		}

		@Override
		public String toString(){
			return "魔法阵冷却";
		}

		@Override
		public String name(){
			return "魔法阵冷却";
		}

		@Override
		public String desc(){
			return "魔法阵冷却中，剩余 " + (int)Math.ceil( visualcooldown() ) + " 回合。";
		}
	}

	// ==================== 充能进食 ====================

	/** 每次消耗法杖充能后调用（Wand.wandUsed）。 */
	public static void onWandChargeSpent( Hero hero, int charges ){
		if (hero == null || charges <= 0 || !isEvilMage( hero )) return;
		int pts = hero.pointsInTalent( Talent.EM_CHARGE_FEED );
		if (pts < 1) return;
		if (!com.shatteredpixel.shatteredpixeldungeon.actors.hero.StoneDirectionFuncs.inCombat( hero )) return;

		int amount = pts == 1 ? 10 : (pts == 2 ? 20 : 30);
		int cap = pts == 1 ? 80 : (pts == 2 ? 100 : 140);
		Buff.affect( hero, ChargeFeastTracker.class ).tryHeal( hero, amount, cap );
	}

	/** 充能进食：100 回合恢复窗口。 */
	public static class ChargeFeastTracker extends Buff {

		public int windowLeft = 0;
		/** 100 回合窗口内已累计恢复的饱食度（缩餐节食下按实际恢复量累计）。 */
		public float healed = 0;

		{
			revivePersists = true;
		}

		@Override
		public String name(){
			return "充能进食";
		}

		@Override
		public String toString(){
			return "充能进食";
		}

		public void tryHeal( Hero hero, int amount, int cap ){
			if (windowLeft <= 0){
				windowLeft = 100;
				healed = 0;
			}
			float room = cap - healed;
			if (room <= 0) return;
			float heal = Math.min( amount, room );
			//缩餐节食挑战：恢复饱食度的效果按 1/3 结算（与食物、丰饶之角同口径）
			if (Dungeon.isChallenged(Challenges.NO_FOOD)){
				heal /= 3f;
			}
			Hunger hunger = hero.buff( Hunger.class );
			if (hunger != null) hunger.satisfy( heal );
			//窗口上限按实际恢复量累计
			healed += heal;
			if (hero.sprite != null){
				hero.sprite.showStatus( CharSprite.POSITIVE, "饱食+" + hungerText( heal ) );
			}
		}

		/** 飘字数值：整数直接显示，否则保留一位小数。 */
		private static String hungerText( float value ){
			int tenths = Math.round( value * 10f );
			if (tenths % 10 == 0) return String.valueOf( tenths / 10 );
			return (tenths / 10) + "." + (tenths % 10);
		}

		@Override
		public boolean act(){
			if (!(target instanceof Hero)){ detach(); return true; }
			Hero hero = (Hero) target;
			if (!isEvilMage( hero ) || hero.pointsInTalent( Talent.EM_CHARGE_FEED ) < 1){
				detach();
				return true;
			}
			if (windowLeft > 0){
				windowLeft--;
				if (windowLeft <= 0) healed = 0;
			}
			spend( TICK );
			return true;
		}

		private static final String WINDOW = "window";
		private static final String HEALED = "healed";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( WINDOW, windowLeft );
			bundle.put( HEALED, healed );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			windowLeft = bundle.getInt( WINDOW );
			//旧存档为 int 存储，optDouble 可直接兼容读取
			healed = bundle.getFloat( HEALED );
		}
	}

	// ==================== 珠光魔杖：魔法暴击 ====================

	/** 当前魔法暴击率（珠光护手优先；否则珠光魔杖 15% + 每级法杖 3/4/5%）。 */
	public static float magicCritChance( Hero hero ){
		if (hero == null) return 0f;
		if (Dungeon.hasLegendTalent( LegendTalent.PEARL_GAUNTLET )){
			return LegendTalentFuncs.pearlGauntletCritChance( hero );
		}
		if (!isEvilMage( hero )) return 0f;
		int pts = hero.pointsInTalent( Talent.EM_PEARL_WAND );
		if (pts < 1) return 0f;
		float perLevel = pts == 1 ? 0.03f : (pts == 2 ? 0.04f : 0.05f);
		return Math.min( 1f, 0.15f + LegendTalentFuncs.wandLevelBonus( hero ) * perLevel );
	}

	/** 当前魔法暴击倍率（珠光魔杖与珠光护手同时存在时：1.5 + 0.10/0.15/0.20）。 */
	public static float magicCritMultiplier( Hero hero ){
		float mult = 1.5f;
		if (hero != null && Dungeon.hasLegendTalent( LegendTalent.PEARL_GAUNTLET ) && isEvilMage( hero )){
			int pts = hero.pointsInTalent( Talent.EM_PEARL_WAND );
			if (pts > 0) mult += pts == 1 ? 0.10f : (pts == 2 ? 0.15f : 0.20f);
		}
		return mult;
	}

	/** 暴击日志文案：区分珠光护手 / 珠光魔杖。 */
	public static String magicCritLogText(){
		return Dungeon.hasLegendTalent( LegendTalent.PEARL_GAUNTLET )
				? "珠光护手：魔法暴击！" : "珠光魔杖：法术暴击！";
	}

	/** 珠光魔杖被动显示。 */
	public static class PearlWandBuff extends Buff {

		{
			type = buffType.POSITIVE;
			revivePersists = true;
		}

		@Override
		public boolean act(){
			if (!(target instanceof Hero)){ detach(); return true; }
			Hero hero = (Hero) target;
			if (!isEvilMage( hero ) || hero.pointsInTalent( Talent.EM_PEARL_WAND ) < 1){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public int icon(){
			return BuffIndicator.PEARL_GAUNTLET;
		}

		@Override
		public void tintIcon( Image icon ){
			icon.hardlight( 1f, 0.8f, 1f );
		}

		@Override
		public String toString(){
			return "珠光魔杖";
		}

		@Override
		public String name(){
			return "珠光魔杖";
		}

		@Override
		public String desc(){
			Hero hero = Dungeon.hero;
			int pct = Math.round( magicCritChance( hero ) * 100f );
			float mult = magicCritMultiplier( hero );
			String s = "你的魔法伤害可以暴击。\n当前法术暴击率：" + pct + "%\n暴击倍率：" + mult;
			if (Dungeon.hasLegendTalent( LegendTalent.PEARL_GAUNTLET )){
				s += "\n已拥有珠光护手：本天赋仅提供法术暴击伤害，不再叠加暴击率。";
			}
			return s;
		}
	}

	// ==================== 死亡弹幕：充能禁用 ====================

	/** 死亡弹幕伤害源：按魔法口径结算（魔法减伤/魔法图标），但不自动吃法术增幅与珠光护手暴击。 */
	public static class DeathBarrageMagic {}

	/** 死亡弹幕共享伤害源实例。 */
	public static final DeathBarrageMagic DEATH_BARRAGE_MAGIC = new DeathBarrageMagic();

	/** 死亡弹幕：法杖充能禁用回合数。 */
	public static final int CHARGE_DISABLE_TURNS = 100;

	/** 施加/刷新充能禁用：固定 100 回合，重复施放只重置不叠加。 */
	public static void applyChargeDisabled( Hero hero, int turns ){
		if (hero == null) return;
		ChargeDisabled cd = Buff.affect( hero, ChargeDisabled.class );
		if (cd != null){
			cd.setTurns( turns );
		}
	}

	/** 死亡弹幕：100 回合内无法获得法杖充能（显式回合计数，避免依赖绝对时间导致永久禁用）。 */
	public static class ChargeDisabled extends Buff {

		/** 剩余禁用回合（写入存档，读档继续倒计时）。 */
		private int turnsLeft = 0;

		{
			type = buffType.NEUTRAL;
		}

		/** 是否已到点（供充能入口兜底：即使 Buff actor 尚未跑到，也不会永久禁用）。 */
		public boolean isExpired(){
			return turnsLeft <= 0;
		}

		/** 重新施放时重置为固定回合数，不叠加（避免连续施放变成永久禁用）。 */
		public void setTurns( int turns ){
			turnsLeft = Math.max( 1, turns );
			//无论旧 Buff 还剩多少时间，都从现在重新计时：保证每次施放都是完整的 100 回合
			timeToNow();
			spend( TICK );
		}

		@Override
		public boolean act(){
			if (!(target instanceof Hero)){
				detach();
				return true;
			}
			if (turnsLeft > 0){
				turnsLeft--;
			}
			if (turnsLeft <= 0){
				//到点强制解除：所有法杖充能恢复自然回充
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public int icon(){
			return BuffIndicator.MAGIC_SLEEP;
		}

		@Override
		public void tintIcon( Image icon ){
			icon.hardlight( 0.7f, 0.5f, 1f );
		}

		@Override
		public String toString(){
			return "充能禁用";
		}

		@Override
		public String name(){
			return "充能禁用";
		}

		@Override
		public String iconTextDisplay(){
			return Integer.toString( Math.max( 0, turnsLeft ) );
		}

		@Override
		public String desc(){
			return "法杖无法获得充能。\n剩余 " + Math.max( 0, turnsLeft ) + " 回合";
		}

		private static final String TURNS_LEFT = "turns_left";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( TURNS_LEFT, turnsLeft );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			turnsLeft = bundle.getInt( TURNS_LEFT );
		}
	}

	/** 清空英雄身上所有法杖的充能（背包 + 装备栏 + 法师之杖内嵌）。 */
	public static void clearAllWandCharges( Hero hero ){
		if (hero == null || hero.belongings == null) return;
		for (Bag bag : hero.belongings.getBags()){
			for (Item it : bag.items){
				clearWand( it );
			}
		}
		clearWand( hero.belongings.weapon );
		clearWand( hero.belongings.secondWep );
		Item.updateQuickslot();
	}

	private static void clearWand( Item it ){
		if (it instanceof Wand){
			((Wand) it).curCharges = 0;
			((Wand) it).partialCharge = 0f;
		} else if (it instanceof MagesStaff){
			Wand w = ((MagesStaff) it).getWand();
			if (w != null){
				w.curCharges = 0;
				w.partialCharge = 0f;
			}
		}
	}

	// ==================== 奥数护盾 ====================

	/** 每次使用法杖后调用（Wand.wandUsed）。 */
	public static void onWandUsedForShield( Hero hero ){
		if (hero == null || !isEvilMage( hero )) return;
		if (hero.pointsInTalent( Talent.EM_ARCANE_SHIELD ) < 1) return;
		Buff.affect( hero, ArcaneShieldTracker.class ).onWandUsed( hero );
	}

	/** 实际魔法伤害回调（MagicBoostFuncs.onVictimTookActualDamage）。 */
	public static void onHeroMagicActualDamage( Hero hero, int actual ){
		if (hero == null || actual <= 0 || !isEvilMage( hero )) return;
		if (hero.pointsInTalent( Talent.EM_ARCANE_SHIELD ) < 1) return;
		Buff.affect( hero, ArcaneShieldTracker.class ).onMagicDamage( actual );
	}

	/** 奥数护盾：3 回合统计窗口 + 冷却。 */
	public static class ArcaneShieldTracker extends Buff {

		public int windowLeft = 0;
		public int accumulated = 0;
		public int cooldown = 0;

		{
			revivePersists = true;
		}

		@Override
		public String name(){
			return "奥数护盾";
		}

		@Override
		public String toString(){
			return "奥数护盾";
		}

		public void onWandUsed( Hero hero ){
			if (cooldown > 0 || windowLeft > 0) return;
			if (hero.buff( ArcaneShield.class ) != null) return;
			windowLeft = 3;
			accumulated = 0;
		}

		public void onMagicDamage( int actual ){
			if (windowLeft > 0 && actual > 0){
				accumulated += actual;
			}
		}

		@Override
		public boolean act(){
			if (!(target instanceof Hero)){ detach(); return true; }
			Hero hero = (Hero) target;
			int pts = hero.pointsInTalent( Talent.EM_ARCANE_SHIELD );
			if (!isEvilMage( hero ) || pts < 1){
				detach();
				return true;
			}
			if (cooldown > 0) cooldown--;
			if (windowLeft > 0){
				windowLeft--;
				if (windowLeft <= 0){
					grant( hero, pts );
				}
			}
			spend( TICK );
			return true;
		}

		private void grant( Hero hero, int pts ){
			if (accumulated <= 0){
				accumulated = 0;
				return;
			}
			float pct = pts >= 4 ? 0.70f : (pts == 3 ? 0.45f : (pts == 2 ? 0.35f : 0.25f));
			int shield = Math.max( 1, Math.round( accumulated * pct ) );
			Buff.affect( hero, ArcaneShield.class ).setup( shield );
			cooldown = pts >= 3 ? 30 : (pts == 2 ? 35 : 40);
			GLog.p( "奥数护盾：获得 " + shield + " 点护盾" );
			accumulated = 0;
		}

		private static final String WINDOW = "window";
		private static final String ACC = "acc";
		private static final String CD = "cd";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( WINDOW, windowLeft );
			bundle.put( ACC, accumulated );
			bundle.put( CD, cooldown );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			windowLeft = bundle.getInt( WINDOW );
			accumulated = bundle.getInt( ACC );
			cooldown = bundle.getInt( CD );
		}
	}

	/** 奥数护盾：4 回合全额，之后每回合衰竭 5%（至少 2 点）。 */
	public static class ArcaneShield extends ShieldBuff {

		private int initial = 0;
		private int fullTurns = 4;

		{
			type = buffType.POSITIVE;
		}

		public void setup( int amount ){
			fullTurns = 4;
			setShield( Math.max( 1, amount ) );
			initial = shielding();
		}

		@Override
		public boolean act(){
			if (fullTurns > 0){
				fullTurns--;
			} else {
				int decay = Math.max( 2, Math.round( initial * 0.05f ) );
				decShield( decay );
			}
			if (shielding() <= 0){
				detach();
				return true;
			}
			spend( TICK );
			return true;
		}

		@Override
		public void fx( boolean on ){
			if (on){
				target.sprite.add( CharSprite.State.SHIELDED );
			} else if (target.buff( com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blocking.BlockBuff.class ) == null){
				target.sprite.remove( CharSprite.State.SHIELDED );
			}
		}

		@Override
		public int icon(){
			return BuffIndicator.ARMOR;
		}

		@Override
		public void tintIcon( Image icon ){
			icon.hardlight( 0.7f, 0.6f, 1f );
		}

		@Override
		public String iconTextDisplay(){
			return Integer.toString( shielding() );
		}

		@Override
		public String toString(){
			return "奥数护盾";
		}

		@Override
		public String name(){
			return "奥数护盾";
		}

		@Override
		public String desc(){
			int decay = Math.max( 2, Math.round( initial * 0.05f ) );
			return "护盾：" + shielding() + " 点\n"
					+ (fullTurns > 0 ? "全额持续：" + fullTurns + " 回合" : "每回合衰竭：" + decay + " 点");
		}

		private static final String INITIAL = "initial";
		private static final String FULL = "full";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( INITIAL, initial );
			bundle.put( FULL, fullTurns );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			initial = bundle.getInt( INITIAL );
			fullTurns = bundle.getInt( FULL );
		}
	}

	// ==================== 死亡弹幕：下回合齐射 ====================

	/** 魔弹增幅：额外魔弹数。 */
	public static int barrageBonusShots( int pts ){
		switch (pts){
			case 1: return 3;
			case 2: return 6;
			case 3: return 10;
			case 4: return 15;
			default: return 0;
		}
	}

	/** 魔弹增幅：死亡追踪范围（0 = 不追踪）。 */
	public static int barrageRetargetRange( int pts ){
		return pts >= 4 ? 7 : (pts == 3 ? 5 : (pts == 2 ? 3 : 0));
	}

	/** 下回合齐射调度 Buff。 */
	public static class DeathBarrageBuff extends Buff {

		private int targetId = -1;
		private int lastPos = -1;
		private int shots = 20;
		private int ampPts = 0;
		private int orbPts = 0;

		@Override
		public String name(){
			return "死亡弹幕";
		}

		@Override
		public String toString(){
			return "死亡弹幕";
		}

		public void setup( Char foe, int bolts, int ampPts, int orbPts ){
			this.targetId = foe == null ? -1 : foe.id();
			this.lastPos = foe == null ? -1 : foe.pos;
			this.shots = bolts;
			this.ampPts = ampPts;
			this.orbPts = orbPts;
		}

		@Override
		public boolean act(){
			if (!(target instanceof Hero)){
				detach();
				return true;
			}
			Hero hero = (Hero) target;
			if (!hero.isAlive()){
				detach();
				return true;
			}
			Char foe = Actor.findById( targetId ) instanceof Char ? (Char) Actor.findById( targetId ) : null;
			if (foe != null && (!foe.isAlive() || foe.alignment != Char.Alignment.ENEMY)){
				foe = null;
			}
			if (foe == null && ampPts >= 2){
				foe = findNearestVisibleEnemy( hero, lastPos >= 0 ? lastPos : hero.pos, barrageRetargetRange( ampPts ) );
			}
			if (foe == null){
				GLog.i( "死亡弹幕：目标已消失" );
				detach();
				return true;
			}
			new BarrageState( hero, foe, shots, ampPts, orbPts, lastPos ).fireNext();
			detach();
			return true;
		}

		@Override
		public int icon(){
			return BuffIndicator.NONE;
		}

		private static final String TARGET_ID = "target_id";
		private static final String LAST_POS = "last_pos";
		private static final String SHOTS = "shots";
		private static final String AMP = "amp";
		private static final String ORB = "orb";

		@Override
		public void storeInBundle( Bundle bundle ){
			super.storeInBundle( bundle );
			bundle.put( TARGET_ID, targetId );
			bundle.put( LAST_POS, lastPos );
			bundle.put( SHOTS, shots );
			bundle.put( AMP, ampPts );
			bundle.put( ORB, orbPts );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ){
			super.restoreFromBundle( bundle );
			targetId = bundle.getInt( TARGET_ID );
			lastPos = bundle.getInt( LAST_POS );
			shots = bundle.getInt( SHOTS );
			ampPts = bundle.getInt( AMP );
			orbPts = bundle.getInt( ORB );
		}
	}

	/** 死亡弹幕逐发齐射执行器（真实时间节拍，不占回合）。 */
	public static class BarrageState {

		private final Hero hero;
		private Char foe;
		private int shotsLeft;
		private final int ampPts;
		private final int orbPts;
		private int lastPos;
		private int shotIndex = 0;

		private EnergyOrbFx orb;
		private int orbDamage = 0;

		public BarrageState( Hero hero, Char foe, int shots, int ampPts, int orbPts, int lastPos ){
			this.hero = hero;
			this.foe = foe;
			this.shotsLeft = shots;
			this.ampPts = ampPts;
			this.orbPts = orbPts;
			this.lastPos = lastPos >= 0 ? lastPos : (foe != null ? foe.pos : hero.pos);
		}

		/** 发射下一发；每发之间用真实时间 0.04 秒节拍，保证逐发可见。 */
		public void fireNext(){
			if (hero == null || hero.sprite == null || hero.sprite.parent == null
					|| !hero.isAlive() || shotsLeft <= 0){
				cleanupOrb();
				return;
			}

			if (foe == null || !foe.isAlive()){
				if (ampPts >= 2){
					int origin = (foe != null && foe.pos >= 0) ? foe.pos : lastPos;
					Char next = findNearestVisibleEnemy( hero, origin, barrageRetargetRange( ampPts ) );
					if (next != null){
						cleanupOrb();
						foe = next;
						LegendArmorSound.play(hero, "m5_switch");
					} else {
						cleanupOrb();
						return;
					}
				} else {
					cleanupOrb();
					return;
				}
			}

			lastPos = foe.pos;
			fireBolt();
			shotsLeft--;

			if (shotsLeft <= 0){
				cleanupOrb();
				return;
			}
			//提高发射间隔：0.04s → 0.12s，避免弹幕糊成一条线
			Actor.scheduleRealtime( 0.12f, this::fireNext );
		}

		private void fireBolt(){
			//基础 1~3 + 当前法杖 7%/12% 法伤 + 30% 法术增幅；法阵 +法伤不逐发作用
			int[] range = barrageDamageRange( hero );
			int dmg = Random.IntRange( range[0], range[1] );

			boolean crit = false;
			float critChance = magicCritChance( hero );
			if (critChance > 0f && Random.Float() < critChance){
				crit = true;
				dmg = Math.round( dmg * 1.3f );	//每发暴击倍率固定 1.3
			}

			//八方向散射视觉：向外飞出一段距离后锁定目标；纯视觉，不参与伤害结算
			ScatterMissileFx.spawn( hero, foe, shotIndex % 8 );
			shotIndex++;
			if (!LegendArmorSound.bolt(hero, shotIndex - 1, shotsLeft == 1))
				Sample.INSTANCE.play( Assets.Sounds.ZAP, 0.6f, 1.15f );

			//伤害在发射时结算：目标在弹道飞行途中死亡/消失也不会影响本次结算，更不会空指针

			//Char.damage 在本工程返回 void：用 HP 差值取「实际掉血」
			int hpBefore = foe.HP;
			foe.damage( dmg, DEATH_BARRAGE_MAGIC );
			int actual = Math.max( 0, hpBefore - foe.HP );

			if (crit && foe.sprite != null){
				foe.sprite.showStatus( CharSprite.POSITIVE, "暴击!" );
				CritFx.show( foe, dmg, true );
				GLog.p( "死亡弹幕：法术暴击！" );
			}
			if (foe.sprite != null){
				foe.sprite.flash();
			}

			if (orbPts > 0 && actual > 0){
				handleOrb( actual );
			}
		}

		private void handleOrb( int actual ){
			orbDamage += actual;
			if (orb == null && foe.sprite != null){
				orb = new EnergyOrbFx( foe.sprite );
				LegendArmorSound.play(hero, "m5_orb");
				GameScene.effect( orb );
			}
			if (orb != null){
				orb.setDamage( orbDamage );
			}

			float threshold = orbPts >= 4 ? 0.16f : (orbPts == 3 ? 0.14f : (orbPts == 2 ? 0.12f : 0.10f));
			if (foe.HP < foe.HT * threshold){
				detonate();
			}
		}

		private void detonate(){
			if (orbDamage <= 0) return;
			float ratio = orbPts >= 3 ? 1f : (orbPts == 2 ? 0.70f : 0.50f);
			int det = Math.max( 1, Math.round( orbDamage * ratio ) );

			if (foe.pos >= 0){
				ExplosionArcaneFx.show( foe.pos );
				LegendArmorSound.play(hero, "m5_detonate");
			}
			foe.damage( det, DEATH_BARRAGE_MAGIC );

			if (orbPts >= 4 && foe.pos >= 0 && Dungeon.level != null){
				int splash = Math.max( 1, Math.round( det * 0.5f ) );
				for (int n : PathFinder.NEIGHBOURS8){
					int cell = foe.pos + n;
					if (!Dungeon.level.insideMap( cell )) continue;
					Char ch = Actor.findChar( cell );
					if (ch != null && ch != foe && ch.isAlive() && ch.alignment == Char.Alignment.ENEMY){
						ch.damage( splash, DEATH_BARRAGE_MAGIC );
					}
				}
				if (foe.sprite != null){
					CellEmitter.get( foe.pos ).burst( Speck.factory( Speck.STEAM ), 6 );
				}
			}

			GLog.p( "蓄爆：能量球引爆！造成 " + det + " 点魔法伤害" );
			cleanupOrb();
		}

		private void cleanupOrb(){
			if (orb != null){
				orb.putOut();
				orb = null;
			}
			orbDamage = 0;
		}
	}

	/** 在 origin 的 range 范围内寻找最近的可见敌人。 */
	public static Char findNearestVisibleEnemy( Hero hero, int origin, int range ){
		if (hero == null || Dungeon.level == null || range <= 0) return null;
		Char best = null;
		float bestDist = Float.MAX_VALUE;
		for (Char c : Actor.chars()){
			if (c == hero || !c.isAlive() || c.alignment != Char.Alignment.ENEMY) continue;
			if (!Dungeon.level.heroFOV[c.pos]) continue;
			if (Dungeon.level.distance( origin, c.pos ) > range) continue;
			float d = Dungeon.level.trueDistance( origin, c.pos );
			if (d < bestDist){
				bestDist = d;
				best = c;
			}
		}
		return best;
	}
}
