package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.AcidZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Albino;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.AlteredSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BoomZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CausticSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cockroach;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CorrodingSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DewRat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EnergySlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GiantSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FrostSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GiantZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowCentipede;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowShieldGoblin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowSpearGoblin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.GnollShieldBearer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HardSpikeZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HeavyZombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HermitCrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MuscleGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RatGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Slime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SmallEnergySlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Snake;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Swarm;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Zombie;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ZombieDog;
import com.shatteredpixel.shatteredpixeldungeon.items.SpectatorMonsterItem;
import com.shatteredpixel.shatteredpixeldungeon.items.SpectatorTrapItem;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.sprites.AcidZombieSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.AlbinoSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.AlteredSkeletonSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BoomZombieSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CausticSlimeSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CockroachSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CorrodingSlimeSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DM100Sprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DewRatSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.EnergySlimeSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GiantSlimeSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.FrostSlimeSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GiantZombieSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnowCentipedeSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnowShieldGoblinSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnowSpearGoblinSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GnollShieldBearerSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GnollSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HardSpikeZombieSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeavyZombieSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HermitCrabSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MuscleGuardSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RatGuardSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RatSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ShieldSkeletonSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SkeletonSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SlimeSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SmallEnergySlimeSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnakeSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SwarmSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ZombieDogSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ZombieSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.TerrainFeaturesTilemap;
import com.watabou.noosa.Image;
import com.watabou.utils.Reflection;

/**
 * 惊天大变（观察者防守）—— 放怪 / 放陷阱道具在界面上的图标。
 *
 * 原先这两个方法私有在 WndSpectatorBag 里；配装界面也要用同一套图标，故抽到这里共用。
 * 未登记的怪返回 null，调用方自行退回占位贴图（不崩）。
 */
public class SpectatorIcons {

	private SpectatorIcons(){}

	/** 怪物模型当图标用（取该怪的序列帧对象 copy 成普通 Image）。 */
	public static Image monsterIcon( SpectatorMonsterItem it ) {
		return monsterIcon( it.mob );
	}

	public static Image monsterIcon( Class<? extends Mob> mob ) {
		Image src = null;
		if (mob == Rat.class)                        src = new RatSprite();
		else if (mob == Snake.class)                 src = new SnakeSprite();
		else if (mob == Swarm.class)                 src = new SwarmSprite();
		else if (mob == Gnoll.class)                 src = new GnollSprite();
		else if (mob == GnollShieldBearer.class)     src = new GnollShieldBearerSprite();
		else if (mob == Albino.class)                src = new AlbinoSprite();
		else if (mob == HermitCrab.class)            src = new HermitCrabSprite();
		else if (mob == EnergySlime.class)           src = new EnergySlimeSprite();
		else if (mob == CorrodingSlime.class)        src = new CorrodingSlimeSprite();
		else if (mob == Zombie.class)                src = new ZombieSprite();
		else if (mob == ZombieDog.class)             src = new ZombieDogSprite();
		else if (mob == BoomZombie.class)            src = new BoomZombieSprite();
		else if (mob == AcidZombie.class)            src = new AcidZombieSprite();
		else if (mob == Skeleton.class)              src = new SkeletonSprite();
		else if (mob == HardSpikeZombie.class)       src = new HardSpikeZombieSprite();
		else if (mob == HeavyZombie.class)           src = new HeavyZombieSprite();
		else if (mob == DM100.class)                 src = new DM100Sprite();
		//2026-10-10 新怪补登（此前漏登 → 配装界面 monsterIcon 返回 null 直接 NPE，见 BUG记忆）
		else if (mob == Slime.class)                 src = new SlimeSprite();
		else if (mob == GiantSlime.class)            src = new GiantSlimeSprite();
		else if (mob == Cockroach.class)             src = new CockroachSprite();
		else if (mob == DewRat.class)                src = new DewRatSprite();
		else if (mob == CausticSlime.class)          src = new CausticSlimeSprite();
		else if (mob == AlteredSkeleton.class)       src = new AlteredSkeletonSprite();
		else if (mob == ShieldSkeleton.class)        src = new ShieldSkeletonSprite();
		else if (mob == MuscleGuard.class)           src = new MuscleGuardSprite();
		//批次三（2026-10-10）：小能量史莱姆 / 老鼠守卫 / 巨人僵尸（防 BUG 220：新怪必须在此登记，漏了配装界面 NPE）
		else if (mob == SmallEnergySlime.class)      src = new SmallEnergySlimeSprite();
		else if (mob == RatGuard.class)              src = new RatGuardSprite();
		else if (mob == GiantZombie.class)           src = new GiantZombieSprite();
		//批次四（2026-10-28）：三层雪原四怪（同样必须登记，漏了配装界面 NPE）
		else if (mob == SnowShieldGoblin.class)      src = new SnowShieldGoblinSprite();
		else if (mob == FrostSlime.class)            src = new FrostSlimeSprite();
		else if (mob == SnowCentipede.class)         src = new SnowCentipedeSprite();
		else if (mob == SnowSpearGoblin.class)       src = new SnowSpearGoblinSprite();
		if (src == null) return null;

		Image icon = new Image();
		icon.copy( src );
		return icon;
	}

	/** 陷阱图标 = 该陷阱在地面上的那张贴图。木板是个例外：它用怪物的木栅栏贴图（见 WoodenPlankSprite）。 */
	public static Image trapIcon( SpectatorTrapItem it ) {
		if (it.trap == com.shatteredpixel.shatteredpixeldungeon.levels.traps.WoodenPlankTrap.class) {
			Image icon = new Image();
			icon.copy( new com.shatteredpixel.shatteredpixeldungeon.sprites.WoodenPlankSprite() );
			return icon;
		}
		return trapIcon( it.trap );
	}

	public static Image trapIcon( Class<? extends Trap> trapClass ) {
		Trap t = Reflection.newInstance( trapClass );
		if (t == null) return null;
		return TerrainFeaturesTilemap.getTrapVisual( t );
	}
}
