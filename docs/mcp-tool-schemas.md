# CodeLocator MCP Tool Schemas

Machine-readable interface documentation for all MCP tools exposed by CodeLocatorMcpPlugin.
Designed for future skills/agent integration.

---

## codelocator_bridge_status

Get CodeLocator bridge runtime status. / 获取 CodeLocator 桥接运行状态。

**Parameters**: none

**Returns**: `RuntimeSnapshot`

```json
{
  "enabled": true,
  "running": true,
  "port": 0,
  "codeLocatorInstalled": true,
  "openProjects": [
    { "name": "MyApp", "path": "/home/user/MyApp", "hasCodeLocatorWindow": true }
  ]
}
```

| Field | Type | Description |
|-------|------|-------------|
| enabled | boolean | Whether MCP integration is enabled in settings |
| running | boolean | Whether the bridge is active |
| port | int | Reserved (always 0) |
| baseUrl | string? | Reserved (always null) |
| codeLocatorInstalled | boolean | Whether upstream CodeLocator plugin is installed |
| lastError | string? | Last error message, if any |
| openProjects | ProjectSnapshot[] | List of open IDE projects |

---

## codelocator_list_projects

List IDE projects visible to CodeLocator. / 列出 CodeLocator 当前可见的 IDE 项目。

**Parameters**: none

**Returns**: `ListProjectsResult`

```json
{
  "bridgeEnabled": true,
  "bridgeRunning": true,
  "projects": [
    { "name": "MyApp", "path": "/home/user/MyApp", "hasCodeLocatorWindow": true }
  ]
}
```

---

## codelocator_grab

Trigger a fresh CodeLocator grab. / 触发一次新的 CodeLocator 抓取。

**Parameters**:

| Param | Type | Default | Description |
|-------|------|---------|-------------|
| projectPath | string? | null | Absolute project path (required when multiple projects open) |
| stopAnim | boolean | false | Stop animations before grab |

**Returns**: `GrabResponse`

```json
{
  "ok": true,
  "projectName": "MyApp",
  "projectPath": "/home/user/MyApp",
  "stopAnim": false,
  "message": "Grab requested."
}
```

---

## codelocator_get_app_info

Get application metadata from the latest grab. / 获取最近一次抓取中的应用元数据。

**Parameters**:

| Param | Type | Default | Description |
|-------|------|---------|-------------|
| projectPath | string? | null | Absolute project path |

**Returns**: `AppInfoResult`

```json
{
  "ok": true,
  "packageName": "com.example.app",
  "sdkVersion": "1.2.0",
  "density": 3.0,
  "densityDpi": 480,
  "screenWidth": 1080,
  "screenHeight": 2400,
  "realWidth": 1080,
  "realHeight": 2400,
  "orientation": 1,
  "statusBarHeight": 66,
  "navigationBarHeight": 48,
  "androidVersion": 33,
  "deviceInfo": "Pixel 7",
  "grabTime": 1713000000000,
  "isDebug": true,
  "hasSDK": true,
  "appInfo": { "versionName": "1.0.0", "versionCode": "1" },
  "hasActivity": true,
  "hasFileTree": true,
  "extraTags": ["perf", "network"]
}
```

| Field | Type | Description |
|-------|------|-------------|
| packageName | string? | Android package name |
| sdkVersion | string? | CodeLocator SDK version |
| density | float | Screen density |
| densityDpi | int | Screen density DPI |
| screenWidth/Height | int | Logical screen size |
| realWidth/Height | int | Physical screen size |
| orientation | int | 0=undefined, 1=portrait, 2=landscape |
| statusBarHeight | int | Status bar height (px) |
| navigationBarHeight | int | Navigation bar height (px) |
| androidVersion | int | Android API level |
| deviceInfo | string? | Device model info |
| grabTime | long | Grab timestamp (epoch ms) |
| isDebug | boolean | Whether the app is in debug mode |
| hasSDK | boolean | Whether CodeLocator SDK is embedded |
| appInfo | map | Custom app info key-value pairs |
| hasActivity | boolean | Whether Activity data is available |
| hasFileTree | boolean | Whether file tree data is available |
| extraTags | string[] | Available extra info tag names |

---

## codelocator_get_activity_info

Get current activity summary. / 获取当前 Activity 摘要。

**Parameters**: `projectPath?`

**Returns**: `ActivityInfoResult`

```json
{
  "ok": true,
  "className": "com.example.MainActivity",
  "memAddr": "0x7f001234",
  "startInfo": "action=MAIN category=LAUNCHER",
  "fragmentCount": 3,
  "decorViewCount": 1
}
```

---

## codelocator_get_view_tree

Get the view hierarchy tree. / 获取视图层级树。

**Parameters**:

| Param | Type | Default | Description |
|-------|------|---------|-------------|
| projectPath | string? | null | Absolute project path |
| maxDepth | int | 4 | Maximum child traversal depth |

**Returns**: `ViewTreeResult`

```json
{
  "ok": true,
  "projectName": "MyApp",
  "rootNodes": [
    {
      "memAddr": "0xA",
      "className": "DecorView",
      "visibility": "V",
      "left": 0, "top": 0, "right": 1080, "bottom": 2400,
      "childCount": 1,
      "children": [
        {
          "memAddr": "0xB",
          "className": "FrameLayout",
          "idStr": "content",
          "visibility": "V",
          "childCount": 2,
          "children": []
        }
      ]
    }
  ],
  "totalViewCount": 42,
  "maxDepthUsed": 4
}
```

| ViewNode Field | Type | Description |
|----------------|------|-------------|
| memAddr | string? | View memory address (unique identifier) |
| className | string? | View class name |
| idStr | string? | Android resource ID string |
| visibility | string? | "V" (visible), "I" (invisible), "G" (gone) |
| text | string? | Text content (for TextViews) |
| left/top/right/bottom | int | Draw bounds (absolute screen position) |
| childCount | int | Total number of children |
| children | ViewNode[] | Child nodes (truncated by maxDepth) |

---

## codelocator_find_view

Find a view by memAddr, id, or text. / 按 memAddr、id 或文本查找视图。

**Parameters**: Provide at least one of `memAddr`, `viewId`, `text`.

| Param | Type | Description |
|-------|------|-------------|
| projectPath | string? | Absolute project path |
| memAddr | string? | View memory address |
| viewId | string? | Android view resource ID |
| text | string? | Visible text content |

**Returns**: `FindViewResult`

```json
{
  "ok": true,
  "view": { "...": "full ViewDetailResult" }
}
```

---

## codelocator_get_view_detail

Get all properties for a specific view. / 获取指定视图的全部属性。

**Parameters**:

| Param | Type | Description |
|-------|------|-------------|
| projectPath | string? | Absolute project path |
| memAddr | string | Target view memory address (required) |

**Returns**: `ViewDetailResult`

```json
{
  "ok": true,
  "memAddr": "0xB",
  "className": "AppCompatTextView",
  "idStr": "tv_title",
  "id": 2131230800,
  "visibility": "V",
  "alpha": 1.0,
  "left": 16, "top": 100, "right": 1064, "bottom": 148,
  "drawLeft": 16, "drawTop": 100, "drawRight": 1064, "drawBottom": 148,
  "scrollX": 0, "scrollY": 0,
  "scaleX": 1.0, "scaleY": 1.0,
  "translationX": 0.0, "translationY": 0.0,
  "pivotX": 524.0, "pivotY": 24.0,
  "paddingLeft": 0, "paddingTop": 0, "paddingRight": 0, "paddingBottom": 0,
  "marginLeft": 16, "marginTop": 8, "marginRight": 16, "marginBottom": 0,
  "layoutWidth": -1, "layoutHeight": -2,
  "isClickable": false, "isLongClickable": false,
  "isEnabled": true, "isFocusable": false, "isFocused": false,
  "isPressed": false, "isSelected": false,
  "backgroundColor": "#FFFFFF",
  "text": "Hello World",
  "textColor": "#333333",
  "textSize": 16.0,
  "lineHeight": 24,
  "textAlignment": 0,
  "clickTag": "com.example.MainActivity$1",
  "touchTag": null,
  "findViewByIdTag": "com.example.R.id.tv_title",
  "xmlTag": "activity_main.xml",
  "viewHolderTag": null,
  "adapterTag": null,
  "drawableTag": null,
  "imagePath": null,
  "zIndex": "001.000.001",
  "childCount": 0
}
```

| Field | Type | Description |
|-------|------|-------------|
| memAddr | string? | Memory address (unique view ID) |
| className | string? | Full class name |
| idStr | string? | Resource ID string |
| id | int | Numeric resource ID |
| visibility | string? | V/I/G |
| alpha | float | View alpha |
| left/top/right/bottom | int | Layout bounds |
| drawLeft/drawTop/drawRight/drawBottom | int | Absolute draw bounds |
| scrollX/scrollY | int | Scroll offset |
| scaleX/scaleY | float | Scale factors |
| translationX/translationY | float | Translation offset |
| pivotX/pivotY | float | Pivot point |
| paddingLeft/Top/Right/Bottom | int | Padding (px) |
| marginLeft/Top/Right/Bottom | int | Margin (px) |
| layoutWidth/Height | int | LayoutParams (-1=MATCH, -2=WRAP) |
| isClickable | boolean | Clickable flag |
| isLongClickable | boolean | Long-clickable flag |
| isEnabled | boolean | Enabled flag |
| isFocusable/isFocused | boolean | Focus state |
| isPressed/isSelected | boolean | Pressed/selected state |
| backgroundColor | string? | Background color hex |
| text | string? | Text content |
| textColor | string? | Text color hex |
| textSize | float | Text size (sp) |
| lineHeight | int | Line height (px) |
| textAlignment | int | Text alignment |
| clickTag | string? | Click listener code location |
| touchTag | string? | Touch listener code location |
| findViewByIdTag | string? | findViewById code location |
| xmlTag | string? | XML layout file name |
| viewHolderTag | string? | ViewHolder class |
| adapterTag | string? | Adapter class |
| drawableTag | string? | Drawable resource tag |
| imagePath | string? | Image resource path |
| zIndex | string? | Z-index in hierarchy |
| childCount | int | Number of direct children |

---

## codelocator_get_fragment_tree

Get fragment hierarchy. / 获取 Fragment 层级树。

**Parameters**: `projectPath?`

**Returns**: `FragmentTreeResult`

```json
{
  "ok": true,
  "projectName": "MyApp",
  "fragments": [
    {
      "className": "com.example.HomeFragment",
      "memAddr": "0xF1",
      "tag": "home",
      "id": 2131230801,
      "isVisible": true,
      "isAdded": true,
      "userVisibleHint": true,
      "children": [
        { "className": "com.example.ListFragment", "isVisible": true, "isAdded": true }
      ]
    }
  ]
}
```

---

## codelocator_get_file_tree

Get application file tree. / 获取应用文件树。

**Parameters**:

| Param | Type | Default | Description |
|-------|------|---------|-------------|
| projectPath | string? | null | Absolute project path |
| maxDepth | int | 3 | Maximum traversal depth |

**Returns**: `FileTreeResult`

```json
{
  "ok": true,
  "projectName": "MyApp",
  "rootFile": {
    "name": "com.example.app",
    "absolutePath": "/data/data/com.example.app",
    "isDirectory": true,
    "childCount": 3,
    "children": [
      { "name": "shared_prefs", "isDirectory": true, "childCount": 2, "children": [] },
      { "name": "cache", "isDirectory": true, "childCount": 0, "children": [] },
      { "name": "databases", "isDirectory": true, "childCount": 1, "children": [] }
    ]
  }
}
```

| FileNode Field | Type | Description |
|----------------|------|-------------|
| name | string? | File/directory name |
| absolutePath | string? | Absolute path on device |
| length | long | File size (bytes); directories aggregate children |
| isDirectory | boolean | Directory flag |
| lastModified | long | Last modified timestamp (epoch ms) |
| childCount | int | Total number of children |
| children | FileNode[] | Child entries (truncated by maxDepth) |

---

## codelocator_get_extra_info

Get custom extra info grouped by tag. / 获取按 tag 分组的自定义扩展信息。

**Parameters**:

| Param | Type | Default | Description |
|-------|------|---------|-------------|
| projectPath | string? | null | Absolute project path |
| tag | string? | null | Filter by specific tag (returns all if null) |

**Returns**: `ExtraInfoResult`

```json
{
  "ok": true,
  "projectName": "MyApp",
  "extras": {
    "perf": [
      { "tag": "perf", "showType": 1, "displayText": "render_time=16ms", "children": [] }
    ],
    "network": [
      { "tag": "network", "showType": 1, "displayText": "api_count=12", "children": [] }
    ]
  }
}
```

| ExtraInfoNode Field | Type | Description |
|---------------------|------|-------------|
| tag | string? | Extra info category tag |
| showType | int | 0=TABLE, 1=TREE, 2=BOTH |
| displayText | string? | Display text from ExtraAction |
| children | ExtraInfoNode[] | Child extra nodes |
