/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.QuickSlot;
import com.shatteredpixel.shatteredpixeldungeon.SPDAction;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HoldFast;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTerrainTilemap;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndKeyBindings;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndQuickBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUseItem;
import com.watabou.input.ControllerHandler;
import com.watabou.input.GameAction;
import com.watabou.input.KeyBindings;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Image;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Point;
import com.watabou.utils.PointF;

import java.util.ArrayList;

public class Toolbar extends Component {

	private Tool btnWait;
	private Image chessRefreshIcon;
	private Tool btnSearch;
	private Tool btnInventory;
	private QuickslotTool[] btnQuick;
	private SlotSwapTool btnSwap;

	//「双击角色互动」天赋的独立按键（显示在背包按钮上方）
	private TalentQuickButton[] talentBtns;
	//罡气护符「摧毁陷阱」主动键：与天赋快捷键同款，可长按自由摆放
	private GasShieldQuickButton gasShieldBtn;
	//机关师「能工巧匠」制作主动键（M5 重制 F3a）
	private EngineerCraftButton craftBtn;
	//宝可梦模式：宠物主动技能键（与天赋快捷键同一竖排，显示在最上方）
	private PetSkillButton[] petSkillBtns;
	/** 每帧排版复用，避免 layoutTalentButtons 每帧新建 ArrayList。 */
	private final ArrayList<PetSkillButton> petAutoScratch = new ArrayList<>();
	//天赋快捷键整体上移量（px）：为底部从工具栏向上叠出的拾取/物品信息指示条让位，
	//26 ≈ 一条指示条高度（Tag.SIZE=24）+ 上下各 1px 间隔
	//（供 GameScene.talentForbiddenRects 计算「底部工具栏带」禁区时共用，勿改成 private）
	public static final float TALENT_BTN_RAISE = 26f;
	
	private PickedUpItem pickedUp;
	
	private boolean lastEnabled = true;
	public boolean examining = false;
	private boolean chessExamining;

	//「大奖」演出：背包按钮放大脉冲的剩余时间与总时长
	private float invPulseTime = 0f;
	private float invPulseDuration = 0f;

	private static Toolbar instance;

	public enum Mode {
		SPLIT,
		GROUP,
		CENTER
	}
	
	public Toolbar() {
		super();

		instance = this;

		height = btnInventory.height();
	}

	@Override
	public synchronized void destroy() {
		super.destroy();
		if (instance == this) instance = null;
	}

	@Override
	protected void createChildren() {

		add(btnSwap = new SlotSwapTool(128, 0, 21, 23));

		btnQuick = new QuickslotTool[QuickSlot.SIZE];
		for (int i = 0; i < btnQuick.length; i++){
			add( btnQuick[i] = new QuickslotTool(64, 0, 22, 24, i) );
		}

		//hidden button for quickslot selector keybind
		add(new Button(){
			@Override
			protected void onClick() {
				if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.restrictsHeroActions()) return;
				if (QuickSlotButton.targetingSlot != -1){
					int cell = QuickSlotButton.autoAim(QuickSlotButton.lastTarget, Dungeon.quickslot.getItem(QuickSlotButton.targetingSlot));

					if (cell != -1){
						GameScene.handleCell(cell);
					} else {
						//couldn't auto-aim, just target the position and hope for the best.
						GameScene.handleCell( QuickSlotButton.lastTarget.pos );
					}
					return;
				}

				if (Dungeon.hero != null && Dungeon.hero.ready && !GameScene.cancel()) {

					String[] slotNames = new String[6];
					Image[] slotIcons = new Image[6];
					for (int i = 0; i < 6; i++){
						Item item = Dungeon.quickslot.getItem(i);

						if (item != null && !Dungeon.quickslot.isPlaceholder(i) &&
								(!Dungeon.hero.belongings.lostInventory() || item.keptThroughLostInventory())){
							slotNames[i] = Messages.titleCase(item.name());
							slotIcons[i] = new ItemSprite(item);
						} else {
							slotNames[i] = Messages.get(Toolbar.class, "quickslot_assign");
							slotIcons[i] = new ItemSprite(ItemSpriteSheet.SOMETHING);
						}
					}

					String info = "";
					if (ControllerHandler.controllerActive){
						info += KeyBindings.getKeyName(KeyBindings.getFirstKeyForAction(GameAction.LEFT_CLICK, true)) + ": " + Messages.get(Toolbar.class, "quickslot_select") + "\n";
						info += KeyBindings.getKeyName(KeyBindings.getFirstKeyForAction(GameAction.RIGHT_CLICK, true)) + ": " + Messages.get(Toolbar.class, "quickslot_assign") + "\n";
						info += KeyBindings.getKeyName(KeyBindings.getFirstKeyForAction(GameAction.BACK, true)) + ": " + Messages.get(Toolbar.class, "quickslot_cancel");
					} else {
						info += Messages.get(WndKeyBindings.class, SPDAction.LEFT_CLICK.name()) + ": " + Messages.get(Toolbar.class, "quickslot_select") + "\n";
						info += Messages.get(WndKeyBindings.class, SPDAction.RIGHT_CLICK.name()) + ": " + Messages.get(Toolbar.class, "quickslot_assign") + "\n";
						info += KeyBindings.getKeyName(KeyBindings.getFirstKeyForAction(GameAction.BACK, false)) + ": " + Messages.get(Toolbar.class, "quickslot_cancel");
					}

					Game.scene().addToFront(new RadialMenu(Messages.get(Toolbar.class, "quickslot_prompt"), info, slotNames, slotIcons) {
						@Override
						public void onSelect(int idx, boolean alt) {
							Item item = Dungeon.quickslot.getItem(idx);

							if (item == null || Dungeon.quickslot.isPlaceholder(idx)
									|| (Dungeon.hero.belongings.lostInventory() && !item.keptThroughLostInventory())
									|| alt){
								//TODO would be nice to use a radial menu for this too
								// Also a bunch of code could be moved out of here into subclasses of RadialMenu
								GameScene.selectItem(new WndBag.ItemSelector() {
									@Override
									public String textPrompt() {
										return Messages.get(QuickSlotButton.class, "select_item");
									}

									@Override
									public boolean itemSelectable(Item item) {
										return item.defaultAction() != null;
									}

									@Override
									public void onSelect(Item item) {
										if (item != null) {
											QuickSlotButton.set(idx, item);
										}
									}
								});
							} else {

								item.execute(Dungeon.hero);
								if (item.usesTargeting) {
									QuickSlotButton.useTargeting(idx);
								}
							}
							super.onSelect(idx, alt);
						}
					});
				}
			}

			@Override
			public GameAction keyAction() {
				if (btnWait.active && !com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.restrictsHeroActions()) return SPDAction.QUICKSLOT_SELECTOR;
				else				return null;
			}
		});
		
		add(btnWait = new Tool(24, 0, 20, 26) {
			@Override
			protected void onClick() {
				if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.restrictsHeroActions()) {
					com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.refreshAllShop();
					return;
				}
				if (Dungeon.hero != null &&  Dungeon.hero.ready && !GameScene.cancel()) {
					examining = false;
					Dungeon.hero.rest(false);
				}
			}
			
			@Override
			public GameAction keyAction() {
				return SPDAction.WAIT;
			}

			@Override
			public GameAction secondaryTooltipAction() {
				if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.restrictsHeroActions()) {
					return null;
				}
				return SPDAction.WAIT_OR_PICKUP;
			}

			@Override
			protected String hoverText() {
				if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.restrictsHeroActions()) {
					int freeCharges = com.shatteredpixel.shatteredpixeldungeon.ChessClassBonus.freeRefreshAllCharges();
					if (freeCharges > 0) {
						return Messages.get(Toolbar.class, "chess_refresh_free", freeCharges);
					}
					return Messages.get(Toolbar.class, "chess_refresh",
							com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.REFRESH_ALL_COST);
				}
				return Messages.titleCase(Messages.get(WndKeyBindings.class, "wait"));
			}

			protected boolean onLongClick() {
				if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.restrictsHeroActions()) {
					onClick();
					return true;
				}
				if (Dungeon.hero != null && Dungeon.hero.ready && !GameScene.cancel()) {
					examining = false;
					Dungeon.hero.rest(true);
				}
				return true;
			}
		});
		btnWait.icon( 176, 0, 16, 16 );
		chessRefreshIcon = Icons.get( Icons.REPEAT );
		chessRefreshIcon.hardlight( 0xFFD966 );
		btnWait.setAltIcon( chessRefreshIcon );

		//hidden button for rest keybind
		add(new Button(){
			@Override
			protected void onClick() {
				if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.restrictsHeroActions()) return;
				if (Dungeon.hero != null && Dungeon.hero.ready && !GameScene.cancel()) {
					examining = false;
					Dungeon.hero.rest(true);
				}
			}

			@Override
			public GameAction keyAction() {
				if (btnWait.active && !com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.restrictsHeroActions()) return SPDAction.REST;
				else				return null;
			}
		});

		//hidden button for wait / pickup keybind
		add(new Button(){
			@Override
			protected void onClick() {
				if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.restrictsHeroActions()) return;
				if (Dungeon.hero != null && Dungeon.hero.ready && !GameScene.cancel()) {
					Dungeon.hero.waitOrPickup = true;
					if ((Dungeon.level.heaps.get(Dungeon.hero.pos) != null || Dungeon.hero.canSelfTrample())
						&& Dungeon.hero.handle(Dungeon.hero.pos)){
						//trigger hold fast here, even if the hero didn't specifically wait
						if (Dungeon.hero.hasTalent(Talent.HOLD_FAST)){
							Buff.affect(Dungeon.hero, HoldFast.class).pos = Dungeon.hero.pos;
						}
						Dungeon.hero.next();
					} else {
						examining = false;
						Dungeon.hero.rest(false);
					}
				}
			}

			protected boolean onLongClick() {
				if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.restrictsHeroActions()) return true;
				if (Dungeon.hero != null && Dungeon.hero.ready && !GameScene.cancel()) {
					examining = false;
					Dungeon.hero.rest(true);
				}
				return true;
			}

			@Override
			public GameAction keyAction() {
				if (btnWait.active && !com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.restrictsHeroActions()) return SPDAction.WAIT_OR_PICKUP;
				else				return null;
			}
		});
		
		add(btnSearch = new Tool(44, 0, 20, 26) {
			@Override
			protected void onClick() {
				if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.restrictsHeroActions()) {
					chessExamining = !chessExamining;
					if (chessExamining) GLog.i(Messages.get(Toolbar.class, "chess_examine_prompt"));
					return;
				}
				//惊天大变（观察者防守）玩家口径 2026-10-07：这个按钮在观察者模式下只用来「看」。
				//两条都不碰 GameScene.cancel()（那会清掉 AI 正在跑的 curAction / resting），
				//也不看 hero.ready（AI 一直在动，一判断就点不开）。
				if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) {
					if (examining) {
						informer.onSelect(null);   //再点一下 = 取消查看
					} else {
						GameScene.selectCell(informer);
						examining = true;
					}
					return;
				}
				if (Dungeon.hero != null && Dungeon.hero.ready) {
					if (!examining && !GameScene.cancel()) {
						GameScene.selectCell(informer);
						examining = true;
					} else if (examining) {
						informer.onSelect(null);
						Dungeon.hero.search(true);
					}
				}
			}
			
			@Override
			public GameAction keyAction() {
				return SPDAction.EXAMINE;
			}

			@Override
			protected String hoverText() {
				return Messages.titleCase(Messages.get(WndKeyBindings.class, "examine"));
			}
			
			@Override
			protected boolean onLongClick() {
				if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.restrictsHeroActions()) {
					onClick();
					return true;
				}
				//观察者模式下长按是「搜索」这个英雄动作，玩家指挥不了英雄，吞掉即可。
				if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return true;
				Dungeon.hero.search(true);
				return true;
			}
		});
		btnSearch.icon( 192, 0, 16, 16 );
		
		add(btnInventory = new Tool(0, 0, 24, 26) {
			private CurrencyIndicator ind;

			private Image arrow;

			@Override
			protected void onClick() {
				if (com.shatteredpixel.shatteredpixeldungeon.ChessLoot.active()
						&& com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.restrictsHeroActions()) {
					if (com.shatteredpixel.shatteredpixeldungeon.ChessLoot.shopping()) {
						com.shatteredpixel.shatteredpixeldungeon.windows.WndChessGear.showBag();
					}
					return;
				}
				//惊天大变（观察者防守）：这个按钮开的是「玩家自己的背包」，不是英雄的。
				//不走 hero.ready 判断（AI 几乎一直在动，一判断就点不开），
				//也不走 GameScene.cancel()（那会打断 AI 正在执行的 curAction）。
				if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) {
					GameScene.show(new com.shatteredpixel.shatteredpixeldungeon.ui.WndSpectatorBag(false));
					return;
				}
				if (Dungeon.hero != null && (Dungeon.hero.ready || !Dungeon.hero.isAlive())) {
					if (SPDSettings.interfaceSize() == 2) {
						GameScene.toggleInvPane();
					} else {
						if (!GameScene.cancel()) {
							GameScene.show(new WndBag(Dungeon.hero.belongings.backpack));
						}
					}
				}
			}
			
			@Override
			public GameAction keyAction() {
				return SPDAction.INVENTORY;
			}

			@Override
			public GameAction secondaryTooltipAction() {
				return SPDAction.INVENTORY_SELECTOR;
			}

			@Override
			protected String hoverText() {
				return Messages.titleCase(Messages.get(WndKeyBindings.class, "inventory"));
			}
			
			@Override
			protected boolean onLongClick() {
				if (com.shatteredpixel.shatteredpixeldungeon.ChessLoot.active()
						&& com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.restrictsHeroActions()) {
					onClick();
					return true;
				}
				//观察者模式：长按也别开英雄的快捷背包（那里能直接用药水/卷轴）
				if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) {
					GameScene.show(new com.shatteredpixel.shatteredpixeldungeon.ui.WndSpectatorBag(false));
					return true;
				}
				GameScene.show(new WndQuickBag(null));
				return true;
			}

			@Override
			protected void createChildren() {
				super.createChildren();
				arrow = Icons.get(Icons.COMPASS);
				arrow.originToCenter();
				arrow.visible = SPDSettings.interfaceSize() == 2;
				arrow.tint(0x3D2E18, 1f);
				add(arrow);

				ind = new CurrencyIndicator();
				add(ind);
			}

			@Override
			protected void layout() {
				super.layout();
				ind.fill(this);
				bringToFront(ind);

				arrow.x = left() + (width - arrow.width())/2;
				arrow.y = bottom()-arrow.height-1;
				arrow.angle = bottom() == camera().height ? 0 : 180;
				PixelScene.align(arrow);
			}

			@Override
			public void enable(boolean value) {
				if (value != active){
					arrow.alpha( value ? 1f : 0.4f );
				}
				super.enable(value);
			}
		});
		btnInventory.icon( 160, 0, 16, 16 );

		//hidden button for inventory selector keybind
		add(new Button(){
			@Override
			protected void onClick() {
				if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.restrictsHeroActions()) return;
				if (Dungeon.hero != null && Dungeon.hero.ready && !GameScene.cancel()) {
					ArrayList<Bag> bags = Dungeon.hero.belongings.getBags();
					String[] names = new String[bags.size()];
					Image[] images = new Image[bags.size()];
					for (int i = 0; i < bags.size(); i++){
						names[i] = Messages.titleCase(bags.get(i).name());
						images[i] = new ItemSprite(bags.get(i));
					}
					String info = "";
					if (ControllerHandler.controllerActive){
						info += KeyBindings.getKeyName(KeyBindings.getFirstKeyForAction(GameAction.LEFT_CLICK, true)) + ": " + Messages.get(Toolbar.class, "container_select") + "\n";
						info += KeyBindings.getKeyName(KeyBindings.getFirstKeyForAction(GameAction.BACK, true)) + ": " + Messages.get(Toolbar.class, "container_cancel");
					} else {
						info += Messages.get(WndKeyBindings.class, SPDAction.LEFT_CLICK.name()) + ": " + Messages.get(Toolbar.class, "container_select") + "\n";
						info += KeyBindings.getKeyName(KeyBindings.getFirstKeyForAction(GameAction.BACK, false)) + ": " + Messages.get(Toolbar.class, "container_cancel");
					}

					Game.scene().addToFront(new RadialMenu(Messages.get(Toolbar.class, "container_prompt"), info, names, images){
						@SuppressWarnings({"unchecked"})
						@Override
						public void onSelect(int idx, boolean alt) {
							super.onSelect(idx, alt);
							Bag bag = bags.get(idx);
							ArrayList<Item> items = (ArrayList<Item>) bag.items.clone();

							for(Item i : bag.items){
								if (i instanceof Bag) items.remove(i);
								if (Dungeon.hero.belongings.lostInventory() && !i.keptThroughLostInventory()) items.remove(i);
							}

							if (idx == 0){
								Belongings b = Dungeon.hero.belongings;
								if (b.ring() != null) items.add(0, b.ring());
								if (b.misc() != null) items.add(0, b.misc());
								if (b.artifact() != null) items.add(0, b.artifact());
								if (b.armor() != null) items.add(0, b.armor());
								if (b.secondWep() != null) items.add(0, b.secondWep());
								if (b.weapon() != null) items.add(0, b.weapon());
							}

							if (items.size() == 0){
								GameScene.show(new WndMessage(Messages.get(Toolbar.class, "container_empty")));
								return;
							}

							String[] itemNames = new String[items.size()];
							Image[] itemIcons = new Image[items.size()];
							for (int i = 0; i < items.size(); i++){
								itemNames[i] = Messages.titleCase(items.get(i).name());
								itemIcons[i] = new ItemSprite(items.get(i));
							}

							String info = "";
							if (ControllerHandler.controllerActive){
								info += KeyBindings.getKeyName(KeyBindings.getFirstKeyForAction(GameAction.LEFT_CLICK, true)) + ": " + Messages.get(Toolbar.class, "item_select") + "\n";
								info += KeyBindings.getKeyName(KeyBindings.getFirstKeyForAction(GameAction.RIGHT_CLICK, true)) + ": " + Messages.get(Toolbar.class, "item_use") + "\n";
								info += KeyBindings.getKeyName(KeyBindings.getFirstKeyForAction(GameAction.BACK, true)) + ": " + Messages.get(Toolbar.class, "item_cancel");
							} else {
								info += Messages.get(WndKeyBindings.class, SPDAction.LEFT_CLICK.name()) + ": " + Messages.get(Toolbar.class, "item_select") + "\n";
								info += Messages.get(WndKeyBindings.class, SPDAction.RIGHT_CLICK.name()) + ": " + Messages.get(Toolbar.class, "item_use") + "\n";
								info += KeyBindings.getKeyName(KeyBindings.getFirstKeyForAction(GameAction.BACK, false)) + ": " + Messages.get(Toolbar.class, "item_cancel");
							}

							Game.scene().addToFront(new RadialMenu(Messages.get(Toolbar.class, "item_prompt"), info, itemNames, itemIcons){
								@Override
								public void onSelect(int idx, boolean alt) {
									super.onSelect(idx, alt);
									Item item = items.get(idx);
									if (alt && item.defaultAction() != null) {
										item.execute(Dungeon.hero);
									} else {
										InventoryPane.clearTargetingSlot();
										Game.scene().addToFront(new WndUseItem(null, item));
									}
								}
							});
						}
					});
				}
			}

			@Override
			public GameAction keyAction() {
				if (btnWait.active && !com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.restrictsHeroActions()) return SPDAction.INVENTORY_SELECTOR;
				else				return null;
			}
		});

		add(pickedUp = new PickedUpItem());

		//「双击角色互动」天赋的独立按键：显示在背包按钮上方，按拥有的天赋自动显隐
		talentBtns = new TalentQuickButton[]{
				new TalentQuickButton(Talent.NC_SHADOW_STEP,  TalentQuickButton.Kind.SHADOW_STEP),
				new TalentQuickButton(Talent.Z_BLINK,         TalentQuickButton.Kind.BLINK),
				new TalentQuickButton(Talent.DU_COUNTER_GUARD, TalentQuickButton.Kind.PARRY),
				new TalentQuickButton(Talent.EF_FLIGHT,       TalentQuickButton.Kind.FLIGHT),
				new TalentQuickButton(Talent.JX_STEP_SLASH,   TalentQuickButton.Kind.LEAP_SLASH),
				new TalentQuickButton(Talent.JX_FORMATION,    TalentQuickButton.Kind.FORMATION),
				new TalentQuickButton(Talent.JX_RIDE_SWORD,   TalentQuickButton.Kind.RIDE_SWORD),
				new TalentQuickButton(Talent.EM_SHARD,        TalentQuickButton.Kind.MAGIC_CIRCLE),
				//空手道精神（2026-11-19）：两个传说天赋主动技能
				new TalentQuickButton(com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.KARATE_SPIRIT,
						TalentQuickButton.Kind.KARATE_THIRST, "饥渴难耐"),
				new TalentQuickButton(com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent.KARATE_SPIRIT,
						TalentQuickButton.Kind.KARATE_SLAM, "给我砸"),
				//机关师·机甲驾驶员（2026-11-27）：变身 + 四项机甲技能（图标待美术接入，暂用占位）
				new TalentQuickButton(null, TalentQuickButton.Kind.MECHA_TRANSFORM, "机甲变身"),
				new TalentQuickButton(null, TalentQuickButton.Kind.PHASE_SLASH, "相位斩"),
				new TalentQuickButton(null, TalentQuickButton.Kind.CLUSTER_ROCKET, "集束火箭"),
				new TalentQuickButton(null, TalentQuickButton.Kind.DOOM_BARRAGE, "毁灭弹幕"),
				new TalentQuickButton(null, TalentQuickButton.Kind.EARTH_THROW, "假·地球上投"),
				//机甲装甲主动技体系（2026-11-27）：自爆 / 轨道炮（图标待美术审核接入，暂用占位）
				new TalentQuickButton(null, TalentQuickButton.Kind.SELF_DESTRUCT, "自爆"),
				new TalentQuickButton(null, TalentQuickButton.Kind.ORBITAL_CANNON, "轨道炮"),
		};
		for (TalentQuickButton b : talentBtns){
			b.visible = false;
			add(b);
		}

		//罡气护符「摧毁陷阱」主动键：与天赋快捷键同款金色像素键，可长按自由摆放
		gasShieldBtn = new GasShieldQuickButton();
		gasShieldBtn.visible = false;
		add(gasShieldBtn);

		//机关师「能工巧匠」制作主动键：未点亮天赋前不显示
		craftBtn = new EngineerCraftButton();
		craftBtn.visible = false;
		add(craftBtn);

		//宝可梦模式：宠物主动技能键（槽 0/1），默认叠在天赋快捷键上方；
		//长按拖动/位置记忆由 PetSkillButton 自己处理（照搬 TalentQuickButton）
		petSkillBtns = new PetSkillButton[]{
				new PetSkillButton( 0 ),
				new PetSkillButton( 1 ),
				new PetSkillButton( 2 )
		};
		for (PetSkillButton b : petSkillBtns){
			b.visible = false;
			add(b);
		}

		//惊天大变（观察者防守）：玩家不能指挥英雄，等待（纯英雄动作）直接隐藏。
		//visible=false 可靠：Button.update() 每帧会 hotArea.active = visible，点击与渲染一起失效。
		//只有该模式下才置位，正常游玩照旧。
		//玩家口径 2026-10-07：**查看（放大镜）不藏了** —— 它只弹详情、不驱动英雄，
		//是玩家看怪物/物品/地形详情的唯一入口（onClick 里另有观察者分支，见下）。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) {
			btnWait.visible = false;
		}
	}

	@Override
	protected void layout() {

		float right = width;

		int quickslotsToShow = 4;
		if (PixelScene.uiCamera.width > 152) quickslotsToShow ++;
		if (PixelScene.uiCamera.width > 170) quickslotsToShow ++;

		int startingSlot;
		if (SPDSettings.quickSwapper() && quickslotsToShow < 6){
			quickslotsToShow = 3;
			startingSlot = swappedQuickslots ? 3 : 0;
			btnSwap.visible = true;
			btnSwap.active = lastEnabled;
			QuickSlotButton.lastVisible = 6;
		} else {
			startingSlot = 0;
			btnSwap.visible = btnSwap.active = false;
			btnSwap.setPos(0, PixelScene.uiCamera.height);
			QuickSlotButton.lastVisible = quickslotsToShow;
		}
		int endingSlot = startingSlot+quickslotsToShow-1;

		for (int i = 0; i < btnQuick.length; i++){
			btnQuick[i].visible = i >= startingSlot && i <= endingSlot;
			btnQuick[i].enable(btnQuick[i].visible && lastEnabled);
			if (i < startingSlot || i > endingSlot){
				btnQuick[i].setPos(btnQuick[i].left(), PixelScene.uiCamera.height);
			}
		}

		if (SPDSettings.interfaceSize() > 0){
			btnInventory.setPos(right - btnInventory.width(), y);
			btnWait.setPos(btnInventory.left() - btnWait.width(), y);
			btnSearch.setPos(btnWait.left() - btnSearch.width(), y);

			right = btnSearch.left();
			for(int i = endingSlot; i >= startingSlot; i--) {
				if (i == endingSlot){
					btnQuick[i].border(0, 2);
					btnQuick[i].frame(106, 0, 19, 24);
				} else if (i == 0){
					btnQuick[i].border(2, 1);
					btnQuick[i].frame(86, 0, 20, 24);
				} else {
					btnQuick[i].border(0, 1);
					btnQuick[i].frame(88, 0, 18, 24);
				}
				btnQuick[i].setPos(right-btnQuick[i].width(), y+2);
				right = btnQuick[i].left();
			}

			//swap button never appears on larger interface sizes

			return;
		}

		for(int i = startingSlot; i <= endingSlot; i++) {
			if (i == startingSlot && !SPDSettings.flipToolbar() ||
				i == endingSlot && SPDSettings.flipToolbar()){
				btnQuick[i].border(0, 2);
				btnQuick[i].frame(106, 0, 19, 24);
			} else if (i == startingSlot && SPDSettings.flipToolbar() ||
					i == endingSlot && !SPDSettings.flipToolbar()){
				btnQuick[i].border(2, 1);
				btnQuick[i].frame(86, 0, 20, 24);
			} else {
				btnQuick[i].border(0, 1);
				btnQuick[i].frame(88, 0, 18, 24);
			}
		}

		float shift = 0;
		Toolbar.Mode mode;
		try {
			mode = Mode.valueOf(SPDSettings.toolbarMode());
		} catch (Exception e){
			Game.reportException(e);
			mode = PixelScene.landscape() ? Mode.GROUP : Mode.SPLIT;
		}
		switch(mode){
			case SPLIT:
				btnWait.setPos(x, y);
				btnSearch.setPos(btnWait.right(), y);

				btnInventory.setPos(right - btnInventory.width(), y);


				btnQuick[startingSlot].setPos(btnInventory.left() - btnQuick[startingSlot].width(), y + 2);
				for (int i = startingSlot+1; i <= endingSlot; i++) {
					btnQuick[i].setPos(btnQuick[i-1].left() - btnQuick[i].width(), y + 2);
					shift = btnSearch.right() - btnQuick[i].left();
				}

				if (btnSwap.visible){
					btnSwap.setPos(btnQuick[endingSlot].left() - (btnSwap.width()-2), y+3);
					shift = btnSearch.right() - btnSwap.left();
				}

				break;

			//center = group but.. well.. centered, so all we need to do is pre-emptively set the right side further in.
			case CENTER:
				float toolbarWidth = btnWait.width() + btnSearch.width() + btnInventory.width();
				for(Button slot : btnQuick){
					if (slot.visible) toolbarWidth += slot.width();
				}
				if (btnSwap.visible) toolbarWidth += btnSwap.width()-2;
				right = (width + toolbarWidth)/2;

			case GROUP:
				btnWait.setPos(right - btnWait.width(), y);
				btnSearch.setPos(btnWait.left() - btnSearch.width(), y);
				btnInventory.setPos(btnSearch.left() - btnInventory.width(), y);

				btnQuick[startingSlot].setPos(btnInventory.left() - btnQuick[startingSlot].width(), y + 2);
				for (int i = startingSlot+1; i <= endingSlot; i++) {
					btnQuick[i].setPos(btnQuick[i-1].left() - btnQuick[i].width(), y + 2);
					shift = -btnQuick[i].left();
				}

				if (btnSwap.visible){
					btnSwap.setPos(btnQuick[endingSlot].left() - (btnSwap.width()-2), y+3);
					shift = -btnSwap.left();
				}
				
				break;
		}

		if (shift > 0){
			shift /= 2; //we want to center;
			for (int i = startingSlot; i <= endingSlot; i++) {
				btnQuick[i].setPos(btnQuick[i].left()+shift,  btnQuick[i].top());
			}
			if (btnSwap.visible){
				btnSwap.setPos(btnSwap.left()+shift, btnSwap.top());
			}
		}

		right = width;

		if (SPDSettings.flipToolbar()) {

			btnWait.setPos( (right - btnWait.right()), y);
			btnSearch.setPos( (right - btnSearch.right()), y);
			btnInventory.setPos( (right - btnInventory.right()), y);

			for(int i = startingSlot; i <= endingSlot; i++) {
				btnQuick[i].setPos( right - btnQuick[i].right(), y+2);
			}

			if (btnSwap.visible){
				btnSwap.setPos( right - btnSwap.right(), y+3);
			}

		}

	}

	public static void updateLayout(){
		if (instance != null) instance.layout();
	}
	
	@Override
	public void update() {
		super.update();

		boolean heroReady = Dungeon.hero.ready && Dungeon.hero.isAlive()
				&& !com.shatteredpixel.shatteredpixeldungeon.effects.ShadowStepEffect.blocking();
		//狂暴期间：仅快捷栏保持可用（供玩家手动使用药剂）
		boolean berserkActive = Dungeon.hero.isAlive()
				&& com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.inAnyBerserk( Dungeon.hero );

		//地牢对弈：玩家只能移动，物品/技能/背包/搜索全部停用
		boolean chessRestricted = com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.restrictsHeroActions();

		lastEnabled = (heroReady || berserkActive) && !chessRestricted;

		for (Gizmo tool : members.toArray(new Gizmo[0])) {
			if (tool instanceof Tool) {
				((Tool)tool).enable( !chessRestricted
						&& (heroReady || (berserkActive && tool instanceof QuickslotTool)) );
			}
		}

		if (!Dungeon.hero.isAlive() && !chessRestricted) {
			btnInventory.enable(true);
		}

		//地牢对弈（2026-12-04）：放大镜是纯只读查看工具，对弈事件期间保持可用——
		//玩家需要查看待命敌方棋子与己方棋子的属性详情（与观察者模式同口径）。
		//2026-12-11：地牢之奕（含对弈事件）左下角等待按钮改为全店刷新按钮（15 金）。
		btnWait.useAltIcon(chessRestricted);
		if (chessRestricted) {
			if (chessRefreshIcon != null) {
				chessRefreshIcon.hardlight(com.shatteredpixel.shatteredpixeldungeon.ChessClassBonus.hasFreeRefreshAll()
						? 0x55FF66 : 0xFFD966);
			}
			btnWait.enable(com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.canRefreshAllShop());
			btnSearch.enable(true);
			btnInventory.enable(com.shatteredpixel.shatteredpixeldungeon.ChessLoot.shopping());
		}

		//惊天大变（观察者防守）玩家口径 2026-10-07：上面的循环把这两个按钮跟着 heroReady 一起灰了，
		//而 AI 几乎一直在动（hero.ready 恒 false）→ 玩家看得见却点不动。这两个都是只读的、不驱动英雄，
		//所以补一次 —— 背包随时能开，查看随时能用。
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) {
			btnInventory.enable(true);
			btnSearch.enable(true);
		}

		layoutTalentButtons();
		updateInventoryPulse();
	}

	//「大奖」演出：背包按钮放大脉冲（三角波 1 → 1.35 → 1），按 Game.elapsed 衰减
	private void updateInventoryPulse(){
		if (invPulseDuration <= 0f) return;

		invPulseTime = Math.max(0f, invPulseTime - Game.elapsed);
		float t = 1f - invPulseTime / invPulseDuration;   // 0 → 1
		float curve = 1f - Math.abs(2f * t - 1f);         // 0 → 1 → 0
		btnInventory.setPulseScale(1f + 0.35f * curve);

		if (invPulseTime <= 0f){
			btnInventory.setPulseScale(1f);
			invPulseDuration = 0f;
		}
	}

	/** 触发背包按钮放大脉冲（seconds 秒内完成一次放大回弹）；由「大奖」演出调用 */
	public void pulseInventory( float seconds ){
		if (seconds <= 0f || btnInventory == null) return;
		invPulseDuration = seconds;
		invPulseTime = seconds;
	}

	/** 触发背包按钮放大脉冲（静态便捷入口；由「大奖」演出调用） */
	public static void pulseInventoryButton( float seconds ){
		if (instance != null) instance.pulseInventory( seconds );
	}

	/** 背包按钮中心 X（uiCamera 屏幕坐标）；无工具栏时返回 -1 */
	public static float inventoryCenterX(){
		return instance != null && instance.btnInventory != null ? instance.btnInventory.centerX() : -1f;
	}

	/** 背包按钮中心 Y（uiCamera 屏幕坐标）；无工具栏时返回 -1 */
	public static float inventoryCenterY(){
		return instance != null && instance.btnInventory != null ? instance.btnInventory.centerY() : -1f;
	}

	//把「双击角色互动」天赋的独立按键竖向堆叠在背包按钮正上方
	//（整体再上移 TALENT_BTN_RAISE，避免盖住底部向上叠出的拾取/信息指示条）
	private void layoutTalentButtons(){
		if (talentBtns == null || Dungeon.hero == null) return;

		float below = btnInventory.top() - 2f - TALENT_BTN_RAISE;

		//宝可梦模式宠物技能键：优先在背包上方排成 2 列紧凑网格（槽0/1 下排，槽2 上排），
		//避免 3 个技能键继续竖向堆叠把天赋键顶出屏幕；玩家自定义位置仍然优先。
		if (petSkillBtns != null){
			petAutoScratch.clear();
			for (PetSkillButton b : petSkillBtns){
				if (!b.visible) continue;
				if (b.applyCustomPos()) continue;
				petAutoScratch.add( b );
			}
			if (!petAutoScratch.isEmpty()){
				final int perRow = 2;
				int rows = (petAutoScratch.size() + perRow - 1) / perRow;
				float gridBottom = below;
				for (int i = 0; i < petAutoScratch.size(); i++){
					int row = i / perRow;
					int col = i % perRow;
					PetSkillButton b = petAutoScratch.get( i );
					float bx = btnInventory.right() - b.width() - col * (b.width() + 2f);
					float by = gridBottom - (row + 1) * b.height() - row * 2f;
					b.setPos( bx, by );
				}
				below = gridBottom - rows * PetSkillButton.H - (rows - 1) * 2f - 2f;
			}
		}

		//机关师制作主动键：接在宠物技能网格上方
		if (craftBtn != null && craftBtn.visible){
			below -= craftBtn.height();
			craftBtn.setPos( btnInventory.right() - craftBtn.width(), below );
			below -= 2f;
		}

		//罡气护符主动键：玩家自定义位置优先，否则接在宠物技能网格上方
		if (gasShieldBtn != null && gasShieldBtn.visible){
			if (!gasShieldBtn.applyCustomPos()){
				below -= gasShieldBtn.height();
				gasShieldBtn.setPos( btnInventory.right() - gasShieldBtn.width(), below );
				below -= 2f;
			}
		}

		//天赋快捷键继续在宠物技能网格上方竖排
		for (TalentQuickButton b : talentBtns){
			if (!b.visible) continue;
			//玩家自己摆过位置（或正长按拖动中）：位置归它自己，这里不再自动竖排
			if (b.applyCustomPos()) continue;
			below -= b.height();
			b.setPos( btnInventory.right() - b.width(), below );
			below -= 2f;
		}
	}

	public void alpha( float value ){
		btnWait.alpha( value );
		btnSearch.alpha( value );
		btnInventory.alpha( value );
		for (QuickslotTool tool : btnQuick){
			tool.alpha(value);
		}
		btnSwap.alpha( value );
		if (talentBtns != null){
			for (TalentQuickButton b : talentBtns){
				b.alpha( value );
			}
		}
		if (gasShieldBtn != null){
			gasShieldBtn.alpha( value );
		}
		if (craftBtn != null){
			craftBtn.alpha( value );
		}
		if (petSkillBtns != null){
			for (PetSkillButton b : petSkillBtns){
				b.alpha( value );
			}
		}
	}

	public void pickup( Item item, int cell ) {
		pickedUp.reset( item,
			cell,
			btnInventory.centerX(),
			btnInventory.centerY());
	}

	public static com.watabou.utils.PointF chessBagCenter() {
		return instance == null || instance.btnInventory == null ? null
				: new com.watabou.utils.PointF(instance.btnInventory.centerX(), instance.btnInventory.centerY());
	}
	
	/**
	 * 观察者模式下「查看」按钮是不是正等着玩家点一格（玩家口径 2026-10-07）。
	 * 给 CellSelector 用：这一种选格只弹详情、不驱动英雄，所以可以放行。
	 * 非该模式恒 false，正常游玩零变化。
	 */
	public static boolean playerExamining() {
		return com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				&& instance != null && instance.examining;
	}

	public static boolean chessExamining() {
		return instance != null && instance.chessExamining;
	}

	public static boolean cancelChessExamine() {
		if (!chessExamining()) return false;
		instance.chessExamining = false;
		return true;
	}

	private static CellSelector.Listener informer = new CellSelector.Listener() {
		@Override
		public void onSelect( Integer cell ) {
			if (instance != null) {
				instance.examining = false;
				GameScene.examineCell(cell);
			}
		}
		@Override
		public String prompt() {
			return Messages.get(Toolbar.class, "examine_prompt");
		}
	};
	
	private static class Tool extends Button {
		
		private static final int BGCOLOR = 0x7B8073;
		
		private Image base;
		private Image icon;
		private Image altIcon;
		private boolean usingAltIcon;
		
		public Tool( int x, int y, int width, int height ) {
			super();

			hotArea.blockLevel = PointerArea.ALWAYS_BLOCK;
			frame(x, y, width, height);
		}

		public void frame( int x, int y, int width, int height) {
			base.frame( x, y, width, height );

			this.width = width;
			this.height = height;
		}

		public void icon( int x, int y, int width, int height){
			if (icon == null) icon = new Image( Assets.Interfaces.TOOLBAR );
			add(icon);

			icon.frame( x, y, width, height);
		}

		public void setAltIcon( Image img ) {
			if (altIcon != null) {
				remove(altIcon);
				altIcon.destroy();
			}
			altIcon = img;
			if (altIcon != null) {
				altIcon.visible = usingAltIcon;
				altIcon.alpha(active ? 1f : 0.4f);
				add(altIcon);
				layout();
			}
		}

		public void useAltIcon( boolean use ) {
			if (usingAltIcon == use) return;
			usingAltIcon = use;
			if (icon != null) icon.visible = !use;
			if (altIcon != null) {
				altIcon.visible = use;
				altIcon.alpha(active ? 1f : 0.4f);
			}
		}
		
		@Override
		protected void createChildren() {
			super.createChildren();
			
			base = new Image( Assets.Interfaces.TOOLBAR );
			add( base );
		}
		
		@Override
		protected void layout() {
			super.layout();
			
			base.x = x;
			base.y = y;

			if (icon != null){
				icon.x = x + (width()- icon.width())/2f;
				icon.y = y + (height()- icon.height())/2f;
			}
			if (altIcon != null){
				altIcon.x = x + (width() - altIcon.width())/2f;
				altIcon.y = y + (height() - altIcon.height())/2f;
				PixelScene.align(altIcon);
			}
		}

		public void alpha( float value ){
			base.alpha(value);
			if (icon != null) icon.alpha(value);
			if (altIcon != null) altIcon.alpha(value);
		}

		//「大奖」演出：按钮放大脉冲（绕底图/图标中心缩放，纯绘制变换，不影响布局）
		private float pulseScale = 1f;

		/** 设置按钮放大倍率（1 = 原始大小）；绕底图与图标中心缩放 */
		public void setPulseScale( float s ){
			if (pulseScale == s) return;
			pulseScale = s;

			base.originToCenter();
			base.scale.set( s );
			if (icon != null){
				icon.originToCenter();
				icon.scale.set( s );
			}
			if (altIcon != null){
				altIcon.originToCenter();
				altIcon.scale.set( s );
			}
		}

		@Override
		protected void onPointerDown() {
			base.brightness( 1.4f );
		}
		
		@Override
		protected void onPointerUp() {
			if (active) {
				base.resetColor();
			} else {
				base.tint( BGCOLOR, 0.7f );
			}
		}
		
		public void enable( boolean value ) {
			if (value != active) {
				if (icon != null) icon.alpha( value ? 1f : 0.4f);
				if (altIcon != null) altIcon.alpha( value ? 1f : 0.4f);
				active = value;
			}
		}
	}
	
	private static class QuickslotTool extends Tool {
		
		private QuickSlotButton slot;
		private int borderLeft = 2;
		private int borderRight = 2;
		
		public QuickslotTool( int x, int y, int width, int height, int slotNum ) {
			super( x, y, width, height );

			slot = new QuickSlotButton( slotNum );
			add( slot );
		}

		public void border( int left, int right ){
			borderLeft = left;
			borderRight = right;
			layout();
		}
		
		@Override
		protected void layout() {
			super.layout();
			slot.setRect( x, y, width, height );
			slot.slotMargins(borderLeft, 2, borderRight, 2);
		}

		@Override
		public void alpha(float value) {
			super.alpha(value);
			slot.alpha(value);
		}

		@Override
		public void enable( boolean value ) {
			super.enable( value && visible );
			slot.enable( value && visible );
		}
	}

	public static boolean swappedQuickslots = false;
	public static SlotSwapTool SWAP_INSTANCE;

	public static class SlotSwapTool extends Tool {

		private Image[] icons = new Image[4];
		private Item[] items = new Item[4];

		public SlotSwapTool(int x, int y, int width, int height) {
			super(x, y, width, height);
			SWAP_INSTANCE = this;
			updateVisuals();
		}

		@Override
		public synchronized void destroy() {
			super.destroy();
			if (SWAP_INSTANCE == this) SWAP_INSTANCE = null;
		}

		@Override
		protected void onClick() {
			super.onClick();
			swappedQuickslots = !swappedQuickslots;
			updateLayout();
			updateVisuals();
		}

		public void updateVisuals(){
			if (icons[0] == null){
				icons[0] = Icons.get(Icons.CHANGES);
				icons[0].scale.set(PixelScene.align(0.45f));
				add(icons[0]);
			}

			int slot;
			int slotDir;
			if (SPDSettings.flipToolbar()){
				slot = swappedQuickslots ? 0 : 3;
				slotDir = +1;
			} else {
				slot = swappedQuickslots ? 2 : 5;
				slotDir = -1;
			}

			for (int i = 1; i < 4; i++){
				if (items[i] == Dungeon.quickslot.getItem(slot)){
					slot += slotDir;
					continue;
				} else {
					items[i] = Dungeon.quickslot.getItem(slot);
				}
				if (icons[i] != null){
					icons[i].killAndErase();
					icons[i] = null;
				}
				if (items[i] != null){
					icons[i] = new ItemSprite(items[i]);
					icons[i].scale.set(PixelScene.align(0.45f));
					if (Dungeon.quickslot.isPlaceholder(slot)) icons[i].alpha(0.29f);
					add(icons[i]);
				}
				slot += slotDir;
			}

			icons[0].x = x + 2 + (8 - icons[0].width())/2;
			icons[0].y = y + 2 + (9 - icons[0].height())/2;
			PixelScene.align(icons[0]);

			if (icons[1] != null){
				icons[1].x = x + 11 + (8 - icons[1].width())/2;
				icons[1].y = y + 2 + (9 - icons[1].height())/2;
				PixelScene.align(icons[1]);
			}

			if (icons[2] != null){
				icons[2].x = x + 2 + (8 - icons[2].width())/2;
				icons[2].y = y + 12 + (9 - icons[2].height())/2;
				PixelScene.align(icons[2]);
			}

			if (icons[3] != null){
				icons[3].x = x + 11 + (8 - icons[3].width())/2;
				icons[3].y = y + 12 + (9 - icons[3].height())/2;
				PixelScene.align(icons[3]);
			}
		}

		@Override
		protected void layout() {
			super.layout();
			updateVisuals();
		}

		@Override
		public void alpha(float value) {
			super.alpha(value);
			for (Image im : icons){
				if (im != null) im.alpha(value);
			}
		}

		@Override
		public void enable(boolean value) {
			super.enable(value);
			for (Image ic : icons){
				if (ic != null && ic.alpha() >= 0.3f){
					ic.alpha( value ? 1 : 0.3f);
				}
			}
		}

		//private

	}
	
	public static class PickedUpItem extends ItemSprite {
		
		private static final float DURATION = 0.5f;
		
		private float startScale;
		private float startX, startY;
		private float endX, endY;
		private float left;
		
		public PickedUpItem() {
			super();
			
			originToCenter();
			
			active =
			visible =
				false;
		}
		
		public void reset( Item item, int cell, float endX, float endY ) {
			view( item );
			
			active =
			visible =
				true;
			
			PointF tile = DungeonTerrainTilemap.raisedTileCenterToWorld(cell);
			Point screen = Camera.main.cameraToScreen(tile.x, tile.y);
			PointF start = camera().screenToCamera(screen.x, screen.y);
			
			x = this.startX = start.x - width() / 2;
			y = this.startY = start.y - width() / 2;
			
			this.endX = endX - width() / 2;
			this.endY = endY - width() / 2;
			left = DURATION;
			
			scale.set( startScale = Camera.main.zoom / camera().zoom );
			
		}
		
		@Override
		public void update() {
			super.update();
			
			if ((left -= Game.elapsed) <= 0) {
				
				visible =
				active =
					false;
				if (emitter != null) emitter.on = false;
				
			} else {
				float p = left / DURATION;
				scale.set( startScale * (float)Math.sqrt( p ) );
				
				x = startX*p + endX*(1-p);
				y = startY*p + endY*(1-p);
			}
		}
	}
}
