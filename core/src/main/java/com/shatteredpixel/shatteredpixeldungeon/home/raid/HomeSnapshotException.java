/*
 * 家园进攻系统：快照编解码失败原因。
 */

package com.shatteredpixel.shatteredpixeldungeon.home.raid;

public class HomeSnapshotException extends Exception {

	public static final String BAD_MAGIC       = "BAD_MAGIC";
	public static final String BAD_FORMAT      = "BAD_FORMAT";
	public static final String BAD_CHECKSUM    = "BAD_CHECKSUM";
	public static final String BAD_PAYLOAD     = "BAD_PAYLOAD";

	public final String reason;

	public HomeSnapshotException( String reason ){
		super( reason );
		this.reason = reason;
	}

	public HomeSnapshotException( String reason, Throwable cause ){
		super( reason, cause );
		this.reason = reason;
	}
}
