package com.example.floatai

import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ResolveInfo
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import android.webkit.MimeTypeMap
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class Param(
    val name: String,
    val type: String,
    val desc: String,
    val required: Boolean = true,
    val options: List<String>? = null
)

class ToolDef(val name: String, val desc: String, val params: List<Param>)

// Всё, что помощник умеет делать на телефоне
object Tools {
    private val SETTINGS = mapOf(
        "main" to Settings.ACTION_SETTINGS,
        "wifi" to Settings.ACTION_WIFI_SETTINGS,
        "bluetooth" to Settings.ACTION_BLUETOOTH_SETTINGS,
        "display" to Settings.ACTION_DISPLAY_SETTINGS,
        "sound" to Settings.ACTION_SOUND_SETTINGS,
        "battery" to Intent.ACTION_POWER_USAGE_SUMMARY,
        "apps" to Settings.ACTION_APPLICATION_SETTINGS,
        "storage" to Settings.ACTION_INTERNAL_STORAGE_SETTINGS,
        "location" to Settings.ACTION_LOCATION_SOURCE_SETTINGS,
        "accessibility" to Settings.ACTION_ACCESSIBILITY_SETTINGS,
        "date" to Settings.ACTION_DATE_SETTINGS,
        "language" to Settings.ACTION_LOCALE_SETTINGS,
        "airplane" to Settings.ACTION_AIRPLANE_MODE_SETTINGS,
        "nfc" to Settings.ACTION_NFC_SETTINGS,
        "vpn" to Settings.ACTION_VPN_SETTINGS,
        "developer" to Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS
    )

    private val EXT = mapOf(
        "image" to setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic"),
        "video" to setOf("mp4", "mkv", "avi", "mov", "webm", "3gp"),
        "audio" to setOf("mp3", "wav", "ogg", "flac", "m4a", "aac", "opus"),
        "document" to setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "odt", "csv", "epub", "fb2"),
        "archive" to setOf("zip", "rar", "7z", "tar", "gz"),
        "apk" to setOf("apk")
    )

    val defs: List<ToolDef> = listOf(
        ToolDef(
            "find_files",
            "Search files on the phone storage by a part of the file name and/or file type. Returns full paths, sizes and dates. " +
                "With an empty query and a type it returns the newest files of that type.",
            listOf(
                Param("query", "string", "Part of the file name (any language); may be empty", false),
                Param("type", "string", "File type filter", false, listOf("any", "image", "video", "audio", "document", "archive", "apk")),
                Param("limit", "integer", "Maximum number of results (default 15)", false)
            )
        ),
        ToolDef(
            "list_dir",
            "List files and folders of a directory. Empty path means the main storage root (/storage/emulated/0). " +
                "Common folders: Download, DCIM/Camera, Pictures, Documents, Movies, Music.",
            listOf(Param("path", "string", "Directory path", false))
        ),
        ToolDef("open_file", "Open a file by its full path in a suitable app.", listOf(Param("path", "string", "Full file path"))),
        ToolDef(
            "show_in_folder",
            "Open the file manager at the folder that contains the given file (or at the given folder) so the user can see where it is.",
            listOf(Param("path", "string", "Full path of a file or a folder"))
        ),
        ToolDef(
            "open_screen",
            "Open a common screen or tab of the phone.",
            listOf(Param("name", "string", "Screen", true, listOf("downloads", "gallery", "files", "contacts", "calendar", "clock")))
        ),
        ToolDef(
            "open_app_info",
            "Open the system info page of an app (permissions, storage, clear data, force stop).",
            listOf(Param("name", "string", "App name"))
        ),
        ToolDef("storage_info", "Show free and total internal storage.", emptyList()),
        ToolDef("open_app", "Open an installed app by its name.", listOf(Param("name", "string", "App name, e.g. YouTube"))),
        ToolDef("list_apps", "List installed apps, optionally filtered by a name part.", listOf(Param("filter", "string", "Name part", false))),
        ToolDef(
            "open_settings",
            "Open a page of the Android settings.",
            listOf(Param("page", "string", "Settings page", true, SETTINGS.keys.toList()))
        ),
        ToolDef(
            "set_alarm",
            "Set an alarm clock for a time of day.",
            listOf(
                Param("hour", "integer", "Hour 0-23"),
                Param("minute", "integer", "Minute 0-59"),
                Param("label", "string", "Alarm label", false)
            )
        ),
        ToolDef(
            "set_timer",
            "Start a countdown timer.",
            listOf(Param("seconds", "integer", "Duration in seconds"), Param("label", "string", "Timer label", false))
        ),
        ToolDef("flashlight", "Turn the flashlight on or off.", listOf(Param("on", "boolean", "true = on, false = off"))),
        ToolDef("set_volume", "Set the media volume.", listOf(Param("percent", "integer", "Volume 0-100"))),
        ToolDef(
            "media_control",
            "Control the music/video playback.",
            listOf(Param("action", "string", "Action", true, listOf("play_pause", "next", "previous")))
        ),
        ToolDef("battery_info", "Battery level and charging state.", emptyList()),
        ToolDef("get_datetime", "Current date, time and time zone of the phone.", emptyList()),
        ToolDef("copy_text", "Copy text to the clipboard.", listOf(Param("text", "string", "Text to copy"))),
        ToolDef("open_camera", "Open the camera app.", emptyList()),
        ToolDef("open_url", "Open a web page in the browser.", listOf(Param("url", "string", "Web address"))),
        ToolDef("web_search", "Search the web in the browser.", listOf(Param("query", "string", "Search query"))),
        ToolDef("open_maps", "Search a place or address in the maps app.", listOf(Param("query", "string", "Place or address"))),
        ToolDef(
            "dial_number",
            "Open the dialer with a phone number (the user presses call themselves).",
            listOf(Param("number", "string", "Phone number"))
        ),
        ToolDef(
            "compose_sms",
            "Open a prepared SMS draft (the user presses send themselves).",
            listOf(Param("number", "string", "Phone number"), Param("text", "string", "Message text"))
        ),
        ToolDef(
            "add_calendar_event",
            "Open a prepared calendar event (the user presses save). Use get_datetime first if the date is relative.",
            listOf(
                Param("title", "string", "Event title"),
                Param("start", "string", "Start as yyyy-MM-dd HH:mm"),
                Param("duration_minutes", "integer", "Duration in minutes (default 60)", false),
                Param("location", "string", "Place", false)
            )
        )
    )

    private fun props(t: ToolDef, upper: Boolean): JSONObject {
        val o = JSONObject()
        for (p in t.params) {
            val po = JSONObject()
                .put("type", if (upper) p.type.uppercase() else p.type)
                .put("description", p.desc)
            val opts = p.options
            if (opts != null) po.put("enum", JSONArray(opts))
            o.put(p.name, po)
        }
        return o
    }

    private fun required(t: ToolDef): JSONArray {
        val r = JSONArray()
        for (p in t.params) if (p.required) r.put(p.name)
        return r
    }

    fun claudeTools(): JSONArray {
        val arr = JSONArray()
        for (t in defs) {
            val schema = JSONObject().put("type", "object").put("properties", props(t, false))
            val req = required(t)
            if (req.length() > 0) schema.put("required", req)
            arr.put(JSONObject().put("name", t.name).put("description", t.desc).put("input_schema", schema))
        }
        return arr
    }

    fun geminiTools(): JSONArray {
        val decls = JSONArray()
        for (t in defs) {
            val d = JSONObject().put("name", t.name).put("description", t.desc)
            if (t.params.isNotEmpty()) {
                val schema = JSONObject().put("type", "OBJECT").put("properties", props(t, true))
                val req = required(t)
                if (req.length() > 0) schema.put("required", req)
                d.put("parameters", schema)
            }
            decls.put(d)
        }
        return JSONArray().put(JSONObject().put("functionDeclarations", decls))
    }

    fun mimeOf(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
    }

    fun hasAllFiles(ctx: Context): Boolean =
        if (Build.VERSION.SDK_INT >= 30) Environment.isExternalStorageManager()
        else ctx.checkSelfPermission("android.permission.READ_EXTERNAL_STORAGE") == android.content.pm.PackageManager.PERMISSION_GRANTED

    private fun launch(ctx: Context, i: Intent): Boolean {
        return try {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
            true
        } catch (e: Exception) {
            false
        }
    }

    private fun size(b: Long): String = when {
        b >= 1_000_000_000L -> String.format(Locale.US, "%.1f GB", b / 1e9)
        b >= 1_000_000L -> String.format(Locale.US, "%.1f MB", b / 1e6)
        b >= 1_000L -> String.format(Locale.US, "%.0f KB", b / 1e3)
        else -> "$b B"
    }

    fun run(ctx: Context, name: String, a: JSONObject): String {
        return try {
            when (name) {
                "find_files" -> findFiles(ctx, a)
                "list_dir" -> listDir(ctx, a)
                "open_file" -> openFile(ctx, a)
                "storage_info" -> storageInfo()
                "show_in_folder" -> showInFolder(ctx, a)
                "open_screen" -> openScreen(ctx, a)
                "open_app_info" -> openAppInfo(ctx, a)
                "open_app" -> openApp(ctx, a)
                "list_apps" -> listApps(ctx, a)
                "open_settings" -> {
                    val act = SETTINGS[a.optString("page", "main")] ?: Settings.ACTION_SETTINGS
                    if (launch(ctx, Intent(act))) "Opened settings" else "Could not open settings"
                }
                "set_alarm" -> {
                    val h = a.getInt("hour")
                    val m = a.getInt("minute")
                    val i = Intent(AlarmClock.ACTION_SET_ALARM)
                        .putExtra(AlarmClock.EXTRA_HOUR, h)
                        .putExtra(AlarmClock.EXTRA_MINUTES, m)
                        .putExtra(AlarmClock.EXTRA_MESSAGE, a.optString("label", ""))
                        .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                    if (launch(ctx, i)) String.format(Locale.US, "Alarm set for %02d:%02d", h, m) else "Could not set the alarm"
                }
                "set_timer" -> {
                    val s = a.getInt("seconds")
                    val i = Intent(AlarmClock.ACTION_SET_TIMER)
                        .putExtra(AlarmClock.EXTRA_LENGTH, s)
                        .putExtra(AlarmClock.EXTRA_MESSAGE, a.optString("label", ""))
                        .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                    if (launch(ctx, i)) "Timer started for $s seconds" else "Could not start the timer"
                }
                "flashlight" -> flashlight(ctx, a.optBoolean("on", true))
                "set_volume" -> {
                    val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                    val p = a.getInt("percent").coerceIn(0, 100)
                    am.setStreamVolume(AudioManager.STREAM_MUSIC, p * max / 100, AudioManager.FLAG_SHOW_UI)
                    "Media volume set to $p%"
                }
                "media_control" -> {
                    val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                    val code = when (a.optString("action")) {
                        "next" -> KeyEvent.KEYCODE_MEDIA_NEXT
                        "previous" -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
                        else -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
                    }
                    am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
                    am.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
                    "Media key sent"
                }
                "battery_info" -> {
                    val i = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                    val level = i?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                    val scale = i?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
                    val st = i?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
                    val charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL
                    "Battery ${level * 100 / scale}%, " + (if (charging) "charging" else "not charging")
                }
                "get_datetime" -> {
                    SimpleDateFormat("yyyy-MM-dd HH:mm, EEEE", Locale.US).format(Date()) + " (" + java.util.TimeZone.getDefault().id + ")"
                }
                "copy_text" -> {
                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("", a.getString("text")))
                    "Copied to clipboard"
                }
                "open_camera" -> if (launch(ctx, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))) "Camera opened" else "Could not open the camera"
                "open_url" -> {
                    var u = a.getString("url").trim()
                    if (!u.contains("://")) u = "https://$u"
                    if (launch(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(u)))) "Opened $u" else "Could not open the link"
                }
                "web_search" -> {
                    val u = "https://www.google.com/search?q=" + Uri.encode(a.getString("query"))
                    if (launch(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(u)))) "Search opened" else "Could not open the browser"
                }
                "open_maps" -> {
                    val u = "geo:0,0?q=" + Uri.encode(a.getString("query"))
                    if (launch(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(u)))) "Maps opened" else "No maps app found"
                }
                "dial_number" -> {
                    val n = a.getString("number")
                    if (launch(ctx, Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(n))))) "Dialer opened with $n" else "Could not open the dialer"
                }
                "compose_sms" -> {
                    val n = a.getString("number")
                    val i = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(n)))
                        .putExtra("sms_body", a.optString("text", ""))
                    if (launch(ctx, i)) "SMS draft opened for $n" else "Could not open the SMS app"
                }
                "add_calendar_event" -> addEvent(ctx, a)
                else -> "Unknown tool: $name"
            }
        } catch (e: Exception) {
            "Error: " + (e.message ?: e.javaClass.simpleName)
        }
    }

    private fun findFiles(ctx: Context, a: JSONObject): String {
        if (!hasAllFiles(ctx)) return "NO_PERMISSION: ask the user to press the files access button in the app settings."
        val words = a.optString("query", "").trim().lowercase().split(" ").filter { it.isNotBlank() }
        val exts = EXT[a.optString("type", "any")]
        val limit = a.optInt("limit", 15).coerceIn(1, 30)
        val found = ArrayList<File>()
        val stack = ArrayList<File>()
        stack.add(Environment.getExternalStorageDirectory())
        val deadline = System.currentTimeMillis() + 9000
        var visited = 0
        while (stack.isNotEmpty() && System.currentTimeMillis() < deadline && visited < 300000 && found.size < 4000) {
            val dir = stack.removeAt(stack.size - 1)
            val list = dir.listFiles() ?: continue
            for (f in list) {
                visited++
                if (f.isDirectory) {
                    val p = f.absolutePath
                    if (f.name.startsWith(".") || p.endsWith("/Android/data") || p.endsWith("/Android/obb")) continue
                    stack.add(f)
                } else {
                    val nm = f.name.lowercase()
                    if (words.isNotEmpty() && !words.all { nm.contains(it) }) continue
                    if (exts != null && nm.substringAfterLast('.', "") !in exts) continue
                    found.add(f)
                }
            }
        }
        if (found.isEmpty()) return "Nothing found"
        found.sortByDescending { it.lastModified() }
        val df = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val sb = StringBuilder()
        for (f in found.take(limit)) {
            sb.append(f.absolutePath).append(" | ").append(size(f.length())).append(" | ").append(df.format(Date(f.lastModified()))).append("\n")
        }
        if (found.size > limit) sb.append("(").append(found.size).append(" matches in total)")
        return sb.toString()
    }

    private fun listDir(ctx: Context, a: JSONObject): String {
        if (!hasAllFiles(ctx)) return "NO_PERMISSION: ask the user to press the files access button in the app settings."
        val p = a.optString("path", "").trim()
        val dir = if (p.isEmpty()) Environment.getExternalStorageDirectory() else File(p)
        if (!dir.isDirectory) return "Not a directory: ${dir.absolutePath}"
        val list = (dir.listFiles() ?: return "Cannot read ${dir.absolutePath}")
            .sortedWith(compareBy<File>({ !it.isDirectory }, { it.name.lowercase() }))
        val sb = StringBuilder(dir.absolutePath).append("\n")
        for (f in list.take(60)) {
            if (f.isDirectory) sb.append("[dir] ").append(f.name).append("\n")
            else sb.append(f.name).append(" (").append(size(f.length())).append(")\n")
        }
        if (list.size > 60) sb.append("... and ").append(list.size - 60).append(" more")
        return sb.toString()
    }

    private fun openFile(ctx: Context, a: JSONObject): String {
        if (!hasAllFiles(ctx)) return "NO_PERMISSION: ask the user to press the files access button in the app settings."
        val f = File(a.getString("path"))
        if (!f.isFile) return "File not found: ${f.absolutePath}"
        val uri = Uri.parse("content://" + FileShareProvider.AUTH + Uri.encode(f.absolutePath, "/"))
        val i = Intent(Intent.ACTION_VIEW)
        i.setDataAndType(uri, mimeOf(f.name))
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        return if (launch(ctx, i)) "Opened ${f.name}" else "No app can open this file type"
    }

    private fun storageInfo(): String {
        val st = StatFs(Environment.getExternalStorageDirectory().path)
        return "Free ${size(st.availableBytes)} of ${size(st.totalBytes)}"
    }

    private fun findApp(ctx: Context, q: String): ResolveInfo? {
        val pm = ctx.packageManager
        val apps = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
        var best: ResolveInfo? = null
        var bestScore = 0
        for (r in apps) {
            val label = r.loadLabel(pm).toString().lowercase()
            val score = when {
                label == q -> 3
                label.startsWith(q) -> 2
                label.contains(q) -> 1
                label.length >= 4 && q.contains(label) -> 1
                else -> 0
            }
            if (score > bestScore) {
                bestScore = score
                best = r
            }
        }
        return best
    }

    private fun openApp(ctx: Context, a: JSONObject): String {
        val q = a.getString("name").trim().lowercase()
        if (q.isEmpty()) return "App name is empty"
        val r = findApp(ctx, q) ?: return "App not found: $q"
        val pm = ctx.packageManager
        val intent = pm.getLaunchIntentForPackage(r.activityInfo.packageName) ?: return "Cannot launch this app"
        return if (launch(ctx, intent)) "Opened " + r.loadLabel(pm) else "Could not open the app"
    }

    private fun openAppInfo(ctx: Context, a: JSONObject): String {
        val q = a.getString("name").trim().lowercase()
        val r = findApp(ctx, q) ?: return "App not found: $q"
        val i = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + r.activityInfo.packageName))
        return if (launch(ctx, i)) "Opened the info page of " + r.loadLabel(ctx.packageManager) else "Could not open the page"
    }

    // открывает проводник на нужной папке, чтобы пользователь увидел, где лежит файл
    private fun showInFolder(ctx: Context, a: JSONObject): String {
        val f = File(a.getString("path"))
        val dir = if (f.isDirectory) f else (f.parentFile ?: return "Folder not found")
        val root = Environment.getExternalStorageDirectory().absolutePath
        if (!dir.absolutePath.startsWith(root)) return "The folder is outside the main storage"
        return openFolderAt(ctx, dir.absolutePath.removePrefix(root).trim('/'), dir.absolutePath)
    }

    private fun openFolderAt(ctx: Context, rel: String, shown: String): String {
        val docUri = DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", "primary:$rel")
        val viewDir = Intent(Intent.ACTION_VIEW).setDataAndType(docUri, DocumentsContract.Document.MIME_TYPE_DIR)
        if (launch(ctx, viewDir)) return "Opened the folder $shown in the file manager"
        val browse = Intent("android.provider.action.BROWSE").setData(docUri)
        if (launch(ctx, browse)) return "Opened the folder $shown in the file manager"
        val files = ctx.packageManager.getLaunchIntentForPackage("com.google.android.apps.nbu.files")
        if (files != null && launch(ctx, files)) return "Opened the Files app (open $shown there)"
        return "Could not open a file manager. The folder is $shown"
    }

    private fun openScreen(ctx: Context, a: JSONObject): String {
        val ok = when (a.optString("name")) {
            "downloads" -> launch(ctx, Intent(DownloadManager.ACTION_VIEW_DOWNLOADS))
            "gallery" -> launch(ctx, Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY))
            "files" -> return openFolderAt(ctx, "", "/")
            "contacts" -> launch(ctx, Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI))
            "calendar" -> launch(ctx, Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR))
            "clock" -> launch(ctx, Intent(AlarmClock.ACTION_SHOW_ALARMS))
            else -> false
        }
        return if (ok) "Opened" else "Could not open that screen"
    }

    private fun listApps(ctx: Context, a: JSONObject): String {
        val f = a.optString("filter", "").trim().lowercase()
        val pm = ctx.packageManager
        val names = pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .map { it.loadLabel(pm).toString() }
            .filter { f.isEmpty() || it.lowercase().contains(f) }
            .distinct()
            .sorted()
        if (names.isEmpty()) return "No apps found"
        return names.take(60).joinToString(", ") + (if (names.size > 60) " ... (${names.size} in total)" else "")
    }

    private fun flashlight(ctx: Context, on: Boolean): String {
        val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val id = cm.cameraIdList.firstOrNull {
            cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return "This phone has no flashlight"
        cm.setTorchMode(id, on)
        return if (on) "Flashlight on" else "Flashlight off"
    }

    private fun addEvent(ctx: Context, a: JSONObject): String {
        val start = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).parse(a.getString("start")) ?: return "Bad date format"
        val dur = a.optInt("duration_minutes", 60)
        val i = Intent(Intent.ACTION_INSERT)
            .setData(CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE, a.getString("title"))
            .putExtra(CalendarContract.Events.EVENT_LOCATION, a.optString("location", ""))
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start.time)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, start.time + dur * 60000L)
        return if (launch(ctx, i)) "Calendar event draft opened" else "No calendar app found"
    }
}
