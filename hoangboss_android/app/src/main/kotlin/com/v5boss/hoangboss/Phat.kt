package com.v5boss.hoangboss

import android.app.PendingIntent
import android.app.RecoverableSecurityException
import android.content.ComponentName
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.media3.common.*
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionToken
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.Collator
import java.util.Locale

/** Một bài nhạc hay video. nguon: "cay" = thư mục đã chọn, "kho" = kho của máy, "album" = chọn từ Ảnh */
class Bai(val ten: String, val uri: Uri, val co: Long, val sua: Long, val dir: String, val nguon: String) {
    val tua = ten.substringBeforeLast('.', ten); val duoi = ten.substringAfterLast('.', "").uppercase(Locale.ROOT); val khoa = "$ten|$co"; val duong get() = if (dir.isEmpty()) ten else "$dir/$ten"; var hinh: Boolean? = null }
class Tab(val id: Int, val kieu: String, val real: String, val khoa: String, ten: String, xep: String, val cay: Uri? = null) {
    var ten by mutableStateOf(ten); var xep by mutableStateOf(xep); var bai by mutableStateOf<List<Bai>>(emptyList()); val cuon = LazyListState() }
class Nhan(val id: String, ten: String, val mau: androidx.compose.ui.graphics.Color) { var ten by mutableStateOf(ten) }
class Bao(val dong: List<String>, val nut: String? = null, val lam: (() -> Unit)? = null, val ms: Long)

val SO_TEN: Comparator<String> = object : Comparator<String> { // so tên theo tiếng Việt, số so theo giá trị (Bài 2 trước Bài 10)
    private val c = Collator.getInstance(Locale("vi")).apply { strength = Collator.SECONDARY }; private val r = Regex("\\d+|\\D+")
    override fun compare(a: String, b: String): Int { val x = r.findAll(a).map { it.value }.toList(); val y = r.findAll(b).map { it.value }.toList()
        for (i in 0 until minOf(x.size, y.size)) { val p = x[i]; val q = y[i]; val k = if (p[0].isDigit() && q[0].isDigit()) { val m = p.trimStart('0'); val n = q.trimStart('0'); if (m.length != n.length) m.length - n.length else m.compareTo(n) } else c.compare(p, q); if (k != 0) return k }; return x.size - y.size } }
val XEP_NHAN = mapOf("new" to "Mới", "old" to "Cũ", "az" to "A-Z", "za" to "Z-A"); val XEP_TEN = mapOf("new" to "Mới → cũ", "old" to "Cũ → mới", "az" to "Tên A-Z", "za" to "Tên Z-A")

@androidx.annotation.OptIn(UnstableApi::class)
class Phat private constructor(val app: App) {
    companion object { val NHAC by lazy { Phat(App.REMIX) }; val PHIM by lazy { Phat(App.VIDEX) }
        private val TIENG = Regex(".*\\.(mp3|m4a|m4b|aac|wav|flac|ogg|oga|opus|aif|aiff|aifc|caf|amr|mp4|m4v|mov|webm|mkv|3gp)$", RegexOption.IGNORE_CASE); private val PHIMX = Regex(".*\\.(mp4|m4v|mov|webm|mkv|3gp)$", RegexOption.IGNORE_CASE); const val ALBUM = "Album ảnh"; const val TATCA = "Tất cả" }
    val phim = app == App.VIDEX; private val ctx get() = UngDung.ctx; private val pre = if (phim) "vx_" else "rx_"; private val cai get() = UngDung.cai; val sc = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate); private val hop = if (phim) PHIMX else TIENG
    private fun json(k: String): JSONObject = runCatching { JSONObject(cai.getString(pre + k, "{}")!!) }.getOrDefault(JSONObject()); private fun ghi(k: String, v: Any) = cai.edit().putString(pre + k, v.toString()).apply()

    var tabs by mutableStateOf<List<Tab>>(emptyList()); private var seq = 0; var xem by mutableStateOf<Tab?>(null); var pf by mutableStateOf<Tab?>(null); var dang by mutableStateOf<Bai?>(null)
    val YEU = Tab(0, "yeu", "Yêu thích", "", "Yêu thích", "az"); var yeuHet by mutableStateOf<List<Bai>>(emptyList())
    val nhan = listOf(Nhan("vip", "Vip", mau("#FFD60A")), Nhan("mix", "Mix", mau("#E8412C")), Nhan("sad", "Sad", mau("#8E8E93")), Nhan("long", "Long", mau("#32D74B"))); var loc by mutableStateOf(cai.getString(pre + "lab", "vip")!!)
    val gan = mutableStateMapOf<String, List<String>>(); val loi = mutableStateMapOf<String, String>(); private val bi = json("alias"); private val vtri = json("pos")
    var bao by mutableStateOf<Bao?>(null); private var henBao: Job? = null; var chay by mutableStateOf(false); var cho by mutableStateOf(false); var gio by mutableLongStateOf(0L); var dai by mutableLongStateOf(0L); var tiLe by mutableFloatStateOf(16f / 9); var tocDo by mutableIntStateOf(0); val TOC = listOf(1f, 1.25f, 1.5f, 2f, .5f, .75f)
    var xinHoi by mutableStateOf<Pair<IntentSender, (Boolean) -> Unit>?>(null); var dangQuet by mutableStateOf(false); var muon = false; private var loiLien = 0; var cuonToi by mutableIntStateOf(0); var hien = false; private var napRoi = false
    var am by mutableFloatStateOf(cai.getFloat(pre + "am", 1f)); private var may: ExoPlayer? = null; var phien: MediaSession? = null; private var noi: com.google.common.util.concurrent.ListenableFuture<MediaController>? = null
    val player: Player? get() = may

    init {
        json("tags").let { j -> j.keys().forEach { k -> gan[k] = j.getJSONArray(k).let { a -> (0 until a.length()).map(a::getString) } } }; json("note").let { j -> j.keys().forEach { loi[it] = j.getString(it) } }; json("lname").let { j -> nhan.forEach { n -> j.optString(n.id).takeIf { it.isNotEmpty() }?.let { n.ten = it } } }; if (nhan.none { it.id == loc }) loc = "vip"
        sc.launch { while (true) { if (chay) capGio(); delay(250) } }
    }
    fun baoLa(t: String, nut: String? = null, ms: Long = if (nut != null) 8000 else 2600, lam: (() -> Unit)? = null) { val b = Bao(t.split("\n"), nut, lam, ms); bao = b; henBao?.cancel(); henBao = sc.launch { delay(ms); if (bao === b) bao = null } }

    /* ----- máy phát ----- */
    private fun mayPhat(): ExoPlayer = may ?: ExoPlayer.Builder(ctx).setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(if (phim) C.AUDIO_CONTENT_TYPE_MOVIE else C.AUDIO_CONTENT_TYPE_MUSIC).build(), true).setHandleAudioBecomingNoisy(true).setWakeMode(C.WAKE_MODE_LOCAL).build().also { m ->
        may = m; m.volume = am; if (!phim) m.trackSelectionParameters = m.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true).build()
        m.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(p: Boolean) { chay = p; if (p) loiLien = 0; capGio() }
            override fun onPlaybackStateChanged(s: Int) { cho = s == Player.STATE_BUFFERING; if (s == Player.STATE_READY) { dai = m.duration.coerceAtLeast(0); xemTiep() }; if (s == Player.STATE_ENDED) { dang?.let { vtri.remove(it.khoa); ghi("pos", vtri) }; buoc(1) } }
            override fun onPlayWhenReadyChanged(p: Boolean, r: Int) { if (p) muon = true else if (r != Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS && !tamDung) muon = false; if (!p) nhoCuoi() }
            override fun onVideoSizeChanged(v: VideoSize) { if (v.width > 0 && v.height > 0) tiLe = v.width * v.pixelWidthHeightRatio / v.height }
            override fun onTracksChanged(t: Tracks) { val b = dang ?: return; if (phim && b.hinh == null && !t.isEmpty && !t.containsType(C.TRACK_TYPE_VIDEO)) { b.hinh = false; an(b); baoLa("Đã bỏ qua file chỉ có tiếng\n${b.ten}") } }
            override fun onPlayerError(e: PlaybackException) { val t = pf ?: return; val b = dang ?: return; if (++loiLien >= t.bai.size) { loiLien = 0; muon = false; baoLa("Không phát được bài nào trong tab này") } else { baoLa("Không phát được: ${b.tua}. Chuyển bài…"); buoc(1) } }
        })
        phien = MediaSession.Builder(ctx, object : ForwardingPlayer(m) { // nút qua bài ở màn hình khoá đi theo danh sách của app
            override fun getAvailableCommands() = super.getAvailableCommands().buildUpon().addAll(Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM).build()
            override fun isCommandAvailable(c: Int) = availableCommands.contains(c); override fun hasNextMediaItem() = true; override fun hasPreviousMediaItem() = true
            override fun seekToNext() = buoc(1); override fun seekToNextMediaItem() = buoc(1); override fun seekToPrevious() = buoc(-1); override fun seekToPreviousMediaItem() = buoc(-1)
        }).setId(app.name).setSessionActivity(PendingIntent.getActivity(ctx, app.ordinal, Intent(ctx, MainActivity::class.java).putExtra("app", app.name).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)).build()
    }
    private var tamDung = false
    fun datAm(v: Float) { am = v; may?.volume = v; cai.edit().putFloat(pre + "am", v).apply() }
    fun capGio() { val m = may ?: return; if (m.mediaItemCount == 0) return; gio = m.currentPosition; if (m.duration > 0) dai = m.duration
        val b = dang ?: return; if (phim && dai > 0 && System.currentTimeMillis() - lucNho > 5000) { lucNho = System.currentTimeMillis(); if (gio > 5000 && gio < dai - 5000) vtri.put(b.khoa, gio / 1000) else vtri.remove(b.khoa); ghi("pos", vtri) }; if (chay && System.currentTimeMillis() - lucCuoi > 10000) nhoCuoi() }
    private var lucNho = 0L; private var lucCuoi = 0L; private var choTiep = false
    private fun nhoCuoi() { lucCuoi = System.currentTimeMillis(); val t = pf ?: return; val b = dang ?: return; ghi("cuoi", JSONObject().put("tab", if (t === YEU) "yeu" else t.khoa).put("bai", b.khoa).put("gio", gio)) }
    private fun xemTiep() { val m = may ?: return; val b = dang ?: return; if (!phim || !choTiep) return; choTiep = false; val p = vtri.optLong(b.khoa) * 1000; if (p > 0 && p < m.duration - 5000 && m.currentPosition < 1000) { m.seekTo(p); baoLa("Xem tiếp từ ${gioNhac(p / 1000.0)}") } }

    fun phat(t: Tab, b: Bai, tai: Long = 0) {
        if (b !in t.bai) return; val m = mayPhat(); pf = t; dang = b; muon = true; gio = tai; dai = 0; choTiep = tai == 0L; tiLe = 16f / 9
        m.setMediaItem(MediaItem.Builder().setUri(b.uri).setMediaId(b.khoa).setMediaMetadata(MediaMetadata.Builder().setTitle(b.tua).setArtist(t.ten).setAlbumTitle(app.ten).setArtworkUri(Uri.parse("android.resource://${ctx.packageName}/${app.hinh}")).build()).build(), tai)
        m.setPlaybackSpeed(TOC[tocDo]); m.prepare(); m.play(); noiDichVu(); nhoCuoi(); cuonToi++
    }
    private fun noiDichVu() { if (noi == null) noi = MediaController.Builder(ctx, SessionToken(ctx, ComponentName(ctx, DichVuPhat::class.java))).setConnectionHints(Bundle().apply { putString("app", app.name) }).buildAsync() }
    fun buoc(d: Int) { val t = pf; if (t == null || t.bai.isEmpty()) { xem?.let { v -> v.bai.firstOrNull()?.let { phat(v, it) } }; return }
        val i = t.bai.indexOf(dang); if (i < 0) return phat(t, t.bai[0]); phat(t, t.bai[(i + d + t.bai.size) % t.bai.size]) }
    fun batTat() { val m = may; val b = dang; val t = pf; if (b == null || t == null) return buoc(1); if (m == null || m.mediaItemCount == 0) return phat(t, b, gio); if (m.playWhenReady && m.playbackState != Player.STATE_IDLE) { muon = false; m.pause() } else { if (m.playbackState == Player.STATE_IDLE) m.prepare(); muon = true; m.play() } }
    fun tua(ms: Long) { may?.let { it.seekTo(ms.coerceIn(0, maxOf(0, dai))); gio = it.currentPosition } }
    fun doiToc() { tocDo = (tocDo + 1) % TOC.size; may?.setPlaybackSpeed(TOC[tocDo]) }
    /** Dừng tạm mà vẫn nhớ là đang muốn phát (video khuất màn hình, mở bảng toMp4) */
    fun nghi() { val m = may ?: return; if (m.playWhenReady) { tamDung = true; m.pause(); tamDung = false; muon = true } }
    fun tiep() { val m = may ?: return; if (muon && !m.playWhenReady && m.mediaItemCount > 0 && dang != null) { if (m.playbackState == Player.STATE_IDLE) m.prepare(); m.play() } }
    fun quayLai() { hien = true; val kia = if (phim) NHAC else PHIM; if (!kia.chay) tiep() }
    private fun boDang() { muon = false; may?.let { it.stop(); it.clearMediaItems() }; pf = null; dang = null; gio = 0; dai = 0; chay = false }
    fun thoat() { nhoCuoi(); muon = false; may?.let { gio = it.currentPosition; it.stop(); it.clearMediaItems() }; chay = false; noi?.let { MediaController.releaseFuture(it) }; noi = null; phien?.release(); phien = null; may?.release(); may = null }

    /* ----- tab, sắp xếp, nhãn ----- */
    fun soSanh(k: String): Comparator<Bai> { val ten = Comparator<Bai> { a, b -> SO_TEN.compare(a.ten, b.ten) }; return when (k) { "new" -> compareByDescending<Bai> { it.sua }.then(ten); "old" -> compareBy<Bai> { it.sua }.then(ten); "za" -> ten.reversed(); else -> ten } }
    private fun kieuDau(k: String) = json(if (phim) "sort" else "sort3").optString(k).takeIf { it in XEP_NHAN } ?: if (phim) "az" else "new"
    fun doiXep(t: Tab) { t.xep = if (phim) (if (t.xep == "az") "za" else "az") else when (t.xep) { "new" -> "old"; "old" -> "az"; "az" -> "za"; else -> "new" }
        val k = if (phim) "sort" else "sort3"; ghi(k, json(k).put(t.khoa, t.xep)); t.bai = t.bai.sortedWith(soSanh(t.xep)); baoLa("Sắp xếp: ${XEP_TEN[t.xep]}"); sc.launch { t.cuon.scrollToItem(0) } }
    fun moTab(t: Tab) { xem = t }
    fun doiTen(t: Tab, v: String) { val s = v.trim(); if (s.isEmpty() || s == t.ten) return; t.ten = s; bi.put(t.khoa, s); ghi("alias", bi); baoLa("Đã đổi tên tab thành “$s”") }
    fun dongTab(t: Tab) { val i = tabs.indexOf(t); if (i < 0) return; val dangPhat = pf === t; val b = dang; val g = gio; tabs = tabs - t; if (dangPhat) boDang(); lamYeu(); if (xem === t) xem = tabs.getOrNull(minOf(i, tabs.size - 1)); ghiNguon()
        baoLa("Đã đóng tab ${t.ten}", "Hoàn tác") { tabs = tabs.toMutableList().apply { add(minOf(i, size), t) }; xem = t; lamYeu(); ghiNguon(); if (dangPhat && b != null) phat(t, b, g) } }
    fun nhanCua(b: Bai) = gan[b.khoa] ?: emptyList()
    fun doiNhan(b: Bai, id: String) { val n = nhanCua(b).let { if (id in it) it - id else it + id }; if (n.isEmpty()) gan.remove(b.khoa) else gan[b.khoa] = n; ghi("tags", JSONObject(gan.mapValues { JSONArray(it.value) })); lamYeu() }
    fun tenNhan(n: Nhan, v: String) { if (v.isNotBlank()) { n.ten = v.trim(); ghi("lname", JSONObject(nhan.associate { it.id to it.ten })) } }
    fun locNhan(id: String) { loc = id; cai.edit().putString(pre + "lab", id).apply(); lamYeu(); sc.launch { YEU.cuon.scrollToItem(0) } }
    fun lamYeu() { val thay = HashSet<String>(); yeuHet = tabs.flatMap { it.bai }.filter { nhanCua(it).isNotEmpty() && thay.add(it.khoa) }.sortedWith(soSanh("az")); YEU.bai = yeuHet.filter { loc in nhanCua(it) }; if (pf === YEU && dang != null && dang !in YEU.bai) dang = YEU.bai.firstOrNull { it.khoa == dang?.khoa } ?: dang }
    fun ghiLoi(b: Bai, v: String) { val s = v.trim().take(200); if (s.isEmpty()) loi.remove(b.khoa) else loi[b.khoa] = s; ghi("note", JSONObject(loi.toMap())) }
    fun an(b: Bai) { val i = pf?.bai?.indexOf(b) ?: -1; val dangNay = b === dang; val con = muon; tabs.forEach { t -> if (b in t.bai) t.bai = t.bai - b }; lamYeu(); if (b.nguon == "album") ghiNguon()
        if (dangNay) { val t = pf; if (t != null && t.bai.isNotEmpty()) { val k = t.bai[minOf(maxOf(i, 0), t.bai.size - 1)]; if (con) phat(t, k) else { may?.clearMediaItems(); dang = k; gio = 0; dai = 0 } } else boDang() } }

    /* ----- lấy bài từ máy ----- */
    private fun ghiNguon() = ghi("nguon", JSONArray(tabs.map { t -> JSONObject().put("kieu", t.kieu).put("cay", t.cay?.toString() ?: "").put("album", if (t.kieu == "album") JSONArray(t.bai.map { it.uri.toString() }) else JSONArray()) }))
    private fun hopTen(n: String) = !n.startsWith(".") && hop.matches(n)
    private fun docCay(u: Uri): Pair<String, List<Bai>> { val r = ctx.contentResolver; val g = DocumentsContract.getTreeDocumentId(u); val P = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_SIZE, DocumentsContract.Document.COLUMN_LAST_MODIFIED, DocumentsContract.Document.COLUMN_MIME_TYPE)
        val ten = r.query(DocumentsContract.buildDocumentUriUsingTree(u, g), P, null, null, null)?.use { if (it.moveToFirst()) it.getString(1) else null } ?: "Thư mục"; val L = ArrayList<Bai>()
        r.query(DocumentsContract.buildChildDocumentsUriUsingTree(u, g), P, null, null, null)?.use { c -> while (c.moveToNext()) { val n = c.getString(1) ?: continue; if (c.getString(4) != DocumentsContract.Document.MIME_TYPE_DIR && hopTen(n)) L.add(Bai(n, DocumentsContract.buildDocumentUriUsingTree(u, c.getString(0)), c.getLong(2), c.getLong(3), ten, "cay")) } }; return ten to L }
    private fun docKho(): List<Bai> { val L = ArrayList<Bai>(); fun lay(goc: Uri, loc: String?) { val moi = Build.VERSION.SDK_INT >= 29; ctx.contentResolver.query(goc, arrayOf("_id", "_display_name", "_size", "date_modified", if (moi) "relative_path" else "_data"), loc, null, null)?.use { c -> while (c.moveToNext()) { val n = c.getString(1) ?: continue; if (!hopTen(n)) continue; val d = c.getString(4) ?: ""; L.add(Bai(n, ContentUris.withAppendedId(goc, c.getLong(0)), c.getLong(2), c.getLong(3) * 1000, if (moi) d.trimEnd('/') else d.substringBeforeLast('/').removePrefix("/storage/emulated/0/"), "kho")) } } }
        lay(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, null); if (!phim) lay(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, "is_ringtone=0 AND is_notification=0 AND is_alarm=0"); return L }
    private fun docAlbum(us: List<Uri>): List<Bai> = us.mapNotNull { u -> runCatching { docMot(u) }.getOrNull() }
    private fun docMot(u: Uri): Bai? = ctx.contentResolver.query(u, null, null, null, null)?.use { c ->
        if (!c.moveToFirst()) return null
        val s = { k: String -> val i = c.getColumnIndex(k); if (i >= 0 && !c.isNull(i)) c.getString(i) else null }
        val n = s("_display_name") ?: ("Video " + u.lastPathSegment + ".mp4")
        val sua = s("datetaken")?.toLongOrNull() ?: ((s("date_modified")?.toLongOrNull() ?: 0L) * 1000)
        Bai(if ('.' in n) n else "$n.mp4", u, s("_size")?.toLongOrNull() ?: 0, sua, "", "album")
    }
    private fun datTen(k: String, r: String) = bi.optString(k).ifEmpty { r }
    private fun them(t: Tab, L: List<Bai>): Int { val co = t.bai.mapTo(HashSet()) { it.khoa }; val moi = L.filter { co.add(it.khoa) }; t.bai = (t.bai + moi).sortedWith(soSanh(t.xep)); return moi.size }
    fun themCay(u: Uri) = nhap("", u) { docCay(u) }
    fun themAlbum(us: List<Uri>) { us.forEach { runCatching { ctx.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) } }; nhap("album", null) { ALBUM to docAlbum(us) } }
    fun quet() = nhap("all", null) { TATCA to docKho() }
    private fun nhap(kieu: String, cay: Uri?, doc: () -> Pair<String, List<Bai>>) { dangQuet = true; if (cay != null) runCatching { ctx.contentResolver.takePersistableUriPermission(cay, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
        sc.launch { val kq = withContext(Dispatchers.IO) { runCatching(doc) }; dangQuet = false; val (goc, L) = kq.getOrNull() ?: return@launch baoLa("Không đọc được, bấm lại"); if (L.isEmpty()) return@launch baoLa(if (kieu == "album") (if (phim) "Không có video nào phát được" else "Không có bài nào phát được") else "Không thấy ${if (phim) "video" else "bài"} nào ${if (kieu == "all") "trong máy" else "ngay trong “$goc”"}")
            var t = tabs.firstOrNull { if (kieu.isNotEmpty()) it.kieu == kieu else it.cay == cay }; val moi = t == null; if (t == null) { val k = if (kieu.isNotEmpty()) "*$kieu" else "$goc|$cay"; t = Tab(++seq, kieu, goc, k, datTen(k, goc), kieuDau(k), cay); tabs = tabs + t }
            if (kieu != "all") tabs.firstOrNull { it.kieu == "all" }?.let { x -> tabs = tabs - x; if (pf === x) boDang() }
            val n = them(t, L); lamYeu(); ghiNguon(); xem = t; val don = if (phim) "video" else "bài"; baoLa(if (moi) "Tab mới “${t.ten}” · ${t.bai.size} $don" else if (n > 0) "Thêm $n $don vào “${t.ten}”" else "“${t.ten}” không có $don mới"); if (pf == null) t.bai.firstOrNull()?.let { phat(t, it) }; if (phim) locTieng(t) } }
    /** Mở app: lấy lại các tab và bài đang nghe dở của lần trước, chưa tự phát */
    fun napLai() { if (napRoi) return; napRoi = true; val a = runCatching { JSONArray(cai.getString(pre + "nguon", "[]")) }.getOrDefault(JSONArray()); if (a.length() == 0) return; dangQuet = true
        sc.launch { val L = withContext(Dispatchers.IO) { (0 until a.length()).mapNotNull { i -> val j = a.getJSONObject(i); val kieu = j.getString("kieu"); val cay = j.optString("cay").takeIf { it.isNotEmpty() }?.let(Uri::parse); runCatching { val (goc, b) = when (kieu) { "album" -> ALBUM to docAlbum(j.getJSONArray("album").let { x -> (0 until x.length()).map { Uri.parse(x.getString(it)) } }); "all" -> TATCA to docKho(); else -> docCay(cay!!) }; val k = if (kieu.isNotEmpty()) "*$kieu" else "$goc|$cay"; val xep = kieuDau(k); Tab(++seq, kieu, goc, k, datTen(k, goc), xep, cay).also { t -> t.bai = b.distinctBy { it.khoa }.sortedWith(soSanh(xep)) } }.getOrNull() }.filter { it.bai.isNotEmpty() } }; dangQuet = false
            tabs = tabs + L.filter { m -> tabs.none { it.khoa == m.khoa } }; lamYeu(); if (xem == null) { val c = json("cuoi"); val t = if (c.optString("tab") == "yeu") YEU else tabs.firstOrNull { it.khoa == c.optString("tab") }; xem = t ?: tabs.firstOrNull(); val b = t?.bai?.firstOrNull { it.khoa == c.optString("bai") }; if (t != null && b != null && pf == null) { pf = t; dang = b; gio = c.optLong("gio"); cuonToi++ } }
            if (phim) L.forEach { locTieng(it) } } }
    private fun locTieng(t: Tab) { sc.launch { val bo = withContext(Dispatchers.IO) { t.bai.filter { it.hinh == null && it.duoi in setOf("MP4", "M4V", "MOV", "3GP") }.filter { b -> val r = MediaMetadataRetriever(); b.hinh = try { r.setDataSource(ctx, b.uri); r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes" } catch (e: Exception) { null } finally { runCatching { r.release() } }; b.hinh == false } }; if (bo.isEmpty()) return@launch
        val s = bo.toSet(); tabs.forEach { x -> x.bai = x.bai.filter { it === dang || it !in s } }; dang?.let { if (it in s) an(it) }; lamYeu(); if (t.bai.isEmpty() && t in tabs) { tabs = tabs - t; if (xem === t) xem = tabs.lastOrNull(); ghiNguon(); baoLa("Không có video nào có hình trong “${t.ten}”") } else baoLa("Đã bỏ qua ${bo.size} file chỉ có tiếng") } }

    /* ----- xoá, dời, mở bằng app khác ----- */
    fun xoa(b: Bai) { if (b.nguon == "album") { an(b); return baoLa("Đã bỏ khỏi danh sách\nVideo vẫn còn trong ứng dụng Ảnh", ms = 4000) }; val xong = { an(b); baoLa("Đã Xoá\n${b.ten}", ms = 4000) }; val cr = ctx.contentResolver
        if (b.nguon == "cay") lam(b, xong) { DocumentsContract.deleteDocument(cr, b.uri) } else if (Build.VERSION.SDK_INT >= 30) xinHoi = MediaStore.createDeleteRequest(cr, listOf(b.uri)).intentSender to { ok -> if (ok) xong() } else lam(b, xong) { cr.delete(b.uri, null, null) > 0 } }
    fun xoaSau(b: Bai) { val xong = { an(b); baoLa("Đã Vào ToDelete\n${b.ten}", ms = 4000) }; val cr = ctx.contentResolver; val v = ContentValues().apply { put("relative_path", b.dir.trimEnd('/') + "/ToDelete/") }
        when { b.nguon == "album" -> xoa(b); b.nguon == "cay" -> lam(b, xong) { val cay = tabs.first { b in it.bai }.cay!!; val g = DocumentsContract.getTreeDocumentId(cay); val goc = DocumentsContract.buildDocumentUriUsingTree(cay, g)
                val co = cr.query(DocumentsContract.buildChildDocumentsUriUsingTree(cay, g), arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { c -> var r: Uri? = null; while (c.moveToNext()) if (c.getString(1) == "ToDelete") r = DocumentsContract.buildDocumentUriUsingTree(cay, c.getString(0)); r }
                DocumentsContract.moveDocument(cr, b.uri, goc, co ?: DocumentsContract.createDocument(cr, goc, DocumentsContract.Document.MIME_TYPE_DIR, "ToDelete")!!) != null }
            Build.VERSION.SDK_INT >= 30 -> xinHoi = MediaStore.createWriteRequest(cr, listOf(b.uri)).intentSender to { ok -> if (ok) lam(b, xong) { cr.update(b.uri, v, null, null) > 0 } }
            Build.VERSION.SDK_INT >= 29 -> lam(b, xong) { cr.update(b.uri, v, null, null) > 0 }
            else -> lam(b, xong) { val f = cr.query(b.uri, arrayOf("_data"), null, null, null)!!.use { it.moveToFirst(); File(it.getString(0)) }; val d = File(f.parentFile, "ToDelete").apply { mkdirs() }; val m = File(d, f.name); f.renameTo(m).also { if (it) android.media.MediaScannerConnection.scanFile(ctx, arrayOf(f.path, m.path), null, null) } } } }
    private fun lam(b: Bai, xong: () -> Unit, viec: () -> Boolean) { sc.launch { val r = withContext(Dispatchers.IO) { runCatching(viec) }; val e = r.exceptionOrNull(); if (r.getOrDefault(false)) xong() else if (Build.VERSION.SDK_INT >= 29 && e is RecoverableSecurityException) xinHoi = e.userAction.actionIntent.intentSender to { ok -> if (ok) lam(b, xong, viec) } else baoLa("Không làm được với tệp này\n${b.ten}", ms = 4000) } }
    fun moNgoai(c: Context, b: Bai) { val loai = c.contentResolver.getType(b.uri) ?: if (b.duoi in setOf("MP4", "M4V", "MOV", "WEBM", "MKV", "3GP")) "video/*" else "audio/*"; runCatching { c.startActivity(Intent.createChooser(Intent(Intent.ACTION_VIEW).setDataAndType(b.uri, loai).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), b.ten)) }.onFailure { baoLa("Không có app nào mở được tệp này") } }
}

/** Giữ nhạc chạy khi tắt màn hình, kèm nút ở màn hình khoá và thanh thông báo */
@androidx.annotation.OptIn(UnstableApi::class)
class DichVuPhat : MediaSessionService() {
    override fun onGetSession(i: MediaSession.ControllerInfo): MediaSession? { val a = i.connectionHints.getString("app"); return if (a == App.VIDEX.name) Phat.PHIM.phien else if (a == App.REMIX.name) Phat.NHAC.phien else (if (Phat.PHIM.chay) Phat.PHIM.phien else null) ?: Phat.NHAC.phien ?: Phat.PHIM.phien }
}
