package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.FestRepository
import com.example.data.repository.OfficialContentRepository
import com.example.ui.navigation.AiuYouthFestApp
import com.example.ui.viewmodel.FestViewModel
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (!intent.getBooleanExtra(EXTRA_IGNORE_SAVED_CRASH, false)) {
            val savedCrash = AiuYouthFestApplication.readCrashLog(this)
            if (!savedCrash.isNullOrBlank()) {
                val reportIntent = Intent(this, CrashReportActivity::class.java).apply {
                    putExtra(CrashReportActivity.EXTRA_STACK_TRACE, savedCrash)
                }
                startActivity(reportIntent)
                finish()
                return
            }
        }

        enableEdgeToEdge()

        setContent {
            val viewModel: FestViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = safeGetFirestore(app)
                        FestViewModel(
                            repository = FestRepository(db, app, enableDebugFallback = true),
                            prefsRepo = UserPreferencesRepository(app),
                            officialContentRepository = OfficialContentRepository(app)
                        )
                    }
                }
            )
            AiuYouthFestApp(viewModel = viewModel)
        }
    }

    private fun safeGetFirestore(context: Context): FirebaseFirestore? {
        return runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            if (FirebaseApp.getApps(context).isEmpty()) {
                Log.w(TAG, "FirebaseApp could not be initialized; continuing with offline/empty state.")
                null
            } else {
                val databaseId = context.getString(R.string.firestore_database_id)
                FirebaseFirestore.getInstance(databaseId)
            }
        }.onFailure { err ->
            Log.e(TAG, "Optional Firebase/Firestore init failed on startup", err)
        }.getOrNull()
    }

    companion object {
        private const val TAG = "MainActivity"
        const val EXTRA_IGNORE_SAVED_CRASH = "extra_ignore_saved_crash"
    }
}
