/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 巨人僵尸（GiantZombie）：破败城市/监狱6~9层的巨型不死怪（PVZ巨人僵尸造型）。
 * - 属性：生命100、防御0、命中15、闪避9、攻击10~22、经验10、不死、巨大(LARGE无法过门)、
 *   移速0.5（仅移动耗时×2，攻击耗时与速度无关）。
 * - 普攻(蓄力砸)：朝敌人方向面前连续2格(支持斜向)打感叹号标记 -> 下回合对标记格内敌人造成10~22伤并震屏。
 * - 践踏：初始冷却4/冷却8；敌<=2格且冷却好时触发；标记自身8邻格 -> 下回合范围扩至半径2格
 *   (切比雪夫距离<=2的通行格，共24格)回合末落下伤害。
 * - 被动扔僵尸(一次性)：首次HP<50%后的下一个行动回合标记敌人所在格 -> 再下一回合抛物线扔出
 *   1只监狱普通僵尸(落地眩晕1回合、无伤害)，仅一次(存档持久化)。
 * - 动作优先级：扔僵尸 > 践踏 > 普攻；蓄力/标记中不可被打断(麻痹仅暂停推进不重置)。
 * - 掉落：20%概率掉巨人之心(全局存档最多2个，与红眼巨人僵尸共享上限)。
 * 帧布局（24x24 帧，20 帧横排 480x24）：0-3 待机 4-7 移动 8-9 蓄力 10-11 砸落
 *   12-15 扔僵尸 16-19 死亡（见 GiantZombieSprite）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.food.GiantHeart;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ColossusShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatshield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RoundShield;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SmallRoundShield;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GiantZombieSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class GiantZombie extends Mob implements com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.SkillCaster {

    @Override
    public void advanceChessOpening(int turns) {
        stompCooldown = Math.max(0, stompCooldown - turns);
    }

    //蓄力类型: 0=无 1=普攻蓄力砸 2=践踏 3=扔僵尸
    private int chargeType = 0;
    //蓄力阶段: 0=无 1=已标记(待下回合结算)
    private int chargeStage = 0;
    //标记格集合(普攻=面前2格; 践踏=自身周围半径2; 扔僵尸=敌人所在格)
    private ArrayList<Integer> markedCells = new ArrayList<>();
    //践踏冷却(初始4, 每次践踏后置8)
    public static final int STOMP_COOLDOWN = 8;
    private float stompCooldown = 4f;

    public int stompCooldownRemaining() { return Math.max(0, (int) Math.ceil(stompCooldown)); }
    //扔僵尸是否已执行(一次性, 存档持久化)
    private boolean zombieThrown = false;
    //结算幂等标记: 无论动画回调还是兜底路径, 每次蓄力只结算一次
    private boolean settled = false;

    //观察者放置标记（2026-10-10 批次三）: 玩家配装放下的巨人僵尸不掉巨人之心（防喂给 AI 回血道具）。
    //仅 SpectatorSpawn.spawnAt 落地时置 true；原版生成的巨人僵尸恒 false，行为零变化。
    public boolean noLoot = false;

    {
        spriteClass = GiantZombieSprite.class;

        HP = HT = 100;
        defenseSkill = 9;

        EXP = 10;
        maxLvl = 15;

        baseSpeed = 0.5f;

        properties.add(Property.UNDEAD);
        properties.add(Property.LARGE);
    }

    @Override
    public int damageRoll() {
        if (chessUnit != null) {
            return Random.NormalIntRange(chessUnit.attackMin, chessUnit.attackMax);
        }
        return Random.NormalIntRange( 10, 22 );
    }

    @Override
    public int attackSkill( Char target ) {
        return 15;
    }

    @Override
    public int drRoll() {
        return 0;
    }

    //攻击范围2格(践踏触发距离; 普攻标记面前2格)
    @Override
    protected boolean canAttack( Char enemy ) {
        return Dungeon.level.distance( pos, enemy.pos ) <= 2 + chessExtraReach();
    }

    @Override
    protected boolean act() {

        //沉默（2026-12-01）：蓄力砸/践踏/扔僵尸属于主动技能；蓄力中的标记立即作废
        boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this);
        if (silenced) {
            cancelCharge();
        }

        //被动扔僵尸(一次性): 首次HP<50%后的下一个行动回合开始标记敌人所在格
        //(优先于移动/普攻; 已有蓄力时让当前蓄力先结算完)
        if (!silenced && !zombieThrown && chargeStage == 0 && state == HUNTING
                && enemy != null && enemy.isAlive() && HP * 2 < HT) {
            return startThrowZombie();
        }

        //蓄力结算回合: 优先级最高, 不可被打断(麻痹时暂停推进但不重置)
        if (chargeStage == 1 && paralysed <= 0) {
            return resolveCharge();
        }

        boolean result = super.act();

        //麻痹: 保留蓄力进度, 不推进冷却与被动触发
        if (paralysed > 0) {
            return result;
        }

        //践踏冷却递减(每次行动-1；沉默时停表)
        if (stompCooldown > 0 && !silenced) {
            stompCooldown--;
        }

        return result;
    }

    @Override
    public void interruptChargingSkill() {
        cancelCharge();
    }

    /** 清空蓄力标记（冷却值保留，不返还）。 */
    private void cancelCharge() {
        if (chargeStage == 0 && markedCells.isEmpty()) return;
        chargeStage = 0;
        chargeType = 0;
        markedCells.clear();
    }

    @Override
    protected boolean doAttack( Char enemy ) {
        //沉默（2026-12-01）：不得进入蓄力砸/践踏，退回普通近战
        if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) {
            cancelCharge();
            return super.doAttack(enemy);
        }
        //优先级: 践踏(冷却好且敌<=2格) > 普攻蓄力砸
        if (stompCooldown <= 0 && Dungeon.level.distance( pos, enemy.pos ) <= 2) {
            return startStomp( enemy );
        }
        return startSlam( enemy );
    }

    //普攻标记回合: 朝敌人方向面前连续2格(斜向/轴向判定与兜底均在 frontCells 内)
    private boolean startSlam( Char enemy ) {
        beginCharge( 1, frontCells( enemy.pos ) );
        return true;
    }

    //践踏标记回合: 标记自身周围半径2的通行格(与结算伤害范围一致), 冷却置8
    private boolean startStomp( Char enemy ) {
        stompCooldown = chessRepeatCooldown(STOMP_COOLDOWN);
        beginCharge( 2, areaCells( pos, 2 ) );
        return true;
    }

    //扔僵尸标记回合: 标记敌人所在格
    private boolean startThrowZombie() {
        ArrayList<Integer> cells = new ArrayList<>();
        if (enemy != null) {
            cells.add( enemy.pos );
        }
        beginCharge( 3, cells );
        return true;
    }

    //统一进入蓄力标记: 粒子警示 + 提示 + 消耗本回合
    private void beginCharge( int type, ArrayList<Integer> cells ) {
        chargeType = type;
        chargeStage = 1;
        markedCells = cells;
        warnFx( markedCells );
        if (Dungeon.level.heroFOV[pos]) {
            sprite.showStatus( CharSprite.WARNING, Messages.get( this, "!!!" ) );
            switch (type) {
                case 1:
                    GLog.n( Messages.get( this, "warn_slam" ) );
                    break;
                case 2:
                    GLog.n( Messages.get( this, "warn_stomp" ) );
                    break;
                default:
                    GLog.n( Messages.get( this, "warn_throw" ) );
                    break;
            }
        }
        if (sprite instanceof GiantZombieSprite) {
            ((GiantZombieSprite) sprite).playCharge();
        }
        spend( attackDelay() );
    }

    //蓄力结算回合: 按类型执行伤害/范围扩展/扔僵尸
    private boolean resolveCharge() {
        int type = chargeType;
        chargeType = 0;
        chargeStage = 0;
        settled = false;

        //扔僵尸: 抛物线演出, 不走攻击动画回调
        if (type == 3) {
            resolveThrowZombie();
            return true;
        }

        //践踏: 按当前pos重算半径2的通行格(标记后它还会移动, 落点跟着它走)
        if (type == 2) {
            markedCells = areaCells( pos, 2 );
        }

        final ArrayList<Integer> cells = markedCells;
        markedCells = new ArrayList<>();
        //践踏为地面效果: 空中/飞行单位不会命中（口径 = Char.flying，同雪山大脚怪地面范围伤害）
        final boolean stomp = (type == 2);

        if (sprite != null && sprite.parent != null && Dungeon.level.heroFOV[pos]) {
            //可见: 播砸落动画, 动画完成回调结算(幂等)
            final int animCell = cells.isEmpty() ? pos : cells.get( cells.size() / 2 );
            sprite.attack( animCell, new Callback() {
                @Override
                public void call() {
                    settleSlam( cells, stomp );
                }
            } );
            return false;
        } else {
            //不可见: 直接结算
            settleSlam( cells, stomp );
            return true;
        }
    }

    //砸落结算(幂等): 标记格内敌人直接伤害 + 震屏 + 落石音效 + 解除暴露 + 消耗回合
    private void settleSlam( ArrayList<Integer> cells, boolean stomp ) {
        if (settled) {
            return;
        }
        settled = true;
        if (stomp) com.shatteredpixel.shatteredpixeldungeon.ChessKit.activeSkillCast(this);
        for (int cell : cells) {
            Char ch = Actor.findChar( cell );
            if (ch != null && ch != this && ch.alignment != alignment) {
                if (stomp && ch.flying) continue;   //★空中/飞行单位免疫践踏
                try {
                    if (chessUnit != null) {
                        boolean chessMode = com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.standalone()
                                || com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active();
                        int damage;
                        if (chessMode && stomp) {
                            damage = Random.NormalIntRange(chessUnit.skillMin, chessUnit.skillMax);
                        } else if (chessMode) {
                            com.shatteredpixel.shatteredpixeldungeon.ChessKit kit = com.shatteredpixel.shatteredpixeldungeon.ChessKit.of(this);
                            damage = kit != null ? kit.attackRoll(this, true)
                                    : Random.NormalIntRange(chessUnit.attackMin, chessUnit.attackMax);
                        } else {
                            damage = damageRoll();
                        }
                        damage = applyShieldBlock( ch, damage );
                        if (damage > 0) {
                            dealChessSkillDamage(ch, damage, this);
                        }
                    } else {
                        int damage = applyShieldBlock( ch, damageRoll() );
                        if (damage > 0) {
                            ch.damage( damage, this );
                        }
                    }
                    if (ch == Dungeon.hero && !ch.isAlive()) {
                        Statistics.qualifiedForBossChallengeBadge = false;
                        Statistics.bossScores[0] -= 100;
                    }
                } catch (Throwable t) {
                    com.watabou.noosa.Game.reportException( t );
                }
            }
        }
        slamFx();
        Invisibility.dispel( this );
        spend( attackDelay() );
        next();
    }

    /**
     * 2026-12-11（地牢之奕与主线地牢同步）：巨人僵尸的砸击与践踏均可被盾牌抵挡。
     * - 持盾怪物（ShieldPool 体系）：走其 defenseProc 近战格挡、扣盾血与碎盾流程；
     * - 主线英雄：支持决斗家盾牌护卫（GuardTracker）、骑士职业盾牌（KnightTalentFuncs.onKnightDefense）
     *   及持盾近战武器的 defenseFactor 减伤（TrueShield 格挡缓冲与小水晶盾上限则在 Hero.damage 内自动生效）。
     */
    private int applyShieldBlock( Char ch, int damage ) {
        if (ch == null || damage <= 0) return Math.max( 0, damage );
        if (ch instanceof Mob) {
            Mob mobTarget = (Mob) ch;
            ShieldPool pool = mobTarget.shieldPool();
            if (pool != null && !pool.broken()) {
                int raw = damage;
                pool.resetMeleeBlockThisAttack();
                boolean prevSeen = mobTarget.enemySeen;
                if (chessUnit != null && mobTarget.dueling) {
                    mobTarget.enemySeen = true;
                }
                try {
                    damage = mobTarget.defenseProc( this, damage );
                } finally {
                    if (chessUnit != null && mobTarget.dueling && !prevSeen) {
                        mobTarget.enemySeen = false;
                    }
                }
                if (damage <= 0) {
                    if (chessUnit != null && mobTarget.chessUnit != null) {
                        com.shatteredpixel.shatteredpixeldungeon.ChessStats.noteRaw(
                                mobTarget, raw, com.shatteredpixel.shatteredpixeldungeon.ChessStats.DamageType.PHYSICAL );
                    }
                    return 0;
                }
            }
            return damage;
        }
        if (ch instanceof Hero) {
            Hero hero = (Hero) ch;
            RoundShield.GuardTracker guard = hero.buff( RoundShield.GuardTracker.class );
            if (guard != null) {
                guard.hasBlocked = true;
                BuffIndicator.refreshHero();
                if (hero.sprite != null) {
                    hero.sprite.showStatus( CharSprite.DEFAULT, Messages.get( RoundShield.GuardTracker.class, "guarded" ) );
                }
                Sample.INSTANCE.play( Assets.Sounds.HIT_PARRY, 1, Random.Float( 0.96f, 1.05f ) );
                return 0;
            }
            damage = KnightTalentFuncs.onKnightDefense( hero, this, damage );
            if (damage <= 0) return 0;

            KindOfWeapon wep = hero.belongings != null ? hero.belongings.weapon() : null;
            if (wep instanceof MeleeWeapon
                    && (KnightTalentFuncs.isShieldWeapon( (Item) wep )
                        || wep instanceof Greatshield
                        || wep instanceof SmallRoundShield
                        || wep instanceof ColossusShield)) {
                int blockMax = wep.defenseFactor( hero );
                if (blockMax > 0) {
                    damage = Math.max( 0, damage - Random.NormalIntRange( 0, blockMax ) );
                }
            }
        }
        return Math.max( 0, damage );
    }

    //砸落演出: 警示格爆发 + 震屏 + 落石音效
    private void slamFx() {
        if (sprite instanceof GiantZombieSprite) {
            ((GiantZombieSprite) sprite).triggerWarn();
        }
        PixelScene.shake( 3, 0.5f );
        Sample.INSTANCE.play( Assets.Sounds.ROCKS );
    }

    //扔僵尸结算: 在目标格(被占则8邻格找空格)生成监狱普通僵尸, 抛物线动画+眩晕1回合
    private void resolveThrowZombie() {
        zombieThrown = true;
        clearWarnFx();

        int target = markedCells.isEmpty() ? -1 : markedCells.get( 0 );
        markedCells = new ArrayList<>();

        if (sprite instanceof GiantZombieSprite) {
            ((GiantZombieSprite) sprite).playThrow();
        }

        if (target < 0 || target >= Dungeon.level.length()) {
            spend( attackDelay() );
            return;
        }

        //目标格不可站(被占/实心)则8邻格找第一个空格
        int cell = target;
        if (Actor.findChar( cell ) != null || Dungeon.level.solid[cell]) {
            cell = -1;
            for (int n : PathFinder.NEIGHBOURS8) {
                int c = target + n;
                if (c >= 0 && c < Dungeon.level.length()
                        && Dungeon.level.passable[c] && Actor.findChar( c ) == null) {
                    cell = c;
                    break;
                }
            }
        }

        if (cell == -1) {
            //无处落地: 本次取消(一次性标记已消耗)
            spend( attackDelay() );
            return;
        }

        Zombie z = new Zombie();
        z.pos = cell;
        GameScene.add( z );
        Dungeon.level.occupyCell( z );
        SummonTags.markSummoned( z );   //召唤物口径：巨人僵尸扔出的僵尸（2026-10-18 补全召唤物名单）
        Buff.append( z, Vertigo.class, 1f );
        z.state = z.HUNTING;
        //抛物线: 逻辑已在落点, 精灵从巨人位置飞向落点
        if (z.sprite != null && z.sprite.parent != null) {
            z.sprite.jump( pos, cell, null );
        }

        Sample.INSTANCE.play( Assets.Sounds.BONES );

        if (Dungeon.level.heroFOV[pos]) {
            GLog.n( Messages.get( this, "throw" ) );
        }

        spend( attackDelay() );
    }

    //面前8向连续2格: 正斜角(横纵差值相等)保持斜向, 否则取主轴(水平/垂直); 逐格校验通行(撞墙截断);
    //敌格未被覆盖(非对称斜向位置)时末格替换为敌格, 保证斜角位置也能瞄准命中
    private ArrayList<Integer> frontCells( int targetCell ) {
        ArrayList<Integer> cells = new ArrayList<>();
        int w = Dungeon.level.width();
        int fx = targetCell % w;
        int fy = targetCell / w;
        int px = pos % w;
        int py = pos / w;
        int dx = Integer.signum( fx - px );
        int dy = Integer.signum( fy - py );
        if (Math.abs( fx - px ) > Math.abs( fy - py )) {
            dy = 0;
        } else if (Math.abs( fx - px ) < Math.abs( fy - py )) {
            dx = 0;
        }
        for (int i = 1; i <= 2; i++) {
            int cell = pos + dx * i + dy * i * w;
            if (cell < 0 || cell >= Dungeon.level.length()) break;
            if (!Dungeon.level.passable[cell]) break;
            cells.add( cell );
        }
        //兜底: 敌人格必须被标记覆盖
        if (!cells.contains( targetCell )) {
            if (cells.isEmpty()) {
                cells.add( targetCell );
            } else {
                cells.set( cells.size() - 1, targetCell );
            }
        }
        return cells;
    }

    //以center为中心、切比雪夫距离<=dist的通行格集合
    private ArrayList<Integer> areaCells( int center, int dist ) {
        ArrayList<Integer> cells = new ArrayList<>();
        int w = Dungeon.level.width();
        for (int dy = -dist; dy <= dist; dy++) {
            for (int dx = -dist; dx <= dist; dx++) {
                int cell = center + dx + dy * w;
                if (cell >= 0 && cell < Dungeon.level.length() && Dungeon.level.passable[cell]) {
                    cells.add( cell );
                }
            }
        }
        return cells;
    }

    private void warnFx( ArrayList<Integer> cells ) {
        if (sprite instanceof GiantZombieSprite) {
            ((GiantZombieSprite) sprite).warnCells( cells );
        }
    }

    //==================== 只读访问器（HeroAI 规则-0.86 躲砸用；不改任何行为、不外传内部表）====================

    /**
     * 预警拍（chargeStage==1）这一击**结算时会打到哪些格**；不在预警拍返回 null（= 眼下没威胁）。
     *
     * 口径必须和 settleSlam 逐字一致，否则 AI 躲的是一套、挨的是另一套：
     *   · 普攻蓄力砸(1)：beginCharge 标的 frontCells 就是最终落点集，原样给 —— 但要**拷一份**，
     *     结算路径会 `markedCells = new ArrayList<>()` 换引用，不能把内部表交出去；
     *   · 践踏(2)：beginCharge 标的即为自身周围半径 2，结算拍按**当前 pos** 重算同一范围
     *     → 这里同样按半径 2 给，并且按**当前 pos** 现算 —— 它标记之后还会走，落点跟着它走；
     *   · 扔僵尸(3)：只扔出怪、本身不造成伤害，不算危险格。
     */
    public ArrayList<Integer> slamDangerCells() {
        if ( chargeStage != 1 ) return null;
        if ( chargeType == 2 ) return areaCells( pos, 2 );
        if ( chargeType == 1 ) return new ArrayList<>( markedCells );
        return null;
    }

    private void clearWarnFx() {
        if (sprite instanceof GiantZombieSprite) {
            ((GiantZombieSprite) sprite).clearWarn();
        }
    }

    @Override
    public void die( Object cause ) {
        //死亡清理: 清除警示粒子
        clearWarnFx();

        super.die( cause );

        //地牢对弈棋子不产出全局掉落
        if (chessUnit != null) return;
        //20%概率掉落巨人之心, 全局存档最多2个(与红眼巨人僵尸共享)；观察者放置的不掉（noLoot）
        if (!noLoot && Dungeon.giantHeartsDropped < 2 && Random.Float() < 0.20f) {
            Dungeon.level.drop( new GiantHeart(), pos ).sprite.drop();
            Dungeon.giantHeartsDropped++;
        }
    }

    @Override
    public String description() {
        return Messages.get( this, "desc" );
    }

    private static final String CHARGE_TYPE   = "gz_charge_type";
    private static final String CHARGE_STAGE  = "gz_charge_stage";
    private static final String MARKED_CELLS  = "gz_marked_cells";
    private static final String STOMP_CD      = "gz_stomp_cooldown";
    private static final String ZOMBIE_THROWN = "gz_zombie_thrown";

    @Override
    public void storeInBundle( Bundle bundle ) {
        super.storeInBundle( bundle );
        bundle.put( CHARGE_TYPE, chargeType );
        bundle.put( CHARGE_STAGE, chargeStage );
        int[] cells = new int[markedCells.size()];
        for (int i = 0; i < cells.length; i++) {
            cells[i] = markedCells.get( i );
        }
        bundle.put( MARKED_CELLS, cells );
        bundle.put( STOMP_CD, stompCooldown );
        bundle.put( ZOMBIE_THROWN, zombieThrown );
    }

    @Override
    public void restoreFromBundle( Bundle bundle ) {
        super.restoreFromBundle( bundle );
        chargeType = bundle.getInt( CHARGE_TYPE );
        chargeStage = bundle.getInt( CHARGE_STAGE );
        markedCells.clear();
        //旧存档可能没有该键（字段后加）：缺省视为空，否则 getIntArray 返回 null 会在 for-each 处崩溃
        if (bundle.contains( MARKED_CELLS )) {
            for (int cell : bundle.getIntArray( MARKED_CELLS )) {
                markedCells.add( cell );
            }
        }
        stompCooldown = bundle.getFloat( STOMP_CD );
        zombieThrown = bundle.getBoolean( ZOMBIE_THROWN );

        //读档恢复警示粒子(标记中被保存)
        if (chargeStage == 1 && !markedCells.isEmpty()) {
            warnFx( markedCells );
            if (sprite instanceof GiantZombieSprite) {
                ((GiantZombieSprite) sprite).playCharge();
            }
        }
    }
}
