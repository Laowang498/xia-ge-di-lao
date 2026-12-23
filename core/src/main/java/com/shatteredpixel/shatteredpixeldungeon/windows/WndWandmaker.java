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

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Wandmaker;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RitualDagger;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CorpseDust;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Embers;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Rotberry;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.ItemButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.LinkedHashMap;

public class WndWandmaker extends Window {

	private static final int WIDTH		= 120;
	private static final int BTN_SIZE	= 32;
	private static final int BTN_GAP	= 5;
	private static final int GAP		= 2;

	Wandmaker wandmaker;
	Item questItem;

	public WndWandmaker( final Wandmaker wandmaker, final Item item ) {
		
		super();

		this.wandmaker = wandmaker;
		this.questItem = item;
		
		IconTitle titlebar = new IconTitle();
		titlebar.icon(new ItemSprite(item.image(), null));
		titlebar.label(Messages.titleCase(item.name()));
		titlebar.setRect(0, 0, WIDTH, 0);
		add( titlebar );

		String msg = "";
		if (item instanceof CorpseDust){
			msg = Messages.get(this, "dust");
		} else if (item instanceof Embers){
			msg = Messages.get(this, "ember");
		} else if (item instanceof Rotberry.Seed){
			msg = Messages.get(this, "berry");
		}

		RenderedTextBlock message = PixelScene.renderTextBlock( msg, 6 );
		message.maxWidth(WIDTH);
		message.setPos(0, titlebar.bottom() + GAP);
		add( message );

		//亡灵术士仪式匕首事件：奖励选项额外包含1把仪式匕首
		boolean daggerOffered = Wandmaker.Quest.daggerOffered;

		ItemButton btnWand1 = new ItemButton(){
			@Override
			protected void onClick() {
				if (Dungeon.hero.belongings.contains(questItem) && item() != null) {
					GameScene.show(new RewardWindow(item()));
				} else {
					hide();
				}
			}
		};
		btnWand1.item(Wandmaker.Quest.wand1);
		if (daggerOffered) {
			//三按钮布局：居中
			btnWand1.setRect( 7, message.top() + message.height() + BTN_GAP, BTN_SIZE, BTN_SIZE );
		} else {
			btnWand1.setRect( (WIDTH - BTN_GAP) / 2 - BTN_SIZE, message.top() + message.height() + BTN_GAP, BTN_SIZE, BTN_SIZE );
		}
		add( btnWand1 );

		ItemButton btnWand2 = new ItemButton(){
			@Override
			protected void onClick() {
				if (Dungeon.hero.belongings.contains(questItem) && item() != null) {
					GameScene.show(new RewardWindow(item()));
				} else {
					hide();
				}
			}
		};
		btnWand2.item(Wandmaker.Quest.wand2);
		btnWand2.setRect( btnWand1.right() + BTN_GAP, btnWand1.top(), BTN_SIZE, BTN_SIZE );
		add(btnWand2);

		ItemButton btnDagger = null;
		if (daggerOffered) {
			btnDagger = new ItemButton() {
				@Override
				protected void onClick() {
					if (Dungeon.hero.belongings.contains(questItem)) {
						GameScene.show(new RewardWindow(new RitualDagger()));
					} else {
						hide();
					}
				}
			};
			btnDagger.item(new RitualDagger());
			btnDagger.setRect( btnWand2.right() + BTN_GAP, btnWand2.top(), BTN_SIZE, BTN_SIZE );
			add( btnDagger );
		}

		resize(WIDTH, (int) btnWand2.bottom());
	}

	private void selectReward( Item reward ) {

		if (reward == null){
			return;
		}

		hide();

		questItem.detach( Dungeon.hero.belongings.backpack );

		//选择仪式匕首：诅咒天赋转化为切割诅咒（保留已投入点数）
		if (reward instanceof RitualDagger) {
			convertCurseTalent();
		}

		reward.identify(false);
		if (reward.doPickUp( Dungeon.hero )) {
			GLog.i( Messages.capitalize(Messages.get(Dungeon.hero, "you_now_have", reward.name())) );
		} else {
			Dungeon.level.drop( reward, wandmaker.pos ).sprite.drop();
		}

		wandmaker.yell( Messages.get(this, "farewell", Messages.titleCase(Dungeon.hero.name())) );
		wandmaker.destroy();

		wandmaker.sprite.die();

		//诸葛连弩：法师任务奖励额外获得（15%；女猎手 50%）
		float zhugeChance = (Dungeon.hero != null
				&& Dungeon.hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.HUNTRESS)
				? 0.50f : 0.15f;
		if (com.watabou.utils.Random.Float() < zhugeChance){
			Item bonus = new com.shatteredpixel.shatteredpixeldungeon.items.ZhugeCrossbow();
			bonus.identify(false);
			if (!bonus.doPickUp( Dungeon.hero )) {
				Dungeon.level.drop( bonus, wandmaker.pos ).sprite.drop();
			}
			GLog.p( Messages.capitalize( Messages.get( Dungeon.hero, "you_now_have", bonus.name() ) ) );
		}

		Wandmaker.Quest.complete();
	}

	//诅咒 → 切割诅咒：把亡灵术士T1诅咒天赋替换为新天赋，已投入点数全额转移
	private void convertCurseTalent() {
		if (Dungeon.hero == null || Dungeon.hero.heroClass != HeroClass.NECROMANCER) return;
		LinkedHashMap<Talent, Integer> tier = Dungeon.hero.talents.get(0);
		if (tier == null || !tier.containsKey(Talent.NC_CURSE)) return;
		int pts = tier.get(Talent.NC_CURSE);
		//必须写入官方替换映射（metamorphedTalents）：它会随存档持久化，读档时
		//Talent.initClassTalents 据此把 T1 表的 NC_CURSE 替换为 NC_CURSE_CUT，
		//存档中的 NC_CURSE_CUT 点数才能命中 tier.containsKey 并正确恢复；
		//只改运行时 tier map 的话读档后 NC_CURSE 会被重建回来（表现为天赋"变回去"）
		Dungeon.hero.metamorphedTalents.put(Talent.NC_CURSE, Talent.NC_CURSE_CUT);
		//运行时同步替换（保持原位置，界面顺序不变）
		tier.remove(Talent.NC_CURSE);
		tier.put(Talent.NC_CURSE_CUT, Math.max(pts, 0));
		if (pts > 0) {
			GLog.p( Messages.get(WndWandmaker.class, "curse_converted", pts) );
		} else {
			GLog.p( Messages.get(WndWandmaker.class, "curse_converted_zero") );
		}
	}

	private class RewardWindow extends WndInfoItem {

		public RewardWindow( Item item ) {
			super(item);

			RedButton btnConfirm = new RedButton(Messages.get(WndSadGhost.class, "confirm")){
				@Override
				protected void onClick() {
					RewardWindow.this.hide();

					selectReward( item );
				}
			};
			btnConfirm.setRect(0, height+2, width/2-1, 16);
			add(btnConfirm);

			RedButton btnCancel = new RedButton(Messages.get(WndSadGhost.class, "cancel")){
				@Override
				protected void onClick() {
					hide();
				}
			};
			btnCancel.setRect(btnConfirm.right()+2, height+2, btnConfirm.width(), 16);
			add(btnCancel);

			resize(width, (int)btnCancel.bottom());
		}
	}

}
