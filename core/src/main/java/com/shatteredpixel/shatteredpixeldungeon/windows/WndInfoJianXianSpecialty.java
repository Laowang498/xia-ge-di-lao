/*
 * 虾哥地牢 —— 剑仙「专精」详情窗（千万剑决 / 盘古重剑）。
 *
 * 剑仙没有 HeroSubClass，T3 天赋靠专精注入；本窗口按原版子职业页的格式，
 * 显示该专精的 T3 天赋，避免选人/局内信息页的「专精」标签空白。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentsPane;

import java.util.ArrayList;
import java.util.LinkedHashMap;

public class WndInfoJianXianSpecialty extends WndTitledMessage {

	public WndInfoJianXianSpecialty( int spec ) {

		super(
				new TalentIcon( spec == JianXianTalentFuncs.SPEC_FORMATION
						? Talent.JX_FORMATION : Talent.JX_ENHANCE ),
				Messages.get( JianXianTalentFuncs.class,
						spec == JianXianTalentFuncs.SPEC_FORMATION
								? "specialty_formation" : "specialty_pangu" ),
				Messages.get( JianXianTalentFuncs.class,
						spec == JianXianTalentFuncs.SPEC_FORMATION
								? "specialty_formation_desc" : "specialty_pangu_desc" ) );

		ArrayList<LinkedHashMap<Talent, Integer>> talentList = new ArrayList<>();
		for (int i = 0; i < 3; i++){
			talentList.add( new LinkedHashMap<>() );
		}

		LinkedHashMap<Talent, Integer> t3 = talentList.get( 2 );
		if (spec == JianXianTalentFuncs.SPEC_FORMATION){
			for (Talent t : new Talent[]{ Talent.JX_FORMATION, Talent.JX_PROFICIENCY,
					Talent.JX_FLYING_SWORD, Talent.JX_RIDE_SWORD }){
				t3.put( t, 0 );
			}
		} else {
			for (Talent t : new Talent[]{ Talent.JX_ENHANCE, Talent.JX_GREAT_PARRY,
					Talent.JX_BUILD_WALL }){
				t3.put( t, 0 );
			}
		}

		TalentsPane.TalentTierPane talentPane =
				new TalentsPane.TalentTierPane( t3, 3, TalentButton.Mode.INFO );
		talentPane.title.text( Messages.titleCase( Messages.get( WndHeroInfo.class, "talents" ) ) );
		talentPane.setRect( 0, height + 5, width, talentPane.height() );
		add( talentPane );
		resize( width, (int) talentPane.bottom() );
	}

	@Override
	protected float targetHeight() {
		return super.targetHeight() - 40;
	}
}
