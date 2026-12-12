package com.ios26.suite

import android.app.Application
import com.ios26.suite.core.BackdropProvider
import com.ios26.suite.core.Haptics
import com.ios26.suite.core.SuiteStore
import com.ios26.suite.core.SystemControls

class IosApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SuiteStore.init(this)
        Haptics.init(this)
        BackdropProvider.start(this)
        SystemControls.init(this)
    }
}
