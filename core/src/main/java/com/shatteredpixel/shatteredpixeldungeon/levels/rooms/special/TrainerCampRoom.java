package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.TrainerGuide;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Point;

/** A safe, unlocked trainer rest stop; rewards are tracked separately from exploration loot. */
public class TrainerCampRoom extends SpecialRoom {
    @Override public void paint(Level level) {
        Painter.fill(level, this, Terrain.WALL);
        Painter.fill(level, this, 1, Terrain.EMPTY_SP);
        entrance().set(Door.Type.REGULAR);
        Point center=center();
        TrainerGuide guide=new TrainerGuide();
        guide.pos=center.x+center.y*level.width();
        level.mobs.add(guide);
    }
    @Override public boolean canPlaceItem(Point point, Level level) { return false; }
    @Override public boolean canPlaceTrap(Point point) { return false; }
    @Override public boolean canPlaceCharacter(Point point, Level level) { return false; }
}
