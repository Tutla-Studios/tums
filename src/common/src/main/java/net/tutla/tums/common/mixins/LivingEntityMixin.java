package net.tutla.tums.common.mixins;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.tutla.tums.common.TumsEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Sees how much health a hit really took. The events of the loaders each count another number */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Unique
    private boolean tums$hurting;
    @Unique
    private float tums$lost;

    @Inject(method = "hurtServer", at = @At("HEAD"))
    private void tums$beforeHurt(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir) {
        tums$hurting = true;
        tums$lost = 0;
    }

    @Inject(method = "setHealth", at = @At("HEAD"))
    private void tums$setHealth(float health, CallbackInfo ci) {
        if (!tums$hurting) return;
        float now = ((LivingEntity) (Object) this).getHealth();
        if (health < now) tums$lost += now - Math.max(health, 0); // a totem gives some back after this
    }

    @Inject(method = "hurtServer", at = @At("RETURN"))
    private void tums$afterHurt(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir) {
        if (!tums$hurting) return;
        tums$hurting = false;
        TumsEvents.damage((LivingEntity) (Object) this, source, tums$lost);
    }
}
