package com.example

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UiState(
    val ideaText: String = "",
    val selectedTone: String = "Professional",
    val isLoading: Boolean = false,
    val error: String? = null,
    val postsResult: SocialPostsResult? = null,
    val showSecurityWarning: Boolean = false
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
                // Step 1: Simultaneously generate text for all 3 platforms in a single REST request
                val result = GeminiApiClient.generatePosts(idea, tone)
                
                // Set the initial result showing texts, and mark images as loading
                result.linkedin.isImageLoading = true
                result.twitter.isImageLoading = true
                result.instagram.isImageLoading = true
                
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
                else -> result
            }
            state.copy(postsResult = updatedResult)
        }
    }
}
