# Liquibase - 修改字段类型

## 问题背景

在实现视频字幕提取功能时，遇到字幕保存失败的问题：

```
Data too long for column 'subtitle' at row 1
```

**原因分析**：

- 字幕文本长度：3836 字符
- 数据库字段类型：`VARCHAR(255)`（最多 255 字符）
- 结果：字段长度不够，无法保存完整字幕

---

## 解决方案

### 方案选择

| 字段类型      | 最大长度    | 适用场景   | 选择      |
| ------------- | ----------- | ---------- | --------- |
| VARCHAR(255)  | 255 字符    | 标题、名称 | ❌ 太小   |
| VARCHAR(1000) | 1000 字符   | 短文本     | ❌ 仍不够 |
| TEXT          | 65,535 字符 | 字幕、文章 | ✅ 合适   |
| MEDIUMTEXT    | 16M 字符    | 超长文本   | ⚠️ 过大   |
| LONGTEXT      | 4G 字符     | 极长文本   | ⚠️ 过大   |

**选择 TEXT 类型**：

- ✅ 可以存储 65,535 字符（约 65KB）
- ✅ 足够存储大部分视频字幕
- ✅ 不会浪费存储空间
- ✅ 性能合理

---

## 完整实现步骤

### 步骤 1：创建 Liquibase changeset

创建文件：`20260126000000_modify_column_subtitle_type.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<databaseChangeLog
    xmlns="http://www.liquibase.org/xml/ns/dbchangelog"
    xmlns:ext="http://www.liquibase.org/xml/ns/dbchangelog-ext"
    xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
    xsi:schemaLocation="http://www.liquibase.org/xml/ns/dbchangelog http://www.liquibase.org/xml/ns/dbchangelog/dbchangelog-latest.xsd
                        http://www.liquibase.org/xml/ns/dbchangelog-ext http://www.liquibase.org/xml/ns/dbchangelog/dbchangelog-ext.xsd">

    <!--
        Modify subtitle column type from VARCHAR(255) to TEXT to support longer subtitles.
    -->
    <changeSet id="20260126000000-1" author="jhipster">
        <modifyDataType tableName="video" columnName="subtitle" newDataType="TEXT"/>
    </changeSet>

</databaseChangeLog>
```

**关键点**：

- 使用 `<modifyDataType>` 标签修改字段类型
- `tableName`：要修改的表名
- `columnName`：要修改的字段名
- `newDataType`：新的数据类型

---

### 步骤 2：修改 Java 实体类

编辑 `Video.java`，为 `subtitle` 字段添加 `@Lob` 注解：

```java
@Lob
@Column(name = "subtitle", columnDefinition = "TEXT")
@org.springframework.data.elasticsearch.annotations.Field(type = org.springframework.data.elasticsearch.annotations.FieldType.Text)
private String subtitle;

```

**关键注解**：

- `@Lob`：Large Object，告诉 JPA 这是一个大对象字段
- `columnDefinition = "TEXT"`：明确指定数据库字段类型
- 保留 Elasticsearch 注解（如果使用搜索功能）

---

### 步骤 3：在 master.xml 中引用

编辑 `src/main/resources/config/liquibase/master.xml`：

```xml
<include file="config/liquibase/changelog/20260124220951_added_entity_Video.xml" relativeToChangelogFile="false"/>
<include file="config/liquibase/changelog/20260125000000_added_column_subtitle_to_video.xml" relativeToChangelogFile="false"/>
<include file="config/liquibase/changelog/20260126000000_modify_column_subtitle_type.xml" relativeToChangelogFile="false"/>
```

**注意**：

- 在增量变更区域添加
- 保持时间顺序（先添加字段，再修改类型）

---

### 步骤 4：重启服务

```cmd
.\run-dev.cmd
```

**Liquibase 执行过程**：

1. 检测到新的 changeset
2. 执行 `ALTER TABLE video MODIFY COLUMN subtitle TEXT`
3. 更新 `databasechangelog` 表
4. 服务正常启动

**验证结果**：

```sql
DESCRIBE video;
-- subtitle 字段类型已改为 text
```

---

## 关键技术点

### 1. modifyDataType 标签

```xml
<modifyDataType tableName="video" columnName="subtitle" newDataType="TEXT"/>
```

**作用**：

- 修改现有字段的数据类型
- 保留字段中的数据（不会丢失）
- 生成 `ALTER TABLE ... MODIFY COLUMN ...` SQL

---

### 2. @Lob 注解

```java
@Lob
@Column(name = "subtitle", columnDefinition = "TEXT")
private String subtitle;

```

**作用**：

- 告诉 JPA 这是一个大对象字段
- 映射到数据库的 TEXT/CLOB 类型
- 支持存储大量文本数据

---

### 3. 字段类型选择

#### MySQL 文本类型对比

| 类型         | 最大长度    | 适用场景   |
| ------------ | ----------- | ---------- |
| VARCHAR(255) | 255 字符    | 标题、名称 |
| TEXT         | 65,535 字符 | 文章、字幕 |
| MEDIUMTEXT   | 16M 字符    | 长文章     |
| LONGTEXT     | 4G 字符     | 超长文本   |

---

## 常见问题

### Q1: 修改字段类型会丢失数据吗？

**A**: 不会，`modifyDataType` 会保留现有数据。

- ✅ VARCHAR → TEXT：数据完整保留
- ⚠️ 建议：修改前先备份数据

---

### Q2: 为什么不直接用 VARCHAR(65535)？

**A**: MySQL 的 VARCHAR 有限制：

- VARCHAR 最大长度受行大小限制（65,535 字节）
- TEXT 类型不占用行内空间，存储在外部
- TEXT 更适合存储大文本

---

### Q3: 修改字段类型需要添加 preConditions 吗？

**A**: 可以添加，但不是必须的。

**不添加 preConditions**（当前方案）：

```xml
<changeSet id="20260126000000-1" author="jhipster">
    <modifyDataType tableName="video" columnName="subtitle" newDataType="TEXT"/>
</changeSet>
```

- ✅ 简单直接
- ✅ 学习阶段够用

**添加 preConditions**（生产环境推荐）：

```xml
<changeSet id="20260126000000-1" author="jhipster">
    <preConditions onFail="MARK_RAN">
        <columnExists tableName="video" columnName="subtitle"/>
    </preConditions>
    <modifyDataType tableName="video" columnName="subtitle" newDataType="TEXT"/>
</changeSet>
```

- ✅ 更安全
- ✅ 可重复执行

---

## 完整的修改流程

### 场景：字段长度不够

```
问题：Data too long for column 'subtitle' at row 1
原因：VARCHAR(255) 不够存储 3836 字符的字幕
解决：修改为 TEXT 类型
```

### 实施步骤

```bash
# 1. 创建 changeset 文件
# 文件：20260126000000_modify_column_subtitle_type.xml

# 2. 修改 Java 实体类
@Lob
@Column(name = "subtitle", columnDefinition = "TEXT")
private String subtitle;

# 3. 在 master.xml 中引用
<include file="config/liquibase/changelog/20260126000000_modify_column_subtitle_type.xml"
         relativeToChangelogFile="false"/>

# 4. 重启服务
.\run-dev.cmd

# 5. 验证结果
DESCRIBE video;
```

### 验证成功

```
✅ 字段类型已改为 TEXT
✅ 服务正常启动
✅ 字幕保存成功（3836 字符）
✅ 数据完整保留
```

---

## 与添加字段的区别

| 操作                       | 添加字段      | 修改字段类型       |
| -------------------------- | ------------- | ------------------ |
| **Liquibase 标签**         | `<addColumn>` | `<modifyDataType>` |
| **是否需要 preConditions** | 强烈推荐      | 可选（推荐）       |
| **是否丢失数据**           | 不会          | 不会               |
| **是否可回滚**             | 可以          | 可以               |

---

## 最佳实践

### 1. 字段类型设计

```
设计阶段就要考虑字段长度：
- 标题 → VARCHAR(255)
- 描述 → VARCHAR(1000) 或 TEXT
- 内容 → TEXT
```

### 2. 修改字段类型

```
✅ DO（推荐做法）：
1. 创建新的 changeset
2. 使用 modifyDataType 标签
3. 同步修改 Java 实体类（添加 @Lob）
4. 在测试环境先验证

❌ DON'T（避免做法）：
1. 直接修改数据库不记录
2. 修改已有的 changeset
3. 不同步 Java 实体类
```

---

## 学习阶段 vs 生产阶段

| 场景         | 学习阶段     | 生产阶段               |
| ------------ | ------------ | ---------------------- |
| **测试**     | 本地测试即可 | 需要在测试环境充分测试 |
| **备份**     | 可选         | 必须备份               |
| **执行时间** | 随时         | 低峰期                 |
| **DBA 参与** | 不需要       | 需要 DBA 审核          |

---

## 总结

### 核心要点

1. ✅ 使用 `<modifyDataType>` 修改字段类型
2. ✅ 同步修改 Java 实体类（添加 `@Lob`）
3. ✅ 在 master.xml 中引用新 changeset
4. ✅ 重启服务自动执行
5. ✅ 数据不会丢失

### 字段类型选择

```
标题、名称 → VARCHAR(255)
字幕、文章 → TEXT
超长文本 → MEDIUMTEXT/LONGTEXT
```

### 关键技术

```
Liquibase: <modifyDataType>
JPA: @Lob + columnDefinition = "TEXT"
MySQL: ALTER TABLE ... MODIFY COLUMN ...
```

**从学习阶段就养成好习惯，选择合适的字段类型，避免后期修改！**
