package com.leomir.minhacarteira.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class DocumentCategory(
    val displayName: String,
    val shortLabel: String,
    val defaultTitle: String,
    val defaultSubtitle: String,
    val defaultIssuer: String,
    val defaultColorId: String,
    val defaultIconKey: String,
    val suggestedFields: List<String>
) {
    RG_CIN(
        displayName = "RG / CIN (Identidade)",
        shortLabel = "RG / CIN",
        defaultTitle = "Carteira de Identidade",
        defaultSubtitle = "Registro Geral / CIN",
        defaultIssuer = "SSP / Instituto de Identificação",
        defaultColorId = "gov_blue",
        defaultIconKey = "badge",
        suggestedFields = listOf("CPF", "Data de Nascimento", "Naturalidade", "Filiação")
    ),
    CNH(
        displayName = "CNH (Habilitação)",
        shortLabel = "CNH",
        defaultTitle = "Carteira Nacional de Habilitação",
        defaultSubtitle = "Habilitação Digital",
        defaultIssuer = "DETRAN / SENATRAN",
        defaultColorId = "cnh_green",
        defaultIconKey = "car",
        suggestedFields = listOf("Categoria", "CPF", "1ª Habilitação", "Observações (EAR)")
    ),
    CPF(
        displayName = "CPF",
        shortLabel = "CPF",
        defaultTitle = "Cadastro de Pessoa Física",
        defaultSubtitle = "Receita Federal",
        defaultIssuer = "Receita Federal do Brasil",
        defaultColorId = "sky_blue",
        defaultIconKey = "credit_card",
        suggestedFields = listOf("Data de Nascimento", "Situação Cadastral")
    ),
    SUS(
        displayName = "Cartão do SUS",
        shortLabel = "SUS",
        defaultTitle = "Cartão Nacional de Saúde",
        defaultSubtitle = "Sistema Único de Saúde",
        defaultIssuer = "Ministério da Saúde",
        defaultColorId = "teal",
        defaultIconKey = "hospital",
        suggestedFields = listOf("Data de Nascimento", "Tipo Sanguíneo", "Alergias")
    ),
    CRLV(
        displayName = "CRLV (Veículo)",
        shortLabel = "CRLV",
        defaultTitle = "CRLV-e (Veículo)",
        defaultSubtitle = "Licenciamento Anual",
        defaultIssuer = "DETRAN",
        defaultColorId = "petrol",
        defaultIconKey = "car",
        suggestedFields = listOf("Placa", "RENAVAM", "Marca / Modelo", "Ano / Exercício")
    ),
    TITULO_ELEITOR(
        displayName = "Título de Eleitor",
        shortLabel = "Eleitor",
        defaultTitle = "Título de Eleitor",
        defaultSubtitle = "Justiça Eleitoral",
        defaultIssuer = "TSE / TRE",
        defaultColorId = "navy",
        defaultIconKey = "vote",
        suggestedFields = listOf("Zona", "Seção", "Município / UF", "Local de Votação")
    ),
    PLANO_SAUDE(
        displayName = "Plano de Saúde",
        shortLabel = "Saúde",
        defaultTitle = "Carteirinha do Plano de Saúde",
        defaultSubtitle = "Convênio Médico / Odontológico",
        defaultIssuer = "Operadora de Saúde",
        defaultColorId = "indigo",
        defaultIconKey = "medical",
        suggestedFields = listOf("Plano / Acomodação", "Carência", "Telefone 24h")
    ),
    CUSTOM(
        displayName = "Documento Personalizado",
        shortLabel = "Personalizado",
        defaultTitle = "",
        defaultSubtitle = "Documento pessoal",
        defaultIssuer = "",
        defaultColorId = "slate",
        defaultIconKey = "folder",
        suggestedFields = listOf("Informação adicional")
    )
}

@Serializable
enum class AttachmentType {
    IMAGE,
    PDF
}

@Serializable
data class DocumentAttachment(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val relativePath: String,
    val type: AttachmentType,
    val pageCount: Int = 1,
    val addedAt: Long = System.currentTimeMillis()
)

@Serializable
data class CustomField(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val value: String
)

@Serializable
data class WalletDocument(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val subtitle: String = "",
    val category: DocumentCategory = DocumentCategory.CUSTOM,
    val holderName: String = "",
    val documentNumber: String = "",
    val issuer: String = "",
    val issueDate: String = "",
    val expiryDate: String = "",
    val notes: String = "",
    val colorPresetId: String = category.defaultColorId,
    val iconKey: String = category.defaultIconKey,
    val isFavorite: Boolean = false,
    val attachments: List<DocumentAttachment> = emptyList(),
    val extraFields: List<CustomField> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class WalletSettings(
    val ownerName: String = "",
    val biometricLockEnabled: Boolean = false,
    val preventScreenshots: Boolean = false,
    val maxBrightnessFullscreen: Boolean = true,
    val hideNumbersByDefault: Boolean = false
)

@Serializable
data class WalletStateData(
    val version: Int = 1,
    val settings: WalletSettings = WalletSettings(),
    val documents: List<WalletDocument> = emptyList()
)

data class ViewerPage(
    val attachment: DocumentAttachment,
    val pageIndex: Int,
    val displayTitle: String
)

fun WalletDocument.expandViewerPages(): List<ViewerPage> {
    val pages = mutableListOf<ViewerPage>()
    for (attachment in attachments) {
        if (attachment.type == AttachmentType.PDF) {
            val total = attachment.pageCount.coerceAtLeast(1)
            for (idx in 0 until total) {
                val title = if (total > 1) "${attachment.label} (Pág. ${idx + 1}/$total)" else attachment.label
                pages.add(ViewerPage(attachment = attachment, pageIndex = idx, displayTitle = title))
            }
        } else {
            pages.add(ViewerPage(attachment = attachment, pageIndex = 0, displayTitle = attachment.label))
        }
    }
    return pages
}

data class CardColorPreset(
    val id: String,
    val name: String,
    val startColor: Color,
    val endColor: Color,
    val accentColor: Color
)

object WalletPresets {
    val colors: List<CardColorPreset> = listOf(
        CardColorPreset("gov_blue", "Azul Gov", Color(0xFF071D41), Color(0xFF1351B4), Color(0xFFFFCD07)),
        CardColorPreset("cnh_green", "Verde CNH", Color(0xFF0D4F26), Color(0xFF1A8442), Color(0xFFFFCD07)),
        CardColorPreset("sky_blue", "Azul Celeste", Color(0xFF0B4A9E), Color(0xFF2278E6), Color(0xFF8CC5FF)),
        CardColorPreset("teal", "Turquesa SUS", Color(0xFF09585E), Color(0xFF118E96), Color(0xFF7CE8EE)),
        CardColorPreset("petrol", "Verde Petróleo", Color(0xFF133A3B), Color(0xFF236E70), Color(0xFF80DEDF)),
        CardColorPreset("navy", "Azul Marinho", Color(0xFF141E36), Color(0xFF2B4170), Color(0xFFFFCD07)),
        CardColorPreset("indigo", "Índigo", Color(0xFF312687), Color(0xFF5348C7), Color(0xFFA5B4FC)),
        CardColorPreset("crimson", "Bordô", Color(0xFF6B1426), Color(0xFFA8243E), Color(0xFFFCA5A5)),
        CardColorPreset("amber", "Dourado Escuro", Color(0xFF6E4306), Color(0xFFA86B0D), Color(0xFFFDE68A)),
        CardColorPreset("slate", "Grafite", Color(0xFF1F2937), Color(0xFF475569), Color(0xFFCBD5E1))
    )

    fun colorFor(id: String): CardColorPreset =
        colors.firstOrNull { it.id == id } ?: colors.first()

    data class IconOption(val key: String, val label: String, val icon: ImageVector)

    val icons: List<IconOption> = listOf(
        IconOption("badge", "Identidade", Icons.Rounded.Badge),
        IconOption("car", "Trânsito / Veículo", Icons.Rounded.DirectionsCar),
        IconOption("credit_card", "Cartão / CPF", Icons.Rounded.CreditCard),
        IconOption("hospital", "SUS / Saúde", Icons.Rounded.LocalHospital),
        IconOption("medical", "Plano / Vacina", Icons.Rounded.MedicalServices),
        IconOption("vote", "Eleitoral", Icons.Rounded.HowToVote),
        IconOption("work", "Trabalho / Funcional", Icons.Rounded.Work),
        IconOption("school", "Estudante / Diploma", Icons.Rounded.School),
        IconOption("flight", "Passaporte / Viagem", Icons.Rounded.Flight),
        IconOption("bank", "Institucional", Icons.Rounded.AccountBalance),
        IconOption("shield", "Segurança / Porte", Icons.Rounded.Shield),
        IconOption("folder", "Documento", Icons.Rounded.FolderShared),
        IconOption("doc", "Comprovante", Icons.Rounded.Description),
        IconOption("star", "Especial", Icons.Rounded.Star)
    )

    fun iconFor(key: String): ImageVector =
        icons.firstOrNull { it.key == key }?.icon ?: Icons.Rounded.Badge
}

fun maskDocumentNumber(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.length <= 4) return "••••"
    val visibleTail = trimmed.takeLast(4)
    return "•••• •••• $visibleTail"
}
