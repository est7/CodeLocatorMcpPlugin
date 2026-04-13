package com.est8.selftools.codelocator.mcp.settings

import com.est8.selftools.codelocator.mcp.bridge.CodeLocatorBridge
import com.est8.selftools.codelocator.mcp.server.CodeLocatorMcpServerService
import com.intellij.ui.components.JBCheckBox
import com.intellij.ui.components.JBLabel
import com.intellij.util.ui.FormBuilder
import com.intellij.util.ui.JBUI
import javax.swing.JComponent
import javax.swing.JPanel

class CodeLocatorMcpSettingsComponent {

    private val enableBridgeCheckBox = JBCheckBox("Enable CodeLocator MCP tools")
    private val descriptionLabel = JBLabel(
        "This switch controls whether this plugin exposes CodeLocator tools through JetBrains MCP. It does not change the official CodeLocator plugin state."
    )
    private val pluginStatusLabel = JBLabel()
    private val runtimeStatusLabel = JBLabel()
    private val panel = FormBuilder.createFormBuilder()
        .addComponent(enableBridgeCheckBox)
        .addComponent(descriptionLabel)
        .addVerticalGap(JBUI.scale(12))
        .addLabeledComponent(JBLabel("MCP runtime:"), runtimeStatusLabel, 1, false)
        .addLabeledComponent(JBLabel("Official CodeLocator plugin:"), pluginStatusLabel, 1, false)
        .addComponentFillVertically(JPanel(), 0)
        .panel

    fun panel(): JComponent = panel

    var toolsEnabled: Boolean
        get() = enableBridgeCheckBox.isSelected
        set(value) {
            enableBridgeCheckBox.isSelected = value
        }

    fun refreshStatus() {
        val runtimeSnapshot = runCatching {
            CodeLocatorMcpServerService.getInstance().runtimeSnapshot()
        }.getOrNull()
        pluginStatusLabel.text = CodeLocatorBridge.getInstallationStatus()
        runtimeStatusLabel.text = when {
            runtimeSnapshot == null -> "Unavailable"
            !runtimeSnapshot.enabled -> "Disabled"
            runtimeSnapshot.running -> "Enabled"
            !runtimeSnapshot.lastError.isNullOrBlank() -> "Error: ${runtimeSnapshot.lastError}"
            else -> "Stopped"
        }
    }
}
