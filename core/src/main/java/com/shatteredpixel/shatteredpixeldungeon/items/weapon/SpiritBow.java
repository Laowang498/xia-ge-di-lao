/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RevealedArea;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.AttackPower;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.huntress.NaturesPower;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfSharpshooting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Blindweed;
import com.shatteredpixel.shatteredpixeldungeon.plants.Firebloom;
import com.shatteredpixel.shatteredpixeldungeon.plants.Icecap;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sorrowmoss;
import com.shatteredpixel.shatteredpixeldungeon.plants.Stormvine;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.HashSet;

@SuppressWarnings({"rawtypes"})
public class SpiritBow extends Weapon {
	
	public static final String AC_SHOOT		= "SHOOT";
	
	{
		image = ItemSpriteSheet.SPIRIT_BOW;
		
		defaultAction = AC_SHOOT;
		usesTargeting = true;
		
		unique = true;
		bones = false;
	}
	
	public boolean sniperSpecial = false;
	public float sniperSpecialBonusDamage = 0f;
	
	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.remove(AC_EQUIP);
		actions.add(AC_SHOOT);
		return actions;
	}
	
	@Override
	public void execute(Hero hero, String action) {
		
		super.execute(hero, action);
		
		if (action.equals(AC_SHOOT)) {
			
			curUser = hero;
			curItem = this;
			GameScene.selectCell( shooter );
			
		}
	}

	private static Class[] harmfulPlants = new Class[]{
			Blindweed.class, Firebloom.class, Icecap.class, Sorrowmoss.class,  Stormvine.class
	};

	@Override
	public int proc(Char attacker, Char defender, int damage) {

		if (attacker.buff(NaturesPower.naturesPowerTracker.class) != null && !sniperSpecial){

			Actor.add(new Actor() {
				{
					actPriority = VFX_PRIO;
				}

				@SuppressWarnings({"unchecked"})
				@Override
				protected boolean act() {

					if (Random.Int(12) < ((Hero)attacker).pointsInTalent(Talent.NATURES_WRATH)){
						Plant plant = (Plant) Reflection.newInstance(Random.element(harmfulPlants));
						plant.pos = defender.pos;
						plant.activate( defender.isAlive() ? defender : null );
					}

					if (!defender.isAlive()){
						NaturesPower.naturesPowerTracker tracker = attacker.buff(NaturesPower.naturesPowerTracker.class);
						if (tracker != null){
							tracker.extend(((Hero) attacker).pointsInTalent(Talent.WILD_MOMENTUM));
						}
					}

					Actor.remove(this);
					return true;
				}
			});

		}

		return super.proc(attacker, defender, damage);
	}

	//强化石·女猎手方向2【艺术家】：灵能弓显示为大狙（名称/图标替换，武器本体与机制不变）
	@Override
	public String name() {
		if (com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs.isArtist( Dungeon.hero )){
			return Messages.get( SpiritBow.class, "artist_name" );
		}
		return super.name();
	}

	@Override
	public int image() {
		if (com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs.isArtist( Dungeon.hero )){
			return ItemSpriteSheet.BIG_SNIPER;
		}
		return super.image();
	}

	@Override
	public String info() {
		String info = super.info();
		
		//词条挑战·装备描述统一化（T5）：该行数值改为「实际伤害」
		//（鉴定后：基础掷点 + 全部攻击力加成，与射击结算同源；未鉴定：0 级基础数值）
		int dmgMin, dmgMax;
		if (isIdentified()){
			dmgMin = Math.round(augment.damageFactor(min()));
			dmgMax = Math.round(augment.damageFactor(max()));
			int[] total = AttackPower.totalFrom(this, Dungeon.hero, AttackPower.Scope.THROWN, dmgMin, dmgMax);
			if (total != null){
				dmgMin = total[0];
				dmgMax = total[1];
			}
		} else {
			dmgMin = Math.round(augment.damageFactor(min(0)));
			dmgMax = Math.round(augment.damageFactor(max(0)));
		}

		info += "\n\n" + Messages.get( SpiritBow.class, "stats",
				dmgMin, dmgMax, STRReq());
		
		if (STRReq() > Dungeon.hero.STR()) {
			info += " " + Messages.get(Weapon.class, "too_heavy");
		} else if (Dungeon.hero.STR() > STRReq()){
			info += " " + Messages.get(Weapon.class, "excess_str", Dungeon.hero.STR() - STRReq());
		}
		
		switch (augment) {
			case SPEED:
				info += "\n\n" + Messages.get(Weapon.class, "faster");
				break;
			case DAMAGE:
				info += "\n\n" + Messages.get(Weapon.class, "stronger");
				break;
			case NONE:
		}

		if (enchantment != null && (cursedKnown || !enchantment.curse())){
			info += "\n\n" + Messages.capitalize(Messages.get(Weapon.class, "enchanted", enchantment.name()));
			if (enchantHardened) info += " " + Messages.get(Weapon.class, "enchant_hardened");
			info += " " + enchantment.desc();
		} else if (enchantHardened){
			info += "\n\n" + Messages.get(Weapon.class, "hardened_no_enchant");
		}
		
		if (cursed && isEquipped( Dungeon.hero )) {
			info += "\n\n" + Messages.get(Weapon.class, "cursed_worn");
		} else if (cursedKnown && cursed) {
			info += "\n\n" + Messages.get(Weapon.class, "cursed");
		} else if (!isIdentified() && cursedKnown){
			info += "\n\n" + Messages.get(Weapon.class, "not_cursed");
		}
		
		info += "\n\n" + Messages.get(MissileWeapon.class, "distance");
		
		//词条挑战：鉴定后追加词条行（SpiritBow 直接继承 Weapon，需自行追加，
		//与 MeleeWeapon/MissileWeapon 的口径一致，否则弓上的词条不会显示）
		String affixLines = affixInfo();
		if (!affixLines.equals("")) info += "\n\n" + affixLines;
		
		return info;
	}
	
	@Override
	public int STRReq(int lvl) {
		return STRReq(1, lvl); //tier 1
	}
	
	@Override
	public int min(int lvl) {
		int dmg = 1 + Dungeon.hero.lvl/5
				+ RingOfSharpshooting.levelDamageBonus(Dungeon.hero)
				+ (curseInfusionBonus ? 1 + Dungeon.hero.lvl/30 : 0)
				//强化石·女猎手艺术家「4的艺术」：溢出攻速转化的攻击力
				+ com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs.artistOverflowBonus( Dungeon.hero );
		return Math.max(0, dmg);
	}

	@Override
	public int max(int lvl) {
		int dmg = 6 + (int)(Dungeon.hero.lvl/2.5f)
				+ 2*RingOfSharpshooting.levelDamageBonus(Dungeon.hero)
				+ (curseInfusionBonus ? 2 + Dungeon.hero.lvl/15 : 0)
				//强化石·女猎手艺术家「4的艺术」：溢出攻速转化的攻击力
				+ com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs.artistOverflowBonus( Dungeon.hero );
		return Math.max(0, dmg);
	}

	@Override
	public int targetingPos(Hero user, int dst) {
		return knockArrow().targetingPos(user, dst);
	}
	
	private int targetPos;
	
	@Override
	public int damageRoll(Char owner) {
		int damage = augment.damageFactor(super.damageRoll(owner));
		
		if (owner instanceof Hero) {
			int exStr = ((Hero)owner).STR() - STRReq();
			if (exStr > 0) {
				damage += Hero.heroDamageIntRange( 0, exStr );
			}
		}

		if (sniperSpecial){
			damage = Math.round(damage * (1f + sniperSpecialBonusDamage));

			switch (augment){
				case NONE:
					damage = Math.round(damage * 0.667f);
					break;
				case SPEED:
					damage = Math.round(damage * 0.5f);
					break;
				case DAMAGE:
					//as distance increases so does damage, capping at 3x:
					//1.20x|1.35x|1.52x|1.71x|1.92x|2.16x|2.43x|2.74x|3.00x
					int distance = Dungeon.level.distance(owner.pos, targetPos) - 1;
					float multiplier = Math.min(3f, 1.2f * (float)Math.pow(1.125f, distance));
					damage = Math.round(damage * multiplier);
					break;
			}
		}
		
		return damage;
	}
	
	@Override
	protected float baseDelay(Char owner) {
		if (sniperSpecial){
			switch (augment){
				case NONE: default:
					return 0f;
				case SPEED:
					return 1f;
				case DAMAGE:
					return 2f;
			}
		} else{
			return super.baseDelay(owner);
		}
	}

	@Override
	protected float speedMultiplier(Char owner) {
		float speed = super.speedMultiplier(owner);
		if (owner.buff(NaturesPower.naturesPowerTracker.class) != null){
			// +33% speed to +50% speed, depending on talent points
			speed += ((8 + ((Hero)owner).pointsInTalent(Talent.GROWING_POWER)) / 24f);
		}
		return speed;
	}

	@Override
	public int level() {
		int level = Dungeon.hero == null ? 0 : Dungeon.hero.lvl/5;
		if (curseInfusionBonus) level += 1 + level/6;
		return level;
	}

	@Override
	public int buffedLvl() {
		//level isn't affected by buffs/debuffs
		return level();
	}
	
	@Override
	public boolean isUpgradable() {
		return false;
	}
	
	public SpiritArrow knockArrow(){
		return new SpiritArrow();
	}
	
	public class SpiritArrow extends MissileWeapon {
		
		{
			image = ItemSpriteSheet.SPIRIT_ARROW;

			hitSound = Assets.Sounds.HIT_ARROW;

			setID = 0;
		}

		@Override
		public ArrayList<String> actions(Hero hero) {
			return new ArrayList<>();
		}

		@Override
		public String defaultAction() {
			return null;
		}

		@Override
		public int defaultQuantity() {
			return 1;
		}

		@Override
		public Emitter emitter() {
			if (Dungeon.hero.buff(NaturesPower.naturesPowerTracker.class) != null && !sniperSpecial){
				Emitter e = new Emitter();
				e.pos(5, 5);
				e.fillTarget = false;
				e.pour(LeafParticle.GENERAL, 0.01f);
				return e;
			} else {
				return super.emitter();
			}
		}

		//强化石·女猎手：本次箭伤害倍率（穿透灵能箭 50/60/70/80% 用；瞬态不入档）
		public float pierceDamageScale = 1f;

		//本次箭是否由狙击标记射出（瞬态不入档）：用于兜底复位 sniperSpecial
		public transient boolean markShot = false;

		//女猎手传说皮肤：本次射击是否为艺术家「4 的艺术」第 4 击（瞬态不入档）
		public transient boolean artistFourth = false;

		/** 传说皮肤下，飞行中的箭矢显示为左轮子弹；物品图标本身不改 */
		@Override
		public int image() {
			if (Dungeon.hero != null
					&& Dungeon.hero.heroClass == HeroClass.HUNTRESS
					&& HeroSkin.huntressLegendEquipped()){
				return ItemSpriteSheet.REVOLVER_BULLET;
			}
			return super.image();
		}

		@Override
		public int damageRoll(Char owner) {
			int dmg = SpiritBow.this.damageRoll(owner);
			if (pierceDamageScale != 1f){
				dmg = Math.round( dmg * pierceDamageScale );
			}
			return dmg;
		}
		
		@Override
		public boolean hasEnchant(Class<? extends Enchantment> type, Char owner) {
			return SpiritBow.this.hasEnchant(type, owner);
		}
		
		@Override
		public int proc(Char attacker, Char defender, int damage) {
			return SpiritBow.this.proc(attacker, defender, damage);
		}
		
		@Override
		public float delayFactor(Char user) {
			return SpiritBow.this.delayFactor(user);
		}
		
		@Override
		public float accuracyFactor(Char owner, Char target) {
			if (sniperSpecial && SpiritBow.this.augment == Augment.DAMAGE){
				return Float.POSITIVE_INFINITY;
			} else {
				return super.accuracyFactor(owner, target);
			}
		}
		
		@Override
		public int STRReq(int lvl) {
			return SpiritBow.this.STRReq();
		}

		@Override
		protected void onThrow( int cell ) {
			//强化石·女猎手方向1【灵能箭】：箭雨期间武装的下次射击 → 穿透灵能箭
			if (curUser == Dungeon.hero
					&& curUser.buff( com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs.SpiritPierceTracker.class ) != null){
				com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs.SpiritPierceTracker tracker =
						curUser.buff( com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs.SpiritPierceTracker.class );
				float dmgScale = tracker.dmgScale();
				float procScale = tracker.procScale();
				tracker.detach();
				spiritPierceShot( cell, dmgScale, procScale );
				//狙击特殊状态必须在所有出箭路径上清空，否则会永久残留在弓上（之后每箭都按狙击特殊结算）
				if (sniperSpecial && SpiritBow.this.augment != Augment.SPEED){
					sniperSpecial = false;
					sniperSpecialBonusDamage = 0f;
				}
				return;
			}

			Char enemy = Actor.findChar( cell );
			if (enemy == null || enemy == curUser) {
				parent = null;
				Splash.at( cell, 0xCC99FFFF, 1 );
				//落点为空（目标移动/被击杀/被墙挡）时同样要清空狙击特殊，
				//否则 sniperSpecial 与加成会永久残留在弓上，之后每一箭都按狙击特殊结算（大狙形态尤其明显）
				if (sniperSpecial && SpiritBow.this.augment != Augment.SPEED){
					sniperSpecial = false;
					sniperSpecialBonusDamage = 0f;
				}
			} else {
				if (!curUser.shoot( enemy, this )) {
					Splash.at(cell, 0xCC99FFFF, 1);
				} else {
					//弱效穿透（投掷物专属附魔）：箭命中后沿直线穿透
					//（hasEnchant 已共享弓本体的附魔；与词条穿透共享同一条链）
					pierceThrough( cell );
				}
				if (sniperSpecial && SpiritBow.this.augment != Augment.SPEED){
					sniperSpecial = false;
					sniperSpecialBonusDamage = 0f;
				}
			}
		}

		/**
		 * 强化石·女猎手方向1【灵能箭】：穿透灵能箭。
		 * 沿射线穿透敌人和墙壁直至地图边缘，对路径上所有敌人各射一箭（独立命中判定），
		 * 伤害 = 弓面板 × dmgScale（50/60/70/80%），攻击特效按 procScale（0/30/40/50%）衰减
		 * （以附魔造成的伤害增量缩放近似；独立施加的持续类特效不缩放）。
		 * protected：强化灵能弓 EnhancedArrow 需复用（主箭命中灵能箭武装时同样转换穿透）。
		 */
		protected void spiritPierceShot( int cell, float dmgScale, float procScale ){
			Ballistica b = new Ballistica( curUser.pos, cell, Ballistica.WONT_STOP );
			int endCell = b.collisionPos >= 0 ? b.collisionPos : cell;

			throwSound();
			curUser.sprite.zap( cell );
			curUser.busy();

			//视觉：一支发光灵能箭飞向射线终点（地图边缘）
			MissileSprite m = ((MissileSprite) curUser.sprite.parent.recycle( MissileSprite.class ));
			m.reset( curUser.sprite, endCell, this, null );
			m.hardlight( 0.8f, 0.6f, 1f );

			//结算：路径上所有敌方单位（穿透敌人与墙壁，直到地图边缘）
			HashSet<Integer> seen = new HashSet<>();
			ArrayList<Char> targets = new ArrayList<>();
			for (int p : b.path){
				Char ch = Actor.findChar( p );
				if (ch != null && ch != curUser && ch.alignment == Char.Alignment.ENEMY
						&& !seen.contains( ch.id() )){
					seen.add( ch.id() );
					targets.add( ch );
				}
			}

			for (final Char ch : targets){
				if (!ch.isAlive()) continue;
				//独立命中判定 + 伤害按比例缩放 + 攻击特效按比例衰减
				SpiritBow.SpiritArrow shot = new SpiritArrow() {
					@Override
					public int proc( Char attacker, Char defender, int damage ) {
						int before = damage;
						int after = super.proc( attacker, defender, damage );
						return after + Math.round( Math.max( 0, after - before ) * procScale );
					}
				};
				shot.pierceDamageScale = dmgScale;
				if (!curUser.shoot( ch, shot )){
					Splash.at( ch.pos, 0xCC99FFFF, 1 );
				}
			}

			curUser.spendAndNext( castDelay( curUser, cell ) );
		}

		@Override
		public Item split(int amount) {
			return null;
		}

		@Override
		public void throwSound() {
			//强化石·女猎手艺术家：大狙形态播专属枪声；其余播灵能弓音效
			if (com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs.isArtist( Dungeon.hero )){
				Sample.INSTANCE.play( Assets.Sounds.ATK_SNIPER, 1f, Random.Float(0.92f, 1.08f) );
			} else {
				Sample.INSTANCE.play( Assets.Sounds.ATK_SPIRITBOW, 1, Random.Float(0.87f, 1.15f) );
			}
		}

		int flurryCount = -1;
		Actor flurryActor = null;

		/**
		 * 供特效附加箭（追加打击副箭等）结算使用：设置使用者并直接结算落点。
		 * onThrow 为 protected、curUser 为 Item 的 protected 静态字段，外部包无法直接调用/赋值。
		 * 不消耗回合（cast 流程不经过，副箭为免费箭）。
		 */
		public void resolveBonusShot( Hero user, int cell ){
			curUser = user;
			onThrow( cell );
		}

		@Override
		public void cast(final Hero user, final int dst) {
			//女猎手传说皮肤：出箭时记录本次是否为艺术家第 4 击（弹道红尾/音效用）
			artistFourth = com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs
					.isArtistCritArmed();
			//狙击特殊为一次性状态：只有标记射出的箭（markShot）允许携带。
			//若标记箭被擒抱/投掷拦截等路径吞掉，残留状态会让之后每箭 baseDelay=0（射箭不耗时间），
			//这里在普通出箭入口统一复位，作为所有异常路径的兜底。
			if (sniperSpecial && !markShot){
				sniperSpecial = false;
				sniperSpecialBonusDamage = 0f;
			}
			//滑溜诅咒（投掷物专属）：装备中射击有 25% 概率弓弦打滑、箭未射出
			//（hasEnchant 已共享弓本体的该诅咒；箭为虚拟物品不落地，回合照常消耗；
			//  连发（flurry）递归期间不重复判定，避免打断连发）
			if (flurryCount == -1
					&& !castNoTurnSpend
					&& user == Dungeon.hero && !spawnedForEffect
					&& hasEnchant( com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Slippery.class, user )
					&& Random.Float() < 0.25f){
				user.sprite.zap( user.pos );
				user.busy();
				GLog.n( Messages.get( MissileWeapon.class, "slippery_bow" ) );
				user.spendAndNext( castDelay( user, dst ) );
				return;
			}
			final int cell = throwPos( user, dst );
			SpiritBow.this.targetPos = cell;
			if (sniperSpecial && SpiritBow.this.augment == Augment.SPEED){
				if (flurryCount == -1) flurryCount = 3;
				
				final Char enemy = Actor.findChar( cell );
				
				if (enemy == null){
					if (user.buff(Talent.LethalMomentumTracker.class) != null){
						user.buff(Talent.LethalMomentumTracker.class).detach();
						user.next();
					} else {
						user.spendAndNext(castDelay(user, cell));
					}
					sniperSpecial = false;
					sniperSpecialBonusDamage = 0f;
					flurryCount = -1;

					if (flurryActor != null){
						flurryActor.next();
						flurryActor = null;
					}
					return;
				}

				QuickSlotButton.target(enemy);
				
				user.busy();
				
				throwSound();

				user.sprite.zap(cell);
				((MissileSprite) user.sprite.parent.recycle(MissileSprite.class)).
						reset(user.sprite,
								cell,
								this,
								new Callback() {
									@Override
									public void call() {
										if (enemy.isAlive()) {
											curUser = user;
											onThrow(cell);
										}

										flurryCount--;
										if (flurryCount > 0){
											Actor.add(new Actor() {

												{
													actPriority = VFX_PRIO-1;
												}

												@Override
												protected boolean act() {
													flurryActor = this;
													int target = QuickSlotButton.autoAim(enemy, SpiritArrow.this);
													if (target == -1) target = cell;
													cast(user, target);
													Actor.remove(this);
													return false;
												}
											});
											curUser.next();
										} else {
											if (user.buff(Talent.LethalMomentumTracker.class) != null){
												user.buff(Talent.LethalMomentumTracker.class).detach();
												user.next();
											} else {
												user.spendAndNext(castDelay(user, cell));
											}
											sniperSpecial = false;
											sniperSpecialBonusDamage = 0f;
											flurryCount = -1;
										}

										if (flurryActor != null){
											flurryActor.next();
											flurryActor = null;
										}
									}
								});
				
			} else {

				if (user.hasTalent(Talent.SEER_SHOT)
						&& !com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs.isArtist( user )
						&& user.buff(Talent.SeerShotCooldown.class) == null){
					int shotPos = throwPos(user, dst);
					if (Actor.findChar(shotPos) == null) {
						RevealedArea a = Buff.affect(user, RevealedArea.class, 5 * user.pointsInTalent(Talent.SEER_SHOT));
						a.depth = Dungeon.depth;
						a.branch = Dungeon.branch;
						a.pos = shotPos;
						Buff.affect(user, Talent.SeerShotCooldown.class, 20f);
					}
				}

				super.cast(user, dst);
			}
		}
	}
	
	private CellSelector.Listener shooter = new CellSelector.Listener() {
		@Override
		public void onSelect( Integer target ) {
			if (target != null) {
				knockArrow().cast(curUser, target);
			}
		}
		@Override
		public String prompt() {
			return Messages.get(SpiritBow.class, "prompt");
		}
	};
}
