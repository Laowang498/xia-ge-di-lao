/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 英雄残骸对话：
 * 翻开 Bones 生成的英雄骸骨堆时，当前英雄按「自身职业 × 残骸主人职业」说一句台词。
 * 牧师×法师为特殊剧情（一局首次，复用唤魔师的白幽魂贴图），其余走日志。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.remains;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ClericMageRemainsSeen;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.effects.story.CutsceneDirector;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.WhiteWraithSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.tweeners.AlphaTweener;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.Locale;

public class RemainsDialogue {

	private RemainsDialogue() {}

	/** 翻开英雄骸骨堆时调用。owner 为残骸主人职业，cell 为骸骨堆所在格。 */
	public static void onHeroRemainsOpened(Hero hero, HeroClass owner, int cell) {
		if (hero == null || owner == null) return;

		//牧师×法师：一局首次播放特殊剧情
		if (hero.heroClass == HeroClass.CLERIC && owner == HeroClass.MAGE) {
			if (hero.buff(ClericMageRemainsSeen.class) == null) {
				Buff.affect(hero, ClericMageRemainsSeen.class);
				playClericMageScene(hero, cell);
			} else {
				say(hero, "cleric.mage.repeat");
			}
			return;
		}

		// 机关师尚未收录在旧的职业组合台词表中，不能向玩家显示缺失键。
		if (owner == HeroClass.ENGINEER) {
			say(hero, "engineer_remains");
			return;
		}
		if (owner == HeroClass.JIANXIAN && hero.heroClass == HeroClass.ENGINEER) {
			say(hero, "engineer_sword");
			return;
		}

		if (owner == HeroClass.JIANXIAN && Messages.lang() != com.shatteredpixel.shatteredpixeldungeon.messages.Languages.CHI_SMPL) {
			say(hero, "sword_remains");
			return;
		}

		String key = hero.heroClass.name().toLowerCase(Locale.ENGLISH)
				+ "." + owner.name().toLowerCase(Locale.ENGLISH);

		//两组 50/50 随机台词
		if (hero.heroClass == HeroClass.WARRIOR && owner == HeroClass.ELEMENTAL_ELF) {
			key += "." + (Random.Int(2) + 1);
		} else if (hero.heroClass == HeroClass.ZEALOT && owner == HeroClass.NECROMANCER) {
			key += "." + (Random.Int(2) + 1);
		}

		say(hero, key);
	}

	private static void say(Hero hero, String key) {
		//独立成行，避免被 GameLog 合并到上一条开箱提示后面
		GLog.newLine();
		GLog.i(hero.name() + "：" + line(key));
	}

	private static String line(String key) {
		return Messages.get(RemainsDialogue.class, key);
	}

	/** 牧师×法师特殊剧情：白色幽魂（唤魔师召唤物同款贴图）在本局首次翻开法师残骸时出现。 */
	private static void playClericMageScene(final Hero hero, final int cell) {
		final int heroCell = hero.pos;
		Game.runOnRenderThread(new Callback() {
			@Override
			public void call() {
				WhiteWraithSprite ghost = null;
				try {
					ghost = new WhiteWraithSprite();
					ghost.place(cell);

					final WhiteWraithSprite ghostSprite = ghost;
					final String ghostName = line("cleric.mage.ghost_name");
					final String heroName = hero.name();

					CutsceneDirector director = new CutsceneDirector();
					director.addStep(2.0f, new Runnable() {
						public void run() {
							CutsceneDirector.floatText(heroCell,
									heroName + "：" + line("cleric.mage.line1"),
									CutsceneDirector.COLOR_HERO);
						}
					}, null);
					//第一句台词之后，幽魂才在残骸位置出现
					director.addStep(2.0f, new Runnable() {
						public void run() {
							ghostSprite.alpha(0f);
							GameScene.addDecorationSprite(ghostSprite);
							if (ghostSprite.parent != null) {
								ghostSprite.parent.add(new AlphaTweener(ghostSprite, 0.82f, 0.5f));
							}
							CutsceneDirector.floatText(cell,
									ghostName + "：" + line("cleric.mage.ghost1"),
									0xFFFFFF);
						}
					}, null);
					director.addStep(2.0f, new Runnable() {
						public void run() {
							CutsceneDirector.floatText(heroCell,
									heroName + "：" + line("cleric.mage.line2"),
									CutsceneDirector.COLOR_HERO);
						}
					}, null);
					director.addStep(2.0f, new Runnable() {
						public void run() {
							CutsceneDirector.floatText(cell,
									ghostName + "：" + line("cleric.mage.ghost2"),
									0xFFFFFF);
						}
					}, null);
					director.addStep(2.0f, new Runnable() {
						public void run() {
							CutsceneDirector.floatText(heroCell,
									heroName + "：" + line("cleric.mage.line3"),
									CutsceneDirector.COLOR_HERO);
						}
					}, null);
					director.addStep(0.8f, new Runnable() {
						public void run() {
							if (ghostSprite.parent != null && ghostSprite.visible) {
								ghostSprite.parent.add(new AlphaTweener(ghostSprite, 0f, 0.5f));
							}
						}
					}, null);
					director.onFinish(new Runnable() {
						public void run() {
							if (ghostSprite.parent != null) ghostSprite.killAndErase();
						}
					});

					director.start();
					GameScene.effect(new CutsceneDirector.TimelineDriver(director));
					GameScene.show(director);
				} catch (Throwable t) {
					//演出创建失败时清掉幽魂并退回普通日志，避免留下半截演出或幽灵残留
					Game.reportException(t);
					if (ghost != null && ghost.parent != null) ghost.killAndErase();
					say(hero, "cleric.mage.repeat");
				}
			}
		});
	}
}
