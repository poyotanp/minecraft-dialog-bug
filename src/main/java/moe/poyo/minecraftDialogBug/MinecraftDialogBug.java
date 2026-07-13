package moe.poyo.minecraftDialogBug;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketReceiveEvent;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.protocol.dialog.CommonDialogData;
import com.github.retrooper.packetevents.protocol.dialog.ConfirmationDialog;
import com.github.retrooper.packetevents.protocol.dialog.DialogAction;
import com.github.retrooper.packetevents.protocol.dialog.action.DynamicCustomAction;
import com.github.retrooper.packetevents.protocol.dialog.body.PlainMessage;
import com.github.retrooper.packetevents.protocol.dialog.body.PlainMessageDialogBody;
import com.github.retrooper.packetevents.protocol.dialog.button.ActionButton;
import com.github.retrooper.packetevents.protocol.dialog.button.CommonButtonData;
import com.github.retrooper.packetevents.protocol.packettype.PacketType;
import com.github.retrooper.packetevents.resources.ResourceLocation;
import com.github.retrooper.packetevents.wrapper.configuration.server.WrapperConfigServerKeepAlive;
import com.github.retrooper.packetevents.wrapper.configuration.server.WrapperConfigServerShowDialog;
import com.google.inject.Inject;
import com.velocitypowered.api.event.player.configuration.PlayerFinishConfigurationEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.proxy.ProxyServer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.jspecify.annotations.NonNull;
import org.slf4j.Logger;

import java.util.List;

public class MinecraftDialogBug {

    @Inject
    private Logger logger;

    @Inject
    private ProxyServer proxy;

    @Subscribe
    public void onProxyInitialization(ProxyInitializeEvent event) {
        PacketEvents.getAPI().getEventManager().registerListener(new PacketListenerAbstract() {
            @Override
            public void onPacketSend(@NonNull PacketSendEvent event) {
                if (event.getPacketType() == PacketType.Configuration.Server.CONFIGURATION_END) {
                    event.setCancelled(true);
                    return;
                }
                logger.info("S2C " + event.getPacketName());
            }

            @Override
            public void onPacketReceive(@NonNull PacketReceiveEvent event) {
                if (event.getPacketType() == PacketType.Configuration.Client.CONFIGURATION_END_ACK) {
                    event.setCancelled(true);
                    return;
                }
                logger.info("C2S " + event.getPacketName());
            }
        });

        //Keep Alive
        proxy.getScheduler().buildTask(this, () -> {
            proxy.getAllPlayers().forEach(player -> {
                long keepAliveId = System.currentTimeMillis();
                WrapperConfigServerKeepAlive keepAlive = new WrapperConfigServerKeepAlive(keepAliveId);
                PacketEvents.getAPI().getPlayerManager().sendPacket(player, keepAlive);
            });
        }).repeat(java.time.Duration.ofSeconds(10)).schedule();
    }

    @Subscribe
    public void onConfigStart(PlayerFinishConfigurationEvent event) {
        Component message = Component.text("Click to Copy!").clickEvent(
            ClickEvent.copyToClipboard("Test")
        );

        var dialog = new ConfirmationDialog(new CommonDialogData(
            Component.text("Test"), null, false, false, DialogAction.CLOSE,
            List.of(new PlainMessageDialogBody(new PlainMessage(message, 400))),
            List.of()
        ), new ActionButton(new CommonButtonData(Component.text("Ok"), null, 80),
            new DynamicCustomAction(new ResourceLocation("example", "ok"), null)),
            new ActionButton(new CommonButtonData(Component.text("No"), null, 80),
                new DynamicCustomAction(new ResourceLocation("example", "no"), null))
        );

        PacketEvents.getAPI().getPlayerManager().sendPacket(event.player(), new WrapperConfigServerShowDialog(dialog));
    }
}
