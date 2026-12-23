/*
 * 钻石镰刀（2026-11-03）：4 阶近战武器（多齿镰刀进化选择）。
 * 10~38 伤害、力量 14；
 * [痛击] 命中额外对目标上下两个敌人造成 50% 伤害；
 * [收集者] 命中后敌人 HP 低于阈值（BOSS 1%，其余 5%）→ 999 真实伤害处决并掉 10~100 金币；
 * [点石成金] 主动技：把 1 格内非 BOSS 敌人变成无需钥匙的普通宝箱（5% 水晶宝箱），冷却 300，每层至多 2 次。
 * 进化后没有武技；出售价为常规 4 阶武器的 3 倍。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class DiamondSickle extends SoulSickle {

	public static final String AC_GILD = "GILD";
	public static final float GILD_COOLDOWN = 300f;
	public static final int GILD_MAX_PER_FLOOR = 2;

	{
		image = ItemSpriteSheet.DIAMOND_SICKLE;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1.25f;

		tier = 4;
	}

	@Override
	public int min( int lvl ){
		return 10 + lvl;
	}

	@Override
	public int max( int lvl ){
		return 38 + 3 * lvl;
	}

	@Override
	public int STRReq( int lvl ){
		int req = 14 - (lvl >= 1 ? 1 : 0) - Math.max( 0, (lvl - 1) / 2 );
		if (masteryPotionBonus){
			req -= 2;
		}
		return Math.max( 5, req );
	}

	@Override
	public int soulCap(){
		return 60;
	}

	@Override
	public int collectorGoldMin(){
		return 10;
	}

	@Override
	public int collectorGoldMax(){
		return 100;
	}

	/** 钻石镰刀出售价 = 常规 4 阶武器 3 倍。 */
	@Override
	public int value(){
		return vanillaValue() * 3;
	}

	@Override
	public boolean hasDuelistAbility(){
		return false;
	}

	//--------------------------------------------------------------
	// 痛击
	//--------------------------------------------------------------

	@Override
	public int proc( Char attacker, Char defender, int damage ){
		int dealt = super.proc( attacker, defender, damage );
		ShadowSickle.cutSides( attacker, defender, Math.round( dealt * 0.5f ) );
		return dealt;
	}

	//--------------------------------------------------------------
	// 主动技：点石成金
	//--------------------------------------------------------------

	private int usesThisFloor = 0;
	private int lastFloor = -1;

	@Override
	public String defaultAction(){
		return AC_GILD;
	}

	@Override
	public ArrayList<String> actions( Hero hero ){
		ArrayList<String> actions = super.actions( hero );
		if (isEquipped( hero )){
			actions.add( AC_GILD );
		}
		return actions;
	}

	@Override
	public String actionName( String action, Hero hero ){
		if (action.equals( AC_GILD )){
			return Messages.upperCase( Messages.get( this, "gild_name" ) );
		}
		return super.actionName( action, hero );
	}

	@Override
	public void execute( Hero hero, String action ){
		super.execute( hero, action );

		if (!action.equals( AC_GILD )) return;

		if (!isEquipped( hero )){
			GLog.w( Messages.get( this, "need_equip" ) );
			return;
		}
		if (hero.buff( GildCooldown.class ) != null){
			GLog.w( Messages.get( this, "on_cooldown" ) );
			return;
		}
		if (lastFloor != Dungeon.depth){
			lastFloor = Dungeon.depth;
			usesThisFloor = 0;
		}
		if (usesThisFloor >= GILD_MAX_PER_FLOOR){
			GLog.w( Messages.get( this, "gild_used_up" ) );
			return;
		}

		curUser = hero;
		curItem = this;
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null) return;
				if (cell < 0 || cell >= Dungeon.level.length()
						|| Dungeon.level.distance( hero.pos, cell ) > 1){
					GLog.w( Messages.get( DiamondSickle.class, "gild_invalid" ) );
					return;
				}
				Char ch = Actor.findChar( cell );
				if (!(ch instanceof Mob) || !ch.isAlive()
						|| ch.alignment != Char.Alignment.ENEMY
						|| Char.hasProp( ch, Char.Property.BOSS )){
					GLog.w( Messages.get( DiamondSickle.class, "gild_invalid" ) );
					return;
				}
				gild( hero, (Mob) ch );
			}

			@Override
			public String prompt(){
				return Messages.get( DiamondSickle.class, "gild_prompt" );
			}
		} );
	}

	private void gild( Hero hero, Mob target ){
		usesThisFloor++;
		Buff.affect( hero, GildCooldown.class, gemSkillCooldown(hero, GILD_COOLDOWN) );

		int cell = target.pos;
		target.HP = 0;
		target.die( hero );

		Item loot = Generator.random();
		if (loot == null) loot = new Gold().random();
		Heap heap = Dungeon.level.drop( loot, cell );
		heap.type = Random.Float() < 0.05f ? Heap.Type.CRYSTAL_CHEST : Heap.Type.CHEST;
		//无需钥匙：Heap.keylessChest 在 Hero 开箱校验处跳过钥匙检查
		heap.keylessChest = true;
		if (heap.sprite != null) heap.sprite.link();

		if (Dungeon.level.heroFOV[cell]){
			CellEmitter.get( cell ).burst( Speck.factory( Speck.LIGHT ), 10 );
		}
		Sample.INSTANCE.play( Assets.Sounds.LIGHTNING );
		hero.spendAndNext( 1f );
	}

	@Override
	public String statsInfo(){
		String info = super.statsInfo();
		if (isIdentified()){
			info += "\n\n" + Messages.get( this, "gild_info", GILD_MAX_PER_FLOOR, (int)GILD_COOLDOWN );
		}
		return info;
	}

	//--------------------------------------------------------------
	// 存档
	//--------------------------------------------------------------

	private static final String USES = "gild_uses";
	private static final String LAST_FLOOR = "gild_last_floor";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( USES, usesThisFloor );
		bundle.put( LAST_FLOOR, lastFloor );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		usesThisFloor = bundle.getInt( USES );
		lastFloor = bundle.getInt( LAST_FLOOR );
	}

	/** 点石成金冷却。 */
	public static class GildCooldown extends FlavourBuff {

		{
			revivePersists = true;
		}

		@Override
		public int icon(){
			return BuffIndicator.TIME;
		}

		@Override
		public float iconFadePercent(){
			return Math.max( 0, visualcooldown() / GILD_COOLDOWN );
		}
	}
}
