package indi.wenyan.judou.compiler.optimizer;

import indi.wenyan.judou.api.compile.IWenyanBytecode;
import indi.wenyan.judou.compiler.WenyanCompileBytecode;
import indi.wenyan.judou.runtime.executor.WenyanCodes;

enum PeepholeRule {
    REMOVE_FORWARD_JMP(WenyanCodes.JMP) {
        @Override
        int apply(IRuleContext context, int current) {
            IRuleContext.OldInstruction instruction = context.instruction(current);
            if (instruction.code.code() != WenyanCodes.JMP
                    || context.labelTarget(instruction.code.arg()) != current + 1) {
                return -1;
            }
            context.write(null, null, instruction);
            if (context.isJumpTarget(current) && current + 1 < context.size()) {
                context.markJumpTarget(current + 1);
            }
            return current;
        }
    },
    NORMALIZE_PEEK_ANS(WenyanCodes.PEEK_ANS_N) {
        @Override
        int apply(IRuleContext context, int current) {
            IRuleContext.OldInstruction instruction = context.instruction(current);
            if (instruction.code.code() != WenyanCodes.PEEK_ANS_N || instruction.code.arg() != 1) {
                return -1;
            }
            context.write(new WenyanCompileBytecode.Code(WenyanCodes.PEEK_ANS, 0),
                    instruction.context, instruction);
            return current;
        }
    },
    FUSE_PUSH_ANS(WenyanCodes.PUSH_ANS) {
        @Override
        int apply(IRuleContext context, int current) {
            int second = context.nextSurviving(current + 1);
            if (second >= context.size() || context.isJumpTarget(second)) {
                return -1;
            }
            WenyanCodes fused = switch (context.effectiveCode(second)) {
                case POP_ANS -> WenyanCodes.PUSH_ANS_POP;
                case PEEK_ANS -> WenyanCodes.PUSH_ANS_PEEK;
                default -> null;
            };
            if (fused == null) {
                return -1;
            }
            IRuleContext.OldInstruction firstInstruction = context.instruction(current);
            IRuleContext.OldInstruction secondInstruction = context.instruction(second);
            IWenyanBytecode.Context debug = secondInstruction.context != null
                    ? secondInstruction.context
                    : firstInstruction.context;
            context.write(new WenyanCompileBytecode.Code(fused, 0), debug,
                    firstInstruction, secondInstruction);
            return second;
        }
    },
    REORDER_PUSH_LOAD_PEEK_SET_VAR(WenyanCodes.PUSH_ANS) {
        @Override
        int apply(IRuleContext context, int current) {
            int p1 = context.nextSurviving(current + 1);
            if (p1 >= context.size() || context.isJumpTarget(p1)) {
                return -1;
            }
            IRuleContext.OldInstruction instruction1 = context.instruction(p1);
            if (instruction1.code.code() != WenyanCodes.LOAD
                    && instruction1.code.code() != WenyanCodes.LOAD_REF) {
                return -1;
            }
            int p2 = context.nextSurviving(p1 + 1);
            if (p2 >= context.size() || context.isJumpTarget(p2)
                    || context.effectiveCode(p2) != WenyanCodes.PEEK_ANS) {
                return -1;
            }
            int p3 = context.nextSurviving(p2 + 1);
            if (p3 >= context.size() || context.isJumpTarget(p3)) {
                return -1;
            }
            IRuleContext.OldInstruction instruction3 = context.instruction(p3);
            if (instruction3.code.code() != WenyanCodes.SET_VAR) {
                return -1;
            }
            IRuleContext.OldInstruction currentInstruction = context.instruction(current);
            IRuleContext.OldInstruction instruction2 = context.instruction(p2);
            context.write(new WenyanCompileBytecode.Code(WenyanCodes.PUSH_ANS_PEEK, 0),
                    instruction2.context, currentInstruction, instruction2);
            context.write(instruction1.code, instruction1.context, instruction1);
            context.write(new WenyanCompileBytecode.Code(WenyanCodes.SET_VAR_REV, 0),
                    instruction3.context, instruction3);
            return p3;
        }
    };

    final WenyanCodes startCode;

    PeepholeRule(WenyanCodes startCode) {
        this.startCode = startCode;
    }

    abstract int apply(IRuleContext context, int current);
}
