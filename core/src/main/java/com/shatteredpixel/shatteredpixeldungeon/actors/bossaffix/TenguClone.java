/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 词条挑战·天狗分身（Tengu 的四角分身，仅 AFFIX_CHALLENGE 词条挑战模式由本体召唤）：
 * - 完全伪装：名字/外观/描述与本体一致（含本体词条描述文本），本体死亡时一并清除；
 * - 属性：HP=HT=召唤瞬间本体当前血量；伤害=本体伤害骰(6~12)×35%（困难词条挑战×50%）；
 *   命中/防御/护甲与本体相同（近战命中10/远程命中20、闪避15、护甲骰0~5）；
 * - 行为：只进行普攻（远程弹道，与本体制导一致），不使用本体技能；
 * - 不继承 BOSS 词条（无 BossAffixBuff，描述文本为快照复制）；无掉落无经验；
 * - 挂 SummonedMark（召唤物口径）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.TenguSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class TenguClone extends Mob {

	{
		spriteClass = TenguSprite.class;

		EXP = 0;
		maxLvl = 0;
		defenseSkill = 15;

		//免疫与本体一致
		immunities.add( Roots.class );
		immunities.add( Blindness.class );
		immunities.add( Dread.class );
		immunities.add( Terror.class );
	}

	private int ownerId = -1;          //所属本体 id（换位/死亡清场用）
	private String originName = null;  //本体名字快照（完全伪装）
	private String descAddon = null;   //本体词条描述快照（不继承词条 buff，仅文本伪装）
	private int dmgMin = 2;            //伤害下限（召唤时按困难词条设置计算）
	private int dmgMax = 4;            //伤害上限

	/** 召唤时初始化：以本体当前状态为模板（HP=HT=本体当前血量）。 */
	public void init( Tengu origin, int cell ){
		ownerId = origin.id();
		originName = Messages.get( Tengu.class, "name" );
		descAddon = BossAffixFuncs.descriptionAddon( origin );

		HT = Math.max( 1, origin.HP );
		HP = HT;

		float mult = BossAffixFuncs.harderAffixChallenge() ? 0.5f : 0.35f;
		dmgMin = Math.max( 1, Math.round( 6 * mult ) );
		dmgMax = Math.max( dmgMin, Math.round( 12 * mult ) );

		pos = cell;
		state = HUNTING;
	}

	/** 所属本体 id（Tengu 换位/清场判定用）。 */
	public int ownerId(){
		return ownerId;
	}

	@Override
	public String name() {
		return originName != null ? originName : super.name();
	}

	@Override
	public String description() {
		return Messages.get( Tengu.class, "desc" );
	}

	@Override
	public String info(){
		String desc = description();
		//词条描述为召唤瞬间本体的快照（本体词条不继承，仅文本完全伪装）
		if (descAddon != null){
			desc += "\n\n" + descAddon;
		}
		return desc;
	}

	//远程弹道普攻，与本体制导一致
	@Override
	protected boolean canAttack( Char enemy ) {
		return new Ballistica( pos, enemy.pos, Ballistica.PROJECTILE).collisionPos == enemy.pos;
	}

	@Override
	public int attackSkill( Char target ) {
		if (Dungeon.level.adjacent(pos, target.pos)){
			return 10;
		} else {
			return 20;
		}
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( dmgMin, dmgMax );
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 5);
	}

	private static final String OWNER_ID    = "owner_id";
	private static final String ORIGIN_NAME = "origin_name";
	private static final String DESC_ADDON  = "desc_addon";
	private static final String DMG_MIN     = "dmg_min";
	private static final String DMG_MAX     = "dmg_max";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( OWNER_ID, ownerId );
		if (originName != null) bundle.put( ORIGIN_NAME, originName );
		if (descAddon != null) bundle.put( DESC_ADDON, descAddon );
		bundle.put( DMG_MIN, dmgMin );
		bundle.put( DMG_MAX, dmgMax );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		ownerId = bundle.getInt( OWNER_ID );
		if (bundle.contains( ORIGIN_NAME )) originName = bundle.getString( ORIGIN_NAME );
		if (bundle.contains( DESC_ADDON )) descAddon = bundle.getString( DESC_ADDON );
		dmgMin = bundle.getInt( DMG_MIN );
		dmgMax = bundle.getInt( DMG_MAX );
	}
}
