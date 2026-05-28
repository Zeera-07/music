package com.example

import com.squareup.moshi.Json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

data class Song(
    @Json(name = "id") val id: String,
    @Json(name = "title") val title: String,
    @Json(name = "artist") val artist: String,
    @Json(name = "audio_url") val audio_url: String,
    @Json(name = "cover_url") val cover_url: String,
    @Json(name = "duration") val duration: String, // E.g., "3:45" or raw seconds
    @Json(name = "created_at") val created_at: String? = null,
    @Json(name = "genre") val genre: String? = null
)

interface SupabaseApi {
    @GET("rest/v1/songs")
    suspend fun fetchSongs(
        @Header("apikey") apiKey: String,
        @Header("Authorization") authorization: String,
        @Query("select") select: String = "*"
    ): List<Song>
}

object SupabaseClient {
    private fun createOkHttpClient(): OkHttpClient {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        return OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(loggingInterceptor)
            .build()
    }

    suspend fun getSongs(url: String, anonKey: String): List<Song> = withContext(Dispatchers.IO) {
        val normalizedUrl = if (url.endsWith("/")) url else "$url/"
        val retrofit = Retrofit.Builder()
            .baseUrl(normalizedUrl)
            .client(createOkHttpClient())
            .addConverterFactory(MoshiConverterFactory.create())
            .build()
        
        val api = retrofit.create(SupabaseApi::class.java)
        val authHeader = "Bearer $anonKey"
        api.fetchSongs(apiKey = anonKey, authorization = authHeader)
    }
}
