package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;

import java.util.ArrayDeque;
import java.util.List;

/** Plays an imported poster sequence with bounded off-thread decoding and one GPU texture. */
final class PosterClip {
	private static final int BUFFER_SIZE = 6;
	private static final int START_BUFFER = 4;

	private final ArrayDeque<Pixmap> ready = new ArrayDeque<>();
	private final int frameCount;
	private final float frameDuration;
	private boolean closed;
	private boolean decodeComplete;
	private SmartTexture texture;
	private Pixmap textureKey;
	private int presented;
	private float elapsed;
	private boolean finished;

	PosterClip(List<FileHandle> frames, int fps) {
		frameCount = frames.size();
		frameDuration = 1f / fps;
		Thread decoder = new Thread(() -> decode(frames), "poster-decoder");
		decoder.setDaemon(true);
		decoder.start();
	}

	private void decode(List<FileHandle> files) {
		try {
			for (FileHandle file : files) {
				synchronized (this) {
					while (!closed && ready.size() >= BUFFER_SIZE) wait();
					if (closed) return;
				}
				Pixmap frame = new Pixmap(file);
				synchronized (this) {
					if (closed) {
						frame.dispose();
						return;
					}
					ready.addLast(frame);
				}
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		} catch (RuntimeException e) {
			Game.reportException(e);
		} finally {
			synchronized (this) {
				decodeComplete = true;
			}
		}
	}

	/** Called on the render thread. A late decode holds the current frame instead of skipping ahead. */
	SmartTexture update(float delta) {
		if (presented > 0) {
			elapsed = Math.min(elapsed + delta, 2 * frameDuration);
			if (elapsed < frameDuration) return texture;
		}

		Pixmap frame;
		synchronized (this) {
			if (presented == 0 && ready.size() < START_BUFFER && !decodeComplete) return null;
			frame = ready.pollFirst();
			if (frame != null) notifyAll();
			if (frame == null && (presented == frameCount || decodeComplete)) finished = true;
		}
		if (frame == null) return texture;

		if (texture == null) {
			texture = TextureCache.get(frame);
			textureKey = frame;
		} else {
			Pixmap previous = texture.bitmap;
			if (previous.getWidth() == frame.getWidth() && previous.getHeight() == frame.getHeight()
					&& previous.getFormat() == frame.getFormat()) {
				texture.bind();
				Gdx.gl.glTexSubImage2D(GL20.GL_TEXTURE_2D, 0, 0, 0, frame.getWidth(), frame.getHeight(),
						frame.getGLFormat(), frame.getGLType(), frame.getPixels());
				texture.bitmap = frame;
			} else {
				texture.bitmap(frame);
			}
			previous.dispose();
		}
		presented++;
		elapsed = Math.max(0, elapsed - frameDuration);
		return texture;
	}

	boolean isFinished() {
		return finished;
	}

	synchronized void close() {
		closed = true;
		notifyAll();
		while (!ready.isEmpty()) ready.removeFirst().dispose();
		if (textureKey != null) TextureCache.remove(textureKey);
		textureKey = null;
		texture = null;
	}
}
