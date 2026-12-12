# gediaoAC

**gediaoAC** 是一款面向 Minecraft **1.8.8 / Spigot / Paper（NMS v1_8_R3）** 的轻量反作弊插件，资源占用低、接入简单、阈值全部可在配置文件中调整，适合直接装入插件服使用。

## 核心能力

| 模块 | 说明 |
|---|---|
| 移动检测 | 跟踪玩家水平与垂直位移，识别异常速度与悬空移动行为 |
| 击退校验 | 对照服务端下发的击退向量，检查位移是否符合预期 |
| 攻击距离 | 按 1.8 实体碰撞箱计算眼睛到目标的距离，默认上限 3.10 格 |
| 点击频率 | 统计每秒攻击次数，默认上限 15 CPS |
| 变速检测 | 基于位置数据包速率识别持续超速与短时间爆发 |
| 畸形数据包 | 校验非法坐标、旋转、槽位、朝向与飞行状态等异常报文 |
| 作弊等级 | 为每位玩家维护独立等级，等级上升时可在聊天栏实时告知玩家 |
| 豁免名单 | 支持权限节点、玩家名、UUID 三种方式配置豁免 |

## 设计优点

- **轻量高效**：通过 Netty 管道注入观察报文，主线程快照维护状态，不引入重型运动预测引擎，对服务器 TPS 影响很小。
- **配置友好**：每个检测项都可单独开关，距离、频率、击退保留比例、等级更新间隔等参数均有独立配置项。
- **状态清晰**：管理员可通过命令查看在线玩家的等级与各项记录，快速掌握场上情况。
- **接入简单**：无第三方运行时依赖，编译产物为单个 jar，放入 `plugins/` 目录重启即可生效。
- **稳定可靠**：基于 1.8.8 NMS 原生通道实现，报文解析经过反射封装，结构清晰、易于维护。

## 快速开始

### 构建

要求 JDK 8 与 Spigot 1.8.8 服务端 jar：

```bash
bash build.sh
```

可用环境变量覆盖路径：

```bash
JDK8=/path/to/jdk8 SPIGOT_JAR=/path/to/spigot-1.8.8.jar bash build.sh
```

产物为 `dist/gediaoAC.jar`。

### 安装

1. 将 `gediaoAC.jar` 放入服务端 `plugins/` 目录。
2. 重启服务端，首次启动会自动生成 `plugins/gediaoAC/config.yml`。
3. 按需要调整配置后执行 `/gediaoac reload` 即时生效。

## 配置项概览

| 配置项 | 作用 |
|---|---|
| `alerts.player-vl` | 作弊等级上升时是否在聊天栏告知玩家，默认开启 |
| `alerts.console` / `alerts.staff` | 控制台与管理员告警开关 |
| `punish.setback` | 异常移动是否拉回至上次合法位置 |
| `checks.movement.max-speed` | 单 tick 水平速度上限 |
| `checks.fly.enabled` | 悬空移动检测开关 |
| `checks.ladder.wrong-budget` | 梯子场景位移判定预算 |
| `checks.liquid.wrong-budget` | 水流场景位移判定预算 |
| `checks.velocity.retention-ratio` | 击退位移保留比例要求 |
| `checks.clean.level-step` / `interval-ms` | 等级每次提升幅度与更新间隔 |
| `checks.timer.*` | 变速报文速率与突发窗口限制 |
| `checks.teleport.*` | 未授权大位移判定阈值 |
| `checks.reach.max-reach` | 攻击距离上限 |
| `checks.cps.max-cps` | 每秒攻击次数上限 |
| `exempt.permission` / `players` / `uuids` | 豁免名单配置 |

## 命令与权限

| 命令 | 说明 |
|---|---|
| `/gediaoac reload` | 重载配置文件 |
| `/gediaoac alerts` | 开关本人告警接收 |
| `/gediaoac status [player]` | 查看玩家等级与检测记录 |
| `/gediaoac debug [player]` | 查看玩家实时状态快照 |

别名：`/hvg`、`/hac`。

权限节点：

- `gediaoac.admin`：使用管理命令，默认 OP 拥有。
- `gediaoac.alerts`：接收告警信息，默认 OP 拥有。
- `gediaoac.bypass`：豁免全部检测，默认不授予。

## 兼容性

- 服务端：Spigot / Paper 1.8.8（NMS `v1_8_R3`）。
- 运行环境：Java 8。
- 依赖：无第三方运行时库。

## License

MIT
