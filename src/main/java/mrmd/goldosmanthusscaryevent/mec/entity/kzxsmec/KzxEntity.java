package mrmd.goldosmanthusscaryevent.mec.entity.kzxsmec;

import mrmd.goldosmanthusscaryevent.reg.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * 孔子像：纯静态装饰实体，不带 AI、不会走动、不能被推挤、不会因距离消失。
 * <p>
 * 朝向只允许 90° 倍数（四个正方向）：重写 {@link #setYRot(float)} 把任意朝向吸附到最近的 90°。
 */
public class KzxEntity extends Mob implements GeoEntity {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public KzxEntity(EntityType<? extends KzxEntity> type, Level level) {
        super(type, level);
        this.setNoAi(true);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D);
    }

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(Entity.kzx.get(), createAttributes().build());
    }

    @Override
    protected void registerGoals() {
        // 静态雕像：不注册任何目标/AI。
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    /** 朝向吸附到最近的 90°，只保留四个正方向。 */
    @Override
    public void setYRot(float yRot) {
        float snapped = Math.round(yRot / 90.0F) * 90.0F;
        super.setYRot(snapped);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "controller", 0, state -> PlayState.STOP));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
