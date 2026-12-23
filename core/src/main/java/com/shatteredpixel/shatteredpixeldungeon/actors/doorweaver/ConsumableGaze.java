package com.shatteredpixel.shatteredpixeldungeon.actors.doorweaver;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import java.util.Set;

/** Explicit positive item classes; environmental/hostile or mixed side effects aren't inferred from names. */
public final class ConsumableGaze {
    private ConsumableGaze() {}
    private static final Set<String> POTIONS=Set.of("PotionOfBerserk","PotionOfExperience","PotionOfHaste",
        "PotionOfHealing","PotionOfSmallHealing","PotionOfInvisibility","PotionOfLevitation","PotionOfMindVision",
        "PotionOfPurity","PotionOfStrength","PotionOfTempStrength","PotionOfCleansing","PotionOfDivineInspiration",
        "PotionOfDragonsBreath","PotionOfEarthenArmor","PotionOfMagicalSight","PotionOfMastery","PotionOfShielding",
        "PotionOfStamina","ElixirOfAquaticRejuvenation","ElixirOfArcaneArmor","ElixirOfDragonsBlood","ElixirOfFeatherFall",
        "ElixirOfHoneyedHealing","ElixirOfIcyTouch","ElixirOfMight","ElixirOfToxicEssence","AdaptiveBrew","BarrierPotion",
        "DewBrew","FlameShieldBrew","PotionOfLurking","PotionOfTrenbolone","SoulPotion");
    private static final Set<String> SCROLLS=Set.of("ScrollOfIdentify","ScrollOfMagicMapping","ScrollOfMirrorImage",
        "ScrollOfRecharging","ScrollOfRemoveCurse","ScrollOfTeleportation","ScrollOfTransmutation","ScrollOfUpgrade",
        "ScrollOfAntiMagic","ScrollOfDivination","ScrollOfEnchantment","ScrollOfForesight","ScrollOfMetamorphosis",
        "ScrollOfMysticalEnergy","ScrollOfPassage","ScrollOfPrismaticImage","ScrollOfIncentive","ScrollOfLesserClone",
        "ScrollOfPerfectClone");
    public static boolean blocksPotion(Potion p){return p!=null&&POTIONS.contains(p.getClass().getSimpleName());}
    public static boolean blocksScroll(Scroll p){return p!=null&&SCROLLS.contains(p.getClass().getSimpleName());}
    public static void showBlankScroll(Hero hero){
        GLog.w(Messages.get(DoorWeaver.class,"silenced_item"));
        hero.spend(1f);hero.busy();
        if(hero.sprite instanceof HeroSprite)((HeroSprite)hero.sprite).read();else hero.next();
    }
}
