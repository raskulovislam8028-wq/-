package dev.hexlite;

import net.minecraft.entity.Entity;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Every pattern is identified by its turn signature: for each corner of the drawn line,
 * w = straight, e = 60 deg right, d = 120 deg right, q = 60 deg left, a = 120 deg left.
 * A single straight stroke has the empty signature.
 */
public final class Patterns {
    public interface Action {
        void run(Cast.Ctx c) throws Cast.Mishap;
    }

    public record Entry(String sig, String name, String desc, Action action) {}

    public static final Map<String, Entry> BY_SIG = new LinkedHashMap<>();

    private static void reg(String sig, String name, String desc, Action a) {
        BY_SIG.put(sig, new Entry(sig, name, desc, a));
    }

    public static String name(String sig) {
        Entry e = BY_SIG.get(sig);
        return e == null ? null : e.name();
    }

    private static int bx(double v) { return (int) Math.floor(v); }

    static {
        // ---- numbers & stack ----
        reg("", "One", "push 1", c -> c.push(1.0));
        reg("a", "Add", "a+b (numbers or vectors)", c -> {
            Object b = c.pop(), a = c.pop();
            if (a instanceof Double x && b instanceof Double y) c.push(x + y);
            else if (a instanceof Cast.Vec x && b instanceof Cast.Vec y) c.push(x.add(y));
            else throw new Cast.Mishap("Add needs two numbers or two vectors");
        });
        reg("d", "Subtract", "a-b (numbers or vectors)", c -> {
            Object b = c.pop(), a = c.pop();
            if (a instanceof Double x && b instanceof Double y) c.push(x - y);
            else if (a instanceof Cast.Vec x && b instanceof Cast.Vec y) c.push(x.sub(y));
            else throw new Cast.Mishap("Subtract needs two numbers or two vectors");
        });
        reg("e", "Multiply", "number*number or vector*number", c -> {
            Object b = c.pop(), a = c.pop();
            if (a instanceof Double x && b instanceof Double y) c.push(x * y);
            else if (a instanceof Cast.Vec x && b instanceof Double y) c.push(x.mul(y));
            else if (a instanceof Double x && b instanceof Cast.Vec y) c.push(y.mul(x));
            else throw new Cast.Mishap("Multiply needs numbers, or a vector and a number");
        });
        reg("q", "Divide", "number/number or vector/number", c -> {
            Object b = c.pop(), a = c.pop();
            if (!(b instanceof Double y) || y == 0.0) throw new Cast.Mishap("Cannot divide by that");
            if (a instanceof Double x) c.push(x / y);
            else if (a instanceof Cast.Vec x) c.push(x.mul(1.0 / y));
            else throw new Cast.Mishap("Divide needs a number or vector");
        });
        reg("w", "Duplicate", "copy the top iota", c -> {
            Object a = c.pop();
            c.push(a);
            c.push(a);
        });
        reg("ea", "Swap", "swap the top two iotas", c -> {
            Object b = c.pop(), a = c.pop();
            c.push(b);
            c.push(a);
        });
        reg("ad", "Discard", "drop the top iota", c -> c.pop());

        // ---- entities & vectors ----
        reg("qaq", "Mind's Reflection", "push yourself", c -> c.push(new Cast.Ent(c.player.getUuid())));
        reg("aa", "Compass", "entity -> its position", c -> {
            Entity e = c.find(c.popEnt());
            c.push(new Cast.Vec(e.getX(), e.getY(), e.getZ()));
        });
        reg("ww", "Eye Compass", "entity -> its eye position", c -> {
            Entity e = c.find(c.popEnt());
            c.push(new Cast.Vec(e.getX(), e.getEyeY(), e.getZ()));
        });
        reg("ee", "Alidade", "entity -> the direction it looks", c -> {
            Entity e = c.find(c.popEnt());
            double yaw = Math.toRadians(e.getYaw()), pitch = Math.toRadians(e.getPitch());
            c.push(new Cast.Vec(-Math.sin(yaw) * Math.cos(pitch), -Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch)));
        });
        reg("qq", "Construct Vector", "x y z -> vector", c -> {
            double z = c.popNum(), y = c.popNum(), x = c.popNum();
            c.push(new Cast.Vec(x, y, z));
        });
        reg("dd", "Deconstruct Vector", "vector -> x y z", c -> {
            Cast.Vec v = c.popVec();
            c.push(v.x());
            c.push(v.y());
            c.push(v.z());
        });

        // ---- spells ----
        reg("wew", "Explosion", "position, power(0.5-4) -> boom (costs 8/power)", c -> {
            double power = Math.max(0.5, Math.min(4.0, c.popNum()));
            Cast.Vec p = c.popVec();
            c.checkRange(p);
            c.spend(8 * power);
            c.at("positioned " + Cast.num3(p.x()) + " " + Cast.num3(p.y()) + " " + Cast.num3(p.z())
                    + " run summon tnt ~ ~ ~ {fuse:0,explosion_power:" + Cast.num3(power) + "f}");
        });
        reg("wdw", "Blink", "offset vector -> teleport yourself by it (max 16)", c -> {
            Cast.Vec off = c.popVec();
            double len = off.len();
            if (len > 16.0) throw new Cast.Mishap("Blink is limited to 16 blocks");
            c.spend(2 * len);
            c.at("tp @s ~" + Cast.num3(off.x()) + " ~" + Cast.num3(off.y()) + " ~" + Cast.num3(off.z()));
        });
        reg("wqw", "Ignite", "position -> fire (cost 3)", c -> {
            Cast.Vec p = c.popVec();
            c.checkRange(p);
            c.spend(3);
            c.at("setblock " + bx(p.x()) + " " + bx(p.y()) + " " + bx(p.z()) + " minecraft:fire keep");
        });
        reg("waw", "Conjure Light", "position -> light block (cost 1)", c -> {
            Cast.Vec p = c.popVec();
            c.checkRange(p);
            c.spend(1);
            c.at("setblock " + bx(p.x()) + " " + bx(p.y()) + " " + bx(p.z()) + " minecraft:light[level=15] keep");
        });
        reg("wad", "Create Water", "position -> water source (cost 4)", c -> {
            Cast.Vec p = c.popVec();
            c.checkRange(p);
            c.spend(4);
            c.at("setblock " + bx(p.x()) + " " + bx(p.y()) + " " + bx(p.z()) + " minecraft:water keep");
        });
        reg("wde", "Break Block", "position -> break the block (cost 5)", c -> {
            Cast.Vec p = c.popVec();
            c.checkRange(p);
            c.spend(5);
            c.at("setblock " + bx(p.x()) + " " + bx(p.y()) + " " + bx(p.z()) + " minecraft:air destroy");
        });
        reg("aqw", "Mend", "entity -> heal it (cost 8)", c -> {
            java.util.UUID id = c.popEnt();
            c.find(id);
            c.spend(8);
            c.raw("effect give " + id + " minecraft:instant_health 1 1 true");
        });
    }
public static String sigOf(String name) {
    if (name == null) return null;
    for (Entry entry : BY_SIG.values()) {
        if (entry.name().equalsIgnoreCase(name)) {
            return entry.sig();
        }
    }
    return null;
}
    private Patterns() {}
}
