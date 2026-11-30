package com.example.fictionary.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.fictionary.domain.AppLanguage
import com.example.fictionary.ui.i18n.LocalStrings
import com.example.fictionary.ui.theme.CoralPunch

const val BUG_REPORT_EMAIL = "insayt.info@gmail.com"

fun getAppVersionLabel(context: Context): String {
  return runCatching {
    val info = context.packageManager.getPackageInfo(context.packageName, 0)
    info.versionName ?: "1.0.0-beta.1"
  }.getOrDefault("1.0.0-beta.1")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportBugDialog(
  currentLanguage: AppLanguage,
  activeDecksCount: Int,
  activeWordCount: Int,
  onDismiss: () -> Unit,
) {
  val strings = LocalStrings.current
  val context = LocalContext.current
  val appVersion = remember(context) { getAppVersionLabel(context) }

  val categories = remember(strings) {
    listOf(
      strings.bugCatGameplay,
      strings.bugCatWifi,
      strings.bugCatWord,
      strings.bugCatCrash,
      strings.bugCatOther,
    )
  }

  var selectedCategoryIndex by remember { mutableIntStateOf(0) }
  var description by remember { mutableStateOf("") }

  val diagnosticsText = remember(appVersion, currentLanguage, activeDecksCount, activeWordCount) {
    buildString {
      appendLine("App: Fictionary Beta ($appVersion)")
      appendLine("Language: ${currentLanguage.nativeName} (${currentLanguage.code})")
      appendLine("Active decks: $activeDecksCount ($activeWordCount words)")
      appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
      append("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
    }
  }

  fun buildSubject(): String {
    val cat = categories.getOrElse(selectedCategoryIndex) { categories.first() }
    return "[Fictionary Beta Bug] $cat (v$appVersion)"
  }

  fun buildBody(): String {
    val cat = categories.getOrElse(selectedCategoryIndex) { categories.first() }
    val details = description.trim().ifEmpty { "(Describe what happened here)" }
    return buildString {
      appendLine("Category: $cat")
      appendLine()
      appendLine("What happened:")
      appendLine(details)
      appendLine()
      appendLine("--- Device Diagnostics ---")
      appendLine(diagnosticsText)
    }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Rounded.BugReport,
        contentDescription = null,
        tint = CoralPunch,
        modifier = Modifier.size(30.dp),
      )
    },
    title = {
      Text(
        text = strings.reportBugTitle,
        style = MaterialTheme.typography.headlineSmall,
      )
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = strings.reportBugIntro(BUG_REPORT_EMAIL),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text(
          text = strings.bugCategoryLabel,
          style = MaterialTheme.typography.labelLarge,
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          categories.forEachIndexed { index, label ->
            FilterChip(
              selected = selectedCategoryIndex == index,
              onClick = { selectedCategoryIndex = index },
              label = { Text(label) },
            )
          }
        }

        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text(strings.bugDescriptionLabel) },
          placeholder = { Text(strings.bugDescriptionPlaceholder) },
          minLines = 3,
          maxLines = 6,
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
        )

        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp)) {
            Text(
              text = strings.bugDiagnosticsLabel,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = diagnosticsText,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        OutlinedButton(
          onClick = {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val fullText = "To: $BUG_REPORT_EMAIL\nSubject: ${buildSubject()}\n\n${buildBody()}"
            clipboard.setPrimaryClip(ClipData.newPlainText("Fictionary Bug Report", fullText))
            Toast.makeText(context, strings.bugCopiedToast, Toast.LENGTH_SHORT).show()
          },
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(strings.copyBugReport)
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          launchBugReportEmail(
            context = context,
            subject = buildSubject(),
            body = buildBody(),
            chooserTitle = strings.reportBugTitle,
            fallbackToast = strings.bugCopiedToast,
          )
          onDismiss()
        },
        colors = ButtonDefaults.buttonColors(containerColor = CoralPunch),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.Send,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.size(6.dp))
        Text(strings.sendBugReport)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(strings.cancel)
      }
    },
  )
}

private fun launchBugReportEmail(
  context: Context,
  subject: String,
  body: String,
  chooserTitle: String,
  fallbackToast: String,
) {
  val mailtoUri = Uri.parse(
    "mailto:$BUG_REPORT_EMAIL?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}",
  )
  val emailIntent = Intent(Intent.ACTION_SENDTO, mailtoUri)
  val launchedEmail = runCatching {
    context.startActivity(emailIntent)
    true
  }.getOrDefault(false)

  if (!launchedEmail) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_EMAIL, arrayOf(BUG_REPORT_EMAIL))
      putExtra(Intent.EXTRA_SUBJECT, subject)
      putExtra(Intent.EXTRA_TEXT, body)
    }
    val launchedShare = runCatching {
      context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
      true
    }.getOrDefault(false)

    if (!launchedShare) {
      val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
      clipboard.setPrimaryClip(
        ClipData.newPlainText("Fictionary Bug Report", "To: $BUG_REPORT_EMAIL\nSubject: $subject\n\n$body"),
      )
      Toast.makeText(context, fallbackToast, Toast.LENGTH_LONG).show()
    }
  }
}
