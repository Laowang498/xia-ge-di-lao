/*
 * 宝可梦模式·技能图标（16×16，来源 interfaces/pet_skills.png，8 列 × 2 行）。
 * 技能 ID 1~9 对应图集顺序；ID 0（无）回落到第 1 格。
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.Image;

public class PetSkillIcon extends Image {

	public static final int SIZE = 16;

	public PetSkillIcon( int skillId ){
		super( Assets.Interfaces.PET_SKILLS, 0, 0, SIZE, SIZE );
		setSkill( skillId );
	}

	public void setSkill( int skillId ){
		int idx = Math.max( 0, skillId - 1 );
		//10~14 暂用现有图标占位（新图标待美术审核后替换）
		switch (skillId){
			case 10: idx = 1; break;  //扰乱 → 毒液（紫色）
			case 11: idx = 8; break;  //加速飞行 → 投矛
			case 12: idx = 0; break;  //跳砸 → 冲撞
			case 13: idx = 0; break;  //冲撞 → 冲撞
			case 14: idx = 7; break;  //冰霜场 → 雪原硬化
			case 18: idx = 8; break;  //迅捷步伐 → 投矛（占位）
			case 19: idx = 0; break;  //重金打击 → 冲撞（占位）
			case 20: idx = 7; break;  //护盾重构 → 雪原硬化（占位）
			case 21: idx = 7; break;  //燃盾打击 → 雪原硬化（占位）
			case 22: idx = 6; break;  //乱棍击打 → 双钳（占位）
			case 23: idx = 7; break;  //盾击 → 雪原硬化（占位）
			case 24: idx = 7; break;  //护盾转移 → 雪原硬化（占位）
			case 25: idx = 5; break;  //强化体魄 → 蟹壳防御（占位）
			case 26: idx = 3; break;  //啃咬 → 啃咬（占位）
			case 27: idx = 1; break;  //心智扰乱 → 毒液（占位）
			case 28: idx = 7; break;  //穿戴护甲 → 雪原硬化（占位）
			case 29: idx = 2; break;  //吐泥 → 硬化（占位）
			case 30: idx = 7; break;  //土元素之击 → 雪原硬化（占位）
			case 31: idx = 0; break;  //砸击 → 冲撞（占位）
			case 32: idx = 8; break;  //为了鼠王 → 投矛（占位）
			case 33: idx = 5; break;  //支援我 → 蟹壳防御（占位）
			case 34: idx = 7; break;  //骨粉 → 雪原硬化（占位）
			case 35: idx = 1; break;  //性感露骨 → 毒液（占位）
			case 36: idx = 8; break;  //锁链 → 投矛（占位）
			case 37: idx = 8; break;  //铁索连环 → 投矛（占位）
			case 38: idx = 0; break;  //附金打击 → 冲撞（占位）
			default: break;
		}
		frame( (idx % 8) * SIZE, (idx / 8) * SIZE, SIZE, SIZE );
	}
}
