package com.smellouk.konitordemo.network

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.TextView
import com.smellouk.konitor.network.NetworkInfo
import com.smellouk.konitordemo.R
import com.smellouk.konitordemo.ui.LoadGenerator
import com.smellouk.konitordemo.ui.ToggleLoadScreen
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class NetworkScreen : ToggleLoadScreen(
    R.layout.screen_network,
    R.id.networkButton,
    R.string.network_start,
    R.string.network_stop
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    private var rxApp: TextView? = null
    private var txApp: TextView? = null
    private var rxSystem: TextView? = null
    private var txSystem: TextView? = null
    private var status: TextView? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        rxApp = view.findViewById(R.id.networkRxApp)
        txApp = view.findViewById(R.id.networkTxApp)
        rxSystem = view.findViewById(R.id.networkRxSystem)
        txSystem = view.findViewById(R.id.networkTxSystem)
        status = view.findViewById(R.id.networkStatus)
    }

    override fun onDestroyView() {
        rxApp = null
        txApp = null
        rxSystem = null
        txSystem = null
        status = null
        super.onDestroyView()
    }

    fun update(info: NetworkInfo) {
        if (info == NetworkInfo.NOT_SUPPORTED || info == NetworkInfo.UNSUPPORTED) {
            rxApp?.setText(R.string.not_supported)
            return
        }
        rxApp?.text = getString(R.string.network_rx_app, info.rxAppInMb)
        txApp?.text = getString(R.string.network_tx_app, info.txAppInMb)
        rxSystem?.text = getString(R.string.network_rx_system, info.rxSystemTotalInMb)
        txSystem?.text = getString(R.string.network_tx_system, info.txSystemTotalInMb)
    }

    override fun startLoad(load: LoadGenerator) {
        status?.text = ""
        load.start { isActive ->
            val error = download(isActive)
            mainHandler.post { if (isActive()) onDownloadFinished(error) }
        }
    }

    private fun onDownloadFinished(error: String?) {
        stopBottleneck()
        status?.text = if (error == null) {
            getString(R.string.network_done)
        } else {
            getString(R.string.network_failed, error)
        }
    }

    /** Returns null on success, otherwise a description of what went wrong. */
    private fun download(isActive: () -> Boolean): String? {
        val connection = URL(DOWNLOAD_URL).openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        connection.useCaches = false
        return try {
            connection.inputStream.use { input ->
                val buffer = ByteArray(BUFFER_BYTES)
                var read = input.read(buffer)
                while (read >= 0 && isActive()) read = input.read(buffer)
            }
            null
        } catch (e: IOException) {
            e.message ?: e.javaClass.simpleName
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val DOWNLOAD_URL = "https://speed.cloudflare.com/__down?bytes=5000000"
        const val TIMEOUT_MS = 10_000
        const val BUFFER_BYTES = 16 * 1024
    }
}
