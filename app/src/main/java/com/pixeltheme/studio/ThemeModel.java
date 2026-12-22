package com.pixeltheme.studio;

import android.graphics.Color;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class ThemeModel {
    public String id;
    public String name;
    public String category;
    public String mode;       // "light", "dark", "amoled"
    public String primary;    // "#B8A4FF"
    public String secondary;  // "#7D68C8"
    public String accent;     // "#E6C8FF"
    public String wallStyle;  // "aurora", "blobs", "horizon", "rings", "waves", "solid"
    public String clockStyle; // "stacked", "pill", "minimal", "analog", "none"
    public String iconShape;  // "circle", "squircle", "rounded", "teardrop", "pill"
    public int cornerRadius;  // 8..32 dp
    public int dimPercent;    // 0..60 %
    public boolean isCustom;

    public ThemeModel(String id, String name, String category, String mode,
                      String primary, String secondary, String accent,
                      String wallStyle, String clockStyle, String iconShape,
                      int cornerRadius, int dimPercent, boolean isCustom) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.mode = mode;
        this.primary = primary;
        this.secondary = secondary;
        this.accent = accent;
        this.wallStyle = wallStyle;
        this.clockStyle = clockStyle;
        this.iconShape = iconShape;
        this.cornerRadius = cornerRadius;
        this.dimPercent = dimPercent;
        this.isCustom = isCustom;
    }

    public ThemeModel copy() {
        return new ThemeModel(id, name, category, mode, primary, secondary, accent,
                wallStyle, clockStyle, iconShape, cornerRadius, dimPercent, isCustom);
    }

    public boolean isLightMode() {
        return "light".equals(mode);
    }

    public boolean isAmoled() {
        return "amoled".equals(mode);
    }

    public int primaryColor() { return parseColorSafe(primary, 0xFFB8A4FF); }
    public int secondaryColor() { return parseColorSafe(secondary, 0xFF7D68C8); }
    public int accentColor() { return parseColorSafe(accent, 0xFFE6C8FF); }

    public int surfaceColor() {
        if (isAmoled()) return 0xFF040507;
        if (isLightMode()) return mix(0xFFF6F7FB, primaryColor(), 0.08f);
        return mix(0xFF0E1015, secondaryColor(), 0.16f);
    }

    public int cardColor() {
        if (isAmoled()) return mix(0xFF0F1117, secondaryColor(), 0.10f);
        if (isLightMode()) return 0xFFFFFFFF;
        return mix(0xFF191C24, secondaryColor(), 0.16f);
    }

    public int borderColor() {
        if (isLightMode()) return withAlpha(primaryColor(), 0x2E);
        return withAlpha(primaryColor(), 0x33);
    }

    public int textColor() {
        return isLightMode() ? 0xFF171A21 : 0xFFF4F5F8;
    }

    public int mutedTextColor() {
        return isLightMode() ? 0xFF5A6170 : 0xFFA6ACBC;
    }

    public int onPrimaryColor() {
        return luminance(primaryColor()) > 0.45 ? 0xFF111318 : 0xFFFFFFFF;
    }

    public int onAccentColor() {
        return luminance(accentColor()) > 0.45 ? 0xFF111318 : 0xFFFFFFFF;
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("name", name);
            o.put("category", category);
            o.put("mode", mode);
            o.put("primary", primary);
            o.put("secondary", secondary);
            o.put("accent", accent);
            o.put("wallStyle", wallStyle);
            o.put("clockStyle", clockStyle);
            o.put("iconShape", iconShape);
            o.put("cornerRadius", cornerRadius);
            o.put("dimPercent", dimPercent);
            o.put("isCustom", isCustom);
        } catch (JSONException ignored) {}
        return o;
    }

    public static ThemeModel fromJson(JSONObject o) {
        if (o == null) return getPresets().get(0);
        return new ThemeModel(
                o.optString("id", "custom-" + System.currentTimeMillis()),
                o.optString("name", "Custom Theme"),
                o.optString("category", "Custom"),
                o.optString("mode", "dark"),
                o.optString("primary", "#B8A4FF"),
                o.optString("secondary", "#7D68C8"),
                o.optString("accent", "#E6C8FF"),
                o.optString("wallStyle", "aurora"),
                o.optString("clockStyle", "stacked"),
                o.optString("iconShape", "circle"),
                o.optInt("cornerRadius", 24),
                o.optInt("dimPercent", 12),
                o.optBoolean("isCustom", false)
        );
    }

    public static List<ThemeModel> getPresets() {
        List<ThemeModel> list = new ArrayList<>();
        list.add(new ThemeModel("lavender-dew", "Lavender Dew", "Material You", "dark",
                "#B8A4FF", "#7D68C8", "#E6C8FF", "aurora", "stacked", "circle", 24, 12, false));
        list.add(new ThemeModel("obsidian-amoled", "Obsidian AMOLED", "AMOLED", "amoled",
                "#64B5F6", "#1B3A5C", "#90CAF9", "rings", "minimal", "squircle", 22, 18, false));
        list.add(new ThemeModel("mint-breeze", "Mint Breeze", "Material You", "dark",
                "#6AD6B4", "#2B7A67", "#C4F5E5", "blobs", "stacked", "circle", 26, 10, false));
        list.add(new ThemeModel("sunset-terracotta", "Sunset Terracotta", "Warm", "dark",
                "#FF9F7A", "#A64D35", "#FFD5C2", "horizon", "pill", "teardrop", 24, 14, false));
        list.add(new ThemeModel("porcelain-light", "Porcelain Light", "Light", "light",
                "#46669E", "#95B0E0", "#2A426E", "waves", "stacked", "circle", 24, 0, false));
        list.add(new ThemeModel("cobalt-depth", "Cobalt Depth", "Minimal", "dark",
                "#5E9EFF", "#224785", "#B8D5FF", "waves", "analog", "rounded", 20, 12, false));
        list.add(new ThemeModel("matcha-minimal", "Matcha Minimal", "Light", "light",
                "#527958", "#A3C2A6", "#2D4A31", "blobs", "pill", "squircle", 26, 0, false));
        list.add(new ThemeModel("cyber-midnight", "Cyber Midnight", "AMOLED", "amoled",
                "#4CE0D2", "#285978", "#FFD166", "aurora", "stacked", "pill", 16, 16, false));
        return list;
    }

    public static int parseColorSafe(String hex, int fallback) {
        try {
            if (hex == null || hex.trim().isEmpty()) return fallback;
            String clean = hex.trim();
            if (!clean.startsWith("#")) clean = "#" + clean;
            return Color.parseColor(clean);
        } catch (Exception e) {
            return fallback;
        }
    }

    public static String toHex(int color) {
        return String.format("#%06X", (0xFFFFFF & color));
    }

    public static int mix(int c1, int c2, float t) {
        float clamped = Math.max(0f, Math.min(1f, t));
        int r = Math.round(Color.red(c1) + (Color.red(c2) - Color.red(c1)) * clamped);
        int g = Math.round(Color.green(c1) + (Color.green(c2) - Color.green(c1)) * clamped);
        int b = Math.round(Color.blue(c1) + (Color.blue(c2) - Color.blue(c1)) * clamped);
        return Color.rgb(r, g, b);
    }

    public static int withAlpha(int color, int alpha) {
        return Color.argb(Math.max(0, Math.min(255, alpha)),
                Color.red(color), Color.green(color), Color.blue(color));
    }

    public static double luminance(int color) {
        double r = Color.red(color) / 255.0;
        double g = Color.green(color) / 255.0;
        double b = Color.blue(color) / 255.0;
        r = r <= 0.03928 ? r / 12.92 : Math.pow((r + 0.055) / 1.055, 2.4);
        g = g <= 0.03928 ? g / 12.92 : Math.pow((g + 0.055) / 1.055, 2.4);
        b = b <= 0.03928 ? b / 12.92 : Math.pow((b + 0.055) / 1.055, 2.4);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }
}
