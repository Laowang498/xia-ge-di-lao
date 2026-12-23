package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public final class ChessFields {
    private static int fog;
    private static final int[] fire=new int[2];
    private static final int[] fireTurns=new int[2];

    static void start(){
        fog=fire[0]=fire[1]=fireTurns[0]=fireTurns[1]=0;
        for(Mob m:Dungeon.level.mobs.toArray(new Mob[0])){
            if(active(m) && m.chessUnit.kind==ChessUnit.KIND_ACIDIC && m.chessUnit.star>=3)
                fog|=1<<m.chessUnit.side;
        }
    }
    static void store(Bundle b){
        b.put("chess_fog",fog);
        b.put("chess_red_fire",fire[0]);
        b.put("chess_blue_fire",fire[1]);
        b.put("chess_fire_turns",fireTurns);
    }
    static void restore(Bundle b){
        fog=b.getInt("chess_fog");
        fire[0]=b.getInt("chess_red_fire");
        fire[1]=b.getInt("chess_blue_fire");
        if(b.contains("chess_fire_turns")){
            int[] t=b.getIntArray("chess_fire_turns");
            if(t!=null && t.length>=2){ fireTurns[0]=t[0]; fireTurns[1]=t[1]; }
        }
    }
    private static boolean active(Mob m){
        return m.chessUnit!=null && m.isAlive() && !m.chessShopDisplay && ChessEventLevel.isCombatCell(m.pos);
    }
    public static boolean applies(Mob m){
        return DungeonChessEventController.standalone() && m.chessUnit!=null && m.dueling;
    }
    public static int armor(Mob victim,int value){
        if(!applies(victim) || victim.buff(Ooze.class)==null) return value;
        int star=0;
        for(Mob m:Dungeon.level.mobs.toArray(new Mob[0]))
            if(active(m) && m.chessUnit.side!=victim.chessUnit.side && m.chessUnit.kind==ChessUnit.KIND_ACIDIC)
                star=Math.max(star,m.chessUnit.star);
        return star==0?value:Math.round(value*(.95f-.1f*star));
    }
    private static void mud(Char target,int side,int duration){
        Ooze o=Buff.affect(target,Ooze.class);
        if(o!=null){o.chessSourceSide=side; o.chessRefresh(duration);}
    }
    public static void acid(Mob source,Char victim){
        ChessUnit u=source.chessUnit;
        Ooze old=victim.buff(Ooze.class);
        if(old!=null) old.settleTurns(u.star==3?8:u.star==2?5:3);
        if(victim.isAlive() && Random.Int(100)<(u.star==3?100:u.star==2?40:25))
            mud(victim,u.side,(u.star==3?30:u.star==2?8:5)+Math.max(0,u.kit.stats(u,source,false).magic)/5);
    }
    public static void ignite(Mob m){
        ignite(m, 2);
    }
    public static void ignite(Mob m, int turns){
        int side=m.chessUnit.side;
        int dmg=m.chessUnit.kit.amplifySpell(m,6);
        fire[side]=Math.max(fire[side], dmg);
        fireTurns[side]=Math.max(fireTurns[side], Math.max(0, turns - 1));
        pulse(side,true,dmg);
    }
    static void tick(){
        for(int side=0;side<2;side++){
            if((fog&(1<<side))!=0) pulse(side,false,2);
            if(fireTurns[side]>0 && fire[side]>0){
                fireTurns[side]--;
                pulse(side,true,fire[side]);
                if(fireTurns[side]<=0) fire[side]=0;
            }
        }
    }
    private static boolean zone(int cell,int side){
        int x=cell%Dungeon.level.width();
        return side==ChessUnit.SIDE_RED ? x>ChessEventLevel.WATER_COL : x<ChessEventLevel.WATER_COL;
    }
    private static void pulse(int side,boolean flames,int damage){
        for(int i=0;i<ChessEventLevel.BOARD_ROWS;i++) for(int j=0;j<ChessEventLevel.BOARD_COLS;j++){
            int cell=ChessEventLevel.boardCell(j,i);
            if(flames || zone(cell,side)) CellEmitter.center(cell).burst(flames?FlameParticle.FACTORY:Speck.factory(Speck.TOXIC),flames?3:1);
        }
        for(Mob m:Dungeon.level.mobs.toArray(new Mob[0])){
            if(!active(m) || m.chessUnit.side==side || !flames && !zone(m.pos,side)) continue;
            if(flames){
                m.damage(damage,Burning.class);
                if(m.isAlive() && !m.isImmune(Burning.class)){
                    Burning burn=Buff.affect(m,Burning.class);
                    if(burn!=null) burn.reignite(m,4);
                }
            }else{
                m.damage(damage,Poison.class);
                if(m.isAlive()) mud(m,side,2);
            }
        }
    }
}
