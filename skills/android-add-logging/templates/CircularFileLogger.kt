package __PACKAGE__

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.provider.Settings
import android.util.Log
import java.io.File
import java.io.FileWriter
import java.io.PrintWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Mirrors this app's own logcat output into two rotating 512 KB files under
 * <externalFilesDir>/logs, so logs survive process death and can be shared from the device.
 *
 * Existing Log.* calls need no changes: a background thread reads `logcat --pid=<own pid>`.
 * While USB debugging is connected, the reader pauses (logcat is available live then) and
 * resumes when the cable is unplugged.
 *
 * File format: "yyyy-MM-dd HH:mm:ss.SSS P/Tag: message", where the timestamp is the write time.
 * Each session starts with "=== File logging started ===", followed by up to 500 replayed
 * earlier lines. Consecutive duplicates are written once, then summarized as "<line> [×N total]".
 */
@SuppressLint("StaticFieldLeak") // holds the application context only
object CircularFileLogger {
    private const val TAG = "CircularFileLogger"
    private const val MAX_FILE_SIZE = 512 * 1024L   // two files → ~1 MB total on disk
    private const val LOG_DIR = "logs"
    private const val FILE_A = "app_log_1.txt"      // current
    private const val FILE_B = "app_log_2.txt"      // previous (rotated)

    @Volatile private var appContext: Context? = null
    @Volatile private var logDir: File? = null
    @Volatile private var enabled = false
    @Volatile private var readerThread: Thread? = null
    @Volatile private var logcatProcess: Process? = null
    @Volatile private var receiverRegistered = false
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
    private val lock = Any()
    private var lastMsg = ""
    private var lastMsgCount = 0

    fun init(context: Context, isEnabled: Boolean = true) {
        appContext = context.applicationContext
        logDir = File(context.getExternalFilesDir(null), LOG_DIR).also { it.mkdirs() }
        setEnabled(isEnabled)
    }

    /** Safe to call at any time after [init], e.g. from a Settings toggle. */
    fun setEnabled(isEnabled: Boolean) {
        enabled = isEnabled
        val ctx = appContext ?: return
        if (isEnabled) {
            registerUsbReceiver(ctx)
            if (!isAdbConnected(ctx)) startReader()
        } else {
            stopReader()
        }
    }

    /** Oldest first. */
    fun logFiles(): List<File> {
        val dir = logDir ?: return emptyList()
        return listOfNotNull(
            File(dir, FILE_B).takeIf { it.exists() },
            File(dir, FILE_A).takeIf { it.exists() }
        )
    }

    fun combinedLog(): String =
        logFiles().joinToString(separator = "") { it.readText() }

    // ── Internal ────────────────────────────────────────────────────────────

    private fun isAdbConnected(context: Context): Boolean {
        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        return isAdbConnected(context, battery)
    }

    private fun isAdbConnected(context: Context, batteryIntent: Intent?): Boolean {
        val adbEnabled = Settings.Global.getInt(
            context.contentResolver, Settings.Global.ADB_ENABLED, 0
        ) != 0
        val plugged = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        return adbEnabled && plugged == BatteryManager.BATTERY_PLUGGED_USB
    }

    private fun startReader() {
        synchronized(this) {
            if (readerThread?.isAlive == true) return
            readerThread = Thread {
                try {
                    val pid = android.os.Process.myPid()
                    val process = Runtime.getRuntime().exec(
                        arrayOf("logcat", "--pid=$pid", "-v", "tag", "-T", "500")
                    )
                    logcatProcess = process
                    writeRaw("=== File logging started ===")
                    process.inputStream.bufferedReader().use { reader ->
                        while (enabled) {
                            val line = reader.readLine() ?: break
                            writeRaw(line)
                        }
                    }
                } catch (e: Exception) {
                    if (enabled) Log.e(TAG, "CircularFileLogger reader failed", e)
                }
            }.also { it.isDaemon = true; it.start() }
        }
    }

    private fun stopReader() {
        synchronized(this) {
            // readLine() is not interruptible; destroying the process closes the stream.
            logcatProcess?.destroy()
            logcatProcess = null
            readerThread = null
        }
    }

    private fun registerUsbReceiver(context: Context) {
        if (receiverRegistered) return
        receiverRegistered = true
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                if (!enabled) return
                if (isAdbConnected(ctx, intent)) stopReader() else startReader()
            }
        }
        // ACTION_BATTERY_CHANGED is a protected system broadcast: no export flag needed.
        context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }

    private fun writeRaw(rawLine: String) {
        val dir = logDir ?: return
        val timestamp = dateFormat.format(Date())
        synchronized(lock) {
            try {
                if (rawLine == lastMsg) { lastMsgCount++; return }
                val toWrite = buildString {
                    if (lastMsgCount > 1) append("$timestamp $lastMsg [×$lastMsgCount total]\n")
                    append("$timestamp $rawLine\n")
                }
                lastMsg = rawLine
                lastMsgCount = 1
                val fileA = File(dir, FILE_A)
                val target = if (fileA.length() < MAX_FILE_SIZE) fileA
                else { File(dir, FILE_B).delete(); fileA.renameTo(File(dir, FILE_B)); File(dir, FILE_A) }
                PrintWriter(FileWriter(target, true)).use { it.print(toWrite) }
            } catch (e: Exception) {
                Log.e(TAG, "CircularFileLogger write failed", e)
            }
        }
    }
}
