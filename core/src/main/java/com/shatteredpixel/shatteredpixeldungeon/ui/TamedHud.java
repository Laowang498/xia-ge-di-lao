/*
 * 宝可梦模式·战斗 HUD
 *
 * 左上角常驻一条宠物信息（仅 PokemonMode.active 可见）：
 *   - 宠物名字 / 队伍数量（n/3）
 *   - 状态行：出战中 HP 与技能冷却 / 待出战 / 球内恢复中
 *   - 分色血条（绿 / 黄 / 红）
 *   - 开放地图阶段/环（仅宝可梦开放层或 BOSS 层）：右上角与队伍数量同一行
 *     显示紧凑 "S1 R2" / "S1 BOSS"，不新增行、不改 108×46 外框
 * 点击打开宠物详情窗（没有宠物时打开队伍面板）。
 *
 * 手机端：整体高度 46、字号 6/5，宽度 108；由 GameScene 按安全区放置，
 *         不遮挡状态栏、右上菜单与 BOSS 血条。蓝量条下方（y+37 起）显示出战宠物
 *         的状态图标（BuffIcon 7×7 小图，随 buff 增删即时刷新/消失）。
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob;
import com.shatteredpixel.shatteredpixeldungeon.items.Pokeball;
import com.shatteredpixel.shatteredpixeldungeon.levels.PokemonOpenLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.pokemon.PokemonMapRoute;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTamedInfo;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTamedParty;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.ColorBlock;

import java.util.ArrayList;

public class TamedHud extends Button {

	public static final int W = 108;
	public static final int H = 46;

	private static final int GOLD = 0xFFC9A227;

	//名字换行宽度：无阶段信息时 W-32；显示阶段/环时收窄，给右上角 meta 行让位
	private static final int NAME_MAX_W = W - 32;
	private static final int NAME_MAX_W_ROUTE = W - 48;

	//状态左侧竖条：出战中金色 / 待命灰白 / 球内蓝灰 / 无宠深灰
	private static final int ACCENT_DEPLOYED = 0xFFC9A227;
	private static final int ACCENT_STANDBY  = 0xFFBBBBBB;
	private static final int ACCENT_BALL     = 0xFF6FA8DC;
	private static final int ACCENT_NONE     = 0xFF555555;

	private ColorBlock bg;
	private ColorBlock border;
	private ColorBlock accentDeployed;
	private ColorBlock accentStandby;
	private ColorBlock accentBall;
	private ColorBlock accentNone;
	//血条按血量比例换色：ColorBlock 的颜色烘焙在纹理里，故预建三条并按需显隐
	private ColorBlock hpBg;
	private ColorBlock hpShield;
	private ColorBlock hpFillGreen;
	private ColorBlock hpFillYellow;
	private ColorBlock hpFillRed;
	private ColorBlock mpBg;
	private ColorBlock mpFill;
	private RenderedTextBlock nameText;
	private RenderedTextBlock statusText;
	private RenderedTextBlock effectText;
	private BitmapText countText;

	private String lastName = "";
	private String lastStatus = "";
	private String lastEffect = "";
	private String lastCount = "";
	private int lastAccent = -1;
	private boolean lastRouteVisible = false;

	//蓝量条下方的状态图标行：按出战宠物当前 buff 重建（签名变化才重建，避免每帧 new）
	private static final int MAX_BUFF_ICONS = 10;
	private final ArrayList<BuffIcon> buffIcons = new ArrayList<>();
	private String lastBuffSig = "";

	public TamedHud(){
		super();
		setSize( W, H );
	}

	@Override
	protected void createChildren(){
		//2026-11-09 崩溃修复：Button 的 hotArea 在父类 createChildren 里创建；
		//本类覆写时漏了 super，update() 每帧执行 hotArea.active=visible 直接 NPE，
		//表现为一进游戏（GameScene.update→TamedHud.update）立刻崩溃。
		super.createChildren();

		bg = new ColorBlock( W, H, 0xD9101010 );
		add( bg );

		border = new ColorBlock( W, 1, GOLD );
		add( border );

		accentDeployed = new ColorBlock( 2, H - 2, ACCENT_DEPLOYED );
		add( accentDeployed );

		accentStandby = new ColorBlock( 2, H - 2, ACCENT_STANDBY );
		accentStandby.visible = false;
		add( accentStandby );

		accentBall = new ColorBlock( 2, H - 2, ACCENT_BALL );
		accentBall.visible = false;
		add( accentBall );

		accentNone = new ColorBlock( 2, H - 2, ACCENT_NONE );
		accentNone.visible = false;
		add( accentNone );

		hpBg = new ColorBlock( W - 12, 4, 0xFF5A0000 );
		add( hpBg );

		//护盾条：与原生 HealthBar 同逻辑，白色段接在绿色血条后面
		hpShield = new ColorBlock( W - 12, 4, 0xFFFFFFFF );
		hpShield.visible = false;
		add( hpShield );

		hpFillGreen = new ColorBlock( W - 12, 4, 0xFF33CC33 );
		add( hpFillGreen );

		hpFillYellow = new ColorBlock( W - 12, 4, 0xFFE0B020 );
		hpFillYellow.visible = false;
		add( hpFillYellow );

		hpFillRed = new ColorBlock( W - 12, 4, 0xFFCC3333 );
		hpFillRed.visible = false;
		add( hpFillRed );

		mpBg = new ColorBlock( W - 12, 3, 0xFF1A2A3A );
		add( mpBg );

		mpFill = new ColorBlock( W - 12, 3, 0xFF4A90E2 );
		add( mpFill );

		nameText = PixelScene.renderTextBlock( "", 6 );
		nameText.maxWidth( NAME_MAX_W );
		add( nameText );

		statusText = PixelScene.renderTextBlock( "", 5 );
		statusText.maxWidth( W - 10 );
		statusText.alpha( 0.85f );
		add( statusText );

		//第三行：蓄势技能 / 护盾 / 临时生命 / 借来的护甲
		effectText = PixelScene.renderTextBlock( "", 5 );
		effectText.maxWidth( W - 10 );
		effectText.alpha( 0.9f );
		effectText.hardlight( GOLD );
		add( effectText );

		countText = new BitmapText( PixelScene.pixelFont );
		add( countText );
	}

	@Override
	protected void layout(){
		//必须调父类：Button.layout 会把 hotArea 设为按钮尺寸；漏掉会导致整张卡点不到
		super.layout();

		//noosa 的 Group 不会平移子元素：子元素必须用「自身 x/y + 局部偏移」的绝对坐标，
		//否则 GameScene 按安全区 setPos 后，画面仍画在 (0,0)，点击热区却跟着 x/y 走，
		//手机端就会出现「点下方空白处也能打开信息框」的 UI 与位置不同步问题。
		float px = x;
		float py = y;

		bg.x = px; bg.y = py; bg.size( W, H );
		border.x = px; border.y = py; border.size( W, 1 );

		accentDeployed.x = px; accentDeployed.y = py + 1;
		accentDeployed.size( 2, H - 2 );
		accentStandby.x = px; accentStandby.y = py + 1;
		accentStandby.size( 2, H - 2 );
		accentBall.x = px; accentBall.y = py + 1;
		accentBall.size( 2, H - 2 );
		accentNone.x = px; accentNone.y = py + 1;
		accentNone.size( 2, H - 2 );

		nameText.setPos( px + 6, py + 3 );
		statusText.setPos( px + 6, py + 12 );
		effectText.setPos( px + 6, py + 19 );
		positionCountText();

		hpBg.x = px + 6; hpBg.y = py + 27; hpBg.size( W - 12, 4 );
		hpShield.x = px + 6; hpShield.y = py + 27; hpShield.size( W - 12, 4 );
		hpFillGreen.x = px + 6; hpFillGreen.y = py + 27; hpFillGreen.size( W - 12, 4 );
		hpFillYellow.x = px + 6; hpFillYellow.y = py + 27; hpFillYellow.size( W - 12, 4 );
		hpFillRed.x = px + 6; hpFillRed.y = py + 27; hpFillRed.size( W - 12, 4 );

		mpBg.x = px + 6; mpBg.y = py + 34; mpBg.size( W - 12, 3 );
		mpFill.x = px + 6; mpFill.y = py + 34; mpFill.size( W - 12, 3 );

		//状态图标行（蓝量条下方 y+37 起，7×7 小图，10px 间距）
		for (int i = 0; i < buffIcons.size(); i++){
			BuffIcon bi = buffIcons.get( i );
			bi.x = px + 6 + i * 10;
			bi.y = py + 37;
		}
	}

	@Override
	public void update(){
		super.update();

		if (!PokemonMode.active){
			visible = false;
			return;
		}
		visible = true;

		TamedMob pet = PokemonMode.activePet();
		PokemonMode.PetData data = pet != null ? pet.data : PokemonMode.activeData();

		String name;
		String status;
		float ratio = 0f;
		float mpRatio = 0f;
		int accent;

		int ballCount = 0;
		Pokeball firstBall = null;
		for (Pokeball b : PokemonMode.storedBalls()){
			if (b.storedPet != null){
				ballCount++;
				if (firstBall == null) firstBall = b;
			}
		}

		if (pet != null){
			name = pet.name();
			ratio = pet.HT > 0 ? Math.max( 0f, Math.min( 1f, pet.HP / (float)pet.HT ) ) : 0f;
			mpRatio = pet.manaMax() > 0 ? Math.max( 0f, Math.min( 1f, pet.mana / (float)pet.manaMax() ) ) : 0f;
			status = "Lv" + pet.level + (pet.skillCd > 0 ? " 冷" + pet.skillCd : " 就绪")
					+ (ballCount > 0 ? " 球" + ballCount : "");
			accent = 1;
		} else if (data != null){
			name = data.name;
			ratio = data.effectiveHpMax() > 0
					? Math.max( 0f, Math.min( 1f, data.effectiveHp() / (float)data.effectiveHpMax() ) ) : 0f;
			mpRatio = data.manaMax() > 0 ? Math.max( 0f, Math.min( 1f, data.mana / (float)data.manaMax() ) ) : 0f;
			status = "Lv" + data.level
					+ (PokemonMode.isStowed() ? " 已收回" : " 待战")
					+ (ballCount > 0 ? " 球" + ballCount : "");
			accent = 2;
		} else if (firstBall != null){
			PokemonMode.PetData bd = firstBall.storedPet;
			name = bd.name;
			ratio = bd.effectiveHpMax() > 0
					? Math.max( 0f, Math.min( 1f, bd.effectiveHp() / (float)bd.effectiveHpMax() ) ) : 0f;
			mpRatio = bd.manaMax() > 0 ? Math.max( 0f, Math.min( 1f, bd.mana / (float)bd.manaMax() ) ) : 0f;
			status = ballCount > 1 ? "球内 " + ballCount + " 只 · 点击查看" : "球内恢复 · 点击查看";
			accent = 3;
		} else {
			name = "无宠物";
			status = "投球捕获 · 点击查看队伍";
			accent = 0;
		}

		setName( name );
		setStatus( status );

		String effect = "";
		if (pet != null){
			//实体盾牌：优先显示盾牌耐久（与护盾 Buff 严格区分）
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldPool pool = pet.shieldPool();
			if (pool != null){
				effect = "盾牌 " + pool.hp() + "/" + pool.max();
			}
			if (pet.skillReady && pet.readySkill != PokemonMode.SKILL_NONE){
				effect += (effect.isEmpty() ? "" : "  ") + "蓄势："
						+ com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef
								.nameOf( pet.readySkill );
			} else {
				int shield = pet.shielding();
				int temp = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TempHpBuff.bonus( pet );
				if (shield > 0) effect += (effect.isEmpty() ? "" : "  ") + "护盾 " + shield;
				if (temp > 0){
					effect += (effect.isEmpty() ? "" : "  ") + "临时+" + temp;
				}
				if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BorrowedArmorBuff
						.armorOf( pet ) != null){
					effect += (effect.isEmpty() ? "" : "  ") + "护甲";
				}
			}
		}
		setEffect( effect );

		setAccent( accent );

		//护盾条：与原版 HealthBar 同逻辑，白条覆盖“血量+护盾”的总比例，绿色血条画在上面
		float shieldRatio = ratio;
		float barRatio = ratio;
		boolean hasShield = pet != null && pet.shielding() > 0 && pet.HT > 0;
		if (hasShield){
			float max = Math.max( pet.HP + pet.shielding(), pet.HT );
			barRatio = pet.HP / max;
			shieldRatio = (pet.HP + pet.shielding()) / max;
		}
		hpShield.visible = hasShield;
		hpShield.size( (W - 12) * shieldRatio, 4 );

		hpFillGreen.size( (W - 12) * barRatio, 4 );
		hpFillYellow.size( (W - 12) * barRatio, 4 );
		hpFillRed.size( (W - 12) * barRatio, 4 );
		hpFillGreen.visible = ratio > 0.5f;
		hpFillYellow.visible = ratio > 0.2f && ratio <= 0.5f;
		hpFillRed.visible = ratio > 0f && ratio <= 0.2f;

		mpFill.size( (W - 12) * mpRatio, 3 );

		//开放地图阶段/环：只在宝可梦开放层或 BOSS 层出现，与队伍数量合并到右上角一行
		String route = routeText();
		boolean routeVisible = !route.isEmpty();
		if (routeVisible != lastRouteVisible){
			lastRouteVisible = routeVisible;
			nameText.maxWidth( routeVisible ? NAME_MAX_W_ROUTE : NAME_MAX_W );
		}

		int size = PokemonMode.party().size();
		String count = size + "/" + PokemonMode.MAX_PARTY + (routeVisible ? " " + route : "");
		if (!count.equals( lastCount )){
			lastCount = count;
			countText.text( count );
			positionCountText();
		}

		refreshBuffIcons( pet );
	}

	/**
	 * 阶段/环紧凑文本：开放地图用 "S阶段R环"，BOSS 层用 "S阶段B"；
	 * 其他楼层返回空串（只显示队伍数量）。
	 * 使用 3×5 像素字体可渲染的 ASCII，且尽量短，避免与名字行重叠。
	 */
	private String routeText(){
		if (Dungeon.level instanceof PokemonOpenLevel){
			PokemonOpenLevel open = (PokemonOpenLevel) Dungeon.level;
			int ring = 0;
			if (Dungeon.hero != null && Dungeon.hero.pos >= 0){
				ring = open.ringOfCell( Dungeon.hero.pos );
			}
			return "S" + open.stage() + "R" + ring;
		}
		if (Dungeon.bossLevel()){
			return "S" + PokemonMapRoute.stageOf( Dungeon.depth ) + "B";
		}
		return "";
	}

	/** 右上角 meta 文本右对齐：测量后贴到外框右内边距，避免长字符串溢出 108 宽度。 */
	private void positionCountText(){
		countText.measure();
		countText.x = x + W - 3 - countText.width();
		countText.y = y + 2;
	}

	/**
	 * 蓝量条下方的状态图标行：按出战宠物当前 buff 集合重建。
	 * 消失时机：buff 到期/被驱散后不再出现在 buffs() 里 → 下一次签名比对即整行重建，图标立刻消失；
	 * 宠物被收回（pet == null）时整行清空。
	 */
	private void refreshBuffIcons( TamedMob pet ){
		StringBuilder sig = new StringBuilder();
		java.util.Collection<Buff> buffs = (pet != null && pet.isAlive())
				? pet.buffs() : new ArrayList<Buff>();
		for (Buff b : buffs){
			int icon = b.icon();
			if (icon == BuffIndicator.NONE) continue;
			sig.append( icon ).append( ';' );
		}
		String s = sig.toString();
		if (s.equals( lastBuffSig )) return;
		lastBuffSig = s;

		for (BuffIcon ic : buffIcons){
			ic.destroy();
			ic.killAndErase();
		}
		buffIcons.clear();

		int count = 0;
		for (Buff b : buffs){
			if (count >= MAX_BUFF_ICONS) break;
			int icon = b.icon();
			if (icon == BuffIndicator.NONE) continue;
			BuffIcon bi = new BuffIcon( icon, false );
			b.tintIcon( bi );
			bi.x = x + 6 + count * 10;
			bi.y = y + 37;
			add( bi );
			buffIcons.add( bi );
			count++;
		}
	}

	private void setName( String name ){
		if (!name.equals( lastName )){
			lastName = name;
			nameText.text( name );
		}
	}

	private void setStatus( String status ){
		if (!status.equals( lastStatus )){
			lastStatus = status;
			statusText.text( status );
		}
	}

	private void setEffect( String effect ){
		if (!effect.equals( lastEffect )){
			lastEffect = effect;
			effectText.text( effect );
			effectText.hardlight( GOLD );
		}
		effectText.visible = !effect.isEmpty();
	}

	private void setAccent( int accent ){
		if (accent == lastAccent) return;
		lastAccent = accent;
		accentDeployed.visible = accent == 1;
		accentStandby.visible = accent == 2;
		accentBall.visible = accent == 3;
		accentNone.visible = accent == 0;
	}

	@Override
	protected void onClick(){
		if (!PokemonMode.active) return;

		TamedMob pet = PokemonMode.activePet();
		PokemonMode.PetData data = pet != null ? pet.data : PokemonMode.activeData();
		if (pet != null || data != null){
			GameScene.show( new WndTamedInfo( pet, data ) );
			return;
		}

		//没有出战/待出战宠物时，优先显示背包球内宠物
		int ballCount = 0;
		Pokeball firstBall = null;
		for (Pokeball b : PokemonMode.storedBalls()){
			if (b.storedPet != null){
				ballCount++;
				if (firstBall == null) firstBall = b;
			}
		}

		if (ballCount == 1 && firstBall != null){
			GameScene.show( new WndTamedInfo( null, firstBall.storedPet ) );
		} else {
			GameScene.show( new WndTamedParty() );
		}
	}
}
