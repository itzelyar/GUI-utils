package com.guiutils;

import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;

/** Clicks on slots for you, so it works on every server. In singleplayer everything at once, on a server a few clicks in every tick. */
final class Clicks {
    record Click(int slot, int button, ContainerInput input) {
        static Click left(int slot) { return new Click(slot, 0, ContainerInput.PICKUP); }

        static Click right(int slot) { return new Click(slot, 1, ContainerInput.PICKUP); }

        static Click shift(int slot) { return new Click(slot, 0, ContainerInput.QUICK_MOVE); }
    }

    /** Says that the job has to wait for the server: it goes on in the next tick. */
    static final Click WAIT = new Click(-1, 0, null);

    /** Looks at the slots as they are now and says what the next click is, or null when it is done. */
    interface Job { Click next(); }

    private static final int PER_TICK = 10;
    private static AbstractContainerMenu menu;
    private static Job job;
    private static int left;

    private Clicks() {}

    static boolean busy() { return job != null; }

    static void run(AbstractContainerMenu where, Job what) {
        menu = where;
        job = what;
        left = 3000;
        tick(Minecraft.getInstance());
    }

    static void tick(Minecraft mc) {
        if (job == null) return;
        int now = mc.hasSingleplayerServer() ? left : PER_TICK;
        while (now-- > 0) {
            if (mc.player == null || mc.gameMode == null || mc.player.containerMenu != menu || left-- <= 0) {
                job = null;
                return;
            }
            Click click = job.next();
            if (click == null) {
                job = null;
                return;
            }
            if (click == WAIT) return;
            mc.gameMode.handleContainerInput(menu.containerId, click.slot(), click.button(), click.input(), mc.player);
        }
    }
}
