package mrmd.goldosmanthusscaryevent.mec.entity.client;

import mrmd.goldosmanthusscaryevent.mec.entity.kzxsmec.KzxEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class KzxRenderer extends GeoEntityRenderer<KzxEntity> {
    public KzxRenderer(EntityRendererProvider.Context context) {
        super(context, new KzxModel());
    }
}
