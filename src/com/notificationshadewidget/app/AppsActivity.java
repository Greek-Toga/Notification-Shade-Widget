package com.notificationshadewidget.app;

import android.Manifest;
import android.app.ActionBar;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.service.notification.StatusBarNotification;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.LruCache;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * "Choose apps": every app that is allowed to send notifications, each with a checkbox.
 * Everything starts checked. Unchecking an app keeps its notifications out of the widget
 * (they still show in the real notification shade).
 *
 * Which apps are listed: since Android 13 the "Allow notifications" switch in Settings is a
 * permission, and any app may ask whether another app holds a permission. Apps that have actually
 * posted a notification are listed as well, which covers system apps that need no permission.
 */
public class AppsActivity extends Activity {

    private static final class App {
        String pkg;
        String label;
        String search;     // lower-case label + package name, for the search box
        ApplicationInfo info;   // null when the app isn't installed for this user
        boolean system;    // no launcher icon: listed under "System apps and services"
    }

    // Icons are read as rows scroll into view, and only the most recent ones are kept.
    private final LruCache<String, Drawable> icons = new LruCache<>(80);
    private final Handler main = new Handler(Looper.getMainLooper());
    private HandlerThread iconThread;
    private Handler iconWorker;

    private final List<App> all = new ArrayList<>();
    private final List<Object> rows = new ArrayList<>();   // App, or String for a heading
    private Set<String> hidden;
    private String query = "";
    private boolean loaded;
    private boolean permissionReadable = true;
    private final Rows adapter = new Rows();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_apps);
        ActionBar bar = getActionBar();
        if (bar != null) bar.setDisplayHomeAsUpEnabled(true);

        hidden = Prefs.hiddenApps(this);
        iconThread = new HandlerThread("shade-widget-icons");
        iconThread.start();
        iconWorker = new Handler(iconThread.getLooper());

        ListView list = findViewById(R.id.app_list);
        list.setAdapter(adapter);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                Object row = rows.get(position);
                if (!(row instanceof App)) return;
                App app = (App) row;
                boolean nowHidden = !hidden.contains(app.pkg);
                if (nowHidden) hidden.add(app.pkg); else hidden.remove(app.pkg);
                Prefs.setHidden(AppsActivity.this, app.pkg, nowHidden);
                ((CheckBox) view.findViewById(R.id.app_check)).setChecked(!nowHidden);
                updateCount();
                NotifListener.requestRender(AppsActivity.this, true);
            }
        });

        ((EditText) findViewById(R.id.search)).addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                query = s.toString().trim().toLowerCase(Locale.ROOT);
                rebuildRows();
            }
        });

        // Reading a few hundred app names takes a moment, so do it off the main thread.
        new Thread(new Runnable() {
            @Override public void run() {
                final List<App> found = loadApps();
                main.post(new Runnable() {
                    @Override public void run() {
                        if (isDestroyed()) return;
                        all.clear();
                        all.addAll(found);
                        loaded = true;
                        findViewById(R.id.loading).setVisibility(View.GONE);
                        if (!permissionReadable) {
                            ((TextView) findViewById(R.id.apps_note)).setText(
                                    "Your phone didn't say which apps have notifications turned on, "
                                    + "so every app is listed. Unchecking an app hides it from the "
                                    + "widget only. It still appears in your notification shade.");
                        }
                        rebuildRows();
                    }
                });
            }
        }, "shade-widget-apps").start();
    }

    @Override
    protected void onDestroy() {
        if (iconThread != null) iconThread.quitSafely();
        super.onDestroy();
    }

    private void bindIcon(final ImageView view, final App app) {
        view.setTag(app.pkg);
        Drawable cached = icons.get(app.pkg);
        if (cached != null) {
            view.setImageDrawable(cached);
            return;
        }
        view.setImageDrawable(null);
        iconWorker.post(new Runnable() {
            @Override public void run() {
                Drawable d;
                try {
                    PackageManager pm = getPackageManager();
                    d = app.info != null ? pm.getApplicationIcon(app.info) : pm.getDefaultActivityIcon();
                } catch (RuntimeException | OutOfMemoryError e) {
                    return;
                }
                final Drawable icon = d;
                main.post(new Runnable() {
                    @Override public void run() {
                        if (isDestroyed() || icon == null) return;
                        icons.put(app.pkg, icon);
                        if (app.pkg.equals(view.getTag())) view.setImageDrawable(icon);
                    }
                });
            }
        });
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private List<App> loadApps() {
        PackageManager pm = getPackageManager();

        // Apps with an icon in the launcher: the ones a person thinks of as "my apps".
        Set<String> launchable = new HashSet<>();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo ri : pm.queryIntentActivities(main, 0)) {
            if (ri.activityInfo != null) launchable.add(ri.activityInfo.packageName);
        }

        // Apps seen posting a notification, now or earlier.
        Set<String> seen = Prefs.seenApps(this);
        NotifListener listener = NotifListener.sInstance;
        if (listener != null) {
            try {
                StatusBarNotification[] active = listener.getActiveNotifications();
                if (active != null) {
                    for (StatusBarNotification sbn : active) {
                        if (sbn != null && !ShadeModel.isMedia(sbn.getNotification())) seen.add(sbn.getPackageName());
                    }
                }
            } catch (RuntimeException ignored) {
            }
        }

        List<ApplicationInfo> installed = pm.getInstalledApplications(0);
        Set<String> allowed = new HashSet<>();
        for (ApplicationInfo ai : installed) {
            if (pm.checkPermission(Manifest.permission.POST_NOTIFICATIONS, ai.packageName)
                    == PackageManager.PERMISSION_GRANTED) {
                allowed.add(ai.packageName);
            }
        }
        // If the phone reports no app at all as allowed, the check isn't usable here. Rather than
        // show an empty list, list every app with a launcher icon and say so on screen.
        permissionReadable = !allowed.isEmpty();

        List<App> out = new ArrayList<>();
        Set<String> added = new HashSet<>();
        String self = getPackageName();
        for (ApplicationInfo ai : installed) {
            String pkg = ai.packageName;
            if (pkg.equals(self)) continue;
            boolean isSeen = seen.contains(pkg);
            boolean list = isSeen || (permissionReadable ? allowed.contains(pkg) : launchable.contains(pkg));
            if (!list) continue;
            if (!ai.enabled && !isSeen) continue;
            App a = new App();
            a.pkg = pkg;
            CharSequence label = pm.getApplicationLabel(ai);
            a.label = label != null ? label.toString() : pkg;
            a.info = ai;
            a.system = !launchable.contains(pkg);
            a.search = (a.label + " " + pkg).toLowerCase(Locale.ROOT);
            out.add(a);
            added.add(pkg);
        }
        // Apps that posted a notification but aren't installed for this user (a work profile, say),
        // and apps hidden earlier that have since left the list: keep them reachable.
        Set<String> extra = new HashSet<>(seen);
        extra.addAll(hidden);
        for (String pkg : extra) {
            if (added.contains(pkg) || pkg.equals(self)) continue;
            App a = new App();
            a.pkg = pkg;
            a.label = pkg;
            try {
                ApplicationInfo ai = pm.getApplicationInfo(pkg, PackageManager.MATCH_UNINSTALLED_PACKAGES);
                CharSequence label = pm.getApplicationLabel(ai);
                if (label != null) a.label = label.toString();
                a.info = ai;
            } catch (PackageManager.NameNotFoundException ignored) {
                if (!seen.contains(pkg)) continue;   // uninstalled app that was only ever hidden
            }
            a.system = !launchable.contains(pkg);
            a.search = (a.label + " " + pkg).toLowerCase(Locale.ROOT);
            out.add(a);
        }

        Collections.sort(out, new Comparator<App>() {
            @Override public int compare(App a, App b) {
                if (a.system != b.system) return a.system ? 1 : -1;
                int c = a.label.compareToIgnoreCase(b.label);
                return c != 0 ? c : a.pkg.compareTo(b.pkg);
            }
        });
        return out;
    }

    private void rebuildRows() {
        rows.clear();
        boolean headed = false;
        for (App a : all) {
            if (query.length() > 0 && !a.search.contains(query)) continue;
            if (a.system && !headed) {
                rows.add("System apps and services");
                headed = true;
            }
            rows.add(a);
        }
        adapter.notifyDataSetChanged();
        findViewById(R.id.no_match).setVisibility(loaded && rows.isEmpty() ? View.VISIBLE : View.GONE);
        updateCount();
    }

    private void updateCount() {
        TextView count = findViewById(R.id.apps_count);
        if (!loaded) {
            count.setText("Loading your apps…");
            return;
        }
        int shown = 0;
        for (App a : all) if (!hidden.contains(a.pkg)) shown++;
        count.setText(shown + " of " + all.size() + " apps show in the widget");
    }

    private final class Rows extends BaseAdapter {
        @Override public int getCount() { return rows.size(); }
        @Override public Object getItem(int position) { return rows.get(position); }
        @Override public long getItemId(int position) { return position; }
        @Override public int getViewTypeCount() { return 2; }
        @Override public int getItemViewType(int position) { return rows.get(position) instanceof App ? 0 : 1; }
        @Override public boolean areAllItemsEnabled() { return false; }
        @Override public boolean isEnabled(int position) { return rows.get(position) instanceof App; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            Object row = rows.get(position);
            if (row instanceof App) {
                View v = convertView != null ? convertView
                        : getLayoutInflater().inflate(R.layout.item_app, parent, false);
                App a = (App) row;
                bindIcon((ImageView) v.findViewById(R.id.app_icon), a);
                ((TextView) v.findViewById(R.id.app_label)).setText(a.label);
                ((CheckBox) v.findViewById(R.id.app_check)).setChecked(!hidden.contains(a.pkg));
                return v;
            }
            View v = convertView != null ? convertView
                    : getLayoutInflater().inflate(R.layout.item_app_header, parent, false);
            ((TextView) v).setText((String) row);
            return v;
        }
    }
}
