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

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Daze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hex;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Momentum;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.GuidingLight;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ArmoredStatue;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Statue;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MirrorImage;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PrismaticImage;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Stone;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfAccuracy;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEvasion;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.FerretTuft;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Quarterstaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Scimitar;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.RenderedText;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;
import com.watabou.utils.SparseArray;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;

public class FloatingText extends RenderedTextBlock {

	private static final float LIFESPAN	= 1f;
	private static final float DISTANCE	= DungeonTilemap.SIZE;

	//暴击飘字：0~120ms 弹出 → 120~560ms 弹簧式上飘并放大 → 560~800ms 缩小并淡出
	private static final float CRIT_LIFESPAN	= 0.8f;
	private static final float CRIT_POP		= 0.12f;
	private static final float CRIT_FLOAT	= 0.44f;
	private static final float CRIT_FADE	= 0.24f;
	private static final float CRIT_RISE	= DungeonTilemap.SIZE * 1.5f;

	public static final int ICON_WIDTH = 7;
	public static final int ICON_HEIGHT = 8;
	public static TextureFilm iconFilm = new TextureFilm( Assets.Effects.TEXT_ICONS, ICON_WIDTH, ICON_HEIGHT );

	public static int NO_ICON   = -1;

	//combat damage icons
	public static int PHYS_DMG          = 0;
	public static int PHYS_DMG_NO_BLOCK = 1;
	public static int MAGIC_DMG         = 2;
	public static int PICK_DMG          = 3;
	//暴击标记（参考 Warped Pixel Dungeon：伤害统计页的暴击红叉）
	public static int CRIT              = 4;

	//debuff/dot damage icons
	public static int HUNGER    = 5;
	public static int BURNING   = 6;
	public static int SHOCKING  = 7;
	public static int FROST     = 8;
	public static int WATER     = 9;
	public static int BLEEDING  = 10;
	public static int TOXIC     = 11;
	public static int CORROSION = 12;
	public static int POISON    = 13;
	public static int OOZE      = 14;
	public static int DEFERRED  = 15;
	public static int CORRUPTION= 16;
	public static int AMULET    = 17;

	//positive icons
	public static int HEALING   = 18;
	public static int SHIELDING = 19;
	public static int EXPERIENCE= 20;
	public static int STRENGTH  = 21;

	//currency icons
	public static int GOLD      = 23;
	public static int ENERGY    = 24;

	//hit reason icons
	public static int HIT_WEP   = 36;
	public static int HIT_ARM   = 37;
	public static int HIT_BLS   = 38;
	public static int HIT_HEX   = 39;
	public static int HIT_DAZE  = 40;
	public static int HIT_ACC   = 41;
	public static int HIT_EVA   = 42;
	public static int HIT_LIQ   = 43;
	public static int HIT_DANCE = 44;
	public static int HIT_SUPR  = 45;
	public static int HIT_PRES  = 46;
	public static int HIT_MOMEN = 47;

	//extra row for hit icons that are armor-piercing

	//miss reason icons
	public static int MISS_WEP  = 72;
	public static int MISS_ARM  = 73;
	public static int MISS_BLS  = 74;
	public static int MISS_HEX  = 75;
	public static int MISS_DAZE = 76;
	public static int MISS_ACC  = 77;
	public static int MISS_EVA  = 78;
	public static int MISS_LIQ  = 79;
	public static int MISS_DEF  = 80;
	public static int MISS_TUFT = 81;
	public static int MISS_RUN  = 82;

	private Image icon;
	private boolean iconLeft;

	private float timeLeft;

	//伤害显示模式动画：0=普通（默认），1=暴击，2=RPG，3=掉落式
	private static final int ANIM_NORMAL = 0;
	private static final int ANIM_CRIT   = 1;
	private static final int ANIM_RPG    = 2;
	private static final int ANIM_DROP   = 3;

	//RPG 飘字：出现+放大往上飘 1s，随后 0.3s 淡出，总时长 1.3s
	private static final float RPG_LIFESPAN	= 1.3f;
	private static final float RPG_POP		= 0.15f;
	private static final float RPG_FLOAT	= 0.85f;
	private static final float RPG_FADE		= 0.3f;
	private static final float RPG_RISE		= DungeonTilemap.SIZE * 1.3f;
	//RPG 放大比例：伤害越高放大越多（1 伤害=1.0 倍，≥50 伤害=1.7 倍封顶）
	private static final float RPG_SCALE_MAX = 1.7f;
	private static final float RPG_SCALE_DMG = 50f;
	//RPG 同格多段伤害散布：黄金角螺旋 + 面积填充（越晚的数字越靠外），避免多段数字挤在同一半径环上
	//半径受 0.5 格硬上限约束：整体介于「原版小范围(0.21~0.35)」与「初版过大(0.45~1.30)」之间
	private static final float RPG_OFFSET_MIN	= DungeonTilemap.SIZE * 0.24f;   //最靠近目标的一段
	private static final float RPG_OFFSET_MAX	= DungeonTilemap.SIZE * 0.50f;   //离目标不超过 0.5 格
	private static final int   RPG_OFFSET_STEPS	= 5;                             //铺满所需的段数（超出后停在 MAX）
	//RPG 同格飘字序号（按黄金角散布，key=-1 时不计数）
	private static final SparseArray<Integer> rpgSeq = new SparseArray<>();

	//掉落式飘字：随机方向抛出 → 明显抛物线 → 落到低于起点处 → 反弹数次 → 静止后 1s 缓慢淡出
	private static final float DROP_GRAVITY		= DungeonTilemap.SIZE * 20f;
	private static final float DROP_LAUNCH_MIN	= DungeonTilemap.SIZE * 6.5f;   //上抛初速度下限
	private static final float DROP_LAUNCH_MAX	= DungeonTilemap.SIZE * 8f;     //上抛初速度上限（多段伤害随机）
	private static final float DROP_VX_MAX		= DungeonTilemap.SIZE * 1.5f;   //水平初速度上限（方向随机）
	private static final float DROP_FALL_EXTRA	= DungeonTilemap.SIZE * 0.9f;   //落点低于起点的高度（落得更远）
	private static final float DROP_BOUNCE		= 0.35f;
	private static final int   DROP_MAX_BOUNCES	= 2;
	private static final float DROP_FADE		= 1f;

	//伤害飘字状态：动画模式、伤害数值、基础缩放、底部中心锚点
	private int animMode = ANIM_NORMAL;
	private int damageValue = 0;
	private float baseZoom = 1f;
	private float anchorX, anchorY;

	//掉落式物理状态
	private float dropOffsetX, dropOffsetY, dropVx, dropVy;
	private int dropBounces;
	private boolean dropLanded;
	private float fadeLeft;

	private int key = -1;

	private static final SparseArray<ArrayList<FloatingText>> stacks = new SparseArray<>();
	
	public FloatingText() {
		super(9*PixelScene.defaultZoom);
		setHightlighting(false);
	}
	
	@Override
	public void update() {
		super.update();

		//掉落式：时长由物理模拟自行控制（落地后淡出），不走通用倒计时
		if (animMode == ANIM_DROP) {
			updateDrop();
			return;
		}
		
		if (timeLeft >= 0) {
			if ((timeLeft -= Game.elapsed) <= 0) {
				kill();
			} else if (animMode == ANIM_CRIT) {
				updateCrit();
			} else if (animMode == ANIM_RPG) {
				updateRpg();
			} else {
				float p = timeLeft / LIFESPAN;
				alpha( p > 0.5f ? 1 : p * 2 );
				
				float yMove = (DISTANCE / LIFESPAN) * Game.elapsed;
				y -= yMove;
				for (RenderedText t : words){
					t.y -= yMove;
				}

				if (icon != null){
					icon.alpha(p > 0.5f ? 1 : p * 2);
					icon.y -= yMove;
				}
			}
		}
	}

	//暴击飘字动画：弹出 → 弹簧式上飘放大 → 缩小淡出
	private void updateCrit(){
		float elapsed = CRIT_LIFESPAN - timeLeft;

		float s, a, rise;
		if (elapsed < CRIT_POP){
			//弹出：从很小迅速放大到 1.25，透明度快速拉满
			float k = elapsed / CRIT_POP;
			k = 1f - (1f - k) * (1f - k);
			s = 0.10f + (1.25f - 0.10f) * k;
			a = Math.min(1f, k * 1.6f);
			rise = 0f;
		} else if (elapsed < CRIT_POP + CRIT_FLOAT){
			//上飘 + 弹簧式放大：围绕 1.34 过冲回弹
			float k = (elapsed - CRIT_POP) / CRIT_FLOAT;
			float damp = (float)(Math.exp(-5f * k) * Math.cos(8f * k));
			s = 1.34f - 0.07f * damp;
			a = 1f;
			rise = CRIT_RISE * k;
		} else {
			//缩小 + 淡出
			float k = (elapsed - CRIT_POP - CRIT_FLOAT) / CRIT_FADE;
			if (k > 1f) k = 1f;
			s = 1.34f + (0.55f - 1.34f) * k;
			a = 1f - k;
			rise = CRIT_RISE * (1f + 0.35f * k);
		}

		if (s < 0.05f) s = 0.05f;
		if (a < 0f) a = 0f;

		zoom( baseZoom * s );
		alpha( a );
		if (icon != null){
			icon.scale.set( s, s );
			icon.alpha( a );
		}

		//保持底部中心锚定，随放大向上生长；rise 控制整体上飘
		setPos(
			PixelScene.align( Camera.main, anchorX - width() / 2f ),
			PixelScene.align( Camera.main, anchorY - height() - rise )
		);
	}

	//RPG 飘字动画：出现并放大 → 往上飘（伤害越高放大越多）→ 淡出
	private void updateRpg(){
		float elapsed = RPG_LIFESPAN - timeLeft;

		//目标缩放：随伤害数值增大（1.0 ~ 1.7 倍）
		float target = 1f + Math.min( damageValue / RPG_SCALE_DMG, 1f ) * (RPG_SCALE_MAX - 1f);

		float s, a, rise;
		if (elapsed < RPG_POP){
			//出现：从小迅速放大，透明度快速拉满
			float k = elapsed / RPG_POP;
			k = 1f - (1f - k) * (1f - k);
			s = 0.3f + (target - 0.3f) * k;
			a = Math.min( 1f, k * 1.8f );
			rise = 0f;
		} else if (elapsed < RPG_POP + RPG_FLOAT){
			//放大到目标并上飘
			float k = (elapsed - RPG_POP) / RPG_FLOAT;
			s = target * (0.9f + 0.1f * k);
			a = 1f;
			rise = RPG_RISE * k;
		} else {
			//淡出
			float k = (elapsed - RPG_POP - RPG_FLOAT) / RPG_FADE;
			if (k > 1f) k = 1f;
			s = target * (1f - 0.2f * k);
			a = 1f - k;
			rise = RPG_RISE * (1f + 0.2f * k);
		}

		if (s < 0.05f) s = 0.05f;
		if (a < 0f) a = 0f;

		zoom( baseZoom * s );
		alpha( a );
		if (icon != null){
			icon.scale.set( s, s );
			icon.alpha( a );
		}

		//保持底部中心锚定，随放大向上生长
		setPos(
			PixelScene.align( Camera.main, anchorX - width() / 2f ),
			PixelScene.align( Camera.main, anchorY - height() - rise )
		);
	}

	//掉落式动画：抛物线抛出 → 落到起点下方 → 反弹数次 → 静止后缓慢淡出
	private void updateDrop(){
		if (dropLanded){
			//彻底落地后缓慢淡出
			fadeLeft -= Game.elapsed;
			if (fadeLeft <= 0f){
				kill();
				return;
			}
			float a = fadeLeft / DROP_FADE;
			alpha( a );
			if (icon != null) icon.alpha( a );
			relocate();
			return;
		}

		//重力模拟（向上为正），同时保留水平速度形成明显抛物线
		dropVy -= DROP_GRAVITY * Game.elapsed;
		dropOffsetY += dropVy * Game.elapsed;
		dropOffsetX += dropVx * Game.elapsed;

		//落点低于起点 DROP_FALL_EXTRA（落得更远），触底后反弹
		if (dropOffsetY <= -DROP_FALL_EXTRA && dropVy < 0f){
			dropOffsetY = -DROP_FALL_EXTRA;
			dropVy = -dropVy * DROP_BOUNCE;
			dropVx *= 0.6f;
			dropBounces++;
			if (dropBounces >= DROP_MAX_BOUNCES || dropVy < DROP_GRAVITY * 0.06f){
				dropLanded = true;
				dropVy = 0f;
				dropVx = 0f;
				fadeLeft = DROP_FADE;
			}
		}

		alpha( 1f );
		if (icon != null) icon.alpha( 1f );
		relocate();
	}

	//按当前锚点与偏移重新定位（底部中心锚定）
	private void relocate(){
		setPos(
			PixelScene.align( Camera.main, anchorX + dropOffsetX - width() / 2f),
			PixelScene.align( Camera.main, anchorY - height() - dropOffsetY )
		);
	}

	//RPG：在目标附近按黄金角螺旋逐段向外扩散，避免同格多段伤害数字重叠
	private void applyRpgOffset(){
		int seq = 0;
		if (key != -1){
			Integer s = rpgSeq.get( key );
			seq = s == null ? 0 : s;
			rpgSeq.put( key, seq + 1 );
		}
		float angle = seq * 2.399963f;
		//面积填充：半径按 sqrt 缓慢逼近上限 —— 数字越多越铺满 0.5 格圆盘，不会全挤在同一半径环上
		float t = Math.min( seq, RPG_OFFSET_STEPS ) / (float)RPG_OFFSET_STEPS;
		float radius = RPG_OFFSET_MIN + (RPG_OFFSET_MAX - RPG_OFFSET_MIN) * (float)Math.sqrt( t );
		anchorX += (float)Math.cos( angle ) * radius;
		anchorY += (float)Math.sin( angle ) * radius * 0.7f;
	}

	@Override
	protected synchronized void layout() {
		super.layout();
		if (icon != null){
			if (iconLeft){
				icon.x = left();
			} else {
				icon.x = left() + width() - icon.width();
			}
			icon.x = PixelScene.align(Camera.main, icon.x);
			icon.y = PixelScene.align(Camera.main, top());
		}
	}

	@Override
	public float width() {
		float width = super.width();
		if (icon != null){
			width += icon.width()-0.5f;
		}
		return width;
	}

	@Override
	public void kill() {
		if (key != -1) {
			if (animMode == ANIM_RPG) {
				//RPG 飘字：递减同格散布序号
				Integer s = rpgSeq.get( key );
				if (s != null) {
					if (s <= 1) rpgSeq.remove( key );
					else rpgSeq.put( key, s - 1 );
				}
			} else {
				synchronized (stacks) {
					ArrayList<FloatingText> stack = stacks.get( key );
					if (stack != null) stack.remove( this );
				}
			}
			key = -1;
		}
		super.kill();
	}
	
	@Override
	public void destroy() {
		kill();
		super.destroy();
	}
	
	public void reset( float x, float y, String text, int color, int iconIdx, boolean left ) {
		reset( x, y, text, color, iconIdx, left, false );
	}

	public void reset( float x, float y, String text, int color, int iconIdx, boolean left, boolean crit ) {
		animMode = crit ? ANIM_CRIT : ANIM_NORMAL;
		damageValue = 0;

		resetCommon( x, y, text, color, iconIdx, left );

		timeLeft = crit ? CRIT_LIFESPAN : LIFESPAN;
	}

	//伤害显示模式飘字（1=RPG，2=掉落式）
	public void reset( float x, float y, String text, int color, int iconIdx, boolean left, int damageMode, int dmgValue ) {
		animMode = (damageMode == 1) ? ANIM_RPG : ANIM_DROP;
		damageValue = dmgValue;

		resetCommon( x, y, text, color, iconIdx, left );

		if (animMode == ANIM_RPG) {
			//目标附近随机偏移，避免同格飘字重叠
			applyRpgOffset();
			relocate();
			timeLeft = RPG_LIFESPAN;
		} else {
			//掉落式：随机方向 + 随机力度抛出，形成明显抛物线并落到更低处
			dropOffsetX = 0f;
			dropOffsetY = 0f;
			dropVx = Random.Float( DROP_VX_MAX ) * (Random.Int(2) == 0 ? -1f : 1f);
			dropVy = Random.Float( DROP_LAUNCH_MIN, DROP_LAUNCH_MAX );
			dropBounces = 0;
			dropLanded = false;
			fadeLeft = DROP_FADE;
			timeLeft = -1f;
			relocate();
		}
	}

	//公共初始化：文字、颜色、图标、锚点与初始定位
	private void resetCommon( float x, float y, String text, int color, int iconIdx, boolean left ) {

		revive();

		//清空上一轮（可能是掉落式）残留的偏移，避免初始定位偏移
		dropOffsetX = 0f;
		dropOffsetY = 0f;

		baseZoom = 1 / (float)PixelScene.defaultZoom;
		zoom( baseZoom );

		text( text );
		hardlight( color );

		if (iconIdx != NO_ICON){
			icon = new Image( Assets.Effects.TEXT_ICONS);
			icon.frame(iconFilm.get(iconIdx));
			add(icon);
			iconLeft = left;
			if (iconLeft){
				align(RIGHT_ALIGN);
			}
		} else {
			icon = null;
		}

		anchorX = x;
		anchorY = y;

		relocate();
	}
	
	/* STATIC METHODS */

	public static void show( float x, float y, String text, int color) {
		show(x, y, -1, text, color, -1, false);
	}
	
	public static void show( float x, float y, int key, String text, int color) {
		show(x, y, key, text, color, -1, false);
	}
	
	public static void show( float x, float y, int key, String text, int color, int iconIdx, boolean left ) {
		show(x, y, key, text, color, iconIdx, left, false);
	}
	
	public static void show( float x, float y, int key, String text, int color, int iconIdx, boolean left, boolean crit ) {
		Game.runOnRenderThread(new Callback() {
			@Override
			public void call() {
				FloatingText txt = GameScene.status();
				if (txt != null){
					txt.reset(x, y, text, color, iconIdx, left, crit);
					if (key != -1) push(txt, key);
				}
			}
		});
	}

	//伤害显示模式专用：按设置选择 RPG / 掉落式动画（key 仅 RPG 用于同格散布计数）
	public static void showDamageMode( float x, float y, int key, String text, int color, int iconIdx, boolean left, int damageMode, int dmgValue ) {
		Game.runOnRenderThread(new Callback() {
			@Override
			public void call() {
				FloatingText txt = GameScene.status();
				if (txt != null){
					txt.key = key;
					txt.reset(x, y, text, color, iconIdx, left, damageMode, dmgValue);
				}
			}
		});
	}
	
	private static void push( FloatingText txt, int key ) {
		
		synchronized (stacks) {
			txt.key = key;
			
			ArrayList<FloatingText> stack = stacks.get(key);
			if (stack == null) {
				stack = new ArrayList<>();
				stacks.put(key, stack);
			}
			
			if (stack.size() > 0) {
				FloatingText below = txt;
				int aboveIndex = stack.size() - 1;
				int numBelow = 0;
				while (aboveIndex >= 0) {
					numBelow++;
					FloatingText above = stack.get(aboveIndex);
					if (above.bottom() + 4 > below.top()) {
						above.setPos(above.left(), below.top() - above.height() - 4);

						//reduce remaining time on texts being nudged up, to prevent spam
						above.timeLeft = Math.min(above.timeLeft, LIFESPAN-(numBelow/5f));
						above.timeLeft = Math.max(above.timeLeft, 0);
						
						below = above;
						aboveIndex--;
					} else {
						break;
					}
				}
			}
			
			stack.add(txt);
		}
	}

	// *** These are for custom icons that show impact of effects on top of base acc/eve ***
	// This logic is honestly a mess. Rather than tracking these modifiers as we
	// perform acc/eva calculation, we check and 'unwind' the modifiers from the final rolls.
	// This results in a lot of duplicated logic/numbers and awkward workarounds.
	// It does work though... mostly.

	public static int getHitReasonIcon(Char attacker, float accRoll, Char defender, float defRoll){
		HashMap<Integer, Float> hitReasons = new HashMap<>();

		//go through some garunteed hit interactions first
		if (defRoll == 0 && defender.buff(GuidingLight.Illuminated.class) != null){
			return HIT_BLS;
		}
		if (accRoll == Char.INFINITE_ACCURACY && attacker.invisible > 0){
			return HIT_SUPR;
		}
		if (defRoll == 0 && defender instanceof Mob && ((Mob) defender).surprisedBy(attacker)){
			return HIT_SUPR;
		}
		if (accRoll == Char.INFINITE_ACCURACY
				&& attacker.buff(Talent.PreciseAssaultTracker.class) != null){
			return HIT_PRES;
		}

		KindOfWeapon wep = null;
		if (attacker instanceof Hero) wep = ((Hero) attacker).belongings.attackingWeapon();
		if (attacker instanceof MirrorImage) wep = Dungeon.hero.belongings.weapon();
		if (attacker instanceof Statue) wep = ((Statue)attacker).weapon();
		if (attacker instanceof DriedRose.GhostHero) wep = ((DriedRose.GhostHero)attacker).weapon();

		Armor arm = null;
		if (defender instanceof Hero) arm = ((Hero) defender).belongings.armor();
		if (defender instanceof PrismaticImage) arm = Dungeon.hero.belongings.armor();
		if (defender instanceof ArmoredStatue) arm = ((ArmoredStatue)defender).armor();
		if (defender instanceof DriedRose.GhostHero) arm = ((DriedRose.GhostHero)defender).armor();

		//one last check
		if (defRoll == 0 && arm != null && arm.hasGlyph(Stone.class, defender)){
			return HIT_ARM;
		}

		//accuracy boosts (always > 1)
		if (wep != null && wep.accuracyFactor(attacker, defender) > 1){
			hitReasons.put( HIT_WEP, wep.accuracyFactor(attacker, defender));
		}
		float blessBoost = 1; //a few different sources contribute to this icon
		if (attacker.buff(ChampionEnemy.class) != null
			&& attacker.buff(ChampionEnemy.class).evasionAndAccuracyFactor() > 1){
			blessBoost *= attacker.buff(ChampionEnemy.class).evasionAndAccuracyFactor();
		}
		if (attacker.buff(Bless.class) != null) blessBoost *= 1.25f;
		if (Dungeon.hero.heroClass != HeroClass.CLERIC
				&& Dungeon.hero.hasTalent(Talent.BLESS)
				&& attacker.alignment == Char.Alignment.ALLY){
			// + 3%/5%
			blessBoost *= 1.01f + 0.02f*Dungeon.hero.pointsInTalent(Talent.BLESS);
		}
		if (blessBoost > 1f) hitReasons.put(HIT_BLS, blessBoost);
		if (RingOfAccuracy.accuracyMultiplier(attacker) > 1)    hitReasons.put(HIT_ACC, RingOfAccuracy.accuracyMultiplier(attacker));
		if (attacker.buff(Scimitar.SwordDance.class) != null)   hitReasons.put(HIT_DANCE, 1.5f);
		if (!(wep instanceof MissileWeapon)) {
			if (attacker instanceof Hero && ((Hero) attacker).hasTalent(Talent.PRECISE_ASSAULT) && ((Hero) attacker).heroClass != HeroClass.DUELIST){
				hitReasons.put(HIT_PRES, 0.1f * Dungeon.hero.pointsInTalent(Talent.PRECISE_ASSAULT));
			}
			if (attacker.buff(Talent.PreciseAssaultTracker.class) != null){
				hitReasons.put(HIT_PRES, Dungeon.hero.pointsInTalent(Talent.PRECISE_ASSAULT) == 2 ? 5f : 2f);
			}
		} else {
			if (attacker.buff(Momentum.class) != null
					&& attacker.buff(Momentum.class).freerunning()
					&& ((Hero)attacker).hasTalent(Talent.PROJECTILE_MOMENTUM)) {
				hitReasons.put(HIT_MOMEN, 1f + ((Hero) attacker).pointsInTalent(Talent.PROJECTILE_MOMENTUM) / 2f);
			}
		}

		//evasion reductions (always < 1)
		if (defender.buff(Hex.class) != null)                   hitReasons.put(HIT_HEX, 0.8f);
		if (defender.buff(Daze.class) != null)                  hitReasons.put(HIT_DAZE, 0.5f);
		if (RingOfEvasion.evasionMultiplier(defender) < 1)      hitReasons.put(HIT_EVA, RingOfEvasion.evasionMultiplier(defender));
		if (arm != null && arm.evasionFactor(defender, 100) < 100) {
			//we express armor's normally flat evasion boost as a %, yes this is very awkward
			Armor.testingNoArmDefSkill = true;
			int baseDef = defender.defenseSkill(attacker);
			Armor.testingNoArmDefSkill = false;
			hitReasons.put(HIT_ARM, defender.defenseSkill(attacker)/(float)baseDef);
		}
		//hero specifically gets 1/2 eva when stunned, for mobs its a garunteed hit
		if (defender.paralysed > 0)  {
			if (defender instanceof Hero)   hitReasons.put(HIT_SUPR, 0.5f);
			else                            return HIT_SUPR;
		}

		//sort from largest modifier to smallest one
		ArrayList<Integer> sortedReasons = new ArrayList<>(hitReasons.keySet());
		Collections.sort(sortedReasons, new Comparator<Integer>() {
			@Override
			public int compare(Integer a, Integer b) {
				float a1 = hitReasons.get(a) >= 1f ? hitReasons.get(a) : 1 / hitReasons.get(a);
				float b1 = hitReasons.get(b) >= 1f ? hitReasons.get(b) : 1 / hitReasons.get(b);
				return (int)Math.signum(b1 - a1);
			}
		});

		for (Integer reason : sortedReasons){
			if (hitReasons.get(reason) >= 1f) {
				accRoll /= hitReasons.get(reason);
			} else {
				defRoll /= hitReasons.get(reason);
			}
			if (accRoll < defRoll){
				return reason;
			}
		}
		return -1;
	}

	public static int getMissReasonIcon(Char attacker, float accRoll, Char defender, float defRoll){
		HashMap<Integer, Float> missReasons = new HashMap<>();

		KindOfWeapon wep = null;
		if (attacker instanceof Hero) wep = ((Hero) attacker).belongings.attackingWeapon();
		if (attacker instanceof MirrorImage) wep = Dungeon.hero.belongings.weapon();
		if (attacker instanceof Statue) wep = ((Statue)attacker).weapon();
		if (attacker instanceof DriedRose.GhostHero) wep = ((DriedRose.GhostHero)attacker).weapon();

		Armor arm = null;
		if (defender instanceof Hero) arm = ((Hero) defender).belongings.armor();
		if (defender instanceof PrismaticImage) arm = Dungeon.hero.belongings.armor();
		if (defender instanceof ArmoredStatue) arm = ((ArmoredStatue)defender).armor();
		if (defender instanceof DriedRose.GhostHero) arm = ((DriedRose.GhostHero)defender).armor();

		//evasion boosts (always > 1)
		float blessBoost = 1; //a few different sources contribute to this icon
		if (defender.buff(ChampionEnemy.class) != null
				&& defender.buff(ChampionEnemy.class).evasionAndAccuracyFactor() > 1){
			blessBoost *= defender.buff(ChampionEnemy.class).evasionAndAccuracyFactor();
		}
		if (defender.buff(Bless.class) != null) blessBoost *= 1.25f;
		if (Dungeon.hero.heroClass != HeroClass.CLERIC
				&& Dungeon.hero.hasTalent(Talent.BLESS)
				&& defender.alignment == Char.Alignment.ALLY){
			// + 3%/5%
			blessBoost *= 1.01f + 0.02f*Dungeon.hero.pointsInTalent(Talent.BLESS);
		}
		if (blessBoost > 1f)                                    missReasons.put(MISS_BLS, blessBoost);
		if (FerretTuft.evasionMultiplier() > 1)                 missReasons.put(MISS_TUFT, FerretTuft.evasionMultiplier());
		if (RingOfEvasion.evasionMultiplier(defender) > 1)      missReasons.put(MISS_EVA, RingOfEvasion.evasionMultiplier(defender));
		if (defender.buff(Quarterstaff.DefensiveStance.class) != null
				|| defender.buff(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PagodaRod.DefensiveStance.class) != null)
			missReasons.put(MISS_DEF, 3f);
		if (arm != null && arm.evasionFactor(defender, 100) > 100) {
			//we express armor's normally flat evasion boost as a %, yes this is very awkward
			Armor.testingNoArmDefSkill = true;
			int baseDef = defender.defenseSkill(attacker);
			Armor.testingNoArmDefSkill = false;
			if (defender.buff(Momentum.class) != null){
				//this is cheating a little, as evasion aug gets wrapped into this too
				missReasons.put(MISS_RUN, defender.defenseSkill(attacker) / (float) baseDef);
			} else {
				missReasons.put(MISS_ARM, defender.defenseSkill(attacker) / (float) baseDef);
			}
		}

		//accuracy reductions (always < 1)
		if (wep != null && wep.accuracyFactor(attacker, defender) < 1){
			missReasons.put( MISS_WEP, wep.accuracyFactor(attacker, defender));
		}
		if (attacker.buff(Hex.class) != null)                   missReasons.put(MISS_HEX, 0.8f);
		if (attacker.buff(Daze.class) != null)                  missReasons.put(MISS_DAZE, 0.5f);
		if (RingOfAccuracy.accuracyMultiplier(attacker) < 1)    missReasons.put(MISS_ACC, RingOfAccuracy.accuracyMultiplier(attacker));

		//sort from largest modifier to smallest one
		ArrayList<Integer> sortedReasons = new ArrayList<>(missReasons.keySet());
		Collections.sort(sortedReasons, new Comparator<Integer>() {
			@Override
			public int compare(Integer a, Integer b) {
				float a1 = missReasons.get(a) >= 1f ? missReasons.get(a) : 1 / missReasons.get(a);
				float b1 = missReasons.get(b) >= 1f ? missReasons.get(b) : 1 / missReasons.get(b);
				return (int)Math.signum(b1 - a1);
			}
		});

		for (Integer reason : sortedReasons){
			if (missReasons.get(reason) >= 1f) {
				defRoll /= missReasons.get(reason);
			} else {
				accRoll /= missReasons.get(reason);
			}
			if (defRoll < accRoll){
				return reason;
			}
		}
		return -1;
	}
}
