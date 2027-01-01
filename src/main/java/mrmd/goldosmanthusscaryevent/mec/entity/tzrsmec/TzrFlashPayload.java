package mrmd.goldosmanthusscaryevent.mec.entity.tzrsmec;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import mrmd.goldosmanthusscaryevent.MainClass;

/**
 * 主任手电爆闪同步包：服务端通知被闪到的玩家「白屏一下」。
 * <p>
 * 不带坐标/时长参数，白屏时长与黑暗效果都在两侧各自按常量处理。
 */
public record TzrFlashPayload() implements CustomPacketPayload {

    public static final TzrFlashPayload INSTANCE = new TzrFlashPayload();

    public static final CustomPacketPayload.Type<TzrFlashPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(MainClass.MODID, "tzr_flash"));

    public static final StreamCodec<io.netty.buffer.ByteBuf, TzrFlashPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
