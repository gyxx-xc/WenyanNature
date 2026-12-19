package indi.wenyan.judou.api.values;

import indi.wenyan.judou.api.WenyanType;
import indi.wenyan.judou.api.language.JudouExceptionText;
import indi.wenyan.judou.api.language.JudouTypeText;
import indi.wenyan.judou.api.utils.FastAttrResolver;
import indi.wenyan.judou.api.values.exception.WenyanException;
import indi.wenyan.judou.runtime.IGlobalResolver;

import java.util.Map;

/// Represents a package (collection of variables/functions) in Wenyan
///
/// @param variables Map of variable names to values
public record WenyanPackage(FastAttrResolver variables) implements IWenyanObject, IGlobalResolver {
    /// Type descriptor for packages
    public static final WenyanType<WenyanPackage> TYPE = new WenyanType<>(JudouTypeText.Package.string(), WenyanPackage.class);

    public static WenyanPackage of(Map<String, IWenyanValue> variables) {
        return new WenyanPackage(FastAttrResolver.of(variables));
    }

    @Override
    public IWenyanValue getGlobal(String name) throws WenyanException {
        return getAttribute(name);
    }

    @Override
    public IWenyanValue getAttribute(String name) throws WenyanException {
        var value = variables.get(name);
        if (value == null)
            throw new WenyanException(JudouExceptionText.NoAttribute.string(name));
        return value;
    }

    @Override
    public WenyanType<?> type() {
        return TYPE;
    }
}
