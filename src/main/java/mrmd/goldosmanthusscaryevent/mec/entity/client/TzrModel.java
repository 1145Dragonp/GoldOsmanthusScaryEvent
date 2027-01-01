package mrmd.goldosmanthusscaryevent.mec.entity.client;

import mrmd.goldosmanthusscaryevent.mec.entity.tzrsmec.TzrEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;

public class TzrModel extends DefaultedEntityGeoModel<TzrEntity> {
    public TzrModel() {
        super(ResourceLocation.fromNamespaceAndPath("gose", "tzr"));
    }
}
