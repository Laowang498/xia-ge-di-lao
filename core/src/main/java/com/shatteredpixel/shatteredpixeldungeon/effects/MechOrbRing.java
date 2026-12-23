/*
 * 机甲驾驶员·毁灭弹幕魔法光球环绕视觉（2026-11-27）。
 *
 * 用户反馈机甲释放的魔法光球"没有攻击弹道、索敌攻击后没有消失、索敌范围有错"——
 * 根因是光球此前为纯数值 Buff，没有任何视觉实体。本类在机甲（英雄）四周
 * 均匀排布悬浮魔法光球（复用蕴魔机器人同款 8×8 魔法球贴图，60° 环绕不重叠）：
 *  - 数量由 MechMagicOrbBuff 同步（layers×6 上限，视觉至多 12 颗）；
 *  - 体积随 orbBoost 微增（用户确认口径：每回合最大伤害 +1，体积略微提升）；
 *  - 弹道（光球飞向敌人）由 MechMagicOrbBuff 攻击时用 DeathCaveMagicOrbFx 播放；
 * 纯表现，不参与数值结算。机甲结束/光球清空时由 MechaSkills.clearAll 调 clear()。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;

public class MechOrbRing extends Group {

	/** 视觉光球上限（层数叠加时最多显示 12 颗）。 */
	private static final int MAX_VISUAL = 12;
	/** 光球环绕半径（像素）。 */
	private static final float RADIUS = 13f;

	private static MechOrbRing instance;

	private final Hero hero;
	private final Image[] orbs = new Image[MAX_VISUAL];
	private int count = 0;
	private int boost = 0;
	private int orbFrame = 0;
	private float orbTimer = 0f;

	private MechOrbRing( Hero hero ) {
		this.hero = hero;
		for (int i = 0; i < orbs.length; i++) {
			orbs[i] = new Image( Assets.Sprites.DEATH_CAVE_MAGIC_ORB );
			orbs[i].frame( 0, 0, 8, 8 );
			orbs[i].visible = false;
			add( orbs[i] );
		}
	}

	/** 每回合由 MechMagicOrbBuff 同步当前光球数量与增幅档位。 */
	public static void sync( Hero hero, int orbCount, int orbBoost ) {
		if (hero == null || hero.sprite == null || hero.sprite.parent == null) return;
		if (orbCount <= 0) {
			removeRing();
			return;
		}
		if (instance == null || instance.hero != hero || instance.orbs[0].parent == null) {
			removeRing();
			instance = new MechOrbRing( hero );
			hero.sprite.parent.add( instance );
		}
		instance.count = Math.min( MAX_VISUAL, orbCount );
		instance.boost = orbBoost;
	}

	/** 光球全部发射/机甲结束/变身清理：移除环绕视觉（命名避开 Group.clear）。 */
	public static void removeRing() {
		if (instance != null) {
			instance.killAndErase();
			instance = null;
		}
	}

	@Override
	public void update() {
		super.update();

		if (hero == null || hero.sprite == null || hero.sprite.parent == null || !hero.isAlive()) {
			removeRing();
			return;
		}

		//光球贴图 4 帧循环（0.18s/帧，同蕴魔机器人悬浮球）
		orbTimer += Game.elapsed;
		if (orbTimer >= 0.18f) {
			orbTimer = 0f;
			orbFrame = (orbFrame + 1) % 4;
		}

		float scale = 1f + Math.min( boost, 15 ) * 0.04f;

		//跟随英雄精灵中心，均匀环形排布（60° 不重叠）
		float cx = hero.sprite.center().x;
		float cy = hero.sprite.center().y;
		for (int i = 0; i < orbs.length; i++) {
			Image o = orbs[i];
			if (i < count) {
				float angle = (float) (Math.PI * 2 * i / Math.max( 1, count ));
				o.visible = true;
				o.frame( orbFrame * 8, 0, 8, 8 );
				o.scale.set( scale, scale );
				o.x = cx + (float) Math.cos( angle ) * RADIUS - 4 * scale;
				o.y = cy + (float) Math.sin( angle ) * RADIUS - 4 * scale;
			} else {
				o.visible = false;
			}
		}
	}
}
