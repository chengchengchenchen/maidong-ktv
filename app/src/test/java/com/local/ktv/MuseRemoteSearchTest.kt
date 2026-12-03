package com.local.ktv

import android.database.sqlite.SQLiteDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], application = android.app.Application::class)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class MuseRemoteSearchTest {
    @get:Rule val temporary = TemporaryFolder()

    @Test fun combinedSearchKeepsLocalMatchesAcrossPagesAndDeduplicatesDuets() {
        val file = temporary.newFile("catalog.db")
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL("""CREATE TABLE songs (id TEXT, name TEXT, name_cap TEXT, name_full TEXT,
                name_trim TEXT, lang TEXT, filename TEXT, path TEXT, accomp TEXT, hot_score INTEGER,
                local_hot_score INTEGER, lyrics TEXT, original TEXT, o_mode_channels_str TEXT,
                rec_score INTEGER, deleted_at TEXT)""")
            db.execSQL("""CREATE TABLE singers (id TEXT, name TEXT, name_cap TEXT, name_full TEXT,
                name_trim TEXT, deleted_at TEXT)""")
            db.execSQL("CREATE TABLE song_singer_relations (song_id TEXT, singer_id TEXT)")
            db.execSQL("INSERT INTO singers VALUES ('s', '月', 'Y', 'YUE', '月', NULL)")
            db.execSQL("INSERT INTO singers VALUES ('t', '月光', 'YG', 'YUEGUANG', '月光', NULL)")
            db.execSQL("INSERT INTO songs(id,name,name_cap,name_full,rec_score) VALUES " +
                "('1','月歌','YG','YUEGE',30), ('2','晴天','QT','QINGTIAN',20), ('3','月','Y','YUE',10)")
            db.execSQL("INSERT INTO song_singer_relations VALUES ('2','s'),('2','t'),('3','s')")
        }
        val catalog = MuseDatabase(file)
        try {
            assertTrue(catalog.open())
            fun ids(q: String, mode: String, offset: Int = 0, limit: Int = 10) =
                catalog.searchCatalog(q, mode, setOf("3"), offset, limit).map { it.dbId }
            assertEquals(3, catalog.countCatalogMatches("月"))
            assertEquals(listOf("3", "1"), ids("月", "all", limit = 2))
            assertEquals(listOf("2"), ids("月", "all", offset = 2))
            assertEquals(listOf("3", "1", "2"), ids("yue", "all"))
            assertEquals(listOf("3", "1"), ids("y", "song"))
            assertEquals(listOf("3", "2"), ids("y", "singer"))
        } finally {
            catalog.close()
        }
    }
}
