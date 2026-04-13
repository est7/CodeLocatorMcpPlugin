package com.est8.selftools.codelocator.mcp.server

class CodeLocatorMcpToolService(
    private val facade: CodeLocatorMcpBridgeFacade,
) {
    fun bridgeStatus(): RuntimeSnapshot =
        facade.runtimeSnapshot()

    fun listProjects(): ListProjectsResult {
        val snapshot = facade.runtimeSnapshot()
        return ListProjectsResult(
            bridgeEnabled = snapshot.enabled,
            bridgeRunning = snapshot.running,
            projects = snapshot.openProjects,
        )
    }

    fun requestGrab(projectPath: String?, stopAnim: Boolean): GrabResponse =
        facade.requestGrab(projectPath, stopAnim)

    fun getAppInfo(projectPath: String?): AppInfoResult =
        facade.getAppInfo(projectPath)

    fun getActivityInfo(projectPath: String?): ActivityInfoResult =
        facade.getActivityInfo(projectPath)

    fun getViewTree(projectPath: String?, maxDepth: Int): ViewTreeResult =
        facade.getViewTree(projectPath, maxDepth)

    fun findView(projectPath: String?, viewId: String?, text: String?, memAddr: String?): FindViewResult =
        facade.findView(projectPath, viewId, text, memAddr)

    fun getViewDetail(projectPath: String?, memAddr: String): ViewDetailResult =
        facade.getViewDetail(projectPath, memAddr)

    fun getFragmentTree(projectPath: String?): FragmentTreeResult =
        facade.getFragmentTree(projectPath)

    fun getFileTree(projectPath: String?, maxDepth: Int): FileTreeResult =
        facade.getFileTree(projectPath, maxDepth)

    fun getExtraInfo(projectPath: String?, tag: String?): ExtraInfoResult =
        facade.getExtraInfo(projectPath, tag)

    fun resolveJump(projectPath: String?, memAddr: String?): ResolveJumpResult =
        facade.resolveJump(projectPath, memAddr)

    fun markView(projectPath: String?, memAddr: String, colorHex: String): MarkViewResult =
        facade.markView(projectPath, memAddr, colorHex)

    fun clearMark(projectPath: String?, memAddr: String?): ClearMarkResult =
        facade.clearMark(projectPath, memAddr)

    fun editView(projectPath: String?, memAddr: String, visibility: String?, text: String?): EditViewResult =
        facade.editView(projectPath, memAddr, visibility, text)

    fun finishActivity(projectPath: String?): FinishActivityResult =
        facade.finishActivity(projectPath)
}
