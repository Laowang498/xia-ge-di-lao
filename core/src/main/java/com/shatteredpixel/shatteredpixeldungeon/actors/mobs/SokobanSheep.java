/*
 * 推箱子房专用绵羊（2026-11-21 玩家口径）：
 * - 复用原版 SheepSprite 与羊叫音效，不新增美术；
 * - 中立、不可伤害、不可加 Buff、不会被击退/位移；
 * - 玩家点击相邻的羊 → 沿英雄→羊方向推动一格（模仿原版推箱子）；
 * - 不能推出房间、推入墙/门/其他单位；
 * - 全部目标被占满后由 SokobanRoom 统一播放淡出与奖励。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SokobanRoom;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SheepSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.tweeners.AlphaTweener;
import com.watabou.noosa.tweeners.Delayer;
import com.watabou.utils.Random;

public class SokobanSheep extends NPC {

	/** 已完成关卡、正在淡出：不再响应推动 */
	private transient boolean dismissed = false;

	{
		spriteClass = SheepSprite.class;

		HP = HT = 1;
		EXP = 0;

		alignment = Alignment.NEUTRAL;
		state = PASSIVE;

		//不可被击退/传送类效果挪走，但本类自己直接改 pos 完成推箱子移动
		properties.add(Property.IMMOVABLE);
	}

	/** 不主动行动、不死亡，只消耗时间；覆盖 NPC 的图鉴登记行为（本类不单独进图鉴）。 */
	@Override
	protected boolean act() {
		spend(TICK);
		return true;
	}

	@Override
	public int defenseSkill(Char enemy) {
		return INFINITE_EVASION;
	}

	@Override
	public void damage(int dmg, Object src) {
		//羊不会被伤害
	}

	@Override
	public boolean add(Buff buff) {
		return false;
	}

	@Override
	public void die(Object cause) {
		//羊不会死亡；真需要移除时走 dissolve/removeSelf
	}

	@Override
	public boolean heroShouldInteract() {
		return true;
	}

	/** 楼层重置（复活/重载）时保留羊，否则谜题会因羊被清掉而永久无解。 */
	@Override
	public boolean reset() {
		return true;
	}

	@Override
	public String name() {
		return Messages.get(this, "name");
	}

	@Override
	public String description() {
		return Messages.get(this, "desc");
	}

	/**
	 * 点击羊 = 推动一格。
	 * 方向取英雄→羊的主轴（正交推；斜角相邻时按位移较大的轴推）。
	 */
	@Override
	public boolean interact(Char c) {
		if (!(c instanceof Hero) || dismissed) {
			return super.interact(c);
		}

		Hero hero = (Hero) c;
		Level level = Dungeon.level;
		if (level == null) return true;

		SokobanRoom room = SokobanRoom.roomAt(level, pos);
		if (room == null) return super.interact(c);
		if (room.isSolved()) return true;

		int width = level.width();
		int dx = (pos % width) - (hero.pos % width);
		int dy = (pos / width) - (hero.pos / width);

		int dir;
		if (Math.abs(dx) >= Math.abs(dy)) {
			if (dx == 0) return true;
			dir = dx > 0 ? 1 : -1;
		} else {
			dir = dy > 0 ? width : -width;
		}

		int dst = pos + dir;
		if (!room.canPush(level, pos, dst)) {
			if (sprite != null) sprite.showStatus(CharSprite.NEUTRAL, Messages.get(this, "baa"));
			GLog.w(Messages.get(this, "blocked"));
			hero.spendAndNext(1f);
			return true;
		}

		int from = pos;
		pos = dst;
		if (sprite != null) {
			sprite.move(from, dst);
			sprite.showStatus(CharSprite.NEUTRAL, Messages.get(this, "baa"));
		}
		Sample.INSTANCE.play(Assets.Sounds.SHEEP, 0.7f, Random.Float(0.95f, 1.08f));

		hero.spendAndNext(1f);
		room.onSheepMoved(level, this, from, dst);
		return true;
	}

	/**
	 * 关卡完成后的逐只淡出：羊叫 + 羊毛粒子 + 透明渐隐，结束后从楼层移除。
	 * delay 用于让多只羊按顺序消失。
	 */
	public void dissolve(float delay) {
		if (dismissed) return;
		dismissed = true;

		if (sprite == null || sprite.parent == null) {
			removeSelf();
			return;
		}

		sprite.parent.add(new Delayer(delay) {
			@Override
			protected void onComplete() {
				if (sprite == null || sprite.parent == null) {
					removeSelf();
					return;
				}
				CellEmitter.get(pos).burst(Speck.factory(Speck.WOOL), 6);
				Sample.INSTANCE.play(Assets.Sounds.SHEEP, 1f, Random.Float(0.91f, 1.1f));

				sprite.parent.add(new AlphaTweener(sprite, 0f, 0.6f) {
					@Override
					protected void onComplete() {
						removeSelf();
					}
				});
			}
		});
	}

	private void removeSelf() {
		if (Dungeon.level != null) {
			Dungeon.level.mobs.remove(this);
		}
		Actor.remove(this);
		if (sprite != null) sprite.killAndErase();
	}
}
