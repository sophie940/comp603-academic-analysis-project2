# 智能学业成绩分析与重修规划系统

这是一个基于 Java 17 和 Maven 的命令行应用，用于计算 Overall GPA、计算
Major/Relevant GPA、进行 What-if 重修分析并生成重修计划。

## 环境要求

- JDK 17
- Maven 3.9 或更高版本

检查环境：

```bash
java -version
mvn -version
```

两个命令都应显示 Java 17。如果 Maven 使用了其他 JDK，请先正确设置
`JAVA_HOME`。

## 构建、测试和运行

```bash
mvn clean test
mvn exec:java
```

入口类为 `edu.academic.analysis.Main`。

## 启动输入流程

程序启动后先要求准备当前会话的数据。

### 第一步：Academic Records（必需）

用户可以手动输入成绩，或从 UTF-8 CSV 导入。CSV 提示为：

```text
CSV 路径 [默认：samples/academic-records.csv]：
```

直接按回车会使用 `samples/academic-records.csv`。如果输入了非空路径，程序只会
尝试该路径；路径无效时会显示错误并允许重新输入，不会自动改用 sample。

成绩记录是所有 GPA、What-if 和 Retake Planning 功能的必需数据。主菜单中再次
导入 CSV 会替换当前成绩记录。

CSV 表头：

```text
courseCode,courseName,credits,grade
```

### 第二步：Study Programme（可选）

成绩准备完成后，可以导入培养方案，也可以跳过并继续使用 Overall 功能。XLSX
提示为：

```text
XLSX 路径 [默认：samples/study-programme.xlsx]：
```

直接按回车会使用 `samples/study-programme.xlsx`。主菜单中再次导入 XLSX 会替换
当前培养方案。

当前版本只支持规定格式的 XLSX。第一张工作表的表头为：

```text
courseCode | courseName | credits | category | relevant
```

`relevant` 支持 `true/false`、`yes/no` 或 `1/0`，并且每一行独立决定该课程是否
计入 Major/Relevant GPA。

Study Programme 对 Overall GPA、Overall What-if Analysis 和 Overall Retake
Planning 是可选的。Major/Relevant 功能必须先导入培养方案，否则程序会显示明确
提示。

PDF/OCR 当前没有实现。`ProgrammePdfImporter` 只作为未来扩展点保留；系统不会
声称可以解析任意 PDF 或扫描型中文 PDF。

## 当前会话

每个功能执行完成后都会返回主菜单。返回主菜单不会清除已经导入的成绩、培养方案
或配置。退出程序并重新启动后，内存中的会话数据会自然清空。

## GPA 和重修配置

系统使用百分制 5.0 GPA 规则：

```text
grade < 60  -> grade point 0.0
grade >= 60 -> grade point = grade * 0.1 - 5.0
```

默认配置：

- Pass grade：`60`
- Expected retake grade：`85`
- Maximum retake courses：`3`

Expected retake grade 是假设重修后取得的课程成绩，不是 Target GPA。配置可以通过
主菜单第 13 项修改。

重修方案继续遵守以下规则：不及格课程必须包含在方案中；课程数量不能超过限制；
原成绩不低于预期重修成绩的课程不能作为可选课程；达标方案按照课程数、Projected
GPA 和课程代码排序；无法达标时显示最接近的有效方案。

## Sample 文件

```text
samples/academic-records.csv
samples/study-programme.xlsx
```

默认路径按项目根目录解析，因此应在包含 `pom.xml` 的项目目录运行 Maven 命令。

## 保存和导出

主菜单第 11 项保存所有原始成绩尝试。What-if 模拟不会覆盖原始成绩。

保存成绩必须输入包含文件名和 `.csv` 扩展名的完整绝对路径，例如：

```text
E:\Downloads\saved-records.csv
```

主菜单第 12 项导出最近一次分析报告。导出时必须输入包含文件名和 `.txt` 扩展名的
完整绝对路径，例如：

```text
E:\Downloads\analysis-report.txt
```

只输入文件夹会被拒绝。在 macOS 或 Linux 上应使用对应的绝对路径，例如：

```text
/Users/student/Downloads/saved-records.csv
/Users/student/Downloads/analysis-report.txt
```

## 项目结构

```text
pom.xml
samples/
src/main/java/edu/academic/analysis/
src/main/resources/
src/test/java/edu/academic/analysis/
src/test/resources/
```
