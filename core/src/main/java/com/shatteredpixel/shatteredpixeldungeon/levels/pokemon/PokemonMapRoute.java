/*
 * 宝可梦模式·开放地图路线
 *
 * 只负责阶段/深度/环带的纯计算，不持有任何关卡状态。
 * 开放层：5n-4（1/6/11/16/21/26）
 * BOSS 层：5n（5/10/15/20/25/30，沿用原版关卡）
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.pokemon;

public final class PokemonMapRoute {

	public static final int STAGES = 6;
	public static final int MAP_SIZE = 64;
	/** 中心安全区半径：0~8 格不刷怪。 */
	public static final int CENTER_SAFE_RADIUS = 8;
	/**
	 * 环宽：9~14 / 15~20 / 21~26 / 27~32。
	 * 64×64 地图中心到边缘的切比雪夫距离只有 32；若按 8 格环宽，
	 * 只能容纳 3 个难度环（第 4 环 >32 不可达）。为保证四环都真实存在，
	 * 环宽取 6 格，中心安全区仍保持 8 格。
	 */
	public static final int RING_WIDTH = 6;
	public static final int MAX_RING = 4;

	private PokemonMapRoute(){}

	public static int stageOf( int depth ){
		return Math.max( 1, Math.min( STAGES, (depth - 1) / 5 + 1 ) );
	}

	public static int stageStartDepth( int stage ){
		stage = Math.max( 1, Math.min( STAGES, stage ) );
		return 5 * stage - 4;
	}

	public static int bossDepth( int stage ){
		stage = Math.max( 1, Math.min( STAGES, stage ) );
		return 5 * stage;
	}

	/** 原版 BOSS 层：5/10/15/20/25/30。 */
	public static boolean isBossDepth( int depth ){
		return depth > 0 && depth <= 30 && depth % 5 == 0;
	}

	/** 开放层：1~30 内除 BOSS 层以外的深度。 */
	public static boolean isOpenDepth( int depth ){
		return depth > 0 && depth <= 30 && !isBossDepth( depth );
	}

	public static int centerCell( int width, int height ){
		return (width / 2) + (height / 2) * width;
	}

	/**
	 * 环带：0 = 中心安全区；1~4 = 由内到外（9~14 / 15~20 / 21~26 / 27~32）。
	 * 使用切比雪夫距离，保证四边中点的楼梯都落在第 4 环边缘。
	 */
	public static int ringOf( int cell, int width, int height ){
		int cx = width / 2;
		int cy = height / 2;
		int x = cell % width;
		int y = cell / width;
		int dist = Math.max( Math.abs( x - cx ), Math.abs( y - cy ) );

		if (dist <= CENTER_SAFE_RADIUS) return 0;
		return Math.min( MAX_RING, (dist - CENTER_SAFE_RADIUS - 1) / RING_WIDTH + 1 );
	}

	/** 环对应的等效原版层号：环1=5n-4，环2=5n-3，环3=5n-2，环4=5n-1。 */
	public static int contentDepthOfRing( int stage, int ring ){
		int r = Math.max( 1, Math.min( MAX_RING, ring ) );
		return stageStartDepth( stage ) + (r - 1);
	}

	/** 阶段等级上限：阶段 n = 5n，最高 100。 */
	public static int levelCapOfStage( int stage ){
		return Math.min( 100, Math.max( 1, stage ) * 5 );
	}

	/** 按环返回 [min,max] 等级 roll 区间；环 0 按环 1 处理。 */
	public static int[] levelRollRange( int stage, int ring ){
		int cap = levelCapOfStage( stage );
		int r = Math.max( 1, Math.min( MAX_RING, ring ) );

		int min;
		int max;
		switch (r){
			case 1:
				min = cap - 4;
				max = cap - 3;
				break;
			case 2:
				min = cap - 3;
				max = cap - 2;
				break;
			case 3:
				min = cap - 2;
				max = cap - 1;
				break;
			default:
				min = cap - 1;
				max = cap;
				break;
		}
		min = Math.max( 1, min );
		max = Math.max( min, max );
		return new int[]{ min, max };
	}
}
