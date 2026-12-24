package indi.wenyan.judou.compiler.optimizer;

import indi.wenyan.judou.api.compile.IWenyanBytecode;
import indi.wenyan.judou.compiler.WenyanBytecodePostProcessor;
import indi.wenyan.judou.compiler.WenyanCompileBytecode;
import indi.wenyan.judou.runtime.executor.WenyanCodes;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class WenyanOptimizerTest {
    @Test
    void doesNotFuseWhenSecondInstructionIsLabelTarget() {
        WenyanCompileBytecode bytecode = new WenyanCompileBytecode("");
        bytecode.add(WenyanCodes.PUSH_ANS, 0);
        int label = bytecode.getNewLabel();
        bytecode.setLabel(label, 1);
        bytecode.add(WenyanCodes.POP_ANS, 0);

        new WenyanOptimizer().optimize(bytecode);

        List<WenyanCompileBytecode.Code> instructions = bytecode.getBytecode();
        assertEquals(2, instructions.size());
        assertEquals(WenyanCodes.PUSH_ANS, instructions.get(0).code());
        assertEquals(WenyanCodes.POP_ANS, instructions.get(1).code());
        assertEquals(1, bytecode.getLabelTable().get(label));
    }

    @Test
    void rewritesInstructionsLabelsAndContexts() {
        WenyanCompileBytecode bytecode = new WenyanCompileBytecode("source");
        int nextLabel = bytecode.getNewLabel();
        int deletedJmpLabel = bytecode.getNewLabel();
        bytecode.setLabel(nextLabel, 5);
        bytecode.setLabel(deletedJmpLabel, 4);
        bytecode.addContext(1, 1, 0, 5, 0, 1);
        bytecode.addContext(2, 2, 5, 7, 1, 2);

        bytecode.add(WenyanCodes.PUSH_ANS, 0);
        bytecode.add(WenyanCodes.LOAD, 0);
        bytecode.add(WenyanCodes.PEEK_ANS_N, 1);
        bytecode.add(WenyanCodes.SET_VAR, 0);
        bytecode.add(WenyanCodes.JMP, nextLabel);
        bytecode.add(WenyanCodes.PUSH_ANS, 0);
        bytecode.add(WenyanCodes.POP_ANS, 0);
        bytecode.add(WenyanCodes.PEEK_ANS_N, 1);

        new WenyanOptimizer().optimize(bytecode);

        assertEquals(List.of(
                new WenyanCompileBytecode.Code(WenyanCodes.PUSH_ANS_PEEK, 0),
                new WenyanCompileBytecode.Code(WenyanCodes.LOAD, 0),
                new WenyanCompileBytecode.Code(WenyanCodes.SET_VAR_REV, 0),
                new WenyanCompileBytecode.Code(WenyanCodes.PUSH_ANS_POP, 0),
                new WenyanCompileBytecode.Code(WenyanCodes.PEEK_ANS, 0)
        ), bytecode.getBytecode());
        assertEquals(3, bytecode.getLabelTable().get(nextLabel));
        assertEquals(3, bytecode.getLabelTable().get(deletedJmpLabel));

        IWenyanBytecode immutable = WenyanBytecodePostProcessor.toImmutable(bytecode);
        assertEquals(new IWenyanBytecode.Context(1, 1, 0, 3, 0, 1), immutable.getContext(0));
        assertEquals(new IWenyanBytecode.Context(1, 1, 0, 3, 0, 1), immutable.getContext(2));
        assertEquals(new IWenyanBytecode.Context(2, 2, 3, 4, 1, 2), immutable.getContext(3));
        assertNull(immutable.getContext(4));
    }
}
