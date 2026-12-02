package mods.eln.registry;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Function;
import java.util.function.UnaryOperator;

/** The item register with the later versions' registerItem(name, factory, properties-operator) form. */
public final class ElnItems extends DeferredRegister.Items {
    public ElnItems(String namespace) {
        super(namespace);
    }

    public <I extends Item> DeferredItem<I> registerItem(String name, Function<Item.Properties, ? extends I> factory,
                                                         UnaryOperator<Item.Properties> props) {
        return register(name, () -> factory.apply(props.apply(new Item.Properties())));
    }
}
