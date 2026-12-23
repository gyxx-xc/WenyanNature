package indi.wenyan.judou.compiler;

import indi.wenyan.judou.api.compile.IWenyanBytecode;
import indi.wenyan.judou.api.values.IWenyanValue;
import indi.wenyan.judou.runtime.executor.WenyanCodes;

import java.util.ArrayList;
import java.util.List;

/// Post-processes compiled bytecode into its immutable form.
public class WenyanBytecodePostProcessor {
    /// Resolves labels and builds an immutable bytecode.
    public static IWenyanBytecode toImmutable(WenyanCompileBytecode bytecode) {
        List<WenyanCompileBytecode.Code> resolved = new ArrayList<>();
        List<Integer> labelTable = bytecode.getLabelTable();
        for (WenyanCompileBytecode.Code code : bytecode.getBytecode()) {
            resolved.add(switch (code.code()) {
                case JMP, BRANCH_FALSE, BRANCH_TRUE, BRANCH_POP_FALSE, FOR_ITER, FOR_NUM ->
                        new WenyanCompileBytecode.Code(code.code(), labelTable.get(code.arg()));
                default -> code;
            });
        }

        return new WenyanImmutableBytecode(
                resolved.size(),
                resolved.stream().map(WenyanCompileBytecode.Code::code).mapToInt(WenyanCodes::ordinal).toArray(),
                resolved.stream().mapToInt(WenyanCompileBytecode.Code::arg).toArray(),
                bytecode.getConstTable().toArray(new IWenyanValue[0]),
                bytecode.getIdentifierTable().toArray(new String[0]),
                bytecode.getCapturedValues(),
                bytecode.getDebugTable(),
                bytecode.getSourceCode()
        );
    }
}
