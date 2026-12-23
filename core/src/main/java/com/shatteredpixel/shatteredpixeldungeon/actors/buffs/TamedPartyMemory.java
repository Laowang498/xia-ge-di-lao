/*
 * 宝可梦模式·队伍存档容器（原型 P2）
 *
 * 挂在英雄身上的静默 Buff，随存档持久化（revivePersists），
 * 保存最多 3 只宠物的基础数值、特征、技能与当前血量。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

public class TamedPartyMemory extends Buff {

	{
		//进入宝库、复活、退出游戏都会走 Hero.live() 清除非持久 Buff，
		//队伍是长期资产，必须保留。
		revivePersists = true;
	}

	public ArrayList<PokemonMode.PetData> party = new ArrayList<>();
	public int active = -1;
	/** 主动收回：为 true 时进层/读档不再自动放出。 */
	public boolean stowed = false;
	/** Shared trainer equipment cooldowns and per-floor rescue ledger. */
	public Bundle equipmentState = new Bundle();
	public Bundle lootState = new Bundle();
	/** 已经发过「每层保底精灵球」的楼层键（depth + 1000*branch），逗号分隔。 */
	public String ballFloorKeys = ",";
	/** 已废弃的精灵球 UID（死亡回球时原球不在当前范围，旧球被新球替代）。 */
	public String retiredBallUids = ",";
	/** 已放生宠物 UID（逗号分隔）；用于清理其它楼层/旧档残留的家球。 */
	public String releasedPetUids = ",";
	/** 宠物技能键自定义位置（比例坐标，中心点）。槽 1/槽 2 各自独立。 */
	public boolean skillPosSet = false;
	public float skillPosNx = 0f;
	public float skillPosNy = 0f;
	public boolean skillPos2Set = false;
	public float skillPos2Nx = 0f;
	public float skillPos2Ny = 0f;
	public boolean skillPos3Set = false;
	public float skillPos3Nx = 0f;
	public float skillPos3Ny = 0f;
	/** 位置版本：<2 的旧档位置不再使用（旧 UI 落点已失效，改回默认竖排）。 */
	public int skillPosVer = 0;
	/** 本局宠物单次最高伤害（排行榜统计用；随存档持久化）。 */
	public int runPetMaxDamage = 0;
	/** 本局开始时间（毫秒时间戳，排行榜统计「游戏时长」用）。 */
	public long runStartMs = 0;
	/** 本局是否启用宝可梦开放地图（新局 true；旧档缺 key → false，继续原版 30 层）。 */
	public boolean openMapRun = false;
	/** 是否已确定 openMapRun（旧档缺 key 时为 false，由 PokemonLegacyFlag 读到后补写）。 */
	public boolean openMapRecorded = false;

	/** 本局是否已发放过开局初始宠物（旧档缺 key 时为 false）。 */
	public boolean starterGranted = false;
	/** 初始宠物额外生命：15 = 尚未衰减，5 = 已衰减，0 = 无初始伙伴加成。 */
	public int starterHpBonus = 0;
	/** 享受该加成的宠物 UID。 */
	public int starterPetUid = 0;
	/** 发放加成时所在楼层（离开该层后衰减）。 */
	public int starterBonusDepth = -1;
	/** 初始宠物第一层额外防御（+2~4）是否已生效，离开该层后撤销。 */
	public boolean starterDefApplied = false;
	/** 发放防御加成时所在楼层。 */
	public int starterDefDepth = -1;

	@Override
	public boolean act(){
		//初始宠物 +15 → 离开出生层后衰减为 +5
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active){
			com.shatteredpixel.shatteredpixeldungeon.PokemonMode.tickStarterBonus( this );
			//初始宠物第一层 +2~4 防御 → 离开出生层后撤销
			com.shatteredpixel.shatteredpixeldungeon.PokemonMode.tickStarterDefense( this );
		}
		//精灵球内宠物恢复：每只宠物独立计时（阶段 1 = 20 回合 +1 生命，最高阶段 50 回合）
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active
				&& com.shatteredpixel.shatteredpixeldungeon.Dungeon.level != null
				&& com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero != null){
			com.shatteredpixel.shatteredpixeldungeon.PokemonMode.tickBallRecovery( this );
		}
		//静默存储 Buff：保持调度，避免默认 act 永久停摆
		spend( TICK );
		return true;
	}

	@Override
	public int icon(){
		return BuffIndicator.NONE;
	}

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( "party_size", party.size() );
		bundle.put( "party_active", active );
		bundle.put( "pet_stowed", stowed );
		bundle.put("trainer_equipment", equipmentState);
		bundle.put("pokemon_loot", lootState);
		bundle.put( "ball_floor_keys", ballFloorKeys );
		bundle.put( "retired_ball_uids", retiredBallUids );
		bundle.put( "released_pet_uids", releasedPetUids );
		bundle.put( "skill_pos_set", skillPosSet );
		bundle.put( "skill_pos_nx", skillPosNx );
		bundle.put( "skill_pos_ny", skillPosNy );
		bundle.put( "skill_pos2_set", skillPos2Set );
		bundle.put( "skill_pos2_nx", skillPos2Nx );
		bundle.put( "skill_pos2_ny", skillPos2Ny );
		bundle.put( "skill_pos3_set", skillPos3Set );
		bundle.put( "skill_pos3_nx", skillPos3Nx );
		bundle.put( "skill_pos3_ny", skillPos3Ny );
		bundle.put( "skill_pos_ver", skillPosVer );
		bundle.put( "run_pet_max_damage", runPetMaxDamage );
		bundle.put( "run_start_ms", runStartMs );
		bundle.put( "open_map_run", openMapRun );
		bundle.put( "open_map_recorded", openMapRecorded );
		bundle.put( "starter_granted", starterGranted );
		bundle.put( "starter_hp_bonus", starterHpBonus );
		bundle.put( "starter_pet_uid", starterPetUid );
		bundle.put( "starter_bonus_depth", starterBonusDepth );
		bundle.put( "starter_def_applied", starterDefApplied );
		bundle.put( "starter_def_depth", starterDefDepth );
		for (int i = 0; i < party.size(); i++){
			party.get(i).store( bundle, i );
		}
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		party.clear();
		int size = bundle.getInt( "party_size" );
		for (int i = 0; i < size; i++){
			PokemonMode.PetData d = new PokemonMode.PetData();
			d.restore( bundle, i );
			party.add( d );
		}
		active = bundle.getInt( "party_active" );
		stowed = bundle.getBoolean( "pet_stowed" );
		equipmentState = bundle.getBundle("trainer_equipment");
		lootState = bundle.getBundle("pokemon_loot");
		ballFloorKeys = bundle.getString( "ball_floor_keys" );
		if (ballFloorKeys == null || ballFloorKeys.isEmpty()) ballFloorKeys = ",";
		retiredBallUids = bundle.contains( "retired_ball_uids" ) ? bundle.getString( "retired_ball_uids" ) : ",";
		if (retiredBallUids == null || retiredBallUids.isEmpty()) retiredBallUids = ",";
		releasedPetUids = bundle.contains( "released_pet_uids" ) ? bundle.getString( "released_pet_uids" ) : ",";
		if (releasedPetUids == null || releasedPetUids.isEmpty()) releasedPetUids = ",";
		skillPosSet = bundle.getBoolean( "skill_pos_set" );
		skillPosNx = bundle.getFloat( "skill_pos_nx" );
		skillPosNy = bundle.getFloat( "skill_pos_ny" );
		skillPos2Set = bundle.contains( "skill_pos2_set" ) && bundle.getBoolean( "skill_pos2_set" );
		skillPos2Nx = bundle.contains( "skill_pos2_nx" ) ? bundle.getFloat( "skill_pos2_nx" ) : 0f;
		skillPos2Ny = bundle.contains( "skill_pos2_ny" ) ? bundle.getFloat( "skill_pos2_ny" ) : 0f;
		skillPos3Set = bundle.contains( "skill_pos3_set" ) && bundle.getBoolean( "skill_pos3_set" );
		skillPos3Nx = bundle.contains( "skill_pos3_nx" ) ? bundle.getFloat( "skill_pos3_nx" ) : 0f;
		skillPos3Ny = bundle.contains( "skill_pos3_ny" ) ? bundle.getFloat( "skill_pos3_ny" ) : 0f;
		skillPosVer = bundle.contains( "skill_pos_ver" ) ? bundle.getInt( "skill_pos_ver" ) : 0;
		runPetMaxDamage = bundle.contains( "run_pet_max_damage" ) ? bundle.getInt( "run_pet_max_damage" ) : 0;
		runStartMs = bundle.contains( "run_start_ms" ) ? bundle.getLong( "run_start_ms" ) : 0;
		//旧档缺 key：recorded=false，交由 PokemonLegacyFlag 判为 legacy 并补写。
		openMapRecorded = bundle.contains( "open_map_recorded" ) && bundle.getBoolean( "open_map_recorded" );
		openMapRun = bundle.contains( "open_map_run" ) && bundle.getBoolean( "open_map_run" );
		//关机点：旧档无此 key，optBoolean 返回 false，按"未发放"处理
		starterGranted = bundle.getBoolean( "starter_granted" );
		starterHpBonus = bundle.contains( "starter_hp_bonus" ) ? bundle.getInt( "starter_hp_bonus" ) : 0;
		starterPetUid = bundle.contains( "starter_pet_uid" ) ? bundle.getInt( "starter_pet_uid" ) : 0;
		starterBonusDepth = bundle.contains( "starter_bonus_depth" ) ? bundle.getInt( "starter_bonus_depth" ) : -1;
		starterDefApplied = bundle.contains( "starter_def_applied" ) && bundle.getBoolean( "starter_def_applied" );
		starterDefDepth = bundle.contains( "starter_def_depth" ) ? bundle.getInt( "starter_def_depth" ) : -1;
	}
}
