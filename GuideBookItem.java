package dev.hexlite;

import java.util.function.IntConsumer;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

public class GuideBookItem extends Item {
    public static IntConsumer clientOpenBook = volume -> {};
    private final int volume;

    public GuideBookItem(Settings settings, int volume) {
        super(settings);
        this.volume = volume;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (world.isClient()) {
            clientOpenBook.accept(volume);
        }
        return ActionResult.SUCCESS;
    }
}
