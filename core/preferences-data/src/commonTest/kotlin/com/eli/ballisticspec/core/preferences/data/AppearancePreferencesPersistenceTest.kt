package com.eli.ballisticspec.core.preferences.data

import androidx.datastore.core.CorruptionException
import com.eli.ballisticspec.core.model.AppLanguage
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferenceChange
import com.eli.ballisticspec.core.preferences.domain.AppearancePreferencesRepository
import com.eli.ballisticspec.core.preferences.model.AppearancePreferences
import com.eli.ballisticspec.core.preferences.model.AppearanceTheme
import com.eli.ballisticspec.core.preferences.model.ThemeChoice
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.IOException
import okio.Path
import okio.Source
import okio.buffer
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.uuid.Uuid

class AppearancePreferencesPersistenceTest {
    private val files = appearanceFileSystem
    private val selectLight = AppearancePreferenceChange.SelectTheme(ThemeChoice.Light)

    @Test
    fun missingFileDefaultsAndIndependentUpdatesSurviveReopen() = runTest {
        withFile { path ->
            val expected = AppearancePreferences(AppearanceTheme.Light, AppLanguage.ENGLISH_UK)
            useStore(path) { repository ->
                assertEquals(AppearancePreferences(), repository.appearancePreferences.first())
                assertFalse(files.exists(path))
                coroutineScope {
                    val theme = async { repository.apply(selectLight) }
                    val language = async {
                        repository.apply(AppearancePreferenceChange.SelectLanguage(AppLanguage.ENGLISH_UK))
                    }
                    theme.await()
                    language.await()
                }
                assertEquals(expected, repository.appearancePreferences.first())
            }
            useStore(path) { assertEquals(expected, it.appearancePreferences.first()) }
        }
    }

    @Test
    fun successfulV1MutationPreservesAdditiveMembersAfterReopen() = runTest {
        withFile { path ->
            val initial = """{"version":1,"theme":"dark","language":"en-GB","extras":{"order":[2,null,1]}}"""
            files.write(path) { writeUtf8(initial) }
            useStore(path) { repository ->
                assertEquals(AppearancePreferences(AppearanceTheme.Dark, AppLanguage.ENGLISH_UK),
                    repository.appearancePreferences.first())
                repository.apply(AppearancePreferenceChange.SelectLanguage(AppLanguage.SYSTEM))
            }
            val saved = Json.parseToJsonElement(files.read(path) { readUtf8() }).jsonObject
            assertEquals(Json.parseToJsonElement(initial).jsonObject.getValue("extras"), saved.getValue("extras"))
            assertEquals(JsonPrimitive("system"), saved["language"])
            useStore(path) {
                assertEquals(AppearancePreferences(AppearanceTheme.Dark), it.appearancePreferences.first())
            }
        }
    }

    @Test
    fun futureVersionRejectsWriteAndPreservesBytes() = runTest {
        withFile { path ->
            val original = """{"version":2,"theme":42,"future":true}""".encodeToByteArray()
            files.write(path) { write(original) }
            useStore(path) { repository ->
                assertEquals(2, assertFailsWith<UnsupportedPreferencesVersionException> {
                    repository.appearancePreferences.first()
                }.foundVersion)
                assertFailsWith<UnsupportedPreferencesVersionException> { repository.apply(selectLight) }
            }
            assertContentEquals(original, files.read(path) { readByteArray() })
        }
    }

    @Test
    fun malformedFilesRejectReadsAndWritesWithoutReplacingBytes() = runTest {
        val invalid = listOf(
            "",
            "[1, 2]",
            "{",
            """{"theme":"dark","language":"system"}""",
            """{"version":"1","theme":"dark","language":"system"}""",
            """{"version":1.0,"theme":"dark","language":"system"}""",
            """{"version":0,"theme":"dark","language":"system"}""",
            """{"version":1,"language":"system"}""",
            """{"version":1,"theme":{"name":"dark"},"language":"system"}""",
            """{"version":1,"theme":"platformSpecific","language":"system"}""",
            """{"version":1,"theme":"dark","language":null}""",
            """{"version":1,"theme":"dark","language":"  "}""",
            """{"version":1,"theme":"dark","language":"ENGLISH"}""",
            """{"version":1,"theme":"dark","language":"en-gb"}"""
        ).map { it.encodeToByteArray() } + listOf(byteArrayOf(0xc3.toByte(), 0x28))
        invalid.forEach { original ->
            withFile { path ->
                files.write(path) { write(original) }
                useStore(path) { repository ->
                    assertFailsWith<CorruptionException> { repository.appearancePreferences.first() }
                    assertFailsWith<CorruptionException> { repository.apply(selectLight) }
                }
                assertContentEquals(original, files.read(path) { readByteArray() })
            }
        }
    }

    @Test
    fun readFailureIsRetryableWithoutChangingOriginalBytes() = runTest {
        withFile { path ->
            val original = """{"version":1,"theme":"dark","language":"system"}""".encodeToByteArray()
            files.write(path) { write(original) }
            val failure = IOException("Fixture read unavailable")
            val faulting = object : ForwardingFileSystem(files) {
                var blocked = true
                override fun source(file: Path): Source {
                    if (blocked && file == path) throw failure
                    return super.source(file)
                }
            }
            useStore(path, faulting) { repository ->
                val readError = assertFailsWith<IOException> { repository.appearancePreferences.first() }
                assertEquals(failure.message, readError.message)
                val writeError = assertFailsWith<IOException> { repository.apply(selectLight) }
                assertEquals(failure.message, writeError.message)
                assertContentEquals(original, files.read(path) { readByteArray() })
                faulting.blocked = false
                assertEquals(AppearanceTheme.Dark, repository.appearancePreferences.first().theme)
                repository.apply(selectLight)
            }
            useStore(path) { assertEquals(AppearanceTheme.Light, it.appearancePreferences.first().theme) }
        }
    }

    @Test
    fun serializerPropagatesCancellationFromReading() = runTest {
        val cancelled = CancellationException("Fixture read cancelled")
        val source = object : Source {
            override fun read(sink: okio.Buffer, byteCount: Long): Long = throw cancelled
            override fun timeout() = okio.Timeout.NONE
            override fun close() = Unit
        }
        assertSame(cancelled, assertFailsWith<CancellationException> {
            AppearancePreferencesSerializer.readFrom(source.buffer())
        })
    }

    private suspend fun withFile(action: suspend (Path) -> Unit) {
        val dir = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "appearance-preferences-${Uuid.random()}"
        files.createDirectory(dir)
        try {
            action(dir / "appearance_preferences.json")
        } finally {
            files.deleteRecursively(dir)
        }
    }

    private suspend fun useStore(
        path: Path,
        fileSystem: FileSystem = files,
        action: suspend (AppearancePreferencesRepository) -> Unit
    ) {
        val job = SupervisorJob()
        val scope = CoroutineScope(Dispatchers.Default + job)
        try {
            val repository = if (fileSystem === files) {
                createAppearancePreferencesRepository(path.toString(), scope)
            } else {
                createAppearancePreferencesRepository(path, scope, fileSystem)
            }
            action(repository)
        } finally {
            withContext(NonCancellable) { job.cancelAndJoin() }
        }
    }
}
