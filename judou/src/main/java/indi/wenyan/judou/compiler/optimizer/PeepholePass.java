package indi.wenyan.judou.compiler.optimizer;

import indi.wenyan.judou.api.compile.IWenyanBytecode;
import indi.wenyan.judou.compiler.WenyanCompileBytecode;
import indi.wenyan.judou.runtime.executor.WenyanCodes;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

final class PeepholePass implements IOptimizationPass, IRuleContext {
    private List<WenyanCompileBytecode.Code> oldCode;
    private List<Integer> oldLabelTargets;
    private List<IWenyanBytecode.Context> oldDebug;
    private List<OldInstruction> old;
    private List<NewInstruction> output;
    private EnumMap<WenyanCodes, List<PeepholeRule>> rulesByStartCode;

    @Override
    public void run(WenyanCompileBytecode bytecode) {
        capture(bytecode);
        rulesByStartCode = new EnumMap<>(WenyanCodes.class);
        for (PeepholeRule rule : PeepholeRule.values()) {
            rulesByStartCode.computeIfAbsent(rule.startCode, ignored -> new ArrayList<>()).add(rule);
        }
        scan();
        writeTo(bytecode);
    }

    private void capture(WenyanCompileBytecode bytecode) {
        oldCode = new ArrayList<>(bytecode.getBytecode());
        oldLabelTargets = new ArrayList<>(bytecode.getLabelTable());
        oldDebug = new ArrayList<>(bytecode.getDebugTable());
        old = new ArrayList<>(oldCode.size());
        for (WenyanCompileBytecode.Code code : oldCode) {
            old.add(new OldInstruction(code, null));
        }
        for (IWenyanBytecode.Context context : oldDebug) {
            int start = Math.max(0, context.bytecodeStart());
            int end = Math.min(old.size(), context.bytecodeEnd());
            for (int i = start; i < end; i++) {
                OldInstruction instruction = old.get(i);
                if (instruction.context == null) {
                    instruction.context = context;
                }
            }
        }
        output = new ArrayList<>();
        for (int target : oldLabelTargets) {
            if (target >= 0 && target < old.size()) {
                old.get(target).jumpTarget = true;
            }
        }
        for (OldInstruction instruction : old) {
            if (isJumpCode(instruction.code.code())) {
                int target = labelTarget(instruction.code.arg());
                if (target >= 0 && target < old.size()) {
                    old.get(target).jumpTarget = true;
                }
            }
        }
    }

    private static boolean isJumpCode(WenyanCodes code) {
        return switch (code) {
            case JMP, BRANCH_FALSE, BRANCH_TRUE, BRANCH_POP_FALSE, FOR_ITER, FOR_NUM -> true;
            default -> false;
        };
    }

    private void scan() {
        int i = 0;
        while (i < old.size()) {
            if (old.get(i).deleted) {
                i++;
                continue;
            }
            List<PeepholeRule> rules = rulesByStartCode.get(old.get(i).code.code());
            if (rules == null || rules.isEmpty()) {
                keep(i);
                i++;
                continue;
            }
            int consumed = -1;
            for (PeepholeRule rule : rules) {
                consumed = rule.apply(this, i);
                if (consumed >= 0) {
                    break;
                }
            }
            if (consumed >= 0) {
                i = consumed + 1;
            } else {
                keep(i);
                i++;
            }
        }
    }

    private void keep(int i) {
        OldInstruction instruction = old.get(i);
        write(instruction.code, instruction.context, instruction);
    }

    @Override
    public int size() {
        return old.size();
    }

    @Override
    public OldInstruction instruction(int oldIndex) {
        return old.get(oldIndex);
    }

    @Override
    public int labelTarget(int labelIndex) {
        return oldLabelTargets.get(labelIndex);
    }

    @Override
    public int nextSurviving(int start) {
        int p = start;
        while (p < old.size()) {
            if (old.get(p).deleted) {
                p++;
                continue;
            }
            int result = PeepholeRule.REMOVE_FORWARD_JMP.apply(this, p);
            if (result >= 0) {
                p = result + 1;
                continue;
            }
            return p;
        }
        return old.size();
    }

    @Override
    public boolean isJumpTarget(int oldIndex) {
        return old.get(oldIndex).jumpTarget;
    }

    @Override
    public WenyanCodes effectiveCode(int oldIndex) {
        WenyanCompileBytecode.Code code = old.get(oldIndex).code;
        if (code.code() == WenyanCodes.PEEK_ANS_N && code.arg() == 1) {
            return WenyanCodes.PEEK_ANS;
        }
        return code.code();
    }

    @Override
    public void markJumpTarget(int oldIndex) {
        old.get(oldIndex).jumpTarget = true;
    }

    @Override
    public void write(@Nullable WenyanCompileBytecode.Code code,
                      @Nullable IWenyanBytecode.Context context,
                      OldInstruction... oldInstructions) {
        if (code == null) {
            for (OldInstruction instruction : oldInstructions) {
                instruction.deleted = true;
            }
            return;
        }
        NewInstruction newInstruction = new NewInstruction(code, context, output.size());
        output.add(newInstruction);
        for (OldInstruction instruction : oldInstructions) {
            instruction.result = newInstruction;
        }
    }

    private void writeTo(WenyanCompileBytecode bytecode) {
        NewInstruction next = null;
        for (int i = old.size() - 1; i >= 0; i--) {
            OldInstruction instruction = old.get(i);
            if (instruction.deleted) {
                instruction.result = next;
            }
            next = instruction.result;
        }

        bytecode.getBytecode().clear();
        for (NewInstruction instruction : output) {
            bytecode.getBytecode().add(instruction.code());
        }

        for (int label = 0; label < oldLabelTargets.size(); label++) {
            int target = oldLabelTargets.get(label);
            int newTarget;
            if (target == old.size()) {
                newTarget = output.size();
            } else {
                NewInstruction result = old.get(target).result;
                newTarget = result == null ? output.size() : result.position();
            }
            bytecode.setLabel(label, newTarget);
        }

        List<IWenyanBytecode.Context> newDebug = new ArrayList<>();
        int i = 0;
        while (i < output.size()) {
            IWenyanBytecode.Context context = output.get(i).context();
            if (context == null) {
                i++;
                continue;
            }
            int start = i;
            int end = i + 1;
            while (end < output.size() && output.get(end).context() == context) {
                end++;
            }
            newDebug.add(new IWenyanBytecode.Context(
                    context.line(), context.column(),
                    start, end,
                    context.contentStart(), context.contentEnd()));
            i = end;
        }
        bytecode.getDebugTable().clear();
        bytecode.getDebugTable().addAll(newDebug);
    }
}
