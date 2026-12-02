package mods.eln.sixnode.modbusrtu;

import mods.eln.misc.INBTTReady;
import net.minecraft.nbt.CompoundTag;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public class WirelessRxStatus implements INBTTReady {

    String name;
    int id, uuid;
    boolean connected;

    public WirelessRxStatus(String name, int id, boolean connected, int uuid) {
        this.id = id;
        this.name = name;
        this.connected = connected;
        this.uuid = uuid;
    }

    public WirelessRxStatus() {
    }

    void setUUID(int uuid) {
        this.uuid = uuid;
    }

    public void writeTo(DataOutputStream packet) throws IOException {
        packet.writeInt(uuid);
        packet.writeInt(id);
        packet.writeUTF(name);
        packet.writeBoolean(connected);
    }

    public void readFrom(DataInputStream stream) throws IOException {
        uuid = stream.readInt();
        id = stream.readInt();
        name = stream.readUTF();
        connected = stream.readBoolean();
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setUuid(int uuid) {
        this.uuid = uuid;
    }

    public void setId(int id) {
        this.id = id;
    }

    @Override
    public void readFromNBT(CompoundTag nbt, String str) {
        name = mods.eln.compat.Nbt.getStringOr(nbt, str + "name", "");
        id = mods.eln.compat.Nbt.getIntOr(nbt, str + "id", 0);
        connected = mods.eln.compat.Nbt.getBooleanOr(nbt, str + "connected", false);
        uuid = mods.eln.compat.Nbt.getIntOr(nbt, str + "uuid", 0);
    }

    @Override
    public void writeToNBT(CompoundTag nbt, String str) {
        nbt.putString(str + "name", name);
        nbt.putInt(str + "id", id);
        nbt.putBoolean(str + "connected", connected);
        nbt.putInt(str + "uuid", uuid);
    }
}
