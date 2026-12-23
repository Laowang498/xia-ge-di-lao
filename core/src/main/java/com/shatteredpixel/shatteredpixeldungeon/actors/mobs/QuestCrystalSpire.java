package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CrystalSpireSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

/**
 * 水晶矿洞事件的水晶尖塔（300 HP，仅铁镐可造成伤害）。
 *
 * 与原版 {@link CrystalSpire} 的区别：
 *  - 不主动攻击、不落水晶；
 *  - 不唤醒/强化水晶守卫，不触发黑匠任务结算；
 *  - 阈值波次（88% 绝命头目追加 / 66% / 33% / 15%）通过 {@link Listener} 通知关卡导演。
 */
public class QuestCrystalSpire extends Mob {

    /** 关卡导演回调。 */
    public interface Listener {
        void onFirstHit(QuestCrystalSpire spire);
        /** wave：0 = 88%（仅绝命头目）；1 = 66%；2 = 33%；3 = 15%。 */
        void onWave(QuestCrystalSpire spire, int wave);
        void onDestroyed(QuestCrystalSpire spire);
        /** 尖塔每回合推进一次（首次受击后用于精灵支援计时）。 */
        void onTick(QuestCrystalSpire spire);
    }

    {
        HP = HT = 300;
        spriteClass = CrystalSpireSprite.Blue.class;

        EXP = 0;
        state = PASSIVE;
        alignment = Alignment.NEUTRAL;

        properties.add(Property.IMMOVABLE);
        properties.add(Property.BOSS);
        properties.add(Property.INORGANIC);
        properties.add(Property.STATIC);
    }

    private static final String KEY_FIRST_HIT = "first_hit";
    private static final String KEY_WAVES = "waves_fired";

    private Listener listener;
    private boolean firstHit;
    private final boolean[] fired = new boolean[4];

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    /** 读档后 listener 不会随存档恢复，按需从当前关卡重新绑定。 */
    private void ensureListener() {
        if (listener == null && Dungeon.level instanceof Listener) {
            listener = (Listener) Dungeon.level;
        }
    }

    public boolean firstHit() {
        return firstHit;
    }

    @Override
    protected boolean act() {
        ensureListener();
        if (listener != null && firstHit && HP > 0) {
            listener.onTick(this);
        }
        spend(TICK);
        return true;
    }

    @Override
    public boolean interact(Char c) {
        if (c != Dungeon.hero) return true;

        final Pickaxe pick = Dungeon.hero.belongings.getItem(Pickaxe.class);
        if (pick == null) {
            GLog.w("你需要一把铁镐才能挖掘水晶尖塔。");
            return true;
        }

        Dungeon.hero.sprite.attack(pos, new Callback() {
            @Override
            public void call() {
                int dmg = pick.damageRoll(QuestCrystalSpire.this);
                damage(dmg, pick);
                sprite.bloodBurstA(Dungeon.hero.sprite.center(), dmg);
                BossHealthBar.bleed(HP <= HT / 3);

                if (isAlive()) {
                    Sample.INSTANCE.play(Assets.Sounds.SHATTER, 1f, Random.Float(1.15f, 1.25f));
                    ((CrystalSpireSprite) sprite).updateIdle();
                }

                Invisibility.dispel(Dungeon.hero);
                Dungeon.hero.spendAndNext(pick.delayFactor(QuestCrystalSpire.this));
            }
        });
        return false;
    }

    @Override
    public void damage(int dmg, Object src) {
        ensureListener();
        if (!(src instanceof Pickaxe)) {
            dmg = 0;
        }
        if (dmg <= 0) {
            return;
        }

        boolean wasAlive = HP > 0;
        super.damage(dmg, src);

        if (wasAlive && !firstHit) {
            firstHit = true;
            BossHealthBar.assignBoss(this);
            com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.begin(this);
            Music.INSTANCE.play(Assets.Music.CAVES_TENSE, true);
            if (listener != null) listener.onFirstHit(this);
        }

        if (HP > 0) {
            checkWaves();
        }
    }

    private void checkWaves() {
        float pct = HP / (float) HT;

        if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES) && !fired[0] && pct <= 0.88f) {
            fire(0);
        }
        if (!fired[1] && pct <= 0.66f) {
            fire(1);
        }
        if (!fired[2] && pct <= 0.33f) {
            fire(2);
        }
        if (!fired[3] && pct <= 0.15f) {
            fire(3);
        }
    }

    private void fire(int wave) {
        fired[wave] = true;
        PixelScene.shake(1, 0.5f);
        if (listener != null) listener.onWave(this, wave);
    }

    @Override
    public void die(Object cause) {
        ensureListener();
        super.die(cause);
        if (listener != null) listener.onDestroyed(this);
    }

    @Override
    public boolean add(Buff buff) {
        return false;
    }

    @Override
    public void beckon(int cell) {
    }

    @Override
    public boolean reset() {
        return true;
    }

    @Override
    public float spawningWeight() {
        return 0;
    }

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(KEY_FIRST_HIT, firstHit);
        bundle.put(KEY_WAVES, fired);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        firstHit = bundle.contains(KEY_FIRST_HIT) && bundle.getBoolean(KEY_FIRST_HIT);
        boolean[] loaded = bundle.contains(KEY_WAVES) ? bundle.getBooleanArray(KEY_WAVES) : null;
        if (loaded != null) {
            for (int i = 0; i < Math.min(loaded.length, fired.length); i++) {
                fired[i] = loaded[i];
            }
        }
    }
}
