/*
 * 家园进攻系统：本机进攻档案（家园名 + 改名时刻）。
 *
 * 家园名独立于玩家昵称（对齐文档 2.1）：2~8 字，全服唯一由服务器裁决；
 * 本机只缓存最后一次成功抢占的名字，用于离线模式和 UI 展示。
 * 存储：raid/profile.txt（名字、改名毫秒时间戳、设备码，兼容旧两行）。
 */

package com.shatteredpixel.shatteredpixeldungeon.home.raid;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;

public final class RaidProfile {

	private RaidProfile(){}

	public static final int NAME_MIN = 2;
	public static final int NAME_MAX = 8;
	public static final long RENAME_COOLDOWN_MS = 7L * 24L * 60L * 60L * 1000L;

	private static final String FILE = "raid/profile.txt";

	private static String loadedOwner;
	private static long revision;

	/** 请求发出时记录本机档案版本，过期响应不得改写当前名字。 */
	static long revision(){
		load();
		return revision;
	}
	private static String name = "";
	private static long renameAt;

	public static String name(){
		load();
		return name;
	}

	public static long renameAt(){
		load();
		return renameAt;
	}

	/** 名字是否合法：2~8 个字（按码点），不含控制字符与 '|'。 */
	public static boolean valid( String n ){
		if (n == null) return false;
		String s = n.trim();
		int count = s.codePointCount( 0, s.length() );
		if (count < NAME_MIN || count > NAME_MAX) return false;
		for (int i = 0; i < s.length(); ){
			int cp = s.codePointAt( i );
			i += Character.charCount( cp );
			if (cp == '|' || Character.isISOControl( cp )) return false;
		}
		return true;
	}

	/** 规范化（trim + 去掉控制字符与 '|'，按码点截到 8 字）。 */
	public static String sanitize( String n ){
		if (n == null) return "";
		String s = n.trim();
		StringBuilder sb = new StringBuilder();
		int count = 0;
		for (int i = 0; i < s.length() && count < NAME_MAX; ){
			int cp = s.codePointAt( i );
			i += Character.charCount( cp );
			if (cp == '|' || Character.isISOControl( cp )) continue;
			sb.appendCodePoint( cp );
			count++;
		}
		return sb.toString();
	}

	/** 服务器确认成功后落盘（离线模式也走这里）。无名玩家首次命名不记改名冷却；已有名字改为新名才进入 7 天冷却。 */
	public static void set( String newName, long now ){
		if (!valid( newName )) return;
		load();
		String trimmed = newName.trim();
		boolean hadName = valid( name );
		boolean changed = hadName && !name.equals( trimmed );
		name = trimmed;
		if (changed){
			renameAt = now;
		} else if (!hadName){
			renameAt = 0;
		}
		save();
	}

	/**
	 * 沿用服务器上已存在的家园名（本机档案丢失/被清空，但服务器仍有注册记录时）。
	 * 只做本地缓存恢复，不发起改名；{@code renameAt} 用于保留服务器侧的改名冷却。
	 */
	public static void adopt( String existingName, long existingRenameAt ){
		if (!valid( existingName )) return;
		String s = existingName.trim();
		load();
		name = s;
		renameAt = Math.max( 0, existingRenameAt );
		save();
	}

	/** 只在服务器明确返回 NEED_NAME 且本地版本未改变时清除失效的登记。 */
	public static void clear(){
		load();
		revision++;
		name = "";
		renameAt = 0;
		try {
			Gdx.files.local( FILE ).delete();
		} catch (RuntimeException ignored){
			//删不掉也不影响本次会话（内存已清空）
		}
	}

	/** 本机缓存是否仍在改名冷却内。 */
	public static long renameRemainMs( long now ){
		load();
		// 没有有效家园名时不存在「改名」，不能因为残留时间戳卡住首次取名。
		if (!valid( name ) || renameAt <= 0) return 0;
		// 手机系统时间被调快过（或存的是服务器时间戳而本机时钟偏慢）时 renameAt 会落在未来，
		// 直接算冷却会把玩家永久锁死（提示「还需 N 天」且 N 永不变小）。本机不拦，交给服务器裁决。
		if (renameAt > now) return 0;
		long remain = renameAt + RENAME_COOLDOWN_MS - now;
		return Math.max( 0, remain );
	}

	private static void load(){
		String owner = GardenData.deviceId();
		if (owner.equals( loadedOwner )) return;
		loadedOwner = owner;
		revision++;
		name = "";
		renameAt = 0;
		try {
			FileHandle f = Gdx.files.local( FILE );
			if (!f.exists()) return;
			String[] lines = f.readString( "UTF-8" ).split( "\\r?\\n" );
			if (lines.length < 2 || !valid( lines[0] )) return;
			if (lines.length >= 3 && !owner.equals( lines[2] )) return;
			long at = Long.parseLong( lines[1].trim() );
			name = lines[0].trim();
			renameAt = Math.max( 0L, at );
			if (lines.length == 2 && !owner.isEmpty()) save();
		} catch (RuntimeException ignored){
			// 损坏的档案按未登记处理，等待服务器恢复。
		}
	}

	private static void save(){
		revision++;
		try {
			FileHandle f = Gdx.files.local( FILE );
			f.parent().mkdirs();
			f.writeString( name + "\n" + renameAt + "\n" + loadedOwner, false, "UTF-8" );
		} catch (RuntimeException ignored){
			//落盘失败下次再写
		}
	}
}
