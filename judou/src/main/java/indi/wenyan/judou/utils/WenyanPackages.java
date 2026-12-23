package indi.wenyan.judou.utils;

import indi.wenyan.judou.api.language.JudouExceptionText;
import indi.wenyan.judou.api.language.Symbol;
import indi.wenyan.judou.api.utils.WenyanPackageBuilder;
import indi.wenyan.judou.api.values.IWenyanValue;
import indi.wenyan.judou.api.values.WenyanLeftValue;
import indi.wenyan.judou.api.values.WenyanNull;
import indi.wenyan.judou.api.values.exception.WenyanException;
import indi.wenyan.judou.api.values.primitive.WenyanBoolean;
import indi.wenyan.judou.api.values.primitive.WenyanList;
import indi.wenyan.judou.exec_interface.handler.AwaitCallHandler;
import indi.wenyan.judou.structure.builtin_type.WenyanBuiltinAsyncFunction;
import indi.wenyan.judou.structure.builtin_type.WenyanBuiltinFunction;
import lombok.Getter;

import java.util.List;
import java.util.Map;

public enum WenyanPackages {
    ;

    @Getter(lazy = true)
    private static final Map<String, IWenyanValue> WenyanBasicPackage = WenyanPackageBuilder.create()
            .function(Symbol.PLUS_ID, BuiltinBinaryOp.ADD.handler())
            .function(Symbol.SUB_ID, BuiltinBinaryOp.SUB.handler())
            .function(Symbol.MUL_ID, BuiltinBinaryOp.MUL.handler())
            .function(Symbol.DIV_ID, BuiltinBinaryOp.DIV.handler())

            .function(Symbol.NOT_ID, (IWenyanValue _, List<IWenyanValue> args) ->
                    args.getFirst().as(WenyanBoolean.TYPE).not())

            .function(Symbol.CONCAT_ID, (IWenyanValue _, List<IWenyanValue> args) -> {
                if (args.size() <= 1)
                    throw new WenyanException.WenyanVarException(JudouExceptionText.ArgsNumWrongRange.string(2, 256, args.size()));
                WenyanList value = args.getFirst().as(WenyanList.TYPE);
                for (IWenyanValue v : args.subList(1, args.size())) {
                    List.copyOf(v.as(WenyanList.TYPE).value()).stream().map(WenyanLeftValue::varOf).forEach(value::add);
                }
                return value;
            })
            .function(Symbol.LIST_ADD_ID, (IWenyanValue _, List<IWenyanValue> args) -> {
                if (args.size() <= 1)
                    throw new WenyanException.WenyanVarException(JudouExceptionText.ArgsNumWrongRange.string(2, 256, args.size()));
                WenyanList value = args.getFirst().as(WenyanList.TYPE);
                args.subList(1, args.size()).forEach((v) -> value.add(WenyanLeftValue.varOf(v)));
                return value;
            })

            // 模, 且, 或
            .function(Symbol.MOD_ID, BuiltinBinaryOp.MOD.handler())
            .function(Symbol.AND_ID, BuiltinBinaryOp.AND.handler())
            .function(Symbol.OR_ID, BuiltinBinaryOp.OR.handler())

            .function(Symbol.NEQ_ID, BuiltinBinaryOp.NEQ.handler())
            .function(Symbol.LESS_EQUAL_ID, BuiltinBinaryOp.LEQ.handler())
            .function(Symbol.GREAT_EQUAL_ID, BuiltinBinaryOp.GEQ.handler())
            .function(Symbol.EQ_ID, BuiltinBinaryOp.EQ.handler())
            .function(Symbol.GRATER_ID, BuiltinBinaryOp.GT.handler())
            .function(Symbol.LESSER_ID, BuiltinBinaryOp.LT.handler())

            .function(Symbol.AWAIT_ID, AwaitCallHandler.INSTANCE)
            .function(Symbol.CREATE_ASYNC_ID, (_, args) -> new WenyanBuiltinAsyncFunction(args.getFirst().as(WenyanBuiltinFunction.TYPE)))

            .function(Symbol.EMPTY_ID, (IWenyanValue _, List<IWenyanValue> _) -> WenyanNull.NULL)
            .build();
}
