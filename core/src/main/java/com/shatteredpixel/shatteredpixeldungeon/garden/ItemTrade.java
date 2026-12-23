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
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.shatteredpixel.shatteredpixeldungeon.garden;

/**
 * 道具分享码（2026-10-08 新增；2026-10-11 礼物系统加名字）：把一件花园道具 + 数量编成 <b>64 字符</b>的公开码。
 * <p>
 * <b>明码 40 字节 = 64 个字符</b>：发码时间(3) + 道具序号(1) + 数量(1) + 随机位(4)
 * + 名字(20) + 预留(9) + 校验(2)。40 字节正好 320 位 = 64×5，没有填充位，一个码只有唯一一种写法。
 * <p>
 * <b>和别的码怎么区分</b>：只看长度——种子码 48 / 56 字符、箱子码 96 字符、道具码 64 字符，互不重叠。
 * <p>
 * 有效期、去重、剪贴板那套和种子码完全一致（{@link SeedTrade#fresh(int)}）；
 * 道具码是公开码（没有收件人），谁拿到都能收。发码人名字随码带走（见 {@link #name}）。
 */
public class ItemTrade {

	/** 每次生成现取的随机位（4 字节，防止「同输入同码」便于去重表堵第二次） */
	private static final java.util.Random NONCE = new java.util.Random();

	/** 明码字节数：64 字符 */
	private static final int SIZE = 40;
	/** 名字字段偏移（随机位之后） */
	private static final int NAME_OFF = 9;
	/** 预留段 [29, 38)：必须全 0，保证同一份东西只有一种写法（防绕过去重表） */
	private static final int RESERVED_FROM = 29, RESERVED_TO = 38;

	public final GardenItem item;
	public final int count;
	/** 发码时刻：{@link SeedTrade#nowHour()} 口径（码里占 3 字节） */
	public final int stamp;
	/** 发码人名字（2026-10-11 礼物系统）：空串 = 匿名 */
	public final String name;

	public ItemTrade( GardenItem item, int count, String name ){
		this( item, count, SeedTrade.nowHour(), name );
	}

	private ItemTrade( GardenItem item, int count, int stamp, String name ){
		this.item = item;
		this.count = Math.max( 1, Math.min( 99, count ) );
		this.stamp = stamp;
		this.name = name == null ? "" : name;
	}

	/** 发码超过 24 小时就算过期（口径同种子码） */
	public boolean expired(){
		return !SeedTrade.fresh( stamp );
	}

	/** 编成可复制的分享码；随机位现取，所以同输入的两串码也不一样 */
	public String encode(){
		byte[] b = new byte[SIZE];
		b[0] = (byte)(stamp >> 16);
		b[1] = (byte)(stamp >> 8);
		b[2] = (byte)stamp;
		b[3] = (byte)item.ordinal();
		b[4] = (byte)count;
		int nonce = NONCE.nextInt();
		b[5] = (byte)(nonce >> 24);
		b[6] = (byte)(nonce >> 16);
		b[7] = (byte)(nonce >> 8);
		b[8] = (byte)nonce;
		SeedTrade.putName( b, NAME_OFF, name );
		int sum = SeedTrade.checksum( b, SIZE - 2 );
		b[SIZE - 2] = (byte)(sum >> 8);
		b[SIZE - 1] = (byte)sum;
		return SeedTrade.base32( SeedTrade.xor( b ) );
	}

	/**
	 * 解码。空串 / 含字母表外字符 / 校验位对不上 / 长度不对 / 字段越界——
	 * 一律返回 null，不抛异常。
	 */
	public static ItemTrade decode( String code ){
		if (code == null){
			return null;
		}
		byte[] raw = SeedTrade.unbase32( code.trim(), SIZE );
		if (raw == null){
			return null;
		}
		SeedTrade.xor( raw );

		int stored = ((raw[SIZE - 2] & 0xFF) << 8) | (raw[SIZE - 1] & 0xFF);
		if (stored != SeedTrade.checksum( raw, SIZE - 2 )){
			return null;
		}

		int stamp = ((raw[0] & 0xFF) << 16) | ((raw[1] & 0xFF) << 8) | (raw[2] & 0xFF);
		int ord = raw[3] & 0xFF;
		int n = raw[4] & 0xFF;
		if (ord >= GardenItem.values().length || n <= 0 || n > 99){
			return null;
		}
		//预留段必须全 0：同一份东西只有一种写法，不然去重表能被绕开
		for (int i = RESERVED_FROM; i < RESERVED_TO; i++){
			if ((raw[i] & 0xFF) != 0){
				return null;
			}
		}
		return new ItemTrade( GardenItem.values()[ord], n, stamp, SeedTrade.getName( raw, NAME_OFF ) );
	}
}