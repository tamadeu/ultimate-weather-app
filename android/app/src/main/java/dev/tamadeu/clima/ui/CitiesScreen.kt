package dev.tamadeu.clima.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.tamadeu.clima.data.Place

private val ListBg = Color(0xFF06080D)
private val Muted = Color.White.copy(alpha = 0.6f)

@Composable
fun CitiesScreen(
    vm: WeatherVm,
    onPick: (Int) -> Unit,
    onLocate: () -> Unit,
    onClose: () -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Column(
            Modifier
                .fillMaxSize()
                .background(ListBg)
                .statusBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp)
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Tempo", fontSize = 34.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                TextButton(onClick = onClose) { Text("Fechar", color = Color.White, fontSize = 16.sp) }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = vm.query,
                onValueChange = vm::setQuery,
                placeholder = { Text("Buscar cidade") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))

            if (vm.query.isNotBlank()) {
                LazyColumn(Modifier.weight(1f)) {
                    items(vm.results) { p ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onPick(vm.add(p)) }
                                .padding(vertical = 12.dp)
                        ) {
                            Text(p.name, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                            if (p.region.isNotEmpty()) Text(p.region, fontSize = 14.sp, color = Muted)
                        }
                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                    }
                    item {
                        val msg = when {
                            vm.searching -> "Buscando…"
                            vm.query.trim().length < 2 -> "Digite pelo menos 2 letras."
                            vm.results.isEmpty() -> "Nenhuma cidade encontrada."
                            else -> null
                        }
                        if (msg != null) Text(msg, color = Muted, modifier = Modifier.padding(vertical = 16.dp))
                    }
                }
            } else {
                LazyColumn(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    if (vm.places.none { it.isCurrent }) {
                        item {
                            OutlinedButton(onClick = onLocate, modifier = Modifier.fillMaxWidth()) {
                                Text("Usar minha localização", color = Color.White)
                            }
                        }
                    }
                    itemsIndexed(vm.places, key = { _, p -> p.id }) { i, p ->
                        PlaceCard(p, vm.states[p.id], onClick = { onPick(i) }, onRemove = { vm.remove(p) })
                    }
                    if (vm.places.isNotEmpty()) {
                        item {
                            Text(
                                "Toque e segure um local para remover. Dados por Open-Meteo.com",
                                fontSize = 12.sp, color = Muted,
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlaceCard(p: Place, load: Load?, onClick: () -> Unit, onRemove: () -> Unit) {
    val f = (load as? Load.Ok)?.f
    val day = (f?.current?.isDay ?: 1) == 1
    val (top, bottom) = sky(kindOf(f?.current?.code ?: 2), day)
    var menu by remember { mutableStateOf(false) }

    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Brush.verticalGradient(listOf(top, bottom)))
                .combinedClickable(onClick = onClick, onLongClick = { menu = true })
                .padding(16.dp),
        ) {
            Column(Modifier.weight(1f)) {
                Text(p.name, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (p.isCurrent) "Minha localização" else p.region,
                    fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(22.dp))
                Text(f?.let { describe(it.current.code, day) } ?: "Carregando…", fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(deg(f?.current?.temp), fontSize = 48.sp, fontWeight = FontWeight.Light, lineHeight = 52.sp)
                Spacer(Modifier.height(10.dp))
                Text(
                    "Máx.: ${deg(f?.daily?.max?.getOrNull(0))}  Mín.: ${deg(f?.daily?.min?.getOrNull(0))}",
                    fontSize = 14.sp, fontWeight = FontWeight.Medium,
                )
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(text = { Text("Remover") }, onClick = { menu = false; onRemove() })
        }
    }
}
