package com.est8.selftools.codelocator.mcp.server

import kotlinx.serialization.Serializable

// ── existing models ──

@Serializable
data class ProjectSnapshot(
    val name: String,
    val path: String?,
    val hasCodeLocatorWindow: Boolean,
)

@Serializable
data class RuntimeSnapshot(
    val enabled: Boolean,
    val running: Boolean,
    val port: Int,
    val baseUrl: String?,
    val codeLocatorInstalled: Boolean,
    val lastError: String?,
    val openProjects: List<ProjectSnapshot>,
)

@Serializable
data class GrabResponse(
    val ok: Boolean,
    val projectName: String? = null,
    val projectPath: String? = null,
    val stopAnim: Boolean? = null,
    val message: String? = null,
    val error: String? = null,
)

@Serializable
data class ListProjectsResult(
    val bridgeEnabled: Boolean,
    val bridgeRunning: Boolean,
    val projects: List<ProjectSnapshot>,
)

// ── app info ──

@Serializable
data class AppInfoResult(
    val ok: Boolean,
    val error: String? = null,
    val packageName: String? = null,
    val sdkVersion: String? = null,
    val minPluginVersion: String? = null,
    val density: Float = 0f,
    val densityDpi: Int = 0,
    val screenWidth: Int = 0,
    val screenHeight: Int = 0,
    val realWidth: Int = 0,
    val realHeight: Int = 0,
    val orientation: Int = 0,
    val statusBarHeight: Int = 0,
    val navigationBarHeight: Int = 0,
    val androidVersion: Int = 0,
    val deviceInfo: String? = null,
    val grabTime: Long = 0,
    val isDebug: Boolean = false,
    val hasSDK: Boolean = false,
    val appInfo: Map<String, String> = emptyMap(),
    val hasActivity: Boolean = false,
    val hasFileTree: Boolean = false,
    val extraTags: List<String> = emptyList(),
)

// ── activity info ──

@Serializable
data class ActivityInfoResult(
    val ok: Boolean,
    val error: String? = null,
    val className: String? = null,
    val memAddr: String? = null,
    val startInfo: String? = null,
    val fragmentCount: Int = 0,
    val decorViewCount: Int = 0,
)

// ── view tree ──

@Serializable
data class ViewNode(
    val memAddr: String? = null,
    val className: String? = null,
    val idStr: String? = null,
    val visibility: String? = null,
    val text: String? = null,
    val left: Int = 0,
    val top: Int = 0,
    val right: Int = 0,
    val bottom: Int = 0,
    val childCount: Int = 0,
    val children: List<ViewNode> = emptyList(),
)

@Serializable
data class ViewTreeResult(
    val ok: Boolean,
    val error: String? = null,
    val projectName: String? = null,
    val rootNodes: List<ViewNode> = emptyList(),
    val totalViewCount: Int = 0,
    val maxDepthUsed: Int = 0,
)

// ── view detail ──

@Serializable
data class ViewDetailResult(
    val ok: Boolean,
    val error: String? = null,
    val memAddr: String? = null,
    val className: String? = null,
    val idStr: String? = null,
    val id: Int = -1,
    val visibility: String? = null,
    val alpha: Float = 1f,
    val left: Int = 0, val top: Int = 0, val right: Int = 0, val bottom: Int = 0,
    val drawLeft: Int = 0, val drawTop: Int = 0, val drawRight: Int = 0, val drawBottom: Int = 0,
    val scrollX: Int = 0, val scrollY: Int = 0,
    val scaleX: Float = 1f, val scaleY: Float = 1f,
    val translationX: Float = 0f, val translationY: Float = 0f,
    val pivotX: Float = 0f, val pivotY: Float = 0f,
    val paddingLeft: Int = 0, val paddingTop: Int = 0,
    val paddingRight: Int = 0, val paddingBottom: Int = 0,
    val marginLeft: Int = 0, val marginTop: Int = 0,
    val marginRight: Int = 0, val marginBottom: Int = 0,
    val layoutWidth: Int = 0, val layoutHeight: Int = 0,
    val isClickable: Boolean = false, val isLongClickable: Boolean = false,
    val isEnabled: Boolean = false, val isFocusable: Boolean = false,
    val isFocused: Boolean = false, val isPressed: Boolean = false, val isSelected: Boolean = false,
    val backgroundColor: String? = null,
    val text: String? = null, val textColor: String? = null,
    val textSize: Float = 0f, val lineHeight: Int = 0, val textAlignment: Int = 0,
    val clickTag: String? = null, val touchTag: String? = null,
    val findViewByIdTag: String? = null, val xmlTag: String? = null,
    val viewHolderTag: String? = null, val adapterTag: String? = null,
    val drawableTag: String? = null, val imagePath: String? = null,
    val zIndex: String? = null,
    val childCount: Int = 0,
)

// ── find view ──

@Serializable
data class FindViewResult(
    val ok: Boolean,
    val error: String? = null,
    val view: ViewDetailResult? = null,
)

// ── fragment tree ──

@Serializable
data class FragmentNode(
    val className: String? = null,
    val memAddr: String? = null,
    val tag: String? = null,
    val id: Int = -1,
    val isVisible: Boolean = false,
    val isAdded: Boolean = false,
    val userVisibleHint: Boolean = false,
    val children: List<FragmentNode> = emptyList(),
)

@Serializable
data class FragmentTreeResult(
    val ok: Boolean,
    val error: String? = null,
    val projectName: String? = null,
    val fragments: List<FragmentNode> = emptyList(),
)

// ── file tree ──

@Serializable
data class FileNode(
    val name: String? = null,
    val absolutePath: String? = null,
    val length: Long = 0,
    val isDirectory: Boolean = false,
    val lastModified: Long = 0,
    val childCount: Int = 0,
    val children: List<FileNode> = emptyList(),
)

@Serializable
data class FileTreeResult(
    val ok: Boolean,
    val error: String? = null,
    val projectName: String? = null,
    val rootFile: FileNode? = null,
)

// ── jump info ──

@Serializable
data class JumpInfoItem(
    val fileName: String? = null,
    val lineCount: Int = -1,
    val id: String? = null,
    val isViewBinding: Boolean = false,
)

@Serializable
data class ResolveJumpResult(
    val ok: Boolean,
    val error: String? = null,
    val projectName: String? = null,
    /** click listener jump targets (from WView.clickJumpInfo) */
    val clickJumps: List<JumpInfoItem> = emptyList(),
    /** touch listener jump targets (from WView.touchJumpInfo) */
    val touchJumps: List<JumpInfoItem> = emptyList(),
    /** XML layout file (from WView.xmlJumpInfo) */
    val xmlJump: JumpInfoItem? = null,
    /** ViewHolder class name (from WView.viewHolderTag — class name string, not JumpInfo) */
    val viewHolderClassName: String? = null,
    /** Activity open-site jump target (from WActivity.openActivityJumpInfo) */
    val activityOpenJump: JumpInfoItem? = null,
)

// ── view interaction (side-effecting) ──

@Serializable
data class MarkViewResult(
    val ok: Boolean,
    val error: String? = null,
    val memAddr: String? = null,
    val colorHex: String? = null,
)

@Serializable
data class ClearMarkResult(
    val ok: Boolean,
    val error: String? = null,
    val memAddr: String? = null,
    val clearedAll: Boolean = false,
)

@Serializable
data class EditViewResult(
    val ok: Boolean,
    val error: String? = null,
    val memAddr: String? = null,
    val visibility: String? = null,
    val text: String? = null,
    val message: String? = null,
)

@Serializable
data class FinishActivityResult(
    val ok: Boolean,
    val error: String? = null,
    val activityMemAddr: String? = null,
    val message: String? = null,
)

// ── extra info ──

@Serializable
data class ExtraInfoNode(
    val tag: String? = null,
    val showType: Int = 0,
    val displayText: String? = null,
    val children: List<ExtraInfoNode> = emptyList(),
)

@Serializable
data class ExtraInfoResult(
    val ok: Boolean,
    val error: String? = null,
    val projectName: String? = null,
    val extras: Map<String, List<ExtraInfoNode>> = emptyMap(),
)
