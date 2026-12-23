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

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ChessUnit;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessChainLink;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuYin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.VaultGuardRobot;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRing;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HuYinSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HealthBar;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Random;

public class WndInfoMob extends WndTitledMessage {
	
	public WndInfoMob( Mob mob ) {

		super( new MobTitle( mob ), buildDesc( mob ), mob instanceof HuYin );
	}

	/**
	 * 描述文本：BOSS「时间领主」在英雄拥有灵视时，描述前追加一行"下回合将进行的动作"
	 * （玩家口径 2026-10-10：攻击 / 释放XX技能 / 其他动作）。其余单位保持原描述不变。
	 */
	private static String buildDesc( Mob mob ) {
		String base;
		if (mob.chessUnit != null) {
			// 棋局统一简短描述 + 技能描述（数值用 _..._ 渲染为黄色）
			base = com.shatteredpixel.shatteredpixeldungeon.ChessUnitInfo.shortDesc(mob.chessUnit.kind)
					+ "\n\n技能·" + com.shatteredpixel.shatteredpixeldungeon.ChessUnitInfo.skillName(mob.chessUnit.kind)
					+ "\n" + com.shatteredpixel.shatteredpixeldungeon.ChessUnitInfo.skillDesc(mob.chessUnit);
		} else {
			base = mob.info();
		}
		if (mob.chessUnit != null && mob.chessUnit.kind == ChessUnit.KIND_GUARD
				&& mob.chessUnit.star >= 3 && !mob.chessSummon) {
			ChessChainLink.CastCooldown cooldown = mob.buff(ChessChainLink.CastCooldown.class);
			String skill = Messages.get(ChessChainLink.class, "skill");
			String remaining = cooldown == null ? "" : " " + Messages.get(ChessChainLink.class,
					"cooldown", Math.max(0, (int) Math.ceil(cooldown.cooldown())));
			base = skill + remaining + "\n\n" + base;
		}
		if (mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.TimeLord
				&& Dungeon.level != null && Dungeon.level.heroMindVisionActive) {
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.TimeLord tl =
					(com.shatteredpixel.shatteredpixeldungeon.actors.mobs.TimeLord) mob;
			//文本硬编码：本模组新增文本用 Messages 偶发 I18NBundle 加载异常，与既有风格一致直接写中文
			String action;
			switch (tl.nextIntent()) {
				case com.shatteredpixel.shatteredpixeldungeon.actors.mobs.TimeLord.INTENT_BACKFLOW:
					action = "释放「回流」"; break;
				case com.shatteredpixel.shatteredpixeldungeon.actors.mobs.TimeLord.INTENT_DEATH:
					action = "释放「死亡将至」"; break;
				case com.shatteredpixel.shatteredpixeldungeon.actors.mobs.TimeLord.INTENT_REWIND:
					action = "释放「时间回溯」"; break;
				case com.shatteredpixel.shatteredpixeldungeon.actors.mobs.TimeLord.INTENT_CHAIN:
					action = "释放「魂锁之链」"; break;
				case com.shatteredpixel.shatteredpixeldungeon.actors.mobs.TimeLord.INTENT_OTHER:
					action = "其他动作"; break;
				default:
					action = "攻击"; break;
			}
			return "[灵视·预知] 下回合将：" + action + "\n\n" + base;
		}
		//鼠王财产事件房（2026-10-12）：灵视下，持黄金宝箱钥匙的皇家老鼠守卫描述追加一句黄色提示
		//（_文本_ = 标题色 0xFFFF44，即黄色）
		if (mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RoyalRatGuard
				&& ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RoyalRatGuard) mob).holdsKey()
				&& Dungeon.level != null && Dungeon.level.heroMindVisionActive) {
			base = base + "\n\n_该守卫身上挂了一个钥匙_";
		}
		//宝可梦模式：怪物信息页显示等级、性格、属性、特性与五属性
		if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active
				&& mob.alignment == com.shatteredpixel.shatteredpixeldungeon.actors.Char.Alignment.ENEMY){
			mob.ensurePokeProfile();
			com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetElement elem =
					com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetElement.values()[
							Math.max( 0, Math.min(
									com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetElement.values().length - 1,
									mob.pokeElement ) )];
			StringBuilder sb = new StringBuilder();
			String captureReason = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetCapture.blockReason(mob);
			if (captureReason != null) sb.append("捕获：").append(captureReason).append("\n");
			else sb.append("普通球捕获率：").append(Math.round(100 *
					com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetCapture.chance(mob, 0))).append("%\n");
			sb.append( "Lv." ).append( Math.max( 1, mob.pokeLevel ) )
					.append( "　性格：" )
					.append( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonNature
							.nameOf( mob.pokeNature ) )
					.append( "\n" );
			sb.append( "属性：" ).append( elem.cn ).append( "　特性：" );
			boolean any = false;
			for (int t : new int[]{ mob.pokeTrait1, mob.pokeTrait2 }){
				if (t < 0 || t >= com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetTrait.values().length) continue;
				if (any) sb.append( "/" );
				sb.append( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetTrait.values()[t].cn );
				any = true;
			}
			if (!any) sb.append( "无" );
			String five = com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonCombat
					.fiveStatLine( mob );
			if (!five.isEmpty()) sb.append( "\n" ).append( five );
			base = sb.append( "\n\n" ).append( base ).toString();
		}
		if (mob.chessUnit != null) {
			String attack = mob.chessUnit.attackMin + "–" + mob.chessUnit.attackMax;
			String gear = "";
			if (com.shatteredpixel.shatteredpixeldungeon.ChessLoot.active() && !mob.chessSummon) {
				com.shatteredpixel.shatteredpixeldungeon.ChessKit.Stats stats =
						mob.chessUnit.kit.stats(mob.chessUnit, mob, true);
				attack = (mob.chessUnit.attackMin + stats.minAttack) + "–" + (mob.chessUnit.attackMax + stats.maxAttack);
				gear = mob.chessUnit.kit.slotsText();
			}
			base = "星级 " + mob.chessUnit.star + "   生命 " + mob.HP + "/" + mob.HT
					+ "   攻击 " + attack + gear + "\n\n" + base;
		}
		return base;
	}
	
	private static class MobTitle extends Component {

		private static final int GAP	= 2;
		
		private Mob mob;
		private Image image;
		private RenderedTextBlock name;
		private HealthBar health;
		private BuffIndicator buffs;
		//宝可梦模式：野怪血条下方的蓝条
		private com.watabou.noosa.ColorBlock manaBg;
		private com.watabou.noosa.ColorBlock manaFill;
		private boolean showMana = false;
		//灵视属性面板：血条/Buff栏下方、描述上方的属性文本块（仅英雄拥有灵视来源时创建）
		private RenderedTextBlock stats;
		private String statsText = "";
		//属性文本节流（性能优化 2026-10-12）：此前窗口打开期间每帧重建整段字符串（含多次 Messages 查询与
		//命中/闪避计算），现按固定间隔刷新；0.2s 对数值显示无感知差异
		private float statsRefreshTimer = 0f;
		private static final float STATS_REFRESH_INTERVAL = 0.2f;
		private int[] dmgRange = {0, 0};
		private int[] defRange = {0, 0};
		
		public MobTitle( Mob mob ) {
			
			this.mob = mob;
			if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active) mob.ensurePokeProfile();
			
			String title = mob.chessUnit != null && !mob.chessBoss && !mob.chessSummon
					? mob.chessUnit.name() : Messages.titleCase(mob.name());
			name = PixelScene.renderTextBlock( title, 9 );
			name.hardlight( TITLE_COLOR );
			add( name );
			
			image = mob.sprite();
			if (image instanceof HuYinSprite) {
				image = ((HuYinSprite) image).portrait();
			}
			add( image );

			health = new HealthBar();
			health.level(mob);
			if (!Char.hasProp(mob, Char.Property.OBJECT)) add( health );

			//宝可梦模式：野生怪物带技能时，血条下方显示蓝条
			if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active
					&& !(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob)
					&& mob.pokeSkill1 != com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_NONE){
				showMana = true;
				manaBg = new com.watabou.noosa.ColorBlock( 1, 1, 0xFF102030 );
				add( manaBg );
				manaFill = new com.watabou.noosa.ColorBlock( 1, 1, 0xFF3D7BD6 );
				add( manaFill );
			}

			buffs = new BuffIndicator( mob, false );
			if (!Char.hasProp(mob, Char.Property.OBJECT)) add( buffs );

			if (showStats()){
				//区间只取一次：避免每帧重复调用怪物自身的结算函数
				dmgRange = rollRange( mob, true );
				defRange = rollRange( mob, false );
				stats = PixelScene.renderTextBlock( 6 );
				stats.hardlight( TITLE_COLOR );
				add( stats );
				statsText = buildStatsText();
			}
		}

		/**
		 * 灵视属性面板显示条件：敌对怪物 + 英雄当前拥有任一灵视/感知来源（宽松判定）。
		 * 排除 BOSS、MINIBOSS 与次级BOSS（宝库守卫机器人）。
		 */
		private boolean showStats(){
			if (mob == null) return false;
			if (Char.hasProp(mob, Char.Property.OBJECT)) return false;
			//玩家召唤物（亡灵术士的召唤骷髅）：查看时始终显示属性面板，无需灵视
			if (mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.necromancer.SummonedSkeleton) return true;
			//亡灵灯笼·亡灵召唤：召唤物始终显示详细数值（生命/攻击/防御/命中/闪避）
			if (mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LanternSummon) return true;
			//元素精灵：自身召唤物始终显示详细属性（复用召唤物统一判定；无灵视也可查看）
			if (Dungeon.hero != null
					&& Dungeon.hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.ELEMENTAL_ELF
					&& com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs.isSummon(mob)) return true;
			if (mob.alignment != Char.Alignment.ENEMY) return false;
			if (Char.hasProp(mob, Char.Property.BOSS) || Char.hasProp(mob, Char.Property.MINIBOSS)) return false;
			//本作"次级BOSS"=宝库守卫机器人
			if (mob instanceof VaultGuardRobot) return false;
			return Dungeon.level != null && Dungeon.level.heroMindVisionActive;
		}

		/** 属性文本：血量 + 攻击区间 + 防御区间 + 命中 + 闪避（血量/命中/闪避每帧实时更新） */
		private String buildStatsText(){
			StringBuilder sb = new StringBuilder();
			//无尽模式：敌方怪物在循环后命中/闪避复利增长，面板必须与实战同源显示
			float endlessAcc = endlessEnemy() ? Dungeon.endlessAccMul() : 1f;
			float endlessEva = endlessEnemy() ? Dungeon.endlessEvaMul() : 1f;
			sb.append( Messages.get( WndInfoMob.class, "stats_health", mob.HP, mob.HT ) );
			sb.append( '\n' ).append( Messages.get( WndInfoMob.class, "stats_attack", dmgRange[0], dmgRange[1] ) );
			sb.append( '\n' ).append( Messages.get( WndInfoMob.class, "stats_defense", defRange[0], defRange[1] ) );
			sb.append( '\n' ).append( Messages.get( WndInfoMob.class, "stats_accuracy",
					Math.round( mob.attackSkill( Dungeon.hero )
							* com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.accuracyMultiplier( mob )
							* endlessAcc ) ) );
			sb.append( '\n' ).append( Messages.get( WndInfoMob.class, "stats_evasion",
					Math.round( mob.defenseSkill( Dungeon.hero )
							* com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.evasionMultiplier( mob )
							* endlessEva ) ) );

			//宝可梦模式：灵视面板显示野怪技能与剩余冷却
			if (com.shatteredpixel.shatteredpixeldungeon.PokemonMode.active
					&& !(mob instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.TamedMob)){
				for (int slot = 0; slot < 3; slot++){
					int id = mob.pokeSkillAt( slot );
					if (id == com.shatteredpixel.shatteredpixeldungeon.PokemonMode.SKILL_NONE) continue;
					int cd = mob.pokeSkillCdAt( slot );
					sb.append( '\n' ).append( "技能" ).append( slot + 1 ).append( "：" )
							.append( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef.nameOf( id ) )
							.append( "（" ).append( cd > 0 ? "冷却 " + cd : "就绪" ).append( "）" );
				}
				if (mob.pokePassive != com.shatteredpixel.shatteredpixeldungeon.PokemonMode.PASSIVE_NONE){
					sb.append( '\n' ).append( "被动：" )
							.append( com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PetSkillDef
									.nameOf( mob.pokePassive ) );
				}
			}

			return sb.toString();
		}

		/** 无尽模式：当前是否为会吃循环加成的敌方怪物 */
		private boolean endlessEnemy(){
			return Dungeon.endless && Dungeon.endlessLoops > 0
					&& mob.alignment == com.shatteredpixel.shatteredpixeldungeon.actors.Char.Alignment.ENEMY;
		}

		/** 取怪物攻击/防御区间：子类纯实现 → 区间捕获 → 单次取值兜底 */
		private static int[] rollRange( Mob mob, boolean attack ){
			int[] r = attack ? mob.displayDamageRange() : mob.displayDefenseRange();
			if (r == null || r.length != 2){
				r = capturedRange( mob, attack );
			}
			if (r == null){
				try {
					int v = attack ? mob.damageRoll() : mob.drRoll();
					r = new int[]{ Math.max(0, v), Math.max(0, v) };
				} catch (Throwable t){
					r = new int[]{ 0, 0 };
				}
			}
			r = order( r );

			//召唤物攻击增幅（召唤物戒指 + 词条"召唤物增幅"）：该乘算只在 Char.attack() 里做，
			//damageRoll() 不含，因此信息页需在此另行乘算——否则召唤物显示的攻击区间不随增幅变化。
			//统一走 AttackPower（攻击力属性统一层）⇒ 面板与结算同源。
			if (attack){
				int flat = com.shatteredpixel.shatteredpixeldungeon.actors.hero.AttackPower.summonFlatAttack( mob );
				float mult = com.shatteredpixel.shatteredpixeldungeon.actors.hero.AttackPower.summonMultiplier( mob );
				if (flat != 0 || mult != 1f){
					r[0] = Math.max( 0, Math.round( (r[0] + flat) * mult ) );
					r[1] = Math.max( 0, Math.round( (r[1] + flat) * mult ) );
				}
			}

			//怪物词条：攻击区间 +（最小端/最大端）；防御区间 +（下限/上限）
			//与结算同源（AttackPower / MobAffixFuncs），保证"面板=实际"。
			if (attack){
				int addMin = com.shatteredpixel.shatteredpixeldungeon.actors.hero.AttackPower.mobAffixFlat( mob, false );
				int addMax = com.shatteredpixel.shatteredpixeldungeon.actors.hero.AttackPower.mobAffixFlat( mob, true );
				if (addMin != 0 || addMax != 0){
					r[0] = Math.max( 0, r[0] + addMin );
					r[1] = Math.max( 0, r[1] + addMax );
				}
			} else {
				int addMin = com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.defenseBonusMin( mob );
				int addMax = com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.defenseBonusMax( mob );
				if (addMin != 0 || addMax != 0){
					r[0] = Math.max( 0, r[0] + addMin );
					r[1] = Math.max( 0, r[1] + addMax );
				}
			}
			//无尽模式：攻击区间乘循环伤害倍率（与 Char.damage 的统一乘区同源）
			if (attack && Dungeon.endless && Dungeon.endlessLoops > 0
					&& mob.alignment == com.shatteredpixel.shatteredpixeldungeon.actors.Char.Alignment.ENEMY){
				float endless = Dungeon.endlessDmgMul();
				r[0] = (int)Math.min(Integer.MAX_VALUE - 1, Math.round(r[0] * (double)endless));
				r[1] = (int)Math.min(Integer.MAX_VALUE - 1, Math.round(r[1] * (double)endless));
			}

			//黑暗降临：黑暗怪攻击/防御随阶数成长（与 Char.attack/Char.damage 的结算点同源）
			if (mob.darkStage > 0){
				float mul = attack
						? com.shatteredpixel.shatteredpixeldungeon.DarknessMode.attackMul( mob.darkStage )
						: com.shatteredpixel.shatteredpixeldungeon.DarknessMode.defenseMul( mob.darkStage );
				r[0] = (int)Math.min(Integer.MAX_VALUE - 1, Math.round(r[0] * (double)mul));
				r[1] = (int)Math.min(Integer.MAX_VALUE - 1, Math.round(r[1] * (double)mul));
			}

			//词条加值后重新排序，保证显示区间不倒挂
			return order( r );
		}

		/**
		 * 区间捕获：捕获模式下 NormalIntRange 只记录参数并返回下限，不消耗任何随机数，
		 * 因此可精确取得区间且不会改变游戏随机流。异常时同样必须复位捕获状态。
		 */
		private static int[] capturedRange( Mob mob, boolean attack ){
			int[] r = null;
			boolean failed = false;
			Random.beginRangeCapture();
			try {
				if (attack) mob.damageRoll();
				else        mob.drRoll();
			} catch (Throwable t){
				failed = true;
			} finally {
				r = Random.endRangeCapture();
			}
			return failed ? null : r;
		}

		private static int[] order( int[] r ){
			int min = Math.min( r[0], r[1] );
			int max = Math.max( r[0], r[1] );
			return new int[]{ Math.max(0, min), Math.max(0, max) };
		}

		//每帧刷新，使诅咒层数/生命变化实时反映在血条上（含紫色诅咒覆盖条）
		@Override
		public void update() {
			super.update();
			if (mob != null && mob.isAlive() && mob.isActive()){
				health.level(mob);
				if (showMana && manaFill != null && manaBg != null){
					float ratio = mob.pokeManaMax > 0
							? Math.max( 0f, Math.min( 1f, mob.pokeMana / (float)mob.pokeManaMax ) ) : 0f;
					manaFill.size( manaBg.width() * ratio, 1 );
				}
			}
			//灵视属性面板：血量/命中/闪避实时刷新，文本无变化时不重建
			//性能优化（2026-10-12）：整段字符串构建按固定间隔节流，避免窗口打开期间每帧重建
			if (stats != null && mob != null && mob.isAlive()){
				statsRefreshTimer -= Game.elapsed;
				if (statsRefreshTimer <= 0f){
					statsRefreshTimer = STATS_REFRESH_INTERVAL;
					String s = buildStatsText();
					if (!s.equals( statsText )){
						statsText = s;
						stats.text( s );
					}
				}
			}
		}
		
		@Override
		protected void layout() {
			
			image.x = 0;
			image.y = Math.max( 0, name.height() + health.height() - image.height() );

			float w = width - image.width() - GAP;

			name.setPos(x + image.width() + GAP,
					image.height() > name.height() ? y +(image.height() - name.height()) / 2 : y);

			health.setRect(image.width() + GAP, name.bottom() + GAP, w, health.height());

			float barBottom = health.bottom();
			if (showMana && manaBg != null){
				manaBg.x = health.left();
				manaBg.y = health.bottom() + 1;
				manaBg.size( health.width(), 1 );
				manaFill.x = manaBg.x;
				manaFill.y = manaBg.y;
				float ratio = mob.pokeManaMax > 0
						? Math.max( 0f, Math.min( 1f, mob.pokeMana / (float)mob.pokeManaMax ) ) : 0f;
				manaFill.size( health.width() * ratio, 1 );
				barBottom = manaBg.y + 1;
			}

			buffs.maxBuffs = 50; //infinite, effectively
			buffs.setRect(name.right(), name.bottom() - BuffIndicator.SIZE_SMALL-2, w - name.width(), 8);

			//If buff bar doesn't have enough room, move it below
			if (!buffs.allBuffsVisible()){
				buffs.setRect(0, barBottom, width, 8);
				height = Math.max(image.y + image.height(), buffs.bottom());
			} else {
				height = Math.max(image.y + image.height(), barBottom);
			}

			//灵视属性面板：属性块排在血条/Buff栏下方，描述文字由父类自动排到本组件下方
			if (stats != null){
				stats.maxWidth( (int)width );
				if (!statsText.equals( stats.text() )) stats.text( statsText );
				stats.setPos( x, height + GAP );
				height = Math.max( height, stats.bottom() );
			}
		}
	}
}
