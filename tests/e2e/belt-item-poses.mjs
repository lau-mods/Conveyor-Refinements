import { dirname, join } from 'node:path';

process.env.HARNESS_MCT = join(dirname(process.env.MCT_HOME), 'pilot', 'node_modules', '.bin', 'mct');
const { scenario, command, camera, screenshot } = await import(process.env.HARNESS_E2E_LIB);

await scenario(async ({ clients }) => {
  const client = clients[0];
  command(client, 'kill @e[type=minecraft:item]');
  command(client, 'time set day');
  command(client, 'weather clear');
  command(client, 'tick freeze');
  command(client, 'fill -8 3 -10 6 3 2 minecraft:stone');

  const conveyors = [
    [-6, 'immersiveengineering:conveyor_basic[facing=east]{conveyorBeltSubtypeNBT:{direction:0}}', 4.1875, 0.5],
    [-5, 'immersiveengineering:conveyor_basic[facing=east]{conveyorBeltSubtypeNBT:{direction:0}}', 4.1875, 0.5],
    [-3, 'immersiveengineering:conveyor_basic[facing=east]{conveyorBeltSubtypeNBT:{direction:1}}', 4.625, 0.5],
    [-2, 'immersiveengineering:conveyor_basic[facing=east]{conveyorBeltSubtypeNBT:{direction:1}}', 4.625, 0.5],
    [0, 'immersiveengineering:conveyor_basic[facing=east]{conveyorBeltSubtypeNBT:{direction:2}}', 4.625, 0.5],
    [1, 'immersiveengineering:conveyor_basic[facing=east]{conveyorBeltSubtypeNBT:{direction:2}}', 4.625, 0.5],
    [3, 'immersiveengineering:conveyor_vertical[facing=north]', 4.5, 0.25],
    [4, 'immersiveengineering:conveyor_vertical[facing=north]', 4.5, 0.25],
  ];
  for (const [x, block] of conveyors) {
    command(client, `setblock ${x} 4 0 ${block}`);
  }

  const items = ['minecraft:iron_ingot', 'minecraft:stone'];
  for (let index = 0; index < conveyors.length; index += 1) {
    const [x, , y, z] = conveyors[index];
    const item = items[index % 2];
    command(client, `summon minecraft:item ${x + 0.5} ${y} ${z} {Item:{id:"${item}",count:1},PickupDelay:32767,NoGravity:1b}`);
  }

  await camera(client, { x: -0.5, y: 4.0, z: -9.0, yaw: 0, pitch: 10 });
  screenshot(client, 'AC-F003-001', 'horizontal-sloped-vertical-flat-and-solid');
  command(client, 'tick unfreeze');
});
