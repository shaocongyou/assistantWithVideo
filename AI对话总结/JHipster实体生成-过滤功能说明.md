# JHipster 实体生成 - 过滤功能说明

## 📚 学习日期

2026-01-25

## 🎯 核心概念

在使用 JHipster 生成实体时，会问：**Do you want to add filtering?**

这个选项决定了生成的 API 是否支持动态查询功能。

---

## 📊 两种模式对比

### 1️⃣ 基本查询（不加 filtering）

**生成的 API：**

```http
# 获取所有视频（分页）
GET /api/videos?page=0&size=20

# 根据 ID 获取单个视频
GET /api/videos/1

# 创建视频
POST /api/videos

# 更新视频
PUT /api/videos/1

# 删除视频
DELETE /api/videos/1
```

**适用场景：**

- ✅ 简单的列表展示
- ✅ 基本的 CRUD 操作
- ✅ 不需要复杂搜索条件
- ✅ 数据量不大，用户不需要筛选

**优点：**

- 代码简单，容易理解
- 生成的代码量少
- 适合快速开发 MVP

---

### 2️⃣ 过滤功能（添加 filtering）

**生成的 API（额外功能）：**

```http
# 按标题过滤（包含关键词）
GET /api/videos?title.contains=教程

# 按状态过滤（精确匹配）
GET /api/videos?status.equals=UPLOADED

# 按文件大小范围过滤
GET /api/videos?fileSize.greaterThan=1000000&fileSize.lessThan=5000000

# 组合多个条件
GET /api/videos?title.contains=教程&status.equals=UPLOADED&fileSize.greaterThan=1000000

# 按日期范围过滤
GET /api/videos?createdDate.greaterThan=2026-01-01&createdDate.lessThan=2026-12-31
```

**支持的过滤操作符：**

- `equals` - 等于
- `notEquals` - 不等于
- `contains` - 包含（字符串）
- `greaterThan` - 大于
- `lessThan` - 小于
- `greaterThanOrEqual` - 大于等于
- `lessThanOrEqual` - 小于等于
- `in` - 在列表中
- `notIn` - 不在列表中

**适用场景：**

- ✅ 需要按多个字段搜索
- ✅ 需要范围查询（大于、小于、包含等）
- ✅ 用户需要灵活的搜索功能
- ✅ 数据量大，需要高级筛选
- ✅ 管理后台需要复杂查询

**优点：**

- 功能强大，支持复杂查询
- 不需要手动写查询代码
- 前端可以灵活组合查询条件

**缺点：**

- 生成的代码更复杂
- 学习成本稍高

---

## 🎬 实际业务示例

### 场景：视频管理系统

#### 不加过滤（简单模式）

```
用户操作：
- 查看所有视频列表（分页）
- 点击某个视频查看详情
- 上传新视频
- 删除视频

局限性：
- 无法搜索特定标题的视频
- 无法筛选特定状态的视频
- 无法按文件大小排序
```

#### 加过滤（高级模式）

```
用户操作：
- 搜索标题包含"教程"的视频
- 只看"已上传"状态的视频
- 筛选大于 10MB 的视频
- 查找 2026 年 1 月上传的视频
- 组合多个条件：标题包含"教程" + 状态为"已上传" + 大于 10MB

优势：
- 用户可以快速找到想要的视频
- 管理员可以灵活筛选数据
- 适合数据量大的场景
```

---

## 💡 决策建议

### 什么时候选择 `Not needed`（不加过滤）？

✅ **推荐场景：**

1. 刚开始开发，先实现核心功能
2. 数据量不大（几十到几百条）
3. 用户不需要复杂搜索
4. 想快速完成 MVP
5. 团队对 JHipster 不熟悉，想先从简单开始

✅ **优势：**

- 代码简单，容易理解和维护
- 开发速度快
- 后续可以手动添加搜索功能

---

### 什么时候选择 `Yes`（添加过滤）？

✅ **推荐场景：**

1. 数据量大（几百到几千条以上）
2. 用户需要按多个字段搜索
3. 需要管理后台的高级筛选功能
4. 需要范围查询（日期范围、价格范围等）
5. 想一次性生成完整的查询功能

✅ **优势：**

- 功能完整，不需要后续手动添加
- 支持复杂查询，用户体验好
- 适合企业级应用

---

## 🔧 技术实现（JHipster 自动生成）

### 不加过滤时生成的代码

```java
// VideoResource.java
@GetMapping("/videos")
public ResponseEntity<List<VideoDTO>> getAllVideos(Pageable pageable) {
  Page<VideoDTO> page = videoService.findAll(pageable);
  return ResponseEntity.ok().body(page.getContent());
}

```

### 加过滤时生成的代码

```java
// VideoResource.java
@GetMapping("/videos")
public ResponseEntity<List<VideoDTO>> getAllVideos(
  VideoCriteria criteria, // 自动生成的查询条件类
  Pageable pageable
) {
  Page<VideoDTO> page = videoQueryService.findByCriteria(criteria, pageable);
  return ResponseEntity.ok().body(page.getContent());
}

// VideoCriteria.java（自动生成）
public class VideoCriteria implements Serializable {

  private StringFilter title;
  private StringFilter status;
  private LongFilter fileSize;
  private InstantFilter createdDate;
  // ... getters and setters
}

// VideoQueryService.java（自动生成）
@Service
@Transactional(readOnly = true)
public class VideoQueryService extends QueryService<Video> {

  public Page<Video> findByCriteria(VideoCriteria criteria, Pageable page) {
    // 动态构建查询条件
    Specification<Video> specification = createSpecification(criteria);
    return videoRepository.findAll(specification, page);
  }
}

```

---

## 📝 我的学习总结

### 核心要点

1. **基本查询 = 简单列表**

   - 获取所有数据（分页）
   - 适合简单场景

2. **过滤功能 = 高级搜索**

   - 按字段动态查询
   - 适合复杂搜索需求

3. **渐进式开发策略**
   - 先选 `Not needed`，专注核心功能
   - 等需要时再手动添加搜索功能
   - 或者重新生成实体（选择 filtering）

### 实践建议

- ✅ 第一次学习 JHipster：选 `Not needed`
- ✅ 快速开发 MVP：选 `Not needed`
- ✅ 企业级应用：选 `Yes, add filtering`
- ✅ 数据量大：选 `Yes, add filtering`

---

## 🔗 相关资源

- [JHipster 官方文档 - Filtering](https://www.jhipster.tech/entities-filtering/)
- [Spring Data JPA Specifications](https://docs.spring.io/spring-data/jpa/docs/current/reference/html/#specifications)

---

## 📌 下次使用 JHipster 时的检查清单

生成实体时，问自己：

- [ ] 数据量会很大吗？（> 1000 条）
- [ ] 用户需要搜索功能吗？
- [ ] 需要按多个字段筛选吗？
- [ ] 需要范围查询吗？（日期、价格等）
- [ ] 这是管理后台吗？

**如果 3 个以上是 "是"，选择添加 filtering！**

---

## 💭 个人笔记

- 过滤功能可以大大减少手写 CRUD 查询的时间
- JHipster 自动生成的代码质量很高，可以直接用于生产
- 学会使用 filtering 可以提高开发效率 50% 以上
- 对于学习阶段，建议先从简单开始，逐步掌握高级功能

---

**记录时间：** 2026-01-25  
**项目：** assistantWithVedio  
**功能：** Video 实体生成
