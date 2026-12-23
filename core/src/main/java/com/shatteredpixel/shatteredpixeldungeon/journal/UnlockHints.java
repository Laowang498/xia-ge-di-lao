/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.journal;

import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.items.XinhuaDictionary;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.KarateRobe;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MagicPlateArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.OstanHeavyArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.TaekwondoRobe;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.DeathNoteWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.HurricaneWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.BoulderWand;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.SuperScroll;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FineSteelMachete;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FineSteelSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.EnergizedWarhammer;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BombFactory;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MalaySword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PlainSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RattanWhip;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SawtoothBloodSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SeededWhip;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SmallSickle;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WordSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ZeldaSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DualHuaMoonBlade;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HuashanAxe;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SoothingClaw;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DiamondGreatHammer;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TuningFork;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.IronThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.NinjaThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

import java.util.LinkedHashMap;

/**
 * 图鉴解锁提示：物品类 → 「掉落方式」解锁途径。
 * <p>
 * 用于图鉴详情：已收录但掉落方式尚未解锁的物品，标题显示红色，
 * 并在描述最上方追加一行红字，说明解锁途径。
 * <p>
 * 判定数据源与解锁逻辑本身完全一致（{@link MetaProgress} 的两套门控）：
 *  - 成就「新华字典」→ 词缀之剑 / 新华字典
 *  - 成就「空手道」  → 空手道布衣 / 跆拳道黑袍
 *  - 成就「我爱读书」→ 超级卷轴
 *  - 营地商人解锁    → 死亡笔记 / 奥斯坦重甲 / 魔法板甲 / 小镰刀 / 马来剑
 *  - 花园「领悟」抽取 → 塞尔达之剑 / 一把普通的剑 / 精钢剑 / 精钢砍刀 / 锯刃血剑
 * <p>
 * 不在映射表内的物品视为「无解锁门控」，恒为已解锁（永不显示红字）。
 */
public final class UnlockHints {

	private UnlockHints(){
		//工具类：禁止实例化
	}

	/** 途径 key：成就「新华字典」 */
	private static final String XINHUA = "xinhua_dict";
	/** 途径 key：成就「空手道」 */
	private static final String KARATE = "karate";
	/** 途径 key：营地商人解锁 */
	private static final String CAMP   = "camp";
	/** 途径 key：花园「领悟」抽取（花园剑系武器专属，不进营地商店解锁栏） */
	private static final String GARDEN = "garden";
	/** 途径 key：成就「我爱读书」→ 超级卷轴（击杀天狗 20% 概率掉落） */
	private static final String SUPER_SCROLL = "super_scroll";
	/** 途径 key：普通克苏鲁池（每次封印克苏鲁击杀随机解锁 1 件） */
	private static final String CTHULHU_NORMAL = "cthulhu_normal";
	/** 途径 key：高级克苏鲁池（12 挑战击败克苏鲁后随机解锁/获得） */
	private static final String CTHULHU_ADVANCED = "cthulhu_advanced";
	/** 途径 key：亚特兰蒂斯（普通池，但只在 12 挑战击杀时参与） */
	private static final String CTHULHU_ATLANTIS = "cthulhu_atlantis";
	/** 途径 key：克苏鲁武器池（12 挑战击败克苏鲁后随机解锁，CthulhuWeaponPool） */
	private static final String CTHULHU_WEAPON = "cthulhu_weapon";
	/** 途径 key：营地任务解锁（完成任务随机解锁，QuestManager 任务奖励同池） */
	private static final String QUEST_TASK = "quest_task";

	private static final LinkedHashMap<Class<?>, String> HINTS = new LinkedHashMap<>();

	static {
		HINTS.put( WordSword.class, XINHUA );
		HINTS.put( XinhuaDictionary.class, XINHUA );
		HINTS.put( KarateRobe.class, KARATE );
		HINTS.put( TaekwondoRobe.class, KARATE );
		HINTS.put( SuperScroll.class, SUPER_SCROLL );
		HINTS.put( DeathNoteWand.class, CAMP );
		HINTS.put( OstanHeavyArmor.class, CAMP );
		HINTS.put( MagicPlateArmor.class, CAMP );
		HINTS.put( SmallSickle.class, CAMP );
		HINTS.put( MalaySword.class, CAMP );
		//新增四件武器：盈能战锤/铁飞刀走营地解锁，两把鞭子走花园领悟
		HINTS.put( EnergizedWarhammer.class, CAMP );
		HINTS.put( IronThrowingKnife.class, CAMP );
		//忍者飞刀（800）/ 双华月刃（1200）同样走营地解锁
		HINTS.put( NinjaThrowingKnife.class, CAMP );
		HINTS.put( DualHuaMoonBlade.class, CAMP );
		//华山力斧（1200）同样走营地解锁
		HINTS.put( HuashanAxe.class, CAMP );
		//炸弹工厂（1500）同样走营地解锁
		HINTS.put( BombFactory.class, CAMP );
		HINTS.put( RattanWhip.class, GARDEN );
		HINTS.put( SeededWhip.class, GARDEN );
		//花园剑系：与 CampMerchant.GARDEN_UNLOCKS 同源，同样由 MetaProgress.isWeaponUnlocked 门控
		HINTS.put( ZeldaSword.class, GARDEN );
		HINTS.put( PlainSword.class, GARDEN );
		HINTS.put( FineSteelSword.class, GARDEN );
		HINTS.put( FineSteelMachete.class, GARDEN );
		HINTS.put( SawtoothBloodSword.class, GARDEN );
		//钻石巨锤（营地 1100）→ 营地；抚慰之爪 → 花园「领悟」抽取
		HINTS.put( DiamondGreatHammer.class, CAMP );
		HINTS.put( SoothingClaw.class, GARDEN );
		//音叉（营地 1500）→ 解锁后才进入 4 阶掉落池
		HINTS.put( TuningFork.class, CAMP );
		HINTS.put(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SkinningCleaver.class, QUEST_TASK);
		HINTS.put(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.TriangularDagger.class, QUEST_TASK);
		HINTS.put(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HomesteadGuardSword.class, QUEST_TASK);
		HINTS.put(com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SerpentSpear.class, QUEST_TASK);
		//2026-11-03：锯齿强盗弯刀（营地 1200）/ 单手镰刀（营地 1600）
		HINTS.put( com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SawtoothBanditScimitar.class, CAMP );
		HINTS.put( com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.OneHandSickle.class, CAMP );
		//飓风法杖（营地 2000）/ 巨石法杖（营地 2500）
		HINTS.put( HurricaneWand.class, CAMP );
		HINTS.put( BoulderWand.class, CAMP );
		//沙漠之鹰系（2026-11-02）：营地 1000 金解锁，花园「领悟」同样可解锁
		HINTS.put( com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FrostDesertEagle.class, CAMP );
		HINTS.put( com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.FlameDesertEagle.class, CAMP );
		//克苏鲁系五件护甲（2026-10-29）
		HINTS.put( com.shatteredpixel.shatteredpixeldungeon.items.armor.SoulCloakArmor.class, CTHULHU_NORMAL );
		HINTS.put( com.shatteredpixel.shatteredpixeldungeon.items.armor.BrokenCthulhuArmor.class, CTHULHU_NORMAL );
		HINTS.put( com.shatteredpixel.shatteredpixeldungeon.items.armor.AtlantisArmor.class, CTHULHU_ATLANTIS );
		HINTS.put( com.shatteredpixel.shatteredpixeldungeon.items.armor.KomorodoArmor.class, CTHULHU_ADVANCED );
		HINTS.put( com.shatteredpixel.shatteredpixeldungeon.items.armor.OmniGemAdaptArmor.class, CTHULHU_ADVANCED );
		//亚托克斯之剑（2026-11-11）：克苏鲁武器池，12 挑战击败克苏鲁后随机解锁
		HINTS.put( com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AatroxSword.class, CTHULHU_WEAPON );
		//2026-11-27：5 件任务解锁护甲补登记（修复图鉴未解锁时无红字提示）
		HINTS.put( com.shatteredpixel.shatteredpixeldungeon.items.armor.HunterLeatherArmor.class, QUEST_TASK );
		HINTS.put( com.shatteredpixel.shatteredpixeldungeon.items.armor.HogwartsApprenticeCloak.class, QUEST_TASK );
		HINTS.put( com.shatteredpixel.shatteredpixeldungeon.items.armor.BarbarianLeatherArmor.class, QUEST_TASK );
		HINTS.put( com.shatteredpixel.shatteredpixeldungeon.items.armor.VanguardArmor.class, QUEST_TASK );
		HINTS.put( com.shatteredpixel.shatteredpixeldungeon.items.armor.RevivalArmor.class, QUEST_TASK );
	}

	/**
	 * 该物品的掉落方式是否已解锁。
	 * 不在映射表内 → 无门控 → 恒为 true。
	 */
	public static boolean isUnlocked( Class<?> cls ){
		if (cls == null){
			return true;
		}
		String key = HINTS.get( cls );
		if (key == null){
			return true;
		}
		//幂等加载，避免在未进入营地/标题场景时读到默认值
		MetaProgress.loadGlobal();
		switch (key){
			case XINHUA:
				return MetaProgress.isXinhuaDictUnlocked();
			case KARATE:
				return MetaProgress.isKarateUnlocked();
			case CAMP:
			case GARDEN:
				return MetaProgress.isWeaponUnlocked( cls.getSimpleName() );
			case SUPER_SCROLL:
				return MetaProgress.isSuperScrollUnlocked();
			case CTHULHU_NORMAL:
			case CTHULHU_ADVANCED:
			case CTHULHU_ATLANTIS:
				return MetaProgress.isArmorUnlocked( cls.getSimpleName() );
			case CTHULHU_WEAPON:
			case QUEST_TASK:
				return MetaProgress.isWeaponUnlocked( cls.getSimpleName() );
		}
		return true;
	}

	/** 解锁途径文案；无门控 → null。 */
	public static String hint( Class<?> cls ){
		String key = HINTS.get( cls );
		return key == null ? null : Messages.get( UnlockHints.class, key );
	}

	/** 图鉴顶部红字提示行（含模板）；已解锁或无门控 → null。 */
	public static String lockLine( Class<?> cls ){
		if (cls == null || isUnlocked( cls )){
			return null;
		}
		return Messages.get( UnlockHints.class, "unlock_hint", hint( cls ) );
	}
}
