package uz.fastbest.superapp;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.IBinder;
import android.os.PowerManager;

/** Uzun isler ekran kapaliyken de surebilsin diye calisan bildirimli servis. */
public final class Servis extends Service {
    private static final String KANAL = "is";
    private PowerManager.WakeLock kilit;
    // Ikisi de yalnizca ana is parcaciginda degisir.
    private static boolean istenen;
    private static Servis acik;

    static void baslat(Context c) {
        istenen = true;
        try { c.startForegroundService(new Intent(c, Servis.class)); }
        catch (IllegalStateException e) { /* uygulama arkadayken baslatilamaz; is yine de surer */ }
    }
    static void durdur(Context c) {
        istenen = false;
        // Henuz acilmadiysa onStartCommand kendini kapatir; erken durdurmak uygulamayi cokertir.
        if (acik != null) acik.stopSelf();
    }

    static Notification bildirim(Context c, String yazi, int yuzde) {
        c.getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel(KANAL, "Çalışan araçlar", NotificationManager.IMPORTANCE_LOW));
        Notification.Builder b = new Notification.Builder(c, KANAL).setSmallIcon(R.drawable.bildirim)
                .setContentTitle("Super App").setContentText(yazi).setOngoing(true).setOnlyAlertOnce(true)
                .setContentIntent(PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE));
        return b.setProgress(100, Math.max(0, yuzde), yuzde < 0).build();
    }

    @Override public int onStartCommand(Intent i, int f, int id) {
        startForeground(1, bildirim(this, "Araç çalışıyor", -1), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        acik = this;
        if (!istenen) { stopSelf(); return START_NOT_STICKY; }
        if (kilit == null) {
            kilit = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "superapp:is");
            kilit.acquire(6 * 60 * 60 * 1000L);
        }
        return START_NOT_STICKY;
    }
    @Override public void onDestroy() { acik = null; if (kilit != null && kilit.isHeld()) kilit.release(); super.onDestroy(); }
    @Override public IBinder onBind(Intent i) { return null; }
}
