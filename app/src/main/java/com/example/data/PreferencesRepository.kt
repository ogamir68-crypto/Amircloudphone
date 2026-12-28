package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.cloudPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "amir_cloud_config"
)

/**
 * Stores ONLY non-sensitive endpoint configuration URLs, virtual device profiles,
 * per-instance cloud phone data (last app, browser URL, terminal history, APK queue,
 * calculator, stopwatch), workspace state, and TechTok clips/interactions.
 * Passwords and active session bearer tokens are NEVER persisted on disk.
 */
class PreferencesRepository(private val context: Context) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val listType = Types.newParameterizedType(List::class.java, EmulatorInstance::class.java)
    private val instancesAdapter = moshi.adapter<List<EmulatorInstance>>(listType)

    private val instanceStateMapType = Types.newParameterizedType(
        Map::class.java,
        String::class.java,
        InstanceSavedState::class.java,
    )
    private val instanceStateMapAdapter = moshi.adapter<Map<String, InstanceSavedState>>(instanceStateMapType)
    private val workspaceAdapter = moshi.adapter(AppWorkspaceSnapshot::class.java)

    private val techTokListType = Types.newParameterizedType(List::class.java, TechTokClip::class.java)
    private val techTokClipsAdapter = moshi.adapter<List<TechTokClip>>(techTokListType)

    private object Keys {
        val CONTROL_API_URL = stringPreferencesKey("control_api_url")
        val DIRECT_STREAM_URL = stringPreferencesKey("direct_stream_url")
        val EMULATOR_INSTANCES_JSON = stringPreferencesKey("emulator_instances_json")
        val ACTIVE_INSTANCE_ID = stringPreferencesKey("active_instance_id")
        val INSTANCE_STATES_MAP_JSON = stringPreferencesKey("instance_states_map_json")
        val WORKSPACE_SNAPSHOT_JSON = stringPreferencesKey("workspace_snapshot_json")
        val TECHTOK_CLIPS_JSON = stringPreferencesKey("techtok_clips_json")
        val TECHTOK_FILTER = stringPreferencesKey("techtok_filter")
        val TECHTOK_CATEGORY = stringPreferencesKey("techtok_category")
    }

    val backendConfigFlow: Flow<BackendConfig> = context.cloudPrefsDataStore.data.map { prefs ->
        val defaultApi = BuildConfig.CLOUD_BACKEND_URL.takeIf { it.isNotBlank() }.orEmpty()
        BackendConfig(
            controlApiUrl = prefs[Keys.CONTROL_API_URL].orEmpty().ifBlank { defaultApi },
            directStreamUrl = prefs[Keys.DIRECT_STREAM_URL].orEmpty(),
        )
    }

    val instancesFlow: Flow<List<EmulatorInstance>> = context.cloudPrefsDataStore.data.map { prefs ->
        val json = prefs[Keys.EMULATOR_INSTANCES_JSON]
        val parsed = if (!json.isNullOrBlank()) {
            runCatching { instancesAdapter.fromJson(json) }.getOrNull()
        } else null
        if (parsed.isNullOrEmpty()) defaultInstances() else parsed
    }

    val activeInstanceIdFlow: Flow<String> = context.cloudPrefsDataStore.data.map { prefs ->
        prefs[Keys.ACTIVE_INSTANCE_ID].orEmpty().ifBlank { DEFAULT_PRIMARY_ID }
    }

    suspend fun loadInstanceStates(): Map<String, InstanceSavedState> {
        val prefs = context.cloudPrefsDataStore.data.first()
        val json = prefs[Keys.INSTANCE_STATES_MAP_JSON]
        return if (!json.isNullOrBlank()) {
            runCatching { instanceStateMapAdapter.fromJson(json) }.getOrNull().orEmpty()
        } else emptyMap()
    }

    suspend fun saveInstanceStates(states: Map<String, InstanceSavedState>) {
        context.cloudPrefsDataStore.edit { prefs ->
            prefs[Keys.INSTANCE_STATES_MAP_JSON] = instanceStateMapAdapter.toJson(states)
        }
    }

    suspend fun loadWorkspaceSnapshot(): AppWorkspaceSnapshot? {
        val prefs = context.cloudPrefsDataStore.data.first()
        val json = prefs[Keys.WORKSPACE_SNAPSHOT_JSON]
        return if (!json.isNullOrBlank()) {
            runCatching { workspaceAdapter.fromJson(json) }.getOrNull()
        } else null
    }

    suspend fun saveWorkspaceSnapshot(snapshot: AppWorkspaceSnapshot) {
        context.cloudPrefsDataStore.edit { prefs ->
            prefs[Keys.WORKSPACE_SNAPSHOT_JSON] = workspaceAdapter.toJson(snapshot)
        }
    }

    suspend fun loadTechTokData(): Triple<List<TechTokClip>, TechTokFeedFilter, TechTokCategory?> {
        val prefs = context.cloudPrefsDataStore.data.first()
        val clipsJson = prefs[Keys.TECHTOK_CLIPS_JSON]
        val parsedClips = if (!clipsJson.isNullOrBlank()) {
            runCatching { techTokClipsAdapter.fromJson(clipsJson) }.getOrNull()
        } else null
        val clips = if (parsedClips.isNullOrEmpty()) TechTokCatalog.defaultClips() else parsedClips
        val filter = TechTokFeedFilter.entries.firstOrNull { it.name == prefs[Keys.TECHTOK_FILTER] }
            ?: TechTokFeedFilter.FOR_YOU
        val category = TechTokCategory.entries.firstOrNull { it.name == prefs[Keys.TECHTOK_CATEGORY] }
        return Triple(clips, filter, category)
    }

    suspend fun saveTechTokData(
        clips: List<TechTokClip>,
        filter: TechTokFeedFilter,
        category: TechTokCategory?,
    ) {
        context.cloudPrefsDataStore.edit { prefs ->
            prefs[Keys.TECHTOK_CLIPS_JSON] = techTokClipsAdapter.toJson(clips.take(50))
            prefs[Keys.TECHTOK_FILTER] = filter.name
            if (category == null) {
                prefs.remove(Keys.TECHTOK_CATEGORY)
            } else {
                prefs[Keys.TECHTOK_CATEGORY] = category.name
            }
        }
    }

    suspend fun saveConfig(controlApiUrl: String, directStreamUrl: String) {
        context.cloudPrefsDataStore.edit { prefs ->
            prefs[Keys.CONTROL_API_URL] = controlApiUrl
            prefs[Keys.DIRECT_STREAM_URL] = directStreamUrl
        }
    }

    suspend fun clearConfig() {
        context.cloudPrefsDataStore.edit { prefs ->
            prefs.remove(Keys.CONTROL_API_URL)
            prefs.remove(Keys.DIRECT_STREAM_URL)
        }
    }

    suspend fun saveInstances(instances: List<EmulatorInstance>, activeId: String) {
        context.cloudPrefsDataStore.edit { prefs ->
            prefs[Keys.EMULATOR_INSTANCES_JSON] = instancesAdapter.toJson(instances)
            prefs[Keys.ACTIVE_INSTANCE_ID] = activeId
        }
    }

    companion object {
        const val DEFAULT_PRIMARY_ID = "amir-phone-1"

        fun defaultInstances(): List<EmulatorInstance> = listOf(
            EmulatorInstance(
                id = DEFAULT_PRIMARY_ID,
                name = "Amir Phone #1",
                androidVersionLabel = "Android 12 (Redroid)",
                ramGb = 4,
                storageGb = 32,
                presetName = DisplayPreset.BALANCED_720P.name,
                regionLabel = "Primary Cloud",
            ),
            EmulatorInstance(
                id = "amir-phone-2",
                name = "Amir HD Node",
                androidVersionLabel = "Android 13 (Redroid)",
                ramGb = 6,
                storageGb = 64,
                presetName = DisplayPreset.HD_1080P.name,
                regionLabel = "High-FPS Profile",
            ),
        )
    }
}
