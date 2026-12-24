package indi.wenyan.judou.compiler.optimizer;

import indi.wenyan.judou.api.compile.IWenyanBytecode;
import indi.wenyan.judou.compiler.WenyanCompileBytecode;
import indi.wenyan.judou.runtime.executor.WenyanCodes;
import org.jetbrains.annotations.Nullable;

interface IRuleContext {
    int size();

    OldInstruction instruction(int oldIndex);

    int labelTarget(int labelIndex);

    int nextSurviving(int start);

    boolean isJumpTarget(int oldIndex);

    WenyanCodes effectiveCode(int oldIndex);

    void markJumpTarget(int oldIndex);

    void write(@Nullable WenyanCompileBytecode.Code code,
               @Nullable IWenyanBytecode.Context context,
               OldInstruction... oldInstructions);

    final class OldInstruction {
        final WenyanCompileBytecode.Code code;
        @Nullable IWenyanBytecode.Context context;
        boolean jumpTarget;
        boolean deleted;
        @Nullable NewInstruction result;

        OldInstruction(WenyanCompileBytecode.Code code, @Nullable IWenyanBytecode.Context context) {
            this.code = code;
            this.context = context;
        }
    }

    record NewInstruction(WenyanCompileBytecode.Code code,
                          @Nullable IWenyanBytecode.Context context,
                          int position) {
    }
}
