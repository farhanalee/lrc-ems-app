package pk.lrc.ems.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Downloads a new APK from the portal and opens Android's installer. */
object Updater {
    private fun apkFile(context: Context, r: AppRelease) = File(File(context.cacheDir, "apk"), "LRC-EMS-${r.versionName}.apk")

    suspend fun download(context: Context, r: AppRelease, onProgress: (Float) -> Unit): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "apk")
        dir.listFiles()?.forEach { it.delete() } // old downloads
        val f = apkFile(context, r)
        val part = File(dir, f.name + ".part")
        Api.downloadTo(r.apkUrl, part, onProgress)
        if (!part.renameTo(f)) throw ApiException("Could not save the update")
        f
    }

    /** Android 8+: the user must allow "Install unknown apps" for this app once. */
    fun canInstall(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()

    fun openInstallPermission(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startActivity(
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.packageName))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    fun install(context: Context, apk: File) {
        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", apk)
        val i = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(i)
    }
}
