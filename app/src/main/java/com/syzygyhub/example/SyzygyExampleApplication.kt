package com.syzygyhub.example

import android.app.Application
import com.syzygyhub.core.lifecycle.android.bindToProcessLifecycle
import com.syzygyhub.example.crash.installCrashHandler
import com.syzygyhub.example.di.AppHost
import com.syzygyhub.example.di.AppPlatform
import kotlinx.coroutines.launch

class SyzygyExampleApplication : Application() {
    lateinit var host: AppHost
        private set

    override fun onCreate() {
        super.onCreate()
        val platform = AppPlatform(this)
        host = AppHost(platform)
        // Installed before anything else starts, so that a failure during start-up is reported too.
        installCrashHandler(platform.crashReporter)
        platform.lifecycle.bindToProcessLifecycle()
        platform.mainScope.launch { host.start() }
    }
}
