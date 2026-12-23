package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.CraftPlan;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerCraft;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerCraft.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;

/** The recipe book is also accessible in read-only mode during the craft cooldown. */
public class WndCraftBook extends WorkshopWindow {
	private final Hero hero;
	private final WndCrafting bench;

	public WndCraftBook(Hero hero, WndCrafting bench){
		super(msg("book"));
		this.hero=hero;
		this.bench=bench;
		RenderedTextBlock tier=label(msg("tier",EngineerCraft.craftTalentLevel(hero)),6,0,(header-8)/2,GOLD);
		alignRight(tier,w-2);
		for (Recipe recipe:Recipe.values()){
			Blueprint bp = new Blueprint(recipe);
			StringBuilder needs=new StringBuilder();
			boolean enough=true;
			for (Kind kind:Kind.values()){
				int n=bp.required(kind);
				if (n==0) continue;
				int have=CraftPlan.owned(hero,kind);
				if (have<n) enough=false;
				if (needs.length()>0) needs.append("  ");
				needs.append(msg(kind.name())).append(" ").append(have).append("/").append(n);
			}
			card(recipe.ordinal(),resultIcon(recipe),
					msg(recipe.name())+" ×1",needs.toString(),
					enough?msg("enough"):msg("short"),enough?MINT:WARN,()->open(recipe));
		}
		footer(bench==null ? msg("cooling",EngineerCraft.cooldownRemaining(hero)) : msg("booktip"));
	}

	private void open(Recipe recipe){
		if (parent==null || !CraftPlan.canBrowse(hero)) return;
		hide();
		if (bench!=null){
			if (bench.parent!=null && CraftPlan.canAct(hero)) bench.select(recipe);
		} else {
			GameScene.show(new WndCrafting(hero,recipe));
		}
	}
}
