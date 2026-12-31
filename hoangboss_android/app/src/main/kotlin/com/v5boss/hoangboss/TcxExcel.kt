package com.v5boss.hoangboss

import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import org.w3c.dom.Document
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.text.Normalizer
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.math.max
import kotlin.math.min

/** xuất, nhập Excel cùng mẫu với TCX.app nên file bên nào làm ra bên kia cũng đọc được
 *  sheet "Khách" để sửa, sheet ẩn "_goc" giữ giá trị lúc xuất: ô nào khác _goc mới là ô Boss sửa · khách không có trong file thì giữ nguyên */
object Excel {
    private class C(val k: String, val ten: String, val kieu: Char)          // c = chữ, t = tiền, n = ngày
    private val COT = listOf(C("C", "Loại", 'c'), C("D", "Tên", 'c'), C("E", "Tiền", 't'), C("F", "Ngày đóng", 'n'), C("H", "Hẹn", 'n'), C("B", "Ngày vay", 'n'), C("I", "SĐT", 'c'), C("J", "Lãi tuần", 't'), C("K", "Ghi chú 1", 'c'), C("L", "Ghi chú 2", 'c'), C("ma", "Mã", 'c'))
    private val TRONG = setOf("H", "I", "J", "K", "L"); private val GOC = LocalDate.of(1899, 12, 30)
    class Sua(val ma: String, val o: Map<String, String>); class So(val sua: List<Sua>, val them: List<Map<String, String>>, val sai: Int)
    private fun lay(r: Khach, k: String) = when (k) { "C" -> r.C; "D" -> r.D; "E" -> if (r.E == 0L) "" else "${r.E}"; "F" -> r.F; "H" -> r.H; "B" -> r.B; "I" -> r.I; "J" -> if (r.J == 0L) "" else "${r.J}"; "K" -> r.K; "L" -> r.L; else -> r.ma }
    private fun raSo(t: String): Long? { val m = Regex("""^\s*(\d{1,2})/(\d{1,2})/(\d{4})\s*$""").find(t) ?: return null; val (a, b, c) = m.destructured; return Lich.tao(c.toInt(), b.toInt(), a.toInt())?.let { it.toEpochDay() - GOC.toEpochDay() } }
    private fun gon(s: String) = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD).replace(Regex("[\\u0300-\\u036f]"), "").replace('đ', 'd').replace(Regex("\\s+"), " ").trim()
    /** một ô về cùng một dạng để so · Excel ghi số thì so = số đó */
    private fun chuan(k: String, v: String, so: Double?, doc: (String) -> LocalDate?): String { val t = v.replace(Regex("\r\n?"), "\n").trim(); return when (k) {
        "E", "J" -> (if (so != null) Math.round(so) else soNguyen(t)).let { if (it == 0L) "" else "$it" }
        "B", "F", "H" -> if (so != null) (if (so > 20000 && so < 80000) Lich.s(GOC.plusDays(so.toLong())) else t) else doc(t)?.let { Lich.s(it) } ?: t
        "I" -> if (t.any { it in 'a'..'z' || it in 'A'..'Z' }) t else { val n = (if (so != null) "${so.toLong()}" else t).filter { it.isDigit() }; if (so != null && n.length == 9) "0$n" else n }      // Excel nuốt số 0 đầu
        "C", "ma" -> t.uppercase(); else -> t } }

    // ── ghi
    private const val DAU = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n"; private const val NS = "http://schemas.openxmlformats.org/spreadsheetml/2006/main"; private const val LK = "http://schemas.openxmlformats.org/officeDocument/2006/relationships"; private const val GOI = "http://schemas.openxmlformats.org/package/2006/"
    private fun xml(s: String) = s.replace(Regex("[\\u0000-\\u0008\\u000b\\u000c\\u000e-\\u001f\\ufffe\\uffff]"), "").replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
    private class Kieu { val ds = ArrayList<String>(); fun lay(k: String): Int { val i = ds.indexOf(k); if (i >= 0) return i; ds.add(k); return ds.size - 1 }; init { lay("0|1F2923||") }
        private fun sang(m: String) = m.chunked(2).joinToString("") { val v = it.toInt(16); "%02X".format(Math.round(v + (255 - v) * .27).toInt()) }
        fun xml(): String { val phong = ArrayList<String>(); val nen = arrayListOf("", "-"); val vien = arrayListOf(""); val xf = StringBuilder(); fun vt(a: ArrayList<String>, v: String): Int { val i = a.indexOf(v); if (i >= 0) return i; a.add(v); return a.size - 1 }
            ds.forEachIndexed { i, k -> val p = k.split("|"); val n = if (p[2].isNotEmpty()) vt(nen, p[2]) else 0; xf.append("<xf numFmtId=\"${p[0]}\" fontId=\"${vt(phong, p[1])}\" fillId=\"$n\" borderId=\"${if (i > 0) vt(vien, if (p[2].isNotEmpty()) sang(p[2]) else "C4E4CA") else 0}\" xfId=\"0\" applyNumberFormat=\"1\" applyFont=\"1\" applyFill=\"1\" applyBorder=\"1\" applyAlignment=\"1\"><alignment vertical=\"center\"${if (p[3].isNotEmpty()) " horizontal=\"${p[3]}\"" else ""}/></xf>") }
            return DAU + "<styleSheet xmlns=\"$NS\"><numFmts count=\"2\"><numFmt numFmtId=\"164\" formatCode=\"dd/mm/yyyy\"/><numFmt numFmtId=\"165\" formatCode=\"[&gt;=1000000]#\\.###\\.##0;[&gt;=1000]#\\.##0;0\"/></numFmts><fonts count=\"${phong.size}\">" + phong.joinToString("") { "<font><sz val=\"12\"/><color rgb=\"FF$it\"/><name val=\"Arial\"/><family val=\"2\"/></font>" } + "</fonts><fills count=\"${nen.size}\">" + nen.joinToString("") { "<fill>" + (if (it.length > 1) "<patternFill patternType=\"solid\"><fgColor rgb=\"FF$it\"/><bgColor indexed=\"64\"/></patternFill>" else "<patternFill patternType=\"${if (it.isEmpty()) "none" else "gray125"}\"/>") + "</fill>" } + "</fills><borders count=\"${vien.size}\">" +
                vien.joinToString("") { m -> "<border>" + listOf("left", "right", "top", "bottom").joinToString("") { if (m.isNotEmpty()) "<$it style=\"thin\"><color rgb=\"FF$m\"/></$it>" else "<$it/>" } + "<diagonal/></border>" } + "</borders><cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs><cellXfs count=\"${ds.size}\">$xf</cellXfs><cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles></styleSheet>" } }
    private fun bang(H: List<Khach>, goc: Boolean, K: Kieu, so: SoKhach): String {
        fun kieu(c: C, r: Khach?): Int { if (goc) return 0; var n = ""; var t = "1F2923"; if (r != null) { val l = loaiCua(so.loai(r)); val dh = so.doc(r.H)
                if (c.k in listOf("C", "D", "E", "B")) { n = l.nen.drop(1); t = l.chu.drop(1) } else if (c.k == "F") { n = "A84D51"; t = "FFFFFF" } else if (c.k == "H" && r.H.isNotEmpty() && dh != null) { if (dh < so.NAY) { n = "F9E8E9"; t = "B82B35" } else if (dh == so.NAY) { n = "E3F0FD"; t = "2461D7" } else { n = "EEF0F3"; t = "4B5261" } } else if ((c.k == "I" || c.k == "ma") && lay(r, c.k).isNotEmpty()) { n = "FAC775"; t = "633806" } }
            return K.lay("${when (c.kieu) { 'c' -> 49; 't' -> 165; else -> 164 }}|$t|$n|${if (c.k in listOf("D", "K", "L")) "left" else "center"}") }
        val dauS = if (goc) 0 else K.lay("0|FFFFFF|2F8F42|center"); val cao = if (goc) "" else " ht=\"20\" customHeight=\"1\""; val h = StringBuilder("<row r=\"1\"$cao>"); fun ten(i: Int): Char { return 'A' + i }
        COT.forEachIndexed { i, c -> h.append("<c r=\"${ten(i)}1\" t=\"inlineStr\" s=\"$dauS\"><is><t>${xml(c.ten)}</t></is></c>") }; h.append("</row>")
        H.forEachIndexed { n, r -> h.append("<row r=\"${n + 2}\"$cao>"); COT.forEachIndexed { i, c -> val v = lay(r, c.k); val o = "<c r=\"${ten(i)}${n + 2}\" s=\"${kieu(c, r)}\""; val s = if (c.kieu == 'n') raSo(v)?.toString() else if (c.kieu == 't') v.ifEmpty { null } else null
            h.append(if (s != null) "$o><v>$s</v></c>" else if (c.kieu != 't' && v.isNotEmpty()) "$o t=\"inlineStr\"><is><t xml:space=\"preserve\">${xml(v)}</t></is></c>" else "$o/>") }; h.append("</row>") }
        val p = Paint().apply { typeface = Typeface.SANS_SERIF; textSize = 16f }; val s0 = p.measureText("0")
        val cols = if (goc) "" else "<cols>" + COT.mapIndexed { i, c -> var m = p.measureText(c.ten); H.forEach { r -> val v = lay(r, c.k); if (v.isNotEmpty()) m = max(m, p.measureText(if (c.kieu == 't') tien(v.toLong()) else v)) }; "<col min=\"${i + 1}\" max=\"${i + 1}\" width=\"${Math.round((min(m, 480f) + 12) / s0 * 100) / 100.0}\" style=\"${kieu(c, null)}\" customWidth=\"1\"/>" }.joinToString("") + "</cols>"
        return DAU + "<worksheet xmlns=\"$NS\"><sheetViews><sheetView workbookViewId=\"0\"${if (goc) "" else " tabSelected=\"1\""}><pane ySplit=\"1\" topLeftCell=\"A2\" activePane=\"bottomLeft\" state=\"frozen\"/></sheetView></sheetViews>$cols<sheetData>$h</sheetData>${if (goc) "" else "<ignoredErrors><ignoredError sqref=\"A1:${ten(COT.size - 1)}${H.size + 1}\" numberStoredAsText=\"1\"/></ignoredErrors>"}</worksheet>" }
    fun xuat(H: List<Khach>, so: SoKhach): ByteArray { val K = Kieu(); val s1 = bang(H, false, K, so); val s2 = bang(H, true, K, so); val SM = "application/vnd.openxmlformats-officedocument.spreadsheetml."
        fun rel(l: List<Pair<String, String>>) = DAU + "<Relationships xmlns=\"${GOI}relationships\">" + l.mapIndexed { i, x -> "<Relationship Id=\"rId${i + 1}\" Type=\"$LK/${x.first}\" Target=\"${x.second}\"/>" }.joinToString("") + "</Relationships>"
        val ra = ByteArrayOutputStream(); ZipOutputStream(ra).use { z -> fun ghi(t: String, d: String) { z.putNextEntry(ZipEntry(t)); z.write(d.toByteArray()); z.closeEntry() }
            ghi("[Content_Types].xml", DAU + "<Types xmlns=\"${GOI}content-types\"><Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/><Default Extension=\"xml\" ContentType=\"application/xml\"/><Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.ms-excel.sheet.macroEnabled.main+xml\"/><Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"${SM}worksheet+xml\"/><Override PartName=\"/xl/worksheets/sheet2.xml\" ContentType=\"${SM}worksheet+xml\"/><Override PartName=\"/xl/styles.xml\" ContentType=\"${SM}styles+xml\"/></Types>")
            ghi("_rels/.rels", rel(listOf("officeDocument" to "xl/workbook.xml"))); ghi("xl/workbook.xml", DAU + "<workbook xmlns=\"$NS\" xmlns:r=\"$LK\"><sheets><sheet name=\"Khách\" sheetId=\"1\" r:id=\"rId1\"/><sheet name=\"_goc\" sheetId=\"2\" state=\"hidden\" r:id=\"rId2\"/></sheets></workbook>")
            ghi("xl/_rels/workbook.xml.rels", rel(listOf("worksheet" to "worksheets/sheet1.xml", "worksheet" to "worksheets/sheet2.xml", "styles" to "styles.xml"))); ghi("xl/styles.xml", K.xml()); ghi("xl/worksheets/sheet1.xml", s1); ghi("xl/worksheets/sheet2.xml", s2) }; return ra.toByteArray() }

    // ── đọc
    private class O(val chu: String, val so: Double?)
    private fun the(x: Element, t: String): List<Element> { val l = x.getElementsByTagNameNS("*", t); return (0 until l.length).map { l.item(it) as Element } }
    private fun gomChu(x: Element) = the(x, "t").filter { it.parentNode.localName != "rPh" }.joinToString("") { it.textContent }
    private fun hang(x: Element, ss: List<String>) = the(x, "row").map { r -> val o = LinkedHashMap<Int, O>(); var i = -1; the(r, "c").forEach { c -> val m = Regex("^[A-Z]+").find(c.getAttribute("r"))?.value; val t = c.getAttribute("t"); val v = the(c, "v").firstOrNull()?.textContent; i = m?.fold(0) { a, k -> a * 26 + (k - 'A' + 1) }?.minus(1) ?: (i + 1)
        if (t == "inlineStr") o[i] = O(gomChu(c), null) else if (v != null && t != "e") o[i] = if (t == "s") O(ss.getOrElse(v.toInt()) { "" }, null) else if (t == "str" || t == "b") O(v, null) else O(v, v.toDoubleOrNull()) }; o }
    private fun doiCot(h: List<Map<Int, O>>, doc: (String) -> LocalDate?): List<Map<String, String>>? { for (n in 0 until min(h.size, 10)) { val cho = HashMap<String, Int>(); h[n].forEach { (i, v) -> COT.forEach { c -> if (gon(v.chu) == gon(c.ten) && c.k !in cho) cho[c.k] = i } }
            if ("D" in cho && "ma" in cho && "E" in cho) return h.drop(n + 1).map { x -> COT.filter { it.k in cho }.associate { c -> c.k to (x[cho[c.k]!!]?.let { chuan(c.k, it.chu, it.so, doc) } ?: "") } }.filter { r -> listOf("D", "ma", "E", "I").any { !r[it].isNullOrEmpty() } } }; return null }
    /** đọc file rồi so với bảng đang có, chưa sửa gì */
    fun doc(b: ByteArray, so: SoKhach): So { val tep = HashMap<String, ByteArray>(); var tong = 0L; try { ZipInputStream(ByteArrayInputStream(b)).use { z -> while (true) { val e = z.nextEntry ?: break; if (e.name.endsWith(".xml") || e.name.endsWith(".rels")) { val r = ByteArrayOutputStream(); val d = ByteArray(16384); while (true) { val n = z.read(d); if (n < 0) break; tong += n; if (tong > 60_000_000) throw LoiTcx("File Excel lớn quá"); r.write(d, 0, n) }; tep[e.name] = r.toByteArray() } } } } catch (e: java.io.IOException) { throw LoiTcx("File Excel không mở được") }
        fun mo(t: String): Element? { val u = tep[t] ?: return null; if (String(u, 0, min(u.size, 2000)).contains("<!DOCTYPE", true)) throw LoiTcx("File Excel bị hỏng"); return try { (DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }.newDocumentBuilder().parse(ByteArrayInputStream(u)) as Document).documentElement } catch (e: Exception) { throw LoiTcx("File Excel bị hỏng") } }
        val wb = mo("xl/workbook.xml") ?: throw LoiTcx("File Excel không mở được"); val re = mo("xl/_rels/workbook.xml.rels") ?: throw LoiTcx("File Excel không mở được"); val ss = mo("xl/sharedStrings.xml")?.let { the(it, "si").map(::gomChu) } ?: emptyList()
        val dich = the(re, "Relationship").associate { r -> val t = r.getAttribute("Target"); r.getAttribute("Id") to if (t.startsWith("/")) t.drop(1) else "xl/$t" }; var ds: List<Map<String, String>>? = null; var goc: List<Map<String, String>>? = null
        the(wb, "sheet").forEach { s -> val la = s.getAttribute("name") == "_goc"; if (!la && (ds != null || "idden" in s.getAttribute("state"))) return@forEach; val x = mo(dich[s.getAttributeNS(LK, "id").ifEmpty { s.getAttribute("r:id") }] ?: return@forEach) ?: return@forEach; val k = doiCot(hang(x, ss), so::doc); if (la) goc = k else ds = k }
        return soSanh(so, ds ?: throw LoiTcx("File này không đúng mẫu, Boss bấm Xuất Excel trước để có mẫu"), goc) }
    private fun soSanh(so: SoKhach, ds: List<Map<String, String>>, gocL: List<Map<String, String>>?): So { val d = so::doc; 
        fun cu(r: Khach, k: String): String { return chuan(k, lay(r, k), null, d) }
        fun khoa(f: (String) -> String): String { return listOf(gon(f("D")), f("I"), f("B"), f("E")).joinToString("|") }
        val co = so.H.associateBy { it.ma.uppercase() }; val day = so.H.map { r -> khoa { k -> cu(r, k) } }.toHashSet(); val goc = gocL?.associateBy { it["ma"] ?: "" }; val gap = HashSet<String>(); val sua = ArrayList<Sua>(); val them = ArrayList<Map<String, String>>(); var sai = 0
        ds.forEach { x -> val ma = x["ma"] ?: ""; val moi = ma.isNotEmpty() && ma !in gap; val r = if (moi) co[ma] else null; val g = goc?.get(ma); if (moi && r == null && g != null) { gap.add(ma); return@forEach }          // đã xoá trong app sau khi xuất thì không dựng lại
            if (r != null) { gap.add(ma); val o = LinkedHashMap<String, String>(); for (c in COT) { val k = c.k; val v = x[k] ?: continue; if (k == "ma" || g != null && g[k] == v || v.isEmpty() && k !in TRONG) continue; if (k == "C" && !Regex("K[1-6]").matches(v) || (k == "B" || k == "F") && raSo(v) == null) { sai++; continue }; if (v != cu(r, k)) o[k] = v }; if (o.isNotEmpty()) sua.add(Sua(r.ma, o)); return@forEach }
            if (x["D"].isNullOrEmpty() || x["E"].isNullOrEmpty() || raSo(x["B"] ?: "") == null) { sai++; return@forEach }; if (!day.add(khoa { x[it] ?: "" })) return@forEach
            val m = HashMap(x); if (!DoiKhach.maDung(ma) || ma in gap) m["ma"] = "" else gap.add(ma); if (!Regex("K[1-6]").matches(m["C"] ?: "")) m["C"] = "K1"; if (raSo(m["F"] ?: "") == null) m["F"] = m["B"]!!; them.add(m) }
        return So(sua, them, sai) }
    private fun ghi(r: Khach, k: String, v: String) { when (k) { "E" -> r.E = v.toLongOrNull() ?: 0; "J" -> r.J = v.toLongOrNull() ?: 0; "ma" -> {}; else -> DoiKhach.dat(r, k, v) } }
    fun ap(so: SoKhach, k: So) { k.sua.forEach { s -> so.H.firstOrNull { it.ma == s.ma }?.let { r -> s.o.forEach { (c, v) -> ghi(r, c, v); if (c == "C") r.vang = 0 } } }; k.them.take(max(0, DEM_GOC - so.H.size)).forEach { m -> val r = Khach(++so.dem); m.forEach { (c, v) -> ghi(r, c, v) }; r.ma = m["ma"]!!.ifEmpty { so.maMoi() }; so.H.add(r) }; so.laiTay.clear(); so.xepLai() }
}

/** chỗ chọn nơi lưu file ra và chọn file Excel để nhập */
@Composable fun NapFile(p: Trang) { val t = p.t; val ctx = p.ctx; var cho by remember { mutableStateOf<ByteArray?>(null) }
    fun luu(u: android.net.Uri?) { val b = cho; cho = null; if (u == null || b == null) return; t.nenLam { val ok = withContext(t.nen) { runCatching { ctx.contentResolver.openOutputStream(u, "wt")!!.use { it.write(b) } }.isSuccess }; if (!ok) t.canBao("Chưa lưu được file") } }
    val raXl = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/vnd.ms-excel.sheet.macroEnabled.12"), ::luu); val raJ = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json"), ::luu)
    val vao = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) t.nenLam { try { val k = withContext(t.nen) { val b = ctx.contentResolver.openInputStream(u)!!.use { it.readBytes() }; Excel.doc(b, t.so) }; p.mo(Hop("nhapxl", Rect(p.W - 87, 3.5f, p.W - 47, 41.5f), a = k)) } catch (e: CancellationException) { throw e } catch (e: Exception) { t.canBao((e as? LoiTcx)?.message ?: "File Excel không mở được") } } }
    DisposableEffect(p) { p.raFile = { ten, kieu, b -> cho = b; if (runCatching { if (kieu == "application/json") raJ.launch(ten) else raXl.launch(ten) }.isFailure) t.canBao("Máy không có chỗ lưu file") }; p.vaoFile = { if (runCatching { vao.launch(arrayOf("*/*")) }.isFailure) t.canBao("Máy không mở được file") }; onDispose { } } }
