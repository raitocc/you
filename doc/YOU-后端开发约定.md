# YOU 后端开发约定

## 全局规范

- 尽量不用 `var`，显式写类型（类名真的很长或一眼可推断才豁免）
- 一族动词只干一种事（get* / validate* / convertTo* / select*）
- 框架、架构或上游已经保证的条件，不在业务层再查一遍（例如：认证上下文里的账号必然有效；已鉴权的有效成员关系必然挂在未解散的组织上）。
- 抽出的方法按语义命名、按照约定的“注释规范”写注释，考虑其他调用方也会用；只有一个调用者，不通用的方法，不用单独抽离。
- 调用方变量名与被调参数名一致（例如上游 `actorUserId`，下游参数就叫 `actorUserId`）。
- 同一性质的字段全库同一类型：时间点一律 `Instant`（UTC 语义），标识一律 `UUID`。
- 返回无上限的 list 的接口一律分页。
- 遇到模糊的问题优先中断询问用户，不要自行假定推断。

## 注释规范

原则：大白话写全——输入输出、干了啥、副作用、抛异常、注意事项都要说清；不写官样长文，不说谎。

## 日志

## Controller

**职责**：只做两件事——接口定义 + 调用 Service。 不涉及具体业务逻辑。

**命名**：方法名跟随 Service 公开方法（service 叫 `browseMyCircles`，controller 就叫 `browseMyCircles`）。

**注释**：方法一行 javadoc 说行为与边界；OpenAPI 注解当文档，`@Operation` 描述实际行为，不写 operationId。

**规则**：

- 类注解顺序：javadoc → `@SecurityRequirement` → `@Tag` → `@RestController` → `@RequestMapping` → 类级 `@ApiResponse`（全接口一致的公共错误） → `@RequiredArgsConstructor`
- 方法注解顺序：javadoc → `@Operation` → `@ApiResponse`（本方法特有错误） → `@Parameters`（游标查询参数） → mapping
- path 里的 UUID 一律 `@UUIDv7`

**示例：**

```java
    @Operation(summary = "手动创建时光")
    @ApiResponse(responseCode = "201", description = "创建成功")
    @ApiResponse(responseCode = "400", description = "名称、介绍、封面或瞬间无效")
    @ApiResponse(responseCode = "401", description = "登录凭证缺失、无效或已失效")
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public Result<AlbumDetailedResponse> createAlbum(
            @Valid
            @RequestBody
            CreateAlbumRequest request,

            @RequestAttribute(JwtAuthFilter.CURRENT_USER_ID)
            UUID userId) {
        return Result.ok(albumService.createAlbum(request, userId));
    }
```

## service

**职责**：业务判断、流程编排、业务权限、事务边界；被 Controller 直接调用的公开方法承担主业务流程。

**命名**：

- `get*` 鉴权并返回实体
- `validate*` 校验、鉴权等，无返回值
- `convertTo*` 组装响应体
- `browse*` 分页浏览
- 不允许方法承担多个职责，保持单一职责

**注释**：每个方法（含私有）写契约 javadoc，大白话写全输入输出、干了啥、副作用、抛异常、注意事项都要说清；不写官样长文；方法动手前先写 `// 1. // 2. // 3.` 大白话步骤注释，不能假定读者读过代码，再写代码，步骤注释保留。

**规则**：

- 组装响应一律单独提取为 `convertTo*` 方法，批量查询避免 N+1 问题。

- 分页查询直接写在主业务方法中，不作为独立的方法。

- 方法排序：被其他模块/入口调用的公开方法在前，内部辅助在后，写一条分割线。

  ```java
      // ==================================================
      // 以上：user / moment / album 与 media 入口使用的公开方法
      // --------------------------------------------------
      // 以下：内部辅助方法
      // ==================================================
  ```

- 尽量不持有其他模块的 Mapper。

**示例：**

```java
    /**
     * 分页浏览本人时光列表：按创建时间、ID 倒序查一页多一条，批量补数量和封面。
     *
     * <p>流程：查一页多一条 → 空页直接返回 → 本页批量签封面、数有效关联（没关联算 0）→ 组装卡片 → 多的那条只判断下一页，游标取本页最后一条。
     * 只读事务，无副作用。</p>
     *
     * @param userId  当前登录用户 ID，只查本人的有效时光
     * @param request 已校验分页请求；游标为空表示首屏
     * @return 卡片列表和下一页游标，末页游标为 null
     */
    @Transactional(readOnly = true)
    public ResultPage<AlbumSummaryResponse, AlbumListCursor> browseAlbums(UUID userId, PageRequest<AlbumListCursor> request) {
        // 1. 通过游标拿到数据库的 album 实体
        AlbumListCursor cursor = request.cursor();
        Instant cursorTime = (cursor == null) ? null : cursor.createdAt();
        UUID cursorId = (cursor == null) ? null : cursor.id();
        List<Album> rows = albumMapper.selectPageAfterCursor(userId, cursorTime, cursorId, request.limit() + 1);
        // 2. 空集合直接返回
        if (rows.isEmpty()) {
            return ResultPage.empty();
        }
        // 3. 将 Album 对象转换为 AlbumSummaryResponse对象
        List<Album> page = rows.subList(0, Math.min(rows.size(), request.limit()));
        List<AlbumSummaryResponse> albumSummaryResponses = convertToSummaryResponse(page);
        // 4. 构造响应
        boolean hasMore = rows.size() > request.limit();
        log.debug("浏览本人时光，userId={}，albumCount={}，hasMore={}", userId, albumSummaryResponses.size(), hasMore);
        return ResultPage.toResultPage(
                albumSummaryResponses,
                hasMore,
                last -> new AlbumListCursor(last.createdAt(), last.id())
        );
    }
```

## mapper

**职责**：查询条件、存在性判断、数据库读写。

**命名**：By* 谓词式（例如 `selectByInviteCode` / `updateContentById` / `deleteByCircleIdAndCreatorUserId` / `existsByXxxAndYyy` / `selectIncludingDeletedById` / `selectPageAfterCursorByXxx`）；

**注释**：说清查询意图、筛选范围、返回结果；复杂 SQL 说明业务意图。

**规则**：

- MP wrapper/ew 优先；不同查询意图拆独立方法，由 Service 分流，不为合并查询引入复杂 XML 动态标签。
- 按 ID 分组的批量查询，请求过的每个 ID 都要有 key：查到几条放几条，一条都没查到就放空列表，不许缺键。这样调用方 `map.get(id)` 不用判 null。
- 逻辑删除交给全局机制，自己不处理逻辑删除。

**示例：**

```java
    /**
     * 批量数多个时光的有效关联数，只返回有关联的时光（GROUP BY 没行就没记录）。
     *
     * @param albumIds 时光 ID 集合
     * @return 时光 ID → 有效关联数，不含数量为 0 的时光；需要全量用补零版 countMomentsByAlbumIds
     */
    @Select("""
            <script>
            SELECT album_id AS albumId, COUNT(*) AS momentCount
            FROM album_moment
            WHERE deleted_at IS NULL
              AND album_id IN
              <foreach collection="albumIds" item="id" open="(" separator="," close=")">
                  #{id}
              </foreach>
            GROUP BY album_id
            </script>
            """)
    List<AlbumMomentCount> selectMomentCountsByAlbumIds(
            @Param("albumIds") List<UUID> albumIds);


    /**
     * 批量数多个时光的有效关联数，没关联的补 0，调用方免判缺项。
     *
     * @param albumIds 时光 ID 集合
     * @return 时光 ID → 有效关联数的映射，入参里每个 ID 都有值
     */
    default Map<UUID, Long> countMomentsByAlbumIds(List<UUID> albumIds) {
        Map<UUID, Long> counts = new HashMap<>();
        if (albumIds.isEmpty()) {
            return counts;
        }

        for (UUID albumId : albumIds) {
            counts.put(albumId, 0L);
        }
        for (AlbumMomentCount row : selectMomentCountsByAlbumIds(albumIds)) {
            counts.put(row.albumId(), row.momentCount());
        }
        return counts;
    }
```

## request

**职责**：只有真正对外的请求才进 request 包，一律用 record。

**命名**：后缀一律 `Request`；名字跟随用例动词 + 对象（例如 `AddAlbumMomentsRequest` = 批量添加瞬间）。

**注释**：

- 不写 javadoc，`@Schema` 就是说明。
- 类上一条 `@Schema(description = "…")`，一句话说这是什么请求。
- 每个字段一条 `@Schema(description = "…")`，说清三样：字段是什么、必填还是可空（null 表示什么）、有没有特殊约定（比如"重复 ID 合并"）。

**规则**：

- 必填字段加 `requiredMode = Schema.RequiredMode.REQUIRED`；可空字段加 `nullable = true`，并在 description 里写清 null 的含义。
- 校验都写在字段上，集合里的元素也要校验（写在泛型上，比如 `List<@NotNull UUID>`）。
- 每个校验注解带 `message`，给用户看的中文提示，直接说缺什么（"请至少选择一个瞬间"）。
- 字段上的注解从上到下：`@Schema` → 校验注解 → 类型。
- 多个字段之间空一行。
- 分页使用 @PageRequest

**示例：**

```java
@Schema(description = "批量添加瞬间请求")
public record AddAlbumMomentsRequest(
        @Schema(description = "待添加的瞬间 ID，至少一项，重复 ID 合并",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotEmpty(message = "请至少选择一个瞬间")
        List<@NotNull(message = "瞬间 ID 不能为空") UUID> momentIds
) {}
```

## response

**职责**：response 包只放对外的响应体，用 record，一个接口一套返回。

**命名**：类名以 `Response` 结尾。列表项和详情成对起名：`XxxSummaryResponse` 是列表里的一项（摘要），`XxxDetailedResponse` 是单条详情。

**注释**：

- 不写 javadoc，`@Schema` 就是说明。
- 类上一条 `@Schema(description = "…")`，一句话说这是什么响应。
- 每个字段一条 `@Schema(description = "…")`，说清三样：字段是什么、可不可空（null 表示什么）、有没有单位或特殊值（比如失效返回 null）。

**规则**：

- 不塞数量不定的大列表，使用独立的分页接口。
- 返回列表的接口一律分页，分页返回统一用 `Result<ResultPage<Item, Cursor>>`。
- 可空字段加 `nullable = true`，并在 description 里写清 null 的含义。
- 多个字段之间空一行。

```java
@Schema(description = "圈子列表项")
public record CircleSummaryResponse(
        @Schema(description = "圈子 ID")
        UUID id,

        @Schema(description = "名称")
        String name,

        @Schema(description = "头像地址，未设置或失效时为 null", nullable = true)
        String avatarUrl
) {}

@Schema(description = "圈子详情")
public record CircleDetailedResponse(
        @Schema(description = "圈子 ID")
        UUID id,

        @Schema(description = "名称")
        String name,

        @Schema(description = "创建者用户 ID")
        UUID creatorUserId,

        @Schema(description = "有效成员数，成员列表走独立分页接口，这里不返回")
        long memberCount
) {}
```

## entity

**职责**：

- entity 包只放和数据库表一一对应的持久化类，一张表一个类。

**命名**：

- 类名、字段名跟表走：表 `circle_member` 对应类 `CircleMember`，列 `owner_user_id` 对应字段 `ownerUserId`。
- 类上写 `@TableName`，主键写 `@TableId` 并定清来源（`IdType.INPUT` 表示不用自增，ID 由服务端生成后带进来）。

**注释**：

- 类写一到两行 javadoc：这是什么关系，加存取上的讲究（唯一索引约束、软删可恢复这类）。
- 每个字段一行 javadoc，写清中文含义；有讲究的写在后面：谁生成的 ID、UTC 和精度、null 表示什么、默认值谁给。

**规则**：

- 时间一律 `Instant`，标识一律 `UUID`；审计字段（createdAt、updatedAt）和软删字段（deletedAt）全库同名同语义。
- 用 Lombok `@Getter`/`@Setter`，不手写存取方法。

**示例**：

```java
/** 时光与瞬间的关联，同一时光内的瞬间由唯一索引约束。 */
@Getter
@Setter
@TableName("album_moment")
public class AlbumMoment {
    /** 关联 ID，服务端生成的 UUIDv7。 */
    @TableId(type = IdType.INPUT)
    private UUID id;
    /** 时光 ID。 */
    private UUID albumId;
    /** 瞬间 ID。 */
    private UUID momentId;
    /** 创建时间，UTC。 */
    private Instant createdAt;
    /** 最后修改时间，UTC。 */
    private Instant updatedAt;
    /** 移出时间，UTC；null 表示关联有效。 */
    private Instant deletedAt;
}
```

## model

**职责**：

- model 包放分层之间传递的数据形状：翻页游标、查询投影、事件快照、内部 DTO，以及代码里用到的常量和枚举。会出现在接口文档里的类型叫对外型，只在后端内部流转的叫对内型。
- 对内型多个文件用到的才进 model；只有一个类用的，直接写成那个类的内部类，不占包。

**命名**：

- 游标 XxxCursor：名字跟被翻页的业务对象走，收尾词一般就 List；翻的是具体业务内容物时，内容物写进名字（GatheringMemberListCursor、AlbumMomentListCursor）。
- 查询投影：计数 XxxCount，名字写清统计对象和统计内容（AlbumMomentListCursor= 时光的瞬间数）；行投影 XxxRow。
- 事件快照跟事件语义起名（CircleSharedContent）；共用子对象和其他内部模型按内容起名（MomentLocation、AccessTokenClaims）。
- 枚举：类名名词，取值一律大写（HAPPY、ONGOING）；跨模块共用的放 common/enumeration，单模块的放 model。

**注释**：

- 对外型两份都写：类 javadoc（摘要一行 + 使用讲究）和类/字段 @Schema。两份不重复注释，字段含义在schema中写清楚；使用方法写 javadoc，不塞进 @Schema 描述。
- 对内型只写 javadoc：record 摘要 + @param，字段是什么意思，有没有啥讲究

**规则**：

- 字段上的注解从上到下：@Schema → 校验注解 → 类型。
- 首选用 record

**示例**：

对外型：

```java
/**
 * 瞬间地点，供创建请求、修改请求、业务处理和详情响应共同使用。
 *
 * <p>请求通过 @Valid 级联校验坐标范围和文本长度，业务层负责检查经纬度成对填写并统一精度。</p>
 *
 * @param latitude 纬度，可空；提供时须同时提供经度
 * @param longitude 经度，可空；提供时须同时提供纬度
 * ……
 */
@Schema(description = "瞬间地点，支持经纬度、地名和详细地址")
public record MomentLocation(
        @Schema(description = "纬度，与经度成对填写", example = "31.2304")
        @DecimalMin(value = "-90", message = "纬度不能小于 -90")
        @DecimalMax(value = "90", message = "纬度不能大于 90")
        BigDecimal latitude,
        ……
) {}
```

内部型：

```java
/**
 * 本页时光的分组统计结果，仅用于查询映射，不是持久化实体。
 * @param albumId 时光 ID
 * @param momentCount 当前有效本人瞬间数量
 */
public record AlbumMomentCount(
    UUID albumId, 
    long momentCount
) {}
```

## common

**职责**：common 放各业务共用的杂项支撑：工具类、异常、TypeHandler、配置类、参数解析器、校验器。

**命名**：类名说清是什么就行。

**注释**：类一两行、方法一条，写清是干什么的：工具类的方法写清做什么、入参出参是什么、什么情况返回 null；异常类写清什么场景抛、工厂方法各自对应什么状态和错误码；TypeHandler、校验器、参数解析器写清转换或校验的规则；配置类的每个 Bean 写清配的是什么。

## 日志

统一用 @Log4j2。

**debug：**客户端的普通错和查询过程——输入校验失败、状态边界拒绝（同行已结束这种）、ID/用户名冲突、查询浏览轨迹、命中没命中、幂等跳过。响应里已经带了错误码，日志只留痕，生产不打。

**info：**成功的关键业务记录——写库完成（"已写入…"）、登录注册成功这类状态变化。

**warn：**要人留意但不是故障——登录失败、鉴权/权限拒绝这类安全事件、数据不一致苗头（带有效凭据却查无此人）、异常输入被忽略、上传检查不通过。

**error：**服务端的错——数据不一致、前置约定被违反、上游调用失败、没预料到的异常。必须把异常对象传进参数列表带堆栈；返回值已经能表达错误的不打 error。

**消息格式：**「动作或结果，key={}，key={}，reason=xxx」，用参数占位，不拼字符串。

