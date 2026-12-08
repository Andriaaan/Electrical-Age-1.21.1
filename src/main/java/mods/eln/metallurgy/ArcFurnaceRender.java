package mods.eln.metallurgy;

import mods.eln.node.transparent.TransparentNodeDescriptor;
import mods.eln.node.transparent.TransparentNodeElementRender;
import mods.eln.node.transparent.TransparentNodeEntity;

import java.io.DataInputStream;
import java.io.IOException;

/** The arc furnace, and the state its GUI shows. */
public class ArcFurnaceRender extends TransparentNodeElementRender {
    final ArcFurnaceDescriptor desc;
    public float progress, rate, voltage, power;

    public ArcFurnaceRender(TransparentNodeEntity entity, TransparentNodeDescriptor d) {
        super(entity, d);
        desc = (ArcFurnaceDescriptor) d;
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
            progress = stream.readFloat();
            rate = stream.readFloat();
            voltage = stream.readFloat();
            power = stream.readFloat();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
