/*
 * 宝可梦模式·性格（37 条）
 *
 * 性格只修正属性与少量行为；野怪生成时随机 1 条，捕获后沿用。
 * 数值均为百分比（0.10 = +10%），固定值单独标注。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed;

import com.watabou.utils.Random;

public enum PokemonNature {

	GUZHI("固执"),
	WANPI("顽皮"),
	YONGGAN("勇敢"),
	XUEXING("血性"),
	DADAN("大胆"),
	TAOQI("淘气"),
	LETIAN("乐天"),
	SHUANGLANG("爽朗"),
	JIANQIANG("坚强"),
	NEILIAN("内敛"),
	MANTUNTUN("慢吞吞"),
	MAHU("马虎"),
	LENGJING("冷静"),
	XUEBA("学霸"),
	WENHE("温和"),
	WENSHUN("温顺"),
	SHENZHONG("慎重"),
	ZIDA("自大"),
	DANXIAO("胆小"),
	JIZAO("急躁"),
	SHUANGDA("爽大"),
	TIANZHEN("天真"),
	BAOZAO("暴躁"),
	NINGSHEN("凝神"),
	RUIMU("锐目"),
	CHENXIN("沉心"),
	DUDING("笃定"),
	ZHUANZHU("专注"),
	MINGCHA("明察"),
	PIAOHU("飘忽"),
	JIMIN("机敏"),
	QINGJIE("轻捷"),
	DUNXIN("遁心"),
	JINGJUE("警觉"),
	CIAI("慈爱"),
	RENAI("仁爱"),
	CIBEI("慈悲");

	/*
	 * 注意：枚举常量参数里不能调用实例方法（构造阶段常量尚未完成），
	 * 属性统一放到 static 块中按名字挂载，等价于原来的链式写法。
	 */
	static {
		GUZHI.atk( 0.10f ).sAmp( -0.10f );
		WANPI.atk( 0.05f ).outMove( 0.20f ).sAmp( -0.05f );
		YONGGAN.atk( 0.15f ).inSpd( 0.15f ).sAmp( -0.20f ).cdFlat( 1 );
		XUEXING.blood( 0.02f );
		DADAN.atk( -0.10f ).def( 0.10f );
		TAOQI.sAmp( -0.10f ).def( 0.10f );
		LETIAN.def( 0.10f ).sRes( -0.10f );
		SHUANGLANG.def( 0.10f ).mRes( 1, 4 ).atk( -0.10f ).aSpd( -0.10f );
		JIANQIANG.def( 0.20f ).negDur( -0.10f ).sRes( -0.10f ).atk( -0.20f );
		NEILIAN.sAmp( 0.10f ).atk( -0.10f );
		MANTUNTUN.sAmp( 0.10f ).def( -0.07f );
		MAHU.sAmp( 0.10f ).sRes( -0.08f );
		LENGJING.sAmp( 0.10f ).mSpd( -0.10f ).aSpd( -0.10f );
		XUEBA.sAmp( 0.20f ).cdSpd( -0.10f ).atk( -0.15f ).def( -0.10f );
		WENHE.sRes( 0.10f ).sAmp( -0.10f );
		WENSHUN.sRes( 0.10f ).def( -0.10f );
		SHENZHONG.sRes( 0.10f ).sAmp( -0.10f );
		ZIDA.sRes( 0.10f ).aSpd( -0.05f ).mSpd( -0.05f );
		DANXIAO.aSpd( 0.10f ).mSpd( 0.10f ).atk( -0.10f );
		JIZAO.aSpd( 0.15f ).mSpd( 0.15f ).def( -0.10f );
		SHUANGDA.aSpd( 0.15f ).mSpd( 0.15f ).sAmp( -0.10f );
		TIANZHEN.aSpd( 0.15f ).mSpd( 0.15f ).sRes( -0.10f );
		BAOZAO.aSpd( 0.25f ).mSpd( 0.25f ).atk( 0.10f ).recoverTurns( 20 )
				.manaRegen( -0.50f ).dmgTaken( 0.05f ).acc( -0.10f );
		NINGSHEN.acc( 0.15f ).mSpd( -0.10f );
		RUIMU.acc( 0.15f ).atk( -0.08f );
		CHENXIN.acc( 0.15f ).sAmp( -0.10f );
		DUDING.acc( 0.15f ).def( -0.08f );
		ZHUANZHU.focus( 0.05f, 0.30f );
		MINGCHA.acc( 0.15f ).def( -0.10f );
		PIAOHU.eva( 0.20f ).atk( -0.10f ).acc( -0.05f );
		JIMIN.eva( 0.10f ).sAmp( -0.10f );
		QINGJIE.eva( 0.10f ).def( -0.08f );
		DUNXIN.eva( 0.10f ).sRes( -0.08f );
		JINGJUE.eva( 0.10f ).aware( 0.20f ).acc( -0.10f ).aSpd( -0.05f );
		CIAI.heal( 0.15f ).atk( -0.10f );
		RENAI.heal( 0.15f ).def( -0.10f );
		CIBEI.heal( 0.15f ).acc( -0.10f );
	}

	public final String cn;

	public float attackPct = 0f;
	public float defensePct = 0f;
	public float skillAmpPct = 0f;
	public float skillResistPct = 0f;
	public float accuracyPct = 0f;
	public float evasionPct = 0f;
	public float attackSpeedPct = 0f;
	public float moveSpeedPct = 0f;
	/** 脱战移速（顽皮）。 */
	public float outOfCombatMovePct = 0f;
	/** 战斗中攻速与移速（勇敢）。 */
	public float inCombatSpeedPct = 0f;
	/** 冷却速度（学霸 -10% = 冷却更长）。 */
	public float cooldownSpeedPct = 0f;
	/** 固定冷却回合（勇敢 +1）。 */
	public int cooldownFlat = 0;
	/** 负面效果持续时间修正（坚强 -10%）。 */
	public float negativeDurationPct = 0f;
	public int magicResistMin = 0;
	public int magicResistMax = 0;
	public float healShieldPct = 0f;
	public float damageTakenPct = 0f;
	public float manaRegenPct = 0f;
	/** 脱战恢复时间（暴躁 +20 回合，影响精灵球内恢复）。 */
	public int outOfCombatRecoveryTurns = 0;
	/** 每损失 5% 生命增加的攻击力（血性 0.02）。 */
	public float hpLossAttackPer5Pct = 0f;
	/** 每次未命中增加的命中率与上限（专注）。 */
	public float focusPerMissPct = 0f;
	public float focusMaxPct = 0f;
	/** 移动时察觉隐藏陷阱/物资的概率（警觉）。 */
	public float awarenessPct = 0f;

	PokemonNature( String cn ){
		this.cn = cn;
	}

	private PokemonNature atk( float v ){ attackPct = v; return this; }
	private PokemonNature def( float v ){ defensePct = v; return this; }
	private PokemonNature sAmp( float v ){ skillAmpPct = v; return this; }
	private PokemonNature sRes( float v ){ skillResistPct = v; return this; }
	private PokemonNature acc( float v ){ accuracyPct = v; return this; }
	private PokemonNature eva( float v ){ evasionPct = v; return this; }
	private PokemonNature aSpd( float v ){ attackSpeedPct = v; return this; }
	private PokemonNature mSpd( float v ){ moveSpeedPct = v; return this; }
	private PokemonNature outMove( float v ){ outOfCombatMovePct = v; return this; }
	private PokemonNature inSpd( float v ){ inCombatSpeedPct = v; return this; }
	private PokemonNature cdSpd( float v ){ cooldownSpeedPct = v; return this; }
	private PokemonNature cdFlat( int v ){ cooldownFlat = v; return this; }
	private PokemonNature negDur( float v ){ negativeDurationPct = v; return this; }
	private PokemonNature mRes( int min, int max ){ magicResistMin = min; magicResistMax = max; return this; }
	private PokemonNature heal( float v ){ healShieldPct = v; return this; }
	private PokemonNature dmgTaken( float v ){ damageTakenPct = v; return this; }
	private PokemonNature manaRegen( float v ){ manaRegenPct = v; return this; }
	private PokemonNature recoverTurns( int v ){ outOfCombatRecoveryTurns = v; return this; }
	private PokemonNature blood( float v ){ hpLossAttackPer5Pct = v; return this; }
	private PokemonNature focus( float per, float max ){ focusPerMissPct = per; focusMaxPct = max; return this; }
	private PokemonNature aware( float v ){ awarenessPct = v; return this; }

	public static PokemonNature roll(){
		return values()[Random.Int( values().length )];
	}

	public static PokemonNature of( int ordinal ){
		if (ordinal < 0 || ordinal >= values().length) return null;
		return values()[ordinal];
	}

	public static String nameOf( int ordinal ){
		PokemonNature n = of( ordinal );
		return n == null ? "无" : n.cn;
	}
}
