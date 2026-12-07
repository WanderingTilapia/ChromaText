# libs

这个目录用来放**编译期**需要的第三方 mod jar，仓库里不会提交它们。

## Obscure Tooltips（可选）

如果想让工具提示也支持 `{#RRGGBB}` 写法，需要把 Obscure Tooltips 的 1.12.2 版本放进这里：

```
libs/obscure_tooltips-forge-1.12.2-3.10.2.jar
```

下载地址：<https://www.curseforge.com/minecraft/mc-mods/obscure-tooltips>

**没有这个 jar 也能正常构建**：`build.gradle` 会检测文件是否存在，不存在时跳过
`src/ot` 这一份源码，产出的 mod 只是不支持 Obscure Tooltips 的 `{#}` 语法，
其余功能（原版聊天、告示牌、书、铁砧等）完全不受影响。
