package com.example

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    SocialGeneratorScreen(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun SocialGeneratorScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    // Bento spec color variables
    val bentoBg = Color(0xFFFEF7FF)
    val bentoOnBg = Color(0xFF1D1B20)
    val bentoPrimary = Color(0xFF6750A4)
    val bentoSecondaryContainer = Color(0xFFE8DEF8)
    val bentoOnSecondaryContainer = Color(0xFF21005D)
    val bentoOutline = Color(0xFFCAC4D0)
    val bentoInputBg = Color(0xFFF3EDF7)

    // Account Connect Dialog visibility
    uiState.activeConnectingAccount?.let { platform ->
        ConnectAccountDialog(
            platform = platform,
            onDismiss = { viewModel.openConnectDialog(null) },
            onConnect = { industry ->
                viewModel.connectAccount(platform, industry)
                Toast.makeText(context, "$platform successfully connected!", Toast.LENGTH_SHORT).show()
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(bentoBg)
            .padding(horizontal = 16.dp)
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        // App Logo & Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            Column {
                Text(
                    text = "AI ENGINE",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    ),
                    color = bentoPrimary
                )
                Text(
                    text = "OmniDraft",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp
                    ),
                    color = bentoOnBg
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(bentoSecondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Face,
                    contentDescription = "App Logo Robot",
                    tint = bentoOnSecondaryContainer,
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Security Warning (Required by secrets and credentials guideline checks)
        if (uiState.showSecurityWarning) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
                    .shadow(1.dp, RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.9f)
                ),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = "Security Alert",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Security Warning",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        IconButton(
                            onClick = { viewModel.dismissWarning() },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Dismiss",
                                tint = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Security Warning: I have included your API keys in the generated APK file for this prototype. Please be aware that Android APKs can be easily decompiled, and these keys can be extracted by anyone who has access to the file. Do not share this APK file publicly or with unauthorized individuals to prevent potential misuse.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        // Main User Input Box styled as a borderless Bento cell
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(1.dp, RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            ),
            border = androidx.compose.foundation.BorderStroke(1.dp, bentoOutline.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                Text(
                    text = "What's your post idea?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = bentoOnBg
                )
                Spacer(modifier = Modifier.height(10.dp))
                
                OutlinedTextField(
                    value = uiState.ideaText,
                    onValueChange = { viewModel.updateIdea(it) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(115.dp)
                        .testTag("post_idea_input"),
                    placeholder = {
                        Text(
                            text = "e.g., Designing sustainable architecture with raw clays & passive cooling loops layout...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = bentoOnBg.copy(alpha = 0.4f)
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = bentoInputBg,
                        unfocusedContainerColor = bentoInputBg,
                        focusedBorderColor = bentoPrimary,
                        unfocusedBorderColor = Color.Transparent,
                        cursorColor = bentoPrimary,
                        focusedTextColor = bentoOnBg,
                        unfocusedTextColor = bentoOnBg
                    ),
                    maxLines = 4
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Tone Selector Heading
                Text(
                    text = "Brand Tone",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = bentoOnBg
                )
                Spacer(modifier = Modifier.height(10.dp))

                // Custom Tones Row with absolute Bento design specifications
                val tones = listOf(
                    "Professional" to "💼",
                    "Witty" to "🎭",
                    "Urgent" to "🚨"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tones.forEach { (tone, emoji) ->
                        val isSelected = uiState.selectedTone == tone
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) bentoPrimary
                                    else bentoSecondaryContainer
                                )
                                .clickable { viewModel.selectTone(tone) }
                                .testTag("tone_chip_$tone"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(text = emoji, fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = tone,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = if (isSelected) Color.White else bentoOnBg
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Generate Content Button
                Button(
                    onClick = { viewModel.generateContent() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("generate_button"),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = bentoPrimary,
                        contentColor = Color.White
                    ),
                    enabled = !uiState.isLoading
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = "Spark Icon"
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Regenerate All Posts",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ------------------ CHANNEL CONNECTORS AND INTRO ------------------
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(1.dp, RoundedCornerShape(24.dp))
                .padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(
                containerColor = Color.White
            ),
            border = androidx.compose.foundation.BorderStroke(1.dp, bentoOutline.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Channels Icon",
                            tint = bentoPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Channel Integrations",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = bentoOnBg
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(bentoSecondaryContainer)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "API ACTIVE",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = bentoOnSecondaryContainer,
                            fontSize = 8.sp
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Establish direct COUPLED STREAMS to ingest live telemetry performance (e.g., engagement levels, viral layouts) that autonomously sculpt your subsequent OmniDraft outlines.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray,
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Draw Channel List
                uiState.connectedAccounts.forEach { acc ->
                    BentoChannelRowItem(
                        account = acc,
                        onConnectClick = { viewModel.openConnectDialog(acc.platform) },
                        onDisconnectClick = { viewModel.disconnectAccount(acc.platform) }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }

        // Error Banner
        if (uiState.error != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Error icon info",
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = uiState.error ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        // Output Display Bento Grid Area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                uiState.postsResult != null -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "OmniDraft Generated Bento",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = bentoPrimary,
                            modifier = Modifier.padding(start = 4.dp, top = 8.dp)
                        )

                        // 1. LinkedIn double-width Bento Tile
                        BentoLinkedInCard(
                            post = uiState.postsResult!!.linkedin,
                            onShare = { sharePost(context, "LinkedIn", uiState.postsResult!!.linkedin.text) },
                            onCopy = {
                                clipboardManager.setText(AnnotatedString(uiState.postsResult!!.linkedin.text))
                                Toast.makeText(context, "LinkedIn draft copied!", Toast.LENGTH_SHORT).show()
                            },
                            onRegenerate = { instructionText, regenImage ->
                                viewModel.regeneratePlatformPost("LinkedIn", instructionText, regenImage)
                            }
                        )

                        // 2. Asymmetric Bento row (Twitter/X & Youtube left, Instagram right)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1.2f),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Twitter Card
                                BentoTwitterCard(
                                    post = uiState.postsResult!!.twitter,
                                    onShare = { sharePost(context, "Twitter / X", uiState.postsResult!!.twitter.text) },
                                    onCopy = {
                                        clipboardManager.setText(AnnotatedString(uiState.postsResult!!.twitter.text))
                                        Toast.makeText(context, "Twitter draft copied!", Toast.LENGTH_SHORT).show()
                                    },
                                    onRegenerate = { instructionText, regenImage ->
                                        viewModel.regeneratePlatformPost("Twitter / X", instructionText, regenImage)
                                    }
                                )

                                // Youtube Shorts dynamically generated card
                                BentoYouTubeShortsCard(
                                    post = uiState.postsResult!!.youtube,
                                    onShare = { sharePost(context, "YouTube Script", uiState.postsResult!!.youtube.text) },
                                    onCopy = {
                                        clipboardManager.setText(AnnotatedString(uiState.postsResult!!.youtube.text))
                                        Toast.makeText(context, "YouTube draft script copied!", Toast.LENGTH_SHORT).show()
                                    },
                                    onRegenerate = { instructionText, regenImage ->
                                        viewModel.regeneratePlatformPost("YouTube", instructionText, regenImage)
                                    }
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Instagram Card
                                BentoInstagramCard(
                                    post = uiState.postsResult!!.instagram,
                                    onShare = { sharePost(context, "Instagram", uiState.postsResult!!.instagram.text) },
                                    onCopy = {
                                        clipboardManager.setText(AnnotatedString(uiState.postsResult!!.instagram.text))
                                        Toast.makeText(context, "Instagram draft copied!", Toast.LENGTH_SHORT).show()
                                    },
                                    onRegenerate = { instructionText, regenImage ->
                                        viewModel.regeneratePlatformPost("Instagram", instructionText, regenImage)
                                    }
                                )
                            }
                        }

                        // Bottom brand indicator
                        Text(
                            text = "SYNCED WITH YOUR CLOUD ACCOUNTS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.5.sp
                            ),
                            color = bentoOnBg.copy(alpha = 0.4f),
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(top = 16.dp)
                        )
                    }
                }
                !uiState.isLoading -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        InstructionBoard()
                        BentoEmptyStateGroup()
                    }
                }
            }
        }
    }
}

@Composable
fun BentoChannelRowItem(
    account: ConnectedAccount,
    onConnectClick: () -> Unit,
    onDisconnectClick: () -> Unit
) {
    val platformColor = when (account.platform) {
        "LinkedIn" -> Color(0xFF0077B5)
        "Twitter / X" -> Color(0xFF1D1B20)
        "YouTube" -> Color(0xFFFF0000)
        "Instagram" -> Color(0xFFE1306C)
        else -> Color.Gray
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (account.isConnected) platformColor.copy(alpha = 0.04f) else Color(0xFFF3EDF7).copy(alpha = 0.4f))
            .border(
                width = 1.dp,
                color = if (account.isConnected) platformColor.copy(alpha = 0.3f) else Color(0xFFCAC4D0).copy(alpha = 0.2f),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (account.isConnected) Color(0xFF4CAF50) else Color.Gray)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = account.platform,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF1D1B20)
                    )
                }

                if (account.isConnected) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column {
                            Text("ENGAGED", style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, fontWeight = FontWeight.Bold), color = Color.Gray)
                            Text(account.engagementRate, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black), color = platformColor)
                        }
                        Column {
                            Text("REACH", style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, fontWeight = FontWeight.Bold), color = Color.Gray)
                            Text(account.reachCount, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = Color.DarkGray)
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Column {
                        Text("PEAK CONTENT STYLE", style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp, fontWeight = FontWeight.Bold), color = Color.Gray)
                        Text(account.topPostStyle, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 9.sp), color = Color(0xFF1D1B20))
                    }
                } else {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                         text = "Telemetry stream silent. Optimization context unavailable.",
                         style = MaterialTheme.typography.labelSmall,
                         color = Color.Gray,
                         fontSize = 10.sp
                    )
                }
            }

            if (account.isConnected) {
                TextButton(
                    onClick = onDisconnectClick,
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFB3261E)),
                    modifier = Modifier.align(Alignment.CenterVertically)
                ) {
                    Text("Disconnect", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                }
            } else {
                Button(
                    onClick = onConnectClick,
                    colors = ButtonDefaults.buttonColors(containerColor = platformColor),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .align(Alignment.CenterVertically)
                ) {
                    Text("Connect", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectAccountDialog(
    platform: String,
    onDismiss: () -> Unit,
    onConnect: (industry: String) -> Unit
) {
    var industry by remember { mutableStateOf("Tech") }
    var devToken by remember { mutableStateOf("") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Connect to $platform",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Coupling directly via OAuth scopes or API Bearer tokens extracts core creator metadata to focus localized writing models.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
                
                OutlinedTextField(
                    value = devToken,
                    onValueChange = { devToken = it },
                    label = { Text("Client ID / Bearer Key") },
                    placeholder = { Text("sk_live_...") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF6750A4),
                        cursorColor = Color(0xFF6750A4)
                    )
                )

                Text(
                    text = "Select Primary Content Subdomain",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("Tech", "Design", "Retail", "Finance").forEach { ind ->
                        val isSel = industry == ind
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(
                                    if (isSel) Color(0xFF6750A4)
                                    else Color(0xFFE8DEF8)
                                )
                                .clickable { industry = ind }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ind,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isSel) Color.White else Color(0xFF21005D),
                                fontSize = 9.sp
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConnect(industry) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4))
            ) {
                Text("Ingest Channel Insights", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color(0xFF6750A4))
            }
        }
    )
}

@Composable
fun VariationControls(
    post: SocialPost,
    onRegenerate: (instruction: String, regenerateImage: Boolean) -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }
    var selectedVariationKind by remember { mutableStateOf("more formal tone") }
    var shouldRegenerateImage by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFF3EDF7).copy(alpha = 0.5f))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { isExpanded = !isExpanded },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Regen",
                    tint = Color(0xFF6750A4),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Regenerate Variant",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF6750A4)
                )
            }
            Icon(
                imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = if (isExpanded) "Collapse" else "Expand",
                tint = Color(0xFF6750A4),
                modifier = Modifier.size(16.dp)
            )
        }

        if (isExpanded) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Alternative Tone / Format",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF1D1B20).copy(alpha = 0.6f)
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "More Formal" to "more formal tone",
                    "More Casual" to "more casual friendly tone"
                ).forEach { (label, instr) ->
                    val isChipSelected = selectedVariationKind == instr
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(
                                if (isChipSelected) Color(0xFF6750A4)
                                else Color(0xFFE8DEF8)
                            )
                            .clickable { selectedVariationKind = instr }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isChipSelected) Color.White else Color(0xFF21005D),
                            fontSize = 10.sp
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "More Humorous" to "more humorous and witty tone",
                    "Slightly Different Idea" to "a slightly different formatted version of the same core idea"
                ).forEach { (label, instr) ->
                    val isChipSelected = selectedVariationKind == instr
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(
                                if (isChipSelected) Color(0xFF6750A4)
                                else Color(0xFFE8DEF8)
                            )
                            .clickable { selectedVariationKind = instr }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isChipSelected) Color.White else Color(0xFF21005D),
                            fontSize = 10.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Checkbox to also regenerate image asset with minimum Touch Target size of 48dp
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { shouldRegenerateImage = !shouldRegenerateImage }
                    .padding(vertical = 4.dp)
            ) {
                Checkbox(
                    checked = shouldRegenerateImage,
                    onCheckedChange = { shouldRegenerateImage = it },
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Regenerate matching canvas graphic",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF1D1B20)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (!post.imageError.isNullOrEmpty()) {
                Text(
                    text = post.imageError ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }

            // Apply Button
            Button(
                onClick = { onRegenerate(selectedVariationKind, shouldRegenerateImage) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "Refining Post...",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
            }
        }
    }
}

@Composable
fun BentoLinkedInCard(
    post: SocialPost,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onRegenerate: (instruction: String, regenerateImage: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(24.dp)),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCAC4D0)),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Header row with logo and actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF0077B5)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "in",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "LinkedIn Draft",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color(0xFF1D1B20)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Copy text",
                            tint = Color(0xFF49454F),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share",
                            tint = Color(0xFF49454F),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Body text
            SelectionContainer {
                Text(
                    text = post.text,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 20.sp,
                    color = Color(0xFF1D1B20),
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Media canvas Block
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFF3EDF7)),
                contentAlignment = Alignment.Center
            ) {
                ImageContainer(post = post, aspectRatio = 16f/9f, fallbackBg = Color(0xFF0077B5))
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Footer tags
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFF3EDF7))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "16:9 Landscape Aspect",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF49454F),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                
                Text(
                    text = "${post.text.length} chars",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF49454F).copy(alpha = 0.6f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            VariationControls(post = post, onRegenerate = onRegenerate)
        }
    }
}

@Composable
fun BentoTwitterCard(
    post: SocialPost,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onRegenerate: (instruction: String, regenerateImage: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(24.dp)),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF1D1B20)
        ),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "X",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Twitter / X",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
                
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Copy text",
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share",
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Body text
            SelectionContainer {
                Text(
                    text = post.text,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    lineHeight = 16.sp,
                    color = Color.White,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Small 16:9 Image block
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.05f)),
                contentAlignment = Alignment.Center
            ) {
                ImageContainer(post = post, aspectRatio = 16f/9f, fallbackBg = Color(0xFF14171A))
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Character count text at footer
            Text(
                text = "${post.text.length} / 280 chars",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 9.sp
            )

            Spacer(modifier = Modifier.height(12.dp))
            VariationControls(post = post, onRegenerate = onRegenerate)
        }
    }
}

@Composable
fun BentoInstagramCard(
    post: SocialPost,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onRegenerate: (instruction: String, regenerateImage: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(24.dp)),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFFFF1F1)
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFDAD6)),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFFF91A75), Color(0xFF6228D7))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "📷",
                            color = Color.White,
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Instagram",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF410002)
                    )
                }
                
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Copy text",
                            tint = Color(0xFF410002),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share",
                            tint = Color(0xFF410002),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Square Image frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.6f))
                    .border(
                        width = 1.dp,
                        color = Color(0xFFFFB4AB),
                        shape = RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                ImageContainer(post = post, aspectRatio = 1f, fallbackBg = Color(0xFFE1306C))
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Body text with caption styling
            SelectionContainer {
                Text(
                    text = post.text,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.sp),
                    color = Color(0xFF410002),
                    maxLines = 10,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Cute small tags in Instagram style
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val tagStyle = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFF5449)
                )
                Text(text = "#marketing", style = tagStyle)
                Text(text = "#aesthetic", style = tagStyle)
                Text(text = "#socialcraft", style = tagStyle)
            }

            Spacer(modifier = Modifier.height(12.dp))
            VariationControls(post = post, onRegenerate = onRegenerate)
        }
    }
}

@Composable
fun BentoYouTubeShortsCard(
    post: SocialPost,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onRegenerate: (instruction: String, regenerateImage: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(1.dp, RoundedCornerShape(24.dp)),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFD3E3FD)
        ),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF001D35).copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play Button",
                            tint = Color(0xFF001D35),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "YouTube Shorts",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF001D35)
                    )
                }
                
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Copy text",
                            tint = Color(0xFF001D35),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share",
                            tint = Color(0xFF001D35),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Cover/Thumbnail block portrait
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(9f / 16f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF001D35).copy(alpha = 0.05f)),
                contentAlignment = Alignment.Center
            ) {
                ImageContainer(post = post, aspectRatio = 9f/16f, fallbackBg = Color(0xFFFF0000))
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Body text description
            SelectionContainer {
                Text(
                    text = post.text,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 15.sp),
                    color = Color(0xFF001D35),
                    maxLines = 10,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            VariationControls(post = post, onRegenerate = onRegenerate)
        }
    }
}

@Composable
fun ImageContainer(
    post: SocialPost,
    aspectRatio: Float,
    fallbackBg: Color
) {
    val gradient = Brush.verticalGradient(
        listOf(fallbackBg, fallbackBg.copy(alpha = 0.8f))
    )

    when {
        post.isImageLoading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(shimmerBrush()),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = fallbackBg,
                    strokeWidth = 2.dp
                )
            }
        }
        post.generatedImage != null -> {
            Image(
                bitmap = post.generatedImage!!.asImageBitmap(),
                contentDescription = "Generated asset",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
        else -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(gradient)
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = post.imagePrompt,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, lineHeight = 11.sp),
                        color = Color.White.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BentoEmptyStateGroup() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // LinkedIn empty tile
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCAC4D0).copy(alpha = 0.5f)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF0077B5).copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("in", color = Color(0xFF0077B5), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("LinkedIn Draft Slot", fontWeight = FontWeight.SemiBold, color = Color(0xFF1D1B20).copy(alpha = 0.6f), fontSize = 12.sp)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF3EDF7).copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Awaiting primary professional copy...", color = Color(0xFF1D1B20).copy(alpha = 0.4f), fontSize = 11.sp)
                }
            }
        }

        // Asymmetric Row of empty tiles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Twitter empty tile (Dark)
            Card(
                modifier = Modifier.weight(1.2f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1B20).copy(alpha = 0.9f)),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.White.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("X", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Twitter / X Slot", fontWeight = FontWeight.SemiBold, color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp)
                    }
                    Spacer(modifier = Modifier.height(30.dp))
                    Text("Short & punchy outline...", color = Color.White.copy(alpha = 0.4f), fontSize = 10.sp)
                    Spacer(modifier = Modifier.height(30.dp))
                }
            }

            // Instagram empty tile (Rose Warm)
            Card(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF1F1).copy(alpha = 0.7f)),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFDAD6).copy(alpha = 0.5f)),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("📸", fontSize = 12.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Instagram Slot", fontWeight = FontWeight.SemiBold, color = Color(0xFF410002).copy(alpha = 0.6f), fontSize = 10.sp)
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.4f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("1:1 Canvas Placeholder", color = Color(0xFF410002).copy(alpha = 0.4f), fontSize = 8.sp, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
fun InstructionBoard() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFE8DEF8)
        ),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = Color(0xFF21005D),
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Multi-Channel Content Suite",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF21005D)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Input any general idea, couple client tokens to synchronize metric profiles, and spawn high-performing copies for LinkedIn, Twitter, Instagram, and YouTube Shorts simultaneously!",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF21005D).copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                lineHeight = 22.sp
            )
        }
    }
}

@Composable
fun shimmerBrush(): Brush {
    val shimmerColors = listOf(
        Color.LightGray.copy(alpha = 0.6f),
        Color.LightGray.copy(alpha = 0.2f),
        Color.LightGray.copy(alpha = 0.6f)
    )

    val transition = rememberInfiniteTransition(label = "shimmer")
    val translateAnimByValue = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_offset"
    )

    return Brush.linearGradient(
        colors = shimmerColors,
        start = androidx.compose.ui.geometry.Offset(10f, 10f),
        end = androidx.compose.ui.geometry.Offset(translateAnimByValue.value, translateAnimByValue.value)
    )
}

fun sharePost(context: Context, platform: String, content: String) {
    val intent = Intent().apply {
        action = Intent.ACTION_SEND
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, content)
    }
    context.startActivity(Intent.createChooser(intent, "Publish $platform Post"))
}
