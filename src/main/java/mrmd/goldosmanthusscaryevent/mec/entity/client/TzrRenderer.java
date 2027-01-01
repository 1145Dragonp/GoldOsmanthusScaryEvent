package mrmd.goldosmanthusscaryevent.mec.entity.client;

import mrmd.goldosmanthusscaryevent.mec.entity.tzrsmec.TzrEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class TzrRenderer extends GeoEntityRenderer<TzrEntity> {
    public TzrRenderer(EntityRendererProvider.Context context) {
        super(context, new TzrModel());
    }
}
