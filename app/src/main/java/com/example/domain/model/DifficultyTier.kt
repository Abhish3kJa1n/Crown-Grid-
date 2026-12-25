package com.example.domain.model

enum class DifficultyTier(
    val size: Int,
    val title: String,
    val gridLabel: String,
    val description: String,
    val parSeconds: Int,
    val requiredPrevWins: Int,
    val requiredPrevStars: Int,
    val requiredStarsForEndless: Int,
) {
    WARMUP(
        size = 5,
        title = "Warmup",
        gridLabel = "5×5",
        description = "Breezy opening deductions",
        parSeconds = 45,
        requiredPrevWins = 0,
        requiredPrevStars = 0,
        requiredStarsForEndless = 20,
    ),
    STANDARD(
        size = 6,
        title = "Standard",
        gridLabel = "6×6",
        description = "Crisp everyday logic",
        parSeconds = 75,
        requiredPrevWins = 10,
        requiredPrevStars = 20,
        requiredStarsForEndless = 30,
    ),
    MASTER(
        size = 7,
        title = "Master",
        gridLabel = "7×7",
        description = "Multi-step region traps",
        parSeconds = 135,
        requiredPrevWins = 8,
        requiredPrevStars = 17,
        requiredStarsForEndless = 40,
    ),
    GRANDMASTER(
        size = 8,
        title = "Grandmaster",
        gridLabel = "8×8",
        description = "Deep interlocking chains",
        parSeconds = 210,
        requiredPrevWins = 7,
        requiredPrevStars = 15,
        requiredStarsForEndless = 50,
    );

    fun previousTier(): DifficultyTier? = when (this) {
        WARMUP -> null
        STANDARD -> WARMUP
        MASTER -> STANDARD
        GRANDMASTER -> MASTER
    }

    companion object {
        fun fromName(name: String?): DifficultyTier =
            entries.firstOrNull { it.name == name } ?: STANDARD

        fun fromSize(size: Int): DifficultyTier =
            entries.firstOrNull { it.size == size } ?: STANDARD
    }
}
