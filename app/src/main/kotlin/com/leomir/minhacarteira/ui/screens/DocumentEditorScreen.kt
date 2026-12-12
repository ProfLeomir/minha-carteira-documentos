package com.leomir.minhacarteira.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.leomir.minhacarteira.data.AttachmentType
import com.leomir.minhacarteira.data.CustomField
import com.leomir.minhacarteira.data.DocumentAttachment
import com.leomir.minhacarteira.data.DocumentCategory
import com.leomir.minhacarteira.data.WalletDocument
import com.leomir.minhacarteira.data.WalletPresets
import com.leomir.minhacarteira.data.WalletRepository
import com.leomir.minhacarteira.ui.components.WalletDocumentCard
import com.leomir.minhacarteira.ui.theme.GovBlueDark
import com.leomir.minhacarteira.ui.theme.GovBluePrimary
import com.leomir.minhacarteira.ui.theme.GovRed
import com.leomir.minhacarteira.ui.theme.TextMuted
import com.leomir.minhacarteira.ui.theme.TextPrimary
import com.leomir.minhacarteira.ui.theme.TextSecondary
import com.leomir.minhacarteira.ui.theme.WalletBackground
import com.leomir.minhacarteira.ui.theme.WalletBorder
import java.io.File
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentEditorScreen(
    existingDocument: WalletDocument?,
    initialCategory: DocumentCategory,
    defaultOwnerName: String,
    repository: WalletRepository,
    onImportUri: (String, Uri, String?, (DocumentAttachment) -> Unit) -> Unit,
    onImportCameraPhoto: (String, File, String, (DocumentAttachment) -> Unit) -> Unit,
    onRemoveAttachment: (String, DocumentAttachment) -> Unit,
    onSave: (WalletDocument) -> Unit,
    onCancel: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val isEditing = existingDocument != null
    val docId = remember { existingDocument?.id ?: UUID.randomUUID().toString() }

    var category by remember { mutableStateOf(existingDocument?.category ?: initialCategory) }
    var title by remember {
        mutableStateOf(
            existingDocument?.title ?: initialCategory.defaultTitle
        )
    }
    var subtitle by remember {
        mutableStateOf(
            existingDocument?.subtitle ?: initialCategory.defaultSubtitle
        )
    }
    var holderName by remember {
        mutableStateOf(existingDocument?.holderName ?: defaultOwnerName)
    }
    var documentNumber by remember { mutableStateOf(existingDocument?.documentNumber ?: "") }
    var issuer by remember {
        mutableStateOf(existingDocument?.issuer ?: initialCategory.defaultIssuer)
    }
    var issueDate by remember { mutableStateOf(existingDocument?.issueDate ?: "") }
    var expiryDate by remember { mutableStateOf(existingDocument?.expiryDate ?: "") }
    var notes by remember { mutableStateOf(existingDocument?.notes ?: "") }
    var colorPresetId by remember {
        mutableStateOf(existingDocument?.colorPresetId ?: initialCategory.defaultColorId)
    }
    var iconKey by remember {
        mutableStateOf(existingDocument?.iconKey ?: initialCategory.defaultIconKey)
    }

    val extraFields = remember {
        mutableStateListOf<CustomField>().apply {
            if (existingDocument != null) {
                addAll(existingDocument.extraFields)
            } else {
                addAll(initialCategory.suggestedFields.map { CustomField(label = it, value = "") })
            }
        }
    }

    val attachments = remember {
        mutableStateListOf<DocumentAttachment>().apply {
            if (existingDocument != null) {
                addAll(existingDocument.attachments)
            }
        }
    }

    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val nextPhotoLabel = when (attachments.count { it.type == AttachmentType.IMAGE }) {
        0 -> "Frente"
        1 -> "Verso"
        else -> "Página ${attachments.size + 1}"
    }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onImportUri(docId, uri, null) { imported ->
                attachments.add(imported)
            }
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onImportUri(docId, uri, nextPhotoLabel) { imported ->
                attachments.add(imported)
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val file = pendingCameraFile
        if (success && file != null) {
            onImportCameraPhoto(docId, file, nextPhotoLabel) { imported ->
                attachments.add(imported)
            }
        } else {
            file?.delete()
        }
        pendingCameraFile = null
    }

    fun launchCamera() {
        try {
            val file = repository.createCameraTempFile()
            pendingCameraFile = file
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            cameraLauncher.launch(uri)
        } catch (_: Exception) {
            onMessage("Não foi possível abrir a câmera.")
        }
    }

    val previewDocument = WalletDocument(
        id = docId,
        title = title.ifBlank { if (category == DocumentCategory.CUSTOM) "Novo Documento" else category.displayName },
        subtitle = subtitle,
        category = category,
        holderName = holderName,
        documentNumber = documentNumber,
        issuer = issuer,
        issueDate = issueDate,
        expiryDate = expiryDate,
        notes = notes,
        colorPresetId = colorPresetId,
        iconKey = iconKey,
        isFavorite = existingDocument?.isFavorite ?: false,
        attachments = attachments.toList(),
        extraFields = extraFields.filter { it.label.isNotBlank() && it.value.isNotBlank() },
        createdAt = existingDocument?.createdAt ?: System.currentTimeMillis()
    )

    fun handleSave() {
        val finalTitle = title.trim().ifBlank {
            if (category == DocumentCategory.CUSTOM) {
                onMessage("Digite um nome para o documento.")
                return
            } else {
                category.displayName
            }
        }
        val cleanDoc = previewDocument.copy(
            title = finalTitle,
            subtitle = subtitle.trim(),
            holderName = holderName.trim(),
            documentNumber = documentNumber.trim(),
            issuer = issuer.trim(),
            issueDate = issueDate.trim(),
            expiryDate = expiryDate.trim(),
            notes = notes.trim(),
            extraFields = extraFields
                .map { it.copy(label = it.label.trim(), value = it.value.trim()) }
                .filter { it.label.isNotBlank() && it.value.isNotBlank() },
            attachments = attachments.toList()
        )
        onSave(cleanDoc)
    }

    Scaffold(
        containerColor = WalletBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditing) "Editar Documento" else "Novo Documento",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Cancelar")
                    }
                },
                actions = {
                    TextButton(onClick = { handleSave() }) {
                        Text(
                            text = "SALVAR",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = GovBlueDark,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Card Preview
            item {
                WalletDocumentCard(
                    document = previewDocument,
                    hideNumbers = false,
                    onClick = {}
                )
            }

            // Attachments Section (PDF / Foto / Câmera)
            item {
                EditorSectionCard(title = "PDF ou Fotos do Documento (Frente / Verso)") {
                    Text(
                        text = "Importe o PDF oficial (Gov.br, CDT, Detran) ou fotos. Tudo fica salvo dentro do app, 100% offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                            border = BorderStroke(1.dp, WalletBorder)
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, null, tint = GovBluePrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("PDF", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = { imagePicker.launch(arrayOf("image/*")) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                            border = BorderStroke(1.dp, WalletBorder)
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, null, tint = GovBluePrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Galeria", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = { launchCamera() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                            border = BorderStroke(1.dp, WalletBorder)
                        ) {
                            Icon(Icons.Rounded.CameraAlt, null, tint = GovBluePrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Câmera", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                        }
                    }

                    if (attachments.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            attachments.forEachIndexed { idx, att ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = WalletBackground,
                                    border = BorderStroke(1.dp, WalletBorder)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (att.type == AttachmentType.PDF) {
                                                Icons.Rounded.PictureAsPdf
                                            } else {
                                                Icons.Rounded.PhotoLibrary
                                            },
                                            contentDescription = null,
                                            tint = GovBluePrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = att.label,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = if (att.type == AttachmentType.PDF) {
                                                    "PDF • ${att.pageCount} pág."
                                                } else "Imagem",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                attachments.removeAt(idx)
                                                onRemoveAttachment(docId, att)
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "Remover",
                                                tint = GovRed,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Main Identity Fields
            item {
                EditorSectionCard(title = "Informações Principais") {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Nome do documento *") },
                        placeholder = { Text("Ex: RG, CNH, Carteirinha Funcional...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = subtitle,
                        onValueChange = { subtitle = it },
                        label = { Text("Subtítulo / Descrição curta") },
                        placeholder = { Text("Ex: Registro Geral, Habilitação AB...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = holderName,
                        onValueChange = { holderName = it },
                        label = { Text("Nome do Titular") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = documentNumber,
                        onValueChange = { documentNumber = it },
                        label = { Text("Número do Documento") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = issuer,
                        onValueChange = { issuer = it },
                        label = { Text("Órgão Emissor / Entidade") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = issueDate,
                            onValueChange = { issueDate = it },
                            label = { Text("Emissão") },
                            placeholder = { Text("DD/MM/AAAA") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = expiryDate,
                            onValueChange = { expiryDate = it },
                            label = { Text("Validade") },
                            placeholder = { Text("DD/MM/AAAA") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Dynamic Extra / Custom Fields
            item {
                EditorSectionCard(title = "Campos Extras (Personalizáveis)") {
                    extraFields.forEachIndexed { index, field ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = field.label,
                                onValueChange = { newLabel ->
                                    extraFields[index] = field.copy(label = newLabel)
                                },
                                label = { Text("Campo") },
                                singleLine = true,
                                modifier = Modifier.weight(0.44f)
                            )
                            OutlinedTextField(
                                value = field.value,
                                onValueChange = { newValue ->
                                    extraFields[index] = field.copy(value = newValue)
                                },
                                label = { Text("Valor") },
                                singleLine = true,
                                modifier = Modifier.weight(0.56f)
                            )
                            IconButton(
                                onClick = { extraFields.removeAt(index) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Remover campo",
                                    tint = TextMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    TextButton(
                        onClick = { extraFields.add(CustomField(label = "", value = "")) }
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Adicionar campo personalizado")
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Observações gerais") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Appearance: Card Color & Icon Customization
            item {
                EditorSectionCard(title = "Aparência do Cartão") {
                    Text(
                        text = "Cor do cartão",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(WalletPresets.colors) { preset ->
                            val selected = preset.id == colorPresetId
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(preset.startColor, preset.endColor)
                                        )
                                    )
                                    .then(
                                        if (selected) {
                                            Modifier.border(3.dp, Color(0xFFFFCD07), CircleShape)
                                        } else Modifier
                                    )
                                    .clickable { colorPresetId = preset.id },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = preset.name,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Ícone do documento",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(WalletPresets.icons) { option ->
                            val selected = option.key == iconKey
                            Surface(
                                onClick = { iconKey = option.key },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) GovBluePrimary else WalletBackground,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) GovBluePrimary else WalletBorder
                                )
                            ) {
                                Box(
                                    modifier = Modifier.size(44.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = option.icon,
                                        contentDescription = option.label,
                                        tint = if (selected) Color.White else TextSecondary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Save CTA
            item {
                Button(
                    onClick = { handleSave() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GovBluePrimary)
                ) {
                    Text(
                        text = if (isEditing) "Salvar Alterações" else "Salvar na Minha Carteira",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun EditorSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, WalletBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = GovBlueDark
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}
