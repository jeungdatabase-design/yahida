package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Shared singleton Moshi instance so KSP-generated adapters and reflection fallbacks
 * are initialized once per process instead of per repository/preference/converter instance.
 */
object YahidaJson {
    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
}
