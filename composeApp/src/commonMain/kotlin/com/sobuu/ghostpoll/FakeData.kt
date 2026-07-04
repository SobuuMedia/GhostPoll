package com.sobuu.ghostpoll

import kotlin.time.Clock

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
                    multipleChoice = false,
                    allowOther = true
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

    val results: Map<String, PollResults> = mapOf(

        // ── sim-a01: en / es / fr (remote work setup) ──────────────────────
        "sim-a01" to PollResults(
            pollId = "sim-a01",
            results = mapOf(
                // English options
                "Home office" to 96,
                "Co-working space" to 25,
                "Hybrid" to 64,
                "No preference" to 15,
                // Spanish options
                "Oficina en casa" to 46,
                "Coworking" to 13,
                "Híbrido" to 31,
                "Sin preferencia" to 7,
                // French options
                "Bureau à domicile" to 35,
                "Espace de coworking" to 11,
                "Hybride" to 24,
                "Pas de préférence" to 9
            ),
            byLanguage = mapOf("en" to 200, "es" to 97, "fr" to 79),
            resultsByLanguage = mapOf(
                "Home office" to mapOf("en" to 96),
                "Co-working space" to mapOf("en" to 25),
                "Hybrid" to mapOf("en" to 64),
                "No preference" to mapOf("en" to 15),
                "Oficina en casa" to mapOf("es" to 46),
                "Coworking" to mapOf("es" to 13),
                "Híbrido" to mapOf("es" to 31),
                "Sin preferencia" to mapOf("es" to 7),
                "Bureau à domicile" to mapOf("fr" to 35),
                "Espace de coworking" to mapOf("fr" to 11),
                "Hybride" to mapOf("fr" to 24),
                "Pas de préférence" to mapOf("fr" to 9)
            )
        ),

        // ── sim-a02: en / ja / zh (meeting time) ───────────────────────────
        "sim-a02" to PollResults(
            pollId = "sim-a02",
            results = mapOf(
                // English options
                "9:00 AM" to 18, "11:00 AM" to 62, "2:00 PM" to 48, "4:00 PM" to 28,
                // Japanese options
                "午前9時" to 6, "午前11時" to 21, "午後2時" to 17, "午後4時" to 9,
                // Chinese options
                "上午9点" to 4, "上午11点" to 12, "下午2点" to 11, "下午4点" to 7
            ),
            byLanguage = mapOf("en" to 156, "ja" to 53, "zh" to 34),
            resultsByLanguage = mapOf(
                "9:00 AM" to mapOf("en" to 18),
                "11:00 AM" to mapOf("en" to 62),
                "2:00 PM" to mapOf("en" to 48),
                "4:00 PM" to mapOf("en" to 28),
                "午前9時" to mapOf("ja" to 6),
                "午前11時" to mapOf("ja" to 21),
                "午後2時" to mapOf("ja" to 17),
                "午後4時" to mapOf("ja" to 9),
                "上午9点" to mapOf("zh" to 4),
                "上午11点" to mapOf("zh" to 12),
                "下午2点" to mapOf("zh" to 11),
                "下午4点" to mapOf("zh" to 7)
            )
        ),

        // ── sim-f01: en / pt (company event) ───────────────────────────────
        "sim-f01" to PollResults(
            pollId = "sim-f01",
            results = mapOf(
                // English options
                "Team building" to 46,
                "Hackathon" to 75,
                "Annual retreat" to 30,
                "Training workshop" to 57,
                // Portuguese options
                "Team building" to 21,
                "Hackathon" to 37,
                "Retiro anual" to 15,
                "Workshop de formação" to 26
            ),
            byLanguage = mapOf("en" to 208, "pt" to 99),
            resultsByLanguage = mapOf(
                "Team building" to mapOf("en" to 46, "pt" to 21),
                "Hackathon" to mapOf("en" to 75, "pt" to 37),
                "Annual retreat" to mapOf("en" to 30),
                "Training workshop" to mapOf("en" to 57),
                "Retiro anual" to mapOf("pt" to 15),
                "Workshop de formação" to mapOf("pt" to 26)
            ),
            writeIns = listOf(
                "Volunteering day",
                "Game night",
                "Cooking class",
                "Escape room"
            )
        ),

        // ── sim-f02: en / ar (internal communication) ──────────────────────
        "sim-f02" to PollResults(
            pollId = "sim-f02",
            results = mapOf(
                // English options
                "Excellent" to 37, "Good" to 82, "Fair" to 44, "Poor" to 14,
                // Arabic options
                "ممتاز" to 17, "جيد" to 36, "مقبول" to 19, "ضعيف" to 7
            ),
            byLanguage = mapOf("en" to 177, "ar" to 79),
            resultsByLanguage = mapOf(
                "Excellent" to mapOf("en" to 37),
                "Good" to mapOf("en" to 82),
                "Fair" to mapOf("en" to 44),
                "Poor" to mapOf("en" to 14),
                "ممتاز" to mapOf("ar" to 17),
                "جيد" to mapOf("ar" to 36),
                "مقبول" to mapOf("ar" to 19),
                "ضعيف" to mapOf("ar" to 7)
            )
        ),
    )
}
