/*
 * 暗影镰刀（2026-11-03）：4 阶近战武器（多齿镰刀进化选择）。
 * 4~32 伤害、力量 14；
 * [暗夜收割] 命中额外对目标上下两个敌人造成 50% 伤害，并把这刀 25% 的伤害转为魔法伤害；
 * [收集者] 命中后敌人 HP 低于阈值（BOSS 1%，其余 5%）→ 999 真实伤害处决并掉 4~44 金币；
 * [影爆] 主动技：瞬移到 10 格内可通行格，落地对 1 范围造成 25% 攻击力魔法伤害，回合结束获得 1 回合无实体，冷却 70。
 * 进化后没有武技，主动技可放快捷栏。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EtherealForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.PlasmaBurstFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;

import java.util.ArrayList;

public class ShadowSickle extends SoulSickle {

	public static final String AC_SHADOW_BURST = "SHADOW_BURST";
	public static final float BURST_COOLDOWN = 70f;
	private static final int BURST_RANGE = 10;

	{
		image = ItemSpriteSheet.SHADOW_SICKLE;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 0.9f;

		tier = 4;
	}

	@Override
	public int min( int lvl ){
		return 4 + lvl;
	}

	@Override
	public int max( int lvl ){
		return 32 + 3 * lvl;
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
		return 4;
	}

	@Override
	public int collectorGoldMax(){
		return 44;
	}

	/** 进化后没有武技。 */
	@Override
	public boolean hasDuelistAbility(){
		return false;
	}

	//--------------------------------------------------------------
	// 暗夜收割 / 痛击类：命中结算
	//--------------------------------------------------------------

	@Override
	public int proc( Char attacker, Char defender, int damage ){
		int dealt = super.proc( attacker, defender, damage );

		//上下两个敌人各受 50% 伤害
		int side = Math.round( dealt * 0.5f );
		cutSides( attacker, defender, side );

		//25% 伤害转为魔法伤害（珠光护手可暴击）
		int magic = Math.round( dealt * 0.25f );
		if (magic > 0 && defender.isAlive()){
			defender.damage( magic, new WandOfMagicMissile() );
		}
		return Math.max( 0, dealt - magic );
	}

	static void cutSides( Char attacker, Char defender, int dmg ){
		if (dmg <= 0 || Dungeon.level == null) return;
		int width = Dungeon.level.width();
		for (int dir : new int[]{ -width, width }){
			int pos = defender.pos + dir;
			if (pos < 0 || pos >= Dungeon.level.length()){
				continue;
			}
			Char side = Actor.findChar( pos );
			if (side != null && side != attacker && side.alignment != attacker.alignment
					&& side.isAlive()){
				side.damageFromPhysicalAttack( dmg, attacker );
			}
		}
	}

	//--------------------------------------------------------------
	// 主动技：影爆
	//--------------------------------------------------------------

	@Override
	public String defaultAction(){
		return AC_SHADOW_BURST;
	}

	@Override
	public ArrayList<String> actions( Hero hero ){
		ArrayList<String> actions = super.actions( hero );
		if (isEquipped( hero )){
			actions.add( AC_SHADOW_BURST );
		}
		return actions;
	}

	@Override
	public String actionName( String action, Hero hero ){
		if (action.equals( AC_SHADOW_BURST )){
			return Messages.upperCase( Messages.get( this, "burst_name" ) );
		}
		return super.actionName( action, hero );
	}

	@Override
	public void execute( Hero hero, String action ){
		super.execute( hero, action );

		if (!action.equals( AC_SHADOW_BURST )) return;

		if (!isEquipped( hero )){
			GLog.w( Messages.get( this, "need_equip" ) );
			return;
		}
		if (hero.buff( ShadowBurstCooldown.class ) != null){
			GLog.w( Messages.get( this, "on_cooldown" ) );
			return;
		}

		curUser = hero;
		curItem = this;
		GameScene.selectCell( new CellSelector.Listener(){
			@Override
			public void onSelect( Integer cell ){
				if (cell == null) return;
				if (!Dungeon.level.insideMap( cell )
						|| Dungeon.level.distance( hero.pos, cell ) > BURST_RANGE
						|| !Dungeon.level.passable[cell]
						|| Actor.findChar( cell ) != null){
					GLog.w( Messages.get( ShadowSickle.class, "burst_invalid" ) );
					return;
				}
				castBurst( hero, cell );
			}

			@Override
			public String prompt(){
				return Messages.get( ShadowSickle.class, "burst_prompt", BURST_RANGE );
			}
		} );
	}

	private void castBurst( Hero hero, int cell ){
		Buff.affect( hero, ShadowBurstCooldown.class, gemSkillCooldown(hero, BURST_COOLDOWN) );

		ScrollOfTeleportation.appear( hero, cell );
		if (Dungeon.level.heroFOV[cell]){
			CellEmitter.get( cell ).burst( Speck.factory( Speck.LIGHT ), 8 );
		}
		if (hero.sprite != null && hero.sprite.parent != null){
			hero.sprite.parent.add( new PlasmaBurstFx( hero.sprite.center() ) );
		}
		Sample.INSTANCE.play( Assets.Sounds.BLAST );

		int dmg = Math.round( damageRoll( hero ) * 0.25f );
		for (int n : PathFinder.NEIGHBOURS9){
			Char ch = Actor.findChar( cell + n );
			if (ch != null && ch != hero && ch.alignment != hero.alignment && ch.isAlive()){
				ch.damage( dmg, new WandOfMagicMissile() );
			}
		}

		Buff.prolong( hero, EtherealForm.class, 1f );
		hero.spendAndNext( 1f );
	}

	@Override
	public String statsInfo(){
		String info = super.statsInfo();
		if (isIdentified()){
			info += "\n\n" + Messages.get( this, "burst_info", BURST_RANGE, (int)BURST_COOLDOWN );
		}
		return info;
	}

	/** 影爆冷却。 */
	public static class ShadowBurstCooldown extends FlavourBuff {

		{
			revivePersists = true;
		}

		@Override
		public int icon(){
			return BuffIndicator.TIME;
		}

		@Override
		public float iconFadePercent(){
			return Math.max( 0, visualcooldown() / BURST_COOLDOWN );
		}
	}
}
