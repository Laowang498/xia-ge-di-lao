/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 诅咒（亡灵术士核心负面效果）：
 * - 层数可叠加（多个来源时层数相加）
 * - 持续回合取各来源的最大值
 * - 回合开始判定（优先度高于怪物，先于怪物行动）：目标当前生命值 < 诅咒层数时，目标死亡（变银灰后消失）
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.CurseSoulParticle;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class Curse extends Buff {

	private int layers = 0;
	private float left = 0f;

	{
		type = buffType.NEGATIVE;
		announced = true;
		//诅咒在怪物行动前结算（优先度高于 MOB_PRIO）：
		//回合开始时若 生命 < 层数，怪物未及攻击/移动即被诅咒致死
		actPriority = MOB_PRIO + 1;
	}

	//叠加层数；持续回合取最大值
	public void curse(int addLayers, float duration){
		layers += addLayers;
		//BOSS 诅咒层数上限：最大生命的 20%（词条模式 10%）——限制「生命 < 层数」的处决阈值，
		//使 BOSS 无法被诅咒无限叠层直接处决（小怪不受影响）。
		if (target != null && Char.hasProp(target, Char.Property.BOSS)){
			float ratio = Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE) ? 0.10f : 0.20f;
			int cap = Math.max(1, Math.round(target.HT * ratio));
			if (layers > cap) layers = cap;
		}
		left = Math.max(left, chessDuration(target, duration));
	}

	public int layers(){
		return layers;
	}

	public float left(){
		return left;
	}

	@Override
	public boolean act() {
		//堵门肌肉男免疫常规伤害，但诅咒是其明确保留的离场手段。
		//它的固定 11 点生命通常高于单次诅咒层数，因此不能沿用普通单位的
		//“生命值低于层数才处决”门槛，否则诅咒看起来完全无效。
		if (target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EventMuscleGuard
				&& target.isAlive()) {
			target.die(this);
			spend(TICK);
			detach();
			return true;
		}
		if (target.isAlive() && target.HP < layers){
			//BOSS 拥有特殊死亡/阶段流程（如天狗需经 damage() 的 HP==0 判定触发
			//PrisonBossLevel.progress() 重建地图与出口），必须走伤害路径而非直接处决，
			//否则会绕过阶段判定导致打完 BOSS 后被困在竞技场无法离开（软锁）。
			if (Char.hasProp(target, Char.Property.BOSS)){
				target.damage(Math.max(target.HP, 1), this);
				//关键：BOSS 的 damage() 可能被以下机制拦截而不直接扣 HP：
				//  阶段无敌（YogDzewa 有巨手时）、
				//  伤害延缓（矮人王三阶段 / 锈蚀巨手 Viscosity.DeferedDamage）、
				//  流血转化（腐烂巨手）。
				//此时 isAlive() 仍为 true 且 HP 仍 < 层数。若此处不消耗回合，
				//act() 会因 return true 而被引擎在同一帧无限重复调用 → 游戏卡死
				//（截图中大量重复"延缓N点伤害"提示即为此现象）。
				//消耗回合后，诅咒每回合只尝试一次，延缓/流血机制在后续回合累积致死。
				spend( TICK );
				left -= TICK;
				if (left <= 0){
					detach();
				}
				return true;
			}
			//死亡特效「灵魂抽离」：精灵染暗紫 + 紫色灵魂粒子升腾 + 地面迸裂 + 诅咒音效（仅视野内）
			if (target.sprite != null){
				target.sprite.hardlight(0.55f, 0.25f, 0.85f);
			}
			if (Dungeon.level.heroFOV[target.pos]){
				Emitter soulEmitter = target.sprite != null ? target.sprite.emitter() : null;
				if (soulEmitter != null){
					soulEmitter.burst(CurseSoulParticle.SOUL, Random.NormalIntRange(16, 24));
				}
				CellEmitter.get(target.pos).burst(CurseSoulParticle.BURST, Random.NormalIntRange(8, 12));
				Sample.INSTANCE.play(Assets.Sounds.CURSED);
			}
			target.die(this);
			//与上方 BOSS 分支同理（BUG 026 同型）：部分单位的 die() 是"延迟死亡"
			//（如七彩镜像 PrismaticImage 只启动死亡计时、不清空 HP），调用后
			//isAlive() 仍为 true 且 HP 仍 < 层数。若此处不消耗回合就 return true，
			//act() 会被引擎在**同一帧**无限重复调用 → 游戏卡死
			//（复现：带「诅咒附加」词条的远程武器命中自己召唤的七彩镜像）。
			//诅咒已完成处决，随即解除自身，避免重复结算与表现重复。
			spend( TICK );
			detach();
			return true;
		}
		spend( TICK );
		left -= TICK;
		if (left <= 0){
			detach();
		}
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.CORRUPT;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.62f, 0.2f, 0.9f);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(layers);
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", layers, (int)left);
	}

	private static final String LAYERS = "layers";
	private static final String LEFT = "left";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(LAYERS, layers);
		bundle.put(LEFT, left);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		layers = bundle.getInt(LAYERS);
		left = bundle.getFloat(LEFT);
	}
}
