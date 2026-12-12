package com.up.android

import android.app.Application
import com.up.android.data.remote.RetrofitClient

class UpApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        RetrofitClient.init(this)
    }
}
