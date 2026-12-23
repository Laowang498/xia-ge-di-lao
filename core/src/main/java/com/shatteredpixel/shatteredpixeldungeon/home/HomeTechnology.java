package com.shatteredpixel.shatteredpixeldungeon.home;

public enum HomeTechnology {
	INFANTRY_HEALTH("infantry_health", Group.INFANTRY, 1),
	FORGING("forging", Group.INFANTRY, 1),
	TOWER_HEALTH("tower_health", Group.TOWERS, 1),
	RIFLING("rifling", Group.TOWERS, 1),
	PRECISION("precision", Group.TOWERS, 1),
	FOCUS("focus", Group.TOWERS, 1),
	CONVERGENCE("convergence", Group.TOWERS, 1),
	LAST_HERO("last_hero", Group.BATTLE, 3),
	WAR_WARRIOR("war_warrior", Group.BATTLE, 3),
	COMPOSITES("composites", Group.WALLS, 1),
	IRON_SAW("iron_saw", Group.PRODUCTION, 1),
	SWIFT_STEPS("swift_steps", Group.PRODUCTION, 1),
	IRON_PICK("iron_pick", Group.PRODUCTION, 1),
	WATER_MILL("water_mill", Group.PRODUCTION, 1),
	PLUNDER("plunder", Group.COMBAT, 1),
	KILLING_TOTEM("killing_totem", Group.COMBAT, 2),
	RESOURCE_PLUNDER("resource_plunder", Group.COMBAT, 2),
	NOMAD("nomad", Group.COMBAT, 1, 1),
	ERADICATION("eradication", Group.COMBAT, 4, 12),
	ALCHEMY_RECIPE("alchemy_recipe", Group.PRODUCTION, 2, 2),
	ALCHEMY_SPEED("alchemy_speed", Group.PRODUCTION, 1, 1),
	TOUGH_HIDE("tough_hide", Group.INFANTRY, 2, 3),
	RONIN("ronin", Group.INFANTRY, 2, 2);

	public enum Group { INFANTRY, TOWERS, BATTLE, WALLS, PRODUCTION, COMBAT }

	public final String key;
	public final Group group;
	public final int stars;
	private final int researchHours;

	HomeTechnology( String key, Group group, int stars ){
		this( key, group, stars, group == Group.COMBAT ? 3 : stars );
	}

	HomeTechnology( String key, Group group, int stars, int researchHours ){
		this.key = key;
		this.group = group;
		this.stars = stars;
		this.researchHours = researchHours;
	}

	long baseDurationMs(){ return researchHours * 3_600_000L; }

	public long durationMs( HomeBuilding university ){
		long scaled = baseDurationMs() * 100;
		int speed = 100 + university.researchSpeedPercent();
		return (scaled + speed - 1) / speed;
	}

	public HomeTechnology prerequisite(){
		switch (this){
			case KILLING_TOTEM: return PLUNDER;
			case RESOURCE_PLUNDER:
			case ERADICATION: return KILLING_TOTEM;
			default: return null;
		}
	}

	public HomeTechnology exclusiveWith(){
		switch (this){
			case FOCUS: return CONVERGENCE;
			case CONVERGENCE: return FOCUS;
			case LAST_HERO: return WAR_WARRIOR;
			case WAR_WARRIOR: return LAST_HERO;
			default: return null;
		}
	}

	public int tier(){
		HomeTechnology previous = prerequisite();
		return previous == null ? 1 : 1 + previous.tier();
	}

	public static HomeTechnology byKey( String key ){
		for (HomeTechnology technology : values()){
			if (technology.key.equals( key )) return technology;
		}
		return null;
	}
}
