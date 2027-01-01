package com.cosninja.darts

import android.app.Application
import com.cosninja.darts.analytics.FirebaseIdentityBinder

class CosNinjaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseIdentityBinder.bindFromContext(this)
    }
}
