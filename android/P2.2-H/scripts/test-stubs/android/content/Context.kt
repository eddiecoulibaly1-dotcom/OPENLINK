package android.content

import java.io.File
import java.nio.file.Files

open class Context(val filesDir: File = Files.createTempDirectory("openlink-stub-files-").toFile()) {
    private val prefs = mutableMapOf<String, SharedPreferences>()
    fun getSharedPreferences(name: String, mode: Int): SharedPreferences = prefs.getOrPut(name) { SharedPreferences() }
    companion object { const val MODE_PRIVATE = 0 }
}

class SharedPreferences {
    val all: Map<String, Any> get() = values.toMap()
    private val values = mutableMapOf<String, Any>()
    fun getString(key: String, default: String?): String? = values[key] as? String ?: default
    fun getLong(key: String, default: Long): Long = values[key] as? Long ?: default
    fun edit() = Editor(this)
    class Editor(private val owner: SharedPreferences) {
        private val changes = mutableMapOf<String, Any?>()
        private var clear = false
        fun putString(key: String, value: String?): Editor { changes[key] = value; return this }
        fun putLong(key: String, value: Long): Editor { changes[key] = value; return this }
        fun remove(key: String): Editor { changes[key] = REMOVE; return this }
        fun clear(): Editor { clear = true; changes.clear(); return this }
        fun apply() { commit() }
        fun commit(): Boolean {
            if (clear) owner.values.clear()
            changes.forEach { (key, value) -> if (value === REMOVE || value == null) owner.values.remove(key) else owner.values[key] = value }
            return true
        }
        companion object { private val REMOVE = Any() }
    }
}
