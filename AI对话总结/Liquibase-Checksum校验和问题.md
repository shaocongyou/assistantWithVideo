# Liquibase - Checksum 校验和问题

## 什么是 Checksum？

Liquibase 为每个 changeset 计算一个 **MD5 校验和**，存储在数据库的 `DATABASECHANGELOG` 表中。

每次启动应用时，Liquibase 会：

1. 重新计算 changeset 文件的 checksum
2. 与数据库中存储的 checksum 比较
3. 如果不匹配 → 报错！

---

## 什么时候会出现 Checksum 错误？

| 场景                             | 说明                                      |
| -------------------------------- | ----------------------------------------- |
| **手动修改了已执行的 changeset** | 修改了已经在数据库执行过的 changeset 文件 |
| **JHipster 重新生成了实体**      | `jhipster entity` 可能重写 changeset 文件 |
| **格式变化**                     | 文件的空格、换行、编码等发生变化          |
| **Git 合并冲突**                 | 合并代码时 changeset 文件被修改           |

---

## 解决方案：清除 Checksum

```cmd
.\mvnw.cmd liquibase:clearCheckSums
```

---

## clearCheckSums 做了什么？

**只清除校验和，不清空执行记录！**

### 清除前：

```
DATABASECHANGELOG 表
┌─────────────────────────────────┬──────────────────────┬─────────────┐
│ ID                              │ FILENAME             │ MD5SUM      │
├─────────────────────────────────┼──────────────────────┼─────────────┤
│ 20260124220951-1                │ ...Video.xml         │ 8:abc123... │  ← 有 checksum
│ 20260131102954-1                │ ...VideoQA.xml       │ 8:def456... │  ← 有 checksum
└─────────────────────────────────┴──────────────────────┴─────────────┘
```

### 清除后：

```
┌─────────────────────────────────┬──────────────────────┬─────────────┐
│ ID                              │ FILENAME             │ MD5SUM      │
├─────────────────────────────────┼──────────────────────┼─────────────┤
│ 20260124220951-1                │ ...Video.xml         │ NULL        │  ← checksum 清空
│ 20260131102954-1                │ ...VideoQA.xml       │ NULL        │  ← checksum 清空
└─────────────────────────────────┴──────────────────────┴─────────────┘
```

### 关键点：

- ✅ **执行记录保留**（哪些 changeset 已执行）
- ✅ **数据库表结构和数据不变**
- ❌ **只是把 MD5SUM 列设为 NULL**

### 下次启动时：

Liquibase 会重新计算每个 changeset 的 checksum 并填回去，**但不会重新执行已执行过的 changeset**。

---

## ⚠️ 危险命令（不要轻易使用）

```cmd
# 这个才是清空所有记录（相当于 git reset --hard）
.\mvnw.cmd liquibase:dropAll   # ⚠️ 删除所有表！
```

---

## 最佳实践

1. **不要修改已执行的 changeset** - 需要改表结构时，创建新的 changeset
2. **JHipster 生成实体后检查** - 看看是否有文件被意外修改
3. **开发环境可以清除 checksum** - 生产环境要谨慎
4. **使用 preConditions** - 让 changeset 具有幂等性

---

## 类比理解

| Liquibase          | Git                                   |
| ------------------ | ------------------------------------- |
| `clearCheckSums`   | 类似 `git stash`（临时保存，不丢失）  |
| `dropAll`          | 类似 `git reset --hard`（全部删除！） |
| changeset 执行记录 | 类似 commit 历史                      |
| checksum           | 类似文件的 hash 值                    |

---

## 总结

- **Checksum 错误** → 运行 `clearCheckSums` 解决
- **clearCheckSums** → 只清除校验和，数据安全
- **dropAll** → 删除所有表，非常危险！
