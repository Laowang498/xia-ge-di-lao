/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 木偶参数设置窗：设置防御值 / 魔抗值 / 元素抗性。
 * - 防御值、魔抗值：输入「最小-最大」，例如 "1-5"；
 * - 元素抗性：输入单个百分比（0~100）。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WoodenPuppet;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.ArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class WndPuppetStats extends WndTextInput {

	public static final int TYPE_DEF  = 0;
	public static final int TYPE_MR   = 1;
	public static final int TYPE_ELEM = 2;

	private static final Pattern NUMBER = Pattern.compile( "\\d+" );
	private static final int MAX_VALUE = 10000;

	private final WoodenPuppet puppet;
	private final int type;

	public WndPuppetStats( WoodenPuppet puppet, int type ) {
		super( Messages.get( WndPuppetStats.class, "title_" + key( type ) ),
				Messages.get( WndPuppetStats.class, "body_" + key( type ) ),
				initial( puppet, type ),
				12, false,
				Messages.get( WndPuppetStats.class, "confirm" ),
				Messages.get( WndPuppetStats.class, "cancel" ) );

		this.puppet = puppet;
		this.type = type;
	}

	private static String key( int type ) {
		switch (type) {
			case TYPE_DEF: return "def";
			case TYPE_MR:  return "mr";
			default:       return "elem";
		}
	}

	private static String initial( WoodenPuppet p, int type ) {
		switch (type) {
			case TYPE_DEF: return p.drMin + "-" + p.drMax;
			case TYPE_MR:  return p.mrMin + "-" + p.mrMax;
			default:       return Integer.toString( p.elemResistPct );
		}
	}

	@Override
	public void onSelect( boolean positive, String text ) {
		if (!positive || puppet == null) return;

		if (type == TYPE_ELEM) {
			int v = firstNumber( text );
			if (v < 0) {
				GLog.w( Messages.get( WndPuppetStats.class, "bad_input" ) );
				return;
			}
			puppet.elemResistPct = Math.min( 100, v );

		} else {
			int[] range = parseRange( text );
			if (range == null) {
				GLog.w( Messages.get( WndPuppetStats.class, "bad_input" ) );
				return;
			}
			if (type == TYPE_DEF) {
				puppet.drMin = range[0];
				puppet.drMax = range[1];
			} else {
				puppet.mrMin = range[0];
				puppet.mrMax = range[1];
			}
		}

		GLog.i( Messages.get( WndPuppetStats.class, "saved" ) );
	}

	private static int firstNumber( String s ) {
		if (s == null) return -1;
		Matcher m = NUMBER.matcher( s );
		if (!m.find()) return -1;
		return clamp( parse( m.group() ) );
	}

	/** 解析「最小-最大」；只给一个数字时最小值=最大值。 */
	private static int[] parseRange( String s ) {
		if (s == null) return null;
		Matcher m = NUMBER.matcher( s );
		ArrayList<Integer> nums = new ArrayList<>();
		while (m.find()) {
			nums.add( clamp( parse( m.group() ) ) );
		}
		if (nums.isEmpty()) return null;

		int a = nums.get( 0 );
		int b = nums.size() > 1 ? nums.get( 1 ) : a;
		if (a > b) { int t = a; a = b; b = t; }
		return new int[]{ a, b };
	}

	private static int parse( String s ) {
		try {
			return Integer.parseInt( s );
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	private static int clamp( int v ) {
		return Math.max( 0, Math.min( MAX_VALUE, v ) );
	}
}