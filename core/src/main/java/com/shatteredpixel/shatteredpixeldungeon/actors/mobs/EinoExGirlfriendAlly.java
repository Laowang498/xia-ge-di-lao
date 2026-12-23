/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 永野一夏束缚事件房·阶段二彩蛋：前女友（魅魔变种）打死被囚 NPC 后，转为跨层友方宠物。
 *
 * 口径（用户裁决，见 docs/ALIGNMENT_永野一夏阶段二.md）：
 *  - 复用 DirectableAlly 跨层宠物机制：无敌人时跟随玩家、有敌人时正常索敌作战、随玩家换层；
 *  - 描述页两个按钮「跟随」/「驻守标记点」（见 WndEinoPet）；
 *  - 对敌伤害 = 原版魅魔（25~30，命中 40，闪避 25，防御 0~10）；
 *  - 血量不变（HT=15000）；**不受召唤物增幅**（SummonRingFuncs.isSummon 显式排除本类）；
 *  - 保留"命中自损 15% 最大生命"与"受火焰追加 12% 最大生命"（与现版前女友一致）；
 *  - 玩家造成的伤害对其无效（沿用本工程友军既有规则）；
 *  - 无法复活：死亡即永久消失，不随楼层复活；
 *  - 不进图鉴（不注册 Bestiary）。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.ClericSpell;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SuccubusSprite;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndQuest;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

public class EinoExGirlfriendAlly extends DirectableAlly {

	/** 命中自损比例（保留前女友设定：15% 最大生命）。 */
	private static final float SELF_INFLICT_RATIO = 0.15f;

	/** 2026-10-25 魅力谈判变来的「女友」：永久取消命中自损，显示名改为「女友」。 */
	private boolean charmGirlfriend = false;

	public void setCharmGirlfriend( boolean value ){
		charmGirlfriend = value;
	}

	@Override
	public String name(){
		return Messages.get( this, charmGirlfriend ? "name_girlfriend" : "name" );
	}

	@Override
	public String description(){
		return Messages.get( this, charmGirlfriend ? "desc_girlfriend" : "desc" );
	}

	public boolean isCharmGirlfriend(){
		return charmGirlfriend;
	}
	/** 受火焰追加比例（与现版前女友一致：12% 最大生命）。 */
	private static final float FIRE_EXTRA_RATIO = 0.12f;

	{
		spriteClass = SuccubusSprite.class;

		HP = HT = 15000;
		defenseSkill = 25;      // 沿用魅魔
		EXP = 0;
		maxLvl = 0;

		alignment = Alignment.ALLY;   // DirectableAlly 默认即 ALLY，此处显式声明
		intelligentAlly = true;
		state = WANDERING;
	}

	//======================== 数值（对敌 = 原版魅魔） ========================

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 25, 30 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 40;
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange( 0, 10 );
	}

	//======================== 命中自损（保留前女友设定） ========================

	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );
		if (!charmGirlfriend) selfInflict();
		return damage;
	}

	private void selfInflict() {
		if (!isAlive()) return;
		int self = Math.round( HT * SELF_INFLICT_RATIO );
		if (self <= 0) return;
		HP -= self;
		if (sprite != null) {
			sprite.showStatus( CharSprite.NEGATIVE, "-" + self );
		}
		if (HP <= 0) {
			HP = 0;
			die( this );
		}
	}

	//======================== 玩家伤害免疫 + 受火焰追加 ========================

	@Override
	public void damage( int dmg, Object src ) {
		//玩家造成的伤害对友军无效（英雄本体 / 武器附魔 / 牧师法术），沿用工程友军规则
		if (isPlayerCaused( src )) {
			return;
		}
		//受火焰伤害追加：以火焰伤害源额外结算一次（重入保护避免递归）
		boolean fire = !fireExtraApplying && dmg > 0 && isAlive() && isFireDamage( src );
		super.damage( dmg, src );
		if (fire && isAlive()) {
			int extra = Math.max( 1, Math.round( HT * FIRE_EXTRA_RATIO ) );
			fireExtraApplying = true;
			try {
				super.damage( extra, AffixStats.fireDamageSource() );
			} finally {
				fireExtraApplying = false;
			}
		}
	}

	private transient boolean fireExtraApplying = false;

	/** 是否火焰伤害来源（与 Succubus 同口径）。 */
	private static boolean isFireDamage( Object src ) {
		return PrismaticArmor.isFireSource( src ) || src instanceof WandOfFireblast;
	}

	/** 是否为玩家来源的伤害（与 SiegeAllyMob 同口径）。 */
	private static boolean isPlayerCaused( Object src ) {
		return src == Dungeon.hero
				|| src instanceof Weapon.Enchantment
				|| src instanceof ClericSpell;
	}

	//======================== 彩蛋台词 ========================

	private static final String CHARM_GIRLFRIEND = "charm_girlfriend";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( CHARM_GIRLFRIEND, charmGirlfriend );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		charmGirlfriend = bundle.contains( CHARM_GIRLFRIEND ) && bundle.getBoolean( CHARM_GIRLFRIEND );
	}

	/** 转为友方后由本方说出（飘字 + 对话框）。 */
	public void sayTurnAlly() {
		final String text = Messages.get( this, "turn_ally" );
		if (sprite != null) {
			sprite.showStatus( CharSprite.DEFAULT, text );
		}
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				GameScene.show( new WndQuest( EinoExGirlfriendAlly.this, text ) );
			}
		} );
	}
}