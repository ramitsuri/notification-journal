package com.ramitsuri.notificationjournal.core.utils

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import okio.Path.Companion.toOkioPath
import java.nio.file.Paths
import java.util.UUID

fun getTestDataKeyValueStore(): KeyValueStoreV2 {
    val dir = Paths.get(Constants.BASE_DIR)
    dir.toFile().mkdirs()
    val dataStore =
        PreferenceDataStoreFactory.createWithPath(
            produceFile = {
                dir.resolve("${UUID.randomUUID()}.preferences_pb").toOkioPath()
            },
        )
    return DataStoreKeyValueStore(dataStore)
}
