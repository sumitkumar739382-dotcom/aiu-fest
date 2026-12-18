package com.example

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.system.exitProcess

class AiuYouthFestApplication : Application() {

    override fun onCreate() {
        installStartupCrashHandler()
        super.onCreate()
    }

    private fun installStartupCrashHandler() {
        if (!BuildConfig.DEBUG) return
        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val trace = buildCrashReport(thread, throwable)
            Log.e(TAG, "Uncaught exception on thread ${thread.name}", throwable)
            writeCrashLog(this, trace)

            runCatching {
                val reportIntent = Intent(this, CrashReportActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK or
                            Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                    )
                    putExtra(CrashReportActivity.EXTRA_STACK_TRACE, trace)
                }
                startActivity(reportIntent)
            }

            if (isRobolectricTestEnv()) {
                previousHandler?.uncaughtException(thread, throwable)
            } else {
                runCatching { Thread.sleep(250L) }
                Process.killProcess(Process.myPid())
                exitProcess(10)
            }
        }
    }

    private fun buildCrashReport(thread: Thread, throwable: Throwable): String {
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(Date())
        return buildString {
            appendLine("Kashi Yuva Mahotsav — Diagnostic Crash Report")
            appendLine("Timestamp: $timestamp")
            appendLine("App: ${BuildConfig.APPLICATION_ID} v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT})")
            appendLine("Thread: ${thread.name}")
            appendLine()
            append(Log.getStackTraceString(throwable))
        }
    }

    private fun isRobolectricTestEnv(): Boolean =
        Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

    companion object {
        private const val TAG = "AiuCrashHandler"
        private const val CRASH_LOG_FILE_NAME = "startup_crash.log"

        fun crashLogFile(context: Context): File = File(context.filesDir, CRASH_LOG_FILE_NAME)

        fun writeCrashLog(context: Context, report: String) {
            runCatching {
                crashLogFile(context).writeText(report, Charsets.UTF_8)
            }
        }

        fun readCrashLog(context: Context): String? = runCatching {
            val file = crashLogFile(context)
            if (file.exists()) file.readText(Charsets.UTF_8).takeIf { it.isNotBlank() } else null
        }.getOrNull()

        fun clearCrashLog(context: Context) {
            runCatching {
                val file = crashLogFile(context)
                if (file.exists()) file.delete()
            }
        }
    }
}
