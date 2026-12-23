package indi.wenyan.judou.api.exec.structure;

import indi.wenyan.judou.api.values.IWenyanValue;
import indi.wenyan.judou.api.values.WenyanPackage;
import indi.wenyan.judou.utils.WenyanPackages;

import java.util.HashMap;
import java.util.Map;

/// Interface representing a platform that can execute Wenyan code and send
/// execute command to Wenyan devices
public interface IWenyanPlatform extends IExecReceiver {
    /// Initializes the platform environment for the Wenyan runtime
    static Map<String, IWenyanValue> initEnvironment() {
        return new HashMap<>(WenyanPackages.getWenyanBasicPackage());
    }

    String getPlatformName();

    void handleError(String error);
}
