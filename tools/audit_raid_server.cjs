// Exercise the real handler with in-memory OSS, without touching live players.
const fs = require('fs');
const vm = require('vm');
const zlib = require('zlib');
const assert = require('assert/strict');
const path = require('path');
const data = new Map();
let timeOffset = 0;
const testEpoch = Date.UTC(2026, 11, 2, 0);
class TestDate extends Date {
  static now() { return testEpoch + timeOffset; }
}
class OSS {
  async get(key) { if (!data.has(key)) throw Object.assign(new Error('missing'), {code:'NoSuchKey'}); return {content:Buffer.from(data.get(key))}; }
  async put(key, value, options) {
    if (options?.headers?.['x-oss-forbid-overwrite'] === 'true' && data.has(key)) {
      throw Object.assign(new Error('already exists'), {status:409, code:'FileAlreadyExists'});
    }
    data.set(key, Buffer.from(value));
  }
  async delete(key) { data.delete(key); }
  async list(q) { return {objects:[...data.keys()].filter(k=>k.startsWith(q.prefix)).sort().slice(0,q['max-keys']).map(name=>({name}))}; }
}
function loadServer(env = {}) {
  const mod={exports:{}};
  vm.runInNewContext(fs.readFileSync(path.join(__dirname,'../docs/raid-server/index.js'),'utf8'), {
    require: n=>n==='ali-oss'?OSS:require(n), exports:mod.exports, module:mod,
    process:{env}, Buffer, console, Date:TestDate, Math, Int32Array, TextDecoder,
  });
  return mod;
}
const mod = loadServer();
const raidRoutes = ['/raid/search', '/raid/search/exact', '/raid/start'];
const call = (route,q={},body='',method='POST') => mod.exports.handler({
  httpMethod:method, path:route, queryStringParameters:raidRoutes.includes(route) ? {gver:'1256', ...q} : q, body
},{});
function crc32(b) { let c=0xffffffff; for(const v of b){ c^=v; for(let i=0;i<8;i++)c=(c&1)?(0xedb88320^(c>>>1)):(c>>>1); } return (c^0xffffffff)>>>0; }
function snapshot(owner,name,wood=100,damaged=false,extraBuildings=[],technologies=[],units=[],format=1,brew=[]) {
  const s={ver:15,gver:1251,owner,name,camp:1,time:TestDate.now(),power:1,seed:1,res:[wood,0,0,0,0,0],
    buildings:[`CAMP|20|20|8|8|1|0|0|0|${damaged?1:0}`, ...extraBuildings],technologies,units,farms:[],nodes:[],livestock:[],brew};
  const gz=zlib.gzipSync(Buffer.from(JSON.stringify(s))); const b=Buffer.alloc(gz.length+16);
  b.write('HOME'); b.writeInt32LE(format,4); b.writeInt32LE(gz.length,8); gz.copy(b,12);
  b.writeUInt32LE((crc32(b.subarray(0,b.length-4))^0x484f4d45)>>>0,b.length-4);
  return b.toString('base64');
}
let passes=0;
function pass(ok,label){assert.ok(ok,label);passes++;console.log('PASS '+label);}

async function checkRaidVersion() {
  // Run the raw gateway events without the default version added by call().
  const q = {device:'version-player', target:'version-enemy', power:'2400', gold:'500', refresh:'1'};
  const noStorage = {get credentials() { throw Error('rejected request reached OSS'); }};
  const newer = loadServer({MIN_RAID_VERSION:'1257'}).exports;
  for (const path of raidRoutes) {
    for (const gver of [undefined, '', '1255', '1.2.6', '1256.0', '1256x', '01256', ' 1256', '-1256', '1e4', '2147483648', ['1256']]) {
      const queryStringParameters = gver === undefined ? q : {...q, gver};
      const res = await mod.exports.handler({path, httpMethod:'POST', queryStringParameters}, noStorage);
      assert.equal(res.statusCode, 403, path + ' ' + gver);
      assert.equal(res.body, 'UPDATE_REQUIRED');
    }
    pass(true, path + ' rejects missing, malformed and old versions before storage or charging');
    const fcEvent = gver => Buffer.from(JSON.stringify({rawPath:'/fc' + path,
      requestContext:{http:{method:'POST'}}, queryParameters:{...q,gver}}));
    const refused = await newer.handler(fcEvent('1256'), noStorage);
    pass(refused.statusCode === 403 && refused.body === 'UPDATE_REQUIRED', path + ' honors raised FC minimum');
    const expected = path === '/raid/start' ? 'NEED_NAME' : 'Q 2 3 10 0';
    for (const [api, version] of [[mod.exports,'1256'], [mod.exports,'1257'], [newer,'1257']]) {
      assert.equal((await api.handler(fcEvent(version), {})).body, expected);
    }
    pass(true, path + ' allows the minimum and newer builds through to normal raid rules');
  }
  for (const raw of ['0','1255','oops']) {
    const api = loadServer({MIN_RAID_VERSION:raw}).exports;
    const res = await api.handler({path:'/raid/search',queryParameters:{device:q.device,gver:'1255'}},noStorage);
    assert.equal(res.statusCode,403);
  }
  pass(true, 'invalid or lower settings cannot disable the 1.2.6 floor');
}

async function checkBattlePotionRaid(researched = false) {
  const suffix = researched ? '-recipe' : '';
  const target = 'brew-defender' + suffix;
  const attackers = ['brew-attacker-1' + suffix, 'brew-attacker-2' + suffix];
  const names = researched ? ['配方进攻一', '配方进攻二'] : ['药房进攻一', '药房进攻二'];
  const defender = researched ? '配方防守' : '药房防守';
  const payout = researched ? 'OK 40' : 'OK 42';
  const room = 'e496b4d5-92aa-4ce6-83f2-dca5c6506374';
  const frost = '527b4d47-ef19-4896-bab0-5c748c949b12';
  const healing = '697c0d66-9439-4a87-b738-22f4b286e7c5';
  const waiting = '0b226494-7748-4a17-9835-c4e3edc05b28';
  const time = TestDate.now();
  const code = snapshot(target, defender, 100, false,
    [`BATTLE_POTION_ROOM|4|4|2|2|3|0|0|0|0|0|0|0|0|p${room}`], [], [], researched ? 7 : 6,
    [`${frost}|frost|${time-1000}${researched ? '|recipe' : ''}`, `${healing}|healing|${time-1000}`, `${waiting}|sight|${time+60000}`]);
  for (const [device,name] of [[target,defender], ...attackers.map((id,i)=>[id,names[i]])]) {
    assert.equal((await call('/raid/name', {device,name})).statusCode, 200);
  }
  pass((await call('/base', {device:target,name:defender}, code)).statusCode === 200,
    'battle potion room snapshot uploads with its dated orders');
  const legacy = {device:attackers[0],target,tickets:'1',combat:'2',training:'1',flySpear:'1',garrison:'1',snapshot:String(time)};
  pass((await call('/raid/start', legacy)).statusCode === 409, 'older raid clients cannot attack a potion room snapshot');
  if (researched) {
    pass((await call('/raid/start', {...legacy,battlePotions:'1'})).statusCode === 409,
      'a client lacking the university combat rules cannot obtain a ticket');
  }
  const start = device => call('/raid/start', {...legacy,device,battlePotions:'1',universityCombat:'1'});
  const first = await start(attackers[0]);
  assert.equal(first.statusCode,200);
  pass((await start(attackers[1])).body === 'TARGET_PROTECTED','only one raid may reserve a potion room');
  const tickets = [first.body.split(' ')[1]];
  const submit = (i, extra={}) => call('/report', {to:target,ticket:tickets[i]},
    zlib.gzipSync(Buffer.from(JSON.stringify({f:1,defId:target,atk:names[i],time,stars:1,
      dest:['BATTLE_POTION_ROOM@4,4'],brewAt:time,...extra}))).toString('base64'));
  pass((await submit(0, {brewLoot:100})).statusCode === 400, 'reported brew payouts cannot override server calculation');
  pass((await submit(0, {dest:[]})).statusCode === 403, 'brew payout requires the destroyed room in the ticket');
  pass((await submit(0, {brewAt:time-1000})).body === payout,
    'active jobs use their paid energy and the waiting job is excluded');
  const stored = JSON.parse(zlib.gunzipSync(Buffer.from(data.get(`reports/${target}/${tickets[0]}.txt`).toString(), 'base64')));
  pass(stored.brewRoom === room && stored.brewOrders.join(',') === [frost,healing].join(',') && stored.brewAt === time,
    'defense report identifies the affected orders and clamps destruction time to the raid');
  await call('/report/ack', {name:target}, tickets[0]);
  pass((await submit(0)).body === payout, 'lost acknowledgment returns the original reward');
  timeOffset += 4*3600000;
  const later = await start(attackers[1]);
  assert.equal(later.statusCode,200);
  tickets.push(later.body.split(' ')[1]);
  pass((await submit(1)).body === 'OK 0', 'another raid on the same snapshot cannot claim the same orders');
}

function reportFor(defId, atk) {
  const report = {f:1, defId, atk, time:TestDate.now(), stars:1, loss:[25,0,0,0,0,0],
    dest:['WOOD_STORAGE@4,4'], deaths:[]};
  return zlib.gzipSync(Buffer.from(JSON.stringify(report))).toString('base64');
}

async function checkDefenseProtection() {
  const observer = 'shield-observer';
  const attacker = 'shield-attacker';
  const target = 'shield-defender';
  const reserve = 'shield-reserve';
  const spare = 'shield-spare';
  const targetCode = snapshot(target, '保护防守');
  for (const [id, name] of [[observer, '保护观测'], [attacker, '保护进攻'],
    [target, '保护防守'], [reserve, '保护替补'], [spare, '保护候补']]) {
    assert.equal((await call('/raid/name', {device:id, name})).statusCode, 200);
    assert.equal((await call('/base', {device:id, name}, snapshot(id, name))).statusCode, 200);
  }
  assert.equal((await call('/base', {device:target, name:'保护防守'}, targetCode)).statusCode, 200);
  const query = {device:observer, power:'1'};
  const search = async () => (await call('/raid/search', query)).body.split('\n');
  pass((await search()).includes(targetCode), '遭袭前防守方在匹配列表中');
  const start = await call('/raid/start', {device:attacker, target, tickets:'1'});
  const ticket = start.body.split(' ')[1];
  pass(start.statusCode === 200 && !!ticket, '开战签发本场战报票据');
  const report = reportFor(target, '保护进攻');
  const post = () => call('/report', {to:target, ticket}, report);
  const inbox = () => call('/report', {name:target, durable:'1'}, '', 'GET');
  const ack = () => call('/report/ack', {name:target}, ticket);
  pass((await post()).statusCode === 200 && (await post()).statusCode === 200, '发送失败后重试可使用同一张票据');
  pass((await inbox()).body === ticket + '\t' + report, '重复投递只保留一个战报');
  const replaced = await search();
  pass(!replaced.includes(targetCode) && replaced.length === 4, '战报送达后立即排除防守方并补足候选');
  const hour = 60 * 60 * 1000;
  timeOffset = 6 * hour;
  pass(!(await search()).includes(targetCode), '离线超过四小时仍受保护');
  const stale = await call('/raid/start', {device:observer, target});
  pass(stale.statusCode === 409 && stale.body === 'TARGET_PROTECTED', '旧列表不能开战');
  pass((await search())[0] === replaced[0], '旧候选被拒与替换均不扣次数、黄金或刷新配额');
  pass((await inbox()).body === ticket + '\t' + report, '回执丢失时战报仍可读取');
  pass((await ack()).statusCode === 200 && (await inbox()).body === '', '本地落盘确认后才删除战报');
  timeOffset += 2 * hour;
  pass((await ack()).statusCode === 200 && (await post()).statusCode === 200,
    '重复回执和已结算战报重发均可安全确认');
  pass((await inbox()).body === '', '已结算战报重发后不会重新入箱');
  timeOffset = 10 * hour - 1;
  pass(!(await search()).includes(targetCode), '回访后未满四小时仍保护');
  timeOffset = 10 * hour;
  pass((await search()).includes(targetCode), '首次回访满四小时恢复匹配');
  pass((await call('/raid/start', {device:observer, target})).statusCode === 200,
    '保护期满后可用原配额开战');
  console.log(`Raid defense: ${passes} checks passed.`);
}

async function checkExactRefresh(){
  const observer = 'exact-observer';
  const drawn = 'exact-drawn';
  const alternate = 'exact-alternate';
  const near = 'exact-near';
  for (const [id, name, extra] of [[observer,'刷新观察',[]],[drawn,'已显示',[]],
    [alternate,'同战力',[]],[near,'额外磨坊',['MILL|30|30|2|2|4|0|0|0|0']]]) {
    assert.equal((await call('/raid/name', {device:id, name})).statusCode,200);
    assert.equal((await call('/base', {device:id, name}, snapshot(id,name,100,false,extra))).statusCode,200);
  }
  const search = (exclude, gold=999) => call('/raid/search/exact', {device:observer,power:'2400',exclude,gold});
  const unused = await search(drawn+','+alternate);
  pass(unused.body==='Q 2 3 10 0','no new equal-power target leaves every free refresh and gold intact');
  for (const header of ['Q 2 2 10 0','Q 2 1 10 0','Q 2 0 10 0']) {
    const response = await search(drawn);
    const [quota, ...candidates] = response.body.split('\n');
    pass(quota===header && candidates.length===1 &&
        mod.exports.decodeSnapshot(candidates[0]).owner===alternate, 'only the new equal-power player takes a free refresh');
  }
  const empty = await search(drawn+','+alternate);
  pass(empty.body==='Q 2 0 10 0','empty paid refresh leaves gold and next price untouched');
  const insufficient = await search(drawn, 9);
  pass(insufficient.statusCode===409 && insufficient.body==='NO_GOLD','paid refresh rejects insufficient gold');
  const paid = await search(drawn, 10);
  pass(paid.body.startsWith('Q 2 0 15 10\n'),'successful new target charges exactly once and increments the price');
  const millMeta = JSON.parse(data.get('meta/'+near+'.json').toString());
  pass(millMeta.power===2540,'level 4 mill contributes 140 power on server');
  const energyHome = 'exact-energy';
  const energyName = '炼金家园';
  const energyBuildings = [
    'ALCHEMY_FACTORY|10|10|2|2|5|0|0|0|0',
    'ALCHEMY_STORAGE|14|10|2|2|5|0|0|0|0',
    'ALCHEMY_STORAGE|18|10|2|2|5|0|0|0|1'
  ];
  assert.equal((await call('/raid/name', {device:energyHome, name:energyName})).statusCode, 200);
  assert.equal((await call('/base', {device:energyHome, name:energyName},
    snapshot(energyHome, energyName, 100, false, energyBuildings))).statusCode, 200);
  const energyMeta = JSON.parse(data.get('meta/'+energyHome+'.json').toString());
  pass(energyMeta.power === 2710, 'alchemy factory and intact vessel contribute 110 and 200 power');
  console.log(`Raid exact refresh: ${passes} checks passed.`);
}

async function checkUnnamedHome() {
  const attacker = 'anonymous-audit-attacker';
  const target = 'anonymous-audit-home';
  const attackerName = '搜索测试';
  const renamed = '已命名家园';
  const search = async () => (await call('/raid/search', {device:attacker, power:'1'})).body.split('\n');
  pass((await call('/raid/name', {device:attacker, name:attackerName})).statusCode === 200,
    'searching player registers a name');
  const unnamed = snapshot(target, '');
  pass((await call('/base', {device:target}, unnamed)).statusCode === 200,
    'unnamed home can publish without a name registration');
  pass((await search()).includes(unnamed), 'unnamed home appears in search');
  pass((await call('/raid/name', {device:target, name:renamed})).statusCode === 200,
    'unnamed home can register a name later');
  timeOffset++;
  const named = snapshot(target, renamed);
  pass((await call('/base', {device:target, name:renamed}, named)).statusCode === 200,
    'renamed home publishes to the same device address');
  const results = await search();
  pass(results.includes(named) && !results.includes(unnamed), 'search replaces the unnamed snapshot after rename');
  const start = await call('/raid/start', {device:attacker, target, tickets:'1'});
  const ticket = start.body.split(' ')[1];
  pass(start.statusCode === 200 && !!ticket, 'renamed home can be attacked by the same device address');
  const report = reportFor(target, attackerName);
  pass((await call('/report', {to:target, ticket}, report)).statusCode === 200
    && (await call('/report', {name:target, durable:'1'}, '', 'GET')).body === ticket + '\t' + report,
    'battle report uses the device address after rename');
  console.log(`Raid unnamed home: ${passes} checks passed.`);
}

async function checkCombatTechnology() {
  const attacker = 'combat-technology-attacker';
  const defender = 'combat-technology-defender';
  const attackerName = '科技攻击';
  const defenderName = '科技防守';
  assert.equal((await call('/raid/name', {device: attacker, name: attackerName})).statusCode, 200);
  assert.equal((await call('/raid/name', {device: defender, name: defenderName})).statusCode, 200);
  assert.equal((await call('/base', {device: defender, name: defenderName},
    snapshot(defender, defenderName, 1000))).statusCode, 200);
  const opened = await call('/raid/start', {device: attacker, target: defender, tickets: '1'});
  assert.equal(opened.statusCode, 200);
  const ticket = opened.body.split(' ')[1];
  const valid = {
    f: 1, atk: attackerName, defId: defender, time: TestDate.now(), stars: 3, camp: true,
    dest: ['CAMP@20,20'], loss: [200, 0, 0, 0, 0, 0, 0],
    plunderBalance: [10, 0, 0, 0, 0, 0, 0], plunderStock: [0], totemRepair: true
  };
  const submit = (report, signed = true) => call('/report',
    signed ? {to: defender, ticket} : {to: defender},
    zlib.gzipSync(Buffer.from(JSON.stringify(report))).toString('base64'));
  pass((await submit(valid, false)).statusCode === 400, 'combat technology report requires a raid ticket');
  pass((await submit({...valid, plunderBalance: [11, 0, 0, 0, 0, 0, 0]})).statusCode === 400,
    'loot bonus above five percent is rejected');
  pass((await submit({...valid, stars: 2})).statusCode === 400, 'totem requires a three-star report');
  pass((await submit({...valid, dest: ['WALL@20,20']})).statusCode === 400,
    'totem requires a recorded headquarters destruction');
  pass((await submit({...valid, plunderStock: [1]})).statusCode === 400,
    'loot bonus cannot be taken from a nonproducing building');
  pass((await submit(valid)).statusCode === 200, 'valid five percent and totem report is accepted');
  console.log(`Raid combat technology: ${passes} checks passed.`);
}

async function checkCombatExtension() {
  const attacker = 'nomad-test';
  const control = 'ordinary-test';
  const targets = ['shield-one', 'shield-two', 'shield-three'];
  const names = {[attacker]: '游牧攻方', [control]: '普通攻方',
    [targets[0]]: '第一防方', [targets[1]]: '第二防方', [targets[2]]: '第三防方'};
  const ids = Array.from({length: 4}, (_, i) => `deadcafe-0000-0000-0000-00000000000${i}`);
  const producer = (type, x, id, suffix = '') => `${type}|${x}|8|2|2|1|0|0|0|0|0|p${id}${suffix}`;
  const university = 'UNIVERSITY|3|3|2|2|1|0|0|0|0|0|u12345678-abcd-4321-abcd-123456789abc';
  const technologies = ['plunder', 'killing_totem', 'eradication', 'nomad'];
  const publish = async (owner, buildings, tech = []) => {
    assert.equal((await call('/base', {device: owner, name: names[owner]},
      snapshot(owner, names[owner], 200, false, buildings, tech))).statusCode, 200);
  };
  for (const owner of Object.keys(names)) {
    assert.equal((await call('/raid/name', {device: owner, name: names[owner]})).statusCode, 200);
  }
  const walls = Array.from({length: 7}, (_, i) => `WALL|${10 + i}|12|1|1|1|0|0|0|0|0`);
  const mine = producer('MINE', 5, ids[0]);
  const mill = producer('MILL', 8, ids[1]);
  await publish(attacker, [university], technologies);
  await publish(control, [university]);
  await publish(targets[0], [mine, mill, producer('LUMBER', 11, ids[2], '|b7'),
    `ALCHEMY_FACTORY|14|8|2|2|1|0|0|0|0|0|1|${testEpoch}|${testEpoch + 1000}|p${ids[3]}`]);
  await publish(targets[1], [mine, mill, ...walls]);
  await publish(targets[2], [mine]);
  const open = (device, target, extra = {}) => call('/raid/start',
    {device, target, tickets: '1', combat: '2', training: '1', blockade: '1', snapshot: testEpoch, ...extra});
  const left = async device => Number((await call('/raid/search', {device, power: '1', combat: '2', training: '1'})).body.split(' ')[1]);
  const send = (ticket, target, attackName, extra = {}) => call('/report', {to: target, ticket},
    zlib.gzipSync(JSON.stringify({f: 1, atk: attackName, defId: target, time: TestDate.now(),
      stars: 3, camp: true, dest: ['CAMP@20,20'], blockadedProducers: ids.slice(0, 2), ...extra})).toString('base64'));
  pass((await open(attacker, targets[0], {snapshot: testEpoch - 1})).statusCode === 409,
    'blockade ticket requires the matching published snapshot');
  const strike = (await open(attacker, targets[0])).body.split(' ');
  const ratioStrike = (await open(attacker, targets[1])).body.split(' ');
  const ordinary = (await open(control, attacker)).body.split(' ');
  const other = (await open(control, targets[2])).body.split(' ');
  await call('/raid/release', {device:control,ticket:other[1]});
  pass(strike[0] === '1' && strike[2] === 'blockade' && ratioStrike[2] === 'blockade',
    'researched attacker gets a blockade permit with the two ordinary attempts');
  pass(ordinary.length === 2 && (await send(ordinary[1], attacker, names[control])).statusCode === 403,
    'an attacker without the research cannot submit a blockade');
  pass((await send('', targets[0], names[attacker])).statusCode === 400, 'blockade requires a ticket');
  pass((await send(strike[1], targets[0], names[attacker], {stars: 2})).statusCode === 403, 'two-star victory cannot blockade');
  pass((await send(strike[1], targets[0], names[attacker], {blockadedProducers: [ids[0], ids[0]]})).statusCode === 403,
    'the two targets must be distinct');
  for (const id of [ids[2], ids[3], 'outside-the-snapshot']) {
    pass((await send(strike[1], targets[0], names[attacker], {blockadedProducers: [ids[0], id]})).statusCode === 403,
      'a blocked, unfinished or foreign producer cannot be picked');
  }
  pass((await send(strike[1], targets[0], names[attacker], {camp: true, dest: []})).statusCode === 403,
    'claimed headquarters damage must match the snapshot');
  pass((await send(strike[1], targets[0], names[attacker], {time: testEpoch - 100_000})).statusCode === 200,
    'a three-star headquarters victory can blockade two producers');
  const inbox = await call('/report', {name: targets[0], durable: '1'}, '', 'GET');
  const delivered = JSON.parse(zlib.gunzipSync(Buffer.from(inbox.body.trim().split('\t')[1], 'base64')));
  pass(delivered.time === testEpoch && delivered.blockadedProducers.length === 2,
    'defender receives two targets with the cutoff bounded by the start of battle');
  const ack = {name: targets[0]};
  await call('/report/ack', ack, strike[1]);
  await send(strike[1], targets[0], names[attacker]);
  pass(!(await call('/report', {...ack, durable: '1'}, '', 'GET')).body.trim(),
    'acknowledged blockade cannot be delivered again');

  timeOffset = (3 * 60 + 36) * 60_000 - 1;
  pass(await left(attacker) === 0 && (await open(attacker, targets[2])).statusCode === 429,
    'nomad still has zero attempts one millisecond before the recharge');
  timeOffset++;
  pass(await left(attacker) === 2 && await left(control) === 0,
    'only Nomad recovers both attempts at 3h 36m');
  pass((await open(attacker, targets[1])).statusCode === 409, 'the same defender still has the 4h restriction');
  const last = (await open(attacker, targets[2])).body.split(' ');
  pass(last[0] === '1' && last[2] === 'blockade', 'recovered attempt can attack a different opponent');
  pass((await send(last[1], targets[2], names[attacker], {blockadedProducers: [ids[0]]})).statusCode === 200,
    'a base with only one eligible producer can only receive one blockade');
  const damage = ['MINE@5,8', 'MILL@8,8', ...Array.from({length: 7}, (_, i) => `WALL@${10 + i},12`)];
  pass((await send(ratioStrike[1], targets[1], names[attacker], {camp: false, dest: damage.slice(0, -1)})).statusCode === 403,
    '80 percent destruction cannot cause a blockade');
  pass((await send(ratioStrike[1], targets[1], names[attacker], {camp: false, dest: damage})).statusCode === 200,
    '90 percent destruction permits a blockade with the headquarters intact');
  await publish(attacker, [university], technologies.filter(tech => tech !== 'nomad'));
  pass(await left(attacker) === 0, 'removing Nomad restores the full cooldown from retained attack history');
  timeOffset = 4 * 60 * 60_000;
  pass(await left(attacker) === 1 && await left(control) === 2, 'ordinary cooldown remains exactly four hours');
  console.log(`Raid combat extension: ${passes} checks passed.`);
}

async function checkFlyAndSpearFormat() {
  const attacker = 'fly-spear-attacker', target = 'fly-spear-target';
  for (const [device, name] of [[attacker, '苍蝇进攻'], [target, '投矛防守']]) {
    assert.equal((await call('/raid/name', {device, name})).statusCode, 200);
  }
  const code = snapshot(target, '投矛防守', 100, false, [], [], ['fly|1|0|31', 'spear_goblin|1|0|32'], 4);
  pass((await call('/base', {device: target, name: '投矛防守'}, code)).statusCode === 200,
    'format four snapshot accepts both troop keys');
  const meta = JSON.parse(data.get('meta/' + target + '.json'));
  pass(meta.combatFormat === 4 && meta.power === 2400 + 800 + 340, 'both troops contribute to cached combat power');
  const legacy = {device: attacker, power: '3540', combat: '2', training: '1'};
  const supported = {...legacy, flySpear: '1'};
  pass(!(await call('/raid/search', legacy)).body.includes(code), 'legacy client search excludes the new roster');
  pass((await call('/raid/search', supported)).body.includes(code), 'capable client search includes the new roster');
  const start = {device: attacker, target, tickets: '1', snapshot: String(meta.snapshotTime), combat: '2', training: '1'};
  pass((await call('/raid/start', start)).statusCode === 409, 'older clients cannot start against this roster');
  pass((await call('/raid/start', {...start, flySpear: '1'})).statusCode === 200,
    'capable client can start and receives a ticket');
  console.log(`Raid fly and spear format: ${passes} checks passed.`);
}

async function checkGarrisonFormat() {
  const attacker = 'garrison-attacker', target = 'garrison-target';
  for (const [device, name] of [[attacker, 'Camp A'], [target, 'Camp B']]) {
    assert.equal((await call('/raid/name', {device, name})).statusCode, 200);
  }
  const buildingId = '8d48e265-4820-4cd7-bebd-9dbba368e335';
  const unit = `soldier|1|0|71|${buildingId}|100`;
  const code = snapshot(target, 'Camp B', 100, false, [], [], [unit], 5);
  pass((await call('/base', {device: target, name: 'Camp B'}, code)).statusCode === 200,
    'garrison snapshot uploads');
  pass(mod.exports.decodeSnapshot(code).units[0] === unit, 'unit identity and building assignment survive decoding');
  const meta = JSON.parse(data.get('meta/' + target + '.json'));
  pass(meta.power > 2400 && meta.combatFormat === 5, 'stationed troops count toward combat power');
  const legacy = {device: attacker, power: String(meta.power), combat: '2', training: '1', flySpear: '1'};
  pass(!(await call('/raid/search', legacy)).body.includes(code), 'legacy search excludes garrison snapshots');
  pass((await call('/raid/search', {...legacy, garrison: '1'})).body.includes(code), 'updated client finds the snapshot');
  const start = {...legacy, target, tickets: '1', snapshot: String(meta.snapshotTime)};
  pass((await call('/raid/start', start)).statusCode === 409, 'legacy client cannot start this raid');
  pass((await call('/raid/start', {...start, garrison: '1'})).statusCode === 200, 'updated client obtains a raid ticket');
  console.log(`Raid garrison format: ${passes} checks passed.`);
}

async function checkNames() {
  const device = 'name-owner';
  const pkey = 'players/' + device + '.json';
  const rename = (name, mode) => call('/raid/name', {device, name, mode});
  const t = TestDate.now();
  pass((await rename('旧家园', 'initial')).body === 'OK\t旧家园\t0', 'first name is immediately editable');
  pass((await rename('营地名', 'initial')).body === 'OK\t旧家园\t0', 'missing cache never silently renames a registered home');
  pass((await rename('新家园')).body === 'OK\t新家园\t'+t, 'explicit rename starts cooldown');
  pass((await rename('新家园')).body === 'OK\t新家园\t'+t, 'same name is idempotent');
  pass((await rename('其他名字')).body === 'COOLDOWN\t新家园\t'+t, 'real cooldown returns existing profile');
  pass((await rename('营地名', 'initial')).body === 'OK\t新家园\t'+t, 'recovery allowed during cooldown');
  pass((await call('/base',{device,name:'错误名字'},snapshot(device,'错误名字'))).body === 'NAME_MISMATCH\t新家园\t'+t, 'stale upload returns registered profile');
  const conflict = await call('/raid/start', {device, name:'错误名字', target:'test-target'});
  pass(conflict.body === 'NAME_MISMATCH\t新家园\t'+t && !data.has('quota/'+device+'.json'),
    'ticket identity mismatch restores profile without spending quota');
  timeOffset += 7 * 86400000;
  pass((await rename('下一个')).statusCode === 200,'cooldown boundary');
  pass((await rename('错误|名字')).statusCode === 400,'invalid name');
  const race = await Promise.all(['one','two'].map(device=>call('/raid/name',{device,name:'同一个'})));
  pass(race.filter(r=>r.statusCode===200).length===1 && race.some(r=>r.body==='TAKEN'),'atomic name reservation');
  const old=data.get(pkey);
  data.set(pkey,Buffer.from('{broken'));
  pass((await rename('另一个')).statusCode===500 && data.get(pkey).toString()==='{broken','read failure cannot overwrite profile');
  data.set(pkey,old);
  const put=OSS.prototype.put;
  OSS.prototype.put=async function(key,...args){
    if(key===pkey) throw new Error('write failure');
    return put.call(this,key,...args);
  };
  timeOffset += 7 * 86400000;
  pass((await rename('失败改名')).statusCode===500 && data.has('names/'+encodeURIComponent('下一个')+'.json')
    && data.get(pkey)===old,'failed profile write preserves original name');
  OSS.prototype.put=put;
  pass((await rename('失败改名')).statusCode === 200, 'same device retries interrupted reservation');
  const pair = await Promise.all(['候选甲', '候选乙'].map(name=>call('/raid/name',{device:'same-device',name,mode:'initial'})));
  pass(pair[0].body===pair[1].body && ['候选甲','候选乙'].filter(n=>data.has('names/'+encodeURIComponent(n)+'.json')).length===1,
    'simultaneous first names agree and release unused reservation');
  data.set('players/future.json',Buffer.from(JSON.stringify({name:'时钟回拨',renameAt:TestDate.now()+86400000})));
  pass((await call('/raid/name',{device:'future',name:'时钟恢复'})).statusCode===200,
    'future timestamp does not create indefinite cooldown');
  const batch=[];
  for(let i=0;i<12;i++){
    const device='search-'+i,name='搜索'+i;
    await call('/raid/name',{device,name});
    batch.push(snapshot(device,name));
    await call('/base',{device,name},batch[i]);
  }
  const get=OSS.prototype.get;
  let busy=0,peak=0;
  OSS.prototype.get=async function(key){
    if(!key.startsWith('meta/search-')) return get.call(this,key);
    peak=Math.max(peak,++busy);
    try { await Promise.resolve(); return await get.call(this,key); }
    finally { busy--; }
  };
  const found=await call('/raid/search',{device:'observer',power:'1'});
  OSS.prototype.get=get;
  pass(peak===8 && found.body.split('\n').slice(1).join('\n')===[batch[0],batch[1],batch[10]].join('\n'),
    'metadata concurrency limited to eight, preserving stable order');
  console.log('Raid names: '+passes+' checks passed.');
}

async function checkSyncV2() {
  // All requests below go to the local handler; no network or production data.
  const targets = ['sync-defender', 'sync-other', 'sync-race', 'sync-timeout'];
  const players = ['sync-a', 'sync-b', 'sync-c', 'sync-d', 'sync-e', 'sync-f', 'sync-g'];
  const names = {};
  for (const device of targets.concat(players)) {
    names[device] = '测试' + Object.keys(names).length;
    assert.equal((await call('/raid/name', {device, name:names[device]})).statusCode, 200);
  }
  const [target, other, race, timeout] = targets;
  const id = 'd9b20908-396c-4145-804c-02b4f391890b';
  const base = (device, wood=150, units=[]) => snapshot(device, names[device], wood, false,
    ['WOOD_STORAGE|4|4|2|2|1|0|0|0|0|0|i'+id], [], units);
  const publish = (device, code) => call('/base', {device, name:names[device], sync:'2'}, code);
  const find = async (device, power=1, exact=false, sync='2') =>
    (await call('/raid/search'+(exact?'/exact':''), {device, power, sync})).body.split('\n').slice(1);
  const open = (device, target, code, sync='2') => call('/raid/start', {device, name:names[device], target, tickets:'1',
    snapshot: String(mod.exports.decodeSnapshot(code).time), sync});
  const release = (device,ticket) => call('/raid/release', {device,ticket});
  const read = async target => (await call('/report', {name:target, durable:'1',sync:'2'}, '', 'GET')).body;
  const [a,b,c,d,e,f,g] = players;
  const old = base(target);
  timeOffset++;
  const current = base(target, 200);
  assert.equal((await publish(target,current)).statusCode,200);
  pass((await publish(target,old)).body==='STALE_SNAPSHOT\t'+TestDate.now()
      && (await find(a))[0]===current, 'out-of-order upload cannot replace a newer snapshot');
  pass((await publish(target,current)).statusCode===200 && (await publish(target,base(target,300))).statusCode===409,
    'equal revision is idempotent only for the same payload');
  pass((await open(a,target,old)).statusCode===409, 'outdated candidates do not consume attempts');
  const starts = await Promise.all([open(a,target,current),open(b,target,current)]);
  const win = starts.findIndex(x=>x.statusCode===200), loser = 1-win;
  pass(win >= 0 && starts[loser].body==='TARGET_PROTECTED' && starts[win].body.endsWith(' sync2'),
    'concurrent starts issue exactly one permit and advertise sync2');
  const owner=[a,b][win], rival=[a,b][loser], ticket=starts[win].body.split(' ')[1];
  pass(!(await find(c)).includes(current), 'reserved defender disappears from search');
  assert.equal((await release(owner,ticket)).statusCode,200);
  const next = await open(rival,target,current);
  pass(next.statusCode===200 && next.body.startsWith('1 '), 'retreat releases the target without charging a blocked attacker');
  const permit=next.body.split(' ')[1];
  await release(owner,ticket);
  pass((await open(c,target,current)).body==='TARGET_PROTECTED', 'replayed release never cancels a successor');
  const submit=(to,token,report)=>call('/report',{to,ticket:token},zlib.gzipSync(Buffer.from(JSON.stringify(report),'utf8')).toString('base64'));
  const report={f:1,id:'synthetic-report',defId:target,atk:names[rival],time:TestDate.now(),snapshotTime:TestDate.now(),
    stars:1,loss:[25,0,0,0,0,0,0],dest:['WOOD_STORAGE@4,4'],buildingIds:[id],deaths:[]};
  const saved = await submit(target,permit,report);
  const delivered = await read(target);
  const decoded = JSON.parse(zlib.gunzipSync(Buffer.from(delivered.split('\t')[1], 'base64')).toString('utf8'));
  pass(saved.statusCode===200 && decoded.atk===names[rival] && decoded.buildingIds[0]===id
    && decoded.snapshotTime===report.snapshotTime && !(await read(rival)), 'UTF-8 and building identity reach only the right defender');
  await release(rival,permit);
  pass(await read(target)===delivered && (await open(c,target,current)).statusCode===409,
    'late release does not remove a report or break pending protection');
  const grants = async device => (await call('/raid/settlements',{device},permit)).body;
  pass(decoded.settlementV2 && (await grants(rival))==='', 'unconfirmed resources remain pending');
  const oldRead=await call('/report',{name:target},'','GET');
  await call('/report/ack',{name:target},permit);
  pass(!oldRead.body && await read(target)===delivered,'legacy read and ACK cannot consume a v2 report');
  const ack=(value)=>call('/report/ack',{name:target,sync:'2'},permit+'\t'+value);
  const actual='13,0,0,0,0,0,0';
  pass((await ack('26,0,0,0,0,0,0')).statusCode===400 &&
      (await ack('13,0,0,1,0,0,0')).statusCode===400 && await read(target)===delivered,
      'invalid actuals cannot clear a pending receipt');
  assert.equal((await ack(actual)).statusCode,200);
  await ack('0,0,0,0,0,0,0');
  pass(await grants(rival)===permit+'\t'+actual && await grants(rival)===permit+'\t'+actual &&
    !(await grants(owner)), 'only the attacker can repeatedly read the original settled amounts');
  await submit(target,permit,report);
  pass(!(await read(target)), 'a retry after ACK never resurrects the report');
  const oldClient=base(other);
  await call('/base',{device:other,name:names[other]},oldClient);
  const strictSearch = await call('/raid/search',{device:c,power:1,sync:'2',requireReceipt:'1'});
  const strictOpen = await call('/raid/start',{device:c,name:names[c],target:other,snapshot:String(TestDate.now()),
    tickets:'1',sync:'2',requireReceipt:'1'});
  pass(strictSearch.body.split('\n')[0].endsWith(' sync2') && !strictSearch.body.includes(oldClient)
    && strictOpen.body==='TARGET_UNAVAILABLE', 'receipt-only search and launch exclude old defenders without charging');
  const t=base(timeout);
  await publish(timeout,t);
  const equalPower=mod.exports.snapshotPower(mod.exports.decodeSnapshot(t));
  for (const exact of [false,true]) {
    const oldList=await find(c,equalPower,exact,'1'), newList=await find(g,equalPower,exact);
    pass(oldList.includes(oldClient) && !oldList.includes(t) && newList.includes(t) && !newList.includes(oldClient),
      (exact?'exact refresh':'normal search')+' only matches equal settlement protocols even without requireReceipt');
  }
  const legacyOpen={device:c,name:names[c],target:timeout,snapshot:String(TestDate.now())};
  pass((await open(g,other,oldClient)).body==='TARGET_UNAVAILABLE' &&
    (await open(c,timeout,t,'1')).body==='TARGET_UNAVAILABLE' &&
    (await call('/raid/start',legacyOpen)).body==='TARGET_UNAVAILABLE' &&
    (await call('/raid/start',{...legacyOpen,sync:'2'})).body==='TARGET_UNAVAILABLE',
    'both directions of mixed launches and ticketless v2 launches are refused');
  const left=async (device,sync)=>(await call('/raid/search',{device,sync})).body.split(' ')[1];
  pass(await left(g,'2')==='2' && await left(c,'1')==='2','version mismatch does not spend either attacker quota');
  const legacyStart=await open(c,other,oldClient,'1');
  const legacyTicket=legacyStart.body.split(' ')[1];
  assert.equal(legacyStart.body.split(' ').length,2);
  timeOffset++;
  assert.equal((await publish(other,base(other,99))).statusCode,200);
  const [prefix,suffix]=zlib.gunzipSync(Buffer.from(reportFor(other,names[c]),'base64')).toString('utf8').split('测试');
  const gbk=zlib.gzipSync(Buffer.concat([Buffer.from(prefix),Buffer.from([0xb2,0xe2,0xca,0xd4]),Buffer.from(suffix)])).toString('base64');
  assert.equal((await call('/report',{to:other,ticket:legacyTicket},gbk)).statusCode,200);
  const legacy=JSON.parse(zlib.gunzipSync(Buffer.from((await read(other)).split('\t')[1],'base64')));
  pass(legacy.atk===names[c], 'old GBK Chinese names are transcoded to UTF-8 before delivery');
  pass(!legacy.settlementV2 && legacy.buildingIds[0]===id && legacy.snapshotTime===mod.exports.decodeSnapshot(oldClient).time,
    'old permit survives defender upgrade with original settlement and original launch IDs');
  await call('/report/ack',{name:other,sync:'2'},legacyTicket);
  pass(!(await read(other)), 'upgraded defender can still acknowledge an outstanding old report');
  const expired=(await open(d,timeout,t)).body.split(' ')[1];
  timeOffset+=16*60_000;
  const successor=await open(e,timeout,t);
  const late=await submit(timeout,expired,{...report,defId:timeout,atk:names[d],snapshotTime:mod.exports.decodeSnapshot(t).time});
  pass(successor.statusCode===200 && late.statusCode===403 && !(await read(timeout)),
    'expired lease can be replaced and cannot clobber a successor');
  const first=base(race,200), newer=(timeOffset++,base(race,300));
  await Promise.all([publish(race,first),publish(race,newer)]);
  pass((await find(f)).includes(newer) && !(await find(f)).includes(first), 'concurrent uploads expose exactly the latest version');
  const troopSource=fs.readFileSync(path.join(__dirname,'../core/src/main/java/com/shatteredpixel/shatteredpixeldungeon/home/HomeTroop.java'),'utf8');
  const entries=Array.from(troopSource.matchAll(/^\s*[A-Z][A-Z_0-9]*\s*\(\s*"([a-z_0-9]+)",\s*(\d+),\s*(\d+),\s*(\d+),\s*([\d.]+)f,/gm));
  assert.ok(entries.length>=19);
  assert.deepEqual(entries.map(entry=>entry[1]),
    Array.from(troopSource.matchAll(/^\s*[A-Z][A-Z_0-9]*\s*\(\s*"([a-z_0-9]+)"/gm), row=>row[1]),
    'all Java troop enum entries must have a testable score');
  for (const [,key,hp,min,max,def] of entries) {
    const score=mod.exports.snapshotPower({units:[key+'|1|0|1']});
    assert.equal(score,Math.round(hp*10+(Number(min)+Number(max))*10+hp*def*10),key);
  }
  pass(true, 'all '+entries.length+' Java roster defaults contribute matching server power');
  const projects=targetLevel=>mod.exports.snapshotPower({buildings:['BARRACKS','WOOD_STORAGE'].map(type=>
    type+'|4|4|2|2|1|0|0|0|0|0|'+targetLevel+'|5000|6000')});
  pass(projects(1)===240+75 && projects(2)===240+100+75+30,
    'new buildings have HP only; upgrading retains existing population and storage bonuses');
  const troops=['eagle|1|0|1','skeleton_balloon|1|0|2','dm200|1|0|3'];
  timeOffset++;
  const roster=base(race,100,troops);
  await publish(race,roster);
  pass((await find(g,2400+105+600+900+790,true)).includes(roster), 'exact refresh finds all three new troop types');
  console.log('Raid sync v2: '+passes+' checks passed.');
}

async function checkSyncRecovery(){
  const users = ['offline-a','offline-b','offline-c','offline-d','offline-e'];
  const places = ['camp-w','camp-x','camp-y','camp-z','camp-t','camp-u','camp-v'];
  const [a,b,c,d,e] = users, [w,x,y,z,t,u,v] = places;
  const display = {};
  for (const owner of users.concat(places)) {
    display[owner]='演练'+Object.keys(display).length;
    assert.equal((await call('/raid/name',{device:owner,name:display[owner]})).statusCode,200);
  }
  const room='cf36e89d-3f0c-419d-9fb9-6bc49e908c43';
  const order='eb848fd3-f3b3-469a-97c2-ecb300b01a40';
  const warehouse='50468f04-895c-4d33-ad37-a879ffbc1967';
  const camp = (owner,wood=300)=>snapshot(owner,display[owner],wood,false,[
    'WOOD_STORAGE|4|4|2|2|1|0|0|0|0|0|i'+warehouse,
    'MINE|6|4|2|2|1|0|0|20|0|0|p503ec384-1a79-4b4d-bf31-ae45307a7ae2',
    'BATTLE_POTION_ROOM|8|8|2|2|3|0|0|0|0|0|p'+room
  ], [], [], 6,[order+'|healing|'+(TestDate.now()-2000)]);
  const original=TestDate.now();
  const upload=(device,code)=>call('/base',{device,name:display[device],sync:'2'},code);
  for (const p of places) assert.equal((await upload(p,camp(p))).statusCode,200);
  const opts={sync:'2',requireReceipt:'1',tickets:'1',combat:'2',training:'1',flySpear:'1',garrison:'1',battlePotions:'1',universityCombat:'1'};
  const open=(device,target)=>call('/raid/start',{device,name:display[device],target,snapshot:String(original),...opts});
  const read=async name=>(await call('/report',{name,durable:'1',sync:'2'},'','GET')).body;
  const ack=(name,row)=>call('/report/ack',{name,sync:'2'},row);
  const grant=async (device,token)=>(await call('/raid/settlements',{device},token)).body;
  const post=(device,to,ticket)=>call('/report',{to,ticket},zlib.gzipSync(Buffer.from(JSON.stringify({
    f:1,id:'mock-'+to,atk:display[device],defId:to,stars:2,snapshotTime:original,time:original,settlementV2:true,
    dest:['WOOD_STORAGE@4,4','MINE@6,4','BATTLE_POTION_ROOM@8,8'],deaths:[],loss:[25,0,0,0,0,0,0],
    stockLoss:[0,10,0],plunderBalance:[1,0,0,0,0,0,0],plunderStock:[0,0,0],brewAt:original
  }),'utf8')).toString('base64'));
  const quotaAttempts=await Promise.all([w,x,y].map(target=>open(a,target)));
  pass(quotaAttempts.filter(r=>r.statusCode===200).length===2 &&
      quotaAttempts.filter(r=>r.statusCode===429).length===1,
    'simultaneous distinct raids cannot overspend a single attacker quota');
  const free=[w,x,y][quotaAttempts.findIndex(r=>r.statusCode===429)];
  pass((await open(b,free)).statusCode===200,'failed quota claim releases the unused defender');
  const token=(await open(c,z)).body.split(' ')[1];
  const put=OSS.prototype.put;
  let interrupted=0;
  OSS.prototype.put=async function(key,...args) {
    if (!interrupted && key.startsWith('reports/'+z+'/')) {
      interrupted++;
      throw new Error('synthetic interruption before inbox commit');
    }
    return put.call(this,key,...args);
  };
  try { assert.equal((await post(c,z,token)).statusCode,500); }
  finally { OSS.prototype.put=put; }
  await call('/raid/release',{device:c,ticket:token});
  const pending=await read(z);
  const decoded=JSON.parse(zlib.gunzipSync(Buffer.from(pending.split('\t')[1],'base64')));
  pass(interrupted===1 && decoded.brewLoot===16 && decoded.brewRoom===room && decoded.brewOrders[0]===order &&
    decoded.buildingIds[0]===warehouse && decoded.buildingIds[2]===room,
    'defender recovers an interrupted durable submission including brewing and stable IDs');
  const retries=await Promise.all([post(c,z,token),post(c,z,token)]);
  pass(retries.every(r=>r.body==='OK 16') && pending===await read(z),'concurrent submission retries reuse one receipt and one report');
  const partial=token+'\t20,7,0,0,0,0,16';
  let failed=false;
  OSS.prototype.put=async function(key,...args) {
    if (!failed && key==='defense/'+z+'.json') {
      failed=true;
      throw new Error('synthetic interruption after debit receipt');
    }
    return put.call(this,key,...args);
  };
  try { assert.equal((await ack(z,partial)).statusCode,500); }
  finally { OSS.prototype.put=put; }
  pass(failed && await read(z)===pending && await grant(c,token)===partial,
    'a lost ACK still exposes exactly the original immutable debit and keeps the inbox retryable');
  await ack(z,partial);
  pass(!(await read(z)) && await grant(c,token)===partial && (await open(b,z)).body==='TARGET_PROTECTED',
    'ACK retry finishes protection without awarding twice');
  const cancelled=(await open(d,t)).body.split(' ')[1];
  await call('/raid/release',{device:d,ticket:cancelled});
  pass((await post(d,t,cancelled)).statusCode===403 && !(await read(t)),
    'a cancelled raid never enters the defender inbox');
  const token2=(await open(d,u)).body.split(' ')[1];
  timeOffset++;
  await upload(u,camp(u,150));
  const acceptance=await post(d,u,token2);
  pass(acceptance.statusCode===200 && !!(await read(u)), 'published changes after launch do not corrupt the original permit');
  const id=(await open(e,v)).body.split(' ')[1];
  const [first,second]=await Promise.all([post(e,v,id),post(e,v,id)]);
  pass(first.statusCode===200 && second.statusCode===200 && (await read(v)).split('\n').length===1,
    'simultaneous initial report submissions converge on one receipt');
  console.log('Raid sync recovery: '+passes+' checks passed.');
}

(async()=>{
  if (process.argv.includes('--version')) return checkRaidVersion();
  if (process.argv.includes('--sync-recovery')) return checkSyncRecovery();
  if (process.argv.includes('--sync-v2')) return checkSyncV2();
  if (process.argv.includes('--names')) return checkNames();
  if (process.argv.includes('--battle-potion-regression')) {
    await checkBattlePotionRaid();
    await checkBattlePotionRaid(true);
    return;
  }
  if (process.argv.includes('--garrison')) return checkGarrisonFormat();
  if (process.argv.includes('--fly-spear')) return checkFlyAndSpearFormat();
  if (process.argv.includes('--unnamed')) return checkUnnamedHome();
  if (process.argv.includes('--exact-refresh')) return checkExactRefresh();
  if (process.argv.includes('--combat-tech')) return checkCombatTechnology();
  if (process.argv.includes('--combat-extension')) return checkCombatExtension();
  if (process.argv.includes('--defense-regression')) {
    await checkDefenseProtection();
    return;
  }
  await checkRaidVersion();
  pass((await call('/raid/name',{device:'audit-A',name:'审核甲'})).statusCode===200,'register isolated device A');
  pass((await call('/raid/name',{device:'audit-B',name:'审核乙'})).statusCode===200,'register isolated device B');
  const a=snapshot('audit-A','审核甲');
  timeOffset++;
  const a2=snapshot('audit-A','审核甲',200),b=snapshot('audit-B','审核乙');
  pass((await call('/base',{device:'audit-A',name:'审核甲'},a)).statusCode===200,'first upload creates base');
  pass((await call('/base',{device:'audit-A',name:'审核甲'},a2)).statusCode===200,'second upload accepted');
  pass(data.get('bases/audit-A.txt').toString()===a2,'same device replaces old content');
  pass([...data.keys()].filter(k=>k.startsWith('bases/')).length===1,'repeat upload creates no duplicate');
  pass(mod.exports.decodeSnapshot(data.get('bases/audit-A.txt').toString()).owner==='audit-A','payload retains device identity');
  await call('/base',{device:'audit-B',name:'审核乙'},b);
  pass([...data.keys()].filter(k=>k.startsWith('bases/')).length===2,'different devices have separate object names');
  const search=await call('/raid/search',{device:'audit-A',power:'1'});
  const candidates=search.body.split('\n').slice(1).filter(Boolean).map(mod.exports.decodeSnapshot);
  pass(candidates.length===1 && candidates[0].owner==='audit-B','search excludes own storage key');
  pass((await call('/base',{device:'unnamed',name:'未注册'},snapshot('unnamed','未注册'))).statusCode===409,'unregistered device cannot upload');
  pass((await call('/base',{device:'audit-A',name:'别的名字'},a)).statusCode===409,'registered name mismatch is rejected');
  pass((await call('/base',{device:'audit-A',name:'审核甲'},'broken snapshot body')).statusCode===400,'corrupt snapshot rejected');
  timeOffset++;
  await call('/base',{device:'audit-B',name:'审核乙'},snapshot('audit-B','审核乙',100,true));
  const damaged=await call('/raid/search',{device:'audit-A',power:'1'});
  pass(damaged.body.split('\n').filter(Boolean).length===1,'damaged base excluded from search');
  timeOffset++;
  await call('/base',{device:'audit-B',name:'审核乙'},snapshot('audit-B','审核乙'));
  pass((await call('/raid/start',{device:'audit-A',target:'audit-B'})).statusCode===200,'legacy attacker can start a valid raid');
  const report=reportFor('audit-B','审核甲');
  pass((await call('/report',{to:'audit-B'},report)).statusCode===200,'report submitted');
  pass((await call('/report',{name:'audit-A'},'','GET')).body==='','report isolated between recipients');
  pass((await call('/report',{name:'audit-B'},'','GET')).body===report,'recipient receives report');
  pass((await call('/report',{name:'audit-B'},'','GET')).body==='','report consumed once by current protocol');
  const mismatch=await call('/base',{device:'audit-A',name:'审核甲'},snapshot('audit-B','审核乙'));
  pass(mismatch.statusCode===400 && mismatch.body==='OWNER_MISMATCH','snapshot from a different device rejected');
  const mismatchedName=await call('/base',{device:'audit-A',name:'审核甲'},snapshot('audit-A','审核乙'));
  pass(mismatchedName.statusCode===409 && mismatchedName.body==='NAME_MISMATCH','snapshot name must match registered name');
  pass(data.get('bases/audit-A.txt').toString()===a2,'invalid snapshots do not replace the last good upload');
  const self=await call('/raid/start',{device:'audit-A',target:'audit-A'});
  pass(self.statusCode===409,'self target rejected');
  const missing=await call('/raid/start',{device:'audit-B',target:'missing-base'});
  pass(missing.statusCode===409,'missing target rejected');
  await call('/raid/name',{device:'audit-C',name:'审核丙'});
  await call('/raid/start',{device:'audit-C',target:'audit-A'});
  const repeat=await call('/raid/start',{device:'audit-C',target:'audit-A'});
  pass(repeat.statusCode===409,'repeat target rejected at start');
  pass((await call('/raid/start',{device:'audit-C',target:'audit-B'})).statusCode===409,'old client also respects defense protection');
  await call('/raid/name',{device:'audit-D',name:'审核丁'});
  await call('/base',{device:'audit-D',name:'审核丁'},snapshot('audit-D','审核丁'));
  pass((await call('/raid/start',{device:'audit-C',target:'audit-D'})).statusCode===200,'invalid targets did not consume second attack');
  pass((await call('/raid/start',{device:'audit-C',target:'audit-B'})).statusCode===429,'third attack in four hours blocked');
  console.log(`Raid server audit: ${passes} checks passed.`);
})().catch(e=>{console.error(e);process.exitCode=1;});
