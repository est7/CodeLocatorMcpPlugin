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
    @McpDescription(description = "Check whether the CodeLocator MCP bridge is enabled and running, and whether the upstream CodeLocator plugin is installed. Returns enabled/running flags, port, baseUrl, lastError, and the list of open projects with their paths. Use this to diagnose connection problems or verify prerequisites before calling other tools. / 检查 CodeLocator MCP 桥接是否启用并运行、上游插件是否已安装。返回启用/运行状态、端口、baseUrl、lastError 以及已打开项目列表。用于诊断连接问题或在调用其他工具前确认前提条件。")
    fun codelocator_bridge_status(): McpToolCallResult =
        successResult(json.encodeToString(RuntimeSnapshot.serializer(), toolService.bridgeStatus()))

    @McpTool(name = "codelocator_list_projects")
    @McpDescription(description = "List all IDE projects currently open and visible to CodeLocator, including their names and absolute paths. Returns bridgeEnabled, bridgeRunning, and a projects array. Use this to discover available projectPath values when multiple projects are open. / 列出当前 IDE 中所有已打开且对 CodeLocator 可见的项目，含名称和绝对路径。返回 bridgeEnabled、bridgeRunning 以及 projects 数组。用于多项目场景下获取可用的 projectPath 值。")
    fun codelocator_list_projects(): McpToolCallResult =
        successResult(json.encodeToString(ListProjectsResult.serializer(), toolService.listProjects()))

    @McpTool(name = "codelocator_grab")
    @McpDescription(description = "Trigger a fresh UI snapshot (grab) from the connected Android device. Must be called before any data-retrieval tools (get_app_info, get_view_tree, etc.) to capture the current screen state. Returns ok, projectName, projectPath, and stopAnim. Set stopAnim=true to freeze animations for a stable snapshot. / 从已连接的 Android 设备触发一次新的 UI 快照（grab）。在调用任何数据读取类工具（get_app_info、get_view_tree 等）之前必须先调用此工具以获取当前屏幕状态。返回 ok、projectName、projectPath、stopAnim。设置 stopAnim=true 可冻结动画以获得稳定快照。")
    fun codelocator_grab(
        @McpDescription(description = "Absolute project path to target when multiple projects are open; omit if only one project is open. / 多项目打开时指定目标项目的绝对路径；仅一个项目时可省略。")
        projectPath: String? = null,
        @McpDescription(description = "If true, stop animations on the device before grabbing to get a stable snapshot. / 为 true 时在抓取前停止设备动画，以获得稳定快照。")
        stopAnim: Boolean = false,
    ): McpToolCallResult =
        result(toolService.requestGrab(projectPath, stopAnim), GrabResponse.serializer())

    @McpTool(name = "codelocator_get_app_info")
    @McpDescription(description = "Get application-level metadata from the latest grab: package name, CodeLocator SDK version, screen dimensions (logical and physical), density, orientation, status/navigation bar heights, Android API level, device model, debug flag, and available data flags (hasActivity, hasFileTree, extraTags). Requires a prior codelocator_grab call. / 从最近一次 grab 中获取应用级元数据：包名、CodeLocator SDK 版本、逻辑和物理屏幕尺寸、density、屏幕方向、状态栏/导航栏高度、Android API 级别、设备型号、调试标志，以及数据可用性标志（hasActivity、hasFileTree、extraTags）。需要先调用 codelocator_grab。")
    fun codelocator_get_app_info(
        @McpDescription(description = "Absolute project path to target when multiple projects are open; omit if only one project is open. / 多项目打开时指定目标项目的绝对路径；仅一个项目时可省略。")
        projectPath: String? = null,
    ): McpToolCallResult =
        result(toolService.getAppInfo(projectPath), AppInfoResult.serializer())

    @McpTool(name = "codelocator_get_activity_info")
    @McpDescription(description = "Get a summary of the current Activity from the latest grab: full class name, memory address, how it was started (startInfo), fragment count, and decor view count. Use this to identify which screen is currently displayed and how it was opened. Requires a prior codelocator_grab call. / 从最近一次 grab 中获取当前 Activity 的摘要：完整类名、内存地址、启动方式（startInfo）、Fragment 数量和 DecorView 数量。用于识别当前显示的页面及其打开方式。需要先调用 codelocator_grab。")
    fun codelocator_get_activity_info(
        @McpDescription(description = "Absolute project path to target when multiple projects are open; omit if only one project is open. / 多项目打开时指定目标项目的绝对路径；仅一个项目时可省略。")
        projectPath: String? = null,
    ): McpToolCallResult =
        result(toolService.getActivityInfo(projectPath), ActivityInfoResult.serializer())

    @McpTool(name = "codelocator_get_view_tree")
    @McpDescription(description = "Get the full view hierarchy tree from the latest grab as nested ViewNode objects. Each node includes memAddr, className, idStr, visibility, text, layout bounds (left/top/right/bottom), childCount, and children. Use memAddr values from this tree as input to get_view_detail, find_view, mark_view, or resolve_jump. Requires a prior codelocator_grab call. / 从最近一次 grab 中获取完整的视图层级树，以嵌套 ViewNode 结构返回。每个节点包含 memAddr、className、idStr、visibility、text、布局边界（left/top/right/bottom）、childCount 和 children。将此树中的 memAddr 作为 get_view_detail、find_view、mark_view 或 resolve_jump 的输入。需要先调用 codelocator_grab。")
    fun codelocator_get_view_tree(
        @McpDescription(description = "Absolute project path to target when multiple projects are open; omit if only one project is open. / 多项目打开时指定目标项目的绝对路径；仅一个项目时可省略。")
        projectPath: String? = null,
        @McpDescription(description = "Maximum depth of children to traverse (default 4). Increase for deep hierarchies; decrease to reduce response size. / 遍历子节点的最大深度（默认 4）。层级较深时可调大；需减小响应体积时可调小。")
        maxDepth: Int = 4,
    ): McpToolCallResult =
        result(toolService.getViewTree(projectPath, maxDepth), ViewTreeResult.serializer())

    @McpTool(name = "codelocator_find_view")
    @McpDescription(description = "Search for a specific view in the latest grab by memAddr, Android resource id string (viewId), or visible text content. Returns the matching view's full detail properties (same fields as get_view_detail). Provide at least one of memAddr, viewId, or text. Requires a prior codelocator_grab call. / 在最近一次 grab 中按 memAddr、Android 资源 id 字符串（viewId）或可见文本内容搜索指定视图。返回匹配视图的完整详细属性（字段与 get_view_detail 相同）。至少提供 memAddr、viewId 或 text 之一。需要先调用 codelocator_grab。")
    fun codelocator_find_view(
        @McpDescription(description = "Absolute project path to target when multiple projects are open; omit if only one project is open. / 多项目打开时指定目标项目的绝对路径；仅一个项目时可省略。")
        projectPath: String? = null,
        @McpDescription(description = "View memory address (unique identifier within this grab session). / 视图内存地址（本次 grab 会话的唯一标识符）。")
        memAddr: String? = null,
        @McpDescription(description = "Android resource id string, e.g. com.example.app:id/tv_title. / Android 资源 id 字符串，例如 com.example.app:id/tv_title。")
        viewId: String? = null,
        @McpDescription(description = "Visible text content displayed by the view. / 视图显示的可见文本内容。")
        text: String? = null,
    ): McpToolCallResult =
        result(toolService.findView(projectPath, viewId, text, memAddr), FindViewResult.serializer())

    @McpTool(name = "codelocator_get_view_detail")
    @McpDescription(description = "Get all properties of a specific view by its memAddr from the latest grab. Returns the complete ViewDetail including layout bounds, draw bounds, scroll offsets, scale/translation/pivot, padding, margin, layoutParams, interaction flags (isClickable, isEnabled, etc.), background color, text properties, and code-location tags (clickTag, touchTag, xmlTag, viewHolderTag, adapterTag, drawableTag). Use memAddr from get_view_tree or find_view. Requires a prior codelocator_grab call. / 通过 memAddr 从最近一次 grab 中获取指定视图的所有属性。返回完整的 ViewDetail，包括布局边界、绘制边界、滚动偏移、缩放/平移/锚点、内边距、外边距、layoutParams、交互标志（isClickable、isEnabled 等）、背景色、文字属性，以及代码位置标签（clickTag、touchTag、xmlTag、viewHolderTag、adapterTag、drawableTag）。memAddr 来自 get_view_tree 或 find_view。需要先调用 codelocator_grab。")
    fun codelocator_get_view_detail(
        @McpDescription(description = "Absolute project path to target when multiple projects are open; omit if only one project is open. / 多项目打开时指定目标项目的绝对路径；仅一个项目时可省略。")
        projectPath: String? = null,
        @McpDescription(description = "Target view memory address from get_view_tree or find_view. / 来自 get_view_tree 或 find_view 的目标视图内存地址。")
        memAddr: String,
    ): McpToolCallResult =
        result(toolService.getViewDetail(projectPath, memAddr), ViewDetailResult.serializer())

    @McpTool(name = "codelocator_get_fragment_tree")
    @McpDescription(description = "Get the Fragment hierarchy from the latest grab as nested FragmentNode objects. Each node includes className, memAddr, tag, id, isVisible, isAdded, userVisibleHint, and children. Use this to understand the Fragment stack and identify which Fragment is currently visible. Requires a prior codelocator_grab call. / 从最近一次 grab 中获取 Fragment 层级树，以嵌套 FragmentNode 结构返回。每个节点包含 className、memAddr、tag、id、isVisible、isAdded、userVisibleHint 和 children。用于了解 Fragment 栈并识别当前可见的 Fragment。需要先调用 codelocator_grab。")
    fun codelocator_get_fragment_tree(
        @McpDescription(description = "Absolute project path to target when multiple projects are open; omit if only one project is open. / 多项目打开时指定目标项目的绝对路径；仅一个项目时可省略。")
        projectPath: String? = null,
    ): McpToolCallResult =
        result(toolService.getFragmentTree(projectPath), FragmentTreeResult.serializer())

    @McpTool(name = "codelocator_get_file_tree")
    @McpDescription(description = "Get the application's sandbox file tree from the latest grab as nested FileNode objects. Each node includes name, absolutePath, length, isDirectory, lastModified, childCount, and children. Use this to inspect files the app has written to its data directory. Requires a prior codelocator_grab call. / 从最近一次 grab 中获取应用沙盒文件树，以嵌套 FileNode 结构返回。每个节点包含 name、absolutePath、length、isDirectory、lastModified、childCount 和 children。用于检查应用写入其数据目录的文件。需要先调用 codelocator_grab。")
    fun codelocator_get_file_tree(
        @McpDescription(description = "Absolute project path to target when multiple projects are open; omit if only one project is open. / 多项目打开时指定目标项目的绝对路径；仅一个项目时可省略。")
        projectPath: String? = null,
        @McpDescription(description = "Maximum depth of directories to traverse (default 3). / 遍历目录的最大深度（默认 3）。")
        maxDepth: Int = 3,
    ): McpToolCallResult =
        result(toolService.getFileTree(projectPath, maxDepth), FileTreeResult.serializer())

    @McpTool(name = "codelocator_get_extra_info")
    @McpDescription(description = "Get custom extra information injected by the app via CodeLocator SDK, grouped by tag. Returns a map of tag → list of ExtraInfoNode (each with tag, showType, displayText, children). Use tag parameter to filter to a specific category. Requires a prior codelocator_grab call. / 获取应用通过 CodeLocator SDK 注入的自定义扩展信息，按 tag 分组。返回 tag → ExtraInfoNode 列表的映射（每个节点含 tag、showType、displayText、children）。使用 tag 参数过滤特定分类。需要先调用 codelocator_grab。")
    fun codelocator_get_extra_info(
        @McpDescription(description = "Absolute project path to target when multiple projects are open; omit if only one project is open. / 多项目打开时指定目标项目的绝对路径；仅一个项目时可省略。")
        projectPath: String? = null,
        @McpDescription(description = "Filter results to a specific extra tag; omit to return all tags. / 过滤到指定 extra tag；省略则返回所有 tag。")
        tag: String? = null,
    ): McpToolCallResult =
        result(toolService.getExtraInfo(projectPath, tag), ExtraInfoResult.serializer())

    @McpTool(name = "codelocator_mark_view")
    @McpDescription(description = "Highlight a view in the IDE CodeLocator ScreenPanel by overlaying it with a colored rectangle. Does not require ADB or a connected device — operates on the IDE side only. Returns ok, memAddr, and colorHex. Use this to visually identify a view during inspection or to annotate a screenshot. / 在 IDE CodeLocator ScreenPanel 中用彩色矩形叠加高亮指定视图。无需 ADB 或已连接设备——仅在 IDE 端操作。返回 ok、memAddr 和 colorHex。用于检查时直观定位视图或为截图添加标注。")
    fun codelocator_mark_view(
        @McpDescription(description = "Absolute project path to target when multiple projects are open; omit if only one project is open. / 多项目打开时指定目标项目的绝对路径；仅一个项目时可省略。")
        projectPath: String? = null,
        @McpDescription(description = "Target view memory address from get_view_tree or find_view. / 来自 get_view_tree 或 find_view 的目标视图内存地址。")
        memAddr: String,
        @McpDescription(description = "Overlay color in #RRGGBB or #AARRGGBB hex format (e.g. #FF0000 for opaque red, #80FF0000 for semi-transparent red). / 叠加颜色，格式为 #RRGGBB 或 #AARRGGBB（如 #FF0000 表示不透明红色，#80FF0000 表示半透明红色）。")
        colorHex: String = "#FF0000",
    ): McpToolCallResult =
        result(toolService.markView(projectPath, memAddr, colorHex), MarkViewResult.serializer())

    @McpTool(name = "codelocator_clear_mark")
    @McpDescription(description = "Remove colored highlight overlays from the IDE CodeLocator ScreenPanel. Pass memAddr to remove a single view's mark; omit memAddr to clear all marks at once. Returns ok and clearedAll flag. / 从 IDE CodeLocator ScreenPanel 中移除彩色高亮叠加层。传入 memAddr 可移除指定视图的标记；省略 memAddr 则一次性清除所有标记。返回 ok 和 clearedAll 标志。")
    fun codelocator_clear_mark(
        @McpDescription(description = "Absolute project path to target when multiple projects are open; omit if only one project is open. / 多项目打开时指定目标项目的绝对路径；仅一个项目时可省略。")
        projectPath: String? = null,
        @McpDescription(description = "Memory address of the view whose mark should be removed; omit to clear all marks. / 要移除标记的视图内存地址；省略则清除所有标记。")
        memAddr: String? = null,
    ): McpToolCallResult =
        result(toolService.clearMark(projectPath, memAddr), ClearMarkResult.serializer())

    @McpTool(name = "codelocator_edit_view")
    @McpDescription(description = "Modify a view's visibility or text content on the live Android device via ADB, without redeploying the app. Requires an ADB-connected device and the CodeLocator SDK embedded in the app. Returns ok, memAddr, the applied visibility/text values, and a message. Use visibility V=VISIBLE / I=INVISIBLE / G=GONE; use text only for TextView subclasses. / 通过 ADB 在真实 Android 设备上实时修改视图的可见性或文字内容，无需重新部署应用。需要 ADB 已连接且应用集成了 CodeLocator SDK。返回 ok、memAddr、已应用的 visibility/text 值及 message。visibility 使用 V=VISIBLE / I=INVISIBLE / G=GONE；text 仅适用于 TextView 子类。")
    fun codelocator_edit_view(
        @McpDescription(description = "Absolute project path to target when multiple projects are open; omit if only one project is open. / 多项目打开时指定目标项目的绝对路径；仅一个项目时可省略。")
        projectPath: String? = null,
        @McpDescription(description = "Target view memory address from get_view_tree or find_view. / 来自 get_view_tree 或 find_view 的目标视图内存地址。")
        memAddr: String,
        @McpDescription(description = "New visibility: V=VISIBLE, I=INVISIBLE, G=GONE. Omit to leave unchanged. / 新的可见性：V=VISIBLE、I=INVISIBLE、G=GONE。省略则不修改。")
        visibility: String? = null,
        @McpDescription(description = "New text content for TextView subclasses. Omit to leave unchanged. / TextView 子类的新文字内容。省略则不修改。")
        text: String? = null,
    ): McpToolCallResult =
        result(toolService.editView(projectPath, memAddr, visibility, text), EditViewResult.serializer())

    @McpTool(name = "codelocator_finish_activity")
    @McpDescription(description = "Programmatically finish (close) the current Activity on the live Android device via ADB, simulating a back press at the Activity level. Requires an ADB-connected device and the CodeLocator SDK embedded in the app. Returns ok, activityMemAddr, and a message. / 通过 ADB 以编程方式关闭（finish）真实 Android 设备上的当前 Activity，相当于在 Activity 层面模拟返回操作。需要 ADB 已连接且应用集成了 CodeLocator SDK。返回 ok、activityMemAddr 和 message。")
    fun codelocator_finish_activity(
        @McpDescription(description = "Absolute project path to target when multiple projects are open; omit if only one project is open. / 多项目打开时指定目标项目的绝对路径；仅一个项目时可省略。")
        projectPath: String? = null,
    ): McpToolCallResult =
        result(toolService.finishActivity(projectPath), FinishActivityResult.serializer())

    @McpTool(name = "codelocator_resolve_jump")
    @McpDescription(description = "Resolve source code locations for a view's event listeners and layout file, and for the Activity's open-site. Returns structured JumpInfo items (fileName + lineCount) for: clickJumps (click listeners), touchJumps (touch listeners), xmlJump (XML layout file), viewHolderClassName, and activityOpenJump (where the current Activity was started). Use this to navigate directly to the code behind a UI element. Omit memAddr to get only activityOpenJump. Requires a prior codelocator_grab call. / 解析视图事件监听器和布局文件的源码位置，以及 Activity 的打开位置。返回结构化的 JumpInfo 项（fileName + lineCount），包括：clickJumps（点击监听器）、touchJumps（触摸监听器）、xmlJump（XML 布局文件）、viewHolderClassName 和 activityOpenJump（当前 Activity 的启动位置）。用于直接导航到 UI 元素背后的代码。省略 memAddr 则只返回 activityOpenJump。需要先调用 codelocator_grab。")
    fun codelocator_resolve_jump(
        @McpDescription(description = "Absolute project path to target when multiple projects are open; omit if only one project is open. / 多项目打开时指定目标项目的绝对路径；仅一个项目时可省略。")
        projectPath: String? = null,
        @McpDescription(description = "Memory address of the view to resolve jump info for; omit to return only the Activity open-site jump. / 要解析跳转信息的视图内存地址；省略则只返回 Activity 打开位置跳转。")
        memAddr: String? = null,
    ): McpToolCallResult =
        result(toolService.resolveJump(projectPath, memAddr), ResolveJumpResult.serializer())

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
            is ResolveJumpResult -> !payload.ok
            is MarkViewResult -> !payload.ok
            is ClearMarkResult -> !payload.ok
            is EditViewResult -> !payload.ok
            is FinishActivityResult -> !payload.ok
            else -> false
        }
        return McpToolCallResult(arrayOf(McpToolCallResultContent.Text(text)), null, isError)
    }

    private fun successResult(text: String): McpToolCallResult =
        McpToolCallResult(arrayOf(McpToolCallResultContent.Text(text)), null, false)
}
