package com.est8.selftools.codelocator.mcp.bridge

import com.intellij.ide.plugins.PluginManagerCore
import com.intellij.openapi.diagnostic.Logger
import com.intellij.openapi.extensions.PluginId
import com.intellij.openapi.project.Project
import java.lang.ref.Reference
import java.lang.reflect.Method
import java.lang.reflect.Modifier

/**
 * All reflection into the upstream CodeLocator plugin is consolidated here.
 * No other class in this module should use java.lang.reflect.
 */
object CodeLocatorBridge {

    private val log = Logger.getInstance(CodeLocatorBridge::class.java)

    // --- upstream class / method names ---
    private const val PLUGIN_ID = "com.bytedance.tools.codelocator"
    private const val CLS_WINDOW_FACTORY = "com.bytedance.tools.codelocator.panels.CodeLocatorWindowFactory"
    private const val CLS_WINDOW = "com.bytedance.tools.codelocator.panels.CodeLocatorWindow"
    private const val CLS_ROOT_PANEL = "com.bytedance.tools.codelocator.panels.RootPanel"
    private const val CLS_W_APPLICATION = "com.bytedance.tools.codelocator.model.WApplication"
    private const val CLS_W_ACTIVITY = "com.bytedance.tools.codelocator.model.WActivity"
    private const val CLS_W_VIEW = "com.bytedance.tools.codelocator.model.WView"
    private const val CLS_W_FILE = "com.bytedance.tools.codelocator.model.WFile"
    private const val CLS_W_FRAGMENT = "com.bytedance.tools.codelocator.model.WFragment"
    private const val CLS_EXTRA_INFO = "com.bytedance.tools.codelocator.model.ExtraInfo"
    private const val CLS_EXTRA_ACTION = "com.bytedance.tools.codelocator.model.ExtraAction"
    private const val CLS_JUMP_INFO = "com.bytedance.tools.codelocator.model.JumpInfo"
    private const val CLS_DEVICE_MANAGER = "com.bytedance.tools.codelocator.device.DeviceManager"
    private const val CLS_ADB_COMMAND = "com.bytedance.tools.codelocator.device.action.AdbCommand"
    private const val CLS_BROADCAST_ACTION = "com.bytedance.tools.codelocator.device.action.BroadcastAction"
    private const val CLS_OPERATE_RESPONSE = "com.bytedance.tools.codelocator.response.OperateResponse"
    private const val CLS_EDIT_VIEW_BUILDER = "com.bytedance.tools.codelocator.model.EditViewBuilder"
    private const val CLS_EDIT_ACTIVITY_BUILDER = "com.bytedance.tools.codelocator.model.EditActivityBuilder"
    private const val CLS_EDIT_FLAG_MODEL = "com.bytedance.tools.codelocator.model.EditFlagModel"
    private const val CLS_EDIT_TEXT_MODEL = "com.bytedance.tools.codelocator.model.EditTextModel"
    private const val CLS_FINISH_ACTIVITY_MODEL = "com.bytedance.tools.codelocator.model.FinishActivityModel"
    private const val CLS_ADB_ACTION = "com.bytedance.tools.codelocator.device.action.AdbAction"
    private const val ACTION_CHANGE_VIEW_INFO = "com.bytedance.tools.codelocator.action_change_view_info"
    private const val KEY_CHANGE_VIEW = "codeLocator_change_view"

    // ========== plugin detection ==========

    fun isInstalled(): Boolean =
        PluginManagerCore.isPluginInstalled(PluginId.getId(PLUGIN_ID))

    fun getInstallationStatus(): String {
        val descriptor = PluginManagerCore.getPlugin(PluginId.getId(PLUGIN_ID))
            ?: return "Not installed"
        val version = descriptor.version?.takeIf { it.isNotBlank() } ?: "unknown"
        return "Installed ($version)"
    }

    fun getPluginVersion(): String? =
        PluginManagerCore.getPlugin(PluginId.getId(PLUGIN_ID))?.version

    // ========== startup probe ==========

    data class ProbeResult(
        val installed: Boolean,
        val version: String?,
        val classesFound: Map<String, Boolean>,
        val errors: List<String>,
    )

    /** Logs availability of upstream classes/methods at startup. */
    fun probe(): ProbeResult {
        val installed = isInstalled()
        val version = getPluginVersion()
        val errors = mutableListOf<String>()

        val classNames = listOf(
            CLS_WINDOW_FACTORY, CLS_WINDOW, CLS_ROOT_PANEL,
            CLS_W_APPLICATION, CLS_W_ACTIVITY, CLS_W_VIEW, CLS_W_FILE, CLS_W_FRAGMENT,
        )
        val classesFound = mutableMapOf<String, Boolean>()
        for (name in classNames) {
            val found = tryLoadClass(name) != null
            classesFound[name.substringAfterLast('.')] = found
            if (!found) errors += "class not found: $name"
        }

        log.info(buildString {
            append("CodeLocator probe: installed=$installed, version=$version")
            classesFound.forEach { (k, v) -> append(", $k=$v") }
            if (errors.isNotEmpty()) append(", errors=$errors")
        })

        return ProbeResult(installed, version, classesFound, errors)
    }

    // ========== window lookup ==========

    fun findWindow(project: Project): Any? {
        if (!isInstalled()) return null
        val map = loadProjectWindowMap() ?: return null
        return (map[System.identityHashCode(project)] as? Reference<*>)?.get()
    }

    private fun loadProjectWindowMap(): Map<*, *>? {
        return try {
            val factoryClass = Class.forName(CLS_WINDOW_FACTORY)
            val staticGetter = factoryClass.methods.firstOrNull { m ->
                m.name == "getCodeLocatorPanelProjectMap" && Modifier.isStatic(m.modifiers)
            }
            if (staticGetter != null) {
                staticGetter.invoke(null) as? Map<*, *>
            } else {
                val companion = factoryClass.getDeclaredField("Companion")
                    .apply { isAccessible = true }.get(null) ?: return null
                companion.javaClass.getMethod("getCodeLocatorPanelProjectMap")
                    .invoke(companion) as? Map<*, *>
            }
        } catch (e: ReflectiveOperationException) {
            log.warn("Failed to load CodeLocatorWindowFactory project map", e)
            null
        }
    }

    // ========== grab ==========

    /** Reflectively calls RootPanel.startGrab(WView?, Boolean). */
    fun triggerGrab(window: Any, stopAnim: Boolean) {
        val rootPanel = callGetter(window, "getRootPanel")
            ?: throw BridgeReflectionException("getRootPanel() returned null on ${window.javaClass.name}")
        val wViewClass = Class.forName(CLS_W_VIEW)
        val method = rootPanel.javaClass.getMethod("startGrab", wViewClass, Boolean::class.javaPrimitiveType)
        method.invoke(rootPanel, null, stopAnim)
        log.debug("triggerGrab: stopAnim=$stopAnim on ${window.javaClass.name}")
    }

    // ========== application data ==========

    fun getCurrentApplication(window: Any): Any? =
        readField(window, "currentApplication")

    fun getCurrentActivity(window: Any): Any? =
        readField(window, "currentActivity")

    // ========== WApplication field extraction ==========

    fun readAppInfo(app: Any): AppData {
        return AppData(
            packageName = callGetterString(app, "getPackageName"),
            sdkVersion = callGetterString(app, "getSdkVersion"),
            minPluginVersion = callGetterString(app, "getMinPluginVersion"),
            density = callGetterFloat(app, "getDensity"),
            densityDpi = callGetterInt(app, "getDensityDpi"),
            screenWidth = callGetterInt(app, "getScreenWidth"),
            screenHeight = callGetterInt(app, "getScreenHeight"),
            realWidth = callGetterInt(app, "getRealWidth"),
            realHeight = callGetterInt(app, "getRealHeight"),
            orientation = callGetterInt(app, "getOrientation"),
            statusBarHeight = callGetterInt(app, "getStatusBarHeight"),
            navigationBarHeight = callGetterInt(app, "getNavigationBarHeight"),
            androidVersion = callGetterInt(app, "getAndroidVersion"),
            deviceInfo = callGetterString(app, "getDeviceInfo"),
            grabTime = callGetterLong(app, "getGrabTime"),
            isDebug = callGetterBool(app, "isIsDebug"),
            hasSDK = callGetterBool(app, "isHasSDK"),
            appInfo = readStringMap(app, "getAppInfo"),
            hasActivity = callGetter(app, "getActivity") != null,
            hasFileTree = callGetter(app, "getFile") != null,
            extraTags = readExtraMapKeys(app),
        )
    }

    data class AppData(
        val packageName: String?,
        val sdkVersion: String?,
        val minPluginVersion: String?,
        val density: Float,
        val densityDpi: Int,
        val screenWidth: Int,
        val screenHeight: Int,
        val realWidth: Int,
        val realHeight: Int,
        val orientation: Int,
        val statusBarHeight: Int,
        val navigationBarHeight: Int,
        val androidVersion: Int,
        val deviceInfo: String?,
        val grabTime: Long,
        val isDebug: Boolean,
        val hasSDK: Boolean,
        val appInfo: Map<String, String>,
        val hasActivity: Boolean,
        val hasFileTree: Boolean,
        val extraTags: List<String>,
    )

    // ========== WActivity field extraction ==========

    fun readActivityInfo(activity: Any): ActivityData {
        val fragments = callGetter(activity, "getFragments") as? List<*>
        val decorViews = callGetter(activity, "getDecorViews") as? List<*>
        return ActivityData(
            className = callGetterString(activity, "getClassName"),
            memAddr = callGetterString(activity, "getMemAddr"),
            startInfo = callGetterString(activity, "getStartInfo"),
            fragmentCount = fragments?.size ?: 0,
            decorViewCount = decorViews?.size ?: 0,
        )
    }

    data class ActivityData(
        val className: String?,
        val memAddr: String?,
        val startInfo: String?,
        val fragmentCount: Int,
        val decorViewCount: Int,
    )

    // ========== WView tree ==========

    fun readViewTree(activity: Any, maxDepth: Int): ViewTreeData {
        val decorViews = callGetter(activity, "getDecorViews") as? List<*> ?: emptyList<Any>()
        var totalCount = 0
        val nodes = decorViews.mapNotNull { view ->
            if (view == null) return@mapNotNull null
            val (node, count) = buildViewNode(view, 0, maxDepth)
            totalCount += count
            node
        }
        log.debug("readViewTree: ${nodes.size} roots, $totalCount total views, maxDepth=$maxDepth")
        return ViewTreeData(nodes, totalCount)
    }

    data class ViewTreeData(val roots: List<ViewNodeData>, val totalCount: Int)

    data class ViewNodeData(
        val memAddr: String?,
        val className: String?,
        val idStr: String?,
        val visibility: String?,
        val text: String?,
        val left: Int, val top: Int, val right: Int, val bottom: Int,
        val childCount: Int,
        val children: List<ViewNodeData>,
    )

    private fun buildViewNode(view: Any, depth: Int, maxDepth: Int): Pair<ViewNodeData, Int> {
        val children = callGetter(view, "getChildren") as? List<*> ?: emptyList<Any>()
        var count = 1
        val childNodes = if (depth < maxDepth) {
            children.mapNotNull { child ->
                if (child == null) return@mapNotNull null
                val (node, c) = buildViewNode(child, depth + 1, maxDepth)
                count += c
                node
            }
        } else emptyList()

        val vis = callGetter(view, "getVisibility")
        val visStr = if (vis is Char) vis.toString() else vis?.toString()

        return ViewNodeData(
            memAddr = callGetterString(view, "getMemAddr"),
            className = callGetterString(view, "getClassName"),
            idStr = callGetterString(view, "getIdStr"),
            visibility = visStr,
            text = callGetterString(view, "getText"),
            left = callGetterInt(view, "getDrawLeft"),
            top = callGetterInt(view, "getDrawTop"),
            right = callGetterInt(view, "getDrawRight"),
            bottom = callGetterInt(view, "getDrawBottom"),
            childCount = children.size,
            children = childNodes,
        ) to count
    }

    // ========== single view detail ==========

    fun findViewByMemAddr(activity: Any, memAddr: String): Any? {
        return try {
            val method = activity.javaClass.getMethod("findSameView", String::class.java)
            method.invoke(activity, memAddr)
        } catch (e: ReflectiveOperationException) {
            log.warn("findViewByMemAddr failed: memAddr=$memAddr", e)
            null
        }
    }

    fun findViewById(activity: Any, viewId: String): Any? {
        return try {
            val method = activity.javaClass.getMethod("findViewById", String::class.java)
            method.invoke(activity, viewId)
        } catch (e: ReflectiveOperationException) {
            log.warn("findViewById failed: viewId=$viewId", e)
            null
        }
    }

    fun findViewByText(activity: Any, text: String): Any? {
        return try {
            val method = activity.javaClass.getMethod("findViewByText", String::class.java)
            method.invoke(activity, text)
        } catch (e: ReflectiveOperationException) {
            log.warn("findViewByText failed: text=$text", e)
            null
        }
    }

    fun readViewDetail(view: Any): ViewDetailData {
        return ViewDetailData(
            memAddr = callGetterString(view, "getMemAddr"),
            className = callGetterString(view, "getClassName"),
            idStr = callGetterString(view, "getIdStr"),
            id = callGetterInt(view, "getId"),
            visibility = callGetter(view, "getVisibility")?.let { if (it is Char) it.toString() else it.toString() },
            alpha = callGetterFloat(view, "getAlpha"),
            left = callGetterInt(view, "getLeft"),
            top = callGetterInt(view, "getTop"),
            right = callGetterInt(view, "getRight"),
            bottom = callGetterInt(view, "getBottom"),
            drawLeft = callGetterInt(view, "getDrawLeft"),
            drawTop = callGetterInt(view, "getDrawTop"),
            drawRight = callGetterInt(view, "getDrawRight"),
            drawBottom = callGetterInt(view, "getDrawBottom"),
            scrollX = callGetterInt(view, "getScrollX"),
            scrollY = callGetterInt(view, "getScrollY"),
            scaleX = callGetterFloat(view, "getScaleX"),
            scaleY = callGetterFloat(view, "getScaleY"),
            translationX = callGetterFloat(view, "getTranslationX"),
            translationY = callGetterFloat(view, "getTranslationY"),
            pivotX = callGetterFloat(view, "getPivotX"),
            pivotY = callGetterFloat(view, "getPivotY"),
            paddingLeft = callGetterInt(view, "getPaddingLeft"),
            paddingTop = callGetterInt(view, "getPaddingTop"),
            paddingRight = callGetterInt(view, "getPaddingRight"),
            paddingBottom = callGetterInt(view, "getPaddingBottom"),
            marginLeft = callGetterInt(view, "getMarginLeft"),
            marginTop = callGetterInt(view, "getMarginTop"),
            marginRight = callGetterInt(view, "getMarginRight"),
            marginBottom = callGetterInt(view, "getMarginBottom"),
            layoutWidth = callGetterInt(view, "getLayoutWidth"),
            layoutHeight = callGetterInt(view, "getLayoutHeight"),
            isClickable = callGetterBool(view, "isClickable"),
            isLongClickable = callGetterBool(view, "isLongClickable"),
            isEnabled = callGetterBool(view, "isEnabled"),
            isFocusable = callGetterBool(view, "isFocusable"),
            isFocused = callGetterBool(view, "isFocused"),
            isPressed = callGetterBool(view, "isPressed"),
            isSelected = callGetterBool(view, "isSelected"),
            backgroundColor = callGetterString(view, "getBackgroundColor"),
            text = callGetterString(view, "getText"),
            textColor = callGetterString(view, "getTextColor"),
            textSize = callGetterFloat(view, "getTextSize"),
            lineHeight = callGetterInt(view, "getLineHeight"),
            textAlignment = callGetterInt(view, "getTextAlignment"),
            clickTag = callGetterString(view, "getClickTag"),
            touchTag = callGetterString(view, "getTouchTag"),
            findViewByIdTag = callGetterString(view, "getFindViewByIdTag"),
            xmlTag = callGetterString(view, "getXmlTag"),
            viewHolderTag = callGetterString(view, "getViewHolderTag"),
            adapterTag = callGetterString(view, "getAdapterTag"),
            drawableTag = callGetterString(view, "getDrawableTag"),
            imagePath = callGetterString(view, "getImagePath"),
            zIndex = callGetterString(view, "getZIndex"),
            childCount = (callGetter(view, "getChildren") as? List<*>)?.size ?: 0,
        )
    }

    data class ViewDetailData(
        val memAddr: String?,
        val className: String?,
        val idStr: String?,
        val id: Int,
        val visibility: String?,
        val alpha: Float,
        val left: Int, val top: Int, val right: Int, val bottom: Int,
        val drawLeft: Int, val drawTop: Int, val drawRight: Int, val drawBottom: Int,
        val scrollX: Int, val scrollY: Int,
        val scaleX: Float, val scaleY: Float,
        val translationX: Float, val translationY: Float,
        val pivotX: Float, val pivotY: Float,
        val paddingLeft: Int, val paddingTop: Int, val paddingRight: Int, val paddingBottom: Int,
        val marginLeft: Int, val marginTop: Int, val marginRight: Int, val marginBottom: Int,
        val layoutWidth: Int, val layoutHeight: Int,
        val isClickable: Boolean, val isLongClickable: Boolean,
        val isEnabled: Boolean, val isFocusable: Boolean, val isFocused: Boolean,
        val isPressed: Boolean, val isSelected: Boolean,
        val backgroundColor: String?,
        val text: String?, val textColor: String?, val textSize: Float,
        val lineHeight: Int, val textAlignment: Int,
        val clickTag: String?, val touchTag: String?,
        val findViewByIdTag: String?, val xmlTag: String?,
        val viewHolderTag: String?, val adapterTag: String?,
        val drawableTag: String?, val imagePath: String?,
        val zIndex: String?,
        val childCount: Int,
    )

    // ========== fragment tree ==========

    fun readFragmentTree(activity: Any): List<FragmentNodeData> {
        val fragments = callGetter(activity, "getFragments") as? List<*> ?: return emptyList()
        return fragments.mapNotNull { f -> if (f != null) buildFragmentNode(f) else null }
    }

    data class FragmentNodeData(
        val className: String?,
        val memAddr: String?,
        val tag: String?,
        val id: Int,
        val isVisible: Boolean,
        val isAdded: Boolean,
        val userVisibleHint: Boolean,
        val children: List<FragmentNodeData>,
    )

    private fun buildFragmentNode(fragment: Any): FragmentNodeData {
        val childList = callGetter(fragment, "getChildren") as? List<*> ?: emptyList<Any>()
        return FragmentNodeData(
            className = callGetterString(fragment, "getClassName"),
            memAddr = callGetterString(fragment, "getMemAddr"),
            tag = callGetterString(fragment, "getTag"),
            id = callGetterInt(fragment, "getId"),
            isVisible = callGetterBool(fragment, "isVisible"),
            isAdded = callGetterBool(fragment, "isAdded"),
            userVisibleHint = callGetterBool(fragment, "isUserVisibleHint"),
            children = childList.mapNotNull { c -> if (c != null) buildFragmentNode(c) else null },
        )
    }

    // ========== file tree ==========

    fun readFileTree(app: Any, maxDepth: Int): FileNodeData? {
        val wFile = callGetter(app, "getFile") ?: return null
        return buildFileNode(wFile, 0, maxDepth)
    }

    data class FileNodeData(
        val name: String?,
        val absolutePath: String?,
        val length: Long,
        val isDirectory: Boolean,
        val lastModified: Long,
        val childCount: Int,
        val children: List<FileNodeData>,
    )

    private fun buildFileNode(file: Any, depth: Int, maxDepth: Int): FileNodeData {
        val childList = callGetter(file, "getChildren") as? List<*> ?: emptyList<Any>()
        val childNodes = if (depth < maxDepth) {
            childList.mapNotNull { c -> if (c != null) buildFileNode(c, depth + 1, maxDepth) else null }
        } else emptyList()

        return FileNodeData(
            name = callGetterString(file, "getName"),
            absolutePath = callGetterString(file, "getAbsoluteFilePath"),
            length = callGetterLong(file, "getLength"),
            isDirectory = callGetterBool(file, "isDirectory"),
            lastModified = callGetterLong(file, "getLastModified"),
            childCount = childList.size,
            children = childNodes,
        )
    }

    // ========== jump info ==========

    data class JumpInfoData(
        val fileName: String?,
        val lineCount: Int,
        val id: String?,
        val isViewBinding: Boolean,
    )

    /** Reads structured JumpInfo fields from a WView and the current WActivity. */
    fun readViewJumpInfo(view: Any): ViewJumpData {
        val clickList = callGetter(view, "getClickJumpInfo") as? List<*> ?: emptyList<Any>()
        val touchList = callGetter(view, "getTouchJumpInfo") as? List<*> ?: emptyList<Any>()
        val xmlJump = callGetter(view, "getXmlJumpInfo")
        val viewHolderTag = callGetterString(view, "getViewHolderTag")
        return ViewJumpData(
            clickJumps = clickList.mapNotNull { if (it != null) readJumpInfo(it) else null },
            touchJumps = touchList.mapNotNull { if (it != null) readJumpInfo(it) else null },
            xmlJump = xmlJump?.let { readJumpInfo(it) },
            viewHolderClassName = viewHolderTag,
        )
    }

    data class ViewJumpData(
        val clickJumps: List<JumpInfoData>,
        val touchJumps: List<JumpInfoData>,
        val xmlJump: JumpInfoData?,
        val viewHolderClassName: String?,
    )

    /** Reads the Activity open-site JumpInfo from a WActivity. */
    fun readActivityOpenJumpInfo(activity: Any): JumpInfoData? {
        val jumpInfo = callGetter(activity, "getOpenActivityJumpInfo") ?: return null
        return readJumpInfo(jumpInfo)
    }

    private fun readJumpInfo(jumpInfo: Any): JumpInfoData = JumpInfoData(
        fileName = callGetterString(jumpInfo, "getFileName"),
        lineCount = callGetterInt(jumpInfo, "getLineCount"),
        id = callGetterString(jumpInfo, "getId"),
        isViewBinding = callGetterBool(jumpInfo, "isIsViewBinding"),
    )

    // ========== view interaction ==========

    /**
     * Mark a view with a color hex string (e.g. "#FF0000") in the IDE ScreenPanel.
     * Pure in-IDE operation, no ADB required.
     */
    fun markView(window: Any, view: Any, colorHex: String) {
        val screenPanel = getScreenPanel(window)
            ?: throw BridgeReflectionException("ScreenPanel not available")
        val color = parseColor(colorHex)
        val markMethod = screenPanel.javaClass.getMethod("markView",
            Class.forName(CLS_W_VIEW), java.awt.Color::class.java)
        markMethod.invoke(screenPanel, view, color)
    }

    /**
     * Clear marks — pass view to clear one, null to clear all.
     * Pure in-IDE operation, no ADB required.
     */
    fun clearMark(window: Any, view: Any?) {
        val screenPanel = getScreenPanel(window)
            ?: throw BridgeReflectionException("ScreenPanel not available")
        val clearMethod = screenPanel.javaClass.getMethod("clearMark", Class.forName(CLS_W_VIEW))
        clearMethod.invoke(screenPanel, view)
    }

    /**
     * Edit view properties on device via ADB broadcast.
     * visibility: "V"=VISIBLE, "I"=INVISIBLE, "G"=GONE
     * text: new text string (only applies to TextView subclasses on device)
     */
    fun editView(project: Any, view: Any, visibility: String?, text: String?) {
        val editViewBuilderClass = Class.forName(CLS_EDIT_VIEW_BUILDER)
        val wViewClass = Class.forName(CLS_W_VIEW)
        val builder = editViewBuilderClass.getConstructor(wViewClass).newInstance(view)
        val editMethod = editViewBuilderClass.getMethod("edit",
            Class.forName("com.bytedance.tools.codelocator.model.EditModel"))

        if (visibility != null) {
            val flagModel = buildFlagModel(visibility)
            editMethod.invoke(builder, flagModel)
        }
        if (text != null) {
            val textModelClass = Class.forName(CLS_EDIT_TEXT_MODEL)
            val textModel = textModelClass.getConstructor(String::class.java).newInstance(text)
            editMethod.invoke(builder, textModel)
        }

        val editCommand = editViewBuilderClass.getMethod("builderEditCommand").invoke(builder) as String
        sendChangeViewBroadcast(project, editCommand)
    }

    /**
     * Finish (close) the current activity on device via ADB broadcast.
     */
    fun finishActivity(project: Any, activity: Any) {
        val editActivityBuilderClass = Class.forName(CLS_EDIT_ACTIVITY_BUILDER)
        val wActivityClass = Class.forName(CLS_W_ACTIVITY)
        val builder = editActivityBuilderClass.getConstructor(wActivityClass).newInstance(activity)
        val finishModel = Class.forName(CLS_FINISH_ACTIVITY_MODEL).getConstructor().newInstance()
        editActivityBuilderClass.getMethod("edit",
            Class.forName("com.bytedance.tools.codelocator.model.EditModel")).invoke(builder, finishModel)
        val editCommand = editActivityBuilderClass.getMethod("builderEditCommand").invoke(builder) as String
        sendChangeViewBroadcast(project, editCommand)
    }

    private fun buildFlagModel(visibility: String): Any {
        // EditFlagModel(flag: Int, type: String)
        // VISIBLE=0, INVISIBLE=4, GONE=8; type constant reuses EditType values
        val flag = when (visibility.uppercase()) {
            "V", "VISIBLE" -> 0
            "I", "INVISIBLE" -> 4
            "G", "GONE" -> 8
            else -> throw BridgeReflectionException("Unknown visibility: $visibility. Use V/I/G")
        }
        val flagModelClass = Class.forName(CLS_EDIT_FLAG_MODEL)
        // EditFlagModel companion VISIBILITY_MASK="VF"; second arg selects flag type
        return flagModelClass.getConstructor(Int::class.javaPrimitiveType, String::class.java)
            .newInstance(flag, "VF")
    }

    private fun sendChangeViewBroadcast(project: Any, editCommand: String) {
        val broadcastActionClass = Class.forName(CLS_BROADCAST_ACTION)
        val broadcastAction = broadcastActionClass
            .getConstructor(String::class.java).newInstance(ACTION_CHANGE_VIEW_INFO)
        // args(String, String) → returns BroadcastAction
        broadcastActionClass.getMethod("args", String::class.java, String::class.java)
            .invoke(broadcastAction, KEY_CHANGE_VIEW, editCommand)

        val adbCommandClass = Class.forName(CLS_ADB_COMMAND)
        val adbActionClass = Class.forName("com.bytedance.tools.codelocator.device.action.AdbAction")
        val adbCommand = adbCommandClass.getConstructor(adbActionClass).newInstance(broadcastAction)

        val operateResponseClass = Class.forName(CLS_OPERATE_RESPONSE)
        val deviceManagerClass = Class.forName(CLS_DEVICE_MANAGER)
        val executeCmd = deviceManagerClass.getMethod("executeCmd",
            com.intellij.openapi.project.Project::class.java,
            adbCommandClass, Class::class.java)
        val response = executeCmd.invoke(null, project, adbCommand, operateResponseClass)
            ?: throw BridgeReflectionException("executeCmd returned null — no ADB device?")

        // Check for error in OperateResponse.data (ResultData)
        val resultData = response.javaClass.getMethod("getData").invoke(response) ?: return
        val errorMsg = resultData.javaClass.getMethod("getResult", String::class.java)
            .invoke(resultData, "Error") as? String
        if (errorMsg != null) {
            throw BridgeReflectionException("Device returned error: $errorMsg")
        }
    }

    private fun getScreenPanel(window: Any): Any? {
        val rootPanel = callGetter(window, "getRootPanel") ?: return null
        val mainPanel = callGetter(rootPanel, "getMainPanel") ?: return null
        return try {
            mainPanel.javaClass.getField("screenPanel").get(mainPanel)
        } catch (_: NoSuchFieldException) {
            callGetter(mainPanel, "getScreenPanel")
        }
    }

    private fun parseColor(colorHex: String): java.awt.Color {
        val hex = colorHex.trimStart('#')
        return when (hex.length) {
            6 -> java.awt.Color(hex.toInt(16) or (0xFF shl 24), true)
            8 -> java.awt.Color(hex.toInt(16), true)
            else -> throw BridgeReflectionException("Invalid color hex: $colorHex. Use #RRGGBB or #AARRGGBB")
        }
    }

    // ========== extra info ==========

    fun readExtraMap(app: Any, filterTag: String?): Map<String, List<ExtraNodeData>> {
        val extraMap = callGetter(app, "getExtraMap") as? Map<*, *> ?: return emptyMap()
        val result = mutableMapOf<String, List<ExtraNodeData>>()
        for ((key, value) in extraMap) {
            val tag = key as? String ?: continue
            if (filterTag != null && tag != filterTag) continue
            val infos = value as? List<*> ?: continue
            result[tag] = infos.mapNotNull { info ->
                if (info != null) buildExtraNode(info) else null
            }
        }
        return result
    }

    data class ExtraNodeData(
        val tag: String?,
        val showType: Int,
        val displayText: String?,
        val children: List<ExtraNodeData>,
    )

    private fun buildExtraNode(extra: Any): ExtraNodeData {
        val action = callGetter(extra, "getExtraAction")
        val displayText = if (action != null) callGetterString(action, "getDisplayText") else null
        val childList = callGetter(extra, "getChildren") as? List<*> ?: emptyList<Any>()
        return ExtraNodeData(
            tag = callGetterString(extra, "getTag"),
            showType = callGetterInt(extra, "getShowType"),
            displayText = displayText,
            children = childList.mapNotNull { c -> if (c != null) buildExtraNode(c) else null },
        )
    }

    private fun readExtraMapKeys(app: Any): List<String> {
        val extraMap = callGetter(app, "getExtraMap") as? Map<*, *> ?: return emptyList()
        return extraMap.keys.mapNotNull { it as? String }
    }

    // ========== reflection primitives ==========

    private fun readField(obj: Any, fieldName: String): Any? {
        return try {
            // Kotlin properties compile to a backing field + getter
            val getter = obj.javaClass.getMethod("get${fieldName.replaceFirstChar { it.uppercaseChar() }}")
            getter.invoke(obj)
        } catch (_: NoSuchMethodException) {
            try {
                val field = obj.javaClass.getDeclaredField(fieldName)
                field.isAccessible = true
                field.get(obj)
            } catch (e: ReflectiveOperationException) {
                log.debug("readField failed: ${obj.javaClass.name}.$fieldName — ${e.message}")
                null
            }
        } catch (e: ReflectiveOperationException) {
            log.debug("readField failed: ${obj.javaClass.name}.$fieldName — ${e.message}")
            null
        }
    }

    private fun callGetter(obj: Any, methodName: String): Any? {
        return try {
            obj.javaClass.getMethod(methodName).invoke(obj)
        } catch (e: ReflectiveOperationException) {
            log.debug("callGetter failed: ${obj.javaClass.name}.$methodName — ${e.message}")
            null
        }
    }

    private fun callGetterString(obj: Any, methodName: String): String? =
        callGetter(obj, methodName) as? String

    private fun callGetterInt(obj: Any, methodName: String): Int =
        (callGetter(obj, methodName) as? Number)?.toInt() ?: 0

    private fun callGetterLong(obj: Any, methodName: String): Long =
        (callGetter(obj, methodName) as? Number)?.toLong() ?: 0L

    private fun callGetterFloat(obj: Any, methodName: String): Float =
        (callGetter(obj, methodName) as? Number)?.toFloat() ?: 0f

    private fun callGetterBool(obj: Any, methodName: String): Boolean =
        callGetter(obj, methodName) as? Boolean ?: false

    @Suppress("UNCHECKED_CAST")
    private fun readStringMap(obj: Any, methodName: String): Map<String, String> =
        (callGetter(obj, methodName) as? Map<String, String>) ?: emptyMap()

    private fun tryLoadClass(name: String): Class<*>? {
        return try {
            Class.forName(name)
        } catch (_: ClassNotFoundException) {
            null
        }
    }

    class BridgeReflectionException(message: String, cause: Throwable? = null) :
        RuntimeException(message, cause)
}
