/*
 * 拟态怪（MimicDoppel）——稀有怪。
 *
 * 存在形态：
 *   1) 草丛态（disguised=true）：世界里的一只 Mob，无碰撞体积、不可见贴图、惰性（NEUTRAL/PASSIVE）。
 *      被英雄阵营（英雄/精灵/召唤物）踩踏时：攻击一次（必中+最高伤害）→ 击退 1 格 → 显型。
 *      隐藏期受到伤害同样会解除伪装，显型持续 4 回合；4 回合内未发现敌人则继续伪装。
 *   2) 显型态：虚影宝箱怪（复用宝箱怪贴图 + 半透明），ENEMY/HUNTING，显现后第一下必中且最高伤害。
 *      物品伪装（武器/防具/药水/卷轴）由 companion 包装类在触发时调用 spawnRevealed() 生成。
 *
 * 属性（d = 生成层）：HP 5+5d / 攻击 (2+d)~(4+2d) / 防御 0~(2+d/2) / 命中 6+d / 闪避 2+d/2 / EXP 0。
 * 掉落：25% 变化之剑 / 25% 嬗变之剑 / 25% 嬗变卷轴 / 25% 随机戒指；必掉 50~100 金币；10% 小型治疗药水。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfSmallHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTransmutation;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SwordOfChange;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TransmutationSword;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MimicDoppelSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class MimicDoppel extends Mob {

	/** 隐藏期受伤后的显型回合数 */
	public static final int WOUNDED_REVEAL_TURNS = 4;

	/** 生成层（决定属性） */
	public int depthLevel = 1;

	/** 是否处于草丛伪装态 */
	public boolean disguised = false;

	/** 显型后第一击必中且最高伤害（用后清除） */
	public boolean firstStrike = false;

	/** 隐藏期受伤后的“显型窗口”剩余回合 */
	public int woundedRevealTurns = 0;

	/** 诊断心跳计数（不入存档） */
	private transient int diagTick = 0;

	/** 草丛伪装用地形覆盖：被覆盖的格（<0 表示未覆盖）与原地形（显型后还原） */
	private int grassOverrideCell = -1;
	private int grassOriginalTerrain = -1;

	/**
	 * 楼梯伪装态（2026-11-21 玩家口径）：
	 * 在绝命精英挑战下，拟态怪可以拟态成一个**独立于真实出口**的假楼梯口。
	 * 假楼梯格临时改成 Terrain.EXIT 供贴图渲染，拟态怪本体在格上不可见、有碰撞；
	 * 玩家点击假楼梯触发坠楼，旧楼层还原地形并移除本怪，下层在英雄身旁安静显型。
	 */
	public boolean stairForm = false;
	/** 假楼梯所在格（<0 = 非楼梯伪装）；显型/触发/死亡时还原 */
	private int fakeStairCell = -1;
	/** 假楼梯格被覆盖前的原地形 */
	private int fakeStairOriginalTerrain = -1;
	/** 触发防重入（不写入存档：触发后本怪即离场） */
	private transient boolean stairTriggered = false;

	{
		spriteClass = MimicDoppelSprite.class;

		EXP = 0;
		maxLvl = 30;

		properties.add(Property.DEMONIC);

		//默认即“草丛伪装态”：控制台刷出的拟态怪同样是拟态状态（不可见、可被踩过、惰性），
		//需显型时由 spawnRevealed()/踩踏触发走 enterRevealed()。
		enterDisguised();

		diag("ctor 默认伪装态 disguised=" + disguised
				+ " alignment=" + alignment + " passive=" + (state == PASSIVE) + " hp=" + HP);
	}

	/** 诊断日志（控制台/拟态怪接口检测用；桌面端走 stdout，安卓端落盘）。 */
	private static void diag(String msg) {
		com.watabou.utils.DeviceCompat.log("MimicDoppel", msg);
	}

	/** 位点摘要（诊断用）。 */
	private String cellInfo() {
		int w = Dungeon.level == null ? 0 : Dungeon.level.width();
		return "cell=" + pos + "(" + (w > 0 ? (pos % w) : -1) + "," + (w > 0 ? (pos / w) : -1) + ")";
	}

	/**
	 * 让「伪装成草丛」真正可见：把所在地形临时改成高草（原地形记下来，显型后还原）。
	 * 自然刷新通常本来就在草丛格 → 无需改动；控制台等落在普通地面的场合会即时补成草丛，保证“看得见”。
	 */
	public void applyGrassDisguise() {
		if (Dungeon.level == null || pos < 0 || pos >= Dungeon.level.length()) return;
		int t = Dungeon.level.map[pos];
		if (t == Terrain.HIGH_GRASS || t == Terrain.GRASS || t == Terrain.FURROWED_GRASS) {
			//已入场的场合也刷新一次贴图（控制台先建怪后补伪装时，地形已是草但需重绘）
			if (sprite != null) {
				GameScene.updateMap(pos);
			}
			diag("applyGrassDisguise 该格本就是草丛 terrain=" + t + " " + cellInfo());
			return;
		}
		grassOverrideCell = pos;
		grassOriginalTerrain = t;
		Level.set(pos, Terrain.HIGH_GRASS);
		//场景已建立（有精灵）时才刷新贴图；关卡生成期由新场景自行按 map 绘制
		if (sprite != null) {
			GameScene.updateMap(pos);
		}
		diag("applyGrassDisguise 覆盖地形 " + t + " -> " + Terrain.HIGH_GRASS + " " + cellInfo());
	}

	/** 显型后（延迟到下一回合，等踩草结算跑完）还原被覆盖的地形。 */
	private void restoreGrassTerrain() {
		if (grassOverrideCell < 0) return;
		int cell = grassOverrideCell;
		int orig = grassOriginalTerrain;
		grassOverrideCell = -1;
		grassOriginalTerrain = -1;
		if (Dungeon.level != null && cell < Dungeon.level.length()) {
			Level.set(cell, orig);
			GameScene.updateMap(cell);
			diag("restoreGrassTerrain 还原 cell=" + cell + " -> " + orig);
		}
	}

	//*************************** 工厂 ***************************

	/**
	 * 楼梯伪装态（关卡生成期调用：只设置 pos 与假楼梯地形，由调用方 mobs.add，不触碰 GameScene）。
	 * 假楼梯格会临时改成 Terrain.EXIT（真实出口不动），显型/触发/死亡时还原原地形。
	 */
	public static MimicDoppel createStairForm(int depth, Level level, int cell) {
		MimicDoppel m = new MimicDoppel();
		m.depthLevel = depth;
		m.applyStats();
		m.stairForm = true;
		m.enterDisguised();
		//楼梯伪装要有碰撞：玩家不能直接踩上假楼梯，只能点击触发
		m.properties.remove(Property.NO_COLLISION);
		m.pos = cell;
		m.fakeStairCell = cell;
		m.fakeStairOriginalTerrain = level.map[cell];
		Level.set(cell, Terrain.EXIT, level);
		diag("createStairForm 放置楼梯伪装 depth=" + depth + " cell=" + cell
				+ " original=" + m.fakeStairOriginalTerrain);
		return m;
	}

	/** 还原假楼梯地形（幂等；显型/触发/死亡时调用）。 */
	private void restoreFakeStair() {
		if (fakeStairCell < 0) return;
		int cell = fakeStairCell;
		int terrain = fakeStairOriginalTerrain;
		fakeStairCell = -1;
		fakeStairOriginalTerrain = -1;
		if (Dungeon.level != null && cell >= 0 && cell < Dungeon.level.length()) {
			Level.set(cell, terrain, Dungeon.level);
			GameScene.updateMap(cell);
			diag("restoreFakeStair 还原 cell=" + cell + " -> " + terrain);
		}
	}

	/** 草丛伪装态（关卡生成期调用：只设置 pos，由调用方 mobs.add，不触碰 GameScene）。 */
	public static MimicDoppel createGrassForm(int depth, int pos) {
		MimicDoppel m = new MimicDoppel();
		m.depthLevel = depth;
		m.applyStats();
		m.enterDisguised();
		m.pos = pos;
		m.applyGrassDisguise();
		diag("createGrassForm 放置草丛伪装态 depth=" + depth + " " + m.cellInfo());
		return m;
	}

	/** 显型实体（战斗中调用：直接入场，出现时送一次必中+最高伤害的真实伤害）。 */
	public static MimicDoppel spawnRevealed(int depth, int pos) {
		return spawnRevealed(depth, pos, true);
	}

	/**
	 * 安静显型（楼梯伪装触发后跟随到下层使用）：直接入场但不送“出现即必中真实伤害”的一击。
	 * 坠落本身已经是惩罚，显型后按正常战斗流程行动。
	 */
	public static MimicDoppel spawnRevealedQuiet(int depth, int pos) {
		return spawnRevealed(depth, pos, false);
	}

	private static MimicDoppel spawnRevealed(int depth, int pos, boolean doInstantStrike) {
		if (Dungeon.level == null) {
			return null;
		}
		MimicDoppel m = new MimicDoppel();
		m.depthLevel = depth;
		m.applyStats();
		//★ 必须先定 pos：显型时会立刻对“最近的敌人”出手，位置错了会打错人/打不到人
		m.pos = pos;
		m.enterRevealed(doInstantStrike);
		GameScene.add(m);
		Dungeon.level.occupyCell(m);
		SummonTags.markSummoned( m );   //召唤物口径：拟态分身（2026-10-18 补全召唤物名单）
		if (m.sprite != null) {
			m.sprite.idle();
		}
		diag("spawnRevealed 显型入场 depth=" + depth + " instantStrike=" + doInstantStrike
				+ " " + m.cellInfo() + " inMobs=" + Dungeon.level.mobs.contains(m)
				+ " firstStrike=" + m.firstStrike);
		return m;
	}

	/** 指定索敌目标（enemy/enemySeen/target 为 protected，跨包调用需经此入口）。 */
	public void setChase(Char hero) {
		if (hero == null) return;
		this.enemy = hero;
		this.enemySeen = true;
		this.target = hero.pos;
	}

	//*************************** 属性 ***************************

	public void applyStats() {
		HP = HT = 5 + 5 * depthLevel;
		defenseSkill = 2 + depthLevel / 2;
	}

	private int maxDamage() {
		return 4 + 2 * depthLevel;
	}

	@Override
	public int damageRoll() {
		if (firstStrike) {
			return maxDamage();
		}
		return Random.NormalIntRange(2 + depthLevel, maxDamage());
	}

	@Override
	public int attackSkill(Char target) {
		if (firstStrike && target != null && target.invisible <= 0) {
			return INFINITE_ACCURACY;
		}
		return 6 + depthLevel;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 2 + depthLevel / 2);
	}

	@Override
	public CharSprite sprite() {
		CharSprite s = super.sprite();
		boolean isMimicSprite = s instanceof MimicDoppelSprite;
		if (isMimicSprite) {
			((MimicDoppelSprite) s).setDisguised(disguised);
		}
		diag("sprite() 创建 " + (isMimicSprite ? "MimicDoppelSprite" : String.valueOf(s))
				+ " disguised=" + disguised + " spriteVisible=" + (s == null ? "null" : String.valueOf(s.visible))
				+ " " + cellInfo());
		return s;
	}

	//*************************** 状态切换 ***************************

	private void enterDisguised() {
		disguised = true;
		woundedRevealTurns = 0;
		firstStrike = false;

		if (stairForm) {
			//楼梯伪装：有碰撞，玩家只能点击触发，不能直接踩上假楼梯
			properties.remove(Property.NO_COLLISION);
		} else if (!properties.contains(Property.NO_COLLISION)) {
			properties.add(Property.NO_COLLISION);
		}
		alignment = Alignment.NEUTRAL;
		state = PASSIVE;
		enemy = null;
		target = -1;
		enemySeen = false;

		if (sprite instanceof MimicDoppelSprite) {
			((MimicDoppelSprite) sprite).setDisguised(true);
		}
		diag("enterDisguised 切入伪装态 " + cellInfo() + " noCollision=" + properties.contains(Property.NO_COLLISION));
	}

	/**
	 * 切到显型态。
	 * @param doInstantStrike 出现时是否立刻对“最近的敌人”打一次（必中+最高+真实伤害）。
	 *        物品显型 / 受伤显型 = true；草丛踩踏 = false（那一口咬人本身就是这次攻击，避免重复打两下）。
	 */
	private void enterRevealed(boolean doInstantStrike) {
		//楼梯伪装被识破：先还原假楼梯地形，再切显型态（假楼梯不会留在原地）
		if (stairForm) {
			restoreFakeStair();
			stairForm = false;
		}
		disguised = false;
		woundedRevealTurns = 0;

		properties.remove(Property.NO_COLLISION);
		alignment = Alignment.ENEMY;
		state = HUNTING;
		//首击保底由“出现时的真实伤害一击”承担；若那一刻没打到人，再留给下一次普通攻击
		firstStrike = false;
		enemySeen = true;

		if (sprite instanceof MimicDoppelSprite) {
			((MimicDoppelSprite) sprite).setDisguised(false);
		}
		if (sprite != null) {
			sprite.idle();
		}

		if (Dungeon.level != null && pos >= 0 && pos < Dungeon.level.length()
				&& Dungeon.level.heroFOV[pos]) {
			GLog.w("是拟态怪！它显形了！");
			//非 GameScene（炼金界面等独立场景）里 GameScene.emitter() 返回 null → CellEmitter.get 会 NPE。
			//显型现在只在游戏场景发生（见 MimicDoppelSpawner.consumeDisguise / 待显型队列），这里再兜一层。
			if (com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon.scene() instanceof GameScene) {
				CellEmitter.get(pos).burst(Speck.factory(Speck.STAR), 10);
			}
			Sample.INSTANCE.play(Assets.Sounds.MIMIC);
		}

		if (doInstantStrike) {
			firstStrike = !instantStrike();
		}

		diag("enterRevealed 切入显型态 doInstantStrike=" + doInstantStrike
				+ " firstStrike=" + firstStrike + " " + cellInfo()
				+ " noCollision=" + properties.contains(Property.NO_COLLISION));
	}

	/**
	 * 出现时立刻对“最近的敌人”打一次：必中 + 最高伤害 + 真实伤害（无视防御/格挡、飘白字）。
	 * @return 是否打到了目标（没打到则保留“下一次攻击必中+最高伤害”的保底）
	 */
	private boolean instantStrike() {
		Char target = nearestEnemy();
		if (target == null || !target.isAlive()) {
			diag("instantStrike 附近没有可打的敌人 → 保留首击保底");
			return false;
		}
		int dmg = maxDamage();
		dealTrueDamage(target, dmg);
		diag("instantStrike 真实伤害 目标=" + target.getClass().getSimpleName()
				+ " dmg=" + dmg + " " + cellInfo());
		return true;
	}

	/** 真实伤害：走本 mod 的 trueDamageFloat 通道（无视防御/格挡，飘白字），与 ElfLeader 同口径。 */
	public void dealTrueDamage(Char target, int dmg) {
		target.trueDamageFloat = true;
		try {
			target.damage(dmg, this);
		} finally {
			target.trueDamageFloat = false;
		}
		if (target.sprite != null) {
			target.sprite.flash();
			target.sprite.showStatus(CharSprite.NEGATIVE, Integer.toString(dmg));
		}
		Sample.INSTANCE.play(Assets.Sounds.HIT_SLASH, 1f, 1.2f);
	}

	/** 最近的敌人：敌对阵营、非中立、有视线、8 格内。 */
	private Char nearestEnemy() {
		Char best = null;
		int bestDist = Integer.MAX_VALUE;
		for (Char c : Actor.chars()) {
			if (c == this || !c.isAlive()) continue;
			if (c.alignment == alignment || c.alignment == Alignment.NEUTRAL) continue;
			int d = Dungeon.level.distance(pos, c.pos);
			if (d > 8) continue;
			if (new Ballistica(pos, c.pos, Ballistica.MAGIC_BOLT).collisionPos != c.pos) continue;
			if (d < bestDist) {
				bestDist = d;
				best = c;
			}
		}
		return best;
	}

	/** 踩踏触发：攻击踩踏者一次 → 击退 1 格 → 显型（战斗中调用）。 */
	public void revealAndStrike(Char attacker) {
		if (!disguised || attacker == null) {
			return;
		}

		// 1) 出现时的一击：必中 + 最高伤害 + 真实伤害（无视防御/格挡，直接结算不经命中判定）
		int dmg = maxDamage();
		firstStrike = false;
		dealTrueDamage(attacker, dmg);

		// 2) 击退 1 格（撞墙/被挡则不位移）
		if (attacker.isAlive()
				&& Dungeon.level.adjacent(pos, attacker.pos)
				&& !Char.hasProp(attacker, Char.Property.IMMOVABLE)
				&& !Char.hasProp(attacker, Char.Property.BOSS)) {
			Ballistica push = new Ballistica(pos, attacker.pos, Ballistica.MAGIC_BOLT);
			WandOfBlastWave.throwChar(attacker, push, 1, true, false, this);
		}

		// 3) 显型（踩踏那一下已消耗掉唯一的“必中+最高伤害”，不再重新武装）
		enterRevealed(false);
		enemy = attacker;
		target = attacker.pos;
		diag("revealAndStrike 踩踏触发 attacker=" + attacker.getClass().getSimpleName()
				+ " dmg=" + dmg + " " + cellInfo() + " attackerAlive=" + attacker.isAlive());
	}

	//*************************** 行为 ***************************

	@Override
	protected boolean act() {

		// 显型后：若曾把地形临时改成草丛，下一回合还原（等本回合的踩草结算先跑完，避免互相覆盖）
		if (!disguised) {
			restoreGrassTerrain();
		}

		// 草丛伪装态：不主动行动，只消耗时间（陷阱语义）
		if (disguised) {
			//诊断：英雄靠近/同格时打印心跳，便于确认“怪确实在场且未被触发”
			diagTick++;
			if (diagTick % 5 == 0 && Dungeon.hero != null
					&& Dungeon.level.distance(pos, Dungeon.hero.pos) <= 1) {
				diag("act 伪装态心跳 英雄在 " + Dungeon.level.distance(pos, Dungeon.hero.pos)
						+ " 格内 " + cellInfo() + " heroCell=" + Dungeon.hero.pos);
			}
			spend(TICK);
			return true;
		}

		// 受伤显型窗口：4 回合内未发现敌人 → 继续伪装
		if (woundedRevealTurns > 0) {
			woundedRevealTurns--;
			if (woundedRevealTurns <= 0 && (enemy == null || !enemy.isAlive())) {
				enterDisguised();
				applyGrassDisguise();
				spend(TICK);
				return true;
			}
		}

		return super.act();
	}

	@Override
	public void damage(int dmg, Object src) {

		// 隐藏期受到伤害 → 先解除伪装再结算伤害：
		// 这样“伪装状态下被击杀”也会以 ENEMY 身份走完整死亡结算（掉落/击杀归因），否则会静默无掉落。
		if (disguised) {
			diag("damage 击中伪装态 dmg=" + dmg + " src=" + (src == null ? "null" : src.getClass().getSimpleName())
					+ " hpBefore=" + HP + " " + cellInfo());
			enterRevealed(true);
			woundedRevealTurns = WOUNDED_REVEAL_TURNS;
			enemy = null;
			target = -1;
		}

		super.damage(dmg, src);
	}

	/** 第一击命中即消耗“必中+最高伤害”，保证“必中只有第一下”。 */
	@Override
	public int attackProc(Char enemy, int damage) {
		damage = super.attackProc(enemy, damage);
		if (firstStrike) {
			diag("attackProc 消耗首击保底 damage=" + damage + " 目标=" + enemy.getClass().getSimpleName());
		}
		firstStrike = false;
		return damage;
	}

	@Override
	public void die(Object cause) {
		//兜底：任何死亡路径都还原假楼梯，避免假楼梯地形遗留
		restoreFakeStair();
		diag("die 死亡 cause=" + (cause == null ? "null" : cause.getClass().getSimpleName())
				+ " disguised=" + disguised + " alignment=" + alignment + " " + cellInfo());
		super.die(cause);
	}

	//*************************** 掉落 ***************************

	@Override
	public void rollToDropLoot() {
		// 越级不掉落口径沿用原版
		int levelCap = Math.max(maxLvl, Dungeon.hero.maxLevel() - 1);
		diag("rollToDropLoot 结算 heroLvl=" + Dungeon.hero.lvl + " levelCap=" + levelCap);
		if (Dungeon.hero.lvl > levelCap + 2) {
			diag("rollToDropLoot 越级 → 不掉落");
			return;
		}

		// 四选一（总体概率各 25%，**只选一件**，不存在重复掉落）
		int roll = Random.Int(4);
		Item reward;
		switch (roll) {
			case 0:
				reward = new SwordOfChange().random();
				break;
			case 1:
				reward = new TransmutationSword().random();
				break;
			case 2:
				reward = new ScrollOfTransmutation();
				break;
			default:
				reward = Generator.random(Generator.Category.RING);
				break;
		}
		if (reward != null) {
			Dungeon.level.drop(reward, pos).sprite.drop(pos);
		}
		diag("rollToDropLoot 四选一 roll=" + roll + " → "
				+ (reward == null ? "null" : reward.getClass().getSimpleName()));

		// 必定掉落 50~100 金币
		Dungeon.level.drop(new Gold().quantity(Random.NormalIntRange(50, 100)), pos).sprite.drop(pos);

		// 10% 小型治疗药水
		if (Random.Float() < 0.1f) {
			Dungeon.level.drop(new PotionOfSmallHealing(), pos).sprite.drop(pos);
		}

		diag("rollToDropLoot 完成 reward=" + (reward == null ? "null" : reward.getClass().getSimpleName()));
	}

	//*************************** 其它 ***************************

	@Override
	public boolean reset() {
		if (!disguised) {
			state = WANDERING;
		}
		return true;
	}

	/**
	 * 点击交互：楼梯伪装被点击 → 触发假楼梯坠楼；其余形态保持原有交互。
	 */
	@Override
	public boolean interact(Char c) {
		if (stairForm && disguised && c == Dungeon.hero) {
			return triggerStairFall();
		}
		return super.interact(c);
	}

	/**
	 * 假楼梯触发（2026-11-21 玩家口径）：
	 * 日志提示 → 拟态怪跟到下层安静显型 → 旧楼层还原地形并移除本怪 → 坠落到下层初始口。
	 * 暗星挑战未清完初始怪时与正常下楼同口径拦截，不绕过挑战。
	 */
	private boolean triggerStairFall() {
		if (stairTriggered || Dungeon.level == null || Dungeon.hero == null) return true;
		//封层期间（BOSS 封锁/竞技场等）不允许借假楼梯离场，与真实楼梯 activateTransition 同口径
		if (Dungeon.level.locked) return true;

		if (Dungeon.isChallenged(Challenges.DARK_STAR)
				&& com.shatteredpixel.shatteredpixeldungeon.challenges.FloorInitialMark
						.anyAliveOutsideEventRooms()) {
			GLog.n(Messages.get(Level.class, "dark_star_block",
					com.shatteredpixel.shatteredpixeldungeon.challenges.FloorInitialMark
							.aliveCountOutsideEventRooms()));
			return true;
		}

		stairTriggered = true;

		GLog.w(Messages.get(this, "stair_trigger"));
		Sample.INSTANCE.play(Assets.Sounds.MIMIC);

		//拟态怪跟着坠落到下一层，并在英雄身旁安静显型（不送免费首击）
		com.shatteredpixel.shatteredpixeldungeon.mimic.MimicDoppelSpawner
				.queueQuietReveal(depthLevel);

		//旧楼层：假楼梯还原、移除本怪（不结算击杀掉落）
		restoreFakeStair();
		Dungeon.level.mobs.remove(this);
		if (sprite != null) sprite.killAndErase();
		Actor.remove(this);

		//坠落到下一层初始口（REGULAR_ENTRANCE），沿用标准坠落伤害链路；
		//标记坠落来源为假楼梯，落地/死亡提示与排行榜死因使用专属文案（2026-11-23）
		com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene.fallToEntrance = true;
		com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm.noteMimicStairFall();
		com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm.heroFall(pos);
		return true;
	}

	@Override
	public String name() {
		if (stairForm && disguised) {
			return Messages.get(this, "stair_name");
		}
		return "拟态怪";
	}

	@Override
	public String description() {
		if (stairForm && disguised) {
			return Messages.get(this, "stair_desc");
		}
		return "一团没有固定形体的东西。它把自己伪装成草丛、武器、防具、药水或卷轴，"
				+ "在你卸下防备的那一刻露出真面目——一只虚影般的宝箱怪。\n\n"
				+ "伪装形态按种子随机；伪装成装备时数值永远是最低档，且会在你鉴定、卸下，"
				+ "或进入战斗的第 3 回合脱离。伪装成消耗品则在使用/扔出时立刻显形。\n\n"
				+ "草丛形态没有碰撞体积，被踩到时它会先咬你一口并把你撞开一格。"
				+ "刚显形的那一击必定命中且打出最高伤害。";
	}

	//*************************** 持久化 ***************************

	private static final String DEPTH_LEVEL  = "depth_level";
	private static final String DISGUISED    = "disguised";
	private static final String FIRST_STRIKE = "first_strike";
	private static final String WOUNDED_TURNS = "wounded_turns";
	private static final String GRASS_CELL = "grass_cell";
	private static final String GRASS_TERRAIN = "grass_terrain";
	private static final String STAIR_FORM = "stair_form";
	private static final String FAKE_STAIR_CELL = "fake_stair_cell";
	private static final String FAKE_STAIR_TERRAIN = "fake_stair_terrain";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(DEPTH_LEVEL, depthLevel);
		bundle.put(DISGUISED, disguised);
		bundle.put(FIRST_STRIKE, firstStrike);
		bundle.put(WOUNDED_TURNS, woundedRevealTurns);
		bundle.put(GRASS_CELL, grassOverrideCell);
		bundle.put(GRASS_TERRAIN, grassOriginalTerrain);
		bundle.put(STAIR_FORM, stairForm);
		bundle.put(FAKE_STAIR_CELL, fakeStairCell);
		bundle.put(FAKE_STAIR_TERRAIN, fakeStairOriginalTerrain);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		depthLevel = bundle.contains(DEPTH_LEVEL) ? bundle.getInt(DEPTH_LEVEL) : Dungeon.depth;
		disguised = bundle.getBoolean(DISGUISED);
		firstStrike = bundle.getBoolean(FIRST_STRIKE);
		woundedRevealTurns = bundle.getInt(WOUNDED_TURNS);
		grassOverrideCell = bundle.contains(GRASS_CELL) ? bundle.getInt(GRASS_CELL) : -1;
		grassOriginalTerrain = bundle.contains(GRASS_TERRAIN) ? bundle.getInt(GRASS_TERRAIN) : -1;
		stairForm = bundle.contains(STAIR_FORM) && bundle.getBoolean(STAIR_FORM);
		fakeStairCell = bundle.contains(FAKE_STAIR_CELL) ? bundle.getInt(FAKE_STAIR_CELL) : -1;
		fakeStairOriginalTerrain = bundle.contains(FAKE_STAIR_TERRAIN) ? bundle.getInt(FAKE_STAIR_TERRAIN) : -1;
		stairTriggered = false;
		applyStats();
		if (disguised) {
			if (stairForm) {
				//楼梯伪装有碰撞（只能点击触发）；假楼梯地形随楼层存档一并恢复，无需重绘
				properties.remove(Property.NO_COLLISION);
			} else if (!properties.contains(Property.NO_COLLISION)) {
				properties.add(Property.NO_COLLISION);
			}
			alignment = Alignment.NEUTRAL;
			state = PASSIVE;
			enemy = null;
			target = -1;
			enemySeen = false;
		}
		if (sprite instanceof MimicDoppelSprite) {
			((MimicDoppelSprite) sprite).setDisguised(disguised);
		}
	}
}
