// End-to-end test: starts a real Paper server and lets mineflayer bots die and use graves.
// Run it through scripts/e2e-test.sh, which prepares the server.
// usage: node e2e.js <serverDir> <java> <botVersion> [pack] [money] [map]
const { spawn } = require('child_process');
const http = require('http');
const fs = require('fs');
const path = require('path');
const mineflayer = require('mineflayer');
const { Vec3 } = require('vec3');
const [dir, java, version, withPack, withMoney, withMap] = process.argv.slice(2);
const PORT = Number(process.env.E2E_PORT || 25640);
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
let server, log = '';
const results = [];
const check = (name, ok, detail = '') => { results.push(ok); console.log(`${ok ? 'PASS' : 'FAIL'} ${name} ${detail}`); };

// Stands in for CraftShelf, with a version newer than any.
const asked = [];
const site = http.createServer((req, res) => { asked.push(req.url); res.end('{"number":"99.1.0"}'); }).listen(0, '127.0.0.1');

async function startServer() {
  if (!site.listening) await new Promise((r) => site.once('listening', r));
  log = '';
  server = spawn(java, ['-Xms1G', '-Xmx1G', '-Duser.language=en', `-Dboundgrave.updates=http://127.0.0.1:${site.address().port}`, '-jar', 'paper.jar', 'nogui'], { cwd: dir });
  server.stdout.on('data', (d) => { log += d; });
  server.stderr.on('data', (d) => { log += d; });
  await waitLog(/Done \(/, 240000);
}
async function waitLog(re, timeout = 20000) {
  const end = Date.now() + timeout;
  while (Date.now() < end) { if (re.test(log)) return; await sleep(200); }
  throw new Error('timeout waiting for ' + re);
}
const cmd = (c) => server.stdin.write(c + '\n');
// The rule for natural spawning has another name from 1.21.11 on; the server ignores the one it does not know.
const calm = () => { cmd('gamerule doMobSpawning false'); cmd('gamerule spawn_mobs false'); cmd('kill @e[type=!player,type=!item,type=!text_display]'); };
const plain = () => log.replace(/\x1b\[[0-9;]*m/g, '');
async function ask(c, re, wait = 1000) { log = ''; cmd(c); await sleep(wait); return re.exec(plain()); }
const passed = async (c) => !!(await ask(c, /Test passed/));
// Item entities of one kind only: chickens lay eggs, so "any item" is not reliable.
const dropped = (item) => `execute if entity @e[type=item,nbt={Item:{id:"minecraft:${item}"}}]`;

async function join(name) {
  const bot = mineflayer.createBot({ host: '127.0.0.1', port: PORT, username: name, version, auth: 'offline' });
  await new Promise((res, rej) => { bot.once('spawn', res); bot.once('kicked', (r) => rej(new Error('kicked ' + r))); bot.once('error', rej); });
  bot.on('death', () => setTimeout(() => { try { bot.respawn(); } catch (e) { /* already respawned */ } }, 500));
  await sleep(1500);
  return bot;
}
// The newest grave of a player (the list is oldest first), or null.
async function graveOf(name) {
  log = ''; cmd(`graves list ${name}`); await sleep(1000);
  const all = [...plain().matchAll(/(\S+) (-?\d+) (-?\d+) (-?\d+)\s+(\d+) item/g)];
  const m = all[all.length - 1];
  return m ? { x: +m[2], y: +m[3], z: +m[4], items: +m[5] } : null;
}
// From 1.21.2 to 1.21.5 the game says it is sneaking with entity_action too, which the bot library leaves out.
function sneak(bot, on) {
  bot.setControlState('sneak', on);
  if (/^1\.21\.[2-5]$/.test(version)) {
    bot._client.write('entity_action', { entityId: bot.entity.id, actionId: on ? 'start_sneaking' : 'stop_sneaking', jumpBoost: 0 });
  }
}
async function itemsHeld(name, item) {
  const m = await ask(`clear ${name} minecraft:${item} 0`, /Found (\d+) matching/);
  return m ? +m[1] : 0;
}
// Every death has a place of its own, away from where players come back but still in loaded land: a second
// grave in one place stands on top of the first, and players beside it pick up what it drops.
let deaths = 0;
async function dieAway(bot, name) {
  const n = deaths++;
  cmd(`tp ${name} ${(n % 6) * 6 - 15} ${Math.floor(bot.entity.position.y)} ${16 + Math.floor(n / 6) * 6} 90 0`); await sleep(1000);
  cmd(`kill ${name}`); await sleep(2500);
  return graveOf(name);
}
async function goTo(bot, name, g) {
  cmd(`tp ${name} ${g.x + 1} ${g.y} ${g.z}`);
  for (let i = 0; i < 20; i++) {
    await sleep(300);
    const b = bot.blockAt(new Vec3(g.x, g.y, g.z));
    if (b && b.name === 'player_head') return b;
  }
  return bot.blockAt(new Vec3(g.x, g.y, g.z));
}
function setConfig(pairs) {
  const f = path.join(dir, 'plugins/BoundGrave/config.yml');
  let s = fs.readFileSync(f, 'utf8');
  for (const [k, v] of Object.entries(pairs)) s = s.replace(new RegExp(`(  ${k}: ).*`), `$1${v}`);
  fs.writeFileSync(f, s);
}

(async () => {
  try {
    await startServer(); calm();
    cmd('gamerule keepInventory false'); cmd('gamerule doImmediateRespawn true');
    let bot = await join('Tester');
    const other = await join('Other');
    cmd('op Tester');

    // 1. a grave appears, nothing stays on the ground
    cmd('clear Tester'); cmd('kill @e[type=item]'); cmd('give Tester diamond 5'); cmd('give Tester iron_chestplate'); await sleep(800);
    let g = await dieAway(bot, 'Tester');
    check('a grave is made on death', !!g && g.items === 6, g ? `(${g.items} items at ${g.x} ${g.y} ${g.z})` : '');
    if (!g) throw new Error('no grave');
    check('the grave is a head block', await passed(`execute if block ${g.x} ${g.y} ${g.z} minecraft:player_head`));
    // Tester looked west, so whoever follows from the east sees the face (a head turned by 4 looks east).
    check('the head looks at whoever walks up to it', await passed(`execute if block ${g.x} ${g.y} ${g.z} minecraft:player_head[rotation=4]`));
    const stray = await ask(dropped('diamond'), /Count: (\d+)/);
    check('nothing dropped on the ground', !stray, stray ? `(${stray[1]} item entities)` : '');
    check('a hologram shows above it', await passed('execute if entity @e[type=text_display]'));
    check('a grave compass is given after respawning', (await itemsHeld('Tester', 'compass')) === 1);
    const first = await graveOf('Tester');
    cmd('kill Tester'); await sleep(2500);
    const still1 = await graveOf('Tester');
    check('dying again with only the compass makes no new grave', !!first && !!still1 && still1.x === first.x && still1.z === first.z && still1.items === first.items);
    cmd(`setblock ${g.x} ${g.y} ${g.z} minecraft:air`); await sleep(2500);
    check('a grave block that was removed comes back, facing the same way', await passed(`execute if block ${g.x} ${g.y} ${g.z} minecraft:player_head[rotation=4]`));

    // 2. another player cannot open or break it
    let block = await goTo(other, 'Other', g);
    await other.activateBlock(block).catch(() => {}); await sleep(800);
    try { await other.dig(block, true); } catch (e) { /* the break is cancelled */ }
    await sleep(800);
    check('others cannot open or break it', await passed(`execute if block ${g.x} ${g.y} ${g.z} minecraft:player_head`)
      && (await graveOf('Tester')) !== null);

    // 3. the owner gets everything back, armour is put on
    block = await goTo(bot, 'Tester', g);
    await bot.activateBlock(block).catch(() => {}); await sleep(1200);
    const diamonds = await itemsHeld('Tester', 'diamond');
    check('the owner gets the items back', diamonds === 5 && (await graveOf('Tester')) === null, `(${diamonds} diamonds)`);
    const chest = bot.inventory.slots[6];
    check('armour is put on', !!chest && chest.name === 'iron_chestplate');
    check('the grave block is gone', !(await passed(`execute if block ${g.x} ${g.y} ${g.z} minecraft:player_head`)));
    check('the compass disappears with the grave', (await itemsHeld('Tester', 'compass')) === 0);

    // 4. explosions do not destroy it; breaking it as the owner drops everything
    g = await dieAway(bot, 'Tester');
    cmd(`summon tnt ${g.x + 1} ${g.y} ${g.z} {fuse:1}`); await sleep(2500);
    check('explosions do not destroy it', await passed(`execute if block ${g.x} ${g.y} ${g.z} minecraft:player_head`));
    cmd('kill @e[type=item]'); await sleep(300);
    block = await goTo(bot, 'Tester', g);
    cmd(`gamemode creative Tester`); await sleep(500);
    try { await bot.dig(block, true); } catch (e) { /* ignore */ }
    await sleep(1000);
    cmd(`gamemode survival Tester`);
    // the owner stands next to it and may pick the drops up right away
    const onGround = await passed(dropped('diamond'));
    const pickedUp = await itemsHeld('Tester', 'diamond');
    check('breaking it drops the items', (onGround || pickedUp === 5) && (await graveOf('Tester')) === null,
      onGround ? '(on the ground)' : `(${pickedUp} diamonds picked up)`);

    // 5. graves survive a restart
    cmd('kill @e[type=item]'); cmd('clear Tester'); cmd('give Tester gold_ingot 7'); await sleep(500);
    g = await dieAway(bot, 'Tester');
    other.quit(); bot.quit(); await sleep(1000);
    cmd('stop'); await new Promise((r) => server.once('exit', r));
    await startServer();
    const after = await graveOf('Tester');
    bot = await join('Tester');
    // the notice comes a few seconds after joining, to admins only
    const news = { Tester: [], News: [] }; bot.on('messagestr', (m) => news.Tester.push(m));
    const plainPlayer = await join('News'); plainPlayer.on('messagestr', (m) => news.News.push(m));
    await sleep(4000); plainPlayer.quit();
    const about = (l) => l.filter((m) => /BoundGrave 99\.1\.0 is out/.test(m)).length;
    check('admins and the console hear of a new version', about(news.Tester) === 1 && about(news.News) === 0 && /BoundGrave 99\.1\.0 is out .*https:\/\/shelf\.aki\.sh\/en\/p\/boundgrave\/v\/99\.1\.0/.test(plain())
      && asked.length > 0 && asked.every((u) => u === `/api/v1/projects/boundgrave/latest?on=paper&mc=${path.basename(dir).replace('purpur-', '')}`), `(${about(news.Tester)}, ${about(news.News)}, ${asked[0]})`);
    await goTo(bot, 'Tester', g);
    await sleep(1000);
    check('graves survive a restart', !!after && after.items === 7 && await passed(`execute if block ${g.x} ${g.y} ${g.z} minecraft:player_head`),
      after ? `(${after.items} items)` : '');
    check('the hologram comes back', await passed('execute if entity @e[type=text_display]'));

    // 6. others may open it after public-after; 7. expired graves drop their items
    setConfig({ 'public-after': '5s' });
    cmd('graves reload'); await sleep(500);
    // a file with a mistake in it is refused; that public-after stayed shows below
    const cfg = path.join(dir, 'plugins/BoundGrave/config.yml'), good = fs.readFileSync(cfg, 'utf8');
    fs.writeFileSync(cfg, good + '\nbroken: "\n'); log = '';
    cmd('graves reload'); await sleep(800);
    check('settings with a mistake are not loaded', /Not reloaded: there is a mistake/.test(plain()) && /config\.yml has a mistake/.test(plain()));
    fs.writeFileSync(cfg, good);
    const other2 = await join('Other');
    block = await goTo(other2, 'Other', after);
    await other2.activateBlock(block).catch(() => {}); await sleep(1200);
    check('anyone can open it after public-after', (await itemsHeld('Other', 'gold_ingot')) === 7);
    setConfig({ 'expire-after': '12s' });
    cmd('graves reload'); await sleep(500);
    cmd('clear Tester'); cmd('kill @e[type=item]'); cmd('give Tester emerald 3'); await sleep(500);
    g = await dieAway(bot, 'Tester');
    await sleep(14000);
    // A player who respawned beside it may have picked them up already.
    const kept = await graveOf('Tester'), lying = await passed(dropped('emerald'));
    const taken = await itemsHeld('Tester', 'emerald') + await itemsHeld('Other', 'emerald');
    check('expired graves drop their items', kept === null && (lying || taken === 3),
      `(grave ${kept ? 'still there' : 'gone'}, ${lying ? 'on the ground' : `${taken} picked up`})`);
    setConfig({ 'public-after': '15m', 'expire-after': '30m' });
    cmd('graves reload'); await sleep(500);

    // 8. with BoundPack (on-death: drop), the backpack contents go into the grave
    if (withPack === 'pack') {
      const pf = path.join(dir, 'plugins/BoundPack/config.yml');
      fs.writeFileSync(pf, fs.readFileSync(pf, 'utf8').replace('on-death: keep', 'on-death: drop'));
      cmd('bp reload'); cmd('clear Tester'); cmd('kill @e[type=item]'); cmd('give Tester lapis_lazuli 9'); await sleep(800);
      const opened = new Promise((res) => bot.once('windowOpen', res));
      bot.chat('/bp');
      const w = await Promise.race([opened, sleep(4000).then(() => null)]);
      if (w) {
        await sleep(400);
        await bot.clickWindow(w.slots.findIndex((s, i) => i >= w.inventoryStart && s && s.name === 'lapis_lazuli'), 0, 1);
        await sleep(400); bot.closeWindow(w); await sleep(400);
      }
      g = await dieAway(bot, 'Tester');
      check('backpack contents go into the grave', !!g && g.items >= 9, g ? `(${g.items} items)` : '');
    }

    // 9. leftovers stay in the grave when the inventory is full
    cmd('clear Tester'); cmd('kill @e[type=item]'); cmd('give Tester redstone 10'); await sleep(500);
    g = await dieAway(bot, 'Tester');
    cmd('give Tester stone 2304'); await sleep(800);
    block = await goTo(bot, 'Tester', g);
    await bot.activateBlock(block).catch(() => {}); await sleep(1200);
    let left = await graveOf('Tester');
    check('leftovers stay in the grave', !!left && left.items === 10, left ? `(${left.items} left)` : '(grave gone)');
    cmd('clear Tester minecraft:stone'); await sleep(500);
    block = await goTo(bot, 'Tester', g);
    await bot.activateBlock(block).catch(() => {}); await sleep(1200);
    left = await graveOf('Tester');
    const red = await itemsHeld('Tester', 'redstone');
    check('they can be collected later', (left === null || left.x !== g.x || left.y !== g.y || left.z !== g.z) && red === 10,
      `(redstone ${red}, newest grave ${left ? left.x + ' ' + left.z : 'none'})`);

    // 10. /graves tp: admins may, players may not while it is disabled
    cmd('clear Tester'); cmd('give Tester redstone 1'); await sleep(300);
    g = await dieAway(bot, 'Tester');
    cmd(`tp Tester ${g.x + 40} ${g.y + 5} ${g.z}`); await sleep(1000);
    bot.chat('/graves tp'); await sleep(1500);
    let p = bot.entity.position;
    check('admins can teleport to a grave', Math.abs(p.x - (g.x + 0.5)) < 2 && Math.abs(p.z - (g.z + 0.5)) < 2,
      `(at ${Math.floor(p.x)} ${Math.floor(p.z)})`);
    cmd(`tp Other ${g.x + 40} ${g.y + 5} ${g.z}`); await sleep(1000);
    const told = []; other2.on('messagestr', (m) => told.push(m));
    other2.chat('/graves tp'); await sleep(1000); other2.chat('/graves tp Tester'); await sleep(1500);
    p = other2.entity.position;
    check('players cannot teleport while it is disabled', Math.abs(p.x - (g.x + 40.5)) < 2 && Math.abs(p.z - (g.z + 0.5)) < 2,
      `(at ${p.x.toFixed(1)} ${p.y.toFixed(1)} ${p.z.toFixed(1)}, grave at ${g.x} ${g.y} ${g.z}, told: ${told.join(' | ')})`);

    // 11. no graves in disabled worlds
    const cf = path.join(dir, 'plugins/BoundGrave/config.yml');
    fs.writeFileSync(cf, fs.readFileSync(cf, 'utf8').replace('disabled-worlds: []', 'disabled-worlds: [world]'));
    cmd('graves reload'); await sleep(500);
    cmd('clear Tester'); cmd('kill @e[type=item]'); cmd('give Tester coal 4'); await sleep(500);
    const before = (await ask('graves list Tester', /Graves (\d+)/)) || [0, 0];
    await dieAway(bot, 'Tester');
    const afterCount = (await ask('graves list Tester', /Graves (\d+)/)) || [0, 0];
    check('no grave in a disabled world', +afterCount[1] === +before[1] && await passed(dropped('coal')),
      `(graves ${before[1]} -> ${afterCount[1]})`);

    fs.writeFileSync(cf, fs.readFileSync(cf, 'utf8').replace('disabled-worlds: [world]', 'disabled-worlds: []'));
    cmd('graves reload'); await sleep(500);

    // 12. sneaking + right click only shows what is inside
    cmd('clear Tester'); cmd('kill @e[type=item]'); cmd('give Tester quartz 6'); await sleep(500);
    g = await dieAway(bot, 'Tester');
    block = await goTo(bot, 'Tester', g);
    sneak(bot, true); await sleep(500);
    const shown = new Promise((res) => bot.once('windowOpen', res));
    await bot.activateBlock(block).catch(() => {});
    const pw = await Promise.race([shown, sleep(4000).then(() => null)]);
    let previewOk = false;
    if (pw) {
      await sleep(400);
      const slot = pw.slots.findIndex((x, i) => i < pw.inventoryStart && x && x.name === 'quartz');
      if (slot >= 0) { await bot.clickWindow(slot, 0, 1); await sleep(500); }
      previewOk = slot >= 0;
      bot.closeWindow(pw); await sleep(400);
    }
    sneak(bot, false); await sleep(300);
    const still = await graveOf('Tester');
    const heldQuartz = await itemsHeld('Tester', 'quartz');
    check('sneak + right click shows the contents only', previewOk && !!still && still.items === 6 && heldQuartz === 0,
      `(grave ${g ? g.items : 'none'} -> ${still ? still.items : 'none'}, block ${block && block.name}, menu ${pw ? 'opened' : 'missing'}, ${heldQuartz} held)`);
    await bot.activateBlock(block).catch(() => {}); await sleep(1000);

    // 13. ignored items drop as usual; 14. the death log can be given back by an admin
    fs.writeFileSync(cf, fs.readFileSync(cf, 'utf8').replace('ignored-items: []', 'ignored-items: [SLIME_BALL]'));
    cmd('graves reload'); await sleep(500);
    cmd('clear Tester'); cmd('kill @e[type=item]'); cmd('give Tester slime_ball 2'); cmd('give Tester flint 3'); await sleep(500);
    g = await dieAway(bot, 'Tester');
    check('ignored items drop as usual', !!g && g.items === 3 && await passed(dropped('slime_ball')), g ? `(${g.items} in the grave)` : '');
    const logged = await ask('graves deaths Tester', /Deaths of Tester (\d+)/);
    check('deaths are logged', !!logged && +logged[1] >= 1, logged ? `(${logged[1]} logged)` : '');
    cmd('clear Tester'); await sleep(300);
    await ask(`graves restore Tester ${logged ? logged[1] : 1}`, /Gave/);
    check('an admin can give a death back', (await itemsHeld('Tester', 'flint')) === 3 && (await itemsHeld('Tester', 'slime_ball')) === 2);

    // 15. another block instead of the head
    fs.writeFileSync(cf, fs.readFileSync(cf, 'utf8').replace('block: PLAYER_HEAD', 'block: MOSSY_COBBLESTONE'));
    cmd('graves reload'); await sleep(500);
    cmd('clear Tester'); cmd('give Tester flint 1'); await sleep(300);
    g = await dieAway(bot, 'Tester');
    check('the grave block can be changed', !!g && await passed(`execute if block ${g.x} ${g.y} ${g.z} minecraft:mossy_cobblestone`));

    // 16. /graves tp for players: called off by moving, levels, the time between two
    const moss = 'MOSSY_COBBLESTONE';
    const heard = async (re, what, wait = 1500) => { told.length = 0; await what(); await sleep(wait); return told.find((l) => re.test(l)); };
    const near = (g2) => { const at = other2.entity.position; return Math.abs(at.x - (g2.x + 0.5)) < 2.5 && Math.abs(at.z - (g2.z + 0.5)) < 2.5; };
    const away = async (g2) => { cmd(`tp Other ${g2.x + 30} ${g2.y} ${g2.z}`); await sleep(1000); };
    const levels = async () => { const l = await ask('xp query Other levels', /Other has (\d+) experience levels/); return l ? +l[1] : -1; };
    fs.writeFileSync(cf, fs.readFileSync(cf, 'utf8').replace(/(teleport:\n  enabled: )false/, '$1true').replace(`block: ${moss}`, 'block: PLAYER_HEAD'));
    setConfig({ 'cost-levels': '2', wait: '3s', cooldown: '10m' });
    cmd('graves reload'); await sleep(500);
    cmd('clear Other'); cmd('give Other flint 3'); await sleep(300);
    g = await dieAway(other2, 'Other');
    cmd('xp set Other 5 levels'); await away(g);
    let line = await heard(/You moved/, async () => { other2.chat('/graves tp'); await sleep(1000); cmd(`tp Other ${g.x + 26} ${g.y} ${g.z}`); }, 4000);
    check('moving calls the teleport off', !!line && !near(g) && (await levels()) === 5, `(told: ${told.join(' | ')})`);
    line = await heard(/Teleported/, async () => other2.chat('/graves tp'), 4500);
    check('players teleport after the wait and pay', !!line && near(g) && (await levels()) === 3, `(told: ${told.join(' | ')}, levels ${await levels()})`);
    await away(g);
    line = await heard(/You can teleport again in 9:/, async () => other2.chat('/graves tp'));
    check('the next teleport has to wait', !!line && !near(g), `(told: ${told.join(' | ')})`);

    setConfig({ cooldown: '0s', wait: '0s' }); cmd('graves reload'); await sleep(500);
    line = await heard(/Teleported/, async () => other2.chat('/graves tp'));
    check('a shorter cooldown counts at once', !!line && near(g), `(told: ${told.join(' | ')})`);

    // 17. money
    setConfig({ 'cost-levels': '0', wait: '0s', cooldown: '0s', 'cost-money': '40' });
    cmd('graves reload'); await sleep(500);
    other2.quit(); await sleep(1500); // forgets nothing: the time to wait goes on
    const other3 = await join('Third'); other3.on('messagestr', (m) => told.push(m));
    cmd('clear Third'); cmd('give Third flint 2'); await sleep(300);
    g = await dieAway(other3, 'Third');
    const near3 = () => { const at = other3.entity.position; return Math.abs(at.x - (g.x + 0.5)) < 2.5 && Math.abs(at.z - (g.z + 0.5)) < 2.5; };
    const away3 = async () => { cmd(`tp Third ${g.x + 30} ${g.y} ${g.z}`); await sleep(1000); };
    await away3();
    if (withMoney === 'money') {
      cmd('ballast set Third 30'); await sleep(500);
      line = await heard(/costs .*40.*You have .*30/, async () => other3.chat('/graves tp'));
      check('too little money', !!line && !near3(), `(told: ${told.join(' | ')})`);
      cmd('ballast set Third 100'); await sleep(500);
      line = await heard(/You paid .*40/, async () => other3.chat('/graves tp'));
      const balance = await heard(/60/, async () => other3.chat('/bal'));
      check('money is taken once', !!line && near3() && !!balance, `(told: ${line}, ${told.join(' | ')})`);
    } else {
      line = await heard(/There is no way to pay/, async () => other3.chat('/graves tp'));
      check('no free teleport without an economy plugin', !!line && !near3(), `(told: ${told.join(' | ')})`);
    }

    // 18. a tier: the test server gives everyone boundgrave.tier.vip, which means nothing until the config has it
    fs.writeFileSync(cf, fs.readFileSync(cf, 'utf8').replace(/^tiers: \{\}/m, 'tiers:\n  vip:\n    expire-after: 3h\n    teleport:\n      cost-money: 0'));
    cmd('graves reload'); await sleep(500);
    cmd('clear Third'); cmd('give Third flint 2'); await sleep(300);
    g = await dieAway(other3, 'Third');
    const lasts = await ask('graves list Third', /(2:59:\d\d)/);
    check('graves of a tier last longer', !!lasts, lasts ? `(${lasts[1]})` : '');
    await away3();
    line = await heard(/Teleported/, async () => other3.chat('/graves tp 2'));
    check('a tier can teleport for free', !!line && near3(), `(told: ${told.join(' | ')})`);

    // The menu: two graves in the middle, with their numbers, the newest second
    const menu = async () => {
      const opened = new Promise((res) => other3.once('windowOpen', res));
      other3.chat('/graves');
      const w = await Promise.race([opened, sleep(4000).then(() => null)]);
      await sleep(500);
      return w;
    };
    await away3(); cmd('clear Third'); await sleep(300);
    let gw = await menu();
    const slots = gw ? gw.slots.slice(0, 27).map((s, i) => (s ? i : -1)).filter((i) => i >= 0) : [];
    check('the menu shows the graves', slots.join() === '12,13' && gw.slots[13].name === 'grass_block', `(slots ${slots.join()})`);
    line = await heard(/Teleported/, async () => { await other3.clickWindow(13, 0, 0).catch(() => {}); });
    check('a click in the menu teleports', !!line && near3() && !other3.currentWindow, `(told: ${told.join(' | ')})`);
    gw = await menu();
    if (gw) await other3.clickWindow(12, 1, 0).catch(() => {});
    await sleep(800);
    check('a right click gives a compass and nothing else', (await itemsHeld('Third', 'compass')) === 1 && (await itemsHeld('Third', 'grass_block')) === 0);
    gw = await menu();
    if (gw) await other3.clickWindow(13, 0, 1).catch(() => {}); // shift click must not take it either
    await sleep(800);
    check('nothing can be taken out of the menu', (await itemsHeld('Third', 'grass_block')) === 0);
    line = await heard(/2 item/, async () => other3.chat('/graves list'));
    check('/graves list is the list in the chat', !!line, `(told: ${told.join(' | ')})`);

    // On FeatherMap, only when it is switched on
    if (withMap === 'map') {
      const markers = async (until = /./) => {
        let s = '';
        for (let t = 0; t < 25 && !until.test(s); t++) { await sleep(1000); s = await (await fetch('http://127.0.0.1:8190/api/pins')).text(); }
        return s;
      };
      const before = await markers();
      fs.writeFileSync(cf, fs.readFileSync(cf, 'utf8').replace('feathermap: false', 'feathermap: true'));
      cmd('graves reload');
      const on = await markers(/Third/);
      check('graves are on the map only when that is on', !/Third/.test(before) && (on.match(/Grave of Third/g) || []).length === 2 && /2 items/.test(on), on.slice(0, 300));
      fs.writeFileSync(cf, fs.readFileSync(cf, 'utf8').replace('feathermap: true', 'feathermap: false'));
      cmd('graves reload');
      check('and gone when it is off again', !/Third/.test(await markers(/^(?!.*Third)/s)));
    }

    // 19. killed by a player
    const slain = async () => {
      cmd('clear Third'); cmd('kill @e[type=item]'); cmd('give Third amethyst_shard 4'); await away3();
      cmd('damage Third 1000 minecraft:player_attack by Tester'); await sleep(2500);
    };
    const count = async () => { const n = await ask('graves list Third', /Graves (\d+)/); return n ? +n[1] : 0; };
    setConfig({ 'on-death': 'drop' }); cmd('graves reload'); await sleep(500);
    const graves = await count();
    line = await heard(/Tester killed you/, slain, 0);
    check('no grave after PvP when it is off', !!line && (await count()) === graves && await passed(dropped('amethyst_shard')), `(told: ${told.join(' | ')})`);
    setConfig({ 'on-death': 'grave', 'killer-can-open': 'true' }); cmd('graves reload'); cmd('deop Tester'); await sleep(500);
    await slain();
    g = await graveOf('Third');
    cmd('clear Tester');
    block = await goTo(bot, 'Tester', g);
    await bot.activateBlock(block).catch(() => {}); await sleep(1200);
    check('the killer can open the grave', (await itemsHeld('Tester', 'amethyst_shard')) === 4);

    other3.quit(); bot.quit(); await sleep(1000);
    const errors = (log.match(/Exception|SEVERE|\[ERROR\]/g) || []).length;
    check('no errors in the log', errors === 0, `(${errors})`);
  } catch (e) {
    check('test ran to the end', false, e.message);
  } finally {
    if (server && server.exitCode === null) { cmd('stop'); await sleep(8000); server.kill('SIGKILL'); }
    const failed = results.filter((ok) => !ok).length;
    console.log(failed === 0 ? 'ALL PASSED' : `${failed} FAILED`);
    process.exit(failed === 0 ? 0 : 1);
  }
})();
