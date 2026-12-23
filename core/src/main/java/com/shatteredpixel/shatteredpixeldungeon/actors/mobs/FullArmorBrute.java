/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 全甲暴徒：11~14层常规怪（22%概率替换原版暴徒）。
 * 属性：HP50 / 攻5~16 / 防6~14 / 命中20 / 闪避10 / 经验10。
 * 被动·护盾：每回合首次受到非魔法伤害导致血量减少后，获得护盾（值=实际伤害）持续2回合，
 * 护盾不叠加（已有护盾时不刷新），护盾为原版护盾同时吸收后续伤害；
 * 护盾存在时攻击力提升 护盾值×0.1~×0.4（每次攻击随机，随护盾实时变化）。
 * 诅咒无视护盾（诅咒致死为直接处决，天然绕过护盾）。
 * 掉落：金币40%（数量随深度）；10%掉落2~4阶随机防具（自带30%诅咒）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArmorShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MailArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ScaleArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MasterThievesArmband;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.FullArmorBruteSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;

public class FullArmorBrute extends Mob {

	@Override
	public void advanceChessOpening(int turns) {
		chessDefBoostCd = Math.max(0, chessDefBoostCd - turns);
	}

	{
		spriteClass = FullArmorBruteSprite.class;

		HP = HT = 50;
		defenseSkill = 10;

		EXP = 10;
		maxLvl = 20;

		lootChance = 0.4f; //金币40%
	}

	public static final int CHESS_DEF_BOOST_CD = 9;
	public static final float CHESS_DEF_BOOST_DURATION = 5f;
	private int chessDefBoostCd = 0;

	@Override
	public void makeChessUnit( com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit ) {
		super.makeChessUnit( unit );
		//2026-12-10 冷却语义统一：无初始冷却的主动技能开局也进入正常冷却
		if ( unit != null ) chessDefBoostCd = CHESS_DEF_BOOST_CD;
	}

	public int chessDefBoostCooldownRemaining() {
		return Math.max(0, chessDefBoostCd);
	}

	//本回合是否已触发过护盾（每回合首次限制，act()开头重置）
	private boolean shieldTriggeredThisTurn = false;

	//护盾存在的攻击加成：护盾值×0.1~0.4（每次攻击随机取整，随护盾实时变化）
	protected int shieldBoost(){
		if (chessUnit != null) return 0;
		ArmorShieldBuff sb = buff( ArmorShieldBuff.class );
		if (sb == null || sb.shielding() <= 0) return 0;
		return Math.round( sb.shielding() * Random.Float( 0.1f, 0.4f ) );
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 5, 16 ) + shieldBoost();
	}

	@Override
	public int attackSkill( Char target ) {
		return 20;
	}

	@Override
	public int drRoll() {
		int dr = Random.NormalIntRange( 6, 14 );
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.FullArmorDefBoost boost =
				buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.FullArmorDefBoost.class );
		if (boost != null) {
			dr += boost.bonus();
		}
		return dr;
	}

	@Override
	public boolean act() {
		shieldTriggeredThisTurn = false;
		if (chessUnit != null && dueling) {
			boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced( this );
			if (chessDefBoostCd > 0 && !silenced) {
				chessDefBoostCd--;
			}
			if (chessDefBoostCd <= 0 && !silenced && enemy != null && enemy.isAlive()) {
				int star = Math.max( 1, Math.min( 3, chessUnit.star ) );
				int bonus = star >= 3 ? 7 : star == 2 ? 4 : 2;
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.FullArmorDefBoost boost =
						Buff.prolong( this, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.FullArmorDefBoost.class,
								CHESS_DEF_BOOST_DURATION );
				boost.setBonus( bonus );
				chessDefBoostCd = chessCastCooldown(CHESS_DEF_BOOST_CD);
				if (sprite != null) {
					sprite.showStatus( CharSprite.POSITIVE, "防御+" + bonus );
				}
			}
		}
		return super.act();
	}

	//受击后触发护盾：每回合首次 + 非魔法伤害 + 导致血量减少 + 无护盾（不叠加）
	@Override
	public void damage( int dmg, Object src ) {
		int beforeHP = HP;
		super.damage( dmg, src );
		if (chessUnit != null) return;
		if (dmg <= 0 || HP >= beforeHP || !isAlive() || shieldTriggeredThisTurn) return;
		//魔法伤害（法杖/黑暗权杖/诅咒等 AntiMagic.RESISTS 源集合）不触发
		if (src == null || AntiMagic.RESISTS.contains( src.getClass() )) return;
		//护盾不叠加：已有护盾时保留现有护盾，不刷新
		if (buff( ArmorShieldBuff.class ) != null) return;

		ArmorShieldBuff sb = Buff.affect( this, ArmorShieldBuff.class );
		sb.setBlock( dmg, false );
		shieldTriggeredThisTurn = true;

		if (sprite != null){
			sprite.showStatus( CharSprite.POSITIVE, Messages.get(this, "shield_gain") + " " + dmg );
		}
		if (Dungeon.level.heroFOV[pos]){
			GLog.i( Messages.get(this, "shield_gain_log", dmg) );
		}
	}

	//经验10、maxLvl=20（未指定，取EXP×2）

	//金币：数量随深度增加（30+depth*10 ~ 60+depth*20）
	@Override
	public Item createLoot() {
		Gold gold = new Gold();
		gold.random();
		return gold;
	}

	@Override
	public void rollToDropLoot() {
		super.rollToDropLoot(); //金币40% + 财富戒指/幸运附魔等原版逻辑
		if (Dungeon.hero.lvl > maxLvl + 2) return;
		MasterThievesArmband.StolenTracker stolen = buff( MasterThievesArmband.StolenTracker.class );
		if (stolen != null && stolen.itemWasStolen()) return;
		rollExtraArmorDrop();
	}

	//独立防具掉落：10%概率 2~4阶随机防具（Armor.random()自带30%诅咒）
	protected void rollExtraArmorDrop(){
		if (Random.Float() < 0.1f){
			Armor armor;
			switch (Random.Int( 3 )){
				case 0: default: armor = new LeatherArmor(); break; //2阶
				case 1:          armor = new MailArmor();     break; //3阶
				case 2:          armor = new ScaleArmor();    break; //4阶
			}
			armor.random();
			Dungeon.level.drop( armor, pos ).sprite.drop();
		}
	}

	private static final String CHESS_DEF_BOOST_CD_KEY = "chess_def_boost_cd";

	@Override
	public void storeInBundle( com.watabou.utils.Bundle bundle ) {
		super.storeInBundle( bundle );
		if (chessUnit != null) bundle.put( CHESS_DEF_BOOST_CD_KEY, chessDefBoostCd );
	}

	@Override
	public void restoreFromBundle( com.watabou.utils.Bundle bundle ) {
		super.restoreFromBundle( bundle );
		chessDefBoostCd = bundle.contains( CHESS_DEF_BOOST_CD_KEY ) ? bundle.getInt( CHESS_DEF_BOOST_CD_KEY ) : CHESS_DEF_BOOST_CD;
	}
}