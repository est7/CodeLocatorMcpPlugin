package com.est8.selftools.codelocator.mcp.server

import com.est8.selftools.codelocator.mcp.bridge.CodeLocatorBridge
import com.est8.selftools.codelocator.mcp.settings.CodeLocatorMcpSettings
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.project.Project
import com.intellij.openapi.project.ProjectManager

class CodeLocatorMcpServerService : CodeLocatorMcpBridgeFacade {

    private val log = Logger.getInstance(CodeLocatorMcpServerService::class.java)

    fun syncFromSettings() {
        log.info("syncFromSettings: enabled=${CodeLocatorMcpSettings.getInstance().enabled}")
    }

    fun applySettings(enabled: Boolean) {
        CodeLocatorMcpSettings.getInstance().enabled = enabled
        log.info("applySettings: enabled=$enabled")
    }

    // ── facade implementations ──

    override fun runtimeSnapshot(): RuntimeSnapshot {
        val settings = CodeLocatorMcpSettings.getInstance()
        val projects = openProjects().map { project ->
            ProjectSnapshot(
                name = project.name,
                path = project.basePath,
                hasCodeLocatorWindow = CodeLocatorBridge.findWindow(project) != null,
            )
        }
        return RuntimeSnapshot(
            enabled = settings.enabled,
            running = settings.enabled,
            port = 0,
            baseUrl = null,
            codeLocatorInstalled = CodeLocatorBridge.isInstalled(),
            lastError = null,
            openProjects = projects,
        )
    }

    override fun requestGrab(projectPath: String?, stopAnim: Boolean): GrabResponse {
        log.debug("requestGrab: projectPath=$projectPath, stopAnim=$stopAnim")
        val check = checkEnabled() ?: checkInstalled() ?: checkProject(projectPath)
        if (check != null) return GrabResponse(ok = false, error = check)

        val project = resolveProject(projectPath)!!
        val window = CodeLocatorBridge.findWindow(project)
            ?: return GrabResponse(
                ok = false,
                error = "CodeLocator window not attached to project '${project.name}'. Open the tool window first.",
                projectPath = project.basePath,
            )

        return try {
            ApplicationManager.getApplication().invokeAndWait {
                CodeLocatorBridge.triggerGrab(window, stopAnim)
            }
            GrabResponse(ok = true, projectName = project.name, projectPath = project.basePath,
                stopAnim = stopAnim, message = "Grab requested.")
        } catch (e: Exception) {
            log.warn("requestGrab failed for project='${project.name}'", e)
            GrabResponse(ok = false, error = "Grab failed: ${e.message}")
        }
    }

    override fun getAppInfo(projectPath: String?): AppInfoResult {
        val check = checkEnabled() ?: checkInstalled() ?: checkProject(projectPath)
        if (check != null) return AppInfoResult(ok = false, error = check)

        val app = resolveApplication(projectPath)
            ?: return AppInfoResult(ok = false, error = "No grab data available. Run codelocator_grab first.")
        val data = CodeLocatorBridge.readAppInfo(app)
        log.debug("getAppInfo: package=${data.packageName}")
        return AppInfoResult(
            ok = true,
            packageName = data.packageName, sdkVersion = data.sdkVersion,
            minPluginVersion = data.minPluginVersion, density = data.density,
            densityDpi = data.densityDpi, screenWidth = data.screenWidth,
            screenHeight = data.screenHeight, realWidth = data.realWidth,
            realHeight = data.realHeight, orientation = data.orientation,
            statusBarHeight = data.statusBarHeight, navigationBarHeight = data.navigationBarHeight,
            androidVersion = data.androidVersion, deviceInfo = data.deviceInfo,
            grabTime = data.grabTime, isDebug = data.isDebug, hasSDK = data.hasSDK,
            appInfo = data.appInfo, hasActivity = data.hasActivity,
            hasFileTree = data.hasFileTree, extraTags = data.extraTags,
        )
    }

    override fun getActivityInfo(projectPath: String?): ActivityInfoResult {
        val check = checkEnabled() ?: checkInstalled() ?: checkProject(projectPath)
        if (check != null) return ActivityInfoResult(ok = false, error = check)

        val activity = resolveActivity(projectPath)
            ?: return ActivityInfoResult(ok = false, error = "No activity data. Run codelocator_grab first.")
        val data = CodeLocatorBridge.readActivityInfo(activity)
        log.debug("getActivityInfo: class=${data.className}, fragments=${data.fragmentCount}")
        return ActivityInfoResult(
            ok = true, className = data.className, memAddr = data.memAddr,
            startInfo = data.startInfo, fragmentCount = data.fragmentCount,
            decorViewCount = data.decorViewCount,
        )
    }

    override fun getViewTree(projectPath: String?, maxDepth: Int): ViewTreeResult {
        val check = checkEnabled() ?: checkInstalled() ?: checkProject(projectPath)
        if (check != null) return ViewTreeResult(ok = false, error = check)

        val activity = resolveActivity(projectPath)
            ?: return ViewTreeResult(ok = false, error = "No activity data. Run codelocator_grab first.")
        val treeData = CodeLocatorBridge.readViewTree(activity, maxDepth)
        val project = resolveProject(projectPath)
        log.debug("getViewTree: roots=${treeData.roots.size}, total=${treeData.totalCount}")
        return ViewTreeResult(
            ok = true, projectName = project?.name,
            rootNodes = treeData.roots.map { it.toViewNode() },
            totalViewCount = treeData.totalCount, maxDepthUsed = maxDepth,
        )
    }

    override fun findView(
        projectPath: String?, viewId: String?, text: String?, memAddr: String?,
    ): FindViewResult {
        val check = checkEnabled() ?: checkInstalled() ?: checkProject(projectPath)
        if (check != null) return FindViewResult(ok = false, error = check)

        val activity = resolveActivity(projectPath)
            ?: return FindViewResult(ok = false, error = "No activity data. Run codelocator_grab first.")

        val view = when {
            !memAddr.isNullOrBlank() -> CodeLocatorBridge.findViewByMemAddr(activity, memAddr)
            !viewId.isNullOrBlank() -> CodeLocatorBridge.findViewById(activity, viewId)
            !text.isNullOrBlank() -> CodeLocatorBridge.findViewByText(activity, text)
            else -> return FindViewResult(ok = false, error = "Provide at least one of: memAddr, viewId, text.")
        } ?: return FindViewResult(ok = false, error = "View not found.")

        val detail = CodeLocatorBridge.readViewDetail(view)
        log.debug("findView: found ${detail.className} memAddr=${detail.memAddr}")
        return FindViewResult(ok = true, view = detail.toViewDetailResult())
    }

    override fun getViewDetail(projectPath: String?, memAddr: String): ViewDetailResult {
        val check = checkEnabled() ?: checkInstalled() ?: checkProject(projectPath)
        if (check != null) return ViewDetailResult(ok = false, error = check)

        val activity = resolveActivity(projectPath)
            ?: return ViewDetailResult(ok = false, error = "No activity data. Run codelocator_grab first.")

        val view = CodeLocatorBridge.findViewByMemAddr(activity, memAddr)
            ?: return ViewDetailResult(ok = false, error = "View with memAddr=$memAddr not found.")

        val detail = CodeLocatorBridge.readViewDetail(view)
        log.debug("getViewDetail: ${detail.className} memAddr=${detail.memAddr}")
        return detail.toViewDetailResult()
    }

    override fun getFragmentTree(projectPath: String?): FragmentTreeResult {
        val check = checkEnabled() ?: checkInstalled() ?: checkProject(projectPath)
        if (check != null) return FragmentTreeResult(ok = false, error = check)

        val activity = resolveActivity(projectPath)
            ?: return FragmentTreeResult(ok = false, error = "No activity data. Run codelocator_grab first.")
        val fragments = CodeLocatorBridge.readFragmentTree(activity)
        val project = resolveProject(projectPath)
        log.debug("getFragmentTree: ${fragments.size} top-level fragments")
        return FragmentTreeResult(
            ok = true, projectName = project?.name,
            fragments = fragments.map { it.toFragmentNode() },
        )
    }

    override fun getFileTree(projectPath: String?, maxDepth: Int): FileTreeResult {
        val check = checkEnabled() ?: checkInstalled() ?: checkProject(projectPath)
        if (check != null) return FileTreeResult(ok = false, error = check)

        val app = resolveApplication(projectPath)
            ?: return FileTreeResult(ok = false, error = "No grab data. Run codelocator_grab first.")
        val fileData = CodeLocatorBridge.readFileTree(app, maxDepth)
            ?: return FileTreeResult(ok = false, error = "No file tree in grab data.")
        val project = resolveProject(projectPath)
        log.debug("getFileTree: root=${fileData.name}")
        return FileTreeResult(
            ok = true, projectName = project?.name,
            rootFile = fileData.toFileNode(),
        )
    }

    override fun getExtraInfo(projectPath: String?, tag: String?): ExtraInfoResult {
        val check = checkEnabled() ?: checkInstalled() ?: checkProject(projectPath)
        if (check != null) return ExtraInfoResult(ok = false, error = check)

        val app = resolveApplication(projectPath)
            ?: return ExtraInfoResult(ok = false, error = "No grab data. Run codelocator_grab first.")
        val extraMap = CodeLocatorBridge.readExtraMap(app, tag)
        val project = resolveProject(projectPath)
        log.debug("getExtraInfo: ${extraMap.size} tags")
        return ExtraInfoResult(
            ok = true, projectName = project?.name,
            extras = extraMap.mapValues { (_, nodes) -> nodes.map { it.toExtraInfoNode() } },
        )
    }

    override fun resolveJump(projectPath: String?, memAddr: String?): ResolveJumpResult {
        val check = checkEnabled() ?: checkInstalled() ?: checkProject(projectPath)
        if (check != null) return ResolveJumpResult(ok = false, error = check)

        val activity = resolveActivity(projectPath)
            ?: return ResolveJumpResult(ok = false, error = "No activity data. Run codelocator_grab first.")

        val project = resolveProject(projectPath)
        val activityOpenJump = CodeLocatorBridge.readActivityOpenJumpInfo(activity)

        if (memAddr.isNullOrBlank()) {
            return ResolveJumpResult(
                ok = true,
                projectName = project?.name,
                activityOpenJump = activityOpenJump?.toJumpInfoItem(),
            )
        }

        val view = CodeLocatorBridge.findViewByMemAddr(activity, memAddr)
            ?: return ResolveJumpResult(ok = false, error = "View with memAddr=$memAddr not found.")

        val jumps = CodeLocatorBridge.readViewJumpInfo(view)
        return ResolveJumpResult(
            ok = true,
            projectName = project?.name,
            clickJumps = jumps.clickJumps.map { it.toJumpInfoItem() },
            touchJumps = jumps.touchJumps.map { it.toJumpInfoItem() },
            xmlJump = jumps.xmlJump?.toJumpInfoItem(),
            viewHolderClassName = jumps.viewHolderClassName,
            activityOpenJump = activityOpenJump?.toJumpInfoItem(),
        )
    }

    override fun markView(projectPath: String?, memAddr: String, colorHex: String): MarkViewResult {
        val check = checkEnabled() ?: checkInstalled() ?: checkProject(projectPath)
        if (check != null) return MarkViewResult(ok = false, error = check)

        val activity = resolveActivity(projectPath)
            ?: return MarkViewResult(ok = false, error = "No activity data. Run codelocator_grab first.")
        val view = CodeLocatorBridge.findViewByMemAddr(activity, memAddr)
            ?: return MarkViewResult(ok = false, error = "View with memAddr=$memAddr not found.")
        val window = resolveWindow(projectPath)
            ?: return MarkViewResult(ok = false, error = "CodeLocator window not available.")

        return try {
            ApplicationManager.getApplication().invokeAndWait {
                CodeLocatorBridge.markView(window, view, colorHex)
            }
            MarkViewResult(ok = true, memAddr = memAddr, colorHex = colorHex)
        } catch (e: Exception) {
            log.warn("markView failed memAddr=$memAddr", e)
            MarkViewResult(ok = false, error = e.message)
        }
    }

    override fun clearMark(projectPath: String?, memAddr: String?): ClearMarkResult {
        val check = checkEnabled() ?: checkInstalled() ?: checkProject(projectPath)
        if (check != null) return ClearMarkResult(ok = false, error = check)

        val window = resolveWindow(projectPath)
            ?: return ClearMarkResult(ok = false, error = "CodeLocator window not available.")

        val view = if (memAddr != null) {
            val activity = resolveActivity(projectPath)
                ?: return ClearMarkResult(ok = false, error = "No activity data. Run codelocator_grab first.")
            CodeLocatorBridge.findViewByMemAddr(activity, memAddr)
                ?: return ClearMarkResult(ok = false, error = "View with memAddr=$memAddr not found.")
        } else null

        return try {
            ApplicationManager.getApplication().invokeAndWait {
                CodeLocatorBridge.clearMark(window, view)
            }
            ClearMarkResult(ok = true, memAddr = memAddr, clearedAll = memAddr == null)
        } catch (e: Exception) {
            log.warn("clearMark failed", e)
            ClearMarkResult(ok = false, error = e.message)
        }
    }

    override fun editView(projectPath: String?, memAddr: String, visibility: String?, text: String?): EditViewResult {
        val check = checkEnabled() ?: checkInstalled() ?: checkProject(projectPath)
        if (check != null) return EditViewResult(ok = false, error = check)
        if (visibility == null && text == null)
            return EditViewResult(ok = false, error = "Provide at least one of: visibility, text.")

        val activity = resolveActivity(projectPath)
            ?: return EditViewResult(ok = false, error = "No activity data. Run codelocator_grab first.")
        val view = CodeLocatorBridge.findViewByMemAddr(activity, memAddr)
            ?: return EditViewResult(ok = false, error = "View with memAddr=$memAddr not found.")
        val project = resolveProject(projectPath)
            ?: return EditViewResult(ok = false, error = "Unable to resolve project.")

        return try {
            CodeLocatorBridge.editView(project, view, visibility, text)
            EditViewResult(ok = true, memAddr = memAddr, visibility = visibility, text = text,
                message = "Edit command sent to device.")
        } catch (e: Exception) {
            log.warn("editView failed memAddr=$memAddr", e)
            EditViewResult(ok = false, error = e.message)
        }
    }

    override fun finishActivity(projectPath: String?): FinishActivityResult {
        val check = checkEnabled() ?: checkInstalled() ?: checkProject(projectPath)
        if (check != null) return FinishActivityResult(ok = false, error = check)

        val activity = resolveActivity(projectPath)
            ?: return FinishActivityResult(ok = false, error = "No activity data. Run codelocator_grab first.")
        val activityData = CodeLocatorBridge.readActivityInfo(activity)
        val project = resolveProject(projectPath)
            ?: return FinishActivityResult(ok = false, error = "Unable to resolve project.")

        return try {
            CodeLocatorBridge.finishActivity(project, activity)
            FinishActivityResult(ok = true, activityMemAddr = activityData.memAddr,
                message = "Finish command sent to device.")
        } catch (e: Exception) {
            log.warn("finishActivity failed", e)
            FinishActivityResult(ok = false, error = e.message)
        }
    }

    // ── precondition checks (return error string or null) ──

    private fun checkEnabled(): String? =
        if (!CodeLocatorMcpSettings.getInstance().enabled) "CodeLocator MCP integration is disabled in settings." else null

    private fun checkInstalled(): String? =
        if (!CodeLocatorBridge.isInstalled()) "CodeLocator plugin is not installed." else null

    private fun checkProject(projectPath: String?): String? =
        if (resolveProject(projectPath) == null) "Unable to resolve target project." else null

    // ── project / window / data resolution ──

    private fun openProjects(): List<Project> =
        ProjectManager.getInstance().openProjects.filterNot { it.isDisposed }

    private fun resolveProject(projectPath: String?): Project? {
        val projects = openProjects()
        if (projects.isEmpty()) return null
        if (!projectPath.isNullOrBlank()) return projects.firstOrNull { it.basePath == projectPath }
        return projects.singleOrNull()
    }

    private fun resolveWindow(projectPath: String?): Any? {
        val project = resolveProject(projectPath) ?: return null
        return CodeLocatorBridge.findWindow(project)
    }

    private fun resolveApplication(projectPath: String?): Any? {
        val window = resolveWindow(projectPath) ?: return null
        return CodeLocatorBridge.getCurrentApplication(window)
    }

    private fun resolveActivity(projectPath: String?): Any? {
        val window = resolveWindow(projectPath) ?: return null
        return CodeLocatorBridge.getCurrentActivity(window)
    }

    // ── bridge data → MCP model converters ──

    private fun CodeLocatorBridge.ViewNodeData.toViewNode(): ViewNode = ViewNode(
        memAddr = memAddr, className = className, idStr = idStr,
        visibility = visibility, text = text,
        left = left, top = top, right = right, bottom = bottom,
        childCount = childCount, children = children.map { it.toViewNode() },
    )

    private fun CodeLocatorBridge.ViewDetailData.toViewDetailResult(): ViewDetailResult = ViewDetailResult(
        ok = true, memAddr = memAddr, className = className, idStr = idStr, id = id,
        visibility = visibility, alpha = alpha,
        left = left, top = top, right = right, bottom = bottom,
        drawLeft = drawLeft, drawTop = drawTop, drawRight = drawRight, drawBottom = drawBottom,
        scrollX = scrollX, scrollY = scrollY, scaleX = scaleX, scaleY = scaleY,
        translationX = translationX, translationY = translationY,
        pivotX = pivotX, pivotY = pivotY,
        paddingLeft = paddingLeft, paddingTop = paddingTop,
        paddingRight = paddingRight, paddingBottom = paddingBottom,
        marginLeft = marginLeft, marginTop = marginTop,
        marginRight = marginRight, marginBottom = marginBottom,
        layoutWidth = layoutWidth, layoutHeight = layoutHeight,
        isClickable = isClickable, isLongClickable = isLongClickable,
        isEnabled = isEnabled, isFocusable = isFocusable, isFocused = isFocused,
        isPressed = isPressed, isSelected = isSelected,
        backgroundColor = backgroundColor,
        text = text, textColor = textColor, textSize = textSize,
        lineHeight = lineHeight, textAlignment = textAlignment,
        clickTag = clickTag, touchTag = touchTag,
        findViewByIdTag = findViewByIdTag, xmlTag = xmlTag,
        viewHolderTag = viewHolderTag, adapterTag = adapterTag,
        drawableTag = drawableTag, imagePath = imagePath,
        zIndex = zIndex, childCount = childCount,
    )

    private fun CodeLocatorBridge.FragmentNodeData.toFragmentNode(): FragmentNode = FragmentNode(
        className = className, memAddr = memAddr, tag = tag, id = id,
        isVisible = isVisible, isAdded = isAdded, userVisibleHint = userVisibleHint,
        children = children.map { it.toFragmentNode() },
    )

    private fun CodeLocatorBridge.FileNodeData.toFileNode(): FileNode = FileNode(
        name = name, absolutePath = absolutePath, length = length,
        isDirectory = isDirectory, lastModified = lastModified,
        childCount = childCount, children = children.map { it.toFileNode() },
    )

    private fun CodeLocatorBridge.ExtraNodeData.toExtraInfoNode(): ExtraInfoNode = ExtraInfoNode(
        tag = tag, showType = showType, displayText = displayText,
        children = children.map { it.toExtraInfoNode() },
    )

    private fun CodeLocatorBridge.JumpInfoData.toJumpInfoItem(): JumpInfoItem = JumpInfoItem(
        fileName = fileName,
        lineCount = lineCount,
        id = id,
        isViewBinding = isViewBinding,
    )

    companion object {
        fun getInstance(): CodeLocatorMcpServerService =
            ApplicationManager.getApplication().getService(CodeLocatorMcpServerService::class.java)
    }
}
