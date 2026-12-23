/*
 * 天狗剧情（狂热信徒第10层）：剧情选择窗。
 * 落地第10层时由 PrisonBossLevel.onHeroLand() 弹出，模态不可关闭，必须二选一。
 * 该程序是自由软件，遵循 GNU GPL v3 许可证。
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BerserkEruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;

/**
 * 濒死的抉择：A=帮助天狗脱困（记录剧情模式 zealotStory + 挂狂暴爆发 debuff）；
 * B=直接开战（无任何变化，走原版流程）。
 * 选择结果（zealotStory）随关卡持久化；选择窗本身不持久化，读档/往返楼层后重弹。
 */
public class StoryChoiceWindow extends WndOptions {

	private final PrisonBossLevel level;

	public StoryChoiceWindow( PrisonBossLevel level ) {
		super("濒死的抉择",
				"狂暴血脉正在吞噬你的身体。生死之间，你的感官被无限放大——" +
				"你甚至听见了天狗在密室中翻动精通之书的声音。\n\n" +
				"杀死他，可以解燃眉之急；或者……冒着生命危险，救他脱困。",
				"帮助天狗脱困", "直接开战");
		this.level = level;
	}

	//模态窗：屏蔽返回键关闭路径，必须做出选择
	@Override
	public void onBackPressed() {
	}

	@Override
	protected void onSelect( int index ) {
		if (index == 0) {
			//A：帮助天狗脱困 → 记录剧情模式并挂狂暴爆发
			level.zealotStory = true;
			if (Dungeon.hero.buff(BerserkEruption.class) == null) {
				Buff.affect(Dungeon.hero, BerserkEruption.class);
			}
			GLog.w("你决定救出天狗。狂暴血脉彻底失控，开始侵蚀你的生命……");
		}
		//B：直接开战，无任何变化
	}
}
