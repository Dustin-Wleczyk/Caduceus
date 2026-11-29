# Caduceus for NeoForge 26.3

**Unofficial port for Minecraft 26.3, NeoForge 26.3.0.98 through 26.3.0.102 and Java 25.** All credit for the original project goes to its original owners, authors and credited contributors. [Original project](https://github.com/object-Object/Caduceus) · [Pinned source and original notices](https://github.com/object-Object/Caduceus/tree/8675e9b72ca99a0b5efe4169b1250334f0fc0455)

Please do not open pull requests on this fork. Send proposed changes for the original project to its maintainers under their contribution rules. Report problems specific to the NeoForge 26.3 port in this fork’s issue tracker when enabled. See the original material below for its authors, artist, translation, and contributor credits and relative asset links. Recorded attribution: object-Object (2025)

## Build the port

From the root of a local checkout of the `neoforge-26.3` branch, use JDK 25 and the Gradle wrapper in `port/`. Guide conversion also uses Python 3. The first build needs network access for the wrapper, plugins and ordinary Gradle dependencies.

Set `HEXPORT_MAVEN` to a Maven directory containing the exact paths and SHA-256 values in the [build-input lock](port/dependency-lock.json). Use the pinned Hex Casting JAR and POM and any additional files listed for this project. The historical HexPort-produced artifacts are currently available through the local build-input kit. A fresh checkout needs access to those exact files before it can build.

```sh
cd port
./gradlew "-PhexLocalMaven=${HEXPORT_MAVEN:?Set HEXPORT_MAVEN to the extracted maven directory}" :jar
```

In Windows PowerShell, run `cd port` followed by `.\gradlew.bat "-PhexLocalMaven=$env:HEXPORT_MAVEN" :jar`. The gameplay JAR appears in `port/build/libs/` relative to the repository root. Copy that JAR and its required mods into a fresh NeoForge 26.3.0.98 through 26.3.0.102 profile’s `mods/` directory.

### Required runtime dependencies

- Hex Casting `[1.0.0]`
- Kotlin for Forge `[6.4.0,)`

### Optional runtime integrations

No addon-specific optional loader dependencies are declared.

### Pinned local build and verification inputs

- `at.petrak.hexcasting:hexcasting:1.0.0+26.3.r34.e4eb6b46ee9b` (pinned-base)
- `io.github.classgraph:classgraph:4.8.179` (caduceus-runtime)
- `org.clojure:clojure:1.12.1` (caduceus-runtime)
- `org.clojure:core.specs.alpha:0.4.74` (caduceus-runtime)
- `org.clojure:spec.alpha:0.5.238` (caduceus-runtime)

## Notices

SamsTheNerd is credited for the original icon. The JAR includes the pinned original icon credit and preserves the ClassGraph notice and the three nested Clojure distribution notices. The pinned upstream source remains at the repository root. The NeoForge 26.3 implementation, build, and guide inputs live in `port/`. [Port provenance](port/PORT-SOURCE.json)


## Original upstream documentation

# Caduceus

[![powered by hexdoc](https://img.shields.io/endpoint?url=https://hexxy.media/api/v0/badge/hexdoc?label=1)](https://github.com/hexdoc-dev/hexdoc)

[CurseForge](https://curseforge.com/minecraft/mc-mods/caduceus) | [Modrinth](https://modrinth.com/mod/caduceus)

A Clojure-based Hex Casting addon for advanced meta-evaluation. Created for HexJam 2025.

## Overview

- Adds the following meta-evaluation features:
  - Delimited continuations
  - Continuation marks
  - Jump iota manipulation
  - Improved jump iota display
- All non-mixin code is written in Clojure.
- On Fabric, support is automatically added for third-party continuation frame types by scanning the classpath and generating a mixin at runtime with a dynamic `targets` list.

## Developing

Avoid using `:import` from remapped packages (ie. `net.minecraft`), since Clojure's implementation of `:import` results in loading classes by name at runtime.

Use fully-qualified type hints where necessary to ensure reflection is not used on Minecraft classes.

## Attribution

- Icon: SamsTheNerd ([GitHub](https://github.com/SamsTheNerd), [Modrinth](https://modrinth.com/user/SamsTheNerd))

## Build inputs from public sources

To prepare the locked dependencies from public sources, use the [Hex Casting bootstrap](https://github.com/Dustin-Wleczyk/HexMod/blob/neoforge-26.3/port/README.md#build-from-source) with this port and its producer checkouts. Pass its Maven directory to the documented wrapper command.
