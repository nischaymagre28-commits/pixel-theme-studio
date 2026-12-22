package com.pixeltheme.studio;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class ThemeStorePrefs {
    private static final String PREF_NAME = "pixeltheme_studio_prefs";
    private static final String KEY_ACTIVE_THEME = "active_theme";
    private static final String KEY_CUSTOM_THEMES = "custom_themes";

    public static final String KEY_GRID = "launcher_grid";
    public static final String KEY_THEMED_ICONS = "launcher_themed_icons";
    public static final String KEY_GLANCE = "launcher_show_glance";
    public static final String KEY_WEATHER = "launcher_show_weather";
    public static final String KEY_BATTERY = "launcher_show_battery";
    public static final String KEY_SEARCH_BAR = "launcher_show_search";
    public static final String KEY_AI_MODE = "launcher_show_ai_mode";
    public static final String KEY_LABELS = "launcher_show_labels";
    public static final String KEY_DOTS = "launcher_show_dots";
    public static final String KEY_DOCK_PILL = "launcher_dock_pill";
    public static final String KEY_WIDGET_OPACITY = "launcher_widget_opacity";

    public static final String ACTION_THEME_UPDATED = "com.pixeltheme.studio.ACTION_THEME_UPDATED";

    public static SharedPreferences prefs(Context ctx) {
        return ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static ThemeModel getActiveTheme(Context ctx) {
        String json = prefs(ctx).getString(KEY_ACTIVE_THEME, null);
        if (json == null) return ThemeModel.getPresets().get(0);
        try {
            return ThemeModel.fromJson(new JSONObject(json));
        } catch (Exception e) {
            return ThemeModel.getPresets().get(0);
        }
    }

    public static void saveActiveTheme(Context ctx, ThemeModel theme) {
        prefs(ctx).edit().putString(KEY_ACTIVE_THEME, theme.toJson().toString()).apply();
        notifyWidgets(ctx);
    }

    public static List<ThemeModel> getCustomThemes(Context ctx) {
        List<ThemeModel> list = new ArrayList<>();
        String raw = prefs(ctx).getString(KEY_CUSTOM_THEMES, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                list.add(ThemeModel.fromJson(arr.getJSONObject(i)));
            }
        } catch (Exception ignored) {}
        return list;
    }

    public static void saveCustomTheme(Context ctx, ThemeModel theme) {
        List<ThemeModel> existing = getCustomThemes(ctx);
        theme.isCustom = true;
        theme.category = "Custom";
        if (theme.id == null || !theme.id.startsWith("custom-")) {
            theme.id = "custom-" + System.currentTimeMillis();
        }
        List<ThemeModel> updated = new ArrayList<>();
        updated.add(theme);
        for (ThemeModel item : existing) {
            if (!item.id.equals(theme.id)) updated.add(item);
        }
        writeCustomThemes(ctx, updated);
    }

    public static void deleteCustomTheme(Context ctx, String id) {
        List<ThemeModel> existing = getCustomThemes(ctx);
        List<ThemeModel> updated = new ArrayList<>();
        for (ThemeModel item : existing) {
            if (!item.id.equals(id)) updated.add(item);
        }
        writeCustomThemes(ctx, updated);
    }

    private static void writeCustomThemes(Context ctx, List<ThemeModel> list) {
        JSONArray arr = new JSONArray();
        for (ThemeModel t : list) arr.put(t.toJson());
        prefs(ctx).edit().putString(KEY_CUSTOM_THEMES, arr.toString()).apply();
    }

    public static String getGrid(Context ctx) { return prefs(ctx).getString(KEY_GRID, "4x5"); }
    public static void setGrid(Context ctx, String grid) { prefs(ctx).edit().putString(KEY_GRID, grid).apply(); }

    public static boolean getBool(Context ctx, String key, boolean def) { return prefs(ctx).getBoolean(key, def); }
    public static void setBool(Context ctx, String key, boolean val) {
        prefs(ctx).edit().putBoolean(key, val).apply();
        notifyWidgets(ctx);
    }

    public static int getWidgetOpacity(Context ctx) { return prefs(ctx).getInt(KEY_WIDGET_OPACITY, 86); }
    public static void setWidgetOpacity(Context ctx, int val) {
        prefs(ctx).edit().putInt(KEY_WIDGET_OPACITY, val).apply();
        notifyWidgets(ctx);
    }

    public static void notifyWidgets(Context ctx) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(ctx);
        int[] clockIds = mgr.getAppWidgetIds(new ComponentName(ctx, PixelThemeClockWidget.class));
        if (clockIds != null && clockIds.length > 0) {
            PixelThemeClockWidget.updateAll(ctx, mgr, clockIds);
        }
        int[] glanceIds = mgr.getAppWidgetIds(new ComponentName(ctx, PixelThemeGlanceWidget.class));
        if (glanceIds != null && glanceIds.length > 0) {
            PixelThemeGlanceWidget.updateAll(ctx, mgr, glanceIds);
        }
        Intent b = new Intent(ACTION_THEME_UPDATED);
        b.setPackage(ctx.getPackageName());
        ctx.sendBroadcast(b);
    }
}
