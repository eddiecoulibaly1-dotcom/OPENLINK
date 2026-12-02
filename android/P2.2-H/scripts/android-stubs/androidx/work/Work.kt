package androidx.work

import android.content.Context
import java.util.UUID
import java.util.concurrent.TimeUnit

enum class BackoffPolicy { EXPONENTIAL }
enum class NetworkType { UNMETERED, NOT_ROAMING }
enum class ExistingWorkPolicy { REPLACE, APPEND_OR_REPLACE }

class Constraints {
    class Builder {
        fun setRequiredNetworkType(type: NetworkType) = this
        fun setRequiresBatteryNotLow(required: Boolean) = this
        fun setRequiresStorageNotLow(required: Boolean) = this
        fun build() = Constraints()
    }
}

class Data(private val values: Map<String, Any> = emptyMap()) {
    fun getString(key: String): String? = values[key] as? String
    fun getLong(key: String, default: Long): Long = values[key] as? Long ?: default
    fun getBoolean(key: String, default: Boolean): Boolean = values[key] as? Boolean ?: default
    class Builder {
        private val values = mutableMapOf<String, Any>()
        fun putString(key: String, value: String?): Builder { if (value != null) values[key] = value; return this }
        fun putLong(key: String, value: Long): Builder { values[key] = value; return this }
        fun putBoolean(key: String, value: Boolean): Builder { values[key] = value; return this }
        fun build() = Data(values.toMap())
    }
}

class WorkerParameters
class OneTimeWorkRequest(val id: UUID = UUID.randomUUID()) {
    class Builder<T> {
        fun setConstraints(constraints: Constraints) = this
        fun setInputData(data: Data) = this
        fun setBackoffCriteria(policy: BackoffPolicy, delay: Long, unit: TimeUnit) = this
        fun addTag(tag: String) = this
        fun build() = OneTimeWorkRequest()
    }
}
fun <T> OneTimeWorkRequestBuilder() = OneTimeWorkRequest.Builder<T>()

abstract class Worker(val context: Context, parameters: WorkerParameters) {
    val applicationContext: Context = context
    val inputData: Data = Data()
    val id: UUID = UUID.randomUUID()
    val isStopped: Boolean = false
    abstract fun doWork(): Result
    fun setProgressAsync(data: Data): Any? = null
    class Result {
        companion object {
            fun success(data: Data = Data()) = Result()
            fun failure(data: Data = Data()) = Result()
            fun retry() = Result()
        }
    }
}

class WorkManager {
    fun enqueueUniqueWork(name: String, policy: ExistingWorkPolicy, request: OneTimeWorkRequest) = Unit
    companion object { fun getInstance(context: Context) = WorkManager() }
}
