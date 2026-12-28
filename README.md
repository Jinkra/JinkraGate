# JinkraGate

没到开放时间，只让管理员进子服。

## 要求

Velocity 4.4.1，Java 25 以上，并用服务器部署器 [JMSL](https://github.com/Jinkra/JMSL) 1.2.0 以上管理子服。

## 说明

部署器里给子服设了定时开放后，没到时间只有大厅或那个子服的 OP 能进。其他人用 `/server` 或点 NPC 时，会看到开放时间。

- 没设定时的子服，包括大厅，不受限制。
- 刚进服不检查，只管换服。读不到文件时一律放行，不会因为它让人进不来。
- 管理员提前进去，3 秒后会收到“还没对玩家开放”的提示。

它从代理所在的文件夹读这些文件：

| 文件 | 内容 |
| --- | --- |
| `deploy/schedule.json` | 开放时间，由部署器写入，按北京时间 |
| `servers/子服名/ops.json` | 子服的 OP 名单，大厅固定叫 `lobby` |
| `plugins/jinkra-gate/names.txt` | 提示里显示的子服名字，第一次用到时生成，改完立即生效 |

## 安装

从 [Releases](https://github.com/Jinkra/JinkraGate/releases) 下载 `JinkraGate.jar`，放进代理的 `plugins` 文件夹，重启。

## 编译

需要 JDK 25 以上。把依赖放进 `libs` 文件夹：

- `velocity-4.4.1-*.jar`

```powershell
powershell -ExecutionPolicy Bypass -File build.ps1 -Jdk "JDK 所在的文件夹"
```

成品是 `dist\JinkraGate.jar`。

© Made by [Jinkra](https://jinkra.slatt.cn)
