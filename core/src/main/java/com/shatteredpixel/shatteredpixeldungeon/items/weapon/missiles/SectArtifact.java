/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 宗门神器：天狗子职业专属5阶投掷武器（天狗Boss机制完全复制版）。
 * - 飞镖（默认）：普通投掷，5~16伤害，每级+1~3；力量需求15；永不损耗
 * - 电手雷：完全复制 Tengu.ShockerAbility（落地ShockerBlob持续电击周围2格），
 *   数值改为 6~14 电伤（每级+1~3），冷却6回合
 * - 爆炸炸弹：完全复制 Tengu.BombAbility（落地3回合倒计时后6x6爆炸），
 *   数值改为 9~25 物理（每级+3~6），对自身50%伤害，冷却15回合
 * - 烟雾弹：参照 SmokeBomb（3x3烟雾持续4回合，敌失明，自身隐身），冷却20回合
 * - 该武器也能触发血滴子的天赋（去而往返/滋养等，由外部钩子按BloodChakram判定）
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SmokeScreen;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.watabou.utils.Callback;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSectArtifactModes;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class SectArtifact extends MissileWeapon {

	{
		image = ItemSpriteSheet.SECT_ARTIFACT; //宗门神器专属图标
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1.1f;

		tier = 5;
		sticky = false;
		baseUses = 100; //宗门神器永不损耗（>100视为无限）
		stackable = false;
		quantity = 1; //法杖类：无数量、永不扔完（命中/引爆后返回持有者）
	}

	//弹种
	public static final int MODE_DART   = 0; //飞镖（默认）
	public static final int MODE_ELEC   = 1; //电手雷
	public static final int MODE_BLAST  = 2; //爆炸炸弹
	public static final int MODE_SMOKE  = 3; //烟雾弹

	protected int mode = MODE_DART;

	{
		//初始弹种图标（物品格右上角小图标）：必须放在 mode 声明之后（实例初始化块按文本顺序执行）
		syncIcon();
	}

	/** 物品格右上角弹种小图标：随当前弹种刷新（快捷栏显示由调用方 updateQuickslot 一并刷新） */
	private void syncIcon(){
		switch (mode) {
			case MODE_ELEC:  icon = ItemSpriteSheet.Icons.SECT_MODE_ELEC;  break;
			case MODE_BLAST: icon = ItemSpriteSheet.Icons.SECT_MODE_BLAST; break;
			case MODE_SMOKE: icon = ItemSpriteSheet.Icons.SECT_MODE_SMOKE; break;
			default:         icon = ItemSpriteSheet.Icons.SECT_MODE_DART;  break;
		}
	}

	//投掷前的快捷栏槽位（投掷期间detach会清空槽位，返回时需恢复）
	private int qslot = -1;

	public static final String AC_SWITCH = "SWITCH";

	@Override
	public String switchAction() {
		return AC_SWITCH;   //可切换弹种（快捷栏连点触发，见 QuickSlotButton）
	}

	@Override
	public int switchTapCount() {
		//方案A：连点三下=切换弹种；连点两下保留原版投掷物逻辑（锁敌时对同一槽位连点自动瞄准投掷）
		return 3;
	}

	/** 快捷栏长按/右键：打开弹种选择窗口，不再弹出“替换快捷栏”选择器。 */
	@Override
	public boolean openQuickSlotSwitchWindow() {
		GameScene.show(new WndSectArtifactModes(this));
		return true;
	}

	/** 弹种选择窗口直接切到指定弹种；不消耗回合。 */
	public void setMode(int mode) {
		if (mode < MODE_DART || mode > MODE_SMOKE || this.mode == mode) {
			return;
		}
		this.mode = mode;
		syncIcon();
		GLog.i( Messages.get(this, "switch_to", modeName()) );
		updateQuickslot();
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_SWITCH);
		return actions;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (action.equals(AC_SWITCH)) {
			return Messages.upperCase(Messages.get(this, "switch_name"));
		}
		return super.actionName(action, hero);
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);

		if (action.equals(AC_SWITCH)) {
			//切换弹种：飞镖→电→爆炸→烟雾→飞镖
			mode = (mode + 1) % 4;
			syncIcon();
			GLog.i( Messages.get(this, "switch_to", modeName()) );
			updateQuickslot();
			//切换不消耗回合
		}
	}

	public int mode() {
		return mode;
	}

	public String modeName() {
		switch (mode) {
			case MODE_ELEC:  return Messages.get(this, "mode_elec");
			case MODE_BLAST: return Messages.get(this, "mode_blast");
			case MODE_SMOKE: return Messages.get(this, "mode_smoke");
			default:         return Messages.get(this, "mode_dart");
		}
	}

	@Override
	public int min(int lvl) {
		lvl = Math.max(0, lvl);
		//飞镖：5~16（每级 +1）；电手雷/爆炸炸弹：返回各自的确定性伤害区间
		switch (mode) {
			case MODE_ELEC:  return elecMin(lvl);
			case MODE_BLAST: return blastMin(lvl);
			default:         return 5 + lvl;
		}
	}

	@Override
	public int max(int lvl) {
		lvl = Math.max(0, lvl);
		switch (mode) {
			case MODE_ELEC:  return elecMax(lvl);
			case MODE_BLAST: return blastMax(lvl);
			default:         return 16 + 3 * lvl;
		}
	}

	//=============== 电手雷/爆炸炸弹 确定性伤害区间（与 showDamage/升级界面一致） ===============

	//电手雷：6~14 基础，每级最小+1/最大+3
	public int elecMin(int lvl) {
		return 6 + Math.max(0, lvl);
	}
	public int elecMax(int lvl) {
		return 14 + 3 * Math.max(0, lvl);
	}

	//爆炸炸弹：9~25 基础，每级最小+3/最大+6；天狗[Z_BLAST]天赋加成并入
	public int blastMin(int lvl) {
		int min = 9 + 3 * Math.max(0, lvl);
		if (Dungeon.hero != null) {
			int pts = Dungeon.hero.pointsInTalent(Talent.Z_BLAST);
			if (pts == 1) min += 2;
			else if (pts == 2) min += 5;
			else if (pts == 3) min += 7;
		}
		return min;
	}
	public int blastMax(int lvl) {
		int max = 25 + 6 * Math.max(0, lvl);
		if (Dungeon.hero != null) {
			int pts = Dungeon.hero.pointsInTalent(Talent.Z_BLAST);
			if (pts == 1) max += 5;
			else if (pts == 2) max += 9;
			else if (pts == 3) max += 13;
		}
		return max;
	}

	@Override
	public int STRReq(int lvl) {
		//天狗职业使用力量需求降至10（法杖类武器）；其余职业仍为15
		if (Dungeon.hero != null && Dungeon.hero.subClass == HeroSubClass.TENGU) return 10;
		return 15;
	}

	//宗门神器无距离惩罚：命中精度不受距离影响（法杖类语义，抵消MissileWeapon的相邻/非相邻精度系数）
	@Override
	public float accuracyFactor(Char owner, Char target) {
		return super.accuracyFactor(owner, target) / adjacentAccFactor(owner, target);
	}

	//=============== 投掷行为 ===============

	//非飞镖模式视为区域效果弹种，投掷/命中时触发对应天狗机制
	public boolean isAreaMode() {
		return mode != MODE_DART;
	}

	//区域弹种掷向空地/自身时落地即引爆；飞镖模式掷向空地/自身时直接收回（均不落地不消耗）
	@Override
	protected void onThrow(int cell) {
		if (curUser instanceof Hero){
			Char enemy = Actor.findChar( cell );
			if (enemy == null || enemy == curUser){
				//区域弹种原地引爆、飞镖直接收回——均不落地不消耗
				if (isAreaMode()) detonate( (Hero) curUser, cell );
				returnToOwner();
				return;
			}
		}
		super.onThrow( cell );
	}

	//飞镖模式投掷弹道：改为天狗手里剑样式（TenguShuriken，SHURIKEN帧+2160转速），只改外观不改逻辑
	@Override
	public void cast(final Hero user, final int dst) {
		if (mode != MODE_DART){
			super.cast(user, dst);
			return;
		}

		final int cell = throwPos( user, dst );
		user.sprite.zap( cell );
		user.busy();

		throwSound();

		Char enemy = Actor.findChar( cell );
		QuickSlotButton.target(enemy);

		final float delay = castDelay(user, cell);
		final Item projectile = new DartProjectile();

		if (enemy != null) {
			((MissileSprite) user.sprite.parent.recycle(MissileSprite.class)).
					reset(user.sprite,
							enemy.sprite,
							projectile,
							new Callback() {
						@Override
						public void call() {
							curUser = user;
							Item i = SectArtifact.this.detach(user.belongings.backpack);
							if (i != null) ((SectArtifact) i).onThrow(cell);
							if (user.buff(Talent.LethalMomentumTracker.class) != null){
								user.buff(Talent.LethalMomentumTracker.class).detach();
								user.next();
							} else {
								user.spendAndNext(delay);
							}
						}
					});
		} else {
			((MissileSprite) user.sprite.parent.recycle(MissileSprite.class)).
					reset(user.sprite,
							cell,
							projectile,
							new Callback() {
						@Override
						public void call() {
							curUser = user;
							Item i = SectArtifact.this.detach(user.belongings.backpack);
							user.spend(delay);
							if (i != null) ((SectArtifact) i).onThrow(cell);
							user.next();
						}
					});
		}
	}

	//天狗手里剑弹道外观项目（仅用于投掷动画显示，不落地不消失）
	public static class DartProjectile extends Item {
		{
			image = ItemSpriteSheet.SHURIKEN;
		}
	}
	@Override
	protected void rangedHit( Char enemy, int cell ){
		if (curUser instanceof Hero){
			//注：伤害/电连锁/引爆均已由投掷命中流程(proc)完成，此处仅处理神器本体去向
			returnToOwner();
			return;
		}
		super.rangedHit( enemy, cell );
	}

	//宗门神器未命中也返回持有者，不落地成掉落物
	@Override
	protected void rangedMiss( int cell ){
		if (curUser instanceof Hero){
			returnToOwner();
			return;
		}
		super.rangedMiss( cell );
	}

	/** 神器本体返回持有者（背包满时掉在脚边）；若投掷前曾在快捷栏，则恢复该槽位 */
	private void returnToOwner(){
		if (curUser instanceof Hero){
			Hero hero = (Hero) curUser;
			if (!collect(hero.belongings.backpack)){
				Dungeon.level.drop(this, hero.pos).sprite.drop();
			} else if (qslot >= 0 && Dungeon.quickslot.getItem(qslot) == null){
				//投掷期间detach会清空快捷栏槽位，这里恢复原槽位（该槽目前为空时）
				Dungeon.quickslot.setSlot(qslot, this);
				Item.updateQuickslot();
			}
			qslot = -1;
		}
	}

	//宗门神器永不损耗：耐久单次消耗为0
	@Override
	public float durabilityPerUse(int level) {
		return 0;
	}

	@Override
	public int proc(Char attacker, Char defender, int damage) {
		damage = super.proc(attacker, defender, damage);
		if (attacker == Dungeon.hero && isAreaMode() && defender.isAlive()){
			//电手雷[Z_ELEC]：命中时额外连锁周围敌人
			if (mode == MODE_ELEC && attacker instanceof Hero){
				electricChain((Hero) attacker, defender, damage);
			}
			detonate(Dungeon.hero, defender.pos);
		}
		//投掷健将（共有T3）命中计数
		if (attacker == Dungeon.hero){
			com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.onThrowHit((Hero) attacker);
			//滋养（血滴子天赋）：宗门神器击杀敌人同样获得护盾
			com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.onTenguHit( defender );
		}
		return damage;
	}

	/** 电手雷连锁（天狗Z_ELEC天赋）：围绕命中点1格，至多连锁N个敌人造成百分伤害，逐次递减。 */
	private static void electricChain(Hero hero, Char origin, int baseDmg){
		int pts = hero.pointsInTalent( Talent.Z_ELEC );
		if (pts <= 0 || !origin.isAlive()) return;

		int maxTargets = pts == 1 ? 2 : (pts == 2 ? 3 : 4);
		float falloff  = pts == 1 ? 0.25f : (pts == 2 ? 0.15f : 0.10f);
		//+3：水地块也是导体，连锁范围+1
		int radius = (pts >= 3 && Dungeon.level.water[origin.pos]) ? 2 : 1;

		ArrayList<Char> targets = new ArrayList<>();
		PathFinder.buildDistanceMap( origin.pos, BArray.not( Dungeon.level.solid, null ), radius );
		for (int i = 0; i < PathFinder.distance.length; i++){
			if (PathFinder.distance[i] == Integer.MAX_VALUE || PathFinder.distance[i] == 0) continue;
			Char c = Actor.findChar( i );
			if (c == null || c == origin || c.alignment != Char.Alignment.ENEMY) continue;
			targets.add( c );
		}

		//+2起：英雄可成为导体（仅传导伤害，自身不受伤）：从英雄1格内再连锁敌人
		if (pts >= 2 && Dungeon.level.adjacent( hero.pos, origin.pos )){
			for (int n : PathFinder.NEIGHBOURS8){
				int c = hero.pos + n;
				if (c < 0 || c >= Dungeon.level.length()) continue;
				Char ch = Actor.findChar( c );
				if (ch == null || ch == origin || ch == hero || ch.alignment != Char.Alignment.ENEMY) continue;
				if (!targets.contains( ch )) targets.add( ch );
			}
		}

		int n = Math.min( maxTargets, targets.size() );
		for (int k = 0; k < n; k++){
			Char t = targets.get( k );
			if (!t.isAlive()) continue;
			float mult = 0.5f * (float) Math.pow( 1f - falloff, k );
			int d = Math.max( 1, Math.round( baseDmg * mult ) );
			if (origin.sprite != null && origin.sprite.parent != null){
				origin.sprite.parent.add( new Lightning( origin.pos, t.pos, null ) );
			}
			t.damage( d, new Electricity() );
		}
	}

	/** 在目标格释放当前弹种效果（完全复制天狗Boss机制）。投掷本身已消耗回合，此处不再额外耗回合。 */
	public void detonate(Hero hero, int cell) {

		//记录已使用，施加独立冷却
		notifyUse( hero );

		switch (mode) {
				case MODE_ELEC:
					//电手雷：复制 Tengu.ShockerAbility（ShockerBlob持续电击周围2格），8回合后自动消散
					ShockerAbility buff = Buff.append(hero, ShockerAbility.class);
					buff.shockerPos = cell;
					buff.spendToWhole(); //与blob逻辑对齐
					Invisibility.dispel(hero);
					break;
				case MODE_BLAST:
					//爆炸炸弹：复制 Tengu.BombAbility（3回合倒计时后6x6爆炸）
					BombAbility b = Buff.append(hero, BombAbility.class);
					b.bombPos = cell;
					Invisibility.dispel(hero);
					break;
			case MODE_SMOKE:
				//烟雾弹：3x3烟雾持续4回合，敌失明，自身隐身
				int centerVolume = 160; //4回合*40
				PathFinder.buildDistanceMap( cell, BArray.not( Dungeon.level.solid, null ), 1 );
				for (int i = 0; i < PathFinder.distance.length; i++) {
					if (PathFinder.distance[i] < Integer.MAX_VALUE) {
						GameScene.add( Blob.seed( i, 40*4, SmokeScreen.class ) );
						centerVolume -= 40*4;
					}
				}
				if (centerVolume > 0){
					GameScene.add( Blob.seed( cell, centerVolume, SmokeScreen.class ) );
				}
				//敌人失明4回合；[Z_SMOKE+2/+3] 离开烟雾后失明延续
				int pts = hero.pointsInTalent( Talent.Z_SMOKE );
				int blindDur = 4 + (pts >= 3 ? 5 : (pts == 2 ? 2 : 0));
				for (int n : PathFinder.NEIGHBOURS8) {
					int c = cell + n;
					if (c < 0 || c >= Dungeon.level.length()) continue;
					Char ch = Actor.findChar(c);
					if (ch != null && ch.alignment == Char.Alignment.ENEMY) {
						Buff.prolong(ch, Blindness.class, blindDur);
					}
				}
				Buff.prolong(hero, Invisibility.class, 4f);
				//[Z_SMOKE] 烟雾弹1回合后扩散1格
				if (pts > 0){
					Buff.affect( hero, SmokeExpand.class, 1f ).pos = cell;
				}
				GLog.p( Messages.get(this, "smoke_ok") );
				Invisibility.dispel(hero);
				break;
		}
		Sample.INSTANCE.play( Assets.Sounds.ZAP );
	}

	//=============== 电手雷（复制 Tengu.ShockerAbility） ===============

	public static class ShockerAbility extends Buff {

		public int shockerPos;
		public int bonus = 0;
		//持续回合数：到期自动消散（修复原版copy无限重播电场的问题）
		public int turns = 8;
		private Boolean shockingOrdinals = null;
		//地面滞留模型：电手雷存续期间在落点显示的装置图像（不存档，act时重建）
		private transient ItemSprite gadget;

		@Override
		public boolean act() {

			//地面滞留模型：存续期间持续显示装置
			if (gadget == null) spawnGadget();

			if (turns <= 0){
				detach();
				return true;
			}

			if (shockingOrdinals == null){
				shockingOrdinals = Random.Int(2) == 1;
				spreadblob();
			} else if (shockingOrdinals){
				target.sprite.parent.add(new Lightning(shockerPos - 1 - Dungeon.level.width(), shockerPos + 1 + Dungeon.level.width(), null));
				target.sprite.parent.add(new Lightning(shockerPos - 1 + Dungeon.level.width(), shockerPos + 1 - Dungeon.level.width(), null));
				if (Dungeon.level.distance(Dungeon.hero.pos, shockerPos) <= 1){
					Sample.INSTANCE.play( Assets.Sounds.LIGHTNING );
				}
				shockingOrdinals = false;
				spreadblob();
			} else {
				target.sprite.parent.add(new Lightning(shockerPos - Dungeon.level.width(), shockerPos + Dungeon.level.width(), null));
				target.sprite.parent.add(new Lightning(shockerPos - 1, shockerPos + 1, null));
				if (Dungeon.level.distance(Dungeon.hero.pos, shockerPos) <= 1){
					Sample.INSTANCE.play( Assets.Sounds.LIGHTNING );
				}
				shockingOrdinals = true;
				spreadblob();
			}

			turns--;
			spend(TICK);
			return true;
		}

		private void spreadblob(){
			if (!inBounds(shockerPos)){
				detach();
				return;
			}
			GameScene.add(Blob.seed(shockerPos, 1, ShockerBlob.class));
			for (int i = shockingOrdinals ? 0 : 1; i < PathFinder.CIRCLE8.length; i += 2){
				int c = shockerPos + PathFinder.CIRCLE8[i];
				if (!inBounds(c)) continue; //地图边缘越界防护
				if (!Dungeon.level.solid[c]) {
					GameScene.add(Blob.seed(c, 2, ShockerBlob.class));
				}
			}
		}

		//落点邻域越界防护：仅允许与落点同行相邻的可走格（防止边缘格跨行/数组越界）
		private boolean inBounds(int cell){
			int len = Dungeon.level.length();
			if (cell < 0 || cell >= len) return false;
			int w = Dungeon.level.width();
			int curX = shockerPos % w;
			int cX = cell % w;
			return Math.abs(curX - cX) <= 1;
		}

		/** 在落点生成电手雷装置模型（存续期间持续显示） */
		private void spawnGadget(){
			if (gadget != null || !inBounds(shockerPos)) return;
			if (target == null || target.sprite == null || target.sprite.parent == null) return;
			gadget = new ItemSprite(ItemSpriteSheet.TENGU_SHOCKER, null);
			gadget.place(shockerPos);
			target.sprite.parent.add(gadget);
		}

		/** 移除地面装置模型 */
		private void removeGadget(){
			if (gadget != null){
				if (gadget.parent != null) gadget.parent.remove(gadget);
				gadget = null;
			}
		}

		@Override
		public void detach(){
			removeGadget();
			super.detach();
		}

		private static final String SHOCKER_POS = "shocker_pos";
		private static final String SHOCKING_ORDINALS = "shocking_ordinals";
		private static final String BONUS = "bonus";
		private static final String TURNS = "turns";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put( SHOCKER_POS, shockerPos );
			if (shockingOrdinals != null) bundle.put( SHOCKING_ORDINALS, shockingOrdinals );
			bundle.put( BONUS, bonus );
			bundle.put( TURNS, turns );
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			shockerPos = bundle.getInt( SHOCKER_POS );
			if (bundle.contains(SHOCKING_ORDINALS)) shockingOrdinals = bundle.getBoolean( SHOCKING_ORDINALS );
			bonus = bundle.getInt( BONUS );
			if (bundle.contains(TURNS)) turns = bundle.getInt( TURNS ); //老存档默认8
		}

		public static class ShockerBlob extends Blob {

			{
				actPriority = BUFF_PRIO - 1;
				alwaysVisible = true;
			}

			@Override
			protected void evolve() {

				boolean shocked = false;

				int cell;
				for (int i = area.left; i < area.right; i++){
					for (int j = area.top; j < area.bottom; j++){
						cell = i + j* Dungeon.level.width();
						off[cell] = cur[cell] > 0 ? cur[cell] - 1 : 0;

						if (off[cell] > 0) {
							volume += off[cell];
						}

						if (cur[cell] > 0 && off[cell] == 0){

							shocked = true;

							Char ch = Actor.findChar(cell);
							//玩家自身投掷的电手雷电场只伤害敌人（英雄/友军免疫，不再对自身造成伤害）
							if (ch != null && ch.alignment == Char.Alignment.ENEMY && !(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu)){
								//电手雷数值：6~14 基础 + 每级最小+1/最大+3（与showDamage/升级界面确定性区间一致）
								int minD = 6;
								int maxD = 14;
								if (Dungeon.hero != null){
									for (SectArtifact art : Dungeon.hero.belongings.getAllItems(SectArtifact.class)){
										minD = art.elecMin(art.buffedLvl());
										maxD = art.elecMax(art.buffedLvl());
									}
								}
								int dmg = Random.NormalIntRange(minD, maxD);
								ch.damage(dmg, new Electricity());
								//电手雷强化[Z_ELEC]：电场电击敌人时连锁周围敌人（类似雷电陷阱的连锁电弧）
								if (Dungeon.hero != null && Dungeon.hero.pointsInTalent( Talent.Z_ELEC ) > 0){
									electricChain( Dungeon.hero, ch, dmg );
								}
							}
						}
					}
				}

				if (shocked) Sample.INSTANCE.play( Assets.Sounds.LIGHTNING );
			}

			@Override
			public void use(com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter emitter) {
				super.use(emitter);
				emitter.pour( SparkParticle.STATIC, 0.10f );
			}

			@Override
			public String tileDesc() {
				return Messages.get(this, "desc");
			}
		}
	}

	//=============== 爆炸炸弹（复制 Tengu.BombAbility） ===============

	public static class BombAbility extends Buff {

		public int bombPos = -1;
		public int bonus = 0;
		private int timer = 3;

		private ArrayList<Emitter> smokeEmitters = new ArrayList<>();

		@Override
		public boolean act() {

			if (smokeEmitters.isEmpty()){
				fx(true);
			}

			PointF p = DungeonTilemap.raisedTileCenterToWorld(bombPos);
			if (timer == 3) {
				FloatingText.show(p.x, p.y, bombPos, "3...", CharSprite.WARNING);
			} else if (timer == 2){
				FloatingText.show(p.x, p.y, bombPos, "2...", CharSprite.WARNING);
			} else if (timer == 1){
				FloatingText.show(p.x, p.y, bombPos, "1...", CharSprite.WARNING);
			} else {
				//6x6范围：以落点为中心半径2（对照天狗2格范围 + 爆炸天赋扩大）
				PathFinder.buildDistanceMap( bombPos, BArray.not( Dungeon.level.solid, null ), 2 );
				for (int cell = 0; cell < PathFinder.distance.length; cell++) {

					if (PathFinder.distance[cell] < Integer.MAX_VALUE) {
						Char ch = Actor.findChar(cell);
						if (ch != null && !(ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu)) {
								//爆炸数值：9~25 基础 + 每级最小+3/最大+6 + 天狗[Z_BLAST]天赋（与showDamage/升级界面确定性区间一致）
								int minD = 9, maxD = 25;
								if (Dungeon.hero != null){
									for (SectArtifact art : Dungeon.hero.belongings.getAllItems(SectArtifact.class)){
										minD = art.blastMin(art.buffedLvl());
										maxD = art.blastMax(art.buffedLvl());
									}
								}
								int dmg = Random.NormalIntRange(minD, maxD);
								//词条 38「炸弹增幅」：天狗宗门神器爆炸弹种也吃该倍率
								//（震爆符石走 Bomb.ConjuredBomb.explode，同样口径；先倍率、再自身 50%、再 DR）
								dmg = Math.round(dmg * com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.bombMultiplier());
								if (ch == target) dmg = Math.round(dmg / 2f); //对自身50%
								dmg -= ch.drRoll();

								if (dmg > 0) {
									ch.damage(dmg, com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.class);
								}

							if (ch == Dungeon.hero && !ch.isAlive()) {
								Dungeon.fail(com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb.class);
							}
						}
					}
				}

				GameScene.add( Blob.seed( bombPos, 10, com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.class ) );
				Sample.INSTANCE.play( Assets.Sounds.BLAST );
				detach();
				return true;
			}

			timer--;
			spend(TICK);
			return true;
		}

		@Override
		public void fx(boolean on) {
			if (on && bombPos != -1){
				PathFinder.buildDistanceMap( bombPos, BArray.not( Dungeon.level.solid, null ), 2 );
				for (int i = 0; i < PathFinder.distance.length; i++) {
					if (PathFinder.distance[i] < Integer.MAX_VALUE) {
						Emitter e = CellEmitter.get(i);
						e.pour( SmokeParticle.FACTORY, 0.25f );
						smokeEmitters.add(e);
					}
				}
			} else if (!on) {
				for (Emitter e : smokeEmitters){
					e.burst(BlastParticle.FACTORY, 2);
				}
			}
		}

		private static final String BOMB_POS = "bomb_pos";
		private static final String TIMER = "timer";
		private static final String BONUS = "bonus";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put( BOMB_POS, bombPos );
			bundle.put( TIMER, timer );
			bundle.put( BONUS, bonus );
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			bombPos = bundle.getInt( BOMB_POS );
			timer = bundle.getInt( TIMER );
			bonus = bundle.getInt( BONUS );
		}
	}

	//=============== 烟雾弹扩散（天狗 Z_SMOKE 天赋） ===============

	//投掷后的第1回合，在落点周围1格再撒一层烟雾（扩散）
	public static class SmokeExpand extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff {

		public int pos = -1;
		private boolean expanded = false;

		@Override
		public boolean act() {
			if (!expanded){
				expanded = true;
				if (pos >= 0 && pos < Dungeon.level.length()){
					for (int n : PathFinder.NEIGHBOURS8){
						int c = pos + n;
						if (c < 0 || c >= Dungeon.level.length()) continue;
						if (!Dungeon.level.solid[c]){
							GameScene.add( Blob.seed( c, 40*3, SmokeScreen.class ) );
						}
					}
					GameScene.add( Blob.seed( pos, 40*4, SmokeScreen.class ) );
				}
			}
			return super.act();
		}

		private static final String EXPAND_POS = "expand_pos";
		private static final String EXPANDED = "expanded";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put( EXPAND_POS, pos );
			bundle.put( EXPANDED, expanded );
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			if (bundle.contains( EXPAND_POS )) pos = bundle.getInt( EXPAND_POS );
			expanded = bundle.getBoolean( EXPANDED );
		}
	}

	//=============== 冷却（电/爆炸/烟雾各自独立冷却） ===============

	//投掷完成（命中/引爆）后施加冷却，由最后投掷/命中处调用
	public void notifyUse(Hero hero){
		switch (mode){
			case MODE_ELEC:
				Buff.affect(hero, ElecCooldown.class, 6f);
				break;
			case MODE_BLAST:
				Buff.affect(hero, BlastCooldown.class, 15f);
				break;
			case MODE_SMOKE:
				Buff.affect(hero, SmokeCooldown.class, 20f);
				break;
		}
	}

	//投掷前检查冷却：冷却中禁止投掷
	@Override
	public void doThrow(Hero hero) {
		//记录投掷前快捷栏槽位，返回时恢复（投掷期间detach会清空该槽）
		qslot = Dungeon.quickslot.getSlot(this);
		if (isAreaMode()){
			switch (mode){
				case MODE_ELEC:
					if (hero.buff(ElecCooldown.class) != null){
						GLog.w( Messages.get(this, "cd_elec", Math.round(hero.buff(ElecCooldown.class).cooldown())) );
						return;
					}
					break;
				case MODE_BLAST:
					if (hero.buff(BlastCooldown.class) != null){
						GLog.w( Messages.get(this, "cd_blast", Math.round(hero.buff(BlastCooldown.class).cooldown())) );
						return;
					}
					break;
				case MODE_SMOKE:
					if (hero.buff(SmokeCooldown.class) != null){
						GLog.w( Messages.get(this, "cd_smoke", Math.round(hero.buff(SmokeCooldown.class).cooldown())) );
						return;
					}
					break;
			}
		}
		super.doThrow(hero);
	}

	public static class ElecCooldown extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff {
		@Override
		public void detach() {
			super.detach();
			if (Dungeon.hero != null) GLog.i( Messages.get(SectArtifact.class, "cd_elec_ready") );
		}
	}
	public static class BlastCooldown extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff {
		@Override
		public void detach() {
			super.detach();
			if (Dungeon.hero != null) GLog.i( Messages.get(SectArtifact.class, "cd_blast_ready") );
		}
	}
	public static class SmokeCooldown extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff {
		@Override
		public void detach() {
			super.detach();
			if (Dungeon.hero != null) GLog.i( Messages.get(SectArtifact.class, "cd_smoke_ready") );
		}
	}

	@Override
	public String info() {
		String info = super.info();
		//当前弹种伤害区间（随等级变化）：飞镖/电/爆为实际伤害，烟雾无伤害仅说明
		if (mode != MODE_SMOKE){
			info += "\n\n" + Messages.get(this, "mode_damage",
					modeName(), min(), max(), min(level()+1), max(level()+1));
		} else {
			info += "\n\n" + Messages.get(this, "mode_damage_smoke");
		}
		info += "\n\n" + Messages.get(this, "mode_desc", modeName());
		return info;
	}

	private static final String MODE = "mode";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(MODE, mode);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains(MODE)) {
			mode = bundle.getInt(MODE);
		}
		//读档后按当前弹种同步右上角小图标
		syncIcon();
	}

	@Override
	public int defaultQuantity(){
		return 1; //法杖类：不显示数量，升级重置后仍为1
	}

	@Override
	public String status() {
		//显示当前弹种简称（D/E/B/S）
		return modeName().substring(0, 1);
	}
}