package com.example.britstolconnect.bins.ui.whichbin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.example.britstolconnect.bins.data.BinType
import com.example.britstolconnect.bins.ui.BinBadge
import com.example.britstolconnect.bins.whichbin.Disposal
import com.example.britstolconnect.bins.whichbin.PackagingAdvice
import com.example.britstolconnect.bins.whichbin.ProductLookupResult
import com.example.britstolconnect.bins.whichbin.WasteGuide
import com.example.britstolconnect.bins.whichbin.WasteItem
import com.example.britstolconnect.bins.ui.theme.BristolBinsTheme

/** Colour for each place things can go – matches the real containers. */
fun Disposal.colour(): Color = when (this) {
    Disposal.BLACK_BOX -> Color(0xFF263238)
    Disposal.RED_BAG -> Color(0xFFC62828)
    Disposal.BLUE_BAG -> Color(0xFF1565C0)
    Disposal.FOOD_BIN -> Color(0xFF6D4C41)
    Disposal.GARDEN_BIN -> Color(0xFF2E7D32)
    Disposal.BLACK_BIN -> Color(0xFF546E7A)
    Disposal.RECYCLING_CENTRE -> Color(0xFF6A1B9A)
}

@Composable
fun WhichBinRoute(
    onBack: (() -> Unit)? = null,
    viewModel: WhichBinViewModel = viewModel(factory = WhichBinViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    WhichBinScreen(
        uiState = uiState,
        onBack = onBack,
        onQueryChanged = viewModel::onQueryChanged,
        onBarcodeInputChanged = viewModel::onBarcodeInputChanged,
        onLookUp = { viewModel.lookUp() },
        onScan = {
            // Google's code scanner runs inside Google Play services: no camera permission needed,
            // and the camera images never reach our app – only the barcode number does.
            val options = GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(
                    Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8,
                    Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E
                )
                .enableAutoZoom()
                .build()
            GmsBarcodeScanning.getClient(context, options)
                .startScan()
                .addOnSuccessListener { barcode -> barcode.rawValue?.let { viewModel.lookUp(it) } }
                .addOnFailureListener { viewModel.onScannerFailed() }
        },
        onClearLookup = viewModel::clearLookup
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhichBinScreen(
    uiState: WhichBinUiState,
    onBack: (() -> Unit)?,
    onQueryChanged: (String) -> Unit,
    onBarcodeInputChanged: (String) -> Unit,
    onLookUp: () -> Unit,
    onScan: () -> Unit,
    onClearLookup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboard = LocalSoftwareKeyboardController.current

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Which bin?") },
                navigationIcon = {
                    // As a bottom tab there's nowhere to go "back" to, so the arrow only shows when given one.
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .wrapContentWidth(Alignment.CenterHorizontally)
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ---- Scan or type a barcode ----
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Scan the packaging", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "We'll look the product up and tell you where each part goes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = onScan, modifier = Modifier.fillMaxWidth()) {
                            Text("Scan a barcode")
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = uiState.barcodeInput,
                                onValueChange = onBarcodeInputChanged,
                                label = { Text("Or type the barcode number") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Search
                                ),
                                keyboardActions = KeyboardActions(onSearch = {
                                    keyboard?.hide()
                                    onLookUp()
                                }),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = {
                                    keyboard?.hide()
                                    onLookUp()
                                },
                                enabled = uiState.barcodeInput.isNotBlank()
                            ) {
                                Text("Look up")
                            }
                        }
                    }
                }
            }

            if (uiState.lookup != LookupState.Idle) {
                item {
                    Box(modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) {
                        LookupResultCard(lookup = uiState.lookup, onDismiss = onClearLookup)
                    }
                }
            }

            // ---- A–Z guide ----
            item {
                OutlinedTextField(
                    value = uiState.query,
                    onValueChange = onQueryChanged,
                    label = { Text("Search the A–Z, e.g. pizza box") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChanged("") }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                )
            }

            if (uiState.results.isEmpty()) {
                item {
                    Text(
                        "Nothing found for \"${uiState.query}\". If you're not sure, it probably goes in your black wheelie bin.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(uiState.results, key = { it.name }) { item ->
                WasteItemRow(item)
            }
        }
    }
}

@Composable
private fun LookupResultCard(lookup: LookupState, onDismiss: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (lookup) {
                LookupState.Idle -> Unit

                is LookupState.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(12.dp))
                    Text("Looking up ${lookup.barcode}…")
                }

                is LookupState.ScannerUnavailable -> Text(lookup.message)

                is LookupState.Done -> when (val result = lookup.result) {
                    is ProductLookupResult.Found -> {
                        Text(result.productName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        result.advice.forEach { advice -> AdviceRow(advice) }
                        Text(
                            "Product data © Open Food Facts contributors (ODbL). Rinse items before recycling.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    is ProductLookupResult.NoPackagingInfo -> {
                        Text(result.productName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Nobody has added packaging details for this product yet. Search the A–Z below by material instead.")
                    }
                    ProductLookupResult.NotFound ->
                        Text("We couldn't find barcode ${lookup.barcode}. Try searching the A–Z below instead.")
                    ProductLookupResult.InvalidBarcode ->
                        Text("That doesn't look like a barcode – they're usually 8 or 13 digits.")
                    ProductLookupResult.NetworkError ->
                        Text("No connection. The A–Z below still works offline.")
                }
            }
            if (lookup !is LookupState.Loading) {
                OutlinedButton(onClick = onDismiss) { Text("Done") }
            }
        }
    }
}

@Composable
private fun AdviceRow(advice: PackagingAdvice) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        DisposalDot(advice.disposal)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(advice.part, style = MaterialTheme.typography.titleSmall)
            Text(advice.disposal.displayName, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun WasteItemRow(item: WasteItem) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            DisposalDot(item.disposal)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(item.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    item.disposal.displayName,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(item.tip, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** If the answer is one of the household's wheelie bins, show that bin (lid flipping); otherwise a coloured dot. */
@Composable
private fun DisposalDot(disposal: Disposal) {
    val bin = when (disposal) {
        Disposal.BLACK_BIN -> BinType.RUBBISH
        Disposal.FOOD_BIN -> BinType.FOOD
        Disposal.GARDEN_BIN -> BinType.GARDEN
        else -> null // boxes, bags and the recycling centre aren't wheelie bins
    }
    if (bin != null) {
        BinBadge(bin, size = 28.dp)
    } else {
        Box(
            modifier = Modifier
                .size(28.dp)
                .padding(4.dp)
                .clip(CircleShape)
                .background(disposal.colour())
        )
    }
}

// ---------- Previews ----------

@Composable
private fun PreviewWhichBin(uiState: WhichBinUiState) {
    BristolBinsTheme {
        WhichBinScreen(
            uiState = uiState, onBack = {}, onQueryChanged = {}, onBarcodeInputChanged = {},
            onLookUp = {}, onScan = {}, onClearLookup = {}
        )
    }
}

@Preview(showBackground = true, name = "A–Z search")
@Composable
private fun SearchPreview() = PreviewWhichBin(
    WhichBinUiState(query = "bottle", results = WasteGuide.search("bottle"))
)

@Preview(showBackground = true, name = "Scanned a jar of Nutella", heightDp = 900)
@Composable
private fun ScannedPreview() = PreviewWhichBin(
    WhichBinUiState(
        barcodeInput = "3017620422003",
        lookup = LookupState.Done(
            "3017620422003",
            ProductLookupResult.Found(
                "Nutella – Ferrero",
                listOf(
                    PackagingAdvice("Jar (glass)", Disposal.BLACK_BOX),
                    PackagingAdvice("Lid (plastic)", Disposal.RED_BAG)
                )
            )
        )
    )
)
