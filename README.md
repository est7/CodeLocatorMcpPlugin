# CodeLocator MCP Plugin

<!-- Plugin description -->
Companion JetBrains plugin for MCP integration with CodeLocator.
It adds an IDE Settings page and exposes CodeLocator tools through the JetBrains MCP Server plugin without modifying the upstream CodeLocator plugin.
<!-- Plugin description end -->

## Purpose

This plugin is intentionally separate from the upstream `CodeLocator` plugin. It adds a dedicated Settings page and registers MCP tools into the JetBrains MCP Server plugin so agents can call CodeLocator functions directly.

The build targets IntelliJ IDEA Community `2025.2.5` with bundled `com.intellij.mcpServer`, which matches the latest `McpToolset` API used by current MCP extension examples.

Current scope:

- Adds `Settings | Tools | CodeLocator MCP`
- Persists a global `Enable CodeLocator MCP tools` switch
- Registers MCP tools into the JetBrains MCP Server plugin
- Detects whether the official `CodeLocator` plugin is installed
- Exposes MCP tools `bridge_status`, `list_projects`, and `request_grab`

## Project Structure

- `src/main/kotlin/com/est8/selftools/codelocator/mcp/settings`: persisted settings and Settings UI
- `src/main/kotlin/com/est8/selftools/codelocator/mcp/bridge`: runtime adapter to the official CodeLocator plugin
- `src/main/resources/META-INF/plugin.xml`: plugin metadata and extension registration

## Build

```bash
./gradlew buildPlugin
```

## Run Locally

```bash
./gradlew runIde
```

If the official CodeLocator plugin is not installed in the sandbox IDE, this plugin still loads, but MCP requests that require CodeLocator data will fail and the Settings page will show the missing-plugin status.

## Manual Verification

1. Run `./gradlew runIde`.
2. Open `Settings | Tools | CodeLocator MCP`.
3. Toggle `Enable CodeLocator MCP tools`, click `Apply`, reopen Settings, and confirm the state persists.
4. In the JetBrains MCP Server plugin or IDE-integrated MCP UI, verify the following tools appear:
   - `bridge_status`
   - `list_projects`
   - `request_grab`
