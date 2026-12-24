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
import indi.wenyan.judou.exec_interface.handler.BinaryJavacall;
import indi.wenyan.judou.exec_interface.handler.WenyanInlineJavacall;
import indi.wenyan.judou.runtime.IGlobalResolver;
import indi.wenyan.judou.runtime.executor.BreakpointCode;
import indi.wenyan.judou.structure.ParsableType;
import indi.wenyan.judou.structure.WenyanProcessStack;
import indi.wenyan.judou.structure.WenyanResultStack;
import indi.wenyan.judou.structure.builtin_type.WenyanBuiltinFunction;
import indi.wenyan.judou.structure.builtin_type.WenyanBuiltinObject;
import indi.wenyan.judou.structure.builtin_type.WenyanBuiltinObjectType;
import lombok.Getter;
import lombok.Setter;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.IdentityHashMap;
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

    private volatile boolean willPause = false;

    // TODO: cache for attr also
    // TODO: refactor to a good places
    private final IdentityHashMap<IWenyanBytecode, IWenyanValue[]> globalCaches = new IdentityHashMap<>();

    public WenyanSwitchInlineRunner(@NotNull WenyanFrame mainRuntime, IGlobalResolver globalResolver) {
        this.globalResolver = globalResolver;
        frameManager = new FrameManagerImpl(mainRuntime);
    }

    @Override
    public int run(int step) {
        willPause = false;
        int i = 0;
        WenyanFrame runtime = null;
        IWenyanBytecode bytecode = null;
        WenyanProcessStack stack = null;
        WenyanResultStack resultStack = null;
        List<IWenyanValue> locals = null;
        List<IWenyanValue> references = null;
        IWenyanValue[] globals = null;
        int pc = 0;
        boolean reload = true;
        try {
            for (; i < step; i++) {
                if (reload) {
                    runtime = frameManager.getCurrentRuntime();
                    if (runtime == null) { // reach return of main
                        die();
                        return i;
                    }
                    bytecode = runtime.getBytecode();
                    stack = runtime.getProcessStack();
                    resultStack = runtime.getResultStack();
                    locals = runtime.getLocals();
                    references = runtime.getReferences();
                    globals = globalCaches.computeIfAbsent(bytecode, ignored -> new IWenyanValue[16]);
                    pc = runtime.getProgramCounter();
                    reload = false;
                }

                int args = bytecode.getArg(pc);
                int nextPc = pc + 1;
                boolean frameMayChange = false;

                switch (bytecode.getCodeOrdinal(pc)) {
                    case 0 -> {
                        if (!asBoolean(stack.pop())) nextPc = args;
                    }
                    case 1 -> {
                        IWenyanValue top = stack.peek();
                        assert top != null;
                        if (!asBoolean(top)) nextPc = args;
                    }
                    case 2 -> {
                        IWenyanValue top = stack.peek();
                        assert top != null;
                        if (asBoolean(top)) nextPc = args;
                    }
                    case 3 -> {
                        nextPc = args;
                        if (args >= 0 && args < bytecode.size()) {
                            int targetCode = bytecode.getCodeOrdinal(args);
                            if (targetCode == 29) {
                                nextPc = decreaseCounter(stack) ? bytecode.getArg(args) : args + 1;
                            } else if (targetCode == 28) {
                                Iterator<?> iter = stackIterator(stack);
                                if (iter.hasNext()) {
                                    IWenyanValue value = (IWenyanValue) iter.next();
                                    if (args + 1 < bytecode.size() && bytecode.getCodeOrdinal(args + 1) == 19) {
                                        runtime.setLocal(bytecode.getArg(args + 1), WenyanLeftValue.varOf(value));
                                        nextPc = args + 2;
                                    } else {
                                        stack.push(value);
                                        nextPc = args + 1;
                                    }
                                } else {
                                    stack.pop();
                                    nextPc = bytecode.getArg(args);
                                }
                            }
                        }
                    }
                    case 4 -> {
                        frameMayChange = true;
                        IWenyanValue func = stack.pop();
                        callMethod(func, null, stack, args);
                    }
                    case 5 -> {
                        frameMayChange = true;
                        IWenyanValue func = stack.pop();
                        IWenyanValue self = stack.pop();
                        callMethod(func, self, stack, args);
                    }
                    case 6 -> runCaptureFunction(runtime, stack, args);
                    case 7 -> {
                        frameMayChange = true;
                        runtime.getReturnBehavior().onReturn(this, stack.pop());
                    }
                    case 8 -> stack.push(new WenyanList());
                    case 9 -> {
                        IWenyanValue value = bytecode.getConst(args);
                        boolean fused = false;
                        if (pc + 1 < bytecode.size()) {
                            int next = pc + 1;
                            int nextCode = bytecode.getCodeOrdinal(next);
                            if (nextCode == 21) {
                                value = value.as(ParsableType.VALUES[bytecode.getArg(next)].getType());
                                stack.push(value);
                                nextPc = pc + 2;
                                fused = true;
                            } else if (nextCode == 19) {
                                runtime.setLocal(bytecode.getArg(next), WenyanLeftValue.varOf(value));
                                nextPc = pc + 2;
                                fused = true;
                            } else if (nextCode == 14) {
                                resultStack.push(value);
                                nextPc = pc + 2;
                                fused = true;
                            }
                        }
                        if (!fused) stack.push(value);
                    }
                    case 10 -> stack.pop();
                    case 11 -> stack.push(resultStack.peek());
                    case 12 -> runMoveArgs(resultStack, stack, args);
                    case 13 -> stack.push(resultStack.pop());
                    case 14 -> resultStack.push(stack.pop());
                    case 15 -> resultStack.clear();
                    case 16 -> stack.push(locals.get(args));
                    case 17 -> stack.push(references.get(args));
                    case 18 -> stack.push(loadGlobal(bytecode, globals, args));
                    case 19 -> runtime.setLocal(args, WenyanLeftValue.varOf(stack.pop()));
                    case 20 -> {
                        IWenyanValue value = stack.pop();
                        IWenyanValue variable = stack.pop();
                        setVar(variable, value);
                    }
                    case 21 -> {
                        IWenyanValue value = stack.pop();
                        IWenyanValue value1 = value.as(ParsableType.VALUES[args].getType());
                        stack.push(value1);
                    }
                    case 22 -> runGetAttributePop(stack, bytecode, args);
                    case 23 -> runGetAttributePeek(stack, bytecode, args);
                    case 24 -> runDefineAttribute(stack, bytecode, args);
                    case 25 -> runDefineStatic(stack, bytecode, args);
                    case 26 -> runDefineFunction(stack, bytecode, args);
                    case 27 -> runNewObjectType(stack);
                    case 28 -> {
                        if (runIteratorNext(stack)) {
                            nextPc = args;
                        } else if (pc + 1 < bytecode.size() && bytecode.getCodeOrdinal(pc + 1) == 19) {
                            IWenyanValue value = stack.pop();
                            runtime.setLocal(bytecode.getArg(pc + 1), WenyanLeftValue.varOf(value));
                            nextPc = pc + 2;
                        }
                    }
                    case 29 -> {
                        if (decreaseCounter(stack)) nextPc = args;
                    }
                    case 30 -> {
                        runtime.setProgramCounter(pc);
                        frameMayChange = true;
                        BreakpointCode.breakpoint(0, this);
                    }
                    case 31 -> stack.push(resultStack.pushThenPop(stack.pop()));
                    case 32 -> stack.push(resultStack.pushThenPeek(stack.pop()));
                    case 33 -> {
                        IWenyanValue variable = stack.pop();
                        IWenyanValue value = stack.pop();
                        setVar(variable, value);
                    }
                }
                pc = nextPc;

                if (frameMayChange && frameManager.getCurrentRuntime() != runtime) {
                    runtime.setProgramCounter(nextPc);
                    reload = true;
                }
                if (willPause) {
                    runtime.setProgramCounter(nextPc);
                    return i + 1;
                }
            }
            if (runtime != null) runtime.setProgramCounter(pc);
            this.yield();
            return step;
        } catch (WenyanException e) {
            if (runtime != null && frameManager.getCurrentRuntime() == runtime) {
                runtime.setProgramCounter(pc);
            }
            WenyanFrame.dieWithException(this, e);
            return i + 1; // might i here, but it's not a big deal
        } catch (RuntimeException e) { // for any other missing exceptions
            if (runtime != null && frameManager.getCurrentRuntime() == runtime) {
                runtime.setProgramCounter(pc);
            }
            WenyanFrame.dieWithException(this, new WenyanUnreachedException.WenyanUnexceptedException(e));
            return i + 1;
        }
    }

    private IWenyanValue loadGlobal(IWenyanBytecode bytecode, IWenyanValue[] cache, int index) throws WenyanException {
        // the cache is map to id table, which is density enough for globals
        if (index < cache.length) {
            IWenyanValue cached = cache[index];
            if (cached != null) {
                return cached;
            }
        }
        IWenyanValue value = globalResolver.getGlobal(bytecode.getIdentifier(index));
        if (index >= cache.length) {
            IWenyanValue[] grown = new IWenyanValue[Math.max(index + 1, cache.length << 1)];
            System.arraycopy(cache, 0, grown, 0, cache.length);
            globalCaches.put(bytecode, grown);
            cache = grown;
        }
        cache[index] = value;
        return value;
    }

    private void callMethod(IWenyanValue func, IWenyanValue self, WenyanProcessStack stack, int args) throws WenyanException {
        IWenyanFunction callable;
        IWenyanValue raw = func instanceof WenyanLeftValue left ? left.getValue() : func;

        // fast path
        if (args == 2 && raw instanceof BinaryJavacall binary) {
            IWenyanValue a = stack.pop();
            IWenyanValue b = stack.pop();
            stack.push(binary.applyBinary(a, b));
            return;
        }
        if (raw instanceof WenyanInlineJavacall(WenyanValues.BuiltinFunction function)) {
            List<IWenyanValue> argsList = new ArrayList<>(args);
            for (int i = 0; i < args; i++)
                argsList.add(stack.pop());
            stack.push(function.apply(self, argsList));
            return;
        }
        if (raw instanceof WenyanBuiltinFunction builtin && builtin.args().size() == args && self == null) {
            builtin.callFromRunner(this, stack, args);
            return;
        }

        // fallback

        // object_type
        if (func.is(IWenyanObjectType.TYPE)) {
            callable = func.as(IWenyanObjectType.TYPE);
        } else { // function
            // handleWarper self first
            // try casting to object (might be list)
            // if not, static method
            if (self == null || !self.is(IWenyanObject.TYPE)) {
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
    }

    private static void runCaptureFunction(WenyanFrame runtime, WenyanProcessStack stack, int args) throws WenyanException {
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
    }

    private static void runMoveArgs(WenyanResultStack resultStack, WenyanProcessStack stack, int args) throws WenyanException {
        // TODO: costly, consider ArrayCopy
        IWenyanValue[] moved = new IWenyanValue[args];
        for (int i = 0; i < args; i++) {
            IWenyanValue value = resultStack.pop();
            moved[i] = value;
            stack.push(value);
        }
        for (int i = 0; i < args; i++) {
            resultStack.push(moved[i]);
        }
    }

    private static void runGetAttributePop(WenyanProcessStack stack, IWenyanBytecode bytecode, int args) throws WenyanException {
        String id = bytecode.getIdentifier(args);
        IWenyanValue value = stack.pop();
        assert value != null;
        stack.push(resolveAttribute(value, id));
    }

    private static void runGetAttributePeek(WenyanProcessStack stack, IWenyanBytecode bytecode, int args) throws WenyanException {
        String id = bytecode.getIdentifier(args);
        IWenyanValue value = stack.peek();
        assert value != null;
        stack.push(resolveAttribute(value, id));
    }

    private static IWenyanValue resolveAttribute(IWenyanValue value, String id) throws WenyanException {
        if (value.is(IWenyanObjectType.TYPE)) {
            if (value instanceof IWenyanObjectType object) {
                return object.getAttribute(id);
            }
            IWenyanObjectType object = value.as(IWenyanObjectType.TYPE);
            return object.getAttribute(id);
        } else {
            if (value instanceof IWenyanObject object) {
                return object.getAttribute(id);
            }
            IWenyanObject object = value.as(IWenyanObject.TYPE);
            return object.getAttribute(id);
        }
    }

    private static void runDefineAttribute(WenyanProcessStack stack, IWenyanBytecode bytecode, int args) throws WenyanException {
        String id = bytecode.getIdentifier(args);
        WenyanBuiltinObject self = stack.pop().as(WenyanBuiltinObject.TYPE);
        IWenyanValue value = WenyanLeftValue.varOf(stack.pop());
        self.createAttribute(id, value);
    }

    private static void runDefineStatic(WenyanProcessStack stack, IWenyanBytecode bytecode, int args) throws WenyanException {
        String id = bytecode.getIdentifier(args);
        IWenyanValue value = WenyanLeftValue.varOf(stack.pop());
        IWenyanValue top = stack.peek();
        assert top != null;
        WenyanBuiltinObjectType type = top.as(WenyanBuiltinObjectType.TYPE);
        type.addStaticVariable(id, value);
    }

    private static void runDefineFunction(WenyanProcessStack stack, IWenyanBytecode bytecode, int args) throws WenyanException {
        String id = bytecode.getIdentifier(args);
        IWenyanValue value = stack.pop();
        IWenyanValue top = stack.peek();
        assert top != null;
        WenyanBuiltinObjectType type = top.as(WenyanBuiltinObjectType.TYPE);
        type.addFunction(id, value);
    }

    private static void runNewObjectType(WenyanProcessStack stack) throws WenyanException {
        var parent = stack.pop();
        IWenyanValue type;
        if (parent.is(WenyanNull.TYPE))
            type = new WenyanBuiltinObjectType(null);
        else
            type = new WenyanBuiltinObjectType(parent
                    .as(WenyanBuiltinObjectType.TYPE));
        stack.push(type);
    }

    private static Iterator<?> stackIterator(WenyanProcessStack stack) throws WenyanException {
        IWenyanValue top = stack.peek();
        assert top != null;
        if (top instanceof WenyanList.WenyanIterator iterator) {
            return iterator.value();
        }
        return top.as(WenyanList.WenyanIterator.TYPE).value();
    }

    private static boolean runIteratorNext(WenyanProcessStack stack) throws WenyanException {
        Iterator<?> iter = stackIterator(stack);
        if (iter.hasNext()) {
            IWenyanValue value = (IWenyanValue) iter.next();
            stack.push(value);
            return false;
        } else {
            stack.pop();
            return true;
        }
    }

    private static boolean decreaseCounter(WenyanProcessStack stack) throws WenyanException {
        IWenyanValue value = stack.pop();
        long num = asLong(value);
        if (num > 0) {
            IWenyanValue value1 = WenyanValues.of(num - 1);
            stack.push(value1);
            return false;
        } else {
            return true;
        }
    }

    private static void setVar(IWenyanValue variable, IWenyanValue value) throws WenyanException {
        if (variable instanceof WenyanLeftValue lv) {
            lv.setValue(value);
        } else
            throw new WenyanException(JudouExceptionText.SetValueToNonLeftValue.string());
    }

    private static boolean asBoolean(IWenyanValue value) throws WenyanException {
        if (value instanceof WenyanBoolean bool) {
            return bool.value();
        }
        if (value instanceof WenyanLeftValue left) {
            IWenyanValue inner = left.getValue();
            if (inner instanceof WenyanBoolean bool) {
                return bool.value();
            }
        }
        return value.as(WenyanBoolean.TYPE).value();
    }

    private static long asLong(IWenyanValue value) throws WenyanException {
        if (value instanceof WenyanInteger integer) {
            return integer.value();
        }
        if (value instanceof WenyanLeftValue left) {
            IWenyanValue inner = left.getValue();
            if (inner instanceof WenyanInteger integer) {
                return integer.value();
            }
        }
        return value.as(WenyanInteger.TYPE).value();
    }

    @Override
    public void pause() {
        willPause = true;
    }
}
