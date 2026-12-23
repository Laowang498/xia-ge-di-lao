/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PinCushion;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultBossElemental;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import java.util.ArrayList;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

@SuppressWarnings({"unchecked"})
public class BouncySlimeBall extends MissileWeapon {

	{
		image = ItemSpriteSheet.BOUNCY_SLIME;
		hitSound = Assets.Sounds.HIT_CRUSH;
		hitSoundPitch = 0.8f;

		tier = 2;
		baseUses = 10; //每使用10次损坏一件
		sticky = false; //不粘在敌人身上，扔出后直接弹回
	}

	//基础1~3：每级+0最低伤害、+1最高伤害
	@Override
	public int min(int lvl) {
		return 1;
	}

	@Override
	public int max(int lvl) {
		return 3 + lvl;
	}

	//基础12点力量，首次升级-1
	@Override
	public int STRReq(int lvl) {
		return 12 - (lvl >= 1 ? 1 : 0);
	}

	//扔出后返回你的身上且不消耗回合：命中后立即弹回背包（仅耐久足够时）
	@Override
	protected void rangedHit(Char enemy, int cell) {
		decrementDurability();
		if (durability > 0 && !spawnedForEffect){
			//直接返回背包（不消耗额外回合）
			if (collect()){
				GLog.i(Messages.get(MissileWeapon.class, "returned"));
				return;
			}
		}
		//耐久耗尽或背包已满：粘敌或落地（复刻父类剩余逻辑）
		if (durability > 0 && !spawnedForEffect){
			boolean doesStick = sticky || enemy instanceof VaultBossElemental;
			if (doesStick && enemy != null && enemy.isActive() && enemy.alignment != Char.Alignment.ALLY){
				PinCushion p = Buff.affect(enemy, PinCushion.class);
				if (p.target == enemy){
					p.stick(this);
					return;
				}
			}
		}
		Dungeon.level.drop(this, cell).sprite.drop();
	}

	//落空时同样弹回背包（不扣耐久，跟随原版落空逻辑）
	@Override
	protected void rangedMiss(int cell) {
		parent = null;
		if (!spawnedForEffect && collect()){
			GLog.i(Messages.get(MissileWeapon.class, "returned"));
			return;
		}
		if (!spawnedForEffect) super.onThrow(cell);
	}

	//合成配方：2个粘咕球合成3个弹力粘液球
	@SuppressWarnings({"unchecked"})
	public static class Recipe extends com.shatteredpixel.shatteredpixeldungeon.items.Recipe.SimpleRecipe {
		{
			inputs = new Class[]{ GooBlob.class };
			inQuantity = new int[]{ 2 };
			cost = 0;
			output = BouncySlimeBall.class;
			outQuantity = 3;
		}

		@Override
		public boolean testIngredients(ArrayList<Item> ingredients) {
			for (Item item : ingredients) {
				if (!(item instanceof GooBlob)) return false;
			}
			return super.testIngredients(ingredients);
		}
	}
}
