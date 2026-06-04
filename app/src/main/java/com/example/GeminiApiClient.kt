package com.example

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class SocialPost(
    val platform: String,
    val text: String,
    val imagePrompt: String,
    var generatedImage: Bitmap? = null,
    var isImageLoading: Boolean = false,
    var imageError: String? = null
)

data class SocialPostsResult(
    val linkedin: SocialPost,
    val twitter: SocialPost,
    val instagram: SocialPost,
    val youtube: SocialPost
)

object GeminiApiClient {
    private const val TAG = "GeminiApiClient"
    private const val BASE_URL = "https://generativelanguage.googleapis.com"
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    /**
     * Generates LinkedIn, Twitter, Instagram, and YouTube posts tailored for the requested tone, idea, and connected account metrics.
     */
    suspend fun generatePosts(idea: String, tone: String, analyticsContext: String? = null): SocialPostsResult = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            throw IllegalStateException("API key is empty. Please enter your GEMINI_API_KEY in the AI Studio Secrets panel.")
        }

        val prompt = """
            You are a world-class social media strategist and content creator. Generate promotional/drafted posts for the following social media platform channels based on the provided topic idea and requested tone.
            
            Topic Idea: "$idea"
            Tone: "$tone"
            
            ${if (!analyticsContext.isNullOrEmpty()) "Use these Connected Account Performance Metrics to guide style/structure optimizing for reach:\n$analyticsContext\n" else ""}
            
            Strict Platform Requirements:
            1. LinkedIn: Write an insightful, professional long-form post. It must have elegant line spacing, an engaging hook sentence, structured bullets, a clear conversational call to action, and 3-5 hyper-relevant career/industry hashtags.
            2. Twitter/X: Write a highly engaging, short-form, punchy post. It MUST be under 280 characters in length. It must feature a high-impact hook and a clear conversational style.
            3. Instagram: Write a visual-oriented post. The caption should be descriptive, engaging, aesthetically written, and feature a grouped block of 10-15 trending hashtags at the absolute bottom.
            4. YouTube: Write a highly engaging YouTube Shorts video script. Specify a catchy title, a 3-second hook line, and a 30-second narration guide with production hints in brackets.
            
            Also, for each platform, you MUST describe an incredibly beautiful, custom visual illustration or photograph idea matching that post's theme.
            The description should specify style (e.g., minimalist modern digital illustration, aesthetic cinematic flatlay photography, 3D claymation render), key objects, atmosphere, lighting, and palette. This will be fed directly into an image generator.
            Keep the image prompt descriptive but compact (under 60 words).
            
            You MUST return your response strictly as a JSON object matching this schema, with no markdown styling, no ```json formatting fences, starting immediately with curly braces:
            {
              "linkedin": {
                "text": "LinkedIn card copy...",
                "image_prompt": "An artistic digital illustration of..."
              },
              "twitter": {
                "text": "Twitter card copy...",
                "image_prompt": "A cinematic high-angle photo of..."
              },
              "instagram": {
                "text": "Instagram card caption...",
                "image_prompt": "An aesthetic organic flatlay view of..."
              },
              "youtube": {
                "text": "YouTube Shorts Title: ...\n\nHook: ...\n\nScript: ...",
                "image_prompt": "An intense neon YouTube thumbnail design showing..."
              }
            }
        """.trimIndent()

        val url = "$BASE_URL/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"

        val jsonRequest = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", prompt)
                        })
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
                put("temperature", 0.7)
            })
        }

        val requestBody = jsonRequest.toString().toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val errorBody = response.body?.string() ?: ""
                Log.e(TAG, "Error generating posts: HTTP Code ${response.code}, Response: $errorBody")
                throw IOException("Server returned HTTP ${response.code}: $errorBody")
            }

            val bodyString = response.body?.string() ?: throw IOException("Empty response body")
            Log.d(TAG, "Response body string: $bodyString")
            
            val responseJson = JSONObject(bodyString)
            val candidates = responseJson.getJSONArray("candidates")
            if (candidates.length() == 0) {
                throw IOException("No candidates returned from Gemini text model.")
            }
            
            val contentObj = candidates.getJSONObject(0).getJSONObject("content")
            val parts = contentObj.getJSONArray("parts")
            if (parts.length() == 0) {
                throw IOException("No parts returned in candidate content.")
            }
            
            var textResult = parts.getJSONObject(0).getString("text").trim()
            
            // Clean up any potential markdown wrapper if model output doesn't respect JSON mode fully
            if (textResult.startsWith("```json")) {
                textResult = textResult.substringAfter("```json").substringBeforeLast("```").trim()
            } else if (textResult.startsWith("```")) {
                textResult = textResult.substringAfter("```").substringBeforeLast("```").trim()
            }

            Log.d(TAG, "Cleaned JSON Result: $textResult")

            val postsJson = JSONObject(textResult)
            
            val lObj = postsJson.getJSONObject("linkedin")
            val tObj = postsJson.getJSONObject("twitter")
            val iObj = postsJson.getJSONObject("instagram")
            val yObj = postsJson.getJSONObject("youtube")

            SocialPostsResult(
                linkedin = SocialPost("LinkedIn", lObj.getString("text"), lObj.getString("image_prompt")),
                twitter = SocialPost("Twitter / X", tObj.getString("text"), tObj.getString("image_prompt")),
                instagram = SocialPost("Instagram", iObj.getString("text"), iObj.getString("image_prompt")),
                youtube = SocialPost("YouTube", yObj.getString("text"), yObj.getString("image_prompt"))
            )
        }
    }

    /**
     * Regenerates a single targeted copy with custom instructions (e.g. adjust tone, alternative version) and analytics context.
     */
    suspend fun regenerateSpecificPost(
        platform: String,
        idea: String,
        currentText: String,
        instruction: String,
        analyticsContext: String? = null
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            throw IllegalStateException("API key is empty. Please enter your GEMINI_API_KEY.")
        }

        val prompt = """
            You are a premier world-class social media consultant. Regenerate a modified, high-converting variation of the following $platform post.
            
            Original Core Brand Idea: "$idea"
            Current Post Text Copy: "$currentText"
            User's Requested Change or Tone Variation: "$instruction"
            
            ${if (!analyticsContext.isNullOrEmpty()) "Incorporate these brand analytics performance insights to sculpt this variation:\n$analyticsContext" else ""}
            
            Strict Platform Rules:
            - If platform is LinkedIn: Write a detailed, long-form post with clean paragraphing, career insights, bullets, and career hashtags.
            - If platform is Twitter / X: Write a short post, STRICTLY ensuring it stays under 280 characters length limit including hashtags.
            - If platform is Instagram: Write an aesthetic photographic caption with a descriptive lead, engaging question, and 10+ grouped tags.
            - If platform is YouTube: Write a title, video hook, and custom shorts script guide.
            
            Also, specify an updated custom image generation prompt (under 60 words) matching this localized copy variation.
            
            Return your response strictly as a JSON object, starting with curly braces:
            {
              "text": "The updated copy text...",
              "image_prompt": "The updated matching image prompt..."
            }
        """.trimIndent()

        val url = "$BASE_URL/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"

        val jsonRequest = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", prompt)
                        })
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
                put("temperature", 0.8)
            })
        }

        val requestBody = jsonRequest.toString().toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val errorBody = response.body?.string() ?: ""
                throw IOException("Server returned HTTP ${response.code}: $errorBody")
            }

            val bodyString = response.body?.string() ?: throw IOException("Empty response body")
            val responseJson = JSONObject(bodyString)
            val candidates = responseJson.getJSONArray("candidates")
            if (candidates.length() == 0) {
                throw IOException("No candidates returned from Gemini.")
            }
            
            val contentObj = candidates.getJSONObject(0).getJSONObject("content")
            val parts = contentObj.getJSONArray("parts")
            var textResult = parts.getJSONObject(0).getString("text").trim()
            
            if (textResult.startsWith("```json")) {
                textResult = textResult.substringAfter("```json").substringBeforeLast("```").trim()
            } else if (textResult.startsWith("```")) {
                textResult = textResult.substringAfter("```").substringBeforeLast("```").trim()
            }

            val resultObj = JSONObject(textResult)
            Pair(resultObj.getString("text"), resultObj.getString("image_prompt"))
        }
    }

    /**
     * Generates an image using gemini-2.5-flash-image with a custom aspect ratio.
     * Returns the generated Bitmap, or throws if unsuccessful.
     */
    suspend fun generateImage(prompt: String, aspectRatio: String): Bitmap? = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            throw IllegalStateException("API key is empty.")
        }

        val url = "$BASE_URL/v1beta/models/gemini-2.5-flash-image:generateContent?key=$apiKey"

        val jsonRequest = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", prompt)
                        })
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("imageConfig", JSONObject().apply {
                    put("aspectRatio", aspectRatio)
                    put("imageSize", "1K")
                })
                put("responseModalities", JSONArray().apply {
                    put("TEXT")
                    put("IMAGE")
                })
            })
        }

        val requestBody = jsonRequest.toString().toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val errorBody = response.body?.string() ?: ""
                Log.e(TAG, "Error generating image: HTTP Code ${response.code}, Response: $errorBody")
                throw IOException("Image HTTP Error ${response.code}: $errorBody")
            }

            val bodyString = response.body?.string() ?: throw IOException("Empty image response")
            val responseJson = JSONObject(bodyString)
            val candidates = responseJson.getJSONArray("candidates")
            if (candidates.length() == 0) {
                throw IOException("No candidate found in image generation response.")
            }

            val contentObj = candidates.getJSONObject(0).getJSONObject("content")
            val parts = contentObj.getJSONArray("parts")
            
            var base64Data: String? = null
            for (i in 0 until parts.length()) {
                val partObj = parts.getJSONObject(i)
                if (partObj.has("inlineData")) {
                    val inlineData = partObj.getJSONObject("inlineData")
                    base64Data = inlineData.optString("data")
                    break
                }
            }

            if (base64Data.isNullOrEmpty()) {
                throw IOException("Could not find inlineData base64 image payload in response.")
            }

            val decodedBytes = Base64.decode(base64Data, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
                ?: throw IOException("Bitmap decoding failed for received byte stream.")
        }
    }
}
