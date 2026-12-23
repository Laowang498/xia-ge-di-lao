package com.shatteredpixel.shatteredpixeldungeon.items.artifacts;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.doorweaver.CaptureWindow;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.items.*;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import java.util.ArrayList;

public final class CaptiveHand extends Artifact {
    public static final String AC_REACH="REACH";
    public static final int RANGE=5;
    private static final int REACH_COST = 180;
    private static final String REACH_COOLDOWN = "reach_cooldown";
    private static final ThreadLocal<Hero> PICKUP = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> ACTIVE_CONTROL = new ThreadLocal<>();
    private final CaptureWindow storm = new CaptureWindow();
    private boolean selecting;

    {
        image=ItemSpriteSheet.ARTIFACT_CAPTIVE_HAND;
        defaultAction=AC_REACH;levelCap=10;
    }

    public static final class Bolt {}

    public static CaptiveHand equipped(Hero hero) {
        if(hero==null||hero.belongings==null) return null;
        if(hero.belongings.artifact instanceof CaptiveHand) return (CaptiveHand)hero.belongings.artifact;
        if(hero.belongings.misc instanceof CaptiveHand) return (CaptiveHand)hero.belongings.misc;
        return null;
    }

    public static int extraHT(Hero hero){ return equipped(hero)!=null?10:0; }
    public static boolean isFreePickup(Hero hero){ return PICKUP.get()==hero; }

    @Override public void activate(Char ch){
        super.activate(ch);
        if(ch instanceof Hero)((Hero)ch).updateHT(false);
    }
    @Override public boolean doUnequip(Hero hero,boolean collect,boolean single){
        boolean ok=super.doUnequip(hero,collect,single);
        if(ok)hero.updateHT(false);
        return ok;
    }
    @Override protected ArtifactBuff passiveBuff(){return new ReachRecharge();}

    // The item owns the debt, not the equipped buff. Re-equipping only restarts the ticker.
    private void startRecharge() {
        cooldown = REACH_COST;
        partialCharge = 0;
        updateQuickslot();
    }

    private final class ReachRecharge extends ArtifactBuff {
        @Override public boolean act() {
            if (cooldown > 0 && target instanceof Hero) {
                // Recharging is separate from ArtifactRecharge, which calls charge() itself.
                Recharging bonus = target.buff(Recharging.class);
                float boost = bonus == null ? 0f : 0.25f * Math.max(0f, bonus.remainder());
                CaptiveHand.this.charge((Hero) target, 1f + boost);
            }
            spend(TICK);
            return true;
        }
    }

    @Override public void charge(Hero hero, float amount) {
        if (cooldown <= 0 || !Float.isFinite(amount) || amount <= 0 || !canUse(hero)) return;
        // One unit is one base turn. The ring multiplier already includes charge-speed affixes.
        int previous = chargePercent();
        partialCharge += amount * RingOfEnergy.artifactChargeMultiplier(hero);
        int whole = (int) (partialCharge + 0.0001f);
        if (whole > 0) {
            cooldown = Math.max(0, cooldown - whole);
            partialCharge = cooldown == 0 ? 0 : Math.max(0f, partialCharge - whole);
        }
        if (cooldown == 0 || chargePercent() != previous) updateQuickslot();
    }

    private int chargePercent() {
        return (int) ((REACH_COST - cooldown + partialCharge) * 100 / REACH_COST);
    }

    private boolean checkCharge() {
        if (cooldown == 0) return true;
        GLog.w(Messages.get(this, "charging", cooldown));
        return false;
    }

    private boolean canUse(Hero hero){return hero!=null&&hero.isAlive()&&isEquipped(hero)&&!cursed&&hero.buff(MagicImmune.class)==null;}

    @Override public ArrayList<String> actions(Hero hero){
        ArrayList<String> a=super.actions(hero);
        if(canUse(hero) && cooldown == 0)a.add(AC_REACH);
        return a;
    }

    @Override public void execute(Hero hero,String action){
        if(!AC_REACH.equals(action)){super.execute(hero,action);return;}
        if(!canUse(hero)||selecting){
            GLog.w(Messages.get(this,"unavailable"));
            return;
        }
        if (!checkCharge()) return;
        selecting=true;
        final Level level=Dungeon.level;
        GameScene.selectCell(new CellSelector.Listener(){
            @Override public String prompt(){return Messages.get(CaptiveHand.this,"prompt");}
            @Override public void onSelect(Integer cell){
                selecting=false;
                if(cell==null||level!=Dungeon.level||!canUse(hero))return;
                reach(hero,cell);
            }
        });
    }

    /** The target is validated again at commit; no action cost for invalid or cancelled targets. */
    public boolean reach(Hero hero,int cell){
        if(!canUse(hero)||Dungeon.level==null||cell<0||cell>=Dungeon.level.length()||cell==hero.pos
                ||!Dungeon.level.heroFOV[cell]||Dungeon.level.distance(hero.pos,cell)>RANGE){
            GLog.w(Messages.get(this,"invalid_target"));return false;
        }
        if (!checkCharge()) return false;
        Level level=Dungeon.level;
        Char c=Actor.findChar(cell);
        if(c!=null&&(!c.isUntargetable()||Char.blocksCellInteraction(c))){
            if(!c.isAlive()||c.isUntargetable()){GLog.w(Messages.get(this,"invalid_target"));return false;}
            Paralysis previous = c.buff(Paralysis.class);
            float before = previous == null ? 0f : previous.cooldown();
            withHeroControl(hero,()->Buff.prolong(c,Paralysis.class,2f));
            // Rejected debuffs may return an unattached instance. A lethal bolt still counts.
            Paralysis applied = c.buff(Paralysis.class);
            if (c.isAlive() && (applied == null || applied.cooldown() <= before)) {
                GLog.w(Messages.get(this, "no_effect"));
                return false;
            }
            startRecharge();
            super.execute(hero,AC_REACH);
            showReach(hero,cell,false);
            Talent.onArtifactUsed(hero);
            hero.busy();hero.spend(Actor.TICK);hero.next();
            Catalog.countUse(getClass());
            return true;
        }
        if(level.isInUnopenedLockedRoom(cell)){GLog.w(Messages.get(Level.class,"locked_room_pickup"));return false;}
        Heap heap=level.heaps.get(cell);
        if(heap==null||heap.type!=Heap.Type.HEAP||heap.buriedHidden()||heap.peek()==null){
            GLog.w(Messages.get(this,"nothing"));return false;
        }
        int dx=Integer.signum(cell%level.width()-hero.pos%level.width()),dy=Integer.signum(cell/level.width()-hero.pos/level.width());
        int dest=hero.pos+dx+dy*level.width();
        Item item=heap.peek();
        if(dest==cell){return false;}
        if(level.insideMap(dest)&&level.passable[dest]&&!level.solid[dest]&&!level.pit[dest]
                && !level.avoid[dest] && !com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver.blocksStep(hero,dest)
                && (level.heaps.get(dest)==null||level.heaps.get(dest).type==Heap.Type.HEAP)){
            heap.pickUp();
            level.drop(item,dest);
        } else {
            final boolean collected;
            PICKUP.set(hero);
            try {collected=item.doPickUp(hero,cell);} finally {PICKUP.remove();}
            if(!collected){GLog.w(Messages.get(this,"no_space"));return false;}
            if(level.heaps.get(cell)==heap&&heap.peek()==item)heap.pickUp();
        }
        startRecharge();
        showReach(hero,cell,true);
        Catalog.countUse(getClass());
        return true;
    }

    private void showReach(Hero hero,int cell, boolean carrying){
        if (hero.sprite==null||hero.sprite.parent==null) return;
        final Level level=Dungeon.level;
        final com.watabou.utils.PointF source=hero.sprite.center(), target=DungeonTilemap.tileCenterToWorld(cell);
        com.watabou.noosa.Image flying=new com.watabou.noosa.Image("sprites/captive_hand_fx.png"){
            private float age;
            @Override public void update() {
                super.update();
                age+=com.watabou.noosa.Game.elapsed;
                float duration=carrying?.52f:.37f;
                if (Dungeon.level!=level||age>=duration){killAndErase();return;}
                float outward=Math.min(1,age/.19f);
                float returnTrip=carrying?Math.max(0,(age-.25f)/.21f):0f;
                float eased=outward*(2-outward);
                float along=eased*(1-Math.min(1,returnTrip));
                float shell=age<.19f?.75f+1.45f*eased:2.3f;
                if(age>=duration-.07f)alpha((duration-age)/.07f);
                scale.set(shell);
                x=source.x+(target.x-source.x)*along-8;
                y=source.y+(target.y-source.y)*along-8-(float)Math.sin(along*Math.PI)*6;
            }
        };
        flying.origin.set(8,8);
        flying.x=source.x-8; flying.y=source.y-8;
        flying.flipHorizontal=target.x<source.x;
        hero.sprite.parent.addToFront(flying);
    }

    public static void withHeroControl(Hero source,Runnable effect){
        if(source==null||source!=Dungeon.hero){effect.run();return;}
        Boolean previous=ACTIVE_CONTROL.get();
        ACTIVE_CONTROL.set(true);
        try {effect.run();} finally{if(previous==null)ACTIVE_CONTROL.remove();else ACTIVE_CONTROL.set(previous);}
    }

    public static boolean isHardControl(Buff b){
        return b instanceof Paralysis || b instanceof Frost || b instanceof Charm || b instanceof Roots
                || b instanceof Vertigo || b instanceof Sleep || b instanceof MagicalSleep;
    }

    /** Called only on successful application, after attach/refresh commits. */
    public static void onControl(Char target,Buff buff){
        Hero hero=Dungeon.hero;
        if(hero==null||!hero.isAlive()||target==hero||target==null||target.alignment!=Char.Alignment.ENEMY
                ||!target.isAlive()||!isHardControl(buff)||target.buff(buff.getClass())!=buff||target.sprite==null)return;
        CaptiveHand hand=equipped(hero);
        if(hand==null||hand.cursed||hero.buff(MagicImmune.class)!=null)return;
        Actor a=Actor.currentActor();
        if(!Boolean.TRUE.equals(ACTIVE_CONTROL.get())&&a!=hero&&target.lastHitAttacker!=hero)return;
        float now=Statistics.duration+Actor.now();
        if(!hand.storm.begin(now))return;
        try{
            boolean boss=Char.hasProp(target,Char.Property.BOSS)||Char.hasProp(target,Char.Property.MINIBOSS);
            if(target.sprite.parent!=null&&target.sprite.visible){
                com.watabou.utils.PointF p=target.sprite.center();
                ArrayList<Lightning.Arc> a1=new ArrayList<>();
                a1.add(new Lightning.Arc(new com.watabou.utils.PointF(p.x-6,p.y-24),p));
                target.sprite.parent.addToFront(new Lightning(a1,null));
            }
            Char previous=target.lastHitAttacker;target.lastHitAttacker=hero;
            try{target.damage(CaptureWindow.boltDamage(target.HT,hand.buffedLvl(),boss),new Bolt());}
            finally{target.lastHitAttacker=previous;}
        }finally{hand.storm.end();}
    }

    @Override public String info() {
        String info = super.info();
        if (cooldown > 0) info += "\n\n" + Messages.get(this, "charging", cooldown);
        int left = (int) Math.ceil(storm.remaining(Statistics.duration + Actor.now()));
        if (left > 0) info += "\n\n" + Messages.get(this, "bolt_cooldown", left);
        return info;
    }

    @Override public String status(){
        if (cooldown > 0) return chargePercent() + "%";
        float remaining=storm.remaining(Statistics.duration+Actor.now());
        return remaining>0f ? Integer.toString((int)Math.ceil(remaining)):null;
    }

    @Override public void storeInBundle(Bundle b) {
        super.storeInBundle(b); // Artifact persists partialCharge.
        b.put(REACH_COOLDOWN, cooldown);
        Bundle c = new Bundle();
        storm.store(c);
        b.put("capture_window", c);
    }

    @Override public void restoreFromBundle(Bundle b) {
        super.restoreFromBundle(b);
        // Saves from before Reach required a charge start ready.
        cooldown = b.contains(REACH_COOLDOWN) ? Math.max(0, Math.min(REACH_COST, b.getInt(REACH_COOLDOWN))) : 0;
        if (cooldown == 0 || !(partialCharge >= 0 && partialCharge < 1)) partialCharge = 0;
        if (b.contains("capture_window")) storm.restore(b.getBundle("capture_window"));
        selecting = false;
    }
}
