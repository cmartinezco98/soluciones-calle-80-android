package com.example.calle80


import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.calle80.API.ApiService
import com.example.calle80.API.DataInvoiceReceptionRequest
import com.example.calle80.API.RetrofitClient
import com.example.calle80.scanner.ScannerCallback
import com.example.calle80.scanner.ScannerManager
import com.example.calle80.ui.theme.Calle80Theme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.handleCoroutineException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity(),ScannerCallback{
    private lateinit var scannerManager: ScannerManager
    lateinit var tvCufe: TextView
    lateinit var tvEstado: TextView
    lateinit var progressBar: ProgressBar
    lateinit var tvCountInvoicesCredit: TextView
    lateinit var tvCountInvoicesCounted: TextView
    lateinit var tvValorTotal: TextView
    lateinit var spinnerRoutes: Spinner
    lateinit var buttonScanner: Button
    var isProcessing:Boolean = false
    var lastCufe:String = ""
    var currentRoute:String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        scannerManager = ScannerManager(this, this)
        setContentView(R.layout.activity_main)
        tvCufe = findViewById(R.id.tvCufe)
        tvEstado = findViewById(R.id.tvEstado)
        progressBar = findViewById(R.id.progressBar)
        spinnerRoutes = findViewById(R.id.spRoutes)
        tvCountInvoicesCredit = findViewById(R.id.tvCountInvoicesCredit)
        tvCountInvoicesCounted = findViewById(R.id.tvCountInvoicesCounted)
        tvValorTotal = findViewById(R.id.tvValorTotal)
        buttonScanner = findViewById<Button>(R.id.buttonScanner)


    }


    override fun onResume() {
        tvCufe.text = "Factura:"
        tvCountInvoicesCredit.text = "Creditos escaneados: 0/0"
        tvCountInvoicesCounted.text = "Contados escaneados: 0/0"
        tvValorTotal.text = "Total: 0.0"
        super.onResume()
        getRoutes()
        currentSelectRoute()
        scannerManager.start()

        buttonScanner.setOnClickListener {
            pruebScanner()
        }

    }

    override fun onPause() {
        super.onPause()
        scannerManager.stop()
    }

    override fun onScan(data: String) {

        if (isProcessing) return
        val cufe = parseCufe(data)
        if (cufe == lastCufe) return

        // CORRECCIÓN: Usar el hilo principal para actualizar la vista
        runOnUiThread {
            tvCufe.text = "Factura: ${parceNumberinvoice(data)}"
            validarFactura(cufe)
        }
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

    fun currentSelectRoute() {
        spinnerRoutes.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                // Obtener el valor seleccionado

                val routeSelected = parent?.getItemAtPosition(position).toString()
                currentRoute = routeSelected
                if (routeSelected != "Seleccione una ruta"){
                    getDataInvoicesByRoute(routeSelected)
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {
            }
        }
    }

    fun getDataInvoicesByRoute(route:String){

        var countCreditsTotal:Double = 0.0
        var countTotalCount:Double = 0.0
        var totalCredits:Int = 0
        var totalCount:Int= 0
        var totalCreditsScaned:Int = 0
        var totalCountScaned:Int= 0

        isProcessing = true
        progressBar.visibility = View.VISIBLE

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dataGetInvoicesByRoute = DataInvoiceReceptionRequest(route);
                val responseDataInvoices = RetrofitClient.api.getDataInvoicesReception(dataGetInvoicesByRoute)

                withContext(Dispatchers.Main){
                    progressBar.visibility = View.GONE
                    if (responseDataInvoices.isSuccessful) {
                        val responseBody = responseDataInvoices.body() ?: emptyList()

                        responseBody.forEachIndexed{index,invoice ->
                                if (invoice.Tipo == "Credito"){
                                    totalCredits = totalCredits + 1
                                    if (invoice.Escaneada){
                                        countCreditsTotal = countCreditsTotal + invoice.Valor.toDouble()
                                        totalCreditsScaned = totalCreditsScaned + 1
                                    }

                                }
                                if (invoice.Tipo == "Contado"){
                                    totalCount = totalCount + 1
                                    if (invoice.Escaneada){
                                        countTotalCount = countTotalCount + invoice.Valor.toDouble()
                                        totalCountScaned = totalCreditsScaned + 1
                                    }
                                }
                        }

                        val valorTotal = "%.0f".format(countTotalCount + countCreditsTotal);
                        tvCountInvoicesCredit.text = "Creditos escaneados: ${totalCreditsScaned} / ${totalCredits}"
                        tvCountInvoicesCounted.text = "Contados escaneados: ${totalCountScaned}/ ${totalCount}"
                        tvValorTotal.text = "Total: $${valorTotal}"

                    }
                }
            }catch (e: Exception){

                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    tvEstado.text = "❌ Sin conexión"
                    tvEstado.setTextColor(android.graphics.Color.RED)
                }
            }
            finally {
                isProcessing = false
            }

        }
    }


    fun getRoutes(){
        isProcessing = true
        progressBar.visibility = View.VISIBLE
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.api.getRoutes()
                withContext(Dispatchers.Main){
                    progressBar.visibility = View.GONE
                    if (response.isSuccessful) {
                        val routesResponse = response.body() ?: emptyList()
                        val routes = routesResponse.map { it.label }.toMutableList()
                        routes.add(0,"Seleccione una ruta")
                        val adapterSpinnerRoutes = ArrayAdapter(
                            this@MainActivity, // Contexto (Activity o requireContext() en Fragment)
                            android.R.layout.simple_spinner_item,
                            routes
                        )
                        adapterSpinnerRoutes.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                        spinnerRoutes.adapter = adapterSpinnerRoutes
                    }
                }
            }
            catch (e: Exception){

                withContext(Dispatchers.Main) {
                    progressBar.visibility = View.GONE
                    tvEstado.text = "❌ Sin conexión"
                    tvEstado.setTextColor(android.graphics.Color.RED)
                }
            }
            finally {
                isProcessing = false
            }
        }
    }


    fun validarFactura(cufe: String) {
        isProcessing = true
        if (cufe.isEmpty()) {
            tvEstado.text = "❌ Factura no válida"
            tvEstado.setTextColor(android.graphics.Color.RED)
            return
        }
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
                isProcessing = false
            }
        }
            //getDataInvoicesByRoute(currentRoute)
    }

    //Prueba de simulador boton

    fun pruebScanner(){
        validarFactura("f147224e69ba767ea265e2ef0ba30a6e299ae3a9241461ebc1c6ffcb27c55d9d46cc419ea8c9b5768d0b6865db94aba2")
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

