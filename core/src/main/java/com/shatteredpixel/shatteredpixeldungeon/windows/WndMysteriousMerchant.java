/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 神秘商人·交易窗：三个随机商品 + 一个"血换金币/卷轴"选项；
 * 每个选项各自只能成交一次，成交后该项变灰不可再点，商人保留、其余选项照常可用。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffix;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MerchantBloodPact;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.MysteriousMerchant;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.CharmInteractions;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;

import java.util.ArrayList;

public class WndMysteriousMerchant extends Window {

	private static final int WIDTH_P = 120;
	private static final int WIDTH_L = 180;
	private static final int GAP = 2;
	private static final int BOSS_AFFIX_INFO_HP = 20;

	private final MysteriousMerchant merchant;

	public WndMysteriousMerchant( final MysteriousMerchant merchant ) {
		super();
		this.merchant = merchant;

		Hero hero = Dungeon.hero;
		int width = PixelScene.landscape() ? WIDTH_L : WIDTH_P;

		IconTitle titlebar = new IconTitle();
		titlebar.icon( merchant.sprite() );
		titlebar.label( Messages.titleCase( merchant.name() ) );
		titlebar.setRect( 0, 0, width, 0 );
		add( titlebar );

		//旁白（黑色长袍怪人的描述）+ 交易列表正文，同窗显示（避免两步开窗导致点不动/无法对话）
		RenderedTextBlock intro = PixelScene.renderTextBlock(
				Messages.get( MysteriousMerchant.class, "intro" ), 6 );
		intro.maxWidth( width );
		intro.setPos( 0, titlebar.bottom() + GAP );
		add( intro );

		RenderedTextBlock message = PixelScene.renderTextBlock( Messages.get( this, "prompt" ), 6 );
		message.maxWidth( width );
		message.setPos( 0, intro.bottom() + GAP );
		add( message );

		float bodyBottom = message.bottom();

		//折扣卡：在描述正文下方追加红色提示
		if (LegendTalentFuncs.hasDiscountCard()) {
			RenderedTextBlock red = PixelScene.renderTextBlock( Messages.get( this, "discount_notice" ), 6 );
			red.hardlight( 0xFF0000 );
			red.maxWidth( width );
			red.setPos( 0, bodyBottom + GAP );
			add( red );
			bodyBottom = red.bottom();
		}

		ArrayList<RedButton> buttons = new ArrayList<>();

		//折扣卡：全部代价 5 折。
		//选项1~3 的代价是「最大生命值上限的比例」（永久削减），故不做 HP 数值换算。
		float pct1 = LegendTalentFuncs.discountPct( costPct( merchant.goods[0], MysteriousMerchant.COST1_PCT ) );
		float pct2 = LegendTalentFuncs.discountPct( costPct( merchant.goods[1], MysteriousMerchant.COST2_PCT ) );
		float pct3 = LegendTalentFuncs.discountPct( costPct( merchant.goods[2], MysteriousMerchant.COST3_PCT ) );

		buttons.add( goodsButton( width, merchant.goods[0], 1, pct1 ) );
		buttons.add( goodsButton( width, merchant.goods[1], 2, pct2 ) );
		buttons.add( goodsButton( width, merchant.goods[2], 3, pct3 ) );

		//选项4：血换金币 / 血换升级卷轴
		final int opt4Hp = LegendTalentFuncs.discountCost(
				merchant.option4IsGold ? MysteriousMerchant.OPTION4_HP_GOLD : MysteriousMerchant.OPTION4_HP_SCROLL );
		final Item opt4Reward = merchant.option4Reward();
		RedButton opt4 = new RedButton( buttonText( opt4Reward, opt4Hp ), 6 ) {
			@Override
			protected void onClick() {
				GameScene.show( new WndOptions(
						merchant.sprite(),
						Messages.titleCase( merchant.name() ),
						Messages.get( WndMysteriousMerchant.class, "verify", opt4Reward.name(), opt4Hp ),
						Messages.get( WndMysteriousMerchant.class, "yes" ),
						Messages.get( WndMysteriousMerchant.class, "no" ) ) {
						@Override
						protected void onSelect( int index ) {
							if (index == 0) complete( opt4Reward, opt4Hp, 0f, -1 );
						}
					} );
				}
			};
		opt4.leftJustify = true;
		opt4.multiline = true;
		opt4.setRect( 0, 0, width, opt4.reqHeight() );
		opt4.enable( hero.HP > opt4Hp && !merchant.isOption4Used() );
		buttons.add( opt4 );

		//选项5：词条挑战模式下解锁第 6 个词条（已解锁「百词斩」后改为第 7 个）；
		//已解锁后仍显示、只是变灰；无任何消耗，代价是词条可能为负
		if (merchant.sixthAffixOptionVisible()) {
			final boolean seventh = merchant.affixOptionIsSeventh();
			RedButton opt5 = new RedButton( Messages.get( this, seventh ? "option_seventh" : "option_sixth" ), 6 ) {
				@Override
				protected void onClick() {
					GameScene.show( new WndOptions(
							merchant.sprite(),
							Messages.titleCase( merchant.name() ),
							Messages.get( WndMysteriousMerchant.class, seventh ? "verify_seventh" : "verify_sixth" ),
							Messages.get( WndMysteriousMerchant.class, "yes" ),
							Messages.get( WndMysteriousMerchant.class, "no" ) ) {
						@Override
						protected void onSelect( int index ) {
							if (index == 0) unlockSixth();
						}
					} );
				}
			};
			opt5.leftJustify = true;
			opt5.multiline = true;
			opt5.setRect( 0, 0, width, opt5.reqHeight() );
			opt5.enable( merchant.canUnlockSixthAffix() );
			buttons.add( opt5 );
		}

		//2026-10-25 魅力：未来 BOSS 预告（整局一次；仅 15 层前显示）
		if (merchant.charmBossOptionVisible()) {
			RedButton optCharm = new RedButton( Messages.get( this, "option_charm_boss" ), 6 ) {
				@Override
				protected void onClick() {
					if (!CharmInteractions.hasCharm() || Dungeon.hero == null) return;
					Dungeon.charmMysteriousBossUsed = true;

					if (!CharmInteractions.rollSuccess()) {
						hide();
						GameScene.show( new WndTitledMessage( merchant.sprite(),
								Messages.titleCase( merchant.name() ),
								Messages.get( WndMysteriousMerchant.class, "charm_boss_fail" ) ) );
						return;
					}

					String bossName = MysteriousMerchant.nextBossName( Dungeon.depth );
					String msg;
					if (Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE )) {
						int[] ids = BossAffix.random3();
						Dungeon.charmBossPreviewDepth = MysteriousMerchant.nextBossDepth( Dungeon.depth );
						Dungeon.charmBossPreviewAffixIds = ids;

						StringBuilder sb = new StringBuilder();
						for (int i = 0; i < ids.length; i++) {
							BossAffix a = BossAffix.byId( ids[i] );
							if (i > 0) sb.append( "、" );
							sb.append( a == null ? "?" : a.displayName() );
						}
						msg = Messages.get( WndMysteriousMerchant.class,
								"charm_boss_success_affix", bossName, sb.toString() );
					} else {
						msg = Messages.get( WndMysteriousMerchant.class,
								"charm_boss_success", bossName );
					}

					hide();
					GameScene.show( new WndTitledMessage( merchant.sprite(),
							Messages.titleCase( merchant.name() ), msg ) );
				}
			};
			optCharm.leftJustify = true;
			optCharm.multiline = true;
			optCharm.setRect( 0, 0, width, optCharm.reqHeight() );
			buttons.add( optCharm );
		}

		//第 27 层：词条挑战下可用，无魅力也开放（20 点当前生命）；有魅力则判定，成功免血。
		if (merchant.bossAffixInfoOptionVisible()) {
			RedButton optInfo = new RedButton( Messages.get( this, "option_boss_affix_info" ), 6 ) {
				@Override
				protected void onClick() {
					GameScene.show( new WndOptions(
							merchant.sprite(),
							Messages.titleCase( merchant.name() ),
							Messages.get( WndMysteriousMerchant.class, "verify_boss_affix_info" ),
							Messages.get( WndMysteriousMerchant.class, "yes" ),
							Messages.get( WndMysteriousMerchant.class, "no" ) ) {
							@Override
							protected void onSelect( int index ) {
								if (index == 0) revealBossAffixInfo();
							}
						} );
				}
			};
			optInfo.leftJustify = true;
			optInfo.multiline = true;
			optInfo.setRect( 0, 0, width, optInfo.reqHeight() );
			optInfo.enable( hero.HP > BOSS_AFFIX_INFO_HP );
			buttons.add( optInfo );
		}

		//达克摩斯之剑（2026-10-29）：持有该剑时，商人额外提供一个「消除达克摩斯之剑」的免费选项。
		//代价：当前生命被扣到 1，并获得 500 回合重伤（5 层，受到治疗 -50%）。
		if (merchant.damoclesOptionVisible()) {
			RedButton optDamocles = new RedButton( Messages.get( this, "option_damocles" ), 6 ) {
				@Override
				protected void onClick() {
					GameScene.show( new WndOptions(
							merchant.sprite(),
							Messages.titleCase( merchant.name() ),
							Messages.get( WndMysteriousMerchant.class, "verify_damocles" ),
							Messages.get( WndMysteriousMerchant.class, "yes" ),
							Messages.get( WndMysteriousMerchant.class, "no" ) ) {
							@Override
							protected void onSelect( int index ) {
								if (index == 0) cleanseDamocles();
							}
						} );
				}
			};
			optDamocles.leftJustify = true;
			optDamocles.multiline = true;
			optDamocles.setRect( 0, 0, width, optDamocles.reqHeight() );
			buttons.add( optDamocles );
		}

		float pos = bodyBottom + 3 * GAP;
		for (RedButton b : buttons) {
			b.leftJustify = true;
			b.multiline = true;
			b.setSize( width, b.reqHeight() );
			b.setRect( 0, pos, width, b.reqHeight() );
			b.enable( b.active );
			add( b );
			pos = b.bottom() + GAP;
		}

		resize( width, (int) pos );
	}

	private RedButton goodsButton( int width, final Item goods, final int idx, final float htPct ) {
		final int slot = idx - 1;
		final boolean used = merchant.isGoodUsed( slot );
		//已成交：用记录的名称灰显；未成交：用商品名
		String name = used ? merchant.soldGoodName( slot ) : (goods == null ? "?" : goods.name());
		if (name == null) name = "?";

		final String pctText = MysteriousMerchant.pctText( htPct );

		RedButton b = new RedButton( Messages.get( this, "option_entry_ht", name, pctText ), 6 ) {
			@Override
			protected void onClick() {
				GameScene.show( new WndOptions(
						merchant.sprite(),
						Messages.titleCase( merchant.name() ),
						Messages.get( WndMysteriousMerchant.class, "verify_ht", used ? merchant.soldGoodName( slot ) : goods.name(), pctText ),
						Messages.get( WndMysteriousMerchant.class, "yes" ),
						Messages.get( WndMysteriousMerchant.class, "no" ) ) {
					@Override
					protected void onSelect( int index ) {
						if (index == 0) complete( goods, 0, htPct, slot );
					}
				} );
			}
		};
		b.leftJustify = true;
		b.multiline = true;
		b.setRect( 0, 0, width, b.reqHeight() );
		//上限削减始终安全（最低钳到 1），故不再要求「当前生命 > 代价」
		b.enable( goods != null && !used );
		return b;
	}

	/** 传奇剑袋商品：代价固定为 50% 最大生命值上限（其余商品沿用各槽默认比例）。 */
	private static float costPct( Item goods, float def ) {
		if (goods instanceof com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LegendarySwordBag) {
			return 0.5f;
		}
		return def;
	}

	/** 选项按钮文本：商品名 + 代价。 */
	private String buttonText( Item item, int hpCost ) {
		return Messages.get( this, "option_entry", item == null ? "?" : item.name(), hpCost );
	}

	/** 选项5：解锁目标词条（第 6 或第 7，取决于是否已解锁「百词斩」）；解锁后该项变灰不可再点，故重开窗口。 */
	private void unlockSixth() {
		final boolean seventh = merchant.affixOptionIsSeventh();
		merchant.unlockSixthAffix();
		Sample.INSTANCE.play( com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.EVOKE );
		GLog.p( Messages.get( WndMysteriousMerchant.class, seventh ? "seventh_unlocked" : "sixth_unlocked" ) );
		hide();
		GameScene.show( new WndMysteriousMerchant( merchant ) );
	}

	/**
	 * 成交：支付代价 → 标记该项已成交（变灰）→ 给物品 → 重开窗口（商人保留、其余选项照常可用）。
	 * goodsIdx >= 0（选项1~3）：按 htPct 永久削减最大生命值上限（实时变动）；
	 * goodsIdx < 0（选项4）：维持原口径，扣固定 hpCost 点当前生命（绝不致死）。
	 */
	private void complete( Item reward, int hpCost, float htPct, int goodsIdx ) {
		Hero hero = Dungeon.hero;
		if (hero == null || reward == null) return;

		if (goodsIdx >= 0) {
			//选项1~3：以「最大生命值上限」按比例永久支付；此后新增的生命上限同样按比例削减
			Buff.affect( hero, MerchantBloodPact.class ).reduceBy( htPct );
			if (hero.sprite != null) {
				hero.sprite.showStatus( com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.NEGATIVE,
						"-" + MysteriousMerchant.pctText( htPct ) );
			}
		} else {
			//选项4：扣血（严格小于当前生命才会执行，绝不致死；此处再兜底一次）
			int before = hero.HP;
			hero.HP = Math.max( 1, hero.HP - hpCost );
			int lost = before - hero.HP;
			if (lost > 0) {
				com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketHooks.onSelfDamage(hero, lost, this);
			}
			if (hero.sprite != null) {
				hero.sprite.showStatus( com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.NEGATIVE, "-" + lost );
			}
		}

		Sample.INSTANCE.play( com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.EVOKE );
		Item.updateQuickslot();

		//标记该项已成交（该项变灰不可再点；goodsIdx<0 表示选项4）
		if (goodsIdx >= 0) {
			merchant.consumeGood( goodsIdx );
		} else {
			merchant.markOption4Used();
		}

		if (!reward.doPickUp( hero )) {
			Dungeon.level.drop( reward, hero.pos ).sprite.drop();
		}
		GLog.p( Messages.get( WndMysteriousMerchant.class, "traded", reward.name() ) );

		reopenAfterUse();
	}

	/**
	 * 商人消除达克摩斯之剑（2026-10-29，玩家口径）：
	 * 剑与头顶悬剑消失 → 当前生命置 1 → 获得 500 回合重伤（1 层，受到治疗 -50%）。
	 * 先置 1 再挂重伤，且操作后判活再重开窗口（绝不因扣血致死）。
	 */
	private void cleanseDamocles() {
		Hero hero = Dungeon.hero;
		if (hero == null) return;

		com.shatteredpixel.shatteredpixeldungeon.items.DamoclesSword sword =
				com.shatteredpixel.shatteredpixeldungeon.items.DamoclesSword.carriedBy( hero );
		if (sword == null) return;

		sword.detach( hero.belongings.backpack );
		Buff.detach( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DamoclesCurse.class );

		hero.HP = 1;
		//重伤 1 层 = 受到治疗 -10%；5 层即「受到治疗 -50%」，持续 500 回合
		Buff.affect( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeavyWound.class )
				.wound( 5, 500f );
		Item.updateQuickslot();

		Sample.INSTANCE.play( com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.EVOKE );
		GLog.p( Messages.get( WndMysteriousMerchant.class, "damocles_cleansed" ) );

		if (hero.isAlive()) {
			reopenAfterUse();
		} else {
			hide();
		}
	}

	/**
	 * 第 27 层「知晓 BOSS 词条」：预掷并锁定第 30 层克苏鲁的 3 条词条。
	 * 无魅力直接扣 20 点当前生命；有魅力先判定，成功免血、失败照扣，情报都给。
	 */
	private void revealBossAffixInfo() {
		Hero hero = Dungeon.hero;
		if (hero == null || !merchant.bossAffixInfoOptionVisible()) return;

		merchant.usedBossAffixInfo = true;

		boolean waived = CharmInteractions.hasCharm() && CharmInteractions.rollSuccess();
		if (!waived) {
			hero.HP = Math.max( 1, hero.HP - BOSS_AFFIX_INFO_HP );
			if (hero.sprite != null) {
				hero.sprite.showStatus(
						com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.NEGATIVE,
						"-" + BOSS_AFFIX_INFO_HP );
			}
		}
		Item.updateQuickslot();

		//克苏鲁排除「陷阱大师」，与 BossAffixFuncs.applyToBoss 的排除规则一致
		int[] ids = BossAffix.random3( java.util.Collections.singletonList( BossAffix.TRAP_MASTER.id() ) );
		Dungeon.charmBossPreviewDepth = 30;
		Dungeon.charmBossPreviewAffixIds = ids;

		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < ids.length; i++) {
			BossAffix a = BossAffix.byId( ids[i] );
			if (i > 0) sb.append( "、" );
			sb.append( a == null ? "?" : a.displayName() );
		}

		Sample.INSTANCE.play( com.shatteredpixel.shatteredpixeldungeon.Assets.Sounds.EVOKE );
		hide();
		GameScene.show( new WndTitledMessage( merchant.sprite(),
				Messages.titleCase( merchant.name() ),
				Messages.get( WndMysteriousMerchant.class,
						waived ? "boss_affix_info_free" : "boss_affix_info_paid", sb.toString() ) ) );
	}

	/** 成交后：关闭窗口并延迟一帧重开（对应选项变灰，商人保留、其余选项照常可用）。 */
	private void reopenAfterUse() {
		hide();
		final MysteriousMerchant m = merchant;
		//延迟一帧重开：避开确认窗在同一帧关闭导致的窗口叠加问题
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				GameScene.show( new WndMysteriousMerchant( m ) );
			}
		} );
	}
}
