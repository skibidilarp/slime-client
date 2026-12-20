# Ayri Client

The complete Fabric client source is in `ayri/`. Build it with JDK 25; the
generated JAR targets Java 21:

```sh
cd ayri
./gradlew build
```

The JAR is written to `ayri/build/libs/ayri-client-1.0.0.jar`. The GitHub Actions
workflow builds this project and publishes the JAR as the `ayri-client-jar` artifact.