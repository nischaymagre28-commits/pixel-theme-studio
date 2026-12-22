package com.pixeltheme.studio;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.widget.RemoteViews;

public class PixelThemeClockWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager mgr, int[] appWidgetIds) {
        updateAll(context, mgr, appWidgetIds);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (ThemeStorePrefs.ACTION_THEME_UPDATED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
            AppWidgetManager mgr = AppWidgetManager.getInstance(context);
            int[] ids = mgr.getAppWidgetIds(new ComponentName(context, PixelThemeClockWidget.class));
            updateAll(context, mgr, ids);
        }
    }

    public static void updateAll(Context ctx, AppWidgetManager mgr, int[] ids) {
        ThemeModel theme = ThemeStorePrefs.getActiveTheme(ctx);
        int opacityPct = ThemeStorePrefs.getWidgetOpacity(ctx);
        Bitmap bg = buildCardBitmap(theme, opacityPct, 640, 280);

        Intent openApp = new Intent(ctx, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(ctx, 101, openApp,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        int ink = theme.textColor();
        int muted = theme.mutedTextColor();
        int accent = theme.isLightMode()
                ? ThemeModel.mix(theme.secondaryColor(), 0xFF111111, 0.35f)
                : theme.accentColor();

        for (int id : ids) {
            RemoteViews views = new RemoteViews(ctx.getPackageName(), R.layout.widget_clock);
            views.setImageViewBitmap(R.id.widget_clock_bg, bg);
            views.setTextColor(R.id.widget_clock_time, accent);
            views.setTextColor(R.id.widget_clock_date, ink);
            views.setTextColor(R.id.widget_clock_theme, muted);
            views.setTextViewText(R.id.widget_clock_theme, theme.name + " · Pixel 10a");
            views.setOnClickPendingIntent(R.id.widget_clock_root, pi);
            mgr.updateAppWidget(id, views);
        }
    }

    static Bitmap buildCardBitmap(ThemeModel theme, int opacityPct, int w, int h) {
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        int alpha = Math.max(40, Math.min(255, Math.round(opacityPct * 2.55f)));
        int start = ThemeModel.withAlpha(theme.isLightMode()
                ? ThemeModel.mix(theme.primaryColor(), 0xFFFFFFFF, 0.80f)
                : ThemeModel.mix(theme.secondaryColor(), 0xFF0E1016, 0.56f), alpha);
        int end = ThemeModel.withAlpha(theme.isLightMode()
                ? ThemeModel.mix(theme.accentColor(), 0xFFFFFFFF, 0.84f)
                : ThemeModel.mix(theme.primaryColor(), 0xFF0A0C12, 0.68f), alpha);

        float r = Math.max(24f, Math.min(h * 0.48f, theme.cornerRadius * 2.4f));
        RectF rect = new RectF(2f, 2f, w - 2f, h - 2f);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0, 0, w, h, start, end, Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rect, r, r, p);

        p.setShader(null);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3f);
        p.setColor(ThemeModel.withAlpha(theme.primaryColor(), theme.isLightMode() ? 70 : 95));
        canvas.drawRoundRect(rect, r, r, p);
        return bmp;
    }
}
