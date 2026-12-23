/*
 * 虾哥地牢 - 骑士「盾牌！」核心状态。
 *
 * 口径（与 docs/新增骑士职业 对齐）：
 *  - 盾牌血量 = 20 + 英雄等级；盾牌精通 +25%；绝望之盾 +20%/+40%。
 *  - 主动格挡期间：近战物理伤害全额扣盾血，英雄不受伤害；
 *    远程投掷物只按 50% 伤害扣盾血，其余被盾牌抗掉（英雄不受伤害）。
 *  - 真实伤害（hero.trueDamageFloat）不经过盾牌。
 *  - 盾碎后 70 回合满血恢复；能量吸收在破碎时按累计抵挡量给护盾。
 *  - +1/+2 非格挡时 30%/50% 概率额外抵挡 2~5 / 3~7（不耗盾血）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.knight;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldPool;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Visual;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class KnightShieldBuff extends Buff implements ActionIndicator.Action {

	{
		revivePersists = true;
		type = buffType.POSITIVE;
		actPriority = BUFF_PRIO - 2;
	}

	public int hp = 0;
	public boolean broken = false;
	public boolean active = false;
	/** 本次格挡是否来自「盾牌精通」的回合结束自动格挡（区别于玩家手动开关）。 */
	public boolean autoBlocked = false;
	public int cooldown = 0;
	public int blocked = 0;
	public int throwCooldown = 0;
	public int hookCooldown = 0;
	/** 冲锋冷却：获得一次冲锋后 15 回合内不再触发（避免连续索敌的敌人无限刷新冲锋）。 */
	public int chargeCooldown = 0;
	public final java.util.HashSet<Integer> seenHunters = new java.util.HashSet<>();

	private boolean initialized = false;

	@Override
	public boolean attachTo(Char target) {
		if (!(target instanceof Hero)) return false;
		if (!super.attachTo(target)) return false;
		// 读档时 Char.restoreFromBundle 先恢复 Buff，再恢复职业/天赋：
		// 此刻无法判断职业，初始化推迟到首次 act()。
		Hero hero = (Hero) target;
		if (!initialized && hero.isClassOrMeta(com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.KNIGHT)
				&& (hero.hasTalent(Talent.K_SHIELD) || hero.hasTalent(Talent.K_CHARGE))) {
			maxInit(hero);
		}
		return true;
	}

	private boolean hasShield(Hero hero) {
		return hero.hasTalent(Talent.K_SHIELD);
	}

	private void maxInit(Hero hero) {
		initialized = true;
		if (hasShield(hero)) {
			hp = KnightTalentFuncs.shieldMax(hero);
			broken = false;
		} else {
			hp = 0;
			broken = true;
		}
		cooldown = 0;
	}

	public int max(Hero hero) {
		return KnightTalentFuncs.shieldMax(hero);
	}

	public boolean isBroken() {
		return broken || hp <= 0;
	}

	@Override
	public boolean act() {
		Hero hero = (Hero) target;
		// 读档延迟初始化 / 非骑士误挂时自动清理
		if (!hero.isClassOrMeta(com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.KNIGHT)
				|| (!hero.hasTalent(Talent.K_SHIELD) && !hero.hasTalent(Talent.K_CHARGE))) {
			detach();
			return true;
		}
		if (!initialized) {
			maxInit(hero);
		}
		//头顶盾牌血量条：换层/读档后自动重挂
		com.shatteredpixel.shatteredpixeldungeon.ui.KnightShieldBar.ensure();
		boolean hasShield = hasShield(hero);
		int max = KnightTalentFuncs.shieldMax(hero);

		if (!hasShield) {
			hp = 0;
			broken = true;
		} else {
			if (!broken && hp > max) hp = max;

			if (broken) {
				if (cooldown > 0) cooldown--;
				if (cooldown <= 0) {
					hp = max;
					broken = false;
					blocked = 0;
					if (Dungeon.level != null && Dungeon.level.heroFOV[hero.pos]) {
						GLog.p(Messages.get(this, "restored"));
						Sample.INSTANCE.play(Assets.Sounds.LEVELUP, 0.7f, 1.2f);
					}
				}
			}
		}

		if (throwCooldown > 0) throwCooldown--;
		if (hookCooldown > 0) hookCooldown--;
		if (chargeCooldown > 0) chargeCooldown--;

		// 冲锋：发现处于索敌状态的新敌人
		KnightTalentFuncs.chargeScan(hero);

		if (hasShield && !broken && hp > 0) ActionIndicator.setAction(this);
		spend(TICK);
		return true;
	}

	/** 伤害吸收入口，返回英雄实际要承受的伤害。
	 *  近战/远程物理已在 Hero.defenseProc 中按老鼠守卫 ShieldPool 口径结算；
	 *  这里只兜底直接走 Char.damage 的投掷物（避免与 defenseProc 双重扣盾）。 */
	public int absorb(Hero hero, int dmg, Object src) {
		if (dmg <= 0 || broken || hp <= 0) return dmg;
		if (!hasShield(hero)) return dmg;
		if (hero.trueDamageFloat) return dmg;
		if (src instanceof Buff) return dmg;
		if (!(src instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon)) return dmg;
		if (!active) return dmg;

		int toShield = Math.max(1, Math.round(dmg * 0.5f));
		blockDamage(hero, toShield);
		return 0;
	}

	/** 格挡入口（由 Hero.defenseProc 在护甲 DR 之前调用，与老鼠守卫 ShieldPool 口径一致）。 */
	public void blockDamage(Hero hero, int toShield) {
		if (toShield <= 0 || broken) return;
		blocked += toShield;
		hp -= toShield;
		//飘字显示「本次被盾牌挡下的伤害」，盾牌剩余血量由头顶盾牌条负责显示
		showBlockedDamage(hero, toShield);
		//格挡受击动画：第7排第1~3帧（第3帧是盾牌受击闪光，后续帧是放下盾牌，不播放）
		if (hero.sprite instanceof com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) {
			((com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) hero.sprite).playBlockHit();
		}
		checkShatter(hero);
	}

	private void showBlock(Hero hero) {
		if (hero.sprite != null) {
			hero.sprite.showStatus(CharSprite.NEUTRAL, Messages.get(this, "blocked"));
		}
		if (Dungeon.level != null && Dungeon.level.heroFOV[hero.pos]) {
			Sample.INSTANCE.play(Assets.Sounds.BONES, 0.8f, 0.9f);
		}
	}

	/** 非格挡状态的固定值抵挡（由 defenseProc 调用）。 */
	public void showFlatBlock(Hero hero) {
		showBlock(hero);
	}

	/** 头顶显示本次被盾牌挡下的伤害值（盾牌剩余血量由 KnightShieldBar 显示）。 */
	private void showBlockedDamage(Hero hero, int blockedDmg) {
		if (hero.sprite != null && blockedDmg > 0) {
			hero.sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(blockedDmg),
					com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText.SHIELDING);
		}
		if (Dungeon.level != null && Dungeon.level.heroFOV[hero.pos]) {
			Sample.INSTANCE.play(Assets.Sounds.BONES, 0.8f, 0.9f);
		}
	}

	private void checkShatter(Hero hero) {
		if (hp > 0 || broken) return;
		hp = 0;
		broken = true;
		cooldown = 70;

		if (hero.sprite != null) {
			hero.sprite.showStatus(CharSprite.WARNING, Messages.get(this, "shattered"));
		}
		if (Dungeon.level != null && Dungeon.level.heroFOV[hero.pos]) {
			Sample.INSTANCE.play(Assets.Sounds.SHATTER);
			GLog.w(Messages.get(this, "shattered_log"));
		}

		// 能量吸收：每抵挡 7/5 点伤害，破碎时获得 2 点护盾 × 层数
		int p = hero.pointsInTalent(Talent.K_ENERGY_ABSORB);
		if (p > 0) {
			int per = p >= 2 ? 5 : 7;
			int stacks = blocked / per;
			if (stacks > 0) {
				KnightAbsorbShield shield = Buff.affect(hero, KnightAbsorbShield.class);
				shield.delay(p >= 2 ? 8f : 6f);
				shield.setShield(stacks * 2);
				if (hero.sprite != null) {
					hero.sprite.showStatus(CharSprite.POSITIVE, "+" + (stacks * 2));
				}
				GLog.p(Messages.get(this, "absorb", stacks * 2));
			}
		}
	}

	//==================== 主动按钮 ====================

	@Override
	public String actionName() {
		return Messages.get(this, "action_name");
	}

	@Override
	public int actionIcon() {
		return HeroIcon.KNIGHT_SHIELD;
	}

	@Override
	public Visual primaryVisual() {
		return new HeroIcon(this);
	}

	@Override
	public int indicatorColor() {
		return broken ? 0x777777 : 0xC0C0C0;
	}

	@Override
	public void doAction() {
		final Hero hero = (Hero) target;
		boolean mastery = hero.subClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.HOLY_KNIGHT
				&& hero.pointsInTalent(Talent.K_SHIELD_MASTERY) > 0;
		boolean canThrow = hero.hasTalent(Talent.K_SHIELD_THROW)
				&& KnightTalentFuncs.equippedShield(hero) != null;

		if (mastery && canThrow) {
			GameScene.show(new WndOptions(new HeroIcon(this),
					Messages.get(this, "action_name"),
					Messages.get(this, "choose"),
					Messages.get(this, "hook"),
					Messages.get(this, "throw")) {
				@Override
				protected void onSelect(int index) {
					if (index == 0) KnightTalentFuncs.doHook(hero);
					else KnightTalentFuncs.doShieldThrow(hero);
				}
			});
		} else if (canThrow) {
			GameScene.show(new WndOptions(new HeroIcon(this),
					Messages.get(this, "action_name"),
					Messages.get(this, "choose"),
					Messages.get(this, "block_toggle"),
					Messages.get(this, "throw")) {
				@Override
				protected void onSelect(int index) {
					if (index == 0) toggleBlock(hero);
					else KnightTalentFuncs.doShieldThrow(hero);
				}
			});
		} else if (mastery) {
			KnightTalentFuncs.doHook(hero);
		} else {
			toggleBlock(hero);
		}
	}

	private void toggleBlock(Hero hero) {
		if (broken) {
			GLog.w(Messages.get(this, "broken_warn", cooldown));
			return;
		}
		active = !active;
		autoBlocked = false;
		GLog.i(active ? Messages.get(this, "block_on") : Messages.get(this, "block_off"));
		if (hero.sprite != null) {
			hero.sprite.showStatus(CharSprite.NEUTRAL,
					Messages.get(this, active ? "block_on_short" : "block_off_short"));
			if (active && hero.sprite instanceof com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) {
				//第六排第1~3帧：举盾动作，第3帧为持盾定格（第4/5帧是放下盾牌，不播）
				((com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) hero.sprite).enterBlockStance();
			} else {
				hero.sprite.idle();
			}
		}
		ActionIndicator.setAction(this);
		hero.spendAndNext(1f);
	}

	/**
	 * 盾牌精通：英雄回合结束 → 自动进入格挡，覆盖敌人回合。
	 * 下个英雄回合开始由 endAutoBlock() 撤销，绝不常驻。
	 */
	public void startAutoBlock() {
		if (!(target instanceof Hero)) return;
		Hero hero = (Hero) target;
		if (hero.subClass != com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.HOLY_KNIGHT) return;
		if (hero.pointsInTalent(Talent.K_SHIELD_MASTERY) <= 0) return;
		if (broken || hp <= 0) return;
		active = true;
		autoBlocked = true;
		if (hero.sprite instanceof com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) {
			//自动格挡同样要摆出持盾动作（用户反馈：自动格挡时没有格挡动画）
			((com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite) hero.sprite).enterBlockStance();
		} else if (hero.sprite != null) {
			hero.sprite.idle();
		}
	}

	/** 撤销自动格挡：英雄下个回合开始调用（被控制跳过回合时同样会走到这里，格挡随之被打断）。 */
	public void endAutoBlock() {
		if (!(target instanceof Hero)) return;
		Hero hero = (Hero) target;
		boolean mastery = hero.subClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.HOLY_KNIGHT
				&& hero.pointsInTalent(Talent.K_SHIELD_MASTERY) > 0;
		if (!autoBlocked && !mastery) return;
		autoBlocked = false;
		active = false;
		if (hero.sprite != null) hero.sprite.idle();
	}

	@Override
	public void detach() {
		//护盾破碎/天赋移除后不能留下已失效的主动按钮与头顶盾牌条
		ActionIndicator.clearAction(this);
		com.shatteredpixel.shatteredpixeldungeon.ui.KnightShieldBar.removeBar();
		super.detach();
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}

	@Override
	public String name() {
		return Messages.get(this, "name");
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", hp, max((Hero) target), cooldown);
	}

	private static final String HP = "knight_shield_hp";
	private static final String BROKEN = "knight_shield_broken";
	private static final String ACTIVE = "knight_shield_active";
	private static final String AUTO = "knight_shield_auto";
	private static final String COOLDOWN = "knight_shield_cooldown";
	private static final String BLOCKED = "knight_shield_blocked";
	private static final String THROW_CD = "knight_shield_throw_cd";
	private static final String HOOK_CD = "knight_shield_hook_cd";
	private static final String CHARGE_CD = "knight_shield_charge_cd";
	private static final String INIT = "knight_shield_init";
	private static final String SEEN = "knight_shield_seen";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(HP, hp);
		bundle.put(BROKEN, broken);
		bundle.put(ACTIVE, active);
		bundle.put(AUTO, autoBlocked);
		bundle.put(COOLDOWN, cooldown);
		bundle.put(BLOCKED, blocked);
		bundle.put(THROW_CD, throwCooldown);
		bundle.put(HOOK_CD, hookCooldown);
		bundle.put(CHARGE_CD, chargeCooldown);
		bundle.put(INIT, initialized);
		int[] seen = new int[seenHunters.size()];
		int i = 0;
		for (Integer id : seenHunters) seen[i++] = id;
		bundle.put(SEEN, seen);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		hp = bundle.getInt(HP);
		broken = bundle.getBoolean(BROKEN);
		active = bundle.getBoolean(ACTIVE);
		autoBlocked = bundle.getBoolean(AUTO);
		cooldown = bundle.getInt(COOLDOWN);
		blocked = bundle.getInt(BLOCKED);
		throwCooldown = bundle.getInt(THROW_CD);
		hookCooldown = bundle.getInt(HOOK_CD);
		chargeCooldown = bundle.getInt(CHARGE_CD);
		initialized = bundle.getBoolean(INIT);
		seenHunters.clear();
		for (int id : bundle.getIntArray(SEEN)) seenHunters.add(id);
	}
}
