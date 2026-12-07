package net.flameslight.skyraiders.mixin.immersiveaircraft;

import immersive_aircraft.entity.weapon.BulletWeapon;
import immersive_aircraft.entity.weapon.Weapon;
import net.flameslight.skyraiders.ImmersiveAircraftAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

/**
 * Gives pillager and vindicator pilots infinite ammo for their rotary cannons and bomb bays.
 */
@Mixin(value = BulletWeapon.class, remap = false)
public abstract class BulletWeaponAmmoMixin {

    /**
     * Counts the ammo as spent without taking any, when a pillager or a vindicator pilots the vehicle.
     *
     * @param ammo   the ammo item values
     * @param rounds the rounds to spend
     * @param cir    the callback, set to true for those pilots
     */
    @Inject(method = "spentAmmo", at = @At("HEAD"), cancellable = true)
    private void skyraiders$infiniteAmmo(Map<String, Integer> ammo, int rounds, CallbackInfoReturnable<Boolean> cir) {
        if (ImmersiveAircraftAccessor.controlsPilot(((Weapon) (Object) this).getEntity().getControllingPassenger()))
            cir.setReturnValue(true);
    }
}
