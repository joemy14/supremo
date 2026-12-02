package com.supremo.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.supremo.app.ui.SupremoScreen
import com.supremo.app.ui.theme.SupremoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashLog.install(this)

        val crashFile = CrashLog.file(this)
        if (crashFile.exists()) {
            val report = crashFile.readText()
            crashFile.delete()
            setContent {
                SupremoTheme {
                    Column(
                        modifier = Modifier
                            .padding(12.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text("The app crashed last time. Send this text to the developer:\n\n$report")
                    }
                }
            }
            return
        }

        setContent {
            SupremoTheme {
                SupremoScreen()
            }
        }
    }
}
