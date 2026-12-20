package indi.wenyan.judou.compiler;

interface IOptimizationPass {
    void run(WenyanCompileBytecode bytecode);
}
