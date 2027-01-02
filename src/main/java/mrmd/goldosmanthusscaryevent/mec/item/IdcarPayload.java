package mrmd.goldosmanthusscaryevent.mec.item;

import mrmd.goldosmanthusscaryevent.MainClass;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * idcar 定位包：服务端把最近学校结构的 X/Z 坐标同步给客户端，控制坐标 HUD 的显隐。
 * <p>show 为 false 时坐标字段无意义，客户端直接清掉显示。
 */
public record IdcarPayload(boolean show, int x, int z) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<IdcarPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(MainClass.MODID, "idcar"));

    public static final StreamCodec<io.netty.buffer.ByteBuf, IdcarPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.BOOL, IdcarPayload::show,
                    ByteBufCodecs.VAR_INT, IdcarPayload::x,
                    ByteBufCodecs.VAR_INT, IdcarPayload::z,
                    IdcarPayload::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
