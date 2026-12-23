/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 神圣之剑：三形态传说近战武器（用【治愈之力】/【升级套件】/【进化】进阶）。
 *
 * 形态（form）：
 *   1 一阶          tier2  2~15  STR12  +1/+2           治愈之力 0/8（满→自动进阶二阶）
 *   2 二阶          tier4  4~24  STR13  +1/+2           治愈之力 0/16（满→「进化」按钮二选一）
 *   3 三阶·裁决     tier5  7~36  STR16  +1/+4           治愈之力 0/30（封顶）
 *   4 三阶·圣光     tier5  7~36  STR16  +1/+5           治愈之力 0/30（封顶）
 *
 * 圣剑打击（form>=2 内建）：每 6 次命中，下次攻击释放；真实伤害 + 3 回合回血；
 *   form3/4 追加下回合十字段。受法术增幅/珠光护手（走 AffixMagicStrike 通道）；羊刀触发时该次命中计数 +2。
 * 治愈之力：治疗之泉每次 +8（2026-10-15 用户设定，各形态统一）；「吸收」按钮消耗已鉴定治疗药水(+2)/小瓶(+1)。
 * 隐藏特性：必定不诅咒（form1）；必定命中幽魂（Wraith）；击中幽魂时自身 1 范围所有幽魂处触发圣剑打击。
 * 仅一阶进入掉落渠道；form2+ 不参与任何掉落与嬗变。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.HolySwordFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.Affix;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixCombatFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfSmallHealing;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

public class HolySword extends MeleeWeapon {

	public static final int MAX_FORM = 4;

	public static final String AC_ABSORB = "ABSORB";
	public static final String AC_EVOLVE = "EVOLVE";
	public static final String AC_JUDGEMENT = "JUDGEMENT";
	public static final String AC_HOLY_LIGHT = "HOLY_LIGHT";

	/** 圣剑打击触发所需命中次数。 */
	public static final int STRIKE_HITS = 6;

	/** 主动技能冷却（回合）。 */
	public static final float JUDGE_COOLDOWN = 60f;
	public static final float HOLY_LIGHT_COOLDOWN = 180f;

	//形态 1~4
	public int form = 1;

	//治愈之力进度
	public int healPower = 0;

	//命中计数（0..STRIKE_HITS；达到后下次攻击释放圣剑打击）
	public int strikeCounter = 0;

	//本局首次装备（悲伤幽灵特殊对白用）
	public boolean firstEquipped = false;

	{
		image = ItemSpriteSheet.HOLY_SWORD_1;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1f;

		tier = 2;

		usesTargeting = true;
		unique = true;
		bones = false;
	}

	//--------------------------------------------------------------
	// 形态同步 / 数值
	//--------------------------------------------------------------

	public void syncForm(){
		if (form < 1) form = 1;
		if (form > MAX_FORM) form = MAX_FORM;
		switch (form){
			case 2:  tier = 4; image = ItemSpriteSheet.HOLY_SWORD_2; break;
			case 3:  tier = 5; image = ItemSpriteSheet.HOLY_SWORD_3; break;
			case 4:  tier = 5; image = ItemSpriteSheet.HOLY_SWORD_3; break;
			case 1: default: tier = 2; image = ItemSpriteSheet.HOLY_SWORD_1; break;
		}
	}

	private int baseSTR(){
		switch (form){
			case 2: return 13;
			case 3: case 4: return 16;
			case 1: default: return 12;
		}
	}

	@Override
	public int min(int lvl) {
		lvl = Math.max(0, lvl);
		switch (form){
			case 2: return 4 + lvl;
			case 3: case 4: return 7 + lvl;
			case 1: default: return 2 + lvl;
		}
	}

	@Override
	public int max(int lvl) {
		lvl = Math.max(0, lvl);
		switch (form){
			case 2: return 24 + 2 * lvl;
			case 3: return 36 + 4 * lvl;
			case 4: return 36 + 5 * lvl;
			case 1: default: return 15 + 2 * lvl;
		}
	}

	//力量需求：首次升级 -1；form2/3/4 另每 3 级 -1（至少 10）
	@Override
	public int STRReq(int lvl) {
		lvl = Math.max(0, lvl);
		int str = baseSTR() - (lvl >= 1 ? 1 : 0);
		if (form >= 2) str -= lvl / 3;
		return Math.max(10, str);
	}

	//必定命中幽魂（Wraith）：对幽魂时把命中系数抬到极高，命中率≈100%
	@Override
	public float accuracyFactor(Char owner, Char target) {
		float base = super.accuracyFactor(owner, target);
		if (form >= 2 && target instanceof Wraith){
			return 1000f;
		}
		return base;
	}

	//--------------------------------------------------------------
	// 治愈之力
	//--------------------------------------------------------------

	public int healPowerCap(){
		switch (form){
			case 1: return 8;
			case 2: return 16;
			case 3: case 4: return 30;
			default: return 8;
		}
	}

	/** 加治愈之力；满后按形态处理（form1 自动进阶二阶；form2 解锁「进化」；form3/4 封顶）。 */
	public void addHealPower(int amt){
		if (amt <= 0) return;
		healPower = Math.min(healPowerCap(), healPower + amt);
		if (form == 1 && healPower >= healPowerCap()){
			advanceToForm2();
		}
		Item.updateQuickslot();
	}

	private void advanceToForm2(){
		form = 2;
		healPower = 0;
		strikeCounter = 0;
		syncForm();
		GLog.p(Messages.get(this, "advance_2"));
		Item.updateQuickslot();
	}

	/** form2 且治愈之力已满：可点击「进化」选择方向。 */
	public boolean canEvolve(){
		return form == 2 && healPower >= healPowerCap();
	}

	/** 进化方向：3=裁决 / 4=圣光。 */
	public void evolve(int targetForm){
		if (targetForm != 3 && targetForm != 4) return;
		form = targetForm;
		healPower = 0;
		strikeCounter = 0;
		syncForm();
		GLog.p(Messages.get(this, targetForm == 3 ? "evolve_judge" : "evolve_light"));
		Item.updateQuickslot();
	}

	/** 升级套件进阶（form1→2，保留等级/词条/附魔/刻印/打磨/诅咒）。 */
	public boolean upgradeByKit(){
		if (form != 1) return false;
		advanceToForm2();
		return true;
	}

	//--------------------------------------------------------------
	// 名称 / 描述 / 效果
	//--------------------------------------------------------------

	@Override
	public String name() {
		return Messages.get(this, "name_" + form);
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc_" + form);
	}

	/** 圣剑打击真实伤害区间（按等级取值，供升级页对比）。 */
	public int strikeMin(int lvl){
		lvl = Math.max(0, lvl);
		switch (form){
			case 2: return 3 + lvl / 2;
			case 3: case 4: return 4 + 2 * (lvl / 2);
			default: return 0;
		}
	}

	public int strikeMin(){ return strikeMin(level()); }

	public int strikeMax(int lvl){
		lvl = Math.max(0, lvl);
		switch (form){
			case 2: return 8 + 3 * lvl;
			case 3: case 4: return 13 + 5 * lvl;
			default: return 0;
		}
	}

	public int strikeMax(){ return strikeMax(level()); }

	/** 圣剑打击 3 回合回血总量（每级 +1，至多 10/13）。 */
	public int healAmount(int lvl){
		lvl = Math.max(0, lvl);
		switch (form){
			case 2: return Math.min(10, 6 + lvl);
			case 3: case 4: return Math.min(13, 10 + lvl);
			default: return 0;
		}
	}

	public int healAmount(){ return healAmount(level()); }

	/** 圣光魔法伤害区间（每级 +1min/+2max）。 */
	public int lightMagicMin(int lvl){ return 1 + Math.max(0, lvl); }
	public int lightMagicMin(){ return lightMagicMin(level()); }

	public int lightMagicMax(int lvl){ return 9 + 2 * Math.max(0, lvl); }
	public int lightMagicMax(){ return lightMagicMax(level()); }

	/** 圣光护盾值（15 + 每级 +1）。 */
	public int lightShield(int lvl){ return 15 + Math.max(0, lvl); }
	public int lightShield(){ return lightShield(level()); }

	/** 主动技能冷却状态文本（就绪=绿、冷却中数值=蓝；由描述窗每帧刷新）。 */
	public String skillCdText(Class<? extends FlavourBuff> cdClass){
		if (Dungeon.hero == null || !isEquipped(Dungeon.hero)){
			return Messages.get(this, "cd_ready");
		}
		FlavourBuff cd = Dungeon.hero.buff(cdClass);
		if (cd == null){
			return Messages.get(this, "cd_ready");
		}
		int turns = (int)Math.ceil(cd.visualcooldown());
		if (turns <= 0){
			return Messages.get(this, "cd_ready");
		}
		return Messages.get(this, "cd_cooling", turns);
	}

	@Override
	public String info() {
		String info = super.info();

		if (form >= 2){
			info += "\n\n" + Messages.get(this, "strike_info", strikeMin(), strikeMax(), healAmount());
		}
		info += "\n\n" + Messages.get(this, "heal_info", healPower, healPowerCap());
		if (form == 3){
			info += "\n\n" + Messages.get(this, "judge_info");
			info += "\n" + Messages.get(this, "cd_line", skillCdText(JudgeCooldown.class));
		}
		if (form == 4){
			info += "\n\n" + Messages.get(this, "holy_light_info", lightMagicMin(), lightMagicMax(), lightShield());
			info += "\n" + Messages.get(this, "cd_line", skillCdText(HolyLightCooldown.class));
		}
		return info;
	}

	@Override
	public String status() {
		if (isEquipped(Dungeon.hero)){
			return healPower + "/" + healPowerCap();
		}
		return super.status();
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.8f );
	}

	//本武器不提供决斗家武技：隐藏武技按钮，避免 NO TEXT 的无效按钮
	@Override
	public boolean hasDuelistAbility(){
		return false;
	}

	//--------------------------------------------------------------
	// 动作
	//--------------------------------------------------------------

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_ABSORB);
		if (canEvolve()) actions.add(AC_EVOLVE);
		if (form == 3) actions.add(AC_JUDGEMENT);
		if (form == 4) actions.add(AC_HOLY_LIGHT);
		return actions;
	}

	@Override
	public String defaultAction() {
		if (form == 3) return AC_JUDGEMENT;
		if (form == 4) return AC_HOLY_LIGHT;
		return super.defaultAction();
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (action.equals(AC_ABSORB))   return Messages.get(this, "ac_absorb");
		if (action.equals(AC_EVOLVE))   return Messages.get(this, "ac_evolve");
		if (action.equals(AC_JUDGEMENT))return Messages.get(this, "ac_judgement");
		if (action.equals(AC_HOLY_LIGHT)) return Messages.get(this, "ac_holy_light");
		return super.actionName(action, hero);
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);

		if (action.equals(AC_ABSORB)){
			curUser = hero;
			curItem = this;
			GameScene.selectItem(absorbSelector);
		} else if (action.equals(AC_EVOLVE)){
			if (canEvolve()){
				GameScene.show(new com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions(
						Messages.get(this, "evolve_title"),
						Messages.get(this, "evolve_prompt"),
						Messages.get(this, "evolve_judge_btn"),
						Messages.get(this, "evolve_light_btn")){
					@Override
					protected void onSelect(int index){
						evolve(index == 0 ? 3 : 4);
					}
				});
			}
		} else if (action.equals(AC_JUDGEMENT)){
			if (!isEquipped(hero)){
				GLog.w(Messages.get(this, "need_equip"));
				return;
			}
			if (form != 3) return;
			if (hero.buff(JudgeCooldown.class) != null){
				GLog.w(Messages.get(this, "on_cooldown"));
				return;
			}
			curUser = hero;
			curItem = this;
			GameScene.selectCell(judgeSelector);
		} else if (action.equals(AC_HOLY_LIGHT)){
			if (!isEquipped(hero)){
				GLog.w(Messages.get(this, "need_equip"));
				return;
			}
			if (form != 4) return;
			if (hero.buff(HolyLightCooldown.class) != null){
				GLog.w(Messages.get(this, "on_cooldown"));
				return;
			}
			castHolyLight(hero);
		}
	}

	//--------------------------------------------------------------
	// 吸收（治疗药水 / 小瓶治疗药水）
	//--------------------------------------------------------------

	protected WndBag.ItemSelector absorbSelector = new WndBag.ItemSelector() {
		@Override
		public String textPrompt() {
			return Messages.get(HolySword.class, "absorb_prompt");
		}

		@Override
		public Class<? extends Bag> preferredBag() {
			return null;
		}

		@Override
		public boolean itemSelectable(Item item) {
			return (item instanceof PotionOfHealing && item.isIdentified())
					|| (item instanceof PotionOfSmallHealing && item.isIdentified());
		}

		@Override
		public void onSelect(Item item) {
			if (item == null || curItem == null || !(curItem instanceof HolySword)) return;
			HolySword sword = (HolySword) curItem;
			int amt = (item instanceof PotionOfHealing) ? 2 : 1;
			consumePotion(curUser, item);
			sword.addHealPower(amt);
			Sample.INSTANCE.play(Assets.Sounds.DRINK);
			GLog.p(Messages.get(HolySword.class, "absorb_ok", amt, sword.healPower, sword.healPowerCap()));
			curUser.spendAndNext(1f);
		}
	};

	/** 从英雄的任意背包中消耗 1 个药水。 */
	private static void consumePotion(Hero hero, Item item){
		if (hero == null || item == null) return;
		if (item.quantity() > 1){
			item.quantity(item.quantity() - 1);
		} else {
			Bag owner = null;
			for (Bag b : hero.belongings.getBags()){
				if (b.items.contains(item)){ owner = b; break; }
			}
			if (owner != null) item.detach(owner);
			else item.detachAll(hero.belongings.backpack);
		}
		Item.updateQuickslot();
	}

	//--------------------------------------------------------------
	// 圣剑打击
	//--------------------------------------------------------------

	/** 命中结算（由 Hero.attack 调用）。goatDouble=羊刀「2 次攻击特效」触发的那一次（计数 +2）。 */
	public void onHitResolved(Hero hero, Char enemy, boolean hit, boolean goatDouble){
		if (!hit) return;
		if (hero == null || !isEquipped(hero) || form < 2) return;

		//命中幽魂：自身 1 范围所有幽魂处触发圣剑打击（隐藏特性，独立于计数）
		if (enemy instanceof Wraith){
			triggerWraithCross(hero);
		}

		//计数：普通 +1，羊刀触发的那次 +2（等效少 1 次所需）
		strikeCounter += goatDouble ? 2 : 1;

		if (strikeCounter >= STRIKE_HITS){
			strikeCounter = 0;
			castStrike(hero, enemy, form >= 3);
			Item.updateQuickslot();
		} else if (strikeCounter == STRIKE_HITS - 1){
			//下次攻击将释放：黄色粒子提示
			emitReadyParticles(hero);
		}
	}

	private void triggerWraithCross(Hero hero){
		if (Dungeon.level == null || hero.sprite == null) return;
		ArrayList<Integer> cells = new ArrayList<>();
		cells.add(hero.pos);
		for (int n : PathFinder.NEIGHBOURS8) cells.add(hero.pos + n);
		for (int c : cells){
			if (c < 0 || c >= Dungeon.level.length()) continue;
			Char ch = Actor.findChar(c);
			if (ch instanceof Wraith && ch.isAlive()){
				castStrike(hero, ch, form >= 3);
			}
		}
	}

	/** 释放一次圣剑打击：真实伤害 + 落剑特效 + 3 回合回血（form3/4 追加下回合十字段）。 */
	public void castStrike(Hero hero, Char target, boolean crossRepeat){
		if (target == null || !target.isAlive()) return;
		int min = strikeMin(), max = strikeMax();
		if (max < min) max = min;
		AffixCombatFuncs.holyStrike(hero, target, min, max, crossRepeat);
		int heal = healAmount();
		if (heal > 0){
			HolyStrikeHealBuff hb = Buff.affect(hero, HolyStrikeHealBuff.class);
			hb.setup(heal);
		}
	}

	private void emitReadyParticles(Hero hero){
		if (hero == null || hero.sprite == null) return;
		hero.sprite.emitter().burst(MagicMissile.WhiteParticle.YELLOW, 5);
	}

	/** 当前英雄近战是否使用神圣之剑。 */
	public static HolySword equippedHolySword(Hero hero){
		if (hero == null || hero.belongings == null) return null;
		if (hero.belongings.attackingWeapon() instanceof HolySword){
			return (HolySword) hero.belongings.attackingWeapon();
		}
		return null;
	}

	//--------------------------------------------------------------
	// 主动技能·裁决之光（form3）
	//--------------------------------------------------------------

	protected CellSelector.Listener judgeSelector = new CellSelector.Listener(){
		@Override
		public void onSelect(Integer target) {
			if (target != null && curItem instanceof HolySword){
				((HolySword) curItem).castJudgement(curUser, target);
			}
		}
		@Override
		public String prompt(){
			return Messages.get(HolySword.class, "judge_prompt");
		}
	};

	/** 裁决之光每格之间的间隔（秒）。 */
	private static final float JUDGE_STEP_DELAY = 0.18f;

	/** 朝 7 格内可见位置释放「逐渐前进」的神圣打击；每前进 1 格特效体积 +5%（伤害不变）。 */
	public void castJudgement(final Hero hero, final int target){
		if (!isEquipped(hero) || form != 3) return;
		if (Dungeon.level == null) return;
		if (target == hero.pos
				|| Dungeon.level.distance(hero.pos, target) > 7
				|| !Dungeon.level.heroFOV[target]){
			GLog.w(Messages.get(this, "too_far"));
			return;
		}

		Ballistica ball = new Ballistica(hero.pos, target, Ballistica.PROJECTILE);
		ArrayList<Integer> path = new ArrayList<>();
		for (int c : ball.path){
			if (c == hero.pos) continue;
			path.add(c);
			if (c == ball.collisionPos) break;
		}
		if (path.isEmpty()) path.add(target);

		Buff.affect(hero, JudgeCooldown.class, gemSkillCooldown(hero, JUDGE_COOLDOWN));
		hero.spendAndNext(1f);

		//链式调度：每格结算后再排一格，保证是「一格格前进」而非同帧齐落
		judgeStep(hero, path, 0, Dungeon.level);
	}

	private void judgeStep(final Hero hero, final ArrayList<Integer> path, final int idx,
			final com.shatteredpixel.shatteredpixeldungeon.levels.Level lvl){
		if (idx >= path.size() || lvl == null) return;
		final HolySword weapon = this;
		Actor.addDelayed(new Actor(){
			@Override
			protected boolean act(){
				Actor.remove(this);
				if (Dungeon.level == null || Dungeon.level != lvl) return true;
				int cell = path.get(idx);
				float scale = 1f + 0.05f * idx;
				if (cell < 0 || cell >= lvl.length()) return true;

				Char ch = Actor.findChar(cell);
				if (ch != null && ch.isAlive() && ch.alignment != hero.alignment){
					int mn = weapon.strikeMin(), mx = weapon.strikeMax();
					AffixCombatFuncs.holyStrike(hero, ch, mn, mx, false);
					int heal = weapon.healAmount();
					if (heal > 0){
						Buff.affect(hero, HolyStrikeHealBuff.class).setup(heal);
					}
				} else if (lvl.heroFOV != null && lvl.heroFOV[cell]){
					HolySwordFx.showAt(cell, scale);
				}
				weapon.judgeStep(hero, path, idx + 1, lvl);
				return true;
			}
		}, idx == 0 ? 0f : JUDGE_STEP_DELAY);
	}

	//--------------------------------------------------------------
	// 主动技能·圣光（form4）
	//--------------------------------------------------------------

	/** 致盲 5 范围内敌人 5 回合 + 1~9 魔法伤害；自身获得护盾（6 回合后逐渐衰竭并回血）。 */
	public void castHolyLight(Hero hero){
		if (Dungeon.level == null || !isEquipped(hero)) return;
		final int min = lightMagicMin(), max = lightMagicMax();

		Buff.affect(hero, HolyLightCooldown.class, gemSkillCooldown(hero, HOLY_LIGHT_COOLDOWN));

		Sample.INSTANCE.play(Assets.Sounds.HIT_MAGIC, 1, 0.9f);
		CellEmitter.get(hero.pos).burst(Speck.factory(Speck.LIGHT), 12);

		int radius = 5;
		for (Char ch : Actor.chars()){
			if (ch == null || !ch.isAlive() || ch == hero) continue;
			if (ch.alignment == hero.alignment) continue;
			if (Dungeon.level.distance(hero.pos, ch.pos) > radius) continue;

			Buff.affect(ch, Blindness.class, 5f);
			int d = Random.IntRange(min, Math.max(min, max));
			ch.damage(d, new HolyLightMagic());
			Splash.at(ch.pos, 0xFFFFE9A0, 8);
			HolySwordFx.show(ch);
		}

		HolyLightShieldBuff shield = Buff.affect(hero, HolyLightShieldBuff.class);
		shield.grant(lightShield());
		GLog.p(Messages.get(this, "holy_light_cast", lightShield()));
		hero.spendAndNext(1f);
	}

	//--------------------------------------------------------------
	// 首次装备：悲伤幽灵特殊对白
	//--------------------------------------------------------------

	@Override
	public void activate(Char ch){
		super.activate(ch);
		if (ch instanceof Hero){
			Hero hero = (Hero) ch;
			if (!firstEquipped){
				firstEquipped = true;
				maybeGhostWarn(hero);
			}
		}
	}

	/** 背包有干玫瑰且悲伤幽灵在场 → 幽灵说固定一句。 */
	private void maybeGhostWarn(Hero hero){
		try {
			com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose rose =
					hero.belongings.getItem(com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose.class);
			if (rose == null) return;
			for (Char ch : Actor.chars()){
				if (ch instanceof com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose.GhostHero){
					((com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose.GhostHero) ch)
							.yell(Messages.get(this, "ghost_warn"));
					Sample.INSTANCE.play(Assets.Sounds.GHOST);
					return;
				}
			}
		} catch (Exception ignored){
		}
	}

	//--------------------------------------------------------------
	// 掉落：仅一阶；guard = 背包无神王之剑
	//--------------------------------------------------------------

	/** 背包（含所有收纳袋）内是否有神王之剑。 */
	public static boolean hasGodKingInBags(){
		Hero hero = Dungeon.hero;
		if (hero == null || hero.belongings == null) return false;
		for (Bag b : hero.belongings.getBags()){
			for (Item it : b.items){
				if (it instanceof GodKingSword) return true;
			}
		}
		return false;
	}

	/** 与单手镰刀互斥（2026-11-03）：获得神圣之剑时自动丢弃背包内的单手镰刀。 */
	@Override
	public boolean collect( Bag container ){
		boolean ok = super.collect( container );
		if (ok){
			OneHandSickle.dropIfHolySwordGained( Dungeon.hero );
		}
		return ok;
	}

	/** 生成一把一阶神圣之剑（不诅咒 + 尝试词条）。 */
	public static HolySword newHolySword(){
		HolySword sword = new HolySword();
		sword.cursed = false;
		sword.cursedKnown = true;
		soodAffix(sword);
		return sword;
	}

	private static void soodAffix(HolySword sword){
		com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller.tryAffix(sword);
	}

	/**
	 * 高阶（tier>=5）近战武器掉落改写：chance 概率改写为一阶神圣之剑；
	 * 前提是背包内没有神王之剑。
	 */
	public static Item maybeReplaceWeapon(Item rolled, float chance){
		if (!(rolled instanceof MeleeWeapon)) return rolled;
		if (((MeleeWeapon) rolled).tier < 5) return rolled;
		if (hasGodKingInBags()) return rolled;
		if (Random.Float() < chance) return newHolySword();
		return rolled;
	}

	//--------------------------------------------------------------
	// 序列化
	//--------------------------------------------------------------

	private static final String FORM = "form";
	private static final String HEAL_POWER = "heal_power";
	private static final String STRIKE_COUNTER = "strike_counter";
	private static final String FIRST_EQUIPPED = "first_equipped";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(FORM, form);
		bundle.put(HEAL_POWER, healPower);
		bundle.put(STRIKE_COUNTER, strikeCounter);
		bundle.put(FIRST_EQUIPPED, firstEquipped);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		form = bundle.contains(FORM) ? bundle.getInt(FORM) : 1;
		healPower = bundle.contains(HEAL_POWER) ? Math.max(0, bundle.getInt(HEAL_POWER)) : 0;
		strikeCounter = bundle.contains(STRIKE_COUNTER) ? Math.max(0, bundle.getInt(STRIKE_COUNTER)) : 0;
		firstEquipped = bundle.contains(FIRST_EQUIPPED) && bundle.getBoolean(FIRST_EQUIPPED);
		syncForm();
	}

	//--------------------------------------------------------------
	// 内部类
	//--------------------------------------------------------------

	/** 圣光魔法伤害源：注册进 AntiMagic.RESISTS，走魔法口径（法术增幅/珠光护手自动生效）。 */
	public static class HolyLightMagic {
	}

	/** 圣剑打击回血：持续 3 回合，每回合回复 ceil(总量/3)。 */
	public static class HolyStrikeHealBuff extends Buff {

		{
			type = buffType.POSITIVE;
			revivePersists = true;
		}

		public int total = 0;
		public int turns = 3;
		public int perTurn = 0;

		public void setup(int total){
			this.total = total;
			this.turns = 3;
			this.perTurn = (int)Math.ceil(total / 3f);
			if (this.perTurn < 1) this.perTurn = 1;
		}

		@Override
		public boolean act(){
			if (total > 0 && target != null && target.isAlive()){
				int h = Math.min(perTurn, total);
				target.heal(h);
				total -= h;
			}
			turns--;
			if (turns <= 0 || total <= 0){
				detach();
				return true;
			}
			spend(TICK);
			return true;
		}

		@Override
		public int icon(){
			return BuffIndicator.HEALING;
		}

		private static final String TOTAL = "total";
		private static final String TURNS = "turns";
		private static final String PER = "per";

		@Override
		public void storeInBundle(Bundle bundle){
			super.storeInBundle(bundle);
			bundle.put(TOTAL, total);
			bundle.put(TURNS, turns);
			bundle.put(PER, perTurn);
		}

		@Override
		public void restoreFromBundle(Bundle bundle){
			super.restoreFromBundle(bundle);
			total = bundle.getInt(TOTAL);
			turns = bundle.getInt(TURNS);
			perTurn = bundle.getInt(PER);
		}
	}

	/** 圣光护盾：持 6 回合后每回合 -1 并治疗自身；仅本技能护盾（不影响其它护盾）。 */
	public static class HolyLightShieldBuff extends ShieldBuff {

		{
			type = buffType.POSITIVE;
		}

		public int holdTurns = 6;

		public void grant(int amount){
			setShield(amount);
		}

		@Override
		public boolean act(){
			if (holdTurns > 0){
				holdTurns--;
			} else {
				if (shielding() > 0){
					decShield(1);
					if (target != null && target.isAlive()){
						target.heal(1);
					}
				} else {
					detach();
					return true;
				}
			}
			if (shielding() <= 0 && holdTurns <= 0){
				detach();
				return true;
			}
			spend(TICK);
			return true;
		}

		@Override
		public int icon(){
			return BuffIndicator.LIGHT_SHIELD;
		}

		private static final String HOLD = "hold";

		@Override
		public void storeInBundle(Bundle bundle){
			super.storeInBundle(bundle);
			bundle.put(HOLD, holdTurns);
		}

		@Override
		public void restoreFromBundle(Bundle bundle){
			super.restoreFromBundle(bundle);
			holdTurns = bundle.contains(HOLD) ? bundle.getInt(HOLD) : 6;
		}
	}

	/** 冷却结束：英雄头顶浮现「已就绪」文字。 */
	private static void announceReady(String msg){
		Hero hero = Dungeon.hero;
		if (hero != null && hero.isAlive() && hero.sprite != null){
			hero.sprite.showStatus(CharSprite.POSITIVE, msg);
		}
	}

	/** 裁决之光冷却。 */
	public static class JudgeCooldown extends FlavourBuff {
		{
			revivePersists = true;
		}
		@Override
		public void detach(){
			//仅在自然结束时提示（英雄仍在场上）
			if (target != null && target == Dungeon.hero && cooldown() <= 0f){
				announceReady(Messages.get(HolySword.class, "judge_ready"));
			}
			super.detach();
		}
		@Override
		public int icon(){ return BuffIndicator.TIME; }
		@Override
		public float iconFadePercent(){ return Math.max(0, visualcooldown() / JUDGE_COOLDOWN); }
	}

	/** 圣光冷却。 */
	public static class HolyLightCooldown extends FlavourBuff {
		{
			revivePersists = true;
		}
		@Override
		public void detach(){
			if (target != null && target == Dungeon.hero && cooldown() <= 0f){
				announceReady(Messages.get(HolySword.class, "holy_light_ready"));
			}
			super.detach();
		}
		@Override
		public int icon(){ return BuffIndicator.TIME; }
		@Override
		public float iconFadePercent(){ return Math.max(0, visualcooldown() / HOLY_LIGHT_COOLDOWN); }
	}
}
