/*
 * 虾哥地牢 · 变怪物挑战「开拓者机器人·支援炸弹」空投表现。
 *
 * 2026-11-16 玩家反馈：标记后炸弹直接爆炸，没有下落动画和炸弹贴图。
 * 本特效在落点上方生成一枚真正的炸弹图标（复用 items.png 的 BOMB 槽位），
 * 从高空加速落下，带落地阴影与引信火花；落地后由 SupportBombStrike 结算伤害。
 * 纯表现层，不参与伤害判定，不持有 Char 引用。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Halo;
import com.watabou.noosa.Image;

public class SupportBombFx extends Group {

	/** 下落时长（真实秒），与 SupportBombStrike 的 0.35 回合结算保持接近。 */
	public static final float FALL_TIME = 0.34f;
	/** 起始高度（px）。 */
	private static final float DROP_HEIGHT = 76f;
	/** 落地后残留一小段，让炸弹贴图完整落到地面再消失。 */
	private static final float LINGER = 0.06f;

	private final Image bomb;
	private final Halo spark;
	private final Halo shadow;
	private final float landX;
	private final float landY;

	private float elapsed;

	public static void show( int cell ){
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()){
			return;
		}
		//炸弹从高空落下时会经过目标上方的格子，放到迷雾之上避免被雾遮住
		GameScene.effectOverFog( new SupportBombFx( cell ) );
	}

	private SupportBombFx( int cell ){
		int w = Dungeon.level.width();
		landX = (cell % w) * DungeonTilemap.SIZE + DungeonTilemap.SIZE / 2f;
		landY = (cell / w) * DungeonTilemap.SIZE + DungeonTilemap.SIZE / 2f;

		shadow = new Halo( 4f, 0x000000, 0.24f );
		shadow.point( landX, landY + 4f );
		add( shadow );

		bomb = new Image( Assets.Sprites.ITEMS );
		bomb.frame( ItemSpriteSheet.film.get( ItemSpriteSheet.BOMB ) );
		bomb.origin.set( bomb.width() / 2f, bomb.height() / 2f );
		add( bomb );

		spark = new Halo( 2.2f, 0xFFC040, 0.95f );
		add( spark );
	}

	@Override
	public void update(){
		super.update();

		elapsed += Game.elapsed;
		float t = Math.min( 1f, elapsed / FALL_TIME );
		float fall = (1f - t) * (1f - t) * DROP_HEIGHT;

		float scale = 1.6f + 0.6f * t;
		bomb.scale.set( scale );
		float bw = bomb.width();
		bomb.x = landX - bw / 2f;
		bomb.y = landY - bomb.height() / 2f - fall;
		bomb.angle = -220f * t;

		spark.point( bomb.x + bw / 2f, bomb.y + 1f );
		spark.alpha( 0.55f + 0.45f * (float)Math.sin( elapsed * 26f ) );

		shadow.radius( 2.5f + 5.5f * t );
		shadow.alpha( 0.08f + 0.28f * t );

		if (elapsed >= FALL_TIME + LINGER){
			killAndErase();
		}
	}
}
