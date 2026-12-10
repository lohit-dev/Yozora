package com.king_grey.yozora

import android.app.Application
import com.king_grey.yozora.di.AppContainer

class YozoraApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
