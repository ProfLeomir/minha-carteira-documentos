package com.leomir.minhacarteira.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.leomir.minhacarteira.data.DocumentAttachment
import com.leomir.minhacarteira.data.DocumentCategory
import com.leomir.minhacarteira.data.DocumentRenderer
import com.leomir.minhacarteira.data.WalletDocument
import com.leomir.minhacarteira.data.WalletRepository
import com.leomir.minhacarteira.data.WalletSettings
import com.leomir.minhacarteira.data.WalletStateData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

enum class WalletFilter {
    ALL,
    FAVORITES,
    RG_CIN,
    CNH,
    HEALTH,
    VEHICLE,
    CUSTOM
}

data class WalletUiState(
    val isLoading: Boolean = true,
    val documents: List<WalletDocument> = emptyList(),
    val settings: WalletSettings = WalletSettings(),
    val searchQuery: String = "",
    val selectedFilter: WalletFilter = WalletFilter.ALL,
    val hideNumbers: Boolean = false,
    val isBusy: Boolean = false,
    val statusMessage: String? = null
) {
    val filteredDocuments: List<WalletDocument>
        get() {
            val query = searchQuery.trim().lowercase()
            return documents
                .filter { doc ->
                    val matchesFilter = when (selectedFilter) {
                        WalletFilter.ALL -> true
                        WalletFilter.FAVORITES -> doc.isFavorite
                        WalletFilter.RG_CIN -> doc.category == DocumentCategory.RG_CIN || doc.category == DocumentCategory.CPF
                        WalletFilter.CNH -> doc.category == DocumentCategory.CNH
                        WalletFilter.HEALTH -> doc.category == DocumentCategory.SUS || doc.category == DocumentCategory.PLANO_SAUDE
                        WalletFilter.VEHICLE -> doc.category == DocumentCategory.CRLV
                        WalletFilter.CUSTOM -> doc.category == DocumentCategory.CUSTOM || doc.category == DocumentCategory.TITULO_ELEITOR
                    }
                    val matchesQuery = query.isEmpty() ||
                        doc.title.lowercase().contains(query) ||
                        doc.subtitle.lowercase().contains(query) ||
                        doc.documentNumber.lowercase().contains(query) ||
                        doc.holderName.lowercase().contains(query) ||
                        doc.issuer.lowercase().contains(query) ||
                        doc.extraFields.any {
                            it.label.lowercase().contains(query) || it.value.lowercase().contains(query)
                        }
                    matchesFilter && matchesQuery
                }
                .sortedWith(
                    compareByDescending<WalletDocument> { it.isFavorite }
                        .thenByDescending { it.updatedAt }
                )
        }
}

class WalletViewModel(application: Application) : AndroidViewModel(application) {

    val repository = WalletRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(WalletUiState())
    val uiState: StateFlow<WalletUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = repository.loadState()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    documents = loaded.documents,
                    settings = loaded.settings,
                    hideNumbers = loaded.settings.hideNumbersByDefault
                )
            }
        }
    }

    fun getDocumentById(id: String): WalletDocument? =
        _uiState.value.documents.firstOrNull { it.id == id }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setFilter(filter: WalletFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun toggleHideNumbers() {
        _uiState.update { it.copy(hideNumbers = !it.hideNumbers) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(statusMessage = msg) }
    }

    fun saveDocument(document: WalletDocument, onSaved: ((WalletDocument) -> Unit)? = null) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val updatedDoc = document.copy(updatedAt = now)
            val currentDocs = _uiState.value.documents.toMutableList()
            val existingIdx = currentDocs.indexOfFirst { it.id == updatedDoc.id }
            if (existingIdx >= 0) {
                currentDocs[existingIdx] = updatedDoc
            } else {
                currentDocs.add(0, updatedDoc)
            }
            persist(documents = currentDocs)
            onSaved?.invoke(updatedDoc)
        }
    }

    fun toggleFavorite(docId: String) {
        viewModelScope.launch {
            val updatedDocs = _uiState.value.documents.map { doc ->
                if (doc.id == docId) doc.copy(isFavorite = !doc.isFavorite, updatedAt = System.currentTimeMillis())
                else doc
            }
            persist(documents = updatedDocs)
        }
    }

    fun deleteDocument(docId: String, onDeleted: (() -> Unit)? = null) {
        viewModelScope.launch {
            val updatedDocs = _uiState.value.documents.filterNot { it.id == docId }
            persist(documents = updatedDocs)
            repository.deleteDocumentFolder(docId)
            DocumentRenderer.clearCache()
            showMessage("Documento removido da carteira.")
            onDeleted?.invoke()
        }
    }

    fun importAttachment(
        docId: String,
        uri: Uri,
        label: String? = null,
        onImported: ((DocumentAttachment) -> Unit)? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = repository.importAttachmentFromUri(docId, uri, label)
            result.onSuccess { attachment ->
                val existsInWallet = _uiState.value.documents.any { it.id == docId }
                if (existsInWallet) {
                    val updatedDocs = _uiState.value.documents.map { doc ->
                        if (doc.id == docId) {
                            doc.copy(
                                attachments = doc.attachments + attachment,
                                updatedAt = System.currentTimeMillis()
                            )
                        } else {
                            doc
                        }
                    }
                    persist(documents = updatedDocs)
                }
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = "Anexo salvo offline com sucesso!"
                    )
                }
                onImported?.invoke(attachment)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = err.message ?: "Erro ao importar arquivo."
                    )
                }
            }
        }
    }

    fun importCameraPhoto(
        docId: String,
        tempFile: File,
        label: String,
        onImported: ((DocumentAttachment) -> Unit)? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = repository.importCameraFile(docId, tempFile, label)
            result.onSuccess { attachment ->
                val existsInWallet = _uiState.value.documents.any { it.id == docId }
                if (existsInWallet) {
                    val updatedDocs = _uiState.value.documents.map { doc ->
                        if (doc.id == docId) {
                            doc.copy(
                                attachments = doc.attachments + attachment,
                                updatedAt = System.currentTimeMillis()
                            )
                        } else {
                            doc
                        }
                    }
                    persist(documents = updatedDocs)
                }
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = "Foto salva offline na carteira!"
                    )
                }
                onImported?.invoke(attachment)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = err.message ?: "Erro ao salvar foto."
                    )
                }
            }
        }
    }

    fun renameAttachment(docId: String, attachmentId: String, newLabel: String) {
        val clean = newLabel.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val updatedDocs = _uiState.value.documents.map { doc ->
                if (doc.id == docId) {
                    doc.copy(
                        attachments = doc.attachments.map { att ->
                            if (att.id == attachmentId) att.copy(label = clean) else att
                        },
                        updatedAt = System.currentTimeMillis()
                    )
                } else doc
            }
            persist(documents = updatedDocs)
        }
    }

    fun removeAttachment(docId: String, attachment: DocumentAttachment) {
        viewModelScope.launch {
            val existsInWallet = _uiState.value.documents.any { it.id == docId }
            if (existsInWallet) {
                val updatedDocs = _uiState.value.documents.map { doc ->
                    if (doc.id == docId) {
                        doc.copy(
                            attachments = doc.attachments.filterNot { it.id == attachment.id },
                            updatedAt = System.currentTimeMillis()
                        )
                    } else doc
                }
                persist(documents = updatedDocs)
            }
            repository.deleteAttachmentFile(attachment.relativePath)
            DocumentRenderer.clearCache()
            showMessage("Anexo removido.")
        }
    }

    fun updateSettings(transform: (WalletSettings) -> WalletSettings) {
        viewModelScope.launch {
            val newSettings = transform(_uiState.value.settings)
            persist(settings = newSettings)
        }
    }

    fun exportBackup(outputUri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = repository.exportBackupZip(outputUri)
            result.onSuccess { count ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = "Backup local salvo com sucesso ($count arquivos)."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = err.message ?: "Não foi possível exportar o backup."
                    )
                }
            }
        }
    }

    fun importBackup(inputUri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val result = repository.importBackupZip(inputUri)
            result.onSuccess { restored ->
                DocumentRenderer.clearCache()
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        documents = restored.documents,
                        settings = restored.settings,
                        hideNumbers = restored.settings.hideNumbersByDefault,
                        statusMessage = "Backup restaurado: ${restored.documents.size} documentos."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = err.message ?: "Erro ao restaurar backup."
                    )
                }
            }
        }
    }

    private suspend fun persist(
        documents: List<WalletDocument> = _uiState.value.documents,
        settings: WalletSettings = _uiState.value.settings
    ) {
        val newState = WalletStateData(
            version = 1,
            settings = settings,
            documents = documents
        )
        _uiState.update {
            it.copy(
                documents = documents,
                settings = settings
            )
        }
        repository.saveState(newState)
    }
}
