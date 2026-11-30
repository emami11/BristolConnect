package com.example.britstolconnect.bins.ui.whichbin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.example.britstolconnect.bins.whichbin.ProductLookupResult
import com.example.britstolconnect.bins.whichbin.ProductRepository
import com.example.britstolconnect.bins.whichbin.WasteGuide
import com.example.britstolconnect.bins.whichbin.WasteItem
import com.example.britstolconnect.bins.BinsContainer

/** Where a barcode lookup has got to. */
sealed interface LookupState {
    data object Idle : LookupState
    data class Loading(val barcode: String) : LookupState
    data class Done(val barcode: String, val result: ProductLookupResult) : LookupState
    data class ScannerUnavailable(val message: String) : LookupState
}

data class WhichBinUiState(
    val query: String = "",
    val results: List<WasteItem> = WasteGuide.items,
    val barcodeInput: String = "",
    val lookup: LookupState = LookupState.Idle
)

class WhichBinViewModel(
    private val productRepository: ProductRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(WhichBinUiState())
    val uiState: StateFlow<WhichBinUiState> = _uiState.asStateFlow()

    /** Searching the A–Z is instant and offline, so it updates on every key press. */
    fun onQueryChanged(query: String) =
        _uiState.update { it.copy(query = query, results = WasteGuide.search(query)) }

    fun onBarcodeInputChanged(input: String) =
        _uiState.update { it.copy(barcodeInput = input.filter { c -> c.isDigit() || c == ' ' }.take(17)) }

    /** Called with a scanned barcode, or with whatever was typed into the barcode box. */
    fun lookUp(barcode: String = _uiState.value.barcodeInput) {
        val trimmed = barcode.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { it.copy(barcodeInput = trimmed, lookup = LookupState.Loading(trimmed)) }

        viewModelScope.launch {
            val result = productRepository.lookUp(trimmed)
            _uiState.update { current ->
                // Ignore an old answer if a newer lookup has started since.
                if ((current.lookup as? LookupState.Loading)?.barcode != trimmed) current
                else current.copy(lookup = LookupState.Done(trimmed, result))
            }
        }
    }

    fun onScannerFailed() =
        _uiState.update {
            it.copy(
                lookup = LookupState.ScannerUnavailable(
                    "The scanner isn't ready yet (Google Play services may still be downloading it). " +
                        "Try again in a moment, or type the barcode number below."
                )
            )
        }

    fun clearLookup() = _uiState.update { it.copy(lookup = LookupState.Idle) }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val bins = BinsContainer.from(checkNotNull(this[APPLICATION_KEY]))
                WhichBinViewModel(productRepository = bins.productRepository)
            }
        }
    }
}
