package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.*;
import com.watabou.utils.Bundle;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.HashMap;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;

/** Excludes item-owned active abilities, while retaining ordinary duelist weapon abilities. */
public final class PokemonWeaponPolicy {
    private static final HashMap<Class<?>, Boolean> excluded = new HashMap<>();
    private static Hero sanitizedHero;
    private PokemonWeaponPolicy() {}

    public static boolean blocked(Class<?> type) {
        if (!PokemonMode.active || !KindOfWeapon.class.isAssignableFrom(type)) return false;
        Boolean cached = excluded.get(type);
        if (cached != null) return cached;
        boolean result = false;
        for (Class<?> cls = type; cls != null && cls != KindOfWeapon.class; cls = cls.getSuperclass()) {
            if (cls == MeleeWeapon.class || cls == Weapon.class || cls == KindOfWeapon.class) continue;
            for (Field field : cls.getDeclaredFields()) {
                if (field.getName().startsWith("AC_") && field.getType() == String.class
                        && Modifier.isStatic(field.getModifiers())) {
                    // Crafting/upgrade operations are not combat abilities.
                    String name = field.getName();
                    if (!name.equals("AC_IMBUE") && !name.equals("AC_GILD")
                            && !name.equals("AC_ABSORB") && !name.equals("AC_EVOLVE")
                            && !name.equals("AC_REPAIR")) result = true;
                }
            }
        }
        excluded.put(type, result);
        return result;
    }

    public static Item filter(Item item) {
        if (item == null || !blocked(item.getClass())) return item;
        int tier = item instanceof MeleeWeapon ? ((MeleeWeapon)item).tier : 1;
        MeleeWeapon replacement;
        switch (tier) {
            case 2: replacement = new Shortsword(); break;
            case 3: replacement = new Sword(); break;
            case 4: replacement = new Longsword(); break;
            case 5: replacement = new Greatsword(); break;
            default: replacement = new Dagger(); break;
        }
        int image = replacement.image;
        Bundle state = new Bundle();
        item.storeInBundle(state);
        replacement.restoreFromBundle(state);
        replacement.image = image;
        return replacement;
    }

    public static void reset() { sanitizedHero = null; }
    public static void sanitizeLoadout() {
        Hero hero = Dungeon.hero;
        if (!PokemonMode.active || hero == null || hero == sanitizedHero) return;
        sanitizedHero = hero;
        sanitizeBag(hero.belongings.backpack);
        hero.belongings.weapon = (KindOfWeapon)replaceOwned(hero.belongings.weapon, hero);
        hero.belongings.secondWep = (KindOfWeapon)replaceOwned(hero.belongings.secondWep, hero);
        hero.updateHT(false);
    }
    private static void sanitizeBag(Bag bag) {
        for (int i=0;i<bag.items.size();i++) {
            Item item = bag.items.get(i);
            if (item instanceof Bag) sanitizeBag((Bag)item);
            else bag.items.set(i, replaceOwned(item, Dungeon.hero));
        }
    }
    private static Item replaceOwned(Item item, Hero hero) {
        Item replacement=filter(item);
        if (replacement != item) {
            item.onDetach();
            int slot=Dungeon.quickslot.getSlot(item);
            if (slot >= 0) Dungeon.quickslot.setSlot(slot,replacement);
            com.shatteredpixel.shatteredpixeldungeon.utils.GLog.i("模式装备调整：" + item.name() + " 已换为同阶普通武器，保留强化与词条。");
        }
        return replacement;
    }
}
