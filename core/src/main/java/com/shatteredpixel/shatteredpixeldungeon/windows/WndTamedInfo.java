/*
 * 宝可梦模式·宠物详情窗（2026-11-10 卡片化重设计）
 *
 * 内容：宠物图 + 名字/Lv/族群/属性 + 描述 + 独立 HP/蓝量条 + 属性 + 特性 + 技能图标/冷却。
 * 点技能图标 → WndTamedSkill 技能详细说明。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetElement;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetRace;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonNature;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetTrait;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.TraitIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ColorBlock;
import com.watabou.utils.Reflection;

public class WndTamedInfo extends Window {

	private static final int WIDTH_P = 152;
	private static final int WIDTH_L = 200;

	private boolean readOnly = false;

	public WndTamedInfo( TamedMob live, PokemonMode.PetData data ){
		this( live, data, false );
	}

	/** readOnly = 排行榜宠物页：只展示，不提供「查看队伍」（该按钮依赖 GameScene）。 */
	public WndTamedInfo( TamedMob live, PokemonMode.PetData data, boolean readOnly ){
		super();

		this.readOnly = readOnly;

		int width = PixelScene.landscape() ? WIDTH_L : WIDTH_P;

		// ==================== 取值 ====================
		String name = live != null ? live.name() : (data != null ? data.name : "无宠物");
		int hp = live != null ? live.HP : (data != null ? data.effectiveHp() : 0);
		int hpMax = live != null ? live.HT : (data != null ? data.effectiveHpMax() : 0);
		int level = live != null ? live.level : (data != null ? data.level : 1);
		int raceId = live != null ? (live.data != null ? live.data.race : PetRace.NONE.ordinal())
				: (data != null ? data.race : PetRace.NONE.ordinal());
		int elemId = live != null ? (live.data != null ? live.data.element : PetElement.NORMAL.ordinal())
				: (data != null ? data.element : PetElement.NORMAL.ordinal());
		int t1 = live != null ? live.trait1 : (data != null ? data.trait1 : -1);
		int t2 = live != null ? live.trait2 : (data != null ? data.trait2 : -1);
		int skill1 = live != null ? live.skill : (data != null ? data.skill : PokemonMode.SKILL_NONE);
		int skill2 = live != null ? live.skill2 : (data != null ? data.skill2 : PokemonMode.SKILL_NONE);
		int skill3 = live != null ? live.skill3 : (data != null ? data.skill3 : PokemonMode.SKILL_NONE);
		int cd1 = live != null ? live.skillCd : (data != null ? data.skillCd : 0);
		int cd2 = live != null ? live.skillCd2 : (data != null ? data.skillCd2 : 0);
		int cd3 = live != null ? live.skillCd3 : (data != null ? data.skillCd3 : 0);
		int passive = live != null ? live.pokePassive : (data != null ? data.passive : PokemonMode.PASSIVE_NONE);
		int mana = live != null ? live.mana : (data != null ? data.mana : 0);
		int manaMax = live != null ? live.manaMax() : (data != null ? data.manaMax() : 20);
		int exp = live != null ? live.exp : (data != null ? data.exp : 0);
		int expNext = live != null ? live.expToNext() : (data != null ? data.expToNext() : 0);
		int dmgMin = live != null ? live.dmgMin : (data != null ? data.dmgMin : 0);
		int dmgMax = live != null ? live.dmgMax : (data != null ? data.dmgMax : 0);
		int acc = live != null ? live.baseAcc : (data != null ? data.acc : 0);
		int eva = live != null ? live.baseEva : (data != null ? data.eva : 0);
		int drMin = live != null ? live.drMin : (data != null ? data.drMin : 0);
		int drMax = live != null ? live.drMax : (data != null ? data.drMax : 0);
		String spriteName = live != null ? live.spriteClassName : (data != null ? data.spriteClass : "");

		PetRace race = PetRace.values()[Math.max( 0, Math.min( PetRace.values().length - 1, raceId ) )];
		PetElement elem = PetElement.values()[Math.max( 0, Math.min( PetElement.values().length - 1, elemId ) )];
		int natureId = live != null ? live.pokeNature : (data != null ? data.nature : -1);
		PokemonNature nature = PokemonNature.of( natureId );

		// ==================== 宠物图 ====================
		CharSprite portrait = createPortrait( live, spriteName );
		if (portrait != null){
			float max = Math.max( portrait.width(), portrait.height() );
			float scale = max > 0 ? Math.min( 2f, 32f / max ) : 1f;
			portrait.scale.set( scale );
			portrait.x = 0;
			portrait.y = 0;
			add( portrait );
		}

		// ==================== 标题行 ====================
		float infoX = portrait != null ? 38 : 0;
		float infoW = width - infoX;

		RenderedTextBlock title = PixelScene.renderTextBlock( name, 7 );
		title.maxWidth( (int)infoW - 30 );
		title.setPos( infoX, 0 );
		add( title );

		RenderedTextBlock lv = PixelScene.renderTextBlock( "Lv." + level, 6 );
		lv.setPos( width - lv.width(), 1 );
		add( lv );

		RenderedTextBlock raceText = PixelScene.renderTextBlock( race.cn, 6 );
		raceText.setPos( infoX, 11 );
		add( raceText );

		ColorBlock dot = new ColorBlock( 6, 6, elem.color );
		dot.x = Math.min( width - 10, raceText.right() + 4 );
		dot.y = 13;
		add( dot );

		RenderedTextBlock elemText = PixelScene.renderTextBlock( elem.cn, 6 );
		elemText.setPos( dot.x + 8, 11 );
		add( elemText );

		String status = live != null ? "出战中" : (hp <= 0 ? "球内恢复中" : "待出战");
		if (live != null && live.holdFire) status += " · 停止攻击";
		else if (live != null && live.leaveOneHp) status += " · 留手捕获";
		RenderedTextBlock st = PixelScene.renderTextBlock( status, 5 );
		st.hardlight( 0xAAAAAA );
		st.setPos( infoX, 21 );
		add( st );

		float y = portrait != null ? 34 : 30;

		// ==================== 描述 ====================
		String description = "一只" + race.cn + "的" + elem.cn + "属性宠物。"
				+ (nature != null ? "性格：" + nature.cn + "。" : "")
				+ (hasTraits( t1, t2 ) ? "擅长" + traitNames( t1, t2 ) + "。" : "")
				+ (passive != PokemonMode.PASSIVE_NONE
					? "被动：" + com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef
							.nameOf( passive ) + "。" : "");
		RenderedTextBlock desc = PixelScene.renderTextBlock( description, 5 );
		desc.maxWidth( width );
		desc.hardlight( 0xBBBBBB );
		desc.setPos( 0, y );
		add( desc );
		y = desc.bottom() + 3;

		//五属性（技能增幅 / 技能缩减 / 蓝量缩减 / 技能抗性 / 蓝量恢复 / 魔抗）
		String five = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
				.fiveStatLine( nature );
		if (!five.isEmpty()){
			RenderedTextBlock statLine = PixelScene.renderTextBlock( five, 5 );
			statLine.maxWidth( width );
			statLine.hardlight( 0xAAAAAA );
			statLine.setPos( 0, y );
			add( statLine );
			y = statLine.bottom() + 2;
		}

		// ==================== HP / 蓝量双条 ====================
		y = bar( width, y, "HP", hp, hpMax, 0xFF33CC33, 0xFF5A0000 );
		y = bar( width, y, "蓝", mana, manaMax, 0xFF4A90E2, 0xFF1A2A3A );

		//实体盾牌（ShieldPool）：与护盾 Buff 分开显示
		com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldPool pool =
				live != null ? live.shieldPool() : null;
		int shieldHp = pool != null ? pool.hp() : (data != null ? data.shieldHp : -1);
		int shieldMax = pool != null ? pool.max()
				: (data != null ? PetSkillDef.shieldMaxFor( data.spriteClass ) : 0);
		if (shieldMax > 0 && shieldHp >= 0){
			y = bar( width, y, "盾牌", Math.max( 0, shieldHp ), shieldMax, 0xFFB8C4D0, 0xFF2A2F36 );
		}

		// EXP
		RenderedTextBlock expText = PixelScene.renderTextBlock(
				"EXP " + exp + "/" + (expNext > 0 ? expNext : "MAX"), 5 );
		expText.hardlight( 0x88CCFF );
		expText.setPos( 0, y );
		add( expText );
		y = expText.bottom() + 1;
		y = progress( width, y, expNext > 0 ? exp / (float)expNext : 1f, 0xFF55AAFF, 0xFF1A2A3A );

		// ==================== 2×2 属性 ====================
		y = separator( width, y );
		float colW = width / 2f;
		y = stat( colW, y, "攻击 " + dmgMin + "~" + dmgMax, "防御 " + drMin + "~" + drMax );
		y = stat( colW, y, "命中 " + acc, "闪避 " + eva );

		// ==================== 特性 ====================
		y = separator( width, y );
		RenderedTextBlock traitLabel = PixelScene.renderTextBlock( "特性", 5 );
		traitLabel.hardlight( 0xAAAAAA );
		traitLabel.setPos( 0, y );
		add( traitLabel );
		y = traitLabel.bottom() + 2;

		if (t1 < 0 && t2 < 0){
			RenderedTextBlock none = PixelScene.renderTextBlock( "无", 6 );
			none.setPos( 0, y );
			add( none );
			y = none.bottom() + 2;
		} else {
			y = traitRow( width, y, t1 );
			if (t2 >= 0) y = traitRow( width, y + 1, t2 );
		}

		// ==================== 技能图标 + 冷却（两个技能槽） ====================
		y = separator( width, y );
		RenderedTextBlock skillLabel = PixelScene.renderTextBlock( "技能", 5 );
		skillLabel.hardlight( 0xAAAAAA );
		skillLabel.setPos( 0, y );
		add( skillLabel );
		y = skillLabel.bottom() + 2;

		if (skill1 == PokemonMode.SKILL_NONE && skill2 == PokemonMode.SKILL_NONE
				&& skill3 == PokemonMode.SKILL_NONE){
			RenderedTextBlock none = PixelScene.renderTextBlock( "无", 6 );
			none.setPos( 0, y );
			add( none );
			y = none.bottom() + 2;
		} else {
			if (skill1 != PokemonMode.SKILL_NONE){
				y = skillRow( width, y, skill1, cd1 );
			}
			if (skill2 != PokemonMode.SKILL_NONE){
				y = skillRow( width, y + 2, skill2, cd2 );
			}
			if (skill3 != PokemonMode.SKILL_NONE){
				y = skillRow( width, y + 2, skill3, cd3 );
			}
		}

		// ==================== 按钮 ====================
		if (readOnly){
			RedButton btnClose = new RedButton( "关闭", 6 ){
				@Override
				protected void onClick(){
					hide();
				}
			};
			btnClose.setRect( 0, y, width, 20 );
			add( btnClose );
			resize( width, (int)(y + 24) );
			return;
		}

		RedButton btnParty = new RedButton( "查看队伍", 6 ){
			@Override
			protected void onClick(){
				hide();
				GameScene.show( new WndTamedParty() );
			}
		};
		btnParty.setRect( 0, y, (width - 3) / 2f, 20 );
		add( btnParty );

		RedButton btnClose = new RedButton( "关闭", 6 ){
			@Override
			protected void onClick(){
				hide();
			}
		};
		btnClose.setRect( btnParty.right() + 3, y, (width - 3) / 2f, 20 );
		add( btnClose );

		resize( width, (int)(y + 24) );
	}

	private CharSprite createPortrait( TamedMob live, String spriteName ){
		try {
			Class<?> c = null;
			if (live != null){
				c = live.spriteClass;
			} else if (spriteName != null && !spriteName.isEmpty()){
				c = Class.forName( spriteName );
			}
			if (c != null && CharSprite.class.isAssignableFrom( c )){
				CharSprite s = (CharSprite) Reflection.newInstance( c );
				s.idle();
				return s;
			}
		} catch (Exception ignored){
		}
		return null;
	}

	private boolean hasTraits( int t1, int t2 ){
		return t1 >= 0 || t2 >= 0;
	}

	private String traitNames( int t1, int t2 ){
		StringBuilder sb = new StringBuilder();
		if (t1 >= 0 && t1 < PetTrait.values().length) sb.append( PetTrait.values()[t1].cn );
		if (t2 >= 0 && t2 < PetTrait.values().length){
			if (sb.length() > 0) sb.append("/");
			sb.append( PetTrait.values()[t2].cn );
		}
		return sb.toString();
	}

	private float separator( int width, float y ){
		ColorBlock line = new ColorBlock( width, 1, 0x66000000 );
		line.x = 0; line.y = y; line.size( width, 1 );
		add( line );
		return y + 3;
	}

	private float bar( int width, float y, String label, int value, int max, int fillColor, int bgColor ){
		RenderedTextBlock t = PixelScene.renderTextBlock( label + " " + value + "/" + max, 5 );
		t.setPos( 0, y );
		add( t );
		y = t.bottom() + 1;
		return progress( width, y, max > 0 ? value / (float)max : 0f, fillColor, bgColor );
	}

	private float progress( int width, float y, float ratio, int fillColor, int bgColor ){
		ratio = Math.max( 0f, Math.min( 1f, ratio ) );
		ColorBlock bg = new ColorBlock( width, 3, bgColor );
		bg.x = 0; bg.y = y; bg.size( width, 3 );
		add( bg );
		if (ratio > 0){
			float fillW = Math.max( 1f, width * ratio );
			ColorBlock fill = new ColorBlock( fillW, 3, fillColor );
			fill.x = 0; fill.y = y; fill.size( fillW, 3 );
			add( fill );
		}
		return y + 5;
	}

	private float stat( float colW, float y, String left, String right ){
		RenderedTextBlock l = PixelScene.renderTextBlock( left, 6 );
		l.maxWidth( (int)colW - 2 );
		l.setPos( 0, y );
		add( l );

		RenderedTextBlock r = PixelScene.renderTextBlock( right, 6 );
		r.maxWidth( (int)colW - 2 );
		r.setPos( colW, y );
		add( r );

		return Math.max( l.bottom(), r.bottom() ) + 2;
	}

	private float traitRow( int width, float y, int traitId ){
		if (traitId < 0) return y;
		PetTrait t = PetTrait.values()[Math.max( 0, Math.min( PetTrait.values().length - 1, traitId ) )];

		TraitIcon icon = new TraitIcon( t );
		icon.x = 0;
		icon.y = y;
		add( icon );

		RenderedTextBlock name = PixelScene.renderTextBlock( t.cn, 6 );
		name.maxWidth( width - 20 );
		name.setPos( 18, y + 4 );
		add( name );

		return y + 18;
	}

	/**
	 * 技能块（玩家口径 2026-11-10）：不再点击查看，直接内联显示——
	 *   技能名
	 *   描述：……
	 *   耗蓝 X　冷却 Y
	 * 重要词与数值用 _..._ 标黄（描述里的关键词已在 PetSkillDef 中标好）。
	 */
	private float skillRow( int width, float y, final int skillId, int cd ){
		final PetSkillDef def = PetSkillDef.of( skillId );

		com.shatteredpixel.shatteredpixeldungeon.ui.PetSkillIcon icon =
				new com.shatteredpixel.shatteredpixeldungeon.ui.PetSkillIcon( skillId );
		icon.x = 0;
		icon.y = y + 1;
		if (cd > 0){
			icon.hardlight( 0.55f, 0.55f, 0.55f );
			icon.alpha( 0.7f );
		}
		add( icon );

		float tx = 20;
		float tw = width - tx;

		RenderedTextBlock name = PixelScene.renderTextBlock( def.cn, 7 );
		name.maxWidth( (int)tw );
		name.setPos( tx, y );
		add( name );

		RenderedTextBlock desc = PixelScene.renderTextBlock( "描述：" + def.description, 6 );
		desc.maxWidth( (int)tw );
		desc.setPos( tx, name.bottom() + 1 );
		add( desc );

		RenderedTextBlock meta = PixelScene.renderTextBlock(
				"耗蓝 _" + def.manaCost + "_　冷却 "
						+ (cd > 0 ? "_" + cd + "_ 回合" : "_就绪_"), 6 );
		meta.maxWidth( (int)tw );
		meta.setPos( tx, desc.bottom() + 1 );
		add( meta );

		return Math.max( icon.y + 16, meta.bottom() ) + 4;
	}
}
