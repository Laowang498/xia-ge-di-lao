/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.LittleSkullSkin;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeroDisguise;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroAction;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin;
import com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightOrielFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.RibbonClericFx;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;
import com.watabou.utils.RectF;

public class HeroSprite extends CharSprite {
	
	private static final int FRAME_WIDTH	= 12;
	private static final int FRAME_HEIGHT	= 15;
	
	/** 元素精灵图集帧宽：本体 12px 居中占 x=2..13（图集规格 336x128，16x15 帧位；翅膀已拆成图层，不占帧位） */
	public static final int ELF_FRAME_WIDTH	= 16;

	/**
	 * 骑士图集帧宽高：Tiny Fantasy 源图 544x288，每行动作占 32px 高的格位，
	 * 美术本体底边贴合格位底边。帧高必须取满 32，否则攻击/格挡等行会被裁掉下半身。
	 */
	public static final int KNIGHT_FRAME_WIDTH	= 38;
	public static final int KNIGHT_FRAME_HEIGHT	= 32;

	/**
	 * 剑仙图集帧宽高：由用户手工序列帧（480x480 插画风）按 8:1 整数缩放生成，
	 * 29 张素材共用一个坐标系以保证动画不抖动。37 帧布局（见 docs/新增剑仙角色/art/build_sheet_60_v2.py）。
	 * 帧 60x60 大于默认 12x15，由 JIANXIAN_SCALE 缩放到约 27px 显示（约 1.7 格）。
	 */
	public static final int JIANXIAN_FRAME_WIDTH	= 60;
	public static final int JIANXIAN_FRAME_HEIGHT	= 60;
	/**
	 * 剑仙显示缩放：60 * 0.45 ≈ 27px，占约 1.7 格（逻辑占地仍为 1 格）。
	 * 2026-10-25 用户实机反馈「模型偏大」：0.62（≈37px）→ 0.45（≈27px）。
	 * 这里只改渲染缩放，不动 21 帧动画帧数据，因此「缩小但不失帧」。
	 */
	public static final float JIANXIAN_SCALE		= 0.45f;

	/**
	 * 机关师显示缩放：38x32 帧 × 0.65 ≈ 25px，帧内机器人本体约 29x32，
	 * 1:1 渲染时接近 2 格宽（用户实机反馈「体积过大」）；0.65 后本体约 19px，与骑士观感一致。
	 */
	public static final float ENGINEER_SCALE		= 0.65f;

	//==================== 60x60 高清皮肤（大力士·深海女仆）====================
	/** 高清皮肤图集每帧边长 */
	public static final int HD_FRAME = 60;
	/** 高清皮肤图集每行帧位（图集宽 26*60 = 1560） */
	public static final int HD_COLS = 26;
	/** 行序号：0 饥饿待机 / 1 待机 / 2 进食 / 3 进食过渡 / 4 攻击 / 5 行走 / 6 闪避 / 7 忍耐 / 8 跃击 / 9 千拳万语 / 10 死亡 */
	public static final int ROW_HUNGRY = 0, ROW_IDLE = 1, ROW_EAT = 2, ROW_EAT_TRANS = 3,
			ROW_ATTACK = 4, ROW_WALK = 5, ROW_DODGE = 6, ROW_ENDURE = 7, ROW_LEAP = 8,
			ROW_FISTS = 9, ROW_DIE = 10;

	/** 高清皮肤帧表缓存（按图集路径） */
	private static final java.util.HashMap<String, TextureFilm> hdFilms = new java.util.HashMap<>();

	/** 高清皮肤专属动画（非高清皮肤时为 null） */
	private Animation hdHungryIdle, hdEat, hdEatTrans, hdDodge, hdEndure, hdLeap, hdFists;
	/** 女猎手高清皮肤专属远程、箭雨与门锁/宝箱互动动画。 */
	private Animation hdRemote, hdArrowRain, hdInteract;
	/** 攻击三段：起手 / 连击 / 收招（收招挂在 attack 字段，由父类回调识别） */
	private Animation hdAtk1, hdAtk2;
	/** 攻击链等待中的回调（父类的 animCallback 只在最后一段触发） */
	private Callback hdAtkSaved;
	/** 高清皮肤当前渲染缩放（0 = 非高清皮肤） */
	private float hdScale;
	private boolean scaledBasic;
	private boolean skinActionClock, hdInteractionClock;
	private boolean littleSkull;
	/** 跑动→静止之间留 0.15s 间隔：期间暂停动画保持最后一帧跑动姿势 */
	private float hdStopTimer;
	/** 跃击落地后保持最后一帧（坐地），直到被其它动作打断 */
	private boolean hdSitting;
	/** 当前这一串攻击动作是「互动（开宝箱/钥匙房）」触发的，播完要走 onOperateComplete */
	private boolean hdOperating;
	
	private static final int RUN_FRAMERATE	= 20;
	
	private static TextureFilm tiers;
	private static TextureFilm knightFrames;
	private static final java.util.HashMap<String, TextureFilm> knightFilms = new java.util.HashMap<>();
	/** 剑仙图集帧表（60x60，21 帧），首次使用时构建 */
	private static TextureFilm jianxianFilm;
	
	/** 当前动画图集来源职业（含伪装/变身）：元素精灵图集帧更宽，需按 16px 取帧 */
	private HeroClass sheetClass;

	/** 骑士当前使用的图集路径（有盾/无盾、英灵黄剑），用于运行时换表。 */
	private String currentKnightSheet;
	private boolean oriel;
	
	private Animation fly;
	private Animation read;

	/** 骑士盾牌格挡/格挡伤害动画（第六/七排） */
	public Animation block, blockUp, blockHit;
	/** 骑士横斩专用攻击动画（第四排 ATTACK 1） */
	public Animation attackSlash;
	/** 骑士冲锋专属冲刺动画（第10排 46~55，循环）；非骑士图集为 null 时回退 run */
	public Animation knightCharge;

	/** 变怪物挑战：当前应用的贴图排偏移（0=普通/持盾，鼠守卫破盾=15 无盾排）；<0 表示非变身模型。 */
	private int mobShieldRow = -1;

	/** 元素精灵的翅膀图层（子挂载，见 ElfWings）：侧身一套（远翅+近翅）、面朝屏幕一套（左右各一片）；非精灵职业为 null */
	private ElfWings wingsSide, wingsFront;

	/** 强化石·牧师方向B【暗影法球】影球图层（子挂载，见 ShadowOrbLayer）；非牧师/未选月影教派/无影球时自动不绘制 */
	private final ShadowOrbLayer shadowOrbs = new ShadowOrbLayer();

	/** 剑仙：主剑悬浮图层（子挂载，见 JianXianSwordLayer）；非剑仙职业不绘制 */
	private final JianXianSwordLayer jianXianSword = new JianXianSwordLayer();

	/** 达克摩斯之剑：头顶悬剑图层（子挂载，见 DamoclesSwordLayer）；背包无剑时不绘制 */
	private final DamoclesSwordLayer damoclesSword = new DamoclesSwordLayer();

	/** 死亡倒计时：头顶时钟图层（子挂载，见 DeathClockLayer）；无 buffs.DeathCountdown 时不绘制 */
	private final DeathClockLayer deathClock = new DeathClockLayer();

	/** 剑仙专属表现动画：闪避（帧18-21）、主动技演出（帧22-26）；非剑仙为 null */
	public Animation jxDodge, jxAbility;
	private Animation jxEat;
	private Animation vesperEat;
	private boolean sunrise, sunriseInFlight;
	private Animation sunriseDodge, sunriseLeap, sunriseLand, sunriseFists;
	private final com.shatteredpixel.shatteredpixeldungeon.effects.StrongmanSunriseFx.Hunker sunriseAura =
			new com.shatteredpixel.shatteredpixeldungeon.effects.StrongmanSunriseFx.Hunker();
	private Image vesperCast;

	// ==================== 机甲驾驶员·融合机甲（2026-11-27） ====================
	/** 机甲普攻 6 帧备份（attack 字段会在相位斩时被临时替换为 17 帧动画，下次 attack 调用前复位）。 */
	private Animation mechaAttackBase;
	/** 机甲相位斩 17 帧动画（HeroSprite.attack 检测 PhaseSlashCharged 时切换）。 */
	private Animation mechaPhaseSlash;
	/** 相位斩独立演出对象（帧同 mechaPhaseSlash、不同实例）：结算兜底补播用，见 playPhaseSlashCosmetic */
	private Animation mechaPhaseSlashCosmetic;
	/**
	 * 相位斩前摇是否已播放：attack() 覆写切换到 mechaPhaseSlash 时置 true。
	 * MechaSkills.executePhaseSlash 结算时读取——若前摇异常未播则补播兜底动画，
	 * 保证"相位斩就绪后的下次近战攻击必定有斩击动画"（2026-11-27 用户反馈）。
	 */
	public boolean phaseSlashAnimPlayed;

	/**
	 * 相位斩兜底演出（2026-11-27）：结算点（executePhaseSlash）发现前摇动画未播时补播。
	 * 使用独立 Animation 实例（mechaPhaseSlashCosmetic），onComplete 不会命中
	 * attack/operate 字段比较，因此不会二次触发 onAttackComplete 导致重复结算。
	 */
	public void playPhaseSlashCosmetic(){
		if (mechaPhaseSlashCosmetic == null) return;
		//有等待回调的动画（攻击/变身前摇）不打断，避免破坏既有收尾链路
		if (animCallback != null) return;
		play( mechaPhaseSlashCosmetic );
	}
	/** 机甲变身 3 帧动画（beginMorph 后的一次性 operate 消费）。 */
	private Animation mechaTransform;
	private Animation mechaFold;

	/** 退甲后半段反向使用原图集；不抢技能或交互的待处理回调。 */
	public synchronized void foldMecha(){
		foldMecha(1f);
	}

	public synchronized void foldMecha(float visualRate){
		if (mechaFold != null && ch == Dungeon.hero && animCallback == null
				&& !awaitingCompletionAnim()
				&& com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm.isMecha( Dungeon.hero )){
			mechaFold.delay = 1f / (7f * visualRate);
			play(mechaFold);
		}
	}
	/** 机甲通用 operate 备份（读卷轴等非变身操作用，防 busy 卡死的非循环动画）。 */
	private Animation mechaOperateBase;
	/** 机甲变身动画待消费标记（beginMorph 置位，operate 覆写消费一次）。 */
	private boolean mechaTransformPending;

	/** MorphForm.beginMorph 变身完成时调用：让接下来的一次 operate 播变身 3 帧。 */
	public void playMechaTransformAnim(){
		mechaTransformPending = true;
	}

	public HeroSprite() {
		super();
		
		sheetClass = Dungeon.hero.heroClass;
		texture( Dungeon.hero.heroClass.spritesheet() );
		updateArmor();
		
		link( Dungeon.hero );
		
		if (ch.isAlive())
			idle();
		else
			die();
	}

	/**
	 * 骑士（2026-11-24）：新 knight.png 换图后帧内美术本体已居中（实测 IDLE 帧身体中心 x≈19.5，
	 * 帧中心 19；脚底贴帧底），父类按整帧居中+底对齐即可落在格子中心。
	 * 旧图时代的「身体偏左、帧右侧含长剑」+7px 补偿已随换图失效，残留会把整个模型推向
	 * 格子右侧墙体（用户实机反馈「站在格子内但模型一半在墙里」），此处不再做任何偏移。
	 */
	@Override
	public com.watabou.utils.PointF worldToCamera(int cell) {
		com.watabou.utils.PointF p = super.worldToCamera(cell);
		if (littleSkull && Dungeon.level != null && Camera.main != null) {
			final int tile = com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap.SIZE;
			p.x = PixelScene.align(Camera.main, ((cell % Dungeon.level.width()) + 0.5f)*tile
					- LittleSkullSkin.COMBAT_W*LittleSkullSkin.SCALE*0.5f);
			p.y = PixelScene.align(Camera.main, ((cell / Dungeon.level.width()) + 1f)*tile
					- LittleSkullSkin.FOOT_ROW*LittleSkullSkin.SCALE - tile*perspectiveRaise);
			return p;
		}
		//剑仙：父类按未缩放的 60x60 帧宽高做居中/底对齐，而实际显示为 60*0.62≈37px，
		//会导致角色偏左偏上、站到格子边缘。这里按缩放后尺寸重新对齐。
		if (sheetClass == HeroClass.JIANXIAN && Dungeon.hero != null
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm
						.isTransformed(Dungeon.hero)) {
			final int csize = com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap.SIZE;
			float w = JIANXIAN_FRAME_WIDTH * JIANXIAN_SCALE;
			float h = JIANXIAN_FRAME_HEIGHT * JIANXIAN_SCALE;
			p.x = PixelScene.align(Camera.main,
					((cell % Dungeon.level.width()) + 0.5f) * csize - w * 0.5f);
			p.y = PixelScene.align(Camera.main,
					((cell / Dungeon.level.width()) + 1.0f) * csize - h - csize * perspectiveRaise);
		}
		//机关师：父类按未缩放的 38x32 帧宽高做居中/底对齐，而实际显示为 38*0.65≈25px，
		//会导致角色偏左偏上。这里按缩放后尺寸重新对齐（与剑仙同口径）。
		if (sheetClass == HeroClass.ENGINEER && Dungeon.hero != null
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm
						.isTransformed(Dungeon.hero)) {
			final int csize = com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap.SIZE;
			boolean mech = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm.isMecha( Dungeon.hero );
			float w = (mech ? 48 : KNIGHT_FRAME_WIDTH) * ENGINEER_SCALE;
			float h = (mech ? 48 : KNIGHT_FRAME_HEIGHT) * ENGINEER_SCALE;
			p.x = PixelScene.align(Camera.main,
					((cell % Dungeon.level.width()) + 0.5f) * csize - w * 0.5f);
			p.y = PixelScene.align(Camera.main,
					((cell / Dungeon.level.width()) + 1.0f) * csize - h - csize * perspectiveRaise);
		}
		//高清皮肤：父类按未缩放帧宽高算出的坐标会偏左偏上，这里按当前皮肤帧尺寸重新对齐
		if (hdScale > 0f && Dungeon.hero != null
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm
						.isTransformed(Dungeon.hero)) {
			final int csize = com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap.SIZE;
			HeroSkin hdSkin = HeroSkin.equippedFor( sheetClass );
			float frameSize = hdSkin != null && hdSkin.frameSize > 0 ? hdSkin.frameSize : HD_FRAME;
			float w = frameSize * hdScale;
			float h = frameSize * hdScale;
			p.x = PixelScene.align(Camera.main,
					((cell % Dungeon.level.width()) + 0.5f) * csize - w * 0.5f);
			p.y = PixelScene.align(Camera.main,
					((cell / Dungeon.level.width()) + 1.0f) * csize - h - csize * perspectiveRaise);
		}
		return p;
	}

	@Override
	public void turnTo(int from, int to) {
		//机关师：素材为正面像、攻击帧的扳手/特效在画面左侧（素材「朝左」），
		//与引擎约定「未翻转=朝右」相反——2026-11-24 用户实机反馈朝向错误。
		//这里取反父类的翻转映射：向右移动时翻转（显示素材原方向），向左移动时不翻转。
		if (sheetClass == HeroClass.ENGINEER
				&& Dungeon.hero != null
				//机甲/终结者形态：素材朝右（mecha.png 爪在右前、天线在左后），
				//走父类标准映射，不做工程师基础素材的朝左取反（2026-11-27 用户反馈朝向颠倒）
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm.isMecha( Dungeon.hero )
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm
						.isTransformed(Dungeon.hero)) {
			int fx = from % Dungeon.level.width();
			int tx = to % Dungeon.level.width();
			if (tx > fx) {
				flipHorizontal = true;
			} else if (tx < fx) {
				flipHorizontal = false;
			}
			return;
		}
		//剑仙：2026-10-25 换的新素材角色朝右（攻击帧剑往右出），与引擎约定「未翻转=朝右」一致
		//→ 直接用父类的绝对映射，不再做取反。旧素材朝左，曾在这里取反；那反而在换素材后
		//变成「往左走显示朝右」（用户 2026-10-25 实机反馈）。若再换回朝左素材，需在此恢复取反。
		//骑士（2026-11-24）：+7px 偏移补偿已随换图移除，翻转不再影响贴图位置，
		//原先「翻转后重算坐标」的兜底已删除；剑仙对齐同样与翻转无关。
		super.turnTo(from, to);
	}

	/** 是否正在使用骑士本体图集（排除变怪物/伪装）。 */
	public boolean isKnightModel() {
		return sheetClass == HeroClass.KNIGHT && Dungeon.hero != null
				&& Dungeon.hero.heroClass == HeroClass.KNIGHT
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm
						.isTransformed(Dungeon.hero);
	}

	/**
	 * 光环/护盾特效的视觉中心。
	 * 新图（2026-11-24）帧内美术本体已居中：实测身体包围盒中心约 (19, 24)，
	 * 水平方向即帧中心（19），垂直方向略低于帧中心（16）；翻转后位置不变。
	 * （旧图身体偏左下 (9, 21)，+7px/翻转分支已随换图移除。）
	 */
	public PointF auraCenter() {
		if (isKnightModel()) {
			float s = Math.max(0.5f, scale.x);
			return new PointF(x + (KNIGHT_FRAME_WIDTH / 2f) * s, y + 24f * s);
		}
		return center();
	}

	/** 光环/护盾特效半径：骑士按美术本体尺寸取 19px，其余职业沿用整帧对角线。 */
	public float auraRadius() {
		float s = Math.max(0.5f, scale.x);
		if (isKnightModel()) return 19f * s;
		return (float) Math.sqrt(width() * width() + height() * height()) / 2f * s + 6f;
	}

	public void disguise(HeroClass cls){
		sheetClass = cls;
		texture( cls.spritesheet() );
		updateArmor();
	}

	/** 换装请求挂起标记：正在播放收尾动画时申请换装，待该动画自然播完（onComplete 回 idle）后补执行。 */
	private boolean pendingArmorUpdate;

	/**
	 * 安全换装入口：收尾动画（attack/operate）播放中则挂起，其余情况立即换装。
	 *
	 * 背景（蓄血圣杯 BUG，同 BUG 066 死区族）：updateArmor() 末尾会 idle()——若英雄正处于
	 * operate 动画播放中（如蓄血圣杯自伤时触发白银狮子头免死换装），动画会被打断，
	 * onComplete→onOperateComplete→ready() 永不触发，英雄永久卡在 busy，游戏冻结。
	 * 挂起后由 onComplete 钩子在动画播完、英雄 ready 之后补一次换装，外观无缝更新。
	 */
	public void requestArmorRefresh(){
		if (awaitingCompletionAnim()){
			pendingArmorUpdate = true;
		} else {
			updateArmor();
		}
	}

	/**
	 * 「动画加速」设置切换后的即时刷新：只改当前怪物形态攻击动画的帧间隔，
	 * 不调用 updateArmor、不重放/打断正在播的攻击或施法动画（避免收尾回调丢失）。
	 * 三段攻击皮肤保留各自倍率；其余新皮肤由局部动画时钟即时读取开关。
	 */
	public void refreshMobAttackAnimSpeed(){
		if (ch == null || Dungeon.hero == null){
			return;
		}
		//高清皮肤：只改攻击三段的帧间隔（不动其它动作），设置切换即时生效
		if (hdInteractionClock){
			//牧师皮肤：攻击动画走放慢系数（加速开启时 0.8，关闭时 0.6）；深海女仆保持 ×2.857 加速
			float boost = sheetClass == HeroClass.CLERIC ? clericAtkSlowdown() : hdAttackBoost();
			if (hdAtk1 != null) hdAtk1.delay = 1f / Math.round( 36 * boost );
			if (hdAtk2 != null) hdAtk2.delay = 1f / Math.round( 60 * boost );
			if (attack != null) attack.delay = 1f / Math.round( 36 * boost );
			if (zap != null) zap.delay = hdAtk2 == null ? attack.delay : hdAtk2.delay;
			if (hdRemote != null) hdRemote.delay = 1f / Math.round( 20 * boost );
			if (hdArrowRain != null) hdArrowRain.delay = 1f / Math.round( 20 * boost );
			return;
		}
		com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobKind kind =
				com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.currentKind( Dungeon.hero );
		if (kind != com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobKind.SNOW_MOUNTAIN_BIGFOOT
				&& kind != com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobKind.DARK_KNIGHT_ORC){
			return;
		}
		int fps = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormModels.attackFps( kind );
		if (attack != null){
			attack.delay = 1f / fps;
		}
		if (zap != null){
			zap.delay = 1f / fps;
		}
	}

	@Override
	public synchronized void onComplete( Animation anim ) {
		if (sunrise && anim == sunriseLeap) return; // only the original jump tween triggers landing
		if (sunrise && (anim == sunriseLand || anim == sunriseFists || anim == sunriseDodge)) {
			if (curAnim == anim && ch != null && ch.isAlive()) idle();
			applyPendingArmorUpdate();
			return;
		}
		// 变身已由 tryTransform 消耗回合；仅处理自身自然收尾，不抢占后续动作或重复结算。
		if (mechaTransform != null && anim == mechaTransform && curAnim == anim
				&& finished && animCallback == null && ch == Dungeon.hero && ch != null && ch.isAlive()
				&& com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm.isMecha( Dungeon.hero )){
			idle();
			return;
		}
		//高清皮肤：攻击三段链 + 各演出动画的收尾（必须在 super 之前拦截，否则回调会被第一段吃掉）
		if (hdScale > 0f){
			if (anim == hdAtk1){
				play( hdAtk2 );
				return;
			}
			if (anim == hdAtk2){
				Callback saved = hdAtkSaved;
				hdAtkSaved = null;
				animCallback = saved;
				play( attack );
				return;
			}
			if (anim == hdEat){
				//牧师图集无进食过渡行（hdEatTrans 为空）：直接回待机，避免 play(null) NPE
				if (hdEatTrans != null) {
					play( hdEatTrans );
				} else {
					idle();
					//2026-11-04 修复：进食演出没有接 onOperateComplete，英雄一直 busy，
					//吃完后要等很久才能操作。通用 operate 动画收尾同样走这里
					if (ch != null) ch.onOperateComplete();
				}
				return;
			}
			if (anim == hdEatTrans){
				idle();
				//2026-11-04 修复：同上，过渡播完才结束进食回合
				if (ch != null) ch.onOperateComplete();
				return;
			}
			if (anim == hdInteract && hdOperating){
				hdOperating = false;
				Callback cb = animCallback;
				animCallback = null;
				idle();
				if (cb != null) cb.call();
				else if (ch != null) ch.onOperateComplete();
				applyPendingArmorUpdate();
				return;
			}
			if (anim == hdRemote || anim == hdArrowRain){
				boolean hadCallback = animCallback != null;
				super.onComplete( anim );
				if (!hadCallback && curAnim == anim){
					idle();
				}
				return;
			}
			//互动（开宝箱/钥匙房）用攻击动作：收招播完按 operate 的收尾走。
			//有回调时（骷髅钥匙等神器）必须执行回调；回调里才是真正的开门/开锁/扣充能逻辑。
			if (anim == attack && hdOperating){
				hdOperating = false;
				Callback cb = animCallback;
				animCallback = null;
				idle();
				if (cb != null){
					cb.call();
				} else {
					ch.onOperateComplete();
				}
				applyPendingArmorUpdate();
				return;
			}
			//跃击落地：停在最后一帧坐姿，直到被其它动作打断
			if (anim == hdLeap && curAnim == anim){
				hdSitting = true;
				return;
			}
			if ((anim == hdDodge || anim == hdFists) && curAnim == anim){
				idle();
				return;
			}
		}
		super.onComplete( anim );
		if (vesperEat != null && anim == zap && curAnim == anim && finished && ch != null && ch.isAlive()){
			idle();
		}
		//剑仙：闪避 / 主动技 / 齐射演出都是没有收尾回调的纯表现动画，播完必须自己回待机，
		//否则定格在最后一帧。curAnim==anim 保证没有别的动画已经接管（例如回调里续播）。
		if ((anim == jxDodge || anim == jxAbility || anim == zap)
				&& curAnim == anim && sheetClass == HeroClass.JIANXIAN
				&& Dungeon.hero != null && Dungeon.hero.isAlive()) {
			idle();
		}
		//补执行挂起的换装：super 已处理完完成事件（可能回 idle / 触发 ready），
		//若此刻又有新的收尾动画在播（回调链续播），保持挂起等下一轮完成。
		applyPendingArmorUpdate();
	}

	private void applyPendingArmorUpdate(){
		if (pendingArmorUpdate && !awaitingCompletionAnim()){
			pendingArmorUpdate = false;
			updateArmor();
		}
	}

	
	public void updateArmor() {
		ribbonActive = false;
		if (sunrise) {
			sunriseAura.clear();
			hdScale = 0f;
			scale.set(1f);
			sunrise = sunriseInFlight = false;
			sunriseDodge = sunriseLeap = sunriseLand = sunriseFists = null;
		}
		oriel = skinActionClock = hdInteractionClock = false;
		littleSkull = false;

		//阴影宽度按帧宽百分比绘制（1.2x）：默认复位标准值，元素精灵 16px 帧在下方按本体折算
		shadowWidth = 1.2f;

		//换职业/变身都要重挂翅膀图层：先卸掉，下面精灵分支再按需挂上
		wingsSide = wingsFront = null;
		if (scaledBasic) {
			scaledBasic = false;
			scale.set( 1f );
		}
		jxEat = null;
		if (vesperEat != null){
			vesperEat = null;
			hdScale = 0f;
			scale.set( 1f );
		}

		//变怪物挑战：整只怪物作为英雄模型（挑战激活且已变形；置于最前——
		//本挑战下机械核心/天狗分支不会命中，但仍保持"变身优先"的显式次序）。
		com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobKind mobKind =
				com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.currentKind( Dungeon.hero );
		if (mobKind != null){
			//鼠守卫破盾状态：切换贴图下排（无盾外观，帧号 +15，同 RatGuardSprite 布局）
			int rowOff = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormTracker.shieldDown( Dungeon.hero )
					? com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormModels.shieldRowOffset( mobKind )
					: 0;
			mobShieldRow = rowOff;

			texture( com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormModels.texture( mobKind ) );

			TextureFilm mobFilm = new TextureFilm( texture,
					com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormModels.filmW( mobKind ),
					com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormModels.filmH( mobKind ) );

			idle = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormModels.heroAnim( mobKind, 0, mobFilm, rowOff );
			run = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormModels.heroAnim( mobKind, 1, mobFilm, rowOff );
			attack = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormModels.heroAnim( mobKind, 2, mobFilm, rowOff );
			zap = attack.clone();
			die = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormModels.heroAnim( mobKind, 3, mobFilm, rowOff );

			//operate/read 必须为非循环动画：动画播完触发 onComplete→ready()，
			//若克隆循环 idle 会导致 busy 永不解除（同 DM300/天狗分支教训）
			int[] mobIdle = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormModels.idleFrames( mobKind );
			int f0 = mobIdle[0] + rowOff;
			int f1 = (mobIdle.length > 1 ? mobIdle[1] : mobIdle[0]) + rowOff;
			operate = new Animation( 8, false );
			operate.frames( mobFilm, f0, f1, f0, f1 );
			read = new Animation( 20, false );
			read.frames( mobFilm, f0, f1, f1, f1, f1, f1, f0 );

			fly = idle.clone();

			//模型自身缩放（超巨型史莱姆 2x，其余 1x）
			scale.set( com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormModels.displayScale( mobKind ) );

			if (Dungeon.hero.isAlive())
				idle();
			else
				die();
			return;
		}

		//机甲驾驶员·融合机甲（2026-11-27）：玩家模型渲染为机甲贴图（sprite 类不变）。
		//帧布局（sprites/mecha.png，48×48×53 单行，用户审核确认 48 规格）：
		//  0-2 变身(单播) / 3-12 待机(循环) / 13-21 移动(循环) /
		//  22-29 弹幕施法(单播) / 30-35 攻击(单播) / 36-52 相位斩(单播)。
		//速度双档（用户口径）：默认慢速档；开启「雪原动画加速」选项后为加速档（原预览速度）。
		//相位斩额外减慢：默认 10fps / 加速档 20fps。
		if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm.isMecha( Dungeon.hero )){
			texture( com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.MECHA );

			// 新建精灵（如跨层、读档）没有先经过机关师基础分支，必须显式保持同一缩放。
			scale.set( ENGINEER_SCALE );
			TextureFilm mechaFilm = new TextureFilm( texture, 48, 48 );
			boolean fast = SPDSettings.snowfieldAnimSpeed();

			idle = new Animation( fast ? 10 : 7, true );
			idle.frames( mechaFilm, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12 );

			run = new Animation( fast ? 12 : 8, true );
			run.frames( mechaFilm, 13, 14, 15, 16, 17, 18, 19, 20, 21 );

			//普攻 6 帧（040~045，含收招停帧 044/045）
			attack = new Animation( fast ? 15 : 10, false );
			attack.frames( mechaFilm, 30, 31, 32, 33, 34, 35 );
			mechaAttackBase = attack;

			//相位斩 17 帧（攻击发起时带 PhaseSlashCharged → attack() 覆写自动切换）
			mechaPhaseSlash = new Animation( fast ? 20 : 10, false );
			mechaPhaseSlash.frames( mechaFilm,
					36, 37, 38, 39, 40, 41, 42, 43, 44, 45, 46, 47, 48, 49, 50, 51, 52 );

			//相位斩独立演出对象（2026-11-27 兜底动画用）：与 mechaPhaseSlash 帧相同但
			//是不同实例——CharSprite.onComplete 只对 attack/operate 字段触发
			//onAttackComplete/onOperateComplete，独立对象演出完不会二次触发结算
			mechaPhaseSlashCosmetic = new Animation( fast ? 20 : 10, false );
			mechaPhaseSlashCosmetic.frames( mechaFilm,
					36, 37, 38, 39, 40, 41, 42, 43, 44, 45, 46, 47, 48, 49, 50, 51, 52 );

			//变身 3 帧（单播，beginMorph 的一次性 operate 消费）
			mechaTransform = new Animation( fast ? 6 : 4, false );
			mechaTransform.frames( mechaFilm, 0, 1, 2 );
			mechaFold = new Animation( 7, false );
			mechaFold.frames( mechaFilm, 1, 0 );
			mechaOperateBase = new Animation( fast ? 7 : 5, false );
			mechaOperateBase.frames( mechaFilm, 3, 4, 3, 4 );
			operate = mechaOperateBase;

			zap = new Animation( fast ? 12 : 8, false );
			zap.frames( mechaFilm, 22, 23, 24, 25, 26, 27, 28, 29 );

			//死亡兜底：复用攻击收招帧（机甲无专属死亡帧）
			die = new Animation( 10, false );
			die.frames( mechaFilm, 30, 31, 32, 33, 34, 35 );

			//operate/read 必须为非循环动画：动画播完触发 onComplete→onOperateComplete→ready()，
			//若克隆循环 idle 会导致 busy 永不解除（同 DM300/天狗分支教训）
			read = new Animation( fast ? 10 : 7, false );
			read.frames( mechaFilm, 3, 4, 4, 4, 4, 4, 3 );

			fly = idle.clone();

			if (Dungeon.hero.isAlive())
				idle();
			else
				die();
			return;
		}

		//变身为终结者机器人（终结者机械核心）：玩家模型渲染为 RZB-YQ60 终结机器人贴图（sprite 类不变）
		//帧布局（sprites/rzb.png，32×32×16）：0-3 待机 / 4-7 移动 / 8-9 钻击 / 10-11 施电 / 12-15 死亡
		if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm.isTerminator( Dungeon.hero )){
			texture( com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.RZB );

			TextureFilm termFilm = new TextureFilm( texture, 32, 32 );

			idle = new Animation( 10, true );
			idle.frames( termFilm, 0, 1, 2, 3 );

			run = new Animation( 12, true );
			run.frames( termFilm, 4, 5, 6, 7 );

			attack = new Animation( 15, false );
			attack.frames( termFilm, 8, 9, 9 );

			zap = new Animation( 12, false );
			zap.frames( termFilm, 10, 11, 11 );

			die = new Animation( 12, false );
			die.frames( termFilm, 12, 13, 14, 15 );

			//operate/read 必须为非循环动画：动画播完触发 onComplete→onOperateComplete→ready()，
			//若克隆循环 idle 会导致 busy 永不解除（同 DM300/天狗分支教训）
			operate = new Animation( 10, false );
			operate.frames( termFilm, 0, 1, 0, 1 );

			read = new Animation( 20, false );
			read.frames( termFilm, 0, 1, 1, 1, 1, 1, 0 );

			fly = idle.clone();

			if (Dungeon.hero.isAlive())
				idle();
			else
				die();
			return;
		}

		//变身为宝库守卫机器人（机械核心）：玩家模型渲染为 DM-300 机器人贴图（sprite 类不变）
		if (Dungeon.hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm.class ) != null){
			texture( com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.DM300 );

			TextureFilm botFilm = new TextureFilm( texture, 25, 22 );

			idle = new Animation( 10, true );
			idle.frames( botFilm, 0, 1 );

			run = new Animation( 10, true );
			run.frames( botFilm, 0, 2 );

			attack = new Animation( 15, false );
			attack.frames( botFilm, 3, 4, 5 );

			zap = new Animation( 15, false );
			zap.frames( botFilm, 6, 7, 7, 6 );

			die = new Animation( 20, false );
			die.frames( botFilm, 0, 10, 0, 10, 0, 10, 0, 10 );

			//operate/read 必须为非循环动画：动画播完触发 onComplete→onOperateComplete→ready()，
			//若克隆循环 idle 会导致 busy 永不解除（变身模型后无法进行任何交互）
			operate = new Animation( 8, false );
			operate.frames( botFilm, 0, 1, 0, 1 );

			read = new Animation( 20, false );
			read.frames( botFilm, 0, 1, 1, 1, 1, 1, 0 );

			fly = idle.clone();

			if (Dungeon.hero.isAlive())
				idle();
			else
				die();
			return;
		}

		//天狗专精：狂热信徒角色模型/序列帧完全变成天狗BOSS
		if (Dungeon.hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.ZEALOT
				&& Dungeon.hero.subClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.TENGU){
			texture( com.shatteredpixel.shatteredpixeldungeon.Assets.Sprites.TENGU );

			TextureFilm tenguFilm = new TextureFilm( texture, 14, 16 );

			idle = new Animation( 2, true );
			idle.frames( tenguFilm, 0, 0, 0, 1 );

			run = new Animation( 15, false );
			run.frames( tenguFilm, 2, 3, 4, 5, 0 );

			attack = new Animation( 15, false );
			attack.frames( tenguFilm, 6, 7, 7, 0 );

			zap = attack.clone();

			die = new Animation( 8, false );
			die.frames( tenguFilm, 8, 9, 10, 10, 10, 10, 10, 10 );

			//operate/read 必须为非循环动画：动画播完触发 onComplete→onOperateComplete()→ready()，
			//若克隆循环的 idle 会导致 busy 永不解除（变身天狗后无法进行任何交互）
			operate = new Animation( 8, false );
			operate.frames( tenguFilm, 0, 1, 0, 1 );

			read = new Animation( 20, false );
			read.frames( tenguFilm, 0, 1, 1, 1, 1, 1, 1, 1, 1, 0 );

			fly = idle.clone();

			if (Dungeon.hero.isAlive())
				idle();
			else
				die();
			return;
		}

		//骑士：直接使用 Tiny Fantasy 源图帧（38x32 帧位）
		if (sheetClass == HeroClass.KNIGHT) {
			String sheet = knightSheetFor(Dungeon.hero);
			texture( sheet );
			currentKnightSheet = sheet;
			oriel = KnightOrielFx.enabled(this);
			skinActionClock = HeroSkin.equippedFor( sheetClass ) != null;
			TextureFilm film = knightFrames(sheet);
			shadowWidth = 0.6f;

			idle = new Animation( 1, true );
			idle.frames( film, 0, 1, 2, 3 );

			run = new Animation( RUN_FRAMERATE, true );
			run.frames( film, 4, 5, 6, 7, 8, 9, 10, 11 );

			//死亡：第9排（25~28）。第8排 HURT 只用于受击，不能混进死亡。
			die = new Animation( 20, false );
			die.frames( film, 25, 26, 27, 28 );

			//攻击：第5排 ATTACK 2（15~20，6 帧）。用户明确指定普通攻击为第五排。
			attack = new Animation( 15, false );
			attack.frames( film, 15, 16, 17, 18, 19, 20 );

			//横斩：第4排 ATTACK 1（索引 39~45，新图取持盾攻击 6 帧）。帧表仍登记 7 槽
			//（39~45）保持既有帧号不变，动画只用 39~44。
			attackSlash = new Animation( 18, false );
			attackSlash.frames( film, 39, 40, 41, 42, 43, 44 );

			//冲锋：第10排（索引 46~55，10 帧循环）。startChargeRun 冲刺演出期间播放
			knightCharge = new Animation( RUN_FRAMERATE, true );
			knightCharge.frames( film, 46, 47, 48, 49, 50, 51, 52, 53, 54, 55 );

			zap = attack.clone();

			//互动：第3排 JUMP 的 3 帧（12~14），现已替换为源图翻滚帧，滚动循环
			operate = new Animation( 8, false );
			operate.frames( film, 12, 13, 14, 13 );

			fly = new Animation( 1, true );
			fly.frames( film, 0 );

			read = new Animation( 20, false );
			read.frames( film, 0, 1, 1, 1, 0 );

			//格挡：第6排 SHIELD UP（29~33）。新图取源排4激活盾牌 4 帧（29~32），
			//第 5 槽（33）为末帧重复占位；持盾定格用最后一帧 32。
			blockUp = new Animation( 14, false );
			blockUp.frames( film, 29, 30, 31, 32 );
			block = new Animation( 1, true );
			block.frames( film, 32 );
			//格挡受击：第7排第 1~3 帧（第3帧=盾牌受击闪光，后续帧是放下盾牌，不播放）
			blockHit = new Animation( 14, false );
			blockHit.frames( film, 34, 35, 36 );

			if (Dungeon.hero.isAlive())
				idle();
			else
				die();
			return;
		}

		//机关师：38x32 专属图集（39 帧基础动作 + 8 帧电流使用动画，帧 39~46）
		if (sheetClass == HeroClass.ENGINEER) {
			skinActionClock = true;
			texture( Assets.Sprites.ENGINEER );
			TextureFilm film = engineerFrames( Assets.Sprites.ENGINEER );
			shadowWidth = 0.6f;

			idle = new Animation( 1, true );
			idle.frames( film, 0, 1, 2, 3 );

			run = new Animation( RUN_FRAMERATE, true );
			run.frames( film, 4, 5, 6, 7, 8, 9, 10, 11 );

			attack = new Animation( 15, false );
			attack.frames( film, 15, 16, 17, 18, 19, 20 );
			zap = attack.clone();
			attackSlash = attack.clone();

			die = new Animation( 20, false );
			die.frames( film, 25, 26, 27, 28 );

			//进食/使用卷轴：电流自上而下 8 帧
			operate = new Animation( 10, false );
			operate.frames( film, 39, 40, 41, 42, 43, 44, 45, 46 );
			read = new Animation( 10, false );
			read.frames( film, 39, 40, 41, 42, 43, 44, 45, 46 );

			fly = idle.clone();
			blockUp = idle.clone();
			block = idle.clone();
			blockHit = idle.clone();

			scale.set( ENGINEER_SCALE );

			if (Dungeon.hero.isAlive())
				idle();
			else
				die();
			return;
		}

		//剑仙：60x60 帧 x 37 帧专属图集（2026-10-25 用户重绘素材）；scale 0.45 缩放到约 27px 显示
		if (sheetClass == HeroClass.JIANXIAN) {
			// 从别的高清模型伪装回来时，不能沿用它的攻击链和互动/进食状态。
			hdScale = 0f;
			hdRemote = hdArrowRain = hdInteract = null;
			if (HeroSkin.isJianXianLegend( Dungeon.hero )) {
				skinActionClock = true;
				HeroSkin skin = HeroSkin.get( HeroSkin.JIANXIAN_LEGEND );
				texture( skin.sheet );
				shadowWidth = 0.9f;
				scale.set( skin.scale );

				// 近战和御剑均为空手手势。独立 zap 不进入 onAttackComplete。
				idle = jianXianAction( skin, 0, 8, 6, true );
				run = jianXianAction( skin, 1, 8, RUN_FRAMERATE, true );
				attack = jianXianAction( skin, 2, 8, 24, false );
				zap = jianXianAction( skin, 3, 8, 24, false );
				operate = jianXianAction( skin, 4, 6, 12, false );
				jxEat = jianXianAction( skin, 5, 10, 16, false );
				jxAbility = jianXianAction( skin, 6, 8, 24, false );
				jxDodge = jianXianAction( skin, 7, 4, 15, false );
				die = jianXianAction( skin, 8, 5, 20, false );
				fly = jianXianAction( skin, 9, 4, 8, true );
				read = jianXianAction( skin, 10, 4, 12, false );
				if (Dungeon.hero.isAlive()) idle();
				else die();
				return;
			}
			texture( Assets.Sprites.JIANXIAN );
			TextureFilm film = jianxianFrames();
			shadowWidth = 0.9f;

			//0-4 待机（来回播放一次 = 呼吸循环）
			idle = new Animation( 1, true );
			idle.frames( film, 0, 1, 2, 3, 4, 3, 2, 1 );

			//5-11 跑动
			run = new Animation( RUN_FRAMERATE, true );
			run.frames( film, 5, 6, 7, 8, 9, 10, 11 );

			//12-17 攻击（挥剑 6 帧，18fps ≈ 0.33s；收尾回调仍在整段播完后触发）
			attack = new Animation( 18, false );
			attack.frames( film, 12, 13, 14, 15, 16, 17 );
			//法术/齐射演出用同一套帧，但必须是独立对象：onComplete 靠 anim==zap 区分
			//「纯演出攻击」与真攻击（真攻击要触发 onAttackComplete，演出不能）
			zap = new Animation( 18, false );
			zap.frames( film, 12, 13, 14, 15, 16, 17 );

			//18-21 闪避（被攻击未命中时播放，4 帧 15fps≈0.27s，对齐父类 0.3s 闪避补间）
			jxDodge = new Animation( 15, false );
			jxDodge.frames( film, 18, 19, 20, 21 );

			//22-26 主动技演出（踏空斩：播完再触发位移与伤害，5 帧 15fps≈0.33s）
			jxAbility = new Animation( 15, false );
			jxAbility.frames( film, 22, 23, 24, 25, 26 );

			//27-31 死亡（去饱和渐隐，素材无倒地帧，程序化生成）
			die = new Animation( 20, false );
			die.frames( film, 27, 28, 29, 30, 31 );

			//32,33 互动
			operate = new Animation( 8, false );
			operate.frames( film, 32, 33, 32, 33 );

			//34 漂浮（骑剑飞行时使用）
			fly = new Animation( 1, true );
			fly.frames( film, 34 );

			//35,36 读卷轴
			read = new Animation( 20, false );
			read.frames( film, 35, 36, 36, 36, 36, 36, 35 );

			scale.set( JIANXIAN_SCALE );

			if (Dungeon.hero.isAlive())
				idle();
			else
				die();
			return;
		}

		// Only the dedicated little skull skin uses the padded 128x64 actor canvas.
		HeroSkin hdSkin = HeroSkin.equippedFor( sheetClass );
		if (LittleSkullSkin.is(hdSkin)) {
			littleSkull = true;
			skinActionClock = true;
			scaledBasic = true;
			hdScale = 0f;
			texture(LittleSkullSkin.COMBAT);
			scale.set(LittleSkullSkin.SCALE);
			shadowWidth = 0.28f;
			TextureFilm little = new TextureFilm(texture, LittleSkullSkin.COMBAT_W, LittleSkullSkin.COMBAT_H);
			idle = new Animation(1, true);
			idle.frames(little, 0,0,0,1,0,0,1,1);
			run = new Animation(LittleSkullSkin.RUN_FPS, true);
			run.frames(little, 2,3,4,5,6,7);
			die = new Animation(20, false);
			die.frames(little,8,9,10,11,12,11);
			attack = new Animation(15, false);
			attack.frames(little,LittleSkullSkin.frames(21,13));
			zap = new Animation(15, false);
			zap.frames(little,LittleSkullSkin.frames(34,14));
			operate = new Animation(8, false);
			operate.frames(little,16,17,16,17);
			fly = new Animation(1, true);
			fly.frames(little,18);
			read = new Animation(20, false);
			read.frames(little,19,20,20,20,20,20,20,20,20,19);
			if (Dungeon.hero.isAlive()) idle(); else die();
			return;
		}
		//高清皮肤（60x60 图集，行×列排布）：整套动画自建，不走 12x15 帧表
		if (hdSkin != null && hdSkin.isHd()) {
			skinActionClock = HeroSkin.usesElfEpicLayout(hdSkin) || HeroSkin.MAGE_VESPER.equals(hdSkin.id);
			hdInteractionClock = !skinActionClock;
			texture( hdSkin.sheet );
			TextureFilm film = hdFilm( hdSkin.sheet, hdSkin.frameSize );
			hdScale = hdSkin.scale;
			hdRemote = hdArrowRain = hdInteract = null;
			shadowWidth = 0.9f;
			//每行帧位随皮肤而异（深海女仆 26 列 / 牧师 24 列），帧号计算一律用 cols
			int cols = hdSkin.cols > 0 ? hdSkin.cols : HD_COLS;

			if (HeroSkin.STRONGMAN_SUNRISE.equals(hdSkin.id)) {
				sunrise = skinActionClock = true;
				hdInteractionClock = false;
				idle = rowAction(hdSkin, 0, 12, 8, true);
				run = rowAction(hdSkin, 1, 6, RUN_FRAMERATE, true);
				attack = rowAction(hdSkin, 2, 8, 30, false);
				operate = rowAction(hdSkin, 3, 8, 16, false);
				vesperEat = rowAction(hdSkin, 4, 10, 20, false);
				zap = rowAction(hdSkin, 5, 8, 30, false);
				read = rowAction(hdSkin, 6, 10, 20, false);
				fly = rowAction(hdSkin, 7, 8, 8, true);
				sunriseDodge = rowAction(hdSkin, 8, 4, 15, false);
				die = rowAction(hdSkin, 9, 6, 20, false);
				hdEndure = rowAction(hdSkin, 10, 6, 10, true);
				sunriseLeap = rowAction(hdSkin, 12, 8, 24, false);
				sunriseLand = new Animation(20, false);
				sunriseLand.frames(film, hdRange(12, 8, 10, cols));
				sunriseFists = rowAction(hdSkin, 13, 16, 16, false);
				hdHungryIdle = rowAction(hdSkin, 14, 8, 8, true);
				hdAtk1 = hdAtk2 = hdEat = hdEatTrans = hdDodge = hdLeap = hdFists = null;
				hdAtkSaved = null;
				hdOperating = hdSitting = paused = false;
				hdStopTimer = 0f;
				scale.set(hdScale);
				if (Dungeon.hero.isAlive()) idle(); else die();
				return;
			}

			if (HeroSkin.usesElfEpicLayout( hdSkin )){
				ribbonActive = HeroSkin.CLERIC_RIBBON.equals(hdSkin.id);
				idle = rowAction( hdSkin, 0, 12, 6, true );
				run = rowAction( hdSkin, 1, 6, 20, true );
				attack = rowAction( hdSkin, 2, 4, 15, false );
				operate = rowAction( hdSkin, 3, 4, 8, false );
				vesperEat = rowAction( hdSkin, 4, 8, 16, false );
				zap = rowAction( hdSkin, 5, 4, 15, false );
				read = rowAction( hdSkin, 6, 8, 16, false );
				fly = rowAction( hdSkin, 7, 8, 8, true );
				die = rowAction( hdSkin, 8, 6, 20, false );
				hdAtk1 = hdAtk2 = hdHungryIdle = hdEat = hdEatTrans = hdDodge = hdEndure = hdLeap = hdFists = null;
				hdAtkSaved = null;
				hdOperating = hdSitting = false;
				hdStopTimer = 0f;
				paused = false;
				scale.set( hdScale );
				if (Dungeon.hero.isAlive()) idle(); else die();
				return;
			}

			if (HeroSkin.MAGE_VESPER.equals( hdSkin.id )){
				// Vesper-R3：十行按实帧读取；第 9 行留给结局。单段攻击保留原版回调。
				idle = rowAction( hdSkin, 0, 16, 8, true );
				run = rowAction( hdSkin, 1, 6, 20, true );
				attack = rowAction( hdSkin, 2, 8, 30, false );
				operate = rowAction( hdSkin, 3, 8, 16, false );
				vesperEat = rowAction( hdSkin, 4, 10, 20, false );
				zap = rowAction( hdSkin, 5, 8, 30, false );
				read = rowAction( hdSkin, 6, 10, 20, false );
				fly = rowAction( hdSkin, 7, 12, 8, true );
				die = rowAction( hdSkin, 8, 6, 20, false );
				hdAtk1 = hdAtk2 = hdHungryIdle = hdEat = hdEatTrans = hdDodge = hdEndure = hdLeap = hdFists = null;
				hdAtkSaved = null;
				hdOperating = hdSitting = false;
				hdStopTimer = 0f;
				paused = false;
				scale.set( hdScale );
				if (Dungeon.hero.isAlive()) idle(); else die();
				return;
			}

			if (hdSkin.heroClass == HeroClass.HUNTRESS) {
				//女猎手传说皮肤：待机8、行走14、近战6/6/3、远程20、互动5、进食24、箭雨30、死亡4
				final int R_IDLE = 0, R_WALK = 1, R_ATK1 = 2, R_ATK2 = 3, R_ATK3 = 4,
						R_REMOTE = 5, R_INTERACT = 6, R_EAT = 7, R_ARROW_RAIN = 8, R_DIE = 9;
				idle = new Animation( 6, true );
				idle.frames( film, hdPingPong( R_IDLE, 8, cols ) );
				run = new Animation( RUN_FRAMERATE, true );
				run.frames( film, hdRange( R_WALK, 0, 13, cols ) );
				float atkBoost = hdAttackBoost();
				hdAtk1 = new Animation( Math.round( 36 * atkBoost ), false );
				hdAtk1.frames( film, hdRange( R_ATK1, 0, 5, cols ) );
				hdAtk2 = new Animation( Math.round( 60 * atkBoost ), false );
				hdAtk2.frames( film, hdRange( R_ATK2, 0, 5, cols ) );
				attack = new Animation( Math.round( 36 * atkBoost ), false );
				attack.frames( film, hdRange( R_ATK3, 0, 2, cols ) );
				//灵能弓远程攻击动画和箭雨技能分别使用独立动画对象，避免 onComplete 误判。
				hdRemote = new Animation( Math.round( 20 * atkBoost ), false );
				hdRemote.frames( film, hdRange( R_REMOTE, 0, 19, cols ) );
				zap = hdRemote;
				hdInteract = new Animation( 8, false );
				hdInteract.frames( film, hdRange( R_INTERACT, 0, 4, cols ) );
				hdArrowRain = new Animation( Math.round( 20 * atkBoost ), false );
				hdArrowRain.frames( film, hdRange( R_ARROW_RAIN, 0, 29, cols ) );
				hdEat = new Animation( 18, false );
				hdEat.frames( film, hdRange( R_EAT, 0, 23, cols ) );
				die = new Animation( 18, false );
				die.frames( film, hdRange( R_DIE, 0, 3, cols ) );
				operate = new Animation( 8, false );
				operate.frames( film, R_IDLE * cols, R_IDLE * cols + 1, R_IDLE * cols,
						R_IDLE * cols + 1 );
				read = new Animation( 20, false );
				read.frames( film, R_IDLE * cols, R_IDLE * cols, R_IDLE * cols, R_IDLE * cols );
				fly = idle.clone();
				hdHungryIdle = hdEatTrans = hdDodge = hdEndure = hdLeap = hdFists = null;
				hdAtkSaved = null;
				hdOperating = false;
				scale.set( hdScale );
				if (Dungeon.hero.isAlive()) idle(); else die();
				return;
			}

			if (hdSkin.heroClass == HeroClass.CLERIC) {
				//牧师「菲比丘比」：24 列 × 7 行（1440x420）
				//行序：0 待机10 / 1 攻击10 / 2 互动6 / 3 胜利2 / 4 进食7 / 5 行走24 / 6 死亡4
				final int R_IDLE = 0, R_ATTACK = 1, R_INTERACT = 2, R_EAT = 4, R_WALK = 5, R_DIE = 6;

				//0-9 待机（来回播放 = 呼吸循环）
				idle = new Animation( 6, true );
				idle.frames( film, hdPingPong( R_IDLE, 10, cols ) );

				//行走 24 帧循环
				run = new Animation( RUN_FRAMERATE, true );
				run.frames( film, hdRange( R_WALK, 0, 23, cols ) );

				//攻击 10 帧分三段：起手 4 帧 / 连击 3 帧 / 收招 3 帧
				//整体放慢（用户口径 2026-11-02）：不开加速 0.6 倍速（22/36/22 fps）、开加速 0.8 倍速（29/48/29 fps）
				//三段复用与深海女仆同一套回调链（hdAtk1→hdAtk2→attack），设置切换经 refreshMobAttackAnimSpeed 即时生效
				float atkBoost = clericAtkSlowdown();
				hdAtk1 = new Animation( Math.round( 36 * atkBoost ), false );
				hdAtk1.frames( film, hdRange( R_ATTACK, 0, 3, cols ) );
				hdAtk2 = new Animation( Math.round( 60 * atkBoost ), false );
				hdAtk2.frames( film, hdRange( R_ATTACK, 4, 6, cols ) );
				attack = new Animation( Math.round( 36 * atkBoost ), false );
				attack.frames( film, hdRange( R_ATTACK, 7, 9, cols ) );
				zap = hdAtk2.clone();

				//进食 7 帧 8fps ≈ 0.875s（图集无过渡行，播完直接回待机）
				hdEat = new Animation( 8, false );
				hdEat.frames( film, hdRange( R_EAT, 0, 6, cols ) );
				//牧师图集没有饥饿待机/进食过渡/闪避/忍耐/跃击/千拳万语行：显式置空，
				//相关分支全部判空回落（onComplete/ idle/ playHdLeap 等处均已判空）
				hdHungryIdle = hdEatTrans = hdDodge = hdEndure = hdLeap = hdFists = null;

				//死亡 4 帧
				die = new Animation( 18, false );
				die.frames( film, hdRange( R_DIE, 0, 3, cols ) );

				//互动：专属互动行 6 帧 8fps 非循环。开宝箱/钥匙房也走通用 operate 播这行
				//（operate() 里按 hdHasInteractRow() 跳过攻击三段拦截），播完照常触发 onOperateComplete
				operate = new Animation( 8, false );
				operate.frames( film, hdRange( R_INTERACT, 0, 5, cols ) );
				//读卷轴：同互动行，放慢到 10fps
				read = new Animation( 10, false );
				read.frames( film, hdRange( R_INTERACT, 0, 5, cols ) );

				fly = idle.clone();
				scale.set( hdScale );
				hdAtkSaved = null;
				hdOperating = false;

				if (Dungeon.hero.isAlive())
					idle();
				else
					die();
				return;
			}

			//大力士「深海女仆」：26 列 × 11 行
			//0-9 待机（来回播放 = 呼吸循环）
			Object[] idleFrames = hdPingPong( ROW_IDLE, 10, cols );
			idle = new Animation( 6, true );
			idle.frames( film, idleFrames );

			//饥饿待机（饥饿值扣完）：15 帧慢循环
			hdHungryIdle = new Animation( 11, true );
			hdHungryIdle.frames( film, hdRange( ROW_HUNGRY, 0, 14, cols ) );

			//行走 12 帧
			run = new Animation( RUN_FRAMERATE, true );
			run.frames( film, hdRange( ROW_WALK, 0, 11, cols ) );

			//攻击 24 帧分三段：起手 9 帧 36fps / 连击 10 帧 60fps / 收招 5 帧 36fps
			//（用户口径 2026-11-01：基础帧速度再提高 20%）
			//设置里的「动画加速」开启时，整段时长缩短 65%（帧率再 ×2.857）
			float atkBoost = hdAttackBoost();
			hdAtk1 = new Animation( Math.round( 36 * atkBoost ), false );
			hdAtk1.frames( film, hdRange( ROW_ATTACK, 0, 8, cols ) );
			hdAtk2 = new Animation( Math.round( 60 * atkBoost ), false );
			hdAtk2.frames( film, hdRange( ROW_ATTACK, 9, 18, cols ) );
			attack = new Animation( Math.round( 36 * atkBoost ), false );
			attack.frames( film, hdRange( ROW_ATTACK, 19, 23, cols ) );
			zap = hdAtk2.clone();

			//进食 26 帧（食物使用时播），随后接 3 帧过渡（25fps ≈ 1.05s，贴合一个进食回合）
			hdEat = new Animation( 25, false );
			hdEat.frames( film, hdRange( ROW_EAT, 0, 25, cols ) );
			hdEatTrans = new Animation( 20, false );
			hdEatTrans.frames( film, hdRange( ROW_EAT_TRANS, 0, 2, cols ) );

			//闪避 5 帧
			hdDodge = new Animation( 15, false );
			hdDodge.frames( film, hdRange( ROW_DODGE, 0, 4, cols ) );

			//忍耐（HunkerDownBuff 持续期间）：3 帧慢循环
			hdEndure = new Animation( 10, true );
			hdEndure.frames( film, hdRange( ROW_ENDURE, 0, 2, cols ) );

			//跃击 11 帧，末帧停 0.2s（重复末帧 4 次，14fps ≈ 0.21s）
			hdLeap = new Animation( 14, false );
			int leapBase = ROW_LEAP * cols;
			hdLeap.frames( film, leapBase, leapBase + 1, leapBase + 2, leapBase + 3, leapBase + 4,
					leapBase + 5, leapBase + 6, leapBase + 7, leapBase + 8, leapBase + 9, leapBase + 10,
					leapBase + 10, leapBase + 10, leapBase + 10, leapBase + 10 );

			//千拳万语 9 帧
			hdFists = new Animation( 15, false );
			hdFists.frames( film, hdRange( ROW_FISTS, 0, 8, cols ) );

			//死亡 4 帧（图集末行，程序化去饱和渐隐）
			die = new Animation( 18, false );
			die.frames( film, hdRange( ROW_DIE, 0, 3, cols ) );

			//互动 / 读卷轴：沿用待机帧，必须非循环（播完要回 ready）
			operate = new Animation( 8, false );
			operate.frames( film, ROW_IDLE*cols, ROW_IDLE*cols+1, ROW_IDLE*cols, ROW_IDLE*cols+1 );
			read = new Animation( 20, false );
			read.frames( film, ROW_IDLE*cols, ROW_IDLE*cols+1, ROW_IDLE*cols+1,
					ROW_IDLE*cols+1, ROW_IDLE*cols+1, ROW_IDLE*cols+1, ROW_IDLE*cols );

			fly = idle.clone();
			scale.set( hdScale );
			hdAtkSaved = null;

			if (Dungeon.hero.isAlive())
				idle();
			else
				die();
			return;
		}
		//非高清皮肤：清空高清状态，回落默认规格
		hdScale = 0f;
		hdHungryIdle = hdEat = hdEatTrans = hdDodge = hdEndure = hdLeap = hdFists = null;
		hdRemote = hdArrowRain = hdInteract = null;
		hdAtk1 = hdAtk2 = null;
		hdAtkSaved = null;

		//元素精灵：帧宽 16px（本体 12px 居中），使用专属帧表；动画帧序与默认完全一致。
		//翅膀已从图集里全部拆出，改由 wings 图层在本体背后扇动（见 draw()）。
		TextureFilm film;
		if (hdSkin != null && hdSkin.basicCell > 0) {
			// A 28px cell projects to 16 world units. CharSprite centres by the scaled width/height.
			texture( hdSkin.sheet );
			film = tierFilm( hdSkin.sheet, Dungeon.hero.tier(), hdSkin.basicCell, hdSkin.basicCell );
			scaledBasic = true;
			skinActionClock = true;
			scale.set( hdSkin.scale );
			shadowWidth = 0.9f;
			if (sheetClass == HeroClass.ELEMENTAL_ELF) {
				wingsSide = ElfWings.basicSide();
				wingsFront = ElfWings.basicFront();
			}
		} else if (sheetClass == HeroClass.ELEMENTAL_ELF) {
			texture( Assets.Sprites.ELEMENTAL_ELF );
			film = tierFilm( Assets.Sprites.ELEMENTAL_ELF, Dungeon.hero.tier(), ELF_FRAME_WIDTH, FRAME_HEIGHT );
			//16px 帧下 1.2x=19.2px 会比本体大一圈，按本体 12px 折算：16*0.9=14.4 与其他职业一致
			shadowWidth = 0.9f;
			wingsSide = ElfWings.side();
			wingsFront = ElfWings.front();
		} else {
			//人物皮肤：该职业已装备皮肤时替换贴图；帧位同规格（12x15 帧、7 个 tier 行），
			//但图集画布尺寸不同（皮肤 252×105 vs 原版 256×128），必须按皮肤自身尺寸建帧表。
			//tierFilm 按整数像素建表：旧浮点截断路径在皮肤第 3/4/6 行产出空帧表 → 装备 3/4/6 阶护甲必崩
			skinActionClock = hdSkin != null;
			String heroSheet = hdSkin != null ? hdSkin.sheet : sheetClass.spritesheet();
			texture( heroSheet );
			film = tierFilm( heroSheet, Dungeon.hero.tier(), FRAME_WIDTH, FRAME_HEIGHT );
		}
		
		idle = new Animation( 1, true );
		idle.frames( film, 0, 0, 0, 1, 0, 0, 1, 1 );
		
		run = new Animation( RUN_FRAMERATE, true );
		run.frames( film, 2, 3, 4, 5, 6, 7 );
		
		die = new Animation( 20, false );
		die.frames( film, 8, 9, 10, 11, 12, 11 );
		
		attack = new Animation( 15, false );
		attack.frames( film, 13, 14, 15, 0 );
		
		zap = attack.clone();
		
		operate = new Animation( 8, false );
		operate.frames( film, 16, 17, 16, 17 );
		
		fly = new Animation( 1, true );
		fly.frames( film, 18 );

		read = new Animation( 20, false );
		read.frames( film, 19, 20, 20, 20, 20, 20, 20, 20, 20, 19 );
		
		if (Dungeon.hero.isAlive())
			idle();
		else
			die();
	}

	private boolean ribbonActive;
	private RibbonClericFx ribbonFx;

	@Override
	public void destroy() {
		if (ribbonFx != null) {
			ribbonFx.destroy();
			ribbonFx = null;
		}
		sunriseAura.clear();
		if (vesperCast != null) {
			vesperCast.destroy();
			vesperCast = null;
		}
		super.destroy();
	}

	@Override
	public void draw() {
		//元素精灵：翅膀图层在本体之前画，所以落在本体背后。
		//侧身用「远翅+近翅」叠着；互动 16/17、漂浮 18 面朝屏幕，改用左右各一片那套。
		ElfWings wings = (curAnim == operate || curAnim == fly) ? wingsFront : wingsSide;
		if (wings != null && wings.follow( this )) {
			wings.draw();
		}
		//强化石·牧师方向B【暗影法球】：影球同样画在本体之前（悬浮于身后/四周）
		if (shadowOrbs.follow( this )) {
			shadowOrbs.draw();
		}
		//剑仙：主剑悬浮（子挂载，不受 60x60 帧位限制）。
		//2026-10-25 用户反馈「被本体遮挡不可见」：统一改到本体之后绘制，
		//保证悬浮剑始终可见；剑阵格挡时依旧盖在身体上。
		boolean ascending = jxEat != null && sheetClass == HeroClass.JIANXIAN
				&& com.shatteredpixel.shatteredpixeldungeon.effects.JianXianLegendFx.controlling( this );
		boolean jxSwordVisible = !ascending && sheetClass == HeroClass.JIANXIAN && jianXianSword.follow( this );
		//达克摩斯之剑：头顶悬剑（剑尖垂直朝下），画在本体之后保证可见
		boolean damoclesVisible = damoclesSword.follow( this );
		//死亡倒计时：头顶时钟（走针同步倒计时，归零播放触发动画），画在本体之后保证可见
		boolean deathClockVisible = deathClock.follow( this );
		if (!ascending) super.draw();
		if (ribbonActive && ch == Dungeon.hero && RibbonClericFx.enabled(Dungeon.hero)) {
			if (ribbonFx == null) ribbonFx = new RibbonClericFx();
			ribbonFx.draw(Dungeon.hero);
		}
		// 仅复用审定普施法帧的光点，不派发技能、弹道或额外结算。
		if (sheetClass == HeroClass.MAGE && vesperEat != null && curAnim == zap && !finished && visible && ch != null && ch.isAlive()){
			// 在渲染线程按需创建；换甲复用，不在逻辑线程释放 GL 缓冲。
			if (vesperCast == null) vesperCast = new Image( "sprites/skins/mage_vesper/cast.png" );
			vesperCast.camera = camera();
			vesperCast.flipHorizontal = flipHorizontal;
			vesperCast.frame( curFrame * 60, 0, 60, 60 );
			vesperCast.scale.set( scale );
			vesperCast.x = x + (flipHorizontal ? -30f : 30f) * scale.x;
			vesperCast.y = y;
			vesperCast.alpha( alpha() );
			vesperCast.draw();
		}
		if (jxSwordVisible) {
			jianXianSword.draw();
		}
		if (damoclesVisible) {
			damoclesSword.draw();
		}
		if (deathClockVisible) {
			deathClock.draw();
		}
	}

	@Override
	public void place( int p ) {
		super.place( p );
		//惊天大变（观察者防守）：玩家拖开镜头后别再把他拽回来（freeCamera() 非该模式恒 false）
		if (Game.scene() instanceof GameScene
				&& !com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.freeCamera()) {
			Camera.main.panFollow(this, 5f);
		}
	}

	@Override
	public void move( int from, int to ) {
		hdSitting = false;
		hdStopTimer = 0f;
		paused = false;
		hdOperating = false;
		super.move( from, to );
		if (ch != null && ch.flying) {
			play( fly );
		}
		if (!com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.freeCamera()) {
			Camera.main.panFollow(this, 20f);
		}
	}

	@Override
	public void idle() {
		if (sunrise) {
			if (sunriseInFlight || ((curAnim == sunriseFists || curAnim == sunriseLand) && !finished)) return;
			// Always let CharSprite drain interrupted attack/operate callbacks first.
			super.idle();
			if (ch != null && ch.isAlive() && curAnim == idle) play(sunriseIdle());
			return;
		}
		//高清皮肤：跑动收尾留 0.15s 间隔——暂停在最后一帧跑动姿势，计时结束再进待机
		if (!littleSkull && vesperEat == null && hdScale > 0f && curAnim == run && hdStopTimer <= 0f && !hdSitting){
			hdStopTimer = 0.15f;
			paused = true;
			return;
		}
		//高清皮肤：跃击落地后保持最后一帧坐姿，直到被其它动作打断
		if (hdScale > 0f && hdSitting){
			return;
		}
		//高清皮肤：忍耐持续期间 / 饥饿值扣完，各用专属待机动作（循环动画，不走父类 idle）
		if (hdScale > 0f && ch != null && ch.isAlive() && Dungeon.hero != null){
			if (hdEndure != null
					&& Dungeon.hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HunkerDownBuff.class ) != null
					&& Dungeon.hero.heroClass == HeroClass.STRONGMAN){
				play( hdEndure );
				return;
			}
			if (hdHungryIdle != null && Dungeon.hero.isStarving()){
				play( hdHungryIdle );
				return;
			}
		}
		//骑士主动格挡期间使用持盾定格姿态（第六排第 3 帧）。
		//手动格挡与「盾牌精通」自动格挡都显示，且不打断正在播放的举盾/格挡受击动画。
		//变怪物挑战期间贴图已换成怪物图集，绝不能再播骑士帧号（会越界/花屏）。
		if (shouldShowShieldStance()) {
			//格挡受击动画播完 → 回到持盾定格（第7排第3帧只是受击瞬间，不适合当静止姿态）
			if (curAnim == blockHit && finished) {
				play( block );
				return;
			}
			if (curAnim != block && curAnim != blockUp && curAnim != blockHit) {
				play( block );
			}
			return;
		}

		super.idle();
		if (ch != null && ch.flying) {
			play( fly );
		}
	}

	private Animation sunriseIdle() {
		if (ch.flying) return fly;
		if (ch.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HunkerDownBuff.class) != null)
			return hdEndure;
		return ch == Dungeon.hero && Dungeon.hero.isStarving() ? hdHungryIdle : idle;
	}

	public boolean isSunriseModel() { return sunrise && sheetClass == HeroClass.STRONGMAN; }

	public synchronized boolean startSunriseHunker() {
		if (!isSunriseModel() || ch == null || !ch.isAlive() || animCallback != null || awaitingCompletionAnim()) return false;
		play(hdEndure);
		return true;
	}

	public synchronized boolean startSunriseFists(int cell) {
		if (!isSunriseModel() || ch == null || !ch.isAlive() || animCallback != null || awaitingCompletionAnim()) return false;
		turnTo(ch.pos, cell);
		play(sunriseFists);
		return true;
	}

	public synchronized void markSunriseLanding() {
		if (!sunriseInFlight) return;
		sunriseInFlight = false;
		if (isSunriseModel() && ch != null && ch.isAlive() && curAnim == sunriseLeap) play(sunriseLand);
		applyPendingArmorUpdate();
	}

	private boolean shouldShowShieldStance() {
		if (sheetClass != HeroClass.KNIGHT || block == null || Dungeon.hero == null
				|| Dungeon.hero.heroClass != HeroClass.KNIGHT
				|| com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm
						.isTransformed(Dungeon.hero)) {
			return false;
		}
		com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightShieldBuff shield =
				Dungeon.hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightShieldBuff.class);
		return shield != null && shield.active && !shield.isBroken();
	}

	/**
	 * 骑士冲锋：冲刺滑行期间播放跑动帧（由 Pushing 做位移，抵达后攻击动画接管）。
	 * 只切动画、不碰坐标——坐标统一由 KnightTalentFuncs.startChargeDash 的落位回调写入。
	 */
	public void startChargeRun() {
		//2026-11-24：骑士图集新增第10排冲锋动画（46~55），冲刺演出改播专属帧；
		//旧图集/异常场景无 knightCharge 时回退跑动帧
		if (knightCharge != null) {
			play( knightCharge );
		} else if (run != null) {
			play( run );
		}
	}

	/** 骑士进入格挡：播放第六排第1~3帧举盾动作，播完停在持盾定格。 */
	public void enterBlockStance() {
		//已经在持盾姿态（连续休息/连续自动格挡）时不要重播举盾帧，否则每回合都会抽一下
		if (curAnim == block || curAnim == blockUp || (curAnim == blockHit && !finished)) {
			return;
		}
		if (sheetClass == HeroClass.KNIGHT && blockUp != null && Dungeon.hero != null
				&& Dungeon.hero.heroClass == HeroClass.KNIGHT
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm
						.isTransformed(Dungeon.hero)) {
			play( blockUp );
		} else {
			idle();
		}
	}

	/** 骑士格挡受击：播放第七排第1~3帧，结束停在第3帧（盾牌受击闪光），不播放放下盾牌的帧。 */
	public void playBlockHit() {
		if (sheetClass == HeroClass.KNIGHT && blockHit != null && Dungeon.hero != null
				&& Dungeon.hero.heroClass == HeroClass.KNIGHT
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm
						.isTransformed(Dungeon.hero)) {
			boolean start = curAnim != blockHit || finished;
			play( blockHit );
			if (start && oriel) KnightOrielFx.guard(Dungeon.hero);
		}
	}

	//==================== 剑仙：闪避 / 主动技 / 齐射演出 ====================

	static Animation jianXianAction( HeroSkin skin, int row, int count, int fps, boolean loop ){
		return rowAction( skin, row, count, fps, loop );
	}

	static Animation rowAction( HeroSkin skin, int row, int count, int fps, boolean loop ){
		Animation action = new Animation( fps, loop );
		action.frames( hdFilm( skin.sheet, skin.frameSize ), hdRange( row, 0, count - 1, skin.cols ) );
		return action;
	}

	/** 特效读取实际悬剑位，不改变子挂件的物理位置或命中时序。 */
	public PointF jianXianSlot( int slot ) {
		return jianXianSword.slot( this, slot );
	}

	public float jianXianAngle( int image ) {
		return -JianXianSwordLayer.nativeDeg( image );
	}

	/** 是否正在使用剑仙本体图集（排除变怪物/伪装）。 */
	private boolean isJianXianModel() {
		return sheetClass == HeroClass.JIANXIAN && ch != null && ch.isAlive()
				&& Dungeon.hero != null
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm
						.isTransformed(Dungeon.hero);
	}

	//==================== 高清皮肤：表现入口 ====================

	/** 「动画加速」开启时，高清皮肤攻击动画时长缩短 65%（帧率 ×2.857） */
	private static float hdAttackBoost(){
		return com.shatteredpixel.shatteredpixeldungeon.SPDSettings.snowfieldAnimSpeed() ? 2.857f : 1f;
	}

	/**
	 * 牧师「菲比丘比」攻击动画放慢系数（用户口径 2026-11-02：放慢 40%，开「动画加速」只放慢 20%）。
	 * 速度口径：不开加速 0.6 倍速、开加速 0.8 倍速（帧率 = 基础 36/60/36 × 本系数），
	 * 即开加速时攻击从 0.6 提速到 0.8 倍速，仍比原速慢 20%。
	 */
	private static float clericAtkSlowdown(){
		return com.shatteredpixel.shatteredpixeldungeon.SPDSettings.snowfieldAnimSpeed() ? 0.8f : 0.6f;
	}

	/** 是否正在使用高清皮肤模型（排除变怪物/伪装/已死亡） */
	private boolean isHdModel(){
		return hdScale > 0f && hdAtk1 != null && ch != null && ch.isAlive()
				&& Dungeon.hero != null
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm
						.isTransformed( Dungeon.hero );
	}

	/**
	 * 当前高清皮肤是否有专属互动行（牧师「菲比丘比」有）。
	 * 有互动行的皮肤：开宝箱/钥匙房走通用 operate 播互动行；没有的（深海女仆）走攻击三段。
	 */
	private boolean hdHasInteractRow(){
		return sheetClass == HeroClass.CLERIC;
	}

	private boolean isHuntressSkin(){
		return sheetClass == HeroClass.HUNTRESS
				&& HeroSkin.equippedFor( HeroClass.HUNTRESS ) != null
				&& hdRemote != null;
	}

	/**
	 * 高清皮肤：与钥匙房 / 宝箱等互动时改用攻击动作（三段连播），
	 * 播完照常走 {@code onOperateComplete()}，保证开箱/开门逻辑不被截断。
	 * 牧师皮肤有专属互动行（operate 已指向该行），宝箱/钥匙房也走通用 operate 播互动行。
	 */
	@Override
	public synchronized void operate( int cell, Callback callback ) {
		//机甲驾驶员（2026-11-27）：变身后的第一次 operate 播 3 帧变身动画（单播），
		//其余操作播通用 operate（非循环，播完 onComplete→ready 解除 busy，防卡死教训）
		if (Dungeon.hero != null
				&& com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm.isMecha( Dungeon.hero )
				&& mechaTransform != null && mechaOperateBase != null){
			Animation anim = mechaTransformPending ? mechaTransform : mechaOperateBase;
			mechaTransformPending = false;
			keepPendingAnimCallback();
			animCallback = callback;
			turnTo( ch.pos, cell );
			play( anim );
			return;
		}
		if (isHuntressSkin() && hdInteract != null && isChestOrLockedDoor( cell )){
			hdSitting = false;
			hdStopTimer = 0f;
			paused = false;
			keepPendingAnimCallback();
			animCallback = callback;
			hdOperating = true;
			turnTo( ch.pos, cell );
			play( hdInteract );
			return;
		}
		//只有「开宝箱」和「上锁的门」用攻击动作；其它互动保持不动（走通用 operate 的原地帧）
		if (isHdModel() && hdAtk1 != null && !hdHasInteractRow() && isChestOrLockedDoor( cell )){
			hdSitting = false;
			hdStopTimer = 0f;
			paused = false;
			keepPendingAnimCallback();
			animCallback = null;
			//2026-11-21 修复：operate 的收尾回调必须保留，不能置空。
			//骷髅钥匙等神器把"开门/开锁/扣充能"全部写在回调里；旧代码把它丢掉后，
			//深海女仆皮肤下给门上锁（HERO_LKD_DR）就再也开不回来，锁门/锁箱同样无法开启。
			//这里复用攻击链的 hdAtkSaved，三段攻击播完由 onComplete 执行回调。
			hdAtkSaved = callback;
			hdOperating = true;
			turnTo( ch.pos, cell );
			play( hdAtk1 );
			return;
		}
		super.operate( cell, callback );
	}

	@Override
	public synchronized void zap( int cell, Callback callback ) {
		if (isHuntressSkin() && hdRemote != null){
			keepPendingAnimCallback();
			animCallback = callback;
			turnTo( ch.pos, cell );
			play( hdRemote );
			return;
		}
		super.zap( cell, callback );
	}

	/** 女猎手传说皮肤箭雨主动技能演出。返回 true 表示已接管。 */
	public boolean playHdArrowRain(){
		if (!isHuntressSkin() || hdArrowRain == null || animCallback != null
				|| awaitingCompletionAnim()) return false;
		hdSitting = false;
		hdOperating = false;
		hdStopTimer = 0f;
		paused = false;
		play( hdArrowRain );
		return true;
	}

	/** 目标格是否是宝箱 / 上锁的门（皮肤互动用攻击动作的白名单） */
	private boolean isChestOrLockedDoor( int cell ){
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()){
			return false;
		}
		int terrain = Dungeon.level.map[cell];
		if (terrain == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.LOCKED_DOOR
				|| terrain == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.HERO_LKD_DR
				|| terrain == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.CRYSTAL_DOOR
				|| terrain == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.LOCKED_EXIT){
			return true;
		}
		com.shatteredpixel.shatteredpixeldungeon.items.Heap heap = Dungeon.level.heaps.get( cell );
		if (heap == null){
			return false;
		}
		switch (heap.type){
			case CHEST:
			case LOCKED_CHEST:
			case CRYSTAL_CHEST:
			case PURPLE_CHEST:
				return true;
			default:
				return false;
		}
	}

	/**
	 * 进食演出（高清皮肤）：26 帧进食 + 3 帧过渡，播完回待机。
	 * 返回 true 表示已接管，调用方不要再播通用 operate。
	 */
	public synchronized boolean playHdEat(){
		if ((jxEat != null && isJianXianModel()) || (vesperEat != null && ch != null && ch.isAlive())){
			// 与读卷轴相同的完成通路，回调只清算一次；换装、闪避和齐射不能劫持它。
			keepPendingAnimCallback();
			animCallback = new Callback() {
				@Override
				public void call() {
					idle();
					if (ch != null) ch.onOperateComplete();
				}
			};
			// 背包悬停时间不属于本次进食；只在开播时记一次心跳，保留卡帧兜底。
			com.shatteredpixel.shatteredpixeldungeon.actors.Actor.beat();
			paused = false;
			play( vesperEat != null ? vesperEat : jxEat );
			return true;
		}
		if (!isHdModel() || hdEat == null) return false;
		hdSitting = false;
		hdOperating = false;
		hdStopTimer = 0f;
		paused = false;
		animCallback = null;
		play( hdEat );
		return true;
	}

	/** 跃击（SkySplitter）演出：非该皮肤为空操作 */
	public void playHdLeap(){
		if (isSunriseModel() && !awaitingCompletionAnim()) {
			sunriseInFlight = true;
			// The real skill keeps its default duration; only the eight airborne poses are timed to it.
			return;
		}
		if (isHdModel() && hdLeap != null){
			hdSitting = false;
			hdOperating = false;
			hdStopTimer = 0f;
			paused = false;
			play( hdLeap );
		}
	}

	/** 千拳万语（ThousandFists）演出：非该皮肤为空操作 */
	public void playHdFists(){
		if (isHdModel() && hdFists != null){
			hdSitting = false;
			hdOperating = false;
			hdStopTimer = 0f;
			paused = false;
			play( hdFists );
		}
	}

	/**
	 * 深海女仆皮肤：只有「铁盆武器真正命中」时才由 Hero.onAttackComplete 调用。
	 * 挥空、被怪物反打、用其它武器都不出声。
	 */
	public void playHdHitSound(){
		if (!isHdModel() || !(ch instanceof Hero)) return;
		if (!(((Hero) ch).belongings.attackingWeapon()
				instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BoxingGloves)) return;
		com.watabou.noosa.audio.Sample.INSTANCE.play(
				com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.BASIN_CLANG, 1f, 1f );
	}

	@Override
	public void playDodgeFx( int attackerPos ) {
		super.playDodgeFx( attackerPos );
		if (sunrise && sunriseDodge != null && SPDSettings.dodgeAnimation() && animCallback == null
				&& !awaitingCompletionAnim()) {
			play(sunriseDodge);
			return;
		}
		//高清皮肤：未命中时除父类位移补间外，再播 5 帧闪避动作
		if (hdDodge != null && isHdModel()
				&& com.shatteredpixel.shatteredpixeldungeon.SPDSettings.dodgeAnimation()
				&& animCallback == null && !awaitingCompletionAnim()){
			play( hdDodge );
			return;
		}
		//剑仙：被攻击未命中 → 除父类的位移/半透明补间外，再播专属闪避动作（帧18-21）。
		//正在等收尾回调（真攻击/互动）时不抢动画，避免 animCallback 被顶掉。
		if (jxDodge != null && isJianXianModel()
				&& com.shatteredpixel.shatteredpixeldungeon.SPDSettings.dodgeAnimation()
				&& animCallback == null && !awaitingCompletionAnim()) {
			play( jxDodge );
		}
	}

	/**
	 * 齐射「纯演出」攻击：每把剑出手播一次攻击动作（用户口径：有多少剑就播多少次）。
	 * 用独立的 zap 动画对象而非 attack —— 父类 onComplete 只对 attack/operate 触发
	 * onAttackComplete/onOperateComplete，演出动画绝不能走那条路。
	 * 正在等收尾回调时直接跳过：宁可少一次演出，也不能劫持真攻击的完成事件。
	 */
	public void playCosmeticAttack( int targetPos ) {
		if (zap == null || !isJianXianModel() || animCallback != null) return;
		if (jxEat != null && awaitingCompletionAnim() && curAnim != zap) return;
		if (targetPos >= 0 && Dungeon.level != null && Dungeon.level.width() > 0) {
			turnTo( ch.pos, targetPos );
		}
		play( zap );
	}

	/**
	 * 剑仙主动技演出（帧22-26）：只播动画不结算，播完由 onComplete 回待机。
	 * 调用方在返回 true 时负责延时触发后续效果（见 JianXianTalentFuncs.playAbilityThenSlash）。
	 */
	public boolean playAbilityAnim() {
		if (jxAbility == null || !isJianXianModel()
				|| animCallback != null || awaitingCompletionAnim()) {
			return false;
		}
		play( jxAbility );
		return true;
	}

	/**
	 * 飞剑演出入口：让悬浮层里那把剑本体飞向目标（不是独立弹道）。
	 * 返回 -1 表示这把剑不在悬浮位（或同一把剑已在飞），调用方走自己的兜底；
	 * 否则返回本次演出的 id，供 advanceSwordFlight 推进（多把剑可同时飞）。
	 */
	public int startSwordFlight(
			com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon w,
			CharSprite target ) {
		if (!isJianXianModel() || jianXianSword == null) return -1;
		return jianXianSword.startFlight( w, target, this );
	}

	/** 推进某次飞剑演出：0=进行中，1=刚抵达目标，2=结束（每次演出只报一次 1）。 */
	public int advanceSwordFlight( int id, float dt ) {
		return jianXianSword == null ? 2 : jianXianSword.advanceFlight( id, dt );
	}

	/** 横斩起手：当本次攻击必定触发横斩时，改用第四排 ATTACK 1 动画。 */
	@Override
	public synchronized void attack( int cell, Callback callback ) {
		//机甲驾驶员（2026-11-27）：带 PhaseSlashCharged → 17 帧相位斩动画；否则 6 帧普攻。
		//与普攻同链路（animCallback → HeroAction.Attack 回调 → hero.attack 结算），不破坏收尾。
		if (Dungeon.hero != null
				&& com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm.isMecha( Dungeon.hero )
				&& mechaPhaseSlash != null && mechaAttackBase != null){
			//相位斩：挂载 PhaseSlashCharged → 17 帧斩击前摇；phaseSlashAnimPlayed 供
			//executePhaseSlash 结算时判断（前摇异常未播时在结算处兜底补播）
			boolean charged = Dungeon.hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills
					.PhaseSlashCharged.class ) != null;
			attack = charged ? mechaPhaseSlash : mechaAttackBase;
			phaseSlashAnimPlayed = charged;
			keepPendingAnimCallback();
			animCallback = callback;
			turnTo( ch.pos, cell );
			play( attack );
			return;
		}
		hdSitting = false;
		hdStopTimer = 0f;
		paused = false;
		//本重写自己写 animCallback（横斩/高清三段），不走 super，所以这里先补跑可能被顶掉的收尾回调
		keepPendingAnimCallback();
		if (shouldUseSlashAttack()) {
			animCallback = callback;
			turnTo( ch.pos, cell );
			play( attackSlash );
			return;
		}
		//高清皮肤：三段串播（起手慢 / 连击快 / 收招慢），回调只在最后一段结束时触发
		if (isHdModel() && hdAtk1 != null){
			if (hdAtkSaved != null){
				Callback old = hdAtkSaved;
				hdAtkSaved = null;
				old.call();
			}
			//新的普攻接管动画：清掉可能残留的 operate 标记，
			//否则普攻收尾会被 onComplete 误判成互动、漏掉 onAttackComplete 导致卡 busy。
			hdOperating = false;
			animCallback = null;
			hdAtkSaved = callback;
			turnTo( ch.pos, cell );
			play( hdAtk1 );
			return;
		}
		super.attack( cell, callback );
	}

	private boolean shouldUseSlashAttack() {
		if (sheetClass != HeroClass.KNIGHT || attackSlash == null || Dungeon.hero == null
				|| Dungeon.hero.heroClass != HeroClass.KNIGHT
				|| com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm
						.isTransformed(Dungeon.hero)) {
			return false;
		}
		if (Dungeon.hero.pointsInTalent(
				com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.K_HORIZONTAL_SLASH) <= 0) {
			return false;
		}
		if (!(Dungeon.hero.belongings.attackingWeapon()
				instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon)) {
			return false;
		}
		com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightSlashCounterBuff counter =
				Dungeon.hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightSlashCounterBuff.class);
		//第 3 次命中后 count=3；下一次攻击（第 4 下）即为横斩
		return counter != null && counter.count >= 3;
	}

	@Override
	public void jump( int from, int to, float height, float duration,  Callback callback ) {
		if (sunriseInFlight) sunriseLeap.delay = Math.max(.01f, duration / 8f);
		super.jump( from, to, height, duration, callback );
		//高清皮肤跃击：跳跃弧线期间继续播皮肤自带的跃击动作，不要被单帧漂浮图覆盖
		if (sunrise && sunriseInFlight) {
			play(sunriseLeap);
		} else if (!(hdScale > 0f && curAnim == hdLeap)) {
			play(fly);
		}
		if (!com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.freeCamera()) {
			Camera.main.panFollow(this, 20f);
		}
	}

	public synchronized void read() {
		keepPendingAnimCallback();
		animCallback = new Callback() {
			@Override
			public void call() {
				idle();
				ch.onOperateComplete();
			}
		};
		play( read );
	}

	/**
	 * 收尾动画判定补全：父类只看 attack / operate，但「读卷轴 read」「高清进食 hdEat/hdEatTrans」
	 * 「法杖施法 zap」同样会先把英雄置 busy、再靠动画完成事件收尾。
	 * 停车看门狗（GameScene PARK-RECOVER）据此等待动画自然播完；动画被抢断/已结束时返回 false，
	 * 立即恢复英雄，不会白等。
	 */
	@Override
	public boolean awaitingCompletionAnim() {
		if (sunriseInFlight || (sunriseLand != null && curAnim == sunriseLand && !finished)) return true;
		if (super.awaitingCompletionAnim()) return true;
		return curAnim != null && !finished
				&& (curAnim == read || curAnim == jxEat || curAnim == vesperEat || curAnim == hdEat || curAnim == hdEatTrans || curAnim == zap
						|| curAnim == hdRemote || curAnim == hdArrowRain || curAnim == hdInteract
						|| ((curAnim == hdAtk1 || curAnim == hdAtk2) && (hdAtkSaved != null || pendingKeyAction())));
	}

	// Ordinary keys have no Callback: the busy hero settles its own unlock/open action.
	private boolean pendingKeyAction() {
		if (!hdOperating || ch != Dungeon.hero || Dungeon.hero == null || Dungeon.hero.ready) return false;
		HeroAction action = Dungeon.hero.curAction;
		return action instanceof HeroAction.Unlock || action instanceof HeroAction.OpenChest;
	}

	// Double only the local action clock. Movement, world time, morphs and the
	// older HD attack chains (which have their own FPS multipliers) stay separate.
	@Override
	protected synchronized void updateAnimation() {
		if (curAnim != null && !finished && !curAnim.looped && curAnim != run
				&& (skinActionClock || (hdInteractionClock && (curAnim == operate || curAnim == read
					|| curAnim == hdInteract || curAnim == hdEat || curAnim == hdEatTrans)))
				&& SPDSettings.snowfieldAnimSpeed()) {
			frameTimer += Game.elapsed;
		}
		super.updateAnimation();
	}

	@Override
	public void bloodBurstA(PointF from, int damage) {
		//Does nothing.

		/*
		 * This is both for visual clarity, and also for content ratings regarding violence
		 * towards human characters. The heroes are the only human or human-like characters which
		 * participate in combat, so removing all blood associated with them is a simple way to
		 * reduce the violence rating of the game.
		 */
	}

	@Override
	public void update() {
		if (sunrise) sunriseAura.sync(Dungeon.hero);
		if (sunrise && ch != null && ch.isAlive()
				&& (curAnim == idle || curAnim == hdEndure || curAnim == hdHungryIdle)) {
			Animation want = sunriseIdle();
			if (want != curAnim) play(want);
		}
		//高清皮肤：攻击链兜底 + 饥饿状态待机切换
		if (!sunrise && hdScale > 0f && Dungeon.hero != null){
			//跑动收尾 0.15s 间隔到期：恢复动画并进入待机
			if (hdStopTimer > 0f){
				hdStopTimer -= Game.elapsed;
				if (hdStopTimer <= 0f){
					hdStopTimer = 0f;
					paused = false;
					super.idle();
				}
			}
			//任何原因（被别的动画打断/换装/变身）导致两段攻击没接上，都要把回调补执行，
			//否则英雄会永久卡在 busy（本项目历史 BUG 同类问题）
			if (hdAtkSaved != null && curAnim != hdAtk1 && curAnim != hdAtk2 && curAnim != attack){
				Callback pending = hdAtkSaved;
				hdAtkSaved = null;
				//互动（骷髅钥匙等）的攻击链被外部动画打断时，回调同样要落地，
				//同时清掉 hdOperating，避免之后一次普攻收尾被误判成 operate。
				hdOperating = false;
				if (pending != null) pending.call();
			}
			//站桩时按饥饿/忍耐状态实时切换待机（吃饱和饿肚子各一套）
			if (Dungeon.hero.isAlive() && (curAnim == idle || curAnim == hdHungryIdle || curAnim == hdEndure)){
				boolean starving = Dungeon.hero.isStarving();
				boolean enduring = Dungeon.hero.heroClass == HeroClass.STRONGMAN
						&& Dungeon.hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HunkerDownBuff.class ) != null;
				if (enduring && hdEndure != null && curAnim != hdEndure){
					play( hdEndure );
				} else if (!enduring && curAnim == hdEndure){
					idle();
				} else if (starving && hdHungryIdle != null && curAnim != hdHungryIdle){
					play( hdHungryIdle );
				} else if (!starving && curAnim == hdHungryIdle){
					play( idle );
				}
			}
		}
		//骑士：按「是否点盾牌天赋 / 是否处于英灵」实时切换图集
		//（未点盾牌时不显示模型自带盾牌；英灵期间剑变黄）
		if (sheetClass == HeroClass.KNIGHT && Dungeon.hero != null
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm
						.isTransformed(Dungeon.hero) && mobShieldRow < 0){
			String want = knightSheetFor(Dungeon.hero);
			if (!want.equals(currentKnightSheet) && (oriel || KnightOrielFx.enabled(this)) && curAnim != null){
				// These sheets share the same texture size and UVs. Keep the pending animation/callback,
				// including an operate or attack during the spirit buff's attachment or expiry.
				texture(want);
				frame(curAnim.frames[curFrame]);
				currentKnightSheet = want;
				skinActionClock = oriel = KnightOrielFx.enabled(this);
			} else if (!want.equals(currentKnightSheet)){
				boolean wasRun = (curAnim == run);
				boolean wasAttack = (curAnim == attack);
				boolean wasSlash = (curAnim == attackSlash);
				boolean wasBlockUp = (curAnim == blockUp);
				boolean wasBlock = (curAnim == block);
				boolean wasBlockHit = (curAnim == blockHit);
				boolean wasDie = (curAnim == die);
				updateArmor();
				if (wasRun && Dungeon.hero.isAlive()){
					play(run);
				} else if (wasAttack && Dungeon.hero.isAlive()){
					play(attack);
				} else if (wasSlash && Dungeon.hero.isAlive()){
					play(attackSlash);
				} else if (wasBlockUp && Dungeon.hero.isAlive()){
					play(blockUp);
				} else if (wasBlock && Dungeon.hero.isAlive()){
					play(block);
				} else if (wasBlockHit && Dungeon.hero.isAlive()){
					play(blockHit);
				} else if (wasDie || !Dungeon.hero.isAlive()){
					play(die);
				}
			}
		}

		//格挡受击动画播完：自动回到持盾定格，避免一直停在受击闪光帧
		if (blockHit != null && curAnim == blockHit && finished && shouldShowShieldStance()){
			play(block);
		}

		//变怪物挑战：鼠守卫破盾/复盾时实时切换无盾/持盾排（每帧比较一次缓存偏移，无开销）。
		//换排套路同 RatGuardSprite：必须 play 重建后的新动画对象（旧引用命中 MovieClip 同动画
		//早退保护不会重设 frame），并按切换前正在播放的类型重放，避免打断移动/攻击。
		if (mobShieldRow >= 0){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobKind mobKind =
					com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.currentKind( Dungeon.hero );
			int want = (mobKind != null && com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormTracker.shieldDown( Dungeon.hero ))
					? com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormModels.shieldRowOffset( mobKind )
					: 0;
			if (want != mobShieldRow){
				boolean wasRun = (curAnim == run);
				boolean wasAttack = (curAnim == attack);
				boolean wasDie = (curAnim == die);

				updateArmor();

				//死亡时 updateArmor 已重放 die，不再覆盖
				if (wasRun && Dungeon.hero.isAlive()){
					play( run );
				} else if (wasAttack && Dungeon.hero.isAlive()){
					play( attack );
				} else if (wasDie || !Dungeon.hero.isAlive()){
					play( die );
				}
				//其余（idle/operate/read）：updateArmor 末尾已按存活状态重放 idle/die
			}
		}

		sleeping = ch.isAlive() && ((Hero)ch).resting;

		//骑士·巨大化：模型按体型百分比放大（50% 体型 = 原尺寸，200% = 4 倍）
		if (sheetClass == HeroClass.KNIGHT && Dungeon.hero != null
				&& Dungeon.hero.heroClass == HeroClass.KNIGHT && mobShieldRow < 0){
			com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightGiantBuff giant =
					Dungeon.hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightGiantBuff.class);
			float target = giant == null ? 1f : Math.max(1f, giant.sizePct / 50f);
			if (Math.abs(scale.x - target) > 0.001f || Math.abs(scale.y - target) > 0.001f){
				scale.set(target);
			}
		}

		super.update();
	}
	
	public void sprint( float speed ) {
		run.delay = 1f / speed / RUN_FRAMERATE;
	}
	
	public static TextureFilm tiers() {
		if (tiers == null) {
			SmartTexture texture = TextureCache.get( Assets.Sprites.ROGUE );
			tiers = new TextureFilm( texture, texture.width, FRAME_HEIGHT );
		}

		return tiers;
	}

	/**
	 * 按整数像素构建「图集第 tier 行、帧宽 frameW、帧高 frameH」的帧表。
	 *
	 * 必须用它替代 new TextureFilm( 行网格film, tier, frameW, frameH )：
	 * 那条路径先用浮点 UV 建行矩形，再 (int)(行高/frameH) 截断——252x105 皮肤的 15/105
	 * 除不尽，第 3/4/6 行行高被算成 14.999…→ rows=0 → 帧表完全为空 →
	 * 任何 play() 都 Image.frame(null) NPE（历史 BUG：战士穿皮肤时装备 3/4/6 阶护甲必崩，
	 * 见 docs\护甲装备崩溃修复\BUG记忆_20261103_皮肤帧表浮点截断空指针.md）。
	 * 这里直接用整数像素坐标 add()，行号按图集实际行数钳制，永不产出空帧表。
	 */
	public static TextureFilm tierFilm( Object tx, int tier, int frameW, int frameH ) {
		SmartTexture texture = TextureCache.get( tx );
		TextureFilm film = new TextureFilm( tx );
		int cols = Math.max( 1, texture.width / frameW );
		int maxRow = Math.max( 0, texture.height / frameH - 1 );
		int row = Math.min( Math.max( tier, 0 ), maxRow );
		for (int j = 0; j < cols; j++) {
			film.add( j, j * frameW, row * frameH, (j + 1) * frameW, (row + 1) * frameH );
		}
		return film;
	}

	/**
	 * 骑士图集帧表（源图 544x288，逐帧显式矩形，保持原图不缩放不改色）：
	 *   0-3   第1排 IDLE
	 *   4-11  第2排 RUN（8 帧）
	 *   12-14 第3排 JUMP（3 帧，互动/操作使用）
	 *   15-20 第5排 ATTACK 2（6 帧，用户指定攻击动画）
	 *   21-24 第8排 HURT（4 帧）
	 *   25-28 第9排 DEATH（4 帧）
	 *   29-33 第6排 SHIELD UP（5 帧，索引 31 为持盾定格）
	 *   34-38 第7排 DEFLECT（5 帧，格挡受击）
	 */
	/**
	 * 骑士当前应使用的图集：
	 *  - 未点「盾牌！」→ 无盾变体；
	 *  - 英灵持续期间 → 剑变黄的变体；
	 *  - 两者组合共 4 张。
	 */
	public static String knightSheetFor(Hero hero) {
		//选人/存档预览等无 Dungeon.hero 的场景保留职业标志性的持盾外观
		if (hero == null) return Assets.Sprites.KNIGHT;
		HeroSkin skin = HeroSkin.equippedFor(HeroClass.KNIGHT);
		boolean shield = hero.hasTalent(
				com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.K_SHIELD);
		boolean spirit = hero.buff(
				com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightSpiritBuff.class) != null;
		//骑士皮肤优先：38x32 帧位与原版完全一致，按盾牌天赋/英灵 buff 派生 4 变体
		if (skin != null) {
			return skin.knightVariant(shield, spirit);
		}
		if (spirit) {
			return shield ? Assets.Sprites.KNIGHT_SPIRIT : Assets.Sprites.KNIGHT_NO_SHIELD_SPIRIT;
		}
		return shield ? Assets.Sprites.KNIGHT : Assets.Sprites.KNIGHT_NO_SHIELD;
	}

	public static TextureFilm knightFrames() {
		return knightFrames( Assets.Sprites.KNIGHT );
	}

	/** 剑仙图集帧表：60x60 均匀网格，共 21 帧（图集宽 1260）。 */
	public static TextureFilm jianxianFrames() {
		if (jianxianFilm == null) {
			SmartTexture texture = TextureCache.get( Assets.Sprites.JIANXIAN );
			jianxianFilm = new TextureFilm( texture, JIANXIAN_FRAME_WIDTH, JIANXIAN_FRAME_HEIGHT );
		}
		return jianxianFilm;
	}

	/** 高清皮肤帧表。frame 下标 = 行 * cols + 列（cols 与帧尺寸随皮肤而异）。 */
	public static TextureFilm hdFilm( String sheet ){
		return hdFilm( sheet, HD_FRAME );
	}

	public static TextureFilm hdFilm( String sheet, int frameSize ){
		String cacheKey = sheet + "#" + frameSize;
		TextureFilm cached = hdFilms.get( cacheKey );
		if (cached != null) return cached;
		SmartTexture texture = TextureCache.get( sheet );
		TextureFilm film = new TextureFilm( texture, frameSize, frameSize );
		hdFilms.put( cacheKey, film );
		return film;
	}

	/** 机关师图集帧表：39 帧基础动作 + 8 帧电流使用动画（帧 39~46）。 */
	public static TextureFilm engineerFrames( String sheet ){
		SmartTexture texture = TextureCache.get( sheet );
		TextureFilm film = new TextureFilm( texture );

		int[][] rows = {
				{0,   22, 86, 150, 214},                           // IDLE 0~3
				{32,  22, 86, 150, 214, 278, 342, 406, 470},       // RUN 4~11
				{64,  22, 86, 150},                                // JUMP 12~14
				{128, 22, 74, 137, 214, 280, 342},                 // ATTACK 15~20
				{224, 22, 86, 150, 214},                           // HURT 21~24
				{256, 22, 85, 152, 216},                           // DEATH 25~28
				{160, 22, 87, 150, 213, 278},                      // SHIELD 29~33
				{192, 22, 87, 150, 213, 278},                      // DEFLECT 34~38
		};

		int id = 0;
		for (int[] row : rows){
			int y = row[0];
			int h = Math.min( KNIGHT_FRAME_HEIGHT, texture.height - y );
			for (int i = 1; i < row.length; i++){
				int x = row[i];
				film.add( id++, x - 1, y, x - 1 + KNIGHT_FRAME_WIDTH, y + h );
			}
		}

		//电流使用动画：y=288，x 从 22 起每帧 38px，共 8 帧
		int y = 288;
		for (int i = 0; i < 8; i++){
			int x = 22 + 38 * i;
			film.add( id++, x - 1, y,
					x - 1 + KNIGHT_FRAME_WIDTH, Math.min( y + KNIGHT_FRAME_HEIGHT, texture.height ) );
		}
		return film;
	}

	/** 某行 [from, to] 的帧号数组（含端点），默认深海女仆 26 列布局 */
	public static Object[] hdRange( int row, int from, int to ){
		return hdRange( row, from, to, HD_COLS );
	}

	/**
	 * 某行 [from, to] 的帧号数组（含端点），cols 指定该图集每行帧位。
	 * 注意：Animation.frames(TextureFilm, Object...) 接收 Object 变参，
	 * 这里必须返回 Object[]（元素为 Integer），直接传 int[] 会被当成"单个帧 id"导致取帧为 null（2026-11-01 崩溃原因）。
	 */
	public static Object[] hdRange( int row, int from, int to, int cols ){
		int n = to - from + 1;
		Object[] out = new Object[n];
		int base = row * cols;
		for (int i = 0; i < n; i++){
			out[i] = base + from + i;
		}
		return out;
	}

	/** 某行前 count 帧的去回播放序列（待机呼吸循环用），默认深海女仆 26 列布局 */
	public static Object[] hdPingPong( int row, int count ){
		return hdPingPong( row, count, HD_COLS );
	}

	/** 某行前 count 帧的去回播放序列（待机呼吸循环用，同样返回 Object[]） */
	public static Object[] hdPingPong( int row, int count, int cols ){
		int n = count * 2 - 2;
		Object[] out = new Object[Math.max( 1, n )];
		int base = row * cols;
		for (int i = 0; i < out.length; i++){
			int k = i < count ? i : (n - i);
			out[i] = base + Math.max( 0, k );
		}
		return out;
	}

	public static TextureFilm knightFrames(String sheet) {
		TextureFilm cached = knightFilms.get(sheet);
		if (cached != null) return cached;

		SmartTexture texture = TextureCache.get( sheet );
		TextureFilm film = new TextureFilm( texture );

		// 行 y 取 32px 格位顶边（0/32/64...），美术本体在各格位内底边对齐。
		// 攻击行使用第5排，帧距不规则，必须逐帧登记源图 x 坐标。
		int[][] rows = {
				{0,   22, 86, 150, 214},                           // 第1排 IDLE
				{32,  22, 86, 150, 214, 278, 342, 406, 470},       // 第2排 RUN
				{64,  22, 86, 150},                                // 第3排 JUMP
				{128, 22, 74, 137, 214, 280, 342},                 // 第5排 ATTACK 2（普通攻击）
				{224, 22, 86, 150, 214},                           // 第8排 HURT
				{256, 22, 85, 152, 216},                           // 第9排 DEATH
				{160, 22, 87, 150, 213, 278},                      // 第6排 SHIELD UP
				{192, 22, 87, 150, 213, 278},                      // 第7排 DEFLECT
				// 第4排 ATTACK 1（横斩专用，7 帧）。追加在末尾：索引 39~45，
				// 不改变既有行索引，避免 KnightRefugeeSprite/MirrorSprite 的帧号错位。
				{96,  22, 86, 142, 207, 273, 344, 406},
				// 第10排 CHARGE（冲锋专属，10 帧，52px 帧距，图集加高到 320）。追加在末尾：索引 46~55
				{288, 22, 74, 126, 178, 230, 282, 334, 386, 438, 490},
		};

		int id = 0;
		for (int[] row : rows) {
			int y = row[0];
			// 死亡行已贴到图集底边，按剩余高度裁剪，避免 UV 越界
			int h = Math.min(KNIGHT_FRAME_HEIGHT, texture.height - y);
			for (int i = 1; i < row.length; i++) {
				int x = row[i];
				film.add( id++, x - 1, y,
						x - 1 + KNIGHT_FRAME_WIDTH, y + h );
			}
		}

		knightFilms.put(sheet, film);
		return film;
	}

	/** 职业图集中 12x15 展示区（头像/图标）的 x 偏移：元素精灵帧 16px，取居中位置 */
	public static int displayOffsetX( HeroClass cl ) {
		return cl == HeroClass.ELEMENTAL_ELF ? (ELF_FRAME_WIDTH - FRAME_WIDTH) / 2 : 0;
	}

	public static Image avatar( Hero hero ){
		//变怪物挑战：变形后左下角头像使用对应怪物的贴图帧（先于伪装判定；非本挑战/未变形零影响）。
		//鼠守卫破盾时取下排（无盾）首帧，与场景模型保持一致。
		if (com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.isTransformed( hero )){
			com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobKind mobKind =
					com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm.currentKind( hero );
			Image mob = com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormModels.avatar(
					mobKind,
					com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormTracker.shieldDown( hero )
							? com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormModels.shieldRowOffset( mobKind )
							: 0 );
			if (mob != null){
				return mob;
			}
		}
		if (hero.buff(HeroDisguise.class) != null){
			return avatar(hero.buff(HeroDisguise.class).getDisguise(), hero.tier());
		} else {
			return avatar(hero.heroClass, hero.tier());
		}
	}
	
	public static Image avatar( HeroClass cl, int armorTier ) {

		//高清皮肤：独立头像（信息栏/HUD/存档槽统一走各皮肤自己的这张）
		HeroSkin hdSkin = HeroSkin.equippedFor( cl );
		if (hdSkin != null && hdSkin.basicCell > 0){
			Image image = new Image( hdSkin.sheet );
			image.frame( tierFilm( hdSkin.sheet, armorTier, hdSkin.basicCell, hdSkin.basicCell ).get( 0 ) );
			SpriteFit.fit( image, 16f );
			return image;
		}
		if (hdSkin != null && HeroSkin.usesElfEpicLayout( hdSkin )){
			Image face = new Image( hdSkin.sheet );
			face.frame( 0, 0, hdSkin.frameSize, hdSkin.frameSize );
			SpriteFit.fit(face, 16f);
			return face;
		}

		if (hdSkin != null && HeroSkin.STRONGMAN_SUNRISE.equals(hdSkin.id)) {
			Image face = new Image(hdSkin.sheet);
			face.frame(3, 2, 30, 24); // crop the approved sprite, not an unapproved splash
			SpriteFit.fit(face, 16f);
			return face;
		}
		if (hdSkin != null && HeroSkin.MAGE_VESPER.equals( hdSkin.id )){
			Image face = new Image( hdSkin.sheet );
			// 只约束 HUD 的胸像高度，横向取完整单元再裁透明边，避免双角被截。
			face.frame( 0, 0, hdSkin.frameSize, 31 );
			SpriteFit.fit( face, 16f );
			return face;
		}
		if (hdSkin != null && hdSkin.isHd() && hdSkin.avatarSheet != null){
			return new Image( hdSkin.avatarSheet );
		}

		//骑士头像：只取角色本体（去掉右侧剑身），并略微放大。
		//注意 uvRect 的四个参数是 left/top/right/bottom；旧实现写成 (20,8,20,24)
		//→ 宽度为 0，头像永远是空白（选人界面/存档槽/HUD 全部中招）。
		if (cl == HeroClass.KNIGHT){
			//骑士皮肤：头部位置与原版不同，按皮肤 id 给出实测裁切区；
			//Dungeon.hero 为 null（选人/存档槽）时 knightSheetFor 回落原版，这里改用皮肤基础图集
			HeroSkin kSkin = HeroSkin.equippedFor(HeroClass.KNIGHT);
			if (kSkin != null && HeroSkin.KNIGHT_ORIEL.equals(kSkin.id)) return new Image(kSkin.avatarSheet);
			Image avatar = new Image( kSkin != null ? kSkin.sheet : knightSheetFor(Dungeon.hero) );
			if (kSkin != null && "knight_child".equals(kSkin.id)){
				avatar.frame( avatar.texture.uvRect( 33, 15, 50, 26 ) );
			} else if (kSkin != null && "knight_youth".equals(kSkin.id)){
				avatar.frame( avatar.texture.uvRect( 34, 17, 50, 27 ) );
			} else {
				avatar.frame( avatar.texture.uvRect( 22, 10, 45, 32 ) );
			}
			SpriteFit.fit( avatar, 16f );
			return avatar;
		}

		//机关师头像：从 idle 帧 0（38×32，左上角 21,0）裁取头部与上身
		if (cl == HeroClass.ENGINEER){
			Image avatar = new Image( Assets.Sprites.ENGINEER );
			avatar.frame( avatar.texture.uvRect( 27, 4, 51, 30 ) );
			SpriteFit.fit( avatar, 16f );
			return avatar;
		}

		//剑仙头像：独立 16x16 原生像素头像（用户审核稿），不再从 60x60 帧裁切。
		//原因：jianxian.png 是 480x480 插画按 8:1 缩成的 60x60 帧，从中裁 16x16 属于二次缩放，
		//像素边缘是插值出来的，永远达不到其他职业（原生 12x15 像素画）的清晰度。
		if (cl == HeroClass.JIANXIAN){
			return new Image( Assets.Sprites.JIANXIAN_AVATAR );
		}

		//人物皮肤：头像 / 存档槽 / 排行榜图标同步使用已装备皮肤（未装备回落职业原图集）。
		//不能再用 tiers()（按原版 256×128 归一化）的行偏移，否则皮肤图集（252×105）会取错行。
		String skinSheet = HeroSkin.sheetFor( cl );
		Image avatar = new Image( skinSheet != null ? skinSheet : cl.spritesheet() );
		int row = Math.min( Math.max( armorTier, 0 ),
				Math.max( 0, avatar.texture.height / FRAME_HEIGHT - 1 ) );
		RectF frame = avatar.texture.uvRect( 1 + displayOffsetX( cl ),
				row * FRAME_HEIGHT, FRAME_WIDTH, (row + 1) * FRAME_HEIGHT );
		avatar.frame( frame );
		
		return avatar;
	}

	/**
	 * 存档槽立绘：剑仙使用 40×40 专属 Q版像素立绘（存档槽已加高到 48）；
	 * 其他职业沿用 12×15/16×16 头像，布局与原来一致。
	 */
	public static Image avatarSave( HeroClass cl, int armorTier ){
		if (cl == HeroClass.JIANXIAN){
			return new Image( Assets.Sprites.JIANXIAN_PORTRAIT_40 );
		}
		return avatar( cl, armorTier );
	}

	/**
	 * HUD 角色卡立绘：剑仙使用 24×24 专属 Q版像素立绘；
	 * 伪装、变怪物或非剑仙职业一律回退到原来的 avatar(hero)（16×16/12×15），避免错位。
	 */
	public static Image avatarHud( Hero hero ){
		if (hero != null && hero.heroClass == HeroClass.JIANXIAN
				&& hero.buff( HeroDisguise.class ) == null
				&& !com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobForm
						.isTransformed( hero )){
			return new Image( Assets.Sprites.JIANXIAN_AVATAR_24 );
		}
		return avatar( hero );
	}
}
