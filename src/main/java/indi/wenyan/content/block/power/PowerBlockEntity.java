package indi.wenyan.content.block.power;

import indi.wenyan.content.block.additional_module.AbstractModuleEntity;
import indi.wenyan.interpreter_impl.HandlerPackageBuilder;
import indi.wenyan.interpreter_impl.WenyanSymbol;
import indi.wenyan.judou.api.exec.structure.RawHandlerPackage;
import indi.wenyan.judou.api.utils.WenyanValues;
import indi.wenyan.judou.api.values.exception.WenyanException;
import indi.wenyan.judou.api.values.exception.WenyanUnreachedException;
import indi.wenyan.judou.api.values.primitive.WenyanInteger;
import indi.wenyan.setup.config.WenyanConfig;
import indi.wenyan.setup.definitions.WenyanBlocks;
import lombok.Getter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class PowerBlockEntity extends AbstractModuleEntity {
    public static final int LARGE_PRIME = 1000000009;

    private final int powerDuration = WenyanConfig.getPowerDuration();
    private final AtomicInteger power = new AtomicInteger(0);
    private final SecureRandom random;

    public final List<Integer> generatedPower = new ArrayList<>(
            Collections.nCopies(powerDuration, 0)
    );
    private int lastPower = 0;

    // in book: 意底*意底*...(天机) = 若干*数极 + 天意
    // a ^ b = ans mod p
    private int a;
    private int b;
    private int ans;

    @Getter
    private final boolean strong = false;

    @Getter
    public String basePackageName = WenyanSymbol.POWER;

    @Getter
    public RawHandlerPackage execPackage = HandlerPackageBuilder.create()
            .nativeVariables(builder -> builder
                    .longFunction(WenyanSymbol.POWER_BASE, _ -> (long) a)
                    .longFunction(WenyanSymbol.POWER_MOD, _ -> (long) LARGE_PRIME)
                    .longFunction(WenyanSymbol.POWER_UP, _ -> (long) (strong ? 0 : b))
                    .longFunction(WenyanSymbol.POWER_ANS, _ -> (long) (strong ? ans : 0))
                    .function(WenyanSymbol.PRINT, (_, args) -> {
                        int result = strong ? b : ans;
                        resetState();
                        if (args.getFirst().as(WenyanInteger.TYPE).value() == result) {
                            power.incrementAndGet();
                            return WenyanValues.of(true);
                        } else {
                            return WenyanValues.of(false);
                        }
                    })
            )
            .build();

    public PowerBlockEntity(BlockPos pos, BlockState blockState) {
        super(WenyanBlocks.POWER_BLOCK_ENTITY.get(), pos, blockState);
        try {
            random = SecureRandom.getInstanceStrong();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Please report an issue to your Java platform as no strong SecureRandom implementation");
        }
        resetState();
    }

    @Override
    public void tick(@NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState state) {
        if (!level.isClientSide()) {
            int firstPower = generatedPower.removeFirst();
            int lPower = power.addAndGet(-firstPower);
            generatedPower.addLast(lPower - lastPower + firstPower);
            lastPower = lPower;
        }
    }

    private void resetState() {
        a = random.nextInt(2, LARGE_PRIME);
        b = random.nextInt(LARGE_PRIME);
        ans = fastPower(a, b);
    }

    // 快速幂
    private int fastPower(int a, int b) {
        long result = 1;
        long a1 = a;
        while (b > 0) {
            if ((b & 1) == 1) {
                result = (result * a1) % LARGE_PRIME;
            }
            a1 = (a1 * a1) % LARGE_PRIME;
            b >>= 1;
        }
        return Math.toIntExact(result);
    }

    // get the required power, and return the actual acquired power, not thread safe
    public int require(int acquire) throws WenyanException {
        if (acquire < 0)
            throw new WenyanUnreachedException();

        int got = 0;
        for (int i = 0; i < generatedPower.size(); i++) {
            int currentPower = generatedPower.get(i);
            int acquirePower = Math.min(currentPower, acquire);
            got += acquirePower;
            generatedPower.set(i, currentPower - acquirePower);
        }
        power.addAndGet(-got);
        lastPower -= got;
        return got;
    }
}
