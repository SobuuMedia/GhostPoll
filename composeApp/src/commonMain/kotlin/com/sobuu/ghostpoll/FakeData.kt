package com.sobuu.ghostpoll

import kotlinx.datetime.Clock

/**
 * Deterministic fake polls and vote results used by simulation mode.
 *
 * `polls` is a computed property so that all timestamps are always
 * relative to *now*, meaning the scheduled/active/finished states
 * remain correct no matter when simulation mode is activated.
 *
 * Each status bucket has at least 2 polls so pagination dots are visible
 * in every column when the wide layout is shown.
 */
object FakeData {

    private const val HOUR_MS = 3_600_000L
    private const val DAY_MS = 24 * HOUR_MS

    val polls: List<Poll>
        get() {
            val t = Clock.System.now().toEpochMilliseconds()
            return listOf(

                // ── Active ────────────────────────────────────────────────
                Poll(
                    id = "sim-a01",
                    translations = listOf(
                        PollTranslation(
                            language = "en",
                            question = "What's your preferred remote work setup?",
                            options = listOf(
                                "Home office",
                                "Co-working space",
                                "Hybrid",
                                "No preference"
                            )
                        ),
                        PollTranslation(
                            language = "es",
                            question = "¿Cuál es tu configuración de trabajo remoto preferida?",
                            options = listOf(
                                "Oficina en casa",
                                "Coworking",
                                "Híbrido",
                                "Sin preferencia"
                            )
                        ),
                        PollTranslation(
                            language = "fr",
                            question = "Quel est votre mode de travail à distance préféré ?",
                            options = listOf(
                                "Bureau à domicile",
                                "Espace de coworking",
                                "Hybride",
                                "Pas de préférence"
                            )
                        ),
                    ),
                    duration = 72,
                    scheduledAt = t - 2 * DAY_MS,
                    expiresAt = t + DAY_MS,
                    status = "active",
                    multipleChoice = true
                ),
                Poll(
                    id = "sim-a02",
                    translations = listOf(
                        PollTranslation(
                            language = "en",
                            question = "What time works best for the weekly all-hands meeting?",
                            options = listOf("9:00 AM", "11:00 AM", "2:00 PM", "4:00 PM")
                        ),
                        PollTranslation(
                            language = "ja",
                            question = "週次全社ミーティングはいつが最適ですか？",
                            options = listOf("午前9時", "午前11時", "午後2時", "午後4時")
                        ),
                        PollTranslation(
                            language = "zh",
                            question = "每周全员会议最适合什么时间？",
                            options = listOf("上午9点", "上午11点", "下午2点", "下午4点")
                        ),
                    ),
                    duration = 48,
                    scheduledAt = t - HOUR_MS,
                    expiresAt = t + 47 * HOUR_MS,
                    status = "active",
                    multipleChoice = false
                ),

                // ── Scheduled ─────────────────────────────────────────────
                Poll(
                    id = "sim-s01",
                    translations = listOf(
                        PollTranslation(
                            language = "en",
                            question = "How satisfied are you with the current onboarding process?",
                            options = listOf(
                                "Very satisfied",
                                "Satisfied",
                                "Neutral",
                                "Dissatisfied",
                                "Very dissatisfied"
                            )
                        ),
                        PollTranslation(
                            language = "de",
                            question = "Wie zufrieden sind Sie mit dem aktuellen Onboarding-Prozess?",
                            options = listOf(
                                "Sehr zufrieden",
                                "Zufrieden",
                                "Neutral",
                                "Unzufrieden",
                                "Sehr unzufrieden"
                            )
                        ),
                    ),
                    duration = 24,
                    scheduledAt = t + 2 * DAY_MS,
                    expiresAt = t + 3 * DAY_MS,
                    status = "scheduled",
                    multipleChoice = false
                ),
                Poll(
                    id = "sim-s02",
                    translations = listOf(
                        PollTranslation(
                            language = "en",
                            question = "Which benefit would you value most?",
                            options = listOf(
                                "Extra PTO",
                                "Remote work allowance",
                                "Learning budget",
                                "Health insurance upgrade"
                            )
                        ),
                        PollTranslation(
                            language = "it",
                            question = "Quale benefit apprezzeresti di più?",
                            options = listOf(
                                "Ferie extra",
                                "Indennità lavoro remoto",
                                "Budget formazione",
                                "Upgrade assicurazione sanitaria"
                            )
                        ),
                    ),
                    duration = 48,
                    scheduledAt = t + 5 * DAY_MS,
                    expiresAt = t + 7 * DAY_MS,
                    status = "scheduled",
                    multipleChoice = false
                ),

                // ── Finished ──────────────────────────────────────────────
                Poll(
                    id = "sim-f01",
                    translations = listOf(
                        PollTranslation(
                            language = "en",
                            question = "Which company event would you most like to attend?",
                            options = listOf(
                                "Team building",
                                "Hackathon",
                                "Annual retreat",
                                "Training workshop"
                            )
                        ),
                        PollTranslation(
                            language = "pt",
                            question = "Qual evento da empresa você gostaria mais de participar?",
                            options = listOf(
                                "Team building",
                                "Hackathon",
                                "Retiro anual",
                                "Workshop de formação"
                            )
                        ),
                    ),
                    duration = 168,
                    scheduledAt = t - 8 * DAY_MS,
                    expiresAt = t - DAY_MS,
                    status = "finished",
                    multipleChoice = false
                ),
                Poll(
                    id = "sim-f02",
                    translations = listOf(
                        PollTranslation(
                            language = "en",
                            question = "How would you rate last quarter's internal communication?",
                            options = listOf("Excellent", "Good", "Fair", "Poor")
                        ),
                        PollTranslation(
                            language = "ar",
                            question = "كيف تُقيّم التواصل الداخلي في الربع الماضي؟",
                            options = listOf("ممتاز", "جيد", "مقبول", "ضعيف")
                        ),
                    ),
                    duration = 72,
                    scheduledAt = t - 14 * DAY_MS,
                    expiresAt = t - 7 * DAY_MS,
                    status = "finished",
                    multipleChoice = false
                ),
            )
        }

    val results: Map<String, Map<String, Int>> = mapOf(
        "sim-a01" to mapOf(
            "Home office" to 142, "Co-working space" to 38, "Hybrid" to 95, "No preference" to 22
        ),
        "sim-a02" to mapOf(
            "9:00 AM" to 28, "11:00 AM" to 95, "2:00 PM" to 76, "4:00 PM" to 44
        ),
        "sim-f01" to mapOf(
            "Team building" to 67,
            "Hackathon" to 112,
            "Annual retreat" to 45,
            "Training workshop" to 83
        ),
        "sim-f02" to mapOf(
            "Excellent" to 54, "Good" to 118, "Fair" to 63, "Poor" to 21
        ),
    )
}
