package com.glitch.agentconnect

/**
 * Produces conservative, reversible suggestions from a one-time device snapshot.
 * This helper never applies settings or kills processes.
 */
object DeviceAdvice {
    fun recommendations(
        availableMemoryMb: Long,
        lowMemory: Boolean,
        batterySaver: Boolean,
        batteryPercent: Int?,
        thermalStatus: String
    ): List<String> = buildList {
        when (thermalStatus) {
            "Сильный нагрев", "Критический нагрев", "Аварийный режим", "Перегрев — отключение" ->
                add("Останови тяжёлые задачи и дай телефону остыть естественно. Не охлаждай его льдом или в холодильнике.")
        }
        if (lowMemory || availableMemoryMb in 0 until 512) {
            add("Свободной памяти мало: закрой ненужные приложения обычным способом. Не отключай системные службы и не очищай данные приложений.")
        }
        if (batteryPercent != null && batteryPercent <= 20 && !batterySaver) {
            add("Осталось мало заряда: включи штатный режим энергосбережения в настройках Android.")
        }
        if (isEmpty()) {
            add("Сейчас нет явных проблем по этому снимку. Оставь частоту обновления и фоновые ограничения под системным управлением.")
        }
    }
}
