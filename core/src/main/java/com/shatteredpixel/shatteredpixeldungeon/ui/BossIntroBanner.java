package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.input.GameAction;
import com.watabou.input.KeyBindings;
import com.watabou.input.KeyEvent;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.SkinnedBlock;
import com.watabou.utils.AdvancedArtPack;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;
import com.watabou.utils.Signal;

/** Screen-space comic cut-in. Never mutates the live CharSprite, camera or world effects. */
public final class BossIntroBanner extends Group {

	private static final float BASE_SECONDS = 2.30f;
	private static final float HD_SECONDS = 1.30f;
	private final BossIntro.Ticket ticket;
	private final SkinnedBlock shade, screenTop, screenBottom, cut, edge1, edge2, slit, spine, plate, plateTop, plateBottom;
	private final SkinnedBlock[] sparks = new SkinnedBlock[30];
	private final SkinnedBlock[] pupils = new SkinnedBlock[18];
	private final RenderedTextBlock name, caption, skip;
	private final PointerArea blocker;
	private final Signal.Listener<KeyEvent> keyBlocker;
	private final Image boss, crop, hd, hdBody;
	private final SmartTexture hdTexture, hdActorTexture;
	private final SkinnedBlock[] depth = new SkinnedBlock[26];
	private final float x, y, w, h, cx, cy, viewW, viewH;
	private float t;
	private boolean done, skipRequested;

	public BossIntroBanner(BossIntro.Ticket ticket) {
		this.ticket = ticket;
		camera = PixelScene.uiCamera;
		viewW = camera.width;
		viewH = camera.height;
		RectF safe = Game.platform.getSafeInsets(PlatformSupport.INSET_ALL).scale(1f / camera.zoom);
		x = safe.left + 4;
		y = safe.top + 3;
		w = Math.max(70, viewW - x - safe.right - 4);
		h = Math.max(84, viewH - y - safe.bottom - 3);
		cx = x + w/2;
		cy = y + .45f*h;
		shade = block(0xff100610);
		screenTop = block(0xFF9a634d);
		screenBottom = block(0xFF9a634d);
		int accent = 0xff000000 | ticket.kind.color;
		for (int i = 0; i < pupils.length; i++) pupils[i] = block(accent);
		cut = block(0xff221224);
		boss = detachedImage(false);
		crop = detachedImage(true);
		if (boss != null) add(boss);
		if (crop != null) add(crop);
		edge1 = block(accent);
		edge2 = block(accent);
		slit = block(0xffffd4a5);
		spine = block(accent);
		for (int i = 0; i < sparks.length; i++) sparks[i] = block((i%4==0) ? 0xffffd594 : accent);
		plate = block(0xff150c17);
		plateTop = block(accent);
		plateBottom = block(accent);

		// Scene and character use separately verified files. Partial asset sets are base-only.
		SmartTexture sceneTexture = artTexture(AdvancedArtPack.reviewedBossFile("boss_" + ticket.kind.key + ".png"),640,360);
		SmartTexture actorTexture = artTexture(AdvancedArtPack.reviewedBossFile("boss_" + ticket.kind.key + "_actor.png"),864,144);
		if (sceneTexture == null || actorTexture == null) {
			if (sceneTexture != null) sceneTexture.delete();
			if (actorTexture != null) actorTexture.delete();
			sceneTexture = actorTexture = null;
		}
		hdTexture = sceneTexture;
		hdActorTexture = actorTexture;
		if (hdTexture != null) {
			hd = new Image(hdTexture);
			hd.camera = camera;
			add(hd);
			hdBody = new Image(hdActorTexture,0,0,144,144);
			hdBody.camera = camera;
			add(hdBody);
			for (int i=0;i<depth.length;i++) depth[i]=block(i%4==0 ? 0xffffd594 : accent);
		} else {
			hd = hdBody = null;
		}
		name = PixelScene.renderTextBlock(ticket.kind == BossIntro.Kind.JUSTICE
				? Messages.get(this,"squad") : ticket.boss.name(), w > 235 ? 19 : 13);
		name.maxWidth(Math.max(44,(int)(.87f*w)));
		name.hardlight(0xffe6d4);
		add(name);
		caption = PixelScene.renderTextBlock(Messages.get(this,"encounter"), 7);
		caption.hardlight(ticket.kind.color);
		add(caption);
		skip = PixelScene.renderTextBlock(Messages.get(this,"skip"), 6);
		skip.hardlight(0xc2a8ac);
		skip.setPos(x+w-skip.width()-2,y+h-skip.height()-3);
		add(skip);
		apply(0);
		blocker = new PointerArea(0, 0, viewW, viewH) {
			@Override public boolean onSignal(PointerEvent event) {
				super.onSignal(event);
				return true;
			}
			@Override protected void onClick(PointerEvent event) { skipRequested = true; }
		};
		blocker.camera = camera;
		add(blocker);
		keyBlocker = event -> {
			if (!event.pressed && KeyBindings.getActionForKey(event) == GameAction.BACK) skipRequested = true;
			return true;
		};
		KeyEvent.addKeyListener(keyBlocker);
	}

	private SmartTexture artTexture(FileHandle file, int width, int height) {
		if (file == null) return null;
		Pixmap pix = null;
		try {
			pix = new Pixmap(file);
			if (pix.getWidth()!=width || pix.getHeight()!=height) {
				pix.dispose();
				return null;
			}
			return new SmartTexture(pix);
		} catch (RuntimeException e) {
			if (pix != null) pix.dispose();
			return null;
		}
	}

	private Image detachedImage(boolean face) {
		if (ticket.boss.sprite == null || ticket.boss.sprite.texture == null) return null;
		Image original = ticket.boss.sprite;
		Image result = new Image(original.texture);
		RectF frame = original.frame();
		if (face) {
			float fw = frame.width(), fh = frame.height();
			float dx = ticket.kind == BossIntro.Kind.HUYIN ? .31f : .11f;
			float dy = ticket.kind == BossIntro.Kind.HUYIN ? .13f : .07f;
			float ht = ticket.kind == BossIntro.Kind.HUYIN ? .28f : .51f;
			frame.set(frame.left+dx*fw, frame.top+dy*fh, frame.right-dx*fw, frame.top+(dy+ht)*fh);
		}
		result.frame(frame);
		result.flipHorizontal = original.flipHorizontal;
		result.camera = camera;
		return result;
	}

	private SkinnedBlock block(int tint) {
		SkinnedBlock block = new SkinnedBlock(1, 1, TextureCache.createSolid(tint));
		block.camera = camera;
		add(block);
		return block;
	}

	private static float blend(float t, float a, float b) {
		float p = Math.max(0, Math.min(1, (t-a)/(b-a)));
		return p*p*(3-2*p);
	}

	private static void rect(SkinnedBlock block, float x, float y, float width, float height, float alpha, float angle) {
		block.visible = alpha > .009f && width > .01f && height > .01f;
		if (!block.visible) return;
		if (Math.abs(block.width-width) > .01f || Math.abs(block.height-height) > .01f) block.size(width,height);
		block.x = x;
		block.y = y;
		block.alpha(Math.max(0,Math.min(1,alpha)));
		block.angle = angle;
	}

	private static void picture(Image image, float x, float y, float limitWidth, float limitHeight, float opacity) {
		if (image == null) return;
		image.visible = opacity > .009f;
		if (!image.visible) return;
		float fit = Math.min(limitWidth / image.width, limitHeight / image.height);
		image.scale.set(fit);
		image.x = x - image.width()*0.5f;
		image.y = y - image.height()*0.5f;
		image.alpha(opacity);
	}

	private void apply(float time) {
		float hdTime = hd == null ? 0 : HD_SECONDS;
		float p = time - hdTime;
		boolean extended = p < 0;
		float start = blend(p,0,.14f);
		float out = 1-blend(p,2.11f,BASE_SECONDS);
		float unveil = blend(p,1.02f,1.31f);
		float over = extended ? 1 : Math.max(start,unveil)*out;
		rect(shade,0,0,viewW,viewH,extended ? .89f : (.76f-.33f*unveil)*over,0);
		rect(screenTop,x,y,w,1,over*.54f,0);
		rect(screenBottom,x,y+h-1,w,1,over*.54f,0);

		if (hd != null) extendedScene(time, extended);
		if (boss != null && ticket.boss.sprite != null && boss.texture == ticket.boss.sprite.texture) {
			// Reading the in-world animation frame does not touch its playback or scale.
			RectF next = ticket.boss.sprite.frame();
			RectF prev = boss.frame();
			if (next.left!=prev.left || next.top!=prev.top || next.right!=prev.right || next.bottom!=prev.bottom) {
				boss.frame(next);
			}
		}

		float eyes = extended ? 0 : blend(p,.02f,.22f)*(1-blend(p,.29f,.46f));
		for (int i = 0; i < pupils.length; i++) {
			int pair = i/2;
			float ex = x+w*(.075f+((pair*41)%89)/101f);
			float ey = y+h*(.15f+((pair*27)%67)/91f);
			float blink = .39f+.61f*(float)Math.abs(Math.sin(p*28+pair*2.6f));
			rect(pupils[i],ex+(i%2)*6,ey,4.5f,(.6f+2f*blink)*eyes,eyes*(.47f+blink*.32f),i%2==0?19:-19);
		}

		float strip = extended ? 0 : blend(p,.36f,.53f)*(1-blend(p,.79f,.98f));
		float stripH = Math.min(h*.31f,w*.34f);
		float stripX = x-w*.02f;
		float stripY = cy-stripH*strip/2+w*.044f;
		rect(cut,stripX,stripY,w*1.10f,stripH*strip,.97f,-5);
		rect(edge1,stripX,stripY,w*1.10f,1.15f,strip,-5);
		rect(edge2,stripX,stripY+stripH*strip,w*1.10f,1.15f,strip,-5);
		picture(crop,cx+(1-blend(p,.36f,.77f))*w*.04f,cy,w*.7f,stripH*.93f*strip,strip);
		float flash = extended ? 0 : blend(p,.87f,.96f)*(1-blend(p,.976f,1.10f));
		rect(slit,x+w*.05f,cy+w*.035f,w*.90f,1+3*flash,flash,-5);
		rect(spine,cx-1,cy-17*flash,2,34*flash,flash*.78f,22);

		for (int i = 0; i < sparks.length; i++) {
			float t0=p-(.82f+(i%9)*.018f);
			float r = Math.max(0,t0)*(w*.52f+i*1.25f);
			float phi = i*2.3999632f;
			float opacity = extended ? 0 : blend(t0,0,.09f)*(1-blend(t0,.28f,.85f));
			rect(sparks[i],cx+(float)Math.cos(phi)*r,cy+(float)Math.sin(phi)*r*.56f,
					2+i%8, i%4==0?2:1, opacity*.79f,(float)Math.toDegrees(phi));
		}

		float titleAlpha=extended ? 0 : blend(p,1.18f,1.48f)*out;
		float cardY=y+h*.75f - (1-titleAlpha)*-8;
		picture(boss,cx,y+h*.462f - (1-unveil)*5, w*.56f,h*.53f,unveil*out);
		rect(plate,x+w*.061f,cardY-2,w*.878f,name.height()+8,.83f*titleAlpha,0);
		rect(plateTop,x+w*.061f,cardY-2,w*.878f,1,titleAlpha*.84f,0);
		rect(plateBottom,x+w*.09f,cardY+name.height()+5,w*.82f,1,titleAlpha*.67f,0);
		name.setPos(cx-name.width()/2,cardY+2);
		name.visible=titleAlpha>0;
		name.alpha(titleAlpha);
		caption.setPos(cx-caption.width()/2,cardY-caption.height()-6);
		caption.visible=name.visible;
		caption.alpha(titleAlpha);
		skip.alpha(.77f*over);
	}

	// Distinct stage accents use ambient, ritual, mechanical, icy, crystalline and eldritch shapes.
	private int atmosphere() {
		switch (ticket.kind) {
			case GOO: case GIANT_SLIME: case FUNGAL_CORE: return 0; // motes drawn into a pool
			case TENGU: case JUSTICE: case DWARF_KING: return 1; // banners/slashing paper
			case RZB: case MECHA: case DM300: case VAULT_GUARD: return 2; // narrow moving scanners
			case TIME_LORD: case VAULT_ELEMENTAL: case PUCCI: return 3; // rotating time/rune ticks
			case BIGFOOT: case GNOLL_GEOMANCER: return 4; // slopes of blizzard/grit
			case CRYSTAL_SPIRE: case QUEST_SPIRE: case CRYSTAL_VANGUARD: return 5;
			default: return 6; // eyes and petals rise around the ritual chamber
		}
	}

	private void extendedScene(float time, boolean show) {
		float arrive = blend(time,.06f,.80f);
		float end = 1-blend(time,1.04f,HD_SECONDS);
		float wait = blend(time,.3f,.64f);
		float amount = show ? end*(.14f+.86f*arrive) : 0;
		float maxFrame = Math.min(h*.66f,w*.60f);
		float f = (ticket.kind.ordinal()%3 - 1);
		// Offset layers travel different distances during a dolly. Actor holds briefly before the cut.
		picture(hd,cx+(.52f-arrive)*w*.105f*f,cy+(.42f-arrive)*h*.10f,w*(.89f+.11f*arrive),h*.72f,amount);
		int pose = Math.max(0,Math.min(5,(int)(blend(time,.08f,1.03f)*6)));
		hdBody.frame(pose*144,0,144,144);
		picture(hdBody,cx-f*w*.118f*(1-wait),cy+maxFrame*.16f*(1-wait),w*.58f,
				maxFrame*(.74f+.26f*wait),show ? end*blend(time,.04f,.50f) : 0);
		int motion = atmosphere();
		for (int i=0;i<depth.length;i++) {
			float q=(i+1f)/depth.length;
			float a = 0.64f*i+time*(1.35f+ticket.kind.ordinal()%3*.17f);
			float aX=cx, aY=cy, len=3, lengthY=1, angle=0;
			float draw = amount*(.24f+.38f*wait);
			switch (motion) {
				case 0:
					aX=cx+(float)Math.cos(a)*(w*.35f*(1-wait)+q*29);
					aY=cy+q*27-(float)Math.sin(a)*h*.13f;
					len=1+q*5; lengthY=len*.65f; break;
				case 1:
					aX=x+((q+.25f*time)%1)*w;
					aY=cy+(i%2==0?1:-1)*h*(.05f+q*.25f);
					angle=-23+q*18; len=4+q*20; break;
				case 2:
					aX=x+w*(.12f+q*.76f);
					aY=cy+h*.19f*(float)Math.sin(a*.3f)+q*8;
					len=i%4==0?33:5; angle=-4+q*8; lengthY=i%4==0?1:2; break;
				case 3:
					aX=cx+(float)Math.cos(a)*(w*.18f+q*22);
					aY=cy+(float)Math.sin(a)*(maxFrame*.43f+q*10);
					angle=(float)Math.toDegrees(a)+90; len=2+q*8; break;
				case 4:
					aX=x+((q+.31f*time)%1)*w;
					aY=cy+(.25f-((q*3+.25f*time)%1)*.50f)*h;
					len=4+q*19; angle=15+q*8; break;
				case 5:
					aX=cx+(float)Math.sin(a)*(w*.23f+q*23)*(.68f+.32f*wait);
					aY=cy+(q-.5f)*h*.46f;
					angle=58+(i%4)*18; len=3+q*12; lengthY=2; break;
				default:
					aX=cx+(i%2==0?1:-1)*w*(.17f+q*.27f);
					aY=cy+(q-.50f)*h*.55f-time*9;
					angle=26*(float)Math.sin(a); len=2+q*9; lengthY=1.5f+q; break;
			}
			if (aX+len>x+w || aX<x || aY<y || aY+lengthY>y+h) draw=0;
			rect(depth[i],aX,aY,len,lengthY,draw,angle);
		}
	}

	@Override public void update() {
		super.update();
		if (done) return;
		if (skipRequested || BossIntro.ticket() != ticket) {
			end();
			return;
		}
		float speed = (ticket.kind == BossIntro.Kind.PUCCI && !SPDSettings.snowfieldAnimSpeed()) ? 0.62f : 1f;
		t += Math.min(.09f, Gdx.graphics.getDeltaTime()) * speed;
		if (t >= BASE_SECONDS + (hd == null ? 0 : HD_SECONDS)) {
			end();
		} else {
			apply(t);
		}
	}

	public void end() {
		if (done) return;
		done = true;
		blocker.active = false;
		BossIntro.finish(ticket);
		killAndErase();
		destroy();
	}

	@Override public void destroy() {
		KeyEvent.removeKeyListener(keyBlocker);
		if (hdTexture != null && hdTexture.bitmap != null) hdTexture.delete();
		if (hdActorTexture != null && hdActorTexture.bitmap != null) hdActorTexture.delete();
		BossIntro.finish(ticket);
		super.destroy();
	}

	public boolean ended() { return done; }
}
