package com.blooddonation.donor.ui.learn

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blooddonation.donor.ui.components.BrandTopBar
import com.blooddonation.donor.ui.guide.GuideContent
import com.blooddonation.donor.ui.theme.*

private data class Article(val title: String, val paragraphs: List<String>)

// General information only. The real rules come from the blood donation centre.
private val ARTICLES = listOf(
    Article(
        "How a donation works",
        listOf(
            "1. Registration: you show an ID and answer a short health questionnaire.",
            "2. Quick check: the staff check things such as your temperature, pulse and hemoglobin.",
            "3. Donation: for whole blood, the collection itself usually takes about 10 minutes.",
            "4. Rest: you rest, drink something and eat a snack before leaving. The whole visit often takes around an hour.",
        ),
    ),
    Article(
        "Before you donate",
        listOf(
            "Drink plenty of water the day before and on the day.",
            "Eat a normal meal. Do not donate on an empty stomach.",
            "Sleep well the night before.",
            "Bring an ID, and tell the staff about any medication you take.",
        ),
    ),
    Article(
        "After you donate",
        listOf(
            "Rest for a few minutes and drink something before you leave.",
            "Keep the bandage on for the time the staff recommend.",
            "Avoid heavy exercise for the rest of the day.",
            "If you feel dizzy, sit or lie down. If it does not pass, ask the staff or a doctor.",
        ),
    ),
    Article(
        "Myths and facts",
        listOf(
            "Myth: donating makes you weak. Fact: most people feel fine. The fluid is usually replaced within a day and the red cells within a few weeks.",
            "Myth: it hurts a lot. Fact: you feel a quick pinch when the needle goes in.",
            "Myth: you can catch an illness by donating. Fact: sterile, single-use equipment is used for every donor.",
        ),
    ),
    Article(
        "When you may not be able to donate",
        listOf(
            "Some situations can delay or prevent a donation, for example being unwell, some medications, recent surgery, a recent tattoo or travel, pregnancy, or a low hemoglobin level.",
            "The rules are decided by the blood donation centre. Always answer the questionnaire honestly: it protects you and the patient.",
        ),
    ),
)

/** "Learn" tab: short articles about donating, and the blood compatibility guide. */
@Composable
fun LearnRoute() {
    var tab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(topBar = { BrandTopBar() }, containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            TabRow(selectedTabIndex = tab, containerColor = Color.White, contentColor = Crimson) {
                Tab(
                    selected = tab == 0, onClick = { tab = 0 }, text = { Text("Learn") },
                    selectedContentColor = Crimson, unselectedContentColor = Muted,
                )
                Tab(
                    selected = tab == 1, onClick = { tab = 1 }, text = { Text("Compatibility") },
                    selectedContentColor = Crimson, unselectedContentColor = Muted,
                )
            }
            if (tab == 0) LearnArticles() else GuideContent()
        }
    }
}

@Composable
private fun LearnArticles() {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Learn about donating", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
            Text("Tap a topic to read it.", color = Muted)
        }
        Surface(color = Blush, shape = MaterialTheme.shapes.medium, border = BorderStroke(1.dp, Border)) {
            Text(
                "General information only, not medical advice. Follow the instructions of your blood donation centre.",
                style = MaterialTheme.typography.bodySmall, color = DarkCrimson,
                modifier = Modifier.padding(12.dp),
            )
        }
        ARTICLES.forEach { ArticleCard(it) }
    }
}

@Composable
private fun ArticleCard(article: Article) {
    var expanded by rememberSaveable(article.title) { mutableStateOf(false) }
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, if (expanded) Crimson else Border),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.clickable { expanded = !expanded }.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    article.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse" else "Expand", tint = Crimson,
                )
            }
            if (expanded) {
                article.paragraphs.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}
