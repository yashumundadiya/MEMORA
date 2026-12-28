package com.example.data.local

enum class MemoryType(val label: String) {
    PHOTO("Photo"),
    VIDEO("Video"),
    YOUTUBE("YouTube"),
    NOTE("Note"),
    SPECIAL_DATE("Special Date")
}

enum class SortOrder(val label: String) {
    NEWEST("Newest First"),
    OLDEST("Oldest First"),
    TITLE("Title A–Z")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light Mode"),
    DARK("Dark Mode")
}
