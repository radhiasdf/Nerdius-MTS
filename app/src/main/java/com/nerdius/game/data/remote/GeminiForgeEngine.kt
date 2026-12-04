package com.nerdius.game.data.remote

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.nerdius.game.data.model.Expedition
import com.nerdius.game.data.model.Question
import com.nerdius.game.data.model.Region
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

class GeminiForgeEngine {
    private val client = OkHttpClient.Builder()
        .connectTimeout(90, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Serializable
    private data class GeminiPart(
        val inlineData: InlineData? = null,
        val text: String? = null
    )

    @Serializable
    private data class InlineData(
        val mimeType: String,
        val data: String
    )

    @Serializable
    private data class GeminiContent(
        val parts: List<GeminiPart>
    )

    @Serializable
    private data class GeminiRequest(
        val contents: List<GeminiContent>
    )

    @Serializable
    private data class GeneratedQuestion(
        val prompt: String,
        val options: List<String>,
        val answerIndex: Int,
        val explanation: String,
        val sourcePage: Int = 1
    )

    @Serializable
    private data class GeneratedRegion(
        val chapter: Int,
        val title: String,
        val summary: String,
        val material: String,
        val questions: List<GeneratedQuestion>
    )

    @Serializable
    private data class GeneratedExpedition(
        val title: String,
        val regions: List<GeneratedRegion>
    )

    @Serializable
    private data class GeminiCandidate(
        val content: GeminiContent? = null
    )

    @Serializable
    private data class GeminiResponse(
        val candidates: List<GeminiCandidate>? = null
    )

    suspend fun generateExpeditionFromPdf(
        context: Context,
        pdfUri: Uri,
        apiKey: String
    ): Expedition = withContext(Dispatchers.IO) {
        val pdfMetadata = PdfParser.inspectPdf(context, pdfUri)
            ?: throw IllegalArgumentException("Invalid PDF file. Please select a readable PDF up to 25 MB.")

        val fileBytes = pdfMetadata.file.readBytes()
        val base64Pdf = Base64.encodeToString(fileBytes, Base64.NO_WRAP)

        val promptText = """
            You are an educational AI content generator for a learning RPG game called Nerdius.
            Analyze this PDF document and generate exactly 3 study chapters (regions).
            For each chapter, provide:
            1. Chapter title
            2. Concise summary (2-3 sentences)
            3. Full study material (1 paragraph)
            4. EXACTLY 10 multiple-choice questions with:
               - Prompt (question text)
               - Exactly 4 unique options
               - Correct answerIndex (0, 1, 2, or 3)
               - Clear explanation
               - Relevant source page number

            Respond strictly in valid JSON format matching this schema:
            {
              "title": "Expedition Title",
              "regions": [
                {
                  "chapter": 1,
                  "title": "Chapter 1 Title",
                  "summary": "Chapter summary",
                  "material": "Full study material",
                  "questions": [
                    {
                      "prompt": "Question text?",
                      "options": ["A", "B", "C", "D"],
                      "answerIndex": 0,
                      "explanation": "Explanation here",
                      "sourcePage": 1
                    }
                  ]
                }
              ]
            }
        """.trimIndent()

        val requestPayload = GeminiRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(
                        GeminiPart(inlineData = InlineData(mimeType = "application/pdf", data = base64Pdf)),
                        GeminiPart(text = promptText)
                    )
                )
            )
        )

        val bodyString = json.encodeToString(GeminiRequest.serializer(), requestPayload)
        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$apiKey")
            .post(bodyString.toRequestBody("application/json".toMediaType()))
            .build()

        val response = client.newCall(request).execute()
        val responseBody = response.body?.string()

        if (!response.isSuccessful || responseBody == null) {
            throw IllegalStateException("Gemini API request failed (${response.code}). Check your API key and connection.")
        }

        val geminiResp = json.decodeFromString(GeminiResponse.serializer(), responseBody)
        val textResult = geminiResp.candidates?.firstOrNull()?.content?.parts?.firstOrNull { it.text != null }?.text
            ?: throw IllegalStateException("Gemini returned invalid or empty content.")

        val cleanJsonText = textResult
            .substringAfter("```json", textResult)
            .substringAfter("```", textResult)
            .substringBeforeLast("```")
            .trim()

        val generated = json.decodeFromString(GeneratedExpedition.serializer(), cleanJsonText)

        val expeditionId = UUID.randomUUID().toString()
        val regions = generated.regions.mapIndexed { regIndex, reg ->
            val chapterNum = regIndex + 1
            val questions = reg.questions.take(10).mapIndexed { qIndex, q ->
                Question(
                    id = "$chapterNum-${qIndex + 1}",
                    prompt = q.prompt,
                    options = if (q.options.size >= 4) q.options.take(4) else listOf("Option A", "Option B", "Option C", "Option D"),
                    answerIndex = if (q.answerIndex in 0..3) q.answerIndex else 0,
                    explanation = q.explanation,
                    sourcePage = q.sourcePage
                )
            }
            Region(
                chapter = chapterNum,
                title = reg.title,
                summary = reg.summary,
                topics = listOf(reg.title),
                questions = questions.size,
                enemies = 5,
                material = reg.material,
                questionBank = questions
            )
        }

        Expedition(
            id = expeditionId,
            title = generated.title,
            file = pdfMetadata.fileName,
            progress = 0,
            regions = regions
        )
    }
}
