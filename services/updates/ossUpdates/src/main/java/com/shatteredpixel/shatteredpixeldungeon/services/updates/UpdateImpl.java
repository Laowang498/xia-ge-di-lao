/*
 * 虾哥地牢
 *
 * 把 OSS 版本检测服务注册给游戏本体使用。
 */

package com.shatteredpixel.shatteredpixeldungeon.services.updates;

public class UpdateImpl {

	private static UpdateService updateChecker = new OssUpdates();

	public static UpdateService getUpdateService(){
		return updateChecker;
	}

	public static boolean supportsUpdates(){
		return true;
	}

}
