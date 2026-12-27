package com.example.hyperion.mixin;

import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Display.class)
public interface DisplayInvoker {
    @Invoker("setBillboardConstraints")
    void hyperion$setBillboard(Display.BillboardConstraints constraints);

    @Invoker("setPosRotInterpolationDuration")
    void hyperion$setMoveSmoothing(int ticks);
}
