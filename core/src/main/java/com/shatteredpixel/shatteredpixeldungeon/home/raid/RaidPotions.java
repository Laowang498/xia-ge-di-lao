package com.shatteredpixel.shatteredpixeldungeon.home.raid;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBattlePotion;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBuilding;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;

import java.util.ArrayList;
import java.util.Map;

final class RaidPotions {
	private final RaidCombat combat;
	private final Group visuals = new Group();
	private final ArrayList<Throw> throwsInBattle = new ArrayList<>();

	RaidPotions( RaidCombat combat, Group layer ){
		this.combat = combat;
		layer.add( visuals );
	}

	void toss( HomeBattlePotion potion, int x, int y, RaidBuilding tower ){
		Throw shot = new Throw( potion, x, y, tower );
		throwsInBattle.add( shot );
		visuals.add( shot.bottle );
		shot.positionBottle();
	}

	void update( float dt, Iterable<RaidUnit> allies, Iterable<RaidUnit> enemies, Map<HomeBuilding, Image> traps ){
		for (int i = 0; i < throwsInBattle.size(); ){
			Throw shot = throwsInBattle.get( i );
			if (shot.advance( dt, allies, enemies, traps )) i++;
			else throwsInBattle.remove( i );
		}
	}

	void end(){
		for (Throw shot : throwsInBattle) if (shot.tower != null) shot.tower.disruption = 0f;
		throwsInBattle.clear();
		visuals.clear();
	}

	private void burst( float x, float y, Emitter.Factory factory, int count ){
		Emitter emitter = (Emitter) visuals.recycle( Emitter.class );
		emitter.pos( x, y );
		emitter.burst( factory, count );
	}

	private final class Throw {
		final HomeBattlePotion potion;
		final int x, y;
		final float centerX, centerY;
		final RaidBuilding tower;
		final ItemSprite bottle;
		Group field;
		float elapsed;
		float sparkAt;
		int ticks;
		boolean landed;

		Throw( HomeBattlePotion potion, int x, int y, RaidBuilding tower ){
			this.potion = potion;
			this.x = x;
			this.y = y;
			this.tower = tower;
			centerX = x * 16f + 8f;
			centerY = y * 16f + 8f;
			bottle = new ItemSprite( potion.icon );
			bottle.originToCenter();
		}

		void positionBottle(){
			float fraction = Math.min( 1f, elapsed / potion.fallSeconds );
			bottle.x = centerX - bottle.origin.x;
			bottle.y = centerY - bottle.origin.y - 54f * (1f - fraction * fraction);
			bottle.angle = 540f * fraction;
		}

		boolean advance( float dt, Iterable<RaidUnit> allies, Iterable<RaidUnit> enemies, Map<HomeBuilding, Image> traps ){
			elapsed += dt;
			if (!landed){
				positionBottle();
				if (elapsed + 0.00001f < potion.fallSeconds) return true;
				elapsed = Math.max( 0, elapsed - potion.fallSeconds );
				landed = true;
				bottle.destroy();
				Sample.INSTANCE.play( Assets.Sounds.SHATTER );
				burst( centerX, centerY, Speck.factory( Speck.LIGHT ), 7 );
				switch (potion){
					case SIGHT:
						for (RaidUnit ally : allies) if (covers( ally )) ally.reveal();
						for (RaidUnit enemy : enemies) if (covers( enemy )) enemy.reveal();
						for (Map.Entry<HomeBuilding, Image> trap : traps.entrySet()){
							if (potion.covers( trap.getKey().x - x, trap.getKey().y - y )) trap.getValue().visible = true;
						}
						for (int dy = -2; dy <= 2; dy++) for (int dx = -2; dx <= 2; dx++){
							if (potion.covers( dx, dy ) && combat.validPotionCell( x + dx, y + dy )){
								burst( centerX + dx * 16f, centerY + dy * 16f, Speck.factory( Speck.DISCOVER ), 4 );
							}
						}
						return false;
					case DISRUPTION:
						if (tower == null || !tower.tower()) return false;
						tower.disruption = 8f;
						break;
					case HEALING:
						for (RaidUnit ally : allies) if (covers( ally )) heal( ally, 6 );
						// The initial heal and the four later ticks share the same field.
					case FROST:
						makeField();
						break;
				}
			}
			if (potion == HomeBattlePotion.DISRUPTION){
				if (!tower.tower() || elapsed >= 8f) return false;
				if (elapsed >= sparkAt){
					sparkAt = elapsed + 0.09f;
					double angle = elapsed * 9f;
					for (int side = -1; side <= 1; side += 2){
						burst( tower.centerX() + side * (float)Math.cos( angle ) * tower.worldW() * 0.6f,
								tower.centerY() - 8f + side * (float)Math.sin( angle ) * tower.worldH() * 0.45f,
								SparkParticle.STATIC, 1 );
					}
				}
				return true;
			}
			while (ticks < 4 && elapsed + 0.00001f >= ticks + 1){
				ticks++;
				if (potion == HomeBattlePotion.HEALING){
					for (RaidUnit ally : allies) if (covers( ally )) heal( ally, 2 );
				} else {
					for (RaidUnit ally : allies) frost( ally );
					for (RaidUnit enemy : enemies) frost( enemy );
				}
			}
			if (ticks < 4) return true;
			field.destroy();
			return false;
		}

		private boolean covers( RaidUnit unit ){
			return !unit.dead && potion.covers( (int)(unit.x / 16f) - x, (int)(unit.y / 16f) - y );
		}

		private void heal( RaidUnit unit, int hp ){
			if (unit.hp >= unit.maxHp) return;
			unit.hp = Math.min( unit.maxHp, unit.hp + hp );
			burst( unit.x, unit.y - 7f, Speck.factory( Speck.HEALING ), 4 );
		}

		private void frost( RaidUnit unit ){
			if (!unit.troop.infantry() || !unit.grounded() || !covers( unit )) return;
			unit.status.frostbite( combat.waterAt( unit.x, unit.y ) );
			burst( unit.x, unit.y - 7f, Speck.factory( Speck.BLIZZARD ), 4 );
		}

		private void makeField(){
			field = new Group();
			for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++){
				if (!combat.validPotionCell( x + dx, y + dy )) continue;
				ColorBlock cell = new ColorBlock( 16, 16, 0x38000000 | potion.color );
				cell.x = (x + dx) * 16f;
				cell.y = (y + dy) * 16f;
				field.add( cell );
			}
			visuals.add( field );
		}
	}
}
