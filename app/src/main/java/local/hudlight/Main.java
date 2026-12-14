package local.hudlight;

import android.app.Activity;
import android.app.AlertDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanResult;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.WindowInsets;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class Main extends Activity {
    private LinearLayout box;
    private EditText addr;
    private CheckBox text;
    private CheckBox large;
    private CheckBox rotate;
    private TextView state;
    private Button appsButton;
    private final Handler main = new Handler(Looper.getMainLooper());
    private BluetoothLeScanner scanner;
    private boolean scanning;
    private ArrayAdapter<String> devices;
    private AlertDialog scanDialog;
    private final LinkedHashMap<String, String> found = new LinkedHashMap<>();
    private final Set<String> selectedPackages = new LinkedHashSet<>();
    private SharedPreferences p;

    private static final class AppEntry {
        final String packageName;
        final String label;

        AppEntry(String packageName, String label) {
            this.packageName = packageName;
            this.label = label;
        }
    }

    private void btn(String name, Runnable fn) {
        Button b = new Button(this);
        b.setText(name);
        box.addView(b);
        b.setOnClickListener(v -> {
            try {
                fn.run();
            } catch (RuntimeException e) {
                toast("Ошибка: " + e.getClass().getSimpleName());
            }
        });
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private boolean perms() {
        ArrayList<String> missing = new ArrayList<>();
        String[] required = Build.VERSION.SDK_INT >= 31
                ? new String[]{"android.permission.BLUETOOTH_SCAN", "android.permission.BLUETOOTH_CONNECT"}
                : new String[]{"android.permission.ACCESS_FINE_LOCATION"};
        for (String permission : required) {
            if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
                missing.add(permission);
            }
        }
        if (!missing.isEmpty()) {
            requestPermissions(missing.toArray(new String[0]), 1);
            return false;
        }
        return true;
    }

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        p = getSharedPreferences("hud", 0);
        loadSelectedPackages();

        ScrollView sc = new ScrollView(this);
        sc.setOnApplyWindowInsetsListener((v, insets) -> {
            int left, top, right, bottom;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                left = bars.left;
                top = bars.top;
                right = bars.right;
                bottom = bars.bottom;
            } else {
                left = insets.getSystemWindowInsetLeft();
                top = insets.getSystemWindowInsetTop();
                right = insets.getSystemWindowInsetRight();
                bottom = insets.getSystemWindowInsetBottom();
            }
            v.setPadding(left, top, right, bottom);
            return insets;
        });

        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(22, 12, 22, 22);
        sc.addView(box);
        setContentView(sc);

        state = new TextView(this);
        box.addView(state);

        btn("1. Разрешить доступ к уведомлениям", () ->
                startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
        btn("2. Найти HUD рядом", () -> {
            if (perms()) scan();
        });

        addr = new EditText(this);
        addr.setSingleLine();
        addr.setHint("Bluetooth-адрес HUD");
        addr.setText(p.getString("mac", ""));
        box.addView(addr);

        appsButton = new Button(this);
        box.addView(appsButton);
        updateAppsButton();
        appsButton.setOnClickListener(v -> showAppsPicker());

        text = new CheckBox(this);
        text.setText("Показывать текст рабочих сообщений на HUD");
        text.setChecked(p.getBoolean("text", false));
        box.addView(text);
        text.setOnCheckedChangeListener((v, on) -> p.edit().putBoolean("text", on).apply());

        large = new CheckBox(this);
        large.setText("Панель 240×320 (иначе 240×280)");
        large.setChecked(p.getBoolean("large", false));
        box.addView(large);
        large.setOnCheckedChangeListener((v, on) -> p.edit().putBoolean("large", on).apply());

        rotate = new CheckBox(this);
        rotate.setText("Повернуть изображение на 90° влево (для горизонтального HUD)");
        rotate.setChecked(p.getBoolean("rotate", true));
        box.addView(rotate);
        rotate.setOnCheckedChangeListener((v, on) -> p.edit().putBoolean("rotate", on).apply());

        btn("3. Подключить / переподключить", () -> {
            if (!perms()) return;
            String mac = addr.getText().toString().trim().toUpperCase(Locale.ROOT);
            if (!BluetoothAdapter.checkBluetoothAddress(mac)) {
                toast("Сначала выбери HUD");
                return;
            }
            p.edit().putString("mac", mac).apply();
            startForegroundService(new Intent(this, Runner.class));
            if (Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 2);
            }
        });

        btn("Проверить: 10 секунд", () -> {
            Runner r = Runner.live;
            if (r == null) {
                toast("Сначала подключи HUD");
                return;
            }
            r.show("HUD Light", text.isChecked() ? "Александр, проверка связи!" : "");
        });
        btn("Отключить", () -> stopService(new Intent(this, Runner.class)));
    }

    private void loadSelectedPackages() {
        Set<String> saved = p.getStringSet("packages", null);
        if (saved != null) {
            selectedPackages.addAll(saved);
            return;
        }

        // Миграция старой версии: раньше можно было указать только один package ID.
        String legacyPackage = p.getString("pkg", "com.mattermost.rn").trim();
        if (!legacyPackage.isEmpty()) selectedPackages.add(legacyPackage);
        saveSelectedPackages();
    }

    private void saveSelectedPackages() {
        p.edit()
                .putStringSet("packages", new LinkedHashSet<>(selectedPackages))
                .remove("pkg")
                .apply();
    }

    private void updateAppsButton() {
        if (appsButton != null) {
            appsButton.setText("Приложения для отображения (выбрано: " + selectedPackages.size() + ")");
        }
    }

    private List<AppEntry> getLaunchableApps() {
        PackageManager pm = getPackageManager();
        Intent launcherIntent = new Intent(Intent.ACTION_MAIN);
        launcherIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> resolved = pm.queryIntentActivities(launcherIntent, 0);
        Map<String, AppEntry> unique = new LinkedHashMap<>();

        for (ResolveInfo info : resolved) {
            if (info.activityInfo == null) continue;
            String packageName = info.activityInfo.packageName;
            if (packageName == null || packageName.equals(getPackageName())) continue;
            CharSequence appLabel = info.loadLabel(pm);
            String label = appLabel == null ? packageName : appLabel.toString();
            unique.putIfAbsent(packageName, new AppEntry(packageName, label));
        }

        List<AppEntry> apps = new ArrayList<>(unique.values());
        Collections.sort(apps, Comparator.comparing(a -> a.label.toLowerCase(Locale.ROOT)));
        return apps;
    }

    private void showAppsPicker() {
        List<AppEntry> apps = getLaunchableApps();
        if (apps.isEmpty()) {
            toast("Не удалось получить список установленных приложений");
            return;
        }

        CharSequence[] labels = new CharSequence[apps.size()];
        boolean[] checked = new boolean[apps.size()];
        for (int i = 0; i < apps.size(); i++) {
            AppEntry app = apps.get(i);
            labels[i] = app.label;
            checked[i] = selectedPackages.contains(app.packageName);
        }

        AlertDialog picker = new AlertDialog.Builder(this)
                .setTitle("Какие уведомления показывать на HUD")
                .setMultiChoiceItems(labels, checked, (dialog, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton("Готово", (dialog, which) -> {
                    selectedPackages.clear();
                    for (int i = 0; i < apps.size(); i++) {
                        if (checked[i]) selectedPackages.add(apps.get(i).packageName);
                    }
                    saveSelectedPackages();
                    updateAppsButton();
                    toast("Выбрано приложений: " + selectedPackages.size());
                })
                .setNegativeButton("Отмена", null)
                .create();
        picker.show();
    }

    private void scan() {
        BluetoothManager manager = getSystemService(BluetoothManager.class);
        BluetoothAdapter adapter = manager == null ? null : manager.getAdapter();
        if (adapter == null || !adapter.isEnabled()) {
            toast("Включи Bluetooth");
            return;
        }
        scanner = adapter.getBluetoothLeScanner();
        if (scanner == null) return;

        found.clear();
        devices = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1);
        scanDialog = new AlertDialog.Builder(this)
                .setTitle("Выбери свой HUD")
                .setAdapter(devices, (d, i) -> addr.setText(new ArrayList<>(found.keySet()).get(i)))
                .setNegativeButton("Закрыть", null)
                .create();
        scanDialog.setOnDismissListener(d -> endScan());
        scanDialog.show();
        scanning = true;
        scanner.startScan(cb);
        main.postDelayed(stop, 12000);
    }

    private final Runnable stop = this::endScan;

    private void endScan() {
        main.removeCallbacks(stop);
        if (scanning && scanner != null) {
            try {
                scanner.stopScan(cb);
            } catch (RuntimeException ignored) {
            }
        }
        scanning = false;
    }

    private final ScanCallback cb = new ScanCallback() {
        @Override
        public void onScanResult(int callbackType, ScanResult result) {
            if (!scanning) return;
            BluetoothDevice device = result.getDevice();
            String mac = device.getAddress();
            if (found.containsKey(mac)) return;
            String name = result.getScanRecord() == null
                    ? null : result.getScanRecord().getDeviceName();
            String row = (name == null ? "BLE" : name) + " · " + mac;
            found.put(mac, row);
            devices.add(row);
        }

        @Override
        public void onScanFailed(int errorCode) {
            toast("Поиск BLE: ошибка " + errorCode);
            endScan();
        }
    };

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            state.setText("HUD: " + Runner.status);
            main.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onResume() {
        super.onResume();
        main.post(tick);
    }

    @Override
    protected void onPause() {
        main.removeCallbacks(tick);
        endScan();
        super.onPause();
    }
}
