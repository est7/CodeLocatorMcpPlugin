package com.est8.selftools.codelocator.mcp.startup

import com.est8.selftools.codelocator.mcp.bridge.CodeLocatorBridge
import com.est8.selftools.codelocator.mcp.server.CodeLocatorMcpServerService
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.extensions.ExtensionPointName
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.StartupActivity

class CodeLocatorMcpStartupActivity : StartupActivity, DumbAware {

    private val log = Logger.getInstance(CodeLocatorMcpStartupActivity::class.java)

    override fun runActivity(project: Project) {
        log.info("Startup: project='${project.name}', path='${project.basePath}'")
        CodeLocatorBridge.probe()
        logMcpToolExtensions()
        CodeLocatorMcpServerService.getInstance().syncFromSettings()
    }

    private fun logMcpToolExtensions() {
        runCatching {
            val ep = ExtensionPointName<Any>("com.intellij.mcpServer.mcpToolset")
            val extensions = ep.extensionList
            log.info("MCP toolsets: count=${extensions.size}, classes=${extensions.joinToString { it.javaClass.name }}")
        }.onFailure { log.warn("MCP extension scan failed", it) }
    }
}
