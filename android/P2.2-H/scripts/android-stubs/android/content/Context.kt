package android.content

import android.app.job.JobScheduler
import android.net.ConnectivityManager
import java.io.File

open class Context {
    val filesDir: File = File(System.getProperty("java.io.tmpdir"), "openlink-stub-files")
    private val prefs = mutableMapOf<String, SharedPreferences>()

    fun getSharedPreferences(name: String, mode: Int): SharedPreferences =
        prefs.getOrPut(name) { SharedPreferences() }

    open fun getSystemService(name: String): Any? = when (name) {
        CONNECTIVITY_SERVICE -> ConnectivityManager()
        JOB_SCHEDULER_SERVICE -> JobScheduler()
        else -> null
    }

    fun <T> getSystemService(clazz: Class<T>): T? = null

    companion object {
        const val CONNECTIVITY_SERVICE = "connectivity"
        const val JOB_SCHEDULER_SERVICE = "jobscheduler"
        const val MODE_PRIVATE = 0
    }
}

class SharedPreferences {
    private val values = mutableMapOf<String, Any>()
    val all: Map<String, Any> get() = values.toMap()
    fun getString(key: String, default: String?): String? = values[key] as? String ?: default
    fun getLong(key: String, default: Long): Long = values[key] as? Long ?: default
    fun edit() = Editor(this)
    class Editor(private val owner: SharedPreferences) {
        private val changes = mutableMapOf<String, Any?>()
        private var clear = false
        fun putString(key: String, value: String?): Editor { changes[key] = value; return this }
        fun putLong(key: String, value: Long): Editor { changes[key] = value; return this }
        fun remove(key: String): Editor { changes[key] = null; return this }
        fun clear(): Editor { clear = true; changes.clear(); return this }
        fun apply() { commit() }
        fun commit(): Boolean {
            if (clear) owner.values.clear()
            changes.forEach { (key, value) -> if (value == null) owner.values.remove(key) else owner.values[key] = value }
            return true
        }
    }
}
