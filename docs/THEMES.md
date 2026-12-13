# Theme modules

A theme module restyles the whole app — palette, wallpaper,
card treatment, and selected icons — through one contract call.
The maker defines the theme; the host applies, stores, and
restores it. Anything left unset keeps the host default. This
page summarises the maker surface; package format, signing and
lifecycle are in [GUIDE.md](GUIDE.md). Declare the `theme`
permission in the manifest.

## Two ways to supply artwork

- **Signed assets** — artwork files inside the module's own
  `.nx` as `assets/<name>` (each ≤ 4 MiB, ≤ 8 MiB total, covered
  by the signature). Read them back with
  `host.moduleAsset(name)`; reference them by name in the spec.
  A named-but-missing asset refuses the whole theme rather than
  applying half of it.
- **User-loaded images** — the user picks images at runtime
  (`host.pickImage(...)`) and the module hands the bytes to
  `host.applyUserTheme(activity, spec, assets)` keyed by the
  `ModuleHost.SLOT_*` constants (`SLOT_WALLPAPER`, `SLOT_ACCENT`,
  `SLOT_HEADER`, `SLOT_REFRESH`, `SLOT_NAV_HOME`,
  `SLOT_NAV_VIDEOS`, `SLOT_NAV_NETWORK`, `SLOT_NAV_MODULES`,
  `SLOT_NAV_SETTINGS`, `SLOT_DRAWER`). The host validates type,
  decodability and size/dimension caps, downscales oversized
  images instead of refusing, and contrast-guards the palette
  before storing anything. Prefer
  `applyUserThemeDetailed(...)`, which returns `null` on success
  or a specific human error naming the failing image or colour.

## Building a spec

```java
ModuleHost.Palette palette = new ModuleHost.Palette(
        background, surface, text, secondary,
        accent, focus, border, accentSoft, onAccent);

ModuleHost.ThemeSpec spec = new ModuleHost.ThemeSpec.Builder(
        "com.example.theme.midnight", "Midnight", palette)
    .wallpaper("wallpaper.jpg")   // signed asset name, or slot marker
    .accent("accent.png")         // optional accent artwork
    .cornerRadiusDp(22)
    .mode(ModuleHost.ThemeSpec.MODE_BLUR)   // or MODE_SOLID
    .blurIntensity(65)            // 0..100, blur mode only
    .blurStyle(ModuleHost.ThemeSpec.BLUR_FROST) // frost|soft|deep
    .headerIcon("header.png")     // optional Home header logo
    .refreshIcon("refresh.png")   // optional icon slots
    .refreshInvert(false)
    .navModulesIcon("modules.png")
    // .navHomeIcon(...) .navVideosIcon(...) .navNetworkIcon(...)
    // .navSettingsIcon(...) — each optional, "" = host icon
    .navColor(0)                  // 0 = palette surface
    .build();

boolean ok = host.applyModuleTheme(activity, spec);
```

The older plain `ThemeSpec` constructor still works (blur mode,
intensity 35, no icon slots), so already-installed theme modules
need no rebuild when the host updates. Contract v1 only grows
additively.

## What the host does with it

- **Colours** — the nine palette roles drive text, cards,
  navigation, controls and the player accent tint. A contrast
  guard raises text roles to at least 4.5:1 (secondary/focus at
  least 3:1) before storing, and guards the nav colour for label
  contrast. A theme can be wild, never unreadable. Pick colours
  that pass on their own; the guard is a floor, not a designer.
- **Wallpaper** replaces the solid page colour on themed
  screens (centre-crop, sampled decode so a huge image cannot
  exhaust memory). The player keeps its black background, with
  an accent tint only.
- **Blur mode** — a blurred copy of the wallpaper sits over the
  sharp one (real `RenderEffect` blur on API 31+, a precomputed
  blurred bitmap below that). Intensity 0 keeps the picture
  sharp with near-opaque cards; 100 is fully frosted with the
  glassiest cards. Cards, rows, panels and the bottom-nav pill
  become frosted translucent surfaces, with alpha raised
  automatically whenever text would drop under the contrast
  floor. Blur styles scale the effect: `frost` standard, `soft`
  gentler, `deep` stronger.
- **Solid mode** — wallpaper stays sharp, cards and navigation
  are opaque palette surface, no blur layer. Intensity and blur
  style are ignored.
- **Icon slots** — `headerIcon` replaces the Home header logo;
  `refreshIcon` replaces the refresh glyph where the host
  controls it (spinning behaviour unchanged, `refreshInvert`
  flips its colours for dark-on-dark cases). Nav slots replace
  bottom-nav tab icons, shown untinted with inactive tabs
  dimmed. Unfilled slots keep the host icons.

## Remove, restore, updates

- `host.clearModuleTheme(activity)` removes this module's theme
  and restores the previous host theme; it is a no-op when a
  different theme is active. `host.activeModuleThemeId(activity)`
  reports the currently applied module theme, or `""`.
- Picking a built-in theme in Settings, or deleting the theme
  module, also restores the previous theme.
- Applied themes survive app updates (state lives in the app's
  private storage, excluded from backup). Updating the theme
  module itself follows the normal module update rules: same id,
  same signing key, restart to load new code.

## The launcher-icon limit

Android launcher icons must be resources inside the APK, so a
`.nx` can never supply its own app-drawer bitmap — that is a
platform limit, not a host choice. User-loaded or signed images
apply in-app (header, refresh, navigation). For the home screen,
a module may offer a pinned shortcut wearing a user-chosen icon;
the drawer icon itself stays the host's. The spec's
`launcherAlias` builder method remains for contract
compatibility and currently resolves to the default icon.
