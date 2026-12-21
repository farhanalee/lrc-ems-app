package pk.lrc.roadupdates.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Looper
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume
import pk.lrc.roadupdates.R

fun toast(ctx: Context, msg: String) = Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()

/* ======================= GPS ======================= */
object Gps {
    fun allowed(ctx: Context): Boolean =
        listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            .any { ContextCompat.checkSelfPermission(ctx, it) == PackageManager.PERMISSION_GRANTED }

    /** Returns the best GPS fix within ~15 s (or null if location is off). Caller must hold the permission. */
    @SuppressLint("MissingPermission")
    suspend fun current(ctx: Context): Location? {
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
        if (providers.isEmpty()) return null
        var best: Location? = null
        for (p in providers) {
            val last = runCatching { lm.getLastKnownLocation(p) }.getOrNull()
            val cur = best
            if (last != null && System.currentTimeMillis() - last.time < 60_000 && (cur == null || last.accuracy < cur.accuracy)) best = last
        }
        val fresh = withTimeoutOrNull(15_000L) {
            suspendCancellableCoroutine<Location> { cont ->
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        val b = best
                        if (b == null || location.accuracy < b.accuracy) best = location
                        if (location.accuracy <= 35f && cont.isActive) {
                            lm.removeUpdates(this)
                            cont.resume(location)
                        }
                    }

                    @Deprecated("Deprecated in Android")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {}
                }
                for (p in providers) {
                    runCatching { lm.requestLocationUpdates(p, 0L, 0f, listener, Looper.getMainLooper()) }
                }
                cont.invokeOnCancellation { lm.removeUpdates(listener) }
            }
        }
        return fresh ?: best
    }
}

/* ======================= Photos ======================= */
object Photos {
    /** Reads a picked/captured photo, fixes rotation, scales to max 1600 px and returns JPEG bytes. */
    suspend fun compress(ctx: Context, uri: Uri, maxSide: Int = 1600, stamp: RdStamp.Info? = null): ByteArray? = withContext(Dispatchers.IO) {
        try {
            val cr = ctx.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= maxSide || bounds.outHeight / (sample * 2) >= maxSide) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            var bmp: Bitmap = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return@withContext null
            val rotation = runCatching { cr.openInputStream(uri)?.use { ExifInterface(it).rotationDegrees } ?: 0 }.getOrDefault(0)
            val scale = maxSide.toFloat() / maxOf(bmp.width, bmp.height)
            val m = Matrix()
            if (scale < 1f) m.postScale(scale, scale)
            if (rotation != 0) m.postRotate(rotation.toFloat())
            if (!m.isIdentity) {
                val r = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
                if (r !== bmp) bmp.recycle()
                bmp = r
            }
            if (stamp != null) {
                val logo = runCatching { BitmapFactory.decodeResource(ctx.resources, R.drawable.splash_logo) }.getOrNull()
                val r = RdStamp.draw(bmp, stamp, logo)
                if (r !== bmp) bmp.recycle()
                bmp = r
            }
            val bos = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 82, bos)
            bmp.recycle()
            bos.toByteArray()
        } catch (e: Exception) {
            null
        }
    }

    /** Saves a finished (stamped) photo so it can be previewed and shared. */
    suspend fun saveStamped(ctx: Context, bytes: ByteArray, name: String): Uri = withContext(Dispatchers.IO) {
        val dir = File(ctx.cacheDir, "camera").apply { mkdirs() }
        val f = File(dir, name)
        f.writeBytes(bytes)
        FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
    }

    /** Android 9 and older need storage permission to save in the gallery; newer versions do not. */
    fun needsStoragePermission(ctx: Context): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED

    /** Saves the photo in the phone gallery, album "LRC". Returns false if it could not be saved. */
    suspend fun saveToGallery(ctx: Context, bytes: ByteArray, name: String): Boolean = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val cr = ctx.contentResolver
            var item: Uri? = null
            try {
                val v = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                    put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/LRC")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val u = cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v) ?: return@withContext false
                item = u
                (cr.openOutputStream(u) ?: throw IOException("No output stream")).use { it.write(bytes) }
                cr.update(u, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
                true
            } catch (e: Exception) {
                item?.let { u -> runCatching { cr.delete(u, null, null) } }
                false
            }
        } else {
            if (needsStoragePermission(ctx)) return@withContext false
            try {
                @Suppress("DEPRECATION")
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "LRC")
                dir.mkdirs()
                val f = File(dir, name)
                f.writeBytes(bytes)
                MediaScannerConnection.scanFile(ctx, arrayOf(f.absolutePath), arrayOf("image/jpeg"), null)
                true
            } catch (e: Exception) {
                false
            }
        }
    }

    fun share(ctx: Context, uri: Uri) {
        val send = Intent(Intent.ACTION_SEND).setType("image/jpeg").putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        send.clipData = ClipData.newRawUri("", uri)
        ctx.startActivity(Intent.createChooser(send, "Share photo").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** A temporary file + content Uri the camera app can write into. */
    fun newCameraUri(ctx: Context): Uri {
        val dir = File(ctx.cacheDir, "camera").apply { mkdirs() }
        val f = File(dir, "lrc_" + System.currentTimeMillis() + ".jpg")
        return FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)
    }
}

/* ======================= PDF ======================= */
object PdfFiles {
    suspend fun save(ctx: Context, name: String, bytes: ByteArray): File = withContext(Dispatchers.IO) {
        val dir = File(ctx.cacheDir, "pdf").apply { mkdirs() }
        File(dir, name).apply { writeBytes(bytes) }
    }

    fun open(ctx: Context, file: File) {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", file)
        val view = Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/pdf")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            ctx.startActivity(view)
        } catch (e: ActivityNotFoundException) {
            share(ctx, file)
        }
    }

    fun share(ctx: Context, file: File) {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", file)
        val send = Intent(Intent.ACTION_SEND).setType("application/pdf").putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        ctx.startActivity(Intent.createChooser(send, "Share PDF").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

fun openMap(ctx: Context, lat: Double, lng: Double, label: String) {
    val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng(" + Uri.encode(label) + ")")
    try {
        ctx.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: ActivityNotFoundException) {
        toast(ctx, "No map app found on this phone.")
    }
}

fun callNumber(ctx: Context, number: String) {
    try {
        ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + number)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: ActivityNotFoundException) {
        toast(ctx, "No phone app found.")
    }
}
