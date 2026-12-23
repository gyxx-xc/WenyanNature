package indi.wenyan.judou.compiler.optimizer;

import indi.wenyan.judou.compiler.WenyanCompileBytecode;

interface IOptimizationPass {
    void run(WenyanCompileBytecode bytecode);
}
