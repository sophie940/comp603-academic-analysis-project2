# Day 2 接口与联调约定（Qihe & Xinyan）

为避免今天并行开发 `service` 层与 Swing 初版界面时出现命名不一致或合并冲突，双方按以下约定执行。

---

## 1. Observer 接口（跨 Tab 数据联动）

- **包路径**：`edu.academic.analysis.service`
- **负责人**：Qihe 创建接口与通知触发，Xinyan 在 Tab 3 / Tab 4 预留刷新入口并在联调/Day 3 接入。

```java
package edu.academic.analysis.service;

@FunctionalInterface
public interface AcademicDataListener {
    void onAcademicDataChanged();
}
```

### 协作与验收节奏
- `RecordProgrammeService` 提供监听注册与移除方法：
  - `void addListener(AcademicDataListener listener)`
  - `void removeListener(AcademicDataListener listener)`（可选）
- 每当课程成绩增删改、CSV 导入、培养方案 XLSX 导入或专业课相关性（`is_relevant`）切换完成后，`RecordProgrammeService` 触发所有已注册监听器的 `onAcademicDataChanged()`。
- **Day 2 与 Day 3 边界**：今天（Day 2）Xinyan 先在 `WhatIfPanel` 和 `RetakePlannerPanel` 做好 `refreshData()`；若 `AcademicDataListener` 已就绪可先试接，**完整的跨页自动刷新联动按 Day 3 验收**（对齐五天原计划节奏）。

---

## 2. `SYSTEM_SETTINGS` 表 Key 命名约定

`SYSTEM_SETTINGS` 表由双方共用（例如 Tab 1 挂科筛选与 Tab 4 重修规划规则需读取同一及格线）。统一采用以下 4 个 key 及 Project 1 默认值：

| Key 名 | 说明 | 默认值 | 可选值 / 约束 |
| :--- | :--- | :--- | :--- |
| `pass_grade` | 课程及格线 | `60.0` | `0.0` – `100.0` |
| `expected_retake_grade` | 重修预期成绩 | `85.0` | `0.0` – `100.0` |
| `max_retake_courses` | 最大重修门数 | `3` | 正整数（`>= 1`） |
| `gpa_scope` | 诊断/规划 GPA 范围 | `OVERALL` | `OVERALL` / `MAJOR` |

---

## 3. `MainFrame` 构造方式与 GUI 启动入口

- **包路径**：`edu.academic.analysis.ui`
- **窗口结构**：整个应用只保留 **1 个主窗口 `MainFrame`**，内部使用 `JTabbedPane` 承接 4 个独立 `JPanel`：
  1. Tab 1：`RecordsPanel`（Qihe）
  2. Tab 2：`ProgrammePanel`（Qihe）
  3. Tab 3：`WhatIfPanel`（Xinyan）
  4. Tab 4：`RetakePlannerPanel`（Xinyan）

### 统一构造方式（定死一种，避免联调改签名）
- **`MainFrame` 接收 4 个 `JPanel`**（`JPanel recordsPanel, JPanel programmePanel, JPanel whatIfPanel, JPanel retakePlannerPanel`），由启动入口统一初始化 `DBManager`、组装两个 Service 和 4 个 Panel 后传给 `MainFrame`。
- Qihe 先建 `MainFrame`、`RecordsPanel`、`ProgrammePanel` 时，可先为 Tab 3 / Tab 4 传入占位 `JPanel`；待 Qihe 推送后，Xinyan `git pull` 直接替换为 `WhatIfPanel` 与 `RetakePlannerPanel`。

### GUI 启动入口约定
- 当前 `pom.xml` 中 `mvn exec:java` 默认指向 `edu.academic.analysis.Main`。
- 联调时统一约定由 `edu.academic.analysis.Main` 直接启动 GUI：先执行 `DBManager.getInstance().initialize()`，再通过 `SwingUtilities.invokeLater(...)` 创建并显示 `MainFrame`（如需保留 CUI 可通过命令行参数如 `--cui` 切换；若改用独立 Swing 启动类，需同步更新 `pom.xml` 或在文档中明确启动命令）。

---

## 4. 分支、验收与 Day 2 留痕提醒

- **统一开发分支**：继续在 `project2-dev` 分支协作，每次开工前先 `git pull`。
- **测试基线**：以 Day 1 的 43 个 JUnit 4 测试为历史基线，后续以 `mvn clean test` 的实际通过总数为准（确保 0 Failures / 0 Errors）。
- **Before 截图必留**：今天完成 **AI 初版 Swing UI** 后、明天（Day 3）优化重构前，每人至少截取 **1 张 Before 截图**，并记下对应的 commit hash（用于报告 Section 1.1 / 1.2）。
