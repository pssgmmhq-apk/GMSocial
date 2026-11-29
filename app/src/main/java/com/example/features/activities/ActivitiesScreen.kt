package com.example.features.activities

import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.common.CartItem
import com.example.core.data.PssgmmCatalogData
import com.example.core.designsystem.LocalPssgmmColors
import com.example.core.designsystem.PssgmmOutlinedButton
import com.example.core.designsystem.PssgmmPrimaryButton

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivitiesScreen(
    cartItems: List<CartItem>,
    onRsvpEvent: (String) -> Unit,
    onProductViewed: (String, String) -> Unit = { _, _ -> },
    onAddToCart: (String, String, String, Double) -> Unit,
    onRemoveFromCart: (String, String) -> Unit,
    onSubmitOrder: (List<CartItem>, String) -> Unit
) {
    val context = LocalContext.current
    val ext = LocalPssgmmColors.current
    var tabIndex by remember { mutableIntStateOf(0) } // 0=Acara, 1=Kedai Rasmi
    var showCartSheet by remember { mutableStateOf(false) }
    var shippingAddress by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Aktiviti & Kedai Rasmi", style = MaterialTheme.typography.headlineSmall)
            IconButton(
                onClick = { showCartSheet = true },
                modifier = Modifier.testTag("activities_cart_button")
            ) {
                BadgedBox(
                    badge = {
                        if (cartItems.isNotEmpty()) {
                            Badge { Text("${cartItems.sumOf { it.quantity }}") }
                        }
                    }
                ) {
                    Icon(Icons.Outlined.ShoppingCart, contentDescription = "Troli Pesanan")
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = tabIndex == 0,
                onClick = { tabIndex = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
            ) {
                Text("Acara & Latihan")
            }
            SegmentedButton(
                selected = tabIndex == 1,
                onClick = { tabIndex = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
            ) {
                Text("Kedai Rasmi")
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        if (tabIndex == 0) {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(PssgmmCatalogData.sampleEvents, key = { it.id }) { event ->
                    val isFull = event.registeredCount >= event.capacity
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, ext.border)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    color = ext.heritageBronzeContainer,
                                    shape = MaterialTheme.shapes.extraSmall
                                ) {
                                    Text(
                                        text = event.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.heritageBronze,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Text(
                                    text = "${event.registeredCount}/${event.capacity} peserta",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isFull) ext.warning else ext.success
                                )
                            }
                            Text(event.title, style = MaterialTheme.typography.titleMedium)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "${event.dateLabel} • ${event.timeLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = event.venue,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (event.registeredCount.toFloat() / event.capacity.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PssgmmPrimaryButton(
                                    text = if (isFull) "Senarai Menunggu" else "Daftar RSVP",
                                    onClick = { onRsvpEvent(event.id) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("event_rsvp_${event.id}")
                                )
                                PssgmmOutlinedButton(
                                    text = "Kalendar",
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_INSERT).apply {
                                            data = CalendarContract.Events.CONTENT_URI
                                            putExtra(CalendarContract.Events.TITLE, event.title)
                                            putExtra(CalendarContract.Events.EVENT_LOCATION, event.venue)
                                        }
                                        runCatching { context.startActivity(intent) }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(PssgmmCatalogData.sampleProducts, key = { it.id }) { product ->
                    var selectedSize by remember(product.id) { mutableStateOf(product.sizes.first()) }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onProductViewed(product.id, product.category) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, ext.border)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(product.category, style = MaterialTheme.typography.labelSmall, color = ext.heritageBronze)
                                Text(
                                    text = "Stok: ${product.stockCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ext.success
                                )
                            }
                            Text(product.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = product.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "RM ${String.format("%.2f", product.priceMyr)}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                product.sizes.forEach { size ->
                                    FilterChip(
                                        selected = selectedSize == size,
                                        onClick = { selectedSize = size },
                                        label = { Text(size) }
                                    )
                                }
                            }
                            PssgmmPrimaryButton(
                                text = "Tambah ke Troli",
                                icon = Icons.Outlined.ShoppingBag,
                                onClick = {
                                    onAddToCart(product.id, product.name, selectedSize, product.priceMyr)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_to_cart_${product.id}")
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCartSheet) {
        ModalBottomSheet(onDismissRequest = { showCartSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Troli Kedai Rasmi PSSGMM", style = MaterialTheme.typography.titleLarge)
                if (cartItems.isEmpty()) {
                    Text(
                        text = "Troli anda masih kosong. Pilih barangan rasmi persatuan untuk membuat pesanan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val estimatedSubtotal = cartItems.sumOf { it.unitPriceMyr * it.quantity }
                    cartItems.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.productName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "Saiz: ${item.selectedSize} • RM ${String.format("%.2f", item.unitPriceMyr)} x ${item.quantity}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            TextButton(onClick = { onRemoveFromCart(item.productId, item.selectedSize) }) {
                                Text("Buang")
                            }
                        }
                    }
                    OutlinedTextField(
                        value = shippingAddress,
                        onValueChange = { shippingAddress = it },
                        label = { Text("Alamat Penghantaran Penuh") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Anggaran Jumlah: RM ${String.format("%.2f", estimatedSubtotal)} (Harga & stok muktamad disahkan pelayan; pembayaran melalui pindahan bank rasmi / DuitNow QR yang disemak pentadbir).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    PssgmmPrimaryButton(
                        text = "Hantar Pesanan Rasmi",
                        enabled = shippingAddress.isNotBlank(),
                        onClick = {
                            onSubmitOrder(cartItems, shippingAddress)
                            showCartSheet = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
