# IE Conveyor Refinements

IE Conveyor Refinements is a Forge add-on for Minecraft 1.20.1 and Immersive Engineering 10.2.0-183.

Items riding Immersive Engineering conveyors are not picked up automatically. With an empty main hand, point at one and right-click to use Minecraft's normal pickup behavior. On clients, riding items rest against horizontal, sloped and vertical belt surfaces instead of bobbing and spinning; `beltItemVisuals` can disable that rendering without disabling pickup protection or manual pickup.

## Development

The project targets Java 17, Forge 47.3.0 and Parchment 2023.09.03. Immersive Engineering is a required compile and local runtime dependency.

```sh
./gradlew runData
./gradlew build
./gradlew runGameTestServer
```

`runData` regenerates the empty GameTest structure. The GameTest run writes its JUnit report to `build/test-results/gameTestServer/TESTS-GameTest.xml`.
