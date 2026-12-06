package io.onehome.launcher

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.Text
import androidx.compose.material.TextField
import androidx.compose.material.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun AppLibraryScreen(
    apps: List<LauncherApp>,
    loading: Boolean,
    onLaunch: (LauncherApp) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by rememberSaveable { mutableStateOf("") }
    val filteredApps = remember(apps, query) {
        apps.filter { it.title.contains(query.trim(), ignoreCase = true) }
    }

    Column(modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        Text("Library", color = Color.White, fontSize = 30.sp, modifier = Modifier.padding(top = 28.dp, bottom = 16.dp))
        TextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Search apps") },
            colors = TextFieldDefaults.textFieldColors(
                textColor = Color.White,
                cursorColor = Color.White,
                focusedLabelColor = Color.White.copy(.86f),
                unfocusedLabelColor = Color.White.copy(.68f),
                focusedIndicatorColor = Color.White.copy(.8f),
                unfocusedIndicatorColor = Color.White.copy(.4f),
                backgroundColor = Color(0x44343A40)
            )
        )
        when {
            loading -> Text("Loading installed apps…", color = Color.White.copy(.8f), modifier = Modifier.padding(top = 20.dp))
            filteredApps.isEmpty() -> Text(
                if (query.isBlank()) "No launchable apps were found." else "No apps match “$query”.",
                color = Color.White.copy(.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 32.dp)
            )
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 96.dp),
                modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 16.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredApps, key = { it.packageName + it.className }) { app ->
                    AppIcon(app, onClick = { onLaunch(app) }, compact = false)
                }
            }
        }
    }
}
