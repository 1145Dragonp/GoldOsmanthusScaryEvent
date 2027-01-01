package mrmd.goldosmanthusscaryevent.mec.block;

import java.lang.reflect.Method;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

import static mrmd.goldosmanthusscaryevent.MainClass.MODID;

@EventBusSubscriber(modid = MODID)
public class StoolBlockEvent {
    private static final String SEAT_KEY = "gose_seat";
    private static final String POS_KEY = "gose_seat_pos";

    private static final Method MARKER_METHOD;

    static {
        Method m = null;
        try {
            m = ArmorStand.class.getDeclaredMethod("setMarker", boolean.class);
            m.setAccessible(true);
        } catch (NoSuchMethodException e) {
            m = null;
        }
        MARKER_METHOD = m;
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        Level level = (Level) event.getLevel();
        if (level.isClientSide()) return;
        if (event.getHand() != InteractionHand.MAIN_HAND) return;

        Player player = event.getEntity();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof StoolBlock)) return;
        if (player.isPassenger()) return;

        ArmorStand seat = getOrCreateSeat(level, pos);
        if (seat == null || !seat.getPassengers().isEmpty()) return;

        player.startRiding(seat, true);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        Level level = (Level) event.getLevel();
        if (level.isClientSide()) return;
        BlockPos pos = event.getPos();
        if (!(level.getBlockState(pos).getBlock() instanceof StoolBlock)) return;
        killSeats(level, pos);
    }

    private static ArmorStand getOrCreateSeat(Level level, BlockPos pos) {
        ArmorStand existing = findSeat(level, pos);
        if (existing != null) return existing;

        ArmorStand seat = EntityType.ARMOR_STAND.create(level);
        if (seat == null) return null;
        seat.setInvisible(true);
        seat.setNoGravity(true);
        seat.setNoBasePlate(true);
        applyMarker(seat);
        seat.setPos(pos.getX() + 0.5, pos.getY() + 0.25, pos.getZ() + 0.5);
        seat.getPersistentData().putBoolean(SEAT_KEY, true);
        seat.getPersistentData().putLong(POS_KEY, pos.asLong());
        level.addFreshEntity(seat);
        return seat;
    }

    private static ArmorStand findSeat(Level level, BlockPos pos) {
        List<ArmorStand> seats = level.getEntitiesOfClass(ArmorStand.class, new AABB(pos).inflate(0.2),
                a -> a.getPersistentData().getBoolean(SEAT_KEY)
                        && a.getPersistentData().getLong(POS_KEY) == pos.asLong());
        if (seats.isEmpty()) return null;
        ArmorStand keep = seats.get(0);
        for (int i = 1; i < seats.size(); i++) {
            seats.get(i).discard();
        }
        return keep;
    }

    private static void killSeats(Level level, BlockPos pos) {
        for (ArmorStand seat : level.getEntitiesOfClass(ArmorStand.class, new AABB(pos).inflate(0.2),
                a -> a.getPersistentData().getBoolean(SEAT_KEY)
                        && a.getPersistentData().getLong(POS_KEY) == pos.asLong())) {
            seat.discard();
        }
    }

    private static void applyMarker(ArmorStand seat) {
        if (MARKER_METHOD == null) return;
        try {
            MARKER_METHOD.invoke(seat, Boolean.TRUE);
        } catch (ReflectiveOperationException ignored) {
        }
    }
}
