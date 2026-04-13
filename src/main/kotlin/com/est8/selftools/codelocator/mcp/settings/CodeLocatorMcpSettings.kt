package com.est8.selftools.codelocator.mcp.settings

import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage

@State(
    name = "com.est8.selftools.codelocator.mcp.settings.CodeLocatorMcpSettings",
    storages = [Storage("CodeLocatorMcpPlugin.xml")]
)
class CodeLocatorMcpSettings : PersistentStateComponent<CodeLocatorMcpSettings.StateData> {

    data class StateData(
        var enabled: Boolean = false
    )

    private var state = StateData()

    var enabled: Boolean
        get() = state.enabled
        set(value) {
            state.enabled = value
        }

    override fun getState(): StateData = state

    override fun loadState(state: StateData) {
        this.state = state
    }

    companion object {
        fun getInstance(): CodeLocatorMcpSettings {
            return ApplicationManager.getApplication().getService(CodeLocatorMcpSettings::class.java)
        }
    }
}
