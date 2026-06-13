# 开发 Git Notes 管理模块

> **Workspace:** /home/jiangyong/ws/bytedance/solo0601/JY-073/JY-073-6

---

**User**

开发一个 Git Notes 管理模块，支持为任意 commit 添加、编辑、删除 Git Notes，在历史视图中显示 notes 标记，支持按 notes 内容搜索 commit，提供 notes 的导入/导出功能（JSON/CSV 格式）。

**Assistant**

我将首先探查代码库，以理解项目结构以及如何最好地集成 Git Notes 模块。

我看到已经存在一些与 Git Notes 相关的文件。让我来探究一下它们，以了解当前的实现状态。

我来检查主要的集成点，以了解还需要进行哪些连接工作。

现在我来检查 CommitDetailPanel，并查看历史面板中的搜索集成：

现在我对代码库有了全面的了解。Git Notes 模块在数据/服务/对话框层有部分实现，但**未连接到主 UI**。让我来规划和执行集成工作。

现在让我连接 Git Notes 的菜单监听器。我需要添加 `GitNotesDialog` 和 `GitNotesSearchDialog` 的导入，并连接这三个监听器：

现在，在 `wireActions()` 中添加 Git Notes 监听器的连接。我需要将它们添加到现有监听器块之后：

现在添加 `showAddGitNoteDialog()` 方法。我会在 `showCredentialsDialog()` 方法之后添加它：

现在我需要在 `HistoryPanel` 上暴露 `getSelectedCommitSha()`、`getLastTreeName()` 和 `isLastAllHistory()` 方法，因为 `MainFrame` 引用了它们。让我先更新 `HistoryPanel`：

现在我来更新 `HistoryPanel.java`，加入以下改动：
1. 添加辅助方法 `getSelectedCommitSha()`、`getLastTreeName()`、`isLastAllHistory()`
2. 将“添加/编辑笔记”和“搜索笔记”添加到上下文菜单
3. 填充 `commitsWithNotes` 缓存
4. 在 `GraphCellRenderer` 中渲染笔记指示器

我来对 `HistoryPanel` 进行增量修改。首先，我将添加所需的导入和上下文菜单项：

现在，将“添加/编辑笔记”和“搜索笔记”项添加到提交上下文菜单中：

现在为新的笔记菜单项添加动作监听器。我将把它们添加到 `interactiveRebaseItem` 监听器之后：

现在为笔记相关的菜单项添加动作监听器，并在菜单中添加项目。让我在 `interactiveRebaseItem` 监听器之后添加：

现在添加辅助方法 `getSelectedCommitSha()`、`getLastTreeName()`、`isLastAllHistory()` 以及笔记缓存刷新。我将它们添加到 `selectedCommit()` 方法之后：

现在我需要在历史记录加载完成后调用 `refreshNotesCache()`。我将它添加到 `loadHistory` 方法的 `done()` 回调函数中，并更新 `GraphCellRenderer` 以显示笔记指示器。让我来更新 `loadHistory` 的 `done()` 方法：

现在更新 `GraphCellRenderer` 以显示笔记指示器 (📝)，用于包含笔记的提交：

实际上，带有 `BorderLayout.CENTER` 的笔记指示器会占用过多空间。让我来简化一下 - 直接在提交消息前添加笔记表情符号：

好的。现在我还需要在 `HistoryPanel` 构造函数中连接 `onAddEditNote` 回调。让我添加设置：

现在让我在 MainFrame 中配置 `onAddEditNote` 处理程序。让我更新 `MainFrame`，在创建 `historyPanel` 后设置此回调：

现在，我来为 `CommitDetailPanel` 添加一个“笔记”选项卡。这将显示附加到当前选中 commit 的笔记内容，并提供编辑和删除按钮：

现在我需要添加一个“笔记”选项卡。让我将其添加到 `CommitDetailPanel` 中，放在 `Diff` 选项卡之后：

现在，在 `Diff` 选项卡之后添加“Notes”选项卡。让我替换选项卡创建部分：

现在我需要添加字段声明和辅助方法。让我添加 `noteArea`、`noNoteLabel` 字段以及 `loadNote()`、`onAddEditNote()`、`onDeleteNote()` 方法：

现在更新 `showRevision` 方法以重置笔记状态：

现在添加 `loadNote()`、`onAddEditNote()` 和 `onDeleteNote()` 方法。让我将它们添加到 `saveDiff()` 方法之后：

现在让我来修复 `GitNotesDialog.isDeleteRequested()` 这个 bug。当前的实现存在一个逻辑问题：

修复 `isDeleteRequested()` bug - 它应该跟踪删除按钮的点击，而不是检查文本区域内容：

现在修复 `onDelete()`，以设置 `deleteRequested` 标志而不是直接执行删除，并修复 `isDeleteRequested()`:

现在我还要移除未使用的 `Context` 导入，因为它在 `GitNotesDialog` 中不再需要：

现在我来为 `GitNotesService` 添加一个批量方法，它将更高效地返回所有带有笔记的提交的 SHA 集合：

添加一个 `listCommitShasWithNotes()` 方法，该方法返回一个 `Set<String>`，用于快速缓存查找：

现在在 `hasNote` 方法之后添加 `listCommitShasWithNotes()` 方法：

现在更新 `HistoryPanel` 的 `refreshNotesCache()`，以使用更高效的新方法：

现在让我运行 Maven 构建来验证编译：

`GitNotesService.java` 中存在与 JGit API 不匹配的预存编译错误。我来检查 JGit 版本并修复 API：

让我检查一下项目中其他 JGit 的使用模式：

好的，我现在能看到正确的模式了。`RevWalk.parseCommit()` 返回 `RevCommit`，它是一个 `RevObject`。而 `ObjectReader` 则是通过 `repository.newObjectReader()` 获取的。现在我来修复 `GitNotesService.java` 文件：

我需要修复所有 JGit API 不兼容问题：

1. `setObjectId(ObjectId)` → `setObjectId(RevObject)` — 需要先通过 `RevWalk` 解析 `commit`
2. `NoteMap.read(RevWalk, RevCommit)` → `NoteMap.read(ObjectReader, RevCommit)` — 使用 `repository.newObjectReader()`
3. `ObjectLoader` 不是 `AutoCloseable` — 移除 `try-with-resources`

现在让我重建：

构建成功！现在我将进行一次快速诊断，以确保没有警告：

让我清理一下未使用的 `import`：

现在让我进行最终的构建验证：

构建成功。让我更新待办事项列表：

All tasks completed successfully. Here's a summary of what was implemented:

---

## Git Notes 管理模块 — 完成总结

### 修改的文件

**1. [GitNotesService.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-073/JY-073-6/src/main/java/com/az/gitember/service/GitNotesService.java)** — 修复 JGit API 兼容性问题 + 新增批量方法
- 修复 `setObjectId(ObjectId)` → `setObjectId(RevCommit)`：通过 `RevWalk.parseCommit()` 将 `ObjectId` 转为 `RevCommit`
- 修复 `NoteMap.read(RevWalk, RevCommit)` → `NoteMap.read(ObjectReader, RevCommit)`：使用 `repository.newObjectReader()`
- 修复 `ObjectLoader` 不能用于 try-with-resources
- 新增 `listCommitShasWithNotes()` 方法：高效返回所有有 notes 的 commit SHA 集合，用于 HistoryPanel 缓存

**2. [GitNotesDialog.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-073/JY-073-6/src/main/java/com/az/gitember/dialog/GitNotesDialog.java)** — 修复删除逻辑 bug
- 修复 `isDeleteRequested()`：原实现 `noteArea.getText().trim().isEmpty() == false` 在编辑模式下永远为 true（因为文本区域始终有旧内容），改为使用 `deleteRequested` 布尔标志
- 删除操作不再在对话框内直接执行，而是由调用方负责，保持职责单一

**3. [HistoryPanel.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-073/JY-073-6/src/main/java/com/az/gitember/ui/HistoryPanel.java)** — 集成 notes 指示器和上下文菜单
- 新增 "Add/Edit Note…" 和 "Search Notes…" 右键菜单项
- 加载历史后自动填充 `commitsWithNotes` 缓存
- 在 commit message 前显示 📝 图标标记有 note 的 commit
- 新增 `getSelectedCommitSha()`、`getLastTreeName()`、`isLastAllHistory()` 辅助方法
- 配置 `onAddEditNote` 回调，连接到 MainFrame

**4. [CommitDetailPanel.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-073/JY-073-6/src/main/java/com/az/gitember/ui/CommitDetailPanel.java)** — 新增 Notes 选项卡
- 新增 "Notes" 标签页：显示当前 commit 的 note 内容
- 提供 "Add/Edit Note" 和 "Delete Note" 按钮
- 支持懒加载：选中 Notes 标签时才加载 note 内容
- 新增 `onNoteChanged` 回调，note 变更后通知 HistoryPanel 刷新

**5. [MainFrame.java](file:///home/jiangyong/ws/bytedance/solo0601/JY-073/JY-073-6/src/main/java/com/az/gitember/ui/MainFrame.java)** — 连接所有 UI 入口
- 连接菜单栏 "Add/Edit Note…" → `showAddGitNoteDialog()`
- 连接菜单栏 "Search Notes…" → 打开 `GitNotesSearchDialog`
- 连接菜单栏 "Import/Export…" → 打开 `GitNotesImportExportDialog`
- 新增 `showAddGitNoteDialog()` 方法：获取选中 commit SHA → 读取现有 note → 弹出 GitNotesDialog → 保存/删除
- 设置 `historyPanel.setOnAddEditNote()` 回调

### 功能架构

```
┌─ 菜单栏 (Repository > Git Notes)
│   ├─ Add/Edit Note…      → MainFrame.showAddGitNoteDialog()
│   ├─ Search Notes…       → GitNotesSearchDialog
│   └─ Import/Export…      → GitNotesImportExportDialog
│
├─ 历史视图 (HistoryPanel)
│   ├─ 右键菜单 → Add/Edit Note… / Search Notes…
│   ├─ 📝 图标标记有 note 的 commit
│   └─ commitsWithNotes 缓存 (历史加载时刷新)
│
├─ 提交详情 (CommitDetailPanel)
│   └─ Notes 标签页
│       ├─ 查看 note 内容
│       ├─ Add/Edit Note 按钮
│       └─ Delete Note 按钮
│
└─ GitNotesService (底层服务)
    ├─ CRUD: addNote / editNote / removeNote / getNote
    ├─ 搜索: searchNotes / listCommitShasWithNotes
    └─ 导入导出: JSON / CSV
```

---

