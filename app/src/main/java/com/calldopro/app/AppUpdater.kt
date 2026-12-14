package com.calldopro.app

import android.app.Activity
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object AppUpdater {

    private const val REPO_API = "https://api.github.com/repos/o01566375-lab/CALLDO-PRO/releases/latest"

    fun checkForUpdates(context: Context, manualCheck: Boolean = false) {
        Thread {
            try {
                val token = BuildConfig.UPDATER_PAT
                val conn = (URL(REPO_API).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("User-Agent", "Rem-Android-Updater/1.5.1")
                    if (token.isNotBlank()) {
                        setRequestProperty("Authorization", "Bearer $token")
                    }
                    connectTimeout = 8000
                    readTimeout = 8000
                }
                val code = conn.responseCode
                if (code != 200) {
                    if (manualCheck) showToast(context, "Release check failed (HTTP $code)")
                    return@Thread
                }

                val json = JSONObject(conn.inputStream.bufferedReader().readText())
                val tagName = json.optString("tag_name", "").trim()
                val releaseNotes = json.optString("body", "New improvements and bug fixes.")
                val assets = json.optJSONArray("assets")

                var apkAssetApiUrl = ""
                var apkBrowserUrl = ""
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.getJSONObject(i)
                        val name = asset.optString("name", "")
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkAssetApiUrl = asset.optString("url", "")
                            apkBrowserUrl = asset.optString("browser_download_url", "")
                            break
                        }
                    }
                }

                val usePrivateAuth = token.isNotBlank()
                val downloadUrl = if (usePrivateAuth && apkAssetApiUrl.isNotEmpty()) apkAssetApiUrl else apkBrowserUrl

                val currentVersion = context.packageManager
                    .getPackageInfo(context.packageName, 0).versionName ?: "1.5.1"

                if (downloadUrl.isNotEmpty() && isNewerVersion(tagName, currentVersion)) {
                    (context as? Activity)?.runOnUiThread {
                        AlertDialog.Builder(context)
                            .setTitle("Update Available ($tagName)")
                            .setMessage("Installed: v$currentVersion\nLatest: $tagName\n\n$releaseNotes")
                            .setPositiveButton("Update Now") { _, _ ->
                                startUpdateFlow(context, downloadUrl, tagName, usePrivateAuth)
                            }
                            .setNegativeButton("Later", null)
                            .show()
                    }
                } else if (manualCheck) {
                    showToast(context, "Rem is up to date (v$currentVersion)")
                }
            } catch (_: Exception) {
                if (manualCheck) showToast(context, "Could not reach GitHub updates")
            }
        }.start()
    }

    private fun startUpdateFlow(context: Context, apkUrl: String, tagName: String, usePrivateAuth: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            AlertDialog.Builder(context)
                .setTitle("Allow App Installs")
                .setMessage("Enable \"Allow from this source\" for Rem so updates can install automatically.")
                .setPositiveButton("Open Settings") { _, _ ->
                    context.startActivity(
                        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                    )
                }
                .setNegativeButton("Cancel", null)
                .show()
            return
        }
        downloadAndInstall(context, apkUrl, tagName, usePrivateAuth)
    }

    private fun isNewerVersion(remoteTag: String, localVersion: String): Boolean {
        val remoteParts = remoteTag.removePrefix("v").removePrefix("V").split(".")
            .mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
        val localParts = localVersion.removePrefix("v").removePrefix("V").split(".")
            .mapNotNull { it.filter(Char::isDigit).toIntOrNull() }
        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }

    private fun downloadAndInstall(context: Context, apkUrl: String, tagName: String, usePrivateAuth: Boolean) {
        Toast.makeText(context, "Downloading Rem $tagName...", Toast.LENGTH_LONG).show()
        val fileName = "Rem_$tagName.apk"
        val destFile = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), fileName)
        if (destFile.exists()) destFile.delete()

        val request = DownloadManager.Request(Uri.parse(apkUrl))
            .setTitle("Rem Update ($tagName)")
            .setDescription("Downloading latest release...")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, fileName)

        if (usePrivateAuth) {
            request.addRequestHeader("Authorization", "Bearer ${BuildConfig.UPDATER_PAT}")
            request.addRequestHeader("Accept", "application/octet-stream")
        }

        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val downloadId = dm.enqueue(request)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
                if (id == downloadId) {
                    try { ctx.unregisterReceiver(this) } catch (_: Exception) {}
                    val query = DownloadManager.Query().setFilterById(downloadId)
                    dm.query(query)?.use { cursor ->
                        if (cursor.moveToFirst()) {
                            val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                            if (statusIdx >= 0 && cursor.getInt(statusIdx) == DownloadManager.STATUS_SUCCESSFUL) {
                                installApk(ctx, destFile)
                            } else {
                                showToast(ctx, "Update download failed")
                            }
                        }
                    }
                }
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE), Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(receiver, IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE))
        }
    }

    private fun installApk(context: Context, apkFile: File) {
        if (!apkFile.exists()) return
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun showToast(context: Context, msg: String) {
        (context as? Activity)?.runOnUiThread {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }
}
