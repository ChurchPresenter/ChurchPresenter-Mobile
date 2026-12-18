package com.church.presenter.churchpresentermobile.viewmodel

import com.church.presenter.churchpresentermobile.bibleimport.BibleXmlFormat
import com.church.presenter.churchpresentermobile.library.LocalBibleRepository
import com.church.presenter.churchpresentermobile.testutil.InMemoryFileStorage
import com.church.presenter.churchpresentermobile.testutil.runVmTestUnconfined
import com.church.presenter.churchpresentermobile.testutil.tearDown
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** The convert screen with a file that names little about itself, and buttons pressed out of order. */
@OptIn(ExperimentalCoroutinesApi::class)
class ConvertBibleViewModelBranchesTest {

    /** No name, no identifier, no rights: everything has to be derived. */
    private val anonymous = """
        <XMLBIBLE>
          <INFORMATION><language>ENG</language></INFORMATION>
          <BIBLEBOOK bnumber="43"><CHAPTER cnumber="3">
            <VERS vnumber="16">For God so loved the world</VERS>
          </CHAPTER></BIBLEBOOK>
        </XMLBIBLE>
    """.trimIndent().encodeToByteArray()

    private fun TestScope.vm(repository: LocalBibleRepository = LocalBibleRepository(InMemoryFileStorage())) =
        ConvertBibleViewModel(repository, UnconfinedTestDispatcher(testScheduler))

    @Test
    fun `a file with no name of its own is titled after the file`() = runVmTestUnconfined {
        val vm = vm()
        try {
            vm.pick("My Bible.xml", anonymous)

            val ready = assertIs<ConvertPhase.Ready>(vm.phase.first { it is ConvertPhase.Ready })
            assertEquals(BibleXmlFormat.ZEFANIA, ready.detected.format)
            assertEquals("My Bible", vm.title.value)
            assertTrue(vm.abbreviation.value.startsWith("ENG_"), vm.abbreviation.value)
            assertEquals("", vm.fileRights)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `nothing is asked or installed before a file has been read`() = runVmTestUnconfined {
        val repository = LocalBibleRepository(InMemoryFileStorage())
        val vm = vm(repository)
        try {
            assertEquals("", vm.fileRights)

            vm.requestConvert()
            vm.confirmLicence()
            vm.openInBible()

            assertFalse(vm.licencePending.value)
            assertEquals(ConvertPhase.Empty, vm.phase.value)
            assertTrue(repository.index.value.isEmpty)
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `blank title and abbreviation fall back to the file's own name`() = runVmTestUnconfined {
        val repository = LocalBibleRepository(InMemoryFileStorage())
        val vm = vm(repository)
        try {
            vm.pick("bible.xml", anonymous)
            vm.phase.first { it is ConvertPhase.Ready }
            vm.setTitle("   ")
            vm.setAbbreviation("  ")

            vm.requestConvert()
            vm.confirmLicence()

            val installed = assertIs<ConvertPhase.Installed>(vm.phase.first { it is ConvertPhase.Installed })
            assertEquals("Unknown", installed.bible.title)
            assertTrue(installed.bible.abbreviation.isNotBlank(), "an abbreviation is derived from the title")
        } finally {
            tearDown(vm)
        }
    }

    @Test
    fun `the replacement check defaults to the abbreviation being edited`() = runVmTestUnconfined {
        val repository = LocalBibleRepository(InMemoryFileStorage())
        repository.install("ENG_X.spb", "##Title:\tX\n43\tJohn\t21\n-----\nB043C003V016\t43\t3\t16\tOld text")
        val vm = vm(repository)
        try {
            vm.setAbbreviation("eng_x")
            assertTrue(vm.replacesInstalled())

            vm.setAbbreviation("eng_y")
            assertFalse(vm.replacesInstalled())
        } finally {
            tearDown(vm)
        }
    }
}
