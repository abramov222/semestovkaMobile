package com.example.itjobs

import android.app.Application
import com.example.itjobs.di.AppContainer
import com.example.itjobs.di.DefaultAppContainer

class ItJobsApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
    }
}
