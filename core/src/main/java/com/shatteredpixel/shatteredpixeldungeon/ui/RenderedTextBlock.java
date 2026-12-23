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

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.Game;
import com.watabou.noosa.RenderedText;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;

public class RenderedTextBlock extends Component {

	private int maxWidth = Integer.MAX_VALUE;
	public int nLines;

	private static final RenderedText SPACE = new RenderedText();
	private static final RenderedText NEWLINE = new RenderedText();
	
	protected String text;
	protected String[] tokens = null;
	protected ArrayList<RenderedText> words = new ArrayList<>();
	protected boolean multiline = false;

	private int size;
	private float zoom;
	private int color = -1;
	/** 字形描边（默认开）；关闭后小字更清晰、不加粗 */
	private boolean border = true;
	
	private int hightlightColor = Window.TITLE_COLOR;
	private boolean highlightingEnabled = true;

	//灰色标记（~~...~~）：成长类武器未解锁条目的通用显示，灰色固定为 0x888888
	private static final int GRAY_COLOR = 0x888888;

	/**
	 * 词条挑战：内联颜色标记 {w/g/b/o/r:文本}（单 token 整词着色；w = 默认色不染色）。
	 * 用于词条数值按高低从 白/绿/蓝/橙/红 渐变着色。
	 */
	private static int tagColor(char tag){
		switch (tag){
			case 'w': return 0;          //白 = 默认色
			case 'g': return 0x55FF55;   //绿
			case 'b': return 0x55AAFF;   //蓝
			case 'o': return 0xFFA500;   //橙
			case 'r': return 0xFF5555;   //红
			default: return -1;
		}
	}

	public static final int LEFT_ALIGN = 1;
	public static final int CENTER_ALIGN = 2;
	public static final int RIGHT_ALIGN = 3;
	private int alignment = LEFT_ALIGN;
	
	public RenderedTextBlock(int size){
		this.size = size;
	}

	public RenderedTextBlock(String text, int size){
		this.size = size;
		text(text);
	}

	public void text(String text){
		this.text = text;

		if (text != null && !text.equals("")) {
			//内联色标 {w/g/b/o/r:文本}：分词前先解析并剥离花括号，
			//避免中文逐字拆分打散色标、也避免花括号/换行被并入同一个词导致字体缺字形
			buildTokensWithColors(text);
			build();
		}
	}

	//for manual text block splitting, a space between each word is assumed
	public void tokens(String... words){
		StringBuilder fullText = new StringBuilder();
		for (String word : words) {
			fullText.append(word);
		}
		text = fullText.toString();

		tokens = words;
		tokenColors = null;
		build();
	}

	/** 逐 token 的强制颜色（与 tokens 平行；null 表示本块无内联色标）。 */
	private int[] tokenColors = null;

	/** 解析内联色标 {x:文本} 后分词：花括号被剥离，逐 token 携带强制颜色（-1 表示无）。 */
	private void buildTokensWithColors(String src){
		ArrayList<String> toks = new ArrayList<>();
		ArrayList<Integer> cols = new ArrayList<>();
		int idx = 0;
		while (idx < src.length()){
			int open = src.indexOf('{', idx);
			if (open < 0){
				splitAppend(toks, cols, src.substring(idx), -1);
				break;
			}
			int close = src.indexOf('}', open);
			boolean valid = open + 2 < src.length() && src.charAt(open + 2) == ':' && close > open;
			int c = valid ? tagColor(src.charAt(open + 1)) : -1;
			if (c == -1){
				//非色标：'{' 及其前文按普通文本
				splitAppend(toks, cols, src.substring(idx, open + 1), -1);
				idx = open + 1;
			} else {
				if (open > idx) splitAppend(toks, cols, src.substring(idx, open), -1);
				splitAppend(toks, cols, src.substring(open + 3, close), c);
				idx = close + 1;
			}
		}
		tokens = toks.toArray(new String[0]);
		tokenColors = new int[toks.size()];
		for (int i = 0; i < toks.size(); i++) tokenColors[i] = cols.get(i);
	}

	private void splitAppend(ArrayList<String> toks, ArrayList<Integer> cols, String s, int color){
		if (s == null || s.isEmpty()) return;
		for (String t : Game.platform.splitforTextBlock(s, multiline)){
			toks.add(t);
			cols.add(color);
		}
	}

	public void text(String text, int maxWidth){
		this.maxWidth = maxWidth;
		multiline = true;
		text(text);
	}

	public String text(){
		return text;
	}

	public void maxWidth(int maxWidth){
		if (this.maxWidth != maxWidth){
			this.maxWidth = maxWidth;
			multiline = true;
			text(text);
		}
	}

	public int maxWidth(){
		return maxWidth;
	}

	private synchronized void build(){
		if (tokens == null) return;
		
		clear();
		words = new ArrayList<>();
		boolean highlighting = false;
		boolean gray = false;
		for (int ti = 0; ti < tokens.length; ti++){
			String str = tokens[ti];

			//if highlighting is enabled, '_' or '**' is used to toggle highlighting on or off
			// the actual symbols are not rendered
			if ((str.equals("_") || str.equals("**")) && highlightingEnabled){
				highlighting = !highlighting;
			} else if (str.equals("~~") && highlightingEnabled){
				//灰色标记：成长类武器未解锁条目的通用显示
				gray = !gray;
			} else if (str.equals("\n")){
				words.add(NEWLINE);
			} else if (str.equals(" ")){
				words.add(SPACE);
			} else {
				//内联色标已由 buildTokensWithColors 在分词前剥离；此处按 tokenColors 取强制颜色
				int forced = (tokenColors != null) ? tokenColors[ti] : -1;
				RenderedText word = new RenderedText(str, size, border);
				
				if (forced > 0) word.hardlight(forced);
				else if (forced == -1){
					if (gray) word.hardlight(GRAY_COLOR);
					else if (highlighting) word.hardlight(hightlightColor);
					else if (color != -1) word.hardlight(color);
				}
				word.scale.set(zoom);
				
				words.add(word);
				add(word);
				
				if (height < word.height()) height = word.height();
			}
		}
		layout();
	}

	public synchronized void zoom(float zoom){
		this.zoom = zoom;
		for (RenderedText word : words) {
			if (word != null) word.scale.set(zoom);
		}
		layout();
	}

	/** 关闭字形描边：任务界面等羊皮纸底上的小字用，避免描边把小字糊粗。 */
	public synchronized void border( boolean border ){
		if (this.border != border){
			this.border = border;
			build();
		}
	}

	public synchronized void hardlight(int color){
		this.color = color;
		for (RenderedText word : words) {
			if (word != null) word.hardlight( color );
		}
	}
	
	public synchronized void resetColor(){
		this.color = -1;
		for (RenderedText word : words) {
			if (word != null) word.resetColor();
		}
	}

	//逐字渐变着色：按字符顺序循环使用调色板中的颜色，实现彩色渐变文字效果
	public synchronized void setGradientColors(int[] palette){
		this.color = -1;
		if (palette == null || palette.length == 0) return;
		int idx = 0;
		for (RenderedText word : words) {
			if (word == null || word == SPACE || word == NEWLINE) continue;
			word.hardlight(palette[idx % palette.length]);
			idx++;
		}
	}
	
	public synchronized void alpha(float value){
		for (RenderedText word : words) {
			if (word != null) word.alpha( value );
		}
	}
	
	public synchronized void setHightlighting(boolean enabled){
		setHightlighting(enabled, Window.TITLE_COLOR);
	}
	
	public synchronized void setHightlighting(boolean enabled, int color){
		if (enabled != highlightingEnabled || color != hightlightColor) {
			hightlightColor = color;
			highlightingEnabled = enabled;
			build();
		}
	}

	public synchronized void invert(){
		if (words != null) {
			for (RenderedText word : words) {
				if (word != null) {
					word.ra = 0.77f;
					word.ga = 0.73f;
					word.ba = 0.62f;
					word.rm = -0.77f;
					word.gm = -0.73f;
					word.bm = -0.62f;
				}
			}
		}
	}

	public synchronized void align(int align){
		alignment = align;
		layout();
	}

	@Override
	protected synchronized void layout() {
		super.layout();
		float x = this.x;
		float y = this.y;
		float height = 0;
		nLines = 1;

		ArrayList<ArrayList<RenderedText>> lines = new ArrayList<>();
		ArrayList<RenderedText> curLine = new ArrayList<>();
		lines.add(curLine);

		width = 0;
		for (int i = 0; i < words.size(); i++){
			RenderedText word = words.get(i);
			if (word == SPACE){
				x += 1.667f;
			} else if (word == NEWLINE) {
				//newline
				y += height+2f;
				x = this.x;
				nLines++;
				curLine = new ArrayList<>();
				lines.add(curLine);
			} else {
				if (word.height() > height) height = word.height();

				float fullWidth = word.width();
				int j = i+1;

				//this is so that words split only by highlighting are still grouped in layout
				//Chinese/Japanese always render every character separately without spaces however
				while (Messages.lang() != Languages.CHI_SMPL && Messages.lang() != Languages.CHI_TRAD
						&& Messages.lang() != Languages.JAPANESE
						&& j < words.size() && words.get(j) != SPACE && words.get(j) != NEWLINE){
					fullWidth += words.get(j).width() - 0.667f;
					j++;
				}

				if ((x - this.x) + fullWidth - 0.001f > maxWidth && !curLine.isEmpty()){
					y += height+2f;
					x = this.x;
					nLines++;
					curLine = new ArrayList<>();
					lines.add(curLine);
				}

				word.x = x;
				word.y = y;
				PixelScene.align(word);
				x += word.width();
				curLine.add(word);

				if ((x - this.x) > width) width = (x - this.x);
				
				//Note that spacing currently doesn't factor in halfwidth and fullwidth characters
				//(e.g. Ideographic full stop)
				x -= 0.667f;

			}
		}
		this.height = (y - this.y) + height;

		if (alignment != LEFT_ALIGN){
			for (ArrayList<RenderedText> line : lines){
				if (line.size() == 0) continue;
				float lineWidth = line.get(line.size()-1).width() + line.get(line.size()-1).x - this.x;
				if (alignment == CENTER_ALIGN){
					for (RenderedText text : line){
						text.x += (width() - lineWidth)/2f;
						PixelScene.align(text);
					}
				} else if (alignment == RIGHT_ALIGN) {
					for (RenderedText text : line){
						text.x += width() - lineWidth;
						PixelScene.align(text);
					}
				}
			}
		}
	}
}
