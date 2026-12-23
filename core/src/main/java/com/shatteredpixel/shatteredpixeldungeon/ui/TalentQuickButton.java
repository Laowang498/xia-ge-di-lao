/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 「双击角色互动」天赋的独立按键：显示在背包（inventory 按钮）上方。
 * - 暗影步（亡灵术士，NC_SHADOW_STEP）：点击武装/取消武装，武装时按钮周边呼吸光晕
 * - 快速转移（狂热信徒，Z_BLINK）：点击激活/取消瞬移，激活时按钮周边呼吸光晕
 *   （天狗分支：选点传送，次数用尽进入冷却）
 * - 防守反击（剑术大师，DU_COUNTER_GUARD）：点击进入格挡姿态，姿态期间按钮周边呼吸光晕
 * - 精灵飞行（元素精灵，EF_FLIGHT）：点击起飞，滑翔期间按钮周边呼吸光晕
 * 视觉规范（照主流手游技能键）：
 *   底图 = 金色描边 + 浅米白内面板的方形像素键（纯代码自绘，不依赖额外贴图）；
 *   激活型技能开启时 = 内描边 + 外圈两层光晕正弦呼吸（紫色）；
 *   冷却时 = 半透明灰罩自上而下盖住未恢复部分（即灰色从下往上逐渐消失），
 *            中央显示剩余冷却回合数；
 *   冷却结束 = 按钮整体亮度脉冲一下，提示可用。
 * 图标即对应天赋图标；点击只调用既有逻辑函数，不改动任何数值/判定。
 *
 * 2026-10-14 新增·自由摆放：
 *   长按本键：满 1s 在键正上方出现进度条（出现时即已填 1/3），满 3s 进入可拖动状态，
 *   把键拖到任意「没有 UI」的位置松手即固定（写进本局存档）；
 *   拖回底部工具栏那一带松手 = 恢复默认竖排；非法落点松手 = 回弹到拖动前位置。
 *   拖动期间不消耗回合、不触发技能；短按（<0.5s）行为与以前完全一致。
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Levitation;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ParryCooldownBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ParryStanceBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShadowStep;
import com.shatteredpixel.shatteredpixeldungeon.actors.duelist.SwordMasterFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElfTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.NecromancerTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.ShadowStepEffect;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PointF;
import com.watabou.utils.RectF;
import com.watabou.utils.Signal;

import java.util.ArrayList;

public class TalentQuickButton extends Button {

	//与原版工具栏贴图同高（toolbar.png 的段落是 24 高），宽度同背包键
	public static final int WIDTH = 20;
	public static final int HEIGHT = 24;

	//呼吸灯光晕颜色（暗紫）
	private static final int GLOW_COLOR = 0xB06CFF;
	//冷却灰罩（半透明黑压灰图标）
	private static final int SHADE_COLOR = 0x000000B4;
	//就绪闪光时长（秒）
	private static final float FLASH_TIME = 0.5f;

	//---- 金色像素键配色（代码自绘，无需额外贴图）----
	/** 金色描边主体 */
	private static final int GOLD_MAIN = 0xC9A227;
	/** 描边上沿高光（受光面） */
	private static final int GOLD_HI   = 0xE8C552;
	/** 描边下沿暗部（背光面） */
	private static final int GOLD_LO   = 0x7A5A12;
	/** 浅米白内面板 */
	private static final int PANEL     = 0xF2E8D0;
	/** 内面板四周 1px 内阴影 */
	private static final int PANEL_IN  = 0x9C8A5E;
	//金框描边宽度（2px：16×16 天赋图标居中后正好不压住描边）
	private static final int BORDER = 2;

	public enum Kind {
		SHADOW_STEP,
		BLINK,
		PARRY,
		FLIGHT,
		/** 剑仙·踏空斩：选 4 范围内目标，穿过并落到其身后 1 格 */
		LEAP_SLASH,
		/** 剑仙·剑阵：消耗一个悬浮剑位，进入格挡姿态 */
		FORMATION,
		/** 剑仙·踏剑而行：选一把悬浮剑起飞 */
		RIDE_SWORD,
		/** 恶魔法师·邪恶碎片：展开 3×3 魔法阵 */
		MAGIC_CIRCLE,
		/** 空手道精神·饥渴难耐：+50% 移速，下两次空手攻击追加伤害 */
		KARATE_THIRST,
		/** 空手道精神·给我砸：抓起 1 格内非 BOSS 敌人飞空，下回合砸下 */
		KARATE_SLAM,
		/** 机关师·机甲驾驶员：融合变身机甲（2026-11-27） */
		MECHA_TRANSFORM,
		/** 机甲·相位斩：下次近战攻击斩击面前 1×3 */
		PHASE_SLASH,
		/** 机甲·集束火箭：下回合发射 20 枚导弹（视野内分摊） */
		CLUSTER_ROCKET,
		/** 机甲·毁灭弹幕：生成魔法光球自动索敌 */
		DOOM_BARRAGE,
		/** 机甲·假·地球上投：冲刺碰撞上投/处决 */
		EARTH_THROW,
		/** 机甲·自爆（2026-11-27）：脱离机甲，残骸 2 回合后爆炸 */
		SELF_DESTRUCT,
		/** 机甲·轨道炮（2026-11-27）：标记区域，下回合起激光爆破 */
		ORBITAL_CANNON
	}

	/**
	 * 机甲技能键专属图标（2026-11-27 美术接入）。
	 * v2 候选图标已通过用户审核，存于 assets/sprites/mecha_icons/（16×16 RGBA）。
	 */
	private static final java.util.HashMap<Kind, String> CUSTOM_ICON_PATHS = new java.util.HashMap<>();
	static {
		CUSTOM_ICON_PATHS.put( Kind.MECHA_TRANSFORM, "sprites/mecha_icons/mecha_transform.png" );
		CUSTOM_ICON_PATHS.put( Kind.PHASE_SLASH,     "sprites/mecha_icons/phase_slash.png" );
		CUSTOM_ICON_PATHS.put( Kind.CLUSTER_ROCKET,  "sprites/mecha_icons/cluster_rocket.png" );
		CUSTOM_ICON_PATHS.put( Kind.DOOM_BARRAGE,    "sprites/mecha_icons/doom_barrage.png" );
		CUSTOM_ICON_PATHS.put( Kind.EARTH_THROW,     "sprites/mecha_icons/earth_throw.png" );
		//自爆/轨道炮（2026-11-27 修复）：原先借用毁灭弹幕/集束火箭图标，玩家分不清；
		//改用专属候选图标（tools/draw_mecha_talent_icons.py 生成，送审）。
		CUSTOM_ICON_PATHS.put( Kind.SELF_DESTRUCT,   "sprites/mecha_icons/self_destruct.png" );
		CUSTOM_ICON_PATHS.put( Kind.ORBITAL_CANNON,  "sprites/mecha_icons/orbital_cannon.png" );
	}

	/** 是否为机甲专属按键（变身/机甲技能）。 */
	private static boolean isMechaKind( Kind k ){
		return k == Kind.MECHA_TRANSFORM || k == Kind.PHASE_SLASH
				|| k == Kind.CLUSTER_ROCKET || k == Kind.DOOM_BARRAGE || k == Kind.EARTH_THROW
				|| k == Kind.SELF_DESTRUCT || k == Kind.ORBITAL_CANNON;
	}

	private final Kind kind;
	private final Talent talent;
	/** 传说天赋主动技能：非空时用该天赋的图标与自定义标题。 */
	private final com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent legendTalent;
	private final String customTitle;

	private com.watabou.noosa.Image icon;
	/**
	 * 金色底图的全部色块（金框主体/上沿高光/左沿高光/下沿暗部/右沿暗部/
	 * 内面板/内面板四条内阴影）。统一做 alpha 与亮度处理，避免逐个字段维护。
	 */
	private ColorBlock[] bgParts;
	/** 内描边呼吸灯（4 条 1px） */
	private ColorBlock[] glow;
	/** 外圈两层光晕（8 条：内环 4 + 外环 4），激活时围绕按钮散发光芒 */
	private ColorBlock[] halo;
	/** 冷却灰罩：锚在按钮顶端，高度=剩余比例（灰色从下往上消退） */
	private ColorBlock coolShade;
	/** 冷却剩余回合数 */
	private RenderedTextBlock coolText;

	private float pulse;
	private float alpha = 1f;
	/** 上一帧是否处于冷却（冷却→就绪的跳变触发就绪闪光） */
	private boolean wasCooling = false;
	/** 观察到的冷却峰值（刚进入冷却/读档中途见到的最大剩余值），算消退比例用 */
	private float cdMax = 1f;
	/** 就绪闪光剩余时间；<=0 表示不在闪 */
	private float flash = 0f;
	/** 当前显示的数字（变了才重排文本，别每帧重建） */
	private int shownTurns = -1;

	//==================== 长按自由摆放与位置记忆（2026-10-14 新增）====================

	/** 长按满 3s → 进入可拖动状态 */
	private static final float HOLD_TO_DRAG = 3f;
	/** 长按满 1s → 键上方出现进度条（此时进度已是总时长的 1/3） */
	private static final float HOLD_BAR_AT = 1f;
	/** 落位时离屏幕边缘的最小留白 */
	private static final float EDGE_PAD = 2f;
	/** 进度条（拖动期间当「状态条」用）的高度 */
	private static final float BAR_H = 3f;
	/** 进度条与按钮的间距 */
	private static final float BAR_GAP = 2f;
	/** 进度条底槽色（半透明黑）：与冷却灰罩同款 */
	private static final int BAR_BG_COLOR = 0x000000B4;
	/** 非法落点提示色（状态条染红） */
	private static final int INVALID_COLOR = 0xFF4040;

	//位置记忆：4 个槽（下标 = Kind.ordinal()），存的是「按钮中心点的比例坐标」。
	//随本局存档走（Dungeon.saveGameBundle / restoreFromBundle），新开一局由 resetPositions() 清空。
	private static final int SLOTS = Kind.values().length;
	private static final boolean[] posSet = new boolean[SLOTS];
	private static final float[]   posNx  = new float[SLOTS];
	private static final float[]   posNy  = new float[SLOTS];

	/** 进度条底槽（半透明黑） */
	private ColorBlock barBg;
	/** 进度条填充（白底纹，按「进度条/状态条」染成金色或红色） */
	private ColorBlock barFill;

	/** 握住的指针事件：拖动期间引擎会原地更新它的 current，所以每帧读它就是最新手指位置 */
	private PointerEvent held;
	/** 已按住的时长（秒） */
	private float holdTime;
	/** 已满 3s，进入可拖 */
	private boolean armed;
	/** 拖动途中当前位置是否合法（决定状态条颜色） */
	private boolean valid = true;
	/** 按下瞬间「手指 → 按钮左上角」的偏移，拖动时保持相对手感 */
	private float grabOffX, grabOffY;
	/** 拖动前的位置（非法落点回弹用） */
	private float dragStartX, dragStartY;

	/**
	 * 指针监听：只用来「发现一次落在本按钮上的按下」，并一直跟到抬手/取消。
	 * <p>
	 * 恒返回 false —— 绝不吞事件：点击、右键、tooltip 等既有逻辑照旧由 Button 的 hotArea 处理。
	 * PointerEvent 的信号是 stackMode（后注册者先收到），比本按钮更晚创建的浮层（窗口/弹窗）
	 * 会先吞掉事件，因此天然是「最上层优先」，无需再自己判遮挡。
	 */
	private final Signal.Listener<PointerEvent> dragListener = new Signal.Listener<PointerEvent>() {
		@Override
		public boolean onSignal( PointerEvent event ) {
			//拖动位移事件是 null（引擎在「按住不动/移动」时派发），坐标在 update() 里读 held.current
			if (event == null) return false;

			if (held == null
					&& event.type == PointerEvent.Type.DOWN
					&& canStartHold()
					//命中判定复用 Button 自己的热区（Component 不是 Visual，没有 overlapsScreenPoint）
					&& hotArea.overlapsScreenPoint( (int)event.current.x, (int)event.current.y )) {
				startHold( event );
			} else if (event == held
					&& (event.type == PointerEvent.Type.UP || event.type == PointerEvent.Type.CANCEL)) {
				endHold( event.type == PointerEvent.Type.UP );
			}
			return false;
		}
	};

	public TalentQuickButton( Talent talent, Kind kind ){
		super();

		this.talent = talent;
		this.legendTalent = null;
		this.customTitle = null;
		this.kind = kind;

		icon = (CUSTOM_ICON_PATHS.containsKey( kind ))
				? new TalentIcon( CUSTOM_ICON_PATHS.get( kind ) )
				: new TalentIcon( talent );
		add( icon );

		//灰罩和数字要盖在图标上面，所以放在 icon 之后（后加的子节点后画）
		coolShade = new ColorBlock( 1, 1, SHADE_COLOR );
		coolShade.visible = false;
		add( coolShade );

		coolText = PixelScene.renderTextBlock( 8 );
		coolText.hardlight( 0xFFFFFF );
		coolText.visible = false;
		add( coolText );

		setSize( WIDTH, HEIGHT );

		//长按摆放用的指针监听（只在「按在本键上」时起作用，恒不吞事件，见 dragListener 注释）
		PointerEvent.addPointerListener( dragListener );
	}

	/** 传说天赋主动技能键（空手道精神）：图标取天赋配图，标题用技能名。 */
	public TalentQuickButton( com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent legendTalent,
							  Kind kind, String title ){
		super();

		this.talent = null;
		this.legendTalent = legendTalent;
		this.customTitle = title;
		this.kind = kind;

		//机甲技能键（2026-11-27）：优先用审核通过的专属 16×16 图标
		//（assets/sprites/mecha_icons/*.png，v2 候选已通过审核），否则退回原逻辑
		if (CUSTOM_ICON_PATHS.containsKey( kind )){
			icon = new TalentIcon( CUSTOM_ICON_PATHS.get( kind ) );
		} else {
			icon = (legendTalent != null && legendTalent.hasArt())
					? new TalentIcon( legendTalent.image() )
					: Icons.TALENT.get();
		}
		add( icon );

		coolShade = new ColorBlock( 1, 1, SHADE_COLOR );
		coolShade.visible = false;
		add( coolShade );

		coolText = PixelScene.renderTextBlock( 8 );
		coolText.hardlight( 0xFFFFFF );
		coolText.visible = false;
		add( coolText );

		setSize( WIDTH, HEIGHT );

		PointerEvent.addPointerListener( dragListener );
	}

	@Override
	protected void createChildren() {
		super.createChildren();

		//金色像素键底图：金框 + 上沿高光 / 下沿暗部 + 浅米白内面板 + 内面板内阴影。
		//全部用 ColorBlock 拼成，不依赖额外贴图；索引含义见 bgParts 字段注释
		bgParts = new ColorBlock[]{
				new ColorBlock( 1, 1, GOLD_MAIN ),   //0 金框主体（打底）
				new ColorBlock( 1, 1, GOLD_HI ),     //1 上沿高光
				new ColorBlock( 1, 1, GOLD_HI ),     //2 左沿高光
				new ColorBlock( 1, 1, GOLD_LO ),     //3 下沿暗部
				new ColorBlock( 1, 1, GOLD_LO ),     //4 右沿暗部
				new ColorBlock( 1, 1, PANEL ),       //5 浅米白内面板
				new ColorBlock( 1, 1, PANEL_IN ),    //6 内阴影·上
				new ColorBlock( 1, 1, PANEL_IN ),    //7 内阴影·下
				new ColorBlock( 1, 1, PANEL_IN ),    //8 内阴影·左
				new ColorBlock( 1, 1, PANEL_IN ),    //9 内阴影·右
		};
		for (ColorBlock c : bgParts){
			add( c );
		}

		//内描边呼吸灯：四条 1px
		glow = new ColorBlock[4];
		for (int i = 0; i < glow.length; i++){
			glow[i] = new ColorBlock( 1, 1, GLOW_COLOR );
			glow[i].visible = false;
			add( glow[i] );
		}

		//外圈光晕：内环（外扩 1px）+ 外环（外扩 2~3px）
		halo = new ColorBlock[8];
		for (int i = 0; i < halo.length; i++){
			halo[i] = new ColorBlock( 1, 1, GLOW_COLOR );
			halo[i].visible = false;
			add( halo[i] );
		}

		//长按进度条：底槽 + 填充。白底纹便于用 color() 直接染成金/红，
		//放在最后 add → 画在最上层
		barBg = new ColorBlock( 1, 1, BAR_BG_COLOR );
		barBg.visible = false;
		add( barBg );

		barFill = new ColorBlock( 1, 1, 0xFFFFFFFF );
		barFill.visible = false;
		add( barFill );
	}

	@Override
	protected void layout() {
		width = WIDTH;
		height = HEIGHT;

		super.layout();

		//金框打底铺满整个按钮
		bgParts[0].x = x;  bgParts[0].y = y;  bgParts[0].size( WIDTH, HEIGHT );
		//上沿/左沿高光（受光面），下沿/右沿暗部（背光面）
		bgParts[1].x = x;                  bgParts[1].y = y;               bgParts[1].size( WIDTH, 1 );
		bgParts[2].x = x;                  bgParts[2].y = y;               bgParts[2].size( 1, HEIGHT );
		bgParts[3].x = x;                  bgParts[3].y = y + HEIGHT - 1;  bgParts[3].size( WIDTH, 1 );
		bgParts[4].x = x + WIDTH - 1;      bgParts[4].y = y;               bgParts[4].size( 1, HEIGHT );

		//浅米白内面板：四周留 BORDER 宽的金框
		float panelX = x + BORDER;
		float panelY = y + BORDER;
		float panelW = WIDTH - BORDER * 2f;
		float panelH = HEIGHT - BORDER * 2f;
		bgParts[5].x = panelX;  bgParts[5].y = panelY;  bgParts[5].size( panelW, panelH );
		//内面板四周 1px 内阴影，视觉上把面板压「凹」进去
		bgParts[6].x = panelX;              bgParts[6].y = panelY;              bgParts[6].size( panelW, 1 );
		bgParts[7].x = panelX;              bgParts[7].y = panelY + panelH - 1; bgParts[7].size( panelW, 1 );
		bgParts[8].x = panelX;              bgParts[8].y = panelY;              bgParts[8].size( 1, panelH );
		bgParts[9].x = panelX + panelW - 1; bgParts[9].y = panelY;              bgParts[9].size( 1, panelH );

		icon.x = x + (WIDTH - icon.width()) / 2f;
		icon.y = y + (HEIGHT - icon.height()) / 2f;
		PixelScene.align( icon );

		//内描边：上/下/左/右四条边（1px）
		glow[0].x = x;           glow[0].y = y;            glow[0].size( WIDTH, 1 );
		glow[1].x = x;           glow[1].y = y + HEIGHT - 1; glow[1].size( WIDTH, 1 );
		glow[2].x = x;           glow[2].y = y + 1;       glow[2].size( 1, HEIGHT - 2 );
		glow[3].x = x + WIDTH - 1; glow[3].y = y + 1;     glow[3].size( 1, HEIGHT - 2 );

		//内环：按钮外扩 1px
		halo[0].x = x;       halo[0].y = y - 1;          halo[0].size( WIDTH, 1 );
		halo[1].x = x;       halo[1].y = y + HEIGHT;    halo[1].size( WIDTH, 1 );
		halo[2].x = x - 1;   halo[2].y = y;             halo[2].size( 1, HEIGHT );
		halo[3].x = x + WIDTH; halo[3].y = y;           halo[3].size( 1, HEIGHT );

		//外环：按钮外扩 2~3px（四角不封口，看起来才是「散发」而不是套了个盒子）
		halo[4].x = x - 1;          halo[4].y = y - 3;          halo[4].size( WIDTH + 2, 1 );
		halo[5].x = x - 1;          halo[5].y = y + HEIGHT + 2; halo[5].size( WIDTH + 2, 1 );
		halo[6].x = x - 3;          halo[6].y = y - 1;          halo[6].size( 1, HEIGHT + 2 );
		halo[7].x = x + WIDTH + 2;  halo[7].y = y - 1;          halo[7].size( 1, HEIGHT + 2 );

		//灰罩只在 update 里改高度，这里先把位置钉在按钮左上角
		coolShade.x = x;
		coolShade.y = y;
		placeCoolText();
	}

	/** 把冷却数字摆在按钮正中 */
	private void placeCoolText(){
		if (coolText != null){
			coolText.setPos(
					PixelScene.align( x + (WIDTH - coolText.width()) / 2f ),
					PixelScene.align( y + (HEIGHT - coolText.height()) / 2f ) );
		}
	}

	//【临时诊断 2026-10-25】只在状态变化时打日志，避免刷屏；定位问题后整段删除
	private static String lastDiag = "";
	private void diagStepSlash( Hero hero, boolean show ){
		StringBuilder sb = new StringBuilder();
		sb.append("show=").append(show)
				.append(" vis=").append(visible)
				.append(" alpha=").append(alpha)
				.append(" pos=").append((int)x).append(',').append((int)y)
				.append(" parent=").append(parent != null)
				.append(" spectator=").append(SpectatorMode.active);
		if (hero == null) {
			sb.append(" hero=null");
		} else {
			sb.append(" cls=").append(hero.heroClass)
					.append(" lvl=").append(hero.lvl)
					.append(" alive=").append(hero.isAlive())
					.append(" pts=").append(hero.pointsInTalent(talent));
			for (int i = 0; i < hero.talents.size(); i++){
				sb.append(" t").append(i).append('{');
				for (java.util.Map.Entry<Talent, Integer> e : hero.talents.get(i).entrySet()){
					sb.append(e.getKey().name()).append('=').append(e.getValue()).append(' ');
				}
				sb.append('}');
			}
		}
		String line = sb.toString();
		if (!line.equals(lastDiag)){
			lastDiag = line;
			com.watabou.utils.DeviceCompat.log( "JXDIAG", line );
		}
	}

	@Override
	public void update(){
		Hero hero = Dungeon.hero;

		boolean show = hero != null && hero.isAlive()
				&& available( hero )
				//变身期间（机甲/守卫/终结者）隐藏非机甲天赋主动技（2026-11-27 用户反馈）；
				//机甲键自身的显隐由 available() 控制
				&& (isMechaKind( kind )
					|| !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm.isActive( hero ))
				&& !SpectatorMode.active;

		visible = show;

		//【临时诊断 2026-10-25】定位「踏空斩已学会但按键不出现」：状态变化时打一行到日志，定位后删除
		if (talent == Talent.JX_STEP_SLASH) diagStepSlash( hero, show );

		super.update();

		if (!show) {
			//不可见期间不算「上一帧在冷却」，免得回到画面时白白闪一下
			wasCooling = false;
			flash = 0f;
			abortHold();	//按钮不可见时，进行中的长按一律作废
			return;
		}

		//---- 长按计时 + 拖动跟随（新增）----
		tickHold();
		boolean dragging = armed && held != null;

		boolean inputReady = hero.ready && !ShadowStepEffect.blocking();

		//---- 冷却态 ----
		float cd = cooldownTurns( hero );
		boolean cooling = cd > 0f;

		if (cooling){
			//记录见到的峰值，剩余/峰值 = 灰罩还盖多高
			if (cd > cdMax) cdMax = cd;
			float frac = cd / cdMax;

			//灰罩锚在顶端、高度随剩余比例缩小：底边不断上移 = 灰色从下往上逐渐消失
			coolShade.visible = true;
			coolShade.size( WIDTH, Math.max( 1f, HEIGHT * frac ) );
			coolShade.x = x;
			coolShade.y = y;

			int turns = (int)Math.ceil( cd );
			if (turns != shownTurns){
				shownTurns = turns;
				coolText.text( Integer.toString( turns ) );
				placeCoolText();
			}
			coolText.visible = true;

			//冷却中整体压暗，但图标还认得出
			bgAlpha( 0.85f * alpha );
			icon.alpha( 0.55f * alpha );
		} else {
			coolShade.visible = false;
			coolText.visible = false;
			shownTurns = -1;
			cdMax = 1f;

			bgAlpha( (inputReady ? 1f : 0.4f) * alpha );
			icon.alpha( (inputReady ? 1f : 0.4f) * alpha );

			//冷却→就绪的瞬间：脉冲一下表示「可以用了」
			if (wasCooling){
				flash = FLASH_TIME;
			}
		}

		//---- 就绪闪光：亮度正弦脉冲一轮，结束归位 ----
		if (flash > 0f){
			flash -= Game.elapsed;
			float k = 1f - Math.max( 0f, flash ) / FLASH_TIME;   //0→1
			float b = 1f + (float)Math.sin( k * Math.PI ) * 1.1f;
			bgBrightness( b );
			icon.brightness( b );
			if (flash <= 0f){
				bgResetColor();
				icon.resetColor();
			}
		}

		wasCooling = cooling;

		//---- 激活态呼吸灯：内描边 + 外圈两层光晕同相位起伏 ----
		if (dragging){
			//拖动中：光晕改为常亮（不再呼吸），让玩家一眼看出「正拿着它」
			pulse = 0f;
			float k = alpha * 0.55f;
			for (int i = 0; i < 4; i++){
				glow[i].visible = true;
				glow[i].alpha( k );
			}
			for (int i = 0; i < 4; i++){
				halo[i].visible = true;
				halo[i].alpha( k * 0.8f );
			}
			for (int i = 4; i < 8; i++){
				halo[i].visible = true;
				halo[i].alpha( k * 0.5f );
			}
		} else if (isActive( hero )){
			pulse += Game.elapsed;
			float wave = 0.5f + 0.5f * (float)Math.sin( pulse * 5.2f );
			float inner = 0.35f + 0.45f * wave;    //0.35 ~ 0.8
			float ring1 = 0.15f + 0.4f * wave;     //0.15 ~ 0.55
			float ring2 = 0.06f + 0.24f * wave;    //0.06 ~ 0.3
			for (int i = 0; i < 4; i++){
				glow[i].visible = true;
				glow[i].alpha( inner * alpha );
			}
			for (int i = 0; i < 4; i++){
				halo[i].visible = true;
				halo[i].alpha( ring1 * alpha );
			}
			for (int i = 4; i < 8; i++){
				halo[i].visible = true;
				halo[i].alpha( ring2 * alpha );
			}
		} else {
			pulse = 0f;
			for (ColorBlock g : glow) g.visible = false;
			for (ColorBlock h : halo) h.visible = false;
		}
	}

	@Override
	protected void onClick(){
		if (Dungeon.hero == null || !Dungeon.hero.ready || ShadowStepEffect.blocking()) return;
		//地牢对弈：玩家只能移动，主动技能不可用
		if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.restrictsHeroActions()) return;
		//沉默：无法使用天赋主动技（完美机甲口径）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced( Dungeon.hero )){
			com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w( com.shatteredpixel.shatteredpixeldungeon.messages.Messages
					.get( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.class, "no_skill" ) );
			return;
		}

		switch (kind){
			case SHADOW_STEP:
				NecromancerTalentFuncs.tryToggleShadowStep( Dungeon.hero );
				break;
			case BLINK:
				ZealotTalentFuncs.tryToggleBlink( Dungeon.hero );
				break;
			case PARRY:
				SwordMasterFuncs.tryEnterParry( Dungeon.hero );
				break;
			case FLIGHT:
				ElfTalentFuncs.tryFly( Dungeon.hero );
				break;
			case LEAP_SLASH:
				com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
						.tryCastStepSlash( Dungeon.hero );
				break;
			case FORMATION:
				com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
						.tryEnterFormation( Dungeon.hero );
				break;
			case RIDE_SWORD:
				com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
						.tryRideSword( Dungeon.hero );
				break;
			case MAGIC_CIRCLE:
				com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs
						.tryCastMagicCircle( Dungeon.hero );
				break;
			case KARATE_THIRST:
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.KarateSkills
						.tryCastThirst( Dungeon.hero );
				break;
			case KARATE_SLAM:
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.KarateSkills
						.tryCastSlam( Dungeon.hero );
				break;
			case MECHA_TRANSFORM:
				com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform
						.tryTransform( Dungeon.hero );
				break;
			case PHASE_SLASH:
				com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills
						.castPhaseSlash( Dungeon.hero );
				break;
			case CLUSTER_ROCKET:
				com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills
						.castClusterRocket( Dungeon.hero );
				break;
			case DOOM_BARRAGE:
				com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills
						.castDoomBarrage( Dungeon.hero );
				break;
			case EARTH_THROW:
				com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills
						.castEarthThrow( Dungeon.hero );
				break;
			case SELF_DESTRUCT:
				com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills
						.castSelfDestruct( Dungeon.hero );
				break;
			case ORBITAL_CANNON:
				com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills
						.castOrbitalCannon( Dungeon.hero );
				break;
			}
		}

	@Override
	protected String hoverText(){
		if (customTitle != null) return customTitle;
		return talent == null ? "" : Messages.titleCase( talent.title() );
	}

	public void alpha( float value ){
		this.alpha = value;
		if (bgParts != null) bgAlpha( value );
		if (icon != null) icon.alpha( value );
	}

	/** 统一设置金色底图所有色块的透明度 */
	private void bgAlpha( float value ){
		for (ColorBlock c : bgParts) c.alpha( value );
	}

	/** 统一设置金色底图所有色块的亮度（就绪闪光用） */
	private void bgBrightness( float value ){
		for (ColorBlock c : bgParts) c.brightness( value );
	}

	/** 金色底图颜色归位 */
	private void bgResetColor(){
		for (ColorBlock c : bgParts) c.resetColor();
	}

	//该英雄是否拥有对应天赋（决定按钮是否显示）
	private boolean available( Hero hero ){
		switch (kind){
			case SHADOW_STEP:
				return NecromancerTalentFuncs.isNecromancer( hero ) && hero.pointsInTalent( Talent.NC_SHADOW_STEP ) > 0;
			case BLINK:
				return ZealotTalentFuncs.isZealot( hero ) && hero.pointsInTalent( Talent.Z_BLINK ) > 0;
			case PARRY:
				return hero.subClass == HeroSubClass.SWORD_MASTER && hero.pointsInTalent( Talent.DU_COUNTER_GUARD ) > 0;
			case FLIGHT:
				return ElfTalentFuncs.isElf( hero ) && hero.pointsInTalent( Talent.EF_FLIGHT ) > 0;
			case LEAP_SLASH:
				return hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.JIANXIAN
						&& hero.pointsInTalent( Talent.JX_STEP_SLASH ) > 0;
			case FORMATION:
				return hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.JIANXIAN
						&& com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
								.hasSpecialty( hero, com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
										.JianXianTalentFuncs.SPEC_FORMATION )
						&& hero.pointsInTalent( Talent.JX_FORMATION ) > 0;
			case RIDE_SWORD:
				return hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.JIANXIAN
						&& com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
								.hasSpecialty( hero, com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
										.JianXianTalentFuncs.SPEC_FORMATION )
						&& hero.pointsInTalent( Talent.JX_RIDE_SWORD ) > 0;
			case MAGIC_CIRCLE:
				return com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs
						.isEvilMage( hero ) && hero.pointsInTalent( Talent.EM_SHARD ) > 0;
			case KARATE_THIRST:
			case KARATE_SLAM:
				return Dungeon.hasLegendTalent( com.shatteredpixel.shatteredpixeldungeon.actors.legend
						.LegendTalent.KARATE_SPIRIT )
						&& hero.belongings.weapon() == null
						&& hero.belongings.secondWep() == null;
			case MECHA_TRANSFORM:
				//机关师·机甲驾驶员：专精选定后显示（变身冷却中显示灰罩）；
				//变身期间按钮无任何作用（tryTransform 直接拒绝），隐藏（2026-11-27 用户反馈）
				return hero.subClass == HeroSubClass.ENGINEER_MECHANIC
						&& !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm.isActive( hero );
			case PHASE_SLASH:
				//基础技能：机甲形态即可用（无需融合）
				return hero.subClass == HeroSubClass.ENGINEER_MECHANIC
						&& com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm.isMecha( hero );
			case CLUSTER_ROCKET:
				//机甲技能：仅变身期间显示，且需融合对应机器人才解锁（2026-11-27 用户反馈）
				return hero.subClass == HeroSubClass.ENGINEER_MECHANIC
						&& com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm.isMecha( hero )
						&& (com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform
								.hasFusion( hero, com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechPet.TYPE_ROCKET )
							|| com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills
								.omniAllSkills( hero )); //全能模块+4：无视合成
			case DOOM_BARRAGE:
				return hero.subClass == HeroSubClass.ENGINEER_MECHANIC
						&& com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm.isMecha( hero )
						&& (com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform
								.hasFusion( hero, com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechPet.TYPE_MAGIC )
							|| com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills
								.omniAllSkills( hero )); //全能模块+4：无视合成
			case EARTH_THROW:
				return hero.subClass == HeroSubClass.ENGINEER_MECHANIC
						&& com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm.isMecha( hero )
						&& (com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform
								.hasFusion( hero, com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechPet.TYPE_GIANT )
							|| com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills
								.omniAllSkills( hero )); //全能模块+4：无视合成获得全部技能
			case SELF_DESTRUCT:
				//自爆（2026-11-27）：机甲形态 + 自爆天赋≥1；无消耗无冷却
				return hero.subClass == HeroSubClass.ENGINEER_MECHANIC
						&& com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm.isMecha( hero )
						&& hero.pointsInTalent( com.shatteredpixel.shatteredpixeldungeon.actors.hero
								.Talent.EN_SELF_DESTRUCT ) > 0;
			case ORBITAL_CANNON:
				//轨道炮（2026-11-27）：机甲形态 + 轨道炮天赋≥1（冷却 120）
				return hero.subClass == HeroSubClass.ENGINEER_MECHANIC
						&& com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm.isMecha( hero )
						&& hero.pointsInTalent( com.shatteredpixel.shatteredpixeldungeon.actors.hero
								.Talent.EN_ORBITAL_CANNON ) > 0;
			default:
				return false;
		}
	}

	/** 机甲残骸自爆倒计时是否进行中（残骸为独立实体，按地牢实体遍历）。 */
	private static boolean mechaHullCountdownActive( Hero hero ){
		if (Dungeon.level == null) return false;
		for (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m : Dungeon.level.mobs){
			if (m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSelfDestructAlly){
				return m.isAlive();
			}
		}
		return false;
	}

	//天赋效果是否处于「开启/激活」状态（决定周边呼吸光晕）
	private boolean isActive( Hero hero ){
		switch (kind){
			case SHADOW_STEP:
				ShadowStep ss = hero.buff( ShadowStep.class );
				return ss != null && ss.armed();
			case BLINK:
				return hero.buff( ZealotTalentFuncs.BlinkBuff.class ) != null;
			case PARRY:
				return hero.buff( ParryStanceBuff.class ) != null;
			case FLIGHT:
				return hero.buff( Levitation.class ) != null;
			case LEAP_SLASH:
				return false;
			case FORMATION:
				return com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs
						.isFormationGuarding( hero );
			case RIDE_SWORD:
				return hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
						.JianXianTalentFuncs.RideSwordBuff.class ) != null;
			case MAGIC_CIRCLE:
				return hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs
						.MagicCircleBuff.class ) != null;
			case KARATE_THIRST:
				return hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.legend.KarateSkills
						.KarateThirstBuff.class ) != null;
			case KARATE_SLAM:
				return false;
			case MECHA_TRANSFORM:
				//变身中：呼吸灯由 MorphForm 状态驱动（这里不重复）
				return false;
			case PHASE_SLASH:
				return hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.engineer
						.MechaSkills.PhaseSlashCharged.class ) != null;
			case CLUSTER_ROCKET:
				return hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.engineer
						.MechaSkills.RocketPending.class ) != null;
			case DOOM_BARRAGE:
			case EARTH_THROW:
				return false;
			case SELF_DESTRUCT:
				//残骸倒计时期间：红色呼吸灯提示即将爆炸（残骸是实体，按 mobs 遍历）
				return mechaHullCountdownActive( hero );
			case ORBITAL_CANNON:
				//轨道炮标记进行中：呼吸灯提示待爆破
				return hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.engineer
						.MechaSkills.OrbitalStrikeTracker.class ) != null;
			default:
				return false;
		}
	}

	//剩余冷却回合（0 = 没在冷却）。四种键各有自己的冷却 Buff，统一在这里读
	private float cooldownTurns( Hero hero ){
		switch (kind){
			case SHADOW_STEP:
				ShadowStep ss = hero.buff( ShadowStep.class );
				return ss == null ? 0f : ss.cooldownTurns();
			case BLINK:
				ZealotTalentFuncs.BlinkCooldown cd = hero.buff( ZealotTalentFuncs.BlinkCooldown.class );
				return cd == null ? 0f : cd.visualcooldown();
			case PARRY:
				ParryCooldownBuff pcd = hero.buff( ParryCooldownBuff.class );
				return pcd == null ? 0f : pcd.visualcooldown();
			case FLIGHT:
				ElfTalentFuncs.ElfFlightCooldown fcd = hero.buff( ElfTalentFuncs.ElfFlightCooldown.class );
				return fcd == null ? 0f : fcd.visualcooldown();
			case LEAP_SLASH:
				com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs.StepSlashCooldown
						scd = hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
								.JianXianTalentFuncs.StepSlashCooldown.class );
				return scd == null ? 0f : scd.visualcooldown();
			case FORMATION:
				com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs.FormationCooldown
						formationCd = hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
								.JianXianTalentFuncs.FormationCooldown.class );
				return formationCd == null ? 0f : formationCd.visualcooldown();
			case RIDE_SWORD:
				com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs.RideSwordCooldown
						rcd = hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.jianxian
								.JianXianTalentFuncs.RideSwordCooldown.class );
				return rcd == null ? 0f : rcd.visualcooldown();
			case MAGIC_CIRCLE:
				com.shatteredpixel.shatteredpixeldungeon.actors.mage.EvilMageFuncs.MagicCircleCooldown
						mcc = hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.mage
								.EvilMageFuncs.MagicCircleCooldown.class );
				return mcc == null ? 0f : mcc.visualcooldown();
			case KARATE_THIRST:
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.KarateSkills.KarateThirstCooldown
						tcd = hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.legend
								.KarateSkills.KarateThirstCooldown.class );
				return tcd == null ? 0f : tcd.visualcooldown();
			case KARATE_SLAM:
				com.shatteredpixel.shatteredpixeldungeon.actors.legend.KarateSkills.KarateSlamCooldown
						kscd = hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.legend
								.KarateSkills.KarateSlamCooldown.class );
				return kscd == null ? 0f : kscd.visualcooldown();
			case MECHA_TRANSFORM:
				com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform.TransformCooldown
						mcd = hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.engineer
								.MechaTransform.TransformCooldown.class );
				return mcd == null ? 0f : mcd.visualcooldown();
			case PHASE_SLASH:
				com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.PhaseSlashCooldown
						pscd = hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.engineer
								.MechaSkills.PhaseSlashCooldown.class );
				return pscd == null ? 0f : pscd.visualcooldown();
			case CLUSTER_ROCKET:
				com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.ClusterRocketCooldown
						crcd = hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.engineer
								.MechaSkills.ClusterRocketCooldown.class );
				return crcd == null ? 0f : crcd.visualcooldown();
			case DOOM_BARRAGE:
				com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.DoomBarrageCooldown
						dbcd = hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.engineer
								.MechaSkills.DoomBarrageCooldown.class );
				return dbcd == null ? 0f : dbcd.visualcooldown();
			case EARTH_THROW:
				com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.EarthThrowCooldown
						etcd = hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.engineer
								.MechaSkills.EarthThrowCooldown.class );
				return etcd == null ? 0f : etcd.visualcooldown();
			case SELF_DESTRUCT:
				return 0f; //无冷却（无消耗）
			case ORBITAL_CANNON:
				com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaSkills.OrbitalCannonCooldown
						occd = hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.engineer
								.MechaSkills.OrbitalCannonCooldown.class );
				return occd == null ? 0f : occd.visualcooldown();
			default:
				return 0f;
		}
	}

	//==================== 长按自由摆放：实现（2026-10-14 新增）====================

	/**
	 * 按当前 uiCamera 尺寸把比例坐标换算成实际位置并落位。
	 * <p>
	 * ★2026-10-24 修复：本引擎的 {@link com.watabou.noosa.Group} 只负责收集子节点、
	 * **不对子节点做父级平移**（见 Group.draw()/Component.left()），所有控件坐标都直接是
	 * 所在相机（这里是 uiCamera）的坐标。因此按钮 x/y 本身就是 uiCamera 绝对坐标，
	 * 比例 ↔ 绝对坐标之间**只需按屏幕尺寸换算，不能再叠加工具栏原点**。
	 *
	 * @return true = 位置已由自定义位置接管（Toolbar 不要再自动竖排）；
	 *         false = 本帧走默认竖排（没自定义，或该分辨率下换算出的位置非法）
	 */
	public boolean applyCustomPos(){
		if (held != null) return true;			//长按/拖动中：位置归拖动逻辑，别自动排版
		int k = kind.ordinal();
		if (!posSet[k]) return false;

		if (PixelScene.uiCamera == null || PixelScene.uiCamera.width <= 0f || PixelScene.uiCamera.height <= 0f){
			return false;
		}
		//存档里存的是「uiCamera 绝对坐标」下的按钮中心比例：还原成左上角绝对坐标
		float px = Math.round( posNx[k] * PixelScene.uiCamera.width  - WIDTH  / 2f );
		float py = Math.round( posNy[k] * PixelScene.uiCamera.height - HEIGHT / 2f );
		if (!isPosValid( px, py )) return false;	//当前分辨率/界面尺寸下会被 UI 压住或出屏 → 本次走默认
		setPos( px, py );
		return true;
	}

	/** 新开一局：清空全部自定义位置（Dungeon.init 调用） */
	public static void resetPositions(){
		for (int i = 0; i < SLOTS; i++){
			posSet[i] = false;
			posNx[i]  = 0f;
			posNy[i]  = 0f;
		}
	}

	/** 存档写出：把 4 个槽打包（Dungeon.saveGameBundle 调用） */
	public static Bundle savePositions(){
		Bundle b = new Bundle();
		for (int i = 0; i < SLOTS; i++){
			b.put( "set" + i, posSet[i] );
			b.put( "nx" + i, posNx[i] );
			b.put( "ny" + i, posNy[i] );
		}
		return b;
	}

	/**
	 * 存档读入（Dungeon.restoreFromBundle 调用）。
	 * 老存档没有这一段 → 保持默认（与改动前行为一致）；坏值（越界）忽略该槽，全程不抛异常。
	 */
	public static void restorePositions( Bundle bundle ){
		resetPositions();
		if (bundle == null || bundle.isNull()) return;
		for (int i = 0; i < SLOTS; i++){
			if (!bundle.contains( "set" + i ) || !bundle.getBoolean( "set" + i )) continue;
			float nx = bundle.getFloat( "nx" + i );
			float ny = bundle.getFloat( "ny" + i );
			if (nx < 0f || nx > 1f || ny < 0f || ny > 1f) continue;
			posSet[i] = true;
			posNx[i]  = nx;
			posNy[i]  = ny;
		}
	}

	/** 是否允许开始一次长按（按钮可见、英雄在场、且当前就在游戏场景里） */
	private boolean canStartHold(){
		Hero hero = Dungeon.hero;
		return visible && active
				&& hero != null && hero.isAlive()
				&& !SpectatorMode.active
				&& Game.scene() instanceof GameScene;
	}

	/** 按下：记下指针、抓取偏移与拖动前位置，开始计时 */
	private void startHold( PointerEvent event ){
		held = event;
		holdTime = 0f;
		armed = false;
		valid = true;
		dragStartX = x;
		dragStartY = y;
		Camera cam = camera();
		if (cam != null && event.current != null){
			PointF p = cam.screenToCamera( (int)event.current.x, (int)event.current.y );
			grabOffX = x - p.x;
			grabOffY = y - p.y;
		} else {
			grabOffX = 0f;
			grabOffY = 0f;
		}
		flash = 0f;		//长按期间别让就绪闪光搅局
	}

	/**
	 * 抬手/取消：落点分三类（DESIGN §六.1）——
	 * ① 落在底部工具栏带内 = 「回家」：清掉本槽自定义位置，回到默认竖排；
	 * ② 合法落点 = 落位并写档；③ 其余（其它禁区/出屏）或被取消 = 回弹到拖动前位置，不改自定义状态。
	 * <p>
	 * ★2026-10-20 修复：原判定顺序是「先看 wasValid 再看工具带」，但工具栏带**本身就列在
	 * {@link GameScene#talentForbiddenRects()} 里**，带内 isPosValid 恒为 false → 「回家」分支永远走不到
	 * （死代码），且带内松手会误判非法而回弹。改为：先判「回家」带 → 再判合法性 → 否则回弹。
	 */
	private void endHold( boolean up ){
		boolean wasArmed = armed;
		float nx = x, ny = y;

		if (wasArmed && up && held != null && held.current != null){
			//松手那一下也算上：最后一点位移别吞掉（与花园箱子同款）
			Camera cam = camera();
			if (cam != null){
				PointF p = cam.screenToCamera( (int)held.current.x, (int)held.current.y );
				nx = clampX( Math.round( p.x + grabOffX ) );
				ny = clampY( Math.round( p.y + grabOffY ) );
				setPos( nx, ny );
			}
		}

		held = null;
		armed = false;
		holdTime = 0f;
		valid = true;
		hideBar();

		if (!wasArmed) return;		//未满 3s：取消，位置不变、也不触发技能

		if (!up){
			//被取消（切后台等）：不落位、不写档，位置摆回拖动前
			setPos( dragStartX, dragStartY );
			return;
		}

		if (overToolbarBand( nx, ny )){
			clearCustomPos();					//① 拖回底部工具栏那一带松手 = 「回家」：恢复默认竖排
		} else if (isPosValid( nx, ny )){
			commitCustomPos( nx, ny );			//② 合法落点：落位并写档
		} else {
			setPos( dragStartX, dragStartY );	//③ 非法落点：回弹，不改变自定义状态
		}
	}

	/** 作废进行中的长按（按钮不可见 / 场景切换） */
	private void abortHold(){
		held = null;
		armed = false;
		holdTime = 0f;
		valid = true;
		hideBar();
	}

	/** 长按计时：1s 起显示进度条，3s 起进入拖动；拖动期间跟随手指并实时判合法性 */
	private void tickHold(){
		if (held == null){
			hideBar();
			return;
		}

		holdTime += Game.elapsed;

		if (!armed && holdTime >= HOLD_TO_DRAG){
			armed = true;						//满 3s：进入可拖，进度条转为「状态条」
			valid = isPosValid( x, y ) || overToolbarBand( x, y );	//「回家」带也算合法落点
			Sample.INSTANCE.play( Assets.Sounds.CLICK );
			if (SPDSettings.vibration()) Game.vibrate( 50 );
		}

		if (armed){
			//跟随手指：screenToCamera 拿到 uiCamera 绝对坐标；按钮 x/y 同为 uiCamera 绝对坐标
			//（本引擎 Group 不做父级平移），所以「手指绝对坐标 + 按下时记下的抓取偏移」直接就是按钮新位置
			Camera cam = camera();
			if (cam != null && held.current != null){
				PointF p = cam.screenToCamera( (int)held.current.x, (int)held.current.y );
				setPos( clampX( Math.round( p.x + grabOffX ) ), clampY( Math.round( p.y + grabOffY ) ) );
			}
			valid = isPosValid( x, y ) || overToolbarBand( x, y );	//「回家」带也算合法落点
			showBar( valid ? GOLD_MAIN : INVALID_COLOR, 1f );	//状态条：满条，合法金 / 非法红
		} else if (holdTime >= HOLD_BAR_AT){
			//1s 出现进度条：此时已填 1/3（总时长 3s 从按下算）
			showBar( GOLD_MAIN, Math.min( 1f, holdTime / HOLD_TO_DRAG ) );
		} else {
			hideBar();
		}
	}

	/**
	 * 当前位置是否合法：不出屏、留边、且与任何 UI 禁区都不相交。
	 * <p>
	 * 入参 px/py 就是按钮的 x/y。★2026-10-24 修复：本引擎 Group 不做父级平移，
	 * 控件 x/y 与 {@link GameScene#talentForbiddenRects()} 的禁区同为 uiCamera 绝对坐标，
	 * 直接比较即可（10-20 那版额外叠加了工具栏原点，属重复偏移，会把按钮夹到屏幕顶部）。
	 */
	private boolean isPosValid( float px, float py ){
		if (PixelScene.uiCamera == null) return false;
		float l = px - EDGE_PAD, t = py - EDGE_PAD;
		float r = px + WIDTH + EDGE_PAD, b = py + HEIGHT + EDGE_PAD;
		if (l < 0f || t < 0f || r > PixelScene.uiCamera.width || b > PixelScene.uiCamera.height) return false;

		ArrayList<RectF> zones = GameScene.talentForbiddenRects();
		for (RectF z : zones){
			if (r > z.left && l < z.right && b > z.top && t < z.bottom) return false;
		}
		return true;
	}

	/**
	 * 落点是否落在底部工具栏那一带 —— 即「回家」区。
	 * <p>
	 * 该带**同时**被列在 {@link GameScene#talentForbiddenRects()} 里，所以 isPosValid 在带内恒为 false；
	 * 但它是合法落点（= 恢复默认竖排，DESIGN §六.1），故这里单独判一次，让状态条在带内仍显示金色。
	 * px/py 与 band 同为 uiCamera 绝对坐标（2026-10-24 修正）。
	 */
	private boolean overToolbarBand( float px, float py ){
		RectF band = GameScene.talentToolbarBand();
		if (band == null) return false;
		return px < band.right && px + WIDTH > band.left
				&& py < band.bottom && py + HEIGHT > band.top;
	}

	/** 夹进屏幕内（uiCamera 绝对坐标下留 EDGE_PAD 边距） */
	private float clampX( float px ){
		if (PixelScene.uiCamera == null) return px;
		return Math.max( EDGE_PAD, Math.min( PixelScene.uiCamera.width - WIDTH - EDGE_PAD, px ) );
	}

	private float clampY( float py ){
		if (PixelScene.uiCamera == null) return py;
		return Math.max( EDGE_PAD, Math.min( PixelScene.uiCamera.height - HEIGHT - EDGE_PAD, py ) );
	}

	/** 落位：把「中心点比例坐标」写进本槽，之后由 Toolbar 每帧按比例换算（换分辨率不跑位） */
	private void commitCustomPos( float px, float py ){
		if (PixelScene.uiCamera == null || PixelScene.uiCamera.width <= 0f || PixelScene.uiCamera.height <= 0f) return;
		int k = kind.ordinal();
		posSet[k] = true;
		posNx[k]  = (px + WIDTH  / 2f) / PixelScene.uiCamera.width;
		posNy[k]  = (py + HEIGHT / 2f) / PixelScene.uiCamera.height;
		setPos( px, py );
	}

	/** 清除本槽的自定义位置 → 下一帧由 Toolbar 排回默认竖排 */
	private void clearCustomPos(){
		int k = kind.ordinal();
		posSet[k] = false;
		posNx[k]  = 0f;
		posNy[k]  = 0f;
	}

	/** 进度条 / 状态条：fillFrac = 填充比例（0~1）；拖动期间恒为 1，只换颜色 */
	private void showBar( int color, float fillFrac ){
		float by = y - BAR_GAP - BAR_H;
		barBg.x = x;
		barBg.y = by;
		barBg.size( WIDTH, BAR_H );
		barBg.visible = true;

		barFill.color( color );
		barFill.x = x;
		barFill.y = by;
		barFill.size( Math.max( 0f, WIDTH * fillFrac ), BAR_H );
		barFill.visible = true;
	}

	/** 收起进度条 */
	private void hideBar(){
		if (barBg != null) barBg.visible = false;
		if (barFill != null) barFill.visible = false;
	}

	@Override
	public synchronized void destroy(){
		PointerEvent.removePointerListener( dragListener );
		held = null;
		super.destroy();
	}
}
