package com.v5boss.hoangboss

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalTime
import java.time.ZoneId

/** hẹn giờ báo lại trong hôm nay: Android canh giờ, app đang tắt vẫn báo · khách đã đóng thì tự rút, khỏi báo */
object HenGio {
    private var cu: String? = null
    fun dat(t: Tcx) {
        val o = t.so.moMai(); val a = JSONArray()
        t.so.H.forEach { r -> val k = t.so.khoaMai(r); val g = o[k] ?: return@forEach; if (g == "1" || t.so.phutCua(g) <= t.so.phutNay() || t.so.maiF[k] != r.F) return@forEach
            val luc = t.so.NAY.atTime(LocalTime.parse(g)).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(); a.put(JSONObject().put("ma", k).put("ten", r.D).put("chu", t.so.tinNhen(r).joinToString("\n") { it.chu }).put("luc", luc)) }
        val s = a.toString(); if (s == cu) return; val truoc = cu ?: t.cai.getString("henGio", "[]")!!; cu = s; t.cai.edit().putString("henGio", s).apply(); datMay(t.ctx, truoc, s)
    }
    private fun y(c: Context, x: JSONObject) = PendingIntent.getBroadcast(c, x.getString("ma").hashCode(), Intent(c, NhanHen::class.java).putExtra("x", x.toString()), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    private fun datMay(c: Context, truoc: String, moi: String) { val m = c.getSystemService(AlarmManager::class.java) ?: return
        val b = JSONArray(truoc); for (i in 0 until b.length()) m.cancel(y(c, b.getJSONObject(i)))
        val a = JSONArray(moi); for (i in 0 until a.length()) { val x = a.getJSONObject(i); if (x.getLong("luc") <= System.currentTimeMillis()) continue
            if (Build.VERSION.SDK_INT < 31 || m.canScheduleExactAlarms()) m.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, x.getLong("luc"), y(c, x)) else m.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, x.getLong("luc"), y(c, x)) } }
    /** máy khởi động lại thì đặt lại giờ báo */
    fun datLai(c: Context) { val s = c.getSharedPreferences("tcx", 0).getString("henGio", "[]")!!; datMay(c, "[]", s) }
}
class NhanHen : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action == Intent.ACTION_BOOT_COMPLETED) return HenGio.datLai(c)
        val x = JSONObject(i.getStringExtra("x") ?: return); val m = c.getSystemService(NotificationManager::class.java); m.createNotificationChannel(NotificationChannel("hen", "TCX hẹn giờ", NotificationManager.IMPORTANCE_HIGH))
        val mo = PendingIntent.getActivity(c, x.getString("ma").hashCode(), Intent(c, MainActivity::class.java).putExtra("app", "TCX").putExtra("hen", x.getString("ma")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        runCatching { m.notify(x.getString("ma").hashCode(), NotificationCompat.Builder(c, "hen").setSmallIcon(R.drawable.ic_tcx_bao).setColor(0xFF1E7A34.toInt()).setContentTitle("Hẹn ${x.getString("ten")}").setContentText(x.getString("chu").replace("\n", " · ")).setStyle(NotificationCompat.BigTextStyle().bigText(x.getString("chu"))).setContentIntent(mo).setAutoCancel(true).setPriority(NotificationCompat.PRIORITY_HIGH).build()) }
    }
}
