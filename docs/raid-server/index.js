const OSS = require('ali-oss');
const zlib = require('zlib');
const crypto = require('crypto');

const REGION = process.env.OSS_REGION;   // 例：oss-cn-hangzhou
const BUCKET = process.env.OSS_BUCKET;   // 例：laowang-raid

const HOUR = 3600 * 1000;
const ATTACK_WINDOW = 4 * HOUR;          // 进攻次数滚动窗口
const NOMAD_WINDOW = ATTACK_WINDOW * 9 / 10;
const DEFENSE_WINDOW = 4 * HOUR;
const RENAME_CD = 7 * 24 * HOUR;         // 改名冷却
const FREE_SEARCH = 3;                   // 每日免费搜索
const MAX_ATTACKS = 2;                   // 每 4 小时进攻次数
// 虾哥地牢 1.2.6 的构建号为 1256。后续可在函数环境中提高门槛。
const MIN_RAID_VERSION = Math.max(1256, raidVersion(process.env.MIN_RAID_VERSION));

function raidVersion(raw) {
  if (typeof raw !== 'string' || !/^[1-9][0-9]{0,9}$/.test(raw)) return 0;
  const code = Number(raw);
  return code <= 2147483647 ? code : 0;
}

const PRODUCER_RESOURCES = new Map([['LUMBER', 0], ['MINE', 1], ['MILL', 2], ['ALCHEMY_FACTORY', 6]]);
const PRODUCER_ID = /^p([a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12})$/;

// FC 绑定了角色后，context.credentials 就是临时凭证，不要写死 AK
function oss(context) {
  const c = context.credentials || {};
  return new OSS({
    region: REGION,
    bucket: BUCKET,
    accessKeyId: c.accessKeyId,
    accessKeySecret: c.accessKeySecret,
    stsToken: c.securityToken,
    secure: true
  });
}

function resp(status, body) {
  return {
    statusCode: status,
    headers: { 'content-type': 'text/plain; charset=utf-8' },
    body: body || ''
  };
}

function text(event) {
  let b = event.body || '';
  if (event.isBase64Encoded) b = Buffer.from(b, 'base64').toString('utf8');
  return b;
}

function idOf(v) {
  if (typeof v !== 'string') return null;
  const s = v.trim();
  if (!s || s.length > 128) return null;
  return encodeURIComponent(s);
}

//*************************** 快照解析 + 战力重算（与客户端 HomePower 同系数） ***************************

const SNAP_MAGIC = 'HOME';
const SNAP_FORMAT = 1;
const ADVANCED_COMBAT_FORMAT = 2;
const TRAINING_COMBAT_FORMAT = 3;
const FLY_AND_SPEAR_FORMAT = 4;
const GARRISON_COMBAT_FORMAT = 5;
const BATTLE_POTION_COMBAT_FORMAT = 6;
const UNIVERSITY_COMBAT_FORMAT = 7;
const BREW_RECIPES = new Map(Object.entries({
  frost: [130, 15 * 60000], healing: [80, 20 * 60000],
  sight: [60, 15 * 60000], disruption: [165, 60 * 60000]
}));
const BREW_ID = /^[a-f0-9]{8}(?:-[a-f0-9]{4}){3}-[a-f0-9]{12}$/;
function supportsCombat(query, format) {
  if (format >= GARRISON_COMBAT_FORMAT) {
    return query.combat === '2' && query.training === '1' && query.flySpear === '1' && query.garrison === '1'
      && (format < BATTLE_POTION_COMBAT_FORMAT || query.battlePotions === '1')
      && (format < UNIVERSITY_COMBAT_FORMAT || query.universityCombat === '1');
  }
  if (format === TRAINING_COMBAT_FORMAT || format === FLY_AND_SPEAR_FORMAT) {
    return query.combat === '2' && query.training === '1'
      && (format === TRAINING_COMBAT_FORMAT || query.flySpear === '1');
  }
  return format !== ADVANCED_COMBAT_FORMAT || query.combat === '2';
}
const SNAP_SALT = 0x484F4D45; // "HOME"，与 HomeSnapshotCodec.SALT 一致
const MAX_TROOP_LEVEL = 10;

const CRC_TABLE = (() => {
  const t = new Int32Array(256);
  for (let n = 0; n < 256; n++) {
    let c = n;
    for (let k = 0; k < 8; k++) c = (c & 1) ? (0xEDB88320 ^ (c >>> 1)) : (c >>> 1);
    t[n] = c;
  }
  return t;
})();

function crc32(buf) {
  let c = 0xFFFFFFFF;
  for (let i = 0; i < buf.length; i++) c = CRC_TABLE[(c ^ buf[i]) & 0xFF] ^ (c >>> 8);
  return (c ^ 0xFFFFFFFF) >>> 0;
}

function readIntLE(b, o) {
  return b[o] | (b[o + 1] << 8) | (b[o + 2] << 16) | (b[o + 3] << 24);
}

// 兵种基础值：[hp, minDamage, maxDamage, defenseRate]，与 HomeTroop 枚举一致
const TROOP_STATS = {
  soldier: [20, 3, 8, 0.20],
  archer: [15, 4, 10, 0],
  cheetah_patrol: [30, 2, 6, 0.20],
  gnoll_shield: [15, 3, 8, 0.30],
  snake: [5, 1, 3, 0],
  skeleton_shield: [20, 2, 7, 0.20],
  skeleton_bomber: [15, 10, 20, 0],
  bat: [10, 1, 4, 0],
  rat: [5, 1, 3, 0],
  crab: [20, 3, 7, 0.20],
  hermit_crab: [35, 4, 9, 0.20],
  slime: [30, 4, 8, 0],
  corrosive_slime: [18, 1, 3, 0],
  dragonfly: [20, 10, 15, 0],
  fly: [65, 5, 10, 0],
  spear_goblin: [16, 6, 12, 0],
  eagle: [32, 9, 19, 0],
  skeleton_balloon: [45, 20, 25, 0],
  dm200: [70, 3, 6, 0]
};

//*************************** 云端数值配置（2026-12-02 家园数值热更新） ***************************

// 与客户端 HomeBalance.URL 同源：gengxing11 桶根目录 home_balance.json（公共读）
const BALANCE_URL = 'https://gengxing11.oss-cn-chengdu.aliyuncs.com/home_balance.json';
const BALANCE_TTL = 5 * 60 * 1000; // 5 分钟内存缓存
let balance = null;
let balanceAt = 0;

async function loadBalance() {
  if (balance && Date.now() - balanceAt < BALANCE_TTL) return balance;
  try {
    const res = await fetch(BALANCE_URL, { signal: AbortSignal.timeout(2500), headers: { 'Cache-Control': 'no-cache' } });
    if (res.ok) {
      const json = await res.json();
      if (json && typeof json === 'object') { balance = json; balanceAt = Date.now(); }
    }
  } catch (e) { /* 拉取失败沿用上次配置/内置默认表 */ }
  return balance;
}

function num(v, d) { return v != null && Number.isFinite(Number(v)) ? Number(v) : d; }

function arrAt(arr, lv, fallback) {
  return Array.isArray(arr) && arr.length ? Math.max(0, arr[clamp(lv, 1, arr.length) - 1]) : fallback;
}

function troopStats(key) {
  const cfg = balance && balance.troops && balance.troops[key];
  if (cfg && typeof cfg === 'object') {
    const hp = num(cfg.hp, NaN), mn = num(cfg.dmgMin, NaN), mx = num(cfg.dmgMax, NaN), dr = num(cfg.defenseRate, NaN);
    if (Number.isFinite(hp) && Number.isFinite(mn) && Number.isFinite(mx) && Number.isFinite(dr)) {
      return [Math.max(0, hp), Math.max(0, mn), Math.max(mn, mx), clamp(dr, 0, 1)];
    }
  }
  return TROOP_STATS[key];
}

function clamp(v, lo, hi) { return Math.max(lo, Math.min(hi, v)); }

// 与 HomeBuilding.defenseHp() 一致（优先云端 buildings[type].hp 表）
function defenseHp(type, level) {
  const lv = Math.max(1, level || 1);
  const cfg = balance && balance.buildings && balance.buildings[type];
  if (cfg && Array.isArray(cfg.hp) && cfg.hp.length && (type !== 'BARRACKS' || lv <= cfg.hp.length)) {
    return Math.max(0, cfg.hp[clamp(lv, 1, cfg.hp.length) - 1]);
  }
  switch (type) {
    case 'CAMP': return 2400 + 600 * (lv - 1);
    case 'TRAINING_GROUND':
    case 'UNIVERSITY': return 150 + 10 * (clamp(lv, 1, 5) - 1);
    case 'WALL': return 50 + 10 * (clamp(lv, 1, 5) - 1);
    case 'TOWER':
    case 'CRYSTAL_TOWER':
    case 'SPEAR_TOWER': return 260 * lv;
    case 'ARCHER_TOWER': return [100, 125, 250][clamp(lv - 1, 0, 2)];
    case 'CANNON_TOWER': return [100, 120, 140, 180, 200][clamp(lv, 1, 5) - 1];
    case 'ALCHEMY': return [100, 110, 120, 130, 140, 160][clamp(lv, 1, 6) - 1];
    case 'WOOD_STORAGE':
    case 'STONE_STORAGE':
    case 'FOOD_STORAGE': return 75;
    case 'BARRACKS': return 240 * lv;
    case 'POTION_ROOM': return 180;
    case 'BATTLE_POTION_ROOM': return 60 + 10 * clamp(lv, 1, 6);
    case 'MINE': return [100, 125, 140, 150, 160][clamp(lv, 1, 5) - 1];
    case 'LUMBER': return [100, 130, 160, 190, 210][clamp(lv, 1, 5) - 1];
    case 'ALCHEMY_FACTORY':
    case 'ALCHEMY_STORAGE': return arrAt([70, 80, 90, 100, 110], lv, 70);
    case 'MILL': return [100, 120, 130, 140, 150][clamp(lv, 1, 5) - 1];
    default: return 180 * lv;
  }
}

// 与 HomePower.buildingPower() 的塔/兵营/仓库加成一致（优先云端 buildings[type] 字段）
function buildingExtra(type, level) {
  const lv = Math.max(1, level || 1);
  const cfg = balance && balance.buildings && balance.buildings[type] || null;
  const i3 = clamp(lv, 1, 3) - 1;
  switch (type) {
    case 'TOWER': return arrAt(cfg && cfg.towerDamage, lv, 14 + 6 * lv) * 10;
    case 'CRYSTAL_TOWER': return arrAt(cfg && cfg.crystalLaserDamage, lv, [20, 40, 55][i3]) * 10;
    case 'SPEAR_TOWER': return (arrAt(cfg && cfg.spearDamageMin, lv, [6, 8, 10][i3]) + arrAt(cfg && cfg.spearDamageMax, lv, [10, 18, 32][i3])) / 2 * 10;
    case 'ARCHER_TOWER': {
      const j = clamp(lv - 1, 0, 2);
      const count = (cfg && Array.isArray(cfg.archerCount) && cfg.archerCount.length) ? arrAt(cfg.archerCount, lv, 0) : (lv >= 2 ? 2 : 1);
      return (arrAt(cfg && cfg.archerDamageMin, lv, [1, 2, 3][j]) + arrAt(cfg && cfg.archerDamageMax, lv, [3, 5, 8][j])) / 2 * count * 10;
    }
    case 'CANNON_TOWER': {
      return (arrAt(cfg && cfg.cannonDamageMin, lv, [15, 20, 25, 30, 35][clamp(lv, 1, 5) - 1]) + arrAt(cfg && cfg.cannonDamageMax, lv, [21, 25, 30, 35, 40][clamp(lv, 1, 5) - 1])) / 2 * 10;
    }
    case 'BARRACKS': return (num(cfg?.barracksPopBase, 20) + (clamp(lv, 1, 5) - 1) * num(cfg?.barracksPopPerLevel, 2)) * 5;
    case 'WOOD_STORAGE':
    case 'STONE_STORAGE':
    case 'FOOD_STORAGE': return num(cfg && cfg.storageBonusPerLevel, 100) * clamp(lv, 1, 3) * 0.3;
    case 'ALCHEMY_STORAGE': return arrAt(cfg && cfg.storageBonus, lv,
      arrAt([100, 150, 200, 250, 300], lv, 100)) * 0.3;
    default: return 0;
  }
}

function buildingLinePower(line) {
  const p = String(line || '').split('|');
  if (p.length < 7) return 0;
  if (p[9] === '1') return 0; // 已损坏计 0
  const level = parseInt(p[5], 10) || 1;
  // Construction target 1 has no capacity yet. During an upgrade the old
  // level remains operational (HomeBuilding.populationCap / storageBonus).
  const noCapacity = p[11] === '1' && (p[0] === 'BARRACKS' || p[0].endsWith('_STORAGE'));
  return Math.round(defenseHp(p[0], level) + (noCapacity ? 0 : buildingExtra(p[0], level)));
}

function unitLinePower(line) {
  const p = String(line || '').split('|');
  const st = troopStats(p[0]);
  if (!st) return 0;
  const level = clamp(parseInt(p[1] || '1', 10) || 1, 1, MAX_TROOP_LEVEL);
  const [hp, mn, mx, dr] = st;
  // HomePower.unitPower uses Java floats, including intermediate products.
  const f = Math.fround;
  const base = f(hp * 10 + (mn + mx) * 10 + f(f(hp * f(dr)) * 10));
  return Math.round(f(base * f(1 + f(f(0.15) * (level - 1)))));
}

/** 客户端快照码 → Bundle JSON；格式/校验不符直接抛错。 */
function decodeSnapshot(code) {
  const raw = Buffer.from(String(code || '').trim(), 'base64');
  if (raw.length < 16 || raw.toString('latin1', 0, 4) !== SNAP_MAGIC) throw new Error('BAD_MAGIC');
  const format = readIntLE(raw, 4);
  if (format < SNAP_FORMAT || format > UNIVERSITY_COMBAT_FORMAT) throw new Error('BAD_FORMAT');
  const len = readIntLE(raw, 8);
  if (len <= 0 || 12 + len + 4 > raw.length) throw new Error('BAD_PAYLOAD');
  const expect = (crc32(raw.subarray(0, 12 + len)) ^ SNAP_SALT) >>> 0;
  if ((readIntLE(raw, 12 + len) >>> 0) !== expect) throw new Error('BAD_CHECKSUM');
  const snapshot = JSON.parse(zlib.gunzipSync(raw.subarray(12, 12 + len)).toString('utf8'));
  snapshot.combatFormat = format;
  return snapshot;
}

function universityId(snapshot) {
  for (const line of (snapshot.buildings || [])) {
    const fields = String(line).split('|');
    const id = fields[fields.length - 1];
    if (fields[0] === 'UNIVERSITY' && /^u[a-f0-9-]{36}$/.test(id)) return id.slice(1);
  }
  return '';
}

function raidBrewing(snapshot) {
  if (snapshot.combatFormat < BATTLE_POTION_COMBAT_FORMAT) return null;
  for (const line of (snapshot.buildings || [])) {
    const fields = String(line).split('|');
    if (fields[0] !== 'BATTLE_POTION_ROOM' || fields[9] === '1') continue;
    const room = fields.slice(11).find(field => field.startsWith('p') && BREW_ID.test(field.slice(1)));
    if (!room) continue;
    const jobs = [];
    const ids = new Set();
    for (const row of Array.isArray(snapshot.brew) ? snapshot.brew.slice(0, 7) : []) {
      const fields = String(row).split('|');
      const [id, type, rawStart, modifier] = fields;
      const researched = snapshot.combatFormat >= UNIVERSITY_COMBAT_FORMAT && fields.length === 4 && modifier === 'recipe';
      if (fields.length !== 3 && !researched) continue;
      const start = Number(rawStart);
      const recipe = BREW_RECIPES.get(type);
      if (!BREW_ID.test(id) || ids.has(id) || !recipe || !Number.isSafeInteger(start) || start <= 0) continue;
      const price = researched ? Math.ceil(recipe[0] * 95 / 100) : recipe[0];
      const duration = researched ? recipe[1] * 9 / 10 : recipe[1];
      if (start + duration <= snapshot.time || start > snapshot.time + 7 * 3600000) continue;
      ids.add(id);
      jobs.push({id, start, end: start + duration, price});
    }
    return {room: room.slice(1), dest: fields[0] + '@' + fields[1] + ',' + fields[2], jobs};
  }
  return null;
}

function raidResearch(snapshot) {
  const technologies = new Set(Array.isArray(snapshot.technologies) ? snapshot.technologies : []);
  const producerIds = new Set();
  const intactBuildings = new Set();
  let universityReady = false;
  for (const line of (snapshot.buildings || [])) {
    const fields = String(line).split('|');
    const constructing = fields[11] === '1';
    if (fields[9] !== '1') {
      intactBuildings.add(fields[0] + '@' + fields[1] + ',' + fields[2]);
      if (fields[0] === 'UNIVERSITY' && !constructing) universityReady = true;
    }
    if (!PRODUCER_RESOURCES.has(fields[0]) || constructing || fields.some(field => /^b\d+$/.test(field))) continue;
    const match = fields.slice(11).map(field => PRODUCER_ID.exec(field)).find(Boolean);
    if (match) producerIds.add(match[1]);
  }
  return {
    nomad: universityReady && technologies.has('nomad'),
    eradication: universityReady && technologies.has('eradication')
      && technologies.has('killing_totem') && technologies.has('plunder'),
    producerIds: [...producerIds],
    intactBuildings: producerIds.size ? [...intactBuildings] : []
  };
}

function validProductionBlockade(report, ticket) {
  const candidates = ticket.blockade;
  const selected = report.blockadedProducers;
  if (!candidates || report.stars !== 3 || !Array.isArray(selected)
      || selected.length !== Math.min(2, candidates.producerIds.length)
      || new Set(selected).size !== selected.length
      || !selected.every(id => candidates.producerIds.includes(id))
      || !Number.isSafeInteger(report.time) || report.time <= 0 || !Array.isArray(report.dest)) return false;
  const intact = new Set(candidates.intactBuildings);
  const destroyed = new Set(report.dest.filter(entry => intact.has(entry)));
  if ([...destroyed].some(entry => entry.startsWith('CAMP@')) && report.camp === true) return true;
  return intact.size > 0 && destroyed.size * 100 >= intact.size * 90;
}

/** 服务端按快照重算战力（忽略客户端上报值）。 */
function snapshotPower(snap) {
  let total = 0;
  for (const line of (snap.buildings || [])) total += buildingLinePower(line);
  for (const line of (snap.units || [])) total += unitLinePower(line);
  return total;
}

function validRaidTechnologyReport(report) {
  const hasBonus = report.plunderBalance !== undefined || report.plunderStock !== undefined;
  if (report.totemRepair !== undefined && (report.totemRepair !== true || report.stars !== 3
      || report.camp !== true || !Array.isArray(report.dest)
      || !report.dest.some(entry => typeof entry === 'string' && /^CAMP@\d+,\d+$/.test(entry)))) return false;
  if (!hasBonus) return true;

  const resourceCount = 7;
  const validAmounts = (values, count) => Array.isArray(values) && values.length === count
    && values.every(value => Number.isSafeInteger(value) && value >= 0 && value <= 2147483647);
  const destinations = report.dest;
  if (!validAmounts(report.loss, resourceCount) || !validAmounts(report.plunderBalance, resourceCount)
      || !Array.isArray(destinations) || destinations.length > 4096
      || !validAmounts(report.plunderStock, destinations.length)) return false;
  const inventory = report.stockLoss === undefined ? destinations.map(() => 0) : report.stockLoss;
  if (!validAmounts(inventory, destinations.length) || report.plunderBalance[3] !== 0) return false;
  const base = report.loss.slice();
  const bonus = report.plunderBalance.slice();
  for (let i = 0; i < destinations.length; i++) {
    const entry = typeof destinations[i] === 'string' ? destinations[i] : '';
    const index = PRODUCER_RESOURCES.get(entry.split('@', 1)[0]);
    if (report.plunderStock[i] > 0 && (index === undefined || inventory[i] <= 0)) return false;
    if (index !== undefined) {
      base[index] += inventory[i];
      bonus[index] += report.plunderStock[i];
    }
  }
  return bonus.every((amount, index) => amount <= Math.floor(base[index] / 20)
    && (report.plunderBalance[index] === 0 || report.loss[index] > 0));
}

/** 大本营是否已损坏（损坏的基地不进匹配池）。 */
function isCampDamaged(snap) {
  for (const line of (snap.buildings || [])) {
    const p = String(line || '').split('|');
    if (p[0] === 'CAMP' && p[9] === '1') return true;
  }
  return false;
}

// 北京时间日期（免费搜索按天重置）
function validName(name) {
  const length = Array.from(name).length;
  return length >= 2 && length <= 8 && !/[|\x00-\x1f\x7f-\x9f]/u.test(name);
}

function profileName(profile) {
  if (!profile) return '';
  if (typeof profile.name !== 'string') throw new Error('INVALID_PROFILE');
  const name = profile.name.trim();
  return validName(name) ? name : '';
}

function renameTime(profile) {
  const at = Number(profile && profile.renameAt);
  return Number.isSafeInteger(at) && at > 0 && at <= Date.now() ? at : 0;
}

function dayKey() {
  return new Date(Date.now() + 8 * HOUR).toISOString().slice(0, 10);
}

async function putJson(client, key, value) {
  await client.put(key, Buffer.from(JSON.stringify(value), 'utf8'));
}

async function optionalJson(client, key) {
  try {
    return JSON.parse((await client.get(key)).content.toString('utf8'));
  } catch (error) {
    if (error.code === 'NoSuchKey' || error.status === 404) return null;
    throw error;
  }
}

async function writeOnce(client, key, value) {
  try {
    await client.put(key, Buffer.from(JSON.stringify(value), 'utf8'), {headers: {'x-oss-forbid-overwrite': 'true'}});
    return value;
  } catch (error) {
    if (error.status !== 409 && error.code !== 'FileAlreadyExists') throw error;
    const existing = await optionalJson(client, key);
    if (existing === null) throw error;
    return existing;
  }
}

// OSS supports create-if-absent, not a transaction across two mutable objects.
// A lexicographically first, immutable version is authoritative. Legacy base/meta
// objects are mirrors for older deployments, never the source of a v2 decision.
const LEASE_MS = 15 * 60_000;
// New raids must agree on one settlement protocol in both directions. A
// pre-upgrade ticket keeps its original rules when either player updates.
function matchesSettlement(q, meta) {
  const sync2 = q.sync === '2';
  return sync2 === (meta.sync2 === true) && (sync2 || q.requireReceipt !== '1');
}

const versionKey = (prefix, n) => prefix + String(Number.MAX_SAFE_INTEGER - n).padStart(16, '0') + '.json';
const basePrefix = owner => 'meta/' + owner + '/';
const leasePrefix = owner => 'raid-leases/' + owner + '/';
const ticketKey = token => 'raid-tickets/' + token + '.json';
const noOverwrite = {headers: {'x-oss-forbid-overwrite': 'true'}};
const conflict = e => e.status === 409 || e.code === 'FileAlreadyExists';

async function head(client, prefix) {
  for (let n = 0; n < 3; n++) {
    const page = await client.list({prefix, 'max-keys': 1});
    const first = page.objects?.[0];
    if (!first) return null;
    const value = await optionalJson(client, first.name);
    if (value && value.state !== 'retired') return value;
    // A concurrent upload may have pruned the predecessor after our list.
  }
  throw new Error('HEAD_UNAVAILABLE');
}

async function baseMeta(client, owner) {
  return await head(client, basePrefix(owner)) || optionalJson(client, 'meta/' + owner + '.json');
}

async function readBase(client, owner, meta) {
  const key = meta.contentKey || 'bases/' + owner + '.txt';
  return (await client.get(key)).content.toString('utf8').trim();
}

function staleSnapshot(time) { return resp(409, 'STALE_SNAPSHOT\t' + time); }

async function publishBase(client, owner, code, meta) {
  const stamp = meta.snapshotTime;
  if (!Number.isSafeInteger(stamp) || stamp <= 0) return resp(400, 'BAD_SNAPSHOT');
  const previous = await baseMeta(client, owner);
  if (previous && previous.snapshotTime > stamp) return staleSnapshot(previous.snapshotTime);
  const hash = crypto.createHash('sha256').update(code).digest('hex');
  if (previous?.snapshotTime === stamp && (previous.hash ? previous.hash !== hash
      : await readBase(client, owner, previous) !== code)) return staleSnapshot(stamp);

  // Only publish a reference after its immutable content is durable. Two contenders
  // at the exact same time cannot replace each other's payload.
  meta.hash = hash;
  meta.contentKey = 'raid-bases/' + owner + '/' + stamp + '-' + hash + '.txt';
  try { await client.put(meta.contentKey, Buffer.from(code, 'utf8'), noOverwrite); }
  catch (e) { if (!conflict(e)) throw e; }
  const prefix = basePrefix(owner);
  const saved = await writeOnce(client, versionKey(prefix, stamp), meta);
  if (saved.hash !== hash) {
    await client.delete(meta.contentKey);
    return staleSnapshot(stamp);
  }

  // If a slow mirror write crossed another upload, repair it from the latest
  // committed snapshot. Neither matchmaking nor starts trust these mirrors.
  for (let n = 0; n < 4; n++) {
    const latest = await head(client, prefix);
    if (!latest) throw new Error('HEAD_UNAVAILABLE');
    const body = latest.hash === hash ? code : await readBase(client, owner, latest);
    await client.put('bases/' + owner + '.txt', Buffer.from(body, 'utf8'));
    await putJson(client, 'meta/' + owner + '.json', latest);
    const check = await head(client, prefix);
    if (check?.snapshotTime !== latest.snapshotTime) continue;
    const old = stamp < latest.snapshotTime ? saved : previous;
    if (old?.contentKey && old.snapshotTime < latest.snapshotTime) {
      try {
        await client.delete(versionKey(prefix, old.snapshotTime));
        await client.delete(old.contentKey);
      } catch (_) { /* obsolete immutable data cannot become current */ }
    }
    return stamp === latest.snapshotTime ? resp(200, 'OK') : staleSnapshot(latest.snapshotTime);
  }
  throw new Error('UPDATES_BUSY');
}

function snapshotIds(snapshot) {
  const ids = Object.create(null);
  for (const row of snapshot.buildings || []) {
    const fields = String(row).split('|');
    const id = fields.slice(11).find(v => /^[ipu][a-f0-9-]{36}$/.test(v));
    if (id) ids[fields[0] + '@' + fields[1] + ',' + fields[2]] = id.slice(1);
  }
  return ids;
}

// Every transition contends for precisely one immutable next generation.
// In particular there is no lock delete that could remove a successor's lease.
async function advanceVersion(client, prefix, current, next) {
  const revision = (current?.revision || 0) + 1;
  try {
    await client.put(versionKey(prefix, revision),
      Buffer.from(JSON.stringify({...next, revision})), noOverwrite);
    return true;
  } catch (e) {
    if (conflict(e)) return false;
    throw e;
  }
}

const advanceLease = (client, target, current, next) =>
  advanceVersion(client, leasePrefix(target), current, next);

async function releaseLease(client, target, token) {
  const lease = await head(client, leasePrefix(target));
  if (lease?.token === token && lease.state === 'active') {
    await advanceLease(client, target, lease, {token, state:'released'});
  }
}

function decodeReport(body, info={}) {
  const bytes = zlib.gunzipSync(Buffer.from(body, 'base64'), {maxOutputLength: 1024 * 1024});
  let json = bytes.toString('utf8');
  if (!bytes.equals(Buffer.from(json,'utf8'))) {
    // Pre-upgrade Windows Java used the platform GBK charset. Never relax
    // ticket/name checks: transcode valid bytes, then check exact identity.
    json = new TextDecoder('gb18030', {fatal:true}).decode(bytes);
    info.legacy = true;
  }
  return JSON.parse(json);
}

function encodedReport(report) {
  return zlib.gzipSync(Buffer.from(JSON.stringify(report),'utf8')).toString('base64');
}

async function storePending(client, to, id, body) {
  const receipt = receiptKey(to, id);
  if (await optionalJson(client, receipt)) return;
  const key = reportPrefix(to) + id + '.txt';
  try { await client.put(key, Buffer.from(body, 'utf8'), noOverwrite); }
  catch (e) { if (!conflict(e)) throw e; }
  if (await optionalJson(client, receipt)) await client.delete(key);
}

// Once 'sending' is committed, GET and subsequent attempts can resume a partial
// delivery without requiring the attacking device to reconnect.
async function finishSending(client, target, lease) {
  const token = lease.token;
  let body = lease.body;
  if (lease.brew) {
    const ticket = await optionalJson(client,ticketKey(token));
    const report = decodeReport(body);
    const receipt = await settleRaidBrewing(client, target, token, ticket, report);
    report.brewRoom = receipt.room;
    report.brewOrders = receipt.ids;
    report.brewLoot = receipt.loot;
    report.brewAt = receipt.time;
    body = encodedReport(report);
  }
  await storePending(client, target, lease.reportId, body);
  if (await advanceLease(client, target, lease, {token, state:'sent'})) {
    // Keep a permanent fence: deleting this generation would let a delayed
    // claimant that read its predecessor successfully create the same revision.
    try { await putJson(client, versionKey(leasePrefix(target), lease.revision), {state:'retired'}); }
    catch (_) { /* superseded staging data is not observable */ }
  }
}

async function submitLeased(client, target, token, reportId, body, brew) {
  for (let attempt = 0; attempt < 3; attempt++) {
    const lease = await head(client, leasePrefix(target));
    if (lease?.token !== token || lease.state === 'released') {
      return !!(await optionalJson(client, receiptKey(target, reportId)));
    }
    if (lease.state === 'sent') return true;
    if (lease.state === 'sending') {
      await finishSending(client, target, lease);
      return true;
    }
    if (lease.state !== 'active') return false;
    const next = {state:'sending', token, reportId, body, brew};
    await advanceLease(client, target, lease, next);
    // Always read the winning generation, including after an ambiguous retry.
  }
  throw new Error('DELIVERY_BUSY');
}

async function settleRaidBrewing(client, def, token, ticket, report) {
  const key = 'raid-brew-receipts/' + token + '.json';
  const receipt = await optionalJson(client, key);
  if (receipt) return receipt;
  const target = ticket.brewing;
  const time = Math.max(ticket.startedAt, Math.min(report.brewAt, Date.now()));
  const ids = [];
  let energy = 0;
  for (const job of target.jobs) {
    if (time < job.start || time >= job.end) continue;
    const claim = await writeOnce(client, 'raid-brew-claims/' + def + '/' + job.id + '.json', {token});
    if (claim.token !== token) continue;
    ids.push(job.id);
    energy += job.price;
  }
  return writeOnce(client, key, {room: target.room, ids, loot: Math.floor(energy / 5), time});
}

function reportPrefix(owner) { return 'reports/' + owner + '/'; }
function receiptKey(owner, id) { return 'report-receipts/' + owner + '/' + id + '.json'; }

async function hasDefenseProtection(client, owner, current) {
  const lease = current === undefined ? await head(client, leasePrefix(owner)) : current;
  if (lease?.state === 'active' && lease.until > Date.now()) return true;
  if (lease?.state === 'sending') {
    await finishSending(client, owner, lease);
    return true;
  }
  // ACK commits the cooldown before removing pending. Read in the opposite
  // order so a simultaneous ACK cannot open a gap in protection.
  const pending = await client.list({prefix: reportPrefix(owner), 'max-keys': 1});
  if ((pending.objects || []).length > 0) return true;
  const cooldown = await optionalJson(client, 'defense/' + owner + '.json');
  return !!cooldown && Date.now() < cooldown.until;
}

function validAmounts(amounts) {
  return Array.isArray(amounts) && amounts.length === 7 && amounts[3] === 0 &&
    amounts.every(n => Number.isSafeInteger(n) && n >= 0 && n <= 2147483647);
}

// Maximum the defender can actually debit. The receipt can be smaller when
// a building was replaced, already damaged, or the live balance has changed.
function lossCeiling(report) {
  if (!validAmounts(report.loss) || !Array.isArray(report.dest)) return null;
  const total = report.loss.slice();
  if (report.plunderBalance !== undefined) {
    if (!validAmounts(report.plunderBalance)) return null;
    for (let i=0; i<7; i++) total[i] += report.plunderBalance[i];
  }
  for (const field of ['stockLoss', 'plunderStock']) {
    if (report[field] === undefined) continue;
    const values = report[field];
    if (!Array.isArray(values) || values.length !== report.dest.length) return null;
    for (let i=0; i<values.length; i++) {
      if (!Number.isSafeInteger(values[i]) || values[i]<0 || values[i]>2147483647) return null;
      const index = PRODUCER_RESOURCES.get(String(report.dest[i]).split('@',1)[0]);
      if (index !== undefined) total[index] += values[i];
    }
  }
  total[6] += report.brewLoot || 0;
  return total;
}

function parseAmounts(row) {
  if (!/^\d{1,10}(,\d{1,10}){6}$/.test(row)) return null;
  const amounts = row.split(',').map(Number);
  return validAmounts(amounts) ? amounts : null;
}

async function acknowledgeReports(client, owner, ids, sync=false) {
  const pending = [];
  const visitUntil = Date.now() + DEFENSE_WINDOW;
  let until = 0;
  for (const line of new Set(ids)) {
    const [id, raw, extra] = line.split('\t');
    if (!/^[a-z0-9-]{8,80}$/.test(id)) continue;
    const key = reportPrefix(owner) + id + '.txt';
    let body;
    try { body = (await client.get(key)).content.toString('utf8').trim(); }
    catch (error) {
      if (error.code === 'NoSuchKey' || error.status === 404) continue;
      throw error;
    }
    const report = decodeReport(body);
    const receipt = receiptKey(owner, id);
    const entry = {until:visitUntil};
    if (report.settlementV2 === true) {
      if (!sync) continue;
      const ticket = await optionalJson(client, ticketKey(id));
      const amounts = parseAmounts(raw || '');
      const cap = lossCeiling(report);
      if (!ticket?.sync2 || !ticket.owner || ticket.target !== owner || idOf(report.defId) !== owner ||
          extra !== undefined || !amounts || !cap || amounts.some((value,i)=>value>cap[i])) {
        return false;
      }
      entry.owner = ticket.owner;
      entry.amounts = amounts;
    }
    const seen = await writeOnce(client, receipt, entry);
    until = Math.max(until, seen.until);
    pending.push(key);
  }
  if (pending.length) {
    const protectionKey = 'defense/' + owner + '.json';
    const existing = await optionalJson(client, protectionKey);
    await putJson(client, protectionKey, {until: Math.max(until, existing ? existing.until : 0)});
    for (const key of pending) await client.delete(key);
  }
  return true;
}

async function readSettlements(client, owner, body) {
  const ids = [...new Set(body.trim().split(/\s+/).filter(Boolean))];
  if (body.length > 4096 || ids.length > 32 || ids.some(id => !BREW_ID.test(id))) return resp(400, 'BAD_BODY');
  const lines = [];
  for (let i=0; i<ids.length; i+=8) {
    const rows = await Promise.all(ids.slice(i,i+8).map(async id => {
      const ticket = await optionalJson(client,ticketKey(id));
      if (!ticket?.sync2 || ticket.owner !== owner) return '';
      const receipt = await optionalJson(client,receiptKey(ticket.target,id));
      return receipt?.owner === owner && validAmounts(receipt.amounts) ? id+'\t'+receipt.amounts.join(',') : '';
    }));
    lines.push(...rows.filter(Boolean));
  }
  return resp(200, lines.join('\n'));
}

async function loadQuota(client, device) {
  const prefix = 'quota/' + device + '/';
  const q = await head(client, prefix) || await optionalJson(client, 'quota/'+device+'.json') || {};
  if (q.day !== dayKey()) {
    q.day = dayKey();
    q.freeUsed = 0;
    q.price = 10;
  }
  const now = Date.now();
  q.attacks = (q.attacks || []).filter(t => now - t < ATTACK_WINDOW);
  q.recent = (q.recent || []).filter(r => now - r.ts < ATTACK_WINDOW);
  const home = await baseMeta(client, device);
  const window = home && home.nomad === true ? NOMAD_WINDOW : ATTACK_WINDOW;
  const attacksLeft = Math.max(0, MAX_ATTACKS - q.attacks.filter(t => now - t < window).length);
  return {prefix, q, home, attacksLeft};
}

// A paid refresh and a launch must never overwrite one another's accounting.
// Re-evaluate the operation against the winning version after a collision.
async function commitQuota(client, device, initial, apply) {
  let row = initial;
  for (let n=0; n<5; n++) {
    const result = apply(row.q, row.attacksLeft);
    if (result.error) return result;
    if (await advanceVersion(client, row.prefix, row.q, row.q)) {
      return {...result, q:row.q, attacksLeft:row.attacksLeft};
    }
    row = await loadQuota(client, device);
  }
  throw new Error('QUOTA_BUSY');
}

exports.handler = async (event, context) => {
  // FC 3.0 HTTP 触发器可能把整个事件当二进制 Buffer 传进来，先解包
  if (Buffer.isBuffer(event)) {
    try { event = JSON.parse(event.toString('utf8')); } catch (e) { event = {}; }
  }
  if (!event || typeof event !== 'object') event = {};

  // 兼容 API 网关（httpMethod/queryStringParameters）与 FC 3.0 HTTP 触发器（requestContext.http / queryParameters）
  const http = (event.requestContext && event.requestContext.http) || {};
  const method = (event.httpMethod || http.method || 'GET').toUpperCase();
  const path = event.rawPath || event.path || http.path || '/';
  const q = event.queryStringParameters || event.queryParameters || {};
  const exact = path.endsWith('/raid/search/exact');
  const search = exact || path.endsWith('/raid/search');
  const start = path.endsWith('/raid/start');
  // 只拦截新的真人匹配和开战。不要用历史快照的 gver，也不要阻断已有战报和回执。
  if ((search || start) && raidVersion(q.gver) < MIN_RAID_VERSION) {
    return resp(403, 'UPDATE_REQUIRED');
  }
  const client = oss(context);
  // 仅重算战力的请求依赖云数值，取名和战报不能被配置下载阻塞。
  if (path.endsWith('/base') || exact) await loadBalance();

  // 自检：GET / 返回解析结果，用来确认事件格式
  if (path === '/' || path === '') {
    return resp(200, 'OK ' + method + ' ' + path + ' q=' + Object.keys(q).join(','));
  }


  try {
    // ---------- 家园名（全服唯一 + 7 天改名冷却） ----------
    if (path.endsWith('/raid/name')) {
      const device = idOf(q.device);
      if (!device) return resp(400, 'BAD_DEVICE');
      const raw = typeof q.name === 'string' ? q.name.trim() : '';
      if (!validName(raw)) return resp(400, 'BAD_NAME');

      const pkey = 'players/' + device + '.json';
      const profile = await optionalJson(client, pkey);
      const existing = profileName(profile);
      const at = renameTime(profile);
      // 新版首次登记只允许创建或恢复，不能用营地昵称改掉已有名字。
      if (existing && (existing === raw || q.mode === 'initial')) {
        return resp(200, 'OK\t' + existing + '\t' + at);
      }
      if (existing && at > 0 && Date.now() - at < RENAME_CD) {
        return resp(429, 'COOLDOWN\t' + existing + '\t' + at);
      }

      const nkey = 'names/' + encodeURIComponent(raw) + '.json';
      const holder = await writeOnce(client, nkey, {device});
      if (holder.device !== device) return resp(409, 'TAKEN');

      // 先写档案再释放旧名。写入结果未知时保留占位，同设备重试可复用。
      const next = {...profile, name: raw, renameAt: existing ? Date.now() : 0};
      if (profile === null) {
        const stored = await writeOnce(client, pkey, next);
        if (stored.name !== raw) {
          // 同一设备两个首次登记并发，沿用先落盘的名字。
          const winner = profileName(stored);
          if (!winner) throw new Error('INVALID_PROFILE');
          await client.delete(nkey);
          return resp(200, 'OK\t' + winner + '\t' + renameTime(stored));
        }
      } else {
        await putJson(client, pkey, next);
      }
      if (existing) {
        const oldKey = 'names/' + encodeURIComponent(existing) + '.json';
        try {
          const old = await optionalJson(client, oldKey);
          if (old && old.device === device) await client.delete(oldKey);
        } catch (e) { console.warn('Previous home name release failed'); }
      }
      return resp(200, 'OK\t' + next.name + '\t' + next.renameAt);
    }

    // ---------- 搜索 3 个候选 ----------
    if (search) {
      const device = idOf(q.device);
      if (!device) return resp(400, 'BAD_DEVICE');
      const power = parseInt(q.power || '0', 10) || 0;
      const refresh = exact || q.refresh === '1';

      const budget = await loadQuota(client, device);
      let {q:quota, attacksLeft} = budget;
      const excluded = new Set(exact ? String(q.exclude || '').split(',').slice(0, 3).map(idOf) : []);
      const metas = [];
      let marker;
      do {
        const list = await client.list({ prefix: 'bases/', 'max-keys': 1000, ...(marker ? {marker} : {}) });
        // 分批并发读取元数据，保持原目录顺序及同战力排序，不让每座家园串行等待一次 OSS 往返。
        const ids = [];
        for (const obj of (list.objects || [])) {
          if (!obj.name.endsWith('.txt')) continue;
          const id = obj.name.slice('bases/'.length, -4);
          if (id !== device && !excluded.has(id) && !quota.recent.some(r => r.t === id)) ids.push(id);
        }
        for (let i = 0; i < ids.length; i += 8) {
          const batch = ids.slice(i, i + 8);
          const records = await Promise.all(batch.map(id => baseMeta(client, id).catch(() => null)));
          records.forEach((meta, index) => {
            if (!meta || typeof meta.name !== 'string' || meta.campDamaged) return;
            if (!matchesSettlement(q, meta)) return;
            if (!supportsCombat(q, meta.combatFormat) || (exact && meta.power !== power)) return;
            metas.push({id: batch[index], meta});
          });
        }
        marker = list.isTruncated && list.nextMarker;
      } while (marker);
      metas.sort((a, b) =>
        Math.abs((a.meta.power || 0) - power) - Math.abs((b.meta.power || 0) - power));

      const candidates = [];
      for (const c of metas) {
        if (candidates.length === 3) break;
        if (await hasDefenseProtection(client, c.id)) continue;
        try {
          const code = await readBase(client, c.id, c.meta);
          const snap = decodeSnapshot(code);
          if (!supportsCombat(q, snap.combatFormat)) continue;
          if (typeof snap.owner === 'string' && idOf(snap.owner) === c.id && snap.name === c.meta.name
              && snap.time === c.meta.snapshotTime
              && (!exact || snapshotPower(snap) === power)) candidates.push(code);
        } catch (e) { /* 跳过坏文件 */ }
      }
      let charged = 0;
      if (refresh && candidates.length > 0) {
        const debit = await commitQuota(client, device, budget, current => {
          if (current.freeUsed < FREE_SEARCH) {
            current.freeUsed++;
            return {charged:0};
          }
          if (exact && (!Number.isSafeInteger(Number(q.gold)) || Number(q.gold) < current.price)) {
            return {error:resp(409, 'NO_GOLD')};
          }
          const price = current.price;
          current.price += 5;
          return {charged:price};
        });
        if (debit.error) return debit.error;
        ({q:quota, attacksLeft, charged} = debit);
      }
      const lines = [`Q ${attacksLeft} ${Math.max(0, FREE_SEARCH - quota.freeUsed)} ${quota.price} ${charged}`, ...candidates];
      if (q.sync === '2') lines[0] += ' sync2';
      return resp(200, lines.join('\n'));
    }

    // ---------- 开战扣次数（开战即扣，不退） ----------
    if (start) {
      const device = idOf(q.device);
      const target = idOf(q.target);
      if (!device) return resp(400, 'BAD_DEVICE');
      if (!target || target === device) return resp(409, 'TARGET_UNAVAILABLE');
      const player = await optionalJson(client, 'players/' + device + '.json');
      const attacker = profileName(player);
      if (!attacker) return resp(409, 'NEED_NAME');
      if (q.name !== undefined && q.name !== attacker) {
        return resp(409, 'NAME_MISMATCH\t' + attacker + '\t' + renameTime(player));
      }
      const budget = await loadQuota(client, device);
      const {q:quota, home} = budget;
      let attacksLeft = budget.attacksLeft;
      if (attacksLeft <= 0) return resp(429, 'QUOTA');
      const meta = await baseMeta(client, target);
      if (!meta || typeof meta.name !== 'string' || meta.campDamaged || quota.recent.some(r => r.t === target)) {
        return resp(409, 'TARGET_UNAVAILABLE');
      }
      if (meta.combatFormat >= ADVANCED_COMBAT_FORMAT && (!supportsCombat(q, meta.combatFormat) || q.tickets !== '1'
          || Number(q.snapshot) !== meta.snapshotTime)) return resp(409, 'TARGET_UNAVAILABLE');
      // 新版客户端都会带 snapshot：旧格式基地也要校验，避免用过期快照开战
      if (q.snapshot !== undefined && Number(q.snapshot) !== meta.snapshotTime) return resp(409, 'TARGET_UNAVAILABLE');
      if (q.blockade === '1' && Number(q.snapshot) !== meta.snapshotTime) return resp(409, 'TARGET_UNAVAILABLE');
      const sync2 = q.sync === '2';
      if (!matchesSettlement(q, meta) || (sync2 && (q.tickets !== '1' || Number(q.snapshot) !== meta.snapshotTime))) {
        return resp(409, 'TARGET_UNAVAILABLE');
      }
      const prior = await head(client, leasePrefix(target));
      if (await hasDefenseProtection(client, target, prior)) return resp(409, 'TARGET_PROTECTED');
      const token = crypto.randomUUID();
      const startedAt = Date.now();
      const blockade = q.tickets === '1' && q.blockade === '1' && home && home.eradication === true && meta.producerIds?.length
        ? {producerIds: meta.producerIds, intactBuildings: meta.intactBuildings, startedAt} : null;
      if (!(await advanceLease(client, target, prior, {token, state:'active', until:startedAt+LEASE_MS}))) {
        return resp(409, 'TARGET_PROTECTED');
      }
      try {
        const latest = await baseMeta(client, target);
        if (!latest || !matchesSettlement(q,latest) || latest.snapshotTime !== meta.snapshotTime || latest.hash !== meta.hash) {
          await releaseLease(client, target, token);
          return resp(409, 'TARGET_UNAVAILABLE');
        }
        const shot = decodeSnapshot(await readBase(client, target, latest));
        if (idOf(shot.owner) !== target || shot.time !== meta.snapshotTime || shot.name !== meta.name) {
          await releaseLease(client, target, token);
          return resp(409, 'TARGET_UNAVAILABLE');
        }
        await putJson(client, ticketKey(token), {target, attacker, owner:device, lease:true, sync2,
          snapshotTime:shot.time, buildingIds:snapshotIds(shot), university:meta.university || '',
          blockade, startedAt, brewing:meta.brewing || null});
        const debit = await commitQuota(client, device, budget, (current, left) => {
          if (left <= 0) return {error:resp(429,'QUOTA')};
          if (current.recent.some(r => r.t === target)) return {error:resp(409,'TARGET_UNAVAILABLE')};
          current.attacks.push(startedAt);
          current.recent.push({t:target, ts:startedAt, lease:token, ticketed:q.tickets==='1'});
          return {};
        });
        if (debit.error) {
          await releaseLease(client,target,token);
          return debit.error;
        }
        attacksLeft = debit.attacksLeft;
      } catch (e) {
        await releaseLease(client, target, token);
        throw e;
      }
      return resp(200, String(attacksLeft-1) + (q.tickets==='1' ? ' '+token : '') +
        (blockade ? ' blockade' : '') + (sync2 ? ' sync2' : ''));
    }

    if (path.endsWith('/raid/release') && method === 'POST') {
      const device = idOf(q.device);
      if (!device || !BREW_ID.test(q.ticket || '')) return resp(400, 'BAD_TICKET');
      const ticket = await optionalJson(client, ticketKey(q.ticket));
      if (!ticket || ticket.owner !== device) return resp(403, 'BAD_TICKET');
      await releaseLease(client, ticket.target, q.ticket);
      return resp(200, 'OK');
    }

    // ---------- 基地快照 ----------
    if (path.endsWith('/base')) {
      if (method === 'POST') {
        const device = idOf(q.device);
        if (!device) return resp(400, 'BAD_DEVICE');
        const p = await optionalJson(client, 'players/' + device + '.json');
        const registered = profileName(p);
        const mismatchBody = registered
          ? 'NAME_MISMATCH\t' + registered + '\t' + renameTime(p)
          : 'NEED_NAME';
        const qName = typeof q.name === 'string' ? q.name.trim() : '';
        if (qName && qName !== registered) return resp(409, mismatchBody);

        const body = text(event);
        if (body.length < 16 || body.length > 4 * 1024 * 1024) return resp(400, 'BAD_BODY');

        // 2026-11-30：按快照重算战力 + 记录大本营损坏状态，不再信任客户端上报值
        let snap;
        try {
          snap = decodeSnapshot(body);
        } catch (e) {
          return resp(400, 'BAD_SNAPSHOT ' + e.message);
        }
        if (!snap || typeof snap.owner !== 'string' || idOf(snap.owner) !== device) {
          return resp(400, 'OWNER_MISMATCH');
        }
        if ((snap.name || '') !== registered) {
          return resp(409, (qName === registered) ? 'NAME_MISMATCH' : mismatchBody);
        }
        const meta = {
          name: registered,
          power: snapshotPower(snap),
          camp: parseInt(snap.camp, 10) || 0,
          campDamaged: isCampDamaged(snap),
          combatFormat: snap.combatFormat,
          snapshotTime: snap.time,
          sync2: q.sync === '2',
          university: universityId(snap),
          brewing: raidBrewing(snap),
          ...raidResearch(snap),
          at: Date.now()
        };

        return await publishBase(client, device, body.trim(), meta);
      }
      return resp(404, 'NOT_FOUND');
    }

    // ---------- 战报 ----------
    if (path.endsWith('/raid/settlements') && method === 'POST') {
      const device = idOf(q.device);
      if (!device) return resp(400,'BAD_DEVICE');
      return await readSettlements(client,device,text(event));
    }

    if (path.endsWith('/report/ack') && method === 'POST') {
      const who = idOf(q.name);
      if (!who) return resp(400, 'BAD_DEVICE');
      const body = text(event);
      const sync=q.sync==='2';
      if (body.length > (sync ? 8192 : 4096)) return resp(400, 'BAD_BODY');
      if (!await acknowledgeReports(client, who, body.trim().split(sync ? /\r?\n/ : /\s+/), sync)) return resp(400,'BAD_ACK');
      return resp(200, 'OK');
    }

    if (path.endsWith('/report')) {
      if (method === 'POST') {
        const to = idOf(q.to);
        if (!to) return resp(400, 'BAD_DEVICE');
        const body = text(event).trim();
        if (body.length < 16 || body.length > 1024 * 1024) return resp(400, 'BAD_BODY');
        let report;
        const encoding = {};
        try {
          report = decodeReport(body,encoding);
        } catch (error) {
          return resp(400, 'BAD_REPORT');
        }
        if (!report || report.f !== 1 || typeof report.defId !== 'string'
            || idOf(report.defId) !== to) return resp(400, 'BAD_REPORT');

        const token = q.ticket || '';
        const hasBlockade = report.blockadedProducers !== undefined;
        const brewedRoomDestroyed = report.brewAt !== undefined;
        if (report.brewRoom !== undefined || report.brewOrders !== undefined || report.brewLoot !== undefined
            || (brewedRoomDestroyed && (!token || !Number.isSafeInteger(report.brewAt) || report.brewAt <= 0))) {
          return resp(400, 'BAD_REPORT');
        }
        if (!validRaidTechnologyReport(report) || (!token && (report.totemRepair !== undefined
            || hasBlockade || report.plunderBalance !== undefined || report.plunderStock !== undefined))) return resp(400, 'BAD_REPORT');
        let reportId;
        let leased = '';
        let ticket;
        let changed = !!encoding.legacy;
        let response = 'OK';
        // Only a handshake between the two updated endpoints enables actuals.
        if (report.settlementV2 !== undefined) { delete report.settlementV2; changed=true; }
        if (token) {
          if (!/^[a-f0-9-]{36}$/.test(token)) return resp(403, 'BAD_TICKET');
          ticket = await optionalJson(client, ticketKey(token));
          if (!ticket || ticket.target !== to || ticket.attacker !== report.atk) return resp(403, 'BAD_TICKET');
          if (ticket.lease) leased=token;
          if (report.universityDestroyed && report.universityDestroyed !== ticket.university) {
            return resp(403, 'BAD_TICKET');
          }
          if (hasBlockade) {
            if (!validProductionBlockade(report, ticket)) return resp(403, 'BAD_BLOCKADE');
            const time = Math.max(ticket.blockade.startedAt, Math.min(report.time, Date.now()));
            if (time !== report.time) { report.time = time; changed=true; }
          }
          if (brewedRoomDestroyed && (!ticket.brewing || !Array.isArray(report.dest) ||
              !report.dest.includes(ticket.brewing.dest))) return resp(403, 'BAD_BREW_ROOM');
          reportId = token;
        } else {
          // Pre-ticket clients can finish their own recorded legacy attempt only.
          if (typeof report.atk !== 'string' || report.universityDestroyed) return resp(400, 'BAD_REPORT');
          const attackerName = await optionalJson(client, 'names/' + encodeURIComponent(report.atk) + '.json');
          if (!attackerName || !attackerName.device) return resp(403, 'BAD_TICKET');
          const {q: quota} = await loadQuota(client, attackerName.device);
          const recent = quota.recent.find(r=>r.t===to);
          if (!recent || recent.ticketed) return resp(403, 'BAD_TICKET');
          leased = recent.lease || '';
          if (leased) {
            ticket = await optionalJson(client,ticketKey(leased));
            if (!ticket || ticket.owner !== attackerName.device || ticket.target !== to) return resp(403, 'BAD_TICKET');
          }
          reportId = leased || crypto.createHash('sha256').update(body).digest('hex');
        }

        if (ticket?.lease && Array.isArray(report.dest)) {
          if (report.snapshotTime !== undefined && report.snapshotTime !== ticket.snapshotTime) return resp(403, 'BAD_TICKET');
          const ids = report.dest.map(key => ticket.buildingIds?.[key] || '');
          if (ticket.sync2 || ids.some(Boolean) || report.buildingIds !== undefined) {
            // Confirm IDs against the snapshot the server actually used to issue
            // this permit, even if the owner has published another one since.
            if (report.buildingIds !== undefined && (!Array.isArray(report.buildingIds) ||
                report.buildingIds.length !== ids.length || ids.some((id,i)=>id!==report.buildingIds[i]))) {
              return resp(400,'BAD_REPORT');
            }
            report.buildingIds = ids;
            report.snapshotTime = ticket.snapshotTime;
            changed = true;
          }
        }
        if (ticket?.sync2) {
          if (!lossCeiling(report)) return resp(400,'BAD_REPORT');
          report.settlementV2 = true;
          changed = true;
        }

        if (leased) {
          if (!await submitLeased(client,to,leased,reportId,changed?encodedReport(report):body,brewedRoomDestroyed)) {
            return resp(403,'BAD_TICKET');
          }
          if (brewedRoomDestroyed) {
            const receipt = await optionalJson(client,'raid-brew-receipts/'+token+'.json');
            if (!receipt) throw new Error('BREW_RECEIPT_PENDING');
            response += ' ' + receipt.loot;
          }
        } else {
          // Existing tickets and outgoing reports created before this deployment.
          if (brewedRoomDestroyed) {
            const receipt = await settleRaidBrewing(client, to, token, ticket, report);
            report.brewRoom = receipt.room;
            report.brewOrders = receipt.ids;
            report.brewLoot = receipt.loot;
            if (receipt.time) report.brewAt = receipt.time;
            changed=true;
            response += ' ' + receipt.loot;
          }
          await storePending(client,to,reportId,changed?encodedReport(report):body);
        }
        return resp(200, response);
      }

      // Upgraded clients acknowledge after saving. Keep the old response shape for older clients.
      const who = idOf(q.name);
      if (!who) return resp(200, '');
      const current = await head(client, leasePrefix(who));
      if (current?.state === 'sending') await finishSending(client, who, current);
      const prefix = reportPrefix(who);
      const list = await client.list({ prefix, 'max-keys': 50 });
      const objs = (list.objects || []).map(o => o.name);
      const lines = [], deliveredIds = [];
      for (const key of objs) {
        try {
          const got = await client.get(key);
          const body = got.content.toString('utf8').trim();
          if (body) {
            if ((q.sync !== '2' || q.durable !== '1') && decodeReport(body).settlementV2 === true) continue;
            const id = key.slice(prefix.length, -4);
            lines.push(q.durable === '1' ? id + '\t' + body : body);
            deliveredIds.push(id);
          }
        } catch (e) { /* 读失败就不删，下次再取 */ continue; }
      }
      if (q.durable !== '1') await acknowledgeReports(client, who, deliveredIds);
      return resp(200, lines.join('\n'));
    }

    return resp(404, 'NOT_FOUND');
  } catch (e) {
    console.error(e);
    return resp(500, 'SERVER_ERROR ' + ((e && (e.code || e.name)) || '') + ' ' + ((e && e.message) || ''));
  }
};

// 供离线测试脚本调用（FC 运行时只用 handler）
exports.decodeSnapshot = decodeSnapshot;
exports.snapshotPower = snapshotPower;
exports.isCampDamaged = isCampDamaged;
