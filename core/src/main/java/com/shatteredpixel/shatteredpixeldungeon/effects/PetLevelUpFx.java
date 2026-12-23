/*
 * 宝可梦模式·宠物升级特效
 *
 * 升级时：
 *   - 宠物位置爆出一圈粒子（向上箭头 + 星星）；
 *   - 3 枚金色向上箭头从脚下升起，向上漂浮并逐渐淡出；
 *   - 连升多级时箭头数量增加。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;

public class PetLevelUpFx extends Group {

	private static final float DUR = 0.85f;
	private static final float DELAY_STEP = 0.07f;
	private static final int COLOR_ARROW = 0xFFFF66;

	private Image[] heads;
	private ColorBlock[] stems;
	private float[] delays;
	private float[] offsets;
	private float baseX;
	private float baseY;
	private float time = 0f;
	private float total = DUR;

	public static void play( Char pet, int levels ){
		if (pet == null || pet.sprite == null || pet.sprite.parent == null || !pet.sprite.visible) return;

		PetLevelUpFx fx = new PetLevelUpFx();
		fx.setup( pet, Math.max( 1, levels ) );
		pet.sprite.parent.add( fx );
	}

	private void setup( Char pet, int levels ){
		PointF c = pet.sprite.center();
		baseX = c.x;
		baseY = c.y + 2f;

		int count = 3 + Math.min( 2, levels - 1 );
		heads = new Image[count];
		stems = new ColorBlock[count];
		delays = new float[count];
		offsets = new float[count];

		for (int i = 0; i < count; i++){
			//向上的箭头 = 现有向上折角图标 + 一根短竖杆（不依赖旋转方向）
			Image head = Icons.get( Icons.CHEVRON );
			head.hardlight( COLOR_ARROW );
			head.alpha( 0f );
			add( head );

			ColorBlock stem = new ColorBlock( 2, 5, COLOR_ARROW );
			stem.alpha( 0f );
			add( stem );

			heads[i] = head;
			stems[i] = stem;
			delays[i] = i * DELAY_STEP;
			offsets[i] = (i - (count - 1) / 2f) * 5f;
			total = Math.max( total, delays[i] + DUR );
		}

		CellEmitter.get( pet.pos ).burst( Speck.factory( Speck.UP ), 4 + levels * 2 );
		CellEmitter.get( pet.pos ).burst( Speck.factory( Speck.STAR ), 6 );
	}

	@Override
	public void update(){
		super.update();

		time += Game.elapsed;

		for (int i = 0; i < heads.length; i++){
			float t = time - delays[i];
			if (t < 0f) continue;

			float k = Math.min( 1f, t / DUR );
			float cx = baseX + offsets[i]
					+ (float)Math.sin( (k * 3f + i) * 1.4f ) * 1.2f;
			float cy = baseY - 18f * k;

			Image head = heads[i];
			ColorBlock stem = stems[i];
			head.x = cx - head.width() / 2f;
			head.y = cy - head.height();
			stem.x = cx - stem.width() / 2f;
			stem.y = cy;

			float a;
			if (k < 0.2f){
				a = k / 0.2f;
			} else {
				a = 1f - Math.max( 0f, (k - 0.55f) / 0.45f );
			}
			a = Math.max( 0f, Math.min( 1f, a ) );
			head.alpha( a );
			stem.alpha( a );
		}

		if (time >= total + 0.15f){
			killAndErase();
		}
	}
}
