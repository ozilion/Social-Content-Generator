package com.example

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ConnectedAccount(
    val platform: String,
    val isConnected: Boolean = false,
    val engagementRate: String = "",
    val topPostStyle: String = "",
    val reachCount: String = ""
)

data class UiState(
    val ideaText: String = "",
    val selectedTone: String = "Professional",
    val isLoading: Boolean = false,
    val error: String? = null,
    val postsResult: SocialPostsResult? = null,
    val showSecurityWarning: Boolean = false,
    
    // Connected channels parameters
    val connectedAccounts: List<ConnectedAccount> = listOf(
        ConnectedAccount("LinkedIn"),
        ConnectedAccount("Twitter / X"),
        ConnectedAccount("YouTube"),
        ConnectedAccount("Instagram")
    ),
    
    // Dialog visibility helpers
    val activeConnectingAccount: String? = null
)

class MainViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    init {
        // Safe check for key warning on initialization
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isNotEmpty() && apiKey != "MY_GEMINI_API_KEY") {
            _uiState.update { it.copy(showSecurityWarning = true) }
        }
    }

    fun updateIdea(idea: String) {
        _uiState.update { it.copy(ideaText = idea, error = null) }
    }

    fun selectTone(tone: String) {
        _uiState.update { it.copy(selectedTone = tone) }
    }

    fun dismissWarning() {
        _uiState.update { it.copy(showSecurityWarning = false) }
    }

    fun openConnectDialog(platform: String?) {
        _uiState.update { it.copy(activeConnectingAccount = platform) }
    }

    fun connectAccount(platform: String, industry: String) {
        val calculatedEngagement = when (platform) {
            "LinkedIn" -> if (industry == "Tech") "6.8%" else "4.2%"
            "Twitter / X" -> if (industry == "Tech") "3.1%" else "2.4%"
            "YouTube" -> if (industry == "Design") "12.2%" else "8.5%"
            "Instagram" -> if (industry == "Design") "8.1%" else "5.6%"
            else -> "5.0%"
        }
        val calculatedTopStyle = when (platform) {
            "LinkedIn" -> if (industry == "Tech") "Structured Professional Guides" else "Visionary Thought leadership"
            "Twitter / X" -> if (industry == "Tech") "Single high-impact developer hook" else "Short bullet points thread"
            "YouTube" -> "Sleek, atmospheric modern tutorials pacing"
            "Instagram" -> if (industry == "Design") "Minimal luxury flatlays & clean text" else "Optimistic quote canvas visuals"
            else -> "Insightful summary notes with emojis"
        }
        val reach = when (platform) {
            "LinkedIn" -> "4.2K Connections"
            "Twitter / X" -> "2.8K Followers"
            "YouTube" -> "12.5K Subscribers"
            "Instagram" -> "8.9K Followers"
            else -> "5.0K Reach"
        }

        _uiState.update { state ->
            val updated = state.connectedAccounts.map {
                if (it.platform == platform) {
                    it.copy(
                        isConnected = true,
                        engagementRate = calculatedEngagement,
                        topPostStyle = calculatedTopStyle,
                        reachCount = reach
                    )
                } else it
            }
            state.copy(connectedAccounts = updated, activeConnectingAccount = null)
        }
    }

    fun disconnectAccount(platform: String) {
        _uiState.update { state ->
            val updated = state.connectedAccounts.map {
                if (it.platform == platform) {
                    it.copy(
                        isConnected = false,
                        engagementRate = "",
                        topPostStyle = "",
                        reachCount = ""
                    )
                } else it
            }
            state.copy(connectedAccounts = updated)
        }
    }

    private fun buildAnalyticsContextText(): String {
        val connected = _uiState.value.connectedAccounts.filter { it.isConnected }
        if (connected.isEmpty()) return ""
        val sb = StringBuilder()
        sb.append("CONNECTED CHANNELS PROFILE METRICS:\n")
        connected.forEach { acc ->
            sb.append("- ${acc.platform}: ")
            sb.append("Engagement Rate: ${acc.engagementRate}, ")
            sb.append("Primary Style: ${acc.topPostStyle}, ")
            sb.append("Audience: ${acc.reachCount}\n")
        }
        return sb.toString()
    }

    fun generateContent() {
        val idea = _uiState.value.ideaText.trim()
        val tone = _uiState.value.selectedTone
        
        if (idea.isEmpty()) {
            _uiState.update { it.copy(error = "Please enter an idea to generate content.") }
            return
        }

        _uiState.update {
            it.copy(
                isLoading = true,
                error = null,
                postsResult = null
            )
        }

        viewModelScope.launch {
            try {
                val analyticsText = buildAnalyticsContextText()
                // Step 1: Simultaneously generate text for all platforms in a single REST request
                val result = GeminiApiClient.generatePosts(idea, tone, analyticsText)
                
                // Set the initial result showing texts, and mark images as loading
                result.linkedin.isImageLoading = true
                result.twitter.isImageLoading = true
                result.instagram.isImageLoading = true
                result.youtube.isImageLoading = true
                
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        postsResult = result
                    )
                }

                // Step 2: Trigger image generation in parallel for each platform
                launch {
                    generateImageForPlatform("16:9", result.linkedin)
                }
                launch {
                    generateImageForPlatform("16:9", result.twitter)
                }
                launch {
                    generateImageForPlatform("1:1", result.instagram)
                }
                launch {
                    generateImageForPlatform("9:16", result.youtube)
                }

            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = e.message ?: "An unexpected error occurred while generating posts."
                    )
                }
            }
        }
    }

    fun regeneratePlatformPost(
        platform: String,
        instruction: String,
        regenerateImage: Boolean
    ) {
        val state = _uiState.value
        val idea = state.ideaText
        val result = state.postsResult ?: return
        val currentPost = when (platform) {
            "LinkedIn" -> result.linkedin
            "Twitter / X" -> result.twitter
            "Instagram" -> result.instagram
            "YouTube" -> result.youtube
            else -> return
        }

        // Set loading indicator
        updatePostState(platform) {
            it.copy(
                isImageLoading = if (regenerateImage) true else it.isImageLoading,
                imageError = null
            )
        }

        viewModelScope.launch {
            try {
                val analyticsContext = buildAnalyticsContextText()
                val (newText, newPrompt) = GeminiApiClient.regenerateSpecificPost(
                    platform = platform,
                    idea = idea,
                    currentText = currentPost.text,
                    instruction = instruction,
                    analyticsContext = analyticsContext
                )

                updatePostState(platform) {
                    it.copy(
                        text = newText,
                        imagePrompt = newPrompt
                    )
                }

                if (regenerateImage) {
                    val aspect = when (platform) {
                        "Instagram" -> "1:1"
                        "YouTube" -> "9:16"
                        else -> "16:9"
                    }
                    val updatedPostCopy = currentPost.copy(imagePrompt = newPrompt, isImageLoading = true, generatedImage = null)
                    
                    updatePostState(platform) { updatedPostCopy }
                    generateImageForPlatform(aspect, updatedPostCopy)
                }
            } catch (e: Exception) {
                updatePostState(platform) {
                    it.copy(
                        isImageLoading = false,
                        imageError = "Regenerate Failed: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    private suspend fun generateImageForPlatform(aspectRatio: String, post: SocialPost) {
        try {
            val bitmap = GeminiApiClient.generateImage(post.imagePrompt, aspectRatio)
            updatePostState(post.platform) {
                it.copy(
                    generatedImage = bitmap,
                    isImageLoading = false,
                    imageError = null
                )
            }
        } catch (e: Exception) {
            updatePostState(post.platform) {
                it.copy(
                    isImageLoading = false,
                    imageError = e.message ?: "Failed to generate image"
                )
            }
        }
    }

    private fun updatePostState(platform: String, transform: (SocialPost) -> SocialPost) {
        _uiState.update { state ->
            val result = state.postsResult ?: return@update state
            val updatedResult = when (platform) {
                "LinkedIn" -> result.copy(linkedin = transform(result.linkedin))
                "Twitter / X" -> result.copy(twitter = transform(result.twitter))
                "Instagram" -> result.copy(instagram = transform(result.instagram))
                "YouTube" -> result.copy(youtube = transform(result.youtube))
                else -> result
            }
            state.copy(postsResult = updatedResult)
        }
    }
}
