package com.example.calle80.scanner

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.util.Log
import androidx.core.content.ContextCompat

class ScannerManager (
    private val context: Context,
    private val callback: ScannerCallback
){

    private val ACTION_BARCODE_DATA = "com.example.calle80.BARCODE"
    private val ACTION_CLAIM_SCANNER =
        "com.honeywell.aidc.action.ACTION_CLAIM_SCANNER"
    private val ACTION_RELEASE_SCANNER =
        "com.honeywell.aidc.action.ACTION_RELEASE_SCANNER"

    private val EXTRA_SCANNER = "com.honeywell.aidc.extra.EXTRA_SCANNER"
    private val EXTRA_PROFILE = "com.honeywell.aidc.extra.EXTRA_PROFILE"
    private val EXTRA_PROPERTIES = "com.honeywell.aidc.extra.EXTRA_PROPERTIES"

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ACTION_BARCODE_DATA) {
                // Según la página 8, primero verifica la versión del Intent API
                val version = intent.getIntExtra("version", 0)

                val data = if (version >= 1) {
                    intent.getStringExtra("data") ?: ""
                } else {
                    // Versiones muy antiguas usaban "barcodeData" o simplemente enviaban el string
                    intent.getStringExtra("data") ?: intent.getStringExtra("barcodeData") ?: ""
                }

                if (data.isNotEmpty()) {
                    callback.onScan(data)
                }
            }
        }

    }

    // Iniciar scanner
    fun start() {
        context.registerReceiver(receiver, IntentFilter(ACTION_BARCODE_DATA))
        claimScanner()
    }

    // Detener scanner
    fun stop() {
        context.unregisterReceiver(receiver)
        releaseScanner()
    }

    // Configurar scanner
    private fun claimScanner() {

        val properties = Bundle().apply {
            // Forzamos el envío por Intent y definimos la acción
            putBoolean("DPR_DATA_INTENT", true)
            putString("DPR_DATA_INTENT_ACTION", ACTION_BARCODE_DATA)

            // RECOMENDACIÓN: Añade esta propiedad para asegurar que no se envíe
            // como pulsaciones de teclado simultáneamente (Key Stroke)
            putBoolean("DPR_EDIT_TEXT_WEDGE", false)
        }

        val intent = Intent(ACTION_CLAIM_SCANNER).apply {
            setPackage("com.intermec.datacollectionservice")
            putExtra(EXTRA_SCANNER, "dcs.scanner.imager")
            // Prueba quitando el EXTRA_PROFILE o poniéndolo en null para
            // que use las propiedades del Bundle exclusivamente.
            putExtra(EXTRA_PROPERTIES, properties)
        }
        context.sendBroadcast(intent)
    }

    private fun releaseScanner() {
        context.sendBroadcast(Intent(ACTION_RELEASE_SCANNER))
    }


}