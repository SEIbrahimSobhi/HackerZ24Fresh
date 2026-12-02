package com.example.hackerz24.vpn

import android.content.Context
import android.content.Intent
import android.net.VpnService
import java.io.File

class CaptureVpnController(private val ctx: Context) {
    fun prepareIntent(): Intent? = VpnService.prepare(ctx)
    fun start() { val i = Intent(ctx, CaptureVpnService::class.java); if (android.os.Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i) else ctx.startService(i) }
    fun stop() { ctx.startService(Intent(ctx, CaptureVpnService::class.java).setAction(CaptureVpnService.ACTION_STOP)) }
    fun exportCaPem(): File = LocalCa(File(ctx.filesDir, "ca")).apply { LocalCa.registerProvider(); ensureCa() }.exportCaPem(File(ctx.cacheDir, "ca/hackerz24-ca.pem"))
    fun openChrome(url: String) { val i = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)).setPackage("com.android.chrome").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); try { ctx.startActivity(i) } catch (_: Exception) { ctx.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
}
