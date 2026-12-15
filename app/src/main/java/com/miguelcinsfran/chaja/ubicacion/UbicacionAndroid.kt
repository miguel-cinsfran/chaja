package com.miguelcinsfran.chaja.ubicacion

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

class UbicacionAndroid(private val contexto: Context) {

    // Devuelve latitud y longitud, o null si no hay permiso, no hay lectura
    // o la lectura falla. Nunca lanza por esas causas.
    suspend fun leer(): Pair<Double, Double>? = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(
                contexto,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return@withContext null
        }
        val manejador = contexto.getSystemService(LocationManager::class.java)
            ?: return@withContext null
        val reciente = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .firstNotNullOfOrNull { proveedor ->
                try {
                    manejador.getLastKnownLocation(proveedor)?.takeIf { esReciente(it) }
                } catch (e: SecurityException) {
                    null
                } catch (e: IllegalArgumentException) {
                    null
                }
            }
        if (reciente != null) {
            return@withContext reciente.latitude to reciente.longitude
        }
        withTimeoutOrNull(TIEMPO_MAXIMO_MS) {
            suspendCancellableCoroutine { continuacion ->
                val oyente = object : LocationListener {
                    override fun onLocationChanged(ubicacion: Location) {
                        if (continuacion.isActive) {
                            continuacion.resume(ubicacion.latitude to ubicacion.longitude)
                        }
                    }

                    override fun onProviderDisabled(proveedor: String) {
                        if (continuacion.isActive) {
                            continuacion.resume(null)
                        }
                    }

                    override fun onProviderEnabled(proveedor: String) {
                    }
                }
                continuacion.invokeOnCancellation {
                    try {
                        manejador.removeUpdates(oyente)
                    } catch (e: Exception) {
                    }
                }
                try {
                    manejador.requestSingleUpdate(
                        LocationManager.NETWORK_PROVIDER,
                        oyente,
                        Looper.getMainLooper()
                    )
                } catch (e: SecurityException) {
                    if (continuacion.isActive) {
                        continuacion.resume(null)
                    }
                } catch (e: IllegalArgumentException) {
                    if (continuacion.isActive) {
                        continuacion.resume(null)
                    }
                }
            }
        }
    }

    private fun esReciente(ubicacion: Location): Boolean {
        val edadMs = (SystemClock.elapsedRealtimeNanos() - ubicacion.elapsedRealtimeNanos) / 1_000_000
        return edadMs in 0..EDAD_MAXIMA_RECIENTE_MS
    }

    private companion object {
        const val TIEMPO_MAXIMO_MS = 15_000L
        const val EDAD_MAXIMA_RECIENTE_MS = 5 * 60 * 1_000L
    }
}
