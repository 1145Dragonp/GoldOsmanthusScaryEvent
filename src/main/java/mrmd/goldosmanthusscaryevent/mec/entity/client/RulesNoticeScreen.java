package mrmd.goldosmanthusscaryevent.mec.entity.client;

import com.mojang.blaze3d.vertex.PoseStack;
import mrmd.goldosmanthusscaryevent.MainClass;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.glfw.GLFW;

/**
 * 规则告示面板：真正的 Screen，打开后锁定玩家操控，按 Esc 或 E 关闭。
 */
public class RulesNoticeScreen extends Screen {

    private static final ResourceLocation NOTICE_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MainClass.MODID, "textures/gui/notice_rules.png");

    /** 面板宽 / 高（比例对齐贴图）。 */
    private static final int PANEL_WIDTH = 182;
    private static final int PANEL_HEIGHT = 260;
    /** 贴图原始宽 / 高（竖版）。 */
    private static final int TEX_WIDTH = 112;
    private static final int TEX_HEIGHT = 160;
    private static final int LINE_HEIGHT = 20;
    private static final int PAD = 20;
    /** 规则正文相对面板左缘的缩进（编号避开左侧棕色竖框）。 */
    private static final int RULE_X = PAD + 6;
    /** 标题放大倍数。 */
    private static final float TITLE_SCALE = 1.4F;

    private static final String[] RULE_KEYS = {
            "gose.rule.1",
            "gose.rule.2",
            "gose.rule.3",
            "gose.rule.4",
            "gose.rule.5",
            "gose.rule.6"
    };

    public RulesNoticeScreen(Component title) {
        super(title);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g, mouseX, mouseY, partialTick);

        int x = (this.width - PANEL_WIDTH) / 2;
        int y = (this.height - PANEL_HEIGHT) / 2;
        // 10 参重载：采样宽高传贴图原尺寸，避免 UV 越界平铺导致边框错位。
        g.blit(NOTICE_TEXTURE, x, y, PANEL_WIDTH, PANEL_HEIGHT,
                0.0F, 0.0F, TEX_WIDTH, TEX_HEIGHT, TEX_WIDTH, TEX_HEIGHT);

        int textColor = 0xFF000000;

        // 标题：加粗并放大，居中。
        Component title = Component.translatable("gose.rule.title")
                .withStyle(style -> style.withBold(true));
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x + PANEL_WIDTH / 2.0F, y + PAD + 5.0F, 0.0F);
        pose.scale(TITLE_SCALE, TITLE_SCALE, 1.0F);
        g.drawCenteredString(this.font, title, 0, 0, textColor);
        pose.popPose();

        int textY = y + PAD + 20;
        for (int i = 0; i < RULE_KEYS.length; i++) {
            Component line = Component.literal((i + 1) + ". ")
                    .append(Component.translatable(RULE_KEYS[i]));
            g.drawString(this.font, line, x + RULE_X, textY, textColor);
            textY += LINE_HEIGHT;
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_E) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** 不暂停世界，只接管输入锁定操控。 */
    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
