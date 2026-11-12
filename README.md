# IE Conveyor Refinements

IE Conveyor Refinements is a NeoForge add-on for Minecraft 1.21.1 and Immersive Engineering 12.4.2-194.

Items riding Immersive Engineering conveyors are not picked up automatically. Normal pickup resumes when they leave the belt.

## Development

The project targets Java 21, NeoForge 21.1.264 and Parchment 2024.11.17. Immersive Engineering is a required compile and local runtime dependency.

```sh
./gradlew runData
./gradlew build
./gradlew runGameTestServer
```

`runData` regenerates the empty GameTest structure. The GameTest run writes its JUnit report to `build/test-results/gameTestServer/TESTS-GameTest.xml`.
