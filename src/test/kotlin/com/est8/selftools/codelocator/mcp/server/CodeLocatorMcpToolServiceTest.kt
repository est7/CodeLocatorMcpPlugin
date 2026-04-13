package com.est8.selftools.codelocator.mcp.server

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CodeLocatorMcpToolServiceTest {

    // ── bridgeStatus ──

    @Test
    fun `bridgeStatus returns exact snapshot from bridge facade`() {
        val service = serviceWith(
            snapshot = snapshot(enabled = true, running = true, port = 33333,
                baseUrl = "http://127.0.0.1:33333/mcp", installed = true,
                projects = listOf(ProjectSnapshot("Demo", "/tmp/demo", true))),
        )
        val result = service.bridgeStatus()
        assertTrue(result.enabled)
        assertTrue(result.running)
        assertEquals(33333, result.port)
        assertEquals(1, result.openProjects.size)
        assertEquals("Demo", result.openProjects.single().name)
    }

    // ── listProjects ──

    @Test
    fun `listProjects exposes openProjects and running state`() {
        val service = serviceWith(
            snapshot = snapshot(enabled = false, running = false,
                projects = listOf(ProjectSnapshot("A", "/a", false), ProjectSnapshot("B", "/b", true))),
        )
        val result = service.listProjects()
        assertFalse(result.bridgeEnabled)
        assertEquals(2, result.projects.size)
        assertTrue(result.projects[1].hasCodeLocatorWindow)
    }

    // ── requestGrab ──

    @Test
    fun `requestGrab forwards project path and stopAnim`() {
        val fake = FakeBridgeFacade(
            snapshot = snapshot(enabled = true),
            grabResponse = GrabResponse(ok = true, projectName = "Demo", projectPath = "/tmp/demo",
                stopAnim = true, message = "Grab requested."),
        )
        val result = CodeLocatorMcpToolService(fake).requestGrab("/tmp/demo", true)
        assertEquals("/tmp/demo", fake.lastGrabProjectPath)
        assertTrue(fake.lastGrabStopAnim!!)
        assertTrue(result.ok)
        assertEquals("Demo", result.projectName)
    }

    // ── getAppInfo ──

    @Test
    fun `getAppInfo returns app metadata`() {
        val service = serviceWith(
            appInfo = AppInfoResult(ok = true, packageName = "com.example", androidVersion = 33,
                screenWidth = 1080, screenHeight = 2400, grabTime = 1000L,
                appInfo = mapOf("key" to "val"), extraTags = listOf("tag1")),
        )
        val result = service.getAppInfo(null)
        assertTrue(result.ok)
        assertEquals("com.example", result.packageName)
        assertEquals(33, result.androidVersion)
        assertEquals(1080, result.screenWidth)
        assertEquals(1000L, result.grabTime)
        assertEquals("val", result.appInfo["key"])
        assertEquals(listOf("tag1"), result.extraTags)
    }

    @Test
    fun `getAppInfo returns error when facade returns error`() {
        val service = serviceWith(appInfo = AppInfoResult(ok = false, error = "No grab data"))
        val result = service.getAppInfo(null)
        assertFalse(result.ok)
        assertEquals("No grab data", result.error)
    }

    // ── getActivityInfo ──

    @Test
    fun `getActivityInfo returns activity summary`() {
        val service = serviceWith(
            activityInfo = ActivityInfoResult(ok = true, className = "MainActivity",
                memAddr = "0x1234", startInfo = "intent", fragmentCount = 3, decorViewCount = 1),
        )
        val result = service.getActivityInfo(null)
        assertTrue(result.ok)
        assertEquals("MainActivity", result.className)
        assertEquals(3, result.fragmentCount)
    }

    // ── getViewTree ──

    @Test
    fun `getViewTree returns tree with totalViewCount`() {
        val child = ViewNode(memAddr = "0xB", className = "TextView", idStr = "tv_title",
            visibility = "V", text = "Hello", childCount = 0)
        val root = ViewNode(memAddr = "0xA", className = "FrameLayout",
            visibility = "V", childCount = 1, children = listOf(child))
        val service = serviceWith(
            viewTree = ViewTreeResult(ok = true, projectName = "Demo",
                rootNodes = listOf(root), totalViewCount = 2, maxDepthUsed = 4),
        )
        val result = service.getViewTree(null, 4)
        assertTrue(result.ok)
        assertEquals(2, result.totalViewCount)
        assertEquals(1, result.rootNodes.size)
        assertEquals("FrameLayout", result.rootNodes[0].className)
        assertEquals("Hello", result.rootNodes[0].children[0].text)
    }

    // ── findView ──

    @Test
    fun `findView returns view detail when found`() {
        val detail = ViewDetailResult(ok = true, memAddr = "0xC", className = "Button",
            idStr = "btn_ok", text = "OK", isClickable = true)
        val service = serviceWith(findView = FindViewResult(ok = true, view = detail))
        val result = service.findView(null, "btn_ok", null, null)
        assertTrue(result.ok)
        assertNotNull(result.view)
        assertEquals("Button", result.view!!.className)
        assertTrue(result.view!!.isClickable)
    }

    @Test
    fun `findView returns error when not found`() {
        val service = serviceWith(findView = FindViewResult(ok = false, error = "View not found."))
        val result = service.findView(null, null, null, "0xDEAD")
        assertFalse(result.ok)
        assertNull(result.view)
    }

    // ── getViewDetail ──

    @Test
    fun `getViewDetail returns full view properties`() {
        val service = serviceWith(
            viewDetail = ViewDetailResult(ok = true, memAddr = "0xD", className = "ImageView",
                visibility = "V", alpha = 0.5f, left = 10, top = 20, right = 110, bottom = 120,
                paddingLeft = 8, isClickable = false, clickTag = "lambda\$1",
                xmlTag = "main_layout.xml"),
        )
        val result = service.getViewDetail(null, "0xD")
        assertTrue(result.ok)
        assertEquals("ImageView", result.className)
        assertEquals(0.5f, result.alpha)
        assertEquals(8, result.paddingLeft)
        assertEquals("lambda\$1", result.clickTag)
    }

    // ── getFragmentTree ──

    @Test
    fun `getFragmentTree returns nested fragments`() {
        val child = FragmentNode(className = "ChildFragment", isVisible = true, isAdded = true)
        val parent = FragmentNode(className = "ParentFragment", memAddr = "0xF1",
            isVisible = true, isAdded = true, userVisibleHint = true,
            children = listOf(child))
        val service = serviceWith(
            fragmentTree = FragmentTreeResult(ok = true, projectName = "Demo",
                fragments = listOf(parent)),
        )
        val result = service.getFragmentTree(null)
        assertTrue(result.ok)
        assertEquals(1, result.fragments.size)
        assertEquals("ParentFragment", result.fragments[0].className)
        assertEquals("ChildFragment", result.fragments[0].children[0].className)
    }

    // ── getFileTree ──

    @Test
    fun `getFileTree returns file hierarchy`() {
        val file = FileNode(name = "prefs.xml", absolutePath = "/data/data/com.example/prefs.xml",
            length = 1024, isDirectory = false, lastModified = 2000L)
        val dir = FileNode(name = "com.example", absolutePath = "/data/data/com.example",
            isDirectory = true, childCount = 1, children = listOf(file))
        val service = serviceWith(
            fileTree = FileTreeResult(ok = true, projectName = "Demo", rootFile = dir),
        )
        val result = service.getFileTree(null, 3)
        assertTrue(result.ok)
        assertNotNull(result.rootFile)
        assertTrue(result.rootFile!!.isDirectory)
        assertEquals("prefs.xml", result.rootFile!!.children[0].name)
    }

    // ── getExtraInfo ──

    @Test
    fun `getExtraInfo returns extras grouped by tag`() {
        val node = ExtraInfoNode(tag = "perf", showType = 1, displayText = "render=16ms")
        val service = serviceWith(
            extraInfo = ExtraInfoResult(ok = true, projectName = "Demo",
                extras = mapOf("perf" to listOf(node))),
        )
        val result = service.getExtraInfo(null, "perf")
        assertTrue(result.ok)
        assertEquals(1, result.extras.size)
        assertEquals("render=16ms", result.extras["perf"]!![0].displayText)
    }

    @Test
    fun `getExtraInfo returns empty when no extras`() {
        val service = serviceWith(
            extraInfo = ExtraInfoResult(ok = true, extras = emptyMap()),
        )
        val result = service.getExtraInfo(null, null)
        assertTrue(result.ok)
        assertTrue(result.extras.isEmpty())
    }

    // ── helpers ──

    private fun snapshot(
        enabled: Boolean = false, running: Boolean = false, port: Int = 0,
        baseUrl: String? = null, installed: Boolean = false, lastError: String? = null,
        projects: List<ProjectSnapshot> = emptyList(),
    ) = RuntimeSnapshot(enabled, running, port, baseUrl, installed, lastError, projects)

    private fun serviceWith(
        snapshot: RuntimeSnapshot = snapshot(),
        grabResponse: GrabResponse = GrabResponse(ok = false, error = "not configured"),
        appInfo: AppInfoResult = AppInfoResult(ok = false, error = "not configured"),
        activityInfo: ActivityInfoResult = ActivityInfoResult(ok = false, error = "not configured"),
        viewTree: ViewTreeResult = ViewTreeResult(ok = false, error = "not configured"),
        findView: FindViewResult = FindViewResult(ok = false, error = "not configured"),
        viewDetail: ViewDetailResult = ViewDetailResult(ok = false, error = "not configured"),
        fragmentTree: FragmentTreeResult = FragmentTreeResult(ok = false, error = "not configured"),
        fileTree: FileTreeResult = FileTreeResult(ok = false, error = "not configured"),
        extraInfo: ExtraInfoResult = ExtraInfoResult(ok = false, error = "not configured"),
    ) = CodeLocatorMcpToolService(
        FakeBridgeFacade(snapshot, grabResponse, appInfo, activityInfo, viewTree,
            findView, viewDetail, fragmentTree, fileTree, extraInfo),
    )

    private class FakeBridgeFacade(
        private val snapshot: RuntimeSnapshot,
        private val grabResponse: GrabResponse = GrabResponse(ok = false, error = "missing"),
        private val appInfo: AppInfoResult = AppInfoResult(ok = false),
        private val activityInfo: ActivityInfoResult = ActivityInfoResult(ok = false),
        private val viewTree: ViewTreeResult = ViewTreeResult(ok = false),
        private val findView: FindViewResult = FindViewResult(ok = false),
        private val viewDetail: ViewDetailResult = ViewDetailResult(ok = false),
        private val fragmentTree: FragmentTreeResult = FragmentTreeResult(ok = false),
        private val fileTree: FileTreeResult = FileTreeResult(ok = false),
        private val extraInfo: ExtraInfoResult = ExtraInfoResult(ok = false),
    ) : CodeLocatorMcpBridgeFacade {
        var lastGrabProjectPath: String? = null
        var lastGrabStopAnim: Boolean? = null

        override fun runtimeSnapshot(): RuntimeSnapshot = snapshot

        override fun requestGrab(projectPath: String?, stopAnim: Boolean): GrabResponse {
            lastGrabProjectPath = projectPath
            lastGrabStopAnim = stopAnim
            return grabResponse
        }

        override fun getAppInfo(projectPath: String?): AppInfoResult = appInfo
        override fun getActivityInfo(projectPath: String?): ActivityInfoResult = activityInfo
        override fun getViewTree(projectPath: String?, maxDepth: Int): ViewTreeResult = viewTree
        override fun findView(projectPath: String?, viewId: String?, text: String?, memAddr: String?): FindViewResult = findView
        override fun getViewDetail(projectPath: String?, memAddr: String): ViewDetailResult = viewDetail
        override fun getFragmentTree(projectPath: String?): FragmentTreeResult = fragmentTree
        override fun getFileTree(projectPath: String?, maxDepth: Int): FileTreeResult = fileTree
        override fun getExtraInfo(projectPath: String?, tag: String?): ExtraInfoResult = extraInfo
    }
}
