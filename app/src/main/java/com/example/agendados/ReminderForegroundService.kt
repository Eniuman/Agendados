package com.example.agendados

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class ReminderForegroundService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var tareaRecordatorio: Runnable? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val titulo = intent?.getStringExtra("titulo") ?: "Recordatorio"
        val descripcion = intent?.getStringExtra("descripcion") ?: "Tienes algo pendiente"
        val tiempoEnMillis = intent?.getLongExtra("tiempo", 0L) ?: 0L

        crearCanalServicio()
        crearCanalRecordatorio()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                1,
                crearNotificacionServicio(),
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(1, crearNotificacionServicio())
        }

        val tiempoRestante = tiempoEnMillis - System.currentTimeMillis()

        Log.d("AGENDADOS_DEBUG", "Servicio iniciado")
        Log.d("AGENDADOS_DEBUG", "Tiempo recibido: $tiempoEnMillis")
        Log.d("AGENDADOS_DEBUG", "Tiempo actual: ${System.currentTimeMillis()}")
        Log.d("AGENDADOS_DEBUG", "Diferencia: $tiempoRestante")

        if (tiempoRestante <= 0) {
            mostrarNotificacionRecordatorio(titulo, descripcion)
        } else {
            tareaRecordatorio?.let {
                handler.removeCallbacks(it)
            }

            tareaRecordatorio = Runnable {
                mostrarNotificacionRecordatorio(titulo, descripcion)
            }

            handler.postDelayed(tareaRecordatorio!!, tiempoRestante)

            Log.d("AGENDADOS_DEBUG", "Recordatorio programado con Handler")
        }

        return START_NOT_STICKY
    }

    private fun mostrarNotificacionRecordatorio(titulo: String, descripcion: String) {
        Log.d("AGENDADOS_DEBUG", "Mostrando notificación desde ForegroundService")

        val notification = NotificationCompat.Builder(this, "recordatorios_urgentes_channel")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(titulo)
            .setContentText(descripcion)
            .setStyle(NotificationCompat.BigTextStyle().bigText(descripcion))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVibrate(longArrayOf(0, 500, 300, 500, 300, 700))
            .setAutoCancel(true)
            .build()

        if (
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            NotificationManagerCompat.from(this).notify(
                System.currentTimeMillis().toInt(),
                notification
            )

            Log.d("AGENDADOS_DEBUG", "Notificación enviada correctamente")
        } else {
            Log.d("AGENDADOS_DEBUG", "No hay permiso POST_NOTIFICATIONS")
        }

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun crearNotificacionServicio(): Notification {
        return NotificationCompat.Builder(this, "servicio_recordatorio_channel")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Agendados activo")
            .setContentText("Esperando el próximo recordatorio")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
    }

    private fun crearCanalServicio() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                "servicio_recordatorio_channel",
                "Servicio de recordatorios",
                NotificationManager.IMPORTANCE_LOW
            )

            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(canal)
        }
    }

    private fun crearCanalRecordatorio() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                "recordatorios_urgentes_channel",
                "Recordatorios importantes",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notificaciones importantes de recordatorios"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 300, 500, 300, 700)
                enableLights(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }

            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(canal)
        }
    }

    override fun onDestroy() {
        tareaRecordatorio?.let {
            handler.removeCallbacks(it)
        }

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}