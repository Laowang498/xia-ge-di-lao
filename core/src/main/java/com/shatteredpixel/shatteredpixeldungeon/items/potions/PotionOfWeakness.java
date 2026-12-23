/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 虚弱药水（2026-10-29 玩家需求）。
 * 扔出爆炸时对 3×3（1 范围）内的敌方单位施加虚弱 15 回合；BOSS 减半为 7 回合。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.potions;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;

public class PotionOfWeakness extends Potion {

	{
		icon = ItemSpriteSheet.Icons.POTION_WEAKNESS;
	}

	@Override
	public void shatter( int cell ) {
		splash( cell );
		if (Dungeon.level.heroFOV[cell]) {
			identify();
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
		}

		for (int offset : PathFinder.NEIGHBOURS9) {
			int c = cell + offset;
			if (c < 0 || c >= Dungeon.level.length() || Dungeon.level.solid[c]) continue;
			Char ch = Actor.findChar( c );
			if (ch == null || ch.alignment != Char.Alignment.ENEMY) continue;
			//女巫被动 ×1.5：虚弱负面时长延长
			Buff.prolong( ch, Weakness.class, Math.round((ch.properties().contains( Char.Property.BOSS ) ? 7f : 15f)
					* com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs.witchPotionMult()) );
		}
	}

	@Override
	public int value() {
		return isKnown() ? 30 * quantity : super.value();
	}
}
