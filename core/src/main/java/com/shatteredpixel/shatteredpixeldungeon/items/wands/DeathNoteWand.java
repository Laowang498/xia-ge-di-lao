/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom wand (死亡笔记): 写入名字处决敌人，BOSS 附加 20 回合死亡倒计时。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.wands;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DeathMarkBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cthulhu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTextInput;
import com.watabou.noosa.audio.Sample;

/**
 * 死亡笔记：拥有真正的死亡之密，写下一个单位的名字，其就会死去。
 * 对 BOSS/小BOSS 则附加死亡笔记 BUFF（20 回合后受到 999 点伤害）。
 * 多个同名怪物默认离你最近的死亡。
 * 充能极稀缺：最多 1 层，用完后 300 回合充能 1 层；升级不改变任何数值。
 */
public class DeathNoteWand extends Wand {

	/** 最大充能层数（极稀缺，恒 1）。 */
	private static final int MAX_CHARGES = 1;
	/** 每层充能所需回合数。 */
	private static final float TURNS_PER_CHARGE = 300f;
	/** 秒杀伤害值：大于任何怪物血量（最大 1000）+ 任何护盾吸收量。
	 *  public：事件房肌肉监狱守卫需要按这个值识别"死亡笔记处决"（其 damage() 免疫其它一切伤害）。 */
	public static final int LETHAL_DAMAGE = 99999;

	{
		image = ItemSpriteSheet.WAND_DEATH_NOTE;
	}

	//--------------------------------------------------------------
	// 全局唯一记账（2026-11-05）：本局至多出现 1 把
	//   - roll 阶段：Generator.rollIndex 在已掉过时临时排除本条目（权重定义不变）；
	//   - 兜底：所有 random 出口统一 markDrop，已掉过则替换为基础法杖。
	//--------------------------------------------------------------
	public static Item markDrop( Item result ){
		if (!(result instanceof DeathNoteWand)) return result;
		if (Dungeon.LimitedDrops.DEATH_NOTE.count > 0){
			return new com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile().random();
		}
		Dungeon.LimitedDrops.DEATH_NOTE.count++;
		return result;
	}

	@Override
	public int initialCharges() {
		return 1;
	}

	@Override
	public void updateLevel() {
		//基础仍恒 1 层；「充能上限」词条按法杖口径正常叠加
		maxCharges = MAX_CHARGES + affixChargeCapBonus();
		curCharges = Math.min(curCharges, maxCharges);
	}

	@Override
	public void execute(Hero hero, String action) {

		if (action.equals(AC_ZAP)) {

			if (curCharges > 0) {
				curUser = hero;
				curItem = this;

				final String title = Messages.get(this, "write_title");
				final String prompt = Messages.get(this, "write_prompt");

				// 桌面端：GLFW 不处理系统输入法（IME 上屏的汉字走 WM_IME_CHAR，游戏内 TextField 收不到），
				// 因此改用系统输入框，让玩家能直接打字输入中文名。取消则本回合不消耗充能。
				if (com.watabou.noosa.Game.platform.supportsSystemTextInput()) {
					String name = com.watabou.noosa.Game.platform.promptSystemTextInput(
							title, prompt, "", 20, false);
					if (name != null) {
						tryWriteName(name.trim());
					}
					return;
				}

				// 平台不支持系统输入框（安卓 / macOS 等）：沿用游戏内输入窗
				GameScene.show(new WndTextInput(
						title,
						prompt,
						"",
						20,
						false,
						Messages.get(this, "write_confirm"),
						Messages.get(this, "write_cancel")) {
					@Override
					public void onSelect(boolean positive, String text) {
						if (positive) {
							tryWriteName(text.trim());
						}
					}
				});
			} else {
				super.execute(hero, action); // 充能为 0：原版 fizzle 提示
			}

		} else {
			super.execute(hero, action);
		}
	}

	/**
	 * 名字匹配与处决路由：
	 * 空文本/自己名字/无匹配/已标记 BOSS -> 提示且不消耗；
	 * 普通敌人 -> 立即死亡（最近同名者）；BOSS/小BOSS -> 附加 DeathMarkBuff。
	 */
	private void tryWriteName(String name) {

		if (name.isEmpty()) {
			GLog.w(Messages.get(this, "empty_name"));
			return;
		}
		if (name.equalsIgnoreCase(Dungeon.hero.name())) {
			GLog.w(Messages.get(this, "self_name"));
			return;
		}

		// 全楼层敌人中按名字匹配（忽略大小写），取距英雄最近者
		Mob nearest = null;
		int bestDist = Integer.MAX_VALUE;
		for (Mob m : Dungeon.level.mobs) {
			if (m == null || !m.isAlive()) continue;
			if (m.alignment != Char.Alignment.ENEMY) continue;
			if (!m.name().equalsIgnoreCase(name)) continue;
			int dist = Dungeon.level.distance(curUser.pos, m.pos);
			if (dist < bestDist) {
				bestDist = dist;
				nearest = m;
			}
		}

		if (nearest == null) {
			GLog.w(Messages.get(this, "not_found"));
			return;
		}

		boolean boss = Char.hasProp(nearest, Char.Property.BOSS)
				|| Char.hasProp(nearest, Char.Property.MINIBOSS);

		if (boss) {
			if (nearest.buff(DeathMarkBuff.class) != null) {
				GLog.w(Messages.get(this, "already_marked", nearest.name()));
				return;
			}
			//三阶段克苏鲁免疫死亡笔记：只飘专属台词 + 信息提示，充能照扣（玩家口径 2026-10-29）
			if (nearest.isImmune( DeathMarkBuff.class )) {
				if (nearest.sprite != null) {
					nearest.sprite.showStatus(CharSprite.NEGATIVE, Messages.get(Cthulhu.class, "deathnote_block"));
				}
				GLog.w(Messages.get(Cthulhu.class, "deathnote_block"));
			} else {
				Buff.affect(nearest, DeathMarkBuff.class);
				if (nearest.sprite != null) {
					nearest.sprite.centerEmitter().burst(ShadowParticle.CURSE, 10);
					nearest.sprite.showStatus(CharSprite.WARNING, Messages.get(this, "mark_float"));
				}
				Sample.INSTANCE.play(Assets.Sounds.CURSED);
				GLog.h(Messages.get(this, "boss_marked", nearest.name()));
			}
		} else {
			nearest.damage(LETHAL_DAMAGE, curUser);
			if (nearest.sprite != null) {
				nearest.sprite.centerEmitter().burst(ShadowParticle.CURSE, 12);
				nearest.sprite.showStatus(CharSprite.NEGATIVE, Messages.get(this, "kill_float"));
			}
			Sample.INSTANCE.play(Assets.Sounds.CURSED);
			GLog.h(Messages.get(this, "killed", nearest.name()));
		}

		// 极稀缺充能下渐进鉴定体验不可接受：首次成功写入即鉴定
		if (!isIdentified()) {
			identify();
			curChargeKnown = true;
		}
		// 扣 1 层充能 + 消耗 1 回合 + 刷新快捷栏
		wandUsed();
	}

	@Override
	public void onZap(Ballistica attack) {
		// 无效果：处决通过 tryWriteName 直接完成
	}

	@Override
	public void onHit(MagesStaff staff, Char attacker, Char defender, int damage) {
		// 内嵌巫师魔杖时无额外近战效果
	}

	@Override
	public String statsDesc() {
		return Messages.get(this, "stats_desc");
	}

	/** 挂载自定义平坦充能 ChargeBuff：每回合叠加 1/300 层（极稀缺）。 */
	@Override
	public void charge(Char owner) {
		if (charger == null) {
			charger = new DeathNoteCharger();
		}
		charger.attachTo(owner);
	}

	/** 自定义充能器：300 回合充能 1 层。 */
	public class DeathNoteCharger extends Charger {
		@Override
		public boolean act() {
			//死亡弹幕：充能禁用期间停止自然回充
			if (chargeGainBlocked(target)){
				spend( TICK );
				return true;
			}
			if (curCharges < maxCharges && target.buff(MagicImmune.class) == null) {
				partialCharge += (1f / TURNS_PER_CHARGE) * RingOfEnergy.wandChargeMultiplier(target);
				for (Recharging bonus : target.buffs(Recharging.class)) {
					if (bonus != null && bonus.remainder() > 0f) {
						partialCharge += 0.25f * bonus.remainder();
					}
				}
			}

			while (partialCharge >= 1 && curCharges < maxCharges) {
				partialCharge--;
				curCharges++;
				updateQuickslot();
			}
			if (curCharges == maxCharges) {
				partialCharge = 0;
			}

			spend(TICK);
			return true;
		}
	}
}
