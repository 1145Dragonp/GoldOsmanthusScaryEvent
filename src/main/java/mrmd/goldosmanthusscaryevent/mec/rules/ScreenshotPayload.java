package mrmd.goldosmanthusscaryevent.mec.rules;

import mrmd.goldosmanthusscaryevent.MainClass;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 截图规则包：客户端按下原版截图键后通知服务端判定扣分。无字段。
 */
public record ScreenshotPayload() implements CustomPacketPayload {

    public static final ScreenshotPayload INSTANCE = new ScreenshotPayload();

    public static final CustomPacketPayload.Type<ScreenshotPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(MainClass.MODID, "screenshot"));

    public static final StreamCodec<io.netty.buffer.ByteBuf, ScreenshotPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
