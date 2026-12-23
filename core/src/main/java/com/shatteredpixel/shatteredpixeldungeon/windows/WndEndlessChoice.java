/*
 * 虾哥地牢 - 无尽循环选择窗（2026-10-25）
 * 玩家到达第 26 层（LastLevel）或第 31 层（FinaleLevel）时弹出：
 * 「继续」重置全部地图回到第 1 层；「终结」留在本层走原本流程。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.watabou.noosa.Game;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;

import java.io.IOException;

public class WndEndlessChoice extends WndOptions {

	public WndEndlessChoice() {
		super( Icons.get(Icons.SHUFFLE),
				Messages.get(WndEndlessChoice.class, "title"),
				Messages.get(WndEndlessChoice.class, "desc"),
				Messages.get(WndEndlessChoice.class, "continue"),
				Messages.get(WndEndlessChoice.class, "end") );
	}

	@Override
	protected void onSelect( int index ) {
		//标记本次循环的该层已处理，避免读档/重进重复弹窗
		Dungeon.endlessPromptHandled = Dungeon.endlessLoops * 100 + Dungeon.depth;
		Dungeon.endlessPromptPending = false;

		if (index == 0){
			//属性削减必须在 GameScene 内算（Hero.speed 会触碰 sprite；attackDelay 有免费攻击消费分支）
			Dungeon.applyEndlessPlayerPenalty();
			//继续：交给 InterlevelScene 的专用模式做地图重置（过场/线程/存档写入都复用现有流程）
			InterlevelScene.mode = InterlevelScene.Mode.ENDLESS_LOOP;
			Game.switchScene( InterlevelScene.class );
		} else {
			//终结：只关窗，26/31 层原逻辑不变；顺手落盘，避免读档后重复弹窗
			try {
				Dungeon.saveAll();
			} catch (IOException e) {
				//保存失败不影响当前游玩，下一次正常保存会补上
			}
		}
	}

	@Override
	public void onBackPressed() {
		//强制选择：返回键不关闭本窗
	}
}
