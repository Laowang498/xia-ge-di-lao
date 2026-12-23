package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.Bundle;

/**
 * 地牢对弈的棋子实体。
 *
 * 2026-11-24 改为直接接入原版战斗引擎：
 *  - {@link #duelTeam} 让红/蓝棋子互为唯一目标（{@code Mob.duelOpponent()}），
 *    走原版寻路、攻击动画、伤害飘字、死亡表现；
 *  - {@link #chooseEnemy()} 在场内恒返回 null，杜绝棋子把英雄当目标；
 *  - {@link #damageRoll()} 用棋子自身的攻击值；
 *  - {@link #onAdd()} 跳过原版升层/无尽的生命缩放；2026-11-24 玩家口径：双方棋子都吃
 *    词条模式/困难词条模式增幅，敌方棋子额外吃绝命精英增幅，基础数值只由 {@link ChessUnit} 决定；
 *  - {@link #die(Object)} 只做最小清理，不触发掉落/经验/天赋/BOSS 等全局结算。
 *
 * 商店展示态（{@link #shopDisplay}）：半透明、不参战、不可出售；购买后恢复不透明并前移一格。
 */
public class ChessUnitMob extends Mob {

    private static final String KIND  = "chess_unit_kind";
    private static final String TIER  = "chess_unit_tier";
    private static final String STAR  = "chess_unit_star";
    private static final String SIDE  = "chess_unit_side";
    private static final String PRICE = "chess_unit_price";
    private static final String MAX_HP_KEY = "chess_unit_max_hp";
    private static final String HP_KEY     = "chess_unit_hp";
    private static final String ATK   = "chess_unit_atk";
    private static final String ATK_MIN = "chess_unit_atk_min";
    private static final String ATK_MAX = "chess_unit_atk_max";
    private static final String DEF_MIN = "chess_unit_def_min";
    private static final String DEF_MAX = "chess_unit_def_max";
    private static final String POP = "chess_unit_pop";
    private static final String SKILL_CHOICE = "chess_unit_skill_choice";
    private static final String CRYSTAL_EVOLVED = "chess_unit_crystal_evolved";
    private static final String DEGRADED_FROM_STAR = "chess_unit_degraded_from_star";
    private static final String SPEED = "chess_unit_speed";
    private static final String SCALE_WAVE = "chess_unit_scale_wave";
    private static final String SHOP_DISPLAY = "chess_shop_display";
    private static final String SHOP_SLOT    = "chess_shop_slot";

    /** 商店展示时的透明度。 */
    private static final float DISPLAY_ALPHA = 0.45f;

    public ChessUnit unit;
    ChessMergeEffect mergeEffect;

    public boolean showMergeStars() {
        return mergeEffect == null || mergeEffect.showStars();
    }

    /** 是否是商店格里的未购买展示怪。 */
    public boolean shopDisplay = false;
    /** 对应的商店槽位（0~4）；非展示怪为 -1。 */
    public int shopSlot = -1;

    public ChessUnitMob() {
        super();
    }

    public ChessUnitMob(ChessUnit unit) {
        super();
        this.unit = unit;
        this.chessUnit = unit;
        spriteClass = ChessUnit.spriteClass(unit);
        HT = Math.max(1, unit.maxHp);
        HP = Math.max(1, unit.hp);
        EXP = 0;
        loot = null;
        lootChance = 0f;
        state = PASSIVE;
        alignment = unit.side == ChessUnit.SIDE_RED ? Alignment.ALLY : Alignment.ENEMY;
        //原版决斗机制：同队 >0 且不同队互为攻击目标，同时免疫对非决斗者的伤害
        duelTeam = unit.side == ChessUnit.SIDE_RED ? 0 : 1;
    }

    @Override
    public CharSprite sprite() {
        //读档时构造函数拿不到 unit，spriteClass 由 restoreFromBundle 补齐；这里再兜底一次
        if (spriteClass == null) {
            spriteClass = ChessUnit.spriteClass(unit);
        }
        CharSprite s = super.sprite();
        if (s != null && shopDisplay) {
            s.alpha(DISPLAY_ALPHA);
        }
        return s;
    }

    /** 切换商店展示态：展示时半透明且不参战；购买后恢复不透明。 */
    public void setShopDisplay(boolean display, int slot) {
        shopDisplay = display;
        shopSlot = display ? slot : -1;
        chessShopDisplay = shopDisplay;
        chessShopSlot = shopSlot;
        if (display) {
            state = PASSIVE;
            duelTeam = -1;
            dueling = false;
            alignment = Alignment.ALLY;
            if (unit != null) {
                //HT 保持 onAdd 后的值（2026-11-24 起红方棋子也吃词条增幅，可能高于基础 maxHp），只回满血
                unit.hp = Math.max(1, HT);
                HP = HT;
            }
        } else if (unit != null) {
            duelTeam = unit.side == ChessUnit.SIDE_RED ? 0 : 1;
            HP = Math.max(1, unit.hp);
        }
        applyAlpha();
    }

    private void applyAlpha() {
        if (sprite != null) {
            sprite.alpha(shopDisplay ? DISPLAY_ALPHA : 1f);
        }
    }

    /** 星级或进化变化后换用对应外观。 */
    public void refreshSprite() {
        spriteClass = ChessUnit.spriteClass(unit);
        if (sprite != null) {
            sprite.killAndErase();
            sprite = null;
        }
        com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.addSprite(this);
        applyAlpha();
    }

    /** 2 星起在头顶挂星级标签；已存在则不重复创建。 */
    public void ensureStarIndicator() {
        ensureChessStar();
    }

    //======================== 原版引擎接入 ========================

    /**
     * 棋子属性只由 ChessUnit 决定：全面隔离外部挑战（词条挑战/困难词条/绝命精英/升层/无尽/新手缩放一律跳过）。
     */
    @Override
    protected void onAdd() {
        if (unit != null && firstAdded) {
            firstAdded = false;
            chessAffixApplied = true;
        }
    }

    @Override
    public int damageRoll() {
        return unit != null
                ? Math.max(1, com.watabou.utils.Random.NormalIntRange(unit.attackMin, unit.attackMax))
                : super.damageRoll();
    }

    /** 对弈场内绝不把英雄/其它无关单位当目标；战斗目标统一交给 duelTeam/duelOpponent。 */
    @Override
    protected Char chooseEnemy() {
        if (ChessEventLevel.active()) {
            return null;
        }
        return super.chooseEnemy();
    }

    /** 棋子死亡只做最小清理，绕过原版掉落/经验/统计/天赋/BOSS 等全局钩子。 */
    @Override
    public void die(Object cause) {
        HP = 0;
        Actor.remove(this);
        if (Dungeon.level != null) {
            Dungeon.level.mobs.remove(this);
        }
        if (sprite != null) {
            sprite.die();
        }
    }

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        if (unit == null) unit = new ChessUnit(0, 1, ChessUnit.SIDE_RED);
        bundle.put(KIND, unit.kind);
        bundle.put(TIER, unit.tier);
        bundle.put(STAR, unit.star);
        bundle.put(SIDE, unit.side);
        bundle.put(PRICE, unit.pricePaid);
        if (unit.permHpBonus > 0) bundle.put("chess_perm_hp_bonus", unit.permHpBonus);
        bundle.put(MAX_HP_KEY, unit.maxHp);
        bundle.put(HP_KEY, unit.hp);
        bundle.put(ATK, unit.attack);
        bundle.put(ATK_MIN, unit.attackMin);
        bundle.put(ATK_MAX, unit.attackMax);
        bundle.put(DEF_MIN, unit.defenseMin);
        bundle.put(DEF_MAX, unit.defenseMax);
        bundle.put(POP, unit.populationCost);
        bundle.put(SKILL_CHOICE, unit.skillChoice);
        if (unit.crystalEvolved) bundle.put(CRYSTAL_EVOLVED, true);
        if (unit.degradedFromStar > 0) bundle.put(DEGRADED_FROM_STAR, unit.degradedFromStar);
        bundle.put(SPEED, unit.moveSpeed);
        bundle.put(SCALE_WAVE, unit.scaleWave);
        if (ChessLoot.active()) unit.kit.store(bundle);
        bundle.put(SHOP_DISPLAY, shopDisplay);
        bundle.put(SHOP_SLOT, shopSlot);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);

        ChessUnit u = new ChessUnit();
        u.kind = bundle.getInt(KIND);
        u.tier = Math.max(1, bundle.getInt(TIER));
        u.star = Math.max(1, bundle.getInt(STAR));
        u.side = bundle.getInt(SIDE);
        u.pricePaid = bundle.getInt(PRICE);
        u.permHpBonus = bundle.contains("chess_perm_hp_bonus") ? Math.max(0, bundle.getInt("chess_perm_hp_bonus")) : 0;
        u.maxHp = Math.max(1, bundle.getInt(MAX_HP_KEY));
        u.hp = Math.max(1, bundle.getInt(HP_KEY));
        u.attack = bundle.getInt(ATK);
        u.attackMin = bundle.contains(ATK_MIN) ? Math.max(1, bundle.getInt(ATK_MIN)) : u.attack;
        u.attackMax = bundle.contains(ATK_MAX) ? Math.max(u.attackMin, bundle.getInt(ATK_MAX)) : u.attack;
        u.defenseMin = bundle.contains(DEF_MIN) ? Math.max(0, bundle.getInt(DEF_MIN)) : 0;
        u.defenseMax = bundle.contains(DEF_MAX) ? Math.max(u.defenseMin, bundle.getInt(DEF_MAX)) : 0;
        u.populationCost = u.kind == ChessUnit.KIND_ELF_TENDRIL ? 0 : bundle.contains(POP) ? Math.max(1, bundle.getInt(POP)) : 1;
        u.skillChoice = bundle.contains(SKILL_CHOICE) ? bundle.getInt(SKILL_CHOICE) : -1;
        if (u.skillChoice < 0 && (u.kind == ChessUnit.KIND_ANTI_MAGIC_ROBOT
                || u.kind == ChessUnit.KIND_STONE_BREAKER)) u.skillChoice = 0;
        if (u.skillChoice < 0 && u.kind == ChessUnit.KIND_BAT) {
            u.skillChoice = DungeonChessEventController.batSkillChoice();
        }
        u.crystalEvolved = bundle.getBoolean(CRYSTAL_EVOLVED);
        u.degradedFromStar = bundle.contains(DEGRADED_FROM_STAR) ? bundle.getInt(DEGRADED_FROM_STAR) : 0;
        u.rare = ChessUnit.isRareKind(u.kind);
        boolean hasKit = u.kit.restore(bundle);
        u.moveSpeed = bundle.contains(SPEED) ? bundle.getFloat(SPEED) : (u.star >= 3 ? 1.5f : 1f);
        u.scaleWave = bundle.contains(SCALE_WAVE) ? Math.max(1, bundle.getInt(SCALE_WAVE)) : 1;
        unit = u;
        chessUnit = u;

        spriteClass = ChessUnit.spriteClass(u);
        alignment = u.side == ChessUnit.SIDE_RED ? Alignment.ALLY : Alignment.ENEMY;
        if (state == null) state = PASSIVE;

        //读档时把血量同步回实体：以存档恢复出的 HT/HP 为准（2026-11-24 起蓝方棋子可能带
        //词条生命增幅/绝命精英翻倍，存档 HT 已含增幅；ChessUnit 数值只作键缺失时的兜底）
        HT = hasKit && bundle.contains(TAG_HP) ? Math.max(1, HT) : Math.max(1, Math.max(u.maxHp, HT));
        HP = Math.max(1, Math.min(HT, this.HP > 0 ? this.HP : u.hp));
        duelTeam = u.side == ChessUnit.SIDE_RED ? 0 : 1;

        shopDisplay = bundle.getBoolean(SHOP_DISPLAY);
        shopSlot = bundle.contains(SHOP_SLOT) ? bundle.getInt(SHOP_SLOT) : -1;
        chessShopDisplay = shopDisplay;
        chessShopSlot = shopSlot;
        //读档恢复的棋子必然已经过首次入库结算，避免下次形态切换重复吃词条/精英增幅
        chessAffixApplied = true;
        if (shopDisplay) {
            duelTeam = -1;
            dueling = false;
        }
    }
}
