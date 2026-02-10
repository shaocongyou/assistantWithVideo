# JHipster 实体 JSON 配置与代码同步问题

## 问题现象

执行 `jhipster entity XXX` 后，编译报错，提示某个字段不存在（如 `.subtitle()` 方法找不到）。

## 问题原因

JHipster 在 `.jhipster/` 目录下为每个实体维护一个 JSON 配置文件（如 `Video.json`）。

当你**手动修改实体类**（删除/添加字段）但**没有同步修改 JSON 配置**时：

1. 执行 `jhipster entity` 命令
2. JHipster 读取旧的 JSON 配置
3. 根据旧配置重新生成测试文件、DTO、Mapper 等
4. 生成的代码包含已删除的字段
5. 编译报错

## 解决方案

### 方案一：同步修改 JSON 配置（推荐）

当你手动修改实体字段时，同步修改 `.jhipster/实体名.json`：

```
位置：.jhipster/Video.json

删除字段示例：
从 fields 数组中删除对应的字段定义
```

### 方案二：重新生成 JSON 配置

如果改动较多，可以删除旧的 JSON 文件，重新执行 `jhipster entity` 让它重新生成。

## 检查清单

修改实体字段后，检查以下文件是否同步：

| 文件类型  | 位置                                    | 说明               |
| --------- | --------------------------------------- | ------------------ |
| JSON 配置 | `.jhipster/实体名.json`                 | **必须同步**       |
| 实体类    | `domain/实体名.java`                    | 主代码             |
| DTO       | `service/dto/实体名DTO.java`            | 如果用了 DTO       |
| Mapper    | `service/mapper/实体名Mapper.java`      | 如果用了 MapStruct |
| Liquibase | `resources/config/liquibase/changelog/` | 数据库变更         |
| 测试文件  | `test/.../实体名*.java`                 | 测试代码           |

## 实际案例

### 场景

- 从 `Video` 实体删除了 `subtitle` 字段
- 创建了独立的 `Subtitle` 实体
- 执行 `jhipster entity FileNode` 生成新实体

### 报错

```
cannot find symbol: method subtitle(String)
```

### 原因

`.jhipster/Video.json` 中还保留着 `subtitle` 字段定义：

```json
{
  "fieldName": "subtitle",
  "fieldType": "String"
}
```

### 解决

从 `.jhipster/Video.json` 的 `fields` 数组中删除 `subtitle` 字段定义。

## 最佳实践

1. **修改实体时，先改 JSON 配置**

   - 这样 JHipster 生成的代码就是正确的

2. **使用 git stash 方法生成新实体**

   ```bash
   git stash
   jhipster entity 新实体名
   git stash pop
   ```

   - 保留自定义代码，只接受新实体的文件

3. **定期检查 JSON 配置与实体类是否一致**
   - 特别是在手动修改实体后

## 相关文件位置

```
项目根目录/
├── .jhipster/
│   ├── Video.json          # Video 实体配置
│   ├── Subtitle.json       # Subtitle 实体配置
│   └── FileNode.json       # FileNode 实体配置
└── src/main/java/.../domain/
    ├── Video.java          # Video 实体类
    ├── Subtitle.java       # Subtitle 实体类
    └── FileNode.java       # FileNode 实体类
```
