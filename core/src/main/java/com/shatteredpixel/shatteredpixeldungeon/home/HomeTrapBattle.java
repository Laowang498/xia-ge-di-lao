package com.shatteredpixel.shatteredpixeldungeon.home;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Group;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** The same trap rules run in home defense and in raids against a snapshot. */
public final class HomeTrapBattle {

	/** 镖塔射程（格；云端可覆盖）。 */
	public static int DART_RANGE = 2;
	/** 镖塔/毒雾数值（云端可覆盖）。 */
	public static int DART_MIN_BASE = 8;
	public static int DART_MIN_PER_LEVEL = 2;
	public static int DART_MAX_EXTRA = 2;
	public static int GAS_BASE_SEC = 3;
	public static int GAS_PER_LEVEL_SEC = 1;
	private static final int TILE = DungeonTilemap.SIZE;
	private static final float DART_SPEED = 240f;
	private static final float GAS_TICK = 0.5f;
	private static final float EPSILON = 0.0001f;

	public interface Unit {
		float centerX();
		float centerY();
		boolean trapAlive();
		boolean trapEnemy();
		default boolean grounded(){ return true; }
		void trapDamage( int amount, HomeDamage type );
		void trapTeleport( float x, float y );
	}

	public interface TileTest {
		boolean test( int x, int y );
	}

	private final ArrayList<HomeBuilding> armed = new ArrayList<>();
	private final LinkedHashMap<String, HomeBuilding.Type> triggered = new LinkedHashMap<>();
	private final ArrayList<Unit> units = new ArrayList<>();
	private final ArrayList<DartShot> darts = new ArrayList<>();
	private final ArrayList<GasCloud> clouds = new ArrayList<>();
	private final Group effects = new Group();
	private final TileTest blocked, landingAllowed;
	private final Consumer<HomeBuilding> onTrigger;

	public HomeTrapBattle( Iterable<HomeBuilding> buildings, Group layer, TileTest blocked,
			TileTest landingAllowed, Consumer<HomeBuilding> onTrigger ){
		for (HomeBuilding building : buildings){
			if (building.type.trap() && building.operational()) armed.add( building );
		}
		this.blocked = blocked;
		this.landingAllowed = landingAllowed;
		this.onTrigger = onTrigger;
		layer.add( effects );
	}

	/** 镖塔伤害下限：基础 + 每级增量。 */
	public static int dartMin( int level ){ return DART_MIN_BASE + DART_MIN_PER_LEVEL * Math.max( 0, level - 1 ); }
	/** 镖塔伤害上限：下限 + 固定增量。 */
	public static int dartMax( int level ){ return dartMin( level ) + DART_MAX_EXTRA; }
	/** 毒雾持续秒数：基础 + 每级增量。 */
	public static int gasDuration( int level ){ return GAS_BASE_SEC + GAS_PER_LEVEL_SEC * Math.max( 0, level ); }

	public Map<String, HomeBuilding.Type> triggered(){ return Collections.unmodifiableMap( triggered ); }

	public void update( float dt, List<? extends Unit> enemies, List<? extends Unit> allies ){
		if (armed.isEmpty() && darts.isEmpty() && clouds.isEmpty()) return;
		units.clear();
		units.addAll( enemies );
		units.addAll( allies );
		darts.removeIf( shot -> shot.update( dt ) );
		clouds.removeIf( cloud -> cloud.update( dt ) );
		for (int i = 0; i < armed.size(); ){
			HomeBuilding trap = armed.get( i );
			boolean occupied = false;
			for (Unit unit : enemies){
				if (unit.trapAlive() && unit.grounded() && onTile( unit, trap.x, trap.y )){
					occupied = true;
					break;
				}
			}
			if (!occupied){
				i++;
				continue;
			}
			armed.remove( i );
			if (triggered.put( trap.trapId(), trap.type ) == null){
				onTrigger.accept( trap );
				activate( trap );
			}
		}
		units.clear();
	}

	public void end(){
		effects.destroy();
		armed.clear();
		darts.clear();
		clouds.clear();
		units.clear();
	}

	private void activate( HomeBuilding trap ){
		Sample.INSTANCE.play( Assets.Sounds.TRAP );
		switch (trap.type){
			case DART_TRAP:
				Unit target = nearestEnemy( trap.centerWorldX(), trap.centerWorldY() );
				if (target != null) darts.add( new DartShot( trap, target ) );
				break;
			case TOXIC_TRAP:
				Sample.INSTANCE.play( Assets.Sounds.GAS );
				clouds.add( new GasCloud( trap ) );
				break;
			case WARP_TRAP:
				warp( trap );
				break;
		}
	}

	private Unit nearestEnemy( float x, float y ){
		Unit nearest = null;
		float best = DART_RANGE * TILE;
		for (Unit unit : units){
			if (!unit.trapAlive() || !unit.trapEnemy() || !unit.grounded()) continue;
			float distance = (float)Math.hypot( unit.centerX() - x, unit.centerY() - y );
			if (distance <= best && (nearest == null || distance < best)){
				nearest = unit;
				best = distance;
			}
		}
		return nearest;
	}

	private static boolean onTile( Unit unit, int x, int y ){
		return cell( unit.centerX() ) == x && cell( unit.centerY() ) == y;
	}

	private static int cell( float p ){ return (int)Math.floor( p / TILE ); }

	private void warp( HomeBuilding trap ){
		int size = HomeBuilding.MAP_TILES;
		ArrayList<Integer> exits = new ArrayList<>();
		for (int y = 0; y < size; y++){
			for (int x = 0; x < size; x++){
				if (x != 0 && y != 0 && x != size - 1 && y != size - 1) continue;
				if (!landingAllowed.test( x, y )) continue;
				boolean occupied = false;
				for (Unit unit : units){
					if (unit.trapAlive() && unit.grounded() && onTile( unit, x, y )){
						occupied = true;
						break;
					}
				}
				if (!occupied) exits.add( y * size + x );
			}
		}
		if (exits.isEmpty()) return;
		Sample.INSTANCE.play( Assets.Sounds.TELEPORT );
		light( trap.centerWorldX(), trap.centerWorldY() );
		for (Unit unit : units){
			if (exits.isEmpty()) break;
			if (!unit.trapAlive() || !unit.grounded() || !onTile( unit, trap.x, trap.y )) continue;
			int exit = exits.remove( Random.Int( exits.size() ) );
			float x = (exit % size + 0.5f) * TILE, y = (exit / size + 0.5f) * TILE;
			unit.trapTeleport( x, y );
			light( x, y );
		}
	}

	private void light( float x, float y ){
		Emitter light = (Emitter)effects.recycle( Emitter.class );
		light.pos( x - 3, y - 9, 6, 8 );
		light.burst( Speck.factory( Speck.LIGHT ), 6 );
	}

	private final class DartShot {
		private final Unit target;
		private final int damage;
		private final ItemSprite art = new ItemSprite( ItemSpriteSheet.DART );
		private float x, y, remaining = DART_RANGE * TILE + TILE;

		private DartShot( HomeBuilding trap, Unit target ){
			this.target = target;
			damage = Random.IntRange( dartMin( trap.level ), dartMax( trap.level ) );
			x = trap.centerWorldX();
			y = trap.centerWorldY();
			art.originToCenter();
			positionArt( target.centerX() - x, target.centerY() - y );
			effects.add( art );
		}

		private boolean update( float dt ){
			if (!target.trapAlive()) return remove();
			float dx = target.centerX() - x, dy = target.centerY() - y;
			float distance = (float)Math.hypot( dx, dy );
			float step = Math.min( distance, Math.min( DART_SPEED * dt, remaining ) );
			float fraction = distance > 0f ? step / distance : 0f;
			float nx = x + dx * fraction, ny = y + dy * fraction;
			int samples = Math.max( 1, (int)Math.ceil( step / 4f ) );
			for (int i = 1; i <= samples; i++){
				float t = i / (float)samples;
				if (blocked.test( cell( x + (nx - x) * t ), cell( y + (ny - y) * t ) )) return remove();
			}
			if (step >= distance){
				target.trapDamage( damage, HomeDamage.PHYSICAL );
				Sample.INSTANCE.play( Assets.Sounds.HIT );
				return remove();
			}
			remaining -= step;
			if (remaining <= EPSILON) return remove();
			x = nx;
			y = ny;
			positionArt( dx, dy );
			return false;
		}

		private void positionArt( float dx, float dy ){
			art.x = x - art.width / 2f;
			art.y = y - art.height / 2f - 4f;
			art.angle = (float)Math.toDegrees( Math.atan2( dy, dx ) ) + 135f;
		}

		private boolean remove(){
			art.destroy();
			return true;
		}
	}

	private final class GasCloud {
		private final HomeBuilding trap;
		private final Group art = new Group();
		private final float duration;
		private float age;
		private int ticks;

		private GasCloud( HomeBuilding trap ){
			this.trap = trap;
			duration = gasDuration( trap.level );
			effects.add( art );
			showCells( 0 );
		}

		private boolean update( float dt ){
			age = Math.min( duration, age + dt );
			while ((ticks + 1) * GAS_TICK <= age + EPSILON){
				ticks++;
				if (ticks <= 2) showCells( ticks );
				for (Unit unit : units){
					if (!unit.trapAlive() || !unit.grounded()) continue;
					int dx = Math.abs( cell( unit.centerX() ) - trap.x );
					int dy = Math.abs( cell( unit.centerY() ) - trap.y );
					if (dx <= 1 && dy <= 1 && dx + dy <= ticks) unit.trapDamage( 1, HomeDamage.POISON );
				}
			}
			if (age < duration) return false;
			art.destroy();
			return true;
		}

		private void showCells( int distance ){
			for (int dy = -1; dy <= 1; dy++){
				for (int dx = -1; dx <= 1; dx++){
					if (Math.abs( dx ) + Math.abs( dy ) != distance) continue;
					float x = (trap.x + dx) * TILE, y = (trap.y + dy) * TILE;
					ColorBlock mist = new ColorBlock( TILE, TILE, 0x334DA33A );
					mist.x = x;
					mist.y = y;
					art.add( mist );
					Emitter particles = new Emitter();
					art.add( particles );
					particles.pos( x + 1, y + 1, TILE - 2, TILE - 2 );
					particles.pour( Speck.factory( Speck.TOXIC ), 0.18f );
				}
			}
		}
	}
}
