package mrmd.goldosmanthusscaryevent.mec.entity.ruleslist;

import mrmd.goldosmanthusscaryevent.MainClass;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 校规告示包：服务端通知玩家客户端打开/关闭规则 HUD。
 * <p>
 * 不带参数，规则文案与面板布局都在客户端按常量/lang 处理。
 */
public record NoticeRulesPayload() implements CustomPacketPayload {

    public static final NoticeRulesPayload INSTANCE = new NoticeRulesPayload();

    public static final CustomPacketPayload.Type<NoticeRulesPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(MainClass.MODID, "notice_rules"));

    public static final StreamCodec<io.netty.buffer.ByteBuf, NoticeRulesPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
