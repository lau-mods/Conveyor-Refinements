import { dirname, join } from 'node:path';

process.env.HARNESS_MCT = join(dirname(process.env.MCT_HOME), 'pilot', 'node_modules', '.bin', 'mct');
const { scenario, command, camera, screenshot, mct } = await import(process.env.HARNESS_E2E_LIB);

await scenario(async ({ clients }) => {
  const client = clients[0];
  try {
    command(client, 'kill @e[type=minecraft:item]');
    command(client, 'clear @s');
    command(client, 'time set day');
    command(client, 'weather clear');
    command(client, 'tick freeze');
    command(client, 'setblock 1 11 -7 minecraft:barrier');
    for (let lane = 0; lane < 4; lane++) {
      const up = lane < 2;
      const z = lane * 2;
      command(client, `setblock -1 ${up ? 4 : 8} ${z} immersiveengineering:conveyor_basic[facing=east]`);
      for (let x = 0; x < 4; x++) {
        command(client, `setblock ${x} ${up ? 4 + x : 7 - x} ${z} immersiveengineering:conveyor_basic[facing=east]{conveyorBeltSubtypeNBT:{direction:${up ? 1 : 2}}}`);
      }
      command(client, `setblock 4 ${up ? 8 : 4} ${z} immersiveengineering:conveyor_basic[facing=east]`);
      const item = lane % 2 === 0 ? 'minecraft:iron_ingot' : 'minecraft:stone';
      // Keep vanilla gravity and velocity: the test must exercise IE's actual trajectory.
      command(client, `summon minecraft:item -0.5 ${up ? 4.1875 : 8.1875} ${z + 0.5} {Item:{id:"${item}",count:1},PickupDelay:32767}`);
    }
    await camera(client, { x: 1.5, y: 12, z: -6.5, yaw: 0, pitch: 36.5 });
    const initial = mct(client, 'entity', 'list', '--radius', '30').entities.filter(e => e.type === 'minecraft:item');
    if (initial.length !== 4) throw new Error(`Expected four moving items, found ${initial.length}`);
    const reachedEnd = new Set();
    command(client, 'tick rate 10');
    command(client, 'tick unfreeze');
    for (let frame = 0; frame < 12; frame++) {
      await new Promise(resolve => setTimeout(resolve, 500));
      screenshot(client, 'AC-F003-001', `moving-slopes-${String(frame).padStart(2, '0')}`);
      for (const entity of mct(client, 'entity', 'list', '--radius', '30').entities) {
        if (initial.some(item => item.id === entity.id) && entity.pos.x > 5.2) reachedEnd.add(entity.id);
      }
    }
    if (reachedEnd.size !== 4) throw new Error(`Only ${reachedEnd.size}/4 items traversed the slopes and left the end`);
  } finally {
    command(client, 'tick unfreeze');
    command(client, 'tick rate 20');
  }
});
