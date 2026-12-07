package com.xiaojiaoyin.easynote

import android.app.Application
import com.xiaojiaoyin.easynote.data.AppGraph

class EasyNoteApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppGraph.init(this)
    }
}
