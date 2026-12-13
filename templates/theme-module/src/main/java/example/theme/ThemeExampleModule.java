package example.theme;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;

import neel.nex.player.modules.host.ModuleHost;
import neel.nex.player.modules.host.NexModule;

/** Theme-module template: a fixed, author-signed theme.
 *
 *  Everything the theme defines lives inside this .nx: the palette
 *  below, plus signed assets/ artwork (wallpaper.png, accent.png,
 *  nav-*.png, header.png). The host only applies what the spec
 *  names — leave a slot "" and the host keeps its own icon.
 *  Removing the module (or tapping Clear) restores the previous
 *  host theme.
 *
 *  Two theme routes exist in contract v1:
 *   - applyModuleTheme (this template): artwork is signed assets
 *     inside the .nx; spec fields hold asset file names.
 *   - applyUserTheme / applyUserThemeDetailed: artwork bytes the
 *     USER picked at runtime (host.pickImage), keyed by the
 *     ModuleHost.SLOT_* constants — that is how a theme BUILDER
 *     module works. Spec asset fields then only mark slot presence.
 *
 *  Build:  ../../plugin/pack.sh . --out build/theme-example-1.0.0.nx
 *     or:  gradle packNx
 *  Asset names must match [a-z0-9][a-z0-9._-]{0,63} and each asset
 *  must be <= 4 MB (8 MB total); they are signed in sorted order. */
public final class ThemeExampleModule implements NexModule {
    static final String THEME_ID = "example.theme.midnight-teal";

    private ModuleHost host;
    private TextView status;

    @Override public void onLoad(ModuleHost host) { this.host = host; }

    /** The whole theme definition. Change colours/assets here. */
    static ModuleHost.ThemeSpec spec() {
        ModuleHost.Palette palette = new ModuleHost.Palette(
                0xFF0E1B1E,  // background
                0xFF173036,  // surface (cards / nav)
                0xFFF2F7F5,  // text
                0xFF9FB8B2,  // secondary text
                0xFF2EC4A6,  // accent
                0xFF2EC4A6,  // focus
                0xFF2A4A50,  // border
                0xFF1D4A42,  // accentSoft
                0xFF06231C); // onAccent
        return new ModuleHost.ThemeSpec.Builder(THEME_ID, "Midnight Teal", palette)
                .wallpaper("wallpaper.png")   // assets/wallpaper.png
                .accent("accent.png")         // optional accent artwork
                .mode(ModuleHost.ThemeSpec.MODE_BLUR)      // or MODE_SOLID
                .blurIntensity(55)            // 0 sharp .. 100 glassiest
                .blurStyle(ModuleHost.ThemeSpec.BLUR_FROST) // FROST/SOFT/DEEP
                .cornerRadiusDp(20)
                .navColor(0xFF12282D)         // 0 = palette surface
                // Icon slots: "" (the default) keeps the host icon.
                // These placeholder glyphs show the wiring; replace
                // the PNGs in assets/ with your own, or delete the
                // lines (and files) to keep host icons.
                .headerIcon("header.png")
                .refreshIcon("refresh.png")
                .refreshInvert(false)
                .navHomeIcon("nav-home.png")
                .navVideosIcon("nav-videos.png")
                .navNetworkIcon("nav-network.png")
                .navModulesIcon("nav-modules.png")
                .navSettingsIcon("nav-settings.png")
                .build();
    }

    @Override public View createScreen(Activity activity) {
        ModuleHost.Palette p = host.palette(activity);
        int pad = dp(activity, 20);
        LinearLayout col = new LinearLayout(activity);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(pad, pad, pad, pad);
        col.setBackgroundColor(p.background);

        col.addView(text(activity, "Midnight Teal", 26, p.text, true));
        TextView sub = text(activity,
                "A signed theme: wallpaper, palette, glass blur and icon "
                        + "slots, all defined inside this .nx.",
                15, p.secondary, false);
        sub.setPadding(0, dp(activity, 6), 0, dp(activity, 18));
        col.addView(sub);

        // Swatch row previewing the theme palette (not the host's).
        ModuleHost.Palette tp = spec().palette;
        LinearLayout swatches = new LinearLayout(activity);
        swatches.setOrientation(LinearLayout.HORIZONTAL);
        int[] colors = {tp.background, tp.surface, tp.accent, tp.accentSoft, tp.text};
        for (int c : colors) {
            View sw = new View(activity);
            sw.setBackground(rounded(c, tp.border, dp(activity, 10)));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    0, dp(activity, 44), 1f);
            lp.setMargins(0, 0, dp(activity, 8), 0);
            swatches.addView(sw, lp);
        }
        col.addView(swatches);

        status = text(activity, "", 14, p.secondary, false);
        status.setPadding(0, dp(activity, 16), 0, dp(activity, 14));
        col.addView(status);
        refreshStatus(activity);

        Button apply = button(activity, "Apply theme", p.accent, p.onAccent);
        apply.setOnClickListener(v -> {
            boolean ok = host.applyModuleTheme(activity, spec());
            status.setText(ok ? "Applied. Reopen screens to see it everywhere."
                    : "Host refused the theme — check asset names/sizes.");
            if (ok) refreshStatus(activity);
        });
        col.addView(apply, matchWrap(activity));

        Button clear = button(activity, "Clear theme", p.surface, p.text);
        clear.setOnClickListener(v -> {
            host.clearModuleTheme(activity);
            refreshStatus(activity);
        });
        LinearLayout.LayoutParams clearLp = matchWrap(activity);
        clearLp.topMargin = dp(activity, 10);
        col.addView(clear, clearLp);

        ScrollView scroll = new ScrollView(activity);
        scroll.setBackgroundColor(p.background);
        scroll.addView(col);
        return scroll;
    }

    private void refreshStatus(Activity activity) {
        if (status == null || host == null) return;
        boolean active = THEME_ID.equals(host.activeModuleThemeId(activity));
        status.setText(active ? "This theme is currently applied."
                : "Not applied yet — your current host theme is untouched.");
    }

    @Override public void onScreenResume() {}
    @Override public void onScreenPause() {}
    @Override public boolean onBackPressed() { return false; }
    @Override public void onActivityResult(int requestCode, int resultCode, Intent data) {}
    @Override public String itemMenuLabel() { return null; }
    @Override public void onItemMenu(Activity activity, File root, boolean isDirectory,
                                     String displayName, Runnable onDone) {
        if (onDone != null) onDone.run();
    }

    @Override public String removalPrompt(Activity activity) {
        if (host != null && THEME_ID.equals(host.activeModuleThemeId(activity)))
            return "Midnight Teal is applied. Deleting this module "
                    + "restores your previous theme.";
        return null;
    }

    @Override public int[] onRemove(Activity activity, ModuleHost.Progress progress,
                                    String[] errorOut) {
        try {
            if (host != null) host.clearModuleTheme(activity);
        } catch (Throwable ignored) {
            // Host delete path also restores the previous theme.
        }
        return new int[]{1, 0};
    }

    @Override public void lock() {}

    private static Button button(Activity a, String label, int fill, int fg) {
        Button b = new Button(a);
        b.setText(label);
        b.setTextColor(fg);
        b.setAllCaps(false);
        b.setBackground(rounded(fill, fill, dp(a, 14)));
        return b;
    }

    private static LinearLayout.LayoutParams matchWrap(Activity a) {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(a, 52));
    }

    private static TextView text(Activity a, String s, int sp, int color, boolean bold) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private static GradientDrawable rounded(int fill, int stroke, int radiusPx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(radiusPx);
        d.setStroke(Math.max(1, radiusPx / 12), stroke);
        return d;
    }

    private static int dp(Activity a, int dp) {
        return Math.round(dp * a.getResources().getDisplayMetrics().density);
    }

    // Referenced so makers see the solid-mode alternative compiles too:
    // new ThemeSpec.Builder(id, name, palette)
    //         .mode(ThemeSpec.MODE_SOLID)   // opaque palette cards,
    //         .wallpaper("")                // wallpaper ignored
    //         .build();
    @SuppressWarnings("unused")
    private static int unusedColorAnchor() { return Color.TRANSPARENT; }
}
