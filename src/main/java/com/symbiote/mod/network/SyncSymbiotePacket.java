package com.symbiote.mod.network;

import com.symbiote.mod.capability.SymbioteAction;
import com.symbiote.mod.client.ClientSymbioteState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncSymbiotePacket {
    public final int playerId;
    public final boolean symbioteActive;
    public final SymbioteAction action;
    public final int actionTicks;
    public final int comboStep;
    public final int grabbedEntityId;

    public SyncSymbiotePacket(
        int playerId,
        boolean symbioteActive,
        SymbioteAction action,
        int actionTicks,
        int comboStep,
        int grabbedEntityId
    ) {
        this.playerId = playerId;
        this.symbioteActive = symbioteActive;
        this.action = action;
        this.actionTicks = actionTicks;
        this.comboStep = comboStep;
        this.grabbedEntityId = grabbedEntityId;
    }

    public SyncSymbiotePacket(FriendlyByteBuf buf) {
        this.playerId = buf.readVarInt();
        this.symbioteActive = buf.readBoolean();
        this.action = SymbioteAction.byId(buf.readVarInt());
        this.actionTicks = buf.readVarInt();
        this.comboStep = buf.readVarInt();
        this.grabbedEntityId = buf.readVarInt();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(playerId);
        buf.writeBoolean(symbioteActive);
        buf.writeVarInt(action.ordinal());
        buf.writeVarInt(actionTicks);
        buf.writeVarInt(comboStep);
        buf.writeVarInt(grabbedEntityId);
    }

    public void handle(Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() ->
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientSymbioteState.applySync(this)
            )
        );
        ctx.setPacketHandled(true);
    }
}
