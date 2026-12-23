package com.xavie.mcapolygamy.network;

import com.xavie.mcapolygamy.data.FamilyMemberDTO;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

public class FamilyBranchResponseS2CPacket {
    public static final int MAX_MEMBERS = 256;

    private final UUID focusUuid;
    private final List<FamilyMemberDTO> members;

    public FamilyBranchResponseS2CPacket(UUID focusUuid, List<FamilyMemberDTO> members) {
        this.focusUuid = focusUuid;
        this.members = members;
    }

    public static void encode(FamilyBranchResponseS2CPacket msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.focusUuid);
        int count = Math.min(msg.members != null ? msg.members.size() : 0, MAX_MEMBERS);
        buf.writeInt(count);
        for (int i = 0; i < count; i++) {
            msg.members.get(i).write(buf);
        }
    }

    public static FamilyBranchResponseS2CPacket decode(FriendlyByteBuf buf) {
        UUID focusUuid = buf.readUUID();
        int size = buf.readInt();
        if (size < 0 || size > MAX_MEMBERS) {
            throw new DecoderException("Invalid family branch member count: " + size);
        }
        List<FamilyMemberDTO> members = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            members.add(FamilyMemberDTO.read(buf));
        }
        return new FamilyBranchResponseS2CPacket(focusUuid, members);
    }

    public static void handle(FamilyBranchResponseS2CPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        com.xavie.mcapolygamy.client.ClientPacketHandlers.handleFamilyBranch(msg.focusUuid, msg.members)
                )
        );
        ctx.get().setPacketHandled(true);
    }
}
