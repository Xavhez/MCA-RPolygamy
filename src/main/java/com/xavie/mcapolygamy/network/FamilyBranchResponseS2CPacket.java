package com.xavie.mcapolygamy.network;

import com.xavie.mcapolygamy.client.ClientPolygamyState;
import com.xavie.mcapolygamy.data.FamilyMemberDTO;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

public class FamilyBranchResponseS2CPacket {
    private final UUID focusUuid;
    private final List<FamilyMemberDTO> members;

    public FamilyBranchResponseS2CPacket(UUID focusUuid, List<FamilyMemberDTO> members) {
        this.focusUuid = focusUuid;
        this.members = members;
    }

    public static void encode(FamilyBranchResponseS2CPacket msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.focusUuid);
        buf.writeInt(msg.members.size());
        for (FamilyMemberDTO dto : msg.members) {
            dto.write(buf);
        }
    }

    public static FamilyBranchResponseS2CPacket decode(FriendlyByteBuf buf) {
        UUID focusUuid = buf.readUUID();
        int size = Math.max(0, Math.min(4096, buf.readInt()));
        List<FamilyMemberDTO> members = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            members.add(FamilyMemberDTO.read(buf));
        }
        return new FamilyBranchResponseS2CPacket(focusUuid, members);
    }

    public static void handle(FamilyBranchResponseS2CPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        ClientPolygamyState.onFamilyBranchReceived(msg.focusUuid, msg.members)
                )
        );
        ctx.get().setPacketHandled(true);
    }
}
