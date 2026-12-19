package dev.hexlite;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Server side: the stack machine, media pool and feedback. */
public final class Cast {
    public static final double AMBIT = 32.0;
    public static final double MEDIA_PER_SHARD = 10.0;
    private static final int MAX_STACK = 64;

    private static final Map<UUID, Deque<Object>> STACKS = new HashMap<>();
    private static final Map<UUID, Double> MEDIA = new HashMap<>();

    public record Vec(double x, double y, double z) {
        public Vec add(Vec o) { return new Vec(x + o.x, y + o.y, z + o.z); }
        public Vec sub(Vec o) { return new Vec(x - o.x, y - o.y, z - o.z); }
        public Vec mul(double k) { return new Vec(x * k, y * k, z * k); }
        public double len() { return Math.sqrt(x * x + y * y + z * z); }
    }

    public record Ent(UUID id) {}

    public static final class Mishap extends Exception {
        public Mishap(String msg) { super(msg, null, false, false); }
    }

    public static final class Ctx {
        public final MinecraftServer server;
        public final ServerPlayerEntity player;
        public final Deque<Object> stack;

        Ctx(MinecraftServer server, ServerPlayerEntity player, Deque<Object> stack) {
            this.server = server;
            this.player = player;
            this.stack = stack;
        }

        public Object pop() throws Mishap {
            if (stack.isEmpty()) throw new Mishap("Not enough iotas on the stack");
            return stack.pop();
        }

        public void push(Object o) throws Mishap {
            if (stack.size() >= MAX_STACK) throw new Mishap("Stack overflow");
            stack.push(o);
        }

        public double popNum() throws Mishap {
            Object o = pop();
            if (o instanceof Double d) return d;
            throw new Mishap("Expected a number, got " + describe(o));
        }

        public Vec popVec() throws Mishap {
            Object o = pop();
            if (o instanceof Vec v) return v;
            throw new Mishap("Expected a vector, got " + describe(o));
        }

        public UUID popEnt() throws Mishap {
            Object o = pop();
            if (o instanceof Ent e) return e.id();
            throw new Mishap("Expected an entity, got " + describe(o));
        }

        public Entity find(UUID id) throws Mishap {
            for (ServerWorld w : server.getWorlds()) {
                Entity e = w.getEntity(id);
                if (e != null) return e;
            }
            throw new Mishap("Entity not found");
        }

        public void checkRange(Vec v) throws Mishap {
            Vec me = new Vec(player.getX(), player.getY(), player.getZ());
            if (v.sub(me).len() > AMBIT) throw new Mishap("Target is out of range (" + (int) AMBIT + " blocks)");
        }

        /** Spend media; consumes amethyst shards from the inventory when the pool runs dry. */
        public void spend(double cost) throws Mishap {
            double media = MEDIA.getOrDefault(player.getUuid(), 0.0);
            while (media < cost) {
                if (!consumeShard(player)) {
                    MEDIA.put(player.getUuid(), media);
                    throw new Mishap("Not enough media (need " + fmt(cost) + ", have " + fmt(media) + ")");
                }
                media += MEDIA_PER_SHARD;
            }
            MEDIA.put(player.getUuid(), media - cost);
        }

        /** Run a command as the caster, in the caster's dimension. */
        public void at(String command) {
            run(server, "execute as " + player.getUuid() + " at @s run " + command);
        }

        public void raw(String command) {
            run(server, command);
        }
    }

    private Cast() {}

    public static void forget(UUID id) {
        STACKS.remove(id);
        MEDIA.remove(id);
    }

    public static void handle(MinecraftServer server, ServerPlayerEntity player, CastPayload payload) {
        UUID id = player.getUuid();
        if (payload.reset()) {
            STACKS.remove(id);
            return;
        }
        String sig = payload.sig();
        if (sig.length() > 16 || !sig.matches("[weadq]*")) return;
        if (!player.getMainHandStack().isOf(HexLite.STAFF) && !player.getOffHandStack().isOf(HexLite.STAFF)) return;

        Patterns.Entry entry = Patterns.BY_SIG.get(sig);
        Deque<Object> stack = STACKS.computeIfAbsent(id, k -> new ArrayDeque<>());
        if (entry == null) {
            stack.clear();
            player.sendMessage(Text.literal("Unknown pattern - the hex fizzles").formatted(Formatting.RED), true);
            return;
        }
        try {
            entry.action().run(new Ctx(server, player, stack));
            player.sendMessage(Text.literal(entry.name() + "  " + stackString(stack) + "  media "
                    + fmt(MEDIA.getOrDefault(id, 0.0))).formatted(Formatting.LIGHT_PURPLE), true);
        } catch (Mishap m) {
            stack.clear();
            player.sendMessage(Text.literal("Mishap: " + m.getMessage()).formatted(Formatting.RED), true);
        }
    }

    private static boolean consumeShard(ServerPlayerEntity player) {
        PlayerInventory inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack st = inv.getStack(i);
            if (st.isOf(Items.AMETHYST_SHARD)) {
                st.decrement(1);
                return true;
            }
        }
        return false;
    }

    private static void run(MinecraftServer server, String cmd) {
        try {
            server.getCommandManager().getDispatcher().execute(cmd, server.getCommandSource().withSilent());
        } catch (Exception ignored) {
            // best effort
        }
    }

    public static String fmt(double d) {
        if (d == Math.rint(d) && Math.abs(d) < 1e9) return Long.toString((long) d);
        return String.format(Locale.ROOT, "%.2f", d);
    }

    public static String num3(double d) {
        return String.format(Locale.ROOT, "%.3f", d);
    }

    private static String describe(Object o) {
        if (o instanceof Double) return "a number";
        if (o instanceof Vec) return "a vector";
        if (o instanceof Ent) return "an entity";
        return "something odd";
    }

    private static String stackString(Deque<Object> stack) {
        StringBuilder sb = new StringBuilder("[");
        Object[] arr = stack.toArray();
        for (int i = arr.length - 1; i >= 0; i--) {
            Object o = arr[i];
            if (o instanceof Double d) sb.append(fmt(d));
            else if (o instanceof Vec v) sb.append('(').append(fmt(v.x())).append(',').append(fmt(v.y())).append(',').append(fmt(v.z())).append(')');
            else sb.append("Entity");
            if (i > 0) sb.append(", ");
        }
        return sb.append(']').toString();
    }
}
