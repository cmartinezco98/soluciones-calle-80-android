package com.example.calle80.scanner


import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.core.content.ContextCompat

interface ScannerCallback {
    fun onScan(data: String)
}