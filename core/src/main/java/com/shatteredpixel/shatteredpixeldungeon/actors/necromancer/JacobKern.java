/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 雅克布*克恩（亡灵术士专属守护骷髅）：
 * - 亡灵术士首次进入第 2 层时召唤，无限持续，跟随并保护玩家。
 * - 继承 DirectableAlly 框架：未索敌时跟随玩家、索敌时攻击敌对单位、
 *   intelligentAlly（不惊动沉睡/游荡的单位）。
 * - 不可进入下一楼层：crossesFloors = false，换层时留在当前层。
 * - 相邻点击换位（防堵路）由原版 Char.interact 机制天然支持。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.necromancer;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.NecromancerAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SkeletonSprite;
import com.watabou.utils.Random;

public class JacobKern extends DirectableAlly {

	{
		//不可进入下一楼层：留在此层
		crossesFloors = false;

		spriteClass = SkeletonSprite.class;

		HP = HT = 25;
		defenseSkill = 9;

		EXP = 0;
		maxLvl = 0;

		properties.add(Property.UNDEAD);
		properties.add(Property.INORGANIC);
	}

	//召唤时附加亡灵盟友标记（与亡灵军团骷髅一致，死亡不给经验/掉落）
	public void markAsAlly(){
		Buff.affect(this, NecromancerAlly.class);
	}

	//守骸判断：处于 defendPos 守株状态（未转为跟随）即为守骸雅克布。
	//用于亡灵遗骸翻动时精准找到应由"守骸"转为"随从"的这名雅克布。
	public boolean isGuarding(){
		return defendingPos != -1;
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange(2, 10);
	}

	@Override
	public int attackSkill(Char target) {
		return 12;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 5);
	}

	//英雄阵营击杀记账：雅克布击杀敌人时触发传奇击杀天赋（金币掠夺者 / 清晰头脑 / 黑暗收割）
	@Override
	public boolean attack(Char enemy, float dmgMulti, float dmgBonus, float accMulti) {
		boolean hit = super.attack(enemy, dmgMulti, dmgBonus, accMulti);
		if (hit && Dungeon.hero != null && enemy != null){
			LegendTalentFuncs.onHeroAlignedDarkHarvest( Dungeon.hero, enemy );
			//英雄阵营击杀统一记账已移入 Mob.die()
		}
		return hit;
	}

	@Override
	public void rollToDropLoot() {
		//盟友骷髅不掉落
	}

	@Override
	public String description() {
		return Messages.get(this, "desc");
	}
}