package com.est8.selftools.codelocator.mcp.settings

import com.est8.selftools.codelocator.mcp.server.CodeLocatorMcpServerService
import com.intellij.openapi.options.Configurable
import com.intellij.openapi.options.ConfigurationException
import javax.swing.JComponent

class CodeLocatorMcpSettingsConfigurable : Configurable {

    private var settingsComponent: CodeLocatorMcpSettingsComponent? = null

    override fun getDisplayName(): String = "CodeLocator MCP"

    override fun createComponent(): JComponent {
        val settings = CodeLocatorMcpSettings.getInstance()
        val component = CodeLocatorMcpSettingsComponent()
        component.toolsEnabled = settings.enabled
        component.refreshStatus()
        settingsComponent = component
        return component.panel()
    }

    override fun isModified(): Boolean {
        val component = settingsComponent ?: return false
        val settings = CodeLocatorMcpSettings.getInstance()
        return component.toolsEnabled != settings.enabled
    }

    @Throws(ConfigurationException::class)
    override fun apply() {
        val component = settingsComponent ?: return
        try {
            CodeLocatorMcpServerService.getInstance().applySettings(component.toolsEnabled)
        } catch (exception: Exception) {
            throw ConfigurationException(exception.message ?: "Failed to apply MCP server settings.")
        }

        val settings = CodeLocatorMcpSettings.getInstance()
        settings.enabled = component.toolsEnabled
        component.refreshStatus()
    }

    override fun reset() {
        val component = settingsComponent ?: return
        val settings = CodeLocatorMcpSettings.getInstance()
        component.toolsEnabled = settings.enabled
        component.refreshStatus()
    }

    override fun disposeUIResources() {
        settingsComponent = null
    }
}
