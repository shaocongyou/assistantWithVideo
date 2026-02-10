# JHipster 删除字段并迁移到新实体的完整流程

## 场景说明

当你需要把一个实体的字段拆分到独立的新实体时（比如把 `Video.subtitle` 迁移到独立的 `Subtitle` 实体），这是一个**危险操作**，需要全面检查所有引用。

---

## 完整操作步骤

### 第一步：创建新实体

1. 创建 `.jhipster/Subtitle.json` 配置文件
2. 使用 `git stash` 方法生成实体（保留自定义代码）：
   ```bash
   git stash
   jhipster entity Subtitle
   git stash pop
   ```
3. 解决冲突，保留需要的代码

### 第二步：搜索所有旧字段引用

**在删除字段前，必须先搜索所有引用！**

```bash
# 方法1：grep 搜索
grep -r "getSubtitle\|setSubtitle\|\.subtitle" --include="*.java" src/

# 方法2：IDE 全局搜索
# 搜索: getSubtitle, setSubtitle, .subtitle
```

### 第三步：修改业务代码

需要检查和修改的文件类型：

| 文件类型       | 示例文件                  | 修改内容                   |
| -------------- | ------------------------- | -------------------------- |
| **实体类**     | `Video.java`              | 删除字段、getter/setter    |
| **DTO**        | `VideoDTO.java`           | 删除字段、getter/setter    |
| **Controller** | `VideoResource.java`      | 注入新 Service，改用新方法 |
| **Service**    | `VideoQAService.java`     | 注入新 Service，改用新方法 |
| **Repository** | `SubtitleRepository.java` | 添加按关联 ID 查询的方法   |
| **测试样本**   | `VideoTestSamples.java`   | 删除字段的链式调用         |
| **测试断言**   | `VideoAsserts.java`       | 删除字段的断言检查         |
| **集成测试**   | `VideoResourceIT.java`    | 删除字段相关的测试代码     |

### 第四步：添加新 Repository 方法

```java
// SubtitleRepository.java
public interface SubtitleRepository extends JpaRepository<Subtitle, Long> {
  List<Subtitle> findByVideoId(Long videoId);
  Optional<Subtitle> findFirstByVideoId(Long videoId);
}

```

### 第五步：添加新 Service 方法

```java
// SubtitleService.java
public String getSubtitleContentByVideoId(Long videoId) {
  return subtitleRepository.findFirstByVideoId(videoId).map(Subtitle::getContent).orElse(null);
}

```

### 第六步：创建 Liquibase changelog 删除旧字段

```xml
<!-- 20260131235900_drop_subtitle_column_from_video.xml -->
<changeSet id="20260131235900-1" author="jhipster">
    <preConditions onFail="MARK_RAN">
        <columnExists tableName="video" columnName="subtitle"/>
    </preConditions>
    <dropColumn tableName="video" columnName="subtitle"/>
</changeSet>
```

并添加到 `master.xml`。

### 第七步：编译验证

```bash
# 编译检查（快速）
.\mvnw compile -DskipTests

# 完整构建（包含测试）
.\mvnw clean verify
```

---

## 检查清单 ✅

在完成迁移后，确认以下事项：

- [ ] 旧实体已删除字段和 getter/setter
- [ ] 旧 DTO 已删除字段和 getter/setter
- [ ] 所有 Controller 已改用新 Service
- [ ] 所有 Service 已改用新 Service
- [ ] 新 Repository 有按关联 ID 查询的方法
- [ ] 新 Service 有便捷的查询方法
- [ ] Liquibase changelog 已创建并添加到 master.xml
- [ ] **测试文件已修改**（VideoTestSamples, VideoAsserts, VideoResourceIT）
- [ ] `mvnw compile` 编译通过（包含测试编译）
- [ ] `mvnw verify` 测试通过（可选但推荐）

---

## 本次实际案例：Video.subtitle → Subtitle 实体

### 修改的文件清单

| 文件                                                 | 修改内容                                                 |
| ---------------------------------------------------- | -------------------------------------------------------- |
| `Video.java`                                         | 删除 subtitle 字段，添加 subtitles 集合（OneToMany）     |
| `VideoDTO.java`                                      | 删除 subtitle 字段                                       |
| `Subtitle.java`                                      | 新建，包含 content 字段和 video 关联                     |
| `SubtitleDTO.java`                                   | 新建                                                     |
| `SubtitleRepository.java`                            | 添加 findByVideoId, findFirstByVideoId                   |
| `SubtitleService.java`                               | 添加 getSubtitleContentByVideoId                         |
| `VideoResource.java`                                 | 注入 SubtitleService，修改 transcribe 和 ai-explain 接口 |
| `VideoQAService.java`                                | 注入 SubtitleService，修改 generateAiAnswer 方法         |
| `VideoAudioExtractService.java`                      | 注入 SubtitleService，保存字幕到新表                     |
| `20260131235900_drop_subtitle_column_from_video.xml` | 删除旧字段的 changelog                                   |
| `VideoTestSamples.java`                              | 删除 `.subtitle()` 链式调用                              |
| `VideoAsserts.java`                                  | 删除 `getSubtitle()` 断言                                |
| `VideoResourceIT.java`                               | 删除 subtitle 相关测试代码                               |

---

## 常见错误

1. **只删除实体字段，忘记删除 DTO 字段** → 编译不会报错，但 API 返回会有问题
2. **只修改部分 Service** → 运行时报错 `getSubtitle()` 方法不存在
3. **忘记创建 Liquibase changelog** → 数据库还有旧字段，浪费空间
4. **忘记添加 Repository 查询方法** → Service 无法按关联 ID 查询

---

## 总结

这种操作的核心是：**先搜索，再修改，最后验证**。

1. `grep` 搜索所有引用
2. 逐个修改
3. `mvnw compile` 验证

编译通过 = 代码层面没问题。
