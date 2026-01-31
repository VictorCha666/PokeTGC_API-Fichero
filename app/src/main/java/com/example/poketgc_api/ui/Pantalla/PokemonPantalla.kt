package com.example.poketgc_api.ui.Pantalla

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.poketgc_api.Data.model.PokeCard
import com.example.poketgc_api.worker.DownloadWorker

@Composable
fun PokemonPantalla(
    pokeCard: PokeCard,
    isAdded: Boolean = false,
    onToggleList: (PokeCard) -> Unit
) {
    val context = LocalContext.current
    var showMenu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .padding(8.dp)
            .fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            val imageRequest = ImageRequest.Builder(context = LocalContext.current)
                .data("${pokeCard.imagen}/high.png")
                .crossfade(true)
                .build()

            SubcomposeAsyncImage(
                model = imageRequest,
                contentDescription = pokeCard.nombre,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2.5f / 3.5f),
                loading = {
                    LoadingAnimation()
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = pokeCard.nombre ?: "Nombre desconocido",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium
                )

                IconButton(onClick = { onToggleList(pokeCard) }) {
                    Icon(
                        imageVector = if (isAdded) Icons.Default.Delete else Icons.Default.Add,
                        contentDescription = if (isAdded) "Quitar" else "Añadir",
                        tint = if (isAdded) Color.Red else Color(0xFF4CAF50)
                    )
                }

                Box(modifier = Modifier.wrapContentSize(Alignment.TopStart)) {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Más opciones"
                        )
                    }
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Descargar imagen") },
                            onClick = {
                                showMenu = false
                                val downloadWorkRequest = OneTimeWorkRequestBuilder<DownloadWorker>()
                                    .setInputData(workDataOf(
                                        "IMAGE_URL" to "${pokeCard.imagen}/high.png",
                                        "FILE_NAME" to (pokeCard.nombre ?: "pokemon_card")
                                    ))
                                    .build()
                                WorkManager.getInstance(context).enqueue(downloadWorkRequest)
                            }
                        )
                    }
                }
            }
        }
    }
}

//Animación de carga
@Composable
fun LoadingAnimation() {
    val transition = rememberInfiniteTransition()
    val alpha by transition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.LightGray.copy(alpha = alpha))
    )
}
