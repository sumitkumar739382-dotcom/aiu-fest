package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge

class CrashReportActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val showTrace = BuildConfig.DEBUG
        val stackTrace = if (showTrace) {
            intent.getStringExtra(EXTRA_STACK_TRACE)
                ?.takeIf { it.isNotBlank() }
                ?: AiuYouthFestApplication.readCrashLog(this)
                ?: "No crash trace details were recorded."
        } else {
            ""
        }

        val dp = { value: Int ->
            TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP,
                value.toFloat(),
                resources.displayMetrics
            ).toInt()
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#FBF4E6"))
            setPadding(dp(18), dp(42), dp(18), dp(24))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val titleView = TextView(this).apply {
            text = if (showTrace) "Kashi Yuva Mahotsav — Startup Crash Report" else "Something went wrong"
            setTextColor(Color.parseColor("#7A1F2B"))
            textSize = 20f
            setTypeface(Typeface.DEFAULT_BOLD)
        }
        root.addView(titleView)

        val subtitleView = TextView(this).apply {
            text = if (showTrace) {
                "The app hit an unexpected startup error. Copy or share this report with the BHU / KCC dev team, or tap Restart app."
            } else {
                "The app hit an unexpected error. Tap Restart app to continue."
            }
            setTextColor(Color.parseColor("#3B2B2D"))
            textSize = 14f
            setPadding(0, dp(6), 0, dp(12))
        }
        root.addView(subtitleView)

        if (showTrace) {
            val scrollView = ScrollView(this).apply {
                setBackgroundColor(Color.parseColor("#FFFDF9"))
                setPadding(dp(12), dp(12), dp(12), dp(12))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    0,
                    1f
                )
            }

            val traceTextView = TextView(this).apply {
                text = stackTrace
                setTextColor(Color.parseColor("#1E1416"))
                textSize = 12f
                typeface = Typeface.MONOSPACE
                setTextIsSelectable(true)
            }
            scrollView.addView(traceTextView)
            root.addView(scrollView)
        }

        val buttonRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(14), 0, 0)
        }

        if (showTrace) {
            val btnCopy = Button(this).apply {
                text = "Copy"
                minHeight = dp(48)
                setOnClickListener {
                    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(ClipData.newPlainText("Kashi Yuva Mahotsav Crash Trace", stackTrace))
                    Toast.makeText(this@CrashReportActivity, "Crash trace copied", Toast.LENGTH_SHORT).show()
                }
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = dp(8)
                }
            }

            val btnShare = Button(this).apply {
                text = "Share"
                minHeight = dp(48)
                setOnClickListener {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Kashi Yuva Mahotsav Crash Report")
                        putExtra(Intent.EXTRA_TEXT, stackTrace)
                    }
                    runCatching {
                        startActivity(Intent.createChooser(shareIntent, "Share Crash Report"))
                    }.onFailure {
                        Toast.makeText(this@CrashReportActivity, "No sharing app found", Toast.LENGTH_SHORT).show()
                    }
                }
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = dp(8)
                }
            }

            buttonRow.addView(btnCopy)
            buttonRow.addView(btnShare)
        }

        val btnRestart = Button(this).apply {
            text = "Restart app"
            minHeight = dp(48)
            setBackgroundColor(Color.parseColor("#7A1F2B"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                AiuYouthFestApplication.clearCrashLog(this@CrashReportActivity)
                val relaunch = Intent(this@CrashReportActivity, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    putExtra(MainActivity.EXTRA_IGNORE_SAVED_CRASH, true)
                }
                startActivity(relaunch)
                finish()
            }
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f)
        }

        buttonRow.addView(btnRestart)
        root.addView(buttonRow)

        setContentView(root)
    }

    companion object {
        const val EXTRA_STACK_TRACE = "extra_stack_trace"
    }
}
