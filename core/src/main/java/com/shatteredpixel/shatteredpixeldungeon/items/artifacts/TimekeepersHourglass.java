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

package com.shatteredpixel.shatteredpixeldungeon.items.artifacts;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulBind;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.ClockSpinEffect;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.TimeClock;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.plants.Rotberry;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class TimekeepersHourglass extends Artifact {

	{
		image = ItemSpriteSheet.ARTIFACT_HOURGLASS;

		levelCap = 5;

		charge = 5+level();
		partialCharge = 0;
		chargeCap = 5+level();

		defaultAction = AC_ACTIVATE;
	}

	@Override
	public void resetForTrinity(int visibleLevel) {
		super.resetForTrinity(visibleLevel);
		charge = visibleLevel/2 - 1; //grants 4-10 turns of time freeze
	}

	public static final String AC_ACTIVATE = "ACTIVATE";

	/** 新增按钮「时间之钟」（永恒沙漏专属，玩家口径 2026-10-12）。 */
	public static final String AC_TIME_CLOCK = "TIME_CLOCK";

	//keeps track of generated sandbags.
	public int sandBags = 0;

	//=========== 永恒沙漏（时间领主掉落物·永恒化，玩家口径 2026-10-12） ============
	/**
	 * 被时间领主"永恒化"：名字改为「永恒沙漏」（橙色标题）+ 新增按钮「时间之钟」。
	 * 同时获得时间之钟的被动（每次上下楼记录位置+血量并产生镜像分身）与激活效果
	 * （传送至分身位置、血量恢复为分身血量；额外按消耗充能恢复 5% 已损生命值）。
	 * 记录源唯一性：沙漏永恒化与掉落时间之钟互斥（见 CONSENSUS §1.4）。
	 */
	public boolean eternal = false;

	/** 镜像分身记录（仅 eternal 时使用；机制与 TimeClock 相同）。 */
	public int mirrorDepth = -1;
	public int mirrorBranch = 0;
	public int mirrorPos = -1;
	public int mirrorHp = 0;
	public int mirrorTier = 0;

	/** 永恒化（时间领主击杀掉落时调用）；幂等。 */
	public void makeEternal( Hero hero ) {
		if (eternal) return;
		eternal = true;
		if (hero != null) {
			recordMirror( hero );
			//立即刷新分身视觉（BOSS层就地记录一次）
			TimeClock.refreshMirrorVisual();
		}
		GLog.p( Messages.get( this, "eternal_born" ) );
	}

	/** 记录当前层位置、血量与外观（永恒化瞬间、每次换层时调用）。 */
	public void recordMirror( Hero hero ) {
		mirrorDepth = Dungeon.depth;
		mirrorBranch = Dungeon.branch;
		mirrorPos = hero.pos;
		mirrorHp = hero.HP;
		mirrorTier = hero.tier();
	}

	public boolean hasMirrorRecord() {
		return mirrorDepth != -1 && mirrorPos >= 0 && mirrorHp > 0;
	}

	/** 永恒沙漏名称：永恒化后改名（橙色标题由 infoTitleColor 处理）。 */
	@Override
	public String name() {
		if (eternal) return Messages.get( this, "eternal_name" );
		return super.name();
	}

	@Override
	public int infoTitleColor() {
		return eternal ? 0xFF8C00 : -1;
	}

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		if (isEquipped( hero )
				&& !cursed
				&& hero.buff(MagicImmune.class) == null
				&& (charge > 0 || activeBuff != null)) {
			actions.add(AC_ACTIVATE);
		}
		//永恒沙漏：新增「时间之钟」按钮（充能 > 0 且装备时可用）
		if (eternal
				&& isEquipped( hero )
				&& !cursed
				&& hero.buff(MagicImmune.class) == null
				&& charge > 0) {
			actions.add(AC_TIME_CLOCK);
		}
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {

		super.execute(hero, action);

		//变怪物挑战·寄居蟹·缩壳：无法使用神器主动效果（装备/丢弃/投掷等基础动作不拦）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs.blocksArtifactAction( hero, action )){
			com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w( "缩壳状态：无法使用神器主动效果" );
			return;
		}
		if (hero.buff(MagicImmune.class) != null) return;

		if (action.equals(AC_ACTIVATE)){

			if (!isEquipped( hero ))        GLog.i( Messages.get(Artifact.class, "need_to_equip") );
			else if (activeBuff != null) {
				if (activeBuff instanceof timeStasis) { //do nothing
				} else {
					activeBuff.detach();
					GLog.i( Messages.get(this, "deactivate") );
				}
			} else if (charge <= 0)         GLog.i( Messages.get(this, "no_charge") );
			else if (cursed)                GLog.i( Messages.get(this, "cursed") );
			else GameScene.show(
						new WndOptions(new ItemSprite(this),
								Messages.titleCase(name()),
								Messages.get(this, "prompt"),
								Messages.get(this, "stasis"),
								Messages.get(this, "freeze")) {
							@Override
							protected void onSelect(int index) {
								if (index == 0) {
									GLog.i( Messages.get(TimekeepersHourglass.class, "onstasis") );
									GameScene.flash(0x80FFFFFF);
									Sample.INSTANCE.play(Assets.Sounds.TELEPORT);

									activeBuff = new timeStasis();
									Talent.onArtifactUsed(Dungeon.hero);
									activeBuff.attachTo(Dungeon.hero);
								} else if (index == 1) {

									//This might be really good...
									for (Mob mob : Dungeon.level.mobs.toArray( new Mob[0] )) {
										if (Dungeon.level.heroFOV[mob.pos]) {
											artifactProc(mob, visiblyUpgraded(), 1);
										}
									}

									GLog.i( Messages.get(TimekeepersHourglass.class, "onfreeze") );
									GameScene.flash(0x80FFFFFF);
									Sample.INSTANCE.play(Assets.Sounds.TELEPORT);

									Invisibility.dispel(Dungeon.hero);
									activeBuff = new timeFreeze();
									Talent.onArtifactUsed(Dungeon.hero);
									activeBuff.attachTo(Dungeon.hero);
									charge--;
									((timeFreeze)activeBuff).processTime(0f);
								}
							}
						}
				);
		}

		if (action.equals(AC_TIME_CLOCK)) {

			if (!isEquipped( hero ))                    GLog.i( Messages.get(Artifact.class, "need_to_equip") );
			else if (cursed)                            GLog.i( Messages.get(this, "cursed") );
			else if (charge <= 0)                       GLog.i( Messages.get(this, "no_charge") );
			else if (hero.buff( SoulBind.class ) != null) GLog.w( Messages.get(this, "time_clock_soul_bound") );
			else useTimeClock( hero );
		}
	}

	/**
	 * 「时间之钟」按钮效果（玩家口径 2026-10-12，CONSENSUS §1.4）：
	 *  1) 消耗全部充能；
	 *  2) 每消耗 1 层充能，恢复 5% 已损生命值（已损 = HT − HP，按"使用瞬间"取值，向上取整）；
	 *  3) 同时拥有时间之钟完整效果：有有效分身 → 传送至分身位置 + 血量恢复为分身血量（只回不退）；
	 *     位置失效/无记录时不传送、不报错（充能治疗照常）。
	 * 灵魂束缚期间不可用；充能 ≤ 0 时按钮不显示。
	 */
	private void useTimeClock( Hero hero ) {
		int used = charge;
		int missing = Math.max( 0, hero.HT - hero.HP );   //"使用瞬间"的已损生命值

		//1) 消耗全部充能
		charge = 0;
		partialCharge = 0;
		updateQuickslot();

		//2) 时间之钟完整效果：有有效分身则传送 + 血量恢复为分身血量（只回不退）
		TimeClock.MirrorRecord rec = TimeClock.findRecord();
		boolean teleported = false;
		if (rec != null) {
			TimeClock.teleportToMirror( hero, rec.pos, rec.hp );
			teleported = true;
		} else if (hero.sprite != null && hero.sprite.parent != null) {
			//无分身：仅治疗时也播"时间回流"演出（时钟旋转）
			GameScene.effect( new ClockSpinEffect( hero.sprite.center().x, hero.sprite.center().y ) );
		}
		Talent.onArtifactUsed( hero );

		//3) 充能治疗：每层充能恢复 5% 已损生命值（向上取整）
		int heal = (int)Math.ceil( missing * 0.05f * used );
		if (heal > 0) {
			int target = Math.min( hero.HT, hero.HP + heal );
			int real = target - hero.HP;
			if (real > 0) {
				hero.HP = target;
				if (hero.sprite != null) {
					hero.sprite.showStatus( CharSprite.POSITIVE, "+" + real );
				}
			}
		}

		GLog.p( Messages.get( this, teleported ? "time_clock_used" : "time_clock_used_no_mirror", used ) );
		hero.spendAndNext( 1f );
	}

	@Override
	public void activate(Char ch) {
		super.activate(ch);
		if (activeBuff != null)
			activeBuff.attachTo(ch);
	}

	@Override
	public boolean doUnequip(Hero hero, boolean collect, boolean single) {
		if (super.doUnequip(hero, collect, single)){
			if (activeBuff != null){
				activeBuff.detach();
				activeBuff = null;
			}
			return true;
		} else
			return false;
	}

	@Override
	protected ArtifactBuff passiveBuff() {
		return new hourglassRecharge();
	}
	
	@Override
	public void charge(Hero target, float amount) {
		if (charge < chargeCapWithAffix() && !cursed && target.buff(MagicImmune.class) == null){
			partialCharge += 0.25f*amount;
			while (partialCharge >= 1){
				partialCharge--;
				charge++;
			}
			if (charge >= chargeCapWithAffix()){
				partialCharge = 0;
			}
			updateQuickslot();
		}
	}

	@Override
	public Item upgrade() {
		chargeCap+= 1;

		//for artifact transmutation.
		while (level()+1 > sandBags)
			sandBags ++;

		return super.upgrade();
	}

	@Override
	public String desc() {
		String desc = super.desc();

		if (isEquipped( Dungeon.hero )){
			if (!cursed) {
				if (level() < levelCap )
					desc += "\n\n" + Messages.get(this, "desc_hint");

			} else
				desc += "\n\n" + Messages.get(this, "desc_cursed");
		}

		//永恒沙漏：追加「时间之钟」按钮说明（新增功能需可发现；玩家口径 2026-10-12）
		if (eternal) {
			desc += "\n\n" + Messages.get(this, "desc_eternal");
		}
		return desc;
	}


	private static final String SANDBAGS =  "sandbags";
	private static final String BUFF =      "buff";
	private static final String ETERNAL =   "eternal";
	private static final String MIRROR_DEPTH  = "mirror_depth";
	private static final String MIRROR_BRANCH = "mirror_branch";
	private static final String MIRROR_POS    = "mirror_pos";
	private static final String MIRROR_HP     = "mirror_hp";
	private static final String MIRROR_TIER   = "mirror_tier";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle(bundle);
		bundle.put( SANDBAGS, sandBags );
		bundle.put( ETERNAL, eternal );
		bundle.put( MIRROR_DEPTH, mirrorDepth );
		bundle.put( MIRROR_BRANCH, mirrorBranch );
		bundle.put( MIRROR_POS, mirrorPos );
		bundle.put( MIRROR_HP, mirrorHp );
		bundle.put( MIRROR_TIER, mirrorTier );

		if (activeBuff != null)
			bundle.put( BUFF , activeBuff );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle(bundle);
		sandBags = bundle.getInt( SANDBAGS );
		//旧档无这些键：缺省 = 未永恒化、无分身记录（安全）
		eternal = bundle.contains( ETERNAL ) && bundle.getBoolean( ETERNAL );
		mirrorDepth = bundle.contains( MIRROR_DEPTH ) ? bundle.getInt( MIRROR_DEPTH ) : -1;
		mirrorBranch = bundle.contains( MIRROR_BRANCH ) ? bundle.getInt( MIRROR_BRANCH ) : 0;
		mirrorPos = bundle.contains( MIRROR_POS ) ? bundle.getInt( MIRROR_POS ) : -1;
		mirrorHp = bundle.contains( MIRROR_HP ) ? bundle.getInt( MIRROR_HP ) : 0;
		mirrorTier = bundle.contains( MIRROR_TIER ) ? bundle.getInt( MIRROR_TIER ) : 0;

		//these buffs belong to hourglass, need to handle unbundling within the hourglass class.
		if (bundle.contains( BUFF )){
			Bundle buffBundle = bundle.getBundle( BUFF );

			if (buffBundle.contains( timeFreeze.PRESSES ))
				activeBuff = new timeFreeze();
			else
				activeBuff = new timeStasis();

			activeBuff.restoreFromBundle(buffBundle);
		}
	}

	public class hourglassRecharge extends ArtifactBuff {
		@Override
		public boolean act() {

			if (charge < chargeCapWithAffix()
					&& !cursed
					&& target.buff(MagicImmune.class) == null
					&& Regeneration.regenOn()) {
				//90 turns to charge at full, 60 turns to charge at 0/10
				float chargeGain = 1 / (90f - (chargeCap - charge)*3f);
				chargeGain *= RingOfEnergy.artifactChargeMultiplier(target);
				partialCharge += chargeGain;

				while (partialCharge >= 1) {
					partialCharge --;
					charge ++;

					if (charge == chargeCapWithAffix()){
						partialCharge = 0;
					}
				}
			} else if (cursed && Random.Int(10) == 0)
				((Hero) target).spend( TICK );

			updateQuickslot();

			spend( TICK );

			return true;
		}
	}

	public class timeStasis extends ArtifactBuff {
		
		{
			type = buffType.POSITIVE;
			actPriority = BUFF_PRIO-3; //acts after all other buffs, so they are prevented
		}

		@Override
		public boolean attachTo(Char target) {

			if (super.attachTo(target)) {

				Invisibility.dispel();

				int usedCharge = Math.min(charge, 2);
				//buffs always act last, so the stasis buff should end a turn early.
				spend(5*usedCharge);

				//shouldn't punish the player for going into stasis frequently
				Hunger hunger = Buff.affect(target, Hunger.class);
				if (hunger != null && !hunger.isStarving()) {
					hunger.satisfy(5 * usedCharge);
				}

				charge -= usedCharge;

				target.invisible++;
				target.paralysed++;
				target.next();

				updateQuickslot();

				if (Dungeon.hero != null) {
					Dungeon.observe();
				}

				return true;
			} else {
				return false;
			}
		}

		@Override
		public boolean act() {
			detach();
			return true;
		}

		@Override
		public void detach() {
			if (target.invisible > 0) target.invisible--;
			if (target.paralysed > 0) target.paralysed--;
			super.detach();
			activeBuff = null;
			Dungeon.observe();
		}

		@Override
		public void fx(boolean on) {
			if (on) target.sprite.add( CharSprite.State.PARALYSED );
			else {
				if (target.paralysed == 0) target.sprite.remove( CharSprite.State.PARALYSED );
				if (target.invisible == 0) target.sprite.remove( CharSprite.State.INVISIBLE );
			}
		}
	}

	public class timeFreeze extends ArtifactBuff {
		
		{
			type = buffType.POSITIVE;
		}

		float turnsToCost = 2f;

		ArrayList<Integer> presses = new ArrayList<>();

		public void processTime(float time){
			turnsToCost -= time;

			//use 1/1,000 to account for rounding errors
			while (turnsToCost < -0.001f){
				turnsToCost += 2f;
				charge --;
			}

			updateQuickslot();

			//时停反制（2026-10-29）：冻结期间的每次玩家行动都通报克苏鲁，行动 2 次即挣脱。
			//放在 detach 之前，否则第 2 次行动结束时 buff 已被移除、通报丢失。
			if (time > 0f && target != null) {
				com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cthulhu c =
						com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cthulhu.find( Dungeon.level );
				if (c != null) c.onPlayerTimeStopAction();
			}

			if (charge < 0 || charge == 0 && turnsToCost <= 0){
				charge = 0;
				//BOSS 挣脱时已在 onPlayerTimeStopAction 里强制解除，这里避免二次 detach（会多推一次 hero.next()）
				if (target != null && target.buff( timeFreeze.class ) == this) detach();
			}

		}

		public void setDelayedPress(int cell){
			if (!presses.contains(cell))
				presses.add(cell);
		}

		public void triggerPresses(){
			ArrayList<Integer> toTrigger = presses;
			presses = new ArrayList<>();
			Actor.add(new Actor() {
				{
					actPriority = VFX_PRIO;
				}

				@Override
				protected boolean act() {
					for (int cell : toTrigger){
						Plant p = Dungeon.level.plants.get(cell);
						if (p != null){
							p.trigger();
						}
						Trap t = Dungeon.level.traps.get(cell);
						if (t != null){
							t.trigger();
						}
					}
					Actor.remove(this);
					return true;
				}
			});
		}

		public void disarmPresses(){
			for (int cell : presses){
				Plant p = Dungeon.level.plants.get(cell);
				if (p != null && !(p instanceof Rotberry)) {
					Dungeon.level.uproot(cell);
				}
				Trap t = Dungeon.level.traps.get(cell);
				if (t != null && t.disarmedByActivation) {
					t.disarm();
				}
			}

			presses = new ArrayList<>();
		}

		@Override
		public void detach(){
			updateQuickslot();
			super.detach();
			activeBuff = null;
			triggerPresses();
			target.next();
		}

		@Override
		public void fx(boolean on) {
			if (!(target instanceof Hero)) return;
			Emitter.freezeEmitters = on;
			if (on){
				for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
					if (mob.sprite != null) mob.sprite.add(CharSprite.State.PARALYSED);
				}
			} else {
				for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
					if (mob.paralysed <= 0) mob.sprite.remove(CharSprite.State.PARALYSED);
				}
			}
		}

		@Override
		public int icon() {
			return BuffIndicator.TIME;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(1f, 0.5f, 0);
		}

		@Override
		public float iconFadePercent() {
			return Math.max(0, (2f - turnsToCost) / 2f);
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString((int)(turnsToCost + 0.001f));
		}

		@Override
		public String desc() {
			return Messages.get(this, "desc", Messages.decimalFormat("#.##", Math.max(0, turnsToCost)));
		}

		private static final String PRESSES = "presses";
		private static final String TURNSTOCOST = "turnsToCost";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);

			int[] values = new int[presses.size()];
			for (int i = 0; i < values.length; i ++)
				values[i] = presses.get(i);
			bundle.put( PRESSES , values );

			bundle.put( TURNSTOCOST , turnsToCost);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);

			int[] values = bundle.getIntArray( PRESSES );
			for (int value : values)
				presses.add(value);

			turnsToCost = bundle.getFloat( TURNSTOCOST );
		}
	}

	public static class sandBag extends Item {

		{
			image = ItemSpriteSheet.SANDBAG;
		}

		@Override
		public boolean doPickUp(Hero hero, int pos) {
			Catalog.setSeen(getClass());
			Statistics.itemTypesDiscovered.add(getClass());
			TimekeepersHourglass hourglass = hero.belongings.getItem( TimekeepersHourglass.class );
			if (hourglass != null && !hourglass.cursed) {
				hourglass.upgrade();
				Catalog.countUses(hourglass.getClass(), 2);
				Sample.INSTANCE.play( Assets.Sounds.DEWDROP );
				if (hourglass.level() == hourglass.levelCap)
					GLog.p( Messages.get(this, "maxlevel") );
				else
					GLog.i( Messages.get(this, "levelup") );
				GameScene.pickUp(this, pos);
				hero.spendAndNext(pickupDelay());
				return true;
			} else {
				GLog.w( Messages.get(this, "no_hourglass") );
				return false;
			}
		}

		@Override
		public int value() {
			return 30;
		}

		@Override
		public boolean isUpgradable() {
			return false;
		}

		@Override
		public boolean isIdentified() {
			return true;
		}
	}


}
