package com.pixeltheme.studio;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

/**
 * Live 20:9 Google Pixel 10a Home Screen simulator rendered directly with Canvas.
 * Reflects theme colors, wallpaper style, icon shape, clock style, grid size,
 * At a Glance, Search Bar + AI Mode, notification dots, labels, and dock pill.
 */
public class PixelLauncherPreviewView extends View {
    private ThemeModel theme;
    private String grid = "4x5";
    private boolean themedIcons = true;
    private boolean showGlance = true;
    private boolean showWeather = true;
    private boolean showBattery = true;
    private boolean showSearchBar = true;
    private boolean showAiMode = true;
    private boolean showLabels = true;
    private boolean showDots = true;
    private boolean dockPill = true;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private static final String[] SAMPLE_LABELS = {
            "Phone", "Msg", "Chrome", "Camera",
            "Photos", "Maps", "Gmail", "YT",
            "Set", "Files", "Clock", "Weather"
    };
    private static final int[] BRAND_COLORS = {
            0xFF34A853, 0xFF4285F4, 0xFFEA4335, 0xFF5F6368,
            0xFFFBBC04, 0xFF34A853, 0xFFEA4335, 0xFFFF0000,
            0xFF607D8B, 0xFF4285F4, 0xFF1A73E8, 0xFFF9AB00
    };

    public PixelLauncherPreviewView(Context context) {
        super(context);
        this.theme = ThemeModel.getPresets().get(0);
    }

    public void updateState(Context ctx, ThemeModel theme) {
        this.theme = theme;
        this.grid = ThemeStorePrefs.getGrid(ctx);
        this.themedIcons = ThemeStorePrefs.getBool(ctx, ThemeStorePrefs.KEY_THEMED_ICONS, true);
        this.showGlance = ThemeStorePrefs.getBool(ctx, ThemeStorePrefs.KEY_GLANCE, true);
        this.showWeather = ThemeStorePrefs.getBool(ctx, ThemeStorePrefs.KEY_WEATHER, true);
        this.showBattery = ThemeStorePrefs.getBool(ctx, ThemeStorePrefs.KEY_BATTERY, true);
        this.showSearchBar = ThemeStorePrefs.getBool(ctx, ThemeStorePrefs.KEY_SEARCH_BAR, true);
        this.showAiMode = ThemeStorePrefs.getBool(ctx, ThemeStorePrefs.KEY_AI_MODE, true);
        this.showLabels = ThemeStorePrefs.getBool(ctx, ThemeStorePrefs.KEY_LABELS, true);
        this.showDots = ThemeStorePrefs.getBool(ctx, ThemeStorePrefs.KEY_DOTS, true);
        this.dockPill = ThemeStorePrefs.getBool(ctx, ThemeStorePrefs.KEY_DOCK_PILL, true);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float vw = getWidth();
        float vh = getHeight();
        if (vw <= 0 || vh <= 0) return;

        // Fit 20:9 Pixel 10a phone frame centered
        float phoneH = vh * 0.96f;
        float phoneW = phoneH * (1080f / 2424f);
        if (phoneW > vw * 0.92f) {
            phoneW = vw * 0.92f;
            phoneH = phoneW * (2424f / 1080f);
        }
        float left = (vw - phoneW) / 2f;
        float top = (vh - phoneH) / 2f;
        float bezel = phoneW * 0.036f;

        // Outer metallic frame
        RectF outer = new RectF(left, top, left + phoneW, top + phoneH);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0xFF1A1C22);
        canvas.drawRoundRect(outer, phoneW * 0.145f, phoneW * 0.145f, paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2.5f);
        paint.setColor(0x44FFFFFF);
        canvas.drawRoundRect(outer, phoneW * 0.145f, phoneW * 0.145f, paint);
        paint.setStyle(Paint.Style.FILL);

        // Inner screen
        RectF screen = new RectF(left + bezel, top + bezel, left + phoneW - bezel, top + phoneH - bezel);
        float sw = screen.width();
        float sh = screen.height();
        Path screenClip = new Path();
        screenClip.addRoundRect(screen, sw * 0.12f, sw * 0.12f, Path.Direction.CW);

        canvas.save();
        canvas.clipPath(screenClip);
        canvas.translate(screen.left, screen.top);

        // Wallpaper background
        WallpaperGenerator.drawIntoCanvas(canvas, theme, sw, sh, true);

        boolean isLight = theme.isLightMode();
        int ink = isLight ? 0xFF171A21 : 0xFFF4F5F8;
        int accentText = isLight
                ? ThemeModel.mix(theme.secondaryColor(), 0xFF111111, 0.35f)
                : theme.accentColor();

        // Status bar
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        textPaint.setColor(ink);
        textPaint.setTextSize(sw * 0.044f);
        textPaint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText("10:08", sw * 0.075f, sh * 0.042f, textPaint);
        textPaint.setTextAlign(Paint.Align.RIGHT);
        textPaint.setTextSize(sw * 0.036f);
        canvas.drawText("5G  86%", sw * 0.925f, sh * 0.042f, textPaint);

        // Punch hole camera
        paint.setColor(0xFF07080B);
        canvas.drawCircle(sw * 0.5f, sh * 0.031f, sw * 0.025f, paint);

        // At a Glance
        if (showGlance) {
            textPaint.setTextAlign(Paint.Align.LEFT);
            textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            textPaint.setTextSize(sw * 0.056f);
            textPaint.setColor(ink);
            canvas.drawText("Tue, Dec 22", sw * 0.075f, sh * 0.105f, textPaint);
            StringBuilder sub = new StringBuilder();
            if (showWeather) sub.append("☀ 24°C");
            if (showWeather && showBattery) sub.append(" · ");
            if (showBattery) sub.append("86%");
            if (sub.length() > 0) {
                textPaint.setTypeface(Typeface.DEFAULT);
                textPaint.setTextSize(sw * 0.040f);
                textPaint.setColor(ThemeModel.withAlpha(ink, 210));
                canvas.drawText(sub.toString(), sw * 0.075f, sh * 0.132f, textPaint);
            }
        }

        // Clock Widget
        drawClockWidget(canvas, sw, sh, ink, accentText, isLight);

        // Home Grid
        int cols = 4;
        try { cols = Integer.parseInt(grid.substring(0, 1)); } catch (Exception ignored) {}
        cols = Math.max(3, Math.min(5, cols));
        int items = Math.min(cols * 2, 8);
        float gridTop = sh * 0.49f;
        float gridBottom = sh * 0.72f;
        float cellW = (sw * 0.88f) / cols;
        float cellH = (gridBottom - gridTop) / 2f;
        float iconSz = Math.min(cellW * 0.68f, cellH * 0.62f);

        for (int i = 0; i < items; i++) {
            int r = i / cols;
            int c = i % cols;
            float cx = sw * 0.06f + c * cellW + cellW / 2f;
            float cy = gridTop + r * cellH + iconSz / 2f;
            drawIcon(canvas, cx, cy, iconSz, i + 4, isLight);
            if (showLabels) {
                textPaint.setTextAlign(Paint.Align.CENTER);
                textPaint.setTypeface(Typeface.DEFAULT);
                textPaint.setTextSize(sw * 0.033f);
                textPaint.setColor(ThemeModel.withAlpha(ink, 230));
                canvas.drawText(SAMPLE_LABELS[(i + 4) % SAMPLE_LABELS.length],
                        cx, cy + iconSz / 2f + sw * 0.045f, textPaint);
            }
        }

        // Dock row
        float dockTop = sh * 0.76f;
        float dockH = sh * 0.105f;
        if (dockPill) {
            RectF dockRect = new RectF(sw * 0.045f, dockTop, sw * 0.955f, dockTop + dockH);
            paint.setColor(isLight ? 0x70FFFFFF : 0x6A12141A);
            float rad = Math.min(dockH * 0.46f, theme.cornerRadius * (sw / 260f));
            canvas.drawRoundRect(dockRect, rad, rad, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.5f);
            paint.setColor(isLight ? 0x1A000000 : 0x22FFFFFF);
            canvas.drawRoundRect(dockRect, rad, rad, paint);
            paint.setStyle(Paint.Style.FILL);
        }
        float dCellW = (sw * 0.88f) / 4f;
        float dIconSz = Math.min(dCellW * 0.66f, dockH * 0.68f);
        for (int i = 0; i < 4; i++) {
            float cx = sw * 0.06f + i * dCellW + dCellW / 2f;
            drawIcon(canvas, cx, dockTop + dockH / 2f, dIconSz, i, isLight);
        }

        // Search Bar
        if (showSearchBar) {
            float sbTop = sh * 0.885f;
            float sbH = sh * 0.062f;
            RectF sb = new RectF(sw * 0.055f, sbTop, sw * 0.945f, sbTop + sbH);
            paint.setColor(isLight ? 0xD2FFFFFF : 0xB8181B22);
            float rad = sbH * 0.5f;
            canvas.drawRoundRect(sb, rad, rad, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.5f);
            paint.setColor(ThemeModel.withAlpha(theme.primaryColor(), 80));
            canvas.drawRoundRect(sb, rad, rad, paint);
            paint.setStyle(Paint.Style.FILL);

            textPaint.setTextAlign(Paint.Align.LEFT);
            textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            textPaint.setTextSize(sbH * 0.45f);
            textPaint.setColor(themedIcons ? theme.primaryColor() : 0xFF4285F4);
            canvas.drawText("G", sb.left + sbH * 0.36f, sb.centerY() + sbH * 0.16f, textPaint);

            textPaint.setTypeface(Typeface.DEFAULT);
            textPaint.setTextSize(sbH * 0.34f);
            textPaint.setColor(ThemeModel.withAlpha(ink, 175));
            canvas.drawText("Search", sb.left + sbH * 0.92f, sb.centerY() + sbH * 0.12f, textPaint);

            if (showAiMode) {
                textPaint.setTextAlign(Paint.Align.RIGHT);
                textPaint.setTextSize(sbH * 0.42f);
                textPaint.setColor(theme.primaryColor());
                canvas.drawText("✦", sb.right - sbH * 0.34f, sb.centerY() + sbH * 0.14f, textPaint);
            }
        }

        // Gesture pill
        paint.setColor(ThemeModel.withAlpha(ink, 190));
        canvas.drawRoundRect(new RectF(sw * 0.33f, sh * 0.972f, sw * 0.67f, sh * 0.980f), 8f, 8f, paint);

        canvas.restore();
    }

    private void drawClockWidget(Canvas canvas, float sw, float sh, int ink, int accentText, boolean isLight) {
        String style = theme.clockStyle == null ? "stacked" : theme.clockStyle;
        if ("none".equals(style)) return;

        float centerY = sh * 0.31f;
        if ("stacked".equals(style)) {
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            textPaint.setTextSize(sw * 0.25f);
            textPaint.setColor(accentText);
            canvas.drawText("10", sw * 0.5f, centerY - sw * 0.02f, textPaint);
            textPaint.setColor(ink);
            canvas.drawText("08", sw * 0.5f, centerY + sw * 0.19f, textPaint);
        } else if ("pill".equals(style)) {
            float pw = sw * 0.66f;
            float ph = sh * 0.12f;
            RectF r = new RectF(sw * 0.5f - pw / 2f, centerY - ph / 2f, sw * 0.5f + pw / 2f, centerY + ph / 2f);
            paint.setColor(isLight ? 0xAEFFFFFF : 0x8C14161D);
            float rad = Math.min(ph * 0.45f, theme.cornerRadius * (sw / 220f));
            canvas.drawRoundRect(r, rad, rad, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2f);
            paint.setColor(ThemeModel.withAlpha(theme.primaryColor(), 95));
            canvas.drawRoundRect(r, rad, rad, paint);
            paint.setStyle(Paint.Style.FILL);
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            textPaint.setTextSize(sw * 0.145f);
            textPaint.setColor(ink);
            canvas.drawText("10:08", sw * 0.5f, r.centerY() + sw * 0.052f, textPaint);
        } else if ("minimal".equals(style)) {
            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
            textPaint.setTextSize(sw * 0.19f);
            textPaint.setColor(ink);
            canvas.drawText("10:08", sw * 0.5f, centerY + sw * 0.05f, textPaint);
        } else { // analog
            float r = sw * 0.18f;
            paint.setColor(isLight ? 0xB8FFFFFF : 0x8E14161D);
            canvas.drawCircle(sw * 0.5f, centerY, r, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(sw * 0.015f);
            paint.setColor(theme.primaryColor());
            canvas.drawCircle(sw * 0.5f, centerY, r, paint);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setColor(ink);
            canvas.drawLine(sw * 0.5f, centerY, sw * 0.5f - r * 0.42f, centerY - r * 0.30f, paint);
            paint.setColor(theme.accentColor());
            canvas.drawLine(sw * 0.5f, centerY, sw * 0.5f + r * 0.50f, centerY - r * 0.38f, paint);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(theme.primaryColor());
            canvas.drawCircle(sw * 0.5f, centerY, sw * 0.018f, paint);
        }
    }

    private void drawIcon(Canvas canvas, float cx, float cy, float size, int idx, boolean isLight) {
        canvas.save();
        canvas.translate(cx - size / 2f, cy - size / 2f);
        Path p = IconStyler.buildShapePath(theme.iconShape, size);
        int bg = themedIcons
                ? (isLight ? ThemeModel.mix(theme.primaryColor(), 0xFFFFFFFF, 0.62f)
                           : ThemeModel.mix(theme.secondaryColor(), 0xFF14161D, 0.38f))
                : BRAND_COLORS[idx % BRAND_COLORS.length];
        int fg = themedIcons
                ? (isLight ? ThemeModel.mix(theme.secondaryColor(), 0xFF111111, 0.45f)
                           : ThemeModel.mix(theme.accentColor(), 0xFFFFFFFF, 0.25f))
                : 0xFFFFFFFF;
        paint.setColor(bg);
        canvas.drawPath(p, paint);

        // Simple crisp geometric glyph letter
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        textPaint.setTextSize(size * 0.44f);
        textPaint.setColor(fg);
        String ch = SAMPLE_LABELS[idx % SAMPLE_LABELS.length].substring(0, 1);
        canvas.drawText(ch, size / 2f, size * 0.65f, textPaint);
        canvas.restore();

        // Notification dot on Phone, Msg, Gmail
        if (showDots && (idx == 0 || idx == 1 || idx == 6)) {
            paint.setColor(theme.accentColor());
            canvas.drawCircle(cx + size * 0.36f, cy - size * 0.36f, size * 0.14f, paint);
        }
    }
}
