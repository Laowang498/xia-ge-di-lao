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

import java.util.Arrays;
import java.util.Random;

/**
 * 种子交易码：一段可以复制给别人、对方粘贴回来就能拿到种子的「乱码」。
 * <p>
 * <b>明码格式</b>：发码时间(3) + 植物序号(1) + 数量(1) + 当天价(1) + 随机位(2) + 名字(20) + 校验(2) = 30 字节，
 * 先按固定密钥异或打乱，再按 32 进制字母表编成 48 个字符。任何一步对不上都当无效码。
 * <p>
 * <b>专属码</b>（见 {@link #recipient}）：公开码前 8 字节 + 收件人(5) + 名字(20) + 校验(2)，
 * 一共 35 字节 = 56 个字符。两种码靠<b>长度</b>区分（48 / 56），互相解不出来。
 * <p>
 * <b>2026-10-11 礼物系统</b>：每种码都带上发码人的名字（见 {@link #name}），收件人那边据此记
 * 「谁送了我东西」。名字占 20 字节（6 个汉字 = 18 字节，留余量）。旧码（16 / 24 字符）不再兼容
 * （玩家设定「无法兼容」）。
 * <p>
 * <b>随机位</b>：每次生成现取 2 字节，所以同一株植物、同一个数量、同一天连发两次也是两串不同的码。
 * 只有「植物 + 数量 + 当天价」完全一样的两个码之间才可能撞（1/65536），撞上的后果是后一个
 * 被导入端当成「已用过」——所以这里不为了缩短码长而砍掉随机位。
 * <p>
 * <b>码长是关键</b>：30 字节正好 240 位 = 48×5、35 字节正好 280 位 = 56×5，两种都没有填充位，
 * 一个码只有唯一一种写法。有填充位时最后一个字符会有 4 种等价写法，导入端的去重表就能靠改末位绕过。
 * <p>
 * <b>校验位</b>不是防破解（单机游戏没有对手要防），是为了让「手抄错一位 / 聊天软件把
 * 某个字符吞了」直接判无效，而不是解出一颗乱七八糟的种子。
 * <p>
 * <b>价格只是议价参考</b>：导入方免费拿种子、不扣金币，发布方也收不到金币——
 * 单机游戏里金币是全档共通的进度，没法从甲的档转给乙。
 * <p>
 * <b>有效期＝发码后 {@link #LIFE_HOURS} 小时</b>（见 {@link #expired()}）：码里存的是发码那一刻的
 * UTC 整小时数，不按「今天几号」判。以前按日期判，23:58 发、00:03 收就作废；两台设备时区不同或
 * 时钟差一天，也会变成「明明刚发的却说过期」。
 * <p>
 * <b>一个码只能收一次</b>不在这类里，在两端（{@code GardenData} 记「用过 / 发出去过的码」：
 * 收下时记一次，发码时也记一次——见 {@code GardenScene#openTrade}）。
 * <p>
 * <b>那张表是按档存的</b>，所以它只拦得住「同一台设备的第二次」；码本身转发到群里，
 * 别人各自的第一次照样能收——发码人扣一份、若干人各得一份。堵这个口子的办法是把码
 * <b>绑到指定收件人</b>（{@link #recipient}），见那里。这不是防作弊（单机游戏改存档就能绕），
 * 只是把「随手转发」这条默认路径堵掉。
 */
public class SeedTrade {

	/** 32 进制字母表：去掉 0/O/1/I 这几个手抄、语音报码时最容易错的字符 */
	private static final String ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";

	/** 打乱用的固定密钥（长度随意，够用就行） */
	private static final byte[] KEY = { 0x5A, (byte)0xC3, 0x19, 0x7E, 0x41, (byte)0xB7, 0x2D, (byte)0xE5 };

	/**
	 * 明码字节数 = 30：发码时间 3 + 植物 1 + 数量 1 + 价格 1 + 随机位 2 + 名字 20 + 校验 2。
	 * <p>
	 * 2026-10-11 礼物系统：所有码都带上发码人的名字（见 {@link #name}），所以比旧版多 20 字节；
	 * 旧码（16 / 24 字符）不再兼容（玩家设定「无法兼容」），码长是关键——30 字节 = 48 字符，
	 * 与箱子码（96）、道具码（64）、专属码（56）互不重叠，靠长度就能分辨。
	 */
	private static final int SIZE = 30;

	/** 名字字段占的字节数：6 个汉字 = 18 字节，留 2 字节余量；UTF-8 编码、不足补 0 */
	public static final int NAME_BYTES = 20;

	/** 有效期：发码后这么多小时内可以收（见 {@link #expired()}） */
	public static final int LIFE_HOURS = 24;
	/** 允许的时钟偏差（小时）：对方设备稍快时码会显得「来自未来」，不能直接判过期 */
	private static final int SKEW_HOURS = 2;

	/** 专属码的明码字节数 = 35：公开码前 8 字节 + 收件人 5 字节 + 名字 20 字节 + 校验 2 */
	private static final int SIZE_TO = 35;

	/** 玩家码的字节数：5 字节 = 40 位，正好编成 8 个字符、无填充位 */
	private static final int CODE_BYTES = 5;

	/** 玩家码的字符数（界面上的输入框长度上限也用它） */
	public static final int PLAYER_CODE_LENGTH = CODE_BYTES * 8 / 5;

	/** 每次生成现取的随机位（2 字节 = 65536 种） */
	private static final Random NONCE = new Random();

	/** 价格字段只有 1 字节：现在最贵 216（种子基准价 144 × 1.5），留了余量；再涨过 255 就只影响议价参考 */
	private static final int PRICE_MAX = 255;

	public final GardenPlant plant;
	/** 这一码里带几颗（发码时整格都转出去，跟这里一致） */
	public final int count;
	/** 发码当时商店里的价；只作双方议价参考，导入不发也不扣金币 */
	public final int price;
	/** 发码时刻：{@link #nowHour()} 的 UTC 整小时数（码里占 3 字节，够用到 3884 年） */
	public final int stamp;
	/**
	 * 收件人的玩家码（8 字符，见 {@link #playerCode(long)}）；{@code null} = 公开码，谁拿到都能收。
	 * <p>
	 * 导入端拿它和本档的玩家码对一下（{@link #forMe}），对不上就判无效——这样码转发到群里
	 * 也没用，只有发码人指定的那个人收得走。
	 */
	public final String recipient;
	/**
	 * 发码人的名字（2026-10-11 礼物系统）：随码一起带走，收件人那边记「谁送了我东西」。
	 * 没设名字就是空串，展示时显示成「匿名旅者」（见 GardenScene）。
	 */
	public final String name;

	/** 公开码（谁都能收）；{@code name} 是发码人名字 */
	public SeedTrade( GardenPlant plant, int count, int price, String name ){
		this( plant, count, price, nowHour(), name, null );
	}

	/** 专属码：{@code recipient} 是对方的 8 字符玩家码（必须能过 {@link #isPlayerCode}） */
	public SeedTrade( GardenPlant plant, int count, int price, String name, String recipient ){
		this( plant, count, price, nowHour(), name, recipient );
	}

	private SeedTrade( GardenPlant plant, int count, int price, int stamp, String name, String recipient ){
		this.plant = plant;
		this.count = count;
		this.price = price;
		this.stamp = stamp;
		this.name = name == null ? "" : name;
		this.recipient = recipient;
	}

	/**
	 * 由玩家盐推出一档的玩家码：8 个字符（5 字节 = 40 位，正好无填充位）。
	 * <p>
	 * 两个档撞码的概率是 1/2^40，按这个体量可以忽略；真撞了，后果是「别人的专属码你也能收」，
	 * 跟不发专属码的现状一样，不会更糟。
	 */
	public static String playerCode( long salt ){
		byte[] b = new byte[CODE_BYTES];
		for (int i = 0; i < CODE_BYTES; i++){
			b[i] = (byte)(salt >>> (i * 8));
		}
		return base32( b );
	}

	/** 这串东西像个玩家码吗（去掉首尾空白、忽略大小写后正好 8 个字母表内的字符） */
	public static boolean isPlayerCode( String code ){
		return code != null && unbase32( code.trim().toUpperCase(), CODE_BYTES ) != null;
	}

	/** 这个码是发给我的吗？公开码（没有收件人）对谁都算 */
	public boolean forMe( String myCode ){
		return recipient == null || (myCode != null && recipient.equalsIgnoreCase( myCode.trim() ));
	}

	/**
	 * 现在几点了：1970 年起的整小时数。
	 * <p>
	 * 用 UTC 整点而不是本地日期：两台设备只要时钟大致准，算出来的就是同一个数，
	 * 没有时区差、没有「跨零点」这一说。3 字节明码放得下（够用到 3884 年）。
	 */
	public static int nowHour(){
		return (int)( System.currentTimeMillis() / 3600000L );
	}

	/** 这个发码时刻还在有效期内吗（发码后 {@link #LIFE_HOURS} 小时内；稍未来一点也算，见常量注释） */
	public static boolean fresh( int stamp ){
		int age = nowHour() - stamp;
		return age <= LIFE_HOURS && age >= -SKEW_HOURS;
	}

	/**
	 * 把 16 位短时间戳还原成「离现在最近的那个整点」（箱子码只有 2 字节放时间，7.5 年一轮）。
	 * 码只活 24 小时，所以这 7.5 年的歧义永远用不上，码长也就不用加。
	 */
	private static int nearestHour( int short16 ){
		int now = nowHour();
		int stamp = (now & ~0xFFFF) | short16;
		if (stamp - now > 0x8000){
			stamp -= 0x10000;
		} else if (now - stamp > 0x8000){
			stamp += 0x10000;
		}
		return stamp;
	}

	/** 发码超过 {@link #LIFE_HOURS} 小时就当过期（有效期内随时可导入，不限制次数） */
	public boolean expired(){
		return !fresh( stamp );
	}

	/** 编成可复制的交易码；随机位现取，所以同输入的两串码也不一样 */
	public String encode(){
		int n = Math.max( 1, Math.min( 99, count ) );
		int nonce = NONCE.nextInt( 0x10000 );
		if (recipient == null){
			return base32( xor( pack( stamp, plant.ordinal(), n, price, nonce, name ) ) );
		}
		return base32( xor( packTo( stamp, plant.ordinal(), n, price, nonce, name, recipient ) ) );
	}

	/**
	 * 解码。空串、含字母表外的字符、校验位对不上、长度不对、字段越界——
	 * 一律返回 null，不抛异常（剪贴板里什么都可能有）。
	 */
	public static SeedTrade decode( String code ){
		if (code == null) {
			return null;
		}
		String s = code.trim().toUpperCase();

		byte[] raw = unbase32( s, SIZE );
		if (raw != null){
			return decodePlain( raw );
		}
		raw = unbase32( s, SIZE_TO );
		return raw == null ? null : decodeWithRecipient( raw );
	}

	/** 公开码：30 字节，名字在 8..27，校验位在 28..29，收件人为 null */
	private static SeedTrade decodePlain( byte[] raw ){
		xor( raw );

		int stored = ((raw[SIZE - 2] & 0xFF) << 8) | (raw[SIZE - 1] & 0xFF);
		if (stored != checksum( raw, SIZE - 2 )) {
			return null;
		}
		//raw[6..7] 是随机位：只负责「跟别的码不一样」，解出来不参与任何判断
		return build( raw, getName( raw, 8 ), null );
	}

	/** 专属码：35 字节，收件人在 8..12、名字在 13..32，校验位在 33..34 */
	private static SeedTrade decodeWithRecipient( byte[] raw ){
		xor( raw );

		int stored = ((raw[SIZE_TO - 2] & 0xFF) << 8) | (raw[SIZE_TO - 1] & 0xFF);
		if (stored != checksum( raw, SIZE_TO - 2 )) {
			return null;
		}
		//收件人 5 字节原样编回 8 个字符
		String to = base32( Arrays.copyOfRange( raw, 8, 8 + CODE_BYTES ) );
		return build( raw, getName( raw, 8 + CODE_BYTES ), to );
	}

	/** 前 6 个明码字节两种码完全一样（发码时间 / 植物 / 数量 / 价格）：越界一律判无效 */
	private static SeedTrade build( byte[] raw, String name, String recipient ){
		int stamp = ((raw[0] & 0xFF) << 16) | ((raw[1] & 0xFF) << 8) | (raw[2] & 0xFF);
		int ord   = raw[3] & 0xFF;
		int count = raw[4] & 0xFF;
		int price = raw[5] & 0xFF;

		GardenPlant[] all = GardenPlant.values();
		if (ord >= all.length || count <= 0 || price <= 0) {
			return null;
		}
		return new SeedTrade( all[ord], count, price, stamp, name, recipient );
	}

	//******************************** 箱子交易码（v2）********************************

	/**
	 * 箱子交易码：把一整个奖励箱（露水 + 最多 {@link #SLOTS} 种种子）编成一串码。
	 * <p>
	 * <b>明码 60 字节 = 96 个字符</b>：发码时间(2) + 露水(1) + 条数(1) + 标记(1)
	 * + 15 组「植物序号 + 颗数」(30) + 名字(20) + 预留(3) + 校验(2)。60 字节正好 480 位 = 96×5，
	 * 没有填充位，一个码只有唯一一种写法。
	 * <p>
	 * <b>2026-10-11 礼物系统</b>：多带 20 字节发码人名字（旧格式 48 字符不再兼容，玩家设定「无法兼容」）。
	 * 码长是关键——箱子码 96 字符，与种子公开码（48）、专属码（56）、道具码（64）互不重叠。
	 * <p>
	 * <b>有效期和种子码同口径</b>（发码后 {@link SeedTrade#LIFE_HOURS} 小时，见 {@link #expired()}）：
	 * 时间只存 16 位（2 字节 = 65536 小时 ≈ 7.5 年一轮），解码时按「离现在最近的那个整点」还原——
	 * 码只活 24 小时，这 7.5 年的歧义永远用不上，所以码长不用动。
	 * <p>
	 * <b>没用到的组必须整组是 0</b>（解码时卡住）：否则同一个箱子能编出好几种写法，
	 * 收件人那边的「一个码只能收一次」就能靠改那些没用的字节绕过去。
	 * <p>
	 * <b>没有随机位</b>：露水和每种几颗都一样、又是同一天的两个箱子会编出同一个码，
	 * 收件人只能收走其中一个。失败方向是「收不到」而不是「能刷」，所以先不为此加长码。
	 */
	public static class ChestTrade {

		/** 一组种子占的槽位数：花园现有 15 种植物（2026-10-08 新增 3 种后扩容） */
		public static final int SLOTS = 15;
		/** 明码字节数（60 = 96 字符）：时间 2 + 露水 1 + 条数 1 + 标记 1 + 15 组 × 2 + 名字 20 + 预留 3 + 校验 2 */
		private static final int SIZE = 60;
		/** 名字字段偏移（15 组槽位之后）与预留段范围 */
		private static final int NAME_OFF = 35;
		private static final int RESERVED_FROM = 55, RESERVED_TO = 58;
		/** 格式标记位（b[4]）：长度已能区分，这是第二道闸 */
		private static final int MARKER = 0xA5;

		public final int dew;
		public final GardenPlant[] plants;
		public final int[] counts;
		/** 发码时刻：{@link #nowHour()} 的口径（码里只存低 16 位，见类注释） */
		public final int stamp;
		/** 发码人名字（2026-10-11 礼物系统）：空串 = 匿名 */
		public final String name;

		public ChestTrade( int dew, GardenPlant[] plants, int[] counts ){
			this( dew, plants, counts, nowHour(), "" );
		}

		public ChestTrade( int dew, GardenPlant[] plants, int[] counts, String name ){
			this( dew, plants, counts, nowHour(), name );
		}

		private ChestTrade( int dew, GardenPlant[] plants, int[] counts, int stamp, String name ){
			this.dew = Math.max( 0, Math.min( 255, dew ) );
			this.plants = plants;
			this.counts = counts;
			this.stamp = stamp;
			this.name = name == null ? "" : name;
		}

		/** 和种子码同一条有效期判定：发码后 24 小时内可收 */
		public boolean expired(){
			return !fresh( stamp );
		}

		/** 编成可复制的交易码（60 字节 = 96 字符） */
		public String encode(){
			byte[] b = new byte[SIZE];
			//只存低 16 位：解码端按「离现在最近」还原，见类注释
			b[0] = (byte)(stamp >> 8);
			b[1] = (byte)stamp;
			b[2] = (byte)dew;
			//超过 SLOTS 种时多出来的发不出去（解码端也会按 n 校验），至少别编出一个解不开的码
			int n = Math.min( SLOTS, plants.length );
			b[3] = (byte)n;
			b[4] = (byte)MARKER;
			for (int i = 0; i < n; i++){
				//序号 +1：0 留给「空槽」（空槽必须整组是 0，见类注释）
				b[5 + i * 2] = (byte)(plants[i].ordinal() + 1);
				b[5 + i * 2 + 1] = (byte)Math.max( 1, Math.min( 255, counts[i] ) );
			}
			putName( b, NAME_OFF, name );
			int sum = checksum( b, SIZE - 2 );
			b[SIZE - 2] = (byte)(sum >> 8);
			b[SIZE - 1] = (byte)sum;
			return base32( xor( b ) );
		}

		/** 解码：字符 / 长度 / 校验 / 字段 / 空槽任何一个不对都返回 null，不抛异常 */
		public static ChestTrade decode( String code ){
			if (code == null){
				return null;
			}
			byte[] raw = unbase32( code.trim(), SIZE );
			return raw == null ? null : decodeNew( raw );
		}

		/** 15 槽 + 标记位 + 预留位整段为 0 */
		private static ChestTrade decodeNew( byte[] raw ){
			xor( raw );

			int stored = ((raw[SIZE - 2] & 0xFF) << 8) | (raw[SIZE - 1] & 0xFF);
			if (stored != checksum( raw, SIZE - 2 )){
				return null;
			}
			if ((raw[4] & 0xFF) != MARKER){
				return null;
			}

			int stamp16 = ((raw[0] & 0xFF) << 8) | (raw[1] & 0xFF);
			int dew  = raw[2] & 0xFF;
			int n    = raw[3] & 0xFF;
			if (n > SLOTS){
				return null;
			}

			GardenPlant[] all = GardenPlant.values();
			GardenPlant[] plants = new GardenPlant[n];
			int[] counts = new int[n];
			for (int i = 0; i < SLOTS; i++){
				int ord = raw[5 + i * 2] & 0xFF;
				int cnt = raw[5 + i * 2 + 1] & 0xFF;
				if (i >= n){
					//空槽必须整组是 0，不然同一个箱子有别的写法、去重表能被绕开
					if (ord != 0 || cnt != 0){
						return null;
					}
					continue;
				}
				if (ord <= 0 || ord > all.length || cnt <= 0){
					return null;
				}
				plants[i] = all[ord - 1];
				counts[i] = cnt;
			}
			//预留位必须全 0，理由同上
			for (int i = RESERVED_FROM; i < RESERVED_TO; i++){
				if ((raw[i] & 0xFF) != 0){
					return null;
				}
			}
			return new ChestTrade( dew, plants, counts, nearestHour( stamp16 ), getName( raw, NAME_OFF ) );
		}
	}

	//******************************** 编解码零件 ********************************

	/** 明码：发码时间 3 + 植物 + 数量 + 价格 + 随机位 2 + 名字 20 + 校验 2 = 30 字节 */
	private static byte[] pack( int stamp, int ord, int count, int price, int nonce, String name ){
		byte[] b = new byte[SIZE];
		b[0] = (byte)(stamp >> 16);
		b[1] = (byte)(stamp >> 8);
		b[2] = (byte)stamp;
		b[3] = (byte)ord;
		b[4] = (byte)count;
		b[5] = (byte)Math.max( 1, Math.min( PRICE_MAX, price ) );
		b[6] = (byte)(nonce >> 8);
		b[7] = (byte)nonce;
		putName( b, 8, name );
		int sum = checksum( b, SIZE - 2 );
		b[SIZE - 2] = (byte)(sum >> 8);
		b[SIZE - 1] = (byte)sum;
		return b;
	}

	/**
	 * 专属码的明码：公开码的前 8 字节（发码时间 / 植物 / 数量 / 价格 / 随机位）原样搬过来，
	 * 接 5 字节收件人、20 字节名字，校验位跟在最后。
	 */
	private static byte[] packTo( int stamp, int ord, int count, int price, int nonce, String name, String to ){
		byte[] b = new byte[SIZE_TO];
		System.arraycopy( pack( stamp, ord, count, price, nonce, "" ), 0, b, 0, 8 );
		System.arraycopy( unbase32( to.trim().toUpperCase(), CODE_BYTES ), 0, b, 8, CODE_BYTES );
		putName( b, 8 + CODE_BYTES, name );
		int sum = checksum( b, SIZE_TO - 2 );
		b[SIZE_TO - 2] = (byte)(sum >> 8);
		b[SIZE_TO - 1] = (byte)sum;
		return b;
	}

	/**
	 * 把名字写进定长 {@link #NAME_BYTES} 字节的槽位（UTF-8）。
	 * <p>
	 * 超长时按「完整字符」截断——不切碎多字节字符（截出来半个汉字会解码成乱码）；
	 * 不足的部分保持 0（槽位在编码前已经清零），解码端读到第一个 0 就停。
	 * UTF-8 里 0 只可能是我们补的终止符，不会出现在字符中间。
	 */
	static void putName( byte[] b, int off, String name ){
		if (name == null || name.isEmpty()){
			return;
		}
		byte[] nb = name.getBytes( java.nio.charset.StandardCharsets.UTF_8 );
		int n = Math.min( nb.length, NAME_BYTES );
		//回退到字符边界：补进来的那一段不能以「续字节」(10xxxxxx) 开头
		while (n > 0 && n < nb.length && (nb[n] & 0xC0) == 0x80){
			n--;
		}
		System.arraycopy( nb, 0, b, off, n );
	}

	/** 从定长槽位里读回名字（读到第一个 0 为止；损坏数据交给 UTF-8 解码换成替换符，不抛异常） */
	static String getName( byte[] b, int off ){
		int n = 0;
		while (n < NAME_BYTES && b[off + n] != 0){
			n++;
		}
		return new String( b, off, n, java.nio.charset.StandardCharsets.UTF_8 );
	}

	/** FNV-1a 32 位，取低 16 位当校验（异或、位移、乘法都是可复现的纯运算） */
	static int checksum( byte[] data, int len ){
		int h = 0x811C9DC5;
		for (int i = 0; i < len; i++) {
			h = (h ^ (data[i] & 0xFF)) * 0x01000193;
		}
		return h & 0xFFFF;
	}

	/** 原地异或打乱并返回同一个数组；同一个函数做两次就还原，所以编解码共用 */
	static byte[] xor( byte[] b ){
		for (int i = 0; i < b.length; i++) {
			b[i] ^= KEY[i % KEY.length];
		}
		return b;
	}

	static String base32( byte[] in ){
		StringBuilder sb = new StringBuilder();
		int buffer = 0, bits = 0;
		for (byte b : in) {
			buffer = (buffer << 8) | (b & 0xFF);
			bits += 8;
			while (bits >= 5) {
				sb.append( ALPHABET.charAt( (buffer >> (bits - 5)) & 31 ) );
				bits -= 5;
			}
		}
		if (bits > 0) {
			sb.append( ALPHABET.charAt( (buffer << (5 - bits)) & 31 ) );
		}
		return sb.toString();
	}

	/** 解出刚好 {@code byteCount} 个字节；字符非法 / 长度不对返回 null */
	static byte[] unbase32( String s, int byteCount ){
		byte[] out = new byte[byteCount];
		int buffer = 0, bits = 0, n = 0;
		for (int i = 0; i < s.length(); i++) {
			int v = ALPHABET.indexOf( Character.toUpperCase( s.charAt( i ) ) );
			if (v < 0) {
				return null;
			}
			buffer = (buffer << 5) | v;
			bits += 5;
			if (bits >= 8) {
				bits -= 8;
				if (n >= byteCount) {
					return null;
				}
				out[n++] = (byte)((buffer >> bits) & 0xFF);
			}
		}
		return n == byteCount ? out : null;
	}

	/**
	 * 自检用：造一个「{@code ageHours} 小时前发出」的码，走一遍真实编解码，看过期判定对不对。
	 * 负数表示码的时间戳在未来（对方设备快了）。
	 */
	private static void checkExpiry( int ageHours, boolean expectExpired ){
		SeedTrade t = new SeedTrade( GardenPlant.SUNGRASS, 1, 30, nowHour() - ageHours, "测试", null );
		SeedTrade back = decode( t.encode() );
		if (back == null){
			throw new IllegalStateException( "自检的码解不回来（ageHours=" + ageHours + "）" );
		}
		if (back.expired() != expectExpired){
			throw new IllegalStateException( "有效期判定不对：发码于 " + ageHours + " 小时前，期望过期="
					+ expectExpired + "，实际=" + back.expired() );
		}
	}

	/**
	 * 开发自检（游戏运行时不调）：这一坨是纯算法，没有能挂测试的地方，所以就地留一个。
	 * <p>
	 * 跑法：{@code java -cp <core 的 classes 目录> com.shatteredpixel.shatteredpixeldungeon.garden.SeedTrade}
	 * （纯算法 + 枚举，不碰存档、不碰界面，能脱离游戏独立跑）
	 */
	public static void main( String[] args ){
		int cases = 0, caught = 0;
		for (int i = 0; i < 3000; i++) {
			int stamp = 490000 + (i % 900);
			int ord = i % 12;
			int count = 1 + (i % 99);
			int price = 1 + (i % 210);
			int nonce = NONCE.nextInt( 0x10000 );

			String code = base32( xor( pack( stamp, ord, count, price, nonce, "阿猫" ) ) );
			if (code.length() != 48) {
				throw new IllegalStateException( "码长不是 48: " + code );
			}
			byte[] raw = unbase32( code, SIZE );
			if (raw == null || raw.length != SIZE) {
				throw new IllegalStateException( "解不回来: " + code );
			}
			xor( raw );
			if ((((raw[0] & 0xFF) << 16 | (raw[1] & 0xFF) << 8 | (raw[2] & 0xFF)) != stamp)
					|| (raw[3] & 0xFF) != ord || (raw[4] & 0xFF) != count
					|| (raw[5] & 0xFF) != Math.max( 1, Math.min( PRICE_MAX, price ) )
					|| (((raw[6] & 0xFF) << 8 | (raw[7] & 0xFF)) != nonce)
					|| !getName( raw, 8 ).equals( "阿猫" )) {
				throw new IllegalStateException( "往返对不上: " + code );
			}
			if (((raw[SIZE - 2] & 0xFF) << 8 | (raw[SIZE - 1] & 0xFF)) != checksum( raw, SIZE - 2 )) {
				throw new IllegalStateException( "校验位对不上: " + code );
			}

			//改一个字符就该被校验位挡住。30 字节没有填充位，48 个字符每个都带数据，所以每个位置都能改；
			//仍有 1/65536 的概率撞出合法校验，所以按比例判定而不是逐条要求。
			char[] bad = code.toCharArray();
			int at = i % bad.length;
			bad[at] = bad[at] == 'Z' ? 'Y' : 'Z';
			byte[] t = unbase32( new String( bad ), SIZE );
			boolean detected = true;
			if (t != null) {
				xor( t );
				detected = (((t[SIZE - 2] & 0xFF) << 8 | (t[SIZE - 1] & 0xFF)) != checksum( t, SIZE - 2 ));
			}
			cases++;
			if (detected) {
				caught++;
			}
		}
		if (caught < cases * 99 / 100) {
			throw new IllegalStateException( "校验位漏检太多: " + caught + "/" + cases );
		}

		//同样的输入连编两次必须不一样（随机位撞了才可能一样，1/65536；试 8 次还全撞上就是随机位没生效）
		boolean differs = false;
		for (int i = 0; i < 8 && !differs; i++) {
			String a = base32( xor( pack( 490000, 0, 5, 30, NONCE.nextInt( 0x10000 ), "" ) ) );
			String b = base32( xor( pack( 490000, 0, 5, 30, NONCE.nextInt( 0x10000 ), "" ) ) );
			differs = !a.equals( b );
		}
		if (!differs) {
			throw new IllegalStateException( "随机位没生效：同样的输入编出了同一串码" );
		}

		//有效期＝发码后 24 小时（以前按「同一天」判，跨零点/时差就误报过期，这几条就是那次修的东西）
		checkExpiry( 0, false );                          //刚发的
		checkExpiry( LIFE_HOURS, false );                 //卡在 24 小时整点：仍算有效（判定是「超过」）
		checkExpiry( LIFE_HOURS + 1, true );              //25 小时前发的：过期
		checkExpiry( -1, false );                         //对方设备快 1 小时（码显得来自未来）：能收
		checkExpiry( -(SKEW_HOURS + 1), true );           //快得离谱：判无效，别让错表把码变成长期有效

		//箱子码：往返、码长固定 96、空槽被填东西必须判无效
		GardenPlant[] kinds = GardenPlant.values();
		for (int i = 0; i < 500; i++) {
			int n = 1 + (i % ChestTrade.SLOTS);
			GardenPlant[] plants = new GardenPlant[n];
			int[] counts = new int[n];
			for (int k = 0; k < n; k++) {
				plants[k] = kinds[(i + k * 5) % kinds.length];
				counts[k] = 1 + ((i + k) % 99);
			}
			int dew = i % 41;
			String code = new ChestTrade( dew, plants, counts, "阿狗" ).encode();
			if (code.length() != 96) {
				throw new IllegalStateException( "箱子码长不是 96: " + code );
			}
			ChestTrade t = ChestTrade.decode( code );
			if (t == null || t.dew != dew || t.plants.length != n || !t.name.equals( "阿狗" )) {
				throw new IllegalStateException( "箱子码解不回来: " + code );
			}
			for (int k = 0; k < n; k++) {
				if (t.plants[k] != plants[k] || t.counts[k] != counts[k]) {
					throw new IllegalStateException( "箱子码内容对不上: " + code );
				}
			}
			cases++;
		}

		//箱子码的时间只存 16 位：现在编的码解出来必须是「离现在最近」的那个整点，
		//还原错了的话，刚发的码会被算成 7.5 年前或 7.5 年后，有效期判定全塌
		{
			ChestTrade now = new ChestTrade( 3, new GardenPlant[]{ GardenPlant.SUNGRASS }, new int[]{ 2 } );
			ChestTrade back = ChestTrade.decode( now.encode() );
			if (back == null || back.expired() || Math.abs( back.stamp - nowHour() ) > 1){
				throw new IllegalStateException( "箱子码时间还原不对: "
						+ (back == null ? "解不开" : "差了 " + (back.stamp - nowHour()) + " 小时") );
			}
		}

		//空槽被改成非 0 = 同一个箱子的另一种写法，必须判无效，否则收件人的去重表能被绕开
		{
			String code = new ChestTrade( 3, new GardenPlant[]{ GardenPlant.SUNGRASS }, new int[]{ 2 } ).encode();
			byte[] raw = unbase32( code, ChestTrade.SIZE );
			xor( raw );
			raw[5 + 1 * 2] = 1;                              //第 2 组（空槽）的植物字节：本该是 0
			int sum = checksum( raw, ChestTrade.SIZE - 2 );
			raw[ChestTrade.SIZE - 2] = (byte)(sum >> 8);
			raw[ChestTrade.SIZE - 1] = (byte)sum;
			if (ChestTrade.decode( base32( xor( raw ) ) ) != null) {
				throw new IllegalStateException( "空槽被填了东西，还是当成有效码了" );
			}
		}

		//专属码：56 字符、收件人对得上、两种码互不认账、改一个字符被校验位挡住
		{
			String me = playerCode( 0x1234ABCDEF567890L );
			String other = playerCode( -987654321098765L );
			if (me.length() != 8 || other.length() != 8 || me.equals( other )
					|| !isPlayerCode( me ) || !isPlayerCode( other )){
				throw new IllegalStateException( "玩家码不对: " + me + " / " + other );
			}
			if (isPlayerCode( "2345678" ) || isPlayerCode( "2345678O" ) || isPlayerCode( null )){
				throw new IllegalStateException( "不该通过的字串被当成玩家码了" );
			}

			SeedTrade t = new SeedTrade( GardenPlant.SUNGRASS, 7, 30, "喵喵子", me );
			String code = t.encode();
			if (code.length() != 56){
				throw new IllegalStateException( "专属码长不是 56: " + code );
			}
			SeedTrade back = decode( code );
			if (back == null || back.recipient == null || !back.recipient.equals( me )
					|| back.plant != GardenPlant.SUNGRASS || back.count != 7 || back.price != 30
					|| !back.name.equals( "喵喵子" )){
				throw new IllegalStateException( "专属码解不回来: " + code );
			}
			//收件人判定：本人收得走，别人（含公开码语境下的空码）收不走
			if (!back.forMe( me ) || back.forMe( other ) || back.forMe( null )){
				throw new IllegalStateException( "收件人判定不对: " + code );
			}
			//专属码里认得出收件人，公开码里没有收件人——两条路各走各的
			if (new SeedTrade( GardenPlant.SUNGRASS, 7, 30, "喵喵子" ).encode().length() != 48){
				throw new IllegalStateException( "公开码长不是 48" );
			}
			//小写 / 带空白也要能收（玩家从聊天软件里复制过来常有）
			if (decode( " " + code.toLowerCase() + " " ) == null){
				throw new IllegalStateException( "专属码不认小写/空白: " + code );
			}
			//改中间一位（落在收件人字段里）：35 字节没有填充位，改的一定是数据位，校验位就该挡住。
			//末位不能拿来做这个用例——它只占校验字节的低 5 位，撞上的概率是 1/32 而不是 1/65536
			char[] bad = code.toCharArray();
			bad[10] = bad[10] == 'Z' ? 'Y' : 'Z';
			if (decode( new String( bad ) ) != null){
				throw new IllegalStateException( "改中间一位没被挡住: " + code );
			}
			cases++;
		}

		System.out.println( "SeedTrade 自检通过（" + cases + " 组往返 + 篡改检测 " + caught + "/" + cases + "）" );
	}
}
