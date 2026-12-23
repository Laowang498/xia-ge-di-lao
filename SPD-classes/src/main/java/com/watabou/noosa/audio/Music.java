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

package com.watabou.noosa.audio;

import com.badlogic.gdx.Gdx;
import com.watabou.noosa.Game;
import com.watabou.utils.Callback;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.MusicPack;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;

public enum Music {
	
	INSTANCE;
	
	private com.badlogic.gdx.audio.Music player;
	
	private String lastPlayed;
	private boolean looping;
	
	private boolean enabled = true;
	private float volume = 1f;

	private float fadeTime = -1f;
	private float fadeTotal = -1f;
	private Callback onFadeOut = null;

	String[] trackList;
	float[] trackChances;
	private final ArrayList<String> trackQueue = new ArrayList<>();
	private HashMap<String, com.badlogic.gdx.audio.Music> trackPlayers = new HashMap<>();
	boolean shuffle = false;
	
	public synchronized void play( String assetName, boolean looping ) {

		//iOS cannot play ogg, so we use an mp3 alternative instead
		if (assetName != null && DeviceCompat.isiOS()){
			assetName = assetName.replace(".ogg", ".mp3");
		}

		if (player != null && lastPlayed != null && lastPlayed.equals( assetName )) {
			player.setVolume(volumeWithFade());
			if (!isPlaying()){
				player.play();
			}
			return;
		}

		reset();

		lastPlayed = assetName;
		trackList = null;

		this.looping = looping;
		this.shuffle = false;

		if (!enabled || assetName == null) {
			return;
		}

		play(assetName, null);
	}

	public synchronized void playTracks( String[] tracks, float[] chances, boolean shuffle){

		if (tracks == null || tracks.length == 0 || tracks.length != chances.length){
			stop();
			return;
		}

		//iOS cannot play ogg, so we use an mp3 alternative instead
		if (tracks != null && DeviceCompat.isiOS()){
			for (int i = 0; i < tracks.length; i ++){
				tracks[i] = tracks[i].replace(".ogg", ".mp3");
			}
		}

		playTracksImpl( tracks, chances, shuffle );
	}

	private synchronized void playTracksImpl( String[] tracks, float[] chances, boolean shuffle ){

		if (player != null && this.trackList != null && tracks.length == trackList.length){

			//lists are considered the same if they are identical or merely shifted
			// e.g. the regular title theme and the victory theme are considered equivalent
			boolean sameList = false;
			for (int ofs = 0; ofs < tracks.length; ofs++){
				sameList = true;
				for (int j = 0; j < tracks.length; j++){
					int i = (j+ofs)%tracks.length;
					if (!tracks[i].equals(trackList[j]) || chances[i] != trackChances[j]){
						sameList = false;
						break;
					}
				}
				if (sameList) break;
			}

			if (sameList) {
				player.setVolume(volumeWithFade());
				if (!isPlaying()){
					player.play();
				}
				return;
			}
		}

		reset();

		lastPlayed = null;
		trackList = tracks;
		trackChances = chances;
		trackQueue.clear();

		for (int i = 0; i < trackList.length; i++){
			//create all the players we need pre-emptively, so they will be cached
			createPlayer(trackList[i]);
			if (Random.Float() < trackChances[i]){
				trackQueue.add(trackList[i]);
			}
		}

		this.looping = false;
		this.shuffle = shuffle;

		if (!enabled || trackQueue.isEmpty()){
			return;
		}

		play(trackQueue.remove(0), trackLooper);
	}

	public synchronized void fadeOut(float duration, Callback onComplete){
		if (fadeTotal == -1f) {
			fadeTotal = duration;
			fadeTime = 0f;
		} else {
			fadeTime = (fadeTime/fadeTotal) * duration;
			fadeTotal = duration;
		}
		onFadeOut = onComplete;
	}

	public synchronized void update(){
		if (fadeTotal > 0f && !paused){
			fadeTime += Game.elapsed;

			if (player != null) {
				player.setVolume(volumeWithFade());
			}

			if (fadeTime >= fadeTotal) {
				fadeTime = fadeTotal = -1f;
				if (onFadeOut != null){
					onFadeOut.call();
				}
			}
		}
	}

	private com.badlogic.gdx.audio.Music.OnCompletionListener trackLooper = new com.badlogic.gdx.audio.Music.OnCompletionListener() {
		@Override
		public void onCompletion(com.badlogic.gdx.audio.Music music) {
			//don't play the next track if we're currently in the middle of a fade
			if (fadeTotal == -1f) {
				playNextTrack(music);
			}
		}
	};

	private synchronized void playNextTrack(com.badlogic.gdx.audio.Music music){
		if (trackList == null || trackList.length == 0 || music != player || player.isLooping()){
			return;
		}

		Music.this.stop();

		if (trackQueue.isEmpty()) {
			for (int i = 0; i < trackList.length; i++) {
				if (Random.Float() < trackChances[i]) {
					trackQueue.add(trackList[i]);
				}
			}
			if (shuffle) Collections.shuffle(trackQueue);
		}

		if (!enabled || trackQueue.isEmpty()) {
			return;
		}

		play(trackQueue.remove(0), trackLooper);
	};

	private synchronized void play(String track, com.badlogic.gdx.audio.Music.OnCompletionListener listener){
		try {
			fadeTime = fadeTotal = -1;

			player = createPlayer(track);
			if (player == null){
				return;   //资源不可读：本次不放音乐，绝不往上抛（防"读取失败→崩游戏"）
			}
			player.setLooping(looping);
			player.setVolume(volumeWithFade());
			if (!paused) player.play();
			if (listener != null) {
				player.setOnCompletionListener(listener);
			} else {
				player.setOnCompletionListener(null);
			}
		} catch (Exception e){
			Game.reportException(e);
			player = null;
		}
	}

	public synchronized void end() {
		lastPlayed = null;
		trackList = null;
		stop();
	}

	private boolean paused = false;

	public synchronized boolean paused(){
		return paused;
	}

	public synchronized void pause() {
		paused = true;
		if (player != null) {
			player.pause();
		}
	}

	public synchronized void resume() {
		paused = false;
		if (player != null) {
			player.play();
			player.setLooping(looping);
		}
	}

	public synchronized void stop() {
		if (player != null) {
			player.stop();
			player = null;
		}
	}

	public synchronized void reset() {
		if (player != null) {
			player.stop();
			player = null;
		}
		for (com.badlogic.gdx.audio.Music cached : trackPlayers.values()){
			cached.dispose();
		}
		trackPlayers.clear();
	}

	private com.badlogic.gdx.audio.Music createPlayer(String asset){
		if (trackPlayers.containsKey(asset)){
			return trackPlayers.get(asset);
		} else {
			com.badlogic.gdx.files.FileHandle handle = playableHandle(asset);
			if (handle == null){
				return null;   //资源不可读：本次不放音乐，绝不往上抛（见 playableHandle 注释）
			}
			com.badlogic.gdx.audio.Music player = Gdx.audio.newMusic(handle);
			trackPlayers.put(asset, player);
			return player;
		}
	}

	//可播放句柄缓存 + 已知不可读资源（避免每次都重试昂贵的整体读取）
	private final HashMap<String, com.badlogic.gdx.files.FileHandle> playableHandles = new HashMap<>();
	private final HashSet<String> unreadableAssets = new HashSet<>();

	/**
	 * 桌面端：先把资源**从 jar 整体读出并落成临时文件**，再交给 libGDX 播放；其余平台原样返回。
	 *
	 * 背景（2026-10-18 实测崩溃，崩溃日志：Error reading OGG / Error during Vorbis decoding /
	 * EOFException: Unexpected end of ZLIB input stream）：
	 * libGDX 的 OpenALMusic 是**流式解码**，桌面版直接从 jar（ZipFile）里流式读取 OGG；
	 * 一旦游戏运行期间 dist 里的 jar 被打包/覆盖（本项目常规出包行为），后续读取就会读到
	 * 截断/错位的字节，异常在 **libGDX 自己的音频循环**里抛出 → 本类无法 catch → 整个进程崩掉。
	 *
	 * 现改为两步：①在**本类里**（可 catch 的位置）把 OGG 整体读出来，失败就降级为"本次不放音乐"；
	 * ②写入临时文件后交给 libGDX —— 播放只依赖这个稳定文件，之后 jar 再怎么被替换都不影响正在播放的音乐。
	 */
	private com.badlogic.gdx.files.FileHandle playableHandle(String asset){
		if (asset == null){
			return null;
		}

		//资源包优先：只有已安装且在白名单内的曲目才会命中本地文件
		com.badlogic.gdx.files.FileHandle packed = MusicPack.resolve( asset );
		if (packed != null){
			playableHandles.put( asset, packed );
			return packed;
		}

		//未安装资源包：回退到对应章节的原版曲目（无映射则保持原路径）
		String fallback = MusicPack.fallback( asset );
		if (fallback != null){
			asset = fallback;
		}

		if (!DeviceCompat.isDesktop()){
			return Gdx.files.internal(asset);
		}
		if (unreadableAssets.contains(asset)){
			return null;   //之前已确认读不出来，本次直接跳过（不重复尝试）
		}
		com.badlogic.gdx.files.FileHandle ready = playableHandles.get(asset);
		if (ready != null && ready.exists()){
			return ready;
		}

		byte[] bytes;
		try {
			bytes = Gdx.files.internal(asset).readBytes();   //损坏/截断会在这里抛出，可被捕获
		} catch (Throwable t){
			unreadableAssets.add(asset);
			Game.reportException(t);
			if (Gdx.app != null){
				Gdx.app.error("Music", "音乐资源读取失败，本次跳过播放：" + asset);
			}
			return null;
		}

		try {
			java.io.File dir = new java.io.File(System.getProperty("java.io.tmpdir"), "xiaoge_music_cache");
			if (!dir.exists()){
				//noinspection ResultOfMethodCallIgnored
				dir.mkdirs();
			}
			java.io.File out = new java.io.File(dir, asset.replace('/', '_').replace('\\', '_'));
			java.io.FileOutputStream fos = new java.io.FileOutputStream(out);
			try {
				fos.write(bytes);
			} finally {
				fos.close();
			}
			out.deleteOnExit();   //临时文件随 JVM 退出自动清理
			com.badlogic.gdx.files.FileHandle handle = new com.badlogic.gdx.files.FileHandle(out);
			playableHandles.put(asset, handle);
			return handle;
		} catch (Throwable t){
			//临时文件写不进去（无写权限等）→ 退回旧的流式方式，行为与改动前完全一致
			Game.reportException(t);
			return Gdx.files.internal(asset);
		}
	}

	public synchronized void volume( float value ) {
		volume = value;
		if (player != null) {
			player.setVolume( volumeWithFade() );
		}
	}

	private synchronized float volumeWithFade(){
		if (fadeTotal > 0f){
			return Math.max(0, volume * ((fadeTotal - fadeTime) / fadeTotal));
		} else {
			return volume;
		}
	}
	
	public synchronized boolean isPlaying() {
		return player != null && player.isPlaying();
	}
	
	public synchronized void enable( boolean value ) {
		enabled = value;
		if (isPlaying() && !value) {
			stop();
		} else
		if (!isPlaying() && value) {
			if (trackList != null){
				playTracks(trackList, trackChances, shuffle);
			} else if (lastPlayed != null) {
				play(lastPlayed, looping);
			}
		}
	}
	
	public synchronized boolean isEnabled() {
		return enabled;
	}
	
}
