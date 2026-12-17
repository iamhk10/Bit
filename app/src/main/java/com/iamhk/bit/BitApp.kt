package com.iamhk.bit

import android.app.Application
import com.iamhk.bit.data.Prefs
import com.iamhk.bit.data.Repo
import com.iamhk.bit.notify.Reminder

class BitApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        Repo.init(this)
        Reminder.schedule(this)
    }
}
