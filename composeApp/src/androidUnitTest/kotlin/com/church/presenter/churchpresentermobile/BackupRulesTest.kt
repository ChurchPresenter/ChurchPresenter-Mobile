package com.church.presenter.churchpresentermobile

import com.church.presenter.churchpresentermobile.model.DEVICE_ONLY_PREFS_NAME
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The backup rules name preference files as plain text, so nothing but this notices when a file is
 * renamed and its secrets start going into backups.
 */
class BackupRulesTest {

    private val secretFiles = setOf("$DEVICE_ONLY_PREFS_NAME.xml", "com.google.android.gms.appid.xml")

    private fun parse(path: String): Element =
        DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/androidMain", path)).documentElement

    private fun Element.all(tag: String): List<Element> =
        getElementsByTagName(tag).let { nodes -> (0 until nodes.length).map { nodes.item(it) as Element } }

    private fun Element.excludedPreferences(): Set<String> =
        all("exclude").filter { it.getAttribute("domain") == "sharedpref" }.map { it.getAttribute("path") }.toSet()

    @Test
    fun `older Android leaves the secrets out of a backup`() {
        assertEquals(secretFiles, parse("res/xml/backup_rules.xml").excludedPreferences())
    }

    @Test
    fun `newer Android leaves the secrets out of a backup and a transfer`() {
        val rules = parse("res/xml/data_extraction_rules.xml")

        listOf("cloud-backup", "device-transfer").forEach { way ->
            assertEquals(secretFiles, rules.all(way).single().excludedPreferences(), way)
        }
    }

    @Test
    fun `the manifest points at both sets of rules`() {
        val application = parse("AndroidManifest.xml").all("application").single()

        assertEquals("@xml/backup_rules", application.getAttribute("android:fullBackupContent"))
        assertEquals("@xml/data_extraction_rules", application.getAttribute("android:dataExtractionRules"))
    }
}
