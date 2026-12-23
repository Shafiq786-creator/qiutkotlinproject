package com.example.di

import android.content.Context
import com.example.R
import com.example.core.ConnectivityObserver
import com.example.core.PreferencesManager
import com.example.data.local.AwiemsDatabase
import com.example.data.repository.AuthRepository
import com.example.data.repository.AwiemsRepository
import com.example.data.sync.SyncManager
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    // Initialize lightweight preferences & auth immediately; defer heavier DB/Firestore creation
    // until first use so Application.onCreate() and MainActivity's first frame never stall SurfaceSyncGroup.
    val preferencesManager: PreferencesManager by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        PreferencesManager(appContext)
    }

    val auth: FirebaseAuth by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        Firebase.auth
    }

    val database: AwiemsDatabase by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AwiemsDatabase.getInstance(appContext)
    }

    val firestore: FirebaseFirestore by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        FirebaseFirestore.getInstance(
            appContext.getString(R.string.firestore_database_id)
        )
    }

    val connectivityObserver: ConnectivityObserver by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        ConnectivityObserver(appContext)
    }

    val syncManager: SyncManager by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        SyncManager(
            context = appContext,
            syncQueueDao = database.syncQueueDao(),
            db = firestore,
            auth = auth
        )
    }

    val authRepository: AuthRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AuthRepository(
            auth = auth,
            db = firestore,
            userProfileDao = database.userProfileDao()
        )
    }

    val awiemsRepository: AwiemsRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        AwiemsRepository(
            db = firestore,
            auth = auth,
            database = database,
            syncManager = syncManager
        )
    }

    val adminRepository: com.example.data.repository.AdminRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        com.example.data.repository.AdminRepository(
            db = firestore,
            auth = auth,
            database = database
        )
    }

    val announcementRepository: com.example.data.repository.AnnouncementRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        com.example.data.repository.AnnouncementRepository(
            db = firestore,
            auth = auth,
            database = database
        )
    }

    val appSettingsRepository: com.example.data.repository.AppSettingsRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        com.example.data.repository.AppSettingsRepository(
            db = firestore,
            auth = auth,
            preferencesManager = preferencesManager
        )
    }
}

