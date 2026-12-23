/*
 * 家园系统：采集工人的运行时状态模型。
 *
 * 2026-11-23 家园革新：矿场派出矿镐、伐木场派出铁斧，自动前往最近的石头堆/树木开采，
 * 携带满后返回所属建筑卸货再出发。工人是纯运行时对象，不写入存档：
 * 每次进入家园按建筑等级重建，避免存档膨胀与状态不一致。
 */

package com.shatteredpixel.shatteredpixeldungeon.home;

public class HomeWorker {

	public enum Kind {
		/** 矿镐：开采石头。 */
		MINER,
		/** 铁斧：砍伐树木。 */
		WOODCUTTER
	}

	/** 工人状态。 */
	public static final int ST_IDLE = 0;
	/** 前往资源节点。 */
	public static final int ST_GOTO = 1;
	/** 开采中。 */
	public static final int ST_MINING = 2;
	/** 满载返程。 */
	public static final int ST_RETURN = 3;
	/** 卸货中。 */
	public static final int ST_UNLOAD = 4;

	public Kind kind;
	/** 所属矿场 / 伐木场。 */
	public HomeBuilding home;
	/** 像素坐标（脚下中心）。 */
	public float x, y;
	/** 当前携带量。 */
	public int carrying;
	/** 当前携带的资源键（wood / stone / gold）；空手时为 null。 */
	public String cargoKey;
	/** 目标资源节点。 */
	public HomeResourceNode target;
	public int state = ST_IDLE;
	/** 开采累计时间（秒），用于 1 单位/秒的产出节拍。 */
	public float mineAcc;

	public HomeWorker( Kind kind, HomeBuilding home ){
		this.kind = kind;
		this.home = home;
	}

	/** 单个工人携带上限。 */
	public int carryCap(){
		return kind == Kind.MINER ? 20 : 40;
	}

	/** 可开采的资源类型：矿工可采石头、黄金矿与铁矿，伐木工只砍树。 */
	public HomeResourceNode.Type[] nodeTypes(){
		return kind == Kind.MINER
				? new HomeResourceNode.Type[]{ HomeResourceNode.Type.ROCK, HomeResourceNode.Type.GOLD, HomeResourceNode.Type.IRON }
				: new HomeResourceNode.Type[]{ HomeResourceNode.Type.TREE };
	}

	/** 兼容旧调用：矿工默认目标为石头。 */
	public HomeResourceNode.Type nodeType(){
		return kind == Kind.MINER ? HomeResourceNode.Type.ROCK : HomeResourceNode.Type.TREE;
	}

	/** 所属建筑的被动产出资源键（矿场 = stone，伐木场 = wood）。 */
	public String resourceKey(){
		return kind == Kind.MINER ? "stone" : "wood";
	}
}
