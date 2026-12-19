package dev.hexlite;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

public class StaffItem extends Item {
    /** Set by the client entrypoint; opens the drawing screen. */
    public static Runnable clientOpenScreen = () -> {};

    public StaffItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (world.isClient()) {
            clientOpenScreen.run();
        }
        return ActionResult.SUCCESS;
    }
}
