package com.example.agendados

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.delay
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val pedirPermisoNotificaciones =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { aceptado ->
            if (!aceptado) {
                Toast.makeText(
                    this,
                    "No se podrán mostrar notificaciones si no aceptas el permiso",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pedirPermisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            MaterialTheme {
                PantallaRecordatorios()
            }
        }
    }
}

data class Recordatorio(
    val titulo: String,
    val descripcion: String,
    val tiempoEnMillis: Long,
    val imagenUri: String? = null
)

@Composable
fun PantallaRecordatorios() {
    val context = LocalContext.current

    var titulo by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }
    var fechaTexto by remember { mutableStateOf("Seleccionar fecha") }
    var horaTexto by remember { mutableStateOf("Seleccionar hora") }
    var imagenUri by remember { mutableStateOf<Uri?>(null) }

    val calendario = remember { Calendar.getInstance() }
    val recordatorios = remember { mutableStateListOf<Recordatorio>() }

    var tiempoActual by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val selectorImagen = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        imagenUri = uri
    }

    LaunchedEffect(Unit) {
        while (true) {
            tiempoActual = System.currentTimeMillis()
            delay(1000)
        }
    }

    val recordatoriosPendientes = recordatorios.filter {
        it.tiempoEnMillis > tiempoActual
    }

    val recordatoriosPasados = recordatorios.filter {
        it.tiempoEnMillis <= tiempoActual
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        CardFormularioRecordatorio(
            titulo = titulo,
            descripcion = descripcion,
            fechaTexto = fechaTexto,
            horaTexto = horaTexto,
            imagenUri = imagenUri,
            onTituloChange = { titulo = it },
            onDescripcionChange = { descripcion = it },
            onSeleccionarImagen = {
                selectorImagen.launch("image/*")
            },
            onQuitarImagen = {
                imagenUri = null
            },
            onSeleccionarFecha = {
                val fechaActual = Calendar.getInstance()

                DatePickerDialog(
                    context,
                    { _, year, month, day ->
                        calendario.set(Calendar.YEAR, year)
                        calendario.set(Calendar.MONTH, month)
                        calendario.set(Calendar.DAY_OF_MONTH, day)

                        fechaTexto = "$day/${month + 1}/$year"
                    },
                    fechaActual.get(Calendar.YEAR),
                    fechaActual.get(Calendar.MONTH),
                    fechaActual.get(Calendar.DAY_OF_MONTH)
                ).show()
            },
            onSeleccionarHora = {
                val horaActual = Calendar.getInstance()

                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        calendario.set(Calendar.HOUR_OF_DAY, hour)
                        calendario.set(Calendar.MINUTE, minute)
                        calendario.set(Calendar.SECOND, 0)
                        calendario.set(Calendar.MILLISECOND, 0)

                        horaTexto = String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
                    },
                    horaActual.get(Calendar.HOUR_OF_DAY),
                    horaActual.get(Calendar.MINUTE),
                    true
                ).show()
            },
            onGuardar = {
                val tiempoRecordatorio = calendario.timeInMillis

                if (titulo.isBlank()) {
                    Toast.makeText(context, "Escribe el nombre del evento", Toast.LENGTH_SHORT).show()
                    return@CardFormularioRecordatorio
                }

                if (descripcion.isBlank()) {
                    Toast.makeText(context, "Escribe una descripción", Toast.LENGTH_SHORT).show()
                    return@CardFormularioRecordatorio
                }

                if (fechaTexto == "Seleccionar fecha") {
                    Toast.makeText(context, "Selecciona una fecha", Toast.LENGTH_SHORT).show()
                    return@CardFormularioRecordatorio
                }

                if (horaTexto == "Seleccionar hora") {
                    Toast.makeText(context, "Selecciona una hora", Toast.LENGTH_SHORT).show()
                    return@CardFormularioRecordatorio
                }

                if (tiempoRecordatorio <= System.currentTimeMillis()) {
                    Toast.makeText(context, "Selecciona una fecha y hora futura", Toast.LENGTH_SHORT).show()
                    return@CardFormularioRecordatorio
                }

                val nuevoRecordatorio = Recordatorio(
                    titulo = titulo,
                    descripcion = descripcion,
                    tiempoEnMillis = tiempoRecordatorio,
                    imagenUri = imagenUri?.toString()
                )

                recordatorios.add(nuevoRecordatorio)

                programarRecordatorio(
                    context = context,
                    titulo = titulo,
                    descripcion = descripcion,
                    tiempoEnMillis = tiempoRecordatorio
                )

                titulo = ""
                descripcion = ""
                fechaTexto = "Seleccionar fecha"
                horaTexto = "Seleccionar hora"
                imagenUri = null

                Toast.makeText(context, "Recordatorio guardado", Toast.LENGTH_SHORT).show()
            }
        )

        SeccionCarruselRecordatorios(
            titulo = "Recordatorios pendientes",
            recordatorios = recordatoriosPendientes,
            mensajeVacio = "No tienes recordatorios pendientes"
        )

        SeccionCarruselRecordatorios(
            titulo = "Recordatorios pasados",
            recordatorios = recordatoriosPasados,
            mensajeVacio = "Todavía no hay recordatorios pasados"
        )
    }
}

@Composable
fun CardFormularioRecordatorio(
    titulo: String,
    descripcion: String,
    fechaTexto: String,
    horaTexto: String,
    imagenUri: Uri?,
    onTituloChange: (String) -> Unit,
    onDescripcionChange: (String) -> Unit,
    onSeleccionarFecha: () -> Unit,
    onSeleccionarHora: () -> Unit,
    onSeleccionarImagen: () -> Unit,
    onQuitarImagen: () -> Unit,
    onGuardar: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Crear recordatorio",
                style = MaterialTheme.typography.headlineSmall
            )

            OutlinedTextField(
                value = titulo,
                onValueChange = onTituloChange,
                label = { Text("Nombre del evento") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = descripcion,
                onValueChange = onDescripcionChange,
                label = { Text("Descripción breve") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )

            Button(
                onClick = onSeleccionarImagen,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Agregar imagen opcional")
            }

            if (imagenUri != null) {
                ImagenDesdeUri(
                    uriTexto = imagenUri.toString(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 160.dp),
                    contentScale = ContentScale.Crop
                )

                Text(
                    text = "Imagen seleccionada",
                    style = MaterialTheme.typography.bodyMedium
                )

                Button(
                    onClick = onQuitarImagen,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Quitar imagen")
                }
            }

            Button(
                onClick = onSeleccionarFecha,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(fechaTexto)
            }

            Button(
                onClick = onSeleccionarHora,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(horaTexto)
            }

            Button(
                onClick = onGuardar,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Guardar recordatorio")
            }
        }
    }
}

@Composable
fun SeccionCarruselRecordatorios(
    titulo: String,
    recordatorios: List<Recordatorio>,
    mensajeVacio: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleLarge
            )

            if (recordatorios.isEmpty()) {
                Text(
                    text = mensajeVacio,
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp),
                    modifier = Modifier.heightIn(min = 260.dp)
                ) {
                    items(recordatorios) { recordatorio ->
                        CardRecordatorio(recordatorio)
                    }
                }
            }
        }
    }
}

@Composable
fun CardRecordatorio(recordatorio: Recordatorio) {
    var mostrarImagenGrande by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .size(width = 240.dp, height = 245.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (recordatorio.imagenUri != null) {
                ImagenDesdeUri(
                    uriTexto = recordatorio.imagenUri,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 95.dp, max = 105.dp)
                        .clickable {
                            mostrarImagenGrande = true
                        },
                    contentScale = ContentScale.Crop
                )
            }

            Text(
                text = recordatorio.titulo,
                style = MaterialTheme.typography.titleMedium
            )

            Text(
                text = recordatorio.descripcion,
                style = MaterialTheme.typography.bodyMedium
            )

            Text(
                text = formatoFecha(recordatorio.tiempoEnMillis),
                style = MaterialTheme.typography.bodySmall
            )
        }
    }

    if (mostrarImagenGrande && recordatorio.imagenUri != null) {
        Dialog(
            onDismissRequest = {
                mostrarImagenGrande = false
            }
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ImagenDesdeUri(
                        uriTexto = recordatorio.imagenUri,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 350.dp, max = 520.dp),
                        contentScale = ContentScale.Fit
                    )

                    Button(
                        onClick = {
                            mostrarImagenGrande = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cerrar imagen")
                    }
                }
            }
        }
    }
}

@Composable
fun ImagenDesdeUri(
    uriTexto: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val uri = Uri.parse(uriTexto)

    val bitmap = remember(uriTexto) {
        try {
            val inputStream: InputStream? = context.contentResolver.openInputStream(uri)
            BitmapFactory.decodeStream(inputStream)
        } catch (e: Exception) {
            null
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Imagen del recordatorio",
            modifier = modifier,
            contentScale = contentScale
        )
    }
}

fun formatoFecha(tiempoEnMillis: Long): String {
    val formato = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    return formato.format(Date(tiempoEnMillis))
}

fun programarRecordatorio(
    context: Context,
    titulo: String,
    descripcion: String,
    tiempoEnMillis: Long
) {
    val intent = Intent(context, ReminderForegroundService::class.java).apply {
        putExtra("titulo", titulo)
        putExtra("descripcion", descripcion)
        putExtra("tiempo", tiempoEnMillis)
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
    } else {
        context.startService(intent)
    }

    Toast.makeText(
        context,
        "Recordatorio programado correctamente",
        Toast.LENGTH_LONG
    ).show()
}