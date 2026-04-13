package com.est8.selftools.codelocator.mcp.server

import com.intellij.mcpserver.McpToolCallResult
import com.intellij.mcpserver.McpToolCallResultContent
import com.intellij.mcpserver.McpToolset
import com.intellij.mcpserver.annotations.McpDescription
import com.intellij.mcpserver.annotations.McpTool
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class CodeLocatorMcpToolset : McpToolset {
    private val toolService = CodeLocatorMcpToolService(CodeLocatorMcpServerService.getInstance())
    private val json = Json {
        explicitNulls = false
        encodeDefaults = true
    }

    @McpTool(name = "codelocator_bridge_status")
    @McpDescription(description = "Get CodeLocator bridge runtime status. / 获取 CodeLocator 桥接运行状态。")
    fun codelocator_bridge_status(): McpToolCallResult =
        successResult(json.encodeToString(RuntimeSnapshot.serializer(), toolService.bridgeStatus()))

    @McpTool(name = "codelocator_list_projects")
    @McpDescription(description = "List IDE projects visible to CodeLocator. / 列出 CodeLocator 当前可见的 IDE 项目。")
    fun codelocator_list_projects(): McpToolCallResult =
        successResult(json.encodeToString(ListProjectsResult.serializer(), toolService.listProjects()))

    @McpTool(name = "codelocator_grab")
    @McpDescription(description = "Trigger a fresh CodeLocator grab. / 触发一次新的 CodeLocator 抓取。")
    fun codelocator_grab(
        @McpDescription(description = "Absolute project path when multiple projects are open. / 多项目打开时的绝对项目路径。")
        projectPath: String? = null,
        @McpDescription(description = "Stop animations before grab. / 抓取前是否停止动画。")
        stopAnim: Boolean = false,
    ): McpToolCallResult =
        result(toolService.requestGrab(projectPath, stopAnim), GrabResponse.serializer())

    @McpTool(name = "codelocator_get_app_info")
    @McpDescription(description = "Get application metadata from the latest grab. / 获取最近一次抓取中的应用元数据。")
    fun codelocator_get_app_info(
        @McpDescription(description = "Absolute project path when multiple projects are open. / 多项目打开时的绝对项目路径。")
        projectPath: String? = null,
    ): McpToolCallResult =
        result(toolService.getAppInfo(projectPath), AppInfoResult.serializer())

    @McpTool(name = "codelocator_get_activity_info")
    @McpDescription(description = "Get current activity summary from the latest grab. / 获取最近一次抓取中的当前 Activity 摘要。")
    fun codelocator_get_activity_info(
        @McpDescription(description = "Absolute project path when multiple projects are open. / 多项目打开时的绝对项目路径。")
        projectPath: String? = null,
    ): McpToolCallResult =
        result(toolService.getActivityInfo(projectPath), ActivityInfoResult.serializer())

    @McpTool(name = "codelocator_get_view_tree")
    @McpDescription(description = "Get the view hierarchy tree from the latest grab. / 获取最近一次抓取的视图树。")
    fun codelocator_get_view_tree(
        @McpDescription(description = "Absolute project path when multiple projects are open. / 多项目打开时的绝对项目路径。")
        projectPath: String? = null,
        @McpDescription(description = "Maximum child traversal depth. / 最大子节点遍历深度。")
        maxDepth: Int = 4,
    ): McpToolCallResult =
        result(toolService.getViewTree(projectPath, maxDepth), ViewTreeResult.serializer())

    @McpTool(name = "codelocator_find_view")
    @McpDescription(description = "Find a view by memAddr, id, or text. / 按 memAddr、id 或文本查找视图。")
    fun codelocator_find_view(
        @McpDescription(description = "Absolute project path when multiple projects are open. / 多项目打开时的绝对项目路径。")
        projectPath: String? = null,
        @McpDescription(description = "View memory address. / 视图内存地址。")
        memAddr: String? = null,
        @McpDescription(description = "Android view id string. / Android 视图 id 字符串。")
        viewId: String? = null,
        @McpDescription(description = "Visible text content. / 可见文本内容。")
        text: String? = null,
    ): McpToolCallResult =
        result(toolService.findView(projectPath, viewId, text, memAddr), FindViewResult.serializer())

    @McpTool(name = "codelocator_get_view_detail")
    @McpDescription(description = "Get detailed properties for a specific view. / 获取指定视图的详细属性。")
    fun codelocator_get_view_detail(
        @McpDescription(description = "Absolute project path when multiple projects are open. / 多项目打开时的绝对项目路径。")
        projectPath: String? = null,
        @McpDescription(description = "Target view memory address. / 目标视图的内存地址。")
        memAddr: String,
    ): McpToolCallResult =
        result(toolService.getViewDetail(projectPath, memAddr), ViewDetailResult.serializer())

    @McpTool(name = "codelocator_get_fragment_tree")
    @McpDescription(description = "Get fragment hierarchy from the latest grab. / 获取最近一次抓取中的 Fragment 树。")
    fun codelocator_get_fragment_tree(
        @McpDescription(description = "Absolute project path when multiple projects are open. / 多项目打开时的绝对项目路径。")
        projectPath: String? = null,
    ): McpToolCallResult =
        result(toolService.getFragmentTree(projectPath), FragmentTreeResult.serializer())

    @McpTool(name = "codelocator_get_file_tree")
    @McpDescription(description = "Get application file tree from the latest grab. / 获取最近一次抓取中的应用文件树。")
    fun codelocator_get_file_tree(
        @McpDescription(description = "Absolute project path when multiple projects are open. / 多项目打开时的绝对项目路径。")
        projectPath: String? = null,
        @McpDescription(description = "Maximum child traversal depth. / 最大子节点遍历深度。")
        maxDepth: Int = 3,
    ): McpToolCallResult =
        result(toolService.getFileTree(projectPath, maxDepth), FileTreeResult.serializer())

    @McpTool(name = "codelocator_get_extra_info")
    @McpDescription(description = "Get custom extra info grouped by tag. / 获取按 tag 分组的自定义扩展信息。")
    fun codelocator_get_extra_info(
        @McpDescription(description = "Absolute project path when multiple projects are open. / 多项目打开时的绝对项目路径。")
        projectPath: String? = null,
        @McpDescription(description = "Optional extra tag filter. / 可选的 extra tag 过滤条件。")
        tag: String? = null,
    ): McpToolCallResult =
        result(toolService.getExtraInfo(projectPath, tag), ExtraInfoResult.serializer())

    private fun <T> result(payload: T, serializer: kotlinx.serialization.KSerializer<T>): McpToolCallResult {
        val text = json.encodeToString(serializer, payload)
        val isError = when (payload) {
            is GrabResponse -> !payload.ok
            is AppInfoResult -> !payload.ok
            is ActivityInfoResult -> !payload.ok
            is ViewTreeResult -> !payload.ok
            is FindViewResult -> !payload.ok
            is ViewDetailResult -> !payload.ok
            is FragmentTreeResult -> !payload.ok
            is FileTreeResult -> !payload.ok
            is ExtraInfoResult -> !payload.ok
            else -> false
        }
        return McpToolCallResult(arrayOf(McpToolCallResultContent.Text(text)), null, isError)
    }

    private fun successResult(text: String): McpToolCallResult =
        McpToolCallResult(arrayOf(McpToolCallResultContent.Text(text)), null, false)
}
