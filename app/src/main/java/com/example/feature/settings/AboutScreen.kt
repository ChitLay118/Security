package com.example.feature.settings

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.core.design.NovanexCard
import com.example.core.design.NovanexLogoMark
import com.example.core.design.NovanexTopBar
import com.example.ui.theme.LocalNovanexColors
import com.example.ui.theme.NovanexTextStyles

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val colors = LocalNovanexColors.current
    Scaffold(
        containerColor = colors.background,
        topBar = {
            NovanexTopBar(title = stringResource(R.string.about_title), onBack = onBack)
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 780.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    NovanexCard(elevated = true) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NovanexLogoMark(size = 52.dp)
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(stringResource(R.string.app_name), style = NovanexTextStyles.ScreenTitle, color = colors.textPrimary)
                                Text(stringResource(R.string.app_tagline), style = NovanexTextStyles.SmallMetadata, color = colors.accent)
                                Text("v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) • ${BuildConfig.APPLICATION_ID}", style = NovanexTextStyles.SmallMetadata, color = colors.textSecondary)
                            }
                        }
                    }
                }
                item {
                    NovanexCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(R.string.about_privacy_commitment),
                            style = NovanexTextStyles.Body,
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }
    }
}
