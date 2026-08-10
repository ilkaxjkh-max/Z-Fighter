package com.statsmod.network;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** All custom network payloads used by the mod. Register these in StatsMod/StatsModClient. */
public class NetPayloads {

    // ---------------- S2C: full stats sync sent to the owning client ----------------
    public record SyncStatsPayload(String nbtJson) implements CustomPayload {
        public static final Id<SyncStatsPayload> ID = new Id<>(Identifier.of("statsmod", "sync_stats"));
        public static final PacketCodec<RegistryByteBuf, SyncStatsPayload> CODEC =
                PacketCodec.of((value, buf) -> buf.writeString(value.nbtJson()),
                        buf -> new SyncStatsPayload(buf.readString(32767)));

        @Override
        public Id<? extends CustomPayload> getId() { return ID; }
    }

    // ---------------- C2S: spend a free point on a stat ----------------
    public record SpendPointPayload(String stat) implements CustomPayload {
        public static final Id<SpendPointPayload> ID = new Id<>(Identifier.of("statsmod", "spend_point"));
        public static final PacketCodec<RegistryByteBuf, SpendPointPayload> CODEC =
                PacketCodec.of((value, buf) -> buf.writeString(value.stat()),
                        buf -> new SpendPointPayload(buf.readString(32)));

        @Override
        public Id<? extends CustomPayload> getId() { return ID; }
    }

    // ---------------- C2S: use / activate an equipped skill slot ----------------
    public record UseSkillPayload(int slot) implements CustomPayload {
        public static final Id<UseSkillPayload> ID = new Id<>(Identifier.of("statsmod", "use_skill"));
        public static final PacketCodec<RegistryByteBuf, UseSkillPayload> CODEC =
                PacketCodec.of((value, buf) -> buf.writeInt(value.slot()),
                        buf -> new UseSkillPayload(buf.readInt()));

        @Override
        public Id<? extends CustomPayload> getId() { return ID; }
    }

    // ---------------- C2S: equip a skill id into a slot (0-4) ----------------
    public record EquipSkillPayload(int slot, String skillId) implements CustomPayload {
        public static final Id<EquipSkillPayload> ID = new Id<>(Identifier.of("statsmod", "equip_skill"));
        public static final PacketCodec<RegistryByteBuf, EquipSkillPayload> CODEC =
                PacketCodec.of((value, buf) -> { buf.writeInt(value.slot()); buf.writeString(value.skillId()); },
                        buf -> new EquipSkillPayload(buf.readInt(), buf.readString(64)));

        @Override
        public Id<? extends CustomPayload> getId() { return ID; }
    }
}
