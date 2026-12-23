package indi.wenyan.judou.utils;

import indi.wenyan.judou.api.language.Symbol;
import indi.wenyan.judou.api.utils.WenyanValues;
import indi.wenyan.judou.api.values.IWenyanValue;
import indi.wenyan.judou.api.values.exception.WenyanException;
import indi.wenyan.judou.api.values.primitive.WenyanBoolean;
import indi.wenyan.judou.exec_interface.handler.BinaryJavacall;

/// Standard binary operators. The symbol is the canonical global function name
/// used by the language's key-function syntax.
public enum BuiltinBinaryOp {
    ADD(Symbol.PLUS_ID, true),
    SUB(Symbol.SUB_ID, true),
    MUL(Symbol.MUL_ID, true),
    DIV(Symbol.DIV_ID, true),
    MOD(Symbol.MOD_ID, true),
    EQ(Symbol.EQ_ID, false),
    NEQ(Symbol.NEQ_ID, false),
    LEQ(Symbol.LESS_EQUAL_ID, false),
    GEQ(Symbol.GREAT_EQUAL_ID, false),
    GT(Symbol.GRATER_ID, false),
    LT(Symbol.LESSER_ID, false),
    AND(Symbol.AND_ID, false),
    OR(Symbol.OR_ID, false);

    private final String symbol;
    private final boolean reduce;
    private final BinaryJavacall handler;

    BuiltinBinaryOp(String symbol, boolean reduce) {
        this.symbol = symbol;
        this.reduce = reduce;
        this.handler = new BinaryJavacall(this);
    }

    public String symbol() {
        return symbol;
    }

    public boolean reduce() {
        return reduce;
    }

    public BinaryJavacall handler() {
        return handler;
    }

    public IWenyanValue apply(IWenyanValue a, IWenyanValue b) throws WenyanException {
        return switch (this) {
            case ADD -> IWenyanValue.add(a, b);
            case SUB -> IWenyanValue.sub(a, b);
            case MUL -> IWenyanValue.mul(a, b);
            case DIV -> IWenyanValue.div(a, b);
            case MOD -> IWenyanValue.mod(a, b);
            case EQ -> WenyanValues.of(IWenyanValue.equals(a, b));
            case NEQ -> WenyanValues.of(!IWenyanValue.equals(a, b));
            case LEQ -> WenyanValues.of(IWenyanValue.compareTo(a, b) <= 0);
            case GEQ -> WenyanValues.of(IWenyanValue.compareTo(a, b) >= 0);
            case GT -> WenyanValues.of(IWenyanValue.compareTo(a, b) > 0);
            case LT -> WenyanValues.of(IWenyanValue.compareTo(a, b) < 0);
            case AND -> {
                boolean left = a.as(WenyanBoolean.TYPE).value();
                boolean right = b.as(WenyanBoolean.TYPE).value();
                yield WenyanValues.of(left && right);
            }
            case OR -> {
                boolean left = a.as(WenyanBoolean.TYPE).value();
                boolean right = b.as(WenyanBoolean.TYPE).value();
                yield WenyanValues.of(left || right);
            }
        };
    }
}
