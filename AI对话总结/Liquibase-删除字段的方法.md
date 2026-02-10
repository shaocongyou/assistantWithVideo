# Liquibase 删除字段的方法

## 核心原则

和添加字段一样，删除字段也必须使用**增量 changeset**，不能直接修改原有的 changelog 文件。

## 删除字段的步骤

### 1. 创建新的 changeset 文件

```xml
<?xml version="1.0" encoding="utf-8"?>
<databaseChangeLog
    xmlns="http://www.liquibase.org/xml/ns/dbchangelog"
    xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
    xsi:schemaLocation="http://www.liquibase.org/xml/ns/dbchangelog http://www.liquibase.org/xml/ns/dbchangelog/dbchangelog-latest.xsd">

    <changeSet id="20260131010000-1" author="jhipster">
        <!-- preConditions 确保幂等性：字段存在才删除 -->
        <preConditions onFail="MARK_RAN">
            <columnExists tableName="video" columnName="user_qa"/>
        </preConditions>
        <dropColumn tableName="video" columnName="user_qa"/>
    </changeSet>

</databaseChangeLog>
```

### 2. 在 master.xml 中引用

```xml
<include file="config/liquibase/changelog/20260131010000_drop_user_qa_column_from_video.xml" relativeToChangelogFile="false"/>
```

### 3. 同步修改 Java 代码

- 删除 Entity 类中的字段定义、getter/setter、fluent 方法
- 删除 DTO 类中的字段定义、getter/setter
- 删除 toString() 方法中的字段引用

## 关键点

| 要点          | 说明                                             |
| ------------- | ------------------------------------------------ |
| preConditions | `onFail="MARK_RAN"` 表示字段不存在时跳过，不报错 |
| columnExists  | 检查字段是否存在，确保幂等性                     |
| dropColumn    | 删除字段的 Liquibase 标签                        |

## 为什么要用 preConditions？

- **幂等性**：多次执行不会报错
- **安全性**：字段已删除时自动跳过
- **团队协作**：其他人拉取代码后不会因为字段已删除而失败

## 实际案例

删除 `video` 表的 `user_qa` 字段：

- 原因：用户问答功能独立成 `video_qa` 表
- 文件：`20260131010000_drop_user_qa_column_from_video.xml`
