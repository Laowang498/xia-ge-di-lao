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

package com.shatteredpixel.shatteredpixeldungeon.levels.traps;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoTrap;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;

public abstract class Trap implements Bundlable {

	//trap colors
	public static final int RED     = 0;
	public static final int ORANGE  = 1;
	public static final int YELLOW  = 2;
	public static final int GREEN   = 3;
	public static final int TEAL    = 4;
	public static final int VIOLET  = 5;
	public static final int WHITE   = 6;
	public static final int GREY    = 7;
	public static final int BLACK   = 8;

	//trap shapes
	public static final int DOTS        = 0;
	public static final int WAVES       = 1;
	public static final int GRILL       = 2;
	public static final int STARS       = 3;
	public static final int DIAMOND     = 4;
	public static final int CROSSHAIR   = 5;
	public static final int LARGE_DOT   = 6;
	//专属图案（2026-11-02）：terrain_features.png 第 15 行（key 240~255）整行空着，这里占两格：
	//240 = 激活态（金冠，色必须配 RED），248 = 失效态（黑冠，即 color=BLACK 那一格）。
	//目前只有首领强化陷阱用；放在别的颜色上会落到 241~255 的空格，画不出来。
	public static final int CROWN       = 15;

	public int color;
	public int shape;

	public int pos;
	public boolean reclaimed = false; //if this trap was spawned by reclaim trap
	//惊天大变（观察者防守）：这枚陷阱是玩家（观察者）埋下去的。
	//只干一件事：它打中英雄时那笔伤害算进观察者的能量（见 SpectatorMode.onHeroDamaged），
	//引擎自己生成的同类陷阱不算。写法照抄上面的 reclaimed —— 一样要进存档，
	//否则读档回来「玩家埋的」这个身份就丢了。
	public boolean playerLaid = false;

	public boolean visible;
	public boolean active = true;
	public boolean disarmedByActivation = true;

	//拆包神器布置的陷阱：对怪物不可见。
	//引擎里 Terrain.TRAP 只有 AVOID、没有 PASSABLE，怪物寻路会把陷阱格当墙绕开；
	//这个标记只让敌方怪物在寻路掩码/落点判定里无视该格（Mob.pathPassable / Mob.cellIsPathable），
	//英雄与友军仍照常看见并绕开。必须进存档，否则读档后怪物又开始绕行。
	public boolean hiddenFromMobs = false;
	
	public boolean canBeHidden = true;
	public boolean canBeSearched = true;

	public boolean avoidsHallways = false; //whether this trap should avoid being placed in hallways

	public Trap set(int pos){
		this.pos = pos;
		return this;
	}

	public Trap reveal() {
		visible = true;
		GameScene.updateMap(pos);
		return this;
	}

	public Trap hide() {
		if (canBeHidden) {
			visible = false;
			GameScene.updateMap(pos);
			return this;
		} else {
			return reveal();
		}
	}

	public void trigger() {
		if (active) {
			if (Dungeon.level.heroFOV[pos]) {
				Sample.INSTANCE.play(Assets.Sounds.TRAP);
			}
			if (disarmedByActivation) disarm();
			Dungeon.level.discover(pos);
			Bestiary.setSeen(getClass());
			Bestiary.countEncounter(getClass());

			//亡灵术士·黑暗之盾：状态类陷阱可被完全抵挡（消耗一次充能，本陷阱的伤害与效果均不生效）
			if (blockableByDarkShield()
					&& Dungeon.hero != null && Dungeon.hero.isAlive() && Dungeon.hero.pos == pos
					&& NecromancerTalentFuncs.tryBlockTrapEffect(Dungeon.hero)) {
				return;
			}

			//黑暗法师·黑暗护盾：踩中的状态类陷阱同样整陷阱抵挡（伤害+状态）
			if (blockableByDarkShield()){
				com.shatteredpixel.shatteredpixeldungeon.actors.Char presser =
						com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(pos);
				if (presser instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkMage
						&& ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkMage)presser)
								.blockTrapWithDarkShield()) {
					return;
				}
			}

			activate();
		}
	}

	/**
	 * 该陷阱是否属于「黑暗之盾可完全抵挡」的状态类陷阱（亡灵术士 NC_VIKJA_DARK_SHIELD）。
	 * 仅列入“直接对踩中者施加负面状态/位移”的陷阱；闪电/火焰/毒气等 blob 元素伤害陷阱、
	 * 以及爆炸/落石等伤害类陷阱不在此列（伤害仍走 Char.damage 的远程/陷阱拦截或专属伤害源）。
	 */
	public boolean blockableByDarkShield(){
		return this instanceof GrippingTrap
				|| this instanceof FlashingTrap
				|| this instanceof OozeTrap
				|| this instanceof PoisonDartTrap
				|| this instanceof WeakeningTrap
				|| this instanceof RockfallTrap
				|| this instanceof GnollRockfallTrap
				|| this instanceof PitfallTrap
				|| this instanceof TeleportationTrap
				|| this instanceof WarpingTrap
				|| this instanceof DistortionTrap
				|| this instanceof DisarmingTrap;
	}

	public abstract void activate();

	public void disarm(){
		active = false;
		Dungeon.level.disarmTrap(pos);
	}

	//returns the depth value the trap should use for determining its power
	//If the trap is part of the level, it should use the true depth
	//If it's not part of the level (e.g. effect from reclaim trap), use scaling depth
	protected int scalingDepth(){
		return (reclaimed || Dungeon.level.traps.get(pos) != this) ? Dungeon.scalingDepth() : Dungeon.depth;
	}

	public String name(){
		return Messages.get(this, "name");
	}

	public String desc() {
		String desc = "";
		if (!active){
			desc += Messages.get(WndInfoTrap.class, "inactive") + "\n\n";
		}
		desc += Messages.get(this, "desc");
		return desc;
	}

	private static final String POS	= "pos";
	private static final String VISIBLE	= "visible";
	private static final String ACTIVE = "active";
	private static final String PLAYER_LAID = "playerLaid";
	private static final String HIDDEN_FROM_MOBS = "hiddenFromMobs";

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		pos = bundle.getInt( POS );
		visible = bundle.getBoolean( VISIBLE );
		if (bundle.contains(ACTIVE)){
			active = bundle.getBoolean(ACTIVE);
		}
		if (bundle.contains(PLAYER_LAID)){
			playerLaid = bundle.getBoolean(PLAYER_LAID);
		}
		if (bundle.contains(HIDDEN_FROM_MOBS)){
			hiddenFromMobs = bundle.getBoolean(HIDDEN_FROM_MOBS);
		}
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		bundle.put( POS, pos );
		bundle.put( VISIBLE, visible );
		bundle.put( ACTIVE, active );
		bundle.put( PLAYER_LAID, playerLaid );
		bundle.put( HIDDEN_FROM_MOBS, hiddenFromMobs );
	}

	//this buff is used to keep track of hazards recently affecting a character
	public static class HazardAssistTracker extends FlavourBuff{
		public static final float DURATION = 50f;
	}
}
