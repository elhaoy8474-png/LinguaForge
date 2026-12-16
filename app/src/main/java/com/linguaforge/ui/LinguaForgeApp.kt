package com.linguaforge.ui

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
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun LinguaForgeApp() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.End
    ) {
        Text(
            text = "LinguaForge",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.End
        )
        Text(
            text = "تعلّم لغة جديدة، خطوة كل يوم",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.End
        )
        Spacer(Modifier.height(24.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        ) {
            Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.End) {
                Text("مسارك الحالي", style = MaterialTheme.typography.titleMedium)
                Text("🇷🇺 الروسية • المستوى A0", style = MaterialTheme.typography.headlineSmall)
                Text("سنبدأ بالحروف والتعارف، ثم الطعام والتسوق والتنقل.")
                Spacer(Modifier.height(12.dp))
                Button(onClick = { }) {
                    Text("ابدأ التعلّم")
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SummaryCard("0", "أيام متتالية", Modifier.weight(1f))
            SummaryCard("0 XP", "نقاط الخبرة", Modifier.weight(1f))
        }
        Spacer(Modifier.height(16.dp))
        Text(
            "خطة اليوم",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.End
        )
        Spacer(Modifier.height(8.dp))
        HomeAction("📚", "تابع الدرس", "ابدأ من الحروف الروسية")
        HomeAction("🔁", "مراجعة الكلمات", "راجع الكلمات المستحقة")
        HomeAction("🎯", "التحدي اليومي", "خمسة أسئلة ومكافأة مضاعفة")
        HomeAction("🗂️", "بنك الكلمات", "استكشف ما تعلمته")
    }
}

@Composable
private fun SummaryCard(value: String, label: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.End) {
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun HomeAction(icon: String, title: String, subtitle: String) {
    Card(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall)
            }
            Text(icon, modifier = Modifier.padding(start = 12.dp))
        }
    }
}
