package example.hello;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.File;

import neel.nex.player.modules.host.ModuleHost;
import neel.nex.player.modules.host.NexModule;

/** Minimal NexPlayer module: one programmatic, palette-aware screen.
 *
 *  Copy this folder, then change:
 *   1. manifest.json  — id, name, version, entry (keep contract: 1)
 *   2. the package + class name (entry must match the class)
 *   3. icon.png / banner.png (signed artwork shown on the Modules page)
 *  Build:  ../../plugin/pack.sh . --out build/hello-1.0.0.nx
 *     or:  gradle packNx
 *
 *  Rules that keep a module working across host updates:
 *   - Talk to the player ONLY through ModuleHost; never import host
 *     app classes (they are not in your .nx and not on your classpath).
 *   - Resolve host.palette(activity) fresh in createScreen so the
 *     screen follows the current host theme (White / Dark / Dimm /
 *     a module theme) instead of freezing yesterday's colours.
 *   - Implement every NexModule method, even as a no-op: the host
 *     calls them all (resume/pause, Back, removal, lock). */
public final class HelloModule implements NexModule {
    private ModuleHost host;
    private int taps;

    @Override public void onLoad(ModuleHost host) { this.host = host; }

    @Override public View createScreen(Activity activity) {
        ModuleHost.Palette p = host.palette(activity);
        int pad = dp(activity, 20);

        LinearLayout col = new LinearLayout(activity);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(pad, pad, pad, pad);
        col.setBackgroundColor(p.background);

        TextView title = text(activity, "Hello, NexPlayer", 26, p.text, true);
        col.addView(title);
        TextView sub = text(activity,
                "The smallest real module: one screen, no permissions, "
                        + "colours borrowed live from the host theme.",
                15, p.secondary, false);
        sub.setPadding(0, dp(activity, 6), 0, dp(activity, 18));
        col.addView(sub);

        // A palette card: surface fill, border stroke, rounded corners.
        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(pad, pad, pad, pad);
        card.setBackground(rounded(p.surface, p.border, dp(activity, 18)));
        TextView cardTitle = text(activity, "It works", 18, p.text, true);
        card.addView(cardTitle);
        final TextView counter = text(activity, counterText(), 15, p.secondary, false);
        counter.setPadding(0, dp(activity, 6), 0, dp(activity, 14));
        card.addView(counter);

        Button tap = new Button(activity);
        tap.setText("Tap me");
        tap.setTextColor(p.onAccent);
        tap.setAllCaps(false);
        tap.setBackground(rounded(p.accent, p.accent, dp(activity, 14)));
        tap.setOnClickListener(v -> {
            taps++;
            counter.setText(counterText());
        });
        card.addView(tap, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(activity, 52)));
        col.addView(card, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView foot = text(activity,
                "Contract v" + ModuleHost.CONTRACT_VERSION
                        + " · entry example.hello.HelloModule",
                12, p.secondary, false);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, dp(activity, 18), 0, 0);
        col.addView(foot);

        ScrollView scroll = new ScrollView(activity);
        scroll.setBackgroundColor(p.background);
        scroll.addView(col);
        return scroll;
    }

    private String counterText() {
        return taps == 0
                ? "This button lives in hello-1.0.0.nx, not in the host APK."
                : "Tapped " + taps + (taps == 1 ? " time." : " times.");
    }

    // --- lifecycle: no-ops are fine, missing methods are not ---
    @Override public void onScreenResume() {}
    @Override public void onScreenPause() {}
    @Override public boolean onBackPressed() { return false; } // host handles Back
    @Override public void onActivityResult(int requestCode, int resultCode, Intent data) {}

    // --- optional slots: null label = no item-menu entry ---
    @Override public String itemMenuLabel() { return null; }
    @Override public void onItemMenu(Activity activity, File root, boolean isDirectory,
                                     String displayName, Runnable onDone) {
        if (onDone != null) onDone.run();
    }

    // --- removal: no user data, so the generic prompt is honest ---
    @Override public String removalPrompt(Activity activity) { return null; }
    @Override public int[] onRemove(Activity activity, ModuleHost.Progress progress,
                                    String[] errorOut) {
        return new int[]{1, 0}; // {ok, failed}; any failure keeps the module
    }

    @Override public void lock() {} // no live session to lock

    // --- tiny programmatic-UI helpers (modules ship no resources) ---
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
}
