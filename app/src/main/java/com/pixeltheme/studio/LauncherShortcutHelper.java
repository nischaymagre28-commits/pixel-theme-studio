package com.pixeltheme.studio;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.provider.Settings;
import android.widget.Toast;

/**
 * Safely opens official Google Pixel 10a / Pixel Launcher 16 customization screens
 * with intelligent fallbacks so nothing crashes across Android 10–16 builds.
 */
public class LauncherShortcutHelper {

    public static String getCurrentLauncherPackage(Context ctx) {
        Intent home = new Intent(Intent.ACTION_MAIN);
        home.addCategory(Intent.CATEGORY_HOME);
        ResolveInfo ri = ctx.getPackageManager().resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY);
        if (ri != null && ri.activityInfo != null) {
            return ri.activityInfo.packageName;
        }
        return "com.google.android.apps.nexuslauncher";
    }

    public static void openWallpaperAndStyle(Context ctx) {
        Intent picker = new Intent();
        picker.setComponent(new ComponentName(
                "com.google.android.apps.wallpaper",
                "com.google.android.apps.wallpaper.picker.CustomizationPickerActivity"));
        if (tryStart(ctx, picker)) return;

        Intent fallbackPkg = ctx.getPackageManager().getLaunchIntentForPackage("com.google.android.apps.wallpaper");
        if (fallbackPkg != null && tryStart(ctx, fallbackPkg)) return;

        Intent chooser = Intent.createChooser(new Intent(Intent.ACTION_SET_WALLPAPER), "Wallpaper & Style");
        if (!tryStart(ctx, chooser)) {
            Toast.makeText(ctx, "Wallpaper & Style settings not found on this device.", Toast.LENGTH_SHORT).show();
        }
    }

    public static void openPixelLauncherSettings(Context ctx) {
        String pkg = getCurrentLauncherPackage(ctx);
        String[] candidates = {
                "com.android.launcher3.settings.SettingsActivity",
                "com.google.android.apps.nexuslauncher.settings.SettingsActivity",
                "com.android.launcher3.SettingsActivity"
        };
        for (String cls : candidates) {
            Intent i = new Intent();
            i.setComponent(new ComponentName(pkg, cls));
            if (tryStart(ctx, i)) return;
        }
        // Fallback: App info page for Pixel Launcher (always exists)
        Intent info = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg));
        if (tryStart(ctx, info)) {
            Toast.makeText(ctx, "Tip: Long-press Home Screen → Home Settings for grid & At a Glance", Toast.LENGTH_LONG).show();
            return;
        }
        openAction(ctx, Settings.ACTION_HOME_SETTINGS, "Default Home Settings");
    }

    public static void openDefaultHome(Context ctx) {
        openAction(ctx, Settings.ACTION_HOME_SETTINGS, "Default Home App");
    }

    public static void openDisplaySettings(Context ctx) {
        openAction(ctx, Settings.ACTION_DISPLAY_SETTINGS, "Display & Touch Settings");
    }

    public static void openDarkThemeSettings(Context ctx) {
        if (!tryStart(ctx, new Intent(Settings.ACTION_NIGHT_DISPLAY_SETTINGS))) {
            openDisplaySettings(ctx);
        }
    }

    public static void openAccessibility(Context ctx) {
        openAction(ctx, Settings.ACTION_ACCESSIBILITY_SETTINGS, "Accessibility / Contrast");
    }

    public static void openSearchSettings(Context ctx) {
        openAction(ctx, Settings.ACTION_SEARCH_SETTINGS, "Search & AI Mode Settings");
    }

    public static void openNotificationSettings(Context ctx) {
        openAction(ctx, "android.settings.NOTIFICATION_SETTINGS", "Notification Dots Settings");
    }

    public static void openDeveloperOptions(Context ctx) {
        if (!tryStart(ctx, new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))) {
            Toast.makeText(ctx, "Enable Developer Options in Settings → About phone → Build number", Toast.LENGTH_LONG).show();
        }
    }

    public static void copyToClipboard(Context ctx, String label, String text) {
        ClipboardManager cm = (ClipboardManager) ctx.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(label, text));
            Toast.makeText(ctx, "Copied: " + label, Toast.LENGTH_SHORT).show();
        }
    }

    private static void openAction(Context ctx, String action, String label) {
        Intent i = new Intent(action);
        if (!tryStart(ctx, i)) {
            Toast.makeText(ctx, "Could not open " + label, Toast.LENGTH_SHORT).show();
        }
    }

    private static boolean tryStart(Context ctx, Intent intent) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(intent);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
