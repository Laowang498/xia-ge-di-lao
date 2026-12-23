/*
 * 繁花/战火世界（17~19层）新基础怪：邪恶矮人战士精灵。
 * 贴图 evil_dwarf_warrior.png 为两排（16×16 帧格）：
 *   上排帧0-15  = 无盾本体（0-3待机 / 4-7移动 / 8-11攻击 / 12-15死亡）
 *   下排帧16-31 = 同本体叠加塔盾（帧偏移 16）
 * 盾牌碎裂后切换为无盾帧集（偏移 0），照 ShieldedGuardSprite 范式。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EvilDwarfWarrior;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.watabou.noosa.TextureFilm;

public class EvilDwarfWarriorSprite extends MobSprite {

	//持盾段起始帧号（下排 = 16）
	public static final int SHIELDED_OFFSET = 16;

	public EvilDwarfWarriorSprite() {
		super();

		texture( Assets.Sprites.EVIL_DWARF_WARRIOR );

		buildAnimations( SHIELDED_OFFSET );

		play( idle );
	}

	/** c = 16 持盾段；c = 0 无盾段 */
	private void buildAnimations( int c ) {
		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 3, true );
		idle.frames( frames, 0+c, 1+c, 2+c, 3+c );

		run = new Animation( 12, true );
		run.frames( frames, 4+c, 5+c, 6+c, 7+c );

		attack = new Animation( 10, false );
		attack.frames( frames, 8+c, 9+c, 10+c, 11+c );

		die = new Animation( 10, false );
		die.frames( frames, 12+c, 13+c, 14+c, 15+c );
	}

	@Override
	public void link( Char ch ) {
		super.link( ch );
		//读档恢复：已碎盾则静默切换为无盾帧集
		if (ch instanceof EvilDwarfWarrior && ((EvilDwarfWarrior) ch).shieldBroken()) {
			breakShield();
		}
	}

	/** 盾牌碎裂：切换为无盾帧集 + 碎裂特效 */
	public void breakShield() {
		Animation cur = curAnim;

		buildAnimations( 0 );

		play( cur == null ? idle : cur );

		if (ch != null && Dungeon.level != null && Dungeon.level.heroFOV[ch.pos]) {
			emitter().burst( Speck.factory( Speck.BONE ), 8 );
		}
	}
}