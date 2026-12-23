/*
 * 家园进攻系统：基地快照编解码。
 *
 * 快照编码结构
 *   [MAGIC 4B "HOME"][format 4B][payloadLen 4B][gzip(Bundle)][CRC32 4B]
 * 校验是弱校验（挡误改，不挡恶意伪造）。
 */

package com.shatteredpixel.shatteredpixeldungeon.home.raid;

import com.shatteredpixel.shatteredpixeldungeon.home.HomeBuilding;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTechnology;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeFarmPlot;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeLivestock;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeResourceNode;
import com.watabou.utils.Bundle;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.zip.CRC32;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPOutputStream;

public final class HomeSnapshotCodec {

	private HomeSnapshotCodec(){}

	public static final int FORMAT = 1;
	public static final int ADVANCED_COMBAT_FORMAT = 2;
	public static final int TRAINING_COMBAT_FORMAT = 3;
	public static final int FLY_AND_SPEAR_FORMAT = 4;
	public static final int GARRISON_COMBAT_FORMAT = 5;
	public static final int BATTLE_POTION_COMBAT_FORMAT = 6;
	public static final int UNIVERSITY_COMBAT_FORMAT = 7;

	private static final byte[] MAGIC = {'H', 'O', 'M', 'E'};
	private static final int SALT = 0x484F4D45; // "HOME"

	/** 快照 → 文本码。 */
	public static String encode( HomeSnapshot s ) throws HomeSnapshotException {
		if (s == null) throw new HomeSnapshotException( HomeSnapshotException.BAD_PAYLOAD );

		Bundle payload = new Bundle();
		payload.put( "ver", s.version );
		payload.put( "gver", s.gameVersion );
		payload.put( "name", s.name == null ? "" : s.name );
		payload.put( "owner", s.owner == null ? "" : s.owner );
		payload.put( "camp", s.campLevel );
		payload.put( "time", s.createdMs );
		payload.put( "power", s.power );
		payload.put( "seed", s.worldSeed );
		payload.put( "res", s.resources );
		if (s.terrain != null) payload.put( "terrain", s.terrain );
		payload.put( "buildings", encodeBuildings( s.buildings ) );
		if (s.brewingOrders.length > 0) payload.put( "brew", s.brewingOrders );
		if (!s.traps.isEmpty()) payload.put( "traps", encodeBuildings( s.traps ) );
		payload.put( "nodes", encodeNodes( s ) );
		payload.put( "farms", encodeFarms( s ) );
		payload.put( "livestock", encodeLivestock( s ) );
		payload.put( "units", encodeUnits( s ) );
		if (!s.technologies.isEmpty()){
			String[] keys = new String[s.technologies.size()];
			int i = 0;
			for (HomeTechnology technology : s.technologies) keys[i++] = technology.key;
			payload.put( "technologies", keys );
		}

		//2026-11-30：快照固定 UTF-8。Bundle.write 用平台默认字符集（桌面 Windows JDK 是 GBK、
		//安卓是 UTF-8、服务端按 UTF-8 解），跨端必然乱码（「娴嫿癈鍨?」）。这里不走 Bundle.write。
		ByteArrayOutputStream bos = new ByteArrayOutputStream();
		try (GZIPOutputStream gz = new GZIPOutputStream( bos, 4096 )){
			gz.write( payload.toString().getBytes( StandardCharsets.UTF_8 ) );
		} catch (IOException e){
			throw new HomeSnapshotException( HomeSnapshotException.BAD_PAYLOAD, e );
		}
		byte[] body = bos.toByteArray();

		byte[] out = new byte[4 + 4 + 4 + body.length + 4];
		System.arraycopy( MAGIC, 0, out, 0, 4 );
		int format = s.technologies.contains( HomeTechnology.TOUGH_HIDE ) || s.technologies.contains( HomeTechnology.RONIN )
				|| Arrays.stream( s.brewingOrders ).anyMatch( row -> row.endsWith( "|recipe" ) ) ? UNIVERSITY_COMBAT_FORMAT
				: s.requiresBattlePotionCombat() ? BATTLE_POTION_COMBAT_FORMAT
				: s.requiresGarrisonCombat() ? GARRISON_COMBAT_FORMAT
				: s.requiresFlyAndSpearCombat() ? FLY_AND_SPEAR_FORMAT
				: s.requiresTrainingCombat() ? TRAINING_COMBAT_FORMAT
				: s.requiresAdvancedCombat() ? ADVANCED_COMBAT_FORMAT : FORMAT;
		putInt( out, 4, format );
		putInt( out, 8, body.length );
		System.arraycopy( body, 0, out, 12, body.length );

		CRC32 crc = new CRC32();
		crc.update( out, 0, 12 + body.length );
		putInt( out, 12 + body.length, (int) (crc.getValue() ^ SALT) );

		return base64Encode( out );
	}

	/** 文本码 → 快照。失败抛异常，绝不静默返回半成品。 */
	public static HomeSnapshot decode( String code ) throws HomeSnapshotException {
		if (code == null) throw new HomeSnapshotException( HomeSnapshotException.BAD_MAGIC );
		String cleaned = stripWhitespace( code );
		if (cleaned.isEmpty()) throw new HomeSnapshotException( HomeSnapshotException.BAD_MAGIC );

		byte[] raw;
		try {
			raw = base64Decode( cleaned );
		} catch (RuntimeException e){
			throw new HomeSnapshotException( HomeSnapshotException.BAD_PAYLOAD, e );
		}

		if (raw.length < 16) throw new HomeSnapshotException( HomeSnapshotException.BAD_MAGIC );
		for (int i = 0; i < 4; i++){
			if (raw[i] != MAGIC[i]) throw new HomeSnapshotException( HomeSnapshotException.BAD_MAGIC );
		}
		int format = readInt( raw, 4 );
		if (format < FORMAT || format > UNIVERSITY_COMBAT_FORMAT){
			throw new HomeSnapshotException( HomeSnapshotException.BAD_FORMAT );
		}

		int payloadLen = readInt( raw, 8 );
		if (payloadLen <= 0 || payloadLen > raw.length - 16){
			throw new HomeSnapshotException( HomeSnapshotException.BAD_PAYLOAD );
		}

		CRC32 crc = new CRC32();
		crc.update( raw, 0, 12 + payloadLen );
		int expected = (int) (crc.getValue() ^ SALT);
		if (readInt( raw, 12 + payloadLen ) != expected){
			throw new HomeSnapshotException( HomeSnapshotException.BAD_CHECKSUM );
		}

		Bundle payload;
		try {
			payload = readPayload( raw, payloadLen );
		} catch (IOException e){
			throw new HomeSnapshotException( HomeSnapshotException.BAD_PAYLOAD, e );
		}
		if (payload == null) throw new HomeSnapshotException( HomeSnapshotException.BAD_PAYLOAD );

		try {
			HomeSnapshot s = new HomeSnapshot();
			s.version = payload.getInt( "ver" );
			s.gameVersion = payload.getInt( "gver" );
			s.name = payload.contains( "name" ) ? payload.getString( "name" ) : "";
			s.owner = payload.contains( "owner" ) ? payload.getString( "owner" ) : "";
			s.campLevel = payload.getInt( "camp" );
			s.createdMs = payload.getLong( "time" );
			s.power = payload.getInt( "power" );
			s.worldSeed = payload.getInt( "seed" );
			if (format >= BATTLE_POTION_COMBAT_FORMAT && payload.contains( "brew" )){
				String[] brewing = payload.getStringArray( "brew" );
				if (brewing != null && brewing.length <= 7) s.brewingOrders = brewing;
			}
			if (payload.contains( "technologies" )){
				String[] keys = payload.getStringArray( "technologies" );
				if (keys != null) for (String key : keys){
					HomeTechnology technology = HomeTechnology.byKey( key );
					if (technology != null && !s.technologies.contains( technology.exclusiveWith() )){
						s.technologies.add( technology );
					}
				}
			}

			if (payload.contains( "res" )){
				int[] res = payload.getIntArray( "res" );
				if (res != null){
					for (int i = 0; i < Math.min( res.length, s.resources.length ); i++){
						s.resources[i] = Math.max( 0, res[i] );
					}
				}
			}

			if (payload.contains( "terrain" )) s.terrain = payload.getBundle( "terrain" );

			String[] buildings = payload.contains( "buildings" ) ? payload.getStringArray( "buildings" ) : null;
			if (buildings != null){
				for (String line : buildings){
					HomeBuilding hb = HomeBuilding.decode( line );
					if (hb != null && !hb.type.trap()) s.buildings.add( hb );
				}
			}
			String[] traps = payload.contains( "traps" ) ? payload.getStringArray( "traps" ) : null;
			if (traps != null){
				for (String line : traps){
					HomeBuilding trap = HomeBuilding.decode( line );
					if (trap != null && trap.type.trap()) s.traps.add( trap );
				}
			}

			String[] nodes = payload.contains( "nodes" ) ? payload.getStringArray( "nodes" ) : null;
			if (nodes != null){
				for (String line : nodes){
					HomeResourceNode node = HomeResourceNode.decode( line );
					if (node != null) s.nodes.add( node );
				}
			}

			String[] farms = payload.contains( "farms" ) ? payload.getStringArray( "farms" ) : null;
			if (farms != null){
				for (String line : farms){
					HomeFarmPlot plot = HomeFarmPlot.decode( line );
					if (plot != null) s.farms.add( plot );
				}
			}

			String[] livestock = payload.contains( "livestock" ) ? payload.getStringArray( "livestock" ) : null;
			if (livestock != null){
				for (String line : livestock){
					HomeLivestock live = HomeLivestock.decode( line );
					if (live != null) s.livestock.add( live );
				}
			}

			String[] units = payload.contains( "units" ) ? payload.getStringArray( "units" ) : null;
			if (units != null){
				for (String line : units){
					HomeSnapshot.UnitEntry unit = HomeSnapshot.UnitEntry.decode( line );
					if (unit != null) s.units.add( unit );
				}
			}

			return s;
		} catch (RuntimeException e){
			throw new HomeSnapshotException( HomeSnapshotException.BAD_PAYLOAD, e );
		}
	}

	/** Decode wire bytes directly, without a lossy trip through the desktop code page. */
	private static Bundle readPayload( byte[] raw, int payloadLen ) throws IOException {
		return Bundle.read( new ByteArrayInputStream( raw, 12, payloadLen ), StandardCharsets.UTF_8 );
	}

	//*************************** 列表编码 ***************************

	private static String[] encodeBuildings( Iterable<HomeBuilding> buildings ){
		ArrayList<String> out = new ArrayList<>();
		for (HomeBuilding hb : buildings){
			if (hb == null) continue;
			String line = hb.encode();
			if (line != null) out.add( line );
		}
		return out.toArray( new String[0] );
	}

	private static String[] encodeNodes( HomeSnapshot s ){
		ArrayList<String> out = new ArrayList<>();
		for (HomeResourceNode node : s.nodes){
			if (node == null) continue;
			String line = node.encode();
			if (line != null) out.add( line );
		}
		return out.toArray( new String[0] );
	}

	private static String[] encodeFarms( HomeSnapshot s ){
		ArrayList<String> out = new ArrayList<>();
		for (HomeFarmPlot plot : s.farms){
			if (plot == null) continue;
			String line = plot.encode();
			if (line != null) out.add( line );
		}
		return out.toArray( new String[0] );
	}

	private static String[] encodeLivestock( HomeSnapshot s ){
		ArrayList<String> out = new ArrayList<>();
		for (HomeLivestock live : s.livestock){
			if (live == null) continue;
			String line = live.encode();
			if (line != null) out.add( line );
		}
		return out.toArray( new String[0] );
	}

	private static String[] encodeUnits( HomeSnapshot s ){
		ArrayList<String> out = new ArrayList<>();
		for (HomeSnapshot.UnitEntry unit : s.units){
			if (unit == null) continue;
			String line = unit.encode();
			if (!line.isEmpty()) out.add( line );
		}
		return out.toArray( new String[0] );
	}

	//*************************** 工具 ***************************

	private static String stripWhitespace( String s ){
		StringBuilder sb = new StringBuilder( s.length() );
		for (int i = 0; i < s.length(); i++){
			char c = s.charAt( i );
			if (!Character.isWhitespace( c )) sb.append( c );
		}
		return sb.toString();
	}

	private static void putInt( byte[] b, int off, int v ){
		b[off]     = (byte) (v);
		b[off + 1] = (byte) (v >> 8);
		b[off + 2] = (byte) (v >> 16);
		b[off + 3] = (byte) (v >> 24);
	}

	private static int readInt( byte[] b, int off ){
		return (b[off] & 0xFF) | ((b[off + 1] & 0xFF) << 8)
				| ((b[off + 2] & 0xFF) << 16) | ((b[off + 3] & 0xFF) << 24);
	}

	// Base64（标准字母表 + '=' 填充）—— 避免老设备 API 级别限制
	private static final char[] B64 =
			"ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/".toCharArray();
	private static final int[] B64INV = new int[128];
	static {
		Arrays.fill( B64INV, -1 );
		for (int i = 0; i < 64; i++) B64INV[B64[i]] = i;
	}

	public static String base64Encode( byte[] data ){
		StringBuilder sb = new StringBuilder();
		int i = 0;
		while (i + 2 < data.length){
			int n = ((data[i] & 0xFF) << 16) | ((data[i + 1] & 0xFF) << 8) | (data[i + 2] & 0xFF);
			sb.append( B64[(n >> 18) & 63] ).append( B64[(n >> 12) & 63] )
			  .append( B64[(n >> 6) & 63] ).append( B64[n & 63] );
			i += 3;
		}
		int rem = data.length - i;
		if (rem == 1){
			int n = (data[i] & 0xFF) << 16;
			sb.append( B64[(n >> 18) & 63] ).append( B64[(n >> 12) & 63] ).append( "==" );
		} else if (rem == 2){
			int n = ((data[i] & 0xFF) << 16) | ((data[i + 1] & 0xFF) << 8);
			sb.append( B64[(n >> 18) & 63] ).append( B64[(n >> 12) & 63] )
			  .append( B64[(n >> 6) & 63] ).append( '=' );
		}
		return sb.toString();
	}

	public static byte[] base64Decode( String s ){
		int len = s.length();
		if (len == 0 || len % 4 != 0) throw new IllegalArgumentException();
		byte[] out = new byte[len / 4 * 3];
		int oi = 0;
		for (int i = 0; i < len; i += 4){
			int c0 = inv( s.charAt( i ) ), c1 = inv( s.charAt( i + 1 ) );
			int c2 = inv( s.charAt( i + 2 ) ), c3 = inv( s.charAt( i + 3 ) );
			if (c0 < 0 || c1 < 0) throw new IllegalArgumentException();
			out[oi++] = (byte) ((c0 << 2) | (c1 >> 4));
			if (s.charAt( i + 2 ) != '='){
				if (c2 < 0) throw new IllegalArgumentException();
				out[oi++] = (byte) ((c1 << 4) | (c2 >> 2));
			}
			if (s.charAt( i + 3 ) != '='){
				if (c3 < 0) throw new IllegalArgumentException();
				out[oi++] = (byte) ((c2 << 6) | c3);
			}
		}
		return Arrays.copyOf( out, oi );
	}

	private static int inv( char c ){
		return c < 128 ? B64INV[c] : -1;
	}
}
