package com.example.data

object CatapultConstants {
    val ALL_SUBJECTS = listOf(
        "Anatomy",
        "Physiology",
        "Biochemistry",
        "Pathology",
        "Microbiology",
        "Pharmacology",
        "FMT",
        "Community Medicine",
        "General Medicine",
        "General Surgery",
        "ObGy",
        "Paediatrics",
        "ENT",
        "Ophthalmology",
        "Orthopaedics",
        "Anaesthesiology",
        "Radiology",
        "Dermatology",
        "Psychiatry"
    )

    val DIFFICULTIES = listOf(
        "Foundational",
        "NEET-PG Level",
        "Challenge"
    )

    val QUESTION_TYPES = listOf(
        "Clinical",
        "Theoretical",
        "Mixed"
    )

    val OPTION_LETTERS = listOf("A", "B", "C", "D")

    val DEFAULT_QUIZ_SUBJECTS = setOf("Pharmacology", "General Medicine")
    const val DEFAULT_DIFFICULTY = "NEET-PG Level"
    const val DEFAULT_QTYPE = "Clinical"
    const val DEFAULT_QUESTION_COUNT = 10
    const val DEFAULT_DAILY_GOAL = 1000
    const val DEFAULT_TIMER_SECONDS = 30
}
