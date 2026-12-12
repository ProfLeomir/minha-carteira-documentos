package com.leomir.minhacarteira.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ScreenshotMonitor
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.leomir.minhacarteira.data.WalletSettings
import com.leomir.minhacarteira.ui.theme.GovBlueDark
import com.leomir.minhacarteira.ui.theme.GovBluePrimary
import com.leomir.minhacarteira.ui.theme.GovGreen
import com.leomir.minhacarteira.ui.theme.GovGreenContainer
import com.leomir.minhacarteira.ui.theme.GovGreenDark
import com.leomir.minhacarteira.ui.theme.TextPrimary
import com.leomir.minhacarteira.ui.theme.TextSecondary
import com.leomir.minhacarteira.ui.theme.WalletBackground
import com.leomir.minhacarteira.ui.theme.WalletBorder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: WalletSettings,
    canUseDeviceAuth: Boolean,
    onBack: () -> Unit,
    onOwnerNameChange: (String) -> Unit,
    onToggleBiometricLock: (Boolean) -> Unit,
    onToggleHideNumbersDefault: (Boolean) -> Unit,
    onTogglePreventScreenshots: (Boolean) -> Unit,
    onToggleMaxBrightness: (Boolean) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onImportBackup: (Uri) -> Unit
) {
    var ownerDraft by remember(settings.ownerName) { mutableStateOf(settings.ownerName) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingRestoreUri = uri
    }

    Scaffold(
        containerColor = WalletBackground,
        topBar = {
            TopAppBar(
                title = { Text("Configurações", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Voltar")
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
            // Owner Name Card
            item {
                SettingsGroupCard(title = "Titular da Carteira") {
                    OutlinedTextField(
                        value = ownerDraft,
                        onValueChange = {
                            ownerDraft = it
                            onOwnerNameChange(it)
                        },
                        label = { Text("Seu nome completo") },
                        placeholder = { Text("Preenchido automaticamente em novos documentos") },
                        leadingIcon = { Icon(Icons.Rounded.Person, null, tint = GovBluePrimary) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Security & Privacy
            item {
                SettingsGroupCard(title = "Segurança e Privacidade") {
                    SettingSwitchRow(
                        icon = Icons.Rounded.Fingerprint,
                        title = "Bloquear com Biometria ou PIN",
                        subtitle = if (canUseDeviceAuth) {
                            "Solicita digital, reconhecimento facial ou PIN do celular ao abrir o app."
                        } else {
                            "Configure um PIN, padrão ou biometria nas configurações do Android para ativar."
                        },
                        checked = settings.biometricLockEnabled,
                        enabled = canUseDeviceAuth,
                        onCheckedChange = onToggleBiometricLock
                    )

                    HorizontalDivider(color = WalletBorder.copy(alpha = 0.6f), modifier = Modifier.padding(vertical = 8.dp))

                    SettingSwitchRow(
                        icon = Icons.Rounded.VisibilityOff,
                        title = "Ocultar números na tela inicial",
                        subtitle = "Mostra os números mascarados (••••) até você tocar no ícone de olho.",
                        checked = settings.hideNumbersByDefault,
                        onCheckedChange = onToggleHideNumbersDefault
                    )

                    HorizontalDivider(color = WalletBorder.copy(alpha = 0.6f), modifier = Modifier.padding(vertical = 8.dp))

                    SettingSwitchRow(
                        icon = Icons.Rounded.ScreenshotMonitor,
                        title = "Bloquear capturas de tela",
                        subtitle = "Impede prints e oculta o conteúdo na lista de aplicativos recentes.",
                        checked = settings.preventScreenshots,
                        onCheckedChange = onTogglePreventScreenshots
                    )
                }
            }

            // Presentation Settings
            item {
                SettingsGroupCard(title = "Exibição de Documentos") {
                    SettingSwitchRow(
                        icon = Icons.Rounded.BrightnessHigh,
                        title = "Brilho máximo em Tela Cheia",
                        subtitle = "Aumenta automaticamente o brilho ao apresentar o documento (ideal para QR Codes).",
                        checked = settings.maxBrightnessFullscreen,
                        onCheckedChange = onToggleMaxBrightness
                    )
                }
            }

            // Local Offline Backup
            item {
                SettingsGroupCard(title = "Backup Local (Sem Nuvem)") {
                    Text(
                        text = "Exporte ou restaure todos os seus documentos e anexos em um único arquivo .zip salvo no seu celular ou cartão SD.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
                                exportLauncher.launch("minha_carteira_backup_$stamp.zip")
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GovBluePrimary)
                        ) {
                            Icon(Icons.Rounded.Upload, null, tint = GovBluePrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Exportar", color = GovBluePrimary, fontWeight = FontWeight.SemiBold)
                        }

                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, WalletBorder)
                        ) {
                            Icon(Icons.Rounded.Download, null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Restaurar", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // 100% Offline Guarantee Banner
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = GovGreenContainer,
                    border = BorderStroke(1.dp, GovGreen.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = GovGreenDark,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "100% Offline e Privado",
                                style = MaterialTheme.typography.titleSmall,
                                color = GovGreenDark
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Este aplicativo não possui permissão de acesso à internet. Nenhum dado, foto ou PDF sai do seu aparelho.",
                                style = MaterialTheme.typography.bodySmall,
                                color = GovGreenDark.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            icon = { Icon(Icons.Rounded.Shield, null, tint = GovBluePrimary) },
            title = { Text("Restaurar backup?") },
            text = { Text("Os documentos atuais serão substituídos pelos documentos contidos no arquivo de backup selecionado.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onImportBackup(uri)
                        pendingRestoreUri = null
                    }
                ) {
                    Text("Restaurar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun SettingsGroupCard(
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

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) GovBluePrimary else TextSecondary.copy(alpha = 0.5f),
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) TextPrimary else TextSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = GovBluePrimary
            )
        )
    }
}
