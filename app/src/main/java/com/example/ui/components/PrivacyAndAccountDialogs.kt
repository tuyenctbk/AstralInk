package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.BorderGoldSubtle
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepCelestial
import com.example.ui.theme.IvoryInk
import com.example.ui.theme.LuminousAmber
import com.example.ui.theme.MutedStarlight
import com.example.ui.theme.ObsidianNight

/**
 * In-app Privacy Policy viewer matching Astral Ink's Obsidian & Champagne Gold aesthetic.
 * Works completely offline, respects system font scaling, and supports all 20 locales.
 */
@Composable
fun PrivacyPolicyDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepCelestial,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(20.dp))
                Text(
                    text = stringResource(R.string.privacy_policy_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = LuminousAmber
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = ObsidianNight.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, BorderGoldSubtle)
                ) {
                    Text(
                        text = stringResource(R.string.privacy_policy_summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = IvoryInk,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                PolicySection(
                    heading = stringResource(R.string.privacy_sec_data_title),
                    body = stringResource(R.string.privacy_sec_data_body)
                )
                PolicySection(
                    heading = stringResource(R.string.privacy_sec_ai_title),
                    body = stringResource(R.string.ai_privacy_notice)
                )
                PolicySection(
                    heading = stringResource(R.string.privacy_sec_permissions_title),
                    body = stringResource(R.string.privacy_sec_permissions_body)
                )
                PolicySection(
                    heading = stringResource(R.string.privacy_sec_deletion_title),
                    body = stringResource(R.string.privacy_sec_deletion_body)
                )

                HorizontalDivider(color = BorderGoldSubtle.copy(alpha = 0.45f))

                Text(
                    text = stringResource(R.string.disclaimer_short),
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedStarlight
                )
                Text(
                    text = "com.soloprono.astralink · tuyenctbk@gmail.com",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChampagneGold.copy(alpha = 0.85f)
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("privacy_policy_close_button")
            ) {
                Text(stringResource(R.string.action_close), color = LuminousAmber)
            }
        }
    )
}

@Composable
private fun PolicySection(heading: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = heading,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = ChampagneGold
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = IvoryInk.copy(alpha = 0.9f)
        )
    }
}

/**
 * Play Store compliant destructive confirmation dialog for permanently deleting the user's
 * Firebase Authentication account, Cloud Firestore records, and on-device caches/BYOK key.
 */
@Composable
fun DeleteAccountConfirmDialog(
    isDeleting: Boolean,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        containerColor = DeepCelestial,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteForever,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = stringResource(R.string.delete_account_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.delete_account_confirm_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryInk
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.delete_account_irreversible),
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedStarlight
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                enabled = !isDeleting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = ObsidianNight
                ),
                modifier = Modifier.testTag("confirm_delete_account_button")
            ) {
                if (isDeleting) {
                    CircularProgressIndicator(
                        color = ObsidianNight,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(stringResource(R.string.delete_account_confirm_cta))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDeleting,
                modifier = Modifier.testTag("cancel_delete_account_button")
            ) {
                Text(stringResource(R.string.action_cancel), color = IvoryInk)
            }
        }
    )
}
