package com.example.util

import com.example.data.local.CollectionEntity

object SmartOrganizer {

    private val categoryKeywords = mapOf(
        "travel" to listOf("trip", "travel", "flight", "beach", "mountain", "road", "vacation", "hotel", "sunset", "passport", "coast", "island"),
        "family" to listOf("mom", "dad", "mother", "father", "sister", "brother", "home", "family", "dinner", "grandma", "grandpa", "holiday", "parents"),
        "college" to listOf("college", "university", "campus", "dorm", "lecture", "exam", "graduation", "semester", "hostel", "degree", "professor"),
        "school" to listOf("school", "classroom", "teacher", "homework", "highschool", "uniform", "recess", "prom"),
        "friends" to listOf("friend", "bestie", "squad", "hangout", "laugh", "coffee", "reunion", "party", "midnight"),
        "birthday" to listOf("birthday", "cake", "candles", "wish", "anniversary", "celebrate", "bday", "party"),
        "childhood" to listOf("childhood", "kid", "little", "baby", "child", "growing", "nostalgia", "old"),
        "special" to listOf("love", "wedding", "milestone", "proud", "first", "forever", "dream", "unforgettable")
    )

    fun suggestCollection(
        title: String,
        description: String,
        location: String,
        tags: List<String>,
        collections: List<CollectionEntity>
    ): CollectionEntity? {
        if (collections.isEmpty()) return null
        val haystack = buildString {
            append(title).append(' ')
            append(description).append(' ')
            append(location).append(' ')
            append(tags.joinToString(" "))
        }.lowercase()

        if (haystack.isBlank()) return null

        var bestCollection: CollectionEntity? = null
        var bestScore = 0

        for (collection in collections) {
            val colName = collection.name.lowercase()
            var score = 0

            colName.split(" ", "-", "_").filter { it.length >= 3 }.forEach { word ->
                if (haystack.contains(word)) score += 3
            }

            categoryKeywords.forEach { (bucket, keywords) ->
                if (colName.contains(bucket)) {
                    keywords.forEach { kw ->
                        if (haystack.contains(kw)) score += 2
                    }
                }
            }

            if (score > bestScore) {
                bestScore = score
                bestCollection = collection
            }
        }

        return bestCollection
    }

    fun formatBytes(bytes: Long): String {
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> String.format("%.1f KB", bytes / 1024.0)
            bytes < 1024L * 1024L * 1024L -> String.format("%.1f MB", bytes / (1024.0 * 1024.0))
            else -> String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
        }
    }
}
