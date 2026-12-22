package cc.skysparkle.alata.sdk;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Привязка игры к магазину Alata.
 *
 * <p>Игра запускается, только если она установлена через приложение Alata и Alata выдала на неё билет.
 * Подключение без кода: достаточно добавить библиотеку — проверка начнётся сама при старте
 * ({@link AlataLicenseInit}). Ручной режим: meta-data {@code cc.skysparkle.alata.auto = false}
 * и вызов {@link #enforce(Activity, Runnable)} в первой Activity.</p>
 *
 * <p>Отладочные сборки (android:debuggable) проверку проходят всегда — удобно разрабатывать.</p>
 */
public final class AlataLicense {
    public static final String VERSION = "1.0";
    public static final String STORE = "cc.skysparkle.alata";
    public static final String STORE_URL = "https://alata.skysparkle.cc/g/alata";
    private static final Uri TICKET = Uri.parse("content://cc.skysparkle.alata.license/ticket");
    /** SHA-256 сертификата, которым подписаны официальные сборки Alata */
    private static final Set<String> STORE_CERTS = new HashSet<>(Arrays.asList(
            "EF513F37F257F620AA8398EBEB7D77FA4A9F4FEF58F47EF62296E8ED3BA67C16"));

    public enum Result {
        /** всё в порядке — можно играть */
        LICENSED,
        /** Alata не установлена */
        STORE_MISSING,
        /** установлена подделка Alata (не та подпись) */
        STORE_NOT_GENUINE,
        /** игра установлена не через Alata */
        NOT_FROM_STORE,
        /** игры нет в каталоге Alata */
        NOT_IN_STORE,
        /** нет сети и нет сохранённого билета */
        OFFLINE
    }

    public interface Callback { void onResult(Result result); }

    private AlataLicense() {}

    /** Проверка в фоне, ответ — в главном потоке */
    public static void check(final Context context, final Callback callback) {
        final Context app = context.getApplicationContext();
        new Thread(new Runnable() {
            @Override public void run() {
                final Result r = checkBlocking(app);
                new Handler(Looper.getMainLooper()).post(new Runnable() { @Override public void run() { callback.onResult(r); } });
            }
        }, "alata-license").start();
    }

    /** Синхронная проверка — не вызывайте из главного потока (может пойти в сеть через Alata) */
    public static Result checkBlocking(Context context) {
        PackageManager pm = context.getPackageManager();
        String self = context.getPackageName();
        if ((context.getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0) return Result.LICENSED;

        // 1. магазин установлен и настоящий
        Set<String> certs = storeCerts(pm);
        if (certs == null) return Result.STORE_MISSING;
        Set<String> allowed = new HashSet<>(STORE_CERTS);
        allowed.addAll(extraCerts(context));
        boolean genuine = false;
        for (String c : certs) if (allowed.contains(c)) genuine = true;
        if (!genuine) return Result.STORE_NOT_GENUINE;

        // 2. игра поставлена магазином
        String installer = installer(pm, self);
        if (!STORE.equals(installer)) return Result.NOT_FROM_STORE;

        // 3. билет отдаёт именно магазин, а не другое приложение с тем же адресом
        try {
            android.content.pm.ProviderInfo pi = pm.resolveContentProvider(TICKET.getAuthority(), 0);
            if (pi == null || !STORE.equals(pi.packageName)) return Result.STORE_NOT_GENUINE;
        } catch (Exception e) {
            return Result.OFFLINE;
        }

        // 4. билет от магазина (Alata берёт его с сервера и хранит 14 дней)
        Cursor cur = null;
        try {
            ContentResolver cr = context.getContentResolver();
            cur = cr.query(TICKET, null, null, null, null);
            if (cur == null || !cur.moveToFirst()) return Result.OFFLINE;
            String status = cur.getString(cur.getColumnIndexOrThrow("status"));
            if ("ok".equals(status)) return Result.LICENSED;
            if ("not_in_store".equals(status)) return Result.NOT_IN_STORE;
            if ("not_from_store".equals(status)) return Result.NOT_FROM_STORE;
            return Result.OFFLINE;
        } catch (Exception e) {
            return Result.OFFLINE;
        } finally {
            if (cur != null) cur.close();
        }
    }

    /**
     * Проверить и при неудаче закрыть игру с понятным окном («Установите игру через Alata»).
     * onLicensed вызывается, когда всё в порядке (можно null).
     */
    public static void enforce(final Activity activity, final Runnable onLicensed) {
        check(activity, new Callback() {
            @Override public void onResult(Result r) {
                if (r == Result.LICENSED) { if (onLicensed != null) onLicensed.run(); }
                else showBlock(activity, r, onLicensed);
            }
        });
    }

    static void showBlock(final Activity a, final Result r, final Runnable onLicensed) {
        if (a.isFinishing()) return;
        boolean ru = "ru".equals(Locale.getDefault().getLanguage()) || "uk".equals(Locale.getDefault().getLanguage());
        String title = ru ? "Игра из магазина Alata" : "This game is from the Alata store";
        String msg;
        switch (r) {
            case STORE_MISSING: msg = ru ? "Чтобы играть, установите приложение Alata и скачайте игру через него." : "To play, install the Alata app and get the game through it."; break;
            case STORE_NOT_GENUINE: msg = ru ? "Установлена неофициальная версия Alata. Скачайте Alata с официального сайта." : "An unofficial Alata build is installed. Get Alata from the official site."; break;
            case NOT_FROM_STORE: msg = ru ? "Эта копия установлена не через Alata. Удалите её и установите игру из Alata." : "This copy wasn't installed through Alata. Remove it and install the game from Alata."; break;
            case NOT_IN_STORE: msg = ru ? "Этой игры сейчас нет в каталоге Alata." : "This game isn't in the Alata catalogue right now."; break;
            default: msg = ru ? "Нужен интернет для первой проверки игры. Подключитесь и нажмите «Повторить»." : "The first check needs internet. Connect and tap Retry."; break;
        }
        AlertDialog.Builder b = new AlertDialog.Builder(a).setTitle(title).setMessage(msg).setCancelable(false)
                .setNegativeButton(ru ? "Выйти" : "Exit", (d, w) -> a.finishAffinity());
        if (r == Result.OFFLINE) {
            b.setPositiveButton(ru ? "Повторить" : "Retry", (d, w) -> enforce(a, onLicensed));
        } else {
            b.setPositiveButton(r == Result.STORE_MISSING || r == Result.STORE_NOT_GENUINE ? (ru ? "Скачать Alata" : "Get Alata") : (ru ? "Открыть Alata" : "Open Alata"), (d, w) -> {
                Intent i = r == Result.STORE_MISSING || r == Result.STORE_NOT_GENUINE ? null : a.getPackageManager().getLaunchIntentForPackage(STORE);
                if (i == null) i = new Intent(Intent.ACTION_VIEW, Uri.parse(STORE_URL));
                try { a.startActivity(i); } catch (Exception ignored) {}
                a.finishAffinity();
            });
        }
        b.show();
    }

    @SuppressWarnings("deprecation")
    private static Set<String> storeCerts(PackageManager pm) {
        try {
            Set<String> out = new HashSet<>();
            if (Build.VERSION.SDK_INT >= 28) {
                PackageInfo pi = pm.getPackageInfo(STORE, PackageManager.GET_SIGNING_CERTIFICATES);
                SigningInfo si = pi.signingInfo;
                Signature[] sigs = si == null ? new Signature[0] : si.hasMultipleSigners() ? si.getApkContentsSigners() : si.getSigningCertificateHistory();
                for (Signature s : sigs) out.add(sha256(s.toByteArray()));
            } else {
                PackageInfo pi = pm.getPackageInfo(STORE, PackageManager.GET_SIGNATURES);
                for (Signature s : pi.signatures) out.add(sha256(s.toByteArray()));
            }
            return out;
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    @SuppressWarnings("deprecation")
    private static String installer(PackageManager pm, String pkg) {
        try {
            if (Build.VERSION.SDK_INT >= 30) return pm.getInstallSourceInfo(pkg).getInstallingPackageName();
            return pm.getInstallerPackageName(pkg);
        } catch (Exception e) {
            return null;
        }
    }

    /** Для проверки со своей сборкой Alata: meta-data cc.skysparkle.alata.extra_certs = "SHA256,SHA256" */
    private static Set<String> extraCerts(Context c) {
        Set<String> out = new HashSet<>();
        try {
            ApplicationInfo ai = c.getPackageManager().getApplicationInfo(c.getPackageName(), PackageManager.GET_META_DATA);
            Bundle md = ai.metaData;
            String v = md == null ? null : md.getString("cc.skysparkle.alata.extra_certs");
            if (v != null) for (String s : v.split(",")) out.add(s.replace(":", "").trim().toUpperCase(Locale.ROOT));
        } catch (Exception ignored) {}
        return out;
    }

    private static String sha256(byte[] b) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(b);
            StringBuilder sb = new StringBuilder();
            for (byte x : d) sb.append(String.format(Locale.ROOT, "%02X", x));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
