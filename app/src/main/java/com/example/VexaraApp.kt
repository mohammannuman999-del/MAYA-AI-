package com.example

import android.app.Application

class VexaraApp : Application() {
    lateinit var container: VexaraContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = VexaraContainer(this)
    }
}
