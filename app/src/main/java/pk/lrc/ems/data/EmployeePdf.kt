package pk.lrc.ems.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import coil.imageLoader
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import pk.lrc.ems.R
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Employee record fields, cleaned up for display / PDF (no status flag, no salary). */
object EmployeeRecord {
    /** Database columns never shown in the app record or the PDF. */
    private val hidden = setOf("status", "salary", "password", "isread", "id", "regdate", "basicsalary", "grosssalary", "netsalary")

    private val niceLabels = mapOf(
        "empid" to "Employee ID", "firstname" to "First Name", "lastname" to "Last Name", "fathername" to "Father's Name",
        "nicnumber" to "CNIC Number", "emailid" to "Email", "gender" to "Gender", "dob" to "Date of Birth",
        "department" to "Department", "designation" to "Designation", "address" to "Address", "city" to "City",
        "country" to "Country", "phonenumber" to "Mobile Number", "joiningdate" to "Date of Joining",
        "ssc" to "SSC (Matric)", "sscpassingyear" to "SSC Passing Year", "hsc" to "HSC (Intermediate)",
        "hscpassingyear" to "HSC Passing Year", "graduation" to "Graduation", "graduationpassingyear" to "Graduation Passing Year",
    )

    fun key(label: String) = label.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }

    private fun hide(k: String) = k in hidden || k.contains("salary") || k.contains("payroll")

    fun map(d: EmployeeDetail): Map<String, String> =
        d.fields.associate { key(it.label) to it.value.trim() }.filterKeys { !hide(it) }

    fun value(k: String, v: String): String = when (k) {
        "nicnumber" -> pk.lrc.ems.ui.components.formatCnic(v)
        "phonenumber", "mobileno", "mobile" -> pk.lrc.ems.ui.components.formatMobile(v)
        else -> v
    }

    /** Rows for the in-app record card: nice labels, formatted CNIC / mobile, hidden columns removed. */
    fun rows(d: EmployeeDetail): List<LabelValue> = d.fields.mapNotNull { f ->
        val k = key(f.label)
        if (hide(k) || f.value.isBlank()) null else LabelValue(niceLabels[k] ?: f.label.replaceFirstChar { it.uppercase() }, value(k, f.value.trim()))
    }
}

/** Builds the official "Employee Record Form" PDF (same layout as the portal print page). */
object EmployeePdf {
    private const val W = 595 // A4 in points
    private const val H = 842
    private val Brand = Color.parseColor("#05301F")
    private val Gold = Color.parseColor("#EDB745")
    private val TextC = Color.parseColor("#2C3E36")
    private val BorderC = Color.parseColor("#E0E0E0")
    private val Zebra = Color.parseColor("#F9FBFA")

    fun fileName(d: EmployeeDetail): String {
        val id = d.employee.empId.ifBlank { d.employee.id.toString() }.replace(Regex("[^A-Za-z0-9_-]"), "")
        return "Employee-Record-$id.pdf"
    }

    suspend fun build(context: Context, d: EmployeeDetail): File = withContext(Dispatchers.IO) {
        val m = EmployeeRecord.map(d)
        fun v(k: String) = EmployeeRecord.value(k, m[k].orEmpty())
        val photo = d.employee.photo?.let { loadBitmap(context, it) }
        val logo = BitmapFactory.decodeResource(context.resources, R.drawable.lrc_logo)

        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(W, H, 1).create())
        val c = page.canvas
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // ---------- header ----------
        p.color = Brand
        c.drawRect(0f, 0f, W.toFloat(), 92f, p)
        p.color = Gold
        c.drawRect(0f, 92f, W.toFloat(), 96f, p)
        p.color = Color.WHITE
        c.drawRoundRect(RectF(30f, 16f, 90f, 76f), 6f, 6f, p)
        if (logo != null) drawFit(c, logo, RectF(33f, 19f, 87f, 73f))
        text(c, "LRC (PRIVATE) LIMITED", 104f, 44f, 20f, Color.WHITE, bold = true)
        layout(
            c, "Bungalow No. D-133, KDA Scheme No.5, Block 4, Clifton, Karachi | (+92-21) 35823391-2 | info@lrcpk.com",
            104f, 54f, 460, 8.5f, Color.argb(200, 255, 255, 255),
        )

        // ---------- title band ----------
        p.color = Color.parseColor("#F3F8F5")
        c.drawRect(0f, 96f, W.toFloat(), 128f, p)
        p.color = BorderC
        c.drawRect(0f, 128f, W.toFloat(), 129f, p)
        center(c, "EMPLOYEE RECORD FORM", W / 2f, 117f, 13f, Brand, bold = true, spacing = 0.12f)

        // ---------- info table (left) + photo (right) ----------
        val fullName = listOf(v("firstname"), v("lastname")).filter { it.isNotBlank() }.joinToString(" ").ifBlank { d.employee.name }
        val rows = listOf(
            "Full Name" to fullName,
            "Employee ID" to v("empid").ifBlank { d.employee.empId },
            "Father's Name" to v("fathername"),
            "CNIC Number" to v("nicnumber"),
            "Date of Joining" to v("joiningdate"),
            "Mobile Number" to v("phonenumber").ifBlank { EmployeeRecord.value("phonenumber", d.employee.mobile) },
            "Designation" to v("designation").ifBlank { d.employee.designation },
            "Department" to v("department").ifBlank { d.employee.department },
            "Gender" to v("gender"),
            "Date of Birth" to v("dob"),
            "Email" to v("emailid"),
            "Address" to listOf(v("address"), v("city"), v("country")).filter { it.isNotBlank() }.joinToString(", "),
        ).filterIndexed { i, r -> i < 8 || r.second.isNotBlank() }

        val tx = 30f
        val tw = 392f
        val thW = tw * 0.38f
        var y = 146f
        rows.forEachIndexed { i, (label, value) ->
            val isName = i == 0
            val vl = staticLayout(value.ifBlank { "-" }, (tw - thW - 20).toInt(), if (isName) 12f else 10f, if (isName) Brand else TextC, bold = isName)
            val rh = maxOf(25f, vl.height + 14f)
            p.color = Brand
            c.drawRect(tx, y, tx + thW, y + rh, p)
            p.color = if (i % 2 == 1) Zebra else Color.WHITE
            c.drawRect(tx + thW, y, tx + tw, y + rh, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 0.8f
            p.color = BorderC
            c.drawRect(tx, y, tx + tw, y + rh, p)
            c.drawLine(tx + thW, y, tx + thW, y + rh, p)
            p.style = Paint.Style.FILL
            text(c, label, tx + 10f, y + rh / 2f + 3.5f, 9.5f, Gold, bold = true)
            c.save()
            c.translate(tx + thW + 10f, y + (rh - vl.height) / 2f)
            vl.draw(c)
            c.restore()
            y += rh
        }

        // passport photo frame
        val frame = RectF(440f, 146f, 565f, 301f)
        p.color = Color.parseColor("#F0F3F1")
        c.drawRect(frame, p)
        if (photo != null) drawCrop(c, photo, frame) else center(c, "No photo", frame.centerX(), frame.centerY(), 9f, Color.GRAY)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f
        p.color = Gold
        c.drawRect(frame, p)
        p.style = Paint.Style.FILL
        center(c, "PASSPORT PHOTO", frame.centerX(), frame.bottom + 14f, 7f, Color.parseColor("#888888"), spacing = 0.08f)

        // ---------- education ----------
        y = maxOf(y, frame.bottom + 24f) + 22f
        text(c, "Education Qualifications", 30f, y, 12.5f, Brand, bold = true)
        p.color = Gold
        c.drawRect(30f, y + 6f, 565f, 8f + y, p)
        y += 18f
        val edu = listOf(
            Triple("SSC (Matric)", v("ssc"), v("sscpassingyear")),
            Triple("HSC (Intermediate)", v("hsc"), v("hscpassingyear")),
            Triple("Graduation", v("graduation"), v("graduationpassingyear")),
        ).filter { it.second.isNotBlank() }
        val cols = floatArrayOf(30f, 30f + 535f * 0.28f, 30f + 535f * 0.72f, 565f)
        if (edu.isEmpty()) {
            center(c, "No education records found", W / 2f, y + 16f, 10f, Color.parseColor("#999999"))
            y += 30f
        } else {
            val hh = 22f
            p.color = Brand
            c.drawRect(30f, y, 565f, y + hh, p)
            listOf("DEGREE TYPE", "DEGREE NAME", "PASSING YEAR").forEachIndexed { i, h -> text(c, h, cols[i] + 10f, y + 14.5f, 8.5f, Gold, bold = true) }
            y += hh
            edu.forEachIndexed { i, (type, name, year) ->
                val rh = 24f
                p.color = if (i % 2 == 1) Zebra else Color.WHITE
                c.drawRect(30f, y, 565f, y + rh, p)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 0.8f
                p.color = BorderC
                c.drawRect(30f, y, 565f, y + rh, p)
                c.drawLine(cols[1], y, cols[1], y + rh, p)
                c.drawLine(cols[2], y, cols[2], y + rh, p)
                p.style = Paint.Style.FILL
                text(c, type, cols[0] + 10f, y + 15.5f, 9.5f, TextC)
                text(c, ellipsize(name, 40), cols[1] + 10f, y + 15.5f, 9.5f, Brand, bold = true)
                center(c, year.ifBlank { "-" }, (cols[2] + cols[3]) / 2f, y + 15.5f, 9.5f, TextC)
                y += rh
            }
        }

        // ---------- signatures ----------
        val sy = maxOf(y + 70f, 690f)
        p.color = Color.parseColor("#CCCCCC")
        var dx = 30f
        while (dx < 565f) { c.drawRect(dx, sy - 50f, dx + 4f, sy - 49f, p); dx += 8f }
        p.color = Brand
        c.drawRect(60f, sy, 240f, sy + 1.5f, p)
        c.drawRect(355f, sy, 535f, sy + 1.5f, p)
        center(c, "Employee Signature", 150f, sy + 14f, 8.5f, Color.parseColor("#666666"), bold = true)
        center(c, "HR Department", 445f, sy + 14f, 8.5f, Color.parseColor("#666666"), bold = true)

        // ---------- footer ----------
        p.color = Brand
        c.drawRect(0f, H - 52f, W.toFloat(), H.toFloat(), p)
        center(c, "CONFIDENTIAL — OFFICIAL DOCUMENT OF LRC (PRIVATE) LIMITED", W / 2f, H - 34f, 8.5f, Gold, bold = true)
        center(c, "Unauthorized access, reproduction or distribution is strictly prohibited.", W / 2f, H - 22f, 7.5f, Color.argb(205, 255, 255, 255))
        val now = SimpleDateFormat("dd-MMM-yyyy HH:mm:ss", Locale.ENGLISH).format(Date())
        center(c, "Generated on: $now", W / 2f, H - 11f, 7.5f, Color.argb(205, 255, 255, 255))

        doc.finishPage(page)
        val dir = File(context.cacheDir, "pdf").apply { mkdirs() }
        val file = File(dir, fileName(d))
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        file
    }

    /** Renders the first page to an image for the in-app preview. */
    suspend fun render(file: File, widthPx: Int = 1240): Bitmap = withContext(Dispatchers.IO) {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { r ->
                r.openPage(0).use { pg ->
                    val h = (widthPx.toFloat() * pg.height / pg.width).toInt()
                    val bmp = Bitmap.createBitmap(widthPx, h, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(Color.WHITE)
                    pg.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                }
            }
        }
    }

    /** Saves a copy in the phone's Downloads (Download/LRC EMS). Returns where it went. */
    suspend fun saveToDownloads(context: Context, file: File): String = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, file.name)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/LRC EMS")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not save to Downloads")
            context.contentResolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
            "Downloads/LRC EMS/${file.name}"
        } else {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
            val out = File(dir, file.name)
            file.copyTo(out, overwrite = true)
            out.absolutePath
        }
    }

    fun share(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Share employee record").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun open(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
        val view = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(view, "Open PDF").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /* ---------------- drawing helpers ---------------- */

    private suspend fun loadBitmap(context: Context, url: String): Bitmap? = try {
        val req = ImageRequest.Builder(context).data(url).allowHardware(false).size(600).build()
        (context.imageLoader.execute(req).drawable as? BitmapDrawable)?.bitmap
    } catch (e: Exception) {
        null
    }

    private fun paint(size: Float, color: Int, bold: Boolean) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size
        this.color = color
        typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
    }

    private fun text(c: Canvas, s: String, x: Float, y: Float, size: Float, color: Int, bold: Boolean = false) {
        c.drawText(s, x, y, paint(size, color, bold))
    }

    private fun center(c: Canvas, s: String, cx: Float, y: Float, size: Float, color: Int, bold: Boolean = false, spacing: Float = 0f) {
        val tp = paint(size, color, bold).apply { letterSpacing = spacing; textAlign = Paint.Align.CENTER }
        c.drawText(s, cx, y, tp)
    }

    private fun staticLayout(s: String, width: Int, size: Float, color: Int, bold: Boolean = false): StaticLayout =
        StaticLayout.Builder.obtain(s, 0, s.length, paint(size, color, bold), width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(1f, 1f)
            .setIncludePad(false)
            .build()

    private fun layout(c: Canvas, s: String, x: Float, y: Float, width: Int, size: Float, color: Int) {
        val l = staticLayout(s, width, size, color)
        c.save()
        c.translate(x, y)
        l.draw(c)
        c.restore()
    }

    private fun ellipsize(s: String, max: Int) = if (s.length <= max) s else s.take(max - 1) + "…"

    private fun drawFit(c: Canvas, b: Bitmap, box: RectF) {
        val scale = minOf(box.width() / b.width, box.height() / b.height)
        val w = b.width * scale
        val h = b.height * scale
        val dst = RectF(box.centerX() - w / 2, box.centerY() - h / 2, box.centerX() + w / 2, box.centerY() + h / 2)
        c.drawBitmap(b, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
    }

    private fun drawCrop(c: Canvas, b: Bitmap, box: RectF) {
        val boxRatio = box.width() / box.height()
        val bRatio = b.width.toFloat() / b.height
        val src = if (bRatio > boxRatio) {
            val w = (b.height * boxRatio).toInt()
            val x = (b.width - w) / 2
            Rect(x, 0, x + w, b.height)
        } else {
            val h = (b.width / boxRatio).toInt()
            val y = ((b.height - h) / 4).coerceAtLeast(0) // keep the face (upper part)
            Rect(0, y, b.width, y + h)
        }
        c.drawBitmap(b, src, box, Paint(Paint.FILTER_BITMAP_FLAG))
    }
}
