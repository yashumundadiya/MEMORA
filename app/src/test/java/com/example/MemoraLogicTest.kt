package com.example

import com.example.data.local.CollectionEntity
import com.example.util.DateUtils
import com.example.util.SecurityUtils
import com.example.util.SmartOrganizer
import com.example.util.TimelineBucket
import com.example.util.YouTubeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MemoraLogicTest {

    @Test
    fun `extractVideoId supports standard, short, shorts, embed, and shared text URLs`() {
        assertEquals("dQw4w9WgXcQ", YouTubeUtils.extractVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", YouTubeUtils.extractVideoId("https://youtu.be/dQw4w9WgXcQ?si=abc123"))
        assertEquals("dQw4w9WgXcQ", YouTubeUtils.extractVideoId("https://m.youtube.com/shorts/dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", YouTubeUtils.extractVideoId("https://www.youtube.com/embed/dQw4w9WgXcQ"))
        assertEquals(
            "dQw4w9WgXcQ",
            YouTubeUtils.extractVideoId("Check out this clip: https://youtu.be/dQw4w9WgXcQ amazing!")
        )
        assertNull(YouTubeUtils.extractVideoId("https://example.com/not-youtube"))
        assertNull(YouTubeUtils.extractVideoId("not a url"))
    }

    @Test
    fun `normalizeWatchUrl and buildEmbedUrl produce safe YouTube URLs`() {
        assertEquals(
            "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            YouTubeUtils.normalizeWatchUrl("https://youtu.be/dQw4w9WgXcQ")
        )
        assertEquals(
            "https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ?rel=0&modestbranding=1&playsinline=1",
            YouTubeUtils.buildEmbedUrl("dQw4w9WgXcQ")
        )
        assertNull(YouTubeUtils.buildEmbedUrl("invalid<script>"))
    }

    @Test
    fun `pin hashing verifies matching PIN and rejects wrong PIN`() {
        val salt = SecurityUtils.generateSalt()
        val hash = SecurityUtils.hashPin("4829", salt)
        assertTrue(SecurityUtils.verifyPin("4829", hash, salt))
        assertFalse(SecurityUtils.verifyPin("1234", hash, salt))
        assertFalse(SecurityUtils.verifyPin("4829", hash, SecurityUtils.generateSalt()))
    }

    @Test
    fun `timeline bucket classifies today, yesterday, and previous years`() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 28, 12, 0, 0)
        }.timeInMillis
        val yesterday = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, -1)
        }.timeInMillis
        val lastYear = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.YEAR, -1)
        }.timeInMillis

        assertEquals(TimelineBucket.TODAY, DateUtils.bucketFor(now, now))
        assertEquals(TimelineBucket.YESTERDAY, DateUtils.bucketFor(yesterday, now))
        assertEquals(TimelineBucket.PREVIOUS_YEARS, DateUtils.bucketFor(lastYear, now))
        assertTrue(DateUtils.isOnThisDay(lastYear, now))
        assertFalse(DateUtils.isOnThisDay(now, now))
    }

    @Test
    fun `smart organizer suggests matching collection from keywords`() {
        val collections = listOf(
            CollectionEntity(id = 1, name = "Travel Diaries"),
            CollectionEntity(id = 2, name = "Family Moments"),
            CollectionEntity(id = 3, name = "College Memories")
        )
        val travelPick = SmartOrganizer.suggestCollection(
            title = "Sunset Beach Roadtrip",
            description = "Coastal drive before our flight home",
            location = "Amalfi Coast",
            tags = listOf("vacation"),
            collections = collections
        )
        assertNotNull(travelPick)
        assertEquals("Travel Diaries", travelPick?.name)

        val familyPick = SmartOrganizer.suggestCollection(
            title = "Sunday Dinner with Mom and Dad",
            description = "Cozy evening at home",
            location = "",
            tags = listOf("family"),
            collections = collections
        )
        assertEquals("Family Moments", familyPick?.name)
    }
}
