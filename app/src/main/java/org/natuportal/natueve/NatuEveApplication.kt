package org.natuportal.natueve

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.network.ktor3.KtorNetworkFetcherFactory
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import org.natuportal.natueve.data.config.ApiConfig
import org.natuportal.natueve.data.config.SupabaseConfig
import org.natuportal.natueve.data.di.dataModule
import org.natuportal.natueve.domain.event.TagNameNormalizer
import org.natuportal.natueve.platform.NfkcTagNameNormalizer
import org.natuportal.natueve.ui.eventdetail.EventDetailViewModel
import org.natuportal.natueve.ui.eventlist.EventListViewModel

private val appConfigModule = module {
    single { ApiConfig(baseUrl = BuildConfig.API_BASE_URL) }
    single {
        SupabaseConfig(
            url = BuildConfig.SUPABASE_URL,
            publishableKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY,
        )
    }
}

// 画面の ViewModel。理由は ADR-0010
private val viewModelModule = module {
    single<TagNameNormalizer> { NfkcTagNameNormalizer }
    viewModel { EventListViewModel(BuildConfig.WEB_BASE_URL, get(), get()) }
    viewModel { params ->
        EventDetailViewModel(
            eventId = params.get(),
            webBaseUrl = BuildConfig.WEB_BASE_URL,
            repository = get(),
            savedStateHandle = get(),
        )
    }
}

class NatuEveApplication :
    Application(),
    SingletonImageLoader.Factory {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@NatuEveApplication)
            modules(appConfigModule, dataModule, viewModelModule)
        }
    }

    // 画像はメモリにだけキャッシュし、端末のストレージには保存しない。
    // 写真の EXIF に位置情報が残っている可能性があるため（理由は ADR-0011）
    override fun newImageLoader(context: PlatformContext): ImageLoader = ImageLoader.Builder(context)
        .diskCache(null)
        .components { add(KtorNetworkFetcherFactory()) }
        .build()
}
