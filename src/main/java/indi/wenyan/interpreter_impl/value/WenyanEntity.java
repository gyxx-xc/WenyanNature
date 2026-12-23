package indi.wenyan.interpreter_impl.value;

import indi.wenyan.interpreter_impl.WenyanMinecraftValues;
import indi.wenyan.interpreter_impl.WenyanSymbol;
import indi.wenyan.judou.api.WenyanType;
import indi.wenyan.judou.api.language.JudouExceptionText;
import indi.wenyan.judou.api.utils.FastAttrResolver;
import indi.wenyan.judou.api.utils.WenyanValues;
import indi.wenyan.judou.api.values.IWenyanObject;
import indi.wenyan.judou.api.values.IWenyanValue;
import indi.wenyan.judou.api.values.IWenyanWarperValue;
import indi.wenyan.judou.api.values.exception.WenyanException;
import indi.wenyan.setup.language.TypeText;
import net.minecraft.world.entity.Entity;

public class WenyanEntity implements IWenyanWarperValue<Entity>, IWenyanObject {
    public static final WenyanType<WenyanEntity> TYPE = new WenyanType<>(TypeText.Entity.string(), WenyanEntity.class);

    private final Entity value;
    private final FastAttrResolver attrs;

    public WenyanEntity(Entity value) {
        this.value = value;
        this.attrs = FastAttrResolver.builder()
                .put(WenyanSymbol.ENTITY_POS, () -> WenyanMinecraftValues.of(this.value.getPosition(0)))
                .put(WenyanSymbol.ENTITY_MOVE, () -> WenyanMinecraftValues.of(this.value.getDeltaMovement()))
                .put(WenyanSymbol.ENTITY_LOOK, () -> WenyanMinecraftValues.of(this.value.getLookAngle()))
                .put(WenyanSymbol.ENTITY_ALIVE, () -> WenyanValues.of(this.value.isAlive()))
                .put(WenyanSymbol.ENTITY_NAME, () -> WenyanValues.of(this.value.getDisplayName().getString()))
                .put(WenyanSymbol.ENTITY_HEIGHT, () -> WenyanValues.of(this.value.getBbHeight()))
                .build();
    }

    @Override
    public Entity value() {
        return value;
    }

    @Override
    public IWenyanValue getAttribute(String name) throws WenyanException {
        IWenyanValue attribute = attrs.get(name);
        if (attribute == null)
            throw new WenyanException(JudouExceptionText.NoAttribute.string(name));
        return attribute;
    }

    @Override
    public WenyanType<?> type() {
        return TYPE;
    }
}
