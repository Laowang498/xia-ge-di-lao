package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.home.HomeBuilding;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeResearch;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeResourceArt;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTechnology;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.HomeScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;
import java.util.Locale;

public final class WndUniversity extends Window {
	private static final int MARGIN = 4;
	private static final int BUTTON = 22;
	private static final int GAP = 3;
	private static final int TAB_TOP = 42;
	private static final int NODE_HEIGHT = 30;
	private static final String ICONS = "interfaces/home_technology.png";
	private static final int ICON_SIZE = 16;
	private static TextureFilm iconFilm;

	private final HomeBuilding university;
	private final Runnable manage, resourcesChanged;
	private final int width, height;
	private final RenderedTextBlock heading, wallet, timer;
	private final RedButton action;
	private final ArrayList<RedButton> tabs = new ArrayList<>();
	private final ArrayList<HomeTechnology> nodes = new ArrayList<>();
	private HomeTechnology.Group category = HomeTechnology.Group.INFANTRY;
	private HomeTechnology selected;
	private ScrollPane pane, detailPane;
	private HomeTechnology previousProject;
	private HomeResearch.Status previousStatus;
	private int previousPrice = -1, previousStars = -1, previousDiamonds = -1;
	private String previousTime = "";
	private final int bodyTop, bodyBottom;

	public WndUniversity( HomeBuilding university, Runnable manage, Runnable resourcesChanged ){
		this.university = university;
		this.manage = manage;
		this.resourcesChanged = resourcesChanged;
		width = Math.min( 300, WndRaidHistory.availableWidth() );
		height = Math.min( 288, WndRaidHistory.availableHeight() );
		resize( width, height );
		int inside = width - 2 * MARGIN;
		heading = WndRaidHistory.label( this, "", 8, TITLE_COLOR, MARGIN, MARGIN, inside );
		Image star = HomeResourceArt.star( 9 );
		star.x = MARGIN;
		star.y = MARGIN + 10;
		add( star );
		wallet = WndRaidHistory.label( this, "", 7, TITLE_COLOR, MARGIN + 11, MARGIN + 11, inside - 11 );
		timer = WndRaidHistory.label( this, "", 7, WHITE, MARGIN, MARGIN + 21, inside );
		int columns = width < 210 ? 3 : 6;
		int tabW = (inside - (columns - 1) * GAP) / columns;
		HomeTechnology.Group[] categories = HomeTechnology.Group.values();
		for (int i = 0; i < categories.length; i++){
			HomeTechnology.Group group = categories[i];
			RedButton button = new RedButton( msg( "tech_" + group.name().toLowerCase( Locale.ROOT ) ), 7 ){
				@Override protected void onClick(){ selectCategory( group ); }
			};
			button.setRect( MARGIN + i % columns * (tabW + GAP), TAB_TOP + i / columns * (BUTTON + GAP), tabW, BUTTON );
			tabs.add( button );
			add( button );
		}
		bodyTop = TAB_TOP + ((categories.length + columns - 1) / columns) * (BUTTON + GAP);
		bodyBottom = height - MARGIN - BUTTON - GAP;
		int buttonW = (inside - 2 * GAP) / 3;
		addButton( msg( "info_close" ), MARGIN, buttonW, this::hide );
		addButton( msg( "tech_manage" ), MARGIN + buttonW + GAP, buttonW, () -> { hide(); manage.run(); } );
		action = addButton( "", MARGIN + 2 * (buttonW + GAP), buttonW, this::confirmAction );
		HomeTechnology project = HomeData.research().project();
		selectCategory( project == null ? category : project.group );
	}

	private RedButton addButton( String title, int x, int w, Runnable click ){
		RedButton button = new RedButton( title, 7 ){
			@Override protected void onClick(){ click.run(); }
		};
		button.setRect( x, height - MARGIN - BUTTON, w, BUTTON );
		add( button );
		return button;
	}

	private void selectCategory( HomeTechnology.Group group ){
		category = group;
		for (int i = 0; i < tabs.size(); i++) tabs.get( i ).textColor( i == group.ordinal() ? TITLE_COLOR : WHITE );
		nodes.clear();
		for (HomeTechnology technology : HomeTechnology.values()){
			if (technology.group == category) nodes.add( technology );
		}
		nodes.sort( java.util.Comparator.comparingInt( HomeTechnology::tier ) );
		selected = nodes.contains( HomeData.research().project() ) ? HomeData.research().project() : nodes.get( 0 );
		refreshBody( 0f );
	}

	private void refreshBody( float scroll ){
		if (pane != null){ remove( pane ); pane.destroy(); }
		if (detailPane != null){ remove( detailPane ); detailPane.destroy(); detailPane = null; }
		Component body = new Component();
		HomeResearch research = HomeData.research();
		int available = width - 2 * MARGIN;
		boolean sideBySide = width >= 235;
		int leftW = sideBySide ? (available - GAP) / 2 : available;
		int inside = leftW - 5;
		int columns = inside < 130 ? 1 : 2;
		int nodeWidth = (inside - GAP) / columns;
		for (int i = 0; i < nodes.size(); i++){
			HomeTechnology node = nodes.get( i );
			int x = i % columns * (nodeWidth + GAP);
			int y = i / columns * (NODE_HEIGHT + GAP);
			ColorBlock block = new ColorBlock( nodeWidth, NODE_HEIGHT, node == selected ? 0xFF35666A : 0xFF3A2E27 );
			block.x = x;
			block.y = y;
			body.add( block );
			addIcon( body, node, x + 3, y + (NODE_HEIGHT - ICON_SIZE) / 2f );
			WndRaidHistory.label( body, name( node ), 7, TITLE_COLOR, x + 22, y + 2, nodeWidth - 24 );
			WndRaidHistory.label( body, msg( "tech_node", node.stars, status( research.status( node ) ) ),
					6, WHITE, x + 22, y + 18, nodeWidth - 24 );
		}
		float y = (nodes.size() + columns - 1) / columns * (NODE_HEIGHT + GAP);
		if (!sideBySide) y = layoutDetails( body, y, inside );
		body.setSize( inside, y + 3 );
		pane = new ScrollPane( body ){
			@Override public void onClick( float x, float y ){
				int col = (int)(x / (nodeWidth + GAP));
				int row = (int)(y / (NODE_HEIGHT + GAP));
				int index = row * columns + col;
				if (x >= 0 && y >= 0 && col < columns && index < nodes.size()
						&& x % (nodeWidth + GAP) < nodeWidth && y % (NODE_HEIGHT + GAP) < NODE_HEIGHT){
					selected = nodes.get( index );
					refreshBody( content().camera.scroll.y );
				}
			}
		};
		add( pane );
		int paneHeight = Math.max( 10, bodyBottom - bodyTop );
		pane.setRect( MARGIN, bodyTop, leftW, paneHeight );
		pane.scrollTo( 0f, scroll );
		if (sideBySide){
			Component details = new Component();
			int detailW = available - leftW - GAP;
			details.setSize( detailW - 5, layoutDetails( details, 0, detailW - 5 ) + 3 );
			detailPane = new ScrollPane( details );
			add( detailPane );
			detailPane.setRect( MARGIN + leftW + GAP, bodyTop, detailW, paneHeight );
		}
		renderStatus();
	}

	private float layoutDetails( Component body, float y, int width ){
		addIcon( body, selected, 2, y + 2 );
		y = Math.max( y + 19, WndRaidHistory.label( body, name( selected ), 9, TITLE_COLOR,
				22, y + 3, width - 24 ).bottom() );
		y = WndRaidHistory.label( body, msg( "tech_" + selected.key + "_desc" ), 8, WHITE,
				2, y + 3, width - 4 ).bottom();
		y = WndRaidHistory.label( body, msg( "tech_cost", selected.stars, duration( selected.durationMs( university ) ) ),
				7, TITLE_COLOR, 2, y + 3, width - 4 ).bottom();
		HomeTechnology prerequisite = selected.prerequisite();
		if (prerequisite != null){
			y = WndRaidHistory.label( body, msg( "tech_requires", name( prerequisite ) ),
					7, WHITE, 2, y + 3, width - 4 ).bottom();
		}
		HomeTechnology exclusive = selected.exclusiveWith();
		return exclusive == null ? y : WndRaidHistory.label( body, msg( "tech_exclusive", name( exclusive ) ),
				7, WHITE, 2, y + 3, width - 4 ).bottom();
	}

	private static void addIcon( Component body, HomeTechnology technology, float x, float y ){
		if (iconFilm == null) iconFilm = new TextureFilm( ICONS, ICON_SIZE, ICON_SIZE );
		Image image = new Image( ICONS );
		int frame;
		switch (technology){
			case ALCHEMY_RECIPE: frame = HomeTechnology.WATER_MILL.ordinal(); break;
			case ALCHEMY_SPEED: frame = HomeTechnology.IRON_PICK.ordinal(); break;
			case TOUGH_HIDE: frame = HomeTechnology.INFANTRY_HEALTH.ordinal(); break;
			case RONIN: frame = HomeTechnology.LAST_HERO.ordinal(); break;
			default: frame = technology.ordinal();
		}
		image.frame( iconFilm.get( frame ) );
		image.x = x;
		image.y = y;
		body.add( image );
	}

	private void renderStatus(){
		HomeResearch research = HomeData.research();
		long now = System.currentTimeMillis();
		previousStatus = research.status( selected );
		previousProject = research.project();
		previousPrice = research.rushPrice( now );
		previousStars = research.stars();
		previousDiamonds = HomeData.diamond();
		heading.text( msg( "tech_header", university.level, university.researchSpeedPercent() ) );
		wallet.text( msg( "tech_wallet", previousStars, previousDiamonds ) );
		updateTime( now );
		action.text( previousStatus == HomeResearch.Status.RESEARCHING
				? msg( "tech_rush_price", previousPrice ) : msg( "tech_start" ) );
		action.enable( previousStatus == HomeResearch.Status.AVAILABLE
				|| previousStatus == HomeResearch.Status.RESEARCHING && previousPrice > 0 && previousDiamonds >= previousPrice );
	}

	private void updateTime( long now ){
		String time = previousProject == null ? msg( "tech_idle" )
				: msg( "tech_progress", name( previousProject ), duration( HomeData.research().remainingMs( now ) ) );
		if (!previousTime.equals( time )){
			previousTime = time;
			timer.text( time );
		}
	}

	@Override public void update(){
		super.update();
		HomeResearch research = HomeData.research();
		long now = System.currentTimeMillis();
		if (previousProject != research.project() || previousStatus != research.status( selected )
				|| previousStars != research.stars() || previousDiamonds != HomeData.diamond()){
			refreshBody( pane.content().camera.scroll.y );
		} else if (previousPrice != research.rushPrice( now )){
			renderStatus();
		} else updateTime( now );
	}

	private void confirmAction(){
		HomeTechnology technology = selected;
		HomeResearch research = HomeData.research();
		boolean rush = research.status( technology ) == HomeResearch.Status.RESEARCHING;
		int price = research.rushPrice( System.currentTimeMillis() );
		HomeScene scene = (HomeScene) com.watabou.noosa.Game.scene();
		scene.add( new WndOptions( name( technology ),
				rush ? msg( "tech_confirm_rush", price ) : msg( "tech_confirm_start", technology.stars ),
				msg( rush ? "tech_rush" : "tech_start" ), msg( "raid_cancel" ) ){
			@Override protected void onSelect( int index ){
				if (index != 0) return;
				long now = System.currentTimeMillis();
				if (rush) HomeData.rushResearch( technology, price, now );
				else HomeData.startResearch( technology, now );
				resourcesChanged.run();
				refreshBody( pane.content().camera.scroll.y );
			}
		} );
	}

	private static String name( HomeTechnology technology ){ return msg( "tech_" + technology.key ); }
	private static String status( HomeResearch.Status status ){ return msg( "tech_" + status.name().toLowerCase( Locale.ROOT ) ); }
	private static String msg( String key, Object... args ){ return Messages.get( HomeScene.class, key, args ); }
	private static String duration( long millis ){
		long seconds = (millis + 999) / 1000;
		return String.format( Locale.ROOT, "%d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60 );
	}
}
