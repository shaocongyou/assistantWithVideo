# Java 日志：LOG vs System.out.println

## 为什么用 LOG 而不是 System.out.println？

### System.out.println 的问题

```java
// 学习时常用，简单直接
System.out.println("视频ID: " + videoId);
```

- ❌ 没有时间戳
- ❌ 没有日志级别（无法区分重要程度）
- ❌ 无法输出到文件
- ❌ 生产环境无法关闭
- ❌ 字符串拼接有性能开销

### LOG 的优势

```java
// 企业项目标准写法
private static final Logger LOG = LoggerFactory.getLogger(MyService.class);

LOG.info("视频ID: {}", videoId);
LOG.error("处理失败", exception);
```

- ✅ 自动带时间戳和类名
- ✅ 有日志级别：DEBUG < INFO < WARN < ERROR
- ✅ 可以输出到文件（方便排查问题）
- ✅ 生产环境可以只输出 WARN 以上
- ✅ `{}` 占位符写法，日志关闭时不拼接字符串

---

## 日志级别说明

| 级别    | 用途               | 示例                                 |
| ------- | ------------------ | ------------------------------------ |
| `DEBUG` | 调试信息，开发时用 | `LOG.debug("参数: {}", param)`       |
| `INFO`  | 重要业务信息       | `LOG.info("用户登录: {}", username)` |
| `WARN`  | 警告，不影响运行   | `LOG.warn("配置缺失，使用默认值")`   |
| `ERROR` | 错误，需要处理     | `LOG.error("数据库连接失败", e)`     |

---

## 代码示例

```java
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class VideoService {

  // 1. 声明 Logger（类名作为参数）
  private static final Logger LOG = LoggerFactory.getLogger(VideoService.class);

  public void processVideo(Long videoId) {
    // 2. 使用 {} 占位符，不要用 + 拼接
    LOG.info("开始处理视频，ID: {}", videoId);

    try {
      // 业务逻辑...
      LOG.debug("处理进度: {}%", progress); // 调试信息
    } catch (Exception e) {
      // 3. 错误日志要带异常对象
      LOG.error("视频处理失败，ID: {}", videoId, e);
    }
  }
}

```

---

## 配置日志级别

在 `application-dev.yml` 中配置：

```yaml
logging:
  level:
    ROOT: INFO
    com.mycompany.myapp: DEBUG # 自己的代码用 DEBUG，信息更多
    org.hibernate.SQL: DEBUG # 想看 SQL 语句就开这个
```

开发时建议用 `DEBUG`，信息越多越好排查问题！

---

## 日志输出位置

JHipster 项目的日志会输出到：

- 控制台（实时看）
- `运行记录日志/` 文件夹（保存到文件）

---

## 总结

| 场景     | 推荐                             |
| -------- | -------------------------------- |
| 学习练习 | `System.out.println` 也行        |
| 企业项目 | 必须用 `LOG`                     |
| 开发阶段 | 日志级别设 `DEBUG`，信息越多越好 |
| 生产环境 | 日志级别设 `WARN` 或 `INFO`      |

**记住**：开发时日志越多越好，方便排查问题！
