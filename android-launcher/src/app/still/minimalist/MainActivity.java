package app.still.minimalist;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.AlarmClock;
import android.provider.MediaStore;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Still — Minimalist Dark Android Launcher.
 * Shows only the essentials: time, date, battery, connectivity, next alarm,
 * optional Do Not Disturb flag, focus note, and text-only pinned apps.
 */
public class MainActivity extends Activity {

    private static class AppEntry {
        final String label;
        final String packageName;

        AppEntry(String label, String packageName) {
            this.label = label;
            this.packageName = packageName;
        }
    }

    private ThemePrefs prefs;
    private Handler handler;
    private final Runnable clockTicker = new Runnable() {
        @Override
        public void run() {
            updateClockAndDetails();
            long delay = prefs.isShowSeconds() ? 1000L : (60_000L - (System.currentTimeMillis() % 60_000L));
            handler.postDelayed(this, Math.max(500L, delay));
        }
    };

    private FrameLayout rootContainer;
    private LinearLayout homeView;
    private LinearLayout drawerView;
    private ScrollView settingsView;
    private LinearLayout headerContainer;
    private LinearLayout favoritesContainer;
    private LinearLayout settingsRows;
    private View dividerTop;

    private TextView tvClock;
    private TextView tvSeconds;
    private TextView tvDate;
    private TextView tvStatusDetails;
    private TextView tvNote;
    private TextView tvDrawerEmpty;
    private EditText etSearch;
    private ListView lvApps;

    private final List<AppEntry> allApps = new ArrayList<>();
    private final List<AppEntry> filteredApps = new ArrayList<>();
    private ArrayAdapter<AppEntry> drawerAdapter;

    private int batteryPct = -1;
    private boolean batteryCharging = false;

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            if (level >= 0 && scale > 0) {
                batteryPct = Math.round((level * 100f) / scale);
            }
            batteryCharging = (status == BatteryManager.BATTERY_STATUS_CHARGING
                    || status == BatteryManager.BATTERY_STATUS_FULL);
            updateClockAndDetails();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new ThemePrefs(this);
        handler = new Handler(Looper.getMainLooper());

        setContentView(R.layout.activity_main);
        bindViews();
        configureDarkSystemBars();
        setupListeners();
        loadInstalledApps();
        ensureDefaultFavorites();
        applyTheme();
        renderFavorites();
        buildSettingsRows();
        updateClockAndDetails();
    }

    private void bindViews() {
        rootContainer = findViewById(R.id.root_container);
        homeView = findViewById(R.id.home_view);
        drawerView = findViewById(R.id.drawer_view);
        settingsView = findViewById(R.id.settings_view);
        headerContainer = findViewById(R.id.header_container);
        favoritesContainer = findViewById(R.id.favorites_container);
        settingsRows = findViewById(R.id.settings_rows);
        dividerTop = findViewById(R.id.divider_top);

        tvClock = findViewById(R.id.tv_clock);
        tvSeconds = findViewById(R.id.tv_seconds);
        tvDate = findViewById(R.id.tv_date);
        tvStatusDetails = findViewById(R.id.tv_status_details);
        tvNote = findViewById(R.id.tv_note);
        tvDrawerEmpty = findViewById(R.id.tv_drawer_empty);
        etSearch = findViewById(R.id.et_search);
        lvApps = findViewById(R.id.lv_apps);
    }

    private void configureDarkSystemBars() {
        Window window = getWindow();
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        int bg = prefs.getBackgroundColor();
        if (Build.VERSION.SDK_INT < 35) {
            window.setStatusBarColor(bg);
            window.setNavigationBarColor(bg);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && Build.VERSION.SDK_INT < 30) {
            View decor = window.getDecorView();
            decor.setSystemUiVisibility(decor.getSystemUiVisibility()
                    & ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
        // Apply system bar insets cleanly on Android 15+ edge-to-edge and OEM skins
        rootContainer.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                android.graphics.Insets sys = insets.getInsets(
                        android.view.WindowInsets.Type.systemBars()
                                | android.view.WindowInsets.Type.displayCutout());
                v.setPadding(sys.left, sys.top, sys.right, sys.bottom);
            } else {
                v.setPadding(
                        insets.getSystemWindowInsetLeft(),
                        insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(),
                        insets.getSystemWindowInsetBottom());
            }
            return insets;
        });
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (drawerView != null && settingsView != null && homeView != null) {
            showHome();
        }
    }

    private void setupListeners() {
        tvClock.setOnClickListener(v -> launchIntentSafe(new Intent(AlarmClock.ACTION_SHOW_ALARMS)));
        tvDate.setOnClickListener(v -> launchIntentSafe(Intent.makeMainSelectorActivity(
                Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)));
        tvNote.setOnClickListener(v -> promptEditNote());

        findViewById(R.id.btn_open_drawer).setOnClickListener(v -> showDrawer());
        findViewById(R.id.btn_drawer_back).setOnClickListener(v -> showHome());
        findViewById(R.id.btn_open_settings).setOnClickListener(v -> showSettings());
        findViewById(R.id.btn_settings_back).setOnClickListener(v -> showHome());
        findViewById(R.id.btn_open_camera_quick).setOnClickListener(v ->
                launchIntentSafe(new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)));

        drawerAdapter = new ArrayAdapter<AppEntry>(this, android.R.layout.simple_list_item_1, filteredApps) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                TextView tv = (TextView) (convertView != null ? convertView : new TextView(getContext()));
                AppEntry entry = filteredApps.get(position);
                boolean pinned = prefs.getFavorites().contains(entry.packageName);
                tv.setText(pinned ? entry.label + "  •" : entry.label);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
                tv.setTextColor(pinned ? prefs.getAccentColor() : Color.parseColor("#F4F4F0"));
                tv.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
                int padV = dp(13);
                tv.setPadding(0, padV, 0, padV);
                return tv;
            }
        };
        lvApps.setAdapter(drawerAdapter);

        lvApps.setOnItemClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < filteredApps.size()) {
                launchApp(filteredApps.get(position).packageName);
            }
        });

        lvApps.setOnItemLongClickListener((parent, view, position, id) -> {
            if (position >= 0 && position < filteredApps.size()) {
                toggleFavorite(filteredApps.get(position));
                return true;
            }
            return false;
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterApps(s == null ? "" : s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        IntentFilter filter = new IntentFilter(Intent.ACTION_BATTERY_CHANGED);
        Intent sticky;
        if (Build.VERSION.SDK_INT >= 33) {
            sticky = registerReceiver(batteryReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            sticky = registerReceiver(batteryReceiver, filter);
        }
        if (sticky != null) {
            batteryReceiver.onReceive(this, sticky);
        }
        loadInstalledApps();
        renderFavorites();
        applyTheme();
        handler.removeCallbacks(clockTicker);
        handler.post(clockTicker);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(clockTicker);
        try {
            unregisterReceiver(batteryReceiver);
        } catch (IllegalArgumentException ignored) {
            // Already unregistered
        }
    }

    @Override
    public void onBackPressed() {
        if (drawerView.getVisibility() == View.VISIBLE || settingsView.getVisibility() == View.VISIBLE) {
            showHome();
        }
    }

    private void showHome() {
        hideKeyboard();
        drawerView.setVisibility(View.GONE);
        settingsView.setVisibility(View.GONE);
        homeView.setVisibility(View.VISIBLE);
        renderFavorites();
        updateClockAndDetails();
    }

    private void showDrawer() {
        etSearch.setText("");
        filterApps("");
        homeView.setVisibility(View.GONE);
        settingsView.setVisibility(View.GONE);
        drawerView.setVisibility(View.VISIBLE);
    }

    private void showSettings() {
        hideKeyboard();
        buildSettingsRows();
        homeView.setVisibility(View.GONE);
        drawerView.setVisibility(View.GONE);
        settingsView.setVisibility(View.VISIBLE);
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null && getCurrentFocus() != null) {
            imm.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
        }
    }

    private void applyTheme() {
        int bg = prefs.getBackgroundColor();
        int border = prefs.getBorderColor();
        int accent = prefs.getAccentColor();

        rootContainer.setBackgroundColor(bg);
        if (Build.VERSION.SDK_INT < 35) {
            getWindow().setStatusBarColor(bg);
            getWindow().setNavigationBarColor(bg);
        }
        dividerTop.setBackgroundColor(border);

        tvClock.setTextColor(accent);
        int gravity = prefs.isCentered() ? Gravity.CENTER_HORIZONTAL : Gravity.START;
        headerContainer.setGravity(gravity);
        favoritesContainer.setGravity(gravity);

        tvNote.setText(prefs.getNoteText());
        tvNote.setVisibility(prefs.isShowNote() ? View.VISIBLE : View.GONE);
        tvSeconds.setVisibility(prefs.isShowSeconds() ? View.VISIBLE : View.GONE);
        drawerAdapter.notifyDataSetChanged();
    }

    private void updateClockAndDetails() {
        Date now = new Date();
        SimpleDateFormat timeFmt = new SimpleDateFormat(
                prefs.isUse24h() ? "HH:mm" : "h:mm", Locale.getDefault());
        SimpleDateFormat secFmt = new SimpleDateFormat("ss", Locale.getDefault());
        SimpleDateFormat dateFmt = new SimpleDateFormat("EEEE, d MMMM", Locale.getDefault());

        tvClock.setText(timeFmt.format(now));
        tvSeconds.setText(secFmt.format(now));
        tvDate.setText(dateFmt.format(now));

        List<String> parts = new ArrayList<>();

        if (prefs.isShowBattery() && batteryPct >= 0) {
            String batt = batteryPct + "%" + (batteryCharging ? " charging" : "");
            parts.add(batt);
        }

        if (prefs.isShowNetwork()) {
            parts.add(getNetworkLabel());
        }

        if (isDndEnabled()) {
            parts.add("DND");
        }

        if (prefs.isShowAlarm()) {
            parts.add(getNextAlarmLabel());
        }

        if (parts.isEmpty()) {
            tvStatusDetails.setVisibility(View.GONE);
        } else {
            tvStatusDetails.setVisibility(View.VISIBLE);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < parts.size(); i++) {
                if (i > 0) sb.append("  ·  ");
                sb.append(parts.get(i));
            }
            tvStatusDetails.setText(sb.toString());
            int statusColor = Color.parseColor("#767672");
            if (prefs.isShowBattery() && batteryPct > 0 && batteryPct <= 15 && !batteryCharging) {
                statusColor = Color.parseColor("#C97A74");
            } else if (batteryCharging && prefs.isShowBattery()) {
                statusColor = Color.parseColor("#8FA891");
            }
            tvStatusDetails.setTextColor(statusColor);
        }
    }

    private String getNetworkLabel() {
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return "Offline";
            Network active = cm.getActiveNetwork();
            if (active == null) return "Offline";
            NetworkCapabilities caps = cm.getNetworkCapabilities(active);
            if (caps == null) return "Offline";
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return "Wi-Fi";
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) return "Mobile";
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) return "Ethernet";
            return "Online";
        } catch (SecurityException e) {
            return "Online";
        }
    }

    private boolean isDndEnabled() {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return false;
            int filter = nm.getCurrentInterruptionFilter();
            return filter != NotificationManager.INTERRUPTION_FILTER_ALL
                    && filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN;
        } catch (Exception e) {
            return false;
        }
    }

    private String getNextAlarmLabel() {
        AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (am == null) return getString(R.string.no_alarm);
        AlarmManager.AlarmClockInfo info = am.getNextAlarmClock();
        if (info == null) return getString(R.string.no_alarm);
        SimpleDateFormat fmt = new SimpleDateFormat(
                prefs.isUse24h() ? "EEE HH:mm" : "EEE h:mm a", Locale.getDefault());
        return "Alarm " + fmt.format(new Date(info.getTriggerTime()));
    }

    private void loadInstalledApps() {
        allApps.clear();
        PackageManager pm = getPackageManager();
        Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
        mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> resolved = pm.queryIntentActivities(mainIntent, 0);
        String selfPkg = getPackageName();
        for (ResolveInfo ri : resolved) {
            if (ri == null || ri.activityInfo == null) continue;
            String pkg = ri.activityInfo.packageName;
            if (pkg == null || selfPkg.equals(pkg)) continue;
            CharSequence label = ri.loadLabel(pm);
            allApps.add(new AppEntry(label == null ? pkg : label.toString(), pkg));
        }
        Collections.sort(allApps, new Comparator<AppEntry>() {
            @Override
            public int compare(AppEntry a, AppEntry b) {
                return a.label.compareToIgnoreCase(b.label);
            }
        });
        filterApps(etSearch.getText() == null ? "" : etSearch.getText().toString());
    }

    private void ensureDefaultFavorites() {
        if (prefs.hasStoredFavorites()) return;
        Set<String> defaults = new LinkedHashSet<>();
        for (String candidate : ThemePrefs.getDefaultFavoriteCandidates()) {
            if (defaults.size() >= 6) break;
            for (AppEntry entry : allApps) {
                if (entry.packageName.equals(candidate)) {
                    defaults.add(candidate);
                    break;
                }
            }
        }
        if (defaults.isEmpty()) {
            for (int i = 0; i < Math.min(5, allApps.size()); i++) {
                defaults.add(allApps.get(i).packageName);
            }
        }
        prefs.setFavorites(defaults);
    }

    private void renderFavorites() {
        favoritesContainer.removeAllViews();
        Set<String> favs = prefs.getFavorites();
        int gravity = prefs.isCentered() ? Gravity.CENTER_HORIZONTAL : Gravity.START;
        favoritesContainer.setGravity(gravity);

        for (String pkg : favs) {
            AppEntry match = findAppByPackage(pkg);
            if (match == null) continue;
            TextView tv = new TextView(this);
            tv.setText(match.label);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
            tv.setTextColor(Color.parseColor("#F4F4F0"));
            tv.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
            tv.setLetterSpacing(0.01f);
            tv.setPadding(0, dp(11), 0, dp(11));
            tv.setGravity(gravity);
            tv.setOnClickListener(v -> launchApp(match.packageName));
            tv.setOnLongClickListener(v -> {
                toggleFavorite(match);
                return true;
            });
            favoritesContainer.addView(tv);
        }

        if (favoritesContainer.getChildCount() == 0) {
            TextView hint = new TextView(this);
            hint.setText("Open Apps and long-press to pin favorites");
            hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            hint.setTextColor(Color.parseColor("#767672"));
            hint.setGravity(gravity);
            favoritesContainer.addView(hint);
        }
    }

    private AppEntry findAppByPackage(String pkg) {
        for (AppEntry e : allApps) {
            if (e.packageName.equals(pkg)) return e;
        }
        return null;
    }

    private void toggleFavorite(AppEntry entry) {
        Set<String> favs = prefs.getFavorites();
        if (favs.contains(entry.packageName)) {
            favs.remove(entry.packageName);
            Toast.makeText(this, "Unpinned " + entry.label, Toast.LENGTH_SHORT).show();
        } else {
            if (favs.size() >= 8) {
                Toast.makeText(this, "Keep it minimal (max 8 pinned)", Toast.LENGTH_SHORT).show();
                return;
            }
            favs.add(entry.packageName);
            Toast.makeText(this, "Pinned " + entry.label, Toast.LENGTH_SHORT).show();
        }
        prefs.setFavorites(favs);
        renderFavorites();
        drawerAdapter.notifyDataSetChanged();
    }

    private void filterApps(String query) {
        filteredApps.clear();
        String q = query.trim().toLowerCase(Locale.getDefault());
        for (AppEntry e : allApps) {
            if (q.isEmpty() || e.label.toLowerCase(Locale.getDefault()).contains(q)) {
                filteredApps.add(e);
            }
        }
        drawerAdapter.notifyDataSetChanged();
        tvDrawerEmpty.setVisibility(filteredApps.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void launchApp(String packageName) {
        Intent launch = getPackageManager().getLaunchIntentForPackage(packageName);
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(launch);
        }
    }

    private void launchIntentSafe(Intent intent) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(this, "App unavailable", Toast.LENGTH_SHORT).show();
        }
    }

    private void promptEditNote() {
        EditText input = new EditText(this);
        input.setText(prefs.getNoteText());
        input.setTextColor(Color.parseColor("#F4F4F0"));
        input.setHintTextColor(Color.parseColor("#767672"));
        input.setHint("One quiet reminder...");
        int pad = dp(20);
        input.setPadding(pad, dp(12), pad, dp(12));

        new AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
                .setTitle("Focus note")
                .setView(input)
                .setPositiveButton("Save", (d, w) -> {
                    prefs.setNoteText(input.getText().toString());
                    applyTheme();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void buildSettingsRows() {
        settingsRows.removeAllViews();

        addCycleRow("Dark surface", prefs.getSurfaceName(), () -> {
            prefs.setSurface((prefs.getSurface() + 1) % 3);
            applyTheme();
            buildSettingsRows();
        });

        addCycleRow("Accent tone", prefs.getAccentName(), () -> {
            prefs.setAccent((prefs.getAccent() + 1) % 4);
            applyTheme();
            buildSettingsRows();
        });

        addToggleRow("24-hour clock", prefs.isUse24h(), val -> {
            prefs.setUse24h(val);
            updateClockAndDetails();
        });

        addToggleRow("Show seconds", prefs.isShowSeconds(), val -> {
            prefs.setShowSeconds(val);
            applyTheme();
            updateClockAndDetails();
        });

        addToggleRow("Show battery %", prefs.isShowBattery(), val -> {
            prefs.setShowBattery(val);
            updateClockAndDetails();
        });

        addToggleRow("Show network state", prefs.isShowNetwork(), val -> {
            prefs.setShowNetwork(val);
            updateClockAndDetails();
        });

        addToggleRow("Show next alarm", prefs.isShowAlarm(), val -> {
            prefs.setShowAlarm(val);
            updateClockAndDetails();
        });

        addToggleRow("Show focus note", prefs.isShowNote(), val -> {
            prefs.setShowNote(val);
            applyTheme();
        });

        addToggleRow("Center alignment", prefs.isCentered(), val -> {
            prefs.setCentered(val);
            applyTheme();
            renderFavorites();
        });

        addCycleRow("System settings", "Open", () ->
                launchIntentSafe(new Intent(Settings.ACTION_SETTINGS)));
    }

    private void addCycleRow(String label, String value, Runnable onClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(16), 0, dp(16));
        row.setOnClickListener(v -> onClick.run());

        TextView tvLabel = new TextView(this);
        tvLabel.setText(label);
        tvLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvLabel.setTextColor(Color.parseColor("#F4F4F0"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(tvLabel, lp);

        TextView tvValue = new TextView(this);
        tvValue.setText(value);
        tvValue.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        tvValue.setTextColor(prefs.getAccentColor());
        row.addView(tvValue);

        settingsRows.addView(row);
        addHairline();
    }

    private interface BoolCallback {
        void onChanged(boolean value);
    }

    private void addToggleRow(String label, boolean checked, BoolCallback cb) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(14), 0, dp(14));

        TextView tvLabel = new TextView(this);
        tvLabel.setText(label);
        tvLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tvLabel.setTextColor(Color.parseColor("#F4F4F0"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        row.addView(tvLabel, lp);

        Switch sw = new Switch(this);
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener((buttonView, isChecked) -> cb.onChanged(isChecked));
        row.addView(sw);

        settingsRows.addView(row);
        addHairline();
    }

    private void addHairline() {
        View line = new View(this);
        line.setBackgroundColor(prefs.getBorderColor());
        settingsRows.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, value, getResources().getDisplayMetrics()));
    }
}
