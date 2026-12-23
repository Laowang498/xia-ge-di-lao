package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.NewbieFloorAdjust;
import com.shatteredpixel.shatteredpixeldungeon.TrialMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.doorweaver.DoorWeaverClock;
import com.shatteredpixel.shatteredpixeldungeon.actors.doorweaver.DoorWeaverClock.Form;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.CaptiveHand;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DoorWeaverSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;
import java.util.ArrayList;

public final class DoorWeaver extends Mob {
    private final DoorWeaverClock clock = new DoorWeaverClock();
    private int left, top, right, bottom;
    private int returnCell = -1;
    private boolean hasRoom, high, actionStarted, dropped, retired; private int waitMelee; private com.watabou.noosa.ColorBlock veil;

    {
        spriteClass = DoorWeaverSprite.class;
        HP = HT = DoorWeaverClock.CLOSED_HP;
        defenseSkill = 0;
        EXP = 15;
        state = PASSIVE;
        properties.add(Property.MINIBOSS);
        properties.add(Property.LARGE);
        high = Dungeon.depth == 19 || (TrialMode.active && Dungeon.depth == 11);
    }

    public void setVaultBounds(int l, int t, int r, int b) {
        left = l; top = t; right = r; bottom = b; hasRoom = r - l >= 3 && b - t >= 3;
    }

    public Form form() { return clock.form(); }
    public boolean roomSealed() { return !retired && clock.sealed() && isAlive() && inside(Dungeon.level,pos); }
    public boolean highTier() { return high; }

    public boolean inside(Level level, int cell) {
        if (!hasRoom || level == null || cell < 0 || cell >= level.length()) return false;
        int x = cell % level.width(), y = cell / level.width();
        return x > left && x < right && y > top && y < bottom;
    }

    private boolean deadly() { return !NewbieFloorAdjust.miniBossBaseline() && Dungeon.isChallenged(Challenges.STRONGER_BOSSES); }
    private boolean affix() { return !NewbieFloorAdjust.miniBossBaseline() && Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE); }
    private boolean hard() { return !NewbieFloorAdjust.miniBossBaseline() && BossAffixFuncs.harderAffixChallenge(); }

    @Override public int attackSkill(Char target) { return DoorWeaverClock.accuracy(high); }
    @Override public int damageRoll() { int[] r=displayDamageRange(); return Random.NormalIntRange(r[0],r[1]); }
    @Override public int[] displayDamageRange() {
        return new int[]{DoorWeaverClock.attack(high,false,deadly(),affix(),clock.growth()),
                        DoorWeaverClock.attack(high,true,deadly(),affix(),clock.growth())};
    }
    @Override public boolean isImmune(Class effect) { return vaultMinibossControlImmune(effect) || super.isImmune(effect); }

    @Override public boolean isBossMob() { return true; }
    @Override public boolean reset() { return isAlive(); }

    @Override
    public void damage(int amount,Object src) {
        if (amount <= 0) return;
        if (!clock.awake()) {super.damage(amount,src);return;}
        if (!trueDamageFloat && src != null) {
            if (src instanceof DoorBolt || BossAffixFuncs.isMagicDamageSrc(src)) amount = Math.round(amount * .70f);
            else if (src instanceof Char || src instanceof HungerStrike) amount = Math.round(amount * .75f);
        }
        super.damage(amount,src);
    }

    @Override
    protected void spend(float time) {
        if (time > 0) actionStarted = false;
        super.spend(time);
    }

    private boolean hostile(Char target) {
        return target != null && target != this && target.isAlive() && target.alignment == Alignment.ALLY
                && !target.isUntargetable() && inside(Dungeon.level,target.pos);
    }

    private Char findThreat() {
        if (Dungeon.hero != null && hostile(Dungeon.hero)
                && (Dungeon.hero.invisible <= 0 || Dungeon.level.adjacent(pos,Dungeon.hero.pos))) return Dungeon.hero;
        Char nearest=null; int distance=Integer.MAX_VALUE;
        for (Char candidate : Actor.chars()) {
            if (!hostile(candidate) || (candidate.invisible > 0 && !Dungeon.level.adjacent(pos,candidate.pos))) continue;
            int d = Dungeon.level.distance(pos,candidate.pos);
            if (d < distance) { nearest=candidate; distance=d; }
        }
        return nearest;
    }

    @Override
    protected boolean act() {
        Level level = Dungeon.level;
        if (level == null || !inside(level,pos)) { if(clock.sealed())retired=true; spend(TICK); return true; }
        if (roomSealed()) ensureVeil(level);
        if (actionStarted) {
            if (++waitMelee<120 && sprite instanceof DoorWeaverSprite && ((DoorWeaverSprite)sprite).meleePlaying()) return false;
            spend(TICK);return true;
        }
        waitMelee=0;
        if (paralysed > 0) { spend(TICK); return true; }
        actionStarted = true;
        if (fieldOfView == null || fieldOfView.length != level.length()) fieldOfView=new boolean[level.length()];
        level.updateFieldOfView(this,fieldOfView);
        Char threat = findThreat();
        enemy = threat;
        final int event = clock.tick(threat != null,hard(),false);
        if ((event & DoorWeaverClock.WARN) != 0) notice("notice");
        if ((event & DoorWeaverClock.SEAL) != 0) {
            if (Dungeon.hero != null && inside(level,Dungeon.hero.pos)) returnCell = Dungeon.hero.pos;
            notice("seal"); ensureVeil(level);
            shade(level);
        }
        if ((event & DoorWeaverClock.AWAKEN) != 0) {
            HT=DoorWeaverClock.maxHealth(high,deadly(),affix());
            // Mob.onAdd has already persisted the original vault newbie multiplier.
            // Awakening replaces HT, so it must carry that one existing adjustment forward.
            if (newbieDmgMul < 1f) HT=Math.max(1,Math.round(HT*newbieDmgMul));
            HP=HT; state=HUNTING;
            notice("open");
        }
        if (!clock.awake()) { spend(TICK); return true; }
        if ((event & DoorWeaverClock.BOLTS) != 0 && hostile(threat)) bolts(threat);
        if ((event & DoorWeaverClock.GHOSTS) != 0) spawnGhosts();
        if ((event & DoorWeaverClock.FORM) != 0) enterForm(threat);
        if (sprite instanceof DoorWeaverSprite) ((DoorWeaverSprite)sprite).pose(form());
        if ((event & DoorWeaverClock.GROW) != 0) { notice("grow"); spend(TICK); return true; }
        if (hostile(threat)) {
            if (level.adjacent(pos,threat.pos)) {
                if (sprite == null || threat.sprite == null) { attack(threat); spend(attackDelay()); return true; }
                return doAttack(threat);
            }
            if (getCloser(threat.pos)) { spend(1f/speed()); return true; }
        }
        spend(TICK);
        return true;
    }

    @Override
    protected boolean getCloser(int dst) {
        // Stay in the room, including when a target teleports out between choice and movement.
        if (!inside(Dungeon.level,dst)) return false;
        return super.getCloser(dst);
    }

    @Override
    public void move(int cell,boolean travelling) {
        if (inside(Dungeon.level,cell)) super.move(cell,travelling);
    }

    private void enterForm(Char threat) {
        if (form() == Form.HUNGER) {
            if (threat instanceof Hero) Buff.affect(threat,Hunger.class).forceStarvation();
            else if (hostile(threat)) threat.damageFromPhysicalAttack(vaultSkillDamage(Math.round(threat.HP*0.25f)),new HungerStrike());
        } else if (form() == Form.GRASP) {
            for (Char ch:Actor.chars()) if (gripped(ch)) Buff.prolong(ch,Weakness.class,4f);
        } else if (form() == Form.GAZE && hostile(threat)) {
            ArrayList<Buff> positives=new ArrayList<>();
            for (Buff b:threat.buffs()) if (b.type == Buff.buffType.POSITIVE && b.icon()!=com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.NONE) positives.add(b);
            if (!positives.isEmpty()) {
                positives.sort((a,b)->a.getClass().getName().compareTo(b.getClass().getName()));
                positives.get(Random.Int(positives.size())).detach();
            }
        }
        notice(form().name().toLowerCase(java.util.Locale.ROOT));
        if (sprite instanceof DoorWeaverSprite) ((DoorWeaverSprite)sprite).open(form());
    }

    public static final class DoorBolt {}
    public static final class HungerStrike {}

    private int vaultSkillDamage(int amount) {
        return Math.round(NewbieFloorAdjust.adjustDamage(this,amount));
    }

    private void bolts(Char target) {
        final Level level=Dungeon.level;
        if (sprite != null && sprite.parent != null && (sprite.visible || target.sprite!=null&&target.sprite.visible)) {
            PointF p=sprite.center(), dest=DungeonTilemap.tileCenterToWorld(target.pos);
            for(int side:new int[]{-1,1}) {
                MagicMissile bolt=new MagicMissile(); sprite.parent.add(bolt);
                bolt.reset(MagicMissile.SHADOW,new PointF(p.x+side*7,p.y-4),dest,null);
            }
        }
        for(int i=0;i<2&&target.isAlive()&&Dungeon.level==level;i++) {
            Char prev=target.lastHitAttacker;
            target.lastHitAttacker=this;
            try {target.damage(vaultSkillDamage(Random.NormalIntRange(DoorWeaverClock.missile(high,false),DoorWeaverClock.missile(high,true))),new DoorBolt());}
            finally {target.lastHitAttacker=prev;}
        }
    }

    private void spawnGhosts() {
        Level level=Dungeon.level; ArrayList<Integer> cells=new ArrayList<>();
        for(int y=top+1;y<bottom;y++) for(int x=left+1;x<right;x++) {
            int cell=x+y*level.width();
            if (inside(level,cell)&&level.passable[cell]&&!level.solid[cell]&&!level.pit[cell]&&Actor.findChar(cell)==null)
                cells.add(cell);
        }
        for(int i=0;i<3&&!cells.isEmpty();i++) Wraith.spawnAt(cells.remove(Random.Int(cells.size())));
    }

    private void ensureVeil(Level level) {
        if (veil!=null || sprite==null || sprite.parent==null) return;
        veil=new com.watabou.noosa.ColorBlock((right-left-1)*16,(bottom-top-1)*16,0x4520395C){
            @Override public void update(){if(Dungeon.level!=level||!level.mobs.contains(DoorWeaver.this)||!roomSealed()){killAndErase();veil=null;}}
        };
        veil.x=(left+1)*16;veil.y=(top+1)*16;
        GameScene.floorEffect(veil);
    }
    @Override public void onAttackComplete(){
        if(!actionStarted)return;
        if(!hostile(enemy)||!Dungeon.level.adjacent(pos,enemy.pos)){spend(TICK);next();return;}
        super.onAttackComplete();
    }
    private void shade(Level level) {
        if (sprite == null) return;
        for (int y=top+1;y<bottom;y++) for (int x=left+1;x<right;x++) {
            int cell=x+y*level.width();
            if (inside(level,cell)&&level.heroFOV[cell]&&level.passable[cell]&&(x+y)%3==0)
                com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter.get(cell)
                    .burst(com.shatteredpixel.shatteredpixeldungeon.effects.Speck.factory(
                        com.shatteredpixel.shatteredpixeldungeon.effects.Speck.SMOKE),2);
        }
    }

    private void notice(String key) {
        if (sprite != null && sprite.visible) GLog.w(Messages.get(this,key));
    }

    private boolean gripped(Char ch) {
        return form()==Form.GRASP && roomSealed() && hostile(ch)
                && Dungeon.level.distance(pos,ch.pos)<=5;
    }

    public static DoorWeaver sealedAt(Char hero) {
        if (hero == null || hero != Dungeon.hero || Dungeon.level==null) return null;
        for (Mob mob:Dungeon.level.mobs.toArray(new Mob[0])) if (mob instanceof DoorWeaver) {
            DoorWeaver b=(DoorWeaver)mob;
            if (b.roomSealed()&&(b.returnCell>=0||b.inside(Dungeon.level,hero.pos))) return b;
        }
        return null;
    }

    public static boolean blocksStep(Char hero,int next) {
        DoorWeaver b=sealedAt(hero);
        return b!=null && b.inside(Dungeon.level,hero.pos) && !b.inside(Dungeon.level,next);
    }

    /** Fallback for forced moves that assign coordinates before entering Level.occupyCell. */
    public static boolean recoverForcedExit(Char hero) {
        DoorWeaver b=sealedAt(hero);
        if (b==null) return false;
        Level level=Dungeon.level;
        if (b.inside(level,hero.pos)) { b.returnCell=hero.pos; return false; }
        int cell=b.returnCell;
        if (!b.inside(level,cell)||!level.passable[cell]||Actor.findBlockingChar(cell)!=null) {
            cell=-1;
            for(int y=b.top+1;y<b.bottom&&cell==-1;y++) for(int x=b.left+1;x<b.right;x++){
                int c=x+y*level.width();
                if(b.inside(level,c)&&level.passable[c]&&!level.solid[c]&&!level.pit[c]&&Actor.findBlockingChar(c)==null){
                    cell=c; break;
                }
            }
        }
        if (cell==-1) { b.retired=true; return false; } // never hold input without a safe fallback
        hero.pos=cell;
        if (hero.sprite!=null) { hero.sprite.interruptMotion(); hero.sprite.place(cell); }
        b.returnCell=cell;
        Dungeon.observe();
        return true;
    }

    public static boolean blocksBenefit(Hero hero) {DoorWeaver b=sealedAt(hero);return b!=null&&b.form()==Form.GAZE;}
    public static int hungerBonus(Char hero) {DoorWeaver b=sealedAt(hero);return b!=null&&b.form()==Form.HUNGER?1:0;}
    public static float moveCap(Char ch,float speed) {
        if (Dungeon.level==null||ch.alignment!=Alignment.ALLY||speed<=1f) return speed;
        for (Mob m:Dungeon.level.mobs.toArray(new Mob[0])) if(m instanceof DoorWeaver&&((DoorWeaver)m).gripped(ch)) return 1f;
        return speed;
    }

    public static float attackCap(Char ch,float delay) {
        if (Dungeon.level==null||ch.alignment!=Alignment.ALLY||delay>=1f) return delay;
        for (Mob m:Dungeon.level.mobs.toArray(new Mob[0])) if(m instanceof DoorWeaver&&((DoorWeaver)m).gripped(ch)) return 1f;
        return delay;
    }

    @Override public void die(Object cause){if(!retired)rollToDropLoot();retired=true;super.die(cause);}
    @Override public void rollToDropLoot(){
        if (!dropped&&Dungeon.level!=null) {
            dropped=true;
            HeapDrop.drop(new CaptiveHand(),pos);
        }
    }

    private static class HeapDrop {
        static void drop(CaptiveHand hand,int cell) {
            com.shatteredpixel.shatteredpixeldungeon.items.Heap heap=Dungeon.level.drop(hand,cell);
            if(heap!=null&&heap.sprite!=null)heap.sprite.drop();
        }
    }

    @Override public void storeInBundle(Bundle b){
        super.storeInBundle(b);
        Bundle c=new Bundle();clock.store(c);b.put("door_clock",c);
        if(hasRoom)b.put("door_room",new int[]{left,top,right,bottom});
        b.put("door_return",returnCell);
        b.put("door_high",high);b.put("door_dropped",dropped);b.put("door_retired",retired);
    }
    @Override public void restoreFromBundle(Bundle b){
        super.restoreFromBundle(b);
        if(b.contains("door_clock"))clock.restore(b.getBundle("door_clock"));
        if(b.contains("door_room")){int[] r=b.getIntArray("door_room");if(r!=null&&r.length==4)setVaultBounds(r[0],r[1],r[2],r[3]);}
        returnCell=b.contains("door_return")?b.getInt("door_return"):-1;
        high=b.contains("door_high")?b.getBoolean("door_high"):high;dropped=b.getBoolean("door_dropped");retired=b.getBoolean("door_retired");
        actionStarted=false;
    }
}
