package com.somatrem.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.somatrem.app.BuildConfig
import com.somatrem.app.R
import com.somatrem.app.data.model.AppLanguage
import com.somatrem.app.data.model.LocalAppStrings

private const val GITHUB_URL = "https://github.com/amsi72/SomaTrem"
private const val RELEASES_URL = "https://github.com/amsi72/SomaTrem/releases"
private const val PRIVACY_URL = "https://github.com/amsi72/SomaTrem/blob/main/PRIVACY.md"
private const val CONTACT_EMAIL = "amsi72@111072.xyz"

private data class OtherAppItem(
    val name: String,
    val description: String,
    val iconRes: Int,
    val downloadUrl: String
)

private val otherAmsi72Apps = listOf(
    OtherAppItem(
        name = "CalcFloat",
        description = "Calculadora flutuante com temas e fita de cálculos",
        iconRes = R.drawable.ic_other_app_calcfloat,
        downloadUrl = "https://github.com/amsi72/CalcFloat/releases/latest"
    ),
    OtherAppItem(
        name = "ClipFloat",
        description = "Área de transferência flutuante via Configurações Rápidas",
        iconRes = R.drawable.ic_other_app_clipfloat,
        downloadUrl = "https://github.com/amsi72/ClipFloat/releases/latest"
    ),
    OtherAppItem(
        name = "WiFiDB",
        description = "Cofre offline seguro de redes e senhas Wi-Fi",
        iconRes = R.drawable.ic_other_app_wifidb,
        downloadUrl = "https://github.com/amsi72/WiFiDB/releases/latest"
    ),
    OtherAppItem(
        name = "NotchKey",
        description = "Atalhos e gestos rápidos no recorte da câmera",
        iconRes = R.drawable.ic_other_app_notchkey,
        downloadUrl = "https://github.com/amsi72/NotchKey/releases/latest"
    ),
    OtherAppItem(
        name = "TraceX",
        description = "Suíte de diagnóstico de rede e utilitários",
        iconRes = R.drawable.ic_other_app_tracex,
        downloadUrl = "https://github.com/amsi72/TraceX/releases/latest"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    currentLanguage: AppLanguage,
    autoUpdateEnabled: Boolean,
    isCheckingUpdate: Boolean,
    onToggleAutoUpdate: (Boolean) -> Unit,
    onCheckUpdate: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenLanguagePicker: () -> Unit,
    onClose: () -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    var historyExpanded by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        topBar = {
            TopAppBar(
                title = { Text(s.aboutTitle, fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onClose) {
                        Icon(imageVector = Icons.Rounded.Close, contentDescription = s.close)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(10.dp))

                Image(
                    painter = painterResource(R.drawable.ic_about_logo),
                    contentDescription = "SomaTrem",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "SomaTrem",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = String.format(s.versionFormat, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(22.dp))

                AboutActionRow(
                    icon = Icons.Outlined.FavoriteBorder,
                    title = s.supportAppLabel,
                    onClick = onOpenSupport
                )
                AboutActionRow(
                    icon = Icons.Outlined.Language,
                    title = "${s.language}: ${currentLanguage.label}",
                    onClick = onOpenLanguagePicker
                )
                AboutActionRow(
                    icon = Icons.Outlined.Code,
                    title = s.githubLabel,
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_URL)))
                        }
                    }
                )
                AboutActionRow(
                    icon = Icons.Outlined.Email,
                    title = s.feedbackLabel,
                    onClick = {
                        val mailIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$CONTACT_EMAIL")).apply {
                            putExtra(Intent.EXTRA_SUBJECT, "SomaTrem v${BuildConfig.VERSION_NAME}")
                        }
                        runCatching { context.startActivity(mailIntent) }
                    }
                )
                AboutActionRow(
                    icon = Icons.Outlined.PrivacyTip,
                    title = s.privacyLabel,
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL)))
                        }
                    }
                )

                // Verificação automática de atualizações (padrão Amsi72)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = s.autoUpdateLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = autoUpdateEnabled,
                        onCheckedChange = onToggleAutoUpdate
                    )
                }

                AboutActionRow(
                    icon = Icons.Outlined.SystemUpdate,
                    title = if (isCheckingUpdate) s.checkingUpdateLabel else s.checkUpdateLabel,
                    onClick = {
                        if (!isCheckingUpdate) onCheckUpdate()
                    }
                )

                AboutActionRow(
                    icon = Icons.Outlined.Code,
                    title = s.releasesLabel,
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES_URL)))
                        }
                    }
                )

                HorizontalDivider(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { historyExpanded = !historyExpanded }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = s.versionHistoryLabel,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = if (historyExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AnimatedVisibility(visible = historyExpanded) {
                    Text(
                        text = s.changelogText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Seção "Conheça meus outros apps"
                Text(
                    text = "Conheça meus outros apps",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    otherAmsi72Apps.forEach { app ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = painterResource(app.iconRes),
                                    contentDescription = app.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = app.description,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(app.downloadUrl))
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(20.dp)
                                ) {
                                    Text("Baixar")
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))

                // Rodapé oficial AMSI72
                Image(
                    painter = painterResource(R.drawable.amsi72),
                    contentDescription = "Amsi72",
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "© 2026 Amsi72.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun AboutActionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
    }
}
