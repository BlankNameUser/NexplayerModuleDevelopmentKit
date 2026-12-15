# NexPlayer ModuleKit

Build a module for NexPlayer: a small, signed `.nx` package that
installs into the player at runtime — no fork, no rebuild of the
app. A module gets its own screen inside NexPlayer, optional
slots in the host UI (file item menu, bottom navigation), and a
narrow, versioned contract (`ModuleHost`, contract v1) for
everything it needs from the player: playback, file/folder/image
pickers, biometric gate, a foreground-service proxy, network
state, the current host palette, and app-wide theming.

Modules are phone-only. The TV variant does not load `.nx`
packages.

The boundary is deliberate and narrow. A module is managed
code in a single dex — no native `.so`, no Android components
or permissions of its own, nothing exported — and the contract
reaches the player only through the slots above: it offers no
SMB credentials, vault keys, playback-engine access or other
host internals, and no app-drawer/launcher bitmap (a platform
limit; user images apply in-app). That boundary is a contract,
not a sandbox: module code runs inside the NexPlayer process
with the app's permissions and files, so a module that breaks
the rules (reflection, for example) is not technically stopped.
What protects users is the signature, author pinning and, for
every non-official author, the warning screen before install —
installing a community module means trusting its author. Manifest `permissions` are a
disclosure list shown before install, not a grant. Packages
are capped (64 MiB total; artwork and asset caps in the guide),
`contract` must equal `1` exactly or the package is refused,
and contract v1 grows additively so installed modules survive
host updates. Signing pins the author key to the module id on
first install; non-official authors get a community warning
screen. The full can/cannot list is in
[docs/LIMITS.md](docs/LIMITS.md).

## Quickstart

Prerequisites: JDK 17+, Android SDK (platform + build-tools),
`openssl`, `zip`.

```sh
# 1. Clone the kit and copy the template module
git clone https://github.com/BlankNameUser/NexplayerModuleDevelopmentKit NexPlayer-ModuleKit
cd NexPlayer-ModuleKit
cp -r templates/hello-module my-module
cd my-module

# 2. Edit the template
#    - manifest.json               id, name, version, author, entry
#                                  class, description, accent,
#                                  permissions
#    - src/main/java/**/*.java     your NexModule implementation
#    - icon.png / banner.png       optional card artwork (module
#                                  root or assets/)
#    - assets/<name>               optional signed asset files
```

Your entry class implements
`neel.nex.player.modules.host.NexModule` and talks to the player
only through `neel.nex.player.modules.host.ModuleHost`. Those two
contract types are provided by the host at runtime — compile
against them, never bundle them into your dex. See
[docs/GUIDE.md](docs/GUIDE.md) for the full contract.

```sh
# 3. Pack and sign the .nx (shell route, no Gradle/network needed)
../plugin/pack.sh . --out build/my-module-1.0.0.nx
#    Gradle route, same output:  gradle packNx
#    With no key given, a dev signing key is generated once in
#    .dev-key/ — never ship or commit it. For releases pass your
#    own key (--key private.pem, or signingKey in build.gradle)
#    and keep it private and backed up: the first install pins
#    your author fingerprint to the module id, so every update
#    must be signed with the same key.
```

## Install on a device

Two ways, both verified the same way (signature, contract
version, size limits, author pinning):

1. **From inside NexPlayer** — open the Modules section, tap
   **+**, and pick the `.nx` file.
2. **Open-with** — open the `.nx` file from a file manager and
   choose NexPlayer. (If the Modules section is turned off in
   Settings, nothing is installed and the app says so.)

A module signed with a non-official key shows a community
warning screen first: author, declared permissions, and the
author key fingerprint. Confirming installs it into the app's
private storage and loads it immediately. Replacing an
already-loaded module with a newer build takes effect after an
app restart.

## Repository layout

- `nexmodule-api/` — contract v1 sources (`ModuleHost`,
  `NexModule`, package `neel.nex.player.modules.host`).
  `./nexmodule-api/build.sh` builds
  `nexmodule-api/build/libs/nexmodule-api.jar` (compile-only).
- `nxpack` — stdlib-only Python verifier/packer:
  `./nxpack validate <module.nx|dir>`,
  `./nxpack inspect <module.nx>`,
  `./nxpack keygen`, `./nxpack sign <package-dir> --key <pem>`.
- `plugin/` — Gradle plugin (`packNx`) + `plugin/pack.sh` shell
  packer (see [plugin/README.md](plugin/README.md)).
- `templates/hello-module/`, `templates/theme-module/` —
  copy-and-edit starter modules.
- `examples/` — prebuilt **dev-signed** example `.nx` packages
  (not official releases; see [examples/README.md](examples/README.md)).
- `docs/` — `GUIDE.md`, `LIMITS.md` and `THEMES.md` (below).
- `tests/` — `python3 -m unittest discover -s tests -v`.

Signing keys and build output are git-ignored (`.gitignore`);
no private key belongs in this tree.

## Documentation

- [docs/GUIDE.md](docs/GUIDE.md) — the full author guide:
  [step-by-step build](docs/GUIDE.md#build-a-module-step-by-step)
  (prerequisites, template, manifest, artwork, packing,
  `nxpack` verification, install, test checklist), package
  format, manifest contract, every host slot,
  [permissions disclosure](docs/GUIDE.md#permissions-disclosure-not-android-permissions),
  signing/key backup and author pinning, publishing and file
  naming, update/delete lifecycle, and
  [troubleshooting](docs/GUIDE.md#troubleshooting).
- [docs/LIMITS.md](docs/LIMITS.md) — what the kit can and
  cannot build: available slots, hard limits (no native code,
  no exported components, no drawer bitmap, no host internals),
  trust and isolation, contract/host-update compatibility, size
  caps, and foreground-service limits.
- [docs/THEMES.md](docs/THEMES.md) — making a theme module:
  palette, wallpaper, blur/solid modes, icon slots, and the
  launcher-icon limit.

## Licence

MIT — see [LICENSE](LICENSE).
