package com.example.calle80.API

import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query


    interface ApiService {
        @GET("invoices/invoices-reception-management-scan/{cufe}")
        suspend fun validarFactura(
            @Path("cufe") cufe: String
        ): retrofit2.Response<ScanResponse>

    }



data class ScanRequest(
    val cufe: String
)

data class ScanResponse(
    val status: String,
    val mensaje: String
)