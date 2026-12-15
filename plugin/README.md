# plugin/ — packNx (Gradle) and pack.sh (shell)

Two front doors, one packing route: compile against the contract,
d8-dex only your module classes, sign
`manifest.json + classes.dex + icon.png? + banner.png? + assets/…`
(sorted) with SHA256withRSA, zip as `.nx`.

## Shell (no Gradle, no network)

```sh
plugin/pack.sh <module-dir> [--out file.nx] [--key private.pem]
               [--pub public.der] [--api nexmodule-api.jar]
               [--android-jar path] [--v2]
```

Needs JDK 17+, Android SDK (`ANDROID_HOME`, platform + build-tools
for `android.jar`/`d8`), `openssl`, `zip`. Compile classpath:
`--api`/`$NEXMODULE_API_JAR`, else a built
`nexmodule-api/build/libs/nexmodule-api.jar`, else the kit's
contract sources read-only — a fresh clone packs with no pre-build.
With no `--key`, a dev key is generated once in
`<module-dir>/.dev-key/` (git-ignored; never commit or ship it).

## Gradle

The plugin (`neel.nex.module`, task `packNx`) has no external
dependencies and is consumed as a composite build — see the
templates' `settings.gradle`:

```gradle
// settings.gradle
pluginManagement { includeBuild '../../plugin' }
```

```gradle
// build.gradle
plugins { id 'neel.nex.module' }
nexModule {
    outputFile = layout.buildDirectory.file('my-module-1.0.0.nx')
    // signingKey = file('keys/release-private.pem') // unset = dev key
    // apiJar     = file('../../nexmodule-api/build/libs/nexmodule-api.jar')
    // moduleDir  = layout.projectDirectory          // default
    // packScript = file('../../plugin/pack.sh')     // default (kit layout)
}
```

Then `gradle packNx`. The task delegates to `pack.sh`, so Gradle
and shell outputs are identical in format and signing.
