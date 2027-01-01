package mrmd.goldosmanthusscaryevent.mec.entity.client;

import mrmd.goldosmanthusscaryevent.mec.entity.kzxsmec.KzxEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

public class KzxModel extends DefaultedEntityGeoModel<KzxEntity> {
    public KzxModel() {
        super(ResourceLocation.fromNamespaceAndPath("gose", "kzx"));
    }
}
