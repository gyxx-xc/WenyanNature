package indi.wenyan.judou.compiler;

import org.jetbrains.annotations.NotNull;

import java.util.List;

public final class WenyanOptimizer {
    private final List<IOptimizationPass> passes = List.of(new PeepholePass());

    /// Optimizes the given bytecode in place.
    ///
    /// @param bytecode The bytecode to optimize
    public void optimize(@NotNull WenyanCompileBytecode bytecode) {
        for (IOptimizationPass pass : passes) {
            pass.run(bytecode);
        }
    }
}
