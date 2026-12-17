package indi.wenyan.interpreter_impl.value;

import indi.wenyan.interpreter_impl.WenyanSymbol;
import indi.wenyan.judou.api.WenyanType;
import indi.wenyan.judou.api.language.JudouExceptionText;
import indi.wenyan.judou.api.utils.FastAttrResolver;
import indi.wenyan.judou.api.utils.WenyanValues;
import indi.wenyan.judou.api.values.IWenyanObject;
import indi.wenyan.judou.api.values.IWenyanValue;
import indi.wenyan.judou.api.values.IWenyanWarperValue;
import indi.wenyan.judou.api.values.exception.WenyanException;
import indi.wenyan.setup.language.ExceptionText;
import indi.wenyan.setup.language.TypeText;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public class WenyanBlock implements IWenyanWarperValue<BlockState>, IWenyanObject {
    public static final WenyanType<WenyanBlock> TYPE = new WenyanType<>(TypeText.Block.string(), WenyanBlock.class);

    private final BlockState value;
    private final FastAttrResolver attrs;

    public WenyanBlock(BlockState value) {
        this.value = value;
        this.attrs = FastAttrResolver.builder()
                .put(WenyanSymbol.BLOCK_NAME, () -> WenyanValues.of(this.value.getBlock().getName().toString()))
                .put(WenyanSymbol.BLOCK_SAME_ITEM, () -> WenyanValues.of((_, args) -> {
                    if (args.getFirst().as(WenyanCapabilitySlot.TYPE).getStack().getItem() instanceof BlockItem blockItem)
                        return WenyanValues.of(this.value.is(blockItem.getBlock()));
                    else
                        throw new WenyanException(ExceptionText.NeedBlockItem.string());
                }))
                .put(WenyanSymbol.BLOCK_SAME_BLOCK, () -> WenyanValues.of((_, args) ->
                        WenyanValues.of(this.value.is(args.getFirst().as(WenyanBlock.TYPE).value.getBlock()))
                ))
                .put(WenyanSymbol.BLOCK_HAS_ENTITY, () -> WenyanValues.of(this.value.hasBlockEntity()))
                .put(WenyanSymbol.BLOCK_DIRECTION, () -> getConnectedDirection(this.value))
                .build();
    }

    @Override
    public BlockState value() {
        return value;
    }

    @Override
    public WenyanType<?> type() {
        return TYPE;
    }

    @Override
    public IWenyanValue getAttribute(String name) throws WenyanException {
        IWenyanValue attribute = attrs.get(name);
        if (attribute == null)
            throw new WenyanException(JudouExceptionText.NoAttribute.string(name));
        return attribute;
    }

    @Override
    public boolean equals(Object o) {
        if (o instanceof WenyanBlock other)
            return value.equals(other.value);
        return false;
    }

    public static WenyanVec3 getConnectedDirection(BlockState state) throws WenyanException {
        try {
            return new WenyanVec3(switch (state.getValue(FaceAttachedHorizontalDirectionalBlock.FACE)) {
                case CEILING -> Direction.DOWN.getUnitVec3();
                case FLOOR -> Direction.UP.getUnitVec3();
                default -> state.getValue(HorizontalDirectionalBlock.FACING).getUnitVec3();
            });
        } catch (IllegalArgumentException e) {
            throw new WenyanException(ExceptionText.NoConnectDirection.string());
        }
    }

    @Override
    public @NotNull String toString() {
        return value.getBlock().getName().getString();
    }
}
