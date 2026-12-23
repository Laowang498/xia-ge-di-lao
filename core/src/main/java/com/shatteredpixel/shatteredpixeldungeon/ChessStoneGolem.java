package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.StoneColossusSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import java.util.Arrays;

/** Artifact-only summon. Never a shop unit, a hero pet, or a member of any spawn table. */
public final class ChessStoneGolem extends Mob implements Silence.SkillCaster {
    private static final int[] HP_BASE = {300, 600, 800}, ATK_LOW = {8, 15, 23}, ATK_HIGH = {15, 20, 28};
    private static final int[] ACCURACY = {40, 50, 70}, DEFENSE = {15, 25, 30};
    private static final int[] SMASH_LOW = {10, 30, 100}, SMASH_HIGH = {25, 45, 300};
    private static final int[] WIND_PHYSICAL = {30, 40, 60}, WIND_MAGIC = {50, 65, 80};
    private static final int[] EMPTY = new int[0];
    private int normals, wind, cooldown = 5;
    private int[] rocks = EMPTY;
    private transient ChessGearVfx.Marker smashMarker, windMarker;

    void showMarkers() {
        if (rocks.length > 0 && (smashMarker == null || !smashMarker.isAlive()))
            smashMarker = ChessGearVfx.smash(rocks);
        if (wind > 0 && (windMarker == null || !windMarker.isAlive()))
            windMarker = ChessGearVfx.wind(pos, wind);
    }

    private void closeMarkers() {
        if (smashMarker != null) smashMarker.close();
        if (windMarker != null) windMarker.close();
        smashMarker = windMarker = null;
    }
    int ownerId;

    public ChessStoneGolem() {
        spriteClass = StoneColossusSprite.class;
        chessSummon = chessNoAffix = chessAffixApplied = true;
        defenseSkill = 0;
        clearDuelRewards();
    }

    /** Use the game's Golem class for board metadata, but not the shop tank's additional DR. */
    private static final class SummonStats extends ChessUnit {
        SummonStats(int tier, int star, int side) {
            kind = 36;
            this.tier = tier;
            this.star = star;
            this.side = side;
        }
        @Override public int tankPhysicalDamageReductionPct() { return 0; }
        @Override public String name() { return Messages.get(ChessGear.class, "doll_golem_name"); }
    }

    void init(int id, ChessUnit owner, int tier, int star, int magic) {
        ownerId = id;
        SummonStats stats = new SummonStats(tier, star, ChessUnit.SIDE_RED);
        stats.owner = owner;
        int i = star-1;
        float mult = Math.max(0, 1f + magic/100f);
        stats.maxHp = stats.hp = Math.max(1, Math.round((HP_BASE[i] + tier * star * 100) * mult));
        stats.attackMin = Math.max(1, Math.round((ATK_LOW[i] + tier * star * 2) * mult));
        stats.attack = stats.attackMax = Math.max(1, Math.round((ATK_HIGH[i] + tier * star * 2) * mult));
        makeChessUnit(stats);
        spriteClass = StoneColossusSprite.class;
        dueling = true;
        state = HUNTING;
    }

    private int rank() {
        return chessUnit == null ? 0 : Math.min(2, Math.max(0, chessUnit.star-1));
    }

    @Override public String name() { return Messages.get(ChessGear.class, "doll_golem_name"); }
    @Override public String description() { return Messages.get(ChessGear.class, "doll_golem_desc"); }
    @Override public int attackSkill(Char target) { return ACCURACY[rank()]; }
    @Override public int defenseSkill(Char attacker) { return 0; }
    @Override public int damageRoll() {
        return chessUnit == null ? 0 : Random.NormalIntRange(chessUnit.attackMin, chessUnit.attackMax);
    }

    int reducedDamage(int amount, Object src) {
        if (amount <= 0 || src == null || trueDamageFloat) return amount;
        boolean magic = AntiMagic.RESISTS.contains(src.getClass());
        if (!magic && !Mob.isChessPhysicalDamage(src)) return amount;
        int i = rank();
        float factor = (100 - DEFENSE[i]) / 100f;
        if (wind > 0) factor *= (100 - (magic ? WIND_MAGIC[i] : WIND_PHYSICAL[i])) / 100f;
        return Math.round(amount * factor);
    }

    @Override public void damage(int amount, Object src) {
        super.damage(reducedDamage(amount, src), src);
    }

    @Override protected boolean doAttack(Char target) {
        if (isChessOpponent(target) && normals >= 3 && !Silence.isSilenced(this)) {
            int w = Dungeon.level.width();
            int step = Integer.signum(target.pos % w - pos % w) + w * Integer.signum(target.pos / w - pos / w);
            int[] front = new int[3];
            int n = 0;
            for (int c = pos + step; step != 0 && n < 3 && ChessEventLevel.isCombatCell(c); c += step) {
                if (Dungeon.level.solid[c]) break;
                front[n++] = c;
            }
            if (n > 0) {
                normals = 0;
                rocks = Arrays.copyOf(front, n);
                showMarkers();
                spend(TICK);
                return true;
            }
        }
        if (isChessOpponent(target)) normals = Math.min(3, normals + 1);
        return super.doAttack(target);
    }

    private void strike() {
        int[] cells = rocks;
        rocks = EMPTY;
        if (smashMarker != null) smashMarker.close();
        smashMarker = null;
        ChessGearVfx.strike(cells);
        int i = rank();
        for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (!ChessSuperGolemDoll.fighter(m) || !isChessOpponent(m) || m.isUntargetable()) continue;
            for (int cell : cells) if (m.pos == cell) {
                dealChessSkillDamage(m, Random.IntRange(SMASH_LOW[i], SMASH_HIGH[i]), this);
                break;
            }
        }
    }

    private void releaseWind() {
        if (windMarker != null) windMarker.close();
        windMarker = null;
        ChessGearVfx.collapse(pos);
        wind = 0;
        cooldown = 15;
        for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (!ChessSuperGolemDoll.fighter(m) || !isChessOpponent(m) || m.isUntargetable()
                    || ChessSuperGolemDoll.squareDistance(pos, m.pos) > 9) continue;
            GolemTaunt buff = Buff.prolong(m, GolemTaunt.class, 3f);
            if (buff != null && buff.target == m && m.buff(GolemTaunt.class) == buff) buff.golemId = id();
        }
    }

    /** Returns true only for the three actions consumed by charging. */
    boolean stepSkills() {
        if (cooldown > 0) cooldown--;
        if (Silence.isSilenced(this)) {
            interruptChargingSkill();
            return false;
        }
        if (rocks.length > 0) strike();
        if (wind == 3) {
            releaseWind();
        } else if (wind > 0 || (cooldown == 0 && paralysed == 0)) {
            wind++;
            if (windMarker != null) windMarker.close();
            windMarker = null;
            showMarkers();
            return true;
        }
        return false;
    }

    @Override protected boolean act() {
        if (isAlive() && dueling && DungeonChessEventController.standalone()
                && DungeonChessEventController.phase() == DungeonChessEventController.Phase.BATTLE
                && stepSkills()) {
            ChessKit.advanceSummon(this);
            spend(TICK);
            return true;
        }
        return super.act();
    }

    @Override protected void onRemove() {
        closeMarkers();
        super.onRemove();
    }

    @Override public void interruptChargingSkill() {
        closeMarkers();
        if (wind > 0) cooldown = 15;
        wind = 0;
        rocks = EMPTY;
    }

    @Override public void destroy() {
        interruptChargingSkill();
        super.destroy();
    }

    public static final class GolemTaunt extends FlavourBuff {
        { type = buffType.NEGATIVE; }
        int golemId;
        @Override public String name() { return Messages.get(ChessGear.class, "doll_taunt"); }
        @Override public String desc() { return Messages.get(ChessGear.class, "doll_taunt_desc"); }
        @Override public void storeInBundle(Bundle b) {
            super.storeInBundle(b);
            b.put("golem_id", golemId);
        }
        @Override public void restoreFromBundle(Bundle b) {
            super.restoreFromBundle(b);
            golemId = b.getInt("golem_id");
        }
    }

    @Override public void storeInBundle(Bundle b) {
        super.storeInBundle(b);
        b.put("stone_owner", ownerId);
        b.put("stone_count", normals);
        b.put("stone_wind", wind);
        b.put("stone_cd", cooldown);
        if (rocks.length != 0) b.put("stone_rocks", rocks);
    }

    @Override public void restoreFromBundle(Bundle b) {
        super.restoreFromBundle(b);
        ownerId = b.getInt("stone_owner");
        normals = Math.max(0, Math.min(3, b.getInt("stone_count")));
        wind = Math.max(0, Math.min(3, b.getInt("stone_wind")));
        cooldown = Math.max(0, Math.min(15, b.getInt("stone_cd")));
        rocks = b.contains("stone_rocks") ? b.getIntArray("stone_rocks") : EMPTY;
        if (rocks == null || rocks.length > 3) rocks = EMPTY;
        if (chessUnit != null) {
            ChessUnit saved = chessUnit;
            chessUnit = new SummonStats(saved.tier, saved.star, saved.side);
            chessUnit.attackMin = saved.attackMin;
            chessUnit.attack = chessUnit.attackMax = saved.attackMax;
            chessUnit.maxHp = saved.maxHp;
            chessUnit.hp = saved.hp;
        }
    }
}
