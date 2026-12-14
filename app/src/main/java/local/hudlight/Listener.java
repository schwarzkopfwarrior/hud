package local.hudlight;

import android.app.Notification;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.Collections;
import java.util.Set;

public class Listener extends NotificationListenerService {
    @Override
    public void onNotificationPosted(StatusBarNotification s) {
        SharedPreferences p = getSharedPreferences("hud", 0);
        Set<String> allowedPackages = p.getStringSet("packages", null);
        if (allowedPackages == null) {
            // Совместимость на случай, если данные остались от старой версии.
            String legacyPackage = p.getString("pkg", "com.mattermost.rn");
            allowedPackages = Collections.singleton(legacyPackage);
        }
        if (!allowedPackages.contains(s.getPackageName())) return;

        Notification n = s.getNotification();
        if (n == null || s.isOngoing() || (n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;

        Runner r = Runner.live;
        if (r == null) return;

        String message = "";
        if (p.getBoolean("text", false) && n.visibility != Notification.VISIBILITY_SECRET) {
            CharSequence title = n.extras.getCharSequence(Notification.EXTRA_TITLE);
            CharSequence body = n.extras.getCharSequence(Notification.EXTRA_TEXT);
            message = shorten(title) + "\n" + shorten(body);
        }
        r.show(appLabel(s.getPackageName()), message.trim());
    }

    private String appLabel(String packageName) {
            PackageManager pm = getPackageManager();
            try {
                CharSequence label = pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0));
                if (label != null && !label.toString().trim().isEmpty()) {
                    return label.toString().trim();
                }
            } catch (PackageManager.NameNotFoundException | SecurityException ignored) {
                // A package in another profile or hidden by Android may be unavailable.
            }
            return packageName;
        }
    
        private String shorten(CharSequence value) {
        return value == null ? "" : value.subSequence(0, Math.min(240, value.length())).toString();
    }
}
