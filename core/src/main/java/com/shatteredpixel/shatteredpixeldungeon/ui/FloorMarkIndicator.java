/*
 * 虾哥地牢：暗星挑战「必须击杀才能下楼」的初始怪，头顶红色倒三角标记（玩家口径 2026-11-03）。
 *
 * - 判定与暗星下楼口径完全一致：FloorInitialMark.blocksDescent（事件房里的怪不挡下楼 → 不标记）；
 * - 每帧扫描 Dungeon.level.mobs，只给看得见（sprite.visible，即英雄视野内）的存活标记单位画三角；
 * - 三角尺寸按精灵宽度适配（16px 单位 = 原始 9x7；32px 大怪放大 2 倍），夹在 0.75~3 倍之间；
 * - 固定在精灵头顶上方，避开精灵自身 1px 血条（血条画在 sprite.y-2）。
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.challenges.FloorInitialMark;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;

public class FloorMarkIndicator extends Component {

	/** 原始素材尺寸（16px 单位显示大小）。 */
	private static final float BASE_W = 9f;
	private static final float BASE_H = 7f;

	private static final float MIN_SCALE = 0.75f;
	private static final float MAX_SCALE = 3f;

	private final ArrayList<Image> pool = new ArrayList<>();

	@Override
	public void update() {
		super.update();

		int used = 0;
		//暗星与死亡倒计时共用同一套「初始怪」标记（见 ChallengeFloorHooks），故两者都画
		if (Dungeon.level != null
				&& (Dungeon.isChallenged( Challenges.DARK_STAR )
					|| Dungeon.isChallenged( Challenges.DEATH_COUNTDOWN ))){
			for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )){
				if (!FloorInitialMark.blocksDescent( m )) continue;
				CharSprite s = m.sprite;
				if (s == null || !s.visible) continue;

				Image mark = obtain( used++ );
				float scale = Math.max( MIN_SCALE, Math.min( MAX_SCALE, s.width() / 16f ) );
				mark.scale.set( scale );
				mark.x = PixelScene.align( s.x + (s.width() - BASE_W * scale) / 2f );
				mark.y = PixelScene.align( s.y - 4f - BASE_H * scale );
				mark.visible = true;
			}
		}
		for (int i = used; i < pool.size(); i++){
			pool.get( i ).visible = false;
		}
	}

	/** 按需扩容标记池（楼层内怪物数变化时不再新建/销毁对象）。 */
	private Image obtain( int index ){
		while (pool.size() <= index){
			Image mark = new Image( Assets.Sprites.FLOOR_MARK_TRIANGLE );
			add( mark );
			pool.add( mark );
		}
		return pool.get( index );
	}
}
