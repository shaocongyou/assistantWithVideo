# JHipster - 实体关联关系

## 关联类型

| 类型           | 说明   | 示例                        |
| -------------- | ------ | --------------------------- |
| `many-to-one`  | 多对一 | 多个 VideoQA 属于一个 Video |
| `one-to-many`  | 一对多 | 一个 Video 有多个 VideoQA   |
| `one-to-one`   | 一对一 | 一个 User 有一个 Profile    |
| `many-to-many` | 多对多 | 多个 Student 选多门 Course  |

---

## 双向关联 vs 单向关联

### 单向关联（推荐）

只在"多"的一方定义关系：

```java
// VideoQA.java - 只有这边有关联
@ManyToOne
private Video video;

```

### 双向关联

两边都有关联：

```java
// Video.java - 一的一方
@OneToMany(mappedBy = "video")
private Set<VideoQA> videoQAS;

// VideoQA.java - 多的一方（关系的拥有者）
@ManyToOne
private Video video;

```

**注意**：`mappedBy = "video"` 表示关系由 VideoQA 的 `video` 字段维护。

---

## Entity vs DTO 的区别

### 关联的方向决定 DTO 是否包含关联

| 关系方向                      | Entity                          | DTO                       |
| ----------------------------- | ------------------------------- | ------------------------- |
| **多对一**（VideoQA → Video） | ✅ 有 `@ManyToOne Video video`  | ✅ 有 `VideoDTO video`    |
| **一对多**（Video → VideoQA） | ✅ 有 `@OneToMany Set<VideoQA>` | ❌ 没有 `Set<VideoQADTO>` |

### 为什么这样设计？

**多对一（子 → 父）**：DTO 包含关联

```java
// VideoQADTO.java - 包含 VideoDTO
private VideoDTO video; // ✅ 有！

```

- 查询 VideoQA 时，通常需要知道它属于哪个 Video
- 不会造成循环引用（VideoDTO 里没有 VideoQADTO）

**一对多（父 → 子）**：DTO 不包含关联

```java
// VideoDTO.java - 没有 VideoQADTO 集合
// 没有 Set<VideoQADTO> videoQAS  ❌

```

- 避免循环引用
- 避免 N+1 查询问题
- 需要时单独查询：`/api/video-qas?videoId.equals=1`

---

## 如何获取关联数据？

### 方式 1：单独查询（推荐）

```java
// 获取视频
GET /api/videos/1

// 获取该视频的所有问答
GET /api/video-qas?videoId.equals=1
```

### 方式 2：自定义接口

```java
// VideoResource.java
@GetMapping("/{id}/qas")
public List<VideoQADTO> getVideoQAs(@PathVariable Long id) {
  return videoQAService.findByVideoId(id);
}

```

---

## JHipster 创建关联实体

```cmd
jhipster entity VideoQA
```

选择关联时：

1. 关系类型：`many-to-one`
2. 关联实体：`Video`
3. 关系字段名：`video`
4. 是否双向：选 `Yes` 会在 Video 中添加 `@OneToMany`

---

## 常见问题

### Q1: 为什么 VideoDTO 没有 videoQAS？

**A**: JHipster 设计选择，DTO 保持简单。需要关联数据时单独查询。

### Q2: 双向关联会导致循环引用吗？

**A**: Entity 层用 `@JsonIgnoreProperties` 处理：

```java
@OneToMany(mappedBy = "video")
@JsonIgnoreProperties(value = { "video" }, allowSetters = true)
private Set<VideoQA> videoQAS;

```

### Q3: 什么时候用双向关联？

**A**:

- 需要从 Video 直接访问 VideoQA 时用双向
- 大多数情况单向就够了

---

## 总结

| 关系            | Entity                       | DTO                 | 说明                     |
| --------------- | ---------------------------- | ------------------- | ------------------------ |
| 多对一（子→父） | ✅ `@ManyToOne Video`        | ✅ `VideoDTO video` | 子记录需要知道属于哪个父 |
| 一对多（父→子） | ✅ `@OneToMany Set<VideoQA>` | ❌ 没有集合         | 避免循环引用，单独查询   |

**记住**：

- **多对一**：DTO 有关联（`VideoQADTO` 里有 `VideoDTO`）
- **一对多**：DTO 没有关联集合（`VideoDTO` 里没有 `Set<VideoQADTO>`）
- 需要子记录时，单独调用 API：`/api/video-qas?videoId.equals=1`
