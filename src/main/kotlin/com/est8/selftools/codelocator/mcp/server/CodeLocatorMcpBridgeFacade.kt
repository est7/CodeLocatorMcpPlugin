package com.est8.selftools.codelocator.mcp.server

interface CodeLocatorMcpBridgeFacade {
    fun runtimeSnapshot(): RuntimeSnapshot
    fun requestGrab(projectPath: String?, stopAnim: Boolean): GrabResponse
    fun getAppInfo(projectPath: String?): AppInfoResult
    fun getActivityInfo(projectPath: String?): ActivityInfoResult
    fun getViewTree(projectPath: String?, maxDepth: Int): ViewTreeResult
    fun findView(projectPath: String?, viewId: String?, text: String?, memAddr: String?): FindViewResult
    fun getViewDetail(projectPath: String?, memAddr: String): ViewDetailResult
    fun getFragmentTree(projectPath: String?): FragmentTreeResult
    fun getFileTree(projectPath: String?, maxDepth: Int): FileTreeResult
    fun getExtraInfo(projectPath: String?, tag: String?): ExtraInfoResult
}
