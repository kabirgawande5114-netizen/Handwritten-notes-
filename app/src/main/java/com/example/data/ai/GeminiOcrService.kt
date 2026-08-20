package com.example.data.ai

import android.graphics.Bitmap
import android.util.Base64
import com.example.BuildConfig
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    @Json(name = "contents") val contents: List<GeminiContent>
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    @Json(name = "parts") val parts: List<GeminiPart>
)

@JsonClass(generateAdapter = true)
data class GeminiPart(
    @Json(name = "text") val text: String? = null,
    @Json(name = "inlineData") val inlineData: GeminiInlineData? = null
)

@JsonClass(generateAdapter = true)
data class GeminiInlineData(
    @Json(name = "mimeType") val mimeType: String,
    @Json(name = "data") val data: String
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    @Json(name = "candidates") val candidates: List<GeminiCandidate>? = null,
    @Json(name = "error") val error: GeminiError? = null
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    @Json(name = "content") val content: GeminiContent? = null
)

@JsonClass(generateAdapter = true)
data class GeminiError(
    @Json(name = "message") val message: String? = null,
    @Json(name = "code") val code: Int? = null
)

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GeminiRequest
    ): GeminiResponse
}

data class OcrSummaryResult(
    val fullResponse: String,
    val transcription: String,
    val summary: String
)

class GeminiOcrService {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl("https://generativelanguage.googleapis.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    private val apiService = retrofit.create(GeminiApiService::class.java)

    suspend fun performOcrAndSummarize(bitmap: Bitmap): Result<OcrSummaryResult> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext Result.failure(
                IllegalStateException("Gemini API key is not configured. Please add your GEMINI_API_KEY in the Secrets panel.")
            )
        }

        try {
            // Compress bitmap to JPEG Base64
            val outputStream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
            val base64Image = Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)

            val prompt = """
                You are an intelligent handwritten note assistant.
                Please analyze the handwritten strokes, drawings, diagrams, and text in this note image carefully.
                
                Please provide your response in two clear, well-structured sections:
                
                # 📝 Transcribed Handwriting
                (Provide clean, exact text transcription of all handwritten words, formulas, or bullet points in the note)
                
                # 💡 Smart Summary & Key Takeaways
                (Provide a clear, structured summary of the core concepts, main ideas, and any action items with bullet points)
            """.trimIndent()

            val request = GeminiRequest(
                contents = listOf(
                    GeminiContent(
                        parts = listOf(
                            GeminiPart(text = prompt),
                            GeminiPart(
                                inlineData = GeminiInlineData(
                                    mimeType = "image/jpeg",
                                    data = base64Image
                                )
                            )
                        )
                    )
                )
            )

            val response = apiService.generateContent(apiKey, request)
            if (response.error != null) {
                return@withContext Result.failure(Exception(response.error.message ?: "Gemini API Error"))
            }

            val textResult = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                ?: return@withContext Result.failure(Exception("No OCR text returned from Gemini."))

            // Parse sections
            val transcription = extractSection(textResult, "Transcribed Handwriting", "Smart Summary & Key Takeaways")
            val summary = extractSection(textResult, "Smart Summary & Key Takeaways", "")

            Result.success(
                OcrSummaryResult(
                    fullResponse = textResult,
                    transcription = transcription.ifBlank { textResult },
                    summary = summary.ifBlank { textResult }
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun extractSection(fullText: String, sectionHeader: String, nextHeader: String): String {
        val lower = fullText.lowercase()
        val targetIdx = lower.indexOf(sectionHeader.lowercase())
        if (targetIdx == -1) return ""
        val contentStart = fullText.indexOf('\n', targetIdx).let { if (it != -1) it + 1 else targetIdx }
        
        return if (nextHeader.isNotBlank()) {
            val nextIdx = lower.indexOf(nextHeader.lowercase(), contentStart)
            if (nextIdx != -1) {
                fullText.substring(contentStart, nextIdx).trim()
            } else {
                fullText.substring(contentStart).trim()
            }
        } else {
            fullText.substring(contentStart).trim()
        }
    }
}
