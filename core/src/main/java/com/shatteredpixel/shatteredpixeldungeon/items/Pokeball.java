/*
 * 宝可梦模式·驯兽球
 *
 * 规则（玩家 2026-11-10 口径）：
 *  - 捕获成功：球被消耗（装着宠物）；
 *  - 捕获失败：球落在地上，可再次拾取；
 *  - 每次扔出有损毁概率：普通 10% / 高级 5% / 大师 1%，损毁则消失；
 *  - 投向自己的宠物：收回宠物（投掷本身消耗 1 回合），球自动回到背包；
 *  - 装有宠物的球掷出后只释放宠物，球变成空球回到背包（不会消失、不会捕获）；
 *  - 任何空球投向已放出的宠物都可以把它收回，宠物存进投出的那颗球。
 *
 * 美术：使用 items.png 新绘的 16×16 红白精灵球图标（ItemSpriteSheet.POKEBALL）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.PokemonText;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetElement;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetRace;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetTrait;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob;
import com.shatteredpixel.shatteredpixeldungeon.effects.PokemonCaptureFx;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class Pokeball extends Item {

	/** 0=普通 / 1=高级 / 2=大师。 */
	public int tier = 0;

	/** 精灵球唯一 ID：用于让宠物死亡时回到「刚刚放出它的那颗球」。 */
	public int ballUid = 0;

	/** 被收回后单独存放在球里的宠物数据。 */
	public PokemonMode.PetData storedPet = null;
	/** 上一只被放出的宠物记录：球变空后仍可在描述里查看它的属性。 */
	public PokemonMode.PetData lastPet = null;

	{
		image = ItemSpriteSheet.POKEBALL;
		defaultAction = AC_THROW;
		usesTargeting = true;
		stackable = true;
	}

	public Pokeball(){
	}

	public Pokeball( int tier ){
		this.tier = tier;
	}

	public float captureBonus(){
		switch (tier){
			case 1: return 0.15f;
			case 2: return 0.35f;
			default: return 0f;
		}
	}

	public float breakChance(){
		switch (tier){
			case 1: return 0.05f;
			case 2: return 0.01f;
			default: return 0.10f;
		}
	}

	public float captureBonus(Mob target){ return captureBonus(); }

	@Override
	public void cast(final com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero user, final int dst){
		if (!PokemonMode.active || storedPet != null || lastPet != null){ super.cast(user, dst); return; }
		final int cell = throwPos(user, dst);
		Char ch = Actor.findChar(cell);
		if (!(ch instanceof Mob) || ch.alignment != Char.Alignment.ENEMY){ super.cast(user, dst); return; }
		final Mob target = (Mob)ch;
		String reason = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetCapture.blockReason(target);
		if (reason != null){ GLog.w(reason); return; }
		int chance = Math.round(100 * com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetCapture.chance(target, captureBonus(target)));
		com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.show(
				new com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions(name(),
						"目标：" + target.name() + "\n捕获率：" + chance + "%\n状态加成不叠加，取最高值。\n失败后球可能损坏；本次投掷消耗一个回合。",
						"投球", "取消"){
					@Override protected void onSelect(int index){
						if (index == 0 && user == Dungeon.hero && user.ready && target.isAlive()
								&& Actor.findChar(cell) == target && user.belongings.backpack.contains(Pokeball.this))
							Pokeball.super.cast(user, dst);
					}
				});
	}

	@Override
	protected void onThrow( int cell ){
		if (!PokemonMode.active){
			//非宝可梦模式：保持普通投掷物行为（落地可拾取）
			super.onThrow( cell );
			return;
		}

		com.shatteredpixel.shatteredpixeldungeon.DebugLog.anchor( "pokeball_throw",
				"stored=" + (storedPet != null ? storedPet.name : "empty") + " cell=" + cell );

		Char ch = Actor.findChar( cell );

		//球里有宠物：无论投到哪里都只做「释放」——不捕获，精灵球始终绑定这只宠物
		if (storedPet != null){
			if (storedPet.down){
				GLog.w( "这只宠物还在精灵球里恢复，暂时无法出战。" );
				returnBall();
				return;
			}
			PokemonMode.PetData released = storedPet;
			released.sourceBallUid = ensureUid();
			//投掷释放：球此刻在飞行中（已 detach 出背包、未入 Heap），findHomeBall 看不到它，
			//必须走 fromThrownBall=true 跳过家球补建，否则会 new 出一颗未鉴定的重复家球
			PokemonMode.PetData replaced = PokemonMode.releaseStored( released, cell, -1, true );
			//家球模型：本球仍由 released 携带，不再把换下的宠物塞进来
			storedPet = released;
			lastPet = released;
			PokemonCaptureFx.release( cell );
			if (replaced != null){
				GLog.p( "放出了 " + released.name + "，" + replaced.name + " 回到了自己的精灵球。" );
			} else if (PokemonMode.isActivePet( released )){
				GLog.p( "放出了 " + released.name + "，精灵球仍由它携带。" );
			} else {
				GLog.w( released.name + " 暂时无法出战，精灵球已收回背包。" );
			}
			returnBall();
			return;
		}

		//投向自己的宠物：收回，存回它自己的家球；投出的空球原样返回
		if (ch instanceof TamedMob && ch.alignment == Char.Alignment.ALLY && ch.isAlive()){
			PokemonMode.PetData recalled = PokemonMode.recallPet( (TamedMob)ch );
			if (recalled != null){
				com.shatteredpixel.shatteredpixeldungeon.DebugLog.anchor( "pokeball_recall", "pet=" + recalled.name );
				Pokeball oldHome = PokemonMode.findHomeBall( recalled.uid );
				if (oldHome != null && oldHome != this){
					//宠物已经有自己的家球：把它放回原球，投出的空球不消耗、原样返还。
					//旧实现会删掉旧家球并让投出的球顶替，玩家会看到空球少了一颗。
					oldHome.storedPet = recalled;
					oldHome.lastPet = recalled;
					recalled.sourceBallUid = oldHome.ensureUid();
				} else {
					//没有家球（旧档/球丢失）：投出的这颗球成为它的新家球。
					recalled.sourceBallUid = ensureUid();
					storedPet = recalled;
					lastPet = recalled;
				}
			} else {
				GLog.w( "没能把宠物收进球里。" );
			}
			returnBall();
			return;
		}

		//投向野怪：只有全新未装过宠物的空球才能捕获
		if (ch instanceof Mob && ch.alignment == Char.Alignment.ENEMY){
			if (lastPet != null){
				GLog.w( "这颗驯兽球已经装过宠物，不能再用它捕获怪物。" );
				returnBall();
				return;
			}
			String blocked = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetCapture.blockReason((Mob)ch);
			if (blocked != null){ GLog.w(blocked); returnBall(); return; }
			PokemonMode.PetData captured = PokemonMode.tryCapture( (Mob)ch, captureBonus((Mob)ch) );
			if (captured != null){
				//捕获成功：球不消失，成为这只宠物的家球并回到背包
				captured.sourceBallUid = ensureUid();
				storedPet = captured;
				lastPet = captured;
				PokemonCaptureFx.success( cell );
				returnBall();
				return;
			}

			PokemonCaptureFx.fail( cell );

			//每次扔出都有损毁概率
			if (Random.Float() < breakChance()){
				GLog.w( "驯兽球在晃动中损坏了。" );
				return;
			}
			//未捕获：球落在地上，可再次拾取
			super.onThrow( cell );
			return;
		}

		//空球落到空地：不能凭空召唤队伍/球里的宠物
		GLog.i( "空球不能召唤宠物：用装着宠物的球放出，或投向自己的宠物收回。" );
		returnBall();
	}

	/** 把球收回背包；背包满则落在英雄脚下。 */
	private void returnBall(){
		if (collect()){
			return;
		}
		if (Dungeon.hero != null && Dungeon.level != null){
			Dungeon.level.drop( this, Dungeon.hero.pos ).sprite.drop();
			GLog.w( "背包已满，驯兽球掉在了脚下。" );
		}
	}

	/** 取得/生成这颗球的唯一 ID（放出宠物前调用，让宠物死亡时能回到这颗球）。 */
	public int ensureUid(){
		if (ballUid == 0){
			ballUid = Random.Int( 1, Integer.MAX_VALUE );
		}
		return ballUid;
	}

	@Override
	public boolean isSimilar( Item item ){
		if (!(item instanceof Pokeball)) return false;
		Pokeball other = (Pokeball)item;
		//装有宠物或保留上一只记录的球不参与堆叠
		if (storedPet != null || other.storedPet != null) return false;
		if (lastPet != null || other.lastPet != null) return false;
		return super.isSimilar( item ) && other.tier == tier;
	}

	/**
	 * 堆叠拆分时绝不能复制宠物数据。
	 * Item.split 会先深浅拷贝整份 Bundle；若原球带着宠物，拆出的每一颗都会变成「装宠球的副本」，
	 * 表现为扔普通球也能召唤宠物、同一只宠物被复制到多颗球。
	 */
	@Override
	public Item split( int amount ){
		Item split = super.split( amount );
		if (split instanceof Pokeball){
			Pokeball ball = (Pokeball)split;
			ball.storedPet = null;
			ball.lastPet = null;
			ball.ballUid = 0;
		}
		return split;
	}

	@Override
	public Item duplicate(){
		Item dupe = super.duplicate();
		if (dupe instanceof Pokeball){
			Pokeball ball = (Pokeball)dupe;
			ball.storedPet = null;
			ball.lastPet = null;
			ball.ballUid = 0;
		}
		return dupe;
	}

	@Override
	public String name(){
		String base;
		switch (tier){
			case 1: base = "高级驯兽球"; break;
			case 2: base = "大师驯兽球"; break;
			default: base = "驯兽球"; break;
		}
		return storedPet != null ? base + "（" + storedPet.name + "）" : base;
	}

	@Override
	public String desc(){
		//规则说明压到 3 行：手机上物品窗很窄，长段落会折成十几行把属性挤到看不见
		String base = "投向受伤的怪物可驯服；投向自己的宠物可收回。\n"
				+ "每只宠物始终绑定一颗精灵球；掷出球放出它，场上有宠物时会换它出战，旧宠物回到自己的球里。\n"
				+ "空球不能召唤；装过宠物的球不能再捕获；捕获失败会落地可拾取；每次掷出有 "
				+ Math.round( breakChance() * 100 ) + "% 概率损毁；BOSS 无法收服。";

		if (storedPet != null) return base + "\n\n" + petBlock( storedPet );
		//空球不再展示「上次放出」的宠物属性：
		//队伍/球内宠物列表里并没有这只宠物，继续显示旧数据会让玩家以为多出了一颗装宠球。
		//lastPet 仅作为「已使用、不能再捕获」的内部标记保留。
		if (lastPet != null) return base + "\n\n~~这颗球已经用过：不能再捕获，但可以收回自己的宠物。~~";
		return base;
	}

	/** 球内当前宠物的属性块。 */
	private String petBlock( PokemonMode.PetData d ){
		PetRace race = PetRace.values()[Math.max( 0, Math.min( PetRace.values().length - 1, d.race ) )];
		PetElement elem = PetElement.values()[Math.max( 0, Math.min( PetElement.values().length - 1, d.element ) )];

		StringBuilder sb = new StringBuilder();
		//第一行：名字 + 等级
		sb.append( "所属宠物：" )
				.append( d.name ).append( "  Lv." ).append( d.level ).append( "\n" );

		//属性两栏压缩，避免每项单独占一行
		sb.append( race.cn ).append( " · " ).append( elem.cn ).append( "属性" )
				.append( "　HP " ).append( d.effectiveHp() ).append( "/" ).append( d.effectiveHpMax() ).append( "\n" );
		sb.append( "性格 " )
				.append( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonNature
						.nameOf( d.nature ) )
				.append( "\n" );

		sb.append( "经验 " ).append( d.exp ).append( "/" )
				.append( d.expToNext() > 0 ? d.expToNext() : "MAX" )
				.append( "　蓝量 " ).append( d.mana ).append( "/" ).append( d.manaMax() ).append( "\n" );

		sb.append( "攻击 " ).append( d.dmgMin ).append( "~" ).append( d.dmgMax )
				.append( "　防御 " ).append( d.drMin ).append( "~" ).append( d.drMax ).append( "\n" );

		sb.append( "命中 " ).append( d.acc ).append( "　闪避 " ).append( d.eva ).append( "\n" );

		sb.append( "特性 " ).append( traitText( d ) ).append( "\n" );
		sb.append( "技能 " ).append( skillText( d ) ).append( "\n" );

		boolean deployed = PokemonMode.isActivePet(d);
		if (!deployed && d.effectiveHp() < d.effectiveHpMax()){
			sb.append("预计恢复满生命：")
					.append(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetCapture.recoveryTurns(d, true)).append(" 回合。\n");
		}
		if (d.down) sb.append("恢复到可出战：")
				.append(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetCapture.recoveryTurns(d, false)).append(" 回合。\n");
		sb.append( !d.down ? "掷出即可放出它；场上有宠物时会与它交换。" : "恢复到 1 点生命后即可出战。" );
		return sb.toString();
	}

	private String skillText( PokemonMode.PetData d ){
		StringBuilder sb = new StringBuilder();
		appendSkill( sb, d.skill, d.skillCd );
		if (d.skill2 != PokemonMode.SKILL_NONE){
			sb.append( " / " );
			appendSkill( sb, d.skill2, d.skillCd2 );
		}
		return sb.length() == 0 ? "无" : sb.toString();
	}

	private void appendSkill( StringBuilder sb, int skill, int cd ){
		if (skill == PokemonMode.SKILL_NONE) return;
		sb.append( PokemonText.skillName( skill ) )
				.append( "（" ).append( cd > 0 ? "冷却 " + cd + " 回合" : "就绪" ).append( "）" );
	}

	private String traitText( PokemonMode.PetData d ){
		StringBuilder sb = new StringBuilder();
		if (d.trait1 >= 0 && d.trait1 < PetTrait.values().length){
			sb.append( PetTrait.values()[d.trait1].cn );
		}
		if (d.trait2 >= 0 && d.trait2 < PetTrait.values().length){
			if (sb.length() > 0) sb.append("/");
			sb.append( PetTrait.values()[d.trait2].cn );
		}
		return sb.length() == 0 ? "无" : sb.toString();
	}

	@Override
	public boolean isUpgradable(){
		return false;
	}

	@Override
	public int value(){
		switch (tier){
			case 1: return 60 * quantity;
			case 2: return 200 * quantity;
			default: return 20 * quantity;
		}
	}

	// ==================== 存档 ====================

	private static final String TIER = "ball_tier";
	private static final String BALL_UID = "ball_uid";
	private static final String HAS_STORED = "ball_has_stored";
	private static final String HAS_LAST = "ball_has_last";
	private static final int STORED_INDEX = 99;
	private static final int LAST_INDEX = 98;

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( TIER, tier );
		bundle.put( BALL_UID, ballUid );
		bundle.put( HAS_STORED, storedPet != null );
		if (storedPet != null){
			storedPet.store( bundle, STORED_INDEX );
		}
		bundle.put( HAS_LAST, lastPet != null );
		if (lastPet != null){
			lastPet.store( bundle, LAST_INDEX );
		}
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		tier = bundle.getInt( TIER );
		ballUid = bundle.getInt( BALL_UID );
		if (bundle.getBoolean( HAS_STORED )){
			storedPet = new PokemonMode.PetData();
			storedPet.restore( bundle, STORED_INDEX );
		}
		if (bundle.getBoolean( HAS_LAST )){
			lastPet = new PokemonMode.PetData();
			lastPet.restore( bundle, LAST_INDEX );
		}
	}
}
