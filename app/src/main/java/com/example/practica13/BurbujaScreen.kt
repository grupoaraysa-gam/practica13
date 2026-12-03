package com.example.practica13

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.math.sqrt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BurbujaScreen(sensorManager: SensorManager) {
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var ejeZ by remember { mutableFloatStateOf(0f) }
    var sacudidas by remember { mutableIntStateOf(0) }
    var sacudiendo by remember { mutableStateOf(false) }

    val sensibilidad = 50f
    val radioMaximo = 250f
    val umbralShake = 5f   // cambio brusco en m/s² entre dos lecturas

    DisposableEffect(Unit) {
        var ultimoShake = 0L
        var ultimaX = 0f
        var ultimaY = 0f
        var ultimaZ = 0f
        var primeraLectura = true

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event?.let {
                    val x = it.values[0]
                    val y = it.values[1]
                    val z = it.values[2]

                    val rawX = -x * sensibilidad
                    val rawY = y * sensibilidad
                    ejeZ = z

                    val distancia = sqrt((rawX * rawX) + (rawY * rawY))
                    if (distancia > radioMaximo) {
                        val proporcion = radioMaximo / distancia
                        offsetX = rawX * proporcion
                        offsetY = rawY * proporcion
                    } else {
                        offsetX = rawX
                        offsetY = rawY
                    }

                    // Detección de sacudida: magnitud del vector de cambio de aceleración
                    if (!primeraLectura) {
                        val dx = x - ultimaX
                        val dy = y - ultimaY
                        val dz = z - ultimaZ
                        val cambio = sqrt(dx * dx + dy * dy + dz * dz)
                        val ahora = System.currentTimeMillis()
                        if (cambio > umbralShake && ahora - ultimoShake > 800) {
                            ultimoShake = ahora
                            sacudidas++
                            sacudiendo = true
                        }
                    }
                    ultimaX = x
                    ultimaY = y
                    ultimaZ = z
                    primeraLectura = false
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        val acelerometro = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        sensorManager.registerListener(listener, acelerometro, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sensorManager.unregisterListener(listener) }
    }

    LaunchedEffect(sacudidas) {
        if (sacudiendo) {
            delay(1000)
            sacudiendo = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nivel de Burbuja") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(if (sacudiendo) Color(0xFFE53935) else Color.DarkGray),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(250.dp)
                    .border(4.dp, Color.White, CircleShape)
                    .background(Color.Black, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.size(50.dp).border(2.dp, Color.Red, CircleShape))
                Box(
                    modifier = Modifier
                        .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                        .size(40.dp)
                        .background(Color(0xFF00FF00), CircleShape)
                )
            }
            if (sacudiendo) {
                Text(
                    "¡SACUDIDA!", color = Color.White, fontSize = 36.sp,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 32.dp)
                )
            }
            Column(
                modifier = Modifier.align(Alignment.BottomCenter).padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Eje X: ${"%.2f".format(offsetX / sensibilidad)}", color = Color.White, fontSize = 20.sp)
                Text("Eje Y: ${"%.2f".format(offsetY / sensibilidad)}", color = Color.White, fontSize = 20.sp)
                Text("Eje Z: ${"%.2f".format(ejeZ)}", color = Color.White, fontSize = 20.sp)
                Text("Sacudidas: $sacudidas", color = Color.White, fontSize = 20.sp)
            }
        }
    }
}