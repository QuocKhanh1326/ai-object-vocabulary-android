package com.objectvocab.app

import android.app.Application
import android.util.Log
import com.objectvocab.app.utils.YOLOv8ObjectDetector
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Log.d("MyApplication", "App started, loading YOLOv8 model...")

        YOLOv8ObjectDetector.loadLabels(this)
    }
}
