package com.example.hackerz24.app

import android.app.Application
import com.example.hackerz24.vpn.LocalCa

class HackerZ24App : Application() {
    override fun onCreate() { super.onCreate(); LocalCa.registerProvider() }
}
