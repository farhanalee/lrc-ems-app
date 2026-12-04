package pk.lrc.ems.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.webkit.MimeTypeMap
import java.io.ByteArrayOutputStream

/** A file picked on the phone, ready to upload. */
class UploadFile(val bytes: ByteArray, val fileName: String, val mime: String)

object Uploads {
    /** Photos are resized (max 1600 px) and sent as JPEG, so HEIC / huge camera photos also work. */
    fun image(context: Context, uri: Uri, baseName: String): UploadFile {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxSide / sample > 3200) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: throw ApiException("Could not read the selected photo.")
        val scale = minOf(1f, 1600f / maxOf(bitmap.width, bitmap.height))
        val finalBitmap = if (scale < 1f) {
            Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true)
        } else bitmap
        val out = ByteArrayOutputStream()
        finalBitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        return UploadFile(out.toByteArray(), "$baseName.jpg", "image/jpeg")
    }

    /** Images are compressed; PDFs are sent as they are. */
    fun document(context: Context, uri: Uri, baseName: String): UploadFile {
        val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
        if (mime.startsWith("image/")) return image(context, uri, baseName)
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime) ?: "pdf"
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw ApiException("Could not read the selected file.")
        if (bytes.size > 5 * 1024 * 1024) throw ApiException("File is too large (max 5 MB).")
        return UploadFile(bytes, "$baseName.$ext", mime)
    }
}
