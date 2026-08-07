package fp.strumary.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class LogLevel { INFO, WARN, ERROR, SUCCESS }

data class LogEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: String = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(Date()),
    val tag: String,
    val message: String,
    val level: LogLevel = LogLevel.INFO,
    val details: String? = null
)

object AppLogger {
    private val _logs = MutableStateFlow<List<LogEntry>>(emptyList())
    val logs: StateFlow<List<LogEntry>> = _logs.asStateFlow()

    @Synchronized
    fun log(tag: String, message: String, level: LogLevel = LogLevel.INFO, details: String? = null) {
        try {
            val entry = LogEntry(tag = tag, message = message, level = level, details = details)
            val current = _logs.value.toMutableList()
            current.add(0, entry) // Newest logs first
            if (current.size > 300) {
                current.removeAt(current.size - 1)
            }
            _logs.value = current

            // Also emit to standard Logcat
            val fullMsg = if (details != null) "$message\n$details" else message
            when (level) {
                LogLevel.ERROR -> android.util.Log.e("Strumary_$tag", fullMsg)
                LogLevel.WARN -> android.util.Log.w("Strumary_$tag", fullMsg)
                LogLevel.SUCCESS -> android.util.Log.i("Strumary_$tag", "[SUCCESS] $fullMsg")
                LogLevel.INFO -> android.util.Log.i("Strumary_$tag", fullMsg)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun i(tag: String, message: String, details: String? = null) = log(tag, message, LogLevel.INFO, details)
    fun s(tag: String, message: String, details: String? = null) = log(tag, message, LogLevel.SUCCESS, details)
    fun w(tag: String, message: String, details: String? = null) = log(tag, message, LogLevel.WARN, details)
    fun e(tag: String, message: String, throwable: Throwable? = null) = log(
        tag = tag,
        message = message,
        level = LogLevel.ERROR,
        details = throwable?.let { "${it.javaClass.simpleName}: ${it.message}\n${it.stackTraceToString().take(600)}" }
    )

    @Synchronized
    fun clear() {
        _logs.value = emptyList()
    }
}

