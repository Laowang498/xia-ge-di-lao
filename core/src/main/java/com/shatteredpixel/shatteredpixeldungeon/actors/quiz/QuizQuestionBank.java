/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 问答房题库（用户设定 2026-10-25，2026-10-27 扩题）：
 *  - 16 道普通题（编号 0~15）+ 10 道难题（编号 100~109）；
 *  - 每局 5 题：前 3 道普通题 + 后 2 道难题，各自不重复（2026-10-27 玩家口径：4→5 题，多的是难题）；
 *  - 每道题 1 个正确项 + 从错误池随机 3 个，选项随机排序（Q10「不固定」那题只有 2 个错项，共 3 选项）；
 *  - 多正确答案的题按用户口径「全部改成单选」：从正确池随机取 1 个作为唯一正确项，
 *    其余正确项不出现。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.quiz;

import com.watabou.utils.Random;

import java.util.ArrayList;

public final class QuizQuestionBank {

	private QuizQuestionBank() {
	}

	/** 一道已生成好的题：题干、4 个乱序选项、正确项下标。 */
	public static class Question {
		public final String text;
		public final String[] options;
		public final int correct;

		Question( String text, String[] options, int correct ) {
			this.text = text;
			this.options = options;
			this.correct = correct;
		}
	}

	/** 全部可选职业（用于「除了 XX 以外的所有职业名」类题目）。 */
	private static final String[] CLASSES = {
			"战士", "法师", "盗贼", "女猎手", "决斗家", "牧师",
			"大力士", "亡灵术士", "狂热信徒", "元素精灵", "骑士", "剑仙"
	};

	/** 普通题数量（编号 0 ~ NORMAL_COUNT-1）。 */
	public static final int NORMAL_COUNT = 16;
	/** 难题编号区间 100 ~ 100+HARD_COUNT-1。 */
	public static final int HARD_BASE = 100;
	public static final int HARD_COUNT = 10;
	/** 每局题数 = 3 道普通题 + 2 道难题。 */
	public static final int NORMAL_PER_SESSION = 3;
	public static final int HARD_PER_SESSION = 2;
	public static final int SESSION_SIZE = NORMAL_PER_SESSION + HARD_PER_SESSION;

	/** 一局挑战的 5 道题：前 3 道普通题、后 2 道难题，各自不重复。 */
	public static Question[] pickSession() {
		ArrayList<Integer> normalPool = new ArrayList<>();
		for (int i = 0; i < NORMAL_COUNT; i++) {
			normalPool.add( i );
		}
		ArrayList<Integer> hardPool = new ArrayList<>();
		for (int i = 0; i < HARD_COUNT; i++) {
			hardPool.add( HARD_BASE + i );
		}

		Question[] questions = new Question[SESSION_SIZE];
		for (int i = 0; i < SESSION_SIZE; i++) {
			ArrayList<Integer> pool = (i < NORMAL_PER_SESSION) ? normalPool : hardPool;
			questions[i] = build( pool.remove( Random.Int( pool.size() ) ) );
		}
		return questions;
	}

	public static Question build( int id ) {
		switch (id) {
			//==================== 普通题 0~13 ====================

			case 0:
				return q( "剑仙为什么来地牢历练？",
						new String[]{ "差点把师傅吃了", "在非7月13号时吃了大虾" },
						new String[]{
								"受师傅指引下山历练", "需要经历凡世的蹉跎", "偷吃被打下山",
								"师傅受不了他了", "师弟觊觎她的美貌", "得罪了同门",
								"强度太超标了", "剑法超群", "在非5月26号时吃南瓜饼"
						} );

			case 1:
				return q( "地牢中最有操作的英雄是谁？",
						new String[]{ "大力士" },
						classesExcept( "大力士" ) );

			case 2:
				return q( "假如你玩的版本比最新版低1个大版本，例如正式版是1.2.0你是1.1.9，则虾哥看到后会说什么？",
						new String[]{ "盘古小时候闹着要玩" },
						new String[]{
								"元谋人来了", "秦始皇小时候闹着要玩", "慈禧太后小时候闹着要玩",
								"嘉庆小时候闹着要玩", "黄帝小时候闹着要玩"
						} );

			case 3:
				return q( "假如你玩的版本比最新版低0.5个大版本，例如正式版是1.2.0你是1.1.95，则虾哥看到后会说什么？",
						new String[]{ "秦始皇小时候闹着要玩" },
						new String[]{
								"元谋人来了", "黄帝小时候闹着要玩", "慈禧太后小时候闹着要玩",
								"嘉庆小时候闹着要玩", "盘古小时候闹着要玩"
						} );

			case 4:
				return q( "假如你玩的版本比最新版低0.3个大版本，例如正式版是1.2.0你是1.1.97，则虾哥看到后会说什么？",
						new String[]{ "慈禧太后小时候闹着要玩" },
						new String[]{
								"元谋人来了", "黄帝小时候闹着要玩", "秦始皇小时候闹着要玩",
								"嘉庆小时候闹着要玩", "盘古小时候闹着要玩"
						} );

			case 5:
				return q( "哪个角色在遇到天狗时有特殊剧情？",
						new String[]{ "狂热信徒" },
						classesExcept( "狂热信徒" ) );

			case 6:
				return q( "哪个角色最大？[狗头]",
						new String[]{ "剑仙（目前版本）" },
						classesExcept( "剑仙" ) );

			case 7:
				return q( "踩草有土地是哪个角色的天赋？",
						new String[]{ "大力士", "花园天赋土豆土豆" },
						classesExcept( "大力士" ) );

			case 8:
				return q( "初始的木偶怎么带走？",
						new String[]{ "长按" },
						new String[]{ "点击", "打死", "互动", "锁链法杖", "色诱", "无法带走" } );

			case 9:
				return q( "天赋主动技如何调整位置？",
						new String[]{ "长按" },
						new String[]{ "点击", "设置里", "无法调整", "新版本才可以" } );

			case 10:
				return q( "遇到确定是BUG的问题应该怎么办？",
						new String[]{ "检查版本是否是最新版", "给虾哥反馈并附上日志" },
						new String[]{ "给虾哥反馈", "告诉虾哥", "不理", "退出重进", "亚麻跌" } );

			case 11:
				return q( "遇到未知的机制应该怎么办？例如肌肉监狱守卫怎么开。",
						new String[]{ "打开探险者手册往下滑", "查看玩家攻略文档", "问群友" },
						new String[]{ "问虾哥", "先去群里骂虾哥", "肯定是游戏BUG", "硬玩", "吐槽游戏" } );

			case 12:
				return q( "如何让游戏变得更好，内容更多？",
						new String[]{ "赞助虾哥", "多反馈BUG", "提出具体的整改建议和方向" },
						new String[]{ "色诱虾哥", "反馈旧版本的问题", "反馈未经核实的问题" } );

			case 13:
				return q( "如何让原版英雄进化？",
						new String[]{ "混沌强化石", "强化石" },
						new String[]{ "不能进化", "完成成就", "解锁道具", "特定的传说天赋" } );

			case 14:
				return q( "遇到问题首先应该做什么？",
						new String[]{ "检查版本是否是最新版" },
						new String[]{
								"先去骂两下虾哥", "问群友", "私聊虾哥问",
								"检查问题是否是原版的问题"
						} );

			case 15:
				return q( "如果一个物品描述里有以下类似文字：\n「这件物品似乎可以被什么东西进阶」\n这说明什么？",
						new String[]{ "可以被升级套件进阶" },
						new String[]{
								"可以用升级卷轴升级", "可以在炼金台升级", "可以通过特殊事件进阶",
								"可以通过仪式进阶", "达成特殊事件后进阶"
						} );

			//==================== 难题 100~109 ====================

			case 100:
				return qNumeric( "假设你使用大力士在点了2级强壮，使用一个攻击力为8的近战武器，"
						+ "你的破甲为2，攻击一个防御5点血量9.8点的木偶则还剩下多少血？", 1 );

			case 101:
				return qNumeric( "假设你使用亡灵术士在点了2级诅咒，使用一个攻击力为8的黑暗法杖，"
						+ "攻击两次一个2魔抗、25点血量的水晶守卫则还剩下多少血？（注意审题）", 0 );

			case 102:
				return q( "以下哪些属于攻击特效？",
						new String[]{ "附伤", "技能类词缀", "每攻击3次附带额外效果", "攻击概率触发" },
						new String[]{ "攻击力加成", "攻击后增加攻击/闪避", "武器技能", "武术师的武技" } );

			case 103:
				return q( "哪些可以被武术师的格挡天赋主动技格挡并反弹？",
						new String[]{ "灵魂束缚", "终结机器人的冲撞", "任意BOSS的冲撞技能", "非范围伤害陷阱" },
						new String[]{ "多段伤害", "毒雾", "电场", "范围伤害" } );

			case 104:
				return q( "哪些BOSS技能没有对空？",
						new String[]{ "史莱姆王的砸击", "终结机器人的毁天灭地", "雪山大脚怪的砸击" },
						new String[]{
								"电场", "冲撞", "灵魂束缚", "古神的激光",
								"终结机器人的小炸弹人", "宝库守卫的火焰"
						} );

			case 105:
				return q( "哪些BOSS在开启了词条挑战/绝命头目时有额外技能？",
						new String[]{ "终极机器人", "雪山大脚怪", "古神", "时间领主" },
						new String[]{ "粘咕", "DM-300", "宝库守卫机器人", "史莱姆王" } );

			case 106:
				return q( "次级BOSS房和普通的房间有哪些额外奖励？",
						new String[]{ "装备至少+1等级", "大概率出现神器", "可以出现更稀有的神器", "可以获取独特强力道具" },
						new String[]{ "更多金币", "房间更大", "有2个宝箱", "地上会刷新神器", "地上会刷新符石" } );

			case 107:
				//玩家口径：2 个随机数值 + 固定错项 20
				return qNumeric( "若你点了珠光护手增加了暴击率，你拥有11点力量，使用10力量的5~10伤害剑类近战武器，"
						+ "在点了武器鉴定+2天赋，+1剑类专精天赋的情况下理论最高多少伤害？", 13, "20" );

			case 108: {
				//玩家口径：题干里吸血%与伤害随机变化，正确答案固定 120、错项固定 180
				int lifesteal = new int[]{ 60, 80, 100, 120 }[Random.Int( 4 )];
				int damage = Random.IntRange( 15, 30 ) * 10;
				return qNumeric( "若你拥有" + lifesteal + "%吸血，你拥有100点血量使用" + damage
						+ "伤害的武器对一个拥有20防御的目标造成伤害，则你应该恢复多少血量？", 120, "180" );
			}

			case 109: {
				//玩家口径：两把武器数值随机，正确答案恒为「不固定」，错项只有 2 个随机数值（共 3 选项）
				int atkA = Random.IntRange( 6, 20 ) * 10;
				int atkB;
				do {
					atkB = Random.IntRange( 3, 12 ) * 10;
				} while (atkB == atkA);
				return qRandomWrong( "A武器有" + atkA + "攻击力的B武器有" + atkB
						+ "攻击力50%破甲+30%破盾对付一个1500盾200血量10防御的单位哪一个更好", "不固定", 2 );
			}

			default:
				return q( "（题库缺失）", new String[]{ "正确" }, new String[]{ "错误1", "错误2", "错误3" } );
		}
	}

	/** 从正确池随机 1 个、错误池随机 3 个，乱序。 */
	private static Question q( String text, String[] correctPool, String[] wrongPool ) {
		String right = correctPool[Random.Int( correctPool.length )];

		ArrayList<String> wrongs = new ArrayList<>();
		for (String s : wrongPool) {
			if (!s.equals( right ) && !wrongs.contains( s )) {
				wrongs.add( s );
			}
		}

		ArrayList<String> options = new ArrayList<>();
		options.add( right );
		for (int i = 0; i < 3 && !wrongs.isEmpty(); i++) {
			options.add( wrongs.remove( Random.Int( wrongs.size() ) ) );
		}
		//兜底：错误池不足 3 个时补占位，保证永远是 4 个按钮
		while (options.size() < 4) {
			options.add( "以上都不是（" + options.size() + "）" );
		}

		Random.shuffle( options );
		return new Question( text, options.toArray( new String[0] ), options.indexOf( right ) );
	}

	/**
	 * 计算题：错误项取正确答案附近的随机整数，补上 extraWrong 里的固定错项，
	 * 凑满 3 个错误项（题目固定 4 个选项）。
	 */
	private static Question qNumeric( String text, int correct, String... extraWrong ) {
		ArrayList<String> wrongs = new ArrayList<>();
		for (String s : extraWrong) {
			wrongs.add( s );
		}
		while (wrongs.size() < 3) {
			int v = correct + Random.Int( 7 ) - 3;   //correct-3 ~ correct+3
			String s = Integer.toString( v );
			if (v != correct && v >= 0 && !wrongs.contains( s )) {
				wrongs.add( s );
			}
		}
		return q( text, new String[]{ Integer.toString( correct ) }, wrongs.toArray( new String[0] ) );
	}

	/** 答案本身不固定的题（如「哪一个更好」）：正确项写死，错项为指定个数的随机数值。 */
	private static Question qRandomWrong( String text, String correct, int wrongCount ) {
		ArrayList<String> options = new ArrayList<>();
		options.add( correct );
		while (options.size() <= wrongCount) {
			String s = Integer.toString( Random.IntRange( 10, 400 ) );
			if (!s.equals( correct ) && !options.contains( s )) {
				options.add( s );
			}
		}
		Random.shuffle( options );
		return new Question( text, options.toArray( new String[0] ), options.indexOf( correct ) );
	}

	private static String[] classesExcept( String excluded ) {
		ArrayList<String> out = new ArrayList<>();
		for (String c : CLASSES) {
			if (!c.equals( excluded )) {
				out.add( c );
			}
		}
		return out.toArray( new String[0] );
	}

}
