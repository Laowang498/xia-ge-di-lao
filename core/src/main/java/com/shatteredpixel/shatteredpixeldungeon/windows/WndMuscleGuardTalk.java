/*
 * 虾哥地牢 - 魅力「谈判」窗（事件房堵门的肌肉监狱守卫，2026-10-28）
 *
 * 用户口径：
 *  - 有魅力点数即可长按（不限男角色、不要求词条挑战开启）；
 *  - 成功率 = 魅力点数%（复用 CharmInteractions.rollSuccess，点数不消耗）；
 *  - 每层只有一次机会：失败后本层守卫不再理会；
 *  - 成功：守卫解锁房间 → 走开到本层入口楼梯后消失（静默，不计击杀）。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EventMuscleGuard;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.CharmInteractions;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;

public class WndMuscleGuardTalk extends WndOptions {

	private final EventMuscleGuard guard;

	private WndMuscleGuardTalk( EventMuscleGuard guard ){
		super( guard.sprite(),
				Messages.titleCase( guard.name() ),
				Messages.get( WndMuscleGuardTalk.class, "body" ),
				Messages.get( WndMuscleGuardTalk.class, "option_negotiate" ),
				Messages.get( WndMuscleGuardTalk.class, "option_cancel" ) );
		this.guard = guard;
	}

	/** 长按入口：条件由调用方先筛过，这里再兜底一次。 */
	public static void show( EventMuscleGuard guard ){
		if (guard == null || !guard.canTalk()) return;
		if (Dungeon.hero == null || !Dungeon.hero.ready) return;
		GameScene.show( new WndMuscleGuardTalk( guard ) );
	}

	@Override
	protected void onSelect( int index ){
		if (index != 0) return;
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || !guard.canTalk()) return;

		//一次尝试消耗 1 回合（与魅魔谈判同口径）
		hero.spendAndNext( 1f );

		if (CharmInteractions.rollSuccess()){
			guard.negotiateSuccess();
			return;
		}

		guard.negotiateFail();
		GameScene.show( new WndTitledMessage( guard.sprite(),
				Messages.titleCase( guard.name() ),
				Messages.get( WndMuscleGuardTalk.class, "fail" ) ) );
	}
}
