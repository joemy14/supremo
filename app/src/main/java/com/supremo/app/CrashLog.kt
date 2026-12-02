package com.supremo.app

import android.content.Context
import android.util.Log
import java.io.File

object CrashLog {
    fun file(context: Context) = File(context.filesDir, "crash.txt")

    fun install(context: Context) {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                file(context).writeText(Log.getStackTraceString(error))
            } catch (_: Exception) { }
            previous?.uncaughtException(thread, error)
        }
    }
}
