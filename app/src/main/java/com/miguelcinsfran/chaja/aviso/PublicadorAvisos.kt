package com.miguelcinsfran.chaja.aviso

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.miguelcinsfran.chaja.MainActivity
import com.miguelcinsfran.chaja.R
import com.miguelcinsfran.chaja.registro.Aviso
import com.miguelcinsfran.chaja.registro.EstadoAviso
import com.miguelcinsfran.chaja.registro.RepositorioAvisos
import java.time.Instant

class PublicadorAvisos(
    private val contexto: Context,
    private val repositorio: RepositorioAvisos
) : Notificador {

    override suspend fun publicar(avisos: List<Aviso>, ahora: Instant): Int {
        val nuevos = avisos.filter { it.estado == EstadoAviso.NUEVO }
        if (nuevos.isEmpty()) return 0

        val gestor = NotificationManagerCompat.from(contexto)
        if (!gestor.areNotificationsEnabled()) return 0
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                contexto,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return 0
        }

        crearCanal(gestor)

        val plantillas = PlantillasNotificacion(
            titulo = contexto.getString(R.string.notificacion_titulo),
            cuerpo = contexto.getString(R.string.notificacion_cuerpo),
            etiquetaNuevo = contexto.getString(R.string.notificacion_estado_nuevo)
        )

        val clavesPublicadas = mutableListOf<String>()
        for (aviso in nuevos) {
            val contenido = CompositorNotificacion.construir(aviso, plantillas)
            val intent = Intent(contexto, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                contexto,
                aviso.clave.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notificacion = NotificationCompat.Builder(contexto, ID_CANAL)
                .setSmallIcon(R.drawable.ic_notificacion)
                .setContentTitle(contenido.titulo)
                .setContentText(contenido.cuerpo)
                .setStyle(NotificationCompat.BigTextStyle().bigText(contenido.cuerpo))
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
            gestor.notify(aviso.clave.hashCode(), notificacion)
            clavesPublicadas.add(aviso.clave)
        }

        if (clavesPublicadas.isEmpty()) return 0
        return repositorio.marcarNotificadas(clavesPublicadas, ahora)
    }

    private fun crearCanal(gestor: NotificationManagerCompat) {
        if (gestor.getNotificationChannel(ID_CANAL) != null) return
        val canal = NotificationChannel(
            ID_CANAL,
            contexto.getString(R.string.canal_avisos_nombre),
            NotificationManager.IMPORTANCE_HIGH
        )
        canal.description = contexto.getString(R.string.canal_avisos_descripcion)
        gestor.createNotificationChannel(canal)
    }

    private companion object {
        const val ID_CANAL = "avisos_meteorologicos"
    }
}
