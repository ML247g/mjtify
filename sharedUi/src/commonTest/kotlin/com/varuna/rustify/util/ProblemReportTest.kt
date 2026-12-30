package com.varuna.rustify.util

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProblemReportTest {
    @Test
    fun aReportHasNoSecretAndNoAccountName() {
        val log = "GET https://x.test/a?token=abcdef\nsp_dc=abcdefgh\nopen C:\\Users\\somebody\\Music\\a.mp3\nopen /home/somebody/a.mp3"
        val report = ProblemReport.compose("mjtify 1", " It stops ", null, log)
        assertTrue(report.startsWith("It stops\n\nmjtify 1\n\nLog:\n"), report)
        assertFalse("abcdef" in report || "somebody" in report, report)
        assertContains(report, "a.mp3")
    }

    @Test
    fun onlyTheEndOfALongLogGoes() {
        val report = ProblemReport.compose("a", "", "boom", (1..1_000).joinToString("\n") { "line $it." })
        assertContains(report, "Last crash:\nboom")
        assertContains(report, "line 1000.")
        assertFalse("line 500." in report)
    }

    @Test
    fun theAddressStaysWithinWhatGitHubTakes() {
        val address = ProblemReport.issueAddress("ñ\n& 日本 ".repeat(3_000))
        assertTrue(address.length <= 7_000, "${address.length}")
        assertEquals("https://github.com/ML247g/mjtify/issues/new?body=a%20%26%20b", ProblemReport.issueAddress("a & b"))
    }
}
