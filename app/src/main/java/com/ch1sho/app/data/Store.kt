package com.ch1sho.app.data

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.dataStoreFile
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream

private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = false
}

/** DataStore 的序列化：一份 JSON 文件（files/datastore/ch1sho.json），只在本機。 */
object AppDataSerializer : Serializer<AppData> {
    override val defaultValue: AppData = AppData()

    override suspend fun readFrom(input: InputStream): AppData = try {
        migrate(json.decodeFromString(AppData.serializer(), input.readBytes().decodeToString()))
    } catch (e: SerializationException) {
        throw CorruptionException("ch1sho.json 讀不出來", e)
    } catch (e: IllegalArgumentException) {
        throw CorruptionException("ch1sho.json 讀不出來", e)
    }

    override suspend fun writeTo(t: AppData, output: OutputStream) {
        output.write(json.encodeToString(AppData.serializer(), t).encodeToByteArray())
    }

    /** 資料結構升級：version 比現在舊的，依序轉換。目前只有第 1 版。 */
    private fun migrate(d: AppData): AppData = if (d.version < AppData.CURRENT_VERSION) d.copy(version = AppData.CURRENT_VERSION) else d
}

/**
 * 資料的唯一入口。所有規則都是純函式（data/Rules.kt 等），這裡只負責讀寫。
 * 同意之前不寫入個人資料：開場 N2 之前只會寫開場進度（第幾步、抽到哪個開場），不是個人資料。
 */
class Repo(private val context: Context) {
    private val store: DataStore<AppData> = DataStoreFactory.create(
        serializer = AppDataSerializer,
        corruptionHandler = androidx.datastore.core.handlers.ReplaceFileCorruptionHandler { AppData() },
        produceFile = { context.dataStoreFile("ch1sho.json") },
    )

    val data: Flow<AppData> = store.data

    suspend fun update(f: (AppData) -> AppData): AppData = store.updateData(f)

    /**
     * 初始化並刪除所有資料：DataStore 換回空白預設值，清掉 files／cache 裡的其他檔案，收掉所有通知。
     * 已排的提醒由 AppViewModel.deleteAll 先取消（Reminders.cancelAll）。
     */
    suspend fun deleteAll() {
        store.updateData { AppData() }
        val keep = context.dataStoreFile("ch1sho.json").canonicalFile
        context.filesDir.walkBottomUp().forEach { f ->
            val c = f.canonicalFile
            if (c != keep && c != context.filesDir.canonicalFile && c != keep.parentFile) f.delete()
        }
        context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
        NotificationManagerCompat.from(context).cancelAll()
    }
}
