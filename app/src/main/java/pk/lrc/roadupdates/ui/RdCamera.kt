package pk.lrc.roadupdates.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import pk.lrc.roadupdates.util.Gps
import pk.lrc.roadupdates.util.Photos
import pk.lrc.roadupdates.util.RdStamp
import pk.lrc.roadupdates.util.toast
import java.util.Date

/** Photo handed over from the RD Camera screen to a new accident entry / road update. */
object PendingPhoto {
    class Item(val photo: NewPhoto, val rd: String?)

    private var item: Item? = null
    fun put(photo: NewPhoto, rd: String?) { item = Item(photo, rd) }
    fun take(): Item? = item.also { item = null }
}

/**
 * Opens the phone camera, writes the RD on the photo and saves it in the gallery (album "LRC").
 * Asks for location permission first; without it the RD selected in the form is used.
 */
@Composable
fun rememberRdCamera(manualRd: String, onBusy: (Boolean) -> Unit, onPhoto: (NewPhoto, RdStamp.Info) -> Unit): () -> Unit {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val manual by rememberUpdatedState(manualRd)
    val busy by rememberUpdatedState(onBusy)
    val done by rememberUpdatedState(onPhoto)
    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    var warmUp by remember { mutableStateOf<Job?>(null) }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        warmUp?.cancel()
        val u = cameraUri
        if (ok && u != null) {
            val taken = Date()
            busy(true)
            scope.launch {
                try {
                    val info = RdStamp.detect(ctx, manual, taken)
                    val bytes = Photos.compress(ctx, u, stamp = info)
                    if (bytes == null) {
                        toast(ctx, "The photo could not be read. Please take it again.")
                    } else {
                        val name = RdStamp.fileName(info, taken)
                        val saved = Photos.saveToGallery(ctx, bytes, name)
                        done(NewPhoto(Photos.saveStamped(ctx, bytes, name), bytes), info)
                        toast(ctx, if (saved) "Photo saved in gallery, album LRC." else "Photo could not be saved in the gallery. Please check storage and permission.")
                        if (!info.hasRd) toast(ctx, "RD was not found for this photo. Turn ON GPS (precise location) and take it again on the Link Road.")
                    }
                } catch (e: java.io.IOException) {
                    toast(ctx, "The photo could not be saved. Please check the phone storage.")
                } finally {
                    busy(false)
                }
            }
        }
    }

    fun open() {
        val u = Photos.newCameraUri(ctx)
        cameraUri = u
        // start GPS now, so the position is ready when the photo is taken
        if (Gps.allowed(ctx)) warmUp = scope.launch { Gps.current(ctx) }
        try {
            camera.launch(u)
        } catch (e: ActivityNotFoundException) {
            toast(ctx, "No camera app found on this phone.")
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { open() }
    return {
        val ask = ArrayList<String>()
        if (!Gps.allowed(ctx)) {
            ask.add(Manifest.permission.ACCESS_FINE_LOCATION)
            ask.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (Photos.needsStoragePermission(ctx)) ask.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        if (ask.isEmpty()) open() else permission.launch(ask.toTypedArray())
    }
}
