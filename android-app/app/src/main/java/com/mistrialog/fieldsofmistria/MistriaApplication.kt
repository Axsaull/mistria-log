package com.mistrialog.fieldsofmistria

import android.app.Application
import com.mistrialog.fieldsofmistria.data.local.MistriaDatabase
import com.mistrialog.fieldsofmistria.data.local.UserPreferencesStore
import com.mistrialog.fieldsofmistria.data.repository.MistriaRepository

class MistriaApplication : Application() {
    val database: MistriaDatabase by lazy { MistriaDatabase.getInstance(this) }
    val preferencesStore: UserPreferencesStore by lazy { UserPreferencesStore(this) }
    val repository: MistriaRepository by lazy {
        MistriaRepository(
            context = this,
            db = database,
            prefs = preferencesStore,
        )
    }
}
