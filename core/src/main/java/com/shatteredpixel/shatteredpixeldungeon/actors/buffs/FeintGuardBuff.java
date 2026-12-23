/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 剑术大师「防守反击」：刺剑武技（虚晃/Feint）位移期间的格挡效果
 * - 复用 ParryStanceBuff 的全部拦截逻辑（免疫伤害/反弹/反眩晕）
 * - Feint.activate 施加，跳跃落地回调中移除
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.watabou.noosa.Image;

public class FeintGuardBuff extends ParryStanceBuff {

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.2f, 0.9f, 0.8f);
	}

	@Override
	public String toString() {
		return "格挡反击";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "剑术：武技位移期间处于格挡状态，免疫一切伤害与硬控，格挡的首次攻击将反弹原伤害。";
	}
}
