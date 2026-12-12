package com.leomir.minhacarteira.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.leomir.minhacarteira.data.AttachmentType
import com.leomir.minhacarteira.data.DocumentAttachment
import com.leomir.minhacarteira.data.WalletDocument
import com.leomir.minhacarteira.data.WalletPresets
import com.leomir.minhacarteira.data.WalletRepository
import com.leomir.minhacarteira.data.expandViewerPages
import com.leomir.minhacarteira.ui.components.DocumentPagePreview
import com.leomir.minhacarteira.ui.components.WalletDocumentCard
import com.leomir.minhacarteira.ui.theme.GovBlueDark
import com.leomir.minhacarteira.ui.theme.GovBluePrimary
import com.leomir.minhacarteira.ui.theme.GovRed
import com.leomir.minhacarteira.ui.theme.TextMuted
import com.leomir.minhacarteira.ui.theme.TextPrimary
import com.leomir.minhacarteira.ui.theme.TextSecondary
import com.leomir.minhacarteira.ui.theme.WalletBackground
import com.leomir.minhacarteira.ui.theme.WalletBorder
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentDetailScreen(
    document: WalletDocument,
    repository: WalletRepository,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onToggleFavorite: () -> Unit,
    onDeleteDocument: () -> Unit,
    onImportUri: (Uri, String?) -> Unit,
    onImportCameraPhoto: (File, String) -> Unit,
    onRenameAttachment: (String, String) -> Unit,
    onRemoveAttachment: (DocumentAttachment) -> Unit,
    onOpenFullscreen: (Int) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    val preset = WalletPresets.colorFor(document.colorPresetId)
    val pages = remember(document.attachments) { document.expandViewerPages() }

    var showDeleteDocDialog by remember { mutableStateOf(false) }
    var attachmentToRename by remember { mutableStateOf<DocumentAttachment?>(null) }
    var renameText by remember { mutableStateOf("") }
    var attachmentToDelete by remember { mutableStateOf<DocumentAttachment?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val nextPhotoLabel = when (document.attachments.count { it.type == AttachmentType.IMAGE }) {
        0 -> "Frente"
        1 -> "Verso"
        else -> "Página ${document.attachments.size + 1}"
    }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onImportUri(uri, null)
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onImportUri(uri, nextPhotoLabel)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val file = pendingCameraFile
        if (success && file != null) {
            onImportCameraPhoto(file, nextPhotoLabel)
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
            onMessage("Não foi possível abrir a câmera neste aparelho.")
        }
    }

    fun shareAttachment(attachment: DocumentAttachment) {
        try {
            val file = repository.resolveAttachmentFile(attachment.relativePath)
            if (!file.exists()) {
                onMessage("Arquivo não encontrado no aparelho.")
                return
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val mime = if (attachment.type == AttachmentType.PDF) "application/pdf" else "image/*"
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, document.title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Compartilhar ${attachment.label}"))
        } catch (_: Exception) {
            onMessage("Não foi possível compartilhar este arquivo.")
        }
    }

    val pagerState = rememberPagerState(pageCount = { pages.size.coerceAtLeast(1) })

    Scaffold(
        containerColor = WalletBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = document.title.ifBlank { document.category.displayName },
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (document.subtitle.isNotBlank()) {
                            Text(
                                text = document.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.80f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
                    }
                },
                actions = {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (document.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = "Favoritar",
                            tint = if (document.isFavorite) Color(0xFFFFCD07) else Color.White
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Editar")
                    }
                    IconButton(onClick = { showDeleteDocDialog = true }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Excluir")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = preset.startColor,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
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
            // 1. Visual Document Presentation Area
            item {
                if (pages.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, WalletBorder),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            val currentIdx = pagerState.currentPage.coerceIn(0, pages.lastIndex)
                            val currentPage = pages[currentIdx]

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = currentPage.displayTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = GovBluePrimary.copy(alpha = 0.10f)
                                ) {
                                    Text(
                                        text = "${currentIdx + 1} / ${pages.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GovBluePrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.78f)
                                    .clip(RoundedCornerShape(14.dp))
                            ) { pageIdx ->
                                val itemPage = pages[pageIdx]
                                val file = repository.resolveAttachmentFile(itemPage.attachment.relativePath)
                                DocumentPagePreview(
                                    file = file,
                                    page = itemPage,
                                    targetMaxDimension = 1400,
                                    enableZoom = false,
                                    onSingleTap = { onOpenFullscreen(pageIdx) },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            if (pages.size > 1) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    pages.indices.forEach { dotIdx ->
                                        val active = dotIdx == currentIdx
                                        Box(
                                            modifier = Modifier
                                                .padding(horizontal = 3.dp)
                                                .size(if (active) 8.dp else 6.dp)
                                                .clip(CircleShape)
                                                .background(if (active) GovBluePrimary else WalletBorder)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Button(
                                onClick = { onOpenFullscreen(currentIdx) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = GovBluePrimary)
                            ) {
                                Icon(Icons.Rounded.Fullscreen, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Apresentar em Tela Cheia",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        WalletDocumentCard(
                            document = document,
                            hideNumbers = false,
                            onClick = {},
                            onCopyNumber = { num ->
                                clipboard.setText(AnnotatedString(num))
                                onMessage("Número copiado: $num")
                            }
                        )

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, WalletBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Anexe o PDF ou foto deste documento",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "O arquivo será salvo na memória do app para abrir instantaneamente sem internet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // 2. Quick Attach Actions Row (PDF / Foto / Câmera)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        border = BorderStroke(1.dp, WalletBorder)
                    ) {
                        Icon(
                            Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            tint = GovBluePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("PDF", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    }

                    OutlinedButton(
                        onClick = { imagePicker.launch(arrayOf("image/*")) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        border = BorderStroke(1.dp, WalletBorder)
                    ) {
                        Icon(
                            Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            tint = GovBluePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Galeria", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    }

                    OutlinedButton(
                        onClick = { launchCamera() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        border = BorderStroke(1.dp, WalletBorder)
                    ) {
                        Icon(
                            Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            tint = GovBluePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Câmera", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    }
                }
            }

            // 3. Structured Document Data Card (1-tap Copy)
            val dataRows = buildList {
                if (document.holderName.isNotBlank()) add("Titular" to document.holderName)
                if (document.documentNumber.isNotBlank()) add("Número do Documento" to document.documentNumber)
                if (document.issuer.isNotBlank()) add("Órgão Emissor" to document.issuer)
                if (document.issueDate.isNotBlank()) add("Data de Emissão" to document.issueDate)
                if (document.expiryDate.isNotBlank()) add("Validade" to document.expiryDate)
                document.extraFields.filter { it.label.isNotBlank() && it.value.isNotBlank() }.forEach {
                    add(it.label to it.value)
                }
                if (document.notes.isNotBlank()) add("Observações" to document.notes)
            }

            if (dataRows.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, WalletBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Dados do Documento",
                                style = MaterialTheme.typography.titleMedium,
                                color = GovBlueDark
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            dataRows.forEachIndexed { index, (label, value) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            clipboard.setText(AnnotatedString(value))
                                            onMessage("$label copiado!")
                                        }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = value,
                                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                            color = TextPrimary
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copiar $label",
                                        tint = GovBluePrimary.copy(alpha = 0.75f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (index < dataRows.lastIndex) {
                                    HorizontalDivider(color = WalletBorder.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                }
            }

            // 4. Manage Saved Offline Attachments
            if (document.attachments.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, WalletBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Arquivos Salvos Offline (${document.attachments.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = GovBlueDark
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            document.attachments.forEachIndexed { index, attachment ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            val firstPageIdx = pages.indexOfFirst { it.attachment.id == attachment.id }
                                            if (firstPageIdx >= 0) {
                                                scope.launch { pagerState.animateScrollToPage(firstPageIdx) }
                                            }
                                        }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(GovBluePrimary.copy(alpha = 0.10f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (attachment.type == AttachmentType.PDF) {
                                                Icons.Rounded.PictureAsPdf
                                            } else {
                                                Icons.Rounded.PhotoLibrary
                                            },
                                            contentDescription = null,
                                            tint = GovBluePrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = attachment.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (attachment.type == AttachmentType.PDF) {
                                                "PDF • ${attachment.pageCount} página(s)"
                                            } else {
                                                "Imagem salva no aparelho"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                    IconButton(onClick = { shareAttachment(attachment) }) {
                                        Icon(
                                            Icons.Rounded.Share,
                                            contentDescription = "Compartilhar",
                                            tint = GovBluePrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(onClick = {
                                        attachmentToRename = attachment
                                        renameText = attachment.label
                                    }) {
                                        Icon(
                                            Icons.Rounded.DriveFileRenameOutline,
                                            contentDescription = "Renomear",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(onClick = { attachmentToDelete = attachment }) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Excluir anexo",
                                            tint = GovRed,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                if (index < document.attachments.lastIndex) {
                                    HorizontalDivider(color = WalletBorder.copy(alpha = 0.6f))
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showDeleteDocDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDocDialog = false },
            title = { Text("Excluir documento?") },
            text = { Text("O documento \"${document.title}\" e todos os seus anexos salvos serão removidos deste aparelho.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDocDialog = false
                        onDeleteDocument()
                    }
                ) {
                    Text("Excluir", color = GovRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDocDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    attachmentToRename?.let { target ->
        AlertDialog(
            onDismissRequest = { attachmentToRename = null },
            title = { Text("Nome do anexo") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("Ex: Frente, Verso, QR Code") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameAttachment(target.id, renameText)
                        attachmentToRename = null
                    }
                ) {
                    Text("Salvar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { attachmentToRename = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    attachmentToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { attachmentToDelete = null },
            title = { Text("Remover anexo?") },
            text = { Text("Deseja remover \"${target.label}\" deste documento?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemoveAttachment(target)
                        attachmentToDelete = null
                    }
                ) {
                    Text("Remover", color = GovRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { attachmentToDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
