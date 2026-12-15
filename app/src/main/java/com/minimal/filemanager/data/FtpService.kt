package com.minimal.filemanager.data

import android.app.Service
import android.content.Intent
import android.os.Environment
import android.os.IBinder
import org.apache.ftpserver.FtpServer
import org.apache.ftpserver.FtpServerFactory
import org.apache.ftpserver.listener.ListenerFactory
import org.apache.ftpserver.usermanager.impl.BaseUser
import org.apache.ftpserver.usermanager.impl.WritePermission
import java.net.Inet4Address
import java.net.NetworkInterface

class FtpService : Service() {
    private var server: FtpServer? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val port = intent?.getIntExtra("PORT", 2221) ?: 2221
        val serverFactory = FtpServerFactory()
        val listenerFactory = ListenerFactory().apply { this.port = port }
        serverFactory.addListener("default", listenerFactory.createListener())

        val user = BaseUser().apply {
            name = "minimal"
            password = "1234"
            homeDirectory = Environment.getExternalStorageDirectory().absolutePath
            authorities = listOf(WritePermission())
        }
        serverFactory.userManager.save(user)
        server = serverFactory.createServer().apply { start() }
        return START_STICKY
    }

    override fun onDestroy() {
        server?.stop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        fun getLocalIpAddress(): String {
            NetworkInterface.getNetworkInterfaces()?.toList()?.forEach { netInterface ->
                netInterface.inetAddresses?.toList()?.forEach { address ->
                    if (!address.isLoopbackAddress && address is Inet4Address) {
                        return address.hostAddress ?: "127.0.0.1"
                    }
                }
            }
            return "127.0.0.1"
        }
    }
}
