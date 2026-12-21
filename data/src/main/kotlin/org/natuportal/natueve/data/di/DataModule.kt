package org.natuportal.natueve.data.di

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import org.koin.dsl.module
import org.natuportal.natueve.data.config.ApiConfig
import org.natuportal.natueve.data.config.SupabaseConfig
import org.natuportal.natueve.data.event.KtorEventRepository
import org.natuportal.natueve.domain.event.EventRepository

val dataModule = module {
    single {
        val config = get<ApiConfig>()
        HttpClient(OkHttp) {
            install(ContentNegotiation) {
                json(
                    Json {
                        ignoreUnknownKeys = true
                    },
                )
            }
            defaultRequest {
                url(config.baseUrl)
            }
        }
    }
    single<SupabaseClient> {
        val config = get<SupabaseConfig>()
        createSupabaseClient(
            supabaseUrl = config.url,
            supabaseKey = config.publishableKey,
        ) {
            install(Auth)
        }
    }
    single<EventRepository> { KtorEventRepository(get()) }
}
