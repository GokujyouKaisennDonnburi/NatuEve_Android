package org.natuportal.natueve

import android.app.Application
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.dsl.module
import org.natuportal.natueve.data.config.ApiConfig
import org.natuportal.natueve.data.config.SupabaseConfig
import org.natuportal.natueve.data.di.dataModule

private val appConfigModule = module {
    single { ApiConfig(baseUrl = BuildConfig.API_BASE_URL) }
    single {
        SupabaseConfig(
            url = BuildConfig.SUPABASE_URL,
            publishableKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY,
        )
    }
}

class NatuEveApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@NatuEveApplication)
            modules(appConfigModule, dataModule)
        }
    }
}
