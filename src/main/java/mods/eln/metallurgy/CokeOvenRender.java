package mods.eln.metallurgy;

import mods.eln.node.transparent.TransparentNodeDescriptor;
import mods.eln.node.transparent.TransparentNodeElementRender;
import mods.eln.node.transparent.TransparentNodeEntity;

import java.io.DataInputStream;
import java.io.IOException;

/** The coke oven door, and the state its GUI shows. */
public class CokeOvenRender extends TransparentNodeElementRender {
    final CokeOvenDescriptor desc;
    /** Shell faults (0: formed), process 0..1, its rate per second. */
    public int faults;
    public float progress, rate;

    public CokeOvenRender(TransparentNodeEntity entity, TransparentNodeDescriptor d) {
        super(entity, d);
        desc = (CokeOvenDescriptor) d;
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
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
