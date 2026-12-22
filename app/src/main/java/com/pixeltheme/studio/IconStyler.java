package com.pixeltheme.studio;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;

/**
 * Renders shaped, theme-colored app icons and pins real shortcuts directly
 * onto the official Google Pixel Launcher home screen without root.
 */
public class IconStyler {

    public static Path buildShapePath(String shape, float size) {
        Path path = new Path();
        RectF r = new RectF(0, 0, size, size);
        String s = shape == null ? "circle" : shape;
        switch (s) {
            case "squircle":
                path.addRoundRect(r, size * 0.30f, size * 0.30f, Path.Direction.CW);
                break;
            case "rounded":
                path.addRoundRect(r, size * 0.21f, size * 0.21f, Path.Direction.CW);
                break;
            case "teardrop":
                float big = size * 0.50f;
                float sm = size * 0.14f;
                float[] radii = {big, big, big, big, big, big, sm, sm};
                path.addRoundRect(r, radii, Path.Direction.CW);
                break;
            case "pill":
                path.addRoundRect(r, size * 0.42f, size * 0.50f, Path.Direction.CW);
                break;
            default:
                path.addOval(r, Path.Direction.CW);
                break;
        }
        return path;
    }

    public static Bitmap renderThemedAppIcon(Drawable source, ThemeModel theme, boolean monochrome, int sizePx) {
        Bitmap out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Path clip = buildShapePath(theme.iconShape, sizePx);

        int bg = theme.isLightMode()
                ? ThemeModel.mix(theme.primaryColor(), 0xFFFFFFFF, 0.62f)
                : ThemeModel.mix(theme.secondaryColor(), 0xFF14161D, 0.38f);
        int fgTint = theme.isLightMode()
                ? ThemeModel.mix(theme.secondaryColor(), 0xFF111111, 0.46f)
                : ThemeModel.mix(theme.accentColor(), 0xFFFFFFFF, 0.22f);

        canvas.save();
        canvas.clipPath(clip);
        canvas.drawColor(bg);

        if (source != null) {
            int pad = Math.round(sizePx * 0.18f);
            int inner = sizePx - pad * 2;
            Bitmap srcBmp = Bitmap.createBitmap(inner, inner, Bitmap.Config.ARGB_8888);
            Canvas sc = new Canvas(srcBmp);
            source.setBounds(0, 0, inner, inner);
            source.draw(sc);

            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
            if (monochrome) {
                ColorMatrix sat = new ColorMatrix();
                sat.setSaturation(0f);
                paint.setColorFilter(new ColorMatrixColorFilter(sat));
                canvas.drawBitmap(srcBmp, pad, pad, paint);

                // Subtle color glaze for Material You cohesion
                Paint tint = new Paint(Paint.ANTI_ALIAS_FLAG);
                tint.setColorFilter(new PorterDuffColorFilter(ThemeModel.withAlpha(fgTint, 110), PorterDuff.Mode.SRC_ATOP));
                canvas.drawBitmap(srcBmp, pad, pad, tint);
            } else {
                canvas.drawBitmap(srcBmp, pad, pad, paint);
            }
            srcBmp.recycle();
        }

        // Crisp subtle border highlight
        Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(Math.max(1.5f, sizePx * 0.025f));
        stroke.setColor(ThemeModel.withAlpha(theme.primaryColor(), theme.isLightMode() ? 70 : 90));
        canvas.drawPath(clip, stroke);
        canvas.restore();
        return out;
    }

    public static boolean pinThemedShortcut(Context ctx, ResolveInfo appInfo, ThemeModel theme, boolean monochrome) {
        ShortcutManager sm = ctx.getSystemService(ShortcutManager.class);
        if (sm == null || !sm.isRequestPinShortcutSupported()) return false;

        PackageManager pm = ctx.getPackageManager();
        String pkg = appInfo.activityInfo.packageName;
        String label = appInfo.loadLabel(pm).toString();
        Intent launch = pm.getLaunchIntentForPackage(pkg);
        if (launch == null) {
            launch = new Intent(Intent.ACTION_MAIN);
            launch.addCategory(Intent.CATEGORY_LAUNCHER);
            launch.setClassName(pkg, appInfo.activityInfo.name);
        }
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        Drawable drawable = appInfo.loadIcon(pm);
        Bitmap themed = renderThemedAppIcon(drawable, theme, monochrome, 192);
        String id = "themed_" + pkg + "_" + theme.id + "_" + (monochrome ? "m" : "c");

        ShortcutInfo shortcut = new ShortcutInfo.Builder(ctx, id)
                .setShortLabel(label.length() > 14 ? label.substring(0, 14) : label)
                .setLongLabel(label)
                .setIcon(Icon.createWithBitmap(themed))
                .setIntent(launch)
                .build();

        return sm.requestPinShortcut(shortcut, null);
    }
}
