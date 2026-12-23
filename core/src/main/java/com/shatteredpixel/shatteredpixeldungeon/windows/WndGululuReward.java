package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.PetGululu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.GululuNpc;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeUnlocks;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PlateArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ScaleArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

import java.util.List;

/**
 * 咕璐璐任务奖励窗口（黑匠式三选一）。
 *
 * 1. 我跟你走：咕璐璐成为宠物；
 * 2. 锻造：选择一件可升级物品，立刻 +1；
 * 3. 局外解锁一个未解锁的家园药水/卷轴；若已全部解锁，改为 4~5 阶随机护甲（+1、已鉴定、词条挑战可能带词条）。
 * 领取后写入 deathCaveGululuRewardClaimed，宠物另有 PetGranted 防重复。
 */
public class WndGululuReward extends Window {

    private static final int WIDTH = 156;
    private static final int GAP = 3;

    public WndGululuReward(GululuNpc gululu) {
        super();

        IconTitle title = new IconTitle();
        title.icon(gululu.sprite());
        title.label("咕璐璐");
        title.setRect(0, 0, WIDTH, 0);
        add(title);

        RenderedTextBlock message = PixelScene.renderTextBlock(
                "咕璐璐！咕咕！（它把珍藏的东西推到你面前，只能挑一个。）", 6);
        message.maxWidth(WIDTH);
        message.setPos(0, title.bottom() + GAP);
        add(message);

        float y = message.bottom() + 2 * GAP;

        RedButton pet = new RedButton("我跟你走（咕璐璐成为宠物）", 6) {
            @Override
            protected void onClick() {
                if (grantPet()) {
                    hide();
                }
            }
        };
        pet.setRect(0, y, WIDTH, 20);
        add(pet);
        y = pet.bottom() + GAP;

        RedButton forge = new RedButton("锻造（升级一件可升级物品）", 6) {
            @Override
            protected void onClick() {
                GameScene.selectItem(new ForgeSelector());
            }
        };
        forge.setRect(0, y, WIDTH, 20);
        add(forge);
        y = forge.bottom() + GAP;

        boolean hasUnlock = HomeUnlocks.lockedCount() > 0;
        RedButton unlock = new RedButton(
                hasUnlock ? "解锁一个药水/卷轴（局外）" : "获得 4~5 阶护甲（+1）", 6) {
            @Override
            protected void onClick() {
                if (grantUnlockOrArmor()) {
                    hide();
                }
            }
        };
        unlock.setRect(0, y, WIDTH, 20);
        add(unlock);
        y = unlock.bottom() + GAP;

        RedButton later = new RedButton("稍后再说", 6) {
            @Override
            protected void onClick() {
                hide();
            }
        };
        later.setRect(0, y, WIDTH, 18);
        add(later);
        y = later.bottom();

        resize(WIDTH, (int) (y + 2));
    }

    @Override
    public void onBackPressed() {
        //未领取前可以退出对话，下次再找咕璐璐仍然能领
        hide();
    }

    private void claim() {
        Dungeon.deathCaveGululuRewardClaimed = true;
    }

    /** 1. 发放宠物；成功返回 true。已有宠物时只补写标记，不再生成第二只。 */
    private boolean grantPet() {
        if (Dungeon.level == null || Dungeon.hero == null) return false;
        if (Dungeon.deathCaveGululuRewardClaimed) return true;

        if (Dungeon.deathCaveGululuPetGranted || PetGululu.existsAnywhere()) {
            Dungeon.deathCaveGululuPetGranted = true;
            claim();
            GLog.p("咕璐璐已经跟着你了。");
            return true;
        }

        int cell = freeCellNear(Dungeon.hero.pos);
        if (cell < 0) {
            GLog.w("周围没有空位，先让开一点再领取。");
            return false;
        }

        PetGululu pet = new PetGululu();
        pet.pos = cell;
        pet.release();
        GameScene.add(pet);

        Dungeon.deathCaveGululuPetGranted = true;
        claim();

        Sample.INSTANCE.play(Assets.Sounds.EVOKE);
        GLog.p("咕璐璐成为了你的宠物！");
        return true;
    }

    /** 3. 先尝试局外解锁药水/卷轴；全部解锁后改为发放 4~5 阶护甲。 */
    private boolean grantUnlockOrArmor() {
        if (Dungeon.level == null || Dungeon.hero == null) return false;

        List<Class<?>> unlockedNow = HomeUnlocks.unlockRandom(1);
        if (!unlockedNow.isEmpty()) {
            HomeData.saveNow();
            claim();
            GLog.p("解锁了 " + HomeUnlocks.namesOf(unlockedNow) + "（家园药水/卷轴）。");
            return true;
        }

        Item armor = Random.Int(2) == 0 ? new ScaleArmor() : new PlateArmor();
        armor.upgrade();
        armor.identify(false);
        AffixRoller.tryAffix(armor);

        claim();
        Sample.INSTANCE.play(Assets.Sounds.EVOKE);
        if (armor.doPickUp(Dungeon.hero)) {
            GLog.p("你获得了 " + armor.name() + "。");
        } else {
            Dungeon.level.drop(armor, Dungeon.hero.pos).sprite.drop();
        }
        return true;
    }

    /** 2. 选择一件可升级物品并立刻 +1；取消选择不消耗奖励。 */
    private class ForgeSelector extends WndBag.ItemSelector {

        @Override
        public String textPrompt() {
            return "选择一件可升级物品进行锻造";
        }

        @Override
        public Class<? extends Bag> preferredBag() {
            return Belongings.Backpack.class;
        }

        @Override
        public boolean itemSelectable(Item item) {
            return item.isUpgradable();
        }

        @Override
        public void onSelect(Item item) {
            if (item == null) return;
            item.upgrade();
            Item.updateQuickslot();
            Sample.INSTANCE.play(Assets.Sounds.EVOKE);
            GLog.p(item.name() + " 被锻造强化了。");
            claim();
            WndGululuReward.this.hide();
        }
    }

    /** 在目标格 2 格范围内找一个可站立的空格。 */
    private int freeCellNear(int pos) {
        if (Dungeon.level == null) return -1;
        int width = Dungeon.level.width();

        for (int radius = 1; radius <= 2; radius++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dx = -radius; dx <= radius; dx++) {
                    if (Math.max(Math.abs(dx), Math.abs(dy)) != radius) continue;

                    int x = pos % width + dx;
                    int y = pos / width + dy;
                    if (x < 0 || y < 0 || x >= width || y >= Dungeon.level.height()) continue;

                    int cell = x + y * width;
                    if (Dungeon.level.passable[cell]
                            && !Dungeon.level.solid[cell]
                            && Actor.findChar(cell) == null) {
                        return cell;
                    }
                }
            }
        }
        return -1;
    }
}
