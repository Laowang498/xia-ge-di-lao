package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.CraftPlan;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerCraft;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.EngineerCraft.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;

/** Manual 3x3 placement or a guided recipe. A ghost icon never consumes an item. */
public class WndCrafting extends WorkshopWindow {
	private final Hero hero;
	private final CraftPlan plan;
	private final Slot[] slots = new Slot[9];
	private final RedButton craftBtn;
	private final RenderedTextBlock status, hint, usage;
	private final boolean preview;
	private final int panelX,panelY,panelW;
	private Image product;
	private int revision;

	public WndCrafting(Hero hero){ this(hero, null); }

	WndCrafting(Hero hero, Recipe readOnly){
		super(msg("title"));
		this.hero=hero;
		preview=readOnly!=null;
		plan=new CraftPlan(hero);
		if (preview) plan.select(readOnly);
		RenderedTextBlock cd = label(msg(preview?"cd":"cost_cd",preview?EngineerCraft.cooldownRemaining(hero):EngineerCraft.COOLDOWN_TURNS),
				6,0,(header-8)/2,preview?WARN:INK);
		alignRight(cd,w-3);

		int side=wide?26:27, span=side*3+4, gx=wide?4:(w-span)/2, gy=header+1;
		for (int i=0; i<9; i++){
			Slot slot = slots[i] = new Slot(i);
			slot.setRect(gx+(i%3)*(side+2),gy+(i/3)*(side+2),side,side);
			slot.active=!preview;
			add(slot);
		}
		panelX=wide?gx+span+6:2;
		panelY=wide?gy:gy+span+3;
		panelW=w-2-panelX;
		bar(panelX,panelY,panelW,h-41-panelY,0xFF202A34);
		bar(panelX,panelY,panelW,1,0xFF947947);
		status = label(msg("manual"),8,panelX+22,panelY+5,GOLD);
		usage = label("",6,panelX+4,panelY+(wide?24:18),INK);
		hint = label(msg("how"),6,panelX+4,panelY+21,INK);
		int split=w/2;
		if (preview){
			craftBtn=null;
			button(msg("back"),1,h-38,w-2,36,()->{
				hide();
				if (CraftPlan.canBrowse(hero)) GameScene.show(new WndCraftBook(hero,null));
			});
		} else {
			RedButton book=button(msg("book"),1,h-38,split-2,17,()->GameScene.show(new WndCraftBook(hero,this)));
			book.textColor(GOLD);
			int mid=(w-split)/2;
			button(msg("reset"),split,h-38,mid-1,17,()->{plan.clear(); refresh();});
			button(msg("recycle"),split+mid,h-38,w-split-mid-1,17,this::openRecyclePicker);
			button(msg("cancel"),1,h-19,split-2,18,this::onBackPressed);
			craftBtn=button(msg("craft"),split,h-19,w-split-1,18,this::craft);
		}
		refresh();
	}

	void select(Recipe recipe){
		if (preview || !CraftPlan.canAct(hero)) return;
		plan.select(recipe);
		refresh();
	}

	private boolean active(int ticket){
		return !preview && ticket==revision && parent!=null && CraftPlan.canAct(hero);
	}

	private void onSlotClicked(int i){
		if (!active(revision)) return;
		if (plan.amount(i)>0){
			plan.remove(i);
			refresh();
			return;
		}
		Blueprint bp=plan.blueprint();
		if (bp!=null){
			if (bp.kind(i)==Kind.EMPTY) return;
			if (plan.fillStock(i)){ refresh(); return; }
			if (stock(bp.kind(i))){ GLog.w(msg("short")); return; }
		}
		final int ticket=++revision;
		GameScene.show(new WndBag(hero.belongings.backpack,new WndBag.ItemSelector(){
			@Override public String textPrompt(){ return bp==null ? msg("choose") : msg("choose_kind",msg(bp.kind(i).name())); }
			@Override public boolean itemSelectable(Item item){ return plan.available(i,item)>0; }
			@Override public void onSelect(Item item){
				if (item==null || !active(ticket)) return;
				int available=plan.available(i,item);
				if (available<=0) return;
				if (bp==null && stock(EngineerCraft.kindOf(item)) && available>1){
					GameScene.show(new WndCraftQuantity(item,available,n->{
						if (active(ticket) && plan.place(i,item,n)) refresh();
					}));
				} else if (plan.place(i,item,1)) refresh();
			}
		}));
	}

	private static boolean stock(Kind k){ return k==Kind.WOOD || k==Kind.STONE || k==Kind.IRON; }

	private void refresh(){
		revision++;
		Recipe matched=plan.match();
		Blueprint bp=plan.blueprint();
		Recipe target=bp!=null ? bp.recipe : matched;
		if (craftBtn!=null) craftBtn.enable(matched!=null && CraftPlan.canAct(hero));
		for (Slot slot:slots) slot.refresh(bp);
		if (product!=null){product.killAndErase();product.destroy();}
		product=target==null ? new ItemSprite(ItemSpriteSheet.ARTIFACT_TOOLKIT) : resultIcon(target);
		center(product,panelX+2,panelY+2,18,17);
		status.text(target==null?msg("manual"):msg(target.name())+" ×1");
		status.hardlight(matched!=null?MINT:GOLD);
		hint.hardlight(INK);
		String body = msg("how");
		if (preview) body=msg("read_only");
		else if (matched!=null) { body=msg("valid"); hint.hardlight(MINT); }
		else if (bp!=null){
			for (int i=0;i<9;i++){
				if (bp.amount(i)==0 || plan.amount(i)>0) continue;
				Kind k=bp.kind(i);
				int owned=CraftPlan.owned(hero,k), n=bp.required(k);
				body=owned<n ? msg("missing",msg(k.name()),n-owned,owned,n)
						: msg(stock(k)?"refill":"choose_kind",msg(k.name()));
				hint.hardlight(owned<n?WARN:GOLD);
				break;
			}
		}
		usage.visible=target!=null;
		if (target!=null){
			usage.text(msg("use_"+target.name()));
			fit(usage,panelW-8);
		}
		hint.setPos(panelX+4,panelY+(target==null?21:wide?46:29));
		if (target==null) hint.text(body,panelW-8);
		else {
			hint.text(body,panelW-8);
			if (!wide && hint.height()>11){
				hint.maxWidth(Integer.MAX_VALUE);
				fit(hint,panelW-8);
			}
		}
	}

	private void craft(){
		final Recipe expected=plan.match();
		if (expected==null || !active(revision)) return;
		final Item special=plan.special();
		final int ticket=++revision;
		if (special==null) finish(ticket,expected);
		else GameScene.show(new WndOptions(msg("confirm"),msg("spend",special.name(),msg(expected.name())),
				msg("craft"),msg("cancel")){
			@Override protected void onSelect(int index){
				if (index==0 && plan.special()==special) finish(ticket,expected);
				else if (revision==ticket) revision++;
			}
			@Override public void onBackPressed(){
				if (revision==ticket) revision++;
				super.onBackPressed();
			}
		});
	}

	private void finish(int ticket, Recipe expected){
		if (!active(ticket)) return;
		revision++;
		CraftPlan.Result result=plan.commit(expected);
		if (result==CraftPlan.Result.INVALID){
			GLog.w(msg("stale")); plan.clear(); refresh(); return;
		}
		GLog.p(msg(result==CraftPlan.Result.ON_FLOOR?"floor":"made",msg(expected.name())));
		hide();
	}

	private boolean recyclable(Item item){
		return EngineerCraft.isRecyclable(hero,item) && plan.reserved(item)==0;
	}

	private void openRecyclePicker(){
		if (!active(revision)) return;
		int ticket=++revision;
		GameScene.show(new WndBag(hero.belongings.backpack,new WndBag.ItemSelector(){
			@Override public String textPrompt(){ return msg("pick_recycle"); }
			@Override public boolean itemSelectable(Item item){ return recyclable(item); }
			@Override public void onSelect(Item item){
				if (active(ticket) && recyclable(item)) confirmRecycle(item);
			}
		}));
	}

	private void confirmRecycle(Item item){
		final int ticket=++revision, qty=item.quantity(), iron=EngineerCraft.recycleIron(item);
		GameScene.show(new WndOptions(msg("recycle"),msg("refund",item.name(),qty,qty-1,iron),
				msg("recycle_one"),msg("cancel")){
			@Override protected void onSelect(int index){
				if (!WndCrafting.this.active(ticket)) return;
				revision++;
				if (index!=0) return;
				if (recyclable(item) && qty==item.quantity() && iron==EngineerCraft.recycleIron(item)){
					EngineerCraft.recycle(hero,item);
				}
				refresh();
			}
			@Override public void onBackPressed(){
				if (revision==ticket) revision++;
				super.onBackPressed();
			}
		});
	}

	@Override public void onBackPressed(){
		// Only reservations belong to this window; never detach someone else's cooldown.
		revision++;
		plan.clear();
		hide();
	}

	private static int sample(Kind kind){
		switch(kind){
			case WOOD: return ItemSpriteSheet.WOOD_MATERIAL_ICON;
			case STONE: return ItemSpriteSheet.STONE_MATERIAL_ICON;
			case IRON: return ItemSpriteSheet.IRON_MATERIAL_ICON;
			case RUNE: return ItemSpriteSheet.STONE_HOLDER;
			case MELEE: return ItemSpriteSheet.SWORD;
			default: return ItemSpriteSheet.WEAPON_HOLDER;
		}
	}

	private final class Slot extends Button {
		private final int i;
		private final ColorBlock frame = new ColorBlock(1,1,0xFFFFFFFF);
		private final ColorBlock tile = new ColorBlock(1,1,0xFF18212A);
		private final RenderedTextBlock plus = PixelScene.renderTextBlock("+",9);
		private final RenderedTextBlock number = PixelScene.renderTextBlock(6);
		private ItemSprite icon;
		Slot(int index){
			i=index;
			add(frame); add(tile); add(plus); add(number);
			plus.hardlight(0x79929D);
		}

		void refresh(Blueprint bp){
			frame.x=x; frame.y=y; frame.size(width,height);
			tile.x=x+1; tile.y=y+1; tile.size(width-2,height-2);
			if (icon!=null){icon.killAndErase();icon.destroy();icon=null;}
			Item item=plan.item(i);
			boolean ghost=item==null && bp!=null && bp.amount(i)>0;
			frame.hardlight(item!=null ? 0x639E94 : ghost ? 0xC89557 : 0x3B4C56);
			plus.visible=item==null && bp==null;
			plus.setPos(PixelScene.align(x+(width-plus.width())/2f),PixelScene.align(y+(height-plus.height())/2f));
			number.visible=false;
			if (item!=null || ghost){
				icon=ghost ? new ItemSprite(sample(bp.kind(i))) : new ItemSprite(item);
				if (ghost){ icon.brightness(2f); icon.alpha(0.78f); }
				icon.x=PixelScene.align(x+(width-icon.width())/2f);
				icon.y=PixelScene.align(y+(height-icon.height())/2f-1);
				add(icon);
				int n=ghost?bp.amount(i):plan.amount(i);
				number.visible=true;
				number.text(ghost && n==1?"?":String.valueOf(n));
				number.hardlight(ghost ? GOLD : PAPER);
				number.setPos(x+width-number.width()-2,y+height-number.height()-2);
				bringToFront(number);
			}
		}
		@Override protected void onClick(){ onSlotClicked(i); }
	}
}
