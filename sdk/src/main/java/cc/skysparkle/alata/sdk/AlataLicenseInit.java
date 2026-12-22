package cc.skysparkle.alata.sdk;

import android.app.Activity;
import android.app.Application;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;

/**
 * Запуск проверки без кода: Android создаёт этот провайдер при старте процесса игры.
 * Проверка идёт в фоне; если игра не из Alata — первая же открытая Activity покажет окно и закроется.
 * Отключить автозапуск: meta-data cc.skysparkle.alata.auto = false (тогда вызывайте AlataLicense.enforce сами).
 */
public final class AlataLicenseInit extends ContentProvider {
    private volatile AlataLicense.Result result;
    private Activity current;

    @Override public boolean onCreate() {
        final Application app = (Application) getContext().getApplicationContext();
        if (!autoEnabled(app)) return true;
        app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override public void onActivityResumed(Activity a) { current = a; maybeBlock(a); }
            @Override public void onActivityPaused(Activity a) { if (current == a) current = null; }
            @Override public void onActivityCreated(Activity a, Bundle b) {}
            @Override public void onActivityStarted(Activity a) {}
            @Override public void onActivityStopped(Activity a) {}
            @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}
            @Override public void onActivityDestroyed(Activity a) {}
        });
        AlataLicense.check(app, new AlataLicense.Callback() {
            @Override public void onResult(AlataLicense.Result r) {
                result = r;
                if (current != null) maybeBlock(current);
            }
        });
        return true;
    }

    private boolean shown;
    private void maybeBlock(Activity a) {
        AlataLicense.Result r = result;
        if (r == null || r == AlataLicense.Result.LICENSED || shown) return;
        shown = true;
        AlataLicense.showBlock(a, r, null);
    }

    private static boolean autoEnabled(Application app) {
        try {
            ApplicationInfo ai = app.getPackageManager().getApplicationInfo(app.getPackageName(), PackageManager.GET_META_DATA);
            return ai.metaData == null || ai.metaData.getBoolean("cc.skysparkle.alata.auto", true);
        } catch (Exception e) {
            return true;
        }
    }

    @Override public Cursor query(Uri uri, String[] p, String s, String[] a, String o) { return null; }
    @Override public String getType(Uri uri) { return null; }
    @Override public Uri insert(Uri uri, ContentValues v) { return null; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
}
