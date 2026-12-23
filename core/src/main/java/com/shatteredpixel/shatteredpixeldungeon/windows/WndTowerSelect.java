package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.StoneMaterial;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.WoodMaterial;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.Image;

/** A blueprint list: even unavailable buildings can be inspected. */
public class WndTowerSelect extends WorkshopWindow {
	private static final TowerType[] TYPES = {TowerType.SPEAR,TowerType.BARRACKS,TowerType.CRYSTAL,TowerType.ICE};
	private final Hero hero;

	public WndTowerSelect(Hero hero){
		super(msg("build"));
		this.hero = hero;
		String stock = msg("stock",wood(),stone(),EngineerMaterials.energy());
		RenderedTextBlock t = label(stock,6,0,(header-8)/2,MINT);
		alignRight(t,w-2);
		for (int i=0; i<=TYPES.length; i++){
			TowerType type = i == TYPES.length ? null : TYPES[i];
			String reason=blocked(type);
			int time = hero.buff(EngineerTalentFuncs.VigorBuff.class)!=null ? 0
					: type==null ? (int)SandbagBuild.BUILD_TURNS : EngineerBalance.buildTurns(hero,type);
			card(i,icon(type),name(type),price(type)+"  "+msg("turns",time),
					reason==null ? msg("ready") : reason, reason==null?MINT:WARN, ()->details(type));
		}
		footer(msg("buildtip",count(null),EngineerBalance.MAX_TOWERS_PER_LEVEL,EngineerBalance.BUILD_RANGE));
	}

	private int wood(){return EngineerMaterials.count(hero,WoodMaterial.class);}
	private int stone(){return EngineerMaterials.count(hero,StoneMaterial.class);}
	private int count(TowerType filter){
		int found=0;
		for (Char c:Actor.chars()){
			if (c instanceof Tower && (filter==null || ((Tower)c).type==filter)) found++;
		}
		return found;
	}

	private Image icon(TowerType type){
		if (type==null) return new Image("sprites/engineer/sandbag.png");
		String dir="sprites/elfdefense/";
		switch (type){
			case SPEAR: return new Image(dir+"tower_spear.png",0,0,200,300);
			case BARRACKS: return new Image(dir+"tower_barracks.png",0,0,111,89);
			case CRYSTAL: return new Image(dir+"tower_crystal.png",0,0,480,460);
			default: return new Image(dir+"tower_ice_cannon.png",0,0,240,240);
		}
	}

	private String name(TowerType type){return msg(type==null?"sandbag":type.name());}

	private String price(TowerType type){
		String cost=msg("wood")+" "+(type==null?SandbagBuild.WOOD_COST:EngineerBalance.woodCost(type));
		if (type==null) return cost+"  "+msg("hunger")+" "+(int)SandbagBuild.HUNGER_COST;
		if (EngineerBalance.stoneCost(type)>0) cost+="  "+msg("stone")+" "+EngineerBalance.stoneCost(type);
		if (EngineerBalance.energyCost(type)>0) cost+="  "+msg("energy")+" "+EngineerBalance.energyCost(type);
		return cost;
	}

	private String blocked(TowerType type){
		if (hero != Dungeon.hero || !EngineerBuild.canUseBuild(hero)) return msg("locked");
		if (type==null){
			if (!SandbagBuild.isUnlocked(hero)) return msg("locked");
			return SandbagBuild.woodCount(hero)>=SandbagBuild.WOOD_COST ? null : msg("short");
		}
		if (!EngineerBuild.isUnlocked(hero,type)) return msg("t3");
		if (!EngineerBuildCooldown.ready(hero,type)) return msg("cd",EngineerBuildCooldown.remaining(hero,type));
		if (count(null)>=EngineerBalance.MAX_TOWERS_PER_LEVEL
				|| count(type)>=EngineerBalance.maxPerType(hero,type)) return msg("limit");
		return EngineerMaterials.hasFor(hero,type)?null:msg("short");
	}

	private String info(TowerType type){
		if (type==null) return msg("sand_info");
		switch(type){
			case BARRACKS: return msg("barracks_info",EngineerBalance.soldierCount(1),EngineerBalance.optionalFoodCost(type));
			case SPEAR: return msg("spear_info",EngineerBalance.damageText(type,1),EngineerBalance.rangeCells(type,1));
			case CRYSTAL: return msg("crystal_info",EngineerBalance.rangeCells(type,1));
			default: return msg("ice_info",EngineerBalance.damageText(type,1),EngineerBalance.rangeCells(type,1));
		}
	}

	private void details(TowerType type){
		String why=blocked(type);
		StringBuilder text=new StringBuilder(info(type));
		text.append("\n\n").append(msg("needed")).append(" ").append(price(type));
		text.append("\n").append(msg("stock",wood(),stone(),EngineerMaterials.energy()));
		if (type!=null) text.append("\n").append(msg("cap",count(type),EngineerBalance.maxPerType(hero,type),
				EngineerBalance.buildCooldown(type))).append("\n").append(msg("remove"));
		if (why!=null) text.append("\n\n").append(why);
		boolean ready=why==null;
		String[] choices=ready?new String[]{msg("place"),msg("back")}:new String[]{msg("back")};
		GameScene.show(new WndOptions(name(type),text.toString(),choices){
			@Override protected void onSelect(int index){
				if (index!=0 || !ready || WndTowerSelect.this.parent==null || blocked(type)!=null) return;
				WndTowerSelect.this.hide();
				if (type==null) SandbagBuild.startBuild(hero);
				else EngineerBuild.startBuild(hero,type);
			}
		});
	}
}
