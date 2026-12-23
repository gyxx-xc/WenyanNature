package indi.wenyan.content.block.additional_module.builtin;

import com.mojang.serialization.MapCodec;
import indi.wenyan.content.block.AbstractFuluBlock;
import indi.wenyan.interpreter_impl.HandlerPackageBuilder;
import indi.wenyan.interpreter_impl.WenyanSymbol;
import indi.wenyan.judou.api.exec.structure.RawHandlerPackage;
import indi.wenyan.setup.language.FunctionMetaText;
import lombok.Getter;
import org.jetbrains.annotations.NotNull;

public class BitModuleBlock extends AbstractFuluBlock {
    public static final String ID = "bit_module_block";

    public static final MapCodec<BitModuleBlock> CODEC = simpleCodec(BitModuleBlock::new);
    @Getter(lazy = true)
    @SuppressWarnings("UnnecessaryBoxing") // better performance
    private static final RawHandlerPackage execPackage = HandlerPackageBuilder.create()
            .nativeVariables(builder -> builder
                    .description(FunctionMetaText.BitModuleLeftShift.string())
                    .longFunction(WenyanSymbol.BitModule$leftShift, args -> Long.valueOf(args.getFirst() << args.get(1)))
                    .description(FunctionMetaText.BitModuleRightShift.string())
                    .longFunction(WenyanSymbol.BitModule$rightShift, args -> Long.valueOf(args.getFirst() >> args.get(1)))
                    .description(FunctionMetaText.BitModuleZeroFillRightShift.string())
                    .longFunction(WenyanSymbol.BitModule$zeroFillRightShift, args -> Long.valueOf(args.getFirst() >>> args.get(1)))
                    .description(FunctionMetaText.BitModuleBitAnd.string())
                    .longFunction(WenyanSymbol.BitModule$bitAnd, args -> Long.valueOf(args.getFirst() & args.get(1)))
                    .description(FunctionMetaText.BitModuleBitOr.string())
                    .longFunction(WenyanSymbol.BitModule$bitOr, args -> Long.valueOf(args.getFirst() | args.get(1)))
                    .description(FunctionMetaText.BitModuleBitXor.string())
                    .longFunction(WenyanSymbol.BitModule$bitXor, args -> Long.valueOf(args.getFirst() ^ args.get(1)))
                    .description(FunctionMetaText.BitModuleBitNand.string())
                    .longFunction(WenyanSymbol.BitModule$bitNand, args -> Long.valueOf(~(args.getFirst() & args.get(1))))
                    .description(FunctionMetaText.BitModuleBitNot.string())
                    .longFunction(WenyanSymbol.BitModule$bitNot, args -> Long.valueOf(~args.getFirst()))
            )
            .build();
    public static final String DEVICE_NAME = WenyanSymbol.BitModule;

    public BitModuleBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected @NotNull MapCodec<BitModuleBlock> codec() {
        return CODEC;
    }
}
