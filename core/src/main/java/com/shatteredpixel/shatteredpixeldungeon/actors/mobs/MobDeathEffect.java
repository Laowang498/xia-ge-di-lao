package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

/**
 * 非 BOSS 怪物的死亡技能/亡语统一入口。
 *
 * 触发时怪物仍保留原位置和关卡引用，适合处理坠落、直接击杀和强制销毁。
 * BOSS 不实现此接口，避免改变现有 BOSS 死亡阶段流程。
 */
public interface MobDeathEffect {

	void onDeath( Object cause );
}
