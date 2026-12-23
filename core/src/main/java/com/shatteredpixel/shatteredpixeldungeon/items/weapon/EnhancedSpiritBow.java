/*
 * 强化灵能弓（围攻事件胜利奖励）。
 * 基础机制与女猎手初始武器（灵能弓 SpiritBow）一致：
 *  - SHOOT 动作、弹道命中、伤害随英雄等级成长、唯一物品、不可升级；
 * 额外效果：每发射 3 次箭，下一箭造成真实伤害
 *  - 发射计数持久化；第 4 箭命中后走 trueDamageFloat 通道（无视防御/格挡、飘白字）；
 *  - 真实伤害箭为自结算（保留正常命中判定），发射后计数重置进入下一轮。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;
import com.watabou.utils.Bundlable;

import java.util.ArrayList;

public class EnhancedSpiritBow extends SpiritBow {

	{
		image = ItemSpriteSheet.ENHANCED_SPIRIT_BOW;
	}

	/** 详情窗动作：灌注种子（强化石·精灵猎手专属玩法，见 SeedInfusionFuncs） */
	public static final String AC_INFUSE = "INFUSE";

	/** 当前灌注的种子（null = 无灌注；下一箭或下一次箭雨消耗，先发生者） */
	public Class<? extends com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed> infusedSeed = null;

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		//强化石·精灵猎手方向：追加「灌注种子」按钮（隐雾草等不可灌注种子在选择窗中天然不可选）
		if (hero != null && com.shatteredpixel.shatteredpixeldungeon.actors.huntress.SeedInfusionFuncs.canShowInfuse( hero )){
			actions.add( AC_INFUSE );
		}
		return actions;
	}

	@Override
	public String actionName( String action, Hero hero ) {
		if (AC_INFUSE.equals( action )){
			return Messages.get( EnhancedSpiritBow.class, "ac_infuse" );
		}
		return super.actionName( action, hero );
	}

	@Override
	public void execute( Hero hero, String action ) {
		super.execute( hero, action );

		if (action.equals( AC_INFUSE )){
			curUser = hero;
			curItem = this;
			com.shatteredpixel.shatteredpixeldungeon.windows.WndBag.ItemSelector selector =
					new com.shatteredpixel.shatteredpixeldungeon.windows.WndBag.ItemSelector() {
				@Override
				public String textPrompt() {
					return Messages.get( EnhancedSpiritBow.class, "infuse_prompt" );
				}
				@Override
				public Class preferredBag() {
					return com.shatteredpixel.shatteredpixeldungeon.items.bags.VelvetPouch.class;
				}
				@Override
				public boolean itemSelectable( Item item ) {
					return item instanceof com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed
							&& com.shatteredpixel.shatteredpixeldungeon.actors.huntress.SeedInfusionFuncs
									.isInfusable( (Class<? extends com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed>) item.getClass() );
				}
				@Override
				public void onSelect( Item item ) {
					if (item instanceof com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed){
						com.shatteredpixel.shatteredpixeldungeon.actors.huntress.SeedInfusionFuncs
								.performInfusion( Dungeon.hero, EnhancedSpiritBow.this,
										(com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed) item );
					}
				}
			};
			//getBag：优先打开绒布袋（种子默认入袋），无袋则回退主背包
			com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.show(
					com.shatteredpixel.shatteredpixeldungeon.windows.WndBag.getBag( selector ) );
		}
	}

	/** 已发射箭数：每 4 箭中的第 4 箭（shotsFired % 4 == 3）为真实伤害箭 */
	private int shotsFired = 0;

	/** 本次箭是否为真实伤害箭（发射前判定） */
	public boolean isRealDamageShot() {
		return shotsFired % 4 == 3;
	}

	/** 发射计数（每支箭落地时调用一次） */
	public void onArrowFired() {
		shotsFired++;
	}

	@Override
	public SpiritArrow knockArrow() {
		return new EnhancedArrow();
	}

	/** 强化箭：计数发射；真实伤害箭自结算（命中判定后无视防御/格挡）；灌注种子随下一箭消耗 */
	public class EnhancedArrow extends SpiritArrow {

		/** 特效附加箭标记（追加打击副箭等）：跳过灵能箭武装分支、不消耗回合 */
		public boolean bonusArrow = false;

		@Override
		protected void onThrow( int cell ) {
			try {
				throwArrow( cell );
			} finally {
				//狙击特殊为一次性状态：必须在所有出箭路径复位（与基类 SpiritArrow.onThrow 口径一致）。
				//原实现重写 onThrow 后从未复位，标记箭之后每一箭都沿用 sniperSpecial，
				//baseDelay 恒为 0 → 射箭不消耗回合（艺术家「4的艺术」min(0,1) 仍为 0）。
				if (sniperSpecial && augment != Augment.SPEED){
					sniperSpecial = false;
					sniperSpecialBonusDamage = 0f;
				}
			}
		}

		private void throwArrow( int cell ) {
			//灵能箭武装（方向1，仅主箭）：本箭转换为穿透灵能箭
			//（原实现缺失于 EnhancedArrow——灵能箭武装后强化灵能弓的主箭从未触发穿透，此处补齐）
			if (!bonusArrow && curUser == Dungeon.hero && curUser instanceof Hero
					&& curUser.buff( com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs.SpiritPierceTracker.class ) != null){
				com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs.SpiritPierceTracker tracker =
						curUser.buff( com.shatteredpixel.shatteredpixeldungeon.actors.huntress.HuntressStoneFuncs.SpiritPierceTracker.class );
				float dmgScale = tracker.dmgScale();
				float procScale = tracker.procScale();
				tracker.detach();
				spiritPierceShot( cell, dmgScale, procScale );
				return;
			}

			boolean realShot = isRealDamageShot();
			onArrowFired();

			//种子灌注（强化石·精灵猎手）：本箭消耗灌注并结算种子效果（先于伤害判定）
			//副箭（bonusArrow）不消耗灌注——灌注只随玩家主动射击的主箭消耗
			final Class<? extends com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed> seed = bonusArrow ? null : infusedSeed;
			if (seed != null){
				infusedSeed = null;
				Item.updateQuickslot();
			}

			Char enemy = Actor.findChar( cell );
			if (enemy == null || enemy == curUser) {
				//增益种子命中自己/自己所在格：施加效果、不造成伤害
				if (seed != null && curUser instanceof Hero
						&& com.shatteredpixel.shatteredpixeldungeon.actors.huntress.SeedInfusionFuncs
								.onArrowHit( (Hero) curUser, enemy, cell, seed )){
					return;
				}
				parent = null;
				Splash.at( cell, 0xCC99FFFF, 1 );
				return;
			}

			//灌注箭命中结算：增益+友军 → 不造成伤害仅施加效果并结束本箭
			if (seed != null && curUser instanceof Hero
					&& com.shatteredpixel.shatteredpixeldungeon.actors.huntress.SeedInfusionFuncs
							.onArrowHit( (Hero) curUser, enemy, cell, seed )){
				return;
			}

			if (realShot) {
				//真实伤害箭：命中判定 → 无视防御/格挡的伤害（飘白字）
				//经箭矢 damageRoll 结算：附带 pierceDamageScale（追加打击副箭按 30%/50% 衰减，主箭为 1）
				if (Char.hit( curUser, enemy, false )) {
					int dmg = this.damageRoll( curUser );
					enemy.trueDamageFloat = true;
					try {
						enemy.damage( dmg, curUser );
					} finally {
						enemy.trueDamageFloat = false;
					}
				} else if (enemy.sprite != null) {
					enemy.sprite.showStatus( CharSprite.NEUTRAL, enemy.defenseVerb() );
				}
			} else {
				if (!curUser.shoot( enemy, this )) {
					Splash.at( cell, 0xCC99FFFF, 1 );
				}
			}
		}
	}

	//*************************** 全能附魔（强化石·精灵猎手）：额外附魔槽 ***************************

	/** 额外附魔槽：上限由「全能附魔」点数决定（+1/+2=1 个，+3/+4=2 个） */
	public ArrayList<Enchantment> extraEnchants = new ArrayList<>();

	@Override
	public int proc( Char attacker, Char defender, int damage ) {
		int after = super.proc( attacker, defender, damage );
		//全能附魔：额外附魔逐个结算，每次命中按「附魔效能」概率判定是否生效
		//（+1~+4 → 70%/75%/80%/85%；主附魔不受效能影响）
		float eff = HuntressStoneFuncs.extraEnchantEff( attacker instanceof Hero ? (Hero) attacker : null );
		for (Enchantment e : extraEnchants.toArray( new Enchantment[0] )){
			if (attacker instanceof Hero && eff < 1f && com.watabou.utils.Random.Float() >= eff){
				continue; //本次命中该额外附魔未生效
			}
			after = e.proc( this, attacker, defender, after );
		}
		return after;
	}

	private boolean hasExtraEnchant( Enchantment ench ){
		for (Enchantment e : extraEnchants){
			if (e.getClass() == ench.getClass()) return true;
		}
		return false;
	}

	@Override
	public boolean hasEnchant( Class<? extends Enchantment> type, Char owner ){
		//额外槽附魔同样参与 hasEnchant 判定（受魔法免疫约束，与主槽口径一致）
		for (Enchantment e : extraEnchants){
			if (e.getClass() == type){
				return owner.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune.class ) == null;
			}
		}
		return super.hasEnchant( type, owner );
	}

	@Override
	public Weapon enchant( Enchantment ench ) {
		//全能附魔：主槽为空优先占主槽；主槽已占用且类别不同、仍有空余额外槽时追加而非替换
		boolean mainEmpty = enchantment == null;
		boolean mainSame = enchantment != null && ench != null && enchantment.getClass() == ench.getClass();
		if (ench != null && !mainEmpty && !mainSame
				&& HuntressStoneFuncs.extraEnchantMax( Dungeon.hero ) > extraEnchants.size()
				&& !hasExtraEnchant( ench )){
			extraEnchants.add( ench );
			return this;
		}
		return super.enchant( ench );
	}

	@Override
	public String info() {
		String info = super.info();
		//全能附魔：描述中列出全部额外附魔及当前效能
		if (!extraEnchants.isEmpty()){
			float eff = HuntressStoneFuncs.extraEnchantEff( Dungeon.hero );
			info += "\n\n" + Messages.get( this, "extra_enchants_header" );
			for (Enchantment e : extraEnchants){
				info += "\n" + Messages.get( this, "extra_enchant_line",
						e.name(), Math.round( eff * 100 ) );
			}
		}
		//种子灌注：当前灌注状态展示（强化石·精灵猎手）
		if (infusedSeed != null){
			Class<? extends com.shatteredpixel.shatteredpixeldungeon.plants.Plant.Seed> cur = infusedSeed;
			boolean benef = com.shatteredpixel.shatteredpixeldungeon.actors.huntress.SeedInfusionFuncs.isBeneficialSeed( cur );
			info += "\n\n" + Messages.get( this, benef ? "infused_beneficial" : "infused_harmful",
					com.watabou.utils.Reflection.newInstance( cur ).name() );
		}
		return info;
	}

	//*************************** 持久化 ***************************

	private static final String SHOTS_FIRED = "shots_fired";
	private static final String EXTRA_COUNT = "extra_enchant_count";
	private static final String EXTRA_ENCH = "extra_enchant_";
	private static final String INFUSED_SEED = "infused_seed";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( SHOTS_FIRED, shotsFired );
		//全能附魔：额外附魔槽（可空兼容旧档）
		bundle.put( EXTRA_COUNT, extraEnchants.size() );
		for (int i = 0; i < extraEnchants.size(); i++){
			bundle.put( EXTRA_ENCH + i, extraEnchants.get( i ) );
		}
		//种子灌注（可空兼容旧档）：存种子类简单名，读档经 SeedInfusionFuncs 注册表反查
		bundle.put( INFUSED_SEED, infusedSeed != null ? infusedSeed.getSimpleName() : "" );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		if (bundle.contains( SHOTS_FIRED )) {
			shotsFired = bundle.getInt( SHOTS_FIRED );
		}
		extraEnchants.clear();
		int n = bundle.getInt( EXTRA_COUNT );
		for (int i = 0; i < n; i++){
			Bundlable e = bundle.get( EXTRA_ENCH + i );
			if (e instanceof Enchantment){
				extraEnchants.add( (Enchantment) e );
			}
		}
		if (bundle.contains( INFUSED_SEED )){
			String name = bundle.getString( INFUSED_SEED );
			infusedSeed = (name == null || name.isEmpty())
					? null
					: com.shatteredpixel.shatteredpixeldungeon.actors.huntress.SeedInfusionFuncs.seedBySimpleName( name );
		}
	}
}