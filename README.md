# Chroma Text

给 Minecraft **1.12.2** 的文本加上精确 RGB 颜色的客户端 mod。

原版只有 16 种颜色，这个 mod 把颜色交给渲染器本身处理，所以你可以写出 `#ff8800` 这种十六进制颜色，
聊天、告示牌、书与笔、铁砧命名、物品名、成就提示全都能用。

> Chroma Text adds exact RGB hex colors to Minecraft 1.12.2 text — chat, signs, books, anvils, item names.

## 语法

颜色一律是 **6 位十六进制**（大小写均可），标记本身不计宽度、不会被折行切断。

| 写法 | 作用 | 示例 |
| --- | --- | --- |
| `&#RRGGBB` | 行内切换颜色，之后的内容都用这个颜色 | `&#ff8800橙色的字` |
| `§#RRGGBB` | 同上，`§` 写法 | `§#00ff00绿色的字` |
| `<RRGGBB>…</RRGGBB>` | 给一段文字染色，可以嵌套，闭合后恢复外层颜色 | `<ff0000>红</ff0000>白` |
| `{#RRGGBB}` | Obscure Tooltips 的既有写法（装了这个 mod 才生效） | `{#ff8800提示文字}` |
| `§x§R§R§G§G§B§B` | 生态里其他 mod / 服务器写 RGB 的方式，**只读兼容** | `§x§f§f§8§8§0§0` |
| `\&` `\§` `\<` | 转义，显示成普通字符（反斜杠不显示） | `\&#ff8800` → 显示 `&#ff8800` |

几个细节：

- `<RRGGBB>` 的闭合标签**不校验颜色是否对得上**，就是"关掉最近一个区间"，与 HexText 的行为一致。
- 没闭合的区间一直作用到本行结束。
- 孤立的 `</RRGGBB>` 按普通文字显示。
- 非法的写法（`&#ff88`、`<zzzzzz>`、`{#12345}`）原样显示，不会吞掉后面的字。
- 原版的 `§l §o §n §m §k` 照常生效；`§r` 与原版一致，回白色。

## 编辑时是"原文"

输入框、告示牌编辑界面、书与笔里，打进去的 `&#ff8800` 会**按原样显示**（你看到的就是你敲的），
光标、滚动、告示牌的 90 像素上限也都按原文计算。只有**发送 / 确定 / 签名之后**，文本才会按颜色渲染。

这是刻意设计：如果编辑时就预览颜色，标记字符会被"吃掉"，你会看不到自己输入了什么。

## 支持范围

- 聊天（含历史记录与输入框）
- 告示牌（世界内渲染与编辑）
- 书与笔 / 成书
- 铁砧命名、物品名、物品提示
- 成就、toast、F3 等原版界面
- Obscure Tooltips 的工具提示（装了才生效）

## 安装

1. 安装 [MixinBooter](https://github.com/CleanroomMC/MixinBooter)（1.12.2 上 Mixin 的运行时）
2. 把 `chromatext-x.y.z.jar` 放进 `mods/`
3. 启动游戏

服务端不需要装：颜色是在客户端渲染的，服务器看到的只是带标记的原始字符串。

## 与 Obscure Tooltips 的关系

Obscure Tooltips 的工具提示不走原版渲染路径，所以额外补了一个 mixin 来支持工具提示里的
`{#RRGGBB}` / `&#RRGGBB` / `<RRGGBB>`。

这部分是**可选**的：`build.gradle` 检测 `libs/obscure_tooltips-*.jar` 是否存在，不存在时自动跳过，
产出的 mod 只是不支持工具提示的 `{#}` 语法，其余功能不受影响。仓库里不包含这个第三方 jar。

## 构建

需要 **JDK 25** 来跑 Gradle 守护进程（RetroFuturaGradle 2.0.3 的编译目标），
以及 **Azul Zulu JDK 8** 作为编译工具链（Gradle 会自动探测/下载）。

```bash
./gradlew build
# 产物：build/libs/chromatext-<version>.jar
```

第一次构建需要下载 Minecraft / Forge / MCP 映射，比较慢（10 分钟量级）。

## 已知限制

- **双向文字**（阿拉伯语等 `bidiFlag` 为真）时退回原版渲染，标记会原样显示。
- 玩家名恰好是 `<abcdef>` 这种 6 位纯十六进制时，会被当成颜色区间。
- 关闭"聊天颜色"（`chatColours`）后，原版会剥掉 `§` 码，但本 mod 的标记仍然生效。
- 只影响客户端显示，服务器端与其他玩家看到的仍是原始字符串。

## 致谢

- [RetroFuturaGradle](https://github.com/GTNewHorizons/RetroFuturaGradle) 与 CleanroomMC 的模组模板
- [MixinBooter](https://github.com/CleanroomMC/MixinBooter)
- [HexText](https://github.com/KAMKEEL/HexText)（1.7.10）：RGB 文本格式的先行实现，本项目的语法取舍参考了它
- [Obscure Tooltips](https://www.curseforge.com/minecraft/mc-mods/obscure-tooltips)：工具提示兼容的目标

## 许可证

[MIT](LICENSE)

本项目不是 Minecraft 官方产品，与 Mojang / Microsoft 无关。
