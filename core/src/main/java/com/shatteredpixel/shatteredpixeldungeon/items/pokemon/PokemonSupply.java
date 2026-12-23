package com.shatteredpixel.shatteredpixeldungeon.items.pokemon;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Pokeball;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import java.util.ArrayList;

/** Trainer-mode consumables with approved shop stock and prices. */
public abstract class PokemonSupply extends Item {
    private static final String USE = "POKEMON_USE";
    { stackable = true; defaultAction = USE; }
    @Override public boolean isIdentified() { return true; }
    @Override public boolean isUpgradable() { return false; }
    @Override public int value() { return (this instanceof NursingKit ? 40 : this instanceof RelayBerry ? 20 : 10) * quantity; }
    @Override public ArrayList<String> actions(Hero hero) {
        ArrayList<String> actions = super.actions(hero);
        if (PokemonMode.active) actions.add(USE);
        return actions;
    }
    @Override public String actionName(String action, Hero hero) {
        return USE.equals(action) ? "使用" : super.actionName(action, hero);
    }
    @Override public void execute(Hero hero, String action) {
        super.execute(hero, action);
        if (!USE.equals(action) || !valid(hero)) return;
        if (this instanceof CalmingBait) { doThrow(hero); return; }
        if (this instanceof NursingKit) { selectPatient(hero); return; }
        TamedMob pet = PokemonMode.activePet();
        if (pet == null || pet.data == null) { GLog.w("需要先放出一只宠物。"); return; }
        String key = this instanceof GentlePowder ? "gentle_powder" : "relay_berry";
        if (pet.data.equipmentState.getBoolean(key)) { GLog.w("这只宠物已经获得该效果。"); return; }
        if (consume(hero)) { pet.data.equipmentState.put(key, true); pet.showPetTag(name()); hero.spendAndNext(1); }
    }
    protected boolean valid(Hero hero) {
        return PokemonMode.active && hero != null && hero == Dungeon.hero && hero.ready
                && hero.belongings.backpack.contains(this);
    }
    protected boolean consume(Hero hero) { return detach(hero.belongings.backpack) != null; }
    private void selectPatient(final Hero hero) {
        if (hero.visibleEnemies() > 0) { GLog.w("附近有敌人，无法开始护理。"); return; }
        final ArrayList<PokemonMode.PetData> candidates = new ArrayList<>();
        for (PokemonMode.PetData data : PokemonMode.party())
            if (!PokemonMode.isActivePet(data) && data.effectiveHp() < data.effectiveHpMax()) candidates.add(data);
        for (Pokeball ball : PokemonMode.storedBalls())
            if (ball.storedPet != null && ball.storedPet.effectiveHp() < ball.storedPet.effectiveHpMax()) candidates.add(ball.storedPet);
        if (candidates.isEmpty()) { GLog.w("没有需要护理的未出战宠物。"); return; }
        String[] options = new String[candidates.size()];
        for (int i = 0; i < options.length; i++) options[i] = candidates.get(i).name + " " + candidates.get(i).effectiveHp() + "/" + candidates.get(i).effectiveHpMax();
        GameScene.show(new WndOptions(name(), desc(), options) {
            @Override protected void onSelect(int index) {
                if (!valid(hero) || index < 0 || index >= candidates.size() || hero.visibleEnemies() > 0) return;
                PokemonMode.PetData patient = candidates.get(index);
                if (PokemonMode.isActivePet(patient) || patient.effectiveHp() >= patient.effectiveHpMax() || hero.buff(Nursing.class) != null) return;
                if (!consume(hero)) return;
                Nursing nursing = Buff.affect(hero, Nursing.class);
                nursing.petUid = patient.ensureUid();
                nursing.cell = hero.pos;
                nursing.initialHp = hero.HP;
                nursing.turns = patient.down ? 5 : 3;
                nursing.amount = Math.max(1, Math.round(patient.hpMax * 0.25f));
                hero.spendAndNext(nursing.turns);
            }
        });
    }
    @Override protected void onThrow(int cell) {
        if (!(this instanceof CalmingBait) || !PokemonMode.active) { super.onThrow(cell); return; }
        if (!Lure.applyAt(cell)) {
            GLog.w("这里没有可引诱的普通生物，香饵已收回。");
            if (!collect()) Dungeon.level.drop(this, Dungeon.hero.pos);
        }
    }
    public static class Nursing extends Buff {
        private int petUid, cell, initialHp, turns, amount;
        { type = buffType.POSITIVE; }
        @Override public boolean act() {
            if (!PokemonMode.active || target != Dungeon.hero || target.pos != cell || target.HP < initialHp
                    || Dungeon.hero.visibleEnemies() > 0) { GLog.w("护理被打断。"); detach(); return true; }
            if (--turns <= 0) {
                PokemonMode.PetData patient = null;
                for (PokemonMode.PetData d : PokemonMode.party()) if (d.uid == petUid) patient = d;
                for (Pokeball b : PokemonMode.storedBalls()) if (b.storedPet != null && b.storedPet.uid == petUid) patient = b.storedPet;
                if (patient != null && !PokemonMode.isActivePet(patient)) {
                    patient.hp = Math.min(patient.hpMax, patient.hp + amount);
                    if (patient.hp > 0) patient.down = false;
                    GLog.p(patient.name + " 的护理完成。");
                }
                detach();
            } else spend(TICK);
            return true;
        }
        @Override public String name() { return "野营护理"; }
        @Override public String desc() { return "正在护理球内宠物；移动、受伤或发现敌人会中断。"; }
        @Override public void storeInBundle(com.watabou.utils.Bundle b) {
            super.storeInBundle(b); b.put("pet", petUid); b.put("cell", cell); b.put("hp", initialHp); b.put("turns", turns); b.put("amount", amount);
        }
        @Override public void restoreFromBundle(com.watabou.utils.Bundle b) {
            super.restoreFromBundle(b); petUid=b.getInt("pet"); cell=b.getInt("cell"); initialHp=b.getInt("hp"); turns=b.getInt("turns"); amount=b.getInt("amount");
        }
    }
}
