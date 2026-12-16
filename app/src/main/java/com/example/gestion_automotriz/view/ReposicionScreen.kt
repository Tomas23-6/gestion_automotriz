package com.example.gestion_automotriz.view

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.gestion_automotriz.model.ProductEntity
import com.example.gestion_automotriz.model.ProviderEntity
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReposicionScreen(
    lowStockProducts: List<ProductEntity>,
    allProducts: List<ProductEntity>,
    providers: List<ProviderEntity>,
    onSeedMockData: () -> Unit,
) {
    val context = LocalContext.current
    var selectedProviderId by remember { mutableStateOf("TODOS") }
    var showOnlyLowStock by remember { mutableStateOf(value = true) }

    val customQuantities = remember { mutableStateMapOf<String, Int>() }

    val activeProductList = if (showOnlyLowStock) lowStockProducts else allProducts

    val providerMap = remember(providers) { providers.associateBy { it.providerId } }

    val filterOptions = remember(providers) {
        listOf("TODOS") + providers.map { it.providerId }.distinct()
    }

    val filteredProducts = remember(activeProductList, selectedProviderId) {
        if (selectedProviderId == "TODOS") activeProductList
        else activeProductList.filter { it.providerId == selectedProviderId }
    }

    val groupedProducts = remember(filteredProducts) { filteredProducts.groupBy { it.providerId } }

    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale("es", "CL")) }

    // Resumen general
    val totalItems = filteredProducts.size
    val totalUnits = filteredProducts.sumOf { p ->
        customQuantities[p.code] ?: (p.targetStock - p.currentStock).coerceAtLeast(1)
    }
    val totalPrice = filteredProducts.sumOf { p ->
        val qty = customQuantities[p.code] ?: (p.targetStock - p.currentStock).coerceAtLeast(1)
        qty * p.purchasePrice
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Módulo de Reposición", style = MaterialTheme.typography.headlineSmall)

            if (lowStockProducts.isEmpty() && allProducts.isEmpty()) {
                Button(onClick = onSeedMockData) {
                    Text("Cargar Insumos")
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Selector de Modo (Bajo Stock vs Catálogo Completo)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = showOnlyLowStock,
                onClick = { showOnlyLowStock = true },
                label = { Text("⚠️ Bajo Stock (${lowStockProducts.size})") }
            )
            FilterChip(
                selected = !showOnlyLowStock,
                onClick = { showOnlyLowStock = false },
                label = { Text("📦 Catálogo Completo (${allProducts.size})") }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Tarjeta de Resumen General
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Insumos", style = MaterialTheme.typography.labelMedium)
                    Text(totalItems.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Unidades Meta", style = MaterialTheme.typography.labelMedium)
                    Text(totalUnits.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Costo Estimado", style = MaterialTheme.typography.labelMedium)
                    Text(currencyFormat.format(totalPrice), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Filtro por Proveedor
        if (filterOptions.size > 1) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filterOptions) { opt ->
                    val providerName = if (opt == "TODOS") "Todos" else (providerMap[opt]?.name ?: opt)
                    FilterChip(
                        selected = selectedProviderId == opt,
                        onClick = { selectedProviderId = opt },
                        label = { Text(providerName) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        if (groupedProducts.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (activeProductList.isEmpty()) "No hay insumos registrados para reposición."
                               else "No hay insumos para el proveedor seleccionado.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = onSeedMockData) {
                        Text("Cargar / Restablecer Insumos de Ejemplo")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                groupedProducts.forEach { (provId, products) ->
                    val provider = providerMap[provId]
                    item {
                        ProviderOrderCard(
                            provider = provider,
                            provId = provId,
                            products = products,
                            customQuantities = customQuantities,
                            currencyFormat = currencyFormat,
                            onSendEmail = { provName, email, prodsWithQty ->
                                openSupplierEmailDraft(
                                    context = context,
                                    productsWithQty = prodsWithQty,
                                    email = email,
                                    providerName = provName,
                                    currencyFormat = currencyFormat
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderOrderCard(
    provider: ProviderEntity?,
    provId: String,
    products: List<ProductEntity>,
    customQuantities: MutableMap<String, Int>,
    currencyFormat: NumberFormat,
    onSendEmail: (String, String, List<Pair<ProductEntity, Int>>) -> Unit,
) {
    val provName = provider?.name ?: "Proveedor $provId"
    val email = provider?.email ?: "contacto@proveedor.cl"
    val phone = provider?.phone ?: "Sin teléfono registrado"
    val contact = provider?.contactName ?: "Ejecutivo de Ventas"

    val productsWithQty = products.map { p ->
        val qty = customQuantities[p.code] ?: (p.targetStock - p.currentStock).coerceAtLeast(1)
        p to qty
    }

    val providerTotal = productsWithQty.sumOf { (p, qty) -> qty * p.purchasePrice }

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Encabezado con datos completos del proveedor
            Text(text = provName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = "ID: $provId | Contacto: $contact", style = MaterialTheme.typography.bodySmall)
            }
            Text(text = "✉️ $email | 📞 $phone", style = MaterialTheme.typography.bodySmall)

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

            // Lista de productos con controles interactivos de cantidad
            productsWithQty.forEach { (p, currentQty) ->
                val isLow = p.currentStock <= p.minStock
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isLow) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
                                         else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = p.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            if (isLow) {
                                Surface(
                                    color = MaterialTheme.colorScheme.error,
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "STOCK CRÍTICO",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Código: ${p.code} | Categoría: ${p.category} | Ubicación: Zona ${p.locationZone} (${p.locationShelf})",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Stock Actual: ${p.currentStock} unid. | Mínimo: ${p.minStock} | Objetivo: ${p.targetStock}",
                            style = MaterialTheme.typography.bodySmall
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Fila con controles de cantidad y calculo de subtotal
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Pedir: ", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                OutlinedIconButton(
                                    onClick = {
                                        if (currentQty > 1) {
                                            customQuantities[p.code] = currentQty - 1
                                        }
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Text("-", fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = " $currentQty ",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                                OutlinedIconButton(
                                    onClick = {
                                        customQuantities[p.code] = currentQty + 1
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Text("+", fontWeight = FontWeight.Bold)
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Unitario: ${currencyFormat.format(p.purchasePrice)}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = "Subtotal: ${currencyFormat.format(currentQty * p.purchasePrice)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Pie de tarjeta con Subtotal del Proveedor y Botón de Envió
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Total Proveedor:", style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = currencyFormat.format(providerTotal),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Button(
                    onClick = { onSendEmail(provName, email, productsWithQty) }
                ) {
                    Text("✉️ Generar Borrador")
                }
            }
        }
    }
}

private fun openSupplierEmailDraft(
    context: Context,
    productsWithQty: List<Pair<ProductEntity, Int>>,
    email: String,
    providerName: String,
    currencyFormat: NumberFormat
) {
    val totalEstimado = productsWithQty.sumOf { (p, qty) -> qty * p.purchasePrice }

    val body = StringBuilder().apply {
        append("Estimados de $providerName,\n\n")
        append("Junto con saludar, desde el Taller Automotriz solicitamos cotización / reposición para los siguientes insumos:\n\n")
        productsWithQty.forEach { (p, qty) ->
            val subtotal = currencyFormat.format(qty * p.purchasePrice)
            append("• ${p.name} (Código: ${p.code})\n")
            append("  - Cantidad Solicitada: $qty unidades\n")
            append("  - Ubicación Destino: Zona ${p.locationZone} (${p.locationShelf})\n")
            append("  - Precio Unit. Estimado: ${currencyFormat.format(p.purchasePrice)} | Subtotal: $subtotal\n\n")
        }
        append("TOTAL ESTIMADO DEL PEDIDO: ${currencyFormat.format(totalEstimado)}\n\n")
        append("Quedamos atentos a su confirmación de despacho y facturación.\n\n")
        append("Atentamente,\nDepartamento de Gestión de Inventario & Repuestos\nTaller Mecánico Automotriz\n")
    }.toString()

    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:$email")
        putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
        putExtra(Intent.EXTRA_SUBJECT, "Solicitud de Reposición de Insumos - $providerName")
        putExtra(Intent.EXTRA_TEXT, body)
    }

    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_EMAIL, arrayOf(email))
            putExtra(Intent.EXTRA_SUBJECT, "Solicitud de Reposición de Insumos - $providerName")
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Enviar correo con..."))
    }
}