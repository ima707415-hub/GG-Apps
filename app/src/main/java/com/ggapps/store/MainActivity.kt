package com.ggapps.store

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.URL

private val Forest = Color(0xFF071C14)
private val SurfaceGreen = Color(0xFF102D20)
private val CardGreen = Color(0xFF123A28)
private val Accent = Color(0xFF8AFFB5)
private val Muted = Color(0xFFA7D7B8)
private val WhiteGreen = Color(0xFFE5FFEF)
private const val CATALOG_URL = "https://raw.githubusercontent.com/ima707415-hub/GG-Apps/main/catalog.json"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { GGAppsApp() }
    }
}

private data class AppEntry(
    val name: String,
    val category: String,
    val description: String,
    val icon: String,
    val downloads: String,
    val downloadUrl: String
)

private fun parseCatalog(json: String): List<AppEntry> {
    val array = JSONArray(json)
    return buildList {
        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            val url = item.optString("apkUrl")
            if (!url.startsWith("https://")) continue
            add(
                AppEntry(
                    name = item.optString("name", "Unnamed app"),
                    category = item.optString("category", "Other"),
                    description = item.optString("description", ""),
                    icon = item.optString("icon", "▣"),
                    downloads = item.optString("downloads", "—"),
                    downloadUrl = url
                )
            )
        }
    }
}

@Composable
private fun GGAppsApp() {
    var search by remember { mutableStateOf("") }
    var selectedTab by remember { mutableIntStateOf(0) }
    var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var catalogError by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        try {
            apps = withContext(Dispatchers.IO) {
                URL(CATALOG_URL).openStream().bufferedReader().use { parseCatalog(it.readText()) }
            }
            catalogError = false
        } catch (_: Exception) {
            catalogError = true
        } finally {
            loading = false
        }
    }

    val visibleApps = apps.filter {
        it.name.contains(search, ignoreCase = true) || it.category.contains(search, ignoreCase = true)
    }
    MaterialTheme(colorScheme = darkColorScheme(
        background = Forest, surface = SurfaceGreen, primary = Accent,
        onPrimary = Forest, onBackground = WhiteGreen, onSurface = WhiteGreen
    )) {
        Scaffold(
            containerColor = Forest,
            bottomBar = {
                NavigationBar(containerColor = SurfaceGreen, contentColor = Accent) {
                    val tabs = listOf(
                        Icons.Default.Home to "Home", Icons.Default.Search to "Explore",
                        Icons.Default.CloudUpload to "Publish", Icons.Default.Person to "Profile"
                    )
                    tabs.forEachIndexed { index, item ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            icon = { Icon(item.first, contentDescription = item.second) },
                            label = { Text(item.second) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Accent, selectedTextColor = Accent,
                                indicatorColor = CardGreen, unselectedIconColor = Muted,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        ) { padding ->
            when (selectedTab) {
                2 -> PublishScreen(Modifier.padding(padding))
                3 -> SimpleInfoScreen("Your profile", "Your published apps and downloads will appear here.", Modifier.padding(padding))
                else -> HomeScreen(
                    search, { search = it }, visibleApps, loading, catalogError,
                    Modifier.padding(padding)
                )
            }
        }
    }
}

@Composable
private fun HomeScreen(
    search: String,
    onSearchChange: (String) -> Unit,
    apps: List<AppEntry>,
    loading: Boolean,
    catalogError: Boolean,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).background(CardGreen, RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
                    Text("GG", color = Accent, fontSize = 19.sp, fontWeight = FontWeight.Black)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("GG Apps", color = WhiteGreen, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                    Text("COMMUNITY APP MARKET", color = Muted, fontSize = 9.sp, letterSpacing = 1.5.sp)
                }
                Icon(Icons.Default.NotificationsNone, contentDescription = "Notifications", tint = Muted)
            }
        }
        item {
            Column(Modifier.fillMaxWidth().background(SurfaceGreen, RoundedCornerShape(24.dp)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Discover something\nnew.", color = WhiteGreen, fontSize = 27.sp, lineHeight = 32.sp, fontWeight = FontWeight.Bold)
                Text("Independent apps. Shared freely.", color = Muted, fontSize = 14.sp)
                OutlinedTextField(
                    value = search, onValueChange = onSearchChange, modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search apps...", color = Muted) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Accent) },
                    singleLine = true, shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Accent, unfocusedBorderColor = CardGreen,
                        focusedTextColor = WhiteGreen, unfocusedTextColor = WhiteGreen, cursorColor = Accent
                    )
                )
            }
        }
        item { Text("Browse categories", color = WhiteGreen, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                CategoryChip("Games", Icons.Default.SportsEsports, Modifier.weight(1f))
                CategoryChip("Tools", Icons.Default.Build, Modifier.weight(1f))
                CategoryChip("Design", Icons.Default.Palette, Modifier.weight(1f))
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Fresh discoveries", color = WhiteGreen, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text("FREE", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (loading) item { Text("Loading app catalogue…", color = Muted) }
        else if (catalogError) item { Text("Could not load the catalogue. Check your internet connection and try again later.", color = Muted) }
        else if (apps.isEmpty()) item {
            Text(
                if (search.isBlank()) "No apps published yet. Add an APK to the GitHub catalogue to show it here."
                else "No apps found. Try another search.",
                color = Muted
            )
        }
        else items(apps) { AppCard(it) }
        item { Text("Made for curious minds • 777GDONLINE", color = Muted, fontSize = 11.sp) }
    }
}

@Composable
private fun CategoryChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Column(modifier.background(CardGreen, RoundedCornerShape(16.dp)).padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Icon(icon, contentDescription = null, tint = Accent)
        Text(label, color = WhiteGreen, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun AppCard(app: AppEntry) {
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth().background(SurfaceGreen, RoundedCornerShape(20.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(54.dp).background(CardGreen, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
            Text(app.icon, color = Accent, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(app.name, color = WhiteGreen, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(app.category + "  •  " + app.downloads + " downloads", color = Muted, fontSize = 10.sp)
            Text(app.description, color = Muted, fontSize = 11.sp, maxLines = 2)
        }
        Spacer(Modifier.width(8.dp))
        Button(
            onClick = { enqueueApkDownload(context, app) },
            colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Forest),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text("Download", fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private fun enqueueApkDownload(context: Context, app: AppEntry) {
    val safeName = app.name.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "app" }
    val request = DownloadManager.Request(Uri.parse(app.downloadUrl))
        .setTitle(app.name)
        .setDescription("Downloading from GG Apps")
        .setMimeType("application/vnd.android.package-archive")
        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "$safeName.apk")
        .setAllowedOverMetered(true)
        .setAllowedOverRoaming(false)
    val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    manager.enqueue(request)
}

@Composable
private fun PublishScreen(modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Publish an app", color = WhiteGreen, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text("Share your creation with the GG Apps community.", color = Muted)
        Column(Modifier.fillMaxWidth().background(SurfaceGreen, RoundedCornerShape(22.dp)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Default.CloudUpload, contentDescription = null, tint = Accent, modifier = Modifier.size(34.dp))
            Text("Manual publishing for now", color = WhiteGreen, fontWeight = FontWeight.Bold)
            Text("Upload your APK to a GitHub Release and add its download link to catalog.json in the GG Apps repository.", color = Muted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun SimpleInfoScreen(title: String, message: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, color = WhiteGreen, fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text(message, color = Muted)
    }
}
