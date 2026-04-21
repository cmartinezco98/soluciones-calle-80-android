package com.example.calle80


import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.calle80.API.ApiService
import com.example.calle80.API.RetrofitClient
import com.example.calle80.scanner.ScannerCallback
import com.example.calle80.scanner.ScannerManager
import com.example.calle80.ui.theme.Calle80Theme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity(),ScannerCallback{
    private lateinit var scannerManager: ScannerManager
    lateinit var tvCufe: TextView
    lateinit var tvEstado: TextView
    lateinit var progressBar: ProgressBar
    var isProcessing = false
    var lastCufe = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        scannerManager = ScannerManager(this, this)
        setContentView(R.layout.activity_main)
        tvCufe = findViewById(R.id.tvCufe)
        tvEstado = findViewById(R.id.tvEstado)
        progressBar = findViewById(R.id.progressBar)

    }

    override fun onResume() {
        super.onResume()
        scannerManager.start()
    }

    override fun onPause() {
        super.onPause()
        scannerManager.stop()
    }

    // Aquí llegan los escaneos
    override fun onScan(data: String) {

        if (isProcessing) return
        val cufe = parseCufe(data)
        if (cufe == lastCufe) return
        tvCufe.text = "Factura: ${parceNumberinvoice(data)}"
        validarFactura(cufe)
        lastCufe = cufe
    }

    fun parceNumberinvoice(qr: String): String{
        val regex = Regex("NumFac:\\s*([A-Z0-9]+" +
                ")")
        val match = regex.find(qr)
        return match?.groupValues?.get(1) ?: "CLXXXXXXXX";
    }

    fun parseCufe(qr: String): String {
        val regex = Regex("CUFE:\\s*([a-fA-F0-9]{64,96})")
        val match = regex.find(qr)
        return match?.groupValues?.get(1) ?: "QR no válido"
    }

    fun validarFactura(cufe: String) {
        isProcessing = true
        if (cufe.isEmpty()) {
            tvEstado.text = "❌ Factura no válida"
            tvEstado.setTextColor(android.graphics.Color.RED)
            return
        }

        // 🔒 bloquear escaneo
        isProcessing = true

        progressBar.visibility = View.VISIBLE
        tvEstado.text = "Validando..."
        tvEstado.setTextColor(android.graphics.Color.BLUE)
        Log.d("TEST_FLOW", "Entró a validarFactura con: $cufe")

        CoroutineScope(Dispatchers.IO).launch {
            Log.d("TEST_Courotine", "Entro a Courotine")
            try {
                // 🔥 AQUÍ va el CUFE por URL
                Log.d("TEST_CALL", "Antes de llamada")
                val response = RetrofitClient.api.validarFactura(cufe)
                Log.d("TEST_CALL", "Despues de llamada")
                withContext(Dispatchers.Main) {

                    progressBar.visibility = View.GONE

                    if (response.isSuccessful) {

                        val body = response.body()

                        when (body?.status) {

                            "ok" -> {
                                tvEstado.text = "✅ Factura registrada"
                                tvEstado.setTextColor(android.graphics.Color.parseColor("#2E7D32"))
                            }

                            "duplicado" -> {
                                tvEstado.text = "⚠️ Ya fue escaneada"
                                tvEstado.setTextColor(android.graphics.Color.parseColor("#F9A825"))
                            }

                            "no_encontrado" -> {
                                tvEstado.text = "⚠️ Factura no encontrada"
                                tvEstado.setTextColor(android.graphics.Color.parseColor("#F9A825"))
                            }

                            else -> {
                                tvEstado.text = "❌ Respuesta desconocida"
                                tvEstado.setTextColor(android.graphics.Color.RED)
                            }
                        }

                    } else {
                        tvEstado.text = "❌ Error servidor"
                        tvEstado.setTextColor(android.graphics.Color.RED)
                    }
                }

            } catch (e: Exception) {

                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    tvEstado.text = "❌ Sin conexión"
                    tvEstado.setTextColor(android.graphics.Color.RED)
                }

            } finally {
                isProcessing = false // 🔓 desbloquear
            }
        }
    }

}

@Composable
fun ScannerScreen(code: String,estado: Modifier = Modifier) {
    Text(
        text = " $code",
//        modifier = estado
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    Calle80Theme {
        ScannerScreen("Android")
    }
}

