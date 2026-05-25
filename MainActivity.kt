package com.example.recordatoriodehidrataciongasparianoalvarezismael

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    PantallaAgua()
                }
            }
        }
    }
}

@Composable
fun PantallaAgua() {
    val miContexto = LocalContext.current

    var yaTengoPermiso by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(miContexto, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val solicitarPermiso = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { meDieronPermiso ->
        yaTengoPermiso = meDieronPermiso
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Recordatorio de Agua",
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(30.dp))

        Button(onClick = {
            if (!yaTengoPermiso && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                solicitarPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                val alertaRapida = OneTimeWorkRequestBuilder<MiTareaDeAgua>()
                    .setInitialDelay(5, TimeUnit.SECONDS)
                    .build()

                val alertaLarga = PeriodicWorkRequestBuilder<MiTareaDeAgua>(15, TimeUnit.MINUTES).build()

                WorkManager.getInstance(miContexto).enqueue(alertaRapida)
                WorkManager.getInstance(miContexto).enqueueUniquePeriodicWork(
                    "recordatorio_agua",
                    ExistingPeriodicWorkPolicy.UPDATE,
                    alertaLarga
                )

                Toast.makeText(miContexto, "Activado. Cierra la app y espera 5 seg", Toast.LENGTH_LONG).show()
            }
        }) {
            Text("Activar recordatorio")
        }
    }
}

class MiTareaDeAgua(elContexto: Context, params: WorkerParameters) : Worker(elContexto, params) {
    override fun doWork(): Result {
        val canalNotis = "canal_hidratacion"
        val gestorNotis = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val miCanal = NotificationChannel(canalNotis, "Recordatorios de Agua", NotificationManager.IMPORTANCE_HIGH)
            gestorNotis.createNotificationChannel(miCanal)
        }

        val miNotificacion = NotificationCompat.Builder(applicationContext, canalNotis)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Atencion")
            .setContentText("Es hora de beber agua")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        gestorNotis.notify(1, miNotificacion)

        return Result.success()
    }
}