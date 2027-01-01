package com.monobhai.monocamera.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CameraMediaHelper {

    private val KNOWN_MONO_PHOTO_PACKAGES = listOf(
        "com.monobhai.monophoto",
        "com.monobhai.monophotos"
    )

    fun createPhotoFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        return "MONO_${stamp}.jpg"
    }

    fun createVideoFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return "MONO_${stamp}.mp4"
    }

    fun createPhotoContentValues(displayName: String): ContentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
        put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.MediaColumns.RELATIVE_PATH, "DCIM/MonoCamera")
        }
    }

    fun createVideoContentValues(displayName: String): ContentValues = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
        put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.MediaColumns.RELATIVE_PATH, "DCIM/MonoCamera")
        }
    }

    fun isMediaAccessible(context: Context, uri: Uri): Boolean = runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(MediaStore.MediaColumns._ID),
            null,
            null,
            null
        )?.use { it.moveToFirst() } ?: false
    }.getOrDefault(false)

    fun loadMediaMetadata(context: Context, uri: Uri, isVideoHint: Boolean? = null): CapturedMedia {
        var displayName = if (isVideoHint == true) "MonoVideo.mp4" else "MonoPhoto.jpg"
        var sizeBytes = 0L
        var width = 0
        var height = 0
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull().orEmpty()
        val isVideo = isVideoHint ?: mime.startsWith("video/")

        runCatching {
            val cols = arrayOf(
                OpenableColumns.DISPLAY_NAME,
                OpenableColumns.SIZE,
                MediaStore.MediaColumns.WIDTH,
                MediaStore.MediaColumns.HEIGHT
            )
            context.contentResolver.query(uri, cols, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    val wIdx = cursor.getColumnIndex(MediaStore.MediaColumns.WIDTH)
                    val hIdx = cursor.getColumnIndex(MediaStore.MediaColumns.HEIGHT)
                    if (nameIdx >= 0) cursor.getString(nameIdx)?.let { displayName = it }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) sizeBytes = cursor.getLong(sizeIdx)
                    if (wIdx >= 0 && !cursor.isNull(wIdx)) width = cursor.getInt(wIdx)
                    if (hIdx >= 0 && !cursor.isNull(hIdx)) height = cursor.getInt(hIdx)
                }
            }
        }

        return CapturedMedia(
            uriString = uri.toString(),
            isVideo = isVideo,
            displayName = displayName,
            timestampMs = System.currentTimeMillis(),
            width = width,
            height = height,
            sizeBytes = sizeBytes
        )
    }

    /**
     * Attempts to launch the user's Mono Photo app directly for viewing/editing.
     * Uses manifest <queries> (no QUERY_ALL_PACKAGES). Returns true if launched,
     * false so caller can fall back cleanly to the in-app frosted preview sheet.
     */
    fun launchMonoPhotoIfInstalled(context: Context, media: CapturedMedia?): Boolean {
        val pm = context.packageManager
        val mimeType = if (media?.isVideo == true) "video/mp4" else "image/jpeg"

        // 1. Try known Mono Photo package IDs with EDIT (for photos) or VIEW intent.
        if (media != null) {
            val actions = if (media.isVideo) listOf(Intent.ACTION_VIEW) else listOf(Intent.ACTION_EDIT, Intent.ACTION_VIEW)
            for (pkg in KNOWN_MONO_PHOTO_PACKAGES) {
                for (action in actions) {
                    val intent = Intent(action).apply {
                        setDataAndType(media.uri, mimeType)
                        setPackage(pkg)
                        addFlags(
                            Intent.FLAG_GRANT_READ_URI_PERMISSION or
                                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                                Intent.FLAG_ACTIVITY_NEW_TASK
                        )
                    }
                    if (resolveIntent(pm, intent) != null) {
                        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
                    }
                }
            }

            // 2. Fallback: match any queried EDIT/VIEW handler whose label contains "Mono Photo".
            for (action in actions) {
                val probe = Intent(action).apply { setDataAndType(media.uri, mimeType) }
                val matches = queryIntentActivities(pm, probe)
                val target = matches.firstOrNull { info ->
                    val label = info.loadLabel(pm)?.toString().orEmpty()
                    val pkg = info.activityInfo?.packageName.orEmpty()
                    pkg != context.packageName &&
                        (label.contains("mono photo", ignoreCase = true) ||
                            pkg.contains("monophoto", ignoreCase = true))
                }
                if (target != null) {
                    val launch = Intent(action).apply {
                        setDataAndType(media.uri, mimeType)
                        setClassName(target.activityInfo.packageName, target.activityInfo.name)
                        addFlags(
                            Intent.FLAG_GRANT_READ_URI_PERMISSION or
                                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                                Intent.FLAG_ACTIVITY_NEW_TASK
                        )
                    }
                    return runCatching { context.startActivity(launch); true }.getOrDefault(false)
                }
            }
        }

        // 3. Even if no media exists yet, try launching Mono Photo home screen if installed.
        for (pkg in KNOWN_MONO_PHOTO_PACKAGES) {
            val launchIntent = pm.getLaunchIntentForPackage(pkg)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                return runCatching { context.startActivity(launchIntent); true }.getOrDefault(false)
            }
        }
        return false
    }

    fun isMonoPhotoInstalled(context: Context): Boolean {
        val pm = context.packageManager
        for (pkg in KNOWN_MONO_PHOTO_PACKAGES) {
            if (pm.getLaunchIntentForPackage(pkg) != null) return true
        }
        val probe = Intent(Intent.ACTION_EDIT).apply { type = "image/*" }
        return queryIntentActivities(pm, probe).any { info ->
            val label = info.loadLabel(pm)?.toString().orEmpty()
            val pkg = info.activityInfo?.packageName.orEmpty()
            pkg != context.packageName &&
                (label.contains("mono photo", ignoreCase = true) ||
                    pkg.contains("monophoto", ignoreCase = true))
        }
    }

    fun shareMedia(context: Context, media: CapturedMedia): Boolean {
        val mime = if (media.isVideo) "video/mp4" else "image/jpeg"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, media.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Share ${media.displayName}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(chooser); true }.getOrDefault(false)
    }

    fun openWithChooser(context: Context, media: CapturedMedia): Boolean {
        val mime = if (media.isVideo) "video/mp4" else "image/jpeg"
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(media.uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Open with").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(chooser); true }.getOrDefault(false)
    }

    fun deleteMedia(context: Context, media: CapturedMedia): Boolean = runCatching {
        context.contentResolver.delete(media.uri, null, null) > 0
    }.getOrDefault(false)

    private fun resolveIntent(pm: PackageManager, intent: Intent): ResolveInfo? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.resolveActivity(intent, 0)
        }

    private fun queryIntentActivities(pm: PackageManager, intent: Intent): List<ResolveInfo> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
}
