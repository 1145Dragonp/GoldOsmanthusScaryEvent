package mrmd.goldosmanthusscaryevent.reg;

import mrmd.goldosmanthusscaryevent.mec.entity.kzxsmec.KzxEntity;
import mrmd.goldosmanthusscaryevent.mec.entity.tzrsmec.TzrEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import static mrmd.goldosmanthusscaryevent.MainClass.MODID;

public class Entity {

    public static final DeferredRegister<EntityType<?>> a = DeferredRegister.create(Registries.ENTITY_TYPE, MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<TzrEntity>> tzr = a.register("tzr",
            () -> EntityType.Builder.of(TzrEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.9F)
                    .clientTrackingRange(80)
                    .build("tzr"));

    public static final DeferredHolder<EntityType<?>, EntityType<KzxEntity>> kzx = a.register("kzx",
            () -> EntityType.Builder.of(KzxEntity::new, MobCategory.MISC)
                    .sized(0.7F, 2.4F)
                    .build("kzx"));

    public static void r(IEventBus b) {
        a.register(b);
    }
}
