/*
 * 家园防御单位贴图表。
 *
 * 帧尺寸、帧序列、帧率全部对齐主游戏对应 Sprite：
 * 老鼠 RatSprite / 史莱姆 SlimeSprite / 盾卫 ShieldedGuardSprite /
 * 狙击守卫 SniperGuardSprite / 巨剑守卫 GiantSwordGuardSprite。
 *
 * 之前的家园代码把三种守卫和史莱姆都按 16×16 切帧，且移动只播 0/1 两帧，
 * 导致老鼠移动时停在待机帧、史莱姆跨行错位、守卫切到别的单位身上。
 * 这里集中一份与主游戏一致的切帧表，场景层只消费，不再各自猜帧号。
 */

package com.shatteredpixel.shatteredpixeldungeon.home;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public final class HomeUnitArt {

	public final String texture;
	public final int frameW, frameH;

	public final int[] idle;
	public final float idleFps;
	public final int[] run;
	public final float runFps;
	public final int[] attack;
	public final float attackFps;
	public final int[] die;
	public final float dieFps;

	/** 家园地图里的显示缩放（1 格 = 16px）。 */
	public final float scale;

	/**
	 * 角色内容中心在帧内的 x 坐标（帧像素）。
	 * <p>定位时用它代替 frameW/2，使角色本体（而非整帧）对齐逻辑坐标，
	 * 修正帧内大量留白的贴图（如弓箭兵 96×72 帧内角色仅 29×41）造成的偏移。
	 */
	public final float anchorX;

	/** 贴图原生朝向是否朝左（如弓箭兵拉弓朝左）；朝右时为 false。 */
	public final boolean facesLeft;

	private TextureFilm film;

	public HomeUnitArt( String texture, int frameW, int frameH,
			int[] idle, float idleFps, int[] run, float runFps,
			int[] attack, float attackFps, int[] die, float dieFps, float scale,
			float anchorX, boolean facesLeft ){
		this.texture = texture;
		this.frameW = frameW;
		this.frameH = frameH;
		this.idle = idle;
		this.idleFps = idleFps;
		this.run = run;
		this.runFps = runFps;
		this.attack = attack;
		this.attackFps = attackFps;
		this.die = die;
		this.dieFps = dieFps;
		this.scale = scale;
		this.anchorX = anchorX;
		this.facesLeft = facesLeft;
	}

	public TextureFilm film(){
		if (film == null) film = new TextureFilm( texture, frameW, frameH );
		return film;
	}

	/** 手绘高分辨率素材用线性过滤；原版像素素材用 NEAREST，避免放大后发糊。 */
	public boolean smoothArt(){
		return this == ELF_SOLDIER || this == ELF_ARCHER || this == DRAGONFLY || this == SKELETON_BALLOON;
	}

	public float attackDuration(){
		return attack.length / attackFps;
	}

	public float dieDuration(){
		return die.length / dieFps;
	}

	//*************************** 怪物 ***************************

	/** 老鼠：16×15，run 6~10，attack 2~5，die 11~14；显示高约 20px（与普通小兵同尺度）。 */
	public static final HomeUnitArt RAT = new HomeUnitArt(
			Assets.Sprites.RAT, 16, 15,
			new int[]{0, 0, 0, 1}, 2f,
			new int[]{6, 7, 8, 9, 10}, 10f,
			new int[]{2, 3, 4, 5, 0}, 15f,
			new int[]{11, 12, 13, 14}, 10f,
			20f / 15f, 8f, false );

	/** 史莱姆：14×12，run 0,2,3,3,2,0，attack 2,3,4,6,5，die 0,5,6,7。 */
	public static final HomeUnitArt SLIME = new HomeUnitArt(
			Assets.Sprites.SLIME, 14, 12,
			new int[]{0, 1, 1, 0}, 3f,
			new int[]{0, 2, 3, 3, 2, 0}, 10f,
			new int[]{2, 3, 4, 6, 5}, 15f,
			new int[]{0, 5, 6, 7}, 10f,
			1.5f, 7f, false );

	/** 大史莱姆：沿用普通史莱姆贴图，按主游戏 GiantSlimeSprite 口径放大（1.5×1.4≈2.1）。 */
	public static final HomeUnitArt GIANT_SLIME = new HomeUnitArt(
			Assets.Sprites.SLIME, 14, 12,
			new int[]{0, 1, 1, 0}, 3f,
			new int[]{0, 2, 3, 3, 2, 0}, 10f,
			new int[]{2, 3, 4, 6, 5}, 15f,
			new int[]{0, 5, 6, 7}, 10f,
			2.1f, 7f, false );

	//*************************** 兵营守卫 ***************************

	/**
	 * 普通小兵（精灵保卫战发条士兵）。
	 * <p>soldier.png 52×34/帧；每级 23 帧：0 待机 / 1~5 行走 / 6~16 攻击 / 17~22 倒地。
	 * 家园只用 1 级外观（等级偏移 0）。显示高度 20px（约 1.25 格），与家园其他单位同尺度。
	 * <p>角色本体在帧内 x 17~36（中心 26.5），原生朝右（攻击斩击弧朝右）。
	 */
	public static final HomeUnitArt ELF_SOLDIER = new HomeUnitArt(
			"sprites/elfdefense/soldier.png", 52, 34,
			new int[]{0}, 2f,
			new int[]{1, 2, 3, 4, 5}, 10f,
			new int[]{6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16}, 14f,
			new int[]{17, 18, 19, 20, 21, 22}, 10f,
			20f / 34f, 26.5f, false );

	/**
	 * 弓箭兵（精灵保卫战精灵三兄弟·弓箭手）。
	 * <p>elf_trio_archer.png 96×72/帧，16 帧横排：0~2 待机 / 3~8 行走 / 9~15 攻击。
	 * <p>帧内留白极大：角色本体仅约 29×41（全部帧角色中心 x 中位数 58），
	 * 缩放按角色实际高度归一（0.375 → 可见高约 15px，与普通小兵一致），
	 * 而不是按整帧高计算（旧值 20/72 导致角色只有约 11px 高）。
	 * <p>原生朝向朝左（攻击帧拉弓方向朝左），翻转逻辑需取反。
	 */
	public static final HomeUnitArt ELF_ARCHER = new HomeUnitArt(
			"sprites/elfdefense/elf_trio_archer.png", 96, 72,
			new int[]{0, 1, 2}, 3f,
			new int[]{3, 4, 5, 6, 7, 8}, 10f,
			new int[]{9, 10, 11, 12, 13, 14, 15}, 14f,
			new int[]{13, 14, 15}, 10f,
			0.375f, 58f, true );

	/** 猪：手绘 16×16，6 帧（0~2 待机 / 3~5 行走）。 */
	public static final HomeUnitArt PIG = new HomeUnitArt(
			"sprites/home/pig.png", 16, 16,
			new int[]{0, 1, 2}, 2f,
			new int[]{3, 4, 5}, 8f,
			new int[]{0}, 2f,
			new int[]{0}, 2f,
			1.5f, 8f, false );

	/** 牛：手绘 16×16，6 帧（0~2 待机 / 3~5 行走）。 */
	public static final HomeUnitArt COW = new HomeUnitArt(
			"sprites/home/cow.png", 16, 16,
			new int[]{0, 1, 2}, 2f,
			new int[]{3, 4, 5}, 8f,
			new int[]{0}, 2f,
			new int[]{0}, 2f,
			1.5f, 8f, false );

	/**
	 * 可爱老鼠：家园场景装饰生物（2026-11-24）。
	 * <p>sprites/home/cute_mouse.png 32×32/帧，12 帧横排：0~5 待机 / 6~11 跑动。
	 * 帧内角色本体约 16×10，x 居中（anchor 16），原生朝向朝右；
	 * 素材整体下移 12px 对齐帧底，脚底贴地与 pig/cow 的 sync 约定一致。
	 * 只用 idle/run 两个序列；无攻击与死亡表现（纯装饰，不参与战斗）。
	 */
	public static final HomeUnitArt CUTE_MOUSE = new HomeUnitArt(
			"sprites/home/cute_mouse.png", 32, 32,
			new int[]{0, 1, 2, 3, 4, 5}, 2f,
			new int[]{6, 7, 8, 9, 10, 11}, 10f,
			new int[]{0}, 2f,
			new int[]{0}, 2f,
			1.5f, 16f, false );

	/**
	 * 豺狼巡查：主游戏 GnollSprite 切帧，12×15；显示高约 20px（与普通小兵同尺度）。
	 * idle {0,0,0,1,0,0,1,1}@2 / run {4,5,6,7}@12 / attack {2,3,0}@12 / die {8,9,10}@12。
	 */
	public static final HomeUnitArt GNOLL = new HomeUnitArt(
			Assets.Sprites.GNOLL, 12, 15,
			new int[]{0, 0, 0, 1, 0, 0, 1, 1}, 2f,
			new int[]{4, 5, 6, 7}, 12f,
			new int[]{2, 3, 0}, 12f,
			new int[]{8, 9, 10}, 12f,
			20f / 15f, 6f, false );

	/**
	 * 豺狼重盾手：主游戏 GnollShieldBearerSprite 切帧，12×15，帧序与豺狼巡查一致；显示高约 20px。
	 */
	public static final HomeUnitArt GNOLL_SHIELD_BEARER = new HomeUnitArt(
			Assets.Sprites.GNOLL_SHIELD_BEARER, 12, 15,
			new int[]{0, 0, 0, 1, 0, 0, 1, 1}, 2f,
			new int[]{4, 5, 6, 7}, 12f,
			new int[]{2, 3, 0}, 12f,
			new int[]{8, 9, 10}, 12f,
			20f / 15f, 6f, false );

	/** 螃蟹：主游戏 CrabSprite 切帧，16×16；显示高约 20px（与普通小兵同尺度）。 */
	public static final HomeUnitArt CRAB = new HomeUnitArt(
			Assets.Sprites.CRAB, 16, 16,
			new int[]{0, 1, 0, 2}, 5f,
			new int[]{3, 4, 5, 6}, 15f,
			new int[]{7, 8, 9}, 12f,
			new int[]{10, 11, 12, 13}, 12f,
			20f / 16f, 8f, false );

	/**
	 * 雪原投矛哥布林：主游戏 SnowSpearGoblinSprite 切帧，43×26 单行 25 帧。
	 * idle 0-5@6 / run 6-13@10 / attack(投掷手势) 14-19@12 / die 20-24@10。
	 * 帧宽 43px、美术本体约 21px 居中（anchor 21.5），显示高约 20px（scale 0.8）。
	 */
	public static final HomeUnitArt SNOW_SPEAR_GOBLIN = new HomeUnitArt(
			Assets.Sprites.SNOW_SPEAR_GOBLIN, 43, 26,
			new int[]{0, 1, 2, 3, 4, 5}, 6f,
			new int[]{6, 7, 8, 9, 10, 11, 12, 13}, 10f,
			new int[]{14, 15, 16, 17, 18, 19}, 12f,
			new int[]{20, 21, 22, 23, 24}, 10f,
			0.8f, 21.5f, false );

	/**
	 * 蛇（2026-11-27 兵营革新）：主游戏 SnakeSprite 切帧，12×11。
	 * idle {0×15,1×10,2,3,2,1,1}@10（吐舌快、起伏慢）/ run {4,5,6,7}@8 /
	 * attack {8,9,10,9,0}@15 / die {11,12,13}@10，帧序与 SnakeSprite 完全一致。
	 */
	public static final HomeUnitArt SNAKE = new HomeUnitArt(
			Assets.Sprites.SNAKE, 12, 11,
			new int[]{0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
					1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 2, 3, 2, 1, 1}, 10f,
			new int[]{4, 5, 6, 7}, 8f,
			new int[]{8, 9, 10, 9, 0}, 15f,
			new int[]{11, 12, 13}, 10f,
			1.5f, 6f, false );

	/**
	 * 骷髅盾牌兵：主游戏 shield_skeleton.png，12×15 帧，帧序同 SkeletonSprite
	 * （0+c 待机 13 帧后 1,2,3 转头 / 4~9 跑 / 14~16 攻击 / 10~13 倒地）。
	 * 盾碎后 Soldier 切回 {@link #SKELETON}（同帧序、无盾贴图）。
	 */
	public static final HomeUnitArt SHIELD_SKELETON = new HomeUnitArt(
			Assets.Sprites.SHIELD_SKELETON, 12, 15,
			new int[]{0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 2, 3}, 12f,
			new int[]{4, 5, 6, 7, 8, 9}, 15f,
			new int[]{14, 15, 16}, 15f,
			new int[]{10, 11, 12, 13}, 12f,
			20f / 15f, 6f, false );

	/** 骷髅（自爆兵 / 盾碎后的盾牌兵）：主游戏 skeleton.png，帧序同上。 */
	public static final HomeUnitArt SKELETON = new HomeUnitArt(
			Assets.Sprites.SKELETON, 12, 15,
			new int[]{0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 2, 3}, 12f,
			new int[]{4, 5, 6, 7, 8, 9}, 15f,
			new int[]{14, 15, 16}, 15f,
			new int[]{10, 11, 12, 13}, 12f,
			20f / 15f, 6f, false );

	/** Temporary rendering with the existing dungeon bat frame layout. */
	public static final HomeUnitArt BAT = new HomeUnitArt(
			Assets.Sprites.BAT, 15, 15,
			new int[]{0, 1}, 8f, new int[]{0, 1}, 12f,
			new int[]{2, 3, 0, 1}, 12f, new int[]{4, 5, 6}, 12f,
			1f, 7.5f, false );

	private static final HomeUnitArt HERMIT_CRAB = new HomeUnitArt(
			Assets.Sprites.CRAB, 16, 16,
			new int[]{16, 17, 16, 18}, 1f, new int[]{19, 20, 21, 22}, 12f,
			new int[]{23, 24, 25}, 12f, new int[]{26, 27, 28, 29}, 10f,
			1.25f, 7f, false );

	private static final HomeUnitArt CORROSIVE_SLIME = new HomeUnitArt(
			Assets.Sprites.SLIME, 14, 12,
			new int[]{9, 10, 10, 9}, 3f, new int[]{9, 11, 12, 12, 11, 9}, 10f,
			new int[]{11, 12, 13, 15, 14}, 15f, new int[]{9, 14, 15, 16}, 10f,
			1.5f, 7f, false );

	private static final HomeUnitArt DRAGONFLY = new HomeUnitArt(
			"sprites/home/dragonfly.png", 512, 512,
			new int[]{0, 1}, 10f, new int[]{1, 0}, 14f,
			new int[]{2, 2, 1}, 15f, new int[]{3}, 5f,
			25.6f / 512f, 256f, false );

	private static final HomeUnitArt FLY = new HomeUnitArt(
			Assets.Sprites.SWARM, 16, 16,
			new int[]{0, 1, 2, 3, 4, 5}, 15f, new int[]{0, 1, 2, 3, 4, 5}, 15f,
			new int[]{6, 7, 8, 9}, 20f, new int[]{10, 11, 12, 13, 14}, 15f,
			1.25f, 8f, true );

	/**
	 * 老鹰（2026-12-10）：用户素材 32×32，4×4 网格 16 帧（行优先）：
	 * 0~3 悬停拍翼 / 4~7 向右飞行 / 8~11 伸爪扑击 / 12~15 失速坠落。
	 * 帧内本体约 x 7~30（anchor 18.5）、高约 21~29px，scale 0.78 显示约 16~23px（与蜻蜓同尺度）；
	 * 帧底留白 6~8px 配合飞行单位 -9px 悬浮偏移观感自然；原生朝右。
	 */
	public static final HomeUnitArt EAGLE = new HomeUnitArt(
			"sprites/home/eagle.png", 32, 32,
			new int[]{0, 1, 2, 3}, 6f,
			new int[]{4, 5, 6, 7}, 12f,
			new int[]{8, 9, 10, 11}, 15f,
			new int[]{12, 13, 14, 15}, 10f,
			0.78f, 18.5f, false );

	/**
	 * 骷髅热气球（2026-12-10）：用户高清原图 1254×1254 整图重采样为 512×512（4×4 网格 128×128/帧，行优先）：
	 * 0~3 悬停 / 4~7 前飞 / 8~11 探手·取弹·伸手·松手（投弹动作） / 12~15 下落坠毁（炸弹落出，最长 y125 仍在帧内）。
	 * 主体帧内容 x27~110（anchor 63.75）、悬停帧高约 91px，scale 0.262 显示约 24px（1.5 格，与原 64px 版观感一致）。
	 * <p>2026-12-10 二次降采样修卡顿：原 1024×1024（256/帧）显示仅约 24px = 8 倍缩比，
	 * 线性过滤下动画位移采样严重走样 → 视觉闪烁/卡顿；缩到 512（128/帧）后缩比降为 4 倍，观感平滑。
	 * 手绘高分辨率素材走 smoothArt 线性过滤；原生朝右；死亡帧为气球下落 4 帧。
	 */
	public static final HomeUnitArt SKELETON_BALLOON = new HomeUnitArt(
			"sprites/home/skeleton_balloon.png", 128, 128,
			new int[]{0, 1, 2, 3}, 6f,
			new int[]{4, 5, 6, 7}, 10f,
			new int[]{8, 9, 10, 11}, 12f,
			new int[]{12, 13, 14, 15}, 8f,
			0.262f, 63.75f, false );

	/**
	 * DM-200（2026-12-10）：复用主游戏 dm200.png（21×18，帧序与 DM200Sprite 一致，c=0 基础外观）：
	 * idle 0,1 / run 2,3 / attack 4,5,6（喷气近战） / die 9,10,11。
	 * scale 20/18 显示高约 20px（与普通小兵同尺度），帧内基本无留白（anchor 10.5），原生朝右。
	 */
	public static final HomeUnitArt DM200 = new HomeUnitArt(
			Assets.Sprites.DM200, 21, 18,
			new int[]{0, 1}, 6f,
			new int[]{2, 3}, 10f,
			new int[]{4, 5, 6}, 15f,
			new int[]{9, 10, 11}, 10f,
			20f / 18f, 10.5f, false );

	public static HomeUnitArt forTroop( HomeTroop troop ){
		if (troop == null) return ELF_SOLDIER;
		switch (troop){
			case RAT: return RAT;
			case CRAB: return CRAB;
			case HERMIT_CRAB: return HERMIT_CRAB;
			case SLIME: return SLIME;
			case CORROSIVE_SLIME: return CORROSIVE_SLIME;
			case DRAGONFLY: return DRAGONFLY;
			case FLY: return FLY;
			case SPEAR_GOBLIN: return SNOW_SPEAR_GOBLIN;
			case ARCHER: return ELF_ARCHER;
			case BAT: return BAT;
			//柴豹巡查复用豺狼巡查切帧（用户已确认，无新美术）
			case CHEETAH_PATROL: return GNOLL;
			//柴狼重盾手复用豺狼重盾手切帧
			case GNOLL_SHIELD: return GNOLL_SHIELD_BEARER;
			case SNAKE: return SNAKE;
			case SKELETON_SHIELD: return SHIELD_SKELETON;
			case SKELETON_BOMBER: return SKELETON;
			//2026-12-10：新增单位贴图（老鹰/骷髅热气球为用户素材；DM-200 复用主游戏 DM-200）
			case EAGLE: return EAGLE;
			case SKELETON_BALLOON: return SKELETON_BALLOON;
			case DM200: return DM200;
			default: return ELF_SOLDIER;
		}
	}
}
