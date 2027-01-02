package mrmd.goldosmanthusscaryevent.hrd.handloght;

import foundry.veil.api.client.render.VeilRenderer;
import foundry.veil.api.client.render.light.data.SpotLightData;
import foundry.veil.api.client.render.light.renderer.LightRenderHandle;
import foundry.veil.api.client.render.light.renderer.LightRenderer;
import mrmd.goldosmanthusscaryevent.mec.entity.tzrsmec.TzrEntity;
import mrmd.goldosmanthusscaryevent.mec.item.HandLight;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * 手电筒的 Veil 动态光照管理。
 * <p>
 * 每帧检测玩家主/副手是否持有已开启的 {@link HandLight}：
 * 持有则复用（或新建）一个 Veil 聚光灯句柄，位置与朝向跟随相机姿态；
 * 未持有则释放句柄。所有光照参数与计算均由 Veil 完成，这里不触碰原版光源。
 */
public final class HandLightLightManager {

    /** 光束锥半角（弧度），决定地面光斑半径。 */
    private static final float SIZE = (float) Math.toRadians(50.0D);
    /** 光束边缘羽化角（弧度），内部全亮半角 = SIZE - ANGLE。 */
    private static final float ANGLE = (float) Math.toRadians(12.0D);
    /** 照射距离（格），超出后 cubic 衰减归零；加大可让中远距离衰减更平缓。 */
    private static final float DISTANCE = 38.0F;
    /** 体积光散射强度。 */
    private static final float INSCATTERING = 0.4F;
    /** 亮度倍率。 */
    private static final float BRIGHTNESS = 4.0F;
    /** 光源沿视线前移的距离（格），避免锥端照到自身脚下与身体。 */
    private static final float FORWARD = 1.8F;
    /** 爆闪频率（Hz）。 */
    private static final float STROBE_HZ = 7.0F;
    /** 爆闪周期（tick）= 20 tick/秒 ÷ 频率；浮点相位才能对齐非整数频率。 */
    private static final float STROBE_PERIOD = 20.0F / STROBE_HZ;
    /** 爆闪占空比：一个周期内亮拍所占比例。 */
    private static final float STROBE_DUTY = 0.5F;

    /** 主任手电：照射距离（格），近身照明。 */
    private static final float TZR_DISTANCE = 20.0F;
    /** 主任手电：亮度倍率。 */
    private static final float TZR_BRIGHTNESS = 3.0F;
    /** 主任手电：光源沿其视线前移距离（格）。 */
    private static final float TZR_FORWARD = 1.2F;
    /** 主任游荡：单次爆闪段持续 tick 数（内部节拍与玩家手电一致：亮 1 灭 1）。 */
    private static final int TZR_STROBE_SEGMENT_MIN = 8;
    private static final int TZR_STROBE_SEGMENT_MAX = 16;
    /** 主任游荡：两次爆闪之间的冷却 tick 数（区间）。 */
    private static final int TZR_STROBE_COOLDOWN_MIN = 40;
    private static final int TZR_STROBE_COOLDOWN_MAX = 100;
    /** 冷却结束后进入下一段爆闪的概率。 */
    private static final float TZR_STROBE_CHANCE = 0.35F;

    private static LightRenderer lightRenderer;
    private static LightRenderHandle<SpotLightData> handle;
    private static LightRenderHandle<SpotLightData> tzrHandle;

    /** 主任游荡爆闪状态机：是否正在爆闪段内。 */
    private static boolean tzrStrobeActive;
    /** 爆闪段剩余 tick。 */
    private static int tzrStrobeTicks;
    /** 距下次可能爆闪的冷却 tick。 */
    private static int tzrCooldownTicks;
    /** 上一次推进状态机的游戏 tick，保证每 tick 只推进一步。 */
    private static long tzrLastTick = -1L;

    private HandLightLightManager() {
    }

    /** Veil 渲染器就绪（mod 总线事件）时保存光照渲染器。 */
    public static void onRendererAvailable(VeilRenderer renderer) {
        lightRenderer = renderer.getLightRenderer();
    }

    /** 每帧由渲染阶段事件调用，更新手电筒光束。 */
    public static void onRenderLevelStage(Camera camera) {
        if (lightRenderer == null) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.level == null) {
            freeLight();
            return;
        }

        ItemStack active = ItemStack.EMPTY;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof HandLight && HandLight.isLit(stack)) {
                active = stack;
                break;
            }
        }

        boolean playerOn = !active.isEmpty();
        // 爆闪模式：按 7Hz 浮点周期交替亮/灭，灭拍把玩家光束亮度置 0（不影响主任手电）。
        if (playerOn && HandLight.isStrobe(active)) {
            float partial = mc.getTimer().getGameTimeDeltaPartialTick(true);
            float phase = (mc.level.getGameTime() + partial) % STROBE_PERIOD;
            playerOn = phase < STROBE_PERIOD * STROBE_DUTY;
        }

        // 玩家手电句柄常驻：进世界首帧就建好（预热），触发聚光灯 renderer 与 GPU 缓冲的一次性初始化，
        // 避免第一次开灯瞬间才创建而卡顿；关灯/爆闪灭拍只把亮度置 0，不 free 句柄。
        if (handle == null) {
            handle = lightRenderer.addLight(buildSpotLight(BRIGHTNESS, DISTANCE));
        }
        SpotLightData data = handle.getLightData();
        if (playerOn) {
            data.setBrightness(BRIGHTNESS);
            data.setDistance(DISTANCE);
            applyPose(camera, data);
        } else {
            // 隐藏：亮度置 0，不贡献光照；句柄保留，下次开灯直接复用。
            data.setBrightness(0.0F);
        }
        data.markDirty();

        updateTzrLight();
    }

    /**
     * 主任（TzrEntity）自带的常亮手电：跟随主任视线方向投射，不参与爆闪。
     * 场景内没有主任时释放主任光束句柄。
     */
    private static void updateTzrLight() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            freeTzrLight();
            return;
        }

        TzrEntity tzr = null;
        double best = Double.MAX_VALUE;
        for (net.minecraft.world.entity.Entity entity : mc.level.entitiesForRendering()) {
            if (entity instanceof TzrEntity t) {
                double d = entity.distanceToSqr(mc.player == null ? entity : mc.player);
                if (d < best) {
                    best = d;
                    tzr = t;
                }
            }
        }

        if (tzr == null) {
            freeTzrLight();
            return;
        }

        float partial = mc.getTimer().getGameTimeDeltaPartialTick(true);
        Vec3 eye = tzr.getEyePosition(partial);
        Vec3 look = tzr.getLookAngle();

        // 追击时常亮；day3 追杀主任持续爆闪；白天观望主任手电持续爆闪；游荡默认也常亮，只是偶尔进入一段短爆闪。
        boolean chasing = tzr.isChasing();
        boolean strobe = tzr.isStrobe();
        boolean hunter = tzr.isHunter();
        float brightness;
        if (hunter) {
            tzrStrobeActive = false;
            tzrStrobeTicks = 0;
            tzrCooldownTicks = 0;
            brightness = strobeBrightness(partial);
        } else if (chasing) {
            tzrStrobeActive = false;
            tzrStrobeTicks = 0;
            tzrCooldownTicks = 0;
            brightness = TZR_BRIGHTNESS;
        } else if (strobe) {
            tzrStrobeActive = false;
            tzrCooldownTicks = 0;
            brightness = strobeBrightness(partial);
        } else {
            brightness = tzrWanderBrightness(mc.level, partial);
        }

        if (tzrHandle == null) {
            SpotLightData data = new SpotLightData();
            data.setSize(SIZE);
            data.setAngle(ANGLE);
            data.setDistance(TZR_DISTANCE);
            data.setOcclusionEnabled(true);
            data.setInscatteringStrength(INSCATTERING);
            data.setBrightness(brightness);
            data.setColor(1.0F, 1.0F, 1.05F);
            applyTzrPose(eye, look, data);
            tzrHandle = lightRenderer.addLight(data);
        } else {
            SpotLightData data = tzrHandle.getLightData();
            data.setBrightness(brightness);
            applyTzrPose(eye, look, data);
            data.markDirty();
        }
    }

    /**
     * 游荡态主任手电亮度：常态常亮，只是偶尔进入一段短爆闪；爆闪内部节拍与玩家手电一致（7Hz）。
     * 状态机按游戏 tick 推进，渲染帧只读取当前相位。
     */
    private static float tzrWanderBrightness(Level level, float partialTick) {
        long now = level.getGameTime();
        if (now != tzrLastTick) {
            tzrLastTick = now;
            if (tzrStrobeActive) {
                tzrStrobeTicks--;
                if (tzrStrobeTicks <= 0) {
                    tzrStrobeActive = false;
                    tzrCooldownTicks = level.random.nextInt(TZR_STROBE_COOLDOWN_MIN, TZR_STROBE_COOLDOWN_MAX);
                }
            } else if (tzrCooldownTicks > 0) {
                tzrCooldownTicks--;
            } else if (level.random.nextFloat() < TZR_STROBE_CHANCE) {
                tzrStrobeActive = true;
                tzrStrobeTicks = level.random.nextInt(TZR_STROBE_SEGMENT_MIN, TZR_STROBE_SEGMENT_MAX);
            } else {
                tzrCooldownTicks = level.random.nextInt(TZR_STROBE_COOLDOWN_MIN, TZR_STROBE_COOLDOWN_MAX);
            }
        }
        if (!tzrStrobeActive) {
            return TZR_BRIGHTNESS;
        }
        float phase = (now + partialTick) % STROBE_PERIOD;
        boolean on = phase < STROBE_PERIOD * STROBE_DUTY;
        return on ? TZR_BRIGHTNESS : 0.0F;
    }

    /** 持续爆闪：与玩家手电相同的 7Hz 节拍亮/灭，无冷却。 */
    private static float strobeBrightness(float partialTick) {
        Level level = Minecraft.getInstance().level;
        if (level == null) {
            return TZR_BRIGHTNESS;
        }
        float phase = (level.getGameTime() + partialTick) % STROBE_PERIOD;
        boolean on = phase < STROBE_PERIOD * STROBE_DUTY;
        return on ? TZR_BRIGHTNESS : 0.0F;
    }

    /** 按主任眼位与视线放置主任光束：位置前移，朝向对齐视线（局部 +Z）。 */
    private static void applyTzrPose(Vec3 eye, Vec3 look, SpotLightData data) {
        data.getPositionMutable().set(
                eye.x + look.x * TZR_FORWARD,
                eye.y + look.y * TZR_FORWARD,
                eye.z + look.z * TZR_FORWARD
        );
        Vector3f forward = new Vector3f((float) -look.x, (float) -look.y, (float) -look.z);
        data.getOrientationMutable().identity().lookAlong(forward, new Vector3f(0.0F, 1.0F, 0.0F));
        data.markDirty();
    }

    /** 构造一个基础聚光灯数据（锥角、羽化、遮挡、体积光、光色），距离与亮度由调用方给。 */
    private static SpotLightData buildSpotLight(float brightness, float distance) {
        SpotLightData data = new SpotLightData();
        data.setSize(SIZE);
        data.setAngle(ANGLE);
        data.setDistance(distance);
        data.setOcclusionEnabled(true);
        data.setInscatteringStrength(INSCATTERING);
        data.setBrightness(brightness);
        data.setColor(1.0F, 1.0F, 1.05F);
        return data;
    }

    /**
     * 按相机姿态放置光源：位置在眼位沿视线前移 {@link #FORWARD} 格，朝向每帧由相机视线/上向量
     * 重算，保证光束随视角一起转动；锥端落到身前，不再覆盖自身脚下与身体。
     */
    private static void applyPose(Camera camera, SpotLightData data) {
        Vec3 eye = camera.getPosition();
        Vector3f look = camera.getLookVector();
        Vector3f up = camera.getUpVector();
        data.getPositionMutable().set(
                eye.x + look.x * FORWARD,
                eye.y + look.y * FORWARD,
                eye.z + look.z * FORWARD
        );
        // lookAlong 让局部 +Z 对齐视线方向（复制一份视线向量，避免改动相机内部向量）。
        Vector3f forward = new Vector3f(look).mul(-1.0F);
        data.getOrientationMutable().identity().lookAlong(forward, up);
        data.markDirty();
    }

    /** 释放玩家手电筒光束句柄（不影响主任光束）。 */
    private static void freePlayerLight() {
        if (handle != null) {
            handle.free();
            handle = null;
        }
    }

    /** 释放全部光束句柄（世界卸载时调用）。 */
    public static void freeLight() {
        freePlayerLight();
        freeTzrLight();
    }

    /** 释放主任光束句柄。 */
    private static void freeTzrLight() {
        if (tzrHandle != null) {
            tzrHandle.free();
            tzrHandle = null;
        }
        tzrStrobeActive = false;
        tzrStrobeTicks = 0;
        tzrCooldownTicks = 0;
    }
}
