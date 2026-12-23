# 性能基准报告：remote vs current

> 测试日期：2026-12-23
>
> 结论先行：当前 `HEAD @ 249bf3e9` 相对 `origin/feature/26.1-port @ ba72f929`，按执行步数加权的 time per instruction 从 **11.926 ns/step 降到 7.017 ns/step，下降约 41.2%**；执行步数减少约 9.8%，五项合计总耗时从 60.93s 降到 32.34s，下降约 46.9%。

## 测试版本

| 名称 | 提交 | 说明 |
| --- | --- | --- |
| remote | `ba72f929` | `origin/feature/26.1-port`，基线 |
| attr | `8a0083af` | 属性解析重构三个提交之后 |
| opt | `623a5bb5` | 运行时优化提交之后（此时优化器还是空实现） |
| peephole | `8ae8bc94` | 加入 peephole pass |
| int_fast | `c42fea71` | 整数引入 long 快速路径 |
| ring_stack | `393ff46c` | 结果栈改为环形缓冲区并优化函数调用 |
| post | `64cabe52` | 提取字节码后处理并调整优化器调用时机 |
| binary_op | `5cc21a15` | 二元操作符改为枚举与专用处理器 |
| head | `249bf3e9` | 当前 HEAD，优化 switch inline |

## 测试方法

- 不使用 JDK/gradlew 直接执行；构建和测试通过 IntelliJ MCP（intellij-index）完成，同一容器内串行执行。
- 基准程序：Dhrystone、Whetstone、FFT、Mandelbrot、N-Queens 五个文言程序，与 `PerInstructionBenchmarkTest` 中一致。
- 每个阶段：2 轮 warmup + 5 轮计时，使用同一 JVM。
- time per instruction = 计时总时间 / runner 实际执行的字节码步数。
- 各阶段切换 git 提交后使用同一份基准测试文件，保证程序与计时口径一致。
- `c42fea71` 到 `5cc21a15` 之间的源码在 `WenyanSwitchInlineRunner.runCounter` 中存在 `int num = value.as(...).value()` 的 long→int 编译错误；测试这些阶段时临时改为 `long num`。当前 HEAD 已改为 `asLong`，无需补丁。

## remote vs current

| 基准 | remote ns/step | current ns/step | 每指令耗时下降 | 执行步数变化 | 总耗时下降 |
| --- | ---: | ---: | ---: | ---: | ---: |
| Dhrystone | 11.944 | 7.800 | 34.7% | -12.8% | 43.1% |
| Whetstone | 10.632 | 6.294 | 40.8% | -13.9% | 49.0% |
| FFT | 12.869 | 7.174 | 44.3% | -10.6% | 50.1% |
| Mandelbrot | 11.875 | 6.612 | 44.3% | -10.5% | 50.2% |
| N-Queens | 12.235 | 7.370 | 39.8% | -3.1% | 41.6% |
| **按步数加权合计** | **11.926** | **7.017** | **41.2%** | **-9.8%** | **46.9%** |

合计执行步数 5,108,928,185 → 4,609,471,570；五项各 5 轮合计耗时 60,927.3 ms → 32,343.3 ms。

## 逐阶段消融

表中为各阶段执行时间 / 执行步数得到的 ns/step。

| 阶段 | commit | Dhry | Whet | FFT | Mandel | NQueens | 结论 |
| --- | --- | ---: | ---: | ---: | ---: | ---: | --- |
| remote | `ba72f929` | 11.944 | 10.632 | 12.869 | 11.875 | 12.235 | 基线 |
| attr | `8a0083af` | 12.627 | 10.340 | 12.489 | 11.344 | 12.097 | 基本中性，差异在噪声范围内 |
| opt | `623a5bb5` | 9.599 | 9.501 | 10.112 | 9.993 | 10.320 | 运行时优化；每指令约快 17%～20% |
| peephole | `8ae8bc94` | 9.950 | 9.083 | 9.820 | 9.337 | 10.520 | 步数减少 1.75%～11.1%，单条指令耗时互有升降 |
| int_fast | `c42fea71` | 9.116 | 8.478 | 9.366 | 9.061 | 9.803 | 整数 long 快速路径，收益明显 |
| ring_stack | `393ff46c` | 8.701 | 8.452 | 9.124 | 9.130 | 9.654 | 小幅收益，部分基准步数也下降 |
| post | `64cabe52` | 8.715 | 8.246 | 9.338 | 9.012 | 9.747 | 基本无变化，符合纯重构 |
| binary_op | `5cc21a15` | 8.957 | 8.485 | 9.515 | 9.501 | 9.866 | 测得约 2%～5% 回退，可能是分发开销或噪声 |
| head | `249bf3e9` | 7.800 | 6.294 | 7.174 | 6.612 | 7.370 | 优化 switch inline，单阶段收益最大 |

### 分阶段说明

- **attr 阶段**：属性解析换成开放寻址表，但这些基准的热点主要是局部变量、算术运算和循环，收益基本落在噪声内。
- **opt 阶段**：`WenyanOptimizer` 此时还是空实现，这一阶段的收益都来自运行时：算术快路径、数组栈替换 `ArrayDeque`、switch inline runner 热路径重构等。
- **peephole 阶段**：删除/融合指令后执行步数明显下降，但融合后的单条指令更重，因此 ns/step 不是所有基准都下降；最终看总耗时是净收益。
- **int_fast 阶段**：`WenyanInteger` 使用 long 快路径，整数运算密集的基准每指令耗时明显下降。
- **ring_stack 阶段**：结果栈环形缓冲和函数调用路径优化带来额外收益，Dhrystone、N-Queens 步数也略有减少。
- **post 阶段**：只是重构后处理与优化器调用时机，性能基本不变。
- **binary_op 阶段**：单独看略慢，但可能受单 JVM 噪声影响，不宜据此下强结论。
- **head 阶段**：switch inline 再次大幅降低每指令耗时，是当前 HEAD 相对上一个阶段的主要收益来源。

## 波动与限制

- 每个阶段只跑了 1 个 JVM、5 轮计时；阶段之间 1%～5% 的差异可能包含噪声，但 40% 左右的主结论远大于噪声。
- 根项目全量构建还存在与性能无关的编译错误：`RunnerBlockEntity` 访问了非 public 的 `WenyanFrame.getProgramCounter()`；`judou` 模块测试可以正常编译运行。
- 当前 HEAD 的 `PeepholeRule.REMOVE_FORWARD_JMP` 已经包含非 JMP 指令的 guard，旧报告中的编译崩溃问题不再存在。
