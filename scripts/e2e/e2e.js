// End-to-end test: starts a real Paper server and lets mineflayer bots die and use graves.
// Run it through scripts/e2e-test.sh, which prepares the server.
// usage: node e2e.js <serverDir> <java> <botVersion> [withBoundPack]
const { spawn } = require('child_process');
const fs = require('fs');
const path = require('path');
const mineflayer = require('mineflayer');
const { Vec3 } = require('vec3');
const [dir, java, version, withPack] = process.argv.slice(2);
const PORT = 25640;
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
let server, log = '';
const results = [];
const check = (name, ok, detail = '') => { results.push(ok); console.log(`${ok ? 'PASS' : 'FAIL'} ${name} ${detail}`); };

async function startServer() {
  log = '';
  server = spawn(java, ['-Xms1G', '-Xmx1G', '-Duser.language=en', '-jar', 'paper.jar', 'nogui'], { cwd: dir });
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
const plain = () => log.replace(/\x1b\[[0-9;]*m/g, '');
async function ask(c, re, wait = 1000) { log = ''; cmd(c); await sleep(wait); return re.exec(plain()); }
const passed = async (c) => !!(await ask(c, /Test passed/));

async function join(name) {
  const bot = mineflayer.createBot({ host: '127.0.0.1', port: PORT, username: name, version, auth: 'offline' });
  await new Promise((res, rej) => { bot.once('spawn', res); bot.once('kicked', (r) => rej(new Error('kicked ' + r))); bot.once('error', rej); });
  bot.on('death', () => setTimeout(() => { try { bot.respawn(); } catch (e) { /* already respawned */ } }, 500));
  await sleep(1500);
  return bot;
}
async function graveOf(name) {
  const m = await ask(`graves list ${name}`, /(\S+) (-?\d+) (-?\d+) (-?\d+) (\d+) item/);
  return m ? { x: +m[2], y: +m[3], z: +m[4], items: +m[5] } : null;
}
async function itemsHeld(name, item) {
  const m = await ask(`clear ${name} minecraft:${item} 0`, /Found (\d+) matching/);
  return m ? +m[1] : 0;
}
async function dieAway(bot, name) {
  const p = bot.entity.position;
  cmd(`tp ${name} ${Math.floor(p.x) + 6} ${Math.floor(p.y)} ${Math.floor(p.z) + 6}`); await sleep(1000);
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
    await startServer();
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
    check('nothing dropped on the ground', !(await passed('execute if entity @e[type=item]')));
    check('a hologram shows above it', await passed('execute if entity @e[type=text_display]'));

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
    const onGround = await passed('execute if entity @e[type=item]');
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
    await goTo(bot, 'Tester', g);
    await sleep(1000);
    check('graves survive a restart', !!after && after.items === 7 && await passed(`execute if block ${g.x} ${g.y} ${g.z} minecraft:player_head`),
      after ? `(${after.items} items)` : '');
    check('the hologram comes back', await passed('execute if entity @e[type=text_display]'));

    // 6. others may open it after public-after; 7. expired graves drop their items
    setConfig({ 'public-after': '5s' });
    cmd('graves reload'); await sleep(500);
    const other2 = await join('Other');
    block = await goTo(other2, 'Other', after);
    await other2.activateBlock(block).catch(() => {}); await sleep(1200);
    check('anyone can open it after public-after', (await itemsHeld('Other', 'gold_ingot')) === 7);
    setConfig({ 'expire-after': '12s' });
    cmd('graves reload'); await sleep(500);
    cmd('clear Tester'); cmd('kill @e[type=item]'); cmd('give Tester emerald 3'); await sleep(500);
    g = await dieAway(bot, 'Tester');
    await sleep(14000);
    check('expired graves drop their items', (await graveOf('Tester')) === null && await passed('execute if entity @e[type=item]'));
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

    other2.quit(); bot.quit(); await sleep(1000);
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
