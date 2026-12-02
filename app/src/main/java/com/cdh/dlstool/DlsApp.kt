package com.cdh.dlstool

import android.app.Application
import android.util.Log
import org.opencv.android.OpenCVLoader

class DlsApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val loaded = OpenCVLoader.initLocal()
        Log.i(TAG, "OpenCV initLocal=$loaded")
    }

    private companion object {
        const val TAG = "DlsApp"
    }
}
