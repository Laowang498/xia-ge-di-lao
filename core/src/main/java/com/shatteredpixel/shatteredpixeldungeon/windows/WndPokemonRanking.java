/*
 * 宝可梦模式·排行榜详情（玩家口径 2026-11-10）
 * 两页签：
 *   统计 —— 得分 / 游戏时长 / 最高层数 / 地牢种子 / 怪物击杀数 / 宠物总等级 / 宠物最高伤害
 *   宠物 —— 结算时携带的宠物（出战 + 待命 + 球内），点击打开只读详细属性
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.PokemonRankings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetElement;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetRace;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.watabou.noosa.Group;
import com.watabou.noosa.ui.Component;

public class WndPokemonRanking extends WndTabbed {

	private static final int WIDTH = 150;
	private static final int HEIGHT = 178;

	private static String homeResText( PokemonRankings.Record record ){
		if (record == null || record.homeDropWood < 0 || record.homeDropStone < 0
				|| record.homeDropFood < 0 || record.homeDropIron < 0){
			return "-";
		}
		return "木" + record.homeDropWood + " 石" + record.homeDropStone
				+ " 食" + record.homeDropFood + " 铁" + record.homeDropIron;
	}

	private final PokemonRankings.Record record;

	public WndPokemonRanking( PokemonRankings.Record rec ){
		super();
		this.record = rec;

		resize( WIDTH, HEIGHT );

		Group[] pages = { new StatsPage(), new PetsPage() };
		Icons[] icons = { Icons.RANKINGS, Icons.BACKPACK_LRG };

		for (int i = 0; i < pages.length; i++){
			add( pages[i] );
			add( new PKTab( icons[i], pages[i] ) );
		}

		layoutTabs();
		select( 0 );
	}

	private class PKTab extends IconTab {

		private final Group page;

		PKTab( Icons icon, Group page ){
			super( Icons.get( icon ) );
			this.page = page;
		}

		@Override
		public void select( boolean value ){
			super.select( value );
			page.visible = value;
		}
	}

	// ==================== 统计页 ====================

	private class StatsPage extends Group {

		StatsPage(){
			float y = 0;

			RenderedTextBlock head = PixelScene.renderTextBlock(
					(record.win ? "胜利" : "失败") + " · " + record.date(), 6 );
			head.hardlight( record.win ? 0xFFFF66 : 0xDDDDDD );
			head.maxWidth( WIDTH );
			head.setPos( 0, y );
			add( head );
			y = head.bottom() + 4;

			y = stat( "得分", Integer.toString( record.score ), y );
			y = stat( "游戏时长", record.durationText(), y );
			y = stat( "最高层数", "第 " + record.depth + " 层", y );
			y = stat( "地牢种子", record.seedText(), y );
			y = stat( "怪物击杀数", Integer.toString( record.kills ), y );
			y = stat( "宠物总等级", Integer.toString( record.petTotalLevel ), y );
			y = stat( "宠物最高伤害", Integer.toString( record.petMaxDamage ), y );
			y = stat( "家园资源", homeResText(record), y );
		}

		private float stat( String label, String value, float y ){
			RenderedTextBlock l = PixelScene.renderTextBlock( label, 5 );
			l.hardlight( 0x999999 );
			l.setPos( 0, y );
			add( l );

			RenderedTextBlock v = PixelScene.renderTextBlock( "_" + value + "_", 6 );
			v.maxWidth( WIDTH - 48 );
			v.setPos( WIDTH - v.width(), y - 1 );
			add( v );

			return y + 12;
		}
	}

	// ==================== 宠物页 ====================

	private class PetsPage extends Group {

		private final Component content;
		private final ScrollPane pane;

		PetsPage(){
			content = new Component();
			pane = new ScrollPane( content );
			add( pane );

			float y = 0;

			if (record.pets.isEmpty()){
				RenderedTextBlock none = PixelScene.renderTextBlock( "本局没有携带宠物", 6 );
				none.hardlight( 0xAAAAAA );
				none.setPos( 0, 0 );
				content.add( none );
				y = none.bottom() + 2;
			} else {
				for (PokemonMode.PetData pet : record.pets){
					PetRow row = new PetRow( pet );
					row.setRect( 0, y, WIDTH, 26 );
					content.add( row );
					y += 28;
				}
			}

			content.setSize( WIDTH, y );
		}

		@Override
		public void update(){
			super.update();
			if (camera() != null && pane.width() == 0){
				pane.setRect( 0, 0, WIDTH, HEIGHT - 18 );
			}
		}
	}

	private static class PetRow extends Button {

		private final PokemonMode.PetData pet;
		private RenderedTextBlock name;
		private RenderedTextBlock info;
		private RenderedTextBlock skills;

		PetRow( PokemonMode.PetData pet ){
			super();
			this.pet = pet;

			name = PixelScene.renderTextBlock( pet.name, 6 );
			add( name );

			PetRace race = PetRace.values()[Math.max( 0, Math.min( PetRace.values().length - 1, pet.race ) )];
			PetElement elem = PetElement.values()[Math.max( 0, Math.min( PetElement.values().length - 1, pet.element ) )];

			info = PixelScene.renderTextBlock(
					"Lv." + pet.level + "  " + race.cn + " · " + elem.cn
							+ "  HP " + pet.hp + "/" + pet.hpMax
							+ "  蓝 " + pet.mana + "/" + pet.manaMax(), 5 );
			info.hardlight( 0xBBBBBB );
			add( info );

			StringBuilder sb = new StringBuilder();
			for (int slot = 0; slot < 3; slot++){
				int id = pet.skillAt( slot );
				if (id == PokemonMode.SKILL_NONE) continue;
				if (sb.length() > 0) sb.append( " / " );
				sb.append( PetSkillDef.nameOf( id ) );
			}
			skills = PixelScene.renderTextBlock( sb.length() > 0 ? sb.toString() : "无技能", 5 );
			skills.hardlight( 0xD8B44A );
			add( skills );
		}

		@Override
		protected void layout(){
			super.layout();

			name.setPos( x + 2, y );
			info.maxWidth( (int)width - 4 );
			info.setPos( x + 2, name.bottom() + 1 );
			skills.maxWidth( (int)width - 4 );
			skills.setPos( x + 2, info.bottom() + 1 );
		}

		@Override
		protected void onClick(){
			ShatteredPixelDungeon.scene().addToFront( new WndTamedInfo( null, pet, true ) );
		}
	}
}
