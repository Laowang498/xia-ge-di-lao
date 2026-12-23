package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Doom;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Waterskin;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.Key;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.*;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.mimic.MimicDisguise;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperBloodBag;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketSystem;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRing;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.CagedGululuRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.HighGrass;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GululuSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DirectableAlly;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep;
import com.watabou.noosa.tweeners.Tweener;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Iterator;

/** 咕璐璐：死亡洞窟囚禁房救出的机器人宠物。 */
public class PetGululu extends DirectableAlly {

    public static class LaserDamage {}
    static { AntiMagic.RESISTS.add(LaserDamage.class); }

    public static final int MAX_LEVEL = 15;
    public static final int REASSEMBLY_HEAL = 8;
    public static final int MODE_FOLLOW = 0;
    public static final int MODE_EXPLORE = 1;
    public static final int MODE_WEED = 2;

    public int petLevel = 1;
    private int petExp;
    private int bonusAttack;
    private int idleTurns;
    private int skillCooldown;
    private int mode = MODE_FOLLOW;
    private boolean captive;
    private boolean reassembling;
    private int exploreTarget = -1;
    private int weedTarget = -1;

    {
        spriteClass = GululuSprite.class;
        HP = HT = 50;
        defenseSkill = 15;
        EXP = 0;
        viewDistance = 6;
        alignment = Alignment.NEUTRAL;
    }

    public boolean isCaptive() { return captive; }
    public void setCaptive(boolean value) { captive = value; if (value) alignment = Alignment.NEUTRAL; }
    public boolean isReassembling() { refreshReassemblyPermission(); return reassembling; }
    public int commandMode() { return mode; }

    public void release() {
        captive = false;
        alignment = Alignment.ALLY;
        mode = MODE_FOLLOW;
        skillCooldown = 0;
        exploreTarget = -1;
        weedTarget = -1;
        followHero();
    }

    public void setCommandMode(int mode) {
        this.mode = mode;
        exploreTarget = -1;
        weedTarget = -1;
        if (mode == MODE_FOLLOW) followHero();
        else { clearDefensingPos(); enemy = null; state = WANDERING; }
    }

    @Override
    protected boolean act() {
        if (Dungeon.level == null) { spend(TICK); return true; }

        if (captive) {
            // 囚笼中的咕璐璐也驱散贴身黑雾，让玩家能看见它
            revealFog(2);
            if (Dungeon.hero != null && Dungeon.level instanceof RegularLevel) {
                Room room = ((RegularLevel) Dungeon.level).room(pos);
                if (room instanceof CagedGululuRoom && room.inside(Dungeon.level.cellToPoint(Dungeon.hero.pos))) {
                    ((CagedGululuRoom) room).onHeroEnter();
                }
            }
            spend(TICK); return true;
        }

        // 探索/除草分支不会进入 Mob.act，必须自行刷新视野；否则索敌、投弹与激光会一直用旧视野
        if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
            fieldOfView = new boolean[Dungeon.level.length()];
        }
        Dungeon.level.updateFieldOfView(this, fieldOfView);
        revealFog(viewDistance);
        // 宠物走出英雄视野后仍要能被看见，否则玩家会以为它没有驱散黑雾
        if (sprite != null) sprite.visibleOutOfFFOV = true;

        if (reassembling) {
            HP = Math.min(HT, HP + REASSEMBLY_HEAL);
            if (HP >= HT) { reassembling = false; if (sprite != null) sprite.alpha(1f); }
            spend(TICK);
            return true;
        }

        if (skillCooldown > 0) skillCooldown--;

        // 只有“存活且在视野内”的目标才算战斗状态，避免隔墙/脱战后继续远程投弹
        boolean inCombat = enemy != null && enemy.isAlive() && enemy.pos >= 0
                && enemy.pos < fieldOfView.length && fieldOfView[enemy.pos];
        if (inCombat && !Dungeon.level.adjacent(pos, enemy.pos) && useSkill()) return true;
        if (!inCombat) idleTurns++; else idleTurns = 0;
        if (!inCombat && idleTurns >= 1 && HP < HT) HP = Math.min(HT, HP + Math.max(1, Math.round(HT * 0.02f)));
        if (mode != MODE_FOLLOW && !inCombat) {
            // 视野内出现敌人时交回原版 AI，保证探索/除草模式下也会主动索敌
            if (visibleEnemyExists()) return super.act();
            if (clearBlockingSheep()) return true;
            collectVisibleItems(mode == MODE_WEED);
            return exploreStep(mode == MODE_WEED);
        }

        // 跟随模式下顺路清理挡路的魔法绵羊
        if (!inCombat && !visibleEnemyExists() && clearBlockingSheep()) return true;
        return super.act();
    }

    @Override public int damageRoll() { return Random.NormalIntRange(3, 8 + bonusAttack); }
    @Override public int attackSkill(Char target) { return 60; }
    @Override public int drRoll() { return Random.NormalIntRange(0, 4); }
    @Override public int magicResistRoll() { return Random.NormalIntRange(0, 4); }

    @Override protected boolean canAttack(Char target) {
        if (target == null || !target.isAlive()) return false;
        if (Dungeon.level.distance(pos, target.pos) > viewDistance) return false;
        if (fieldOfView == null || target.pos < 0 || target.pos >= fieldOfView.length
                || !fieldOfView[target.pos]) return false;
        return clearShotTo(target.pos);
    }

    private java.util.HashSet<Integer> alliedProjectileIgnoreIds() {
        java.util.HashSet<Integer> ids = new java.util.HashSet<>();
        for (Mob mob : Dungeon.level.mobs) if (mob.alignment == alignment) ids.add(mob.id());
        if (Dungeon.hero != null && Dungeon.hero.alignment == alignment) ids.add(Dungeon.hero.id());
        return ids;
    }

    /** 激光/投弹共用的直线视野判定（允许穿过同阵营单位）。 */
    private boolean clearShotTo(int cell) {
        return Dungeon.level != null && cell >= 0 && cell < Dungeon.level.length()
                && new Ballistica(pos, cell, Ballistica.MAGIC_BOLT,
                        alliedProjectileIgnoreIds()).collisionPos == cell;
    }

    /** 探索/除草模式下，视野内是否有可主动索敌的敌人。 */
    private boolean visibleEnemyExists() {
        if (Dungeon.level == null || fieldOfView == null) return false;
        for (Mob mob : Dungeon.level.mobs) {
            if (mob != null && mob != this && mob.isAlive() && mob.alignment == Alignment.ENEMY
                    && mob.invisible <= 0 && mob.pos >= 0 && mob.pos < fieldOfView.length
                    && fieldOfView[mob.pos]) return true;
        }
        return false;
    }

    @Override protected boolean doAttack(final Char target) {
        if (sprite != null) sprite.attack(target.pos);
        // 两道激光错开：第一道命中后再发射第二道，避免重叠，也避免目标移动后第二道凭空命中
        fireLaser(target, true);
        spend(attackDelay());
        return true;
    }

    private void fireLaser(final Char target, final boolean secondShot) {
        if (!canLaserHit(target)) return;
        // 魔弹音效：两道激光各播放一次，音量压低避免叠音刺耳
        Sample.INSTANCE.play(Assets.Sounds.ZAP, 0.55f, 1.15f);
        Callback callback = new Callback() { @Override public void call() {
            // 回调执行时目标可能已移动/死亡/隔墙，命中前必须复检
            if (!canLaserHit(target)) return;
            if (hit(PetGululu.this, target, true)) {
                //咕璐璐只享受 50% 的召唤物攻击力加成（负增幅/诅咒仍按原值结算）
                int laserDamage = damageRoll();
                float boosted = SummonRingFuncs.applyAttackBonus(PetGululu.this, laserDamage);
                float bonus = boosted - laserDamage;
                int damage = Math.max(1, Math.round(laserDamage + (bonus > 0f ? bonus * 0.5f : bonus)));
                target.damage(damage, new LaserDamage());
            }
            if (secondShot && target.isAlive()) fireLaser(target, false);
        }};
        if (sprite != null && sprite.parent != null) {
            MagicMissile missile = (MagicMissile) sprite.parent.recycle(MagicMissile.class);
            missile.reset(MagicMissile.FOLIAGE, sprite, target.pos, callback);
        } else callback.call();
    }

    /** 激光命中复检：目标存活、在视野与射程内、且中间无遮挡。 */
    private boolean canLaserHit(Char target) {
        if (target == null || !target.isAlive() || Dungeon.level == null) return false;
        if (target.pos < 0 || target.pos >= Dungeon.level.length()) return false;
        if (Dungeon.level.distance(pos, target.pos) > viewDistance) return false;
        if (fieldOfView == null || target.pos >= fieldOfView.length || !fieldOfView[target.pos]) return false;
        return clearShotTo(target.pos);
    }

    public boolean useSkill() {
        // 随机炸弹是召唤物戒指赋予的能力：未佩戴戒指时不触发
        if (!SummonRing.isWorn()) return false;
        if (skillCooldown > 0 || enemy == null || !enemy.isAlive()) return false;
        // 手雷走抛物线：只要求目标在视野与射程内，无视单位/墙体阻挡
        if (fieldOfView == null || enemy.pos < 0 || enemy.pos >= fieldOfView.length
                || !fieldOfView[enemy.pos]) return false;
        if (Dungeon.level.distance(pos, enemy.pos) > viewDistance) return false;
        ArrayList<Integer> cells = new ArrayList<>();
        int w = Dungeon.level.width(), cx = enemy.pos % w, cy = enemy.pos / w;
        for (int dy=-1; dy<=1; dy++) for (int dx=-1; dx<=1; dx++) {
            int x=cx+dx,y=cy+dy; if(x<0||y<0||x>=w||y>=Dungeon.level.height()) continue;
            int cell=y*w+x;
            if (Dungeon.level.passable[cell] && !Dungeon.level.solid[cell] && Actor.findChar(cell)==null) cells.add(cell);
        }
        if (cells.isEmpty()) return false;
        final int cell = Random.element(cells);
        final Bomb bomb = randomBomb();
        bomb.setFriendlyOwner(this);
        skillCooldown = 8;
        if (sprite == null || sprite.parent == null) { bomb.explode(cell); spend(attackDelay()); return true; }
        PetBombProjectile projectile = new PetBombProjectile(bomb);
        projectile.reset(sprite.center(), DungeonTilemap.raisedTileCenterToWorld(cell), new Callback() {
            @Override public void call() { bomb.explode(cell); }
        });
        sprite.parent.add(projectile);
        projectile.launch();
        spend(attackDelay());
        return true;
    }

    /** 咕璐璐投掷完整常规炸弹池中的随机类型。 */
    private Bomb randomBomb() {
        switch (Random.Int(12)) {
            case 0: return new Bomb();
            case 1: return new FrostBomb();
            case 2: return new Firebomb();
            case 3: return new SmokeBomb();
            case 4: return new RegrowthBomb();
            case 5: return new WoollyBomb();
            case 6: return new Noisemaker();
            case 7: return new FlashBangBomb();
            case 8: return new HolyBomb();
            case 9: return new ArcaneBomb();
            case 10: return new ShrapnelBomb();
            default: return new Bomb.DoubleBomb();
        }
    }

    private void revealFog(int radius) {
        if (Dungeon.level == null || pos < 0 || pos >= Dungeon.level.length()) return;
        int w = Dungeon.level.width(), h = Dungeon.level.height(), cx = pos % w, cy = pos / w;
        for (int dy=-radius; dy<=radius; dy++) for (int dx=-radius; dx<=radius; dx++) {
            if (dx*dx + dy*dy > radius*radius) continue;
            int x=cx+dx,y=cy+dy; if(x<0||y<0||x>=w||y>=h) continue;
            int c=y*w+x;
            // visited 才会真正去除黑雾；mapped 仅记录已探测但仍显示灰雾
            Dungeon.level.visited[c] = true;
            Dungeon.level.mapped[c] = true;
        }
        // 每回合都刷新：只在“有新格子”时刷新会在切层/读档或同帧多次更新后漏掉迷雾纹理
        GameScene.updateFog(pos, radius);
        if (sprite != null) sprite.visibleOutOfFFOV = true;
    }

    private boolean exploreStep(boolean weed) {
        if (weed) {
            // 站在草上先踩掉，再去寻找下一片
            if (isWeedCell(pos)) {
                HighGrass.trample(Dungeon.level, pos);
                spend(TICK);
                return true;
            }
            if (weedTarget < 0 || weedTarget == pos || !isWeedCell(weedTarget)) {
                weedTarget = pickWeedTarget();
            }
            if (weedTarget >= 0 && stepToward(weedTarget)) return true;
            weedTarget = -1;
            // 没有可清理的草：回到英雄身边，而不是原地乱转
            return followHeroStep();
        }

        if (exploreTarget < 0 || exploreTarget == pos) {
            exploreTarget = pickExploreTarget();
        }
        if (exploreTarget >= 0 && stepToward(exploreTarget)) return true;
        exploreTarget = -1;
        return followHeroStep();
    }

    /** 朝目标走一步；门格在 passable 中可通行，进入后会由 Level.occupyCell 自动开门。 */
    private boolean stepToward(int target) {
        if (target < 0 || target == pos || rooted) return false;
        int old = pos;
        int step = Dungeon.findStep(this, target, Dungeon.level.passable, fieldOfView, true);
        if (step == -1) return false;
        if (Actor.findChar(step) != null && step != target) return false;
        move(step);
        if (mode == MODE_WEED && isWeedCell(pos)) HighGrass.trample(Dungeon.level, pos);
        spend(1f / speed());
        return moveSprite(old, pos);
    }

    private boolean followHeroStep() {
        if (Dungeon.hero == null || !Dungeon.hero.isAlive()) { spend(TICK); return true; }
        if (Dungeon.level.distance(pos, Dungeon.hero.pos) <= 1) { spend(TICK); return true; }
        int old = pos;
        if (getCloser(Dungeon.hero.pos)) { spend(1f / speed()); return moveSprite(old, pos); }
        spend(TICK);
        return true;
    }

    /** 探索目标：优先最近的未探索可达格，其次可达物品，最后随机可达点。 */
    private int pickExploreTarget() {
        PathFinder.buildDistanceMap(pos, Dungeon.level.passable);
        int best = -1;
        int bestDist = Integer.MAX_VALUE;
        for (int cell = 0; cell < Dungeon.level.length(); cell++) {
            if (cell == pos || !canWalkInto(cell) || Dungeon.level.visited[cell]) continue;
            if (Dungeon.level.isInUnopenedLockedRoom(cell)) continue;
            int d = PathFinder.distance[cell];
            if (d < bestDist) { bestDist = d; best = cell; }
        }
        if (best != -1) return best;

        for (Heap heap : Dungeon.level.heaps.valueList()) {
            if (heap == null || heap.type != Heap.Type.HEAP || heap.pos == pos) continue;
            if (!Dungeon.level.insideMap(heap.pos)) continue;
            if (Dungeon.level.isInUnopenedLockedRoom(heap.pos)) continue;
            // 只含拟态怪伪装物品的堆不拾取，也不作为探索目标（避免反复跑过去空转）
            if (!hasCollectibleItem(heap)) continue;
            int d = PathFinder.distance[heap.pos];
            if (d < bestDist) { bestDist = d; best = heap.pos; }
        }
        if (best != -1) return best;

        return Dungeon.level.randomDestination(this);
    }

    /** 除草目标：最近的、可达的高草/犁痕草。 */
    private int pickWeedTarget() {
        PathFinder.buildDistanceMap(pos, Dungeon.level.passable);
        int best = -1;
        int bestDist = Integer.MAX_VALUE;
        for (int cell = 0; cell < Dungeon.level.length(); cell++) {
            if (cell == pos || !canWalkInto(cell) || !isWeedCell(cell)) continue;
            if (Dungeon.level.isInUnopenedLockedRoom(cell)) continue;
            int d = PathFinder.distance[cell];
            if (d < bestDist) { bestDist = d; best = cell; }
        }
        return best;
    }

    private boolean canWalkInto(int cell) {
        if (!Dungeon.level.insideMap(cell) || !Dungeon.level.passable[cell]) return false;
        int t = Dungeon.level.map[cell];
        // 门带 SOLID 标记但仍可进入；进入后由引擎自动开门
        return !Dungeon.level.solid[cell] || t == Terrain.DOOR || t == Terrain.OPEN_DOOR;
    }

    private boolean isWeedCell(int cell) {
        if (cell < 0 || cell >= Dungeon.level.length()) return false;
        int t = Dungeon.level.map[cell];
        return t == Terrain.HIGH_GRASS || t == Terrain.FURROWED_GRASS;
    }

    /** 主动清理挡路的绵羊炸弹产物（只在相邻时互动，避免远程清场）。 */
    private boolean clearBlockingSheep() {
        if (Dungeon.level == null) return false;
        for (int n : PathFinder.NEIGHBOURS8) {
            int cell = pos + n;
            if (!Dungeon.level.insideMap(cell)) continue;
            Char ch = Actor.findChar(cell);
            if (ch instanceof Sheep && ch.isAlive() && ((Sheep) ch).dispelByAlly()) {
                if (sprite != null) sprite.showStatus(CharSprite.NEUTRAL, "Baa!");
                spend(TICK);
                return true;
            }
        }
        return false;
    }

    private void collectVisibleItems(boolean weedOnly) {
        if (Dungeon.hero == null || Dungeon.hero.belongings == null) return;
        for (Heap heap : Dungeon.level.heaps.valueList().toArray(new Heap[0])) {
            if (heap == null || heap.type != Heap.Type.HEAP || heap.pos < 0 || heap.pos >= fieldOfView.length || !fieldOfView[heap.pos]) continue;
            for (Iterator<Item> it = heap.items.iterator(); it.hasNext();) {
                Item item = it.next();
                if (item.thrownByHero || (weedOnly && !(item instanceof Dewdrop || item instanceof Plant.Seed))) continue;
                // 拟态怪的伪装物品不自动拾取，否则会把未显型的拟态怪带进英雄背包
                if (!weedOnly && item instanceof MimicDisguise && ((MimicDisguise) item).isUnrevealedMimic()) continue;

                boolean taken;
                if (item instanceof Gold) {
                    taken = collectGold((Gold) item, heap.pos);
                } else if (item instanceof Dewdrop) {
                    taken = collectDew((Dewdrop) item, heap.pos);
                } else if (item instanceof Key) {
                    taken = collectKey((Key) item, heap.pos);
                } else {
                    taken = item.collect(Dungeon.hero.belongings.backpack);
                }

                if (taken) {
                    it.remove();
                    if (heap.items.isEmpty()) heap.destroy();
                }
                break;
            }
        }
    }

    /** 金币直接入账到 Dungeon.gold（含金币增幅词条），不再按普通物品塞进背包。 */
    private boolean collectGold(Gold gold, int cell) {
        Catalog.setSeen(Gold.class);
        Statistics.itemTypesDiscovered.add(Gold.class);
        int gain = gold.goldGain();
        Dungeon.gold += gain;
        Statistics.goldCollected += gain;
        Badges.validateGoldCollected();
        GameScene.pickUp(gold, cell);
        if (Dungeon.hero.sprite != null) {
            Dungeon.hero.sprite.showStatusWithIcon(CharSprite.NEUTRAL, Integer.toString(gain), FloatingText.GOLD);
        }
        Sample.INSTANCE.play(Assets.Sounds.GOLD, 1, 1, Random.Float(0.9f, 1.1f));
        return true;
    }

    /** 露水入水袋；水袋已满则直接饮用回血（与 Dewdrop.doPickUp 分支一致），无法饮用时留在原地。 */
    private boolean collectDew(Dewdrop dew, int cell) {
        Hero hero = Dungeon.hero;
        if (!dewUseful(hero)) return false;
        Catalog.setSeen(Dewdrop.class);
        Statistics.itemTypesDiscovered.add(Dewdrop.class);

        Waterskin skin = hero.belongings.getItem(Waterskin.class);
        if (skin != null && !skin.isFull()) {
            skin.collectDew(dew);
            GameScene.pickUp(dew, cell);
        } else {
            int terr = Dungeon.level.map[cell];
            boolean force = terr == Terrain.ENTRANCE || terr == Terrain.ENTRANCE_SP
                    || terr == Terrain.EXIT || terr == Terrain.UNLOCKED_EXIT;
            if (!Dewdrop.consumeDew(1, hero, force)) return false;
            Catalog.countUse(Dewdrop.class);
        }

        Sample.INSTANCE.play(Assets.Sounds.DEWDROP);
        return true;
    }

    /** 钥匙不是背包物品：与 Key.doPickUp 一致，入册到钥匙栏（Notes）并刷新钥匙显示。 */
    private boolean collectKey(Key key, int cell) {
        GameScene.pickUpJournal(key, cell);
        key.journal();
        Sample.INSTANCE.play(Assets.Sounds.ITEM);
        return true;
    }

    /** 满血且水袋已满时，只有治疗护盾天赋/蓄血袋还能吸收露水；否则不尝试，避免每回合重复刷“已满”日志。 */
    private boolean dewUseful(Hero hero) {
        Waterskin skin = hero.belongings.getItem(Waterskin.class);
        if (skin != null && !skin.isFull()) return true;
        if (hero.HP < hero.HT) return true;
        if (hero.hasTalent(Talent.SHIELDING_DEW)) {
            int maxShield = Math.round(hero.HT * 0.2f * hero.pointsInTalent(Talent.SHIELDING_DEW));
            Barrier barrier = hero.buff(Barrier.class);
            return barrier == null || barrier.shielding() < maxShield;
        }
        return SuperTrinketSystem.enabled() && SuperTrinketSystem.installed(SuperBloodBag.class);
    }

    /** 堆里是否有探索模式可以拾取的物品（未显型的拟态怪化身不算）。 */
    private boolean hasCollectibleItem(Heap heap) {
        for (Item item : heap.items) {
            if (!(item instanceof MimicDisguise) || !((MimicDisguise) item).isUnrevealedMimic()) return true;
        }
        return false;
    }

    public void gainExp(int amount) {
        petExp += Math.max(0, amount);
        while (petLevel < MAX_LEVEL && petExp >= 10 + petLevel * 5) {
            petExp -= 10 + petLevel * 5; petLevel++; HT += 4; HP += 4; bonusAttack += 1;
        }
    }
    public static void gainExpFromHero(int amount) {
        for (Char ch : Actor.chars()) if (ch instanceof PetGululu) ((PetGululu)ch).gainExp(Math.max(1, amount / 2));
    }

    /** 场上或跨层暂存中是否已有存活的咕璐璐。 */
    public static boolean existsAnywhere() {
        if (Mob.hasHeldAlly(PetGululu.class)) return true;
        if (Dungeon.level != null) {
            for (Mob mob : Dungeon.level.mobs) {
                if (mob instanceof PetGululu && mob.isAlive()) return true;
            }
        }
        for (Char ch : Actor.chars()) {
            if (ch instanceof PetGululu && ch.isAlive()) return true;
        }
        return false;
    }

    /**
     * 单实例兜底（每次抵达楼层调用）：旧档/异常路径可能留下多只咕璐璐
     * （重复事件房、回撤、控制台等），统一清理。
     * 优先保留：非囚禁 > 等级高 > 先出现。
     */
    public static void ensureSingle() {
        if (Dungeon.level == null) return;
        PetGululu keep = null;
        for (Mob mob : Dungeon.level.mobs) {
            if (!(mob instanceof PetGululu)) continue;
            PetGululu pet = (PetGululu) mob;
            if (!pet.isAlive()) continue;
            if (keep == null
                    || (keep.isCaptive() && !pet.isCaptive())
                    || (keep.isCaptive() == pet.isCaptive() && pet.petLevel > keep.petLevel)) {
                keep = pet;
            }
        }
        if (keep == null) return;
        for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (mob instanceof PetGululu && mob != keep && mob.isAlive()) {
                Dungeon.level.mobs.remove(mob);
                Actor.remove(mob);
                if (mob.sprite != null) mob.sprite.killAndErase();
            }
        }
    }

    /** 和其他宠物使用同一个首次到达新深度的判定。 */
    public static void reviveOnNewFloor() {
        Hero hero = Dungeon.hero;
        Level level = Dungeon.level;
        RevivalMemory memory = hero.buff(RevivalMemory.class);
        if (memory == null || !hero.isAlive() || existsAnywhere()) return;

        for (int offset : PathFinder.NEIGHBOURS8) {
            int cell = hero.pos + offset;
            if (!level.insideMap(cell) || !level.passable[cell] || level.solid[cell]
                    || level.avoid[cell] || Actor.findChar(cell) != null) continue;

            PetGululu pet = new PetGululu();
            pet.petLevel = memory.level;
            pet.petExp = memory.exp;
            pet.bonusAttack = memory.bonusAttack;
            pet.HP = pet.HT = memory.maxHealth;
            pet.pos = cell;
            pet.release();
            GameScene.add(pet);
            memory.detach();
            GLog.p(Messages.get(PetGululu.class, "revive"));
            return;
        }
    }

    /** 仅在宠物真正死亡后保存复活所需的成长数据。 */
    public static class RevivalMemory extends Buff {
        {
            revivePersists = true;
        }

        private int level;
        private int exp;
        private int bonusAttack;
        private int maxHealth;

        @Override
        public void storeInBundle(Bundle bundle) {
            super.storeInBundle(bundle);
            bundle.put("level", level);
            bundle.put("exp", exp);
            bundle.put("bonus_attack", bonusAttack);
            bundle.put("max_health", maxHealth);
        }

        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            level = bundle.getInt("level");
            exp = bundle.getInt("exp");
            bonusAttack = bundle.getInt("bonus_attack");
            maxHealth = bundle.getInt("max_health");
        }
    }

    /** 凝滞（召唤物戒指重组）只在佩戴戒指期间有效；戒指卸下后恢复普通状态。 */
    public void refreshReassemblyPermission() {
        if (reassembling && !SummonRing.isWorn()) {
            reassembling = false;
            if (sprite != null) { sprite.alpha(1f); sprite.idle(); }
        }
    }

    @Override public void damage(int dmg, Object src) {
        refreshReassemblyPermission();
        if (reassembling) return;
        super.damage(dmg, src);
    }

    @Override public boolean isInvulnerable(Class effect) { refreshReassemblyPermission(); return reassembling || super.isInvulnerable(effect); }
    @Override public boolean isAlive() {
        refreshReassemblyPermission();
        //只在“仍在场”时允许致死转重组：已被 destroy() 移除的实例不再复活，
        //否则渲染/索敌线程读到 HP<=0 会把已死亡实例重新标记为存活
        if (HP <= 0 && !reassembling && SummonRing.isWorn()
                && Dungeon.level != null && Dungeon.level.mobs.contains(this)) {
            enterReassembly();
        }
        return super.isAlive();
    }
    @Override public void die(Object cause) {
        refreshReassemblyPermission();
        if (HP <= 0 && !reassembling && SummonRing.isWorn()) { enterReassembly(); return; }
        reassembling = false;
        if (!captive && alignment == Alignment.ALLY && Dungeon.hero != null) {
            RevivalMemory memory = Buff.affect(Dungeon.hero, RevivalMemory.class);
            if (memory != null) {
                memory.level = petLevel;
                memory.exp = petExp;
                memory.bonusAttack = bonusAttack;
                memory.maxHealth = HT;
            }
        }
        super.die(cause);
    }
    private void enterReassembly() { HP=1; reassembling=true; enemy=null; state=WANDERING; if(sprite!=null) sprite.alpha(.6f); }

    private static final String LEVEL="level", EXP_KEY="exp", BONUS="bonus", MODE="mode", CAPTIVE="captive", COOLDOWN="cooldown", REASSEMBLING="reassembling";
    @Override public void storeInBundle(Bundle bundle) { super.storeInBundle(bundle); bundle.put(LEVEL,petLevel); bundle.put(EXP_KEY,petExp); bundle.put(BONUS,bonusAttack); bundle.put(MODE,mode); bundle.put(CAPTIVE,captive); bundle.put(COOLDOWN,skillCooldown); bundle.put(REASSEMBLING,reassembling); }
    @Override public void restoreFromBundle(Bundle bundle) { super.restoreFromBundle(bundle); petLevel=bundle.getInt(LEVEL); petExp=bundle.getInt(EXP_KEY); bonusAttack=bundle.getInt(BONUS); mode=bundle.getInt(MODE); captive=bundle.getBoolean(CAPTIVE); skillCooldown=Math.max(0, Math.min(8, bundle.getInt(COOLDOWN))); reassembling=bundle.getBoolean(REASSEMBLING);
        // alignment 不会被父类存档保存：新实例的初始值是 NEUTRAL，读档后必须按囚禁状态还原阵营，
        // 否则释放后的宠物读档会变回中立 → 永远选不到敌人，表现为跟随正常但不再远程攻击
        alignment = captive ? Alignment.NEUTRAL : Alignment.ALLY; }

    private static final class PetBombProjectile extends ItemSprite implements Tweener.Listener {
        private Callback callback;
        private PointF start, end;
        private float height;
        PetBombProjectile(Bomb bomb) { super(bomb); }
        void reset(PointF from, PointF to, Callback callback) {
            revive(); this.callback=callback; start=from; end=to;
            PointF diff = PointF.diff(end, start);
            height=Math.max(12f, diff.length()*0.55f); point(start);
        }
        void launch() { parent.add(new ParabolaTweener(this, start, end, height, Math.max(0.25f, PointF.diff(end,start).length()/160f))); }
        @Override public void onComplete(Tweener tweener) { killAndErase(); if(callback!=null) callback.call(); }
    }

    private static final class ParabolaTweener extends Tweener {
        private final PetBombProjectile projectile;
        private final PointF start, end;
        private final float height;
        ParabolaTweener(PetBombProjectile projectile, PointF start, PointF end, float height, float time) {
            super(projectile, time);
            this.projectile=projectile; this.start=start; this.end=end; this.height=height;
            listener=projectile;
        }
        @Override protected void updateValues(float progress) {
            projectile.point(PointF.inter(start,end,progress).offset(0,-height*4f*progress*(1f-progress)));
        }
    }
}
