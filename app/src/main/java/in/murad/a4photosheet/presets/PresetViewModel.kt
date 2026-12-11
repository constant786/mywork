package `in`.murad.a4photosheet.presets

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel for managing layout presets.
 */
class PresetViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = PresetDatabase.getInstance(getApplication<Application>()).layoutPresetDao()

    private val _presets = MutableLiveData<List<LayoutPreset>>()
    val presets: LiveData<List<LayoutPreset>> = _presets

    fun consumeEvent() { _event.value = null }

    private val _event = MutableLiveData<PresetEvent>()
    val event: LiveData<PresetEvent> = _event

    sealed class PresetEvent {
        data class PresetSaved(val name: String) : PresetEvent()
        data class PresetDeleted(val name: String) : PresetEvent()
        data class Error(val message: String) : PresetEvent()
    }

    init {
        loadPresets()
    }

    private fun loadPresets() {
        viewModelScope.launch {
            dao.getAllPresets().collect { presetList ->
                _presets.postValue(presetList)
            }
        }
    }

    /**
     * Saves a new layout preset.
     */
    fun savePreset(preset: LayoutPreset) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val id = dao.insertPreset(preset)
                _event.postValue(PresetEvent.PresetSaved(preset.name))
            } catch (e: Exception) {
                _event.postValue(PresetEvent.Error("Failed to save preset: ${e.message}"))
            }
        }
    }

    /**
     * Deletes a preset by ID.
     */
    fun deletePreset(preset: LayoutPreset) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                dao.deletePreset(preset)
                _event.postValue(PresetEvent.PresetDeleted(preset.name))
            } catch (e: Exception) {
                _event.postValue(PresetEvent.Error("Failed to delete preset: ${e.message}"))
            }
        }
    }

    /**
     * Gets the standard preset, creating it if it doesn't exist.
     */
    suspend fun getOrCreateStandardPreset(): LayoutPreset {
        val presets = dao.getAllPresets().first()
        return presets.find { it.name == LayoutPreset.STANDARD_PRESET_NAME }
            ?: LayoutPreset.createStandard().also { dao.insertPreset(it) }
    }
}
