package com.ramitsuri.notificationjournal.core.data.migrations

import androidx.room.util.TableInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class MigrationFrom18To19Test : BaseMigrationTest() {
    @Test
    fun testReferenceNotesTableCreated() {
        try {
            // Arrange
            createDatabase(18)

            // Act
            val dbV19 = runMigrationAndValidate(19, MigrationFrom18To19())
            val tableInfoV19 = TableInfo.read(dbV19, "reference_notes")
            assertNotNull(tableInfoV19)
            assertTrue(tableInfoV19.columns.any { it.value.name == "id" })
            assertTrue(tableInfoV19.columns.any { it.value.name == "topic" })
            assertTrue(tableInfoV19.columns.any { it.value.name == "text" })
            assertTrue(tableInfoV19.columns.any { it.value.name == "created_at" })
            assertTrue(tableInfoV19.columns.any { it.value.name == "updated_at" })
            assertTrue(tableInfoV19.columns.any { it.value.name == "deleted" })
            assertTrue(tableInfoV19.columns.any { it.value.name == "uploaded" })

            val deletedCol = tableInfoV19.columns["deleted"]
            assertNotNull(deletedCol)
            assertEquals("0", deletedCol?.defaultValue)

            val uploadedCol = tableInfoV19.columns["uploaded"]
            assertNotNull(uploadedCol)
            assertEquals("0", uploadedCol?.defaultValue)
        } catch (e: Exception) {
            fail(e.message)
        }
    }
}
