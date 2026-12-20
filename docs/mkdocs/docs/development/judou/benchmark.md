# 性能基准报告：remote vs current

> 测试日期：2026-12-20
>
> 结论先行：当前 HEAD 相对 `origin/feature/26.1-port` 的 5 个 benchmark 中位耗时下降约 15.5%～27.9%，五项合计单轮耗时从 11.60s 降到 8.88s，整体快约 23.5%（约 1.31x）。但当前 HEAD 原样存在编译期 bug，5 个 benchmark 中有 3 个会编译崩溃，性能数据是在临时副本加了一行 guard 后测得的。

## 测试版本

| 名称 | 提交 | 说明 |
| --- | --- | --- |
| remote | `ba72f929` | `origin/feature/26.1-port`，6 个提交前 |
| attr | `8a0083af` | 属性解析三个提交之后 |
| opt | `623a5bb5` | 运行时优化提交之后（此时优化器还是空实现） |
| current | `664e80b8` | 当前 HEAD，包含 peephole pass |

## 测试方法

- JDK 25、Gradle 9.3.1，同一容器内串行执行。
- 使用 `judou/src/test/java/indi/wenyan/judou/runtime/function_impl/RunnerBenchmarkTest.java` 中的 Dhrystone、Whetstone、FFT、Mandelbrot、N-Queens 五个文言程序。
- 每个 benchmark：2 轮 warmup + 8 轮计时；每个版本跑 3 次独立 JVM，共 24 轮计时。
- 依赖、构建和临时改动都在 `/tmp` 的隔离副本中完成，仓库工作区未修改。
- remote、attr、opt 三个旧快照原本没有新版 benchmark，测试时把当前 HEAD 的 benchmark 测试文件复制了进去，保证五个文言程序一致。
- 由于当前 HEAD 有编译 bug，下文 `current*` 表示在临时副本的 `PeepholeRule.REMOVE_FORWARD_JMP` 开头补上 `instruction.code.code() != WenyanCodes.JMP` 判断之后的结果。FFT 和 Mandelbrot 在补丁前后生成结果一致，说明这行判断没有改变这两个程序的性能。

## remote vs current

`current*` 表示加临时 JMP 判断之后的结果。降幅按中位数计算，正数表示更快。

| 基准 | remote 中位 (ms) | remote 均值±sd | current* 中位 (ms) | current* 均值±sd | 中位降幅 | 均值降幅 | 执行步数变化 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Dhrystone | 1878.39 | 1849.23±99.47 | 1487.78 | 1491.16±14.34 | 20.8% | 19.4% | -1.75% |
| Whetstone | 1832.37 | 1832.36±26.35 | 1357.42 | 1351.18±27.83 | 25.9% | 26.3% | -11.11% |
| FFT | 2144.57 | 2154.80±67.37 | 1556.38 | 1554.03±30.03 | 27.4% | 27.9% | -8.87% |
| Mandelbrot | 3054.37 | 3072.43±49.46 | 2203.60 | 2196.14±28.80 | 27.9% | 28.5% | -10.48% |
| N-Queens | 2689.95 | 2698.83±31.98 | 2273.75 | 2271.88±37.00 | 15.5% | 15.8% | ≈0 |

执行步数是各版本稳定复现的字节码步数。current 相比 opt 减少了 Dhrystone 1.75%、Whetstone 11.11%、FFT 8.87%、Mandelbrot 10.48%，N-Queens 几乎不变，和 peephole 的融合规则吻合。

五项单轮耗时合计：

| 版本 | 合计中位耗时 (ms) |
| --- | ---: |
| remote | 11600 |
| current* | 8879 |

## 分阶段归因

表中为各版本的中位耗时，百分比表示相邻阶段相对前一个版本变快。

| 基准 | remote | attr | opt | current* | remote→attr | attr→opt | opt→current |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Dhrystone | 1878.39 | 1873.69 | 1512.67 | 1487.78 | +0.3% | +19.3% | +1.6% |
| Whetstone | 1832.37 | 1801.10 | 1638.20 | 1357.42 | +1.7% | +9.0% | +17.1% |
| FFT | 2144.57 | 2143.18 | 1733.12 | 1556.38 | +0.1% | +19.1% | +10.2% |
| Mandelbrot | 3054.37 | 3099.44 | 2531.64 | 2203.60 | -1.5% | +18.3% | +13.0% |
| N-Queens | 2689.95 | 2673.99 | 2239.28 | 2273.75 | +0.6% | +16.3% | -1.5%（波动） |

### attr 阶段：基本中性

`68a935b1`、`d38575f4`、`8a0083af` 把属性解析换成了基于开放寻址表的 `FastAttrResolver`，但这些 benchmark 的热点主要是局部变量和算术运算，属性查找不是主要开销。

- 相对 remote 只有约 0～2% 的变化。
- Mandelbrot 中位数高 1.5%，但在 24 轮下 CV 约 1.6%～1.8%，均值口径仅差 0.2%，更像噪声。
- 没有测出确定的负优化，也没有测出明确收益。

### opt 阶段：当前最大的性能收益

`623a5bb5` 中新增的 `WenyanOptimizer` 此时还是空实现，优化器没有实际改动字节码，所以这一阶段的收益全部来自运行时优化：

- `IWenyanValue` 的算术快路径：去掉每次都计算更宽类型和双方转换的开销。
- `WenyanProcessStack`：用数组栈替换 `ArrayDeque`。
- `WenyanSwitchInlineRunner` 热路径重构：缓存过程栈、拆分调用和属性访问方法、减少重复查询。

这一阶段相对 attr 稳定提升 9%～19%。

### current 阶段：peephole 的收益与边界

`664e80b8` 新增的 peephole pass 会：

- 删除指向下一条指令的向前 JMP。
- 把 `PEEK_ANS_N 1` 归一化为 `PEEK_ANS`。
- 融合 `PUSH_ANS` + `POP_ANS` / `PEEK_ANS`。
- 重排 `PUSH_ANS` + `LOAD` + `PEEK_ANS` + `SET_VAR` 为 `PUSH_ANS_PEEK` + `LOAD` + `SET_VAR_REV`。

结果：

- Whetstone、FFT、Mandelbrot 再提升 10%～17%。
- Dhrystone 约 2%。
- N-Queens 步数几乎不变，中位耗时反而高 1.5%，但 CV 约 1.5%，应视为无收益而不是确定回退。它的热点指令大概率不在当前四条规则覆盖范围内。

## 波动情况

每个版本三次独立 JVM 的 8 轮均值（单位 ms）：

| 基准 | remote | attr | opt | current* |
| --- | --- | --- | --- | --- |
| Dhrystone | 1930.8 / 1895.9 / 1721.0 | 1896.0 / 1878.8 / 1854.3 | 1682.3 / 1496.7 / 1502.6 | 1504.8 / 1476.5 / 1492.2 |
| Whetstone | 1832.2 / 1853.5 / 1811.4 | 1809.1 / 1749.5 / 1810.3 | 1666.2 / 1629.3 / 1633.3 | 1318.0 / 1355.1 / 1380.5 |
| FFT | 2230.1 / 2136.5 / 2097.8 | 2168.5 / 2132.9 / 2140.7 | 1772.0 / 1731.8 / 1715.9 | 1583.1 / 1523.0 / 1556.0 |
| Mandelbrot | 3134.7 / 3042.8 / 3039.7 | 3117.4 / 3109.9 / 3007.6 | 2624.1 / 2487.3 / 2536.9 | 2219.7 / 2206.4 / 2162.3 |
| N-Queens | 2702.2 / 2695.3 / 2699.0 | 2665.1 / 2666.7 / 2714.7 | 2298.7 / 2229.5 / 2236.1 | 2301.7 / 2227.7 / 2286.2 |

remote 和 opt 的 Dhrystone 都出现过约 11%～12% 的一次性偏离，current 的 Whetstone 三次之间也有约 5% 的波动。因此结论主要看 24 轮中位数，不建议根据单次结果下判断。

## 当前 HEAD 的编译 bug

不加临时补丁直接运行当前 HEAD 的 `RunnerBenchmarkTest`：

- Dhrystone、Whetstone、N-Queens 在 `new WenyanCompiler().compile(code)` 阶段抛 `IndexOutOfBoundsException`。
- 只有 FFT、Mandelbrot 能出时间。
- 崩点在 `PeepholePass.labelTarget`：`nextSurviving` 会拿任意指令调用 `PeepholeRule.REMOVE_FORWARD_JMP`，但该规则默认当前指令一定是 JMP，直接把 `arg` 当标签下标。
- 更危险的是：如果非 JMP 指令的 `arg` 恰好落在标签表范围内，并且对应目标等于 `current + 1`，规则会把这条非 JMP 指令当成向前跳转删除，产生静默的错误字节码，而不只是异常。

临时修复方式是在 `PeepholeRule.REMOVE_FORWARD_JMP` 开头加：

```java
if (instruction.code.code() != WenyanCodes.JMP)
    return -1;
```

或者在 `nextSurviving` 调用该规则前先判断指令类型。修完后建议补一个非 JMP 指令 `arg` 超出标签表范围的回归测试，以及一个 `arg` 命中 `current + 1` 时不能被误删的测试。

## 其他观察

- 没测到优化器带来的编译时间退化。各 benchmark 编译耗时在毫秒到十几毫秒量级；Dhrystone 首次约 0.17s，主要是类加载。
- 在修复上述编译 bug 之前，当前 HEAD 不能算“整体更快”，因为部分真实程序会编译失败；修复后 net 收益明确。
