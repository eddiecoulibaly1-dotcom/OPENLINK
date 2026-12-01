package android.os

class BatteryManager {
    fun getIntProperty(id: Int): Int = -1
    companion object { const val BATTERY_PROPERTY_CAPACITY = 4 }
}
class StatFs(path: String) {
    val availableBytes: Long = 0L
}
