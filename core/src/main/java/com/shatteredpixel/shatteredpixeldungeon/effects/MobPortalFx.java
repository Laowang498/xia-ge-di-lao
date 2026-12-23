/*
 * 变怪物挑战·蕴魔机器人·探囊取物（2026-12-01）：A/B 双传送门视觉。
 *
 * 贴图 sprites/mob_portal.png（16×16 ×4 帧漩涡）。纯表现：
 *  - 两端的门位置由 MobTalentFuncs.RobotPortalTracker 同步；
 *  - 进行任意传送后 lockTurns>0，两门透明度变淡；
 *  - 门过期 / 换层 / 清理由 tracker detach 或本类 update 兜底移除。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;

public class MobPortalFx extends Group {

	private static final int SIZE = 16;
	private static final int FRAMES = 4;

	private static MobPortalFx instance;

	private final Image aImg;
	private final Image bImg;
	private int a = -1;
	private int b = -1;
	private int frame = 0;
	private float timer = 0f;

	private MobPortalFx(){
		super();
		aImg = new Image( Assets.Sprites.MOB_PORTAL );
		aImg.frame( 0, 0, SIZE, SIZE );
		add( aImg );
		bImg = new Image( Assets.Sprites.MOB_PORTAL );
		bImg.frame( 0, 0, SIZE, SIZE );
		add( bImg );
	}

	/** 由 RobotPortalTracker setup / 每回合 / 读档 / 传送后调用。 */
	public static void sync( MobTalentFuncs.RobotPortalTracker tracker ){
		if (tracker == null || !tracker.active() || Dungeon.level == null){
			removePortals();
			return;
		}
		com.watabou.noosa.Group anchor = anchor();
		if (anchor == null){
			removePortals();
			return;
		}
		if (instance == null || instance.aImg.parent == null){
			removePortals();
			instance = new MobPortalFx();
			anchor.add( instance );
		}
		instance.a = tracker.a;
		instance.b = tracker.b;
		instance.refresh( tracker );
	}

	/** 关闭/过期/换层：移除双门视觉。 */
	public static void removePortals(){
		if (instance != null){
			instance.killAndErase();
			instance = null;
		}
	}

	private void refresh( MobTalentFuncs.RobotPortalTracker tracker ){
		place( aImg, a );
		place( bImg, b );
		float alpha = (tracker.lockTurns > 0) ? 0.35f : 1f;
		aImg.alpha( alpha );
		bImg.alpha( alpha );
	}

	private void place( Image img, int cell ){
		if (cell < 0 || Dungeon.level == null || cell >= Dungeon.level.length()){
			img.visible = false;
			return;
		}
		int w = Dungeon.level.width();
		img.x = (cell % w) * DungeonTilemap.SIZE;
		img.y = (cell / w) * DungeonTilemap.SIZE;
		img.visible = Dungeon.level.heroFOV != null && Dungeon.level.heroFOV[cell];
	}

	@Override
	public void update(){
		super.update();

		MobTalentFuncs.RobotPortalTracker tracker = (Dungeon.hero == null)
				? null : Dungeon.hero.buff( MobTalentFuncs.RobotPortalTracker.class );
		if (tracker == null || !tracker.active()){
			removePortals();
			return;
		}

		//4 帧漩涡（0.16s/帧）
		timer += Game.elapsed;
		if (timer >= 0.16f){
			timer = 0f;
			frame = (frame + 1) % FRAMES;
		}
		aImg.frame( frame * SIZE, 0, SIZE, SIZE );
		bImg.frame( frame * SIZE, 0, SIZE, SIZE );

		a = tracker.a;
		b = tracker.b;
		refresh( tracker );
	}

	private static Group anchor(){
		if (Dungeon.hero == null || Dungeon.hero.sprite == null){
			return null;
		}
		return Dungeon.hero.sprite.parent;
	}
}
