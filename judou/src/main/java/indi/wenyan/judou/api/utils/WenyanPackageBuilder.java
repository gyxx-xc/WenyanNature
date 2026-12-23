package indi.wenyan.judou.api.utils;

import indi.wenyan.judou.api.exec.structure.WenyanMetadata;
import indi.wenyan.judou.api.values.IWenyanObjectType;
import indi.wenyan.judou.api.values.IWenyanValue;
import indi.wenyan.judou.api.values.exception.WenyanException;
import indi.wenyan.judou.api.values.primitive.WenyanDouble;
import indi.wenyan.judou.api.values.primitive.WenyanInteger;
import indi.wenyan.judou.exec_interface.handler.BinaryJavacall;
import indi.wenyan.judou.exec_interface.handler.IJavacallHandler;
import indi.wenyan.judou.exec_interface.handler.WenyanInlineJavacall;
import lombok.Getter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/// Builder for creating WenyanPackage values
@SuppressWarnings("unused")
public final class WenyanPackageBuilder {
    /// Map of variables to include in the package
    private final Map<String, IWenyanValue> variables = new HashMap<>();

    @Getter
    private final MetadataBuilder<WenyanPackageBuilder> metadataBuilder = new MetadataBuilder<>(this);

    public WenyanPackageBuilder meta(WenyanMetadata metadata) {
        return metadataBuilder.meta(metadata);
    }

    public WenyanPackageBuilder description(String description) {
        return metadataBuilder.description(description);
    }

    /// Creates a new package builder
    ///
    /// @return A new package builder instance
    public static WenyanPackageBuilder create() {
        return new WenyanPackageBuilder();
    }

    /// Builds the package
    ///
    /// @return The built package
    public Map<String, IWenyanValue> build() {
        return variables;
    }

    private void putConvertedValue(String name, IWenyanValue value) {
        UtilManager.getConfig().symbolConversion()
                .names(name, ChineseUtils.toSimplifiedVar(name))
                .forEach(symbol -> {
                    metadataBuilder.withCurrentMetadata(symbol);
                    variables.put(symbol, value);
                });
        metadataBuilder.flush();
    }

    /// Adds a constant to the package
    ///
    /// @param name  Name of the constant
    /// @param value Value of the constant
    /// @return This builder
    public WenyanPackageBuilder constant(String name, IWenyanValue value) {
        putConvertedValue(name, value);
        return this;
    }

    /// Adds a function that operates on doubles
    ///
    /// @param name     Function name
    /// @param function The function implementation
    /// @return This builder
    public WenyanPackageBuilder
    doubleFunction(String name, ThrowFunction<List<Double>, Double> function) {
        return function(name, (_, args) -> {
            List<Double> newArgs = new ArrayList<>();
            for (IWenyanValue arg : args) {
                newArgs.add(arg.as(WenyanDouble.TYPE).value());
            }
            return WenyanValues.of(function.apply(newArgs).doubleValue());
        });
    }

    /// Adds a function that operates on integers
    ///
    /// @param name     Function name
    /// @param function The function implementation
    /// @return This builder
    public WenyanPackageBuilder
    longFunction(String name, ThrowFunction<List<Long>, Long> function) {
        return function(name, (_, args) -> {
            List<Long> newArgs = new ArrayList<>();
            for (IWenyanValue arg : args) {
                newArgs.add(arg.as(WenyanInteger.TYPE).value());
            }
            return WenyanValues.of(function.apply(newArgs).longValue());
        });
    }

    /// Adds a builtin function to the package
    ///
    /// @param name     Function name
    /// @param function The function implementation
    /// @return This builder
    public WenyanPackageBuilder function(String name, BinaryJavacall function) {
        putConvertedValue(name, function);
        return this;
    }

    public WenyanPackageBuilder function(String name, WenyanValues.BuiltinFunction function) {
        return function(name, new WenyanInlineJavacall(function));
    }

    /// Adds the same function under multiple names
    ///
    /// @param name     Array of function names
    /// @param function The function implementation
    /// @return This builder
    public WenyanPackageBuilder function(String[] name, WenyanValues.BuiltinFunction function) {
        for (String n : name) {
            function(n, function);
        }
        return this;
    }

    /// Adds a Java-implemented function with argument type constraints
    ///
    /// @param name     Function name
    /// @param javacall The handler implementation
    /// @return This builder
    public WenyanPackageBuilder function(String name, IJavacallHandler javacall) {
        putConvertedValue(name, javacall);
        return this;
    }

    /// Adds an object type to the package
    ///
    /// @param name       Object name
    /// @param objectType The object type implementation
    /// @return This builder
    public WenyanPackageBuilder object(String name, IWenyanObjectType objectType) {
        putConvertedValue(name, objectType);
        return this;
    }

    @FunctionalInterface
    public interface ThrowFunction<A, B> {
        B apply(A a) throws WenyanException;
    }

}
