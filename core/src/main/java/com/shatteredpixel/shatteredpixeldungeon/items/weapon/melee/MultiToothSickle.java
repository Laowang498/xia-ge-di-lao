/*
 * 多齿镰刀（2026-11-03）：3 阶近战武器（单手镰刀满 20 灵魂进阶而来）。
 * 4~25 伤害、力量 14；[灵魂收割] 击杀非幽灵单位 +1 灵魂，满 50 可选择进化（2026-11-03 由 60 下调）：
 * 暗影镰刀（影爆）/ 钻石镰刀（点石成金）。进化后不再拥有武技。
 * [收集者] 命中后敌人 HP 低于阈值（BOSS 1%，其余 5%）→ 999 真实伤害处决并掉 4~44 金币。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;

public class MultiToothSickle extends SoulSickle {

	{
		image = ItemSpriteSheet.MULTI_TOOTH_SICKLE;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 0.95f;

		tier = 3;
	}

	@Override
	public int min( int lvl ){
		return 4 + lvl;
	}

	@Override
	public int max( int lvl ){
		return 25 + 3 * lvl;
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
		//2026-11-03 玩家设定：第二阶段击杀需求 60 → 50
		return 50;
	}

	@Override
	public int collectorGoldMin(){
		return 4;
	}

	@Override
	public int collectorGoldMax(){
		return 44;
	}

	//--------------------------------------------------------------
	// 满灵魂：选择进化方向
	//--------------------------------------------------------------

	private boolean evolving = false;

	@Override
	protected void onSoulsChanged(){
		if (souls >= soulCap() && !evolving
				&& Dungeon.hero != null && Dungeon.hero.isAlive()){
			showEvolution();
		}
	}

	private void showEvolution(){
		evolving = true;
		GameScene.show( new WndOptions(
				Messages.get( this, "evolve_title" ),
				Messages.get( this, "evolve_prompt" ),
				Messages.get( this, "evolve_shadow" ),
				Messages.get( this, "evolve_diamond" ) ){
			@Override
			protected void onSelect( int index ){
				Hero hero = Dungeon.hero;
				if (hero == null || !hero.isAlive()){
					evolving = false;
					return;
				}
				SoulSickle next = index == 0 ? new ShadowSickle() : new DiamondSickle();
				replaceWith( next, hero );
				GLog.p( Messages.get( MultiToothSickle.class, "evolved", next.name() ) );
			}

			@Override
			public void onBackPressed(){
				//必须选择，不能关闭
			}
		} );
	}
}
