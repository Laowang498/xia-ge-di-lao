package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.MechaTransform.FusionState;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PointF;

/** 机关师融合变身专用。只在渲染线程触发，不参与回合与退出回调。 */
public final class MechaShiftFx extends Image {
    private static final String SHEET = "effects/mecha_shift.png";
    private static final String SOUND = "sounds/mecha_shift_";
    private static String activeSound;
    private static int sequence;
    private final int token, start, frames;
    private final CharSprite caster;
    private final boolean release;
    // 与三帧入甲的 4→6 fps 一致；入甲使用自己的快速图帧和声轨，不能再乘一次。
    static final float FAST_RELEASE_RATE = 1.5f;
    private final float visualRate;
    private float age;
    private int last = -1;

    // 30fps，背/前逐帧交错，原点为机甲两脚之间 (48,63)。
    private MechaShiftFx(CharSprite sprite, boolean fast, boolean release, int layer) {
        super(SHEET);
        this.caster = sprite;
        this.release = release;
        visualRate = release && fast ? FAST_RELEASE_RATE : 1f;
        token = sequence;
        start = 2 * (release ? 66 : fast ? 36 : 0) + layer;
        frames = !release && !fast ? 36 : 30;
        scale.set(sprite.scale.x);
        setFrame(0);
        x = sprite.x + sprite.width()/2f - 48*scale.x;
        y = sprite.y + sprite.height() - (63+3)*scale.y;
    }

    private void setFrame(int index) {
        int tile = start + index*2;
        frame((tile%16)*96, (tile/16)*72, 96, 72);
        last = index;
    }

    @Override public void update() {
        super.update();
        age += Game.elapsed * visualRate;
        int i = (int)(age*30);
        if (i>=frames || token!=sequence || Dungeon.hero==null || Dungeon.hero.sprite!=caster
                || (!release && !MorphForm.isMecha(Dungeon.hero))) {
            killAndErase();
            return;
        }
        visible = caster.visible;
        if (last!=i) setFrame(i);
    }

    public static void show(Hero hero, boolean release) {
        if (hero!=Dungeon.hero || hero.sprite==null || Dungeon.level==null
                || !(Game.scene() instanceof GameScene) || !MorphForm.isMecha(hero)) return;
        stop();
        FusionState state = hero.buff(FusionState.class);
        boolean fusion = !release && state!=null && !state.pets().isEmpty();
        boolean fast = SPDSettings.snowfieldAnimSpeed();
        String cue = release ? (fast ? "release_fast" : "release")
                : (fast ? "fast" : "normal") + (fusion ? "_fusion" : "");
        // 单个预混音：机械锁定点对齐第 3 帧。无延迟声音队列、无循环、无跨场景复播。
        if (Sample.INSTANCE.isEnabled()) {
            try {
                String file = SOUND+cue+".wav";
                if (Sample.INSTANCE.loadOptional(file,Gdx.files.internal(file))) {
                    activeSound = file;
                    Sample.INSTANCE.play(file, .82f);
                }
            } catch (RuntimeException missingAudio) {
                // 无音频设备时不阻塞视觉层和回合。
            }
        }
        try {
            CharSprite sprite = hero.sprite;
            GameScene.floorEffect(new MechaShiftFx(sprite,fast,release,0));
            GameScene.effect(new MechaShiftFx(sprite,fast,release,1));
            if (fusion) {
                int linked = 0;
                for (FusionState.PetInfo pet : state.pets()) {
                    int cell = pet.originPos;
                    if (cell<0 || cell>=Dungeon.level.length() || !Dungeon.level.heroFOV[cell]
                            || Dungeon.level.distance(cell,hero.pos)>7) continue;
                    GameScene.effect(new Transfer(cell,sprite));
                    if (++linked>=4) break; // 仅限制同屏光束，融合数量不变。
                }
            }
        } catch (RuntimeException missingGraphics) {
            // 表现层不可影响退甲、装备返还和宠物结算。
        }
    }

    public static void stop() {
        ++sequence;
        if (activeSound!=null) {
            String previous = activeSound;
            activeSound = null;
            try { Sample.INSTANCE.unload(previous); } catch (RuntimeException ignored) {}
        }
    }

    // 沿真实可见机器人到机体的弧线汇入，遮蔽区域不显示来源，消失的宠物不保留引用。
    private static final class Transfer extends Group {
        private final int token = sequence;
        private final ColorBlock[] streak = new ColorBlock[18];
        private final PointF from, to;
        private float age;
        Transfer(int cell, CharSprite sprite) {
            from = DungeonTilemap.raisedTileCenterToWorld(cell);
            to = sprite.center();
            for (int i=0;i<streak.length;i++) {
                ColorBlock p = new ColorBlock(1,1,i%6==0 ? 0xFFEDFFFF : 0xFF48D7EB);
                p.visible = false;
                add(p);
                streak[i]=p;
            }
        }
        @Override public void update() {
            super.update();
            age += Game.elapsed;
            if (token!=sequence || age>.44f) { killAndErase(); return; }
            for (int j=0;j<3;j++) {
                float u = (age-j*.045f)/.34f;
                float px=0,py=0;
                for (int i=0;i<6;i++) {
                    ColorBlock p=streak[6*j+i];
                    float v=u-i*.043f;
                    p.visible = u<1 && v>=0;
                    if (!p.visible) continue;
                    p.x=from.x+(to.x-from.x)*v;
                    p.y=from.y+(to.y-from.y)*v-(6+j*4)*(float)Math.sin(Math.PI*v);
                    float dx=px-p.x,dy=py-p.y;
                    p.angle=i==0 ? 0 : (float)Math.toDegrees(Math.atan2(dy,dx));
                    p.scale.set(i==0 ? 1.6f : (float)Math.sqrt(dx*dx+dy*dy)+.35f,i==0 ? 1.6f : .8f);
                    p.alpha(1-i*.145f);
                    px=p.x; py=p.y;
                }
            }
        }
    }
}
