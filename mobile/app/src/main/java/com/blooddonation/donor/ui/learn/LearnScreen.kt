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
import androidx.compose.ui.res.stringResource
import com.blooddonation.donor.R
import com.blooddonation.donor.ui.components.BrandTopBar
import com.blooddonation.donor.ui.guide.GuideContent
import com.blooddonation.donor.ui.theme.*

private data class Article(val title: String, val paragraphs: List<String>)

// General information only. The real rules come from the blood donation centre.
@Composable
private fun articles(): List<Article> = listOf(
    Article(
        stringResource(R.string.g2_art1_title),
        listOf(
            stringResource(R.string.g2_art1_p1), stringResource(R.string.g2_art1_p2),
            stringResource(R.string.g2_art1_p3), stringResource(R.string.g2_art1_p4),
        ),
    ),
    Article(
        stringResource(R.string.g2_art2_title),
        listOf(
            stringResource(R.string.g2_art2_p1), stringResource(R.string.g2_art2_p2),
            stringResource(R.string.g2_art2_p3), stringResource(R.string.g2_art2_p4),
        ),
    ),
    Article(
        stringResource(R.string.g2_art3_title),
        listOf(
            stringResource(R.string.g2_art3_p1), stringResource(R.string.g2_art3_p2),
            stringResource(R.string.g2_art3_p3), stringResource(R.string.g2_art3_p4),
        ),
    ),
    Article(
        stringResource(R.string.g2_art4_title),
        listOf(
            stringResource(R.string.g2_art4_p1), stringResource(R.string.g2_art4_p2), stringResource(R.string.g2_art4_p3),
        ),
    ),
    Article(
        stringResource(R.string.g2_art5_title),
        listOf(stringResource(R.string.g2_art5_p1), stringResource(R.string.g2_art5_p2)),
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
                    selected = tab == 0, onClick = { tab = 0 }, text = { Text(stringResource(R.string.menu_learn)) },
                    selectedContentColor = Crimson, unselectedContentColor = Muted,
                )
                Tab(
                    selected = tab == 1, onClick = { tab = 1 }, text = { Text(stringResource(R.string.g2_learn_tab_compat)) },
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
            Text(stringResource(R.string.g2_learn_heading), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
            Text(stringResource(R.string.g2_learn_tap), color = Muted)
        }
        Surface(color = Blush, shape = MaterialTheme.shapes.medium, border = BorderStroke(1.dp, Border)) {
            Text(
                stringResource(R.string.g2_learn_disclaimer),
                style = MaterialTheme.typography.bodySmall, color = DarkCrimson,
                modifier = Modifier.padding(12.dp),
            )
        }
        articles().forEach { ArticleCard(it) }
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
                    contentDescription = stringResource(if (expanded) R.string.g2_learn_collapse else R.string.g2_learn_expand), tint = Crimson,
                )
            }
            if (expanded) {
                article.paragraphs.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
        }
    }
}
