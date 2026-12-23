/*
 * 家园药水：3×3 弹射物屏障场（BarrierFieldBuff）。
 *
 * 口径（2026-11-19 用户确认）：
 *  - 覆盖以落点为中心的 3×3 区域；
 *  - 为区域内任何单位阻挡弹射物伤害；
 *  - 持续 80 回合，血量 = 施放者最大生命 ×150%；
 *  - 全场同时只能存在一个，新的顶掉旧的。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.effects.BarrierFieldFx;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class BarrierFieldBuff extends Buff {

	public static final int DURATION = 80;

	private int center = -1;
	private int hp = 0;
	private int maxHp = 0;
	private int turns = DURATION;

	private transient Level level;
	private transient BarrierFieldFx fx;

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	public static void apply( Hero caster, int center ){
		if (caster == null || Dungeon.level == null || !Dungeon.level.insideMap( center )) return;

		BarrierFieldBuff old = caster.buff( BarrierFieldBuff.class );
		if (old != null) old.detach();

		BarrierFieldBuff b = Buff.affect( caster, BarrierFieldBuff.class );
		b.center = center;
		b.maxHp = Math.max( 1, Math.round( caster.HT * 1.5f ) );
		b.hp = b.maxHp;
		b.turns = DURATION;
		b.level = Dungeon.level;
		b.fx = BarrierFieldFx.show( center );
		BuffIndicator.refreshHero();
	}

	/** 由 Char.damage 调用：区域内单位受到弹射物伤害时优先由屏障承担。 */
	public static int tryBlock( Char target, int dmg, Object src ){
		if (target == null || dmg <= 0) return dmg;
		Hero hero = Dungeon.hero;
		if (hero == null) return dmg;
		BarrierFieldBuff b = hero.buff( BarrierFieldBuff.class );
		if (b == null || b.hp <= 0 || !b.contains( target.pos )) return dmg;
		if (!isProjectile( src, target )) return dmg;

		return dmg - b.absorb(dmg);
	}

	/** Non-damaging projectiles break on entering the field and use one point of durability. */
	public static boolean interceptStatusProjectile(int cell) {
		Hero hero = Dungeon.hero;
		BarrierFieldBuff field = hero == null ? null : hero.buff(BarrierFieldBuff.class);
		return field != null && field.hp > 0 && field.contains(cell) && field.absorb(1) != 0;
	}

	private int absorb(int damage) {
		int absorbed = Math.min(damage, hp);
		hp -= absorbed;
		BuffIndicator.refreshHero();
		if (hp <= 0) detach();
		return absorbed;
	}

	private boolean contains( int pos ){
		if (center < 0 || Dungeon.level == null || !Dungeon.level.insideMap( pos )) return false;
		int w = Dungeon.level.width();
		int dx = Math.abs( (pos % w) - (center % w) );
		int dy = Math.abs( (pos / w) - (center / w) );
		return dx <= 1 && dy <= 1;
	}

	/** 弹射物判定：法杖弹 / 投掷武器 / 远程魔法弹 / 远距离单位攻击；排除激光与闪电。 */
	private static boolean isProjectile( Object src, Char target ){
		if (src == null) return false;
		if (src instanceof WandOfLightning) return false;
		if (src instanceof DM100.LightningBolt) return false;
		if (src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalWisp.LightBeam) return false;
		if (src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Eye.DeathGaze) return false;
		if (src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogFist.BrightFist.LightBeam) return false;

		if (src instanceof Wand) return true;
		if (src instanceof MissileWeapon) return true;
		if (AntiMagic.RESISTS.contains( src.getClass() )) return true;
		if (src instanceof Char && target != null && Dungeon.level != null){
			Char attacker = (Char)src;
			return attacker.pos >= 0 && target.pos >= 0
					&& !Dungeon.level.adjacent( attacker.pos, target.pos );
		}
		return false;
	}

	@Override
	public boolean act(){
		if (Dungeon.level == null){
			detach();
			return true;
		}
		//读档时 Dungeon.level 在英雄恢复前被置空，此处首次 tick 采纳当前关卡，避免效果被误判为换层
		if (level == null){
			level = Dungeon.level;
		}
		if (Dungeon.level != level){
			detach();
			return true;
		}
		if (fx == null){
			fx = BarrierFieldFx.show( center );
		}

		turns--;
		if (turns <= 0){
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	@Override
	public void detach(){
		if (fx != null){
			fx.close();
			fx = null;
		}
		super.detach();
	}

	@Override
	public int icon(){
		return BuffIndicator.ARMOR;
	}

	@Override
	public void tintIcon( Image icon ){
		icon.hardlight( 0.4f, 0.8f, 1f );
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( hp );
	}

	@Override
	public float iconFadePercent(){
		return Math.max( 0f, Math.min( 1f, hp / (float)Math.max( 1, maxHp ) ) );
	}

	@Override
	public String desc(){
		return Messages.get( this, "desc", hp, maxHp, Math.max( 1, turns ) );
	}

	private static final String CENTER = "center";
	private static final String HP = "hp";
	private static final String MAX_HP = "max_hp";
	private static final String TURNS = "turns";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( CENTER, center );
		bundle.put( HP, hp );
		bundle.put( MAX_HP, maxHp );
		bundle.put( TURNS, turns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		center = bundle.getInt( CENTER );
		hp = bundle.getInt( HP );
		maxHp = bundle.getInt( MAX_HP );
		turns = bundle.getInt( TURNS );
		//level 为 transient：读档时 Dungeon.level 尚为 null，交给 act() 首次 tick 绑定
	}
}
