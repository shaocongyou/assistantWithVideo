# Liquibase - 正确添加字段的方法

## 问题背景

当使用 JHipster 重新生成实体并添加新字段时，遇到 Liquibase checksum 验证失败：

```
liquibase.exception.ValidationFailedException: Validation Failed:
     1 changesets check sum
          config/liquibase/changelog/20260124220951_added_entity_Video.xml::20260124220951-1-data::jhipster
          was: 9:637931decd8102e5fe559c1b59dab349
          but is now: 9:721892705a8b8bc11db8a74c2b6fbba8
```

**原因**：JHipster 重新生成实体时，直接修改了原有的 changeset 文件（添加了 subtitle 字段），导致 checksum 改变。

---

## ❌ 错误做法

```bash
# 直接重新生成整个实体
jhipster entity Video
# 选择覆盖所有文件
```

**问题**：

- 修改了已有的 changeset 文件
- 改变了 checksum
- 数据库中的历史记录与文件不匹配

---

## ✅ 正确做法（生产环境）

### 方法 1：手动创建增量 changeset（推荐）

**步骤**：

1. **修改 Java 实体类**（添加字段）

   ```java
   @Column(name = "subtitle")
   private String subtitle;

   ```

2. **创建新的 changeset 文件**

   ```xml
   <!-- 20260125000000_added_column_subtitle_to_video.xml -->
   <changeSet id="20260125000000-1" author="jhipster">
       <preConditions onFail="MARK_RAN">
           <not>
               <columnExists tableName="video" columnName="subtitle"/>
           </not>
       </preConditions>
       <addColumn tableName="video">
           <column name="subtitle" type="varchar(255)">
               <constraints nullable="true" />
           </column>
       </addColumn>
   </changeSet>
   ```

3. **在 master.xml 中引用新文件**

   ```xml
   <include file="config/liquibase/changelog/20260125000000_added_column_subtitle_to_video.xml"
            relativeToChangelogFile="false"/>
   ```

4. **重启服务**
   - Liquibase 会检测到新的 changeset
   - 如果字段已存在，会标记为 MARK_RAN（跳过执行）
   - 如果字段不存在，会执行添加操作

**优点**：

- ✅ 不修改已有的 changeset
- ✅ 保持 checksum 不变
- ✅ 有完整的变更历史
- ✅ 适用于生产环境

---

### 方法 2：使用 JHipster 的 database-changelog-diff

```bash
# 比较数据库和实体的差异，生成增量 changeset
jhipster database-changelog-diff
```

**前提条件**：

- 数据库结构和实体定义有差异
- 如果已经手动添加了字段，diff 检测不到差异

---

## ✅ 修复当前问题的完整方案（已验证）

当你已经重新生成了实体，导致 changeset 被修改，checksum 不匹配时：

### 步骤 1：恢复原始 changeset

**1.1 从原始 changeset 中移除新字段**

编辑 `20260124220951_added_entity_Video.xml`，移除 `subtitle` 字段定义：

```xml
<!-- 移除这部分 -->
<column name="subtitle" type="varchar(255)">
    <constraints nullable="true" />
</column>
```

**1.2 从 CSV 文件中移除新字段**

编辑 `video.csv`，移除 `subtitle` 列：

```csv
<!-- 从 -->
id;title;description;file_path;file_name;file_size;duration;status;subtitle

<!-- 改为 -->
id;title;description;file_path;file_name;file_size;duration;status
```

**1.3 添加 preConditions 到原始 changeset**

为了防止重新创建已存在的表，添加前置条件：

```xml
<changeSet id="20260124220951-1" author="jhipster">
    <preConditions onFail="MARK_RAN">
        <not>
            <tableExists tableName="video"/>
        </not>
    </preConditions>
    <createTable tableName="video">
        <!-- ... -->
    </createTable>
</changeSet>
```

### 步骤 2：创建增量 changeset

创建新文件 `20260125000000_added_column_subtitle_to_video.xml`：

```xml
<?xml version="1.0" encoding="utf-8"?>
<databaseChangeLog
    xmlns="http://www.liquibase.org/xml/ns/dbchangelog"
    xmlns:ext="http://www.liquibase.org/xml/ns/dbchangelog-ext"
    xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
    xsi:schemaLocation="http://www.liquibase.org/xml/ns/dbchangelog http://www.liquibase.org/xml/ns/dbchangelog/dbchangelog-latest.xsd
                        http://www.liquibase.org/xml/ns/dbchangelog-ext http://www.liquibase.org/xml/ns/dbchangelog/dbchangelog-ext.xsd">

    <changeSet id="20260125000000-1" author="jhipster">
        <preConditions onFail="MARK_RAN">
            <not>
                <columnExists tableName="video" columnName="subtitle"/>
            </not>
        </preConditions>
        <addColumn tableName="video">
            <column name="subtitle" type="varchar(255)">
                <constraints nullable="true" />
            </column>
        </addColumn>
    </changeSet>

</databaseChangeLog>
```

### 步骤 3：更新 master.xml

在增量 changelog 区域添加引用：

```xml
<include file="config/liquibase/changelog/20260124220951_added_entity_Video.xml" relativeToChangelogFile="false"/>
<!-- jhipster-needle-liquibase-add-changelog - JHipster will add liquibase changelogs here -->
<!-- jhipster-needle-liquibase-add-constraints-changelog - JHipster will add liquibase constraints changelogs here -->
<include file="config/liquibase/changelog/20260125000000_added_column_subtitle_to_video.xml" relativeToChangelogFile="false"/>
<!-- jhipster-needle-liquibase-add-incremental-changelog - JHipster will add incremental liquibase changelogs here -->
```

### 步骤 4：清除 Liquibase checksum

**方法 A：使用 Liquibase 命令（推荐）**

```cmd
.\mvnw.cmd liquibase:clearCheckSums
```

这个命令会：

- 清除所有 changeset 的 checksum
- 下次启动时 Liquibase 会重新计算
- 不会删除任何数据或历史记录

**方法 B：手动更新数据库（备选）**

```sql
UPDATE databasechangelog
SET MD5SUM = NULL
WHERE ID = '20260124220951-1' AND AUTHOR = 'jhipster';

UPDATE databasechangelog
SET MD5SUM = NULL
WHERE ID = '20260124220951-1-data' AND AUTHOR = 'jhipster';
```

### 步骤 5：重启服务

```cmd
.\run-dev.cmd
```

**预期结果**：

1. ✅ Liquibase 重新计算原始 changeset 的 checksum
2. ✅ 检测到 `video` 表已存在，标记原始 changeset 为 MARK_RAN
3. ✅ 检测到 `subtitle` 字段已存在，标记增量 changeset 为 MARK_RAN
4. ✅ 不再报 checksum 错误
5. ✅ 服务正常启动

---

## 关键技术点

### 1. preConditions（前置条件）

```xml
<preConditions onFail="MARK_RAN">
    <not>
        <columnExists tableName="video" columnName="subtitle"/>
    </not>
</preConditions>
```

**作用**：

- 在执行 changeset 前检查条件
- `onFail="MARK_RAN"`：如果条件不满足（字段已存在），标记为已执行但跳过
- 避免重复执行导致错误
- **生产环境必备**：确保 changeset 可以安全地重复运行

### 2. Checksum（校验和）

- Liquibase 为每个 changeset 计算 MD5 checksum
- 用于检测 changeset 是否被修改
- 如果 checksum 改变，Liquibase 会报错（防止意外修改）
- 清除 checksum 后，Liquibase 会重新计算并接受新值

### 3. MARK_RAN 状态

- 表示 changeset 已被标记为"已执行但跳过"
- 用于处理已经手动执行或已存在的变更
- 不会实际执行 SQL，但会记录到历史表中

---

## 学习阶段 vs 生产阶段

| 场景           | 学习阶段                        | 生产阶段                       |
| -------------- | ------------------------------- | ------------------------------ |
| **数据重要性** | 测试数据，可以丢弃              | 真实数据，不能丢失             |
| **推荐方案**   | 清除 checksum + preConditions   | 增量 changeset + preConditions |
| **操作方式**   | `liquibase:clearCheckSums`      | 创建新的 changeset 文件        |
| **风险**       | 低风险（有 preConditions 保护） | 需要严格测试                   |
| **DBA 参与**   | 不需要                          | 需要 DBA 审核和执行            |
| **可逆性**     | 完全可逆                        | 完全可逆                       |

---

## 最佳实践总结

### 开发阶段

1. **提交 Git 再生成实体**

   ```bash
   git add .
   git commit -m "Before regenerating entity"
   jhipster entity Video
   ```

2. **选择合适的覆盖选项**

   - 如果只是添加字段，选择"不覆盖"或"部分覆盖"
   - 避免覆盖 changeset 文件

3. **使用增量变更**

   - 手动创建新的 changeset 文件
   - 或使用 `database-changelog-diff`

4. **始终添加 preConditions**
   - 为所有 changeset 添加前置条件
   - 确保可以安全地重复运行

### 生产阶段

1. **永远不要修改已有的 changeset**
2. **永远使用增量变更**
3. **始终添加 preConditions**
4. **在测试环境先验证**
5. **让 DBA 审核和执行**

### 通用原则

1. **使用 preConditions 保护所有 changeset**

   - 防止重复创建表/字段
   - 使 changeset 具有幂等性
   - 降低出错风险

2. **使用 Liquibase 官方命令**

   - `liquibase:clearCheckSums` 清除 checksum
   - 不要手动修改数据库历史表（除非必要）

3. **保持变更历史完整**
   - 每次修改都创建新的 changeset
   - 不要删除或修改已有的 changeset

---

## 常见问题

### Q1: 为什么不直接清空 Liquibase 历史表？

**A**: 虽然 `TRUNCATE databasechangelog` 可以快速解决问题，但：

- ❌ 丢失所有变更历史
- ❌ 不符合生产环境规范
- ❌ 无法追溯数据库变更
- ✅ 使用 `clearCheckSums` + `preConditions` 更安全

### Q2: preConditions 会影响性能吗？

**A**:

- 影响很小，只在启动时检查一次
- 相比出错的风险，性能损失可以忽略
- 生产环境必备的安全措施

### Q3: 如果忘记添加 preConditions 怎么办？

**A**:

- 如果 changeset 已执行，后续添加 preConditions 不会影响
- 如果 changeset 未执行，添加后可以安全执行
- 建议：从一开始就养成添加 preConditions 的习惯

### Q4: 可以修改已执行的 changeset 吗？

**A**:

- ❌ 生产环境：绝对不可以
- ⚠️ 开发环境：可以，但需要清除 checksum
- ✅ 最佳实践：创建新的 changeset 来修正错误

---

## 参考资料

- [Liquibase 官方文档](https://docs.liquibase.com/)
- [JHipster Liquibase 文档](https://www.jhipster.tech/using-liquibase/)
- [Liquibase Best Practices](https://docs.liquibase.com/concepts/bestpractices.html)
- [Liquibase Preconditions](https://docs.liquibase.com/concepts/changelogs/preconditions.html)

---

## 总结

**核心原则**：

1. ✅ 使用增量 changeset 添加字段
2. ✅ 始终添加 preConditions 保护
3. ✅ 使用 `liquibase:clearCheckSums` 清除 checksum
4. ✅ 不修改已有的 changeset
5. ✅ 保持变更历史完整

**这个方案的优点**：

- ✅ 符合生产环境规范
- ✅ 保留完整的变更历史
- ✅ 不会丢失数据
- ✅ 具有幂等性（可重复执行）
- ✅ 完全可逆

**从学习阶段就养成好习惯，将来进入生产环境就不会出错！**
