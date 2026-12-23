package indi.wenyan.interpreter_impl;

import indi.wenyan.content.block.runner.RunnerBlockEntity;
import indi.wenyan.interpreter_impl.value.WenyanBlockRunnerValue;
import indi.wenyan.judou.api.compile.WenyanCompiler;
import indi.wenyan.judou.api.exec.IRequestCallHandler;
import indi.wenyan.judou.api.exec.request.IBaseHandleableRequest;
import indi.wenyan.judou.api.exec.request.IHandleableRequest;
import indi.wenyan.judou.api.exec.structure.IHandleContext;
import indi.wenyan.judou.api.language.JudouExceptionText;
import indi.wenyan.judou.api.runtime.IWenyanRunner;
import indi.wenyan.judou.api.utils.FastAttrResolver;
import indi.wenyan.judou.api.values.IWenyanValue;
import indi.wenyan.judou.api.values.WenyanPackage;
import indi.wenyan.judou.api.values.exception.WenyanException;
import indi.wenyan.judou.api.values.primitive.WenyanString;
import indi.wenyan.judou.runtime.function_impl.WenyanFrame;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.Accessors;
import lombok.experimental.FieldDefaults;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

@Accessors(fluent = true)
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public final class ImportRequest implements IBaseHandleableRequest {
    @Getter
    IWenyanRunner thread;
    ImportFunction getPackage;
    String packageName;
    Consumer<IWenyanValue> onReturn;

    public ImportRequest(IWenyanRunner thread, ImportFunction getPackage, List<IWenyanValue> args, Consumer<IWenyanValue> onReturn) throws WenyanException {
        this.thread = thread;
        this.getPackage = getPackage;
        if (args.size() != 1) {
            throw new WenyanException(JudouExceptionText.ArgsNumWrong.string(1, args.size()));
        }
        this.packageName = args.getFirst().as(WenyanString.TYPE).value();
        this.onReturn = onReturn;
    }

    @Override
    public boolean handle(IHandleContext context) throws WenyanException {
        switch (getPackage.getPackage(context, packageName)) {
            case IWenyanPackageable.Package(Map<String, IWenyanValue> wenyanPackage) -> {
                onReturn.accept(WenyanPackage.of(wenyanPackage));
                thread().unblock();
                return true;
            }
            case IWenyanPackageable.Code(String code) -> {
                var bytecode = new WenyanCompiler().compile(code);
                List<String> exportedIdentifier = bytecode.exportedValues();
                WenyanFrame returnRuntime = thread.getCurrentRuntime();
                thread().getFrameManager().call(new WenyanFrame(bytecode.bytecode(), Collections.emptyList(), returnRuntime,
                        (runner, _) -> {
                            int exportSize = exportedIdentifier.size();
                            Map<String, IWenyanValue> result = new HashMap<>(exportSize);
                            WenyanFrame currentRuntime = runner.getCurrentRuntime();
                            for (int i = 0; i < exportSize; i++) {
                                result.put(exportedIdentifier.get(i), currentRuntime.getLocals().get(i));
                            }
                            runner.getFrameManager().ret();
                            onReturn.accept(WenyanPackage.of(result));
                        }));
                thread().unblock();
                return true;
            }
            case IWenyanPackageable.Executor(RunnerBlockEntity entity, boolean globalPos) -> {
                var bytecode = new WenyanCompiler().compile(entity.getCode());
                List<String> exportedIdentifier = bytecode.exportedValues();
                entity.newThread(new WenyanFrame(bytecode.bytecode(), Collections.emptyList(), null,
                        (runner, _) -> {
                            int exportSize = exportedIdentifier.size();
                            Map<String, IWenyanValue> result = new HashMap<>(exportSize);
                            WenyanFrame currentRuntime = runner.getCurrentRuntime();
                            for (int i = 0; i < exportSize; i++) {
                                result.put(exportedIdentifier.get(i), currentRuntime.getLocals().get(i));
                            }
                            runner.getFrameManager().ret();
                            onReturn.accept(new WenyanBlockRunnerValue(entity,
                                    FastAttrResolver.of(result), globalPos));
                            thread().unblock();
                        }));

                return true;
            }
        }
    }

    public static IRequestCallHandler handlerOf(ImportFunction getPackage) {
        return new Handler(getPackage);
    }

    @FunctionalInterface
    public interface ImportFunction {
        /// Retrieves a package by its name.
        ///
        /// @param context     the handling context, used to manage execution state
        /// @param packageName the name of the package to retrieve
        /// @return the requested package
        /// @throws WenyanException if the package cannot be found or accessed
        IWenyanPackageable getPackage(IHandleContext context, String packageName) throws WenyanException;
    }

    private record Handler(ImportFunction getPackage) implements IRequestCallHandler {
        @Override
        public IHandleableRequest newRequest(IWenyanRunner thread, IWenyanValue self, List<IWenyanValue> args, Consumer<IWenyanValue> onReturn) throws WenyanException {
            return new ImportRequest(thread, getPackage, args, onReturn);
        }
    }

    public sealed interface IWenyanPackageable {
        record Code(String code) implements IWenyanPackageable {
        }

        record Package(Map<String, IWenyanValue> wenyanPackage) implements IWenyanPackageable {
        }

        record Executor(RunnerBlockEntity entity, boolean globalPos) implements IWenyanPackageable {
        }
    }
}
