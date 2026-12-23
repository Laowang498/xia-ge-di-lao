package com.shatteredpixel.shatteredpixeldungeon.actors.hero;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Swarm;

import java.util.HashMap;

/**
 * 惊天大变（观察者防守）—— 怪物形态分类。
 *
 * 目的：让 AI 按怪物「该怎么打」而不是「离多远」来做决定。
 * 只读数据、无状态，纯查表 + 兜底启发式。
 */
public class MobProfile {

	public enum Archetype {
		MELEE,     // 普通近战：硬拼就行
		EVASIVE,   // 高闪避：站着对拼打不中，只能靠地形/奇袭
		SPLITTER,  // 越打越多：必须在窄道打，限制分裂数量
		TANK       // 高血量：一次打不死，别指望秒
	}

	/** 点名特化：源码已确认的形态，优先级高于下面的启发式。 */
	private static final HashMap<Class<?>, Archetype> REGISTRY = new HashMap<>();
	static {
		REGISTRY.put( Snake.class, Archetype.EVASIVE );
		REGISTRY.put( Swarm.class, Archetype.SPLITTER );
	}

	/** 没登记过的怪靠数值猜形态。attacker 传英雄（用来估命中率），可为 null。 */
	public static Archetype of( Char foe, Char attacker ) {
		Archetype known = REGISTRY.get( foe.getClass() );
		if (known != null) return known;
		if (foe.HT >= 40) return Archetype.TANK;
		if (foe.HT <= 12 && attacker != null && hitChance( attacker, foe ) < 0.35f) return Archetype.EVASIVE;
		return Archetype.MELEE;
	}

	/**
	 * 远程怪：不贴脸时还能打到你的怪。
	 *
	 * Mob.canAttack 基类要求相邻，远程怪自己重写成 Ballistica 打线，所以
	 * 「不贴脸 + canAttack 仍为 true」就是远程。这样不用维护怪名单，新怪自动适用。
	 * 已经是 HeroAI.throwAtFoe 的排除条件，也是守门（DOOR_HOLD）的排除条件。
	 */
	public static boolean isRanged( Char foe, Char hero ) {
		if (!(foe instanceof Mob) || hero == null) return false;
		if (Dungeon.level == null || Dungeon.level.adjacent( foe.pos, hero.pos )) return false;
		return ((Mob)foe).canAttackAtDistance( hero );
	}

	/**
	 * 需要靠地形打的怪。
	 *
	 * 原版只认 EVASIVE（高闪避）/SPLITTER（分裂）—— 实测下来 Gnoll/Statue 这些普通近战怪
	 * 从头到尾一次守门都没触发过。玩家点名要求放宽成「所有非远程怪」：只要怪没有远程手段，
	 * 就退到门后等它进门（怪进门那一回合带的是旧视野 → 被判定奇袭 → 防御归零 → 必定命中）。
	 *
	 * 远程怪这里返回 false：它们会站在射程里原地开火，英雄退到门后只是干等满 12 回合。
	 *
	 * 【C2②】不过这个「false」不再是终判：HeroTactics.coverWanted 会补一条放宽 ——
	 * 远程怪在英雄**能退到关门/视线死角**时也允许守门（门框漏斗），因为门一挡视线它就打不到，
	 * 只能走进来，进门那一拍照旧是奇袭窗口。掩体判据需要 Level/ShadowCaster，所以放在 HeroTactics。
	 */
	public static boolean wantsCover( Char foe, Char hero ) {
		return !isRanged( foe, hero );
	}

	/**
	 * 粗略命中率。原版是两次随机数比大小，这里取期望近似值，只用于形态分类，不参与实际判定。
	 * def<=0 时必定命中（这也是「怪被奇袭/被定身时防御归零」那条路径）。
	 */
	public static float hitChance( Char attacker, Char foe ) {
		float acc = attacker.attackSkill( foe );
		float def = foe.defenseSkill( attacker );
		if (def <= 0) return 1f;
		return acc >= def ? 1f - def / (2f * acc) : acc / (2f * def);
	}
}
