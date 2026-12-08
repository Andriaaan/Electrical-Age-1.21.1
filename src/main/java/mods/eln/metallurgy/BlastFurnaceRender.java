package mods.eln.metallurgy;

import mods.eln.node.transparent.TransparentNodeDescriptor;
import mods.eln.node.transparent.TransparentNodeElementRender;
import mods.eln.node.transparent.TransparentNodeEntity;

import java.io.DataInputStream;
import java.io.IOException;

/** The blast furnace hearth, and the state its GUI shows. */
public class BlastFurnaceRender extends TransparentNodeElementRender {
    final BlastFurnaceDescriptor desc;
    public int faults;
    public float progress, rate, temperature, blast, voltage;

    public BlastFurnaceRender(TransparentNodeEntity entity, TransparentNodeDescriptor d) {
        super(entity, d);
        desc = (BlastFurnaceDescriptor) d;
    }

    @Override
    public void draw() {
        front.glRotateXnRef();
        desc.draw();
    }

    @Override
    public void refresh(float deltaT) {
        super.refresh(deltaT);
        progress = Math.min(1f, progress + rate * deltaT);
    }

    @Override
    public void networkUnserialize(DataInputStream stream) {
        super.networkUnserialize(stream);
        try {
            faults = stream.readShort();
            progress = stream.readFloat();
            rate = stream.readFloat();
            temperature = stream.readFloat();
            blast = stream.readFloat();
            voltage = stream.readFloat();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
