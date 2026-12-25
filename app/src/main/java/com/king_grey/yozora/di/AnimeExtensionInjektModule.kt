package com.king_grey.yozora.di

import android.app.Application
import android.content.Context
import eu.kanade.tachiyomi.network.NetworkHelper
import kotlinx.serialization.json.Json
import uy.kohesive.injekt.api.InjektModule
import uy.kohesive.injekt.api.InjektRegistrar
import uy.kohesive.injekt.api.addSingletonFactory

/** Provides the host services that extension API classes resolve through Injekt. */
class AnimeExtensionInjektModule(
    private val application: Application,
    private val networkHelper: NetworkHelper,
    private val json: Json,
) : InjektModule {
    override fun InjektRegistrar.registerInjectables() {
        addSingletonFactory { application }
        addSingletonFactory<Context> { application }
        addSingletonFactory { networkHelper }
        addSingletonFactory { json }
    }
}
