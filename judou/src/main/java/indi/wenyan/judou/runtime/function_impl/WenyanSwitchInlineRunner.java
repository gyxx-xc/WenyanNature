package indi.wenyan.judou.runtime.function_impl;

import indi.wenyan.judou.api.compile.IWenyanBytecode;
import indi.wenyan.judou.api.language.JudouExceptionText;
import indi.wenyan.judou.api.runtime.IWenyanRunner;
import indi.wenyan.judou.api.runtime.IWenyanScheduler;
import indi.wenyan.judou.api.utils.WenyanValues;
import indi.wenyan.judou.api.values.*;
import indi.wenyan.judou.api.values.exception.WenyanException;
import indi.wenyan.judou.api.values.exception.WenyanUnreachedException;
import indi.wenyan.judou.api.values.primitive.WenyanBoolean;
import indi.wenyan.judou.api.values.primitive.WenyanInteger;
import indi.wenyan.judou.api.values.primitive.WenyanList;
import indi.wenyan.judou.runtime.IGlobalResolver;
import indi.wenyan.judou.runtime.executor.BreakpointCode;
import indi.wenyan.judou.structure.ParsableType;
import indi.wenyan.judou.structure.builtin_type.WenyanBuiltinFunction;
import indi.wenyan.judou.structure.builtin_type.WenyanBuiltinObject;
import indi.wenyan.judou.structure.builtin_type.WenyanBuiltinObjectType;
import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/// Represents a thread of execution in a Wenyan program.
/// Manages its execution state and runtime stack.
public class WenyanSwitchInlineRunner<T extends IWenyanScheduler.IWenyanThread> implements IWenyanRunner, IThreadHolder<T> {
    @Getter
    @Setter
    private T thread;

    @Getter private final IGlobalResolver globalResolver;
    @Getter private final FrameManagerImpl frameManager;

    private boolean willPause = false;

    public WenyanSwitchInlineRunner(@NotNull WenyanFrame mainRuntime, IGlobalResolver globalResolver) {
        this.globalResolver = globalResolver;
        frameManager = new FrameManagerImpl(mainRuntime);
    }

    @Override
    public int run(int step) {
        willPause = false;
        boolean pcFlag = false;
        int i = 0;
        try {
            for (; i < step; i++) {
                WenyanFrame runtime = getFrameManager().getCurrentRuntime();
                if (runtime == null) { // reach return of main
                    die();
                    return i;
                }

                IWenyanBytecode bytecode = runtime.getBytecode();
                int programCounter = runtime.getProgramCounter();
                int args = bytecode.getArg(programCounter);
                WenyanProcessStack stack = runtime.getProcessStack();

                switch (bytecode.getCodeOrdinal(programCounter)) {
                    case 0 -> {
                        boolean value = stack.pop().as(WenyanBoolean.TYPE).value();
                        if (!value) {
                            runtime.setProgramCounter(args);
                            pcFlag = true;
                        }
                    }
                    case 1 -> {
                        IWenyanValue top = stack.peek();
                        assert top != null;
                        boolean value = top.as(WenyanBoolean.TYPE).value();
                        if (!value) {
                            runtime.setProgramCounter(args);
                            pcFlag = true;
                        }
                    }
                    case 2 -> {
                        IWenyanValue top = stack.peek();
                        assert top != null;
                        boolean value = top.as(WenyanBoolean.TYPE).value();
                        if (value) {
                            runtime.setProgramCounter(args);
                            pcFlag = true;
                        }
                    }
                    case 3 -> {
                        runtime.setProgramCounter(args);
                        pcFlag = true;
                    }
                    case 4 -> pcFlag = runCall(stack, args);
                    case 5 -> pcFlag = runMethodCall(stack, args);
                    case 6 -> pcFlag = runCaptureFunction(runtime, stack, args);
                    case 7 -> runtime.getReturnBehavior().onReturn(this, stack.pop());
                    case 8 -> stack.push(new WenyanList());
                    case 9 -> stack.push(bytecode.getConst(args));
                    case 10 -> stack.pop();
                    case 11 -> stack.push(runtime.getResultStack().peek());
                    case 12 -> pcFlag = runMoveArgs(runtime, stack, args);
                    case 13 -> stack.push(runtime.getResultStack().pop());
                    case 14 -> runtime.getResultStack().push(stack.pop());
                    case 15 -> runtime.getResultStack().clear();
                    case 16 -> stack.push(runtime.getLocals().get(args));
                    case 17 -> stack.push(runtime.getReferences().get(args));
                    case 18 -> {
                        String id = bytecode.getIdentifier(args);
                        stack.push(getGlobalResolver().getGlobal(id));
                    }
                    case 19 -> runtime.setLocal(args, WenyanLeftValue.varOf(stack.pop()));
                    case 20 -> {
                        IWenyanValue value = stack.pop();
                        IWenyanValue variable = stack.pop();
                        if (variable instanceof WenyanLeftValue lv) {
                            lv.setValue(value);
                        } else
                            throw new WenyanException(JudouExceptionText.SetValueToNonLeftValue.string());
                    }
                    case 21 -> {
                        IWenyanValue value = stack.pop();
                        IWenyanValue value1 = value.as(ParsableType.values()[args].getType());
                        stack.push(value1);
                    }
                    case 22 -> pcFlag = runGetAttributePop(stack, bytecode, args);
                    case 23 -> pcFlag = runGetAttributePeek(stack, bytecode, args);
                    case 24 -> pcFlag = runDefineAttribute(stack, bytecode, args);
                    case 25 -> pcFlag = runDefineStatic(stack, bytecode, args);
                    case 26 -> pcFlag = runDefineFunction(stack, bytecode, args);
                    case 27 -> pcFlag = runNewObjectType(stack);
                    case 28 -> pcFlag = runIteratorNext(runtime, stack, args);
                    case 29 -> pcFlag = runCounter(runtime, stack, args);
                    case 30 -> BreakpointCode.breakpoint(0, this);
                    case 31 -> {
                        IWenyanValue value = stack.pop();
                        if (value != WenyanNull.NULL) {
                            stack.push(value);
                        } else {
                            stack.push(runtime.getResultStack().pop());
                        }
                    }
                    case 32 -> {
                        IWenyanValue value = stack.pop();
                        if (value != WenyanNull.NULL) {
                            runtime.getResultStack().push(value);
                            stack.push(value);
                        } else {
                            stack.push(runtime.getResultStack().peek());
                        }
                    }
                    case 33 -> {
                        IWenyanValue variable = stack.pop();
                        IWenyanValue value = stack.pop();
                        if (variable instanceof WenyanLeftValue lv) {
                            lv.setValue(value);
                        } else
                            throw new WenyanException(JudouExceptionText.SetValueToNonLeftValue.string());
                    }
                }

                if (!pcFlag)
                    runtime.setProgramCounter(programCounter + 1);
                pcFlag = false;

                if (willPause) return i + 1;
            }
            this.yield();
            return step;
        } catch (WenyanException e) {
            WenyanFrame.dieWithException(this, e);
            return i + 1; // might i here, but it's not a big deal
        } catch (RuntimeException e) { // for any other missing exceptions
            WenyanFrame.dieWithException(this, new WenyanUnreachedException.WenyanUnexceptedException(e));
            return i + 1;
        }
    }

    private boolean runCall(WenyanProcessStack stack, int args) throws WenyanException {
        IWenyanValue func = stack.pop();
        IWenyanFunction callable;

        // object_type
        if (func.is(IWenyanObjectType.TYPE)) {
            callable = func.as(IWenyanObjectType.TYPE);
        } else { // function
            // handleWarper self first
            callable = func.as(IWenyanFunction.TYPE);
        }

        List<IWenyanValue> argsList = new ArrayList<>(args);
        for (int i = 0; i < args; i++)
            argsList.add(stack.pop());

        // NOTE: must make the callF at end, because it may block thread
        //   which is a fake block, it will still run the rest command before blocked
        //   it will only block the next WenyanCode being executed
        callable.callWithReturn(null, this, argsList, stack::push);
        return false;
    }

    private boolean runMethodCall(WenyanProcessStack stack, int args) throws WenyanException {
        IWenyanValue func = stack.pop();
        IWenyanValue self = stack.pop();
        IWenyanFunction callable;

        // object_type
        if (func.is(IWenyanObjectType.TYPE)) {
            callable = func.as(IWenyanObjectType.TYPE);
        } else { // function
            // handleWarper self first
            // try casting to object (might be list)
            // if not, static method
            if (!self.is(IWenyanObject.TYPE)) {
                self = null;
            }
            callable = func.as(IWenyanFunction.TYPE);
        }

        List<IWenyanValue> argsList = new ArrayList<>(args);
        for (int i = 0; i < args; i++)
            argsList.add(stack.pop());

        // NOTE: must make the callF at end, because it may block thread
        //   which is a fake block, it will still run the rest command before blocked
        //   it will only block the next WenyanCode being executed
        callable.callWithReturn(self, this, argsList, stack::push);
        return false;
    }

    private static boolean runCaptureFunction(WenyanFrame runtime, WenyanProcessStack stack, int args) throws WenyanException {
        WenyanBuiltinFunction func = stack.pop().as(WenyanBuiltinFunction.TYPE);
        var capturedValues = func.bytecode().getCapturedValues();
        var newFunc = new WenyanBuiltinFunction(func.bytecode(), func.args(), new ArrayList<>(capturedValues.size()));
        List<IWenyanValue> locals = runtime.getLocals();
        List<IWenyanValue> references = runtime.getReferences();
        for (var v : capturedValues) {
            IWenyanValue captured;
            if (v.fromLocal()) {
                if (v.index() == args) captured = newFunc; // recursive call
                else captured = locals.get(v.index());
            } else {
                captured = references.get(v.index());
            }
            newFunc.refs().add(captured);
        }
        stack.push(newFunc);
        return false;
    }

    private static boolean runMoveArgs(WenyanFrame runtime, WenyanProcessStack stack, int args) throws WenyanException {
        // TODO: costly, consider ArrayCopy
        WenyanResultStack resultStack = runtime.getResultStack();
        List<IWenyanValue> list = new ArrayList<>(args);
        for (int i = 0; i < args; i++) {
            IWenyanValue value = resultStack.pop();
            list.add(value);
            stack.push(value);
        }
        for (var value : list) {
            resultStack.push(value);
        }
        return false;
    }

    private static boolean runGetAttributePop(WenyanProcessStack stack, IWenyanBytecode bytecode, int args) throws WenyanException {
        String id = bytecode.getIdentifier(args);
        IWenyanValue value = stack.pop();
        assert value != null;
        stack.push(resolveAttribute(value, id));
        return false;
    }

    private static boolean runGetAttributePeek(WenyanProcessStack stack, IWenyanBytecode bytecode, int args) throws WenyanException {
        String id = bytecode.getIdentifier(args);
        IWenyanValue value = stack.peek();
        assert value != null;
        stack.push(resolveAttribute(value, id));
        return false;
    }

    private static IWenyanValue resolveAttribute(IWenyanValue value, String id) throws WenyanException {
        if (value.is(IWenyanObjectType.TYPE)) {
            IWenyanObjectType object = value.as(IWenyanObjectType.TYPE);
            return object.getAttribute(id);
        } else {
            IWenyanObject object = value.as(IWenyanObject.TYPE);
            return object.getAttribute(id);
        }
    }

    private static boolean runDefineAttribute(WenyanProcessStack stack, IWenyanBytecode bytecode, int args) throws WenyanException {
        String id = bytecode.getIdentifier(args);
        WenyanBuiltinObject self = stack.pop().as(WenyanBuiltinObject.TYPE);
        IWenyanValue value = WenyanLeftValue.varOf(stack.pop());
        self.createAttribute(id, value);
        return false;
    }

    private static boolean runDefineStatic(WenyanProcessStack stack, IWenyanBytecode bytecode, int args) throws WenyanException {
        String id = bytecode.getIdentifier(args);
        IWenyanValue value = WenyanLeftValue.varOf(stack.pop());
        IWenyanValue top = stack.peek();
        assert top != null;
        WenyanBuiltinObjectType type = top.as(WenyanBuiltinObjectType.TYPE);
        type.addStaticVariable(id, value);
        return false;
    }

    private static boolean runDefineFunction(WenyanProcessStack stack, IWenyanBytecode bytecode, int args) throws WenyanException {
        String id = bytecode.getIdentifier(args);
        IWenyanValue value = stack.pop();
        IWenyanValue top = stack.peek();
        assert top != null;
        WenyanBuiltinObjectType type = top.as(WenyanBuiltinObjectType.TYPE);
        type.addFunction(id, value);
        return false;
    }

    private static boolean runNewObjectType(WenyanProcessStack stack) throws WenyanException {
        var parent = stack.pop();
        IWenyanValue type;
        if (parent.is(WenyanNull.TYPE))
            type = new WenyanBuiltinObjectType(null);
        else
            type = new WenyanBuiltinObjectType(parent
                    .as(WenyanBuiltinObjectType.TYPE));
        stack.push(type);
        return false;
    }

    private static boolean runIteratorNext(WenyanFrame runtime, WenyanProcessStack stack, int args) throws WenyanException {
        IWenyanValue top = stack.peek();
        assert top != null;
        Iterator<?> iter = top.as(WenyanList.WenyanIterator.TYPE).value();
        if (iter.hasNext()) {
            IWenyanValue value = (IWenyanValue) iter.next();
            stack.push(value);
            return false;
        } else {
            stack.pop();
            runtime.setProgramCounter(args);
            return true;
        }
    }

    private static boolean runCounter(WenyanFrame runtime, WenyanProcessStack stack, int args) throws WenyanException {
        IWenyanValue value = stack.pop();
        int num = value.as(WenyanInteger.TYPE).value();
        if (num > 0) {
            IWenyanValue value1 = WenyanValues.of((long) num - 1);
            stack.push(value1);
            return false;
        } else {
            runtime.setProgramCounter(args);
            return true;
        }
    }

    @Override
    public void pause() {
        willPause = true;
    }
}
