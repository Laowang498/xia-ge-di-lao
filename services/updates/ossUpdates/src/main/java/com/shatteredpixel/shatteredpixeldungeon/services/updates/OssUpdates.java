/*
 * 虾哥地牢
 *
 * 通过阿里云 OSS 上的静态版本清单（update.json）检测游戏更新。
 * 清单中只有一个权威的最新版本号，与本地 Game.versionCode 做整数比较。
 * 断网、超时、数据异常一律按“已是最新”处理，不在游戏里弹错误提示。
 */

package com.shatteredpixel.shatteredpixeldungeon.services.updates;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Net;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.watabou.noosa.Game;
import com.watabou.utils.DeviceCompat;

import javax.net.ssl.SSLProtocolException;

public class OssUpdates extends UpdateService {

	// 版本清单地址，Bucket 名变更时只需修改这一行
	private static final String UPDATE_URL = "https://gengxing11.oss-cn-chengdu.aliyuncs.com/update.json";

	// 弱网下等待上限，超时按“已是最新”处理，不阻塞玩家
	private static final int TIMEOUT_MS = 5000;

	@Override
	public boolean supportsUpdatePrompts() {
		return true;
	}

	@Override
	public boolean supportsBetaChannel() {
		return false;
	}

	@Override
	public void checkForUpdate( boolean useMetered, boolean includeBetas, UpdateResultCallback callback ) {

		// 本地版本号读取失败时不做任何判断，避免所有玩家都被误报为有新版本
		if (Game.versionCode <= 0){
			callback.onNoUpdateFound();
			return;
		}

		//清单只有几百字节，移动数据下的流量可忽略，
		//因此不做“仅 WiFi 检查”的限制，避免大量用流量的玩家收不到更新提示

		Net.HttpRequest httpGet = new Net.HttpRequest(Net.HttpMethods.GET);
		// 时间戳参数用于绕开运营商与中间层对清单的缓存
		httpGet.setUrl(UPDATE_URL + "?t=" + System.currentTimeMillis());
		httpGet.setHeader("Cache-Control", "no-cache");
		httpGet.setTimeOut(TIMEOUT_MS);

		Gdx.net.sendHttpRequest(httpGet, new Net.HttpResponseListener() {
			@Override
			public void handleHttpResponse(Net.HttpResponse httpResponse) {
				try {
					//必须显式按 UTF-8 解码：部分平台默认编码（如中文 Windows 的 GBK）会把
					//响应里的中文解坏，甚至吞掉引号导致 JSON 结构损坏
					String body = new String(httpResponse.getResult(), "UTF-8");
					if (body == null || body.isEmpty()){
						callback.onNoUpdateFound();
						return;
					}

					JsonValue root = new JsonReader().parse(body);
					int latestVersion = root.getInt("versionCode", 0);

					// 数据异常，或本地已经是最新（相等或更新）时都不提示
					if (latestVersion <= Game.versionCode){
						callback.onNoUpdateFound();
						return;
					}

					// 只做通知，玩家在 QQ 群自行下载，下载地址可以为空
					String url = DeviceCompat.isAndroid()
							? root.getString("androidUrl", null)
							: root.getString("desktopUrl", null);

					AvailableUpdateData update = new AvailableUpdateData();
					update.versionCode = latestVersion;
					update.versionName = root.getString("versionName", null);
					update.desc = root.getString("notes", null);
					update.URL = url;

					callback.onUpdateAvailable(update);

				} catch (Exception e){
					Game.reportException( e );
					callback.onConnectionFailed();
				}
			}

			@Override
			public void failed(Throwable t) {
				// 老系统 TLS 握手失败时视为没有更新，避免每次进游戏都报错
				if (t instanceof SSLProtocolException){
					callback.onNoUpdateFound();
				} else {
					Game.reportException(t);
					callback.onConnectionFailed();
				}
			}

			@Override
			public void cancelled() {
				callback.onConnectionFailed();
			}
		});
	}

	@Override
	public void initializeUpdate(AvailableUpdateData update) {
		// 目前只做更新通知，玩家在 QQ 群下载；只有清单给了地址时才打开浏览器
		if (update.URL != null && !update.URL.isEmpty()){
			Game.platform.openURI( update.URL );
		}
	}

	@Override
	public boolean supportsReviews() {
		return false;
	}

	@Override
	public void initializeReview(ReviewResultCallback callback) {
		// 没有评价功能
		callback.onComplete();
	}

	@Override
	public void openReviewURI() {
		// 没有评价功能
	}
}
