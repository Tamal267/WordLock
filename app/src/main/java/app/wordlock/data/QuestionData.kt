package app.wordlock.data

import android.content.Context
import app.wordlock.domain.Question
import app.wordlock.domain.QuestionBundle
import app.wordlock.domain.QuestionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

val AppJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    encodeDefaults = true
}

/** Server contract: GET {base}/questions?since={version} -> QuestionBundle JSON. */
interface QuestionRemoteSource {
    suspend fun fetch(sinceVersion: Int): QuestionBundle?
}

/** Minimal dependency-free HTTP implementation. Swap for Retrofit/Ktor if the API grows. */
class HttpQuestionRemoteSource(private val baseUrl: String) : QuestionRemoteSource {
    override suspend fun fetch(sinceVersion: Int): QuestionBundle? = withContext(Dispatchers.IO) {
        runCatching {
            val conn = URL("${baseUrl.trimEnd('/')}/questions?since=$sinceVersion")
                .openConnection() as HttpURLConnection
            conn.connectTimeout = 8_000
            conn.readTimeout = 8_000
            try {
                if (conn.responseCode != 200) null
                else AppJson.decodeFromString<QuestionBundle>(conn.inputStream.bufferedReader().readText())
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }
}

/**
 * Bundled questions (assets/questions.json) + optional server updates cached on disk.
 * Questions with the same id are merged, the higher `version` wins.
 */
class QuestionRepositoryImpl(
    private val context: Context,
    private val cacheFile: File,
    private val remote: QuestionRemoteSource?,
) : QuestionRepository {

    private val mutex = Mutex()
    @Volatile private var cached: List<Question>? = null

    override suspend fun questions(): List<Question> {
        cached?.let { return it }
        return mutex.withLock { cached ?: load().also { cached = it } }
    }

    private suspend fun load(): List<Question> = withContext(Dispatchers.IO) {
        val bundled = context.assets.open("questions.json").use {
            AppJson.decodeFromString<QuestionBundle>(it.bufferedReader().readText())
        }
        val extra = runCatching {
            if (cacheFile.exists()) AppJson.decodeFromString<QuestionBundle>(cacheFile.readText()) else null
        }.getOrNull()

        val byId = LinkedHashMap<String, Question>(bundled.questions.size * 2)
        bundled.questions.forEach { byId[it.id] = it }
        extra?.questions?.forEach { q ->
            val old = byId[q.id]
            if (old == null || q.version >= old.version) byId[q.id] = q
        }
        byId.values.filter { it.options.size == 4 && it.answerIndex in 0..3 }
    }

    override suspend fun sync(): Boolean {
        val source = remote ?: return false
        val current = questions().maxOfOrNull { it.version } ?: 0
        val bundle = source.fetch(current) ?: return false
        if (bundle.questions.isEmpty()) return false
        withContext(Dispatchers.IO) { cacheFile.writeText(AppJson.encodeToString(QuestionBundle.serializer(), bundle)) }
        mutex.withLock { cached = null }
        return true
    }
}
