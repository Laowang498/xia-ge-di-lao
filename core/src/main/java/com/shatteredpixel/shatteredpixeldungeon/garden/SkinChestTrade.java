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
 */

package com.shatteredpixel.shatteredpixeldungeon.garden;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin;

/**
 * 皮肤宝箱分享码（2026-11-01 新增）。
 * <p>
 * 与道具码（64 字符）/ 箱子码（96 字符）/ 种子码（48、56 字符）长度都不同：<b>45 字节 = 72 字符</b>，
 * 靠长度就能分辨，不会互相认错。
 * <p>
 * 明码 45 字节布局：发码秒级时间(5) + 皮肤序号(1) + 随机位(4) + 名字(20) + 预留(13) + 校验(2)。
 * <p>
 * <b>有效期只有 90 秒</b>（用户口径：1.5 分钟后分享码失效）：时间字段精确到秒，
 * 而不是道具码那种整小时。接收端容忍最多 30 秒的未来时间，避免两台设备时钟略快略慢导致误判。
 */
public class SkinChestTrade {

	/** 明码字节数：72 字符 */
	public static final int SIZE = 45;
	/** 有效期（秒） */
	public static final int LIFE_SECONDS = 90;
	/** 名字字段偏移 */
	private static final int NAME_OFF = 10;
	/** 预留段 [30, 43)：必须全 0，保证同一份东西只有一种写法（防绕过去重表） */
	private static final int RESERVED_FROM = 30, RESERVED_TO = 43;

	/** 目前可分享的皮肤：序号写进码里，后续新增直接往后追加（不能改动已有顺序） */
	private static final String[] SKINS = { "deepseek_maid", "phoebe", "huntress_legend" };

	private static final java.util.Random NONCE = new java.util.Random();

	/** 皮肤宝箱奖池（可分享、可被开箱随机解锁的皮肤 id 集合，副本防止外部改动） */
	public static String[] skinPool(){
		return SKINS.clone();
	}

	// Control-panel numbers are permanent. Do not build this from HeroSkin.all():
	// registration order can change and must not change trade bytes or random drops.
	private static final String[] CONSOLE = {
			"deepseek_maid", "phoebe", "huntress_legend", // 1–3 legacy
			"warrior_liongate", "warrior_snowwatch", "duelist_rosefinch", // 4–6
			"elf_forest", "elf_moon", "zealot_fox", "zealot_oracle", // 7–10
			HeroSkin.MAGE_VESPER, HeroSkin.JIANXIAN_LEGEND, // 11–12
			HeroSkin.ELF_SUCCUBUS, // 13: achievement status only, never a chest
			HeroSkin.STRONGMAN_SUNRISE, // 14: console only, not in SKINS
			HeroSkin.WARRIOR_ABYSS, HeroSkin.ELF_ABYSS // 15–16: designated console chests only
	};

	public static int skinCount(){
		return CONSOLE.length;
	}

	public static String skinIdAt( int oneBasedIndex ){
		return oneBasedIndex < 1 || oneBasedIndex > CONSOLE.length ? null : CONSOLE[oneBasedIndex-1];
	}

	public static boolean isShareableSkinId( String skinId ){
		return isKnownSkinId( skinId );
	}

	/** IDs accepted by GardenData.Stack, not the set of shareable skins. */
	public static boolean isKnownSkinId( String skinId ){
		if (skinId == null || HeroSkin.ELF_SUCCUBUS.equals(skinId)) return false;
		for (String id : CONSOLE) if (id.equals(skinId)) return true;
		return false;
	}

	/** 从奖池随机取一个皮肤 id（发码随机选码型用） */
	public static String randomSkinId(){
		return SKINS[ NONCE.nextInt( SKINS.length ) ];
	}

	public final String skinId;
	/** 发码时刻：epoch 秒 */
	public final long stamp;
	/** 发码人名字（空串 = 匿名） */
	public final String name;

	public SkinChestTrade( String skinId, String name ){
		this( skinId, nowSecond(), name );
	}

	private SkinChestTrade( String skinId, long stamp, String name ){
		this.skinId = skinId;
		this.stamp = stamp;
		this.name = name == null ? "" : name;
	}

	/** 现在几点（epoch 秒） */
	public static long nowSecond(){
		return System.currentTimeMillis() / 1000L;
	}

	/** 是否已过期：发码超过 90 秒即失效（未来 30 秒内容忍设备时钟误差） */
	public boolean expired(){
		long age = nowSecond() - stamp;
		return age > LIFE_SECONDS || age < -30;
	}

	/** 剩余有效秒数（用于提示「还剩 xx 秒」；已过期返回 0） */
	public int secondsLeft(){
		long left = LIFE_SECONDS - (nowSecond() - stamp);
		return (int)Math.max( 0, Math.min( LIFE_SECONDS, left ) );
	}

	public String encode(){
		int index = skinIndexOrMinusOne( skinId );
		if (index < 0) return null;
		byte[] b = new byte[SIZE];
		// [0,5) 发码时刻（40 位，大端）
		long t = stamp;
		for (int i = 4; i >= 0; i--){
			b[i] = (byte)(t & 0xFF);
			t >>= 8;
		}
		b[5] = (byte)index;
		int nonce = NONCE.nextInt();
		b[6] = (byte)(nonce >> 24);
		b[7] = (byte)(nonce >> 16);
		b[8] = (byte)(nonce >> 8);
		b[9] = (byte)nonce;
		SeedTrade.putName( b, NAME_OFF, name );
		int sum = SeedTrade.checksum( b, SIZE - 2 );
		b[SIZE - 2] = (byte)(sum >> 8);
		b[SIZE - 1] = (byte)sum;
		return SeedTrade.base32( SeedTrade.xor( b ) );
	}

	/** 解码：长度 / 字符表 / 校验 / 字段 / 预留段任何一项不对都返回 null，不抛异常 */
	public static SkinChestTrade decode( String code ){
		if (code == null){
			return null;
		}
		byte[] raw = SeedTrade.unbase32( code.trim(), SIZE );
		if (raw == null){
			return null;
		}
		SeedTrade.xor( raw );

		int stored = ((raw[SIZE - 2] & 0xFF) << 8) | (raw[SIZE - 1] & 0xFF);
		if (stored != SeedTrade.checksum( raw, SIZE - 2 )){
			return null;
		}
		long stamp = 0;
		for (int i = 0; i < 5; i++){
			stamp = (stamp << 8) | (raw[i] & 0xFF);
		}
		int idx = raw[5] & 0xFF;
		if (idx >= CONSOLE.length || !isKnownSkinId( CONSOLE[idx] )){
			return null;
		}
		for (int i = RESERVED_FROM; i < RESERVED_TO; i++){
			if ((raw[i] & 0xFF) != 0){
				return null;
			}
		}
		return new SkinChestTrade( CONSOLE[idx], stamp, SeedTrade.getName( raw, NAME_OFF ) );
	}

	private static int skinIndexOrMinusOne( String skinId ){
		if (!isKnownSkinId( skinId )){
			return -1;
		}
		for (int i = 0; i < CONSOLE.length; i++){
			if (CONSOLE[i].equals( skinId )){
				return i;
			}
		}
		return -1;
	}
}
