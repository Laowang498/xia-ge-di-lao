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

package com.shatteredpixel.shatteredpixeldungeon.custom.seedfinder;

import java.util.List;

/**
 * 查种结果（数据结构与参照包《魔绫的像素地牢》custom.seedfinder.SeedResult 一致）。
 * <ul>
 *   <li>{@code fullLog}：整页日志文本（结果显示区直接展示它）</li>
 *   <li>{@code seedStr}：命中的种子代码</li>
 *   <li>{@code matchedInfo}：匹配摘要（“物品 → 第N层”）</li>
 *   <li>{@code success}：是否命中（决定是否弹“查找完成”窗口）</li>
 * </ul>
 */
public class SeedResult {

	public String fullLog;
	public String seedStr;
	public List<String> matchedInfo;
	public boolean success;

	/** 命中的具体种子值（long；未命中为 0）——供"继续找下一个"从该值 +1 续找。 */
	public long seedValue;

	public SeedResult(String fullLog, String seedStr, List<String> matchedInfo, boolean success) {
		this.fullLog = fullLog;
		this.seedStr = seedStr;
		this.matchedInfo = matchedInfo;
		this.success = success;
	}
}