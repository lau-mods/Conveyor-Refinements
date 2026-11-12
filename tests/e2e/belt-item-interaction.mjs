import { execFileSync } from 'node:child_process';
import { existsSync, readFileSync, writeFileSync } from 'node:fs';
import { dirname, join } from 'node:path';

process.env.HARNESS_MCT = join(dirname(process.env.MCT_HOME), 'pilot', 'node_modules', '.bin', 'mct');
const { scenario, command, camera, screenshot, mct, waitFor } = await import(process.env.HARNESS_E2E_LIB);
const cli = process.env.HARNESS_MCT;
const config = join(process.env.MCT_HOME, 'clients', 'conveyor-a', 'minecraft', 'config', 'ieconveyorrefinements-client.toml');
const originalConfig = existsSync(config) ? readFileSync(config, 'utf8') : null;

function restartClient() {
  execFileSync(cli, ['client', 'stop', 'conveyor-a']);
  execFileSync(cli, ['client', 'launch', 'conveyor-a', '--server', '127.0.0.1:25591', '--account', 'conveyor_a']);
  execFileSync(cli, ['client', 'wait-ready', 'conveyor-a', '--timeout', '120']);
}

async function clickCentre(client) {
  const response = await mct(client, 'screen', 'size');
  const size = response.data ?? response;
  await mct(client, 'input', 'click', String(Math.floor(size.width / 2)),
    String(Math.floor(size.height / 2)), '--button', 'right');
}

async function hasIron(client) {
  return JSON.stringify(await mct(client, 'inventory', 'get')).includes('iron_ingot');
}

try {
  await scenario(async ({ clients }) => {
    const client = clients[0];
    command(client, 'kill @e[type=minecraft:item]');
    command(client, 'time set day');
    command(client, 'weather clear');
    command(client, 'fill -3 3 -6 4 3 2 minecraft:stone');
    command(client, 'setblock 0 4 0 immersiveengineering:conveyor_basic[facing=east]');
    command(client, 'setblock 2 4 0 minecraft:stone');
    command(client, 'tick freeze');
    command(client, 'summon minecraft:item 0.5 4.1875 0.5 {Item:{id:"minecraft:iron_ingot",count:1},PickupDelay:32767,NoGravity:1b,Tags:["belt_visual"]}');
    command(client, 'summon minecraft:item 2.5 5.125 0.5 {Item:{id:"minecraft:iron_ingot",count:1},PickupDelay:32767,NoGravity:1b,Tags:["floor_visual"]}');
    await camera(client, { x: 0.5, y: 4.0, z: -5.0, yaw: 0, pitch: 16 });
    screenshot(client, 'AC-F003-002', 'enabled-belt-versus-floor');
    command(client, 'tick unfreeze');

    command(client, 'kill @e[type=minecraft:item]');
    command(client, 'clear @s');
    command(client, 'gamemode survival @s');
    if (await hasIron(client)) throw new Error('Inventory was not cleared before manual pickup');
    command(client, 'setblock 0 3 0 minecraft:redstone_block');
    command(client, 'setblock 0 4 0 immersiveengineering:conveyor_redstone[facing=east]');
    command(client, 'summon minecraft:item 0.5 4.1875 0.5 {Item:{id:"minecraft:iron_ingot",count:1},PickupDelay:0,NoGravity:1b,Tags:["manual_pickup"]}');
    await camera(client, { x: 0.5, y: 4.0, z: -1.8, yaw: 0, pitch: 33 });
    screenshot(client, 'AC-F002-001', 'visible-grounded-item-before-pickup');
    await clickCentre(client);
    if (!await waitFor(() => hasIron(client), found => found, 5000)) {
      throw new Error('Right-click did not pick up the belt item');
    }
    screenshot(client, 'AC-F002-001', 'target-removed-after-right-click');

    const disabled = (originalConfig ?? 'beltItemVisuals = true\n').replace(/beltItemVisuals\s*=\s*(true|false)/, 'beltItemVisuals = false');
    writeFileSync(config, disabled);
    restartClient();
    command(client, 'kill @e[type=minecraft:item]');
    command(client, 'clear @s');
    command(client, 'gamemode survival @s');
    if (await hasIron(client)) throw new Error('Inventory was not cleared after client restart');
    command(client, 'tick freeze');
    command(client, 'summon minecraft:item 0.5 4.1875 0.5 {Item:{id:"minecraft:iron_ingot",count:1},PickupDelay:32767,NoGravity:1b,Tags:["belt_visual"]}');
    command(client, 'summon minecraft:item 2.5 5.125 0.5 {Item:{id:"minecraft:iron_ingot",count:1},PickupDelay:32767,NoGravity:1b,Tags:["floor_visual"]}');
    await camera(client, { x: 0.5, y: 4.0, z: -5.0, yaw: 0, pitch: 16 });
    screenshot(client, 'AC-F003-002', 'disabled-belt-versus-floor');
    command(client, 'tick unfreeze');

    command(client, 'kill @e[type=minecraft:item]');
    // Keep the contact check on the belt while game ticks continue.
    command(client, 'setblock 0 3 0 minecraft:redstone_block');
    command(client, 'setblock 0 4 0 immersiveengineering:conveyor_redstone[facing=east]');
    command(client, 'summon minecraft:item 0.5 4.1875 0.5 {Item:{id:"minecraft:iron_ingot",count:1},PickupDelay:0,NoGravity:1b,Tags:["manual_pickup"]}');
    await camera(client, { x: 0.5, y: 4.9, z: 0.5, yaw: 0, pitch: 75 });
    if (await hasIron(client)) throw new Error('Belt contact picked up the item automatically');
    await camera(client, { x: 0.5, y: 4.0, z: -1.8, yaw: 0, pitch: 33 });
    await clickCentre(client);
    if (!await waitFor(() => hasIron(client), found => found, 5000)) {
      throw new Error('Right-click did not pick up the belt item with visuals disabled');
    }
  });
} finally {
  if (originalConfig !== null) writeFileSync(config, originalConfig);
  else writeFileSync(config, 'beltItemVisuals = true\n');
}
