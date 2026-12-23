/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传说天赋「赌徒」及惊喜种子「大奖」的完整演出（屏幕空间 UI，uiCamera）：
 *   ① 屏幕正中「大奖」像素大字闪烁约 2s；
 *   ② 金币从屏幕上方持续落到下方；
 *   ③ 落到底部的金币飞向背包按钮；
 *   ④ 背包按钮放大脉冲；
 *   ⑤ 金币持续入账（每枚到账即增加 Dungeon.gold，非一次性结算）；
 *   ⑥ 周期重播持续金币音效；总时长 11s 后自毁。
 * 不拦截输入（纯展示，不影响玩家操作）。
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class JackpotEffect extends Group {

	//演出总时长
	private static final float TOTAL_TIME = 11f;
	//中央「大奖」大字闪烁时长与闪烁间隔
	private static final float HEADER_TIME = 2f;
	private static final float BLINK_INTERVAL = 0.18f;
	//金币雨：起止时间与掉币间隔（固定密度）
	private static final float RAIN_START = 2.0f;
	private static final float RAIN_END = 9.2f;
	private static final float SPAWN_INTERVAL = 0.075f;
	//单枚金币下落时间 / 飞向背包按钮时间
	private static final float FALL_TIME = 0.85f;
	private static final float FLY_TIME = 0.26f;
	//持续金币音效重播间隔（无 loop 接口，用重叠播放模拟持续音）
	private static final float SOUND_INTERVAL = 2.2f;
	//背包按钮脉冲间隔与单次时长
	private static final float PULSE_INTERVAL = 0.3f;
	private static final float PULSE_TIME = 0.3f;

	private final float screenW;
	private final int goldAmount;

	//中央「大奖」大字
	private final RenderedTextBlock header;
	private boolean headerRemoved;
	private float blinkTimer;
	private boolean headerDimmed;

	//金币终点（背包按钮中心，uiCamera 屏幕坐标；取不到时退化为屏幕右下角）
	private final float targetX;
	private final float targetY;

	//金币
	private static class Coin {
		Image img;
		float x, y;
		float landY;      //到达此 y 后转入飞行阶段
		float fallSpeed;
		float flyTime = -1f;   //<0 表示仍在下落
		float flyStartX, flyStartY;
		int gold;
		boolean landed;
	}

	private final ArrayList<Coin> coins = new ArrayList<>();
	private final int coinCount;
	private final int[] coinGold;

	private float time = 0f;
	private int spawned = 0;
	private int creditedGold = 0;
	private float soundTimer;
	private float pulseCooldown = 0f;

	public JackpotEffect( float screenW, float screenH, int goldAmount ){
		super();
		camera = PixelScene.uiCamera;
		this.screenW = screenW;
		this.goldAmount = Math.max( 0, goldAmount );

		//① 中央「大奖」大字
		header = PixelScene.renderTextBlock( "大奖", 20 );
		header.hardlight( 0xFFFF44 );
		header.setPos( (screenW - header.width())/2f, (screenH - header.height())/2f );
		add( header );
		blinkTimer = BLINK_INTERVAL;

		//金币飞行终点 = 背包按钮中心
		float tx = Toolbar.inventoryCenterX();
		float ty = Toolbar.inventoryCenterY();
		targetX = tx >= 0f ? tx : screenW - 16f;
		targetY = ty >= 0f ? ty : screenH - 16f;

		//金币数量（固定密度）与每枚面额（总额精确分配给最后一枚）
		coinCount = (int)((RAIN_END - RAIN_START) / SPAWN_INTERVAL) + 1;
		coinGold = new int[coinCount];
		if (goldAmount > 0){
			int per = goldAmount / coinCount;
			for (int i = 0; i < coinCount; i++){
				coinGold[i] = per;
			}
			coinGold[coinCount - 1] += goldAmount - per * coinCount;
		}

		//⑥ 起手播放一次持续金币音效
		Sample.INSTANCE.play( Assets.Sounds.JACKPOT_COINS );
		soundTimer = SOUND_INTERVAL;
	}

	@Override
	public void update(){
		super.update();
		time += Game.elapsed;

		updateSound();
		updateHeader();
		spawnCoins();
		updateCoins();

		if (pulseCooldown > 0f){
			pulseCooldown -= Game.elapsed;
		}

		//结束：补齐未入账余额（保证总额精确）并自毁
		if (time >= TOTAL_TIME){
			if (creditedGold < goldAmount){
				Dungeon.gold += goldAmount - creditedGold;
				creditedGold = goldAmount;
			}
			killAndErase();
		}
	}

	//持续金币音效：按下落时长周期重播（重叠听感即“持续”）
	private void updateSound(){
		if (time >= TOTAL_TIME - 1f) return;
		soundTimer -= Game.elapsed;
		if (soundTimer <= 0f){
			soundTimer += SOUND_INTERVAL;
			Sample.INSTANCE.play( Assets.Sounds.JACKPOT_COINS );
		}
	}

	//① 「大奖」大字闪烁 HEADER_TIME 秒后移除
	private void updateHeader(){
		if (headerRemoved) return;

		if (time >= HEADER_TIME){
			header.killAndErase();
			headerRemoved = true;
			return;
		}

		blinkTimer -= Game.elapsed;
		if (blinkTimer <= 0f){
			blinkTimer += BLINK_INTERVAL;
			headerDimmed = !headerDimmed;
			header.alpha( headerDimmed ? 0.15f : 1f );
		}
	}

	//② 金币雨：到达刷新时刻即生成一枚金币（固定密度）
	private void spawnCoins(){
		while (spawned < coinCount && time >= RAIN_START + spawned * SPAWN_INTERVAL){
			Coin c = new Coin();
			c.img = Icons.COIN_SML.get();
			c.img.origin.set( c.img.width/2f, c.img.height/2f );
			c.x = Random.Float( 8f, Math.max( 16f, screenW - 8f ) );
			c.y = -c.img.height;
			c.img.x = c.x;
			c.img.y = c.y;
			c.img.scale.set( 1.2f );
			add( c.img );
			//落点：背包按钮上方一小段区域内随机，随后斜向飞入按钮
			c.landY = targetY + Random.Float( -30f, 20f );
			//固定下落时间（与屏幕高度无关）
			c.fallSpeed = (c.landY - c.y) / FALL_TIME * Random.Float( 0.88f, 1.12f );
			c.gold = coinGold[spawned];
			coins.add( c );
			spawned++;
		}
	}

	//③ 金币下落 → ④ 飞向背包按钮 → ⑤ 到账入账
	private void updateCoins(){
		for (Coin c : coins){
			if (c.landed) continue;

			if (c.flyTime < 0f){
				//下落阶段
				c.y += c.fallSpeed * Game.elapsed;
				if (c.y >= c.landY){
					c.y = c.landY;
					c.flyTime = 0f;
					c.flyStartX = c.x;
					c.flyStartY = c.y;
				}
				c.img.y = c.y;
			} else {
				//飞向背包按钮阶段（ease-in + 逐渐缩小）
				c.flyTime += Game.elapsed;
				float t = Math.min( 1f, c.flyTime / FLY_TIME );
				float p = t * t;
				c.x = c.flyStartX + (targetX - c.flyStartX) * p;
				c.y = c.flyStartY + (targetY - c.flyStartY) * p;
				c.img.x = c.x;
				c.img.y = c.y;
				c.img.scale.set( 1.2f - 0.3f * t );

				if (t >= 1f){
					c.landed = true;
					c.img.killAndErase();
					credit( c.gold );
				}
			}
		}
	}

	//⑤ 到账 + ④ 背包按钮脉冲
	private void credit( int amount ){
		if (amount <= 0) return;
		Dungeon.gold += amount;
		creditedGold += amount;

		if (pulseCooldown <= 0f){
			Toolbar.pulseInventoryButton( PULSE_TIME );
			pulseCooldown = PULSE_INTERVAL;
		}
	}
}