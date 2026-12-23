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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BorrowedArmorBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.Affix;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HermitCrabSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class HermitCrab extends Crab {

	{
		spriteClass = HermitCrabSprite.class;

		HP = HT = 25; //+67% HP
		baseSpeed = 1f; //-50% speed

		//3x more likely to drop meat, and drops a guaranteed armor
		lootChance = 0.5f;
	}

	@Override
	public void rollToDropLoot() {
		super.rollToDropLoot();

		if (Dungeon.hero.lvl <= maxLvl + 2){
			Dungeon.level.drop(Generator.randomArmor(), pos).sprite.drop();
		}
	}

	// ---------------- 地牢之奕「缩壳」技能（2026-12-11，仅 2★/3★ 寄居蟹生效，水晶螃蟹无此技能） ----------------
	public static final int CHESS_SHELL_DURATION = 3;
	public static final int CHESS_SHELL_CD = 6;
	private int chessShellTurns = 0;
	private int chessShellCd = 0;

	public int chessShellCooldownRemaining() {
		return Math.max( 0, chessShellCd );
	}

	@Override
	public void makeChessUnit( com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit ) {
		super.makeChessUnit( unit );
		if (unit != null) {
			chessShellTurns = 0;
			chessShellCd = 0;
		}
	}

	@Override
	protected boolean act() {
		if (chessUnit != null && dueling) {
			ChessSkillBuffs.HermitShell shell = buff( ChessSkillBuffs.HermitShell.class );
			if (chessShellTurns > 0) {
				if (shell == null) {
					shell = Buff.affect( this, ChessSkillBuffs.HermitShell.class );
				}
				shell.setTurnsLeft( chessShellTurns );
				chessShellTurns--;
				spend( TICK );
				return true;
			}
			if (shell != null) {
				shell.detach();
				chessShellCd = chessRepeatCooldown(CHESS_SHELL_CD);
				return super.act();
			}
			boolean silenced = Silence.isSilenced( this );
			if (chessShellCd > 0 && !silenced) {
				chessShellCd--;
			}
			if (chessShellCd <= 0 && !silenced && enemy != null && enemy.isAlive() && isChessOpponent( enemy )) {
				chessShellTurns = CHESS_SHELL_DURATION;
				com.shatteredpixel.shatteredpixeldungeon.ChessKit.activeSkillCast(this);
				ChessSkillBuffs.HermitShell activeShell = Buff.affect( this, ChessSkillBuffs.HermitShell.class );
				activeShell.setTurnsLeft( chessShellTurns );
				if (sprite != null && sprite.visible) {
					sprite.showStatus( CharSprite.POSITIVE, "缩壳!" );
				}
				chessShellTurns--;
				spend( TICK );
				return true;
			}
		}
		return super.act();
	}

	@Override
	public int drRoll() {
		// 棋局内走 ChessUnit/缩壳（3~5）与装备防御口径，不额外叠加主线 2~6
		if (chessUnit != null) {
			return super.drRoll();
		}
		int dr = super.drRoll() + 2; //2-6 DR total, up from 0-4
		Armor a = BorrowedArmorBuff.armorOf( this );
		if (a != null){
			dr += Random.NormalIntRange( a.DRMin(), a.DRMax() );
			dr += BorrowedArmorBuff.affix( this, Affix.DEFENSE );
		}
		return Math.max( 0, dr );
	}

	@Override
	public int damageRoll(){
		return Math.max( 1, super.damageRoll() + BorrowedArmorBuff.attackBonus( this ) );
	}

	@Override
	public int attackSkill( Char target ){
		return Math.max( 1, Math.round( super.attackSkill( target )
				* BorrowedArmorBuff.accuracyMultiplier( this ) ) );
	}

	@Override
	public int defenseSkill( Char enemy ){
		return Math.max( 0, Math.round( BorrowedArmorBuff
				.evasionFactor( this, super.defenseSkill( enemy ) ) ) );
	}

	@Override
	public int defenseProc( Char enemy, int damage ){
		damage = BorrowedArmorBuff.proc( this, enemy, damage );
		return super.defenseProc( enemy, damage );
	}

	@Override
	public int glyphLevel( Class<? extends Armor.Glyph> cls ){
		//只认「借来的护甲」；不再叠加 super（保护光环会把英雄刻印共享给附近友军，
		//会让寄居蟹吃到涌流 Flow 的水上加速与沉重 Bulk 的门格减速）。
		return BorrowedArmorBuff.glyphLevel( this, cls );
	}

	/** 寄居蟹不继承「大型」属性（精英 Giant 词缀会让它无法正常过门/走窄道）。 */
	@Override
	public java.util.HashSet<Property> properties(){
		java.util.HashSet<Property> props = super.properties();
		props.remove( Property.LARGE );
		return props;
	}

	/** 面板/技能使用的最大防御（基础 4 + 被动 2 + 借来的护甲）。 */
	public int maxDefense(){
		int dr = 6;
		Armor a = BorrowedArmorBuff.armorOf( this );
		if (a != null){
			dr += Math.max( 0, a.DRMax() );
			dr += BorrowedArmorBuff.affix( this, Affix.DEFENSE );
		}
		return Math.max( 0, dr );
	}

	/** 死亡时立即归还借来的玩家护甲，避免死亡动画/尸体清理期间护甲丢失。 */
	@Override
	public void die( Object cause ){
		BorrowedArmorBuff b = buff( BorrowedArmorBuff.class );
		if (b != null) b.detach();
		super.die( cause );
	}

	private static final String CHESS_SHELL_TURNS_KEY = "chess_shell_turns";
	private static final String CHESS_SHELL_CD_KEY = "chess_shell_cd";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		if (chessUnit != null) {
			bundle.put( CHESS_SHELL_TURNS_KEY, chessShellTurns );
			bundle.put( CHESS_SHELL_CD_KEY, chessShellCd );
		}
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		if (bundle.contains( CHESS_SHELL_TURNS_KEY )) {
			chessShellTurns = Math.max( 0, bundle.getInt( CHESS_SHELL_TURNS_KEY ) );
		}
		if (bundle.contains( CHESS_SHELL_CD_KEY )) {
			chessShellCd = Math.max( 0, bundle.getInt( CHESS_SHELL_CD_KEY ) );
		}
	}

}
