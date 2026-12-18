package com.linguaforge.ui.packs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.linguaforge.core.packs.PackManager
import com.linguaforge.core.packs.PackReference

/**
 * Extensions: add a repository, install a lesson pack, enable or disable it, remove it.
 * Everything here is a deliberate tap; nothing downloads on its own.
 */
@Composable
fun ExtensionsScreen(
    state: PackManager.PackUiState,
    onAddRepository: (String) -> Unit,
    onRemoveRepository: (String) -> Unit,
    onInstall: (PackReference) -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onRemove: (String) -> Unit,
    onBack: () -> Unit
) {
    var url by rememberSaveable { mutableStateOf("") }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("رجوع") }
            Spacer(Modifier.height(4.dp))
            Text("الإضافات", style = MaterialTheme.typography.headlineSmall)
        }
        Text(
            "حزم الدروس تُضاف من مستودع مثل مستودعات البث: رابط JSON فيه قائمة الحزم. " +
                "الحزمة بيانات فقط — دروس وكلمات وحروف — ولا تشغّل أي كود ولا تصل إلى تقدمك.",
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("رابط المستودع (https://…)") },
            singleLine = true
        )
        Spacer(Modifier.height(6.dp))
        Button(
            onClick = { onAddRepository(url); url = "" },
            enabled = url.isNotBlank() && state.busy == null
        ) { Text("أضف مستودعاً") }

        state.message?.let { message ->
            Spacer(Modifier.height(8.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodySmall,
                color = if (state.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
            )
        }
        state.busy?.let { busy ->
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.height(16.dp), strokeWidth = 2.dp)
                Spacer(Modifier.height(8.dp))
                Text(busy, style = MaterialTheme.typography.bodySmall)
            }
        }

        if (state.repositories.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text("المستودعات", style = MaterialTheme.typography.titleMedium)
            state.repositories.forEach { repo ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(repo, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    TextButton(onClick = { onRemoveRepository(repo) }) { Text("إزالة") }
                }
            }
        }

        if (state.catalog.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text("حزم في المستودعات", style = MaterialTheme.typography.titleMedium)
            state.catalog.forEach { reference ->
                val installed = state.installed.any { it.pack.id == reference.id }
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(reference.name.ifBlank { reference.id }, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "اللغة: ${reference.language.ifBlank { "غير محددة" }} · الإصدار ${reference.version.ifBlank { "غير محدد" }}",
                            style = MaterialTheme.typography.labelSmall
                        )
                        if (installed) {
                            Text("مثبّتة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        } else {
                            TextButton(onClick = { onInstall(reference) }, enabled = state.busy == null) {
                                Text("تثبيت")
                            }
                        }
                    }
                }
            }
        }

        if (state.installed.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Text("حزم مثبتة", style = MaterialTheme.typography.titleMedium)
            state.installed.forEach { item ->
                Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        Text(item.pack.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "${item.pack.lessons.size} دروس · ${item.pack.words.size} كلمة · ${item.pack.language}",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { onToggle(item.pack.id, !item.enabled) }) {
                                Text(if (item.enabled) "تعطيل" else "تشغيل")
                            }
                            TextButton(onClick = { onRemove(item.pack.id) }) { Text("حذف") }
                        }
                        Text(
                            if (item.enabled) "مفعّلة — دروسها ظاهرة في المسار."
                            else "معطّلة — لا تظهر دروسها، وتقدمك في المحتوى المدمج كما هو.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
