/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 全知之眼（OmniscientEye，自定义神器）：
 * - 能量型神器：能量 0~100%，物品下方显示百分比
 * - 每 3 回合自动充能 1%（受充能速度词条加成，AffixStats.chargeMultiplier）
 * - 充能达到 100% 时自动触发：鉴定背包中 1 件未鉴定物品；
 *   若背包内没有未鉴定物品，则改为获得 5 回合的灵视效果（全场敌人视野，同 MindVision）
 * - 不会被诅咒、不进掉落池；仅可将「异蛇之眼」投入「觉察之泉」进化获得
 */

package com.shatteredpixel.shatteredpixeldungeon.items.artifacts;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MindVision;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.Identification;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class OmniscientEye extends Artifact {

	{
		image = ItemSpriteSheet.ARTIFACT_OMNISCIENT_EYE;

		//能量：0~100%，物品下方显示百分比
		charge = 0;
		chargeCap = 100;

		levelCap = 10;

		unique = true;
		bones = false;
	}

	@Override
	protected ArtifactBuff passiveBuff() {
		return new EyeCharger();
	}

	//不会被诅咒：不进掉落池，也不会因随机而带诅咒
	@Override
	public Item random() {
		gemSlots.initRandom();
		return this;
	}

	@Override
	public String info() {
		//物品信息窗口：仅一句话描述 + 数值说明（技能说明只显示在图鉴中）
		String info = Messages.get( this, "desc" );
		//词条挑战：鉴定后追加词条行（与武器/护甲/其它神器口径一致）
		String affixLines = affixInfo();
		if (!affixLines.equals("")) info += "\n\n" + affixLines;
		return info;
	}

	/** 图鉴完整说明：一句话描述 + 数值与来源（仅在物品图鉴中显示）。 */
	public String codexInfo() {
		return info() + "\n\n" + Messages.get( this, "codex_desc" );
	}

	/** 充满能量时自动结算：优先鉴定背包中 1 件未鉴定物品，否则给予 5 回合灵视。 */
	private void onFullCharge() {
		Hero hero = Dungeon.hero;
		if (hero == null) {
			return;
		}

		Item toIdentify = null;
		for (Item it : hero.belongings.getAllItems(Item.class)) {
			if (!it.isIdentified()) {
				toIdentify = it;
				break;
			}
		}

		if (toIdentify != null) {
			hero.sprite.parent.add( new Identification( hero.sprite.center().offset( 0, -16 ) ) );
			ScrollOfIdentify.IDItem( toIdentify );
			GLog.p( Messages.get(this, "auto_id") );
		} else {
			Buff.affect( hero, MindVision.class, 5f );
			Dungeon.observe();
			GameScene.updateFog();
			GLog.p( Messages.get(this, "auto_vision") );
		}

		charge = 0;
		updateQuickslot();
	}

	/** 被动充能：每 3 回合 +1%（受充能速度词条加成）；充满时自动触发。 */
	public class EyeCharger extends ArtifactBuff {

		@Override
		public boolean act() {
			spend( TICK );

			if (charge < chargeCap
					&& !cursed
					&& target.buff( MagicImmune.class ) == null
					&& Regeneration.regenOn()) {

				//每回合 +1/3 %，即每 3 回合 +1%
				partialCharge += (1f/3f) * AffixStats.chargeMultiplier();

				while (partialCharge >= 1f) {
					partialCharge--;
					charge++;
					if (charge >= chargeCap) {
						charge = chargeCap;
						partialCharge = 0;
						onFullCharge();
						break;
					}
				}
				updateQuickslot();
			}

			return true;
		}
	}
}
