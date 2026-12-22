package com.pixeltheme.studio;

import android.app.WallpaperManager;
import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import java.io.IOException;
import java.io.OutputStream;

/**
 * Generates native Google Pixel 10a wallpapers (1080 x 2424, 20:9 Actua pOLED)
 * tuned to trigger Android 16 Material You (Monet) dynamic colors cleanly.
 */
public class WallpaperGenerator {
    public static final int PIXEL_10A_WIDTH = 1080;
    public static final int PIXEL_10A_HEIGHT = 2424;

    public static Bitmap generate(ThemeModel theme, int width, int height) {
        Bitmap bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        drawIntoCanvas(canvas, theme, width, height, true);
        return bmp;
    }

    public static void drawIntoCanvas(Canvas canvas, ThemeModel theme, float w, float h, boolean applyDim) {
        int primary = theme.primaryColor();
        int secondary = theme.secondaryColor();
        int accent = theme.accentColor();
        boolean isLight = theme.isLightMode();
        boolean isAmoled = theme.isAmoled();

        int base = isAmoled ? 0xFF040507
                : isLight ? ThemeModel.mix(0xFFF6F7FB, primary, 0.14f)
                : ThemeModel.mix(0xFF0E1015, secondary, 0.26f);
        int baseEnd = isAmoled ? 0xFF020203
                : ThemeModel.mix(base, secondary, isLight ? 0.18f : 0.34f);

        Paint bgPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        bgPaint.setShader(new LinearGradient(0, 0, w, h, base, baseEnd, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, w, h, bgPaint);

        String style = theme.wallStyle == null ? "aurora" : theme.wallStyle;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);

        switch (style) {
            case "blobs": {
                canvas.save();
                p.setColor(ThemeModel.withAlpha(secondary, isLight ? 140 : 165));
                canvas.rotate(-20f, w * 0.22f, h * 0.26f);
                canvas.drawOval(new RectF(-w * 0.24f, h * 0.08f, w * 0.70f, h * 0.44f), p);
                canvas.restore();

                canvas.save();
                p.setColor(ThemeModel.withAlpha(primary, isLight ? 135 : 160));
                canvas.rotate(24f, w * 0.78f, h * 0.56f);
                canvas.drawOval(new RectF(w * 0.32f, h * 0.36f, w * 1.24f, h * 0.76f), p);
                canvas.restore();

                p.setColor(ThemeModel.withAlpha(accent, isLight ? 95 : 75));
                canvas.drawCircle(w * 0.30f, h * 0.82f, w * 0.38f, p);
                break;
            }
            case "horizon": {
                p.setShader(new RadialGradient(
                        w * 0.5f, h * 0.65f, w * 0.95f,
                        new int[]{
                                ThemeModel.withAlpha(accent, 225),
                                ThemeModel.withAlpha(primary, 175),
                                ThemeModel.withAlpha(secondary, 72),
                                0x00000000
                        },
                        new float[]{0f, 0.32f, 0.68f, 1f},
                        Shader.TileMode.CLAMP));
                canvas.drawRect(0, 0, w, h, p);
                p.setShader(null);
                p.setColor(isLight ? ThemeModel.withAlpha(ThemeModel.mix(0xFFFFFFFF, primary, 0.08f), 235) : 0xAA0B0C10);
                Path hill = new Path();
                hill.moveTo(0, h * 0.69f);
                hill.quadTo(w * 0.5f, h * 0.62f, w, h * 0.69f);
                hill.lineTo(w, h);
                hill.lineTo(0, h);
                hill.close();
                canvas.drawPath(hill, p);
                break;
            }
            case "rings": {
                float cx = w * 0.5f;
                float cy = h * 0.42f;
                float[] mults = {0.85f, 0.62f, 0.43f, 0.26f};
                p.setStyle(Paint.Style.STROKE);
                for (int i = 0; i < mults.length; i++) {
                    p.setColor(ThemeModel.withAlpha(i % 2 == 0 ? primary : accent, 38 + i * 32));
                    p.setStrokeWidth(Math.max(2f, w * 0.045f - i * (w * 0.008f)));
                    canvas.drawCircle(cx, cy, w * mults[i] * 0.72f, p);
                }
                p.setStyle(Paint.Style.FILL);
                break;
            }
            case "waves": {
                for (int i = 0; i < 4; i++) {
                    float yb = h * (0.28f + i * 0.17f);
                    Path path = new Path();
                    path.moveTo(0, yb);
                    path.cubicTo(w * 0.33f, yb - h * 0.09f, w * 0.66f, yb + h * 0.09f, w, yb - h * 0.03f);
                    path.lineTo(w, h);
                    path.lineTo(0, h);
                    path.close();
                    int col = i % 2 == 0 ? secondary : primary;
                    int alpha = (isLight ? 46 : 66) + i * 16;
                    p.setColor(ThemeModel.withAlpha(col, alpha));
                    canvas.drawPath(path, p);
                }
                break;
            }
            case "solid": {
                p.setShader(new LinearGradient(0, 0, 0, h,
                        new int[]{ThemeModel.mix(base, primary, 0.36f), base, ThemeModel.mix(base, accent, 0.28f)},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
                canvas.drawRect(0, 0, w, h, p);
                p.setShader(null);
                break;
            }
            default: { // "aurora"
                drawGlowOrb(canvas, w * 0.18f, h * 0.20f, w * 0.72f, primary, isLight ? 122 : 140);
                drawGlowOrb(canvas, w * 0.88f, h * 0.44f, w * 0.68f, secondary, isLight ? 108 : 148);
                drawGlowOrb(canvas, w * 0.30f, h * 0.80f, w * 0.75f, accent, isLight ? 98 : 82);
                break;
            }
        }

        // Subtle OLED anti-banding dot texture
        p.setShader(null);
        p.setColor(isLight ? 0x06000000 : 0x08FFFFFF);
        float step = Math.max(8f, w / 42f);
        float dot = Math.max(1f, w / 520f);
        int row = 0;
        for (float y = 0; y < h; y += step * 2f) {
            float offset = (row % 2 == 0) ? 0f : step;
            for (float x = offset; x < w; x += step * 2f) {
                canvas.drawRect(x, y, x + dot, y + dot, p);
            }
            row++;
        }

        if (applyDim && theme.dimPercent > 0) {
            int dimAlpha = Math.round((theme.dimPercent / 100f) * 255f);
            canvas.drawColor(ThemeModel.withAlpha(0xFF000000, dimAlpha));
        }
    }

    private static void drawGlowOrb(Canvas canvas, float cx, float cy, float r, int color, int alpha) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
        p.setShader(new RadialGradient(cx, cy, r,
                ThemeModel.withAlpha(color, alpha),
                ThemeModel.withAlpha(color, 0),
                Shader.TileMode.CLAMP));
        canvas.drawRect(cx - r, cy - r, cx + r, cy + r, p);
    }

    public static void applyToPixelLauncher(Context ctx, ThemeModel theme, int whichFlags) throws IOException {
        Bitmap bmp = generate(theme, PIXEL_10A_WIDTH, PIXEL_10A_HEIGHT);
        WallpaperManager wm = WallpaperManager.getInstance(ctx);
        wm.setBitmap(bmp, null, true, whichFlags);
        bmp.recycle();
    }

    public static Uri saveToGallery(Context ctx, ThemeModel theme) throws IOException {
        Bitmap bmp = generate(theme, PIXEL_10A_WIDTH, PIXEL_10A_HEIGHT);
        String slug = theme.name.toLowerCase().replaceAll("[^a-z0-9]+", "-");
        ContentValues values = new ContentValues();
        values.put(MediaStore.Images.Media.DISPLAY_NAME, slug + "-pixel10a-" + System.currentTimeMillis() + ".png");
        values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
        values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/PixelThemeStudio");

        Uri uri = ctx.getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
        if (uri == null) {
            bmp.recycle();
            throw new IOException("Could not create MediaStore entry");
        }
        try (OutputStream out = ctx.getContentResolver().openOutputStream(uri)) {
            if (out == null) throw new IOException("Could not open output stream");
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
        } finally {
            bmp.recycle();
        }
        return uri;
    }
}
