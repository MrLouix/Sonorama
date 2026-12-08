package io.github.mrlouix.sonorama

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.mrlouix.sonorama.data.Library
import io.github.mrlouix.sonorama.data.LibraryRepository
import io.github.mrlouix.sonorama.data.db.AppDatabase
import io.github.mrlouix.sonorama.data.pack.PackFormat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.CopyOnWriteArrayList

/**
 * La bibliothèque ne montre jamais une modification à moitié faite : une page apparaît avec ses cartes,
 * une carte avec ses sons. Un état intermédiaire perdait des appuis et coupait des cartes en lecture.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LibrarySnapshotTest {
    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Application>(),
        AppDatabase::class.java,
    ).build()
    private val scope = CoroutineScope(Dispatchers.Default)
    private val repository = LibraryRepository(db, scope)

    @After
    fun tearDown() {
        scope.cancel()
        db.close()
    }

    private fun pack(id: String) = PackFormat.parse(
        """{"format":1,"id":"$id","version":1,"name":{"fr":"Pack $id"},
           "pages":[{"id":"theme","name":{"fr":"Thème $id"}}],
           "sounds":[{"id":"a","file":"a.ogg","name":{"fr":"Son A"},"page":"theme","license":"CC0"},
                     {"id":"b","file":"b.ogg","name":{"fr":"Son B"},"page":"theme","license":"CC0"},
                     {"id":"c","file":"c.ogg","name":{"fr":"Son C"},"page":"theme","license":"CC0"}]}""",
    ).also(PackFormat::validate)

    @Test
    fun `every library state holds whole pages and playable cards`() = runBlocking {
        val seen = CopyOnWriteArrayList<Library>()
        val watcher = scope.launch { repository.library.collect { seen += it } }
        val rounds = 15
        repeat(rounds) { i ->
            val id = "pack$i"
            repository.installPack(pack(id), builtIn = false) { "file:///absent/${it.file}" }
            repository.savePage(null, "Page $i", "bookmark", listOf("s:$id/a", "s:$id/b"))
        }
        withTimeout(10_000) { repository.library.first { lib -> lib.pages.count { it.name.fr.startsWith("Page ") } == rounds } }
        watcher.cancel()

        assertTrue(seen.size > 1)
        for (lib in seen) {
            for (card in lib.cards.values) assertTrue("${card.id} sans ses sons", card.available)
            for (page in lib.pages) {
                assertTrue("${page.id} montre une carte absente", page.cardIds.all { it in lib.cards })
                if (page.name.fr.startsWith("Page ")) assertEquals("cartes de ${page.name.fr}", 2, page.cardIds.size)
            }
        }
    }
}
