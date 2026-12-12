package com.leomir.minhacarteira.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.leomir.minhacarteira.data.AttachmentType
import com.leomir.minhacarteira.data.WalletDocument
import com.leomir.minhacarteira.data.WalletPresets
import com.leomir.minhacarteira.data.expandViewerPages
import com.leomir.minhacarteira.data.maskDocumentNumber

@Composable
fun WalletDocumentCard(
    document: WalletDocument,
    hideNumbers: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: (() -> Unit)? = null,
    onCopyNumber: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val preset = WalletPresets.colorFor(document.colorPresetId)
    val iconVector = WalletPresets.iconFor(document.iconKey)
    val totalPages = document.expandViewerPages().size
    val hasPdf = document.attachments.any { it.type == AttachmentType.PDF }
    val hasImage = document.attachments.any { it.type == AttachmentType.IMAGE }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 4.dp,
        color = preset.startColor
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(preset.startColor, preset.endColor)
                    )
                )
        ) {
            // Subtle institutional watermark geometry
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f),
                    radius = size.height * 0.85f,
                    center = Offset(size.width * 0.92f, size.height * 0.15f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.04f),
                    radius = size.height * 0.6f,
                    center = Offset(size.width * 0.12f, size.height * 1.05f)
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                // Institutional top accent stripe
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    preset.accentColor,
                                    Color(0xFF168821),
                                    preset.accentColor.copy(alpha = 0.5f)
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp)
                ) {
                    // Header row: icon + title/subtitle + favorite star
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = iconVector,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = document.title.ifBlank { document.category.displayName },
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val sub = document.subtitle.ifBlank {
                                document.issuer.ifBlank { document.category.shortLabel }
                            }
                            Text(
                                text = sub,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.80f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (onToggleFavorite != null) {
                            IconButton(
                                onClick = onToggleFavorite,
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = if (document.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = if (document.isFavorite) "Remover dos favoritos" else "Fixar no topo",
                                    tint = if (document.isFavorite) Color(0xFFFFCD07) else Color.White.copy(alpha = 0.72f),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Holder name & Number row
                    if (document.holderName.isNotBlank()) {
                        Text(
                            text = document.holderName.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                letterSpacing = 0.9.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (document.documentNumber.isNotBlank()) {
                            val shownNumber = if (hideNumbers) {
                                maskDocumentNumber(document.documentNumber)
                            } else {
                                document.documentNumber
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .clip(RoundedCornerShape(8.dp))
                                    .then(
                                        if (onCopyNumber != null) {
                                            Modifier.clickable { onCopyNumber(document.documentNumber) }
                                        } else Modifier
                                    )
                                    .padding(vertical = 2.dp)
                            ) {
                                Text(
                                    text = shownNumber,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.6.sp
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (onCopyNumber != null) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = "Copiar número",
                                        tint = Color.White.copy(alpha = 0.75f),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "Toque para abrir o documento",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Bottom metadata badges: attachment status + validity
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Offline file badge
                        val (badgeIcon, badgeText) = when {
                            totalPages == 0 -> Icons.Rounded.Description to "Cartão de dados"
                            hasPdf && !hasImage -> Icons.Rounded.PictureAsPdf to if (totalPages == 1) "PDF • 1 pág." else "PDF • $totalPages págs."
                            hasImage && !hasPdf -> Icons.Rounded.PhotoLibrary to if (totalPages == 1) "1 foto salva" else "$totalPages fotos salvas"
                            else -> Icons.Rounded.Description to "$totalPages páginas salvas"
                        }

                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = badgeIcon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }

                        if (document.expiryDate.isNotBlank()) {
                            Text(
                                text = "Val.: ${document.expiryDate}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        } else if (document.extraFields.isNotEmpty()) {
                            val firstExtra = document.extraFields.firstOrNull { it.value.isNotBlank() }
                            if (firstExtra != null) {
                                Text(
                                    text = "${firstExtra.label}: ${firstExtra.value}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
