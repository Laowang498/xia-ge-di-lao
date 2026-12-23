/*
 * 雪山大脚怪精灵（SnowMountainBigfootSprite）。
 * 贴图 snow_mountain_bigfoot.png：1250×29，25 帧 × 50×29。
 *
 * 来源：**直接取用用户提供的公开素材** `图片/怪物/极地巨人/polargiant_76x50/polargiant_76x50.png`
 * （20 列 × 6 行、每格 76×50），只做**机械裁边**（零重绘/零缩放/零调色）：
 * 把用到的 25 帧按并集包围盒 x22..71 / y8..36 统一裁掉四周透明留白（原格 76×50 会让角色悬空 14px），
 * 使脚下贴底、各帧框一致。行→帧序映射：
 *   行0 待机 4 帧 → 0-3；行2 行走 8 帧 → 4-11；行3 攻击 8 帧 → 12-19；行5 死亡 5 帧 → 20-24。
 * 另：zap = attack.clone()（项目惯例，缺 zap 会停帧）；新增 airborne()（升空期间使用，取跳起姿态帧 9）。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.watabou.noosa.TextureFilm;

public class SnowMountainBigfootSprite extends MobSprite {

	/** 单帧尺寸（必须与 snow_mountain_bigfoot.png 的实际裁切结果一致）。
	 *  2026-10-18 重裁：改为**以本体中心对称**裁切（见 docs/雪原BOSS-雪山大脚怪/import_bigfoot_v2_centered.py），
	 *  修掉"本体相对逻辑格偏移、玩家在它后方判距失准"的问题；宽度随攻击弧一并容纳（不裁）。 */
	public static final int FRAME_W = 67, FRAME_H = 29;

	private Animation airborne;
	/** 跳起姿态（"重砸"/"连跳"的跳起演出用）。 */
	private Animation jump;
	/** 落地姿态（"重砸"/"连跳"的落地演出用）。 */
	private Animation land;

	public SnowMountainBigfootSprite() {
		super();

		texture( Assets.Sprites.SNOW_MOUNTAIN_BIGFOOT );

		TextureFilm frames = new TextureFilm( texture, FRAME_W, FRAME_H );

		idle = new Animation( 8, true );
		idle.frames( frames, 0, 1, 2, 3 );

		run = new Animation( 10, true );
		run.frames( frames, 4, 5, 6, 7, 8, 9, 10, 11 );

		//攻击动画帧率受「动画加速」设置影响：开启时 ×2（时长减半）；zap 克隆同样继承
		attack = new Animation( SPDSettings.snowfieldAttackAnimFPS( 12 ), false );
		attack.frames( frames, 12, 13, 14, 15, 16, 17, 18, 19 );

		die = new Animation( 10, false );
		die.frames( frames, 20, 21, 22, 23, 24 );

		//升空形态（取行走行中"跳起"姿态帧 9）：单帧循环，落石第一阶段使用
		airborne = new Animation( 1, true );
		airborne.frames( frames, 9 );

		//跳起姿态（复用行走行内的"跳起"帧 9，与 airborne 同帧）：单帧循环，用于重砸/连跳的"跳起"演出
		jump = new Animation( 1, true );
		jump.frames( frames, 9 );

		//落地姿态（取攻击行最后一帧 19：砸击收势姿态，读作"落地砸下去"）：单帧循环，用于"落下"演出
		land = new Animation( 1, true );
		land.frames( frames, 19 );

		//缺 zap 会停帧（项目惯例）：攻击帧即施法帧
		zap = attack.clone();

		play( idle );
	}

	/** 升空动画（落石第一阶段：自身升空不可选取）。 */
	public void airborne() {
		play( airborne );
	}

	/** 跳起姿态（"重砸"/"连跳"的跳起演出）。 */
	public void jumpPose() {
		play( jump );
	}

	/** 落地姿态（"重砸"/"连跳"的落地演出）。 */
	public void landPose() {
		play( land );
	}

	@Override
	public void onComplete( Animation anim ) {
		//attack/zap 为非循环动画：播完回待机
		//（攻击的伤害结算由 Mob.doAttack 同步完成，故此处不再交给父类触发 onAttackComplete）
		if (anim == attack || anim == zap) {
			idle();
		}
		super.onComplete( anim );
	}

	@Override
	public int blood() {
		return 0xFF9ED8F2;     //冰霜（冰蓝）血液，与 FrostSlimeSprite 同族
	}
}
