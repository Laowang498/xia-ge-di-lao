/*
 * 虾哥地牢 - 繁花世界精灵「希洛尔」对话窗（2026-10-25 魅力系统）
 *
 * 对话分两段：
 *  1) 「探险家欢迎你...」→ 不如我们.. / 没事
 *  2) 「不行！你这个讨厌的人，我要走了」→（魅力）可我受伤了... / 呜呜呜
 * 魅力分支每局一次；成功后走 DrainRitual 黑屏/榨干，失败后她留下。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.DrainRitual;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Drained;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Hilo;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.CharmInteractions;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;

public final class WndHiloTalk {

	private WndHiloTalk(){
		//工具类：禁止实例化
	}

	public static void show( final Hilo hilo ){
		if (hilo == null || !hilo.isAlive()) return;
		if (Dungeon.hero == null || !Dungeon.hero.ready) return;

		//无魅力/女角色/本局已用：只给普通问候与「没事」，不出现「不如我们..」
		final boolean canOffer = CharmInteractions.canCharmMaleInteraction() && !Dungeon.charmHiloUsed;
		String[] options = canOffer
				? new String[]{ Messages.get( WndHiloTalk.class, "opt_more" ),
						Messages.get( WndHiloTalk.class, "opt_leave" ) }
				: new String[]{ Messages.get( WndHiloTalk.class, "opt_leave" ) };

		GameScene.show( new WndOptions( hilo.sprite(),
				Messages.get( WndHiloTalk.class, "title" ),
				Messages.get( WndHiloTalk.class, "intro" ),
				options ){
			@Override
			protected void onSelect( int index ){
				if (canOffer && index == 0){
					showSecond( hilo );
				}
			}
		} );
	}

	private static void showSecond( final Hilo hilo ){
		if (hilo == null || !hilo.isAlive()) return;
		final boolean eligible = CharmInteractions.canCharmMaleInteraction() && !Dungeon.charmHiloUsed;

		String message;
		String[] options;
		if (eligible){
			message = Messages.get( WndHiloTalk.class, "refuse" );
			options = new String[]{
					Messages.get( WndHiloTalk.class, "opt_charm" ),
					Messages.get( WndHiloTalk.class, "opt_cry" ) };
		} else {
			message = Dungeon.charmHiloUsed
					? Messages.get( WndHiloTalk.class, "already_used" )
					: Messages.get( WndHiloTalk.class, "refuse" );
			options = new String[]{ Messages.get( WndHiloTalk.class, "opt_cry" ) };
		}

		GameScene.show( new WndOptions( hilo.sprite(),
				Messages.get( WndHiloTalk.class, "title" ),
				message, options ){
			@Override
			protected void onSelect( int index ){
				if (!eligible || index != 0) return;

				Dungeon.charmHiloUsed = true;
				boolean success = CharmInteractions.rollSuccess();
				if (!success){
					if (!hilo.isAlive()) return;
					GameScene.show( new WndTitledMessage( hilo.sprite(),
							Messages.titleCase( hilo.name() ),
							Messages.get( WndHiloTalk.class, "fail" ) ) );
					return;
				}

				Hero hero = Dungeon.hero;
				if (hero == null || !hero.isAlive()) return;

				int stacks = hero.buff( Drained.class ) == null ? 0 : hero.buff( Drained.class ).stacks();
				if (stacks >= Drained.MAX_STACKS){
					DrainRitual.applyOverflowPenalty( hero );
					if (hero.isAlive()) hero.spendAndNext( 1f );
					return;
				}

				DrainRitual.begin( null, false, true );
			}
		} );
	}
}
