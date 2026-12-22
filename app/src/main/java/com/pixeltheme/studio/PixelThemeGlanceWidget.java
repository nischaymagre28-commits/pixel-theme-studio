package com.pixeltheme.studio;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.os.BatteryManager;
import android.widget.RemoteViews;

public class PixelThemeGlanceWidget extends AppWidgetProvider {

    @Override
    public void onUpdate(Context context, AppWidgetManager mgr, int[] appWidgetIds) {
        updateAll(context, mgr, appWidgetIds);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (ThemeStorePrefs.ACTION_THEME_UPDATED.equals(action)
                || Intent.ACTION_DATE_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
            AppWidgetManager mgr = AppWidgetManager.getInstance(context);
            int[] ids = mgr.getAppWidgetIds(new ComponentName(context, PixelThemeGlanceWidget.class));
            updateAll(context, mgr, ids);
        }
    }

    public static void updateAll(Context ctx, AppWidgetManager mgr, int[] ids) {
        ThemeModel theme = ThemeStorePrefs.getActiveTheme(ctx);
        int opacityPct = ThemeStorePrefs.getWidgetOpacity(ctx);
        Bitmap bg = PixelThemeClockWidget.buildCardBitmap(theme, opacityPct, 720, 160);

        Intent openApp = new Intent(ctx, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(ctx, 102, openApp,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        int battery = readBatteryPct(ctx);
        boolean showBat = ThemeStorePrefs.getBool(ctx, ThemeStorePrefs.KEY_BATTERY, true);
        String sub = showBat
                ? ("Pixel 10a · Battery " + battery + "% · " + theme.name)
                : ("Pixel 10a · " + theme.name);

        for (int id : ids) {
            RemoteViews views = new RemoteViews(ctx.getPackageName(), R.layout.widget_glance);
            views.setImageViewBitmap(R.id.widget_glance_bg, bg);
            views.setTextColor(R.id.widget_glance_date, theme.textColor());
            views.setTextColor(R.id.widget_glance_sub, theme.mutedTextColor());
            views.setTextViewText(R.id.widget_glance_sub, sub);
            views.setTextColor(R.id.widget_glance_chip, theme.accentColor());
            views.setTextViewText(R.id.widget_glance_chip, "SYNC");
            views.setOnClickPendingIntent(R.id.widget_glance_root, pi);
            mgr.updateAppWidget(id, views);
        }
    }

    private static int readBatteryPct(Context ctx) {
        try {
            IntentFilter f = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
            Intent bat = ctx.registerReceiver(null, f);
            if (bat != null) {
                int lvl = bat.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = bat.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
                if (lvl >= 0 && scale > 0) return Math.round((lvl * 100f) / scale);
            }
        } catch (Exception ignored) {}
        return 100;
    }
}
