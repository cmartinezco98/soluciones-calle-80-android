package com.example.calle80.API

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query


    interface ApiService {
        @GET("invoices/invoices-reception-cashier-scan/{cufe}")
        suspend fun validarFactura(
            @Path("cufe") cufe: String
        ): retrofit2.Response<ScanResponse>

        @GET("resources/routes")
        suspend fun getRoutes():retrofit2.Response<List<ResourceRoutesResponse>>

        @POST("invoices/invoices-reception-cashier")
        suspend fun getDataInvoicesReception(
            @Body data:DataInvoiceReceptionRequest):retrofit2.Response<List<DataInvoicesReceptionResponse>>
    }



data class ScanRequest(
    val cufe: String
)

data class ScanResponse(
    val status: String,
    val mensaje: String
)

data class ResourceRoutesResponse(
    val label: String,
    val value: String
)

data class DataInvoiceReceptionRequest(
    val route:String
)

data class DataInvoicesReceptionResponse(
    val Escaneada:Boolean,
    val Valor: String,
    val Tipo: String,
)