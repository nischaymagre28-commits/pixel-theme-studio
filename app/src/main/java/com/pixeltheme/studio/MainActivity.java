package com.pixeltheme.studio;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.WallpaperManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private static final String[] CATEGORIES = {"All", "Material You", "AMOLED", "Minimal", "Warm", "Light"};
    private static final String[] WALL_STYLES = {"aurora", "blobs", "horizon", "rings", "waves", "solid"};
    private static final String[] CLOCK_STYLES = {"stacked", "pill", "minimal", "analog", "none"};
    private static final String[] ICON_SHAPES = {"circle", "squircle", "rounded", "teardrop", "pill"};
    private static final String[] GRID_OPTIONS = {"5x5", "4x5", "4x4", "3x3"};

    private static final String[][] SEED_PALETTES = {
            {"Lavender", "#B8A4FF", "#7D68C8", "#E6C8FF"},
            {"Ocean", "#64B5F6", "#245994", "#BEE0FF"},
            {"Sage Mint", "#76D2A8", "#2D6E55", "#C8F5DE"},
            {"Terracotta", "#FF9F7A", "#A14D35", "#FFD4C2"},
            {"Buttercup", "#F5C663", "#8F6722", "#FFE8B3"},
            {"Rose", "#F49FB5", "#99435B", "#FFD2DE"}
    };

    private static final String[][] ADB_COMMANDS = {
            {"0.5× Snappy Animations (120Hz)", "adb shell settings put global window_animation_scale 0.5 && adb shell settings put global transition_animation_scale 0.5 && adb shell settings put global animator_duration_scale 0.5"},
            {"Compact Display Density (More Grid Space)", "adb shell wm density 380"},
            {"Reset Default Pixel 10a Density", "adb shell wm density reset"},
            {"Open Pixel Wallpaper & Style Directly", "adb shell am start -n com.google.android.apps.wallpaper/.picker.CustomizationPickerActivity"}
    };

    private ThemeModel activeTheme;
    private String selectedCategory = "All";
    private String currentTab = "store";
    private List<ResolveInfo> installedApps = null;
    private boolean loadingApps = false;

    private final ExecutorService executor = Executors.newFixedThreadPool(2);
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private LinearLayout rootLayout;
    private FrameLayout contentContainer;
    private LinearLayout navBar;
    private TextView headerTitle;
    private TextView headerSubtitle;
    private PixelLauncherPreviewView studioPreview;

    private int topInset = 0;
    private int bottomInset = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        activeTheme = ThemeStorePrefs.getActiveTheme(this);
        buildShell();
        renderChromeColors();
        renderCurrentTab();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }

    private void buildShell() {
        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Handle edge-to-edge Pixel 10a insets cleanly
        rootLayout.setOnApplyWindowInsetsListener((v, insets) -> {
            topInset = insets.getSystemWindowInsetTop();
            bottomInset = insets.getSystemWindowInsetBottom();
            rootLayout.setPadding(0, topInset, 0, bottomInset);
            return insets;
        });

        // Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(18), dp(14), dp(18), dp(10));

        LinearLayout titleWrap = new LinearLayout(this);
        titleWrap.setOrientation(LinearLayout.VERTICAL);
        titleWrap.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        headerTitle = makeText("PixelTheme Studio", 21, Typeface.BOLD, activeTheme.textColor());
        headerSubtitle = makeText("Google Pixel 10a · Android 16 Material You", 12, Typeface.NORMAL, activeTheme.mutedTextColor());
        titleWrap.addView(headerTitle);
        titleWrap.addView(headerSubtitle);
        header.addView(titleWrap);

        Button quickApplyBtn = makePillButton("Apply", true);
        quickApplyBtn.setOnClickListener(v -> showApplyDialog(activeTheme));
        header.addView(quickApplyBtn);
        rootLayout.addView(header);

        // Main scrolling tab area
        contentContainer = new FrameLayout(this);
        contentContainer.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        rootLayout.addView(contentContainer);

        // Bottom pill navigation bar
        FrameLayout navWrap = new FrameLayout(this);
        navWrap.setPadding(dp(16), dp(8), dp(16), dp(12));
        navBar = new LinearLayout(this);
        navBar.setOrientation(LinearLayout.HORIZONTAL);
        navBar.setGravity(Gravity.CENTER);
        navBar.setPadding(dp(6), dp(6), dp(6), dp(6));
        navWrap.addView(navBar, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        rootLayout.addView(navWrap);

        setContentView(rootLayout);
    }

    private void renderChromeColors() {
        rootLayout.setBackgroundColor(activeTheme.surfaceColor());
        headerTitle.setTextColor(activeTheme.textColor());
        headerSubtitle.setTextColor(activeTheme.mutedTextColor());

        Window win = getWindow();
        if (win != null) {
            win.setStatusBarColor(activeTheme.surfaceColor());
            win.setNavigationBarColor(activeTheme.surfaceColor());
            int flags = win.getDecorView().getSystemUiVisibility();
            if (activeTheme.isLightMode()) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            } else {
                flags &= ~(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
            }
            win.getDecorView().setSystemUiVisibility(flags);
        }

        // Rebuild nav bar pills dynamically
        navBar.setBackground(roundRect(activeTheme.cardColor(), dp(28), activeTheme.borderColor(), dp(1)));
        navBar.removeAllViews();
        String[][] tabs = {
                {"store", "Store"},
                {"studio", "Create"},
                {"icons", "Icons"},
                {"launcher", "Launcher"}
        };
        for (String[] t : tabs) {
            boolean sel = currentTab.equals(t[0]);
            TextView tv = makeText(t[1], 13, sel ? Typeface.BOLD : Typeface.NORMAL,
                    sel ? activeTheme.onPrimaryColor() : activeTheme.mutedTextColor());
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(dp(8), dp(11), dp(8), dp(11));
            if (sel) tv.setBackground(roundRect(activeTheme.primaryColor(), dp(22), 0, 0));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            tv.setLayoutParams(lp);
            tv.setOnClickListener(v -> {
                currentTab = t[0];
                renderChromeColors();
                renderCurrentTab();
            });
            navBar.addView(tv);
        }
    }

    private void renderCurrentTab() {
        contentContainer.removeAllViews();
        ScrollView scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(16), dp(4), dp(16), dp(24));
        scroll.addView(body);
        contentContainer.addView(scroll);

        switch (currentTab) {
            case "studio":
                buildStudioTab(body);
                break;
            case "icons":
                buildIconsTab(body);
                break;
            case "launcher":
                buildLauncherTab(body);
                break;
            default:
                buildStoreTab(body);
                break;
        }
    }

    // ==================== TAB 1: THEME STORE ====================
    private void buildStoreTab(LinearLayout body) {
        // Active Theme Banner
        LinearLayout banner = makeCard(dp(24));
        banner.setOrientation(LinearLayout.HORIZONTAL);
        banner.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout bannerLeft = new LinearLayout(this);
        bannerLeft.setOrientation(LinearLayout.VERTICAL);
        bannerLeft.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bannerLeft.addView(makeText("ACTIVE THEME", 10, Typeface.BOLD, activeTheme.primaryColor()));
        bannerLeft.addView(makeText(activeTheme.name, 19, Typeface.BOLD, activeTheme.textColor()));
        bannerLeft.addView(makeText(
                activeTheme.mode.toUpperCase() + " · " + activeTheme.wallStyle + " · Grid " + ThemeStorePrefs.getGrid(this),
                12, Typeface.NORMAL, activeTheme.mutedTextColor()));
        banner.addView(bannerLeft);

        Button styleBtn = makePillButton("Pixel Style", false);
        styleBtn.setOnClickListener(v -> LauncherShortcutHelper.openWallpaperAndStyle(this));
        banner.addView(styleBtn);
        body.addView(banner);
        addSpace(body, 12);

        // Category Chips
        HorizontalScrollView chipScroll = new HorizontalScrollView(this);
        chipScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        for (String cat : CATEGORIES) {
            boolean sel = selectedCategory.equals(cat);
            TextView chip = makeChip(cat, sel);
            chip.setOnClickListener(v -> {
                selectedCategory = cat;
                renderCurrentTab();
            });
            chipRow.addView(chip);
        }
        chipScroll.addView(chipRow);
        body.addView(chipScroll);
        addSpace(body, 12);

        // Curated Themes 2-col Grid
        List<ThemeModel> presets = ThemeModel.getPresets();
        List<ThemeModel> filtered = new ArrayList<>();
        for (ThemeModel t : presets) {
            if ("All".equals(selectedCategory) || t.category.equalsIgnoreCase(selectedCategory)) {
                filtered.add(t);
            }
        }
        addThemeCardGrid(body, filtered, false);

        // My Custom Themes
        addSpace(body, 18);
        LinearLayout myHeader = new LinearLayout(this);
        myHeader.setOrientation(LinearLayout.HORIZONTAL);
        myHeader.setGravity(Gravity.CENTER_VERTICAL);
        TextView myTitle = makeText("My Custom Themes", 16, Typeface.BOLD, activeTheme.textColor());
        myTitle.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        myHeader.addView(myTitle);

        Button importBtn = makePillButton("Import JSON", false);
        importBtn.setOnClickListener(v -> showImportJsonDialog());
        myHeader.addView(importBtn);
        body.addView(myHeader);
        addSpace(body, 10);

        List<ThemeModel> custom = ThemeStorePrefs.getCustomThemes(this);
        if (custom.isEmpty()) {
            LinearLayout empty = makeCard(dp(20));
            empty.addView(makeText("No custom themes yet", 14, Typeface.BOLD, activeTheme.textColor()));
            empty.addView(makeText("Open the Create tab to design your own Pixel 10a theme or import a JSON theme file.",
                    12, Typeface.NORMAL, activeTheme.mutedTextColor()));
            body.addView(empty);
        } else {
            addThemeCardGrid(body, custom, true);
        }
    }

    private void addThemeCardGrid(LinearLayout parent, List<ThemeModel> items, boolean removable) {
        for (int i = 0; i < items.size(); i += 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.addView(makeThemeCard(items.get(i), removable),
                    new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            View gap = new View(this);
            row.addView(gap, new LinearLayout.LayoutParams(dp(10), 1));
            if (i + 1 < items.size()) {
                row.addView(makeThemeCard(items.get(i + 1), removable),
                        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            } else {
                View spacer = new View(this);
                row.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));
            }
            parent.addView(row);
            addSpace(parent, 10);
        }
    }

    private View makeThemeCard(ThemeModel theme, boolean removable) {
        boolean isActive = theme.id.equals(activeTheme.id);
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(roundRect(activeTheme.cardColor(), dp(20),
                isActive ? activeTheme.primaryColor() : activeTheme.borderColor(), isActive ? dp(2) : dp(1)));
        card.setClipToOutline(true);

        // Mini wallpaper preview generated at crisp small size
        FrameLayout previewWrap = new FrameLayout(this);
        previewWrap.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(130)));
        ImageView wallImg = new ImageView(this);
        wallImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        Bitmap mini = WallpaperGenerator.generate(theme, 260, 260);
        wallImg.setImageBitmap(mini);
        previewWrap.addView(wallImg, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Time badge
        TextView clockBadge = makeText("10:08", 22, Typeface.BOLD, theme.textColor());
        FrameLayout.LayoutParams cbLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.START);
        cbLp.setMargins(dp(12), 0, 0, dp(10));
        previewWrap.addView(clockBadge, cbLp);

        // Palette dots
        LinearLayout dots = new LinearLayout(this);
        dots.setOrientation(LinearLayout.HORIZONTAL);
        for (int c : new int[]{theme.primaryColor(), theme.secondaryColor(), theme.accentColor()}) {
            View d = new View(this);
            d.setBackground(roundRect(c, dp(8), 0x66FFFFFF, dp(1)));
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(dp(13), dp(13));
            dlp.setMarginStart(dp(3));
            dots.addView(d, dlp);
        }
        FrameLayout.LayoutParams dotLp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.END);
        dotLp.setMargins(0, 0, dp(10), dp(14));
        previewWrap.addView(dots, dotLp);

        if (isActive) {
            TextView tag = makeText("ACTIVE", 9, Typeface.BOLD, theme.onPrimaryColor());
            tag.setBackground(roundRect(theme.primaryColor(), dp(10), 0, 0));
            tag.setPadding(dp(8), dp(3), dp(8), dp(3));
            FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END);
            tlp.setMargins(0, dp(8), dp(8), 0);
            previewWrap.addView(tag, tlp);
        }

        card.addView(previewWrap);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(dp(12), dp(10), dp(12), dp(12));
        info.addView(makeText(theme.name, 14, Typeface.BOLD, activeTheme.textColor()));
        info.addView(makeText(theme.mode.toUpperCase() + " · " + theme.wallStyle,
                11, Typeface.NORMAL, activeTheme.mutedTextColor()));
        addSpace(info, 8);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        Button apply = makePillButton(isActive ? "Active" : "Apply", !isActive);
        apply.setLayoutParams(new LinearLayout.LayoutParams(0, dp(34), 1f));
        apply.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        apply.setOnClickListener(v -> {
            activeTheme = theme.copy();
            ThemeStorePrefs.saveActiveTheme(this, activeTheme);
            renderChromeColors();
            renderCurrentTab();
            showApplyDialog(activeTheme);
        });
        btnRow.addView(apply);

        if (removable) {
            View sp = new View(this);
            btnRow.addView(sp, new LinearLayout.LayoutParams(dp(6), 1));
            Button del = makePillButton("Del", false);
            del.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)));
            del.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            del.setOnClickListener(v -> {
                ThemeStorePrefs.deleteCustomTheme(this, theme.id);
                renderCurrentTab();
                toast("Deleted " + theme.name);
            });
            btnRow.addView(del);
        }
        info.addView(btnRow);
        card.addView(info);

        card.setOnClickListener(v -> {
            activeTheme = theme.copy();
            ThemeStorePrefs.saveActiveTheme(this, activeTheme);
            renderChromeColors();
            renderCurrentTab();
            showApplyDialog(activeTheme);
        });
        return card;
    }

    // ==================== TAB 2: CUSTOM THEME STUDIO ====================
    private void buildStudioTab(LinearLayout body) {
        studioPreview = new PixelLauncherPreviewView(this);
        studioPreview.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(360)));
        studioPreview.updateState(this, activeTheme);
        body.addView(studioPreview);
        addSpace(body, 10);

        LinearLayout form = makeCard(dp(24));
        form.addView(makeText("Custom Theme Studio", 17, Typeface.BOLD, activeTheme.textColor()));
        form.addView(makeText("Changes live-preview on the Pixel 10a screen above.", 12, Typeface.NORMAL, activeTheme.mutedTextColor()));
        addSpace(form, 12);

        // Theme Name
        form.addView(makeText("Theme Name", 12, Typeface.BOLD, activeTheme.textColor()));
        addSpace(form, 4);
        EditText nameInput = new EditText(this);
        nameInput.setText(activeTheme.name);
        nameInput.setTextColor(activeTheme.textColor());
        nameInput.setHintTextColor(activeTheme.mutedTextColor());
        nameInput.setBackground(roundRect(activeTheme.surfaceColor(), dp(14), activeTheme.borderColor(), dp(1)));
        nameInput.setPadding(dp(12), dp(10), dp(12), dp(10));
        form.addView(nameInput);
        addSpace(form, 12);

        // Surface mode
        form.addView(makeText("Surface Mode", 12, Typeface.BOLD, activeTheme.textColor()));
        addSpace(form, 6);
        LinearLayout modeRow = new LinearLayout(this);
        modeRow.setOrientation(LinearLayout.HORIZONTAL);
        for (String m : new String[]{"light", "dark", "amoled"}) {
            boolean sel = m.equals(activeTheme.mode);
            TextView ch = makeChip(m.toUpperCase(), sel);
            ch.setOnClickListener(v -> {
                activeTheme.name = readName(nameInput);
                activeTheme.mode = m;
                ThemeStorePrefs.saveActiveTheme(this, activeTheme);
                renderChromeColors();
                renderCurrentTab();
            });
            modeRow.addView(ch);
        }
        form.addView(modeRow);
        addSpace(form, 12);

        // Seed palettes
        form.addView(makeText("Quick Material You Palettes", 12, Typeface.BOLD, activeTheme.textColor()));
        addSpace(form, 6);
        HorizontalScrollView seedScroll = new HorizontalScrollView(this);
        seedScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout seedRow = new LinearLayout(this);
        seedRow.setOrientation(LinearLayout.HORIZONTAL);
        for (String[] pal : SEED_PALETTES) {
            LinearLayout sw = new LinearLayout(this);
            sw.setOrientation(LinearLayout.HORIZONTAL);
            sw.setGravity(Gravity.CENTER_VERTICAL);
            sw.setPadding(dp(10), dp(7), dp(12), dp(7));
            sw.setBackground(roundRect(activeTheme.surfaceColor(), dp(18), activeTheme.borderColor(), dp(1)));
            LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            slp.setMarginEnd(dp(8));
            sw.setLayoutParams(slp);

            View dot = new View(this);
            dot.setBackground(roundRect(Color.parseColor(pal[1]), dp(10), 0, 0));
            sw.addView(dot, new LinearLayout.LayoutParams(dp(14), dp(14)));
            View sp = new View(this);
            sw.addView(sp, new LinearLayout.LayoutParams(dp(6), 1));
            sw.addView(makeText(pal[0], 12, Typeface.BOLD, activeTheme.textColor()));
            sw.setOnClickListener(v -> {
                activeTheme.name = readName(nameInput);
                activeTheme.primary = pal[1];
                activeTheme.secondary = pal[2];
                activeTheme.accent = pal[3];
                ThemeStorePrefs.saveActiveTheme(this, activeTheme);
                renderChromeColors();
                renderCurrentTab();
            });
            seedRow.addView(sw);
        }
        seedScroll.addView(seedRow);
        form.addView(seedScroll);
        addSpace(form, 12);

        // Custom Hex Color buttons
        LinearLayout colorRow = new LinearLayout(this);
        colorRow.setOrientation(LinearLayout.HORIZONTAL);
        colorRow.addView(makeColorPickerButton("Primary", activeTheme.primary, hex -> {
            activeTheme.name = readName(nameInput);
            activeTheme.primary = hex;
            ThemeStorePrefs.saveActiveTheme(this, activeTheme);
            renderChromeColors();
            renderCurrentTab();
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        addHSpace(colorRow, 6);
        colorRow.addView(makeColorPickerButton("Secondary", activeTheme.secondary, hex -> {
            activeTheme.name = readName(nameInput);
            activeTheme.secondary = hex;
            ThemeStorePrefs.saveActiveTheme(this, activeTheme);
            renderChromeColors();
            renderCurrentTab();
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        addHSpace(colorRow, 6);
        colorRow.addView(makeColorPickerButton("Accent", activeTheme.accent, hex -> {
            activeTheme.name = readName(nameInput);
            activeTheme.accent = hex;
            ThemeStorePrefs.saveActiveTheme(this, activeTheme);
            renderChromeColors();
            renderCurrentTab();
        }), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        form.addView(colorRow);
        addSpace(form, 14);

        // Wallpaper style chips
        form.addView(makeText("Wallpaper Style", 12, Typeface.BOLD, activeTheme.textColor()));
        addSpace(form, 6);
        form.addView(makeChipScroller(WALL_STYLES, activeTheme.wallStyle, val -> {
            activeTheme.name = readName(nameInput);
            activeTheme.wallStyle = val;
            ThemeStorePrefs.saveActiveTheme(this, activeTheme);
            renderCurrentTab();
        }));
        addSpace(form, 12);

        // Clock style chips
        form.addView(makeText("Clock Widget Style", 12, Typeface.BOLD, activeTheme.textColor()));
        addSpace(form, 6);
        form.addView(makeChipScroller(CLOCK_STYLES, activeTheme.clockStyle, val -> {
            activeTheme.name = readName(nameInput);
            activeTheme.clockStyle = val;
            ThemeStorePrefs.saveActiveTheme(this, activeTheme);
            renderCurrentTab();
        }));
        addSpace(form, 12);

        // Icon shape chips
        form.addView(makeText("Icon Shape", 12, Typeface.BOLD, activeTheme.textColor()));
        addSpace(form, 6);
        form.addView(makeChipScroller(ICON_SHAPES, activeTheme.iconShape, val -> {
            activeTheme.name = readName(nameInput);
            activeTheme.iconShape = val;
            ThemeStorePrefs.saveActiveTheme(this, activeTheme);
            renderCurrentTab();
        }));
        addSpace(form, 14);

        // Corner radius slider
        TextView radiusLabel = makeText("Widget / Bar Corner Radius: " + activeTheme.cornerRadius + "dp", 12, Typeface.BOLD, activeTheme.textColor());
        form.addView(radiusLabel);
        SeekBar radSeek = new SeekBar(this);
        radSeek.setMax(24); // 8..32
        radSeek.setProgress(Math.max(0, activeTheme.cornerRadius - 8));
        radSeek.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                activeTheme.cornerRadius = 8 + p;
                radiusLabel.setText("Widget / Bar Corner Radius: " + activeTheme.cornerRadius + "dp");
                studioPreview.updateState(MainActivity.this, activeTheme);
            }
            @Override public void onStopTrackingTouch(SeekBar s) {
                ThemeStorePrefs.saveActiveTheme(MainActivity.this, activeTheme);
            }
        });
        form.addView(radSeek);
        addSpace(form, 8);

        // Dim slider
        TextView dimLabel = makeText("Wallpaper OLED Dim Overlay: " + activeTheme.dimPercent + "%", 12, Typeface.BOLD, activeTheme.textColor());
        form.addView(dimLabel);
        SeekBar dimSeek = new SeekBar(this);
        dimSeek.setMax(60);
        dimSeek.setProgress(activeTheme.dimPercent);
        dimSeek.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                activeTheme.dimPercent = p;
                dimLabel.setText("Wallpaper OLED Dim Overlay: " + activeTheme.dimPercent + "%");
                studioPreview.updateState(MainActivity.this, activeTheme);
            }
            @Override public void onStopTrackingTouch(SeekBar s) {
                ThemeStorePrefs.saveActiveTheme(MainActivity.this, activeTheme);
            }
        });
        form.addView(dimSeek);
        addSpace(form, 16);

        // Action buttons
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button saveBtn = makePillButton("Save Theme", false);
        saveBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 1f));
        saveBtn.setOnClickListener(v -> {
            activeTheme.name = readName(nameInput);
            ThemeModel copy = activeTheme.copy();
            copy.id = "custom-" + System.currentTimeMillis();
            ThemeStorePrefs.saveCustomTheme(this, copy);
            activeTheme = copy;
            ThemeStorePrefs.saveActiveTheme(this, activeTheme);
            toast("Saved \"" + copy.name + "\" to My Themes!");
        });
        actions.addView(saveBtn);
        addHSpace(actions, 8);
        Button applyBtn = makePillButton("Apply to Pixel", true);
        applyBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(42), 1f));
        applyBtn.setOnClickListener(v -> {
            activeTheme.name = readName(nameInput);
            ThemeStorePrefs.saveActiveTheme(this, activeTheme);
            showApplyDialog(activeTheme);
        });
        actions.addView(applyBtn);
        form.addView(actions);
        addSpace(form, 8);

        Button exportBtn = makePillButton("Export / Share Theme JSON", false);
        exportBtn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(40)));
        exportBtn.setOnClickListener(v -> {
            activeTheme.name = readName(nameInput);
            String json = activeTheme.toJson().toString();
            LauncherShortcutHelper.copyToClipboard(this, "Theme JSON", json);
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_SUBJECT, activeTheme.name + " Pixel 10a Theme");
            share.putExtra(Intent.EXTRA_TEXT, json);
            startActivity(Intent.createChooser(share, "Share Theme JSON"));
        });
        form.addView(exportBtn);

        body.addView(form);
    }

    // ==================== TAB 3: ICONS & WIDGETS ====================
    private void buildIconsTab(LinearLayout body) {
        // Palette strip
        LinearLayout palCard = makeCard(dp(22));
        palCard.addView(makeText("Material You Tonal Palette", 16, Typeface.BOLD, activeTheme.textColor()));
        palCard.addView(makeText("Tap any swatch to copy hex code.", 12, Typeface.NORMAL, activeTheme.mutedTextColor()));
        addSpace(palCard, 10);

        LinearLayout palRow = new LinearLayout(this);
        palRow.setOrientation(LinearLayout.HORIZONTAL);
        String[][] swatches = {
                {"Primary", activeTheme.primary},
                {"Secondary", activeTheme.secondary},
                {"Accent", activeTheme.accent},
                {"Surface", ThemeModel.toHex(activeTheme.surfaceColor())}
        };
        for (int i = 0; i < swatches.length; i++) {
            String[] sw = swatches[i];
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setPadding(dp(6), dp(6), dp(6), dp(8));
            item.setBackground(roundRect(activeTheme.surfaceColor(), dp(14), activeTheme.borderColor(), dp(1)));
            View box = new View(this);
            box.setBackground(roundRect(ThemeModel.parseColorSafe(sw[1], 0xFF888888), dp(10), 0, 0));
            item.addView(box, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(38)));
            addSpace(item, 5);
            item.addView(makeText(sw[0], 11, Typeface.BOLD, activeTheme.textColor()));
            item.addView(makeText(sw[1], 10, Typeface.NORMAL, activeTheme.mutedTextColor()));
            item.setOnClickListener(v -> LauncherShortcutHelper.copyToClipboard(this, sw[0] + " Hex", sw[1]));
            palRow.addView(item, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (i < swatches.length - 1) addHSpace(palRow, 6);
        }
        palCard.addView(palRow);
        body.addView(palCard);
        addSpace(body, 12);

        // Widgets Sync Card
        LinearLayout wCard = makeCard(dp(22));
        wCard.addView(makeText("Live Home Screen Widgets", 16, Typeface.BOLD, activeTheme.textColor()));
        wCard.addView(makeText("Long-press Pixel 10a Home Screen → Widgets → PixelTheme Studio to add Clock or At a Glance widgets. They automatically restyle whenever you apply a theme.",
                12, Typeface.NORMAL, activeTheme.mutedTextColor()));
        addSpace(wCard, 10);
        int op = ThemeStorePrefs.getWidgetOpacity(this);
        TextView opLabel = makeText("Widget Opacity: " + op + "%", 12, Typeface.BOLD, activeTheme.textColor());
        wCard.addView(opLabel);
        SeekBar opSeek = new SeekBar(this);
        opSeek.setMax(75); // 25..100
        opSeek.setProgress(Math.max(0, op - 25));
        opSeek.setOnSeekBarChangeListener(new SimpleSeekListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                opLabel.setText("Widget Opacity: " + (25 + p) + "%");
            }
            @Override public void onStopTrackingTouch(SeekBar s) {
                ThemeStorePrefs.setWidgetOpacity(MainActivity.this, 25 + s.getProgress());
                toast("Updated live home screen widgets!");
            }
        });
        wCard.addView(opSeek);
        body.addView(wCard);
        addSpace(body, 12);

        // Pinned Themed Shortcuts card
        LinearLayout icCard = makeCard(dp(22));
        icCard.addView(makeText("Themed Icon Shortcuts (Official Pixel Launcher)", 16, Typeface.BOLD, activeTheme.textColor()));
        icCard.addView(makeText("Non-root trick: pin any installed app with your theme's shape & colors straight onto Pixel Launcher.",
                12, Typeface.NORMAL, activeTheme.mutedTextColor()));
        addSpace(icCard, 8);

        boolean mono = ThemeStorePrefs.getBool(this, ThemeStorePrefs.KEY_THEMED_ICONS, true);
        addSwitchRow(icCard, "Monochrome Material You Tint", "Match icons to theme palette", mono, val -> {
            ThemeStorePrefs.setBool(this, ThemeStorePrefs.KEY_THEMED_ICONS, val);
            renderCurrentTab();
        });
        addSpace(icCard, 10);

        if (installedApps == null) {
            icCard.addView(makeText("Loading installed apps...", 12, Typeface.NORMAL, activeTheme.mutedTextColor()));
            loadInstalledAppsAsync();
        } else {
            int limit = Math.min(installedApps.size(), 28);
            PackageManager pm = getPackageManager();
            for (int i = 0; i < limit; i++) {
                ResolveInfo ri = installedApps.get(i);
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(4), dp(8), dp(4), dp(8));

                ImageView img = new ImageView(this);
                Drawable d = ri.loadIcon(pm);
                img.setImageBitmap(IconStyler.renderThemedAppIcon(d, activeTheme, mono, 96));
                row.addView(img, new LinearLayout.LayoutParams(dp(44), dp(44)));
                addHSpace(row, 12);

                LinearLayout txt = new LinearLayout(this);
                txt.setOrientation(LinearLayout.VERTICAL);
                txt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                String label = ri.loadLabel(pm).toString();
                txt.addView(makeText(label, 14, Typeface.BOLD, activeTheme.textColor()));
                txt.addView(makeText(ri.activityInfo.packageName, 11, Typeface.NORMAL, activeTheme.mutedTextColor()));
                row.addView(txt);

                Button pin = makePillButton("Pin", true);
                pin.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34)));
                pin.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
                pin.setOnClickListener(v -> {
                    boolean ok = IconStyler.pinThemedShortcut(this, ri, activeTheme, mono);
                    toast(ok ? "Tap 'Add' on Pixel Launcher prompt!" : "Pin shortcut not supported by current launcher.");
                });
                row.addView(pin);
                icCard.addView(row);
            }
        }
        body.addView(icCard);
    }

    private void loadInstalledAppsAsync() {
        if (loadingApps) return;
        loadingApps = true;
        executor.execute(() -> {
            PackageManager pm = getPackageManager();
            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_LAUNCHER);
            List<ResolveInfo> list = pm.queryIntentActivities(intent, 0);
            List<ResolveInfo> filtered = new ArrayList<>();
            for (ResolveInfo ri : list) {
                if (!ri.activityInfo.packageName.equals(getPackageName())) {
                    filtered.add(ri);
                }
            }
            Collections.sort(filtered, Comparator.comparing(a -> a.loadLabel(pm).toString().toLowerCase()));
            mainHandler.post(() -> {
                installedApps = filtered;
                loadingApps = false;
                if ("icons".equals(currentTab)) renderCurrentTab();
            });
        });
    }

    // ==================== TAB 4: PIXEL LAUNCHER SETTINGS ====================
    private void buildLauncherTab(LinearLayout body) {
        String currentLauncher = LauncherShortcutHelper.getCurrentLauncherPackage(this);
        LinearLayout statusCard = makeCard(dp(22));
        statusCard.addView(makeText("Detected Home Launcher", 11, Typeface.BOLD, activeTheme.primaryColor()));
        statusCard.addView(makeText(currentLauncher.contains("nexuslauncher")
                ? "Google Pixel Launcher (Official)"
                : currentLauncher, 16, Typeface.BOLD, activeTheme.textColor()));
        statusCard.addView(makeText("Target device profile: Pixel 10a · 1080×2424 · 20:9 pOLED",
                12, Typeface.NORMAL, activeTheme.mutedTextColor()));
        body.addView(statusCard);
        addSpace(body, 12);

        // Direct Official Pixel Settings Hub
        LinearLayout hub = makeCard(dp(22));
        hub.addView(makeText("Official Pixel Launcher & System Shortcuts", 16, Typeface.BOLD, activeTheme.textColor()));
        hub.addView(makeText("Seedhe Android 16 ke official customization menus open karein.", 12, Typeface.NORMAL, activeTheme.mutedTextColor()));
        addSpace(hub, 10);

        addSettingActionRow(hub, "Wallpaper & Style", "Monet palette, Color contrast & Themed icons",
                () -> LauncherShortcutHelper.openWallpaperAndStyle(this));
        addSettingActionRow(hub, "Pixel Launcher Home Settings", "App grid, At a Glance, App suggestions",
                () -> LauncherShortcutHelper.openPixelLauncherSettings(this));
        addSettingActionRow(hub, "Display & Touch", "Refresh rate (120Hz), Dark theme, Display size",
                () -> LauncherShortcutHelper.openDisplaySettings(this));
        addSettingActionRow(hub, "Night Display & Colors", "Color warmth & OLED comfort schedule",
                () -> LauncherShortcutHelper.openDarkThemeSettings(this));
        addSettingActionRow(hub, "Accessibility & Contrast", "Text bold, High contrast, Animation reduce",
                () -> LauncherShortcutHelper.openAccessibility(this));
        addSettingActionRow(hub, "Search & AI Mode Settings", "Pixel search bar & smart suggestions",
                () -> LauncherShortcutHelper.openSearchSettings(this));
        addSettingActionRow(hub, "Notification Dots", "Control unread badges on launcher icons",
                () -> LauncherShortcutHelper.openNotificationSettings(this));
        addSettingActionRow(hub, "Default Home App", "Switch between Pixel Launcher & others",
                () -> LauncherShortcutHelper.openDefaultHome(this));
        addSettingActionRow(hub, "Developer Options", "Window & transition animation speed",
                () -> LauncherShortcutHelper.openDeveloperOptions(this));
        body.addView(hub);
        addSpace(body, 12);

        // Live Preview Interface Settings
        LinearLayout prefCard = makeCard(dp(22));
        prefCard.addView(makeText("Theme Studio & Widget Interface Controls", 16, Typeface.BOLD, activeTheme.textColor()));
        prefCard.addView(makeText("Controls live Pixel 10a preview & your real PixelTheme widgets.", 12, Typeface.NORMAL, activeTheme.mutedTextColor()));
        addSpace(prefCard, 10);

        prefCard.addView(makeText("Preview App Grid Layout", 12, Typeface.BOLD, activeTheme.textColor()));
        addSpace(prefCard, 6);
        String activeGrid = ThemeStorePrefs.getGrid(this);
        prefCard.addView(makeChipScroller(GRID_OPTIONS, activeGrid, val -> {
            ThemeStorePrefs.setGrid(this, val);
            renderCurrentTab();
        }));
        addSpace(prefCard, 10);

        addSwitchRow(prefCard, "Themed Icons (Monet)", "Sync icon palette to active theme",
                ThemeStorePrefs.getBool(this, ThemeStorePrefs.KEY_THEMED_ICONS, true),
                v -> ThemeStorePrefs.setBool(this, ThemeStorePrefs.KEY_THEMED_ICONS, v));
        addSwitchRow(prefCard, "At a Glance Header", "Show date row in preview",
                ThemeStorePrefs.getBool(this, ThemeStorePrefs.KEY_GLANCE, true),
                v -> ThemeStorePrefs.setBool(this, ThemeStorePrefs.KEY_GLANCE, v));
        addSwitchRow(prefCard, "Show Battery %", "Display live battery in Glance widget",
                ThemeStorePrefs.getBool(this, ThemeStorePrefs.KEY_BATTERY, true),
                v -> ThemeStorePrefs.setBool(this, ThemeStorePrefs.KEY_BATTERY, v));
        addSwitchRow(prefCard, "Bottom Search Bar", "Show Google Search pill",
                ThemeStorePrefs.getBool(this, ThemeStorePrefs.KEY_SEARCH_BAR, true),
                v -> ThemeStorePrefs.setBool(this, ThemeStorePrefs.KEY_SEARCH_BAR, v));
        addSwitchRow(prefCard, "AI Mode Shortcut", "Show sparkle shortcut in search bar",
                ThemeStorePrefs.getBool(this, ThemeStorePrefs.KEY_AI_MODE, true),
                v -> ThemeStorePrefs.setBool(this, ThemeStorePrefs.KEY_AI_MODE, v));
        addSwitchRow(prefCard, "App Icon Labels", "Show names under icons",
                ThemeStorePrefs.getBool(this, ThemeStorePrefs.KEY_LABELS, true),
                v -> ThemeStorePrefs.setBool(this, ThemeStorePrefs.KEY_LABELS, v));
        addSwitchRow(prefCard, "Notification Dots", "Show unread indicator dots",
                ThemeStorePrefs.getBool(this, ThemeStorePrefs.KEY_DOTS, true),
                v -> ThemeStorePrefs.setBool(this, ThemeStorePrefs.KEY_DOTS, v));
        addSwitchRow(prefCard, "Glass Dock Pill", "Translucent rounded dock backdrop",
                ThemeStorePrefs.getBool(this, ThemeStorePrefs.KEY_DOCK_PILL, true),
                v -> ThemeStorePrefs.setBool(this, ThemeStorePrefs.KEY_DOCK_PILL, v));
        body.addView(prefCard);
        addSpace(body, 12);

        // Compatibility Honesty Note
        LinearLayout note = makeCard(dp(22));
        note.addView(makeText("Stock Pixel 10a Compatibility Note", 15, Typeface.BOLD, activeTheme.textColor()));
        addSpace(note, 4);
        note.addView(makeText(
                "• Direct Apply (no root): 1080×2424 Wallpaper (Home / Lock / Both), Material You color trigger, theme-synced Home Screen Widgets, and Pinned Themed App Icon Shortcuts.\n" +
                "• Official Pixel Menu: Grid layout, system Themed Icons toggle, Contrast, and Search AI Mode are restricted by Android security to Google's official Wallpaper & Style / Home Settings.",
                12, Typeface.NORMAL, activeTheme.mutedTextColor()));
        body.addView(note);
        addSpace(body, 12);

        // Power-User ADB Commands
        LinearLayout adbCard = makeCard(dp(22));
        adbCard.addView(makeText("Power-User ADB Commands (Optional)", 15, Typeface.BOLD, activeTheme.textColor()));
        adbCard.addView(makeText("Tap Copy to use via Shizuku or computer ADB.", 12, Typeface.NORMAL, activeTheme.mutedTextColor()));
        addSpace(adbCard, 8);
        for (String[] pair : ADB_COMMANDS) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(10), dp(10), dp(10), dp(10));
            row.setBackground(roundRect(activeTheme.surfaceColor(), dp(14), activeTheme.borderColor(), dp(1)));
            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            left.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            left.addView(makeText(pair[0], 12, Typeface.BOLD, activeTheme.textColor()));
            TextView code = makeText(pair[1], 10, Typeface.NORMAL, activeTheme.mutedTextColor());
            code.setTypeface(Typeface.MONOSPACE);
            left.addView(code);
            row.addView(left);
            addHSpace(row, 8);
            Button cp = makePillButton("Copy", false);
            cp.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            cp.setOnClickListener(v -> LauncherShortcutHelper.copyToClipboard(this, pair[0], pair[1]));
            row.addView(cp);
            adbCard.addView(row);
            addSpace(adbCard, 8);
        }
        body.addView(adbCard);
    }

    // ==================== DIALOGS ====================
    private void showApplyDialog(ThemeModel theme) {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(dp(20), dp(16), dp(20), dp(12));
        wrap.setBackgroundColor(activeTheme.cardColor());

        PixelLauncherPreviewView preview = new PixelLauncherPreviewView(this);
        preview.updateState(this, theme);
        wrap.addView(preview, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(290)));
        addSpace(wrap, 10);

        TextView desc = makeText("Applying \"" + theme.name + "\" sets a 1080×2424 Pixel 10a wallpaper to trigger Android 16 Monet colors and syncs your home screen widgets.",
                12, Typeface.NORMAL, activeTheme.mutedTextColor());
        wrap.addView(desc);
        addSpace(wrap, 12);

        AlertDialog dialog = new AlertDialog.Builder(this).setView(wrap).create();

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        Button homeBtn = makePillButton("Home Screen", true);
        homeBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(40), 1f));
        homeBtn.setOnClickListener(v -> applyWallpaper(theme, WallpaperManager.FLAG_SYSTEM, "Home Screen", dialog));
        row1.addView(homeBtn);
        addHSpace(row1, 8);
        Button bothBtn = makePillButton("Home & Lock", true);
        bothBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(40), 1f));
        bothBtn.setOnClickListener(v -> applyWallpaper(theme,
                WallpaperManager.FLAG_SYSTEM | WallpaperManager.FLAG_LOCK, "Home & Lock Screen", dialog));
        row1.addView(bothBtn);
        wrap.addView(row1);
        addSpace(wrap, 8);

        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        Button lockBtn = makePillButton("Lock Screen", false);
        lockBtn.setLayoutParams(new LinearLayout.LayoutParams(0, dp(38), 1f));
        lockBtn.setOnClickListener(v -> applyWallpaper(theme, WallpaperManager.FLAG_LOCK, "Lock Screen", dialog));
        row2.addView(lockBtn);
        addHSpace(row2, 8);
        Button savePng = makePillButton("Save PNG", false);
        savePng.setLayoutParams(new LinearLayout.LayoutParams(0, dp(38), 1f));
        savePng.setOnClickListener(v -> executor.execute(() -> {
            try {
                Uri uri = WallpaperGenerator.saveToGallery(this, theme);
                mainHandler.post(() -> toast("Saved 1080×2424 PNG to Pictures/PixelThemeStudio!"));
            } catch (Exception e) {
                mainHandler.post(() -> toast("Save failed: " + e.getMessage()));
            }
        }));
        row2.addView(savePng);
        wrap.addView(row2);
        addSpace(wrap, 8);

        Button styleBtn = makePillButton("Open Pixel Wallpaper & Style", false);
        styleBtn.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(38)));
        styleBtn.setOnClickListener(v -> {
            dialog.dismiss();
            LauncherShortcutHelper.openWallpaperAndStyle(this);
        });
        wrap.addView(styleBtn);

        dialog.show();
    }

    private void applyWallpaper(ThemeModel theme, int flags, String targetLabel, AlertDialog dialog) {
        toast("Generating 1080×2424 wallpaper...");
        executor.execute(() -> {
            try {
                WallpaperGenerator.applyToPixelLauncher(this, theme, flags);
                ThemeStorePrefs.saveActiveTheme(this, theme);
                mainHandler.post(() -> {
                    dialog.dismiss();
                    renderChromeColors();
                    renderCurrentTab();
                    toast("Applied \"" + theme.name + "\" to " + targetLabel + "!");
                });
            } catch (Exception e) {
                mainHandler.post(() -> toast("Error applying wallpaper: " + e.getMessage()));
            }
        });
    }

    private void showImportJsonDialog() {
        EditText input = new EditText(this);
        input.setHint("Paste theme JSON here...");
        input.setMinLines(4);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        int pad = dp(18);
        input.setPadding(pad, pad, pad, pad);
        new AlertDialog.Builder(this)
                .setTitle("Import Theme JSON")
                .setView(input)
                .setPositiveButton("Import", (d, w) -> {
                    try {
                        JSONObject raw = new JSONObject(input.getText().toString().trim());
                        JSONObject tObj = raw.has("theme") ? raw.getJSONObject("theme") : raw;
                        ThemeModel imported = ThemeModel.fromJson(tObj);
                        imported.id = "custom-" + System.currentTimeMillis();
                        ThemeStorePrefs.saveCustomTheme(this, imported);
                        activeTheme = imported;
                        ThemeStorePrefs.saveActiveTheme(this, activeTheme);
                        renderChromeColors();
                        renderCurrentTab();
                        toast("Imported \"" + imported.name + "\"!");
                    } catch (Exception e) {
                        toast("Invalid JSON format.");
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private View makeColorPickerButton(String label, String hex, StringCallback onPicked) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(10), dp(10), dp(10), dp(10));
        box.setBackground(roundRect(activeTheme.surfaceColor(), dp(14), activeTheme.borderColor(), dp(1)));
        View swatch = new View(this);
        swatch.setBackground(roundRect(ThemeModel.parseColorSafe(hex, 0xFF888888), dp(8), 0x44FFFFFF, dp(1)));
        box.addView(swatch, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(26)));
        addSpace(box, 5);
        box.addView(makeText(label, 11, Typeface.BOLD, activeTheme.textColor()));
        box.addView(makeText(hex, 10, Typeface.NORMAL, activeTheme.mutedTextColor()));
        box.setOnClickListener(v -> showHexDialog(label, hex, onPicked));
        return box;
    }

    private void showHexDialog(String label, String currentHex, StringCallback onPicked) {
        EditText edit = new EditText(this);
        edit.setText(currentHex);
        edit.setHint("#B8A4FF");
        edit.setSingleLine(true);
        edit.setPadding(dp(18), dp(14), dp(18), dp(14));
        new AlertDialog.Builder(this)
                .setTitle("Set " + label + " Color (Hex)")
                .setView(edit)
                .setPositiveButton("Apply", (d, w) -> {
                    String val = edit.getText().toString().trim();
                    if (!val.startsWith("#")) val = "#" + val;
                    try {
                        Color.parseColor(val);
                        onPicked.call(val.toUpperCase());
                    } catch (Exception e) {
                        toast("Enter a valid hex like #64B5F6");
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ==================== UI HELPERS ====================
    private LinearLayout makeCard(int radiusDp) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(15), dp(16), dp(15));
        card.setBackground(roundRect(activeTheme.cardColor(), radiusDp, activeTheme.borderColor(), dp(1)));
        return card;
    }

    private TextView makeText(String s, int sp, int style, int color) {
        TextView tv = new TextView(this);
        tv.setText(s);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTypeface(Typeface.create(Typeface.DEFAULT, style));
        tv.setTextColor(color);
        return tv;
    }

    private Button makePillButton(String label, boolean primary) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        b.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        b.setPadding(dp(16), 0, dp(16), 0);
        b.setMinHeight(dp(36));
        b.setMinimumHeight(dp(36));
        b.setStateListAnimator(null);
        if (primary) {
            b.setTextColor(activeTheme.onPrimaryColor());
            b.setBackground(roundRect(activeTheme.primaryColor(), dp(20), 0, 0));
        } else {
            b.setTextColor(activeTheme.textColor());
            b.setBackground(roundRect(activeTheme.surfaceColor(), dp(20), activeTheme.borderColor(), dp(1)));
        }
        return b;
    }

    private TextView makeChip(String label, boolean selected) {
        TextView tv = makeText(label, 12, Typeface.BOLD,
                selected ? activeTheme.onPrimaryColor() : activeTheme.textColor());
        tv.setPadding(dp(14), dp(8), dp(14), dp(8));
        tv.setBackground(roundRect(
                selected ? activeTheme.primaryColor() : activeTheme.cardColor(),
                dp(18),
                selected ? 0 : activeTheme.borderColor(),
                selected ? 0 : dp(1)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMarginEnd(dp(8));
        tv.setLayoutParams(lp);
        return tv;
    }

    private View makeChipScroller(String[] values, String current, StringCallback onSelect) {
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (String v : values) {
            String cap = v.substring(0, 1).toUpperCase() + v.substring(1);
            TextView ch = makeChip(cap, v.equalsIgnoreCase(current));
            ch.setOnClickListener(view -> onSelect.call(v));
            row.addView(ch);
        }
        scroll.addView(row);
        return scroll;
    }

    private void addSettingActionRow(LinearLayout parent, String title, String subtitle, Runnable action) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(12), dp(12), dp(12));
        row.setBackground(roundRect(activeTheme.surfaceColor(), dp(16), activeTheme.borderColor(), dp(1)));

        LinearLayout txt = new LinearLayout(this);
        txt.setOrientation(LinearLayout.VERTICAL);
        txt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        txt.addView(makeText(title, 13, Typeface.BOLD, activeTheme.textColor()));
        txt.addView(makeText(subtitle, 11, Typeface.NORMAL, activeTheme.mutedTextColor()));
        row.addView(txt);
        row.addView(makeText("Open →", 12, Typeface.BOLD, activeTheme.primaryColor()));
        row.setOnClickListener(v -> action.run());
        parent.addView(row);
        addSpace(parent, 8);
    }

    private void addSwitchRow(LinearLayout parent, String title, String subtitle, boolean checked, BoolCallback cb) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(4), dp(8), dp(4), dp(8));

        LinearLayout txt = new LinearLayout(this);
        txt.setOrientation(LinearLayout.VERTICAL);
        txt.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        txt.addView(makeText(title, 13, Typeface.BOLD, activeTheme.textColor()));
        txt.addView(makeText(subtitle, 11, Typeface.NORMAL, activeTheme.mutedTextColor()));
        row.addView(txt);

        Switch sw = new Switch(this);
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener((b, isChecked) -> cb.call(isChecked));
        row.addView(sw);
        parent.addView(row);
    }

    private GradientDrawable roundRect(int fill, float radiusPx, int strokeColor, int strokePx) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(radiusPx);
        if (strokePx > 0 && strokeColor != 0) d.setStroke(strokePx, strokeColor);
        return d;
    }

    private String readName(EditText et) {
        String s = et.getText().toString().trim();
        return s.isEmpty() ? "My Pixel Theme" : s;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void addSpace(LinearLayout parent, int hDp) {
        View v = new View(this);
        parent.addView(v, new LinearLayout.LayoutParams(1, dp(hDp)));
    }

    private void addHSpace(LinearLayout parent, int wDp) {
        View v = new View(this);
        parent.addView(v, new LinearLayout.LayoutParams(dp(wDp), 1));
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private interface StringCallback { void call(String value); }
    private interface BoolCallback { void call(boolean value); }

    private abstract static class SimpleSeekListener implements SeekBar.OnSeekBarChangeListener {
        @Override public void onStartTrackingTouch(SeekBar seekBar) {}
        @Override public void onStopTrackingTouch(SeekBar seekBar) {}
    }
}
