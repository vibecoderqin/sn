# Source code status

The original SuperNuker source project has now been added to this repository.

The Java sources are under `src/client/java/`. Fabric metadata, mixin configuration, and English/Russian language resources are under `src/main/resources/`. The Gradle project files are `build.gradle`, `settings.gradle`, and `gradle.properties`.

The imported Java files and resource files were checked against the upstream repository tree and their Git blob IDs match exactly. The source project did not contain a Gradle Wrapper. The Gradle build file was corrected to declare Fabric Loader and Fabric API as mod dependencies and to include the Minecraft 26.2-compatible owo-lib dependency.

See [UPSTREAM_SOURCE.md](UPSTREAM_SOURCE.md) for the source origin and commit reference, and the README for build instructions.
