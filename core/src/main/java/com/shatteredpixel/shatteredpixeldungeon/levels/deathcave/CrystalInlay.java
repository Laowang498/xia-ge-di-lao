package com.shatteredpixel.shatteredpixeldungeon.levels.deathcave;

import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.noosa.NoosaScript;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.Tilemap;

/** Render-only layer under heroes, mobs, dropped items, spells and fog; absent from saves. */
final class CrystalInlay extends Tilemap {
    private static final String TEXTURE = "environment/gululu_causeway.png";
    private final CrystalMineLevel cave;
    private volatile boolean dirty = true;

    CrystalInlay(CrystalMineLevel cave) {
        super(TEXTURE, new TextureFilm(TEXTURE, 16, 16));
        this.cave = cave;
        map(new int[cave.length()], cave.width());
    }

    void invalidate() { dirty = true; }

    @Override
    protected NoosaScript script() { return NoosaScript.get(); }

    @Override
    public void draw() {
        if (dirty) {
            dirty = false;
            for (int i = 0; i < data.length; i++) {
                // Exclude features instead of painting over their sprites. A changed terrain
                // cell (e.g. the collapsing seal) becomes a hole in the next frame.
                int value = cave.map[i] == Terrain.EMPTY && cave.traps.get(i) == null
                        && cave.plants.get(i) == null ? i : -1;
                if (value != data[i]) {
                    data[i] = value;
                    updateMapCell(i);
                }
            }
        }
        super.draw();
    }
}
