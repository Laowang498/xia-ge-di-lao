/*
 * 宝可梦模式·技能释放动画
 *
 * 所有宠物/野怪释放技能时：
 *   1. 技能图标从自身中心移动到头顶血条上方（图标底部不遮挡血条）；
 *   2. 停留 0.3s；
 *   3. 强化类技能（自身 Buff / 下一次攻击强化）返回自身中心并缩小为 0；
 *      直接伤害类技能原地淡出 0.2s；
 *   4. 动画结束后才执行技能效果（由 onEnd 回调）。
 *
 * 开启设置里的「动画加速」时整个过程按 2 倍速。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.EnergyParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.ui.PetSkillIcon;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;

public class PetSkillCastFx extends Group {

	private static final float MOVE_IN = 0.15f;
	//图标到达头顶后的停顿：原 0.30s，玩家要求延长 0.5s → 0.80s
	private static final float HOLD = 0.80f;
	private static final float END = 0.20f;

	private Char caster;
	private PetSkillIcon icon;
	private boolean enhancement;
	private Callback onEnd;

	private float time = 0f;
	private float startX, startY;
	private float targetX, targetY;
	private float centerX, centerY;

	public static void play( Char caster, int skillId, Callback onEnd ){
		if (caster == null || caster.sprite == null || caster.sprite.parent == null || !caster.sprite.visible){
			if (onEnd != null) onEnd.call();
			return;
		}
		PetSkillCastFx fx = new PetSkillCastFx();
		fx.setup( caster, skillId, onEnd );
		caster.sprite.parent.add( fx );
	}

	private void setup( Char caster, int skillId, Callback onEnd ){
		this.caster = caster;
		this.onEnd = onEnd;
		this.enhancement = PetSkillDef.of( skillId ).enhancement;
		this.icon = new PetSkillIcon( skillId );
		this.icon.origin.set( PetSkillIcon.SIZE / 2f, PetSkillIcon.SIZE / 2f );
		add( icon );

		com.watabou.utils.PointF c = caster.sprite.center();
		centerX = c.x;
		centerY = c.y;
		//起始：自身中心
		startX = centerX - PetSkillIcon.SIZE / 2f;
		startY = centerY - PetSkillIcon.SIZE / 2f;

		//目标：头顶血条上方，图标底部与血条留 2px
		float barTop = caster.sprite.y - 2 + caster.sprite.healthBarOffset;
		targetX = caster.sprite.x + (caster.sprite.width() - PetSkillIcon.SIZE) / 2f;
		targetY = barTop - 2 - PetSkillIcon.SIZE;

		icon.x = startX;
		icon.y = startY;
	}

	@Override
	public void update(){
		super.update();

		float speed = SPDSettings.snowfieldAnimSpeed() ? 2f : 1f;
		time += Game.elapsed * speed;

		float px = startX;
		float py = startY;

		if (time <= MOVE_IN){
			float k = smooth( time / MOVE_IN );
			px = startX + (targetX - startX) * k;
			py = startY + (targetY - startY) * k;
		} else if (time <= MOVE_IN + HOLD){
			px = targetX;
			py = targetY;
		} else if (time <= MOVE_IN + HOLD + END){
			float k = smooth( (time - MOVE_IN - HOLD) / END );
			if (enhancement){
				//强化类：回到自身中心并缩小为 0
				px = targetX + (startX - targetX) * k;
				py = targetY + (startY - targetY) * k;
				float s = Math.max( 0f, 1f - k );
				icon.scale.set( s, s );
			} else {
				//直接伤害类：原地淡出
				icon.alpha( Math.max( 0f, 1f - k ) );
			}
		} else {
			finish();
			return;
		}

		icon.x = px;
		icon.y = py;
	}

	private float smooth( float k ){
		k = Math.max( 0f, Math.min( 1f, k ) );
		return k * k * (3f - 2f * k);
	}

	private void finish(){
		//强化类技能：图标落回自身并缩小消失后，补一圈能量粒子 + 音效（玩家口径 2026-11-10）
		if (enhancement && caster != null && caster.isAlive()
				&& caster.sprite != null && caster.sprite.parent != null){
			CellEmitter.get( caster.pos ).burst( EnergyParticle.FACTORY, 8 );
			CellEmitter.get( caster.pos ).burst( SparkParticle.STATIC, 6 );
			Sample.INSTANCE.play( Assets.Sounds.MELD, 0.8f, 1.2f );
		}

		Callback cb = onEnd;
		onEnd = null;
		killAndErase();
		if (cb != null && caster != null && caster.isAlive() && caster.isActive()){
			cb.call();
		}
	}
}
