package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.graphics.Pixmap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.glwrap.Quad;
import com.watabou.noosa.NoosaScript;
import com.watabou.noosa.Visual;

import java.nio.Buffer;
import java.nio.FloatBuffer;

/** Batched world-space overlays. The light and shadow masks need no installed art. */
abstract class AtmosphereLayer extends Visual {
    private final FloatBuffer vertices = Quad.createSet(1024);
    private Pixmap mask;
    private SmartTexture lighting;
    private SmartTexture atlas;

    AtmosphereLayer(float x, float y, float width, float height) {
        super(x,y,width,height);
    }

    protected final void useLights() {
        if (lighting == null) {
            mask = new Pixmap(64, 32, Pixmap.Format.RGBA8888);
            mask.setBlending(Pixmap.Blending.None);
            for (int y=0; y<32; y++) for (int x=0; x<32; x++) {
                double d = Math.hypot(x-15.5,y-15.5)/16;
                int alpha = (int)(255*Math.pow(Math.max(0,1-d),1.35));
                mask.drawPixel(x,y,0xffffff00 | alpha);
                mask.drawPixel(32+x,y,0xffffff00 | Math.max(0,112-22*y));
            }
            lighting = TextureCache.get(mask);
        }
        use(lighting);
    }

    protected final void use(SmartTexture texture) {
        atlas = texture;
        texture.bind();
    }

    protected final void pool(float x, float y, float rx, float ry) {
        quad(x-rx,y-ry,2*rx,2*ry,0,0,32,32);
    }

    protected final void quad(float x, float y, float w, float h, int u, int v, int tw, int th) {
        if (vertices.remaining() < 16) return;
        float l=u/(float)atlas.width, t=v/(float)atlas.height;
        float r=(u+tw)/(float)atlas.width, b=(v+th)/(float)atlas.height;
        vertices.put(x).put(y).put(l).put(t);
        vertices.put(x+w).put(y).put(r).put(t);
        vertices.put(x+w).put(y+h).put(r).put(b);
        vertices.put(x).put(y+h).put(l).put(b);
    }

    protected final void flush(int color, float intensity) {
        int size = vertices.position()/16;
        if (size == 0) return;
        NoosaScript script = NoosaScript.get();
        script.camera(camera());
        script.uModel.valueM4(matrix);
        hardlight(color);
        script.lighting(rm,gm,bm,intensity,0,0,0,0);
        script.drawQuadSet(vertices,size);
        ((Buffer)vertices).clear();
    }

    @Override public void destroy() {
        if (mask != null) TextureCache.remove(mask);
        super.destroy();
    }
}
