/*
 * 矿洞蜘蛛·缠丝（2026-12-01）：茧。
 *
 * 行为（用户口径）：
 *  - 近战击杀在敌人位置生成；蛛网之下+1 使网内死亡敌人也生成；
 *  - 可为你抵挡伤害与飞行物，但没有碰撞体积（NO_COLLISION，英雄/怪物可穿过）；
 *  - 长按茧可进入；进入后所有伤害由茧承担，茧破碎后钻出，溢出伤害不作用于英雄；
 *  - 场上最多 3 个；
 *  - 血量 20+玩家等级（受召唤物增幅），防御 2~5；+2 为 2~10 且 10% 物理减伤。
 *
 * 本类为中立静态单位：不索敌、不移动、不参与击杀记账；破碎即移除。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobform;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SpiderCocoonSprite;
import com.watabou.utils.Random;

public class SpiderCocoon extends Mob {

	/** 天赋档位（1/2）；决定防御与物理减伤。 */
	private int talentLv = 1;
	/** 生成时的英雄等级（用于血量基准）。 */
	private int ownerLevel = 1;

	{
		spriteClass = SpiderCocoonSprite.class;

		HP = HT = 21;
		defenseSkill = 0;
		EXP = 0;
		maxLvl = 0;
		state = PASSIVE;

		alignment = Alignment.NEUTRAL;

		properties.add( Property.IMMOVABLE );
		properties.add( Property.NO_COLLISION );
	}

	public static SpiderCocoon create( Hero hero, int pos, int talentLv ){
		if (hero == null || Dungeon.level == null || pos < 0 || pos >= Dungeon.level.length()){
			return null;
		}
		SpiderCocoon cocoon = new SpiderCocoon();
		cocoon.talentLv = Math.max( 1, talentLv );
		cocoon.ownerLevel = Math.max( 1, hero.lvl );
		cocoon.pos = pos;

		int base = 20 + cocoon.ownerLevel;
		float mult = com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRing
				.healthAmplification();
		cocoon.HP = cocoon.HT = Math.max( 1, Math.round( base * Math.max( 0.2f, mult ) ) );
		return cocoon;
	}

	@Override
	public boolean act(){
		//静态单位：仅维持存在并同步破裂外观
		if (sprite instanceof SpiderCocoonSprite){
			((SpiderCocoonSprite) sprite).setCracked( HP * 2 <= HT );
		}
		spend( TICK );
		return true;
	}

	@Override
	public int defenseSkill( Char enemy ){
		return 0;
	}

	@Override
	public int drRoll(){
		return Random.NormalIntRange( 2, (talentLv >= 2) ? 10 : 5 );
	}

	@Override
	public int attackSkill( Char target ){
		return 0;
	}

	@Override
	public int damageRoll(){
		return 0;
	}

	@Override
	public void damage( int dmg, Object src ){
		//+2：10% 物理伤害减免（先于防御掷点）
		if (talentLv >= 2 && dmg > 0
				&& com.shatteredpixel.shatteredpixeldungeon.items.armor.BreakableMail
						.isPhysicalDamageSource( src )){
			dmg = Math.max( 1, Math.round( dmg * 0.9f ) );
		}
		super.damage( dmg, src );
	}

	/** 不进入正常怪物死亡流程：不记击杀、不掉落、不触发词条/成就。 */
	@Override
	public void die( Object cause ){
		MobTalentFuncs.onSpiderCocoonDestroyed( this );
		destroy();
	}

	@Override
	public void destroy(){
		HP = 0;
		//中立单位：Mob.destroy 不会记击杀/经验，统一走父类清理 sprite/actor/buff
		super.destroy();
	}

	@Override
	public boolean heroShouldInteract(){
		return true;
	}

	@Override
	public String name(){
		return "茧";
	}

	/** 短按也会进入（长按走 GameScene.examineObject 的茧窗口）。 */
	@Override
	public boolean interact( Char c ){
		if (c instanceof Hero){
			MobTalentFuncs.enterCocoon( (Hero)c, this );
			return true;
		}
		return false;
	}

	private static final String TALENT_LV = "talentLv";
	private static final String OWNER_LV = "ownerLevel";

	@Override
	public void storeInBundle( com.watabou.utils.Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( TALENT_LV, talentLv );
		bundle.put( OWNER_LV, ownerLevel );
	}

	@Override
	public void restoreFromBundle( com.watabou.utils.Bundle bundle ){
		super.restoreFromBundle( bundle );
		talentLv = Math.max( 1, bundle.getInt( TALENT_LV ) );
		ownerLevel = Math.max( 1, bundle.getInt( OWNER_LV ) );
	}
}
